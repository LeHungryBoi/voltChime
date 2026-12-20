# VoltChime

VoltChime is a local-only Android battery announcer: a tiny foreground service passively listens for battery percentage changes and announces every full 10% step (90%, 80%, …, 10%, 100%) with a bundled voice pack, System TTS, or a single custom audio file. The UI is styled as a tactile hardware device with light brushed-aluminum and dark anodized-graphite themes and includes Xiaomi/HyperOS setup shortcuts. All data stays on-device.

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — high-level, current-state description of how each subsystem works.
- [INDEX.md](INDEX.md) — repository file index.
- [docs/VOICE_SCRIPTS.md](docs/VOICE_SCRIPTS.md) — exact spoken lines for every 10% step.
- [docs/VOICE_PROMPTS.md](docs/VOICE_PROMPTS.md) — voice descriptions and style instructions used for the "Chuck" voice experiments (MiMo Studio and Qwen3-TTS).
- [docs/VOICE_PACK_FORMAT.md](docs/VOICE_PACK_FORMAT.md) — custom `.zip` voice pack format.
- [tools/voicegen/README.md](tools/voicegen/README.md) — scripts and notebooks used to generate/evaluate voice packs, the optional shallow Irodori-TTS and Pocket TTS submodules, and the self-selected external WavLM speaker-similarity scorer.

## Voice packs & how they were made

Built-in offline packs live in `app/src/main/assets/voice_packs/` and are read straight from the APK:

| Pack | Language | Source |
|---|---|---|
| `default_en` | English | Clean offline standard lines matching System TTS phrasing (1.5× speed) |
| `default_ja` | Japanese | Clean offline standard lines matching System TTS phrasing (1.5× speed) |
| `chubby_buddy` (憨憨胖哥) | Simplified Chinese | Character voice pack (1.5× speed) |
| `oby_ja` (OBY) | Japanese | Cloned from the OBY reference sample with Irodori-TTS v5; chosen variant `v7_seg_style3_s12345` (WavLM similarity 0.953) |
| `xiaomi_en` (Xiaomi TTS) | English | English battery lines synthesized by a Xiaomi phone's built-in TTS engine (`com.xiaomi.mibrain.speech`, offline `en` voice) via `tools/voicegen/android_tts_helper/` |
| `oby_en` (OBY) | English | Cloned from the English OBY reference sample with Kyutai Pocket TTS; variant `pocket_v1` (100% uses the uniform "Battery at one hundred percent." line; no charging variant) |
| `regal_monarch_en` (Regal Monarch) | English | Cloned from Google AI Studio's "The Regal Monarch" preset voice sample ("Measured, precise, quietly commanding.") with Kyutai Pocket TTS; variant `pocket_v1` (100% uses the uniform "Battery at one hundred percent." line; no charging variant) |

### TTS tools used

- **Xiaomi MiMo TTS — MiMo-V2.5-TTS (MiMo Studio)**: used in natural-language style-instruction mode (plus voice tags) for character voice auditions — the "Chuck" voice (not bundled) — and early OBY voice experiments.
- **Irodori-TTS v5** (`tools/Irodori-TTS`, optional **shallow** Git submodule pinned at `883a3ae`, `shallow = true`; not fetched by plain clones — init with `git submodule update --init --depth 1 tools/Irodori-TTS`): local Japanese voice cloning, used to render the bundled `oby_ja` pack from `OBY voice/voice samples/声音样本_oby_口胡日本bo.mp3`. Settings: RF 40 steps, `cfg_scale_speaker=7`, `[playful, breathy]` + style caption, seed 12345. Variants were ranked with `microsoft/wavlm-base-plus-sv` speaker similarity; full settings and scores are in [OBY voice/Japanese line/README.md](<OBY voice/Japanese line/README.md>), and regeneration scripts are in `tools/voicegen/` (`generate_oby_ja.ps1`).
- **Kyutai Pocket TTS** (`tools/pocket-tts`, optional **shallow** Git submodule pinned at `796abfa`, `shallow = true`; init with `git submodule update --init --depth 1 tools/pocket-tts`): CPU voice-cloning TTS used to render the bundled `oby_en` pack from `OBY voice/voice samples/声音样本_oby_美式猥琐_好恶心lol.mp3` and the bundled `regal_monarch_en` pack from `Regal Monarch voice/voice samples/the-regal-monarch.m4a` (Google AI Studio "The Regal Monarch" sample, described as "Measured, precise, quietly commanding."). Default English config (`english`, same weights as `english_2026-10`) pins the HF weights snapshot `kyutai/pocket-tts/languages/english/model.safetensors@db04f0e`; regenerate with `tools/voicegen/generate_oby_en.ps1` / `tools/voicegen/generate_regal_monarch_en.ps1`.
- **Speaker-similarity evaluation — `microsoft/wavlm-base-plus-sv`** (external Microsoft WavLM Base+ speaker-verification model from Hugging Face, self-selected as a ranking aid — **not part of Irodori-TTS**): 512-d x-vector cosine similarity vs the reference sample, run by `tools/voicegen/speaker_score.py`; weights cache at `tools/Irodori-TTS/.local/hf/hub/models--microsoft--wavlm-base-plus-sv` (~772 MB, git-ignored, safe to delete). Provenance, commands and caveats: [tools/voicegen/README.md](tools/voicegen/README.md).
- **Qwen3-TTS** (`Qwen3-TTS-12Hz-1.7B-VoiceDesign` → `Qwen3-TTS-12Hz-1.7B-Base`): the Google Colab notebook [tools/voicegen/chuck_voicegen_colab.ipynb](tools/voicegen/chuck_voicegen_colab.ipynb) designs the "Chuck" voice from a text description, then clones it for English/Japanese clips (`chuck_en` / `chuck_ja`, not currently bundled).
- **Xiaomi phone built-in TTS** (`com.xiaomi.mibrain.speech`): the tiny debug-only helper app in [tools/voicegen/android_tts_helper/](tools/voicegen/android_tts_helper/) calls `TextToSpeech.synthesizeToFile` on a Xiaomi phone to render the English lines for `xiaomi_en`, then ffmpeg normalizes loudness and encodes MP3.

### Also interesting (not used yet)

- **Xiaomi OmniVoice** — open-source omnilingual zero-shot TTS by Xiaomi AI Lab's Next-gen Kaldi team, supporting voice clone and voice design across 600+ languages: [k2-fsa/OmniVoice](https://github.com/k2-fsa/OmniVoice).
- **Voice Studio** — community voice-studio front ends built on Xiaomi MiMo TTS on GitHub, e.g. [MiMo TTS Studio](https://github.com/binggan23/mimo-tts-studio) (MiMo-V2.5-TTS presets, voice design and cloning) and [VoiceCanvas](https://github.com/Cloud-Cmr/voicecanvas).

> Generation details for the older `default_en`, `default_ja`, and `chubby_buddy` bundles were not recorded in this repository.
