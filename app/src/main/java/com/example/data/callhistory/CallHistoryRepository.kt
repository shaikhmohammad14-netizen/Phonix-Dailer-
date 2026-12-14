package com.example.data.callhistory

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.telecom.DefaultDialerManager
import com.example.telecom.PhoneAccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface CallHistoryLoadState {
    data object Loading : CallHistoryLoadState
    data object DefaultDialerRequired : CallHistoryLoadState
    data object PermissionRequired : CallHistoryLoadState
    data class Loaded(val entries: List<CallLogEntry>) : CallHistoryLoadState
    data class Error(val message: String) : CallHistoryLoadState
}

/**
 * Policy-compliant Android CallLog repository.
 *
 * Strictly enforces Google Play Call Log policy:
 * - Never queries CallLog.Calls unless PHONIX is actively the Default Phone App.
 * - Never queries unless READ_CALL_LOG is granted.
 * - Never fabricates durations, SIM labels, or call entries.
 */
class CallHistoryRepository(
    private val context: Context,
    private val defaultDialerManager: DefaultDialerManager,
    private val phoneAccountRepository: PhoneAccountRepository,
) {

    fun hasReadCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasWriteCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALL_LOG,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadCallHistory(limit: Int = 200): CallHistoryLoadState = withContext(Dispatchers.IO) {
        if (!defaultDialerManager.currentStatus().isDefaultDialer) {
            return@withContext CallHistoryLoadState.DefaultDialerRequired
        }
        if (!hasReadCallLogPermission()) {
            return@withContext CallHistoryLoadState.PermissionRequired
        }

        try {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
                CallLog.Calls.PHONE_ACCOUNT_ID,
            )

            val accountLabelsById = phoneAccountRepository.state.value.accounts.associate {
                it.id to it.label
            }

            val rawEntries = mutableListOf<CallLogEntry>()
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(CallLog.Calls._ID)
                val nameCol = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val numCol = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val typeCol = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val dateCol = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durCol = cursor.getColumnIndex(CallLog.Calls.DURATION)
                val acctCol = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val cachedName = if (nameCol >= 0) cursor.getString(nameCol)?.takeIf { it.isNotBlank() } else null
                    val number = if (numCol >= 0) cursor.getString(numCol).orEmpty() else ""
                    val rawType = if (typeCol >= 0) cursor.getInt(typeCol) else CallLog.Calls.INCOMING_TYPE
                    val date = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val accountId = if (acctCol >= 0) cursor.getString(acctCol) else null

                    rawEntries.add(
                        CallLogEntry(
                            id = id,
                            displayName = cachedName,
                            number = number,
                            direction = mapCallLogType(rawType),
                            timestampMillis = date,
                            durationSeconds = duration,
                            phoneAccountLabel = accountId?.let { accountLabelsById[it] },
                        ),
                    )
                    count++
                }
            }

            CallHistoryLoadState.Loaded(groupConsecutiveCalls(rawEntries))
        } catch (_: SecurityException) {
            CallHistoryLoadState.PermissionRequired
        } catch (e: Exception) {
            CallHistoryLoadState.Error(e.message ?: "Unable to read device call history")
        }
    }

    suspend fun deleteEntry(entryId: Long): Boolean = withContext(Dispatchers.IO) {
        if (!defaultDialerManager.currentStatus().isDefaultDialer || !hasWriteCallLogPermission()) {
            return@withContext false
        }
        return@withContext runCatching {
            val deleted = context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(entryId.toString()),
            )
            deleted > 0
        }.getOrDefault(false)
    }

    companion object {
        fun mapCallLogType(type: Int): CallDirection = when (type) {
            CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
            CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
            CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
            CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
            CallLog.Calls.BLOCKED_TYPE -> CallDirection.BLOCKED
            else -> CallDirection.INCOMING
        }

        /**
         * Groups consecutive calls with the same normalized number and direction
         * (keeping the most recent timestamp and ID), matching native Android dialer ergonomics.
         */
        fun groupConsecutiveCalls(entries: List<CallLogEntry>): List<CallLogEntry> {
            if (entries.isEmpty()) return emptyList()
            val grouped = mutableListOf<CallLogEntry>()
            for (entry in entries) {
                val previous = grouped.lastOrNull()
                if (previous != null &&
                    previous.number == entry.number &&
                    previous.direction == entry.direction &&
                    previous.number.isNotBlank()
                ) {
                    grouped[grouped.lastIndex] = previous.copy(groupedCount = previous.groupedCount + 1)
                } else {
                    grouped.add(entry)
                }
            }
            return grouped
        }
    }
}
