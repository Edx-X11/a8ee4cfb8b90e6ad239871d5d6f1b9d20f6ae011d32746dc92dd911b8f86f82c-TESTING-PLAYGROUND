package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/** v0.1.175 The Taller World: Y -8196 .. 8187, the deeper strata (tiers IV .. VI) in new realms, banded meshing. */
public class V01175TallerWorldTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    static MarshintineWorldgenSettings gen(int v) { MarshintineWorldgenSettings s = new MarshintineWorldgenSettings(); s.genVersion = v; return s; }

    static byte[][] section(long seed, int cx, int cz, int y) {
        byte[] o = new byte[4096];
        byte[] m = MarshintineDeepStrata.generate(seed, cx, cz, InfiniteChunkWorld.sectionOf(y), o);
        return new byte[][]{o, m};
    }

    public static void main(String[] a) throws Exception {
        // ---------------- the height ----------------
        check("the world is Y -8196 .. 8187: 16,384 blocks, 1,024 sections", InfiniteChunkWorld.MIN_Y == -8196 && InfiniteChunkWorld.MAX_Y == 8188 && InfiniteChunkWorld.WORLD_HEIGHT == 16384 && InfiniteChunkWorld.SECTIONS * 16 == 16384);
        check("the section grid is the old one, so every saved section keeps its place", Math.floorMod(-2308 - InfiniteChunkWorld.MIN_Y, 16) == 0 && Math.floorMod(2044 - InfiniteChunkWorld.MAX_Y, 16) == 0);
        boolean grid = true;
        for (int y : new int[]{-8196, -8180, -2308, -2300, -101, -100, 0, 64, 2043, 2044, 8187}) grid &= InfiniteChunkWorld.sectionBaseY(InfiniteChunkWorld.sectionOf(y)) <= y && y < InfiniteChunkWorld.sectionBaseY(InfiniteChunkWorld.sectionOf(y)) + 16;
        check("sections cover every Y once", grid && InfiniteChunkWorld.sectionOf(-8196) == 0 && InfiniteChunkWorld.sectionOf(8187) == 1023 && InfiniteChunkWorld.inWorld(8187) && !InfiniteChunkWorld.inWorld(8188) && InfiniteChunkWorld.inWorld(-8196) && !InfiniteChunkWorld.inWorld(-8197));
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getBlock(0, 64, 0);
        w.setBlock(1, 8187, 1, (byte) 3); w.setBlock(1, 5000, 1, (byte) 4); w.setBlock(1, -8190, 1, (byte) 3);
        check("blocks can be set at the very top and bottom", w.getBlock(1, 8187, 1) == 3 && w.getBlock(1, 5000, 1) == 4 && w.getBlock(1, -8190, 1) == 3);

        // ---------------- floors ----------------
        check("the floor: -2300 in older realms, -8180 in new ones, -2300 in Superflat and the like",
                InfiniteChunkWorld.floorY(gen(172)) == -2300 && InfiniteChunkWorld.floorY(gen(173)) == -8180 && InfiniteChunkWorld.floorY(null) == -2300
                && MarshintineWorld114.GEN_VERSION >= MarshintineDeepStrata.DEEPER_VERSION && !MarshintineDeepStrata.deeper(gen(172)));
        MarshintineWorldgenSettings flat = gen(173); flat.preset = 1;
        check("presets keep the classic floor", InfiniteChunkWorld.floorY(flat) == -2300);
        check("tiers and their names", MarshintineDeepStrata.tier(0) == 0 && MarshintineDeepStrata.tier(-500) == 1 && MarshintineDeepStrata.tier(-2299) == 3 && MarshintineDeepStrata.tier(-3000) == 4 && MarshintineDeepStrata.tier(-4700) == 5 && MarshintineDeepStrata.tier(-7000) == 6
                && MarshintineDeepStrata.tierName(4).equals("THE CRYSTAL HALLS") && MarshintineDeepStrata.tierName(5).equals("THE HUSHED DEEP") && MarshintineDeepStrata.tierName(6).equals("THE ROOT FIRE"));

        // ---------------- an older realm's deep is exactly as it was ----------------
        MarshintineWorldgenSettings saved = MarshintineTerrainGen.active;
        try {
            MarshintineTerrainGen.active = gen(172);
            long[][] want = {{0, 0, -116, 0xa392ecb6L}, {3, -2, -500, 0x79e6dad7L}, {-7, 5, -1000, 0x6ab687dfL}, {12, 9, -1500, 0x9dc36719L}, {1, 1, -2000, 0x6e96c318L}, {-4, -4, -2292, 0xf4d8301dL}, {2, 2, -2308, 0xeb51b91dL}, {9, -3, -1940, 0x6278ee18L}};
            boolean same = true;
            for (long[] q : want) {
                byte[][] s = section(20261228L, (int) q[0], (int) q[1], (int) q[2]);
                CRC32 c = new CRC32(); c.update(s[0]); if (s[1] != null) c.update(s[1]);
                if (c.getValue() != q[3]) { same = false; System.out.println("  changed: " + Arrays.toString(q)); }
            }
            check("an older realm's deep strata generate byte for byte as in v0.1.174", same);
            check("and nothing under its floor", MarshintineDeepStrata.generate(20261228L, 0, 0, InfiniteChunkWorld.sectionOf(-3000), new byte[4096]) == null);

            // ---------------- a new realm goes deeper ----------------
            MarshintineTerrainGen.active = gen(173);
            check("a new realm's -2300 is no floor: no bedrock in the old floor rows", !contains(section(20261228L, 4, 4, -2300)[0], (byte) 170));
            int corundum = 0, clusters = 0, air4 = 0;
            for (int cx = -6; cx <= 6; cx += 3) for (int cz = -6; cz <= 6; cz += 3) {
                byte[][] s = section(20261228L, cx, cz, -2900);
                for (int i = 0; i < 4096; i++) {
                    if (s[0][i] == 0) air4++;
                    if (s[0][i] == 48) clusters++;
                    if (s[0][i] == 25 && s[1] != null && s[1][i] == MarshintineStates114.S_BUDDING_CORUNDUM) corundum++;
                }
            }
            check("the Crystal Halls: open halls, budding corundum walls, corundum clusters on the floors (" + corundum + ", " + clusters + ")", corundum > 200 && clusters > 0 && air4 > 4000);
            int air5 = 0, total5 = 0, water5 = 0;
            for (int cx = -6; cx <= 6; cx += 3) for (int cz = -6; cz <= 6; cz += 3) { byte[] s = section(20261228L, cx, cz, -4700)[0]; for (byte b : s) { total5++; if (b == 0) air5++; if (b == 6) water5++; } }
            check("the Hushed Deep is wide open (" + air5 * 100 / total5 + "% air), and holds no water", air5 * 10 > total5 * 3 && water5 == 0);
            int magma = 0, obsidian = 0;
            for (int cx = -9; cx <= 9; cx += 3) for (int cz = -9; cz <= 9; cz += 3) for (int y : new int[]{-7700, -7500, -6500}) {
                byte[][] s = section(20261228L, cx, cz, y);
                for (int i = 0; i < 4096; i++) { if (s[0][i] == 39) magma++; if (s[0][i] == 25 && s[1] != null && s[1][i] == MarshintineStates114.S_OBSIDIAN) obsidian++; }
            }
            check("the Root Fire: obsidian and magma (" + obsidian + ", " + magma + ")", magma > 100 && obsidian > 1000);
            byte[] fl = section(20261228L, 0, 0, -8180)[0];
            int bed = 0; for (int i = 0; i < 4096; i++) if (fl[i] == (byte) 170) bed++;
            check("bedrock lies at -8180, and nothing is made below it", bed >= 256 && MarshintineDeepStrata.generate(20261228L, 0, 0, InfiniteChunkWorld.sectionOf(-8190), new byte[4096]) == null
                    && rowAll(fl, -8180, (byte) 170));
            check("the deeper tiers are pure functions of seed and place", Arrays.equals(section(5L, 3, 3, -5000)[0], section(5L, 3, 3, -5000)[0]) && !Arrays.equals(section(5L, 3, 3, -5000)[0], section(6L, 3, 3, -5000)[0]));
            check("void fog: from -7600 in a new realm, from -1900 in an older one",
                    MarshintineAtmosphere.voidFog(-7000, 300, true)[4] == 0f && MarshintineAtmosphere.voidFog(-8000, 300, true)[4] > 0.2f && MarshintineDeepStrata.voidFogY(gen(172)) == -1900);
        } finally { MarshintineTerrainGen.active = saved; }

        // ---------------- saves ----------------
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(2, 3);
        c.set(0, -8000, 0, (byte) 3); c.set(5, 7000, 5, (byte) 4); c.set(1, 64, 1, (byte) 1);
        InfiniteChunkWorld.Chunk back = MarshintineRegionXli.decode(MarshintineRegionXli.encode(MarshintineRegionXli.snapshotOf(c)));
        check("a region holds blocks 8,000 down and 7,000 up", back.get(0, -8000, 0) == 3 && back.get(5, 7000, 5) == 4 && back.get(1, 64, 1) == 1);
        check("a region from before keeps its sections at the same Y (sections are saved by absolute Y)", MarshintineRegionXlav.sectionFor(-2308) == InfiniteChunkWorld.sectionOf(-2308) && MarshintineRegionXlav.sectionFor(2028) == InfiniteChunkWorld.sectionOf(2028));
        check("co-op peers must both have the taller world", MarshintineCoop.VERSION == 4);

        // ---------------- banded meshing ----------------
        InfiniteChunkWorld mw = new InfiniteChunkWorld();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(dx, dz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { for (int y = -100; y <= 60; y++) ch.set(x, y, z, (byte) 3); ch.set(x, 61, z, (byte) 1); }
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -7010; y <= -6980; y++) if (y < -7005 || y > -6985 || (x + z) % 5 == 0) ch.set(x, y, z, (byte) 3);   // a cave 7,000 down
            mw.chunks.put(InfiniteChunkWorld.key(dx, dz), ch);
        }
        MarshintineMeshBuilder.Snapshot snap = MarshintineMeshBuilder.captureSnapshot(mw, mw.chunks.get(InfiniteChunkWorld.key(0, 0)), 1L, 8, -6995, 8, 0, 0.5f);
        check("a column with a long gap is meshed as two bands, each only as tall as its blocks (" + snap.yCount + ", " + (snap.below == null ? -1 : snap.below.yCount) + ")",
                snap.below != null && snap.yCount < 200 && snap.below.yCount < 80 && snap.below.below == null && snap.yBase >= -112 && snap.below.yBase <= -7010);
        boolean allCapped = true; for (boolean b : snap.below.capped) allCapped &= b;
        check("the lower band knows the ground above keeps the sky off", allCapped);
        MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(snap, 1);
        check("both bands are drawn: the surface as surface, the deep cave as deep geometry", md.opaqueVertices > 0 && md.deepVertices > 0);
        InfiniteChunkWorld solo = new InfiniteChunkWorld();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) solo.chunks.put(InfiniteChunkWorld.key(dx, dz), mw.chunks.get(InfiniteChunkWorld.key(dx, dz)));
        InfiniteChunkWorld.Chunk only = new InfiniteChunkWorld.Chunk(5, 5); only.set(1, 64, 1, (byte) 3); solo.chunks.put(InfiniteChunkWorld.key(5, 5), only);
        MarshintineMeshBuilder.Snapshot one = MarshintineMeshBuilder.captureSnapshot(solo, only, 1L, 8, 64, 8, 0, 0.5f);
        check("an ordinary column is still one band", one.below == null);

        // ---------------- position keys hold every Y ----------------
        boolean keys = true;
        for (int y : new int[]{-8196, -8000, -2309, -2049, 0, 2048, 4097, 8000, 8187}) {
            long f = MarshintineFluidEngine.pack(-12345, y, 54321), m = MarshintineMarshdust.pack(777, y, -888), fa = MarshintineFarm.pack(-3, y, 4), ch = MarshintineChests.key(9, y, -9);
            keys &= MarshintineFluidEngine.ux(f) == -12345 && MarshintineFluidEngine.uy(f) == y && MarshintineFluidEngine.uz(f) == 54321
                    && MarshintineMarshdust.ux(m) == 777 && MarshintineMarshdust.uy(m) == y && MarshintineMarshdust.uz(m) == -888
                    && MarshintineFarm.ux(fa) == -3 && MarshintineFarm.uy(fa) == y && MarshintineFarm.uz(fa) == 4
                    && MarshintineChests.kx(ch) == 9 && MarshintineChests.ky(ch) == y && MarshintineChests.kz(ch) == -9;
            long as = MarshintineAstral.pack(2, -100000, y, 99999);
            keys &= MarshintineAstral.dimOf(as) == 2 && MarshintineAstral.xOf(as) == -100000 && MarshintineAstral.yOf(as) == y && MarshintineAstral.zOf(as) == 99999;
        }
        check("water, Marshdust, farms, chests and chunk loaders key every Y of the taller world (13 bits wrapped)", keys
                && MarshintineLeafDecay.key(1, 5000, 1) != MarshintineLeafDecay.key(1, 5000 - 4096, 1) && MarshintineAltarBook.key(1, -3000, 1) != MarshintineAltarBook.key(1, -3000 + 4096, 1));
        check("an older realm's shapes stay put: the Hollow's Void Strands still end at 2043, mountains are still capped at 2036",
                MarshintineOldKeeps.HOLLOW_CEIL == 2043 && new MarshintineWorldgenSettings().peakLimit == 2036);

        // ---------------- the rest ----------------
        String app = src("MarshintineGameApp.java"), far = src("MarshintineFarTerrain.java"), f3 = src("MarshintineFieldNotes.java");
        check("no sun or stars through the unstreamed rock of the deep", app.contains("if (camEyeY >= InfiniteChunkWorld.BASE_MIN_Y || ex > 0.5f) HorizonSkyRenderer.renderCelestials("));
        check("the far land skips empty sections; F3 names the stratum below Y -100", far.contains("skip empty sections (the world is 16,384 tall)") && f3.contains("\"STRATUM: \" + MarshintineDeepStrata.tierName(stratum)"));
        check("ropes and lifts stop at the realm's own floor", src("MarshintineVerticality.java").contains("yy > InfiniteChunkWorld.floorY()"));

        System.out.println("V01175TallerWorldTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01175 TESTS PASSED");
        else System.exit(1);
    }

    static boolean contains(byte[] a, byte v) { for (byte b : a) if (b == v) return true; return false; }

    static boolean rowAll(byte[] sec, int y, byte v) {
        int ly = (y - InfiniteChunkWorld.MIN_Y) & 15;
        for (int i = 0; i < 256; i++) if (sec[(ly << 8) | i] != v) return false;
        return true;
    }
}
