package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.188 "Cozy I": the warm little things.
 *
 * <ul>
 *   <li>The <b>Copper Kettle</b>: fill it from a Loch Water Bucket, put in a sprig (heather fern, roseberries, a honey
 *       bottle, an apple or a Glowbell), set it over heat and wait for the whistle. Pour four cups with Teacups.</li>
 *   <li><b>Teas</b> can be drunk whenever you like (not only when hungry). Every tea warms you for four minutes, so the
 *       cold of high or snowy places doesn't tire you; honey tea mends a little, apple tea fills a little, Glowbell tea
 *       sharpens your eyes in the dark. The cup comes back.</li>
 *   <li>The <b>Croft Stove</b>: a cast-iron stove with the fire showing through its door. It lights the room, warms
 *       you like a campfire, smokes from its pipe, and heats a pot or kettle set on top.</li>
 *   <li>Fires breathe tall soft smoke columns, crackle when you stand near, and lights wear a soft warm glow halo
 *       (LIGHT HALOS in Options, on by default).</li>
 * </ul>
 * Kettles are kept in the realm's {@code data/larder.txt} beside the pots, as optional {@code K} lines.
 */
public final class MarshintineCozy {
    private MarshintineCozy() {}

    public static final int KETTLE = 1205, CUP = 1206, HEATHER_TEA = 1207, ROSEBERRY_TEA = 1208, HONEY_TEA = 1209, APPLE_TEA = 1210, GLOWBELL_TEA = 1211, STOVE = 1212;
    public static final int FIRST = 1205, LAST = 1212;
    public static final int T_COPPER = 456, T_CASTIRON = 457, T_CUP = 458, T_TEA = 459, T_BRASS = 460, TILE_FIRST = 456, TILE_LAST = 460;
    static final int KETTLE_CARRIER = 195, STOVE_CARRIER = 58, SLATE = 3, STICK = 12, CLAY = 168, COBALT = 85, CAMPFIRE = 72,
            COIN = MarshintineShrines.COPPER_COIN, HEATHER_FERN = 100, ROSEBERRIES = 102, APPLE = 24, WATER_BUCKET = 77, BUCKET = 76;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST || MarshintineHome.owns(id) || MarshintineLanterns.owns(id) || MarshintineCommandCores.owns(id) || MarshintineStaging.owns(id); }   /* v0.1.218 Timber Staging */   /* v0.1.191 the croft furniture is drawn through here too */
    public static boolean isModel(int id) { return id == KETTLE || id == STOVE || MarshintineHome.isModel(id) || MarshintineLanterns.owns(id) || MarshintineCommandCores.owns(id) || MarshintineStaging.owns(id); }
    public static boolean isTea(int id) { return id >= HEATHER_TEA && id <= GLOWBELL_TEA; }

    /** What goes in a kettle, and the tea it makes. */
    static final int[][] HERBS = {{HEATHER_FERN, HEATHER_TEA}, {ROSEBERRIES, ROSEBERRY_TEA}, {MarshintineBees.HONEY_BOTTLE, HONEY_TEA}, {APPLE, APPLE_TEA}, {MarshintineLarder.GLOWBELL, GLOWBELL_TEA}};
    public static int teaFor(int herb) { for (int[] h : HERBS) if (h[0] == herb) return h[1]; return 0; }
    public static int herbFor(int tea) { for (int[] h : HERBS) if (h[1] == tea) return h[0]; return 0; }
    /** {id, hunger, saturation %}: teas fill only a little (apple tea a little more). */
    static final int[][] FOOD = {{HEATHER_TEA, 1, 30}, {ROSEBERRY_TEA, 1, 40}, {HONEY_TEA, 1, 40}, {APPLE_TEA, 2, 40}, {GLOWBELL_TEA, 1, 30}};
    public static final float BREW_SECONDS = 20f, WARM_SECONDS = 240f, GLOW_SECONDS = 60f;
    public static final int CUPS = 4;
    static final int[] TEA_RGB = {0xB07A8E, 0xB2443A, 0xD89A3A, 0xC2884A, 0xA8E0C8};
    public static int teaColour(int tea) { return isTea(tea) ? TEA_RGB[tea - HEATHER_TEA] : 0x9AA8A8; }

    static final String[][] TEAS = {
            {"heather_tea", "HEATHER TEA", "Copper Kettle: water and a Heather Fern. Smells of the moor. Warms you for a while"},
            {"roseberry_tea", "ROSEBERRY TEA", "Copper Kettle: water and Sweet Roseberries. Sharp and red. Warms you for a while"},
            {"honey_tea", "HONEY TEA", "Copper Kettle: water and a Honey Bottle (you keep the bottle). Warms you and mends you a little"},
            {"apple_tea", "APPLE TEA", "Copper Kettle: water and a Highland Apple. Warms you and fills you a little more"},
            {"glowbell_tea", "GLOWBELL TEA", "Copper Kettle: water and a Glowbell. Warms you, and your eyes are sharp in the dark for a while"}};

    static void register() {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(KETTLE, "copper_kettle", "COPPER KETTLE", KETTLE_CARRIER, T_COPPER, T_COPPER, T_COPPER,
                "Craft: a Stick and three Copper Coins in a square. Fill it from a Loch Water Bucket, put in a sprig, set it over a fire or on a Croft Stove, and pour the tea into Teacups when it whistles",
                MarshintineFlatBlocks.SHAPE_CUBE, false, KETTLE_CARRIER, KETTLE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(STOVE, "croft_stove", "CROFT STOVE", STOVE_CARRIER, T_CASTIRON, T_CASTIRON, T_CASTIRON,
                "Craft: eight Cobalt Ingots round a Highland Campfire. Lights and warms the room, and heats a pot or kettle set on top",
                MarshintineFlatBlocks.SHAPE_CUBE, false, SLATE, SLATE, 0));
        MarshintineHome.register();   /* v0.1.191 */
        MarshintineLanterns.register();   /* v0.1.195 */
        MarshintineStaging.register();   /* v0.1.218 */
        MarshintineIndustry.register();   /* v0.1.222 */
        MarshintineCommandCores.register();   /* v0.1.197 */
    }

    public static int[] recipe(int[] p, int h, int w) {
        { int[] hm = MarshintineHome.recipe(p, h, w); if (hm != null) return hm; }   /* v0.1.191 */
        { int[] ln = MarshintineLanterns.recipe(p, h, w); if (ln != null) return ln; }   /* v0.1.195 */
        { int[] st = MarshintineStaging.recipe(p, h, w); if (st != null) return st; }   /* v0.1.218 */
        { int[] in = MarshintineIndustry.recipe(p, h, w); if (in != null) return in; }   /* v0.1.222 */
        { int[] ld = MarshintineLeads.recipe(p, h, w); if (ld != null) return ld; }   /* v0.1.201 */
        { int[] fe = MarshintineRopes.recipe(p, h, w); if (fe != null) return fe; }   /* v0.1.204 */
        { int[] go = MarshintineGoats.recipe(p, h, w); if (go != null) return go; }   /* v0.1.210 the drinking horn and the 27 horns */
        { int[] cp = MarshintineCarpentry.recipe(p, h, w); if (cp != null) return cp; }   /* v0.1.216 the carpenter's tools */
        Map<Integer, Integer> c = new HashMap<>(); int n = 0;
        for (int v : p) if (v != 0) { c.merge(v, 1, Integer::sum); n++; }
        if (h == 2 && w == 2 && n == 4 && c.getOrDefault(COIN, 0) == 3 && c.getOrDefault(STICK, 0) == 1) return new int[]{KETTLE, 1};
        if (h == 2 && w == 1 && p[0] == CLAY && p[1] == CLAY) return new int[]{CUP, 4};   /* (side by side they make plates) */
        if (h == 3 && w == 3 && p[4] == CAMPFIRE) { boolean ring = true; for (int i = 0; i < 9; i++) if (i != 4 && p[i] != COBALT) ring = false; if (ring) return new int[]{STOVE, 1}; }
        return null;
    }

    // ---- the kettle ----------------------------------------------------------------------------------------------------
    public static final class Kettle {
        public boolean water; public int herb, tea, cups; public float time;
        boolean empty() { return !water && herb == 0 && cups <= 0; }
    }
    static final Map<String, Kettle> KETTLES = new ConcurrentHashMap<>();
    /** Keys of kettles that just came to the boil (for the whistle), taken by the glue. */
    static final Set<String> WHISTLED = ConcurrentHashMap.newKeySet();
    public static Kettle kettle(String key) { return KETTLES.get(key); }
    public static Set<String> keys() { return KETTLES.keySet(); }

    /**
     * Uses the kettle with what is in hand. Returns a bit set: 1 when the held item is used up, 2 when out[0] is given
     * (so 3 is both); 0 when nothing happened (msg[0] may say why).
     */
    public static int use(String key, int held, boolean heated, int[] out, String[] msg) {
        Kettle k = KETTLES.computeIfAbsent(key, q -> new Kettle());
        try {
            if (k.cups > 0) {
                if (held == CUP) { out[0] = k.tea; if (--k.cups <= 0) { k.cups = 0; k.tea = 0; k.water = false; } msg[0] = k.cups <= 0 ? "THAT'S THE LAST CUP" : k.cups + " MORE CUPS IN THE KETTLE"; return 3; }
                msg[0] = "POUR IT INTO A TEACUP"; return 0;
            }
            if (!k.water) {
                if (held == WATER_BUCKET) { k.water = true; k.time = 0; out[0] = BUCKET; msg[0] = heated ? "NOW PUT IN A SPRIG" : "NOW PUT IN A SPRIG, AND SET IT OVER A FIRE"; return 3; }
                msg[0] = "FILL IT FROM A LOCH WATER BUCKET"; return 0;
            }
            if (k.herb == 0) {
                int tea = teaFor(held);
                if (tea != 0) {
                    k.herb = held; k.time = 0;
                    msg[0] = heated ? "IT'S " + name(tea) + " - WAIT FOR THE WHISTLE" : "IT'S " + name(tea) + " - IT NEEDS HEAT UNDER IT";
                    if (held == MarshintineBees.HONEY_BOTTLE) { out[0] = MarshintineBees.GLASS_BOTTLE; return 3; }
                    return 1;
                }
                if (held == 0) { msg[0] = "PUT IN HEATHER, ROSEBERRIES, HONEY, AN APPLE OR A GLOWBELL"; return 0; }
                return 0;
            }
            if (held == 0) { msg[0] = !heated ? "IT NEEDS HEAT UNDER IT" : "BREWING: " + Math.round(100 * k.time / BREW_SECONDS) + "%"; return 0; }
            return 0;
        } finally { if (k.empty()) KETTLES.remove(key); }
    }
    static String name(int id) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); return d == null ? "TEA" : d.displayName; }

    /** Brews every filled kettle with heat under it; finished ones go to the Larder's changed set and WHISTLED. */
    public static void tick(float dt, MarshintineLarder.Heat heat) {
        if (!(dt > 0) || dt > 5) return;
        warmLeft = Math.max(0f, warmLeft - dt);
        for (Map.Entry<String, Kettle> e : KETTLES.entrySet()) {
            Kettle k = e.getValue();
            if (!k.water || k.herb == 0 || k.cups > 0 || !heat.at(e.getKey())) continue;
            k.time += dt;
            if (k.time >= BREW_SECONDS) { k.tea = teaFor(k.herb); k.herb = 0; k.time = 0; k.cups = CUPS; MarshintineLarder.CHANGED.add(e.getKey()); WHISTLED.add(e.getKey()); }
        }
    }
    public static List<String> takeWhistles() { List<String> l = new ArrayList<>(WHISTLED); WHISTLED.removeAll(l); return l; }
    /** A small hash of what a kettle holds (folded into the block's state bits so it redraws). */
    public static int stateHash(String key) { Kettle k = KETTLES.get(key); return k == null ? 0 : (k.water ? 1 : 0) * 7 + k.herb * 31 + k.tea * 17 + k.cups * 3; }
    /** What spills when a kettle is broken: the sprig if it hadn't brewed. The tea is lost. */
    public static List<int[]> broken(String key) {
        List<int[]> o = new ArrayList<>();
        MarshintineCommandCores.broken(key);   /* v0.1.197 a core's settings go with it */
        Kettle k = KETTLES.remove(key);
        if (k != null && k.herb != 0 && k.herb != MarshintineBees.HONEY_BOTTLE) o.add(new int[]{k.herb, 1});
        return o;
    }
    static void readLine(String[] p) {
        if (p.length < 7 || !p[0].equals("K")) return;
        try {
            Kettle k = new Kettle();
            k.water = p[2].equals("1");
            int herb = Integer.parseInt(p[3]), tea = Integer.parseInt(p[4]), cups = Integer.parseInt(p[6]);
            float t = Float.parseFloat(p[5]);
            if (teaFor(herb) != 0) k.herb = herb;
            if (isTea(tea) && cups > 0) { k.tea = tea; k.cups = Math.min(CUPS, cups); k.water = true; }
            k.time = Float.isFinite(t) ? Math.max(0, Math.min(BREW_SECONDS, t)) : 0;
            if (!k.water) k.herb = 0;
            if (!k.empty()) KETTLES.put(p[1], k);
        } catch (NumberFormatException ignored) { }
    }
    static void writeLines(List<String> lines) {
        for (Map.Entry<String, Kettle> e : new TreeMap<>(KETTLES).entrySet()) {
            Kettle k = e.getValue();
            lines.add("K " + e.getKey() + " " + (k.water ? 1 : 0) + " " + k.herb + " " + k.tea + " " + k.time + " " + k.cups);
        }
    }
    static void clear() { KETTLES.clear(); WHISTLED.clear(); warmLeft = 0; }

    // ---- drinking ------------------------------------------------------------------------------------------------------
    /** Seconds of tea warmth left: while above zero the cold doesn't tire you. */
    public static float warmLeft;
    /** Drinks a tea: warmth, and each tea's own small gift. Returns the health to mend (honey tea). */
    public static float drink(int tea) {
        if (!isTea(tea)) return 0f;
        warmLeft = Math.max(warmLeft, WARM_SECONDS);
        return tea == HONEY_TEA ? 2f : 0f;
    }

    // ---- fire: smoke columns, crackle, halos -------------------------------------------------------------------------
    static float crackleTimer = 1f;
    static long smokeSeed = 77;
    static double jit() { smokeSeed = smokeSeed * 6364136223846793005L + 1442695040888963407L; return ((smokeSeed >>> 33) & 0xFFFFFF) / (double) 0x1000000; }
    /** Tall soft smoke from a fire (stove: from its pipe). wind is a small drift. */
    public static void smoke(MarshintineParticles P, int x, int y, int z, boolean stove, float dt, double windX, double windZ) {
        double sx = x + (stove ? 0.78 : 0.5), sy = y + (stove ? 1.02 : 0.95), sz = z + (stove ? 0.78 : 0.5);
        if (jit() < dt * (stove ? 1.6 : 2.2)) {
            int g = 150 + (int) (jit() * 40);
            P.spawn(MarshintineParticles.Kind.SMOKE, sx + (jit() - 0.5) * 0.18, sy, sz + (jit() - 0.5) * 0.18,
                    windX * 0.25 + (jit() - 0.5) * 0.12, 0.9 + jit() * 0.4, windZ * 0.25 + (jit() - 0.5) * 0.12, (g << 16) | (g << 8) | (g - 6), 1.5f + (float) jit() * 0.6f, 6.5f + (float) jit() * 2.5f);
        }
    }
    /** v0.1.190: how loud rain on a roof sounds with the roof d blocks over your eyes (1 right over you .. 0 past 10). */
    public static float roofLevel(int d) { return d < 1 || d > 10 ? 0f : 1f - (d - 1) / 10f; }
    /** How loud a fire's crackle is from this far away (0 beyond 10 blocks). */
    public static double crackleVolume(double dist) { return dist >= 10 ? 0 : 0.55 * Math.pow(1 - dist / 10.0, 1.5); }
    /** Ticks the crackle: plays one now and then when a fire is near. */
    public static void crackle(double nearestFire, float dt) {
        crackleTimer -= dt;
        if (crackleTimer > 0) return;
        crackleTimer = 0.7f + (float) jit() * 1.6f;
        double v = crackleVolume(nearestFire);
        if (v > 0.02) SoundEngine.playFireCrackle(v);
    }

    /** Lights to wear a halo this frame: {x, y, z, radius, r, g, b, strength}. Filled by the glue. */
    public static final List<float[]> HALOS = new ArrayList<>();
    public static void halo(double x, double y, double z, float radius, int rgb, float strength) {
        if (HALOS.size() < 96) HALOS.add(new float[]{(float) x, (float) y, (float) z, radius, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, strength});
    }
    static int haloTex;
    /** The halo's soft falloff at a distance r (0..1) from the middle: bright core, long gentle tail. */
    public static float haloFalloff(float r) { if (r >= 1) return 0; float a = 1 - r; return a * a * (0.35f + 0.65f * a * a); }
    static int haloTexture() {
        if (haloTex != 0) return haloTex;
        int S = 64; java.nio.ByteBuffer b = org.lwjgl.BufferUtils.createByteBuffer(S * S * 4);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float r = (float) Math.hypot((x + 0.5f) / S - 0.5f, (y + 0.5f) / S - 0.5f) * 2f;
            int a = Math.round(255 * haloFalloff(r));
            b.put((byte) 255).put((byte) 255).put((byte) 255).put((byte) a);
        }
        b.flip();
        haloTex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, haloTex);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, S, S, 0, GL_RGBA, GL_UNSIGNED_BYTE, b);
        return haloTex;
    }
    /** Draws the halos as soft camera-facing glows (additive, behind walls hidden by depth). World matrices must be set. */
    public static void renderHalos(double camX, double camY, double camZ, float night) {
        if (!GameOptions.lightHalos || HALOS.isEmpty()) return;
        float boost = 0.35f + 0.65f * night;
        java.nio.FloatBuffer m = org.lwjgl.BufferUtils.createFloatBuffer(16);
        glGetFloatv(GL_MODELVIEW_MATRIX, m);
        float rx = m.get(0), ry = m.get(4), rz = m.get(8), ux = m.get(1), uy = m.get(5), uz = m.get(9);
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, haloTexture());
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE); glDisable(GL_ALPHA_TEST); glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING); glDisable(GL_FOG);
        glEnable(GL_DEPTH_TEST); glDepthMask(false);
        glBegin(GL_QUADS);
        for (float[] h : HALOS) {
            double dx = h[0] - camX, dy = h[1] - camY, dz = h[2] - camZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > 40) continue;
            float fade = (float) Math.min(1, Math.max(0, (d - 0.6) / 1.4)) * (float) Math.min(1, (40 - d) / 10);   // not in your face, gone far off
            float a = h[7] * boost * fade;
            if (a <= 0.01f) continue;
            float s = h[3];
            // pull the quad a little towards the camera so the block it sits in doesn't hide it
            float px = (float) (h[0] - dx / d * 0.45), py = (float) (h[1] - dy / d * 0.45), pz = (float) (h[2] - dz / d * 0.45);
            glColor4f(h[4], h[5], h[6], a);
            glTexCoord2f(0, 0); glVertex3f(px - (rx + ux) * s, py - (ry + uy) * s, pz - (rz + uz) * s);
            glTexCoord2f(1, 0); glVertex3f(px + (rx - ux) * s, py + (ry - uy) * s, pz + (rz - uz) * s);
            glTexCoord2f(1, 1); glVertex3f(px + (rx + ux) * s, py + (ry + uy) * s, pz + (rz + uz) * s);
            glTexCoord2f(0, 1); glVertex3f(px - (rx - ux) * s, py - (ry - uy) * s, pz - (rz - uz) * s);
        }
        glEnd();
        glDepthMask(true);
        glPopAttrib();
    }

    // ---- models --------------------------------------------------------------------------------------------------------
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }
    static final float[] COPPER = {0.86f, 0.52f, 0.34f}, IRON = {0.20f, 0.20f, 0.22f}, BRASS = {0.86f, 0.70f, 0.36f}, WOOD = {0.42f, 0.28f, 0.17f};
    /** Turns a model (drawn facing -z) to face f (0..3), about the middle of the block. */
    static List<float[]> turn(List<float[]> l, int f) {
        f &= 3;
        if (f == 0) return l;
        for (float[] q : l) for (int t = 0; t < f; t++) {
            float x0 = q[0], z0 = q[2], x1 = q[3], z1 = q[5];
            q[0] = 16 - z1; q[3] = 16 - z0; q[2] = x0; q[5] = x1;
        }
        return l;
    }
    /** Where steam leaves a kettle's spout (block-relative) and which way it points: {x, y, z, dx, dz}. */
    public static double[] spoutTip(int meta) {
        double x = 8 / 16.0, z = 0.4 / 16.0, dx = 0, dz = -1;
        for (int t = 0; t < (meta & 3); t++) { double nx = 1 - z, nz = x; x = nx; z = nz; double ndx = -dz, ndz = dx; dx = ndx; dz = ndz; }
        return new double[]{x, 6.4 / 16.0, z, dx, dz};
    }
    public static List<float[]> parts(int flat, int meta, String key) { return MarshintineStaging.owns(flat) ? MarshintineStaging.parts(meta) : MarshintineCommandCores.owns(flat) ? MarshintineCommandCores.parts(flat, meta) : MarshintineLanterns.owns(flat) ? MarshintineLanterns.parts(flat, meta) : MarshintineHome.owns(flat) ? MarshintineHome.parts(flat, meta) : flat == KETTLE ? kettleParts(key, meta) : stoveParts(meta); }

    public static List<float[]> kettleParts(String key, int meta) {
        List<float[]> l = new ArrayList<>();
        int T = T_COPPER;
        MarshintineLarder.oct(l, 4.6f, 0, 4.6f, 11.4f, 0.8f, 11.4f, 2.0f, T, COPPER, 0.78f);       // the foot
        MarshintineLarder.oct(l, 3.6f, 0.8f, 3.6f, 12.4f, 2.2f, 12.4f, 2.8f, T, COPPER, 0.9f);
        MarshintineLarder.oct(l, 3.2f, 2.2f, 3.2f, 12.8f, 5.6f, 12.8f, 3.2f, T, COPPER, 1.0f);     // the round belly
        MarshintineLarder.oct(l, 3.8f, 5.6f, 3.8f, 12.2f, 6.8f, 12.2f, 2.8f, T, COPPER, 0.95f);
        MarshintineLarder.oct(l, 4.8f, 6.8f, 4.8f, 11.2f, 7.6f, 11.2f, 2.2f, T, COPPER, 0.9f);     // the shoulder
        MarshintineLarder.oct(l, 5.8f, 7.6f, 5.8f, 10.2f, 8.4f, 10.2f, 1.4f, T, COPPER, 1.05f);    // the lid
        l.add(p(7.3f, 8.4f, 7.3f, 8.7f, 9.4f, 8.7f, T_BRASS, BRASS, 1f));                          // its knob
        // the spout, out of the front of the belly and up
        float[][] sp = {{7.2f, 2.6f, 1.8f, 8.8f, 4.2f, 3.4f}, {7.3f, 3.6f, 0.9f, 8.7f, 5.0f, 2.2f}, {7.4f, 4.6f, 0.2f, 8.6f, 5.8f, 1.2f}, {7.5f, 5.4f, -0.4f, 8.5f, 6.4f, 0.4f}};
        for (float[] s : sp) l.add(p(s[0], s[1], s[2] + 0.5f, s[3], s[4], s[5] + 0.5f, T, COPPER, 0.92f));
        // the handle, arched over the top from side to side, with a wooden grip
        float[][] arc = {{3.2f, 6.2f, 3.8f, 8.6f}, {3.6f, 8.4f, 4.6f, 9.8f}, {4.4f, 9.6f, 6.0f, 10.6f}, {11.6f, 6.2f, 12.2f, 8.6f}, {10.8f, 8.4f, 11.8f, 9.8f}, {10.0f, 9.6f, 11.6f, 10.6f}};
        for (float[] a : arc) l.add(p(a[0], a[1], 7.6f, a[2], a[3], 8.4f, T, COPPER, 0.85f));
        l.add(p(5.8f, 9.9f, 7.2f, 10.2f, 11.0f, 8.8f, T_CASTIRON, WOOD, 1.4f));
        Kettle k = KETTLES.get(key);
        if (k != null && k.cups > 0) l.add(p(7.6f, 9.4f, 7.6f, 8.4f, 9.6f, 8.4f, T_TEA, MarshintineLarder.rgbOf(teaColour(k.tea)), 1.1f));   // a bead of tea on the knob: ready
        return turn(l, meta & 3);
    }

    public static List<float[]> stoveParts(int meta) {
        List<float[]> l = new ArrayList<>();
        int T = T_CASTIRON;
        float[] fire = {1f, 1f, 1f};
        for (float[] g : new float[][]{{1.0f, 1.0f}, {13.0f, 1.0f}, {1.0f, 13.0f}, {13.0f, 13.0f}}) l.add(p(g[0], 0, g[1], g[0] + 2.0f, 1.6f, g[1] + 2.0f, T, IRON, 0.8f));   // the feet
        l.add(p(1.4f, 1.6f, 3.0f, 14.6f, 12.4f, 14.6f, T, IRON, 1.0f));       // the body (the front is built round the door)
        l.add(p(1.4f, 1.6f, 1.6f, 4.2f, 12.4f, 3.0f, T, IRON, 0.96f)); l.add(p(11.8f, 1.6f, 1.6f, 14.6f, 12.4f, 3.0f, T, IRON, 0.96f));
        l.add(p(4.2f, 1.6f, 1.6f, 11.8f, 3.4f, 3.0f, T, IRON, 0.9f));         // under the door: the ash pan
        l.add(p(4.2f, 9.6f, 1.6f, 11.8f, 12.4f, 3.0f, T, IRON, 0.96f));      // over the door
        l.add(p(4.2f, 3.4f, 2.6f, 11.8f, 9.6f, 3.0f, MarshintineLarder.T_FIRE, fire, 1.3f));   // the fire behind the door
        for (int i = 0; i < 5; i++) { float x = 4.6f + i * 1.6f; l.add(p(x, 3.4f, 1.9f, x + 0.5f, 9.6f, 2.4f, T, IRON, 0.75f)); }   // the door's bars
        l.add(p(4.0f, 3.2f, 1.4f, 12.0f, 3.6f, 2.4f, T_BRASS, BRASS, 0.9f)); l.add(p(4.0f, 9.4f, 1.4f, 12.0f, 9.8f, 2.4f, T_BRASS, BRASS, 0.9f));
        l.add(p(11.0f, 5.8f, 1.0f, 11.8f, 7.2f, 1.6f, T_BRASS, BRASS, 1.0f));   // the latch
        l.add(p(5.6f, 2.0f, 1.3f, 10.4f, 2.6f, 1.6f, T_BRASS, BRASS, 0.85f));   // the ash pan's pull
        l.add(p(0.8f, 12.4f, 0.8f, 15.2f, 13.4f, 15.2f, T, IRON, 1.08f));      // the hob
        l.add(p(3.0f, 13.4f, 3.0f, 7.0f, 13.6f, 7.0f, T, IRON, 1.2f)); l.add(p(9.0f, 13.4f, 3.0f, 13.0f, 13.6f, 7.0f, T, IRON, 1.2f));   // its two plates
        l.add(p(1.0f, 11.2f, 0.3f, 15.0f, 11.8f, 0.8f, T_BRASS, BRASS, 1.0f));   // the brass rail along the front
        l.add(p(1.2f, 10.6f, 0.4f, 1.8f, 11.8f, 1.2f, T_BRASS, BRASS, 0.9f)); l.add(p(14.2f, 10.6f, 0.4f, 14.8f, 11.8f, 1.2f, T_BRASS, BRASS, 0.9f));
        l.add(p(11.2f, 13.4f, 11.2f, 14.2f, 16.0f, 14.2f, T, IRON, 0.92f));   // the pipe (smoke leaves from here)
        l.add(p(10.9f, 15.0f, 10.9f, 14.5f, 15.4f, 14.5f, T, IRON, 1.05f));
        return turn(l, meta & 3);
    }

    // ---- pictures ------------------------------------------------------------------------------------------------------
    public static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_COPPER -> { float m = fbm(u, v, 5, 5, 9601, 3); int c = mul(0xFFFFFFFF, 0.8f + m * 0.24f);   // hammered: little dents catching the light
                    float dx = (u * 6) % 1 - 0.5f, dy = (v * 6 + (int) (u * 6) * 0.5f) % 1 - 0.5f; float r = (float) Math.hypot(dx, dy); if (r < 0.32f) c = mul(c, 1.04f + (0.32f - r) * 0.5f); if (r > 0.42f && r < 0.48f) c = mul(c, 0.9f); yield c; }
                case T_CASTIRON -> { int c = mul(0xFFFFFFFF, 0.78f + fbm(u, v, 9, 9, 9603, 2) * 0.18f); if (rnd(x, y, 9605) > 0.9f) c = mul(c, 0.82f); if (rnd(x, y, 9607) > 0.97f) c = mul(c, 1.18f); yield c; }
                case T_CUP -> { int c = mul(0xFFFFFFFF, 0.92f + fbm(u, v, 4, 4, 9609, 2) * 0.08f); if (Math.abs(v - 0.3f) < 0.035f) c = 0xFF3E62A8; yield c; }   // glazed, with a blue band
                case T_TEA -> { float m = fbm(u, v, 3, 3, 9611, 2); yield mul(0xFFFFFFFF, 0.86f + m * 0.14f); }
                default -> { float m = fbm(u, v, 4, 4, 9613, 3); int c = mul(0xFFFFFFFF, 0.84f + m * 0.2f); if (Math.abs((float) Math.sin((u + v) * 14)) < 0.06f) c = mul(c, 1.15f); yield c; }   // brass, brushed
            };
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
        MarshintineHome.paintTerrain(sheet, w, cell);   /* v0.1.191 */
        MarshintineLanterns.paintTerrain(sheet, w, cell);   /* v0.1.195 */
        MarshintineCommandCores.paintTerrain(sheet, w, cell);   /* v0.1.197 */
    }

    static void cup(int[] t, int S, int tea) {
        MarshintineLarder.disc(t, S, 0.46f, 0.84f, 0.40f, 0.08f, 0xFFD8D4CC);   // the saucer
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            if (v > 0.44f && v < 0.82f) { float hw = 0.27f - (v - 0.44f) * 0.18f; if (Math.abs(u - 0.44f) < hw) t[y * S + x] = mul(0xFFF2EEE6, 0.82f + 0.3f * (0.5f - (u - 0.44f)) - (v - 0.44f) * 0.2f); }
            if (v > 0.52f && v < 0.56f && Math.abs(u - 0.44f) < 0.26f) t[y * S + x] = 0xFF3E62A8; }
        float d; for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S; d = (float) Math.hypot((u - 0.73f) * 1.2f, v - 0.6f); if (d > 0.07f && d < 0.12f && u > 0.7f) t[y * S + x] = 0xFFE2DED6; }   // the handle
        MarshintineLarder.disc(t, S, 0.44f, 0.44f, 0.27f, 0.07f, 0xFFE6E2DA);
        if (tea != 0) {
            MarshintineLarder.disc(t, S, 0.44f, 0.45f, 0.23f, 0.055f, 0xFF000000 | teaColour(tea));
            for (int i = 0; i < 2; i++) for (int s = 0; s < 8; s++) { float k = s / 8f; MarshintineLarder.disc(t, S, 0.36f + i * 0.16f + (float) Math.sin(k * 6 + i) * 0.04f, 0.34f - k * 0.26f, 0.022f, 0.022f, 0xB0FFFFFF); }   // steam
        }
    }
    public static int[] iconAt(int id, int S) {
        if (MarshintineHome.owns(id)) return MarshintineHome.iconAt(id, S);   /* v0.1.191 */
        if (MarshintineLanterns.owns(id)) return MarshintineLanterns.iconAt(id, S);   /* v0.1.195 */
        if (MarshintineStaging.owns(id)) return MarshintineStaging.iconAt(id, S);   /* v0.1.218 */
        if (MarshintineCommandCores.owns(id)) return MarshintineCommandCores.iconAt(id, S);   /* v0.1.197 */
        int[] t = new int[S * S];
        switch (id) {
            case KETTLE -> {
                for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
                    if (v > 0.38f && v < 0.88f) { float hw = 0.32f - 0.6f * (float) Math.pow(Math.abs(v - 0.66f), 1.7f) * 2.2f; if (Math.abs(u - 0.52f) < hw) t[y * S + x] = mul(0xFFD0804E, 0.7f + 0.6f * (0.5f - (u - 0.52f)) + fbm(u, v, 6, 6, 9621, 2) * 0.16f); }
                    if (v > 0.3f && v < 0.4f && Math.abs(u - 0.52f) < 0.12f) t[y * S + x] = 0xFFB86A40; }
                MarshintineLarder.line(t, S, 0.26f, 0.68f, 0.08f, 0.42f, 0.07f, 0xFFC27448);   // the spout
                for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S; float d = (float) Math.hypot(u - 0.52f, (v - 0.44f) * 1.3f); if (d > 0.27f && d < 0.31f && v < 0.44f) t[y * S + x] = 0xFF5A3A24; }   // the handle
                MarshintineLarder.disc(t, S, 0.52f, 0.29f, 0.04f, 0.03f, 0xFFE0B860);
            }
            case CUP -> cup(t, S, 0);
            case STOVE -> {
                for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
                    if (u > 0.12f && u < 0.88f && v > 0.3f && v < 0.88f) t[y * S + x] = mul(0xFF35353A, 0.85f + fbm(u, v, 8, 8, 9623, 2) * 0.25f);
                    if (u > 0.08f && u < 0.92f && v > 0.25f && v < 0.31f) t[y * S + x] = 0xFF46464C;
                    if (u > 0.66f && u < 0.8f && v > 0.06f && v < 0.25f) t[y * S + x] = 0xFF2E2E32;
                    if (u > 0.3f && u < 0.7f && v > 0.44f && v < 0.72f) { boolean bar = ((int) ((u - 0.3f) * 25)) % 2 == 0; t[y * S + x] = bar ? 0xFF2A2A2E : lerp(0xFFFFC040, 0xFFE0501E, (v - 0.44f) / 0.28f); }
                    if (v > 0.88f && v < 0.95f && (Math.abs(u - 0.18f) < 0.05f || Math.abs(u - 0.82f) < 0.05f)) t[y * S + x] = 0xFF2A2A2E;
                    if (u > 0.1f && u < 0.9f && Math.abs(v - 0.36f) < 0.015f) t[y * S + x] = 0xFFD8B060; }
            }
            default -> cup(t, S, id);
        }
        t = MarshintineLarder.shade(t, S, 0.2f);
        outline(t, S);
        return t;
    }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
}
