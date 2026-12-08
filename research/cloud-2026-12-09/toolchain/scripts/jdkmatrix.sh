#!/bin/bash
export ANDROID_HOME=/tmp/android-sdk
out=/tmp/toolchain/jdkmatrix.txt; : > $out
declare -A J=( [21]=/usr/lib/jvm/java-21-openjdk-amd64 [25]=/usr/lib/jvm/java-25-openjdk-amd64 [27]=/tmp/jdks/jdk-27.0.1.1 )
for v in fw fw2 fw3; do
 for j in 21 25 27; do
  cd /tmp/toolchain/$v
  export JAVA_HOME=${J[$j]}; export PATH=$JAVA_HOME/bin:/usr/bin:/bin
  log=/tmp/toolchain/jdk_${v}_${j}.log
  rm -rf .gradle/configuration-cache
  s=$(date +%s)
  ./gradlew --no-daemon --console=plain -I /tmp/toolchain/scripts/mirror.init.gradle.kts assembleDebug --rerun-tasks --no-build-cache -Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8" > $log 2>&1
  rc=$?
  echo "$v jdk$j rc=$rc $(( $(date +%s) - s ))s" >> $out
 done
done
echo DONE >> $out
