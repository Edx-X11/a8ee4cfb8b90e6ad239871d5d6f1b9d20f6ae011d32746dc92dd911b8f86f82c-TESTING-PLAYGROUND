package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.136 The Nexus II: The Undercity Station: the thirteen-level station under the Highlands, its blocks, books and chests. */
public class V01136UndercityTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static int[] b(long seed, MarshintineUndercity.Station s, int dx, int y, int dz) { return MarshintineUndercity.block(seed, s, s.x() + dx, y, s.z() + dz); }
    static boolean is(int[] v, int id, int meta) { return v != null && v[0] == id && v[1] == meta; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        long seed = 20261225L;
        MarshintineUndercity.Station st = null; int found = 0;
        for (int gx = -4; gx <= 4; gx++) for (int gz = -4; gz <= 4; gz++) { var s = MarshintineUndercity.of(seed, gx, gz); if (s != null) { found++; if (st == null) st = s; check(Math.hypot(s.x(), s.z()) >= 400, "never near the world's middle (" + s.x() + ", " + s.z() + ")"); break; } }
        int cells = 0; for (int gx = -10; gx <= 10; gx++) for (int gz = -10; gz <= 10; gz++) if (MarshintineUndercity.of(seed, gx, gz) != null) cells++;
        check(cells > 100 && cells < 340, "about one cell in two of 2400 blocks holds a station: rare, an expedition (" + cells + " of 441)");
        check(st != null && MarshintineUndercity.of(seed, Math.floorDiv(st.x(), 2400), Math.floorDiv(st.z(), 2400)).equals(st), "a station is the same every time");
        check(MarshintineUndercity.at(seed, st.x() + 50, st.z() - 70) != null && MarshintineUndercity.at(seed, st.x() + 200, st.z()) == null, "its footprint is 168 blocks across");
        int Y0 = MarshintineUndercity.Y0, TOP = MarshintineUndercity.TOP, LH = MarshintineUndercity.LH;
        check(MarshintineUndercity.LEVELS == 13 && TOP - Y0 == 104, "thirteen levels of eight blocks");
        int H = 25, D = MarshintineStates114.S_DARK_BRICKS;
        check(is(b(seed, st, 40, Y0 - 1, 40), H, D) && is(b(seed, st, 40, TOP + 1, 40), H, D) && is(b(seed, st, 84, -50, 10), H, D), "brick foundation, roof and outer walls");
        // the vault
        check(is(b(seed, st, 0, TOP, 0), H, MarshintineNeroStone.S_NEROSTONE) && is(b(seed, st, 3, TOP, 2), H, MarshintineNeroStone.S_NEROSTONE), "a sun of NeroStone at the top of the vault");
        check(is(b(seed, st, 12, TOP, 7), H, MarshintineUndercity.S_SKY_PANEL), "the false sky round it");
        check(is(b(seed, st, 16, TOP, 16), H, MarshintineNeroStone.S_NEROSTONE), "stars of daylight across the sky so the gardens are lit");
        check(is(b(seed, st, 20, Y0, 3), 1, 0) && is(b(seed, st, 3, Y0, 2), 6, 0) && is(b(seed, st, 9, Y0, 2), H, MarshintineUndercity.S_TILE), "lawn, a pond and a ring path on the vault floor");
        check(is(b(seed, st, 0, Y0 + 3, 0), H, MarshintineUndercity.S_CRADLE) && is(b(seed, st, 0, Y0 + 1, 0), H, MarshintineUndercity.S_BRASS), "an empty Starcradle on a brass pedestal in the pond");
        int logs = 0, leaves = 0, flowers = 0;
        for (int dx = -29; dx <= 29; dx++) for (int dz = -29; dz <= 29; dz++) for (int y = Y0 + 1; y <= Y0 + 9; y++) { int[] v = b(seed, st, dx, y, dz); if (v == null) continue; if (v[0] == 4) logs++; if (v[0] == 5) leaves++; if (v[0] == 9 || v[0] == 100) flowers++; }
        check(logs == 30 && leaves > 200 && flowers > 50, "six trees and beds of flowers in the gardens (" + logs + " logs, " + leaves + " leaves, " + flowers + " flowers)");
        int air = 0; for (int y = Y0 + 12; y < TOP; y++) if (is(b(seed, st, -20, y, 5), 0, 0)) air++;
        check(air > 80, "the vault is open through all thirteen levels (" + air + ")");
        check(is(b(seed, st, -10, Y0 + 4 * LH, 0), H, MarshintineUndercity.S_TILE) && is(b(seed, st, 0, Y0 + 9 * LH, -10), H, MarshintineUndercity.S_TILE), "sky bridges cross the vault on levels five and ten");
        int hanging = 0; for (int dx = -30; dx <= 30; dx++) for (int dz = -30; dz <= 30; dz++) for (int y = Y0 + 8; y < TOP - 2; y += 3) { int[] v = b(seed, st, dx, y, dz); if (v != null && v[0] == 5 && Math.hypot(dx + 0.5, dz + 0.5) > 28.5) hanging++; }
        check(hanging > 20, "greenery trails down from the galleries (" + hanging + ")");
        // galleries, billboards, stairs
        boolean floors = true; for (int k = 1; k < 13; k++) floors &= is(b(seed, st, 32, Y0 + k * LH, -9), H, MarshintineUndercity.S_TILE) || is(b(seed, st, 32, Y0 + k * LH, -9), 0, 0);
        check(floors, "a gallery floor on every level round the vault");
        int panes = 0, lamps = 0, red = 0, violet = 0, amber = 0;
        for (int dx = -36; dx <= 36; dx++) for (int dz = -36; dz <= 36; dz++) for (int k = 0; k < 13; k++) for (int ly = 1; ly < 7; ly++) {
            double r = Math.hypot(dx + 0.5, dz + 0.5); if (r < 30 || r > 35) continue;
            int[] v = b(seed, st, dx, Y0 + k * LH + ly, dz); if (v == null) continue;
            if (v[0] == 69) panes++; if (v[0] == 82) lamps++;
            if (v[0] == H && v[1] == MarshintineHollowCathedral.S_RED) red++; if (v[0] == H && v[1] == MarshintineHollowCathedral.S_VIOLET) violet++; if (v[0] == H && v[1] == MarshintineHollowCathedral.S_AMBER) amber++;
        }
        check(panes > 500 && lamps > 50, "glass railings and lanterns round every gallery (" + panes + " panes, " + lamps + " lamps)");
        check(red > 20 && violet > 20 && amber > 40, "broken billboards of red and violet glow-glass in amber frames (" + red + "/" + violet + "/" + amber + ")");
        boolean stairs = true;
        for (int k = 0; k < 12; k++) {
            boolean east = k % 2 == 0; int dx = east ? 32 : -33;
            int[] low = b(seed, st, dx, Y0 + k * LH + 1, 0), high = b(seed, st, dx, Y0 + k * LH + 7, 6), hole = b(seed, st, dx, Y0 + (k + 1) * LH, 3);
            stairs &= is(low, H, MarshintineUndercity.S_TILE) && is(high, H, MarshintineUndercity.S_TILE) && is(hole, 0, 0);
        }
        check(stairs, "stairs climb from every level to the next, east and west by turns, with room for your head");
        // the platforms
        check(is(b(seed, st, 10, Y0 + 1, MarshintineUndercity.TRACK_Z), MarshintineNewBlocks.RAIL, 0), "the Nexus line's track runs across the platform level");
        int dead = 0, keys = 0; for (int dx = -83; dx <= 83; dx++) for (int ly = 1; ly <= 6; ly++) { int[] v = b(seed, st, dx, Y0 + ly, MarshintineUndercity.ARCH_Z); if (is(v, H, MarshintineUndercity.S_DEAD_PORTAL)) dead++; if (is(v, H, MarshintineHollowCathedral.S_AMBER)) keys++; }
        check(keys >= 10 && dead > 100, "a wall of brass portal arches to the Nexus, dead and dark, each with an amber keystone (" + keys + " arches)");
        int benches = 0; for (int dx = -83; dx <= 83; dx++) if (is(b(seed, st, dx, Y0 + 1, MarshintineUndercity.TRACK_Z + 6), 61, 0)) benches++;
        check(benches > 10, "benches where the travellers waited (" + benches + ")");
        // rooms and chests
        int chests = 0, market = 0, hotel = 0, office = 0, beds = 0, shelves = 0;
        Map<String, Integer> tables = new HashMap<>();
        for (int dx = -83; dx <= 83; dx++) for (int dz = -83; dz <= 83; dz++) for (int k = 1; k < 13; k++) {
            int y = Y0 + k * LH + 1; int[] v = b(seed, st, dx, y, dz); if (v == null) continue;
            if (v[0] == 14) { chests++; if (k <= 4) market++; else if (k <= 10) hotel++; else office++; }
            if (v[0] == 30) beds++; if (v[0] == 40) shelves++;
        }
        check(market > 10 && hotel > 10 && office > 5, "traders', guests' and clerks' chests on their own levels (" + market + "/" + hotel + "/" + office + ")");
        check(beds > 100 && shelves > 50, "hotel rooms with beds, offices with shelves (" + beds + " bed blocks, " + shelves + " shelves)");
        for (String t : new String[]{MarshintineUndercity.LOOT_MARKET, MarshintineUndercity.LOOT_HOTEL, MarshintineUndercity.LOOT_OFFICE}) check(MarshintineLootEngine.has(t), "loot table " + t);
        boolean keyInOffice = false; for (var e : MarshintineLootEngine.TABLES.get(MarshintineUndercity.LOOT_OFFICE).entries) keyInOffice |= e.itemId == MarshintineNexus.KEY;
        check(keyInOffice, "the stationmaster kept spare Nexus Portal Keys");
        // the maintenance tunnels
        int lockers = 0, staffDoors = 0;
        for (int dx = -83; dx <= 83; dx++) { if (is(b(seed, st, dx, Y0 + 1, -83), 14, 0)) lockers++; if (is(b(seed, st, dx, Y0 + 1, MarshintineUndercity.ARCH_Z), 0, 0)) staffDoors++; }
        check(lockers > 25, "a bank of engineers' lockers in the maintenance tunnels behind the arch wall (" + lockers + ")");
        check(staffDoors >= 3, "staff doors through the arch wall (" + staffDoors + ")");
        double vs = 0; for (var e : MarshintineLootEngine.TABLES.get(MarshintineUndercity.LOOT_LOCKER).entries) if (e.itemId == MarshintineUndercity.VOID_STAR) vs = 1;
        check(vs > 0, "a locker now and then holds a spare Void Star");
        int[] g = {412, 413, 412, 413, 390, 413, 412, 413, 412};
        check(MarshintineUndercity.recipe(g, 3, 3) != null && MarshintineUndercity.recipe(g, 3, 3)[0] == MarshintineUndercity.VOID_STAR, "or one can be made: voidsilver corners, gloamite sides, a Void Eye at the heart");
        check(MarshintineItemRegistry.get(MarshintineUndercity.VOID_STAR) != null && MarshintineUndercity.starIcon16() != null, "the Void Star is an item with its own icon");
        // the way in
        check(is(b(seed, st, 78, TOP - 3, -78), 0, 0) && is(b(seed, st, 78, TOP + 1, -78), 0, 0) && is(b(seed, st, 78, TOP - 3, -79), MarshintineUndercity.LADDER, 0), "a laddered shaft comes down through the roof into the top level");
        int[] house = MarshintineUndercity.houseBlock(84 - 9, -84 + 4, 70, 66);
        check(is(house, H, D), "a small brick station house stands over it on the surface");
        check(is(MarshintineUndercity.houseBlock(84 - 9, -84 + 6, 67, 66), 0, 0), "with a doorway");
        check(is(MarshintineUndercity.houseBlock(84 - 9, -84 + 3, 50, 40, 63), H, D) && is(MarshintineUndercity.houseBlock(84 - 6, -84 + 6, 50, 40, 63), 0, 0) && is(MarshintineUndercity.houseBlock(84 - 9, -84 + 6, 65, 40, 63), 0, 0), "over the sea it stands on a brick pier, the shaft open through the water");
        check(MarshintineUndercity.lightAs(MarshintineUndercity.S_SKY_PANEL) > 0, "the false sky glows");
        // generated into the world
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        check(s.genVersion >= MarshintineUndercity.GEN_VERSION && MarshintineUndercity.on(s), "new realms have Undercity Stations");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 165;
        check(!MarshintineUndercity.on(old), "older realms are left as they were");
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(Math.floorDiv(st.x(), 16), Math.floorDiv(st.z(), 16));
        MarshintineTerrainGen.generate(c, seed, null, s, 0);
        int lx = Math.floorMod(st.x(), 16), lz = Math.floorMod(st.z(), 16);
        check((c.get(lx, TOP, lz) & 0xFF) == H && c.meta(lx, TOP, lz) == MarshintineNeroStone.S_NEROSTONE, "the chunk generator builds it (the sun at the vault's top)");
        // blocks, items
        for (int meta = 114; meta <= 118; meta++) check(MarshintineUndercity.cubeTile(meta, 0) != null, "state " + meta + " has a tile");
        for (int id = 638; id <= 640; id++) { var d = MarshintineItemRegistry.get(id); check(d != null && MarshintineUndercity.icon16(id) != null, "item " + id + " (" + (d == null ? "?" : d.displayName) + ")"); }
        check(MarshintineUndercity.dropFor(MarshintineUndercity.S_BRASS) == 639 && MarshintineUndercity.dropFor(MarshintineUndercity.S_DEAD_PORTAL) == 0, "brass drops brass; a dead portal drops nothing");
        // the twenty-five books
        int mpn = 0; for (String f : MarshintineBooks.FAMILY) if (f.equals("mpn")) mpn++;
        check(mpn == 25 && MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount(), "twenty-five handwritten books of the Network, in step with the journal list");
        int rare = 0; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("mpn") && MarshintineBooks.rare(k)) rare++;
        check(rare == 3, "three of them are rare finds");
        Random r = new Random(4); boolean allMpn = true; Set<String> titles = new HashSet<>();
        for (int i = 0; i < 400; i++) { int j = MarshintineBooks.pickJournal(MarshintineUndercity.LOOT_OFFICE, r); allMpn &= MarshintineBooks.FAMILY[j - 1].equals("mpn"); titles.add(MarshintineBooks.prewritten(j).title); }
        check(allMpn && titles.size() >= 20, "station chests hold the station's own books (" + titles.size() + " different seen)");
        String all = ""; for (int k = 1; k <= MarshintineBooks.journalCount(); k++) if (MarshintineBooks.FAMILY[k - 1].equals("mpn")) { var bk = MarshintineBooks.prewritten(k); all += String.join(" ", bk.pages); boolean fits = bk.title.length() <= MarshintineBooks.MAX_TITLE; for (String pg : bk.pages) fits &= pg.length() <= MarshintineBooks.MAX_PAGE_CHARS; check(bk.pages.size() == 3 && !bk.author.isEmpty() && fits, "\"" + bk.title + "\" has three pages and an author, and fits a book"); }
        check(all.contains("market, hotel, offices") && all.contains("Void Star") && all.contains("due east of the sun") && all.contains("gloamite") && all.contains("lockers"), "the books hide the way to wake the city");
        // the player
        String[] t = MarshintineUndercity.title(seed, st.x() + 40, Y0 + 7 * LH + 2, st.z() + 40);
        MarshintineTerrainGen.active = s;
        t = MarshintineUndercity.title(seed, st.x() + 40, Y0 + 7 * LH + 2, st.z() + 40);
        check(t != null && t[1].equals("The Undercity Station") && t[2].contains("hotel") && t[2].contains("8 of 13"), "titles name the station and the level: " + (t == null ? "-" : t[2]));
        check(MarshintineUndercity.inVault(MarshintineUndercity.inside(seed, st.x() + 5, Y0 + 2, st.z() + 5), st.x() + 5, st.z() + 5), "nothing hunts in the vault under the false sun");
        check(MarshintineCompendium.find("undercity") != null, "the Compendium has Mind the Gap");
        System.out.println(fails == 0 ? "ALL " + n + " V01136 CHECKS PASSED" : fails + " OF " + n + " V01136 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
