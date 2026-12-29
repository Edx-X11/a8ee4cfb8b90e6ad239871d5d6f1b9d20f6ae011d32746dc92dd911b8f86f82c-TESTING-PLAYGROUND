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

    public static final int LEAD = 1228, SADDLE = 1229, FIRST = 1228, LAST = 1232;
    /** The mob kind (append-only after the bee, 40). */
    public static final int GARRON = 41;
    /** Mob sheet tiles 148..155. */
    public static final int G_DUN = 148, G_BAY = 149, G_GREY = 150, G_MANE = 151, G_FEATHER = 152, G_LEATHER = 153, G_STAVE = 154, G_PLANK = 155,
            G_MUZZLE = 156, G_POINTS = 157, G_HOOF = 158, G_EYE = 159, G_SKIN = 160, G_GREY_POINTS = 161, G_PALE_FEATHER = 162, G_TARTAN = 163,
            G_SILVER_MANE = 164, G_ROPE = 165,   /* v0.1.202 the finer garron */
            G_CHESTNUT = 166, G_BLACK = 167, G_PALOMINO = 168, G_CREAM = 169, G_SILVER_DAPPLE = 170, G_ROAN = 171, G_PIEBALD = 172, G_SKEWBALD = 173,
            G_FLAXEN = 174, G_WHITE = 175, G_ARM_LEATHER = 176, G_ARM_COBALT = 177, G_ARM_ASTRAL = 178,
            G_BONE = 179, G_SOCKET = 180, G_BOG = 181, G_WEED = 182, G_BOG_EYE = 183, G_EMBER = 184, G_MUD = 185,
            M_FIRST = 148, M_LAST = 185;
    /** v0.1.202: the undead steeds (mob kinds appended after the garron). */
    public static final int SKELETON_GARRON = 42, BOG_GARRON = 43;
    /** v0.1.202 garron armour (items 1230..1232). */
    public static final int LEATHER_ARMOUR = 1230, COBALT_ARMOUR = 1231, ASTRAL_ARMOUR = 1232, ASTRAL_ALLOY = 539;
    /** v0.1.202 coats: the low four bits of {@code coat}; bits 4..6 are the face and leg markings. */
    public static final String[] COAT_NAMES = {"DUN", "BAY", "DAPPLED GREY", "CHESTNUT", "BLACK", "PALOMINO", "CREAM", "SILVER DAPPLE", "BLUE ROAN", "PIEBALD", "SKEWBALD"};
    public static final int COATS = COAT_NAMES.length;
    static final int[] COAT_TILE = {G_DUN, G_BAY, G_GREY, G_CHESTNUT, G_BLACK, G_PALOMINO, G_CREAM, G_SILVER_DAPPLE, G_ROAN, G_PIEBALD, G_SKEWBALD};
    static final int[] COAT_WEIGHT = {4, 3, 3, 2, 2, 1, 1, 1, 1, 1, 1};
    public static final String[] MARKINGS = {"", "A STAR", "A BLAZE", "WHITE SOCKS", "A BLAZE AND WHITE SOCKS"};
    public static int colour(MarshintineGameApp.MobEntity m) { int c = m.coat & 15; return c < COATS ? c : 0; }
    public static int marking(MarshintineGameApp.MobEntity m) { int k = (m.coat >> 4) & 7; return k < MARKINGS.length ? k : 0; }
    public static boolean isSteed(int kind) { return kind == GARRON || kind == SKELETON_GARRON || kind == BOG_GARRON; }
    public static boolean undead(int kind) { return kind == SKELETON_GARRON || kind == BOG_GARRON; }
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
    public static boolean keeps(MarshintineGameApp.MobEntity m) { return m.leash != 0 || m.bond; }   /* v0.1.203: any creature won over (garrons, wildcats) */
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
        if (h == 3 && w == 3 && p[1] == 0 && p[2] == 0 && p[7] == 0 && p[0] != 0 && p[0] == p[3] && p[3] == p[4] && p[4] == p[5] && p[5] == p[6] && p[6] == p[8]) {   /* garron armour */
            if (p[0] == LEATHER) return new int[]{LEATHER_ARMOUR, 1};
            if (p[0] == COBALT_INGOT) return new int[]{COBALT_ARMOUR, 1};
            if (p[0] == ASTRAL_ALLOY) return new int[]{ASTRAL_ARMOUR, 1};
        }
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
        if (isSteed(m.kind)) return onGarron(app, m, held, sneak);
        if (m.leash == 1 && (held == 0 || held == LEAD)) { letGo(app, m); return true; }
        return false;
    }

    static void letGo(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        m.leash = 0; app.menu.giveOrDrop(LEAD, 1); SoundEngine.playPop(); app.swingTimer = 1.0f;
        app.chat.addMessage("LET GO: THE LEAD IS BACK IN YOUR PACK");
    }

    static boolean onGarron(MarshintineGameApp app, MarshintineGameApp.MobEntity m, int held, boolean sneak) {
        if (m.hp < 0) m.hp = (float) maxHp(m);
        if (undead(m.kind) && !m.bond) {   /* v0.1.202: a skeleton or bog garron answers no food; once its rider is gone, a saddle claims it */
            if (m.rider != null && app.mobs.contains(m.rider)) { app.chat.addMessage("SOMETHING STILL RIDES IT"); return true; }
            if (held == SADDLE) {
                m.bond = true; m.saddled = true; if (m.gid == 0) m.gid = nextGid(app); app.consumeHeld(); SoundEngine.playPop(); app.swingTimer = 1.0f;
                app.chat.addMessage(m.kind == SKELETON_GARRON ? "THE BONES STAND STILL FOR THE SADDLE. IT IS YOURS NOW" : "THE BOG GARRON SHAKES OFF THE WEED AND TAKES THE SADDLE");
                app.feat("undead_steed");
                return true;
            }
            if (held == 0 || food(held)) { app.chat.addMessage("IT WANTS NO FOOD. A SADDLE MIGHT HOLD IT"); return true; }
            return false;
        }
        int tier = armourTier(held);
        if (tier > 0 && m.bond && !m.baby && m.armour == 0) {
            m.armour = tier; app.consumeHeld(); SoundEngine.playPop(); app.swingTimer = 1.0f;
            app.chat.addMessage("ARMOURED: " + (tier == 1 ? "LEATHER" : tier == 2 ? "COBALT" : "ASTRAL") + " BARDING");
            app.feat("garron_armoured");
            return true;
        }
        if (sneak && held == 0 && m.bond && m.pack == PACK_NONE && (m.armour != 0 || m.saddled)) {   /* sneak with an empty hand: armour off, then the saddle */
            if (m.armour != 0) { app.menu.giveOrDrop(armourItem(m.armour), 1); m.armour = 0; app.chat.addMessage("THE ARMOUR COMES OFF"); }
            else { app.menu.giveOrDrop(SADDLE, 1); m.saddled = false; app.chat.addMessage("UNSADDLED"); }
            SoundEngine.playPop(); app.swingTimer = 1.0f;
            return true;
        }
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
        seatRiders(app);   /* v0.1.202 */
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
        if (m.rider != null) { m.rider.steed = null; m.rider = null; }
        if (m.steed != null) { m.steed.rider = null; m.steed = null; }
        if (!isSteed(m.kind)) return;
        if (m.kind == SKELETON_GARRON) for (int k = 0; k < 2; k++) app.drops.add(new MarshintineGameApp.ItemDrop(MarshintineItemRegistry.BONE, m.x, m.y + 0.6, m.z));
        if (m.kind == BOG_GARRON) app.drops.add(new MarshintineGameApp.ItemDrop(MarshintineDrying.MONSTER_FLESH, m.x, m.y + 0.6, m.z));
        if (m.armour != 0) app.drops.add(new MarshintineGameApp.ItemDrop(armourItem(m.armour), m.x, m.y + 0.6, m.z));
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
        int n = 2 + app.worldRng.nextInt(3), coat = randomColour(app.worldRng);
        for (int k = 0; k < n; k++) {
            boolean foal = k == n - 1 && n > 2 && app.worldRng.nextInt(3) == 0;
            MarshintineGameApp.MobEntity g = app.addOnGround(GARRON, sx + app.worldRng.nextDouble() * 6 - 3, sz + app.worldRng.nextDouble() * 6 - 3, surf, foal);
            if (g != null) g.coat = (app.worldRng.nextInt(4) == 0 ? randomColour(app.worldRng) : coat) | (randomMarking(app.worldRng) << 4);
        }
        return true;
    }
    public static double maxHp(MarshintineGameApp.MobEntity m) { return MarshintineMobTuning.maxHp(m.kind) * (m.baby ? 0.5 : 1.0); }
    public static int randomColour(Random r) { int w = 0; for (int v : COAT_WEIGHT) w += v; int k = r.nextInt(w); for (int i = 0; i < COATS; i++) { k -= COAT_WEIGHT[i]; if (k < 0) return i; } return 0; }
    public static int randomMarking(Random r) { int k = r.nextInt(10); return k < 5 ? 0 : k == 5 || k == 6 ? 1 : k == 7 ? 2 : k == 8 ? 3 : 4; }

    // ---- armour (v0.1.202) ------------------------------------------------------------------------------------------------
    public static int armourTier(int item) { return item == LEATHER_ARMOUR ? 1 : item == COBALT_ARMOUR ? 2 : item == ASTRAL_ARMOUR ? 3 : 0; }
    public static int armourItem(int tier) { return tier == 1 ? LEATHER_ARMOUR : tier == 2 ? COBALT_ARMOUR : ASTRAL_ARMOUR; }
    /** What a blow does to an armoured steed. */
    public static float armourDamage(MarshintineGameApp.MobEntity m, float dmg) {
        if (!isSteed(m.kind)) return dmg;
        return dmg * (m.armour == 1 ? 0.75f : m.armour == 2 ? 0.55f : m.armour == 3 ? 0.35f : 1f);
    }

    // ---- the undead steeds and their riders (v0.1.202) -------------------------------------------------------------------
    public static final int MAX_UNDEAD = 2;
    /**
     * Rare: on a moonlit meadow or moor a skeleton garron, and in a peat bog (by night, or in the rain) a bog garron.
     * Most carry a rider, a skeleton swordsman or a drovi, and together they hunt you. True when one came.
     */
    public static boolean spawnSteeds(MarshintineGameApp app, double sx, double sz, int surf, BiomeProvider.Biome b, boolean day, boolean rain) {
        long here = 0;
        for (MarshintineGameApp.MobEntity o : app.mobs) if (undead(o.kind) && !o.bond) here++;
        if (here >= MAX_UNDEAD) return false;
        int kind;
        if (b == BiomeProvider.Biome.PEAT_BOG && (!day || rain) && app.worldRng.nextInt(14) == 0) kind = BOG_GARRON;
        else if (!day && grazes(b) && app.worldRng.nextInt(22) == 0) kind = SKELETON_GARRON;
        else return false;
        MarshintineGameApp.MobEntity g = app.addOnGround(kind, sx, sz, surf, false);
        if (g == null) return false;
        if (app.worldRng.nextInt(4) != 0) mountRider(app.mobs, g, app.worldRng);
        return true;
    }
    /** Puts a rider on an undead steed. */
    public static MarshintineGameApp.MobEntity mountRider(List<MarshintineGameApp.MobEntity> mobs, MarshintineGameApp.MobEntity steed, Random r) {
        int rk = steed.kind == BOG_GARRON ? MarshintineHostiles.DROVI : MarshintineHostiles.SKELETON;
        MarshintineGameApp.MobEntity rider = MarshintineHostiles.create(rk, steed.x, steed.y + SEAT_Y, steed.z, r);
        rider.steed = steed; steed.rider = rider; rider.name = null;
        mobs.add(rider);
        return rider;
    }
    /** Where a rider's hips sit above its steed's feet: on the saddle. */
    static final double SEAT_Y = 1.24;
    /** A hunting steed runs at you with its rider; a riderless one only wanders. -1: not ours. */
    public static double steer(MarshintineGameApp.MobEntity m, double px, double py, double pz) {
        if (!undead(m.kind) || m.bond) return -1;
        boolean ridden = m.rider != null && m.rider.steed == m;
        double d = Math.hypot(px - m.x, pz - m.z);
        if (ridden && d < 36 && Math.abs(py - m.y) < 12) {
            m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = px; m.targetZ = pz;
            return d < 3 ? 0.6 : d < 10 ? 2.2 : 3.0;
        }
        m.driven = false;
        return 1.0;
    }

    /** Keeps each rider in its saddle. */
    static void seatRiders(MarshintineGameApp app) {
        for (MarshintineGameApp.MobEntity s : app.mobs) if (s.rider != null && (!app.mobs.contains(s.rider) || s.rider.steed != s)) s.rider = null;
        for (MarshintineGameApp.MobEntity r : app.mobs) {
            MarshintineGameApp.MobEntity s = r.steed;
            if (s == null) continue;
            if (!app.mobs.contains(s) || s.rider != r) { r.steed = null; continue; }
            r.x = s.x; r.y = s.y + SEAT_Y; r.z = s.z; r.vx = r.vz = 0; r.vy = 0; r.onGround = true;
            r.bodyYaw = s.bodyYaw; r.walkAmount = 0f;
        }
    }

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

    /** One line: {@code M kind dim x y z yaw hp leash kx ky kz bond saddled pack coat baby gid name armour} (armour since v0.1.202, sitting since v0.1.203). */
    public static String line(MarshintineGameApp.MobEntity m, int dim) {
        String name = m.name == null ? "-" : Base64.getEncoder().encodeToString(m.name.getBytes(StandardCharsets.UTF_8));
        return String.format(Locale.ROOT, "M %d %d %.3f %.3f %.3f %.1f %.1f %d %d %d %d %d %d %d %d %d %d %s %d %d",
                m.kind, dim, m.x, m.y, m.z, m.bodyYaw, m.hp, m.leash, m.kx, m.ky, m.kz, m.bond ? 1 : 0, m.saddled ? 1 : 0, m.pack, m.coat, m.baby ? 1 : 0, m.gid, name, m.armour, m.sitting ? 1 : 0);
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
            m.pack = Math.max(0, Math.min(2, Integer.parseInt(p[14]))); m.coat = Math.max(0, Integer.parseInt(p[15])) & 0x7F; if ((m.coat & 15) >= COATS) m.coat &= ~15;
            m.baby = p[16].equals("1"); if (m.baby) m.growTimer = 600f;
            m.gid = Math.max(0, Integer.parseInt(p[17]));
            if (!p[18].equals("-")) m.name = new String(Base64.getDecoder().decode(p[18]), StandardCharsets.UTF_8);
            if (!isSteed(kind)) { if (kind != MarshintineFauna.WILDCAT) m.bond = false; m.saddled = false; m.pack = 0; }
            if (p.length > 19) m.armour = Math.max(0, Math.min(3, Integer.parseInt(p[19])));   /* v0.1.202 an optional trailing field */
            if (!isSteed(kind)) m.armour = 0;
            if (p.length > 20) m.sitting = p[20].equals("1");   /* v0.1.203 a wildcat told to sit */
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

    /** v0.1.202 tile shorthand. */
    static void b(float x0, float y0, float z0, float x1, float y1, float z1, int t) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, t); }

    /**
     * The garron (original): a stocky, deep-bodied hill pony. Jointed legs that bend at the knee and hock as it walks,
     * a rounded barrel with shoulders, withers and a sloping croup, a tapering neck under a heavy mane that falls to one
     * side, a shaped head (broad cheeks, a mealy muzzle, nostrils, eyes under a brow), ears that turn and flick, a tail in
     * three swinging lengths, and dark points or pale feathering by coat. Faces -Z.
     */
    public static void drawGarron(MarshintineGameApp.MobEntity m) {
        if (m.kind == SKELETON_GARRON) { drawSkeleton(m); return; }
        boolean bog = m.kind == BOG_GARRON;
        int c = colour(m), mark = bog ? 0 : marking(m);
        int coat = bog ? G_BOG : COAT_TILE[c];
        boolean blackPoints = c == 0 || c == 1 || c == 4 || c == 8 || c == 9;
        boolean pale = c == 2 || c == 5 || c == 6 || c == 7 || c == 9 || c == 10;
        int points = bog ? G_BOG : c == 2 ? G_GREY_POINTS : blackPoints ? G_POINTS : coat;
        int feather = bog ? G_WEED : pale ? G_PALE_FEATHER : G_FEATHER;
        int mane = bog ? G_WEED : c == 2 || c == 5 || c == 6 || c == 7 ? G_SILVER_MANE : c == 3 || c == 10 ? G_FLAXEN : G_MANE;
        int muzzle = bog ? G_BOG : c == 2 || c == 4 || c == 7 || c == 8 || c == 9 ? G_SKIN : G_MUZZLE;
        int eye = bog ? G_BOG_EYE : G_EYE;
        if (mark >= 3) { points = G_WHITE; feather = G_PALE_FEATHER; }   /* white socks */
        int arm = m.armour == 1 ? G_ARM_LEATHER : m.armour == 2 ? G_ARM_COBALT : m.armour == 3 ? G_ARM_ASTRAL : 0;
        float t = (float) ((System.nanoTime() % 1_000_000_000_000L) / 1e9) + (System.identityHashCode(m) % 97) * 0.37f;
        float wa = m.walkAmount, ph = m.walkPhase * 0.9f;
        float breathe = 1f + 0.012f * (float) Math.sin(t * 1.7f);
        float bob = (float) Math.sin(ph * 2f) * 0.025f * wa;

        /* legs: a trot, diagonal pairs together; knees fold back and hocks lift as each leg comes through */
        float[][] legs = {{-0.17f, -0.4f, 0f, 0}, {0.17f, -0.4f, (float) Math.PI, 0}, {-0.17f, 0.42f, (float) Math.PI, 1}, {0.17f, 0.42f, 0f, 1}};
        for (float[] l : legs) {
            boolean hind = l[3] > 0;
            float s = (float) Math.sin(ph + l[2]);
            float swing = s * 28f * wa, bend = Math.max(0f, (float) Math.cos(ph + l[2])) * 46f * wa;
            glPushMatrix(); glTranslatef(l[0], 0.86f + bob, l[1]); glRotatef(swing, 1, 0, 0);
            if (!hind) {
                b(-0.09f, -0.44f, -0.095f, 0.09f, 0.02f, 0.085f, coat);                 /* forearm, muscled */
                b(-0.095f, -0.2f, -0.105f, 0.095f, 0.0f, 0.07f, coat);                  /* the shoulder end of it, broader */
                glTranslatef(0f, -0.44f, 0f); glRotatef(-bend, 1, 0, 0);                 /* the knee folds back (the hoof comes up behind) */
                b(-0.075f, -0.05f, -0.08f, 0.075f, 0.03f, 0.07f, points);               /* knee */
            } else {
                glRotatef(-16f, 1, 0, 0);
                b(-0.105f, -0.46f, -0.11f, 0.105f, 0.04f, 0.13f, coat);                 /* gaskin and thigh */
                glTranslatef(0f, -0.46f, 0.02f); glRotatef(16f + bend * 0.8f, 1, 0, 0);  /* the hock lifts the foot, swinging it forward */
                b(-0.07f, -0.05f, -0.05f, 0.07f, 0.04f, 0.11f, points);                 /* hock, its point behind */
            }
            b(-0.06f, -0.26f, -0.06f, 0.06f, 0.0f, 0.06f, points);                      /* cannon bone */
            if (arm != 0 && !hind) b(-0.068f, -0.2f, -0.068f, 0.068f, -0.02f, 0.068f, arm);   /* shin guard */
            b(-0.08f, -0.34f, -0.075f, 0.08f, -0.2f, 0.1f, feather);                    /* fetlock and its feathering */
            b(-0.065f, -0.4f, 0.02f, 0.065f, -0.3f, 0.12f, feather);                    /* the feather hangs long behind */
            b(-0.075f, -0.42f, -0.085f, 0.075f, -0.34f, 0.075f, G_HOOF);                /* hoof */
            glPopMatrix();
        }

        glPushMatrix(); glTranslatef(0f, bob, 0f);
        /* the body: barrel, chest, shoulders, withers, croup and belly */
        glPushMatrix(); glTranslatef(0f, 0.92f, 0f); glScalef(1f, breathe, 1f); glTranslatef(0f, -0.92f, 0f);
        b(-0.27f, 0.64f, -0.5f, 0.27f, 1.2f, 0.48f, coat);                               /* barrel */
        b(-0.245f, 0.58f, -0.38f, 0.245f, 0.66f, 0.34f, coat);                           /* belly */
        b(-0.29f, 0.74f, -0.52f, 0.29f, 1.12f, -0.26f, coat);                            /* shoulders */
        b(-0.23f, 0.66f, -0.62f, 0.23f, 1.1f, -0.48f, coat);                             /* broad chest */
        glPopMatrix();
        b(-0.11f, 1.18f, -0.52f, 0.11f, 1.28f, -0.26f, coat);                            /* withers */
        b(-0.275f, 0.8f, 0.42f, 0.275f, 1.22f, 0.62f, coat);                             /* hindquarters */
        b(-0.2f, 1.18f, 0.3f, 0.2f, 1.26f, 0.6f, coat);                                   /* croup */
        if (c == 0 && !bog) {                                                               /* the dun's dorsal stripe, withers to tail */
            b(-0.035f, 1.255f, 0.3f, 0.035f, 1.266f, 0.6f, mane);
            b(-0.035f, 1.2f, -0.26f, 0.035f, 1.212f, 0.3f, mane);
            b(-0.035f, 1.275f, -0.5f, 0.035f, 1.286f, -0.26f, mane);
        }
        if (bog) {                                                                          /* the bog has had it a long while */
            b(0.27f, 0.78f, -0.3f, 0.282f, 1.08f, 0.1f, G_SOCKET);                          /* a rotted hole in the far flank... */
            for (int k = 0; k < 4; k++) b(0.272f, 0.8f, -0.27f + k * 0.1f, 0.29f, 1.06f, -0.235f + k * 0.1f, G_BONE);   /* ...and the ribs through it */
            for (int k = 0; k < 5; k++) {                                                   /* clumps of mud and moss on its back and quarters */
                float z = -0.4f + k * 0.22f, x = ((k * 37) % 5 - 2) * 0.07f;
                b(x - 0.07f, 1.19f + (k == 2 ? 0.02f : 0f), z, x + 0.07f, 1.25f, z + 0.12f, k % 2 == 0 ? G_WEED : G_MUD);
            }
            b(-0.29f, 0.62f, -0.5f, -0.24f, 0.8f, -0.2f, G_MUD); b(0.24f, 0.62f, 0.2f, 0.29f, 0.84f, 0.5f, G_MUD);
        }
        if (bog) for (int i = 0; i < 7; i++) {                                              /* bog weed trailing from the belly and flanks */
            float zx = -0.4f + i * 0.13f, len = 0.08f + ((i * 53) % 7) * 0.025f, sd = i % 2 == 0 ? -1 : 1;
            b(-0.2f + i * 0.05f, 0.58f - len, zx, -0.16f + i * 0.05f, 0.6f, zx + 0.05f, G_WEED);
            b(sd * 0.275f - 0.012f, 0.7f - len, zx, sd * 0.275f + 0.012f, 0.95f, zx + 0.04f, G_WEED);
        }
        if (arm != 0) {                                                                     /* barding: chest plate, flank plates and the croup piece */
            b(-0.25f, 0.68f, -0.645f, 0.25f, 1.08f, -0.605f, arm);
            b(-0.3f, 0.8f, -0.52f, -0.285f, 1.12f, -0.24f, arm); b(0.285f, 0.8f, -0.52f, 0.3f, 1.12f, -0.24f, arm);
            b(-0.287f, 0.96f, 0.4f, 0.287f, 1.235f, 0.635f, arm);
            for (int sd = -1; sd <= 1; sd += 2) for (int k = 0; k < 3; k++)
                b(sd * 0.298f - 0.006f, 1.06f - k * 0.1f, -0.5f + k * 0.08f, sd * 0.298f + 0.006f, 1.08f - k * 0.1f, -0.48f + k * 0.08f, MarshintinePassiveMobs.T_DARK);   /* rivets */
        }

        /* the tail: dock, then two lengths of hair that swing after it */
        float sw = (float) Math.sin(t * 1.3f) * 10f + (float) Math.sin(ph * 0.5f) * 8f * wa;
        glPushMatrix(); glTranslatef(0f, 1.2f, 0.61f); glRotatef(-28f, 1, 0, 0); glRotatef(sw * 0.4f, 0, 0, 1);
        b(-0.055f, -0.18f, -0.04f, 0.055f, 0.03f, 0.07f, mane);
        glTranslatef(0f, -0.17f, 0f); glRotatef(14f, 1, 0, 0); glRotatef(sw * 0.6f, 0, 0, 1);
        b(-0.08f, -0.3f, -0.05f, 0.08f, 0.0f, 0.09f, mane);
        glTranslatef(0f, -0.28f, 0f); glRotatef(8f, 1, 0, 0); glRotatef(sw, 0, 0, 1);
        b(-0.095f, -0.32f, -0.06f, 0.095f, 0.0f, 0.1f, mane);
        b(-0.07f, -0.4f, -0.04f, 0.07f, -0.3f, 0.08f, mane);                              /* the long end */
        glPopMatrix();

        /* the neck, tapering, with the mane falling to the near side */
        float nod = (float) Math.sin(ph * 2f) * 4f * wa + (float) Math.sin(t * 0.6f) * 2f;
        glPushMatrix(); glTranslatef(0f, 1.06f, -0.5f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(-38f - m.graze * 70f + nod, 1, 0, 0);
        b(-0.14f, -0.04f, -0.18f, 0.14f, 0.32f, 0.15f, coat);                             /* neck, thick at the base */
        b(-0.115f, 0.28f, -0.14f, 0.115f, 0.62f, 0.12f, coat);                            /* and slimmer at the throat */
        b(-0.05f, 0.0f, 0.13f, 0.05f, 0.68f, 0.2f, mane);                                 /* the crest */
        for (int i = 0; i < 6; i++) {                                                      /* locks of mane, of different lengths */
            float y0 = 0.04f + i * 0.105f, hang = 0.14f + ((i * 37) % 5) * 0.025f;
            float lift = (float) Math.sin(t * 2.1f + i) * 0.008f + wa * 0.015f;
            b(-0.155f - lift, y0 - hang * 0.4f, 0.0f + (i % 2) * 0.02f, -0.1f, y0 + 0.12f, 0.19f, mane);
            if (bog) b(-0.15f - lift, y0 - hang * 1.6f, 0.04f, -0.12f, y0 - hang * 0.4f, 0.1f, G_WEED);   /* weed hanging long from the mane */
        }
        if (arm != 0) {                                                                     /* the crinet: plates down the neck */
            for (int k = 0; k < 3; k++) b(-0.152f, 0.04f + k * 0.19f, -0.2f, 0.152f, 0.2f + k * 0.19f, -0.14f, arm);
            b(0.142f, 0.04f, -0.18f, 0.152f, 0.58f, 0.1f, arm);
        }
        /* the head */
        glTranslatef(0f, 0.6f, 0f); glRotatef(14f - nod * 0.5f, 1, 0, 0);
        b(-0.115f, -0.06f, -0.28f, 0.115f, 0.16f, 0.05f, coat);                           /* brow and skull */
        b(-0.128f, -0.12f, -0.14f, 0.128f, 0.05f, 0.04f, coat);                           /* broad cheeks */
        b(-0.088f, -0.07f, -0.44f, 0.088f, 0.11f, -0.27f, coat);                          /* the bridge of the nose */
        b(-0.096f, -0.14f, -0.56f, 0.096f, 0.04f, -0.42f, muzzle);                        /* the muzzle, soft and mealy */
        b(-0.08f, -0.16f, -0.52f, 0.08f, -0.11f, -0.3f, muzzle);                          /* the chin and lower jaw */
        b(-0.075f, -0.05f, -0.565f, -0.03f, 0.0f, -0.555f, G_SKIN);                       /* nostrils */
        b(0.03f, -0.05f, -0.565f, 0.075f, 0.0f, -0.555f, G_SKIN);
        b(-0.097f, -0.108f, -0.565f, 0.097f, -0.098f, -0.44f, G_SKIN);                    /* the line of the mouth */
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.124f : 0.114f, 0.03f, -0.21f, sd < 0 ? -0.114f : 0.124f, 0.095f, -0.13f, eye);   /* eyes */
            b(sd < 0 ? -0.128f : 0.1f, 0.095f, -0.22f, sd < 0 ? -0.1f : 0.128f, 0.125f, -0.12f, coat);      /* and the brow over them */
            /* ears: they turn about, and now and then one flicks */
            float flick = (float) Math.max(0, Math.sin(t * 0.9f + sd * 1.7f) - 0.93) * 300f;
            glPushMatrix(); glTranslatef(sd * 0.07f, 0.15f, -0.01f); glRotatef(-sd * 14f, 0, 0, 1); glRotatef(-8f + flick, 1, 0, 0);
            glRotatef(sd * (float) Math.sin(t * 0.4f + sd) * 18f, 0, 1, 0);
            b(-0.032f, 0f, -0.025f, 0.032f, 0.09f, 0.028f, coat);
            b(-0.022f, 0.09f, -0.018f, 0.022f, 0.15f, 0.02f, coat);
            b(-0.018f, 0.01f, -0.028f, 0.018f, 0.12f, -0.024f, points);                    /* the dark inside */
            glPopMatrix();
        }
        if (mark == 1 || mark == 2 || mark == 4) b(-0.032f, 0.04f, -0.287f, 0.032f, 0.12f, -0.281f, G_WHITE);   /* a star */
        if (mark == 2 || mark == 4) {                                                       /* a blaze down the face */
            b(-0.034f, 0.108f, -0.44f, 0.034f, 0.116f, -0.27f, G_WHITE);
            b(-0.034f, -0.06f, -0.566f, 0.034f, 0.045f, -0.561f, G_WHITE);
            b(-0.034f, 0.04f, -0.445f, 0.034f, 0.116f, -0.44f, G_WHITE);
        }
        if (arm != 0) {                                                                     /* the chamfron, a plate down the face */
            b(-0.096f, 0.112f, -0.43f, 0.096f, 0.13f, -0.12f, arm);
            b(-0.07f, -0.02f, -0.29f, 0.07f, 0.17f, -0.282f, arm);
            b(-0.02f, 0.13f, -0.3f, 0.02f, 0.2f, -0.22f, arm);                               /* its crest */
        }
        b(-0.065f, 0.02f, -0.24f, 0.065f, 0.19f, -0.1f, mane);                             /* the forelock, over the brow */
        b(-0.035f, -0.06f, -0.27f, 0.045f, 0.06f, -0.24f, mane);
        if (m.leash != 0 || m.saddled) {                                                    /* a rope halter, or a bridle under the saddle */
            int strap = m.saddled ? G_LEATHER : G_ROPE;
            b(-0.1f, -0.09f, -0.47f, 0.1f, 0.075f, -0.44f, strap);                         /* noseband */
            b(-0.132f, -0.12f, -0.3f, -0.128f, 0.15f, -0.27f, strap);                      /* cheek pieces */
            b(0.128f, -0.12f, -0.3f, 0.132f, 0.15f, -0.27f, strap);
            b(-0.118f, 0.15f, -0.06f, 0.118f, 0.175f, -0.03f, strap);                      /* the headpiece behind the ears */
            b(-0.12f, -0.13f, -0.04f, 0.12f, -0.105f, -0.01f, strap);                      /* throatlatch */
            if (m.saddled) for (int sd = -1; sd <= 1; sd += 2)
                b(sd * 0.1f - 0.012f, -0.12f, -0.5f, sd * 0.1f + 0.012f, -0.08f, -0.46f, MarshintinePassiveMobs.T_DARK);   /* the bit's rings */
        }
        glPopMatrix();

        if (m.saddled) {
            b(-0.315f, 1.17f, -0.3f, 0.315f, 1.215f, 0.36f, G_TARTAN);                     /* a tartan saddle cloth */
            b(-0.32f, 1.0f, -0.28f, -0.305f, 1.2f, 0.34f, G_TARTAN);
            b(0.305f, 1.0f, -0.28f, 0.32f, 1.2f, 0.34f, G_TARTAN);
            b(-0.26f, 1.21f, -0.2f, 0.26f, 1.27f, 0.22f, G_LEATHER);                      /* the seat */
            b(-0.27f, 1.21f, -0.24f, 0.27f, 1.31f, -0.15f, G_LEATHER);                    /* knee rolls */
            b(-0.07f, 1.31f, -0.25f, 0.07f, 1.38f, -0.17f, G_LEATHER);                    /* pommel */
            b(-0.19f, 1.26f, 0.16f, 0.19f, 1.37f, 0.25f, G_LEATHER);                      /* cantle */
            for (int sd = -1; sd <= 1; sd += 2) {
                float x0 = sd < 0 ? -0.305f : 0.29f, x1 = sd < 0 ? -0.29f : 0.305f;
                b(x0, 0.88f, -0.17f, x1, 1.23f, 0.1f, G_LEATHER);                           /* saddle flaps */
                b(sd * 0.3f - 0.012f, 0.74f, -0.04f, sd * 0.3f + 0.012f, 0.9f, -0.01f, G_LEATHER);   /* stirrup leathers */
                float sx = sd * 0.31f;
                b(sx - 0.04f, 0.66f, -0.06f, sx + 0.04f, 0.68f, 0.02f, MarshintinePassiveMobs.T_DARK);   /* the irons: a tread */
                b(sx - 0.04f, 0.68f, -0.06f, sx - 0.03f, 0.75f, 0.02f, MarshintinePassiveMobs.T_DARK);   /* and two sides */
                b(sx + 0.03f, 0.68f, -0.06f, sx + 0.04f, 0.75f, 0.02f, MarshintinePassiveMobs.T_DARK);
            }
            b(-0.28f, 0.6f, -0.08f, 0.28f, 0.88f, -0.02f, G_LEATHER);                      /* the girth under the belly */
        }
        if (m.pack == PACK_CHEST) {
            b(-0.12f, 1.2f, 0.25f, 0.12f, 1.24f, 0.4f, G_LEATHER);                         /* the strap over the croup */
            for (int sd = -1; sd <= 1; sd += 2) {
                float a = sd < 0 ? -0.5f : 0.28f, e = sd < 0 ? -0.28f : 0.5f;
                b(a, 0.82f, 0.14f, e, 1.12f, 0.52f, G_PLANK);                               /* the box */
                b(a - 0.01f, 1.12f, 0.13f, e + 0.01f, 1.2f, 0.53f, G_PLANK);                /* its lid */
                b(sd < 0 ? a - 0.012f : e, 1.04f, 0.3f, sd < 0 ? a : e + 0.012f, 1.14f, 0.36f, MarshintinePassiveMobs.T_DARK);   /* latch */
                b(sd < 0 ? -0.29f : 0.27f, 0.86f, 0.24f, sd < 0 ? -0.27f : 0.29f, 1.22f, 0.28f, G_LEATHER);   /* the strap down */
            }
        } else if (m.pack == PACK_BARREL) {
            b(-0.12f, 1.2f, 0.25f, 0.12f, 1.24f, 0.4f, G_LEATHER);
            for (int sd = -1; sd <= 1; sd += 2) {                                           /* a cask either side, rounded by its staves */
                float cx = sd * 0.4f;
                b(cx - 0.11f, 0.8f, 0.12f, cx + 0.11f, 1.2f, 0.5f, G_STAVE);
                b(cx - 0.14f, 0.84f, 0.15f, cx + 0.14f, 1.16f, 0.47f, G_STAVE);
                b(cx - 0.08f, 0.83f, 0.1f, cx + 0.08f, 1.17f, 0.52f, G_STAVE);              /* the heads, front and back */
                b(sd < 0 ? -0.29f : 0.27f, 0.86f, 0.24f, sd < 0 ? -0.27f : 0.29f, 1.22f, 0.28f, G_LEATHER);
            }
        }
        glPopMatrix();
    }

    /**
     * The skeleton garron (original): bare, weathered bone. Jointed legs with knobbed joints and old iron shoes, a spine
     * whose spines stand tall over the withers, ribs that curve out and back in, shoulder blades and a broad pelvis, a
     * long skull with a row of teeth and embers deep in its eyes, and the last rags of hide and mane hanging off it.
     */
    static void drawSkeleton(MarshintineGameApp.MobEntity m) {
        float t = (float) ((System.nanoTime() % 1_000_000_000_000L) / 1e9) + (System.identityHashCode(m) % 97) * 0.37f;
        float wa = m.walkAmount, ph = m.walkPhase * 0.9f;
        float rattle = (float) Math.sin(t * 9f) * 0.006f * (0.3f + wa);
        float[][] legs = {{-0.16f, -0.4f, 0f, 0}, {0.16f, -0.4f, (float) Math.PI, 0}, {-0.16f, 0.42f, (float) Math.PI, 1}, {0.16f, 0.42f, 0f, 1}};
        for (float[] l : legs) {
            boolean hind = l[3] > 0;
            float sn = (float) Math.sin(ph + l[2]), bend = Math.max(0f, (float) Math.cos(ph + l[2])) * 46f * wa;
            glPushMatrix(); glTranslatef(l[0], 0.86f, l[1]); glRotatef(sn * 28f * wa + (hind ? -16f : 0f), 1, 0, 0);
            if (hind) {
                b(-0.05f, -0.2f, -0.05f, 0.05f, 0.04f, 0.06f, G_BONE);                            /* the head of the thigh bone */
                b(-0.035f, -0.46f, -0.035f, 0.035f, -0.18f, 0.035f, G_BONE);
                b(-0.045f, -0.3f, -0.07f, 0.045f, -0.24f, -0.03f, G_BONE);                        /* stifle */
            } else {
                b(-0.04f, -0.44f, -0.035f, 0.04f, 0.02f, 0.04f, G_BONE);
                b(-0.02f, -0.36f, 0.035f, 0.02f, -0.06f, 0.055f, G_BONE);                         /* the second, thinner bone */
            }
            glTranslatef(0f, hind ? -0.46f : -0.44f, 0f); glRotatef(hind ? 16f + bend * 0.8f : -bend, 1, 0, 0);
            b(-0.055f, -0.05f, -0.05f, 0.055f, 0.045f, hind ? 0.09f : 0.055f, G_BONE);            /* knee or hock, knobbed */
            b(-0.03f, -0.3f, -0.03f, 0.03f, 0.0f, 0.03f, G_BONE);                                  /* cannon */
            b(-0.045f, -0.35f, -0.045f, 0.045f, -0.29f, 0.05f, G_BONE);                            /* fetlock */
            b(-0.035f, -0.38f, -0.06f, 0.035f, -0.34f, 0.03f, G_BONE);                             /* pastern */
            b(-0.06f, -0.42f, -0.075f, 0.06f, -0.37f, 0.055f, G_SOCKET);                           /* hoof, old and black */
            b(-0.065f, -0.425f, -0.08f, 0.065f, -0.41f, 0.06f, MarshintinePassiveMobs.T_DARK);    /* and the iron shoe still on it */
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0f, rattle, 0f);
        for (int k = 0; k < 11; k++) {                                                             /* spine: vertebrae, their spines tall over the withers */
            float z = -0.52f + k * 0.105f, tall = k < 4 ? 0.14f - k * 0.025f : 0.04f;
            b(-0.04f, 1.12f, z, 0.04f, 1.2f, z + 0.08f, G_BONE);
            b(-0.012f, 1.2f, z + 0.02f, 0.012f, 1.2f + tall, z + 0.06f, G_BONE);
        }
        for (int k = 0; k < 7; k++) {                                                              /* ribs: out and down, then curving back in */
            float z = -0.44f + k * 0.1f, deep = 0.5f - Math.abs(k - 2.5f) * 0.05f, w = 0.26f - Math.abs(k - 2.5f) * 0.012f;
            for (int sd = -1; sd <= 1; sd += 2) {
                float xo = sd * w, xi = sd * (w - 0.05f);
                b(Math.min(sd * 0.04f, xo), 1.14f, z, Math.max(sd * 0.04f, xo), 1.17f, z + 0.035f, G_BONE);                 /* from the spine */
                b(Math.min(xo, xo - sd * 0.03f), 1.16f - deep * 0.6f, z, Math.max(xo, xo - sd * 0.03f), 1.16f, z + 0.035f, G_BONE);   /* the side */
                b(Math.min(xi, xi - sd * 0.03f), 1.16f - deep, z + 0.01f, Math.max(xi, xi - sd * 0.03f), 1.17f - deep * 0.6f, z + 0.045f, G_BONE);   /* curving in */
            }
        }
        b(-0.07f, 0.66f, -0.46f, 0.07f, 0.71f, -0.02f, G_BONE);                                   /* breastbone */
        for (int sd = -1; sd <= 1; sd += 2) {                                                      /* shoulder blades */
            glPushMatrix(); glTranslatef(sd * 0.25f, 1.0f, -0.42f); glRotatef(-22f, 1, 0, 0);
            b(-0.02f, -0.18f, -0.06f, 0.02f, 0.2f, 0.07f, G_BONE);
            glPopMatrix();
        }
        b(-0.25f, 1.04f, 0.42f, 0.25f, 1.16f, 0.6f, G_BONE);                                       /* pelvis: the wings */
        b(-0.16f, 0.9f, 0.44f, -0.1f, 1.06f, 0.62f, G_BONE); b(0.1f, 0.9f, 0.44f, 0.16f, 1.06f, 0.62f, G_BONE);
        b(-0.29f, 1.06f, 0.44f, -0.24f, 1.14f, 0.52f, G_BONE); b(0.24f, 1.06f, 0.44f, 0.29f, 1.14f, 0.52f, G_BONE);   /* the points of the hips */
        b(-0.1f, 0.92f, 0.45f, 0.1f, 1.04f, 0.61f, G_SOCKET);
        /* rags of old hide, hanging */
        float sway = (float) Math.sin(t * 1.6f) * 0.015f;
        b(-0.27f, 0.9f + sway, -0.16f, -0.258f, 1.14f, -0.06f, G_MUD);
        b(0.258f, 0.95f - sway, 0.14f, 0.27f, 1.15f, 0.22f, G_MUD);
        glPushMatrix(); glTranslatef(0f, 1.18f, 0.62f); glRotatef(-30f + (float) Math.sin(t * 1.3f) * 7f, 1, 0, 0);   /* a tail of little bones */
        for (int k = 0; k < 6; k++) { float s = 0.026f - k * 0.003f; b(-s, -0.09f - k * 0.09f, -s, s, -k * 0.09f, s, G_BONE); }
        b(-0.03f, -0.55f, -0.02f, 0.03f, -0.36f, 0.03f, G_SILVER_MANE);                              /* a last wisp of hair */
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, 1.1f, -0.52f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(-38f - m.graze * 70f, 1, 0, 0);
        for (int k = 0; k < 6; k++) {                                                              /* neck bones, with their knobs */
            float y = k * 0.1f;
            b(-0.045f, y, -0.05f, 0.045f, y + 0.08f, 0.05f, G_BONE);
            b(-0.06f, y + 0.02f, -0.02f, 0.06f, y + 0.05f, 0.02f, G_BONE);
            b(-0.012f, y + 0.02f, 0.05f, 0.012f, y + 0.06f, 0.09f, G_BONE);
        }
        for (int i = 0; i < 4; i++) b(-0.09f, 0.08f + i * 0.13f - 0.06f, 0.04f, -0.06f, 0.12f + i * 0.13f, 0.08f, G_SILVER_MANE);   /* ragged mane */
        glTranslatef(0f, 0.58f, 0f); glRotatef(16f, 1, 0, 0);
        float jaw = 6f + Math.max(0f, (float) Math.sin(t * 0.8f) - 0.6f) * 40f;                     /* the jaw hangs, and clacks now and then */
        b(-0.11f, -0.04f, -0.24f, 0.11f, 0.16f, 0.04f, G_BONE);                                    /* the braincase */
        b(-0.125f, -0.04f, -0.2f, -0.085f, 0.04f, -0.08f, G_BONE); b(0.085f, -0.04f, -0.2f, 0.125f, 0.04f, -0.08f, G_BONE);   /* cheekbones */
        b(-0.075f, -0.03f, -0.52f, 0.075f, 0.08f, -0.24f, G_BONE);                                 /* the long face */
        b(-0.055f, 0.08f, -0.46f, 0.055f, 0.1f, -0.26f, G_BONE);                                   /* the ridge of the nose */
        b(-0.05f, -0.03f, -0.528f, 0.05f, 0.05f, -0.52f, G_SOCKET);                                /* the nasal hole */
        for (int k = 0; k < 6; k++) b(-0.065f + k * 0.024f, -0.06f, -0.52f, -0.05f + k * 0.024f, -0.03f, -0.505f, G_BONE);   /* top teeth */
        glPushMatrix(); glTranslatef(0f, -0.04f, -0.06f); glRotatef(jaw, 1, 0, 0);
        b(-0.07f, -0.08f, -0.46f, 0.07f, -0.03f, 0.0f, G_BONE);                                    /* the jaw */
        for (int k = 0; k < 6; k++) b(-0.065f + k * 0.024f, -0.03f, -0.455f, -0.05f + k * 0.024f, 0.0f, -0.44f, G_BONE);   /* bottom teeth */
        glPopMatrix();
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.114f : 0.074f, 0.02f, -0.22f, sd < 0 ? -0.074f : 0.114f, 0.11f, -0.11f, G_SOCKET);   /* deep sockets */
            b(sd < 0 ? -0.116f : 0.098f, 0.05f, -0.19f, sd < 0 ? -0.098f : 0.116f, 0.08f, -0.15f, G_EMBER);    /* an ember in each */
            b(sd * 0.07f - 0.02f, 0.15f, -0.02f, sd * 0.07f + 0.02f, 0.23f, 0.02f, G_BONE);                  /* ears of bone */
        }
        glPopMatrix();
        if (m.saddled) {
            b(-0.28f, 1.19f, -0.22f, 0.28f, 1.27f, 0.24f, G_LEATHER);
            b(-0.07f, 1.27f, -0.25f, 0.07f, 1.35f, -0.17f, G_LEATHER);
            b(-0.19f, 1.25f, 0.16f, 0.19f, 1.36f, 0.25f, G_LEATHER);
            for (int sd = -1; sd <= 1; sd += 2) b(sd < 0 ? -0.3f : 0.285f, 0.9f, -0.17f, sd < 0 ? -0.285f : 0.3f, 1.22f, 0.1f, G_LEATHER);
        }
        if (m.armour != 0) {
            int arm = m.armour == 1 ? G_ARM_LEATHER : m.armour == 2 ? G_ARM_COBALT : G_ARM_ASTRAL;
            b(-0.25f, 0.7f, -0.62f, 0.25f, 1.06f, -0.58f, arm);
            b(-0.27f, 0.98f, 0.4f, 0.27f, 1.2f, 0.64f, arm);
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
            case G_MUZZLE -> rgb(226 - n, 206 - n, 168 - n);   /* the mealy muzzle */
            case G_POINTS -> { double s = Math.sin(x * 2.2 + y * 0.3); int v = (int) (40 + s * 8) - n / 2; yield rgb(v + 4, v - 2, v - 6); }
            case G_HOOF -> { boolean grain = x % 3 == 0; int v = (int) (58 + y * 2) - n / 2; yield grain ? rgb(v - 12, v - 14, v - 16) : rgb(v, v - 4, v - 10); }
            case G_EYE -> {   /* a dark, soft eye with a glint, lashes above */
                if (y < 3) yield rgb(30, 22, 18);
                if (x >= 9 && x <= 11 && y >= 4 && y <= 6) yield rgb(238, 236, 228);
                yield rgb(34 + n / 3, 24 + n / 3, 20 + n / 3);
            }
            case G_SKIN -> rgb(52 - n / 2, 48 - n / 2, 50 - n / 2);
            case G_GREY_POINTS -> { double sp = Math.sin(x * 1.1) * Math.cos(y * 1.4); int v = (int) (112 + sp * 14) - n; yield rgb(v, v, v + 2); }
            case G_PALE_FEATHER -> { double s = Math.sin(x * 2.9 + Math.sin(y * 0.6)); int v = (int) (222 + s * 14) - n; yield rgb(v, v - 4, v - 14); }
            case G_TARTAN -> {   /* a red Highland sett: green and dark bands across, a thin yellow line */
                boolean gx = (x / 3) % 3 == 1, gy = (y / 3) % 3 == 1, line = x % 8 == 6 || y % 8 == 6;
                if (line) yield rgb(222, 196, 88);
                if (gx && gy) yield rgb(26 - n / 3, 52 - n / 3, 40 - n / 3);
                if (gx || gy) yield rgb(96 - n / 2, 36 - n / 3, 34 - n / 3);
                yield rgb(176 - n, 34 - n / 3, 36 - n / 3);
            }
            case G_SILVER_MANE -> { double s = Math.sin(x * 2.6 + y * 0.25); int v = (int) (214 + s * 22) - n; yield rgb(v, v, v - 4); }
            case G_ROPE -> { boolean twist = (x + y) % 4 < 2; yield twist ? rgb(176 - n, 140 - n, 90 - n / 2) : rgb(140 - n, 106 - n, 64 - n / 2); }
            case G_CHESTNUT -> rgb((int) (168 + hair * 10) - n, (int) (86 + hair * 6) - n / 2, (int) (42 + hair * 3) - n / 3);
            case G_BLACK -> { int v = (int) (34 + hair * 7) - n / 3; yield rgb(v, v - 2, v + 2); }
            case G_PALOMINO -> rgb((int) (222 + hair * 8) - n, (int) (178 + hair * 7) - n, (int) (94 + hair * 4) - n / 2);
            case G_CREAM -> rgb((int) (238 + hair * 5) - n, (int) (224 + hair * 5) - n, (int) (190 + hair * 4) - n);
            case G_SILVER_DAPPLE -> { double sp = Math.sin(x * 1.3) * Math.cos(y * 1.3); yield rgb((int) (98 + sp * 22 + hair * 5) - n, (int) (70 + sp * 16) - n / 2, (int) (54 + sp * 12) - n / 2); }
            case G_ROAN -> { boolean white = ((x * 7 + y * 13 + (int) (nn * 9)) % 3) == 0; int v = white ? 196 - n : 56 - n / 2; yield rgb(v, v + 2, v + 10); }
            case G_PIEBALD, G_SKEWBALD -> {   /* bold patches of white on black or brown */
                double patch = Math.sin(x * 0.55 + 1.3) + Math.cos(y * 0.5 + 0.4) + Math.sin((x + y) * 0.3);
                if (patch > 0.6) yield rgb(236 - n, 232 - n, 224 - n);
                yield t == G_PIEBALD ? rgb((int) (36 + hair * 6) - n / 3, (int) (32 + hair * 6) - n / 3, (int) (34 + hair * 6) - n / 3)
                        : rgb((int) (150 + hair * 10) - n, (int) (82 + hair * 6) - n / 2, (int) (44 + hair * 3) - n / 3);
            }
            case G_FLAXEN -> { double s = Math.sin(x * 2.6 + y * 0.25); yield rgb((int) (232 + s * 16) - n, (int) (206 + s * 14) - n, (int) (150 + s * 10) - n); }
            case G_WHITE -> rgb(240 - n / 2, 238 - n / 2, 232 - n / 2);
            case G_ARM_LEATHER -> { boolean edge = x == 0 || x == 15 || y == 0 || y == 15; boolean stud = x % 5 == 2 && y % 5 == 2; yield stud ? rgb(196, 176, 120) : edge ? rgb(84, 46, 24) : rgb(132 - n, 78 - n / 2, 40 - n / 3); }
            case G_ARM_COBALT -> { boolean edge = x == 0 || x == 15 || y == 0 || y == 15; boolean shine = (x + y) % 9 == 0; yield edge ? rgb(70, 82, 112) : shine ? rgb(196, 210, 236) : rgb(108 - n / 2, 124 - n / 2, 168 - n / 2); }
            case G_ARM_ASTRAL -> { boolean edge = x == 0 || x == 15 || y == 0 || y == 15; boolean star = (x * 5 + y * 3) % 17 == 0; yield edge ? rgb(212, 172, 72) : star ? rgb(255, 246, 210) : rgb(70 - n / 3, 58 - n / 3, 120 - n / 2); }
            case G_BONE -> { int v = 222 - y * 2 - n; yield rgb(v, v - 6, v - 24); }
            case G_SOCKET -> rgb(24 + n / 4, 20 + n / 4, 22 + n / 4);
            case G_BOG -> {   /* peat-dark hide, wet, with moss in its creases */
                double moss = Math.sin(x * 1.7 + y * 0.6) * Math.cos(y * 1.1);
                yield moss > 0.5 ? rgb(70 - n / 2, 96 - n / 2, 40 - n / 3) : rgb((int) (64 + hair * 6) - n / 2, (int) (52 + hair * 5) - n / 2, (int) (38 + hair * 3) - n / 3);
            }
            case G_WEED -> { double s = Math.sin(x * 2.3 + y * 0.4); yield rgb((int) (52 + s * 12) - n / 2, (int) (84 + s * 16) - n / 2, (int) (40 + s * 8) - n / 3); }
            case G_BOG_EYE -> (x > 4 && x < 12 && y > 3 && y < 12) ? rgb(176, 222, 92) : rgb(30, 40, 22);
            case G_EMBER -> { double d = Math.hypot(x - 7.5, y - 7.5); yield d < 3 ? rgb(255, 236, 160) : d < 6 ? rgb(236, 112, 40) : rgb(120, 30, 18); }
            case G_MUD -> { double s = Math.sin(x * 0.9 + y * 1.3) * Math.cos(y * 0.7); yield rgb((int) (58 + s * 10) - n / 2, (int) (44 + s * 8) - n / 2, (int) (30 + s * 6) - n / 3); }
            default -> {   /* G_PLANK: the chest's boards, with an iron latch */
                if (x >= 7 && x <= 8 && y >= 5 && y <= 9) yield rgb(84, 84, 92);
                boolean gap = y % 5 == 0; yield gap ? rgb(98, 66, 36) : rgb(168 - n, 120 - n, 70 - n / 2);
            }
        };
    }

    /** The items' pictures at S px. */
    public static int[] iconAt(int id, int S) {
        int[] t = new int[S * S];
        if (armourTier(id) > 0) {   /* v0.1.202 garron armour: a chamfron over a chest plate */
            int[] col = armourTier(id) == 1 ? new int[]{0xFF8A522A, 0xFFB07040, 0xFFD0B070} : armourTier(id) == 2 ? new int[]{0xFF4E5C80, 0xFF7C8EBC, 0xFFC8D4EE} : new int[]{0xFF3A2E6A, 0xFF5A4AA0, 0xFFE2B048};
            MarshintineLarder.disc(t, S, 0.5f, 0.66f, 0.36f, 0.22f, col[0]);
            MarshintineLarder.disc(t, S, 0.5f, 0.64f, 0.3f, 0.16f, col[1]);
            MarshintineLarder.line(t, S, 0.5f, 0.1f, 0.5f, 0.5f, 7f / 32f, col[0]);
            MarshintineLarder.line(t, S, 0.5f, 0.14f, 0.5f, 0.46f, 4.5f / 32f, col[1]);
            MarshintineLarder.disc(t, S, 0.5f, 0.12f, 0.06f, 0.05f, col[2]);
            for (int k = 0; k < 3; k++) MarshintineLarder.disc(t, S, 0.32f + k * 0.18f, 0.66f, 0.03f, 0.03f, col[2]);
        } else if (id == LEAD) {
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
