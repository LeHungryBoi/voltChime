"""Package a generated OBY Japanese variant folder into a VoltChime-importable .zip voice pack.

Usage:
  python package_voice_pack.py plain_rf40
  python package_voice_pack.py v1_plain_rf40 --id oby_ja --name "OBY (Japanese)"
"""

from __future__ import annotations

import argparse
import json
import zipfile
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
VARIANT_ROOT = REPO_ROOT / "OBY voice" / "Japanese line"
PACK_ROOT = REPO_ROOT / "OBY voice" / "packs"
LEVELS = [0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("variant", help="variant folder name under 'OBY voice/Japanese line' (or a path)")
    parser.add_argument("--id", default="oby_ja")
    parser.add_argument("--name", default="OBY (Japanese)")
    parser.add_argument("--author", default="VoltChime")
    parser.add_argument("--language", default="ja")
    parser.add_argument("--description", default="OBY character voice (Japanese), cloned with Irodori-TTS.")
    parser.add_argument("--out", default=None, help="output zip path (default: OBY voice/packs/<id>.zip)")
    args = parser.parse_args()

    src = Path(args.variant)
    if not src.is_absolute():
        src = VARIANT_ROOT / args.variant
    if not src.is_dir():
        raise SystemExit(f"variant folder not found: {src}")

    missing = [lvl for lvl in LEVELS[1:] if not (src / f"ja_{lvl}.mp3").is_file()]
    if missing:
        raise SystemExit(f"missing clips for levels {missing} in {src}")

    manifest = {
        "formatVersion": 1,
        "id": args.id,
        "name": args.name,
        "author": args.author,
        "version": "1.0",
        "language": args.language,
        "description": args.description,
    }
    out_path = Path(args.out) if args.out else PACK_ROOT / f"{args.id}.zip"
    out_path.parent.mkdir(parents=True, exist_ok=True)

    entries: list[tuple[Path, str]] = []
    for lvl in LEVELS:
        clip = src / f"ja_{lvl}.mp3"
        if clip.is_file():
            entries.append((clip, f"{args.id}/{lvl}.mp3"))
        elif lvl == 0:
            continue  # 0.mp3 is optional
    entries.append((src / "ja_100.mp3", f"{args.id}/charging/100.mp3"))

    with zipfile.ZipFile(out_path, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.writestr(f"{args.id}/manifest.json", json.dumps(manifest, ensure_ascii=False, indent=2) + "\n")
        for path, arcname in entries:
            zf.write(path, arcname)

    size_mb = out_path.stat().st_size / (1024 * 1024)
    with zipfile.ZipFile(out_path) as zf:
        names = zf.namelist()
    if len(names) > 120 or size_mb > 50:
        raise SystemExit("pack exceeds VoltChime limits (50 MB / 120 entries)")
    print(f"wrote {out_path} ({size_mb:.2f} MB, {len(names)} entries)")
    for name in names:
        print(" ", name)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
