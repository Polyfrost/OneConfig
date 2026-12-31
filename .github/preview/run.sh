#!/bin/bash
set -u
node=$1
here=$(cd "$(dirname "$0")" && pwd)
export LIBGL_ALWAYS_SOFTWARE=1 MESA_GL_VERSION_OVERRIDE=4.5
python3 "$here/patch.py" || exit 1
mkdir -p shots mods-extra
v=1.4.2
mmcp=mmcp-${node}-${v}.jar
curl -sfLo "mods-extra/$mmcp" "https://maven.deftu.dev/releases/dev/deftu/mmcp-${node}/${v}/${mmcp}" || exit 1
case $node in
  1.8.9*) pc=GI8iV9qt/polycrosshair-2.1.1%2B1.8.9.jar ;;
  1.21.1-*) pc=Q0mOVp2e/polycrosshair-2.1.1%2B1.21.1.jar ;;
  1.21.11*) pc=8UZErqul/polycrosshair-2.1.1%2B1.21.11.jar ;;
  26.2*) pc=EAeAwaZc/polycrosshair-2.1.1%2B26.2.jar ;;
esac
curl -sfLo mods-extra/polycrosshair.jar "https://cdn.modrinth.com/data/obfJASPU/versions/$pc" || exit 1
case $node in 1.8.9*) export SDL_VIDEO_DRIVER=x11 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 ;; esac
for scale in 2 3; do
  for dir in run minecraft/run "minecraft/versions/$node/run"; do
    mkdir -p "$dir"
    printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\nguiScale:%s\nmaxFps:30\nenableVsync:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nfullscreen:false\n' "$scale" > "$dir/options.txt"
  done
  for extra in "mods-extra/$mmcp:mods-extra/polycrosshair.jar" "mods-extra/$mmcp"; do
    mods=$(echo "$extra" | tr ':' '\n' | sed "s|^|$PWD/|" | paste -sd:)
    JAVA_TOOL_OPTIONS="-Dfabric.noGui=true -Doneconfig.test=true -Dfabric.addMods=$mods -Dmmcp.port=25599" \
      xvfb-run -a -s "-screen 0 1600x900x24 +extension GLX" ./gradlew ":minecraft:$node:runClient" > "shots/client-$scale.log" 2>&1 &
    game=$!
    SCALE=$scale GAME=$game timeout 1500 python3 -u "$here/drive.py" 2>&1 | tee "shots/result-$scale.txt"
    status=${PIPESTATUS[0]}
    timeout 90 tail --pid=$game -f /dev/null || { pkill -f 'Knot[C]lient'; pkill -f '[X]vfb'; }
    wait $game
    [ "$status" != 3 ] && break
    echo "retrying without PolyCrosshair"
    cp "shots/client-$scale.log" "shots/client-$scale-polycrosshair.log"
  done
  tail -30 "shots/client-$scale.log"
done
grep -q '^DONE' shots/result-2.txt && grep -q '^DONE' shots/result-3.txt
