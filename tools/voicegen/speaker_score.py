"""Speaker-similarity scoring for OBY Japanese voice-clone clips.

Model: microsoft/wavlm-base-plus-sv (WavLM Base+ speaker verification, XVector head),
run on CPU. This is an external Microsoft model from Hugging Face chosen for ranking; it
is not part of Irodori-TTS. See tools/voicegen/README.md for provenance, cache location
and caveats. Each clip is decoded, mixed to mono, resampled to 16 kHz, embedded into a
512-d x-vector, and scored by cosine similarity against the clean OBY Japanese reference
(`oby_ref_clean.wav`: the two real OBY speech segments joined with 0.25 s gaps, no AI
watermark). The reference wav is an untracked local scratch file in
tools/Irodori-TTS/.local/work/ref (rebuilt by irodori_generate_ja.py).

Run through the Irodori wrapper (sets HF cache/proxy env; wrapper cwd is tools/Irodori-TTS):
  .\\tools\\voicegen\\irodori.ps1 "..\\..\\tools\\voicegen\\speaker_score.py"
"""

import argparse
import json
import time
from datetime import datetime, timezone
from pathlib import Path

import numpy as np
import soundfile as sf
import torch
import torchaudio.functional as TAF
from transformers import AutoFeatureExtractor, WavLMForXVector

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_ROOT = REPO_ROOT / "voice-material" / "OBY voice" / "Japanese line"
DEFAULT_WORK = REPO_ROOT / "tools" / "Irodori-TTS" / ".local" / "work"
DEFAULT_OBY_REF = DEFAULT_WORK / "ref" / "oby_ref_clean.wav"
DEFAULT_OUT = DEFAULT_WORK / "scores_clean.json"
DEFAULT_MODEL = "microsoft/wavlm-base-plus-sv"
TARGET_SR = 16000
AUDIO_EXTS = {".mp3", ".wav"}


def load_mono_16k(path: Path) -> tuple[np.ndarray, float, int]:
    """Decode an audio file to 16 kHz mono float32. Returns (waveform, original_duration_s, original_sr)."""
    try:
        data, sr = sf.read(str(path), dtype="float32", always_2d=True)
    except Exception:
        # torchaudio fallback for files libsndfile cannot decode
        import torchaudio

        wav, sr = torchaudio.load(str(path))
        data = wav.transpose(0, 1).contiguous().numpy()
    mono = data.mean(axis=1).astype(np.float32)
    orig_duration = len(mono) / sr
    if sr != TARGET_SR:
        mono = TAF.resample(torch.from_numpy(mono), sr, TARGET_SR).numpy().astype(np.float32)
    return mono, orig_duration, sr


class SpeakerEmbedder:
    def __init__(self, model_id: str):
        self.feature_extractor = AutoFeatureExtractor.from_pretrained(model_id)
        self.model = WavLMForXVector.from_pretrained(model_id)
        self.model.eval()

    @staticmethod
    def _normalize(emb: torch.Tensor) -> np.ndarray:
        emb = emb.reshape(-1, emb.shape[-1]).float()
        emb = torch.nn.functional.normalize(emb, dim=-1)
        return emb.squeeze(0).numpy().astype(np.float32)

    @torch.inference_mode()
    def embed(self, waveforms: list[np.ndarray]) -> list[np.ndarray]:
        """Embed a list of 16 kHz mono waveforms, batching same-length audio together."""
        out: list[np.ndarray] = [None] * len(waveforms)  # type: ignore[list-item]
        # Group by exact length so batches need no padding/attention mask.
        groups: dict[int, list[int]] = {}
        for i, w in enumerate(waveforms):
            groups.setdefault(len(w), []).append(i)
        for idxs in groups.values():
            batch = [waveforms[i] for i in idxs]
            inputs = self.feature_extractor(
                batch, sampling_rate=TARGET_SR, return_tensors="pt"
            )
            x = inputs["input_values"]
            if "attention_mask" in inputs:
                emb = self.model(x, attention_mask=inputs["attention_mask"]).embeddings
            else:
                emb = self.model(x).embeddings
            for j, i in enumerate(idxs):
                out[i] = self._normalize(emb[j : j + 1])
        return out


def cosine(a: np.ndarray, b: np.ndarray) -> float:
    return float(np.dot(a, b))


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--root", type=Path, default=DEFAULT_ROOT)
    ap.add_argument("--ref-oby", type=Path, default=DEFAULT_OBY_REF)
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT)
    ap.add_argument("--model", default=DEFAULT_MODEL)
    args = ap.parse_args()

    t_start = time.perf_counter()
    torch.set_num_threads(max(1, torch.get_num_threads()))

    # Skip scratch/audition folders (e.g. _auditions) so only variant folders are ranked.
    files = sorted(
        p for p in args.root.rglob("*")
        if p.is_file()
        and p.suffix.lower() in AUDIO_EXTS
        and not any(part.startswith("_") for part in p.relative_to(args.root).parts)
    )
    if not files:
        print(f"No audio clips found under {args.root}", flush=True)
        return 1

    print(f"Loading {args.model} ...", flush=True)
    t0 = time.perf_counter()
    embedder = SpeakerEmbedder(args.model)
    load_s = time.perf_counter() - t0
    print(f"  model loaded in {load_s:.1f}s", flush=True)

    # Reference
    if not args.ref_oby.is_file():
        print(f"Missing reference (oby): {args.ref_oby}", flush=True)
        return 1
    ref_wav, ref_dur, ref_sr = load_mono_16k(args.ref_oby)
    refs = {
        "oby": {
            "path": str(args.ref_oby),
            "duration_s": ref_dur,
            "orig_sr": ref_sr,
            "name": "oby",
            "wav": ref_wav,
        }
    }

    # Decode all clips first so embedding batches can be formed across files.
    print(f"Decoding {len(files)} clips from {args.root} ...", flush=True)
    t0 = time.perf_counter()
    clip_meta = []
    all_wavs: list[np.ndarray] = [refs["oby"]["wav"]]
    for p in files:
        wav, dur, sr = load_mono_16k(p)
        rel = p.relative_to(args.root).as_posix()
        folder = p.parent.relative_to(args.root).as_posix()
        if folder == ".":
            folder = "(root)"
        clip_meta.append({"rel": rel, "folder": folder, "duration_s": round(dur, 3), "orig_sr": sr})
        all_wavs.append(wav)
    decode_s = time.perf_counter() - t0

    print(f"Computing embeddings for {len(all_wavs)} waveforms ...", flush=True)
    t0 = time.perf_counter()
    embs = embedder.embed(all_wavs)
    embed_s = time.perf_counter() - t0
    ref_emb = embs[0]

    clips = []
    for meta, emb in zip(clip_meta, embs[1:]):
        sim = cosine(emb, ref_emb)
        clips.append(
            {
                **meta,
                "ref": "oby",
                "similarity": round(sim, 5),
            }
        )

    # Per-folder aggregation
    folders: dict[str, list[dict]] = {}
    for c in clips:
        folders.setdefault(c["folder"], []).append(c)
    folder_summary = []
    for folder, items in folders.items():
        sims = np.array([c["similarity"] for c in items])
        durs = np.array([c["duration_s"] for c in items])
        folder_summary.append(
            {
                "folder": folder,
                "n": len(items),
                "ref": items[0]["ref"],
                "mean": round(float(sims.mean()), 5),
                "min": round(float(sims.min()), 5),
                "max": round(float(sims.max()), 5),
                "std": round(float(sims.std(ddof=0)), 5),
                "mean_duration_s": round(float(durs.mean()), 3),
            }
        )
    folder_summary.sort(key=lambda f: f["mean"], reverse=True)

    ranked = sorted(clips, key=lambda c: c["similarity"], reverse=True)
    top10 = ranked[:10]

    elapsed = time.perf_counter() - t_start
    result = {
        "model": args.model,
        "target_sr": TARGET_SR,
        "root": str(args.root),
        "created_utc": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "elapsed_s": round(elapsed, 1),
        "timing_s": {
            "model_load": round(load_s, 1),
            "decode_and_resample": round(decode_s, 1),
            "embedding": round(embed_s, 1),
        },
        "references": {
            k: {kk: vv for kk, vv in v.items() if kk != "wav"} for k, v in refs.items()
        },
        "clip_count": len(clips),
        "folders": folder_summary,
        "top10": top10,
        "clips": ranked,
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")

    # ---- Console report ----
    print()
    print(f"Model: {args.model} | clips: {len(clips)} | elapsed: {elapsed:.1f}s "
          f"(load {load_s:.1f}s, decode {decode_s:.1f}s, embed {embed_s:.1f}s)")
    print(f"Reference: oby={refs['oby']['duration_s']:.1f}s")
    print()
    print("Per-folder similarity (ranked by mean):")
    print(f"  {'folder':<28} {'n':>3} {'ref':<7} {'mean':>7} {'min':>7} {'max':>7} {'avg_dur':>8}")
    for f in folder_summary:
        print(f"  {f['folder']:<28} {f['n']:>3} {f['ref']:<7} {f['mean']:>7.3f} "
              f"{f['min']:>7.3f} {f['max']:>7.3f} {f['mean_duration_s']:>7.2f}s")
    print()
    print("Top 10 clips overall:")
    for i, c in enumerate(top10, 1):
        print(f"  {i:>2}. {c['similarity']:.4f}  {c['rel']}  ({c['duration_s']:.2f}s, ref={c['ref']})")
    print()
    print("Bottom 5 clips overall:")
    for c in ranked[-5:]:
        print(f"      {c['similarity']:.4f}  {c['rel']}  ({c['duration_s']:.2f}s, ref={c['ref']})")
    print()
    print(f"Full JSON saved to {args.out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
