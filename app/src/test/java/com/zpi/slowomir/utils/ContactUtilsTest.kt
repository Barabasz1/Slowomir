package com.zpi.slowomir.utils

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.ContactsContract.CommonDataKinds.Phone
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class ContactUtilsTest {

    private data class Contact(val name: String, val number: String, val type: Int = Phone.TYPE_MOBILE)

    private val contacts = ContactUtils()
    private val resolver = mock<ContentResolver>()
    private val context = mock<Context> {
        on { contentResolver }.thenReturn(resolver)
    }

    @Test
    fun `direct phone number is cleaned and does not require contacts permission`() {
        assertEquals(
            ContactLookupResult.Found(null, "+48500100200"),
            contacts.lookup(context, "  do +48 (500) 100-200 "),
        )
        assertEquals(ContactLookupResult.EmptyQuery, contacts.lookup(context, "  do z "))
        verifyNoInteractions(resolver)
    }

    @Test
    fun `denied permission returns a separate result and never queries contacts`() {
        whenever(context.checkPermission(any(), any(), any())).thenReturn(PackageManager.PERMISSION_DENIED)

        assertEquals(ContactLookupResult.PermissionDenied, contacts.lookup(context, "Łukasza"))
        verifyNoInteractions(resolver)
    }

    @Test
    fun `inflected Polish name resolves to the mobile number over the landline and similarly named contact`() {
        val cursor = contactsTable(
            Contact("Łukasz", "111", Phone.TYPE_HOME),
            Contact("Łukasz", "222"),
            Contact("Łukasz Adam", "333"),
            Contact("Adam", "444"),
        )

        assertEquals(ContactLookupResult.Found("Łukasz", "222"), contacts.lookup(context, "do lukasza"))
        verify(cursor).close()
    }

    @Test
    fun `ambiguous name gives sorted options with one preferred number per contact`() {
        contactsTable(
            Contact("Alicja Bąk", "111"),
            Contact("Alicja Adamczyk", "222", Phone.TYPE_HOME),
            Contact("Alicja Adamczyk", "333"),
        )
        assertEquals(
            ContactLookupResult.Ambiguous(listOf(ContactOption("Alicja Adamczyk", "333"), ContactOption("Alicja Bąk", "111"))),
            contacts.lookup(context, "Alicja"),
        )
    }

    @Test
    fun `missing contact and provider failure return not found`() {
        contactsTable(Contact("Alicja", "111"))
        assertEquals(ContactLookupResult.NotFound, contacts.lookup(context, "Przemysław"))
        whenever(resolver.query(anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull()))
            .thenThrow(SecurityException("Provider disappeared"))
        assertEquals(ContactLookupResult.NotFound, contacts.lookup(context, "Alicja"))
    }

    private fun contactsTable(vararg rows: Contact): Cursor {
        whenever(context.checkPermission(org.mockito.kotlin.eq(Manifest.permission.READ_CONTACTS), any(), any()))
            .thenReturn(PackageManager.PERMISSION_GRANTED)
        val cursor = mock<Cursor>()
        whenever(resolver.query(anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull()))
            .thenReturn(cursor)
        whenever(cursor.getColumnIndexOrThrow(Phone.NUMBER)).thenReturn(0)
        whenever(cursor.getColumnIndexOrThrow(Phone.DISPLAY_NAME)).thenReturn(1)
        whenever(cursor.getColumnIndexOrThrow(Phone.TYPE)).thenReturn(2)
        var row = -1
        whenever(cursor.moveToNext()).thenAnswer { ++row < rows.size }
        whenever(cursor.getString(0)).thenAnswer { rows[row].number }
        whenever(cursor.getString(1)).thenAnswer { rows[row].name }
        whenever(cursor.getInt(2)).thenAnswer { rows[row].type }
        return cursor
    }
}
