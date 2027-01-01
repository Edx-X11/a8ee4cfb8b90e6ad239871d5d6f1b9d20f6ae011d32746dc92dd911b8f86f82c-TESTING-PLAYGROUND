package xyz.etworks.marshintine;

import java.util.*;

import static xyz.etworks.marshintine.MarshintineNewBlocks.*;

/**
 * Alpha v0.1.7 machines that run on the Marshdust tick (20 Hz): pistons and sticky pistons, hoppers, dispensers and
 * droppers, the Daylight / Night Sensor, the Player Sensor, detector rails and Sulfur Blasting Charges.
 *
 * <p>The engine owns no world: it works through the {@link MarshintineMarshdust} it is attached to (block ids and
 * state bytes) and a {@link Host} that the game supplies for items, arrows, rockets, explosions and sounds. Hoppers and
 * dispensers keep their items in the same container map as chests ("x,y,z" keys), so they save with the realm and open
 * in the chest screen.
 */
public final class MarshintineMechanisms {
    public static final int PUSH_LIMIT = 12;
    public static final int HOPPER_COOLDOWN = 8;          // ticks between moves (0.4 s)
    public static final float FUSE_SECONDS = 4f;
    public static final float BLAST_RADIUS = 3.6f;
    public static final int SENSOR_RANGE = 6;
    static final int SENSOR_PERIOD = 10;

    /** What the game provides. Every method has a do-nothing default so tests only fill what they check. */
    public interface Host {
        default void dropItem(int id, int count, int tag, double x, double y, double z, double vx, double vy, double vz) { }
        default void shootArrow(int itemId, double x, double y, double z, double vx, double vy, double vz) { }
        default void launchRocket(int tag, double x, double y, double z, double vx, double vy, double vz) { }
        default float daylight() { return 1f; }
        default double[] playerPos() { return null; }
        /** Hurts and knocks back creatures near a blast (the blocks are already handled). */
        default void explosion(double x, double y, double z, float radius) { }
        default void sound(String kind, double x, double y, double z) { }
        /** Removes one dropped item resting in the cell and returns {id, count, tag}, or null. */
        default int[] takeDropAt(int x, int y, int z) { return null; }
        default int[] containerIds(String key) { return null; }
        default int[] containerCounts(String key) { return null; }
        default int[] containerTags(String key) { return null; }
        default long seed() { return 0L; }
        /** 0 clear, 1 rain, 2 snow (for Wind Vanes; [[Baa Added Ideas]]). */
        default int weather() { return 0; }
        /** Maintenance 2026-12-25: a block a blast just removed (the game spills chests, hoppers and dispensers, frees piston heads ...). */
        default void blockBlasted(int x, int y, int z, int id, int meta) { }
        /** Maintenance 2026-12-25: true where a blast must leave the block (a Void Drive still holding items). */
        default boolean blastProof(int x, int y, int z) { return false; }
    }

    /** A lit charge counting down to its blast. */
    public static final class Primed {
        public double x, y, z, vy; public float fuse;
        Primed(double x, double y, double z, float fuse) { this.x = x; this.y = y; this.z = z; this.fuse = fuse; }
    }

    final MarshintineMarshdust md;
    public Host host = new Host() { };
    public final List<Primed> primed = new ArrayList<>();
    /** Blocks destroyed by blasts this tick: {x, y, z, id} (for particles). */
    public final List<int[]> blasted = new ArrayList<>();
    private final Map<Long, Integer> hopperWait = new HashMap<>();
    private final Map<Long, Boolean> lastPower = new HashMap<>();
    private final Random rng = new Random(0x5EED17L);
    private long tick;

    public MarshintineMechanisms(MarshintineMarshdust md) { this.md = md; }

    public static boolean isMachine(int id) {
        int b = id & 0xFF;
        return b == PISTON || b == HOPPER || b == DISPENSER || b == SENSOR || b == BLASTING_CHARGE || b == RAIL;
    }

    /** Maintenance 2026-12-25: the world's own container key (plain in the Highlands, d<dim>:x,y,z elsewhere), as chests use since v0.1.122. */
    static String key(int x, int y, int z) { return MarshintineStorage.chestKey(x, y, z); }

    /** Output level 0..15 of a v0.1.7 power source at (x,y,z): sensors and active detector rails. */
    public int sourceLevel(int x, int y, int z) {
        int b = md.id(x, y, z);
        int gauge = MarshintineIndustry.gaugeAt(x, y, z); if (gauge > 0) return gauge;   /* v0.1.238 a chest gauge gives how full its chest is */
        if (b == SENSOR) return md.meta(x, y, z) & 15;
        if (b == RAIL) {
            int m = md.meta(x, y, z);
            return MarshintineBlockStates.railKind(m) == 2 && (m & MarshintineBlockStates.RAIL_ACTIVE) != 0 ? 15 : 0;
        }
        return 0;
    }

    // ------------------------------------------------------------------------------------------
    // The tick (called by MarshintineMarshdust after its own work)
    // ------------------------------------------------------------------------------------------

    void step(Collection<Long> logic) {
        tick++;
        blasted.clear();
        for (long k : new ArrayList<>(logic)) {
            int x = MarshintineMarshdust.ux(k), y = MarshintineMarshdust.uy(k), z = MarshintineMarshdust.uz(k), b = md.id(x, y, z);
            switch (b) {
                case SENSOR -> { if ((tick + (k & 7)) % SENSOR_PERIOD == 0) updateSensor(x, y, z); }
                case PISTON -> { tickPiston(x, y, z, md.powerAt(x, y, z)); }
                case HOPPER -> tickHopper(k, x, y, z);
                case DISPENSER -> tickDispenser(x, y, z);
                case BLASTING_CHARGE -> { if (md.powerAt(x, y, z)) prime(x, y, z, FUSE_SECONDS); }
                default -> { }
            }
        }
        tickPrimed(MarshintineMarshdust.TICK);
    }

    // ------------------------------------------------------------------------------------------
    // Sensors
    // ------------------------------------------------------------------------------------------

    void updateSensor(int x, int y, int z) {
        int m = md.meta(x, y, z), kind = MarshintineBlockStates.sensorKind(m), lv;
        if (kind == 3) {
            lv = MarshintineBaa.windLevel(y, host.weather(), tick, x, z);
        } else if (kind == 2) {
            double[] p = host.playerPos();
            lv = 0;
            if (p != null) {
                double d = Math.sqrt(sq(p[0] - (x + 0.5)) + sq(p[1] + 0.9 - (y + 0.5)) + sq(p[2] - (z + 0.5)));
                lv = playerLevel(d);
            }
        } else {
            float day = Math.max(0f, Math.min(1f, host.daylight()));
            lv = Math.round((kind == 1 ? 1f - day : day) * 15f);
        }
        if ((m & 15) != lv) { md.w.setMeta(x, y, z, (m & ~15) | lv); md.toggled.add(new int[]{x, y, z, SENSOR, lv}); }
    }

    /** Player Sensor output for a distance: 15 within a block, falling to 1 at six blocks, 0 beyond. */
    public static int playerLevel(double d) {
        if (d > SENSOR_RANGE) return 0;
        if (d <= 1) return 15;
        return Math.max(1, (int) Math.round(15 - (d - 1) * 14.0 / (SENSOR_RANGE - 1)));
    }

    /** Right-click toggles a light sensor between daylight and night mode. */
    public boolean toggleSensor(int x, int y, int z) {
        if (md.id(x, y, z) != SENSOR) return false;
        int m = md.meta(x, y, z), kind = MarshintineBlockStates.sensorKind(m);
        if (kind == 2 || kind == 3) return false;
        md.w.setMeta(x, y, z, (m & 15) | ((kind == 1 ? 0 : 1) << 4));
        updateSensor(x, y, z);
        return true;
    }

    // ------------------------------------------------------------------------------------------
    // Pistons
    // ------------------------------------------------------------------------------------------

    void tickPiston(int x, int y, int z, boolean powered) {
        int m = md.meta(x, y, z);
        boolean ext = (m & MarshintineBlockStates.PISTON_EXTENDED) != 0;
        if (powered && !ext) extend(x, y, z);
        else if (!powered && ext) retract(x, y, z);
    }

    /** Blocks a piston can never move. */
    public static boolean immovable(int id) {
        int b = id & 0xFF;
        return b == 170 || b == MONSTER_CAGE || b == PISTON_HEAD || b == HOPPER || b == DISPENSER
                || b == 14 || b == 27 || b == 8 || b == 41 || b == SLATE_DOOR || b == 33 || b == 36
                || b == 31 || b == 69 || b == 70 || b == 73 || (b >= 221 && b <= 224)
                || b == 255;   /* v0.1.160 the shape host: carvings, banners and benches keep data by place, so they stay put */
    }

    /**
     * Maintenance 2026-12-29: blocks whose contents are kept by their place (a storage key), so a push would move the block
     * and leave what it holds behind (lost, or given to the next block set there): smokehouses and bloomeries, drying
     * racks, jars and crocks, Cooking Pots and plates, flower pots, shelves and lecterns, bee homes, waystations, barrels
     * and crates, frames and wall racks, beds. Takes the full id (flattened blocks have no meaning in the low byte).
     */
    public static boolean keepsByPlace(int full, int meta) {
        if (full == MarshintineIndustry.NEST_BOX) return true;   /* v0.1.263 its eggs */
        if (full == MarshintineIndustry.CHEESE_PRESS) return true;   /* v0.1.269 its milk and crowdie */
        if (MarshintineSmokeworks.isWorkshop(full) || MarshintineIndustry.isMachine(full) || full == MarshintineDrying.RACK || MarshintineBottles.isJar(full)
                || MarshintineLarder.isModel(full) || MarshintinePottery.isFlowerPot(full) || MarshintineBeds.isBed(full)) return true;
        if (full == MarshintineStates114.STONE_HOST) return MarshintineLibrary.isState(meta) || MarshintineBees.isHome(meta) || MarshintineWaystations.isState(meta);
        if (full == MarshintineDecor.WOOD_HOST) return meta == MarshintineDecor.WOOD_BARREL || meta == MarshintineDecor.WOOD_CRATE;
        return full >= 0 && full <= 255 && MarshintineDecor.mountKind(full, meta) != 0;
    }

    /** Things a push simply crushes (plants, wire, torches, buttons ...) - they pop off as items. */
    static boolean crushable(int id) {
        int b = id & 0xFF;
        if (b == 0) return false;
        if (MarshintineBlockProps.isReplaceableVegetation((byte) b)) return true;
        return b == MARSHDUST_WIRE || b == MARSHDUST_TORCH || b == MARSHDUST_REPEATER || b == BUTTON || b == PRESSURE_PLATE
                || b == RAIL || b == COBWEB || b == SPELEOTHEM || b == 13 || b == LILY_PAD || b == 34 || b == 37;
    }

    static boolean fluid(int id) { int b = id & 0xFF; return b == 0 || b == 6; }

    /** Pushes the line of blocks in front one step and puts the head out. Returns false if the line can't move. */
    public boolean extend(int x, int y, int z) {
        int m = md.meta(x, y, z), f = MarshintineBlockStates.facing6(m);
        int dx = MarshintineBlockStates.DX6[f], dy = MarshintineBlockStates.DY6[f], dz = MarshintineBlockStates.DZ6[f];
        int n = 0;
        int cx = x + dx, cy = y + dy, cz = z + dz;
        while (true) {
            if (cy < InfiniteChunkWorld.MIN_Y || cy >= InfiniteChunkWorld.MAX_Y - 1) return false;
            int b = md.w.getBlockIfLoaded(cx, cy, cz) & 0xFF;
            if (b == 0 || fluid(b) || crushable(b)) break;
            if (immovable(b) || (b == PISTON && (md.meta(cx, cy, cz) & MarshintineBlockStates.PISTON_EXTENDED) != 0)) return false;
            if (keepsByPlace(md.w.getBlockIdIfLoaded(cx, cy, cz), md.meta(cx, cy, cz))) return false;   // maintenance 2026-12-29
            if (++n > PUSH_LIMIT) return false;
            cx += dx; cy += dy; cz += dz;
        }
        // the end cell: crush what is there
        int endId = md.w.getBlockIfLoaded(cx, cy, cz) & 0xFF;
        if (crushable(endId)) { md.popped.add(new int[]{cx, cy, cz, endId, md.meta(cx, cy, cz)}); }
        // move from the far end back to the front
        for (int i = n; i >= 1; i--) {
            int sx = x + dx * i, sy = y + dy * i, sz = z + dz * i;
            int id = md.w.getBlockIdIfLoaded(sx, sy, sz), mm = md.meta(sx, sy, sz);   // v0.1.170 a flattened block moves as itself
            md.w.setBlock(sx + dx, sy + dy, sz + dz, id, mm);
        }
        md.w.setBlock(x + dx, y + dy, z + dz, PISTON_HEAD, f | (m & MarshintineBlockStates.PISTON_STICKY));
        md.w.setMeta(x, y, z, m | MarshintineBlockStates.PISTON_EXTENDED);
        md.toggled.add(new int[]{x, y, z, PISTON, 1});
        host.sound("piston_out", x + 0.5, y + 0.5, z + 0.5);
        return true;
    }

    /** Pulls the head back; a sticky piston brings the block in front of its head with it. */
    public void retract(int x, int y, int z) {
        int m = md.meta(x, y, z), f = MarshintineBlockStates.facing6(m);
        int dx = MarshintineBlockStates.DX6[f], dy = MarshintineBlockStates.DY6[f], dz = MarshintineBlockStates.DZ6[f];
        md.w.setMeta(x, y, z, m & ~MarshintineBlockStates.PISTON_EXTENDED);
        int hx = x + dx, hy = y + dy, hz = z + dz;
        if ((md.w.getBlockIfLoaded(hx, hy, hz) & 0xFF) == PISTON_HEAD) md.w.setBlock(hx, hy, hz, 0);
        if ((m & MarshintineBlockStates.PISTON_STICKY) != 0) {
            int fx = hx + dx, fy = hy + dy, fz = hz + dz;
            int b = md.w.getBlockIfLoaded(fx, fy, fz) & 0xFF;
            if (b != 0 && !fluid(b) && !crushable(b) && !immovable(b) && b != PISTON && !keepsByPlace(md.w.getBlockIdIfLoaded(fx, fy, fz), md.meta(fx, fy, fz))) {   // maintenance 2026-12-29
                int mm = md.meta(fx, fy, fz);
                int full = md.w.getBlockIdIfLoaded(fx, fy, fz);   // v0.1.170
                md.w.setBlock(fx, fy, fz, 0);
                md.w.setBlock(hx, hy, hz, full, mm);
            }
        }
        md.toggled.add(new int[]{x, y, z, PISTON, 0});
        host.sound("piston_in", x + 0.5, y + 0.5, z + 0.5);
    }

    /** Breaking an extended piston or its head removes the other part too. */
    public void onBroken(int x, int y, int z, int id, int meta) {
        int f = MarshintineBlockStates.facing6(meta);
        int dx = MarshintineBlockStates.DX6[f], dy = MarshintineBlockStates.DY6[f], dz = MarshintineBlockStates.DZ6[f];
        if (id == PISTON && (meta & MarshintineBlockStates.PISTON_EXTENDED) != 0 && md.id(x + dx, y + dy, z + dz) == PISTON_HEAD) md.w.setBlock(x + dx, y + dy, z + dz, 0);
        if (id == PISTON_HEAD && md.id(x - dx, y - dy, z - dz) == PISTON) {
            int pm = md.meta(x - dx, y - dy, z - dz);
            md.w.setMeta(x - dx, y - dy, z - dz, pm & ~MarshintineBlockStates.PISTON_EXTENDED);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Hoppers
    // ------------------------------------------------------------------------------------------

    static boolean isContainer(int id) { int b = id & 0xFF; return b == 14 || b == 27 || b == HOPPER || b == DISPENSER; }

    void tickHopper(long k, int x, int y, int z) {
        int m = md.meta(x, y, z);
        boolean locked = md.powerAt(x, y, z);
        if (locked != ((m & MarshintineBlockStates.HOPPER_LOCKED) != 0)) { m = locked ? m | MarshintineBlockStates.HOPPER_LOCKED : m & ~MarshintineBlockStates.HOPPER_LOCKED; md.w.setMeta(x, y, z, m); }
        if (locked) return;
        int wait = hopperWait.getOrDefault(k, 0);
        if (wait > 0) { hopperWait.put(k, wait - 1); return; }
        boolean moved = false;
        String self = key(x, y, z);
        int[] ids = host.containerIds(self), cnt = host.containerCounts(self);
        if (ids == null) return;
        // push one item out first
        int f = MarshintineBlockStates.facing6(m);
        if (f == 1) f = 0;
        int ox = x + MarshintineBlockStates.DX6[f], oy = y + MarshintineBlockStates.DY6[f], oz = z + MarshintineBlockStates.DZ6[f];
        if (isContainer(md.w.getBlockIfLoaded(ox, oy, oz))) {
            String dst = key(ox, oy, oz);
            for (int i = 0; i < ids.length; i++) if (ids[i] != 0 && cnt[i] > 0) {
                if (insert(dst, ids[i], 1, tagOf(self, i))) { cnt[i]--; if (cnt[i] == 0) { clearTag(self, i); ids[i] = 0; } moved = true; break; }
            }
        }
        // then pull one item in from above (a container, or an item lying on top)
        int above = md.w.getBlockIfLoaded(x, y + 1, z) & 0xFF;
        if (isContainer(above) && above != HOPPER) {
            String src = key(x, y + 1, z);
            int[] si = host.containerIds(src), sc = host.containerCounts(src);
            if (si != null) for (int i = 0; i < si.length; i++) if (si[i] != 0 && sc[i] > 0) {
                if (insert(self, si[i], 1, tagOf(src, i))) { sc[i]--; if (sc[i] == 0) { clearTag(src, i); si[i] = 0; } moved = true; break; }
            }
        } else if (above == 0 || !MarshintineMeshBuilder.isCutOccluder((byte) above)) {
            int[] d = host.takeDropAt(x, y + 1, z);
            if (d != null) {
                int left = d[1];
                while (left > 0 && insert(self, d[0], 1, d[2])) left--;
                if (left > 0) host.dropItem(d[0], left, d[2], x + 0.5, y + 1.2, z + 0.5, 0, 0, 0);
                moved = moved || left < d[1];
            }
        }
        if (moved) { hopperWait.put(k, HOPPER_COOLDOWN - 1); host.sound("hopper", x + 0.5, y + 0.5, z + 0.5); }
    }

    int tagOf(String key, int i) { int[] t = host.containerTags(key); return t == null || i >= t.length ? 0 : t[i]; }
    void clearTag(String key, int i) { int[] t = host.containerTags(key); if (t != null && i < t.length) t[i] = 0; }

    /** Puts items into a container, merging with matching stacks (tagged items take an empty slot each). */
    public boolean insert(String key, int id, int count, int tag) {
        int[] ids = host.containerIds(key), cnt = host.containerCounts(key);
        if (ids == null) return false;
        boolean tagged = BetaMenuSystem.tagged(id) || tag != 0;
        int max = Math.max(1, MarshintineItemRegistry.get(id) != null ? MarshintineItemRegistry.get(id).maxStack : 64);
        if (!tagged) for (int i = 0; i < ids.length; i++) if (ids[i] == id && cnt[i] + count <= max) { cnt[i] += count; return true; }
        for (int i = 0; i < ids.length; i++) if (ids[i] == 0 || cnt[i] == 0) {
            ids[i] = id; cnt[i] = count;
            int[] t = host.containerTags(key); if (t != null && i < t.length) t[i] = tag;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------
    // Dispensers and droppers
    // ------------------------------------------------------------------------------------------

    void tickDispenser(int x, int y, int z) {
        int m = md.meta(x, y, z);
        boolean p = md.powerAt(x, y, z);
        boolean was = (m & MarshintineBlockStates.DISP_TRIGGERED) != 0;
        if (p == was) return;
        md.w.setMeta(x, y, z, p ? m | MarshintineBlockStates.DISP_TRIGGERED : m & ~MarshintineBlockStates.DISP_TRIGGERED);
        if (p) fire(x, y, z);
    }

    /** Fires once: a dropper throws an item; a dispenser shoots arrows, launches rockets, lights charges or throws. */
    public boolean fire(int x, int y, int z) {
        int m = md.meta(x, y, z), f = MarshintineBlockStates.facing6(m);
        boolean dropper = (m & MarshintineBlockStates.DISP_DROPPER) != 0;
        String self = key(x, y, z);
        int[] ids = host.containerIds(self), cnt = host.containerCounts(self);
        if (ids == null) return false;
        List<Integer> full = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) if (ids[i] != 0 && cnt[i] > 0) full.add(i);
        if (full.isEmpty()) { host.sound("click_fail", x + 0.5, y + 0.5, z + 0.5); return false; }
        int slot = full.get(rng.nextInt(full.size()));
        int id = ids[slot], tag = tagOf(self, slot);
        int dx = MarshintineBlockStates.DX6[f], dy = MarshintineBlockStates.DY6[f], dz = MarshintineBlockStates.DZ6[f];
        double ox = x + 0.5 + dx * 0.7, oy = y + 0.5 + dy * 0.7 - (dy == 0 ? 0.15 : 0), oz = z + 0.5 + dz * 0.7;
        int fx = x + dx, fy = y + dy, fz = z + dz;
        boolean used = true;
        if (dropper && isContainer(md.w.getBlockIfLoaded(fx, fy, fz))) {
            used = insert(key(fx, fy, fz), id, 1, tag);
        } else if (!dropper && (id == 75 || id == 280)) {
            host.shootArrow(id, ox, oy, oz, dx * 22, dy * 22 + 1.2, dz * 22);
        } else if (!dropper && id == MarshintineFireworks.ROCKET) {
            host.launchRocket(tag, ox, oy, oz, dx * 2, 0, dz * 2);
        } else if (!dropper && id == BLASTING_CHARGE) {
            int here = md.w.getBlockIfLoaded(fx, fy, fz) & 0xFF;
            if (here == 0) prime(fx, fy, fz, FUSE_SECONDS, false); else used = false;
        } else if (!dropper && id == MarshintineItemRegistry.FLINT_AND_STEEL) {
            int here = md.w.getBlockIfLoaded(fx, fy, fz) & 0xFF;
            if (here == BLASTING_CHARGE) prime(fx, fy, fz, FUSE_SECONDS);
            used = false;   // the flint and steel stays (it only wears)
        } else {
            host.dropItem(id, 1, tag, ox, oy, oz, dx * 3 + (rng.nextDouble() - 0.5) * 0.6, dy * 3 + 1.0, dz * 3 + (rng.nextDouble() - 0.5) * 0.6);
        }
        if (used) { cnt[slot]--; if (cnt[slot] == 0) { ids[slot] = 0; clearTag(self, slot); } }
        host.sound(dropper ? "click" : "dispense", x + 0.5, y + 0.5, z + 0.5);
        return true;
    }

    // ------------------------------------------------------------------------------------------
    // Sulfur Blasting Charges
    // ------------------------------------------------------------------------------------------

    public void prime(int x, int y, int z, float fuse) { prime(x, y, z, fuse, true); }

    void prime(int x, int y, int z, float fuse, boolean removeBlock) {
        if (removeBlock) { if (md.id(x, y, z) != BLASTING_CHARGE) return; md.w.setBlock(x, y, z, 0); }
        primed.add(new Primed(x + 0.5, y, z + 0.5, fuse));
        host.sound("fuse", x + 0.5, y + 0.5, z + 0.5);
    }

    void tickPrimed(float dt) {
        List<Primed> blow = new ArrayList<>();
        for (Iterator<Primed> it = primed.iterator(); it.hasNext(); ) {
            Primed p = it.next();
            // fall until something solid is under the charge
            int below = md.w.getBlockIfLoaded((int) Math.floor(p.x), (int) Math.floor(p.y - 0.05), (int) Math.floor(p.z));
            if (!MarshintineMeshBuilder.isCutOccluder((byte) below) && p.y > InfiniteChunkWorld.MIN_Y) { p.vy = Math.max(-20, p.vy - 20 * dt); p.y += p.vy * dt; }
            else { p.vy = 0; p.y = Math.floor(p.y - 0.05) + 1; }
            p.fuse -= dt;
            if (p.fuse <= 0) { it.remove(); blow.add(p); }
        }
        for (Primed p : blow) explode(p.x, p.y + 0.5, p.z, BLAST_RADIUS);   // after the loop: a blast may light more charges
    }

    /**
     * Blows a rough sphere out of the ground. Soft blocks go first; bedrock, cages and water stay. About a third of the
     * blocks drop as items; other charges caught in the blast light with a short fuse.
     */
    public int explode(double cx, double cy, double cz, float radius) {
        int r = (int) Math.ceil(radius), removed = 0;
        Random br = new Random(Double.doubleToLongBits(cx * 31 + cy * 17 + cz) ^ host.seed());
        for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + y * y + z * z);
            int bx = (int) Math.floor(cx) + x, by = (int) Math.floor(cy) + y, bz = (int) Math.floor(cz) + z;
            if (by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) continue;
            int b = md.w.getBlockIfLoaded(bx, by, bz) & 0xFF;
            if (b == 0 || b == 6 || b == 170 || b == MONSTER_CAGE || host.blastProof(bx, by, bz)) continue;
            float hard = MarshintineBlockData.hardness((byte) b);
            double reach = radius * (0.75 + br.nextDouble() * 0.5) - Math.min(2.5, hard * 0.35);
            if (d > reach) continue;
            if (b == BLASTING_CHARGE) { md.w.setBlock(bx, by, bz, 0); primed.add(new Primed(bx + 0.5, by, bz + 0.5, 0.5f + br.nextFloat())); continue; }
            int m = md.meta(bx, by, bz);
            md.w.setBlock(bx, by, bz, 0);
            removed++;
            blasted.add(new int[]{bx, by, bz, b});
            if (br.nextInt(3) == 0) {
                MarshintineItemRegistry.Drop dr = MarshintineItemRegistry.blockDrop(b);
                MarshintineItemRegistry.ItemDef def = MarshintineItemRegistry.get(b);
                int drop = dr != null ? dr.id : def != null && def.survivalObtainable ? b : 0;
                if (drop > 0) host.dropItem(drop, 1, 0, bx + 0.5, by + 0.5, bz + 0.5, 0, 2, 0);
            }
            if (m != 0 && b == PISTON) onBroken(bx, by, bz, b, m);
            host.blockBlasted(bx, by, bz, b, m);   // maintenance 2026-12-25: a blasted chest, hopper or dispenser used to take its items with it
        }
        host.explosion(cx, cy, cz, radius);
        host.sound("blast", cx, cy, cz);
        return removed;
    }

    static double sq(double v) { return v * v; }
}
