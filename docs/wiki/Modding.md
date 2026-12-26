# Modding

Mods are **`.rbicrate`** archives placed in `mods/`. Each crate is verified (manifest `rbi-crate.json` with a SHA-256
for every file, optionally an Ed25519 signature shown as a fingerprint) and unpacked to `mods/.mounted/<name>/`.
Its `files/data`, `files/data/RBI_loot_tables` and `files/scripts` load after the base game's files, under the same
sandbox and checks.

Make one: `rbis -e 'import crate; crate.pack("mymod", "mymod.rbicrate", kind: "generic", name: "My Mod")'`.
Sign one: `LauncherContent sign-mod MOD.rbicrate KEYDIR`.

**Mod manager** (title screen > MODS, v0.1.20): lists crates as ON, OFF or FAILED, switches them on or off
(`mods/disabled.txt`, switched-off crates are not opened) and reloads.

Item ids from 1024 up are assigned dynamically per world from namespaced names, so mods never collide.

**BratRBI-iAPI** (v0.1.148): the game's modding interface. It has staged mods, events, registries and light
colours. Script mods get its stages as `:iapi_*` events. See [BratRBI-iAPI](BratRBI-iAPI.md).
