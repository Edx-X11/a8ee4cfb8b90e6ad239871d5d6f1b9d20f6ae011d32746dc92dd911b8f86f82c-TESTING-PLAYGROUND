package xyz.etworks.marshintine;

import java.util.Locale;

/**
 * Alpha v0.1.20 world presets, chosen when a realm is made (CREATE NEW REALM > WORLD TYPE, or MarshLauncher's
 * {@code --preset}) and saved in world.dat, so a realm keeps its type:
 * <ul>
 * <li><b>Highlands</b> (default): the full Old Valley.</li>
 * <li><b>Superflat</b>: bedrock, two layers of dirt and grass at Y 63, nothing else.</li>
 * <li><b>Skyblock</b>: one small L-shaped island with a tree in an empty sky.</li>
 * <li><b>Deep Cavern</b>: the usual land, but you start in a lit chamber 400 blocks down in the deep strata.</li>
 * <li><b>Amplified Crags</b>: the usual land with hills, mountains and the great peaks turned up.</li>
 * <li><b>Biospheres</b> (v0.1.45): glass domes of Highland land floating over a sea, joined by bridges ({@link MarshintineBiosphereWorld}).</li>
 * </ul>
 */
public final class MarshintinePresets {
    private MarshintinePresets() { }
    public static final int DEFAULT = 0, SUPERFLAT = 1, SKYBLOCK = 2, DEEP_CAVERN = 3, AMPLIFIED = 4, BIOSPHERES = 5;
    public static final String[] IDS = {"default", "superflat", "skyblock", "deep_cavern", "amplified_crags", "biospheres"};
    public static final String[] NAMES = {"HIGHLANDS", "SUPERFLAT", "SKYBLOCK", "DEEP CAVERN", "AMPLIFIED CRAGS", "BIOSPHERES"};
    public static final int DEEP_ROOM_Y = -400;
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, SAND = 57, BEDROCK = (byte) 170, TORCH = 13, CHEST = 14;

    public static int of(String id) {
        if (id == null) return DEFAULT;
        String s = id.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(s) || NAMES[i].replace(' ', '_').equalsIgnoreCase(s)) return i;
        return DEFAULT;
    }

    /** Realms with no normal terrain: no deep strata, no structures, no sky islands. */
    public static boolean empty(int preset) { return preset == SUPERFLAT || preset == SKYBLOCK || preset == BIOSPHERES; }

    /** Shapes the settings for a preset (call after the realm's settings are made). */
    public static void applyTo(MarshintineWorldgenSettings s) {
        if (s.preset == AMPLIFIED) {
            s.hillHeight *= 2.2; s.mountainHeight *= 1.9; s.megaPeakHeight *= 1.6;
            s.snowLine += 120; s.treeLine += 110;
        }
    }

    /** Whole-chunk generation for the empty presets; returns false when the normal generator should run. */
    public static boolean generate(InfiniteChunkWorld.Chunk c, MarshintineWorldgenSettings s) { return generate(c, s, 0L); }
    public static boolean generate(InfiniteChunkWorld.Chunk c, MarshintineWorldgenSettings s, long seed) {
        if (s.preset == SUPERFLAT) {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                c.set(x, 60, z, BEDROCK); c.set(x, 61, z, DIRT); c.set(x, 62, z, DIRT); c.set(x, 63, z, GRASS);
            }
            return true;
        }
        if (s.preset == BIOSPHERES) { MarshintineBiosphereWorld.generate(c, seed); return true; }
        if (s.preset == SKYBLOCK) {
            if (c.cx != 0 || c.cz != 0) return true;   // the sky is empty
            // an L of three layers: grass on dirt on dirt, 6 long and 3 wide each way
            for (int x = 2; x < 11; x++) for (int z = 2; z < 11; z++) {
                boolean arm = (x < 5) || (z < 5);
                if (!arm || x > 10 || z > 10) continue;
                for (int y = 60; y < 63; y++) c.set(x, y, z, y == 62 ? GRASS : DIRT);
            }
            for (int x = 8; x < 11; x++) c.set(x, 61, 2, SAND);   // a little sand at the end of one arm
            c.set(3, 61, 9, STONE);
            for (int y = 63; y < 68; y++) c.set(3, y, 3, LOG);  // the tree
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int y = 66; y <= 69; y++) {
                int r = y >= 68 ? 1 : 2;
                if (Math.abs(dx) > r || Math.abs(dz) > r || (dx == 0 && dz == 0 && y < 68)) continue;
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                int lx = 3 + dx, lz = 3 + dz;
                if (lx >= 0 && lz >= 0) c.set(lx, y, lz, LEAVES);
            }
            return true;
        }
        return false;
    }

    /** Deep Cavern: after the deep rock of chunk (0, 0) exists, a lit 9 x 5 x 9 chamber at Y -400 to start in. */
    public static void carveDeepRoom(InfiniteChunkWorld.Chunk c, long seed) {
        for (int si = InfiniteChunkWorld.sectionOf(DEEP_ROOM_Y - 2); si <= InfiniteChunkWorld.sectionOf(DEEP_ROOM_Y + 7); si++) MarshintineDeepStrata.ensure(c, seed, si);
        for (int x = 4; x <= 12; x++) for (int z = 4; z <= 12; z++) {
            c.set(x, DEEP_ROOM_Y - 1, z, STONE);
            for (int y = DEEP_ROOM_Y; y < DEEP_ROOM_Y + 5; y++) c.set(x, y, z, AIR);
        }
        c.set(4, DEEP_ROOM_Y, 4, TORCH); c.set(12, DEEP_ROOM_Y, 12, TORCH); c.set(4, DEEP_ROOM_Y, 12, TORCH); c.set(12, DEEP_ROOM_Y, 4, TORCH);
    }

    /** Where a new realm of this preset starts (feet position), or null to search the surface as usual. */
    public static double[] spawn(int preset) {
        return switch (preset) {
            case SUPERFLAT -> new double[]{8.5, 64.1, 8.5};
            case SKYBLOCK -> new double[]{4.5, 63.1, 6.5};
            case DEEP_CAVERN -> new double[]{8.5, DEEP_ROOM_Y + 0.1, 8.5};
            case BIOSPHERES -> MarshintineBiosphereWorld.spawn();
            default -> null;
        };
    }
}
