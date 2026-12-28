package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Alpha v0.1.178 Highland Woods: three native trees of the Highlands, each with its log, planks, leaves and sapling.
 *
 * <ul>
 * <li><b>Scots Pine</b>: tall and bare-trunked, its crown a flat, ragged umbrella of blue-green needles high up, its bark
 *     flaking orange towards the top. The old Caledonian pinewoods: Old Growth and Snowy Woodland, Windswept Crags.</li>
 * <li><b>Rowan</b>: a small tree with silvery bark, feathery leaves and scarlet berries. The tree of the hills and glens:
 *     birch glades, meadows, crags.</li>
 * <li><b>Alder</b>: a waterside tree; its wood turns orange when cut. Along burns and lochs, and in bogs and tanglewood.</li>
 * </ul>
 *
 * <p>Logs lie along the face they're placed on (their state holds the axis, as the timber log's does) and carry the
 * timber log as their block, so leaves stay on while a log is near, axes cut them and kilns burn them. Leaves carry the
 * valley leaves and fall the same way, dropping their own saplings (and rowan berries). Saplings grow into their tree.
 * Planks of any of them work wherever Timber Planks do; logs wherever a Timber Log does. New realms (generation 174)
 * grow them in the woods; older realms are not changed.</p>
 */
public final class MarshintineWoods {
    private MarshintineWoods() { }

    public static final int GEN_VERSION = 174;
    public static final int PINE = 0, ROWAN = 1, ALDER = 2, SPECIES = 3;
    /** Per species: log, planks, leaves, sapling (append-only ids). */
    public static final int FIRST = 920, LAST = 933;
    public static final int PINE_LOG = 920, PINE_PLANKS = 921, PINE_NEEDLES = 922, PINE_SAPLING = 923,
            ROWAN_LOG = 924, ROWAN_PLANKS = 925, ROWAN_LEAVES = 926, ROWAN_SAPLING = 927,
            ALDER_LOG = 928, ALDER_PLANKS = 929, ALDER_LEAVES = 930, ALDER_SAPLING = 931, ROWAN_BERRIES = 932,
            /** An old fallen pine grown over with stone and lichen in the ancient woods. */
            STONECRUST_LOG = 933;
    /** Terrain tiles: per species end, bark, bark turned, planks, leaves, sapling (after the smokeworks' 332). */
    public static final int TILE_FIRST = 333, TILE_LAST = 353, T_CRUST_END = 351, T_CRUST_BARK = 352, T_CRUST_TURNED = 353;
    public static int tile(int sp, int kind) { return TILE_FIRST + sp * 6 + kind; }

    static final int LOG = 4, LEAVES = 5, PLANKS = 10, SAPLING = 23, STICK = 12, AIR = 0, GRASS = 1, DIRT = 2;
    static final String[] KEY = {"scots_pine", "rowan", "alder"}, NAME = {"SCOTS PINE", "ROWAN", "ALDER"};

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    static boolean tree(int id) { return id >= FIRST && id <= ALDER_SAPLING; }
    public static int species(int id) { return tree(id) ? (id - FIRST) / 4 : -1; }
    static int part(int id) { return (id - FIRST) % 4; }
    public static boolean isLog(int id) { return tree(id) && part(id) == 0; }
    public static boolean isPlanks(int id) { return tree(id) && part(id) == 1; }
    public static boolean isLeaves(int id) { return tree(id) && part(id) == 2; }
    public static boolean isSapling(int id) { return tree(id) && part(id) == 3; }
    public static int log(int sp) { return FIRST + sp * 4; }
    public static int planks(int sp) { return FIRST + sp * 4 + 1; }
    public static int leaves(int sp) { return FIRST + sp * 4 + 2; }
    public static int sapling(int sp) { return FIRST + sp * 4 + 3; }

    // ---- registration -------------------------------------------------------------------------------------------------
    static final String[] LOG_ABOUT = {
            "The old Caledonian pinewoods. Tall and bare below, its bark flaking orange towards the crown. Lies along the face you place it on. Craft: -> 4 Scots Pine Planks",
            "Rowan trees of the glens and crags: smooth silvery bark. Lies along the face you place it on. Craft: -> 4 Rowan Planks",
            "Alders by the burns and lochs. Cut, the pale wood turns orange. Lies along the face you place it on. Craft: -> 4 Alder Planks"};
    static final String[] LEAF_ABOUT = {
            "Blue-green needles in tufts, with the odd cone. Drop Scots Pine saplings and sticks; shears keep the needles",
            "Feathery leaves hung with scarlet berries. Drop Rowan saplings and Rowan Berries; shears keep the leaves",
            "Round, dark leaves notched at the tip, with little cones. Drop Alder saplings and sticks; shears keep the leaves"};

    static void register() {
        for (int sp = 0; sp < SPECIES; sp++) {
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(log(sp), KEY[sp] + "_log", NAME[sp] + " LOG", LOG, tile(sp, 0), tile(sp, 1), tile(sp, 2),
                    LOG_ABOUT[sp], MarshintineFlatBlocks.SHAPE_LOG, false, LOG, LOG, 0));
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(planks(sp), KEY[sp] + "_planks", NAME[sp] + " PLANKS", PLANKS, tile(sp, 3), tile(sp, 3), tile(sp, 3),
                    "Craft: one " + cap(NAME[sp]) + " Log makes four. Works like Timber Planks in every recipe", MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(leaves(sp), sp == PINE ? "scots_pine_needles" : KEY[sp] + "_leaves", sp == PINE ? "SCOTS PINE NEEDLES" : NAME[sp] + " LEAVES", LEAVES,
                    tile(sp, 4), tile(sp, 4), tile(sp, 4), LEAF_ABOUT[sp], MarshintineFlatBlocks.SHAPE_CUBE, false, LEAVES, LEAVES, MarshintineFlatBlocks.FLAG_OWN_COLOUR));
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(sapling(sp), KEY[sp] + "_sapling", NAME[sp] + " SAPLING", SAPLING, tile(sp, 5), tile(sp, 5), tile(sp, 5),
                    "Plant it on grass or dirt and it grows into a " + cap(NAME[sp]) + (sp == ALDER ? ", best near water" : ""), MarshintineFlatBlocks.SHAPE_SPRITE, false, SAPLING, SAPLING, 0));
        }
    }
    static void registerStonecrust() {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(STONECRUST_LOG, "stonecrust_log", "STONECRUST LOG", LOG, T_CRUST_END, T_CRUST_BARK, T_CRUST_TURNED,
                "Old pines fallen in the ancient woods, so long ago that stone and lichen have grown over them. Craft: a Scots Pine Log and Mossy Cobblestone side by side. Lies along the face you place it on",
                MarshintineFlatBlocks.SHAPE_LOG, false, MarshintineStates114.STONE_HOST, MarshintineStates114.STONE_HOST, 0));
    }
    static String cap(String s) { StringBuilder b = new StringBuilder(); for (String w : s.toLowerCase().split(" ")) { if (b.length() > 0) b.append(' '); b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)); } return b.toString(); }

    // ---- crafting -------------------------------------------------------------------------------------------------------
    /** A species log makes four of its planks. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 1 && w == 1 && isLog(p[0])) return new int[]{planks(species(p[0])), 4};
        if (h == 1 && w == 2 && ((p[0] == PINE_LOG && p[1] == 172) || (p[0] == 172 && p[1] == PINE_LOG))) return new int[]{STONECRUST_LOG, 1};
        return null;
    }
    /** Lets the woods' planks and logs stand in for Timber Planks and Timber Logs in every other recipe. */
    public static void asTimber(int[] p) {
        for (int i = 0; i < p.length; i++) { if (isPlanks(p[i])) p[i] = PLANKS; else if (isLog(p[i])) p[i] = LOG; }
    }
    /** Kiln fuel, in seconds (as Timber Logs and Planks burn). */
    public static float fuelSeconds(int id) { return isLog(id) || isPlanks(id) ? 4.5f : isSapling(id) ? 1.5f : 0f; }

    // ---- leaves -----------------------------------------------------------------------------------------------------------
    /** What a fallen or broken leaf block of a species drops: {id, count} pairs (often none). */
    public static List<int[]> leafDrops(int leaf, Random r) {
        List<int[]> out = new ArrayList<>();
        int sp = species(leaf);
        if (sp < 0) return out;
        if (r.nextInt(20) == 0) out.add(new int[]{sapling(sp), 1});
        if (sp == ROWAN) { if (r.nextInt(6) == 0) out.add(new int[]{ROWAN_BERRIES, 1 + r.nextInt(2)}); }
        else if (r.nextInt(sp == PINE ? 30 : 25) == 0) out.add(new int[]{STICK, 1});
        return out;
    }

    // ---- trees ------------------------------------------------------------------------------------------------------------
    /** Where a tree is built: a chunk during generation, or the world when a sapling grows. */
    public interface Put { int get(int x, int y, int z); void set(int x, int y, int z, int id, int meta); }

    static void log(Put p, int sp, int x, int y, int z, int axis) { int id = p.get(x, y, z); if (id == AIR || id == LEAVES || id == SAPLING || isLeaves(id) || isSapling(id)) p.set(x, y, z, log(sp), axis); }
    static void leaf(Put p, int sp, int x, int y, int z) { if (p.get(x, y, z) == AIR) p.set(x, y, z, leaves(sp), 0); }

    /** Builds a tree of a species with its foot at (x, y, z) (the first log). */
    public static void build(Put p, int sp, int x, int y, int z, Random r) {
        switch (sp) {
            case PINE -> pine(p, x, y, z, r);
            case ROWAN -> rowan(p, x, y, z, r);
            default -> alder(p, x, y, z, r);
        }
    }

    /** Scots pine: a tall bare trunk, a few short branches with tufts, and a flat ragged crown on top. */
    static void pine(Put p, int x, int y, int z, Random r) {
        int h = 9 + r.nextInt(5);
        for (int k = 0; k < h; k++) log(p, PINE, x, y + k, z, 0);
        int top = y + h;
        // the crown: two or three uneven layers, widest in the middle, flat on top
        for (int ly = -2; ly <= 1; ly++) {
            int rad = ly == 1 ? 1 : ly == -2 ? 2 : 3;
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.hypot(dx, dz) + r.nextDouble() * 0.9;
                if (d > rad + 0.3) continue;
                leaf(p, PINE, x + dx, top + ly, z + dz);
            }
        }
        leaf(p, PINE, x, top, z);
        // side branches lower down, each ending in a tuft
        int branches = 1 + r.nextInt(3);
        for (int b = 0; b < branches; b++) {
            int by = top - 3 - r.nextInt(4), dir = r.nextInt(4), len = 1 + r.nextInt(2);
            int ddx = dir == 0 ? 1 : dir == 1 ? -1 : 0, ddz = dir == 2 ? 1 : dir == 3 ? -1 : 0;
            int axis = ddx != 0 ? MarshintineStates114.LOG_AXIS_X : MarshintineStates114.LOG_AXIS_Z;
            for (int k = 1; k <= len; k++) log(p, PINE, x + ddx * k, by, z + ddz * k, axis);
            int ex = x + ddx * (len + 1), ez = z + ddz * (len + 1);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (Math.abs(dx) + Math.abs(dz) < 2 || r.nextBoolean()) leaf(p, PINE, ex + dx, by, ez + dz);
            leaf(p, PINE, ex, by + 1, ez);
        }
    }

    /** Rowan: a short trunk and a rounded crown. */
    static void rowan(Put p, int x, int y, int z, Random r) {
        int h = 4 + r.nextInt(3);
        for (int k = 0; k < h; k++) log(p, ROWAN, x, y + k, z, 0);
        int top = y + h;
        for (int ly = -2; ly <= 1; ly++) {
            int rad = ly == 1 ? 1 : 2;
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (Math.abs(dx) == rad && Math.abs(dz) == rad && r.nextInt(3) != 0) continue;
                leaf(p, ROWAN, x + dx, top + ly, z + dz);
            }
        }
        leaf(p, ROWAN, x, top, z);
    }

    /** Alder: a straight trunk (sometimes a second stem) and a narrow, oval crown down most of its height. */
    static void alder(Put p, int x, int y, int z, Random r) {
        int h = 6 + r.nextInt(3);
        for (int k = 0; k < h; k++) log(p, ALDER, x, y + k, z, 0);
        if (r.nextInt(3) == 0) {   // a second stem from the same stool
            int dx = r.nextBoolean() ? 1 : -1, h2 = h - 2;
            if (p.get(x + dx, y - 1, z) != AIR) for (int k = 0; k < h2; k++) log(p, ALDER, x + dx, y + k, z, 0);
        }
        int top = y + h;
        for (int ly = -4; ly <= 1; ly++) {
            int rad = ly == 1 || ly == -4 ? 1 : 2;
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (Math.abs(dx) == rad && Math.abs(dz) == rad) continue;
                if (rad == 2 && (Math.abs(dx) == 2 || Math.abs(dz) == 2) && r.nextInt(4) == 0) continue;
                leaf(p, ALDER, x + dx, top + ly, z + dz);
            }
        }
        leaf(p, ALDER, x, top, z);
    }

    /** Grows a sapling at (x, y, z) into its tree when there is room above it; returns true when it grew. */
    public static boolean grow(Put p, int sapling, int x, int y, int z, Random r) {
        int sp = species(sapling);
        if (sp < 0) return false;
        int need = sp == PINE ? 12 : sp == ROWAN ? 6 : 9;
        for (int k = 1; k <= need; k++) { int id = p.get(x, y + k, z); if (id != AIR && id != LEAVES && !isLeaves(id)) return false; }
        p.set(x, y, z, AIR, 0);
        build(p, sp, x, y, z, r);
        return true;
    }

    // ---- where they grow (new realms only) ------------------------------------------------------------------------------
    /** The species that grows here instead of the biome's usual tree, or -1 (rng is only drawn from in woods it touches). */
    public static int speciesFor(BiomeProvider.Biome b, double river, Random r) {
        if (river > 0.12 && river <= 0.35 && b != BiomeProvider.Biome.SNOWY_WOODLAND && b != BiomeProvider.Biome.SNOWY_TUNDRA) return r.nextInt(2) == 0 ? ALDER : -1;
        return switch (b) {
            case OLD_GROWTH_WOODLAND -> r.nextInt(5) < 3 ? PINE : -1;
            case SNOWY_WOODLAND -> r.nextInt(3) == 0 ? PINE : -1;
            case WINDSWEPT_CRAGS -> { int k = r.nextInt(8); yield k < 3 ? PINE : k < 5 ? ROWAN : -1; }
            case SILVER_BIRCH_GLADE -> r.nextInt(5) == 0 ? ROWAN : -1;
            case HIGHLAND_MEADOWS -> r.nextInt(4) == 0 ? ROWAN : -1;
            case PEAT_BOG, MOSSY_TANGLEWOOD -> r.nextInt(3) == 0 ? ALDER : -1;
            case SLEEPY_VALLEY -> { int k = r.nextInt(10); yield k < 2 ? ROWAN : k < 4 ? ALDER : -1; }
            default -> -1;
        };
    }

    /** v0.1.178: in the ancient woods of new realms, half the fallen logs are old pines gone to stone. */
    public static boolean stonecrustHere(MarshintineWorldgenSettings s, BiomeProvider.Biome b, Random r) {
        if (s == null || s.genVersion < GEN_VERSION) return false;
        if (b != BiomeProvider.Biome.OLD_GROWTH_WOODLAND && b != BiomeProvider.Biome.SNOWY_WOODLAND && b != BiomeProvider.Biome.MOSSY_TANGLEWOOD && b != BiomeProvider.Biome.REDWOOD_FOREST) return false;
        return r.nextBoolean();
    }

    /** Builds one tree into a chunk during generation; only cells inside the chunk are touched. */
    public static void inChunk(InfiniteChunkWorld.Chunk c, int sp, int lx, int surf, int lz, Random r) {
        c.set(lx, surf, lz, (byte) DIRT);
        build(new Put() {
            public int get(int x, int y, int z) { return x < 0 || x > 15 || z < 0 || z > 15 ? 1 : c.id(x, y, z); }
            public void set(int x, int y, int z, int id, int meta) {
                if (x < 0 || x > 15 || z < 0 || z > 15) return;
                c.set(x, y, z, id);
                if (meta != 0) c.setMeta(x, y, z, meta);
            }
        }, sp, lx, surf + 1, lz, r);
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------------
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int sp = 0; sp < SPECIES; sp++) for (int k = 0; k < 6; k++) {
            int[] at = MarshintineAtlasExt.tile(tile(sp, k));
            MarshintineSmokeworksArt.put(sheet, w, at[0] * cell, at[1] * cell, cell, MarshintineWoodsArt.face(sp, k, cell));
        }
        for (int k = 0; k < 3; k++) { int[] at = MarshintineAtlasExt.tile(T_CRUST_END + k); MarshintineSmokeworksArt.put(sheet, w, at[0] * cell, at[1] * cell, cell, MarshintineWoodsArt.crust(k, cell)); }
    }
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int id = FIRST; id <= LAST; id++) {
            int[] s = MarshintineAtlasMap.itemSlot(id);
            MarshintineSmokeworksArt.put(sheet, w, s[0] * cell, s[1] * cell, cell, iconAt(id, cell));
        }
    }
    static int[] iconAt(int id, int S) {
        if (id == ROWAN_BERRIES) return MarshintineWoodsArt.berries(S);
        if (id == STONECRUST_LOG) { int[] t = new int[S * S]; MarshintineSmokeworksArt.cube(t, S, MarshintineWoodsArt.crust(0, S), MarshintineWoodsArt.crust(1, S)); return t; }
        int sp = species(id), pt = part(id);
        return MarshintineWoodsArt.icon(sp, pt == 0 ? 0 : pt == 1 ? 3 : pt == 2 ? 4 : 5, S);
    }
    public static int[] face16(int tile) {
        if (tile >= T_CRUST_END) return MarshintineSmokeworksArt.down16(MarshintineWoodsArt.crust(tile - T_CRUST_END, 64), 64);
        int i = tile - TILE_FIRST;
        return MarshintineSmokeworksArt.down16(MarshintineWoodsArt.face(i / 6, i % 6, 64), 64);
    }
    public static int[] icon16(int id) { return MarshintineSmokeworksArt.down16(iconAt(id, 64), 64); }
}
