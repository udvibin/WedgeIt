# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-30** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps + 60fps RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v1.1 Tidal Wave Visual Overhaul built, unit-tested, R8-verified, and visually verified live on `Medium_Phone` emulator** (ready to push to GitHub once `gh auth login` is complete and sideload to Samsung S25!)

### Verified Baseline (v1.1)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **23 / 23 passing** (8 suites, 0 failures, 0 errors) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.55 MB** (`1,620,658` bytes) |
| Live Home Screen widget verification | **PASS** — Full-bleed `One-Pager` AVD waves & drifting square micro-dots live & animating on Pixel Launcher (`views_bitmap_memory=787840`, zero `RemoteViews` errors) |
| Visual audit (all 3 moods + Hub + Settings + Home) | **PASS** — *High Noon Cove*, *Sunset Surf*, and *Midnight Bioluminescence* verified crisp with zero text washout or clipping |

---

## What Changed in v1.1 (Tidal Wave Visual Overhaul)
- **Typography upgraded (zero serif slop):** Replaced `Instrument Serif Italic` / `Plus Jakarta Sans` / Android system `serif` with **`Outfit`** (`outfit_variable.ttf`) for tight-tracked geometric display/numerals and **`Geist`** (`geist_{regular,medium,semibold,bold}.ttf`) for razor-clean UI copy and tracked micro-labels (`sans-serif-light` + `sans-serif-medium` in `RemoteViews`).
- **3 Vibrant Multi-Stop *Tidal Wave* Color Worlds:**
  - **High Noon Cove (`SUMMER_DAY`):** Vivid azure `#136EC7` → coastal sky `#4BB7EA` → mist → cream, turquoise reef waves, coral/mango square spray specks, crisp white sky text & status bar.
  - **Sunset Surf (`GOLDEN_HOUR`, hero default):** Cobalt twilight `#182B54` → plum `#6D4278` → tangerine `#E85D3F` → mango gold `#F9B248` → peach, electric cerulean/deep reef/abyssal waves, golden/coral/aqua square specks.
  - **Midnight Bioluminescence (`MIDNIGHT_TIDE`):** Ultramarine `#040818` → violet-magenta `#6B2A63`, glowing aqua crests, neon cyan/gold/pink/violet square specks.
- **Full-Bleed 60fps Animated Waves + Sharp Square Micro-Dots:**
  - **Widgets (`res/drawable/avd_tidal_{living,strip}_{sunset,noon,midnight}.xml`):** 6 RenderThread AVDs combining 3 parallax rolling wave layers (seamless `720px` loops + vertical swell bob + bright foam crests) and mirrored sharp square spice/spray micro-dots (PaceBlock aesthetic).
  - **Host App (`ui/components/TidalWaveBackground.kt`):** Full-screen 60fps Compose `Canvas` (`withFrameNanos`) with 220 deterministic Lehmer-PRNG sharp square drifting specks + 4 undulating coastal waves, plus `TidalWaveMiniCanvas` for live animated gallery previews.
- **Radical "Less Is More" Widget & App Redesign:**
  - Removed all 3 opaque nested boxes from `widget_one_pager.xml`; open-air sky header + open wave horizon + translucent ocean ink wash + `0.75dp` hairline dividers + circular color-coded AQI ring (`Outfit` numeral).
  - Simplified `MainActivity.kt` top chrome to a single calm line (`WedgeIt` + `Widgets` / `Hub` pills + Refresh + Settings icons) plus a 1-line mood swatch strip (`Auto` · `Noon` · `Sunset` · `Midnight`) on `WidgetsGalleryScreen`.

---

## What's Next
1. Run `& 'C:\Program Files\GitHub CLI\gh.exe' auth login` and publish `udvibin/WedgeIt`.
2. Plug in Samsung S25 (`adb devices` → `-s <serial> install -r app\build\outputs\apk\release\app-release.apk`) and add your personal Letterboxd username / optional TMDB key.
3. Optional polish: add direct task check-off action inside the One-Pager `RemoteViews`.

---

## Working Agreement & Commands

### Local (Windows PowerShell)
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

# Unit tests + R8 release APK
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon

# Check connected devices & ALWAYS pass -s <serial>
& $adb devices
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk

# Screenshot safely on Windows (do NOT use `> s.png`)
& $adb -s emulator-5554 shell screencap -p /sdcard/s.png
& $adb -s emulator-5554 pull /sdcard/s.png s.png
```
