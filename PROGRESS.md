# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2027-01-01** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **GitHub:** `https://github.com/udvibin/WedgeIt` (`main`)
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps (incl. launcher-proof custom TTF display rendering) + 60/120Hz RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.4 built, unit-tested, R8-verified, visually verified live on `Medium_Phone` emulator (both Studio and pinned `4×4` Home Screen widget), and pushed to GitHub.**

### Verified Baseline (v2.4)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **30 / 30 passing** (9 suites incl. Letterboxd JSON-LD & OMDb parser tests, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.88 MB** (`1,971,043` bytes, incl. 12 bundled static Google Fonts TTFs) |
| Studio 10s 24h Timelapse (`v24_timelapse_t0/t1.png`) | **PASS** — Smooth 60/120Hz sunrise → sunset → moonrise cycle in 10 seconds + Moon phase preview pills |
| Live Pinned `4×4` Home Screen Widget (`v24d_home_*.png`) | **PASS** — True **Fraunces** on `18°` & `The Lunchbox` via high-DPI TTF bitmaps, harmonized serif `3:13 PM`, push-up Focus Block with extended ocean wash, full 4-line Letterboxd synopsis + `Dir.` + `Starring` + Letterboxd & IMDb brand logos |

---

## What Changed in v2.4
- **10-Second 24h Timelapse Preview & Moon Phase Pills (`MainActivity.kt`, `WidgetsGalleryScreen.kt`):**
  - Added `▶ 10s` / `❚❚ Stop` button in the Studio 24h Celestial Scrubber driving a smooth 24-hour cycle every 10.0 seconds across the live sky, ocean, waves, Sun arc, and soft-terminator Moon arc (expanded `isMini` arc lift in `TidalWaveBackground.kt`).
  - Added `Live Moon · Full 100% · Half 50% · New 0%` pills to preview Full Moon brightening vs New Moon darkening on demand.
- **Tighter `4×4` Push-Up Letterboxd + IMDb Card (`widget_one_pager.xml`, `OnePagerWidgetProvider.kt`, `Models.kt`, `MovieParsers.kt`, `FeedSyncRepository.kt`):**
  - Tightened default One-Pager footprint to `4×4` (`minHeight="270dp"`, removed stale `68dp` collapsed gap). Because Android locks a widget's outer bounding box to the launcher grid, expanding the movie card now keeps the Focus Block (`BRIEF ›` / `TASKS ›`) visible and **pushes it cleanly upward** (compacting to 1 line behind a taller gradient wash `bg_tidal_ocean_wash_expanded.xml`).
  - Extended `MovieItem` with `cast`, `letterboxdRating`, `imdbRating`, `imdbId`, and `genres`; upgraded all 5 curated films with official Letterboxd synopses, directors, top 2 starring actors, and ratings.
  - Added `MovieParsers.parseLetterboxdFilmPageHtml` (JSON-LD + IMDb ID extraction), `parseOmdbRatingJson`, live enrichment in `FeedSyncRepository`, and an optional OMDb API key field in `SettingsScreen.kt`.
  - Added crisp Letterboxd 3-dot VectorDrawable (`ic_logo_letterboxd.xml`) and cached gold `IMDb` badge bitmap (`TidalCanvasRenderer.renderImdbBadgeBitmap`).
- **4 Live Curated Typeface Pairings & Launcher-Proof RemoteViews Fonts (`TidalTheme.kt`, `TidalCanvasRenderer.kt`, `widget_one_pager*.xml`):**
  - Bundled 12 compact static TTFs (~520 KB total): **Fraunces + DM Sans** (new default), **Bricolage Grotesque + DM Sans**, **Cormorant Garamond + Manrope**, and **Space Grotesk + Manrope**.
  - Added a 1-row `TYPEFACE` switcher in Studio that updates both the Studio preview and pinned Home Screen widget live.
  - Fixed Pixel Launcher ignoring `@font/` in `RemoteViews` by rendering `iv_temp_hero` and `iv_inline_movie_title` as crisp 3× high-DPI transparent TTF bitmaps via `TidalCanvasRenderer.renderTextBitmap`, while pairing `tc_clock` with matching built-in system families (`serif`, `sans-serif-medium`, `monospace`).

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk
```
