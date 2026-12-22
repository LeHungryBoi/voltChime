# Project File Index

Quick lookup for every authored file in the VoltChime repository. Keep this updated whenever files are added, renamed, or removed (see `AGENT.md`).

## Root & Configuration
- `README.md` — Project overview, documentation links (including `tools/voicegen/README.md`), built-in voice pack table, TTS tools used (with repo-local model-cache/setup note; MiMo Studio MiMo-V2.5-TTS, Irodori-TTS v5 shallow submodule, Kyutai Pocket TTS shallow submodule, Qwen3-TTS, external WavLM speaker-similarity evaluation), and interesting GitHub alternatives (Xiaomi OmniVoice, Voice Studio front ends).
- `AGENT.md` — Repository rules for modularity, UI/logic separation, docs maintenance, and constraints.
- `ARCHITECTURE.md` — Current-state, high-level system architecture and design overview.
- `INDEX.md` — This file index.
- `metadata.json` — AI Studio platform identity (`name`, `description`, preserved `majorCapabilities`).
- `settings.gradle.kts` — Gradle project name (`VoltChime`) and repository configuration.
- `build.gradle.kts` — Root Gradle plugin declarations.
- `gradle.properties` — JVM memory, parallel builds, Gradle caching, configuration cache, and VFS watching.
- `gradle/libs.versions.toml` — Central dependency version catalog.
- `.gitignore` — Excludes build caches, `.env`, `.env.example`, and `debug.keystore`.
- `app/build.gradle.kts` — Android module config (`applicationId`, run-number versioning, trilingual `localeFilters`, uncompressed audio assets, DataStore enabled, unused deps commented out, preserved signing configs).

## GitHub Actions (CI/CD)
- `.github/workflows/build-release.yml` — Builds cached, debug-signed APK numbered `1.0.<run_number>` and publishes a GitHub Release on push to `main`/`master`.
- `.github/workflows/cleanup-releases.yml` — Separate workflow deleting releases and tags older than the newest 3 (triggered by `workflow_run`, `release: published`, and manual dispatch).

## Documentation (`/docs/`)
- `docs/FUNCTIONS.md` — Concise catalog of UI components, screens, ViewModel state/actions, repositories, services, and helpers for fast edits without re-reading source files.
- `docs/VOICE_PACK_FORMAT.md` — Creator specification for `.zip` voice packs (`manifest.json`, filenames, charging variants, multi-take packs with `type: "multi_take"` + `takes[]`, limits, and TTS fallback).
- `docs/VOICE_SCRIPTS.md` — Exact English and Japanese spoken lines for every 10% step (System TTS phrasing reference) plus the OBY (Japanese) and MouthBreather (English) voice source notes.
- `docs/VOICE_PROMPTS.md` — Exact voice descriptions, MiMo Studio Chinese/English style instructions, and Qwen3-TTS VoiceDesign instructions used for the "Chuck" voice experiments (not bundled), the Regal Monarch Google AI Studio source notes, MiMo Studio style prompts V1 = Lively / V2 = Flat and both English line wordings (with/without "at"; shortened to `at X%` / `X%` in app names), plus the OBY Cross Synthesis Pocket TTS prompt-source experiment (v7 concat baseline vs raw/raw_clean/raw_x3 raw-sample prompts — v7 concat won, raw variants not bundled).

## Voice Pack Tooling (`/tools/`) & Working Assets
- `tools/voicegen/chuck_voicegen_colab.ipynb` — Google Colab notebook (Qwen3-TTS VoiceDesign → VoiceClone on a free T4) that renders `chuck_en` / `chuck_ja` character voice pack zips (not currently bundled).
- `tools/voicegen/README.md` — Voice-generation/evaluation tooling docs: fresh-clone setup for the shallow tools (submodule init, wrapper bootstrap, pinned 64-bit Python, ffmpeg/ffprobe prerequisite, HF token for the gated Pocket TTS repos, repo-local model cache), optional shallow Irodori-TTS and Pocket TTS submodules (pinned `883a3ae` / `796abfa`, `shallow = true`, `--depth 1`), model cache layout/sizes, the self-selected external `microsoft/wavlm-base-plus-sv` speaker-similarity scorer (provenance, usage, caveats), and the `android_tts_helper` phone-TTS export workflow.
- `tools/voicegen/android_tts_helper/` — Debug-only minimal Android app (1 Activity, Java, no AndroidX) that calls the phone's default `TextToSpeech.synthesizeToFile` to render the 12 English battery lines (`0`–`100` + `100_charging`) to WAVs for `adb pull`; produced the bundled `xiaomi_en` pack. Contains `settings.gradle.kts`, `build.gradle.kts` (AGP 9.1.1, local debug keystore at repo root), `src/main/AndroidManifest.xml`, `src/main/java/gay/fatty/ttshelper/MainActivity.java`, and `.gitignore`.
- `tools/Irodori-TTS/` — Git submodule pinning `Aratako/Irodori-TTS` v5 at `883a3ae` (Japanese voice-cloning TTS; optional **shallow** tooling — `shallow = true` in `.gitmodules`, plain clones leave it empty; fetch with `git submodule update --init --depth 1 tools/Irodori-TTS`); local CPU env, managed Python, uv/temp caches and all model weights (~10 GB HF cache) live inside its `.venv/` (git-ignored by the submodule) and untracked local-only `.local/`.
- `tools/pocket-tts/` — Git submodule pinning `kyutai-labs/pocket-tts` at `796abfa` (CPU voice-cloning TTS for English; optional **shallow** tooling — `shallow = true` in `.gitmodules`, fetch with `git submodule update --init --depth 1 tools/pocket-tts`); local CPU env, managed Python, uv/temp caches and HF model weights live inside its `.venv/` (git-ignored by the submodule) and untracked local-only `.local/`.
- `tools/voicegen/pocket.ps1` — Wrapper that runs Pocket TTS with local env vars (proxy `127.0.0.1:2080`, Xet off, `.local` env + `.local/hf` model cache, HF token read from local token file at runtime), pins 64-bit CPython 3.10 under `.local/python`, and bootstraps uv/venv if missing.
- `tools/voicegen/irodori.ps1` — Wrapper that runs Irodori-TTS with local env vars (proxy `127.0.0.1:2080`, Xet off, `.local` env + `.local/hf` model cache, HF token read from local token file at runtime), pins 64-bit CPython 3.12 under `.local/python`, and bootstraps uv/venv if missing.
- `tools/voicegen/speaker_score.py` — Optional WavLM speaker-similarity scorer (`microsoft/wavlm-base-plus-sv`, external model from Hugging Face, not part of Irodori-TTS) that embeds clips into 512-d x-vectors and computes cosine vs the clean OBY Japanese reference (`oby_ref_clean.wav`, watermark-free; skips `_` scratch folders); weights cached under `.local/hf` (~386 MB).
- `tools/voicegen/irodori_generate_ja.py` — Script that clones the clean OBY Japanese voice trim `声音样本_oby_口胡日本bo_clean.wav` (`--ref ja|ja_x3|clean|segs`, tags/style captions, seeds, RF/MF; rebuilds clean refs every run and aborts unless 2 speech segments) to render `voice-material/OBY voice/Japanese line/<variant>/ja_<level>.mp3` + `variant.json`.
- `tools/voicegen/generate_oby_ja.ps1` — Manual entry point forwarding args to `irodori_generate_ja.py` (all levels by default).
- `tools/voicegen/pocket_generate_en.py` — Script that clones an English voice sample (default: MouthBreather English sample; `--ref-file`, `--ref-name`, `--ref-seconds`, `--ref-source`, `--out-root`, `--prefix` for other voices) with Pocket TTS to render `<out-root>/<variant>/en_<level>.mp3` (0%–100%, uniform lines, no charging variant) + `variant.json`.
- `tools/voicegen/generate_mouthbreather_en.ps1` — Manual entry point forwarding args to `pocket_generate_en.py` for the MouthBreather English sample (all levels 0–100 by default).
- `tools/voicegen/generate_oby_kouhu_en.ps1` — Manual entry point that concatenates six clean OBY v7 Japanese clips (`ja_0/20/40/60/80/100.mp3`, 16.44 s, `--ref-seconds 17`) as the voice prompt and renders the Cross Synthesis English version of the OBY voice with `pocket_generate_en.py` into `voice-material/OBY voice/English line/kouhu_pocket_v1/` (all levels 0–100 by default).
- `tools/voicegen/generate_regal_monarch_en.ps1` — Manual entry point forwarding args to `pocket_generate_en.py` for `voice-material/Regal Monarch voice/voice samples/the-regal-monarch_original_voiceSample.m4a`, writing `voice-material/Regal Monarch voice/English line/<variant>/en_<level>.mp3` (all levels 0–100 by default).
- `tools/voicegen/split_mimo_regal_monarch.py` — Splits the four raw Xiaomi MiMo Studio Regal Monarch renders in `voice-material/Regal Monarch voice/English line/_renders/` into 11 clips each (`mimo_v1_with_at`, `mimo_v1_without_at`, `mimo_v2_with_at`, `mimo_v2_without_at`: `en_0.mp3`–`en_100.mp3` + `variant.json`), trimming the spoken "Content generated by AI" watermark and applying two-pass loudnorm → 24 kHz mono 128 kbps MP3.
- `tools/voicegen/package_voice_pack.py` — Optional builder of a custom importable `.zip` voice pack (`manifest.json` + `0–100.mp3` for the levels present) from a variant folder; OBY itself is bundled as a built-in asset, not a zip.
- `voice-material/OBY voice/` — Work-in-progress Japanese OBY voice pack assets (hand-curated AI-generated lines; partial, more to do) with `README.md`, `voice samples/` (raw `声音样本_oby_口胡日本bo.mp3` kept for provenance — carries a 1.70 s Chinese "此内容由 AI 生成" watermark; clean clone source `声音样本_oby_口胡日本bo_clean.wav` 0–6.30 s + transcript notes), `Japanese line/` (eight 11-clip Irodori-TTS variants + `_auditions/` + `Japanese line/README.md`, all regenerated 2026-12-21 from the clean reference; bundled together as takes `v1`–`v4`, `v6`–`v9` in `oby_ja_takes`; old pre-clean contaminated renders of those takes preserved as `toby_ja_takes` ("Toby"); top clean WavLM score `v3_refx3_plain_rf40` take `v3`, best styled/pitch balance `v8_clean_style3_s777` take `v8`, closest pitch `v7_seg_style3_s12345` take `v7`; old English-ref `v5` removed), and `English line/kouhu_pocket_v1/` (Cross Synthesis Pocket TTS clone of the clean v7 Japanese clips from a 16.44 s prompt into English lines, bundled as `oby_kouhu_en`; its old pre-clean contaminated renders are preserved separately as `toby_kouhu_en`, "Toby (English · Cross Synthesis)"). `README.md` also records the clean Cross Synthesis prompt experiment (clean raw / raw_clean / raw_x3 vs v7 concat; v7 concat remains adopted, raw family 0.87–0.91 similarity, experimental only).
- `voice-material/MouthBreather/` — English MouthBreather voice pack assets (separate identity from OBY) with `README.md`, `voice samples/` (`声音样本_mouthbreather_美式猥琐_好恶心lol.mp3`), and `English line/` (Pocket TTS cloned variant `pocket_v1` bundled as built-in pack `mouthbreather_en`, plus older auditions).
- `voice-material/Regal Monarch voice/` — Regal Monarch voice pack assets: `README.md` (Google AI Studio `gemini-3.8-flash-tts` "The Regal Monarch" source, description, character notes, free-trial page URLs, MiMo Studio style prompts V1 = Lively / V2 = Flat, both line wordings, raw-render table, splitting/regeneration steps), `voice samples/` (`the-regal-monarch_original_voiceSample.m4a` + `the-regal-monarch_xiaomi_transcoded_sample.mp3`), `English line/pocket_v1/` (Pocket TTS clone, bundled as `regal_monarch_en`), `English line/mimo_v1_with_at/`, `mimo_v1_without_at/`, `mimo_v2_with_at/`, `mimo_v2_without_at/` (MiMo Studio renders, each `en_0.mp3`–`en_100.mp3` + `variant.json`, bundled as takes `v1_at`, `v1_no_at`, `v2_at`, `v2_no_at` in the multi-take pack `regal_monarch_en_takes`), and `English line/_renders/` (raw MiMo downloads with the spoken AI watermark).

## Android Entry & Dependency Container
- `app/src/main/AndroidManifest.xml` — Permissions (`FOREGROUND_SERVICE*`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), TTS/Xiaomi `<queries>`, `localeConfig`, `VoltChimeApp`, `MainActivity`, `BatteryMonitorService` (`specialUse`), `VoltChimeTileService` (Quick Settings tile, paused toggle), and `BootCompletedReceiver`.
- `app/src/main/java/com/example/VoltChimeApp.kt` — `Application` subclass initializing `AppContainer`, notification channel, and initial battery snapshot.
- `app/src/main/java/com/example/AppContainer.kt` — Manual singleton container for repositories, state bus, and `AnnouncementCoordinator`.
- `app/src/main/java/com/example/MainActivity.kt` — Single-activity entry point handling edge-to-edge bars, locale wrapping, SAF file/ZIP pickers, notification permission launcher, and `ON_RESUME` status refresh.

## Domain Layer (Pure Kotlin Logic)
- `app/src/main/java/com/example/domain/Models.kt` — Core enums, data classes (including `VoicePack.isBuiltIn`, `VoicePackTake(id, label, sub)`/`VoicePackTakeClip` multi-take fields, `ActiveVoicePlayback`, `AppSettings.disabledVoiceTakes`, and `DEFAULT_BUILTIN_PACK_ID`), and `Int.toEnglishWords()` helper.
- `app/src/main/java/com/example/domain/BatteryTriggerEvaluator.kt` — Pure 10% boundary-crossing trigger rule (`evaluate` → `TriggerDecision`) with 2-minute same-step cooldown, percentage normalization, and nearest preview step helper.
- `app/src/main/java/com/example/domain/BatteryStateBus.kt` — In-memory `StateFlow` bus sharing live battery status and the capped recent-activity log between service and UI.

## Data Layer (Local Storage)
- `app/src/main/java/com/example/data/SettingsRepository.kt` — Jetpack DataStore Preferences wrapper for `AppSettings` (including the `paused` flag, `VOICE_PACK` + `default_en`, and per-pack per-level disabled take tokens under `disabled_takes_<packId>`) plus lightweight locale-tag and Quick Settings tile pause caches for API 24–32/instant tile reads.
- `app/src/main/java/com/example/data/CustomAudioStore.kt` — Copies and resets the user's single default audio file in private storage.
- `app/src/main/java/com/example/data/VoicePackRepository.kt` — Loads bundled read-only built-in packs from `assets/voice_packs/` (11 packs: OBY Japanese, Toby Japanese and Regal Monarch MiMo are multi-take), parses regular and multi-take (`type: "multi_take"`, `takes[{id,label,sub,dir}]`) manifests for built-in assets and imported ZIPs, safely imports `.zip` voice packs (Zip Slip protection, 50 MB / 400-entry caps, extension allow-list), protects built-in IDs from overwrite/deletion, and exports starter templates.

## Audio & Platform Helpers
- `app/src/main/java/com/example/audio/AnnouncementCoordinator.kt` — Orchestrates System TTS (EN/JA), `MediaPlayer` file and `asset://` clips (with cache fallback), bundled chime, transient audio ducking, short playback wake lock, opt-in Silent/DND gating, and automatic TTS fallback.
- `app/src/main/java/com/example/platform/BatteryReader.kt` — Reads and parses Android's sticky `ACTION_BATTERY_CHANGED` intent.
- `app/src/main/java/com/example/platform/LocaleController.kt` — Applies per-app locale (`en`, `zh-CN`, `zh-TW`) via `LocaleManager` (API 33+) or `ConfigurationContext` wrapping (API 24–32).
- `app/src/main/java/com/example/platform/XiaomiCompatHelper.kt` — Detects Xiaomi/Redmi/POCO devices via brand/manufacturer and MIUI/HyperOS properties while excluding LineageOS/CyanogenMod, checks public Android battery-optimization and notification-channel status, and opens MIUI/HyperOS or standard Android battery-exemption/settings screens with safe fallbacks.

## Background Services
- `app/src/main/java/com/example/service/BatteryMonitorService.kt` — `START_STICKY` foreground service (`specialUse`) listening passively to `ACTION_BATTERY_CHANGED` with a silent persistent status notification and Stop action.
- `app/src/main/java/com/example/service/BootCompletedReceiver.kt` — Resumes `BatteryMonitorService` after reboot or update when both monitoring and auto-start are enabled.
- `app/src/main/java/com/example/service/VoltChimeTileService.kt` — Quick Settings tile (`QS_TILE`, active = paused) that toggles the persisted `paused` flag through a synchronous cache mirror and renders the paused/active subtitle and icon.

## ViewModel Layer
- `app/src/main/java/com/example/viewmodel/VoltChimeViewModel.kt` — Exposes `VoltChimeUiState` (`StateFlow`, including live voice playback and per-pack solo/last-played take state) and `VoltChimeUiEvent` (`SharedFlow`), executes all user actions, and restarts the monitor service on app launch/resume if monitoring is still enabled but the service died.

## UI Layer (Jetpack Compose)
- `app/src/main/java/com/example/ui/VoltChimeRoot.kt` — Adaptive shell (`TactileBottomDock` vs `TactileNavRail`), `BackHandler`, tab cross-fade, tactile snackbar, and modal dialogs.
- `app/src/main/java/com/example/ui/theme/Color.kt` — Light brushed-aluminum and dark anodized-graphite tactile hardware color palettes (`LightTactileColors`, `DarkTactileColors`, `TactileColors`).
- `app/src/main/java/com/example/ui/theme/Type.kt` — Bundled `Space Grotesk` and `JetBrains Mono` typography styles with tabular numerals.
- `app/src/main/java/com/example/ui/theme/Theme.kt` — `VoltChimeTheme(darkTheme)`, `LocalTactileColors`, Material 3 light/dark color schemes, and hardware shapes.
- `app/src/main/java/com/example/ui/components/TactilePrimitives.kt` — Reusable 3D hardware widgets (`TactileChassisBackground`, `TactilePanel`, `TactileWell`, `TactileDivider`, `TactileSectionHeader`, `LedIndicator`, `TactileBadge`, `TactileButton`, `TactileSwitch`, `TactileCheckbox`, `TactileSegmentedControl`, `TactileSettingRow`, `TactileFormatters`).
- `app/src/main/java/com/example/ui/components/MultiTakeUi.kt` — Multi-take UI helpers: `MultiTakeBar` (numbered solo-filter take bar + current-take readout + whole-take `TakeRockerSwitch`), `TakeIndicatorDots` (per-step take LED dots with off/solo/muted/playing states), `TakeBricks` (5 small color bricks), and `takeColorAt(index)` palette helper.
- `app/src/main/java/com/example/ui/components/TactileNavigation.kt` — `TactileHeaderBar`, `TactileBottomDock`, and `TactileNavRail`.
- `app/src/main/java/com/example/ui/components/XiaomiSetupPanel.kt` — 5-step Xiaomi/HyperOS checklist panel with live auto-verified status badges, 5-LED summary well, and manual checkboxes for Autostart and Recents lock (rendered only on detected Xiaomi/HyperOS devices).
- `app/src/main/java/com/example/ui/screens/MonitorScreen.kt` — Home tab: LCD battery readout, 10-step tappable gauge, master/direction switches, quick test, Xiaomi banner (Xiaomi/HyperOS only), and recent activity log.
- `app/src/main/java/com/example/ui/screens/VoicesScreen.kt` — Voices tab: mode switcher, System TTS panel, default audio file panel, and voice pack list; delegates each pack card to `VoicePackCard`.
- `app/src/main/java/com/example/ui/screens/VoicePackCard.kt` — `VoicePackCard`: hardware switch/LED selection, indicator cluster (language, built-in, `N TAKES`, charging, missing warning), 2-line title, meta line, description row with vertical separator before expand/delete, expandable 2×5 step-preview grid, multi-take take bar with whole-take rocker / per-level indicator dots, and the `Edit Takes` button.
- `app/src/main/java/com/example/ui/screens/TakeEditorDialog.kt` — `VoicePackTakeEditorDialog`: tall modal multi-take editor — left 10%–100% level-index column with isolated scroll sync and jump/pulse highlight, scrolling 3-column take-tile grid per level with alternating theme-token backgrounds (`01`–`99` per-level toggle keycaps, play/pause latch keycaps, labels/`sub` captions, color bricks), header badge and close button.
- `app/src/main/java/com/example/ui/screens/VoicePackDialogs.kt` — `VoicePackFormatGuideDialog` (with template export and a multi-take example) and `DeleteVoicePackDialog`.
- `app/src/main/java/com/example/ui/screens/SettingsScreen.kt` — Settings tab: trilingual language switcher, audio/boot toggles, Xiaomi/HyperOS checklist, and build/permission info.

## Resources & Bundled Assets
- `app/src/main/res/values/strings.xml` — English UI strings (default).
- `app/src/main/res/values-zh-rCN/strings.xml` — Simplified Chinese UI strings.
- `app/src/main/res/values-zh-rTW/strings.xml` — Traditional Chinese UI strings.
- `app/src/main/res/values/themes.xml` — Light window theme with `#E6E3DC` startup background.
- `app/src/main/res/values-night/themes.xml` — Dark window theme with `#1B1B19` startup background.
- `app/src/main/res/xml/locales_config.xml` — Per-app locale manifest (`en`, `zh-CN`, `zh-TW`).
- `app/src/main/res/font/space_grotesk.ttf` & `jetbrains_mono.ttf` — Locally bundled fonts.
- `app/src/main/res/raw/chime_default.wav` — Bundled dual-tone hardware chime for Audio File mode.
- `app/src/main/assets/voice_packs/default_en/` — Built-in offline Standard English voice pack matching default TTS phrasing (`manifest.json`, `0.mp3`–`100.mp3`, `charging/100.mp3`).
- `app/src/main/assets/voice_packs/default_ja/` — Built-in offline Standard Japanese voice pack matching default TTS phrasing (`manifest.json`, `0.mp3`–`100.mp3`, `charging/100.mp3`).
- `app/src/main/assets/voice_packs/chubby_buddy/` — Built-in offline Simplified Chinese voice pack (`manifest.json`, `0.mp3`–`100.mp3`, and `charging/20,50,80,100.mp3`).
- `app/src/main/assets/voice_packs/oby_ja_takes/` — Built-in multi-take OBY Japanese pack (`manifest.json` with `"type": "multi_take"` and `takes` `v1`–`v4`, `v6`–`v9` with labels/`sub` captions; `takes/<id>/0.mp3`–`100.mp3` copied from the eight clean Irodori-TTS OBY Japanese variants; no `charging/` folders; ~4.2 MB).
- `app/src/main/assets/voice_packs/toby_ja_takes/` — Built-in multi-take "Toby (Japanese · Multi-Take)" pack: the original pre-clean OBY takes (same eight take ids, 88 clips from commit `714db84`, cloned from the raw OBY reference that included the trailing AI-watermark voice), kept separately; no `charging/` folders; ~4.1 MB.
- `app/src/main/assets/voice_packs/mouthbreather_en/` — Built-in offline MouthBreather English voice pack cloned with Pocket TTS (`manifest.json`, `0.mp3`–`100.mp3`; no `charging/` folder — 100% is a normal clip).
- `app/src/main/assets/voice_packs/oby_kouhu_en/` — Built-in offline "OBY (English · Cross Synthesis)" voice pack, the OBY Japanese v7 voice synthesized into English lines with Pocket TTS Cross Synthesis (`manifest.json`, `0.mp3`–`100.mp3`; no `charging/` folder — 100% is a normal clip).
- `app/src/main/assets/voice_packs/toby_kouhu_en/` — Built-in offline "Toby (English · Cross Synthesis)" pack: the original pre-clean Cross Synthesis English renders (11 clips from commit `714db84`, cloned from the watermark-contaminated v7 source; `manifest.json`, `0.mp3`–`100.mp3`; no `charging/` folder).
- `app/src/main/assets/voice_packs/regal_monarch_en/` — Built-in offline Regal Monarch voice pack "Regal Monarch (Pocket TTS)" cloned with Kyutai Pocket TTS (`manifest.json`, `0.mp3`–`100.mp3`; no `charging/` folder — 100% is a normal clip).
- `app/src/main/assets/voice_packs/regal_monarch_en_takes/` — Built-in multi-take "Regal Monarch (English · Multi-Take)" pack (`manifest.json` with `"type": "multi_take"` and takes `v1_at`, `v1_no_at`, `v2_at`, `v2_no_at` covering Lively V1 / Flat V2 × "Battery at X%" / "Battery X%"; `takes/<id>/0.mp3`–`100.mp3`; no `charging/` folders; 1.73 MB).
- `app/src/main/assets/voice_packs/xiaomi_en/` — Built-in offline English voice pack `Xiaomi TTS (English)` voiced by a Xiaomi phone's built-in TTS engine (`manifest.json`, `0.mp3`–`100.mp3`, `charging/100.mp3`).
- `app/src/main/res/drawable/ic_launcher_foreground.xml` & `ic_launcher_background.xml` — Pure VectorDrawable adaptive icon layers ("Graphite Spark"): radial anodized-graphite background and a signal-orange bolt with cream/taupe chime waves foreground.
- `app/src/main/res/drawable/img_brushed_chassis_*.jpg` — Subtle brushed aluminum background texture.
- `app/src/main/res/drawable/ic_stat_voltchime.xml` — Monochrome notification status bar icon.
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml` & `mipmap-*/ic_launcher*.png` — Adaptive and legacy raster launcher icons across all densities.
