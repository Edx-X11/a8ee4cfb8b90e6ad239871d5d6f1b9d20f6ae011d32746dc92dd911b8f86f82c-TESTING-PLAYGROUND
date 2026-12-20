package xyz.etworks.marshintine;

public class MarshintineWanderingMerchantEngine {

    public static float visitCooldown = 45.0f;

    public static void reset() {
        visitCooldown = 45.0f;
    }

    public static String spawnMerchantNear(InfiniteChunkWorld world, double px, double py, double pz) {
        double ang = Math.random() * Math.PI * 2.0;
        double mx = px + Math.cos(ang) * 9.0;
        double mz = pz + Math.sin(ang) * 9.0;
        int bx = (int) Math.floor(mx);
        int bz = (int) Math.floor(mz);
        int my = (int) Math.floor(py);

        if (world != null) {
            for (int y = 110; y >= 50; y--) {
                byte b = world.getBlock(bx, y, bz);
                if (b != 0 && b != 6 && b != 100 && b != 101) {
                    my = y + 1;
                    break;
                }
            }
        }

        MarshintineVillagerEntity.Villager m = MarshintineVillagerEntity.spawnVillager(
            MarshintineVillagerProfessions.Profession.MERCHANT, bx + 0.5, my, bz + 0.5
        );
        if (m == null) return "[WANDERING MERCHANT] NOBODY CAME (VILLAGERS ARE NOT IN THE GAME YET)";
        m.isWanderingMerchant = true;
        return "[WANDERING MERCHANT] PEDDLER " + m.name.toUpperCase() + " ARRIVED AT (" + bx + ", " + my + ", " + bz + ")!";
    }

    public static void tick(float dt, InfiniteChunkWorld world, double px, double py, double pz) {
        visitCooldown -= dt;
        if (visitCooldown > 0f) return;
        visitCooldown = 360.0f;

        boolean hasMerchant = false;
        for (MarshintineVillagerEntity.Villager v : MarshintineVillagerEntity.VILLAGERS) {
            if (v.isWanderingMerchant) { hasMerchant = true; break; }
        }
        if (!hasMerchant && MarshintineVillagerEntity.VILLAGERS.size() < 20) {
            spawnMerchantNear(world, px, py, pz);
        }
    }
}