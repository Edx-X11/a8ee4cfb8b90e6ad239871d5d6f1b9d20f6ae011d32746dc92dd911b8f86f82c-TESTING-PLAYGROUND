package xyz.etworks.marshintine;

public final class SoundPhysicsEngine {
    public static final class AcousticEnv {
        public final float occlusion;   // 0.0 = clear line-of-sight, 1.0 = heavily muffled behind stone
        public final float reverbGain;  // 0.0 = open field, 0.75 = deep enclosed cavern
        public final float reverbDelay; // Echo delay in milliseconds
        public AcousticEnv(float occlusion, float reverbGain, float reverbDelay) {
            this.occlusion = occlusion; this.reverbGain = reverbGain; this.reverbDelay = reverbDelay;
        }
    }

    public static AcousticEnv analyze(InfiniteChunkWorld world, double sx, double sy, double sz, double lx, double ly, double lz) {
        if (world == null) return new AcousticEnv(0f, 0f, 45f);
        // 1. Direct raycast occlusion between sound source and listener ears
        double dx = lx - sx, dy = ly - sy, dz = lz - sz;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float occ = 0f;
        if (dist > 0.2) {
            int steps = Math.min(24, (int) (dist * 3.0));
            for (int i = 1; i < steps; i++) {
                double t = (double) i / steps;
                byte b = world.getBlock((int) Math.floor(sx + dx * t), (int) Math.floor(sy + dy * t), (int) Math.floor(sz + dz * t));
                if (b == 3 || b == 25 || b == 7 || b == 8) occ += 0.22f;       // Dense stone/crystal absorption
                else if (b == 4 || b == 10 || b == 11 || b == 14) occ += 0.14f; // Wood absorption
                else if (b == 30 || b == 5) occ += 0.30f;                       // Wool / leaves sound dampening
            }
        }
        occ = Math.min(0.88f, occ);

        // 2. 6-axis acoustic reflection probe around listener for cavern reverb
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        int hits = 0; double totalBounceDist = 0;
        for (int[] d : dirs) {
            for (int r = 1; r <= 12; r++) {
                byte b = world.getBlock((int) Math.floor(lx + d[0] * r), (int) Math.floor(ly + d[1] * r), (int) Math.floor(lz + d[2] * r));
                if (b != 0 && b != 6 && b != 9 && b != 13 && b != 23) {
                    hits++; totalBounceDist += r; break;
                }
            }
        }
        float enclosure = hits / 6.0f;
        float avgDist = hits > 0 ? (float) (totalBounceDist / hits) : 4f;
        float reverb = enclosure >= 0.65f ? Math.min(0.75f, enclosure * 0.65f) : 0.08f;
        float delayMs = Math.max(25f, Math.min(140f, avgDist * 9.5f));
        return new AcousticEnv(occ, reverb, delayMs);
    }
}