package xyz.etworks.marshintine;

public final class HorizonVertexAo {
    public static boolean enabled = true;

    private static boolean occludes(InfiniteChunkWorld world, int x, int y, int z) {
        if (world == null || y < 0 || y >= 128) return false;
        byte b = world.getBlockIfLoaded(x, y, z);
        return b != 0 && b != 6 && b != 9 && b != 13 && b != 23 && b != 26 && b != 33 && b != 34 && b != 35 && b != 36 && b != 37 && b != 48 && b != 54 && b != 69 && b != 70;
    }

    // Classic 0..3 voxel corner AO curve (McConnell / Horizon soft corner shading)
    private static float curve(boolean s1, boolean s2, boolean c) {
        int occ = (s1 && s2) ? 3 : ((s1 ? 1 : 0) + (s2 ? 1 : 0) + (c ? 1 : 0));
        return switch (occ) {
            case 3 -> 0.58f;
            case 2 -> 0.72f;
            case 1 -> 0.86f;
            default -> 1.0f;
        };
    }

    // Returns [v0, v1, v2, v3] corner multipliers matching the 4 vertices emitted in drawFace()
    public static float[] sampleFaceAo(InfiniteChunkWorld world, int x, int y, int z, int dir) {
        if (!enabled || !OptifineVisualEngine.smoothLighting || world == null) return new float[]{1f, 1f, 1f, 1f};
        return switch (dir) {
            case 0 -> new float[]{ // Top (+Y): (x,y+1,z), (x,y+1,z+1), (x+1,y+1,z+1), (x+1,y+1,z)
                curve(occludes(world, x - 1, y + 1, z), occludes(world, x, y + 1, z - 1), occludes(world, x - 1, y + 1, z - 1)),
                curve(occludes(world, x - 1, y + 1, z), occludes(world, x, y + 1, z + 1), occludes(world, x - 1, y + 1, z + 1)),
                curve(occludes(world, x + 1, y + 1, z), occludes(world, x, y + 1, z + 1), occludes(world, x + 1, y + 1, z + 1)),
                curve(occludes(world, x + 1, y + 1, z), occludes(world, x, y + 1, z - 1), occludes(world, x + 1, y + 1, z - 1))
            };
            case 2 -> new float[]{ // South (+Z): (x,y,z+1), (x+1,y,z+1), (x+1,y+1,z+1), (x,y+1,z+1)
                curve(occludes(world, x - 1, y, z + 1), occludes(world, x, y - 1, z + 1), occludes(world, x - 1, y - 1, z + 1)),
                curve(occludes(world, x + 1, y, z + 1), occludes(world, x, y - 1, z + 1), occludes(world, x + 1, y - 1, z + 1)),
                curve(occludes(world, x + 1, y, z + 1), occludes(world, x, y + 1, z + 1), occludes(world, x + 1, y + 1, z + 1)),
                curve(occludes(world, x - 1, y, z + 1), occludes(world, x, y + 1, z + 1), occludes(world, x - 1, y + 1, z + 1))
            };
            case 3 -> new float[]{ // North (-Z): (x+1,y,z), (x,y,z), (x,y+1,z), (x+1,y+1,z)
                curve(occludes(world, x + 1, y, z - 1), occludes(world, x, y - 1, z - 1), occludes(world, x + 1, y - 1, z - 1)),
                curve(occludes(world, x - 1, y, z - 1), occludes(world, x, y - 1, z - 1), occludes(world, x - 1, y - 1, z - 1)),
                curve(occludes(world, x - 1, y, z - 1), occludes(world, x, y + 1, z - 1), occludes(world, x - 1, y + 1, z - 1)),
                curve(occludes(world, x + 1, y, z - 1), occludes(world, x, y + 1, z - 1), occludes(world, x + 1, y + 1, z - 1))
            };
            case 4 -> new float[]{ // East (+X): (x+1,y,z+1), (x+1,y,z), (x+1,y+1,z), (x+1,y+1,z+1)
                curve(occludes(world, x + 1, y, z + 1), occludes(world, x + 1, y - 1, z), occludes(world, x + 1, y - 1, z + 1)),
                curve(occludes(world, x + 1, y, z - 1), occludes(world, x + 1, y - 1, z), occludes(world, x + 1, y - 1, z - 1)),
                curve(occludes(world, x + 1, y, z - 1), occludes(world, x + 1, y + 1, z), occludes(world, x + 1, y + 1, z - 1)),
                curve(occludes(world, x + 1, y, z + 1), occludes(world, x + 1, y + 1, z), occludes(world, x + 1, y + 1, z + 1))
            };
            case 5 -> new float[]{ // West (-X): (x,y,z), (x,y,z+1), (x,y+1,z+1), (x,y+1,z)
                curve(occludes(world, x - 1, y, z - 1), occludes(world, x - 1, y - 1, z), occludes(world, x - 1, y - 1, z - 1)),
                curve(occludes(world, x - 1, y, z + 1), occludes(world, x - 1, y - 1, z), occludes(world, x - 1, y - 1, z + 1)),
                curve(occludes(world, x - 1, y, z + 1), occludes(world, x - 1, y + 1, z), occludes(world, x - 1, y + 1, z + 1)),
                curve(occludes(world, x - 1, y, z - 1), occludes(world, x - 1, y + 1, z), occludes(world, x - 1, y + 1, z - 1))
            };
            default -> new float[]{1f, 1f, 1f, 1f};
        };
    }
}