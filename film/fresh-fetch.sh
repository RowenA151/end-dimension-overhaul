#!/bin/bash
# The player and vanilla mobs move the way these resource packs make them move. They are downloaded, never committed:
#   Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0), https://modrinth.com/resourcepack/tras-fresh-player
#   Fresh Animations by FreshLX (videos allowed with credit, no redistribution), https://modrinth.com/resourcepack/fresh-animations
#   Fresh Animations: Player Extension by FreshLX, https://modrinth.com/resourcepack/fa-player-extension, and with the eyes of Just Expressions,
#   https://modrinth.com/resourcepack/fa-player-extension-plusjust-expressions (CC BY-NC-SA 4.0): the film stage's player (film/ingame)
#   MB-3D Items Pack by mbanders (MIT), https://modrinth.com/resourcepack/mb3d-items-pack: every vanilla item in 3D, for the film stage
set -e; D=${FRESH_DIR:-/tmp/packs}; mkdir -p "$D"; cd "$D"
get(){ [ -d "$1" ] && return; curl -sSfo "$1.zip" "$2"; mkdir -p "$1"; unzip -qo "$1.zip" -d "$1"; }
get fm "https://cdn.modrinth.com/data/slufHzC2/versions/4uyHvhnf/-1.21.2%20Fresh%20Moves%20v3.1%20%28With%20Animated%20Eyes%29.zip"
get fa "https://cdn.modrinth.com/data/50dA9Sha/versions/HC1XRKGD/FreshAnimations_v1.11.2_1.20%2B.zip"
get fape "https://cdn.modrinth.com/data/TAIMVZCL/versions/Wj7NeGjP/FA%2BPlayer-v1.1.zip"
get fapeje "https://cdn.modrinth.com/data/E6UMWeLX/versions/4nucOSHc/FA%2BPlayer_Expressions-v1.2.zip"
get mb3d "https://cdn.modrinth.com/data/jZM0fp9Q/versions/R3DwT9zu/MB-3D%20Items%20Pack%202.5.0.zip"
# Minecraft's own skins for the sheep's wool, the pillagers and iron armour (the friends' trailers), from the game's client
[ -d mc ] || { u=$(curl -sSf https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | python3 -Ic "import json,sys; print(next(v['url'] for v in json.load(sys.stdin)['versions'] if v['id'] == '1.21.1'))"); get mc "$(curl -sSf "$u" | python3 -Ic "import json,sys; print(json.load(sys.stdin)['downloads']['client']['url'])")"; }
