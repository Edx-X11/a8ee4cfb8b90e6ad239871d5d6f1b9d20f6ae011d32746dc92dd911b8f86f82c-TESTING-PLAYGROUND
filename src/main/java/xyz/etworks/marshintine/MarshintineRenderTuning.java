package xyz.etworks.marshintine;

public final class MarshintineRenderTuning {
    public static int renderDistance = 5;       // 3..10 chunks
    public static boolean frustumCulling = true;
    public static boolean fogEnabled = true;
    public static boolean weatherParticles = true;
    public static boolean showFpsHud = true;    // Sodium Extra compact top-left FPS badge
    public static int culledChunksThisFrame = 0;

    // Fast 2D camera view-cone frustum check for 16x16 chunk columns
    public static boolean isChunkVisible(int cx, int cz, double px, double pz, float yaw) {
        if (!frustumCulling) return true;
        double centerX = cx * 16.0 + 8.0, centerZ = cz * 16.0 + 8.0;
        double dx = centerX - px, dz = centerZ - pz;
        double distSq = dx * dx + dz * dz;
        if (distSq < 28.0 * 28.0) return true; // Always keep immediate 2-chunk ring around player
        double rad = Math.toRadians(yaw);
        double fx = Math.sin(rad), fz = -Math.cos(rad);
        double invLen = 1.0 / Math.sqrt(distSq);
        double dot = (dx * invLen) * fx + (dz * invLen) * fz;
        return dot > -0.25; // ~105-degree horizontal FOV cone + chunk radius margin
    }
}