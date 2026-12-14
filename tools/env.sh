# Shared settings. The Gradle build is in setups/ and not the repo root because Eclipse
# can't import a folder that holds its own workspace, which is in .cache/.
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
setups="$root/${BUILD:-setups}" # or prototypes
cache="$root/.cache"
gradlew="$setups/gradlew"; [ -f "$gradlew" ] || gradlew="$root/setups/gradlew"
[ -z "$GRADLE_INSTALLATION" ] || gradlew="$GRADLE_INSTALLATION/bin/gradle" # set by check-patched-gradle.sh
results="$cache/results${BUILD:+-${BUILD#.cache/}}"
mkdir -p "$cache/home" "$results"
export GRADLE_USER_HOME="$cache/${GRADLE_HOME_NAME:-gradle}"
# Gradle needs a JDK, not just a JRE.
if [ -z "$JAVA_HOME" ]; then JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"; fi
export JAVA_HOME
