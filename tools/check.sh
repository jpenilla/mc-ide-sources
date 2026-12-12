#!/bin/bash
# Checks every setup in Eclipse and IntelliJ, with no windows or clicking.
cd "$(dirname "$0")"
./check-eclipse.sh; ./check-intellij.sh; ./reset.sh > /dev/null
