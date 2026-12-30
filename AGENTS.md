# WedgeIt — Android App Baseline Rules (`AGENTS.md`)

Always follow these baseline rules for this native Android repository. Full rationale lives in `..\ANDROID_BASE_SPEC.md` (if present) and the `android-app-baseline` skill.

## 1. Tech Stack & Targets
- **Native Kotlin + Jetpack Compose + Material 3** (no Flutter, no KMP unless explicitly requested).
- **SDK:** `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`, `JDK 17` (`jvmTarget = 17`).
- **Pin AndroidX deps** for `compileSdk = 35` compatibility (e.g., `core-ktx <= 1.16.0`, `activity-compose <= 1.10.1`) so builds do not fail requiring `android-36`.
- **DI:** Use a lightweight manual `AppContainer` unless app complexity explicitly warrants Hilt.
- **Persistence & Scheduling:** Profile A — DataStore Preferences + Kotlinx Serialization JSON + `WorkManager` (for periodic widget refreshes, minimum 15 min floor).
- **Widgets:** Native `AppWidgetProvider` + `RemoteViews` + off-screen `Canvas`-to-`Bitmap` rendering for razor-sharp gauges, moon phase, and tiny APK size.

## 2. Privacy & Banking-Safe Permissions (WedgeIt Exceptions)
- **Allowed network & coarse location permissions** (strictly justified by `SPEC.md`):
  - `INTERNET` and `ACCESS_NETWORK_STATE` — Open-Meteo Weather & Air Quality APIs, Google News India / custom RSS feeds, and optional TMDB movies API.
  - `ACCESS_COARSE_LOCATION` — local Weather, AQI, and city detection for Now Playing movies (always support a manual city fallback when permission is denied).
- **Zero `BIND_ACCESSIBILITY_SERVICE`:** Never declare an Accessibility service — banking and UPI apps block or warn when Accessibility is enabled.
- **No `QUERY_ALL_PACKAGES`:** Use scoped `<queries>` intent filters limited strictly to:
  - Clock alarms (`android.intent.action.SHOW_ALARMS`)
  - Weather app intent
  - District (`com.application.zomato.district`)
  - BookMyShow (`com.bt.bms`)
  - `https` browser intents
- Include plain-English permission onboarding and a live **Permission Health** section in Settings that refreshes on `onResume` with 1-tap Android Settings deep links.

## 3. Architecture, Reliability & Diagnostics
- Keep domain logic (Indian NAQI / US AQI math, offline moon phase astronomical calculation, RSS topic/mute filtering, TMDB response parsing, deep-link builders, diagnostics logic) in **pure-Kotlin packages** with zero `android.*` imports, covered by fast JVM unit tests (`testDebugUnitTest`).
- Anchor refresh throttles and cache staleness to monotonic/epoch timestamps cleanly; cache the last good payload on disk so the widget never renders blank when offline.
- Keep all network, file, and bitmap decoding I/O off the Main thread. Keep `RemoteViews` binder payloads well under **1 MB**.
- **Mandatory Diagnostics module:** Ship rotating local-only JSONL logs (`filesDir/diagnostics/`), an uncaught exception handler (never masking the default handler), device/app/permission snapshot, fetch latencies / parse & ISP errors / refresh history, **1-tap Copy JSON & Share** export, and unit tests. Use `.agents/skills/android-app-baseline/references/diagnostics-blueprint.md`.

## 4. Visual Craft & Anti-Regression
- No generic neon/purple gradients or frosted glassmorphism. Follow the locked `SPEC.md` (and `THEMES.md` if added).
- **Contrast audit required** across Light mode, Dark mode, widget overlays over Home Screen wallpapers, and notifications in Dark mode.
- Apply `fontFeatureSettings = "tnum"` (tabular numerals) on all clocks, temperatures, AQI readouts, and counters.
- Adaptive icons must fill the `72dp` safe mask (`[18..90]` in `108dp` canvas) with an Android 13+ `<monochrome>` layer and monochrome notification small icon.

## 5. APK Size, Build Safety & Verification
- Release build: `isMinifyEnabled = true`, `isShrinkResources = true`, R8 Full Mode, `nonTransitiveRClass=true`, `en`-only resources, `arm64-v8a` ABI filter for release (`arm64-v8a` + `x86_64` for debug), `jniLibs.useLegacyPackaging = false`, strip `Log.v/d/i` & Compose source/trace markers, avoid `material-icons-extended`.
- Maintain a `qa` buildType (`applicationIdSuffix = ".qa"`) for isolated automated tests. Keep release signing keystores gitignored.
- **Multi-device ADB safety:** Always check `adb devices` and pass `-s <serial>` explicitly. Never install `.qa` builds or seed fake data on a physical phone. On Windows PowerShell, pull screenshots via `/sdcard/s.png` (never `> s.png`).
- **Mandatory `@Preview`s:** Every screen and modal must include `@Preview` functions for **Light**, **Dark**, **Empty**, **Active/Populated**, and **Error/Edge** states.
- **Verification before claiming done:**
  1. Run `./gradlew testDebugUnitTest` (all passing).
  2. Visual check: in headless/cloud VMs (no emulator), run `android preview render` and inspect the generated PNGs + component-tree JSON (surface screenshots to the user). Locally, use the Compose Preview sidecar and/or emulator (`android screen capture` / `android layout`).
  3. Run `./gradlew assembleRelease` when shipping and report the release APK size.

## 6. Git & Handoff
- Push directly to **`main`** (no PRs unless requested).
- Update `PROGRESS.md` after significant milestones with verified test counts, APK sizes, and next steps.
