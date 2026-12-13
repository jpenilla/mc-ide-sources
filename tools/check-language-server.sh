#!/bin/bash
# The same checks in Eclipse's Java language server, which Zed, Neovim and others use: once by itself, and once with the
# build server that VS Code's Gradle extension uses by default. Downloads both the first time. Needs Python.
# For the prototypes: BUILD=prototypes tools/check-language-server.sh
set -e
. "$(dirname "$0")/env.sh"
home="$cache/language-server"
if [ ! -d "$home/jdtls/plugins" ]; then
  mkdir -p "$home/jdtls"; url=https://download.eclipse.org/jdtls/snapshots
  curl -fsSL "$url/$(curl -fsSL "$url/latest.txt")" | tar xz -C "$home/jdtls"
fi
if [ ! -d "$home/vscode-gradle/extension" ]; then
  version=3.18.0
  curl -fsSL -o "$home/gradle.vsix" "https://open-vsx.org/api/vscjava/vscode-gradle/$version/file/vscjava.vscode-gradle-$version.vsix"
  unzip -q "$home/gradle.vsix" -d "$home/vscode-gradle"; rm "$home/gradle.vsix"
fi
method=hello; marker=SOURCES_ATTACHED
if [ "$BUILD" = prototypes ]; then method=smallestEncompassingPowerOfTwo; marker="$method(final"; fi
for mode in eclipse vscode; do
  name="language-server-$mode"; rm -f "$results/$name"-*.tsv
  for state in fresh built; do
    "$root/tools/reset.sh" > /dev/null
    if [ $state = built ]; then "$setups/gradlew" -q -p "$setups" "$([ "$BUILD" = prototypes ] && echo compileJava || echo buildFakes)" 2> /dev/null; fi
    echo "Language server, $mode: $state..."
    timeout 900 python3 -I "$root/tools/language-server-check/check.py" $mode "$home" "$setups" "$results/$name-$state.tsv" "$method" "$marker"
  done
  "$root/tools/show.sh" "$name"
done
"$root/tools/reset.sh" > /dev/null
