#!/bin/bash
# Checks the setups in a copy of IntelliJ with the fixes in tools/intellij-patch applied. Shows what works once they're in.
#   IDEA-379056       keeps the sources a project offers as a variant
#   IDEA-254862       asks for sources with the classpath's own attributes, so transforms change them too
#   IDEA-254862-ivy   does that in projects with an Ivy repository too. Needs IDEA-254862. Only an experiment:
#                     with Gradle 7.5, a library from an Ivy repository gets its classes jar as its sources.
# Give the names of the ones to apply, or nothing for the first two.
# The patches are for the Gradle plugin of IntelliJ IDEA 2026.3.0.1 (build 263.7307.353), whose source is Apache 2.0.
# Your IntelliJ isn't changed. The copy goes in .cache/, and takes no extra space on a file system that can share data.
set -e
. "$(dirname "$0")/env.sh"
patches=("$@"); [ $# -gt 0 ] || patches=(IDEA-379056 IDEA-254862)
for p in "${patches[@]}"; do [ -f "$root/tools/intellij-patch/$p.patch" ] || { echo "No patch $p in tools/intellij-patch."; exit 1; }; done
idea="${IDEA_HOME:-$HOME/.local/share/JetBrains/Toolbox/apps/intellij-idea-ultimate}"
[ -x "$idea/bin/idea.sh" ] || { echo "IntelliJ not found. Set IDEA_HOME."; exit 1; }
b="$cache/intellij-patched"; rm -rf "$b"; mkdir -p "$b/src" "$b/tooling" "$b/ide"
cp -a --reflink=auto "$idea" "$b/idea"
build="$(sed 's/^[A-Z]*-//' "$idea/build.txt")"
# The files the patches change, from the same build.
base="https://raw.githubusercontent.com/JetBrains/intellij-community/idea/$build/plugins/gradle"
for p in "${patches[@]}"; do
  for f in $(grep '^+++ b/' "$root/tools/intellij-patch/$p.patch" | cut -c7-); do
    [ -f "$b/src/$f" ] || { mkdir -p "$b/src/$(dirname "$f")"; curl -fsSL -o "$b/src/$f" "$base/$f"; }
  done
  patch -s -p1 -d "$b/src" < "$root/tools/intellij-patch/$p.patch"
done
lib="$b/idea/plugins/gradle-plugin/lib"
"$gradlew" -q -p "$root/setups" --version > /dev/null # makes sure Gradle is downloaded, to compile against
gradle="$(dirname "$(ls -d "$GRADLE_USER_HOME"/wrapper/dists/gradle-*-bin/*/gradle-*/lib | tail -1)")"
# One part runs inside Gradle, on Java 8 or newer. The other runs inside IntelliJ.
compile() { "${@:2}" 2> "$b/$1.log" || { cat "$b/$1.log"; exit 1; }; }
compile tooling javac -nowarn -proc:none --release 8 -cp "$(ls "$lib"/*.jar "$gradle"/lib/*.jar "$gradle"/lib/plugins/*.jar "$idea"/lib/*.jar | paste -sd:)" \
  -d "$b/tooling" $(find "$b/src/tooling-extension-impl/src" -name '*.java')
(cd "$b/tooling"; jar uf "$lib/gradle-tooling-extension-impl.jar" .)
if [ -d "$b/src/src" ]; then # only IDEA-379056 changes this part
  compile ide javac -nowarn -proc:none -cp "$(find "$idea/lib" "$idea/plugins/java/lib" "$lib" -name '*.jar' | paste -sd:)" \
    -d "$b/ide" $(find "$b/src/src" -name '*.java')
  (cd "$b/ide"; jar uf "$lib/intellij.gradle.jar" .)
fi
echo "Patched IntelliJ $build: ${patches[*]}."
# For the prototypes: BUILD=prototypes tools/check-patched-intellij.sh. With IDEA-379056, the variants prototype then
# leaves out its merged jar, which is its workaround for that issue.
if [ "$BUILD" = prototypes ]; then
  case " ${patches[*]} " in *" IDEA-379056 "*) export ORG_GRADLE_PROJECT_intellijKeepsProjectSources=true ;; esac
  export BUILD_TASK=compileJava CHECK_TIMEOUT=1500
  export CHECK_OPTS="-Dcheck.call=smallestEncompassingPowerOfTwo -Dcheck.marker=smallestEncompassingPowerOfTwo(final -Dcheck.modules=10"
fi
IDEA_HOME="$b/idea" "$root/tools/check-intellij.sh" > /dev/null
patched="$results-patched-intellij$(printf -- "-%s" "$@")"; patched="${patched%-}"; rm -rf "$patched"; mkdir -p "$patched"; mv "$results"/intellij-* "$patched/"
echo; { printf 'patched intellij\tfresh import\tjars built\n'; join -t $'\t' "$patched/intellij-fresh.tsv" "$patched/intellij-built.tsv"; } | column -t -s $'\t'
