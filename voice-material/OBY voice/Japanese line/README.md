# OBY Japanese lines — generated variants

Each folder holds all 11 lines (`ja_0.mp3`–`ja_100.mp3`, 48 kHz mono 128k mp3) in the current phrasing from `docs/VOICE_SCRIPTS.md` (`バッテリー残量<kana number>パーセント`), cloned with **Irodori-TTS v5 RF** (40 steps, `cfg_scale_speaker=7`, one fixed seed per variant). Similarity = cosine of `microsoft/wavlm-base-plus-sv` x-vectors vs the clean reference — an external Microsoft speaker-verification model from Hugging Face, self-selected for evaluation and **not part of Irodori-TTS**; scored with `tools/voicegen/speaker_score.py` (provenance, cache location and caveats in [tools/voicegen/README.md](../../tools/voicegen/README.md)). f0 = measured median pitch per clip; reference pitch is **186 Hz** (seg1 ≈ 183 Hz, seg2 ≈ 190 Hz). Nobody listened to this clean rerun — use your ears to pick.

**Clean rerun (2026-12-21):** every variant here was regenerated from the clean OBY reference `声音样本_oby_口胡日本bo_clean.wav` (0–6.30 s, two real speech segments only). The original upload ends with a 1.70 s Chinese female watermark "此内容由 AI 生成" (7.68–9.38 s, ≈250 Hz) that the old splitter mistook for a third speech segment; every earlier clip was cloned from a reference containing it, and the old scores/pitch table were biased by it. All reference WAVs are now rebuilt from the clean file on every run (`--ref segs` yields exactly 2 segments; 3 is treated as an error).

| Folder | Reference | Delivery tag + style | Seed | WavLM sim (mean, min–max) | f0 mean (range) | Notes |
|---|---|---|---|---|---|---|
| `v3_refx3_plain_rf40/` | `ja_x3` | — | 12345 | **0.958** (0.940–0.967) | 200 Hz (190–216) | Top clean WavLM score; plain read, duplicated clean reference |
| `v8_clean_style3_s777/` | `clean` | `[playful, breathy]` + STYLE3 | 777 | 0.949 (0.925–0.970) | 193 Hz (184–204) | Best styled take; best score/pitch balance |
| `v2_playful_rf40/` | `ja` | `[playful, teasing]` | 12345 | 0.945 (0.927–0.956) | 209 Hz (195–232) | Playful, higher pitch |
| `v4_seed42_plain_rf40/` | `ja` | — | 42 | 0.945 (0.925–0.969) | 197 Hz (172–225) | Plain, alternate seed |
| `v1_plain_rf40/` | `ja` | — | 12345 | 0.939 (0.918–0.955) | 210 Hz (198–229) | Initial plain clone, now clean |
| `v9_seg_plain_s22/` | `segs` | — | 22 | 0.931 (0.897–0.953) | 200 Hz (188–213) | Plain delivery, no tag/style |
| `v7_seg_style3_s12345/` | `segs` | `[playful, breathy]` + STYLE3 | 12345 | 0.931 (0.911–0.953) | 187 Hz (182–198) | Closest clean-reference pitch; previous pick, now clean; bundled as take `v7` |
| `v6_seg_style3_s777/` | `segs` | `[playful, breathy]` + STYLE3 | 777 | 0.928 (0.905–0.942) | 198 Hz (186–211) | Same style as v8, weaker score on `segs` ref |

- `ja` = clean 6.30 s trim (`oby_ref.wav`); `ja_x3` = clean trim repeated 3× (18.90 s); `segs` = the 2 real speech segments (2.76 s + 2.84 s) encoded separately; `clean` = same two segments joined with a 0.25 s gap (5.85 s).
- `STYLE3` = `A cheeky, playful line spoken in a relaxed, breathy tone with a hint of vocal fry.`
- WavLM similarity compresses near the top: the five highest variants span only 0.939–0.958 and ±0.02 is roughly noise. Use it to rank, not as an absolute truth.
- The old "reference pitch ≈ 220 Hz" and the old "splitting/cleaning the reference raises similarity to ~0.95" findings were artifacts of the watermark inside the reference; both are retired. On the clean reference, `ja_x3`/`clean` references score highest and the `segs`-reference styled variants (v6/v7/v9) trail.
- The old `v5_enref_plain_rf40/` variant (Japanese lines cloned from the English sample) was removed: that sample is a separate identity (MouthBreather) and comes out funky for Japanese lines.
- **80% line**: all variants were re-rendered for `ja_80` with the number written in katakana (`バッテリー残量ハチジュウパーセント`) using each variant's recorded seed. With hiragana `はちじゅう` the は after `残量` was parsed as the topic particle and the clip sounded like "…chijū percent". See `docs/VOICE_SCRIPTS.md`.

## What the experiments showed (clean rerun)

- **Avoid pitch-lifter tags**: on the clean rerun `[casual, conversational]` auditions still sit at 229–235 Hz vs the 186 Hz reference; `[playful, breathy]` stays at 193–198 Hz and is the only styled family kept.
- **Reference choice matters, but the old ranking was biased**: with the watermark removed, the duplicated `ja_x3` reference (v3) and the joined `clean` reference (v8) top the table, while the `segs` reference with style tags trails (v6/v7/v9, 0.928–0.931). Treat differences under ~0.02 as noise.
- **Seeds still matter**: one seed per variant across RF 40 steps; single clips range 0.897–0.970.
- **Emoji**: Irodori **v5 removed emoji control** (v4 only); use `[...]` tags and style captions.

## `_auditions/`

Regenerated 2026-12-21 from the clean references. Single 30% quick screens (20-step RF, `cfg_scale_speaker=7`, seed 12345 unless noted): `30_plain_rf20_spk7` (205 Hz, 0.918), `30_plain_rf20_spk7_seed42` (180 Hz, 0.934), `30_playful_rf20_spk7` `[playful, teasing]` (208 Hz, 0.955), `30_style_rf20_spk7` `[playful, breathy]` + STYLE3 (192 Hz, 0.934), `30_refx3_plain_rf20_spk7` (203 Hz, 0.951), `30_tag-casual_rf20_spk7` `[casual, conversational]` (235 Hz, 0.967), and `30_tag-casual_mf4` MeanFlow 4-step `[casual, conversational]` (229 Hz, 0.938).

## Packaging

All eight variants (`v1`–`v4`, `v6`–`v9`) are bundled together as the built-in **multi-take pack** `oby_ja_takes` ("OBY (Japanese · Multi-Take)") in `app/src/main/assets/voice_packs/oby_ja_takes/`: `manifest.json` declares `"type": "multi_take"` with takes `v1`–`v4` and `v6`–`v9` (labels with `sub` captions, `takes/<id>/0.mp3`–`100.mp3`, copied from each variant's clean `ja_<level>.mp3`). The app reads it straight from the APK assets — nothing is unzipped or copied on the phone. In the app, expanding the pack card shows a numbered take bar (solo-lock) and the step preview grid with per-take indicator dots plus an **Edit Takes** button that opens the Take Editor dialog (left level index, per-level boxes with a 3-column tile grid: number toggle + play/pause latch per take); playback picks a random enabled take, and the disabled set is stored per pack on-device. Format reference: `docs/VOICE_PACK_FORMAT.md`. The Cross Synthesis English version of this voice is bundled separately as `oby_kouhu_en` ("OBY (English · Cross Synthesis)") in `app/src/main/assets/voice_packs/oby_kouhu_en/`, cloned with Pocket TTS from the clean `ja_0/20/40/60/80/100.mp3` — see `../README.md`.

The pre-clean contaminated versions of these eight takes (rendered from references that still included the trailing Chinese AI watermark) are preserved separately as the built-in multi-take pack `toby_ja_takes` ("Toby (Japanese · Multi-Take)") in `app/src/main/assets/voice_packs/toby_ja_takes/`; `oby_ja_takes` itself holds only the clean rerun.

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

It writes 48 kHz mono 128k mp3s into the variant folder and keeps WAV masters in `tools/Irodori-TTS/.local/work/wav_masters/`. `irodori_generate_ja.py` recreates the reference WAVs from `声音样本_oby_口胡日本bo_clean.wav` on every run and aborts if the segment count is not 2.
