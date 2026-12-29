package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.151 Lights of the Realm: candles (and Dyeable Candles), sea and Marshstone lamps, burnt-out torches, see-through honey. */
public class V01151LampsTest {
    static int pass, fail;
    static void check(boolean ok, String what) { if (ok) pass++; else { fail++; System.out.println("FAIL: " + what); } }

    public static void main(String[] a) throws Exception {
        final int CL = MarshintineStates114.CLUSTER_HOST, ST = MarshintineStates114.STONE_HOST;
        // ---- candle states
        boolean round = true, apart = true; Set<Integer> seen = new HashSet<>();
        for (int c = 0; c <= 16; c++) for (int n = 1; n <= 4; n++) for (int l = 0; l < 2; l++) {
            int m = MarshintineLamps.candleMeta(c, n, l == 1);
            if (MarshintineLamps.colour(m) != c || MarshintineLamps.count(m) != n || MarshintineLamps.lit(m) != (l == 1) || !MarshintineLamps.isCandleMeta(m)) round = false;
            if (!seen.add(m) || m < 64 || m > 199) apart = false;
        }
        check(round, "every candle state reads back its colour, count and flame (16 colours and the Dyeable Candle)");
        check(apart && seen.size() == 136, "136 states, all within 64..199 and none shared");
        boolean clustersClear = true;
        for (int k = 0; k < 4; k++) for (int s = 0; s < 4; s++) for (int h = 0; h < 2; h++) if (MarshintineLamps.isCandleMeta(MarshintineStates114.clusterMeta(k, s, h == 1))) clustersClear = false;
        check(clustersClear, "crystal clusters and buds never read as candles");
        check(MarshintineStates114.clusterStage(MarshintineLamps.candleMeta(3, 2, false)) != 0, "(a candle state can look like a bud to the geode's growth...)");
        check(Files.readString(src("MarshintineGeodes.java")).contains("!MarshintineLamps.isCandleMeta(tm)"), "...so the geode never grows one");

        // ---- light
        for (int n = 1; n <= 4; n++) {
            int em = MarshintineLamps.emitAs(CL, MarshintineLamps.candleMeta(5, n, true));
            check(MarshintineLamps.encoded(em) && MarshintineLamps.levelOf(em) == 3 * n && (em & 0xFF) == 13, n + " lit candle(s) give light level " + 3 * n + ", warm as a torch");
            check(Math.abs(MarshintineMeshBuilder.emitterRadius(em) - 3 * n * 0.54f) < 1e-5f || (3 * n >= 14 && MarshintineMeshBuilder.emitterRadius(em) == 8.5f), "the mesher reads the candles' own reach (" + n + ")");
        }
        check(MarshintineLamps.emitAs(CL, MarshintineLamps.candleMeta(5, 4, false)) == 0, "unlit candles give no light");
        check(MarshintineMeshBuilder.emitterRadius(13) == MarshintineMeshBuilder.emitterRadius(13 & 0xFF) && MarshintineMeshBuilder.emitterRadius(300) == 8.5f, "plain emitters and lava read as before");
        int sea = MarshintineLamps.emitAs(ST, MarshintineLamps.S_SEA_LAMP), ms = MarshintineLamps.emitAs(ST, MarshintineLamps.S_MARSHSTONE_LAMP);
        check(MarshintineLamps.levelOf(sea) == 15 && MarshintineLamps.levelOf(ms) == 15 && MarshintineMeshBuilder.emitterRadius(sea) == 8.5f, "the lamps shine at full strength");
        float[] sc = MarshintineLamps.rgbOf(sea);
        check(sc != null && sc[2] >= sc[0] && sc[1] > 0.8f && MarshintineLamps.rgbOf(MarshintineLamps.emitAs(CL, MarshintineLamps.candleMeta(0, 1, true))) == null, "a sea lamp is sea green; candles keep the torch's own colour");
        int slot = MarshintineLamps.colourSlot(sea), slot2 = MarshintineLamps.colourSlot(sea);
        check(slot >= MarshintineLightColours.FIXED && slot == slot2 && Math.abs(MarshintineLightColours.PALETTE[slot * 3 + 1] - 0.94f / 1.0f) < 0.02f, "the sea green gets a palette slot of its own, and keeps it (" + slot + ")");
        check(MarshintineLamps.colourSlot(MarshintineLamps.emitAs(CL, MarshintineLamps.candleMeta(0, 1, true))) == MarshintineLightColours.of(13), "candles light in the torch's colour");
        check(!MarshintineBlockStates.emitsLight(13, 1 | MarshintineLamps.BURNT) && MarshintineBlockStates.emitsLight(13, 1), "a burnt-out torch gives no light; a lit one does");
        check(!MarshintineBlockStates.emitsLight(CL, MarshintineLamps.candleMeta(2, 3, false)) && MarshintineBlockStates.emitsLight(CL, 0), "unlit candles give none; corundum clusters still glow");
        check(MarshintineLamps.spawnLight(ST, MarshintineLamps.S_SEA_LAMP) == 15 && MarshintineLamps.spawnLight(CL, MarshintineLamps.candleMeta(0, 2, true)) == 6 && MarshintineLamps.spawnLight(ST, 3) == 0, "lamps and candles count against dark-spawning");

        // ---- drops
        check(MarshintineStates114.dropFor(13, 2 | MarshintineLamps.BURNT) == 12 && MarshintineStates114.dropFor(13, 2) == -1, "a burnt-out torch leaves a stick; a lit one its usual torch");
        check(MarshintineStates114.dropFor(CL, MarshintineLamps.candleMeta(7, 3, true)) == 669, "a group of candles drops its colour's candle (the rest come from broken())");
        check(MarshintineStates114.dropFor(CL, MarshintineLamps.candleMeta(16, 2, false)) == 0, "a Dyeable Candle drops nothing plain (broken() drops it with its colour)");
        check(MarshintineStates114.dropFor(ST, MarshintineLamps.S_SEA_LAMP) == 678 && MarshintineStates114.dropFor(ST, MarshintineLamps.S_MARSHSTONE_LAMP) == 679, "the lamps drop themselves");
        check(MarshintineStates114.dropFor(CL, MarshintineStates114.clusterMeta(1, 0, false)) == MarshintineStates114.ROSE_CLUSTER, "rose clusters drop as before");
        check(MarshintineStates114.placeState(CL, MarshintineLamps.candleMeta(4, 1, false), 0, 1, 0) == MarshintineLamps.candleMeta(4, 1, false), "placing a candle keeps its state (never hangs)");
        check(MarshintineStates114.canStay(CL, MarshintineLamps.candleMeta(4, 1, false), true, false) && !MarshintineStates114.canStay(CL, MarshintineLamps.candleMeta(4, 1, false), false, true), "a candle needs a floor");
        check(MarshintineStates114.cubeTile(ST, MarshintineLamps.S_SEA_LAMP, 2) != null && MarshintineStates114.cubeTile(ST, MarshintineLamps.S_MARSHSTONE_LAMP, 0) != null, "the lamps have their faces");

        // ---- crafting
        check(Arrays.equals(MarshintineLamps.recipe(new int[]{140, 655}, 2, 1), new int[]{662, 1}), "string over beeswax makes a Beeswax Candle");
        check(Arrays.equals(MarshintineLamps.recipe(new int[]{662, 217}, 1, 2), new int[]{666, 1}), "a candle and berry dye make a Berry Red candle");
        check(Arrays.equals(MarshintineLamps.recipe(new int[]{283, 669, 216, 0}, 2, 2), new int[]{672, 1}), "sea cyan and heather (any order, any candle) make Loch Blue");
        check(MarshintineLamps.recipe(new int[]{662, 662, 217}, 1, 3) == null && MarshintineLamps.recipe(new int[]{662, 12}, 1, 2) == null, "two candles, or a stick, make nothing");
        check(Arrays.equals(MarshintineLamps.recipe(new int[]{663, 655}, 1, 2), new int[]{680, 1}), "a Bone White candle and beeswax make a white Dyeable Candle");
        check(Arrays.equals(MarshintineLamps.recipe(new int[]{26, 275, 26, 275, 185, 275, 26, 275, 26}, 3, 3), new int[]{678, 1}), "glass, sea shards and glow dust make a Sea Lamp");
        check(Arrays.equals(MarshintineLamps.recipe(new int[]{3, 237, 3, 237, 185, 237, 3, 237, 3}, 3, 3), new int[]{679, 2}), "slate, marshdust and glow dust make two Marshstone Lamps");
        Set<Integer> made = new HashSet<>();
        for (int c = 1; c < 16; c++) { int[] g = new int[1 + MarshintineLamps.DYES[c].length]; g[0] = 662; System.arraycopy(MarshintineLamps.DYES[c], 0, g, 1, MarshintineLamps.DYES[c].length); int[] r = MarshintineLamps.recipe(g, 1, g.length); if (r != null) made.add(r[0]); }
        check(made.size() == 15, "all fifteen dyed colours can be made (" + made.size() + ")");

        // ---- Dyeable Candles: any colour #000000..#FFFFFF
        int berry = MarshintineLamps.dyeCraft(new int[]{680, 217, 0, 0}, new int[4])[2];
        check(MarshintineLamps.rgbOfTag(berry) == 0xB3262A, "a white candle and berry dye take the dye's colour (" + MarshintineLamps.hex(MarshintineLamps.rgbOfTag(berry)) + ")");
        int[] mixed = MarshintineLamps.dyeCraft(new int[]{0, 680, 0, 218, 0, 0, 0, 0, 0}, new int[]{0, berry, 0, 0, 0, 0, 0, 0, 0});
        int mr = MarshintineLamps.rgbOfTag(mixed[2]);
        check(mixed[0] == 680 && mixed[1] == 1 && (mr >> 16 & 255) > (mr & 255) && (mr >> 8 & 255) > 0x26, "berry red mixed with sulfur goes orange (" + MarshintineLamps.hex(mr) + ")");
        int eight = MarshintineLamps.dyeCraft(new int[]{680, 27, 27, 27, 27, 27, 27, 27, 27}, new int[9])[2];
        check(MarshintineLamps.rgbOfTag(eight) == 0x1E1C1C, "eight charcoal at once give charcoal black");
        check(MarshintineLamps.dyeCraft(new int[]{680, 12, 0, 0}, new int[4]) == null && MarshintineLamps.dyeCraft(new int[]{680, 0, 0, 0}, new int[4]) == null && MarshintineLamps.dyeCraft(new int[]{680, 680, 217, 0}, new int[4]) == null, "no dyes, something else, or two candles: no mix");
        boolean roundTag = true, noEnch = true;
        for (int rgb : new int[]{0x000000, 0x123456, 0xABCDEF, 0xFFFFFE, 0x010101}) { int t = MarshintineLamps.tagOfRgb(rgb); if (MarshintineLamps.rgbOfTag(t) != rgb) roundTag = false; if (MarshintineEnchants.any(t)) noEnch = false; }
        check(roundTag && MarshintineLamps.tagOfRgb(0xFFFFFF) == 0 && MarshintineLamps.rgbOfTag(0) == 0xFFFFFF, "colours round-trip through the tag, from #000000 to #FFFFFF (white is tag 0)");
        check(noEnch, "a candle's colour is never mistaken for enchantments");
        check(MarshintineLamps.hex(0xA3C2FF).equals("#A3C2FF") && MarshintineLamps.note(680, MarshintineLamps.tagOfRgb(0xA3C2FF)).contains("HEX A3C2FF") && MarshintineLamps.note(662, 0).isEmpty(), "the tooltip shows the hex code (HEX A3C2FF: the font has no # sign)");
        check(BetaMenuSystem.byTag(680) && BetaMenuSystem.byTag(660) && BetaMenuSystem.byTag(651) && !BetaMenuSystem.byTag(662), "Dyeable Candles, filled bee jars and bee homes stack only with the same tag");
        BetaMenuSystem menu = new BetaMenuSystem(Files.createTempDirectory("lamps").resolve("realms.txt"));
        menu.addItem(680, 2, MarshintineLamps.tagOfRgb(0x112233)); menu.addItem(680, 3, MarshintineLamps.tagOfRgb(0x112233)); menu.addItem(680, 1, MarshintineLamps.tagOfRgb(0x445566));
        int s1 = -1, s2 = -1; for (int i = 0; i < 36; i++) { if (menu.invIds[i] == 680 && menu.invTags[i] == MarshintineLamps.tagOfRgb(0x112233)) s1 = i; if (menu.invIds[i] == 680 && menu.invTags[i] == MarshintineLamps.tagOfRgb(0x445566)) s2 = i; }
        check(s1 >= 0 && menu.invCounts[s1] == 5 && s2 >= 0 && s2 != s1, "candles of one colour stack together, another colour apart");
        menu.addItem(651, 1, 0); menu.addItem(651, 1, 0);
        int hives = 0; for (int i = 0; i < 36; i++) if (menu.invIds[i] == 651) hives++;
        check(hives == 1, "empty hives still stack");
        // places
        Path tmp = Files.createTempDirectory("lamps151");
        MarshintineLamps.open(null, tmp);
        MarshintineLamps.PLACED.put(MarshintineLamps.key(0, 5, 70, -3), 0x7F00FF); MarshintineLamps.save();
        MarshintineLamps.open(null, null); MarshintineLamps.open(null, tmp);
        check(MarshintineLamps.placedRgb(5, 70, -3) == 0x7F00FF && MarshintineLamps.placedRgb(5, 71, -3) == 0xFFFFFF, "placed Dyeable Candles keep their colour across saves (candles.txt)");
        check(Files.readString(MarshintineRealmLayout.dataDir(tmp).resolve("candles.txt")).contains("#7F00FF"), "stored as a hex code");
        MarshintineLamps.open(null, null);

        // ---- the model and the mesh
        for (int n = 1; n <= 4; n++) {
            List<int[]> bx = MarshintineLamps.boxes(MarshintineLamps.candleMeta(0, n, false));
            boolean inside = true; for (int[] b : bx) for (int k = 0; k < 6; k++) if (b[k] < 0 || b[k] > 16) inside = false;
            check(bx.size() == 2 * n && inside && MarshintineLamps.flames(MarshintineLamps.candleMeta(0, n, true)).length == n, n + " candle(s): a body and wick each, inside the block, a flame each");
        }
        MarshintineMeshBuilder.MeshData cm = V0113Mesh.build(new int[][]{{8, 8, CL, MarshintineLamps.candleMeta(9, 4, true)}});
        check(count(cm.opaque, 8, 8) >= 4 * 2 * 24, "four candles are meshed (" + count(cm.opaque, 8, 8) + " vertices)");
        MarshintineMeshBuilder.MeshData hm = V0113Mesh.build(new int[][]{{8, 8, ST, MarshintineBees.S_HONEY}});
        check(count(hm.translucent, 8, 8) == 48 && count(hm.opaque, 8, 8) == 0, "a honey block is see-through: skin and core in the see-through pass (" + count(hm.translucent, 8, 8) + ")");
        MarshintineMeshBuilder.MeshData h2 = V0113Mesh.build(new int[][]{{8, 8, ST, MarshintineBees.S_HONEY}, {9, 8, ST, MarshintineBees.S_HONEY}});
        check(count(h2.translucent, 8, 8) == count(hm.translucent, 8, 8) - 4 + 8, "two honey blocks side by side hide the skin between them (the neighbour adds 8 edge vertices on the shared plane; the 4 of the hidden face go: " + count(h2.translucent, 8, 8) + ")");
        MarshintineMeshBuilder.MeshData hb = V0113Mesh.build(new int[][]{{8, 8, ST, MarshintineBees.S_HONEY}, {9, 8, 3}});
        check(count(hb.opaque, 9, 8) >= 20, "a stone beside honey shows its face through it");
        MarshintineMeshBuilder.MeshData sl = V0113Mesh.build(new int[][]{{8, 8, ST, MarshintineLamps.S_SEA_LAMP}});
        check(count(sl.opaque, 8, 8) >= 20, "a sea lamp is a cube");
        MarshintineMeshBuilder.MeshData bt = V0113Mesh.build(new int[][]{{8, 8, 13, MarshintineLamps.BURNT}});
        check(count(bt.opaque, 8, 8) >= 28 && count(bt.opaque, 8, 8) == count(V0113Mesh.build(new int[][]{{8, 8, 13, 0}}).opaque, 8, 8), "a burnt-out torch keeps the torch's model (v0.1.208: its crossed head is drawn once, not twice: " + count(bt.opaque, 8, 8) + ")");

        // ---- honey: sink and slide
        float[] hbx = MarshintineBees.HONEY_BOX;
        check(hbx[4] == 14 / 16f && hbx[0] == 1 / 16f && hbx[3] == 15 / 16f, "you sink two pixels into honey; its sides are a pixel in");
        int hitOn = MarshintineDecor.collides(ST, MarshintineBees.S_HONEY, null, 0, 0, 0, 0.2, 0.88, 0.2, 0.8, 2.68, 0.8);
        int hitIn = MarshintineDecor.collides(ST, MarshintineBees.S_HONEY, null, 0, 0, 0, 0.2, 0.86, 0.2, 0.8, 2.66, 0.8);
        int sideMiss = MarshintineDecor.collides(ST, MarshintineBees.S_HONEY, null, 0, 0, 0, 0.95, 0.2, 0.2, 1.55, 2.0, 0.8);
        check(hitOn == 0 && hitIn == 1 && sideMiss == 0, "a player stands just inside its top, and can press right up to its sides");
        check(MarshintineDecor.collides(ST, 3, null, 0, 0, 0, 0, 0, 0, 1, 1, 1) == -1, "other stone keeps its ordinary collision");
        InfiniteChunkWorld hw = new InfiniteChunkWorld(); hw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 7L));
        hw.getOrCreateChunk(0, 0); hw.setBlock(4, 80, 4, (byte) ST); hw.setMeta(4, 80, 4, MarshintineBees.S_HONEY);
        double[] slide = MarshintineBees.honey(hw, 3.67, 80.2, 4.5, 0, -9, 0, false);
        check(slide[1] == -1.0 && slide[3] == 1, "falling past honey's side you slide at a slow, even pace and take no fall damage");
        double[] on = MarshintineBees.honey(hw, 4.5, 80 + 14 / 16.0, 4.5, 4, 0, 4, true);
        check(on[0] < 2 && on[2] < 2, "standing in honey slows you right down");

        // ---- wiring
        String mesh = Files.readString(src("MarshintineMeshBuilder.java")), app = Files.readString(src("MarshintineGameApp.java")), in = Files.readString(src("MarshintineInputHandler.java"));
        check(mesh.contains("MarshintineLamps.emitAs(b & 0xFF, s.metaLocal(lx, y, lz))") && mesh.contains("MarshintineLamps.colourSlot(emId[e])") && mesh.contains("MarshintineLamps.rgbOf(emId[e])"), "the mesher reads candle and lamp light");
        check(mesh.contains("emitHoney(lx, y, lz);") && mesh.contains("emitCandles(wx, y, wz,"), "honey and candles are drawn as models");
        check(in.contains("MarshintineLamps.rightClick(app)"), "right-click lights, snuffs and adds candles, and relights torches");
        check(app.contains("P.candleAt(") && app.contains("MarshintineLamps.placed(this, bx, by, bz,"), "candle flames, and a Dyeable Candle's colour on placing");
        check(Files.readString(src("MarshintineDeepStructures.java")).contains("shaftTorch(p, seed, ns, ax, fy + 1, az,") && Files.readString(src("MarshintineTerrainGen.java")).contains("MarshintineLamps.S_SEA_LAMP"), "new mineshafts get their old torches and sea temples their lamps");
        check(MarshintineWorld114.GEN_VERSION >= 171 && MarshintineLamps.GEN_VERSION == 171 && MarshintineBees.WIDER_NEST_VERSION == 171, "new worlds are generation 171 or later");
        check(MarshintineBees.nestChance(BiomeProvider.Biome.HEATHER_MOORLAND, 171) == 2 && MarshintineBees.nestChance(BiomeProvider.Biome.AUTUMN_WOODS, 171) == 1 && MarshintineBees.nestChance(BiomeProvider.Biome.AUTUMN_WOODS, 170) == 0 && MarshintineBees.nestChance(BiomeProvider.Biome.HIGHLAND_MEADOWS, 170) == 2, "wild nests in the moors and woods too, in new worlds only");
        check(!Files.readString(src("MarshintineSocialGlue.java")).contains("/candle"), "no command colours candles: only dyes do");
        check(MarshintineItemRegistry.LAST_EXTRA >= 724, "the item list reaches 724 (later versions add after it)");

        // ---- the fifty dyes
        check(MarshintineDyes.ALL.length == 50, "fifty dyes in all");
        Set<Integer> ids = new HashSet<>(), cols = new HashSet<>(), srcs = new HashSet<>(); boolean known = true;
        for (MarshintineDyes.Dye d : MarshintineDyes.ALL) { ids.add(d.id()); cols.add(d.rgb()); srcs.add(d.source()); if (MarshintineItemRegistry.get(d.id()) == null || MarshintineItemRegistry.get(d.source()) == null) known = false; }
        check(ids.size() == 50 && cols.size() == 50 && srcs.size() == 50, "fifty items, fifty colours, fifty sources, none shared");
        check(known, "every dye and every source is a real item");
        BetaMenuSystem bm = new BetaMenuSystem(Files.createTempDirectory("lamps").resolve("realms.txt")); List<String> wrong = new ArrayList<>();
        for (MarshintineDyes.Dye d : MarshintineDyes.ALL) {
            if (d.id() < MarshintineDyes.FIRST_NEW) continue;
            Arrays.fill(bm.tableGrid, 0); bm.tableGrid[4] = d.source(); if (d.source() == 563) bm.tableGrid[5] = 563;   // watermelon takes two slices
            int[] r = bm.getTableResult();
            if (r == null || r[0] != d.id() || r[1] != 2) wrong.add(d.key() + " from " + d.source() + " gave " + (r == null ? "null" : r[0] + "x" + r[1]));
        }
        check(wrong.isEmpty(), "each new dye is ground from its source, two at a time " + wrong);
        boolean allMix = true; for (MarshintineDyes.Dye d : MarshintineDyes.ALL) { int[] r = MarshintineLamps.dyeCraft(new int[]{680, d.id(), 0, 0}, new int[4]); if (r == null || MarshintineLamps.rgbOfTag(r[2]) != d.rgb()) allMix = false; }
        check(allMix, "every one of the fifty dyes colours a white Dyeable Candle exactly");
        int mixAll = MarshintineLamps.dyeCraft(new int[]{680, 712, 688, 0, 0, 0, 0, 0, 0}, new int[9])[2];
        int g2 = MarshintineLamps.rgbOfTag(mixAll);
        check((g2 >> 8 & 255) > (g2 >> 16 & 255) - 40, "bluebell blue and gorse yellow mix towards green (" + MarshintineLamps.hex(g2) + ")");
        int[] di = MarshintineDyes.icon16(700); boolean dp = false; for (int px : di) if (px != 0) dp = true;
        check(dp, "the new dyes have pictures");
        MarshintineParticles P = new MarshintineParticles(256);
        for (int i = 0; i < 200; i++) P.candleAt(1, 70, 1, 0.05f);
        check(P.live() > 0, "candle flames spawn");
        int[] icon = MarshintineLamps.icon16(670); boolean painted = false; for (int p : icon) if (p != 0) painted = true;
        check(painted && MarshintineLamps.icon16(680)[4 * 16 + 8] != 0, "candles have pictures");

        System.out.println(fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed");
        if (fail > 0) System.exit(1);
    }

    static Path src(String f) { return Paths.get("src/main/java/xyz/etworks/marshintine/" + f); }

    /** Vertices inside cell (x, z) at Y 105. */
    static int count(float[] v, int x, int z) {
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX, n = 0;
        for (int i = 0; i + F <= v.length; i += F) {
            float vx = v[i] - V0113Mesh.BX - x, vy = v[i + 1] - V0113Mesh.Y, vz = v[i + 2] - V0113Mesh.BZ - z;
            if (vx >= -0.001f && vx <= 1.001f && vz >= -0.001f && vz <= 1.001f && vy >= -0.001f && vy <= 1.001f) n++;
        }
        return n;
    }
}
