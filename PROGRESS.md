# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-31** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps + 60/120Hz RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.2 built, unit-tested, R8-verified, and visually verified live on `Medium_Phone` emulator** (ready to push to GitHub once `gh auth login` is complete and sideload to Samsung S25!)

### Verified Baseline (v2.2)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **28 / 28 passing** (9 suites incl. `CelestialEngineTest`, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.59 MB** (`1,671,098` bytes) |
| Live Home Screen widget (`v22_04/05_home_t0/t1.png`) | **PASS** — 6 smooth translucent cubic-Bézier ocean swells, soft double-pass feathered sea-foam mist, unclipped `12° ↑17° ↓7°`, `Cloudy · Gurugram`, `10:20 AM`, ambient bar right under header, sun clear in sky |
| Painterly Real-Phase Moon (`v22_03_studio_midnight.png`) | **PASS** — Transparent unlit side (zero black Yin-Yang half-disc), warm pearl limb shading, subtle maria, soft corona |

---

## What Changed in v2.2
- **Fixed the awful Yin-Yang Moon:**
  - Removed the opaque dark half-circle in both `TidalCanvasRenderer.renderCelestialBackdrop` (using `saveLayer` + `PorterDuff.Mode.DST_OUT` masking) and `TidalWaveBackground.drawPhaseMoon` (using an exact analytical crescent/gibbous lit-only `Path`). Now the unlit side melts transparently into the real night sky with warm pearl limb shading (`#FFFDF7 → #D2E2F0`), faint lunar maria, and a feathered corona.
  - Lowered Moon & Sun arc framing into the open panoramic window clear of the ambient row (`Sunrise 7:13 AM` / `Sunset 5:35 PM`).
- **Fixed the v2.1 wave regression (smooth translucent cubic-Bézier swells):**
  - Replaced jagged white foam polygons, dashed stick lines, pixel clumps, and `scaleY` distortion with **6 smooth Catmull-Rom → Cubic Bézier (`C`) translucent ocean swells** (`fillAlpha` `0.38..0.94`), **soft double-pass feathered sea-foam mist** (`4.2px @ 0.09` bloom + `1.1px @ 0.28` crest lip), and **tapered elliptical water-glitter ripples** drifting at prime-ratio 60/120Hz periods in `avd_ocean_natural_{day,golden,night}.xml` and `TidalWaveBackground.kt`.

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk
```
