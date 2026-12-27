package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * [[Baa Added Ideas]] (Alpha v0.1.12, after the v0.1.9-v0.1.12 briefs).
 * <p>
 * Original Marshintine features whose <em>ideas</em> came from eight mods the player admires. Nothing was copied: no
 * code, models, textures, sounds, names or recipes from those projects; every line here is written for Marshintine.
 * <ul>
 *   <li><b>Wayfarer Titles</b> (idea: area titles when you travel): a large fading title names the biome, dimension or
 *       complex floor you have just entered, with a short line of local colour.</li>
 *   <li><b>Cairn Lift</b> (idea: elevator blocks): stack Cairn Lifts in a column; stand on one and jump to rise to the
 *       next lift above (up to 64 blocks), or sneak to sink to the one below. Item 317, block 255 state 3.</li>
 *   <li><b>Highland Stew Pot</b> (idea: a cooking pot for hearty meals): set it over a campfire or magma, hold one
 *       ingredient of a dish and right-click: if you carry the rest it simmers for eight seconds and serves Cullen
 *       Skink, Stovies, Scotch Broth or Cranachan. Item 318 (block 255 state 4), meals 319-322.</li>
 *   <li><b>Rich Veins</b> (idea: denser ores): about one ore block in nine is a rich vein that yields three times as
 *       much. It is fixed by the realm seed and position, labelled "RICH VEIN" in the crosshair, and needs no
 *       extra block ids.</li>
 *   <li><b>Wind Vane</b> (idea: wind power for machines): a sensor kind whose Marshdust output follows the wind:
 *       stronger the higher it stands, in rain and in snow, with gusts. Item 323 (sensor block 252, kind 3).</li>
 *   <li><b>Loot Injection</b> (idea: adding loot to other people's chests): RBIScript data and .rbicrate mods can call
 *       {@code game.loot_inject("marshintine:slate_dungeon_chest", entries: [...])} to add entries to any table
 *       without replacing it (see MarshintineLootEngine).</li>
 *   <li><b>Snow Drifts and Frost</b> (idea: snow that behaves like weather): while it snows, drift snow settles on
 *       open ground and still loch water skins over with ice near you; when the snow stops it thaws again. Only
 *       weather-made snow and ice thaw (they carry a state flag); nothing you built ever melts.</li>
 *   <li><b>Deep complexes, named</b> (idea: multi-floor roguelike dungeons, which v0.1.7 already brought): each of the
 *       five floors now announces its theme through the Wayfarer Titles.</li>
 * </ul>
 */
public final class MarshintineBaa {
    private MarshintineBaa() {}

    public static final int CAIRN_LIFT = 317, STEW_POT = 318, CULLEN_SKINK = 319, STOVIES = 320, SCOTCH_BROTH = 321, CRANACHAN = 322, WIND_VANE = 323;
    static final int STONE = MarshintineNewBlocks.STANDING_STONE, CAMPFIRE = 72, MAGMA = 39, EMPTY_BUCKET = 76, MILK = 153;

    // ==============================================================================================
    // Wayfarer Titles
    // ==============================================================================================

    static String shownKey = "", pendingKey = "";
    static double pendingFor, titleAge = 99;
    static String title = "", subtitle = "";
    public static final double TITLE_SECONDS = 5.0;

    static final Map<String, String> EPITHETS = Map.ofEntries(
        Map.entry("HIGHLAND_MEADOWS", "Heather hums and the coos keep their counsel"),
        Map.entry("ROSEWOOD_FOREST", "Pink boughs over a quiet floor"),
        Map.entry("AUTUMN_WOODS", "Every leaf a small fire"),
        Map.entry("REDWOOD_FOREST", "Trees older than any song"),
        Map.entry("MISTY_LOCHS", "Still water, and something under it"),
        Map.entry("SNOWY_CRAGS", "Wind with teeth"),
        Map.entry("WINDSWEPT_CRAGS", "Hold on to your bonnet"),
        Map.entry("SLEEPY_VALLEY", "Even the burn takes its time"),
        Map.entry("OLD_GROWTH_WOODLAND", "Moss remembers everything"),
        Map.entry("SNOWY_TUNDRA", "White as far as breath goes"),
        Map.entry("SNOWY_SHORE", "Where the sea freezes at the edges"),
        Map.entry("FROZEN_RIVER", "Walk softly over the river"),
        Map.entry("SNOWY_WOODLAND", "Pines wearing winter"),
        Map.entry("VALLEY_RIVER", "The water knows the way home"),
        Map.entry("PEAT_BOG", "Mind your step; the bog keeps what it takes"),
        Map.entry("FUNGAL_ISLE", "Strange caps under a strange sky"),
        Map.entry("GOLDEN_DUNES", "Marram grass and singing sand"),
        Map.entry("MOSSY_TANGLEWOOD", "Roots in every direction"),
        Map.entry("GLACIAL_PEAKS", "The roof of the Highlands"),
        Map.entry("BASALT_CAUSEWAY", "Stepping stones the giants left behind"),
        Map.entry("HEATHER_MOORLAND", "Purple underfoot, gold on the gorse"),
        Map.entry("SILVER_BIRCH_GLADE", "White trunks and falling gold"),
        Map.entry("SULFUR_SPRINGS", "Warm water and a bad egg smell"),
        Map.entry("DEEP_KELP_FOREST", "A forest you have to hold your breath for"),
        Map.entry("ALPINE_CLOUD_PEAKS", "Where the clouds come to rest"),
        Map.entry("CRIMSON_GOLD_AUTUMN", "Every leaf on fire"),
        Map.entry("PETRIFIED_SEA_ARCHES", "The sea carved doorways here"),
        Map.entry("LUMINOUS_MOSS_GROTTO", "The ground glows when the sun goes"),
        Map.entry("OBSIDIAN_ASHLANDS", "Warm ash and black glass"),
        Map.entry("SKYWARD_ARCHIPELAGO", "Islands that forgot to stay down"),
        Map.entry("SNOWY_SPRUCE_FOREST", "Hush. The snow is listening"),
        Map.entry("MOUNTAIN_FOREST_EDGE", "The trees give up the climb here"),
        Map.entry("EXTREME_HILLS", "Mind the edge. All of them"),
        Map.entry("LOWLANDS", "Room to build. Room to breathe"),
        Map.entry("BURTINAIN_DELTA", "Mind the fog. Carry something green"),
        Map.entry("LOPAN_ISLES", "Warm springs and a slow tide"),
        Map.entry("BADLANDS", "Best avoided unless you're experienced"),
        Map.entry("STONE_SPIRES", "Towers of stone above the mist"));

    /** Title and subtitle for a biome (pure, for tests). */
    public static String[] biomeTitle(BiomeProvider.Biome b) {
        String name = MarshintineBiomeConfig.get() != null ? MarshintineBiomeConfig.get().displayName[b.ordinal()] : b.displayName;
        String ep = EPITHETS.get(b.name());
        if (ep == null) ep = b.name().contains("SEA") ? "Salt wind and open water" : "";
        return new String[]{titleCase(name), ep};
    }

    static String titleCase(String s) {
        StringBuilder sb = new StringBuilder();
        for (String w : s.toLowerCase(Locale.ROOT).split(" ")) if (!w.isEmpty()) sb.append(sb.length() > 0 ? " " : "").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        return sb.toString();
    }

    /** The complex floor (0-4) the position is on, or -1 (pure apart from the plan cache). */
    public static int complexFloor(long seed, double x, double y, double z) {
        MarshintineDeepStructures.Complex c = MarshintineDeepStructures.complexFor(seed, Math.floorDiv((int) Math.floor(x), 16), Math.floorDiv((int) Math.floor(z), 16));
        if (c == null) return -1;
        int span = MarshintineDeepStructures.ROOMS * MarshintineDeepStructures.ROOM + 2;
        if (x < c.minX() || x > c.minX() + span || z < c.minZ() || z > c.minZ() + span) return -1;
        for (int f = 0; f < c.floors.length; f++) if (y >= c.floors[f] - 0.5 && y <= c.floors[f] + 6) return f;
        return -1;
    }

    static String themeName(String theme) { return titleCase(theme.replace('_', ' ')); }

    /** Chooses what title fits where the player is; equal keys mean "same place". */
    static String[] placeTitle(MarshintineGameApp app) {
        if (app.veil != null && app.veil.dimension == MarshintineMistyVeil.VEIL) return new String[]{"veil", "The Misty Veil", "Beyond the standing stones"};
        if (app.veil != null && app.veil.dimension == MarshintineOldKeeps.HOLLOW) {   // v0.1.23: each of the Hollow's biomes has its own title
            int b = MarshintineHollowBiomes.biomeAt(app.activeRealmSeed, app.px, app.pz);
            return new String[]{"hollow" + b, MarshintineHollowBiomes.NAMES[b], "The Hollow"};
        }
        if (app.veil != null && app.veil.dimension == MarshintineNexusHub.NEXUS) return MarshintineNexusHub.title(app.px, app.py, app.pz);   /* v0.1.138 */
        if (app.veil != null && app.veil.dimension == MarshintineSky.SKY) return MarshintineFluxPlains.title(app.activeRealmSeed, app.px, app.py, app.pz);   /* v0.1.104: the Sky's own titles, never the Highlands' biomes */
        int f = complexFloor(app.activeRealmSeed, app.px, app.py, app.pz);
        if (f >= 0) {
            MarshintineDeepStructures.Complex c = MarshintineDeepStructures.complexFor(app.activeRealmSeed, Math.floorDiv((int) Math.floor(app.px), 16), Math.floorDiv((int) Math.floor(app.pz), 16));
            return new String[]{"complex" + f, "The Deep Complex - Floor " + (f + 1), themeName(c.themes[f])};
        }
        String[] uc = app.veil != null && app.veil.dimension == MarshintineMistyVeil.OVERWORLD ? MarshintineUndercity.title(app.activeRealmSeed, app.px, app.py, app.pz) : null;   /* v0.1.136 the Undercity Stations */
        if (uc != null) {
            if (!undercityFound) { undercityFound = true; MarshintineScripting.fire("undercity_found", new java.util.LinkedHashMap<>()); }
            return uc;
        }
        String[] kept = MarshintineDeepSpheres.title(app.activeRealmSeed, app.px, app.py, app.pz);   // v0.1.63
        if (kept != null) {
            if (!keptFound) { keptFound = true; MarshintineScripting.fire("deep_sphere_found", new java.util.LinkedHashMap<>()); }
            return kept;
        }
        String[] echo = MarshintineShatteredEcho.title(app.activeRealmSeed, app.px, app.py, app.pz);   // v0.1.61
        if (echo != null) {
            if (!echoFound) { echoFound = true; MarshintineScripting.fire("shattered_echo_found", new java.util.LinkedHashMap<>()); }
            return echo;
        }
        if (app.chunkWorld != null) {   // v0.1.30: the cave biomes have titles of their own
            int top = app.chunkWorld.highestBlockIfLoaded((int) Math.floor(app.px), (int) Math.floor(app.pz));
            String[] cave = MarshintineCaveBiomes.title(app.activeRealmSeed, app.px, app.py, app.pz, top > app.py + 8);
            if (cave != null) return cave;
        }
        if (app.currentBiome == null) return null;
        String[] t = biomeTitle(app.currentBiome);
        return new String[]{"biome:" + app.currentBiome.name(), t[0], t[1]};
    }

    static long titleSeed = Long.MIN_VALUE;
    static boolean echoFound = false;   // v0.1.61
    static boolean keptFound = false;   // v0.1.63
    static boolean undercityFound = false;   /* v0.1.136 */

    static void tickTitles(MarshintineGameApp app, float dt) {
        titleAge += dt;
        if (app.activeRealmSeed != titleSeed) { titleSeed = app.activeRealmSeed; resetTitles(); }
        if (!GameOptions.wayfarerTitles) return;
        String[] t = placeTitle(app);
        if (t == null) return;
        if (!t[0].equals(pendingKey)) { pendingKey = t[0]; pendingFor = 0; }
        pendingFor += dt;
        // a new place shows after a moment there (no flicker along a border); the first one shows at once
        if (!pendingKey.equals(shownKey) && (pendingFor > 2.5 || shownKey.isEmpty())) {
            shownKey = pendingKey; title = t[1]; subtitle = t[2]; titleAge = 0;
        }
    }

    /** Resets the titles when a realm opens, so the first place is announced. */
    public static void resetTitles() { shownKey = ""; pendingKey = ""; titleAge = 99; }

    /** Title colours: the dark-purple panel (with its alpha), a near-black shadow, cream text and a lilac-cream subtitle. */
    public static final float[] PANEL = {0.13f, 0.07f, 0.19f, 0.58f}, SHADOW = {0.03f, 0.02f, 0.05f}, CREAM = {1.0f, 0.97f, 0.90f}, SUB = {0.93f, 0.89f, 0.97f};

    static float[] mix(float[] from, float[] to, float a) { return new float[]{from[0] + (to[0] - from[0]) * a, from[1] + (to[1] - from[1]) * a, from[2] + (to[2] - from[2]) * a}; }

    /** The backing panel {x0, y0, x1, y1} for a title and subtitle drawn at (w/2, y) (pure, for the tests). */
    public static float[] titlePanel(int w, int y, String title, String subtitle) {
        float tw = Math.max(title.length() * 6 * 3.0f, subtitle.length() * 6 * 1.3f);
        float bottom = subtitle.isEmpty() ? y + 18 + 12 : y + 30 + 8 + 12;
        return new float[]{w / 2f - tw / 2f - 22, y - 12, w / 2f + tw / 2f + 22, bottom};
    }

    static void renderTitle(BetaMenuSystem menu, int w, int h) {
        if (!GameOptions.wayfarerTitles || titleAge > TITLE_SECONDS || title.isEmpty()) return;
        float a = (float) Math.min(1.0, Math.min(titleAge / 0.8, (TITLE_SECONDS - titleAge) / 1.2));
        if (a <= 0.02f) return;
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glEnable(GL_TEXTURE_2D);
        int y = Math.max(40, h / 5);
        String t = title.toUpperCase(Locale.ROOT), s = subtitle.toUpperCase(Locale.ROOT);
        // visual polish: a soft translucent dark-purple panel behind bright cream text with a dark drop shadow
        float[] p = titlePanel(w, y, t, s);
        glDisable(GL_TEXTURE_2D);
        glColor4f(PANEL[0], PANEL[1], PANEL[2], PANEL[3] * a);
        glBegin(GL_QUADS); glVertex2f(p[0], p[1]); glVertex2f(p[2], p[1]); glVertex2f(p[2], p[3]); glVertex2f(p[0], p[3]); glEnd();
        glColor4f(0.62f, 0.45f, 0.78f, 0.35f * a);   // a faint lilac hairline along the top and bottom
        glBegin(GL_LINES); glVertex2f(p[0], p[1]); glVertex2f(p[2], p[1]); glVertex2f(p[0], p[3]); glVertex2f(p[2], p[3]); glEnd();
        float[] sh = mix(PANEL, SHADOW, a), tc = mix(PANEL, CREAM, a), sc = mix(PANEL, SUB, a);
        menu.drawCentered(w / 2 + 2, y + 2, t, 3.0f, sh[0], sh[1], sh[2]);
        menu.drawCentered(w / 2, y, t, 3.0f, tc[0], tc[1], tc[2]);
        if (!s.isEmpty()) {
            menu.drawCentered(w / 2 + 1, y + 31, s, 1.3f, sh[0], sh[1], sh[2]);
            menu.drawCentered(w / 2, y + 30, s, 1.3f, sc[0], sc[1], sc[2]);
        }
        glColor4f(1f, 1f, 1f, 1f);
    }

    // ==============================================================================================
    // Cairn Lift
    // ==============================================================================================

    public static final int LIFT_RANGE = 64;
    static boolean jumpWas, sneakWas;
    static float liftCooldown;

    /** Looks for the next lift above (dir 1) or below (dir -1) with two free cells over it; returns its y or Integer.MIN_VALUE. */
    public static int nextLift(MarshintineMistyVeil.Blocks w, int x, int y, int z, int dir) {
        for (int d = 2; d <= LIFT_RANGE; d++) {
            int yy = y + dir * d;
            if (yy < InfiniteChunkWorld.MIN_Y || yy >= InfiniteChunkWorld.MAX_Y - 2) break;
            if (w.id(x, yy, z) == STONE && w.meta(x, yy, z) == MarshintineBlockStates.STONE_LIFT
                    && !MarshintineBlockProps.hasCollision((byte) w.id(x, yy + 1, z)) && !MarshintineBlockProps.hasCollision((byte) w.id(x, yy + 2, z))) return yy;
        }
        return Integer.MIN_VALUE;
    }

    static void tickLift(MarshintineGameApp app, long window, float dt) {
        liftCooldown = Math.max(0f, liftCooldown - dt);
        boolean jump = GameOptions.isDown(window, GameOptions.Key.JUMP), sneak = GameOptions.isDown(window, GameOptions.Key.SNEAK);
        boolean jumpEdge = jump && !jumpWas, sneakEdge = sneak && !sneakWas;
        jumpWas = jump; sneakWas = sneak;
        if (!jumpEdge && !sneakEdge || liftCooldown > 0 || app.menu.screen != BetaMenuSystem.Screen.IN_GAME) return;
        int x = (int) Math.floor(app.px), y = (int) Math.floor(app.py - 0.05), z = (int) Math.floor(app.pz);
        MarshintineMistyVeil.Blocks w = view(app);
        if (w.id(x, y, z) != STONE || w.meta(x, y, z) != MarshintineBlockStates.STONE_LIFT) return;
        int to = nextLift(w, x, y, z, jumpEdge ? 1 : -1);
        if (to == Integer.MIN_VALUE) return;
        app.py = to + 1.0; app.vy = 0; liftCooldown = 0.45f;
        SoundEngine.playMachine("twinkle", 0);
    }

    static MarshintineMistyVeil.Blocks view(MarshintineGameApp app) {
        return new MarshintineMistyVeil.Blocks() {
            public int id(int x, int y, int z) { return app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
            public int meta(int x, int y, int z) { return app.chunkWorld.getMeta(x, y, z); }
        };
    }

    // ==============================================================================================
    // Highland Stew Pot
    // ==============================================================================================

    /** Each dish and the three things it needs. */
    public static final int[][] DISHES = {
        {CULLEN_SKINK, 46, 54, MILK},     // loch trout, tiny potato, milk
        {STOVIES, 183, 54, 235},          // raw beef, tiny potato, brown toadstool
        {SCOTCH_BROTH, 182, 155, 54},     // raw mutton, barley (wheat), tiny potato
        {CRANACHAN, 102, MILK, 155},      // sweet roseberries, milk, barley (wheat)
    };
    public static final float COOK_SECONDS = 8f;
    static final Map<Long, float[]> COOKING = new HashMap<>();   // key -> {seconds left, dish}

    static boolean heated(MarshintineMistyVeil.Blocks w, int x, int y, int z) { int b = w.id(x, y - 1, z); return b == CAMPFIRE || b == MAGMA; }

    /** The dish a held ingredient can make with what the player carries, or null (pure over the inventory arrays). */
    public static int[] dishFor(int held, int[] ids, int[] counts) {
        for (int[] d : DISHES) {
            boolean uses = false;
            for (int i = 1; i < d.length; i++) uses |= d[i] == held;
            if (!uses) continue;
            boolean all = true;
            for (int i = 1; i < d.length; i++) all &= count(ids, counts, d[i]) >= 1;
            if (all) return d;
        }
        return null;
    }

    /** The first dish that uses a held ingredient (to say what is missing), or null. */
    static int[] anyDishUsing(int held) { for (int[] d : DISHES) for (int i = 1; i < d.length; i++) if (d[i] == held) return d; return null; }

    static int count(int[] ids, int[] counts, int id) { int n = 0; for (int i = 0; i < ids.length; i++) if (ids[i] == id) n += counts[i]; return n; }

    static void take(int[] ids, int[] counts, int id) {
        for (int i = 0; i < ids.length; i++) if (ids[i] == id && counts[i] > 0) { if (--counts[i] == 0) ids[i] = 0; return; }
    }

    static String name(int id) { var d = MarshintineItemRegistry.get(id); return d == null ? "#" + id : d.displayName; }

    static boolean usePot(MarshintineGameApp app, int x, int y, int z) {
        MarshintineMistyVeil.Blocks w = view(app);
        long key = MarshintineAlchemy.key(x, y, z);
        float[] c = COOKING.get(key);
        if (c != null) { app.chat.addMessage("THE " + name((int) c[1]) + " IS STILL SIMMERING (" + (int) Math.ceil(c[0]) + "S)"); return true; }
        if (!heated(w, x, y, z)) { app.chat.addMessage("THE STEW POT IS COLD - SET IT OVER A CAMPFIRE OR MAGMA"); return true; }
        int held = app.menu.invIds[app.selectedSlot];
        int[] dish = dishFor(held, app.menu.invIds, app.menu.invCounts);
        if (dish == null) {
            int[] any = anyDishUsing(held);
            if (any == null) app.chat.addMessage("HOLD AN INGREDIENT: CULLEN SKINK, STOVIES, SCOTCH BROTH OR CRANACHAN");
            else app.chat.addMessage(name(any[0]) + " NEEDS " + name(any[1]) + ", " + name(any[2]) + " AND " + name(any[3]));
            return true;
        }
        for (int i = 1; i < dish.length; i++) {
            take(app.menu.invIds, app.menu.invCounts, dish[i]);
            if (dish[i] == MILK) app.menu.giveOrDrop(EMPTY_BUCKET, 1);
        }
        COOKING.put(key, new float[]{COOK_SECONDS, dish[0]});
        app.chat.addMessage("INTO THE POT IT GOES: " + name(dish[0]) + " WILL BE READY SOON");
        SoundEngine.playSplash();
        return true;
    }

    static void tickPots(MarshintineGameApp app, float dt) {
        if (COOKING.isEmpty()) return;
        MarshintineMistyVeil.Blocks w = view(app);
        for (Iterator<Map.Entry<Long, float[]>> it = COOKING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, float[]> e = it.next();
            int x = MarshintineMarshdust.ux(e.getKey()), y = MarshintineMarshdust.uy(e.getKey()), z = MarshintineMarshdust.uz(e.getKey());
            if (w.id(x, y, z) != STONE || w.meta(x, y, z) != MarshintineBlockStates.STONE_POT) { it.remove(); continue; }   // the pot is gone
            if (!heated(w, x, y, z)) continue;   // simmering pauses when the fire goes out
            e.getValue()[0] -= dt;
            if (e.getValue()[0] <= 0f) {
                app.drops.add(new MarshintineGameApp.ItemDrop((int) e.getValue()[1], x + 0.5, y + 1.1, z + 0.5));
                SoundEngine.playPop();
                it.remove();
            }
        }
    }

    // ==============================================================================================
    // Rich veins
    // ==============================================================================================

    public static boolean isOre(int id) { return id == 83 || id == 84 || id == 169 || id == MarshintineNewBlocks.MARSHDUST_ORE; }

    /** Whether the ore at this position is a rich vein (about one in nine; fixed by seed and position). */
    public static boolean richVein(long seed, int id, int x, int y, int z) {
        if (!isOre(id)) return false;
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33;
        return Math.floorMod(h, 9) == 0;
    }

    /** Three times the yield. */
    public static List<int[]> enrich(List<int[]> stacks) {
        List<int[]> out = new ArrayList<>();
        for (int[] s : stacks) out.add(new int[]{s[0], s[1] * 3});
        return out;
    }

    // ==============================================================================================
    // Wind Vane
    // ==============================================================================================

    /** Wind Vane output 0..15: height, weather (0 clear, 1 rain, 2 snow) and a gust (pure, for tests). */
    public static int windLevel(int y, int weather, long tick, int x, int z) {
        double base = 2 + (y - InfiniteChunkWorld.SEA_LEVEL) / 6.0;
        double wx = weather == 1 ? 3 : weather == 2 ? 2 : 0;
        double gust = 2.0 * Math.sin(tick * 0.013 + x * 0.7 + z * 0.3) + Math.sin(tick * 0.041 + z);
        return (int) Math.max(0, Math.min(15, Math.round(Math.max(0, Math.min(10, base)) + wx + gust)));
    }

    // ==============================================================================================
    // Snow drifts and frost
    // ==============================================================================================

    public static final int DRIFT = 1;   // state flag on snow (block 32) and sea ice (156) made by the weather
    static float driftTimer;

    /** Whether weather may lay drift snow on this top block (pure). */
    public static boolean driftsOn(int top) { return top == 1 || top == 2 || top == 3 || top == 5; }   // grass, soil, slate, leaves

    static void tickDrifts(MarshintineGameApp app, float dt, Random rng) {
        driftTimer -= dt;
        if (driftTimer > 0 || app.chunkWorld == null || (app.veil != null && app.veil.dimension != MarshintineMistyVeil.OVERWORLD)) return;
        driftTimer = 0.5f;
        boolean front = app.weather.current != WeatherSystem.Weather.CLEAR;
        for (int i = 0; i < 8; i++) {
            int x = (int) Math.floor(app.px) + rng.nextInt(49) - 24, z = (int) Math.floor(app.pz) + rng.nextInt(49) - 24;
            int y = app.chunkWorld.highestBlockIfLoaded(x, z);
            if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y - 1) continue;
            int top = app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF, meta = app.chunkWorld.getMeta(x, y, z);
            // Snow only settles where it is cold: the cold biomes or above the snow line (visual polish)
            boolean freezing = WeatherSystem.snowsAt(BiomeProvider.getBiomeAt(app.activeRealmSeed, x, z), y);
            int act = driftStep(top, meta, front && freezing, freezing, (app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF) == 0, rng.nextInt(12));
            switch (act) {
                case LAY -> app.chunkWorld.setBlock(x, y + 1, z, MarshintineNewBlocks.LILY_PAD, MarshintineBlockStates.snowLayerMeta(1));
                case DEEPEN -> app.chunkWorld.setBlock(x, y, z, MarshintineNewBlocks.LILY_PAD, MarshintineBlockStates.snowLayerMeta(MarshintineBlockStates.snowLayers(meta) + 1));
                case MELT -> {
                    int n = MarshintineBlockStates.snowLayers(meta);
                    app.chunkWorld.setBlock(x, y, z, n > 1 ? MarshintineNewBlocks.LILY_PAD : 0, n > 1 ? MarshintineBlockStates.snowLayerMeta(n - 1) : 0);
                }
                case OLD_DRIFT -> app.chunkWorld.setBlock(x, y, z, freezing ? MarshintineNewBlocks.LILY_PAD : 0, freezing ? MarshintineBlockStates.snowLayerMeta(2) : 0);
                case OLD_ICE -> app.chunkWorld.setBlock(x, y, z, 6, 0);
                default -> { }
            }
        }
    }

    public static final int NONE = 0, LAY = 1, DEEPEN = 2, MELT = 3, OLD_DRIFT = 4, OLD_ICE = 5;

    /**
     * What the weather does to one column (pure, for the tests): snowing lays a 2/16 snow carpet on grass, soil, slate or
     * leaves and slowly deepens it to 8/16; in non-freezing air the carpet melts a layer at a time. Full snow cubes and
     * sea-ice sheets that older versions dropped from the sky turn back into a carpet (in the cold) or melt (elsewhere).
     */
    public static int driftStep(int top, int meta, boolean snowingHere, boolean freezing, boolean airAbove, int roll) {
        if (top == 32 && meta == DRIFT) return OLD_DRIFT;
        if (top == 156 && meta == DRIFT) return OLD_ICE;
        boolean layer = MarshintineBlockStates.isSnowLayer(top, meta);
        if (snowingHere) {
            if (layer) return MarshintineBlockStates.snowLayers(meta) < 4 && roll == 0 ? DEEPEN : NONE;
            return driftsOn(top) && airAbove && roll < 4 ? LAY : NONE;
        }
        if (layer && !freezing && roll < 4) return MELT;
        return NONE;
    }

    /** Still, open water: a source with water on all four sides and below. */
    static boolean stillOpenWater(MarshintineGameApp app, int x, int y, int z) {
        if (app.chunkWorld.getFluidLevel(x, y, z) != MarshintineFluidEngine.SOURCE) return false;
        int[][] n = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
        for (int[] d : n) if ((app.chunkWorld.getBlockIfLoaded(x + d[0], y + d[1], z + d[2]) & 0xFF) != 6) return false;
        return true;
    }

    // ==============================================================================================
    // Hooks
    // ==============================================================================================

    static final Random RNG = new Random();

    public static void tick(MarshintineGameApp app, long window, float dt) {
        if (app.menu == null || app.chunkWorld == null) return;
        tickTitles(app, dt);
        tickLift(app, window, dt);
        tickPots(app, dt);
        if (GameOptions.snowDrifts) tickDrifts(app, dt, RNG);
    }

    /** Right-click on a Baa block; true when handled. */
    public static boolean rightClick(MarshintineGameApp app) {
        int[] t = app.targetBlock;
        if (t == null) return false;
        int id = app.chunkWorld.getBlockIfLoaded(t[0], t[1], t[2]) & 0xFF;
        if (id == STONE && app.chunkWorld.getMeta(t[0], t[1], t[2]) == MarshintineBlockStates.STONE_POT) { app.swingTimer = 1f; return usePot(app, t[0], t[1], t[2]); }
        if (id == STONE && app.chunkWorld.getMeta(t[0], t[1], t[2]) == MarshintineBlockStates.STONE_LIFT) {
            app.chat.addMessage("CAIRN LIFT: STAND ON IT AND JUMP TO RISE, SNEAK TO SINK (UP TO 64 BLOCKS)"); return true;
        }
        return false;
    }

    public static void renderHud(MarshintineGameApp app, BetaMenuSystem menu, int w, int h) {
        if (!MarshintineShowcase.CLEAN) renderTitle(menu, w, h);   /* v0.1.163 clean showcase shots */
        int[] t = app.targetBlock;
        if (t != null && app.chunkWorld != null) {
            int id = app.chunkWorld.getBlockIfLoaded(t[0], t[1], t[2]) & 0xFF;
            if (richVein(app.activeRealmSeed, id, t[0], t[1], t[2])) menu.drawCentered(w / 2, h / 2 + 30, "RICH VEIN (TRIPLE YIELD)", 1.2f, 1f, 0.86f, 0.45f);
        }
    }
}
