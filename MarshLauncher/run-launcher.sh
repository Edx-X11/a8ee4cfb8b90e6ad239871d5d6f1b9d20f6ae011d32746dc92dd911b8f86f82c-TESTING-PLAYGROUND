#!/usr/bin/env bash
# MarshLauncher without Gradle: builds build/libs/marshlauncher.jar with the JDK if it is missing or older than the
# sources, then starts it (with FlatLaf from the Gradle cache when it is there). Any JDK 21-25.
set -euo pipefail
cd "$(dirname "$0")"
BIN=""; [ -n "${JAVA_HOME:-}" ] && BIN="$JAVA_HOME/bin/"
JAR=build/libs/marshlauncher.jar
if [ ! -f "$JAR" ] || [ -n "$(find src/main/java -name '*.java' -newer "$JAR" | head -1)" ]; then
  echo "[LAUNCHER] Compiling MarshLauncher..."
  rm -rf build/launcher-classes; mkdir -p build/launcher-classes build/libs
  "${BIN}javac" --release 21 -encoding UTF-8 -nowarn -d build/launcher-classes $(find src/main/java -name '*.java')
  [ -d src/main/resources ] && cp -r src/main/resources/. build/launcher-classes/   # the hero art
  "${BIN}jar" --create --file "$JAR" --main-class xyz.etworks.marshlauncher.MarshLauncherApp -C build/launcher-classes .
fi
CP="$JAR"
GH="${GRADLE_USER_HOME:-$HOME/.gradle}"
FLAT=$(find "$GH/caches/modules-2/files-2.1/com.formdev/flatlaf" -name 'flatlaf-[0-9]*.jar' 2>/dev/null | grep -E '/flatlaf-[0-9.]+\.jar$' | sort -V | tail -1 || true)
[ -n "$FLAT" ] && CP="$CP:$FLAT"
EXTRA=""; [ "$(uname)" = "Darwin" ] && EXTRA="-Dapple.awt.application.name=MarshLauncher"
exec "${BIN}java" $EXTRA -cp "$CP" xyz.etworks.marshlauncher.MarshLauncherApp "$@"
