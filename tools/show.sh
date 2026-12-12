#!/bin/bash
# Prints the last results for an IDE: show.sh eclipse|intellij
. "$(dirname "$0")/env.sh"; r="$results"
echo; { printf '%s\tfresh import\tjars built\n' "$1"; join -t $'\t' "$r/$1-fresh.tsv" "$r/$1-built.tsv"; } | column -t -s $'\t'
