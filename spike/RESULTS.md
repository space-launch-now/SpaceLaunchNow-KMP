# Globe spike results (Tasks#2299). Throwaway. Do not merge.

Every number has its place of measurement beside it. No number here came from a phone.

## Frame time

| What | Where measured | Tool | p50 / p95 / p99 |
|---|---|---|---|
| A: one `render()` of the whole screen, with the globe | JVM headless, Skia CPU raster, 1080x2400 at 2.75x, AMD Ryzen 9 7950X3D | `route-a` `desktopRun`, 1800 frames, 3 runs | 3.74-3.88 / 5.09-5.53 / 7.14-7.46 ms |
| A baseline: same screen, no globe | same | same, `-Pglobe=off`, 3 runs | 2.15-2.54 / 2.95-4.06 / 3.40-4.72 ms |
| A: time inside the globe's draw block | same | in-app `FrameMeter` | 0.16-0.22 / 0.26-0.38 / 0.41-0.54 ms (records commands only) |
| B: display interval, globe turning | Windows desktop window, Vulkan, NVIDIA RTX 5080, 240 Hz display | in-app `FrameMeter` (about 3,500 frames) | 4.16 / 4.4-4.9 / 5.0-6.5 ms (display bound: 240.0 fps) |

B has no render-time number: MapLibre renders on its own thread and the meter sees only the display interval, which a fast GPU pins to the refresh rate.
Not measured: any Android number (the T3 device tool failed: ffmpeg with libx264 is missing on the T3 server's PATH), any iOS number (no Xcode here), the gate (p95 under 12 ms on a 3-4 GB Android phone and on the oldest iOS 18 iPhone).

## Size (release build, R8 and resource shrinking on, debug-signed; same bytes locally and on CI)

| | baseline (no globe) | with globe | delta |
|---|---|---|---|
| A, arm64-v8a APK | 682,486 | 698,866 | +16,380 bytes (16 KB) |
| A, universal APK | 732,559 | 748,939 | +16,380 bytes |
| B, arm64-v8a APK | 714,318 | 17,216,913 | +16,502,595 bytes (16.5 MB) |
| B, armeabi-v7a APK | 711,592 | 12,768,751 | +12,057,159 bytes |
| B, x86_64 APK | 714,467 | 19,575,880 | +18,861,413 bytes |
| B, universal APK (4 ABIs) | 763,879 | 65,664,840 | +64.9 MB |
| A, arm64 APK, gzip -9 of the file (a download estimate) | 611,499 | 620,076 | +8.6 KB |
| B, arm64 APK, gzip -9 of the file (a download estimate) | 648,783 | 8,840,375 | +8.2 MB |
| iOS A, arm64 release framework (dynamic, dead-stripped), binary | 28,750,888 | 28,811,040 | +60,152 bytes |
| iOS A, same, zipped | 9,511,819 | 9,531,366 | +19,547 bytes |
| iOS B, binary | 27,597,664 | 50,374,240 | +22,776,576 bytes (21.7 MB) |
| iOS B, zipped | 9,135,997 | 17,288,908 | +8,152,911 bytes (7.8 MB) |

The iOS rows are a proxy (a framework, not an IPA); the app has no real IPA to compare. The baselines differ between A and B because B is on Kotlin 2.5.0 and Compose 1.13.0.
The real app was not measured: `androidApp/google-services.json` is not on this PC, and an invented one would not be a measure.

## What B needs
- Kotlin 2.5.0, Compose Multiplatform 1.13.0, lifecycle 2.11, and compileSdk 37.2. Compose 1.13.0 itself asks for 37.1 or later, so the compileSdk bump comes with Compose, not only with MapLibre.
- Java 25 for the desktop target only. The Android build ran on Java 25 and needed nothing else. Desktop also needs the `maplibre-compose-runtime-windows-x64` (or the OS's) artifact and `kotlinx-coroutines-swing`, and the window must be wrapped in `ProvideDesktopMapPresentationHost(rememberDesktopAwtMapPresentationHost(window))`.
- Android: `libmaplibre-native-c.so` is 15.9 MB per ABI (stored uncompressed in the APK).

## What A needs
- Nothing new. It runs on the app's toolchain (Kotlin 2.4.21, Compose 1.12.2).
- Horizon clipping is required: clamping far-side points to the limb fills the whole disc for rings that wrap the back (Afro-Eurasia). The spike clips each ring at z = 0, pairs each exit with the next entry along the limb, and draws the arc. This is T3's real work.

## Not in either spike
No SimPath model, no gestures, no day and night shading, no marker in B, no graticule in B, no Antarctica handling beyond the clipping.
