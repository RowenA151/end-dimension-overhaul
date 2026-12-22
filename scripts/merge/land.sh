#!/usr/bin/env bash
# Lands a reviewed pull request: merges main in, pushes, waits for the checks and squash-merges.
# Usage: scripts/merge/land.sh <pr number>   (needs gh, jq and python3)
# Works in a throwaway worktree from what is pushed, so your own checkout is never touched: push first.
# Exit: 0 merged, 2 checks failed, 3 timed out, 4 a conflict to solve by hand on your branch.
set -euo pipefail
PR=${1:?usage: land.sh <pr number>}
REPO=${REPO:-RowenA151/end-dimension-overhaul}
TOP=$(git rev-parse --show-toplevel); cd "$TOP"
git fetch -q origin +refs/heads/main:refs/remotes/origin/main && git show origin/main:scripts/merge/setup.sh | bash
read -r STATE BRANCH < <(gh api "repos/$REPO/pulls/$PR" --jq '"\(.state) \(.head.ref)"')
[ "$STATE" = open ] || { echo "PR $PR is $STATE"; exit 1; }
WT=$(mktemp -d)
trap 'cd "$TOP"; git worktree remove --force "$WT" 2>/dev/null || true' EXIT
RERUN=0
# Three rounds: main can move into a conflict while the checks run.
for round in 1 2 3; do
  git fetch -q origin +refs/heads/main:refs/remotes/origin/main "+refs/heads/$BRANCH:refs/remotes/origin/$BRANCH"
  if [ -e "$WT/.git" ]; then git -C "$WT" checkout -q --detach "origin/$BRANCH"; else git worktree add -q --detach "$WT" "origin/$BRANCH"; fi
  cd "$WT"
  if ! git merge -q --no-edit origin/main; then
    echo "Solve these on $BRANCH (git merge origin/main), push, and run this again:"
    git diff --name-only --diff-filter=U; git merge --abort; exit 4
  fi
  SHA=$(git rev-parse HEAD)
  if [ "$SHA" != "$(git rev-parse "origin/$BRANCH")" ]; then
    for i in 1 2 3 4; do git push -q origin "HEAD:refs/heads/$BRANCH" && break; [ $i = 4 ] && exit 1; sleep $((2 ** i)); done
  fi
  echo "PR $PR at ${SHA:0:8}: waiting for the checks"
  for ((i = 0; ; i++)); do
    [ $i -lt 150 ] || { echo "timed out waiting for the checks"; exit 3; }
    CHECKS=$(gh api "repos/$REPO/commits/$SHA/check-runs?per_page=100" --jq '[.check_runs[] | select(.name | startswith("smoke") | not)] | group_by(.name) | map(max_by(.started_at) | {name, status, conclusion, details_url})' || echo '[]')
    # The four of build.yml must be there: right after a push the list is empty or short.
    if jq -e '([.[].name | select(. == "build" or startswith("game tests"))] | length) >= 4 and all(.status == "completed")' <<< "$CHECKS" > /dev/null; then
      FAILED=$(jq -r '.[] | select(.conclusion | IN("success", "skipped", "neutral") | not) | "\(.name) \(.details_url)"' <<< "$CHECKS")
      [ -z "$FAILED" ] && break
      echo "$FAILED"
      RUN=$(grep -oE 'runs/[0-9]+' <<< "$FAILED" | head -1 | cut -d/ -f2)
      # One re-run at most; a check that failed and then passed still wants its cause found.
      if [ $RERUN = 0 ] && [ -n "$RUN" ]; then RERUN=1; echo "re-running the failed jobs once"; gh api -X POST "repos/$REPO/actions/runs/$RUN/rerun-failed-jobs" > /dev/null; sleep 30; continue; fi
      exit 2
    fi
    sleep 10
  done
  TITLE=$(gh api "repos/$REPO/pulls/$PR" --jq .title)
  if gh api -X PUT "repos/$REPO/pulls/$PR/merge" -f merge_method=squash -f sha="$SHA" -f commit_title="$TITLE (#$PR)" --jq '"merged as \(.sha)"'; then exit 0; fi
  echo "GitHub would not merge it; merging main in again"; sleep 5; cd "$TOP"
done
exit 4
