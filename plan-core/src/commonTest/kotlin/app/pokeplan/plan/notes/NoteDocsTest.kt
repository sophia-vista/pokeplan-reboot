package app.pokeplan.plan.notes

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteDocsTest {
    @Test
    fun fileAndLinkLinesAreReadAndWrittenUnchanged() {
        val body = "Words\n![Map](note-file:a1)\n[Guide.pdf](note-file:b2)\n[Subnets](note:c3)\n| A | B |\n| --- | --- |\n| 1 | 2 |"
        val blocks = MarkdownBlocks.parse(body)
        assertEquals(listOf(BlockKind.TEXT, BlockKind.PICTURE, BlockKind.FILE, BlockKind.NOTE_LINK, BlockKind.TABLE), blocks.map { it.kind })
        assertEquals(body, MarkdownBlocks.write(blocks))
        assertEquals(setOf("a1", "b2"), NoteDocs.fileIds(body))
        assertEquals(5, NoteDocs.written("Words\n![Map](note-file:a1)"))
    }

    @Test
    fun tablesRoundTripWithPipesInACell() {
        val rows = listOf(listOf("Name", "Use"), listOf("a|b", "pipe"))
        assertEquals(rows, NoteDocs.table(NoteDocs.tableText(rows)))
    }
}
