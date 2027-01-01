# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2027-01-01** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **GitHub:** `https://github.com/udvibin/WedgeIt` (`main`)
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps (launcher-proof Google Sans TTF rendering) + 60/120Hz RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.6 built, unit-tested, R8-verified, visually verified on `emulator-5554`, installed & launched cleanly on Samsung Galaxy S25 (`RZGL81CKA4T`), and pushed to GitHub.**

### Verified Baseline (v2.6)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **30 / 30 passing** (9 suites, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero `AndroidRuntime:E` crashes on emulator **and** Samsung S25 |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.55 MB** (`1,625,578` bytes) |
| Thumb-Friendly `4×4` Widget (`v26_home_*.png`) | **PASS** — Larger Google Sans text + `36–40dp` tap targets (`+`, `▾`, `⇄`, `↻`, `▴`, refresh) with zero clipping or overflow |
| Self-Starter Banner & Settings (`v26_studio_banner.png`, `v26_settings.png`) | **PASS** — Guided `FINISH SETUP · 0/3` banner + simplified 3-card Settings with 1-tap Letterboxd / TMDB / OMDb guides & collapsed `Advanced` |

---

## What Changed in v2.6
- **Thumb-Friendly Widget Sizing (`widget_one_pager.xml`, `OnePagerWidgetProvider.kt`):**
  - Enlarged display/body text across the One-Pager (`iv_temp_hero` 44dp / 42sp, `tc_clock` 40sp, `tv_city_condition` 12.5sp, `tv_aqi_inline` / `tv_moon_pct` / `tv_next_event` 12.5sp, `tv_mid_row_0` 13.5sp, `iv_inline_movie_title` 24dp / 17sp, `tv_inline_movie_synopsis` 12sp, `tv_inline_movie_credits` 11sp).
  - Bumped all tappable button targets to `36–40dp` (`btn_refresh_one_pager`, `btn_middle_add`, `btn_movie_expand`, `btn_toggle_movies_tab`, `btn_shuffle_movies`, `btn_inline_*`) and made `tv_moon_pct` & `tv_inline_movie_credits` tappable too.
  - Raised `iv_ocean_wash_tall` to `304dp` to keep the expanded Focus Block crisp over the waves.
- **Self-Starter Setup Banner (`WidgetsGalleryScreen.kt`, `MainActivity.kt`):**
  - Added dismissible `FINISH SETUP · X/3` banner right below the Hero widget preview showing only missing connections (`Location`, `Connect Letterboxd`, `Local Screenings`, optional `Calendar`) with 1-tap `Allow` / `Set up` buttons.
- **Simplified Settings with Step-by-Step Guides (`SettingsScreen.kt`):**
  - Reorganized into 3 focused cards (**Movies & Letterboxd**, **Location, Calendar & AQI**, **Daily Brief**) + 1 collapsed **Advanced** accordion (mute keywords, circadian toggle, sync interval, backup export, diagnostics).
  - Added plain-English setup steps, live status pills (`Connected`/`Optional`, `Live`/`Curated`), 1-tap links (`Open Letterboxd ↗`, `Get Free TMDB Key ↗`, collapsible `Get Free OMDb Key ↗`), and a prominent `Save & Sync Movies` button.

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s RZGL81CKA4T install -r app\build\outputs\apk\release\app-release.apk
```
