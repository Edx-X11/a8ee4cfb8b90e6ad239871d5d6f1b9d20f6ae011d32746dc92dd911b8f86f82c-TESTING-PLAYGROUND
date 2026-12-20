package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/**
 * Alpha v0.1.15 checks: abandoned Highland villages. They appear only where they should (grid cell, biomes, level dry
 * ground, realms made with v0.1.15 or later), they are ruined and empty (no villager is ever spawned), they are the
 * same whichever order their chunks generate in, they have no X-ray holes, and they survive a region save and a co-op
 * chunk message unchanged. (The brief called this V0115VillageAndTradingTest; villagers and trading were dropped.)
 */
public class V0115AbandonedVillageTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 12345L;
    static MarshintineWorldgenSettings S;

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        S = MarshintineWorldgenSettings.load(ROOT.resolve("data/marshintine_worldgen.rbis"));
        MarshintineTerrainGen.active = S;
        placement(); village(); empty(); saves(); docs();
        System.out.println(fails == 0 ? "ALL V0115 CHECKS PASSED" : fails + " V0115 CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static InfiniteChunkWorld world(int version) {
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp); w.settings().genVersion = version; MarshintineTerrainGen.active = w.settings();
        MarshintineVillages.reset();
        return w;
    }

    static List<MarshintineVillages.Village> found = new ArrayList<>();

    static void placement() {
        world(MarshintineWorld114.GEN_VERSION);
        int cells = 0;
        for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) {
            cells++;
            MarshintineVillages.Village v = MarshintineVillages.plan(SEED, gx, gz);
            if (v == null) continue;
            found.add(v);
        }
        check(found.size() >= 3, "villages stand in some 22 x 22 chunk cells (" + found.size() + " of " + cells + ")");
        boolean inCell = true, biome = true, houses = true;
        for (MarshintineVillages.Village v : found) {
            int gx = Math.floorDiv(v.x, MarshintineVillages.CELL), gz = Math.floorDiv(v.z, MarshintineVillages.CELL);
            inCell &= MarshintineVillages.plan(SEED, gx, gz) == v;
            biome &= MarshintineVillages.villageBiome(v.biome);
            houses &= v.houses.size() >= 4 && v.houses.size() <= 12 && v.cellar != null;
        }
        check(inCell, "at most one village per cell, planned from the cell alone");
        check(biome, "only in Sleepy Valley, Heather & Gorse Moorland, Silver Birch Glade and Snowy Woodland");
        check(houses, "each has 4..12 cottages and one cellar");
        // overlap: no two cottages share ground
        boolean apart = true;
        for (MarshintineVillages.Village v : found) for (int i = 0; i < v.houses.size(); i++) for (int j = i + 1; j < v.houses.size(); j++) {
            int[] p = v.houses.get(i), q = v.houses.get(j);
            if (p[0] <= q[2] && q[0] <= p[2] && p[1] <= q[3] && q[1] <= p[3]) apart = false;
        }
        if (!apart) for (MarshintineVillages.Village v : found) for (int i = 0; i < v.houses.size(); i++) for (int j = i + 1; j < v.houses.size(); j++) {
            int[] p = v.houses.get(i), q = v.houses.get(j);
            if (p[0] <= q[2] && q[0] <= p[2] && p[1] <= q[3] && q[1] <= p[3]) System.out.println("  overlap " + Arrays.toString(p) + " " + Arrays.toString(q) + " village " + v.x + "," + v.z);
        }
        check(apart, "no two cottages overlap");
        world(114);
        boolean none = true;
        for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) if (MarshintineVillages.plan(SEED, gx, gz) != null) {
            InfiniteChunkWorld w = world(114); MarshintineVillages.Village v = MarshintineVillages.plan(SEED, gx, gz);
            Chunk c = w.getOrCreateChunk(Math.floorDiv(v.x, 16), Math.floorDiv(v.z, 16));
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) if ((c.get(lx, v.y + 1, lz) & 0xFF) == MarshintineVillages.CAMPFIRE) none = false;
            break;
        }
        check(none && !MarshintineVillages.on(world(114).settings()) && MarshintineVillages.on(world(115).settings()), "realms made before v0.1.15 get no villages in their unexplored land");
        // docks: some village somewhere has a lane that runs out over the water
        int docks = 0; world(MarshintineWorld114.GEN_VERSION);
        for (int gx = -20; gx <= 20 && docks == 0; gx++) for (int gz = -20; gz <= 20 && docks == 0; gz++) {
            MarshintineVillages.Village v = MarshintineVillages.plan(SEED, gx, gz);
            if (v != null) for (MarshintineVillages.Op o : v.ops) if (o.id() == MarshintineVillages.PLANKS && o.y0() == SEA_LEVEL + 1) { docks++; break; }
        }
        check(docks > 0, "where a lane meets water the village has a dock");
    }

    static void village() {
        MarshintineVillages.Village v = found.get(0);
        InfiniteChunkWorld w1 = world(MarshintineWorld114.GEN_VERSION);
        int R = MarshintineVillages.REACH + 16, cx0 = Math.floorDiv(v.x - R, 16), cx1 = Math.floorDiv(v.x + R, 16), cz0 = Math.floorDiv(v.z - R, 16), cz1 = Math.floorDiv(v.z + R, 16);
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        for (int x = cx0; x <= cx1; x++) for (int z = cz0; z <= cz1; z++) w1.getOrCreateChunk(x, z);
        Map<String, String> loot = new HashMap<>(MarshintineLootEngine.PENDING_CHEST_LOOT);
        InfiniteChunkWorld w2 = world(MarshintineWorld114.GEN_VERSION);
        for (int x = cx1; x >= cx0; x--) for (int z = cz1; z >= cz0; z--) w2.getOrCreateChunk(x, z);
        long diff = 0;
        for (int x = v.x - R; x <= v.x + R; x++) for (int z = v.z - R; z <= v.z + R; z++) for (int y = v.y - 12; y <= v.y + 16; y++)
            if (w1.getBlock(x, y, z) != w2.getBlock(x, y, z) || w1.getMeta(x, y, z) != w2.getMeta(x, y, z)) diff++;
        check(diff == 0, "a village is identical whichever order its chunks generate in (seamless across chunk borders)");
        int[] cnt = new int[256]; int roofs = 0, roofCells = 0;
        for (int x = v.x - R; x <= v.x + R; x++) for (int z = v.z - R; z <= v.z + R; z++) for (int y = v.y - 12; y <= v.y + 16; y++) {
            int b = w1.getBlock(x, y, z) & 0xFF; cnt[b]++;
            if (MarshintineDecor.isRoof(b, w1.getMeta(x, y, z))) roofs++;
        }
        for (MarshintineVillages.Op o : v.ops) if (o.id() == MarshintineVillages.ROOF) roofCells += (o.x1() - o.x0() + 1) * (o.y1() - o.y0() + 1) * (o.z1() - o.z0() + 1);
        check(w1.getBlock(v.x, v.y + 1, v.z) == MarshintineVillages.CAMPFIRE && cnt[MarshintineVillages.GRAVEL] > 100 && cnt[MarshintineVillages.LANTERN] >= 2 && cnt[MarshintineVillages.SIGNPOST] >= 2,
                "a town square with a cold campfire ring, gravel lanes, lantern posts and signposts");
        check(roofs > 40 && roofs < roofCells, "pitched roofs, with tiles fallen in (" + roofs + " of " + roofCells + " still on)");
        check(cnt[MarshintineVillages.COBWEB] > 0 && cnt[MarshintineVillages.MOSS] > 0 && cnt[MarshintineVillages.FERN] > 0, "overgrown: cobwebs, moss and ferns (" + cnt[MarshintineVillages.COBWEB] + ", " + cnt[MarshintineVillages.MOSS] + ", " + cnt[MarshintineVillages.FERN] + ")");
        long chests = loot.values().stream().filter(t -> t.equals("marshintine:abandoned_village_chest")).count(), cellar = loot.values().stream().filter(t -> t.equals("marshintine:village_cellar_chest")).count();
        check(chests >= 1 && cellar == 1 && MarshintineLootEngine.has("marshintine:abandoned_village_chest") && MarshintineLootEngine.has("marshintine:village_cellar_chest"),
                "left-behind chests (" + chests + ") and one cellar chest, with their loot tables");
        int[] c = v.cellar; boolean guard = false;
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) if ((w1.getBlock(c[0] + dx, c[1], c[2] + dz) & 0xFF) == MarshintineNewBlocks.MONSTER_CAGE) guard = true;
        check(guard, "the cellar has a hostile guard beside the chest");
        check(cnt[MarshintineVillages.FENCE] >= 12, "fencing: lantern posts, the well and any pens (" + cnt[MarshintineVillages.FENCE] + ")");
        // X-ray: from inside every cottage, each face of its walls and floor is drawn
        int missing = 0, faces = 0;
        for (int[] h : v.houses) { int[] r = xray(w1, (h[0] + h[2]) / 2, h[4] + 2, (h[1] + h[3]) / 2, h[0] - 3, h[2] + 3, h[1] - 3, h[3] + 3, h[4] - 6, h[4] + 10); missing += r[0]; faces += r[1]; }
        check(faces > 200 && missing == 0, "no X-ray holes in any cottage (" + faces + " faces, " + missing + " missing)");
    }

    static void empty() throws Exception {
        MarshintineVillagerEntity.VILLAGERS.clear();
        InfiniteChunkWorld w = world(MarshintineWorld114.GEN_VERSION);
        MarshintineVillages.Village v = found.get(0);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) w.getOrCreateChunk(Math.floorDiv(v.x, 16) + dx, Math.floorDiv(v.z, 16) + dz);
        check(MarshintineVillagerEntity.VILLAGERS.isEmpty(), "generating a village spawns nobody: it is empty");
        check(!MarshintineVillagerEntity.SPAWNING_ENABLED && MarshintineVillagerEntity.spawnVillager(MarshintineVillagerProfessions.Profession.MERCHANT, 0, 70, 0) == null && MarshintineVillagerEntity.VILLAGERS.isEmpty(),
                "villager spawning is switched off at its single entry point");
        String app = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(!app.contains("MarshintineVillageSpawningEngine.tick") && !app.contains("spawnVillager") && !app.contains("MarshintineWanderingMerchantEngine.tick"),
                "the game never spawns villagers or merchants (their AI is kept, switched off)");
    }

    static void saves() throws Exception {
        MarshintineVillages.Village v = found.get(0);
        InfiniteChunkWorld w = world(MarshintineWorld114.GEN_VERSION);
        Chunk c = w.getOrCreateChunk(Math.floorDiv(v.x, 16), Math.floorDiv(v.z, 16));
        MarshintineRegionStorage.ChunkSnapshot s = new MarshintineRegionStorage.ChunkSnapshot(c.cx, c.cz, MarshintineRegionStorage.copyChunkBlocks(c));
        s.meta = MarshintineRegionStorage.copyChunkMeta(c);
        Path f = Files.createTempFile("v115", ".rbiregionsxla");
        MarshintineRegionStorage.writeXlaRegion(f, List.of(s));
        InfiniteChunkWorld back = new InfiniteChunkWorld(); back.init(null);
        int n = MarshintineRegionStorage.readXlaRegion(f, back);
        Chunk b = back.chunks.get(InfiniteChunkWorld.key(c.cx, c.cz));
        boolean same = n == 1 && b != null;
        if (same) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = v.y - 8; y <= v.y + 14; y++) same &= c.get(lx, y, lz) == b.get(lx, y, lz) && c.meta(lx, y, lz) == b.meta(lx, y, lz);
        check(same, "a village chunk survives a region save and load, states included");
        byte[] msg = MarshintineCoop.chunkMsg(c);
        Chunk g = MarshintineCoop.readChunk(new java.io.DataInputStream(new java.io.ByteArrayInputStream(msg)));
        boolean coop = g != null;
        if (coop) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = v.y - 8; y <= v.y + 14; y++) coop &= c.get(lx, y, lz) == g.get(lx, y, lz) && c.meta(lx, y, lz) == g.meta(lx, y, lz);
        check(coop, "co-op guests receive village chunks from the host exactly");
    }

    static void docs() throws Exception {
        String log = Files.readString(ROOT.resolve("CHANGELOG.md")), structs = Files.readString(ROOT.resolve("data/marshintine_structures.rbis")), ids = Files.readString(ROOT.resolve("IDS.md"));
        check(log.contains("## Alpha v0.1.15") && structs.contains("marshintine:abandoned_village") && ids.contains("v0.1.15"), "CHANGELOG, IDS.md and the structure data cover v0.1.15");
        String[] ver = MarshintineVersion.NUMBER.split("\\.");
        check(Integer.parseInt(ver[1]) > 1 || (Integer.parseInt(ver[1]) == 1 && Integer.parseInt(ver[2]) >= 15), "version is Alpha v0.1.15 or later (" + MarshintineVersion.NUMBER + ")");
    }

    /** {missing, faces}: flood the open space inside a box; every face between it and a plain cube must be meshed. */
    static int[] xray(InfiniteChunkWorld w, int sx, int sy, int sz, int x0, int x1, int z0, int z1, int y0, int y1) {
        Map<Long, MarshintineMeshBuilder.MeshData> mesh = new HashMap<>();
        for (int cx = Math.floorDiv(x0, 16); cx <= Math.floorDiv(x1, 16); cx++) for (int cz = Math.floorDiv(z0, 16); cz <= Math.floorDiv(z1, 16); cz++) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(cx + dx, cz + dz);
            Chunk c = w.chunks.get(InfiniteChunkWorld.key(cx, cz));
            mesh.put(InfiniteChunkWorld.key(cx, cz), MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, 1L, 0, 0, 0, (byte) 0, 0f, true), 1));
        }
        Set<Long> drawn = new HashSet<>();
        for (var d : mesh.values()) { XrayTest.raster(d.opaque, d.opaqueVertices, drawn); XrayTest.raster(d.deep, d.deepVertices, drawn); }
        if (MarshintineMeshBuilder.isCutOccluder(w.getBlock(sx, sy, sz))) return new int[]{0, 0};
        ArrayDeque<int[]> q = new ArrayDeque<>(); Set<Long> seen = new HashSet<>();
        q.add(new int[]{sx, sy, sz}); seen.add(XrayTest.fk(0, sy, sx, sz));
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        int missing = 0, faces = 0;
        while (!q.isEmpty() && seen.size() < 60000) {
            int[] p = q.poll();
            for (int[] d : dirs) {
                int nx = p[0] + d[0], ny = p[1] + d[1], nz = p[2] + d[2];
                if (nx < x0 || nx > x1 || nz < z0 || nz > z1 || ny < y0 || ny > y1) continue;
                byte b = w.getBlockIfLoaded(nx, ny, nz);
                if (!MarshintineMeshBuilder.isCutOccluder(b)) { if (seen.add(XrayTest.fk(0, ny, nx, nz))) q.add(new int[]{nx, ny, nz}); continue; }
                int id = b & 0xFF;
                if (!(id == 10 || id == 171 || id == 172 || id == 3 || id == 2 || id == 1 || id == 4 || id == 25 || id == 98)) continue;
                if (id == 10 && w.getMeta(nx, ny, nz) != 0) continue;   // barrels draw their own faces too, but keep to plain cubes
                if (w.getBlock(p[0], p[1], p[2]) != 0) continue;   // seen from inside a slab, roof tile or plant: that shape may cover the face itself
                faces++;
                int axis = d[0] != 0 ? 0 : (d[1] != 0 ? 1 : 2);
                int plane = axis == 0 ? Math.max(p[0], nx) : axis == 1 ? Math.max(p[1], ny) : Math.max(p[2], nz);
                int u = axis == 0 ? ny : (axis == 1 ? nz : nx), vv = axis == 0 ? nz : (axis == 1 ? nx : ny);
                if (!drawn.contains(XrayTest.fk(axis, plane, u, vv))) { if (missing++ < 4) System.out.println("  missing face at " + nx + "," + ny + "," + nz + " id " + id + " from " + Arrays.toString(p)); }
            }
        }
        return new int[]{missing, faces};
    }
}
