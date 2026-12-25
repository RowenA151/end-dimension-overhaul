#!/usr/bin/env bash
# A survival bot plays the End (client/PlayTour) and writes down what a player hears, sees and is hit by.
# Usage: scripts/play.sh <scene> ...   scenes: arrive, domain, fight (fight2 towers down, fight3 nearly dead, fighttower up a tower,
# fightglide on an elytra), keeper (keeper2, keeper3: other halls), trial_<arena> (trial_chain_forge ..., see dungeon/ArenaStyle; with
# _careful on the end it backs off from wind-ups, with _iron it wears plain iron), a structure's name (end_city, first_well ...), or any End biome's name (end_wastes, high_roost ...),
# or mob_<creature> / herd_<creature>: half a minute beside one, or eight, to hear it (mob_wyrm, herd_scutter ...), moments_<creature>: its one-off clips in turn (a yawn, a greeting)
# Also aerie and observatory: the sky's two dungeons, their Trial Cores started as the bot comes in. reliquary: the same in the deep layer's.
# halls_<arena> (a trial dungeon on foot from open ground outside, past the side rooms and their Cracked Vaults, through each trial, and out again; _iron too),
# undercroft (under an End City), stray (a cave's stray doorway, its hall and fight; stray_grotto, _crystal, _lantern, _heart or _breach for one cave's), breakcore and breakvault (an arena's Core or Vault mined),
# cocoon (a moth fed until it is an Elytra), skyglide (an elytra among the sky's packs and giants), shelfglide (in an Inverted Shelf's pull),
# torntower, mooring and strandedship (on foot from the islet to a Starward Shoals ruin's loot and back),
# relays (eight Ender Relay shrines on foot), kelpclimb (tall kelps up to their crowns), cradleway (the ridges between a Wyrm Cradle's nests), mothlead (Chorus
# Moths followed from their hollow), quarrels (each pair that quarrels, side by side),
# moult (through the Great Skin to its urns, then a Rasp fed and flown with), boneshoals (up into the fallen dragon's skull, its breath, a
# Knucklebone), waters (a swim with each water creature), cliffglide (the wind lift along a cliff, no rockets), cityaltar (an End City on foot
# to its roof), journey (a new player's road: the arrival court, a dragon, the sky), eyriebow and eyriesword (up to a resting
# dragon on foot, and what an arrow or a sword at it starts).
# fightwhole (a whole dragon fight on foot: every tower climbed by its lift, its crystal broken, then the dragon killed).
# uses_lith, uses_chime, uses_shadow, uses_mole, uses_moth, uses_stilled, uses_hive and uses_rasp (creatures put to use with real clicks, mostly in the Overworld).
# combat_bench, combat_sling, combat_gear, combat_brew, combat_fray, combat_struck and combat_swim (peaceful creatures that strike back) and combat_duels (everything
# that attacks, one on one), combat_crab, combat_gathered and combat_wyrm (a summoned boss called and fought): the slingshots, bows, shields, Overfull Brewers and fights, case
# after case on a platform over the void; a CASE line in log.tsv says what each did.
# wayposts (a Waypost of each ending from the walk outside to its anchor) and wellbed (a well's crystal bed robbed under its Onlookers); waystones (each gate by an
# arrival room, walked up to and gone through by a thrown pearl).
# fightveilwing, fightwyrms and fightelder (the sky's dragonkind shot at from an island up there until one side is dead; _iron too).
# voidworm (with TOUR_GRADLE_ARGS=-PwithAlexsMobs: its Void Worm called out of the tear sea and fought).
# Each scene lands in run-tour/play/<scene>/: log.tsv (game time, kind, what), five frames a second, and sheet.jpg (one frame
# every 5 seconds). Needs a tour world: scripts/tour.sh makes one (or copy one to run-tour/saves/tour).
# PLAY_AUDIO=1 also keeps what the game sounded like, as play/audio.wav for the whole run.
set -euo pipefail
cd "$(dirname "$0")/.."
for s in "$@"; do [[ $s =~ ^[a-z0-9_]+$ ]] || { echo "no such scene: $s" >&2; exit 1; }; done
mkdir -p run-tour/play
# No sound card here: OpenAL's own null output (or its file writer) keeps the sound engine running, or no sound would ever start.
export ALSOFT_DRIVERS=null
if [ "${PLAY_AUDIO:-0}" = 1 ]; then
  export ALSOFT_DRIVERS=wave ALSOFT_CONF="$PWD/run-tour/play/alsoft.conf"
  printf '[wave]\nfile=%s\n' "$PWD/run-tour/play/audio.wav" > "$ALSOFT_CONF"
fi

# A fight changes the world for good (towers down, a dead dragon), so each one gets its own copy. A careful or iron player meets the
# same arena or Keeper as a plain one, so the careful scenes share a copy, the iron ones another and the rest a third.
# The tour world itself is put back as it was.
world=run-tour/saves/tour
[ -d "$world" ] || { echo "no tour world in $world: run scripts/tour.sh once, or copy run-smoke/world there" >&2; exit 1; }
kept=run-tour/play-world
[ ! -e "$kept" ] || { echo "$kept is left from a run that was cut short: move it back to $world first" >&2; exit 1; }
mv "$world" "$kept"
trap 'rm -rf "$world"; mv "$kept" "$world"' EXIT
play() {
  rm -rf "$world"
  cp -r "$kept" "$world"
  TOUR_KEEP_WORLD=1 TOUR_GRADLE_ARGS="-PtourSize=640x360 ${TOUR_GRADLE_ARGS:-}" scripts/tour.sh "play-go,$(printf 'play-%s,' "$@")play-done"
}
walks=() careful=() iron=()
for s in "$@"; do case $s in fight*|eyrie*|journey*|*_careful_iron) play "$s" ;; *_careful) careful+=("$s") ;; *_iron) iron+=("$s") ;; *) walks+=("$s") ;; esac; done
[ ${#careful[@]} = 0 ] || play "${careful[@]}"
[ ${#iron[@]} = 0 ] || play "${iron[@]}"
[ ${#walks[@]} = 0 ] || play "${walks[@]}"
for s in "$@"; do
  d=run-tour/play/$s
  ffmpeg -loglevel error -y -framerate 5 -i "$d/%05d.jpg" -vf "fps=1/5,scale=480:-1,tile=4x9" -frames:v 1 "$d/sheet.jpg"
done
