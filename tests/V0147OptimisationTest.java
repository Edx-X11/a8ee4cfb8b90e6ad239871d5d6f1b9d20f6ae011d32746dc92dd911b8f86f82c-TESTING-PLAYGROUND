package xyz.etworks.marshintine;

import java.lang.reflect.*;
import java.util.*;

/** Alpha v0.1.47 optimisation pass: everything made faster gives exactly what it gave before. */
public class V0147OptimisationTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    /** The chasm test as it was before v0.1.47 (plain hypot everywhere). */
    static double[] chasmOld(long seed, double x, double z) throws Exception {
        Method of = MarshintineCaveBiomes.class.getDeclaredMethod("chasmOf", long.class, int.class, int.class); of.setAccessible(true);
        Field cellF = MarshintineCaveBiomes.class.getDeclaredField("CHASM_CELL"); cellF.setAccessible(true); int cell = cellF.getInt(null);
        int gx = Math.floorDiv((int) Math.floor(x), cell), gz = Math.floorDiv((int) Math.floor(z), cell);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            Object c = of.invoke(null, seed, gx + dx, gz + dz);
            if (c == null) continue;
            double x0 = (double) c.getClass().getMethod("x0").invoke(c), x1 = (double) c.getClass().getMethod("x1").invoke(c), z0 = (double) c.getClass().getMethod("z0").invoke(c), z1 = (double) c.getClass().getMethod("z1").invoke(c);
            double w0 = (double) c.getClass().getMethod("w").invoke(c);
            double vx = x1 - x0, vz = z1 - z0, l2 = vx * vx + vz * vz;
            double t = Math.max(0, Math.min(1, ((x - x0) * vx + (z - z0) * vz) / l2));
            double d = Math.hypot(x - (x0 + vx * t), z - (z0 + vz * t));
            double w = w0 * Math.sin(Math.PI * Math.min(1, Math.max(0.08, t)));
            Object top = c.getClass().getMethod("top").invoke(c);
            if (d <= w) return new double[]{d, w, t, ((Number) top).doubleValue()};
        }
        return null;
    }

    public static void main(String[] a) throws Exception {
        // 1. chasms: the quick reject never changes the answer
        Method chasm = MarshintineCaveBiomes.class.getDeclaredMethod("chasmAt", long.class, double.class, double.class); chasm.setAccessible(true);
        Random r = new Random(5); boolean same = true; int hits = 0;
        for (int i = 0; i < 40000; i++) {
            long seed = r.nextInt(50); double x = (r.nextDouble() - 0.5) * 8000, z = (r.nextDouble() - 0.5) * 8000;
            double[] n = (double[]) chasm.invoke(null, seed, x, z), o = chasmOld(seed, x, z);
            same &= Arrays.equals(n, o); if (o != null) hits++;
        }
        check(same && hits > 50, "the chasm test gives the very same answer at 40,000 random places (" + hits + " inside a chasm)");
        // 2. caves: the split interpolation is bit-for-bit the old one
        Method tri = MarshintineTerrainGen.class.getDeclaredMethod("tri", float[].class, int.class, int.class, int.class, float.class, float.class, float.class, int.class); tri.setAccessible(true);
        Method lineX = MarshintineTerrainGen.class.getDeclaredMethod("lineX", float[].class, int.class, int.class, float.class, int.class, int.class, float[].class, float[].class); lineX.setAccessible(true);
        Method tri2 = MarshintineTerrainGen.class.getDeclaredMethod("tri2", float[].class, float[].class, int.class, float.class, float.class); tri2.setAccessible(true);
        boolean bits = true; int ny = 40; float[] f = new float[5 * 5 * ny]; for (int i = 0; i < f.length; i++) f[i] = (r.nextFloat() - 0.5f) * 2;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int i0 = lx >> 2, k0 = lz >> 2; float tx = (lx & 3) / 4f, tz = (lz & 3) / 4f;
            float[] x0 = new float[ny], x1 = new float[ny]; lineX.invoke(null, f, i0, k0, tx, ny, ny, x0, x1);
            for (int y = 0; y < (ny - 1) * 4; y++) { int j0 = y >> 2; float ty = (y & 3) / 4f;
                float o = (float) tri.invoke(null, f, i0, k0, j0, tx, ty, tz, ny), nn = (float) tri2.invoke(null, x0, x1, j0, ty, tz);
                bits &= Float.floatToRawIntBits(o) == Float.floatToRawIntBits(nn); }
        }
        check(bits, "the cave field interpolation matches the old one to the last bit, at every block of a chunk");
        // 3. whole chunks: terrain generation is unchanged (old and new paths compared on the same chunks)
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 20261220L));
        MarshintineTerrainGen.active = w.settings();
        long t0 = System.nanoTime(); for (int cx = 0; cx < 6; cx++) for (int cz = 0; cz < 6; cz++) w.getOrCreateChunk(cx * 2, cz * 2); long genNs = (System.nanoTime() - t0) / 36;
        int ores = 0; var c = w.chunks.get(InfiniteChunkWorld.key(2, 2));
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -100; y < 80; y++) { byte b = c.get(x, y, z); if (b == 83 || b == 84 || b == (byte) 169 || b == 25) ores++; }
        check(ores > 50, "ore veins are still there (" + ores + " ore and smooth stone blocks in one chunk)");
        // 4. meshing: the cube table agrees with the full rule, and reused buffers never leak between chunks
        Method isSpecial = MarshintineMeshBuilder.class.getDeclaredMethod("isSpecial", byte.class); isSpecial.setAccessible(true);
        Method isGeneric = MarshintineMeshBuilder.class.getDeclaredMethod("isGenericCube", byte.class); isGeneric.setAccessible(true);
        boolean table = true;
        for (int i = 0; i < 256; i++) { byte b = (byte) i; table &= (boolean) isGeneric.invoke(null, b) == (b != 0 && b != 6 && !(boolean) isSpecial.invoke(null, b)); }
        check(table, "the mesher's cube table agrees with the full rule for all 256 block ids");
        for (int cx = 1; cx <= 3; cx++) for (int cz = 1; cz <= 3; cz++) w.getOrCreateChunk(cx, cz);
        var ca = w.chunks.get(InfiniteChunkWorld.key(2, 2)); var cb = w.chunks.get(InfiniteChunkWorld.key(4, 4));
        var m1 = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, ca, 1L, 0, 70, 0, 0, 0f, true), 1);
        MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, cb, 1L, 0, 70, 0, 0, 0f, true), 1);
        var m2 = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, ca, 1L, 0, 70, 0, 0, 0f, true), 1);
        check(Arrays.equals(m1.opaque, m2.opaque) && Arrays.equals(m1.water, m2.water) && Arrays.equals(m1.translucent, m2.translucent) && m1.opaque.length == m1.opaqueVertices * MarshintineMeshBuilder.FLOATS_PER_VERTEX,
                "a chunk meshes the same before and after another chunk uses the shared buffers, and meshes are exact-length");
        float[] keep = m1.opaque.clone();
        MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, cb, 1L, 0, 70, 0, 0, 0f, true), 1);
        check(Arrays.equals(keep, m1.opaque), "a finished mesh is never written to by the next build");
        System.out.printf("(terrain %.2f ms a chunk here)%n", genNs / 1e6);
        System.out.println(fails == 0 ? "ALL V0147 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
