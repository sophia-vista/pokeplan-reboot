package app.pokeplan.ui

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

class StatusEmoteAssetsTest {
    private val dir = listOf("../assets/status", "assets/status").map(::File).first { it.isDirectory }

    private val kinds = mapOf(
        "joyous" to StatusKind.JOYOUS, "shocked" to StatusKind.SHOCKED, "sweat-drop" to StatusKind.SWEAT_DROP, "laughing" to StatusKind.LAUGHING,
        "angry" to StatusKind.ANGRY, "sweat-sides" to StatusKind.SWEAT_SIDES, "eating" to StatusKind.EATING, "hearts" to StatusKind.HEARTS,
    )

    @Test
    fun theEmotesKeepTheGamesSizesAnchorsAndFrameLengths() {
        val rows = File(dir, "emotes.tsv").readLines().drop(1).filter { it.isNotBlank() }.map { it.split('\t') }
        assertEquals(kinds.keys, rows.map { it[0] }.toSet())
        for (r in rows) {
            val kind = kinds.getValue(r[0])
            val (frames, width, height, anchorY) = listOf(r[4], r[5], r[6], r[8]).map(String::toInt)
            val ticks = r[9].split(',').map(String::toInt)
            assertEquals(listOf(frames, width, height), listOf(kind.frames, kind.cell, kind.height), r[0])
            assertEquals(anchorY - height, kind.gap, "${r[0]} floats this far above the head")
            assertEquals(ticks.map { it * 1000L / 60 }, List(frames) { kind.millisAt(it) }, "${r[0]} frame lengths")
            val strip = ImageIO.read(File(dir, "${kind.file}.png"))
            assertEquals(width * frames to height, strip.width to strip.height, r[0])
        }
    }
}
