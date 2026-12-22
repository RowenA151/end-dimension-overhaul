#!/bin/bash
# The player and vanilla mobs move the way these resource packs make them move. They are downloaded, never committed:
#   Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0), https://modrinth.com/resourcepack/tras-fresh-player
#   Fresh Animations by FreshLX (videos allowed with credit, no redistribution), https://modrinth.com/resourcepack/fresh-animations
set -e; D=${FRESH_DIR:-/tmp/packs}; mkdir -p "$D"; cd "$D"
get(){ [ -d "$1" ] && return; curl -sSfo "$1.zip" "$2"; mkdir -p "$1"; unzip -qo "$1.zip" -d "$1"; }
get fm "https://cdn.modrinth.com/data/slufHzC2/versions/4uyHvhnf/-1.21.2%20Fresh%20Moves%20v3.1%20%28With%20Animated%20Eyes%29.zip"
get fa "https://cdn.modrinth.com/data/50dA9Sha/versions/HC1XRKGD/FreshAnimations_v1.11.2_1.20%2B.zip"
