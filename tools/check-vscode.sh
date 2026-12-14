#!/bin/bash
# Opens a fresh copy of the setups in VS Code with its Java and Gradle extensions and their default settings, closes it,
# and opens it again. Reports what VS Code shows each time. Uses your installed VS Code with a separate profile, on a
# hidden screen, so it needs xvfb-run.
set -e
export BUILD=.cache/vscode-setups
. "$(dirname "$0")/env.sh"
home="$cache/vscode"; mkdir -p "$home/data/User"
code=(code --user-data-dir "$home/data" --extensions-dir "$home/extensions")
for e in redhat.java vscjava.vscode-gradle; do "${code[@]}" --install-extension "$e" > /dev/null 2>&1; done
"${code[@]}" --list-extensions --show-versions 2> /dev/null
cat > "$home/data/User/settings.json" <<JSON
{ "telemetry.telemetryLevel": "off", "redhat.telemetry.enabled": false, "extensions.autoUpdate": false, "update.mode": "none",
  "java.jdt.ls.java.home": "$JAVA_HOME", "java.import.gradle.java.home": "$JAVA_HOME", "java.import.gradle.user.home": "$GRADLE_USER_HOME" }
JSON
rm -rf "$setups" "$home/data/User/workspaceStorage"; mkdir -p "$setups"
(cd "$root/setups"; tar c --exclude=build --exclude=bin --exclude=.gradle --exclude=.idea --exclude=.project --exclude=.classpath --exclude=.settings .) | tar x -C "$setups"
rm -f "$results"/vscode-*
for state in first again; do
  echo "VS Code: opening the setups ($state)..."
  CHECK_OUT="$results/vscode-$state.tsv" timeout 900 env -u WAYLAND_DISPLAY -u VSCODE_IPC_HOOK_CLI xvfb-run -a "${code[@]}" --wait \
    --ozone-platform=x11 --disable-gpu --disable-workspace-trust --skip-welcome --skip-release-notes --password-store=basic \
    --extensionDevelopmentPath="$root/tools/vscode-check" --extensionTestsPath="$root/tools/vscode-check/check.js" "$setups" \
    > "$results/vscode-$state.log" 2>&1 || true
  [ -f "$results/vscode-$state.tsv" ] || { echo "VS Code failed. See $results/vscode-$state.log"; exit 1; }
done
echo; { printf 'vscode\tfirst open\topened again\n'; join -t $'\t' "$results/vscode-first.tsv" "$results/vscode-again.tsv"; } | column -t -s $'\t'
rm -rf "$setups"
