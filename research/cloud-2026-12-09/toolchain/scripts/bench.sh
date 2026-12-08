#!/bin/bash
export ANDROID_HOME=/tmp/android-sdk
out=/tmp/toolchain/bench.txt; : > $out
for v in fw fw2 fw3; do
  cd /tmp/toolchain/$v
  # warm-up daemon-less run to make sure deps are cached
  ./gradlew --no-daemon -q -I /tmp/toolchain/scripts/mirror.init.gradle.kts :app:compileDebugKotlin -Dorg.gradle.jvmargs="-Xmx3g" >/dev/null 2>&1
  for i in 1 2; do
    s=$(date +%s.%N)
    ./gradlew --no-daemon --offline -q -I /tmp/toolchain/scripts/mirror.init.gradle.kts :app:compileDebugKotlin --rerun-tasks --no-build-cache -Dorg.gradle.jvmargs="-Xmx3g" > /tmp/toolchain/bench_$v_$i.log 2>&1
    rc=$?
    e=$(date +%s.%N)
    echo "$v run$i rc=$rc $(echo "$e - $s" | bc)s" >> $out
  done
done
echo DONE >> $out
