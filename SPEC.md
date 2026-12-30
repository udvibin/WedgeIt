# WedgeIt — Product & Technical Specification

> **Status:** v1.0 (Scope Locked)  
> **Platform:** Android (Native — Kotlin, Jetpack Compose, Material 3, Native `RemoteViews` + `Canvas` Bitmaps + 60fps AVDs)  
> **Distribution:** Personal sideload (`adb install -r` / GitHub Actions APK)  
> **Package ID:** `com.udvibin.wedgeit`  
> **Profile:** Profile A — Lightweight Local App (`DataStore` + `Kotlinx Serialization` + `WorkManager`)

---

## 1. Visual World — *Tidal Wave* Edition

Inspired by Tom Misch & Yussef Dayes — *Tidal Wave* (Jack Brown / Jeff Östberg coastal summer art): warm sandy cream, dusty sunset peach, terracotta, muted gold, coastal turquoise, and deep midnight ocean — shifting organically by local sunrise/sunset times:

| Token | Summer Day | Golden Hour | Midnight Tide |
| :--- | :--- | :--- | :--- |
| Sky / Backdrop Top | `#F7EDE0` (Sandy Cream) | `#F3C6A5` (Dusty Peach) | `#0B1C26` (Deep Ocean) |
| Mid / Horizon | `#F2D8BC` | `#E69973` (Terracotta Mist) | `#132E3B` (Teal Abyss) |
| Surf / Wave Accent | `#2A8C8D` (Coastal Turquoise) | `#D96B48` (Sunset Coral) | `#4CB5B6` (Moonlit Seafoam) |
| Warm Highlight | `#E6B66B` (Muted Gold) | `#F0B96B` | `#E6B66B` |
| Ink Primary | `#162933` | `#23140E` | `#F4EFE6` |
| Ink Secondary | `#4A626D` | `#633C2C` | `#A9BEC6` |

- **Typography:** `Instrument Serif` (Regular/Italic) for display titles, wordmark, and editorial movie names; `Plus Jakarta Sans` variable font with mandatory `tnum` tabular lining numerals for all clocks, temps, AQI metrics, and counters.
- **Anti-Regression Taste Log:**
  - *Approved:* Illustrated *Tidal Wave* coastal silhouettes, smooth subtle AVD waves/weather, crisp film palette strips, single-canvas minimalist host app.
  - *Rejected:* Neon/purple/cyan SaaS gradients, frosted glassmorphism, clunky bottom nav bars, unbacked text over bright waves.

---

## 2. Four Shipped Native Home Screen Widgets

### Widget 1 — **The One-Pager** (`4×5` / `4×6` resizable)
Full-page personal dashboard with living *Tidal Wave* ocean backdrop + 60fps `ProgressBar` AVD coastal surf:
1. **Top-Left — Animated Weather:** Weather AVD (`sun`, `clouds`, `rain`, `night`), current temperature, detected city (`ACCESS_COARSE_LOCATION` or manual fallback), and compact next-3-hours forecast strip. Tap → Weather app (with WedgeIt fallback).
2. **Top-Right — Fancy Clock & Date:** Native `TextClock` in editorial typography + date. Tap → `AlarmClock.ACTION_SHOW_ALARMS`.
3. **Middle Status Strip:**
   - Custom `Canvas`-to-`Bitmap` **AQI arc gauge** (**Indian NAQI / CPCB** default, or **US AQI** toggle) from Open-Meteo Air Quality.
   - 100% offline **Moon Phase Indicator** (`Canvas`-to-`Bitmap` illuminated disc + phase name + illumination %).
   - Quiet **Golden Hour / Sunset** cue + 1-tap `↻` Refresh button.
4. **Circadian Flippable Middle Slot:** Automatically switches default view by time of day (always 1-tap flippable between tabs):
   - **Morning (`6 AM – 12 PM`) → Daily Brief:** Top curated AI/tech & general stories from free Hacker News JSON API + Google News India RSS.
   - **Afternoon (`12 PM – 6 PM`) → Daily & Weekly Tasks:** Checkable tasks directly on Home Screen + `+` instant capture bar (`QuickCaptureActivity`).
   - **Evening (`6 PM – 10 PM`) → Tonight's Window:** Golden Hour / sunset countdown, evening AQI readiness, and top movie/watchlist pick.
   - **Late Night (`10 PM – 6 AM`) → Night Tide:** Tomorrow morning weather & AQI preview, Moon Phase, and next Samsung Clock alarm via `AlarmManager.getNextAlarmClock()`.
5. **Bottom Flippable Movies Card (`In Theatres • Watchlist`):**
   - **In Theatres:** Current **Hindi & English** releases in India (via free optional TMDB key; helpful setup card when key not yet entered), tagged with your detected city. Tap → **District** (`com.application.zomato.district`) or **BookMyShow** (`com.bt.bms`) with browser fallback.
   - **Watchlist:** Public **Letterboxd Watchlist** (`letterboxd.com/<username>/watchlist/` or `watchlist.csv` import) + local `+ Watch` items + `↻` Shuffle.
   - **Crossover Badge:** Any watchlist film currently playing in Indian theatres automatically displays **`★ WATCHLIST · IN THEATRES`**.

### Widget 2 — **Cinema Frame & Film Palette** (`4×2` / `4×3` resizable)
- Displays a **16:9 widescreen film frame** (cached TMDB backdrop for a Letterboxd watchlist film, or stylized atmospheric *Tidal Wave* / *Dune* / *Noir* fallback art before a TMDB key is added).
- Directly underneath: an on-device extracted **5-color film grading swatch strip** (`ColorPaletteExtractor`).
- Editorial title, director, year, runtime + `↻` Shuffle + tap → Letterboxd.

### Widget 3 — **AI & Release Radar — "All Quiet / Big Drop"** (`4×2` resizable, Animated)
- Watches free official Atom/RSS release feeds (Google DeepMind, OpenAI News, Android Developers, Simon Willison, HN AI launches).
- Shows a serene animated *Tidal Wave* ocean horizon reading **`"All quiet"`** when nothing major dropped (or after tapping `"Quiet"`).
- Surfaces only **1–2 major drops** (model releases, launches, major version announcements) with direct tap-to-open links.

### Widget 4 — **2-Second Spark Vault** (`4×2` resizable, Anti-Silo Routing)
- Displays your last 3 floating ideas (with 7-day soft expiry unless pinned so it never becomes a graveyard).
- Three instant 1-tap triggers launching transparent floating `QuickCaptureActivity`:
  - **`+ Task`** → routes directly into **Daily / Weekly Tasks** (shown in *The One-Pager* Afternoon slot).
  - **`+ Watch`** → routes directly into **Movies / Watchlist** (with 1-tap Letterboxd search).
  - **`+ Idea`** → saves to **Spark Vault** (1-tap **Promote to Task**, **Copy Markdown**, **Share**, or **Export `.md`** via SAF).

---

## 3. Host App Shell (Minimal Hub)
Clean editorial wordmark (`WedgeIt` in `Instrument Serif` italic) + 3-pill header switcher (`Widgets` · `Hub` · `Settings`, no bottom nav bar):
- **Widgets:** Live interactive previews of all 4 widgets (with circadian preview pills for *The One-Pager*), **Pin to Home**, and **Refresh All**.
- **Hub:** `Tasks` (Daily/Weekly), `Sparks` (anti-silo Idea Vault + Markdown export), `Brief & Radar`, and `Movies` (In Theatres / Watchlist + CSV import).
- **Settings & Diagnostics:** Live Permission Health panel, GPS/manual city search (Open-Meteo Geocoding), AQI scale, Brief topics & mute keywords, Default ticketing app (District / BookMyShow), Letterboxd username, optional TMDB API key, Theme Mood (`Auto by Sun` / `Summer Day` / `Golden Hour` / `Midnight Tide`), refresh interval, JSON backup/restore, and full local **Diagnostics** (telemetry, fetch latencies, anomaly counts, crash log, **Copy JSON / Share / Clear**).

---

## 4. Permissions Budget (Banking-Safe)
- `INTERNET` & `ACCESS_NETWORK_STATE`: **YES** (Open-Meteo, HN JSON, Google News/AI RSS, Letterboxd, optional TMDB).
- `ACCESS_COARSE_LOCATION`: **YES** (local Weather/AQI/city label; manual city fallback works without it).
- `POST_NOTIFICATIONS`: **Optional** (graceful if denied).
- `VIBRATE`, `RECEIVE_BOOT_COMPLETED`: install-time permissions.
- `BIND_ACCESSIBILITY_SERVICE`: **NO** (banking & UPI safe).
- `QUERY_ALL_PACKAGES`: **NO** (scoped `<queries>` only for Alarms, Weather, District, BookMyShow, `https`).

---

## 5. Verification Criteria
- [ ] Pure-Kotlin JVM unit tests pass (`MoonPhaseCalculator`, `AqiCalculator`, `CircadianEngine`, `RssBriefParser`, `MovieParsers`, `SparkRouter`, `ColorPaletteExtractor`, `DiagnosticsLogic`).
- [ ] Release R8 build succeeds (`assembleRelease`) and stays `< 5 MB`.
- [ ] All screens, live sync feeds, `QuickCaptureActivity` anti-silo routing, Diagnostics, and real Home Screen widget placement visually verified on `Medium_Phone` emulator.
- [ ] Release APK verified crash-free on emulator.
