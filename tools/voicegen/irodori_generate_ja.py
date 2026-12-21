"""Render OBY Japanese battery lines by cloning the OBY Japanese voice sample with Irodori-TTS v5.

Defaults match the recommended "plain faithful clone" variant: standard RF model, 40 steps,
speaker guidance 7, no delivery tag, Japanese reference sample.

Examples (run through tools/voicegen/irodori.ps1 or generate_oby_ja.ps1):
  irodori_generate_ja.py                          # all levels -> voice-material/OBY voice/Japanese line/plain_rf40
  irodori_generate_ja.py 30                       # only 30%
  irodori_generate_ja.py --variant v2_playful --tag "[playful, teasing]"
  irodori_generate_ja.py --ref segs --tag "[playful, breathy]" --style-caption "..." --seed 777
  irodori_generate_ja.py --model mf --steps 4 --variant mf_plain

--ref segs splits the clean Japanese sample into its speech segments (encoded separately) and
--ref clean joins those segments with 0.25 s gaps; both trim the silence gap.

Reference: the default `ja` ref is the clean 6.30 s trim `声音样本_oby_口胡日本bo_clean.wav`
(the raw upload `声音样本_oby_口胡日本bo.mp3` ends with a 1.70 s Chinese "此内容由 AI 生成"
watermark, 7.68-9.38 s, and must not be cloned from). Reference wavs are rebuilt from the clean
sample on every run so stale scratch files cannot leak back in.

Output: "voice-material/OBY voice/Japanese line/<variant>/ja_<level>.mp3" (48 kHz mono 128k) plus variant.json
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
OUT_ROOT = REPO_ROOT / "voice-material" / "OBY voice" / "Japanese line"
WAV_MASTER_ROOT = REPO_ROOT / "tools" / "Irodori-TTS" / ".local" / "work" / "wav_masters"
SAMPLES = REPO_ROOT / "voice-material" / "OBY voice" / "voice samples"
# Raw upload kept for provenance only: 9.64 s and ends with a 1.70 s Chinese AI watermark
# ("此内容由 AI 生成", 7.68-9.38 s) spoken by a higher-pitched female voice. Never clone from it.
RAW_SAMPLE = SAMPLES / "声音样本_oby_口胡日本bo.mp3"
# Clean trim (0-6.30 s) containing only the two OBY gibberish sentences.
JA_SAMPLE = SAMPLES / "声音样本_oby_口胡日本bo_clean.wav"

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
    # Katakana: after 残量, hiragana は would be parsed as the topic particle (wa) and the
    # "ha" of hachijuu gets swallowed ("...ryou wa chijuu paasento").
    80: "ハチジュウ",
    90: "きゅうじゅう",
    100: "ひゃく",
}


def _ffmpeg(*args: str) -> None:
    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg is required to prepare reference wavs")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *args], check=True)


def _build_clean_refs(ja_wav: Path, work_ref: Path) -> list[Path]:
    """Split the Japanese sample at long silences into speech segments and write clean refs."""
    import numpy as np
    import soundfile as sf

    data, sr = sf.read(str(ja_wav), dtype="float32")
    x = data if data.ndim == 1 else data.mean(axis=1)
    frame = int(0.02 * sr)
    hop = int(0.01 * sr)
    rms = np.array([np.sqrt(np.mean(x[i : i + frame] ** 2)) for i in range(0, len(x) - frame, hop)])
    active = rms > max(0.008, float(np.max(rms)) * 0.06)
    segments: list[tuple[float, float]] = []
    i = 0
    while i < len(active):
        if active[i]:
            j = last = i
            while j < len(active) and (active[j] or (j - last) * 0.01 < 0.25):
                if active[j]:
                    last = j
                j += 1
            start, end = i * 0.01, min(len(x) / sr, (last + 1) * 0.01 + frame / sr)
            if end - start > 0.15:
                segments.append((start, end))
            i = j
        else:
            i += 1
    if not segments:
        raise SystemExit("could not find speech segments in the Japanese reference")
    pieces = []
    seg_paths = []
    for k, (a, b) in enumerate(segments, 1):
        piece = x[max(0, int((a - 0.03) * sr)) : min(len(x), int((b + 0.03) * sr))]
        seg_path = work_ref / f"oby_ref_seg{k}.wav"
        sf.write(str(seg_path), piece, sr)
        seg_paths.append(seg_path)
        pieces.append(piece)
    gap = np.zeros(int(0.25 * sr), dtype=np.float32)
    clean = np.concatenate([p for pair in zip(pieces, [gap] * len(pieces)) for p in pair][:-1])
    sf.write(str(work_ref / "oby_ref_clean.wav"), clean, sr)
    return seg_paths


def ensure_refs() -> dict[str, object]:
    """Build the clean reference wavs from the trimmed OBY Japanese sample (rebuilt every run)."""
    work_ref = WORK_REF
    work_ref.mkdir(parents=True, exist_ok=True)
    ja = work_ref / "oby_ref.wav"
    ja_x3 = work_ref / "oby_ref_x3.wav"
    clean = work_ref / "oby_ref_clean.wav"
    _ffmpeg("-i", str(JA_SAMPLE), "-ac", "1", "-ar", "48000", str(ja))
    _ffmpeg(
        "-i", str(ja),
        "-filter_complex", "[0:a][0:a][0:a]concat=n=3:v=0:a=1",
        str(ja_x3),
    )
    # Drop stale segment wavs (the old contaminated reference produced a third "speech" segment).
    for stale in work_ref.glob("oby_ref_seg*.wav"):
        stale.unlink()
    segs = _build_clean_refs(ja, work_ref)
    if len(segs) != 2:
        raise SystemExit(
            f"expected 2 speech segments in the clean OBY sample ({JA_SAMPLE.name}), found {len(segs)}"
        )
    return {"ja": ja, "ja_x3": ja_x3, "clean": clean, "segs": segs}


def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("levels", nargs="*", type=int, help="levels to render (default: 0, 10, ..., 100)")
    parser.add_argument("--variant", default="plain_rf40", help="output subfolder under 'voice-material/OBY voice/Japanese line'")
    parser.add_argument("--model", choices=sorted(MODELS), default="rf")
    parser.add_argument("--ref", choices=["ja", "ja_x3", "clean", "segs"], default="ja")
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
    if args.ref == "segs":
        ref_desc = "; ".join(str(p) for p in refs["segs"])
        ref_kwargs = {"ref_wavs": [str(p) for p in refs["segs"]]}
    else:
        ref_wav = refs[args.ref]
        ref_desc = str(ref_wav)
        ref_kwargs = {"ref_wav": ref_desc}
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
        "reference_wav": ref_desc,
        "reference_source": JA_SAMPLE.name,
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
                **ref_kwargs,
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
