package app.pokeplan.ui

import java.util.Properties

private val versionValues = Properties().apply {
    val stream = requireNotNull(object {}.javaClass.getResourceAsStream("/app-version.properties")) {
        "Missing app-version.properties"
    }
    stream.use { load(it) }
}

actual object AppVersion {
    actual val NAME: String = versionValues.getProperty("name") ?: error("Missing version name")
    actual val BUILD: Int = versionValues.getProperty("build")?.toIntOrNull() ?: error("Missing version build")
}
