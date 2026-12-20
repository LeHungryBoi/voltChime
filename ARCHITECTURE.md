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
- Android exposes no manifest-declared receiver or system wake-up trigger for battery percentage changes: `Intent.ACTION_BATTERY_CHANGED` is a sticky broadcast that the system only delivers to dynamically registered receivers in a live process, and neither `BatteryManager`, `JobScheduler`, nor `WorkManager` has a battery-percentage trigger. Only `ACTION_BATTERY_LOW`, `ACTION_BATTERY_OKAY`, `ACTION_POWER_CONNECTED`, and `ACTION_POWER_DISCONNECTED` can be received by manifest receivers, and none of them fire at arbitrary 10% steps. Because of that, VoltChime runs a tiny, silent **foreground service** (`specialUse` type) whenever the **Passive Battery Monitor** switch is on; its persistent notification is the price Android charges for staying alive, and no permission can replace it.
- The service registers a broadcast listener for `ACTION_BATTERY_CHANGED`; it never polls. While monitoring is enabled, the app also self-heals: opening or resuming the app restarts the service if it is not running, and `BootCompletedReceiver` restarts it after a reboot or app update when **Auto-Start After Reboot** is on (on by default). The header `ACTIVE`/`STANDBY` badge reflects the real service state, and the Monitor tab shows a **Restart Monitor** notice if the service was stopped while monitoring is still enabled.
- Every update is passed through a pure rule (`BatteryTriggerEvaluator.evaluate`) that checks:
  1. A previous percentage was already seen (so turning monitoring on never triggers an immediate announcement).
  2. The level moved in a direction whose toggle is enabled (**Discharging** and **Charging** are both ON by default).
  3. At least one 10% boundary lies between the previous and current level; the boundary closest to the current level is announced, so a jump such as 82% → 78% still announces 80% instead of being missed.
  4. The same boundary was not announced within the last 2 minutes (prevents oscillation spam such as 80% ↔ 79% flicker).
- Automatic alerts are **not** muted in silent/vibrate/Do Not Disturb by default because output uses the media stream, which Android keeps audible in those modes; muting them there is an opt-in toggle in Settings.
- Each announcement holds a short partial wake lock (30 s maximum) until TTS initialization and playback finish, so screen-off alerts are not stalled by CPU sleep, and the service warms up TTS when it starts.

### 2. Audio & Voice Output Pipeline
- A single `AnnouncementCoordinator` handles playback, requests transient audio focus (briefly ducking music rather than stopping it), keeps the CPU awake with a short partial wake lock until playback/TTS completes, and skips **automatic** alerts when the phone is muted/vibrating/in Do Not Disturb only if that opt-in toggle is enabled (OFF by default). Manual previews always play so users can test immediately.
- Three output modes are supported:
  - **Voice Pack (Default)**: Ships with eleven built-in offline packs bundled uncompressed inside `assets/voice_packs/`: **`default_en` (Standard English, default)**, **`default_ja` (標準日本語)**, **`chubby_buddy` (憨憨胖哥)**, **`oby_ja` (OBY (Japanese), cloned OBY voice; no charging variant)**, **`xiaomi_en` (Xiaomi TTS (English), English lines voiced by a Xiaomi phone's built-in TTS, rendered with the debug helper in `tools/voicegen/android_tts_helper/`)**, **`oby_en` (OBY (English), cloned OBY voice rendered with Kyutai Pocket TTS; no charging variant — 100% uses the normal line)** and five Regal Monarch variants — **`regal_monarch_en` (Regal Monarch (Pocket TTS), cloned from the Google AI Studio "The Regal Monarch" sample with Kyutai Pocket TTS)**, **`regal_monarch_mimo_v1_with_at` / `regal_monarch_mimo_v1_without_at` / `regal_monarch_mimo_v2_with_at` / `regal_monarch_mimo_v2_without_at` (Regal Monarch (MiMo V1/V2, with at / no at), rendered in Xiaomi MiMo Studio with style prompt V1 livelier or V2 flatter and two line wordings; 100% uses the normal line; no charging variant for any of the five)**. Built-in packs are read straight from APK assets — no unzip or import step. Users can also import custom `.zip` packs (checking charging-specific variants first when charging). Whenever a pack or clip is missing for a percentage, it automatically falls back to **System TTS**.
  - **System TTS**: Uses Android's built-in Text-to-Speech engine in **English** (spelling out percentage numbers as words, e.g. "eighty", without numerals; "Battery fully charged, one hundred percent." when charging at 100%) or **Japanese** (`バッテリー残量` + kana number + `パーセント`, e.g. `バッテリー残量さんじゅうパーセント`, with no numerals, particles or trailing punctuation), with adjustable speech rate and pitch, plus availability checks when voice data is missing. Exact per-step lines are documented in `docs/VOICE_SCRIPTS.md`.
  - **Audio File**: Plays a single user-picked audio file copied into private app storage, defaulting to a bundled synthesized hardware chime (`chime_default.wav`).

### 3. Local Storage & Safe Voice Pack Imports
- All data stays strictly on-device (no backend server, account, or cloud database).
- **Settings** are stored in Jetpack DataStore Preferences, with the UI language tag mirrored to a tiny preference file so Android 7–12 can apply the chosen language during startup; the effective platform language is reconciled into both on startup and resume.
- **Built-in & imported voice packs**: Built-in packs are read directly from `assets/voice_packs/` (protected from deletion/overwrite) and played zero-copy via `AssetFileDescriptor`. User `.zip` packs are imported via Android's zero-permission file picker (Storage Access Framework), validated inside a temporary staging folder with **Zip Slip path checks**, an audio extension allow-list, and size/file-count caps (50 MB / 120 files), then stored inside the app's private files directory. See `docs/VOICE_PACK_FORMAT.md`.

### 4. Visual System & Adaptive UI
- Styled as **tactile hardware** with both **light brushed warm aluminum** and **dark anodized graphite** palettes, featuring raised beveled panels with top highlights and drop shadows, recessed LCD readouts (sage in light mode, backlit charcoal-sage in dark mode), embossed groove dividers, and animated pressable keycaps.
- Skeuomorphic affordance rules: only genuinely interactive controls get raised keycap/button treatments (shadows, travel, border, ripple). Non-interactive status read-outs are bare LED lamps (bezel ring, shaded glass dome, specular hot spot, bloom when lit) followed by printed text, never bordered button-like capsules. Slide switches are recessed slots whose exposed track turns from dark well color to the active color as the keycap thumb slides, with animated shadow and press dip. Default to following the Android system theme (`System`), with manual `Light` and `Dark` overrides stored in DataStore and matching system bar icon contrast plus day/night startup window backgrounds. Dynamic wallpaper colors remain disabled so the hardware palettes stay consistent. Fonts (**Space Grotesk** and **JetBrains Mono**) are bundled locally.
- Uses a bottom tactile dock on phones and switches to a side navigation rail on wide screens (840 dp+). Every interactive control reserves at least a 48 × 48 dp touch target.
- The launcher icon ("Graphite Spark") is a pure **VectorDrawable adaptive icon**: a radial anodized-graphite field behind a signal-orange bolt paired with cream/taupe chime waves; legacy raster mipmaps are rendered from the same artwork.
- Voice pack cards keep pack selection explicit with a mixing-console-style hardware switch and status LED (`select_pack_<id>`, no hidden card tap target). The compact indicator cluster (language, built-in state, charging-clip availability, and any missing-clip warning) sits on the title row to the left of the LED and switch, instead of a 10-dot coverage strip or count badge. Pack name titles wrap up to two lines so longer names are not truncated on narrow phones; the `v1.1 · Author · Size` meta line sits below the title, and the description fills the bottom row beside a vertical groove separator that keeps the expand/delete icon buttons visually distinct on the right. Charging-direction override clips still fall back to discharge clips/TTS exactly as before.
- The Settings **BUILD & PERMISSIONS** panel includes a **GitHub Repository** row: tapping the label/URL opens the public repository main page in the browser, and the adjacent **Copy Link** keycap copies the same URL (shared constant `GITHUB_REPO_URL`) to the clipboard. The browser intent and clipboard write happen in `VoltChimeViewModel`, which also reports success or failure via snackbar.

### 5. Localization & Xiaomi / HyperOS Support
- The interface strictly supports **English**, **Simplified Chinese (`zh-CN`)**, and **Traditional Chinese (`zh-TW`)**, enforced via `locales_config.xml` and Gradle `localeFilters` (no other language bundles are packaged).
- **Platform locale is the source of truth**: on Android 13+ the app reads its per-app locale from `LocaleManager.applicationLocales` (and when no per-app locale is set, resolves the system's effective resource locale); on Android 7–12 it reads the cached boot locale tag (otherwise the system's effective resource locale). Unsupported system locales resolve to English because no other resource bundles are packaged. On startup and every resume, `VoltChimeViewModel` reconciles the stored DataStore `app_language` and boot cache with this effective platform language without recreating the Activity, so the Settings language selector always matches the language actually rendered. Changing the app's language externally in Android Settings is picked up on return to the app; choosing a language in Settings always applies it through the platform API even if the stored value was already stale-equal (Android 13+ uses `LocaleManager`, Android 7–12 wraps the Activity context from the cached tag and recreates it).
- On genuine Xiaomi, Redmi, and POCO devices running MIUI/HyperOS (identified by brand/manufacturer or MIUI/HyperOS system properties), the app surfaces the Xiaomi setup checklist in Settings and the Monitor banner, with direct shortcuts to Autostart, Battery Saver, Notifications, and System TTS settings (each falling back safely to Android App Info when a vendor screen is unavailable).
- Detection explicitly excludes LineageOS/CyanogenMod traces (Lineage/CM system properties or `Build.FINGERPRINT`/`Build.DISPLAY` containing `lineage`/`cyanogen`), including Xiaomi hardware running LineageOS. Non-Xiaomi devices and LineageOS devices never show the Xiaomi setup panel or Monitor banner.
- The Battery Saver shortcut tries the MIUI/HyperOS power-keeper screens first and then Android's standard battery-optimization exemption dialog (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), so stock Android / Pixel devices can also grant unrestricted background execution in one tap.
- Every time the user returns to the app (`ON_RESUME`), it automatically re-verifies the three settings exposed by public Android APIs (battery optimization via `PowerManager`/`ActivityManager` with zero permissions, notifications + channel importance, and TTS voice availability—rebinding the TTS engine if returning from TTS settings). Because HyperOS does not expose a reliable public API for **Autostart** or **Lock in Recents**, those two steps use persisted manual checkboxes instead of unreliable hidden-API guesses. Once core items are satisfied, the Monitor tab banner hides automatically.

### 6. Automated Builds & Release Retention (GitHub Actions)
- **Build & Release (`build-release.yml`)**: Runs on pushes to `main`/`master` (and manual trigger). Uses Gradle's official setup action and `--build-cache`, sets `versionCode` and `versionName` (`1.0.<run_number>`) from the workflow run number, restores/generates a standard debug keystore (no user-managed signing secrets required), ensures `.env.example` exists when checked out cleanly, assembles the debug APK, and publishes a GitHub Release.
- **Cleanup Old Releases (`cleanup-releases.yml`)**: A separate workflow triggered when the build workflow finishes (and also on manual `release: published` events) that deletes releases and Git tags older than the newest **3**.
