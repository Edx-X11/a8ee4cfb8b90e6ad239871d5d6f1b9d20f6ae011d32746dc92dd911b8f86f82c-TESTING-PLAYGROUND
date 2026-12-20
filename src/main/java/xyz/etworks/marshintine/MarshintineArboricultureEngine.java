package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineArboricultureEngine {

    public static class TreeSpecies {
        public final String id;
        public final String name;
        public final byte leafBlockId;
        public final int fruitItemId;
        public final String fruitName;

        public TreeSpecies(String id, String name, byte leafBlockId, int fruitItemId, String fruitName) {
            this.id = id;
            this.name = name;
            this.leafBlockId = leafBlockId;
            this.fruitItemId = fruitItemId;
            this.fruitName = fruitName;
        }
    }

    public static final List<TreeSpecies> TREES = Arrays.asList(
        new TreeSpecies("SCOTS_PINE",   "Highland Scots Pine",   (byte) 5,  12,  "Resin Pinecones"),
        new TreeSpecies("SILVER_BIRCH", "Loch Silver Birch",     (byte) 5,  40,  "Birch Bark Paper"),
        new TreeSpecies("ROWAN_BERRY",  "Cairngorm Rowan",       (byte) 97, 102, "Crimson Rowanberries"),
        new TreeSpecies("WILD_CHERRY",  "E_DX Rose Sakura",      (byte) 97, 24,  "Blossom Highland Cherries"),
        new TreeSpecies("CHESTNUT",     "Glen Sweet Chestnut",   (byte) 5,  47,  "Roasted Chestnuts"),
        new TreeSpecies("WILD_PLUM",    "Perthshire Damson Plum",(byte) 97, 102, "Sweet Damson Plums"),
        new TreeSpecies("LOCH_WILLOW",  "Weeping Loch Willow",   (byte) 5,  99,  "Willow Wicker Reeds"),
        new TreeSpecies("BOG_EBONY",    "Peat Bog Ebony",        (byte) 5,  85,  "Iron-Hard Bogwood")
    );

    // Grafting action: right-clicking Leaves (5 or 97) with Shears/Highland Shears (79) used as a grafter or Sticks (12) grafts a hybrid sapling & harvests fruit pods!
    public static String tryGraftOrHarvestLeaves(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        byte b = world.getBlock(bx, by, bz);
        if (b != 5 && b != 97) return null;

        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 79 && heldId != 12) return null;

        // Pick a tree species influenced by leaf type & nearby bees/butterflies
        TreeSpecies chosen = (b == 97)
            ? TREES.get(2 + (int) (Math.random() * 4))
            : TREES.get((int) (Math.random() * TREES.size()));

        // Cross-breed leaf block between Highland Leaves (5) and Cherry Blossom Leaves (97)
        if (heldId == 79) {
            byte mutatedLeaf = (b == 5) ? (byte) 97 : (byte) 5;
            world.setBlock(bx, by, bz, mutatedLeaf);
        }

        menu.addItem((byte) chosen.fruitItemId, 1);
        RecipeUnlockJournal.unlock(chosen.name + " (" + chosen.fruitName + ")", "ARBORICULTURE");
        return "[ARBORICULTURE] GRAFTED " + chosen.name.toUpperCase() + " -> HARVESTED " + chosen.fruitName.toUpperCase() + "!";
    }
}