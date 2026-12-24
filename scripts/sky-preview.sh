#!/usr/bin/env bash
# Pictures of a sky build in seconds, straight from its shape maths (src/test/.../skylayer/SkyPreview): for trying out a shape before the tour.
# Usage: scripts/sky-preview.sh OUT.jpg KIND INDEX NAME:BEARING:DIST:HEIGHT:AT_BEARING:AT_DIST:AT_HEIGHT ...
#   KIND: aerieHOLLOW_CRAG, aerieCLAW_CROWN, aerieHANGING_RIBCAGE, TORN_TOWER, SLIPPED_MOORING, STRANDED_SHIP or obs; INDEX: the how-manieth one found.
#   A view is where the eye stands and what it looks at, each as degrees off the way in, blocks from the middle and blocks over its base.
#   e.g. scripts/sky-preview.sh /tmp/tower.jpg TORN_TOWER 2 front:40:32:12:0:0:9 back:220:32:12:0:0:9
# Needs ./gradlew classes once; then it compiles only the sky layer itself, so it also works while a tour runs.
set -euo pipefail
cd "$(dirname "$0")/.."
out=$1; shift
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/tex" "$tmp/cls" "$tmp/out"
jar=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/neoformruntime/artifacts" -name 'minecraft_1.21.1_client.jar' | head -1)
unzip -qjo "$jar" 'assets/minecraft/textures/block/*.png' -d "$tmp/tex"
cp src/main/resources/assets/endoverhaul/textures/block/*.png "$tmp/tex"
pkg=io/github/rowena151/endoverhaul/skylayer
pure=$(grep -L 'javax\.annotation\|import net\.\|net\.minecraft\|net\.neoforged' src/main/java/$pkg/*.java)
javac -nowarn -d "$tmp/cls" -cp build/classes/java/main $pure src/test/java/$pkg/SkyPreview.java 2>&1 | { grep -v '^Note\|^Picked up' || true; }
java -Dtex="$tmp/tex" -Dout="$tmp/out" -cp "$tmp/cls:build/classes/java/main" io.github.rowena151.endoverhaul.skylayer.SkyPreview "$@"
montage "$tmp"/out/*.png -tile 2x -geometry +3+3 -background black "$out"
