package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.Rank
import app.pokeplan.ui.theme.*
import app.pokeplan.ui.screens.TabButton
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ImageInfo
import kotlin.test.Test
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class TextCentreTest {
    @get:Rule val uiThread = UiThread()
    private fun measure(name: String, face: Color, foot: Int = 0, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width = 400, height = 160, density = Density(2f, 1f)) {
            PixelTheme { Box(Modifier.background(Color.Magenta).size(200.dp, 80.dp), contentAlignment = Alignment.Center) { content() } }
        }
        var n = 0L
        repeat(40) { scene.render(n).close(); n += 50_000_000; Thread.sleep(15) }
        val img = scene.render(n)
        val bmp = Bitmap.makeFromImage(img)
        val w = bmp.width; val h = bmp.height
        fun px(x: Int, y: Int) = bmp.getColor(x, y)
        val mag = 0xFFFF00FF.toInt()
        var x0 = w; var x1 = -1; var y0 = h; var y1 = -1
        for (y in 0 until h) for (x in 0 until w) if (px(x, y) != mag) { x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y) }
        y1 -= foot
        val faceInt = (face.value shr 32).toInt().let { 0xFF000000.toInt() or ((face.red * 255).toInt() shl 16) or ((face.green * 255).toInt() shl 8) or (face.blue * 255).toInt() }
        var tx0 = w; var tx1 = -1; var ty0 = h; var ty1 = -1
        val inset = 8
        for (y in y0 + inset..y1 - inset) for (x in x0 + inset..x1 - inset) {
            val c = px(x, y)
            val dr = Math.abs(((c shr 16) and 255) - ((faceInt shr 16) and 255)); val dg = Math.abs(((c shr 8) and 255) - ((faceInt shr 8) and 255)); val db = Math.abs((c and 255) - (faceInt and 255))
            if (dr + dg + db > 90) { tx0 = minOf(tx0, x); tx1 = maxOf(tx1, x); ty0 = minOf(ty0, y); ty1 = maxOf(ty1, y) }
        }
        kotlin.test.assertTrue(tx1 >= tx0 && ty1 >= ty0, "$name: no text was drawn")
        val topGap = ty0 - y0; val bottomGap = y1 - ty1
        kotlin.test.assertTrue(Math.abs(topGap - bottomGap) / 2.0 <= 2.0, "$name: top=$topGap bottom=$bottomGap (px at 2x); text is not centred")
    }

    @Test
    fun textIsCentredByItsLetters() {
        for ((n, pick) in listOf<Pair<String, @Composable () -> androidx.compose.ui.text.TextStyle>>(
            "bodyLarge16" to { androidx.compose.material3.MaterialTheme.typography.bodyLarge }, "bodyMedium14" to { androidx.compose.material3.MaterialTheme.typography.bodyMedium },
            "titleSmall18" to { androidx.compose.material3.MaterialTheme.typography.titleSmall }, "titleLarge24" to { androidx.compose.material3.MaterialTheme.typography.titleLarge },
            "labelMedium14" to { androidx.compose.material3.MaterialTheme.typography.labelMedium },
        )) measure("T-$n", Pixel.Panel) { Box(Modifier.size(120.dp, 48.dp).background(Pixel.Panel), contentAlignment = Alignment.Center) { androidx.compose.material3.Text("Value Hod", style = pick(), color = Pixel.Ink) } }
        val key = keyLook(Pixel.Blue, KeyState.Rest).face
        measure("back", Pixel.Panel) { Box(Modifier.background(Pixel.Panel)) { BackButton({}) } }
        measure("button", key, KEY_FOOT) { PixelButton("Done", {}, color = Pixel.Blue) }
        measure("button-compact", key, KEY_FOOT) { PixelButton("Done", {}, color = Pixel.Blue, compact = true) }
        measure("tab", key, KEY_FOOT) { TabButton("Week", false, {}) }
        measure("rank", rankColor(Rank.C)) { RankBadge(Rank.C) }
        measure("field", Pixel.Panel) { PixelField("Value", {}, Modifier.padding(0.dp)) }
        measure("plain-field", Pixel.Panel) { Box(Modifier.background(Pixel.Panel)) { app.pokeplan.ui.plan.PlainField("Hod", {}, "Title", androidx.compose.material3.MaterialTheme.typography.titleMedium, Modifier.padding(horizontal = 8.dp)) } }
        measure("field-text", Pixel.Panel) { PixelField("1000", {}, singleLine = true) }
    }

    /** A wrapped line is one font size below the last (DESIGN_SYSTEM 5.5): a baseline shift or a font's own line gap once made it 1.4 times that. */
    @Test
    fun wrappedLinesSitOneFontSizeApart() {
        val pitches = mutableMapOf<String, Float>()
        val scene = ImageComposeScene(width = 400, height = 600, density = Density(1f, 1f)) {
            PixelTheme {
                val t = androidx.compose.material3.MaterialTheme.typography
                androidx.compose.foundation.layout.Column {
                    listOf("bodyLarge" to t.bodyLarge, "bodyMedium" to t.bodyMedium, "titleSmall" to t.titleSmall, "titleLarge" to t.titleLarge).forEach { (n, s) ->
                        androidx.compose.material3.Text("one\ntwo\nthree", style = s, onTextLayout = { l -> pitches[n] = (l.getLineBaseline(2) - l.getLineBaseline(0)) / 2 / s.fontSize.value })
                    }
                }
            }
        }
        var n = 0L
        repeat(40) { scene.render(n).close(); n += 50_000_000; Thread.sleep(15) }
        scene.close()
        kotlin.test.assertEquals(4, pitches.size)
        pitches.forEach { (name, ratio) -> kotlin.test.assertTrue(ratio in 0.95f..1.08f, "$name: lines are $ratio font sizes apart") }
    }

    private companion object { const val KEY_FOOT = 8 }
}
