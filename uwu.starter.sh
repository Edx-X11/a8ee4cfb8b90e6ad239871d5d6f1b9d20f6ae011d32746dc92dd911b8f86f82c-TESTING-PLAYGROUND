#!/usr/bin/env bash
# Marshintine starter for macOS and Linux (Alpha v0.1.10) - the companion of uwu.starter.ps1.
# Usage: ./uwu.starter.sh [--portable] [--migrate-data] [other game arguments]
set -euo pipefail
cd "$(dirname "$0")"

# Logs: Desktop/marshilogs like the Windows starter, or the data folder when there is no Desktop.
if [ -d "$HOME/Desktop" ]; then
  LOG_DIR="$HOME/Desktop/marshilogs"
elif [ "$(uname -s)" = "Darwin" ]; then
  LOG_DIR="$HOME/Library/Application Support/Marshintine/logs"
else
  LOG_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/Marshintine/logs"
fi
mkdir -p "$LOG_DIR"
LATEST="$LOG_DIR/latest_run.log"

# Java 21: JAVA_HOME if set, else whatever java is on PATH.
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if ! command -v java >/dev/null 2>&1; then
  echo "[UWU] Java 21 was not found. Install a JDK 21 and set JAVA_HOME." >&2; exit 1
fi
JV=$(java -version 2>&1 | head -n1 | sed -E 's/.*version "([0-9]+).*/\1/')
if [ "${JV:-0}" -lt 21 ] 2>/dev/null; then echo "[UWU] Java $JV found, Marshintine needs 21 or newer." >&2; exit 1; fi

# Keep both copies of the custom terrain atlas in step with the master (the master itself is never touched).
MASTER="src/main/resources/textures/terrain_atlas_master.png"
mkdir -p textures
if [ -f "$MASTER" ]; then
  cp -f "$MASTER" src/main/resources/textures/terrain_atlas.png
  cp -f "$MASTER" textures/terrain_atlas.png
  echo "[SYNC] Restored custom terrain_atlas.png from master"
fi

if [ -x ./gradlew ]; then GRADLE=./gradlew; elif command -v gradle >/dev/null 2>&1; then GRADLE=gradle; else
  echo "[UWU] Neither ./gradlew nor gradle was found." >&2; exit 1; fi

echo "[UWU] Building and starting Marshintine..." | tee "$LATEST"
# Gradle resolves the right LWJGL natives for this OS and adds -XstartOnFirstThread on macOS (see build.gradle).
"$GRADLE" run --no-daemon -PgameArgs="$*" 2>&1 | tee -a "$LATEST"
