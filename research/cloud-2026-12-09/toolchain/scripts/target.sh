#!/bin/bash
export ANDROID_HOME=/tmp/android-sdk
export JAVA_HOME=/tmp/jdks/jdk-27.0.1.1; export PATH=$JAVA_HOME/bin:/usr/bin:/bin
out=/tmp/toolchain/target.txt; : > $out
cd /tmp/toolchain/fw2
cp app/build.gradle.kts /tmp/toolchain/fw2_build.gradle.kts.bak
for t in 25 27 21; do
  cp /tmp/toolchain/fw2_build.gradle.kts.bak app/build.gradle.kts
  sed -i "s/JvmTarget.JVM_17/JvmTarget.JVM_$t/; s/JavaVersion.VERSION_17/JavaVersion.VERSION_$t/g" app/build.gradle.kts
  rm -rf app/build .gradle/configuration-cache
  s=$(date +%s)
  ./gradlew --no-daemon --console=plain -I /tmp/toolchain/scripts/mirror.init.gradle.kts assembleDebug --no-build-cache -Dorg.gradle.jvmargs="-Xmx2500m -Dfile.encoding=UTF-8" -Pkotlin.daemon.jvmargs=-Xmx1500m > /tmp/toolchain/target_${t}_debug.log 2>&1
  rcd=$?
  rcr=skipped
  if [ $t != 21 ]; then ./gradlew --no-daemon --console=plain -I /tmp/toolchain/scripts/mirror.init.gradle.kts assembleRelease --no-build-cache -Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8" -Pkotlin.daemon.jvmargs=-Xmx1500m > /tmp/toolchain/target_${t}_release.log 2>&1; rcr=$?; fi
  rc="debug:$rcd release:$rcr"
  cls=$(find app/build/tmp/kotlin-classes/debug -name "*.class" | head -1)
  mv=$(javap -v "$cls" 2>/dev/null | grep -m1 "major version")
  apk=$(stat -c %s app/build/outputs/apk/release/app-release.apk 2>/dev/null)
  dex=$(unzip -lv app/build/outputs/apk/release/app-release.apk 2>/dev/null | awk '/\.dex$/{s+=$1} END{print s}')
  echo "target=$t rc=$rc $(( $(date +%s) - s ))s kotlin-class $mv releaseAPK=$apk dex=$dex" >> $out
  cp -r app/build/outputs/apk/release /tmp/toolchain/release_target_$t 2>/dev/null
done
cp /tmp/toolchain/fw2_build.gradle.kts.bak app/build.gradle.kts
echo DONE >> $out
