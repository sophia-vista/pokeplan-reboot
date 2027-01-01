import org.gradle.api.tasks.PathSensitivity

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val storyRescueMaps = arrayOf(
    "POKEMON_SQUARE", "SQUARE", "MAKUHITA_DOJO", "PELIPPER_POST_OFFICE", "HILL_OF_THE_ANCIENTS", "LUMINOUS_CAVE", "COMET", "NIGHT_SKY_1", "NIGHT_SKY_2",
    "SUMMIT_SUNSET", "SKY_TOWER", "NIGHTMARE", "FUGITIVES_SNOW_FOREST", "FUGITIVES_SNOW_ROAD", "FUGITIVES_BLIZZARD_ROAD",
    "SINISTER_WOODS_ENTRY", "GREAT_CANYON_ENTRY", "MT_THUNDER_ENTRY", "LAPIS_CAVE_ENTRY", "FROSTY_FOREST_ENTRY", "MT_STEEL_ENTRY", "FUGITIVES_LAPIS_CAVE",
).map { "$it.png" }.toTypedArray()

val storySkyMaps = arrayOf(
    "T00P02", "T00P03", "G01P01A", "G01P01B", "G01P01C", "G01P02A", "G01P03A", "G01P06A", "G01P07A", "H01P99A", "V09P04A", "V25P01A", "V26P02A",
    "P05P01A", "D51P41A", "P02P01A", "V31P01A", "V38P06C", "D73P11A",
    "T00P01", "T01P01A", "T01P02A", "T00P04A", "P01P04A", "H01P99C", "H02P99A",
).map { "$it.png" }.toTypedArray()

val composeAssets = tasks.register<Sync>("prepareComposeAssets") {
    outputs.cacheIf { true }
    into(layout.buildDirectory.dir("generated/composeAssets"))
    from(rootProject.file("assets/sprites")) { include("*.png"); into("files/sprites") }
    from(rootProject.file("assets/cosmetic")) { include("*.png", "manifest.tsv"); into("files/cosmetic") }
    from(rootProject.file("assets/backgrounds")) { include("*.png"); into("files/backgrounds") }
    from(rootProject.file("assets/npc")) { include("*.png"); into("files/npc") }
    from(rootProject.file("assets/athlon")) { include("*.png"); into("files/athlon") }
    from(rootProject.file("assets/types")) { include("*.png"); into("files/types") }
    from(rootProject.file("assets/items")) { include("*.png"); exclude("*-berry.png"); exclude { it.name.endsWith("-mail.png") && it.name.removeSuffix("-mail.png") !in setOf("grass", "bloom", "wave", "tropic", "air", "snow", "flame", "space") }; into("files/items") }
    from(rootProject.file("assets/items-all")) { include(listOf("magma-stone", "auroraticket", "plasma-card", "carbink-jewel", "iceroot-carrot", "shaderoot-carrot", "teal-mask", "lure", "super-lure", "max-lure", "sparkling-stone", "enigmatic-card", "rice", "boiled-egg", "bread", "apple", "fancy-apple", "pasta", "fried-food", "sausages", "tofu", "salad-mix", "packaged-curry", "berry-juice", "soda-pop", "moomoo-milk", "baguette", "rage-candy-bar", "pearl", "big-pearl", "stardust", "nugget", "snowball", "poke-radar", "heal-ball", "old-rod", "egg", "bicycle", "pretty-wing", "flame-plate", "splash-plate", "zap-plate", "meadow-plate", "icicle-plate", "fist-plate", "toxic-plate", "earth-plate", "sky-plate", "mind-plate", "insect-plate", "stone-plate", "spooky-plate", "draco-plate", "dread-plate", "iron-plate", "pixie-plate", "fire-memory", "water-memory", "electric-memory", "grass-memory", "ice-memory", "fighting-memory", "poison-memory", "ground-memory", "flying-memory", "psychic-memory", "bug-memory", "rock-memory", "ghost-memory", "dragon-memory", "dark-memory", "steel-memory", "fairy-memory", "red-apricorn", "blue-apricorn", "yellow-apricorn", "green-apricorn", "pink-apricorn", "white-apricorn", "black-apricorn", "level-ball", "lure-ball", "moon-ball", "love-ball", "fast-ball", "heavy-ball", "photo-album", "power-weight", "power-bracer", "power-belt", "power-lens", "power-band", "power-anklet", "health-wing", "muscle-wing", "resist-wing", "genius-wing", "clever-wing", "swift-wing", "super-potion", "lemonade", "pink-nectar", "yellow-nectar", "purple-nectar", "relic-vase", "relic-band", "relic-crown", "relic-copper", "red-nectar", "revive", "dowsing-machine", "fossilized-bird", "fossilized-fish", "fossilized-drake", "fossilized-dino", "float-stone", "rocky-helmet", "comet-shard", "big-nugget", "relic-silver", "relic-gold", "relic-statue").map { "$it.png" }); into("files/items") }
    from(rootProject.file("assets/ribbons")) { include("*.png"); into("files/ribbons") }
    from(rootProject.file("assets/badges")) { include(*(1..40).map { "$it.png" }.toTypedArray()); into("files/badges") }
    from(rootProject.file("assets/hoenn/plots")) { include("*.png"); into("files/hoenn/plots") }
    from(rootProject.file("assets/pixelarticons")) { include("*.png"); into("files/pixelarticons") }
    val pmdForms = rootProject.file("assets/pmd/pmd.tsv").readLines().filter { it.isNotBlank() }.map { it.substringBefore('\t') }.toSet()
    val standIns = rootProject.file("assets/pmd/standins.tsv").readLines().filter { it.isNotBlank() }.map { it.split('\t') }.filter { it[1] in pmdForms }.map { it[0] }
    val pmdDrawn = pmdForms + standIns
    from(rootProject.file("assets/animated")) {
        include("*.png", "*.tsv")
        exclude { it.name.endsWith(".png") && it.name.removeSuffix(".png").removeSuffix("-shiny") in pmdDrawn }
        into("files/animated")
    }
    from(rootProject.file("assets/pmd")) { include("**/*.png", "**/*.tsv"); into("files/pmd") }
    from(rootProject.file("assets/scenes")) { include("*.png"); into("files/scenes") }
    from(rootProject.file("assets/showdown")) { include("*.png"); into("files/showdown") }
    from(rootProject.file("assets/world")) { include("*.png", "fx/*.png", "fx/*.tsv"); into("files/world") }
    from(rootProject.file("assets/contest-fx")) { include("*.png", "*.tsv"); into("files/contest-fx") }
    from(rootProject.file("assets/move-fx")) { include("*.png", "*.tsv"); into("files/move-fx") }
    from(rootProject.file("assets/pmd-items")) { include("*.png"); into("files/pmditems") }
    from(rootProject.file("assets/tiles")) { include("*.png"); into("files/tiles") }
    from(rootProject.file("assets/underground")) { include("*.png"); into("files/underground") }
    from(rootProject.file("assets/safari")) { include("*.png"); into("files/safari") }
    from(rootProject.file("assets/avenue")) { include("*.png"); into("files/avenue") }
    from(rootProject.file("assets/maison")) { include("*.png"); into("files/maison") }
    from(rootProject.file("assets/pelago")) { include("*.png"); into("files/pelago") }
    from(rootProject.file("assets/galar")) { include("*.png"); into("files/galar") }
    from(rootProject.file("assets/hisui")) { include("*.png"); into("files/hisui") }
    from(rootProject.file("assets/rescue-maps")) { include("FRIEND_AREA_*.png"); into("files/rescue-maps") }
    from(rootProject.file("assets/rescue-maps")) {
        include("TEAM_BASE_*_BASIC.png", "TEAM_BASE_*_CONSTRUCTION.png", "TEAM_BASE_*_FINAL.png", "POKEMON_SQUARE.png", "SQUARE.png", "MAKUHITA_DOJO.png", "PELIPPER_POST_OFFICE.png")
        rename { it.lowercase().replace('_', '-') }
        into("files/world")
    }
    from(rootProject.file("assets/paldea")) { include("*.png", "*.js"); into("files/paldea") }
    from(rootProject.file("assets/rescue-maps")) {
        include(*storyRescueMaps)
        rename { it.lowercase().replace('_', '-') }
        into("files/maps")
    }
    from(rootProject.file("assets/sky-maps")) {
        include(*storySkyMaps)
        rename { "sky-" + it.lowercase() }
        into("files/maps")
    }
    from(rootProject.file("assets/rescue-maps/collision")) {
        include("POKEMON_SQUARE.txt")
        rename { it.lowercase().replace('_', '-') }
        into("files/maps-collision")
    }
    from(rootProject.file("assets/sky-maps/collision")) {
        include("T00P01.txt", "T01P01A.txt", "T01P02A.txt")
        rename { "sky-" + it.lowercase() }
        into("files/maps-collision")
    }
    from(rootProject.file("assets/cries")) { include("*.ogg"); into("files/cries") }
    from(rootProject.file("assets/sfx")) { include("*.ogg"); exclude("pokemon-center.ogg", "drawer-open.ogg", "drawer-close.ogg", "reminder.ogg", "timer-done.ogg"); into("files/sfx") }
    from(rootProject.file("assets/sky-sfx")) { include("jingle-mission-success.ogg", "jingle-decent-sentry-duty.ogg", "jingle-team-charm-jingle.ogg"); into("files/sfx") }
    from(rootProject.file("assets/status")) { include("*.png"); exclude("sheet.png", "sheet2.png"); into("files/status") }
    from(rootProject.file("assets/water")) { include("*.png"); into("files/water") }
    from(rootProject.file("assets/weather")) { include("*.png", "ramps.tsv"); into("files/weather") }
    from(rootProject.file("assets/fonts")) { include("*.ttf"); into("font") }
    from(rootProject.file("assets/fonts")) { include("pmd-dialogue.*"); into("files/fonts") }
    from(rootProject.file("assets/cooking")) { include("*.json"); into("files/cooking") }
}

val composeResourcesDir = layout.buildDirectory.dir("generated/composePacked")
val packedAssets = tasks.register<Exec>("packComposeAssets") {
    dependsOn(composeAssets)
    val script = rootProject.file("tools/assets/to_webp.py")
    val from = layout.buildDirectory.dir("generated/composeAssets")
    val to = composeResourcesDir
    inputs.dir(from).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(script).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.files(to.map { dir -> fileTree(dir) { include("files/*/**", "font/**") } })
    outputs.cacheIf { true }
    commandLine(rootProject.extra["pythonExecutable"] as String, script.absolutePath, from.get().asFile.absolutePath, to.get().asFile.absolutePath)
}

val composeChangelog = tasks.register("prepareComposeChangelog") {
    dependsOn(packedAssets)
    val notes = rootProject.file("release-notes.md").takeIf { it.isFile } ?: rootProject.file("CHANGELOG.md")
    val out = layout.buildDirectory.file("generated/composePacked/files/changelog.md")
    inputs.file(notes).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(out)
    doLast {
        val file = out.get().asFile
        file.parentFile.mkdirs()
        file.writeBytes(notes.readBytes())
    }
}

compose.resources {
    packageOfResClass = "res"
    customDirectory("commonMain", composeResourcesDir)
}

tasks.matching { it.name == "copyAndroidMainComposeResourcesToAndroidAssets" }.configureEach {
    val output = javaClass.methods.first { it.name == "getOutputDirectory" }.invoke(this) as org.gradle.api.file.DirectoryProperty
    output.set(layout.buildDirectory.dir("generated/composeAndroidAssets"))
}

tasks.matching { it.name.startsWith("generateResourceAccessors") || it.name.startsWith("prepareComposeResources") || it.name.startsWith("convertXmlValueResources") || it.name.startsWith("copyNonXmlValueResources") }
    .configureEach { dependsOn(packedAssets, composeChangelog) }

val generateAppVersion = tasks.register("generateAppVersion") {
    val name = System.getenv("POKEPLAN_VERSION")?.takeIf { it.isNotBlank() } ?: rootProject.file("VERSION").readText().trim()
    val build = System.getenv("POKEPLAN_BUILD")?.toIntOrNull() ?: 0
    val out = layout.buildDirectory.dir("generated/appVersion")
    inputs.property("name", name)
    inputs.property("build", build)
    outputs.dir(out)
    doLast {
        val file = out.get().file("app-version.properties").asFile
        file.parentFile.mkdirs()
        file.writeText("name=$name\nbuild=$build\n")
    }
}

kotlin {
    androidLibrary {
        namespace = "app.pokeplan.ui"
        compileSdk = 37
        minSdk = 26
        androidResources { enable = true }
    }
    jvm()

    sourceSets {
        jvmMain.configure { resources.srcDir(generateAppVersion) }
        androidMain.configure { resources.srcDir(generateAppVersion) }
        commonMain.dependencies {
            api(project(":app-core"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.components.resources)
            implementation(libs.quickjs.kt)
            implementation("org.jetbrains.compose.ui:ui-backhandler:${libs.versions.compose.get()}")
            implementation("org.jetbrains.androidx.navigationevent:navigationevent-compose:1.1.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation("com.google.zxing:core:3.5.3")
            implementation("junit:junit:4.13.2")
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.ktor.client.java)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
    }
}

compose.desktop {
    application {
        mainClass = "app.pokeplan.ui.MainKt"
    }
}

val testTier = providers.gradleProperty("testTier").getOrElse("release")
require(testTier in setOf("standard", "release", "full"))
val detailedChecks = listOf(
    "world.TeamPickerTest", "RedrawInPlaceTest", "TextCentreTest", "PixelGlideTest",
    "RevealMotionTest", "PixelMotionTest", "PixelMotionLookTest", "LayoutSpacingTest",
    "CopyBudgetTest", "TokenBudgetTest", "MiddleDotTest", "DegreeSignTest",
    "ItemIconAssetsTest", "PmdAssetsTest", "PmdLooksTest",
    "SfxAssetsTest", "StatusEmoteAssetsTest", "StoryMapsAssetTest", "battle.MoveEffectAssetsTest",
    "launcher.FloorAssetsTest", "launcher.TrapFxAssetsTest",
)
val allScreenshots = testTier == "full" || providers.gradleProperty("screenshots").isPresent
val namedTests = gradle.startParameter.taskRequests.flatMap { it.args }.any { it == "--tests" || it.startsWith("--tests=") }
val affectedTests = (rootProject.extra["affectedTestFilters"] as? Map<*, *>)?.get(project.path) as? List<*>
val guardedFiles = files(
    "build.gradle.kts", rootProject.fileTree(rootProject.projectDir) { include("*/src/*Main/kotlin/**/*.kt", "androidApp/src/main/kotlin/**/*.kt") },
    rootProject.file("androidApp/src/main/res"), rootProject.file("assets-manifest.tsv"),
    rootProject.file("assets"), rootProject.file("rip/sky/text/strings.tsv"),
)
val testForks = providers.gradleProperty("testForks").map { it.toInt() }.getOrElse((Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 3))
tasks.withType<Test>().configureEach {
    if (name == "jvmTest") maxParallelForks = testForks
    if (name == "jvmTest" && !allScreenshots && !namedTests && affectedTests == null) filter.excludeTestsMatching("app.pokeplan.ui.ScreenshotTest")
    if (name == "jvmTest" && testTier != "full" && !namedTests && affectedTests == null) filter.excludeTestsMatching("app.pokeplan.ui.launcher.TrapReelTest")
    if (name == "jvmTest") {
        if (testTier == "release" && affectedTests == null) detailedChecks.forEach { filter.excludeTestsMatching("app.pokeplan.ui.$it") }
        if (affectedTests != null && !namedTests) affectedTests.forEach { filter.includeTestsMatching(it as String) }
        inputs.files(guardedFiles).withPropertyName("guardedFiles").withPathSensitivity(PathSensitivity.RELATIVE)
    }
    systemProperty("trapReel.only", providers.gradleProperty("trapReel.only").getOrElse(""))
}
