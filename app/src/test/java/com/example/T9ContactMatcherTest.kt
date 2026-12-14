package com.example

import com.example.domain.model.ContactSummary
import com.example.util.T9ContactMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9ContactMatcherTest {

    private val testContacts = listOf(
        ContactSummary(1L, "k1", "Aarav Patel", "+91 98765 43210"),
        ContactSummary(2L, "k2", "Maya Lin", "+44 7700 900123"),
        ContactSummary(3L, "k3", "Zara Khan", "+1 555 010 9988"),
    )

    @Test
    fun nameToT9Digits_mapsStandardKeypadAlphabet() {
        assertEquals("22728", T9ContactMatcher.nameToT9Digits("Aarav"))
        assertEquals("6292", T9ContactMatcher.nameToT9Digits("Maya"))
    }

    @Test
    fun matchContacts_matchesByT9NameAndPhoneDigits() {
        val byName = T9ContactMatcher.matchContacts(testContacts, "6292")
        assertEquals(1, byName.size)
        assertEquals("Maya Lin", byName.first().displayName)

        val byDigits = T9ContactMatcher.matchContacts(testContacts, "98765")
        assertEquals(1, byDigits.size)
        assertEquals("Aarav Patel", byDigits.first().displayName)

        assertTrue(T9ContactMatcher.matchContacts(testContacts, "").isEmpty())
    }

    @Test
    fun searchContactsByText_matchesNameAndNormalizedDigits() {
        val byText = T9ContactMatcher.searchContactsByText(testContacts, "zara")
        assertEquals(1, byText.size)
        assertEquals(3L, byText.first().id)

        val byDigits = T9ContactMatcher.searchContactsByText(testContacts, "7700900")
        assertEquals(1, byDigits.size)
        assertEquals(2L, byDigits.first().id)
    }

    @Test
    fun formatDuration_formatsMinutesSecondsAndHours() {
        assertEquals("00:00", T9ContactMatcher.formatDuration(0L))
        assertEquals("02:05", T9ContactMatcher.formatDuration(125L))
        assertEquals("1:05:09", T9ContactMatcher.formatDuration(3909L))
        assertEquals("00:00", T9ContactMatcher.formatDuration(-5L))
    }

    @Test
    fun initialsFor_handlesMultiWordSingleWordAndBlank() {
        assertEquals("AP", T9ContactMatcher.initialsFor("Aarav Patel"))
        assertEquals("MA", T9ContactMatcher.initialsFor("Maya"))
        assertEquals("?", T9ContactMatcher.initialsFor("   "))
        assertEquals("?", T9ContactMatcher.initialsFor(null))
    }
}
