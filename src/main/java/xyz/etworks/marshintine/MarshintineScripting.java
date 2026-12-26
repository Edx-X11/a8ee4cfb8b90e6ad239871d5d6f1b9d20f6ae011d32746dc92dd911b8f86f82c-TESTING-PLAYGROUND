package xyz.etworks.marshintine;

import java.nio.file.Path;
import java.util.Map;

/**
 * Safe entry points into {@link MarshintineRbisHost}. When {@code libs/rbis.jar} is not on the classpath (an old
 * launcher script, say) every call quietly does nothing and the game keeps its built-in content.
 */
public final class MarshintineScripting {
    private MarshintineScripting() {}

    private static volatile boolean available = true;
    private static volatile boolean warned = false;

    public static boolean available() { return available; }

    private static void missing(Throwable t) {
        available = false;
        if (!warned) {
            warned = true;
            RbiContentLoader.log("RBIS", "RBIScript engine not found (" + t.getClass().getSimpleName()
                    + "): add libs/rbis.jar to the classpath. Using the built-in content.");
        }
    }

    public static MarshintineRbisHost.Result loadAll(Path root) {
        if (!available) return null;
        spriteRoot = root;
        MarshintineParticleSprites.loadCustom(root == null ? null : root.resolve("data"));   /* v0.1.147 your own particle sprites (data/particle_sprites) */
        try { return MarshintineRbisHost.loadAll(root); } catch (LinkageError e) { missing(e); return null; }
    }

    static Path spriteRoot;
    public static MarshintineRbisHost.Result reload() {
        if (!available) return null;
        MarshintineParticleSprites.loadCustom(spriteRoot == null ? null : spriteRoot.resolve("data"));   /* v0.1.147 /reload reads your sprites again */
        MarshintineRbisHost.Result r;
        try { r = MarshintineRbisHost.reload(); } catch (LinkageError e) { missing(e); return null; }
        if (r != null && r.ok()) MarshintineBratGlue.reloaded();   /* v0.1.148 BratRBI-iAPI light colours and iapi_reload */
        return r;
    }

    public static long fire(String event, Map<String, Object> data) {
        try { MarshintineCompendium.current.observe(event, data); } catch (RuntimeException e) { System.out.println("[COMPENDIUM] " + e); }   // v0.1.20 advancements
        if (!available) return 0;
        try { return MarshintineRbisHost.fire(event, data); } catch (LinkageError e) { missing(e); return 0; }
    }

    public static void setState(String name, Object value) {
        if (!available) return;
        try { MarshintineRbisHost.setState(name, value); } catch (LinkageError e) { missing(e); }
    }

    public static void setWorld(MarshintineRbisHost.World w) {
        if (!available) return;
        try { MarshintineRbisHost.setWorld(w); } catch (LinkageError e) { missing(e); }
    }

    public static void reapplyLoot() {
        if (!available) return;
        try { MarshintineRbisHost.reapplyLoot(); } catch (LinkageError e) { missing(e); }
    }

    public static void loadState(Path file) {
        if (!available) return;
        try { MarshintineRbisHost.loadState(file); } catch (LinkageError e) { missing(e); }
    }

    public static void saveState(Path file) {
        if (!available) return;
        try { MarshintineRbisHost.saveState(file); } catch (LinkageError e) { missing(e); }
    }

    /** Registry key alias without touching the engine (structure palettes and loot tables use it). */
    public static String alias(String key) {
        return switch (key) {
            case "slate_stone", "slate" -> "highland_slate";
            case "rose_grass", "grass" -> "highland_grass";
            case "rose_flower" -> "wild_rose";
            case "rose_crystal_lantern" -> "crystal_lamp";
            case "glow_lichen" -> "glowing_cave_lichen";
            case "berry_bush" -> "highland_berry_bush";
            case "sugar_reeds" -> "loch_sugar_reeds";
            case "timber_plank", "planks" -> "timber_planks";
            case "log" -> "timber_log";
            case "leaves" -> "valley_leaves";
            case "chest" -> "storage_chest";
            case "mossy_cobble" -> "mossy_cobblestone";
            case "lantern" -> "highland_lantern";
            case "gravel" -> "highland_gravel";
            case "torch" -> "rose_torch";
            default -> key;
        };
    }

}
