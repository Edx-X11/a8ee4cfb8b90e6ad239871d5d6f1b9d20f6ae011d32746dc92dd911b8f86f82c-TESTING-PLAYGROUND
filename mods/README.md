# mods/

Drop `.rbicrate` mod packs here (Alpha v0.1.6). Each one is verified with RBIScript's `crate` module and mounted on
startup and on `/reload`; see MODDING_RBIS.md. The `.mounted/` folder is rebuilt every time and can be deleted.

MarshLauncher's Mods & Presets page switches mods off by renaming them `.rbicrate.disabled` (they are not loaded and
don't count in the co-op data check). It also shows each mod's Ed25519 signature. To sign one:
`java -cp MarshLauncher/build/libs/marshlauncher.jar xyz.etworks.marshlauncher.LauncherContent sign-mod mods/x.rbicrate KEYDIR`,
where KEYDIR comes from `... MarshintineUpdater keygen KEYDIR`. Signers you trust are listed in `trusted_keys.txt`.
