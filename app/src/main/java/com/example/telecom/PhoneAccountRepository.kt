package com.example.telecom

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.example.domain.model.PhoneAccountSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CallingAccountsState(
    val accounts: List<PhoneAccountSummary> = emptyList(),
    val permissionRequired: Boolean = false,
    val telecomUnavailable: Boolean = false,
)

class PhoneAccountRepository(private val context: Context) {

    private val _state = MutableStateFlow(CallingAccountsState())
    val state: StateFlow<CallingAccountsState> = _state.asStateFlow()

    private val handlesById = mutableMapOf<String, PhoneAccountHandle>()

    fun refresh() {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
        if (telecomManager == null) {
            handlesById.clear()
            _state.value = CallingAccountsState(telecomUnavailable = true)
            return
        }

        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPhoneState) {
            handlesById.clear()
            _state.value = CallingAccountsState(permissionRequired = true)
            return
        }

        try {
            val subscriptionSlotMap = readSubscriptionSlotMap()
            val capableHandles = telecomManager.callCapablePhoneAccounts.orEmpty()
            handlesById.clear()

            val summaries = capableHandles.mapIndexedNotNull { index, handle ->
                val account = telecomManager.getPhoneAccount(handle) ?: return@mapIndexedNotNull null
                val id = handle.id.ifBlank { "${handle.componentName.flattenToShortString()}#$index" }
                handlesById[id] = handle
                val label = account.label?.toString()?.takeIf { it.isNotBlank() }
                    ?: account.shortDescription?.toString()?.takeIf { it.isNotBlank() }
                    ?: "SIM ${index + 1}"
                val slotIndex = subscriptionSlotMap[id] ?: index
                val accent = account.highlightColor.takeIf { it != 0 }
                PhoneAccountSummary(
                    id = id,
                    label = label,
                    slotIndex = slotIndex,
                    accentColorArgb = accent,
                )
            }

            _state.value = CallingAccountsState(
                accounts = summaries,
                permissionRequired = false,
                telecomUnavailable = false,
            )
        } catch (_: SecurityException) {
            handlesById.clear()
            _state.value = CallingAccountsState(permissionRequired = true)
        }
    }

    fun getHandleById(accountId: String?): PhoneAccountHandle? {
        if (accountId.isNullOrBlank()) return null
        return handlesById[accountId]
    }

    fun resolveLabel(handle: PhoneAccountHandle?): String? {
        if (handle == null) return null
        val telecomManager = context.getSystemService(TelecomManager::class.java) ?: return null
        return runCatching {
            telecomManager.getPhoneAccount(handle)?.label?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun readSubscriptionSlotMap(): Map<String, Int> {
        val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
            ?: return emptyMap()
        return runCatching {
            val list = subscriptionManager.activeSubscriptionInfoList.orEmpty()
            buildMap {
                list.forEach { info ->
                    put(info.subscriptionId.toString(), info.simSlotIndex)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        info.iccId?.takeIf { it.isNotBlank() }?.let { put(it, info.simSlotIndex) }
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }
}
