#!/usr/bin/env bash
# The mod as several people play it: a real dedicated server and three real clients on this machine, each its own player
# (gametest/PartyTest tells them what to do, client/PartyBot does it). Every check is a PARTY PASS or PARTY FAIL line.
# Usage: scripts/party.sh [scene ...]   scenes: see gametest/PartyScenes (default: all of them)
# Needs a smoke world (./gradlew runSmokeTest once); plays on a copy. Logs: run-party/{server,Ash,Birch,Cedar}/logs/latest.log.
# About 12 GB of memory: run nothing else beside it. PARTY_KEEP_BUILD=1 skips Gradle.
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD/run-party
scenes=${*:-join trial keeper dragon away mounts knock first relays gates home guests wells ride}
[ -d run-smoke/world ] || { echo "no smoke world: run ./gradlew runSmokeTest first" >&2; exit 1; }
[ "${PARTY_KEEP_BUILD:-0}" = 1 ] || ./gradlew --no-daemon -q partyArgs
mkdir -p "$root/views" "$root/server"
rm -rf "$root/server/world" "$root/server/config" "$root/server/logs" "$root/server/classes.log" "$root"/views/*
cp -r run-smoke/world "$root/server/world"
rm -rf "$root/server/world/playerdata" "$root/server/world/session.lock"
echo eula=true > "$root/server/eula.txt"
printf 'online-mode=false\nspawn-protection=0\nview-distance=6\nsimulation-distance=5\nmax-tick-time=-1\nserver-port=25590\ndifficulty=normal\nenforce-secure-profile=false\n' > "$root/server/server.properties"
build=$PWD/build/party
started=()
trap 'kill "${started[@]}" 2>/dev/null || true' EXIT
cd "$root/server"
PARTY_JVM="-Xlog:class+load:file=classes.log::filecount=0 -Dendoverhaul.party.views=$root/views -Dendoverhaul.party.scenes=${scenes// /,}" \
  timeout "${PARTY_SECONDS:-3600}" bash "$build/server.sh" > out.log 2>&1 &
server=$!
started+=("$server")
export ALSOFT_DRIVERS=null
display=90
for name in Ash Birch Cedar; do
  mkdir -p "$root/$name"
  cd "$root/$name"
  rm -rf config logs
  printf 'onboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\nnarrator:0\nrenderDistance:4\nsimulationDistance:5\nmaxFps:20\npauseOnLostFocus:false\ngraphicsMode:0\n' > options.txt
  Xvfb :$display -screen 0 320x180x24 > /dev/null 2>&1 &
  started+=($!)
  DISPLAY=:$display PARTY_JVM="-Dendoverhaul.party.server=localhost:25590 -Dendoverhaul.party.view=$root/views/$name.txt" \
    bash "$build/client.sh" --username "$name" > out.log 2>&1 &
  started+=($!)
  display=$((display + 1))
done
wait "$server" || true
log=$root/server/logs/latest.log
if ! grep -qs "PARTY DONE" "$log" || [ ! -s "$root/server/classes.log" ]; then
  echo "PARTY FAIL the server never got to the end: see $root/server/out.log" >&2
  tail -n 20 "$root/server/out.log" >&2
fi
grep -hs "PARTY" "$log" | sed 's/^.*PARTY/PARTY/' || true
# a dedicated server has none of the game's client half: a class of it that gets loaded here crashes a real one
clients=$(grep -oE '\] (io\.github\.rowena151\.endoverhaul|net\.minecraft)\.client\.[^ ]+' "$root/server/classes.log" | grep -v LanServerPinger | sort -u || true) # NeoForge itself announces a server on the LAN
if [ -n "$clients" ]; then echo "PARTY FAIL client classes loaded on the server:"; echo "$clients"; else echo "PARTY PASS no client class loaded on the server"; fi
grep -hE "/ERROR\]|Exception" "$root"/{server,Ash,Birch,Cedar}/logs/latest.log | grep -vE "mixin|\tat |Sound engine|refused|ConnectScreen|alexsmobs|PARTY" | cut -c1-240 | sort | uniq -c | sort -rn | head -20 || true
[ -z "$clients" ] && [ -s "$root/server/classes.log" ] && grep -qs "PARTY DONE.* 0 failed" "$log"
