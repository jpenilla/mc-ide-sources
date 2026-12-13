#!/bin/bash
# The same checks, for real plugins: check-plugins.sh [name...], with names from plugins/. All of them by default.
# Every plugin downloads Minecraft itself, so this takes a while.
cd "$(dirname "$0")"
root="$(cd .. && pwd)"
export CHECK_OPTS="-Dcheck.modules=1 -Dcheck.call=containing -Dcheck.marker=BlockPos" CHECK_TIMEOUT=1800
all=(forgegradle neogradle loom vanillagradle unimined moddevgradle paperweight cloche loom-pr)

# What the plugin's docs say to run for the sources. The others make them when compiling.
task() {
  case "$1" in
    loom|unimined) echo genSources ;;
    vanillagradle) echo decompile ;;
    cloche) echo decompileMinecraft decompileCommonMinecraft ;;
    *) echo compileJava ;;
  esac
}

# Loom PR #1690 isn't published, so build the commit that the submodule points to.
build_loom_pr() (
  . ./env.sh
  src="$root/plugins/sources/fabric-loom"
  git -C "$root" submodule update --init --depth 1 plugins/sources/fabric-loom || exit 1
  commit="$(git -C "$src" rev-parse HEAD)"
  if [ "$(cat "$cache/loom-pr/commit" 2> /dev/null)" = "$commit" ]; then exit; fi
  echo "Building Loom PR #1690 ($commit)..."
  (cd "$src" && ./gradlew -q publishToMavenLocal -Dmaven.repo.local="$cache/loom-pr" -x test) || exit 1
  echo "$commit" > "$cache/loom-pr/commit"
)

# As if the plugin was never used: keeps only Gradle itself, JDKs and ordinary downloads.
fresh() (
  . ./env.sh
  cd "$GRADLE_USER_HOME" || exit 1
  for try in 1 2 3 4 5; do
    "$root/setups/gradlew" -p "$setups" --stop > /dev/null
    find . -mindepth 1 -maxdepth 1 ! -name wrapper ! -name jdks ! -name caches -exec rm -rf {} + 2> /dev/null
    [ -d caches ] || return 0
    find caches -mindepth 1 -maxdepth 1 ! -name modules-2 -exec rm -rf {} + 2> /dev/null && return 0
    sleep 2 # Gradle can take a moment to stop
  done
  echo "Could not clear $GRADLE_USER_HOME"; exit 1
)

[ $# -gt 0 ] || set -- "${all[@]}"
for name; do
  [ -f "$root/plugins/$name/src/main/java/mod/Main.java" ] || { echo "No plugin called $name"; exit 1; }
done
for name; do
  echo; echo "### $name"
  if [ "$name" = loom-pr ]; then build_loom_pr || { echo "Loom PR failed to build"; continue; }; fi
  # Each has its own Gradle home, so plugins can't see each other's files.
  export BUILD="plugins/$name" BUILD_TASK="$(task "$name")" GRADLE_HOME_NAME="gradle-plugins/$name"
  (. ./env.sh; mkdir -p "$GRADLE_USER_HOME"; rm -f "$results"/*.tsv)
  fresh; ./check-intellij.sh; fresh; ./check-eclipse.sh; fresh; ./reset.sh > /dev/null
done

echo
{
  printf 'plugin\tIntelliJ fresh\tIntelliJ built\tEclipse fresh\tEclipse built\n'
  for name; do
    printf '%s' "$name"
    for r in intellij-fresh intellij-built eclipse-fresh eclipse-built; do
      printf '\t%s' "$(cut -f2 "$root/.cache/results-plugins/$name/$r.tsv" 2> /dev/null || echo failed)"
    done
    echo
  done
} | column -t -s $'\t'
