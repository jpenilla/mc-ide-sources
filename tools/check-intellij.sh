#!/bin/bash
# Imports the repo into IntelliJ with no window, and reports what IntelliJ sees: once fresh, once with the jars built.
# Uses your installed IntelliJ with separate settings. Set IDEA_HOME if it isn't found.
set -e
. "$(dirname "$0")/env.sh"
idea="${IDEA_HOME:-$HOME/.local/share/JetBrains/Toolbox/apps/intellij-idea-ultimate}"
[ -x "$idea/bin/idea.sh" ] || { echo "IntelliJ not found. Set IDEA_HOME."; exit 1; }
b="$cache/intellij-check"; rm -rf "$b"; mkdir -p "$b/classes" "$b/plugins/check/lib" "$b/config"
cp="$(find "$idea/lib" "$idea/plugins/java/lib" "$idea/plugins/gradle-plugin/lib" -name '*.jar' | paste -sd:)"
javac -nowarn -proc:none --release 21 -cp "$cp" -d "$b/classes" "$root"/tools/intellij-check/*.java
jar cf "$b/plugins/check/lib/check.jar" -C "$b/classes" . -C "$root/tools/intellij-check" META-INF
for d in config system plugins log; do echo "idea.$d.path=$b/$d"; done > "$b/idea.properties"
export IDEA_PROPERTIES="$b/idea.properties" IDEA_VM_OPTIONS="$b/idea.vmoptions"
run() {
  { echo "-Xmx2g"; echo "-Djava.awt.headless=true"; echo "-Dea.auto.report.allowed=false"; echo "-Dcheck.root=$setups"; echo "-Dcheck.out=$results/intellij-$1.tsv"; printf '%s\n' $CHECK_OPTS; } > "$IDEA_VM_OPTIONS"
  timeout "${CHECK_TIMEOUT:-400}" "$idea/bin/idea.sh" checkSources > "$results/intellij-$1.log" 2>&1 || { echo "IntelliJ failed. See $results/intellij-$1.log and $b/log/idea.log"; exit 1; }
}
"$root/tools/reset.sh" > /dev/null
rm -f "$results"/intellij-*.tsv
echo "IntelliJ: fresh import..."; run fresh
[ -z "$CHECK_ONCE" ] || exit 0
echo "IntelliJ: import with jars built..."; "$gradlew" -q -p "$setups" ${BUILD_TASK:-buildFakes} 2> /dev/null
rm -rf "$setups/.idea" # Otherwise it sometimes opens the old project without importing it
run built
"$root/tools/show.sh" intellij
