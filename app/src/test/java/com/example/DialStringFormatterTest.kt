package com.example

import com.example.util.DialStringFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialStringFormatterTest {

    @Test
    fun standardKeys_containsTwelveKeypadButtons() {
        assertEquals(12, DialStringFormatter.standardKeys.size)
        assertEquals("+", DialStringFormatter.standardKeys.first { it.primary == "0" }.longPressChar)
    }

    @Test
    fun appendSymbol_allowsDigitsAndLeadingPlusOnly() {
        var number = ""
        number = DialStringFormatter.appendSymbol(number, "+")
        assertEquals("+", number)
        // Second '+' mid-string is ignored
        number = DialStringFormatter.appendSymbol(number, "+")
        assertEquals("+", number)
        number = DialStringFormatter.appendSymbol(number, "4")
        number = DialStringFormatter.appendSymbol(number, "1")
        assertEquals("+41", number)
    }

    @Test
    fun appendSymbol_ignoresUnsupportedCharactersAndRespectsMaxLength() {
        val ignored = DialStringFormatter.appendSymbol("123", "A")
        assertEquals("123", ignored)

        val maxed = "1".repeat(DialStringFormatter.MAX_DIAL_LENGTH)
        assertEquals(maxed, DialStringFormatter.appendSymbol(maxed, "9"))
    }

    @Test
    fun deleteLast_handlesEmptyAndNonEmptyStrings() {
        assertEquals("", DialStringFormatter.deleteLast(""))
        assertEquals("12", DialStringFormatter.deleteLast("123"))
    }

    @Test
    fun sanitizePasted_stripsFormattingSafely() {
        assertEquals("+447911123456", DialStringFormatter.sanitizePasted("+44 (7911) 123-456"))
        assertEquals("*#06#", DialStringFormatter.sanitizePasted("*#06#"))
    }

    @Test
    fun isDialable_requiresDigitOrStarOrHash() {
        assertFalse(DialStringFormatter.isDialable(""))
        assertFalse(DialStringFormatter.isDialable("+"))
        assertTrue(DialStringFormatter.isDialable("112"))
        assertTrue(DialStringFormatter.isDialable("*#06#"))
    }
}
