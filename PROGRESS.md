# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-30** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps + 60/120Hz RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.1 built, unit-tested, R8-verified, and visually verified live on `Medium_Phone` emulator** (ready to push to GitHub once `gh auth login` is complete and sideload to Samsung S25!)

### Verified Baseline (v2.1)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **28 / 28 passing** (9 suites incl. `CelestialEngineTest`, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.59 MB** (`1,665,050` bytes) |
| Live Home Screen widget (`v21_04_home_t0/t1.png`) | **PASS** — Real 11:28 PM night sky, curling *Tidal Wave* white sea-foam swells rolling between frames, centered cloud behind `10° ↑16° ↓5°`, `Overcast · Gurugram`, ambient row right below top header |
| Expanded Inline Cinema Card (`v21_06_home_expanded.png`) | **PASS** — 1-tap expand directly inside the Home Screen One-Pager showing clean film still + 5-color grading bar, Title, Director/Year/Runtime/Rating, 2-line synopsis, `⇄ / ↻ / ▴` |

---

## What Changed in v2.1
- **Fixed 11 PM showing Sunset (True Live 24-Hour Sky Always):**
  - Added one-time DataStore migration (`ensureV2AutoCelestialDefault()`) clearing stale `GOLDEN_HOUR` lock from v1.1 and locked `OnePagerWidgetProvider` + live Studio mode to `TidalMood.AUTO`.
  - Refined real-phase Moon & Sun arc peak (`horizonY - 0.14h * sin(π*p)`) to sit cleanly inside the open panoramic sky **below** the ambient bar (`Sunrise 7:13 AM`) with subtle soft earthshine (`0.24` alpha) on the unlit lunar face.
- **Upgraded Weather Header + Centered Behind-Temp Symbols:**
  - Centered all 5 looping weather mini-scene AVDs (`avd_scene_{clear_day,clear_night,cloudy,rain,haze}.xml`) squarely behind `10°`.
  - Properly aligned `10°` + `↑16° / ↓5°` and added crisp 1-word condition prefix: **`Overcast · Gurugram`** (`weatherCodeToShortWord`).
- **Moved Ambient Bar Right Beneath Top Header:**
  - Placed `● 114  ◐ 59%  Sunrise 7:13 AM / Next event  ↻` immediately under Weather + Clock, opening a wide panoramic ocean window across the heart of the widget.
- **Exotic Curling *Tidal Wave* Ocean Swells with Calligraphic White Sea Foam:**
  - Inspired by Jack Brown & Jeff Östberg's *Tidal Wave* music video (Tom Misch & Yussef Dayes): skewed trochoidal breaking-surf curves, tapered variable-thickness white sea-foam caps hugging only curling crests, lacy trailing foam streaks, spray beads, and multi-axis RenderThread animation (`translateX` + `translateY` + `scaleY` heave breathing) in both `avd_ocean_natural_{day,golden,night}.xml` and `TidalWaveBackground.kt`.
- **Expandable Inline Movie → Cinema Frame Card:**
  - Persisted `movieExpanded` state in `WedgeItStore`, wired `ACTION_TOGGLE_MOVIE_EXPAND` in `OnePagerWidgetProvider`, added `TidalCanvasRenderer.renderCinemaStillOnly(...)`, and mirrored the 1-tap inline Cinema Frame Card in `WidgetsGalleryScreen.kt`.

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s <serial> install -r app\build\outputs\apk\release\app-release.apk
```
