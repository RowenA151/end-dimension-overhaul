#!/usr/bin/env bash
# Runs the smoke test (real world generation) on several seeds. Seed 4 has spawn-cluster satellites outside the
# cluster's own lattice cell; the others are a spread. Usage: scripts/smoke-seeds.sh [seed ...]
set -euo pipefail
seeds=("$@")
[ ${#seeds[@]} -eq 0 ] && seeds=(20261214 4 1 77 9001 -42 123456789 31337)
for s in "${seeds[@]}"; do
  echo "=== smoke test, seed $s ==="
  ./gradlew runSmokeTest -PsmokeSeed="$s" --console=plain
done
