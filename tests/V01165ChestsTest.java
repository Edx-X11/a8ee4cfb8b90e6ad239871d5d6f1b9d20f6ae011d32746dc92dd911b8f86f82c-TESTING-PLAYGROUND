package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.165 Chests in the round: facing, double chests, lids. */
public class V01165ChestsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    static final Map<Long, int[]> W = new HashMap<>();
    static long k(int x, int y, int z) { return ((long) x << 40) ^ ((long) y << 20) ^ z; }
    static final MarshintineChests.Cells CELLS = new MarshintineChests.Cells() {
        public int id(int x, int y, int z) { int[] c = W.get(k(x, y, z)); return c == null ? 0 : c[0]; }
        public int meta(int x, int y, int z) { int[] c = W.get(k(x, y, z)); return c == null ? 0 : c[1]; }
        public void setMeta(int x, int y, int z, int m) { int[] c = W.get(k(x, y, z)); if (c != null) c[1] = m; }
    };
    static void put(int x, int y, int z, double yaw) { int m = MarshintineChests.place(CELLS, x, y, z, yaw); W.put(k(x, y, z), new int[]{14, m}); }

    public static void main(String[] a) throws Exception {
        // facing: placed looking north (yaw 0), its front faces south, to you
        put(0, 0, 0, 0);
        int m0 = CELLS.meta(0, 0, 0);
        check("a chest's front turns to whoever places it", MarshintineChests.facing(m0) == 2 && !MarshintineChests.joined(m0));
        // a second chest to its right (as you look at it: looking north, your right is east, +x... but the chest faces south, its right as you face it is +x)
        put(1, 0, 0, 0);
        int m1 = CELLS.meta(1, 0, 0); m0 = CELLS.meta(0, 0, 0);
        check("a chest beside one facing the same way joins it", MarshintineChests.joined(m0) && MarshintineChests.joined(m1));
        int[] p = MarshintineChests.partner(CELLS, 0, 0, 0), q = MarshintineChests.partner(CELLS, 1, 0, 0);
        check("each half knows the other", p != null && p[0] == 1 && q != null && q[0] == 0);
        // the halves' bodies run out to meet: in world terms the inner edges reach the shared boundary
        float[] b0 = MarshintineChests.body(m0), b1 = MarshintineChests.body(m1);
        check("the halves' bodies run out to meet each other", (b0[3] == 16 && b1[0] == 0) || (b0[0] == 0 && b1[3] == 16));
        // the model is drawn front-south and turned: facing south means no turn, so the halves meet at x = 1
        check("the left half (west) reaches its east edge", b0[3] == 16 && b0[0] == 1);
        float[] l0 = MarshintineChests.latch(m0), l1 = MarshintineChests.latch(m1);
        check("their latch sits on the seam between them", l0[3] == 16 && l1[0] == 0);
        check("a single chest's latch is in its middle", MarshintineChests.latch(2)[0] == 7);
        // a third chest beside the pair stays single
        put(2, 0, 0, 0);
        check("a third chest beside a pair stays single", !MarshintineChests.joined(CELLS.meta(2, 0, 0)));
        // facing another way: no joining
        put(5, 0, 0, 90); put(6, 0, 0, 0);
        check("chests facing different ways don't join", !MarshintineChests.joined(CELLS.meta(5, 0, 0)) && !MarshintineChests.joined(CELLS.meta(6, 0, 0)));
        // behind or in front never joins
        put(10, 0, 0, 0); put(10, 0, 1, 0);
        check("a chest behind or in front doesn't join", !MarshintineChests.joined(CELLS.meta(10, 0, 0)) && !MarshintineChests.joined(CELLS.meta(10, 0, 1)));
        // breaking one half
        int mb = CELLS.meta(1, 0, 0);
        W.remove(k(1, 0, 0)); MarshintineChests.broken(CELLS, 1, 0, 0, mb);
        check("breaking one half leaves a single chest", !MarshintineChests.joined(CELLS.meta(0, 0, 0)) && MarshintineChests.facing(CELLS.meta(0, 0, 0)) == 2);
        put(1, 0, 0, 0);
        check("a chest set back between two singles joins one of them", MarshintineChests.joined(CELLS.meta(1, 0, 0)) && (MarshintineChests.joined(CELLS.meta(0, 0, 0)) ^ MarshintineChests.joined(CELLS.meta(2, 0, 0))));
        // every facing pairs correctly (the partner is beside, not ahead)
        boolean all = true;
        for (int yaw = 0; yaw < 360; yaw += 90) {
            W.clear(); put(0, 0, 0, yaw);
            int f = MarshintineChests.facing(CELLS.meta(0, 0, 0)), r = MarshintineChests.rightOf(f);
            int nx = MarshintineChests.DX[r], nz = MarshintineChests.DZ[r];
            put(nx, 0, nz, yaw);
            int[] pp = MarshintineChests.partner(CELLS, 0, 0, 0);
            all &= pp != null && pp[0] == nx && pp[2] == nz && (r & 1) != (f & 1);
        }
        check("pairs join side by side in every facing", all);
        // lids
        W.clear(); put(3, 0, 3, 0); put(4, 0, 3, 0);
        MarshintineChests.tick(CELLS, null, new int[]{3, 0, 3}, 0.1f);
        check("opening a chest raises its lid", MarshintineChests.lidUp(3, 0, 3));
        check("and its partner's", MarshintineChests.lidUp(4, 0, 3));
        for (int i = 0; i < 10; i++) MarshintineChests.tick(CELLS, null, new int[]{3, 0, 3}, 0.1f);
        check("the lid opens all the way", MarshintineChests.LIDS.get(MarshintineChests.key(3, 0, 3))[0] == 1f);
        for (int i = 0; i < 10; i++) MarshintineChests.tick(CELLS, null, null, 0.1f);
        check("closing lets both lids fall shut", !MarshintineChests.lidUp(3, 0, 3) && !MarshintineChests.lidUp(4, 0, 3));
        MarshintineChests.tick(CELLS, null, new int[]{3, 0, 3}, 0.1f);
        W.remove(k(3, 0, 3));
        MarshintineChests.tick(CELLS, null, null, 0.05f);
        check("a broken chest's lid is forgotten", !MarshintineChests.lidUp(3, 0, 3));
        check("keys round-trip for negative places", MarshintineChests.kx(MarshintineChests.key(-37, -12, 999)) == -37 && MarshintineChests.ky(MarshintineChests.key(-37, -12, 999)) == -12 && MarshintineChests.kz(MarshintineChests.key(-37, -12, -999)) == -999);
        check("the lid sits on the body", MarshintineChests.lidBox(2)[1] == MarshintineChests.body(2)[4]);

        System.out.println("== V01165ChestsTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
