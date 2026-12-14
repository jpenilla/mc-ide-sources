#!/bin/bash
# Checks the notes under Prototypes that don't need an IDE: check-details.sh [lines] [projects] [sharing] [breakpoints] [rewrite] [speed]. All by default.
# Works on a copy, so your files aren't changed. For speed, leave the PC alone while it runs.
set -e
export BUILD=prototypes
. "$(dirname "$0")/env.sh"
copy="$cache/details/prototypes"
rm -rf "$copy"; mkdir -p "$copy"
(cd "$setups" && tar cf - --exclude=build --exclude=.gradle --exclude=.idea --exclude=bin .) | tar xf - -C "$copy"
cd "$root"
exec python3 "$root/tools/details.py" "$copy" "${@:-lines projects sharing breakpoints rewrite speed}"
