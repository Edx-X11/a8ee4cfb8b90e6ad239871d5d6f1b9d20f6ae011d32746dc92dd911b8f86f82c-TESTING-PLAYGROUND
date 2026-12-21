package xyz.etworks.marshintine;

public class MarshintinePierMooringAndCargo {

    // Right-click a Timber Fence (65) on a pier while near a Boat to moor/unmoor it cleanly
    public static String tryMoorNearestBoat(InfiniteChunkWorld world, int bx, int by, int bz) {
        if (world == null || world.getBlock(bx, by, bz) != 65) return null;
        for (MarshintineBoatEntity.Boat b : MarshintineBoatEntity.BOATS) {
            if (Math.hypot(b.x - (bx + 0.5), b.z - (bz + 0.5)) <= 4.5) {
                b.moored = !b.moored;
                return b.moored
                    ? "[LOCH PIER] MOORED " + b.hull.title.toUpperCase() + " TO PIER POST!"
                    : "[LOCH PIER] UNMOORED " + b.hull.title.toUpperCase() + " - READY TO SAIL!";
            }
        }
        return null;
    }

    public static String tryTransferBoatCargo(MarshintineBoatEntity.Boat b, BetaMenuSystem menu, int selectedSlot) {
        if (!b.hull.hasCargoHold || menu == null) return null;
        int unloaded = 0;
        for (int i = 0; i < b.holdIds.length; i++) {
            if (b.holdIds[i] > 0 && b.holdCounts[i] > 0) {
                menu.giveOrDrop(b.holdIds[i], b.holdCounts[i]);
                unloaded += b.holdCounts[i];
                b.holdIds[i] = 0;
                b.holdCounts[i] = 0;
            }
        }
        if (unloaded > 0) return "[CARGO BOAT] UNLOADED x" + unloaded + " ITEMS FROM SHIP HOLD!";

        int held = menu.invIds[selectedSlot] & 0xFFFF;
        int cnt = menu.invCounts[selectedSlot];
        if (held != 0 && cnt > 0) {
            for (int i = 0; i < b.holdIds.length; i++) {
                if (b.holdIds[i] == 0) {
                    b.holdIds[i] = held;
                    b.holdCounts[i] = cnt;
                    menu.invIds[selectedSlot] = 0;
                    menu.invCounts[selectedSlot] = 0;
                    return "[CARGO BOAT] STOWED x" + cnt + " ITEMS IN SHIP HOLD!";
                }
            }
        }
        return null;
    }
}