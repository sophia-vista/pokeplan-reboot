plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.ksp) apply false
}

subprojects {
    tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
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
    commandLine("python3", "tools/comments/comments.py", if (providers.gradleProperty("updateCommentBaseline").isPresent) "update" else "check")
}

subprojects {
    tasks.matching { it.name == "jvmTest" }.configureEach { dependsOn(commentRatchet) }
}
