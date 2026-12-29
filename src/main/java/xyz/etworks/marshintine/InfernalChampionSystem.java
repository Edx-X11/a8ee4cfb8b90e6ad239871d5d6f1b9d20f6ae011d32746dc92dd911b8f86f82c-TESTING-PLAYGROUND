package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class InfernalChampionSystem {
    public static final class Champion {
        public final String title;
        public final String modifier;
        public double x, y, z, vx, vz;
        public int hp, maxHp;
        public boolean usedOneUp = false;
        public float yaw, phase, attackCd = 1.2f;

        public Champion(String title, String modifier, double x, double y, double z, int maxHp) {
            this.title = title; this.modifier = modifier; this.x = x; this.y = y; this.z = z;
            this.maxHp = maxHp; this.hp = maxHp;
        }
    }

    public static final List<Champion> CHAMPIONS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static float spawnCooldown = 18f, regenTimer = 0f;

    public static void clear() { CHAMPIONS.clear(); }

    public static void spawnNear(InfiniteChunkWorld world, double px, double pz) {
        if (world == null || CHAMPIONS.size() >= 2) return;
        double sx = px + (RNG.nextBoolean() ? 1 : -1) * (14.0 + RNG.nextDouble() * 14.0);
        double sz = pz + (RNG.nextBoolean() ? 1 : -1) * (14.0 + RNG.nextDouble() * 14.0);
        int bx = (int) Math.floor(sx), bz = (int) Math.floor(sz);
        int surf = world.findSurfaceY(bx, bz);
        if (surf < 56 || surf > 112 || world.getBlock(bx, surf, bz) == 6) return;
        String[] names = {"INFERNAL HIGHLAND RAM", "ULTRA ELDER COO", "ROSE-TOUCHED CAIRN STALKER"};
        String[] mods = {"BULWARK REGEN", "SPRINT 1UP", "ROSE-TOUCHED", "ULTRA ARMORED"};
        int idx = RNG.nextInt(names.length);
        int mIdx = RNG.nextInt(mods.length);
        CHAMPIONS.add(new Champion(names[idx], mods[mIdx], sx, surf + 1.0, sz, 45 + mIdx * 15));
    }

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
            if (Math.hypot(c.x - px, c.z - pz) > 76.0) { it.remove(); continue; }
            if (doRegen && c.modifier.contains("REGEN") && c.hp < c.maxHp) c.hp = Math.min(c.maxHp, c.hp + 2);
            double dx = px - c.x, dz = pz - c.z, dist = Math.hypot(dx, dz);
            if (dist < 18.0 && dist > 1.2) {
                c.yaw = HorizonEntityRenderer.steerGoalYaw(world, c.x, c.y, c.z, c.yaw, px, pz, true, false);
                double spd = c.modifier.contains("SPRINT") ? 2.65 : 1.55;
                c.vx = (dx / dist) * spd; c.vz = (dz / dist) * spd;
            } else {
                c.vx *= 0.85; c.vz *= 0.85;
            }
            c.phase += dt * 7.0f; if (c.attackCd > 0f) c.attackCd -= dt;
            double nx = c.x + c.vx * dt, nz = c.z + c.vz * dt;
            int bx = (int) Math.floor(nx), by = (int) Math.floor(c.y), bz = (int) Math.floor(nz);
            if (world.getBlock(bx, by, bz) == 0 && world.getBlock(bx, by + 1, bz) == 0) { c.x = nx; c.z = nz; }
            else if (world.getBlock(bx, by + 2, bz) == 0) { c.x = nx; c.z = nz; c.y += 1.0; }
            if (world.getBlock((int) Math.floor(c.x), (int) Math.floor(c.y - 0.2), (int) Math.floor(c.z)) == 0 && c.y > 50) c.y -= 8.0 * dt;
        }
    }

    public static void render3D(int terrainTexId, float time) {
        for (Champion c : CHAMPIONS) { glPushMatrix(); glTranslated(c.x, c.y, c.z); glRotatef(180f - c.yaw, 0, 1, 0); HorizonEntityRenderer.renderCairnWraith(terrainTexId, c.phase, time); glPopMatrix(); }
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
        ui.drawText(bx, by, nearest.title + " [" + nearest.modifier + "]", 1.35f, 0.99f, 0.97f, 0.98f);
    }

    private static void drawBox(float x0, float y0, float z0, float x1, float y1, float z1) {
        glBegin(GL_QUADS);
        glVertex3f(x0,y1,z0); glVertex3f(x0,y1,z1); glVertex3f(x1,y1,z1); glVertex3f(x1,y1,z0);
        glVertex3f(x0,y0,z1); glVertex3f(x0,y0,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y0,z1);
        glVertex3f(x0,y0,z1); glVertex3f(x1,y0,z1); glVertex3f(x1,y1,z1); glVertex3f(x0,y1,z1);
        glVertex3f(x1,y0,z0); glVertex3f(x0,y0,z0); glVertex3f(x0,y1,z0); glVertex3f(x1,y1,z0);
        glVertex3f(x1,y0,z1); glVertex3f(x1,y0,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y1,z1);
        glVertex3f(x0,y0,z0); glVertex3f(x0,y0,z1); glVertex3f(x0,y1,z1); glVertex3f(x0,y1,z0);
        glEnd();
    }
}