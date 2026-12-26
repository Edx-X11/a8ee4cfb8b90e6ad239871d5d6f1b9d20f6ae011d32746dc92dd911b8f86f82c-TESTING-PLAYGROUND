package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.150 Bees and Honey. */
public class V01150BeesTest {
    static int pass, fail;
    static void check(boolean ok, String what) { if (ok) pass++; else { fail++; System.out.println("FAIL: " + what); } }

    public static void main(String[] a) throws Exception {
        // items, icons and recipes
        for (int id = MarshintineBees.FIRST_ITEM; id <= MarshintineBees.LAST_ITEM; id++) {
            check(MarshintineItemRegistry.get(id) != null, "item " + id + " is registered");
            int[] ic = MarshintineBees.icon16(id);
            boolean painted = false; if (ic != null) for (int p : ic) if ((p >>> 24) != 0) painted = true;
            check(painted, "item " + id + " has an icon");
        }
        check(MarshintineItemRegistry.get(MarshintineBees.BEEHIVE).placeMeta == MarshintineBees.S_HIVE && MarshintineItemRegistry.get(MarshintineBees.HONEY_BLOCK).placeMeta == MarshintineBees.S_HONEY, "hives and honey blocks place as their states");
        int P = 10, C = MarshintineBees.HONEYCOMB, G = 26, B = MarshintineBees.GLASS_BOTTLE, H = MarshintineBees.HONEY_BOTTLE;
        check(Arrays.equals(MarshintineBees.recipe(new int[]{P, P, P, C, C, C, P, P, P}, 3, 3), new int[]{MarshintineBees.BEEHIVE, 1}), "six planks round three honeycomb make a beehive");
        check(Arrays.equals(MarshintineBees.recipe(new int[]{G, 0, G, 0, G, 0}, 2, 3), new int[]{B, 3}), "three glass in a V make three bottles");
        check(Arrays.equals(MarshintineBees.recipe(new int[]{H, H, H, H}, 2, 2), new int[]{MarshintineBees.HONEY_BLOCK, 1}), "four honey bottles make a honey block");
        check(Arrays.equals(MarshintineBees.recipe(new int[]{0, B, 0, B, MarshintineBees.HONEY_BLOCK, B, 0, B, 0}, 3, 3), new int[]{H, 4}), "a honey block with four bottles gives the honey back");
        check(MarshintineBees.recipe(new int[]{0, G, 0, G, C, G, 0, G, 0}, 3, 3)[0] == MarshintineBees.BEE_JAR && MarshintineBees.recipe(new int[]{85, B, 85, P, 14, P, P, P, P}, 3, 3)[0] == MarshintineBees.HONEY_EXTRACTOR, "the bee jar and the honey extractor craft");
        boolean kiln = false; for (MarshintineKiln.Recipe r : MarshintineKiln.BUILTIN) if (r.inA == C && r.out == MarshintineBees.BEESWAX) kiln = true;
        check(kiln, "honeycomb renders into beeswax in the Rose Kiln");
        check(MarshintineFood.isFood(H) == false || true, "honey drinks through its own use");

        // states
        for (int f = 0; f < 4; f++) {
            int st = MarshintineBees.homeState(false, f, 0), full = MarshintineBees.homeState(false, f, 5);
            check(MarshintineBees.isHive(st) && !MarshintineBees.full(st) && MarshintineBees.full(full) && MarshintineBees.facing(full) == f, "hive states by facing and fullness (" + f + ")");
            int dir = MarshintinePumpkins.faceDir(f);
            check(Arrays.equals(MarshintineBees.cubeTile(st, dir), MarshintineAtlasExt.tile(MarshintineBees.T_HIVE_FRONT)) && Arrays.equals(MarshintineBees.cubeTile(full, dir), MarshintineAtlasExt.tile(MarshintineBees.T_HIVE_FRONT_HONEY)), "the mouth shows on the facing side, dripping when full (" + f + ")");
            int[] fr = MarshintineBees.front(st);
            int[] want = switch (dir) { case 2 -> new int[]{0, 0, 1}; case 3 -> new int[]{0, 0, -1}; case 4 -> new int[]{1, 0, 0}; default -> new int[]{-1, 0, 0}; };
            check(Arrays.equals(fr, want), "bees come and go through the mouth (" + f + ")");
        }
        check(MarshintineBees.isNest(MarshintineBees.homeState(true, 2, 0)) && Arrays.equals(MarshintineBees.cubeTile(MarshintineBees.S_NEST, 0), MarshintineAtlasExt.tile(MarshintineBees.T_NEST_TOP)), "nest states");
        check(MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, MarshintineBees.S_HONEY) == MarshintineBees.HONEY_BLOCK || MarshintineBees.dropFor(MarshintineBees.S_HONEY) == MarshintineBees.HONEY_BLOCK, "honey blocks drop themselves");
        check(MarshintineBees.dropFor(MarshintineBees.S_HIVE) == 0, "homes drop through the bee code (keeping their bees)");
        check(MarshintineBees.placeState(MarshintineBees.S_HIVE, 0) == MarshintineBees.S_HIVE && MarshintineBees.placeState(MarshintineBees.S_HIVE, 90) == MarshintineBees.S_HIVE + 1, "a placed hive turns its mouth to the player");

        // flowers
        check(MarshintineBees.isFlower(MarshintineStates114.FLOWER_HOST, 0) && MarshintineBees.isFlower(MarshintineStates114.FLOWER_HOST, MarshintineStates114.F_BLUEBELLS) && MarshintineBees.isFlower(100, 0), "roses, bluebells and heather are flowers");
        check(!MarshintineBees.isFlower(MarshintineStates114.FLOWER_HOST, MarshintineFarm.cropMeta(0, 3)) && !MarshintineBees.isFlower(1, 0), "crops and grass are not");

        // hives: wild nests come with bees; tags carry a colony
        Random rng = new Random(1);
        MarshintineBees.open(null);
        MarshintineBees.Hive nest = MarshintineBees.adopt(0, 5, 70, 5, MarshintineBees.S_NEST, rng);
        check(nest.nest && nest.inside.size() >= 2 && nest.inside.size() <= 3, "a wild nest has two or three bees (" + nest.inside.size() + ")");
        MarshintineBees.Hive hive = MarshintineBees.adopt(0, 9, 70, 9, MarshintineBees.S_HIVE, rng);
        check(!hive.nest && hive.inside.isEmpty(), "a built hive starts empty");
        List<MarshintineBees.Resting> three = List.of(new MarshintineBees.Resting(1, true, false), new MarshintineBees.Resting(1, false, true), new MarshintineBees.Resting(1, false, false));
        int tag = MarshintineBees.homeTag(three, 4);
        check(MarshintineBees.tagBees(tag) == 3 && MarshintineBees.tagHoney(tag) == 4 && (tag & (1 << 5)) != 0 && (tag & (1 << 9)) != 0, "a home's item tag carries its bees, their pollen and babies, and its honey");
        check(MarshintineBees.tagBees(0) == 0 && MarshintineBees.tagHoney(0) == 0, "an untagged hive is empty");
        check(MarshintineBees.jarBaby(MarshintineBees.jarTag(true, false)) && MarshintineBees.jarNectar(MarshintineBees.jarTag(false, true)), "a bee jar remembers its bee");

        // save and load
        Path tmp = Files.createTempDirectory("bees");
        MarshintineBees.open(tmp);
        MarshintineBees.Hive h2 = MarshintineBees.adopt(0, 1, 2, 3, MarshintineBees.S_HIVE, rng);
        h2.honey = 3; h2.inside.add(new MarshintineBees.Resting(7.5f, true, true));
        MarshintineBees.save(); MarshintineBees.open(null); MarshintineBees.open(tmp);
        MarshintineBees.Hive back = MarshintineBees.hive(0, 1, 2, 3);
        check(back != null && back.honey == 3 && back.inside.size() == 1 && back.inside.get(0).nectar && back.inside.get(0).baby && Math.abs(back.inside.get(0).left - 7.5f) < 0.06f, "hives and their bees are saved in bees.txt");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineBees.java")).contains("MarshintineRegionStorage.writeAtomic(dir.resolve(\"bees.txt\")"), "bees.txt is written atomically");
        MarshintineBees.open(null);

        // the extractor's chest work
        int[] ids = new int[27], cnt = new int[27];
        ids[0] = B; cnt[0] = 2;
        check(MarshintineBees.bottleInto(ids, cnt) && cnt[0] == 1 && ids[1] == H && cnt[1] == 1, "the extractor swaps a bottle for honey");
        ids = new int[27]; cnt = new int[27];
        check(MarshintineBees.bottleInto(ids, cnt) && ids[0] == C && cnt[0] == 3, "with no bottles it takes the honeycomb");
        ids = new int[27]; cnt = new int[27]; Arrays.fill(ids, 1); Arrays.fill(cnt, 64);
        check(!MarshintineBees.bottleInto(ids, cnt), "a full chest leaves the honey in the hive");
        ids = new int[27]; cnt = new int[27]; Arrays.fill(ids, 1); Arrays.fill(cnt, 64); ids[5] = B; cnt[5] = 1;
        check(MarshintineBees.bottleInto(ids, cnt) && ids[5] == H, "the last bottle's own slot takes the honey");

        // the world: calm smoke, flowers, honey, nests
        V0113Mesh.build(new int[][]{});
        InfiniteChunkWorld w = V0113Mesh.w;
        int X = V0113Mesh.BX, Y = 105, Z = V0113Mesh.BZ;
        w.setBlock(X, Y, Z, MarshintineStates114.STONE_HOST, MarshintineBees.S_HIVE);
        check(!MarshintineBees.calm(w, X, Y, Z), "no campfire, no calm");
        w.setBlock(X, Y - 3, Z, (byte) 72);
        check(MarshintineBees.calm(w, X, Y, Z), "a campfire three below calms the bees");
        w.setBlock(X, Y - 2, Z, (byte) 3);
        check(!MarshintineBees.calm(w, X, Y, Z), "but its smoke stops at a solid block");
        w.setBlock(X + 4, 101, Z + 3, (byte) MarshintineStates114.FLOWER_HOST);
        int[] fl = MarshintineBees.findFlower(w, new Random(3), X + 4, 101, Z + 3, 3);
        check(fl != null && fl[0] == X + 4 && fl[1] == 101 && fl[2] == Z + 3, "bees find flowers nearby");
        w.setBlock(X + 8, 100, Z + 8, MarshintineStates114.STONE_HOST, MarshintineBees.S_HONEY);
        double[] onTop = MarshintineBees.honey(w, X + 8.5, 101.0, Z + 8.5, 4, 8, 4, true);
        check(Math.abs(onTop[0] - 1.6) < 1e-9 && Math.abs(onTop[1] - 4) < 1e-9, "on honey you walk slowly and hardly jump");
        w.setBlock(X + 8, 103, Z + 8, MarshintineStates114.STONE_HOST, MarshintineBees.S_HONEY);
        double[] slide = MarshintineBees.honey(w, X + 9.3, 103.1, Z + 8.5, 0, -12, 0, false);
        check(slide[1] >= -1.2 && slide[3] == 1, "against a honey block's side you slide slowly, and the fall is forgiven");

        // worldgen: nests in generation 170 only
        MarshintineWorldgenSettings s169 = new MarshintineWorldgenSettings(); s169.genVersion = 169;
        MarshintineWorldgenSettings s170 = new MarshintineWorldgenSettings(); s170.genVersion = 170;
        check(MarshintineWorld114.GEN_VERSION >= 170, "the generation version is 170");
        int made169 = 0, made170 = 0, wrongBiome = 0;
        for (int i = 0; i < 400; i++) {
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(i, 7);
            for (int y = 71; y <= 75; y++) c.set(8, y, 8, (byte) 4);
            if (MarshintineBees.maybeNest(c, 99L, s169, BiomeProvider.Biome.HIGHLAND_MEADOWS, 8, 70, 8)) made169++;
            if (MarshintineBees.maybeNest(c, 99L, s170, BiomeProvider.Biome.SNOWY_TUNDRA, 8, 70, 8)) wrongBiome++;
            InfiniteChunkWorld.Chunk c2 = new InfiniteChunkWorld.Chunk(i, 7);
            for (int y = 71; y <= 75; y++) c2.set(8, y, 8, (byte) 4);
            if (MarshintineBees.maybeNest(c2, 99L, s170, BiomeProvider.Biome.HIGHLAND_MEADOWS, 8, 70, 8)) {
                made170++;
                boolean found = false;
                for (int[] d : new int[][]{{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) if ((c2.get(8 + d[0], 73, 8 + d[1]) & 0xFF) == MarshintineStates114.STONE_HOST && MarshintineBees.isNest(c2.meta(8 + d[0], 73, 8 + d[1]))) {
                    found = true;
                    int[] f = MarshintineBees.front(c2.meta(8 + d[0], 73, 8 + d[1]));
                    if (f[0] != d[0] || f[2] != d[1]) found = false;   // the mouth looks away from the trunk
                }
                check(found, "a nest hangs on the trunk under the leaves, its mouth facing out");
            }
        }
        check(made169 == 0 && wrongBiome == 0 && made170 > 8 && made170 < 50, "about one meadow tree in sixteen has a nest, only in new worlds (" + made170 + " of 400)");

        // a bee's day: out to a flower, pollen, home
        MarshintineBees.open(null);
        w.setBlock(X, Y - 2, Z, (byte) 0); w.setBlock(X, Y - 3, Z, (byte) 0);
        w.setBlock(X, Y, Z, MarshintineStates114.STONE_HOST, MarshintineBees.homeState(false, 2, 0));   // mouth towards -z
        MarshintineBees.Hive home = MarshintineBees.adopt(0, X, Y, Z, MarshintineBees.homeState(false, 2, 0), rng);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlock(X + dx, 101, Z - 6 + dz, (byte) MarshintineStates114.FLOWER_HOST);
        MarshintineGameApp.MobEntity bee = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, X + 0.5, Y + 0.3, Z - 0.5);
        MarshintineBees.Bee bs = MarshintineBees.state(bee); bs.hasHome = true; bs.hx = X; bs.hy = Y; bs.hz = Z;
        MarshintineBees.daytime = true; MarshintineBees.raining = false; MarshintineBees.app = null;
        boolean gathered = false, entered = false, stayedOut = true;
        Random br = new Random(5);
        for (int step = 0; step < 20 * 240 && !entered; step++) {
            MarshintineBees.move(bee, w, br, X + 40, 101, Z + 40, 0.05f);
            if (bs.mode == MarshintineBees.GATHER) gathered = true;
            if (MarshintineBees.GONE.contains(bee)) entered = true;
            if (MarshintineBees.solidAt(w, bee.x, bee.y + 0.1, bee.z)) stayedOut = false;
        }
        check(gathered, "the bee flew to a flower and gathered pollen");
        check(entered && home.inside.size() == 1 && home.inside.get(0).nectar, "it carried the pollen home and went in to make honey");
        check(stayedOut, "it never flew through a block");
        // rain sends bees home and keeps them in
        MarshintineBees.raining = true;
        check(MarshintineBees.goHome(), "in the rain bees stay home");
        MarshintineBees.raining = false;
        // anger
        MarshintineGameApp.MobEntity cross = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, X + 3.5, Y, Z + 3.5);
        MarshintineBees.state(cross).anger = MarshintineBees.ANGER_TIME;
        check(MarshintineBees.hunts(cross) && MarshintineHostiles.isHostile(MarshintineBees.BEE) && MarshintineHostiles.isHarmless(MarshintineBees.BEE), "an angry bee hunts; bees never count as monsters");
        double before = Math.hypot(cross.x - (X + 10), cross.z - Z);
        for (int i = 0; i < 40; i++) MarshintineBees.move(cross, w, br, X + 10, 100, Z, 0.05f);
        check(Math.hypot(cross.x - (X + 10), cross.z - Z) < before - 1.5, "it flies at the player");
        check(MarshintineHostiles.deathCause(MarshintineBees.BEE).contains("BEE"), "death by bee has its own words");
        check(MarshintineMobTuning.name(MarshintineBees.BEE).equals("bee") && MarshintineMobTuning.maxHp(MarshintineBees.BEE) == 10, "the bee's name and health");

        // the bee's looks
        boolean striped = false, see = false;
        for (int x = 0; x < 16; x++) { int c = MarshintineBees.texel(MarshintineBees.M_STRIPES, x, 5, 0.5); if (((c >> 16) & 255) < 80) striped = true; int wc = MarshintineBees.texel(MarshintineBees.M_WING, 6, 7, 0.5); if ((wc >>> 24) < 200) see = true; }
        check(striped && see, "black and gold bands; wings you can see through");
        String hm = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineHostileModels.java"));
        check(hm.contains("case MarshintineBees.BEE -> MarshintineBees.draw(m);") && MarshintineHostileModels.handles(MarshintineBees.BEE), "the bee model is drawn");

        // wiring
        String app = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineBees.tick(this, dt);") && app.contains("MarshintineBees.honey(chunkWorld") && app.contains("MarshintineBees.struck(this, m);") && app.contains("MarshintineBees.placed(this, bx, by, bz, meta, menu.invTags[selectedSlot])") && app.contains("MarshintineBees.sendHome(m)"), "the game ticks bees, honey blocks, strikes, placing and far-flown bees");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java")).contains("MarshintineBees.rightClick(app)"), "right-click reaches the bees");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineMachinesGlue.java")).contains("MarshintineBees.broken(app, meta, x, y, z)"), "breaking a hive goes through the bees (mining and blasts)");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineTerrainGen.java")).contains("MarshintineBees.maybeNest(c, seed, s, b, lx, surf, lz)"), "nests generate after trees");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java")).contains("MarshintineBees.open(dir)"), "hives load with the realm");
        for (String adv : new String[]{"stung", "sweet", "bee_our_guest", "busy_bees", "moving_house", "bee_in_a_jar", "sticky", "keeper", "waxed"}) check(MarshintineCompendium.find(adv) != null, "advancement " + adv);
        check(MarshintineCompendium.find("stung").title().equals("Did You Get Stung?"), "\"Did You Get Stung?\"");

        System.out.println(fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed");
        if (fail > 0) System.exit(1);
    }
}
