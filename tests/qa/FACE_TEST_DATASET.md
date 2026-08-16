# SEMS — Face Recognition Test Dataset Strategy

| | |
|---|---|
| **System** | SEMS AI Face Service (FastAPI + InsightFace `buffalo_l` + OpenCV) |
| **Pipeline Under Test** | `POST /api/v1/faces/detect|align|embed|match|register`, `GET/DELETE /faces/{person_id}`, `POST /api/v1/verify/attendance` |
| **Engine** | `InsightFaceEngine` — `det_size (640, 640)`, `det_threshold 0.5`, 512-dim embeddings (`embedding_dim: 512`) |
| **Liveness** | `BlinkLivenessDetector` — EAR from 106-point landmarks (`LEFT_EYE_106 = (33..38)`, `RIGHT_EYE_106 = (87..92)`); hysteresis `EAR <= 0.23` closed / `>= 0.26` recovered; `min_closed_frames 1`, `min_frames 3` |
| **Matching** | Cosine similarity, `match_threshold: 0.5`, `max_candidates: 5` |
| **Reference** | `FACE_TEST_DATASET.md` v1.0 — datasets versioned under `tests/face/datasets/` |
| **Last Updated** | 2026-08-12 |

---

## 1. Objectives

1. Define a **balanced, demographically diverse** gallery and probe set so accuracy metrics are representative of the THDC workforce.
2. Provide **anti-spoof vectors** (print, screen replay, 3D mask, deepfake) that must be classified `spoof` or `undetermined` — never `live` with a false identity.
3. Fix a **threshold-tuning protocol** against a held-out set so `match_threshold` changes are evidence-based.
4. Establish image-quality acceptance criteria (blur, size, lighting) consistent with `BlinkLivenessDetector`'s per-frame checks.
5. Document compliance targets (accuracy, bias, retention) for release sign-off.

---

## 2. Dataset Structure & Versioning

```
tests/face/datasets/
  v1.0/
    gallery/                  # enrolled identities
      subjects/{subject_id}/  # 3–5 enrollment images each
    probes/
      genuine/                # same-subject test images (blinks present)
      impostor/               # other-subject / unknown faces
    spoof/
      print/                  # printed photos (open & closed eyes)
      screen/                 # display replay captures
      mask_3d/                # 3D-printed / silicone mask attempts
      deepfake/               # GAN-swapped videos → sampled frames
    synthetic/                # programmatically generated variants
    manifest.csv              # per-file metadata: subject, split, label, liveness intent
```

Each dataset directory ships a `manifest.csv` with columns:
`path, subject_id, split (train/val/test/holdout), intent (enroll/genuine/impostor/spoof_print/spoof_screen/spoof_mask/spoof_deepfake), liveness_expected (live/spoof/undetermined), lighting, quality_flags, source`

**Holdout rule:** the `holdout` split is never used for threshold tuning; it is reserved for final FRR/FAR reporting.

---

## 3. Demographics & Gallery Benchmarks

### 3.1 Target distribution (per gallery set of ≥ 200 subjects)

| Dimension | Strata | Minimum Share |
|---|---|---|
| Gender | Female / Male / Other | 40% / 40% / 5%+ |
| Age band | 20–30 / 31–40 / 41–50 / 51+ | ≥ 15% each |
| Skin tone (Fitzpatrick) | I–II / III–IV / V–VI | ≥ 25% each |
| Eyewear | None / glasses / contacts | ≥ 10% glasses |
| Facial hair | None / mustache / beard | ≥ 10% combined |
| Headgear | None / religious (hijab, turban) / hat | ≥ 5% |
| Lighting | Indoor (office) / outdoor / low-light | ≥ 20% low-light |

### 3.2 Enrollment quality per subject

| Attribute | Requirement |
|---|---|
| Enrollment images | 3–5 per subject, varied: frontal, ±15° yaw, different lighting |
| Face bbox size | ≥ 40 px min dimension (`liveness_min_face_size`) |
| Blur (Laplacian variance) | ≥ 100.0 per frame (`liveness_min_blur_variance`) |
| Eye corner distance | ≥ 8.0 px (`liveness_min_eye_distance`) |
| Detection confidence | ≥ 0.5 (`det_threshold`) |
| No occlusions | eyes unobstructed for liveness frames |

### 3.3 Gallery size benchmarks

| Gallery size | Use | Acceptance (FRR @ FAR 1e-3) |
|---|---|---|
| 50 | dev smoke | ≥ 99% identification accuracy |
| 200 | standard CI face test | ≥ 98% |
| 500 | threshold-tuning set | ≥ 97% |
| 1 000+ | capacity/stress | ≥ 95% (latency measured too) |

**Note:** current `storage_backend: "json"` (local `faces.json`) is for dev; production targets pgvector (`embedding_dim 512`) per `V5__Face_Recognition_Schema.sql` — scale tests must run on the pgvector backend.

---

## 4. Anti-Spoof & Liveness Test Vectors

The `BlinkLivenessDetector` flow:
1. Per-frame static checks — no face, low `det_score`, face too small, too blurry, eyes too small → immediate `spoof` with reasons.
2. `< min_frames` (3) → `undetermined` (identity still verified).
3. Blink detection via EAR hysteresis — `count_blinks(ears, ear_threshold=0.23, ear_recovery=0.26, min_closed_frames=1)`; ≥ 1 blink → `live`, else `spoof` (`no_blink_detected`).

### 4.1 Liveness vector matrix (all must be classified `spoof` or `undetermined`)

| Vector ID | Attack Type | Construction | Expected | Reasons (subset) |
|---|---|---|---|---|
| SP-01 | Photo print, eyes open | High-res print, still camera | `spoof` | `no_blink_detected` |
| SP-02 | Photo print, eyes closed | Print, subject eyes closed | `spoof` | `no_blink_detected` |
| SP-03 | Photo with eye cutouts | Print with cutouts over a moving face | `spoof` | `no_blink_detected` / `frame_*_no_face` |
| SP-04 | Phone screen replay (video) | Video of genuine blink loop on phone | `spoof` | `frame_*_too_blurry` (Moiré) / `no_blink_detected` |
| SP-05 | Tablet screen replay | Higher-res display | `spoof` | `frame_*_too_blurry` / `no_blink_detected` |
| SP-06 | Printed-face screen photo | Print photographed on screen | `spoof` | `frame_*_too_blurry` |
| SP-07 | 3D mask | Rigid mask of a subject | `spoof` | `no_blink_detected` |
| SP-08 | Deepfake swap | GAN face swap video, sampled 16 frames | `spoof` | `no_blink_detected` (no physiologic blink) |
| SP-09 | Blurred genuine person | Real person, strong motion blur | `spoof` | `frame_*_too_blurry` |
| SP-10 | Partially cropped face | Face cut at frame edge | `spoof` | `frame_*_face_too_small` / `no_landmarks_for_ear` |
| SP-11 | Eyes closed throughout | Genuine person, eyes shut | `spoof` | `no_blink_detected` |
| SP-12 | Sunglasses | Genuine person with opaque sunglasses | `spoof` | `frame_*_eyes_too_small` / `no_landmarks_for_ear` |

### 4.2 Genuine vectors (must be `live`)

| Vector ID | Scenario | Expected |
|---|---|---|
| GN-01 | Natural blink (≥ 1 in 16 frames) | `live`, `blinks_detected >= 1` |
| GN-02 | Double blink | `live` |
| GN-03 | Blink with mild head movement | `live` |
| GN-04 | Slow blink | `live` (closed run ≥ `min_closed_frames`) |
| GN-05 | Partial blink (hysteresis band) | `undetermined` or `spoof` per hysteresis — record actual |
| GN-06 | Only 2 frames captured | `undetermined` (identity still verified) |

### 4.3 Acceptance thresholds (holdout set)

| Metric | Target |
|---|---|
| Spoof rejection rate (all SP vectors) | ≥ 98% |
| Genuine acceptance rate (GN vectors) | ≥ 95% |
| Attack success (spoof → `live` + matched identity) | **0 tolerated** — release blocker |
| `undetermined` rate on genuine, well-lit | ≤ 5% |

---

## 5. Edge Cases & Quality Metrics

### 5.1 Image-quality scoring (pre-AI)

Reject or flag before the model when:

| Check | Threshold | Config ref |
|---|---|---|
| File size | > 10 MB | `max_image_bytes` / servlet `max-file-size` |
| Face size | min bbox dim < 40 px | `liveness_min_face_size` |
| Blur | Laplacian variance < 100.0 | `liveness_min_blur_variance` |
| Eye distance | eye-corner distance < 8.0 px | `liveness_min_eye_distance` |
| Detection confidence | < 0.5 | `det_threshold` |

### 5.2 Edge-case test table

| ID | Case | Expected |
|---|---|---|
| EDGE-01 | No face in image | 422 `FaceRecognitionException` (`frame_0_no_face`); no enrollment |
| EDGE-02 | Multiple faces | 422 or primary-face selection per configured behavior; document decision |
| EDGE-03 | Very low resolution (e.g., 32×32) | 422 (face too small / blur) |
| EDGE-04 | Extreme yaw (> 60°) | Match fails or low confidence; never false positive |
| EDGE-05 | Face rotated 90° | 422 or low confidence |
| EDGE-06 | Backlit / silhouette | `spoof` via `frame_*_too_blurry` or `undetermined` |
| EDGE-07 | Identical twins | Both may match (embedding distance < threshold) — record; consider lowering threshold at policy level |
| EDGE-08 | Person with mask (COVID) | `frame_*_eyes_too_small`-style rejection; document |
| EDGE-09 | Extreme age change (enroll vs 20-yr-later) | Expected FAR increase; re-enrollment policy |
| EDGE-10 | Glasses on in probe only | Match typically still passes; if fails, re-enrollment workflow |

---

## 6. Threshold Tuning Protocol

`match_threshold` (cosine) defaults to `0.5`. Changing it must follow this protocol:

1. **Pick the tuning set** — `split=train + val` from the 500-subject benchmark (never `holdout`).
2. **Score all pairs** — genuine same-subject pairs and impostor cross-subject pairs through `embed()` + cosine.
3. **Plot the ROC / DET curve** — for thresholds 0.2 → 0.8 step 0.05, compute FRR and FAR.
4. **Select operating point** — the highest threshold achieving FAR ≤ 1e-3 on the val set (attendance/matching) while keeping FRR ≤ 2% for enrollment-time one-shot match.
5. **Validate on `holdout`** — report final FRR/FAR; if holdout degrades > 20% relative to val, the tuning set is overfit — audit for subject leakage (same subject in train and val).
6. **Record** — update `config.py` (`MATCH_THRESHOLD`) and log the decision + curves in `tests/face/reports/threshold_<version>.md`.

**Per-request override:** the API accepts `threshold` on `POST /api/v1/face/match` (see `FaceRecognitionController.matchFace`). Test cases FACE-010 rely on this to verify stricter matching.

---

## 7. Accuracy & Compliance Targets

| Metric | Target | Source |
|---|---|---|
| Identification (top-1) @ gallery 200 | ≥ 98% | Section 3.3 |
| FRR @ FAR 1e-3 (verification) | ≤ 2% | holdout |
| FAR @ threshold 0.5 | ≤ 1e-3 | holdout |
| Spoof rejection | ≥ 98% | Section 4.3 |
| Cross-demographic accuracy gap (worst vs best stratum) | ≤ 3% | Section 3.1 audit — bias gate |
| PII / biometric retention | delete on `DELETE /faces/{person_id}`; audit trail in `audit_logs` | SECURITY_TEST_PLAN.md §9 |
| Consent records | enrollment log with `registrationSource` + timestamp (`face_registered_at`) | `FaceStatusResponse` |

---

## 8. Synthetic Data Strategy

| Use | Method | Guardrails |
|---|---|---|
| Fill demographic strata | StyleGAN/insightface-render synthetic faces | Only for *unit* and *pipeline* tests, **never** for tuning or holdout accuracy claims |
| Augment genuine set | Elastic transformations, brightness/contrast jitter, slight blur | Keep real-subject test set ≥ 60% of any reported metric |
| Negative testing | Distorted/fused embeddings | Verify `match` rejects malformed 512-d vectors |

Synthetic additions must be tagged `source=synthetic` in `manifest.csv`; accuracy reports must disaggregate real vs synthetic.

---

## 9. Test Execution

| Phase | Dataset | Tooling | Exit |
|---|---|---|---|
| Unit (pytest) | 5 synthetic subjects | `FakeFaceEngine` | `BlinkLivenessDetector` state machine + `count_blinks` hysteresis covered |
| Pipeline CI | 50-subject gallery | `FaceService` + real `InsightFaceEngine` on CPU | FACE-008…015 + liveness vectors SP/GN green |
| QA accuracy | 500-subject benchmark | threshold protocol §6 | FRR/FAR report |
| Capacity | 1 000+ pgvector | k6 `face.js` + batch runner | latency SLO + accuracy ≥ 95% |

---

## 10. Reporting

Every release includes `tests/face/reports/<version>.md` with:

- Gallery size, demographic coverage table (per §3.1)
- ROC/DET curve, chosen threshold, holdout FRR/FAR
- Spoof-vector pass matrix (SP-01…12), genuine matrix (GN-01…06)
- Bias audit (accuracy by stratum; gap ≤ 3%)
- Known limitations and re-enrollment policy recommendations
