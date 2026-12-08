#!/bin/bash
# usage: build.sh <projdir> <logname> [tasks...]
dir=$1; log=/tmp/toolchain/$2.log; shift 2
export ANDROID_HOME=/tmp/android-sdk
cd "$dir" || exit 1
rm -rf build-cache app/build build .gradle/configuration-cache
start=$(date +%s)
./gradlew --no-daemon --console=plain -I /tmp/toolchain/scripts/mirror.init.gradle.kts "$@" -Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8" -Pkotlin.daemon.jvmargs=-Xmx2g --warning-mode=all > "$log" 2>&1
rc=$?
echo "EXIT $rc ELAPSED $(( $(date +%s) - start ))s" >> "$log"
