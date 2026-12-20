# MarshLauncher

The launcher installed as "Marshintine": pick a profile, read the patch notes, the devlog and the **Releases** list
(the automated GitHub builds), manage mods, run a dedicated server with its web panel, chat over the P2P IRC mesh,
and press **PLAY**. It finds the game next to itself (`game/` in an installed copy, the folder above in a checkout),
compiles it when needed with `--release 21`, and starts it with this OS's LWJGL natives.

```
../gradlew -p . run                    # from source (or run-launcher.sh / run-launcher.ps1, no Gradle needed)
../gradlew -p . stageLauncher          # build/package/launcher: what the installers bundle
```

Source: `src/main/java/xyz/etworks/marshlauncher/` (`MarshLauncherApp` UI, `GameStarter` compile and start,
`LauncherContent` notes, presets and releases, `MarshintineIrcMesh` chat, `MarshintineUpdater` signed updates).
