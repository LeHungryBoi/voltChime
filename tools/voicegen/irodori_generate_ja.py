"""Render the OBY Japanese battery lines by cloning the OBY reference sample with Irodori-TTS v5.

Run through tools/voicegen/irodori.ps1 (sets local caches/env vars and the venv).
The MeanFlow checkpoint is used because it generates in 4 steps instead of 40, which
matters on this CPU-only machine.

Output: "OBY voice/Japanese line/ja_<level>.wav" for 0, 10, ..., 100.
"""

from __future__ import annotations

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
REF_WAV = REPO_ROOT / "tools" / "Irodori-TTS" / ".local" / "work" / "ref" / "oby_ref.wav"
OUT_DIR = REPO_ROOT / "OBY voice" / "Japanese line"

# MeanFlow: 4 sampling steps, same cloning/tags/style support, no Voice caption needed.
CHECKPOINT_REPO = "Aratako/Irodori-TTS-v5-Small-MF"

# Matches TtsLanguage.JA.buildPhrase (see docs/VOICE_SCRIPTS.md): kana number, no は/です.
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

# Delivery tag (not spoken); Irodori expects English tags even for Japanese text.
DELIVERY_TAG = "[casual, conversational]"


def main() -> int:
    if not REF_WAV.exists():
        print(f"missing reference wav: {REF_WAV}", file=sys.stderr)
        return 1
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    only = {int(a) for a in sys.argv[1:]} if len(sys.argv) > 1 else None

    print(f"loading {CHECKPOINT_REPO} (first run downloads the checkpoint)...", flush=True)
    checkpoint = download_hf_checkpoint(CHECKPOINT_REPO)
    runtime = InferenceRuntime.from_key(
        RuntimeKey(checkpoint=str(checkpoint), model_device="cpu", codec_device="cpu")
    )

    for level, kana in JA_NUMS.items():
        if only is not None and level not in only:
            continue
        out = OUT_DIR / f"ja_{level}.wav"
        if out.exists():
            print(f"[{level}%] skip existing {out.name}", flush=True)
            continue
        text = f"{DELIVERY_TAG}バッテリー残量{kana}パーセント"
        t0 = time.time()
        result = runtime.synthesize(
            SamplingRequest(text=text, ref_wav=str(REF_WAV)),
            log_fn=None,
        )
        save_wav(str(out), result.audios[0], result.sample_rate)
        print(
            f"[{level}%] {out.name} in {time.time() - t0:.1f}s (seed {result.used_seed}) <- {text}",
            flush=True,
        )
    print("done", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
