# VoltChime Voice Pack Format (`.zip`)

> **Note:** Voice packs always supply the standard 10% step clips (`10.mp3`–`100.mp3`). The app's optional **Every 20%** announcement interval is only a trigger setting — it plays the existing 20/40/60/80/100 clips and never asks packs to drop 10% lines or change format.

Custom voice packs let you replace Android's system TTS with your own recorded audio clips (character voices, custom chimes, or any spoken language). You can also export a ready-to-edit starter archive directly inside **VoltChime → Voices → Voice Pack → Format Guide → Export Starter .ZIP**.

## 1. Folder Structure

Place `manifest.json` and your audio files in a folder and compress it as a `.zip` file. If your operating system adds a single outer folder inside the `.zip`, VoltChime unwraps it automatically.

```text
my_voice_pack.zip
└── my_voice_pack/
    ├── manifest.json        (required)
    ├── 0.mp3                (optional)
    ├── 10.mp3
    ├── 20.mp3
    ├── ...
    ├── 90.mp3
    ├── 100.mp3
    └── charging/            (optional charging-direction overrides, only while charging)
        ├── 50.mp3
        └── 100.mp3
```

## 2. `manifest.json` Schema

```json
{
  "formatVersion": 1,
  "id": "my_custom_voice",
  "name": "My Custom Voice",
  "author": "Your Name",
  "version": "1.0",
  "language": "ja",
  "description": "Custom 10% battery voice pack",
  "clips": {
    "80": "optional_custom_filename.wav",
    "100_charging": "optional_charging_100.mp3"
  }
}
```

| Field | Required | Description |
|---|---|---|
| `name` | **Yes** | Display name shown in the VoltChime voice pack list. |
| `id` | No | Unique slug (letters, digits, `-`, `_`). Re-importing a pack with the same `id` updates it in place. |
| `author` | No | Creator credit. |
| `version` | No | Version string (defaults to `"1.0"`). |
| `language` | No | Short tag displayed as a badge (e.g., `"ja"`, `"en"`, `"zh"`). |
| `description` | No | Short summary displayed on the pack card. |
| `formatVersion` | No | Currently `1`. |
| `clips` | No | Explicit map overriding convention filenames. Keys must be `"0"`–`"100"` (multiples of 10) or `"10_charging"`–`"100_charging"`. Paths must stay inside the pack folder. Not used by multi-take packs. |
| `type` | No | Leave unset for a regular pack, or `"multi_take"` for a multi-take pack (see section 4). |
| `takes` | No | Required for multi-take packs: list of `{ "id", "label", "dir" }` objects (see section 4). |

## 3. Filename Conventions & Supported Audio

- **Discharge clips (default)**: `10.<ext>` through `100.<ext>` (plus optional `0.<ext>`). Played while discharging and used as the fallback while charging; every level is uniform — `100.<ext>` is just the 100% discharge clip, with no special "fully charged" requirement.
- **Multi-take packs**: see section 4 — each take folder follows these same rules.
- **Charging-direction override clips (optional)**: Either `<level>_charging.<ext>` in the pack root or `charging/<level>.<ext>`. Checked only while the battery is charging (level going up); if absent, VoltChime falls back to that level's discharge clip. Not a "battery full" special case.
- **Supported formats**: `.mp3`, `.wav`, `.ogg`, `.m4a`, `.flac`, `.aac`.
- **Missing clips**: You do **not** need to supply all 10 files. Any percentage without a clip automatically falls back to **System TTS** (using your selected TTS language, rate, and pitch).

## 4. Multi-Take Voice Packs

A regular pack holds one clip per level. A **multi-take pack** holds several alternative clips ("takes") for each level inside a single pack, so you can keep multiple recordings of the same line, audition them, and keep only the ones you like. Enable it by adding `"type": "multi_take"` and a `takes` array to `manifest.json`:

```json
{
  "formatVersion": 2,
  "type": "multi_take",
  "id": "my_multitake_voice",
  "name": "My Multi-Take Voice",
  "author": "Your Name",
  "version": "1.0",
  "language": "ja",
  "description": "Multiple takes per battery step",
  "takes": [
    { "id": "take1", "label": "Warm", "sub": "V1", "dir": "takes/take1" },
    { "id": "take2", "label": "Calm", "sub": "", "dir": "takes/take2" }
  ]
}
```

```text
my_multitake_pack.zip
└── my_multitake_pack/
    ├── manifest.json
    └── takes/
        ├── take1/          (10.mp3 … 100.mp3, optional charging/)
        └── take2/          (10.mp3 … 100.mp3, optional charging/)
```

| Take field | Required | Description |
|---|---|---|
| `dir` | **Yes** | Folder of that take, relative to the pack root. It uses the same conventions as a regular pack (`<level>.<ext>`, optional `charging/<level>.<ext>` or `<level>_charging.<ext>`). |
| `id` | No | Stable identifier persisted for on/off state (defaults to the folder name; deduplicated automatically). |
| `label` | No | Optional short caption shown as the take title (falls back to "Take N"). |
| `sub` | No | Optional small mono caption shown under the take title (e.g. `V1`, `s12345`). |

- **Playback**: for the triggered level, VoltChime picks a random **enabled** take among those that have a clip for that level, avoiding an immediate repeat of the last take played for that level. When charging, a take's charging clip is preferred over its discharge clip.
- **Take bar (expanded card)**: multi-take cards add a thin recessed bar above the 2×5 step grid with one numbered keycap per take, a current/last-played take readout, and a compact rocker switch at the far right. Tapping a number temporarily solo-filters that take (tap again to resume cycling all enabled takes). The rocker switches the displayed take on/off for **every** level of the pack (off = disabled everywhere; on = enabled everywhere). Each step button also shows one tiny colored dot per take: grey/dim = disabled for that level, muted color = another take is solo-filtered, bright/pulsing = currently playing.
- **Take editor**: tap **Edit Takes** to open the Take Editor dialog. A left 10%–100% level-index column jumps to and highlights the matching per-level box; each box holds a 3-column grid of take tiles (`01`–`99` number toggle, play/pause latch key, label + optional `sub`, and 5 color bricks). The number key switches that take on/off **for that level only** (so you can enable a take just for the 100% line); the play key auditions that take at that level (even if switched off) and latches while playing. All takes start enabled; disabled `level:take` tokens are stored per pack on-device in DataStore.
- **Fallback**: if every take for a level is switched off (or no take has a clip there), that level falls back to **System TTS** exactly like a regular pack. 100% is not special.
- `clips` / root-level `<level>.<ext>` files are ignored for multi-take packs; use `takes` only.

## 5. Safety & Validation Limits

- Maximum uncompressed archive size: **50 MB**.
- Maximum archive entries: **400 files/folders** (a 9-take × 11-clip pack is ~110 entries).
- Paths attempting directory traversal (`../`) are blocked.
- Non-audio files (other than `manifest.json`) are ignored and never extracted.
