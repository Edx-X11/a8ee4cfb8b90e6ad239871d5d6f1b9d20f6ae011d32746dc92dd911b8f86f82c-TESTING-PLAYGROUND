package xyz.etworks.marshintine;

public class MarshintineAutoCrafterNode {

    // When a pipe delivers items into a Tinker Station (88), automatically refines/crafts high-tier goods!
    public static int[] transformDeliveredItem(int itemId, int count) {
        if (itemId == 99) return new int[]{40, count};      // Sugar Reeds -> Paper
        if (itemId == 46) return new int[]{47, count};      // Raw Loch Trout -> Golden Highland Roast
        if (itemId == 83) return new int[]{85, count};      // Deep Cobalt Ore -> Cobalt Ingot
        if (itemId == 84) return new int[]{86, count * 2};  // Deep Amethyst Ore -> 2x Highland Amethyst
        return new int[]{itemId, count};
    }
}