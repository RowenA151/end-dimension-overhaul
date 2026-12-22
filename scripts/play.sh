#!/usr/bin/env bash
# A survival bot plays the End (client/PlayTour) and writes down what a player hears, sees and is hit by.
# Usage: scripts/play.sh <scene> ...   scenes: arrive, domain, fight (fight2 towers down, fight3 nearly dead, fighttower up a tower,
# fightglide on an elytra), or any End biome's name (end_wastes, high_roost ...)
# Each scene lands in run-tour/play/<scene>/: log.tsv (game time, kind, what), five frames a second, and sheet.jpg (one frame
# every 5 seconds). Needs a tour world: scripts/tour.sh makes one (or copy one to run-tour/saves/tour).
# PLAY_AUDIO=1 also keeps what the game sounded like, as play/audio.wav for the whole run.
set -euo pipefail
cd "$(dirname "$0")/.."
only=play-go,$(printf 'play-%s,' "$@")play-done
mkdir -p run-tour/play
# No sound card here: OpenAL's own null output (or its file writer) keeps the sound engine running, or no sound would ever start.
export ALSOFT_DRIVERS=null
if [ "${PLAY_AUDIO:-0}" = 1 ]; then
  export ALSOFT_DRIVERS=wave ALSOFT_CONF="$PWD/run-tour/play/alsoft.conf"
  printf '[wave]\nfile=%s\n' "$PWD/run-tour/play/audio.wav" > "$ALSOFT_CONF"
fi
TOUR_KEEP_WORLD=1 TOUR_GRADLE_ARGS="-PtourSize=640x360 ${TOUR_GRADLE_ARGS:-}" scripts/tour.sh "$only"
for s in "$@"; do
  d=run-tour/play/$s
  ffmpeg -loglevel error -y -framerate 5 -i "$d/%05d.jpg" -vf "fps=1/5,scale=480:-1,tile=4x9" -frames:v 1 "$d/sheet.jpg"
done
