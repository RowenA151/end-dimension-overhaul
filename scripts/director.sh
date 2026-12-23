#!/usr/bin/env bash
# Plays run-film/film/scene.json in the world run-film/saves/film and writes its pictures to run-film/film/out (src/director/Director).
# Here it runs on the software renderer, for staging only; the real take is made on a machine with a graphics card (film/ingame/README.md).
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf run-film/film/out
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runFilmClient -PwithDirector --console=plain "$@"
