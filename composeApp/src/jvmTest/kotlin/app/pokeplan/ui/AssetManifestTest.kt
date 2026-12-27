package app.pokeplan.ui

import java.io.File
import java.security.MessageDigest
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AssetManifestTest {
    private val repo = File("..")
    private val composed = File("build/generated/composeAssets")
    private val androidRes = File(repo, "androidApp/src/main/res")
    private val binary = setOf("png", "ogg", "webp", "jpg", "ttf")
    private val generatedText = "files/changelog.md"

    private fun shipped(composedDir: File, resDir: File): Map<String, File> =
        composedDir.walkTopDown().filter { it.isFile }.associateBy { it.relativeTo(composedDir).invariantSeparatorsPath }.minus(generatedText) +
            resDir.walkTopDown().filter { it.isFile && it.extension in binary }.associateBy { "android/" + it.relativeTo(resDir).invariantSeparatorsPath }

    private fun sha256(file: File) = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

    private class Result(val errors: List<String>, val unknownRights: Map<String, Int>)

    private fun check(manifest: String, root: File, packaged: Map<String, File>): Result {
        val errors = mutableListOf<String>()
        val unknown = sortedMapOf<String, Int>()
        val lines = manifest.lines().filter { it.isNotEmpty() && !it.startsWith("#") }.map { it.split('\t') }
        if (!manifest.startsWith("# asset-manifest 1\n")) errors += "unsupported manifest version"
        val sources = lines.filter { it[0] == "source" && it.size == 5 }.associateBy { it[1] }
        val assets = lines.filter { it[0] == "asset" && it.size == 10 }
        if (sources.size + assets.size != lines.size) errors += "malformed or repeated rows: ${lines.size - sources.size - assets.size}"
        val seen = mutableSetOf<String>()
        for (row in assets) {
            val (id, family, _, _, source) = row.drop(1)
            val (path, sum, size) = row.drop(7)
            if (!seen.add(id)) errors += "duplicate id $id"
            val rights = sources[source]?.get(4)
            if (rights == null) errors += "unknown source $source for $id"
            if (rights == "unknown") unknown.merge("$family ($source)", 1, Int::plus)
            val original = File(root, path)
            val copy = packaged[id]
            if (copy == null) errors += "unknown id, listed but not packaged: $id"
            if (!original.isFile) {
                errors += "missing file $path"
                continue
            }
            if (original.length().toString() != size || sha256(original) != sum) errors += "changed checksum $path"
            if (copy != null && sha256(copy) != sum) errors += "packaged file differs from the list: $id"
        }
        (packaged.keys - seen).sorted().forEach { errors += "packaged but not listed: $it" }
        return Result(errors, unknown)
    }

    @Test
    fun everyPackagedAssetIsListedAndUnchanged() {
        val result = check(File(repo, "assets-manifest.tsv").readText(), repo, shipped(composed, androidRes))
        result.unknownRights.forEach { (family, count) -> println("WARNING: rights unknown for $count assets in $family") }
        assertTrue(
            result.errors.isEmpty(),
            "${result.errors.size} problems (run python3 -I tools/assets/manifest.py after an intended change):\n" + result.errors.take(20).joinToString("\n"),
        )
    }

    @Test
    fun aBadListFailsTheCheck() {
        val root = createTempDirectory("asset-manifest").toFile()
        try {
            val dir = File(root, "packaged/files").apply { mkdirs() }
            listOf("good", "changed", "extra").forEach { File(dir, "$it.png").writeText(it) }
            listOf("good", "changed", "absent").forEach { File(root, "$it.png").writeText(it) }
            fun row(id: String, path: String, source: String = "known", text: String = path.removeSuffix(".png")) =
                listOf("asset", id, "test", "front", "-", source, "someone", path, sha256(File(root, "text").apply { writeText(text) }), text.length).joinToString("\t")

            val manifest = listOf(
                "# asset-manifest 1",
                "source\tknown\there\tMIT\topen-licence",
                "source\tunsure\tthere\tunknown\tunknown",
                row("files/good.png", "good.png", source = "unsure"),
                row("files/good.png", "good.png"),
                row("files/changed.png", "changed.png", source = "nowhere", text = "before!"),
                row("files/absent.png", "absent.png"),
                row("files/gone.png", "gone.png"),
            ).joinToString("\n")
            val result = check(manifest, root, shipped(File(root, "packaged"), File(root, "res")))

            assertEquals(
                listOf(
                    "duplicate id files/good.png",
                    "unknown source nowhere for files/changed.png",
                    "changed checksum changed.png",
                    "packaged file differs from the list: files/changed.png",
                    "unknown id, listed but not packaged: files/absent.png",
                    "unknown id, listed but not packaged: files/gone.png",
                    "missing file gone.png",
                    "packaged but not listed: files/extra.png",
                ),
                result.errors,
            )
            assertEquals(mapOf("test (unsure)" to 1), result.unknownRights)
        } finally {
            root.deleteRecursively()
        }
    }
}
