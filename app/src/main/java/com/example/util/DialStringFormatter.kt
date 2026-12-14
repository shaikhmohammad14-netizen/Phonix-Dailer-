package com.example.util

/**
 * Locale-neutral utilities for sanitizing and editing dialpad input strings.
 * Does not hardcode US-only phone assumptions.
 */
object DialStringFormatter {
    const val MAX_DIAL_LENGTH = 32
    private val allowedChars = setOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '+', '*', '#', ',', ';')

    data class KeypadKey(
        val primary: String,
        val letters: String,
        val longPressChar: String? = null,
    )

    val standardKeys: List<KeypadKey> = listOf(
        KeypadKey("1", ""),
        KeypadKey("2", "ABC"),
        KeypadKey("3", "DEF"),
        KeypadKey("4", "GHI"),
        KeypadKey("5", "JKL"),
        KeypadKey("6", "MNO"),
        KeypadKey("7", "PQRS"),
        KeypadKey("8", "TUV"),
        KeypadKey("9", "WXYZ"),
        KeypadKey("*", ""),
        KeypadKey("0", "+", longPressChar = "+"),
        KeypadKey("#", ""),
    )

    fun appendSymbol(current: String, symbol: String): String {
        if (symbol.isEmpty() || current.length >= MAX_DIAL_LENGTH) return current
        val filtered = symbol.filter { it in allowedChars }
        if (filtered.isEmpty()) return current
        // Avoid duplicate leading '+' if already present
        if (filtered == "+" && current.isNotEmpty()) return current
        return (current + filtered).take(MAX_DIAL_LENGTH)
    }

    fun deleteLast(current: String): String {
        return if (current.isEmpty()) "" else current.dropLast(1)
    }

    fun sanitizePasted(input: String): String {
        val cleaned = buildString {
            input.forEach { ch ->
                if (ch in allowedChars) {
                    if (ch == '+' && isNotEmpty()) return@forEach
                    append(ch)
                }
            }
        }
        return cleaned.take(MAX_DIAL_LENGTH)
    }

    fun isDialable(input: String): Boolean {
        return input.any { it.isDigit() || it == '*' || it == '#' }
    }
}
