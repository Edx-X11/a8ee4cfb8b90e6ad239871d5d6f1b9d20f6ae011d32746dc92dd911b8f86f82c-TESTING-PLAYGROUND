package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.5 Phase B checks: kiln, runestone altar, gear, currach, vents, Ultra Elder Coo, saves. */
public class V015BTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        registry();
        kiln();
        altar();
        gear();
        currach();
        vents();
        elder();
        saves();
        System.out.println(fails == 0 ? "ALL V015 PHASE B CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void registry() {
        check(MarshintineItemRegistry.MAX_ID >= 204 && MarshintineItemRegistry.get(204).key.equals("rose_glass_diving_helm"), "ids append-only up to 204 (diving helm)");
        check(MarshintineItemRegistry.get(194).block && MarshintineItemRegistry.get(195).block && MarshintineBlockData.exists(194), "rose glass (194) and highland bricks (195) are blocks");
        check(MarshintineMeshBuilder.defaultRenderPass(194) == MarshintineBlockData.PASS_TRANSLUCENT && MarshintineAtlasMap.builtinTile(194, 0)[0] == 10, "rose glass draws like glass with its own tile (10,14)");
        boolean icons = true; for (int id = 196; id <= 204; id++) icons &= MarshintineItemIcons.has(id);
        check(icons, "runestones, sulfur crystal, currach, snorkel and helm have drawn icons");
    }

    static int[] ids = new int[4], counts = new int[4];
    static void load(int a, int ac, int b, int bc, int fuel, int fc) { Arrays.fill(ids, 0); Arrays.fill(counts, 0); ids[0] = a; counts[0] = ac; ids[3] = b; counts[3] = bc; ids[1] = fuel; counts[1] = fc; }

    static void kiln() {
        List<MarshintineKiln.Recipe> rs = MarshintineKiln.recipes();
        check(rs.stream().anyMatch(r -> r.id.equals("marshintine:diving_helm") && r.inB == 48 && r.countA == 3), "kiln recipes come from marshintine_recipes.rbis (two-input diving helm) (" + rs.size() + ")");
        MarshintineKiln.State st = new MarshintineKiln.State();
        load(57, 2, 0, 0, 27, 1);
        for (int i = 0; i < 200; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
        check(ids[2] == 194 && counts[2] == 2 && counts[0] == 0, "gravisand smelts into rose glass, one per 3 s (" + counts[2] + ")");
        check(st.burnLeft > 0 && counts[1] == 0, "one charcoal is still burning after two items");
        st = new MarshintineKiln.State(); load(194, 3, 48, 2, 27, 1);
        for (int i = 0; i < 90; i++) MarshintineKiln.tick(st, ids, counts, 0.1f);
        check(ids[2] == 0 && MarshintineKiln.progress(st) > 0.8f, "diving helm takes 10 s (" + String.format("%.2f", MarshintineKiln.progress(st)) + " after 9 s)");
        for (int i = 0; i < 20; i++) MarshintineKiln.tick(st, ids, counts, 0.1f);
        check(ids[2] == 204 && ids[0] == 0 && ids[3] == 0, "3 rose glass + 2 corundum become a Rose-Glass Diving Helm");
        st = new MarshintineKiln.State(); load(48, 2, 194, 3, 27, 1);
        check(MarshintineKiln.find(ids, counts) != null && MarshintineKiln.find(ids, counts).out == 204, "two-input recipes work with the inputs either way round");
        st = new MarshintineKiln.State(); load(182, 1, 0, 0, 0, 0);
        for (int i = 0; i < 100; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
        check(ids[2] == 0 && counts[0] == 1, "nothing cooks without fuel");
        st = new MarshintineKiln.State(); load(3, 1, 0, 0, 3, 5);
        for (int i = 0; i < 100; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
        check(counts[1] == 5 && ids[2] == 0, "stone is not fuel");
        st = new MarshintineKiln.State(); load(155, 3, 0, 0, 12, 8);
        for (int i = 0; i < 100; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
        check(ids[2] == 147 && counts[1] < 8, "3 wheat bake into barley bread on stick fuel");
        st = new MarshintineKiln.State(); load(96, 1, 0, 0, 196, 1);
        for (int i = 0; i < 80; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
        check(ids[2] == 196 && counts[2] == 2 && MarshintineKiln.fuelSeconds(196) == 18f, "sulfur stone smelts into 2 sulfur crystals, which also burn for 18 s");
        st = new MarshintineKiln.State(); load(168, 1, 0, 0, 27, 1); ids[2] = 26; counts[2] = 5;
        for (int i = 0; i < 100; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
        check(ids[2] == 26 && counts[0] == 1, "a full or different output slot blocks cooking");
        // data change + reload
        try {
            Path tmp = Files.createTempDirectory("v015kiln");
            V015Test.copyTree(ROOT.resolve("data"), tmp.resolve("data")); V015Test.copyTree(ROOT.resolve("scripts"), tmp.resolve("scripts"));
            Path rp = tmp.resolve("data/marshintine_recipes.rbis");
            Files.writeString(rp, Files.readString(rp).replace("output: { item: \"marshintine:sulfur_crystal\", count: 2 }", "output: { item: \"marshintine:sulfur_crystal\", count: 5 }"));
            MarshintineScripting.loadAll(tmp);
            st = new MarshintineKiln.State(); load(96, 1, 0, 0, 27, 1);
            for (int i = 0; i < 80; i++) MarshintineKiln.tick(st, ids, counts, 0.05f);
            check(counts[2] == 5, "editing a kiln recipe in the data file changes it after /reload (" + counts[2] + ")");
        } catch (Exception e) { check(false, "kiln reload: " + e); }
        MarshintineScripting.loadAll(ROOT);
    }

    static void altar() throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v015altar"));
        m.enchantSlots[0] = 197; m.enchantCounts[0] = 2; m.enchantSlots[1] = 186; m.enchantCounts[1] = 3; m.enchantSlots[2] = 185; m.enchantCounts[2] = 1;
        check(m.canEngrave(0) && m.canEngrave(1) && !m.canEngrave(2) && !m.canEngrave(3), "altar: costs gate which runes can be engraved");
        check(m.engrave(0) && m.cursorId == 198 && m.enchantCounts[0] == 1 && m.enchantCounts[1] == 1 && m.enchantSlots[2] == 0, "engraving Loch Lung uses 1 base, 2 shards, 1 dust");
        m.cursorId = 0; m.cursorCount = 0;
        m.enchantSlots[0] = 143; m.enchantCounts[0] = 1; m.enchantSlots[1] = 186; m.enchantCounts[1] = 3;
        check(m.engrave(1) && m.cursorId == 199, "paper works as a base too (Crag Climber)");
        check(!m.engrave(1), "nothing left: no more engraving");
    }

    static void gear() {
        MarshintineGear g = new MarshintineGear();
        int[] inv = new int[36], cnt = new int[36];
        g.refresh(inv, cnt);
        double baseSwim = g.swimFactor(); float baseAir = g.airInterval();
        inv[20] = 198; cnt[20] = 1; inv[5] = 204; cnt[5] = 1; inv[30] = 201; cnt[30] = 1;
        g.refresh(inv, cnt);
        check(g.swimFactor() > baseSwim * 1.5 && Math.abs(g.airInterval() - baseAir * 6) < 1e-4, "Loch Lung + diving helm: faster swimming, air lasts 6x as long");
        check(g.fallDamage(6.0) == 0 && g.fallDamage(10.0) == 4 && new MarshintineGear().fallDamage(10.0) == 7, "Feather Fall: 3 less damage, 3 blocks more before it hurts");
        inv[1] = 199; cnt[1] = 1; inv[2] = 200; cnt[2] = 1; inv[3] = 203; cnt[3] = 1; g.refresh(inv, cnt);
        check(g.miningMultiplier(1) == 1.6f && g.miningMultiplier(2) == 1f, "Crag Climber speeds up pickaxe blocks only");
        check(g.extraWool() == 1 && g.youngPerBreeding() == 2, "Shepherd's Charm: bonus wool and twins");
        check(g.snorkelBreathes(true, false) && !g.snorkelBreathes(true, true), "the snorkel works only within a block of the surface");
        cnt[20] = 0; g.refresh(inv, cnt);
        check(!g.lochLung, "an empty slot does not count");
    }

    static void currach() {
        Map<Long, Integer> b = new HashMap<>();
        MarshintineCurrach.Blocks w = (x, y, z) -> {
            if (y <= 63 && y >= 55 && x > -40 && x < 40 && z > -40 && z < 40) return (x >= 20) && y >= 60 ? 3 : 6;   // sea with a stone shore east of x=20
            if (y < 55) return 3;
            return b.getOrDefault(((long) x << 32) ^ (y << 16) ^ z, 0);
        };
        double[] spot = MarshintineCurrach.placeSpot(w, 0, 66, 0, 0, -0.6, -0.8, 6);
        check(spot != null && Math.abs(spot[1] - (64 - MarshintineCurrach.DRAFT)) < 1e-6, "a currach is placed on the water surface (Y 64) from the item");
        MarshintineCurrach.Boat boat = new MarshintineCurrach.Boat(0.5, 66, 0.5, 90f);
        for (int i = 0; i < 200; i++) MarshintineCurrach.tick(boat, w, 0, 0, 0.02);
        check(boat.inWater && Math.abs(boat.y - (64 - MarshintineCurrach.DRAFT)) < 0.08, "dropped above water it settles floating at the surface (" + String.format("%.2f", boat.y) + ")");
        double x0 = boat.x;
        for (int i = 0; i < 100; i++) MarshintineCurrach.tick(boat, w, 1, 0, 0.02);
        double speed = Math.hypot(boat.vx, boat.vz);
        check(boat.x > x0 + 2 && speed > 3, "W rows it forward along its heading (yaw 90 = +X) (" + String.format("%.1f b/s", speed) + ")");
        for (int i = 0; i < 100; i++) MarshintineCurrach.tick(boat, w, 0, 0, 0.02);
        double coast = Math.hypot(boat.vx, boat.vz);
        check(coast > 0.5 && coast < speed, "inertia: it glides and slows on its own (" + String.format("%.1f b/s", coast) + ")");
        float y0 = boat.yaw;
        for (int i = 0; i < 50; i++) MarshintineCurrach.tick(boat, w, 0, 1, 0.02);
        check(boat.yaw > y0 + 40, "D steers to starboard (" + (int) (boat.yaw - y0) + " deg in 1 s)");
        MarshintineCurrach.Boat ram = new MarshintineCurrach.Boat(15.5, 64 - MarshintineCurrach.DRAFT, 0.5, 90f);
        for (int i = 0; i < 400; i++) MarshintineCurrach.tick(ram, w, 1, 0, 0.02);
        check(ram.x < 20 - MarshintineCurrach.HALF_W + 0.01 && ram.x > 17.5, "it stops against the stone shore (x " + String.format("%.2f", ram.x) + ")");
        MarshintineCurrach c = new MarshintineCurrach(); c.boats.add(boat);
        check(c.aimed(boat.x - 3, boat.y + 0.4, boat.z, 1, 0, 0, 4) == boat && c.aimed(boat.x - 3, boat.y + 3, boat.z, 1, 0, 0, 4) == null, "the crosshair finds the boat it points at");
        check(!MarshintineCurrach.hit(boat) && !MarshintineCurrach.hit(boat) && MarshintineCurrach.hit(boat), "three hits break it");
        MarshintineCurrach.Boat land = new MarshintineCurrach.Boat(30.5, 70, 0.5, 0f);
        for (int i = 0; i < 300; i++) MarshintineCurrach.tick(land, w, 1, 0, 0.02);
        check(!land.inWater && Math.abs(land.y - 64) < 0.01 && Math.hypot(land.vx, land.vz) < 1.0, "on land it falls, rests and barely moves");
    }

    static void vents() throws Exception {
        MarshintineWorldgenSettings S = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"));
        MarshintineTerrainGen.active = S;
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 12345L);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int vents = 0, wrong = 0, sulfurVents = 0; Random r = new Random(4);
        for (int t = 0; t < 4000 && vents < 25; t++) {
            int x = r.nextInt(30000) - 15000, z = r.nextInt(30000) - 15000;
            MarshintineTerrainGen.column(12345L, x, z, S, ci);
            if (!MarshintineTerrainGen.isDeepSea(ci.biome)) continue;
            InfiniteChunkWorld.Chunk c = w.getOrCreateChunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = -95; y < 40; y++) {
                if ((c.get(lx, y, lz) & 0xFF) == 39 && c.get(lx, y + 1, lz) == 6) {
                    MarshintineTerrainGen.column(12345L, c.cx * 16 + lx, c.cz * 16 + lz, S, ci);
                    if (y - ci.surface < 1 || y - ci.surface > 3) continue;   // not a vent mouth
                    vents++;
                    if (ci.surface > MarshintineTerrainGen.VENT_TOP || ci.surface < MarshintineTerrainGen.VENT_BOTTOM) wrong++;
                    if ((c.get(lx, y - 1, lz) & 0xFF) == 96) sulfurVents++;
                }
            }
        }
        check(vents >= 5 && wrong == 0, "hydrothermal vents sit on deep floors between Y -40 and -85 (" + vents + " found, " + wrong + " outside)");
        check(sulfurVents > 0, "some are sulfur chimneys with a magma mouth (" + sulfurVents + ")");
    }

    static void elder() {
        check(MarshintinePassiveMobs.ELDER_COO == 3 && MarshintineMobTuning.maxHp(3) == 60 && MarshintineMobTuning.name(3).equals("ultra_elder_coo"), "Ultra Elder Coo: kind 3, 60 HP (from scripts/marshintine_mobs.rbis)");
        Random rng = new Random(9); int runes = 0, corundum = 0;
        for (int i = 0; i < 200; i++) for (int[] st : MarshintineLootEngine.roll("marshintine:mobs/ultra_elder_coo", rng, null)) {
            if (st[0] >= 198 && st[0] <= 201) runes += st[1];
            if (st[0] == 48) corundum += st[1];
        }
        check(runes == 200 && corundum >= 400, "its boss loot always holds one runestone and corundum (" + runes + " runes, " + corundum + " corundum in 200 kills)");
        MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(3, 0.5, 70, 0.5);
        m.hurtTimer = 0.35f;
        InfiniteChunkWorld w = null;
        check(m.kind == 3, "an Ultra Elder Coo can be created");
    }

    static void saves() throws Exception {
        Path dir = Files.createTempDirectory("v015world");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.spawnX = 1; w.spawnY = 70; w.spawnZ = 2; w.boats.add(new double[]{10.5, 63.82, -4.5, 45});
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World r = MarshintinePlayerData.readWorld(dir);
        check(r != null && r.boats.size() == 1 && r.boats.get(0)[0] == 10.5 && r.boats.get(0)[3] == 45, "currachs are saved in world.dat (BOAT tag)");
        MarshintinePlayerData.writeWorld(dir, new MarshintinePlayerData.World());
        r = MarshintinePlayerData.readWorld(dir);
        check(r != null && r.boats.isEmpty(), "a world.dat without boats still loads");
    }
}
