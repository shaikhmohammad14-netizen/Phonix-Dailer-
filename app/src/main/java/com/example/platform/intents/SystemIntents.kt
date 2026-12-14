package com.example.platform.intents

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager

object SystemIntents {

    fun launchSafely(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun createAddContactIntent(phoneNumber: String? = null): Intent {
        return Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            if (!phoneNumber.isNullOrBlank()) {
                putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
            }
        }
    }

    fun createEditContactIntent(contactId: Long, lookupKey: String): Intent {
        val lookupUri = ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
        return Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(lookupUri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
        }
    }

    fun createSendMessageIntent(phoneNumber: String): Intent {
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
        }
    }

    fun createShareContactIntent(displayName: String, phoneNumber: String?): Intent {
        val text = if (!phoneNumber.isNullOrBlank()) "$displayName — $phoneNumber" else displayName
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    fun createAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }

    fun createCallingAccountsSettingsIntent(): Intent {
        return Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS)
    }

    fun createAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }
}
