# Regal Monarch Voice

AI-generated English voice asset for the built-in `regal_monarch_en` pack ("Regal Monarch (English)").

- `voice samples/the-regal-monarch.m4a` — reference sample of **"The Regal Monarch"**, a preset voice from Google AI Studio (`gemini-3.8-flash-tts`). The AI Studio voice card describes it as: *"Measured, precise, quietly commanding."* Downloaded from `https://www.gstatic.com/aistudio/voices/samples/the-regal-monarch.m4a` (24 kHz mono AAC, ≈ 6.74 s).
- `English line/` — English clips cloned from the sample with Kyutai Pocket TTS. `pocket_v1/` holds `en_0.mp3`–`en_100.mp3` and `variant.json`; 100% uses the uniform "Battery at one hundred percent." line (no charging variant). The bundled variant is copied to `app/src/main/assets/voice_packs/regal_monarch_en/` (`0.mp3`–`100.mp3`, no `charging/` folder).

## Generating the clips manually

Kyutai Pocket TTS is an optional **shallow** git submodule at `tools/pocket-tts` (pinned at `796abfa`; fetch with `git submodule update --init --depth 1 tools/pocket-tts`). The wrapper keeps the venv/Python/uv/temp and HF model cache under `tools/pocket-tts/.local` and `.venv`; details are in `tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_regal_monarch_en.ps1          # all levels (0..100)
.\tools\voicegen\generate_regal_monarch_en.ps1 30       # just one level
```

The wrapper forwards to `tools/voicegen/pocket_generate_en.py` with the Regal Monarch reference (`--ref-file`, `--ref-name regal_monarch`, `--out-root "Regal Monarch voice/English line"`); the default 15 s `--ref-seconds` covers the whole ≈ 6.74 s sample. Each clip is loudnorm-normalized to -16 LUFS and encoded as 24 kHz mono 128 kbps MP3, with seed 12345.
