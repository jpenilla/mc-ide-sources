#!/bin/bash
# Makes every setup fresh, as if just cloned. Close the IDE first. Keeps Eclipse and downloaded files.
set -e
. "$(dirname "$0")/env.sh"
cd "$root"
for d in . setups/*/; do (cd "$d" && rm -rf .gradle .idea .project .classpath .settings build bin); done
rm -rf "$cache/workspace"
echo "Fresh."
