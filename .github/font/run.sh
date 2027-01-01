#!/bin/bash
set -u
node=$1
here=$(cd "$(dirname "$0")" && pwd)
export LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5
rm -rf run minecraft/run minecraft/versions/$node/run
mkdir -p shots mods-extra
mmcp=mmcp-${node}-1.4.2.jar
curl -sfLo "mods-extra/$mmcp" "https://maven.deftu.dev/releases/dev/deftu/mmcp-${node}/1.4.2/${mmcp}" || exit 1
curl -sfLo /tmp/nunito.ttf 'https://raw.githubusercontent.com/google/fonts/main/ofl/nunito/Nunito%5Bwght%5D.ttf' || exit 1
case $node in
  1.8.9*) v=Z19zo37b/vanillahud-3.5.27%2B1.8.9.jar; e=5wR6OVTz/evergreenhud-3.10.7%2B1.8.9.jar
    export SDL_VIDEO_DRIVER=x11 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 ;;
  26.2*) v=6sDo9KH7/vanillahud-3.5.27%2B26.2.jar; e=pcv5EsFL/evergreenhud-3.10.7%2B26.2.jar ;;
esac
curl -sfLo mods-extra/vanillahud.jar "https://cdn.modrinth.com/data/pWXJaKrX/versions/$v" || exit 1
curl -sfLo mods-extra/evergreenhud.jar "https://cdn.modrinth.com/data/1yIQcc2b/versions/$e" || exit 1
for dir in run minecraft/run "minecraft/versions/$node/run"; do
  mkdir -p "$dir"
  printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\nguiScale:2\nmaxFps:260\nenableVsync:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nfullscreen:false\nrenderDistance:3\n' > "$dir/options.txt"
done
for n in 1 2; do
  JAVA_TOOL_OPTIONS="-Dfabric.noGui=true -Dfabric.addMods=$PWD/mods-extra/$mmcp:$PWD/mods-extra/vanillahud.jar:$PWD/mods-extra/evergreenhud.jar -Dmmcp.port=25599" \
    xvfb-run -a -s "-screen 0 1600x900x24 +extension GLX" ./gradlew ":minecraft:$node:runClient" > "shots/client-$n.log" 2>&1 &
  game=$!
  RUN=$n GAME=$game timeout 1500 python3 -u "$here/drive.py" 2>&1 | tee "shots/result-$n.txt"
  timeout 90 tail --pid=$game -f /dev/null || { pkill -f 'Knot[C]lient'; pkill -f '[X]vfb'; }
  wait $game
  tail -15 "shots/client-$n.log"
done
grep -rhoE '"(font|fontFamily|storedFont)" ?: ?"[^"]*"' run minecraft/run "minecraft/versions/$node/run" --include='*.json' 2>/dev/null | sort | uniq -c
grep -q '^DONE' shots/result-1.txt && grep -q '^DONE' shots/result-2.txt
