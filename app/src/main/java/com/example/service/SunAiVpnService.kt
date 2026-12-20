package com.example.service

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.data.ContentFilterEngine
import com.example.data.SunDatabase
import com.example.data.SunPreferences
import com.example.data.SunRepository
import com.example.i18n.SunStrings
import com.example.model.DetectionLayer
import com.example.ui.BlockedActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

/**
 * Real local loopback DNS VPN shield.
 * Intercepts UDP port 53 DNS lookups, blocks adult/explicit/proxy domains immediately with NXDOMAIN,
 * enforces SafeSearch DNS VIP mapping for search/video engines regardless of Gmail account,
 * and forwards safe lookups to CleanBrowsing Family DNS (185.228.168.168).
 */
class SunAiVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var workerThread: Thread? = null
    @Volatile
    private var isRunning = false
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var prefs: SunPreferences
    private lateinit var repository: SunRepository

    @Volatile
    private var cachedBlockedDomains: Set<String> = emptySet()
    @Volatile
    private var cachedAllowDomains: Set<String> = emptySet()

    override fun onCreate() {
        super.onCreate()
        prefs = SunPreferences.get(this)
        repository = SunRepository(SunDatabase.get(this))
        refreshRuleCache()
    }

    private fun refreshRuleCache() {
        serviceScope.launch {
            try {
                repository.ensureSeeded()
                cachedBlockedDomains = repository.getEnabledCustomDomains()
                cachedAllowDomains = repository.getEnabledAllowDomains()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load VPN rule cache", e)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_REFRESH_RULES) {
            refreshRuleCache()
            return START_STICKY
        }
        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        if (isRunning) return
        val notification = NotificationHelper.buildVpnNotification(
            this,
            "Safe DNS & SafeSearch locked across all accounts"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID_VPN,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID_VPN, notification)
        }

        try {
            val builder = Builder()
                .setSession("SUN AI Safe Shield")
                .addAddress(VPN_ADDRESS, 32)
                .addDnsServer(VPN_DNS_SERVER)
                .addRoute(VPN_DNS_SERVER, 32)
                .setMtu(1500)
                .setBlocking(true)

            try {
                // Exclude self so upstream DNS & AI risk calls never loop
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {
            }

            vpnInterface = builder.establish() ?: run {
                Log.e(TAG, "VPN interface establish() returned null")
                stopSelf()
                return
            }

            isRunning = true
            prefs.vpnRunning = true
            workerThread = Thread(::runDnsLoop, "SunAiDnsLoop").apply { start() }
            Log.i(TAG, "SUN AI Local DNS VPN started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SUN AI VPN", e)
            stopVpn()
        }
    }

    private fun runDnsLoop() {
        val pfd = vpnInterface ?: return
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val packet = ByteArray(4096)

        while (isRunning) {
            try {
                val length = input.read(packet)
                if (length <= 0) continue

                val version = (packet[0].toInt() shr 4) and 0x0F
                if (version != 4) continue

                val ihl = (packet[0].toInt() and 0x0F) * 4
                val protocol = packet[9].toInt() and 0xFF
                if (protocol != 17 || length < ihl + 8) continue // UDP only

                val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
                if (dstPort != 53) continue

                val dnsOffset = ihl + 8
                val dnsLength = length - dnsOffset
                if (dnsLength < 12) continue

                val dnsPayload = packet.copyOfRange(dnsOffset, length)
                val queriedDomain = parseDnsQueryName(dnsPayload) ?: continue

                val responseDns = if (prefs.protectionEnabled) {
                    val decision = ContentFilterEngine.checkDomain(
                        rawDomain = queriedDomain,
                        customBlockedDomains = cachedBlockedDomains,
                        allowDomains = cachedAllowDomains,
                        layer = DetectionLayer.DNS_VPN
                    )
                    when {
                        decision.blocked -> {
                            onDomainBlocked(queriedDomain, decision.category.value, decision.displayTarget)
                            buildBlockedDnsResponse(dnsPayload)
                        }
                        prefs.safeSearchEnforced && ContentFilterEngine.safeSearchDomainOverrides.containsKey(queriedDomain.lowercase()) -> {
                            val safeIp = ContentFilterEngine.safeSearchDomainOverrides[queriedDomain.lowercase()]!!
                            buildSafeSearchAResponse(dnsPayload, safeIp) ?: forwardToFamilyDns(dnsPayload)
                        }
                        else -> forwardToFamilyDns(dnsPayload)
                    }
                } else {
                    forwardToFamilyDns(dnsPayload)
                }

                if (responseDns != null) {
                    val ipResponse = wrapUdpIpv4Response(packet, ihl, responseDns)
                    output.write(ipResponse)
                    output.flush()
                }
            } catch (e: Exception) {
                if (isRunning) {
                    Log.w(TAG, "DNS loop packet error: ${e.message}")
                }
            }
        }
    }

    private fun onDomainBlocked(domain: String, category: String, maskedTarget: String) {
        serviceScope.launch {
            repository.recordBlockedEvent(
                targetLabel = maskedTarget,
                sourceApp = "Network DNS",
                detectionLayer = DetectionLayer.DNS_VPN.value,
                category = category,
                redirectedHome = true
            )
            val strings = SunStrings.forLanguage(prefs.language)
            NotificationHelper.postBlockedAlert(this@SunAiVpnService, strings.blockingMessage, maskedTarget)
            try {
                BlockedActivity.launch(
                    context = this@SunAiVpnService,
                    targetLabel = maskedTarget,
                    layerLabel = DetectionLayer.DNS_VPN.value,
                    categoryLabel = category
                )
            } catch (e: Exception) {
                Log.w(TAG, "Could not launch BlockedActivity from VPN context: ${e.message}")
            }
        }
    }

    private fun forwardToFamilyDns(dnsQuery: ByteArray): ByteArray? {
        val upstreams = listOf(UPSTREAM_CLEANBROWSING_FAMILY, UPSTREAM_CLOUDFLARE_FAMILY)
        for (upstream in upstreams) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket()
                protect(socket)
                socket.soTimeout = 2500
                val address = InetAddress.getByName(upstream)
                socket.send(DatagramPacket(dnsQuery, dnsQuery.size, address, 53))
                val buf = ByteArray(1500)
                val reply = DatagramPacket(buf, buf.size)
                socket.receive(reply)
                return buf.copyOf(reply.length)
            } catch (_: Exception) {
                // try fallback family DNS
            } finally {
                socket?.close()
            }
        }
        return null
    }

    private fun parseDnsQueryName(dns: ByteArray): String? {
        if (dns.size < 13) return null
        val labels = mutableListOf<String>()
        var idx = 12
        while (idx < dns.size) {
            val len = dns[idx].toInt() and 0xFF
            if (len == 0) break
            if (idx + 1 + len > dns.size) return null
            labels.add(String(dns, idx + 1, len, Charsets.US_ASCII))
            idx += len + 1
        }
        return if (labels.isEmpty()) null else labels.joinToString(".").lowercase()
    }

    private fun buildBlockedDnsResponse(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        // QR=1 (response), RA=1, RCODE=3 (NXDOMAIN)
        resp[2] = 0x81.toByte()
        resp[3] = 0x83.toByte()
        return resp
    }

    private fun buildSafeSearchAResponse(query: ByteArray, ipv4: String): ByteArray? {
        val parts = ipv4.split(".")
        if (parts.size != 4) return null
        val qEnd = findQuestionEnd(query) ?: return null
        val qType = ((query[qEnd - 4].toInt() and 0xFF) shl 8) or (query[qEnd - 3].toInt() and 0xFF)
        if (qType != 1) return null // A record only; let AAAA/other go upstream

        val buffer = ByteBuffer.allocate(qEnd + 16)
        buffer.put(query, 0, qEnd)
        buffer.put(2, 0x81.toByte())
        buffer.put(3, 0x80.toByte())
        buffer.putShort(6, 1) // ANCOUNT = 1
        // Answer pointer to offset 12
        buffer.putShort(0xC00C.toShort())
        buffer.putShort(1) // TYPE A
        buffer.putShort(1) // CLASS IN
        buffer.putInt(60) // TTL 60s
        buffer.putShort(4) // RDLENGTH 4
        parts.forEach { buffer.put(it.toInt().toByte()) }
        return buffer.array()
    }

    private fun findQuestionEnd(dns: ByteArray): Int? {
        var idx = 12
        while (idx < dns.size) {
            val len = dns[idx].toInt() and 0xFF
            if (len == 0) {
                val end = idx + 5
                return if (end <= dns.size) end else null
            }
            idx += len + 1
        }
        return null
    }

    private fun wrapUdpIpv4Response(origIp: ByteArray, ihl: Int, dnsResp: ByteArray): ByteArray {
        val udpLen = 8 + dnsResp.size
        val totalLen = 20 + udpLen
        val out = ByteArray(totalLen)
        out[0] = 0x45.toByte()
        out[1] = 0x00
        out[2] = ((totalLen shr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[6] = 0x40
        out[8] = 64
        out[9] = 17 // UDP

        // Swap src and dst IP
        System.arraycopy(origIp, 16, out, 12, 4)
        System.arraycopy(origIp, 12, out, 16, 4)

        val ipChecksum = computeIpChecksum(out, 20)
        out[10] = ((ipChecksum shr 8) and 0xFF).toByte()
        out[11] = (ipChecksum and 0xFF).toByte()

        // Swap UDP ports
        out[20] = origIp[ihl + 2]
        out[21] = origIp[ihl + 3]
        out[22] = origIp[ihl]
        out[23] = origIp[ihl + 1]
        out[24] = ((udpLen shr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        // UDP checksum 0 (valid for IPv4)
        System.arraycopy(dnsResp, 0, out, 28, dnsResp.size)
        return out
    }

    private fun computeIpChecksum(header: ByteArray, len: Int): Int {
        var sum = 0
        var i = 0
        while (i < len) {
            if (i == 10) {
                i += 2
                continue
            }
            val word = ((header[i].toInt() and 0xFF) shl 8) or (header[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        while ((sum shr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return sum.inv() and 0xFFFF
    }

    private fun stopVpn() {
        isRunning = false
        prefs.vpnRunning = false
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        }
        vpnInterface = null
        workerThread?.interrupt()
        workerThread = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        Log.i(TAG, "SUN AI Local DNS VPN stopped")
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SunAiVpnService"
        const val ACTION_START = "com.example.action.VPN_START"
        const val ACTION_STOP = "com.example.action.VPN_STOP"
        const val ACTION_REFRESH_RULES = "com.example.action.VPN_REFRESH_RULES"
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val VPN_DNS_SERVER = "10.0.0.1"
        private const val UPSTREAM_CLEANBROWSING_FAMILY = "185.228.168.168"
        private const val UPSTREAM_CLOUDFLARE_FAMILY = "1.1.1.3"

        fun start(context: Context) {
            val intent = Intent(context, SunAiVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SunAiVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun refreshRules(context: Context) {
            val intent = Intent(context, SunAiVpnService::class.java).apply {
                action = ACTION_REFRESH_RULES
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
