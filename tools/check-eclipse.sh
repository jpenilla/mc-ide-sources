#!/bin/bash
# Imports the repo into Eclipse with no window, and reports what Eclipse sees: once fresh, once with the jars built.
set -e
. "$(dirname "$0")/env.sh"
ecl="$cache/eclipse"
"$root/tools/eclipse.sh" --install-only
b="$cache/eclipse-check"; rm -rf "$b"; mkdir -p "$b/classes"
javac -nowarn --release 21 -cp "$ecl/plugins/*" -d "$b/classes" "$root"/tools/eclipse-check/*.java
jar cfm "$b/check.jar" "$root/tools/eclipse-check/MANIFEST.MF" -C "$b/classes" . -C "$root/tools/eclipse-check" plugin.xml
# Its own configuration folder, so the normal Eclipse isn't changed.
cp -r "$ecl/configuration" "$b/configuration"
sed -i "s#,plugins/#,$ecl/plugins/#" "$b/configuration/org.eclipse.equinox.simpleconfigurator/bundles.info"
echo "check,1.0.0,file:$b/check.jar,4,false" >> "$b/configuration/org.eclipse.equinox.simpleconfigurator/bundles.info"
run() {
  "$ecl/eclipse" -nosplash --launcher.suppressErrors -consoleLog -application check.app -configuration "$b/configuration" -data "$b/workspace" \
    --launcher.appendVmargs -vmargs -Duser.home="$cache/home" -Dcheck.root="$setups" -Dcheck.out="$results/eclipse-$1.tsv" $CHECK_OPTS > "$results/eclipse-$1.log" 2>&1 \
    || { echo "Eclipse failed. See $results/eclipse-$1.log"; exit 1; }
}
"$root/tools/reset.sh" > /dev/null
rm -f "$results"/eclipse-*.tsv
echo "Eclipse: fresh import..."; run fresh
[ -z "$CHECK_ONCE" ] || exit 0
echo "Eclipse: import with jars built..."; "$gradlew" -q -p "$setups" ${BUILD_TASK:-buildFakes} 2> /dev/null; run built
"$root/tools/show.sh" eclipse
