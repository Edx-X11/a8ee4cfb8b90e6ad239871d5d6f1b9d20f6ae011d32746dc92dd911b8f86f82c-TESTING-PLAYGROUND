package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class HorizonWildlifeSystem {
    public static final class Critter {
        public final boolean isTrout;
        public double x, y, z, vx, vz;
        public float yaw, phase;
        public Critter(boolean isTrout, double x, double y, double z) {
            this.isTrout = isTrout; this.x = x; this.y = y; this.z = z;
        }
    }

    public static final List<Critter> CRITTERS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static float spawnTimer = 0f;

    public static void clear() { CRITTERS.clear(); }

    private static boolean boxClear(InfiniteChunkWorld w, double x, double y, double z, double r) {
        for (double dx : new double[]{-r, r}) for (double dz : new double[]{-r, r}) {
            int bx = (int) Math.floor(x + dx), by = (int) Math.floor(y + 0.1), bz = (int) Math.floor(z + dz);
            byte f = w.getBlock(bx, by, bz), h = w.getBlock(bx, by + 1, bz);
            if ((f != 0 && f != 9 && f != 23) || (h != 0 && h != 9 && h != 23)) return false;
        }
        return true;
    }

    public static void tick(InfiniteChunkWorld world, double px, double py, double pz, float dt) {
        if (world == null) return;
        spawnTimer += dt;
        if (spawnTimer >= 2.2f && CRITTERS.size() < 16) {
            spawnTimer = 0f;
            double sx = px + (RNG.nextDouble() - 0.5) * 44.0, sz = pz + (RNG.nextDouble() - 0.5) * 44.0;
            int bx = (int) Math.floor(sx), bz = (int) Math.floor(sz);
            int surf = world.findSurfaceY(bx, bz);
            if (world.getBlock(bx, surf, bz) == 6 && surf > 46) {
                Critter t = new Critter(true, sx, surf - 0.45, sz); t.yaw = RNG.nextFloat() * 360f; CRITTERS.add(t);
            }
            // Land animals (Baa / Coo) are handled by MarshintinePassiveMobs; only loch trout spawn here.
        }

        Iterator<Critter> it = CRITTERS.iterator();
        while (it.hasNext()) {
            Critter c = it.next();
            if (Math.hypot(c.x - px, c.z - pz) > 72.0) { it.remove(); continue; }
            if (RNG.nextInt(90) == 0) c.yaw += (RNG.nextFloat() - 0.5f) * 85f;
            c.yaw = HorizonEntityRenderer.steerGoalYaw(world, c.x, c.y, c.z, c.yaw, 0, 0, false, c.isTrout); double rad = Math.toRadians(c.yaw), spd = c.isTrout ? 1.35 : 0.90;
            c.vx = Math.sin(rad) * spd; c.vz = -Math.cos(rad) * spd;
            c.phase += dt * (c.isTrout ? 8.5f : 5.0f);

            double nx = c.x + c.vx * dt, nz = c.z + c.vz * dt;
            if (c.isTrout) {
                if (world.getBlock((int) Math.floor(nx), (int) Math.floor(c.y), (int) Math.floor(nz)) == 6) { c.x = nx; c.z = nz; }
                else c.yaw += 135f;
            } else {
                byte ground = world.getBlock((int) Math.floor(nx), (int) Math.floor(c.y - 0.2), (int) Math.floor(nz));
                if (boxClear(world, nx, c.y, nz, 0.44) && ground != 0 && ground != 6 && ground != 42) {
                    c.x = nx; c.z = nz;
                } else if (boxClear(world, nx, c.y + 1.0, nz, 0.44) && world.getBlock((int) Math.floor(nx), (int) Math.floor(c.y), (int) Math.floor(nz)) != 0) {
                    c.x = nx; c.z = nz; c.y += 1.0;
                } else {
                    c.yaw += 125f;
                }
                if (world.getBlock((int) Math.floor(c.x), (int) Math.floor(c.y - 0.15), (int) Math.floor(c.z)) == 0 && c.y > 50) c.y -= 7.0 * dt;
            }
        }
    }

    public static void render(InfiniteChunkWorld world, int terrainTexId) {
        for (Critter c : CRITTERS) if (!c.isTrout) HorizonShadowRenderer.drawContactShadow(world, c.x, c.y, c.z, 0.50f);
        for (Critter c : CRITTERS) { glPushMatrix(); glTranslated(c.x, c.y, c.z); glRotatef(180f - c.yaw, 0, 1, 0); if (c.isTrout) HorizonEntityRenderer.renderLochTrout(terrainTexId, c.phase); else HorizonEntityRenderer.renderHighlandCoo(terrainTexId, c.phase, OptifineVisualEngine.getEntityCoatTint(c.hashCode(), true)); glPopMatrix(); }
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

    public static class ExtendedFauna {
        public final String kind; // "CHICKEN", "SLIME", "SQUID", "FISH"
        public float x, y, z;
        public float vx, vy, vz;
        public float yaw;
        public float animPhase;
        public float squash; // Slime squash/stretch factor
        public int slimeSize = 2; // 1 = small, 2 = medium
        public int jumpCooldown = 0;
        public float hp = 6.0f;
        public float hurtTimer = 0f;

        public ExtendedFauna(String kind, float x, float y, float z, int slimeSize) {
            this.kind = kind;
            this.x = x; this.y = y; this.z = z;
            this.slimeSize = slimeSize;
            this.yaw = (float) (Math.random() * 360.0);
        }
    }

    public static final java.util.List<ExtendedFauna> EXTENDED_FAUNA = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void clearExtendedFauna() {
        EXTENDED_FAUNA.clear();
    }

    public static void tickExtendedFauna(float dt, float playerX, float playerY, float playerZ, int heldItemId) {
        // Maintain ambient population around player (max 24 extended fauna)
        if (EXTENDED_FAUNA.size() < 24 && Math.random() < 0.08) {
            double ang = Math.random() * Math.PI * 2.0;
            double dist = 10.0 + Math.random() * 22.0;
            float sx = playerX + (float) (Math.cos(ang) * dist);
            float sz = playerZ + (float) (Math.sin(ang) * dist);
            int roll = (int) (Math.random() * 4);
            String kind = (roll == 0) ? "CHICKEN" : (roll == 1 ? "SLIME" : (roll == 2 ? "SQUID" : "FISH"));
            float sy = (kind.equals("SQUID") || kind.equals("FISH")) ? 56.0f : Math.max(64.0f, playerY + 1.0f);
            EXTENDED_FAUNA.add(new ExtendedFauna(kind, sx, sy, sz, 1 + (int) (Math.random() * 2)));
        }

        java.util.Iterator<ExtendedFauna> it = EXTENDED_FAUNA.iterator();
        while (it.hasNext()) {
            ExtendedFauna f = it.next();
            float dxP = playerX - f.x;
            float dzP = playerZ - f.z;
            float distSq = dxP * dxP + dzP * dzP;
            if (distSq > 64f * 64f) {
                EXTENDED_FAUNA.remove(f);
                continue;
            }

            f.animPhase += dt * (f.kind.equals("FISH") ? 9.5f : 5.5f);

            switch (f.kind) {
                case "CHICKEN": {
                    // Attracted to Roseberries (102) or Apple (24), otherwise wanders & flaps gently when falling
                    boolean attracted = (heldItemId == 102 || heldItemId == 24) && distSq < 14f * 14f;
                    if (attracted) {
                        f.yaw = (float) Math.toDegrees(Math.atan2(-dxP, dzP));
                        float rad = (float) Math.toRadians(f.yaw);
                        f.vx = (float) -Math.sin(rad) * 2.1f;
                        f.vz = (float) Math.cos(rad) * 2.1f;
                    } else if (Math.random() < 0.03) {
                        f.yaw += (float) ((Math.random() - 0.5) * 90.0);
                        float rad = (float) Math.toRadians(f.yaw);
                        f.vx = (float) -Math.sin(rad) * 1.2f;
                        f.vz = (float) Math.cos(rad) * 1.2f;
                    }
                    // Wing-flap glide damping (slow fall like a chicken)
                    f.vy = Math.max(-1.6f, f.vy - 9.8f * dt * 0.35f);
                    break;
                }
                case "SLIME": {
                    // Rhythmic hop-squash AI toward player within 16 blocks
                    if (f.jumpCooldown > 0) {
                        f.jumpCooldown--;
                        f.vx *= 0.82f;
                        f.vz *= 0.82f;
                        f.squash = Math.max(0.75f, f.squash - dt * 1.5f);
                    } else {
                        f.yaw = (distSq < 16f * 16f)
                            ? (float) Math.toDegrees(Math.atan2(-dxP, dzP))
                            : f.yaw + (float) ((Math.random() - 0.5) * 60.0);
                        float rad = (float) Math.toRadians(f.yaw);
                        float hopSpeed = 2.2f + f.slimeSize * 0.6f;
                        f.vx = (float) -Math.sin(rad) * hopSpeed;
                        f.vz = (float) Math.cos(rad) * hopSpeed;
                        f.vy = 4.2f;
                        f.squash = 1.32f;
                        f.jumpCooldown = 28 + (int) (Math.random() * 18);
                    }
                    f.vy -= 14.0f * dt;
                    break;
                }
                case "SQUID": {
                    // Jet-propulsion pulse every cycle in loch water
                    float pulse = (float) Math.max(0.15, Math.sin(f.animPhase * 0.6f));
                    if (Math.random() < 0.025) f.yaw += (float) ((Math.random() - 0.5) * 70.0);
                    float rad = (float) Math.toRadians(f.yaw);
                    f.vx = (float) -Math.sin(rad) * (1.8f * pulse);
                    f.vz = (float) Math.cos(rad) * (1.8f * pulse);
                    f.vy = (float) Math.cos(f.animPhase * 0.4f) * 0.45f;
                    break;
                }
                case "FISH": {
                    // Schooling Loch Trout steering + rapid tail swish
                    if (Math.random() < 0.04) f.yaw += (float) ((Math.random() - 0.5) * 55.0);
                    float rad = (float) Math.toRadians(f.yaw);
                    f.vx = (float) -Math.sin(rad) * 2.6f;
                    f.vz = (float) Math.cos(rad) * 2.6f;
                    f.vy = (float) Math.sin(f.animPhase * 0.5f) * 0.25f;
                    break;
                }
            }

            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.z += f.vz * dt;

            // Keep aquatic mobs submerged around loch level (Y ~ 53..59) and land mobs above ground floor
            if (f.kind.equals("SQUID") || f.kind.equals("FISH")) {
                if (f.y > 59.2f) { f.y = 59.2f; f.vy = -0.3f; }
                if (f.y < 51.0f) { f.y = 51.0f; f.vy = 0.3f; }
            } else {
                float floorY = Math.max(62.0f, playerY - 2.0f);
                if (f.y < floorY) { f.y = floorY; f.vy = 0f; }
            }
        }
    }

    // Returns int[]{droppedItemId, droppedCount} if a creature was slain, or null if only damaged/missed
    public static int[] tryAttackExtendedFauna(double px, double py, double pz, float yawDeg, float pitchDeg, float reach, float damage) {
        double yawRad = Math.toRadians(yawDeg);
        double pitchRad = Math.toRadians(pitchDeg);
        double dx = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dy = -Math.sin(pitchRad);
        double dz = Math.cos(yawRad) * Math.cos(pitchRad);

        ExtendedFauna best = null;
        double bestDist = reach;

        for (ExtendedFauna f : EXTENDED_FAUNA) {
            double toX = f.x - px;
            double toY = (f.y + 0.35) - (py + 1.55);
            double toZ = f.z - pz;
            double proj = toX * dx + toY * dy + toZ * dz;
            if (proj < 0.2 || proj > bestDist) continue;

            double perpSq = (toX * toX + toY * toY + toZ * toZ) - proj * proj;
            double hitRadius = f.kind.equals("SLIME") ? (0.45 * f.slimeSize) : 0.65;
            if (perpSq <= hitRadius * hitRadius) {
                best = f;
                bestDist = proj;
            }
        }

        if (best == null) return null;

        best.hp -= damage;
        best.hurtTimer = 0.25f;
        best.vx += (float) (dx * 4.5);
        best.vy = 3.2f;
        best.vz += (float) (dz * 4.5);

        if (best.hp <= 0f) {
            EXTENDED_FAUNA.remove(best);
            if ("SLIME".equals(best.kind) && best.slimeSize > 1) {
                // Split medium Peat Slime into 2 small Slimes
                EXTENDED_FAUNA.add(new ExtendedFauna("SLIME", best.x - 0.4f, best.y + 0.2f, best.z, 1));
                EXTENDED_FAUNA.add(new ExtendedFauna("SLIME", best.x + 0.4f, best.y + 0.2f, best.z, 1));
                return new int[]{94, 1}; // Lush Cave Moss clump
            }
            switch (best.kind) {
                case "CHICKEN": return new int[]{47, 1}; // Golden Highland Roast
                case "SLIME":   return new int[]{102, 2}; // Sweet Roseberries
                case "SQUID":   return new int[]{86, 1}; // Highland Amethyst ink-shard
                case "FISH":    return new int[]{46, 1}; // Fresh Loch Trout
                default:        return new int[]{12, 1};
            }
        }
        return new int[]{0, 0}; // Hit landed, creature still alive
    }
}