package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * v0.1.110 The Eloyion: the guardians the Tower of Marshintine made to tend the realm of Eon.
 *
 * <p>In the last days of the War of Realms, Lord Vesprinc of the Garden of Hollow shattered the tower and loosed the
 * Deronxin. The anruni Eloyion were turned to stone where they stood. What is left of them is legend on parchment,
 * stone figures on the tower's galleries, and, very rarely, a pair of their wings.</p>
 * <ul>
 *   <li><b>Eloyion statues</b>: on glowing plinths, four on every gallery of the Shattered Tower and two flanking the Crown Treasury, wings
 *       half-spread, in eon marble (realms generated at version 163 or later).</li>
 *   <li><b>The Crown's Sky Forge</b> stands between the two treasury chests.</li>
 *   <li><b>Eloyion Wings</b> (worn in the chest slot) let you fly as in Creative: tap jump twice. They lie in the Crown
 *       Treasury about one chest in eight, and almost never anywhere else.</li>
 *   <li><b>The Harvester's set</b> (bloomgrain patterns, like any armour): each piece gives a crop or plant a 15% chance of
 *       a double harvest, and the full set 75%.</li>
 * </ul>
 */
public final class MarshintineEloyion {
    private MarshintineEloyion() {}

    public static final int VERSION = 163;
    public static final int HARVESTER = 566, WINGS = 570;   // 566..569 the Harvester's helmet, smock, breeches and boots
    public static final int FIRST_ITEM = HARVESTER, LAST_ITEM = WINGS;
    static final int HOST = MarshintineStates114.STONE_HOST;

    static boolean on() { MarshintineWorldgenSettings s = MarshintineTerrainGen.active; return s != null && s.genVersion >= VERSION; }

    // ------------------------------------------------------------------ the wings

    /** Whether the worn armour includes the Eloyion Wings (unbroken). */
    public static boolean wingsOn(int[] armour) { return (armour != null && armour.length > 1 && armour[1] == WINGS) || MarshintineBaubles.has(WINGS); }   /* v0.1.112: or on the back slot */

    /** Flight is allowed in Creative, in Spectator, or with the wings on. */
    public static boolean mayFly(boolean creative, boolean spectator, int[] armour) { return creative || spectator || wingsOn(armour); }

    // ------------------------------------------------------------------ the Harvester's set

    public static boolean isHarvester(int id) { return id >= HARVESTER && id <= HARVESTER + 3; }

    /** How many Harvester's pieces are worn. */
    public static int harvesterPieces(int[] armour) { int n = 0; if (armour != null) for (int i = 0; i < armour.length && i < 4; i++) if (armour[i] == HARVESTER + i) n++; return n; }

    /** The chance of a double harvest: 15% a piece, 75% for the whole set. */
    public static double doubleChance(int[] armour) { int n = harvesterPieces(armour); return Math.min(1.0, (n >= 4 ? 0.75 : 0.15 * n) + MarshintineBaubles.harvestBonus()); }   /* v0.1.112 the Amulet of the Furrow */

    /** The harvest multiplier for one harvest: 2 when the set's luck holds, else 1. */
    public static int harvestMultiplier(int[] armour, Random rng) { double c = doubleChance(armour); return c > 0 && rng.nextDouble() < c ? 2 : 1; }

    // ------------------------------------------------------------------ the statues and the crown

    /** The statues on a gallery at height y (and the two at the crown): their feet {x, y, z} and the angle they face along. */
    public static List<double[]> statues(MarshintineShatteredTower.Tower t, int y) {
        List<double[]> out = new ArrayList<>();
        if (!on() || t == null) return out;
        if (y == MarshintineShatteredTower.CROWN) {
            out.add(new double[]{t.x() + 0.5, y + 1, t.z() + 6.5, Math.PI / 2}); out.add(new double[]{t.x() + 0.5, y + 1, t.z() - 5.5, Math.PI / 2});   // wings spread east and west
            return out;
        }
        if (Math.floorMod(y, MarshintineShatteredTower.TURN) != 0 || y <= MarshintineShatteredTower.BASE + 4 || y == MarshintineShatteredTower.CONCOURSE_Y || y >= MarshintineShatteredTower.CROWN) return out;
        if (y >= MarshintineShatteredTower.BREAK_LOW - 30 && y <= MarshintineShatteredTower.BREAK_HIGH + 30) return out;
        double r = MarshintineShatteredTower.radius(y);
        if (r < 16) return out;
        int k = (MarshintineShatteredTower.phase(y) + 20) % MarshintineShatteredTower.TURN;   // the reliquary's side
        double base = (k + 0.5) / MarshintineShatteredTower.TURN * Math.PI * 2, d = r - 10;
        for (double off : new double[]{Math.PI / 4, -Math.PI / 4, 3 * Math.PI / 4, -3 * Math.PI / 4}) {
            double a = base + off;
            out.add(new double[]{t.x() + 0.5 + Math.cos(a) * d, y + 1, t.z() + 0.5 + Math.sin(a) * d, a});
        }
        return out;
    }

    /** A statue's blocks: {x, y, z, meta}: a pillar plinth, a marble body and head, stone wings half-spread along the wall. */
    public static List<int[]> statueBlocks(double[] s) {
        List<int[]> b = new ArrayList<>();
        int x = (int) Math.floor(s[0]), y = (int) s[1], z = (int) Math.floor(s[2]);
        double tx = -Math.sin(s[3]), tz = Math.cos(s[3]);   // along the wall
        int ux = (int) Math.round(tx), uz = (int) Math.round(tz);
        if (ux == 0 && uz == 0) ux = 1;
        b.add(new int[]{x, y, z, MarshintineSky.S_CHEVRON_LIT});   // a glowing plinth: the guardians stand in their own light
        b.add(new int[]{x, y + 1, z, MarshintineEonTemples.S_MARBLE});
        b.add(new int[]{x, y + 2, z, MarshintineEonTemples.S_MARBLE});
        b.add(new int[]{x, y + 3, z, MarshintineEonTemples.S_MARBLE});
        for (int side = -1; side <= 1; side += 2) {
            b.add(new int[]{x + ux * side, y + 2, z + uz * side, MarshintineSky.S_CRACKED_SKY_BRICK});
            b.add(new int[]{x + ux * side * 2, y + 3, z + uz * side * 2, MarshintineSky.S_CRACKED_SKY_BRICK});
            b.add(new int[]{x + ux * side * 2, y + 4, z + uz * side * 2, MarshintineEonTemples.S_GOLD_BLOCK});   // a gilded wing-tip
        }
        return b;
    }

    /** Where the Crown's Sky Forge stands. */
    public static int[] crownForge(MarshintineShatteredTower.Tower t) { return new int[]{t.x(), MarshintineShatteredTower.CROWN + 1, t.z() + 3}; }   // beside the Quantum Heart, between the treasury chests

    /** Sets the statues and the crown's forge that fall in this chunk (after the tower is built). */
    public static void apply(InfiniteChunkWorld.Chunk c, MarshintineShatteredTower.Tower t) {
        if (!on() || t == null) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (Math.abs(t.x() - (x0 + 8)) > MarshintineShatteredTower.REACH + 20 || Math.abs(t.z() - (z0 + 8)) > MarshintineShatteredTower.REACH + 20) return;
        for (int y = Math.floorDiv(MarshintineShatteredTower.BASE, MarshintineShatteredTower.TURN) * MarshintineShatteredTower.TURN + MarshintineShatteredTower.TURN; y <= MarshintineShatteredTower.CROWN; y += MarshintineShatteredTower.TURN)
            for (double[] s : statues(t, y)) for (int[] b : statueBlocks(s)) put(c, b[0], b[1], b[2], b[3]);
        int[] f = crownForge(t);
        put(c, f[0], f[1], f[2], MarshintineSkyForge.S_FORGE);
    }

    static void put(InfiniteChunkWorld.Chunk c, int x, int y, int z, int meta) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        c.set(lx, y, lz, (byte) HOST); c.setMeta(lx, y, lz, meta);
    }

    // ------------------------------------------------------------------ art

    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == WINGS) {   // two pale feathered wings, gold at the shoulder, a glow at the tips
            for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 7; k++) {
                int x0 = 7 + (side < 0 ? 0 : 1) + side * (1 + k);
                for (int y = 3 + k / 2; y <= 13 - k; y++) px(t, x0, y, y == 13 - k ? 0xFFB8C8E8 : (y + k) % 3 == 0 ? 0xFFD8E2F4 : 0xFFF6F8FF);
                if (k >= 5) px(t, x0, 3 + k / 2, 0xFFFFF4B0);
            }
            px(t, 7, 4, 0xFFF0D478); px(t, 8, 4, 0xFFF0D478); px(t, 7, 5, 0xFFC8A040); px(t, 8, 5, 0xFFC8A040);
            return t;
        }
        if (isHarvester(id)) {   // straw-woven gear, green-banded
            int piece = id - HARVESTER, straw = 0xFFD8B860, dark = 0xFFA8863A, band = 0xFF5E9A3E;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                boolean in = switch (piece) {
                    case 0 -> (y >= 6 && y <= 8 && x >= 1 && x <= 14) || (y >= 2 && y <= 6 && x >= 4 && x <= 11);   // a wide-brimmed hat
                    case 1 -> y >= 2 && y <= 14 && x >= 2 && x <= 13 && !(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12));
                    case 2 -> y >= 2 && y <= 14 && x >= 3 && x <= 12 && !(y >= 6 && x >= 7 && x <= 8);
                    default -> y >= 7 && y <= 13 && ((x >= 2 && x <= 6) || (x >= 9 && x <= 13));
                };
                if (in) t[y * 16 + x] = (piece == 0 && y == 6) || (piece > 0 && y == (piece == 3 ? 9 : 5)) ? band : (x + y) % 3 == 0 ? dark : straw;
            }
            return t;
        }
        return null;
    }
}
