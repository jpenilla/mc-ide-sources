#!/bin/bash
# Opens the prototypes in IntelliJ, presses its Attach Sources button, and checks that the sources are still there after
# another sync and after changing the Minecraft version. Runs on a copy, with a window on a hidden screen, like check-resync.sh.
cd "$(dirname "$0")"
export BUILD=.cache/click CHECK_ONCE=1
rm -rf ../.cache/click; mkdir -p ../.cache; cp -r ../prototypes ../.cache/click
CHECK_OPTS="-Dcheck.click=26.1 -Dcheck.modules=10 -Dcheck.call=smallestEncompassingPowerOfTwo -Dcheck.marker=smallestEncompassingPowerOfTwo(final
  -Djava.awt.headless=false -Dawt.toolkit.name=XToolkit -Didea.trust.all.projects=true -Didea.initially.ask.config=never
  -Djb.consents.confirmation.enabled=false -Djb.privacy.policy.text=<!--999.999--> -Dide.show.tips.on.startup.default.value=false" \
  CHECK_TIMEOUT=900 env -u WAYLAND_DISPLAY xvfb-run -a -s "-screen 0 1600x1000x24" ./check-intellij.sh || exit 1
echo; { printf 'intellij\topened\tclicked\tsynced again\tMinecraft updated\n'; cat ../.cache/results-click/intellij-fresh.tsv; } | column -t -s $'\t'
rm -rf ../.cache/click
