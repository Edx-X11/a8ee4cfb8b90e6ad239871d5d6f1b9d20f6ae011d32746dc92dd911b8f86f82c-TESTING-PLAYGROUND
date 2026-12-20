package xyz.etworks.marshintine;

public final class CraftingTweaksEngine {
    // Rotate 2x2 or 3x3 crafting grid clockwise
    public static void rotateGrid(int[] ids, int[] counts, int size) {
        if (size == 2) {
            int tId = ids[0]; int tCnt = counts[0];
            ids[0] = ids[2]; counts[0] = counts[2];
            ids[2] = ids[3]; counts[2] = counts[3];
            ids[3] = ids[1]; counts[3] = counts[1];
            ids[1] = tId; counts[1] = tCnt;
        } else if (size == 3) {
            int[] map = {6, 3, 0, 7, 4, 1, 8, 5, 2};
            int[] nIds = new int[9]; int[] nCnts = new int[9];
            for (int i = 0; i < 9; i++) { nIds[i] = ids[map[i]]; nCnts[i] = counts[map[i]]; }
            System.arraycopy(nIds, 0, ids, 0, 9);
            System.arraycopy(nCnts, 0, counts, 0, 9);
        }
    }

    // Balance matching item stacks evenly across occupied crafting slots
    public static void balanceGrid(int[] ids, int[] counts) {
        for (int i = 0; i < ids.length; i++) {
            int target = ids[i];
            if (target == 0 || counts[i] <= 0) continue;
            int total = 0, slots = 0;
            for (int j = 0; j < ids.length; j++) {
                if (ids[j] == target && counts[j] > 0) { total += counts[j]; slots++; }
            }
            if (slots > 1) {
                int base = total / slots, rem = total % slots;
                for (int j = 0; j < ids.length; j++) {
                    if (ids[j] == target && counts[j] > 0) {
                        counts[j] = base + (rem-- > 0 ? 1 : 0);
                    }
                }
            }
        }
    }

    // Quick-compress 9 Planks/Stone/Crystal -> 1 Block or unpack 1 Block -> 9 items
    public static boolean compressHeldStack(BetaMenuSystem menu, int slot) {
        int id = menu.invIds[slot]; int cnt = menu.invCounts[slot];
        if (id == 0 || cnt <= 0) return false;
        if (id == 10 && cnt >= 4) { menu.invCounts[slot] -= 4; if (menu.invCounts[slot] == 0) menu.invIds[slot] = 0; menu.addItem((byte) 11, 1); return true; }
        if (id == 12 && cnt >= 2) { menu.invCounts[slot] -= 2; if (menu.invCounts[slot] == 0) menu.invIds[slot] = 0; menu.addItem((byte) 10, 1); return true; }
        return false;
    }
}