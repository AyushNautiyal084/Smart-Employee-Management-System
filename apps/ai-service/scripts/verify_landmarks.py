#!/usr/bin/env python3
"""Debug helper: project the 106-point landmarks over an image and save a visual.

Usage::

    python scripts/verify_landmarks.py path/to/face.jpg
"""

from __future__ import annotations

import argparse
import sys

import cv2

LEFT_EYE_106 = (33, 34, 35, 36, 37, 38)
RIGHT_EYE_106 = (87, 88, 89, 90, 91, 92)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("image", help="Path to a face image")
    parser.add_argument("--output", default="landmarks_debug.png")
    parser.add_argument("--model-root", default="/app/models")
    args = parser.parse_args(argv)

    img = cv2.imread(args.image)
    if img is None:
        print(f"Cannot read {args.image}", file=sys.stderr)
        return 1

    try:
        from insightface.app import FaceAnalysis  # type: ignore[import-not-found]

        app = FaceAnalysis(name="buffalo_l", root=args.model_root)
        app.prepare(ctx_id=-1, det_size=(640, 640))
    except ImportError:
        print("insightface not installed — cannot run verification", file=sys.stderr)
        return 1
    except Exception as exc:  # noqa: BLE001
        print(f"Failed to load model: {exc}", file=sys.stderr)
        return 1

    faces = app.get(img)
    if not faces:
        print("No face detected")
        return 1

    out = img.copy()
    for f in faces:
        lm = getattr(f, "landmark_2d_106", None)
        if lm is None:
            print("landmark_2d_106 not available", file=sys.stderr)
            return 1
        for pt in lm.astype(int):
            cv2.circle(out, tuple(pt), 1, (0, 255, 0), -1)
        for idx in LEFT_EYE_106 + RIGHT_EYE_106:
            pt = tuple(lm[idx].astype(int))
            cv2.circle(out, pt, 3, (0, 0, 255), 1)

    cv2.imwrite(args.output, out)
    print(f"Saved debug image to {args.output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
