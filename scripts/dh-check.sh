#!/usr/bin/env bash
# Does the End hold up with Distant Horizons and C2ME? Flies over End nobody has generated yet (client/DistantTour) with
# Distant Horizons' generator going flat out round the player, and fails on a crash, a world-gen error, or no distant land.
# Then leaves with the land half made, which must save and close. Usage: scripts/dh-check.sh [both|dh|c2me|none ...]
# (no argument: both). About 4 minutes each; screenshots in run-tour/screenshots/. DH_STOPS=distant-quit runs only the
# leaving, DH_STOPS=distant-stand one long look at the far land from beside an Eyrie.
# DH_MODE=INTERNAL_SERVER has Distant Horizons ask the server for whole chunks instead of running the features itself.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -d run-smoke/world ] || ./gradlew runSmokeTest -PsmokeOnly=benchmark --console=plain
mkdir -p run-tour/config
fail=0
for pair in "${@:-both}"; do
  case $pair in
    both) args="-PwithDh -PwithC2me" ;;
    dh) args="-PwithDh" ;;
    c2me) args="-PwithC2me" ;;
    none) args="" ;;
    *) echo "not a set of mods: $pair (both, dh, c2me or none)"; exit 2 ;;
  esac
  rm -rf run-tour/saves/tour run-tour/crash-reports run-tour/config/DistantHorizons.toml
  # No holding back for a slow server or a fast player, and its progress in the log. It fills in the other settings itself.
  cat > run-tour/config/DistantHorizons.toml <<TOML
[common.worldGenerator]
showGenerationProgress = "LOG"
limitIfServerUnhealthy = false
pauseIfMovingQuickly = false
chunkGeneratorMode = "${DH_MODE:-FEATURES}"
[common.multiThreading]
numberOfThreads = 4
[client.advanced.graphics.quality]
lodChunkRenderDistanceRadius = 64
TOML
  log="run-tour/distant-$pair.log"
  ENDOVERHAUL_TOUR_ONLY="${DH_STOPS:-distant}" xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runTourClient $args -PtourHeap=5g --console=plain > "$log" 2>&1 || true
  why=""
  grep -q "TOUR DONE" "$log" || why="the flight never finished"
  [ -z "$(ls run-tour/crash-reports 2>/dev/null)" ] || why="crash report: $(ls run-tour/crash-reports)"
  # Any stack trace through our own code but for the tour's, and any error logged but for the missing sound card's.
  # (No grep -q after a pipe: it quits at its first match, and pipefail then takes a flood of errors for none.)
  if grep -E "^\s+at .*endoverhaul" "$log" | grep -v "ClientTour" > /dev/null; then why="${why:-errors in our code, see $log}"; fi
  if grep -E "/(ERROR|FATAL)\]" "$log" | grep -v "SoundEngine" > /dev/null; then why="${why:-errors logged, see $log}"; fi
  grep -q "BUILD SUCCESSFUL" "$log" || why="${why:-the game did not close by itself, see $log}"
  if [ -z "${DH_STOPS:-}" ] && [[ $args == *withDh* ]] && ! find run-tour/saves/tour/DIM1/data -name DistantHorizons.sqlite -size +1000k | grep . > /dev/null; then why="${why:-Distant Horizons made next to no End}"; fi
  if [ -n "$why" ]; then echo "$pair: FAILED, $why"; fail=1; else echo "$pair: OK"; fi
done
exit $fail
