package xyz.etworks.marshintine;
import java.nio.file.*;
import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
/**
 * Alpha v0.1.3 checks: options persistence, the 20-minute day, falling sand and gravel, waterlogged blocks
 * (fluids and meshing), flood-filled sky light, the shader-side held torch, glow lichen, heather, plant
 * collision, rebuilt icebergs, anchored kelp, the angler pier and the in-memory atlas fixes.
 */
public class V013Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static InfiniteChunkWorld w;
    static final int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;

    static MarshintineMeshBuilder.MeshData mesh(int cx, int cz, int held) {
        return MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, w.chunks.get(key(cx, cz)), 12345L, cx * 16 + 8, 600, cz * 16 + 8, held, 0f, true), 1);
    }
    /** {minX,minY,minZ,maxX,maxY,maxZ, sky, blk, minTileU, minTileV, minV-in-atlas} per quad */
    static List<float[]> quads(float[] v, int verts) {
        List<float[]> l = new ArrayList<>();
        for (int q = 0; q + 4 <= verts; q += 4) {
            float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f, v[q * F + 10], v[q * F + 11], 1e9f, 1e9f, 1e9f, -1e9f};
            for (int i = 0; i < 4; i++) { int o = (q + i) * F; for (int k = 0; k < 3; k++) { b[k] = Math.min(b[k], v[o + k]); b[3 + k] = Math.max(b[3 + k], v[o + k]); }
                b[8] = Math.min(b[8], v[o + 8]); b[9] = Math.min(b[9], v[o + 9]);
                float av = (v[o + 9] + v[o + 4]) / 16f; b[10] = Math.min(b[10], av); b[11] = Math.max(b[11], av); }
            l.add(b);
        }
        return l;
    }
    static void clear(int cx, int cz, int y0, int y1) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { Chunk c = w.getOrCreateChunk(cx + dx, cz + dz);
            for (int y = y0; y <= y1; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) c.set(x, y, z, (byte) 0); }
    }

    public static void main(String[] a) throws Exception {
        options();
        dayCycle();
        textures();
        collision();

        var S = MarshintineWorldgenSettings.load(Paths.get(TestPaths.p("/home/claude/work/proj/data/marshintine_worldgen.rbis")));
        RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 12345L);
        w = new InfiniteChunkWorld(); w.init(lp); MarshintineTerrainGen.active = S;
        WorldgenTest.S = S; WorldgenTest.w = w;

        MarshintineFallingBlocks.clear();
        for (int cx = 0; cx < 3; cx++) for (int cz = 0; cz < 3; cz++) w.getOrCreateChunk(cx, cz);
        check(MarshintineFallingBlocks.pendingChecks() == 0 && MarshintineFallingBlocks.ACTIVE.isEmpty(), "world generation schedules no gravity checks");

        falling();
        waterlogging();
        lighting();
        worldgen(S);

        System.out.println(fails == 0 ? "ALL V0.1.3 CHECKS PASSED" : fails + " V0.1.3 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------------------------------------
    static void options() throws Exception {
        Path dir = Files.createTempDirectory("opts");
        GameOptions.file = dir.resolve("options.properties");
        GameOptions.load(); // missing file: defaults
        check(GameOptions.fov == 75 && GameOptions.maxFps == 0 && GameOptions.Key.JUMP.code == org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE, "no options file: defaults (FOV 75, unlimited FPS, Space jumps)");
        GameOptions.fov = 103; GameOptions.renderDistance = 9; GameOptions.clouds = false; GameOptions.vsync = false; GameOptions.maxFps = 120;
        GameOptions.brightness = 0.8f; GameOptions.particles = 2; GameOptions.betterGrass = false; GameOptions.musicVolume = 0.25f; GameOptions.weatherVolume = 0f;
        GameOptions.mouseSensitivity = 0.7f; GameOptions.invertMouseY = true; GameOptions.autoJump = true;
        GameOptions.Key.JUMP.code = org.lwjgl.glfw.GLFW.GLFW_KEY_J; GameOptions.Key.HOTBAR_3.code = org.lwjgl.glfw.GLFW.GLFW_KEY_KP_3;
        check(GameOptions.save(), "options save");
        String txt = Files.readString(GameOptions.file, java.nio.charset.StandardCharsets.UTF_8);
        check(txt.contains("fov=103") && txt.contains("key.jump=" + org.lwjgl.glfw.GLFW.GLFW_KEY_J), "options.properties is readable key=value text");
        GameOptions.resetAll();
        GameOptions.load();
        check(GameOptions.fov == 103 && GameOptions.renderDistance == 9 && !GameOptions.clouds && !GameOptions.vsync && GameOptions.maxFps == 120
                && Math.abs(GameOptions.brightness - 0.8f) < 1e-3 && GameOptions.particles == 2 && !GameOptions.betterGrass
                && Math.abs(GameOptions.musicVolume - 0.25f) < 1e-3 && GameOptions.weatherVolume == 0f, "video and audio options survive a restart");
        check(Math.abs(GameOptions.mouseSensitivity - 0.7f) < 1e-3 && GameOptions.invertMouseY && GameOptions.autoJump
                && GameOptions.Key.JUMP.code == org.lwjgl.glfw.GLFW.GLFW_KEY_J && GameOptions.hotbarSlotFor(org.lwjgl.glfw.GLFW.GLFW_KEY_KP_3) == 2, "controls and rebound keys survive a restart");
        check(MarshintineLuantiPolishEngine.baseFov == 103 && MarshintineRenderTuning.renderDistance == 9 && !MarshintineSettingsScreen.renderClouds, "loading applies the options to the engine");
        Files.writeString(GameOptions.file, "fov=banana\nrenderDistance=999\nbrightness=NaN\nmaxFps=45\nclouds=maybe\nkey.jump=-7\nvolume.music=3\n# junk line without equals\n", java.nio.charset.StandardCharsets.UTF_8);
        GameOptions.load();
        check(GameOptions.fov == 75 && GameOptions.renderDistance == 6 && GameOptions.brightness == 0.5f && GameOptions.maxFps == 0 && GameOptions.clouds
                && GameOptions.Key.JUMP.code == org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE && GameOptions.musicVolume == 1.0f, "malformed values fall back to defaults (volumes clamp to 100%)");
        check(Math.abs(GameOptions.mouseDegreesPerPixel() - 0.12f) < 1e-4, "default sensitivity keeps the classic 0.12 degrees per pixel");
        GameOptions.resetAll();
    }

    static void dayCycle() {
        double t = 0; int steps = 0;
        boolean wrapped = false; double prev = 0;
        while (!wrapped) { t = MarshintineDayCycle.advance(t, 0.05f); steps++; if (t < prev) wrapped = true; prev = t; }
        check(Math.abs(steps * 0.05 - 1200.0) < 0.2, String.format("a full day takes 20 real minutes (%.1f s)", steps * 0.05));
        check(MarshintineDayCycle.partOfDay(0).equals("DAY") && MarshintineDayCycle.partOfDay(11999).equals("DAY") && MarshintineDayCycle.partOfDay(12000).equals("DUSK")
                && MarshintineDayCycle.partOfDay(13799).equals("DUSK") && MarshintineDayCycle.partOfDay(13800).equals("NIGHT") && MarshintineDayCycle.partOfDay(22199).equals("NIGHT")
                && MarshintineDayCycle.partOfDay(22200).equals("DAWN"), "10 min day, 1.5 min dusk, 7 min night, 1.5 min dawn");
        float noon = MarshintineDayCycle.sunPhase(6000), dusk = MarshintineDayCycle.sunPhase(12900), midnight = MarshintineDayCycle.sunPhase(18000);
        check(Math.abs(noon) < 1e-4 && dusk > 0.21f && dusk < 0.30f && Math.abs(midnight - 0.5f) < 1e-4, "sun is overhead at mid-day, setting at dusk, opposite at midnight");
        double sunUp = 0, nightSky = 0;
        for (int i = 0; i < 24000; i += 10) {
            double c = Math.cos(MarshintineDayCycle.sunPhase(i) * Math.PI * 2);
            if (c > 0) sunUp += 10; if (c < -0.2) nightSky += 10;   // the game's own sun-up and wisp/night tests
        }
        check(Math.abs(sunUp / 20 - 690) < 25, String.format("the sun is above the horizon for about 11.5 minutes (%.0f s)", sunUp / 20));
        check(Math.abs(nightSky / 20 - 465) < 40, String.format("stars, aurora and wisps get about 7.7 minutes of dark sky (%.0f s)", nightSky / 20));
        float maxJump = 0; float p0 = MarshintineDayCycle.sunPhase(0);
        for (int i = 1; i <= 24000; i++) { float p1 = MarshintineDayCycle.sunPhase(i); float d = Math.abs(p1 - p0); if (d > 0.5f) d = 1 - d; maxJump = Math.max(maxJump, d); p0 = p1; }
        check(maxJump < 1e-4, "sun, sky and fog move smoothly (largest step per tick " + maxJump + ")");
        check(Math.abs(MarshintineDayCycle.ticksFromSaved(9000f) - 9000) < 1e-6 && Math.abs(MarshintineDayCycle.sunPhase(MarshintineDayCycle.ticksFromSaved(0.5f)) - 0.5f) < 1e-4,
                "world.dat stores ticks; a v0.1.2 save's 0..1 time converts to the same sun position");
    }

    static void textures() {
        int cell = 4, W = cell * 16;
        int[] terr = new int[W * W], items = new int[W * W];
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            terr[(MarshintineTextureFixups.LICHEN_TILE_Y * cell + y) * W + MarshintineTextureFixups.LICHEN_TILE_X * cell + x] = (x == 0 && y == 0) ? 0xFF3050FF : 0xFF050508;
            int[] s = MarshintineAtlasMap.itemSlot(100);
            items[(s[1] * cell + y) * W + s[0] * cell + x] = 0xFFB070E0;
        }
        MarshintineTextureFixups.fixTerrain(terr, W, W, items, W, W);
        int lx = MarshintineTextureFixups.LICHEN_TILE_X * cell, ly = MarshintineTextureFixups.LICHEN_TILE_Y * cell;
        check((terr[ly * W + lx + 1] >>> 24) == 0 && (terr[ly * W + lx] >>> 24) == 0xFF, "glow lichen: black background keyed to alpha 0, the blue glow stays opaque");
        int hx = MarshintineTextureFixups.HEATHER_TILE_X * cell, hy = MarshintineTextureFixups.HEATHER_TILE_Y * cell;
        check(terr[hy * W + hx] == 0xFFB070E0, "the purple heather icon is copied into the free terrain tile");
        int[] t = MarshintineAtlasMap.terrainTile(100, 0);
        check(t[0] == MarshintineTextureFixups.HEATHER_TILE_X && t[1] == MarshintineTextureFixups.HEATHER_TILE_Y, "placed heather uses the purple tile (" + t[0] + "," + t[1] + "), not the green fern (14,1)");
        int[] wl = MarshintineAtlasMap.terrainTile(173, 1), dry = MarshintineAtlasMap.terrainTile(65, 1);
        check(wl[0] == dry[0] && wl[1] == dry[1], "waterlogged variants use their dry block's art");
    }

    static void collision() {
        int[] walk = {9, 23, 95, 99, 100, 101, 158, 159, 160, 161, 165, 166, 167};
        boolean ok = true; for (int id : walk) ok &= !MarshintineBlockProps.hasCollision(id);
        check(ok, "flowers, heather, reeds, berry bushes, barley, sea grass, kelp, coral fans and lichen are walk-through");
        check(!MarshintinePassiveMobs.solid((byte) 100) && !MarshintinePassiveMobs.solid((byte) 167), "mobs walk through heather and kelp too");
        check(MarshintineBlockProps.hasCollision(3) && MarshintineBlockProps.hasCollision(65) && MarshintineBlockProps.hasCollision(174) && MarshintinePassiveMobs.solid((byte) 174),
                "stone, slabs and waterlogged fences still block");
        check(MarshintineItemRegistry.get(100) != null, "heather keeps its item (selection box and breaking are unchanged)");
    }

    // ---------------------------------------------------------------------------------------------
    static void falling() {
        int cx = 30, cz = 30; w.getOrCreateChunk(cx, cz); clear(cx, cz, 590, 640);
        int x = cx * 16 + 8, z = cz * 16 + 8;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) w.setBlock(x + dx, 600, z + dz, (byte) 3);  // floor
        w.setBlock(x, 601, z, (byte) 3); w.setBlock(x, 602, z, (byte) 3);   // two-block pillar
        for (int y = 603; y <= 605; y++) w.setBlock(x, y, z, (byte) 57); // three sand on top
        w.setBlock(x, 606, z, (byte) 98);                                // gravel on top of that
        MarshintineFallingBlocks.clear();
        w.setBlock(x, 601, z, (byte) 0); // still held up by 602
        for (int i = 0; i < 10; i++) MarshintineFallingBlocks.step(w, null);
        check(MarshintineFallingBlocks.ACTIVE.isEmpty() && w.getBlock(x, 603, z) == 57, "supported sand does not move");
        w.setBlock(x, 602, z, (byte) 0);
        w.setBlock(x, 601, z, (byte) 0);
        int peak = 0;
        for (int i = 0; i < 200; i++) { MarshintineFallingBlocks.step(w, null); peak = Math.max(peak, MarshintineFallingBlocks.ACTIVE.size()); }
        check(peak >= 1, "removing the support turns the sand into falling block entities (" + peak + " in the air at once)");
        check(w.getBlock(x, 601, z) == 57 && w.getBlock(x, 602, z) == 57 && w.getBlock(x, 603, z) == 57 && w.getBlock(x, 604, z) == 98 && w.getBlock(x, 605, z) == 0,
                "the whole column cascades down and lands in order (3 sand, then gravel) on the floor");
        check(MarshintineFallingBlocks.ACTIVE.isEmpty() && MarshintineFallingBlocks.pendingChecks() == 0, "everything settles");
        // physics: vy -= 0.04, vy *= 0.98 per tick
        MarshintineFallingBlocks.Entity e = new MarshintineFallingBlocks.Entity(57, x + 3.5, 700, z + 3.5);
        float vy = 0; for (int i = 0; i < 3; i++) { vy -= 0.04f; vy *= 0.98f; }
        clear(cx, cz, 640, 720); MarshintineFallingBlocks.ACTIVE.add(e);
        for (int i = 0; i < 3; i++) MarshintineFallingBlocks.step(w, null);
        check(Math.abs(e.vy - vy) < 1e-6, "gravity is vy -= 0.04, vy *= 0.98 per tick");
        MarshintineFallingBlocks.clear();
        // landing on a slab pops off as an item
        w.setBlock(x + 2, 601, z, (byte) 65);
        w.setBlock(x + 2, 610, z, (byte) 98);
        List<int[]> dropped = new ArrayList<>();
        w.setBlock(x + 2, 609, z, (byte) 0);
        for (int i = 0; i < 120; i++) MarshintineFallingBlocks.step(w, (id, dx, dy, dz) -> dropped.add(new int[]{id, (int) Math.floor(dy)}));
        check(dropped.size() == 1 && dropped.get(0)[0] == 98 && w.getBlock(x + 2, 602, z) == 0 && w.getBlock(x + 2, 601, z) == 65, "gravel landing on a slab drops as an item and leaves the slab alone");
        // falls through water and replaces plants
        w.setBlock(x - 2, 601, z, (byte) 100); w.setWater(x - 2, 602, z, 0); w.setBlock(x - 2, 603, z, (byte) 57);
        for (int i = 0; i < 120; i++) MarshintineFallingBlocks.step(w, null);
        check(w.getBlock(x - 2, 601, z) == 57, "sand sinks through water and lands on the floor, replacing the heather");
        // despawn below the world
        MarshintineFallingBlocks.ACTIVE.add(new MarshintineFallingBlocks.Entity(57, 1e6 + 0.5, MIN_Y - 9, 1e6 + 0.5));
        for (int i = 0; i < 40; i++) MarshintineFallingBlocks.step(w, null);
        check(MarshintineFallingBlocks.ACTIVE.isEmpty(), "a falling block below Y " + (MIN_Y - 10) + " despawns");
        MarshintineFallingBlocks.ACTIVE.add(e); MarshintineFallingBlocks.clear();
        check(MarshintineFallingBlocks.ACTIVE.isEmpty(), "unloading the world clears falling blocks");
    }

    // ---------------------------------------------------------------------------------------------
    static void waterlogging() {
        // ids
        boolean ids = true;
        int[][] pairs = {{65, 173}, {67, 174}, {82, 175}, {53, 176}, {52, 177}, {68, 178}, {179, 180}, {66, 181}};
        for (int[] p : pairs) ids &= MarshintineWaterlogging.wetOf(p[0]) == p[1] && MarshintineWaterlogging.dryOf(p[1]) == p[0]
                && MarshintineItemRegistry.get(p[1]) != null && MarshintineItemRegistry.get(p[1]).block;
        check(ids, "waterlogged ids 173-181 pair with their dry blocks and are registered blocks");
        check(MarshintineItemRegistry.MAX_ID >= 181 && MarshintineItemRegistry.get(179).survivalObtainable, "cobblestone slab (179) is a normal block; registry covers 181 (v0.1.4 adds 182..186)");
        boolean drops = true; for (int[] p : pairs) drops &= MarshintineItemRegistry.get(p[1]).blockDropId == p[0];
        check(drops, "breaking a waterlogged block drops the dry item");

        // fluid: a waterlogged slab acts as a source on a dry floor
        int cx = 34, cz = 30; w.getOrCreateChunk(cx, cz); clear(cx, cz, 590, 620);
        int x = cx * 16 + 8, z = cz * 16 + 8;
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) w.setBlock(x + dx, 600, z + dz, (byte) 3);
        MarshintineFluidEngine.reset();
        w.setBlock(x, 601, z, (byte) 173);
        for (int i = 0; i < 40; i++) MarshintineFluidEngine.step(w);
        check(w.getBlock(x + 7, 601, z) == 6 && w.getFluidLevel(x + 7, 601, z) == 7 && w.getBlock(x + 8, 601, z) == 0 && w.getBlock(x, 601, z) == (byte) 173,
                "a waterlogged slab spreads water 7 blocks like a source and stays waterlogged");
        // replacing it with the dry slab (empty bucket) dries the flow
        w.setBlock(x, 601, z, (byte) 65);
        for (int i = 0; i < 60; i++) MarshintineFluidEngine.step(w);
        check(w.getBlock(x + 1, 601, z) == 0, "scooping it dry removes its water");
        // two waterlogged blocks with a gap make a new source between them
        w.setBlock(x, 601, z, (byte) 0);
        for (int i = 0; i < 20; i++) MarshintineFluidEngine.step(w);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) if (!(dz == 0 && Math.abs(dx) <= 1)) w.setBlock(x + dx, 601, z + dz, (byte) 3);
        w.setBlock(x - 1, 601, z, (byte) 174); w.setBlock(x + 1, 601, z, (byte) 180);
        for (int i = 0; i < 10; i++) MarshintineFluidEngine.step(w);
        check(w.getBlock(x, 601, z) == 6 && w.getFluidLevel(x, 601, z) == 0, "waterlogged blocks count as sources for infinite water");
        MarshintineFluidEngine.reset();

        // meshing: slab at the water surface draws its geometry and the water around it, with no inner water faces
        int mx = 38, mz = 30; w.getOrCreateChunk(mx, mz); clear(mx, mz, 590, 620);
        int bx = mx * 16 + 6, bz = mz * 16 + 6;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) { w.setBlock(bx + dx, 599, bz + dz, (byte) 3); w.setWater(bx + dx, 600, bz + dz, 0); }
        w.setBlock(bx, 600, bz, (byte) 173);
        MarshintineFluidEngine.reset();
        MarshintineMeshBuilder.MeshData md = mesh(mx, mz, 0);
        List<float[]> wq = quads(md.water, md.waterVertices);
        boolean topCovers = false; int sidesTouchingSlab = 0, inner = 0;
        for (float[] q : wq) {
            if (q[1] == q[4] && q[1] > 600.5f && q[0] <= bx && q[3] >= bx + 1 && q[2] <= bz && q[5] >= bz + 1) topCovers = true;
            boolean vertical = q[4] - q[1] > 0.05f;
            if (vertical && ((q[0] == q[3] && (q[0] == bx || q[0] == bx + 1) && q[2] >= bz && q[5] <= bz + 1)
                    || (q[2] == q[5] && (q[2] == bz || q[2] == bz + 1) && q[0] >= bx && q[3] <= bx + 1))) sidesTouchingSlab++;
            if (vertical && q[0] > bx - 2 && q[3] < bx + 3 && q[2] > bz - 2 && q[5] < bz + 3) inner++;
        }
        check(topCovers, "the waterlogged slab's cell gets a water surface (water pass)");
        check(sidesTouchingSlab == 0 && inner == 0, "no water side faces between water and the waterlogged cell (" + sidesTouchingSlab + "/" + inner + ")");
        boolean slabGeom = false; for (float[] q : quads(md.opaque, md.opaqueVertices)) if (q[1] == q[4] && Math.abs(q[1] - 600.5f) < 1e-4 && q[0] == bx && q[3] == bx + 1) slabGeom = true;
        check(slabGeom, "the slab itself is drawn in the opaque pass (top at y+0.5)");

        // the angler pier uses waterlogged posts and the lantern stands on a fence post
        int found = 0, wlPosts = 0, onPost = 0;
        outer:
        for (int r = 0; r < 160; r++) for (int ox = -r; ox <= r; ox++) for (int oz = -r; oz <= r; oz++) {
            if (Math.max(Math.abs(ox), Math.abs(oz)) != r) continue;
            Chunk c = w.getOrCreateChunk(ox, oz);
            if ((c.get(5, SEA_LEVEL + 3, 6) & 0xFF) == 82 && (c.get(11, SEA_LEVEL + 2, 8) & 0xFF) == 14) {
                found++;
                if ((c.get(5, SEA_LEVEL + 2, 6) & 0xFF) == 67) onPost++;
                for (int y = SEA_LEVEL - 10; y <= SEA_LEVEL; y++) if ((c.get(5, y, 6) & 0xFF) == 174) wlPosts++;
                if (found >= 3) break outer;
            }
        }
        check(found > 0 && onPost == found, "angler piers: the lantern stands on a fence post (" + onPost + "/" + found + ")");
        check(wlPosts > 0, "pier pilings under water are waterlogged fences (" + wlPosts + " cells)");
    }

    // ---------------------------------------------------------------------------------------------
    static void lighting() {
        int cx = 42, cz = 30; w.getOrCreateChunk(cx, cz); clear(cx, cz, 590, 640);
        int x = cx * 16 + 8, z = cz * 16 + 8;
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) w.setBlock(x + dx, 600, z + dz, (byte) 3);   // open floor
        w.setBlock(x, 602, z, (byte) 2);           // one-block overhang two above the floor (with a gap)
        for (int dx = 3; dx <= 5; dx++) for (int dz = -1; dz <= 1; dz++) w.setBlock(x + dx, 602, z + dz, (byte) 5);  // a leaf canopy
        MarshintineMeshBuilder.MeshData md = mesh(cx, cz, 0);
        float open = -1, under = -1, canopy = -1;
        for (float[] q : quads(md.opaque, md.opaqueVertices)) {
            if (!(q[1] == q[4] && Math.abs(q[1] - 601f) < 1e-4)) continue; // floor tops
            for (int i = (int) q[0]; i < (int) q[3]; i++) for (int k = (int) q[2]; k < (int) q[5]; k++) {
                if (i == x && k == z) under = q[6];
                if (i == x - 5 && k == z) open = q[6];
                if (i == x + 4 && k == z) canopy = q[6];
            }
        }
        check(open > 0.99f, "open ground gets full sky light (" + open + ")");
        check(under > 0.7f && under < open, String.format("floor under a one-block overhang is lit sideways, not black (%.2f)", under));
        check(canopy > 0.3f && canopy < under, String.format("under a 3x3 leaf canopy it is shaded but not black (%.2f)", canopy));
        // closed room: no sky light at all
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 610; y <= 614; y++) w.setBlock(x - 5 + dx, y, z + dz, (byte) 3);
        w.setBlock(x - 5, 612, z, (byte) 0); w.setBlock(x - 5, 611, z, (byte) 0);
        md = mesh(cx, cz, 0);
        float room = -1;
        for (float[] q : quads(md.opaque, md.opaqueVertices)) if (q[1] == q[4] && Math.abs(q[1] - 611f) < 1e-4 && q[0] <= x - 5 && q[3] >= x - 4 && q[2] <= z && q[5] >= z + 1) room = q[6];
        check(room == 0f, "a sealed room gets no sky light (" + room + ")");

        // held torch lives in the shader: the mesh is identical whether a torch is held or not
        MarshintineMeshBuilder.MeshData a = mesh(cx, cz, 0), b = mesh(cx, cz, 13);
        check(Arrays.equals(a.opaque, b.opaque), "holding a torch does not change chunk meshes (no global brightening, no re-meshing)");

        // glow lichen on a wall: one flat quad 0.04 off the wall
        clear(cx, cz, 620, 640);
        w.setBlock(x, 630, z, (byte) 3); w.setBlock(x + 1, 630, z, (byte) 95);
        md = mesh(cx, cz, 0);
        int lich = 0; boolean flush = false;
        for (float[] q : quads(md.opaque, md.opaqueVertices)) {
            if (q[1] < 629.9f || q[4] > 631.1f || q[0] < x + 0.9f || q[3] > x + 2.1f) continue;
            if (q[8] == 8 && q[9] == 2) { lich++; if (q[0] == q[3] && Math.abs(q[0] - (x + 1.04f)) < 1e-3) flush = true; }
        }
        check(lich == 1 && flush, "glow lichen is a single flat quad pressed 0.04 off the wall it grows on (" + lich + ")");

        // lantern: sides sample the cage rows only; cap and base the square cap region
        clear(cx, cz, 620, 640);
        w.setBlock(x, 630, z, (byte) 3); w.setBlock(x, 631, z, (byte) 82);
        md = mesh(cx, cz, 0);
        float sideV0 = 1, sideV1 = 0; int sides = 0, caps = 0; boolean capOk = true;
        for (float[] q : quads(md.opaque, md.opaqueVertices)) {
            if (q[1] < 630.99f || q[0] < x + 0.3f || q[3] > x + 0.7f || q[8] != 14) continue;
            if (q[4] - q[1] > 0.4f) { sides++; sideV0 = Math.min(sideV0, q[10]); sideV1 = Math.max(sideV1, q[11]); }
            else if (q[1] == q[4]) { caps++; capOk &= q[10] >= (10 + 4.4f / 16f) / 16f && q[11] <= (10 + 11.8f / 16f) / 16f; }
        }
        check(sides == 4 && sideV0 >= (10 + 4.4f / 16f) / 16f && sideV1 <= (10 + 11.8f / 16f) / 16f, "lantern sides sample only the cage, below the striped header");
        check(caps == 2 && capOk, "lantern lid and base sample the square cap region");
    }

    // ---------------------------------------------------------------------------------------------
    static void worldgen(MarshintineWorldgenSettings S) {
        // Icebergs
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int bergs = 0, grounded = 0, cols = 0, packed = 0, clearIce = 0, snowTop = 0, gaps = 0, maxTop = 0, minBottom = 999, highCols = 0;
        int[] start = WorldgenTest.find(c -> c.bergTop >= SEA_LEVEL + 10);
        check(start != null, "an iceberg exists near spawn (" + Arrays.toString(start) + ")");
        Set<Long> seen = new HashSet<>();
        for (int dx = -40; dx <= 40; dx++) for (int dz = -40; dz <= 40; dz++) {
            int wx = start[0] + dx, wz = start[1] + dz;
            MarshintineTerrainGen.column(12345L, wx, wz, S, ci);
            if (ci.bergTop == Integer.MIN_VALUE) continue;
            cols++;
            maxTop = Math.max(maxTop, ci.bergTop); minBottom = Math.min(minBottom, ci.bergBottom);
            if (ci.bergTop >= SEA_LEVEL + 8) highCols++;
            Chunk c = w.getOrCreateChunk(Math.floorDiv(wx, 16), Math.floorDiv(wz, 16));
            int lx = Math.floorMod(wx, 16), lz = Math.floorMod(wz, 16);
            boolean contiguous = true;
            for (int y = ci.bergBottom; y <= ci.bergTop; y++) {
                int b = c.get(lx, y, lz) & 0xFF;
                if (b == 157) packed++; else if (b == 156) clearIce++;
                if (b != 157 && b != 156 && b != 32) contiguous = false;
            }
            if (!contiguous) gaps++;
            if (ci.bergTop > SEA_LEVEL && (c.get(lx, ci.bergTop, lz) & 0xFF) == 32) snowTop++;
            if (ci.bergBottom < SEA_LEVEL - 4 && ci.bergTop > SEA_LEVEL) grounded++;
        }
        System.out.printf("  iceberg sample: %d columns, top up to Y %d, bottom down to Y %d, %d packed ice / %d clear ice cells%n", cols, maxTop, minBottom, packed, clearIce);
        check(cols > 150, "icebergs are wide (" + cols + " columns in one berg field)");
        check(maxTop >= 72 && maxTop <= 88 && minBottom <= 55 && minBottom >= 35, "icebergs rise to Y 72..88 and reach down to Y 35..55 (" + maxTop + ", " + minBottom + ")");
        check(grounded > cols * 0.6, "most iceberg columns straddle the waterline (" + grounded + "/" + cols + ")");
        check(packed > clearIce * 6, "iceberg bodies are opaque packed ice; clear ice only on the rims");
        check(gaps == 0, "iceberg columns are solid from bottom to top (no hollow or floating ice)");
        int above = 0; for (int dx = -40; dx <= 40; dx++) for (int dz = -40; dz <= 40; dz++) { MarshintineTerrainGen.column(12345L, start[0] + dx, start[1] + dz, S, ci); if (ci.bergTop > SEA_LEVEL) above++; }
        check(snowTop >= above * 0.95, "iceberg tops above Y 65 are snow (" + snowTop + "/" + above + ")");

        // Kelp: every kelp block sits on the seabed or on kelp, across many ocean chunks
        int kelp = 0, floating = 0, plants = 0, loosePlants = 0;
        for (BiomeProvider.Biome bio : new BiomeProvider.Biome[]{BiomeProvider.Biome.TROPICAL_SEA, BiomeProvider.Biome.DEEP_TROPICAL_SEA, BiomeProvider.Biome.TEMPERATE_SEA, BiomeProvider.Biome.DEEP_CORAL_SEA}) {
            int[] p = WorldgenTest.find(c -> c.biome == bio && c.islandDist < 0);
            if (p == null) continue;
            for (Chunk c : WorldgenTest.area(p[0], p[1], 3)) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = MIN_Y + 1; y <= SEA_LEVEL; y++) {
                int b = c.get(lx, y, lz) & 0xFF, below = c.get(lx, y - 1, lz) & 0xFF;
                if (b == 167) { kelp++; if (below == 6 || below == 0) floating++; }
                if (b == 166 || b == 165) { plants++; if (below == 6 || below == 0 || below == 167 || below == 166) loosePlants++; }
            }
        }
        check(kelp > 200 && floating == 0, "kelp always grows up from the seabed with no gaps (" + kelp + " kelp cells, " + floating + " floating)");
        check(plants > 50 && loosePlants == 0, "sea grass and coral fans sit on the sea floor (" + plants + " plants, " + loosePlants + " loose)");
    }
}
