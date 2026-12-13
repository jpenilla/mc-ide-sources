#!/bin/bash
# The same checks as check.sh, for the prototypes. Downloads and decompiles Minecraft.
cd "$(dirname "$0")"
export BUILD=prototypes BUILD_TASK=compileJava
export CHECK_OPTS="-Dcheck.modules=4 -Dcheck.call=smallestEncompassingPowerOfTwo -Dcheck.marker=smallestEncompassingPowerOfTwo(final"
. ./env.sh
# Without this, the first import would reuse an earlier run's work.
fresh() { rm -rf "${cache:?}"/gradle/caches/minecraft-prototypes/{repo,decompiled}; }
fresh; ./check-eclipse.sh; fresh; ./check-intellij.sh; ./reset.sh > /dev/null
echo; grep -H 'Import took' "$results"/*.log | sed 's#.*/##; s#\.log:# #'
