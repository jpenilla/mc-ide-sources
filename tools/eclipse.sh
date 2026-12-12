#!/bin/bash
# Opens a self-contained Eclipse. Downloads it the first time (Linux x86_64).
set -e
. "$(dirname "$0")/env.sh"
release=2026-12
if [ ! -x "$cache/eclipse/eclipse" ]; then
  file="eclipse-java-$release-R-linux-gtk-x86_64.tar.gz"
  url="https://download.eclipse.org/technology/epp/downloads/release/$release/R/$file"
  cd "$cache"; curl -fLO "$url"; curl -fsSL "$url.sha512" | sha512sum -c; tar xf "$file"; rm "$file"
fi
[ "$1" = --install-only ] && exit 0
exec "$cache/eclipse/eclipse" -data "$cache/workspace" --launcher.appendVmargs -vmargs -Duser.home="$cache/home"
