plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

// -Pglobe=on|off picks the globe or the baseline. The application id carries it so both can be installed.
val globe = providers.gradleProperty("globe").getOrElse("on")
// -Pcompile372: the real compileSdk 37.2 (CI). Without it: compile against the installed 37.0 and skip the AAR metadata check.
val real372 = providers.gradleProperty("compile372").isPresent

android {
    namespace = "spike.app"
    if (real372) {
        compileSdk { version = release(37) { minorApiLevel = 2 } }
    } else {
        compileSdk = libs.versions.android.compileSdk.get().toInt()
    }
    defaultConfig {
        applicationId = "spike.globe.${if (globe == "on") "route" else "baseline"}"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = 36
        versionCode = 1
        versionName = "spike"
    }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug") // spike only: installable, never shipped
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
}

// Spike only: android-37.2 is not installed on this machine, so compile against 37.0 and skip the AAR metadata check.
// Compose 1.13.0 and MapLibre Compose 0.22.0 both ask for 37.1+/37.2. A real adoption sets compileSdk 37.2.
if (!real372) tasks.configureEach { if (name.contains("AarMetadata")) enabled = false }
