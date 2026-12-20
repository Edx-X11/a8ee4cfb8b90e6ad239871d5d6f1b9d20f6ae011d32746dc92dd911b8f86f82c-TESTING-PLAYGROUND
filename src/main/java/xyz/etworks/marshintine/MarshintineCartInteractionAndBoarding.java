package xyz.etworks.marshintine;

public class MarshintineCartInteractionAndBoarding {

    // Right-click on/near a RailNode to spawn a cart (Cobalt 85 / Chest 27 / Kiln 39) or board/fuel/unload an existing cart
    public static String tryInteractRailOrCart(double px, double py, double pz, float yawDeg, BetaMenuSystem menu, int selectedSlot) {
        if (menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;

        // 1. Check if player is interacting with an existing cart within 4.2 blocks
        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            double dx = c.x - px, dy = c.y - (py + 0.8), dz = c.z - pz;
            if (dx * dx + dy * dy + dz * dz > 4.2 * 4.2) continue;

            // Fuel Furnace Locomotive with Sulfur Stone (96) peat fuel or Rose Torch (13)
            if (c.type == MarshintineMinecartEntity.CartType.FURNACE_LOCOMOTIVE && (heldId == 96 || heldId == 13)) {
                consumeOne(menu, selectedSlot);
                c.fuelSeconds += 90.0f;
                return "[LOCOMOTIVE] STOKED BOILER (+90s STEAM PROPULSION)!";
            }

            // Unload Chest or Apiary Cargo Cart into player inventory
            if (c.type == MarshintineMinecartEntity.CartType.CHEST_CARGO || c.type == MarshintineMinecartEntity.CartType.APIARY_CART) {
                int unloaded = 0;
                for (int i = 0; i < c.cargoIds.length; i++) {
                    if (c.cargoIds[i] > 0 && c.cargoCounts[i] > 0) {
                        menu.addItem((byte) c.cargoIds[i], c.cargoCounts[i]);
                        unloaded += c.cargoCounts[i];
                        c.cargoIds[i] = 0;
                        c.cargoCounts[i] = 0;
                    }
                }
                if (unloaded > 0) {
                    return "[FREIGHT CART] UNLOADED x" + unloaded + " CARGO ITEMS INTO INVENTORY!";
                }
                if (heldId != 0 && heldId != 85) {
                    int cnt = menu.invCounts[selectedSlot];
                    if (MarshintineStationAndLoaderEngine.addCargo(c, heldId, cnt)) {
                        menu.invIds[selectedSlot] = 0;
                        menu.invCounts[selectedSlot] = 0;
                        return "[FREIGHT CART] LOADED x" + cnt + " ITEMS INTO FREIGHT CAR!";
                    }
                }
            }

            // Toggle riding on Passenger Cart (or push it forward if already riding)
            if (!c.playerRiding) {
                MarshintineMinecartEntity.dismountAll();
                c.playerRiding = true;
                return "[RAILWAY] BOARDED MINECART #" + c.id + " (PRESS W/S TO ACCELERATE, SHIFT TO DISMOUNT)!";
            } else {
                double rad = Math.toRadians(yawDeg);
                c.vx = -Math.sin(rad) * 7.5;
                c.vz = Math.cos(rad) * 7.5;
                return "[RAILWAY] KICK-STARTED MINECART #" + c.id + "!";
            }
        }

        // 2. Spawn a new Minecart onto a targeted rail track
        int bx = (int) Math.floor(px - Math.sin(Math.toRadians(yawDeg)) * 2.2);
        int bz = (int) Math.floor(pz + Math.cos(Math.toRadians(yawDeg)) * 2.2);
        int by = (int) Math.floor(py);

        MarshintineRailNetwork.RailNode rail = MarshintineRailNetwork.getRail(bx, by, bz);
        if (rail == null) rail = MarshintineRailNetwork.getRail(bx, by + 1, bz);
        if (rail == null) rail = MarshintineRailNetwork.getRail(bx, by - 1, bz);

        if (rail != null && (heldId == 85 || heldId == 27 || heldId == 39 || heldId == 100)) {
            consumeOne(menu, selectedSlot);
            MarshintineMinecartEntity.CartType cType = MarshintineMinecartEntity.CartType.PASSENGER;
            if (heldId == 27) cType = MarshintineMinecartEntity.CartType.CHEST_CARGO;
            else if (heldId == 39) cType = MarshintineMinecartEntity.CartType.FURNACE_LOCOMOTIVE;
            else if (heldId == 100) cType = MarshintineMinecartEntity.CartType.APIARY_CART;

            MarshintineMinecartEntity.Cart spawned = MarshintineMinecartEntity.spawnCart(cType, rail.x + 0.5, rail.y + 0.08, rail.z + 0.5, yawDeg);
            return "[RAILWAY] PLACED " + cType.name() + " #" + spawned.id + " ON TRACK!";
        }
        return null;
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        if (menu.invCounts[slot] > 0) {
            menu.invCounts[slot]--;
            if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
        }
    }
}