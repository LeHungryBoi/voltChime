# Voice generation & evaluation tooling

Scripts and notes used to generate and rank the voice clip variants under `OBY voice/` and `Regal Monarch voice/` and to experiment with character voices. None of this runs in the Android app; it is not bundled in the APK.

## Contents

| File | Purpose |
|---|---|
| `irodori.ps1` | Wrapper that runs commands inside the Irodori-TTS submodule's CPU venv with its env/cache kept under `tools/Irodori-TTS/.local`. |
| `generate_oby_ja.ps1` | Manual entry point forwarding arguments to `irodori_generate_ja.py` (renders all levels by default). |
| `irodori_generate_ja.py` | Clones the OBY voice samples (`--ref ja\|clean\|segs\|ja_x3\|en`, delivery tags, style captions, seeds, RF/MF) and writes `OBY voice/Japanese line/<variant>/ja_<level>.mp3` + `variant.json`. |
| `pocket.ps1` | Wrapper that runs commands inside the Pocket TTS submodule's CPU venv with its env/cache kept under `tools/pocket-tts/.local`. |
| `generate_oby_en.ps1` | Manual entry point forwarding arguments to `pocket_generate_en.py` for the OBY English sample (renders all levels 0–100 by default). |
| `generate_regal_monarch_en.ps1` | Manual entry point forwarding arguments to `pocket_generate_en.py` for the Regal Monarch sample (`Regal Monarch voice/voice samples/the-regal-monarch.m4a`), writing to `Regal Monarch voice/English line/<variant>/`. |
| `pocket_generate_en.py` | Clones an English voice sample with Kyutai Pocket TTS and writes `<out-root>/<variant>/en_<level>.mp3` + `variant.json` (uniform lines, no charging variant). Defaults to the OBY English sample / `OBY voice/English line`; `--ref-file`, `--ref-name`, `--out-root`, `--prefix` clone another sample. |
| `package_voice_pack.py` | Optional builder of a custom importable `.zip` voice pack from a variant folder. The bundled OBY pack is a built-in APK asset, not a zip. |
| `speaker_score.py` | Optional speaker-similarity scoring of variants with the external WavLM model described below. |
| `chuck_voicegen_colab.ipynb` | Google Colab notebook for Qwen3-TTS VoiceDesign → VoiceClone ("Chuck" voice experiments, not bundled). |
| `android_tts_helper/` | Tiny debug-only Android app (~150 lines Java, ~825 KB APK, no AndroidX) that borrows a phone's built-in TTS engine (e.g. Xiaomi `com.xiaomi.mibrain.speech`) to synthesize the 12 English lines (`0`–`100` + `100_charging`) into WAVs for `adb pull`. Used to build the bundled `xiaomi_en` pack. |

## Android TTS export helper (`android_tts_helper/`)

Synthesizes the English lines from [docs/VOICE_SCRIPTS.md](../../docs/VOICE_SCRIPTS.md) with whichever TTS engine is the device's default (Xiaomi phones ship `com.xiaomi.mibrain.speech` with an offline `en` voice). It uses only framework `TextToSpeech.synthesizeToFile` and enumerates the engine's voices in `log.txt`; it is never part of the VoltChime APK.

```powershell
# 1. Ensure a debug keystore exists at the repo root (same one CI generates, git-ignored)
keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey `
  -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

# 2. Build & install on the connected TTS phone, run once (auto-synthesizes then finishes)
cd tools\voicegen\android_tts_helper
gradle assembleDebug
adb install -r build\outputs\apk\debug\ttshelper-debug.apk
adb shell am start -n gay.fatty.ttshelper/.MainActivity
adb pull /sdcard/Android/data/gay.fatty.ttshelper/files/out out_wav

# 3. Uninstall helper and remove its output from the phone
adb uninstall gay.fatty.ttshelper
```

Outputs are 16 kHz mono PCM WAVs named `0.wav`…`100.wav` and `100_charging.wav` plus `log.txt`. They are post-processed with ffmpeg (two-pass `loudnorm=I=-16:TP=-1.5:LRA=11`) into 24 kHz mono 128 kbps MP3s and placed in `app/src/main/assets/voice_packs/xiaomi_en/` (`charging/100.mp3` for the full-charge line).

## Irodori-TTS submodule — shallow and optional

`tools/Irodori-TTS/` is a **Git submodule** of [Aratako/Irodori-TTS](https://github.com/Aratako/Irodori-TTS), pinned at commit `883a3ae` (v5), declared in `.gitmodules` with `shallow = true`.

- **Optional**: a plain `git clone` does not fetch submodule content (the directory is left empty). The Android app build and CI do not need it.
- Fetch it when you need synthesis or scoring: `git submodule update --init --depth 1 tools/Irodori-TTS`.
- **Shallow**: only the pinned commit is fetched (one commit of history, no parents). This keeps the tooling checkout small/fast; you cannot browse upstream history or check out other commits in it without unshallowing (`git fetch --unshallow` or a deeper `--depth`). Use a regular (non-shallow) clone if you intend to work on Irodori itself; for using it as a tool, shallow is sufficient.
- All local state stays inside git-ignored paths in the submodule: `tools/Irodori-TTS/.venv/` (CPU Python 3.12 env) and `tools/Irodori-TTS/.local/` (uv/python/temp caches, HF model cache at `.local/hf`, scratch work at `.local/work/`). Nothing there is committed.
- `irodori.ps1` sets the local proxy `http://127.0.0.1:2080`, `HF_HUB_DISABLE_XET=1`, keeps `HF_HOME` at `.local/hf`, and reads an optional Hugging Face token from an external local file at runtime; no token is stored in the repo.
- CPU inference with the fp32 4.8 GB RF model wants roughly 16 GB RAM (it crashed at 8 GB); load takes ~1 min and RF 40-step generation is ~42 s per clip.

### Model cache in `.local/hf/hub`

Downloaded on demand by the wrapper's scripts; safe to delete (they are re-downloaded when needed).

| Model | Size | Used for |
|---|---|---|
| `Aratako/Irodori-TTS-v5-Small` | 4,534 MB | RF (40-step) synthesis used for the selected OBY clips |
| `Aratako/Irodori-TTS-v5-Small-MF` | 4,562 MB | MeanFlow 4-step experiments (not selected) |
| `Aratako/Semantic-DACVAE-Japanese-32dim` | 410 MB | Irodori audio codec |
| `sony/silentcipher` | 67 MB | Irodori watermarking |
| `microsoft/wavlm-base-plus-sv` | 772 MB | Speaker-similarity scorer only (not required for synthesis) |

## Speaker-similarity scorer (self-selected external model)

The similarity scores quoted in the OBY docs come from **`microsoft/wavlm-base-plus-sv`** — Microsoft's WavLM Base+ speaker-verification model (XVector head) — fetched from Hugging Face. It is **not part of Irodori-TTS** and was chosen here as an objective ranking aid, not as an official dependency.

- **Install / runtime**: no extra packages were added; `speaker_score.py` uses `transformers`, `torch`, `torchaudio` and `soundfile` already present in the Irodori CPU venv. The model weights are cached under `tools/Irodori-TTS/.local/hf/hub/models--microsoft--wavlm-base-plus-sv` (~772 MB).
- **What it does**: decodes each clip, mixes to mono, resamples to 16 kHz, computes a 512-d x-vector embedding, and reports the cosine similarity against the reference matching its variant folder (`*enref*` variants use the English sample, all others the Japanese sample). Pitch stats were read separately.
- **References**: 16 kHz mono wavs under `.local/work/ref/` (`oby_ref.wav` from `OBY voice/voice samples/声音样本_oby_口胡日本bo.mp3`, `sleazy_ref.wav` from the English sample, plus processed `oby_ref_clean.wav` / `oby_ref_seg*.wav` / `oby_ref_x3.wav`). These are untracked local scratch files; pass alternatives with `--ref-oby` / `--ref-sleazy`.
- **Run** (from repo root; the wrapper's working directory is `tools/Irodori-TTS`):

```powershell
.\tools\voicegen\irodori.ps1 "..\..\tools\voicegen\speaker_score.py"
```

  Other flags: `--root <variants dir>`, `--out <scores.json>`, `--model <hf id>`. Results are written to untracked `.local/work/scores_*.json`; the numbers are summarized in `OBY voice/Japanese line/README.md`.
- **Caveats**: WavLM similarity is compressed (the two different reference samples already score 0.786 cosine against each other), so ±0.02 is roughly noise. Treat it as a relative ranking signal alongside pitch measurements, not as ground truth — no clips were auditioned by ear during selection.

## Pocket TTS submodule — shallow and optional

`tools/pocket-tts/` is a **Git submodule** of [kyutai-labs/pocket-tts](https://github.com/kyutai-labs/pocket-tts), pinned at commit `796abfa`, declared in `.gitmodules` with `shallow = true`.

- **Optional**: a plain `git clone` does not fetch submodule content. Fetch when you need synthesis: `git submodule update --init --depth 1 tools/pocket-tts`.
- **Shallow**: only the pinned commit is fetched; use a regular clone to work on Pocket TTS itself.
- All local state stays inside git-ignored paths in the submodule: `tools/pocket-tts/.venv/` (CPU Python 3.10 env) and `tools/pocket-tts/.local/` (uv/python/temp caches, HF model cache at `.local/hf`, scratch work at `.local/work/`).
- `pocket.ps1` sets the local proxy `http://127.0.0.1:2080`, `HF_HUB_DISABLE_XET=1`, keeps `HF_HOME` at `.local/hf`, reads the optional Hugging Face token from an external local file at runtime, and syncs the env with `uv sync --no-dev --extra audio` on first run.
- The default `english` config (`pocket_tts/config/english.yaml`, identical weights to `english_2026-10`) pins the HF weights snapshot `hf://kyutai/pocket-tts/languages/english/model.safetensors@db04f0e653473e5c7333c69686ac92b7460b0c1d` — the 2026-10 English snapshot (not the older 2026-04/2026-01 ones). No `--config` override is needed as long as the submodule stays pinned at `796abfa`.
- Voice cloning needs no extra controls: `pocket_generate_en.py` converts the first `--ref-seconds` (default 15 s) of the reference sample to a 24 kHz mono 16-bit WAV under `.local/work/ref/` (default: the English OBY sample as `sleazy_pocket_ref_15s.wav`; other samples via `--ref-file`/`--ref-name`), reuses one loaded model and voice state for all lines, then loudnorm-encodes each clip to 24 kHz mono 128 kbps MP3 (WAV masters in `.local/work/wav_masters/<variant>/`, or `<ref-name>_<variant>/` for non-OBY references). Only the 11 uniform levels `0`–`100` are rendered (100% is "Battery at one hundred percent."; no charging variant).
- `generate_regal_monarch_en.ps1` uses the same script for the bundled `regal_monarch_en` pack, cloning Google AI Studio's "The Regal Monarch" sample (`Regal Monarch voice/voice samples/the-regal-monarch.m4a`, ≈ 6.74 s, so the default 15 s prompt covers the whole sample) into `Regal Monarch voice/English line/pocket_v1/` (variant `pocket_v1`, seed 12345). Details: `Regal Monarch voice/README.md`.
