package com.example.data.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.domain.model.ContactDetail
import com.example.domain.model.ContactPhoneNumber
import com.example.domain.model.ContactSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ContactsLoadState {
    data object Loading : ContactsLoadState
    data object PermissionRequired : ContactsLoadState
    data class Loaded(val contacts: List<ContactSummary>) : ContactsLoadState
    data class Error(val message: String) : ContactsLoadState
}

class ContactsRepository(private val context: Context) {

    fun hasReadContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadContacts(): ContactsLoadState = withContext(Dispatchers.IO) {
        if (!hasReadContactsPermission()) {
            return@withContext ContactsLoadState.PermissionRequired
        }

        try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED,
            )

            val byContactId = LinkedHashMap<Long, MutableContactBuilder>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val lookupCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val starredCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    val contactId = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val lookupKey = if (lookupCol >= 0) cursor.getString(lookupCol).orEmpty() else ""
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val number = if (numCol >= 0) cursor.getString(numCol)?.trim().orEmpty() else ""
                    val photoUri = if (photoCol >= 0) cursor.getString(photoCol) else null
                    val starred = if (starredCol >= 0) cursor.getInt(starredCol) == 1 else false

                    val builder = byContactId.getOrPut(contactId) {
                        MutableContactBuilder(
                            id = contactId,
                            lookupKey = lookupKey,
                            displayName = displayName.ifBlank { number },
                            photoUri = photoUri,
                            isStarred = starred,
                        )
                    }
                    if (number.isNotBlank() && number !in builder.numbers) {
                        builder.numbers.add(number)
                    }
                }
            }

            ContactsLoadState.Loaded(byContactId.values.map { it.build() })
        } catch (_: SecurityException) {
            ContactsLoadState.PermissionRequired
        } catch (e: Exception) {
            ContactsLoadState.Error(e.message ?: "Unable to read device contacts")
        }
    }

    suspend fun loadContactDetail(contactId: Long): ContactDetail? = withContext(Dispatchers.IO) {
        if (!hasReadContactsPermission()) return@withContext null

        return@withContext runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.LABEL,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED,
            )

            var lookupKey = ""
            var displayName = ""
            var photoUri: String? = null
            var isStarred = false
            val numbers = mutableListOf<ContactPhoneNumber>()
            val seenNumbers = mutableSetOf<String>()

            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null,
            )?.use { cursor ->
                val lookupCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val normCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
                val typeCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                val photoCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val starredCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    if (lookupKey.isEmpty() && lookupCol >= 0) {
                        lookupKey = cursor.getString(lookupCol).orEmpty()
                    }
                    if (displayName.isEmpty() && nameCol >= 0) {
                        displayName = cursor.getString(nameCol).orEmpty()
                    }
                    if (photoUri == null && photoCol >= 0) {
                        photoUri = cursor.getString(photoCol)
                    }
                    if (starredCol >= 0 && cursor.getInt(starredCol) == 1) {
                        isStarred = true
                    }
                    val num = if (numCol >= 0) cursor.getString(numCol)?.trim().orEmpty() else ""
                    val norm = if (normCol >= 0) cursor.getString(normCol)?.trim().orEmpty() else num
                    val type = if (typeCol >= 0) cursor.getInt(typeCol) else ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
                    val customLabel = if (labelCol >= 0) cursor.getString(labelCol) else null
                    val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        type,
                        customLabel,
                    ).toString()

                    val dedupeKey = norm.ifBlank { num }
                    if (num.isNotBlank() && seenNumbers.add(dedupeKey)) {
                        numbers.add(
                            ContactPhoneNumber(
                                number = num,
                                normalizedNumber = dedupeKey,
                                label = label,
                            ),
                        )
                    }
                }
            }

            if (displayName.isEmpty() && numbers.isEmpty()) {
                null
            } else {
                ContactDetail(
                    id = contactId,
                    lookupKey = lookupKey,
                    displayName = displayName.ifBlank { numbers.firstOrNull()?.number.orEmpty() },
                    photoUri = photoUri,
                    isStarred = isStarred,
                    phoneNumbers = numbers,
                )
            }
        }.getOrNull()
    }

    data class CallerLookupResult(
        val displayName: String? = null,
        val photoUri: String? = null,
    )

    /**
     * Fast, on-device caller display name lookup for incoming/ongoing Telecom calls.
     * Returns null safely if READ_CONTACTS is not granted or no match exists.
     */
    fun lookupDisplayNameSync(phoneNumber: String): String? =
        lookupCallerInfoSync(phoneNumber).displayName

    /**
     * Fast, on-device caller display name and contact photo URI lookup for live Telecom calls.
     * Returns empty result safely if READ_CONTACTS is not granted or no match exists.
     */
    fun lookupCallerInfoSync(phoneNumber: String): CallerLookupResult {
        if (phoneNumber.isBlank() || !hasReadContactsPermission()) return CallerLookupResult()
        return runCatching {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber),
            )
            context.contentResolver.query(
                lookupUri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.PHOTO_URI,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    CallerLookupResult(
                        displayName = cursor.getString(0)?.takeIf { it.isNotBlank() },
                        photoUri = cursor.getString(1)?.takeIf { it.isNotBlank() },
                    )
                } else {
                    CallerLookupResult()
                }
            } ?: CallerLookupResult()
        }.getOrDefault(CallerLookupResult())
    }

    private class MutableContactBuilder(
        val id: Long,
        val lookupKey: String,
        val displayName: String,
        val photoUri: String?,
        val isStarred: Boolean,
    ) {
        val numbers = mutableListOf<String>()

        fun build(): ContactSummary = ContactSummary(
            id = id,
            lookupKey = lookupKey,
            displayName = displayName,
            primaryNumber = numbers.firstOrNull(),
            allNumbers = numbers.toList(),
            photoUri = photoUri,
            isStarred = isStarred,
        )
    }
}
