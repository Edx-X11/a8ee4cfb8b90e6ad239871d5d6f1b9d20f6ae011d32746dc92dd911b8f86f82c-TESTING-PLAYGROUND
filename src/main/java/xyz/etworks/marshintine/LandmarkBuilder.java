package xyz.etworks.marshintine;

public final class LandmarkBuilder {
    public static void buildHighlandCottage(InfiniteChunkWorld world, int ox, int oy, int oz) {
        if (world == null || oy < 5 || oy > 110) return;
        // 1. Stone foundation & Timber Plank floor (7x7)
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            world.setBlock(ox + dx, oy - 1, oz + dz, (byte) 3);
            world.setBlock(ox + dx, oy, oz + dz, (byte) 10);
            for (int h = 1; h <= 5; h++) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 0);
        }
        // 2. Walls (height 3) with Timber Log corners & Clear Glass windows
        for (int h = 1; h <= 3; h++) {
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                boolean edgeX = (dx == -3 || dx == 3), edgeZ = (dz == -3 || dz == 3);
                if (!edgeX && !edgeZ) continue;
                if (edgeX && edgeZ) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 4);
                else if (h == 2 && ((dx == 0 && dz == 3) || (dz == 0 && (dx == -3 || dx == 3)))) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 26);
                else world.setBlock(ox + dx, oy + h, oz + dz, (byte) 10);
            }
        }
        // 3. Pitched Timber Plank roof + Rose Crystal finial
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) world.setBlock(ox + dx, oy + 4, oz + dz, (byte) 10);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) world.setBlock(ox + dx, oy + 5, oz + dz, (byte) 10);
        world.setBlock(ox, oy + 6, oz, (byte) 7);

        // 4. Front 2-block Opening Timber Door (North wall dz = -3) & porch Rose Torch
        world.setBlock(ox, oy + 1, oz - 3, (byte) 33);
        world.setBlock(ox, oy + 2, oz - 3, (byte) 33);
        world.setBlock(ox + 1, oy + 2, oz - 4, (byte) 13);

        // 5. Cozy interior: 2-block Highland Bed, Crafting Table, Rose Kiln, Storage Chest & interior Torch
        world.setBlock(ox - 2, oy + 1, oz + 1, (byte) 29);
        world.setBlock(ox - 2, oy + 1, oz + 2, (byte) 31);
        world.setBlock(ox + 2, oy + 1, oz + 2, (byte) 11);
        world.setBlock(ox + 2, oy + 1, oz + 1, (byte) 8);
        world.setBlock(ox + 2, oy + 1, oz, (byte) 14);
        world.setBlock(ox - 2, oy + 2, oz - 2, (byte) 13);
    }

    public static void buildRoseWatchtower(InfiniteChunkWorld world, int ox, int oy, int oz) {
        if (world == null || oy < 5 || oy > 105) return;
        for (int h = 0; h <= 9; h++) {
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                boolean edge = (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                if (h == 0 || h == 5 || h == 9) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 25);
                else if (edge && (Math.abs(dx) == 2 && Math.abs(dz) == 2)) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 3);
                else if (edge && h == 3 && (dx == 0 || dz == 0)) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 26);
                else if (edge) world.setBlock(ox + dx, oy + h, oz + dz, (byte) 3);
                else world.setBlock(ox + dx, oy + h, oz + dz, (byte) 0);
            }
        }
        world.setBlock(ox, oy + 1, oz - 2, (byte) 33);
        world.setBlock(ox, oy + 2, oz - 2, (byte) 33);
        world.setBlock(ox, oy + 10, oz, (byte) 7);
        world.setBlock(ox + 2, oy + 10, oz + 2, (byte) 13);
        world.setBlock(ox - 2, oy + 10, oz - 2, (byte) 13);
    }
}