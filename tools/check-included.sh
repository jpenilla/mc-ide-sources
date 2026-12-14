#!/bin/bash
# Puts a copy of the setups in another build, as an included build, imports that fresh into each IDE,
# and lists which jars the sync made. The copy leaves out files from earlier imports: with those, Eclipse syncs the
# included build again by itself, as its own build. A setup with no jars means its task didn't run.
set -e
export BUILD=.cache/included CHECK_ONCE=1
. "$(dirname "$0")/env.sh"
rm -rf "$setups"; mkdir -p "$setups/app/src/main/java/app"
(cd "$root/setups"; tar c --exclude=build --exclude=.gradle --exclude=.idea --exclude=.project --exclude=.classpath --exclude=.settings --exclude=bin .) | { mkdir "$setups/inc"; tar x -C "$setups/inc"; }
cp -r "$root"/setups/{gradle,gradlew,gradle.properties} "$setups/"
printf 'rootProject.name = "outer"\nincludeBuild("inc")\ninclude("app")\n' > "$setups/settings.gradle.kts"
echo 'plugins { java }' > "$setups/app/build.gradle.kts"
echo 'package app; class A {}' > "$setups/app/src/main/java/app/A.java"
# The setups change the start parameter of the outermost build. This one changes its own build's, as the real plugins do.
own="$setups/inc/file-merged-idea-ext/build.gradle.kts"
cat > "$own" <<'KTS'
import org.gradle.internal.DefaultTaskExecutionRequest

plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:fakeMergedJar")))
}
KTS
jars() {
  for s in file-merged-synced file-merged-idea-ext file-merged-idea-task file-eclipse-hook variants-self-workarounds; do
    name=$s; [ $s = file-merged-idea-ext ] && name="start parameter of its own build"
    echo "  $name: $(cd "$setups/inc/$s"; find build -name '*.jar' 2> /dev/null | xargs -r -n1 basename | paste -sd' ' | grep . || echo none)"
  done
  find "$setups/inc" -maxdepth 2 -name build -type d -not -path '*/build-logic/*' -exec rm -rf {} +
}
[ -n "$GRADLE_INSTALLATION" ] || { "$root/tools/check-intellij.sh"; jars; } # check-patched-gradle.sh only needs Eclipse
"$root/tools/check-eclipse.sh"; jars
rm -rf "$setups"
