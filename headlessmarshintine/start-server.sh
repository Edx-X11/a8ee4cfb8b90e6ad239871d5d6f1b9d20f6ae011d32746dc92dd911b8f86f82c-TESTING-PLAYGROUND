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

# v0.1.167: the setup tool keeps the memory choice in memory.env
if [ -z "${MARSHINTINE_MEMORY:-}" ] && [ -f memory.env ]; then
  MARSHINTINE_MEMORY="$(sed -n 's/^MARSHINTINE_MEMORY=\([0-9][0-9]*[MGmg]\)$/\1/p' memory.env | head -n 1)"
fi
MEM="${MARSHINTINE_MEMORY:-2G}"

# v0.1.167: an update downloaded with `update` waits in updates/next/; it is moved into place here, before Java
# starts (the old files go to updates/previous/). Settings, realms, plugins and bans are never touched.
apply_update() {
  [ -d updates/next/lib ] || return 0
  echo "Applying the downloaded update ($(cat updates/next/version.txt 2>/dev/null || echo new version))"
  rm -rf updates/previous
  mkdir -p updates/previous
  for d in lib data scripts structures; do
    if [ -d "updates/next/$d" ]; then
      [ -d "$d" ] && mv "$d" "updates/previous/$d"
      mv "updates/next/$d" "$d"
    fi
  done
  [ -f updates/next/version.txt ] && cp updates/next/version.txt version.txt
  rm -rf updates/next
}

# `restart` at the console ends Java with code 3: start again (after any update).
while :; do
  apply_update
  set +e
  "$JAVA" -Xms512M -Xmx"$MEM" -Djava.awt.headless=true -cp "lib/*" \
    xyz.etworks.marshintine.MarshintineSafeLauncher --server --portable "$@"
  code=$?
  set -e
  [ "$code" -eq 3 ] || exit "$code"
  echo "Restarting the server..."
done
