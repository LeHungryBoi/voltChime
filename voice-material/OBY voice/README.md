# OBY Voice — work in progress

Hand-curated AI-generated voice lines for the OBY voice pack. **Ongoing: some parts are done, more work remains.**

- `voice samples/` — reference samples. `声音样本_oby_口胡日本bo.mp3` is the Japanese reference for cloning (gibberish speech, but the timbre is wanted); `oby_口胡日本bo` is its plain-text transcript/notes. `声音样本_oby_美式猥琐_好恶心lol.mp3` is the English-speaking reference (no notes file).
- `English line/` — English clips. Variants cloned from the English sample with Kyutai Pocket TTS (`pocket_v1/`: `en_0.mp3`–`en_100.mp3`, `variant.json`; 100% is the uniform "Battery at one hundred percent." line, no charging variant) plus older loose audition takes.
- `Japanese line/` — Japanese clips cloned from the sample above with Irodori-TTS, using the current Japanese line format (`バッテリー残量<kana number>パーセント`, see `docs/VOICE_SCRIPTS.md`). Nine full 11-clip variants plus auditions are generated — see `Japanese line/README.md` for settings, WavLM similarity scores and pitch; best is `v7_seg_style3_s12345`.

The Japanese and English OBY voices are bundled directly as read-only built-in packs — no `.zip` import or unzip step:

- all nine Japanese variants `v1`–`v9` → `oby_ja_takes`, "OBY (Japanese · Multi-Take)", in `app/src/main/assets/voice_packs/oby_ja_takes/` (`manifest.json` with `"type": "multi_take"` + `takes[]` labels/`sub` captions; each take lives in `takes/<id>/0.mp3`–`100.mp3`). The best variant `v7_seg_style3_s12345` is take `v7`. In the app, the expanded card has a numbered take bar for solo-locking and a per-step dot per take; **Edit Takes** opens the tile-grid take editor where each take can be toggled on/off and auditioned; playback picks a random enabled take, and all takes start enabled.
- `pocket_v1` → `oby_en`, "OBY (English)", in `app/src/main/assets/voice_packs/oby_en/` (`0.mp3`–`100.mp3`, no charging line).

## Generating the English clips manually

Kyutai Pocket TTS is an optional **shallow** git submodule at `tools/pocket-tts` (`shallow = true`
in `.gitmodules`, pinned at commit `796abfa`; plain clones leave it empty — fetch with
`git submodule update --init --depth 1 tools/pocket-tts` when needed). The wrapper sets the proxy
(`127.0.0.1:2080`), keeps the venv/Python/uv/temp and the HF model cache inside its git-ignored
`.local/hf` and `.venv`; the first run syncs a CPU-only Python environment. The default `english`
config pins the `kyutai/pocket-tts` weights snapshot `languages/english/model.safetensors@db04f0e`
(same weights as `english_2026-10`). Details are in `tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_oby_en.ps1          # all levels (0..100)
.\tools\voicegen\generate_oby_en.ps1 30       # just one level
```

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
