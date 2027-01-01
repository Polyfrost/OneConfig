#!/bin/bash
set -u
node=$1
here=$(cd "$(dirname "$0")" && pwd)
export LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5 NODE=$node
mkdir -p shots mods-extra
mmcp=mmcp-${node}-1.4.2.jar
curl -sfLo "mods-extra/$mmcp" "https://maven.deftu.dev/releases/dev/deftu/mmcp-${node}/1.4.2/${mmcp}" || exit 1
case $node in 1.8.9*) export SDL_VIDEO_DRIVER=x11 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 ;; esac
dirs="run minecraft/run minecraft/versions/$node/run"
for dir in $dirs; do
  mkdir -p "$dir"
  printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\nguiScale:2\nmaxFps:30\npauseOnLostFocus:false\ntutorialStep:none\nfullscreen:false\nsoundCategory_master:0.25\nunknownOption:1\n' > "$dir/options.txt"
done
for n in 1 2; do
  JAVA_TOOL_OPTIONS="-Dfabric.noGui=true -Dfabric.addMods=$PWD/mods-extra/$mmcp -Dmmcp.port=25599" \
    xvfb-run -a -s "-screen 0 1600x900x24 +extension GLX" ./gradlew ":minecraft:$node:runClient" > "shots/client-$n.log" 2>&1 &
  game=$!
  RUN=$n GAME=$game timeout 1500 python3 -u "$here/drive.py" 2>&1 | tee "shots/result-$n.txt"
  timeout 90 tail --pid=$game -f /dev/null || { pkill -f 'Knot[C]lient'; pkill -f '[X]vfb'; }
  wait $game
  for dir in $dirs; do
    if grep -q soundCategory_music "$dir/options.txt"; then
      cp "$dir/options.txt" "shots/options-$n.txt"
      echo "== $dir"; ls -A "$dir" | grep -i options
      grep -E '^(guiScale|soundCategory_master|unknownOption|maxFps):' "$dir/options.txt"
    fi
  done
  grep -i 'OneConfig/Options' "shots/client-$n.log"
  tail -15 "shots/client-$n.log"
done
diff shots/options-1.txt shots/options-2.txt && echo "options.txt is the same after the restart"
grep -q '^DONE' shots/result-1.txt && grep -q '^DONE' shots/result-2.txt
