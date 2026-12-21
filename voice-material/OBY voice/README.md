# OBY Voice — work in progress

Hand-curated AI-generated voice lines for the OBY voice pack. **Ongoing: some parts are done, more work remains.**

OBY is a Japanese-speaking voice identity. The English-speaking sample formerly stored here is a separate identity (MouthBreather) and now lives in `voice-material/MouthBreather/`.

- `voice samples/` — the original upload `声音样本_oby_口胡日本bo.mp3` (9.64 s, actually 24 kHz PCM) is kept for provenance only: it ends with a 1.70 s Chinese female "此内容由 AI 生成" watermark (7.68–9.38 s, ≈250 Hz vs OBY's ≈186 Hz). The clean reference is `声音样本_oby_口胡日本bo_clean.wav` (0–6.30 s), containing only the two OBY gibberish sentences; `oby_口胡日本bo` is its plain-text transcript/notes (with the watermark warning). **Always clone from the clean WAV, never from the raw upload.**
- `Japanese line/` — Japanese clips cloned from the clean sample with Irodori-TTS v5, using the current Japanese line format (`バッテリー残量<kana number>パーセント`, see `docs/VOICE_SCRIPTS.md`). All eight full 11-clip variants and the auditions were regenerated on 2026-12-21 from the clean reference — see `Japanese line/README.md` for settings, WavLM similarity scores and pitch. Highest clean WavLM score is `v3_refx3_plain_rf40` (take `v3`, 0.958); `v8_clean_style3_s777` is the best styled take (0.949, 193 Hz); `v7_seg_style3_s12345` has the closest pitch to the clean reference (187 Hz) and stays take `v7`.
- `English line/` — Cross Synthesis English clips: `kouhu_pocket_v1/` is the English version of the OBY Japanese v7 voice (clean), cloned with Kyutai Pocket TTS from a 16.44 s prompt built by concatenating `Japanese line/v7_seg_style3_s12345/ja_0/20/40/60/80/100.mp3` (`en_0.mp3`–`en_100.mp3`, `variant.json`; 100% is the uniform "Battery at one hundred percent." line, no charging variant; `--ref-seconds 17` covers the whole prompt).

The Japanese OBY voice is bundled directly as a read-only built-in pack — no `.zip` import or unzip step:

- the eight clean Japanese variants `v1`–`v4` and `v6`–`v9` → `oby_ja_takes`, "OBY (Japanese · Multi-Take)", in `app/src/main/assets/voice_packs/oby_ja_takes/` (`manifest.json` with `"type": "multi_take"` + `takes[]` labels/`sub` captions; each take lives in `takes/<id>/0.mp3`–`100.mp3`). In the app, the expanded card has a numbered take bar for solo-locking and a per-step dot per take; **Edit Takes** opens the tile-grid take editor where each take can be toggled on/off and auditioned; playback picks a random enabled take, and all takes start enabled.
- the original pre-clean Japanese takes (cloned from references that still contained the trailing AI watermark) are preserved unchanged as the separate built-in multi-take pack `toby_ja_takes`, "Toby (Japanese · Multi-Take)", in `app/src/main/assets/voice_packs/toby_ja_takes/` — same eight take ids/labels and 11 clips each; `oby_ja_takes` only holds the clean rerun.
- the original pre-clean Cross Synthesis English clips are preserved unchanged as `toby_kouhu_en`, "Toby (English · Cross Synthesis)", in `app/src/main/assets/voice_packs/toby_kouhu_en/` (`0.mp3`–`100.mp3`, no charging line); `oby_kouhu_en` only holds the clean rerun.
- The old `v5` take (Japanese lines cloned from the former English sample) was removed: that sample is a separate identity (now MouthBreather) and does not work for Japanese lines.
- The MouthBreather English pack is bundled separately as `mouthbreather_en` in `app/src/main/assets/voice_packs/mouthbreather_en/`.
- `kouhu_pocket_v1` → `oby_kouhu_en`, "OBY (English · Cross Synthesis)", in `app/src/main/assets/voice_packs/oby_kouhu_en/` (`0.mp3`–`100.mp3`, no charging line) — the Cross Synthesis English version of the clean `v7_seg_style3_s12345` voice.

## Generating the Cross Synthesis English clips manually

Kyutai Pocket TTS is an optional **shallow** git submodule at `tools/pocket-tts` (`shallow = true`
in `.gitmodules`, pinned at commit `796abfa`; plain clones leave it empty — fetch with
`git submodule update --init --depth 1 tools/pocket-tts` when needed). The wrapper sets the proxy
(`127.0.0.1:2080`), keeps the venv/Python/uv/temp and the HF model cache inside its git-ignored
`.venv` and `.local/hf`; the first run syncs a CPU-only Python environment. The Pocket TTS weight
repos are gated, so the wrapper needs a Hugging Face token in
`D:\_Utils\_Token\api_key\hugging-face token r.txt` at runtime. Details are in `tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_oby_kouhu_en.ps1          # all levels (0..100)
.\tools\voicegen\generate_oby_kouhu_en.ps1 30       # just one level
```

The script concatenates `ja_0/20/40/60/80/100.mp3` from `Japanese line/v7_seg_style3_s12345/`
into `tools/pocket-tts/.local/work/ref/oby_kouhu_ref.wav` (16.44 s, mono 24 kHz) and clones it
with the default `english` config and seed 12345 into `English line/kouhu_pocket_v1/` (`--ref-seconds 17`).

## Cross Synthesis prompt experiment (raw sample vs v7 concat)

Re-run on 2026-12-21 with clean references. The first run (2026-12-20) was invalid: the original
raw sample included the 1.70 s Chinese AI watermark (and the v7 clips had been cloned from a
watermark-contaminated reference), so its "raw family sounds different" result was confounded.

Four prompt recipes were compared with Kyutai Pocket TTS (`english` config, 2026-10 weights,
seed 12345, all 11 English discharge lines each; 44 clips). Evaluation was automatic: WavLM
x-vector cosine similarity of each recipe's English clips against the bundled baseline's same
11 clips (mean, min–max; same spoken text). No formal listening panel was run.

| Prompt | Source (clean) | Duration | Similarity vs baseline | Result |
|---|---|---|---|---|
| `v7_concat` (baseline) | `Japanese line/v7_seg_style3_s12345` clips `ja_0/20/40/60/80/100` concatenated | 16.44 s | 1.000 (by definition) | Adopted; same recipe/files as bundled `oby_kouhu_en` (`kouhu_pocket_v1`, `--ref-seconds 17`) |
| `raw` | `voice samples/声音样本_oby_口胡日本bo_clean.wav` used directly as the Pocket TTS prompt | 6.30 s | 0.875 (0.823–0.914) | Different timbre from the baseline; not adopted |
| `raw_clean` | Clean joined reference — the 2 real speech segments joined with 0.25 s gaps (`tools/Irodori-TTS/.local/work/ref/oby_ref_clean.wav`) | 5.85 s | 0.907 (0.880–0.932) | Closest of the raw family, still distinct; not adopted |
| `raw_x3` | Clean 0–6.30 s sample repeated 3× (`tools/Irodori-TTS/.local/work/ref/oby_ref_x3.wav`) | 18.90 s | 0.872 (0.821–0.923) | Not adopted |

Conclusion: with the watermark removed, the clean v7 concat prompt remains the adopted recipe for
`oby_kouhu_en`; the raw-prompt family still clones a measurably different English voice
(0.87–0.91 vs baseline), with `raw_clean` the closest of the three. Raw-prompt variants are
experiment-only and were not bundled.

The temporary listening lab (44 clips = 4 recipes × 11 lines + prompt WAVs) lived in the
git-ignored `.tmp/oby_cross_synthesis_lab/` and was cleaned up after review. Raw-prompt variants
can be rendered with `tools/voicegen/pocket_generate_en.py --ref-file <sample> --ref-name <name>
--out-root <dir> --variant <variant>` (`raw_clean` / `raw_x3` reference WAVs are Irodori scratch
files created by `irodori_generate_ja.py` under `tools/Irodori-TTS/.local/work/ref/`).

## Generating the Japanese clips manually

Irodori-TTS is an optional **shallow** git submodule at `tools/Irodori-TTS` (`shallow = true`
in `.gitmodules`, pinned at commit `883a3ae`; plain clones leave it empty — fetch with
`git submodule update --init --depth 1 tools/Irodori-TTS` when needed; only the pinned commit
is downloaded, no upstream history).
The wrapper sets the proxy (`127.0.0.1:2080`), keeps the venv/Python/uv/temp and the ~10 GB
model cache inside its git-ignored `.local` (weights in `.local/hf`) and `.venv`; the first
run syncs a CPU-only Python 3.12 env. Tooling details, including the self-selected external
`microsoft/wavlm-base-plus-sv` similarity scorer, are in `tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_oby_ja.ps1          # all levels (0..100)
.\tools\voicegen\generate_oby_ja.ps1 30       # just one level
```

`irodori_generate_ja.py` rebuilds all reference WAVs from `声音样本_oby_口胡日本bo_clean.wav` on
every run (the clean 0–6.30 s trim must split into exactly 2 speech segments; otherwise it aborts).

The 4.8 GB fp32 model needs ~16 GB RAM for CPU inference (it crashed on this machine when it
had 8 GB; RF 40-step is ≈ 35–50 s/clip once loaded on this Ryzen 5 1600).
