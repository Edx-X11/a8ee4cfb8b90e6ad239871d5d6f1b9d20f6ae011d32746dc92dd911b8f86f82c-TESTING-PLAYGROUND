package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.111 the Fortress of Yemora: the rock, the walls and towers, the keep and its Archive, the gateway, the stair and the Crypt of Eons. */
public class V01111YemoraTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<Long, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static long seed;
    static InfiniteChunkWorld.Chunk chunk(int cx, int cz) { return CH.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; }); }
    static int id(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }
    static int meta(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).meta(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }
    static final int HOST = MarshintineStates114.STONE_HOST;

    public static void main(String[] a) throws Exception {
        seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(st.genVersion >= 164, "new realms generate at version 164 or later"); st.genVersion = 164;   /* v0.1.113: this test checks a version-164 fortress, whole; V01113 checks the ruin */
        check(MarshintineWorld114.GEN_VERSION >= 164 && st.genVersion >= 164, "new realms generate at version 164 (the Fortress of Yemora)");
        var f = MarshintineYemoraFortress.fortress(seed); var t = MarshintineShatteredTower.tower(seed);
        double d = Math.hypot(f.x(), f.z());
        double angF = Math.atan2(f.z(), f.x()), angT = Math.atan2(t.z(), t.x()), diff = Math.abs(Math.atan2(Math.sin(angF - angT), Math.cos(angF - angT)));
        check(d >= 790 && d <= 1110, "the fortress floats " + (int) d + " blocks from home");
        check(diff > Math.PI * 0.75, "on the far side from the Shattered Tower (" + (int) Math.toDegrees(diff) + " degrees round)");
        boolean diffSeed = !Arrays.equals(new int[]{f.x(), f.z()}, new int[]{MarshintineYemoraFortress.fortress(77L).x(), MarshintineYemoraFortress.fortress(77L).z()});
        check(diffSeed, "each realm has its own (one each)");
        MarshintineYemoraFortress.fortress(seed);
        int near = 0; for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, f.x() - 200, f.z() - 200, f.x() + 200, f.z() + 200)) if (Math.hypot(i.x() - f.x(), i.z() - f.z()) < MarshintineYemoraFortress.CLEAR) near++;
        check(near == 0, "no isle crowds it");

        // the maze
        int links = 0; for (int i = 0; i < 15; i++) for (int j = 0; j < 15; j++) { if (f.east()[i][j]) links++; if (f.south()[i][j]) links++; }
        check(links == 15 * 15 - 1, "the labyrinth is a perfect maze: every cell reached, no loops (" + links + " links)");
        check(f.deadEnds().size() >= 15 && (f.heartI() != 7 || f.heartJ() != 7), f.deadEnds().size() + " dead ends; the Heart lies far from the stair (cell " + f.heartI() + "," + f.heartJ() + ")");

        // generated: the rock and the walls
        int x = f.x(), z = f.z(), T = MarshintineYemoraFortress.TOP;
        check(id(x + 30, T, z + 30) == 1 && id(x + 30, T - 10, z + 30) == 3, "a great rock with a grassy courtyard");
        int[] rk = MarshintineYemoraFortress.rock(f, x, z);
        check(rk != null && rk[0] < MarshintineYemoraFortress.CRYPT_FLOOR - 15 && rk[0] > MarshintineSky.FALL_Y, "it reaches down past the crypt (to Y " + (rk == null ? 0 : rk[0]) + "), above the fall line");
        int wall = 0; for (int k = -36; k <= 36; k += 4) if (id(x + k, T + 8, z - 46) == HOST) wall++;
        check(wall == 19, "the curtain wall stands along the north, between the towers");
        check(id(x, T + 3, z + 46) == 0 && id(x, T + 3, z + 45) == 0 && id(x + 6, T + 3, z + 46) == HOST, "with a gate in the south wall");
        int towers = 0; for (int cx = -1; cx <= 1; cx += 2) for (int cz = -1; cz <= 1; cz += 2) if (id(x + cx * 46 + 7, T + 20, z + cz * 46) == HOST && id(x + cx * 46, T + 20, z + cz * 46) == 0) towers++;
        check(towers == 4, "four round corner towers, hollow inside");
        // the keep
        check(id(x + 18, T + 12, z + 3) == HOST && id(x, T + 1, z + 18) == 0 && id(x, T + 36, z) == HOST, "a keep four storeys high with a door and a roof");
        int shelves = 0, archiveChests = 0;
        for (int dx = -17; dx <= 17; dx++) for (int dz = -17; dz <= 17; dz++) for (int y = T + 10; y <= T + 17; y++) { int b = id(x + dx, y, z + dz); if (b == MarshintineGameApp.BOOKSHELF) shelves++; if (b == 14) archiveChests++; }
        check(shelves > 500, "the Archive is lined with " + shelves + " bookshelves");
        check(archiveChests == 12 && id(x, T + 10, z) == MarshintineGameApp.ENCHANT_TABLE, "with twelve chests of books and an enchanting table at its heart");
        int effigies = 0; for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) if (id(x + dx, T + 19, z + dz) == HOST && meta(x + dx, T + 19, z + dz) == MarshintineSky.S_CHEVRON_LIT && id(x + dx, T + 22, z + dz) == HOST && meta(x + dx, T + 22, z + dz) == MarshintineEonTemples.S_GOLD_BLOCK) effigies++;
        check(effigies == 5, "five effigies of the Five in the Knights' Hall");
        check(id(x, T + 28, z - 12) == HOST && meta(x, T + 28, z - 12) == MarshintineEonTemples.S_GOLD_BLOCK && id(x, T + 28, z - 9) == 14, "the Chapel's gold altar, its chest before it");
        boolean stairs = true; for (int s = 0; s < 3; s++) for (int k = 0; k <= 8; k++) stairs &= id(x + 15, T + 1 + s * 9 + k, z - 14 + k) == HOST && (k == 8 || (id(x + 15, T + 2 + s * 9 + k, z - 14 + k) == 0 && id(x + 15, T + 3 + s * 9 + k, z - 14 + k) == 0));
        check(stairs, "a stair climbs each storey along the east wall");
        // the gateway
        int[] g = f.gate(); var p = MarshintineYemoraFortress.gatePortal(seed);
        boolean lit = false; for (int[] c : MarshintineSkyGate.chevrons(p)) lit |= meta(c[0], c[1], c[2]) == MarshintineSky.S_CHEVRON_LIT;
        check(p != null && p.dim == MarshintineSkyGate.CODE + MarshintineSky.SKY && lit && id(g[0], g[1], g[2]) == 0 && id(g[0], g[1] + 2, g[2] + 1) == 0, "a lit Sky Gate in the courtyard, open to the Highlands");
        String vg = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        check((vg.contains("MarshintineYemoraFortress.gatePortal(app.chunkWorld.seed())") || vg.contains("MarshintineYemoraFortress.gatePortals(app.chunkWorld.seed())")) && vg.contains("portals.add(fp)"), "and the gate system takes you down through it");
        // the stair down and the crypt
        boolean spiral = true; for (int y = T; y > MarshintineYemoraFortress.CRYPT_FLOOR; y--) { int steps = 0; for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (!(dx == 0 && dz == 0) && (Math.abs(dx) == 2 || Math.abs(dz) == 2) && id(x + dx, y, z + dz) == HOST) steps++; spiral &= steps == 1; }
        check(spiral, "a spiral stair winds down through the rock, one step each level, into the crypt");
        // walk the labyrinth: from the stair's foot to the Heart, through air at feet and head height
        int Y = MarshintineYemoraFortress.CRYPT_FLOOR + 1, H = MarshintineYemoraFortress.HALF;
        Set<Long> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{x + 1, z + 1}); seen.add(((long) (x + 1) << 32) ^ (z + 1));
        int[] heart = f.heart(); boolean reached = false; int walked = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll(); walked++;
            if (Math.abs(c[0] - heart[0]) <= 1 && Math.abs(c[1] - (heart[2] + 1)) <= 1) reached = true;
            for (int[] dd : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = c[0] + dd[0], nz = c[1] + dd[1];
                if (Math.abs(nx - x) > H || Math.abs(nz - z) > H) continue;
                long k = ((long) nx << 32) ^ nz; if (seen.contains(k)) continue;
                if (id(nx, Y, nz) == 0 && id(nx, Y + 1, nz) == 0) { seen.add(k); q.add(new int[]{nx, nz}); }
            }
        }
        check(reached, "the labyrinth can be walked from the stair to the Heart (" + walked + " open cells explored)");
        check(id(heart[0], Y, heart[2] + 1) == 14, "the Heart's chest waits there");
        int guard = 0; for (int dx = -2; dx <= 2; dx++) if (id(heart[0] + dx, Y + 1, heart[2] - 1) == HOST) guard++;
        check(guard >= 1 && meta(heart[0], Y - 0, heart[2] - 1) == MarshintineSky.S_CHEVRON_LIT, "before its guardian, an Eloyion turned to stone");
        int graves = 0, crypts = 0; for (int[] de : f.deadEnds()) { int[] cc = MarshintineYemoraFortress.cellCentre(f, de[0], de[1]); if (id(cc[0], Y + 1, cc[2]) == HOST && meta(cc[0], Y + 1, cc[2]) == MarshintineSky.S_CHEVRON) graves++; if (id(cc[0], Y, cc[2]) == 14) crypts++; }
        check(graves >= 5 && crypts >= 3, graves + " sarcophagi and " + crypts + " grave chests in the dead ends");
        int lamps = 0; for (int dx = -H; dx <= H; dx++) for (int dz = -H; dz <= H; dz++) if (meta(x + dx, Y + 2, z + dz) == MarshintineSky.S_SUNSHARD_ORE && id(x + dx, Y + 2, z + dz) == HOST) lamps++;
        check(lamps > 20, "Sunshard lamps glow in its walls here and there (" + lamps + ")");
        // chests and loot
        int registered = 0; List<int[]> chests = MarshintineYemoraFortress.chests(f);
        for (int[] c : chests) if (id(c[0], c[1], c[2]) == 14) registered++;
        check(registered == chests.size() && chests.size() >= 20, "every chest of the plan stands where it should (" + registered + ")");
        String data = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        boolean tables = true; for (String l : MarshintineYemoraFortress.LOOTS) tables &= data.contains("game.loot_table(\"" + l + "\"");
        check(tables, "all six of its loot tables are in the data pack");
        check(MarshintineSkyRelics.richness(MarshintineYemoraFortress.LOOT_HEART) == 1f && MarshintineSkyRelics.richness(MarshintineYemoraFortress.LOOT_ALTAR) > MarshintineSkyRelics.richness(MarshintineYemoraFortress.LOOT_CRYPT), "its chests carry Sky relics, the Heart's always");
        // the Archive's books
        int yem = 0, rare = 0; String all = "";
        for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("yemora")) { yem++; if (MarshintineBooks.rare(k)) rare++; all += String.join(" ", MarshintineBooks.prewritten(k).pages) + " "; }
        check(MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount() && yem == 16 && rare == 4, yem + " books of the Archive of Yemora, " + rare + " rare");
        check(all.contains("Article the fifth") && all.contains("Escoterra") && all.contains("the crypt") && all.contains("a garden that grows in the dark") && all.contains("Moire"), "they tell of the Rule, the binding, the crypt, Vesprinc's garden and the last squire");
        for (String l : MarshintineYemoraFortress.LOOTS) check(MarshintineBooks.familyOf(l).equals("yemora"), i0(l));
        n -= MarshintineYemoraFortress.LOOTS.length - 1;
        String g2 = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(g2.contains("MarshintineYemoraFortress.LOOT_ARCHIVE.equals(table) ? -MarshintineBooks.pickJournal"), "every book in an Archive chest is one of the order's");
        boolean fits = true; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) { MarshintineBooks.Book b = MarshintineBooks.prewritten(k); fits &= b.title.length() <= MarshintineBooks.MAX_TITLE; for (String pg : b.pages) fits &= pg.length() <= MarshintineBooks.MAX_PAGE_CHARS; }
        check(fits, "every title and page fits a book");
        // titles, time and older realms
        String[] tt = MarshintineFluxPlains.title(seed, x + 10, T + 2, z + 10), tc = MarshintineFluxPlains.title(seed, x + 5, MarshintineYemoraFortress.CRYPT_FLOOR + 2, z + 5);
        check(tt != null && tt[1].equals("The Fortress of Yemora") && tc[1].equals("The Crypt of Eons"), "arriving says THE FORTRESS OF YEMORA, or THE CRYPT OF EONS below");
        long t0 = System.nanoTime(); for (int cx = 0; cx < 6; cx++) { CH.clear(); chunk(Math.floorDiv(x, 16) + cx, Math.floorDiv(z, 16)); } long ms = (System.nanoTime() - t0) / 6_000_000;
        check(ms < 400, "a fortress chunk builds in " + ms + " ms");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 163; MarshintineTerrainGen.active = old;
        check(MarshintineYemoraFortress.fortress(seed) == null, "realms from before 0.1.111 have no fortress");
        MarshintineTerrainGen.active = st;
        System.out.println(fails == 0 ? "ALL " + n + " YEMORA CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails > 0) System.exit(1);
    }
    static String i0(String l) { return "the " + l + " chests hold the order's books"; }
}
