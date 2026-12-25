#!/usr/bin/env bash
# The End under real Iris shader packs, with or without Distant Horizons: runs the screenshot tour once per pack.
# Usage: scripts/shader-check.sh PACK[+dh] ...   PACK is a zip's path, or "none" (Iris and Sodium, no pack). "+dh" adds
# Distant Horizons. SHADER_STOPS picks the tour's stops; SHADER_JOBS runs that many at once (each about 4 GB).
# SHADER_SIZE is the shots' size, SHADER_VIEW the chunks drawn. TOUR_KEEP_WORLD=1 keeps the run's world, and the far land already made in it.
# Packs are never committed: download them from Modrinth. Each run has its own folder, run-tour-<pack>, with its shots in
# screenshots/ and its log in tour.log. Fails on a crash, a stack trace through our code or a shader error. To judge the
# looks, open the shots: compare each stop with the run without a pack.
set -euo pipefail
cd "$(dirname "$0")/.."
stops="${SHADER_STOPS:-waters,skyx-storms,storm,polish-go,polish-sky,pk,hush}"
[ -d run-smoke/world ] || ./gradlew runSmokeTest -PsmokeOnly=benchmark --console=plain

one() {
  local want="$1" dh="" pack name dir log why=""
  if [[ $want == *+dh ]]; then dh=1; want="${want%+dh}"; fi
  pack="$(basename "$want")"
  name="$(basename "$want" .zip | tr '[:upper:] ' '[:lower:]-')${dh:+-dh}"
  dir="run-tour-$name"
  log="$dir/tour.log"
  mkdir -p "$dir/shaderpacks" "$dir/config"
  [ "${TOUR_KEEP_WORLD:-0}" = 1 ] || rm -rf "$dir/saves/tour"
  rm -rf "$dir/crash-reports" "$dir/screenshots" "$dir/config/DistantHorizons.toml"
  if [ "$want" = none ]; then
    printf 'enableShaders=false\n' > "$dir/config/iris.properties"
  else
    [ -f "$want" ] || { echo "$name: no such pack: $want"; return 1; }
    cp "$want" "$dir/shaderpacks/"
    printf 'enableShaders=true\nshaderPack=%s\n' "$pack" > "$dir/config/iris.properties"
  fi
  printf 'onboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\nnarrator:0\nrenderDistance:%s\nsimulationDistance:6\nmaxFps:60\nfov:0.0\npauseOnLostFocus:false\n' \
    "${SHADER_VIEW:-10}" > "$dir/options.txt"
  if [ -n "$dh" ]; then
    printf '[common.worldGenerator]\nlimitIfServerUnhealthy = false\n[client.advanced.graphics.quality]\nlodChunkRenderDistanceRadius = 64\n' > "$dir/config/DistantHorizons.toml"
  fi
  ENDOVERHAUL_TOUR_ONLY="$stops" xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runTourClient -PwithIris ${dh:+-PwithDh} \
    -PtourDir="$dir" -PtourHeap=3500m -PtourSize="${SHADER_SIZE:-960x540}" --console=plain > "$log" 2>&1 || true
  grep -q "TOUR DONE" "$log" || why="the tour never finished"
  [ -z "$(ls "$dir/crash-reports" 2>/dev/null)" ] || why="crash report: $(ls "$dir/crash-reports")"
  if grep -E "^\s+at [^(]*endoverhaul" "$log" | grep -v "ClientTour" > /dev/null; then why="${why:-errors in our code, see $log}"; fi
  if grep -iE "/(ERROR|FATAL)\].*(shader|iris|distant)" "$log" > /dev/null; then why="${why:-shader errors, see $log}"; fi
  if [ "$want" != none ] && ! grep -q "Using shaderpack: $pack" "$log"; then why="${why:-the pack was not used, see $log}"; fi
  if [ -n "$why" ]; then echo "$name: FAILED, $why"; return 1; fi
  echo "$name: OK, shots in $dir/screenshots"
}

fail=0 running=0
for want in "$@"; do
  one "$want" &
  running=$((running + 1))
  if [ "$running" -ge "${SHADER_JOBS:-1}" ]; then wait -n || fail=1; running=$((running - 1)); fi
done
while [ "$running" -gt 0 ]; do wait -n || fail=1; running=$((running - 1)); done
exit $fail
