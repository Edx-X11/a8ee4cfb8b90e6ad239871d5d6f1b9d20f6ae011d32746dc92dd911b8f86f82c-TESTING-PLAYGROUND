package xyz.etworks.marshintine;

public class MarshintineShippingAndMarket {

    public static int shippedCropPoints = 0;
    public static int marketCycleIndex = 0;

    private static final int[] MARKET_OFFER_IDS = { 87, 86, 85, 82, 93 };
    private static final String[] MARKET_OFFER_NAMES = {
        "Rose Gold Ingot (87)",
        "Highland Amethyst (86)",
        "Cobalt Ingot (85)",
        "Highland Lantern (82)",
        "Rose Gold Vitality Charm (93)"
    };

    public static void reset() {
        shippedCropPoints = 0;
        marketCycleIndex = 0;
    }

    // Shipping Bin action: right-clicking a Chest (27) while Sneaking/Crouching ships farm produce for Market Points!
    public static String tryShipHeldProduce(BetaMenuSystem menu, int selectedSlot) {
        if (menu == null || selectedSlot < 0 || selectedSlot >= menu.invIds.length) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        int count = menu.invCounts[selectedSlot];
        if (count <= 0) return null;

        int unitValue = 0;
        if (heldId == 102) unitValue = 2;      // Sweet Roseberries
        else if (heldId == 47) unitValue = 4;  // Golden Highland Roast / Loaf
        else if (heldId == 99) unitValue = 1;  // Loch Sugar Reeds
        else if (heldId == 24) unitValue = 3;  // Highland Apple
        else if (heldId == 46) unitValue = 3;  // Fresh Loch Trout
        else if (heldId == 100) unitValue = 1; // Heather Barley Bundle

        if (unitValue == 0) return null;

        int earned = unitValue * count;
        shippedCropPoints += earned;
        menu.invIds[selectedSlot] = 0;
        menu.invCounts[selectedSlot] = 0;

        // Automatically redeem every 16 Shipping Points for a Highland Market Reward!
        int rewardItem = 0;
        String rewardLabel = "";
        if (shippedCropPoints >= 16) {
            shippedCropPoints -= 16;
            rewardItem = MARKET_OFFER_IDS[marketCycleIndex % MARKET_OFFER_IDS.length];
            rewardLabel = MARKET_OFFER_NAMES[marketCycleIndex % MARKET_OFFER_NAMES.length];
            marketCycleIndex++;
            menu.addItem((byte) rewardItem, 1);
            return "SHIPPED x" + count + " (+" + earned + " PTS) -> MARKET DELIVERY: " + rewardLabel + "!";
        }
        return "SHIPPED x" + count + " (+" + earned + " PTS | " + shippedCropPoints + "/16 TO NEXT MARKET DELIVERY)";
    }
}