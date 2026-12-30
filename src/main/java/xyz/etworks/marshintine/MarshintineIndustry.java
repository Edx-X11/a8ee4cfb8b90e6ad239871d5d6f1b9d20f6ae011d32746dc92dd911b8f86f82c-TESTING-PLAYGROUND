package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.222 Highland Industry I: Wheels and Shafts. Turning power from water and wind, carried on timber axles,
 * driving the first machines.
 * <ul>
 *   <li><b>Waterwheel:</b> set it with water beside or under it. Still water turns it gently (4 power); flowing water
 *       twice as hard (8).</li>
 *   <li><b>Sail Windmill:</b> four canvas sails that need open air around them. The higher it stands the more wind it
 *       catches (2 to 16 power), more again in rain and most in a storm.</li>
 *   <li><b>Timber Axle:</b> carries turning power in a straight line, along the way it was set. A <b>Gear Housing</b>
 *       joins axles on any of its six sides, to turn corners and branch.</li>
 *   <li><b>Millstone:</b> grinds Cobblestone into Highland Gravel, Gravel into Gravisand, Sandstone into four Gravisand
 *       and a Bone into four Bone Meal (load 4).</li>
 *   <li><b>Saw Bench:</b> cuts any log into six of its planks (four by hand) and planks into four sticks (load 4).</li>
 * </ul>
 * Everything joined by axles shares its power: when the machines need more than the wheels give, everything turns
 * slower. A chest on top of a machine feeds it; a chest under it takes what it makes; otherwise use the machine to load
 * it or take its work out. Machines remember what they hold (data/industry.txt) and spill it when broken.
 */
public final class MarshintineIndustry {
    private MarshintineIndustry() {}

    public static final int AXLE = 1272, HOUSING = 1273, WATERWHEEL = 1274, WINDMILL = 1275, MILLSTONE = 1276, SAW = 1277, FIRST = 1272, LAST = 1277;
    public static final int CARRIER = 195;
    static final int PLANKS = 10, LOG = 4, STICK = 12, COBBLE = 171, GRAVEL = 98, SAND = 57, SANDSTONE = 229, BONE = MarshintineItemRegistry.BONE, BONE_MEAL = 463,
            WOOL = 30, COBALT = 85, SKY_LOG = 530, SKY_PLANKS = 531, CHEST = 14;
    public static final float LOAD = 4f, MILL_SECONDS = 4f, SAW_SECONDS = 2f, TURN_DEG = 120f;
    public static final int CAPACITY = 64;
    static final int W = MarshintineHome.T_WOOD, S = MarshintineHome.T_STONE, C = MarshintineHome.T_CLOTH, M = MarshintineLanterns.T_METAL;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isMachine(int id) { return id == MILLSTONE || id == SAW; }
    public static boolean isGenerator(int id) { return id == WATERWHEEL || id == WINDMILL; }
    /** Meta: an axle's axis (0 x, 1 y, 2 z); anything else's facing (0..3, as MarshintineBlockStates). */
    public static int axisOf(int flat, int meta) {
        if (flat == AXLE) return meta & 3;
        if (isGenerator(flat)) return (meta & 1) == 0 ? 2 : 0;   /* facing north/south: its axle runs along z */
        return -1;
    }

    static final String[][] DEFS = {
            {"timber_axle", "TIMBER AXLE", "Craft: a Stick, Timber Planks and a Stick in a column (makes four). Carries turning power in a line, along the way it was set"},
            {"gear_housing", "GEAR HOUSING", "Craft: four Timber Planks round a Timber Axle, a Cobalt Ingot under it. Joins axles on any of its six sides"},
            {"waterwheel", "WATERWHEEL", "Craft: eight Timber Planks round a Timber Axle. Set it with water beside or under it: still water gives 4 power, flowing water 8"},
            {"sail_windmill", "SAIL WINDMILL", "Craft: Heather Wool in the corners, Sticks on the sides and a Timber Axle in the middle. Needs open air round its sails; the higher, the more power (2 to 16), more in rain and storms"},
            {"millstone", "MILLSTONE", "Craft: three Cobblestone, a Timber Axle in the middle, three Cobblestone. Driven by an axle: grinds cobblestone to gravel, gravel to gravisand, sandstone to four gravisand, bones to four bone meal"},
            {"saw_bench", "SAW BENCH", "Craft: a Cobalt Ingot over three Timber Planks over two Sticks at the sides. Driven by an axle: cuts a log into six planks, planks into four sticks"}};
    static void register() {
        for (int i = 0; i < DEFS.length; i++) {
            int id = FIRST + i; boolean stone = id == MILLSTONE;
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, DEFS[i][0], DEFS[i][1], CARRIER, stone ? S : W, stone ? S : W, stone ? S : W, DEFS[i][2],
                    MarshintineFlatBlocks.SHAPE_CUBE, false, stone ? MarshintineFlatBlocks.STONE_CARRIER : PLANKS, stone ? MarshintineFlatBlocks.STONE_CARRIER : PLANKS, 0));
        }
    }
    static boolean planks(int id) { return id == PLANKS || id == SKY_PLANKS || (MarshintineFlatBlocks.isFlat(id) && MarshintineFlatBlocks.carrier(id) == PLANKS && MarshintineWoods.owns(id)); }
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 1 && p[0] == STICK && planks(p[1]) && p[2] == STICK) return new int[]{AXLE, 4};
        if (h != 3 || w != 3) return null;
        int c = p[4];
        if (c == AXLE) {
            boolean ring = true; for (int i : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) if (!planks(p[i])) ring = false;
            if (ring) return new int[]{WATERWHEEL, 1};
            if (p[0] == WOOL && p[2] == WOOL && p[6] == WOOL && p[8] == WOOL && p[1] == STICK && p[3] == STICK && p[5] == STICK && p[7] == STICK) return new int[]{WINDMILL, 1};
            if (p[0] == COBBLE && p[1] == COBBLE && p[2] == COBBLE && p[3] == 0 && p[5] == 0 && p[6] == COBBLE && p[7] == COBBLE && p[8] == COBBLE) return new int[]{MILLSTONE, 1};
            if (p[0] == 0 && planks(p[1]) && p[2] == 0 && planks(p[3]) && planks(p[5]) && p[6] == 0 && p[7] == COBALT && p[8] == 0) return new int[]{HOUSING, 1};
        }
        if (p[0] == 0 && p[1] == COBALT && p[2] == 0 && planks(p[3]) && planks(p[4]) && planks(p[5]) && p[6] == STICK && p[7] == 0 && p[8] == STICK) return new int[]{SAW, 1};
        return null;
    }

    // ---- what the machines make ---------------------------------------------------------------------------------------
    /** {output, count} for one item put in, or null when this machine won't take it. */
    public static int[] work(int machine, int in) {
        if (machine == MILLSTONE) {
            if (in == COBBLE) return new int[]{GRAVEL, 1};
            if (in == GRAVEL) return new int[]{SAND, 1};
            if (in == SANDSTONE) return new int[]{SAND, 4};
            if (in == BONE) return new int[]{BONE_MEAL, 4};
            return null;
        }
        if (machine == SAW) {
            if (in == LOG) return new int[]{PLANKS, 6};
            if (in == SKY_LOG) return new int[]{SKY_PLANKS, 6};
            if (MarshintineWoods.isLog(in)) return new int[]{MarshintineWoods.planks(MarshintineWoods.species(in)), 6};
            if (planks(in)) return new int[]{STICK, 4};
            return null;
        }
        return null;
    }

    /** One machine's load: what is in it, what is ready, and how far along the current piece is. */
    public static final class Box { public int in, inCount, out, outCount; public float done; boolean empty() { return inCount <= 0 && outCount <= 0; } }
    static final Map<String, Box> BOXES = new LinkedHashMap<>();
    static Path file;
    public static Box box(String key) { return BOXES.computeIfAbsent(key, k -> new Box()); }
    public static Box peek(String key) { return BOXES.get(key); }

    /** Advances one machine by dt seconds at the given speed (0..1); true when a piece came out. */
    public static boolean step(int machine, Box b, float speed, float dt) {
        if (b.inCount <= 0 || speed <= 0f) return false;
        int[] r = work(machine, b.in);
        if (r == null) { b.done = 0f; return false; }
        if (b.outCount > 0 && b.out != r[0] || b.outCount + r[1] > CAPACITY) return false;   /* full: waits to be emptied */
        b.done += dt * speed / (machine == MILLSTONE ? MILL_SECONDS : SAW_SECONDS);
        if (b.done < 1f) return false;
        b.done = 0f; b.inCount--; b.out = r[0]; b.outCount += r[1];
        if (b.inCount <= 0) { b.in = 0; b.inCount = 0; }
        return true;
    }
    public static boolean working(int machine, Box b) { return b != null && b.inCount > 0 && work(machine, b.in) != null && (b.outCount == 0 || b.out == work(machine, b.in)[0]) && b.outCount + work(machine, b.in)[1] <= CAPACITY; }

    // ---- the turning network -------------------------------------------------------------------------------------------
    /** The world as the machines see it. */
    public interface World {
        int flat(int x, int y, int z);
        int meta(int x, int y, int z);
        int block(int x, int y, int z);
        int fluidLevel(int x, int y, int z);
        boolean loaded(int x, int z);
    }
    static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    /** Whether this block passes turning to its neighbour that way. */
    public static boolean reaches(int flat, int meta, int dx, int dy, int dz) {
        if (flat == HOUSING || isMachine(flat)) return true;
        int a = axisOf(flat, meta);
        if (a < 0) return false;
        return a == 0 ? dy == 0 && dz == 0 : a == 1 ? dx == 0 && dz == 0 : dx == 0 && dy == 0;
    }
    static boolean carries(int flat) { return flat == AXLE || flat == HOUSING || isGenerator(flat); }
    static boolean water(int b) { return b == 6 || MarshintineWaterlogging.isWaterlogged(b); }

    /** The power a generator gives where it stands (0 when it can't turn). */
    public static float output(World w, int flat, int meta, int x, int y, int z, float weather) {
        if (flat == WATERWHEEL) {
            boolean wet = false, flowing = false;
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {1, -1, 0}, {-1, -1, 0}, {0, -1, 1}, {0, -1, -1}}) {
                int bx = x + d[0], by = y + d[1], bz = z + d[2];
                if (!water(w.block(bx, by, bz))) continue;
                wet = true; if (w.fluidLevel(bx, by, bz) != 0) flowing = true;
            }
            return !wet ? 0f : flowing ? 8f : 4f;
        }
        if (flat == WINDMILL) {
            int a = axisOf(flat, meta), open = 0, total = 0, fx = front(meta)[0], fz = front(meta)[1];
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {   /* the plane its sails sweep, a block out in front */
                int bx = (a == 0 ? x : x + u) + fx, bz = (a == 0 ? z + u : z) + fz, by = y + v;
                total++; if (w.block(bx, by, bz) == 0 && w.flat(bx, by, bz) == 0) open++;
            }
            if (open < total - 2) return 0f;
            float base = Math.max(2f, Math.min(16f, 4f + (y - InfiniteChunkWorld.SEA_LEVEL) / 8f));
            return base * weather;
        }
        return 0f;
    }

    /** Which way a facing (0..3) looks out: the model's front (built facing north) turned as the block is. */
    public static int[] front(int meta) { return switch (meta & 3) { case 1 -> new int[]{1, 0}; case 2 -> new int[]{0, 1}; case 3 -> new int[]{-1, 0}; default -> new int[]{0, -1}; }; }

    /** Every network's speed by block (0..1), and its supply and demand, from the last solve. */
    static final Map<Long, Float> SPEED = new ConcurrentHashMap<>();
    static final Map<Long, float[]> POWER = new ConcurrentHashMap<>();
    static final Map<Long, Float> ANGLE = new ConcurrentHashMap<>();
    public static float speedAt(int x, int y, int z) { return SPEED.getOrDefault(key(x, y, z), 0f); }

    /**
     * Works out every network among these places: what joins what (both sides must reach each other), the power the
     * generators give, what the working machines need, and so how fast each network turns.
     */
    public static void solve(World w, Collection<int[]> places, float weather) {
        Map<Long, int[]> at = new HashMap<>();
        for (int[] p : places) { int f = w.flat(p[0], p[1], p[2]); if (owns(f)) at.put(key(p[0], p[1], p[2]), new int[]{p[0], p[1], p[2], f, w.meta(p[0], p[1], p[2])}); }
        Set<Long> seen = new HashSet<>();
        Map<Long, Float> speed = new HashMap<>(); Map<Long, float[]> power = new HashMap<>();
        for (Map.Entry<Long, int[]> e : at.entrySet()) {
            if (seen.contains(e.getKey()) || !carries(e.getValue()[3])) continue;
            List<int[]> net = new ArrayList<>(); List<int[]> machines = new ArrayList<>();
            ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(e.getValue()); seen.add(e.getKey());
            while (!q.isEmpty()) {
                int[] c = q.poll(); net.add(c);
                if (isMachine(c[3])) { machines.add(c); continue; }   /* machines take power; they don't pass it on */
                for (int[] d : SIDES) {
                    if (!reaches(c[3], c[4], d[0], d[1], d[2])) continue;
                    long k = key(c[0] + d[0], c[1] + d[1], c[2] + d[2]);
                    int[] n = at.get(k);
                    if (n == null || seen.contains(k) || !reaches(n[3], n[4], -d[0], -d[1], -d[2])) continue;
                    seen.add(k); q.add(n);
                }
            }
            float supply = 0, demand = 0;
            for (int[] c : net) if (isGenerator(c[3])) supply += output(w, c[3], c[4], c[0], c[1], c[2], weather);
            for (int[] c : machines) if (working(c[3], BOXES.get(MarshintineStorage.chestKey(c[0], c[1], c[2])))) demand += LOAD;
            float s = supply <= 0 ? 0f : demand <= 0 ? 1f : Math.min(1f, supply / demand);
            for (int[] c : net) { long k = key(c[0], c[1], c[2]); speed.put(k, s); power.put(k, new float[]{supply, demand}); }
        }
        SPEED.keySet().retainAll(at.keySet()); POWER.keySet().retainAll(at.keySet());
        for (Long k : at.keySet()) { SPEED.put(k, speed.getOrDefault(k, 0f)); POWER.put(k, power.getOrDefault(k, new float[2])); }
    }
    static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF); }

    // ---- the mesher notes where they are (drawn each frame, turning) --------------------------------------------------
    static final Map<Long, int[]> FOUND = new ConcurrentHashMap<>();
    static final ThreadLocal<int[]> BUF = ThreadLocal.withInitial(() -> new int[0]);
    static final ThreadLocal<Integer> COUNT = ThreadLocal.withInitial(() -> 0);
    public static void begin() { COUNT.set(0); }
    public static void found(int x, int y, int z, int id, int meta) {
        int n = COUNT.get(); int[] b = BUF.get();
        if (b.length < (n + 1) * 5) { b = Arrays.copyOf(b, Math.max(40, b.length * 2)); BUF.set(b); }
        b[n * 5] = x; b[n * 5 + 1] = y; b[n * 5 + 2] = z; b[n * 5 + 3] = id; b[n * 5 + 4] = meta;
        COUNT.set(n + 1);
    }
    public static void publish(int baseWx, int baseWz, int yBase) {
        int n = COUNT.get();
        long k = MarshintineSwingLanterns.sectionKey(baseWx, baseWz, yBase);
        if (n == 0) FOUND.remove(k); else FOUND.put(k, Arrays.copyOf(BUF.get(), n * 5));
    }
    static List<int[]> places() { List<int[]> l = new ArrayList<>(); for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) l.add(new int[]{a[i], a[i + 1], a[i + 2]}); return l; }

    // ---- the game -----------------------------------------------------------------------------------------------------
    static float solveT;
    static World of(MarshintineGameApp app) {
        InfiniteChunkWorld cw = app.chunkWorld;
        return new World() {
            public int flat(int x, int y, int z) { return cw.getFlatIfLoaded(x, y, z); }
            public int meta(int x, int y, int z) { return cw.getMeta(x, y, z); }
            public int block(int x, int y, int z) { return cw.getBlockIfLoaded(x, y, z) & 0xFF; }
            public int fluidLevel(int x, int y, int z) { return cw.getFluidLevel(x, y, z); }
            public boolean loaded(int x, int z) { return cw.loadedAt(x, z); }
        };
    }
    static float weather(MarshintineGameApp app) {
        if (MarshintineVolumetricClouds.forceStorm) return 1.8f;
        return app.weather.current == WeatherSystem.Weather.RAIN ? 1.4f : 1f;
    }

    /** Once a frame: the networks (twice a second), the machines' work, chests above and below, and the turning. */
    static void tick(MarshintineGameApp app, float dt) {
        if (app.chunkWorld == null) return;
        World w = of(app);
        if ((solveT -= dt) <= 0f) { solveT = 0.5f; solve(w, places(), weather(app)); }
        for (int[] p : places()) {
            int f = w.flat(p[0], p[1], p[2]); long k = key(p[0], p[1], p[2]);
            float s = SPEED.getOrDefault(k, 0f);
            if (s > 0) ANGLE.merge(k, dt * TURN_DEG * s, (a, b) -> (a + b) % 360f);
            if (!isMachine(f)) continue;
            String ck = MarshintineStorage.chestKey(p[0], p[1], p[2]);
            Box b = box(ck);
            feedFromAbove(app, f, b, p[0], p[1], p[2]);
            if (step(f, b, s, dt)) SoundEngine.playBlock(f == MILLSTONE ? 171 : PLANKS, true);
            emptyBelow(app, b, p[0], p[1], p[2]);
            if (b.empty()) BOXES.remove(ck);
        }
    }
    static void feedFromAbove(MarshintineGameApp app, int machine, Box b, int x, int y, int z) {
        if (b.inCount >= CAPACITY || !MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF)) return;
        String ck = MarshintineStorage.chestKey(x, y + 1, z);
        int[] ids = app.menu.chestIds.get(ck), counts = app.menu.chestCounts.get(ck);
        if (ids == null || counts == null) return;
        for (int i = 0; i < ids.length; i++) {
            if (counts[i] <= 0 || work(machine, ids[i]) == null || b.inCount > 0 && b.in != ids[i]) continue;
            b.in = ids[i]; b.inCount++; counts[i]--; if (counts[i] <= 0) { counts[i] = 0; ids[i] = 0; }
            if (app.social != null) app.social.containerChanged(ck);
            return;
        }
    }
    static void emptyBelow(MarshintineGameApp app, Box b, int x, int y, int z) {
        if (b.outCount <= 0 || !MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y - 1, z) & 0xFF)) return;
        String ck = MarshintineStorage.chestKey(x, y - 1, z);
        int[] ids = app.menu.chestIds.computeIfAbsent(ck, kk -> new int[27]), counts = app.menu.chestCounts.computeIfAbsent(ck, kk -> new int[27]);
        int stack = Math.max(1, MarshintineItemRegistry.maxStack(b.out));
        boolean moved = false;
        for (int i = 0; i < ids.length && b.outCount > 0; i++) {
            if (counts[i] > 0 && ids[i] != b.out) continue;
            int n = Math.min(b.outCount, stack - counts[i]); if (n <= 0) continue;
            ids[i] = b.out; counts[i] += n; b.outCount -= n; moved = true;
        }
        if (b.outCount <= 0) { b.outCount = 0; b.out = 0; }
        if (moved && app.social != null) app.social.containerChanged(ck);
    }

    /** Places the held industry block: an axle along the face clicked, anything else facing the player. */
    static boolean place(MarshintineGameApp app, int id) {
        int[] t = app.targetBlock, p = app.placeBlock;
        if (t == null || p == null) return false;
        InfiniteChunkWorld cw = app.chunkWorld;
        if (p[1] < InfiniteChunkWorld.MIN_Y || p[1] >= InfiniteChunkWorld.MAX_Y || cw.getBlockIfLoaded(p[0], p[1], p[2]) != 0 && !water(cw.getBlockIfLoaded(p[0], p[1], p[2]) & 0xFF)) return true;
        if (app.collidesBoxAt(p[0], p[1], p[2])) return true;
        int dx = t[0] - p[0], dy = t[1] - p[1], dz = t[2] - p[2];
        int meta = id == AXLE ? (dx != 0 ? 0 : dy != 0 ? 1 : 2) : MarshintineBlockStates.facingFromYaw(app.yaw) & 3;
        cw.setBlockId(p[0], p[1], p[2], id); cw.setMeta(p[0], p[1], p[2], meta);
        if (app.net != null) app.net.sendBlock(p[0], p[1], p[2], id);
        app.consumeHeld(); SoundEngine.playBlock(id, false); app.swingTimer = 1f; solveT = 0f;
        return true;
    }

    /** Uses a machine (load it, take its work, or hear how it's doing) or any other part (how much power is about). */
    static void use(MarshintineGameApp app, int flat, int x, int y, int z) {
        String ck = MarshintineStorage.chestKey(x, y, z);
        int held = app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] & 0xFFFF : 0;
        float[] pw = POWER.getOrDefault(key(x, y, z), new float[2]); float sp = speedAt(x, y, z);
        String power = sp <= 0 ? "NO POWER" : Math.round(sp * 100) + "% SPEED (" + fmt(pw[0]) + " POWER, " + fmt(pw[1]) + " NEEDED)";
        if (!isMachine(flat)) {
            String what = flat == WATERWHEEL ? "THE WATERWHEEL" : flat == WINDMILL ? "THE WINDMILL" : flat == HOUSING ? "THE GEAR HOUSING" : "THE AXLE";
            if (sp <= 0 && isGenerator(flat)) app.chat.addMessage(what + " ISN'T TURNING: " + (flat == WATERWHEEL ? "IT NEEDS WATER BESIDE OR UNDER IT" : "ITS SAILS NEED OPEN AIR ROUND THEM"));
            else app.chat.addMessage(what + ": " + power);
            return;
        }
        Box b = box(ck);
        String name = flat == MILLSTONE ? "MILLSTONE" : "SAW BENCH";
        if (held != 0 && work(flat, held) != null) {
            if (b.inCount > 0 && b.in != held) { app.chat.addMessage("THE " + name + " IS WORKING " + itemName(b.in) + ": ONE KIND AT A TIME"); return; }
            int n = Math.min(app.menu.invCounts[app.selectedSlot], CAPACITY - b.inCount);
            if (n <= 0) { app.chat.addMessage("THE " + name + " IS FULL (" + CAPACITY + ")"); return; }
            b.in = held; b.inCount += n;
            if (!app.creative) { app.menu.invCounts[app.selectedSlot] -= n; if (app.menu.invCounts[app.selectedSlot] <= 0) { app.menu.invCounts[app.selectedSlot] = 0; app.menu.invIds[app.selectedSlot] = 0; app.menu.invTags[app.selectedSlot] = 0; } }
            app.chat.addMessage("LOADED " + n + " " + itemName(held) + " INTO THE " + name + (sp <= 0 ? ". IT NEEDS POWER: AN AXLE FROM A WATERWHEEL OR WINDMILL" : ""));
            solveT = 0f;
            return;
        }
        if (b.outCount > 0) { app.menu.giveOrDrop(b.out, b.outCount); app.chat.addMessage("TOOK " + b.outCount + " " + itemName(b.out)); b.outCount = 0; b.out = 0; return; }
        if (b.inCount > 0) { app.chat.addMessage("THE " + name + " IS WORKING " + b.inCount + " " + itemName(b.in) + ": " + power); return; }
        app.chat.addMessage("THE " + name + " IS EMPTY (" + power + "). " + (flat == MILLSTONE ? "IT GRINDS COBBLESTONE, GRAVEL, SANDSTONE AND BONES" : "IT CUTS LOGS AND PLANKS"));
    }
    static String fmt(float f) { return f == Math.floor(f) ? String.valueOf((int) f) : String.format(Locale.ROOT, "%.1f", f); }
    static String itemName(int id) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); return d == null ? "?" : d.displayName; }

    /** What a broken machine spills: {id, count} pairs (its box is forgotten). */
    public static List<int[]> broken(String key) {
        Box b = BOXES.remove(key); List<int[]> out = new ArrayList<>();
        if (b == null) return out;
        if (b.inCount > 0 && b.in != 0) out.add(new int[]{b.in, b.inCount});
        if (b.outCount > 0 && b.out != 0) out.add(new int[]{b.out, b.outCount});
        return out;
    }

    public static void open(Path realmFolder) {
        BOXES.clear(); SPEED.clear(); POWER.clear(); ANGLE.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("industry.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 6) continue;
                try {
                    Box b = new Box();
                    b.in = Integer.parseInt(p[1]); b.inCount = clamp(Integer.parseInt(p[2])); b.out = Integer.parseInt(p[3]); b.outCount = clamp(Integer.parseInt(p[4]));
                    float d = Float.parseFloat(p[5]); b.done = Float.isFinite(d) ? Math.max(0f, Math.min(1f, d)) : 0f;
                    if (MarshintineItemRegistry.get(b.in) == null) { b.in = 0; b.inCount = 0; }
                    if (MarshintineItemRegistry.get(b.out) == null) { b.out = 0; b.outCount = 0; }
                    if (!b.empty()) BOXES.put(p[0], b);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static int clamp(int n) { return Math.max(0, Math.min(CAPACITY, n)); }
    public static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Box> e : BOXES.entrySet()) { Box b = e.getValue(); if (!b.empty()) lines.add(e.getKey() + " " + b.in + " " + b.inCount + " " + b.out + " " + b.outCount + " " + b.done); }
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- the look (sixteenths; drawn each frame so the turning parts turn) -------------------------------------------
    static final float[] OAK = {0.62f, 0.45f, 0.29f}, DARK = {0.42f, 0.30f, 0.19f}, IRON = {0.34f, 0.35f, 0.39f}, STONE = {0.74f, 0.72f, 0.68f}, CANVAS = {0.93f, 0.9f, 0.82f};
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }
    /** The still parts, drawn as if facing north (generators' axles along z). */
    public static List<float[]> still(int flat) {
        List<float[]> l = new ArrayList<>();
        switch (flat) {
            case HOUSING -> {
                l.add(p(1, 1, 1, 15, 15, 15, W, DARK, 1f));
                for (int cx : new int[]{0, 13}) for (int cy : new int[]{0, 13}) for (int cz : new int[]{0, 13}) l.add(p(cx, cy, cz, cx + 3, cy + 3, cz + 3, M, IRON, 1f));   /* iron corners */
            }
            case WATERWHEEL -> { l.add(p(5, 5, 0, 11, 11, 3, W, DARK, 0.9f)); l.add(p(5, 5, 13, 11, 11, 16, W, DARK, 0.9f)); }   /* bearings at either end */
            case WINDMILL -> { l.add(p(2, 2, 4, 14, 14, 16, W, DARK, 1f)); l.add(p(1, 13, 3, 15, 15, 16, W, OAK, 0.9f)); }   /* the mill's cap */
            case MILLSTONE -> { l.add(p(1, 0, 1, 15, 6, 15, S, STONE, 0.92f)); l.add(p(0, 5, 0, 16, 7, 16, W, DARK, 0.9f)); }   /* the bed stone in a wooden trough */
            case SAW -> {
                l.add(p(0, 10, 3, 16, 12, 13, W, OAK, 1f));   /* the bench top */
                for (float[] g : new float[][]{{1, 3.5f}, {13, 3.5f}, {1, 10.5f}, {13, 10.5f}}) l.add(p(g[0], 0, g[1], g[0] + 2, 10, g[1] + 2, W, DARK, 0.9f));
                l.add(p(7.4f, 10, 3, 8.6f, 12.1f, 13, W, DARK, 0.5f));   /* the slot */
            }
            default -> { }
        }
        return l;
    }
    /**
     * The turning parts at rest, in two sets: the first drawn as it is, the second turned an eighth more (so a wheel
     * of boxes reads as round). The turning axis runs along z through the middle (for the millstone, y; for the saw, x).
     */
    public static List<float[]>[] turning(int flat) {
        @SuppressWarnings("unchecked") List<float[]>[] s = new List[]{new ArrayList<float[]>(), new ArrayList<float[]>()};
        switch (flat) {
            case AXLE -> {
                s[0].add(p(6, 6, 0, 10, 10, 16, W, OAK, 1f));
                s[0].add(p(5.6f, 5.6f, 1, 10.4f, 10.4f, 2.5f, M, IRON, 1f)); s[0].add(p(5.6f, 5.6f, 13.5f, 10.4f, 10.4f, 15, M, IRON, 1f));
            }
            case HOUSING -> { for (int k = 0; k < 2; k++) { s[k].add(p(7, 15, 2.5f, 9, 16.4f, 13.5f, M, IRON, 0.9f)); s[k].add(p(2.5f, 15, 7, 13.5f, 16.4f, 9, M, IRON, 0.9f)); } s[0].add(p(5.5f, 15, 5.5f, 10.5f, 16.6f, 10.5f, M, IRON, 1f)); }   /* a cog turning on top */
            case WATERWHEEL -> {
                s[0].add(p(6, 6, 0, 10, 10, 16, W, OAK, 1f));   /* the axle through it */
                for (int k = 0; k < 8; k++) {
                    List<float[]> t = s[k % 2]; int q = k / 2;   /* q quarter-turns, then (odd) an eighth more */
                    t.add(rot(p(7.2f, 8, 4.5f, 8.8f, 29, 5.7f, W, DARK, 0.92f), q)); t.add(rot(p(7.2f, 8, 10.3f, 8.8f, 29, 11.5f, W, DARK, 0.92f), q));   /* spokes, both sides */
                    t.add(rot(p(7.0f, 22, 3.5f, 9.0f, 30, 12.5f, W, OAK, 1f), q));   /* a paddle */
                    t.add(rot(p(-0.6f, 28, 3.8f, 16.6f, 29.6f, 5.2f, W, DARK, 0.85f), q)); t.add(rot(p(-0.6f, 28, 10.8f, 16.6f, 29.6f, 12.2f, W, DARK, 0.85f), q));   /* the rims */
                }
            }
            case WINDMILL -> {
                s[0].add(p(5, 5, -7, 11, 11, 4, W, OAK, 1f));   /* the hub on its windshaft, out in front of the cap */
                for (int k = 0; k < 4; k++) {
                    List<float[]> t = s[0];
                    t.add(rot(p(7, 8, -7, 9, 48, -5, W, DARK, 1f), k));   /* the stock */
                    t.add(rot(p(9, 14, -6.4f, 19, 47, -5.6f, C, CANVAS, 1f), k));   /* the canvas */
                    for (int r = 0; r < 5; r++) t.add(rot(p(9, 14 + r * 8, -7.2f, 19.5f, 15 + r * 8, -4.8f, W, OAK, 0.9f), k));   /* the bars across it */
                    t.add(rot(p(18.5f, 14, -7.2f, 19.5f, 47, -4.8f, W, OAK, 0.9f), k));
                }
            }
            case MILLSTONE -> {
                for (int k = 0; k < 2; k++) s[k].add(p(2, 7, 2, 14, 12.5f, 14, S, STONE, k == 0 ? 1f : 0.96f));   /* the runner stone, round in two squares */
                s[0].add(p(7, 12.5f, 7, 9, 16, 9, W, DARK, 1f)); s[0].add(p(7, 13.5f, 9, 9, 15, 15.5f, W, OAK, 1f));   /* spindle and handle */
            }
            case SAW -> { for (int k = 0; k < 2; k++) s[k].add(p(7.6f, 6, 3, 8.4f, 16, 13, M, IRON, k == 0 ? 1.15f : 1.05f)); }   /* the blade, round in two squares */
            default -> { }
        }
        return s;
    }
    /** A copy of the parts darkened by the light where they are. */
    static List<float[]> lit(List<float[]> parts, float light) {
        List<float[]> l = new ArrayList<>(parts.size());
        for (float[] q : parts) { float[] c = q.clone(); c[7] *= light; c[8] *= light; c[9] *= light; l.add(c); }
        return l;
    }
    /** A quarter-turn q times about the middle, in the plane of x and y. */
    static float[] rot(float[] b, int q) {
        for (int i = 0; i < (q & 3); i++) { float x0 = b[0], y0 = b[1], x1 = b[3], y1 = b[4]; b[0] = 16 - y1; b[3] = 16 - y0; b[1] = x0; b[4] = x1; }
        return b;
    }

    /** Draws every industry block near the camera: still parts, then the turning ones at their angle. */
    static void render(MarshintineGameApp app) {
        if (FOUND.isEmpty() || app.terrainTexId == 0) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, app.terrainTexId);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        float light = Math.max(0.35f, (float) Math.max(0, Math.min(1, 0.5 + Math.cos(app.worldTime * Math.PI * 2.0) * 0.9)));
        for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) {
            int x = a[i], y = a[i + 1], z = a[i + 2], id = a[i + 3], meta = a[i + 4];
            if (Math.abs(x - app.px) > 80 || Math.abs(z - app.pz) > 80) continue;
            float ang = ANGLE.getOrDefault(key(x, y, z), 0f);
            glPushMatrix(); glTranslated(x + 0.5, y + 0.5, z + 0.5);
            orient(id, meta);
            glTranslated(-0.5, -0.5, -0.5);
            MarshintineSwingLanterns.drawParts(lit(still(id), light));
            List<float[]>[] tp = turning(id);
            for (int set = 0; set < 2; set++) {
                if (tp[set].isEmpty()) continue;
                glPushMatrix(); glTranslated(0.5, 0.5, 0.5);
                float spin = ang + set * 45f;
                if (id == MILLSTONE || id == HOUSING) glRotatef(spin, 0, 1, 0); else if (id == SAW) glRotatef(spin, 1, 0, 0); else glRotatef(spin, 0, 0, 1);
                glTranslated(-0.5, -0.5, -0.5);
                MarshintineSwingLanterns.drawParts(lit(tp[set], light));
                glPopMatrix();
            }
            glPopMatrix();
        }
        glPopAttrib(); glColor3f(1f, 1f, 1f);
    }
    /** Turns the model's frame (built facing north, turning about z) to the block's own. */
    static void orient(int id, int meta) {
        if (id == AXLE) { int a = meta & 3; if (a == 0) glRotatef(90f, 0, 1, 0); else if (a == 1) glRotatef(90f, 1, 0, 0); return; }
        if (id == HOUSING || id == MILLSTONE) return;
        glRotatef(-90f * (meta & 3), 0, 1, 0);
    }

    /** Icons: the still and turning parts together, as at rest. */
    public static int[] iconAt(int id, int S) {
        List<float[]> l = new ArrayList<>(still(id)); List<float[]>[] t = turning(id); l.addAll(t[0]);
        if (id == WATERWHEEL || id == WINDMILL) { List<float[]> m = new ArrayList<>(); for (float[] q : l) { float[] c = q.clone(); float s = 16f / 60f; for (int k : new int[]{0, 1, 3, 4}) c[k] = 8 + (c[k] - 8) * (id == WINDMILL ? s : 0.5f); m.add(c); } l = m; }
        return MarshintineHome.iconFromParts(l, S, (tile, size) -> tile == M ? MarshintineLanterns.face(tile, size) : MarshintineHome.face(tile, size));
    }
}
