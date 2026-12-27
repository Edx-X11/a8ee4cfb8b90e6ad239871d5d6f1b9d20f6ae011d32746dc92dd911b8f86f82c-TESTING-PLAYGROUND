# Marshintine headless server

Everything you need to host a Marshintine realm without a window: on your own PC, on a home server, on a rented
Linux box, or in Docker. Players join it from the game's **Multiplayer** screen the same way they join a friend.

The server is the game itself started with `--server`, so it never drifts out of step with the client: same world
generation, same blocks, same save format. It needs no graphics card and no display.

| What | Where |
| --- | --- |
| Ready-made server zip | the `marshintine-server-<version>.zip` asset on each GitHub release |
| Docker image | `ghcr.io/edx-x11/marshintine-server:<version>` (or `:latest`) |
| Build it yourself | `./gradlew stageServer` → `build/package/headlessmarshintine/` |

## What's in the folder

| File | What it is for |
| --- | --- |
| `start-server.sh` | Linux, macOS and FreeBSD start script |
| `start-server.bat` | Windows start script (double-click it) |
| `start-server.command` | macOS: double-click in Finder |
| `marshintine_server_properties.prop` | the settings, in RBIScript (see below) |
| `Dockerfile`, `docker-compose.yml` | run it in Docker, built from source |
| `Dockerfile.prebuilt` | run it in Docker from this unzipped folder |
| `marshintine-server.service` | systemd unit (Linux) |
| `marshintine.rc` | rc.d script (FreeBSD) |
| `lib/` | the game and its libraries |
| `data/`, `scripts/`, `structures/`, `mods/` | game content, the same as the client's |
| `setup-server.sh`, `setup-server.ps1` / `.bat`, `setup-server.command` | the setup tools (v0.1.167): download, configure, update and start a server |
| `plugin-examples/` | example plugins in RBIScript, JavaScript (RbiJS) and Java |
| `plugins/` | made on the first start: your plugins and their settings (see `plugins/README.txt`) |
| `rbijs-jars.txt` | the jars of the optional RbiJS module for JavaScript plugins |

## Quick start (PC or home server)

1. Install **Java 21 or newer**. [Adoptium](https://adoptium.net) has it for every system; on Linux,
   `sudo apt install openjdk-21-jre-headless`; on macOS, `brew install openjdk@21`; on FreeBSD, `pkg install openjdk21`.
2. Unzip `marshintine-server-<version>.zip` anywhere.
3. Start it:
   - Windows: double-click `start-server.bat`
   - macOS: double-click `start-server.command` (the first time, right-click → Open)
   - Linux / FreeBSD: `./start-server.sh`
4. On the first start the server makes the realm and writes `marshintine_server_properties.prop`. Edit it, then
   type `stop` and start it again.
5. Let players in: forward **TCP 48320** on your router to this machine (or use the IRC mesh invite from the
   game's Multiplayer screen, which needs no port forwarding for friends).

Everything the server writes stays in its own folder: `realms/`, `backups/`, `server/` (the panel's certificate
and token, the ban list) and the settings file. Back up that folder and you have backed up the server.

Memory: the scripts give the server 2 GB. Set `MARSHINTINE_MEMORY` to change it, e.g.
`MARSHINTINE_MEMORY=4G ./start-server.sh` or `set MARSHINTINE_MEMORY=4G` before `start-server.bat`.

## The settings file

`marshintine_server_properties.prop` is RBIScript, like the rest of Marshintine's data:

```js
game.server_properties({
    realm: "Server Realm",                  // the realm (world) to host; made on first start
    seed: "",                               // text or a number; empty for random (used only when the realm is new)
    port: 48320,                            // co-op port players connect to (TCP)
    max_players: 8,                         // 1..64
    motd: "Welcome to the Highlands!",      // sent to each player as they arrive
    open: false,                            // true: anyone may join as a visitor; false: the server profile's friends only
    whitelist: false,                       // true: only the names below (and friends) may join
    whitelisted: [],                        // player names, e.g. ["ailsa", "brodie"]
    view_distance: 12,                      // chunks kept loaded round each player, 4..32
    world_type: "default",                  // new realms only: default, superflat, skyblock, deep_cavern, amplified_crags
    difficulty: "normal",                   // peaceful, easy, normal or hard (players use it while they're here)
    autosave_minutes: 5,                    // 1..120
    backup_minutes: 60,                     // a zip of the realm in backups/ this often; 0 = off
    backups_kept: 5,                        // the newest this many are kept, 1..100
    panel: true,                            // the web control panel
    panel_port: 25580,                      // its port (HTTPS, self-signed)
    panel_public: false,                    // false: only this machine can open the panel
})
```

- Leave a setting out and it keeps its default. A value out of range is clamped and the server says so at start.
- Unknown keys and mistakes are reported as warnings; the server still starts with everything it could read.
- Flags on the command line win over the file, so you can try something without editing it:
  `--realm`, `--seed`, `--port`, `--max-players`, `--world-type`, `--difficulty`, `--open`, `--panel <port>`,
  `--panel-public`, `--no-panel`.
- `world_type` only matters when the realm is first made. A realm keeps its world type, so a Skyblock realm made
  in the game stays Skyblock on the server.
- Players use the server's `difficulty` while they are in its realm. Their own setting comes back when they leave.
- `--config <file>` reads the settings from somewhere else.

## The console and the web panel

Type commands into the server window (or `docker attach marshintine`):

| Command | Does |
| --- | --- |
| `help` | lists the commands |
| `list` | who is online |
| `say <text>` | a message to everyone |
| `kick <name>`, `ban <name>`, `unban <uuid>` | moderation; bans are kept in `server/banned.txt` |
| `open on` / `open off` | let anyone join as a visitor, or friends only |
| `whitelist on`, `off`, `add <name or UUID>`, `remove ...`, `list` | the whitelist (UUIDs are safest) |
| `op <name or UUID>`, `deop ...` | operators can use these commands in game with `/` |
| `gamerule [rule [value]]` | the realm's game rules (`keepInventory`, `doDaylightCycle`, `pvp`, ...) |
| `plugins`, `plugin reload\|enable\|disable\|info <name>` | plugins |
| `config <plugin> [key [value]]` | a plugin's settings |
| `update`, `update check` | download the newest version (or just check) |
| `restart` | save, stop and start again (finishes an update) |
| `status` (also) | shows whether the port was forwarded on the router (UPnP) and the public address |
| `motd <text>` | change the welcome message |
| `max-players <n>` | change the player limit (1..64) |
| `difficulty [peaceful\|easy\|normal\|hard]` | show or change the difficulty; players are told at once |
| `status` | realm, world type, players, difficulty, uptime, memory, last save and backup |
| `backup` | save and zip the realm into `backups/` now |
| `time day`, `night`, `noon` or a tick count | set the time |
| `save` | save now |
| `stop` | save and stop |

Plugin commands work here too, and players can type them in chat. See the wiki page **Server Plugins and Tools** for
plugins, game rules, automatic updates and every new setting.

`motd`, `max-players`, `difficulty` and `whitelist` changes are written back to the settings file, so they survive a
restart.

## Backups

Every `backup_minutes` (default 60; 0 turns it off) the server saves and zips the realm into `backups/`, named
`<realm>_<date>-<time>.zip`, and keeps the newest `backups_kept` (default 5). A zip is written under a temporary
name and renamed when it is complete, so a backup cut short by a power cut never looks like a good one. To restore,
stop the server, move the realm's folder out of `realms/`, unzip the backup into `realms/` and start it again.

The **web panel** shows the same log and takes the same commands from a browser. Its address and a one-time
token are printed at start (`Web panel: https://localhost:25580/?token=...`). It uses a self-signed certificate, so
your browser will ask you to accept it the first time. By default only this machine can open
it; set `panel_public: true` only behind a firewall you trust.

Closing the window, `Ctrl+C`, `docker stop` and `systemctl stop` all save the realm before the server exits.

## Docker

With Compose (from this folder in the repository, or the unzipped server folder with `Dockerfile.prebuilt`):

```sh
docker compose up -d          # start
docker compose logs -f        # the log, including the panel link
docker attach marshintine     # the console (detach: Ctrl-P Ctrl-Q)
docker compose down           # save and stop
```

Or by hand:

```sh
docker run -d --name marshintine -p 48320:48320 -p 127.0.0.1:25580:25580 \
  -v marshintine-data:/data ghcr.io/edx-x11/marshintine-server:latest
```

- The realm, the settings file and the ban list live in the `/data` volume. The settings file is written there on
  the first start; edit it (`docker run --rm -it -v marshintine-data:/data alpine vi /data/marshintine_server_properties.prop`)
  and `docker restart marshintine`.
- Extra flags go after the image name, e.g. `... marshintine-server:latest --open --max-players 12`.
- `MARSHINTINE_MEMORY` sets the Java heap (default `2G`).
- The image runs as an unprivileged user and has a health check on the game port.
- It is published for **amd64 and arm64**, so it also runs on a Raspberry Pi 4 or 5, ARM cloud servers and Apple
  silicon Macs.

To build the image yourself from the repository root: `docker build -f headlessmarshintine/Dockerfile -t marshintine-server .`

## Running it as a service

**Linux (systemd):** see the steps at the top of `marshintine-server.service`. The log goes to the journal:
`journalctl -u marshintine-server -f`.

**FreeBSD:** see the steps at the top of `marshintine.rc`. The log goes to `server.log` in the server folder.

**Windows:** run `start-server.bat` from Task Scheduler at log-on, or wrap it with a service tool such as NSSM.

**macOS:** run `start-server.sh` from a `launchd` agent, or leave `start-server.command` open in Terminal.

## Troubleshooting

| Problem | What to try |
| --- | --- |
| "Java 21 or newer is needed" | install Java 21+, or point `JAVA_HOME` at it |
| Players can't connect | forward TCP 48320, allow it through the firewall, check `port` in the settings |
| "uses an old save format" | open that realm once in the game to convert it, then copy it into `realms/` |
| Address already in use | another server is on that port; change `port` (and `panel_port`) |
| A setting is ignored | read the warnings printed at start; check the key's spelling and quotes |
| "Slow down - some of your messages weren't sent" | a player sent more than 8 lines in 4 seconds; wait a moment |
| "that player name isn't allowed" | names are 3 to 16 letters, digits or `_` |

The server is covered by the same EULA (`EULA.md`) and licence (`LICENSE`) as the game; both are in the server zip and at the top of the repository.
