plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

// -Pglobe=on|off: the globe, or the baseline (same app, no globe, no data file) for the size delta.
val globe = providers.gradleProperty("globe").getOrElse("on")

kotlin {
    androidLibrary {
        namespace = "spike.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources { enable = true } // packs the Compose resources (land data) into the APK
    }
    jvm("desktop") {
        @OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)
        mainRun { mainClass.set("spike.BenchMainKt") }
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = !providers.gradleProperty("iosDynamic").isPresent // -PiosDynamic: a dynamic framework, dead-stripped, as a proxy for the app size delta
        }
    }
    sourceSets {
        val desktopMain by getting { dependencies { implementation(compose.desktop.currentOs) } }
        commonMain {
            kotlin.srcDir("../../common/kotlin")
            kotlin.srcDir(if (globe == "on") "../../globe-a/kotlin" else "../../globe-none/kotlin")
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.ui)
                implementation(compose.components.resources)
                
            }
        }
    }
}

compose.resources {
    packageOfResClass = "spike.res"
    generateResClass = always
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = provider { layout.projectDirectory.dir(if (globe == "on") "../../resources-a" else "../../resources-none") },
    )
}
