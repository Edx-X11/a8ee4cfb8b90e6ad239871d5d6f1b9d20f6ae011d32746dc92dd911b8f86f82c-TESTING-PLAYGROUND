package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** v0.1.71 "The Farm": farmland, crops, seasons, compost, bone meal, pumpkins and jack o'lanterns. */
public class V0171FarmTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final MarshintineStratosphere.Season SUMMER = MarshintineStratosphere.Season.SUMMER, WINTER = MarshintineStratosphere.Season.WINTER;

    static InfiniteChunkWorld w;
    static final int Y = 400;   // a test plot high in the open air
    static void load(int x, int z) { for (int dx = -32; dx <= 32; dx += 16) for (int dz = -32; dz <= 32; dz += 16) w.getBlock(x + dx, 70, z + dz); }
    static void plot(int x0, int z0) {   // a 7 x 7 grass plot on a stone slab, with open sky
        for (int x = x0 - 3; x <= x0 + 3; x++) for (int z = z0 - 3; z <= z0 + 3; z++) { w.setBlock(x, Y - 1, z, 3); w.setBlock(x, Y, z, 1); for (int y = Y + 1; y < Y + 6; y++) w.setBlock(x, y, z, 0); }
    }
    static int meta(int x, int y, int z) { return w.getMeta(x, y, z); }
    static int id(int x, int y, int z) { return w.getBlockIfLoaded(x, y, z) & 0xFF; }

    public static void main(String[] a) throws Exception {
        Random rng = new Random(7);
        // ---- items ----
        String[] names = {"PUMPKIN", "CARVED PUMPKIN", "JACK O'LANTERN", "PUMPKIN SEEDS", "PUMPKIN PIE", "BARLEY SEEDS", "NEEP", "TATTIE", "BAKED TATTIE", "CLAPSHOT", "BONE MEAL", "COMPOST"};
        boolean allNamed = true;
        for (int i = 0; i < names.length; i++) { var d = MarshintineItemRegistry.get(453 + i); if (d == null || !names[i].equals(d.displayName)) { allNamed = false; System.out.println("  item " + (453 + i) + " = " + (d == null ? null : d.displayName)); } }
        check(allNamed && MarshintineItemRegistry.LAST_EXTRA >= 464, "items 453..464 are registered in order");
        check(MarshintineFood.hunger(457) == 8 && MarshintineFood.hunger(462) == 10 && MarshintineFood.hunger(461) == 6 && MarshintineFood.isFood(459), "pie, clapshot, baked tattie and neeps are food");
        for (int i = 453; i <= 464; i++) if (MarshintineAtlasExt2.icon16(i) == null) { check(false, "icon for " + i); }
        check(true, "every new item has its own icon");

        w = new InfiniteChunkWorld(); w.init(null);
        int X = 0, Z = 0; load(X, Z); plot(X, Z);
        MarshintineFarm.reset();

        // ---- tilling ----
        check(!MarshintineFarm.till(w, X, Y, Z, 15), "a pickaxe doesn't till");
        check(MarshintineFarm.till(w, X, Y, Z, 106), "a wooden hoe tills grass");
        check(MarshintineFarm.isFarmland(id(X, Y, Z), meta(X, Y, Z)) && !MarshintineFarm.isWet(meta(X, Y, Z)), "it's dry farmland (no water near)");
        check(MarshintineStates114.cubeTile(2, meta(X, Y, Z), 0) != null && MarshintineStates114.cubeTile(2, meta(X, Y, Z), 2) == null, "farmland has its own top; its sides stay dirt");
        w.setBlock(X + 1, Y + 1, Z, 3);
        check(!MarshintineFarm.till(w, X + 1, Y, Z, 106), "no tilling under a block");
        w.setBlock(X + 1, Y + 1, Z, 0);
        w.setBlock(X + 3, Y, Z, MarshintineGameApp.WATER);   // a water channel
        check(MarshintineFarm.till(w, X - 1, Y, Z, 106) && MarshintineFarm.isWet(meta(X - 1, Y, Z)), "farmland four blocks from water is wet");

        // ---- planting and growing ----
        check(MarshintineFarm.plant(w, X, Y, Z, 15) < 0, "a pickaxe doesn't plant");
        check(MarshintineFarm.plant(w, X - 1, Y, Z, MarshintineFarm.BARLEY_SEEDS) == MarshintineFarm.BARLEY, "barley seeds plant barley");
        check(MarshintineFarm.isCrop(id(X - 1, Y + 1, Z), meta(X - 1, Y + 1, Z)) && MarshintineFarm.age(meta(X - 1, Y + 1, Z)) == 0, "a barley sprout, age 0");
        check(MarshintineStates114.spriteTile(9, meta(X - 1, Y + 1, Z)) != null, "it has a crop sprite");
        check(MarshintineFarm.plant(w, X - 1, Y, Z, MarshintineFarm.NEEP) < 0, "nothing plants on top of a crop");
        int ticks = 0;
        while (MarshintineFarm.age(meta(X - 1, Y + 1, Z)) < 7 && ticks < 20000) { MarshintineFarm.tick(w, 0.5f, X, Z, false, SUMMER, rng, null); ticks++; }
        double minutes = ticks * 0.5 / 60;
        check(MarshintineFarm.age(meta(X - 1, Y + 1, Z)) == 7 && minutes > 5 && minutes < 40, "wet barley ripens in summer sun in " + String.format("%.1f", minutes) + " minutes");
        check(MarshintineFarm.growthRate(0, true, false, false, WINTER) < MarshintineFarm.growthRate(0, true, false, false, SUMMER) * 0.5, "barley all but stops in winter");
        check(MarshintineFarm.growthRate(1, true, false, false, WINTER) > MarshintineFarm.growthRate(2, true, false, false, WINTER) * 2, "neeps are hardy, tatties aren't");
        check(MarshintineFarm.growthRate(2, true, true, false, SUMMER) > MarshintineFarm.growthRate(2, true, false, false, SUMMER) * 1.4 && MarshintineFarm.growthRate(2, false, false, false, SUMMER) < MarshintineFarm.growthRate(2, true, false, false, SUMMER), "rich soil grows faster, dry soil slower");

        // ---- darkness ----
        int DX = 20, DZ = 0; load(DX, DZ); plot(DX, DZ);
        MarshintineFarm.till(w, DX, Y, DZ, 106); MarshintineFarm.plant(w, DX, Y, DZ, MarshintineFarm.TATTIE);
        for (int x = DX - 3; x <= DX + 3; x++) for (int z = DZ - 3; z <= DZ + 3; z++) w.setBlock(x, Y + 4, z, 3);   // a roof
        for (int i = 0; i < 6000; i++) MarshintineFarm.tick(w, 0.5f, DX, DZ, false, SUMMER, rng, null);
        check(MarshintineFarm.age(meta(DX, Y + 1, DZ)) == 0, "no growth in the dark");
        w.setBlock(DX + 2, Y + 1, DZ, MarshintineGameApp.TORCH);
        for (int i = 0; i < 6000; i++) MarshintineFarm.tick(w, 0.5f, DX, DZ, false, SUMMER, rng, null);
        check(MarshintineFarm.age(meta(DX, Y + 1, DZ)) > 0, "a torch nearby lets it grow");
        w.setBlock(DX + 2, Y + 1, DZ, 0);
        w.setBlock(DX, Y + 4, DZ, MarshintineStates114.STONE_HOST, MarshintineNeroStone.S_NEROSTONE);
        check(MarshintineFarm.skyOpen(w, DX, Y + 1, DZ), "a NeroStone overhead counts as the sun");

        // ---- harvest ----
        List<int[]> ripe = MarshintineFarm.drops(MarshintineFarm.BARLEY, 7, false, SUMMER, rng);
        check(ripe.stream().anyMatch(s -> s[0] == 155 && s[1] == 1) && ripe.stream().anyMatch(s -> s[0] == MarshintineFarm.BARLEY_SEEDS), "ripe barley gives wheat and seeds");
        check(MarshintineFarm.drops(MarshintineFarm.BARLEY, 7, true, SUMMER, rng).stream().anyMatch(s -> s[0] == 155 && s[1] == 2), "rich soil gives one more");
        check(MarshintineFarm.drops(MarshintineFarm.NEEPS, 3, false, SUMMER, rng).get(0)[0] == MarshintineFarm.NEEP, "an unripe crop gives its seed back");
        int summerNeeps = 0, winterNeeps = 0; Random r1 = new Random(1), r2 = new Random(1);
        for (int i = 0; i < 200; i++) { summerNeeps += MarshintineFarm.drops(1, 7, false, SUMMER, r1).get(0)[1]; winterNeeps += MarshintineFarm.drops(1, 7, false, WINTER, r2).get(0)[1]; }
        check(winterNeeps == summerNeeps + 200, "neeps are frost-sweet: one more each in winter");
        List<int[]> picked = MarshintineFarm.handPick(w, X - 1, Y + 1, Z, rng, SUMMER);
        check(picked != null && picked.stream().anyMatch(s -> s[0] == 155) && MarshintineFarm.isCrop(id(X - 1, Y + 1, Z), meta(X - 1, Y + 1, Z)) && MarshintineFarm.age(meta(X - 1, Y + 1, Z)) == 0, "hand-picking a ripe crop leaves the plant to grow again");
        check(MarshintineFarm.handPick(w, X - 1, Y + 1, Z, rng, SUMMER) == null, "an unripe crop can't be picked");

        // ---- bone meal and compost ----
        check(MarshintineFarm.boneMeal(w, X - 1, Y + 1, Z, rng) && MarshintineFarm.age(meta(X - 1, Y + 1, Z)) >= 2, "bone meal pushes a crop on");
        check(MarshintineFarm.compost(w, X - 1, Y + 1, Z) && MarshintineFarm.isRich(meta(X - 1, Y, Z)) && MarshintineFarm.isWet(meta(X - 1, Y, Z)), "compost on a crop enriches the soil under it (and it stays wet)");
        check(!MarshintineFarm.compost(w, X - 1, Y, Z), "it can't be made richer twice");

        // ---- popping, trampling, drying ----
        List<int[]> popped = new ArrayList<>();
        MarshintineFarm.Dropper out = (x, y, z, item, c) -> popped.add(new int[]{item, c});
        w.setBlock(X - 1, Y, Z, 2, 0);   // the farmland is dug away to plain dirt
        MarshintineFarm.tick(w, 0.5f, X, Z, false, SUMMER, rng, out);
        check(id(X - 1, Y + 1, Z) == 0 && popped.size() == 1 && popped.get(0)[0] == MarshintineFarm.BARLEY_SEEDS, "a crop with no farmland pops off as its seed");
        MarshintineFarm.till(w, X - 2, Y, Z, 106); MarshintineFarm.plant(w, X - 2, Y, Z, MarshintineFarm.NEEP);
        check(!MarshintineFarm.trample(w, X - 2, Y, Z, 3, true, rng, out), "sneaking never tramples");
        check(!MarshintineFarm.trample(w, X - 2, Y, Z, 0.6, false, rng, out), "walking on it is fine");
        check(MarshintineFarm.trample(w, X - 2, Y, Z, 3, false, rng, out) && !MarshintineFarm.isFarmMeta(meta(X - 2, Y, Z)) && id(X - 2, Y + 1, Z) == 0, "landing hard tramples it back to dirt, and the crop pops");
        MarshintineFarm.till(w, X - 3, Y, Z - 3, 106);
        for (int i = 0; i < 4000 && MarshintineFarm.isFarmland(id(X - 3, Y, Z - 3), meta(X - 3, Y, Z - 3)); i++) MarshintineFarm.tick(w, 0.5f, X, Z, false, SUMMER, rng, null);
        check(!MarshintineFarm.isFarmMeta(meta(X - 3, Y, Z - 3)), "bare dry farmland goes back to dirt in time");
        MarshintineFarm.till(w, X + 1, Y, Z + 2, 106);
        for (int i = 0; i < 40; i++) MarshintineFarm.tick(w, 0.5f, X, Z, true, SUMMER, rng, null);
        check(MarshintineFarm.isWet(meta(X + 1, Y, Z + 2)), "rain wets farmland open to the sky");

        // ---- pumpkins ----
        int PX = 40, PZ = 0; load(PX, PZ); plot(PX, PZ);
        MarshintineFarm.till(w, PX, Y, PZ, 106); MarshintineFarm.plant(w, PX, Y, PZ, MarshintinePumpkins.PUMPKIN_SEEDS);
        w.setMeta(PX, Y + 1, PZ, MarshintineFarm.cropMeta(MarshintineFarm.PUMPKIN_STEM, 7));
        int found = 0;
        for (int i = 0; i < 4000 && found == 0; i++) { MarshintineFarm.tick(w, 0.5f, PX, PZ, false, SUMMER, rng, null); for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (MarshintinePumpkins.isPlainPumpkin(id(PX + s[0], Y + 1, PZ + s[1]), meta(PX + s[0], Y + 1, PZ + s[1]))) found++; }
        check(found == 1, "a ripe stem sets a pumpkin beside it");
        for (int i = 0; i < 2000; i++) MarshintineFarm.tick(w, 0.5f, PX, PZ, false, SUMMER, rng, null);
        int count = 0; for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (MarshintinePumpkins.isPlainPumpkin(id(PX + s[0], Y + 1, PZ + s[1]), meta(PX + s[0], Y + 1, PZ + s[1]))) count++;
        check(count == 1, "and only one at a time");
        check(MarshintinePumpkins.placeState(MarshintinePumpkins.S_CARVED, 0) == 55 && MarshintinePumpkins.placeState(MarshintinePumpkins.S_JACK, 90) == 60, "carved faces turn with the player");
        check(MarshintinePumpkins.faceDir(0) == 2 && MarshintineStates114.cubeTile(25, 55, 2)[0] == MarshintineAtlasExt.tile(MarshintinePumpkins.T_CARVED)[0] && MarshintineStates114.cubeTile(25, 55, 3)[0] == MarshintineAtlasExt.tile(MarshintinePumpkins.T_SIDE)[0], "the face is on one side only");
        check(MarshintinePumpkins.lightAs(60) == MarshintineGameApp.TORCH && MarshintinePumpkins.lightAs(55) == 0, "a jack o'lantern glows like a torch; a carved pumpkin doesn't");
        check(MarshintineStates114.dropFor(25, 54) == 453 && MarshintineStates114.dropFor(25, 57) == 454 && MarshintineStates114.dropFor(25, 61) == 455, "each breaks back into itself");
        check(MarshintineTools121.canHarvest(0, 25, 54) && MarshintinePumpkins.mineAs(25, 54) == MarshintineGameApp.PLANKS && MarshintinePumpkins.mineAs(25, 3) == 25, "pumpkins come away by hand and cut like wood");

        // ---- recipes and the kiln ----
        int[] g = new int[9];
        g[0] = 454; g[1] = 13; check(eq(BetaMenuSystemRecipe(g), 455, 1), "carved pumpkin + torch = jack o'lantern");
        g = new int[9]; g[4] = 453; check(eq(BetaMenuSystemRecipe(g), 456, 4), "a pumpkin = 4 seeds");
        g = new int[9]; g[0] = 453; g[1] = 145; g[2] = 154; check(eq(BetaMenuSystemRecipe(g), 457, 1), "pumpkin + sugar + egg = pumpkin pie");
        g = new int[9]; g[0] = 215; check(eq(BetaMenuSystemRecipe(g), 463, 3), "a bone = 3 bone meal");
        g = new int[9]; g[0] = 5; g[1] = 23; g[2] = 100; g[3] = 9; check(eq(BetaMenuSystemRecipe(g), 464, 1), "four plant scraps = compost");
        g = new int[9]; g[0] = 459; g[1] = 461; check(eq(BetaMenuSystemRecipe(g), 462, 1), "neep + baked tattie = clapshot");
        var sm = MarshintineSmeltingEngine.RECIPES.get(460);
        check(sm != null && sm.outputId == 461, "a tattie bakes into a baked tattie");

        // ---- textures ----
        int[] crop = MarshintineFarm.crop16(0, 3); int clear = 0, solid = 0; for (int p : crop) { if ((p >>> 24) == 0) clear++; else solid++; }
        check(clear > 60 && solid > 30, "crop sprites are cut-outs with plenty drawn");
        check(!java.util.Arrays.equals(MarshintinePumpkins.face16(true), MarshintinePumpkins.face16(false)) && !java.util.Arrays.equals(MarshintineFarm.farm16(true, false), MarshintineFarm.farm16(false, false)), "lit and wet look different");

        // ---- saved with the realm ----
        Path dir = Files.createTempDirectory("farm171");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World();
        wd.farm.addAll(MarshintineFarm.save()); wd.oldCrops.add("1,2,3,SUGARCANE,2,0.5"); wd.oldTilled.add("4,5,6");
        int before = MarshintineFarm.tracked();
        MarshintinePlayerData.writeWorld(dir, wd);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(dir);
        MarshintineFarm.reset(); MarshintineFarm.load(back.farm);
        check(before > 0 && MarshintineFarm.tracked() == before && back.oldCrops.size() == 1 && back.oldTilled.size() == 1, "farm positions and old crops survive a save (" + before + ")");
        MarshintineFarmingEngine.reset(); MarshintineFarmingEngine.loadCrops(back.oldCrops, back.oldTilled);
        check(MarshintineFarmingEngine.ACTIVE_CROPS.size() == 1 && MarshintineFarmingEngine.ACTIVE_CROPS.values().iterator().next().stage == 2, "old-style crops come back too (they were lost before)");

        // ---- the wild ----
        int pumpkins142 = wild(142), pumpkins141 = wild(141);
        check(pumpkins142 > 0 && pumpkins141 == 0, "wild pumpkins, neeps and tatties in new worlds only (" + pumpkins142 + " plants in 24 x 24 chunks)");

        System.out.println(fails == 0 ? "ALL " + n + " V0171 FARM CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }

    static int[] BetaMenuSystemRecipe(int[] g) {
        int[] r = MarshintinePumpkins.recipe(g, 3, 3);
        return r != null ? r : MarshintineFarm.recipe(g, 3, 3);
    }
    static boolean eq(int[] r, int id, int c) { return r != null && r[0] == id && r[1] == c; }

    static int wild(int version) {
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); st.genVersion = version;
        MarshintineTerrainGen.active = st;
        int count = 0;
        for (int cx = 0; cx < 24; cx++) for (int cz = 0; cz < 24; cz++) {
            var c = new InfiniteChunkWorld.Chunk(cx, cz);
            MarshintineTerrainGen.generate(c, 20261220L, null, st, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y < 200; y++) {
                int b = c.get(x, y, z) & 0xFF, m = c.meta(x, y, z);
                if (MarshintinePumpkins.isPlainPumpkin(b, m) || MarshintineFarm.isCrop(b, m)) count++;
            }
        }
        return count;
    }
}
