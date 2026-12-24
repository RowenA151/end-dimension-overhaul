#!/usr/bin/env bash
# How fast is the End, with our mod and without? The small mod in src/speed takes the same walk in both games: it makes land in ten places, stands in five of
# them and flies over fresh land, first in the Overworld, then in the End. Nothing else heavy may run beside it.
#   scripts/speed.sh                     a dedicated server (land, ticks, memory), with our mod and in vanilla: about 14 minutes
#   scripts/speed.sh client              a real client (frames too: only worth reading on a machine with a graphics card)
#   WHICH=mod scripts/speed.sh           only with our mod (WHICH=vanilla: only without)
#   ONLY=the_end scripts/speed.sh        only the End
#   scripts/speed.sh server -PwithC2me   any Gradle flags after the first word
# In a whole modpack: ./gradlew speedJar, put build/libs/endspeed-*.jar in its mods folder and start the game. It makes its own new world from the title screen,
# writes endspeed.json into the game's folder and quits. Take the jar and the world endspeed-<number> out again afterwards.
set -euo pipefail
cd "$(dirname "$0")/.."
kind=${1:-server}; shift || true
Kind=${kind^}
jvm="-Dendspeed.only=${ONLY:-} ${SPEED_JVM:-}"
for which in ${WHICH:-mod vanilla}; do
  [ "$which" = vanilla ] && v=Vanilla || v=
  mkdir -p run-speed
  log=run-speed/$kind-$which.log
  ./gradlew "runSpeed$Kind$v" "-PspeedJvmArgs=$jvm" "$@" > "$log" 2>&1 || { tail -30 "$log"; exit 1; }
  grep -q 'ENDSPEED done' "$log" || { grep -E 'ENDSPEED|Exception' "$log" | tail -20; exit 1; }
  cp "run-speed/speed$Kind$v/endspeed.json" "run-speed/$kind-$which.json"
done
python3 - "$kind" ${WHICH:-mod vanilla} <<'P'
import json, sys
kind, names = sys.argv[1], sys.argv[2:]
runs = [json.load(open(f'run-speed/{kind}-{n}.json')) for n in names]
print(f"{'':66}" + ''.join(f'{n:>10}' for n in names))
for where in runs[0]:
    if where[-1].isdigit():
        continue
    for what in runs[0][where]:
        print(f'{where + ": " + what:66}' + ''.join(f"{r.get(where, {}).get(what, float('nan')):10.1f}" for r in runs))
P
