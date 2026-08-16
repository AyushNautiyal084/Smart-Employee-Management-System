#!/usr/bin/env bash
# ============================================================
# SEMS Regression Test Suite Runner
#
# Executes the regression suite across backend, frontend, and
# AI service layers at the requested priority level.
#
# Usage:
#   ./run_regression.sh [p1|p2|p3|nightly|full] [--backend] [--frontend] [--ai]
#
# Priority levels:
#   p1        Priority 1 — core critical (default, run on every PR)
#   p2        Priority 1 + 2 — feature verification (release branches)
#   p3        Priority 1 + 2 + 3 — edge cases & DB integrity
#   nightly   Alias for p3
#   full      Alias for p3
#
# Layer filters:
#   --backend   Only run backend (Maven/JUnit) tests
#   --frontend  Only run frontend (Vitest) tests
#   --ai        Only run AI service (pytest) tests
#
# Exit code is non-zero if any layer's tests fail.
# ============================================================
set -uo pipefail

# ---- Root of the monorepo ----
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

PRIORITY="${1:-p1}"
RUN_BACKEND=1
RUN_FRONTEND=1
RUN_AI=1

for arg in "$@"; do
  case "$arg" in
    --backend) RUN_FRONTEND=0; RUN_AI=0 ;;
    --frontend) RUN_BACKEND=0; RUN_AI=0 ;;
    --ai) RUN_BACKEND=0; RUN_FRONTEND=0 ;;
  esac
done

BACKEND_GROUPS=""
FRONTEND_GREP=""
AI_MARKER=""

case "$PRIORITY" in
  p1)
    BACKEND_GROUPS="regression-p1"
    FRONTEND_GREP="P1"
    AI_MARKER="regression_p1"
    ;;
  p2)
    BACKEND_GROUPS="regression-p1,regression-p2"
    FRONTEND_GREP="P1|P2"
    AI_MARKER="regression_p1 or regression_p2"
    ;;
  p3|nightly|full)
    BACKEND_GROUPS="regression-p1,regression-p2,regression-p3"
    FRONTEND_GREP="P1|P2|P3"
    AI_MARKER="regression"
    ;;
  *)
    echo "Unknown priority '$PRIORITY'. Use p1, p2, p3, nightly, or full." >&2
    exit 2
    ;;
esac

echo "================================================"
echo "  SEMS Regression Suite — priority: $PRIORITY"
echo "  Started: $(date -u '+%Y-%m-%d %H:%M:%S UTC')"
echo "================================================"

FAILURES=0

run_backend() {
  echo
  echo "---- [1/3] Backend (Maven/JUnit5) ----"
  if [ -f apps/backend/pom.xml ]; then
    mvn -f apps/backend/pom.xml test \
      -Dgroups="$BACKEND_GROUPS" \
      -DfailIfNoTests=false \
      -q
    local rc=$?
    if [ $rc -ne 0 ]; then
      echo "BACKEND FAILED (exit $rc)"
      FAILURES=$((FAILURES + 1))
    else
      echo "Backend regression [$BACKEND_GROUPS] PASSED"
    fi
  else
    echo "apps/backend/pom.xml not found — skipping"
  fi
}

run_frontend() {
  echo
  echo "---- [2/3] Frontend (Vitest) ----"
  if [ -f apps/frontend/package.json ]; then
    (cd apps/frontend && npx vitest run \
      --reporter=dot \
      --grep="$FRONTEND_GREP")
    local rc=$?
    if [ $rc -ne 0 ]; then
      echo "FRONTEND FAILED (exit $rc)"
      FAILURES=$((FAILURES + 1))
    else
      echo "Frontend regression [$FRONTEND_GREP] PASSED"
    fi
  else
    echo "apps/frontend/package.json not found — skipping"
  fi
}

run_ai() {
  echo
  echo "---- [3/3] AI Service (pytest) ----"
  if [ -d apps/ai-service ]; then
    (cd apps/ai-service && python -m pytest tests/ \
      -m "$AI_MARKER" \
      -q \
      --tb=short)
    local rc=$?
    if [ $rc -ne 0 ]; then
      echo "AI SERVICE FAILED (exit $rc)"
      FAILURES=$((FAILURES + 1))
    else
      echo "AI service regression [$AI_MARKER] PASSED"
    fi
  else
    echo "apps/ai-service not found — skipping"
  fi
}

if [ $RUN_BACKEND -eq 1 ]; then run_backend; fi
if [ $RUN_FRONTEND -eq 1 ]; then run_frontend; fi
if [ $RUN_AI -eq 1 ]; then run_ai; fi

echo
echo "================================================"
echo "  Regression summary — priority: $PRIORITY"
if [ $FAILURES -eq 0 ]; then
  echo "  ALL LAYERS PASSED"
else
  echo "  $FAILURES layer(s) FAILED"
fi
echo "  Finished: $(date -u '+%Y-%m-%d %H:%M:%S UTC')"
echo "================================================"

exit $FAILURES
