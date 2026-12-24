#!/usr/bin/env bash
# A film for a page of the book (REEL in book/more/guide.pages.js): shrinks a finished cut to about 12 MB a minute and takes
# its first picture. Usage: scripts/book-reel.sh CUT.mp4 OUT_DIR [second of the picture, default 2.5]
# Upload both to the book's artifact as assets and put their addresses in REEL. Neither goes into git.
set -euo pipefail
cut=$1 out=$2 at=${3:-2.5} name=$(basename "$1" .mp4)
mkdir -p "$out"
ffmpeg -v error -y -i "$cut" -c:v libx264 -preset slow -crf 27 -maxrate 2200k -bufsize 5M -pix_fmt yuv420p -c:a aac -b:a 128k -movflags +faststart "$out/$name.mp4"
ffmpeg -v error -y -ss "$at" -i "$cut" -frames:v 1 -vf scale=1280:-2 -q:v 4 "$out/$name.jpg"
ls -l "$out/$name".*
