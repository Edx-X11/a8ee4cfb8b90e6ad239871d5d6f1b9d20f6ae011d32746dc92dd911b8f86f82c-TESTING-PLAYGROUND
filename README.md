# Marshintine

**A Scottish Highlands voxel sandbox.** Lochs and glens, peat bogs and basalt causeways, abandoned villages and
dwarven cities under the mountains, a world that now runs from a bedrock floor at Y -2300 up to the sky at 2043,
coloured light, a piano soundtrack and a launcher with P2P chat. Written in Java 21 with LWJGL 3.

*Alpha v0.1.18. Proprietary software, see [LICENSE](LICENSE) and the [EULA](EULA.md).*

## Download and install

Every tagged version builds itself on GitHub Actions and is published on the
**[Releases page](https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND/releases)** (the newest build of `main` is the `nightly` pre-release).
Step-by-step setup for every system is in **[docs/](docs/README.md)**
([Windows](docs/install-windows.md), [macOS](docs/install-macos.md), [Linux](docs/install-linux.md),
[FreeBSD](docs/install-freebsd.md)).

| System | File | Notes |
|---|---|---|
| Windows 10/11 (x64) | `Marshintine-<v>.msi` or `.exe`, or the portable `-windows-x64.zip` | installs per user, Start-menu shortcut |
| macOS 11+ Apple silicon (M1, M2, M3, M4...) | `Marshintine-<v>-macos-arm64.dmg` | unsigned: right-click > Open the first time |
| macOS 11+ Intel | `Marshintine-<v>-macos-x86_64.dmg` | unsigned: right-click > Open the first time |
| Linux x64 / arm64 | `.deb` (Debian, Ubuntu, Mint), `.rpm` (Fedora, openSUSE), `.AppImage`, `.tar.gz` | |
| FreeBSD 14 (amd64) | `marshintine-<v>.pkg` or `-freebsd-amd64.tar.gz` | needs `openjdk21` (pulled in by the pkg) |

Every installer carries its own trimmed Java runtime (FreeBSD uses the system OpenJDK 21), so nothing else is
needed. Installing opens **MarshLauncher**; press **PLAY**.

## Build from source

Needs a JDK 21 to 25. The Gradle wrapper fetches everything else.

```
./gradlew run                          # build and start the game directly (Windows: gradlew.bat run)
./gradlew -p MarshLauncher run         # start MarshLauncher from source
packaging/package.sh                   # installers for this OS (Windows: packaging\package.ps1); see packaging/README.md
tests/run-all.sh                       # every test suite
```

On a new Windows PC, `.setup/Setup Marshintine.cmd` installs Java 21 and the libraries for you.

## What is where

| Folder / file | What it holds |
|---|---|
| [`src/`](src/README.md) | the game's Java source (`xyz.etworks.marshintine`) and bundled resources |
| [`MarshLauncher/`](MarshLauncher/README.md) | the launcher: profiles, PLAY, patch notes and releases, mods, server panel, IRC chat |
| [`data/`](data/README.md) | RBIScript data: blocks, items, recipes, biomes, loot tables, worldgen |
| [`scripts/`](scripts/README.md) | RBIScript behaviour: events, mobs, quests, audio, particles, IRC hooks |
| [`structures/`](structures/README.md) | `.rbinbt` structure templates placed by world generation |
| [`textures/`](textures/README.md) | the terrain, item and GUI atlases |
| [`skins/`](skins/README.md) | the default player skin |
| [`mods/`](mods/README.md) | drop `.rbicrate` mods here |
| [`libs/`](libs/README.md) | `rbis.jar`, the RBIScript engine |
| [`tests/`](tests/README.md) | the test suites (plain Java programs) |
| [`packaging/`](packaging/README.md) | jlink + jpackage installers for each OS, FreeBSD pkg |
| [`docs/`](docs/README.md) | install guides and the setup web page |
| [`.setup/`](.setup/README.md) | one-click Windows setup (Java 21, libraries, OneDrive pin) |
| [`.github/`](.github/README.md) | the CI and release workflows |
| `CHANGELOG.md` | every version's notes (MarshLauncher shows them) |
| `IDS.md`, `MODDING_RBIS.md`, `DEVELOPMENT.md` | the id table, the modding guide, and rules + roadmap for developers |
| `uwu.starter.ps1`, `launch_marshintine.ps1`, `autofix_marshintine.ps1` | the developer's own start scripts (paths for one PC) |

## Releases

Pushing a tag `v*` (for example `v0.1.18`) builds and tests every platform and publishes a release with the
installers and that version's changelog. Every day a `nightly` pre-release is rebuilt from `main`. MarshLauncher's
**Releases** tab lists them and opens them in the browser.
