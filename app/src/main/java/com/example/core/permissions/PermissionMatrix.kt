package com.example.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PlannedPermissionItem(
    val permissionName: String,
    val feature: String,
    val whenRequested: String,
    val androidVersion: String,
    val requiresDefaultDialerRole: Boolean,
    val fallbackIfDenied: String,
    val declaredInManifest: Boolean,
)

data class RuntimePermissionSnapshot(
    val callPhoneGranted: Boolean = false,
    val readPhoneStateGranted: Boolean = false,
    val readContactsGranted: Boolean = false,
    val readCallLogGranted: Boolean = false,
    val writeCallLogGranted: Boolean = false,
    val postNotificationsGranted: Boolean = true,
)

object PermissionMatrix {
    val declaredPermissions: List<PlannedPermissionItem> = listOf(
        PlannedPermissionItem(
            permissionName = Manifest.permission.CALL_PHONE,
            feature = "Direct outgoing call placement",
            whenRequested = "When tapping Call on the keypad, contact, or history",
            androidVersion = "Android 7.0+ (API 24+)",
            requiresDefaultDialerRole = false,
            fallbackIfDenied = "Explains permission need and avoids silent failure; emergency numbers still open system dialer",
            declaredInManifest = true,
        ),
        PlannedPermissionItem(
            permissionName = Manifest.permission.READ_PHONE_STATE,
            feature = "Dynamic SIM & calling account discovery",
            whenRequested = "When opening SIM Selection or inspecting multi-SIM routing",
            androidVersion = "Android 7.0+ (API 24+)",
            requiresDefaultDialerRole = false,
            fallbackIfDenied = "Uses Android system default calling account without listing SIM labels",
            declaredInManifest = true,
        ),
        PlannedPermissionItem(
            permissionName = Manifest.permission.READ_CONTACTS,
            feature = "Contacts list, Contact Details, Favorites, T9 keypad matching, and caller display name",
            whenRequested = "When user explicitly grants Contacts access on Contacts/Favorites",
            androidVersion = "Android 7.0+ (API 24+)",
            requiresDefaultDialerRole = false,
            fallbackIfDenied = "Dial pad still works for direct number entry; Contacts shows clear limited-mode prompt",
            declaredInManifest = true,
        ),
        PlannedPermissionItem(
            permissionName = Manifest.permission.READ_CALL_LOG,
            feature = "Recents & Call History",
            whenRequested = "ONLY after PHONIX is actively set as the Default Phone app and user grants Call Log access",
            androidVersion = "Android 7.0+ (API 24+)",
            requiresDefaultDialerRole = true,
            fallbackIfDenied = "Recents & History show honest unavailable/permission-required state with zero reads",
            declaredInManifest = true,
        ),
        PlannedPermissionItem(
            permissionName = Manifest.permission.WRITE_CALL_LOG,
            feature = "Delete individual call log entry after user confirmation",
            whenRequested = "ONLY after PHONIX is Default Phone app and user explicitly confirms deleting an entry",
            androidVersion = "Android 7.0+ (API 24+)",
            requiresDefaultDialerRole = true,
            fallbackIfDenied = "Delete action is unavailable; call history remains read-only",
            declaredInManifest = true,
        ),
        PlannedPermissionItem(
            permissionName = Manifest.permission.POST_NOTIFICATIONS,
            feature = "Incoming and ongoing call notifications",
            whenRequested = "When enabling Default Phone / Call notifications on Android 13+",
            androidVersion = "Android 13+ (API 33+)",
            requiresDefaultDialerRole = false,
            fallbackIfDenied = "Live calls still open CallActivity when foregrounded; Settings explains notification requirement",
            declaredInManifest = true,
        ),
        PlannedPermissionItem(
            permissionName = Manifest.permission.USE_FULL_SCREEN_INTENT,
            feature = "Incoming call display over lock screen",
            whenRequested = "Install-time on API 29–33; user-managed via system settings on Android 14+ if revoked",
            androidVersion = "Android 10+ (API 29+)",
            requiresDefaultDialerRole = true,
            fallbackIfDenied = "Falls back safely to a standard high-priority CATEGORY_CALL notification with Answer/Decline actions and Settings shortcut",
            declaredInManifest = true,
        ),
    )

    fun snapshot(context: Context): RuntimePermissionSnapshot {
        fun granted(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        return RuntimePermissionSnapshot(
            callPhoneGranted = granted(Manifest.permission.CALL_PHONE),
            readPhoneStateGranted = granted(Manifest.permission.READ_PHONE_STATE),
            readContactsGranted = granted(Manifest.permission.READ_CONTACTS),
            readCallLogGranted = granted(Manifest.permission.READ_CALL_LOG),
            writeCallLogGranted = granted(Manifest.permission.WRITE_CALL_LOG),
            postNotificationsGranted = notificationsGranted,
        )
    }
}
