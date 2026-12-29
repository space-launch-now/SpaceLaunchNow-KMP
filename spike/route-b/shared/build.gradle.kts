plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

// -Pglobe=on|off: the globe, or the baseline (same app, no globe, no data file) for the size delta.
val globe = providers.gradleProperty("globe").getOrElse("on")
val real372 = providers.gradleProperty("compile372").isPresent // see androidApp/build.gradle.kts

kotlin {
    androidLibrary {
        namespace = "spike.shared"
        if (real372) {
            compileSdk { version = release(37) { minorApiLevel = 2 } }
        } else {
            compileSdk = libs.versions.android.compileSdk.get().toInt()
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources { enable = true } // packs the Compose resources (land data) into the APK
    }

    jvm("desktop") {
        @OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)
        mainRun { mainClass.set("spike.WindowMainKt") }
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = !providers.gradleProperty("iosDynamic").isPresent // -PiosDynamic: a dynamic framework, dead-stripped, as a proxy for the app size delta
        }
    }
    sourceSets {
        val desktopMain by getting { dependencies { implementation(compose.desktop.currentOs); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0"); implementation("org.maplibre.compose:maplibre-compose-runtime-windows-x64:0.22.0") } }
        commonMain {
            kotlin.srcDir("../../common/kotlin")
            kotlin.srcDir(if (globe == "on") "../../globe-b/kotlin" else "../../globe-none/kotlin")
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.ui)
                implementation(compose.components.resources)
                if (globe == "on") implementation(libs.maplibre.compose)
            }
        }
    }
}

compose.resources {
    packageOfResClass = "spike.res"
    generateResClass = always
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = provider { layout.projectDirectory.dir(if (globe == "on") "../../resources-b" else "../../resources-none") },
    )
}

// Spike only: see androidApp/build.gradle.kts.
if (!real372) tasks.configureEach { if (name.contains("AarMetadata")) enabled = false }
