import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// The provider-facing rules that do not need a store: how a phone calendar event maps to a PLAN event, the sync passes, event
// enrichment, Huawei Health reading and the integration list. It depends on the rule modules it reads (plan, heal, link) and on
// nothing in app-core, so the stores can use it and an adapter can be tested without one.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":kit-core"))
            api(project(":plan-core"))
            api(project(":heal-core"))
            api(project(":link-core"))
            api(libs.kotlinx.datetime)
            api(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
