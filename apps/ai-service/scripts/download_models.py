#!/usr/bin/env python3
"""Pre-download InsightFace buffalo_l model pack.

Targets ``<root>/models/buffalo_l/`` mirroring the FaceAnalysis convention.
Skips download if all expected ONNX files are already present and non-empty.

Usage::

    python scripts/download_models.py --root /app/models
    python scripts/download_models.py --root /app/models --force   # re-download
"""

from __future__ import annotations

import argparse
import io
import sys
import time
import zipfile
from pathlib import Path

BUFFALO_L_URL = "https://github.com/deepinsight/insightface/releases/download/v0.7/buffalo_l.zip"
EXPECTED_FILES = [
    "det_10g.onnx",
    "w600k_r50.onnx",
    "2d106det.onnx",
    "genderage.onnx",
]


def _target_dir(root: Path, name: str) -> Path:
    return root / name

def _all_present(target: Path) -> bool:
    if not target.exists():
        return False
    for f in EXPECTED_FILES:
        path = target / f
        if not path.exists() or path.stat().st_size == 0:
            return False
    return True


def ensure_models(
    root: str,
    name: str = "buffalo_l",
    url: str | None = None,
    force: bool = False,
    retries: int = 3,
    backoff: float = 5.0,
) -> Path:
    """Ensure the model pack is present on disk.  Returns the pack directory."""
    import requests  # type: ignore[import-untyped]

    target = _target_dir(Path(root), name)
    if not force and _all_present(target):
        print(f"[skip] {target} already contains all expected models.")
        return target

    target.mkdir(parents=True, exist_ok=True)
    url = url or BUFFALO_L_URL
    last_exc: Exception | None = None

    for attempt in range(1, retries + 1):
        try:
            print(f"[download] {url} (attempt {attempt}/{retries})")
            resp = requests.get(url, stream=True, timeout=30)
            resp.raise_for_status()
            buf = io.BytesIO()
            for chunk in resp.iter_content(chunk_size=1 << 20):
                buf.write(chunk)
            buf.seek(0)
            print(f"[unzip] extracting to {target}")
            with zipfile.ZipFile(buf) as zf:
                zf.extractall(target)
            print(f"[done] models ready at {target}")
            return target
        except Exception as exc:  # noqa: BLE001
            last_exc = exc
            print(f"[warn] attempt {attempt} failed: {exc}", file=sys.stderr)
            if attempt < retries:
                wait = backoff * attempt
                print(f"[wait] retrying in {wait:.0f}s …")
                time.sleep(wait)

    raise RuntimeError(f"Failed to download buffalo_l after {retries} attempts") from last_exc


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", default="/app/models", help="InsightFace models root")
    parser.add_argument("--name", default="buffalo_l", help="Pack name")
    parser.add_argument("--url", default=None, help="Override download URL")
    parser.add_argument("--force", action="store_true", help="Re-download even if present")
    args = parser.parse_args(argv)
    try:
        ensure_models(args.root, args.name, url=args.url, force=args.force)
        return 0
    except Exception as exc:  # noqa: BLE001
        print(f"[error] {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
