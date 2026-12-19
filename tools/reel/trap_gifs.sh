#!/usr/bin/env bash
# The launcher trap reel: renders the real town code with one kind of trap laid on every other floor square
# (composeApp TrapReelTest), then turns each trap's frames into a GIF in build/trap-reel-gifs/.
# Usage: tools/reel/trap_gifs.sh [WARP,GUST,...]   (no argument: all eight traps)
set -euo pipefail
cd "$(dirname "$0")/../.."
only=${1:-}
./gradlew -q :composeApp:jvmTest --tests 'app.pokeplan.ui.launcher.TrapReelTest' ${only:+-PtrapReel.only=$only}
out=build/trap-reel-gifs
mkdir -p "$out"
for dir in composeApp/build/trap-reel/*/; do
  t=$(basename "$dir")
  ffmpeg -loglevel error -y -framerate 12.5 -i "$dir/f%04d.png" \
    -vf "scale=360:-1:flags=neighbor,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=none" "$out/trap-$t.gif"
  echo "$out/trap-$t.gif"
done
