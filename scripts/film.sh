#!/usr/bin/env bash
# Films living mobs as a player sees them (client/FilmTour): real AI, walking, climbing, hunting, hurt and death.
# Usage: scripts/film.sh <mob> ...   e.g. scripts/film.sh seam chorus   (names: the FILMS list in FilmTour, plus cubes, pour, overfull, skydragon, veilwing, dragonblows, ragwingblows, shadowbite, wyrmbite, custodianblow, custodian-hall, custodian-falls, yoked-answers, keeperblow, keeperslam, shellwardglare, stilledblow, peeledblow, knuckleblow, shellwardblow, shelllessblow, seamblow, chainblow, firstblow, cubeblow, skyvisit, dragonvisit, dragonbeats, eyasplays, wyrmswims, elderrides, eyasmourns, keeperfar, footing-small, footing-folk, footing-first, footing-beasts, footing-crawlers, footing-odd, footing-steps, throws, tosses and the herds, meetings and moods in FilmHerds)
# Creatures fighting each other (FilmFrays): fray-bullet, fray-dodge, fray-bowl, fray-herd, fray-custodian, fray-side, fray-quarrel, fray-cube, fray-house.
# How the creatures of the sky meet (FilmSky): sky-shelter, sky-bow, sky-mob.
# The Veilwing's great moments (FilmDragon): veil-hunt, veil-meal (the same from near its head), veil-pair, veil-glide (somebody glides beside it).
# What only the variants do (FilmVariants): variant-gale, variant-under, variant-storm, variant-egg, variant-alarm.
# A Chain Post, in an old world (FilmPost): post-walk (somebody walks up), post-glide (somebody is pulled down).
# What the common goods do (FilmGoods): common-lift, common-scutter, common-hive, common-cake; their lineup: scripts/tour.sh film-go,goods-lineup,film-done.
# Peaceful creatures that strike back (FilmFightBack): back-vaulter, back-dodge, back-calf, back-lances, back-stuck, back-reed, back-ray, back-elder, back-pod.
# Videos land in run-tour/film/<mob>.mp4 (30 fps, game speed), with a contact sheet <mob>.png (5 frames a second).
# Needs a tour world: scripts/tour.sh makes one (or copy one to run-tour/saves/tour).
# Vanilla Endermen and Shulkers in the End (FilmEndFolk): folk-hurl, folk-bow, folk-swap, folk-cower, folk-snap, folk-shelter, folk-shell, folk-knock; the city's own by themselves: folk-tend, folk-window, folk-peek, folk-tryblink; the Threshold Keeper's crew: folk-crew, folk-crewlast, folk-crewfall.
# `scripts/film.sh change` films a Brewer growing into an Ingestor and shrinking back.
set -euo pipefail
cd "$(dirname "$0")/.."
only=film-go,$(printf 'film-%s-,' "$@")film-done
# A half-size window looking at the middle of the view (FilmTour narrows the field of view to match) draws fast enough for motion.
TOUR_KEEP_WORLD=1 TOUR_GRADLE_ARGS="-PtourSize=640x360 ${TOUR_GRADLE_ARGS:-}" scripts/tour.sh "$only"
for m in "$@"; do
  d=run-tour/film/$m
  ffmpeg -loglevel error -y -framerate 30 -i "$d/%05d.jpg" -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart "$d.mp4"
  ffmpeg -loglevel error -y -framerate 30 -i "$d/%05d.jpg" -vf "fps=5,scale=320:-1,tile=10x22" -frames:v 1 "$d.png"
done
