#!/bin/sh
# Marshintine server setup - Linux, FreeBSD/BSD and macOS (Alpha v0.1.167).
#
#   sh setup-server.sh [folder]
#
# Downloads the newest Marshintine server from GitHub, asks a few questions (with windows when zenity or kdialog is
# installed, or in the terminal otherwise), writes the settings file and can install the optional RbiJS module for
# JavaScript plugins. Run it again in the same folder to update the server; your settings, realms and plugins stay.
set -eu

REPO="Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND"
API="https://api.github.com/repos/$REPO/releases?per_page=15"
MAVEN="https://repo1.maven.org/maven2"
DEST="${1:-$HOME/marshintine-server}"
TITLE="Marshintine Server Setup"

# ---- how to ask: zenity, kdialog, osascript (macOS) or the terminal ----
UI=text
if [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ] && command -v zenity >/dev/null 2>&1; then UI=zenity
elif [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ] && command -v kdialog >/dev/null 2>&1; then UI=kdialog
elif [ "$(uname -s)" = "Darwin" ] && command -v osascript >/dev/null 2>&1 && [ -z "${SSH_CONNECTION:-}" ]; then UI=osa
fi

say() {
  case "$UI" in
    zenity) zenity --info --title="$TITLE" --width=420 --text="$1" 2>/dev/null || true ;;
    kdialog) kdialog --title "$TITLE" --msgbox "$1" 2>/dev/null || true ;;
    osa) osascript -e "display dialog \"$(printf '%s' "$1" | sed 's/"/\\"/g')\" with title \"$TITLE\" buttons {\"OK\"} default button 1" >/dev/null 2>&1 || true ;;
    *) printf '\n%s\n' "$1" ;;
  esac
}
fail() { say "Setup stopped: $1"; exit 1; }

# ask "question" "default" -> answer on stdout
ask() {
  case "$UI" in
    zenity) zenity --entry --title="$TITLE" --width=420 --text="$1" --entry-text="$2" 2>/dev/null || echo "$2" ;;
    kdialog) kdialog --title "$TITLE" --inputbox "$1" "$2" 2>/dev/null || echo "$2" ;;
    osa) osascript -e "text returned of (display dialog \"$(printf '%s' "$1" | sed 's/"/\\"/g')\" default answer \"$2\" with title \"$TITLE\")" 2>/dev/null || echo "$2" ;;
    *) printf '%s [%s]: ' "$1" "$2" >&2; read -r a || a=""; [ -n "$a" ] && echo "$a" || echo "$2" ;;
  esac
}

# yesno "question" default(y/n) -> exit status 0 for yes
yesno() {
  case "$UI" in
    zenity) zenity --question --title="$TITLE" --width=420 --text="$1" 2>/dev/null ;;
    kdialog) kdialog --title "$TITLE" --yesno "$1" 2>/dev/null ;;
    osa) [ "$(osascript -e "button returned of (display dialog \"$(printf '%s' "$1" | sed 's/"/\\"/g')\" buttons {\"No\", \"Yes\"} default button 2 with title \"$TITLE\")" 2>/dev/null)" = "Yes" ] ;;
    *) d="y/N"; [ "$2" = y ] && d="Y/n"; printf '%s [%s]: ' "$1" "$d" >&2; read -r a || a=""; [ -z "$a" ] && a="$2"; case "$a" in [yY]*) return 0 ;; *) return 1 ;; esac ;;
  esac
}

# choose "question" default opt1 opt2 ... -> choice on stdout
choose() {
  q="$1"; d="$2"; shift 2
  case "$UI" in
    zenity) zenity --list --title="$TITLE" --text="$q" --column="Choice" "$@" --height=320 --width=420 2>/dev/null || echo "$d" ;;
    kdialog) set -- $(for o in "$@"; do printf '%s %s off ' "$o" "$o"; done); kdialog --title "$TITLE" --radiolist "$q" "$@" 2>/dev/null || echo "$d" ;;
    *) printf '%s (%s) [%s]: ' "$q" "$*" "$d" >&2; read -r a || a=""; for o in "$@"; do [ "$a" = "$o" ] && { echo "$o"; return; }; done; echo "$d" ;;
  esac
}

fetch() {   # fetch URL FILE
  if command -v curl >/dev/null 2>&1; then curl -fsSL --retry 3 -o "$2" "$1"
  elif command -v wget >/dev/null 2>&1; then wget -q -O "$2" "$1"
  elif command -v fetch >/dev/null 2>&1; then fetch -q -o "$2" "$1"
  else fail "curl, wget or fetch is needed to download the server"; fi
}

# ---- Java 21 ----
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then JAVA="$JAVA_HOME/bin/java"; else JAVA=java; fi
if ! command -v "$JAVA" >/dev/null 2>&1; then
  case "$(uname -s)" in
    Darwin) hint="brew install openjdk@21  (or https://adoptium.net)" ;;
    FreeBSD) hint="sudo pkg install openjdk21" ;;
    OpenBSD) hint="doas pkg_add jdk%21" ;;
    NetBSD) hint="pkgin install openjdk21" ;;
    *) hint="sudo apt install openjdk-21-jre-headless   (Fedora: sudo dnf install java-21-openjdk-headless; Arch: sudo pacman -S jre21-openjdk-headless)" ;;
  esac
  fail "Java 21 or newer is needed. Install it with: $hint"
fi
MAJOR="$("$JAVA" -version 2>&1 | sed -nE 's/.*version "([0-9]+).*/\1/p' | head -n 1)"
[ -n "$MAJOR" ] && [ "$MAJOR" -lt 21 ] && fail "Java $MAJOR found; Marshintine needs Java 21 or newer."
command -v unzip >/dev/null 2>&1 || fail "unzip is needed (e.g. sudo apt install unzip / pkg install unzip)"

# ---- where ----
DEST="$(ask "Where should the server live?" "$DEST")"
mkdir -p "$DEST"
cd "$DEST"

# ---- which release ----
CHANNEL="$(choose "Which builds?" release release nightly)"
TMP="$(mktemp -d 2>/dev/null || mktemp -d -t marshsetup)"
trap 'rm -rf "$TMP"' EXIT INT TERM
fetch "$API" "$TMP/releases.json" || fail "could not reach GitHub"
# the newest release (or nightly) that has a server zip
URL="$(tr ',' '\n' < "$TMP/releases.json" | awk -v ch="$CHANNEL" '
  /"tag_name"/ { tag=$0; nightly = (tolower(tag) ~ /nightly/) }
  /"prerelease": *true/ { nightly=1 }
  /"browser_download_url"/ && /marshintine-server-.*\.zip/ { if (ch=="nightly" || !nightly) { sub(/.*"browser_download_url": *"/, ""); sub(/".*/, ""); print; exit } }')"
[ -n "$URL" ] || fail "no server download was found on the releases page"
VER="$(printf '%s' "$URL" | sed -nE 's/.*marshintine-server-([^/]*)\.zip/\1/p')"

FIRST=1; [ -f marshintine_server_properties.prop ] && FIRST=0
say "Downloading Marshintine server $VER into $DEST ..."
fetch "$URL" "$TMP/server.zip" || fail "the download failed"
unzip -q -o "$TMP/server.zip" -d "$TMP/x"
SRC="$TMP/x/headlessmarshintine"; [ -d "$SRC" ] || SRC="$TMP/x"
# copy everything except files the owner keeps (settings, realms, plugins, bans)
( cd "$SRC" && find . -type f ) | while read -r f; do
  case "$f" in ./marshintine_server_properties.prop|./realms/*|./plugins/*|./server/*) continue ;; esac
  mkdir -p "$(dirname "$f")"; cp "$SRC/$f" "$f"
done
chmod +x start-server.sh start-server.command 2>/dev/null || true

# ---- the EULA ----
if [ "$FIRST" = 1 ]; then
  yesno "Marshintine is proprietary software. Do you agree to the EULA (EULA.md in $DEST)?" n || fail "the EULA must be accepted to run a server."
fi

# ---- settings (first time) ----
if [ "$FIRST" = 1 ]; then
  NAME="$(ask "Server name" "A Marshintine Server")"
  REALM="$(ask "Realm (world) name" "Server Realm")"
  SEED="$(ask "Seed (empty for random)" "")"
  WTYPE="$(choose "World type" default default superflat skyblock deep_cavern amplified_crags)"
  DIFF="$(choose "Difficulty" normal peaceful easy normal hard)"
  MAXP="$(ask "Most players at once (1-64)" "8")"
  PORT="$(ask "Port players connect to" "48320")"
  OP="$(ask "Your player name or UUID (made an operator; empty to skip)" "")"
  set -- --realm "$REALM" --world-type "$WTYPE" --difficulty "$DIFF" --max-players "$MAXP" --port "$PORT" --server-name "$NAME"
  [ -n "$SEED" ] && set -- "$@" --seed "$SEED"
  [ -n "$OP" ] && set -- "$@" --op "$OP"
  if yesno "Let anyone join as a visitor? (No: friends of the server profile only)" n; then set -- "$@" --open; fi
  if yesno "Use a whitelist (only listed players may join)?" n; then set -- "$@" --whitelist; fi
  if ! yesno "Open the port on your router automatically (UPnP), so friends outside your network can join?" y; then set -- "$@" --no-upnp; fi
  if yesno "Download new versions by themselves? (No: just tell me)" n; then set -- "$@" --auto-update download; fi
  "$JAVA" -Djava.awt.headless=true -cp "lib/*" xyz.etworks.marshintine.MarshintineSafeLauncher --server --portable --write-config "$@" >/dev/null \
    || say "Could not write the settings; the server writes defaults on its first start."
fi

# ---- RbiJS ----
if [ ! -d rbijs ] && yesno "Install RbiJS, for JavaScript plugins? (about 30 MB, from Maven Central)" n; then
  mkdir -p rbijs
  grep -v '^#' rbijs-jars.txt 2>/dev/null | while IFS=: read -r g a v; do
    [ -n "$g" ] || continue
    p="$(printf '%s' "$g" | tr . /)"
    fetch "$MAVEN/$p/$a/$v/$a-$v.jar" "rbijs/$a-$v.jar" || { echo "Could not download $a" >&2; }
  done
fi

MEM="$(ask "Memory for the server (e.g. 2G, 4G)" "${MARSHINTINE_MEMORY:-2G}")"
printf 'MARSHINTINE_MEMORY=%s\n' "$MEM" > memory.env

if yesno "Marshintine server $VER is ready in $DEST. Start it now?" y; then
  MARSHINTINE_MEMORY="$MEM" exec ./start-server.sh
else
  say "Start it any time with: cd \"$DEST\" && MARSHINTINE_MEMORY=$MEM ./start-server.sh"
fi
