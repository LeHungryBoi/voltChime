# VoltChime Voice Pack Format (`.zip`)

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
| `clips` | No | Explicit map overriding convention filenames. Keys must be `"0"`–`"100"` (multiples of 10) or `"10_charging"`–`"100_charging"`. Paths must stay inside the pack folder. |

## 3. Filename Conventions & Supported Audio

- **Discharge clips (default)**: `10.<ext>` through `100.<ext>` (plus optional `0.<ext>`). Played while discharging and used as the fallback while charging; every level is uniform — `100.<ext>` is just the 100% discharge clip, with no special "fully charged" requirement.
- **Charging-direction override clips (optional)**: Either `<level>_charging.<ext>` in the pack root or `charging/<level>.<ext>`. Checked only while the battery is charging (level going up); if absent, VoltChime falls back to that level's discharge clip. Not a "battery full" special case.
- **Supported formats**: `.mp3`, `.wav`, `.ogg`, `.m4a`, `.flac`, `.aac`.
- **Missing clips**: You do **not** need to supply all 10 files. Any percentage without a clip automatically falls back to **System TTS** (using your selected TTS language, rate, and pitch).

## 4. Safety & Validation Limits

- Maximum uncompressed archive size: **50 MB**.
- Maximum archive entries: **120 files/folders**.
- Paths attempting directory traversal (`../`) are blocked.
- Non-audio files (other than `manifest.json`) are ignored and never extracted.
