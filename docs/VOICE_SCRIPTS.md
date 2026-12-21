# Voice Scripts (0–100% steps)

Exact spoken lines used by VoltChime's System TTS (`TtsLanguage.buildPhrase` in `domain/Models.kt`). Voice-pack clips for each step should speak the same line.

## Terminology: discharge lines vs charging lines

- **Discharge line** (default): the regular per-level line for 0%–100%. It plays while the battery is discharging, and it is also the fallback while charging when a pack has no charging override. All levels are uniform — the 100% discharge line is **not** special (it follows the same pattern as every other step).
- **Charging line** (optional): an extra per-level override that plays only while the battery is **charging** (level going up). Packs may supply it per level as `charging/<level>.<ext>` or `<level>_charging.<ext>`. It is a charging-direction override, **not** a "battery full" special case: missing charging lines fall back to the discharge line.

## English (`en`)

Numbers are spelled out in words. Both bundled English packs (`default_en` and `xiaomi_en`) speak these exact discharge lines (plus the optional `charging/100.mp3` charging line); `xiaomi_en` is rendered by a Xiaomi phone's built-in TTS engine via `tools/voicegen/android_tts_helper/`.

| Step | Discharge line | Charging line (optional, only while charging) |
|---|---|---|
| 0% | Battery at zero percent. | — |
| 10% | Battery at ten percent. | — |
| 20% | Battery at twenty percent. | — |
| 30% | Battery at thirty percent. | — |
| 40% | Battery at forty percent. | — |
| 50% | Battery at fifty percent. | — |
| 60% | Battery at sixty percent. | — |
| 70% | Battery at seventy percent. | — |
| 80% | Battery at eighty percent. | — |
| 90% | Battery at ninety percent. | — |
| 100% | Battery at one hundred percent. | Battery fully charged, one hundred percent. |

## Japanese (`ja`)

Format: `バッテリー残量` + kana number + `パーセント` — no particle `は`, no `です`, no trailing punctuation; numbers are written in kana, never digits or kanji. 100% uses the same form as every other step (there is no "fully charged" variant; `isCharging` has no effect on the Japanese line).

| Step | Line |
|---|---|
| 0% | バッテリー残量ゼロパーセント |
| 10% | バッテリー残量じゅうパーセント |
| 20% | バッテリー残量にじゅうパーセント |
| 30% | バッテリー残量さんじゅうパーセント |
| 40% | バッテリー残量よんじゅうパーセント |
| 50% | バッテリー残量ごじゅうパーセント |
| 60% | バッテリー残量ろくじゅうパーセント |
| 70% | バッテリー残量ななじゅうパーセント |
| 80% | バッテリー残量はちじゅうパーセント |
| 90% | バッテリー残量きゅうじゅうパーセント |
| 100% | バッテリー残量ひゃくパーセント |

> Note: the bundled `default_ja` pack's pre-rendered clips still speak the older `バッテリー残量は…パーセントです。` wording.
>
> Render note (80% only): Irodori-TTS reads hiragana `は` right after `残量` as the topic particle (wa), swallowing the `は` of `はちじゅう` ("…ryō wa chijū paasento"). Pre-rendered Irodori clips therefore render 80% as `バッテリー残量ハチジュウパーセント` (katakana number, same sound); the in-app/system-TTS line stays `バッテリー残量はちじゅうパーセント`.

## OBY voice (work in progress)

OBY is a Japanese-speaking voice identity. The Japanese OBY clips are cloned from the clean trim `voice-material/OBY voice/voice samples/声音样本_oby_口胡日本bo_clean.wav` (0–6.30 s; the original upload `声音样本_oby_口胡日本bo.mp3` ends with a 1.70 s "此内容由 AI 生成" watermark and is not cloned; transcript notes in `voice-material/OBY voice/voice samples/oby_口胡日本bo`); target lines are the Japanese table above. All eight variants (`v1`–`v4`, `v6`–`v9`) are bundled together as the built-in offline multi-take pack `oby_ja_takes` in `app/src/main/assets/voice_packs/oby_ja_takes/` (takes `v1`–`v4`, `v6`–`v9`, no charging variant); clean rerun ranking: top WavLM score `v3_refx3_plain_rf40` (take `v3`), best styled/balanced `v8_clean_style3_s777` (take `v8`), closest pitch `v7_seg_style3_s12345` (take `v7`). Generated variants, scores and settings are documented in `voice-material/OBY voice/Japanese line/README.md`; regenerate with `tools/voicegen/generate_oby_ja.ps1`. The old pre-clean renders of those eight takes (cloned from references that included the watermark) are preserved separately as the built-in multi-take pack `toby_ja_takes` ("Toby (Japanese · Multi-Take)").

The Cross Synthesis English version of the OBY voice — the clean `v7_seg_style3_s12345` Japanese clips cloned into English with Kyutai Pocket TTS — uses a 16.44 s voice prompt built by concatenating `ja_0/20/40/60/80/100.mp3` (`--ref-seconds 17`) and the English **Discharge line** column above. 100% uses the uniform `Battery at one hundred percent.` line — no charging variant. The chosen variant (`kouhu_pocket_v1`) is bundled as the built-in offline pack `oby_kouhu_en` ("OBY (English · Cross Synthesis)") in `app/src/main/assets/voice_packs/oby_kouhu_en/` (`0.mp3`–`100.mp3`, no `charging/` folder). Regenerate with `tools/voicegen/generate_oby_kouhu_en.ps1`. The old pre-clean Cross Synthesis English renders are preserved separately as `toby_kouhu_en` ("Toby (English · Cross Synthesis)").

## MouthBreather voice

MouthBreather is a separate English-speaking voice identity (not OBY). Its clips are cloned from `voice-material/MouthBreather/voice samples/声音样本_mouthbreather_美式猥琐_好恶心lol.mp3` (the English-speaking sample, no transcript notes) with Kyutai Pocket TTS; target lines are the English **Discharge line** column above. 100% uses the same form as every other step (`Battery at one hundred percent.`) — there is no "fully charged" charging variant for this pack. The chosen variant (`pocket_v1`) is bundled as the built-in offline pack `mouthbreather_en` ("MouthBreather") in `app/src/main/assets/voice_packs/mouthbreather_en/` (`0.mp3`–`100.mp3`, no `charging/` folder). Regenerate with `tools/voicegen/generate_mouthbreather_en.ps1`. Its reference sample is not used for OBY Japanese lines (the old `v5` Eng-ref take was removed).

## Regal Monarch voice

The Regal Monarch clips come from Google AI Studio's "The Regal Monarch" preset voice (`gemini-3.8-flash-tts`; voice-card description: *"Measured, precise, quietly commanding."*), stored at `voice-material/Regal Monarch voice/voice samples/the-regal-monarch_original_voiceSample.m4a`. All packs use uniform discharge lines (100% is the normal "one hundred percent" line; no charging variant, no `charging/` folder) and 11 clips `0.mp3`–`100.mp3`:

- `regal_monarch_en` — "Regal Monarch (Pocket TTS)", variant `pocket_v1`, cloned with Kyutai Pocket TTS from the original sample using the English **Discharge line** column above ("Battery at … percent."). Regenerate with `tools/voicegen/generate_regal_monarch_en.ps1`.
- `regal_monarch_en_takes` — "Regal Monarch (English · Multi-Take)", a four-take pack of Xiaomi MiMo Studio renders: take `v1_at` / `v1_no_at` (Lively = style prompt V1) and `v2_at` / `v2_no_at` (Flat = style prompt V2); `*_at` takes speak **"Battery at … percent."** and `*_no_at` takes speak **"Battery zero percent." … "Battery one hundred percent."** (no "at").
- Raw renders and split/encode steps: `tools/voicegen/split_mimo_regal_monarch.py`; full prompts, sources and notes: `voice-material/Regal Monarch voice/README.md` and `docs/VOICE_PROMPTS.md`.
- Raw renders and split/encode steps: `tools/voicegen/split_mimo_regal_monarch.py`; full prompts, sources and notes: `voice-material/Regal Monarch voice/README.md` and `docs/VOICE_PROMPTS.md`.
