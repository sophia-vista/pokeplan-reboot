plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
}

val freshTests = providers.gradleProperty("freshTests").isPresent
val python = listOf("python3", "python", "py").firstOrNull { exe ->
    try {
        ProcessBuilder(exe, "--version").redirectErrorStream(true).start().waitFor() == 0
    } catch (e: Exception) {
        false
    }
} ?: "python3"
extra["pythonExecutable"] = python

subprojects {
    tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
        if (freshTests) outputs.upToDateWhen { false }
        outputs.doNotCacheIf("-PfreshTests runs every test") { freshTests }
        testLogging {
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showStackTraces = true
            events("failed")
        }
    }
}

val commentRatchet by tasks.registering(Exec::class) {
    group = "verification"
    description = "Fails when a source file has more comments than config/comment-baseline.txt allows."
    commandLine(python, "tools/comments/comments.py", if (providers.gradleProperty("updateCommentBaseline").isPresent) "update" else "check")
}

val toolTests = listOf(
    "versionToolTest" to "tools/update/test_version.py",
    "releaseWorkflowTest" to "tools/update/test_release_workflow.py",
    "commentToolTest" to "tools/comments/test_comments.py",
    "affectedToolTest" to "tools/testing/test_affected.py",
).map { (name, script) ->
    tasks.register<Exec>(name) {
        group = "verification"
        description = "Runs $script."
        commandLine(python, script)
    }
}

val toolGate by tasks.registering {
    group = "verification"
    description = "Runs the Python tool checks once."
    dependsOn(toolTests)
}

subprojects {
    tasks.matching { it.name == "jvmTest" }.configureEach { dependsOn(commentRatchet) }
}

fun affectedGateTests(): List<String> {
    val fallback = subprojects.filter { it.name != "androidApp" }.map { "${it.path}:jvmTest" } + listOf(":androidApp:testDebugUnitTest", ":toolGate")
    if (providers.gradleProperty("gateAll").isPresent) return fallback
    val command = mutableListOf(python, "tools/testing/affected.py")
    providers.gradleProperty("affectedBase").orNull?.let { command += listOf("--base", it) }
    return try {
        val process = ProcessBuilder(command).directory(rootDir).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor() == 0) output.lines().map { it.trim() }.filter { it.startsWith(":") }.ifEmpty { fallback } else fallback
    } catch (e: Exception) {
        fallback
    }
}

tasks.register("gate") {
    group = "verification"
    description = "Every check before a merge in one run: affected tests, then the app as it is installed."
    val tests = affectedGateTests()
    logger.lifecycle("gate tests: " + tests.joinToString(" "))
    dependsOn(tests)
    dependsOn(":androidApp:assembleDebug")
}
