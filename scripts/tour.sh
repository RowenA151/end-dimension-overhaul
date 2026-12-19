#!/usr/bin/env bash
# Screenshot tour of a freshly generated world, without a person at the keyboard (see client/ClientTour).
# Generates the world with the smoke test, copies it to run-tour/saves/tour and runs the client under Xvfb.
# Usage: scripts/tour.sh [stop-prefix ...]   e.g. scripts/tour.sh dome rough biome   (no prefix: every stop)
# Screenshots land in run-tour/screenshots/. Keep an existing tour world with TOUR_KEEP_WORLD=1.
# TOUR_GRADLE_ARGS=-PwithIris runs the client with Iris and Sodium (a shader pack: run-tour/shaderpacks + config/iris.properties).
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
