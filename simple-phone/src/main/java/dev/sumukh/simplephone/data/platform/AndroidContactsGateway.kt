package dev.sumukh.simplephone.data.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactsGateway

/** Reads device contacts when READ_CONTACTS is granted; returns empty otherwise. */
class AndroidContactsGateway(
    private val context: Context,
    private val hasContactsPermission: () -> Boolean = {
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    },
) : ContactsGateway {
    override fun loadContacts(): List<Contact> {
        if (!hasContactsPermission()) return emptyList()
        val projection =
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )
        return try {
            val contacts =
                context.contentResolver
                    .query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        projection,
                        null,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
                    )?.use { cursor -> readContacts(cursor) }
                    .orEmpty()
            contacts.distinctBy { it.phoneNumber }
        } catch (t: SecurityException) {
            Log.w(TAG, "contacts query denied", t)
            emptyList()
        } catch (t: IllegalArgumentException) {
            Log.w(TAG, "contacts query failed", t)
            emptyList()
        }
    }

    private fun readContacts(cursor: Cursor): List<Contact> {
        val contacts = mutableListOf<Contact>()
        val idIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
        val nameIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val numberIndex = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
        while (cursor.moveToNext()) {
            val number = cursor.getString(numberIndex)?.trim().orEmpty()
            if (number.isNotEmpty()) {
                contacts.add(
                    Contact(
                        id = cursor.getString(idIndex) ?: number,
                        name = cursor.getString(nameIndex) ?: number,
                        phoneNumber = number,
                    ),
                )
            }
        }
        return contacts
    }

    companion object {
        private const val TAG = "SimplePhoneContacts"
    }
}
