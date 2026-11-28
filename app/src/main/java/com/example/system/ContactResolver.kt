package com.example.system

import android.content.Context
import android.provider.ContactsContract
import android.util.Log

private const val TAG = "ContactResolver"

data class ContactMatch(
    val contactId: Long,
    val displayName: String,
    val phoneNumber: String
)

object ContactResolver {

    const val WHATSAPP_VIDEO_CALL_MIME = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"

    fun resolvePhoneTarget(context: Context, queries: List<String>): ContactMatch? {
        val cleanedQueries = queries.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanedQueries.isEmpty()) return null

        // If user provided a direct phone number, return immediately without needing contacts
        for (q in cleanedQueries) {
            val digits = q.filter { it.isDigit() || it == '+' }
            if (digits.count { it.isDigit() } >= 5) {
                return ContactMatch(contactId = -1L, displayName = digits, phoneNumber = digits)
            }
        }

        val resolver = context.contentResolver
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        for (query in cleanedQueries) {
            try {
                resolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    projection,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                    arrayOf("%$query%"),
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                        val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        val number = cursor.getString(numIdx)?.trim().orEmpty()
                        if (number.isNotEmpty()) {
                            return ContactMatch(
                                contactId = cursor.getLong(idIdx),
                                displayName = cursor.getString(nameIdx) ?: query,
                                phoneNumber = number
                            )
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "READ_CONTACTS permission missing while resolving $query", e)
                return null
            } catch (e: Exception) {
                Log.e(TAG, "Error querying contacts for $query", e)
            }
        }
        return null
    }

    fun findWhatsAppVideoCallDataId(context: Context, contactId: Long, queries: List<String>): Long? {
        val resolver = context.contentResolver
        val projection = arrayOf(ContactsContract.Data._ID)

        if (contactId > 0L) {
            try {
                resolver.query(
                    ContactsContract.Data.CONTENT_URI,
                    projection,
                    "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(contactId.toString(), WHATSAPP_VIDEO_CALL_MIME),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        return cursor.getLong(0)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error querying WhatsApp video data by contactId", e)
            }
        }

        for (query in queries.map { it.trim() }.filter { it.isNotEmpty() }) {
            try {
                resolver.query(
                    ContactsContract.Data.CONTENT_URI,
                    projection,
                    "${ContactsContract.Data.DISPLAY_NAME} LIKE ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf("%$query%", WHATSAPP_VIDEO_CALL_MIME),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        return cursor.getLong(0)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error querying WhatsApp video data by name=$query", e)
            }
        }

        return null
    }

    fun formatForWhatsAppUrl(rawPhone: String): String {
        val stripped = rawPhone.filter { it.isDigit() }
        if (stripped.isEmpty()) return ""
        return when {
            rawPhone.trim().startsWith("+") -> stripped
            stripped.length == 10 -> "91$stripped"
            stripped.startsWith("0") && stripped.length == 11 -> "91${stripped.drop(1)}"
            else -> stripped
        }
    }
}
