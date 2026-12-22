#!/usr/bin/env bash
# Turns on the merge drivers for this clone and all its worktrees (scripts/merge/merge_driver.py). Run once per clone;
# the merge train (land.yml) runs it by itself. On a branch from before these files:
#   git fetch origin main && git show origin/main:scripts/merge/setup.sh | bash
# The driver and its file list are copied into .git, so they also work while a branch without them is checked out.
set -euo pipefail
git fetch -q origin +refs/heads/main:refs/remotes/origin/main
DIR=$(git rev-parse --path-format=absolute --git-common-dir)
mkdir -p "$DIR/merge-tools" "$DIR/info"
git show origin/main:scripts/merge/merge_driver.py > "$DIR/merge-tools/merge_driver.py"
for kind in json append theirs; do
  git config "merge.eo-$kind.name" "End Overhaul: $kind"
  git config "merge.eo-$kind.driver" "python3 '$DIR/merge-tools/merge_driver.py' $kind %O %A %B %P"
done
touch "$DIR/info/attributes"
{ sed '/^# eo-merge begin/,/^# eo-merge end/d' "$DIR/info/attributes"
  echo '# eo-merge begin'; git show origin/main:.gitattributes | grep 'merge=eo-'; echo '# eo-merge end'; } > "$DIR/info/attributes.new"
mv "$DIR/info/attributes.new" "$DIR/info/attributes"
