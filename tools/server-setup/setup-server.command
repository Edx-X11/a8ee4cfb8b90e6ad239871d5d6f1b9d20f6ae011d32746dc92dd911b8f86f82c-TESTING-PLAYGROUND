#!/bin/sh
# macOS: double-click to set up a Marshintine server (asks with dialogs). Same as setup-server.sh.
cd "$(dirname "$0")"
exec sh ./setup-server.sh "$@"
