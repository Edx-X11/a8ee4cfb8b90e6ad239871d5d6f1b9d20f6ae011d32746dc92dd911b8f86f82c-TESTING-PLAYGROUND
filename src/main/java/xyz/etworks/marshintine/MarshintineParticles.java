package xyz.etworks.marshintine;

import java.nio.FloatBuffer;
import java.util.Locale;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.17 particle engine: one pooled, batched system for every small effect in the world.
 *
 * <ul>
 *   <li><b>Pool</b>: a fixed set of slots kept as parallel arrays (no objects, no garbage). Spawning takes the next free
 *       slot; a dead particle is swapped with the last live one, so updating and drawing touch only live slots. When the
 *       pool is full the oldest live particle gives up its slot.</li>
 *   <li><b>Batching</b>: every live particle becomes one camera-facing quad in a single reused vertex buffer, drawn with
 *       two draw calls per frame (soft blended, then glowing additive).</li>
 *   <li><b>Particles setting</b>: All spawns everything, Decreased about half, Minimal about a sixth (the same
 *       thinning for every emitter and for scripts).</li>
 *   <li><b>Kinds</b>: runes over enchanting altars, wisps around Misty Veil portals, sparkles on crystal clusters,
 *       embers and smoke from campfires and kilns, sparks from torches, debris when a block breaks, splashes, bubbles,
 *       rain splashes and snowflakes, and a plain kind for scripts. Each has its own gravity, drag, glow, growth and
 *       fade.</li>
 *   <li><b>Scripts</b>: {@code game.particles.spawn(type, x, y, z, vx, vy, vz, color, scale, lifetime)}.</li>
 * </ul>
 * Everything except {@link #render} is plain arithmetic, so it is tested without a window.
 */
public final class MarshintineParticles {
    /** A particle kind: gravity (blocks/s^2, + is down), drag per second, glow (additive), growth over life, default life and size. */
    public enum Kind {
        RUNE(-0.35f, 0.6f, true, -0.3f, 2.2f, 0.10f, 0xB98CFF),
        WISP(-0.15f, 0.9f, true, 0.2f, 2.8f, 0.12f, 0xE8F0FF),
        SPARKLE(0f, 2.0f, true, -0.6f, 0.9f, 0.06f, 0xFFC8EE),
        EMBER(-0.9f, 0.8f, true, -0.7f, 1.4f, 0.05f, 0xFF9A3C),
        SMOKE(-0.6f, 1.2f, false, 1.6f, 3.0f, 0.16f, 0x77726F),
        SPARK(3.5f, 0.4f, true, -0.8f, 0.6f, 0.035f, 0xFFE29A),
        DEBRIS(14f, 0.3f, false, -0.2f, 0.9f, 0.07f, 0x8A7A68),
        SPLASH(16f, 0.2f, false, -0.4f, 0.7f, 0.06f, 0xBFE6FF),
        BUBBLE(-2.2f, 1.5f, false, 0.1f, 1.6f, 0.05f, 0xD8F4FF),
        RAIN(9f, 0.1f, false, -0.5f, 0.35f, 0.04f, 0xA9C8E8),
        SNOW(0.9f, 1.4f, false, 0f, 4.0f, 0.05f, 0xF4F8FF),
        GENERIC(0f, 0.5f, false, 0f, 1.5f, 0.10f, 0xFFFFFF);

        public final float gravity, drag, growth, life, size; public final boolean glow; public final int rgb;
        Kind(float gravity, float drag, boolean glow, float growth, float life, float size, int rgb) {
            this.gravity = gravity; this.drag = drag; this.glow = glow; this.growth = growth; this.life = life; this.size = size; this.rgb = rgb;
        }

        /** A kind by name for scripts ("ember", "veil_wisp", "rune" ...); unknown names are GENERIC. */
        public static Kind named(String s) {
            if (s == null) return GENERIC;
            String n = s.trim().toUpperCase(Locale.ROOT).replace('-', '_');
            int c = n.indexOf(':'); if (c >= 0) n = n.substring(c + 1);
            switch (n) { case "VEIL_WISP", "PORTAL" -> { return WISP; } case "RUNE_GLYPH", "GLYPH", "ENCHANT" -> { return RUNE; } case "CRYSTAL", "GEODE", "CRYSTAL_SPARKLE" -> { return SPARKLE; }
                case "TORCH_SPARK" -> { return SPARK; } case "BLOCK", "BREAK" -> { return DEBRIS; } case "DRIP", "RAIN_SPLASH" -> { return RAIN; } case "SNOWFLAKE" -> { return SNOW; } default -> { } }
            for (Kind k : values()) if (k.name().equals(n)) return k;
            return GENERIC;
        }
    }

    /** Asks whether a block cell is solid (for landing); the game passes a loaded-only lookup, never terrain generation. */
    public interface Solid { boolean solid(int x, int y, int z); }

    public final int capacity;
    final float[] x, y, z, vx, vy, vz, age, life, size, r, g, b, a;
    final byte[] kind;
    int live;
    /** Spawned since the pool was made, dropped by the Particles setting, and oldest particles replaced when full. */
    public long spawned, thinned, recycled;
    private double thinAcc;
    private FloatBuffer verts;
    private int quadsLastFrame;

    public MarshintineParticles(int capacity) {
        this.capacity = capacity;
        x = new float[capacity]; y = new float[capacity]; z = new float[capacity];
        vx = new float[capacity]; vy = new float[capacity]; vz = new float[capacity];
        age = new float[capacity]; life = new float[capacity]; size = new float[capacity];
        r = new float[capacity]; g = new float[capacity]; b = new float[capacity]; a = new float[capacity];
        kind = new byte[capacity];
    }

    /** The game's pool. */
    public static final MarshintineParticles WORLD = new MarshintineParticles(6144);

    public int live() { return live; }

    /** The share of spawns kept for the Particles setting (0 all, 1 decreased, 2 minimal). */
    public static double share(int setting) { return setting == 1 ? 0.5 : setting == 2 ? 1.0 / 6.0 : 1.0; }

    /**
     * Spawns one particle (rgb as 0xRRGGBB, or -1 for the kind's colour; scale and lifetime &lt;= 0 use the kind's).
     * Returns its slot, or -1 when the Particles setting thinned it out. Deterministic: the same calls give the same pool.
     */
    public int spawn(Kind k, double px, double py, double pz, double svx, double svy, double svz, int rgb, float scale, float lifetime) {
        if (!Double.isFinite(px) || !Double.isFinite(py) || !Double.isFinite(pz) || !Double.isFinite(svx) || !Double.isFinite(svy) || !Double.isFinite(svz) || !Float.isFinite(scale) || !Float.isFinite(lifetime)) return -1;
        svx = Math.max(-64, Math.min(64, svx)); svy = Math.max(-64, Math.min(64, svy)); svz = Math.max(-64, Math.min(64, svz));
        double keep = share(GameOptions.particles);
        if (keep < 1.0) {
            thinAcc += keep;
            if (thinAcc < 1.0) { thinned++; return -1; }
            thinAcc -= 1.0;
        }
        int i;
        if (live < capacity) i = live++;
        else { i = oldest(); recycled++; }
        int c = rgb < 0 ? k.rgb : rgb & 0xFFFFFF;
        x[i] = (float) px; y[i] = (float) py; z[i] = (float) pz; vx[i] = (float) svx; vy[i] = (float) svy; vz[i] = (float) svz;
        age[i] = 0f; life[i] = lifetime > 0 ? Math.min(lifetime, 60f) : k.life; size[i] = (scale > 0 ? Math.min(scale, 8f) : 1f) * k.size;
        r[i] = ((c >> 16) & 0xFF) / 255f; g[i] = ((c >> 8) & 0xFF) / 255f; b[i] = (c & 0xFF) / 255f; a[i] = 1f;
        kind[i] = (byte) k.ordinal();
        spawned++;
        return i;
    }

    public int spawn(Kind k, double px, double py, double pz, double svx, double svy, double svz) { return spawn(k, px, py, pz, svx, svy, svz, -1, 0f, 0f); }

    int oldest() {
        int best = 0; float most = -1f;
        for (int i = 0; i < live; i++) { float f = age[i] / life[i]; if (f > most) { most = f; best = i; } }
        return best;
    }

    /** Moves everything on by dt seconds; dead particles leave the pool. solid may be null (no landing). */
    public void update(float dt, Solid solid) {
        if (dt <= 0f) return;
        Kind[] kinds = Kind.values();
        for (int i = 0; i < live; ) {
            age[i] += dt;
            if (age[i] >= life[i]) { kill(i); continue; }
            Kind k = kinds[kind[i]];
            vy[i] -= k.gravity * dt;
            float d = Math.max(0f, 1f - k.drag * dt);
            vx[i] *= d; vy[i] *= d; vz[i] *= d;
            float nx = x[i] + vx[i] * dt, ny = y[i] + vy[i] * dt, nz = z[i] + vz[i] * dt;
            if (solid != null && vy[i] < 0 && k.gravity > 0 && solid.solid((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz))) {
                ny = (float) Math.floor(ny) + 1.001f;                     // land on top of the block
                vy[i] = 0f; vx[i] *= 0.5f; vz[i] *= 0.5f;
                if (k == Kind.RAIN || k == Kind.SPLASH) life[i] = Math.min(life[i], age[i] + 0.12f);
            }
            x[i] = nx; y[i] = ny; z[i] = nz;
            i++;
        }
    }

    void kill(int i) {
        int last = --live;
        if (i != last) {
            x[i] = x[last]; y[i] = y[last]; z[i] = z[last]; vx[i] = vx[last]; vy[i] = vy[last]; vz[i] = vz[last];
            age[i] = age[last]; life[i] = life[last]; size[i] = size[last]; r[i] = r[last]; g[i] = g[last]; b[i] = b[last]; a[i] = a[last]; kind[i] = kind[last];
        }
    }

    public void clear() { live = 0; }

    /** Alpha of slot i now: fades in quickly and out over the last third (pure, for tests). */
    float alpha(int i) {
        float t = age[i] / life[i];
        float in = Math.min(1f, t * 8f), out = t > 0.66f ? (1f - t) / 0.34f : 1f;
        return Math.max(0f, Math.min(1f, in * out)) * a[i];
    }

    /**
     * Writes the quads of one blend pass (glow or not) into dst as x,y,z,r,g,b,a per vertex, facing the camera
     * (right and up vectors). Returns the number of quads. Pure (no GL), so tests can call it.
     */
    public int fill(FloatBuffer dst, boolean glowPass, float rx, float ry, float rz, float ux, float uy, float uz) {
        Kind[] kinds = Kind.values();
        int quads = 0;
        for (int i = 0; i < live; i++) {
            Kind k = kinds[kind[i]];
            if (k.glow != glowPass) continue;
            if (dst.remaining() < 28) break;
            float t = age[i] / life[i];
            float s = Math.max(0.005f, size[i] * (1f + k.growth * t));
            float al = alpha(i);
            float sx = rx * s, sy = ry * s, sz = rz * s, tx = ux * s, ty = uy * s, tz = uz * s;
            if (k == Kind.RAIN) { tx *= 2.2f; ty *= 2.2f; tz *= 2.2f; }   // streaks
            put(dst, x[i] - sx - tx, y[i] - sy - ty, z[i] - sz - tz, i, al);
            put(dst, x[i] + sx - tx, y[i] + sy - ty, z[i] + sz - tz, i, al);
            put(dst, x[i] + sx + tx, y[i] + sy + ty, z[i] + sz + tz, i, al);
            put(dst, x[i] - sx + tx, y[i] - sy + ty, z[i] - sz + tz, i, al);
            quads++;
        }
        return quads;
    }

    private void put(FloatBuffer d, float px, float py, float pz, int i, float al) { d.put(px).put(py).put(pz).put(r[i]).put(g[i]).put(b[i]).put(al); }

    public int quadsLastFrame() { return quadsLastFrame; }

    /** Draws every live particle: two batched draw calls (soft, then glowing). Call with the world camera set up. */
    public void render(float yawDeg, float pitchDeg) {
        if (live == 0) { quadsLastFrame = 0; return; }
        double yR = Math.toRadians(yawDeg), pR = Math.toRadians(pitchDeg);
        float rx = (float) Math.cos(yR), ry = 0f, rz = (float) Math.sin(yR);                          // camera right
        float fx = (float) (Math.sin(yR) * Math.cos(pR)), fy = (float) -Math.sin(pR), fz = (float) (-Math.cos(yR) * Math.cos(pR));
        float ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;                 // camera up = right x forward
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz); if (ul > 1e-4f) { ux /= ul; uy /= ul; uz /= ul; } else { ux = 0; uy = 1; uz = 0; }
        if (uy < 0) { ux = -ux; uy = -uy; uz = -uz; }
        if (verts == null) verts = org.lwjgl.BufferUtils.createFloatBuffer(capacity * 28);
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT);
        glPushClientAttrib(GL_CLIENT_VERTEX_ARRAY_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE); glEnable(GL_BLEND); glDepthMask(false);
        glEnableClientState(GL_VERTEX_ARRAY); glEnableClientState(GL_COLOR_ARRAY);
        int total = 0;
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            verts.clear();
            int q = fill(verts, glow, rx, ry, rz, ux, uy, uz);
            if (q == 0) continue;
            verts.flip();
            glBlendFunc(GL_SRC_ALPHA, glow ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA);
            verts.position(0); glVertexPointer(3, GL_FLOAT, 28, verts);
            verts.position(3); glColorPointer(4, GL_FLOAT, 28, verts);
            verts.position(0);
            glDrawArrays(GL_QUADS, 0, q * 4);
            total += q;
        }
        glPopClientAttrib();
        glDepthMask(true);
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
        quadsLastFrame = total;
    }

    // ------------------------------------------------------------------------------------------
    // Effects (what the world calls)
    // ------------------------------------------------------------------------------------------

    /** A deterministic little hash in [0,1) for jitter that doesn't need a Random. */
    static float jit(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L; h ^= h >>> 32; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    long effectSeed = 1;

    /** Debris when a block breaks: a burst in the block's colour. */
    public void blockBreak(int bx, int by, int bz, int rgb) {
        for (int n = 0; n < 18; n++) {
            float jx = jit(effectSeed++), jy = jit(effectSeed++), jz = jit(effectSeed++);
            int c = shade(rgb, 0.75f + 0.4f * jit(effectSeed++));
            spawn(Kind.DEBRIS, bx + 0.15 + jx * 0.7, by + 0.15 + jy * 0.7, bz + 0.15 + jz * 0.7, (jx - 0.5) * 3.0, 1.5 + jy * 2.5, (jz - 0.5) * 3.0, c, 0.7f + jit(effectSeed++), 0.6f + 0.6f * jy);
        }
    }

    /** A splash where something enters water. */
    public void splash(double px, double py, double pz, int count) {
        for (int n = 0; n < count; n++) {
            double ang = jit(effectSeed++) * Math.PI * 2, sp = 1.2 + jit(effectSeed++) * 2.2;
            spawn(Kind.SPLASH, px, py, pz, Math.cos(ang) * sp, 2.5 + jit(effectSeed++) * 3.0, Math.sin(ang) * sp);
        }
    }

    /** Emitters ticked by the world: called with how many seconds passed for each nearby source. */
    public void campfire(int fx, int fy, int fz, float dt) {
        if (jit(effectSeed++) < dt * 5f) spawn(Kind.EMBER, fx + 0.3 + jit(effectSeed++) * 0.4, fy + 0.5, fz + 0.3 + jit(effectSeed++) * 0.4, (jit(effectSeed++) - 0.5) * 0.6, 1.2 + jit(effectSeed++), (jit(effectSeed++) - 0.5) * 0.6);
        if (jit(effectSeed++) < dt * 3f) spawn(Kind.SMOKE, fx + 0.4 + jit(effectSeed++) * 0.2, fy + 0.7, fz + 0.4 + jit(effectSeed++) * 0.2, (jit(effectSeed++) - 0.5) * 0.3, 0.8, (jit(effectSeed++) - 0.5) * 0.3);
    }

    /** v0.1.73: steam curling off a hot spring (vent at kx, ky, kz; the water's surface two blocks up). */
    public void steam(int kx, int ky, int kz, float dt) {
        if (jit(effectSeed++) < dt * 4f) {
            double a = jit(effectSeed++) * Math.PI * 2, r = jit(effectSeed++) * 2.2;
            spawn(Kind.SMOKE, kx + 0.5 + Math.cos(a) * r, ky + 3.05, kz + 0.5 + Math.sin(a) * r, (jit(effectSeed++) - 0.5) * 0.2, 0.45 + jit(effectSeed++) * 0.3, (jit(effectSeed++) - 0.5) * 0.2, 0xE9EEF0, 1.1f, 2.6f);
        }
        if (jit(effectSeed++) < dt * 1.5f) spawn(Kind.BUBBLE, kx + 0.3 + jit(effectSeed++) * 0.4, ky + 1.1, kz + 0.3 + jit(effectSeed++) * 0.4, 0, 1.2, 0);
    }

    public void kiln(int kx, int ky, int kz, float dt) {
        if (jit(effectSeed++) < dt * 1.6f) spawn(Kind.EMBER, kx + 0.2 + jit(effectSeed++) * 0.6, ky + 1.02, kz + 0.2 + jit(effectSeed++) * 0.6, 0, 0.9, 0, 0xFF7A2A, 0.8f, 0f);
        if (jit(effectSeed++) < dt * 0.9f) spawn(Kind.SMOKE, kx + 0.5, ky + 1.05, kz + 0.5, 0, 0.6, 0, 0x5E5A58, 0.8f, 0f);
    }

    public void torch(int tx, int ty, int tz, float dt) {
        if (jit(effectSeed++) < dt * 0.8f) spawn(Kind.SPARK, tx + 0.5, ty + 0.78, tz + 0.5, (jit(effectSeed++) - 0.5) * 0.8, 1.1 + jit(effectSeed++) * 0.6, (jit(effectSeed++) - 0.5) * 0.8);
        if (jit(effectSeed++) < dt * 0.6f) spawn(Kind.SMOKE, tx + 0.5, ty + 0.85, tz + 0.5, 0, 0.35, 0, 0x6C6866, 0.45f, 1.4f);
    }

    /** Runes drifting up to an enchanting altar from the shelves around it. */
    public void altar(int ax, int ay, int az, float dt) {
        if (jit(effectSeed++) < dt * 2.5f) {
            double ang = jit(effectSeed++) * Math.PI * 2;
            double sx = ax + 0.5 + Math.cos(ang) * 1.8, sz = az + 0.5 + Math.sin(ang) * 1.8;
            spawn(Kind.RUNE, sx, ay + 1.2 + jit(effectSeed++) * 0.6, sz, (ax + 0.5 - sx) * 0.55, 0.15, (az + 0.5 - sz) * 0.55, jit(effectSeed++) < 0.5f ? 0xB98CFF : 0xF472B6, 0.9f, 2.0f);
        }
    }

    /** Wisps curling around a Misty Veil portal (alongX: the portal plane runs along X). */
    public void portal(int px, int py, int pz, boolean alongX, float dt) {
        if (jit(effectSeed++) < dt * 6f) {
            double across = (jit(effectSeed++) - 0.5) * 2.4, up = jit(effectSeed++) * 3.0;
            double sx = px + 0.5 + (alongX ? across : 0), sz = pz + 0.5 + (alongX ? 0 : across);
            double sw = (jit(effectSeed++) - 0.5) * 0.6;
            spawn(Kind.WISP, sx, py + 1 + up, sz, alongX ? 0 : sw, 0.25, alongX ? sw : 0);
        }
    }

    /**
     * v0.1.79: a void rift. A ragged vertical seam about four blocks tall, its edge zig-zagging with height,
     * pouring out violet and magenta motes that drift away from it and fall slowly.
     */
    public void rift(int rx, int ry, int rz, float dt, float age) {
        int n = (int) (dt * 70f) + (jit(effectSeed++) < (dt * 70f) % 1f ? 1 : 0);
        for (int i = 0; i < n; i++) {
            double up = jit(effectSeed++) * 4.2;
            double zig = Math.sin(up * 2.7 + age * 1.3) * 0.35 + Math.sin(up * 6.1) * 0.12;   // the seam's ragged line
            double width = 0.15 + Math.sin(up / 4.2 * Math.PI) * 0.45;                          // widest in the middle
            double across = (jit(effectSeed++) - 0.5) * width;
            double sx = rx + 0.5 + zig + across, sz = rz + 0.5 + (jit(effectSeed++) - 0.5) * 0.25;
            double out = (jit(effectSeed++) - 0.5) * 0.9;
            int rgb = jit(effectSeed++) < 0.7f ? 0xB070F0 : (jit(effectSeed++) < 0.6f ? 0xF070D0 : 0xF4E6FF);
            spawn(Kind.RUNE, sx, ry + 1.0 + up, sz, out * 0.4, -0.05, out, rgb, 0.8f + jit(effectSeed++) * 0.6f, 1.2f);
        }
    }

    /** Glints on a crystal cluster or budding block. */
    public void crystal(int cx, int cy, int cz, float dt, int rgb) {
        if (jit(effectSeed++) < dt * 0.7f) spawn(Kind.SPARKLE, cx + 0.15 + jit(effectSeed++) * 0.7, cy + 0.1 + jit(effectSeed++) * 0.8, cz + 0.15 + jit(effectSeed++) * 0.7, 0, 0.05, 0, rgb, 0.9f + jit(effectSeed++) * 0.6f, 0f);
    }

    /** Raindrops landing (splashes on the ground) or snowflakes drifting down around the player. */
    public void weather(double px, double py, double pz, boolean snow, float dt, int topYAt0) {
        int n = (int) Math.floor(dt * (snow ? 40 : 60) + jit(effectSeed++));
        for (int i = 0; i < n; i++) {
            double ox = (jit(effectSeed++) - 0.5) * 24, oz = (jit(effectSeed++) - 0.5) * 24;
            if (snow) spawn(Kind.SNOW, px + ox, py + 6 + jit(effectSeed++) * 6, pz + oz, (jit(effectSeed++) - 0.5) * 0.5, -1.1, (jit(effectSeed++) - 0.5) * 0.5);
            else spawn(Kind.RAIN, px + ox, py + 8 + jit(effectSeed++) * 4, pz + oz, 0, -12, 0);
        }
    }

    static int shade(int rgb, float f) {
        int rr = Math.min(255, (int) (((rgb >> 16) & 0xFF) * f)), gg = Math.min(255, (int) (((rgb >> 8) & 0xFF) * f)), bb = Math.min(255, (int) ((rgb & 0xFF) * f));
        return (rr << 16) | (gg << 8) | bb;
    }
}
