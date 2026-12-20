package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.SunLocalizedStrings
import com.example.model.AppLanguage
import com.example.model.ProtectionHealth
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.GuardianMint
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCream

@Composable
fun HomeScreen(
    strings: SunLocalizedStrings,
    currentLanguage: AppLanguage,
    health: ProtectionHealth,
    blockedToday: Int,
    activeRuleCount: Int,
    showRedirectBanner: Boolean,
    onDismissRedirectBanner: () -> Unit,
    onToggleProtection: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onRequestVpn: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header + Instant Language Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0D192F)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "SUN AI emblem",
                            tint = SolarAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Compact EN / বাং / हिं Switcher with 48dp touch height
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == currentLanguage
                        Surface(
                            onClick = { onLanguageChange(lang) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("lang_chip_${lang.code}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = lang.shortCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Safe Redirect Welcome Banner (shown automatically after BlockedActivity redirect)
        item {
            AnimatedVisibility(visible = showRedirectBanner) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_safe_focus),
                            contentDescription = "Calm sunrise safe home banner",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(116.dp),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xD90A0F1F), Color(0x660A0F1F))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.safeHomeTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SolarCream
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.safeHomeBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            TextButton(onClick = onDismissRedirectBanner) {
                                Text("OK", color = SolarAmber)
                            }
                        }
                    }
                }
            }
        }

        // Hero Solar Shield Status Card with Large ON/OFF Toggle
        item {
            val pulseTransition = rememberInfiniteTransition(label = "shield_pulse")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = if (health.protectionEnabled) 1.07f else 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1600),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse_scale"
            )
            val statusColor = if (health.protectionEnabled) GuardianMint else AlertCrimson

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ObsidianNight)
                    .border(
                        width = 1.dp,
                        color = statusColor.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(28.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sun_hero_bg),
                    contentDescription = "Solar AI shield background",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.82f
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x660A0F1F), Color(0xCC0A0F1F))
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Device-Level Lock Pill
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.border(
                            1.dp,
                            SolarAmber.copy(alpha = 0.45f),
                            CircleShape
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = SolarAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.accountLockBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarCream
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Big Circular Interactive Power Shield
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(134.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.18f))
                            .border(2.dp, statusColor.copy(alpha = 0.7f), CircleShape)
                            .clickable(onClick = onToggleProtection)
                            .testTag("protection_power_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(98.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            statusColor,
                                            statusColor.copy(alpha = 0.75f)
                                        )
                                    )
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PowerSettingsNew,
                                contentDescription = if (health.protectionEnabled) strings.tapToPause else strings.tapToEnable,
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (health.protectionEnabled) strings.protectionOn else strings.protectionOff,
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (health.protectionEnabled) SolarCream else Color(0xFFFCA5A5),
                        modifier = Modifier.testTag("protection_status_label")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (health.protectionEnabled) strings.protectionActiveSub else strings.protectionPausedSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = strings.accountLockDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber.copy(alpha = 0.92f)
                    )
                }
            }
        }

        // 3 Metric Stat Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = strings.statBlockedToday,
                    value = blockedToday.toString(),
                    accent = AlertCrimson,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = strings.statActiveRules,
                    value = activeRuleCount.toString(),
                    accent = SolarAmber,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = strings.statLayers,
                    value = "${health.activeLayerCount}/${health.totalLayerCount}",
                    accent = GuardianMint,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick AI & Zero-Suggestion Search Card
        item {
            Card(
                onClick = onOpenScanner,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_scanner_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column {
                            Text(
                                text = strings.quickCheckTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = strings.safeSearchNoResults.take(54) + "...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = strings.quickCheckCta,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Section Header: Protection Engines
        item {
            Text(
                text = strings.sectionLayers,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 6 Protection Engine Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProtectionLayerRow(
                    icon = Icons.Filled.VpnLock,
                    title = strings.layerVpn,
                    subtitle = strings.layerVpnDesc,
                    isActive = health.vpnRunning,
                    activeText = strings.statusActive,
                    setupText = strings.statusNeedsSetup,
                    actionLabel = if (health.vpnRunning) strings.statusActive else strings.actionEnable,
                    onClick = onRequestVpn,
                    tag = "layer_vpn_row"
                )
                ProtectionLayerRow(
                    icon = Icons.Filled.Security,
                    title = strings.layerBrowser,
                    subtitle = strings.layerBrowserDesc,
                    isActive = health.accessibilityEnabled,
                    activeText = strings.statusActive,
                    setupText = strings.statusNeedsSetup,
                    actionLabel = if (health.accessibilityEnabled) strings.statusActive else strings.actionEnable,
                    onClick = onOpenAccessibility,
                    tag = "layer_accessibility_row"
                )
                ProtectionLayerRow(
                    icon = Icons.Filled.VisibilityOff,
                    title = strings.layerIncognito,
                    subtitle = strings.layerIncognitoDesc,
                    isActive = health.protectionEnabled,
                    activeText = strings.statusActive,
                    setupText = strings.statusPaused,
                    actionLabel = strings.actionManage,
                    onClick = onOpenSettings,
                    tag = "layer_incognito_row"
                )
                ProtectionLayerRow(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = strings.layerDeviceAdmin,
                    subtitle = strings.layerDeviceAdminDesc,
                    isActive = health.deviceAdminEnabled,
                    activeText = strings.statusActive,
                    setupText = strings.statusNeedsSetup,
                    actionLabel = if (health.deviceAdminEnabled) strings.statusActive else strings.actionEnable,
                    onClick = onRequestDeviceAdmin,
                    tag = "layer_device_admin_row"
                )
                ProtectionLayerRow(
                    icon = Icons.Filled.Shield,
                    title = strings.layerSafeSearch,
                    subtitle = strings.layerSafeSearchDesc,
                    isActive = health.safeSearchEnforced,
                    activeText = strings.statusActive,
                    setupText = strings.statusPaused,
                    actionLabel = strings.actionManage,
                    onClick = onOpenSettings,
                    tag = "layer_safesearch_row"
                )
                ProtectionLayerRow(
                    icon = Icons.Filled.RestartAlt,
                    title = strings.layerBoot,
                    subtitle = strings.layerBootDesc,
                    isActive = health.bootAutoStart,
                    activeText = strings.statusActive,
                    setupText = strings.statusPaused,
                    actionLabel = strings.actionManage,
                    onClick = onOpenSettings,
                    tag = "layer_boot_row"
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
            RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProtectionLayerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isActive: Boolean,
    activeText: String,
    setupText: String,
    actionLabel: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isActive) GuardianMint.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) GuardianMint else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            if (isActive) {
                Surface(
                    shape = CircleShape,
                    color = GuardianMint.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = activeText,
                            tint = GuardianMint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = activeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = GuardianMint
                        )
                    }
                }
            } else {
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (actionLabel.isNotBlank()) actionLabel else setupText,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
