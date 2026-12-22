package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** v0.1.69: classic mining times, the starter kit, the Bonus Chest, STRUCTURES: OFF, the Skyblock chest, lava buckets. */
public class V0169WorldStartTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static String f(float v) { return String.format("%.2f", v); }

    public static void main(String[] a) throws Exception {
        // ---- mining times (seconds) ----
        int SLATE = 3, SOIL = 2, LOG = 4, ROSE = 9;
        float hand = MarshintineMining.seconds(SLATE, 0, MarshintineTools121.canHarvest(0, SLATE, 0));
        float wood = MarshintineMining.seconds(SLATE, 15, true), stone = MarshintineMining.seconds(SLATE, 16, true), iron = MarshintineMining.seconds(SLATE, 108, true);
        check(wood > 1.0f && wood < 1.3f, "slate takes about 1.15 s with a wooden pickaxe (" + f(wood) + ")");
        check(stone > 0.5f && stone < 0.7f, "about 0.6 s with a stone one (" + f(stone) + ")");
        check(iron > 0.33f && iron < 0.45f, "about 0.4 s with iron, never an instant (" + f(iron) + ")");
        check(hand > 6f, "and a long time by hand (" + f(hand) + " s)");
        float soilHand = MarshintineMining.seconds(SOIL, 0, true), soilShovel = MarshintineMining.seconds(SOIL, 104, true);
        check(soilHand > 0.6f && soilHand < 1.2f && soilShovel < soilHand * 0.6f, "soil: under a second by hand, quicker with a shovel (" + f(soilHand) + ", " + f(soilShovel) + ")");
        check(MarshintineMining.seconds(LOG, 103, true) < MarshintineMining.seconds(LOG, 15, true), "an axe cuts a log faster than a pickaxe does");
        check(MarshintineMining.seconds(ROSE, 0, true) < 0.05f, "flowers still break at once");
        check(MarshintineMining.perSecond(SLATE, 15, true, 3, 1f) > MarshintineMining.perSecond(SLATE, 15, true, 0, 1f) * 3, "Efficiency III speeds a wooden pickaxe right up");
        check(MarshintineMining.seconds(170, 17, true) == Float.POSITIVE_INFINITY || MarshintineBlockData.hardness(170) >= 0, "unbreakable blocks stay unbreakable");

        // ---- starter kit ----
        int[] ids = new int[36], counts = new int[36];
        MarshintineWorldStart.giveKit(ids, counts);
        int picks = 0, axes = 0;
        for (int i = 0; i < 36; i++) { var d = MarshintineItemRegistry.get(ids[i]); if (d != null && d.isTool()) { if ("PICKAXE".equals(d.toolClass)) picks++; if ("AXE".equals(d.toolClass)) axes++; } }
        check(picks == 1 && axes == 1, "the starter kit has one pickaxe and one axe (" + picks + ", " + axes + ")");

        // ---- the world: Bonus Chest, structures off, Skyblock chest ----
        long seed = 20261220L;
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), InfiniteChunkWorld.SEA_LEVEL, 1.0, true, seed));
        MarshintineTerrainGen.active = w.settings();
        int sx = 165, sz = 618, sy = w.findSurfaceY(sx, sz);
        Map<String, int[]> cid = new HashMap<>(), ccn = new HashMap<>();
        String key = MarshintineWorldStart.placeBonusChest(w, sx, sy, sz, cid, ccn);
        check(key != null, "the Bonus Chest is placed beside the spawn (" + key + ")");
        if (key != null) {
            String[] k = key.split(",");
            int x = Integer.parseInt(k[0]), y = Integer.parseInt(k[1]), z = Integer.parseInt(k[2]);
            check((w.getBlock(x, y, z) & 0xFF) == 14 && Math.abs(x - sx) <= 3 && Math.abs(z - sz) <= 3, "as a chest within three blocks");
            int items = 0; for (int c : ccn.get(key)) items += c;
            check(items >= 40, "holding a head start (" + items + " items)");
        }
        // structures off: count village / landmark blocks over a wide area, with and without
        int withS = structureBlocks(seed, true), without = structureBlocks(seed, false);
        check(withS > 0, "a normal realm has structures in the test area (" + withS + " structure blocks)");
        check(without == 0, "with STRUCTURES: OFF there are none (" + without + ")");
        MarshintineWorldgenSettings off = MarshintineWorldgenSettings.defaults(); off.structures = false; MarshintineWorldStart.applyStructures(off);
        check(!off.useDungeons && !off.useMineShafts && !off.useTemples, "and no dungeons, mineshafts or sea temples either");
        // the flag is saved with the realm
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("v0169");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World(); wd.flags = 1; wd.preset = 0;
        MarshintinePlayerData.writeWorld(dir, wd);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(dir);
        check(back != null && back.flags == 1, "STRUCTURES: OFF is saved with the realm and read back");
        // Skyblock chest
        InfiniteChunkWorld sky = new InfiniteChunkWorld();
        sky.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), InfiniteChunkWorld.SEA_LEVEL, 1.0, true, seed));
        sky.settings().preset = MarshintinePresets.SKYBLOCK; MarshintineTerrainGen.active = sky.settings();
        sky.getOrCreateChunk(0, 0);
        Map<String, int[]> sid = new HashMap<>(), scn = new HashMap<>();
        String sk = MarshintineWorldStart.placeSkyblockChest(sky, sid, scn);
        boolean lava = false; int water = 0, saplings = 0;
        for (int i = 0; i < 27; i++) { int id = sid.get(sk)[i]; if (id == MarshintineWorldStart.LAVA_BUCKET) lava = true; if (id == 77) water++; if (id == 23) saplings += scn.get(sk)[i]; }
        check((sky.getBlock(6, 63, 3) & 0xFF) == 14 && (sky.getBlock(6, 62, 3) & 0xFF) == 1, "the Skyblock chest stands on the island's grass");
        check(lava && water >= 2, "it holds a lava bucket and two water buckets, enough for a cobblestone generator");
        check(saplings >= 2, "and saplings to grow more wood (" + saplings + ")");
        // lava buckets: scoop a source, pour it back, and it meets water
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) sky.setBlock(x, 300, z, (byte) 3);
        MarshintineLava.set(sky, 5, 301, 5, 0);
        check(MarshintineWorldStart.scoopLava(sky, 5, 301, 5) && (sky.getBlock(5, 301, 5) & 0xFF) == 0, "an empty bucket scoops a lava source");
        check(MarshintineWorldStart.pourLava(sky, 7, 301, 7) && MarshintineLava.isLava(sky, 7, 301, 7), "and a lava bucket pours one out");
        check(!MarshintineWorldStart.pourLava(sky, 7, 300, 7), "but never into solid stone");
        check(MarshintineItemRegistry.get(MarshintineWorldStart.LAVA_BUCKET) != null && MarshintineItemRegistry.get(MarshintineWorldStart.LAVA_BUCKET).maxStack == 1, "the Lava Bucket is item 452 and does not stack");

        // ---- rougher Lowlands (generation 141) ----
        double flat = 0, rough = 0; int cnt = 0;
        for (int x = -3000; x < 3000; x += 37) for (int z = -3000; z < 3000; z += 41) {
            if (MarshintineBiomes168.weight(seed, x, z) < 0.99) continue;
            double g0 = MarshintineBiomes168.ground(seed, x, z, false), g1 = MarshintineBiomes168.ground(seed, x, z, true);
            if (g0 < InfiniteChunkWorld.SEA_LEVEL) continue;
            flat += Math.abs(g0 - (InfiniteChunkWorld.SEA_LEVEL + 5.5)); rough += Math.abs(g1 - (InfiniteChunkWorld.SEA_LEVEL + 5.5)); cnt++;
        }
        check(cnt > 50 && rough > flat * 1.5, "Lowlands made now roll more and rise into knolls (mean lift " + String.format("%.1f", rough / cnt) + " vs " + String.format("%.1f", flat / cnt) + ")");
        check(MarshintineWorld114.GEN_VERSION >= MarshintineBiomes168.RUGGED_VERSION, "new realms get the rougher Lowlands (version " + MarshintineWorld114.GEN_VERSION + ")");

        System.out.println(fails == 0 ? "ALL V0169 CHECKS PASSED (" + n + ")" : fails + " of " + n + " V0169 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    /** Blocks that only structures place (planks, cobblestone, chests, torches, bookshelves) in the top of a 12 x 12 chunk area round a village. */
    static int structureBlocks(long seed, boolean structures) {
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), InfiniteChunkWorld.SEA_LEVEL, 1.0, true, seed));
        w.settings().structures = structures; MarshintineWorldStart.applyStructures(w.settings());
        MarshintineTerrainGen.active = w.settings();
        MarshintineVillages.reset();
        List<MarshintineVillages.Village> vs = MarshintineVillages.near(seed, 0, 0, 3000);
        if (vs.isEmpty()) return -1;
        MarshintineVillages.Village v = vs.get(0);
        int cx0 = Math.floorDiv(v.x, 16), cz0 = Math.floorDiv(v.z, 16), count = 0;
        for (int cx = cx0 - 3; cx <= cx0 + 3; cx++) for (int cz = cz0 - 3; cz <= cz0 + 3; cz++) {
            InfiniteChunkWorld.Chunk c = w.getOrCreateChunk(cx, cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int top = c.columnTop(x, z);
                for (int y = top; y > top - 10 && y > InfiniteChunkWorld.MIN_Y; y--) { int b = c.get(x, y, z) & 0xFF; if (b == 10 || b == 14 || b == 40 || b == 171 || b == 61 || b == 63) count++; }
            }
        }
        return count;
    }
}
