# OBY Voice — work in progress

Hand-curated AI-generated voice lines for the OBY voice pack. **Ongoing: some parts are done, more work remains.**

OBY is a Japanese-speaking voice identity. The English-speaking sample formerly stored here is a separate identity (MouthBreather) and now lives in `voice-material/MouthBreather/`.

- `voice samples/` — reference sample `声音样本_oby_口胡日本bo.mp3` for Japanese cloning (gibberish speech, but the timbre is wanted); `oby_口胡日本bo` is its plain-text transcript/notes.
- `Japanese line/` — Japanese clips cloned from the sample above with Irodori-TTS, using the current Japanese line format (`バッテリー残量<kana number>パーセント`, see `docs/VOICE_SCRIPTS.md`). Eight full 11-clip variants plus auditions are generated — see `Japanese line/README.md` for settings, WavLM similarity scores and pitch; best is `v7_seg_style3_s12345`.
- `English line/` — Cross Synthesis English clips: `kouhu_pocket_v1/` is the English version of the OBY Japanese v7 voice, cloned with Kyutai Pocket TTS from a 15.56 s prompt built by concatenating `Japanese line/v7_seg_style3_s12345/ja_0/20/40/60/80/100.mp3` (`en_0.mp3`–`en_100.mp3`, `variant.json`; 100% is the uniform "Battery at one hundred percent." line, no charging variant).

The Japanese OBY voice is bundled directly as a read-only built-in pack — no `.zip` import or unzip step:

- the eight Japanese variants `v1`–`v4` and `v6`–`v9` → `oby_ja_takes`, "OBY (Japanese · Multi-Take)", in `app/src/main/assets/voice_packs/oby_ja_takes/` (`manifest.json` with `"type": "multi_take"` + `takes[]` labels/`sub` captions; each take lives in `takes/<id>/0.mp3`–`100.mp3`). The best variant `v7_seg_style3_s12345` is take `v7`. In the app, the expanded card has a numbered take bar for solo-locking and a per-step dot per take; **Edit Takes** opens the tile-grid take editor where each take can be toggled on/off and auditioned; playback picks a random enabled take, and all takes start enabled.
- The old `v5` take (Japanese lines cloned from the former English sample) was removed: that sample is a separate identity (now MouthBreather) and does not work for Japanese lines.
- The MouthBreather English pack is bundled separately as `mouthbreather_en` in `app/src/main/assets/voice_packs/mouthbreather_en/`.
- `kouhu_pocket_v1` → `oby_kouhu_en`, "OBY (English · Cross Synthesis)", in `app/src/main/assets/voice_packs/oby_kouhu_en/` (`0.mp3`–`100.mp3`, no charging line) — the Cross Synthesis English version of the `v7_seg_style3_s12345` voice.

## Generating the Cross Synthesis English clips manually

Kyutai Pocket TTS is an optional **shallow** git submodule at `tools/pocket-tts` (`shallow = true`
in `.gitmodules`, pinned at commit `796abfa`; plain clones leave it empty — fetch with
`git submodule update --init --depth 1 tools/pocket-tts` when needed). The wrapper sets the proxy
(`127.0.0.1:2080`), keeps the venv/Python/uv/temp and the HF model cache inside its git-ignored
`.local/hf` and `.venv`; the first run syncs a CPU-only Python environment. Details are in
`tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_oby_kouhu_en.ps1          # all levels (0..100)
.\tools\voicegen\generate_oby_kouhu_en.ps1 30       # just one level
```

The script concatenates `ja_0/20/40/60/80/100.mp3` from `Japanese line/v7_seg_style3_s12345/`
into `tools/pocket-tts/.local/work/ref/oby_kouhu_ref.wav` (15.56 s, mono 24 kHz) and clones it
with the default `english` config and seed 12345 into `English line/kouhu_pocket_v1/`.

## Cross Synthesis prompt experiment (raw sample vs v7 concat)

Four prompt recipes were compared for Cross Synthesis English synthesis with Kyutai Pocket TTS
(`english` config, 2026-10 weights, seed 12345, all 11 English discharge lines each; manual
listening only — no WavLM or automatic similarity scoring):

| Prompt | Source | Duration | Listening result |
|---|---|---|---|
| `v7_concat` (baseline) | `Japanese line/v7_seg_style3_s12345` clips `ja_0/20/40/60/80/100` concatenated | 15.56 s | **Best**; identical recipe/files to the bundled `oby_kouhu_en` (`kouhu_pocket_v1`) |
| `raw` | Original `voice samples/声音样本_oby_口胡日本bo.mp3` used directly as the Pocket TTS prompt | 9.64 s | Noticeably different voice/timbre from the baseline; not adopted |
| `raw_clean` | Raw sample with long silences trimmed and its 3 speech segments joined by 0.25 s gaps (`tools/Irodori-TTS/.local/work/ref/oby_ref_clean.wav`) | 7.82 s | Same raw family; sounds dissimilar to the baseline; not adopted |
| `raw_x3` | Raw sample repeated 3× (`tools/Irodori-TTS/.local/work/ref/oby_ref_x3.wav`) | 28.92 s | Same raw family; not better; not adopted |

Conclusion: the original raw Japanese gibberish sample has a different delivery/prosody, and
Pocket TTS clones a clearly different English voice from it; repeating or cleaning the raw prompt
did not close the gap. The clean, consistent v7 concat prompt remains the best prompt source and
stays the recipe for the bundled `oby_kouhu_en`; the raw-prompt family was experiment-only.

The temporary listening lab (44 clips, prompt WAVs, HTML page, generator scripts) lives in the
git-ignored `.tmp/oby_cross_synthesis_lab/` and is not committed. Raw-prompt variants can be rendered
with `tools/voicegen/pocket_generate_en.py --ref-file <sample> --ref-name <name> --out-root <dir>
--variant <variant>` (`raw_clean` / `raw_x3` reference WAVs are Irodori scratch files created by
`irodori_generate_ja.py` under `tools/Irodori-TTS/.local/work/ref/`).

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

The 4.8 GB fp32 model needs ~16 GB RAM for CPU inference (it crashed on this machine when it
had 8 GB; RF 40-step is ≈ 42 s/clip once loaded).
