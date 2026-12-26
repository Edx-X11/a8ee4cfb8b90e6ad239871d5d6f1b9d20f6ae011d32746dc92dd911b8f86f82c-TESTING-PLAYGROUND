package xyz.etworks.marshintine;

/**
 * Single entry point for gameplay subsystems that hook into player interaction (roadmap p15).
 *
 * Subsystems are connected here one group at a time, after their block and item ids have been checked
 * against the game's real id table (p14). Each group has an on/off switch so a misbehaving system can be
 * disabled without touching MarshintineGameApp or the input handler.
 *
 * Connected so far: fishing, waystones, berry foraging, farming, animal husbandry.
 */
public final class MarshintineSubsystemOrchestrator {
    private MarshintineSubsystemOrchestrator() {}

    public static boolean fishingEnabled = true;
    public static boolean waystonesEnabled = false;   /* v0.1.146: the prototype crystal-lamp waystones (never saved) gave way to waystations (MarshintineWaystations) */
    public static boolean foragingEnabled = true;
    public static boolean farmingEnabled = true;
    public static boolean husbandryEnabled = true;

    /** Ids from the game's real table (MarshintineGameApp / MarshintineItemRegistry). */
    static final int STICK = 12, FISHING_ROD = 139, CRYSTAL_LAMP = 49, BERRY_BUSH = 101;

    /** Clears per-realm state of every connected subsystem (called when a realm is entered). */
    public static void resetAll() {
        MarshintineForagingEngine.reset();
        MarshintineCompanionEngine.reset();
        MarshintineFishingEngine.isLineCast = false;
    }

    /**
     * Right-click with no block-specific meaning yet: fishing and animals. Runs before any block
     * interaction. Returns true when the click was consumed.
     */
    public static boolean handleRightClickAny(MarshintineGameApp app) {
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        if (held == MarshintineNexus.KEY) { app.chat.addMessage(MarshintineNexus.keyMessage(app.yaw, app.pitch)); MarshintineSubtitles.add("The Nexus key hums", 0); return true; }   /* v0.1.135 */
        if (held == MarshintineClarsach.ID) { MarshintineClarsach.play(app.pitch, GameOptions.isDown(app.windowHandle, GameOptions.Key.SNEAK)); return true; }   /* v0.1.131 */
        if (fishingEnabled && (held == STICK || held == FISHING_ROD) && app.handleLochFishingRightClick()) return true;
        if (husbandryEnabled && app.handleAnimalHusbandryRightClick()) return true;
        return false;
    }

    /** Right-click on a block. Returns true when the click was consumed (no block is placed). */
    public static boolean handleRightClickBlock(MarshintineGameApp app, int bx, int by, int bz, byte hitBlock) {
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        // Waystones: a Crystal Lamp right-clicked with an empty hand attunes / warps. (Rose Crystal ore is not
        // a waystone: it would stop players placing blocks against crystal.)
        if (waystonesEnabled && hitBlock == CRYSTAL_LAMP && held == 0 && app.handleWaystoneRightClick(bx, by, bz, hitBlock)) return true;
        if (foragingEnabled && hitBlock == BERRY_BUSH) return app.handleBerryBushRightClick(bx, by, bz, hitBlock) || true;
        if (farmingEnabled && app.handleFarmingRightClick(bx, by, bz)) return true;
        return false;
    }
}
