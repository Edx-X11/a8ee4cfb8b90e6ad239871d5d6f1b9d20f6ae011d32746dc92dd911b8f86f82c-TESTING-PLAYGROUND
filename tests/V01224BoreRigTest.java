package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.224 Highland Industry III: the Bore Rig. Its shaft, the ores round it, its chest, and where it stops. */
public class V01224BoreRigTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }

    /** A small world of stone under a rig at (0, 50, 0), with a chest that holds a set number of stacks. */
    static class D implements MarshintineIndustry.Dig {
        final Map<String, Integer> blocks = new HashMap<>(), flats = new HashMap<>(), fluids = new HashMap<>();
        final Set<String> hard = new HashSet<>(), unloaded = new HashSet<>();
        final List<int[]> stored = new ArrayList<>();
        int room = Integer.MAX_VALUE, sets;
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        public int block(int x, int y, int z) { return y >= 50 ? 0 : blocks.getOrDefault(k(x, y, z), 3); }
        public int flat(int x, int y, int z) { return flats.getOrDefault(k(x, y, z), 0); }
        public boolean loaded(int x, int z) { return !unloaded.contains(x + "," + z); }
        public int fluid(int x, int y, int z) { return fluids.getOrDefault(k(x, y, z), 0); }
        public boolean ore(int id) { return id == 83 || id == 7; }
        public boolean hard(int id, int x, int y, int z) { return hard.contains(k(x, y, z)); }
        public boolean built(int id) { return id == 14; }
        public List<int[]> drops(int id, int x, int y, int z) { return new ArrayList<>(List.of(new int[]{id == 3 ? 171 : id, 1})); }
        public boolean room(List<int[]> s) { return stored.size() + s.size() <= room; }
        public void store(List<int[]> s) { stored.addAll(s); }
        public void set(int x, int y, int z, int id) { blocks.put(k(x, y, z), id); sets++; }
        public int minY() { return 0; }
        int count(int id) { int n = 0; for (int[] s : stored) if (s[0] == id) n += s[1]; return n; }
    }

    public static void main(String[] args) throws Exception {
        int BR = MarshintineIndustry.BORE;
        check("the Bore Rig is block 1283, a machine (load 8)", BR == 1283 && MarshintineItemRegistry.LAST_EXTRA >= 1283 && MarshintineFlatBlocks.isFlat(BR) && MarshintineIndustry.owns(BR)
                && MarshintineIndustry.isMachine(BR) && !MarshintineIndustry.isGenerator(BR) && MarshintineIndustry.load(BR) == 8f && MarshintineItemRegistry.get(BR) != null);
        check("recipe: three cobalt over planks, axle, planks over planks, cobalt, planks", Arrays.equals(craft(new int[]{85, 85, 85, 10, 1272, 10, 10, 85, 10}), new int[]{BR, 1})
                && !Arrays.equals(craft(new int[]{85, 85, 85, 10, 1272, 10, 10, 10, 10}), new int[]{BR, 1}));
        check("earlier industry recipes unchanged", Arrays.equals(craft(new int[]{85, 85, 85, 0, 1272, 0, 171, 171, 171}), new int[]{MarshintineIndustry.HAMMER, 1})
                && Arrays.equals(craft(new int[]{12, 12, 12, 10, 1272, 10, 10, 10, 10}), new int[]{MarshintineIndustry.HARVESTER, 1}));

        // ---- boring down through stone ----
        D d = new D(); MarshintineIndustry.Bore b = new MarshintineIndustry.Bore();
        int r1 = MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("the first turn digs the block under it", r1 == MarshintineIndustry.DUG && b.depth == 1 && d.block(0, 49, 0) == 0 && d.count(171) == 1);
        for (int i = 0; i < 9; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("ten turns, ten blocks down, ten cobblestone in the chest", b.depth == 10 && d.count(171) == 10 && d.block(0, 40, 0) == 0 && d.block(0, 39, 0) == 3);
        check("it bores only its own column (no ore, no other digging)", d.sets == 10);

        // ---- ores round the shaft ----
        d = new D(); b = new MarshintineIndustry.Bore();
        d.blocks.put(D.k(2, 47, -2), 83); d.blocks.put(D.k(-1, 47, 1), 7); d.blocks.put(D.k(3, 47, 0), 83);   /* the last is out of reach (radius 2) */
        for (int i = 0; i < 3; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);   /* down to 47 */
        check("three turns to reach the ore layer", b.depth == 3 && d.count(83) == 0);
        int r = MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("on the layer it takes an ore before boring on", r == MarshintineIndustry.DUG && b.depth == 3 && d.count(83) + d.count(7) == 1);
        MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("both ores in reach taken, holes packed with cobblestone", d.count(83) == 1 && d.count(7) == 1 && b.ores == 2 && d.block(2, 47, -2) == 171 && d.block(-1, 47, 1) == 171 && b.depth == 3);
        MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("then it bores on, leaving the ore out of reach", b.depth == 4 && d.block(3, 47, 0) == 83);

        // ---- open shaft costs nothing ----
        d = new D(); b = new MarshintineIndustry.Bore();
        for (int y = 30; y < 50; y++) d.blocks.put(D.k(0, y, 0), 0);
        r = MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("an open shaft (or a cave) is passed in one turn, then the next rock dug", r == MarshintineIndustry.DUG && b.depth == 21 && d.count(171) == 1 && d.block(0, 29, 0) == 0);
        MarshintineIndustry.Bore again = new MarshintineIndustry.Bore();
        MarshintineIndustry.bore(d, again, 0, 50, 0);
        check("a rig set down again over its old shaft goes straight back down", again.depth == 22);

        // ---- where it stops ----
        for (int[] c : new int[][]{{1, MarshintineIndustry.STOP_WATER}, {2, MarshintineIndustry.STOP_LAVA}}) {
            d = new D(); b = new MarshintineIndustry.Bore(); d.fluids.put(D.k(0, 45, 0), c[0]);
            for (int i = 0; i < 10; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
            check("it stops at " + (c[0] == 1 ? "water" : "lava") + " without breaking into it", b.stop == c[1] && b.depth == 4 && d.blocks.get(D.k(0, 45, 0)) == null);
        }
        d = new D(); b = new MarshintineIndustry.Bore(); d.hard.add(D.k(0, 46, 0));
        for (int i = 0; i < 10; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("it stops at rock it can't bore (bedrock, a protected drive)", b.stop == MarshintineIndustry.STOP_ROCK && b.depth == 3 && MarshintineIndustry.bore(d, b, 0, 50, 0) == MarshintineIndustry.STOPPED);
        d = new D(); b = new MarshintineIndustry.Bore(); d.blocks.put(D.k(0, 47, 0), 14);
        for (int i = 0; i < 10; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("it won't dig a chest in its way", b.stop == MarshintineIndustry.STOP_BUILT && d.block(0, 47, 0) == 14);
        d = new D(); b = new MarshintineIndustry.Bore(); d.flats.put(D.k(0, 48, 0), 1271);
        for (int i = 0; i < 10; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("nor anything built from flattened blocks", b.stop == MarshintineIndustry.STOP_BUILT && b.depth == 1);
        d = new D(); b = new MarshintineIndustry.Bore(); d.hard.add(D.k(2, 48, 2)); d.blocks.put(D.k(2, 48, 2), 83);
        for (int i = 0; i < 4; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("an ore in a protected place is left alone", d.block(2, 48, 2) == 83 && d.count(83) == 0 && b.stop == MarshintineIndustry.GOING);
        d = new D(); b = new MarshintineIndustry.Bore();
        for (int y = -10; y < 50; y++) d.blocks.put(D.k(0, y, 0), 0);
        for (int i = 0; i < 5; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("it stops at the foot of the world", b.stop == MarshintineIndustry.STOP_DEEP && b.depth == 50);
        d = new D(); b = new MarshintineIndustry.Bore();
        for (int y = -200; y < 50; y++) d.blocks.put(D.k(0, y, 0), 0);
        D deep = new D() { public int minY() { return -500; } };
        deep.blocks.putAll(d.blocks);
        for (int i = 0; i < 5; i++) MarshintineIndustry.bore(deep, b, 0, 50, 0);
        check("and after 96 blocks however deep the world goes", b.stop == MarshintineIndustry.STOP_DEEP && b.depth == MarshintineIndustry.BORE_DEPTH);

        // ---- its chest ----
        d = new D(); b = new MarshintineIndustry.Bore(); d.room = 2;
        for (int i = 0; i < 5; i++) MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("a full chest: it waits, digging nothing more", b.depth == 2 && d.count(171) == 2 && b.waiting && b.stop == MarshintineIndustry.GOING
                && MarshintineIndustry.bore(d, b, 0, 50, 0) == MarshintineIndustry.WAITED);
        d.room = 10; MarshintineIndustry.bore(d, b, 0, 50, 0);
        check("room again: it carries on", b.depth == 3 && !b.waiting);
        d = new D(); b = new MarshintineIndustry.Bore(); d.unloaded.add("0,0");
        check("unloaded ground: it waits", MarshintineIndustry.bore(d, b, 0, 50, 0) == MarshintineIndustry.WAITED && b.depth == 0);

        // ---- chest room as store() fills it ----
        int[][] chest = {new int[27], new int[27]};
        for (int i = 0; i < 26; i++) { chest[0][i] = 3; chest[1][i] = 64; }
        chest[0][26] = 171; chest[1][26] = 60;
        check("fits: tops up a matching stack", MarshintineIndustry.fits(new ArrayList<>(List.<int[][]>of(new int[][]{chest[0].clone(), chest[1].clone()})), List.of(new int[]{171, 4})));
        check("fits: no room past that", !MarshintineIndustry.fits(new ArrayList<>(List.<int[][]>of(new int[][]{chest[0].clone(), chest[1].clone()})), List.of(new int[]{171, 5}))
                && !MarshintineIndustry.fits(new ArrayList<>(List.<int[][]>of(new int[][]{chest[0].clone(), chest[1].clone()})), List.of(new int[]{83, 1})));
        check("fits: a second chest takes the rest", MarshintineIndustry.fits(new ArrayList<>(List.of(new int[][]{chest[0].clone(), chest[1].clone()}, new int[][]{new int[27], new int[27]})), List.of(new int[]{83, 1}, new int[]{171, 70})));

        // ---- power: needs it only while boring ----
        java.lang.reflect.Method boring = MarshintineIndustry.class.getDeclaredMethod("boring", String.class); boring.setAccessible(true);
        MarshintineIndustry.BORES.clear();
        MarshintineIndustry.Bore w1 = MarshintineIndustry.bore("1,2,3"); w1.waiting = true;
        MarshintineIndustry.Bore w2 = MarshintineIndustry.bore("4,5,6"); w2.stop = MarshintineIndustry.STOP_WATER;
        check("it asks for power only while boring (not waiting, not stopped)", (boolean) boring.invoke(null, "7,8,9") && !(boolean) boring.invoke(null, "1,2,3") && !(boolean) boring.invoke(null, "4,5,6"));

        // ---- saving ----
        Path tmp = Files.createTempDirectory("bore");
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Bore s1 = MarshintineIndustry.bore("10,60,-4"); s1.depth = 33; s1.scan = 7; s1.ores = 5;
        MarshintineIndustry.Bore s2 = MarshintineIndustry.bore("0,70,0"); s2.depth = 12; s2.stop = MarshintineIndustry.STOP_LAVA;
        MarshintineIndustry.save();
        MarshintineIndustry.BORES.clear();
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Bore l1 = MarshintineIndustry.BORES.get("10,60,-4"), l2 = MarshintineIndustry.BORES.get("0,70,0");
        check("depth, place on the layer, ores and stop are kept (data/bore.txt)", l1 != null && l1.depth == 33 && l1.scan == 7 && l1.ores == 5 && l1.stop == 0 && l2 != null && l2.stop == MarshintineIndustry.STOP_LAVA
                && Files.isRegularFile(MarshintineRealmLayout.dataDir(tmp).resolve("bore.txt")));
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("bore.txt"), "a 1 2\nb x 1 2 3\nc 9999 -5 3 77\n");
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Bore bad = MarshintineIndustry.BORES.get("c");
        check("a damaged bore.txt loads what it can, within bounds", MarshintineIndustry.BORES.size() == 1 && bad.depth == MarshintineIndustry.BORE_DEPTH && bad.scan == 0 && bad.stop == 0);
        check("a broken rig forgets its shaft", MarshintineIndustry.broken("c").isEmpty() && !MarshintineIndustry.BORES.containsKey("c"));
        MarshintineIndustry.open(null);

        // ---- the look ----
        check("its model: a derrick with turning parts", MarshintineIndustry.still(BR).size() >= 10 && !MarshintineIndustry.turning(BR)[0].isEmpty());
        check("its rods reach the foot of its shaft", MarshintineIndustry.rods(5).size() == 12 && MarshintineIndustry.rods(5).get(10)[1] == -80f);
        check("its icon is drawn", opaque(MarshintineIndustry.iconAt(BR, 32)) > 150);
        String g = src("MarshintineIndustry.java");
        check("the game ticks and draws it; the kiln and chests are built (never dug)", g.contains("if (f == BORE) { boreTick(app,") && g.contains("id == BORE) glRotatef(spin, 0, 1, 0)")
                && g.contains("MarshintineChests.isChest(id) || id == CHEST || id == MarshintineGameApp.ROSE_KILN") && g.contains("MarshintineVoidNet.protectedDrive(app.veil.blocks, bx, by, bz)"));
        check("place-keyed (machines keep by place)", src("MarshintineMechanisms.java").contains("MarshintineIndustry.isMachine(full)"));

        System.out.println("V01224BoreRigTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01224 BORE RIG CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
