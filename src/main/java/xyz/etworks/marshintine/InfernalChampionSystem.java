package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Champions: rare, named beasts that roam the Highlands with a modifier.
 *
 * <p>v0.1.211 Champions remade. Each title is its own creature, drawn large from its own model, and each fights its own
 * way. They can be hit, they hit back, and they leave a reward when they fall:
 * <ul>
 * <li><b>Ultra Elder Coo</b>: a giant highland coo, 2.6 times a coo's size, in cairn-slate barding. It tramples, and every
 *     seven seconds it rears and stamps: everyone near is thrown back and hurt, less the further off.</li>
 * <li><b>Infernal Highland Ram</b>: a big ram with a charred, smouldering fleece and great curled horns. It backs off
 *     and charges in a straight line; a hit throws you hard.</li>
 * <li><b>Rose-Touched Cairn Stalker</b>: the cairn wraith, half again as tall. It steps through the air to just behind
 *     you and strikes.</li>
 * </ul>
 * Modifiers: <b>Ultra Armored</b> takes half damage (and wears more plate), <b>Bulwark Regen</b> heals, <b>Sprint 1Up</b>
 * runs fast and rises once at half health, <b>Rose-Touched</b> heals itself by what it deals. None appear on Peaceful.
 */
public final class InfernalChampionSystem {
    public static final int RAM = 0, COO = 1, STALKER = 2;
    static final String[] NAMES = {"INFERNAL HIGHLAND RAM", "ULTRA ELDER COO", "ROSE-TOUCHED CAIRN STALKER"};
    static final String[] MODS = {"BULWARK REGEN", "SPRINT 1UP", "ROSE-TOUCHED", "ULTRA ARMORED"};
    static final float[] SCALE = {1.9f, 2.6f, 1.55f};
    static final int[] BASE_HP = {70, 120, 55};
    static final int[] BLOW = {5, 7, 4};
    static final String[] CAUSE = {"GORED BY THE INFERNAL HIGHLAND RAM", "TRAMPLED BY THE ULTRA ELDER COO", "TAKEN BY THE CAIRN STALKER"};

    public static final class Champion {
        public final String title;
        public final String modifier;
        public final int kind;
        public final float scale;
        public double x, y, z, vx, vz;
        public int hp, maxHp;
        public boolean usedOneUp = false;
        public float yaw, phase, attackCd = 1.2f;
        /** v0.1.211 the special move's clock, a charge's time left and heading, the stamp's rear, the red flash. */
        public float specialCd = 4f, chargeT = 0f, rear = 0f, hurtT = 0f, moving = 0f;
        public double cdx, cdz;
        /** Held still for a showcase portrait: it neither moves nor fights. */
        public boolean posed;

        public Champion(String title, String modifier, double x, double y, double z, int maxHp) {
            this.title = title; this.modifier = modifier; this.x = x; this.y = y; this.z = z;
            this.maxHp = maxHp; this.hp = maxHp;
            int k = Arrays.asList(NAMES).indexOf(title);
            this.kind = k < 0 ? STALKER : k;
            this.scale = SCALE[this.kind] * (armored() ? 1.12f : 1f);
        }
        public boolean armored() { return modifier.contains("ARMORED"); }
        /** Half the width and the height of what can be hit. */
        public double halfWidth() { return (kind == COO ? 0.42 : kind == RAM ? 0.36 : 0.3) * scale; }
        public double height() { return (kind == COO ? 1.3 : kind == RAM ? 1.15 : 2.0) * scale; }
        public double reach() { return 0.9 + halfWidth(); }
    }

    public static final List<Champion> CHAMPIONS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static float spawnCooldown = 18f, regenTimer = 0f;
    /** The last champion blow's cause of death, taken once by the damage code. */
    static String lastCause;

    public static void clear() { CHAMPIONS.clear(); }
    public static String takeCause() { String c = lastCause; lastCause = null; return c; }

    /** A champion of this title and modifier, with its health. */
    public static Champion make(int kind, int mod, double x, double y, double z) {
        int hp = BASE_HP[kind] + mod * 15 + (MODS[mod].contains("ARMORED") ? 40 : 0);
        return new Champion(NAMES[kind], MODS[mod], x, y, z, hp);
    }

    public static void spawnNear(InfiniteChunkWorld world, double px, double pz) {
        if (world == null || CHAMPIONS.size() >= 2) return;
        double sx = px + (RNG.nextBoolean() ? 1 : -1) * (14.0 + RNG.nextDouble() * 14.0);
        double sz = pz + (RNG.nextBoolean() ? 1 : -1) * (14.0 + RNG.nextDouble() * 14.0);
        int bx = (int) Math.floor(sx), bz = (int) Math.floor(sz);
        int surf = world.findSurfaceY(bx, bz);
        if (surf < 56 || surf > 112 || world.getBlock(bx, surf, bz) == 6) return;
        CHAMPIONS.add(make(RNG.nextInt(NAMES.length), RNG.nextInt(MODS.length), sx, surf + 1.0, sz));
    }

    static boolean open(InfiniteChunkWorld w, int x, int y, int z) { return w.getBlock(x, y, z) == 0 && w.getBlock(x, y + 1, z) == 0; }

    public static void tick(InfiniteChunkWorld world, double px, double py, double pz, float dt) {
        if (world == null) return;
        if (GameOptions.effectiveDifficulty() == 0) { CHAMPIONS.clear(); return; }   /* v0.1.204 fix: no champions on Peaceful */
        spawnCooldown -= dt;
        if (spawnCooldown <= 0f) {
            spawnCooldown = 55f;
            if (RNG.nextInt(2) == 0) spawnNear(world, px, pz);
        }
        regenTimer += dt;
        boolean doRegen = regenTimer >= 2.5f;
        if (doRegen) regenTimer = 0f;

        Iterator<Champion> it = CHAMPIONS.iterator();
        while (it.hasNext()) {
            Champion c = it.next();
            if (c.posed) continue;
            if (Math.hypot(c.x - px, c.z - pz) > 76.0) { it.remove(); continue; }
            if (doRegen && c.modifier.contains("REGEN") && c.hp < c.maxHp) c.hp = Math.min(c.maxHp, c.hp + 2);
            double dx = px - c.x, dz = pz - c.z, dist = Math.hypot(dx, dz);
            if (c.chargeT > 0f) {   /* the ram's charge runs straight, whatever you do */
                c.vx = c.cdx * 7.0; c.vz = c.cdz * 7.0;
            } else if (c.kind == STALKER && blink(world, c, px, pz, dist)) {
                c.vx = 0; c.vz = 0;
            } else if (dist < 18.0 && dist > c.reach() * 0.8) {
                c.yaw = HorizonEntityRenderer.steerGoalYaw(world, c.x, c.y, c.z, c.yaw, px, pz, true, false);
                double spd = (c.modifier.contains("SPRINT") ? 2.65 : 1.55) * (c.kind == COO ? 0.85 : 1.0);
                if (c.rear > 0f) spd = 0;
                c.vx = (dx / dist) * spd; c.vz = (dz / dist) * spd;
            } else {
                c.vx *= 0.85; c.vz *= 0.85;
            }
            strike(c, px, py, pz, dt);
            c.moving = (float) Math.min(1.0, Math.hypot(c.vx, c.vz) / 1.5);
            c.phase += dt * (c.chargeT > 0f ? 12.0f : 7.0f) / Math.max(1f, c.scale * 0.6f);
            double nx = c.x + c.vx * dt, nz = c.z + c.vz * dt;
            int bx = (int) Math.floor(nx), by = (int) Math.floor(c.y), bz = (int) Math.floor(nz);
            if (open(world, bx, by, bz)) { c.x = nx; c.z = nz; }
            else if (world.getBlock(bx, by + 2, bz) == 0 && c.chargeT <= 0f) { c.x = nx; c.z = nz; c.y += 1.0; }
            else c.chargeT = 0f;   /* a charge stops at a wall */
            if (world.getBlock((int) Math.floor(c.x), (int) Math.floor(c.y - 0.2), (int) Math.floor(c.z)) == 0 && c.y > 50) c.y -= 8.0 * dt;
        }
    }

    /**
     * The fighting, apart from moving: blows, the coo's stamp and the ram's charge. Damage goes to the player through
     * {@link MarshintinePassiveMobs#pendingPlayerDamage}; being thrown back, through {@link MarshintineGoats#pushX}.
     */
    static void strike(Champion c, double px, double py, double pz, float dt) {
        if (c.attackCd > 0f) c.attackCd -= dt;
        if (c.specialCd > 0f) c.specialCd -= dt;
        if (c.hurtT > 0f) c.hurtT -= dt;
        if (c.rear > 0f) {
            c.rear -= dt;
            if (c.rear <= 0f) stamp(c, px, py, pz);
        }
        double dx = px - c.x, dz = pz - c.z, dist = Math.hypot(dx, dz), dy = Math.abs(py - c.y);
        if (c.chargeT > 0f) {
            c.chargeT -= dt;
            if (dist < c.reach() + 0.4 && dy < c.height()) { hit(c, BLOW[RAM] + 2, 11.0, dx, dz, dist); c.chargeT = 0f; c.attackCd = 1.4f; }
            return;
        }
        if (dist < c.reach() && dy < c.height() && c.attackCd <= 0f) { c.attackCd = 1.5f; hit(c, BLOW[c.kind], 4.0, dx, dz, dist); return; }
        if (c.specialCd > 0f) return;
        if (c.kind == COO && dist < 7.0 && c.rear <= 0f) { c.rear = 0.7f; c.specialCd = 7f; }
        else if (c.kind == RAM && dist > 4.0 && dist < 14.0) {
            c.specialCd = 6f; c.chargeT = 1.4f; c.cdx = dx / dist; c.cdz = dz / dist;
            c.yaw = (float) Math.toDegrees(Math.atan2(c.cdx, -c.cdz));
        }
    }

    /** The coo comes down from its rear: everyone within 6 blocks is hurt (2 to 6) and thrown back. */
    static void stamp(Champion c, double px, double py, double pz) {
        double dx = px - c.x, dz = pz - c.z, dist = Math.hypot(dx, dz);
        SoundEngine.playMobCall(MarshintinePassiveMobs.ELDER_COO, 0.7);
        if (dist >= 6.0 || Math.abs(py - c.y) > 3.0) return;
        hit(c, Math.max(2, (int) Math.round(6 * (1 - dist / 7.0))), 9.0, dx, dz, dist);
    }

    static void hit(Champion c, int dmg, double throwBack, double dx, double dz, double dist) {
        MarshintinePassiveMobs.pendingPlayerDamage += dmg;
        lastCause = CAUSE[c.kind];
        double l = Math.max(0.01, dist);
        MarshintineGoats.pushX += dx / l * throwBack; MarshintineGoats.pushZ += dz / l * throwBack;
        if (c.modifier.contains("ROSE")) c.hp = Math.min(c.maxHp, c.hp + dmg);
    }

    /** The stalker steps to just behind you, every nine seconds, when you are 3 to 16 blocks off. */
    static boolean blink(InfiniteChunkWorld w, Champion c, double px, double pz, double dist) {
        if (c.specialCd > 0f || dist < 3.0 || dist > 16.0) return false;
        double tx = px + (px - c.x) / dist * 2.2, tz = pz + (pz - c.z) / dist * 2.2;
        int bx = (int) Math.floor(tx), bz = (int) Math.floor(tz), surf = w.findSurfaceY(bx, bz);
        if (surf < 0 || !open(w, bx, surf + 1, bz)) return false;
        c.x = tx; c.z = tz; c.y = surf + 1.0; c.specialCd = 9f; c.attackCd = 0.6f;
        c.yaw = (float) Math.toDegrees(Math.atan2(px - tx, -(pz - tz)));
        return true;
    }

    // ---- being hit ---------------------------------------------------------------------------------------------------------
    /** The champion the player looks at within reach, or null. */
    public static Champion aimed(double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        Champion best = null; double bestT = reach + 1.5;
        for (Champion c : CHAMPIONS) {
            double hw = c.halfWidth(), t = rayBox(ex, ey, ez, dx, dy, dz, c.x - hw, c.y, c.z - hw, c.x + hw, c.y + c.height(), c.z + hw);
            if (t >= 0 && t < Math.min(bestT, reach + hw)) { bestT = t; best = c; }
        }
        return best;
    }
    static double rayBox(double ox, double oy, double oz, double dx, double dy, double dz, double x0, double y0, double z0, double x1, double y1, double z1) {
        double tmin = 0, tmax = 1e9;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, lo = {x0, y0, z0}, hi = {x1, y1, z1};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) { if (o[i] < lo[i] || o[i] > hi[i]) return -1; continue; }
            double a = (lo[i] - o[i]) / d[i], b = (hi[i] - o[i]) / d[i];
            if (a > b) { double s = a; a = b; b = s; }
            tmin = Math.max(tmin, a); tmax = Math.min(tmax, b);
            if (tmin > tmax) return -1;
        }
        return tmin;
    }

    /** Deals a blow to a champion: true when it fell. Ultra Armored halves it; Sprint 1Up rises once at half health. */
    public static boolean wound(Champion c, float dmg) {
        if (c.armored()) dmg = Math.max(1f, dmg * 0.5f);
        c.hp -= Math.max(1, Math.round(dmg));
        c.hurtT = 0.35f;
        if (c.hp > 0) return false;
        if (c.modifier.contains("1UP") && !c.usedOneUp) { c.usedOneUp = true; c.hp = c.maxHp / 2; return false; }
        return true;
    }

    /** What a fallen champion leaves: {id, count} pairs. */
    public static int[][] reward(Champion c) {
        int[][] base = switch (c.kind) {
            case COO -> new int[][]{{183, 6}, {MarshintineDrying.RAW_HIDE, 4}, {MarshintineGoats.GOAT_HORN, 2}};
            case RAM -> new int[][]{{182, 5}, {MarshintineGoats.GOAT_HORN, 3}, {215, 3}};
            default -> new int[][]{{215, 6}, {186, 4}};
        };
        int[][] out = Arrays.copyOf(base, base.length + 1);
        out[base.length] = new int[]{186, c.armored() ? 6 : 3};   /* rose crystal shards: the champion's own spark */
        return out;
    }

    /** A left click: true when it landed on a champion. */
    static boolean playerHit(MarshintineGameApp app, int held, double reach) {
        if (CHAMPIONS.isEmpty()) return false;
        double ey = app.py + app.eyeHeight(), yR = Math.toRadians(app.yaw), pR = Math.toRadians(app.pitch);
        double dx = Math.sin(yR) * Math.cos(pR), dy = -Math.sin(pR), dz = -Math.cos(yR) * Math.cos(pR);
        Champion c = aimed(app.px, ey, app.pz, dx, dy, dz, reach);
        if (c == null) return false;
        app.hungerState.addExhaustion(MarshintineHunger.EX_ATTACK);
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(held);
        float dmg = (d != null && d.isTool() ? Math.max(1f, d.attackDamage) : 1f) * MarshintineShrines.damageScale() + MarshintineBaubles.meleeBonus();
        if (d != null && d.isTool()) { if (MarshintineToolWear.wears(held)) MarshintineToolWear.useHit(app.selectedSlot, held); else ToolAttributeSystem.damageTool(app.selectedSlot, held); }
        boolean wasUp = c.usedOneUp;
        boolean fell = wound(c, dmg);
        SoundEngine.playBlock(c.armored() ? 25 : 1, false);   /* plate rings like stone; hide thuds like turf */
        if (c.usedOneUp && !wasUp) app.chat.addMessage(c.title + " RISES AGAIN!");
        if (fell) {
            CHAMPIONS.remove(c);
            for (int[] r : reward(c)) for (int i = 0; i < r[1]; i++) app.drops.add(new MarshintineGameApp.ItemDrop(r[0], c.x, c.y + 0.6, c.z));
            app.chat.addMessage(c.title + " HAS FALLEN");
            app.feat("champion_felled");
            if (c.kind == COO) app.feat("elder_felled");
        }
        return true;
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------------
    public static void render3D(int terrainTexId, float time) { render3D(terrainTexId, time, 1f); }
    public static void render3D(int terrainTexId, float time, float day) {
        for (Champion c : CHAMPIONS) {
            float hurt = c.hurtT > 0 ? Math.min(1f, c.hurtT / 0.35f) : 0f;
            if (c.kind == STALKER) {
                glPushMatrix(); glTranslated(c.x, c.y, c.z); glRotatef(180f - c.yaw, 0, 1, 0); glScalef(c.scale, c.scale, c.scale);
                HorizonEntityRenderer.renderCairnWraith(terrainTexId, c.phase, time);
                glPopMatrix();
            } else MarshintineChampionArt.draw(c, day, hurt);
        }
    }

    public static void renderBossBar(BetaMenuSystem ui, int w, double px, double pz) {
        Champion nearest = null;
        double best = 28.0;
        for (Champion c : CHAMPIONS) {
            double d = Math.hypot(c.x - px, c.z - pz);
            if (d < best) { best = d; nearest = c; }
        }
        if (nearest == null) return;
        int bx = w / 2 - 170, by = 14, bw = 340, bh = 12;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.10f, 0.07f, 0.14f);
        glBegin(GL_QUADS); glVertex2f(bx, by + 16); glVertex2f(bx + bw, by + 16); glVertex2f(bx + bw, by + 16 + bh); glVertex2f(bx, by + 16 + bh); glEnd();
        float pct = Math.max(0f, Math.min(1f, (float) nearest.hp / Math.max(1, nearest.maxHp)));
        glColor3f(0.96f, 0.45f, 0.71f);
        glBegin(GL_QUADS); glVertex2f(bx, by + 16); glVertex2f(bx + bw * pct, by + 16); glVertex2f(bx + bw * pct, by + 16 + bh); glVertex2f(bx, by + 16 + bh); glEnd();
        ui.drawText(bx, by, nearest.title + " [" + nearest.modifier + "]  " + Math.max(0, nearest.hp) + "/" + nearest.maxHp, 1.35f, 0.99f, 0.97f, 0.98f);
    }
}
