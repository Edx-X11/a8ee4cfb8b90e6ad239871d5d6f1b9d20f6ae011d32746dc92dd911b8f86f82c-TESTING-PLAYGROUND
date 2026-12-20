package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class ContinuityCtm {
    public static boolean enabled = true;

    // Continuity CTM: culls shared interior glass faces & trims outer border UV where adjacent blocks match
    public static boolean shouldCullConnected(byte self, byte neighbor) {
        if (!enabled) return false;
        return (self == 26 && neighbor == 26); // Clear Glass merges cleanly into seamless windows
    }

    public static void drawConnectedFace(InfiniteChunkWorld world, byte b, int x, int y, int z, int dir, float shade, int[] uv) {
        float u0 = uv[0] / 16f, v0 = uv[1] / 16f, u1 = u0 + 1 / 16f, v1 = v0 + 1 / 16f;
        if (enabled && world != null && (b == 26 || b == 40)) {
            float trim = 1.2f / 256f;
            boolean connL = false, connR = false, connU = false, connD = false;
            if (dir == 2) { connL = world.getBlock(x - 1, y, z) == b; connR = world.getBlock(x + 1, y, z) == b; connU = world.getBlock(x, y + 1, z) == b; connD = world.getBlock(x, y - 1, z) == b; }
            else if (dir == 3) { connL = world.getBlock(x + 1, y, z) == b; connR = world.getBlock(x - 1, y, z) == b; connU = world.getBlock(x, y + 1, z) == b; connD = world.getBlock(x, y - 1, z) == b; }
            else if (dir == 4) { connL = world.getBlock(x, y, z + 1) == b; connR = world.getBlock(x, y, z - 1) == b; connU = world.getBlock(x, y + 1, z) == b; connD = world.getBlock(x, y - 1, z) == b; }
            else if (dir == 5) { connL = world.getBlock(x, y, z - 1) == b; connR = world.getBlock(x, y, z + 1) == b; connU = world.getBlock(x, y + 1, z) == b; connD = world.getBlock(x, y - 1, z) == b; }
            if (connL) u0 += trim;
            if (connR) u1 -= trim;
            if (connU && b == 26) v0 += trim;
            if (connD && b == 26) v1 -= trim;
        }
        glColor3f(shade, shade, shade);
        switch (dir) {
            case 0 -> { glTexCoord2f(u0, v0); glVertex3f(x, y + 1, z); glTexCoord2f(u0, v1); glVertex3f(x, y + 1, z + 1); glTexCoord2f(u1, v1); glVertex3f(x + 1, y + 1, z + 1); glTexCoord2f(u1, v0); glVertex3f(x + 1, y + 1, z); }
            case 1 -> { glTexCoord2f(u0, v0); glVertex3f(x, y, z + 1); glTexCoord2f(u0, v1); glVertex3f(x, y, z); glTexCoord2f(u1, v1); glVertex3f(x + 1, y, z); glTexCoord2f(u1, v0); glVertex3f(x + 1, y, z + 1); }
            case 2 -> { glTexCoord2f(u0, v1); glVertex3f(x, y, z + 1); glTexCoord2f(u1, v1); glVertex3f(x + 1, y, z + 1); glTexCoord2f(u1, v0); glVertex3f(x + 1, y + 1, z + 1); glTexCoord2f(u0, v0); glVertex3f(x, y + 1, z + 1); }
            case 3 -> { glTexCoord2f(u0, v1); glVertex3f(x + 1, y, z); glTexCoord2f(u1, v1); glVertex3f(x, y, z); glTexCoord2f(u1, v0); glVertex3f(x, y + 1, z); glTexCoord2f(u0, v0); glVertex3f(x + 1, y + 1, z); }
            case 4 -> { glTexCoord2f(u0, v1); glVertex3f(x + 1, y, z + 1); glTexCoord2f(u1, v1); glVertex3f(x + 1, y, z); glTexCoord2f(u1, v0); glVertex3f(x + 1, y + 1, z); glTexCoord2f(u0, v0); glVertex3f(x + 1, y + 1, z + 1); }
            case 5 -> { glTexCoord2f(u0, v1); glVertex3f(x, y, z); glTexCoord2f(u1, v1); glVertex3f(x, y, z + 1); glTexCoord2f(u1, v0); glVertex3f(x, y + 1, z + 1); glTexCoord2f(u0, v0); glVertex3f(x, y + 1, z); }
        }
    }
}