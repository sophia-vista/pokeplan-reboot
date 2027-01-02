package app.pokeplan.capture

import app.pokeplan.AndroidTestBase
import app.pokeplan.FakeAndroidKeyStore
import app.pokeplan.mint.CaptureApp
import app.pokeplan.mint.CaptureScope
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class MintCaptureScopeBoxTest : AndroidTestBase() {
    @Test
    fun notificationWorkLeavesTheCallbackThread() {
        val callback = Thread.currentThread()
        val worker = java.util.concurrent.CompletableFuture<Thread>()
        AlertReader.submit { worker.complete(Thread.currentThread()) }
        assertTrue(worker.get(5, java.util.concurrent.TimeUnit.SECONDS) !== callback)
    }

    private fun file() = File(context.filesDir, "mint-capture-scope.sealed")

    @Test
    fun withNoFileYetTheFixedBankListApplies() {
        file().delete()
        val scope = MintCaptureScopeBox.scope(context)
        assertNotNull(scope.appOf("com.globe.gcash.android"), "a listed bank is read before MINT writes its scope")
        assertNull(scope.appOf("com.example.chat"), "an app that is not a listed bank is never read")
    }

    @Test
    fun theWrittenScopeIsSealedAndDecidesWhatIsRead() {
        val wallet = CaptureApp("com.example.wallet", "APP", "Wallet")
        assertTrue(MintCaptureScopeBox.write(context, CaptureScope(sources = listOf("GCASH"), apps = listOf(wallet))))

        val onDisk = file().readText()
        assertTrue(onDisk.startsWith("m1."), "the scope is sealed with MINT's own key")
        assertFalse(onDisk.contains("com.example.wallet"), "no package name is on disk in the clear")

        val scope = MintCaptureScopeBox.scope(context)
        assertEquals("GCASH", scope.appOf("com.globe.gcash.android")?.source, "a bank with an account is read")
        assertNull(scope.appOf("com.paymaya"), "a listed bank with no account is not read")
        assertEquals(wallet, scope.appOf("com.example.wallet"), "an app tied to an account is read")
        assertNull(scope.appOf("com.example.chat"))
    }

    @Test
    fun aScopeThatCannotBeOpenedReadsNothing() {
        MintCaptureScopeBox.write(context, CaptureScope(sources = listOf("GCASH")))
        file().writeText("m1.not-a-sealed-scope")
        val scope = MintCaptureScopeBox.scope(context)
        assertNull(scope.appOf("com.globe.gcash.android"), "fail closed: no fallback to the wide fixed list")
    }

    @Test
    fun aKeyThatIsNotAnsweringDoesNotEmptyTheListForGood() {
        assertTrue(MintCaptureScopeBox.write(context, CaptureScope(sources = listOf("GCASH"))))
        val sealed = file().readText()
        FakeAndroidKeyStore.available = false
        assertNull(MintCaptureScopeBox.scope(context).appOf("com.globe.gcash.android"), "nothing is read while the list is closed")
        assertFalse(MintCaptureScopeBox.write(context, CaptureScope(sources = listOf("MAYA"))))
        assertEquals(sealed, file().readText(), "a list that could not be sealed does not remove the one before")
        FakeAndroidKeyStore.available = true
        assertEquals("GCASH", MintCaptureScopeBox.scope(context).appOf("com.globe.gcash.android")?.source, "it is read again once the key answers")
    }
}
