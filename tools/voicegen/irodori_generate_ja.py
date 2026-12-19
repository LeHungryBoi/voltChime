"""Render OBY Japanese battery lines by cloning an OBY voice sample with Irodori-TTS v5.

Defaults match the recommended "plain faithful clone" variant: standard RF model, 40 steps,
speaker guidance 7, no delivery tag, Japanese reference sample.

Examples (run through tools/voicegen/irodori.ps1 or generate_oby_ja.ps1):
  irodori_generate_ja.py                          # all levels -> OBY voice/Japanese line/plain_rf40
  irodori_generate_ja.py 30                       # only 30%
  irodori_generate_ja.py --variant v2_playful --tag "[playful, teasing]"
  irodori_generate_ja.py --ref en --variant v5_enref
  irodori_generate_ja.py --model mf --steps 4 --variant mf_plain

Output: "OBY voice/Japanese line/<variant>/ja_<level>.mp3" (48 kHz mono 128k) plus variant.json
with settings; lossless WAV masters stay in tools/Irodori-TTS/.local/work/wav_masters/<variant>/.
"""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

from irodori_tts.inference_runtime import (
    InferenceRuntime,
    RuntimeKey,
    SamplingRequest,
    download_hf_checkpoint,
    save_wav,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
WORK_REF = REPO_ROOT / "tools" / "Irodori-TTS" / ".local" / "work" / "ref"
OUT_ROOT = REPO_ROOT / "OBY voice" / "Japanese line"
WAV_MASTER_ROOT = REPO_ROOT / "tools" / "Irodori-TTS" / ".local" / "work" / "wav_masters"
SAMPLES = REPO_ROOT / "OBY voice" / "voice samples"
JA_SAMPLE = SAMPLES / "声音样本_oby_口胡日本bo.mp3"
EN_SAMPLE = SAMPLES / "声音样本_oby_美式猥琐_好恶心lol.mp3"

MODELS = {
    "rf": "Aratako/Irodori-TTS-v5-Small",
    "mf": "Aratako/Irodori-TTS-v5-Small-MF",
}

# Matches TtsLanguage.JA.buildPhrase (docs/VOICE_SCRIPTS.md): kana number, no は/です.
JA_NUMS = {
    0: "ゼロ",
    10: "じゅう",
    20: "にじゅう",
    30: "さんじゅう",
    40: "よんじゅう",
    50: "ごじゅう",
    60: "ろくじゅう",
    70: "ななじゅう",
    80: "はちじゅう",
    90: "きゅうじゅう",
    100: "ひゃく",
}


def _ffmpeg(*args: str) -> None:
    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg is required to prepare reference wavs")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *args], check=True)


def ensure_refs() -> dict[str, Path]:
    """Build the reference wavs from the OBY samples on first use."""
    refs = {
        "ja": WORK_REF / "oby_ref.wav",
        "ja_x3": WORK_REF / "oby_ref_x3.wav",
        "en": WORK_REF / "sleazy_ref.wav",
    }
    WORK_REF.mkdir(parents=True, exist_ok=True)
    if not refs["ja"].exists():
        _ffmpeg("-i", str(JA_SAMPLE), "-ac", "1", "-ar", "48000", str(refs["ja"]))
    if not refs["ja_x3"].exists():
        _ffmpeg(
            "-i", str(refs["ja"]),
            "-filter_complex", "[0:a][0:a][0:a]concat=n=3:v=0:a=1",
            str(refs["ja_x3"]),
        )
    if not refs["en"].exists():
        _ffmpeg("-i", str(EN_SAMPLE), "-t", "15", "-ac", "1", "-ar", "48000", str(refs["en"]))
    return refs


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("levels", nargs="*", type=int, help="levels to render (default: 0, 10, ..., 100)")
    parser.add_argument("--variant", default="plain_rf40", help="output subfolder under 'OBY voice/Japanese line'")
    parser.add_argument("--model", choices=sorted(MODELS), default="rf")
    parser.add_argument("--ref", choices=["ja", "ja_x3", "en"], default="ja")
    parser.add_argument("--steps", type=int, default=None, help="sampling steps (default: 40 RF / 4 MF)")
    parser.add_argument("--cfg-speaker", type=float, default=7.0, help="RF speaker guidance (ignored by MF)")
    parser.add_argument("--cfg-tag", type=float, default=5.0, help="RF tag guidance (ignored by MF)")
    parser.add_argument("--cfg-style", type=float, default=5.0, help="RF style guidance (ignored by MF)")
    parser.add_argument("--seed", type=int, default=12345)
    parser.add_argument("--tag", default="", help="Irodori delivery tag(s), e.g. '[playful, teasing]' (not spoken)")
    parser.add_argument("--style-caption", default="", help="optional Style caption (English or Japanese)")
    parser.add_argument("--force", action="store_true", help="overwrite existing clips")
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    levels = args.levels or list(JA_NUMS)
    bad = [lvl for lvl in levels if lvl not in JA_NUMS]
    if bad:
        print(f"unsupported levels: {bad} (use any of {sorted(JA_NUMS)})", file=sys.stderr)
        return 2

    refs = ensure_refs()
    ref_wav = refs[args.ref]
    steps = args.steps if args.steps is not None else (40 if args.model == "rf" else 4)
    out_dir = OUT_ROOT / args.variant
    out_dir.mkdir(parents=True, exist_ok=True)
    meta = {
        "variant": args.variant,
        "model": MODELS[args.model],
        "num_steps": steps,
        "cfg_scale_speaker": args.cfg_speaker if args.model == "rf" else None,
        "cfg_scale_tag": args.cfg_tag if args.model == "rf" else None,
        "cfg_scale_style": args.cfg_style if args.model == "rf" else None,
        "seed": args.seed,
        "reference_wav": str(ref_wav),
        "reference_source": {"ja": JA_SAMPLE, "ja_x3": JA_SAMPLE, "en": EN_SAMPLE}[args.ref].name,
        "delivery_tag": args.tag,
        "style_caption": args.style_caption,
        "line_pattern": "{tag}バッテリー残量{kana}パーセント",
        "levels": levels,
    }
    (out_dir / "variant.json").write_text(json.dumps(meta, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"loading {MODELS[args.model]} (first run downloads weights)...", flush=True)
    checkpoint = download_hf_checkpoint(MODELS[args.model])
    t_load = time.time()
    runtime = InferenceRuntime.from_key(
        RuntimeKey(checkpoint=str(checkpoint), model_device="cpu", codec_device="cpu")
    )
    print(f"runtime loaded in {time.time() - t_load:.1f}s", flush=True)

    wav_dir = WAV_MASTER_ROOT / args.variant
    wav_dir.mkdir(parents=True, exist_ok=True)
    for level in levels:
        out = out_dir / f"ja_{level}.mp3"
        if out.exists() and not args.force:
            print(f"[{level}%] skip existing {out.name}", flush=True)
            continue
        text = f"{args.tag}バッテリー残量{JA_NUMS[level]}パーセント"
        t0 = time.time()
        result = runtime.synthesize(
            SamplingRequest(
                text=text,
                ref_wav=str(ref_wav),
                style_caption=args.style_caption or None,
                seed=args.seed,
                num_steps=steps,
                cfg_scale_speaker=args.cfg_speaker,
                cfg_scale_tag=args.cfg_tag,
                cfg_scale_style=args.cfg_style,
            ),
            log_fn=None,
        )
        wav_path = wav_dir / f"ja_{level}.wav"
        save_wav(str(wav_path), result.audios[0], result.sample_rate)
        _ffmpeg(
            "-i", str(wav_path),
            "-ac", "1", "-ar", "48000", "-codec:a", "libmp3lame", "-b:a", "128k",
            str(out),
        )
        print(f"[{level}%] {out.name} in {time.time() - t0:.1f}s (seed {result.used_seed}) <- {text}", flush=True)
    print("done", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
