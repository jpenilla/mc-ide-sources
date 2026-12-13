#!/bin/bash
# Formats the findings page, or only checks it with --check. Needs nub.
set -e
cd "$(dirname "$0")/.."
nubx -y oxfmt@0.82.0 "$@" docs/index.html
