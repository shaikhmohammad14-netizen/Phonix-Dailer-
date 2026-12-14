package com.example

import android.Manifest
import com.example.core.permissions.PermissionMatrix
import com.example.data.callhistory.CallHistoryRepository
import com.example.domain.model.CallDirection
import com.example.domain.model.CallLogEntry
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.PhonixThemeMode
import com.example.ui.navigation.PhonixRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhonixFoundationTest {

    @Test
    fun themeModeStorageKeys_roundTripAndFallbackToMidnightAmber() {
        PhonixThemeMode.entries.forEach { mode ->
            assertEquals(mode, PhonixThemeMode.fromStorageKey(mode.storageKey))
        }
        assertEquals(PhonixThemeMode.MIDNIGHT_AMBER, PhonixThemeMode.fromStorageKey("unknown"))
        assertEquals(PhonixThemeMode.MIDNIGHT_AMBER, PhonixThemeMode.fromStorageKey(null))
    }

    @Test
    fun callPresentationStyleStorageKeys_roundTripAndFallbackToAurora() {
        CallPresentationStyle.entries.forEach { style ->
            assertEquals(style, CallPresentationStyle.fromStorageKey(style.storageKey))
        }
        assertEquals(CallPresentationStyle.AURORA, CallPresentationStyle.fromStorageKey("invalid"))
    }

    @Test
    fun routes_containsAllThirteenUniqueScreens() {
        assertEquals(13, PhonixRoutes.allRoutes.size)
        assertEquals(13, PhonixRoutes.allRoutes.toSet().size)
        assertTrue(PhonixRoutes.ROUTE_CALL_SCREEN_PREVIEW in PhonixRoutes.allRoutes)
        assertEquals(4, PhonixRoutes.primaryTabRoutes.size)
        assertEquals("contact_details/42", PhonixRoutes.contactDetailsRoute(42L))
    }

    @Test
    fun permissionMatrix_enforcesStrictMinimumAndCallLogRoleGate() {
        val names = PermissionMatrix.declaredPermissions.map { it.permissionName }.toSet()
        // Prohibited permissions must never appear
        assertFalse(Manifest.permission.INTERNET in names)
        assertFalse(Manifest.permission.SEND_SMS in names)
        assertFalse(Manifest.permission.READ_SMS in names)
        assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in names)
        assertFalse(Manifest.permission.RECORD_AUDIO in names)
        assertFalse(Manifest.permission.CAMERA in names)

        // Call log permissions must be flagged as requiring Default Dialer role
        val readCallLog = PermissionMatrix.declaredPermissions.first {
            it.permissionName == Manifest.permission.READ_CALL_LOG
        }
        val writeCallLog = PermissionMatrix.declaredPermissions.first {
            it.permissionName == Manifest.permission.WRITE_CALL_LOG
        }
        assertTrue(readCallLog.requiresDefaultDialerRole)
        assertTrue(writeCallLog.requiresDefaultDialerRole)
    }

    @Test
    fun callHistoryGrouping_mergesConsecutiveSameNumberAndDirectionOnly() {
        val entries = listOf(
            CallLogEntry(1L, "A", "+441234", CallDirection.MISSED, 3000L, 0L, null),
            CallLogEntry(2L, "A", "+441234", CallDirection.MISSED, 2000L, 0L, null),
            CallLogEntry(3L, "A", "+441234", CallDirection.OUTGOING, 1500L, 45L, "SIM 1"),
            CallLogEntry(4L, "B", "+449999", CallDirection.OUTGOING, 1000L, 12L, "SIM 1"),
        )
        val grouped = CallHistoryRepository.groupConsecutiveCalls(entries)
        assertEquals(3, grouped.size)
        assertEquals(2, grouped[0].groupedCount)
        assertEquals(1L, grouped[0].id)
        assertEquals(1, grouped[1].groupedCount)
        assertEquals(1, grouped[2].groupedCount)
    }
}
