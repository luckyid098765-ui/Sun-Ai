package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BlockedEventEntity
import com.example.data.SunSettingsSnapshot
import com.example.i18n.SunLocalizedStrings
import com.example.model.AppLanguage
import com.example.model.BrowserProtectionLevel
import com.example.model.BrowserSupportInfo
import com.example.model.IncognitoPolicy
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.GuardianMint
import com.example.ui.theme.SolarAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    strings: SunLocalizedStrings,
    settings: SunSettingsSnapshot,
    browsers: List<BrowserSupportInfo>,
    events: List<BlockedEventEntity>,
    onLanguageChange: (AppLanguage) -> Unit,
    onIncognitoPolicyChange: (IncognitoPolicy) -> Unit,
    onSafeSearchChange: (Boolean) -> Unit,
    onZeroSuggestionChange: (Boolean) -> Unit,
    onAntiTamperChange: (Boolean) -> Unit,
    onBootAutoStartChange: (Boolean) -> Unit,
    onRedirectSecondsChange: (Int) -> Unit,
    onSetupOrRemovePin: () -> Unit,
    onClearLogs: () -> Unit,
    contentPadding: PaddingValues
) {
    val timeFormatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Language Selection Card
        item {
            SectionCard(title = strings.languageLabel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.nativeLabel) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_lang_${lang.code}")
                        )
                    }
                }
            }
        }

        // Incognito Policy & Core Enforcement Switches
        item {
            SectionCard(title = strings.incognitoPolicyLabel) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.incognitoPolicy == IncognitoPolicy.STRICT_BLOCK_ALL,
                            onClick = { onIncognitoPolicyChange(IncognitoPolicy.STRICT_BLOCK_ALL) },
                            label = { Text(strings.incognitoStrictBlock, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("incognito_strict_chip")
                        )
                        FilterChip(
                            selected = settings.incognitoPolicy == IncognitoPolicy.MONITOR_AND_BLOCK,
                            onClick = { onIncognitoPolicyChange(IncognitoPolicy.MONITOR_AND_BLOCK) },
                            label = { Text(strings.incognitoMonitor, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("incognito_monitor_chip")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ToggleRow(
                        label = strings.layerSafeSearch,
                        checked = settings.safeSearchEnforced,
                        onCheckedChange = onSafeSearchChange,
                        tag = "toggle_safesearch"
                    )
                    ToggleRow(
                        label = strings.zeroSuggestionLabel,
                        checked = settings.zeroSuggestionLock,
                        onCheckedChange = onZeroSuggestionChange,
                        tag = "toggle_zero_suggestion"
                    )
                    ToggleRow(
                        label = strings.antiTamperLabel,
                        checked = settings.antiTamperEnabled,
                        onCheckedChange = onAntiTamperChange,
                        tag = "toggle_anti_tamper"
                    )
                    ToggleRow(
                        label = strings.layerBoot,
                        checked = settings.bootAutoStart,
                        onCheckedChange = onBootAutoStartChange,
                        tag = "toggle_boot_autostart"
                    )
                }
            }
        }

        // Redirect Timer + Guardian PIN
        item {
            SectionCard(title = strings.redirectTimerLabel) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${settings.autoRedirectSeconds}s",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "2s – 10s",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = settings.autoRedirectSeconds.toFloat(),
                        onValueChange = { onRedirectSecondsChange(it.toInt()) },
                        valueRange = 2f..10f,
                        steps = 7,
                        modifier = Modifier.testTag("redirect_timer_slider")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber)
                            Text(strings.pinLockLabel, style = MaterialTheme.typography.titleMedium)
                        }
                        if (settings.pinEnabled) {
                            OutlinedButton(
                                onClick = onSetupOrRemovePin,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pin_manage_button")
                            ) {
                                Text(strings.pinLockDisable)
                            }
                        } else {
                            Button(
                                onClick = onSetupOrRemovePin,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pin_manage_button")
                            ) {
                                Text(strings.pinLockEnable)
                            }
                        }
                    }
                }
            }
        }

        // Browser & Mode Compatibility Matrix (honest indicators)
        item {
            SectionCard(title = strings.browserSupportHeading) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    browsers.forEach { info ->
                        val (badgeText, badgeColor) = when (info.level) {
                            BrowserProtectionLevel.FULL_GUARD -> strings.fullGuard to GuardianMint
                            BrowserProtectionLevel.LIMITED_GUARD -> strings.limitedGuard to SolarAmber
                            BrowserProtectionLevel.UNSUPPORTED -> strings.unsupportedGuard to AlertCrimson
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = if (info.isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = info.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = if (info.isInstalled) "Installed • ${info.incognitoLabel}" else "Mode: ${info.incognitoLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = badgeColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Blocked Events Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.recentLogsHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (events.isNotEmpty()) {
                    TextButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("clear_logs_button")
                    ) {
                        Text(strings.clearLogs)
                    }
                }
            }
        }

        if (events.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = GuardianMint)
                        Text(
                            text = strings.noLogsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(events.take(20), key = { it.id }) { ev ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = AlertCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ev.targetLabel} • ${ev.category.uppercase()}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${ev.sourceApp} • ${ev.detectionLayer}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = timeFormatter.format(Date(ev.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Honest Android Platform Transparency Notice
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.uninstallDisclosureTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.uninstallDisclosureBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
