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
        GENERIC(0f, 0.5f, false, 0f, 1.5f, 0.10f, 0xFFFFFF),
        // v0.1.147: more built-in kinds (appended, so older ordinals stay put)
        LEAF(0.55f, 1.5f, false, 0f, 7.0f, 0.09f, 0x5FA048),
        FEATHER(0.25f, 2.0f, false, 0f, 4.5f, 0.10f, 0xF4F8FF),
        MOTE(0.25f, 0.8f, true, -0.4f, 2.4f, 0.06f, 0xC9B8FF),
        STEAM(-0.9f, 1.3f, false, 2.2f, 2.0f, 0.14f, 0xEDF1F4),
        GLINT(0f, 3.0f, true, -0.9f, 0.55f, 0.07f, 0xFFF2B0),
        COG(1.2f, 0.6f, false, 0f, 1.6f, 0.08f, 0xC9A04A),
        PETAL(0.40f, 1.6f, false, 0f, 5.0f, 0.07f, 0xFFC0DA),
        FLAME(-1.0f, 1.0f, true, -0.5f, 0.7f, 0.09f, 0xFF9A3C);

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

    // ---- v0.1.147 styles: every particle has one (built-in kinds first, then styles from data/marshintine_particles.rbis) ----
    /**
     * How a particle looks and moves: gravity (+ down), drag, glow (additive), growth over life, default life and size,
     * colour and the colour it fades to (-1 none), its sprite (and how many sprites after it to pick from), spin
     * (radians a second, either way), sway (side-to-side drift and its rate) and whether it settles on blocks.
     */
    public static final class Style {
        public final String id;
        public float gravity, drag, growth, life, size, spin, sway, swayFreq = 2f;
        public boolean glow, collide;
        public int rgb, rgbEnd = -1, sprite, frames = 1;
        public Style(String id) { this.id = id; }
        Style copy(String nid) { Style c = new Style(nid); c.gravity = gravity; c.drag = drag; c.growth = growth; c.life = life; c.size = size; c.spin = spin; c.sway = sway; c.swayFreq = swayFreq; c.glow = glow; c.collide = collide; c.rgb = rgb; c.rgbEnd = rgbEnd; c.sprite = sprite; c.frames = frames; return c; }
    }
    /** All styles by index; the first {@code Kind.values().length} are the built-in kinds. */
    public static final java.util.List<Style> STYLES = new java.util.ArrayList<>();
    static final java.util.Map<String, Integer> STYLE_INDEX = new java.util.HashMap<>();
    public static final int BUILTIN = Kind.values().length;
    static { for (Kind k : Kind.values()) { Style st = builtin(k); STYLES.add(st); STYLE_INDEX.put(st.id, STYLES.size() - 1); } }

    /** The built-in style of a kind: its sprite and motion. */
    public static Style builtin(Kind k) {
        Style st = new Style("marshintine:" + k.name().toLowerCase(Locale.ROOT));
        st.gravity = k.gravity; st.drag = k.drag; st.glow = k.glow; st.growth = k.growth; st.life = k.life; st.size = k.size; st.rgb = k.rgb;
        st.collide = k.gravity > 0;
        switch (k) {
            case RUNE -> { st.sprite = MarshintineParticleSprites.GLYPH; st.frames = MarshintineParticleSprites.GLYPHS; st.size = 0.11f; }   /* the enchanting script */
            case WISP -> { st.sprite = MarshintineParticleSprites.PUFF; st.sway = 0.4f; }
            case SPARKLE -> { st.sprite = MarshintineParticleSprites.SPARKLE; st.size = 0.09f; st.spin = 1.2f; }
            case EMBER -> st.sprite = MarshintineParticleSprites.DOT;
            case SMOKE -> { st.sprite = MarshintineParticleSprites.PUFF; st.spin = 0.4f; st.size = 0.18f; }
            case SPARK -> st.sprite = MarshintineParticleSprites.DOT;
            case DEBRIS -> st.sprite = MarshintineParticleSprites.SQUARE;
            case SPLASH -> st.sprite = MarshintineParticleSprites.SQUARE;
            case BUBBLE -> { st.sprite = MarshintineParticleSprites.BUBBLE; st.size = 0.06f; st.sway = 0.3f; }
            case RAIN -> st.sprite = MarshintineParticleSprites.DROP;
            case SNOW -> { st.sprite = MarshintineParticleSprites.SNOWFLAKE; st.size = 0.06f; st.spin = 0.8f; st.sway = 0.35f; st.swayFreq = 1.1f; }
            case LEAF -> { st.sprite = MarshintineParticleSprites.LEAF_A; st.frames = 2; st.spin = 1.6f; st.sway = 1.4f; st.swayFreq = 2.2f; st.collide = true; }
            case FEATHER -> { st.sprite = MarshintineParticleSprites.FEATHER; st.spin = 0.9f; st.sway = 1.0f; st.swayFreq = 1.6f; }
            case MOTE -> st.sprite = MarshintineParticleSprites.MOTE;
            case STEAM -> { st.sprite = MarshintineParticleSprites.PUFF; st.spin = 0.3f; }
            case GLINT -> { st.sprite = MarshintineParticleSprites.STAR; st.spin = 2.0f; }
            case COG -> { st.sprite = MarshintineParticleSprites.COG; st.spin = 4.0f; st.collide = true; }
            case PETAL -> { st.sprite = MarshintineParticleSprites.PETAL; st.spin = 2.0f; st.sway = 1.2f; st.collide = true; }
            case FLAME -> { st.sprite = MarshintineParticleSprites.FLAME; st.rgbEnd = 0xC0302A; }
            default -> st.sprite = MarshintineParticleSprites.DOT;
        }
        return st;
    }
    /** The index of a style by id ("marshintine:ember", "ember", ":haar_mist"), or -1. Kind names and aliases work too. */
    public static int styleIndex(String id) {
        if (id == null) return -1;
        String n = id.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (n.startsWith(":")) n = n.substring(1);
        Integer i = STYLE_INDEX.get(n.contains(":") ? n : "marshintine:" + n);
        if (i != null) return i;
        Kind k = Kind.named(n);
        return k == Kind.GENERIC && !n.endsWith("generic") ? -1 : k.ordinal();
    }
    /** Replaces the data styles: built-ins return to their defaults, then each entry overrides a built-in or is added. */
    public static synchronized void setDataStyles(java.util.List<Style> data) {
        while (STYLES.size() > BUILTIN) STYLES.remove(STYLES.size() - 1);
        STYLE_INDEX.clear();
        for (Kind k : Kind.values()) { STYLES.set(k.ordinal(), builtin(k)); STYLE_INDEX.put(STYLES.get(k.ordinal()).id, k.ordinal()); }
        for (Style d : data) {
            Integer at = STYLE_INDEX.get(d.id);
            if (at != null) STYLES.set(at, d);
            else if (STYLES.size() < Short.MAX_VALUE) { STYLES.add(d); STYLE_INDEX.put(d.id, STYLES.size() - 1); }
        }
    }

    public final int capacity;
    final float[] x, y, z, vx, vy, vz, age, life, size, r, g, b, a;
    final byte[] kind;
    final short[] style;
    final float[] rot, spin, phase;
    final byte[] frame;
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
        style = new short[capacity]; rot = new float[capacity]; spin = new float[capacity]; phase = new float[capacity]; frame = new byte[capacity];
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
        return spawnStyle(k.ordinal(), px, py, pz, svx, svy, svz, rgb, scale, lifetime);
    }

    /** v0.1.147: spawns one particle of a style by index (see {@link #styleIndex}). Same rules as {@link #spawn}. */
    public int spawnStyle(int st, double px, double py, double pz, double svx, double svy, double svz, int rgb, float scale, float lifetime) {
        if (st < 0 || st >= STYLES.size()) st = Kind.GENERIC.ordinal();
        Style k = STYLES.get(st);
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
        kind[i] = (byte) (st < BUILTIN ? st : Kind.GENERIC.ordinal());
        style[i] = (short) st;
        long h = spawned * 0x9E3779B97F4A7C15L + i;
        float j1 = jit(h), j2 = jit(h + 1), j3 = jit(h + 2);
        rot[i] = j1 * 6.2831855f; spin[i] = k.spin * (j2 < 0.5f ? -1f : 1f) * (0.6f + j3 * 0.8f); phase[i] = j3 * 6.2831855f;
        frame[i] = (byte) (k.frames > 1 ? (int) (j2 * k.frames) % k.frames : 0);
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
        for (int i = 0; i < live; ) {
            age[i] += dt;
            if (age[i] >= life[i]) { kill(i); continue; }
            Style k = STYLES.get(Math.min(style[i], STYLES.size() - 1));
            vy[i] -= k.gravity * dt;
            if (k.sway != 0f) { float w = phase[i] + age[i] * k.swayFreq; vx[i] += (float) Math.cos(w) * k.sway * dt; vz[i] += (float) Math.sin(w * 0.83f) * k.sway * dt; }
            rot[i] += spin[i] * dt;
            float d = Math.max(0f, 1f - k.drag * dt);
            vx[i] *= d; vy[i] *= d; vz[i] *= d;
            float nx = x[i] + vx[i] * dt, ny = y[i] + vy[i] * dt, nz = z[i] + vz[i] * dt;
            if (solid != null && vy[i] < 0 && k.gravity > 0 && k.collide && solid.solid((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz))) {
                ny = (float) Math.floor(ny) + 1.001f;                     // land on top of the block
                vy[i] = 0f; vx[i] *= 0.5f; vz[i] *= 0.5f; spin[i] *= 0.2f;
                if (style[i] == Kind.RAIN.ordinal() || style[i] == Kind.SPLASH.ordinal()) life[i] = Math.min(life[i], age[i] + 0.12f);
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
            style[i] = style[last]; rot[i] = rot[last]; spin[i] = spin[last]; phase[i] = phase[last]; frame[i] = frame[last];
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
        int quads = 0;
        for (int i = 0; i < live; i++) {
            Style k = STYLES.get(Math.min(style[i], STYLES.size() - 1));
            if (k.glow != glowPass) continue;
            if (dst.remaining() < 28) break;
            float t = age[i] / life[i];
            float s = Math.max(0.005f, size[i] * (1f + k.growth * t));
            float al = alpha(i);
            float sx = rx * s, sy = ry * s, sz = rz * s, tx = ux * s, ty = uy * s, tz = uz * s;
            if (style[i] == Kind.RAIN.ordinal()) { tx *= 2.2f; ty *= 2.2f; tz *= 2.2f; }   // streaks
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

    /**
     * v0.1.147: the textured pass. Like {@link #fill} but 9 floats a vertex (x, y, z, r, g, b, a, u, v), each quad turned
     * by the particle's spin and showing its sprite, its colour fading towards the style's end colour. Pure (no GL).
     */
    public int fillTextured(FloatBuffer dst, boolean glowPass, float rx, float ry, float rz, float ux, float uy, float uz) {
        int quads = 0;
        for (int i = 0; i < live; i++) {
            Style k = STYLES.get(Math.min(style[i], STYLES.size() - 1));
            if (k.glow != glowPass) continue;
            if (dst.remaining() < 36) break;
            float t = age[i] / life[i];
            float s = Math.max(0.005f, size[i] * (1f + k.growth * t));
            float al = alpha(i);
            float c = (float) Math.cos(rot[i]), sn = (float) Math.sin(rot[i]);
            if (style[i] == Kind.RAIN.ordinal()) { c = 1f; sn = 0f; }   // rain stays upright
            float arx = rx * c + ux * sn, ary = ry * c + uy * sn, arz = rz * c + uz * sn;   // right and up turned by the spin
            float aux = -rx * sn + ux * c, auy = -ry * sn + uy * c, auz = -rz * sn + uz * c;
            float stretch = style[i] == Kind.RAIN.ordinal() ? 2.2f : 1f;
            float sx = arx * s, sy = ary * s, sz = arz * s, tx = aux * s * stretch, ty = auy * s * stretch, tz = auz * s * stretch;
            float cr = r[i], cg = g[i], cb = b[i];
            if (k.rgbEnd >= 0) { float e = t; cr += ((((k.rgbEnd >> 16) & 255) / 255f) - cr) * e; cg += ((((k.rgbEnd >> 8) & 255) / 255f) - cg) * e; cb += (((k.rgbEnd & 255) / 255f) - cb) * e; }
            float[] uv = MarshintineParticleSprites.uv(k.sprite + frame[i]);
            putT(dst, x[i] - sx - tx, y[i] - sy - ty, z[i] - sz - tz, cr, cg, cb, al, uv[0], uv[3]);
            putT(dst, x[i] + sx - tx, y[i] + sy - ty, z[i] + sz - tz, cr, cg, cb, al, uv[2], uv[3]);
            putT(dst, x[i] + sx + tx, y[i] + sy + ty, z[i] + sz + tz, cr, cg, cb, al, uv[2], uv[1]);
            putT(dst, x[i] - sx + tx, y[i] - sy + ty, z[i] - sz + tz, cr, cg, cb, al, uv[0], uv[1]);
            quads++;
        }
        return quads;
    }
    private static void putT(FloatBuffer d, float px, float py, float pz, float r, float g, float b, float a, float u, float v) { d.put(px).put(py).put(pz).put(r).put(g).put(b).put(a).put(u).put(v); }

    private int spriteTex = 0, spriteRev = 0;
    /** Uploads the sprite sheet when it is new or has changed (your own sprites read again). Needs a GL context. */
    private void ensureSprites() {
        if (spriteTex != 0 && spriteRev == MarshintineParticleSprites.revision) return;
        int[] px = MarshintineParticleSprites.sheet();
        java.nio.ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(px.length * 4);
        for (int p : px) buf.put((byte) ((p >> 16) & 255)).put((byte) ((p >> 8) & 255)).put((byte) (p & 255)).put((byte) ((p >>> 24) & 255));
        buf.flip();
        if (spriteTex == 0) spriteTex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, spriteTex);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, MarshintineParticleSprites.SIZE, MarshintineParticleSprites.SIZE, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        spriteRev = MarshintineParticleSprites.revision;
    }

    /** Draws every live particle: two batched draw calls (soft, then glowing). Call with the world camera set up. */
    public void render(float yawDeg, float pitchDeg) {
        if (live == 0) { quadsLastFrame = 0; return; }
        double yR = Math.toRadians(yawDeg), pR = Math.toRadians(pitchDeg);
        float rx = (float) Math.cos(yR), ry = 0f, rz = (float) Math.sin(yR);                          // camera right
        float fx = (float) (Math.sin(yR) * Math.cos(pR)), fy = (float) -Math.sin(pR), fz = (float) (-Math.cos(yR) * Math.cos(pR));
        float ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;                 // camera up = right x forward
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz); if (ul > 1e-4f) { ux /= ul; uy /= ul; uz /= ul; } else { ux = 0; uy = 1; uz = 0; }
        if (uy < 0) { ux = -ux; uy = -uy; uz = -uz; }
        if (verts == null) verts = org.lwjgl.BufferUtils.createFloatBuffer(capacity * 36);
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glPushClientAttrib(GL_CLIENT_VERTEX_ARRAY_BIT);
        ensureSprites();   /* v0.1.147 textured sprites */
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, spriteTex);
        glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_MODULATE);
        glDisable(GL_CULL_FACE); glEnable(GL_BLEND); glDepthMask(false);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.01f);
        glEnableClientState(GL_VERTEX_ARRAY); glEnableClientState(GL_COLOR_ARRAY); glEnableClientState(GL_TEXTURE_COORD_ARRAY);
        int total = 0;
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            verts.clear();
            int q = fillTextured(verts, glow, rx, ry, rz, ux, uy, uz);
            if (q == 0) continue;
            verts.flip();
            glBlendFunc(GL_SRC_ALPHA, glow ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA);
            verts.position(0); glVertexPointer(3, GL_FLOAT, 36, verts);
            verts.position(3); glColorPointer(4, GL_FLOAT, 36, verts);
            verts.position(7); glTexCoordPointer(2, GL_FLOAT, 36, verts);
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

    /** v0.1.149: a torch flame at a point (the tip of a standing or wall torch): a flickering flame, sparks and smoke. */
    public void torchAt(double x, double y, double z, float dt) {
        if (jit(effectSeed++) < dt * 3.0f) spawnStyle(Kind.FLAME.ordinal(), x + (jit(effectSeed++) - 0.5) * 0.04, y, z + (jit(effectSeed++) - 0.5) * 0.04, 0, 0.05, 0, 0xFFC070, 0.55f, 0.35f);
        if (jit(effectSeed++) < dt * 0.8f) spawn(Kind.SPARK, x, y + 0.05, z, (jit(effectSeed++) - 0.5) * 0.8, 1.1 + jit(effectSeed++) * 0.6, (jit(effectSeed++) - 0.5) * 0.8);
        if (jit(effectSeed++) < dt * 0.6f) spawn(Kind.SMOKE, x, y + 0.1, z, 0, 0.35, 0, 0x6C6866, 0.45f, 1.4f);
    }

    /** v0.1.151: a candle flame: a small steady flame, now and then a wisp of smoke. */
    public void candleAt(double x, double y, double z, float dt) {
        if (jit(effectSeed++) < dt * 0.7f) spawnStyle(Kind.FLAME.ordinal(), x + (jit(effectSeed++) - 0.5) * 0.02, y, z + (jit(effectSeed++) - 0.5) * 0.02, 0, 0.03, 0, 0xFFD080, 0.18f, 0.25f);   /* v0.1.152 the flame itself is modelled now: only a flicker rises */
        if (jit(effectSeed++) < dt * 0.25f) spawn(Kind.SMOKE, x, y + 0.08, z, 0, 0.25, 0, 0x7A7674, 0.25f, 1.1f);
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
