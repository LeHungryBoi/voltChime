# Regal Monarch Voice

AI-generated English voice assets for **"The Regal Monarch"**. The Kyutai Pocket TTS clone is bundled as its own pack, and the four Xiaomi MiMo Studio renders (style prompt V1 / V2 × two line wordings) are bundled together as takes of one multi-take pack.

## The voice

- **Source:** the **"The Regal Monarch"** preset voice from Google AI Studio (`gemini-3.8-flash-tts`). Voice-card description: *"Measured, precise, quietly commanding."* Official sample: <https://www.gstatic.com/aistudio/voices/samples/the-regal-monarch.m4a>.
- **Sample preview lines:** *"We are most pleased you have come. Do send it a little straighter. History is watching."*
- **Character:** a **female, upper-class / ruling-class monarch** — refined and poised, a little **sassy** and a little **stern**. Her "threat" is classy and implied (velvet-gloved, faintly amused, quietly commanding), never brute-force or barbarian; she never needs to raise her voice because she knows she doesn't have to.

## Web pages used (free trials)

| Page | URL | Used for |
|---|---|---|
| Google AI Studio — Text to speech (`gemini-3.8-flash-tts`) | <https://aistudio.google.com/generate-speech?model=gemini-3.8-flash-tts> | Voice card, description, downloadable preview sample ("Explore thousands of voices" needs no API key for previews) |
| Xiaomi MiMo Studio — 语音合成 (`MiMo-V2.5-TTS`) | <https://mimo.mi.com/studio/> | 导演演绎 (director) mode: 风格指令 + 播报文本 with the cloned preset `the-regal-monarch` |
| Xiaomi MiMo Studio — 音色克隆 (`MiMo-V2.5-TTS-VoiceClone`) | <https://mimo.mi.com/studio/#/c> | Clone the sample as preset `the-regal-monarch` (5–30 s, ≤ 10 MB audio, consent checkbox) |
| Xiaomi MiMo Studio — 音色设计 (`MiMo-V2.5-TTS-VoiceDesign`) | <https://mimo.mi.com/studio/> | Text-described voice design (tried earlier; not used for these packs) |

## Voice samples (`voice samples/`)

- `the-regal-monarch_original_voiceSample.m4a` — original AI Studio preview sample (24 kHz mono AAC, ≈ 6.74 s, 59,093 bytes, SHA-256 `4598f3a2…41fe`).
- `the-regal-monarch_xiaomi_transcoded_sample.mp3` — transcoded copy uploaded to MiMo voice cloning (≈ 9.16 s, 439,962 bytes; actually RIFF/WAVE PCM 24 kHz mono data despite the `.mp3` extension).

## Variants and bundled packs (`English line/`)

**Lively = style prompt V1; Flat = style prompt V2.** In-app take labels use `at X%` for the "Battery at … percent." wording and `X%` for the shorter "Battery … percent." wording (no "at").

| Folder | Engine / style prompt | Line wording | Bundled pack / take | In-app take label (`sub`) | Notes |
|---|---|---|---|---|---|
| `pocket_v1/` | Kyutai Pocket TTS (seed 12345) | at X% | `regal_monarch_en` | Regal Monarch (Pocket TTS) | Cloned from the original sample — see below |
| `mimo_v1_with_at/` | MiMo Studio · style prompt **V1 (Lively)** | at X% | `regal_monarch_en_takes` take `v1_at` | Lively · at X% (`V1`) | **Lively (= V1)**; V1 was the better MiMo prompt |
| `mimo_v1_without_at/` | MiMo Studio · style prompt **V1 (Lively)** | X% | `regal_monarch_en_takes` take `v1_no_at` | Lively · X% (`V1`) | Lively (= V1), with audible in-sentence pauses |
| `mimo_v2_with_at/` | MiMo Studio · style prompt **V2 (Flat)** | at X% | `regal_monarch_en_takes` take `v2_at` | Flat · at X% (`V2`) | **Flat (= V2)**; raw render repeats the 100% line (first take kept) |
| `mimo_v2_without_at/` | MiMo Studio · style prompt **V2 (Flat)** | X% | `regal_monarch_en_takes` take `v2_no_at` | Flat · X% (`V2`) | Flat (= V2); 100% has a long internal pause before "percent" |

Every variant is 11 uniform clips (`en_0.mp3`–`en_100.mp3`, plus `variant.json` per folder); 100% uses the normal "one hundred percent" line and there is **no** `charging/` folder. `pocket_v1` is bundled in `app/src/main/assets/voice_packs/regal_monarch_en/`, and the four MiMo variants are bundled as `takes/<take>/0.mp3`–`100.mp3` inside the multi-take pack `app/src/main/assets/voice_packs/regal_monarch_en_takes/` (manifest name "Regal Monarch (English · Multi-Take)"). All clips are 24 kHz mono 128 kbps MP3, two-pass loudnorm-normalized to -16 LUFS. The full prompts live in this document and [`docs/VOICE_PROMPTS.md`](../docs/VOICE_PROMPTS.md).

## English lines tried

Two wordings were rendered with MiMo Studio (both read with normal English sentence periods; MiMo also inserts its own ~0.8–1.2 s pauses between sentences):

Line A — with "at":

```text
Battery at zero percent. Battery at ten percent. Battery at twenty percent. Battery at thirty percent. Battery at forty percent. Battery at fifty percent. Battery at sixty percent. Battery at seventy percent. Battery at eighty percent. Battery at ninety percent. Battery at one hundred percent.
```

Line B — without "at":

```text
Battery zero percent. Battery ten percent. Battery twenty percent. Battery thirty percent. Battery forty percent. Battery fifty percent. Battery sixty percent. Battery seventy percent. Battery eighty percent. Battery ninety percent. Battery one hundred percent.
```

## MiMo Studio style instructions

V1 (Lively) — first prompt (before the character was clarified):

```text
Character: A regal, composed woman — a queenly monarch with a clear, refined, resonant voice and an air of effortless authority.
Scene: A quiet, stately chamber; she is addressing a listener calmly and up close — intimate yet commanding, never needing to raise her voice.
Direction: Measured pace, precise and crisp articulation, every word placed deliberately. Calm, poised, quietly commanding — steady volume, elegant phrasing, subtle weight on key words, natural pauses at the sentence periods. Understated and dignified, never theatrical, never rushed, never sing-song.
```

V2 (Flat) — after the character was clarified (female upper-class monarch; classy, a little sassy and a little stern, velvet-gloved threat — never barbaric):

```text
Character: A regal, upper-class female monarch — a queen accustomed to being obeyed, with a refined, clear, polished voice. Poised and elegant, with a dry, sassy wit and a stern edge: composed, faintly amused, and quietly terrifying in her courtesy.
Scene: A stately court chamber; she speaks up close and unhurried, as though addressing someone who already knows their place. Refined, intimate, never theatrical or loud.
Direction: Measured pace, precise and crisp articulation, every word placed deliberately. Quietly commanding, a little sassy and a little stern — calm, steady volume with a velvet edge of warning, subtle ironic warmth, and crisp weight on key words. She never raises her voice and is never brute-force or barbaric; her authority is effortless, her politeness chilling. Classy and understated, never rushed, never sing-song.
```

In MiMo Studio, **V1 (named Lively) sounded better / more lively**; V2 (named Flat) came out **flatter**. The `regal_monarch_en_takes` multi-take pack keeps all four combinations of prompt (V1 = Lively / V2 = Flat) × line (at X% / X%) as four takes.

## How the MiMo variants were made

1. **Clone:** MiMo Studio → 音色克隆 (`MiMo-V2.5-TTS-VoiceClone`) → upload `voice samples/the-regal-monarch_xiaomi_transcoded_sample.mp3` → tick the consent checkbox → generate; the cloned voice is saved as the preset `the-regal-monarch`.
2. **Render:** 语音合成 (`MiMo-V2.5-TTS`) → **导演演绎** → select the `the-regal-monarch` preset → paste a style instruction (V1 or V2) into 风格指令 and a line into 播报文本 → 生成语音 → download. One render reads all 11 sentences in a single take. The downloads are actually RIFF/WAVE PCM (24 kHz mono) with an `.mp3` filename, and every render ends with a fixed ≈ 1.83 s spoken watermark — *"Content generated by AI"* — which is excluded from every clip.
3. **Raw downloads** kept verbatim in `English line/_renders/`:

   | Raw render file | Variant | Duration |
   |---|---|---|
   | `V1_tts_mimo-v2.5-tts_35830749.mp3` | `mimo_v1_with_at` | 37.32 s |
   | `V1_tts_mimo-v2.5-tts_35830814.mp3` | `mimo_v1_without_at` | 41.96 s |
   | `v2Prompt_tts_mimo-v2.5-tts_35830875.mp3` | `mimo_v2_with_at` | 33.32 s |
   | `V2Prompt_tts_mimo-v2.5-tts_35830789.mp3` | `mimo_v2_without_at` | 38.60 s |

4. **Split & encode:** `python tools/voicegen/split_mimo_regal_monarch.py` cuts each render into its 11 sentences at the recorded speech boundaries (found with `ffmpeg silencedetect -38 dB`, keeping gaps ≥ 0.70 s as sentence breaks; pauses inside a sentence stay in that sentence's clip), pads each clip by 0.08 s at the start and 0.20 s at the end, excludes the AI watermark, applies the same two-pass loudnorm (-16 LUFS) → 24 kHz mono 128 kbps MP3 encoding as the Pocket/xiaomi packs, and writes `en_0.mp3`–`en_100.mp3` + `variant.json` (prompt, line, source render SHA-256, speech segments and clip windows). Copy the chosen `en_<level>.mp3` files into `app/src/main/assets/voice_packs/regal_monarch_en_takes/takes/<take id>/<level>.mp3` and keep the multi-take `manifest.json` take list in sync.
5. **Render quirks kept as-is:**
   - `mimo_v2_with_at` speaks *"Battery at one hundred percent."* twice at the end (25.37–27.28 s and 28.53–30.40 s); the first take is used.
   - `mimo_v2_without_at`'s 100% sentence has a 1.49 s internal pause before *"percent"* (33.26–34.75 s); the 4.36 s clip keeps both halves.
   - `mimo_v1_without_at` is the longest variant because the lively read inserts pauses inside sentences (each clip keeps its sentence's pauses).

## Generating the Pocket TTS clips manually

Kyutai Pocket TTS is an optional **shallow** git submodule at `tools/pocket-tts` (pinned at `796abfa`; fetch with `git submodule update --init --depth 1 tools/pocket-tts`). The wrapper keeps the venv/Python/uv/temp and HF model cache under `tools/pocket-tts/.local` and `.venv`; details are in `tools/voicegen/README.md`.

```powershell
.\tools\voicegen\generate_regal_monarch_en.ps1          # all levels (0..100)
.\tools\voicegen\generate_regal_monarch_en.ps1 30       # just one level
```

The wrapper forwards to `tools/voicegen/pocket_generate_en.py` with the Regal Monarch reference (`--ref-file "voice-material/Regal Monarch voice/voice samples/the-regal-monarch_original_voiceSample.m4a"`, `--ref-name regal_monarch`, `--out-root "voice-material/Regal Monarch voice/English line"`); the default 15 s `--ref-seconds` covers the whole ≈ 6.74 s sample. Each clip is loudnorm-normalized to -16 LUFS and encoded as 24 kHz mono 128 kbps MP3, with seed 12345. The bundled `pocket_v1` variant is `regal_monarch_en` ("Regal Monarch (Pocket TTS)").
