#!/bin/sh
# Builds welcome_jar.jar against the server's own jar (run from this folder; needs a JDK 21).
set -eu
SERVER="${1:-../..}"
rm -rf out && mkdir out
javac --release 21 -cp "$SERVER/lib/*" -d out $(find src -name '*.java')
cp marsh-plugin.rbis out/
(cd out && jar cf ../welcome_jar.jar .)
echo "Built welcome_jar.jar - copy it into $SERVER/plugins/"
