#!/bin/sh
# Marshintine packaging for FreeBSD (Alpha v0.1.18). jpackage does not exist on FreeBSD, so this builds:
#   build/dist/Marshintine-<version>-freebsd-amd64.tar.gz   a self-contained folder (trimmed Java runtime when jlink is
#                                                            there, else the system openjdk21) with bin/marshintine
#   build/dist/marshintine-<version>.pkg                     a pkg(8) package installing to /usr/local/share/marshintine,
#                                                            /usr/local/bin/marshintine and a desktop entry
# Needs: pkg install openjdk21 curl (and for the game itself at run time: xorg libs, mesa-libs, which any desktop has).
# LWJGL ships FreeBSD natives for amd64 only.
set -eu
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
VERSION="$(sed -nE "s/^version = '([^']+)'.*/\1/p" build.gradle)"
WORK="$ROOT/build/package"; DIST="$ROOT/build/dist"; NAME="Marshintine"
mkdir -p "$WORK" "$DIST"
JAVA_HOME="${JAVA_HOME:-/usr/local/openjdk21}"; export JAVA_HOME; PATH="$JAVA_HOME/bin:$PATH"; export PATH
command -v java >/dev/null || { echo "[PKG] no Java: pkg install openjdk21" >&2; exit 1; }

# Build without Gradle (Gradle's native helpers are unreliable on FreeBSD): javac + jar, libraries from Maven Central
LWJGL=3.3.6; FLATLAF=3.5.4; M2=https://repo1.maven.org/maven2
get() { [ -f "$2" ] || { if command -v curl >/dev/null; then curl -fsSL -o "$2" "$1"; else fetch -q -o "$2" "$1"; fi; } }
if [ "${SKIP_BUILD:-0}" != "1" ]; then
  DEPS="$WORK/deps"; mkdir -p "$DEPS"
  for m in lwjgl lwjgl-glfw lwjgl-opengl; do
    get "$M2/org/lwjgl/$m/$LWJGL/$m-$LWJGL.jar" "$DEPS/$m-$LWJGL.jar"
    get "$M2/org/lwjgl/$m/$LWJGL/$m-$LWJGL-natives-freebsd.jar" "$DEPS/$m-$LWJGL-natives-freebsd.jar"
  done
  get "$M2/com/formdev/flatlaf/$FLATLAF/flatlaf-$FLATLAF.jar" "$DEPS/flatlaf-$FLATLAF.jar"
  # the game
  rm -rf "$WORK/fbclasses" "$WORK/game"; mkdir -p "$WORK/fbclasses" "$WORK/game/lib"
  find src/main/java -name '*.java' > "$WORK/sources.txt"
  javac --release 21 -nowarn -encoding UTF-8 -proc:none -d "$WORK/fbclasses" -cp "libs/rbis.jar:$DEPS/*" @"$WORK/sources.txt"
  cp -R src/main/resources/. "$WORK/fbclasses/"
  printf 'Main-Class: xyz.etworks.marshintine.MarshintineSafeLauncher\nImplementation-Version: %s\n' "$VERSION" > "$WORK/game.mf"
  jar --create --file "$WORK/game/lib/marshintine.jar" --manifest "$WORK/game.mf" -C "$WORK/fbclasses" .
  cp libs/rbis.jar "$DEPS"/lwjgl*.jar "$WORK/game/lib/"
  for d in data scripts structures mods textures skins; do [ -d "$d" ] && cp -R "$d" "$WORK/game/"; done
  for f in CHANGELOG.md marshintine.conf project.rbiproj.rbinbt; do [ -f "$f" ] && cp "$f" "$WORK/game/"; done
  # the launcher
  LDIR="$ROOT/MarshLauncher/build/package/launcher"; rm -rf "$WORK/lclasses" "$LDIR"; mkdir -p "$WORK/lclasses" "$LDIR"
  javac --release 21 -nowarn -encoding UTF-8 -d "$WORK/lclasses" -cp "$DEPS/flatlaf-$FLATLAF.jar" $(find MarshLauncher/src/main/java -name '*.java')
  [ -d MarshLauncher/src/main/resources ] && cp -R MarshLauncher/src/main/resources/. "$WORK/lclasses/"
  jar --create --file "$LDIR/marshlauncher.jar" --main-class xyz.etworks.marshlauncher.MarshLauncherApp -C "$WORK/lclasses" .
  cp "$DEPS/flatlaf-$FLATLAF.jar" "$LDIR/"
fi
GAME="$WORK/game"; LAUNCHER="$ROOT/MarshLauncher/build/package/launcher"
[ -f "$GAME/lib/marshintine.jar" ] || { echo "[PKG] $GAME/lib/marshintine.jar is missing" >&2; exit 1; }

APP="$WORK/freebsd/$NAME"; rm -rf "$WORK/freebsd"; mkdir -p "$APP/bin" "$APP/lib"
cp -R "$LAUNCHER/." "$APP/lib/"
cp -R "$GAME" "$APP/lib/game"
echo "$VERSION" > "$APP/lib/game/version.txt"
for f in LICENSE EULA.md README.md; do [ -f "$ROOT/$f" ] && cp "$ROOT/$f" "$APP/"; done
cp "$ROOT/packaging/icons/marshintine.png" "$APP/marshintine.png"

if command -v jlink >/dev/null; then
  MODS="java.base,java.desktop,java.logging,java.management,java.naming,java.net.http,java.scripting,jdk.crypto.ec,jdk.httpserver,jdk.unsupported,jdk.zipfs"
  jlink --add-modules "$MODS" --strip-debug --no-header-files --no-man-pages --output "$APP/runtime" && echo "[PKG] bundled a trimmed runtime"
fi

cat > "$APP/bin/marshintine" <<'SH'
#!/bin/sh
# Starts MarshLauncher (the game is started from it). Uses the bundled runtime when present, else openjdk21.
HERE="$(cd "$(dirname "$(readlink -f "$0")")/.." && pwd)"
JAVA="$HERE/runtime/bin/java"
[ -x "$JAVA" ] || JAVA="${JAVA_HOME:-/usr/local/openjdk21}/bin/java"
[ -x "$JAVA" ] || JAVA="$(command -v java)"
cd "$HERE/lib" && exec "$JAVA" -Dfile.encoding=UTF-8 -cp "$HERE/lib/*" xyz.etworks.marshlauncher.MarshLauncherApp "$@"   # finds lib/game next to its jar
SH
chmod +x "$APP/bin/marshintine"

tar -C "$WORK/freebsd" -czf "$DIST/$NAME-$VERSION-freebsd-amd64.tar.gz" "$NAME"
echo "[PKG] $DIST/$NAME-$VERSION-freebsd-amd64.tar.gz"

# pkg(8) package
if command -v pkg >/dev/null; then
  STAGE="$WORK/pkgroot"; rm -rf "$STAGE"; mkdir -p "$STAGE/usr/local/share" "$STAGE/usr/local/bin" "$STAGE/usr/local/share/applications" "$STAGE/usr/local/share/pixmaps"
  cp -R "$APP" "$STAGE/usr/local/share/marshintine"
  ln -s ../share/marshintine/bin/marshintine "$STAGE/usr/local/bin/marshintine"
  cp "$APP/marshintine.png" "$STAGE/usr/local/share/pixmaps/marshintine.png"
  printf '[Desktop Entry]\nType=Application\nName=Marshintine\nComment=A Scottish Highlands sandbox\nExec=marshintine\nIcon=marshintine\nCategories=Game;\nTerminal=false\n' > "$STAGE/usr/local/share/applications/marshintine.desktop"
  PL="$WORK/pkg-plist"; (cd "$STAGE" && find . -type f -o -type l | sed 's#^\./#/#') > "$PL"
  cat > "$WORK/+MANIFEST" <<M
name: marshintine
version: "$VERSION"
origin: games/marshintine
comment: "Marshintine - a Scottish Highlands voxel sandbox"
desc: "Marshintine Alpha. Run marshintine to open MarshLauncher. See /usr/local/share/marshintine/EULA.md."
maintainer: "RBIndustries"
www: "https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND"
prefix: /
licenselogic: single
licenses: [ PROPRIETARY ]
categories: [ games ]
deps: { openjdk21: { origin: java/openjdk21, version: "21" } }
M
  pkg create -M "$WORK/+MANIFEST" -p "$PL" -r "$STAGE" -o "$DIST" && echo "[PKG] pkg in $DIST (install: pkg add $DIST/marshintine-$VERSION.pkg)"
fi
echo "[PKG] done: $DIST"
