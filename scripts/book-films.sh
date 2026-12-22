#!/usr/bin/env bash
# Films creatures for the design book (client/BookFilmTour): each one living, then every clip it has, state by state.
# Usage: scripts/book-films.sh <book id> ...   e.g. scripts/book-films.sh seam-crawler scutter
# Frames and film.json (chapters, sounds heard) land in run-tour/bookfilm/<id>/; scripts/book-film-cut.py makes the
# book's videos from them. Needs a tour world (scripts/tour.sh makes one). FILM_SIZE and FILM_RATE (game ticks a
# second while filming: lower on a slower machine) can be set.
set -euo pipefail
cd "$(dirname "$0")/.."
node scripts/book-film-reels.js run-tour/bookfilm/reels.json >/dev/null
only=book-go,$(printf 'book-%s-,' "$@")book-done
# With no sound card OpenAL's "no output" device still plays, so the film hears what a player would.
ALSOFT_DRIVERS=null TOUR_KEEP_WORLD=1 TOUR_GRADLE_ARGS="-PtourSize=${FILM_SIZE:-854x480} -PtourJvmArgs=-Dendoverhaul.filmRate=${FILM_RATE:-8} ${TOUR_GRADLE_ARGS:-}" scripts/tour.sh "$only"
