# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-30** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps + 60fps RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.0 Living 24-Hour Celestial Ocean & Lindy One-Pager built, unit-tested, R8-verified, and visually verified live on `Medium_Phone` emulator** (ready to push to GitHub once `gh auth login` is complete and sideload to Samsung S25!)

### Verified Baseline (v2.0)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **28 / 28 passing** (9 suites incl. `CelestialEngineTest`, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.59 MB** (`1,664,806` bytes) |
| Live Home Screen widget (`v20p_home_t0/t1.png`) | **PASS** — Natural multi-harmonic swells & behind-temp clouds visibly animating, unclipped `10° ↑16° ↓5°`, `11:09 PM`, zero lines/boxes |
| 24h Studio visual audit | **PASS** — Live Sunset, Solar Noon, and Midnight+Rain verified with soft feathered clouds, phase-accurate moon, slim hairline scrubber |

---

## What Changed in v2.0
- **Continuous 24-Hour Celestial & Lunar Engine (`domain/CelestialEngine.kt`):**
  - Anchors sky gradient, ocean water palette, sun arc (left horizon at exact `sunriseEpochMs` → solar noon peak → right horizon at exact `sunsetEpochMs`), real **phase-accurate Moon arc**, water glitter reflection column, **AQI haze veil**, and **single-hue time-of-day particles** (champagne dawn → white noon → warm amber sunset → silver-ice night) continuously across 24 hours.
  - Default sync interval set to **15 min** so Home Screen widgets glide smoothly through sunrise, day, sunset, and night.
- **Natural Multi-Harmonic Ocean Waves (Zero Cartoon Sine Cutouts):**
  - Replaced rigid 90px bumps & thick white outlines with full `360px`-period asymmetric 3-harmonic ocean swells, translucent water gradients, subtle crest sheen, and shimmering horizontal glitter reflection bars in both Compose (`TidalWaveBackground.kt`) and 3 RenderThread AVDs (`avd_ocean_natural_{day,golden,night}.xml`).
- **Behind-Temperature Animated Weather Mini-Scenes (`avd_scene_*.xml`):**
  - 5 soft looping AVDs (`clear_day`, `clear_night`, `cloudy`, `rain`, `haze`) sit directly behind `10° ↑16° ↓5°` and `Gurugram` — replacing `10° 9° 9°`.
- **AM / PM Clock + Native Calendar Integration (`data/CalendarHelper.kt`):**
  - Added crisp `AM`/`PM` (`TextClock format12Hour="a"`) beside the light clock numerals.
  - Added banking-safe optional `READ_CALENDAR` permission + `CalendarContract.Instances` reader surfacing the next upcoming 24-hour event directly in the ambient row (tapping opens the native Calendar app; gracefully shows upcoming Sunset/Sunrise when denied or clear).
- **Lindy Line-Free, Box-Free One-Pager (`widget_one_pager.xml`):**
  - Removed all horizontal divider lines, nested boxes, and bordered pills — pure negative space, calm typography hierarchy, glowing AQI dot, tiny moon disc, floating focus block (tap header to cycle `Brief → Tasks → Tonight → Night`), and quiet movie whisper row.
- **Focused Studio App (`WidgetsGalleryScreen.kt`, `MainActivity.kt`):**
  - Interactive **24-hour Celestial Scrubber** (slim `4dp` track with sunrise/sunset markers + `Live` reset) and **Weather preview pills** (`Live · Clear · Cloudy · Rain · Haze`) driving both the full-screen canvas and One-Pager preview live.
  - Secondary widgets (`Radar`, `Cinema Frame`, `Sparks`) tucked cleanly behind a `"More widgets"` toggle.

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk
```
