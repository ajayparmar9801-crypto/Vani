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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.AccountStatus
import com.example.data.UserAccountRepository
import com.example.system.VaniCareStore
import com.example.system.VaniMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.AccountManagementScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.theme.VaaniTheme
import com.example.viewmodel.AccountProfileUiState
import com.example.viewmodel.AccountViewModel
import com.example.viewmodel.AssistantViewModel
import com.example.voice.AssistantLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab {
    ASSISTANT,
    SECURITY,
    ACCOUNT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            VaniRootApp()
        }
    }
}

@Composable
private fun VaniRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val careStore = remember(context) { VaniCareStore(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var loginLanguage by remember {
        mutableStateOf(AssistantLanguage.fromCode(careStore.getSelectedLanguageCode()))
    }
    var preLoginPolicyAccepted by remember { mutableStateOf(careStore.hasAcceptedPreLoginPolicy()) }
    var preLoginDataSaveEnabled by remember { mutableStateOf(careStore.isPreLoginDataSaveEnabled()) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        val appStrings = remember(loginLanguage) { stringsForLanguage(loginLanguage) }
        val layoutDir = if (loginLanguage == AssistantLanguage.ARABIC) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }

        CompositionLocalProvider(
            LocalAppStrings provides appStrings,
            LocalLayoutDirection provides layoutDir
        ) {
            VaaniTheme(elderMode = careStore.getSelectedMode() == VaniMode.ELDER) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawSpaceBackdrop()
                        .padding(
                            top = 24.dp,
                            bottom = 16.dp
                        )
                ) {
                    LoginScreen(
                        selectedLanguage = loginLanguage,
                        policyAccepted = preLoginPolicyAccepted,
                        dataSaveEnabled = preLoginDataSaveEnabled,
                        isSigningIn = isSigningIn,
                        authError = authError,
                        onSelectLanguage = { lang ->
                            loginLanguage = lang
                            careStore.setSelectedLanguageCode(lang.code)
                        },
                        onTogglePolicyAccepted = { accepted ->
                            preLoginPolicyAccepted = accepted
                            careStore.setAcceptedPreLoginPolicy(accepted)
                            if (accepted) authError = null
                        },
                        onToggleDataSave = { enabled ->
                            preLoginDataSaveEnabled = enabled
                            careStore.setPreLoginDataSaveEnabled(enabled)
                        },
                        onSignInClick = {
                            if (!preLoginPolicyAccepted) {
                                authError = appStrings.acceptPolicyRequiredError
                            } else {
                                isSigningIn = true
                                authError = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        currentUser = Firebase.auth.currentUser
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            }
                        },
                        onDismissError = { authError = null }
                    )
                }
            }
        }
    } else {
        key(signedInUser.uid) {
            AuthenticatedVaniApp(
                currentUserId = signedInUser.uid,
                userDisplayName = signedInUser.displayName ?: "",
                userEmail = signedInUser.email ?: "",
                careStore = careStore,
                credentialManager = credentialManager,
                onRefreshLoginPrefs = {
                    loginLanguage = AssistantLanguage.fromCode(careStore.getSelectedLanguageCode())
                    preLoginPolicyAccepted = careStore.hasAcceptedPreLoginPolicy()
                    preLoginDataSaveEnabled = careStore.isPreLoginDataSaveEnabled()
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedVaniApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    careStore: VaniCareStore,
    credentialManager: CredentialManager,
    onRefreshLoginPrefs: () -> Unit
) {
    val assistantViewModel: AssistantViewModel = viewModel(key = currentUserId)
    val accountViewModel: AccountViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AccountViewModel(UserAccountRepository(db), currentUserId)
            }
        }
    )

    val uiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by accountViewModel.profileState.collectAsStateWithLifecycle()
    val isAccountBusy by accountViewModel.isBusy.collectAsStateWithLifecycle()
    val accountError by accountViewModel.actionError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable(currentUserId) { mutableStateOf(AppTab.ASSISTANT) }

    LaunchedEffect(currentUserId) {
        accountViewModel.initializeProfileIfNeeded(
            displayName = userDisplayName,
            email = userEmail,
            privacyAccepted = careStore.hasAcceptedPreLoginPolicy(),
            dataSaveEnabled = careStore.isPreLoginDataSaveEnabled(),
            preferredLanguage = uiState.selectedLanguage.code,
            preferredMode = uiState.selectedMode.wireName
        )
    }

    LaunchedEffect(uiState.selectedLanguage, uiState.selectedMode) {
        accountViewModel.syncPreferencesIfAllowed(
            languageCode = uiState.selectedLanguage.code,
            modeWireName = uiState.selectedMode.wireName
        )
    }

    var pendingActionAfterMicPermission by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        assistantViewModel.updateMicPermission(granted)
        if (granted) {
            pendingActionAfterMicPermission?.invoke()
        }
        pendingActionAfterMicPermission = null
    }

    val runtimePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        val grantedAny = resultMap.values.any { it }
        assistantViewModel.onRuntimePermissionsResolved(grantedAny)
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        assistantViewModel.refreshDeviceAdminStatus()
    }

    fun ensureMicPermissionThen(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            assistantViewModel.updateMicPermission(true)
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
        assistantViewModel.updateMicPermission(initiallyGranted)
    }

    DisposableEffect(context) {
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                if (level >= 0 && scale > 0) {
                    assistantViewModel.updateBatteryPercent((level * 100) / scale)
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
                assistantViewModel.refreshDeviceAdminStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = currentTab != AppTab.ASSISTANT) {
        currentTab = AppTab.ASSISTANT
    }

    val appStrings = remember(uiState.selectedLanguage) {
        stringsForLanguage(uiState.selectedLanguage)
    }
    val layoutDir = if (uiState.selectedLanguage == AssistantLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    val profile = (profileState as? AccountProfileUiState.Success)?.profile
    val isDeactivated = AccountStatus.fromWire(profile?.accountStatus) == AccountStatus.DEACTIVATED

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides layoutDir
    ) {
        VaaniTheme(elderMode = uiState.selectedMode == VaniMode.ELDER) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .drawSpaceBackdrop()
            ) {
                val useNavigationRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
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
                                            contentDescription = appStrings.navAssistant
                                        )
                                    },
                                    label = { Text(appStrings.navAssistant, maxLines = 1) },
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
                                            contentDescription = appStrings.navSecurity
                                        )
                                    },
                                    label = { Text(appStrings.navSecurity, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_security_tab")
                                )
                                NavigationBarItem(
                                    selected = currentTab == AppTab.ACCOUNT,
                                    onClick = { currentTab = AppTab.ACCOUNT },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == AppTab.ACCOUNT) {
                                                Icons.Rounded.AccountCircle
                                            } else {
                                                Icons.Outlined.AccountCircle
                                            },
                                            contentDescription = appStrings.navAccount
                                        )
                                    },
                                    label = { Text(appStrings.navAccount, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_account_tab")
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
                                            contentDescription = appStrings.navAssistant
                                        )
                                    },
                                    label = { Text(appStrings.navAssistant, maxLines = 1) },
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
                                            contentDescription = appStrings.navSecurity
                                        )
                                    },
                                    label = { Text(appStrings.navSecurity, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("rail_security_tab")
                                )
                                NavigationRailItem(
                                    selected = currentTab == AppTab.ACCOUNT,
                                    onClick = { currentTab = AppTab.ACCOUNT },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == AppTab.ACCOUNT) {
                                                Icons.Rounded.AccountCircle
                                            } else {
                                                Icons.Outlined.AccountCircle
                                            },
                                            contentDescription = appStrings.navAccount
                                        )
                                    },
                                    label = { Text(appStrings.navAccount, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("rail_account_tab")
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 640.dp)
                                    .fillMaxSize()
                            ) {
                                when (currentTab) {
                                    AppTab.ASSISTANT -> {
                                        if (isDeactivated) {
                                            DeactivatedAccountGate(
                                                isBusy = isAccountBusy,
                                                onActivateClick = {
                                                    accountViewModel.setAccountStatus(AccountStatus.ACTIVE)
                                                },
                                                onOpenAccountTab = { currentTab = AppTab.ACCOUNT }
                                            )
                                        } else {
                                            AssistantScreen(
                                                uiState = uiState,
                                                snackbarHostState = snackbarHostState,
                                                onMicClick = {
                                                    ensureMicPermissionThen { assistantViewModel.onMicButtonTapped() }
                                                },
                                                onRequestMicPermission = {
                                                    ensureMicPermissionThen {}
                                                },
                                                onSendPrompt = assistantViewModel::sendPrompt,
                                                onQuickAction = assistantViewModel::triggerQuickAction,
                                                onSelectMode = assistantViewModel::selectMode,
                                                onSelectLanguage = assistantViewModel::selectLanguage,
                                                onAnalyzeStudyImage = assistantViewModel::analyzeStudyImage,
                                                onAddMedicineReminder = assistantViewModel::addMedicineReminder,
                                                onDeleteReminder = assistantViewModel::deleteReminder,
                                                onDismissTriggeredReminder = assistantViewModel::dismissTriggeredReminder,
                                                onSaveEmergencyContact = assistantViewModel::saveEmergencyContact,
                                                onSendSosWhatsApp = assistantViewModel::sendSosViaWhatsApp,
                                                onSendSosSms = assistantViewModel::sendSosViaSms,
                                                onCallEmergencyContact = assistantViewModel::callEmergencyContact,
                                                onDismissEmergencySos = assistantViewModel::dismissEmergencySos,
                                                onToggleFocusPause = assistantViewModel::togglePauseFocusMode,
                                                onStopFocusMode = assistantViewModel::stopFocusMode,
                                                onToggleVoiceOutput = assistantViewModel::toggleVoiceOutput,
                                                onReplayMessage = assistantViewModel::replayMessage,
                                                onClearConversation = assistantViewModel::clearConversation,
                                                onDismissError = assistantViewModel::dismissError,
                                                onDismissActionToast = assistantViewModel::dismissActionToast,
                                                onNavigateToSecurity = { currentTab = AppTab.SECURITY },
                                                onEnableDeviceAdmin = {
                                                    deviceAdminLauncher.launch(assistantViewModel.buildDeviceAdminIntent())
                                                },
                                                onDismissDeviceAdminPrompt = assistantViewModel::dismissDeviceAdminPrompt,
                                                onGrantRuntimePermissions = { perms ->
                                                    runtimePermissionsLauncher.launch(perms.toTypedArray())
                                                },
                                                onDismissPermissionRequest = assistantViewModel::dismissPermissionRequest,
                                                onSubmitPinForPendingAction = assistantViewModel::submitPinForPendingAction,
                                                onDismissPinChallenge = assistantViewModel::dismissPinChallenge
                                            )
                                        }
                                    }

                                    AppTab.SECURITY -> SecurityCenterScreen(
                                        uiState = uiState,
                                        onRequestMicPermission = {
                                            ensureMicPermissionThen {}
                                        },
                                        onStartEnrollment = {
                                            ensureMicPermissionThen { assistantViewModel.startEnrollment() }
                                        },
                                        onRecordEnrollmentSample = {
                                            ensureMicPermissionThen { assistantViewModel.recordEnrollmentSample() }
                                        },
                                        onCancelEnrollment = assistantViewModel::cancelEnrollment,
                                        onTestVoice = {
                                            ensureMicPermissionThen { assistantViewModel.testOwnerVoice() }
                                        },
                                        onDeleteVoiceprint = assistantViewModel::deleteVoiceprint,
                                        onToggleVoiceGuard = assistantViewModel::setVoiceGuardEnabled,
                                        onVerifyPin = assistantViewModel::verifyPin,
                                        onSelectSensitivity = assistantViewModel::setSensitivity,
                                        onEnableDeviceAdmin = {
                                            deviceAdminLauncher.launch(assistantViewModel.buildDeviceAdminIntent())
                                        },
                                        onDisableDeviceAdmin = assistantViewModel::disableDeviceAdmin,
                                        onLockScreenNow = assistantViewModel::lockScreenDirectly,
                                        onSaveOwnerPin = assistantViewModel::saveOwnerPin
                                    )

                                    AppTab.ACCOUNT -> AccountManagementScreen(
                                        profileState = profileState,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        isBusy = isAccountBusy,
                                        actionError = accountError,
                                        onDismissError = accountViewModel::clearFeedback,
                                        onAcceptPolicies = { saveEnabled ->
                                            careStore.setAcceptedPreLoginPolicy(true)
                                            accountViewModel.acceptPolicies(saveEnabled)
                                        },
                                        onToggleDataSave = { enabled ->
                                            careStore.setPreLoginDataSaveEnabled(enabled)
                                            accountViewModel.setDataSaveEnabled(enabled)
                                        },
                                        onActivateAccount = {
                                            accountViewModel.setAccountStatus(AccountStatus.ACTIVE)
                                        },
                                        onDeactivateAccount = {
                                            accountViewModel.setAccountStatus(AccountStatus.DEACTIVATED)
                                        },
                                        onDeleteAccountConfirmed = {
                                            accountViewModel.deleteAccountPermanently(
                                                activityContext = context,
                                                credentialManager = credentialManager,
                                                onLocalCleanup = {
                                                    assistantViewModel.clearAllLocalUserData()
                                                    onRefreshLoginPrefs()
                                                }
                                            )
                                        },
                                        onSignOut = {
                                            accountViewModel.signOut(credentialManager)
                                        }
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

@Composable
private fun DeactivatedAccountGate(
    isBusy: Boolean,
    onActivateClick: () -> Unit,
    onOpenAccountTab: () -> Unit
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PauseCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = strings.accountDeactivatedBannerTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.accountDeactivatedBannerDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onActivateClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("gate_activate_account_button")
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.activateAccountBtn)
                }
                OutlinedButton(
                    onClick = onOpenAccountTab,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("gate_open_account_button")
                ) {
                    Text(strings.navAccount)
                }
            }
        }
    }
}

@Composable
private fun Modifier.drawSpaceBackdrop(): Modifier {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val backgroundColor = MaterialTheme.colorScheme.background
    return this.drawBehind {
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
}
