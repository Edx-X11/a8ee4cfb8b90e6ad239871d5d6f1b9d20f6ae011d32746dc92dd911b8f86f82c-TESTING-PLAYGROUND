package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineDungeonTrapAndPuzzle {

    public static final Set<String> SOLVED_BRAZIERS = ConcurrentHashMap.newKeySet();

    public static void reset() {
        SOLVED_BRAZIERS.clear();
    }

    // Lighting an underground Slate Wall (66) brazier (Y <= 44) with Rose Torch (13) unlocks a hidden dungeon cache!
    public static String trySolveUndergroundBrazier(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null || by > 44) return null;
        if (world.getBlock(bx, by, bz) != 66 || (menu.invIds[selectedSlot] & 0xFFFF) != 13) return null;

        String k = bx + "," + by + "," + bz;
        if (SOLVED_BRAZIERS.contains(k)) return null;

        SOLVED_BRAZIERS.add(k);
        if (world.getBlock(bx, by + 1, bz) == 0) {
            world.setBlock(bx, by + 1, bz, (byte) 49); // Ignites Crystal Lamp
        }
        menu.addItem((byte) 86, 2); // 2x Highland Amethyst
        return "[DUNGEON PUZZLE] LIT ANCIENT BRAZIER -> UNCOVERED 2x HIGHLAND AMETHYST!";
    }
}