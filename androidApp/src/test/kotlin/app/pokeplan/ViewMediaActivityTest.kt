package app.pokeplan

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ViewMediaActivityTest : AndroidTestBase() {
    private fun view(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))

    @Test
    fun onlyAnotherAppsContentAddressIsOpened() {
        val own = context.packageName
        assertNotNull(viewable(view("content://media/external/images/1"), own))
        assertNull(viewable(view("file:///data/data/$own/files/x.png"), own))
        assertNull(viewable(view("content://$own.files/exports/x.png"), own))
        assertNull(viewable(view("content://0@$own.files/exports/x.png"), own))
        assertNull(viewable(view("https://example.com/x.png"), own))
        assertNull(viewable(Intent(Intent.ACTION_VIEW), own))
        assertNull(viewable(Intent(Intent.ACTION_SEND, Uri.parse("content://media/1")), own))
        assertNull(viewable(null, own))
    }

    @Test
    fun hugePicturesAreSampledDown() {
        assertEquals(1, sampleFor(4000, 3000))
        assertEquals(2, sampleFor(8000, 6000))
        assertEquals(16, sampleFor(30_000, 30_000))
        assertEquals(32, sampleFor(100_000, 10))
    }

    @Test
    fun aMissingFileGivesNoPictureAndNoCrash() = runBlocking {
        val item = externalItem(context, Uri.parse("content://nobody.here/1"), "image/*")
        assertNull(item.source.decode(0))
        assertNull(externalItem(context, null, null).source.decode(0))
    }

    @Test
    fun aBrokenFileGivesNoPictureAndARealOneIsRead() = runBlocking {
        val broken = Uri.parse("content://media/broken")
        val real = Uri.parse("content://media/real")
        val png = java.io.ByteArrayOutputStream().also {
            android.graphics.Bitmap.createBitmap(40, 20, android.graphics.Bitmap.Config.ARGB_8888).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        shadowOf(context.contentResolver).registerInputStreamSupplier(broken) { byteArrayOf(1, 2, 3).inputStream() }
        shadowOf(context.contentResolver).registerInputStreamSupplier(real) { png.inputStream() }
        assertNull(externalItem(context, broken, "image/png").source.decode(0))
        val item = externalItem(context, real, "image/png")
        assertEquals("40 x 20", item.metadata["Size"])
        assertEquals(40, item.source.decode(0)?.width)
    }

    @Test
    fun theActivityOpensWithNoFileAtAll() {
        Robolectric.buildActivity(ViewMediaActivity::class.java, Intent(Intent.ACTION_VIEW)).setup().get()
    }

    @Test
    fun picturesAndVideosGoToTheViewerAndSharesStayWhereTheyWere() {
        fun handlers(intent: Intent) = context.packageManager.queryIntentActivities(intent.setPackage(context.packageName), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name).className }
        for (type in listOf("image/png", "video/mp4"))
            assertEquals(listOf(ViewMediaActivity::class.java.name), handlers(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://media/1"), type)))
        assertTrue(ViewMediaActivity::class.java.name !in handlers(Intent(Intent.ACTION_SEND).setType("text/plain")))
        assertEquals(listOf(MainActivity::class.java.name), handlers(Intent(Intent.ACTION_SEND).setType("text/plain")))
    }
}
