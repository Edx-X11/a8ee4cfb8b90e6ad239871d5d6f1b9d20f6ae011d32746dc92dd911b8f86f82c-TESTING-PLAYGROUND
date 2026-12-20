package xyz.etworks.marshintine;
import java.util.*;
public class XrayTest {
    static InfiniteChunkWorld w; static Map<Long, MarshintineMeshBuilder.MeshData> mesh = new HashMap<>();
    static long fk(int axis, int p, int u, int v) { return ((long) axis << 60) | ((long) (p + 512) << 40) | ((long) (u + 100000) << 20) | (v + 100000); }
    static void build(int cx, int cz) {
        InfiniteChunkWorld.Chunk c = w.chunks.get(InfiniteChunkWorld.key(cx, cz));
        MarshintineMeshBuilder.MeshData d = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, 1L, 0, 0, 0, (byte) 0, 0f, true), 1);
        mesh.put(InfiniteChunkWorld.key(cx, cz), d); c.deepCutY = d.deepCutY; c.dirty = false;
    }
    static void raster(float[] a, int verts, Set<Long> out) {
        for (int q = 0; q < verts; q += 4) {
            float[] mn = {1e9f, 1e9f, 1e9f}, mx = {-1e9f, -1e9f, -1e9f};
            for (int i = 0; i < 4; i++) for (int k = 0; k < 3; k++) { float v = a[(q + i) * MarshintineMeshBuilder.FLOATS_PER_VERTEX + k]; mn[k] = Math.min(mn[k], v); mx[k] = Math.max(mx[k], v); }
            int axis = -1; for (int k = 0; k < 3; k++) if (mn[k] == mx[k]) axis = k;
            if (axis < 0 || mn[axis] != Math.rint(mn[axis])) continue;
            int ua = (axis + 1) % 3, va = (axis + 2) % 3;
            for (int u = (int) Math.floor(mn[ua]); u < (int) Math.ceil(mx[ua]); u++) for (int v = (int) Math.floor(mn[va]); v < (int) Math.ceil(mx[va]); v++) out.add(fk(axis, (int) mn[axis], u, v));
        }
    }
    static boolean solid(byte b) { return b == 1 || b == 2 || b == 3; }
    static boolean open(byte b) { return !MarshintineMeshBuilder.isCutOccluder(b); }
    public static void main(String[] args) { for (int trial = 0; trial < 6; trial++) runTrial(trial); }
    static void runTrial(int trial) { mesh.clear();
        w = new InfiniteChunkWorld(); w.init(null);
        int R = 6;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) w.getOrCreateChunk(x, z);
        for (int x = -R + 1; x <= R - 1; x++) for (int z = -R + 1; z <= R - 1; z++) build(x, z);
        // find a surface column above a cave and dig a shaft into it (the player's mining)
        int sx = 0, sz = 0, sy = 0, caveY = -1;
        int skip = trial * 7; search: for (int r = 0; r < 40; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            int top = w.findSurfaceY(x, z); if (w.getBlock(x, top, z) != 1) continue;
            for (int y = top - 6; y > top - 30 && y > 14; y--) if (w.getBlock(x, y, z) == 0 && skip-- <= 0) { sx = x; sz = z; sy = top; caveY = y; break search; }
        }
        System.out.println("shaft at " + sx + "," + sz + " from y" + sy + " down to cave at y" + caveY);
        for (int y = sy; y > caveY; y--) w.setBlock(sx, y, sz, (byte) 0);
        // which chunks did the edit mark dirty, versus which chunks' cut actually changed
        Set<Long> dirty = new HashSet<>(); Map<Long, Integer> oldCut = new HashMap<>();
        for (var e : w.chunks.entrySet()) { if (e.getValue().dirty) dirty.add(e.getKey()); oldCut.put(e.getKey(), e.getValue().deepCutY); }
        for (int x = -R + 1; x <= R - 1; x++) for (int z = -R + 1; z <= R - 1; z++) build(x, z);
        int missedRebuild = 0;
        for (int x = -R + 1; x <= R - 1; x++) for (int z = -R + 1; z <= R - 1; z++) { long k = InfiniteChunkWorld.key(x, z); if (!Objects.equals(oldCut.get(k), mesh.get(k).deepCutY) && !dirty.contains(k)) { missedRebuild++; System.out.println("  cut changed without dirty: " + x + "," + z); } }
        // player stands at the top of the shaft; flood-fill open space reachable from the eye
        int pcx = Math.floorDiv(sx, 16), pcz = Math.floorDiv(sz, 16);
        ArrayDeque<int[]> q = new ArrayDeque<>(); Set<Long> seen = new HashSet<>();
        int[] start = {sx, sy + 1, sz}; q.add(start); seen.add(fk(0, start[1], start[0], start[2]));
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        List<int[]> faces = new ArrayList<>();
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : dirs) {
                int nx = p[0] + d[0], ny = p[1] + d[1], nz = p[2] + d[2];
                if (ny < 13 || ny > 106 || Math.abs(nx - sx) > 70 || Math.abs(nz - sz) > 70) continue;
                byte b = w.getBlockIfLoaded(nx, ny, nz);
                if (open(b)) { if (seen.add(fk(0, ny, nx, nz))) q.add(new int[]{nx, ny, nz}); }
                else if (solid(b)) {
                    int axis = d[0] != 0 ? 0 : (d[1] != 0 ? 1 : 2);
                    int plane = (axis == 0 ? Math.max(p[0], nx) : axis == 1 ? Math.max(p[1], ny) : Math.max(p[2], nz));
                    int u = axis == 0 ? ny : (axis == 1 ? nz : nx), v = axis == 0 ? nz : (axis == 1 ? nx : ny);
                    faces.add(new int[]{axis, plane, u, v, Math.floorDiv(nx, 16), Math.floorDiv(nz, 16)});
                }
            }
        }
        for (String rule : new String[]{"NEW rule (caves drawn 2 chunks out)"}) {
            int drawRadius = rule.startsWith("OLD") ? 1 : MarshintineTerrainRenderer.DEEP_RADIUS;
            Set<Long> drawn = new HashSet<>();
            for (var e : mesh.entrySet()) {
                InfiniteChunkWorld.Chunk c = w.chunks.get(e.getKey()); int cheb = Math.max(Math.abs(c.cx - pcx), Math.abs(c.cz - pcz));
                raster(e.getValue().opaque, e.getValue().opaqueVertices, drawn);
                if (cheb <= drawRadius) raster(e.getValue().deep, e.getValue().deepVertices, drawn);
            }
            int[] vis = new int[8], miss = new int[8];
            for (int[] f : faces) { int cheb = Math.min(7, Math.max(Math.abs(f[4] - pcx), Math.abs(f[5] - pcz))); vis[cheb]++; if (!drawn.contains(fk(f[0], f[1], f[2], f[3]))) miss[cheb]++; }
            System.out.println(rule + ":");
            for (int i = 0; i < 6; i++) if (vis[i] > 0) System.out.printf("   chunks %d away: %6d reachable faces, %5d missing%n", i, vis[i], miss[i]);
        }
        System.out.println("chunks whose cut changed but were not re-meshed: " + missedRebuild);
        Set<Long> all = new HashSet<>(); for (var e : mesh.values()) { raster(e.opaque, e.opaqueVertices, all); raster(e.deep, e.deepVertices, all); }
        int shown = 0, total = 0; Map<String,Integer> why = new TreeMap<>();
        for (int[] f : faces) if (!all.contains(fk(f[0], f[1], f[2], f[3]))) { total++;
            int axis=f[0], plane=f[1], u=f[2], v=f[3]; int x,y,z; if(axis==0){x=plane;y=u;z=v;} else if(axis==1){y=plane;z=u;x=v;} else {z=plane;x=u;y=v;}
            // the two cells either side of the face plane
            int[] a = axis==0? new int[]{x-1,y,z}: axis==1? new int[]{x,y-1,z}: new int[]{x,y,z-1};
            byte b1=w.getBlockIfLoaded(a[0],a[1],a[2]), b2=w.getBlockIfLoaded(x,y,z);
            String k="axis"+axis+" blocks "+b1+"|"+b2; why.merge(k,1,Integer::sum);
            if (shown++ < 6) System.out.println("  missing face axis="+axis+" at "+x+","+y+","+z+" between "+b1+" and "+b2+" chunk "+f[4]+","+f[5]);
        }
        System.out.println("missing even with every surface+cave mesh drawn: " + total + " " + why);
    }
}
