package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.147: particle effects, data-driven. An <b>effect</b> is a list of layers; each layer spawns one particle
 * style in a shape (point, box, plane, ring, column, disc, sphere) at a rate (for effects that run all the time, like a
 * portal) or as a count (for bursts, like arriving through a portal), with a velocity, spread, a pull towards or away
 * from the middle, a swirl around it, and optional colours.
 *
 * <p>Every portal and way of travelling has its own set: the Misty Veil's haar, the Sky Gates' feathers and sun
 * glints, the Void Gates' motes pulled down into the dark, the Great Gate's runes, the Nexus's brass cogs and steam,
 * woken waystations' sea-blue runes, the rune altar's glyphs streaming from the bookshelves into the book, and a burst
 * of each on arrival. Falling leaves drift from leaf blocks near the player, coloured by the leaves and the season.
 *
 * <p>Styles ({@code game.particle}) and effects ({@code game.particle_effect}) live in
 * {@code data/marshintine_particles.rbis}; the same ids here are the built-in defaults, so the game still has every
 * effect if the file is missing, and a data entry of the same id replaces it. Your own effects can be played from
 * scripts with {@code game.particles.effect(id, x, y, z)}.
 */
public final class MarshintineParticleFx {
    private MarshintineParticleFx() {}

    /** One layer of an effect. */
    public static final class Layer {
        public String particle = "marshintine:mote";
        public float rate, count;                 // per second (running effects) / how many (bursts)
        public String shape = "point";
        public float w = 1, h = 1, d = 1, radius = 0.5f;
        public float vx, vy, vz, spread = 0.2f, inward, swirl, scale, life;
        public float ox, oy, oz;                 // offset from the effect's origin
        public int[] colors = new int[0];
        int style = -2;                           // resolved lazily
        int style() { if (style == -2 || style >= MarshintineParticles.STYLES.size()) style = MarshintineParticles.styleIndex(particle); return style < 0 ? MarshintineParticles.Kind.GENERIC.ordinal() : style; }
    }
    public record Effect(String id, List<Layer> layers) {}

    static final Map<String, Effect> BUILTIN = new LinkedHashMap<>();
    /** Built-in styles beyond the kinds (the data file may redefine them): a widening glowing ring, haar mist. */
    public static final List<MarshintineParticles.Style> DEFAULT_STYLES = new ArrayList<>();
    static {
        MarshintineParticles.Style ring = new MarshintineParticles.Style("marshintine:portal_ring");
        ring.sprite = MarshintineParticleSprites.RING; ring.glow = true; ring.gravity = 0; ring.drag = 0.5f; ring.growth = 3.0f; ring.life = 1.1f; ring.size = 0.25f; ring.rgb = 0x7FF0F0; ring.rgbEnd = 0x2F6F9F;
        DEFAULT_STYLES.add(ring);
        MarshintineParticles.Style haar = new MarshintineParticles.Style("marshintine:haar_mist");
        haar.sprite = MarshintineParticleSprites.PUFF; haar.gravity = -0.05f; haar.drag = 0.8f; haar.growth = 2.5f; haar.life = 4.0f; haar.size = 0.3f; haar.rgb = 0xE6E8F2; haar.spin = 0.2f; haar.sway = 0.2f;
        DEFAULT_STYLES.add(haar);
    }
    static final Map<String, Effect> DATA = new HashMap<>();
    static Object dataStylesSeen, dataEffectsSeen;

    // ---- the built-in effects (also in data/marshintine_particles.rbis, where they can be changed) -------------------------
    static Layer L(String particle, String shape, float rate, float count) { Layer l = new Layer(); l.particle = particle; l.shape = shape; l.rate = rate; l.count = count; return l; }
    static Layer v(Layer l, float vx, float vy, float vz, float spread) { l.vx = vx; l.vy = vy; l.vz = vz; l.spread = spread; return l; }
    static Layer box(Layer l, float w, float h, float d) { l.w = w; l.h = h; l.d = d; return l; }
    static Layer col(Layer l, int... c) { l.colors = c; return l; }
    static void def(String id, Layer... layers) { BUILTIN.put(id, new Effect(id, List.of(layers))); }
    static {
        // the Misty Veil's standing-stone portals: haar wisps curling in the opening, silver motes, a lichen glint now and then
        Layer haar = col(v(box(L("marshintine:wisp", "plane", 7f, 0), 2, 3, 0.3f), 0, 0.22f, 0, 0.25f), 0xE8ECF8, 0xD8CCF2); haar.swirl = 0.15f;
        def("marshintine:veil_portal", haar, col(v(box(L("marshintine:mote", "plane", 3f, 0), 2, 3, 0.4f), 0, -0.1f, 0, 0.15f), 0xDDE6FF), col(box(L("marshintine:glint", "plane", 0.8f, 0), 2, 3, 0.3f), 0xCFFFE0));
        // the Sky Gates: feathers lifting, cloud puffs, sun glints
        def("marshintine:sky_gate", col(v(box(L("marshintine:feather", "plane", 1.6f, 0), 2, 3, 0.4f), 0, 0.7f, 0, 0.3f), 0xFFFFFF, 0xF2F6FF),
                col(v(box(L("marshintine:steam", "plane", 3f, 0), 2, 3, 0.3f), 0, 0.5f, 0, 0.2f), 0xF4F8FF, 0xDCEBFF), col(box(L("marshintine:glint", "plane", 2.5f, 0), 2, 3, 0.3f), 0xFFE08A, 0xFFF6D0));
        // the Void Gates: violet motes drawn down into the pit, runes turning, a crackle
        Layer pull = col(v(box(L("marshintine:mote", "box", 10f, 0), 3.4f, 1.2f, 3.4f), 0, -0.6f, 0, 0.1f), 0x9A6CF0, 0x6A48C8, 0xD6C2FF); pull.inward = 0.7f; pull.oy = 0.6f;
        Layer turn = col(v(box(L("marshintine:rune", "ring", 2.2f, 0), 1, 0.4f, 1), 0, 0.1f, 0, 0.05f), 0x8A5CF0); turn.radius = 1.6f; turn.swirl = 0.9f; turn.oy = 0.8f;
        def("marshintine:void_gate", pull, turn, col(box(L("marshintine:glint", "box", 0.9f, 0), 3, 0.6f, 3), 0xE4D2FF));
        // the Great Gate's arch: starless motes and runes drifting into the dark
        Layer arch = col(v(box(L("marshintine:mote", "plane", 8f, 0), 7, 9, 0.5f), 0, 0.15f, 0, 0.12f), 0xB8A8FF, 0x8F7CFF); arch.inward = 0.25f;
        def("marshintine:great_gate", arch, col(v(box(L("marshintine:rune", "plane", 1.5f, 0), 7, 9, 0.3f), 0, 0.3f, 0, 0.1f), 0xC7B6FF, 0x9A7CF0));
        // the Nexus portals: brass cogs flung out, steam, teal glints, a widening ring
        def("marshintine:nexus_portal", col(v(box(L("marshintine:cog", "plane", 1.2f, 0), 2, 3, 0.4f), 0, 1.4f, 0, 0.9f), 0xC9A04A, 0xE0B860, 0x8A6A30),
                col(v(box(L("marshintine:steam", "plane", 2.5f, 0), 2, 3, 0.4f), 0, 0.6f, 0, 0.2f), 0xE8ECEF), col(box(L("marshintine:glint", "plane", 4f, 0), 2, 3, 0.4f), 0x7FF0F0, 0xC8FFF8),
                col(box(L("marshintine:portal_ring", "point", 0.7f, 0), 1, 1, 1), 0x7FF0F0));
        // a woken waystation: sea-blue runes rising round the shaft, motes
        Layer wr = col(v(box(L("marshintine:rune", "ring", 2.6f, 0), 1, 1.1f, 1), 0, 0.35f, 0, 0.04f), 0x6FE0F6, 0xBFF4FF); wr.radius = 0.55f; wr.swirl = 0.8f; wr.oy = -0.6f;
        def("marshintine:waystation", wr, col(v(box(L("marshintine:mote", "column", 1.5f, 0), 1, 1.4f, 1), 0, 0.2f, 0, 0.1f), 0xBFF4FF));
        // the rune altar: glyphs drawn in from round about to the book, glints round the book
        Layer glyphs = col(v(box(L("marshintine:rune", "ring", 2.8f, 0), 1, 0.8f, 1), 0, 0.15f, 0, 0.05f), 0xB98CFF, 0xF472B6, 0xE8D8FF); glyphs.radius = 1.9f; glyphs.inward = 0.55f; glyphs.oy = 0.6f;
        def("marshintine:rune_altar", glyphs, col(box(L("marshintine:glint", "box", 1.6f, 0), 0.6f, 0.3f, 0.6f), 0xFFD6F2), col(v(box(L("marshintine:mote", "box", 1.0f, 0), 0.8f, 0.2f, 0.8f), 0, 0.2f, 0, 0.05f), 0xC9A8FF));
        // bursts: arriving (and leaving) by each way
        Layer wa = col(v(box(L("marshintine:rune", "sphere", 0, 36), 1, 1, 1), 0, 0.4f, 0, 1.4f), 0x6FE0F6, 0xBFF4FF); wa.radius = 0.8f; wa.swirl = 1.2f;
        def("marshintine:warp_arrive", wa, col(box(L("marshintine:portal_ring", "point", 0, 3), 1, 1, 1), 0x6FE0F6), col(v(box(L("marshintine:glint", "sphere", 0, 18), 1, 1, 1), 0, 0.5f, 0, 1.2f), 0xE6FBFF));
        def("marshintine:veil_cross", col(v(box(L("marshintine:wisp", "sphere", 0, 40), 1, 1, 1), 0, 0.3f, 0, 1.0f), 0xE8ECF8, 0xD8CCF2), col(v(box(L("marshintine:mote", "sphere", 0, 30), 1, 1, 1), 0, 0, 0, 1.2f), 0xDDE6FF));
        def("marshintine:sky_cross", col(v(box(L("marshintine:feather", "sphere", 0, 24), 1, 1, 1), 0, 1.2f, 0, 1.5f), 0xFFFFFF), col(v(box(L("marshintine:steam", "sphere", 0, 26), 1, 1, 1), 0, 0.6f, 0, 1.0f), 0xF4F8FF), col(v(box(L("marshintine:glint", "sphere", 0, 16), 1, 1, 1), 0, 0.5f, 0, 1.3f), 0xFFE08A));
        Layer hc = col(v(box(L("marshintine:mote", "sphere", 0, 50), 1, 1, 1), 0, 0, 0, 1.6f), 0x9A6CF0, 0xD6C2FF); hc.radius = 1.2f;
        def("marshintine:hollow_cross", hc, col(v(box(L("marshintine:rune", "sphere", 0, 18), 1, 1, 1), 0, 0.4f, 0, 1.0f), 0x8A5CF0));
        def("marshintine:nexus_cross", col(v(box(L("marshintine:cog", "sphere", 0, 18), 1, 1, 1), 0, 2.0f, 0, 2.0f), 0xC9A04A, 0xE0B860), col(v(box(L("marshintine:steam", "sphere", 0, 22), 1, 1, 1), 0, 0.8f, 0, 1.0f), 0xE8ECEF),
                col(v(box(L("marshintine:glint", "sphere", 0, 26), 1, 1, 1), 0, 0.4f, 0, 1.5f), 0x7FF0F0), col(box(L("marshintine:portal_ring", "point", 0, 2), 1, 1, 1), 0x7FF0F0));
        def("marshintine:rift_recall", col(v(box(L("marshintine:rune", "sphere", 0, 40), 1, 1, 1), 0, 0.2f, 0, 1.6f), 0xB070F0, 0xF070D0, 0xF4E6FF));
        def("marshintine:altar_bind", col(v(box(L("marshintine:rune", "sphere", 0, 30), 1, 1, 1), 0, 0.8f, 0, 1.4f), 0xB98CFF, 0xF472B6), col(v(box(L("marshintine:sparkle", "sphere", 0, 20), 1, 1, 1), 0, 0.6f, 0, 1.2f), 0xFFE6F6));
    }

    // ---- data -------------------------------------------------------------------------------------------------------------
    /** Reads styles and effects from the scripts' registry when it has changed (cheap otherwise). */
    public static synchronized void sync() {
        Map<String, Map<String, Object>> st = MarshintineRbisHost.entries("particle"), ef = MarshintineRbisHost.entries("particle_effect");
        if (st != dataStylesSeen) {
            dataStylesSeen = st;
            List<MarshintineParticles.Style> list = new ArrayList<>();
            Set<String> given = new HashSet<>();
            List<MarshintineParticles.Style> data = new ArrayList<>();
            for (Map<String, Object> e : st.values()) { MarshintineParticles.Style s = style(e); if (s != null) { data.add(s); given.add(s.id); } }
            for (MarshintineParticles.Style d : DEFAULT_STYLES) if (!given.contains(d.id)) list.add(d.copy(d.id));
            list.addAll(data);
            MarshintineParticles.setDataStyles(list);
            for (Effect e : BUILTIN.values()) for (Layer l : e.layers()) l.style = -2;
        }
        if (ef != dataEffectsSeen) {
            dataEffectsSeen = ef;
            DATA.clear();
            for (Map<String, Object> e : ef.values()) { Effect fx = effect(e); if (fx != null) DATA.put(fx.id(), fx); }
        }
    }

    /** A style from a data entry: it starts from the built-in style it names ("base") or the one of the same id, else a soft dot. */
    public static MarshintineParticles.Style style(Map<String, Object> e) {
        String id = String.valueOf(e.getOrDefault("id", "")).toLowerCase(Locale.ROOT);
        if (id.isEmpty()) return null;
        int baseAt = MarshintineParticles.styleIndex(String.valueOf(e.getOrDefault("base", id)));
        MarshintineParticles.Style s = baseAt >= 0 && baseAt < MarshintineParticles.BUILTIN ? MarshintineParticles.builtin(MarshintineParticles.Kind.values()[baseAt]).copy(id) : new MarshintineParticles.Style(id);
        if (baseAt < 0) { s.life = 1.5f; s.size = 0.1f; s.rgb = 0xFFFFFF; s.drag = 0.5f; }
        s.gravity = f(e, "gravity", s.gravity); s.drag = f(e, "drag", s.drag); s.growth = f(e, "growth", s.growth);
        s.life = clamp(f(e, "life", s.life), 0.05f, 60f); s.size = clamp(f(e, "size", s.size), 0.005f, 4f);
        s.spin = f(e, "spin", s.spin); s.sway = f(e, "sway", s.sway); s.swayFreq = f(e, "sway_rate", s.swayFreq);
        if (e.containsKey("glow")) s.glow = Boolean.TRUE.equals(e.get("glow"));
        if (e.containsKey("collide")) s.collide = Boolean.TRUE.equals(e.get("collide"));
        if (e.containsKey("color")) s.rgb = rgb(e.get("color"), s.rgb);
        if (e.containsKey("color_end")) s.rgbEnd = rgb(e.get("color_end"), -1);
        if (e.containsKey("sprite")) s.sprite = MarshintineParticleSprites.named(String.valueOf(e.get("sprite")));
        s.frames = Math.max(1, Math.min(16, (int) f(e, "frames", s.frames)));
        return s;
    }
    static Effect effect(Map<String, Object> e) {
        String id = String.valueOf(e.getOrDefault("id", "")).toLowerCase(Locale.ROOT);
        Object ls = e.get("layers");
        if (id.isEmpty() || !(ls instanceof List<?> list)) return null;
        List<Layer> out = new ArrayList<>();
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> m)) continue;
            Layer l = new Layer();
            l.particle = String.valueOf(m.get("particle") == null ? "mote" : m.get("particle"));
            l.rate = clamp(fo(m, "rate", 0), 0, 200); l.count = clamp(fo(m, "count", 0), 0, 400);
            l.shape = String.valueOf(m.get("shape") == null ? "point" : m.get("shape")).toLowerCase(Locale.ROOT);
            float[] size = vec(m.get("size"), new float[]{1, 1, 1}); l.w = size[0]; l.h = size[1]; l.d = size[2];
            l.radius = fo(m, "radius", 0.5f);
            float[] vel = vec(m.get("velocity"), new float[]{0, 0, 0}); l.vx = vel[0]; l.vy = vel[1]; l.vz = vel[2];
            float[] off = vec(m.get("offset"), new float[]{0, 0, 0}); l.ox = off[0]; l.oy = off[1]; l.oz = off[2];
            l.spread = fo(m, "spread", 0.2f); l.inward = fo(m, "inward", 0); l.swirl = fo(m, "swirl", 0); l.scale = fo(m, "scale", 0); l.life = fo(m, "life", 0);
            Object c = m.get("colors") != null ? m.get("colors") : m.get("color");
            if (c instanceof List<?> cl) { l.colors = new int[cl.size()]; for (int i = 0; i < cl.size(); i++) l.colors[i] = rgb(cl.get(i), 0xFFFFFF); }
            else if (c != null) l.colors = new int[]{rgb(c, 0xFFFFFF)};
            out.add(l);
        }
        return out.isEmpty() ? null : new Effect(id, out);
    }
    static float f(Map<String, Object> e, String k, float def) { Object o = e.get(k); return o instanceof Number n ? n.floatValue() : def; }
    static float fo(Map<?, ?> e, String k, float def) { Object o = e.get(k); return o instanceof Number n ? n.floatValue() : def; }
    static float clamp(float v, float lo, float hi) { return Float.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : lo; }
    static float[] vec(Object o, float[] def) {
        if (o instanceof List<?> l && l.size() >= 3 && l.get(0) instanceof Number a && l.get(1) instanceof Number b && l.get(2) instanceof Number c) return new float[]{a.floatValue(), b.floatValue(), c.floatValue()};
        if (o instanceof Number n) return new float[]{n.floatValue(), n.floatValue(), n.floatValue()};
        return def;
    }
    /** "#RRGGBB", "RRGGBB" or a number. */
    public static int rgb(Object o, int def) {
        if (o instanceof Number n) return n.intValue() & 0xFFFFFF;
        if (o == null) return def;
        String s = String.valueOf(o).trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        try { return s.length() == 6 ? Integer.parseInt(s, 16) : def; } catch (NumberFormatException ex) { return def; }
    }

    /** The effect of an id: a data one if the scripts define it, else the built-in one, else null. */
    public static Effect get(String id) {
        sync();
        String n = id == null ? "" : id.toLowerCase(Locale.ROOT);
        if (!n.contains(":")) n = "marshintine:" + n;
        Effect e = DATA.get(n);
        return e != null ? e : BUILTIN.get(n);
    }
    public static Set<String> ids() { Set<String> s = new TreeSet<>(BUILTIN.keySet()); s.addAll(DATA.keySet()); return s; }

    // ---- playing ----------------------------------------------------------------------------------------------------------
    static long seed = 0x147L;
    static float rnd() { return MarshintineParticles.jit(seed++); }
    static float sym() { return rnd() * 2 - 1; }

    /** Runs an effect for dt seconds at (x, y, z) (each layer's rate); alongX turns planes to run along X. Returns particles spawned. */
    public static int play(MarshintineParticles P, String id, double x, double y, double z, boolean alongX, float dt) {
        Effect e = get(id);
        if (e == null || !GameOptions.ambientParticles) return 0;
        int n = 0;
        for (Layer l : e.layers()) {
            float want = l.rate * dt;
            int k = (int) want + (rnd() < want - (int) want ? 1 : 0);
            for (int i = 0; i < k; i++) n += one(P, l, x, y, z, alongX) >= 0 ? 1 : 0;
        }
        return n;
    }
    /** A burst (each layer's count) at (x, y, z). */
    public static int burst(MarshintineParticles P, String id, double x, double y, double z) {
        Effect e = get(id);
        if (e == null) return 0;
        int n = 0;
        for (Layer l : e.layers()) for (int i = 0; i < (int) l.count; i++) n += one(P, l, x, y, z, true) >= 0 ? 1 : 0;
        return n;
    }
    public static int burst(String id, double x, double y, double z) { return burst(MarshintineParticles.WORLD, id, x, y, z); }

    static int one(MarshintineParticles P, Layer l, double cx, double cy, double cz, boolean alongX) {
        double px = 0, py = 0, pz = 0;
        switch (l.shape) {
            case "box" -> { px = sym() * l.w / 2; py = sym() * l.h / 2; pz = sym() * l.d / 2; }
            case "plane" -> { double a = sym() * l.w / 2, depth = sym() * l.d / 2; px = alongX ? a : depth; pz = alongX ? depth : a; py = rnd() * l.h; }
            case "ring" -> { double ang = rnd() * Math.PI * 2; px = Math.cos(ang) * l.radius; pz = Math.sin(ang) * l.radius; py = sym() * l.h / 2; }
            case "column" -> { double ang = rnd() * Math.PI * 2, r = Math.sqrt(rnd()) * l.radius; px = Math.cos(ang) * r; pz = Math.sin(ang) * r; py = rnd() * l.h; }
            case "disc" -> { double ang = rnd() * Math.PI * 2, r = Math.sqrt(rnd()) * l.radius; px = Math.cos(ang) * r; pz = Math.sin(ang) * r; }
            case "sphere" -> { double u = sym(), ang = rnd() * Math.PI * 2, r = Math.cbrt(rnd()) * l.radius, s = Math.sqrt(1 - u * u); px = s * Math.cos(ang) * r; py = u * r; pz = s * Math.sin(ang) * r; }
            default -> { }
        }
        double svx = l.vx + sym() * l.spread, svy = l.vy + sym() * l.spread, svz = l.vz + sym() * l.spread;
        if (l.shape.equals("sphere")) { double m = Math.max(0.2, Math.sqrt(px * px + py * py + pz * pz)); svx += px / m * l.spread; svy += py / m * l.spread; svz += pz / m * l.spread; }
        if (l.inward != 0f) { svx -= px * l.inward; svz -= pz * l.inward; if (!l.shape.equals("plane")) svy -= py * l.inward * 0.5; }
        if (l.swirl != 0f) { svx += -pz * l.swirl; svz += px * l.swirl; }
        int rgb = l.colors.length == 0 ? -1 : l.colors[(int) (rnd() * l.colors.length) % l.colors.length];
        return P.spawnStyle(l.style(), cx + l.ox + px, cy + l.oy + py, cz + l.oz + pz, svx, svy, svz, rgb, l.scale, l.life);
    }

    // ---- the world's emitters ----------------------------------------------------------------------------------------------
    /** Falling leaves from a leaf block: a few a second, coloured by the leaves (and the season), fewer in summer, more in autumn. */
    public static void leaves(MarshintineParticles P, int x, int y, int z, int rgb, float rate, float dt) { leaves(P, x, y, z, rgb, rate, dt, false); }
    /** As above; petals (cherry blossom) drift down as petals rather than leaves. */
    public static void leaves(MarshintineParticles P, int x, int y, int z, int rgb, float rate, float dt, boolean petals) {
        if (!GameOptions.ambientParticles) return;
        if (rnd() >= rate * dt) return;
        int c = shade(rgb, 0.85f + rnd() * 0.3f);
        P.spawnStyle((petals ? MarshintineParticles.Kind.PETAL : MarshintineParticles.Kind.LEAF).ordinal(), x + rnd(), y - 0.05, z + rnd(), sym() * 0.3, -0.35, sym() * 0.3, c, 0.8f + rnd() * 0.5f, 0f);
    }
    static int shade(int rgb, float f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * f)), g = Math.min(255, (int) (((rgb >> 8) & 255) * f)), b = Math.min(255, (int) ((rgb & 255) * f));
        return (r << 16) | (g << 8) | b;
    }
    /** How often a leaf block lets a leaf go, per second, by season. */
    public static float leafRate(MarshintineStratosphere.Season s) {
        return switch (s) { case AUTUMN -> 0.09f; case SPRING -> 0.025f; case WINTER -> 0.01f; default -> 0.03f; };
    }
}
