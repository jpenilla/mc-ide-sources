#!/bin/bash
# Prints the jar list Gradle hands Eclipse for each setup, without opening Eclipse.
# --sync first runs the tasks registered with synchronizationTasks, as an Eclipse import does.
set -e
root="$(cd "$(dirname "$0")/.." && pwd)"; lib="$root/.local/lib"; mkdir -p "$lib"
v=9.9.4; s=2.0.17
[ -f "$lib/api-$v.jar" ] || curl -fsSLo "$lib/api-$v.jar" "https://repo.gradle.org/gradle/libs-releases/org/gradle/gradle-tooling-api/$v/gradle-tooling-api-$v.jar"
[ -f "$lib/slf4j-$s.jar" ] || curl -fsSLo "$lib/slf4j-$s.jar" "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/$s/slf4j-api-$s.jar"
javac -cp "$lib/api-$v.jar" -d "$lib/classes" "$root/tools/EclipseView.java"
java -cp "$lib/classes:$lib/api-$v.jar:$lib/slf4j-$s.jar" EclipseView "$root" "$@" 2>&1 | grep -v 'SLF4J\|^WARNING'
