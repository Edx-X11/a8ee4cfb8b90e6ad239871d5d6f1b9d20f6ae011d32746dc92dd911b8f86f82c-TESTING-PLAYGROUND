package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.63: the Kept Gardens, biospheres far below the world. */
public class V0163KeptGardensTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static MarshintineWorldgenSettings st(int v) { var s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; return s; }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            MarshintineTerrainGen.active = st(138);
            check(MarshintineWorld114.GEN_VERSION >= 138 && MarshintineDeepSpheres.on(), "new realms get the Kept Gardens");
            int n = 0, minY = 0, maxY = -9999, minR = 99, maxR = 0; MarshintineDeepSpheres.Garden g = null;
            for (int gx = -5; gx < 5; gx++) for (int gz = -5; gz < 5; gz++) { var q = MarshintineDeepSpheres.of(seed, gx, gz); if (q == null) continue; n++;
                minY = Math.min(minY, q.sphere().y()); maxY = Math.max(maxY, q.sphere().y()); minR = Math.min(minR, q.sphere().r()); maxR = Math.max(maxR, q.sphere().r()); if (g == null) g = q; }
            check(n > 25 && n < 75, "one cell in two of 1100 blocks has one (" + n + " in 100)");
            check(minY >= -1090 && maxY <= -910, "around Y -1000, in the Basalt Deeps (" + minY + " .. " + maxY + ")");
            check(minR >= 22 && maxR <= 30 && maxR > 20, "bigger than the Hollow's spheres (radius " + minR + " .. " + maxR + ", the Hollow's 13 .. 20)");
            var s = g.sphere();
            Map<Long, byte[]> blocks = new HashMap<>(), metas = new HashMap<>();
            int s0 = InfiniteChunkWorld.sectionOf(s.y() - s.r() - 16), s1 = InfiniteChunkWorld.sectionOf(s.y() + s.r() + 40);
            int ccx = Math.floorDiv(s.x(), 16), ccz = Math.floorDiv(s.z(), 16), span = 7, secs = 0; long t0 = System.nanoTime();
            for (int cx = ccx - span; cx <= ccx + span; cx++) for (int cz = ccz - span; cz <= ccz + span; cz++) for (int si = s0; si <= s1; si++) {
                byte[] out = new byte[4096]; byte[] m = MarshintineDeepStrata.generate(seed, cx, cz, si, out); secs++;
                long key = (((long) cx) << 40) ^ (((long) cz & 0xFFFFF) << 16) ^ si; blocks.put(key, out); if (m != null) metas.put(key, m);
            }
            double ms = (System.nanoTime() - t0) / 1e6 / secs;
            class W { int id(int x, int y, int z) { int si = InfiniteChunkWorld.sectionOf(y); long key = (((long) Math.floorDiv(x, 16)) << 40) ^ (((long) Math.floorDiv(z, 16) & 0xFFFFF) << 16) ^ si; byte[] b = blocks.get(key); if (b == null) return -1;
                    return b[((y - InfiniteChunkWorld.sectionBaseY(si)) << 8) | (Math.floorMod(x, 16) << 4) | Math.floorMod(z, 16)] & 0xFF; }
                int meta(int x, int y, int z) { int si = InfiniteChunkWorld.sectionOf(y); long key = (((long) Math.floorDiv(x, 16)) << 40) ^ (((long) Math.floorDiv(z, 16) & 0xFFFFF) << 16) ^ si; byte[] b = metas.get(key); if (b == null) return 0;
                    return b[((y - InfiniteChunkWorld.sectionBaseY(si)) << 8) | (Math.floorMod(x, 16) << 4) | Math.floorMod(z, 16)] & 0xFF; } }
            W w = new W();
            int glass = 0, grass = 0, logs = 0, nero = 0, hollowstone = 0, chest = 0, airInside = 0, caveAir = 0;
            for (int x = s.x() - s.r() - 16; x <= s.x() + s.r() + 16; x++) for (int z = s.z() - s.r() - 16; z <= s.z() + s.r() + 16; z++) for (int y = s.y() - s.r() - 14; y <= s.y() + s.r() + 12; y++) {
                int id = w.id(x, y, z); if (id < 0) continue; int m = w.meta(x, y, z);
                double d = Math.sqrt(Math.pow(x + 0.5 - s.x(), 2) + Math.pow(y + 0.5 - s.y(), 2) + Math.pow(z + 0.5 - s.z(), 2));
                if (id == 26) glass++; if (id == 1) grass++; if (id == 4) logs++; if (id == 14) chest++;
                if (id == 25 && m == MarshintineNeroStone.S_NEROSTONE) nero++;
                if (id == 25 && m == MarshintineOldKeeps.S_HOLLOWSTONE) hollowstone++;
                if (id == 0 && d < s.r() - 2 && y > s.y() + 2) airInside++;
                if (id == 0 && d > s.r() + 2) caveAir++;
            }
            check(glass > 2000 && hollowstone > 300, "a glass sphere on a hollowstone bowl, just like the Hollow's (" + glass + " glass, " + hollowstone + " hollowstone)");
            check(grass > 600 && airInside > 10000, "a living garden inside (" + grass + " grass, " + logs + " log blocks, kind: " + MarshintineHollowSpheres.KINDS[s.kind()] + ")");
            check(nero >= 20, "lit by a sun of NeroStone at the top of the dome (" + nero + " NeroStone)");
            check(caveAir > 50000, "sitting in its own vast cavern (" + caveAir + " blocks of open air round it)");
            { int[] ax0 = MarshintineDeepSpheres.axis(g.door()); int cxx = s.x() + ax0[0] * (s.r() - 5), czz = s.z() + ax0[1] * (s.r() - 5); int sy = MarshintineHollowSpheres.surface(seed, s, cxx, czz);
              System.out.println("chest spot " + cxx + "," + czz + " surf " + sy + " ids " + w.id(cxx, sy, czz) + "/" + w.id(cxx, sy + 1, czz) + "/" + w.id(cxx, sy + 2, czz) + " count " + chest); }
            check(chest == 1, "a gardener's chest just inside the door");
            int[] ax = MarshintineDeepSpheres.axis(g.door()); int dx = s.x() + ax[0] * (s.r() - 1), dz = s.z() + ax[1] * (s.r() - 1);
            boolean door = w.id(dx, s.y() + 1, dz) == 0 && w.id(dx, s.y() + 2, dz) == 0;
            int bridge = 0; for (int k = s.r() + 2; k < s.r() + 14; k++) if (w.id(s.x() + ax[0] * k, s.y(), s.z() + ax[1] * k) == 25) bridge++;
            check(door && bridge >= 10, "a door in the glass and a bridge across the cavern (" + bridge + " blocks of deck)");
            check(ms < 10, String.format("its deep sections generate fast (%.2f ms each)", ms));
            // life, books, title
            check(s.equals(MarshintineDeepSpheres.near(seed, s.x() + 0.5, s.y() + 2, s.z() + 0.5)) && MarshintineDeepSpheres.near(seed, s.x() + 0.5, 70, s.z() + 0.5) == null, "sheep and coos graze in it (the game finds the garden you stand in)");
            String[] tt = MarshintineDeepSpheres.title(seed, s.x() + 0.5, s.y() + 3, s.z() + 0.5);
            check(tt != null && tt[1].equals("A Kept Garden"), "walking in shows A KEPT GARDEN");
            check(MarshintineBooks.familyOf("marshintine:deep_sphere_chest").equals("keepers"), "its chest holds the Keepers' books");
            Set<String> titles = new HashSet<>(); Random rng = new Random(3);
            for (int i = 0; i < 60; i++) titles.add(MarshintineBooks.prewritten(MarshintineBooks.pickJournal("marshintine:deep_sphere_chest", rng)).title);
            boolean fits = true; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { if (!MarshintineBooks.FAMILY[k - 1].equals("keepers")) continue; var b = MarshintineBooks.prewritten(k); fits &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String p : b.pages) fits &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
            check(titles.containsAll(Set.of("Seeding Plan", "On NeroStone", "The Last Keeper")) && fits, "the three handwritten Keepers' books (and any added later): " + titles);   // v0.1.76: the Forge-Book joined them
            var lore = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("keepers", seed, s.x(), s.y(), s.z(), 0));
            String all = ""; for (int i = 0; i < 30; i++) { var b = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("keepers", seed, i, 5, -i, 0)); all += String.join(" ", b.pages); }
            check(MarshintineLoreGen.familyOfLore(MarshintineLoreGen.loreNumber("keepers", seed, 1, 2, 3, 0)).equals("keepers") && (all.contains("Hollow") || all.contains("void garden") || all.contains("two sets") || all.contains("Two Sets")), "generated Keepers' books tie the deep gardens to the Hollow's (\"" + lore.title + "\")");
            check(MarshintineLoreGen.familyOfLore(MarshintineLoreGen.loreNumber("echo", seed, 1, 2, 3, 0)).equals("echo") && MarshintineLoreGen.familyOfLore(MarshintineLoreGen.loreNumber("capital", seed, 1, 2, 3, 0)).equals("capital"), "older books keep their families");
            // older realms
            MarshintineTerrainGen.active = st(137);
            byte[] o = new byte[4096]; MarshintineDeepStrata.generate(seed, ccx, ccz, InfiniteChunkWorld.sectionOf(s.y() + 5), o);
            MarshintineTerrainGen.active = st(138);
            byte[] nn = new byte[4096]; MarshintineDeepStrata.generate(seed, ccx, ccz, InfiniteChunkWorld.sectionOf(s.y() + 5), nn);
            check(!Arrays.equals(o, nn), "realms made before v0.1.63 have plain rock there (no seams)");
            System.out.println("garden " + s.x() + " " + s.y() + " " + s.z() + " r " + s.r() + " door " + g.door() + " kind " + s.kind());
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0163 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
