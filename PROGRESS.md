# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-31** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps + 60/120Hz RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.3 built, unit-tested, R8-verified, and visually verified live on `Medium_Phone` emulator** (ready to push to GitHub once `gh auth login` is complete and sideload to Samsung S25!)

### Verified Baseline (v2.3)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **29 / 29 passing** (9 suites incl. `fullMoonNightIsBrighterThanNewMoonNight`, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.59 MB** (`1,671,110` bytes) |
| Live Home Screen widget (`v23f_home.png`) | **PASS** — Radiant pure-white/ivory optical Sun, centered `↑17° / ↓7°` beside `12°`, unclipped `Cloudy · Gurugram`, `BRIEF ›` pushed up to breach the lowest wave |
| Soft-Terminator Moon (`v23f_studio_midnight.png`) | **PASS** — Shared `BlurMaskFilter` + `DST_OUT` spherical shadow falloff, subtle maria, feathered corona, lunar-phase night sky brightness |

---

## What Changed in v2.3
- **3-Layer Optical Sun & Realistic Soft-Terminator Moon (`TidalCanvasRenderer.kt`, `TidalWaveBackground.kt`):**
  - Replaced the greenish-yellow sun blob with a crisp 3-layer optical sun (pure `#FFFFFF` core + tight corona + wide scatter halo that shifts warmly only near sunrise/sunset).
  - Created shared `renderSoftPhaseMoonBitmap(phaseFraction, brightnessFactor, size)` using `saveLayer` + `PorterDuff.Mode.DST_OUT` + `BlurMaskFilter` so both `RemoteViews` AND Compose render the exact same photographic soft-shaded spherical Moon (transparent unlit side, faint lunar maria, illumination-scaled corona).
- **Moon-Phase Night Sky Brightness (`CelestialEngine.kt`):**
  - Added `moonBrightnessFactor` (`illuminationPct / 100f`): Full Moon brightens the night sky & ocean toward moonlit silver-indigo with brighter water shimmer; New Moon deepens the night sky toward dark obsidian with brighter, denser stars.
  - Both Sun and Moon glide along one clean semicircular arc across 24 hours (`0.12 → 0.88`).
- **Centered `↑H / ↓L` & Wave-Breaching Bottom Text (`widget_one_pager.xml`, `WidgetsGalleryScreen.kt`):**
  - Disabled font padding on `tv_temp` & `tv_temp_hl` inside `center_vertical` so `↑17° / ↓7°` centers squarely with the middle of `12°`.
  - Lifted `panel_collapsed` upward (`marginBottom="68dp"`) so `BRIEF ›` cleanly breaches the lowest rolling wave with zero wasted empty gap.
  - Fixed the `Cloudy · Gurugram` vertical clip inside `OnePagerPreviewCard`.

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk
```
