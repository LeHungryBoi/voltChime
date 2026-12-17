# VoltChime Architecture

VoltChime is a local-only Android utility that passively listens for battery percentage changes and plays a spoken or audio announcement whenever the charge hits a full 10% step (90%, 80%, …, 10%, and 100%).

## High-Level Layers

The codebase strictly separates **what the user sees** (UI) from **how the app thinks and talks to Android** (state, rules, audio, storage, and background service).

```text
┌────────────────────────────────────────────────────────────────┐
│  UI Layer (Jetpack Compose)                                    │
│  MonitorScreen · VoicesScreen · SettingsScreen · Dialogs       │
│  Built exclusively from reusable TactilePrimitives & Theme     │
└──────────────────────────────┬─────────────────────────────────┘
                               │ reads UiState / calls actions
                               ▼
┌────────────────────────────────────────────────────────────────┐
│  ViewModel Layer (VoltChimeViewModel)                          │
│  Holds live UI state, runs user actions, emits one-shot events │
└───────┬──────────────────────┬───────────────────────┬─────────┘
        │                      │                       │
        ▼                      ▼                       ▼
┌───────────────┐   ┌────────────────────┐   ┌───────────────────┐
│  Domain Layer │   │    Data Layer      │   │ Service & Audio   │
│  Pure rules   │   │  • Settings        │   │ • Monitor Service │
│  & live bus   │   │    (DataStore)     │   │ • Boot Receiver   │
│  (no Android) │   │  • Custom Audio    │   │ • Audio/TTS       │
│               │   │  • Voice Packs     │   │   Coordinator     │
│               │   │    (ZIP importer)  │   │ • Xiaomi Helper   │
│               │   │                    │   │ • Locale Control  │
└───────────────┘   └────────────────────┘   └───────────────────┘
```

## How Each Subsystem Works

### 1. Passive Battery Monitoring (No Polling)
- Android never delivers `ACTION_BATTERY_CHANGED` broadcasts to inactive apps. Instead, VoltChime starts a tiny, silent **foreground service** (`specialUse` type) only when the user turns the **Passive Battery Monitor** switch on.
- The service registers a broadcast listener for `ACTION_BATTERY_CHANGED`. It does **not** wake up on a timer or poll the battery.
- Every update is passed through a pure rule (`BatteryTriggerEvaluator`) that checks:
  1. A previous percentage was already seen (so turning monitoring on never triggers an immediate announcement).
  2. The new level differs from the previous level, is a multiple of 10, and wasn't already announced.
  3. The direction matches an enabled toggle (**Discharging** is ON by default; **Charging** is OFF by default).
- An optional boot receiver restarts the service after a reboot or app update when both **Passive Battery Monitor** and **Auto-Start After Reboot** are enabled.

### 2. Audio & Voice Output Pipeline
- A single `AnnouncementCoordinator` handles playback, requests transient audio focus (briefly ducking music rather than stopping it), and skips **automatic** alerts when the phone is muted/vibrating/in Do Not Disturb (if that toggle is enabled). Manual previews always play so users can test immediately.
- Three output modes are supported:
  - **System TTS (Default)**: Uses Android's built-in Text-to-Speech engine in **English** (spelling out percentage numbers as words, e.g. "eighty", without numerals) or **Japanese**, with adjustable speech rate and pitch, plus availability checks when voice data is missing.
  - **Audio File**: Plays a single user-picked audio file copied into private app storage, defaulting to a bundled synthesized hardware chime (`chime_default.wav`).
  - **Voice Pack**: Plays the matching clip from the active imported `.zip` pack (checking charging-specific variants first when charging). Whenever a pack or clip is missing for a percentage, it automatically falls back to **System TTS**.

### 3. Local Storage & Safe Voice Pack Imports
- All data stays strictly on-device (no backend server, account, or cloud database).
- **Settings** are stored in Jetpack DataStore Preferences, with the UI language tag mirrored to a tiny preference file so Android 7–12 can apply the chosen language during startup.
- **Voice packs** are imported via Android's zero-permission file picker (Storage Access Framework), validated inside a temporary staging folder with **Zip Slip path checks**, an audio extension allow-list, and size/file-count caps (50 MB / 120 files), then stored inside the app's private files directory. See `docs/VOICE_PACK_FORMAT.md`.

### 4. Visual System & Adaptive UI
- Styled as **tactile hardware** with both **light brushed warm aluminum** and **dark anodized graphite** palettes, featuring raised beveled panels with top highlights and drop shadows, recessed LCD readouts (sage in light mode, backlit charcoal-sage in dark mode), embossed groove dividers, animated pressable keycaps, and self-lit LED status pips.
- Defaults to following the Android system theme (`System`), with manual `Light` and `Dark` overrides stored in DataStore and matching system bar icon contrast plus day/night startup window backgrounds. Dynamic wallpaper colors remain disabled so the hardware palettes stay consistent. Fonts (**Space Grotesk** and **JetBrains Mono**) are bundled locally.
- Uses a bottom tactile dock on phones and switches to a side navigation rail on wide screens (840 dp+). Every interactive control reserves at least a 48 × 48 dp touch target.

### 5. Localization & Xiaomi / HyperOS Support
- The interface strictly supports **English**, **Simplified Chinese (`zh-CN`)**, and **Traditional Chinese (`zh-TW`)**, enforced via `locales_config.xml` and Gradle `localeFilters` (no other language bundles are packaged).
- On Xiaomi, Redmi, and POCO devices (MIUI / HyperOS), the app surfaces a guided 5-step checklist with direct shortcuts to Autostart, Battery Saver, Notifications, and System TTS settings (each falling back safely to Android App Info when a vendor screen is unavailable).
- Every time the user returns to the app (`ON_RESUME`), it automatically re-verifies the three settings exposed by public Android APIs (battery optimization via `PowerManager`/`ActivityManager` with zero permissions, notifications + channel importance, and TTS voice availability—rebinding the TTS engine if returning from TTS settings). Because HyperOS does not expose a reliable public API for **Autostart** or **Lock in Recents**, those two steps use persisted manual checkboxes instead of unreliable hidden-API guesses. Once core items are satisfied, the Monitor tab banner hides automatically.

### 6. Automated Builds & Release Retention (GitHub Actions)
- **Build & Release (`build-release.yml`)**: Runs on pushes to `main`/`master` (and manual trigger). Uses Gradle's official setup action and `--build-cache`, sets `versionCode` and `versionName` (`1.0.<run_number>`) from the workflow run number, restores/generates a standard debug keystore (no user-managed signing secrets required), ensures `.env.example` exists when checked out cleanly, assembles the debug APK, and publishes a GitHub Release.
- **Cleanup Old Releases (`cleanup-releases.yml`)**: A separate workflow triggered when the build workflow finishes (and also on manual `release: published` events) that deletes releases and Git tags older than the newest **3**.
