package xyz.etworks.marshintine;

import java.util.*;

import static xyz.etworks.marshintine.MarshintineNewBlocks.*;

/**
 * Marshdust signal logic (Alpha v0.1.6), run at 20 logic ticks a second.
 *
 * <p><b>Sources</b>: Highland Levers (on), pressed Buttons and Pressure Plates, lit Marshdust Torches and powered
 * Repeaters (out of their front only). <b>Wire</b> carries 0..15, losing 1 per block, along the ground and up or down
 * one-block steps. A solid block is <i>strongly</i> powered by a lever, button or plate on it, a lit torch under it or a
 * powered repeater facing into it, and then powers every wire beside it at 15; it is <i>weakly</i> powered by a live wire
 * on top of it or beside it, which is enough to switch a torch off or work a door, but does not feed other wires.
 *
 * <p><b>Torches</b> invert: one goes out (after 1 tick) when the block it is mounted on is powered. <b>Repeaters</b>
 * read the cell behind them and switch their output after 1..4 ticks (right-click to set the delay); they only
 * output forward, so they also work as diodes. <b>Mechanisms</b> (timber doors, heavy slate doors, trapdoors, fence
 * gates and marsh lamps) follow any power beside them; doors, trapdoors and gates only change when the signal changes,
 * so they can still be opened by hand.
 */
public final class MarshintineMarshdust {
    public static final float TICK = 0.05f;
    static final int LEVER_OFF = 34, LEVER_ON = 37, DOOR_CLOSED = 33, DOOR_OPEN = 36, GATE = 68, GATE_OPEN = 71;
    static final int[][] N6 = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
    static final int[][] N4 = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}};

    final InfiniteChunkWorld w;
    /** Every logic block in loaded chunks. */
    final Set<Long> logic = new HashSet<>();
    private final Set<Long> indexedChunks = new HashSet<>();
    /** Mechanisms' last seen powered state (so hand-opened doors are left alone until the signal changes). */
    private final Map<Long, Boolean> lastPowered = new HashMap<>();
    /** Pending state changes: position -> {tick due, new state}. */
    private final Map<Long, int[]> scheduled = new HashMap<>();
    /** Button / plate release times (in ticks). */
    private final Map<Long, Integer> releaseAt = new HashMap<>();
    private float acc = 0f;
    long tick = 0;
    /** Blocks the last tick changed (for sounds); cleared every tick. */
    public final List<int[]> toggled = new ArrayList<>();
    /** Parts that lost the block holding them up this tick: {x, y, z, id, state}; the game drops them as items. */
    public final List<int[]> popped = new ArrayList<>();

    /** v0.1.7 machines (pistons, hoppers, dispensers, sensors, detector rails, blasting charges). */
    public final MarshintineMechanisms mech;

    public MarshintineMarshdust(InfiniteChunkWorld w) { this.w = w; this.mech = new MarshintineMechanisms(this); }

    public static boolean isLogic(int id) {
        int b = id & 0xFF;
        return b == MARSHDUST_WIRE || b == MARSHDUST_TORCH || b == MARSHDUST_REPEATER || b == BUTTON || b == PRESSURE_PLATE
                || b == SLATE_DOOR || b == TRAPDOOR || b == MARSH_LAMP || b == LEVER_OFF || b == LEVER_ON
                || b == DOOR_CLOSED || b == DOOR_OPEN || b == GATE || b == GATE_OPEN || MarshintineMechanisms.isMachine(b);
    }

    /** Position key: x 25 bits, z 25 bits, y 14 bits above the world's floor (v0.1.175: the realm is 16,384 blocks tall; was 13 bits, -4096..4095). */
    public static long pack(int x, int y, int z) { return ((long) (x & 0x1FFFFFF) << 39) | ((long) (z & 0x1FFFFFF) << 14) | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFF); }
    static int ux(long k) { return (int) (k >> 39); }
    static int uz(long k) { return (int) ((k >> 14) & 0x1FFFFFF) << 7 >> 7; }
    static int uy(long k) { return (int) (k & 0x3FFF) + InfiniteChunkWorld.MIN_Y; }

    int id(int x, int y, int z) { return w.getBlockIfLoaded(x, y, z) & 0xFF; }
    int meta(int x, int y, int z) { return w.getMeta(x, y, z); }

    /** Called whenever a block changes (placing, breaking, setBlock). */
    public void onBlockChanged(int x, int y, int z, int newId) {
        long k = pack(x, y, z);
        if (isLogic(newId)) logic.add(k); else { logic.remove(k); lastPowered.remove(k); scheduled.remove(k); releaseAt.remove(k); }
    }

    /** Adds the logic blocks of chunks loaded since the last call and forgets unloaded ones. */
    void indexChunks() {
        for (Map.Entry<Long, InfiniteChunkWorld.Chunk> e : w.chunks.entrySet()) {
            if (indexedChunks.contains(e.getKey())) continue;
            indexedChunks.add(e.getKey());
            InfiniteChunkWorld.Chunk c = e.getValue();
            for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
                byte[] sec = c.sections[s];
                if (sec == null) continue;
                for (int i = 0; i < 4096; i++) {
                    int b = sec[i] & 0xFF;
                    if (b == 0 || !isLogic(b)) continue;
                    int y = InfiniteChunkWorld.sectionBaseY(s) + (i >> 8), lx = (i >> 4) & 15, lz = i & 15;
                    logic.add(pack(c.cx * 16 + lx, y, c.cz * 16 + lz));
                }
            }
        }
        if (indexedChunks.size() > w.chunks.size()) {
            indexedChunks.retainAll(w.chunks.keySet());
            logic.removeIf(k -> !w.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(ux(k), 16), Math.floorDiv(uz(k), 16))));
        }
    }

    public void update(float dt) {
        acc += dt;
        int n = 0;
        while (acc >= TICK && n < 4) { acc -= TICK; n++; tickOnce(); }
        if (acc > TICK) acc = 0;
    }

    // ------------------------------------------------------------------------------------------
    // Power queries
    // ------------------------------------------------------------------------------------------

    /** True for a lever, button, plate or lit torch that is active (any of these powers what is around it). */
    boolean activeSource(int x, int y, int z) {
        int b = id(x, y, z), m;
        if (b == LEVER_ON) return true;
        if (b == BUTTON) return (meta(x, y, z) & MarshintineBlockStates.BTN_PRESSED) != 0;
        if (b == PRESSURE_PLATE) return (meta(x, y, z) & MarshintineBlockStates.PLATE_PRESSED) != 0;
        if (b == MARSHDUST_TORCH) { m = meta(x, y, z); return (m & MarshintineBlockStates.TORCH_OFF) == 0; }
        if (b == SENSOR || b == RAIL) return mech.sourceLevel(x, y, z) > 0;   // v0.1.7
        if (b == MarshintineStratosphere.STONE_HOST && MarshintineStratosphere.rodCharged(x, y, z)) return true;   // v0.1.19 struck lightning rod
        return false;
    }

    /** Powered repeater at (x,y,z) whose output points at (tx,ty,tz). */
    boolean repeaterInto(int x, int y, int z, int tx, int ty, int tz) {
        if (id(x, y, z) != MARSHDUST_REPEATER) return false;
        int m = meta(x, y, z);
        if ((m & MarshintineBlockStates.REP_POWERED) == 0) return false;
        int f = MarshintineBlockStates.repFacing(m);
        return y == ty && x + MarshintineBlockStates.FX[f] == tx && z + MarshintineBlockStates.FZ[f] == tz;
    }

    boolean solid(int x, int y, int z) { return MarshintineMeshBuilder.isCutOccluder(w.getBlockIfLoaded(x, y, z)); }

    /** Strong power of a solid block: lever / button / plate attached, lit torch underneath, repeater into it. */
    boolean strongPowered(int x, int y, int z) {
        if (!solid(x, y, z)) return false;
        for (int[] d : N6) {
            int nx = x + d[0], ny = y + d[1], nz = z + d[2];
            int b = id(nx, ny, nz);
            if (b == LEVER_ON) return true;
            if ((b == BUTTON || b == PRESSURE_PLATE) && activeSource(nx, ny, nz) && attachedTo(nx, ny, nz, x, y, z)) return true;
            if (b == MARSHDUST_TORCH && d[1] == -1 && activeSource(nx, ny, nz)) return true;   // lit torch below
            if (repeaterInto(nx, ny, nz, x, y, z)) return true;
        }
        return false;
    }

    /** Weak power of a solid block: a live wire on top of it or beside it. */
    boolean weakPowered(int x, int y, int z) {
        if (!solid(x, y, z)) return false;
        if (id(x, y + 1, z) == MARSHDUST_WIRE && MarshintineBlockStates.power(meta(x, y + 1, z)) > 0) return true;
        for (int[] d : N4) if (id(x + d[0], y, z + d[2]) == MARSHDUST_WIRE && MarshintineBlockStates.power(meta(x + d[0], y, z + d[2])) > 0) return true;
        return false;
    }

    boolean attachedTo(int sx, int sy, int sz, int bx, int by, int bz) {
        int b = id(sx, sy, sz);
        if (b == PRESSURE_PLATE) return bx == sx && bz == sz && by == sy - 1;
        int mt = MarshintineBlockStates.mount(meta(sx, sy, sz));
        return sx + MarshintineBlockStates.MX[mt] == bx && sy + MarshintineBlockStates.MY[mt] == by && sz + MarshintineBlockStates.MZ[mt] == bz;
    }

    /** Is the cell (a mechanism, wire end or repeater input) receiving power from anything beside it? */
    public boolean powerAt(int x, int y, int z) {
        for (int[] d : N6) {
            int nx = x + d[0], ny = y + d[1], nz = z + d[2];
            if (activeSource(nx, ny, nz)) return true;
            if (id(nx, ny, nz) == MARSHDUST_WIRE && MarshintineBlockStates.power(meta(nx, ny, nz)) > 0 && d[1] >= 0) return true;
            if (repeaterInto(nx, ny, nz, x, y, z)) return true;
            if (strongPowered(nx, ny, nz) || weakPowered(nx, ny, nz)) return true;
        }
        return false;
    }

    /** Repeater input: the cell behind it (a wire, source, powered block or repeater pointing in). */
    boolean repeaterInput(int x, int y, int z, int f) {
        int bx = x - MarshintineBlockStates.FX[f], bz = z - MarshintineBlockStates.FZ[f];
        int b = id(bx, y, bz);
        if (b == MARSHDUST_WIRE) return MarshintineBlockStates.power(meta(bx, y, bz)) > 0;
        if (activeSource(bx, y, bz)) return true;
        if (repeaterInto(bx, y, bz, x, y, z)) return true;
        return strongPowered(bx, y, bz) || weakPowered(bx, y, bz);
    }

    // ------------------------------------------------------------------------------------------
    // The tick
    // ------------------------------------------------------------------------------------------

    void tickOnce() {
        tick++;
        MarshintineStratosphere.tickRods();   // v0.1.19 a struck rod's pulse fades
        toggled.clear();
        indexChunks();
        popUnsupported();
        // buttons and plates spring back
        for (Iterator<Map.Entry<Long, Integer>> it = releaseAt.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, Integer> e = it.next();
            if (e.getValue() > tick) continue;
            long k = e.getKey(); it.remove();
            int x = ux(k), y = uy(k), z = uz(k), b = id(x, y, z);
            if (b == BUTTON) { w.setMeta(x, y, z, meta(x, y, z) & ~MarshintineBlockStates.BTN_PRESSED); toggled.add(new int[]{x, y, z, b, 0}); }
            if (b == PRESSURE_PLATE) { w.setMeta(x, y, z, meta(x, y, z) & ~MarshintineBlockStates.PLATE_PRESSED); toggled.add(new int[]{x, y, z, b, 0}); }
        }
        // apply due torch / repeater changes
        for (Iterator<Map.Entry<Long, int[]>> it = scheduled.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, int[]> e = it.next();
            if (e.getValue()[0] > tick) continue;
            long k = e.getKey(); it.remove();
            int x = ux(k), y = uy(k), z = uz(k), b = id(x, y, z), m = meta(x, y, z);
            boolean on = e.getValue()[1] != 0;
            if (b == MARSHDUST_TORCH) w.setMeta(x, y, z, on ? m & ~MarshintineBlockStates.TORCH_OFF : m | MarshintineBlockStates.TORCH_OFF);
            else if (b == MARSHDUST_REPEATER) w.setMeta(x, y, z, on ? m | MarshintineBlockStates.REP_POWERED : m & ~MarshintineBlockStates.REP_POWERED);
        }
        propagateWires();
        // torches and repeaters decide their next state
        for (long k : logic) {
            int x = ux(k), y = uy(k), z = uz(k), b = id(x, y, z);
            if (b == MARSHDUST_TORCH) {
                int m = meta(x, y, z), mt = MarshintineBlockStates.mount(m);
                int ax = x + MarshintineBlockStates.MX[mt], ay = y + MarshintineBlockStates.MY[mt], az = z + MarshintineBlockStates.MZ[mt];
                boolean want = !(strongPowered(ax, ay, az) || weakPowered(ax, ay, az));
                boolean lit = (m & MarshintineBlockStates.TORCH_OFF) == 0;
                if (want != lit && !scheduled.containsKey(k)) scheduled.put(k, new int[]{(int) tick + 1, want ? 1 : 0});
            } else if (b == MARSHDUST_REPEATER) {
                int m = meta(x, y, z);
                boolean want = repeaterInput(x, y, z, MarshintineBlockStates.repFacing(m));
                boolean on = (m & MarshintineBlockStates.REP_POWERED) != 0;
                if (want != on && !scheduled.containsKey(k)) scheduled.put(k, new int[]{(int) tick + MarshintineBlockStates.repDelay(m), want ? 1 : 0});
            }
        }
        // mechanisms follow the signal
        for (long k : new ArrayList<>(logic)) {
            int x = ux(k), y = uy(k), z = uz(k), b = id(x, y, z);
            if (b == MARSH_LAMP) {
                boolean p = powerAt(x, y, z), lit = (meta(x, y, z) & MarshintineBlockStates.LAMP_LIT) != 0;
                if (p != lit) { w.setMeta(x, y, z, p ? MarshintineBlockStates.LAMP_LIT : 0); toggled.add(new int[]{x, y, z, b, p ? 1 : 0}); }
                continue;
            }
            if (b != DOOR_CLOSED && b != DOOR_OPEN && b != SLATE_DOOR && b != TRAPDOOR && b != GATE && b != GATE_OPEN) continue;
            boolean p = powerAt(x, y, z);
            if ((b == DOOR_CLOSED || b == DOOR_OPEN || b == SLATE_DOOR) && !p) {   // a door listens to both halves
                if (isDoorPart(x, y + 1, z, b)) p = powerAt(x, y + 1, z);
                if (!p && isDoorPart(x, y - 1, z, b)) p = powerAt(x, y - 1, z);
            }
            Boolean last = lastPowered.put(k, p);
            if (last != null && last == p) continue;
            if (last == null && !p) continue;   // first look at an unpowered mechanism: leave it as it is
            setOpen(x, y, z, b, p);
        }
        mech.step(logic);   // v0.1.7 machines
    }

    /** Wire, plates and repeaters need solid ground; torches and buttons need the block they are mounted on. */
    void popUnsupported() {
        for (Iterator<Long> it = logic.iterator(); it.hasNext(); ) {
            long k = it.next();
            int x = ux(k), y = uy(k), z = uz(k), b = id(x, y, z);
            boolean ok = true;
            if (b == MARSHDUST_WIRE || b == PRESSURE_PLATE || b == MARSHDUST_REPEATER) ok = solidLoadedOrUnknown(x, y - 1, z);
            else if (b == MARSHDUST_TORCH || b == BUTTON) {
                int mt = MarshintineBlockStates.mount(meta(x, y, z));
                ok = solidLoadedOrUnknown(x + MarshintineBlockStates.MX[mt], y + MarshintineBlockStates.MY[mt], z + MarshintineBlockStates.MZ[mt]);
            }
            if (ok) continue;
            popped.add(new int[]{x, y, z, b, meta(x, y, z)});
            it.remove();
            w.setBlock(x, y, z, 0);
        }
    }

    /** Solid, or in a chunk that is not loaded (never pop things at the edge of the loaded world). */
    boolean solidLoadedOrUnknown(int x, int y, int z) {
        if (!w.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)))) return true;
        return solid(x, y, z);
    }

    boolean isDoorPart(int x, int y, int z, int b) {
        int n = id(x, y, z);
        if (b == SLATE_DOOR) return n == SLATE_DOOR;
        return n == DOOR_CLOSED || n == DOOR_OPEN;
    }

    /** Opens or closes a mechanism (both halves of a door). */
    void setOpen(int x, int y, int z, int b, boolean open) {
        if (b == DOOR_CLOSED || b == DOOR_OPEN) {
            int to = open ? DOOR_OPEN : DOOR_CLOSED;
            for (int dy = -1; dy <= 1; dy++) if (isDoorPart(x, y + dy, z, b) && id(x, y + dy, z) != to) { w.setBlock(x, y + dy, z, to); logic.add(pack(x, y + dy, z)); }
        } else if (b == SLATE_DOOR) {
            for (int dy = -1; dy <= 1; dy++) if (isDoorPart(x, y + dy, z, b)) {
                int m = meta(x, y + dy, z);
                w.setMeta(x, y + dy, z, open ? m | MarshintineBlockStates.DOOR_OPEN : m & ~MarshintineBlockStates.DOOR_OPEN);
            }
        } else if (b == TRAPDOOR) {
            int m = meta(x, y, z);
            w.setMeta(x, y, z, open ? m | MarshintineBlockStates.TRAP_OPEN : m & ~MarshintineBlockStates.TRAP_OPEN);
        } else if (b == GATE || b == GATE_OPEN) {
            int to = open ? GATE_OPEN : GATE;
            if (b != to) { w.setBlock(x, y, z, to); logic.add(pack(x, y, z)); }
        }
        toggled.add(new int[]{x, y, z, b, open ? 1 : 0});
    }

    /** Recomputes every wire's strength: 15 next to a source, minus 1 per wire block, through steps up and down. */
    void propagateWires() {
        Map<Long, Integer> power = new HashMap<>();
        ArrayDeque<long[]> q = new ArrayDeque<>();
        List<Long> wires = new ArrayList<>();
        for (long k : logic) {
            int x = ux(k), y = uy(k), z = uz(k);
            if (id(x, y, z) != MARSHDUST_WIRE) continue;
            wires.add(k);
            int src = 0;
            for (int[] d : N6) {
                int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                int lv = mech.sourceLevel(nx, ny, nz);   // v0.1.7 sensors give their own level
                if (lv > 0) { src = Math.max(src, lv); continue; }
                if (activeSource(nx, ny, nz) || repeaterInto(nx, ny, nz, x, y, z) || strongPowered(nx, ny, nz)) { src = 15; break; }
            }
            if (src > 0) { power.put(k, src); q.add(new long[]{k, src}); }
        }
        while (!q.isEmpty()) {
            long[] cur = q.poll();
            long k = cur[0]; int p = (int) cur[1];
            if (power.getOrDefault(k, 0) > p || p <= 1) continue;
            int x = ux(k), y = uy(k), z = uz(k);
            for (int[] d : N4) {
                int nx = x + d[0], nz = z + d[2];
                for (int dy = -1; dy <= 1; dy++) {
                    int ny = y + dy;
                    if (id(nx, ny, nz) != MARSHDUST_WIRE) continue;
                    if (dy == 1 && solid(x, y + 1, z)) continue;          // a block over us cuts the step up
                    if (dy == -1 && solid(nx, y, nz)) continue;           // a block beside us cuts the step down
                    long nk = pack(nx, ny, nz);
                    if (power.getOrDefault(nk, 0) >= p - 1) continue;
                    power.put(nk, p - 1);
                    q.add(new long[]{nk, p - 1});
                }
            }
        }
        for (long k : wires) {
            int x = ux(k), y = uy(k), z = uz(k);
            int want = power.getOrDefault(k, 0), m = meta(x, y, z);
            if ((m & 15) != want) w.setMeta(x, y, z, (m & ~15) | want);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Player actions
    // ------------------------------------------------------------------------------------------

    /** Presses a button for 1 s (stone) or 1.5 s (wooden). Returns false if it was already down. */
    public boolean pressButton(int x, int y, int z) {
        int m = meta(x, y, z);
        if ((m & MarshintineBlockStates.BTN_PRESSED) != 0) return false;
        w.setMeta(x, y, z, m | MarshintineBlockStates.BTN_PRESSED);
        releaseAt.put(pack(x, y, z), (int) tick + ((m & MarshintineBlockStates.BTN_WOOD) != 0 ? 30 : 20));
        return true;
    }

    /** Something stands on a plate: hold it down for at least another half second. */
    public void stepOnPlate(int x, int y, int z) {
        if (id(x, y, z) != PRESSURE_PLATE) return;
        int m = meta(x, y, z);
        if ((m & MarshintineBlockStates.PLATE_PRESSED) == 0) { w.setMeta(x, y, z, m | MarshintineBlockStates.PLATE_PRESSED); toggled.add(new int[]{x, y, z, PRESSURE_PLATE, 1}); }
        releaseAt.put(pack(x, y, z), (int) tick + 10);
    }

    /** Cycles a repeater's delay 1 -> 2 -> 3 -> 4 -> 1. */
    public void cycleRepeater(int x, int y, int z) {
        int m = meta(x, y, z);
        int d = MarshintineBlockStates.repDelay(m) % 4 + 1;
        w.setMeta(x, y, z, MarshintineBlockStates.repeater(MarshintineBlockStates.repFacing(m), d, (m & MarshintineBlockStates.REP_POWERED) != 0));
    }
}
