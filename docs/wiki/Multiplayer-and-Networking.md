# Multiplayer and Networking

## Identities
Every profile is an **Ed25519** key pair; the player UUID derives from the public key. Joining a realm is a
challenge-response signed with the profile's session key. Keys are stored encrypted (DPAPI, Keychain, Secret
Service or a passphrase).

## Co-op protocol (`MarshintineCoop`, TCP 48320, protocol version 4)

Version 4 (v0.1.175): chunks carry 1,024 sections (the Taller World). Version 3 (v0.1.170): block ids are shorts.
Length-prefixed frames (max 4 MiB): `int length, byte type, payload`.

| Type | Name | Direction |
|---|---|---|
| 1-5 | HELLO, CHALLENGE, ANSWER, WELCOME, REJECT | handshake |
| 6, 7 | CHUNK_REQ, CHUNK | guest asks, host sends deflated sections (since v0.1.170 followed by the sections' flattened ids) |
| 8, 9 | BLOCK, BLOCK_REQ | host broadcasts edits; guests request them (`int x, y, z, short id, byte state`; the id was a byte before v0.1.170) |
| 10 | POSE | positions of every player |
| 11, 13 | TIME, ENTITIES | time, weather and nearby creatures |
| 12 | CHAT | chat lines |
| 14 | STATE | a guest's saved state |
| 15, 16 | LEAVE, KICKED | |
| 17 | KV | shared records (containers, frames, racks, terrain version, world type) |
| 18, 19 | PING, PONG | round-trip time (v0.1.20) |
| 20 | ROSTER | everyone and their ping, every 2 s (v0.1.20) |
| 21 | WHISPER | private message routed by the host (v0.1.20) |

The host's world is authoritative. Inputs are bounded (frame sizes, coordinates near the player, finite numbers).
Silent links time out after 30 s. Protocol 3 (v0.1.170) carries 16-bit block ids for the flattened blocks (see [Blocks, Names and Ids](Blocks-and-Ids.md)). Host commands: `/list`, `/kick`, `/ban`, `/pardon`, `/tp`, `/whitelist`.

### What each player keeps for themselves (v0.1.253)

Chests, barrels, hoppers, frames, a Sorting Gate's setting and a Millwright's Bench's recipe are shared records (KV). Some things are kept by each player on their own machine: what hangs on a drying rack; what's in a cooking pot, on a plate, in a jar or in a flower pot; a millstone's or saw bench's load; a smokehouse's or bloomery's contents. Each player sees and uses their own.

When another player breaks one of those blocks (their change sets the place to air), your share drops where the block stood for you to pick up (`MarshintineCoop.Game.remoteCleared`, on the host for a guest's break and on guests for anyone else's). Before v0.1.253 it stayed stored at the empty place and came back if something was built there. A block that only changes its look keeps its things.

A guest's state kept by the host (STATE) carries inventory, backpack, armour and their tags, coffers, baubles and the worn pack, health, hunger, and since v0.1.253 saturation, exhaustion and experience levels. A kept state from before v0.1.253 has no levels, and the guest's own stay.

### Undercity Stations (v0.1.254)

Each station's breakers and power are a shared record (KV `ucity`, key `x,z`, value `{breakers 0..3, powered 0/1}`), sent when a breaker is thrown or the city wakes, and all of them when someone joins. Before v0.1.254 a guest's game knew nothing of a station the host had woken, put it back to dark every second, and sent those changes to the host, which put them back again.

- A guest leaves the billboards' flicker to the host (each blink is a block change; the host's reach the guest anyway).
- A guest keeps a station's blocks in line only once the host's station records have arrived.
- Only the station's own blocks (the Undercity host block) are brought into line: a player's block with the same state number is left alone.

## Chat mesh (`MarshintineIrcMesh`)
Peer-to-peer, IRC-style channels over UDP, Offline by default, with rate limits and block lists. A hosted realm's
chat is bridged with `#server-<realm>`.

## LAN discovery
Hosts open to LAN broadcast `MARSHINTINE_COOP|port|realm|version` on UDP 48321 every 1.5 s; the Multiplayer screen
listens while it is open and ignores other versions.

## Dedicated server
`--server` (or the launcher's server panel) runs a headless host with no window and no avatar.
`MarshintineSafeLauncher` checks `MarshintineDedicatedServer.wanted(args)` before any window code is loaded.

### Bundle (`headlessmarshintine/`, v0.1.33)
| File | Purpose |
|---|---|
| `start-server.sh` | POSIX sh (Linux, macOS, FreeBSD); checks Java 21+; `java -Xmx$MARSHINTINE_MEMORY -cp "lib/*" MarshintineSafeLauncher --server --portable "$@"` |
| `start-server.bat`, `start-server.command` | Windows (CRLF), macOS double-click wrapper |
| `marshintine_server_properties.prop` | the settings template (identical to `MarshintineServerProperties.defaults().write()`) |
| `Dockerfile` / `Dockerfile.prebuilt` / `Dockerfile.dockerignore` / `docker-compose.yml` | source build (JDK stage → JRE), image from the server zip, compose with a `/data` volume |
| `marshintine-server.service`, `marshintine.rc` | systemd unit, FreeBSD rc.d (daemon(8)) |

`gradle stageServer` (a `Sync` task) copies the jar (as `lib/marshintine.jar`), the runtime classpath, `data/`,
`scripts/`, `structures/`, `mods/`, `marshintine.conf`, `project.rbiproj.rbinbt`, `EULA.md`, `LICENSE` and this
folder into `build/package/headlessmarshintine`, writes `version.txt` and sets the scripts executable. No LWJGL
natives are loaded in server mode. CI (`release.yml` jobs `server` and `docker`) zips it as
`marshintine-server-<V>.zip`, smoke-tests a start/save/stop, and pushes `ghcr.io/<owner>/marshintine-server:<V>`
and `:latest` (the docker job is `continue-on-error`).

Where files go: the start scripts pass `--portable`, so the data root is the server folder; the image sets
`MARSHINTINE_HOME=/data`. Realms go to `<root>/realms`, the panel certificate/token and `banned.txt` to
`<root>/server`, the settings file to `<root>/marshintine_server_properties.prop` (or `--config PATH`).

### Settings (`MarshintineServerProperties`)
A small RBIScript-subset reader for one call, `game.server_properties({ key: value, ... })` (`//` comments,
strings, numbers, booleans, `:on`/`:yes`, string lists, trailing commas).

| Key | Default | Range / notes |
|---|---|---|
| `realm` | `"Server Realm"` | 1..48 chars |
| `seed` | `""` | ≤64 chars; used only when the realm is new |
| `port` | 48320 | 1024..65535 |
| `max_players` | 8 | 1..64 → `MarshintineCoop.maxGuests` |
| `motd` | `"Welcome to the Highlands!"` | ≤120 chars; sent once per player (`greeted` set) via `MarshintineCoop.tell` |
| `open` | false | visitors allowed (`coop.openToLan`) |
| `whitelist`, `whitelisted` | false, `[]` | names `[A-Za-z0-9_]{1,16}`, stored lower-case |
| `view_distance` (`keep_radius`) | 12 | 4..32 chunks kept round players; farther ones are saved and let go (v0.1.176: changed ones too) |
| `autosave_minutes` | 5 | 1..120 |
| `panel`, `panel_port`, `panel_public` | true, 25580, false | HTTPS (self-signed); a clash with `port` moves the panel up one |
| `world_type` | `"default"` | a `MarshintinePresets.IDS` entry (or menu name); new realms only (v0.1.34) |
| `difficulty` | `"normal"` | peaceful/easy/normal/hard or 0..3; sent to players as KV `rule|difficulty` (v0.1.34) |
| `backup_minutes`, `backups_kept` | 60, 5 | 0..1440 (0 = off), 1..100 (v0.1.34) |

**World type (v0.1.34).** The server sets `world.settings().preset` from the realm's `world.dat` (`PRESET_TAG`), or
from `world_type` for a new realm (spawn from `MarshintinePresets.spawn`), and writes it back on save. Before this a
hosted realm always generated (and advertised) the Highlands preset.

**Difficulty (v0.1.34).** Hosts (the dedicated server and a game host) include `rule|difficulty` in `allKv()`; a
guest's `applyKv` sets `GameOptions.serverDifficulty`, which `effectiveDifficulty()` prefers over the player's own
`difficulty`. It is never saved and is reset in `MarshintineCoop.leave()` and when the host link ends. Hosts ignore
`gen` and `rule` KVs from guests.

**Backups (v0.1.34).** `backup()` flushes the save queue and zips the realm folder into `<root>/backups/<folder>_<yyyyMMdd-HHmmss>[_n].zip`
via a `.part` file and an atomic move; `pruneBackups` keeps the newest `backups_kept` of that realm's zips (by name).
Console: `difficulty [name]`, `status`, `backup`.

Whole numbers out of range are clamped with a warning; wrong types and unknown keys keep the default with a
warning; nothing throws. Precedence: defaults < file < flags (`override(args)`: `--realm --seed --port
--max-players --open --panel [port] --panel-public --no-panel`). Writes go through
`MarshintineRegionStorage.writeAtomic`.

Console changes to `whitelist`, `motd` and `max-players` call `persist(change)`, which re-reads the file, changes
that one setting and writes it, so command-line overrides for the current run are never saved. Shutdown
(console `stop`, SIGTERM, Ctrl+C) runs the shutdown hook, which saves the realm.

### v0.1.167: plugins, operators, game rules, restart and updates
See [Server Plugins and Tools](Server-Plugins.md). In short: `plugins/` (jar, RBIScript and RbiJS plugins through
MarshServerApi, each with `plugins/config/<name>/`), `ops` and UUID whitelists, `gamerules.rbis` per realm,
`restart` (exit code 3, which the start scripts loop on), `update` with `auto_update` / `update_channel`, spawn
protection, idle kick, a chat cooldown, and the setup tools (`setup-server.ps1`/`.bat`, `setup-server.sh`,
`setup-server.command`) on the Server and Tools page. Guests' unknown `/commands` go to the server
(`MarshintineCoop.Game.playerCommand`); a dedicated server can refuse block changes and chat lines (`allowBlock`,
`allowChat`), which plugins hook as cancellable events.

## Audit notes (v0.1.35, server)
- `MarshintineCoop.clean(s)` drops C0/C1 control characters, DEL, U+2028/U+2029 (keeps a leading `\u0001` for the
  `/me` marker). Applied to guest CHAT and WHISPER (both fields), the MOTD and realm from the settings file, and
  every console/panel command line (also capped at 512 chars).
- HELLO: `MarshintineIdentity.validName(name)` is checked straight after the name is read.
- Chat burst: `CHAT_BURST` 8 per `CHAT_WINDOW_MS` 4000 per `Remote`; one "Slow down" notice per window.
- Handshake caps: `MAX_HANDSHAKES` 32 and `MAX_HANDSHAKES_PER_IP` 4 links between accept and WELCOME; extra sockets
  are closed in the accept loop; `endHandshake` runs at WELCOME and in `serveGuest`'s `finally`.
- Console: `time` needs a finite 0..1e9 value (wrapped to the day); `open` takes on|off and persists.
- CI `docker` job: buildx from `Dockerfile.prebuilt` and the `server` artifact, smoke-tested on amd64, pushed for
  linux/amd64 and linux/arm64.

## Audit notes (v0.1.31)
- **What is signed**: `signedBytes` is the whole encoded packet with the TTL set to 0, so the X25519 key, channel,
  recipient and body are all covered; only the hop count may change in transit.
- **Replays**: a packet id is remembered for `DEDUP_MS`, and anything whose timestamp is further than that from now
  is refused, so an old packet can't come back after its id is forgotten.
- **Limits**: at most `MAX_PEERS` (512) peers and `MAX_ADDRESSES` (512) addresses; a new peer past the limit evicts
  the one heard from longest ago that isn't a friend. Per-peer chat rate: 3 lines a second, 10 in ten seconds.
- **Peer lists** only add addresses that pass `relayable`: resolved, unicast, not loopback or wildcard, port 1024..65535.
- **Status** fields are trimmed (status and realm 64, host 255, Discord 40) and a port outside 1..65535 makes the
  peer not joinable.
