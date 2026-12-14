#!/bin/bash
# The same checks as check.sh, for the prototypes. Downloads and decompiles Minecraft.
cd "$(dirname "$0")"
export BUILD=prototypes BUILD_TASK=compileJava
export CHECK_OPTS="-Dcheck.modules=10 -Dcheck.call=smallestEncompassingPowerOfTwo -Dcheck.marker=smallestEncompassingPowerOfTwo(final"
. ./env.sh
# Without this, the first import would reuse an earlier run's work.
fresh() {
  "$setups/gradlew" -p "$setups" --stop > /dev/null # Gradle remembers its transforms while it runs
  rm -rf "${cache:?}"/gradle/caches/minecraft-prototypes/{changed,decompiled,library,ready} "${cache:?}"/gradle/caches/build-cache-1
  for made in "$cache"/gradle/caches/*/transforms/*/transformed/{decompiled,minecraft.jar,minecraft-sources.jar}; do
    if [ -e "$made" ]; then rm -rf "$(dirname "$(dirname "$made")")"; fi
  done
}
fresh; ./check-eclipse.sh; fresh; ./check-intellij.sh; ./reset.sh > /dev/null
echo; grep -H 'Import took' "$results"/*.log | sed 's#.*/##; s#\.log:# #'
