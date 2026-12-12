#!/bin/bash
# Makes every setup fresh, as if just cloned. Close the IDE first. Keeps Eclipse and downloaded files.
set -e
cd "$(dirname "$0")/.."
rm -rf .gradle .idea .project .settings .classpath build bin .local/workspace
for d in setups/*/; do (cd "$d" && rm -rf build bin .gradle .idea .project .classpath .settings); done
echo "Fresh."
