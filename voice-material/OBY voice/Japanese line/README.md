# OBY Japanese lines — generated variants

Each folder holds all 11 lines (`ja_0.mp3`–`ja_100.mp3`, 48 kHz mono 128k mp3) in the current phrasing from `docs/VOICE_SCRIPTS.md` (`バッテリー残量<kana number>パーセント`), cloned with **Irodori-TTS v5 RF** (40 steps, `cfg_scale_speaker=7`, one fixed seed per variant). Similarity = cosine of `microsoft/wavlm-base-plus-sv` x-vectors vs the reference — an external Microsoft speaker-verification model from Hugging Face, self-selected for evaluation and **not part of Irodori-TTS**; scored with `tools/voicegen/speaker_score.py` (provenance, cache location and caveats in [tools/voicegen/README.md](../../tools/voicegen/README.md)). f0 = measured median pitch across clips. Nobody listened to these — use your ears to pick.

| Folder | Reference | Delivery tag + style | Seed | WavLM sim (mean, min–max) | f0 mean (range) | Notes |
|---|---|---|---|---|---|---|
| `v7_seg_style3_s12345/` | `segs` | `[playful, breathy]` + STYLE3 | 12345 | **0.953** (0.935–0.965) | 230 Hz (213–244) | Best Japanese-sample match; **bundled as take `v7` of `oby_ja_takes` — listen first** |
| `v8_clean_style3_s777/` | `clean` | `[playful, breathy]` + STYLE3 | 777 | 0.950 (0.932–0.960) | 212 Hz (193–229) | Slightly lower, tight spread |
| `v6_seg_style3_s777/` | `segs` | `[playful, breathy]` + STYLE3 | 777 | 0.947 (0.935–0.970) | 210 Hz (186–241) | Has the single best Japanese-ref clip (`ja_80`, 0.970) |
| `v9_seg_plain_s22/` | `segs` | — | 22 | 0.942 (0.929–0.956) | 216 Hz (188–240) | Plain delivery, no tag/style |
| `v4_seed42_plain_rf40/` | `ja` | — | 42 | 0.933 (0.918–0.954) | 173 Hz | Lower timbre |
| `v1_plain_rf40/` | `ja` | — | 12345 | 0.930 (0.912–0.950) | 226 Hz | First good plain clone |
| `v3_refx3_plain_rf40/` | `ja_x3` | — | 12345 | 0.929 (0.891–0.955) | 190 Hz | Sample repeated 3×; duplicated content, lower score |
| `v2_playful_rf40/` | `ja` | `[playful, teasing]` | 12345 | 0.911 (0.857–0.963) | 229 Hz | Playful but less consistent |

- `segs` = Japanese sample split at its long silences into 3 speech segments, encoded separately (no duplicated audio); `clean` = same segments joined with 0.25 s gaps. Both trim the 1.5 s internal gap.
- `STYLE3` = `A cheeky, playful line spoken in a relaxed, breathy tone with a hint of vocal fry.`
- WavLM similarity compresses: the two different references (OBY Japanese vs the separate MouthBreather English sample) already score 0.786 cosine against each other, so ±0.02 is roughly noise. Use it to rank, not as an absolute truth.
- Reference pitch: Japanese sample ≈ 220 Hz.
- The old `v5_enref_plain_rf40/` variant (Japanese lines cloned from the English sample) was removed: that sample is a separate identity (MouthBreather) and comes out funky for Japanese lines.
- **80% line**: all variants were re-rendered for `ja_80` with the number written in katakana (`バッテリー残量ハチジュウパーセント`) using each variant's recorded seed. With hiragana `はちじゅう` the は after `残量` was parsed as the topic particle and the clip sounded like "…chijū percent". See `docs/VOICE_SCRIPTS.md`.

## What the experiments showed

- **The bad first clip**: MeanFlow + `[casual, conversational]` pulled the voice to ~273 Hz (sounds like a generic woman). Dropping the tag and using RF gave ~226–230 Hz.
- **Avoid pitch-lifter tags**: `[mischievous, playful]` gave f0 ≈ 300 Hz; `[casual, conversational]` consistently ~274 Hz. `[playful, breathy]` stayed ≈ 215–232 Hz and scored best.
- **Preprocessing the reference helps**: trimming silence / splitting the 9.64 s sample raised similarity from ~0.92–0.93 to ~0.95.
- **Seeds matter a lot**: same config across 30 seeds scored 0.853–0.962 (best: 777, 22, 99999, 19, 23). `v7`/`v8`/`v6` use the best two seeds.
- **Emoji**: Irodori **v5 removed emoji control** (v4 only); use `[...]` tags and style captions.

## `_auditions/`

Single 30% quick screens (20-step RF): `30_plain_rf20_spk7` (236 Hz, 0.921), `30_playful_rf20_spk7` (232 Hz), `30_style_rf20_spk7` (233 Hz), `30_refx3_plain_rf20_spk7` (189 Hz), `30_plain_rf20_spk7_seed42` (175 Hz), plus the bad-tag baselines `30_tag-casual_rf20_spk7` (274 Hz, 0.879) and `30_tag-casual_mf4` (273 Hz, 0.875).

## Packaging

All eight variants (`v1`–`v4`, `v6`–`v9`) are bundled together as the built-in **multi-take pack** `oby_ja_takes` ("OBY (Japanese · Multi-Take)") in `app/src/main/assets/voice_packs/oby_ja_takes/`: `manifest.json` declares `"type": "multi_take"` with takes `v1`–`v4` and `v6`–`v9` (labels with `sub` captions, `takes/<id>/0.mp3`–`100.mp3`, copied from each variant's `ja_<level>.mp3`; take `v7` is the best variant above). The app reads it straight from the APK assets — nothing is unzipped or copied on the phone. In the app, expanding the pack card shows a numbered take bar (solo-lock) and the step preview grid with per-take indicator dots plus an **Edit Takes** button that opens the Take Editor dialog (left level index, per-level boxes with a 3-column tile grid: number toggle + play/pause latch per take); playback picks a random enabled take, and the disabled set is stored per pack on-device. Format reference: `docs/VOICE_PACK_FORMAT.md`. The Cross Synthesis English version of this voice is bundled separately as `oby_kouhu_en` ("OBY (English · Cross Synthesis)") in `app/src/main/assets/voice_packs/oby_kouhu_en/`, cloned with Pocket TTS from `ja_0/20/40/60/80/100.mp3` — see `../README.md`.

`tools/voicegen/package_voice_pack.py` can still build a custom importable `.zip` from any variant (e.g. for sharing):

```powershell
python tools\voicegen\package_voice_pack.py v7_seg_style3_s12345 --id oby_ja_custom --name "OBY (Japanese) custom"
```

## Regenerating

```powershell
.\tools\voicegen\generate_oby_ja.ps1                                     # defaults: plain RF clone, all levels
.\tools\voicegen\generate_oby_ja.ps1 30                                   # one level
.\tools\voicegen\generate_oby_ja.ps1 --ref segs --tag "[playful, breathy]" `
  --style-caption "A cheeky, playful line spoken in a relaxed, breathy tone with a hint of vocal fry." `
  --seed 12345 --variant v7_copy
```

It writes 48 kHz mono 128k mp3s into the variant folder and keeps WAV masters in `tools/Irodori-TTS/.local/work/wav_masters/`.
