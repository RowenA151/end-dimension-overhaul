#!/usr/bin/env bash
# CI helper: prints "true" when the game tests and smoke tests must run for this push, "false" when every changed
# file is one the server never loads (docs, the design book, research notes, Markdown, client-only assets).
# Main always runs everything. A branch is compared with main (its whole change set, so a rebase can't hide code).
# Any doubt (API error, very large diff) prints "true". Needs GH_TOKEN, GITHUB_REPOSITORY, GITHUB_REF_NAME, GITHUB_SHA.
set -uo pipefail
if [ "${GITHUB_REF_NAME:-}" = "main" ] || [ "${GITHUB_EVENT_NAME:-}" = "workflow_dispatch" ]; then echo true; exit 0; fi
files=$(gh api "repos/${GITHUB_REPOSITORY}/compare/main...${GITHUB_SHA}" --jq '(.files | length | tostring), (.files[] | .filename, (.previous_filename // empty))' 2>/dev/null) \
  || { echo true; exit 0; }
count=$(printf '%s\n' "$files" | head -n1)
# The compare API lists at most 300 files: past that, assume code changed.
if [ -z "$count" ] || [ "$count" -ge 300 ] || [ "$count" -eq 0 ]; then echo true; exit 0; fi
while IFS= read -r f; do
  case "$f" in
    docs/*|book/*|research/*|history/*|bestiary/*|*.md|src/main/resources/assets/*) ;;
    *) echo true; exit 0 ;;
  esac
done < <(printf '%s\n' "$files" | tail -n +2)
echo false
