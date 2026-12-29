# Fast Lane

*Alpha v0.1.193 onwards.* Speed-ups and tidying that change nothing you can see, plus the setting that puts laptops on their fast graphics card.

## Fast Lane I (v0.1.193)

- **Far animals think less often.** An animal more than 64 blocks away takes one thinking step about ten times a second instead of every frame. It loses no time, so it ends up in the same place. Tamed animals and bosses always run every frame.
- **The log file is written quietly in the background.** A burst of log lines (a world loading, a chatty mod) never makes a frame wait for the disk. Lines keep their order, and everything still waiting is written out if the game crashes or closes.
- **Fast GPU** (Options → RBIFlickers, on by default). On Windows laptops with two graphics cards, Windows often puts Java games on the slower built-in one. With this on, the game asks Windows to use the high-performance card for its own bundled Java, from the next start. It never touches a shared Java that other programs use. The button also shows which card you're on now.
- **Our own names.** Classes named after other projects that inspired them now have Marshintine names. The video options page is now called **Fast Lane Video Options**, and its buttons say **View Culling** and **FPS Badge**.

| Was | Now |
|---|---|
| SodiumRendererOpt | MarshintineRenderTuning |
| StarlightNibbleEngine | MarshintineLightWeave |
| ModernFixEngine | MarshintineFrameSteady (`/rbifix`) |
| ReesesOptionsScreen | MarshintineVideoOptions |
| OptifineLagometer | MarshintineLagometer |
| FerriteChunkPool | MarshintineChunkPool |
| OptifineVisualEngine (v0.1.192) | MarshintineBraes |

## Coming next

The renderer work (every pass through shaders, skipping chunk sections hidden behind walls, building meshes on worker threads, fewer draw calls), sharing memory between identical block models and definitions, faster world generation noise and structure placement that give the same worlds, and network packets split safely when they're large.
