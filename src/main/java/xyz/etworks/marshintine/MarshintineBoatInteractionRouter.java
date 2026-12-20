package xyz.etworks.marshintine;

public class MarshintineBoatInteractionRouter {

    public static String tryInteractWaterOrBoat(InfiniteChunkWorld world, double px, double py, double pz, float yawDeg, BetaMenuSystem menu, int selectedSlot, boolean sneaking) {
        if (world == null || menu == null) return null;

        // 1. Check nearby Boat within 4.2 blocks
        for (MarshintineBoatEntity.Boat b : MarshintineBoatEntity.BOATS) {
            double dx = b.x - px, dy = b.y - (py + 0.6), dz = b.z - pz;
            if (dx * dx + dy * dy + dz * dz > 4.2 * 4.2) continue;

            if (sneaking && b.hull.hasCargoHold) {
                String cargoMsg = MarshintinePierMooringAndCargo.tryTransferBoatCargo(b, menu, selectedSlot);
                if (cargoMsg != null) return cargoMsg;
            }
            if (b.playerAboard && b.hull.hasWindSail) {
                b.sailHoisted = !b.sailHoisted;
                return b.sailHoisted ? "[SAILING] HOISTED E_DX ROSE WIND SAIL!" : "[SAILING] FURLED WIND SAIL.";
            }
            if (!b.playerAboard) {
                MarshintineBoatEntity.disembarkAll();
                b.moored = false;
                b.playerAboard = true;
                return "[SAILING] BOARDED " + b.hull.title.toUpperCase() + " (W/A/S/D TO SAIL, SHIFT TO DISEMBARK)!";
            }
        }

        // 2. Launch a new Boat onto Loch Water (6) using Planks (10), Cherry Leaves (97), Chest (14), Heather Wool (30), or Cobalt (85)
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        MarshintineBoatTypes.HullType chosenHull = null;
        if (heldId == 10) chosenHull = MarshintineBoatTypes.HullType.HIGHLAND_ROWBOAT;
        else if (heldId == 97) chosenHull = MarshintineBoatTypes.HullType.CHERRY_SKIFF;
        else if (heldId == 14) chosenHull = MarshintineBoatTypes.HullType.CRAFTER_CHEST_BOAT;
        else if (heldId == 30) chosenHull = MarshintineBoatTypes.HullType.LOCH_SAIL_SLOOP;
        else if (heldId == 85) chosenHull = MarshintineBoatTypes.HullType.FROST_ICEBREAKER;
        if (chosenHull == null) return null;

        double rad = Math.toRadians(yawDeg);
        for (double d = 1.5; d <= 6.0; d += 0.5) {
            int bx = (int) Math.floor(px - Math.sin(rad) * d);
            int by = (int) Math.floor(py);
            int bz = (int) Math.floor(pz + Math.cos(rad) * d);
            if (world.getBlock(bx, by, bz) == 6 || world.getBlock(bx, by - 1, bz) == 6) {
                if (menu.invCounts[selectedSlot] > 0) {
                    menu.invCounts[selectedSlot]--;
                    if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
                }
                MarshintineBoatEntity.Boat spawned = MarshintineBoatEntity.spawnBoat(chosenHull, bx + 0.5, by + 0.2, bz + 0.5, yawDeg);
                return "[SAILING] LAUNCHED " + spawned.hull.title.toUpperCase() + " ONTO LOCH WATER!";
            }
        }
        return null;
    }
}