package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.204: ropes and lights.
 * <ul>
 *   <li><b>A proper rope.</b> Leads and spans are drawn as a twisted cord: a thin square rope of alternating light and
 *       dark turns, sagging in a curve, instead of a flat line.</li>
 *   <li><b>Spans.</b> Use a Lead, a Rope Coil, an Iron or Copper Chain, or Festoon Lights on a fence, a timber post, a
 *       wall or a lantern, then on another within sixteen blocks: a span hangs between them. Rope and chain make rope
 *       fences and chain fences between posts; festoons are string lights, a dark cable hung with little glowing bulbs.</li>
 *   <li>Use a fence or post with an empty hand to change the bulbs' colours (warm, rainbow, frost, Highland, rose);
 *       sneak and use it with an empty hand to take down every span tied there. Break an end and its spans come down.</li>
 * </ul>
 * Kept in the world's {@code data/spans.txt}.
 */
public final class MarshintineRopes {
    private MarshintineRopes() {}

    public static final int FESTOON = 1233;
    public static final int LEAD = 0, ROPE = 1, IRON_CHAIN = 2, COPPER_CHAIN = 3, LIGHTS = 4;
    public static final String[] STYLE_NAMES = {"LEAD", "ROPE", "IRON CHAIN", "COPPER CHAIN", "FESTOON LIGHTS"};
    public static final String[] BULBS = {"WARM", "RAINBOW", "FROST", "HIGHLAND", "ROSE"};
    public static final double MAX_SPAN = 16.0;
    public static final int MAX_SPANS = 4096;
    static final int TORCH = 13, ROPE_COIL = MarshintineVerticality.ROPE_COIL;

    public static final class Span {
        public int dim, ax, ay, az, bx, by, bz, style, bulbs;
        public Span(int dim, int ax, int ay, int az, int bx, int by, int bz, int style, int bulbs) {
            this.dim = dim; this.ax = ax; this.ay = ay; this.az = az; this.bx = bx; this.by = by; this.bz = bz; this.style = style; this.bulbs = bulbs;
        }
        public boolean touches(int x, int y, int z) { return (ax == x && ay == y && az == z) || (bx == x && by == y && bz == z); }
        public boolean same(int x0, int y0, int z0, int x1, int y1, int z1) { return touches(x0, y0, z0) && touches(x1, y1, z1); }
        public double length() { return Math.sqrt(sq(bx - ax) + sq(by - ay) + sq(bz - az)); }
    }
    public static final List<Span> SPANS = new ArrayList<>();
    /** The first end of a span being made: x y z style, or null. */
    static int[] pending;

    static double sq(double v) { return v * v; }
    public static boolean owns(int id) { return id == FESTOON; }
    /** The item that makes a span, and its style; -1 for anything else. */
    public static int styleFor(int item) {
        return item == MarshintineLeads.LEAD ? LEAD : item == ROPE_COIL ? ROPE : item == MarshintineLanterns.IRON_CHAIN ? IRON_CHAIN
                : item == MarshintineLanterns.COPPER_CHAIN ? COPPER_CHAIN : item == FESTOON ? LIGHTS : -1;
    }
    public static int itemFor(int style) {
        return style == LEAD ? MarshintineLeads.LEAD : style == ROPE ? ROPE_COIL : style == IRON_CHAIN ? MarshintineLanterns.IRON_CHAIN
                : style == COPPER_CHAIN ? MarshintineLanterns.COPPER_CHAIN : FESTOON;
    }
    /** Festoon Lights: a Rose Torch either side of a Rope Coil (makes two). */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 1 && w == 3 && p[0] == TORCH && p[1] == ROPE_COIL && p[2] == TORCH) return new int[]{FESTOON, 2};
        return null;
    }

    /** What a span can be tied to, by the block and flattened block there: 1 fence, 2 post, 3 wall, 4 lantern, 5 hanging lantern; 0 nothing. */
    public static int anchorKind(int block, int flat, int meta) {
        if (MarshintineLanterns.isLantern(flat)) return MarshintineLanterns.hanging(meta) ? 5 : 4;
        int d = MarshintineWaterlogging.dryOf((byte) block) & 0xFF;
        if (MarshintineConnectShapes.isFence(d)) return 1;
        if (d == 45) return 2;
        if (d == 66) return 3;
        return 0;
    }
    /** Where on the block the span ties on (block-relative height). */
    public static double tieHeight(int kind) { return kind == 1 ? 0.82 : kind == 2 ? 0.9 : kind == 3 ? 0.96 : kind == 4 ? 0.66 : kind == 5 ? 0.5 : 0.75; }
    static int anchorAt(MarshintineGameApp app, int x, int y, int z) {
        int f = app.chunkWorld.getFlatIfLoaded(x, y, z);
        return anchorKind(app.chunkWorld.getBlock(x, y, z) & 0xFF, f, MarshintineLanterns.isLantern(f) ? app.chunkWorld.getMeta(x, y, z) : 0);
    }

    // ---- using things -----------------------------------------------------------------------------------------------------
    public static boolean rightClick(MarshintineGameApp app, boolean sneak) {
        int[] tb = app.targetBlock;
        if (tb == null || app.chunkWorld == null) return false;
        int kind = anchorAt(app, tb[0], tb[1], tb[2]);
        if (kind == 0) { if (pending != null && styleFor(held(app)) < 0) pending = null; return false; }
        int held = held(app), style = styleFor(held);
        int dim = app.veil.dimension;
        if (held == 0 && kind <= 3) {
            List<Span> here = new ArrayList<>();
            for (Span s : SPANS) if (s.dim == dim && s.touches(tb[0], tb[1], tb[2])) here.add(s);
            if (here.isEmpty()) return false;
            if (sneak) {
                for (Span s : here) { SPANS.remove(s); if (!app.creative) app.menu.giveOrDrop(itemFor(s.style), 1); }
                app.chat.addMessage(here.size() == 1 ? "TOOK DOWN THE SPAN" : "TOOK DOWN " + here.size() + " SPANS");
                SoundEngine.playPop(); app.swingTimer = 1.0f; save();
                return true;
            }
            boolean lights = false;
            for (Span s : here) if (s.style == LIGHTS) { s.bulbs = (s.bulbs + 1) % BULBS.length; lights = true; }
            if (!lights) return false;
            int b = 0; for (Span s : here) if (s.style == LIGHTS) { b = s.bulbs; break; }
            app.chat.addMessage(BULBS[b] + " LIGHTS"); SoundEngine.playPop(); app.swingTimer = 1.0f; save();
            return true;
        }
        if (style < 0) return false;
        if (pending == null || pending[3] != style) {
            pending = new int[]{tb[0], tb[1], tb[2], style};
            app.chat.addMessage(STYLE_NAMES[style] + " TIED ON. NOW USE ANOTHER FENCE, POST, WALL OR LANTERN");
            SoundEngine.playPop(); app.swingTimer = 1.0f;
            return true;
        }
        if (pending[0] == tb[0] && pending[1] == tb[1] && pending[2] == tb[2]) { pending = null; app.chat.addMessage("LET GO"); return true; }
        String why = canSpan(pending[0], pending[1], pending[2], tb[0], tb[1], tb[2], dim);
        if (why != null) { app.chat.addMessage(why); return true; }
        SPANS.add(new Span(dim, pending[0], pending[1], pending[2], tb[0], tb[1], tb[2], style, 0));
        pending = null;
        app.consumeHeld(); SoundEngine.playPop(); app.swingTimer = 1.0f;
        app.feat(style == LIGHTS ? "string_lights" : "span_strung");
        save();
        return true;
    }
    static int held(MarshintineGameApp app) { return app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] & 0xFFFF : 0; }
    /** Null when a span may go between these two ends, else why not. */
    public static String canSpan(int ax, int ay, int az, int bx, int by, int bz, int dim) {
        double len = Math.sqrt(sq(bx - ax) + sq(by - ay) + sq(bz - az));
        if (len > MAX_SPAN) return "TOO FAR: A SPAN REACHES " + (int) MAX_SPAN + " BLOCKS";
        if (len < 1.5) return "TOO CLOSE: PICK A FENCE OR LANTERN FURTHER OFF";
        for (Span s : SPANS) if (s.dim == dim && s.same(ax, ay, az, bx, by, bz)) return "THERE IS A SPAN THERE ALREADY";
        if (SPANS.size() >= MAX_SPANS) return "THERE ARE TOO MANY SPANS IN THIS WORLD";
        return null;
    }

    static float checkTimer;
    /** How hard the wind blows on ropes and lanterns: a breeze, more in the rain. */
    public static float wind = 0.5f;
    /** Once a second: spans whose end is gone come down (their rope, chain or lights fall there). */
    public static void tick(MarshintineGameApp app, float dt) {
        wind += ((app.weather.current == WeatherSystem.Weather.RAIN ? 1.2f : 0.45f) - wind) * Math.min(1f, dt * 0.3f);
        if (app.chunkWorld == null || (checkTimer -= dt) > 0) return;
        checkTimer = 1f;
        rememberEnds(app);
        int dim = app.veil.dimension;
        boolean changed = false;
        for (Iterator<Span> it = SPANS.iterator(); it.hasNext(); ) {
            Span s = it.next();
            if (s.dim != dim) continue;
            boolean la = app.chunkWorld.isAreaLoaded(s.ax, s.az, 0), lb = app.chunkWorld.isAreaLoaded(s.bx, s.bz, 0);
            if (!la || !lb) continue;
            if (anchorAt(app, s.ax, s.ay, s.az) == 0 || anchorAt(app, s.bx, s.by, s.bz) == 0) {
                boolean aGone = anchorAt(app, s.ax, s.ay, s.az) == 0;
                double x = aGone ? s.bx : s.ax, y = aGone ? s.by : s.ay, z = aGone ? s.bz : s.az;
                app.drops.add(new MarshintineGameApp.ItemDrop(itemFor(s.style), x + 0.5, y + 0.8, z + 0.5));
                it.remove(); changed = true;
            }
        }
        if (pending != null && Math.hypot(app.px - pending[0] - 0.5, app.pz - pending[2] - 0.5) > 28) { pending = null; app.chat.addMessage("THE SPAN SLIPPED FREE"); }
        if (changed) save();
    }

    // ---- saving -----------------------------------------------------------------------------------------------------------
    static Path file;
    public static void open(Path realmFolder) {
        SPANS.clear(); pending = null;
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("spans.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try { for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) { Span s = parse(l); if (s != null && SPANS.size() < MAX_SPANS) SPANS.add(s); } }
        catch (Exception e) { System.err.println("[SPANS] " + e); }
    }
    /** {@code S dim ax ay az bx by bz style bulbs}. */
    public static String line(Span s) { return "S " + s.dim + " " + s.ax + " " + s.ay + " " + s.az + " " + s.bx + " " + s.by + " " + s.bz + " " + s.style + " " + s.bulbs; }
    public static Span parse(String l) {
        String[] p = l.trim().split(" ");
        if (p.length < 10 || !p[0].equals("S")) return null;
        try {
            int st = Integer.parseInt(p[8]), bu = Integer.parseInt(p[9]);
            if (st < 0 || st > LIGHTS) return null;
            Span s = new Span(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                    Integer.parseInt(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7]), st, Math.floorMod(bu, BULBS.length));
            return s.length() <= MAX_SPAN + 1e-6 ? s : null;
        } catch (RuntimeException e) { return null; }
    }
    public static void save() {
        if (file == null) return;
        List<String> out = new ArrayList<>();
        for (Span s : SPANS) out.add(line(s));
        try { MarshintineRegionStorage.writeAtomic(file, out); } catch (Exception ex) { System.err.println("[SPANS] " + ex); }
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------------
    static final float[] ROPE_LIGHT = {0.78f, 0.62f, 0.40f}, ROPE_DARK = {0.55f, 0.40f, 0.24f};
    static final float[] LEAD_LIGHT = {0.74f, 0.58f, 0.38f}, LEAD_DARK = {0.42f, 0.30f, 0.18f};
    static final float[] IRON = {0.42f, 0.43f, 0.48f}, COPPER = {0.84f, 0.52f, 0.32f}, CABLE = {0.16f, 0.14f, 0.12f};

    /** Every span near the player, and the half-made one to the player's hand. World modelview current. */
    public static void render(MarshintineGameApp app) {
        if (SPANS.isEmpty() && pending == null) return;
        float L = Math.max(0.3f, MarshintinePassiveMobs.light);
        float t = (float) ((System.nanoTime() % 1_000_000_000_000L) / 1e9);
        float wind = MarshintineRopes.wind;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING);
        int dim = app.veil.dimension;
        for (Span s : SPANS) {
            if (s.dim != dim) continue;
            double mx = (s.ax + s.bx) * 0.5 + 0.5, mz = (s.az + s.bz) * 0.5 + 0.5;
            if (Math.abs(mx - app.px) > 96 || Math.abs(mz - app.pz) > 96) continue;
            int ka = anchorKindCached(app, s.ax, s.ay, s.az), kb = anchorKindCached(app, s.bx, s.by, s.bz);
            double ax = s.ax + 0.5, ay = s.ay + tieHeight(ka), az = s.az + 0.5, bx = s.bx + 0.5, by = s.by + tieHeight(kb), bz = s.bz + 0.5;
            float sway = (float) Math.sin(t * 0.9 + s.ax * 0.37 + s.bz * 0.61) * 0.05f * wind;
            double sag = s.length() * (s.style == IRON_CHAIN || s.style == COPPER_CHAIN ? 0.085 : s.style == LIGHTS ? 0.07 : 0.06);
            switch (s.style) {
                case LIGHTS -> festoon(ax, ay, az, bx, by, bz, sag, sway, s.bulbs, t, L, s.ax * 31 + s.bz * 17);
                case IRON_CHAIN, COPPER_CHAIN -> chain(ax, ay, az, bx, by, bz, sag, sway * 0.4f, s.style == COPPER_CHAIN ? COPPER : IRON, L);
                case ROPE -> rope(ax, ay, az, bx, by, bz, sag, sway, 0.034, ROPE_LIGHT, ROPE_DARK, L);
                default -> rope(ax, ay, az, bx, by, bz, sag, sway, 0.024, LEAD_LIGHT, LEAD_DARK, L);
            }
        }
        if (pending != null) {
            int k = anchorKindCached(app, pending[0], pending[1], pending[2]);
            double hr = Math.toRadians(app.yaw);
            double hx = app.px + Math.cos(hr) * 0.32 + Math.sin(hr) * 0.35, hy = app.py + app.eyeHeight() - 0.55, hz = app.pz + Math.sin(hr) * 0.32 - Math.cos(hr) * 0.35;
            double ax = pending[0] + 0.5, ay = pending[1] + tieHeight(k), az = pending[2] + 0.5;
            double len = Math.sqrt(sq(hx - ax) + sq(hy - ay) + sq(hz - az));
            int st = pending[3];
            if (st == IRON_CHAIN || st == COPPER_CHAIN) chain(ax, ay, az, hx, hy, hz, len * 0.08, 0, st == COPPER_CHAIN ? COPPER : IRON, L);
            else if (st == LIGHTS) festoon(ax, ay, az, hx, hy, hz, len * 0.07, 0, 0, t, L, 7);
            else rope(ax, ay, az, hx, hy, hz, len * 0.06, 0, st == ROPE ? 0.034 : 0.024, st == ROPE ? ROPE_LIGHT : LEAD_LIGHT, st == ROPE ? ROPE_DARK : LEAD_DARK, L);
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }
    /** Render may not read blocks; the kind of each end is remembered from the last check instead (default: a fence). */
    static final Map<Long, Integer> KINDS = new HashMap<>();
    static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF); }
    static int anchorKindCached(MarshintineGameApp app, int x, int y, int z) { Integer k = KINDS.get(key(x, y, z)); return k == null ? 1 : k; }
    /** Refreshes the remembered kinds of the ends near the player (called from the game tick, where reading blocks is fine). */
    public static void rememberEnds(MarshintineGameApp app) {
        int dim = app.veil.dimension;
        for (Span s : SPANS) {
            if (s.dim != dim || Math.abs(s.ax - app.px) > 96 || Math.abs(s.az - app.pz) > 96) continue;
            if (app.chunkWorld.isAreaLoaded(s.ax, s.az, 0)) KINDS.put(key(s.ax, s.ay, s.az), anchorAt(app, s.ax, s.ay, s.az));
            if (app.chunkWorld.isAreaLoaded(s.bx, s.bz, 0)) KINDS.put(key(s.bx, s.by, s.bz), anchorAt(app, s.bx, s.by, s.bz));
        }
        if (pending != null && app.chunkWorld.isAreaLoaded(pending[0], pending[2], 0)) KINDS.put(key(pending[0], pending[1], pending[2]), anchorAt(app, pending[0], pending[1], pending[2]));
        if (KINDS.size() > 20000) KINDS.clear();
    }

    /** A point on the hanging curve, t in 0..1 (a parabola that dips by sag in the middle, nudged sideways by sway). */
    static double[] at(double ax, double ay, double az, double bx, double by, double bz, double sag, float sway, double t) {
        double dip = 4 * t * (1 - t);
        double dx = bx - ax, dz = bz - az, hl = Math.max(1e-6, Math.hypot(dx, dz));
        double sx = -dz / hl, sz = dx / hl;
        return new double[]{ax + dx * t + sx * sway * dip, ay + (by - ay) * t - dip * sag, az + dz * t + sz * sway * dip};
    }
    /**
     * A twisted rope like a lead: a thin square cord of alternating light and dark turns (each face offset by half a
     * turn, so the stripes run round it), following the curve.
     */
    public static void rope(double ax, double ay, double az, double bx, double by, double bz, double sag, float sway, double w, float[] light, float[] dark, float L) {
        double len = Math.sqrt(sq(bx - ax) + sq(by - ay) + sq(bz - az));
        int n = Math.max(6, (int) Math.ceil(len / 0.12));
        glBegin(GL_QUADS);
        double[] p0 = at(ax, ay, az, bx, by, bz, sag, sway, 0);
        for (int i = 0; i < n; i++) {
            double[] p1 = at(ax, ay, az, bx, by, bz, sag, sway, (i + 1) / (double) n);
            double[][] f = frame(p0, p1);
            for (int face = 0; face < 4; face++) {
                boolean lit = ((i + face) & 1) == 0;
                float[] c = lit ? light : dark;
                float sh = (face == 0 ? 1f : face == 2 ? 0.62f : 0.82f) * L;
                glColor3f(c[0] * sh, c[1] * sh, c[2] * sh);
                tubeFace(p0, p1, f, face, w);
            }
            p0 = p1;
        }
        glEnd();
    }
    /** A chain: links turned alternately, each an open loop (two rails and two ends). */
    public static void chain(double ax, double ay, double az, double bx, double by, double bz, double sag, float sway, float[] metal, float L) {
        double len = Math.sqrt(sq(bx - ax) + sq(by - ay) + sq(bz - az));
        int n = Math.max(4, (int) Math.ceil(len / 0.16));
        glBegin(GL_QUADS);
        double[] p0 = at(ax, ay, az, bx, by, bz, sag, sway, 0);
        for (int i = 0; i < n; i++) {
            double[] p1 = at(ax, ay, az, bx, by, bz, sag, sway, (i + 1) / (double) n);
            double[][] f = frame(p0, p1);
            double[] side = i % 2 == 0 ? f[1] : f[2], up = i % 2 == 0 ? f[2] : f[1];
            float sh = (i % 2 == 0 ? 1f : 0.8f) * L;
            glColor3f(metal[0] * sh, metal[1] * sh, metal[2] * sh);
            for (int r = -1; r <= 1; r += 2) {   /* the two rails of the link */
                double[] q0 = add(p0, side, r * 0.035), q1 = add(p1, side, r * 0.035);
                box(q0, q1, side, up, 0.012, 0.012);
            }
            glColor3f(metal[0] * sh * 0.85f, metal[1] * sh * 0.85f, metal[2] * sh * 0.85f);
            box(add(p0, side, -0.035), add(p0, side, 0.035), up, f[0], 0.012, 0.012);   /* its end */
            p0 = p1;
        }
        glEnd();
    }
    /** String lights: a fine dark cable hung with glowing bulbs every two thirds of a block, twinkling gently. */
    public static void festoon(double ax, double ay, double az, double bx, double by, double bz, double sag, float sway, int bulbs, float t, float L, int seed) {
        rope(ax, ay, az, bx, by, bz, sag, sway, 0.012, CABLE, new float[]{0.24f, 0.21f, 0.18f}, L);
        double len = Math.sqrt(sq(bx - ax) + sq(by - ay) + sq(bz - az));
        int n = Math.max(2, (int) Math.round(len / 0.66));
        glBegin(GL_QUADS);
        for (int i = 1; i < n; i++) {
            double[] p = at(ax, ay, az, bx, by, bz, sag, sway, i / (double) n);
            float[] c = bulbColour(bulbs, i + seed);
            float tw = 0.86f + 0.14f * (float) Math.sin(t * 2.3f + i * 1.7f + seed);
            glColor3f(0.2f, 0.18f, 0.16f);
            cube(p[0], p[1] - 0.025, p[2], 0.022, 0.025);                      /* the wee holder */
            glColor3f(Math.min(1f, c[0] * tw), Math.min(1f, c[1] * tw), Math.min(1f, c[2] * tw));   /* lit: no shading */
            cube(p[0], p[1] - 0.095, p[2], 0.045, 0.05);                       /* the bulb */
            glColor3f(Math.min(1f, c[0] * 0.6f + 0.4f), Math.min(1f, c[1] * 0.6f + 0.4f), Math.min(1f, c[2] * 0.6f + 0.4f));
            cube(p[0], p[1] - 0.105, p[2], 0.025, 0.025);                      /* its bright filament */
        }
        glEnd();
    }
    public static float[] bulbColour(int set, int i) {
        float[][] warm = {{1f, 0.78f, 0.42f}, {1f, 0.7f, 0.36f}};
        float[][] rainbow = {{1f, 0.32f, 0.3f}, {1f, 0.66f, 0.2f}, {1f, 0.94f, 0.36f}, {0.42f, 0.92f, 0.42f}, {0.36f, 0.66f, 1f}, {0.78f, 0.46f, 1f}};
        float[][] frost = {{0.7f, 0.88f, 1f}, {0.92f, 0.97f, 1f}};
        float[][] highland = {{0.92f, 0.22f, 0.24f}, {0.3f, 0.78f, 0.44f}, {1f, 0.86f, 0.4f}};
        float[][] rose = {{1f, 0.6f, 0.76f}, {1f, 0.82f, 0.9f}};
        float[][] pick = set == 1 ? rainbow : set == 2 ? frost : set == 3 ? highland : set == 4 ? rose : warm;
        return pick[Math.floorMod(i, pick.length)];
    }

    // ---- geometry helpers -------------------------------------------------------------------------------------------------
    static double[] add(double[] p, double[] d, double k) { return new double[]{p[0] + d[0] * k, p[1] + d[1] * k, p[2] + d[2] * k}; }
    /** {along, side, up} unit vectors for a segment. */
    static double[][] frame(double[] p0, double[] p1) {
        double dx = p1[0] - p0[0], dy = p1[1] - p0[1], dz = p1[2] - p0[2], l = Math.max(1e-9, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double[] a = {dx / l, dy / l, dz / l};
        double[] ref = Math.abs(a[1]) > 0.95 ? new double[]{1, 0, 0} : new double[]{0, 1, 0};
        double[] s = cross(a, ref); double sl = Math.max(1e-9, Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2])); s = new double[]{s[0] / sl, s[1] / sl, s[2] / sl};
        double[] u = cross(s, a);
        return new double[][]{a, s, u};
    }
    static double[] cross(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    static void vtx(double[] p, double[] s, double ks, double[] u, double ku) { glVertex3d(p[0] + s[0] * ks + u[0] * ku, p[1] + s[1] * ks + u[1] * ku, p[2] + s[2] * ks + u[2] * ku); }
    /** One face of a square tube between p0 and p1: 0 top, 1 side, 2 bottom, 3 other side. */
    static void tubeFace(double[] p0, double[] p1, double[][] f, int face, double w) {
        double[] s = f[1], u = f[2];
        switch (face) {
            case 0 -> { vtx(p0, s, -w, u, w); vtx(p0, s, w, u, w); vtx(p1, s, w, u, w); vtx(p1, s, -w, u, w); }
            case 1 -> { vtx(p0, s, w, u, w); vtx(p0, s, w, u, -w); vtx(p1, s, w, u, -w); vtx(p1, s, w, u, w); }
            case 2 -> { vtx(p0, s, w, u, -w); vtx(p0, s, -w, u, -w); vtx(p1, s, -w, u, -w); vtx(p1, s, w, u, -w); }
            default -> { vtx(p0, s, -w, u, -w); vtx(p0, s, -w, u, w); vtx(p1, s, -w, u, w); vtx(p1, s, -w, u, -w); }
        }
    }
    /** A thin bar from p0 to p1 with the given cross-section axes. */
    static void box(double[] p0, double[] p1, double[] s, double[] u, double ws, double wu) {
        double[][] f = {null, s, u};
        for (int face = 0; face < 4; face++) {
            double w = face % 2 == 0 ? wu : ws;
            tubeFace(p0, p1, f, face, Math.max(ws, wu));
        }
    }
    static void cube(double x, double y, double z, double r, double h) {
        double x0 = x - r, x1 = x + r, y0 = y - h, y1 = y + h, z0 = z - r, z1 = z + r;
        glVertex3d(x0, y1, z0); glVertex3d(x0, y1, z1); glVertex3d(x1, y1, z1); glVertex3d(x1, y1, z0);
        glVertex3d(x0, y0, z0); glVertex3d(x1, y0, z0); glVertex3d(x1, y0, z1); glVertex3d(x0, y0, z1);
        glVertex3d(x0, y0, z0); glVertex3d(x0, y1, z0); glVertex3d(x1, y1, z0); glVertex3d(x1, y0, z0);
        glVertex3d(x0, y0, z1); glVertex3d(x1, y0, z1); glVertex3d(x1, y1, z1); glVertex3d(x0, y1, z1);
        glVertex3d(x0, y0, z0); glVertex3d(x0, y0, z1); glVertex3d(x0, y1, z1); glVertex3d(x0, y1, z0);
        glVertex3d(x1, y0, z0); glVertex3d(x1, y1, z0); glVertex3d(x1, y1, z1); glVertex3d(x1, y0, z1);
    }

    /** The Festoon Lights icon: a looping cable with five bulbs. */
    public static int[] iconAt(int id, int S) {
        int[] t = new int[S * S];
        MarshintineLarder.line(t, S, 0.08f, 0.3f, 0.5f, 0.5f, 1.6f / S, 0xFF2A241E);
        MarshintineLarder.line(t, S, 0.5f, 0.5f, 0.92f, 0.3f, 1.6f / S, 0xFF2A241E);
        int[] col = {0xFFFF6A5A, 0xFFFFC040, 0xFF6AE26A, 0xFF5AA8FF, 0xFFC67AFF};
        for (int i = 0; i < 5; i++) {
            float x = 0.16f + i * 0.17f, y = 0.3f + (float) (4 * (x - 0.08) / 0.84 * (1 - (x - 0.08) / 0.84)) * 0.2f;
            MarshintineLarder.disc(t, S, x, y + 0.13f, 0.07f, 0.09f, col[i]);
            MarshintineLarder.disc(t, S, x - 0.02f, y + 0.11f, 0.025f, 0.03f, 0xFFFFFFF0);
        }
        MarshintineSmokeworksArt.outline(t, S);
        return t;
    }
}
