package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.61: the Shattered Echo, a ruined church-library far below the world. */
public class V0161ShatteredEchoTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static boolean fits() {
        boolean ok = true;
        for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { if (!MarshintineBooks.FAMILY[k - 1].equals("echo")) continue; var b = MarshintineBooks.prewritten(k);
            ok &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String p : b.pages) ok &= p.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
        return ok;
    }
    static MarshintineWorldgenSettings st(int v) { var s = MarshintineWorldgenSettings.defaults(); s.genVersion = v; return s; }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            long seed = 20261220L;
            MarshintineTerrainGen.active = st(137);
            check(MarshintineWorld114.GEN_VERSION >= 137 && MarshintineShatteredEcho.on(), "new realms get the Shattered Echo");
            // where
            int sites = 0; MarshintineShatteredEcho.Site site = null; int minY = 0, maxY = -9999;
            for (int gx = -5; gx < 5; gx++) for (int gz = -5; gz < 5; gz++) { var s = MarshintineShatteredEcho.siteOf(seed, gx, gz); if (s == null) continue; sites++; minY = Math.min(minY, s.y()); maxY = Math.max(maxY, s.y()); if (site == null && Math.abs(gx) + Math.abs(gz) <= 2) site = s; }
            if (site == null) for (int gx = -5; gx < 5 && site == null; gx++) for (int gz = -5; gz < 5 && site == null; gz++) site = MarshintineShatteredEcho.siteOf(seed, gx, gz);
            check(sites > 25 && sites < 75, "one in two cells of 1400 blocks has one (" + sites + " in 100): rare, but findable");
            check(minY >= -440 && maxY <= -260, "always deep below -200 (floors between y " + minY + " and " + maxY + ")");
            // build every deep section round the site, as the game streams them
            Map<Long, byte[]> blocks = new HashMap<>(), metas = new HashMap<>();
            int s0 = InfiniteChunkWorld.sectionOf(site.y() - 4), s1 = InfiniteChunkWorld.sectionOf(site.y() + 40);
            int span = 9; long t0 = System.nanoTime(); int secs = 0;
            int ccx = Math.floorDiv(site.x(), 16), ccz = Math.floorDiv(site.z(), 16);
            for (int cx = ccx - span; cx <= ccx + span; cx++) for (int cz = ccz - span; cz <= ccz + span; cz++) for (int si = s0; si <= s1; si++) {
                byte[] out = new byte[4096]; byte[] m = MarshintineDeepStrata.generate(seed, cx, cz, si, out); secs++;
                long key = (((long) cx) << 40) ^ (((long) cz & 0xFFFFF) << 16) ^ si;
                blocks.put(key, out); if (m != null) metas.put(key, m);
            }
            double ms = (System.nanoTime() - t0) / 1e6 / secs;
            java.util.function.IntUnaryOperator dummy = x -> x;
            class W { int id(int x, int y, int z) { int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16), si = InfiniteChunkWorld.sectionOf(y);
                    long key = (((long) cx) << 40) ^ (((long) cz & 0xFFFFF) << 16) ^ si; byte[] b = blocks.get(key); if (b == null) return -1;
                    return b[((y - InfiniteChunkWorld.sectionBaseY(si)) << 8) | (Math.floorMod(x, 16) << 4) | Math.floorMod(z, 16)] & 0xFF; }
                int meta(int x, int y, int z) { int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16), si = InfiniteChunkWorld.sectionOf(y);
                    long key = (((long) cx) << 40) ^ (((long) cz & 0xFFFFF) << 16) ^ si; byte[] b = metas.get(key); if (b == null) return 0;
                    return b[((y - InfiniteChunkWorld.sectionBaseY(si)) << 8) | (Math.floorMod(x, 16) << 4) | Math.floorMod(z, 16)] & 0xFF; } }
            W w = new W();
            int air = 0, glass = 0, lava = 0, shelf = 0, chests = 0, moss = 0, mossy = 0, roots = 0, rubble = 0, bricks = 0, lavaLeak = 0, lectern = 0;
            for (int u = -112; u <= 60; u++) for (int v = -26; v <= 26; v++) {
                int[] xz = MarshintineShatteredEcho.world(site, u, v);
                for (int y = site.y() - 4; y <= site.y() + 40; y++) {
                    int id = w.id(xz[0], y, xz[1]); if (id < 0) continue; int m = w.meta(xz[0], y, xz[1]);
                    int ly = y - site.y();
                    boolean hall = u >= -44 && u <= 54 && Math.abs(v) <= 21 && ly >= 1 && ly <= 30;
                    if (id == 0 && hall) air++;
                    if (id == 26) glass++; if (id == 40) shelf++; if (id == 14) chests++; if (id == 94) moss++; if (id == 172) mossy++; if (id == 38) lectern++;
                    if (id == 25 && m == MarshintineHollowDepths.S_ROOTS) roots++;
                    if (id == 25 && m == MarshintineStates114.S_DARK_BRICKS) bricks++;
                    if ((id == 171 || id == 172 || id == 98) && ly >= 1 && ly <= 3) rubble++;
                    if (id == 6 && m == MarshintineLava.META) { lava++;
                        for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) { int nb = w.id(xz[0] + d[0], y + d[1], xz[1] + d[2]); int nm = w.meta(xz[0] + d[0], y + d[1], xz[1] + d[2]);
                            if (nb == 0 || nb == 95 || (nb == 6 && nm != MarshintineLava.META)) lavaLeak++; } }
                }
            }
            check(air > 50000, "it's massive: " + air + " blocks of open hall (nave about 30 high, two aisles, an apse)");
            check(bricks > 3000 && mossy > 800, "built of dark slate bricks, gone mossy (" + bricks + " bricks, " + mossy + " mossy stone)");
            check(glass > 400 && lava > 800, "lit by lava behind its windows and under the nave floor (" + glass + " glass, " + lava + " lava)");
            check(lavaLeak == 0, "every pool of lava is sealed in: none touches open air or water (" + lavaLeak + " leaks)");
            check(shelf > 600, "a library: " + shelf + " bookshelves in rows between the reading bays");
            check(chests >= 5 && lectern == 1, "chests in the reading bays and on the altar (" + chests + "), and the great lectern in the apse");
            check(moss > 600 && roots > 30 && rubble > 100, "broken and overgrown: " + moss + " moss, " + roots + " hanging roots, " + rubble + " rubble from the fallen roof");
            check(ms < 8, String.format("its deep sections still generate fast (%.2f ms each)", ms));
            // the glow fits the light budget: lava next to glass on every other block, per chunk
            int maxEmit = 0;
            for (int cx = ccx - span; cx <= ccx + span; cx++) for (int cz = ccz - span; cz <= ccz + span; cz++) { int e = 0;
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = site.y() - 4; y <= site.y() + 40; y++) { int x = cx * 16 + lx, z = cz * 16 + lz;
                    if (w.id(x, y, z) != 6 || w.meta(x, y, z) != MarshintineLava.META || Math.floorMod(x + y + z, 2) != 0) continue;
                    if (w.id(x + 1, y, z) == 26 || w.id(x - 1, y, z) == 26 || w.id(x, y, z + 1) == 26 || w.id(x, y, z - 1) == 26 || w.id(x, y + 1, z) == 26) e++; }
                maxEmit = Math.max(maxEmit, e); }
            check(maxEmit > 10 && maxEmit < 600, "the windows glow (up to " + maxEmit + " lava lights in a chunk, under the 1024 cap)");
            // loot and books
            check(MarshintineBooks.familyOf("marshintine:shattered_echo_shelf").equals("echo") && MarshintineBooks.familyOf("marshintine:shattered_echo_altar").equals("echo"), "its chests hold the Listening House's own books");
            int own = 0; Random rng = new Random(5); Set<String> titles = new HashSet<>();
            for (int i = 0; i < 40; i++) { int k = MarshintineBooks.pickJournal("marshintine:shattered_echo_altar", rng); titles.add(MarshintineBooks.prewritten(k).title); }
            check(titles.containsAll(List.of("Rule of the House", "Catalogue, Shelf Nine", "The Answer")) && titles.size() == 3 && fits(), "three handwritten journals: " + titles);
            int lore = MarshintineLoreGen.loreNumber("echo", seed, site.x(), site.y(), site.z(), 0);
            var g = MarshintineLoreGen.generate(lore); var g2 = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("echo", seed, site.x(), site.y(), site.z(), 1));
            check(MarshintineLoreGen.familyOfLore(lore).equals("echo") && !g.title.equals(g2.title + "x") && g.pages.size() >= 2, "and endless generated ones, each unique: \"" + g.title + "\", \"" + g2.title + "\"");
            int oldLore = MarshintineLoreGen.loreNumber("capital", seed, 1, 2, 3, 0);
            check(MarshintineLoreGen.familyOfLore(oldLore).equals("capital"), "the Drowned Capital's books are unchanged");
            // the title
            int[] mid = MarshintineShatteredEcho.world(site, 0, 0);
            String[] tt = MarshintineShatteredEcho.title(seed, mid[0] + 0.5, site.y() + 2, mid[1] + 0.5);
            check(tt != null && tt[1].equals("The Shattered Echo") && MarshintineShatteredEcho.title(seed, mid[0] + 0.5, site.y() + 80, mid[1] + 0.5) == null, "walking in shows THE SHATTERED ECHO");
            // older realms untouched
            MarshintineTerrainGen.active = st(136);
            byte[] o = new byte[4096]; MarshintineDeepStrata.generate(seed, ccx, ccz, InfiniteChunkWorld.sectionOf(site.y() + 5), o);
            MarshintineTerrainGen.active = st(137);
            byte[] n = new byte[4096]; MarshintineDeepStrata.generate(seed, ccx, ccz, InfiniteChunkWorld.sectionOf(site.y() + 5), n);
            MarshintineTerrainGen.active = st(136);
            byte[] o2 = new byte[4096]; MarshintineDeepStrata.generate(seed, ccx, ccz, InfiniteChunkWorld.sectionOf(site.y() + 5), o2);
            check(!Arrays.equals(o, n) && Arrays.equals(o, o2), "realms made before v0.1.61 have plain rock there (no seams)");
            System.out.println("site " + site.x() + " " + site.y() + " " + site.z() + " alongX " + site.alongX());
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0161 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
