#!/usr/bin/env bash
# Films a ridden Void Drifter with the real keys (client/DrifterRideTour.clip): fed, gliding, plunging, swooping, swimming.
# Parts land in run-tour/film/drifter/<part>.mp4 (30 fps, game speed). Needs a tour world (scripts/tour.sh makes one).
set -euo pipefail
cd "$(dirname "$0")/.."
TOUR_KEEP_WORLD=1 TOUR_GRADLE_ARGS="-PtourSize=${CLIP_SIZE:-1280x720} ${TOUR_GRADLE_ARGS:-}" scripts/tour.sh clip
for d in run-tour/film/drifter/*/; do
  ffmpeg -loglevel error -y -framerate 30 -i "$d%05d.jpg" -c:v libx264 -crf 18 -pix_fmt yuv420p -movflags +faststart "${d%/}.mp4"
done
