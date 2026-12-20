package xyz.etworks.marshintine;

public final class BookshelfPowerSystem {
    public static final byte BOOKSHELF = 40;

    // Scans a 5x3x5 perimeter around (tx, ty, tz) for Bookshelves (40) or Rose Crystals (7)
    public static int calculatePower(InfiniteChunkWorld world, int tx, int ty, int tz) {
        if (world == null) return 0;
        int power = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) continue;
                for (int dy = 0; dy <= 2; dy++) {
                    byte b = world.getBlock(tx + dx, ty + dy, tz + dz);
                    if (b == BOOKSHELF) power += 2;
                    else if (b == 7) power += 3; // Rose Crystals also amplify enchanting!
                }
            }
        }
        return Math.min(15, power);
    }
}