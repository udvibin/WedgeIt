# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-30** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`) — Native Android *Tidal Wave* custom Home Screen widgets hub
- **Stack:** Kotlin `2.3.20`, AGP `9.0.1`, Gradle `9.1.0`, Jetpack Compose + Material 3, Native `RemoteViews` + `ARGB_8888` `Canvas` Bitmaps + 60fps RenderThread AVDs, DataStore Preferences, Kotlinx Serialization, WorkManager (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`)
- **Branching:** Single-branch directly on `main`
- **Status:** **v1.0 built, unit-tested, R8-verified, and visually verified live on `Medium_Phone` emulator** (ready to push to GitHub once `gh auth login` is complete and sideload to Samsung S25!)

### Verified Baseline
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | **23 / 23 passing** (8 suites, 0 failures, 0 errors) |
| Live emulator (`emulator-5554`, `app-debug.apk`) | **PASS** — Open-Meteo Weather & NAQI, Hacker News + Google News India RSS Brief, OpenAI RSS Radar, `QuickCaptureActivity`, Diagnostics (`8/192 MB` heap, `C:0 N:0 P:0`) |
| Real Home Screen widget pinning | **PASS** — `WedgeIt One-Pager (4×5)` pinned & visually inspected on Pixel Launcher |
| Release R8 build + lint (`:app:assembleRelease`) | **PASS** — zero crashes (`AndroidRuntime:E` empty) on `emulator-5554` |
| Release APK size (`arm64-v8a` + `x86_64`) | **1.41 MB** (`1,481,070` bytes) |
| Debug APK size | **11.35 MB** (`11,904,178` bytes) |

---

## What's Done (v1.0)
- **4 Native *Tidal Wave* Widgets:**
  1. **The One-Pager (`4×5` resizable):** Animated weather AVD + live temp/city/next-3h, native italic serif `TextClock` (tap → Alarms), `Canvas` Indian NAQI / US AQI arc gauge + offline illuminated Moon Phase disc + Golden Hour + dynamic-tinted `↻` refresh, **Circadian Flippable Middle Slot** (`Brief → Tasks → Tonight → Night Tide` with `AlarmManager.getNextAlarmClock()`), and flippable **Movies** card (`In Theatres HI/EN` ↔ `Letterboxd Watchlist`, `★ WATCHLIST · IN THEATRES` crossover badge, 1-tap District / BookMyShow deep link).
  2. **Cinema Frame (`4×2` resizable):** Widescreen still (TMDB backdrop or bespoke coastal/monsoon/noir art print) + on-device extracted **5-color film grading palette strip** + `↻ Next frame` + tap → Letterboxd.
  3. **AI & Release Radar (`4×2` resizable):** Animated *Tidal Wave* horizon showing `"All quiet"` until major AI/Android drops appear (verified live with OpenAI RSS).
  4. **Spark Vault (`4×2` resizable, Anti-Silo Routing):** Last 3 ideas (7-day auto-expiry unless pinned) + 2-second `+ Idea`, `+ Watch`, `+ Task` floating `QuickCaptureActivity`.
- **Host Hub App:** Minimal 3-pill navigation (`Widgets` · `Hub` · `Settings`, no bottom nav bar), live Permission Health panel (zero AccessibilityService, zero `QUERY_ALL_PACKAGES`), GPS + Open-Meteo city search, Letterboxd CSV import, Markdown & JSON backup export, and full local **Diagnostics** with 1-tap Copy JSON / Share.
- **Visual & R8 Fixes Found During Live Testing:**
  - Switched `TidalCanvasRenderer` backdrops & cinema frames to `ARGB_8888` + `DITHER_FLAG` (eliminated gradient banding).
  - Softened One-Pager clock orb behind numerals for maximum contrast.
  - Added `androidx.work.impl.WorkDatabase_Impl.<init>()` ProGuard keep rule (fixed R8 Full Mode startup crash).
  - Added dynamic `setColorFilter` on the One-Pager `↻` refresh button so it stays razor-sharp in both **Summer Day** and **Midnight Tide**.

## What's Next
1. Run `& 'C:\Program Files\GitHub CLI\gh.exe' auth login` and publish `udvibin/WedgeIt`.
2. Plug in Samsung S25 (`adb devices` → `-s <serial> install -r app\build\outputs\apk\release\app-release.apk`) and add your personal Letterboxd username / optional TMDB key.
3. Optional polish: make status bar icons auto-flip to dark ink when **Summer Day** / **Golden Hour** is forced while Android OS is in Dark mode; add direct task check-off action inside the One-Pager `RemoteViews`.

---

## Working Agreement & Commands

### Local (Windows PowerShell)
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

# Unit tests + debug APK + R8 release APK
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon

# Check connected devices & ALWAYS pass -s <serial>
& $adb devices
& $adb -s emulator-5554 install -r app\build\outputs\apk\release\app-release.apk

# Screenshot safely on Windows (do NOT use `> s.png`)
& $adb -s emulator-5554 shell screencap -p /sdcard/s.png
& $adb -s emulator-5554 pull /sdcard/s.png s.png
```
