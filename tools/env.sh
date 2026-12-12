# Shared settings. IDE files stay outside the repo: Eclipse can't import a folder that holds its own workspace.
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cache="${XDG_CACHE_HOME:-$HOME/.cache}/mc-ide-sources"
results="$cache/results"
mkdir -p "$cache/home" "$results"
export GRADLE_USER_HOME="$cache/gradle"
# Gradle needs a JDK, not just a JRE.
if [ -z "$JAVA_HOME" ]; then JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"; fi
export JAVA_HOME
