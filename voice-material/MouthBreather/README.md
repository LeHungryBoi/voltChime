# MouthBreather Voice

English-speaking voice assets for the **MouthBreather** identity. MouthBreather is a separate voice identity from OBY (who is Japanese-only) — the reference sample was previously mislabeled under `voice-material/OBY voice/` and is not used for OBY Japanese lines.

## Voice samples (`voice samples/`)

- `声音样本_mouthbreather_美式猥琐_好恶心lol.mp3` — original English-speaking reference sample (no transcript notes). Formerly stored as `voice-material/OBY voice/voice samples/声音样本_oby_美式猥琐_好恶心lol.mp3`. Note: the 59.08 s upload ends with a 1.70 s Chinese "此内容由 AI 生成" watermark (57.13–58.82 s). The bundled Pocket TTS clone only uses the first 15 s (`reference_seconds: 15`), so `mouthbreather_en` is clean; trim the sample before raising `--ref-seconds` past ~55 s.

## English clips (`English line/`)

- `pocket_v1/` — Kyutai Pocket TTS clone of the MouthBreather sample (`en_0.mp3`–`en_100.mp3`, `variant.json`; 15 s reference prompt, seed 12345; 100% is the uniform "Battery at one hundred percent." line, no charging variant).
- Loose audition `.mp3` files in this folder are older experimental English line renders.

The chosen variant `pocket_v1` is bundled directly as the read-only built-in pack `mouthbreather_en` ("MouthBreather") in `app/src/main/assets/voice_packs/mouthbreather_en/` (`0.mp3`–`100.mp3`, no `charging/` folder) — no `.zip` import or unzip step. Devices that previously selected the old `oby_en` pack id are migrated to `mouthbreather_en` on load.

## Generating the English clips manually

Kyutai Pocket TTS is an optional **shallow** git submodule at `tools/pocket-tts` (`shallow = true` in `.gitmodules`, pinned at commit `796abfa`; plain clones leave it empty — fetch with `git submodule update --init --depth 1 tools/pocket-tts` when needed). The wrapper sets the proxy (`127.0.0.1:2080`), keeps the venv/Python/uv/temp and the HF model cache inside its git-ignored `.local/hf` and `.venv`; the first run syncs a CPU-only Python environment. The default `english` config pins the `kyutai/pocket-tts` weights snapshot `languages/english/model.safetensors@db04f0e` (same weights as `english_2026-10`). Details are in `tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_mouthbreather_en.ps1          # all levels (0..100)
.\tools\voicegen\generate_mouthbreather_en.ps1 30       # just one level
```

The script defaults to this folder's sample and output root; `--variant`, `--seed`, `--ref-seconds` etc. are forwarded to `tools/voicegen/pocket_generate_en.py`.
