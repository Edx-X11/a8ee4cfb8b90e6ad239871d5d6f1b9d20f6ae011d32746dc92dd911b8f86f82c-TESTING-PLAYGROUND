package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Alpha v0.1.4 checks: RBIScript host, /reload, biomes, structures, loot, drops, falling blocks, hitboxes, rain, sky islands. */
public class V014Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final long SEED = 12345L;
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final List<String> chat = new ArrayList<>();
    static final List<int[]> given = new ArrayList<>();
    static int fakeBlock = 3;

    public static void main(String[] a) throws Exception {
        MarshintineRbisHost.setWorld(new MarshintineRbisHost.World() {
            public void chat(String m) { chat.add(m); }
            public void give(int i, int c) { given.add(new int[]{i, c}); }
            public void drop(int i, int c, double x, double y, double z) { given.add(new int[]{i, c}); }
            public int getBlock(int x, int y, int z) { return fakeBlock; }
            public void setBlock(int x, int y, int z, int id) { }
            public double[] playerPos() { return new double[]{0, 70, 0}; }
            public long ticks() { return 1000; }
            public String weather() { return "clear"; }
            public String biomeAt(int x, int z) { return "marshintine:sleepy_valley"; }
            public void sound(String n) { }
        });
        RbiNbtStructureEngine.loadAllStructures();
        scripting();
        reload();
        sandbox();
        blockData();
        loot();
        structures();
        biomes();
        skyIslands();
        drops();
        fallingBlocks();
        hitboxes();
        rain();
        icons();
        System.out.println(fails == 0 ? "ALL V0.1.4 CHECKS PASSED" : fails + " V0.1.4 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------------------------------------
    static void scripting() {
        List<Path> files = MarshintineRbisHost.files(ROOT);
        Map<Path, List<MarshintineRbisHost.Diagnostic>> bad = MarshintineRbisHost.checkFiles(files, ROOT);
        bad.forEach((p, d) -> d.forEach(x -> System.out.println("  " + x)));
        check(files.size() >= 21 && bad.isEmpty(), "every data/, data/RBI_loot_tables/ and scripts/ .rbis file passes rbis check (" + files.size() + " files)");
        check(files.get(0).getFileName().toString().equals("marshintine_blocks.rbis") && files.get(1).getFileName().toString().equals("marshintine_items.rbis"),
                "blocks and items load first");
        MarshintineRbisHost.Result r = MarshintineRbisHost.loadAll(ROOT);
        r.problems.forEach(p -> System.out.println("  problem: " + p));
        check(r.ok() && r.problems.isEmpty(), "the real RBIScript engine runs every file with no errors or content problems (" + r.summary() + ")");
        check(r.blocks >= 95 && r.items >= 90 && r.lootTables >= 20 && r.scripts >= 3, "registries filled: blocks, items, loot tables and the behaviour scripts (3 or more)");
        check(MarshintineRbisHost.entries("structure").containsKey("marshintine:sky_island")
                && MarshintineRbisHost.entries("structure").containsKey("marshintine:ruined_sea_temple"), "marshintine_structures.rbis declares sky islands and sea temples");
        // events and rules
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("id", 4); ev.put("key", "timber_log"); ev.put("x", 1); ev.put("y", 70); ev.put("z", 2); ev.put("biome", "marshintine:sleepy_valley");
        long reached = 0;
        for (int i = 0; i < 16; i++) reached += MarshintineRbisHost.fire("block_broken", ev);
        check(reached >= 16 && reached % 16 == 0 && MarshintineRbisHost.questDone("marshintine:woodcutter"), "on event(:block_broken) handlers run; 16 logs complete the Woodcutter quest");
        check(given.stream().anyMatch(g -> g[0] == 18), "quest rewards are given (stone axe)");
        Map<String, Object> eb = new LinkedHashMap<>(); eb.put("biome", "marshintine:old_growth_woodland"); eb.put("name", "OLD GROWTH WOODLAND"); eb.put("previous", "none");
        chat.clear();
        MarshintineRbisHost.fire("enter_biome", eb); MarshintineRbisHost.fire("enter_biome", eb);
        check(chat.stream().filter(c -> c.startsWith("DISCOVERED")).count() == 1, "on event(:enter_biome) announces a biome once (game.store_get/store_set)");
        Map<String, Object> ct = new LinkedHashMap<>(); ct.put("id", 161); ct.put("key", "barley_ripe"); ct.put("x", 0); ct.put("y", 0); ct.put("z", 0); ct.put("stage", 3); ct.put("ripe", true);
        MarshintineRbisHost.fire("crop_tick", ct);
        check(MarshintineRbisHost.questDone("marshintine:first_harvest"), "on event(:crop_tick) sees a ripe crop");
        fakeBlock = 3;
        Map<String, Object> pl = new LinkedHashMap<>(); pl.put("id", 7); pl.put("key", "rose_crystal"); pl.put("x", 0); pl.put("y", 80); pl.put("z", 0);
        MarshintineRbisHost.fire("block_placed", pl);
        check(MarshintineRbisHost.questProgress("marshintine:shrine_awakener") == 1, "on event(:block_placed) reads the world through game.get_block (shrine lit)");
        MarshintineRbisHost.setState("weather", "clear");
        MarshintineRbisHost.setState("biome", "marshintine:snowy_tundra");
        MarshintineRbisHost.setState("time_of_day", "night");
        check(MarshintineRbisHost.questDone("marshintine:aurora_watcher"), "rule blocks react to world-state globals (tundra + night + clear -> Aurora Watcher)");
        check(Math.abs(MarshintineMobTuning.speed(MarshintinePassiveMobs.BAA) - 0.55) < 1e-9, "mob behaviour rules change live mob values (herds drowsy at night)");
        MarshintineRbisHost.setState("time_of_day", "day");
        check(Math.abs(MarshintineMobTuning.speed(MarshintinePassiveMobs.BAA) - 1.0) < 1e-9, "...and back at day");
        check(MarshintineRbisHost.eventErrors() == 0, "no script errors while handling events");
        // persistence
        try {
            Path f = Files.createTempFile("mstate", ".properties");
            MarshintineRbisHost.saveState(f);
            MarshintineRbisHost.loadState(null);
            boolean cleared = !MarshintineRbisHost.questDone("marshintine:woodcutter");
            MarshintineRbisHost.loadState(f);
            check(cleared && MarshintineRbisHost.questDone("marshintine:woodcutter") && MarshintineRbisHost.questProgress("marshintine:shrine_awakener") == 1,
                    "quest progress and stored values save with the world and load back");
        } catch (Exception e) { check(false, "state save " + e); }
    }

    static void reload() throws Exception {
        MarshintineRbisHost.Result r = MarshintineRbisHost.reload();
        check(r.ok() && r.applied && r.files >= 21, "/reload re-validates and hot-reloads every file (" + r.summary() + ")");
        // a broken file in a copy of the project: reload refuses and keeps the running content
        Path tmp = Files.createTempDirectory("mreload");
        copy(ROOT.resolve("data"), tmp.resolve("data")); copy(ROOT.resolve("scripts"), tmp.resolve("scripts"));
        MarshintineRbisHost.loadAll(tmp);
        float before = MarshintineBlockData.hardness(3);
        Path blocks = tmp.resolve("data/marshintine_blocks.rbis");
        String txt = Files.readString(blocks);
        Files.writeString(blocks, txt.replace("{ id: 3, key: \"highland_slate\", name: \"Highland Slate\", tile: [1, 0], hardness: 1.5",
                "{ id: 3, key: \"highland_slate\", name: \"Highland Slate\", tile: [1, 0], hardness: 4.0"));
        MarshintineRbisHost.Result ok = MarshintineRbisHost.reload();
        check(ok.ok() && Math.abs(MarshintineBlockData.hardness(3) - 4.0f) < 1e-6 && before == 1.5f, "an edited block value applies after /reload (slate hardness 1.5 -> 4.0)");
        Files.writeString(tmp.resolve("scripts/broken.rbis"), "script Broken {\n  on init { let x = \n}\n");
        MarshintineRbisHost.Result bad = MarshintineRbisHost.reload();
        check(!bad.ok() && bad.diagnostics.get(0).file.contains("broken.rbis") && bad.diagnostics.get(0).line > 0 && Math.abs(MarshintineBlockData.hardness(3) - 4.0f) < 1e-6,
                "a syntax error makes /reload refuse with file:line (" + (bad.diagnostics.isEmpty() ? "-" : bad.diagnostics.get(0)) + ") and nothing changes");
        MarshintineRbisHost.loadAll(ROOT);
        check(Math.abs(MarshintineBlockData.hardness(3) - 1.5f) < 1e-6, "loading the real project restores the shipped values");
    }

    static void sandbox() throws Exception {
        Path tmp = Files.createTempDirectory("msandbox");
        Files.createDirectories(tmp.resolve("scripts"));
        Files.writeString(tmp.resolve("scripts/evil.rbis"), "import fs\nlet secret = fs.read(\"/etc/hostname\")\n");
        MarshintineRbisHost.Result r = MarshintineRbisHost.loadAll(tmp);
        check(!r.ok() && r.diagnostics.get(0).message.toLowerCase().contains("may not read"), "game scripts are sandboxed: file reads are refused (" + (r.diagnostics.isEmpty() ? "-" : r.diagnostics.get(0).message) + ")");
        Files.writeString(tmp.resolve("scripts/evil.rbis"), "$ echo hacked\n");
        r = MarshintineRbisHost.loadAll(tmp);
        check(!r.ok(), "shell commands are refused (" + (r.diagnostics.isEmpty() ? "-" : r.diagnostics.get(0).message) + ")");
        MarshintineRbisHost.loadAll(ROOT);
    }

    // ------------------------------------------------------------------------------------------------
    static void blockData() {
        int bad = 0, n = 0;
        StringBuilder sb = new StringBuilder();
        for (int id = 1; id <= MarshintineItemRegistry.MAX_ID; id++) {
            if (!MarshintineBlockData.exists(id)) continue;
            n++;
            int d = MarshintineBlockData.dropId(id);
            boolean table = MarshintineLootEngine.blockTableFor(id) != null;
            if (d != 0 && MarshintineItemRegistry.get(d) == null) { bad++; sb.append(id).append("->").append(d).append(' '); }
            int[] t = MarshintineAtlasMap.terrainTile(id, 1);
            if (t[0] < 0 || t[0] > 15 || t[1] < 0 || t[1] >= MarshintineAtlasMap.ROWS) { bad++; sb.append("tile ").append(id).append(' '); }
            if (!table && d != 0 && d != id && MarshintineWaterlogging.dryOf(id) != d && !Set.of(37, 36, 71, 31, 158, 159, 160, 161, 169, 84, 6).contains(id)) {
                sb.append("odd ").append(id).append("->").append(d).append(' ');
            }
        }
        if (sb.length() > 0) System.out.println("  " + sb);
        check(bad == 0, "drop audit: every block (" + n + ") drops nothing or a real item, and has a valid atlas tile");
        check(MarshintineBlockData.dropId(171) == 171 && MarshintineBlockData.dropId(172) == 172 && MarshintineBlockData.dropId(4) == 4,
                "cobblestone, mossy cobblestone and logs drop themselves");
        check(MarshintineAtlasMap.isCubeBlock(4) && MarshintineAtlasMap.isCubeBlock(5) && MarshintineAtlasMap.terrainTile(4, 1)[0] == 4,
                "log and leaf drops draw as textured cubes from the terrain atlas");
        check(MarshintineBlockData.hardness(170) < 0 && MarshintineBlockData.breakRate(170) == 0f, "bedrock cannot be broken (hardness -1)");
        check(MarshintineBlockData.breakRate(9) > 10f && Math.abs(MarshintineBlockData.breakRate(3) - 1 / 1.5f) < 1e-6, "plants break instantly; slate takes 1.5x timber");
        check(MarshintineBlockData.toolMultiplier(3, 17) > 4f && MarshintineBlockData.toolMultiplier(3, 18) == 1f && MarshintineBlockData.toolMultiplier(4, 18) > 3f,
                "the right tool speeds mining up (pickaxe on slate, axe on logs; an axe does nothing for slate)");
        check(MarshintineBlockProps.isGravityBlock(57) && MarshintineBlockProps.isGravityBlock(98) && !MarshintineBlockProps.isGravityBlock(3), "gravity flags come from the data file");
        check(!MarshintineBlockProps.hasCollision(100) && MarshintineBlockProps.hasCollision(3), "passable flags come from the data file");
        check(MarshintineBlockData.lightLevel(13) == 14 && MarshintineBlockData.lightLevel(82) == 15 && MarshintineBlockData.lightLevel(3) == 0, "light levels come from the data file");
        check(MarshintineBlockData.renderPass(9) == MarshintineBlockData.PASS_CROSS && MarshintineBlockData.renderPass(6) == MarshintineBlockData.PASS_WATER,
                "render passes come from the data file");
        check(MarshintineWaterlogging.isWaterloggable(65) && !MarshintineWaterlogging.isWaterloggable(3), "waterloggable flags come from the data file");
    }

    static void loot() {
        Random rng = new Random(7);
        int flint = 0, gravel = 0;
        for (int i = 0; i < 4000; i++) for (int[] s : MarshintineLootEngine.roll("marshintine:blocks/highland_gravel", rng, null)) { if (s[0] == 141) flint++; if (s[0] == 98) gravel++; }
        check(Math.abs(flint / 4000.0 - 0.10) < 0.02 && flint + gravel == 4000, "gravel drops flint 10% / gravel 90% (" + flint + " flint in 4000)");
        boolean barleyOk = true;
        for (int i = 0; i < 200; i++) {
            int wheat = 0, seeds = 0;
            for (int[] s : MarshintineLootEngine.roll("marshintine:blocks/barley_ripe", rng, null)) { if (s[0] == 155) wheat += s[1]; if (s[0] == 100) seeds += s[1]; }
            if (wheat != 1 || seeds < 1 || seeds > 3) barleyOk = false;
        }
        check(barleyOk, "ripe barley drops wheat plus 1..3 seeds");
        Set<Integer> baa = new HashSet<>(), coo = new HashSet<>(), wisp = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            MarshintineLootEngine.roll("marshintine:mobs/baa", rng, null).forEach(s -> baa.add(s[0]));
            MarshintineLootEngine.roll("marshintine:mobs/coo", rng, null).forEach(s -> coo.add(s[0]));
            MarshintineLootEngine.roll("marshintine:mobs/wisp", rng, null).forEach(s -> wisp.add(s[0]));
        }
        check(baa.containsAll(Set.of(30, 182)) && coo.containsAll(Set.of(183, 184)) && wisp.containsAll(Set.of(185, 186)),
                "mob loot: Baa wool + mutton, Coo leather + beef, Wisp glow dust + rose crystal shards");
        int shardsFrozen = 0, shardsWarm = 0;
        for (int i = 0; i < 3000; i++) {
            for (int[] s : MarshintineLootEngine.roll("marshintine:fishing/catch", rng, "marshintine:frozen_river")) if (s[0] == 186) shardsFrozen++;
            for (int[] s : MarshintineLootEngine.roll("marshintine:fishing/catch", rng, "marshintine:tropical_sea")) if (s[0] == 186) shardsWarm++;
        }
        check(shardsFrozen > 10 && shardsWarm == 0, "fishing is biome-aware (crystal shards only in frozen water: " + shardsFrozen + " vs " + shardsWarm + ")");
        List<int[]> chest = MarshintineLootEngine.roll("marshintine:sky_island_chest", rng, null);
        check(!chest.isEmpty() && MarshintineLootEngine.has("marshintine:village_hut_chest") && MarshintineLootEngine.has("marshintine:sunken_loch_chest")
                && MarshintineLootEngine.has("marshintine:ruined_shrine_chest"), "chest tables from chests.rbis are installed (weighted, min-max rolls)");
        MarshintineLootEngine.resetDefaults();
        check(MarshintineLootEngine.has("marshintine:sky_island_chest"), "script tables survive a world reset");
    }

    // ------------------------------------------------------------------------------------------------
    static void structures() throws Exception {
        int ok = 0;
        for (String core : RbiNbtStructureEngine.CORE) {
            Path p = ROOT.resolve("structures").resolve(core + ".rbinbt");
            String txt = Files.readString(p);
            RbiNbtStructureEngine.RbiNbtBlueprint bp = RbiNbtStructureEngine.parseRbiNbt(txt);
            boolean good = bp.dataVersion == 3954 && bp.rleTotal == bp.sizeX * bp.sizeY * bp.sizeZ && bp.problems.isEmpty()
                    && txt.contains("\"placement_zone\"") && txt.contains("\"biomes\"") && !bp.lootTable.isEmpty() && MarshintineLootEngine.has(bp.lootTable);
            if (!good) System.out.println("  " + core + ": dv=" + bp.dataVersion + " rle=" + bp.rleTotal + "/" + bp.sizeX * bp.sizeY * bp.sizeZ + " " + bp.problems + " loot=" + bp.lootTable);
            if (good) ok++;
        }
        check(ok == 8, "the 8 .rbinbt structures are DataVersion 3954 with exact RLE sums, zones, biome filters and loot tables (" + ok + "/8)");
        RbiNbtStructureEngine.RbiNbtBlueprint hut = RbiNbtStructureEngine.find("marshintine:valley_village_hut");
        check(hut != null && hut.pois.size() == 2 && RbiNbtStructureEngine.voxel(hut, 3, 1, 3) == 8, "village hut marks rose_kiln (a real kiln) and glassmaker_bed points of interest");
        RbiNbtStructureEngine.RbiNbtBlueprint shortOne = RbiNbtStructureEngine.parseRbiNbt(
                "rbinbt \"marshintine:t\" { \"DataVersion\": int = 3954; \"size\": int_array = I;[2, 2, 2]; \"placement_zone\": string = \"surface_meadow\"; "
                        + "\"palette\": list = [ { \"Name\": string = \"marshintine:cobblestone\"; } ]; \"blocks_rle\": int_array = I;[3, 1]; }");
        RbiNbtStructureEngine.RbiNbtBlueprint longOne = RbiNbtStructureEngine.parseRbiNbt(
                "rbinbt \"marshintine:t\" { \"DataVersion\": int = 3954; \"size\": int_array = I;[2, 2, 2]; \"placement_zone\": string = \"surface_meadow\"; "
                        + "\"palette\": list = [ { \"Name\": string = \"marshintine:cobblestone\"; } ]; \"blocks_rle\": int_array = I;[30, 1]; }");
        check(shortOne.problems.size() == 1 && RbiNbtStructureEngine.voxel(shortOne, 0, 0, 0) == (byte) 171 && RbiNbtStructureEngine.voxel(shortOne, 1, 1, 1) == 0,
                "short RLE data is padded with air and reported");
        check(longOne.problems.size() == 1 && RbiNbtStructureEngine.voxel(longOne, 1, 1, 1) == (byte) 171, "long RLE data is clamped and reported");
        // generate a region and count placed structures and POIs
        MarshintineWorldgenSettings S = MarshintineWorldgenSettings.load();
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
        MarshintineTerrainGen.active = S;
        RbiNbtStructureEngine.POIS.clear();
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        for (int cx = -24; cx <= 24; cx++) for (int cz = -24; cz <= 24; cz++) w.getOrCreateChunk(cx, cz);
        Map<String, Integer> byTable = new TreeMap<>();
        for (String t : MarshintineLootEngine.PENDING_CHEST_LOOT.values()) byTable.merge(t, 1, Integer::sum);
        System.out.println("  chests by loot table in 49x49 chunks: " + byTable);
        long kinds = byTable.keySet().stream().filter(t -> !t.equals("marshintine:ruined_shrine_chest") && !t.equals("marshintine:geode_chamber_chest")).count();
        check(kinds >= 4, "structures spawn in their zones and bind their own loot tables (" + kinds + " table kinds)");
        check(RbiNbtStructureEngine.POIS.containsKey("marshintine:rose_kiln") || !byTable.containsKey("marshintine:village_hut_chest"),
                "placed village huts register their points of interest " + RbiNbtStructureEngine.POIS.keySet());
    }

    static void biomes() {
        MarshintineWorldgenSettings S = MarshintineWorldgenSettings.load();
        S.genVersion = 115;   // v0.1.18: these are the v0.1.4 biomes, checked on the biome map from before the v0.1.18 biomes
        MarshintineTerrainGen.active = S;
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        BiomeProvider.Biome[] want = {BiomeProvider.Biome.WINDSWEPT_CRAGS, BiomeProvider.Biome.SLEEPY_VALLEY, BiomeProvider.Biome.OLD_GROWTH_WOODLAND,
                BiomeProvider.Biome.SNOWY_TUNDRA, BiomeProvider.Biome.SNOWY_SHORE, BiomeProvider.Biome.FROZEN_RIVER, BiomeProvider.Biome.SNOWY_WOODLAND};
        Map<BiomeProvider.Biome, int[]> found = new EnumMap<>(BiomeProvider.Biome.class);
        for (int r = 0; r < 12000 && !found.keySet().containsAll(Arrays.asList(want)); r += 32) for (int a = 0; a < 360; a += Math.max(2, 720 / Math.max(1, r / 32 + 1))) {
            int x = (int) (Math.cos(Math.toRadians(a)) * r), z = (int) (Math.sin(Math.toRadians(a)) * r);
            MarshintineTerrainGen.column(SEED, x, z, S, ci);
            if (!found.containsKey(ci.biome)) found.put(ci.biome, new int[]{x, z});
        }
        int have = 0; for (BiomeProvider.Biome b : want) if (found.containsKey(b)) have++; else System.out.println("  missing " + b);
        check(have == 7, "all 7 new biomes generate (" + have + "/7)");
        // Sleepy Valley heights
        int in = 0, tot = 0;
        int[] v = null;
        for (int x = -6000; x <= 6000 && v == null; x += 50) for (int z = -6000; z <= 6000 && v == null; z += 50) {
            boolean all = true;
            for (int ox = -120; ox <= 120 && all; ox += 40) for (int oz = -120; oz <= 120 && all; oz += 40) if (BiomeProvider.landBiome(SEED, x + ox, z + oz) != BiomeProvider.Biome.SLEEPY_VALLEY) all = false;
            if (all) { MarshintineTerrainGen.column(SEED, x, z, S, ci); if (!ci.ocean && ci.cont > S.coastThreshold + 0.3) v = new int[]{x, z}; }
        }
        if (v != null) for (int dx = -200; dx <= 200; dx += 8) for (int dz = -200; dz <= 200; dz += 8) {
            MarshintineTerrainGen.column(SEED, v[0] + dx, v[1] + dz, S, ci);
            boolean deep = true;
            for (int ox = -40; ox <= 40 && deep; ox += 20) for (int oz = -40; oz <= 40 && deep; oz += 20) if (BiomeProvider.landBiome(SEED, v[0] + dx + ox, v[1] + dz + oz) != BiomeProvider.Biome.SLEEPY_VALLEY) deep = false;
            if (!deep || ci.ocean || ci.river > 0) continue;
            tot++; if (ci.surface >= 66 && ci.surface <= 82) in++;
        }
        check(tot > 20 && in >= tot * 0.95, "Sleepy Valley rolls between Y 66 and 82 (" + in + "/" + tot + " inner columns)");
        // Frozen river: ice at 64 over gravel / clay
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp); MarshintineTerrainGen.active = S;
        int[] fr = found.get(BiomeProvider.Biome.FROZEN_RIVER);
        int ice = 0, bed = 0, cols = 0;
        if (fr != null) {
            for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) {
                MarshintineTerrainGen.column(SEED, fr[0] + dx, fr[1] + dz, S, ci);
                if (ci.biome != BiomeProvider.Biome.FROZEN_RIVER || ci.surface >= SEA_LEVEL) continue;
                cols++;
                if (w.getBlock(fr[0] + dx, SEA_LEVEL, fr[1] + dz) == (byte) 156) ice++;
                int b = w.getBlock(fr[0] + dx, ci.surface, fr[1] + dz) & 0xFF;
                if (b == 98 || b == 168) bed++;
            }
        }
        check(cols > 10 && ice >= cols * 0.9 && bed >= cols * 0.8, "Frozen River: sea ice at Y 64 over gravel and clay beds (" + ice + " ice, " + bed + " beds / " + cols + ")");
        // Snowy shore and tundra surfaces
        int[] sh = found.get(BiomeProvider.Biome.SNOWY_SHORE);
        int shoreOk = 0, shoreN = 0;
        if (sh != null) for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
            MarshintineTerrainGen.column(SEED, sh[0] + dx, sh[1] + dz, S, ci);
            if (ci.biome != BiomeProvider.Biome.SNOWY_SHORE || ci.ocean) continue;
            int b = w.getBlock(sh[0] + dx, ci.surface, sh[1] + dz) & 0xFF; if (b == 0) continue; shoreN++; if (b == 32 || b == 98 || b == 3 || b == 94) shoreOk++;   // 3 / 94: glacial erratics resting on the beach
        }
        check(shoreN > 3 && shoreOk == shoreN, "Snowy Shore beaches are snow and gravel (with the odd erratic boulder) (" + shoreOk + "/" + shoreN + ")");
        int[] tu = found.get(BiomeProvider.Biome.SNOWY_TUNDRA);
        int snow = 0, tn = 0;
        if (tu != null) for (int dx = -30; dx <= 30; dx += 3) for (int dz = -30; dz <= 30; dz += 3) {
            MarshintineTerrainGen.column(SEED, tu[0] + dx, tu[1] + dz, S, ci);
            if (ci.biome != BiomeProvider.Biome.SNOWY_TUNDRA || ci.ocean) continue;
            int b = w.getBlock(tu[0] + dx, ci.surface, tu[1] + dz) & 0xFF; if (b == 0) continue;   // v0.1.14: a cave mouth carved through the surface is not ground
            tn++; if (b == 32 || b == 156 || b == 3) snow++;
        }
        check(tn > 10 && snow >= tn * 0.95, "Snowy Tundra is snow plains with ice patches (" + snow + "/" + tn + ")");
        // Old growth: 2x2 trunks and mossy boulders somewhere around
        int[] og = found.get(BiomeProvider.Biome.OLD_GROWTH_WOODLAND);
        int thick = 0, mossy = 0;
        if (og != null) for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) {
            Chunk c = w.getOrCreateChunk(Math.floorDiv(og[0], 16) + cx, Math.floorDiv(og[1], 16) + cz);
            for (int lx = 0; lx < 15; lx++) for (int lz = 0; lz < 15; lz++) for (int y = 70; y < 200; y += 1) {
                if (c.get(lx, y, lz) == 4 && c.get(lx + 1, y, lz) == 4 && c.get(lx, y, lz + 1) == 4 && c.get(lx + 1, y, lz + 1) == 4 && c.get(lx, y + 8, lz) == 4) { thick++; break; }
            }
            for (byte[] s : c.sections) if (s != null) for (byte b : s) if ((b & 0xFF) == 172) mossy++;
        }
        check(thick > 0 && mossy > 0, "Old Growth Woodland has 2x2 giant conifers and mossy cobblestone boulders (" + thick + " trunks, " + mossy + " mossy)");
        int[] cr = found.get(BiomeProvider.Biome.WINDSWEPT_CRAGS);
        int high = 0, snowHigh = 0, over = 0;
        if (cr != null) for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) {
            Chunk c = w.getOrCreateChunk(Math.floorDiv(cr[0], 16) + cx, Math.floorDiv(cr[1], 16) + cz);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                MarshintineTerrainGen.column(SEED, c.cx * 16 + lx, c.cz * 16 + lz, S, ci);
                if (ci.biome != BiomeProvider.Biome.WINDSWEPT_CRAGS || ci.ocean) continue;
                int top = c.columnTop(lx, lz);
                if (ci.surface > 145 && ci.surface < S.snowLine) { int b = c.get(lx, ci.surface, lz) & 0xFF; if (b == 0) continue; high++; if (b == 32 || b == 3) snowHigh++; }  // b == 0: a cave mouth
                for (int y = ci.surface + 1; y < top; y++) if (c.get(lx, y, lz) == 0 && c.get(lx, y + 1, lz) == 3) { over++; break; }
            }
        }
        check(cr != null && (high == 0 || snowHigh >= high * 0.95), "Windswept Crags: snow (or bare rock) above Y 140 (" + snowHigh + "/" + high + ")");
        check(over > 0, "Windswept Crags have rock overhangs (" + over + " columns)");
        check(BiomeProvider.auroraStrength(SEED, tu == null ? 0 : tu[0], tu == null ? 0 : tu[1]) > 1.5f, "aurora is strongest over the Snowy Tundra");
    }

    static void skyIslands() {
        MarshintineWorldgenSettings S = MarshintineWorldgenSettings.load();
        MarshintineTerrainGen.active = S;
        int islands = 0, cells = 0, minW = 99, maxW = 0, monolith = 0;
        List<int[]> centres = new ArrayList<>();
        for (int gx = -6; gx < 6; gx++) for (int gz = -6; gz < 6; gz++) {
            cells++;
            MarshintineSkyIslandsGen.Island is = MarshintineSkyIslandsGen.islandForCell(SEED, gx, gz, 0);
            if (is.blocked) continue;
            islands++; centres.add(new int[]{is.cx, is.cz});
            int wmin = 99;
            for (int a = 0; a < 360; a += 30) {
                double ang = Math.toRadians(a); int rr = 0;
                while (MarshintineSkyIslandsGen.depthAt(is, is.cx + (int) Math.round(Math.cos(ang) * rr), is.cz + (int) Math.round(Math.sin(ang) * rr)) >= 0 && rr < 40) rr++;
                wmin = Math.min(wmin, rr);
            }
            int width = 2 * is.radius;
            minW = Math.min(minW, width); maxW = Math.max(maxW, width);
            if (is.monolith) monolith++;
        }
        double perChunk = islands / (double) (cells * MarshintineSkyIslandsGen.CELL_CHUNKS * MarshintineSkyIslandsGen.CELL_CHUNKS);
        check(perChunk < (1 / 14.0) * 0.15, String.format("sky islands are at least 85%% rarer than one per 14 chunks (%.4f per chunk)", perChunk));
        double nearest = 0; int pairs = 0;
        for (int[] c1 : centres) { double best = 1e9; for (int[] c2 : centres) if (c1 != c2) best = Math.min(best, Math.hypot(c1[0] - c2[0], c1[1] - c2[1])); if (best < 1e9) { nearest += best; pairs++; } }
        double avgChunks = pairs == 0 ? 0 : nearest / pairs / 16.0;
        check(avgChunks >= 12 && avgChunks <= 26, String.format("neighbouring islands are about 16..24 chunks apart (average nearest %.1f chunks)", avgChunks));
        check(minW >= 16 && maxW <= 28, "island plateaus are 16..28 blocks wide (" + minW + ".." + maxW + ")");
        check(monolith > 0 && monolith < islands, "some islands carry the solitary_monolith, others a grove (" + monolith + "/" + islands + ")");
        // build one island across its chunks and look at it
        MarshintineSkyIslandsGen.Island is = null;
        for (int gx = 0; gx < 6 && is == null; gx++) { MarshintineSkyIslandsGen.Island t = MarshintineSkyIslandsGen.islandForCell(SEED, gx, 0, 0); if (!t.blocked) is = t; }
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp); MarshintineTerrainGen.active = S;
        int grass = 0, heather = 0, corundum = 0, logs = 0, crystal = 0, slate = 0;
        if (is != null) {
            for (int x = is.cx - 32; x <= is.cx + 32; x++) for (int z = is.cz - 32; z <= is.cz + 32; z++) for (int y = is.topY - 30; y <= is.topY + 12; y++) {
                int b = w.getBlock(x, y, z) & 0xFF;
                if (b == 1 && y == is.topY) grass++; if (b == 100) heather++; if (b == 48) corundum++; if (b == 4) logs++; if (b == 7) crystal++; if (b == 3 && y > is.topY) slate++;
            }
        }
        check(grass > 150 && heather > 10, "the plateau is grass with heather (" + grass + " grass, " + heather + " heather)");
        check(corundum > 0 && crystal > 0, "Rose Crystal veins with Corundum clusters hang underneath (" + crystal + " crystal, " + corundum + " corundum)");
        check(logs > 0 || slate > 0, "crowned by trees or the monolith (" + logs + " logs, " + slate + " monolith stone)");
        // seamless across chunk borders: compare with a fresh world generated in another order
        InfiniteChunkWorld w2 = new InfiniteChunkWorld(); w2.init(lp);
        int diff = 0;
        if (is != null) for (int x = is.cx + 32; x >= is.cx - 32; x -= 1) for (int z = is.cz + 32; z >= is.cz - 32; z -= 1) for (int y = is.topY - 30; y <= is.topY + 12; y += 2)
            if (w2.getBlock(x, y, z) != w.getBlock(x, y, z)) diff++;
        check(diff == 0, "islands are identical whatever order their chunks generate in (" + diff + " differences)");
    }

    // ------------------------------------------------------------------------------------------------
    static void drops() {
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
        MarshintineTerrainGen.active = MarshintineWorldgenSettings.load();
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) w.getOrCreateChunk(cx, cz);
        MarshintineTerrainRenderer.daylight = 1f; MarshintineTerrainRenderer.minAmbient = 0.05f; MarshintineTerrainRenderer.brightness = 0.5f;
        int top = w.highestBlockIfLoaded(8, 8);
        float open = MarshintineEntityLight.sample(w, 8.5, top + 1, 8.5, 1000, 0, 1000, 0, 0f);
        float deep = MarshintineEntityLight.sample(w, 8.5, top - 40, 8.5, 1000, 0, 1000, 0, 0f);
        MarshintineTerrainRenderer.daylight = 0.1f;
        float night = MarshintineEntityLight.sample(w, 8.5, top + 1, 8.5, 1000, 0, 1000, 0, 0f);
        MarshintineTerrainRenderer.daylight = 1f;
        check(open > 0.95f && deep < 0.35f && night < 0.5f, String.format("dropped items take sky light x daylight: open %.2f, underground %.2f, at night %.2f", open, deep, night));
        w.setBlock(8, top - 40, 9, (byte) 13);
        float torch = MarshintineEntityLight.sample(w, 8.5, top - 40, 8.5, 1000, 0, 1000, 0, 0f);
        check(torch > deep + 0.3f, String.format("block light from a torch lights drops underground (%.2f)", torch));
        check(MarshintineEntityLight.emissive(13) && MarshintineEntityLight.emissive(82) && MarshintineEntityLight.emissive(7) && !MarshintineEntityLight.emissive(4),
                "torches, lanterns and rose crystal stay bright as items");
        check(MarshintineEntityLight.SHADE_TOP > MarshintineEntityLight.SHADE_Z && MarshintineEntityLight.SHADE_Z > MarshintineEntityLight.SHADE_X && MarshintineEntityLight.SHADE_X > MarshintineEntityLight.SHADE_BOTTOM,
                "item cubes have directional face shading");
    }

    static void fallingBlocks() {
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
        MarshintineTerrainGen.active = MarshintineWorldgenSettings.load();
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        MarshintineFallingBlocks.clear();
        int x = 5, z = 5, base = 300;
        w.setBlock(x, base, z, (byte) 3);
        for (int i = 1; i <= 3; i++) w.setBlock(x, base + i, z, (byte) 98);
        for (int i = 0; i < 4; i++) MarshintineFallingBlocks.step(w, null);
        MarshintineFallingBlocks.clear();
        int[] startTick = new int[3];
        Arrays.fill(startTick, -1);
        w.setBlock(x, base, z, (byte) 0);   // remove the support
        for (int t = 1; t <= 12; t++) {
            MarshintineFallingBlocks.step(w, null);
            for (int i = 0; i < 3; i++) if (startTick[i] < 0 && w.getBlock(x, base + 1 + i, z) == 0) startTick[i] = t;
        }
        check(startTick[0] == 1 && startTick[1] - startTick[0] == 2 && startTick[2] - startTick[1] == 2,
                "a collapsing gravel column falls one block every 2 ticks " + Arrays.toString(startTick));
        boolean interp = !MarshintineFallingBlocks.ACTIVE.isEmpty() && MarshintineFallingBlocks.ACTIVE.get(0).prevY > MarshintineFallingBlocks.ACTIVE.get(0).y;
        check(interp, "falling blocks keep prevY so rendering can interpolate with partialTicks");
        check(MarshintineFallingBlocks.partialTicks() >= 0f && MarshintineFallingBlocks.partialTicks() <= 1f, "partialTicks is a 0..1 fraction");
    }

    static void hitboxes() {
        float[] b = MarshintineBlockProps.selectionBox(9);
        check(b[0] == 0.2f && b[2] == 0.2f && b[3] == 0.8f && b[5] == 0.8f && b[1] == 0f && b[4] == 0.8f, "flowers have a 0.2..0.8 x 0..0.8 selection box");
        boolean all = true;
        for (int id : new int[]{9, 23, 100, 158, 159, 160, 161}) all &= MarshintineBlockProps.selectionBox(id)[3] == 0.8f && !MarshintineBlockProps.selectionContains(id, 0.1, 0.5, 0.5);
        check(all, "heather, saplings and every barley stage use the compact box; a ray beside them passes through");
        check(MarshintineBlockProps.selectionContains(3, 0.05, 0.95, 0.05), "full blocks keep the whole cube");
    }

    static void rain() {
        float[] l = MarshintineRainAudio.loop();
        double secs = l.length / MarshintineRainAudio.RATE;
        double meanStep = 0, peak = 0;
        for (int i = 1; i < l.length; i++) { meanStep += Math.abs(l[i] - l[i - 1]); peak = Math.max(peak, Math.abs(l[i])); }
        meanStep /= l.length - 1;
        double seam = Math.abs(l[0] - l[l.length - 1]);
        check(secs >= 4 && secs <= 6, String.format("rain loop is %.1f s long", secs));
        check(seam < meanStep * 6 && peak <= 0.91, String.format("rain loop wraps seamlessly (seam step %.4f vs typical %.4f) without clipping", seam, meanStep));
        // energy split: a low-passed pink/brown noise has far more energy in slow changes than in sample-to-sample jitter
        double e = 0, d = 0;
        for (int i = 1; i < l.length; i++) { e += l[i] * l[i]; d += (l[i] - l[i - 1]) * (l[i] - l[i - 1]); }
        check(d / e < 0.35, String.format("rain is low-passed pink/brown noise, not white hiss (difference/energy %.2f; white noise is 2.0)", d / e));
    }

    static void icons() {
        int w = 1024, h = 1024, cell = 64;
        int[] px = new int[w * h];
        Arrays.fill(px, 0xFF2E2434);                       // the atlas's dark purple filler
        int[] slot = MarshintineAtlasMap.itemSlot(150);
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) px[(slot[1] * cell + y) * w + slot[0] * cell + x] = 0xFFFF0000;  // "real art" elsewhere
        MarshintineTextureFixups.fixItems(px, w, h);
        int[] s182 = MarshintineAtlasMap.itemSlot(182);
        int clear = 0, painted = 0;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int p = px[(s182[1] * cell + y) * w + s182[0] * cell + x]; if (p == 0) clear++; else painted++; }
        check(painted > 200 && clear > 1000, "new items get pixel icons painted over the atlas filler (raw mutton: " + painted + " px)");
        boolean untouched = px[(slot[1] * cell + 5) * w + slot[0] * cell + 5] == 0xFFFF0000;
        check(untouched, "existing art is never painted over");
        check(MarshintineItemRegistry.get(182) != null && MarshintineItemRegistry.get(186) != null && MarshintineItemRegistry.MAX_ID >= 186, "items 182..186 are registered");
    }

    static void copy(Path from, Path to) throws Exception {
        try (var s = Files.walk(from)) {
            for (Path p : s.toList()) {
                Path t = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(t); else Files.copy(p, t, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
