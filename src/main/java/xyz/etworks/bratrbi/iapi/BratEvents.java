package xyz.etworks.bratrbi.iapi;

/** BratRBI-iAPI: the game's events. Each fires on the game thread. */
public final class BratEvents {
    private BratEvents() {}

    /** Start-up and /reload: register light colours ({@link BratLightSources}). Fires after scripts have loaded. */
    public static final BratEvent<BratLightSources> LIGHT_SOURCES = new BratEvent<>("light_sources");
    /** A world has been opened (its name). */
    public static final BratEvent<String> WORLD_LOAD = new BratEvent<>("world_load");
    /** A world is being closed (its name). */
    public static final BratEvent<String> WORLD_UNLOAD = new BratEvent<>("world_unload");
    /** Every frame while a world is open (the world's tick count). */
    public static final BratEvent<Long> TICK = new BratEvent<>("tick");
    /** /reload has finished reloading data and scripts. */
    public static final BratEvent<BratRBI> RELOAD = new BratEvent<>("reload");
}
