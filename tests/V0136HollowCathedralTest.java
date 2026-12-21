package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.36: the Hollow Cathedral. */
public class V0136HollowCathedralTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 0xC47EDA1L;

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION;
        MarshintineTerrainGen.active = on;
        try {
            place();
            building();
            chunks();
            blocks();
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0136 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static int at(int u, int v, int y) { return MarshintineHollowCathedral.blockAt(SEED, u, v, y); }
    static int meta(int b) { return b & 0xFF; }
    static boolean solid(int b) { return b > 0; }

    static void place() {
        check(MarshintineWorld114.GEN_VERSION >= MarshintineHollowCathedral.GEN_VERSION, "new realms are generation " + MarshintineWorld114.GEN_VERSION + " and get the cathedral");
        Set<String> sites = new HashSet<>(); int rots[] = new int[4];
        for (long s = 1; s <= 400; s++) {
            MarshintineHollowCathedral.Site st = MarshintineHollowCathedral.site(s);
            double d = Math.hypot(st.x(), st.z());
            if (d < 479 || d > 581 || st.y() < 70 || st.y() > 81) { check(false, "site out of range for seed " + s + ": " + st); return; }
            if (d + MarshintineHollowCathedral.REACH > MarshintineHollowBiomes.ISLE_REACH + 40) { check(false, "grounds reach past the Hollow for seed " + s); return; }
            sites.add(st.x() + "," + st.z()); rots[st.rot()]++;
        }
        check(true, "every site is 480..580 blocks out, its grounds inside the Hollow's reach");
        check(sites.size() > 390 && Arrays.stream(rots).allMatch(r -> r > 60), "sites differ between realms and face all four ways");
        check(MarshintineHollowCathedral.site(SEED).equals(MarshintineHollowCathedral.site(SEED)), "a realm's site never changes");
        // one per Hollow: about one per 5,000 chunks
        double chunks = Math.PI * Math.pow(MarshintineHollowBiomes.ISLE_REACH, 2) / 256;
        check(chunks > 4500 && chunks < 7000, String.format("the Hollow holds about %.0f chunks, so one cathedral is about one per 5,000", chunks));
        MarshintineHollowCathedral.Site st = MarshintineHollowCathedral.site(SEED);
        int clash = 0;
        for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(SEED, gx, gz))
            if (is != null && Math.hypot(is.x() - st.x(), is.z() - st.z()) < MarshintineHollowCathedral.REACH + is.r()) clash++;
        check(clash == 0, "no isle grows into the cathedral's grounds");
        int ships = 0;
        for (int gx = -12; gx <= 12; gx++) for (int gz = -12; gz <= 12; gz++) {
            MarshintineAirships.Derelict d = MarshintineAirships.derelictOf(SEED, gx, gz);
            if (d != null && Math.hypot(d.x() - st.x(), d.z() - st.z()) < MarshintineHollowCathedral.REACH + d.len()) ships++;
        }
        check(ships == 0, "and no derelict airship is wrecked on its spires");
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        MarshintineWorldgenSettings legacy = MarshintineWorldgenSettings.defaults(); legacy.genVersion = 121;
        MarshintineTerrainGen.active = legacy;
        check(!MarshintineHollowCathedral.near(SEED, st.x(), st.z(), 0), "realms from before v0.1.36 keep their Hollow as it was (no cathedral half-built into explored land)");
        MarshintineTerrainGen.active = old;
        check(MarshintineHollowCathedral.near(SEED, st.x(), st.z(), 0), "new realms have it");
    }

    static void building() {
        int A = MarshintineHollowCathedral.S_ASHLAR, T = MarshintineHollowCathedral.S_TRACERY;
        // the rock
        check(MarshintineHollowCathedral.rockBottom(SEED, 6, 0) < -45 && MarshintineHollowCathedral.rockBottom(SEED, 200, 0) == Integer.MAX_VALUE, "the rock is deep in the middle and ends at its edge");
        check(meta(at(0, 0, 0)) == MarshintineHollowCathedral.S_FLOOR && meta(at(-60, 0, 0)) == A || meta(at(-60, 0, 0)) == MarshintineHollowCathedral.S_CRACKED, "a marble floor inside, a paved approach outside");
        // the west portal is open, and leads straight down the nave
        boolean door = true; for (int u = -41; u <= -39; u++) for (int y = 1; y <= 4; y++) door &= at(u, 0, y) == 0;
        check(door, "the west portal is open");
        int clear = 0; for (int u = -38; u <= 45; u++) if (MarshintineHollowCathedral.building(SEED, u, 0, 1) == 0 && MarshintineHollowCathedral.building(SEED, u, 0, 2) == 0 && MarshintineHollowCathedral.building(SEED, u, 0, 3) == 0) clear++;
        check(clear == 84, "the nave runs open from the door to the choir, nothing built across it (" + clear + " of 84; only rubble lies there)");
        // size and silhouette
        int top = 0, minU = 999, maxU = -999, maxV = 0, glass = 0, glowing = 0, cells = 0;
        for (int u = -60; u <= 80; u++) for (int v = -40; v <= 40; v++) for (int y = 1; y <= MarshintineHollowCathedral.TOP; y++) {
            int b = at(u, v, y); if (!solid(b)) continue;
            cells++;
            if ((b >>> 8) == MarshintineStates114.STONE_HOST && MarshintineHollowCathedral.ours(meta(b))) { top = Math.max(top, y); minU = Math.min(minU, u); maxU = Math.max(maxU, u); maxV = Math.max(maxV, Math.abs(v)); }
            if (MarshintineHollowCathedral.lightAs(meta(b)) != 0) glowing++;
            if (meta(b) >= MarshintineHollowCathedral.S_RED && meta(b) <= MarshintineHollowCathedral.S_AMBER) glass++;
        }
        check(top >= 110, "the south-west spire rises " + top + " blocks above the floor");
        check(maxU - minU >= 120 && maxV >= 30, "it is " + (maxU - minU + 1) + " blocks long and " + (2 * maxV + 1) + " across the transept");
        check(cells > 60000, cells + " blocks of building above the floor");
        check(glass > 600 && glowing == glass, glass + " panes of stained glass, all of them glowing");
        // rose windows
        int roseGlass = 0; for (int v = -7; v <= 7; v++) for (int y = 21; y <= 35; y++) { int b = at(-39, v, y); if (meta(b) >= MarshintineHollowCathedral.S_RED && meta(b) <= MarshintineHollowCathedral.S_AMBER) roseGlass++; }
        check(roseGlass > 35 && meta(at(-39, 0, 28)) == MarshintineHollowRuins.S_GLOAMITE, "the west rose: " + roseGlass + " panes round a gloamite heart");
        int transeptRose = 0; for (int u = 20; u <= 32; u++) for (int y = 20; y <= 32; y++) { int b = at(u, 31, y); if (meta(b) >= MarshintineHollowCathedral.S_RED && meta(b) <= MarshintineHollowCathedral.S_AMBER) transeptRose++; }
        check(transeptRose > 20, "and a rose in the transept gable (" + transeptRose + " panes)");
        // flying buttresses
        int fly = 0; for (int s = 10; s <= 17; s++) for (int y = 27; y <= 35; y++) if (solid(at(14, s, y))) fly++;
        check(fly >= 8, "a flying buttress arches over the aisle (" + fly + " blocks)");
        // the chests
        for (int[] ch : MarshintineHollowCathedral.CHESTS) check((at(ch[0], ch[1], ch[2]) >>> 8) == MarshintineOldKeeps.CHEST, "a chest at " + Arrays.toString(ch));
        check(!solid(at(55, 0, 4)) && solid(at(55, 0, 2)), "the altar chest stands on the dais with room to open it");
        // the crypt and its stairs
        int stairs = 0; boolean walkable = true;
        for (int u = 21; u <= 33; u++) { int step = -(u - 21); if (solid(at(u, 11, step)) && !solid(at(u, 11, step + 1)) && !solid(at(u, 11, step + 2))) stairs++; }
        check(stairs == 13, "a stair of 13 steps runs down beside the crossing (" + stairs + ")");
        for (int y = -11; y <= -9; y++) walkable &= !solid(at(32, 10, y)) && !solid(at(32, 9, y));
        check(walkable && solid(at(32, 10, -12)), "through a doorway into the crypt, on the level");
        int sarc = 0, lamps = 0; for (int u = 20; u <= 48; u++) for (int v = -9; v <= 9; v++) for (int y = -11; y <= -1; y++) { int b = at(u, v, y); if (meta(b) == MarshintineHollowRuins.S_BONE) sarc++; if (meta(b) == MarshintineHollowRuins.S_GLOAMITE) lamps++; }
        check(sarc >= 20 && lamps >= 10, "the crypt has sarcophagi (" + sarc + " bone) and lamps (" + lamps + ")");
        // ruin
        int solidAll = 0, gone = 0;
        for (int u = -51; u < 76; u += 1) for (int v = -32; v <= 32; v++) for (int y = 3; y < 120; y++) {
            int raw = MarshintineHollowCathedral.building(SEED, u, v, y); if (raw <= 0) continue; solidAll++;
            if (MarshintineHollowCathedral.ruined(SEED, u, v, y, raw)) gone++;
        }
        double pct = 100.0 * gone / solidAll;
        check(pct > 3 && pct < 20, String.format("%.1f%% of the stone has fallen: a ruin, still standing", pct));
        int holes = 0; for (int u = -20; u <= -4; u++) if (!solid(at(u, 0, 42)) && !solid(at(u, 0, 54))) holes++;
        check(holes >= 10, "the vault and roof over the nave have fallen in (" + holes + " of 17 cells open to the haze)");
        int rub = 0; for (int u = -25; u <= 0; u++) for (int v = -6; v <= 6; v++) if (solid(at(u, v, 1))) rub++;
        check(rub > 60, "rubble lies on the floor beneath (" + rub + ")");
        boolean north = false, south = false;
        for (int y = 100; y <= 140; y++) { if (solid(at(-45, -15, y))) north = true; if (solid(at(-45, 15, y))) south = true; }
        check(south && !north, "one west spire still stands, the other has fallen");
        // all deterministic
        boolean same = true; for (int k = 0; k < 2000; k++) { int u = -60 + k % 140, v = -40 + (k * 7) % 80, y = -60 + (k * 13) % 190; same &= at(u, v, y) == at(u, v, y); }
        check(same, "the same block at the same place, every time");
    }

    static void chunks() {
        MarshintineHollowCathedral.Site st = MarshintineHollowCathedral.site(SEED);
        int cx0 = Math.floorDiv(st.x(), 16), cz0 = Math.floorDiv(st.z(), 16);
        int mism = 0, checked = 0; long worst = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx0 + dx, cz0 + dz);
            long t0 = System.nanoTime();
            MarshintineHollowBiomes.generate(c, SEED);
            worst = Math.max(worst, System.nanoTime() - t0);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = c.cx * 16 + lx, z = c.cz * 16 + lz, u = MarshintineHollowCathedral.u(st, x, z), v = MarshintineHollowCathedral.v(st, x, z);
                for (int y = -20; y <= 120; y += 3) {
                    int want = at(u, v, y); if (want == MarshintineHollowCathedral.KEEP) continue;
                    checked++;
                    int id = c.get(lx, st.y() + y, lz) & 0xFF, m = c.meta(lx, st.y() + y, lz);
                    if (id != (want >>> 8) || (want != 0 && m != (want & 0xFF))) mism++;
                }
            }
        }
        check(checked > 10000 && mism == 0, "nine chunks of the Hollow match the plan exactly where the cathedral stands (" + checked + " blocks, " + mism + " wrong)");
        check(worst < 400_000_000L, "a chunk with the cathedral in it generates in " + worst / 1_000_000 + " ms");
        InfiniteChunkWorld.Chunk far = new InfiniteChunkWorld.Chunk(cx0 + 20, cz0 + 20);
        MarshintineHollowCathedral.apply(far, SEED);
        int any = 0; for (int y = 0; y < 300; y++) for (int lx = 0; lx < 16; lx++) if (far.get(lx, y, 3) != 0) any++;
        check(any == 0, "chunks away from it are left alone");
    }

    static void blocks() throws Exception {
        for (int id = MarshintineHollowCathedral.FIRST_ITEM; id <= MarshintineHollowCathedral.LAST_ITEM; id++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            int meta = MarshintineHollowCathedral.S_ASHLAR + (id - MarshintineHollowCathedral.FIRST_ITEM);
            boolean ok = d != null && MarshintineHollowCathedral.dropFor(meta) == id && MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, meta) == id;
            int[] icon = MarshintineHollowCathedral.icon16(id), tile = MarshintineHollowCathedral.terrain16(MarshintineHollowCathedral.FIRST_TILE + (id - MarshintineHollowCathedral.FIRST_ITEM));
            ok &= Arrays.stream(icon).anyMatch(c -> c != 0) && Arrays.stream(tile).noneMatch(c -> c == 0xFFFF00FF);
            ok &= MarshintineStates114.cubeTile(MarshintineStates114.STONE_HOST, meta, 2) != null;
            check(ok, "item " + id + " (" + (d == null ? "?" : d.key) + "): registered, places state " + meta + ", drops itself, painted");
        }
        check(MarshintineItemRegistry.LAST_EXTRA >= MarshintineHollowCathedral.LAST_ITEM, "the item table reaches " + MarshintineItemRegistry.LAST_EXTRA);
        int[][] rec = {
                {2, 2, MarshintineHollowRuins.HOLLOW_BRICK, MarshintineHollowRuins.HOLLOW_BRICK, MarshintineHollowRuins.HOLLOW_BRICK, MarshintineHollowRuins.HOLLOW_BRICK, MarshintineHollowCathedral.CATHEDRAL_STONE},
                {2, 2, 440, 440, 440, 440, MarshintineHollowCathedral.CARVED_TRACERY},
                {2, 2, 440, MarshintineHollowRuins.BONE_BLOCK, MarshintineHollowRuins.BONE_BLOCK, 440, MarshintineHollowCathedral.CATHEDRAL_FLOOR},
                {2, 1, MarshintineHollowDepths.VOIDGLASS, MarshintineItemRegistry.ROSE_DUST, MarshintineHollowCathedral.CRIMSON_WINDOW},
                {2, 1, MarshintineHollowDepths.VOIDGLASS, MarshintineHollowRuins.GLOAMITE_SHARD, MarshintineHollowCathedral.AMBER_WINDOW},
                {2, 1, MarshintineHollowDepths.VOIDGLASS, MarshintineHollowDepths.VOIDGLASS, MarshintineHollowCathedral.VIOLET_WINDOW},
                {1, 3, MarshintineOldKeeps.SLATE, MarshintineOldKeeps.SLATE, MarshintineOldKeeps.SLATE, MarshintineHollowCathedral.SLATE_TILES}};
        for (int[] r : rec) {
            int h = r[0], w = r[1]; int[] p = Arrays.copyOfRange(r, 2, 2 + h * w); int want = r[2 + h * w];
            int[] g = new int[9]; for (int r0 = 0; r0 < h; r0++) for (int c0 = 0; c0 < w; c0++) g[r0 * 3 + c0] = p[r0 * w + c0];
            java.lang.reflect.Method mm = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mm.setAccessible(true);
            int[] got = (int[]) mm.invoke(null, (Object) g);
            check(got != null && got[0] == want, "crafting gives " + want + " (got " + (got == null ? "nothing" : got[0]) + ")");
        }
        String loot = Files.readString(ROOT.resolve("data/RBI_loot_tables/chests.rbis"), StandardCharsets.UTF_8);
        check(loot.contains("marshintine:hollow_cathedral_chest") && loot.contains("marshintine:hollow_cathedral_treasury"), "loot tables for the altar and the crypt treasury");
        String items = Files.readString(ROOT.resolve("data/marshintine_items.rbis"), StandardCharsets.UTF_8), ids = Files.readString(ROOT.resolve("IDS.md"), StandardCharsets.UTF_8);
        for (String k : List.of("cathedral_stone", "carved_tracery", "slate_tiles", "crimson_window", "violet_window", "amber_window", "cathedral_floor", "cracked_cathedral_stone"))
            check(items.contains("key: \"" + k + "\"") && ids.contains("| " + k + " |"), k + " is in the item data and the id list");
        check(MarshintineHollowCathedral.lightAs(MarshintineHollowCathedral.S_RED) != 0 && MarshintineHollowCathedral.lightAs(MarshintineHollowCathedral.S_ASHLAR) == 0, "windows glow, stone doesn't");
    }
}
