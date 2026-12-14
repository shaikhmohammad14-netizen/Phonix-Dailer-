package com.example.domain.model

enum class PhonixThemeMode(val storageKey: String) {
    MIDNIGHT_AMBER("midnight_amber"),
    CRYSTAL_LIGHT("crystal_light");

    companion object {
        fun fromStorageKey(value: String?): PhonixThemeMode {
            return entries.firstOrNull { it.storageKey == value } ?: MIDNIGHT_AMBER
        }
    }
}

enum class CallPresentationStyle(val storageKey: String) {
    AURORA("aurora"),
    PORTRAIT("portrait"),
    MINIMAL("minimal");

    companion object {
        fun fromStorageKey(value: String?): CallPresentationStyle {
            return entries.firstOrNull { it.storageKey == value } ?: AURORA
        }
    }
}

enum class CallFilter {
    ALL,
    MISSED,
    OUTGOING,
    INCOMING,
}

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
}

data class UserPreferences(
    val themeMode: PhonixThemeMode = PhonixThemeMode.MIDNIGHT_AMBER,
    val callPresentationStyle: CallPresentationStyle = CallPresentationStyle.AURORA,
    val hapticDialpadEnabled: Boolean = true,
    val preferredSimAccountId: String? = null,
    val favoriteContactIds: List<Long> = emptyList(),
)

data class PhoneAccountSummary(
    val id: String,
    val label: String,
    val slotIndex: Int?,
    val accentColorArgb: Int?,
)

data class ContactPhoneNumber(
    val number: String,
    val normalizedNumber: String,
    val label: String,
)

data class ContactSummary(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val primaryNumber: String?,
    val allNumbers: List<String> = listOfNotNull(primaryNumber),
    val photoUri: String? = null,
    val isStarred: Boolean = false,
)

data class ContactDetail(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val photoUri: String?,
    val isStarred: Boolean,
    val phoneNumbers: List<ContactPhoneNumber>,
)

data class CallLogEntry(
    val id: Long,
    val displayName: String?,
    val number: String,
    val direction: CallDirection,
    val timestampMillis: Long,
    val durationSeconds: Long,
    val phoneAccountLabel: String?,
    val groupedCount: Int = 1,
)
