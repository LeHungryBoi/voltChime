# Voice Design Prompts & Style Instructions — "Chuck"

Exact voice descriptions and instructions used for the "Chuck" character-voice
experiments (MiMo Studio and Qwen3-TTS). This voice is **not bundled** in any
released pack; it is kept here for reproducibility.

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
- The bundled OBY Japanese pack (`oby_ja`) is a separate Irodori-TTS clone of the OBY reference sample — see
  [`tools/voicegen/README.md`](../tools/voicegen/README.md) and
  [`OBY voice/Japanese line/README.md`](../OBY%20voice/Japanese%20line/README.md).
