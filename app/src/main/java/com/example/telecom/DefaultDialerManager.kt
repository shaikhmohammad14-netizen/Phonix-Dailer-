package com.example.telecom

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager

data class DefaultDialerStatus(
    val isDefaultDialer: Boolean,
    val isRoleSupported: Boolean,
    val packageName: String,
)

class DefaultDialerManager(private val context: Context) {

    fun currentStatus(): DefaultDialerStatus {
        val pkg = context.packageName
        val telecomManager = context.getSystemService(TelecomManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            val available = roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) == true
            val held = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true ||
                telecomManager?.defaultDialerPackage == pkg
            return DefaultDialerStatus(
                isDefaultDialer = held,
                isRoleSupported = available,
                packageName = pkg,
            )
        }
        val isDefault = telecomManager?.defaultDialerPackage == pkg
        return DefaultDialerStatus(
            isDefaultDialer = isDefault,
            isRoleSupported = telecomManager != null,
            packageName = pkg,
        )
    }

    fun createRequestDefaultDialerIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
            if (!roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) return null
            return roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
        }
        @Suppress("DEPRECATION")
        return Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
            putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
        }
    }

    fun createManageDefaultAppsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
