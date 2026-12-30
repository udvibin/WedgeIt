# WedgeIt — Product & Technical Specification

> **Status:** Draft v0.1 (Pending visual theme, news topics, TMDB & repo visibility lock-in)  
> **Platform:** Android (Native — Kotlin, Jetpack Compose, Material 3, Native `RemoteViews` + `Canvas` Bitmaps)  
> **Distribution:** Personal sideload (`adb install -r` / GitHub Actions APK)  
> **Package ID:** `com.udvibin.wedgeit`  
> **Profile:** Profile A — Lightweight Local App (`DataStore` + `Kotlinx Serialization` + `WorkManager`)

---

## 1. Vision & Core Promise
- **What WedgeIt is:** A single personal hub app built to host hyper-personalized native Android Home Screen widgets — one drawer icon, one tiny APK, shared caching, settings, and diagnostics, with zero subscription caps, zero 30 queries/day limits, and zero 7-day inactivity pauses.
- **Flagship Widget #1 — "The One-Pager":** A full-page resizable (`4×6` / `5×6` on Samsung One UI) personalized dashboard combining a fancy clock, weather, AQI meter, dedicated moon phase indicator, curated daily brief news, and location-aware Hindi/English movies now playing — with every section tappable to jump straight into the right app.
- **Explicit Non-Goals (Out of Scope for v1):**
  - No accounts, login, cloud backend, analytics, or ads.
  - No live cinema showtime/seat scraping from District or BookMyShow (both lack public APIs and sit behind strict anti-bot WAFs).
  - No inline `EditText` or embedded `WebView` inside widgets (blocked or fragile on standard Android `RemoteViews`).
  - No in-app AI widget generator yet (reserved for optional Phase 2 JSON-DSL tab).

---

## 2. Host App Shell (Minimal Novelty Hub)
The app itself stays intentionally minimal — it exists to configure, preview, pin, and diagnose widgets:
1. **Widgets Gallery (Home):** Live preview of *The One-Pager*, last-updated timestamp, 1-tap **Refresh Now**, and 1-tap **Add to Home Screen** (`AppWidgetManager.requestPinAppWidget`).
2. **Configure Sheet / Screen:**
   - **Location:** Toggle GPS coarse location vs. manual city search/fallback (Open-Meteo geocoding).
   - **AQI Scale:** `Indian NAQI (CPCB)` *(default)* or `US AQI`.
   - **Daily Brief Topics:** Editable list of interest topics + mute/block keywords + optional custom RSS/Atom feed URLs.
   - **Movies:** Language filter (`Hindi` / `English`, both ON by default), preferred ticketing app (**District** `com.application.zomato.district` vs **BookMyShow** `com.bt.bms`), optional free **TMDB API key** stored locally in DataStore.
   - **Appearance:** Theme polarity (`Dark` / `Light` / `System`) + accent/world palette (to be locked before coding).
3. **Settings & Diagnostics:**
   - Live **Permission Health** panel (`ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS` optional) refreshing on `onResume` with 1-tap Android Settings deep links.
   - Refresh interval selector (`15m`, `30m`, `60m`, `Manual only`).
   - Built-in **Diagnostics** section (live health, fetch latencies, parse/ISP errors, crash log, 1-tap **Copy JSON / Share / Clear**).

---

## 3. Widget #1 — "The One-Pager" (`4×6` / `5×6` Resizable)

All elements fit cleanly on one full Home Screen page (and stay well under Android's **~1 MB Binder IPC payload cap**).

| Section | Data Source & Cost | Visual Rendering | Tap Action (Deep Link) |
| :--- | :--- | :--- | :--- |
| **1. Fancy Clock & Date** | Device clock (0 API calls, 0 battery) | Native `TextClock` with custom editorial typography & `tnum` feel | `AlarmClock.ACTION_SHOW_ALARMS` (opens Clock → Alarms directly) |
| **2. Weather** | **Open-Meteo Weather API** (100% free, zero API key) + `ACCESS_COARSE_LOCATION` / manual city | Crisp current temp, condition, High/Low, feels-like, city label | Launches installed Weather app (Samsung Weather / system weather intent) with WedgeIt fallback sheet |
| **3. AQI Meter** | **Open-Meteo Air Quality API** (100% free, zero API key) | Custom `Canvas`-to-`Bitmap` arc gauge computing **Indian NAQI (CPCB)** from PM2.5/PM10 (or US AQI) + severity band | Opens WedgeIt AQI detail card (PM2.5, PM10, advice, trend) |
| **4. Moon Phase Indicator** | **100% offline** pure-Kotlin synodic phase math | Custom `Canvas`-to-`Bitmap` accurate illuminated crescent/gibbous silhouette + phase name + illumination % + next Full/New Moon | Opens WedgeIt Moon detail card (age, rise/phase calendar) |
| **5. Daily Brief (Curated News)** | **Google News India RSS** (`hl=en-IN&gl=IN`) + optional custom RSS/Atom feeds | Top 3–5 curated headlines (or vertically scrollable `ListView` inside the widget) filtered by your interest topics & mute keywords | Opens article URL in browser + 1-tap refresh/cycle control |
| **6. Movies Now Playing (HI / EN)** | **TMDB API** (`/discover/movie?region=IN&with_original_language=hi\|en&with_release_type=2\|3`, free key) + graceful fallback/ISP-error state | Current Hindi & English theatrical releases tagged with your detected city (language badge + rating/title) | Opens **District** (`com.application.zomato.district`) or **BookMyShow** (`com.bt.bms`) with browser fallback for instant booking |

> **Honest Feasibility Note on Movies & Booking:**  
> Exact cinema showtimes and seat maps live exclusively inside District and BookMyShow behind private APIs and anti-bot WAFs, so scraping them in a widget would break constantly. WedgeIt solves this cleanly: **TMDB** reliably tracks Hindi & English theatrical releases in India (with optional note/fallback if an Indian ISP throttles TMDB), and **tapping a movie or the Movies header jumps straight into District or BookMyShow** to book tickets in 1 tap.

### Refresh & Offline Resilience
- **Periodic background sync:** `WorkManager` (`NetworkType.CONNECTED`), default `30–60 min` (OS minimum floor is `15 min`).
- **Instant manual sync:** Dedicated refresh icon directly on the widget header.
- **Offline disk cache:** Stores the last valid serialized snapshot per section (Weather, AQI, News, Movies) with staleness timestamps so the widget never flashes blank on flaky networks.
- **Pure-Kotlin engines (zero `android.*` imports):**
  - `MoonPhaseCalculator` (synodic month math, illumination %, phase label, next new/full moon).
  - `AqiCalculator` (CPCB Indian NAQI breakpoints + US EPA AQI breakpoints from PM2.5/PM10).
  - `RssBriefParser` (RSS/Atom parsing, topic matching, mute-keyword filtering, deduplication).
  - `TmdbMovieParser` (strict `hi`/`en` theatrical filter + graceful error classification).
  - `DeepLinkBuilder` (Clock alarms, Weather, District, BookMyShow, browser URLs).

---

## 4. Permissions Budget (Banking-Safe)
- `INTERNET` & `ACCESS_NETWORK_STATE`: **YES** *(Weather, AQI, RSS News, optional TMDB Movies)*
- `ACCESS_COARSE_LOCATION`: **YES** *(city-level Weather, AQI, and city tag for Movies; manual city fallback works with permission denied)*
- `BIND_ACCESSIBILITY_SERVICE`: **NO** *(banking & UPI safe)*
- `QUERY_ALL_PACKAGES`: **NO** *(scoped `<queries>` only for Clock alarms, Weather, District `com.application.zomato.district`, BookMyShow `com.bt.bms`, and `https` browser intents)*

---

## 5. Visual Identity & Design Taste Log
- **Theme / World:** *TBD — pick in lock-in step (Editorial Dark / Nothing-style, Dune Edition from `PaceBlock/THEMES.md`, Warm Sand / Midnight, or Material You wallpaper-tinted).*
- **Typography:** Crisp display/editorial font for the clock + clean sans for brief/movies + `tnum` tabular numerals on all metrics.
- **Adaptive Launcher Icon:** Bold silhouette filling the `72dp` mask (`[18..90]` in `108dp` canvas) + Android 13+ `<monochrome>` layer.
- **Notification Small Icon:** Monochrome vector (`ic_stat_wedgeit.xml`).

| Category | Locked & Approved | Explicitly Rejected (Do Not Reintroduce) |
| :--- | :--- | :--- |
| Widget Tech | Native `RemoteViews` + crisp `Canvas`-to-`Bitmap` gauges & moon | Heavy WebView widgets, fake 30/day caps |
| Contrast | High-contrast text readable over varied wallpapers & in Dark mode | Unbacked thin text over transparent clutter |
| Movies | Clean `hi`/`en` list + 1-tap District/BookMyShow launch | Fragile anti-bot showtime scrapers |

---

## 6. Built-In Diagnostics Plan
- **Categories:** `LIFECYCLE`, `PERF`, `CRASH`, `SYSTEM`, `NETWORK`, `WEATHER`, `AQI`, `NEWS`, `MOVIES`, `LOCATION`, `WIDGET`.
- **Tracked metrics & anomalies:** Last refresh duration per source (ms), HTTP status / timeout / ISP-block counts, RSS parse errors, widget bitmap payload size (bytes), location fallback usage, crashes.
- **Export:** 1-tap **Copy JSON**, **Share**, and **Clear** in Diagnostics section.

---

## 7. Verification Criteria
- [ ] Pure-Kotlin unit tests pass (`./gradlew testDebugUnitTest`), covering `MoonPhaseCalculator`, `AqiCalculator`, `RssBriefParser`, `TmdbMovieParser`, `DeepLinkBuilder`, and `DiagnosticsLogicTest`.
- [ ] `@Preview` functions exist for host screens **and** rendered One-Pager preview composables across Light, Dark, Empty/No-Key, Active/Populated, and Offline/Error states.
- [ ] Visual inspection completed (cloud: `android preview render` PNGs + component tree; local: Preview sidecar / emulator `4×6` Home Screen placement).
- [ ] Contrast verified in Light mode, Dark mode, widget surfaces, and notifications.
- [ ] Release APK built with R8 Full Mode (`./gradlew assembleRelease`) — target `< 5 MB`.
- [ ] All widget tap targets verified (Clock → Alarms, Weather, AQI detail, Moon detail, News link, Movies → District / BookMyShow).
