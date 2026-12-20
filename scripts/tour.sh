#!/usr/bin/env bash
# Screenshot tour of a freshly generated world, without a person at the keyboard (see client/ClientTour).
# Generates the world with the smoke test, copies it to run-tour/saves/tour and runs the client under Xvfb.
# Usage: scripts/tour.sh [stop-prefix ...]   e.g. scripts/tour.sh dome rough biome   (no prefix: every stop)
# Screenshots land in run-tour/screenshots/. Keep an existing tour world with TOUR_KEEP_WORLD=1.
# TOUR_GRADLE_ARGS=-PwithIris runs the client with Iris and Sodium (a shader pack: run-tour/shaderpacks + config/iris.properties).
# A prefix may be a comma list (one client launch for all its stops, in tour order), e.g. scripts/tour.sh pk,storm,sight;
# the pk stops line up our glowing mobs, Hoard Crystal and particles for checks under a real pack (docs/14, Iris row).
# -PtourHeap=3g raises the client's capped heap (2200m) for a heavy pack.
set -euo pipefail
cd "$(dirname "$0")/.."
if [ "${TOUR_KEEP_WORLD:-0}" != 1 ] || [ ! -d run-tour/saves/tour ]; then
  ./gradlew runSmokeTest --console=plain
  rm -rf run-tour/saves/tour
fi
run() {
  # TOUR_GRADLE_ARGS: extra Gradle arguments for the client, e.g. TOUR_GRADLE_ARGS=-PwithIris.
  ENDOVERHAUL_TOUR_ONLY="${1:-}" xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runTourClient --console=plain ${TOUR_GRADLE_ARGS:-}
}
if [ $# -eq 0 ]; then run; else for p in "$@"; do run "$p"; done; fi
