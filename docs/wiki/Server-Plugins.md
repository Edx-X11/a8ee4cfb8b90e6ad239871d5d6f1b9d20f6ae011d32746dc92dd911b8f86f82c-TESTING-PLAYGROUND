# Server Plugins and Tools (v0.1.167)

Step-by-step help for owners (Java, port forwarding, public IP, firewalls, services, first plugins) is on the site's
**Server guide** page (`docs/server-guide.html`); this page is the reference.

The Marshintine dedicated server runs plugins written three ways, all through one API, **MarshServerApi**:

| Kind | Where | Trust | Needs |
|---|---|---|---|
| Jar plugin | `plugins/*.jar` with a `marsh-plugin.rbis` manifest | trusted (like Paper's) | a JDK 21 to build |
| RBIScript plugin | `plugins/scripts/*.rbis` | sandboxed | nothing |
| RbiJS plugin | `plugins/scripts/*.js` | sandboxed | the optional RbiJS module (GraalJS) |

Every plugin gets its own settings folder, `plugins/config/<name>/` (its `config.rbis` is written with defaults on
first run), and a data folder, `plugins/data/<name>/`. Ready-made examples ship with the server in
`plugin-examples/`.

## Getting a server

The **Server and Tools** page on the game's site has the newest server and the setup tools:

- **Windows:** `setup-server.bat` (or `setup-server.ps1`) opens one window that asks for the folder, server name,
  realm, seed, world type, difficulty, players, port, your operator name, memory, visitors/whitelist, automatic
  updates and RbiJS. If Java 21 is missing it offers to install Temurin with winget.
- **Linux, FreeBSD/BSD:** `sh setup-server.sh` asks the same with windows (zenity or kdialog) on a desktop, or in
  the terminal over SSH.
- **macOS:** double-click `setup-server.command` (dialogs).

Each tool downloads the newest server zip from GitHub Releases, keeps your settings, realms, plugins and bans when
run again (so it also updates a server), writes a full commented `marshintine_server_properties.prop` with
`--write-config`, and can start the server. Docker and systemd/rc.d files are in the bundle as before.

## Server commands (v0.1.167)

New at the console and in the web panel (operators can use them in game with `/`):

| Command | What it does |
|---|---|
| `op <name or UUID>` / `deop ...` | operators may use server commands and op-only plugin commands in game; a player who is online is stored by UUID |
| `gamerule [rule [value]]` | lists, shows or sets a game rule (saved in the realm's `gamerules.rbis`) |
| `plugins` | lists plugins (`-name` = not running) |
| `plugin reload / enable / disable / info <name>` | `info` says why a plugin isn't running |
| `config <plugin> [key [value]]` | shows or changes a plugin's setting; `plugin reload <name>` applies it |
| `update [check]` | downloads the newest version (or only checks) |
| `guard`, `ipban <address> [minutes]`, `ipunban <address>` | the flood guard and address bans |
| `restart` | saves, stops and starts again, finishing a downloaded update |
| `whitelist add <name or UUID>` | UUIDs are safest: a name can change hands |

Players can type any plugin command in chat (`/spawn`): the game sends commands it doesn't know to the server.

## Automatic port forwarding (UPnP)

With `upnp: true` (the default) the server asks your router to forward its TCP port to this machine, using the
router's UPnP service. It renews the opening every 30 minutes while it runs, removes it when it stops, and prints the
address players outside your network can use (`status` shows it too). If no router answers, the router refuses
(UPnP switched off in its settings), or your provider shares one public address between homes (carrier-grade NAT),
the console says so and what to do instead. Only routers on your own network are ever asked. `upnp: false` or
`--no-upnp` switches it off.

## Flood protection

On by default (`flood_protection: true`), for the dedicated server and co-op hosts alike (`MarshintineFloodGuard`):

- at most `connections_per_minute` (12) new connections a minute from one address;
- at most `players_per_ip` (4) players from one address at once;
- each connection has a message and data budget (bursts of 3000 messages or 16 MB, refilled at 600 a second and
  4 MB a second); going over drops the connection;
- three strikes in ten minutes ban the address for `flood_ban_minutes` (15);
- this machine (127.x, ::1) is never limited; the existing handshake cap, join timeout and chat burst limit stay.

Console: `guard` (what it has done), `ipban <address> [minutes]` (without minutes it lasts until lifted, kept in
`server/banned-ips.txt`), `ipunban <address>`. A flood that fills the network line itself can only be stopped before
it arrives: the [server guide](../server-guide.html) lists the options (a protected host, a filtering proxy, keeping
the address private).

## Updates

At start and once a day the server asks GitHub Releases for a newer version (`update_channel: "release"` or
`"nightly"`). With `auto_update: "prompt"` (the default) it tells the console and operators; with `"download"` it
also fetches it; `"off"` never asks. A download is unpacked into `updates/next/` (only `lib/`, `data/`, `scripts/`,
`structures/` and `version.txt`; never settings, realms, plugins or bans), and the start scripts move it into place
the next time Java starts, keeping the old files in `updates/previous/`. `restart` does that at once.

After an update, plugins made for an older game are switched off: a plugin's `game_max` older than the server, or an
`api` newer than the server's, keeps it from loading, with the reason in `plugins/disabled.txt`.

## Game rules (`gamerules.rbis` in the realm folder)

`keepInventory`, `doDaylightCycle`, `doWeatherCycle`, `doMobSpawning`, `mobGriefing`, `doFireSpread`,
`naturalRegeneration`, `fallDamage`, `drowningDamage`, `fireDamage`, `freezeDamage`, `pvp`, `doTileDrops`,
`doMobLoot`, `showDeathMessages`, `announceFeats`, `hungerDrain`, `bonusBox`, `starterKit` (switches), and
`spawnRadius` (0..128), `randomTickSpeed` (0..100), `playersSleepingPercent` (0..100), `maxEntityCramming` (0..200),
`spectatorsGenerateChunks`. A damaged file keeps the defaults and warns. Single player has its own Game Rules screen
since v0.1.168: see [Data Packs, Game Rules and the Death Cairn](Data-Packs.md).

## New settings (`marshintine_server_properties.prop`)

| Key | Default | Notes |
|---|---|---|
| `ops` | `[]` | names or UUIDs |
| `whitelisted` | `[]` | names or UUIDs now |
| `server_name` | `"A Marshintine Server"` | up to 48 letters |
| `spawn_protection` | 0 | blocks round the spawn only operators may change, 0..256 |
| `idle_kick_minutes` | 0 | 0 = never; operators are never kicked |
| `chat_cooldown_ms` | 0 | the shortest gap between one player's lines (0: off; 8 lines in 4 s is always the limit) |
| `max_chat_length` | 256 | 16..256 |
| `log_chat` | true | |
| `upnp` | true | forward the port on the router automatically |
| `flood_protection`, `connections_per_minute`, `players_per_ip`, `flood_ban_minutes` | true, 12, 4, 15 | the flood guard |
| `plugins` | true | load plugins at all |
| `rbijs` | true | run JS plugins when the module is installed |
| `auto_update` | `"prompt"` | `"prompt"`, `"download"` or `"off"` |
| `update_channel` | `"release"` | or `"nightly"` |

New flags (used by the setup tools): `--write-config`, `--server-name`, `--motd`, `--whitelist`, `--op`,
`--auto-update`, `--upnp` / `--no-upnp`; and `--help`, `--safe-mode` (no plugins) and `--pid-file PATH`. The console
also goes to `logs/latest.log` (the previous 10 are kept gzipped).

## Writing a plugin

### Events

| Event | Script name | Cancel? | Has |
|---|---|---|---|
| `START` | `:start` / `:server_start` | | |
| `STOP` | `:stop` | | |
| `JOIN` | `:join` / `:player_join` | | player |
| `LEAVE` | `:leave` | | player (uuid) |
| `CHAT` | `:chat` | yes: the line isn't sent | player, text |
| `BLOCK_CHANGE` | `:block_change` | yes: the player gets the old block back | player, x, y, z, block, meta |
| `TICK` | `:tick` / `:second` | | once a second; ticks |
| `SAVE` | `:save` | | after the realm is saved |

Everything runs on the server thread. A plugin that throws is logged with its name; after 50 errors it is switched
off so it can't take the server down. Commands can't use the server's own names (`stop`, `restart`, `op`, ...).

### RBIScript

```
// @name welcome
// @version 1.0.0
// @api 1
// @game_max 0.1.199        (optional: switched off on a newer server until updated)
var greeting = server.config_get("greeting", "&6Welcome, %player%!")
server.on(:join, fn(e) { server.tell(e.player, greeting.replace("%player%", e.player)) })
server.on(:chat, fn(e) { if e.text.contains("bother") { return false } })   // false cancels
server.command("spawn", "/spawn", fn(player, args) { return "Near 0, 0" })
server.command("setgreeting", "/setgreeting <text>", fn(player, args) { server.config_set("greeting", args[0]); return "ok" }, op_only: true)
server.every(20 * 60, fn() { server.broadcast("A minute has passed") })
```

`server`: `log`, `broadcast`, `tell(name, text)`, `kick(name, reason)`, `players()`, `player(name)`, `run(command)`,
`get_block`, `set_block`, `ticks()`, `rule(name)`, `cancel()`, `config_get(key, default, file: "x.rbis")`,
`config_set(key, value)`, `on(event, fn)`, `command(name, usage, fn, op_only: false)`, `every(ticks, fn)`,
`later(ticks, fn)`, `cancel_task(id)`, and `version`, `api`, `name`. Since v0.1.173 `get_block` (and `getBlock` for Java plugins) gives a block's own id: Basalt is 349, not Smooth Stone (25); `set_block` takes those ids too. `script` blocks with
`on event(:player_join, info)` work too. Note that `{...}` inside RBIScript strings is interpolation, so use
another placeholder such as `%player%`. From the console a command's `player` is `""`.

Sandbox: no programs, network or environment; files only in the plugin's own config and data folders.

### RbiJS (JavaScript)

RbiJS is Marshintine's JavaScript for plugins, on GraalJS (Universal Permissive License). It is large, so it is an
optional server module: the setup tools fetch it into `rbijs/` (the jar list is `rbijs-jars.txt`), or put GraalJS
24.1 jars there yourself. Without it JS plugins wait, listed in `disabled.txt`.

```js
// @name welcome_js
marsh.on("join", e => marsh.tell(e.player, "Welcome, " + e.player + "!"));
marsh.on("chat", e => { if (e.text.includes("bother")) e.cancel(); });
marsh.command("spawn", "/spawn", false, (player, args) => "Near 0, 0");
const minutes = marsh.config.getInt("tip_minutes", 10);
marsh.every(minutes * 1200, () => marsh.broadcast("Back up your builds!"));
```

`marsh`: the same calls as RBIScript (`getBlock`, `setBlock`, `cancelTask`, `configFile("x.rbis")`), and
`marsh.config.getString/getInt/getNumber/getBool/set/keys`. Sandbox: no file system, threads, processes, native
code or Java class lookup; only `marsh` is reachable.

### Jar plugins

Implement `xyz.etworks.marshserver.api.MarshServerPlugin`, compile against the server's `lib/marshintine.jar`, and
put `marsh-plugin.rbis` at the root of the jar:

```
plugin({ name: "welcome_jar", version: "1.0.0", main: "com.example.welcome.Welcome", api: 1, game_min: "0.1.167" })
```

`ServerContext` gives `config()` / `config(file)`, `dataFolder()`, `command(name, usage, opOnly, handler)`,
`on(type, listener)`, `later` / `every` / `cancelTask`, `players()`, `player(name)`, `broadcast`, `tell`, `kick`,
`runCommand`, `getBlock` / `setBlock`, `worldTicks()` and `gameRule(name)`. `PluginConfig` reads and writes
RBIScript-style `key: value` files, keeping the owner's comments, and adds any setting a plugin asks for that the
file lacks. See `plugin-examples/java/` and its `build.sh`.

## Files

| Path | What |
|---|---|
| `plugins/README.txt` | a short guide (written once) |
| `plugins/off.txt` | plugin names to keep switched off |
| `plugins/disabled.txt` | written by the server: what isn't running and why |
| `plugins/config/<name>/` | each plugin's settings |
| `plugins/data/<name>/` | each plugin's other files |
| `rbijs/` | the RbiJS module's jars |
| `updates/next/`, `updates/previous/` | a downloaded update waiting, and the files it replaced |
| `<realm>/gamerules.rbis` | the realm's game rules |
| `memory.env` | the memory the setup tool chose (`MARSHINTINE_MEMORY=4G`) |

## For developers

- `xyz.etworks.marshserver.api`: `MarshServerApi` (VERSION 1), `MarshServerPlugin`, `ServerContext`,
  `ServerEvent`, `ServerPlayer`, `PluginConfig`.
- `MarshintinePluginManager`: loading, manifests and version checks, enabling, commands, events, tasks, errors.
  Its `Host` is implemented by `MarshintineDedicatedServer.pluginHost`.
- `MarshintineServerScripts` (RBIScript, one interpreter per plugin under its own `Caps.Set`), `MarshintineRbiJS`
  (GraalJS through reflection, so the game has no dependency on it).
- `MarshintineGameRules`, `MarshintineServerUpdater` (release lookup, download, zip unpacking with a path check),
  `MarshintinePortForward` (SSDP discovery, the IGD WANIPConnection/WANPPPConnection SOAP calls, no libraries).
- `MarshintineCoop.Game` gained `allowBlock`, `allowChat` and `playerCommand`; guests' `/commands` reach a
  dedicated server through `SlashCommandSystem.CommandHost.remoteCommand`.
- `MarshintineFloodGuard`: connection rate, players per address, per-connection budgets, strikes and bans.
- Tests: `V01167ServerTest` (86 checks, including the start script's restart and update steps and a fake UPnP router).
