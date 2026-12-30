package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.218 Timber Staging: a climbable scaffold with a reach of six. */
public class V01218StagingTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }

    /** A little test world: ground (solid) at y < 0 everywhere, staging where put. */
    static final class W implements MarshintineStaging.World {
        final Map<String, Integer> metas = new HashMap<>(); final Set<String> solid = new HashSet<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        public int flat(int x, int y, int z) { return metas.containsKey(k(x, y, z)) ? MarshintineStaging.STAGING : 0; }
        public int meta(int x, int y, int z) { return metas.getOrDefault(k(x, y, z), 0); }
        public boolean holds(int x, int y, int z) { return y < 0 || solid.contains(k(x, y, z)); }
        public void setMeta(int x, int y, int z, int m) { if (metas.containsKey(k(x, y, z))) metas.put(k(x, y, z), m); }
        public void remove(int x, int y, int z) { metas.remove(k(x, y, z)); }
        boolean put(int x, int y, int z) { int d = MarshintineStaging.distanceFor(this, x, y, z); if (d > MarshintineStaging.REACH) return false; metas.put(k(x, y, z), MarshintineStaging.meta(d, false)); MarshintineStaging.settle(this, x, y, z); return true; }
        boolean has(int x, int y, int z) { return metas.containsKey(k(x, y, z)); }
        int dist(int x, int y, int z) { return MarshintineStaging.distance(meta(x, y, z)); }
    }

    public static void main(String[] args) throws Exception {
        int S = MarshintineStaging.STAGING;
        check("id 1271, registered, flattened, a model on the walk-through carrier", S == 1271 && MarshintineItemRegistry.LAST_EXTRA >= 1271 && MarshintineItemRegistry.get(S) != null
                && "TIMBER STAGING".equals(MarshintineItemRegistry.get(S).displayName) && MarshintineFlatBlocks.isFlat(S) && MarshintineLarder.isModel(S) && MarshintineCozy.owns(S)
                && MarshintineFlatBlocks.carrier(S) == 230 && !MarshintineBlockProps.hasCollision(230));
        check("recipe: six sticks and a rope coil make six", Arrays.equals(craft(new int[]{12, 371, 12, 12, 0, 12, 12, 0, 12}), new int[]{S, 6}));
        check("recipe needs the coil", craft(new int[]{12, 0, 12, 12, 0, 12, 12, 0, 12}) == null || craft(new int[]{12, 0, 12, 12, 0, 12, 12, 0, 12})[0] != S);
        boolean small = true; for (int d = 0; d <= 7; d++) for (boolean f : new boolean[]{false, true}) { int m = MarshintineStaging.meta(d, f); if (m >= 32 || MarshintineDecor.mountKind(230, m) != 0 || MarshintineStaging.distance(m) != d || MarshintineStaging.floating(m) != f) small = false; }
        check("states stay below 32 (never a wall mount) and read back", small);

        W w = new W();
        check("on the ground: distance 0", w.put(0, 0, 0) && w.dist(0, 0, 0) == 0);
        for (int y = 1; y <= 3; y++) w.put(0, y, 0);
        check("a column keeps distance 0", w.dist(0, 3, 0) == 0);
        boolean arm = true; for (int x = 1; x <= 6; x++) if (!w.put(x, 3, 0) || w.dist(x, 3, 0) != x) arm = false;
        check("an arm reaches six out, counting up", arm);
        check("the seventh won't go up", !w.put(7, 3, 0) && !w.has(7, 3, 0));
        check("arm pieces hang (a frame underneath), the column's don't", MarshintineStaging.floating(w.meta(4, 3, 0)) && !MarshintineStaging.floating(w.meta(0, 3, 0)));
        check("a piece on an arm piece takes its distance", w.put(6, 4, 0) && w.dist(6, 4, 0) == 6 && !MarshintineStaging.floating(w.meta(6, 4, 0)));
        check("nothing beside or below: nothing carries it", MarshintineStaging.distanceFor(w, 20, 5, 20) >= MarshintineStaging.FAR);

        W g = new W(); for (int y = 0; y <= 2; y++) g.put(0, y, 0); for (int x = 1; x <= 4; x++) g.put(x, 2, 0); for (int y = 0; y <= 1; y++) g.put(5, y, 0); g.put(5, 2, 0);
        check("a second column brings its top to 0", g.dist(5, 2, 0) == 0 && g.dist(4, 2, 0) == 1);
        g.remove(0, 0, 0); List<int[]> fell = MarshintineStaging.settle(g, 0, 0, 0);
        check("break the first column's foot: its pieces come down, the rest is carried by the second", !g.has(0, 1, 0) && !g.has(0, 2, 0) && g.has(1, 2, 0) && g.dist(1, 2, 0) == 4 && fell.size() == 2);
        W h = new W(); h.put(0, 0, 0); for (int x = 1; x <= 6; x++) h.put(x, 0, 0); h.solid.clear();
        for (int y = 1; y <= 2; y++) h.put(3, y, 0);
        h.remove(0, 0, 0); fell = MarshintineStaging.settle(h, 0, 0, 0);
        check("pieces on the ground stand by themselves", h.has(1, 0, 0) && h.dist(1, 0, 0) == 0 && fell.isEmpty());
        W f = new W(); f.put(0, 0, 0); f.put(0, 1, 0); for (int x = 1; x <= 5; x++) f.put(x, 1, 0); f.put(5, 2, 0); f.put(5, 3, 0);
        f.remove(2, 1, 0); fell = MarshintineStaging.settle(f, 2, 1, 0);
        check("cut an arm: the far end and what stands on it come down, highest first", !f.has(3, 1, 0) && !f.has(5, 3, 0) && f.has(1, 1, 0) && fell.size() == 5 && fell.get(0)[1] >= fell.get(fell.size() - 1)[1]);

        MarshintineStaging.feet = 4.0; MarshintineStaging.sneaking = false;
        check("the deck holds feet that start on it", MarshintineStaging.deckHits(3, 3.97, 5.77));
        MarshintineStaging.sneaking = true;
        check("sneaking drops through", !MarshintineStaging.deckHits(3, 3.97, 5.77));
        MarshintineStaging.sneaking = false; MarshintineStaging.feet = 3.5;
        check("climbing up through it is free", !MarshintineStaging.deckHits(3, 3.6, 5.4));
        check("its sides are walked through", !MarshintineStaging.deckHits(3, 3.0, 4.8) || MarshintineStaging.feet < 4);
        check("Jump climbs, Sneak climbs down, falling is slowed", MarshintineStaging.climbVy(-1, true, false) > 2 && MarshintineStaging.climbVy(-9, false, true) == MarshintineStaging.CLIMB_DOWN && MarshintineStaging.climbVy(-9, false, false) == MarshintineStaging.MAX_FALL);

        boolean inside = true; for (int m : new int[]{0, 1, MarshintineStaging.meta(3, true), MarshintineStaging.meta(6, false)}) for (float[] q : MarshintineStaging.parts(m)) for (int i = 0; i < 6; i++) if (q[i] < -0.3f || q[i] > 16.3f) inside = false;
        check("the model stays in its block", inside);
        check("a hanging piece shows a frame underneath", MarshintineStaging.parts(MarshintineStaging.meta(2, true)).size() == MarshintineStaging.parts(MarshintineStaging.meta(2, false)).size() + 4);
        check("drawn the same way round whatever its state", planksAlongX(MarshintineStaging.meta(0, false)) && planksAlongX(MarshintineStaging.meta(4, true)));
        check("an icon", opaque(MarshintineStaging.iconAt(S, 64)) > 500);

        InfiniteChunkWorld cw = new InfiniteChunkWorld();
        cw.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 99L));
        InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(0, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y <= 64; y++) ch.set(x, y, z, (byte) 3);
        cw.chunks.put(InfiniteChunkWorld.key(0, 0), ch);
        MarshintineStaging.World real = MarshintineStaging.of(cw);
        cw.setBlockId(4, 65, 4, S); cw.setMeta(4, 65, 4, MarshintineStaging.meta(0, false));
        for (int x = 5; x <= 11; x++) { cw.setBlockId(x, 65, 4, S); cw.setMeta(x, 65, 4, MarshintineStaging.meta(0, false)); }
        cw.setBlockId(4, 66, 4, S); cw.setMeta(4, 66, 4, 0);
        check("in the real world: the ground holds, an unloaded place holds, a staging piece doesn't", real.holds(4, 64, 4) && real.holds(40, 64, 40) && !real.holds(4, 65, 4) && !real.holds(4, 67, 4));
        for (int x = 4; x <= 11; x++) cw.setBlock(x, 64, 4, 0);   /* dig the ground out under the row */
        cw.setBlock(4, 64, 4, 3);
        List<int[]> down = MarshintineStaging.settle(real, 5, 65, 4);
        check("in the real world: pieces past six out come down and leave air", down.size() == 1 && cw.getFlatIfLoaded(11, 65, 4) == 0 && cw.getBlockIfLoaded(11, 65, 4) == 0 && cw.getFlatIfLoaded(10, 65, 4) == S
                && MarshintineStaging.distance(cw.getMeta(10, 65, 4)) == 6 && MarshintineStaging.floating(cw.getMeta(10, 65, 4)) && !MarshintineStaging.floating(cw.getMeta(4, 66, 4)));

        String app = src("MarshintineGameApp.java");
        check("only the deck collides", app.contains("(b & 0xFF) == MarshintineStaging.CARRIER && chunkWorld.getFlatIfLoaded(bx, by, bz) == MarshintineStaging.STAGING) { if (MarshintineStaging.deckHits(by, y, y + 1.80)) return true; continue; }"));
        check("climbing, placing and settling are wired", app.contains("inStaging ? MarshintineStaging.climbVy(") && app.contains("return MarshintineStaging.place(this);") && app.contains("MarshintineStaging.tick(this);"));
        check("a break settles staging nearby", src("MarshintineMachinesGlue.java").contains("MarshintineStaging.dirty(x, y, z);"));
        check("meshed as a model", src("MarshintineMeshBuilder.java").contains("MarshintineStaging.owns(s.extLocal(lx, y, lz))"));
        check("items.rbis and IDS.md", Files.readString(Paths.get("data/marshintine_items.rbis")).contains("{ id: 1271, key: \"timber_staging\"") && Files.readString(Paths.get("IDS.md")).contains("| 1271 | timber_staging |"));

        System.out.println("V01218StagingTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01218 STAGING CHECKS PASSED");
        System.exit(0);
    }

    /** After the mesh's turn, the deck's planks (the 4 boxes 14.4..15.8 high, 10 long) run along x. */
    static boolean planksAlongX(int meta) {
        int f = ((meta & 3) - 2) & 3, n = 0;
        for (float[] q : MarshintineStaging.parts(meta)) {
            if (Math.abs(q[1] - 14.4f) > 0.01f) continue;
            float[] t = MarshintineMeshBuilder.turn16(f, q[0], q[1], q[2], q[3], q[4], q[5]);
            if (t[3] - t[0] > 0.5f && t[5] - t[2] < 0.2f) n++;
        }
        return n == 4;
    }
}
