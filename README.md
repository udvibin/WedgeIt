# WedgeIt

Personal custom Android Home Screen widgets hub — built in native **Kotlin**, **Jetpack Compose**, and **Material 3** (`minSdk = 26`, `targetSdk = 35`), starting with **The One-Pager**: a full-page personalized dashboard widget combining a fancy clock, weather, Indian/US AQI meter, offline moon phase indicator, curated daily brief news, and location-aware Hindi/English movies now playing.

## Highlights
- **Native `RemoteViews` + `Canvas`-to-`Bitmap` Widgets:** Fast, crisp custom gauges/moon visuals, zero WebView bloat, no 30 queries/day caps, and no 7-day inactivity pauses.
- **Direct Deep Links:** Tap the clock → Alarms, Weather → Weather app, Headlines → article in browser, Movies → District / BookMyShow.
- **Minimal Host Hub:** Live widget gallery, 1-tap `requestPinAppWidget`, clean preferences (topics, movie languages, city fallback, AQI scale), and built-in local **Diagnostics** with 1-tap Copy/Share JSON.
- **Cloud & Mobile Friendly:** Ready for Antigravity Remote Agents (`AGENTS.md`, `.agents/environment.json`, `scripts/cloud-setup.sh`) and GitHub Actions APK builds (`.github/workflows/build-apk.yml`).

See [SPEC.md](SPEC.md) for the full product & feasibility spec and [PROGRESS.md](PROGRESS.md) for current status.
