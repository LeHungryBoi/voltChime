"""Render English battery lines by cloning a reference sample with Kyutai Pocket TTS.

The default reference is the English-speaking MouthBreather sample (no transcript notes),
converted to a mono 24 kHz 16-bit WAV on first use; pass --ref-file/--ref-name/--out-root to clone
another sample (e.g. the Regal Monarch voice via generate_regal_monarch_en.ps1). Output lines match
the English table in docs/VOICE_SCRIPTS.md. 100% is spoken like every other level ("Battery at one
hundred percent.") - no "fully charged" charging variant is generated for this pack.

Examples (run through tools/voicegen/pocket.ps1 or the generate_*.ps1 wrappers):
  pocket_generate_en.py                         # all levels 0..100
  pocket_generate_en.py 30                      # only 30%
  pocket_generate_en.py --variant v2 --seed 777 --ref-seconds 20
  pocket_generate_en.py --ref-file "voice-material/Regal Monarch voice/voice samples/the-regal-monarch_original_voiceSample.m4a" \
      --ref-name regal_monarch --out-root "voice-material/Regal Monarch voice/English line"

Output: "<out-root>/<variant>/en_<level>.mp3" (24 kHz mono 128k) plus variant.json; lossless WAV
masters stay in tools/pocket-tts/.local/work/wav_masters/<variant>/ (or <ref-name>_<variant>/).
"""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SAMPLES = REPO_ROOT / "voice-material" / "MouthBreather" / "voice samples"
EN_SAMPLE = SAMPLES / "声音样本_mouthbreather_美式猥琐_好恶心lol.mp3"
OUT_ROOT = REPO_ROOT / "voice-material" / "MouthBreather" / "English line"
POCKET_LOCAL = REPO_ROOT / "tools" / "pocket-tts" / ".local"
WORK_REF = POCKET_LOCAL / "work" / "ref"
WAV_MASTER_ROOT = POCKET_LOCAL / "work" / "wav_masters"

# Matches TtsLanguage.EN in docs/VOICE_SCRIPTS.md.
EN_LINES = {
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


def _ffmpeg(*args: str) -> subprocess.CompletedProcess[str]:
    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg is required")
    return subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *args], check=True, text=True)


def ensure_ref(seconds: int, sample: Path = EN_SAMPLE, ref_name: str = "mouthbreather") -> Path:
    """Convert the first `seconds` of the sample to a 24 kHz mono 16-bit WAV."""
    WORK_REF.mkdir(parents=True, exist_ok=True)
    ref = WORK_REF / f"{ref_name}_pocket_ref_{seconds}s.wav"
    if not ref.exists():
        _ffmpeg(
            "-i", str(sample), "-t", str(seconds),
            "-ac", "1", "-ar", "24000", "-c:a", "pcm_s16le", str(ref),
        )
    return ref


def encode_mp3(wav: Path, mp3: Path) -> None:
    """Two-pass loudnorm (-16 LUFS) to 24 kHz mono 128 kbps MP3, like the xiaomi_en pack."""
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


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("levels", nargs="*", type=int, help="levels to render (default: 0, 10, ..., 100)")
    parser.add_argument("--variant", default="pocket_v1", help="output subfolder under the output root")
    parser.add_argument("--ref-file", default=None, help="reference audio to clone (default: MouthBreather English sample)")
    parser.add_argument("--ref-name", default="mouthbreather", help="short name used for the converted reference WAV / WAV masters")
    parser.add_argument("--out-root", default=None, help="output root folder (default: 'voice-material/MouthBreather/English line')")
    parser.add_argument("--prefix", default="en", help="output clip filename prefix (<prefix>_<level>.mp3)")
    parser.add_argument("--language", default="english", help="Pocket TTS language config (english = english_2026-10 snapshot)")
    parser.add_argument("--ref-seconds", type=int, default=15, help="seconds of the English sample used as voice prompt")
    parser.add_argument("--ref-source", default=None, help="reference source label recorded in variant.json (default: reference file name)")
    parser.add_argument("--temperature", type=float, default=None, help="sampling temperature (default: model config)")
    parser.add_argument("--steps", type=int, default=1, help="sampler decode steps")
    parser.add_argument("--seed", type=int, default=12345)
    parser.add_argument("--force", action="store_true")
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    args = parse_args(argv)
    levels = args.levels or list(EN_LINES)
    bad = [lvl for lvl in levels if lvl not in EN_LINES]
    if bad:
        print(f"unsupported levels: {bad} (use any of {sorted(EN_LINES)})", file=sys.stderr)
        return 2

    sample = EN_SAMPLE if args.ref_file is None else Path(args.ref_file)
    if not sample.is_absolute():
        sample = REPO_ROOT / sample
    if not sample.exists():
        print(f"reference sample not found: {sample}", file=sys.stderr)
        return 2
    out_root = OUT_ROOT if args.out_root is None else Path(args.out_root)
    if not out_root.is_absolute():
        out_root = REPO_ROOT / out_root

    ref = ensure_ref(args.ref_seconds, sample, args.ref_name)
    out_dir = out_root / args.variant
    out_dir.mkdir(parents=True, exist_ok=True)
    wav_subdir = args.variant if args.ref_name == "mouthbreather" else f"{args.ref_name}_{args.variant}"
    wav_dir = WAV_MASTER_ROOT / wav_subdir
    wav_dir.mkdir(parents=True, exist_ok=True)

    items: list[tuple[str, str]] = [(f"{args.prefix}_{lvl}", EN_LINES[lvl]) for lvl in levels]

    meta = {
        "variant": args.variant,
        "engine": "Kyutai Pocket TTS",
        "language": args.language,
        "temperature": args.temperature,
        "sampler_decode_steps": args.steps,
        "seed": args.seed,
        "reference_wav": str(ref.relative_to(REPO_ROOT)),
        "reference_source": args.ref_source or sample.name,
        "reference_seconds": args.ref_seconds,
        "levels": levels,
        "lines": {str(k): v for k, v in EN_LINES.items()},
    }
    (out_dir / "variant.json").write_text(json.dumps(meta, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    import numpy as np
    import torch
    from scipy.io import wavfile
    from pocket_tts import TTSModel

    print(f"loading pocket-tts language={args.language} (first run downloads weights)...", flush=True)
    t_load = time.time()
    model = TTSModel.load_model(
        language=args.language, temp=args.temperature, sampler_decode_steps=args.steps
    )
    model.to("cpu")
    voice_state = model.get_state_for_audio_prompt(str(ref))
    print(f"model + voice ready in {time.time() - t_load:.1f}s", flush=True)

    for stem, text in items:
        mp3 = out_dir / f"{stem}.mp3"
        if mp3.exists() and not args.force:
            print(f"[{stem}] skip existing {mp3.name}", flush=True)
            continue
        torch.manual_seed(args.seed)
        t0 = time.time()
        audio = model.generate_audio(model_state=voice_state, text_to_generate=text)
        samples = audio.detach().cpu().float().numpy().reshape(-1)
        pcm = (np.clip(samples, -1.0, 1.0) * 32767).astype(np.int16)
        wav = wav_dir / f"{stem}.wav"
        wavfile.write(str(wav), int(model.sample_rate), pcm)
        encode_mp3(wav, mp3)
        print(f"[{stem}] {mp3.name} in {time.time() - t0:.1f}s ({len(samples) / model.sample_rate:.2f}s) <- {text}", flush=True)
    print("done", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
