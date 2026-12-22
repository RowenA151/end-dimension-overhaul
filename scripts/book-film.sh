#!/usr/bin/env bash
# Readies a finished story scene for the book: scripts/book-film.sh <scene.mp4> <name> [poster second]
# Writes book/films/<name>.mp4 (moov first, re-encoded only when over 30 MB) and <name>.jpg, and prints the line for stories.js.
set -euo pipefail
in=$1 name=$2 at=${3:-12}; out=book/films; mkdir -p $out
if [ "$(stat -c %s "$in")" -gt 30000000 ]; then
  secs=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$in"); k=$(python3 -c "print(int(28e6*8/$secs/1000)-128)")
  ffmpeg -v error -y -i "$in" -c:v libx264 -preset slow -b:v ${k}k -maxrate $((k*3/2))k -bufsize $((k*2))k -pix_fmt yuv420p -c:a aac -b:a 128k -movflags +faststart $out/$name.mp4
else ffmpeg -v error -y -i "$in" -c copy -movflags +faststart $out/$name.mp4; fi
ffmpeg -v error -y -ss "$at" -i "$in" -frames:v 1 -vf scale=960:-2 -q:v 4 $out/$name.jpg
ffprobe -v error -show_entries format=duration -of csv=p=0 $out/$name.mp4 | python3 -c "s=round(float(input()));print(f\"f:'$name', t:'{s//60}:{s%60:02d}'\")"
