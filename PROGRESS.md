# WedgeIt — Progress & Fresh-Session Handoff

> Single source of truth for starting a fresh session (local or Antigravity Mobile). Last updated: **2026-12-30** (`main`).

## Current State
- **App:** WedgeIt (`com.udvibin.wedgeit`)
- **Stack:** Native Android — Kotlin, Jetpack Compose, Material 3, Native `RemoteViews` + `Canvas` Bitmaps, DataStore, Kotlinx Serialization, WorkManager (Profile A)
- **Branching:** Single-branch directly on `main`
- **Status:** Draft v0.1 spec initialized from `_android-base` (awaiting visual vibe, news topics, TMDB & GitHub visibility lock-in before Kotlin scaffolding)

### Verified Baseline
| Check | Result |
| :--- | :--- |
| Unit tests (`:app:testDebugUnitTest`) | `Not scaffolded yet` |
| Visual check (`android preview render` / emulator) | `Pending` |
| Release build + R8 (`:app:assembleRelease`) | `Pending` |
| Release APK size (`arm64-v8a`) | `— MB` *(target < 5 MB)* |

---

## What's Done
- Initialized `D:\fun\appdev\WedgeIt` from `_android-base` (`AGENTS.md`, `.agents/`, `scripts/cloud-setup.sh`, `.github/workflows/build-apk.yml`, `templates/`, `.gitignore`, `README.md`).
- Wrote feasibility-grounded Draft v0.1 [SPEC.md](SPEC.md) for **The One-Pager** widget (Fancy Clock, Open-Meteo Weather & Indian/US AQI gauge, offline Moon Phase visual, Google News India RSS Daily Brief, TMDB `hi`/`en` Movies + District/BookMyShow deep links).

## What's Next
1. Lock in visual theme, default Daily Brief topics, TMDB key approach, default ticketing app (District vs BookMyShow), and GitHub repo visibility (Private vs Public).
2. Scaffold the Gradle Android project using `templates/` configs (`compileSdk = 35`, Profile A).
3. Implement pure-Kotlin engines + TDD unit tests (`MoonPhaseCalculator`, `AqiCalculator`, `RssBriefParser`, `TmdbMovieParser`, `DeepLinkBuilder`, `DiagnosticsLogic`).
4. Build the Diagnostics module, minimal host gallery/config UI, and **The One-Pager** native widget with `@Preview`s and visual verification.

---

## Working Agreement & Commands

### Local (Windows PowerShell)
```powershell
$env:JAVA_HOME = 'C:/Program Files/Java/jdk-17'
$adb = 'c:\Users\gupta\AppData\Local\Android\Sdk\platform-tools\adb.exe'

# Unit tests + debug APK (once Gradle project is scaffolded)
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon

# Release APK (R8 minified)
.\gradlew.bat :app:assembleRelease --no-daemon

# Check connected devices & ALWAYS pass -s <serial>
& $adb devices
& $adb -s emulator-5554 install -r app\build\outputs\apk\debug\app-debug.apk

# Screenshot safely on Windows (do NOT use `> s.png`)
& $adb -s emulator-5554 shell screencap -p /sdcard/s.png
& $adb -s emulator-5554 pull /sdcard/s.png s.png
```

### Cloud / Headless (Linux Remote Agent)
```bash
# Unit tests
./gradlew :app:testDebugUnitTest --no-daemon

# Headless Compose @Preview PNG + component-tree rendering (no emulator needed)
android preview list --reference "gradle://.?:app@debug"
android preview render "gradle://.?:app@debug" --fqn "<package>.<FileKt>.<PreviewName>" --component-tree
```
