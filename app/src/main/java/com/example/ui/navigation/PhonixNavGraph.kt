package com.example.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.PhonixApplication
import com.example.R
import com.example.data.contacts.ContactsLoadState
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.ContactSummary
import com.example.domain.model.UserPreferences
import com.example.platform.intents.SystemIntents
import com.example.telecom.CallController
import com.example.telecom.CallPlacementResult
import com.example.telecom.CallStatus
import com.example.telecom.CallingAccountsState
import com.example.telecom.TelecomCallSnapshot
import com.example.ui.DialerUiState
import com.example.ui.MainViewModel
import com.example.ui.activecall.ActiveCallScreen
import com.example.ui.call.CallActivity
import com.example.ui.call.DefaultDialerRealCallBanner
import com.example.ui.call.LiveActiveCallBar
import com.example.ui.callpreview.CallScreenPreviewStudio
import com.example.ui.components.PhonixAmbientBackdrop
import com.example.ui.components.PhonixFloatingBottomBar
import com.example.ui.components.PhonixNavigationRail
import com.example.ui.components.PrimaryTab
import com.example.ui.contactdetails.ContactDetailsScreen
import com.example.ui.contacts.ContactsScreen
import com.example.ui.favorites.FavoritesScreen
import com.example.ui.history.CallHistoryScreen
import com.example.ui.incoming.IncomingCallScreen
import com.example.ui.keypad.KeypadScreen
import com.example.ui.outgoing.OutgoingCallScreen
import com.example.ui.recents.RecentsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.simselection.SimSelectionScreen
import com.example.ui.themeselection.ThemeSelectionScreen
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixThemeTokens

@Composable
fun PhonixNavGraph(
    viewModel: MainViewModel,
    preferences: UserPreferences,
    uiState: DialerUiState,
    accountsState: CallingAccountsState,
    telecomSnapshot: TelecomCallSnapshot,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as PhonixApplication
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: PhonixRoutes.ROUTE_RECENTS
    val showPrimaryNav = currentRoute in PhonixRoutes.primaryTabRoutes

    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshSystemAndData()
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshSystemAndData()
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshSystemAndData()
        if (granted) {
            viewModel.retryPendingCallAfterPermissionGranted()
        }
    }

    var dismissedDefaultDialerBanner by rememberSaveable { mutableStateOf(false) }

    val requestDefaultDialer: () -> Unit = {
        val intent = app.defaultDialerManager.createRequestDefaultDialerIntent()
        if (intent != null) {
            defaultDialerLauncher.launch(intent)
        } else {
            SystemIntents.launchSafely(
                context,
                app.defaultDialerManager.createManageDefaultAppsSettingsIntent(),
            )
        }
    }

    val navigateToPrimaryTab: (PrimaryTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Handle external ACTION_DIAL / tel: intents cleanly by opening Keypad with pre-filled number
    LaunchedEffect(uiState.pendingExternalDialTabSwitch) {
        if (uiState.pendingExternalDialTabSwitch) {
            navigateToPrimaryTab(PrimaryTab.KEYPAD)
            viewModel.consumeExternalDialNavigation()
        }
    }

    val loadedContacts: List<ContactSummary> =
        (uiState.contactsState as? ContactsLoadState.Loaded)?.contacts.orEmpty()

    val orderedFavorites: List<ContactSummary> = remember(loadedContacts, preferences.favoriteContactIds) {
        if (loadedContacts.isEmpty() || preferences.favoriteContactIds.isEmpty()) {
            emptyList()
        } else {
            val byId = loadedContacts.associateBy { it.id }
            preferences.favoriteContactIds.mapNotNull { byId[it] }
        }
    }

    val activeSimLabel = remember(accountsState.accounts, preferences.preferredSimAccountId) {
        accountsState.accounts.firstOrNull { it.id == preferences.preferredSimAccountId }?.label
            ?: if (accountsState.accounts.size == 1) accountsState.accounts.first().label else null
    }

    val hasLiveCall = telecomSnapshot.allCalls.any { it.status != CallStatus.DISCONNECTED }
    val showDefaultDialerBanner = !hasLiveCall &&
        showPrimaryNav &&
        !dismissedDefaultDialerBanner &&
        uiState.defaultDialerStatus.isRoleSupported &&
        !uiState.defaultDialerStatus.isDefaultDialer

    PhonixAmbientBackdrop(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            val bottomDockPadding = if (showPrimaryNav && !useNavigationRail) {
                PaddingValues(bottom = PhonixDimens.FloatingDockHeight + 36.dp)
            } else {
                PaddingValues(bottom = 16.dp)
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Interactive Real Telecom Active Call Bar (shown ONLY during genuine live calls)
                if (hasLiveCall) {
                    LiveActiveCallBar(
                        snapshot = telecomSnapshot,
                        onOpenCallScreen = {
                            context.startActivity(CallActivity.createIntent(context))
                        },
                        onAnswer = {
                            val waitingId = telecomSnapshot.waitingCall?.id
                            if (waitingId != null) {
                                CallController.answerWaitingAndHoldCurrent()
                            } else {
                                CallController.answerCall()
                            }
                        },
                        onDecline = {
                            val waitingId = telecomSnapshot.waitingCall?.id
                            if (waitingId != null) {
                                CallController.rejectCall(waitingId)
                            } else {
                                CallController.rejectCall()
                            }
                        },
                        onToggleMute = { CallController.toggleMute() },
                        onToggleSpeaker = { CallController.toggleSpeaker() },
                        onEndCall = { CallController.disconnectCall() },
                    )
                } else if (showDefaultDialerBanner) {
                    DefaultDialerRealCallBanner(
                        onRequestDefaultDialer = requestDefaultDialer,
                        onDismiss = { dismissedDefaultDialerBanner = true },
                    )
                }

                Row(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (showPrimaryNav && useNavigationRail) {
                        PhonixNavigationRail(
                            currentRoute = currentRoute,
                            onSelectTab = navigateToPrimaryTab,
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = PhonixRoutes.ROUTE_RECENTS,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable(PhonixRoutes.ROUTE_RECENTS) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    RecentsScreen(
                                        themeMode = preferences.themeMode,
                                        activeSimLabel = activeSimLabel,
                                        searchQuery = uiState.recentsSearchQuery,
                                        selectedFilter = uiState.selectedRecentsFilter,
                                        favoriteContacts = orderedFavorites,
                                        callHistoryState = uiState.callHistoryState,
                                        onSearchQueryChanged = viewModel::onRecentsSearchChanged,
                                        onFilterSelected = viewModel::onRecentsFilterSelected,
                                        onCallNumber = { number -> viewModel.placeCall(number) },
                                        onOpenContactDetails = { id ->
                                            navController.navigate(PhonixRoutes.contactDetailsRoute(id))
                                        },
                                        onRequestDefaultDialer = requestDefaultDialer,
                                        onRequestCallLogPermission = {
                                            singlePermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                                        },
                                        onToggleTheme = viewModel::toggleThemeMode,
                                        onOpenSettings = { navController.navigate(PhonixRoutes.ROUTE_SETTINGS) },
                                        onOpenKeypad = { navigateToPrimaryTab(PrimaryTab.KEYPAD) },
                                        onOpenFullHistory = {
                                            navController.navigate(PhonixRoutes.ROUTE_CALL_HISTORY)
                                        },
                                        bottomContentPadding = bottomDockPadding,
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_CONTACTS) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    ContactsScreen(
                                        themeMode = preferences.themeMode,
                                        searchQuery = uiState.contactsSearchQuery,
                                        contactsState = uiState.contactsState,
                                        onSearchQueryChanged = viewModel::onContactsSearchChanged,
                                        onRequestContactsPermission = {
                                            singlePermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        },
                                        onOpenContactDetails = { id ->
                                            navController.navigate(PhonixRoutes.contactDetailsRoute(id))
                                        },
                                        onCallNumber = { number -> viewModel.placeCall(number) },
                                        onAddContact = {
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createAddContactIntent(),
                                            )
                                        },
                                        onToggleTheme = viewModel::toggleThemeMode,
                                        onOpenSettings = { navController.navigate(PhonixRoutes.ROUTE_SETTINGS) },
                                        bottomContentPadding = bottomDockPadding,
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_KEYPAD) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    KeypadScreen(
                                        themeMode = preferences.themeMode,
                                        dialedNumber = uiState.dialedNumber,
                                        hapticEnabled = preferences.hapticDialpadEnabled,
                                        contactsState = uiState.contactsState,
                                        availableAccounts = accountsState.accounts,
                                        preferredSimAccountId = preferences.preferredSimAccountId,
                                        callPlacementNotice = null,
                                        onKeyPressed = viewModel::onDialKeyPressed,
                                        onBackspace = viewModel::onDialBackspace,
                                        onClearAll = viewModel::onDialClear,
                                        onPasteNumber = viewModel::onPasteDialNumber,
                                        onSelectMatchedNumber = viewModel::onSetDialedNumber,
                                        onSaveNumberToContact = { number ->
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createAddContactIntent(number),
                                            )
                                        },
                                        onPlaceCall = { accountOverride ->
                                            viewModel.placeCall(accountIdOverride = accountOverride)
                                        },
                                        onRequestCallPermission = {
                                            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                        },
                                        onDismissCallNotice = viewModel::dismissCallPlacementNotice,
                                        onToggleTheme = viewModel::toggleThemeMode,
                                        onOpenSettings = { navController.navigate(PhonixRoutes.ROUTE_SETTINGS) },
                                        onOpenSimSelection = {
                                            navController.navigate(PhonixRoutes.ROUTE_SIM_SELECTION)
                                        },
                                        onOpenContacts = { navigateToPrimaryTab(PrimaryTab.CONTACTS) },
                                        bottomContentPadding = bottomDockPadding,
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_FAVORITES) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    FavoritesScreen(
                                        themeMode = preferences.themeMode,
                                        favoriteContacts = orderedFavorites,
                                        onCallNumber = { number -> viewModel.placeCall(number) },
                                        onOpenContactDetails = { id ->
                                            navController.navigate(PhonixRoutes.contactDetailsRoute(id))
                                        },
                                        onMoveUp = viewModel::moveFavoriteUp,
                                        onMoveDown = viewModel::moveFavoriteDown,
                                        onRemoveFavorite = viewModel::toggleFavorite,
                                        onToggleTheme = viewModel::toggleThemeMode,
                                        onOpenSettings = { navController.navigate(PhonixRoutes.ROUTE_SETTINGS) },
                                        onOpenContacts = { navigateToPrimaryTab(PrimaryTab.CONTACTS) },
                                        bottomContentPadding = bottomDockPadding,
                                    )
                                }
                            }

                            composable(
                                route = PhonixRoutes.ROUTE_CONTACT_DETAILS_PATTERN,
                                arguments = listOf(navArgument("contactId") { type = NavType.LongType }),
                            ) { entry ->
                                val contactId = entry.arguments?.getLong("contactId") ?: -1L
                                LaunchedEffect(contactId) {
                                    if (contactId >= 0L) viewModel.loadContactDetail(contactId)
                                }
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    ContactDetailsScreen(
                                        contact = uiState.selectedContactDetail?.takeIf { it.id == contactId },
                                        isFavorite = contactId in preferences.favoriteContactIds,
                                        callHistoryState = uiState.callHistoryState,
                                        onCallNumber = { number -> viewModel.placeCall(number) },
                                        onMessageNumber = { number ->
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createSendMessageIntent(number),
                                            )
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onShareContact = { name, number ->
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createShareContactIntent(name, number),
                                            )
                                        },
                                        onEditContact = { id, lookupKey ->
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createEditContactIntent(id, lookupKey),
                                            )
                                        },
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_CALL_HISTORY) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    CallHistoryScreen(
                                        selectedFilter = uiState.selectedHistoryFilter,
                                        callHistoryState = uiState.callHistoryState,
                                        canDeleteEntries = uiState.defaultDialerStatus.isDefaultDialer &&
                                            uiState.permissions.writeCallLogGranted,
                                        onFilterSelected = viewModel::onHistoryFilterSelected,
                                        onCallNumber = { number -> viewModel.placeCall(number) },
                                        onDeleteEntry = viewModel::deleteCallHistoryEntry,
                                        onRequestDefaultDialer = requestDefaultDialer,
                                        onRequestCallLogPermission = {
                                            singlePermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                                        },
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_INCOMING_CALL) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    IncomingCallScreen(
                                        call = telecomSnapshot.primaryCall?.takeIf {
                                            it.status == CallStatus.RINGING
                                        },
                                        presentationStyle = preferences.callPresentationStyle,
                                        onAnswer = { CallController.answerCall() },
                                        onDecline = { CallController.rejectCall() },
                                        onDeclineWithMessage = { message ->
                                            CallController.rejectCall(rejectWithMessage = true, message = message)
                                        },
                                        onCycleStyle = {
                                            val styles = CallPresentationStyle.entries
                                            val next = styles[(styles.indexOf(preferences.callPresentationStyle) + 1) % styles.size]
                                            viewModel.setCallPresentationStyle(next)
                                        },
                                        onToggleTheme = viewModel::toggleThemeMode,
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_OUTGOING_CALL) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    OutgoingCallScreen(
                                        call = telecomSnapshot.primaryCall,
                                        audioState = telecomSnapshot.audioState,
                                        availableAccounts = accountsState.accounts,
                                        onSelectAccount = { id ->
                                            app.phoneAccountRepository.getHandleById(id)?.let {
                                                CallController.selectPhoneAccount(it)
                                            }
                                        },
                                        onToggleMute = { CallController.toggleMute() },
                                        onToggleSpeaker = { CallController.toggleSpeaker() },
                                        onPlayDtmf = { digit -> CallController.playDtmf(digit) },
                                        onEndCall = { CallController.disconnectCall() },
                                        onBack = { navController.popBackStack() },
                                        presentationStyle = preferences.callPresentationStyle,
                                        onCycleStyle = {
                                            val styles = CallPresentationStyle.entries
                                            val next = styles[(styles.indexOf(preferences.callPresentationStyle) + 1) % styles.size]
                                            viewModel.setCallPresentationStyle(next)
                                        },
                                        onToggleTheme = viewModel::toggleThemeMode,
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_ACTIVE_CALL) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    ActiveCallScreen(
                                        call = telecomSnapshot.primaryCall,
                                        secondaryCall = telecomSnapshot.secondaryCall,
                                        audioState = telecomSnapshot.audioState,
                                        presentationStyle = preferences.callPresentationStyle,
                                        onToggleMute = { CallController.toggleMute() },
                                        onSelectAudioRoute = { route -> CallController.setAudioRoute(route) },
                                        onToggleHold = { CallController.toggleHold() },
                                        onSwapCalls = { CallController.swapCalls() },
                                        onMergeCalls = { CallController.mergeCalls() },
                                        onPlayDtmf = { digit -> CallController.playDtmf(digit) },
                                        onAddCall = { navigateToPrimaryTab(PrimaryTab.KEYPAD) },
                                        onEndCall = { CallController.disconnectCall() },
                                        onBack = { navController.popBackStack() },
                                        onCycleStyle = {
                                            val styles = CallPresentationStyle.entries
                                            val next = styles[(styles.indexOf(preferences.callPresentationStyle) + 1) % styles.size]
                                            viewModel.setCallPresentationStyle(next)
                                        },
                                        onToggleTheme = viewModel::toggleThemeMode,
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_SETTINGS) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    SettingsScreen(
                                        preferences = preferences,
                                        defaultDialerStatus = uiState.defaultDialerStatus,
                                        permissions = uiState.permissions,
                                        canUseFullScreenIntent = uiState.canUseFullScreenIntent,
                                        detectedSimCount = accountsState.accounts.size,
                                        onBack = { navController.popBackStack() },
                                        onOpenThemeSelection = {
                                            navController.navigate(PhonixRoutes.ROUTE_THEME_SELECTION)
                                        },
                                        onOpenSimSelection = {
                                            navController.navigate(PhonixRoutes.ROUTE_SIM_SELECTION)
                                        },
                                        onOpenCallScreenPreview = {
                                            navController.navigate(PhonixRoutes.ROUTE_CALL_SCREEN_PREVIEW)
                                        },
                                        onHapticToggle = viewModel::setHapticDialpadEnabled,
                                        onRequestDefaultDialer = requestDefaultDialer,
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                singlePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                SystemIntents.launchSafely(
                                                    context,
                                                    app.callNotificationManager.createFullScreenIntentSettingsIntent(),
                                                )
                                            }
                                        },
                                        onOpenFullScreenIntentSettings = {
                                            SystemIntents.launchSafely(
                                                context,
                                                app.callNotificationManager.createFullScreenIntentSettingsIntent(),
                                            )
                                        },
                                        onOpenAppPermissionsSettings = {
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createAppDetailsSettingsIntent(context),
                                            )
                                        },
                                        onOpenRestoreDefaultDialerSettings = {
                                            SystemIntents.launchSafely(
                                                context,
                                                app.defaultDialerManager.createManageDefaultAppsSettingsIntent(),
                                            )
                                        },
                                        onOpenAccessibilitySettings = {
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createAccessibilitySettingsIntent(),
                                            )
                                        },
                                        onOpenSystemCallingSettings = {
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createCallingAccountsSettingsIntent(),
                                            )
                                        },
                                        onClearLocalPreferences = viewModel::clearLocalPreferences,
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_SIM_SELECTION) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    SimSelectionScreen(
                                        accountsState = accountsState,
                                        preferredSimAccountId = preferences.preferredSimAccountId,
                                        onSelectPreferredSim = viewModel::setPreferredSimAccount,
                                        onRequestPhoneStatePermission = {
                                            singlePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                        },
                                        onOpenSystemCallingAccounts = {
                                            SystemIntents.launchSafely(
                                                context,
                                                SystemIntents.createCallingAccountsSettingsIntent(),
                                            )
                                        },
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_THEME_SELECTION) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                    ThemeSelectionScreen(
                                        selectedTheme = preferences.themeMode,
                                        selectedCallStyle = preferences.callPresentationStyle,
                                        onSelectTheme = viewModel::setThemeMode,
                                        onSelectCallStyle = viewModel::setCallPresentationStyle,
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }

                            composable(PhonixRoutes.ROUTE_CALL_SCREEN_PREVIEW) {
                                CallScreenPreviewStudio(
                                    themeMode = preferences.themeMode,
                                    presentationStyle = preferences.callPresentationStyle,
                                    onToggleTheme = viewModel::toggleThemeMode,
                                    onSelectPresentationStyle = viewModel::setCallPresentationStyle,
                                    onExit = { navController.popBackStack() },
                                )
                            }
                        }

                        if (showPrimaryNav && !useNavigationRail) {
                            PhonixFloatingBottomBar(
                                currentRoute = currentRoute,
                                onSelectTab = navigateToPrimaryTab,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }
    }

    // Global real-call placement outcome / permission dialog across Keypad, Recents, Contacts & Favorites
    val notice = uiState.callPlacementNotice
    if (notice != null && notice !is CallPlacementResult.Placed) {
        val phonixColors = PhonixThemeTokens.colors
        val isMissingPermission = notice is CallPlacementResult.MissingCallPermission
        val title = when (notice) {
            CallPlacementResult.MissingCallPermission -> stringResource(id = R.string.keypad_call_permission_title)
            CallPlacementResult.EmptyNumber -> stringResource(id = R.string.keypad_title)
            CallPlacementResult.DelegatedToSystemEmergency -> stringResource(id = R.string.keypad_title)
            else -> stringResource(id = R.string.keypad_call_failed_title)
        }
        val body = when (notice) {
            CallPlacementResult.MissingCallPermission -> stringResource(id = R.string.keypad_call_permission_body)
            CallPlacementResult.EmptyNumber -> stringResource(id = R.string.keypad_enter_number_first)
            CallPlacementResult.TelecomUnavailable -> stringResource(id = R.string.keypad_telecom_unavailable)
            CallPlacementResult.DelegatedToSystemEmergency -> stringResource(id = R.string.keypad_emergency_delegated)
            is CallPlacementResult.Failed -> notice.reason
            CallPlacementResult.Placed -> ""
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissCallPlacementNotice,
            title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(text = body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                if (isMissingPermission) {
                    TextButton(
                        onClick = {
                            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                        },
                        modifier = Modifier.testTag("global_grant_call_permission_button"),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_grant_permission),
                            color = phonixColors.amberGlow,
                        )
                    }
                } else {
                    TextButton(
                        onClick = viewModel::dismissCallPlacementNotice,
                        modifier = Modifier.testTag("global_call_notice_dismiss_button"),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_close),
                            color = phonixColors.amberGlow,
                        )
                    }
                }
            },
            dismissButton = if (isMissingPermission) {
                {
                    TextButton(onClick = viewModel::dismissCallPlacementNotice) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                }
            } else {
                null
            },
        )
    }
}
