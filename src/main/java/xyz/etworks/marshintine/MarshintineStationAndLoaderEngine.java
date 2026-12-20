package xyz.etworks.marshintine;

public class MarshintineStationAndLoaderEngine {

    public static void processStationInteractions(InfiniteChunkWorld world, MarshintineMinecartEntity.Cart cart, float dt) {
        if (world == null || cart == null) return;
        int bx = (int) Math.floor(cart.x);
        int by = (int) Math.floor(cart.y);
        int bz = (int) Math.floor(cart.z);

        MarshintineRailNetwork.RailNode node = MarshintineRailNetwork.getRail(bx, by, bz);
        if (node == null) return;

        // Station Stop rail brakes unpowered carts smoothly and transfers cargo with adjacent Storage Chests (14)
        if (node.kind == MarshintineRailNetwork.RailKind.STATION_STOP) {
            boolean signalOverride = MarshintineSignalGraph.isPowered(bx, by, bz) || MarshintineSignalGraph.isPowered(bx, by - 1, bz);
            if (!signalOverride) {
                cart.vx *= 0.65;
                cart.vz *= 0.65;
            } else if (Math.hypot(cart.vx, cart.vz) < 1.0) {
                // Signal pulse dispatches stationary train!
                double rad = Math.toRadians(cart.yaw);
                cart.vx = -Math.sin(rad) * 6.5;
                cart.vz = Math.cos(rad) * 6.5;
            }

            // Apiary Cart auto-harvests nearby Apiaries when stopped at a Highland Station!
            if (cart.type == MarshintineMinecartEntity.CartType.APIARY_CART && Math.random() < dt * 0.5) {
                for (MarshintineApiaryEngine.ApiaryHive h : MarshintineApiaryEngine.APIARIES.values()) {
                    if (Math.abs(h.x - bx) <= 5 && Math.abs(h.z - bz) <= 5 && h.storedHoneyDrops > 0) {
                        addCargo(cart, 102, h.storedHoneyDrops);
                        h.storedHoneyDrops = 0;
                    }
                }
            }
        }
    }

    public static boolean addCargo(MarshintineMinecartEntity.Cart cart, int itemId, int count) {
        for (int i = 0; i < cart.cargoIds.length; i++) {
            if (cart.cargoIds[i] == itemId && cart.cargoCounts[i] < 64) {
                int add = Math.min(count, 64 - cart.cargoCounts[i]);
                cart.cargoCounts[i] += add;
                count -= add;
                if (count <= 0) return true;
            }
        }
        for (int i = 0; i < cart.cargoIds.length; i++) {
            if (cart.cargoIds[i] == 0) {
                cart.cargoIds[i] = itemId;
                cart.cargoCounts[i] = Math.min(64, count);
                return true;
            }
        }
        return false;
    }
}