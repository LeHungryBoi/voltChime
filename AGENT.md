# Agent & Contributor Guidelines

Follow these rules whenever modifying VoltChime.

## 1. Mandatory Documentation Sync (Every Turn / Change)
At the end of **every** turn or change that modifies behavior, structure, UI components, or files, keep these three documentation artifacts accurate and up to date:
1. **`ARCHITECTURE.md`** — High-level, **current-state** description of how the app works (never write a changelog or list past edits). Write clearly for a tech-savvy non-coder.
2. **`INDEX.md`** — Complete index of repository files and their 1-line purpose.
3. **`/docs/`** (`docs/FUNCTIONS.md`, `docs/VOICE_PACK_FORMAT.md`, and any future API docs) — Concise signatures and usage of reusable UI components, screens, ViewModel state/actions, repositories, and services so future UI requests do not require reading every source file.

> Tip: Before making repeated UI adjustments, read `docs/FUNCTIONS.md` and `INDEX.md` first instead of scanning unrelated logic files.

## 2. Strict Modularity & UI / Logic Separation
- Keep **UI** (`ui/screens/`, `ui/components/`, `ui/theme/`) strictly declarative and separate from **logic** (`domain/`, `data/`, `audio/`, `platform/`, `service/`, `viewmodel/`).
- Do **not** perform file I/O, DataStore writes, `MediaPlayer`/`TextToSpeech` calls, or intent launches directly inside Composables; route everything through `VoltChimeViewModel` (and SAF launchers in `MainActivity`).
- Keep source files focused and modular (ideally well under **500 lines**). Split new panels, dialogs, or helpers into their own files rather than growing existing screens.
- Reuse the hardware primitives in `ui/components/TactilePrimitives.kt` (`TactilePanel`, `TactileWell`, `TactileButton`, `TactileSwitch`, `TactileSegmentedControl`, `TactileDivider`, `LedIndicator`, `TactileBadge`).

## 3. Visual & Accessibility Standards
- Preserve the **tactile hardware** aesthetic across both **light** (brushed warm aluminum) and **dark** (anodized graphite) palettes: beveled highlights, crisp borders, recessed wells, drop shadows, and embossed separators. Never drop plain unboxed text onto a flat background.
- Never hardcode hex color literals in Composables; add or reuse tokens in `ui/theme/Color.kt` and `VoltChimeTheme.tactile`.
- Never hardcode user-facing strings in Kotlin; add entries to all three locale files.
- Enforce **≥ 48 × 48 dp** touch targets on every interactive control and provide `contentDescription` on all non-decorative icons/images, plus `Modifier.testTag(...)` on primary actions.
- Respect edge-to-edge system bar insets (`statusBarsPadding()`, `navigationBarsPadding()`).

## 4. Localization Scope (Strictly 3 Languages)
- Support **only**:
  - English (`res/values/strings.xml`)
  - Simplified Chinese (`res/values-zh-rCN/strings.xml`)
  - Traditional Chinese (`res/values-zh-rTW/strings.xml`)
- Do not add other UI locale folders or remove `localeFilters` in `app/build.gradle.kts` / `res/xml/locales_config.xml`. (Spoken TTS remains English & Japanese.)

## 5. Testing & Repository Constraints
- **Do NOT write or run tests** unless the user explicitly overrides this rule.
- Keep `.env.example` listed in `.gitignore`.
- Never delete or modify `signingConfigs` (`release`, `debugConfig`) or `signingConfig` assignments in `app/build.gradle.kts`.
- Never remove `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` from `metadata.json`.
- Keep `namespace = "com.example"` unchanged (only `applicationId` is app-specific) and keep `metadata.json` `name` in sync with `app_name`.
- Keep GitHub Actions automated builds zero-secret (debug-signed, run-number versioned) with build caching enabled and the separate 3-release cleanup workflow intact.
- Maintain Xiaomi / HyperOS compatibility using standard/vendor settings deep-links with safe fallbacks — do not introduce broad storage permissions or restricted permissions.
