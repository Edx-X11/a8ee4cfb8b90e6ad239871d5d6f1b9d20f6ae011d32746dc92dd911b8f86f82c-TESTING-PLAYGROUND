#!/usr/bin/env bash
# Marshintine packaging for Linux and macOS (Alpha v0.1.11). Windows: packaging/package.ps1.
#
#   packaging/package.sh                 build everything this OS can make
#   TYPES="app tar" packaging/package.sh only some outputs   (Linux: app tar deb appimage | macOS: app dmg)
#   SKIP_BUILD=1 packaging/package.sh    reuse build/package/game and MarshLauncher/build/package/launcher
#
# Needs a JDK 21 (jlink, jpackage, jdeps). Linux .deb also needs dpkg-deb and fakeroot; the AppImage needs
# appimagetool on PATH (otherwise the AppDir is left ready). macOS .dmg needs hdiutil (built in).
# Results land in build/dist/. The installed app is MarshLauncher; the game sits next to it in game/.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
OS="$(uname -s)"
VERSION="$(sed -nE "s/^version = '([^']+)'.*/\1/p" build.gradle)"
WORK="$ROOT/build/package"; DIST="$ROOT/build/dist"; ICONS="$ROOT/packaging/icons"
NAME="Marshintine"; VENDOR="RBIndustries"; ID="xyz.etworks.marshintine"
mkdir -p "$WORK" "$DIST"
for t in jlink jpackage jdeps; do command -v $t >/dev/null || { echo "[PKG] $t not found: use a full JDK 21" >&2; exit 1; }; done

case "$OS" in
  Darwin) ARCH="$(uname -m)"; NAT=$([ "$ARCH" = "arm64" ] && echo natives-macos-arm64 || echo natives-macos); DEF_TYPES="app dmg" ;;
  Linux)  ARCH="$(uname -m)"; NAT=$([ "$ARCH" = "aarch64" ] && echo natives-linux-arm64 || echo natives-linux); DEF_TYPES="app tar deb rpm appimage" ;;
  FreeBSD) exec "$ROOT/packaging/package-freebsd.sh" ;;   # v0.1.18: no jpackage on FreeBSD; see that script
  *) echo "[PKG] use packaging/package.ps1 on Windows" >&2; exit 1 ;;
esac
TYPES="${TYPES:-$DEF_TYPES}"
has() { case " $TYPES " in *" $1 "*) return 0 ;; *) return 1 ;; esac; }

# The EULA and licence travel inside every package (next to the launcher)
cp_legal() { for f in LICENSE EULA.md README.md; do [ -f "$ROOT/$f" ] && cp "$ROOT/$f" "$1/"; done; }

# 1. Build the game (with this OS's natives) and the launcher
if [ "${SKIP_BUILD:-0}" != "1" ]; then
  if [ -x ./gradlew ]; then G=./gradlew; else G=gradle; fi
  "$G" --no-daemon stageGame -PlwjglTargets="$NAT"
  "$G" --no-daemon -p MarshLauncher stageLauncher
fi
GAME="$WORK/game"; LAUNCHER="$ROOT/MarshLauncher/build/package/launcher"
[ -f "$GAME/lib/marshintine.jar" ] || { echo "[PKG] $GAME/lib/marshintine.jar is missing" >&2; exit 1; }
[ -f "$LAUNCHER/marshlauncher.jar" ] || { echo "[PKG] $LAUNCHER/marshlauncher.jar is missing" >&2; exit 1; }

# 2. jpackage input: the launcher jars at the top, the game in game/
rm -rf "$WORK/input" "$WORK/runtime" "$WORK/image"
mkdir -p "$WORK/input"
cp -R "$LAUNCHER/." "$WORK/input/"
cp -R "$GAME" "$WORK/input/game"
cp_legal "$WORK/input"

# 3. A trimmed Java runtime: whatever jdeps finds, plus what reflection, crypto and LWJGL need
BASE="java.base,java.desktop,java.logging,java.management,java.naming,java.net.http,java.scripting,jdk.crypto.ec,jdk.httpserver,jdk.unsupported,jdk.zipfs"
FOUND="$(jdeps --multi-release 21 --ignore-missing-deps --print-module-deps $(find "$WORK/input" -name '*.jar') 2>/dev/null || true)"
MODS="$(echo "$BASE,$FOUND" | tr ',' '\n' | sed '/^$/d' | sort -u | paste -sd, -)"
echo "[PKG] runtime modules: $MODS"
jlink --add-modules "$MODS" --strip-debug --no-header-files --no-man-pages --compress=zip-6 --output "$WORK/runtime"

# 4. The app image (macOS wants a first version number above 0, so 0.x.y is shipped as bundle version 1.x.y
#    and the real version goes into CFBundleShortVersionString below)
APPVER="$VERSION"; [ "$OS" = "Darwin" ] && APPVER="1.${VERSION#*.}"
ICON="$ICONS/marshintine.png"; [ "$OS" = "Darwin" ] && ICON="$ICONS/marshintine.icns"
jpackage --type app-image --name "$NAME" --app-version "$APPVER" --vendor "$VENDOR" \
  --description "Marshintine - a Scottish Highlands sandbox" --icon "$ICON" \
  --input "$WORK/input" --main-jar marshlauncher.jar --main-class xyz.etworks.marshlauncher.MarshLauncherApp \
  --runtime-image "$WORK/runtime" --java-options "-Dfile.encoding=UTF-8" --dest "$WORK/image" \
  $( [ "$OS" = "Darwin" ] && echo "--mac-package-identifier $ID --mac-package-name $NAME" )
echo "[PKG] app image: $WORK/image"

if [ "$OS" = "Darwin" ]; then
  APP="$WORK/image/$NAME.app"; PL="$APP/Contents/Info.plist"; PB=/usr/libexec/PlistBuddy
  set_key() { "$PB" -c "Delete :$1" "$PL" >/dev/null 2>&1 || true; "$PB" -c "Add :$1 $2 $3" "$PL"; }
  set_key CFBundleShortVersionString string "$VERSION"
  set_key CFBundleDisplayName string "$NAME"
  set_key NSHighResolutionCapable bool true
  set_key NSSupportsAutomaticGraphicsSwitching bool true
  set_key LSApplicationCategoryType string public.app-category.adventure-games
  set_key LSMinimumSystemVersion string 11.0
  set_key NSHumanReadableCopyright string "Marshintine (c) RBIndustries"
  has app && { rm -rf "$DIST/$NAME.app"; cp -R "$APP" "$DIST/"; echo "[PKG] $DIST/$NAME.app (unsigned; sign with codesign before sharing)"; }
  has dmg && { jpackage --type dmg --app-image "$APP" --name "$NAME" --app-version "$APPVER" --vendor "$VENDOR" --license-file "$ROOT/LICENSE" --dest "$DIST"; for d in "$DIST"/*.dmg; do case "$d" in *-macos-*) ;; *) mv "$d" "$DIST/$NAME-$VERSION-macos-$ARCH.dmg" ;; esac; done; echo "[PKG] dmg in $DIST"; }
else
  IMG="$WORK/image/$NAME"
  echo "$VERSION" > "$IMG/lib/app/game/version.txt"
  has app && { rm -rf "$DIST/$NAME"; cp -R "$IMG" "$DIST/"; }
  has tar && { tar -C "$WORK/image" -czf "$DIST/$NAME-$VERSION-linux-$ARCH.tar.gz" "$NAME"; echo "[PKG] $DIST/$NAME-$VERSION-linux-$ARCH.tar.gz"; }
  if has deb; then
    if command -v dpkg-deb >/dev/null && command -v fakeroot >/dev/null; then
      jpackage --type deb --app-image "$IMG" --name "$NAME" --app-version "$VERSION" --vendor "$VENDOR" --dest "$DIST" \
        --linux-package-name marshintine --linux-shortcut --linux-menu-group Game --linux-app-category games --icon "$ICONS/marshintine.png" \
        --license-file "$ROOT/LICENSE"
      echo "[PKG] deb in $DIST"
    else echo "[PKG] skipped .deb: install dpkg-deb and fakeroot"; fi
  fi
  if has rpm; then   # v0.1.18: Fedora, openSUSE, RHEL
    if command -v rpmbuild >/dev/null; then
      jpackage --type rpm --app-image "$IMG" --name "$NAME" --app-version "$VERSION" --vendor "$VENDOR" --dest "$DIST" \
        --linux-package-name marshintine --linux-shortcut --linux-menu-group Game --linux-app-category games --icon "$ICONS/marshintine.png" \
        --license-file "$ROOT/LICENSE"
      echo "[PKG] rpm in $DIST"
    else echo "[PKG] skipped .rpm: install rpm-build"; fi
  fi
  if has appimage; then
    AD="$WORK/$NAME.AppDir"; rm -rf "$AD"; mkdir -p "$AD/usr"
    cp -R "$IMG/." "$AD/usr/"
    cp "$ICONS/marshintine.png" "$AD/marshintine.png"
    printf '#!/bin/sh\nHERE="$(dirname "$(readlink -f "$0")")"\nexec "$HERE/usr/bin/%s" "$@"\n' "$NAME" > "$AD/AppRun"; chmod +x "$AD/AppRun"
    printf '[Desktop Entry]\nType=Application\nName=%s\nComment=A Scottish Highlands sandbox\nExec=%s\nIcon=marshintine\nCategories=Game;\nTerminal=false\n' "$NAME" "$NAME" > "$AD/marshintine.desktop"
    if command -v appimagetool >/dev/null; then
      ARCH="$ARCH" appimagetool "$AD" "$DIST/$NAME-$VERSION-$ARCH.AppImage"; echo "[PKG] $DIST/$NAME-$VERSION-$ARCH.AppImage"
    else echo "[PKG] AppDir ready at $AD - run: appimagetool \"$AD\""; fi
  fi
fi
echo "[PKG] done: $DIST"
