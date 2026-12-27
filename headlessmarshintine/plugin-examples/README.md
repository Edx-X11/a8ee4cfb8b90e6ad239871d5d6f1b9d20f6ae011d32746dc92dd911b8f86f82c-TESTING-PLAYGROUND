# Example server plugins (MarshServerApi 1)

Copy one into `plugins/` (scripts into `plugins/scripts/`) and start the server, or type `plugin enable <name>` after
copying. Full guide: the wiki page **Server-Plugins**.

| File | Kind | What it does |
|---|---|---|
| `welcome.rbis` | RBIScript (sandboxed) | Greets players, a `/spawn` command, a timed tip, a word filter from its config |
| `welcome.js` | RbiJS (sandboxed, needs the RbiJS module) | The same in JavaScript |
| `java/` | Jar (trusted) | The same as a jar plugin, with its `marsh-plugin.rbis` manifest and a build script |

Each plugin's settings appear in `plugins/config/<name>/config.rbis` the first time it runs.
