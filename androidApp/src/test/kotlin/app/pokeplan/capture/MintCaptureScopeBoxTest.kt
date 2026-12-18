package app.pokeplan.capture

import app.pokeplan.AndroidTestBase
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

/** Which apps and banks the MINT listener may read (MINT.md 10.4): the sealed scope file it checks before reading any field. */
@RunWith(RobolectricTestRunner::class)
class MintCaptureScopeBoxTest : AndroidTestBase() {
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
}
