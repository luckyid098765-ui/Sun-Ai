package com.example.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.R
import com.example.data.SunPreferences
import com.example.i18n.SunStrings
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCream
import com.example.ui.theme.SunAiTheme
import kotlinx.coroutines.delay

/**
 * Full-screen task-isolated blocking screen shown whenever SUN AI blocks
 * adult sites, explicit/inappropriate video searches, or restricted incognito access.
 * Automatically redirects to SUN AI Safe Home screen after countdown.
 */
class BlockedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = SunPreferences.get(this)
        val strings = SunStrings.forLanguage(prefs.language)
        val target = intent?.getStringExtra(EXTRA_TARGET).orEmpty().ifBlank { "Restricted Content" }
        val layer = intent?.getStringExtra(EXTRA_LAYER).orEmpty().ifBlank { "SUN AI Shield" }
        val category = intent?.getStringExtra(EXTRA_CATEGORY).orEmpty().ifBlank { "policy" }
        val totalSeconds = prefs.autoRedirectSeconds

        setContent {
            SunAiTheme(darkTheme = true) {
                BackHandler {
                    redirectToSafeHome()
                }
                BlockedScreenContent(
                    title = strings.blockedTitle,
                    blockingMessage = strings.blockingMessage,
                    exactEnglishNote = if (prefs.language.code != "en") strings.blockingMessageEnExact else null,
                    targetLabel = strings.blockedTargetLabel,
                    targetValue = target,
                    layerLabel = strings.blockedLayerLabel,
                    layerValue = "$layer • ${category.uppercase()}",
                    returnHomeText = strings.returnSafeHome,
                    redirectingPrefix = strings.redirectingIn,
                    pauseText = strings.pauseCountdown,
                    accountLockBadge = strings.accountLockBadge,
                    totalSeconds = totalSeconds,
                    onReturnHome = ::redirectToSafeHome
                )
            }
        }
    }

    private fun redirectToSafeHome() {
        val homeIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_FROM_BLOCK_REDIRECT, true)
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        private const val EXTRA_TARGET = "extra_blocked_target"
        private const val EXTRA_LAYER = "extra_blocked_layer"
        private const val EXTRA_CATEGORY = "extra_blocked_category"

        fun launch(
            context: Context,
            targetLabel: String,
            layerLabel: String,
            categoryLabel: String
        ) {
            val intent = Intent(context, BlockedActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TARGET, targetLabel)
                putExtra(EXTRA_LAYER, layerLabel)
                putExtra(EXTRA_CATEGORY, categoryLabel)
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun BlockedScreenContent(
    title: String,
    blockingMessage: String,
    exactEnglishNote: String?,
    targetLabel: String,
    targetValue: String,
    layerLabel: String,
    layerValue: String,
    returnHomeText: String,
    redirectingPrefix: String,
    pauseText: String,
    accountLockBadge: String,
    totalSeconds: Int,
    onReturnHome: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }
    var countdownPaused by remember { mutableStateOf(false) }

    LaunchedEffect(countdownPaused, secondsLeft) {
        if (!countdownPaused) {
            if (secondsLeft <= 0) {
                onReturnHome()
            } else {
                delay(1000L)
                secondsLeft -= 1
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (totalSeconds > 0) secondsLeft.toFloat() / totalSeconds.toFloat() else 0f,
        animationSpec = tween(durationMillis = 850, easing = LinearEasing),
        label = "redirect_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A0A0E), ObsidianNight, Color(0xFF0A0F1F))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Pill
            Surface(
                shape = CircleShape,
                color = AlertCrimson.copy(alpha = 0.2f),
                modifier = Modifier.border(1.dp, AlertCrimson.copy(alpha = 0.45f), CircleShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = accountLockBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarCream
                    )
                }
            }

            // Center Shield Art + Required Message
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .border(2.dp, SolarAmber.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_blocked_shield),
                        contentDescription = "SUN AI blocked content shield",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    color = AlertCrimson
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = blockingMessage,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 30.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("blocking_message_text")
                )

                if (exactEnglishNote != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = exactEnglishNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Details Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF131B2E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF26334D), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = targetLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = targetValue,
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarCream
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = layerLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = layerValue,
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarAmber
                            )
                        }
                    }
                }
            }

            // Bottom Redirect Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!countdownPaused) {
                    Text(
                        text = "$redirectingPrefix ${secondsLeft}s...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = SolarAmber,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                }

                Button(
                    onClick = onReturnHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("return_safe_home_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = ObsidianNight
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = returnHomeText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (!countdownPaused) {
                    OutlinedButton(
                        onClick = { countdownPaused = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pause_redirect_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pauseText,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
