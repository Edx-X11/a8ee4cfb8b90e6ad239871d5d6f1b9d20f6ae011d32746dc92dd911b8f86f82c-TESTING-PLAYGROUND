package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineFishingEngine {

    public static boolean isLineCast = false;
    public static double bobberX, bobberY, bobberZ;
    public static float biteTimer = 0f;
    public static float hookWindow = 0f;
    /** Biome id of the water the bobber landed in (set by the game when the line is cast). */
    public static String bobberBiome = null;
    /** v0.1.116 The Seas Open: the world, the rod and its Lure and Luck of the Deep, noted when the line is cast. */
    public static int dimension = 0, rod = 139, lure = 0, luck = 0;

    public static void reset() {
        isLineCast = false;
        biteTimer = 0f;
        hookWindow = 0f;
    }

    // Returns int[]{itemId, count} when reeled in on a bite, or null if cast/missed
    public static int[] toggleCastOrReel(InfiniteChunkWorld world, double px, double py, double pz, float yawDeg, float pitchDeg, int heldItemId) {
        // Cast and reel with a Stick (12, Highland Fly-Rod) or the Fishing Rod (139). Id 56 is the Pickarang.
        if (!MarshintineSeas.isRod(heldItemId)) return null;   /* v0.1.116: and the Cobalt and Sky Rods */

        if (!isLineCast) {
            double yawRad = Math.toRadians(yawDeg);
            double pitchRad = Math.toRadians(pitchDeg);
            // Same forward vector as the game's block targeting (yaw 0 looks toward -Z)
            double dx = Math.sin(yawRad) * Math.cos(pitchRad);
            double dy = -Math.sin(pitchRad);
            double dz = -Math.cos(yawRad) * Math.cos(pitchRad);

            // Raycast up to 14 blocks for Loch Water (6)
            for (double d = 1.5; d <= 14.0; d += 0.35) {
                double rx = px + dx * d;
                double ry = (py + 1.55) + dy * d;
                double rz = pz + dz * d;
                int bx = (int) Math.floor(rx);
                int by = (int) Math.floor(ry);
                int bz = (int) Math.floor(rz);
                if (by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y - 2) break;
                int hit = world.getBlock(bx, by, bz) & 0xFF;
                /* v0.1.118: a line no longer passes through walls, or down through the ground into water below; the cast's arc still
                   clears the ground just in front of the shore (the block under the feet's level) */
                int feet = (int) Math.floor(py);
                if (MarshintineCurrach.solid(hit) && (by >= feet || by < feet - 1)) break;
                if (MarshintineCurrach.water(hit)) {   /* v0.1.118: water round kelp, seagrass and other waterlogged blocks counts */
                    isLineCast = true;
                    bobberX = rx;
                    bobberY = by + 0.90;
                    bobberZ = rz;
                    biteTimer = 2.5f + (float) (Math.random() * 4.5);
                    hookWindow = 0f;
                    return new int[]{0, 0}; // Cast succeeded
                }
            }
            return null;
        } else {
            // Reeling in
            isLineCast = false;
            if (hookWindow > 0f) {
                hookWindow = 0f;
                return rollHighlandCatch();
            }
            return new int[]{0, 0}; // Reeled in early
        }
    }

    private static int[] rollHighlandCatch() {
        int[] seas = MarshintineSeas.roll(dimension, bobberBiome, rod, luck, new java.util.Random());   /* v0.1.116: each world's own catch, and treasure */
        if (seas != null) return seas;
        // v0.1.4: data/RBI_loot_tables/fishing.rbis (biome-aware), else the classic built-in odds
        java.util.List<int[]> l = MarshintineLootEngine.roll("marshintine:fishing/catch", new java.util.Random(), bobberBiome);
        if (!l.isEmpty()) return l.get(0);
        double r = Math.random();
        if (r < 0.62) return new int[]{46, 1};       // Fresh Loch Trout (62%)
        if (r < 0.80) return new int[]{86, 1};       // Sunken Highland Amethyst (18%)
        if (r < 0.91) return new int[]{82, 1};       // Sunken Highland Lantern (11%)
        if (r < 0.97) return new int[]{87, 1};       // Rose Gold Ingot (6%)
        return new int[]{92, 1};                     // Rare Infernal Loot Bag (3%)
    }

    public static void tick(float dt, double px, double py, double pz) {
        if (!isLineCast) return;
        double distSq = (px - bobberX) * (px - bobberX) + (pz - bobberZ) * (pz - bobberZ);
        if (distSq > 22.0 * 22.0) {
            reset();
            return;
        }

        if (hookWindow > 0f) {
            hookWindow = Math.max(0f, hookWindow - dt);
            if (hookWindow == 0f) {
                biteTimer = 3.0f + (float) (Math.random() * 4.0);
            }
        } else {
            biteTimer -= dt * MarshintineBaubles.biteScale() * MarshintineSeas.biteScale(rod, lure);   /* v0.1.112 the Fisher's Cap; v0.1.116 the rod and Lure */
            if (biteTimer <= 0f) {
                hookWindow = 2.2f; // 2.2-second window to reel in when bobber dips!
                SoundEngine.playPop();
            }
        }
    }

    public static void renderBobberAndLine3D(double px, double py, double pz, float yawDeg) {
        if (!isLineCast) return;

        double dip = (hookWindow > 0f) ? -0.18 + Math.sin(System.currentTimeMillis() * 0.03) * 0.05 : Math.sin(System.currentTimeMillis() * 0.005) * 0.025;
        double by = bobberY + dip;

        glDisable(GL_TEXTURE_2D);
        // Fishing line from player's right hand to bobber
        double yawRad = Math.toRadians(yawDeg);
        double handX = px - Math.cos(yawRad) * 0.35 - Math.sin(yawRad) * 0.45;
        double handY = py + 1.25;
        double handZ = pz - Math.sin(yawRad) * 0.35 + Math.cos(yawRad) * 0.45;

        glLineWidth(1.5f);
        glColor3f(0.95f, 0.88f, 0.94f);
        glBegin(GL_LINES);
        glVertex3d(handX, handY, handZ);
        glVertex3d(bobberX, by + 0.08, bobberZ);
        glEnd();

        // E_DX Rose & Ivory Bobber cube
        float s = 0.09f;
        glPushMatrix();
        glTranslated(bobberX, by, bobberZ);
        glColor3f(hookWindow > 0f ? 1.0f : 0.96f, hookWindow > 0f ? 0.25f : 0.45f, 0.71f);
        glBegin(GL_QUADS);
        glVertex3f(-s, s, -s); glVertex3f(s, s, -s); glVertex3f(s, s, s); glVertex3f(-s, s, s);
        glVertex3f(-s, -s, s); glVertex3f(s, -s, s); glVertex3f(s, -s, -s); glVertex3f(-s, -s, -s);
        glVertex3f(s, s, -s); glVertex3f(-s, s, -s); glVertex3f(-s, -s, -s); glVertex3f(s, -s, -s);
        glVertex3f(-s, s, s); glVertex3f(s, s, s); glVertex3f(s, -s, s); glVertex3f(-s, -s, s);
        glVertex3f(-s, s, -s); glVertex3f(-s, s, s); glVertex3f(-s, -s, s); glVertex3f(-s, -s, -s);
        glVertex3f(s, s, s); glVertex3f(s, s, -s); glVertex3f(s, -s, -s); glVertex3f(s, -s, s);
        glEnd();
        glPopMatrix();
        glEnable(GL_TEXTURE_2D);
    }
}