package xyz.etworks.marshintine;

import xyz.etworks.bratrbi.iapi.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Alpha v0.1.148: ties BratRBI-iAPI into the game. It registers the built-in mods, runs the start-up stages, hands
 * each stage on to scripts as an event ({@code iapi_pre_init}, {@code iapi_init}, {@code iapi_post_init}), and
 * refreshes light colours on start-up, once the terrain texture is loaded, and on /reload ({@code iapi_reload}).
 */
public final class MarshintineBratGlue {
    private MarshintineBratGlue() {}

    private static volatile boolean started;

    /** The game's built-in iAPI mods. */
    static void registerBuiltins() {
        if (BratRBI.mod("betterlight") == null) BratRBI.register(new MarshintineBetterLight());
    }

    /** Start-up (after scripts have loaded). Safe to call more than once. */
    public static synchronized void start() {
        if (started) return;
        started = true;
        registerBuiltins();
        BratRBI.stageHook = s -> {
            String ev = switch (s) { case PRE_INIT -> "iapi_pre_init"; case INIT -> "iapi_init"; case POST_INIT -> "iapi_post_init"; default -> null; };
            if (ev != null) MarshintineScripting.fire(ev, info());
        };
        BratRBI.start();
        MarshintineBetterLight.refresh();
    }

    /** The terrain sheet is loaded: texture colours can now be read. */
    public static void texturesReady() { if (started) MarshintineBetterLight.refresh(); }

    /** /reload has finished. */
    public static void reloaded() {
        if (!started) return;
        MarshintineBetterLight.refresh();
        BratEvents.RELOAD.fire(null);
        MarshintineScripting.fire("iapi_reload", info());
    }

    public static void worldLoaded(String name) { if (started) BratEvents.WORLD_LOAD.fire(name); }
    public static void worldUnloading(String name) { if (started) BratEvents.WORLD_UNLOAD.fire(name); }
    public static void tick(long worldTicks) { if (started && BratEvents.TICK.size() > 0) BratEvents.TICK.fire(worldTicks); }

    private static Map<String, Object> info() {
        Map<String, Object> m = new HashMap<>();
        m.put("api", BratRBI.NAME); m.put("version", BratRBI.VERSION); m.put("mods", (long) BratRBI.mods().size());
        return m;
    }

    /** Lines for /iapi: the API, each mod and any problems. */
    public static java.util.List<String> report() {
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add(BratRBI.NAME + " " + BratRBI.VERSION + " (" + BratRBI.stage().name().toLowerCase(java.util.Locale.ROOT) + ")");
        for (BratMod m : BratRBI.mods()) out.add(" " + m.id() + " " + m.version() + ": " + m.name());
        for (String p : BratRBI.problems()) out.add(" problem: " + p);
        return out;
    }
}
