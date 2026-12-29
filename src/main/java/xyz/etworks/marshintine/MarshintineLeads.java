package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.201: leads and Highland garrons.
 * <ul>
 *   <li><b>Lead</b>: a length of rope with a loop. Use it on any creature (passive or hostile; never a boss) to lead it
 *       about. Walk too far and it pulls; much further and the lead snaps. Use a fence, wall or timber post while you
 *       lead creatures to hitch them there with a knot; use the fence again (or the creature) to take them back.
 *       Use an empty hand on a creature you lead to let it go: the lead comes back to you.</li>
 *   <li><b>Highland garron</b>: the sturdy, shaggy hill pony of the glens (dun, bay or grey, with feathered legs).
 *       Herds graze the meadows, moors and lowlands. Win one over with apples, oats or wheat, saddle it, and ride:
 *       W to walk on, sprint to gallop, Space to jump, sneak to get down. Put a Storage Chest or a Wooden Barrel on a
 *       garron and sneak-use it to open its saddlebags.</li>
 * </ul>
 * Creatures on a lead or hitched to a knot, and every garron you have won over, never wander off: they are kept in
 * the world's {@code data/garrons.txt}.
 */
public final class MarshintineLeads {
    private MarshintineLeads() {}

    public static final int LEAD = 1228, SADDLE = 1229, FIRST = 1228, LAST = 1229;
    /** The mob kind (append-only after the bee, 40). */
    public static final int GARRON = 41;
    /** Mob sheet tiles 148..155. */
    public static final int G_DUN = 148, G_BAY = 149, G_GREY = 150, G_MANE = 151, G_FEATHER = 152, G_LEATHER = 153, G_STAVE = 154, G_PLANK = 155,
            M_FIRST = 148, M_LAST = 155;
    public static final int PACK_NONE = 0, PACK_CHEST = 1, PACK_BARREL = 2;
    static final int ROPE_COIL = 371, COBALT_INGOT = 85, LEATHER = 184, CHEST_ITEM = 14, BARREL_ITEM = 345, APPLE = 24, WHEAT = 155;
    /** A lead pulls past this many blocks, and snaps past {@link #SNAP}. A knot holds its creatures closer. */
    public static final double PULL = 4.0, SNAP = 12.0, KNOT_PULL = 3.0;
    /** How high the rider's eyes sit above the ground, beyond standing. */
    public static final double SADDLE_LIFT = 0.5, SEAT_AHEAD = 0.18;
    public static final double WALK_SPEED = 6.6, GALLOP_SPEED = 10.4, JUMP_SCALE = 10.4 / 8.4;
    public static final int MAX_WILD = 6;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean food(int id) { return id == APPLE || id == WHEAT || id == MarshintineLarder.OATS; }
    /** Anything but a boss can be led. */
    public static boolean leadable(MarshintineGameApp.MobEntity m) { return m != null && !MarshintineBosses.isBoss(m.kind) && !m.isWisp; }
    /** Kept in the world (never despawns): led, hitched, or a garron won over. */
    public static boolean keeps(MarshintineGameApp.MobEntity m) { return m.leash != 0 || (m.kind == GARRON && m.bond); }
    /** A fence, wall or timber post: something to tie a knot to. */
    public static boolean hitchable(int b) {
        int d = MarshintineWaterlogging.dryOf((byte) b) & 0xFF;
        return MarshintineConnectShapes.isFence(d) || d == 45 || d == 66;
    }
    public static double rideSpeed(boolean gallop) { return gallop ? GALLOP_SPEED : WALK_SPEED; }
    public static String packKey(MarshintineGameApp.MobEntity m) { return "garron:" + m.gid; }

    // ---- recipes ----------------------------------------------------------------------------------------------------------
    /** Lead: rope rope . / rope ingot . / . . rope (makes two). Saddle: leather on top, leather round a cobalt ingot. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 3 && p[0] == ROPE_COIL && p[1] == ROPE_COIL && p[3] == ROPE_COIL && p[4] == COBALT_INGOT && p[8] == ROPE_COIL
                && p[2] == 0 && p[5] == 0 && p[6] == 0 && p[7] == 0) return new int[]{LEAD, 2};
        if (h == 2 && w == 3 && p[0] == LEATHER && p[1] == LEATHER && p[2] == LEATHER && p[3] == LEATHER && p[4] == COBALT_INGOT && p[5] == LEATHER)
            return new int[]{SADDLE, 1};
        return null;
    }

    // ---- using things -----------------------------------------------------------------------------------------------------
    /** Right-click: leads, knots, garrons. True when it did something. */
    public static boolean rightClick(MarshintineGameApp app, boolean sneak) {
        if (app.mount != null) return false;
        int held = app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] & 0xFFFF : 0;
        MarshintineGameApp.MobEntity m = app.aimedMob(3.5);
        if (m != null) return onMob(app, m, held, sneak);
        int[] tb = app.targetBlock;
        if (tb == null || app.chunkWorld == null) return false;
        if (!hitchable(app.chunkWorld.getBlock(tb[0], tb[1], tb[2]) & 0xFF)) return false;
        List<MarshintineGameApp.MobEntity> led = new ArrayList<>(), tied = new ArrayList<>();
        for (MarshintineGameApp.MobEntity o : app.mobs) {
            if (o.leash == 1) led.add(o);
            else if (o.leash == 2 && o.kx == tb[0] && o.ky == tb[1] && o.kz == tb[2]) tied.add(o);
        }
        if (!led.isEmpty()) {
            for (MarshintineGameApp.MobEntity o : led) { o.leash = 2; o.kx = tb[0]; o.ky = tb[1]; o.kz = tb[2]; }
            app.chat.addMessage(led.size() == 1 ? "HITCHED TO THE " + what(app, tb) : led.size() + " CREATURES HITCHED TO THE " + what(app, tb));
            SoundEngine.playPop(); app.swingTimer = 1.0f; app.feat("hitched");
            return true;
        }
        if (!tied.isEmpty() && (held == 0 || held == LEAD)) {
            for (MarshintineGameApp.MobEntity o : tied) o.leash = 1;
            app.chat.addMessage("UNTIED: YOU LEAD " + (tied.size() == 1 ? "IT" : "THEM") + " AGAIN");
            SoundEngine.playPop(); app.swingTimer = 1.0f;
            return true;
        }
        return false;
    }
    static String what(MarshintineGameApp app, int[] tb) {
        int d = MarshintineWaterlogging.dryOf(app.chunkWorld.getBlock(tb[0], tb[1], tb[2])) & 0xFF;
        return d == 45 ? "POST" : d == 66 ? "WALL" : "FENCE";
    }

    static boolean onMob(MarshintineGameApp app, MarshintineGameApp.MobEntity m, int held, boolean sneak) {
        if (held == LEAD && m.leash == 0 && leadable(m)) {
            m.leash = 1; app.consumeHeld(); app.swingTimer = 1.0f; SoundEngine.playPop();
            app.chat.addMessage("ON A LEAD: " + MarshintineMobTuning.name(m.kind).replace('_', ' ').toUpperCase(Locale.ROOT) + ". USE A FENCE TO HITCH IT");
            app.feat("lead_tied");
            return true;
        }
        if (m.leash == 2) { m.leash = 1; SoundEngine.playPop(); app.swingTimer = 1.0f; app.chat.addMessage("UNTIED: YOU LEAD IT AGAIN"); return true; }
        if (m.kind == GARRON) return onGarron(app, m, held, sneak);
        if (m.leash == 1 && (held == 0 || held == LEAD)) { letGo(app, m); return true; }
        return false;
    }

    static void letGo(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        m.leash = 0; app.menu.giveOrDrop(LEAD, 1); SoundEngine.playPop(); app.swingTimer = 1.0f;
        app.chat.addMessage("LET GO: THE LEAD IS BACK IN YOUR PACK");
    }

    static boolean onGarron(MarshintineGameApp app, MarshintineGameApp.MobEntity m, int held, boolean sneak) {
        if (m.hp < 0) m.hp = (float) maxHp(m);
        if (!m.bond) {
            if (food(held)) {
                app.consumeHeld(); app.swingTimer = 1.0f; m.temper++;
                if (m.baby) { m.growTimer = Math.max(0f, m.growTimer - 60f); hearts(app, m, 2); return true; }
                if (app.worldRng.nextInt(Math.max(1, 4 - m.temper)) == 0) {
                    m.bond = true; if (m.gid == 0) m.gid = nextGid(app);
                    hearts(app, m, 7);
                    app.chat.addMessage("THE GARRON TRUSTS YOU NOW. SADDLE IT TO RIDE");
                    app.feat("garron_bonded");
                } else { MarshintineParticles.WORLD.splash(m.x, m.y + 1.2, m.z, 3); app.chat.addMessage("THE GARRON TAKES IT, AND EYES YOU"); }
                return true;
            }
            if (held == 0 || held == SADDLE) { app.chat.addMessage("IT WON'T LET YOU UP YET - OFFER IT APPLES, OATS OR WHEAT"); app.swingTimer = 1.0f; return true; }
            if (m.leash == 1 && held == LEAD) { letGo(app, m); return true; }
            return false;
        }
        if (m.baby) {
            if (food(held)) { app.consumeHeld(); m.growTimer = Math.max(0f, m.growTimer - 60f); hearts(app, m, 2); return true; }
            if (m.leash == 1 && (held == 0 || held == LEAD)) { letGo(app, m); return true; }
            app.chat.addMessage("TOO YOUNG TO RIDE - IT GROWS UP FASTER ON APPLES AND OATS"); return true;
        }
        if (held == SADDLE && !m.saddled) { m.saddled = true; app.consumeHeld(); SoundEngine.playPop(); app.swingTimer = 1.0f; app.chat.addMessage("SADDLED. USE IT TO RIDE"); return true; }
        if ((held == CHEST_ITEM || held == BARREL_ITEM) && m.pack == PACK_NONE) {
            m.pack = held == CHEST_ITEM ? PACK_CHEST : PACK_BARREL; if (m.gid == 0) m.gid = nextGid(app);
            app.consumeHeld(); SoundEngine.playPop(); app.swingTimer = 1.0f;
            app.chat.addMessage((m.pack == PACK_CHEST ? "A CHEST" : "A BARREL") + " STRAPPED ON. SNEAK AND USE THE GARRON TO OPEN ITS SADDLEBAGS");
            app.feat("garron_packed");
            return true;
        }
        if (sneak && m.pack != PACK_NONE) { openPack(app, m); return true; }
        if (food(held) && m.hp < maxHp(m)) { app.consumeHeld(); m.hp = (float) Math.min(maxHp(m), m.hp + 4); hearts(app, m, 2); return true; }
        if (m.leash == 1 && held == LEAD) { letGo(app, m); return true; }
        if (!m.saddled) { app.chat.addMessage("IT NEEDS A SADDLE (LEATHER ROUND A COBALT INGOT)"); app.swingTimer = 1.0f; return true; }
        mountUp(app, m);
        return true;
    }

    static void hearts(MarshintineGameApp app, MarshintineGameApp.MobEntity m, int n) {
        for (int k = 0; k < n; k++) app.hearts.add(new double[]{m.x + app.worldRng.nextDouble() - 0.5, m.y + 1.6, m.z + app.worldRng.nextDouble() - 0.5, -k * 0.1});
    }
    static int nextGid(MarshintineGameApp app) {
        int g = 0;
        for (MarshintineGameApp.MobEntity o : app.mobs) g = Math.max(g, o.gid);
        for (List<MarshintineGameApp.MobEntity> l : PARKED.values()) for (MarshintineGameApp.MobEntity o : l) g = Math.max(g, o.gid);
        return Math.max(g, lastGid) + 1;
    }
    static int lastGid;

    public static void openPack(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        if (m.gid == 0) m.gid = nextGid(app);
        app.menu.chestTitle = m.pack == PACK_BARREL ? "GARRON'S BARREL" : "SADDLEBAGS";
        app.menu.chestPartnerKey = null;
        app.menu.activeChestKey = packKey(m); app.menu.screen = BetaMenuSystem.Screen.CHEST_UI;
        app.cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(app.windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL);
        app.firstMouse = true;
    }

    public static void mountUp(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        if (m.leash != 0) { m.leash = 0; app.menu.giveOrDrop(LEAD, 1); }
        app.mount = m; app.riding = null; app.chairSeat = null;
        app.px = m.x; app.pz = m.z; app.py = m.y; app.vx = app.vy = app.vz = 0;
        app.yaw = m.bodyYaw;
        app.chat.addMessage("IN THE SADDLE - W WALKS ON, SPRINT GALLOPS, SPACE JUMPS, SNEAK TO GET DOWN");
        app.feat("garron_ridden");
    }

    /** Sneak (or a mount that is gone): off the garron, beside it. */
    public static void dismount(MarshintineGameApp app) {
        MarshintineGameApp.MobEntity m = app.mount;
        app.mount = null;
        if (m == null) return;
        double r = Math.toRadians(app.yaw);
        for (int side = -1; side <= 1; side += 2) {
            double nx = m.x + Math.cos(r) * 1.1 * side, nz = m.z + Math.sin(r) * 1.1 * side;
            if (!app.collidesBox(nx, m.y + 0.05, nz)) { app.px = nx; app.pz = nz; app.py = m.y + 0.05; return; }
        }
        app.py = m.y + 1.4;
    }

    /** After the player moved: the garron is where the rider is. */
    public static void carry(MarshintineGameApp app, float dt) {
        MarshintineGameApp.MobEntity m = app.mount;
        if (m == null) return;
        WARP.remove(m);
        double sp = Math.hypot(app.vx, app.vz);
        double r = Math.toRadians(app.yaw);   /* the rider sits a little behind the withers */
        m.x = app.px + Math.sin(r) * SEAT_AHEAD; m.y = app.py; m.z = app.pz - Math.cos(r) * SEAT_AHEAD; m.vx = m.vy = m.vz = 0; m.onGround = app.onGround;
        m.bodyYaw = m.yaw = app.yaw; m.headYaw = 0f; m.graze = 0f;
        m.walkAmount = (float) Math.min(1.0, sp / 5.0);
        m.walkPhase += dt * (float) (2.0 + sp * 1.25) * (m.walkAmount > 0.05f ? 1f : 0f);
    }

    // ---- every tick -------------------------------------------------------------------------------------------------------
    static final Set<MarshintineGameApp.MobEntity> WARP = Collections.newSetFromMap(new IdentityHashMap<>());
    static float checkTimer;

    /** Pulls led and hitched creatures, snaps over-stretched leads, and lets knots go when their fence is gone. */
    public static void tick(MarshintineGameApp app, float dt) {
        if (app.chunkWorld == null) return;
        if (app.mount != null && !app.mobs.contains(app.mount)) app.mount = null;
        boolean check = (checkTimer -= dt) <= 0f;
        if (check) checkTimer = 1f;
        for (MarshintineGameApp.MobEntity m : app.mobs) {
            if (m.leash == 0 || m == app.mount) continue;
            double ax, ay, az, len;
            if (m.leash == 1) {
                ax = app.px; ay = app.py + 0.9; az = app.pz; len = PULL;
                if (WARP.remove(m)) { m.x = app.px + 1.2; m.y = app.py; m.z = app.pz + 1.2; m.vx = m.vz = 0; continue; }
                double d3 = Math.sqrt(sq(m.x - ax) + sq(m.y + neck(m) - ay) + sq(m.z - az));
                if (d3 > SNAP) {
                    m.leash = 0; app.drops.add(new MarshintineGameApp.ItemDrop(LEAD, m.x, m.y + 0.5, m.z));
                    app.chat.addMessage("THE LEAD SNAPPED"); SoundEngine.playPop();
                    continue;
                }
            } else {
                ax = m.kx + 0.5; ay = m.ky + 0.6; az = m.kz + 0.5; len = KNOT_PULL;
                if (check && app.chunkWorld.isAreaLoaded(m.kx, m.kz, 0) && !hitchable(app.chunkWorld.getBlock(m.kx, m.ky, m.kz) & 0xFF)) {
                    m.leash = 0; app.drops.add(new MarshintineGameApp.ItemDrop(LEAD, ax, ay, az));
                    continue;
                }
                if (Math.hypot(m.x - ax, m.z - az) > SNAP * 2) { m.x = ax + 1; m.z = az; m.y = Math.max(m.y, ay - 0.6); }   /* (it was moved away while far off: back to its post) */
            }
            double dx = ax - m.x, dz = az - m.z, dh = Math.hypot(dx, dz);
            if (dh <= len || dh < 1e-6) continue;
            double e = dh - len, k = Math.min(1.0, dt * 7.0), step = e * k;
            double nx = m.x + dx / dh * step, nz = m.z + dz / dh * step;
            if (!MarshintinePassiveMobs.collides(app.chunkWorld, nx, m.y, nz)) { m.x = nx; m.z = nz; }
            else if (!MarshintinePassiveMobs.collides(app.chunkWorld, nx, m.y + 1.05, nz)) { m.y += 1.05; m.x = nx; m.z = nz; }   /* hops a step up after you */
            else if (!MarshintinePassiveMobs.collides(app.chunkWorld, nx, m.y, m.z)) m.x = nx;
            else if (!MarshintinePassiveMobs.collides(app.chunkWorld, m.x, m.y, nz)) m.z = nz;
            m.vx *= 0.5; m.vz *= 0.5;
            m.targetX = ax; m.targetZ = az;
            float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
            m.bodyYaw += wrap(want - m.bodyYaw) * Math.min(1f, dt * 6f); m.yaw = m.bodyYaw;
            m.walkAmount = Math.max(m.walkAmount, 0.7f); m.walkPhase += dt * 9f;
        }
    }
    static float wrap(float a) { a %= 360f; if (a > 180f) a -= 360f; if (a < -180f) a += 360f; return a; }
    static double sq(double v) { return v * v; }
    /** Where the lead ties on, above the creature's feet. */
    static double neck(MarshintineGameApp.MobEntity m) {
        double h = m.kind == GARRON ? 1.45 : MarshintineHostiles.isHostile(m.kind) ? 1.2 : 0.75;
        return m.baby ? h * 0.55 : h;
    }

    /** It died: what it wore and carried falls where it fell. */
    public static void died(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        WARP.remove(m);
        if (app.mount == m) app.mount = null;
        if (m.leash != 0) app.drops.add(new MarshintineGameApp.ItemDrop(LEAD, m.x, m.y + 0.5, m.z));
        m.leash = 0;
        if (m.kind != GARRON) return;
        if (m.saddled) app.drops.add(new MarshintineGameApp.ItemDrop(SADDLE, m.x, m.y + 0.6, m.z));
        if (m.pack != PACK_NONE) {
            app.drops.add(new MarshintineGameApp.ItemDrop(m.pack == PACK_CHEST ? CHEST_ITEM : BARREL_ITEM, m.x, m.y + 0.6, m.z));
            app.machines.spill(packKey(m), m.x, m.y + 0.6, m.z);
        }
    }

    // ---- herds ------------------------------------------------------------------------------------------------------------
    public static boolean grazes(BiomeProvider.Biome b) {
        return b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.HEATHER_MOORLAND || b == BiomeProvider.Biome.LOWLANDS;
    }
    /** A herd of two to four, mostly one coat, sometimes with a foal. */
    public static boolean spawnHerd(MarshintineGameApp app, double sx, double sz, int surf) {
        long wild = 0;
        for (MarshintineGameApp.MobEntity o : app.mobs) if (o.kind == GARRON && !o.bond) wild++;
        if (wild >= MAX_WILD) return false;
        int n = 2 + app.worldRng.nextInt(3), coat = app.worldRng.nextInt(3);
        for (int k = 0; k < n; k++) {
            boolean foal = k == n - 1 && n > 2 && app.worldRng.nextInt(3) == 0;
            MarshintineGameApp.MobEntity g = app.addOnGround(GARRON, sx + app.worldRng.nextDouble() * 6 - 3, sz + app.worldRng.nextDouble() * 6 - 3, surf, foal);
            if (g != null) g.coat = app.worldRng.nextInt(4) == 0 ? app.worldRng.nextInt(3) : coat;
        }
        return true;
    }
    public static double maxHp(MarshintineGameApp.MobEntity m) { return MarshintineMobTuning.maxHp(GARRON) * (m.baby ? 0.5 : 1.0); }

    // ---- moving between worlds --------------------------------------------------------------------------------------------
    static final Map<Integer, List<MarshintineGameApp.MobEntity>> PARKED = new HashMap<>();

    /**
     * Called as the player goes from one world to another, before the creatures of the old world are cleared. The
     * creatures on a lead (and the garron ridden) come along; hitched creatures and garrons left behind wait there.
     * Returns the travellers, to be put back after the clear.
     */
    public static List<MarshintineGameApp.MobEntity> leaving(MarshintineGameApp app, int from, int to) {
        List<MarshintineGameApp.MobEntity> come = new ArrayList<>();
        if (from == to) { for (MarshintineGameApp.MobEntity m : app.mobs) if (keeps(m) && !m.tamed) come.add(m); return come; }
        for (MarshintineGameApp.MobEntity m : app.mobs) {
            if (m.tamed || !keeps(m)) continue;
            if (m.leash == 1 || m == app.mount) { come.add(m); WARP.add(m); }
            else PARKED.computeIfAbsent(from, k -> new ArrayList<>()).add(m);
        }
        List<MarshintineGameApp.MobEntity> back = PARKED.remove(to);
        if (back != null) come.addAll(back);
        return come;
    }

    // ---- saving -----------------------------------------------------------------------------------------------------------
    static Path file;
    static final List<String> PENDING = new ArrayList<>();

    public static void open(Path realmFolder) {
        PARKED.clear(); WARP.clear(); PENDING.clear(); lastGid = 0;
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("garrons.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try { PENDING.addAll(Files.readAllLines(file, StandardCharsets.UTF_8)); }
        catch (Exception e) { System.err.println("[GARRONS] " + e); }
    }

    /** After the world's own creatures are back: the kept ones from garrons.txt join them. */
    public static void restore(MarshintineGameApp app, int dimension) {
        for (String l : PENDING) {
            Object[] r = parse(l);
            if (r == null) continue;
            MarshintineGameApp.MobEntity m = (MarshintineGameApp.MobEntity) r[1];
            int d = (Integer) r[0];
            lastGid = Math.max(lastGid, m.gid);
            if (d == dimension) app.mobs.add(m); else PARKED.computeIfAbsent(d, k -> new ArrayList<>()).add(m);
        }
        PENDING.clear();
    }

    /** One line: {@code M kind dim x y z yaw hp leash kx ky kz bond saddled pack coat baby gid name}. */
    public static String line(MarshintineGameApp.MobEntity m, int dim) {
        String name = m.name == null ? "-" : Base64.getEncoder().encodeToString(m.name.getBytes(StandardCharsets.UTF_8));
        return String.format(Locale.ROOT, "M %d %d %.3f %.3f %.3f %.1f %.1f %d %d %d %d %d %d %d %d %d %d %s",
                m.kind, dim, m.x, m.y, m.z, m.bodyYaw, m.hp, m.leash, m.kx, m.ky, m.kz, m.bond ? 1 : 0, m.saddled ? 1 : 0, m.pack, m.coat, m.baby ? 1 : 0, m.gid, name);
    }
    /** {dimension, creature}, or null for a damaged line (the rest still load). */
    public static Object[] parse(String l) {
        String[] p = l.trim().split(" ");
        if (p.length < 19 || !p[0].equals("M")) return null;
        try {
            int kind = Integer.parseInt(p[1]);
            if (kind < 0 || kind >= MarshintineMobTuning.NAMES.length || MarshintineBosses.isBoss(kind)) return null;
            MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, Double.parseDouble(p[3]), Double.parseDouble(p[4]), Double.parseDouble(p[5]));
            m.bodyYaw = m.yaw = Float.parseFloat(p[6]); m.hp = Float.parseFloat(p[7]);
            m.leash = Math.max(0, Math.min(2, Integer.parseInt(p[8])));
            m.kx = Integer.parseInt(p[9]); m.ky = Integer.parseInt(p[10]); m.kz = Integer.parseInt(p[11]);
            m.bond = p[12].equals("1"); m.saddled = p[13].equals("1");
            m.pack = Math.max(0, Math.min(2, Integer.parseInt(p[14]))); m.coat = Math.floorMod(Integer.parseInt(p[15]), 3);
            m.baby = p[16].equals("1"); if (m.baby) m.growTimer = 600f;
            m.gid = Math.max(0, Integer.parseInt(p[17]));
            if (!p[18].equals("-")) m.name = new String(Base64.getDecoder().decode(p[18]), StandardCharsets.UTF_8);
            if (kind != GARRON) { m.bond = false; m.saddled = false; m.pack = 0; }
            if (m.hp == 0f) m.hp = -1f;
            return new Object[]{Integer.parseInt(p[2]), m};
        } catch (RuntimeException e) { return null; }
    }
    public static List<String> lines(List<MarshintineGameApp.MobEntity> mobs, int dimension) {
        List<String> out = new ArrayList<>();
        for (MarshintineGameApp.MobEntity m : mobs) if (!m.tamed && keeps(m)) out.add(line(m, dimension));
        for (Map.Entry<Integer, List<MarshintineGameApp.MobEntity>> e : new TreeMap<>(PARKED).entrySet())
            for (MarshintineGameApp.MobEntity m : e.getValue()) out.add(line(m, e.getKey()));
        return out;
    }
    public static void save(MarshintineGameApp app) {
        if (file == null) return;
        List<String> out = lines(app.mobs, app.veil.dimension);
        out.addAll(PENDING);   /* (not yet restored: keep them) */
        try { MarshintineRegionStorage.writeAtomic(file, out); } catch (Exception ex) { System.err.println("[GARRONS] " + ex); }
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------------
    /** The ropes (sagging a little) and the knots on their posts. World modelview current. */
    public static void render(MarshintineGameApp app) {
        boolean any = false;
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.leash != 0 && m != app.mount) { any = true; break; }
        if (!any) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_LINE_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING);
        glLineWidth(3f);
        float L = MarshintinePassiveMobs.light;
        double hr = Math.toRadians(app.yaw);
        for (MarshintineGameApp.MobEntity m : app.mobs) {
            if (m.leash == 0 || m == app.mount) continue;
            double ax, ay, az;
            if (m.leash == 1) { ax = app.px + Math.cos(hr) * 0.32 + Math.sin(hr) * 0.35; ay = app.py + app.eyeHeight() - 0.55; az = app.pz + Math.sin(hr) * 0.32 - Math.cos(hr) * 0.35; }
            else { ax = m.kx + 0.5; ay = m.ky + 0.62; az = m.kz + 0.5; }
            double bx = m.x, by = m.y + neck(m), bz = m.z;
            double span = Math.sqrt(sq(ax - bx) + sq(ay - by) + sq(az - bz));
            double sag = Math.max(0.08, (m.leash == 1 ? PULL : KNOT_PULL) + 0.5 - span) * 0.35;
            glBegin(GL_LINE_STRIP);
            for (int i = 0; i <= 16; i++) {
                double t = i / 16.0, dip = 4 * t * (1 - t) * sag;
                float shade = (i % 2 == 0 ? 1f : 0.82f) * Math.max(0.25f, L);
                glColor3f(0.62f * shade, 0.46f * shade, 0.28f * shade);
                glVertex3d(bx + (ax - bx) * t, by + (ay - by) * t - dip, bz + (az - bz) * t);
            }
            glEnd();
            if (m.leash == 2) knot(m.kx + 0.5, m.ky + 0.62, m.kz + 0.5, Math.max(0.25f, L));
        }
        glLineWidth(1f);
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }
    static void knot(double x, double y, double z, float L) {
        double r = 0.16, h = 0.12;
        glBegin(GL_QUADS);
        float[][] faces = {{1f}, {0.6f}, {0.86f}, {0.86f}, {0.72f}, {0.72f}};
        double x0 = x - r, x1 = x + r, y0 = y - h, y1 = y + h, z0 = z - r, z1 = z + r;
        double[][][] q = {
                {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}, {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}},
                {{x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}}, {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}},
                {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}}, {{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}}};
        for (int f = 0; f < 6; f++) {
            float s = faces[f][0] * L; glColor3f(0.66f * s, 0.5f * s, 0.3f * s);
            for (double[] v : q[f]) glVertex3d(v[0], v[1], v[2]);
        }
        glEnd();
    }

    /** The garron (original): stocky and deep-bodied, feathered legs, a thick mane, a dark dorsal stripe. Faces -Z. */
    public static void drawGarron(MarshintineGameApp.MobEntity m) {
        int coat = m.coat == 1 ? G_BAY : m.coat == 2 ? G_GREY : G_DUN;
        float swing = (float) Math.sin(m.walkPhase * 0.9f) * 30f * m.walkAmount;
        float[][] legs = {{-0.18f, -0.42f, 1}, {0.18f, -0.42f, -1}, {-0.18f, 0.42f, -1}, {0.18f, 0.42f, 1}};
        for (float[] l : legs) {
            glPushMatrix(); glTranslatef(l[0], 0.64f, l[1]); glRotatef(swing * l[2], 1, 0, 0);
            MarshintinePassiveMobs.box(-0.08f, -0.42f, -0.08f, 0.08f, 0f, 0.08f, coat);                 /* short, strong upper leg */
            MarshintinePassiveMobs.box(-0.09f, -0.6f, -0.09f, 0.09f, -0.42f, 0.09f, G_FEATHER);         /* shaggy feathered lower leg */
            MarshintinePassiveMobs.box(-0.085f, -0.64f, -0.085f, 0.085f, -0.58f, 0.085f, MarshintinePassiveMobs.T_DARK);   /* hoof */
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0f, -0.1f, 0f);   /* (the body sits low on its short legs) */
        MarshintinePassiveMobs.box(-0.28f, 0.68f, -0.6f, 0.28f, 1.24f, 0.6f, coat);                    /* deep body */
        MarshintinePassiveMobs.box(-0.035f, 1.24f, -0.55f, 0.035f, 1.255f, 0.55f, G_MANE);             /* dorsal stripe */
        /* the tail, swishing */
        glPushMatrix(); glTranslatef(0f, 1.16f, 0.6f);
        glRotatef(-16f - (float) Math.sin(m.walkPhase * 0.6f + 1f) * 9f, 1, 0, 0); glRotatef((float) Math.sin(m.walkPhase * 0.37f) * 12f, 0, 0, 1);
        MarshintinePassiveMobs.box(-0.07f, -0.84f, -0.03f, 0.07f, 0.02f, 0.11f, G_MANE);
        glPopMatrix();
        /* the neck and head */
        glPushMatrix(); glTranslatef(0f, 1.1f, -0.5f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(-34f - m.graze * 72f, 1, 0, 0);
        MarshintinePassiveMobs.box(-0.12f, 0f, -0.15f, 0.12f, 0.62f, 0.13f, coat);                    /* neck */
        MarshintinePassiveMobs.box(-0.05f, 0.02f, 0.13f, 0.05f, 0.7f, 0.22f, G_MANE);                 /* the mane, thick and falling */
        MarshintinePassiveMobs.box(-0.13f, 0.1f, 0.0f, -0.05f, 0.62f, 0.2f, G_MANE);
        glTranslatef(0f, 0.58f, 0f); glRotatef(8f, 1, 0, 0);
        MarshintinePassiveMobs.box(-0.115f, -0.1f, -0.36f, 0.115f, 0.16f, 0.06f, coat);               /* head */
        MarshintinePassiveMobs.box(-0.09f, -0.12f, -0.52f, 0.09f, 0.08f, -0.34f, coat);               /* muzzle */
        MarshintinePassiveMobs.box(-0.07f, -0.04f, -0.525f, -0.03f, 0.02f, -0.515f, MarshintinePassiveMobs.T_DARK);   /* nostrils */
        MarshintinePassiveMobs.box(0.03f, -0.04f, -0.525f, 0.07f, 0.02f, -0.515f, MarshintinePassiveMobs.T_DARK);
        MarshintinePassiveMobs.box(-0.12f, 0.03f, -0.2f, -0.113f, 0.08f, -0.14f, MarshintinePassiveMobs.T_DARK);     /* eyes */
        MarshintinePassiveMobs.box(0.113f, 0.03f, -0.2f, 0.12f, 0.08f, -0.14f, MarshintinePassiveMobs.T_DARK);
        MarshintinePassiveMobs.box(-0.1f, 0.16f, -0.02f, -0.04f, 0.27f, 0.04f, coat);                 /* ears */
        MarshintinePassiveMobs.box(0.04f, 0.16f, -0.02f, 0.1f, 0.27f, 0.04f, coat);
        MarshintinePassiveMobs.box(-0.06f, 0.14f, -0.2f, 0.06f, 0.2f, 0.0f, G_MANE);                  /* forelock */
        if (m.leash != 0 || m.saddled) {                                                                /* a rope halter */
            MarshintinePassiveMobs.box(-0.1f, -0.13f, -0.45f, 0.1f, 0.09f, -0.42f, G_LEATHER);
            MarshintinePassiveMobs.box(-0.122f, -0.1f, -0.42f, 0.122f, 0.13f, -0.39f, G_LEATHER);
        }
        glPopMatrix();
        if (m.saddled) {
            MarshintinePassiveMobs.box(-0.3f, 1.22f, -0.2f, 0.3f, 1.3f, 0.26f, G_LEATHER);           /* the seat */
            MarshintinePassiveMobs.box(-0.08f, 1.3f, -0.22f, 0.08f, 1.38f, -0.13f, G_LEATHER);        /* pommel */
            MarshintinePassiveMobs.box(-0.14f, 1.3f, 0.17f, 0.14f, 1.36f, 0.26f, G_LEATHER);          /* cantle */
            MarshintinePassiveMobs.box(-0.295f, 0.68f, -0.04f, 0.295f, 1.22f, 0.04f, G_LEATHER);      /* girth */
            for (int sd = -1; sd <= 1; sd += 2) {
                MarshintinePassiveMobs.box(sd * 0.3f - 0.012f, 0.86f, 0.0f, sd * 0.3f + 0.012f, 1.22f, 0.04f, G_LEATHER);   /* stirrup leathers */
                MarshintinePassiveMobs.box(sd * 0.3f - 0.03f, 0.8f, -0.03f, sd * 0.3f + 0.03f, 0.86f, 0.07f, MarshintinePassiveMobs.T_DARK);   /* irons */
            }
        }
        if (m.pack == PACK_CHEST) for (int sd = -1; sd <= 1; sd += 2) {
            float a = sd < 0 ? -0.5f : 0.28f, b = sd < 0 ? -0.28f : 0.5f;
            MarshintinePassiveMobs.box(a, 0.84f, 0.12f, b, 1.2f, 0.52f, G_PLANK);
        }
        else if (m.pack == PACK_BARREL) for (int sd = -1; sd <= 1; sd += 2) {
            float a = sd < 0 ? -0.52f : 0.28f, b = sd < 0 ? -0.28f : 0.52f;
            MarshintinePassiveMobs.box(a, 0.82f, 0.1f, b, 1.18f, 0.5f, G_STAVE);
            MarshintinePassiveMobs.box(a + 0.03f, 0.78f, 0.14f, b - 0.03f, 1.22f, 0.46f, G_STAVE);
        }
        glPopMatrix();
    }

    // ---- art --------------------------------------------------------------------------------------------------------------
    static int rgb(int r, int g, int b) { return 0xFF000000 | (c(r) << 16) | (c(g) << 8) | c(b); }
    static int c(int v) { return Math.max(0, Math.min(255, v)); }
    /** Mob sheet tiles 148..155 (16 x 16). */
    public static int texel(int t, int x, int y, double nn) {
        int n = (int) (nn * 18);
        double hair = Math.sin(x * 1.7 + Math.sin(y * 0.9) * 1.3);
        return switch (t) {
            case G_DUN -> rgb((int) (198 + hair * 9) - n, (int) (162 + hair * 7) - n, (int) (108 + hair * 4) - n / 2);
            case G_BAY -> rgb((int) (138 + hair * 10) - n, (int) (76 + hair * 6) - n / 2, (int) (40 + hair * 3) - n / 3);
            case G_GREY -> {   /* dappled grey: rounder pale spots on a darker ground */
                double sp = Math.sin(x * 1.3) * Math.cos(y * 1.3);
                int v = (int) (176 + sp * 26 + hair * 5) - n;
                yield rgb(v, v, v - 6);
            }
            case G_MANE -> { double s = Math.sin(x * 2.6 + y * 0.25); int v = (int) (52 + s * 14) - n / 2; yield rgb(v, v - 8, v - 14); }
            case G_FEATHER -> {   /* long dark hair at the fetlock, a little paler at the tips */
                double s = Math.sin(x * 2.9 + Math.sin(y * 0.6)); int tip = y > 11 ? 26 : 0;
                yield rgb((int) (66 + s * 14) + tip - n / 2, (int) (52 + s * 10) + tip - n / 2, (int) (42 + s * 8) + tip / 2 - n / 2);
            }
            case G_LEATHER -> {
                boolean stitch = (x == 1 || x == 14 || y == 1 || y == 14) && (x + y) % 2 == 0;
                yield stitch ? rgb(214, 182, 128) : rgb(118 - n, 68 - n / 2, 36 - n / 3);
            }
            case G_STAVE -> {
                if (y == 3 || y == 4 || y == 11 || y == 12) yield rgb(70 - n / 2, 70 - n / 2, 76 - n / 2);   /* iron hoops */
                boolean gap = x % 4 == 0; yield gap ? rgb(92, 60, 34) : rgb(160 - n, 108 - n, 60 - n / 2);
            }
            default -> {   /* G_PLANK: the chest's boards, with an iron latch */
                if (x >= 7 && x <= 8 && y >= 5 && y <= 9) yield rgb(84, 84, 92);
                boolean gap = y % 5 == 0; yield gap ? rgb(98, 66, 36) : rgb(168 - n, 120 - n, 70 - n / 2);
            }
        };
    }

    /** The items' pictures at S px. */
    public static int[] iconAt(int id, int S) {
        int[] t = new int[S * S];
        if (id == LEAD) {
            for (int k = 0; k < 3; k++) MarshintineLarder.disc(t, S, 0.42f, 0.6f, 0.26f - k * 0.045f, 0.2f - k * 0.04f, k % 2 == 0 ? 0xFFA0784A : 0xFF7A5634);
            MarshintineLarder.disc(t, S, 0.42f, 0.6f, 0.13f, 0.08f, 0);
            MarshintineLarder.line(t, S, 0.6f, 0.48f, 0.82f, 0.18f, 2.4f / S, 0xFF8C6640);
            MarshintineLarder.disc(t, S, 0.82f, 0.16f, 0.09f, 0.09f, 0xFF8C6640);
            MarshintineLarder.disc(t, S, 0.82f, 0.16f, 0.045f, 0.045f, 0);
            MarshintineLarder.disc(t, S, 0.62f, 0.47f, 0.05f, 0.05f, 0xFF5C5E66);   /* the cobalt ring */
        } else {
            MarshintineLarder.disc(t, S, 0.5f, 0.42f, 0.36f, 0.2f, 0xFF7A4424);
            MarshintineLarder.disc(t, S, 0.5f, 0.38f, 0.3f, 0.13f, 0xFF96582E);
            MarshintineLarder.disc(t, S, 0.2f, 0.3f, 0.07f, 0.1f, 0xFF6A3A1E);
            MarshintineLarder.disc(t, S, 0.82f, 0.32f, 0.06f, 0.08f, 0xFF6A3A1E);
            MarshintineLarder.line(t, S, 0.44f, 0.5f, 0.44f, 0.78f, 1.8f / S, 0xFF5A3018);
            MarshintineLarder.disc(t, S, 0.44f, 0.84f, 0.08f, 0.06f, 0xFF5C5E66);
            MarshintineLarder.disc(t, S, 0.44f, 0.84f, 0.04f, 0.025f, 0);
        }
        for (int i = 0; i < t.length; i++) if (t[i] == 0) t[i] = 0;
        MarshintineSmokeworksArt.outline(t, S);
        return t;
    }
}
