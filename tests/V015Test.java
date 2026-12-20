package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Alpha v0.1.5 Phase A checks: hunger, food data, player.dat, swimming, ladders, walls/fences, suffocation, icons, frost ice, ruin grid. */
public class V015Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final Path ATLAS = Paths.get(TestPaths.p("/home/claude/work/atlas"));

    public static void main(String[] a) throws Exception {
        version();
        hunger();
        food();
        playerDat();
        swimming();
        ladders();
        walls();
        suffocation();
        icons();
        frostAndLadderTiles();
        ruinGrid();
        System.out.println(fails == 0 ? "ALL V015 PHASE A CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void version() throws Exception {
        check(Integer.parseInt(MarshintineVersion.NUMBER.split("\\.")[2]) >= 5 || !MarshintineVersion.NUMBER.startsWith("0.1."), "single version source is 0.1.5 or later");
        check(Files.readString(ROOT.resolve("build.gradle")).contains("version = '" + MarshintineVersion.NUMBER + "'"), "build.gradle version matches the version source");
        check(MarshintineItemRegistry.MAX_ID >= 193 && MarshintineItemRegistry.get(193).key.equals("fried_egg"), "item ids append-only up to 193 (fried egg)");
        check(MarshintinePlayerData.VERSION == 3, "save format version stays 3 (v0.1.4 worlds still open)");
    }

    static void hunger() {
        MarshintineHunger h = new MarshintineHunger();
        check(h.hunger == 20 && h.saturation == 5f && h.exhaustion == 0f, "fresh hunger: 20 / saturation 5 / exhaustion 0");
        h.addExhaustion(4.5f); h.tick(0.01f, 20, 20, MarshintineHunger.NORMAL);
        check(h.saturation == 4f && h.hunger == 20 && Math.abs(h.exhaustion - 0.5f) < 1e-4, "exhaustion 4 drains saturation first (carry 0.5)");
        h.saturation = 0f; h.addExhaustion(8f); h.tick(0.01f, 20, 20, MarshintineHunger.NORMAL);
        check(h.hunger == 18, "with saturation empty, each 4 exhaustion drains 1 hunger (" + h.hunger + ")");
        // fast regen: full hunger + saturation -> +1 every 0.5 s
        h.reset(); h.saturation = 20f;
        int healed = 0; for (int i = 0; i < 100; i++) healed += h.tick(0.01f, 10, 20, MarshintineHunger.NORMAL);
        check(healed == 2, "hunger 20 with saturation heals 1 HP per 0.5 s (" + healed + " in 1 s)");
        check(h.exhaustion > 0f || h.saturation < 20f, "regeneration costs exhaustion");
        // slow regen at 18
        h.reset(); h.hunger = 20; h.saturation = 0f;
        healed = 0; for (int i = 0; i < 800; i++) healed += h.tick(0.01f, 10, 20, MarshintineHunger.NORMAL);
        check(healed == 2, "hunger 18+ with no saturation heals 1 HP per 4 s (" + healed + " in 8 s, hunger now " + h.hunger + ")");
        h.reset(); h.hunger = 17; h.saturation = 0f;
        healed = 0; for (int i = 0; i < 800; i++) healed += h.tick(0.01f, 10, 20, MarshintineHunger.NORMAL);
        check(healed == 0, "hunger 17 does not regenerate");
        MarshintineHunger h6 = new MarshintineHunger(); h6.hunger = 6; MarshintineHunger h7 = new MarshintineHunger(); h7.hunger = 7;
        check(!h6.canSprint() && h7.canSprint(), "hunger 6 or less blocks sprinting");
        // starvation floors
        int[][] cases = {{MarshintineHunger.EASY, 10}, {MarshintineHunger.NORMAL, 1}, {MarshintineHunger.HARD, 0}};
        for (int[] c : cases) {
            MarshintineHunger s = new MarshintineHunger(); s.hunger = 0; s.saturation = 0;
            int hp = 20;
            for (int i = 0; i < 100000 && hp > 0; i++) { hp += s.tick(0.05f, hp, 20, c[0]); if (i > 20000) break; }
            check(hp == c[1], "starving on " + GameOptions.DIFFICULTY_NAMES[c[0]] + " stops at " + c[1] + " HP (" + hp + ")");
        }
        MarshintineHunger st = new MarshintineHunger(); st.hunger = 0; st.saturation = 0;
        int dmg = 0; for (int i = 0; i < 800; i++) dmg -= st.tick(0.01f, 20, 20, MarshintineHunger.HARD);
        check(dmg == 2, "starvation deals 1 HP per 4 s (" + dmg + " in 8 s)");
        MarshintineHunger pe = new MarshintineHunger(); pe.hunger = 3; pe.saturation = 0; pe.addExhaustion(30);
        for (int i = 0; i < 1000; i++) pe.tick(0.01f, 20, 20, MarshintineHunger.PEACEFUL);
        check(pe.hunger == 20 && pe.exhaustion == 0f, "peaceful refills hunger and ignores exhaustion");
        MarshintineHunger e = new MarshintineHunger(); e.hunger = 10; e.saturation = 0f;
        e.eat(8, 0.8f);
        check(e.hunger == 18 && Math.abs(e.saturation - 12.8f) < 1e-4, "eating roast beef: +8 hunger, +12.8 saturation");
        e.eat(8, 0.8f);
        check(e.hunger == 20 && e.saturation == 20f, "hunger and saturation cap at 20 (saturation never above hunger)");
        MarshintineHunger j = new MarshintineHunger(); j.saturation = 0f;
        check(j.jitters() && !new MarshintineHunger().jitters(), "drumsticks shake when saturation is empty");
    }

    static void food() throws Exception {
        MarshintineScripting.loadAll(ROOT);
        check(MarshintineFood.hunger(189) == 8 && Math.abs(MarshintineFood.saturation(189) - 0.8f) < 1e-4, "roast beef food value comes from marshintine_items.rbis (8, 0.8)");
        check(MarshintineFood.hunger(147) == 5 && MarshintineFood.hunger(187) == 6 && MarshintineFood.hunger(193) == 4 && MarshintineFood.hunger(102) == 2,
                "barley bread 5, porridge 6, fried egg 4, wild berries 2");
        check(!MarshintineFood.isFood(12) && !MarshintineFood.isFood(155), "sticks and wheat are not food");
        String items = Files.readString(ROOT.resolve("data/marshintine_items.rbis"));
        check(items.contains("key: \"roast_mutton\"") && items.contains("saturation: 0.8") && items.contains("name: \"BARLEY BREAD\""), "items.rbis lists the v0.1.5 foods with saturation");
        // a data change applies on reload
        Path tmp = Files.createTempDirectory("v015food");
        copyTree(ROOT.resolve("data"), tmp.resolve("data")); copyTree(ROOT.resolve("scripts"), tmp.resolve("scripts"));
        Path it = tmp.resolve("data/marshintine_items.rbis");
        Files.writeString(it, Files.readString(it).replace("key: \"fried_egg\", name: \"FRIED EGG\", icon: [1, 12], stack: 64, category: :food, food: 4", "key: \"fried_egg\", name: \"FRIED EGG\", icon: [1, 12], stack: 64, category: :food, food: 7"));
        MarshintineScripting.loadAll(tmp);
        check(MarshintineFood.hunger(193) == 7, "editing food: in items.rbis changes the hunger value (" + MarshintineFood.hunger(193) + ")");
        MarshintineScripting.loadAll(ROOT);
        check(MarshintineFood.hunger(193) == 4, "reloading the original data restores it");
        MarshintineRbisHost.loadState(null);
        for (int i = 0; i < 10; i++) MarshintineScripting.fire("food_eaten", new LinkedHashMap<>(Map.of("item", 189, "key", "roast_beef", "hunger", 18, "saturation", 4.0)));
        MarshintineScripting.fire("food_eaten", new LinkedHashMap<>(Map.of("item", 24, "key", "highland_apple", "hunger", 18, "saturation", 4.0)));
        check(MarshintineRbisHost.questDone("marshintine:hearty_highlander"), "on event(:food_eaten) moves the Hearty Highlander quest (10 cooked meals)");
        int k = 0;
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v015menu"));
        for (int[] c : new int[][]{{182, 188}, {183, 189}, {190, 191}, {46, 192}, {154, 193}}) {
            Arrays.fill(m.kilnSlots, 0); Arrays.fill(m.kilnCounts, 0);
            m.kilnSlots[0] = c[0]; m.kilnCounts[0] = 1; m.kilnSlots[1] = 27; m.kilnCounts[1] = 4;
            for (int i = 0; i < 400; i++) m.tickKiln(0.02f);
            if (m.kilnSlots[2] == c[1]) k++;
            else System.out.println("  kiln " + c[0] + " -> " + m.kilnSlots[2]);
        }
        check(k == 5, "rose kiln roasts mutton, beef, poultry, trout and eggs into the v0.1.5 foods (" + k + "/5)");
    }

    static void copyTree(Path from, Path to) throws Exception {
        try (var s = Files.walk(from)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path d = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(d); else Files.copy(p, d, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    static void playerDat() throws Exception {
        Path dir = Files.createTempDirectory("v015player");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.x = 1; p.y = 70; p.z = 2; p.health = 14; p.hunger = 13; p.saturation = 3.5f; p.exhaustion = 2.25f;
        p.invIds[0] = 189; p.invCounts[0] = 5;
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player r = MarshintinePlayerData.readPlayer(dir);
        check(r != null && r.hunger == 13 && r.saturation == 3.5f && r.exhaustion == 2.25f && r.invIds[0] == 189, "player.dat round-trips hunger, saturation and exhaustion");
        MarshintinePlayerData.Player old = new MarshintinePlayerData.Player();
        old.x = 1; old.y = 70; old.z = 2; old.health = 20; old.hunger = 20;   // saturation NaN = written like v0.1.4
        MarshintinePlayerData.writePlayer(dir, old);
        r = MarshintinePlayerData.readPlayer(dir);
        check(r != null && r.hunger == 20 && Float.isNaN(r.saturation), "a v0.1.4 player.dat (no HUNG tag) still loads");
    }

    static void swimming() {
        double vy = -10;   // diving in fast
        for (int i = 0; i < 600; i++) vy = MarshintineSurvival.swimVy(vy, false, 1 / 60.0);
        check(vy < -1.5 && vy > -2.1, "sinking settles at about 1.8 b/s (" + String.format("%.2f", vy) + ")");
        double up = 0; for (int i = 0; i < 600; i++) up = MarshintineSurvival.swimVy(up, true, 1 / 60.0);
        check(up > 1.5 && up < 2.1, "holding Space swims up at about 1.8 b/s (" + String.format("%.2f", up) + ")");
        double a = -5; for (int i = 0; i < 30; i++) a = MarshintineSurvival.swimVy(a, false, 1 / 60.0);
        double b = -5; for (int i = 0; i < 60; i++) b = MarshintineSurvival.swimVy(b, false, 1 / 120.0);
        check(Math.abs(a - b) < 0.05, "swim physics are frame-rate independent");
        check(MarshintineSurvival.BREACH_HOP_VY * MarshintineSurvival.BREACH_HOP_VY / (2 * 28.0) > 0.8, "the breach hop lifts a swimmer onto a one-block shore");
    }

    static void ladders() {
        check(!MarshintineBlockProps.hasCollision(21) && !MarshintineBlockProps.hasCollision(70), "both ladders are passable");
        check(!MarshintineMeshBuilder.isCutOccluder((byte) 21) && !MarshintineBlockProps.isFullCube(21), "wooden ladder no longer renders as an occluding cube (x-ray fix)");
        check(MarshintineAtlasMap.builtinTile(21, 0)[0] == 9 && MarshintineAtlasMap.builtinTile(21, 0)[1] == 14, "ladders use the wooden rung tile (9,14)");
        check(MarshintineSurvival.ladderVy(-5, true, false) == MarshintineSurvival.LADDER_CLIMB, "Forward / Jump on a ladder climbs");
        check(MarshintineSurvival.ladderVy(-5, false, true) == MarshintineSurvival.LADDER_SNEAK, "sneaking on a ladder slides down slowly");
        check(MarshintineSurvival.ladderVy(-10, false, false) == MarshintineSurvival.LADDER_MAX_FALL, "falling down a ladder is capped");
        Map<Long, Integer> blocks = new HashMap<>();
        MarshintineConnectShapes.Lookup l = (x, y, z) -> blocks.getOrDefault(((long) x << 40) ^ ((long) y << 20) ^ z, 0);
        blocks.put(((long) 1 << 40) ^ 0, 3);   // stone to the east of (0,0,0)
        int f = MarshintineConnectShapes.ladderFacing(l, 0, 0, 0);
        float[][] q = MarshintineConnectShapes.ladderQuad(f);
        boolean flush = true; for (float[] v : q) flush &= Math.abs(v[0] - 0.95f) < 1e-5;
        check(f == 3 && flush, "a ladder hangs as one quad 0.05 off the wall that holds it");
    }

    static void walls() {
        Map<Long, Integer> blocks = new HashMap<>();
        MarshintineConnectShapes.Lookup l = (x, y, z) -> blocks.getOrDefault(key(x, y, z), 0);
        // straight wall run along X: (0..2, 0, 0)
        for (int x = 0; x < 3; x++) blocks.put(key(x, 0, 0), 66);
        List<float[]> mid = MarshintineConnectShapes.boxes(66, l, 1, 0, 0);
        check(mid.size() == 1 && mid.get(0)[0] == 0f && mid.get(0)[3] == 1f && mid.get(0)[2] == 0.3125f && mid.get(0)[5] == 0.6875f && mid.get(0)[4] == 0.8125f,
                "a straight wall run is one 0.3125..0.6875 x 0.8125 arm (no post)");
        List<float[]> end = MarshintineConnectShapes.boxes(66, l, 0, 0, 0);
        check(end.size() == 2 && end.get(0)[4] == 1f && end.get(0)[0] == 0.25f, "a wall end keeps its tall 8x16x8 post plus one arm");
        blocks.put(key(1, 0, 1), 66);   // T junction
        check(MarshintineConnectShapes.boxes(66, l, 1, 0, 0).size() == 4, "a wall junction gets a post and three arms");
        blocks.remove(key(1, 0, 1));
        blocks.put(key(1, 1, 0), 82);   // lantern on top
        check(MarshintineConnectShapes.boxes(66, l, 1, 0, 0).get(0)[4] == 1f, "a lantern on a straight wall raises its post");
        blocks.remove(key(1, 1, 0));
        // fence next to stone, a gate, a flower and air
        blocks.clear();
        blocks.put(key(0, 0, 0), 67); blocks.put(key(0, 0, -1), 3); blocks.put(key(0, 0, 1), 68); blocks.put(key(-1, 0, 0), 9);
        int arms = MarshintineConnectShapes.arms(l, 0, 0, 0);
        check(arms == 0b0011, "fences connect to full solid blocks and gates, not flowers or air (arms " + Integer.toBinaryString(arms) + ")");
        blocks.put(key(0, 0, 0), 174);   // waterlogged fence
        check(MarshintineConnectShapes.isShaped(174) && MarshintineConnectShapes.arms(l, 0, 0, 0) == 0b0011, "waterlogged fences connect the same way");
        check(MarshintineConnectShapes.isShaped(22) && MarshintineConnectShapes.isShaped(181), "the old timber fence (22) and waterlogged wall (181) are shaped too");
        List<float[]> col = MarshintineConnectShapes.collisionBoxes(67, l, 0, 0, 0);
        boolean tall = true; for (float[] b : col) tall &= b[4] == 1.5f;
        check(col.size() == 3 && tall, "fence collision: post and arms 1.5 tall (cannot be jumped)");
        // player box beside a lone fence post fits through the gap; inside an arm it does not
        blocks.clear(); blocks.put(key(0, 0, 0), 67);
        check(!MarshintineConnectShapes.boxHits(67, l, 0, 0, 0, 0.66, 0.0, 0.2, 1.26, 1.8, 0.8), "a player can stand right beside a lone post");
        blocks.put(key(1, 0, 0), 67);
        check(MarshintineConnectShapes.boxHits(67, l, 0, 0, 0, 0.66, 0.0, 0.2, 1.26, 1.8, 0.8), "...but not where the arm toward the next fence runs");
        check(MarshintineConnectShapes.boxHits(67, l, 0, 0, 0, 0.2, 1.2, 0.2, 0.8, 3.0, 0.8) && !MarshintineConnectShapes.boxHits(67, l, 0, 0, 0, 0.2, 1.51, 0.2, 0.8, 3.0, 0.8),
                "a fence holds a player up at 1.5");
    }

    static long key(int x, int y, int z) { return ((long) x << 40) ^ ((long) (y & 0xFFFFF) << 20) ^ (z & 0xFFFFF); }

    static void suffocation() {
        check(MarshintineSurvival.suffocates(3) && MarshintineSurvival.suffocates(2) && MarshintineSurvival.suffocates(57), "stone, dirt and sand suffocate");
        boolean none = true;
        for (int id : new int[]{0, 6, 21, 26, 66, 67, 9, 156, 82, 13}) none &= !MarshintineSurvival.suffocates(id);
        check(none, "air, water, ladders, glass, walls, fences, flowers, ice, lanterns and torches do not");
    }

    static int[] read(Path p) throws Exception {
        BufferedImage im = ImageIO.read(p.toFile());
        return im.getRGB(0, 0, im.getWidth(), im.getHeight(), null, 0, im.getWidth());
    }

    static void icons() throws Exception {
        int[] items = read(ATLAS.resolve("items_atlas.png")), terr = read(ATLAS.resolve("terrain_atlas.png"));
        int w = 1024, cell = 64;
        int[] before = items.clone();
        List<Integer> blank = new ArrayList<>();
        for (int id = 1; id <= MarshintineItemRegistry.MAX_ID; id++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            if (d == null || d.block) continue;
            int[] s = MarshintineAtlasMap.itemSlot(id);
            if (MarshintineTextureFixups.isFiller(items, w, s[0] * cell, s[1] * cell, 0, 0, cell)) blank.add(id);
        }
        System.out.println("  blank item cells before: " + blank);
        MarshintineTextureFixups.fixItems(items, w, w, terr, w, w);
        List<Integer> still = new ArrayList<>();
        for (int id : blank) { int[] s = MarshintineAtlasMap.itemSlot(id); if (MarshintineTextureFixups.isFiller(items, w, s[0] * cell, s[1] * cell, 0, 0, cell)) still.add(id); }
        check(still.isEmpty(), "every blank item cell gets an icon (" + blank.size() + " painted, still blank: " + still + ")");
        check(blank.contains(147) && blank.contains(150) && blank.contains(155), "bread, bowl and wheat were blank before and are drawn now");
        boolean untouched = true;
        for (int id : new int[]{12, 15, 24, 47, 76}) {
            int[] s = MarshintineAtlasMap.itemSlot(id);
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int i = (s[1] * cell + y) * w + s[0] * cell + x; if (items[i] != before[i]) untouched = false; }
        }
        check(untouched, "hand-painted item icons are never overwritten");
        int[] s110 = MarshintineAtlasMap.itemSlot(110), s130 = MarshintineAtlasMap.itemSlot(130);
        int gold = items[(s110[1] * cell + 4 * 4 + 2) * w + s110[0] * cell + 4 * 4 + 2];
        check(MarshintineItemIcons.has(110) && MarshintineItemIcons.has(130) && MarshintineItemIcons.has(193), "tools, armour and v0.1.5 foods all have icons");
        int[] sp = MarshintineAtlasMap.itemSlot(161), tp = MarshintineAtlasMap.builtinTile(161, 0);
        boolean same = true;
        for (int y = 0; y < cell; y += 7) for (int x = 0; x < cell; x += 7) {
            int a = items[(sp[1] * cell + y) * w + sp[0] * cell + x], b = terr[(tp[1] * cell + y) * w + tp[0] * cell + x];
            if (a != b) same = false;
        }
        check(same, "ripe barley's item icon is its crop sprite from the terrain atlas");
        // no icon art copied: every icon is drawn from character maps (spot-check the template uniqueness)
        Set<String> uniq = new HashSet<>();
        for (int id = 103; id <= 137; id++) uniq.add(Arrays.toString(MarshintineItemIcons.icon16(id)));
        check(uniq.size() == 35, "the 35 tools and armour pieces have 35 distinct icons");
        if (gold == 0) System.out.println("  (gold sample pixel transparent)");
    }

    static void frostAndLadderTiles() throws Exception {
        int[] terr = read(ATLAS.resolve("terrain_atlas.png")), items = read(ATLAS.resolve("items_atlas.png"));
        MarshintineTextureFixups.fixTerrain(terr, 1024, 1024, items, 1024, 1024);
        int cell = 64, fx = 9 * cell, fy = 13 * cell;
        int minA = 255, maxA = 0, bright = 0;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int p = terr[(fy + y) * 1024 + fx + x], al = p >>> 24;
            minA = Math.min(minA, al); maxA = Math.max(maxA, al);
            if (((p >>> 16) & 0xFF) > 225) bright++;
        }
        check(minA >= 120 && maxA <= 200, "frost ice tile is translucent everywhere (alpha " + minA + ".." + maxA + ")");
        boolean noFrame = true;
        int edgeAvg = 0, midAvg = 0;
        for (int x = 0; x < cell; x++) { edgeAvg += terr[(fy) * 1024 + fx + x] >>> 24; midAvg += terr[(fy + cell / 2) * 1024 + fx + x] >>> 24; }
        noFrame = Math.abs(edgeAvg - midAvg) < cell * 15;
        check(noFrame && bright > cell * cell / 10, "frost tile has no border frame and shows diagonal white streaks");
        check(MarshintineAtlasMap.builtinTile(156, 0)[0] == 9 && MarshintineAtlasMap.builtinTile(156, 0)[1] == 13, "Sea Ice uses the frost tile");
        int lx = 9 * cell, ly = 14 * cell, opaque = 0, clear = 0;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int al = terr[(ly + y) * 1024 + lx + x] >>> 24; if (al == 255) opaque++; else if (al == 0) clear++; }
        check(opaque > 600 && clear > 1500, "ladder tile: wooden rails and rungs on a see-through background");
    }

    static void ruinGrid() throws Exception {
        long seed = 12345L;
        List<int[]> cands = new ArrayList<>();
        for (int gx = -6; gx <= 6; gx++) for (int gz = -6; gz <= 6; gz++) {
            if (RbiNbtStructureEngine.ruinKind(seed, gx, gz) < 0) continue;
            int[] c = RbiNbtStructureEngine.ruinCandidate(seed, gx, gz);
            if (Math.floorDiv(c[0], 14) != gx || Math.floorDiv(c[1], 14) != gz) { check(false, "candidate outside its cell"); return; }
            cands.add(c);
        }
        int minD = Integer.MAX_VALUE;
        for (int i = 0; i < cands.size(); i++) for (int j = i + 1; j < cands.size(); j++)
            minD = Math.min(minD, Math.max(Math.abs(cands.get(i)[0] - cands.get(j)[0]), Math.abs(cands.get(i)[1] - cands.get(j)[1])));
        check(minD >= 10, "surface ruin candidates are at least 10 chunks apart (closest " + minD + ", " + cands.size() + " cells)");
        int[] c0 = cands.get(0);
        int hits = 0;
        for (String id : RbiNbtStructureEngine.SURFACE_RUINS) if (RbiNbtStructureEngine.surfaceRuinCandidate(seed, c0[0], c0[1], id)) hits++;
        check(hits == 1 && !RbiNbtStructureEngine.surfaceRuinCandidate(seed, c0[0] + 1, c0[1], RbiNbtStructureEngine.SURFACE_RUINS[0])
                && !RbiNbtStructureEngine.surfaceRuinCandidate(seed, c0[0] + 1, c0[1], RbiNbtStructureEngine.SURFACE_RUINS[2]), "one ruin per cell, only in its candidate chunk");
        Map<Integer, Integer> kinds = new TreeMap<>();
        for (int gx = -20; gx <= 20; gx++) for (int gz = -20; gz <= 20; gz++) kinds.merge(RbiNbtStructureEngine.ruinKind(seed, gx, gz), 1, Integer::sum);
        check(kinds.keySet().containsAll(List.of(0, 1, 2, 3)) && kinds.getOrDefault(-1, 0) > 0, "all four ruins appear across the grid, and some cells stay empty " + kinds);
        // real generation: place ruins over candidate chunks only
        RbiNbtStructureEngine.loadAllStructures();
        MarshintineScripting.loadAll(ROOT);
        MarshintineWorldgenSettings S = MarshintineWorldgenSettings.load();
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
        MarshintineTerrainGen.active = S;
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        Set<String> ruinTables = Set.of("marshintine:watchtower_chest", "marshintine:forgotten_grave_chest", "marshintine:monolith_cache", "marshintine:village_hut_chest");
        int placed = 0, wrong = 0;
        for (int[] c : cands) {
            int before = MarshintineLootEngine.PENDING_CHEST_LOOT.size();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(c[0] + dx, c[1] + dz);
            if (MarshintineLootEngine.PENDING_CHEST_LOOT.size() > before) placed++;
        }
        for (Map.Entry<String, String> e : MarshintineLootEngine.PENDING_CHEST_LOOT.entrySet()) {
            if (!ruinTables.contains(e.getValue()) || e.getValue().equals("marshintine:village_hut_chest")) continue;
            String[] k = e.getKey().split(",");
            int cx = Math.floorDiv(Integer.parseInt(k[0].trim()), 16), cz = Math.floorDiv(Integer.parseInt(k[2].trim()), 16);
            boolean onCand = false; for (int[] c : cands) if (Math.abs(c[0] - cx) <= 1 && Math.abs(c[1] - cz) <= 1) onCand = true;
            if (!onCand) wrong++;
        }
        check(placed > 0, "ruins really generate on candidate chunks (" + placed + " of " + cands.size() + " cells had a chest)");
        check(wrong == 0, "no watchtower / grave / monolith chests outside their grid cells (" + wrong + ")");
    }
}
