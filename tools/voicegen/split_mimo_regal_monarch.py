"""Split Xiaomi MiMo Studio full-line renders into per-level Regal Monarch clips.

The four raw renders live in "voice-material/Regal Monarch voice/English line/_renders/" as downloaded
from MiMo Studio (RIFF/WAVE PCM, 24 kHz mono, despite the .mp3 filename). Each one reads
all 11 English lines in a single take and ends with a spoken watermark ("Content generated
by AI", ~1.83 s) that must not be included in any clip. This script cuts the 11 sentences
at the speech boundaries listed below (pauses inside a sentence stay in its clip), pads
each clip slightly, loudnorm-normalizes it to -16 LUFS and encodes a 24 kHz mono 128 kbps
MP3 to "voice-material/Regal Monarch voice/English line/<variant>/en_<level>.mp3", plus variant.json.

The style instructions (V1 / V2) and line variants (with "at" / without "at") are
documented in "voice-material/Regal Monarch voice/README.md" and docs/VOICE_PROMPTS.md.

Usage (from the repo root):
  python tools/voicegen/split_mimo_regal_monarch.py            # all four variants
  python tools/voicegen/split_mimo_regal_monarch.py mimo_v1_with_at
"""

from __future__ import annotations

import hashlib
import json
import shutil
import subprocess
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_ROOT = REPO_ROOT / "voice-material" / "Regal Monarch voice" / "English line"
RENDERS_DIR = OUT_ROOT / "_renders"
WORK_ROOT = REPO_ROOT / ".tmp" / "mimo_split"

LEVELS = [0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100]

LINES_WITH_AT = {
    0: "Battery at zero percent.",
    10: "Battery at ten percent.",
    20: "Battery at twenty percent.",
    30: "Battery at thirty percent.",
    40: "Battery at forty percent.",
    50: "Battery at fifty percent.",
    60: "Battery at sixty percent.",
    70: "Battery at seventy percent.",
    80: "Battery at eighty percent.",
    90: "Battery at ninety percent.",
    100: "Battery at one hundred percent.",
}

LINES_WITHOUT_AT = {
    0: "Battery zero percent.",
    10: "Battery ten percent.",
    20: "Battery twenty percent.",
    30: "Battery thirty percent.",
    40: "Battery forty percent.",
    50: "Battery fifty percent.",
    60: "Battery sixty percent.",
    70: "Battery seventy percent.",
    80: "Battery eighty percent.",
    90: "Battery ninety percent.",
    100: "Battery one hundred percent.",
}

STYLE_V1 = (
    "Character: A regal, composed woman — a queenly monarch with a clear, refined, resonant voice "
    "and an air of effortless authority.\n"
    "Scene: A quiet, stately chamber; she is addressing a listener calmly and up close — intimate "
    "yet commanding, never needing to raise her voice.\n"
    "Direction: Measured pace, precise and crisp articulation, every word placed deliberately. "
    "Calm, poised, quietly commanding — steady volume, elegant phrasing, subtle weight on key "
    "words, natural pauses at the sentence periods. Understated and dignified, never theatrical, "
    "never rushed, never sing-song."
)

STYLE_V2 = (
    "Character: A regal, upper-class female monarch — a queen accustomed to being obeyed, with a "
    "refined, clear, polished voice. Poised and elegant, with a dry, sassy wit and a stern edge: "
    "composed, faintly amused, and quietly terrifying in her courtesy.\n"
    "Scene: A stately court chamber; she speaks up close and unhurried, as though addressing "
    "someone who already knows their place. Refined, intimate, never theatrical or loud.\n"
    "Direction: Measured pace, precise and crisp articulation, every word placed deliberately. "
    "Quietly commanding, a little sassy and a little stern — calm, steady volume with a velvet "
    "edge of warning, subtle ironic warmth, and crisp weight on key words. She never raises her "
    "voice and is never brute-force or barbaric; her authority is effortless, her politeness "
    "chilling. Classy and understated, never rushed, never sing-song."
)

LEAD_PAD_SECONDS = 0.08
TAIL_PAD_SECONDS = 0.20

# (speech_start, speech_end) per level; speech spans include any in-sentence pauses.
RENDERS = {
    "mimo_v1_with_at": {
        "source": "V1_tts_mimo-v2.5-tts_35830749.mp3",
        "prompt_version": "V1",
        "style_prompt": STYLE_V1,
        "line": "with_at",
        "lines": LINES_WITH_AT,
        "segments": [
            (0.000000, 2.728542),
            (3.478917, 5.666083),
            (6.484958, 8.852958),
            (9.865208, 11.986750),
            (12.924000, 15.169458),
            (15.996667, 18.073500),
            (19.071000, 21.282042),
            (22.180833, 24.442458),
            (25.351750, 27.514958),
            (28.358125, 30.522875),
            (31.348333, 34.068542),
        ],
        "notes": "V1 prompt, 'with at' lines. Lively read; the 35.49-37.32 s AI watermark is excluded.",
    },
    "mimo_v1_without_at": {
        "source": "V1_tts_mimo-v2.5-tts_35830814.mp3",
        "prompt_version": "V1",
        "style_prompt": STYLE_V1,
        "line": "without_at",
        "lines": LINES_WITHOUT_AT,
        "segments": [
            (0.000000, 2.678333),
            (3.666083, 6.172667),
            (6.963917, 9.471667),
            (10.345625, 12.811625),
            (13.654667, 16.484917),
            (17.277917, 19.974708),
            (20.841167, 23.485917),
            (24.288333, 26.948625),
            (27.793083, 30.564667),
            (31.386083, 34.110792),
            (34.878292, 38.528125),
        ],
        "notes": (
            "V1 prompt, 'without at' lines. Lively read with audible in-sentence pauses; "
            "the 40.13-41.96 s AI watermark is excluded."
        ),
    },
    "mimo_v2_with_at": {
        "source": "v2Prompt_tts_mimo-v2.5-tts_35830875.mp3",
        "prompt_version": "V2",
        "style_prompt": STYLE_V2,
        "line": "with_at",
        "lines": LINES_WITH_AT,
        "segments": [
            (0.000000, 1.520792),
            (2.508792, 3.696375),
            (4.508375, 6.002417),
            (7.025583, 8.625208),
            (9.725125, 11.262625),
            (12.128375, 13.572708),
            (14.592292, 16.113125),
            (17.151000, 18.856250),
            (19.950625, 21.585833),
            (22.717833, 24.316250),
            (25.372000, 27.283917),
        ],
        "notes": (
            "V2 prompt, 'with at' lines. The render speaks 'Battery at one hundred percent.' "
            "twice at the end (25.37-27.28 s and 28.53-30.40 s); the first take is kept. "
            "The 31.49-33.32 s AI watermark is excluded."
        ),
    },
    "mimo_v2_without_at": {
        "source": "V2Prompt_tts_mimo-v2.5-tts_35830789.mp3",
        "prompt_version": "V2",
        "style_prompt": STYLE_V2,
        "line": "without_at",
        "lines": LINES_WITHOUT_AT,
        "segments": [
            (0.000000, 2.472125),
            (3.356000, 5.321750),
            (6.326542, 8.404458),
            (9.486167, 11.491708),
            (12.650542, 14.609000),
            (15.596875, 17.618625),
            (18.697667, 20.772042),
            (21.913208, 24.068750),
            (25.079333, 27.029500),
            (28.113167, 30.234500),
            (31.345583, 35.428042),
        ],
        "notes": (
            "V2 prompt, 'without at' lines. The 100% sentence contains a long internal pause "
            "before 'percent' (33.26-34.75 s) and is kept in one clip. "
            "The 36.77-38.60 s AI watermark is excluded."
        ),
    },
}


def _ffmpeg(*args: str) -> subprocess.CompletedProcess[str]:
    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg is required")
    return subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *args], check=True, text=True)


def _sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def _encode_mp3(wav: Path, mp3: Path) -> None:
    """Two-pass loudnorm (-16 LUFS) to 24 kHz mono 128 kbps MP3, like the other packs."""
    measure = subprocess.run(
        ["ffmpeg", "-hide_banner", "-nostats", "-i", str(wav),
         "-af", "loudnorm=I=-16:TP=-1.5:LRA=11:print_format=json", "-f", "null", "-"],
        capture_output=True, text=True, check=True,
    )
    stderr = measure.stderr
    stats = None
    try:
        stats = json.loads(stderr[stderr.rindex("{") : stderr.rindex("}") + 1])
    except (ValueError, json.JSONDecodeError):
        pass
    if stats and "input_i" in stats:
        af = (
            "loudnorm=I=-16:TP=-1.5:LRA=11"
            f":measured_I={stats['input_i']}:measured_TP={stats['input_tp']}"
            f":measured_LRA={stats['input_lra']}:measured_thresh={stats['input_thresh']}"
            f":offset={stats['target_offset']}:linear=true"
        )
        _ffmpeg("-i", str(wav), "-af", af, "-ac", "1", "-ar", "24000",
                "-codec:a", "libmp3lame", "-b:a", "128k", str(mp3))
    else:
        _ffmpeg("-i", str(wav), "-ac", "1", "-ar", "24000",
                "-codec:a", "libmp3lame", "-b:a", "128k", str(mp3))


def _duration(path: Path) -> float:
    out = subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
        capture_output=True, text=True, check=True,
    )
    return float(out.stdout.strip())


def build_variant(variant: str) -> None:
    cfg = RENDERS[variant]
    raw = RENDERS_DIR / cfg["source"]
    if not raw.is_file():
        raise SystemExit(f"missing raw render: {raw}")
    segments = cfg["segments"]
    if len(segments) != len(LEVELS):
        raise SystemExit(f"{variant}: expected {len(LEVELS)} segments, got {len(segments)}")

    out_dir = OUT_ROOT / variant
    out_dir.mkdir(parents=True, exist_ok=True)
    work_dir = WORK_ROOT / variant
    work_dir.mkdir(parents=True, exist_ok=True)
    raw_duration = _duration(raw)

    cuts: dict[str, list[float]] = {}
    for level, (speech_start, speech_end) in zip(LEVELS, segments):
        start = max(0.0, speech_start - LEAD_PAD_SECONDS)
        end = min(raw_duration, speech_end + TAIL_PAD_SECONDS)
        wav = work_dir / f"en_{level}.wav"
        mp3 = out_dir / f"en_{level}.mp3"
        _ffmpeg("-ss", f"{start:.6f}", "-t", f"{end - start:.6f}", "-i", str(raw),
                "-ac", "1", "-ar", "24000", "-c:a", "pcm_s16le", str(wav))
        _encode_mp3(wav, mp3)
        cuts[str(level)] = [round(start, 6), round(end, 6)]
        print(f"[{variant}] en_{level}.mp3  {end - start:.2f}s  "
              f"(speech {speech_start:.2f}-{speech_end:.2f})  <- {cfg['lines'][level]}", flush=True)

    meta = {
        "variant": variant,
        "engine": "Xiaomi MiMo Studio MiMo-V2.5-TTS (导演演绎 / director mode, cloned preset)",
        "prompt_version": cfg["prompt_version"],
        "style_prompt": cfg["style_prompt"],
        "line": cfg["line"],
        "cloned_voice_preset": "the-regal-monarch",
        "source_render": str(raw.relative_to(REPO_ROOT)).replace("\\", "/"),
        "source_render_sha256": _sha256(raw),
        "levels": LEVELS,
        "lines": {str(k): v for k, v in cfg["lines"].items()},
        "speech_segments_seconds": {
            str(level): list(seg) for level, seg in zip(LEVELS, segments)
        },
        "clip_windows_seconds": {k: cuts[k] for k in cuts},
        "lead_pad_seconds": LEAD_PAD_SECONDS,
        "tail_pad_seconds": TAIL_PAD_SECONDS,
        "excluded_ai_watermark": True,
        "notes": cfg["notes"],
    }
    (out_dir / "variant.json").write_text(
        json.dumps(meta, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"[{variant}] wrote {out_dir.relative_to(REPO_ROOT)}", flush=True)


def main(argv: list[str]) -> int:
    variants = argv or list(RENDERS)
    for variant in variants:
        if variant not in RENDERS:
            print(f"unknown variant: {variant} (use one of {sorted(RENDERS)})", file=sys.stderr)
            return 2
    for variant in variants:
        build_variant(variant)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
