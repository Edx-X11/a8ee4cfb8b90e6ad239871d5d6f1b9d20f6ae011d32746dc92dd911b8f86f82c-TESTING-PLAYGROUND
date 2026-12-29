package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.198 the Skin Workshop: Marshintine's own skin editor, replacing the old wardrobe grid. Paint straight onto a
 * turning 3D figure or onto the flat 64x64 sheet beside it, with a pencil, eraser, fill, colour picker, shading and
 * speckle brushes, mirror painting (left and right together), undo and redo, the outer layer and body parts shown or
 * hidden, and a full colour picker with a Highland palette. Skins use the usual 64x64 layout (classic or slim arms), so
 * skins made elsewhere import and export as they are.
 */
public final class MarshintineSkinWorkshop {
    // ---- the figure ---------------------------------------------------------------------------------------------------
    /** One box of the figure: where it sits (pixels, y up from the feet), its size, and where its faces start on the sheet. */
    public record Box(String part, boolean outer, float x, float y, float z, int w, int h, int d, int u, int v) { }
    public static final String[] PARTS = {"HEAD", "BODY", "ARMS", "LEGS"};
    public static final int F_RIGHT = 0, F_FRONT = 1, F_LEFT = 2, F_BACK = 3, F_TOP = 4, F_BOTTOM = 5;

    /** The twelve boxes (six parts, inner and outer) for classic (4 px) or slim (3 px) arms. */
    public static List<Box> boxes(boolean slim) {
        int aw = slim ? 3 : 4;
        List<Box> b = new ArrayList<>();
        for (int o = 0; o < 2; o++) {
            boolean out = o == 1;
            b.add(new Box("HEAD", out, -4, 24, -4, 8, 8, 8, out ? 32 : 0, 0));
            b.add(new Box("BODY", out, -4, 12, -2, 8, 12, 4, 16, out ? 32 : 16));
            b.add(new Box("ARMS", out, -4 - aw, 12, -2, aw, 12, 4, 40, out ? 32 : 16));        /* the right arm (on the left as you face it) */
            b.add(new Box("ARMS", out, 4, 12, -2, aw, 12, 4, out ? 48 : 32, 48));               /* the left arm */
            b.add(new Box("LEGS", out, -4, 0, -2, 4, 12, 4, 0, out ? 32 : 16));                 /* the right leg */
            b.add(new Box("LEGS", out, 0, 0, -2, 4, 12, 4, out ? 0 : 16, 48));                  /* the left leg */
        }
        return b;
    }
    /** Where face f of a box starts on the sheet, and its width and height there. */
    public static int[] faceRect(Box b, int f) {
        int u = b.u(), v = b.v(), w = b.w(), h = b.h(), d = b.d();
        return switch (f) {
            case F_RIGHT -> new int[]{u, v + d, d, h};
            case F_FRONT -> new int[]{u + d, v + d, w, h};
            case F_LEFT -> new int[]{u + d + w, v + d, d, h};
            case F_BACK -> new int[]{u + d + w + d, v + d, w, h};
            case F_TOP -> new int[]{u + d, v, w, d};
            default -> new int[]{u + d + w, v, w, d};
        };
    }
    /** The 3D corner of a pixel (s, t) on face f, in figure space, for s and t from 0 to the face size. Front faces -z (towards you). */
    static float[] corner(Box b, int f, float s, float t) {
        float x0 = b.x(), y0 = b.y(), z0 = b.z(), w = b.w(), h = b.h(), d = b.d();
        float inflate = b.outer() ? 0.5f : 0f;
        x0 -= inflate; y0 -= inflate; z0 -= inflate; w += 2 * inflate; h += 2 * inflate; d += 2 * inflate;
        int[] r = faceRect(b, f); float fs = s / r[2], ft = t / r[3];
        return switch (f) {
            case F_FRONT -> new float[]{x0 + w * fs, y0 + h * (1 - ft), z0};                  /* seen from outside: sheet left is your left */
            case F_BACK -> new float[]{x0 + w * (1 - fs), y0 + h * (1 - ft), z0 + d};
            case F_RIGHT -> new float[]{x0, y0 + h * (1 - ft), z0 + d * (1 - fs)};             /* the figure's right side (-x): its back edge first */
            case F_LEFT -> new float[]{x0 + w, y0 + h * (1 - ft), z0 + d * fs};
            case F_TOP -> new float[]{x0 + w * fs, y0 + h, z0 + d * (1 - ft)};                 /* the bottom row of the top meets the front */
            default -> new float[]{x0 + w * fs, y0, z0 + d * ft};
        };
    }
    /** The outward normal of a face. */
    static float[] normal(int f) {
        return switch (f) { case F_FRONT -> new float[]{0, 0, -1}; case F_BACK -> new float[]{0, 0, 1}; case F_RIGHT -> new float[]{-1, 0, 0}; case F_LEFT -> new float[]{1, 0, 0}; case F_TOP -> new float[]{0, 1, 0}; default -> new float[]{0, -1, 0}; };
    }

    /** Which box, face and face-pixel a sheet pixel belongs to (null for unused pixels). */
    public static int[][] owners(boolean slim) {
        int[][] own = new int[64 * 64][];
        List<Box> bs = boxes(slim);
        for (int bi = 0; bi < bs.size(); bi++) for (int f = 0; f < 6; f++) {
            int[] r = faceRect(bs.get(bi), f);
            for (int t = 0; t < r[3]; t++) for (int s = 0; s < r[2]; s++) { int x = r[0] + s, y = r[1] + t; if (x < 64 && y < 64) own[y * 64 + x] = new int[]{bi, f, s, t}; }
        }
        return own;
    }

    /** The pixel that mirrors (x, y) across the figure's middle: left arm for right arm, the other side of the face. */
    public static int mirror(int x, int y, boolean slim) {
        int[][] own = owners(slim); int[] o = own[y * 64 + x]; if (o == null) return -1;
        List<Box> bs = boxes(slim); Box b = bs.get(o[0]);
        int pair = o[0];
        for (int i = 0; i < bs.size(); i++) { Box c = bs.get(i); if (i != o[0] && c.part().equals(b.part()) && c.outer() == b.outer() && c.x() == -b.x() - b.w()) pair = i; }
        int f = o[1] == F_RIGHT ? F_LEFT : o[1] == F_LEFT ? F_RIGHT : o[1];
        int[] r = faceRect(bs.get(pair), f);
        int s = r[2] - 1 - o[2];
        return (r[1] + o[3]) * 64 + r[0] + s;
    }

    // ---- the editor's state -------------------------------------------------------------------------------------------
    public enum Tool { PENCIL, ERASER, FILL, PICKER, LIGHTEN, DARKEN, SPECKLE }
    static final String[] TOOL_LABEL = {"PEN", "ERASE", "FILL", "PICK", "LIGHT", "DARK", "SPECK"};
    public Tool tool = Tool.PENCIL;
    public int colour = 0xFF6B4A3A;
    public float hue = 0.06f, sat = 0.45f, val = 0.42f;
    public boolean mirror, showOuter = true, grid = true;
    public final boolean[] showPart = {true, true, true, true};
    public float yaw = -28f, pitch = 14f, zoom = 1f;
    final Deque<int[]> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    public static final int MAX_UNDO = 64;
    public final List<Integer> recent = new ArrayList<>();
    /** A Highland palette: peat and heather, moss and slate, tartan reds and greens, skin tones, wool and loch blue. */
    public static final int[] PALETTE = {0xFF2B1D16, 0xFF5A3A28, 0xFF8A5A3C, 0xFFC08A62, 0xFFE8C2A0, 0xFFF4DCC8, 0xFF7A4E8C, 0xFFB07AC0,
            0xFF2F4A2A, 0xFF557A3A, 0xFF8EAA5C, 0xFF3A4048, 0xFF6C7480, 0xFFB8BEC6, 0xFFF2EEE6, 0xFF101014,
            0xFF8C1C24, 0xFFC8343C, 0xFF1C3C6C, 0xFF3C78B4, 0xFF2C5C3C, 0xFFD8A838, 0xFFF4D060, 0xFFE07AA8};
    boolean dragging, rotating, strokeOpen;
    double lastMx, lastMy; int hoverPixel = -1;

    BufferedImage img(BetaMenuSystem ui) { return ui.skinImg; }

    // ---- painting -----------------------------------------------------------------------------------------------------
    void beginStroke(BufferedImage im) { if (strokeOpen) return; undo.push(snapshot(im)); while (undo.size() > MAX_UNDO) undo.removeLast(); redo.clear(); strokeOpen = true; }
    static int[] snapshot(BufferedImage im) { return im.getRGB(0, 0, 64, 64, null, 0, 64); }
    public void undo(BufferedImage im) { if (undo.isEmpty()) return; redo.push(snapshot(im)); im.setRGB(0, 0, 64, 64, undo.pop(), 0, 64); }
    public void redo(BufferedImage im) { if (redo.isEmpty()) return; undo.push(snapshot(im)); im.setRGB(0, 0, 64, 64, redo.pop(), 0, 64); }

    /** Applies the tool at one sheet pixel (and its mirror when mirroring). */
    public void apply(BufferedImage im, int p, boolean slim) {
        if (p < 0 || p >= 64 * 64) return;
        if (tool == Tool.PICKER) { int c = im.getRGB(p % 64, p / 64); if ((c >>> 24) != 0) setColour(c); tool = Tool.PENCIL; return; }
        beginStroke(im);
        if (tool == Tool.FILL) { fill(im, p, slim); if (mirror) { int m = mirror(p % 64, p / 64, slim); if (m >= 0 && m != p) fill(im, m, slim); } return; }
        paint(im, p);
        if (mirror) { int m = mirror(p % 64, p / 64, slim); if (m >= 0 && m != p) paint(im, m); }
    }
    void paint(BufferedImage im, int p) {
        int x = p % 64, y = p / 64, c = im.getRGB(x, y);
        int out = switch (tool) {
            case ERASER -> 0;
            case LIGHTEN -> (c >>> 24) == 0 ? c : shade(c, 1.08f);
            case DARKEN -> (c >>> 24) == 0 ? c : shade(c, 0.92f);
            case SPECKLE -> shade(colour, 0.86f + (float) (((x * 73 + y * 151 + System.nanoTime() / 1000) % 29) / 29.0 * 0.28));
            default -> colour;
        };
        im.setRGB(x, y, out);
    }
    /** Fills the face region of one colour that p is on (a fill never runs onto another face or part). */
    public void fill(BufferedImage im, int p, boolean slim) {
        int[][] own = owners(slim); int[] o = own[p]; if (o == null) return;
        List<Box> bs = boxes(slim); int[] r = faceRect(bs.get(o[0]), o[1]);
        int target = im.getRGB(p % 64, p / 64); if (target == colour) return;
        Deque<Integer> q = new ArrayDeque<>(); q.add(p); Set<Integer> seen = new HashSet<>();
        while (!q.isEmpty()) {
            int c = q.poll(); if (!seen.add(c)) continue;
            int x = c % 64, y = c / 64;
            if (x < r[0] || x >= r[0] + r[2] || y < r[1] || y >= r[1] + r[3] || im.getRGB(x, y) != target) continue;
            im.setRGB(x, y, colour);
            q.add(c + 1); q.add(c - 1); q.add(c + 64); q.add(c - 64);
        }
    }
    static int shade(int c, float k) {
        int r = Math.min(255, Math.round(((c >> 16) & 255) * k)), g = Math.min(255, Math.round(((c >> 8) & 255) * k)), b = Math.min(255, Math.round((c & 255) * k));
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
    public void setColour(int c) {
        colour = c | 0xFF000000;
        float[] hsv = java.awt.Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, null); hue = hsv[0]; sat = hsv[1]; val = hsv[2];
        recent.remove(Integer.valueOf(colour)); recent.add(0, colour); while (recent.size() > 8) recent.remove(recent.size() - 1);
    }
    void fromHsv() { colour = 0xFF000000 | (java.awt.Color.HSBtoRGB(hue, sat, val) & 0xFFFFFF); }

    /** A fresh skin to paint over: plain clothes in Highland colours, so the parts are easy to see. */
    public static void blank(BufferedImage im, boolean slim) {
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) im.setRGB(x, y, 0);
        for (Box b : boxes(slim)) {
            if (b.outer()) continue;
            int base = switch (b.part()) { case "HEAD" -> 0xFFE0B494; case "BODY" -> 0xFF2C5C3C; case "ARMS" -> 0xFFE0B494; default -> 0xFF3A4048; };
            for (int f = 0; f < 6; f++) { int[] r = faceRect(b, f); for (int t = 0; t < r[3]; t++) for (int s = 0; s < r[2]; s++) im.setRGB(r[0] + s, r[1] + t, shade(base, 0.94f + ((s * 7 + t * 13) % 5) * 0.03f)); }
        }
        int[] hr = faceRect(boxes(slim).get(0), F_TOP); for (int t = 0; t < hr[3]; t++) for (int s = 0; s < hr[2]; s++) im.setRGB(hr[0] + s, hr[1] + t, 0xFF5A3A28);   /* hair on top */
        int[] fr = faceRect(boxes(slim).get(0), F_FRONT); im.setRGB(fr[0] + 2, fr[1] + 4, 0xFF1C3C6C); im.setRGB(fr[0] + 5, fr[1] + 4, 0xFF1C3C6C);   /* two eyes */
        for (int s = 0; s < 8; s++) im.setRGB(fr[0] + s, fr[1], 0xFF5A3A28);
    }

    // ---- layout -------------------------------------------------------------------------------------------------------
    int[] view3d(int w, int h) { int x0 = 20, y0 = 70, x1 = Math.max(360, w / 2 - 40), y1 = h - 70; return new int[]{x0, y0, x1, y1}; }
    int sheetCell(int w, int h) { return Math.max(3, Math.min(7, Math.min((w / 2 - 220) / 64, (h - 280) / 64))); }
    int[] sheetAt(int w, int h) { int c = sheetCell(w, h); int x = w / 2 - 10, y = 70; return new int[]{x, y, c}; }

    /** The figure's pixel faces as they are drawn now, for drawing back to front and for picking. */
    record Quad(int pixel, float[] sx, float[] sy, float depth, float light) { }
    List<Quad> project(BetaMenuSystem ui, int w, int h, boolean slim) {
        int[] v = view3d(w, h); float cx = (v[0] + v[2]) / 2f, cy = (v[1] + v[3]) / 2f;
        float scale = Math.min(v[2] - v[0], v[3] - v[1]) / 44f * zoom;
        double cyw = Math.cos(Math.toRadians(yaw)), syw = Math.sin(Math.toRadians(yaw)), cp = Math.cos(Math.toRadians(pitch)), sp = Math.sin(Math.toRadians(pitch));
        List<Quad> out = new ArrayList<>(4000);
        BufferedImage im = img(ui);
        List<Box> bs = boxes(slim);
        for (Box b : bs) {
            if (b.outer() && !showOuter) continue;
            int pi = Arrays.asList(PARTS).indexOf(b.part()); if (pi >= 0 && !showPart[pi]) continue;
            for (int f = 0; f < 6; f++) {
                float[] n = normal(f);
                double nx = n[0] * cyw + n[2] * syw, nz0 = -n[0] * syw + n[2] * cyw, ny = n[1] * cp - nz0 * sp, nz = n[1] * sp + nz0 * cp;
                if (nz > 0.02 && !b.outer()) continue;   /* faces turned away (the outer layer keeps them: you see through its gaps) */
                float light = (float) (0.62 + 0.38 * Math.max(0, -nz * 0.7 + ny * 0.3));
                int[] r = faceRect(b, f);
                for (int t = 0; t < r[3]; t++) for (int s = 0; s < r[2]; s++) {
                    int px = r[0] + s, py = r[1] + t; if (px >= 64 || py >= 64) continue;
                    if (b.outer() && (im == null || (im.getRGB(px, py) >>> 24) == 0)) continue;   /* clear outer pixels aren't there */
                    float[] xs = new float[4], ys = new float[4]; float dz = 0;
                    float[][] c = {corner(b, f, s, t), corner(b, f, s + 1, t), corner(b, f, s + 1, t + 1), corner(b, f, s, t + 1)};
                    for (int k = 0; k < 4; k++) {
                        double x = c[k][0], y = c[k][1] - 16, z = c[k][2];
                        double x1 = x * cyw + z * syw, z1 = -x * syw + z * cyw, y1 = y * cp - z1 * sp, z2 = y * sp + z1 * cp;
                        xs[k] = (float) (cx + x1 * scale); ys[k] = (float) (cy - y1 * scale); dz += (float) z2;
                    }
                    if (b.outer() && nz > 0.02) dz += 1000;   /* far-side outer pixels drawn first */
                    out.add(new Quad(py * 64 + px, xs, ys, dz / 4, light));
                }
            }
        }
        out.sort((a, bq) -> Float.compare(bq.depth(), a.depth()));
        return out;
    }
    /** The sheet pixel under the mouse on the figure (the nearest face), or -1. */
    int pick3d(BetaMenuSystem ui, double mx, double my, int w, int h, boolean slim) {
        List<Quad> qs = project(ui, w, h, slim);
        for (int i = qs.size() - 1; i >= 0; i--) { Quad q = qs.get(i); if (inside(q.sx(), q.sy(), (float) mx, (float) my)) return q.pixel(); }
        return -1;
    }
    static boolean inside(float[] xs, float[] ys, float px, float py) {
        boolean in = false;
        for (int i = 0, j = 3; i < 4; j = i++) if ((ys[i] > py) != (ys[j] > py) && px < (xs[j] - xs[i]) * (py - ys[i]) / (ys[j] - ys[i]) + xs[i]) in = !in;
        return in;
    }
    int pickSheet(double mx, double my, int w, int h) {
        int[] s = sheetAt(w, h); int x = (int) Math.floor((mx - s[0]) / s[2]), y = (int) Math.floor((my - s[1]) / s[2]);
        return x >= 0 && x < 64 && y >= 0 && y < 64 ? y * 64 + x : -1;
    }

    // ---- drawing ------------------------------------------------------------------------------------------------------
    public void render(BetaMenuSystem ui, int w, int h) {
        if (gallery) { renderGallery(ui, w, h); return; }   /* v0.1.204 */
        BufferedImage im = img(ui); boolean slim = ui.slimArms;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        ui.drawText(20, 20, "SKIN WORKSHOP", 2.4f, 0.96f, 0.45f, 0.71f);
        String fname = ui.skinFile != null ? ui.skinFile.getFileName().toString().toUpperCase() : "DEFAULT_SKIN.PNG";
        ui.drawText(20, 48, fname + " (" + (ui.selectedSkinIdx + 1) + "/" + Math.max(1, ui.skinList.size()) + ")   " + (slim ? "SLIM ARMS" : "CLASSIC ARMS"), 1.3f, 0.72f, 0.65f, 0.77f);
        int[] v = view3d(w, h);
        fillRect(v[0], v[1], v[2] - v[0], v[3] - v[1], 0.08f, 0.07f, 0.11f, 0.95f);
        stroke(v[0], v[1], v[2] - v[0], v[3] - v[1], 0.96f, 0.45f, 0.71f);
        /* a soft floor shadow */
        float fcx = (v[0] + v[2]) / 2f, fcy = (v[1] + v[3]) / 2f + Math.min(v[2] - v[0], v[3] - v[1]) / 44f * zoom * 16;
        glBegin(GL_TRIANGLE_FAN); glColor4f(0, 0, 0, 0.35f); glVertex2f(fcx, fcy); glColor4f(0, 0, 0, 0f);
        for (int k = 0; k <= 32; k++) { double a = k * Math.PI * 2 / 32; glVertex2f(fcx + (float) Math.cos(a) * 90 * zoom, fcy + (float) Math.sin(a) * 22 * zoom); }
        glEnd();
        if (im != null) {
            glBegin(GL_QUADS);
            for (Quad q : project(ui, w, h, slim)) {
                int c = im.getRGB(q.pixel() % 64, q.pixel() / 64);
                if ((c >>> 24) == 0) { if (!showOuter) continue; c = 0x30FFFFFF; }
                float k = q.pixel() == hoverPixel ? 1.25f : q.light();
                glColor4f(Math.min(1, ((c >> 16) & 255) / 255f * k), Math.min(1, ((c >> 8) & 255) / 255f * k), Math.min(1, (c & 255) / 255f * k), ((c >>> 24) & 255) / 255f);
                for (int i = 0; i < 4; i++) glVertex2f(q.sx()[i], q.sy()[i]);
            }
            glEnd();
        }
        ui.drawText(v[0] + 8, v[3] - 18, "RIGHT-DRAG OR DRAG THE BACKGROUND TO TURN, WHEEL TO ZOOM", 1.0f, 0.55f, 0.52f, 0.62f);
        /* the flat sheet */
        int[] s = sheetAt(w, h); int cell = s[2];
        fillRect(s[0] - 2, s[1] - 2, 64 * cell + 4, 64 * cell + 4, 0.07f, 0.06f, 0.09f, 1f);
        int[][] own = owners(slim);
        glBegin(GL_QUADS);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            boolean used = own[y * 64 + x] != null;
            int c = im == null ? 0 : im.getRGB(x, y);
            float r, g, b, a;
            if ((c >>> 24) == 0) { boolean chk = ((x + y) & 1) == 0; float k = used ? (chk ? 0.22f : 0.18f) : 0.09f; r = g = b = k; a = 1f; }
            else { r = ((c >> 16) & 255) / 255f; g = ((c >> 8) & 255) / 255f; b = (c & 255) / 255f; a = 1f; }
            if (y * 64 + x == hoverPixel) { r = Math.min(1, r + 0.3f); g = Math.min(1, g + 0.3f); b = Math.min(1, b + 0.3f); }
            glColor4f(r, g, b, a);
            float x0 = s[0] + x * cell, y0 = s[1] + y * cell;
            glVertex2f(x0, y0); glVertex2f(x0 + cell, y0); glVertex2f(x0 + cell, y0 + cell); glVertex2f(x0, y0 + cell);
        }
        glEnd();
        if (grid && cell >= 5) {   /* face outlines on the sheet */
            for (Box b : boxes(slim)) for (int f = 0; f < 6; f++) { int[] r = faceRect(b, f); stroke(s[0] + r[0] * cell, s[1] + r[1] * cell, r[2] * cell, r[3] * cell, 0.42f, 0.36f, 0.48f); }
        }
        stroke(s[0] - 2, s[1] - 2, 64 * cell + 4, 64 * cell + 4, 0.96f, 0.45f, 0.71f);
        /* tools, colours and buttons */
        int bx = s[0], by = s[1] + 64 * cell + 12;
        Tool[] tools = Tool.values();
        int tw = Math.max(60, (64 * cell) / tools.length - 4);
        for (int i = 0; i < tools.length; i++) { boolean on = tools[i] == tool; ui.drawButton(bx + i * (tw + 4), by, tw, 26, TOOL_LABEL[i], true); if (on) stroke(bx + i * (tw + 4) - 2, by - 2, tw + 4, 30, 1f, 0.86f, 0.4f); }
        by += 34;
        /* the colour picker: a saturation-value square and a hue bar */
        int sq = 96;
        glBegin(GL_QUADS);
        for (int j = 0; j < 24; j++) for (int i = 0; i < 24; i++) {
            int c = java.awt.Color.HSBtoRGB(hue, i / 23f, 1 - j / 23f);
            glColor3f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
            float x0 = bx + i * 4, y0 = by + j * 4; glVertex2f(x0, y0); glVertex2f(x0 + 4, y0); glVertex2f(x0 + 4, y0 + 4); glVertex2f(x0, y0 + 4);
        }
        for (int j = 0; j < 48; j++) { int c = java.awt.Color.HSBtoRGB(j / 47f, 1, 1); glColor3f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f); float y0 = by + j * 2; glVertex2f(bx + sq + 6, y0); glVertex2f(bx + sq + 22, y0); glVertex2f(bx + sq + 22, y0 + 2); glVertex2f(bx + sq + 6, y0 + 2); }
        glEnd();
        stroke(bx + sat * sq - 3, by + (1 - val) * sq - 3, 6, 6, 1, 1, 1);
        stroke(bx + sq + 4, by + hue * sq - 2, 20, 4, 1, 1, 1);
        fillRect(bx + sq + 30, by, 40, 40, ((colour >> 16) & 255) / 255f, ((colour >> 8) & 255) / 255f, (colour & 255) / 255f, 1f);
        stroke(bx + sq + 30, by, 40, 40, 0.96f, 0.45f, 0.71f);
        ui.drawText(bx + sq + 30, by + 46, String.format("#%06X", colour & 0xFFFFFF), 1.0f, 0.82f, 0.8f, 0.86f);
        int px0 = bx + sq + 80;
        for (int i = 0; i < PALETTE.length; i++) { int c = PALETTE[i]; int x = px0 + (i % 8) * 22, y = by + (i / 8) * 22; fillRect(x, y, 20, 20, ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, 1f); if (c == colour) stroke(x - 1, y - 1, 22, 22, 1, 1, 1); }
        for (int i = 0; i < recent.size(); i++) { int c = recent.get(i); int x = px0 + i * 22, y = by + 74; fillRect(x, y, 20, 16, ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, 1f); }
        ui.drawText(px0, by + 94, "RECENT", 0.9f, 0.55f, 0.52f, 0.62f);
        /* toggles and file buttons, in a column at the right */
        int cx = s[0] + 64 * cell + 14, cy = s[1];
        for (String[] b : buttons(ui)) { ui.drawButton(cx, cy, Math.min(180, w - cx - 8), 24, b[0], true); cy += 28; }
        ui.drawButton(w / 2 - 160, h - 50, 320, 34, "SAVE AND DONE", true);
        ui.drawText(20, h - 40, "CTRL+Z UNDO  CTRL+Y REDO  M MIRROR  O OUTER LAYER  1-7 TOOLS", 1.0f, 0.55f, 0.52f, 0.62f);
    }
    String[][] buttons(BetaMenuSystem ui) {
        return new String[][]{{"MIRROR: " + (mirror ? "ON" : "OFF"), "mirror"}, {"OUTER: " + (showOuter ? "SHOWN" : "HIDDEN"), "outer"},
                {(showPart[0] ? "HEAD" : "head") + " | " + (showPart[1] ? "BODY" : "body"), "hb"}, {(showPart[2] ? "ARMS" : "arms") + " | " + (showPart[3] ? "LEGS" : "legs"), "al"},
                {"ARMS: " + (ui.slimArms ? "SLIM" : "CLASSIC"), "arms"}, {"UNDO (" + undo.size() + ")", "undo"}, {"REDO (" + redo.size() + ")", "redo"},
                {"< PREV | NEXT >", "cycle"}, {"NEW BLANK", "blank"}, {"IMPORT PNG", "import"}, {"SAVE A COPY", "copy"}};
    }

    // ---- the gallery (v0.1.204) -------------------------------------------------------------------------------------
    /** The wardrobe opens on a gallery of every skin in skins/; the workshop edits the one picked (or a new one). */
    public boolean gallery = true;
    int galleryPage, gallerySel = -1;
    final Map<java.nio.file.Path, BufferedImage> thumbs = new HashMap<>();
    public static final int PER_PAGE = 10;

    /** Opening the wardrobe: back to the gallery, the worn skin picked. */
    public void openGallery(BetaMenuSystem ui) {
        gallery = true; thumbs.clear(); ui.refreshSkinList();
        gallerySel = ui.selectedSkinIdx; galleryPage = gallerySel / PER_PAGE;
    }
    BufferedImage thumb(java.nio.file.Path p) {
        return thumbs.computeIfAbsent(p, q -> { try { return java.nio.file.Files.exists(q) ? javax.imageio.ImageIO.read(q.toFile()) : null; } catch (Exception e) { return null; } });
    }
    /** A skin seen from the front, flat: legs, body, arms and head, with their outer layers. */
    static final int[][] FRONT = {   /* {u, v, w, h, screen x, screen y} in skin pixels; then the outer layers */
            {4, 20, 4, 12, 4, 20}, {20, 52, 4, 12, 8, 20}, {20, 20, 8, 12, 4, 8}, {44, 20, 4, 12, 0, 8}, {36, 52, 4, 12, 12, 8}, {8, 8, 8, 8, 4, 0},
            {4, 36, 4, 12, 4, 20}, {4, 52, 4, 12, 8, 20}, {20, 36, 8, 12, 4, 8}, {44, 36, 4, 12, 0, 8}, {52, 52, 4, 12, 12, 8}, {40, 8, 8, 8, 4, 0}};
    static void drawFront(BufferedImage im, float x, float y, float px) {
        if (im == null) return;
        glBegin(GL_QUADS);
        for (int[] f : FRONT) for (int j = 0; j < f[3]; j++) for (int i = 0; i < f[2]; i++) {
            int u = f[0] + i, v = f[1] + j;
            if (u >= im.getWidth() || v >= im.getHeight()) continue;
            int c = im.getRGB(u, v);
            if ((c >>> 24) < 16) continue;
            glColor4f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, 1f);
            float sx = x + (f[4] + i) * px, sy = y + (f[5] + j) * px;
            glVertex2f(sx, sy); glVertex2f(sx + px, sy); glVertex2f(sx + px, sy + px); glVertex2f(sx, sy + px);
        }
        glEnd();
    }
    /** Card i on this page: {x, y, w, h}. */
    static int[] card(int i, int w, int h) {
        int cols = 5, cw = Math.min(170, (w - 120) / cols), ch = (int) (cw * 1.45f);
        int gx = (w - cols * cw) / 2, gy = 86;
        return new int[]{gx + (i % cols) * cw + 6, gy + (i / cols) * (ch + 10), cw - 12, ch};
    }
    static String[] buttons() { return new String[]{"WEAR", "EDIT", "NEW SKIN", "IMPORT PNG", "DONE"}; }
    static int[] button(int k, int w, int h) { int bw = 150, gap = 10, total = 5 * bw + 4 * gap; return new int[]{(w - total) / 2 + k * (bw + gap), h - 56, bw, 36}; }

    void renderGallery(BetaMenuSystem ui, int w, int h) {
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        ui.drawText(20, 20, "SKIN WARDROBE", 2.4f, 0.96f, 0.45f, 0.71f);
        ui.drawText(20, 50, "PICK A SKIN TO WEAR OR EDIT, OR MAKE A NEW ONE", 1.3f, 0.72f, 0.65f, 0.77f);
        int n = ui.skinList.size(), pages = Math.max(1, (n + PER_PAGE - 1) / PER_PAGE);
        galleryPage = Math.max(0, Math.min(galleryPage, pages - 1));
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = galleryPage * PER_PAGE + i;
            if (idx >= n) break;
            java.nio.file.Path p = ui.skinList.get(idx);
            int[] c = card(i, w, h);
            boolean sel = idx == gallerySel, worn = idx == ui.selectedSkinIdx;
            fillRect(c[0], c[1], c[2], c[3], sel ? 0.22f : 0.12f, sel ? 0.14f : 0.1f, sel ? 0.26f : 0.15f, 0.95f);
            stroke(c[0], c[1], c[2], c[3], sel ? 0.96f : 0.36f, sel ? 0.45f : 0.3f, sel ? 0.71f : 0.44f);
            float px = Math.min((c[2] - 20) / 16f, (c[3] - 44) / 32f);
            drawFront(thumb(p), c[0] + (c[2] - 16 * px) / 2f, c[1] + 10, px);
            String name = p.getFileName().toString().replaceAll("(?i)\\.png$", "").replace('_', ' ').toUpperCase(Locale.ROOT);
            if (name.length() > 16) name = name.substring(0, 15) + "~";
            ui.drawText(c[0] + 8, c[1] + c[3] - 30, name, 1.0f, 0.95f, 0.92f, 0.96f);
            if (worn) ui.drawText(c[0] + 8, c[1] + c[3] - 15, "WORN", 1.0f, 0.55f, 0.95f, 0.6f);
        }
        if (pages > 1) {
            ui.drawText(w / 2 - 60, h - 92, "PAGE " + (galleryPage + 1) + " / " + pages, 1.2f, 0.8f, 0.76f, 0.84f);
            fillRect(20, h / 2 - 20, 36, 40, 0.18f, 0.12f, 0.22f, 0.9f); ui.drawText(30, h / 2 - 8, "<", 2f, 1f, 1f, 1f);
            fillRect(w - 56, h / 2 - 20, 36, 40, 0.18f, 0.12f, 0.22f, 0.9f); ui.drawText(w - 46, h / 2 - 8, ">", 2f, 1f, 1f, 1f);
        }
        String[] b = buttons();
        for (int k = 0; k < b.length; k++) {
            int[] r = button(k, w, h);
            boolean off = (k == 0 || k == 1) && (gallerySel < 0 || gallerySel >= n);
            fillRect(r[0], r[1], r[2], r[3], off ? 0.1f : 0.2f, off ? 0.09f : 0.13f, off ? 0.12f : 0.24f, 0.95f);
            stroke(r[0], r[1], r[2], r[3], off ? 0.3f : 0.96f, off ? 0.28f : 0.45f, off ? 0.32f : 0.71f);
            ui.drawText(r[0] + (r[2] - b[k].length() * 9) / 2, r[1] + 12, b[k], 1.2f, off ? 0.5f : 1f, off ? 0.48f : 0.96f, off ? 0.52f : 0.98f);
        }
    }
    /** A press on the gallery. True when the wardrobe closes. */
    boolean clickGallery(BetaMenuSystem ui, double mx, double my, int w, int h) {
        int n = ui.skinList.size(), pages = Math.max(1, (n + PER_PAGE - 1) / PER_PAGE);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = galleryPage * PER_PAGE + i; if (idx >= n) break;
            int[] c = card(i, w, h);
            if (mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + c[3]) {
                if (idx == gallerySel) { wear(ui, idx); return false; }   /* a second click wears it */
                gallerySel = idx; return false;
            }
        }
        if (pages > 1 && my >= h / 2 - 20 && my < h / 2 + 20) {
            if (mx >= 20 && mx < 56) { galleryPage = Math.floorMod(galleryPage - 1, pages); return false; }
            if (mx >= w - 56 && mx < w - 20) { galleryPage = Math.floorMod(galleryPage + 1, pages); return false; }
        }
        for (int k = 0; k < 5; k++) {
            int[] r = button(k, w, h);
            if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) continue;
            boolean have = gallerySel >= 0 && gallerySel < n;
            switch (k) {
                case 0 -> { if (have) wear(ui, gallerySel); }
                case 1 -> { if (have) { wear(ui, gallerySel); edit(); } }
                case 2 -> { newSkin(ui); edit(); }
                case 3 -> { ui.importSkinPng(); thumbs.clear(); gallerySel = ui.selectedSkinIdx; galleryPage = gallerySel / PER_PAGE; }
                default -> { return true; }
            }
            return false;
        }
        return false;
    }
    void wear(BetaMenuSystem ui, int idx) { ui.selectedSkinIdx = idx; ui.skinFile = ui.skinList.get(idx); ui.loadSkinSheet(); }
    void edit() { gallery = false; undo.clear(); redo.clear(); }
    /** A new skin: a plain starting figure, saved as skins/my_skin_N.png, picked and worn. */
    public void newSkin(BetaMenuSystem ui) {
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        blank(im, ui.slimArms);
        int k = 1; java.nio.file.Path p;
        do p = ui.skinsDir.resolve("my_skin_" + k++ + ".png"); while (java.nio.file.Files.exists(p) && k < 10000);
        try { java.nio.file.Files.createDirectories(ui.skinsDir); javax.imageio.ImageIO.write(im, "PNG", p.toFile()); } catch (Exception ignored) { }
        ui.refreshSkinList(); thumbs.clear();
        int idx = Math.max(0, ui.skinList.indexOf(p));
        wear(ui, idx); gallerySel = idx; galleryPage = idx / PER_PAGE;
    }

    // ---- input --------------------------------------------------------------------------------------------------------
    /** A press. Returns true when the workshop closes (SAVE AND DONE). */
    public boolean click(BetaMenuSystem ui, double mx, double my, int w, int h, boolean right) {
        if (gallery) return clickGallery(ui, mx, my, w, h);   /* v0.1.204 */
        BufferedImage im = img(ui); boolean slim = ui.slimArms;
        lastMx = mx; lastMy = my; strokeOpen = false;
        if (mx >= w / 2 - 160 && mx < w / 2 + 160 && my >= h - 50 && my < h - 16) { ui.saveSkinSheet(); thumbs.clear(); gallery = true; return false; }   /* v0.1.204: save, and back to the gallery */
        int[] v = view3d(w, h);
        if (mx >= v[0] && mx < v[2] && my >= v[1] && my < v[3]) {
            int p = right ? -1 : pick3d(ui, mx, my, w, h, slim);
            if (p >= 0 && im != null) { apply(im, p, slim); dragging = true; } else rotating = true;
            return false;
        }
        int sp = pickSheet(mx, my, w, h);
        if (sp >= 0 && im != null && !right) { apply(im, sp, slim); dragging = true; return false; }
        int[] s = sheetAt(w, h); int cell = s[2]; int bx = s[0], by = s[1] + 64 * cell + 12;
        Tool[] tools = Tool.values(); int tw = Math.max(60, (64 * cell) / tools.length - 4);
        for (int i = 0; i < tools.length; i++) if (mx >= bx + i * (tw + 4) && mx < bx + i * (tw + 4) + tw && my >= by && my < by + 26) { tool = tools[i]; return false; }
        by += 34; int sq = 96;
        if (mx >= bx && mx < bx + sq && my >= by && my < by + sq) { sat = (float) ((mx - bx) / sq); val = 1 - (float) ((my - by) / sq); fromHsv(); dragging = false; pickingColour = 1; return false; }
        if (mx >= bx + sq + 6 && mx < bx + sq + 22 && my >= by && my < by + sq) { hue = (float) ((my - by) / sq); fromHsv(); pickingColour = 2; return false; }
        int px0 = bx + sq + 80;
        for (int i = 0; i < PALETTE.length; i++) { int x = px0 + (i % 8) * 22, y = by + (i / 8) * 22; if (mx >= x && mx < x + 20 && my >= y && my < y + 20) { setColour(PALETTE[i]); if (tool == Tool.ERASER || tool == Tool.PICKER) tool = Tool.PENCIL; return false; } }
        for (int i = 0; i < recent.size(); i++) { int x = px0 + i * 22, y = by + 74; if (mx >= x && mx < x + 20 && my >= y && my < y + 16) { setColour(recent.get(i)); return false; } }
        int cx = s[0] + 64 * cell + 14, cy = s[1], bw = Math.min(180, w - cx - 8);
        for (String[] b : buttons(ui)) {
            if (mx >= cx && mx < cx + bw && my >= cy && my < cy + 24) {
                switch (b[1]) {
                    case "mirror" -> mirror = !mirror;
                    case "outer" -> showOuter = !showOuter;
                    case "hb" -> { if (mx < cx + bw / 2) showPart[0] = !showPart[0]; else showPart[1] = !showPart[1]; }
                    case "al" -> { if (mx < cx + bw / 2) showPart[2] = !showPart[2]; else showPart[3] = !showPart[3]; }
                    case "arms" -> ui.slimArms = !ui.slimArms;
                    case "undo" -> { if (im != null) undo(im); }
                    case "redo" -> { if (im != null) redo(im); }
                    case "cycle" -> { ui.saveSkinSheet(); ui.cycleSkin(mx < cx + bw / 2 ? -1 : 1); undo.clear(); redo.clear(); }
                    case "blank" -> { if (im != null) { beginStroke(im); strokeOpen = false; blank(im, ui.slimArms); } }
                    case "import" -> { ui.importSkinPng(); undo.clear(); redo.clear(); }
                    case "copy" -> ui.saveSkinCopy();
                    default -> { }
                }
                return false;
            }
            cy += 28;
        }
        return false;
    }
    int pickingColour;
    /** Mouse moved with a button held: paint along, turn the figure, or slide the colour picker. */
    public void drag(BetaMenuSystem ui, double mx, double my, int w, int h, boolean right) {
        if (gallery) return;
        BufferedImage im = img(ui); boolean slim = ui.slimArms;
        if (pickingColour != 0) {
            int[] s = sheetAt(w, h); int bx = s[0], by = s[1] + 64 * s[2] + 46, sq = 96;
            if (pickingColour == 1) { sat = (float) Math.max(0, Math.min(1, (mx - bx) / sq)); val = 1 - (float) Math.max(0, Math.min(1, (my - by) / sq)); }
            else hue = (float) Math.max(0, Math.min(0.999, (my - by) / sq));
            fromHsv(); return;
        }
        if (rotating || right) { yaw += (float) (mx - lastMx) * 0.8f; pitch = Math.max(-80, Math.min(80, pitch + (float) (my - lastMy) * 0.6f)); lastMx = mx; lastMy = my; return; }
        if (dragging && im != null && tool != Tool.FILL && tool != Tool.PICKER) {
            int[] v = view3d(w, h);
            int p = mx >= v[0] && mx < v[2] && my >= v[1] && my < v[3] ? pick3d(ui, mx, my, w, h, slim) : pickSheet(mx, my, w, h);
            if (p >= 0) apply(im, p, slim);
        }
        lastMx = mx; lastMy = my;
    }
    public void release(BetaMenuSystem ui) {
        if (pickingColour != 0) { setColour(colour); pickingColour = 0; }
        if (dragging && strokeOpen) ui.saveSkinSheet();
        dragging = rotating = false; strokeOpen = false;
    }
    /** Hover: which pixel the mouse is over, lit up on both views. */
    public void hover(BetaMenuSystem ui, double mx, double my, int w, int h) {
        if (gallery) return;
        int[] v = view3d(w, h);
        hoverPixel = mx >= v[0] && mx < v[2] && my >= v[1] && my < v[3] ? pick3d(ui, mx, my, w, h, ui.slimArms) : pickSheet(mx, my, w, h);
    }
    public void scroll(double dy) { if (gallery) { galleryPage += dy > 0 ? -1 : 1; return; } zoom = Math.max(0.5f, Math.min(3f, zoom * (dy > 0 ? 1.1f : 1 / 1.1f))); }
    public void key(BetaMenuSystem ui, int key, boolean ctrl) {
        if (gallery) { if (key == GLFW_KEY_LEFT) galleryPage--; else if (key == GLFW_KEY_RIGHT) galleryPage++; return; }
        BufferedImage im = img(ui); if (im == null) return;
        if (ctrl && key == GLFW_KEY_Z) undo(im);
        else if (ctrl && key == GLFW_KEY_Y) redo(im);
        else if (key == GLFW_KEY_M) mirror = !mirror;
        else if (key == GLFW_KEY_O) showOuter = !showOuter;
        else if (key >= GLFW_KEY_1 && key <= GLFW_KEY_7) tool = Tool.values()[key - GLFW_KEY_1];
    }

    static void fillRect(float x, float y, float w, float h, float r, float g, float b, float a) {
        glDisable(GL_TEXTURE_2D); glColor4f(r, g, b, a); glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
    }
    static void stroke(float x, float y, float w, float h, float r, float g, float b) {
        glDisable(GL_TEXTURE_2D); glColor3f(r, g, b); glLineWidth(1.2f); glBegin(GL_LINE_LOOP); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
    }
}
