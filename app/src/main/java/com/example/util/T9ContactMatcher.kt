package com.example.util

import com.example.domain.model.ContactSummary
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure Kotlin T9 keypad matcher and locale-aware call metadata formatters.
 * Never mutates the raw dial string or assumes a single country format.
 */
object T9ContactMatcher {

    fun matchContacts(
        contacts: List<ContactSummary>,
        dialQuery: String,
        maxResults: Int = 5,
    ): List<ContactSummary> {
        val cleanedDigits = dialQuery.filter { it.isDigit() }
        if (cleanedDigits.isEmpty() || contacts.isEmpty()) return emptyList()

        return contacts
            .asSequence()
            .filter { contact ->
                val numberMatch = contact.allNumbers.any { rawNum ->
                    rawNum.filter { it.isDigit() }.contains(cleanedDigits)
                }
                val t9Match = nameToT9Digits(contact.displayName).contains(cleanedDigits)
                numberMatch || t9Match
            }
            .sortedByDescending { contact ->
                val exactPrefix = contact.allNumbers.any {
                    it.filter { ch -> ch.isDigit() }.startsWith(cleanedDigits)
                }
                val t9Prefix = nameToT9Digits(contact.displayName).startsWith(cleanedDigits)
                when {
                    exactPrefix -> 3
                    t9Prefix -> 2
                    contact.isStarred -> 1
                    else -> 0
                }
            }
            .take(maxResults)
            .toList()
    }

    fun searchContactsByText(
        contacts: List<ContactSummary>,
        query: String,
    ): List<ContactSummary> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return contacts
        val lower = trimmed.lowercase(Locale.getDefault())
        val digitsOnly = trimmed.filter { it.isDigit() }

        return contacts.filter { contact ->
            contact.displayName.lowercase(Locale.getDefault()).contains(lower) ||
                contact.allNumbers.any { num ->
                    num.contains(trimmed, ignoreCase = true) ||
                        (digitsOnly.isNotEmpty() && num.filter { it.isDigit() }.contains(digitsOnly))
                }
        }
    }

    fun nameToT9Digits(name: String): String {
        val sb = StringBuilder(name.length)
        for (ch in name.uppercase(Locale.US)) {
            when (ch) {
                'A', 'B', 'C' -> sb.append('2')
                'D', 'E', 'F' -> sb.append('3')
                'G', 'H', 'I' -> sb.append('4')
                'J', 'K', 'L' -> sb.append('5')
                'M', 'N', 'O' -> sb.append('6')
                'P', 'Q', 'R', 'S' -> sb.append('7')
                'T', 'U', 'V' -> sb.append('8')
                'W', 'X', 'Y', 'Z' -> sb.append('9')
                in '0'..'9' -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDuration(durationSeconds: Long): String {
        val safe = durationSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    fun formatLocalizedTimestamp(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return ""
        val formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault())
        return formatter.format(Date(timestampMillis))
    }

    fun initialsFor(name: String?): String {
        val cleaned = name?.trim().orEmpty()
        if (cleaned.isEmpty()) return "?"
        val parts = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            else -> parts.first().take(2).uppercase(Locale.getDefault())
        }
    }
}
