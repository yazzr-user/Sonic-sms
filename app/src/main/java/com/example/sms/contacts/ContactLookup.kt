package com.example.sms.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class ContactInfo(
    val displayName: String,
    val phoneNumber: String,
    val photoUri: String?,
    val isKnownContact: Boolean
)

object ContactLookup {

    private val lookupCache = object : LinkedHashMap<String, ContactInfo>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ContactInfo>?): Boolean = size > 32
    }

    @Synchronized
    fun clearCache() {
        lookupCache.clear()
    }

    fun hasContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun lookupByAddress(context: Context, address: String): ContactInfo {
        val clean = address.trim()
        if (clean.isBlank() || !hasContactsPermission(context)) {
            return ContactInfo(
                displayName = clean,
                phoneNumber = clean,
                photoUri = null,
                isKnownContact = false
            )
        }

        // Only query PhoneLookup for phone-like addresses (skip alphanumeric shortcodes safely)
        if (clean.any { it.isLetter() }) {
            return ContactInfo(
                displayName = clean,
                phoneNumber = clean,
                photoUri = null,
                isKnownContact = false
            )
        }

        synchronized(this) {
            lookupCache[clean]?.let { return it }
        }

        val resolved = try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(clean)
            )
            val projection = arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
            )
            context.contentResolver.query(lookupUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: clean
                    val photo = cursor.getString(1)
                    ContactInfo(
                        displayName = name,
                        phoneNumber = clean,
                        photoUri = photo,
                        isKnownContact = true
                    )
                } else {
                    ContactInfo(clean, clean, null, false)
                }
            } ?: ContactInfo(clean, clean, null, false)
        } catch (_: Exception) {
            ContactInfo(clean, clean, null, false)
        }

        synchronized(this) {
            lookupCache[clean] = resolved
        }
        return resolved
    }

    fun loadAllContacts(context: Context, limit: Int = 150): List<ContactInfo> {
        if (!hasContactsPermission(context)) return emptyList()
        val result = mutableListOf<ContactInfo>()
        val seen = HashSet<String>()
        try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && result.size < limit) {
                    val name = cursor.getString(0)?.trim() ?: continue
                    val number = cursor.getString(1)?.trim() ?: continue
                    val photo = cursor.getString(2)
                    val normalized = number.replace(Regex("[\\s()-]"), "")
                    if (normalized.isNotBlank() && seen.add(normalized)) {
                        result += ContactInfo(
                            displayName = name,
                            phoneNumber = number,
                            photoUri = photo,
                            isKnownContact = true
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result
    }
}
