package xyz.etworks.bratrbi.iapi;

import java.util.*;

/**
 * <b>BratRBI-iAPI</b>: Marshintine's modding interface.
 *
 * <p>It gives mods (built-in modules, and the game's own RBIScript side through matching script events) a common
 * shape: a {@link BratMod} with three start-up stages, namespaced {@link BratIdentifier}s, append-only
 * {@link BratRegistry registries}, and {@link BratEvent events} that report and skip a broken listener rather than
 * stop the game. Its layout follows the idea of the Beta-era StationAPI (a stage-based mod entry point plus events and
 * registries) but it is its own code, written for this engine.
 *
 * <p>Script mods (.rbicrate) see the same stages as the script events {@code iapi_pre_init}, {@code iapi_init},
 * {@code iapi_post_init} and {@code iapi_reload}, and give light colours with {@code game.light_source(...)} entries.
 */
public final class BratRBI {
    private BratRBI() {}

    public static final String NAME = "BratRBI-iAPI", VERSION = "1.0.0";

    public enum Stage { NONE, PRE_INIT, INIT, POST_INIT, READY }

    private static final List<BratMod> MODS = new ArrayList<>();
    private static final List<String> PROBLEMS = new ArrayList<>();
    private static final ThreadLocal<String> OWNER = ThreadLocal.withInitial(() -> "game");
    private static volatile Stage stage = Stage.NONE;
    /** Called after each stage, so the game can hand it on to scripts. */
    public static volatile java.util.function.Consumer<Stage> stageHook = s -> {};

    /** Adds a mod; only before start-up has finished. A second mod with the same id is refused. */
    public static synchronized boolean register(BratMod mod) {
        if (mod == null || mod.id() == null || mod.id().isBlank()) return false;
        if (stage == Stage.READY) { PROBLEMS.add(mod.id() + ": registered after start-up"); return false; }
        for (BratMod m : MODS) if (m.id().equals(mod.id())) { PROBLEMS.add(mod.id() + ": a mod with this id is already loaded"); return false; }
        MODS.add(mod);
        return true;
    }

    /** Runs every stage for every mod, in order. Safe to call once; later calls do nothing. */
    public static synchronized void start() {
        if (stage != Stage.NONE) return;
        run(Stage.PRE_INIT); run(Stage.INIT); run(Stage.POST_INIT);
        stage = Stage.READY;
        System.out.println("[BratRBI-iAPI] " + VERSION + ": " + MODS.size() + " mod(s) ready" + (PROBLEMS.isEmpty() ? "" : ", " + PROBLEMS.size() + " problem(s)"));
    }

    private static void run(Stage s) {
        stage = s;
        for (BratMod m : List.copyOf(MODS)) {
            String before = OWNER.get();
            OWNER.set(m.id());
            try {
                switch (s) { case PRE_INIT -> m.preInit(); case INIT -> m.init(); case POST_INIT -> m.postInit(); default -> {} }
            } catch (RuntimeException | LinkageError e) {
                PROBLEMS.add(m.id() + " " + s.name().toLowerCase(Locale.ROOT) + ": " + e);
                System.out.println("[BratRBI-iAPI] " + m.id() + " failed in " + s + ": " + e);
            } finally { OWNER.set(before); }
        }
        try { stageHook.accept(s); } catch (RuntimeException e) { PROBLEMS.add("stage hook " + s + ": " + e); }
    }

    /** Runs {@code body} with {@code owner} as the name listeners and registry entries are filed under. */
    public static void as(String owner, Runnable body) {
        String before = OWNER.get();
        OWNER.set(owner);
        try { body.run(); } finally { OWNER.set(before); }
    }

    public static String currentOwner() { return OWNER.get(); }
    public static Stage stage() { return stage; }
    public static synchronized List<BratMod> mods() { return List.copyOf(MODS); }
    public static synchronized List<String> problems() { return List.copyOf(PROBLEMS); }
    public static synchronized BratMod mod(String id) { for (BratMod m : MODS) if (m.id().equals(id)) return m; return null; }

    /** Tests only: forget every mod and go back to before start-up. */
    public static synchronized void resetForTests() { MODS.clear(); PROBLEMS.clear(); stage = Stage.NONE; stageHook = s -> {}; }
}
