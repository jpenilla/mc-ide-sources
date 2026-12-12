#!/bin/bash
# Makes docs/mc-ide-sources.pdf from docs/index.html. Needs Chrome or Chromium.
set -e
cd "$(dirname "$0")/../docs"
chrome="$(command -v google-chrome-stable || command -v chromium || command -v google-chrome)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
# A wide page keeps the desktop layout. Rows stay whole across pages.
sed 's#@media(max-width:760px)#@media screen and (max-width:1px)#; s#</head>#<style>@page{size:13in 17in;margin:.45in}:root{color-scheme:light!important}main{padding:0}tr,li{break-inside:avoid}h2{break-after:avoid}</style></head>#' index.html > "$tmp/page.html"
"$chrome" --headless --disable-gpu --no-pdf-header-footer --virtual-time-budget=5000 --print-to-pdf="$PWD/mc-ide-sources.pdf" "file://$tmp/page.html" 2> /dev/null
