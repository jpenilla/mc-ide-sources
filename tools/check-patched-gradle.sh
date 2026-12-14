#!/bin/bash
# Checks the setups in Eclipse with a copy of Gradle that has the patches in tools/gradle-patch applied:
#   gradle-40282.patch     project jars that aren't built from source sets are listed as libraries, with their sources
#   gradle-40285.patch     sync tasks run before the classpath is resolved
#   included-builds.patch  sync tasks of included builds run too
# To try only some of them: PATCHES="gradle-40282" tools/check-patched-gradle.sh
# The patches are for Gradle 9.9.4, which the setups use. The copy goes in .cache/, and the normal Gradle isn't changed.
set -e
. "$(dirname "$0")/env.sh"
patches="${PATCHES:-gradle-40282 gradle-40285 included-builds}"
"$gradlew" -q -p "$setups" --version > /dev/null # makes sure Gradle is downloaded
version=9.9.4
gradle="$(ls -d "$GRADLE_USER_HOME/wrapper/dists/gradle-$version-bin"/*/"gradle-$version")"
b="$cache/gradle-patched"; rm -rf "$b"; mkdir -p "$b/src"
cp -a --reflink=auto "$gradle" "$b/gradle"
for p in $patches; do
  patch="$root/tools/gradle-patch/$p.patch"
  for f in $(grep '^--- a/' "$patch" | cut -c7-); do
    [ -f "$b/src/$f" ] && continue
    mkdir -p "$b/src/$(dirname "$f")"
    curl -fsSL -o "$b/src/$f" "https://raw.githubusercontent.com/gradle/gradle/v$version/$f"
  done
  patch -s -p1 -d "$b/src" < "$patch"
done
# Compiles the changed classes of both modules together, and puts each in its own jar.
for module in ide ide-plugins; do
  mkdir -p "$b/classes/$module"
  files="$(find "$b/src/platforms/ide/$module/src/main" -name '*.java' 2> /dev/null || true)"; [ -n "$files" ] || continue
  javac -nowarn -proc:none --release 17 -cp "$b/classes/ide:$(ls "$gradle"/lib/*.jar "$gradle"/lib/plugins/*.jar | paste -sd:)" -d "$b/classes/$module" $files 2> "$b/javac-$module.log" \
    || { cat "$b/javac-$module.log"; exit 1; }
  (cd "$b/classes/$module"; jar uf "$b/gradle/lib/plugins/gradle-$module-$version.jar" .)
done
echo "Patched Gradle $version: $patches"
[ -z "$PATCH_ONLY" ] || exit 0

# Both Gradles have the same version, so one could use the other's daemon.
stop() { "$gradlew" -p "$setups" --stop > /dev/null; }
trap stop EXIT; stop
export GRADLE_INSTALLATION="$b/gradle"
# For the prototypes: BUILD=prototypes tools/check-patched-gradle.sh. The Project dependency prototype then leaves out
# its classpath hook, which is its workaround for gradle#40282.
if [ "$BUILD" = prototypes ]; then
  export ORG_GRADLE_PROJECT_gradleListsProjectJars=true BUILD_TASK=compileJava
  export CHECK_OPTS="-Dcheck.call=smallestEncompassingPowerOfTwo -Dcheck.marker=smallestEncompassingPowerOfTwo(final"
fi
"$root/tools/check-eclipse.sh" > /dev/null
patched="$results-patched-gradle"; rm -rf "$patched"; mkdir -p "$patched"; mv "$results"/eclipse-* "$patched/"
echo; { printf 'patched gradle\tfresh import\tjars built\n'; join -t $'\t' "$patched/eclipse-fresh.tsv" "$patched/eclipse-built.tsv"; } | column -t -s $'\t'
if [ -z "$BUILD" ]; then echo; echo "With the setups in an included build, the jars that Eclipse's sync made:"; "$root/tools/check-included.sh"; fi
