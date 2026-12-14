package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.permissions.PermissionMatrix
import com.example.core.permissions.RuntimePermissionSnapshot
import com.example.data.callhistory.CallHistoryLoadState
import com.example.data.callhistory.CallHistoryRepository
import com.example.data.contacts.ContactsLoadState
import com.example.data.contacts.ContactsRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.CallFilter
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.ContactDetail
import com.example.domain.model.PhonixThemeMode
import com.example.domain.model.UserPreferences
import com.example.platform.notifications.CallNotificationManager
import com.example.telecom.CallController
import com.example.telecom.CallPlacementResult
import com.example.telecom.CallingAccountsState
import com.example.telecom.DefaultDialerManager
import com.example.telecom.DefaultDialerStatus
import com.example.telecom.PhoneAccountRepository
import com.example.telecom.TelecomCallSnapshot
import com.example.telecom.TelecomRepository
import com.example.util.DialStringFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DialerUiState(
    val dialedNumber: String = "",
    val recentsSearchQuery: String = "",
    val contactsSearchQuery: String = "",
    val selectedRecentsFilter: CallFilter = CallFilter.ALL,
    val selectedHistoryFilter: CallFilter = CallFilter.ALL,
    val callPlacementNotice: CallPlacementResult? = null,
    val pendingExternalDialTabSwitch: Boolean = false,
    val defaultDialerStatus: DefaultDialerStatus = DefaultDialerStatus(
        isDefaultDialer = false,
        isRoleSupported = false,
        packageName = "",
    ),
    val permissions: RuntimePermissionSnapshot = RuntimePermissionSnapshot(),
    val canUseFullScreenIntent: Boolean = true,
    val contactsState: ContactsLoadState = ContactsLoadState.PermissionRequired,
    val callHistoryState: CallHistoryLoadState = CallHistoryLoadState.DefaultDialerRequired,
    val selectedContactDetail: ContactDetail? = null,
)

class MainViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val defaultDialerManager: DefaultDialerManager,
    private val phoneAccountRepository: PhoneAccountRepository,
    private val telecomRepository: TelecomRepository,
    private val contactsRepository: ContactsRepository,
    private val callHistoryRepository: CallHistoryRepository,
    private val callNotificationManager: CallNotificationManager,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    val callingAccountsState: StateFlow<CallingAccountsState> = phoneAccountRepository.state

    val telecomCallSnapshot: StateFlow<TelecomCallSnapshot> = CallController.snapshot

    private val _uiState = MutableStateFlow(DialerUiState())
    val uiState: StateFlow<DialerUiState> = _uiState.asStateFlow()

    init {
        refreshSystemAndData()
    }

    fun refreshSystemAndData() {
        val roleStatus = defaultDialerManager.currentStatus()
        val permSnapshot = PermissionMatrix.snapshot(appContext)
        val fullScreenAllowed = callNotificationManager.canUseFullScreenIntent()
        phoneAccountRepository.refresh()

        _uiState.update {
            it.copy(
                defaultDialerStatus = roleStatus,
                permissions = permSnapshot,
                canUseFullScreenIntent = fullScreenAllowed,
            )
        }
        refreshContacts()
        refreshCallHistory()
    }

    fun refreshContacts() {
        viewModelScope.launch {
            if (_uiState.value.contactsState !is ContactsLoadState.Loaded) {
                _uiState.update { it.copy(contactsState = ContactsLoadState.Loading) }
            }
            val result = contactsRepository.loadContacts()
            _uiState.update { it.copy(contactsState = result) }
        }
    }

    fun refreshCallHistory() {
        viewModelScope.launch {
            if (_uiState.value.callHistoryState !is CallHistoryLoadState.Loaded) {
                _uiState.update { it.copy(callHistoryState = CallHistoryLoadState.Loading) }
            }
            val result = callHistoryRepository.loadCallHistory()
            _uiState.update { it.copy(callHistoryState = result) }
        }
    }

    fun loadContactDetail(contactId: Long) {
        viewModelScope.launch {
            val detail = contactsRepository.loadContactDetail(contactId)
            _uiState.update { it.copy(selectedContactDetail = detail) }
        }
    }

    fun deleteCallHistoryEntry(entryId: Long) {
        viewModelScope.launch {
            val deleted = callHistoryRepository.deleteEntry(entryId)
            if (deleted) {
                refreshCallHistory()
            }
        }
    }

    fun setThemeMode(themeMode: PhonixThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun toggleThemeMode() {
        val next = when (userPreferences.value.themeMode) {
            PhonixThemeMode.MIDNIGHT_AMBER -> PhonixThemeMode.CRYSTAL_LIGHT
            PhonixThemeMode.CRYSTAL_LIGHT -> PhonixThemeMode.MIDNIGHT_AMBER
        }
        setThemeMode(next)
    }

    fun setCallPresentationStyle(style: CallPresentationStyle) {
        viewModelScope.launch {
            preferencesRepository.setCallPresentationStyle(style)
        }
    }

    fun setHapticDialpadEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHapticDialpadEnabled(enabled)
        }
    }

    fun setPreferredSimAccount(accountId: String?) {
        viewModelScope.launch {
            preferencesRepository.setPreferredSimAccountId(accountId)
        }
    }

    fun toggleFavorite(contactId: Long) {
        viewModelScope.launch {
            val current = userPreferences.value.favoriteContactIds
            val updated = if (contactId in current) {
                current.filterNot { it == contactId }
            } else {
                current + contactId
            }
            preferencesRepository.setFavoriteContactIds(updated)
        }
    }

    fun moveFavoriteUp(contactId: Long) {
        viewModelScope.launch {
            val current = userPreferences.value.favoriteContactIds.toMutableList()
            val idx = current.indexOf(contactId)
            if (idx > 0) {
                val item = current.removeAt(idx)
                current.add(idx - 1, item)
                preferencesRepository.setFavoriteContactIds(current)
            }
        }
    }

    fun moveFavoriteDown(contactId: Long) {
        viewModelScope.launch {
            val current = userPreferences.value.favoriteContactIds.toMutableList()
            val idx = current.indexOf(contactId)
            if (idx >= 0 && idx < current.lastIndex) {
                val item = current.removeAt(idx)
                current.add(idx + 1, item)
                preferencesRepository.setFavoriteContactIds(current)
            }
        }
    }

    fun clearLocalPreferences() {
        viewModelScope.launch {
            preferencesRepository.clearAllAppData()
        }
    }

    fun onDialKeyPressed(symbol: String) {
        _uiState.update { state ->
            state.copy(
                dialedNumber = DialStringFormatter.appendSymbol(state.dialedNumber, symbol),
                callPlacementNotice = null,
            )
        }
    }

    fun onDialBackspace() {
        _uiState.update { state ->
            state.copy(
                dialedNumber = DialStringFormatter.deleteLast(state.dialedNumber),
                callPlacementNotice = null,
            )
        }
    }

    fun onDialClear() {
        _uiState.update { state ->
            state.copy(
                dialedNumber = "",
                callPlacementNotice = null,
            )
        }
    }

    fun onPasteDialNumber(rawText: String) {
        val cleaned = DialStringFormatter.sanitizePasted(rawText)
        if (cleaned.isNotEmpty()) {
            _uiState.update { it.copy(dialedNumber = cleaned, callPlacementNotice = null) }
        }
    }

    fun onSetDialedNumber(number: String) {
        val cleaned = DialStringFormatter.sanitizePasted(number)
        _uiState.update { it.copy(dialedNumber = cleaned, callPlacementNotice = null) }
    }

    fun onExternalDialIntent(rawNumber: String?) {
        val cleaned = rawNumber?.let { DialStringFormatter.sanitizePasted(it) }.orEmpty()
        _uiState.update {
            it.copy(
                dialedNumber = if (cleaned.isNotEmpty()) cleaned else it.dialedNumber,
                pendingExternalDialTabSwitch = true,
            )
        }
    }

    fun consumeExternalDialNavigation() {
        _uiState.update { it.copy(pendingExternalDialTabSwitch = false) }
    }

    private var pendingCallNumber: String? = null
    private var pendingCallAccountId: String? = null

    fun placeCall(number: String = _uiState.value.dialedNumber, accountIdOverride: String? = null) {
        val accountId = accountIdOverride ?: userPreferences.value.preferredSimAccountId
        val result = telecomRepository.placeCall(number, accountId)
        if (result is CallPlacementResult.MissingCallPermission) {
            pendingCallNumber = number
            pendingCallAccountId = accountId
            _uiState.update { it.copy(callPlacementNotice = result) }
        } else if (result !is CallPlacementResult.Placed) {
            pendingCallNumber = null
            pendingCallAccountId = null
            _uiState.update { it.copy(callPlacementNotice = result) }
        } else {
            pendingCallNumber = null
            pendingCallAccountId = null
            _uiState.update { it.copy(callPlacementNotice = null) }
        }
    }

    fun retryPendingCallAfterPermissionGranted() {
        val pending = pendingCallNumber ?: return
        val accountId = pendingCallAccountId
        pendingCallNumber = null
        pendingCallAccountId = null
        placeCall(number = pending, accountIdOverride = accountId)
    }

    fun dismissCallPlacementNotice() {
        pendingCallNumber = null
        pendingCallAccountId = null
        _uiState.update { it.copy(callPlacementNotice = null) }
    }

    fun onRecentsSearchChanged(query: String) {
        _uiState.update { it.copy(recentsSearchQuery = query) }
    }

    fun onContactsSearchChanged(query: String) {
        _uiState.update { it.copy(contactsSearchQuery = query) }
    }

    fun onRecentsFilterSelected(filter: CallFilter) {
        _uiState.update { it.copy(selectedRecentsFilter = filter) }
    }

    fun onHistoryFilterSelected(filter: CallFilter) {
        _uiState.update { it.copy(selectedHistoryFilter = filter) }
    }

    class Factory(
        private val appContext: Context,
        private val preferencesRepository: UserPreferencesRepository,
        private val defaultDialerManager: DefaultDialerManager,
        private val phoneAccountRepository: PhoneAccountRepository,
        private val telecomRepository: TelecomRepository,
        private val contactsRepository: ContactsRepository,
        private val callHistoryRepository: CallHistoryRepository,
        private val callNotificationManager: CallNotificationManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(
                    appContext = appContext,
                    preferencesRepository = preferencesRepository,
                    defaultDialerManager = defaultDialerManager,
                    phoneAccountRepository = phoneAccountRepository,
                    telecomRepository = telecomRepository,
                    contactsRepository = contactsRepository,
                    callHistoryRepository = callHistoryRepository,
                    callNotificationManager = callNotificationManager,
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
