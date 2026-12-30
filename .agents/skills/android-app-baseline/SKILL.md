---
name: android-app-baseline
description: >-
  Use this skill when scaffolding a new native Kotlin Jetpack Compose Android app,
  adding the standard local Diagnostics module (rotating JSONL log, crash handler,
  live metrics, 1-tap JSON export), preparing a repo for Antigravity Mobile /
  Remote Agents cloud sessions, or auditing an existing Android app against the
  owner's quality, privacy, contrast, and APK-size baseline.
---

# Android App Baseline Skill

Standard workflow for building personal, offline-first, banking-safe native Android apps in **Kotlin + Jetpack Compose + Material 3**.

## 1. Scaffold a New App

1. Confirm or lock `SPEC.md` first (copy from `SPEC.template.md`). If scope is vague, ask concise clarifying questions or suggest `/grill-me`.
2. Choose the toolchain profile (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`, `JDK 17`):
   - **Profile A (Default — Lightweight):** Compose BOM + Material 3 + DataStore Preferences + Kotlinx Serialization JSON (AGP `9.0.1`, Gradle `9.1.0`, Kotlin `2.3.20`).
   - **Profile B (Relational DB):** Add Room `2.6.1` + KSP `2.0.21-1.0.28` (AGP `8.7.3`, Gradle `8.12`, Kotlin `2.0.21`). Add SQLCipher `4.6.1` + `androidx.sqlite:2.4.0` **only** when DB-level encryption is explicitly required.
3. Apply baseline Gradle/R8 configs from `templates/gradle.properties`, `templates/proguard-rules.pro`, and `templates/libs.versions.toml`.
4. Create `qa` buildType (`applicationIdSuffix = ".qa"`) so test installs never overwrite personal phone data.
5. Verify permissions stay minimal and banking-safe:
   - No `INTERNET` / `ACCESS_NETWORK_STATE` unless required in `SPEC.md`.
   - No `BIND_ACCESSIBILITY_SERVICE` unless explicitly approved.
   - No `QUERY_ALL_PACKAGES` (use scoped `<queries>`).
   - Add plain-English onboarding and a live **Permissions** health section in Settings that re-checks on `onResume`.

## 2. Add the Mandatory Diagnostics Module

Read and follow [references/diagnostics-blueprint.md](./references/diagnostics-blueprint.md) to implement:
- `DiagnosticsModels.kt` (events, session summaries, device snapshot, export bundle).
- `DiagnosticsLogic.kt` (pure-Kotlin JSONL codec, trimming caps, crash formatting, `FrameStatsCalculator`).
- `DiagnosticsRecorder.kt` (background writer, rotating local storage, uncaught exception handler that chains to the default handler, optional toggleable zero-alloc fast path).
- `DiagnosticsScreen.kt` / tab (live cards, filter chips, recent sessions, 1-tap **Copy JSON**, **Share**, **Clear**).
- `DiagnosticsLogicTest.kt` (pure JVM unit tests).

## 3. UI, Craft & Anti-Regression Checklist

- Maintain a **Design Taste Log** (Approved vs Rejected) in `SPEC.md` or `THEMES.md`.
- Avoid generic neon/purple gradients, frosted glassmorphism, or unnecessary bottom nav bars.
- Audit contrast on **all four** surfaces: Light mode, Dark mode, footer/overlay text over textured/shader backgrounds, and **notifications in Dark mode**.
- Set `fontFeatureSettings = "tnum"` on all clocks, timers, counters, and currency values.
- Make time/duration scroll wheels **loop** (`59 -> 00`) with mechanical haptics (`PRIMITIVE_CLICK` / `EFFECT_CLICK`) and tap-to-type numeric entry.
- Provide full-bleed adaptive icons (`[18..90]` inside `108dp` canvas) with Android 13+ `<monochrome>` and monochrome notification small icon (`ic_stat_*.xml`).
- Include **offline backup/restore** (JSON or CSV) and **Reset to Default** for editable built-in presets.

## 4. Verification Ladder (Cloud & Local)

1. **JVM unit tests:** `./gradlew testDebugUnitTest` (must pass — pure-Kotlin engine + diagnostics tests).
2. **Mandatory `@Preview`s:** Every screen & modal declares Light, Dark, Empty, Active, and Edge/Error previews.
3. **Visual confirmation:**
   - **Cloud / headless VM (no emulator):** Run `android preview list --reference "gradle://.?:app@debug"` then `android preview render "gradle://.?:app@debug" --fqn "<fqn>" --component-tree`. Inspect the PNGs and component trees, and surface screenshots in chat/artifacts.
   - **Local PC / Remote Control:** Use the Compose Preview sidecar and/or `emulator-5554` (`android screen capture`, `android layout`, Device Hub).
4. **Release check:** `./gradlew assembleRelease` — verify R8 Full Mode succeeds and report APK size (target `< 5 MB`).
5. **ADB safety:** Always run `adb devices` and pass `-s <serial>` explicitly. Never install `.qa` builds on a physical phone. On Windows PowerShell, pull screenshots via `/sdcard/s.png` (never redirect binary `> s.png`).
6. **Handoff:** Push directly to `main` and update `PROGRESS.md`.
