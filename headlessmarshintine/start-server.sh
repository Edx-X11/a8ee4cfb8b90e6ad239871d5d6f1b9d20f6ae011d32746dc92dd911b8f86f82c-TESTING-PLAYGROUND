#!/bin/sh
# Marshintine headless server - Linux, macOS and FreeBSD.
#
#   ./start-server.sh                 start with marshintine_server_properties.prop (written on the first start)
#   ./start-server.sh --open          any flag here overrides the file (see README.md)
#
# Everything the server writes (realms, the settings file, bans, logs) stays in this folder.
# Memory: set MARSHINTINE_MEMORY (default 2G), e.g.  MARSHINTINE_MEMORY=4G ./start-server.sh
set -eu
cd "$(dirname "$0")"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then JAVA="$JAVA_HOME/bin/java"; else JAVA="java"; fi
if ! command -v "$JAVA" >/dev/null 2>&1; then
  echo "Java 21 or newer is needed. Install it (e.g. 'sudo apt install openjdk-21-jre-headless'," >&2
  echo "'brew install openjdk@21' or 'pkg install openjdk21') and try again." >&2
  exit 1
fi
MAJOR="$("$JAVA" -version 2>&1 | sed -nE 's/.*version "([0-9]+).*/\1/p' | head -n 1)"
if [ -n "$MAJOR" ] && [ "$MAJOR" -lt 21 ]; then
  echo "Java $MAJOR found; Marshintine needs Java 21 or newer." >&2
  exit 1
fi

MEM="${MARSHINTINE_MEMORY:-2G}"
exec "$JAVA" -Xms512M -Xmx"$MEM" -Djava.awt.headless=true -cp "lib/*" \
  xyz.etworks.marshintine.MarshintineSafeLauncher --server --portable "$@"
