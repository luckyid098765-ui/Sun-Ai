package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.i18n.SunStrings
import com.example.model.DetectionLayer
import com.example.model.IncognitoPolicy
import com.example.model.SunTab
import com.example.service.SystemStatusHelper
import com.example.ui.BlockedActivity
import com.example.ui.SunViewModel
import com.example.ui.components.PinPromptDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SunAiTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SunViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        if (intent?.getBooleanExtra(EXTRA_FROM_BLOCK_REDIRECT, false) == true) {
            viewModel.setRedirectBannerVisible(true)
        }

        setContent {
            SunAiTheme {
                SunAiApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_FROM_BLOCK_REDIRECT, false)) {
            viewModel.setRedirectBannerVisible(true)
        }
    }

    companion object {
        const val EXTRA_FROM_BLOCK_REDIRECT = "extra_from_block_redirect"
    }
}

@Composable
private fun SunAiApp(viewModel: SunViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val health by viewModel.health.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val activeRuleCount by viewModel.enabledRuleCount.collectAsStateWithLifecycle()
    val blockedToday by viewModel.blockedTodayCount.collectAsStateWithLifecycle()
    val recentEvents by viewModel.recentEvents.collectAsStateWithLifecycle()
    val browsers by viewModel.browsers.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val showRedirectBanner by viewModel.redirectBannerVisible.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { SunStrings.forLanguage(settings.language) }
    var currentTab by remember { mutableStateOf(SunTab.HOME) }

    // PIN Guard state
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun guardWithPin(action: () -> Unit) {
        if (viewModel.isPinLocked()) {
            pinError = null
            pendingPinAction = action
        } else {
            action()
        }
    }

    // Real system permission launchers
    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onVpnPermissionGranted()
        }
        viewModel.refreshSystemHealth()
    }

    val adminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemHealth()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemHealth()
    }

    // Refresh real system service statuses whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemHealth()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back press from secondary tab returns to safe Home tab
    BackHandler(enabled = currentTab != SunTab.HOME) {
        currentTab = SunTab.HOME
    }

    val navItems = listOf(
        Triple(SunTab.HOME, strings.tabHome, Icons.Filled.Home to Icons.Outlined.Home),
        Triple(SunTab.SCANNER, strings.tabScanner, Icons.Filled.Search to Icons.Outlined.Search),
        Triple(SunTab.RULES, strings.tabRules, Icons.Filled.Rule to Icons.Outlined.Rule),
        Triple(SunTab.SETTINGS, strings.tabSettings, Icons.Filled.Settings to Icons.Outlined.Settings)
    )

    val requestVpnFlow: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SystemStatusHelper.areNotificationsEnabled(context)) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnLauncher.launch(prepareIntent)
        } else {
            viewModel.onVpnPermissionGranted()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                val screenPadding = if (isExpanded) {
                    PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding()
                    )
                } else {
                    innerPadding
                }

                when (currentTab) {
                    SunTab.HOME -> HomeScreen(
                        strings = strings,
                        currentLanguage = settings.language,
                        health = health,
                        blockedToday = blockedToday,
                        activeRuleCount = activeRuleCount,
                        showRedirectBanner = showRedirectBanner,
                        onDismissRedirectBanner = { viewModel.setRedirectBannerVisible(false) },
                        onToggleProtection = {
                            if (health.protectionEnabled) {
                                guardWithPin { viewModel.setProtectionEnabled(false) }
                            } else {
                                viewModel.setProtectionEnabled(true)
                            }
                        },
                        onLanguageChange = viewModel::setLanguage,
                        onRequestVpn = requestVpnFlow,
                        onOpenAccessibility = { SystemStatusHelper.openAccessibilitySettings(context) },
                        onRequestDeviceAdmin = {
                            adminLauncher.launch(SystemStatusHelper.createDeviceAdminIntent(context))
                        },
                        onOpenScanner = { currentTab = SunTab.SCANNER },
                        onOpenSettings = { currentTab = SunTab.SETTINGS },
                        contentPadding = screenPadding
                    )

                    SunTab.SCANNER -> ScannerScreen(
                        strings = strings,
                        searchState = searchState,
                        aiState = aiState,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onExecuteSearch = {
                            viewModel.executeSafeSearch { decision ->
                                BlockedActivity.launch(
                                    context = context,
                                    targetLabel = decision.displayTarget,
                                    layerLabel = decision.layer.value,
                                    categoryLabel = decision.category.value
                                )
                            }
                        },
                        onAnalyzeWithAi = viewModel::analyzeWithAi,
                        onSimulateBlockedScreen = {
                            viewModel.recordSimulatedBlock()
                            BlockedActivity.launch(
                                context = context,
                                targetLabel = "ex***eo (test)",
                                layerLabel = DetectionLayer.INCOGNITO_GUARD.value,
                                categoryLabel = "video"
                            )
                        },
                        contentPadding = screenPadding
                    )

                    SunTab.RULES -> RulesScreen(
                        strings = strings,
                        rules = rules,
                        onAddRule = viewModel::addRule,
                        onToggleRule = { id, enabled ->
                            if (!enabled) guardWithPin { viewModel.toggleRule(id, false) }
                            else viewModel.toggleRule(id, true)
                        },
                        onDeleteRule = { id -> guardWithPin { viewModel.deleteRule(id) } },
                        contentPadding = screenPadding
                    )

                    SunTab.SETTINGS -> SettingsScreen(
                        strings = strings,
                        settings = settings,
                        browsers = browsers,
                        events = recentEvents,
                        onLanguageChange = viewModel::setLanguage,
                        onIncognitoPolicyChange = { policy ->
                            if (policy == IncognitoPolicy.MONITOR_AND_BLOCK) {
                                guardWithPin { viewModel.setIncognitoPolicy(policy) }
                            } else {
                                viewModel.setIncognitoPolicy(policy)
                            }
                        },
                        onSafeSearchChange = { enabled ->
                            if (!enabled) guardWithPin { viewModel.setSafeSearchEnforced(false) }
                            else viewModel.setSafeSearchEnforced(true)
                        },
                        onZeroSuggestionChange = { enabled ->
                            if (!enabled) guardWithPin { viewModel.setZeroSuggestionLock(false) }
                            else viewModel.setZeroSuggestionLock(true)
                        },
                        onAntiTamperChange = { enabled ->
                            if (!enabled) guardWithPin { viewModel.setAntiTamperEnabled(false) }
                            else viewModel.setAntiTamperEnabled(true)
                        },
                        onBootAutoStartChange = viewModel::setBootAutoStart,
                        onRedirectSecondsChange = viewModel::setRedirectSeconds,
                        onSetupOrRemovePin = {
                            if (settings.pinEnabled) {
                                guardWithPin { viewModel.clearGuardianPin() }
                            } else {
                                showSetPinDialog = true
                            }
                        },
                        onClearLogs = { guardWithPin { viewModel.clearLogs() } },
                        contentPadding = screenPadding
                    )
                }
            }
        }
    }

    // Verify Guardian PIN dialog
    pendingPinAction?.let { action ->
        PinPromptDialog(
            title = strings.pinLockVerifyTitle,
            confirmLabel = strings.saveRule,
            cancelLabel = strings.cancel,
            errorText = pinError,
            onDismiss = {
                pendingPinAction = null
                pinError = null
            },
            onSubmit = { entered ->
                if (viewModel.verifyPin(entered)) {
                    pendingPinAction = null
                    pinError = null
                    action()
                } else {
                    pinError = strings.pinWrongError
                }
            }
        )
    }

    // Set Guardian PIN dialog
    if (showSetPinDialog) {
        PinPromptDialog(
            title = strings.pinLockSetTitle,
            confirmLabel = strings.saveRule,
            cancelLabel = strings.cancel,
            onDismiss = { showSetPinDialog = false },
            onSubmit = { newPin ->
                viewModel.setGuardianPin(newPin)
                showSetPinDialog = false
            }
        )
    }
}
