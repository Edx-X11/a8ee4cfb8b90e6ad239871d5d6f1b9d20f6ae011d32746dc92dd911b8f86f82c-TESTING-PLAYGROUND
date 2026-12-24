package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.105 the Sky Crypts: buried tombs of the Eonfolk, with grave goods and their own lore books. */
public class V01105SkyCryptsTest {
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
        check(MarshintineWorld114.GEN_VERSION >= 160, "new realms generate at version 160 (Sky Crypts)");

        List<MarshintineSkyCrypts.Crypt> crypts = new ArrayList<>(); int big = 0, eligible = 0, home = 0, struck = 0;
        for (int cx = -14; cx < 14; cx++) for (int cz = -14; cz < 14; cz++) for (int l = 0; l < MarshintineSky.LAYERS; l++) {
            MarshintineSky.Isle i = MarshintineSky.isle(seed, cx, cz, l);
            if (i == null || i.r() < 14) continue;
            eligible++;
            MarshintineSkyCrypts.Crypt c = MarshintineSkyCrypts.crypt(i);
            if (c == null) continue;
            crypts.add(c); if (c.w() == 13) big++;
            if (i.x() == 0 && i.z() == 0) home++;
            if (MarshintineStarfall.strike(i) != null) struck++;
        }
        System.out.println("  " + crypts.size() + " crypts in " + eligible + " large isles (" + big + " in Crokelins)");
        check(crypts.size() > eligible * 0.05 && crypts.size() < eligible * 0.25, "many large isles hide a crypt (" + (100 * crypts.size() / eligible) + "%)");
        check(home == 0 && struck == 0, "never under the home isle or a struck isle");

        MarshintineSkyCrypts.Crypt c = crypts.get(0);
        for (MarshintineSkyCrypts.Crypt q : crypts) if (Math.hypot(q.x0(), q.z0()) < Math.hypot(c.x0(), c.z0())) c = q;
        System.out.println("  nearest crypt at " + c.x0() + ", " + c.floor() + ", " + c.z0() + " (" + c.w() + " x " + c.d() + "), grave-light at Y " + c.markY());
        int air = 0, room = 0;
        for (int x = c.x0(); x <= c.x1(); x++) for (int z = c.z0(); z <= c.z1(); z++) for (int y = c.floor() + 1; y < c.ceiling(); y++) { room++; if (id(x, y, z) == 0) air++; }
        check(air > room * 0.65, "a hollow room five blocks high (" + air + " of " + room + " air)");
        boolean floor = true, roof = true, walls = true;
        for (int x = c.x0(); x <= c.x1(); x++) for (int z = c.z0(); z <= c.z1(); z++) {
            if (id(x, c.floor(), z) != HOST) floor = false;
            if (id(x, c.ceiling(), z) != HOST) roof = false;
        }
        for (int y = c.floor() + 1; y < c.ceiling(); y++) for (int z = c.z0(); z <= c.z1(); z++) if (id(c.x0() - 1, y, z) != HOST || id(c.x1() + 1, y, z) != HOST) walls = false;
        check(floor && roof && walls, "walled, floored and vaulted in Sky Brick");
        int cheq = 0; for (int x = c.x0(); x <= c.x1(); x++) if (meta(x, c.floor(), c.z0()) == MarshintineSky.S_CHEVRON) cheq++;
        check(cheq >= c.w() / 2 - 1, "its floor chequered with chevron stone");
        int lamps = 0;
        for (int x = c.x0() - 1; x <= c.x1() + 1; x++) for (int z = c.z0() - 1; z <= c.z1() + 1; z++) if (meta(x, c.floor() + 3, z) == MarshintineSky.S_SUNSHARD_ORE && id(x, c.floor() + 3, z) == HOST) lamps++;
        check(lamps >= 4, "lit by Sunshard lamps in its walls (" + lamps + ")");
        int lids = 0; for (int x = c.x0(); x <= c.x1(); x++) for (int z = c.z0(); z <= c.z1(); z++) if (meta(x, c.floor() + 2, z) == MarshintineSky.S_CHEVRON && id(x, c.floor() + 2, z) == HOST && id(x, c.floor() + 1, z) == HOST) lids++;
        check(lids >= 2, "with lidded sarcophagi (" + lids / 2 + ")");
        boolean chests = true;
        for (int k = 0; k < c.chests(); k++) {
            int[] p = MarshintineSkyCrypts.chest(c, k);
            if (id(p[0], p[1], p[2]) != 14 || !MarshintineSkyCrypts.LOOT.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(p[0] + "," + p[1] + "," + p[2]))) chests = false;
            if (id(p[0], p[1] + 1, p[2]) != 0) chests = false;
        }
        check(chests, "its chests roll the crypt's grave goods, with room to open them");
        int rock = 0; for (int y = c.ceiling() + 1; y < c.markY(); y++) if (id(c.markX(), y, c.markZ()) != 0) rock++;
        check(c.markY() - c.ceiling() >= 7 && rock >= c.markY() - c.ceiling() - 2, "buried under " + (c.markY() - c.ceiling()) + " blocks of rock, with no way in");
        int gy = -1; for (int y = c.markY() + 24; y >= c.markY() - 3; y--) if (id(c.markX(), y, c.markZ()) != 0) { gy = y; break; }
        check(gy >= 0 && id(c.markX(), gy, c.markZ()) == HOST && meta(c.markX(), gy, c.markZ()) == MarshintineSky.S_CHEVRON_LIT, "a grave-light on top marks it");
        int below = 0; for (int y = c.floor() - 2; y < c.floor(); y++) if (id(c.x0() + 2, y, c.z0() + 2) != 0) below++;
        check(below == 2, "with solid rock beneath it too");

        // the lore
        check("crypt".equals(MarshintineBooks.familyOf(MarshintineSkyCrypts.LOOT)), "crypt chests carry the crypt lore family");
        int[] p0 = MarshintineSkyCrypts.chest(c, 0);
        Set<String> titles = new HashSet<>(); boolean fam = true, written = true, eon = false;
        for (int slot = 0; slot < 12; slot++) {
            int lore = MarshintineLoreGen.loreNumber("crypt", seed, p0[0], p0[1], p0[2], slot);
            if (!"crypt".equals(MarshintineLoreGen.familyOfLore(lore))) fam = false;
            MarshintineBooks.Book b = MarshintineLoreGen.generate(lore);
            if (b == null || b.title.isBlank() || b.pages.isEmpty() || String.join(" ", b.pages).length() < 60) { written = false; continue; }
            titles.add(b.title);
            String all = (b.title + " " + String.join(" ", b.pages)).toLowerCase();
            if (all.contains("eon") || all.contains("tower") || all.contains("crypt") || all.contains("sun") || all.contains("isle")) eon = true;
            if (slot == 0) System.out.println("  e.g. \"" + b.title + "\" by " + b.author + ": " + b.pages.get(0).replace('\n', ' ').substring(0, Math.min(140, b.pages.get(0).length())) + "...");
        }
        check(fam && written, "each book is written for its own crypt and slot");
        check(titles.size() >= 6, "and they differ (" + titles.size() + " titles in 12 books)");
        check(eon, "and they speak of the Eonfolk, their tower and their sun");
        check(MarshintineLoreGen.familyOfLore(MarshintineLoreGen.loreNumber("keepers", seed, 1, 2, 3, 0)).equals("keepers"), "older lore families are unchanged");
        String data = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(data.contains("\"" + MarshintineSkyCrypts.LOOT + "\"") && data.substring(data.indexOf(MarshintineSkyCrypts.LOOT)).contains("signed_journal"), "the crypt loot table holds lore books");

        // older realms
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 159; MarshintineTerrainGen.active = old;
        check(MarshintineSkyCrypts.crypt(c.isle()) == null, "realms from before 0.1.105 have no crypts");
        MarshintineTerrainGen.active = st;

        System.out.println(fails == 0 ? "ALL " + n + " SKY CRYPT CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
