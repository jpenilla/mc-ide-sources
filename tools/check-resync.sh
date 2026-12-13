#!/bin/bash
# Opens the prototypes in both IDEs, changes an access transformer, syncs again, and checks that the IDE shows the change.
# It runs on a copy. IntelliJ only notices changed jars with a window open, so it gets one on a hidden screen, which needs xvfb-run.
cd "$(dirname "$0")"
export BUILD=.cache/resync CHECK_ONCE=1
copy="../$BUILD"
opts="-Dcheck.resync=true -Dcheck.modules=10 -Dcheck.call=smallestEncompassingPowerOfTwo"
# Skips the questions IntelliJ asks on its first start.
window="-Djava.awt.headless=false -Dawt.toolkit.name=XToolkit -Didea.trust.all.projects=true -Didea.initially.ask.config=never
  -Djb.consents.confirmation.enabled=false -Djb.privacy.policy.text=<!--999.999--> -Dide.show.tips.on.startup.default.value=false"
fresh() { rm -rf ../.cache/resync; mkdir -p ../.cache; cp -r ../prototypes "$copy"; }
show() {
  echo; { printf '%s\tclasses, sources before\tafter the next sync\n' "$1"; cat "../.cache/results-resync/$1-fresh.tsv"; } | column -t -s $'\t'; echo
}
fresh; CHECK_OPTS="$opts" ./check-eclipse.sh && show eclipse
fresh; CHECK_OPTS="$opts $window" CHECK_TIMEOUT=900 env -u WAYLAND_DISPLAY xvfb-run -a -s "-screen 0 1600x1000x24" ./check-intellij.sh && show intellij
rm -rf ../.cache/resync
