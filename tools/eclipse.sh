#!/bin/bash
# Starts a self-contained Eclipse. Everything it writes goes in .local/. Downloads it the first time (Linux x86_64).
set -e
root="$(cd "$(dirname "$0")/.." && pwd)"; local="$root/.local"
release=2026-12
if [ ! -x "$local/eclipse/eclipse" ]; then
  file="eclipse-java-$release-R-linux-gtk-x86_64.tar.gz"
  url="https://download.eclipse.org/technology/epp/downloads/release/$release/R/$file"
  mkdir -p "$local"; cd "$local"
  curl -fLO "$url"; curl -fsSL "$url.sha512" | sha512sum -c; tar xf "$file"; rm "$file"
fi
# Gradle needs a JDK. Eclipse's own Java would also work, but this keeps it the same as your shell.
if [ -z "$JAVA_HOME" ]; then JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"; export JAVA_HOME; fi
mkdir -p "$local/home"; export GRADLE_USER_HOME="$local/gradle"
exec "$local/eclipse/eclipse" -data "$local/workspace" --launcher.appendVmargs -vmargs -Duser.home="$local/home"
