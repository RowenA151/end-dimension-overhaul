#!/usr/bin/env bash
# Runs the smoke test (real world generation) on several seeds. Seed 4 has spawn-cluster satellites outside the
# cluster's own lattice cell; the others are a spread. Usage: scripts/smoke-seeds.sh [seed ...]
# SMOKE_PORT=N picks the server port (to run beside another smoke server); SMOKE_ONLY=text runs only the checks whose name holds it.
# Every seed runs even after one fails (a CI shard reports all its seeds); the exit status is non-zero if any failed.
set -uo pipefail
seeds=("$@")
[ ${#seeds[@]} -eq 0 ] && seeds=(20261214 4 1 77 9001 -42 123456789 31337)
failed=()
for s in "${seeds[@]}"; do
  echo "=== smoke test, seed $s ==="
  # runSmokeTest wipes the world but not the config: start each seed from the defaults, as CI does.
  rm -f run-smoke/config/endoverhaul-*.toml
  ./gradlew runSmokeTest -PsmokeSeed="$s" -PsmokeSave=false ${SMOKE_PORT:+-PsmokePort=$SMOKE_PORT} ${SMOKE_ONLY:+"-PsmokeOnly=$SMOKE_ONLY"} --console=plain || failed+=("$s")
  # Not saved, so only half there: scripts that reuse a world must not find it.
  rm -rf run-smoke/world
done
if [ ${#failed[@]} -gt 0 ]; then
  echo "=== smoke failed on seed(s): ${failed[*]} ==="
  exit 1
fi
echo "=== smoke passed on seed(s): ${seeds[*]} ==="
