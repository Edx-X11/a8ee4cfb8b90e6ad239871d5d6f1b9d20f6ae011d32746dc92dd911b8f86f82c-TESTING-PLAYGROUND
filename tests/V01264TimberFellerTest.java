package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.264 the Timber Feller fells a grown tree and replants. */
public class V01264TimberFellerTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static final int Y = 400;
    /** A tree: a trunk of h logs on grass, a branch, and a crown of leaves. */
    static void tree(InfiniteChunkWorld w, int x, int z, int h, int log, int leaf, boolean flatLeaf) {
        for (int y = 0; y < h; y++) w.setBlock(x, Y + y, z, log, 0);
        w.setBlock(x + 1, Y + h - 2, z, log, 0);   /* a branch off the side */
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = h - 2; dy <= h; dy++) {
            int lx = x + dx, ly = Y + dy, lz = z + dz;
            if ((w.getBlockIfLoaded(lx, ly, lz) & 0xFF) != 0 || w.getFlatIfLoaded(lx, ly, lz) != 0) continue;
            if (flatLeaf) w.setBlock(lx, ly, lz, leaf, 0); else w.setBlock(lx, ly, lz, (byte) leaf);
        }
    }
    public static void main(String[] args) throws Exception {
        int F = MarshintineIndustry.FELLER;
        check("the timber feller is block 1320, a machine", F == 1320 && MarshintineItemRegistry.LAST_EXTRA >= 1320 && MarshintineFlatBlocks.isFlat(F) && MarshintineIndustry.owns(F) && MarshintineIndustry.isMachine(F) && MarshintineItemRegistry.get(F) != null);
        check("recipe: three cobalt over planks, a saw bench and planks, over planks", Arrays.equals(MarshintineIndustry.recipe(new int[]{85, 85, 85, 10, MarshintineIndustry.SAW, 10, 10, 10, 10}, 3, 3), new int[]{F, 1}));
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33AAABCBBBB"));
        check("model: body, arm, and a turning blade with teeth", MarshintineIndustry.still(F).size() >= 5 && MarshintineIndustry.turning(F)[0].size() >= 6 && opaque(MarshintineIndustry.iconAt(F, 32)) > 150);
        check("it asks for power only with a tree in front (load 2)", MarshintineIndustry.load(F) == 2f && src("MarshintineIndustry.java").contains("c[3] == FELLER ? !FELLER_IDLE.contains(key(c[0], c[1], c[2])) :"));
        check("bigger trees take longer, small ones a moment", MarshintineIndustry.fellSeconds(1) == 2f && MarshintineIndustry.fellSeconds(20) == 10f);

        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) { for (int y = Y; y < Y + 50; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 1); }
        Random rng = new Random(4);

        tree(w, 0, 0, 6, 4, 5, false);
        List<int[]> t = MarshintineIndustry.treeAt(w, 0, Y, 0);
        check("a valley tree: its trunk and branch, the base first", t.size() == 7 && t.get(0)[0] == 0 && t.get(0)[1] == Y && t.get(0)[2] == 0);
        check("air is no tree", MarshintineIndustry.treeAt(w, 3, Y, 3).isEmpty());
        check("it never reaches below the block it's given", MarshintineIndustry.treeAt(w, 0, Y + 2, 0).size() == 5);
        check("a valley log gives a valley log", MarshintineIndustry.logDrop(4) == MarshintineBlockData.dropId(4) && MarshintineIndustry.logDrop(4) > 0);
        check("felled, every log is gone and a sapling stands on the grass", MarshintineIndustry.fell(w, t, rng)
            && (w.getBlockIfLoaded(0, Y + 3, 0) & 0xFF) == 0 && (w.getBlockIfLoaded(1, Y + 4, 0) & 0xFF) == 0 && (w.getBlockIfLoaded(0, Y, 0) & 0xFF) == 23);
        check("the leaves are left to fall on their own", MarshintineLeafDecay.isLeaf(w.getBlockIfLoaded(0, Y + 6, 0) & 0xFF));

        int pine = MarshintineWoods.PINE_LOG, needles = MarshintineWoods.PINE_NEEDLES;
        tree(w, 20, 0, 8, pine, needles, true);
        List<int[]> p = MarshintineIndustry.treeAt(w, 20, Y, 0);
        check("a Scots pine is found by its own needles", p.size() == 9);
        check("a pine log gives a pine log", MarshintineIndustry.logDrop(pine) == pine);
        check("felled, a Scots pine sapling goes in", MarshintineIndustry.fell(w, p, rng) && w.getFlatIfLoaded(20, Y, 0) == MarshintineWoods.PINE_SAPLING && w.getFlatIfLoaded(20, Y + 4, 0) == 0);

        tree(w, -20, 0, 6, pine, 5, false);
        check("pine logs under valley leaves aren't a pine tree (the leaves must be its own)", MarshintineIndustry.treeAt(w, -20, Y, 0).isEmpty());

        for (int x = 0; x < 5; x++) for (int y = 0; y < 3; y++) w.setBlock(x, Y + y, 20, (byte) 4);
        check("a log wall with no leaves is left alone", MarshintineIndustry.treeAt(w, 0, Y, 20).isEmpty());
        for (int x = -10; x <= 10; x++) w.setBlock(x, Y + 3, -20, (byte) 4);
        w.setBlock(0, Y, -20, (byte) 4); w.setBlock(0, Y + 1, -20, (byte) 4); w.setBlock(0, Y + 2, -20, (byte) 4);
        for (int x = -10; x <= 10; x++) w.setBlock(x, Y + 4, -20, (byte) 5);
        check("a log beam spreading far past its reach is a building, left alone", MarshintineIndustry.treeAt(w, 0, Y, -20).isEmpty());

        tree(w, 0, 30, 5, 4, 5, false);
        w.setBlock(0, Y - 1, 30, (byte) 3);
        List<int[]> st = MarshintineIndustry.treeAt(w, 0, Y, 30);
        check("a tree on stone is felled but nothing is planted", st.size() == 6 && !MarshintineIndustry.fell(w, st, rng) && (w.getBlockIfLoaded(0, Y, 30) & 0xFF) == 0);

        String g = src("MarshintineIndustry.java");
        check("it waits for room in its chest before it fells",
            g.indexOf("if (!roomBeside(app, x, y, z, got)) return;   /* waits for room in its chest */") > 0
            && g.indexOf("if (!roomBeside(app, x, y, z, got)) return;") < g.indexOf("fell(w, tree, app.worldRng);"));
        check("it looks for a tree once a second, not every frame", g.contains("if (s[1] <= 0f) { s[1] = 1f; s[2] = treeAt(w, tx, y, tz).size(); }"));
        check("it ticks with the machines", g.contains("if (f == FELLER) { fellerTick(app, p[0], p[1], p[2], s, dt); continue; }"));
        System.out.println("V01264TimberFellerTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01264 TIMBER FELLER CHECKS PASSED");
        else System.exit(1);
    }
}
