package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.system.VaniMode
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.theme.VaaniTheme
import com.example.viewmodel.AssistantViewModel

private enum class AppTab {
    ASSISTANT,
    SECURITY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: AssistantViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val snackbarHostState = remember { SnackbarHostState() }
            var currentTab by rememberSaveable { mutableStateOf(AppTab.ASSISTANT) }

            var pendingActionAfterMicPermission by remember { mutableStateOf<(() -> Unit)?>(null) }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.updateMicPermission(granted)
                if (granted) {
                    pendingActionAfterMicPermission?.invoke()
                }
                pendingActionAfterMicPermission = null
            }

            val runtimePermissionsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { resultMap ->
                val grantedAny = resultMap.values.any { it }
                viewModel.onRuntimePermissionsResolved(grantedAny)
            }

            val deviceAdminLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshDeviceAdminStatus()
            }

            fun ensureMicPermissionThen(action: () -> Unit) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.updateMicPermission(true)
                    action()
                } else {
                    pendingActionAfterMicPermission = action
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            LaunchedEffect(Unit) {
                val initiallyGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.updateMicPermission(initiallyGranted)
            }

            DisposableEffect(context) {
                val batteryReceiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                        if (level >= 0 && scale > 0) {
                            viewModel.updateBatteryPercent((level * 100) / scale)
                        }
                    }
                }
                context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                onDispose {
                    runCatching { context.unregisterReceiver(batteryReceiver) }
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshDeviceAdminStatus()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            BackHandler(enabled = currentTab == AppTab.SECURITY) {
                currentTab = AppTab.ASSISTANT
            }

            VaaniTheme(elderMode = uiState.selectedMode == VaniMode.ELDER) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val tertiaryColor = MaterialTheme.colorScheme.tertiary
                val backgroundColor = MaterialTheme.colorScheme.background

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(color = backgroundColor)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        secondaryColor.copy(alpha = 0.18f),
                                        primaryColor.copy(alpha = 0.08f),
                                        tertiaryColor.copy(alpha = 0.04f),
                                        backgroundColor.copy(alpha = 0f)
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.28f),
                                    radius = size.maxDimension * 0.55f
                                )
                            )
                        }
                ) {
                    val useNavigationRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useNavigationRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    NavigationBarItem(
                                        selected = currentTab == AppTab.ASSISTANT,
                                        onClick = { currentTab = AppTab.ASSISTANT },
                                        icon = {
                                            Icon(
                                                imageVector = if (currentTab == AppTab.ASSISTANT) {
                                                    Icons.Rounded.Mic
                                                } else {
                                                    Icons.Outlined.Mic
                                                },
                                                contentDescription = stringResource(id = R.string.nav_assistant)
                                            )
                                        },
                                        label = { Text(stringResource(id = R.string.nav_assistant)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("nav_assistant_tab")
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == AppTab.SECURITY,
                                        onClick = { currentTab = AppTab.SECURITY },
                                        icon = {
                                            Icon(
                                                imageVector = if (currentTab == AppTab.SECURITY) {
                                                    Icons.Rounded.Shield
                                                } else {
                                                    Icons.Outlined.Shield
                                                },
                                                contentDescription = stringResource(id = R.string.nav_security)
                                            )
                                        },
                                        label = { Text(stringResource(id = R.string.nav_security)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("nav_security_tab")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavigationRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    NavigationRailItem(
                                        selected = currentTab == AppTab.ASSISTANT,
                                        onClick = { currentTab = AppTab.ASSISTANT },
                                        icon = {
                                            Icon(
                                                imageVector = if (currentTab == AppTab.ASSISTANT) {
                                                    Icons.Rounded.Mic
                                                } else {
                                                    Icons.Outlined.Mic
                                                },
                                                contentDescription = stringResource(id = R.string.nav_assistant)
                                            )
                                        },
                                        label = { Text(stringResource(id = R.string.nav_assistant)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("rail_assistant_tab")
                                    )
                                    NavigationRailItem(
                                        selected = currentTab == AppTab.SECURITY,
                                        onClick = { currentTab = AppTab.SECURITY },
                                        icon = {
                                            Icon(
                                                imageVector = if (currentTab == AppTab.SECURITY) {
                                                    Icons.Rounded.Shield
                                                } else {
                                                    Icons.Outlined.Shield
                                                },
                                                contentDescription = stringResource(id = R.string.nav_security)
                                            )
                                        },
                                        label = { Text(stringResource(id = R.string.nav_security)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("rail_security_tab")
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                                    when (currentTab) {
                                        AppTab.ASSISTANT -> AssistantScreen(
                                            uiState = uiState,
                                            snackbarHostState = snackbarHostState,
                                            onMicClick = {
                                                ensureMicPermissionThen { viewModel.onMicButtonTapped() }
                                            },
                                            onRequestMicPermission = {
                                                ensureMicPermissionThen {}
                                            },
                                            onSendPrompt = viewModel::sendPrompt,
                                            onQuickAction = viewModel::triggerQuickAction,
                                            onSelectMode = viewModel::selectMode,
                                            onSelectLanguage = viewModel::selectLanguage,
                                            onAnalyzeStudyImage = viewModel::analyzeStudyImage,
                                            onAddMedicineReminder = viewModel::addMedicineReminder,
                                            onDeleteReminder = viewModel::deleteReminder,
                                            onDismissTriggeredReminder = viewModel::dismissTriggeredReminder,
                                            onSaveEmergencyContact = viewModel::saveEmergencyContact,
                                            onSendSosWhatsApp = viewModel::sendSosViaWhatsApp,
                                            onSendSosSms = viewModel::sendSosViaSms,
                                            onCallEmergencyContact = viewModel::callEmergencyContact,
                                            onDismissEmergencySos = viewModel::dismissEmergencySos,
                                            onToggleFocusPause = viewModel::togglePauseFocusMode,
                                            onStopFocusMode = viewModel::stopFocusMode,
                                            onToggleVoiceOutput = viewModel::toggleVoiceOutput,
                                            onReplayMessage = viewModel::replayMessage,
                                            onClearConversation = viewModel::clearConversation,
                                            onDismissError = viewModel::dismissError,
                                            onDismissActionToast = viewModel::dismissActionToast,
                                            onNavigateToSecurity = { currentTab = AppTab.SECURITY },
                                            onEnableDeviceAdmin = {
                                                deviceAdminLauncher.launch(viewModel.buildDeviceAdminIntent())
                                            },
                                            onDismissDeviceAdminPrompt = viewModel::dismissDeviceAdminPrompt,
                                            onGrantRuntimePermissions = { perms ->
                                                runtimePermissionsLauncher.launch(perms.toTypedArray())
                                            },
                                            onDismissPermissionRequest = viewModel::dismissPermissionRequest,
                                            onSubmitPinForPendingAction = viewModel::submitPinForPendingAction,
                                            onDismissPinChallenge = viewModel::dismissPinChallenge
                                        )

                                        AppTab.SECURITY -> SecurityCenterScreen(
                                            uiState = uiState,
                                            onRequestMicPermission = {
                                                ensureMicPermissionThen {}
                                            },
                                            onStartEnrollment = {
                                                ensureMicPermissionThen { viewModel.startEnrollment() }
                                            },
                                            onRecordEnrollmentSample = {
                                                ensureMicPermissionThen { viewModel.recordEnrollmentSample() }
                                            },
                                            onCancelEnrollment = viewModel::cancelEnrollment,
                                            onTestVoice = {
                                                ensureMicPermissionThen { viewModel.testOwnerVoice() }
                                            },
                                            onDeleteVoiceprint = viewModel::deleteVoiceprint,
                                            onToggleVoiceGuard = viewModel::setVoiceGuardEnabled,
                                            onVerifyPin = viewModel::verifyPin,
                                            onSelectSensitivity = viewModel::setSensitivity,
                                            onEnableDeviceAdmin = {
                                                deviceAdminLauncher.launch(viewModel.buildDeviceAdminIntent())
                                            },
                                            onDisableDeviceAdmin = viewModel::disableDeviceAdmin,
                                            onLockScreenNow = viewModel::lockScreenDirectly,
                                            onSaveOwnerPin = viewModel::saveOwnerPin
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
