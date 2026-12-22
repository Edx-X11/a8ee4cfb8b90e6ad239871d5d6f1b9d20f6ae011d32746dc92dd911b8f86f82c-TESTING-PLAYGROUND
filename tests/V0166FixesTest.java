package xyz.etworks.marshintine;

import java.util.Random;

/** v0.1.66: food and tools no longer place as blocks, leaves fall when their tree is cut, a tidier inventory. */
public class V0166FixesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) {
        // ---- placing ----
        check(!MarshintineInputHandler.placesAsBlock(24), "a Highland Apple is never placed as a block");
        for (int id : new int[]{12, 28, 47, 85, 87, 108, 111, 122, 147, 148})
            check(!MarshintineInputHandler.placesAsBlock(id), "item " + id + " (" + MarshintineItemRegistry.get(id).key + ") is not placed as a block");
        for (int id : new int[]{1, 2, 3, 4, 5, 6 + 1, 9, 35, 102})
            check(MarshintineInputHandler.placesAsBlock(id), "block " + id + " still places");
        check(!MarshintineInputHandler.placesAsBlock(0) && !MarshintineInputHandler.placesAsBlock(400), "nothing and high item ids never place");
        check(MarshintineInputHandler.berryGround(1) && MarshintineInputHandler.berryGround(2) && !MarshintineInputHandler.berryGround(3) && !MarshintineInputHandler.berryGround(0),
                "roseberries plant a berry bush on grass or dirt, never on stone or in the air");

        // ---- leaf decay ----
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) w.getOrCreateChunk(x, z);
        int y0 = 400;   // high in the air: nothing generated round it
        tree(w, 0, y0, 0); tree(w, 9, y0, 0);   // two trees whose canopies nearly touch
        int before = leaves(w, 0, y0, 0), beforeB = leaves(w, 9, y0, 0);
        MarshintineLeafDecay.reset();
        Random rng = new Random(5);
        for (int y = y0; y < y0 + 6; y++) { w.setBlock(0, y, 0, (byte) 0); MarshintineLeafDecay.blockBroken(w, 4, 0, y, 0, rng); }
        check(MarshintineLeafDecay.pending() > 0, "cutting the trunk marks its leaves (" + MarshintineLeafDecay.pending() + ")");
        int[] dropped = {0};
        MarshintineLeafDecay.tick(w, 0.2, (x, y, z) -> dropped[0]++);
        check(leaves(w, 0, y0, 0) > before / 2, "the leaves do not all vanish at once");
        for (int i = 0; i < 80; i++) MarshintineLeafDecay.tick(w, 0.1, (x, y, z) -> dropped[0]++);
        int left = leavesNear(w, -3, -3, y0, 2, 3);   // the half of the cut tree's canopy beyond reach of the other trunk
        check(left == 0, "within seven seconds the cut tree's own leaves have fallen (" + left + " left)");
        check(dropped[0] > 0, "fallen leaves give their usual drops (" + dropped[0] + ")");
        check(leaves(w, 9, y0, 0) == beforeB, "the standing tree next to it keeps every leaf (" + leaves(w, 9, y0, 0) + " of " + beforeB + ")");
        check(MarshintineLeafDecay.pending() == 0, "nothing is left waiting");
        // leaves round a stone block broken nearby are not touched
        tree(w, 20, y0, 20); int c0 = leaves(w, 20, y0, 20);
        MarshintineLeafDecay.blockBroken(w, 1, 20, y0 - 1, 20, rng);
        for (int i = 0; i < 80; i++) MarshintineLeafDecay.tick(w, 0.1, null);
        check(leaves(w, 20, y0, 20) == c0, "breaking stone under a tree leaves it alone");
        check(MarshintineLeafDecay.isLeaf(97) && MarshintineLeafDecay.isLog(59), "cherry leaves and Hollow timber count too");

        // ---- the inventory's top row ----
        int col = 40;
        check((BetaMenuSystem.INV_CRAFT_X - 14) % col == 0 && (BetaMenuSystem.INV_OUT_X - 14) % col == 0 && (BetaMenuSystem.INV_ARMOR_X - 14) % col == 0,
                "armour, crafting grid and result sit on the inventory's own columns");
        check(BetaMenuSystem.INV_ARMOR_X + 4 * col <= BetaMenuSystem.INV_CRAFT_X && BetaMenuSystem.INV_CRAFT_X + 2 * col + 36 <= BetaMenuSystem.INV_OUT_X,
                "they do not overlap, with room for the arrow");
        check(BetaMenuSystem.INV_OUT_X + 36 <= 380 - 8 && BetaMenuSystem.INV_CRAFT_Y + 76 < 134 && BetaMenuSystem.INV_CRAFT_Y >= 32,
                "everything fits the panel above the dividing line and below the buttons");

        System.out.println(fails == 0 ? "ALL V0166 CHECKS PASSED (" + n + ")" : fails + " of " + n + " V0166 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void tree(InfiniteChunkWorld w, int x, int y0, int z) {
        for (int y = y0; y < y0 + 6; y++) w.setBlock(x, y, z, (byte) 4);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 3; dy <= 6; dy++)
            if ((dx != 0 || dz != 0 || dy == 6) && dx * dx + dz * dz <= 9 && (w.getBlock(x + dx, y0 + dy, z + dz) & 0xFF) == 0) w.setBlock(x + dx, y0 + dy, z + dz, (byte) 5);
    }

    static int leaves(InfiniteChunkWorld w, int x, int y0, int z) { return leavesNear(w, x - 3, z - 3, y0, 7, 7); }

    static int leavesNear(InfiniteChunkWorld w, int x0, int z0, int y0, int sx, int sz) {
        int c = 0;
        for (int x = x0; x < x0 + sx; x++) for (int z = z0; z < z0 + sz; z++) for (int y = y0; y < y0 + 8; y++) if ((w.getBlock(x, y, z) & 0xFF) == 5) c++;
        return c;
    }
}
