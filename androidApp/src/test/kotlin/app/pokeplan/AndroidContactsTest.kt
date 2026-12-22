package app.pokeplan

import android.Manifest
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds as Kinds
import androidx.activity.ComponentActivity
import app.pokeplan.link.ContactBirthday
import app.pokeplan.platform.AndroidContacts
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The contacts read behind LINK's import (REP-043, REP-079), against a fake contacts provider. */
@RunWith(RobolectricTestRunner::class)
class AndroidContactsTest : AndroidTestBase() {
    class FakeContacts : ContentProvider() {
        override fun onCreate() = true

        override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?): Cursor {
            val columns = projection!!
            val c = MatrixCursor(columns)
            if (uri == ContactsContract.Groups.CONTENT_URI) {
                // id, title, added automatically, starred
                c.addRow(arrayOf<Any>("7", "Climbing", 0, 0))
                c.addRow(arrayOf<Any>("8", "My Contacts", 0, 0))
                c.addRow(arrayOf<Any>("9", "Everyone", 1, 0))
                return c
            }
            fun row(mime: String, value: String, type: Int = 0) = c.addRow(arrayOf<Any>("k1", "Ana Reyes", mime, value, type))
            row(Kinds.Phone.CONTENT_ITEM_TYPE, "0917 111")
            row(Kinds.Phone.CONTENT_ITEM_TYPE, "0922 222")
            row(Kinds.Email.CONTENT_ITEM_TYPE, "ana@x.com")
            row(Kinds.Organization.CONTENT_ITEM_TYPE, "Choir")
            row(Kinds.Event.CONTENT_ITEM_TYPE, "--03-14", Kinds.Event.TYPE_BIRTHDAY)
            listOf("7", "8", "9").forEach { row(Kinds.GroupMembership.CONTENT_ITEM_TYPE, it) }
            return c
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
    }

    private fun source(): AndroidContacts {
        Robolectric.buildContentProvider(FakeContacts::class.java).create(ProviderInfo().apply { authority = ContactsContract.AUTHORITY })
        return AndroidContacts(Robolectric.buildActivity(ComponentActivity::class.java).create().get())
    }

    @Test
    fun readsEveryNumberAndOnlyThePlayersOwnGroups() {
        shadowOf(context as android.app.Application).grantPermissions(Manifest.permission.READ_CONTACTS)
        val card = source().contacts().single()
        assertEquals(listOf("0917 111", "0922 222"), card.phones)
        assertEquals(listOf("ana@x.com"), card.emails)
        assertEquals("Choir", card.organization)
        assertEquals(ContactBirthday(3, 14), card.birthday)
        assertEquals(listOf("Climbing"), card.groups)
    }

    @Test
    fun readsNothingWithoutThePermission() {
        assertTrue(source().contacts().isEmpty())
    }
}
