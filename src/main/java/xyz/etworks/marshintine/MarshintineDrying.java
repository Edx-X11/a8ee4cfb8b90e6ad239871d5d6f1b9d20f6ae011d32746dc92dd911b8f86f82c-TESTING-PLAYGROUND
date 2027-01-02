package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.182 The Drying Rack.
 *
 * <ul>
 * <li>The <b>Drying Rack</b>: a timber A-frame with a crossbar and four pegs. Use it with raw meat, raw fish, a Raw Hide
 *     or Monster Flesh to hang one up (four at most); after a while in the air it dries: meat to <b>jerky</b>, salmon to
 *     <b>dried salmon</b>, other fish to <b>stockfish</b>, a hide to <b>leather</b>, Monster Flesh to <b>Monster Jerky</b>.
 *     Rain stops it drying. An empty hand takes down the first piece.</li>
 * <li><b>Raw Hide</b> now comes from coos, red deer and the Ultra Elder Coo as well as their leather; <b>Monster
 *     Flesh</b> from the hostile flesh-and-blood monsters. Eating Monster Flesh will very likely poison you; Monster
 *     Jerky only sometimes.</li>
 * </ul>
 * Racks are kept in the realm file {@code data/drying.txt}.
 */
public final class MarshintineDrying {
    private MarshintineDrying() { }

    public static final int RACK = 1136, RAW_HIDE = 1137, MONSTER_FLESH = 1138, BEEF_JERKY = 1139, MUTTON_JERKY = 1140, VENISON_JERKY = 1141,
            POULTRY_JERKY = 1142, DRIED_SALMON = 1143, STOCKFISH = 1144, MONSTER_JERKY = 1145;
    public static final int FIRST = 1136, LAST = 1145;
    static final int LEATHER = 184, CARRIER = 195, PLANKS = 10, STICK = 12, STRING = 140;
    public static final int PEGS = 4;
    public static final float DRY_SECONDS = 150f;
    public static final int T_RACK = 419, T_MEAT = 420, T_DRIED = 421, T_HIDE = 422, T_TWINE = 423, TILE_FIRST = 419, TILE_LAST = 423;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isFood(int id) { return id == MONSTER_FLESH || (id >= BEEF_JERKY && id <= MONSTER_JERKY); }

    static final int[] FISH = {602, 604, 606, 608, 46, 612, 614, 616, 618, 620};
    /** What a piece dries to, or 0 when it won't hang. */
    public static int driesTo(int id) {
        switch (id) {
            case 183: return BEEF_JERKY;
            case 182: return MUTTON_JERKY;
            case 219: return VENISON_JERKY;
            case 190: return POULTRY_JERKY;
            case 600: return DRIED_SALMON;
            case RAW_HIDE: return LEATHER;
            case MONSTER_FLESH: return MONSTER_JERKY;
            case MarshintineIndustry.PEAT_TURF: return MarshintineIndustry.DRIED_PEAT;   /* v0.1.271 */
            default: for (int f : FISH) if (f == id) return STOCKFISH; return 0;
        }
    }
    /** {hunger, saturation x100} of the new foods: jerky keeps you full a long while, Monster Flesh barely. */
    static final int[][] FOOD = {{MONSTER_FLESH, 3, 10}, {BEEF_JERKY, 6, 105}, {MUTTON_JERKY, 5, 100}, {VENISON_JERKY, 6, 110}, {POULTRY_JERKY, 4, 95},
            {DRIED_SALMON, 5, 100}, {STOCKFISH, 4, 95}, {MONSTER_JERKY, 4, 55}};

    /** Seconds of poison from eating this (0: none, or none this time). */
    public static float poisonOnEat(int id, Random rng) {
        if (id == MONSTER_FLESH) return rng.nextFloat() < 0.8f ? 6f : 0f;
        if (id == MONSTER_JERKY) return rng.nextFloat() < 0.15f ? 3f : 0f;
        if (id == MarshintineBottles.pickledOf(MONSTER_FLESH)) return rng.nextFloat() < 0.3f ? 4f : 0f;
        if (id == MarshintineBottles.pickledOf(MONSTER_JERKY)) return rng.nextFloat() < 0.08f ? 2f : 0f;
        return 0f;
    }

    // ---- registration -----------------------------------------------------------------------------------------------------
    static void register() {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(RACK, "drying_rack", "DRYING RACK", CARRIER, T_RACK, T_RACK, T_RACK,
                "Craft: a Stick over two planks, three String across, a plank at each foot. Hang up to four pieces of raw meat, fish, hide or Monster Flesh on it; they dry in the open air (not in the rain)",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
    }
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{PLANKS, STICK, PLANKS, STRING, STRING, STRING, PLANKS, 0, PLANKS})) return new int[]{RACK, 1};
        return null;
    }
    public static boolean isModel(int id) { return id == RACK; }

    // ---- the racks ---------------------------------------------------------------------------------------------------------
    /** One rack's pegs: what hangs on each (0: nothing) and how long it has dried. */
    public static final class Rack { public final int[] item = new int[PEGS]; public final float[] time = new float[PEGS];
        boolean empty() { for (int i : item) if (i != 0) return false; return true; } }
    static final Map<String, Rack> RACKS = new ConcurrentHashMap<>();
    static final Set<String> CHANGED = ConcurrentHashMap.newKeySet();
    static Path file;
    public static Rack rack(String key) { return RACKS.get(key); }
    public static boolean dried(int id) { return id == LEATHER || (id >= BEEF_JERKY && id <= MONSTER_JERKY) || id == MarshintineIndustry.DRIED_PEAT; }   /* v0.1.271 dried peat */

    /** Hangs (1, one used) or takes down (2, out[0]) a piece; 0 when nothing happens. */
    public static int use(String key, int held, int[] out, String[] msg) {
        Rack r = RACKS.computeIfAbsent(key, k -> new Rack());
        try {
            if (held != 0 && driesTo(held) != 0) {
                for (int i = 0; i < PEGS; i++) if (r.item[i] == 0) { r.item[i] = held; r.time[i] = 0; return 1; }
                msg[0] = "THE RACK IS FULL"; return 0;
            }
            if (held != 0 && dried(held)) {   // a dried piece can hang again, for show
                for (int i = 0; i < PEGS; i++) if (r.item[i] == 0) { r.item[i] = held; r.time[i] = DRY_SECONDS; return 1; }
                msg[0] = "THE RACK IS FULL"; return 0;
            }
            if (held == 0) for (int i = 0; i < PEGS; i++) if (r.item[i] != 0) { out[0] = r.item[i]; r.item[i] = 0; r.time[i] = 0; return 2; }
            return 0;
        } finally { if (r.empty()) RACKS.remove(key); }
    }

    /** Dries what hangs (not while it rains); pieces that turned go out as their dried kind and their rack's key to CHANGED. */
    public static void tick(float dt, boolean raining) { tick(dt, k -> raining); }
    /**
     * Maintenance 2026-12-29: rain is asked per rack ({@code wet} gets the rack's key), so a rack under a roof, in the
     * Hollow or in the Nexus keeps drying while it rains on the Highlands.
     */
    public static void tick(float dt, java.util.function.Predicate<String> wet) {
        if (!(dt > 0) || dt > 5) return;
        for (Map.Entry<String, Rack> e : RACKS.entrySet()) {
            Rack r = e.getValue();
            boolean hanging = false;
            for (int i = 0; i < PEGS; i++) if (r.item[i] != 0 && !dried(r.item[i])) hanging = true;
            if (!hanging || wet.test(e.getKey())) continue;
            for (int i = 0; i < PEGS; i++) {
                if (r.item[i] == 0 || dried(r.item[i])) continue;
                r.time[i] += dt;
                if (r.time[i] >= DRY_SECONDS) { r.item[i] = driesTo(r.item[i]); r.time[i] = DRY_SECONDS; CHANGED.add(e.getKey()); }
            }
        }
    }
    public static List<String> takeChanged() { List<String> l = new ArrayList<>(CHANGED); CHANGED.removeAll(l); return l; }
    /** A meta value that changes whenever what hangs on a rack does (so it redraws). */
    public static int stateBits(String key) {
        Rack r = RACKS.get(key);
        if (r == null) return 0;
        int h = 0; for (int i = 0; i < PEGS; i++) h = h * 31 + r.item[i] * 7 + (dried(r.item[i]) ? 1 : 0);
        return ((h & 0x3F) | 1) << 2;
    }
    public static List<int[]> broken(String key) {
        Rack r = RACKS.remove(key);
        List<int[]> o = new ArrayList<>();
        if (r != null) for (int i : r.item) if (i != 0) o.add(new int[]{i, 1});
        return o;
    }

    public static void open(Path realmFolder) {
        RACKS.clear(); CHANGED.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("drying.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 1 + PEGS * 2) continue;
                Rack r = new Rack();
                try {
                    for (int i = 0; i < PEGS; i++) {
                        int it = Integer.parseInt(p[1 + i * 2]); float t = Float.parseFloat(p[2 + i * 2]);
                        if (it != 0 && driesTo(it) == 0 && !dried(it)) continue;
                        r.item[i] = it; r.time[i] = Float.isFinite(t) ? Math.max(0, Math.min(DRY_SECONDS, t)) : 0;
                    }
                } catch (NumberFormatException ignored) { continue; }
                if (!r.empty()) RACKS.put(p[0], r);
            }
        } catch (Exception e) { System.err.println("[DRYING] " + e); }
    }
    public static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Rack> e : new TreeMap<>(RACKS).entrySet()) {
            StringBuilder b = new StringBuilder(e.getKey());
            for (int i = 0; i < PEGS; i++) b.append(' ').append(e.getValue().item[i]).append(' ').append(e.getValue().time[i]);
            lines.add(b.toString());
        }
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[DRYING] " + ex); }
    }

    // ---- the model -------------------------------------------------------------------------------------------------------
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float r, float g, float b) { return new float[]{x0, y0, z0, x1, y1, z1, tile, r, g, b, 0}; }
    /** A part whose sides each take the whole tile, so small pieces still show their marbling and cracks. */
    static float[] pw(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float r, float g, float b) { return new float[]{x0, y0, z0, x1, y1, z1, tile, r, g, b, 1}; }
    /** The colour a hanging piece is drawn in. */
    static float[] colour(int id) {
        int rgb = switch (id) {
            case 183 -> 0xB8463E; case 182 -> 0xC85A50; case 219 -> 0x8E2E2A; case 190 -> 0xE0A890; case 600 -> 0xE87A5A; case RAW_HIDE -> 0xA87A52;
            case MONSTER_FLESH -> 0x7A8A4A; case LEATHER -> 0x8A5630; case BEEF_JERKY -> 0x6E2C1E; case VENISON_JERKY -> 0x4E1E1C; case MUTTON_JERKY -> 0x7A3A28;
            case POULTRY_JERKY -> 0xA8704A; case DRIED_SALMON -> 0xB8603A; case STOCKFISH -> 0xC8B89A; case MONSTER_JERKY -> 0x4A5228;
            case MarshintineIndustry.PEAT_TURF -> 0x3A2B1C; case MarshintineIndustry.DRIED_PEAT -> 0x6B4F36;   /* v0.1.271 */
            default -> 0xB8B8B0;   // other fish
        };
        return new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f};
    }
    /** The rack: two squared posts on crossed feet with braces, a top rail and a lower rail, four dowels with twine, and what hangs. */
    public static List<float[]> parts(int x, int y, int z) {
        List<float[]> l = new ArrayList<>();
        for (int side = 0; side < 2; side++) {
            float px = side == 0 ? 1.2f : 13.4f;
            l.add(p(px - 0.6f, 0, 3.0f, px + 2.0f, 1.0f, 13.0f, T_RACK, 0.86f, 0.86f, 0.86f));      // the foot, along z
            l.add(p(px - 0.2f, 1.0f, 4.0f, px + 1.6f, 1.6f, 12.0f, T_RACK, 0.80f, 0.80f, 0.80f));   // its chamfered top
            l.add(p(px, 1.0f, 7.1f, px + 1.4f, 15.0f, 8.9f, T_RACK, 1f, 1f, 1f));                     // the post
            l.add(p(px - 0.15f, 14.6f, 6.9f, px + 1.55f, 15.4f, 9.1f, T_RACK, 0.9f, 0.9f, 0.9f));     // its cap
            for (int k = 0; k < 4; k++) {                                                             // braces from foot to post, stepped finely
                float t = k / 4f, yy = 1.6f + k * 0.9f, zz = 4.6f + t * 2.4f;
                l.add(p(px + 0.25f, yy, zz, px + 1.15f, yy + 1.0f, zz + 1.0f, T_RACK, 0.92f, 0.92f, 0.92f));
                l.add(p(px + 0.25f, yy, 15.9f - zz - 1.0f, px + 1.15f, yy + 1.0f, 15.9f - zz, T_RACK, 0.92f, 0.92f, 0.92f));
            }
        }
        l.add(p(1.2f, 13.2f, 7.4f, 14.8f, 14.6f, 8.6f, T_RACK, 1.04f, 1.04f, 1.04f));   // the top rail, morticed through the posts
        l.add(p(2.6f, 3.0f, 7.6f, 13.4f, 3.8f, 8.4f, T_RACK, 0.9f, 0.9f, 0.9f));         // the lower rail
        Rack r = RACKS.get(MarshintineStorage.chestKey(x, y, z));
        for (int i = 0; i < PEGS; i++) {
            float cx = 4.0f + i * 2.67f;
            l.add(p(cx - 0.25f, 13.6f, 6.6f, cx + 0.25f, 14.1f, 7.4f, T_RACK, 0.78f, 0.78f, 0.78f));   // a dowel through the rail
            if (r == null || r.item[i] == 0) continue;
            int it = r.item[i]; float[] c = colour(it);
            boolean hide = it == RAW_HIDE || it == LEATHER, fish = driesTo(it) == STOCKFISH || it == STOCKFISH || it == 600 || it == DRIED_SALMON, dry = dried(it);
            int tile = hide ? T_HIDE : dry ? T_DRIED : T_MEAT;
            float zc = 7.0f, sw = (i & 1) == 0 ? 0.15f : -0.15f;   // each piece hangs a touch differently
            l.add(p(cx - 0.12f, 12.0f, zc - 0.12f, cx + 0.12f, 13.6f, zc + 0.12f, T_TWINE, 1f, 1f, 1f));   // its twine
            if (hide) {   // a stretched hide: broad at the shoulders, ragged below
                l.add(pw(cx - 1.25f, 9.4f, zc - 0.25f, cx + 1.25f, 12.0f, zc + 0.25f, tile, c[0], c[1], c[2]));
                l.add(pw(cx - 1.1f + sw, 6.4f, zc - 0.22f, cx + 1.0f + sw, 9.4f, zc + 0.22f, tile, c[0] * 0.96f, c[1] * 0.96f, c[2] * 0.96f));
                l.add(pw(cx - 0.8f + sw, 4.6f, zc - 0.2f, cx + 0.5f + sw, 6.4f, zc + 0.2f, tile, c[0] * 0.92f, c[1] * 0.92f, c[2] * 0.92f));
                l.add(pw(cx + 0.2f + sw, 5.2f, zc - 0.2f, cx + 0.9f + sw, 6.4f, zc + 0.2f, tile, c[0] * 0.92f, c[1] * 0.92f, c[2] * 0.92f));
            } else if (it == MarshintineIndustry.PEAT_TURF || it == MarshintineIndustry.DRIED_PEAT) {   /* v0.1.271 a turf of peat in a twine sling: squarish, shrinking a little as it dries */
                float d = dry ? 0.88f : 1f;
                l.add(pw(cx - 0.95f * d, 7.2f, zc - 0.55f * d, cx + 0.95f * d, 11.6f, zc + 0.55f * d, T_DRIED, c[0], c[1], c[2]));
                l.add(pw(cx - 1.0f * d, 7.0f, zc - 0.1f, cx + 1.0f * d, 7.4f, zc + 0.1f, T_TWINE, 1f, 1f, 1f));
            } else if (fish) {   // a split fish hung by its tail: tail fins up top, the body, the head low down
                float d = dry ? 0.85f : 1f;
                l.add(pw(cx - 0.9f, 11.2f, zc - 0.15f, cx + 0.9f, 12.0f, zc + 0.15f, tile, c[0] * 0.8f, c[1] * 0.8f, c[2] * 0.8f));
                l.add(pw(cx - 0.35f, 10.4f, zc - 0.3f, cx + 0.35f, 11.2f, zc + 0.3f, tile, c[0] * 0.9f, c[1] * 0.9f, c[2] * 0.9f));
                l.add(pw(cx - 0.75f * d, 7.6f, zc - 0.4f * d, cx + 0.75f * d, 10.4f, zc + 0.4f * d, tile, c[0], c[1], c[2]));
                l.add(pw(cx - 0.95f * d, 5.6f, zc - 0.45f * d, cx + 0.95f * d, 7.6f, zc + 0.45f * d, tile, c[0] * 1.04f, c[1] * 1.04f, c[2] * 1.04f));
                l.add(pw(cx - 0.7f * d, 4.6f, zc - 0.38f * d, cx + 0.7f * d, 5.6f, zc + 0.38f * d, tile, c[0] * 0.86f, c[1] * 0.86f, c[2] * 0.86f));   // its head
            } else {   // a strip of meat, tapering, thinner and shorter once dried
                float d = dry ? 0.78f : 1f, len = dry ? 5.6f : 7.0f;
                l.add(pw(cx - 0.85f * d, 12.0f - len * 0.45f, zc - 0.35f * d, cx + 0.85f * d, 12.0f, zc + 0.35f * d, tile, c[0], c[1], c[2]));
                l.add(pw(cx - 0.65f * d + sw, 12.0f - len * 0.8f, zc - 0.3f * d, cx + 0.7f * d + sw, 12.0f - len * 0.45f, zc + 0.3f * d, tile, c[0] * 0.95f, c[1] * 0.95f, c[2] * 0.95f));
                l.add(pw(cx - 0.4f * d + sw * 2, 12.0f - len, zc - 0.25f * d, cx + 0.45f * d + sw * 2, 12.0f - len * 0.8f, zc + 0.25f * d, tile, c[0] * 0.9f, c[1] * 0.9f, c[2] * 0.9f));
            }
        }
        return l;
    }

    // ---- pictures ------------------------------------------------------------------------------------------------------------
    public static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_RACK -> rackWood(u, v, x, y, S);
                case T_MEAT -> rawMeat(u, v, x, y);
                case T_DRIED -> driedMeat(u, v, x, y);
                case T_TWINE -> { float tw = (float) Math.sin((u * 6 + v * 18) * Math.PI); yield mul(0xFFC8B48A, 0.78f + tw * 0.14f + rnd(x, y, 917) * 0.1f); }
                default -> hide(u, v, x, y);
            };
        }
        return t;
    }


    /** Squared, adzed timber: long grain with a slow wave, a knot now and then, bevelled arrises, tool marks across. */
    static int rackWood(float u, float v, int x, int y, int S) {
        float wave = fbm(u, v, 2, 6, 919, 3) * 2.2f;
        float grain = (float) Math.sin((u * 22 + wave) * Math.PI);
        float fine = vnoise(u * 3, v, 48, 8, 921);
        int c = lerp(0xFF6A4A2C, 0xFFA27A4E, 0.48f + grain * 0.18f + (fine - 0.5f) * 0.22f);
        float kx = 0.32f + 0.36f * rnd(1, 1, 923), ky = 0.4f, kd = (float) Math.hypot((u - kx) * 2.2f, v - ky);   // a knot with grain curling round it
        if (kd < 0.09f) c = lerp(c, 0xFF4A3018, 1f - kd / 0.09f);
        else if (kd < 0.16f) c = mul(c, 0.92f + 0.08f * (float) Math.sin(kd * 120));
        if ((float) Math.sin((v * 7 + fbm(u, v, 4, 4, 925, 2)) * Math.PI) > 0.97f) c = mul(c, 0.88f);   // the adze's marks
        if (x < 2 || y < 2) c = mul(c, 1.12f);                                                       // bevelled edges catch the light
        if (x > S - 3 || y > S - 3) c = mul(c, 0.78f);
        return c;
    }
    /** Raw meat: wet red with white fat marbling through it and a glossy sheen. */
    static int rawMeat(float u, float v, int x, int y) {
        float m = fbm(u, v, 5, 9, 903, 4);
        int c = mul(0xFFFFFFFF, 0.80f + m * 0.24f);
        float fat = Math.abs(vnoise(u + fbm(u, v, 3, 3, 927, 2) * 0.3f, v, 4, 7, 929) - 0.5f);
        if (fat < 0.06f) c = lerp(c, 0xFFFFF6EE, 0.9f - fat * 8);   // the marbling (stays pale under any tint)
        if (rnd(x, y, 931) > 0.96f) c = mul(c, 1.18f);                // wet glints
        return c;
    }
    /** Dried meat: dark, wrinkled across, with cracks, a dusting of salt and the odd fleck of pepper. */
    static int driedMeat(float u, float v, int x, int y) {
        float wr = (float) Math.sin((v * 6 + fbm(u, v, 3, 4, 905, 3) * 2) * Math.PI);
        int c = mul(0xFFFFFFFF, 0.70f + wr * 0.12f + fbm(u, v, 8, 14, 933, 3) * 0.2f);
        if (Math.abs(vnoise(u, v, 3, 4, 935) - 0.5f) < 0.03f) c = mul(c, 0.66f);   // a few cracks
        if (rnd(x, y, 937) > 0.95f) c = lerp(c, 0xFFF2EEE6, 0.5f);                   // salt
        if (rnd(x / 3, y / 3, 939) > 0.97f) c = mul(c, 0.4f);                          // pepper
        return c;
    }
    /** The flesh side of a hide: creamy with veins and scraping marks, thicker and darker toward its edges. */
    static int hide(float u, float v, int x, int y) {
        float m = fbm(u, v, 6, 6, 909, 4);
        int c = mul(0xFFFFFFFF, 0.80f + m * 0.22f);
        if (Math.abs(vnoise(u, v, 5, 5, 911) - 0.5f) < 0.015f) c = mul(c, 0.82f);                 // veins
        if ((float) Math.sin((u * 3 + v * 11 + fbm(u, v, 3, 3, 941, 2)) * Math.PI) > 0.95f) c = mul(c, 0.9f);   // scraped
        float edge = Math.min(Math.min(u, 1 - u), Math.min(v, 1 - v));
        if (edge < 0.08f) c = mul(c, 0.82f + edge * 2f);
        return c;
    }

    public static int[] iconAt(int id, int S) {
        int[] t = new int[S * S];
        if (id == RACK) {
            int[] w = face(T_RACK, S);
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
                boolean post = (Math.abs(u - 0.14f) < 0.05f || Math.abs(u - 0.86f) < 0.05f) && v > 0.08f && v < 0.90f, foot = v > 0.88f && v < 0.95f && (Math.abs(u - 0.14f) < 0.12f || Math.abs(u - 0.86f) < 0.12f);
                if (post || foot || (v > 0.12f && v < 0.19f && u > 0.08f && u < 0.92f) || (v > 0.74f && v < 0.78f && u > 0.18f && u < 0.82f)) t[y * S + x] = mul(w[y * S + x], foot ? 0.85f : 1f);
                for (int i = 0; i < 3; i++) { float cx = 0.30f + i * 0.20f; if (Math.abs(u - cx) < 0.06f && v > 0.24f && v < 0.56f) t[y * S + x] = mul(i == 1 ? 0xFF8A5630 : 0xFF7A2E22, 0.8f + fbm(u, v, 8, 8, 913 + i, 2) * 0.4f); if (Math.abs(u - cx) < 0.01f && v > 0.19f && v < 0.24f) t[y * S + x] = 0xFFD8CCB0; }
            }
            outline(t, S);
            return t;
        }
        float[] c = colour(id == MONSTER_FLESH ? MONSTER_FLESH : id == RAW_HIDE ? RAW_HIDE : id);
        int base = 0xFF000000 | ((int) (c[0] * 255) << 16) | ((int) (c[1] * 255) << 8) | (int) (c[2] * 255);
        int[] tex = face(id == RAW_HIDE ? T_HIDE : id == MONSTER_FLESH ? T_MEAT : T_DRIED, S);
        boolean fish = id == DRIED_SALMON || id == STOCKFISH;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            boolean in;
            if (id == RAW_HIDE) in = Math.abs(u - 0.5f) + Math.abs(v - 0.5f) * 0.8f < 0.38f + 0.05f * (float) Math.sin(u * 19 + v * 13);   // a stretched hide
            else if (fish) { float a = u + v - 1f, along = (u - v + 1f) / 2f; in = Math.abs(a) < 0.12f * (float) Math.sin(Math.min(1f, Math.max(0f, (along - 0.12f) / 0.62f)) * Math.PI) + 0.01f && along > 0.12f && along < 0.74f
                    || (along > 0.72f && along < 0.88f && Math.abs(a) < (along - 0.72f) * 0.9f); }   // a split fish and its tail, corner to corner
            else { float a = u + v - 1f, along = (u - v + 1f) / 2f; in = Math.abs(a + 0.03f * (float) Math.sin(along * 17)) < 0.10f && along > 0.10f && along < 0.90f; }   // a twisted strip
            if (!in) continue;
            int k = mul(base, ((tex[y * S + x] & 255) / 220f) * (0.9f + (0.5f - u) * 0.3f));
            if (id == MONSTER_FLESH && rnd(x, y, 915) > 0.92f) k = lerp(k, 0xFF3A2A4A, 0.6f);   // its bruising
            t[y * S + x] = k;
        }
        outline(t, S);
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
    }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
}
