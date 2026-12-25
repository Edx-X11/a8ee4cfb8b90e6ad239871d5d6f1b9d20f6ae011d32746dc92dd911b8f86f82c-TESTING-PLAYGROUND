package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * v0.1.138 "The Nexus IV: The Crossing". The Nexus itself: the Marshintine Portal Network's great wheel in space, high
 * above the world, the hub of the Kingdom of Tineri's trade and travel. Reached through a woken Undercity Station: with a
 * Nexus Portal Key in hand, use one of the station's live portal arches and you cross.
 *
 * <p>The wheel, around the origin of its own dimension ({@link #NEXUS}), its deck at Y {@value #BASE}:
 * <ul>
 *   <li><b>The Grand Concourse</b> (r &lt; 30): a plaza of station tile ringed in brass, with a canal of water round its
 *       heart, garden beds, lamp posts and, in the middle, the <b>clock tower</b>: brass and glass, clock faces of amber on
 *       four sides, a NeroStone lamp at its crown. Under the plaza, a tapering keel of brick and brass.</li>
 *   <li><b>Twelve spokes</b> run out from brass arches at the plaza's edge to the <b>outer ring</b> (r 70..79).</li>
 *   <li><b>Twelve great portal gates</b> stand on the ring at the spokes' ends, each to somewhere else in the world, all
 *       dead. The southern gate (+z) is live: it is the Undercity line, and it takes you back.</li>
 *   <li><b>Traders' stalls</b> round the ring between the spokes, under white canopies, with now and then a chest left
 *       behind.</li>
 * </ul>
 * Below and around, space: stars, and far beneath, the world of Marshintine. Step off the edge and you fall back to it.
 * Built with the chunk, a pure function of position. Written from scratch.
 */
public final class MarshintineNexusHub {
    private MarshintineNexusHub() {}

    public static final int NEXUS = 4;
    public static final String DIR = "the_nexus";
    public static final int BASE = 120, PLAZA = 30, RING_IN = 70, RING_OUT = 79, GATE_R = 75, TOWER = 34, LIVE_GATE = 3, FALL_Y = BASE - 60;

    static final int AIR = 0, GRASS = 1, LOG = 4, LEAVES = 5, WATER = 6, ROSE = 9, PLANKS = 10, CHEST = 14, WOOL = 30,
            GLASS_PANE = 69, LADDER = 70, LANTERN = 82, HEATHER = 100, HOST = 25;
    static final int TILE = MarshintineUndercity.S_TILE, BRASS = MarshintineUndercity.S_BRASS, BRICK = MarshintineStates114.S_DARK_BRICKS,
            AMBER = MarshintineHollowCathedral.S_AMBER, DEAD = MarshintineUndercity.S_DEAD_PORTAL, LIVE = MarshintineUndercity.S_LIVE_PORTAL,
            NERO = MarshintineNeroStone.S_NEROSTONE;
    public static final String LOOT_STALL = "marshintine:mpn_market_chest";

    static int[] h(int meta) { return new int[]{HOST, meta}; }
    static int[] b(int id) { return new int[]{id, 0}; }

    /** Where the Undercity line arrives: on the ring in front of the southern gate, facing the hub. */
    public static double[] arrival() { return new double[]{0.5, BASE + 1, GATE_R - 3.5}; }

    /** The block at (x, y, z) of the wheel, or null for empty space. */
    public static int[] block(int x, int y, int z) {
        double r = Math.hypot(x + 0.5, z + 0.5);
        if (r > RING_OUT + 1.5 || y < BASE - 20 || y > BASE + TOWER + 1) return null;
        int ly = y - BASE;
        double th = Math.atan2(z + 0.5, x + 0.5);
        int spoke = (int) Math.round(th / (Math.PI / 6));
        double ph = spoke * Math.PI / 6, along = (x + 0.5) * Math.cos(ph) + (z + 0.5) * Math.sin(ph), perp = Math.abs(-(x + 0.5) * Math.sin(ph) + (z + 0.5) * Math.cos(ph));
        int gate = Math.floorMod(spoke, 12);

        if (r < PLAZA) return plaza(x, y, z, r, ly, th, along, perp);
        if (r < RING_IN) {   // the spokes
            if (perp <= 1.5) {
                if (ly == 0) return perp > 1.0 ? h(BRASS) : h(TILE);
                if (ly == -1) return h(BRASS);
                if (ly == -2 && perp < 0.8) return h(BRICK);
                return ly > 0 ? b(AIR) : null;
            }
            if (perp <= 2.5) {
                if (ly == 0) return h(BRASS);
                if (ly == 1) return Math.floorMod((int) Math.floor(along), 8) == 0 ? b(LANTERN) : b(GLASS_PANE);
            }
            return null;
        }
        // the outer ring
        if (ly == 0) return r >= RING_OUT - 1 || r < RING_IN + 1 ? h(BRASS) : h(TILE);
        if (ly == -1) return h(BRICK);
        if (ly == -2) return Math.floorMod(x * 7 + z * 13, 23) == 0 ? h(AMBER) : h(BRASS);
        if (ly < 0) return null;
        if (ly == 1 && r >= RING_OUT) return Math.floorMod((int) Math.round(th * 40), 10) == 0 ? b(LANTERN) : b(GLASS_PANE);   // the rail round the edge
        if (ly == 1 && r < RING_IN + 0.5 && perp > 2.5) return b(GLASS_PANE);   // the inner rail, open where the spokes come in
        // the great gates at the spokes' ends
        if (r >= GATE_R && r < GATE_R + 1 && perp <= 3.5 && ly <= 8) {
            if (ly == 8 || perp > 2.5) return ly == 8 && perp < 0.6 ? h(AMBER) : h(BRASS);
            return h(gate == LIVE_GATE ? LIVE : DEAD);
        }
        if (r >= GATE_R + 1 && r < GATE_R + 2 && perp <= 3.5 && ly <= 8) return h(BRICK);   // the gates' backs
        int[] st = stall(x, y, z, th, ly);
        if (st != null) return st;
        return ly <= TOWER ? b(AIR) : null;
    }

    static int[] plaza(int x, int y, int z, double r, int ly, double th, double along, double perp) {
        // the keel under the plaza, tapering to a point
        if (ly < 0) {
            if (ly == -1 && r >= 11.5 && r < 14.5) return h(BRASS);   // the canal's bed
            double depth = 3 + (PLAZA - r) * 0.55;
            if (-ly > depth) return null;
            if (-ly > depth - 1) return Math.floorMod(x * 5 + z * 11, 17) == 0 ? h(AMBER) : h(BRASS);
            return h(BRICK);
        }
        // the clock tower
        if (r < 4.5) {
            if (ly == 0) return h(TILE);
            if (ly >= TOWER - 1) return r < 2.5 && ly == TOWER - 1 ? h(NERO) : ly == TOWER - 1 ? h(AMBER) : null;
            if (ly >= TOWER - 4) return r >= 3.5 ? h(AMBER) : b(AIR);   // the crown
            if (r >= 3.5) {
                boolean axis = Math.abs(x + 0.5) < 1.2 || Math.abs(z + 0.5) < 1.2;
                if (axis && ly <= 3) return b(AIR);   // four doors
                if (axis && ly >= 22 && ly <= 26) return h(AMBER);   // the clock faces
                if (ly % 6 == 3 && !axis) return b(GLASS_PANE);
                return h(BRASS);
            }
            if (Math.abs(x + 0.5) < 0.6 && z == -1 && ly >= 1) return b(LADDER);
            if (ly % 8 == 0 && r < 3.5) return h(TILE);   // floors inside, with the ladder's hole
            return b(AIR);
        }
        if (ly == 0) {
            if (r >= 11.5 && r < 14.5) return b(WATER);   // the canal round the heart
            if ((r >= 20 && r < 21) || r >= PLAZA - 1 || (r >= 10.5 && r < 11.5) || (r >= 14.5 && r < 15.5)) return h(BRASS);
            if (r >= 16 && r < 19.5 && perp > 3) return b(GRASS);   // garden beds between the spokes' lines
            return h(TILE);
        }
        if (ly == -1 && r >= 11.5 && r < 14.5) return h(BRASS);
        if (ly == 1 && r >= 16 && r < 19.5 && perp > 3) {
            int f = Math.floorMod(x * 31 + z * 17, 9);
            return f == 0 ? b(ROSE) : f == 1 ? b(HEATHER) : b(AIR);
        }
        // a small tree in the middle of each garden bed
        double mid = th + Math.PI / 12, ta = Math.round((th - Math.PI / 12) / (Math.PI / 6)) * Math.PI / 6 + Math.PI / 12;
        double tx = Math.cos(ta) * 17.75, tz = Math.sin(ta) * 17.75;
        double dd = Math.hypot(x + 0.5 - tx, z + 0.5 - tz);
        if (dd < 0.75 && ly >= 1 && ly <= 3) return b(LOG);
        if (ly >= 3 && ly <= 5 && Math.sqrt(dd * dd + (ly - 4) * (ly - 4) * 1.4) < 2.2 && !(dd < 0.75 && ly == 3)) return b(LEAVES);
        // lamp posts on the ring path, between the spokes
        double lp = Math.abs(((th - Math.PI / 12) / (Math.PI / 6)) - Math.round((th - Math.PI / 12) / (Math.PI / 6)));
        if (r >= 23.5 && r < 24.5 && lp < 0.04 && ly >= 1 && ly <= 4) return ly == 4 ? b(LANTERN) : h(BRASS);
        // the twelve arches where the spokes leave the plaza
        if (r >= PLAZA - 1.5 && perp <= 2.5 && ly >= 1 && ly <= 6) {
            if (ly == 6) return perp < 0.6 ? h(AMBER) : h(BRASS);
            if (perp > 1.5) return h(BRASS);
            return b(AIR);
        }
        return b(AIR);
    }

    /** A trader's stall on the ring, midway between two spokes: a counter facing the hub, brass posts, a white canopy. */
    static int[] stall(int x, int y, int z, double th, int ly) {
        int k = (int) Math.round((th - Math.PI / 12) / (Math.PI / 6));
        double ps = k * Math.PI / 6 + Math.PI / 12;
        double along = (x + 0.5) * Math.cos(ps) + (z + 0.5) * Math.sin(ps), perp = (-(x + 0.5) * Math.sin(ps) + (z + 0.5) * Math.cos(ps));
        if (along < 72 || along >= 77 || Math.abs(perp) > 3 || ly < 1 || ly > 4) return null;
        boolean corner = Math.abs(perp) > 2.2 && (along < 73 || along >= 76);
        if (ly == 4) return b(WOOL);
        if (corner) return h(BRASS);
        if (ly == 1 && along < 73) return b(PLANKS);   // the counter
        if (ly == 1 && along >= 76 && Math.abs(perp) < 0.6) {
            if (Math.floorMod(k * 7 + 3, 4) == 0) { MarshintineLootEngine.registerLootChest(x, y, z, LOOT_STALL); return b(CHEST); }
            return b(PLANKS);
        }
        return b(AIR);
    }

    /** Writes the wheel's share of a chunk. */
    public static void generate(InfiniteChunkWorld.Chunk c, long seed) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (Math.abs(x0 + 8) > RING_OUT + 12 || Math.abs(z0 + 8) > RING_OUT + 12) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            if (Math.hypot(x + 0.5, z + 0.5) > RING_OUT + 1.5) continue;
            for (int y = BASE - 20; y <= BASE + TOWER + 1; y++) {
                int[] v = block(x, y, z);
                if (v == null || v[0] == AIR) continue;
                c.set(lx, y, lz, (byte) v[0]);
                if (v[1] != 0) c.setMeta(lx, y, lz, v[1]);
            }
        }
    }

    // ---- the way there and back ----
    /** Where the player stood in the Highlands before crossing (saved with the realm), or null. */
    public static double[] returnPos = null;
    public static Path file(Path realmFolder) { return realmFolder.resolve("nexus.txt"); }
    public static void load(Path f) {
        returnPos = null;
        if (f == null || !Files.isRegularFile(f)) return;
        try {
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = line.trim().split("\\s+");
                if (p.length >= 4 && p[0].equals("return")) {
                    try { returnPos = new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3])}; } catch (NumberFormatException ignored) { }
                }
            }
        } catch (IOException e) { System.out.println("[NEXUS] load failed: " + e); }
    }
    public static void save(Path f) throws IOException {
        if (returnPos == null) { Files.deleteIfExists(f); return; }
        Files.createDirectories(f.getParent());
        Files.write(f, ("# The Nexus (v0.1.138)\nreturn " + returnPos[0] + " " + returnPos[1] + " " + returnPos[2] + "\n").getBytes(StandardCharsets.UTF_8));
    }

    /** From a live portal in a woken station, with the key, to the Nexus. */
    static void cross(MarshintineGameApp app) {
        returnPos = new double[]{app.px, app.py, app.pz};
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        app.veil.switchDimension(NEXUS);
        double[] a = arrival();
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) app.chunkWorld.getOrCreateChunk(Math.floorDiv((int) a[0], 16) + cx, Math.floorDiv((int) a[2], 16) + cz);
        place(app, a[0], a[1], a[2]); app.yaw = 0f; app.pitch = 0f;
        app.veil.travelCooldown = 4f;
        SoundEngine.playCityWakes();
        app.chat.addMessage("The arch takes your key's hum and opens. You step through, and the world falls away beneath your feet.");
        app.chat.addMessage("THE NEXUS: Grand Concourse of the Marshintine Portal Network.");
        MarshintineScripting.fire("nexus_reached", new java.util.LinkedHashMap<>());
    }

    /** Back down the Undercity line (or off the edge, falling). */
    static void goHome(MarshintineGameApp app, boolean fell) {
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        app.veil.switchDimension(MarshintineMistyVeil.OVERWORLD);
        double[] p = returnPos;
        if (p == null) {
            app.chunkWorld.getOrCreateChunk(0, 0);
            p = new double[]{0.5, app.chunkWorld.findSurfaceY(0, 0) + 1, 0.5};
        }
        app.chunkWorld.getOrCreateChunk(Math.floorDiv((int) Math.floor(p[0]), 16), Math.floorDiv((int) Math.floor(p[2]), 16));
        place(app, p[0], p[1], p[2]);
        app.veil.travelCooldown = 4f;
        app.chat.addMessage(fell ? "You fall from the Nexus, down through the dark, and wake on the platform where you crossed." : "You step back through the arch onto the Undercity platform.");
    }

    static void place(MarshintineGameApp app, double x, double y, double z) {
        app.px = x; app.py = y + 0.05; app.pz = z;
        app.vx = app.vy = app.vz = 0; app.peakFallY = app.py; app.wasAirborne = false;
    }

    /** Off the edge of the wheel: back to the world below, with no fall damage. */
    public static void tick(MarshintineGameApp app) {
        if (app.veil == null || app.veil.dimension != NEXUS) return;
        // the Nexus is a place of trade: no bosses, no champions, no monsters, nothing wild; only your own tamed companions
        if (!app.mobs.isEmpty()) app.mobs.removeIf(m -> !m.tamed);
        if (!InfernalChampionSystem.CHAMPIONS.isEmpty()) InfernalChampionSystem.clear();
        MarshintineRootmother.SUMMONS.clear();
        if (app.py < FALL_Y) goHome(app, true);
    }

    public static String[] title(double x, double y, double z) {
        double r = Math.hypot(x, z);
        String what = r < PLAZA ? "The Grand Concourse" : r < RING_IN ? "The spokes" : "The Ring of Gates";
        return new String[]{"nexus", "The Nexus", what};
    }

    // ---- space: stars all round, and far below, the world ----
    static float[] STARS = null;
    /** Stars on a sphere about the camera, and Marshintine far beneath: drawn with no fog, behind everything. */
    public static void renderSpace(double cx, double cy, double cz, float time) {
        if (STARS == null) {
            java.util.Random rng = new java.util.Random(0x4E455855L);
            STARS = new float[900 * 4];
            for (int i = 0; i < 900; i++) {
                double u = rng.nextDouble() * 2 - 1, a = rng.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u);
                STARS[i * 4] = (float) (s * Math.cos(a)); STARS[i * 4 + 1] = (float) u; STARS[i * 4 + 2] = (float) (s * Math.sin(a)); STARS[i * 4 + 3] = 0.3f + rng.nextFloat() * 0.7f;
            }
        }
        org.lwjgl.opengl.GL11.glPushAttrib(org.lwjgl.opengl.GL11.GL_ENABLE_BIT | org.lwjgl.opengl.GL11.GL_CURRENT_BIT | org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT | org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_FOG); org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_CULL_FACE); org.lwjgl.opengl.GL11.glDepthMask(false);
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_BLEND); org.lwjgl.opengl.GL11.glBlendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
        org.lwjgl.opengl.GL11.glBegin(org.lwjgl.opengl.GL11.GL_QUADS);
        float R = 280f;
        for (int i = 0; i < 900; i++) {
            float sx = (float) cx + STARS[i * 4] * R, sy = (float) cy + STARS[i * 4 + 1] * R, sz = (float) cz + STARS[i * 4 + 2] * R;
            if (STARS[i * 4 + 1] < -0.55f) continue;   // the world hides the stars below
            float tw = STARS[i * 4 + 3] * (0.75f + 0.25f * (float) Math.sin(time * 2.3 + i));
            org.lwjgl.opengl.GL11.glColor4f(0.9f, 0.92f, 1f, tw);
            float s = 0.55f + STARS[i * 4 + 3] * 0.5f;
            org.lwjgl.opengl.GL11.glVertex3f(sx - s, sy, sz); org.lwjgl.opengl.GL11.glVertex3f(sx, sy + s, sz); org.lwjgl.opengl.GL11.glVertex3f(sx + s, sy, sz); org.lwjgl.opengl.GL11.glVertex3f(sx, sy - s, sz);
        }
        // Marshintine below: seas and lands under drifting cloud, curving away to a pale rim of air
        float py = (float) cy - 180f, PR = 330f;
        int N = 36;
        for (int i = -N; i < N; i++) for (int k = -N; k < N; k++) {
            float x0 = i * PR / N, z0 = k * PR / N, x1 = x0 + PR / N, z1 = z0 + PR / N;
            double rr = Math.hypot(x0 + PR / (2 * N), z0 + PR / (2 * N)) / PR;
            if (rr > 1) continue;
            double wx = cx * 0.02 + x0, wz = cz * 0.02 + z0;
            double land = Math.sin(wx * 0.011) * Math.cos(wz * 0.013) + 0.5 * Math.sin(wx * 0.031 + wz * 0.017) + 0.25 * Math.cos(wz * 0.047 - wx * 0.023);
            double cloud = Math.sin(wx * 0.021 + time * 0.01) * Math.sin(wz * 0.019 - time * 0.008) + 0.4 * Math.sin((wx + wz) * 0.05);
            float r, g, b;
            if (cloud > 0.75) { r = 0.86f; g = 0.88f; b = 0.92f; }
            else if (land > 0.35) { r = 0.24f; g = 0.40f; b = 0.20f; if (land > 0.95) { r = 0.48f; g = 0.46f; b = 0.40f; } }
            else { r = 0.10f; g = 0.22f; b = 0.46f; }
            float edge = (float) Math.min(1, (1 - rr) * 6);
            float dark = (float) (0.55 + 0.45 * (1 - rr));
            org.lwjgl.opengl.GL11.glColor4f(r * dark + 0.35f * (1 - edge), g * dark + 0.5f * (1 - edge), b * dark + 0.8f * (1 - edge), 1f);
            float yy = py - (float) (rr * rr * 80);
            org.lwjgl.opengl.GL11.glVertex3f((float) cx + x0, yy, (float) cz + z0); org.lwjgl.opengl.GL11.glVertex3f((float) cx + x1, yy, (float) cz + z0);
            org.lwjgl.opengl.GL11.glVertex3f((float) cx + x1, yy, (float) cz + z1); org.lwjgl.opengl.GL11.glVertex3f((float) cx + x0, yy, (float) cz + z1);
        }
        org.lwjgl.opengl.GL11.glEnd();
        org.lwjgl.opengl.GL11.glPopAttrib();
    }
}
