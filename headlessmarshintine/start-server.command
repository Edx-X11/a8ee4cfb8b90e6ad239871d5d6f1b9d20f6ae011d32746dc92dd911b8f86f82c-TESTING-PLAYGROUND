#!/bin/sh
# macOS: double-click this file in Finder to start the server in a Terminal window.
cd "$(dirname "$0")"
exec ./start-server.sh "$@"
