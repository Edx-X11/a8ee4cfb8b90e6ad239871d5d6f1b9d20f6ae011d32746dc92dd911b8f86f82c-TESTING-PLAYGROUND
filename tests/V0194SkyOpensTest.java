package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.94 The Sky Opens: the Sky dimension, its isles and blocks, Sky Gates and falling back to the Highlands. */
public class V0194SkyOpensTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        // ---- the isles ----
        MarshintineSky.Isle home = MarshintineSky.isle(seed, 0, 0, 7);
        check(home != null && home.x() == 0 && home.z() == 0 && home.r() == 34, "there is always a home isle over the middle of the world");
        int top0 = MarshintineSky.topAt(seed, 0, 0);
        check(top0 > 300 && top0 < 450, "it stands at about Y 374 (" + top0 + ")");
        int count = 0, minTop = Integer.MAX_VALUE, maxTop = Integer.MIN_VALUE, minBottom = Integer.MAX_VALUE;
        for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) for (int l = 0; l < 16; l++) {
            MarshintineSky.Isle i = MarshintineSky.isle(seed, cx, cz, l);
            if (i == null) continue;
            count++; minTop = Math.min(minTop, i.top()); maxTop = Math.max(maxTop, i.top());
            minBottom = Math.min(minBottom, i.top() - i.depth() - 6);
        }
        check(count > 900 && count < 1900, count + " isles in a 13 x 13 cell patch, about half the cells");
        check(minTop <= -60 && maxTop >= 820 && maxTop <= MarshintineSky.TOP, "they run from near Y -80 up to Y " + maxTop + " (no higher than 900)");
        check(minBottom > MarshintineSky.FALL_Y, "no isle hangs below the fall line (" + minBottom + ")");
        check(MarshintineSky.isle(seed, 3, 4, 5) == null ? MarshintineSky.isle(seed, 3, 4, 5) == null : MarshintineSky.isle(seed, 3, 4, 5).equals(MarshintineSky.isle(seed, 3, 4, 5)), "isles are the same every time");
        // ---- a chunk ----
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0);
        MarshintineSky.generate(c, seed);
        int host = MarshintineStates114.STONE_HOST;
        int y = MarshintineSky.column(home, 0, 0)[1];
        int topBlock = c.get(0, y, 0) & 0xFF;
        check(topBlock == 1 || topBlock == 32 || topBlock == 6, "the top is the Highlands' own grass (or snow, or a lake) (" + topBlock + ")");
        { int b2 = c.get(0, y - 2, 0) & 0xFF, b8 = c.get(0, y - 8, 0) & 0xFF; check((b2 == 2 || b2 == 57 || b2 == host) && (b8 == 3 || b8 == host || b8 == 83), "then the Highlands' dirt and stone (" + b2 + ", " + b8 + ")"); }
        int[] kinds = new int[4096]; int stone = 0, grass = 0, logs = 0, leaves = 0;
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) {
            InfiniteChunkWorld.Chunk k = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(k, seed);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int yy = -200; yy <= 900; yy++) {
                int bb = k.get(lx, yy, lz) & 0xFF;
                if (bb == host) kinds[k.meta(lx, yy, lz)]++; else if (bb == 3) stone++; else if (bb == 1) grass++; else if (bb == 4) logs++; else if (bb == 5 || bb == 97) leaves++;
            }
        }
        check(stone > 10000 && grass > 1000, "isles of stone and grass (" + stone + ", " + grass + ")");
        check(kinds[MarshintineSky.S_ZEPHYRITE_ORE] > 0 && kinds[MarshintineSky.S_SUNSHARD_ORE] > 0, "Zephyrite and the rarer Sunshard in the stone (" + kinds[MarshintineSky.S_ZEPHYRITE_ORE] + ", " + kinds[MarshintineSky.S_SUNSHARD_ORE] + ")");
        check(kinds[MarshintineSky.S_CLOUD] > 0, "banks of cloud between the isles");
        check(logs + kinds[MarshintineSky.S_SKYROOT_LOG] > 0 && leaves + kinds[MarshintineSky.S_SKYROOT_LEAVES] > 0, "trees");
        // ---- biomes ----
        check(MarshintineSkyBiomes.ALL.length == 24, "24 Sky biomes");
        Set<String> names = new HashSet<>(); for (MarshintineSkyBiomes.Biome bi : MarshintineSkyBiomes.ALL) names.add(bi.name());
        check(names.containsAll(List.of("SKY MOUNTAINS", "ROLLING BAA FIELDS", "SLUMBERING WOODS", "FLOATING LAKES OF RANDOLF", "CRACKED ASHHEAP", "CORRODED SLACK", "MOSSY MELONS AND MUSHROOM FIELDS", "SHATTERED ECHOHILL", "MOUNTAINS OF MADNESS")), "with Sky Mountains, Rolling Baa Fields, Slumbering Woods, the Floating Lakes of Randolf, the Cracked AshHeap, Corroded Slack, the Mossy Melons and Mushroom Fields, Shattered EchoHill and the Mountains of Madness");
        int[] seen = new int[24];
        for (int x = -20000; x <= 20000; x += 300) for (int z = -20000; z <= 20000; z += 300) seen[MarshintineSkyBiomes.at(seed, x, z)]++;
        int present = 0; for (int v2 : seen) if (v2 > 0) present++;
        check(present == 24, "all 24 turn up across the Sky (" + present + ")");
        float[] g1 = MarshintineSkyBiomes.blendedGrass(seed, 1000, 1000), g2 = MarshintineSkyBiomes.blendedGrass(seed, 1004, 1000);
        check(Math.abs(g1[0] - g2[0]) + Math.abs(g1[1] - g2[1]) + Math.abs(g1[2] - g2[2]) < 0.05f, "grass colour blends smoothly from block to block");
        int peaks = 0, maxPeak = 0;
        for (int cx = -40; cx <= 40; cx++) for (int cz = -40; cz <= 40; cz++) for (int l = 0; l < 16; l++) { MarshintineSky.Isle is = MarshintineSky.isle(seed, cx, cz, l); if (is != null && is.peak() > 0) { peaks++; maxPeak = Math.max(maxPeak, is.peak()); } }
        check(peaks > 50 && maxPeak > 150, "mountain isles rise into peaks (" + peaks + ", the highest " + maxPeak + " blocks)");
        // waterfalls: a spring set in a cliff over a held cloud pool
        int springs = 0;
        for (int cx = -10; cx <= 10 && springs == 0; cx++) for (int cz = -10; cz <= 10 && springs == 0; cz++) {
            InfiniteChunkWorld.Chunk k = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(k, seed);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int yy = -200; yy <= 900; yy++) if ((k.get(lx, yy, lz) & 0xFF) == 6 && (k.get(lx, yy - 1, lz) & 0xFF) != 0 && (k.get(lx, yy - 1, lz) & 0xFF) != 6) springs++;
        }
        check(springs > 0, "water: lakes, springs and the cloud pools they fall into");
        boolean onlyOurs = true;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int yy = InfiniteChunkWorld.MIN_Y; yy < MarshintineSky.LOWEST - 80; yy++) if (c.get(lx, yy, lz) != 0) onlyOurs = false;
        check(onlyOurs, "nothing at all under the Sky's lowest isles");
        // ---- the blocks ----
        boolean tiles = true; for (int m = 90; m <= 99; m++) for (int d = 0; d < 6; d++) tiles &= MarshintineStates114.cubeTile(host, m, d) != null;
        check(tiles, "all ten Sky blocks have faces");
        check(MarshintineStates114.dropFor(host, MarshintineSky.S_ZEPHYRITE_ORE) == MarshintineSky.ZEPHYRITE && MarshintineStates114.dropFor(host, MarshintineSky.S_CHEVRON_LIT) == MarshintineSky.SKY_BRICK && MarshintineStates114.dropFor(host, MarshintineSky.S_SUNSHARD_ORE) == MarshintineSky.SUNSHARD, "ores drop their gems, chevrons drop Sky Brick");
        check(MarshintineTools121.requiredTier(host, MarshintineSky.S_SKYROOT_LOG) == 0 && MarshintineTools121.requiredTier(host, MarshintineSky.S_SUNSHARD_ORE) == 3, "logs by hand, Sunshard needs iron");
        check(MarshintineSky.lightAs(MarshintineSky.S_SUNSHARD_ORE) != 0 && MarshintineSky.lightAs(MarshintineSky.S_CHEVRON_LIT) != 0 && MarshintineSky.soft(host, MarshintineSky.S_CLOUD), "Sunshard and lit chevrons glow, clouds are soft");
        boolean items = true; for (int id = 526; id <= 533; id++) items &= MarshintineItemRegistry.get(id) != null && MarshintineAtlasExt2.icon16(id) != null;
        check(items && MarshintineItemRegistry.LAST_EXTRA >= 533, "items 526..533 with icons");
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int[] key = (int[]) mbr.invoke(null, (Object) new int[]{142, 0, 142, 0, 85, 0, 142, 0, 0});
        check(key != null && key[0] == MarshintineSky.SKY_KEY, "three feathers and an iron ingot make a Sky Key, in any layout");
        int[] bricks = (int[]) mbr.invoke(null, (Object) new int[]{25, 25, 0, 25, 25, 0, MarshintineSky.ZEPHYRITE, 0, 0});
        check(bricks != null && bricks[0] == MarshintineSky.SKY_BRICK && bricks[1] == 4, "four smooth stone and a Zephyrite make four Sky Bricks");
        int[] pl = (int[]) mbr.invoke(null, (Object) new int[]{MarshintineSky.SKYROOT_LOG, 0, 0, 0, 0, 0, 0, 0, 0});
        check(pl != null && pl[0] == MarshintineSky.SKYROOT_PLANKS && pl[1] == 4, "a Skyroot Log makes four planks");
        // ---- the gate ----
        Map<Long, int[]> world = new HashMap<>();
        MarshintineMistyVeil.Blocks b = new MarshintineMistyVeil.Blocks() {
            public int id(int x, int yy, int z) { int[] v = world.get(((long) x << 40) ^ ((long) (yy + 4096) << 20) ^ (z & 0xFFFFF)); return v == null ? 0 : v[0]; }
            public int meta(int x, int yy, int z) { int[] v = world.get(((long) x << 40) ^ ((long) (yy + 4096) << 20) ^ (z & 0xFFFFF)); return v == null ? 0 : v[1]; }
        };
        for (int[] f : MarshintineSkyGate.frame(10, 70, 20, true, false)) if (f[3] != 0) world.put(((long) f[0] << 40) ^ ((long) (f[1] + 4096) << 20) ^ (f[2] & 0xFFFFF), new int[]{f[3], f[4]});
        MarshintineMistyVeil.Portal p = MarshintineSkyGate.findFrame(b, 0, 9, 72, 20);
        check(p != null && p.dim == MarshintineSkyGate.CODE && p.x == 10 && p.y == 70 && p.alongX, "a Sky Brick ring with its chevrons is a Sky Gate");
        check(MarshintineSkyGate.chevrons(p).size() == 6, "with six chevrons to light");
        world.remove(((long) 9 << 40) ^ ((long) (71 + 4096) << 20) ^ (20 & 0xFFFFF));
        check(MarshintineSkyGate.findFrame(b, 0, 9, 72, 20) == null, "a brick missing from the ring and it won't wake");
        check(MarshintineSkyGate.destination(0) == MarshintineSky.SKY && MarshintineSkyGate.destination(MarshintineSky.SKY) == 0, "gates go up from the Highlands and down from the Sky");
        check(MarshintineSkyGate.skyArrivalY(seed, 0, 0) == top0 + 1, "you come out on the highest isle over the spot");
        // the ruins
        MarshintineWorldgenSettings ws = MarshintineWorldgenSettings.defaults();
        List<MarshintineSkyGate.Site> sites = new ArrayList<>();
        for (int gx = -3; gx <= 3; gx++) for (int gz = -3; gz <= 3; gz++) { MarshintineSkyGate.Site st = MarshintineSkyGate.site(seed, gx, gz, ws); if (st != null) sites.add(st); }
        check(sites.size() >= 8, sites.size() + " ruined gates within about 2,200 blocks of the middle");
        MarshintineSkyGate.Site st = sites.get(0);
        List<int[]> rb = MarshintineSkyGate.ruinBlocks(st);
        int chests = 0, ringBricks = 0;
        for (int[] q : rb) { if (q[3] == 14) chests++; if (q[3] == host && (q[4] == MarshintineSky.S_CHEVRON)) ringBricks++; }
        check(chests == 1 && ringBricks == 6, "each has a chest and six dark chevrons");
        Map<Long, int[]> rw = new HashMap<>(); for (int[] q : rb) rw.put(((long) q[0] << 40) ^ ((long) (q[1] + 4096) << 20) ^ (q[2] & 0xFFFFF), new int[]{q[3], q[4]});
        MarshintineMistyVeil.Blocks rbk = new MarshintineMistyVeil.Blocks() {
            public int id(int x, int yy, int z) { int[] v = rw.get(((long) x << 40) ^ ((long) (yy + 4096) << 20) ^ (z & 0xFFFFF)); return v == null ? 0 : v[0]; }
            public int meta(int x, int yy, int z) { int[] v = rw.get(((long) x << 40) ^ ((long) (yy + 4096) << 20) ^ (z & 0xFFFFF)); return v == null ? 0 : v[1]; }
        };
        check(!MarshintineSkyGate.frameOk(rbk, st.x(), st.base() + 3, st.z(), st.alongX()), "and its ring is broken (it has to be mended first)");
        for (int[] q : MarshintineSkyGate.frame(st.x(), st.base() + 3, st.z(), st.alongX(), false)) if (q[3] != 0) rw.putIfAbsent(((long) q[0] << 40) ^ ((long) (q[1] + 4096) << 20) ^ (q[2] & 0xFFFFF), new int[]{q[3], MarshintineSky.S_SKY_BRICK});
        for (int[] q : MarshintineSkyGate.frame(st.x(), st.base() + 3, st.z(), st.alongX(), false)) { long kk = ((long) q[0] << 40) ^ ((long) (q[1] + 4096) << 20) ^ (q[2] & 0xFFFFF); if (q[3] != 0 && rw.get(kk)[0] == 0) rw.put(kk, new int[]{q[3], MarshintineSky.S_SKY_BRICK}); }
        check(MarshintineSkyGate.frameOk(rbk, st.x(), st.base() + 3, st.z(), st.alongX()), "mended with Sky Bricks, it's whole again");
        int[] ids = new int[27], cnts = new int[27], tags = new int[27];
        ids[0] = 111; cnts[0] = 1; ids[1] = 215; cnts[1] = 3;
        MarshintineSkyGate.dressLoot(ids, cnts, tags, new Random(4));
        check(MarshintineToolWear.wear(tags[0]) >= MarshintineToolWear.max(111) * 0.79 && MarshintineEnchants.any(tags[0]) && tags[1] == 0, "the chest's tools are worn nearly through and carry a random enchantment; bones are just bones");
        // ---- wiring ----
        String v = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String w = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/InfiniteChunkWorld.java"));
        String lc = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        String tg = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineTerrainGen.java"));
        String mb = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java"));
        check(w.contains("else if (dimension == MarshintineSky.SKY) MarshintineSky.generate(c, seed());"), "the Sky generates its own chunks");
        check(v.contains("to == MarshintineSky.SKY ? MarshintineSky.DIR") && lc.contains("w.dimension == MarshintineSky.SKY) app.veil.switchDimension(MarshintineSky.SKY)"), "and saves them in its own folder, and you wake there after a reload");
        check(v.contains("if (dimension == MarshintineSky.SKY && app.py < MarshintineSky.FALL_Y) fallFromSky();") && v.contains("app.skyFall = true;"), "falling off the bottom drops you onto the Highlands");
        check(g.contains("if (skyFall) { peakFallY = py;") && g.contains("MarshintineSky.soft(chunkWorld.getBlock("), "softly, and clouds break your fall");
        check(v.contains("held == MarshintineSky.SKY_KEY && MarshintineSkyGate.ringBlock(") && v.contains("travelSky(skyHere)"), "a Sky Key wakes the gate and standing in it takes you through");
        check(tg.contains("MarshintineSkyGate.ruins(c, seed, s);") && MarshintineWorld114.GEN_VERSION >= 152, "the ruins are built in new Highlands (generation 152)");
        check(mb.contains("if (MarshintineSky.active) {") && mb.contains("MarshintineSkyBiomes.blendedGrass("), "the grass and leaves take the Sky biomes' colours");
        check(g.contains("if (skyRuin) MarshintineSkyGate.dressLoot("), "the ruin chests get their worn, enchanted tools");

        System.out.println(fails == 0 ? "ALL " + n + " SKY OPENS CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
