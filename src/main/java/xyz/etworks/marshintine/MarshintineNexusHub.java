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
    /** BASE is the concourse floor and the ring deck, at the sphere's equator. */
    public static final int BASE = 200, R = 56, BELT = 60, RING_IN = 74, RING_OUT = 84, GATE_R = 80, LIVE_GATE = 3,
            RING_B = 24, SPINDLE_BOTTOM = BASE - 95, ANTENNA_BOTTOM = BASE - 122, SPIRE_TOP = BASE + 112, FALL_Y = BASE - 140;
    public static final int GALLERY_A = 14, GALLERY_B = 28;

    static final int AIR = 0, GRASS = 1, LOG = 4, LEAVES = 5, WATER = 6, ROSE = 9, PLANKS = 10, CHEST = 14, WOOL = 30,
            GLASS_PANE = 69, LADDER = 70, LANTERN = 82, HEATHER = 100, HOST = 25, BOOKSHELF = 40;
    static final int TILE = MarshintineUndercity.S_TILE, BRASS = MarshintineUndercity.S_BRASS, BRICK = MarshintineStates114.S_DARK_BRICKS,
            AMBER = MarshintineHollowCathedral.S_AMBER, DEAD = MarshintineUndercity.S_DEAD_PORTAL, LIVE = MarshintineUndercity.S_LIVE_PORTAL,
            NERO = MarshintineNeroStone.S_NEROSTONE;
    /** v0.1.139: the Nexus's own riveted iron plate. */
    public static final int S_IRON = 125, T_IRON = 218;
    static final int IRON = S_IRON;
    public static final String LOOT_STALL = "marshintine:nexus_stall_chest";

    static int[] h(int meta) { return new int[]{HOST, meta}; }
    static int[] b(int id) { return new int[]{id, 0}; }
    static final double SECTOR = Math.PI / 6;

    /** Riveted iron: blue-grey steel plates with a seam and rivets at the corners. */
    public static int[] iron16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean seam = x == 0 || y == 0 || x == 15 || y == 15 || y == 8;
            boolean rivet = (x == 2 || x == 13) && (y == 2 || y == 6 || y == 10 || y == 13);
            int c = seam ? 0xFF2A2E36 : rivet ? 0xFF9AA2AE : MarshintineUndercity.shade(0x4C5560, MarshintineUndercity.g(x, y, 72), 5);
            if (!seam && !rivet && y < 8 && x + y > 18) c = 0xFF5C6672;
            t[y * 16 + x] = c;
        }
        return t;
    }
    public static int[] cubeTile(int meta) { return meta == S_IRON ? MarshintineAtlasExt.tile(T_IRON) : null; }
    public static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_IRON, iron16()); }

    /** v0.1.140: where each gate of the Ring once led, sunwise from the east (index = the spoke, 0 east, 3 south). */
    public static final String[] GATE_NAMES = {"Tineri, the Crown City", "the Seas of Lopan", "Meadowland", "the Undercity line",
            "the Sky Realm of Eon", "the Garden of Hollow", "the Misty Veil", "Yemora, fortress of the Knights", "the BurTINAIN Delta",
            "the Badlands", "the Tower of Mershintine", "(no name is painted here)"};
    static final String[] GATE_LINES = {"The Crown's own gate. Its brass is the brightest on the Ring, polished by a thousand years of ceremony.",
            "Salt has crusted on the arch. You can almost hear gulls.", "A dried sprig of heather is tucked behind the keystone.",
            "", "The arch is cold, and faintly smells of rain far above the clouds.", "Someone has scratched a warning into the brass, and someone else has tried to scratch it out.",
            "Mist beads on the dead glass, though there is no mist here.", "Five notches are cut in the frame, one for each Knight.",
            "Mud from the Delta has dried on the threshold.", "The frame is scorched copper-red by a sun that is not this one.",
            "A crack runs through the keystone, like the crack through the Tower.", "The quiet gate. The dead glass is darker than the others, and it is very, very still."};
    /** Which gate of the Ring a block belongs to (0..11). */
    public static int gateAt(int x, int z) { return Math.floorMod((int) Math.round(Math.atan2(z + 0.5, x + 0.5) / SECTOR), 12); }
    public static String gateMessage(int x, int z) {
        int g = gateAt(x, z);
        return "The gate to " + GATE_NAMES[g] + ". Dead: its far side sleeps, and nothing answers your key. " + GATE_LINES[g];
    }

    /** Where the Undercity line arrives: on the Ring of Gates in front of the southern gate, facing the sphere. */
    public static double[] arrival() { return new double[]{0.5, BASE + 1, GATE_R - 3.5}; }

    /**
     * The block at (x, y, z) of the Nexus, or null for empty space. The Nexus is a sphere of iron and brass 112 blocks
     * across with a belt round its equator, two rings round it (the Ring of Gates at the equator, a lantern ring above),
     * a spire and antennae on top, and a spindle hanging beneath with a ring of its own. Inside, under a dome of skylights,
     * the Grand Concourse with its brass globe, and two galleries round the walls.
     */
    public static int[] block(int x, int y, int z) {
        double fx = x + 0.5, fz = z + 0.5, r = Math.hypot(fx, fz);
        int ly = y - BASE;
        if (r > RING_OUT + 2 || y < ANTENNA_BOTTOM || y > SPIRE_TOP) return null;
        double th = Math.atan2(fz, fx);
        int spoke = (int) Math.round(th / SECTOR);
        double ph = spoke * SECTOR, along = fx * Math.cos(ph) + fz * Math.sin(ph), perp = Math.abs(-fx * Math.sin(ph) + fz * Math.cos(ph));
        double d = Math.sqrt(r * r + (double) ly * ly);
        boolean doorway = ly >= 1 && ly <= 7 && perp <= 2.5 && along > 0;

        // above and below the sphere: spire, antennae, spindle, the lower ring
        if (ly > R - 3 && r > 7) { int[] v = antenna(fx, fz, ly); if (v != null) return v; }
        if (ly > R - 3) return spire(r, ly);
        if (ly < -R + 2) return spindle(fx, fz, r, ly, th);

        // the Ring of Gates and its bridges, at the equator
        if (r >= BELT + 2 && ly <= 9 && ly >= -4) {
            int[] v = ringOfGates(x, y, z, r, ly, th, along, perp, spoke);
            if (v != null) return v;
        }
        // the lantern ring above, on six struts
        if (ly >= RING_B - 1 && ly <= RING_B + 1 && r >= 68 && r < 76) {
            if (ly == RING_B + 1) return r >= 75 ? h(AMBER) : h(BRASS);
            return ly == RING_B - 1 && Math.floorMod((int) Math.round(th * 30), 4) == 0 ? h(AMBER) : h(IRON);
        }
        if (ly == RING_B && r > 48 && r < 68 && perp <= 1 && Math.floorMod(spoke, 2) == 1) return h(BRASS);
        // docking arms under the ring (image of the old trade ships' berths)
        if (ly >= -15 && ly <= -13 && r > BELT && r < 98 && perp <= 1.2 && Math.floorMod(spoke, 2) == 0) return h(BRASS);

        // the belt round the equator, with its window gallery
        if (Math.abs(ly) <= 7 && r >= R - 2 && r < BELT + 2) {
            if (doorway && r < BELT + 2) return ly == 7 ? h(AMBER) : b(AIR);
            if (r >= BELT + 1) {
                if (ly == 7 || ly == -7) return h(AMBER);
                if (ly >= 3 && ly <= 5) return Math.floorMod((int) Math.round(th * 60), 6) == 0 ? h(BRASS) : b(GLASS_PANE);
                if (ly == 0 || ly == -1) return h(BRASS);
                return h(IRON);
            }
            if (r >= R) return ly == 0 ? h(TILE) : ly > 0 && ly < 7 ? b(AIR) : h(BRICK);   // the gallery inside the belt
        }
        // the sphere's shell
        if (d >= R - 2 && d < R) {
            if (doorway) return b(AIR);
            return shell(fx, fz, r, ly, d, th);
        }
        if (d >= R) return null;
        return inside(x, y, z, r, ly, d, th, along, perp, spoke);
    }

    static int[] shell(double fx, double fz, double r, int ly, double d, double th) {
        double lat = Math.toDegrees(Math.asin(ly / d));
        boolean meridian = Math.abs((th / (Math.PI / 12)) - Math.round(th / (Math.PI / 12))) < 0.09 * (R / Math.max(8, r));
        if (lat > 62) return meridian || Math.floorMod(ly, 5) == 0 ? h(BRASS) : b(GLASS_PANE);   // the dome of skylights
        if (ly == 18 || ly == 19 || ly == -14 || ly == -13) return meridian ? h(BRASS) : b(GLASS_PANE);   // window bands
        if (ly == 34 || ly == -26 || ly == 9) return h(AMBER);   // strips of light
        if (Math.floorMod(ly, 7) == 0 || meridian) return h(BRASS);   // the plate seams
        return h(IRON);
    }

    static int[] spire(double r, int ly) {
        if (ly <= R - 3) return null;
        if (ly < R + 18) {   // the crown on top of the dome
            if (r < 6) return ly % 6 == 0 ? h(BRASS) : r < 4.5 ? h(IRON) : h(IRON);
            if (r < 9 && ly < R + 2) return h(BRASS);
            return null;
        }
        if (ly < R + 22) return r < 4 ? (ly == R + 21 ? h(AMBER) : h(BRASS)) : null;
        if (ly <= SPIRE_TOP - BASE && r < 1) return ly == SPIRE_TOP - BASE ? b(LANTERN) : h(BRASS);
        return null;
    }

    /** Two thinner masts beside the spire. */
    static int[] antenna(double fx, double fz, int ly) {
        for (int i = 0; i < 2; i++) {
            double ax = i == 0 ? 8 : -9, az = i == 0 ? 3 : -2;
            int top = i == 0 ? 95 : 82;
            double dd = Math.hypot(fx - ax, fz - az);
            if (dd < 0.8 && ly >= R - 8 && ly <= top) return ly == top ? b(LANTERN) : h(BRASS);
        }
        return null;
    }

    /** Under the sphere: the spindle with its brass bands and window slits, the lower ring, and the long antenna. */
    static int[] spindle(double fx, double fz, double r, int ly, double th) {
        int y = BASE + ly;
        if (y >= SPINDLE_BOTTOM) {
            if (r < 10) {
                if (r >= 9 && Math.floorMod(ly, 3) == 0 && Math.floorMod((int) Math.round(th * 12), 3) == 0 && ly % 9 != 0) return h(AMBER);
                return Math.floorMod(ly, 9) == 0 ? h(BRASS) : h(IRON);
            }
            if (ly >= -78 && ly <= -76 && r >= 24 && r < 32) return ly == -76 ? (r >= 31 ? h(AMBER) : h(BRASS)) : h(IRON);   // the lower ring
            if (ly == -77 && r >= 10 && r < 24 && Math.abs((th / (Math.PI / 4)) - Math.round(th / (Math.PI / 4))) < 0.035 * 30 / Math.max(10, r)) return h(BRASS);
            if (ly < -R + 2 && ly > -R - 6 && r < 14) return h(BRASS);   // where the spindle meets the sphere
            return null;
        }
        if (y >= SPINDLE_BOTTOM - 12 && r < 6) return Math.floorMod(ly, 4) == 0 ? h(AMBER) : h(IRON);
        if (y >= ANTENNA_BOTTOM && r < 1) return y == ANTENNA_BOTTOM ? b(LANTERN) : h(BRASS);
        return null;
    }

    static int[] ringOfGates(int x, int y, int z, double r, int ly, double th, double along, double perp, int spoke) {
        int gate = Math.floorMod(spoke, 12);
        if (r < RING_IN) {   // the bridges from the belt's doorways
            if (perp <= 2.5) {
                if (ly == 0) return perp > 2 ? h(BRASS) : h(TILE);
                if (ly == -1) return h(BRASS);
                if (ly == -2 && perp < 1) return h(IRON);
                return ly > 0 ? b(AIR) : null;
            }
            if (perp <= 3.5) {
                if (ly == 0) return h(BRASS);
                if (ly == 1) return Math.floorMod((int) Math.floor(along), 6) == 0 ? b(LANTERN) : b(GLASS_PANE);
            }
            return null;
        }
        if (r >= RING_OUT) return ly == 1 && r < RING_OUT + 1 ? b(GLASS_PANE) : null;
        if (ly == 0) return r >= RING_OUT - 1 || r < RING_IN + 1 ? h(BRASS) : h(TILE);
        if (ly == -1) return h(IRON);
        if (ly == -2) return r >= RING_OUT - 2 ? h(AMBER) : h(IRON);
        if (ly == -3 && r > RING_IN + 2 && r < RING_OUT - 2) return h(BRASS);
        if (ly < 0) return null;
        if (ly == 1 && r < RING_IN + 0.5 && perp > 3.5) return b(GLASS_PANE);
        if (r >= GATE_R && r < GATE_R + 1 && perp <= 3.5 && ly <= 8) {
            if (ly == 8 || perp > 2.5) return ly == 8 && perp < 0.6 ? h(AMBER) : h(BRASS);
            return h(gate == LIVE_GATE ? LIVE : DEAD);
        }
        if (r >= GATE_R + 1 && r < GATE_R + 2 && perp <= 3.5 && ly <= 8) return h(IRON);
        int[] st = stall(x, y, z, th, ly);
        if (st != null) return st;
        return ly <= 9 ? b(AIR) : null;
    }

    /** Inside the sphere: the floor, the Grand Concourse and its globe, the galleries and the machine decks below. */
    static int[] inside(int x, int y, int z, double r, int ly, double d, double th, double along, double perp, int spoke) {
        double wall = Math.sqrt(Math.max(0, (R - 2.0) * (R - 2.0) - (double) ly * ly));   // the inner wall's radius at this height
        // under the floor: the machine decks, dark iron and brass pipework round the spindle's core
        if (hatch(x, z) && ly >= ARCHIVE_FLOOR + 1 && ly <= 0) return b(LADDER);   // v0.1.141 the hatches down to the Archive
        if (ly < 0) {
            if (ly >= -2) return ly == -1 ? h(BRICK) : h(IRON);
            int[] arc = archive(x, y, z, r, ly, th);
            if (arc != null) return arc;
            if (r < 8) return Math.floorMod(ly, 6) == 0 ? h(AMBER) : h(BRASS);   // the core
            if (Math.floorMod(ly, 12) == 0) return h(IRON);   // deck plates
            if (Math.abs((th / (Math.PI / 8)) - Math.round(th / (Math.PI / 8))) < 0.6 / Math.max(1, r) && r > 12 && r < wall - 2) return h(BRASS);   // pipes
            return b(AIR);
        }
        if (ly == 0) {
            if (r < 14) return r < 13 ? h(BRASS) : h(AMBER);
            if (r >= 21 && r < 24) return b(WATER);
            if ((r >= 20 && r < 21) || (r >= 24 && r < 25) || (r >= 37 && r < 38) || r >= wall - 1) return h(BRASS);
            if (r >= 29 && r < 35 && perp > 3) return b(GRASS);
            return h(TILE);
        }
        int[] g = globe(x, z, r, ly, th);
        if (g != null) return g;
        // the galleries round the wall
        for (int gl : new int[]{GALLERY_A, GALLERY_B}) {
            double gw = Math.sqrt(Math.max(0, (R - 2.0) * (R - 2.0) - (double) gl * gl));
            if (ly == gl && r >= gw - 6 && r < gw + 1) return r < gw - 5 ? h(BRASS) : h(TILE);
            if (ly == gl + 1 && r >= gw - 6 && r < gw - 5) return Math.floorMod((int) Math.round(th * 40), 8) == 0 ? b(LANTERN) : b(GLASS_PANE);
            if (ly == gl - 1 && r >= gw - 6 && r < gw + 1 && Math.floorMod((int) Math.round(th * 40), 16) == 0) return b(LANTERN);   // lamps hung under it
        }
        // four lift towers with ladders, from the floor to the upper gallery
        for (int i = 0; i < 4; i++) {
            double ta = Math.PI / 4 + i * Math.PI / 2, tx = Math.cos(ta) * 44, tz = Math.sin(ta) * 44;
            double dd = Math.max(Math.abs(x + 0.5 - tx), Math.abs(z + 0.5 - tz));
            if (ly <= GALLERY_B + 4 && dd < 1.6) return h(BRASS);
            if (ly >= 1 && ly <= GALLERY_B + 1 && x == (int) Math.floor(Math.cos(ta) * 41.5) && z == (int) Math.floor(Math.sin(ta) * 41.5)) return b(LADDER);
            if ((ly == GALLERY_A || ly == GALLERY_B) && dd < 2.6) return h(TILE);   // a landing at each gallery
        }
        // the garden beds, their trees and flowers
        if (ly == 1 && r >= 29 && r < 35 && perp > 3) { int f = Math.floorMod(x * 31 + z * 17, 8); return f == 0 ? b(ROSE) : f == 1 ? b(HEATHER) : b(AIR); }
        double ta = Math.round((th - SECTOR / 2) / SECTOR) * SECTOR + SECTOR / 2;
        double dd = Math.hypot(x + 0.5 - Math.cos(ta) * 32, z + 0.5 - Math.sin(ta) * 32);
        if (dd < 0.75 && ly >= 1 && ly <= 4) return b(LOG);
        if (ly >= 4 && ly <= 7 && Math.sqrt(dd * dd + (ly - 5.5) * (ly - 5.5) * 1.2) < 2.8 && !(dd < 0.75 && ly == 4)) return b(LEAVES);
        // candles round the globe's dais, and lamp posts on the concourse
        if (r >= 15 && r < 16 && ly == 1 && Math.floorMod((int) Math.round(th * 24), 3) == 0) return b(LANTERN);
        double lp = Math.abs(((th - SECTOR / 2) / SECTOR) - Math.round((th - SECTOR / 2) / SECTOR));
        if (r >= 41 && r < 42 && lp < 0.05 && ly >= 1 && ly <= 5) return ly == 5 ? b(LANTERN) : h(BRASS);
        // the chandelier under the dome: a ring of NeroStone
        if (ly == R - 8 && r >= 5 && r < 8) return h(NERO);
        if (ly > R - 8 && ly < R - 3 && r < 1) return h(BRASS);
        return b(AIR);
    }

    // ---- v0.1.141: the Archive of the Network, under the Concourse floor ----
    public static final int ARCHIVE_FLOOR = -12, ARCHIVE_IN = 10, ARCHIVE_OUT = 34, ARCHIVE_CHEST_R = 30;
    /** The four hatches down to the Archive, on the plaza between the dais and the canal (r 18, east, south, west and north, clear of the stacks below). */
    public static boolean hatch(int x, int z) {
        for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2; if (x == (int) Math.floor(Math.cos(a) * 18) && z == (int) Math.floor(Math.sin(a) * 18)) return true; }
        return false;
    }
    /** Where the four Archive chests stand (east, south, west, north, against the outer shelves). */
    public static boolean archiveChest(int x, int z) {
        for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2; if (x == (int) Math.floor(Math.cos(a) * ARCHIVE_CHEST_R) && z == (int) Math.floor(Math.sin(a) * ARCHIVE_CHEST_R)) return true; }
        return false;
    }
    /**
     * The Archive of the Network: a round library under the Concourse, between the core and the machine decks. Its floor is
     * station tile and its walls are bookshelves. Twelve stacks of shelves run out from the core, a lamp at the end of each,
     * and four chests stand against the outer wall with the gatewrights' Elder Tomes. It is reached by ladder through four
     * hatches in the plaza.
     */
    static int[] archive(int x, int y, int z, double r, int ly, double th) {
        if (r < ARCHIVE_IN || r >= ARCHIVE_OUT || ly < ARCHIVE_FLOOR || ly > -3) return null;
        if (ly == ARCHIVE_FLOOR) return r >= ARCHIVE_OUT - 1 ? h(BRASS) : h(TILE);
        if (r < ARCHIVE_IN + 1) return h(BRASS);   // round the core
        if (r >= ARCHIVE_OUT - 1) return ly == -6 && Math.floorMod((int) Math.round(th * 40), 9) == 0 ? b(LANTERN) : b(BOOKSHELF);
        if (ly == ARCHIVE_FLOOR + 1 && archiveChest(x, z)) { MarshintineLootEngine.registerLootChest(x, y, z, MarshintineElder.LOOT_ARCHIVE); return b(CHEST); }
        // the stacks, between the hatches and the chests
        double ps = Math.round((th - SECTOR / 2) / SECTOR) * SECTOR + SECTOR / 2;
        double along = (x + 0.5) * Math.cos(ps) + (z + 0.5) * Math.sin(ps), perp = Math.abs(-(x + 0.5) * Math.sin(ps) + (z + 0.5) * Math.cos(ps));
        if (perp < 0.8 && along >= 15 && along < 28) {
            if (ly <= ARCHIVE_FLOOR + 5) return b(BOOKSHELF);
            if (ly == ARCHIVE_FLOOR + 6 && Math.floorMod((int) Math.floor(along), 4) == 1) return b(LANTERN);   // lamps along each stack's top
            return b(AIR);
        }
        if (perp < 0.8 && along >= 14 && along < 15 && ly == ARCHIVE_FLOOR + 1) return b(LANTERN);
        if (perp < 0.8 && along >= 28 && along < 29 && ly == ARCHIVE_FLOOR + 1) return b(PLANKS);   // a reading desk at each stack's end
        if (ly == -3 && Math.floorMod((int) Math.round(th * 20), 5) == 0 && Math.abs(r - 22) < 0.6) return b(LANTERN);   // lamps hung from the ceiling
        return b(AIR);
    }

    /** The brass globe at the heart of the Concourse, on its stepped dais, with a spire of its own. */
    static int[] globe(int x, int z, double r, int ly, double th) {
        if (ly == 1 && r < 13) return h(BRASS);
        if (ly == 2 && r < 10) return h(BRASS);
        if (ly >= 3 && ly <= 5 && r < 3) return h(IRON);   // the pedestal
        double gy = ly - 14.5, gd = Math.sqrt(r * r + gy * gy);
        if (gd < 10.5 && gd >= 9.2) {
            double lat = Math.toDegrees(Math.asin(gy / gd));
            boolean band = Math.abs(lat) < 6 || Math.abs(Math.abs(lat) - 40) < 4;
            boolean merid = Math.abs((th / (Math.PI / 6)) - Math.round(th / (Math.PI / 6))) < 0.12 * 10 / Math.max(3, r);
            return band || merid ? h(BRASS) : h(IRON);
        }
        if (gd < 9.2 && Math.abs(gy) < 1 ) return h(AMBER);   // a fire burns inside it, glimpsed through the seams
        if (r < 2 && ly >= 25 && ly <= 34) return ly == 34 ? b(LANTERN) : ly % 3 == 0 ? h(BRASS) : h(IRON);   // its little tower
        return null;
    }

    /** A trader's stall on the ring, midway between two gates: a counter facing in, brass posts, a white canopy. */
    static int[] stall(int x, int y, int z, double th, int ly) {
        int k = (int) Math.round((th - SECTOR / 2) / SECTOR);
        double ps = k * SECTOR + SECTOR / 2;
        double along = (x + 0.5) * Math.cos(ps) + (z + 0.5) * Math.sin(ps), perp = (-(x + 0.5) * Math.sin(ps) + (z + 0.5) * Math.cos(ps));
        if (along < 77 || along >= 82 || Math.abs(perp) > 3 || ly < 1 || ly > 4) return null;
        boolean corner = Math.abs(perp) > 2.2 && (along < 78 || along >= 81);
        if (ly == 4) return b(WOOL);
        if (corner) return h(BRASS);
        if (ly == 1 && along < 78) return b(PLANKS);
        if (ly == 1 && along >= 81 && Math.abs(perp) < 0.6) {
            if (Math.floorMod(k * 7 + 3, 4) == 0) { MarshintineLootEngine.registerLootChest(x, y, z, LOOT_STALL); return b(CHEST); }
            return b(PLANKS);
        }
        return b(AIR);
    }

    /** Writes the wheel's share of a chunk. */
    public static void generate(InfiniteChunkWorld.Chunk c, long seed) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (Math.abs(x0 + 8) > 110 || Math.abs(z0 + 8) > 110) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            double r = Math.hypot(x + 0.5, z + 0.5);
            if (r > RING_OUT + 2) continue;
            int lo = r < 33 ? ANTENNA_BOTTOM : BASE - R, hi = r < 10 ? SPIRE_TOP : BASE + R;
            for (int y = lo; y <= hi; y++) {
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
    public static Path file(Path realmFolder) { return MarshintineRealmLayout.dataDir(realmFolder).resolve("nexus.txt"); }   /* v0.1.174 data/ */
    public static void load(Path f) {
        returnPos = null;
        if (f == null || !Files.isRegularFile(f)) return;
        try {
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = line.trim().split("\\s+");
                if (p.length >= 4 && p[0].equals("return")) {
                    try {
                        double x = Double.parseDouble(p[1]), y = Double.parseDouble(p[2]), z = Double.parseDouble(p[3]);
                        /* maintenance 2026-12-26: a damaged file ("NaN", "Infinity", a wild height) never puts the player nowhere; goHome falls back to the spawn */
                        if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Math.abs(x) < 3.0e7 && Math.abs(z) < 3.0e7)
                            returnPos = new double[]{x, Math.max(InfiniteChunkWorld.MIN_Y + 2, Math.min(InfiniteChunkWorld.MAX_Y - 2, y)), z};
                    } catch (NumberFormatException ignored) { }
                }
            }
        } catch (IOException e) { System.out.println("[NEXUS] load failed: " + e); }
    }
    public static void save(Path f) throws IOException {
        if (returnPos == null) { Files.deleteIfExists(f); return; }
        MarshintineRegionStorage.writeAtomic(f, java.util.List.of("# The Nexus (v0.1.138)", "return " + returnPos[0] + " " + returnPos[1] + " " + returnPos[2]));   /* maintenance 2026-12-26: atomic, like every other realm file */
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
        MarshintineParticleFx.burst("marshintine:nexus_cross", x, y + 1.05, z);   /* v0.1.147 */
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
        double ly = y - BASE, d = Math.sqrt(r * r + ly * ly);
        String what = d < R && ly < 0 && ly >= ARCHIVE_FLOOR && r < ARCHIVE_OUT ? "The Archive of the Network" : d < R ? (ly > GALLERY_A - 1 ? "The galleries" : "The Grand Concourse") : r >= RING_IN - 1 && Math.abs(ly) < 10 ? "The Ring of Gates" : r >= BELT && Math.abs(ly) < 10 ? "The bridges" : "Outside the sphere";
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
        float py = (float) cy - 210f, PR = 330f;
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
