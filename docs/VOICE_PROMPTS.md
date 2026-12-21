# Voice Design Prompts & Style Instructions

Exact voice descriptions, MiMo Studio style instructions, and voice-design prompts
used for the "Chuck" character-voice experiments and the bundled Regal Monarch
variants. The full prompts are documented here; the in-app manifests carry only a
short version note. The Chuck voice is **not bundled** in any released pack — it is
kept here for reproducibility; the Regal Monarch MiMo variants are bundled (see
section 5 and `voice-material/Regal Monarch voice/README.md`).

## 1. Original voice brief

Verbatim spoken brief:

> Um, like a raspy, breathy, chubby boy kind of voice. You know, like a kid
> called Chuck if he was in a movie. It's very specific, which is why I was,
> I was wondering.

Cleaned one-liner:

```text
A raspy, breathy, chubby boy's voice — like a kid named Chuck from a movie.
```

Japanese translation of the one-liner:

```text
かすれ声で息混じりの、ふっくらした男の子の声——映画に出てくるチャックという名の少年のような声。
```

## 2. MiMo Studio (MiMo-V2.5-TTS, natural-language control mode)

Inputs: 风格指令 (style instruction) + 播报文本 (narration text), optionally
with the `cute boy jp` preset tag. The narration lines are the normal battery
lines from [`VOICE_SCRIPTS.md`](VOICE_SCRIPTS.md). Notes: `<pause>` is not
interpreted by MiMo (avoid it); the `cute boy jp` preset alone biases toward a
generic cute/anime boy, so the style instruction carries the Chuck character.

### 2.1 Chinese style instruction (v1)

```text
角色：一个十岁左右、胖乎乎的小男孩 Chuck，圆脸、身材敦实；嗓音沙哑、带明显的气息声，略微粗糙有颗粒感，带一点鼻音，声音憨厚、有肉感。
场景：像家庭电影里调皮的小男孩随口说话，生活化、近距离，不要播音腔。
指导：口语化，语速中等偏快，吐字清楚，带一点俏皮、得意的语气；保持沙哑和气息感，但不要嘶哑到听不清，不要压成成年男人或老人的声音，不要过度卖萌、不要夹子音。
```

### 2.2 English style instruction (v1)

```text
Character: Chuck, a chubby boy around ten years old with a round face and stocky build. His voice is raspy and breathy, slightly rough and gravelly, with a touch of nasal resonance — warm, thick, and earthy.
Scene: Like a mischievous kid in a family movie talking casually up close, natural and conversational, not announcer-like.
Direction: Casual delivery, medium-fast pace, clear articulation, a bit cheeky and pleased with himself. Keep the rasp and breathiness, but don't make it so hoarse that it's hard to understand, don't push it down into an adult man's or old man's voice, and don't make it overly cute or anime-like.
```

### 2.3 English style instruction (v2 — airier, breathier, raspier, slightly lower, a little like Hartman, clearer pronunciation)

```text
Character: Chuck, a chubby boy around ten years old with a round face and stocky build. His voice is raspy and breathy, slightly airy with a soft edge of air behind the words, a little more gravelly than before, and slightly lower in pitch, with a touch of nasal resonance — warm, thick, and earthy, with a hint of Hartman in the tone.
Scene: Like a mischievous kid in a family movie talking casually up close, natural and conversational, not announcer-like.
Direction: Casual delivery, medium-fast pace, pronunciation slightly clearer than before — crisp enough to understand every word without sounding over-enunciated or announcer-like. Keep the rasp, breathiness and airiness, but don't make it so hoarse that it's hard to understand, don't push it down into an adult man's or old man's voice, and don't make it overly cute or anime-like.
```

### 2.4 Updated one-liner

```text
A raspy, breathy, slightly airy chubby boy's voice — a little more gravelly and slightly lower, a bit like Hartman, like a kid named Chuck from a movie, with clear pronunciation.
```

## 3. Qwen3-TTS VoiceDesign (Colab notebook)

Used in [`tools/voicegen/chuck_voicegen_colab.ipynb`](../tools/voicegen/chuck_voicegen_colab.ipynb)
(VoiceDesign → VoiceClone; produces `chuck_en` / `chuck_ja` zips, not bundled).

Base instruction (`CHUCK_INSTRUCT`):

```text
A raspy, breathy, chubby young boy's voice, around 9 to 11 years old. Slightly hoarse and gravelly with a soft breathy edge, a bit nasal, with the round, muffled resonance of chubby cheeks. Playful, cheeky and mischievous like a scruffy kid from a family movie. Casual, natural delivery, warm and lively, clear pronunciation.
```

Audition variants appended to the base instruction:

- **Raspier:** `Make the voice raspier and more gravelly, with a rough, scratchy throat.`
- **Breathier:** `Make the voice softer and breathier, with audible breath behind the words.`

Reference audition line: `Hey, it's Chuck! Battery's at eighty percent. Not bad, huh?`

## 4. Outcome

- MiMo Studio was used for voice auditions/experiments only — no Chuck clips are bundled.
- The Qwen notebook designs and clones the voice for `chuck_en` / `chuck_ja` packs, which are not currently bundled.
- The bundled OBY Japanese multi-take pack (`oby_ja_takes`) is a separate Irodori-TTS clone of the clean OBY reference sample (`声音样本_oby_口胡日本bo_clean.wav`, 0–6.30 s, AI watermark trimmed) — see
  [`tools/voicegen/README.md`](../tools/voicegen/README.md) and
  [`voice-material/OBY voice/Japanese line/README.md`](../voice-material/OBY%20voice/Japanese%20line/README.md).
  Its Cross Synthesis English version (`oby_kouhu_en`, "OBY (English · Cross Synthesis)") is a Kyutai Pocket TTS clone of six clean v7 Japanese clips (`ja_0/20/40/60/80/100`) speaking the standard English lines — no text-design prompt.
- The original pre-clean OBY Japanese takes and their Cross Synthesis English renders are preserved unchanged as the separate built-in packs `toby_ja_takes` ("Toby (Japanese · Multi-Take)") and `toby_kouhu_en` ("Toby (English · Cross Synthesis)") — see [`voice-material/OBY voice/README.md`](../voice-material/OBY%20voice/README.md).
- The bundled MouthBreather English pack (`mouthbreather_en`) is a direct Pocket TTS clone of its own reference sample (a separate identity from OBY, no text-design prompt) — see
  [`voice-material/MouthBreather/README.md`](../voice-material/MouthBreather/README.md).

## 5. Regal Monarch (Google AI Studio preset → Xiaomi MiMo Studio)

**Voice source:** the **"The Regal Monarch"** preset in Google AI Studio
(`gemini-3.8-flash-tts`), whose voice card describes it as *"Measured, precise,
quietly commanding."* Preview page (free in the browser):
<https://aistudio.google.com/generate-speech?model=gemini-3.8-flash-tts>; sample:
<https://www.gstatic.com/aistudio/voices/samples/the-regal-monarch.m4a>. Sample
preview lines: *"We are most pleased you have come. Do send it a little straighter.
History is watching."* The character is a **female, upper-class / ruling-class
monarch** — refined and poised, a little **sassy** and a little **stern**; her
authority is classy and velvet-gloved, never brute-force or barbaric.

**How it was rendered:** Xiaomi MiMo Studio free trial (<https://mimo.mi.com/studio/>)
— the sample was cloned in 音色克隆 (`MiMo-V2.5-TTS-VoiceClone`, saved as preset
`the-regal-monarch`), then rendered in 语音合成 → 导演演绎 (`MiMo-V2.5-TTS`) with a
风格指令 (style instruction) and 播报文本 (line text). Four renders were kept:
style prompt V1 or V2 × the two line wordings below.

### 5.1 Style instruction V1 — in-app name **Lively** (first prompt; worked better in MiMo)

```text
Character: A regal, composed woman — a queenly monarch with a clear, refined, resonant voice and an air of effortless authority.
Scene: A quiet, stately chamber; she is addressing a listener calmly and up close — intimate yet commanding, never needing to raise her voice.
Direction: Measured pace, precise and crisp articulation, every word placed deliberately. Calm, poised, quietly commanding — steady volume, elegant phrasing, subtle weight on key words, natural pauses at the sentence periods. Understated and dignified, never theatrical, never rushed, never sing-song.
```

### 5.2 Style instruction V2 — in-app name **Flat** (after the character clarification; flatter)

```text
Character: A regal, upper-class female monarch — a queen accustomed to being obeyed, with a refined, clear, polished voice. Poised and elegant, with a dry, sassy wit and a stern edge: composed, faintly amused, and quietly terrifying in her courtesy.
Scene: A stately court chamber; she speaks up close and unhurried, as though addressing someone who already knows their place. Refined, intimate, never theatrical or loud.
Direction: Measured pace, precise and crisp articulation, every word placed deliberately. Quietly commanding, a little sassy and a little stern — calm, steady volume with a velvet edge of warning, subtle ironic warmth, and crisp weight on key words. She never raises her voice and is never brute-force or barbaric; her authority is effortless, her politeness chilling. Classy and understated, never rushed, never sing-song.
```

### 5.3 English line wordings tried

With "at":

```text
Battery at zero percent. Battery at ten percent. Battery at twenty percent. Battery at thirty percent. Battery at forty percent. Battery at fifty percent. Battery at sixty percent. Battery at seventy percent. Battery at eighty percent. Battery at ninety percent. Battery at one hundred percent.
```

Without "at":

```text
Battery zero percent. Battery ten percent. Battery twenty percent. Battery thirty percent. Battery forty percent. Battery fifty percent. Battery sixty percent. Battery seventy percent. Battery eighty percent. Battery ninety percent. Battery one hundred percent.
```

### 5.4 Outcome and files

- **V1 = Lively** (more lively); **V2 = Flat** (flatter). All four combinations are
  bundled as the four takes of the built-in multi-take pack `regal_monarch_en_takes`
  ("Regal Monarch (English · Multi-Take)"): `v1_at` "Lively · at X%" (`sub` V1),
  `v1_no_at` "Lively · X%" (`sub` V1), `v2_at` "Flat · at X%" (`sub` V2), and
  `v2_no_at` "Flat · X%" (`sub` V2). The earlier Pocket TTS clone is bundled separately
  as `regal_monarch_en`, "Regal Monarch (Pocket TTS)".
- Raw MiMo renders, both voice samples, the watermark-trimming/splitting details and
  the Pocket TTS regeneration steps are in
  [`voice-material/Regal Monarch voice/README.md`](../voice-material/Regal%20Monarch%20voice/README.md).

## 6. OBY Cross Synthesis prompt experiment (Pocket TTS, clean rerun)

Re-run on 2026-12-21 on clean references. The first 2026-12-20 run was invalid: the "raw"
prompt was the original upload, which contains a 1.70 s Chinese female "此内容由 AI 生成"
watermark (7.68–9.38 s, ≈250 Hz), and the v7 clips had themselves been cloned from a
watermark-contaminated reference — so its "raw family sounds clearly different" finding was
confounded by an extra voice in the prompt.

Four prompt recipes were compared with Kyutai Pocket TTS (`english` config, 2026-10 weights,
seed 12345, all 11 English discharge lines each, 44 clips, no charging variant). Evaluation was
automatic: WavLM x-vector cosine similarity of each recipe's English clips to the bundled
baseline's same 11 clips (mean, min–max; identical spoken text). No formal listening panel.

| Prompt | Recipe (clean) | Duration | Similarity vs baseline | Result |
|---|---|---|---|---|
| `v7_concat` (baseline) | Six clean OBY v7 Japanese clips (`ja_0/20/40/60/80/100` from `v7_seg_style3_s12345`) concatenated | 16.44 s | 1.000 (by definition) | Adopted; same files/recipe as bundled `oby_kouhu_en` (`kouhu_pocket_v1`, `--ref-seconds 17`) |
| `raw` | Clean OBY trim (`voice-material/OBY voice/voice samples/声音样本_oby_口胡日本bo_clean.wav`, 0–6.30 s) used directly as the Pocket TTS prompt | 6.30 s | 0.875 (0.823–0.914) | Different voice/timbre from the baseline; not adopted |
| `raw_clean` | Clean joined reference: the 2 real speech segments joined with 0.25 s gaps (`tools/Irodori-TTS/.local/work/ref/oby_ref_clean.wav`) | 5.85 s | 0.907 (0.880–0.932) | Closest of the raw family, still distinct; not adopted |
| `raw_x3` | Clean 0–6.30 s trim repeated 3× (`tools/Irodori-TTS/.local/work/ref/oby_ref_x3.wav`) | 18.90 s | 0.872 (0.821–0.923) | Not adopted |

- With the watermark removed, the v7 concat prompt remains the adopted recipe for the bundled
  `oby_kouhu_en`; the raw-prompt family still clones a measurably different English voice
  (0.87–0.91 vs baseline), with `raw_clean` the closest.
- The 44-clip listening lab lived in the git-ignored temp folder `.tmp/oby_cross_synthesis_lab/`
  and was cleaned up after review (not committed). Raw variants can be regenerated with
  `tools/voicegen/pocket_generate_en.py --ref-file <sample> --ref-name <name> --out-root <dir> --variant <variant>`;
  the `raw_clean` and `raw_x3` reference WAVs are clean Irodori scratch refs generated under
  `tools/Irodori-TTS/.local/work/ref/` by `irodori_generate_ja.py`.
- Details and the full folder layout: [`voice-material/OBY voice/README.md`](../voice-material/OBY%20voice/README.md).
