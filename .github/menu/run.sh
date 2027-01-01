#!/bin/bash
set -u
node=$1
here=$(cd "$(dirname "$0")" && pwd)
export LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5
mkdir -p shots mods-extra
mmcp=mmcp-${node}-1.4.2.jar
curl -sfLo "mods-extra/$mmcp" "https://maven.deftu.dev/releases/dev/deftu/mmcp-${node}/1.4.2/${mmcp}" || exit 1
case $node in 1.8.9*) export SDL_VIDEO_DRIVER=x11 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 ;; esac
for dir in run minecraft/run "minecraft/versions/$node/run"; do
  mkdir -p "$dir"
  printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\nguiScale:2\nmaxFps:60\nenableVsync:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nfullscreen:false\nrenderDistance:3\n' > "$dir/options.txt"
done
JAVA_TOOL_OPTIONS="-Dfabric.noGui=true -Doneconfig.test=true -Dfabric.addMods=$PWD/mods-extra/$mmcp -Dmmcp.port=25599" \
  xvfb-run -a -s "-screen 0 1600x900x24 +extension GLX" ./gradlew ":minecraft:$node:runClient" > shots/client.log 2>&1 &
game=$!
GAME=$game timeout 1800 python3 -u "$here/drive.py" 2>&1 | tee shots/result.txt
timeout 90 tail --pid=$game -f /dev/null || { pkill -f 'Knot[C]lient'; pkill -f '[X]vfb'; }
wait $game
tail -20 shots/client.log
grep -q '^DONE' shots/result.txt
