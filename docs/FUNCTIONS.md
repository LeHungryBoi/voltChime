# Functions & Components Reference

Quick-reference guide to VoltChime's reusable UI kit, screens, ViewModel state/actions, and core services. Consult this first before opening Kotlin files for routine UI changes.

> **Backend APIs**: VoltChime is strictly offline/local-only and exposes no remote backend APIs.

---

## 1. Reusable Tactile UI Primitives (`ui/components/TactilePrimitives.kt`)

All colors come from `VoltChimeTheme.tactile` (`ui/theme/Theme.kt` & `Color.kt`, supporting both `LightTactileColors` and `DarkTactileColors` via `VoltChimeTheme(darkTheme)`). Never pass hardcoded hex colors.

| Composable / Helper | Purpose | Key Parameters |
|---|---|---|
| `TactileChassisBackground` | Full-bleed brushed warm-aluminum backdrop gradient + grain overlay. | `modifier`, `content` |
| `TactilePanel` | Raised 3D beveled card with drop shadow, bottom lip, top specular highlight, and crisp border. | `cornerRadius` (`14.dp`), `contentPadding` (`16.dp`), `containerTop`, `containerBottom`, `borderColor`, `lipHeight` (`3.dp`), `content` |
| `TactileWell` | Recessed inset box with top/left inner shadow and bottom catch-light. | `cornerRadius` (`10.dp`), `isLcd` (`false` — sage LCD glass), `softFill` (`false`), `contentPadding` (`12.dp`), `content` |
| `TactileDivider` | 2 dp embossed groove separator (dark line over bright highlight). | `modifier` |
| `TactileSectionHeader` | Uppercase mono section label with engraved dot or LED pip and optional trailing slot. | `title`, `ledColor`, `trailing` |
| `LedIndicator` | Non-interactive through-hole LED lamp: bezel ring, shaded glass dome, specular hot spot, radial bloom when lit. | `color`, `glowColor`, `size` (`9.dp`) |
| `TactileBadge` | Non-interactive status read-out: LED lamp + printed label; becomes a bordered chip only when `backgroundColor` or `borderColor` is explicitly passed. | `text`, `ledColor`, `backgroundColor`, `borderColor`, `textColor` |
| `TactileButton` | Pressable 3D keycap with spring press travel, ripple, and ≥48 dp height. | `text`, `onClick`, `variant` (`PRIMARY`, `SECONDARY`, `DANGER`), `leadingIcon`, `enabled`, `compact` |
| `TactileSwitch` | Physical sliding rocker in a recessed slot (>48 dp touch target): track lights up in active color when ON, keycap thumb with animated shadow, press dip, knurl grooves, and glowing LED lens. | `checked`, `onCheckedChange`, `enabled`, `activeLedColor` |
| `TactileCheckbox` | 3D square checkbox for manual checklist steps (≥48 dp touch target). | `checked`, `onCheckedChange`, `contentDescription`, `modifier` |
| `TactileSegmentedControl<T>` | Recessed track with raised beveled keycap on the active choice. | `options: List<Pair<T, String>>`, `selected`, `onSelect` |
| `TactileSettingRow` | Title + subtitle column paired with a trailing switch, button, or badge. | `title`, `description`, `trailing` |
| `TactileFormatters` | `formatBytes(bytes: Long)` → `"12.4 KB"`, `formatClock(timestampMs: Long)` → `"14:20:05"`. | — |

## 2. Navigation Components (`ui/components/TactileNavigation.kt`)

| Composable | Purpose | Key Parameters |
|---|---|---|
| `TactileHeaderBar` | Top brushed plate with status-bar inset, `VoltChime` title/subtitle, and a bare unboxed LED status lamp + printed `ACTIVE`/`STANDBY` label (`header_status_badge`). | `serviceRunning: Boolean` |
| `TactileBottomDock` | Raised bottom 3-tab dock with `navigationBarsPadding()` for widths `< 840.dp`. | `selectedTab: AppTab`, `onSelectTab` |
| `TactileNavRail` | Left 104 dp brushed rail for expanded screens `>= 840.dp`. | `selectedTab: AppTab`, `onSelectTab` |

## 3. Screens & Shell (`ui/`)

| Composable | File | Primary Interactive Controls (`testTag`) |
|---|---|---|
| `VoltChimeRoot` | `ui/VoltChimeRoot.kt` | Adaptive layout, `BackHandler` to `MONITOR`, snackbar host, dialogs. |
| `MonitorScreen` | `ui/screens/MonitorScreen.kt` | `battery_level_readout`, `step_key_10`..`step_key_100`, `switch_master_monitor`, `switch_announce_discharging`, `switch_announce_charging`, `test_announcement_button`, `restart_monitor_button` (shown when enabled but service dead), `clear_log_button`, `open_xiaomi_guide_button`, `dismiss_xiaomi_banner_button`. |
| `VoicesScreen` | `ui/screens/VoicesScreen.kt` | `output_mode_segmented`, `tts_language_segmented`, `tts_missing_open_settings`, `slider_tts_rate`, `slider_tts_pitch`, `preview_tts_button`, `reset_tts_button`, `pick_audio_file_button`, `preview_audio_file_button`, `reset_audio_file_button`, `import_voice_pack_button`, `open_format_guide_button`, `voice_pack_card_<id>`, `select_pack_<id>` (channel-strip LED + `TactileSwitch`; active pack cannot be deselected), `expand_pack_<id>`, `delete_pack_<id>`, `edit_takes_<id>` (multi-take packs only). Pack cards show a compact indicator cluster (language, built-in LED, `N TAKES` badge for multi-take packs, amber charging LED + short label, amber warning icon when clips are missing) on the title row left of the LED/switch with no coverage strip/count; titles wrap up to 2 lines, metadata `version · author · size` sits on its own line, and the bottom row pairs the description with the expand/delete buttons separated by a vertical `PackActionSeparator` groove (`PackIndicatorCluster`, `PackChargingIndicator`, `PackActionSeparator` helpers in `VoicesScreen.kt`). Collapsed cards are identical for all pack types. Expanding shows the same compact 2×5 step preview grid (`PackClipRow`; 10%–100% buttons, orange LED = playable, grey = TTS fallback) for both regular and multi-take packs; multi-take packs additionally draw a thin `PackCoverageBar` (restored 10-dot LED strip: one orange LED per step that has an enabled take, plus an `enabled/total ON` badge) above the grid and a full-width primary `Edit Takes` keycap (`edit_takes_<id>`) below it. For multi-take packs, a step is playable when at least one enabled take has a clip there (`VoicePack.hasEnabledClip`), and tapping a step previews a random enabled take. Callback: `onOpenTakeEditor(packId)`. |
| `VoicePackTakeEditorDialog` | `ui/screens/VoicePackDialogs.kt` | Modal take editor popup for multi-take packs, opened from the card's `Edit Takes` button (state `editingTakePackId`). Header `TAKE EDITOR` + `N TAKES` badge, pack name, hint, a scrollable (`heightIn(max = 440.dp)`) column with one `TactileWell` box per 10% level (`take_level_box_<packId>_<level>`, `x/y ON` badge, warning line when all takes are off), and one 48 dp row per take: `Take N` + manifest label on the left, right-aligned play `IconButton` (`take_play_<packId>_<level>_<takeId>`, auditions even when off) and `TactileSwitch` (`take_switch_<packId>_<level>_<takeId>`, off = dimmed row, excluded from playback for every level). Footer `close_take_editor_button`. Params: `pack`, `disabledTakeIds`, `onPreviewTake(level, takeId)`, `onToggleTake(takeId, enabled)`, `onDismiss`. |
| `VoicePackFormatGuideDialog` | `ui/screens/VoicePackDialogs.kt` | `export_template_button`, `close_guide_button`. |
| `DeleteVoicePackDialog` | `ui/screens/VoicePackDialogs.kt` | `confirm_delete_pack_button`, `cancel_delete_pack_button`. |
| `SettingsScreen` | `ui/screens/SettingsScreen.kt` | `app_language_segmented`, `theme_mode_segmented`, `switch_mute_dnd`, `switch_auto_boot`, `audio_channel_segmented`, `grant_notif_perm_button`, `open_github_repo` (tappable GitHub Repository label + URL), `copy_github_repo_url` (conditionally embeds `XiaomiSetupPanel` only when `state.isXiaomiDevice` is true). Callbacks: `onSelectLanguage`, `onSelectThemeMode`, `onToggleMuteDnd`, `onToggleAutoStart`, `onSelectAudioChannel`, `onOpenSettings`, `onToggleAutostartConfirmed`, `onToggleRecentsConfirmed`, `onRequestNotificationPermission`, `onOpenGithubRepo`, `onCopyGithubRepoUrl`. |
| `XiaomiSetupPanel` | `ui/components/XiaomiSetupPanel.kt` | `xiaomi_setup_panel`, `xiaomi_summary_bar`, `checkbox_xiaomi_autostart`, `xiaomi_autostart_button`, `xiaomi_battery_button`, `xiaomi_notif_button`, `xiaomi_tts_button`, `checkbox_xiaomi_recents`. |

## 4. ViewModel Contract (`viewmodel/VoltChimeViewModel.kt`)

### State (`uiState: StateFlow<VoltChimeUiState>`)
- `selectedTab: AppTab` (`MONITOR`, `VOICES`, `SETTINGS`)
- `settings: AppSettings` (all persisted preferences)
- `battery: BatterySnapshot` (`level`, `isCharging`, `isFull`, `serviceRunning`, `lastAnnouncedLevel`)
- `recentEvents: List<AnnouncementEvent>` (newest-first, capped at 25)
- `voicePacks: List<VoicePack>` & computed `activeVoicePack`, `totalPackStorageBytes`
- `ttsAvailability: TtsAvailability` (`CHECKING`, `AVAILABLE`, `MISSING_DATA`, `UNAVAILABLE`)
- `isImportingPack`, `isSilentOrDnd`, `isXiaomiDevice`, `hasNotificationPermission`, `setupStatus: XiaomiSetupStatus`
- `expandedPackId`, `pendingDeletePack`, `showFormatGuide`, `editingTakePackId` + derived `editingTakePack: VoicePack?` (multi-take pack whose Take Editor dialog is open)

### Actions
- Navigation & lifecycle: `selectTab(tab)`, `refreshDeviceStatus(fromResume = false)`, `syncAppLanguageWithPlatform()` (reconciles stored `app_language` + boot locale cache with `LocaleController.currentLanguage(app)`; called in ViewModel `init` and on Activity `ON_RESUME`; persists via `SettingsRepository.syncAppLanguage` with no `recreate()`)
- Language selection: `setAppLanguage(language)` — persists to DataStore + cache, then applies to the platform (`LocaleManager` on API 33+, `RecreateForLocale` on API 24–32). Skips only when both stored state and `LocaleController.currentLanguage(app)` already equal `language`, so tapping a highlighted-but-stale language still applies to the platform.
- Monitoring: `setMonitoringEnabled(enabled)`, `onNotificationPermissionResult(granted)`, `requestNotificationPermissionExplicitly()`, `setAnnounceDischarging(enabled)`, `setAnnounceCharging(enabled)`, `clearRecentEvents()`, `dismissXiaomiBanner()`, `setXiaomiAutostartConfirmed(confirmed)`, `setXiaomiRecentsConfirmed(confirmed)`
- Output & TTS: `setOutputMode(mode)`, `setTtsLanguage(language)`, `setTtsSpeechRate(rate)`, `setTtsPitch(pitch)`, `resetTtsTone()`, `previewAnnouncement(level, overrideMode?, overridePackId?, overrideTakeId?)`
- Single audio file: `onCustomAudioPicked(uri)`, `resetCustomAudio()`
- Voice packs: `onVoicePackZipPicked(uri)`, `selectVoicePack(packId)`, `togglePackExpanded(packId)`, `requestDeletePack(pack)`, `cancelDeletePack()`, `confirmDeletePack()` (also closes the take editor if that pack was open), `setShowFormatGuide(visible)`, `onExportTemplateUri(uri)`, `openTakeEditor(packId)`, `closeTakeEditor()`, `previewVoiceTake(packId, level, takeId)` (auditions a specific multi-take clip even when switched off), `setVoiceTakeEnabled(packId, takeId, enabled)` (persists the per-pack disabled take set)
- Settings & Xiaomi: `setAppLanguage(language)`, `setThemeMode(mode)`, `setMuteInSilentOrDnd(muted)`, `setAudioChannel(channel)`, `setAutoStartOnBoot(enabled)`, `openSystemSettings(target)`
- About / GitHub: `openGithubRepo()` (launches `ACTION_VIEW` for `GITHUB_REPO_URL`, emits `msg_github_open_failed` on `ActivityNotFoundException`), `copyGithubRepoUrl()` (writes `GITHUB_REPO_URL` to the clipboard, emits `msg_github_link_copied`)

### One-Shot Events (`events: SharedFlow<VoltChimeUiEvent>`)
- `ShowMessage(resId, args)` — Displays a localized snackbar.
- `RequestNotificationPermission` — Triggers `POST_NOTIFICATIONS` launcher on API 33+.
- `RecreateForLocale` — Calls `Activity.recreate()` on API 24–32 after language change.

## 5. Core Logic, Data & Services

- **`BatteryTriggerEvaluator.evaluate(previousLevel, currentLevel, announceDischarging, announceCharging, lastAnnouncedLevel, lastAnnouncedAtMs, nowMs, cooldownMs = 120_000)`**: Returns `TriggerDecision(step, isRising)` or `null` when the move crosses no 10% boundary in an enabled direction or repeats a just-announced boundary inside the cooldown.
- **`BatteryTriggerEvaluator.computePercent(rawLevel, rawScale)` / `nearestPreviewStep(currentLevel)`**: Battery math helpers.
- **`TtsLanguage.buildPhrase(level, isCharging)`**: Returns English (spelling numbers as words, e.g. "eighty", without numerals; discharge lines are uniform for every level, with only an optional English charging-direction line at 100%) or Japanese (`バッテリー残量<kana number>パーセント`, no `は`/`です`/punctuation, kana numbers, same form for every step including 100% and charging). Exact lines are listed in `docs/VOICE_SCRIPTS.md`.
- **`Int.toEnglishWords()`**: Converts a 0..100 battery level into spelled-out English words.
- **`Int.toJapaneseKana()`**: Converts a 0..100 battery level into hiragana number words (0 → `ゼロ`, 30 → `さんじゅう`, 100 → `ひゃく`).
- **`VoicePack.resolveClipPath(level, isCharging)`**: Returns the optional charging-direction override clip if present & charging, else the discharge clip, else `null` (triggering TTS fallback); 100% is not special. Includes `isBuiltIn: Boolean` flag; `DEFAULT_BUILTIN_PACK_ID = "default_en"`.
- **Multi-take fields on `VoicePack`**: `takes: List<VoicePackTake(id, label)>`, `takeClips: Map<String, List<VoicePackTakeClip(takeId, path)>>` (same level keys as `clips`), `isMultiTake`, `hasStandardClip(level)` (checks both `clips` and `takeClips`), `hasTakeClip(takeId, level)`, `hasEnabledClip(level, disabledTakeIds)` (single clip or at least one enabled take clip), `takeLabel(takeId)`, `resolveEnabledTakeClips(level, isCharging, disabledTakeIds)` (declared take order, charging clip preferred per take, disabled/missing omitted), `resolveTakeClipPath(level, isCharging, takeId)`. `standardCoverageCount` and `chargingVariantCount` cover both maps.
- **`AppSettings.disabledVoiceTakes: Map<String, Set<String>>`**: Disabled take ids per multi-take pack id (absent = all enabled); persisted by `SettingsRepository.setVoiceTakeEnabled(packId, takeId, enabled)` under dynamic DataStore key `disabled_takes_<packId>`.
- **`AnnouncementCoordinator.announce(..., overrideTakeId?)`**: For multi-take packs a specific take is played when `overrideTakeId` is set; otherwise a random enabled take with a clip for the level is chosen (never repeating the last take for that level when another candidate exists). The activity log `sourceLabel` appends ` · <take label>`. All disabled/missing → System TTS fallback.
- **`GITHUB_REPO_URL`** (`domain/Models.kt`): Single source for the project repository main page `https://github.com/LeHungryBoi/voltChime`, used by both the Settings link and clipboard copy.
- **`VoicePackRepository`**: `refresh()`, `findByIdSync(packId)`, `importZip(uri)`, `deletePack(packId)` (ignores built-in packs), `exportStarterTemplate(uri)`. Loads read-only packs from `assets/voice_packs/` using `asset://` URIs alongside user-imported packs. Parses optional multi-take manifests (`"type": "multi_take"` / `takes[{id,label,dir}]`; each take dir uses the regular filename convention) for both built-in assets and imported ZIPs; ZIP limits are 50 MB / 400 entries. Exposes `ASSETS_PACKS_DIR`, `ASSET_URI_PREFIX`, `MULTITAKE_TYPE`, `SAMPLE_MANIFEST_JSON`, `SAMPLE_LAYOUT_TREE`, `SAMPLE_MULTITAKE_MANIFEST_JSON`, and `SAMPLE_MULTITAKE_TREE`.
- **`CustomAudioStore`**: `getActiveCustomFile()`, `saveFromUri(uri)`, `clearCustomFile()`.
- **`SettingsRepository`**: `settings: Flow<AppSettings>` and typed `set*` suspend mutators (including `setVoiceTakeEnabled(packId, takeId, enabled)`). `setAppLanguage(language)` always writes DataStore `app_language` and the boot-locale cache; `syncAppLanguage(language): Boolean` writes only when either differs and returns whether DataStore changed; companion `readCachedLocaleTag(context)` / `writeCachedLocaleTag(context, tag)` manage the API 24–32 boot cache. `settings.appLanguage` falls back to the cached tag, then EN when neither exists.
- **`AnnouncementCoordinator`**: `warmUpAndCheck(language)`, `rebindAndCheck(language)`, `isSilentOrDndActive()`, `announce(level, isCharging, settings, isPreview, overridePackId?, overrideMode?)` (supports `asset://` clips via `AssetFileDescriptor` with cache fallback and holds a 30 s partial wake lock released on TTS/media completion), `stopCurrentPlayback()`.
- **`BatteryMonitorService`**: `ensureNotificationChannel(context)`, `start(context): Boolean`, `stop(context)`. `VoltChimeViewModel.ensureMonitoringServiceRunning()` calls `start()` on launch/resume when `monitoringEnabled && !serviceRunning`.
- **Defaults** (`AppSettings` & `SettingsRepository`): `outputMode = OutputMode.VOICE_PACK`, `activeVoicePackId = "default_en"`, `announceDischarging = true`, `announceCharging = true`, `muteInSilentOrDnd = false`, `autoStartOnBoot = true`, `monitoringEnabled = false`.
- **`XiaomiCompatHelper`**: `isXiaomiDevice(): Boolean` (brand/manufacturer `xiaomi`/`redmi`/`poco`/`blackshark` OR MIUI/HyperOS system properties; always false when `isLineageOs()` is true), `isLineageOs(): Boolean` (LineageOS/CyanogenMod system properties or `Build.FINGERPRINT`/`Build.DISPLAY` traces), `checkBatteryOptimization(context): BatteryOptimizationStatus`, `areNotificationsActive(context, channelId): Boolean`, `openTarget(context, target): SettingsLaunchResult`.
- **`LocaleController`**: `currentLanguage(context): AppLanguage` (effective platform language source of truth — API 33+: first supported tag in `LocaleManager.applicationLocales`, else effective resource configuration locale; API 24–32: cached locale tag if present, else effective resource configuration locale; `zh-Hant`/`zh-TW`/`zh-HK`/`zh-MO` → `ZH_TW`, other `zh-*` → `ZH_CN`, `en-*` → `EN`, unsupported e.g. `ja` → `EN` resource fallback), `applyLanguage(context, language): Boolean` (writes boot cache + `LocaleManager` on API 33+, returns `true` for caller recreate on API 24–32), `wrapContextForSavedLocale(base)`, `wrapContext(base, language)`.
