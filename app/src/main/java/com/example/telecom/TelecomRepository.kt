package com.example.telecom

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.util.DialStringFormatter

sealed interface CallPlacementResult {
    data object Placed : CallPlacementResult
    data object DelegatedToSystemEmergency : CallPlacementResult
    data object EmptyNumber : CallPlacementResult
    data object MissingCallPermission : CallPlacementResult
    data object TelecomUnavailable : CallPlacementResult
    data class Failed(val reason: String) : CallPlacementResult
}

/**
 * Genuine Android Telecom outgoing call placement.
 * - Uses TelecomManager.placeCall() with optional PhoneAccountHandle extra.
 * - Delegates emergency numbers safely to Android's system dialer flow without interception.
 * - Never simulates calls and never uses ACTION_CALL as a shortcut.
 */
class TelecomRepository(
    private val context: Context,
    private val phoneAccountRepository: PhoneAccountRepository,
) {

    fun isEmergencyNumber(number: String): Boolean {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val telephonyManager = context.getSystemService(TelephonyManager::class.java)
                telephonyManager?.isEmergencyNumber(trimmed) == true
            } else {
                @Suppress("DEPRECATION")
                PhoneNumberUtils.isEmergencyNumber(trimmed)
            }
        }.getOrDefault(false)
    }

    fun placeCall(rawNumber: String, preferredAccountId: String? = null): CallPlacementResult {
        val dialable = DialStringFormatter.sanitizePasted(rawNumber)
        if (!DialStringFormatter.isDialable(dialable)) {
            return CallPlacementResult.EmptyNumber
        }

        val telUri = Uri.fromParts("tel", dialable, null)

        // Never intercept or delay emergency calls — hand directly to Android system emergency flow.
        if (isEmergencyNumber(dialable)) {
            return try {
                val emergencyIntent = Intent(Intent.ACTION_DIAL, telUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(emergencyIntent)
                CallPlacementResult.DelegatedToSystemEmergency
            } catch (e: Exception) {
                CallPlacementResult.Failed(e.message ?: "Unable to launch system emergency dialer")
            }
        }

        val telecomManager = context.getSystemService(TelecomManager::class.java)
            ?: return CallPlacementResult.TelecomUnavailable

        val hasCallPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCallPhone) {
            return CallPlacementResult.MissingCallPermission
        }

        return try {
            val extras = Bundle().apply {
                val handle = phoneAccountRepository.getHandleById(preferredAccountId)
                if (handle != null) {
                    putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
                }
            }
            telecomManager.placeCall(telUri, extras)
            CallPlacementResult.Placed
        } catch (se: SecurityException) {
            CallPlacementResult.MissingCallPermission
        } catch (e: Exception) {
            CallPlacementResult.Failed(e.message ?: "Telecom call placement failed")
        }
    }
}
