# Packaging Marshintine (Alpha v0.1.11)

Every package is a small self-contained Java 21 runtime (jlink) plus **MarshLauncher** as the entry point, with the
game next to it in `game/`. Players need nothing else installed.

| OS | Command | Outputs (in `build/dist/`) |
|---|---|---|
| Windows | `powershell -ExecutionPolicy Bypass -File packaging\package.ps1` | app folder, `.zip`, `.exe`, `.msi` (installers need WiX 3) |
| Linux | `packaging/package.sh` | app folder, `.tar.gz`, `.deb` (needs dpkg-deb + fakeroot), `.AppImage` (needs appimagetool) |
| macOS | `packaging/package.sh` | `Marshintine.app`, `.dmg` |

Options: `TYPES="app tar"` / `-Types app,zip` to build only some outputs; `SKIP_BUILD=1` / `-SkipBuild` to reuse the
staged files from `gradle stageGame` (game, `build/package/game`) and `gradle -p MarshLauncher stageLauncher`.

Each OS has to be packaged on that OS (jpackage can't cross-build). LWJGL natives for that OS are picked
automatically; `gradle stageGame -PlwjglTargets=all` bundles every OS if you want one universal zip of the game folder.

## Layout of an installed copy

```
Marshintine/                 (Windows; Linux: Marshintine/lib/app, macOS: Marshintine.app/Contents/app)
  marshlauncher.jar, flatlaf-*.jar
  game/lib/marshintine.jar, lwjgl-*.jar, rbis.jar
  game/data, scripts, structures, mods, textures, skins, version.txt
runtime/                     the trimmed Java 21
```

Saves never go into the install folder: worlds, options and profiles live in the per-OS data folder
(`%APPDATA%\Marshintine`, `~/Library/Application Support/Marshintine`, `~/.local/share/Marshintine`). Put an
empty `portable.txt` in `game/` of a zip/tar.gz copy to keep everything on a USB stick instead.

## macOS notes

* The game window needs `-XstartOnFirstThread`; MarshLauncher adds it when it starts the game (the launcher itself is
  Swing and must not have it).
* `Info.plist` gets `NSHighResolutionCapable`, `NSSupportsAutomaticGraphicsSwitching`,
  `LSApplicationCategoryType = public.app-category.adventure-games`, `LSMinimumSystemVersion = 11.0` and the real
  version in `CFBundleShortVersionString` (macOS needs the bundle version to start above 0, so 0.1.11 is bundle 1.1.11).
* The app is not signed or notarised; do that with your Apple Developer ID before sharing it widely
  (`codesign --deep --options runtime`, then `xcrun notarytool`).

## Updates and patches

MarshLauncher's **Updates** tab checks a web folder you host yourself (any static https server) and installs signed
`.rbicrate` patches, or a patch file you pick. One-time setup:

```
java -cp marshlauncher.jar xyz.etworks.marshlauncher.MarshintineUpdater keygen ~/marsh-keys
```

Keep `update_signing.key` secret; put the printed public key in each player's `launcher_config.rbis`
(`trusted_key`), or ship a default `launcher_config.rbis` with it. For each release:

```
java -cp ... MarshintineUpdater pack build/package/game marshintine-0.1.12.rbicrate 0.1.12 0.1.10 ~/marsh-keys/update_signing.key --since old-game-folder
java -cp ... MarshintineUpdater manifest marshintine-0.1.12.rbicrate 0.1.12 0.1.10 "Water shaders and music" > stable.rbis
```

Upload both files next to each other at the `update_url`. Players' worlds, options and the hand-made texture atlases
are never part of a patch, every replaced file is backed up first, and **Roll back last update** undoes the last one.
A read-only install (for example `/opt` from the .deb, or Program Files for all users) can't patch itself: install
the new package instead, or use the per-user MSI or a zip/tar.gz copy.
