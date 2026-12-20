package xyz.etworks.marshintine;

public class MarshintineMineshaftRailGen {

    // Scans vaulted subterranean mineshaft tunnels (Y = -70..-10) and lays pre-built timber-iron tracks + booster ties
    public static void populateMineshaftRails(InfiniteChunkWorld.Chunk c, long worldSeed) {
        if (c == null) return;
        int cx = c.cx, cz = c.cz;
        long h = worldSeed ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ 0x5241494C53L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 31);

        if ((Math.abs(h) % 4) != 0) return;

        int lane = 4 + (int) (Math.abs(h >> 8) % 8);
        boolean eastWest = ((h >> 16) & 1L) == 0L;

        for (int y = -10; y >= -70; y--) {
            int clearRun = 0;
            for (int i = 1; i <= 14; i++) {
                int lx = eastWest ? i : lane;
                int lz = eastWest ? lane : i;
                if (c.get(lx, y, lz) == 0 && c.get(lx, y + 1, lz) == 0 && c.get(lx, y - 1, lz) != 0) {
                    clearRun++;
                }
            }
            if (clearRun >= 8) {
                for (int i = 1; i <= 14; i++) {
                    int lx = eastWest ? i : lane;
                    int lz = eastWest ? lane : i;
                    if (c.get(lx, y, lz) == 0 && c.get(lx, y - 1, lz) != 0) {
                        int wx = cx * 16 + lx;
                        int wz = cz * 16 + lz;
                        MarshintineRailNetwork.RailKind kind = (i == 7)
                            ? MarshintineRailNetwork.RailKind.POWERED_BOOSTER
                            : MarshintineRailNetwork.RailKind.STANDARD;
                        MarshintineRailNetwork.RAILS.putIfAbsent(
                            MarshintineRailNetwork.key(wx, y, wz),
                            new MarshintineRailNetwork.RailNode(wx, y, wz, kind)
                        );
                    }
                }
                break;
            }
        }
    }
}