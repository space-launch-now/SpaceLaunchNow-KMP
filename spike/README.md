# Globe spike (Tasks#2299). Throwaway. Do not merge.

Two Gradle projects, one app each, same screen: a globe that turns by itself at 30 degrees a second, a 40-point path, a frame meter in the corner.

- `route-a/`: the Canvas globe (Kotlin 2.4.21, Compose Multiplatform 1.12.2: the app's own toolchain).
- `route-b/`: MapLibre Compose 0.22.0 with a globe projection (Kotlin 2.5.0, Compose Multiplatform 1.13.0; compileSdk 37.2 needed, see `androidApp/build.gradle.kts`).
- `common/`: the screen, frame meter, path, land parser. `globe-a/`, `globe-b/`, `globe-none/` (baseline): the part that differs.
- `-Pglobe=off` builds the baseline for the size delta.
- `tools/gen-data.js`: packs Natural Earth 110m land (public domain) and prints the path.

Android: `./gradlew :androidApp:assembleRelease -Pglobe=on` (set ANDROID_HOME). Phone test: install the APK from the `spike-apks` artifact, open it, wait 30 s, read the line at the top (also in logcat tag `GlobeSpike`). For the real frame time run `adb shell dumpsys gfxinfo <package> framestats` after reset.
Desktop: route A `./gradlew :shared:desktopRun --args="<out dir>"` (headless CPU raster frame cost). Route B `:shared:desktopRun` with JDK 25 (window, Vulkan).
