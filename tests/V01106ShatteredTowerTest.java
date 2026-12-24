package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.106 the Shattered Tower of Marshintine: one per realm, from the highest cloud to the lowest rock. */
public class V01106ShatteredTowerTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final int HOST = MarshintineStates114.STONE_HOST;
    static final Map<Long, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static long seed;
    static InfiniteChunkWorld.Chunk chunk(int cx, int cz) {
        return CH.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; });
    }
    static int id(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }
    static int meta(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).meta(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }

    public static void main(String[] a) throws Exception {
        seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 161, "new realms generate at version 161 (the Shattered Tower)");
        MarshintineShatteredTower.Tower t = MarshintineShatteredTower.tower(seed);
        double d0 = Math.hypot(t.x(), t.z());
        System.out.printf("  the tower stands at %d, %d (%.0f blocks from the home isle)%n", t.x(), t.z(), d0);
        check(d0 >= 1490 && d0 <= 2110, "one tower, 1,500 to 2,100 blocks out");
        Set<String> spots = new HashSet<>();
        for (long s = 1; s <= 40; s++) { MarshintineShatteredTower.Tower q = MarshintineShatteredTower.tower(s); spots.add(q.x() + "," + q.z()); }
        check(spots.size() >= 38, "each realm has its own place for it");
        t = MarshintineShatteredTower.tower(seed);

        // the Sky keeps clear of it
        boolean clear = true;
        for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, t.x() - 250, t.z() - 250, t.x() + 250, t.z() + 250))
            if (Math.hypot(i.x() - t.x(), i.z() - t.z()) < MarshintineShatteredTower.CLEAR) clear = false;
        check(clear, "no isle within " + MarshintineShatteredTower.CLEAR + " blocks of its axis");
        check(MarshintineCrokelins.strength(seed, t.x() + 100, t.z()) == 0, "no Crokelin field round it");
        boolean noPlain = true;
        for (MarshintineFluxPlains.Plain p : MarshintineFluxPlains.plainsNear(seed, t.x() - 200, t.z() - 200, t.x() + 200, t.z() + 200))
            for (int x = t.x() - 120; x <= t.x() + 120; x += 8) for (int z = t.z() - 120; z <= t.z() + 120; z += 8) if (MarshintineFluxPlains.column(p, x, z) != null) noPlain = false;
        check(noPlain, "and no FluxPlain");

        // the shape, top to bottom
        int[] profile = {-98, -60, 0, 100, 200, 300, 380, 470, 600, 700, 800, 880};
        StringBuilder sb = new StringBuilder();
        boolean solid = true;
        for (int y : profile) {
            int outer = 0;
            for (int r = 80; r >= 0; r--) if (id(t.x() + r, y, t.z()) != 0) { outer = r; break; }
            sb.append(" y").append(y).append(":").append(outer);
        }
        System.out.println("  outer wall by height:" + sb);
        double rRoot = MarshintineShatteredTower.radius(-95);
        check(rRoot > 55 && id(t.x() + (int) rRoot - 1, -95, t.z()) != 0 && id(t.x() + (int) rRoot - 1, 0, t.z()) == 0, "the root flares " + (int) (rRoot * 2) + " blocks wide at the bottom of the Sky");
        double r300 = MarshintineShatteredTower.radius(300);
        int wall300 = id(t.x() + (int) r300 - 2, 310, t.z() + 0);
        int nWall = 0; for (int k = 0; k < 64; k++) { double ang = k * Math.PI / 32 + 0.11; if (id(t.x() + (int) Math.round(Math.cos(ang) * (r300 - 1.5)), 330, t.z() + (int) Math.round(Math.sin(ang) * (r300 - 1.5))) != 0) nWall++; }
        check(nWall > 50, "a walled trunk (" + nWall + " of 64 points round it at Y 330)");
        int hollow = 0; for (int r = 4; r < r300 - 8; r++) if (id(t.x() + r, 330, t.z() + 3) == 0) hollow++;
        check(hollow > r300 - 16, "hollow inside");
        int heart = 0; for (int y = -90; y <= 880; y += 10) if (id(t.x(), y, t.z()) == 49 && (y > 400 && y < 585 || meta(t.x() + 1, y, t.z() + 1) == MarshintineStarfall.S_QUANTUM_ORE)) heart++;
        check(heart >= 95, "the Quantum Heart, a core of light sheathed in quantum stone, runs the whole height through the break (" + heart + " of 98)");
        int gapWall = 0; for (int k = 0; k < 32; k++) { double ang = k * Math.PI / 16; double rr = MarshintineShatteredTower.radius(492) - 1.5; if (id(t.x() + (int) Math.round(Math.cos(ang) * rr), 492, t.z() + (int) Math.round(Math.sin(ang) * rr)) != 0) gapWall++; }
        check(gapWall <= 3, "broken away in the middle (" + gapWall + " of 32 wall points at Y 492)");
        int shards = 0; for (MarshintineShatteredTower.Tower tt = t; shards == 0; ) { for (double[] s : tt.shards()) if (id((int) s[0], (int) s[1], (int) s[2]) != 0) shards++; break; }
        check(shards >= 30, "with its shards hanging in the gap (" + shards + " of 40)");
        int spireWall = 0; for (int k = 0; k < 32; k++) { double ang = k * Math.PI / 16; double rr = MarshintineShatteredTower.radius(700) - 1.5; if (id(t.x() + (int) Math.round(Math.cos(ang) * rr), 700, t.z() + (int) Math.round(Math.sin(ang) * rr)) != 0) spireWall++; }
        check(spireWall >= 26, "the spire stands above the break");
        check(id(t.x(), 896, t.z()) != 0 && id(t.x(), 899, t.z()) == 0, "rising to a needle at Y 896");
        int spikes = 0; double rc = MarshintineShatteredTower.radius(MarshintineShatteredTower.CROWN);
        for (int k = 0; k < 8; k++) { double ang = k * Math.PI / 4; if (meta(t.x() + (int) Math.round(Math.cos(ang) * (rc + 3)), MarshintineShatteredTower.CROWN + 4, t.z() + (int) Math.round(Math.sin(ang) * (rc + 3))) == MarshintineEonTemples.S_GOLD_BLOCK) spikes++; }
        check(spikes >= 6, "crowned with gold spikes (" + spikes + " of 8)");
        int bands = 0; for (int y = 0; y < 400; y += 40) if (meta(t.x() + (int) Math.floor(MarshintineShatteredTower.radius(y) - 0.6), y, t.z()) == MarshintineSky.S_CHEVRON_LIT) bands++;
        check(bands >= 7, "banded with glowing rings every 40 blocks (" + bands + ")");
        int glass = 0; for (int y = 0; y < 380; y++) for (int k = 0; k < 12; k++) { double ang = k * Math.PI / 6 + Math.PI / 12; double rr = MarshintineShatteredTower.radius(y) - 2; if (id(t.x() + (int) Math.round(Math.cos(ang) * rr), y, t.z() + (int) Math.round(Math.sin(ang) * rr)) == 26) glass++; }
        check(glass > 100, "with tall windows of glass (" + glass + " glass blocks sampled)");

        // the stair: a step at every rise, with headroom, from the root to the crown
        int missing = 0, low = 0;
        for (int y = -96; y < 830; y++) {
            if (y > 360 && y < 620) continue;   // the break
            int k = Math.floorMod(y - MarshintineShatteredTower.BASE, 40);
            double ang = (k + 0.5) / 40 * Math.PI * 2, rr = MarshintineShatteredTower.radius(y) - 5;
            int sx = t.x() + (int) Math.floor(Math.cos(ang) * rr + 0.5), sz = t.z() + (int) Math.floor(Math.sin(ang) * rr + 0.5);
            if (MarshintineShatteredTower.radius(y) < 14) continue;
            boolean found = false; int fx = sx, fz = sz;
            for (int ox = -1; ox <= 1 && !found; ox++) for (int oz = -1; oz <= 1 && !found; oz++) if (id(sx + ox, y, sz + oz) == HOST && meta(sx + ox, y, sz + oz) == MarshintineSky.S_SKY_BRICK && id(sx + ox, y + 1, sz + oz) == 0) { found = true; fx = sx + ox; fz = sz + oz; }
            if (!found) missing++;
            else if (id(fx, y + 2, fz) != 0) low++;
        }
        System.out.println("  stair: " + missing + " missing steps, " + low + " without headroom");
        check(missing <= 4 && low <= 10, "a stair winds up round the inside, a turn every 40 blocks");
        int galleries = 0; for (int y = -80; y < 360; y += 40) { double rr = MarshintineShatteredTower.radius(y) - 9; int g = 0; for (int k = 0; k < 16; k++) { double ang = k * Math.PI / 8; if (meta(t.x() + (int) Math.round(Math.cos(ang) * rr), y, t.z() + (int) Math.round(Math.sin(ang) * rr)) == MarshintineEonTemples.S_MOSAIC) g++; } if (g >= 10) galleries++; }
        check(galleries >= 9, "with a mosaic gallery ring at every turn (" + galleries + ")");
        int chests = 0, wrong = 0;
        for (int y = -80; y < MarshintineShatteredTower.CROWN; y += 40) {
            int[] p = MarshintineShatteredTower.galleryChest(t, y);
            if (p == null) continue;
            if (id(p[0], p[1], p[2]) == 14 && MarshintineShatteredTower.LOOT.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(p[0] + "," + p[1] + "," + p[2])) && id(p[0], p[1] + 1, p[2]) == 0) chests++; else wrong++;
        }
        check(chests >= 6 && wrong == 0, "a reliquary chest on every other gallery (" + chests + ")");
        boolean crown = true;
        for (int[] p : MarshintineShatteredTower.crownChests(t)) if (id(p[0], p[1], p[2]) != 14 || !MarshintineShatteredTower.LOOT_CROWN.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(p[0] + "," + p[1] + "," + p[2]))) crown = false;
        check(crown, "and the Crown Treasury under the spikes");

        // the Concourse and its doors
        int ground = 0, paved = 0, lamps = 0;
        for (int x = t.x() - 100; x <= t.x() + 100; x += 3) for (int z = t.z() - 100; z <= t.z() + 100; z += 3) {
            int i0 = id(x, MarshintineShatteredTower.CONCOURSE_Y, z);
            if (i0 == 1) ground++; else if (i0 == HOST && meta(x, MarshintineShatteredTower.CONCOURSE_Y, z) == MarshintineEonTemples.S_MOSAIC && Math.hypot(x - t.x(), z - t.z()) > r300) paved++;
        }
        for (int x = t.x() - 100; x <= t.x() + 100; x++) for (int z = t.z() - 100; z <= t.z() + 100; z++) if (id(x, MarshintineShatteredTower.CONCOURSE_Y + 4, z) == 49) lamps++;
        System.out.println("  Concourse: " + ground * 9 + " grass, " + paved * 9 + " paved, " + lamps + " lamps");
        check(ground * 9 > 15000, "the Concourse: a round isle of grass at Y 300");
        check(paved * 9 > 500 && lamps >= 16, "with four paved avenues lit by lamp pillars");
        int doors = 0;
        for (int k = 0; k < 4; k++) { double ang = k * Math.PI / 2; double rr = r300 - 1.5; int dx = t.x() + (int) Math.round(Math.cos(ang) * rr), dz = t.z() + (int) Math.round(Math.sin(ang) * rr);
            if (id(dx, MarshintineShatteredTower.CONCOURSE_Y + 2, dz) == 0 && id(dx, MarshintineShatteredTower.CONCOURSE_Y + 12, dz) == 0) doors++; }
        check(doors == 4, "four great arched doors into the tower");
        int hall = 0; for (int r = 4; r < r300 - 8; r += 2) if (id(t.x() + r, MarshintineShatteredTower.CONCOURSE_Y, t.z() + 1) == HOST) hall++;
        check(hall > (r300 - 12) / 2 - 2, "opening on the floor of the Hall of Arrival");

        // titles, loot, lore
        float[] g = {0.5f, 0.5f, 0.5f}, l = {0.5f, 0.5f, 0.5f};
        MarshintineShatteredTower.tint(seed, t.x() + 60, t.z(), g, l);
        check(Arrays.equals(g, MarshintineFluxPlains.GRASS_TINT), "the Concourse's grass stays green");
        String[] tt = MarshintineFluxPlains.title(seed, t.x() + 50, MarshintineShatteredTower.CONCOURSE_Y + 2, t.z());
        check(tt != null && tt[1].equals("The Shattered Tower of Marshintine"), "its name shows as you arrive");
        check("crypt".equals(MarshintineBooks.familyOf(MarshintineShatteredTower.LOOT)) && "crypt".equals(MarshintineBooks.familyOf(MarshintineShatteredTower.LOOT_CROWN)), "its books are the Eonfolk's");
        String data = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(data.contains("\"" + MarshintineShatteredTower.LOOT + "\"") && data.contains("\"" + MarshintineShatteredTower.LOOT_CROWN + "\""), "its loot tables are in the data pack");

        // cost
        long t0 = System.nanoTime(); int built = 0;
        for (int cx = Math.floorDiv(t.x() - 80, 16); cx <= Math.floorDiv(t.x() + 80, 16); cx += 3) for (int cz = Math.floorDiv(t.z() - 80, 16); cz <= Math.floorDiv(t.z() + 80, 16); cz += 3) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); built++; }
        double ms = (System.nanoTime() - t0) / 1e6 / built;
        System.out.printf("  %.1f ms per chunk round the tower%n", ms);
        check(ms < 250, "and it builds in reasonable time");

        // older realms
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 160; MarshintineTerrainGen.active = old;
        check(MarshintineShatteredTower.tower(seed) == null && MarshintineShatteredTower.distance(seed, t.x(), t.z()) == Double.MAX_VALUE, "realms from before 0.1.106 have no tower, and their isles are unchanged");
        MarshintineTerrainGen.active = st;

        System.out.println(fails == 0 ? "ALL " + n + " SHATTERED TOWER CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
