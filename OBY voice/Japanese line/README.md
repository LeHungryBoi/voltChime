# OBY Japanese lines — generated variants

All 11 lines (`ja_0.mp3`–`ja_100.mp3`, 48 kHz mono mp3) in each folder use the current phrasing from `docs/VOICE_SCRIPTS.md` (`バッテリー残量<kana number>パーセント`), cloned with **Irodori-TTS v5 RF** (40 steps, `cfg_scale_speaker=7`, one fixed seed per variant so the clips stay consistent). None were listened to by the AI; the stats are measured median f0 / duration.

| Folder | Reference | Delivery tag | Seed | Measured median f0 (across clips) | Notes |
|---|---|---|---|---|---|
| `v1_plain_rf40/` | Japanese sample | — | 12345 | 230 Hz (range 188–251) | Closest overall to the Japanese sample (220 Hz); recommended first listen |
| `v2_playful_rf40/` | Japanese sample | `[playful, teasing]` | 12345 | 223 Hz (range 216–275) | Playful delivery; slightly longer clips |
| `v3_refx3_plain_rf40/` | Japanese sample ×3 (~29 s) | — | 12345 | 190 Hz (range 183–197) | Very consistent, lower/steadier pitch |
| `v4_seed42_plain_rf40/` | Japanese sample | — | 42 | 173 Hz (range 168–176) | Different take from the same reference; lower timbre |
| `v5_enref_plain_rf40/` | English sample (15 s) | — | 12345 | 122 Hz (range 119–126) | Japanese lines in the English sample's male voice (sample ≈ 118 Hz) |

Each folder also has `variant.json` with the exact settings. Reference pitch: Japanese sample ≈ 220 Hz, English sample ≈ 118 Hz.

## Why the first attempt was wrong

The first clip (and the old `30_tag-casual_mf4` audition) used MeanFlow + `[casual, conversational]`; that tag pulled the cloned voice up to ~273 Hz, which sounds like a generic woman. Dropping the tag and using the RF model keeps it around 226–230 Hz.

## `_auditions/` (single 30% line, quicker tests)

20-step RF previews: `30_plain_rf20_spk7` (236 Hz), `30_playful_rf20_spk7` (232 Hz), `30_style_rf20_spk7` (233 Hz, style caption), `30_refx3_plain_rf20_spk7` (189 Hz), `30_plain_rf20_spk7_seed42` (175 Hz).
Bad-tag baseline (sounded like a generic woman): `30_tag-casual_rf20_spk7` (274 Hz) and `30_tag-casual_mf4` (273 Hz).

## Emoji / emotion control

Irodori-TTS **v5 dropped emoji control** (v4 supported emoji; v5 replaces them with `[...]` tags). Use tags like `[playful, teasing]` and optional style captions; emoji are not understood.

## Regenerating

```powershell
.\tools\voicegen\generate_oby_ja.ps1                       # defaults = v1 settings -> plain_rf40/
.\tools\voicegen\generate_oby_ja.ps1 30                     # one level only
.\tools\voicegen\generate_oby_ja.ps1 --variant v6_test --tag "[playful, teasing]" --seed 7
.\tools\voicegen\generate_oby_ja.ps1 --ref en --variant v7_enref
```

`generate_oby_ja.ps1` writes 48 kHz mono 128k mp3s into the variant folder and keeps WAV masters in `tools/Irodori-TTS/.local/work/wav_masters/`.
