#!/usr/bin/env bash
# Hands reviewed PRs to the merge train (.github/workflows/land.yml), which merges main in, tests them together and
# squashes them. Usage: scripts/merge/land.sh <pr> [...]   (needs gh; push first)
# Nothing to wait for: the PR shows up as merged, or loses its `land` label with a comment saying why.
set -euo pipefail
[ $# -gt 0 ] || { echo "usage: scripts/merge/land.sh <pr> [...]" >&2; exit 2; }
repo=repos/RowenA151/end-dimension-overhaul
for pr in "$@"; do
  gh api -X POST "$repo/issues/$pr/labels" -f 'labels[]=land' >/dev/null
  echo "#$pr is waiting for the merge train"
done
gh api -X POST "$repo/actions/workflows/land.yml/dispatches" -f ref=main
