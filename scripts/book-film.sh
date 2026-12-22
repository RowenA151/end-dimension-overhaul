#!/usr/bin/env bash
# Readies a finished story scene for the book: scripts/book-film.sh [-f] <scene.mp4> <name> [poster second]
# Writes book/films/<name>.mp4 (moov first, re-encoded only when over 30 MB) and <name>.jpg, and prints the line for stories.js.
# The still is a third of the way in unless a second is given. -f replaces a film of the same name.
set -euo pipefail
force=; if [ "${1:-}" = -f ]; then force=1; shift; fi
[ $# -ge 2 ] || { sed -n 2,4p "$0" >&2; exit 2; }
in=$1 name=$2; out=$(cd "$(dirname "$0")/.." && pwd)/book/films; mkdir -p "$out"
[[ $name =~ ^[a-z0-9-]+$ ]] || { echo "a film's name is lower-case letters, digits and dashes: $name" >&2; exit 2; }
[ -n "$force" ] || [ ! -e "$out/$name.mp4" ] || { echo "$out/$name.mp4 is there already; -f replaces it" >&2; exit 1; }
secs=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$in"); at=${3:-$(python3 -c "print($secs/3)")}
python3 -c "import sys; sys.exit(not 0 <= float('$at') < $secs)" || { echo "the still's second, $at, is outside the film ($secs s)" >&2; exit 2; }
if [ "$(stat -c %s "$in")" -gt 30000000 ]; then
  k=$(python3 -c "print(int(28e6*8/$secs/1000)-128)")
  ffmpeg -v error -y -i "$in" -c:v libx264 -preset slow -b:v "${k}k" -maxrate "$((k*3/2))k" -bufsize "$((k*2))k" -pix_fmt yuv420p -c:a aac -b:a 128k -movflags +faststart "$out/$name.mp4"
else ffmpeg -v error -y -i "$in" -c copy -movflags +faststart "$out/$name.mp4"; fi
ffmpeg -v error -y -ss "$at" -i "$in" -frames:v 1 -vf scale=960:-2 -q:v 4 "$out/$name.jpg"
[ -s "$out/$name.jpg" ] || { echo "no still at $at s" >&2; exit 1; }
python3 -c "s=round($secs);print(f\"f:'$name', t:'{s//60}:{s%60:02d}'\")"
