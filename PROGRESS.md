# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2027-01-01** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **GitHub:** `https://github.com/udvibin/WedgeIt` (`main`)
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps (incl. launcher-proof Google Sans TTF display rendering) + 60/120Hz RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v2.5 built, unit-tested, R8-verified, visually verified live on `Medium_Phone` emulator (Studio + pinned `4×4` Home Screen widget), and pushed to GitHub.**

### Verified Baseline (v2.5)
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **30 / 30 passing** (9 suites incl. Letterboxd JSON-LD & OMDb parser tests, 0 failures) |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.55 MB** (`1,625,546` bytes, 4 static Google Sans TTFs ~250 KB total) |
| Live Pinned `4×4` Home Screen Widget (`v25_home_*.png`) | **PASS** — Google Sans on `18°` & `The Lunchbox ↗`, single-row `Title ↗` + Letterboxd & IMDb badges, 3-line synopsis, single `Dir. · Cast · Year · Runtime` line, color strip removed, massive open ocean window |

---

## What Changed in v2.5
- **Google Sans Everywhere (`res/font/google_sans_*.ttf`, `TidalTheme.kt`, `TidalCanvasRenderer.kt`):**
  - Replaced the 4 previous font pairings (12 TTFs) + `Outfit`/`Geist` + `TYPEFACE` switcher + 3 sibling font XML layouts with **4 compact static Google Sans TTFs** (Regular, Medium, SemiBold, Bold — ~250 KB total), dropping the R8 release APK down to **1.55 MB**.
  - `iv_temp_hero` and `iv_inline_movie_title` continue rendering as crisp 3× transparent Google Sans TTF bitmaps so Pixel Launcher / One UI never fall back to Roboto.
- **Removed Strip & Ultra-Concise Letterboxd Card (`widget_one_pager.xml`, `OnePagerWidgetProvider.kt`, `WidgetsGalleryScreen.kt`):**
  - Removed the color/still strip (`iv_inline_cinema`) completely from the One-Pager (kept intact inside the standalone **Cinema Frame** widget under *More widgets*).
  - Collapsed the expanded Letterboxd section into 4 tight, info-dense lines:
    1. `LETTERBOXD · WATCHLIST`  `⇄  ↻  ▴`
    2. **`<Title> ↗`** *(hyperlink opening Letterboxd / ticketing app)* right beside **`[Letterboxd 3-dot] 4.0  [IMDb] 7.8`**
    3. Concise 3-line official Letterboxd synopsis *(also tappable)*
    4. Single merged credits line: `Dir. <Director> · <Cast 1, Cast 2> · <Year> · <Runtime>m`
  - Lowered `iv_ocean_wash_tall` to `276dp` (`264.dp` in Studio) so the ocean, Sun/Moon arc, and rolling swells stay prominent even when expanded.

---

## Working Agreement & Commands
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease --no-daemon
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk
```
