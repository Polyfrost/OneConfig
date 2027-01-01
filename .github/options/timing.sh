#!/bin/bash
set -eu
mkdir -p shots
t=minecraft/src/test/kotlin/org/polyfrost/oneconfig/test/mixin/OptionsSaveTest.kt
m=minecraft/src/main/java/org/polyfrost/oneconfig/internal/mixin/fixes/Mixin_SafeOptionsSave.java
python3 .github/options/timing.py "$t"
cp "$t" /tmp/timed.kt
measure() {
  echo "$1" >> /tmp/timing.txt
  for _ in 1 2 3; do
    ./gradlew :minecraft:1.8.9-ornithe:test --tests '*OptionsSaveTest.timing' --rerun || true
  done
}
measure fix
fix=$(git rev-parse HEAD)
git fetch -q origin v1
git checkout -q FETCH_HEAD -- minecraft/src/main
git rm -qf --ignore-unmatch "$m"
cp /tmp/timed.kt "$t"
measure base
git reset -q --hard "$fix"
echo 'org.gradle.mirror.maven.settings=true' >> gradle.properties
tee shots/timing.txt < /tmp/timing.txt
