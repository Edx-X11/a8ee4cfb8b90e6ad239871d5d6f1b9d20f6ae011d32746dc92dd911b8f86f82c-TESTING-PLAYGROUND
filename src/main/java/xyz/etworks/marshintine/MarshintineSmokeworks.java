package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Alpha v0.1.177 Smokehouse and Bloomery: two slow Highland workshops that need no screen.
 *
 * <p><b>The Smokehouse</b> takes up to 16 pieces of one kind of raw meat or fish and a smouldering fuel (peat best,
 * then charcoal, logs and planks). It smokes them in 60 seconds of burning into food that keeps you full far longer
 * than a roast (more saturation). Herring comes out as Kippers and Voidling Eel as Smoked Eel.</p>
 *
 * <p><b>The Bloomery</b> is a clay furnace that burns only charcoal. Four lumps of Bog Iron (dug out of peat) make one
 * Iron Bloom in 40 seconds of burning; a Rose Kiln reheats the bloom into a Cobalt Ingot, so iron-tier metal can be
 * won from the bogs without going deep.</p>
 *
 * <p>Use one with what it wants in hand to load it; with anything else to take out what is ready (or hear how it is
 * getting on). Each keeps working while you are away as long as its land is loaded, keyed by its place like
 * containers and saved in data/smokeworks.txt. A broken one spills everything it holds.</p>
 */
public final class MarshintineSmokeworks {
    private MarshintineSmokeworks() { }

    // ---- ids (append-only) ---------------------------------------------------------------------------------------------
    public static final int SMOKEHOUSE = 910, BLOOMERY = 911;
    public static final int BOG_IRON = 912, IRON_BLOOM = 913;
    public static final int SMOKED_MUTTON = 914, SMOKED_BEEF = 915, SMOKED_VENISON = 916, SMOKED_POULTRY = 917,
            SMOKED_SALMON = 918, SMOKED_FISH = 919;
    public static final int FIRST = 910, LAST = 919, FIRST_ITEM = 912;

    /** Terrain extension tiles (after Glassworks II's 326). */
    public static final int T_SMOKE_TOP = 327, T_SMOKE_SIDE = 328, T_SMOKE_BOTTOM = 329, T_BLOOM_TOP = 330, T_BLOOM_SIDE = 331,
            T_BLOOM_BOTTOM = 332, TILE_FIRST = 327, TILE_LAST = 332;

    static final int PLANKS = 10, LOG = 4, CHARCOAL = 27, PEAT = 232, BRICKS = 195, COBALT = 85;
    static final int RAW_MUTTON = 182, RAW_BEEF = 183, RAW_POULTRY = 190, RAW_VENISON = 219, TROUT = 46, SALMON = 600, PIKE = 602,
            CHAR = 604, HERRING = 606, KIPPER = 607, MACKEREL = 608, SKYFIN = 612, CLOUD_CARP = 614, GLOOMFISH = 616, EEL = 618,
            SMOKED_EEL = 619, MISTFISH = 620;

    public static final int CAPACITY = 16, BLOOM_ORE = 4;
    public static final float SMOKE_SECONDS = 60f, BLOOM_SECONDS = 40f, MAX_FUEL = 1800f;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }

    /** Block state (v0.1.177 models): the way the front looks in bits 0..1 (as a kiln's mouth), working in bit 2. */
    public static final int LIT = 4;
    public static int facing(int meta) { return meta & 3; }
    public static boolean lit(int meta) { return (meta & LIT) != 0; }
    /** Highland Bricks: a solid block with no states of its own, so the workshop's state is free for its facing. */
    public static final int CARRIER = 195;
    public static boolean isWorkshop(int flat) { return flat == SMOKEHOUSE || flat == BLOOMERY; }

    /** What the Smokehouse makes of a raw food, or 0 when it can't be smoked. */
    public static int smoked(int raw) {
        return switch (raw) {
            case RAW_MUTTON -> SMOKED_MUTTON;
            case RAW_BEEF -> SMOKED_BEEF;
            case RAW_VENISON -> SMOKED_VENISON;
            case RAW_POULTRY -> SMOKED_POULTRY;
            case SALMON -> SMOKED_SALMON;
            case HERRING -> KIPPER;
            case EEL -> SMOKED_EEL;
            case TROUT, PIKE, CHAR, MACKEREL, SKYFIN, CLOUD_CARP, GLOOMFISH, MISTFISH -> SMOKED_FISH;
            default -> 0;
        };
    }

    /** Seconds of smoulder a fuel gives the Smokehouse (peat burns low and long: the peat reek). */
    public static float smokeFuel(int id) {
        if (id == MarshintineIndustry.DRIED_PEAT) return 150f;   /* v0.1.271 a dried turf: two smoulder longer than the block they came from */
        return switch (id) { case PEAT -> 240f; case CHARCOAL -> 90f; case LOG -> 60f; case PLANKS -> 15f; default -> 0f; };
    }
    /** Seconds of fire a fuel gives the Bloomery: charcoal only. */
    public static float bloomFuel(int id) { return id == CHARCOAL ? 30f : 0f; }

    /** {id, hunger, saturation x100} rows for {@link MarshintineFood}: smoked food keeps you full longest. */
    public static final int[][] FOOD = {
            {SMOKED_MUTTON, 7, 110}, {SMOKED_BEEF, 9, 110}, {SMOKED_VENISON, 9, 120}, {SMOKED_POULTRY, 7, 100},
            {SMOKED_SALMON, 8, 110}, {SMOKED_FISH, 7, 100},
    };

    // ---- registration ---------------------------------------------------------------------------------------------------
    static void register() {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(SMOKEHOUSE, "smokehouse", "SMOKEHOUSE", CARRIER, T_SMOKE_TOP, T_SMOKE_SIDE, T_SMOKE_BOTTOM,
                "Craft: eight Timber Planks round a Peat. Use it with raw meat or fish to hang up to 16 of one kind, and with peat, charcoal, logs or planks to keep it smouldering. Smoked food keeps you full far longer than a roast",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BLOOMERY, "bloomery", "BLOOMERY", CARRIER, T_BLOOM_TOP, T_BLOOM_SIDE, T_BLOOM_BOTTOM,
                "Craft: eight Highland Bricks round a Charcoal. A clay furnace: load it with Bog Iron and feed it charcoal; four lumps make an Iron Bloom",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
    }

    /** Crafting: the two workshops. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3) return null;
        for (int i = 0; i < 9; i++) if (i != 4 && p[i] != p[0]) return null;
        if (p[0] == PLANKS && p[4] == PEAT) return new int[]{SMOKEHOUSE, 1};
        if (p[0] == BRICKS && p[4] == CHARCOAL) return new int[]{BLOOMERY, 1};
        return null;
    }

    // ---- one workshop ---------------------------------------------------------------------------------------------------
    /** One workshop's load: what is in it (kind and count), what is ready (out and count), its fuel and progress. */
    public static final class Box {
        public int kind, in, out, outCount;
        public float fuel, cook;
        boolean empty() { return in <= 0 && outCount <= 0 && fuel <= 0f; }
    }

    static final Map<String, Box> BOXES = new LinkedHashMap<>();
    static Path file;

    public static Box box(String key) { return BOXES.computeIfAbsent(key, k -> new Box()); }
    public static Box peek(String key) { return BOXES.get(key); }

    /** True while a workshop is burning and has work to do (it smokes, it glows). */
    public static boolean working(int flat, Box b) {
        if (b == null || b.fuel <= 0f) return false;
        if (flat == SMOKEHOUSE) return b.in > 0;
        return b.in >= BLOOM_ORE && b.outCount < CAPACITY;
    }

    /** Advances one workshop by dt seconds. */
    public static void step(int flat, Box b, float dt) {
        if (!working(flat, b)) { if (flat == SMOKEHOUSE && b.in <= 0) b.cook = 0f; return; }
        float need = (flat == SMOKEHOUSE ? SMOKE_SECONDS : BLOOM_SECONDS) - b.cook;
        float use = Math.min(Math.min(dt, b.fuel), Math.max(0f, need));   /* burns only what the work needs */
        b.fuel -= use;
        b.cook += use;
        if (flat == SMOKEHOUSE) {
            if (b.cook >= SMOKE_SECONDS) {
                b.out = smoked(b.kind); b.outCount += b.in; b.in = 0; b.kind = 0; b.cook = 0f;
            }
        } else if (b.cook >= BLOOM_SECONDS) {
            b.in -= BLOOM_ORE; b.out = IRON_BLOOM; b.outCount++; b.cook = 0f;
            if (b.in <= 0) { b.in = 0; b.kind = 0; }
        }
    }

    /** What a use of a workshop can do to the player: their held stack, giving items, a message. */
    public interface Hand { int held(); int heldCount(); void take(int n); void give(int id, int n); void say(String s); }

    /** Uses a workshop with whatever is in hand. Always handles the click. */
    public static void use(int flat, String key, Hand h) {
        Box b = box(key);
        int held = h.heldCount() > 0 ? h.held() : 0;
        String name = flat == SMOKEHOUSE ? "SMOKEHOUSE" : "BLOOMERY";
        if (flat == SMOKEHOUSE && held != 0 && smoked(held) != 0) {
            if (b.outCount > 0 && b.out != smoked(held)) { h.say("TAKE THE " + itemName(b.out) + " OUT OF THE SMOKEHOUSE FIRST"); return; }
            if (b.in > 0 && b.kind != held) { h.say("THE SMOKEHOUSE IS SMOKING " + itemName(b.kind) + ": ONE KIND AT A TIME"); return; }
            int n = Math.min(h.heldCount(), CAPACITY - b.in);
            if (n <= 0) { h.say("THE SMOKEHOUSE IS FULL (" + CAPACITY + ")"); return; }
            b.kind = held; b.in += n; h.take(n);
            h.say("HUNG " + n + " " + itemName(held) + " IN THE SMOKEHOUSE" + (b.fuel <= 0f ? ". IT NEEDS PEAT, CHARCOAL OR WOOD TO SMOULDER" : ""));
            return;
        }
        if (flat == BLOOMERY && held == BOG_IRON) {
            int n = Math.min(h.heldCount(), CAPACITY - b.in);
            if (n <= 0) { h.say("THE BLOOMERY IS FULL (" + CAPACITY + " BOG IRON)"); return; }
            b.kind = BOG_IRON; b.in += n; h.take(n);
            h.say("LOADED " + n + " BOG IRON" + (b.in < BLOOM_ORE ? ": FOUR MAKE A BLOOM" : "") + (b.fuel <= 0f ? ". IT BURNS ONLY CHARCOAL" : ""));
            return;
        }
        float fuel = held == 0 ? 0f : flat == SMOKEHOUSE ? smokeFuel(held) : bloomFuel(held);
        if (fuel > 0f) {
            if (b.fuel + fuel > MAX_FUEL) { h.say("THE " + name + " HAS FUEL ENOUGH FOR NOW"); return; }
            b.fuel += fuel; h.take(1);
            h.say("THE " + name + " " + (flat == SMOKEHOUSE ? "SMOULDERS" : "BURNS") + " FOR " + time(b.fuel));
            return;
        }
        if (flat == BLOOMERY && held == PEAT) { h.say("PEAT BURNS TOO COOL TO WIN IRON: A BLOOMERY NEEDS CHARCOAL"); return; }
        if (b.outCount > 0) {
            h.give(b.out, b.outCount);
            h.say("TOOK " + b.outCount + " " + itemName(b.out));
            b.outCount = 0; b.out = 0;
            return;
        }
        h.say(status(flat, b));
    }

    /** How a workshop is getting on, in a line. */
    public static String status(int flat, Box b) {
        String fuel = b.fuel > 0f ? (flat == SMOKEHOUSE ? "SMOULDERING FOR " : "BURNING FOR ") + time(b.fuel) : "NO FUEL";
        if (flat == SMOKEHOUSE) {
            if (b.in <= 0) return "THE SMOKEHOUSE IS EMPTY (" + fuel + "). HANG RAW MEAT OR FISH IN IT";
            return "SMOKING " + b.in + " " + itemName(b.kind) + ": " + Math.round(100f * b.cook / SMOKE_SECONDS) + "% (" + fuel + ")";
        }
        if (b.in < BLOOM_ORE) return "THE BLOOMERY HOLDS " + b.in + " BOG IRON: FOUR MAKE A BLOOM (" + fuel + ")";
        if (b.outCount >= CAPACITY) return "THE BLOOMERY IS FULL OF BLOOMS: TAKE THEM OUT";
        return "WINNING A BLOOM FROM " + b.in + " BOG IRON: " + Math.round(100f * b.cook / BLOOM_SECONDS) + "% (" + fuel + ")";
    }

    static String time(float s) { int t = Math.round(s); return t >= 60 ? (t / 60) + " MIN " + (t % 60) + " S" : t + " S"; }
    static String itemName(int id) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); return d == null ? "?" : d.displayName; }

    // ---- every frame ----------------------------------------------------------------------------------------------------
    /** The world as the workshops see it. */
    public interface World {
        int flat(int x, int y, int z); boolean loaded(int x, int z);
        default int meta(int x, int y, int z) { return 0; }
        default void setMeta(int x, int y, int z, int m) { }
    }

    /** Works every workshop of this world whose land is loaded; forgets the ones that are gone. */
    public static void tick(World w, float dt) {
        for (Iterator<Map.Entry<String, Box>> it = BOXES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Box> e = it.next();
            if (MarshintineStorage.keyDimension(e.getKey()) != MarshintineStorage.dimension) continue;
            int[] p = MarshintineMasonry.pos(e.getKey());
            if (p == null || !w.loaded(p[0], p[2])) continue;
            int f = w.flat(p[0], p[1], p[2]);
            if (!isWorkshop(f)) { it.remove(); continue; }
            step(f, e.getValue(), dt);
            boolean on = working(f, e.getValue());
            int m = w.meta(p[0], p[1], p[2]);
            if (on != lit(m)) w.setMeta(p[0], p[1], p[2], on ? m | LIT : m & ~LIT);   /* the model glows while it works */
        }
    }

    /** Smoke from working smokehouses; flame, sparks and smoke from working bloomeries near the player. */
    public static void breathe(World w, double px, double py, double pz, float dt, long seed) {
        for (Map.Entry<String, Box> e : BOXES.entrySet()) {
            if (MarshintineStorage.keyDimension(e.getKey()) != MarshintineStorage.dimension) continue;
            int[] p = MarshintineMasonry.pos(e.getKey());
            if (p == null) continue;
            double dx = p[0] + 0.5 - px, dy = p[1] + 0.5 - py, dz = p[2] + 0.5 - pz;
            if (dx * dx + dy * dy + dz * dz > 48 * 48 || !w.loaded(p[0], p[2])) continue;
            int f = w.flat(p[0], p[1], p[2]);
            if (!isWorkshop(f) || !working(f, e.getValue())) continue;
            double ox = (MarshintineKilns.rnd(seed++) - 0.5) * 0.6, oz = (MarshintineKilns.rnd(seed++) - 0.5) * 0.6;
            if (f == SMOKEHOUSE) {
                if (MarshintineKilns.rnd(seed++) < dt * 9) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SMOKE.ordinal(), p[0] + 0.5 + ox, p[1] + 1.02, p[2] + 0.5 + oz, 0, 0.35, 0, 0x6E6862, 1.3f, 3.6f);
                if (MarshintineKilns.rnd(seed++) < dt * 3) {   /* a wisp seeping out between the boards */
                    int side = (int) (MarshintineKilns.rnd(seed++) * 4);
                    double sx = side == 0 ? -0.02 : side == 1 ? 1.02 : 0.5 + ox, sz = side == 2 ? -0.02 : side == 3 ? 1.02 : 0.5 + oz;
                    MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SMOKE.ordinal(), p[0] + sx, p[1] + 0.72, p[2] + sz, 0, 0.18, 0, 0x857F78, 0.7f, 2.4f);
                }
            } else {
                if (MarshintineKilns.rnd(seed++) < dt * 10) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.FLAME.ordinal(), p[0] + 0.5 + ox * 0.5, p[1] + 1.0, p[2] + 0.5 + oz * 0.5, 0, 0.08, 0, 0xFF8A30, 1.0f, 0.6f);
                if (MarshintineKilns.rnd(seed++) < dt * 6) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SPARK.ordinal(), p[0] + 0.5, p[1] + 1.05, p[2] + 0.5, ox * 2, 1.2, oz * 2, 0xFFC060, 0.4f, 0.5f);
                if (MarshintineKilns.rnd(seed++) < dt * 5) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SMOKE.ordinal(), p[0] + 0.5 + ox, p[1] + 1.1, p[2] + 0.5 + oz, 0, 0.5, 0, 0x5E5A56, 1.1f, 2.8f);
            }
        }
    }

    /** What a broken workshop spills: {id, count} pairs (its box is forgotten). Empty when nothing was there. */
    public static List<int[]> broken(String key) {
        Box b = BOXES.remove(key);
        List<int[]> out = new ArrayList<>();
        if (b == null) return out;
        if (b.in > 0 && b.kind != 0) out.add(new int[]{b.kind, b.in});
        if (b.outCount > 0 && b.out != 0) out.add(new int[]{b.out, b.outCount});
        return out;
    }

    // ---- the realm's workshops ------------------------------------------------------------------------------------------
    public static void open(Path realmFolder) {
        BOXES.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("smokeworks.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 7) continue;
                try {
                    Box b = new Box();
                    b.kind = Integer.parseInt(p[1]); b.in = clamp(Integer.parseInt(p[2]));
                    b.out = Integer.parseInt(p[3]); b.outCount = clamp(Integer.parseInt(p[4]));
                    float fu = Float.parseFloat(p[5]), co = Float.parseFloat(p[6]);
                    b.fuel = Float.isFinite(fu) ? Math.max(0f, Math.min(MAX_FUEL, fu)) : 0f;
                    b.cook = Float.isFinite(co) ? Math.max(0f, Math.min(SMOKE_SECONDS, co)) : 0f;
                    if (MarshintineItemRegistry.get(b.kind) == null) { b.kind = 0; b.in = 0; }
                    if (MarshintineItemRegistry.get(b.out) == null) { b.out = 0; b.outCount = 0; }
                    if (b.in == 0) b.kind = 0;
                    if (b.outCount == 0) b.out = 0;
                    BOXES.put(p[0], b);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[SMOKEWORKS] " + e); }
    }
    static int clamp(int n) { return Math.max(0, Math.min(CAPACITY, n)); }

    public static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Box> e : BOXES.entrySet()) {
            Box b = e.getValue();
            if (b.empty()) continue;
            lines.add(e.getKey() + " " + b.kind + " " + b.in + " " + b.out + " " + b.outCount + " " + b.fuel + " " + b.cook);
        }
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[SMOKEWORKS] " + ex); }
    }

    // ---- pictures (drawn at the atlas's own resolution by MarshintineSmokeworksArt) ----------------------------------
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) {
            int[] at = MarshintineAtlasExt.tile(t);
            MarshintineSmokeworksArt.put(sheet, w, at[0] * cell, at[1] * cell, cell, MarshintineSmokeworksArt.face(t, cell));
        }
    }

    /** The items' pictures at full size, over the small ones (called after the item sheet is extended). */
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int id = FIRST; id <= LAST; id++) {
            int[] s = MarshintineAtlasMap.itemSlot(id);
            MarshintineSmokeworksArt.put(sheet, w, s[0] * cell, s[1] * cell, cell, MarshintineSmokeworksArt.icon(id, cell));
        }
    }

    /** A face at 16 x 16 (averaged down from the full picture). */
    public static int[] face16(int tile) { return MarshintineSmokeworksArt.down16(MarshintineSmokeworksArt.face(tile, 64), 64); }

    /** An item picture at 16 x 16. */
    public static int[] icon16(int id) { return MarshintineSmokeworksArt.down16(MarshintineSmokeworksArt.icon(id, 64), 64); }
}
