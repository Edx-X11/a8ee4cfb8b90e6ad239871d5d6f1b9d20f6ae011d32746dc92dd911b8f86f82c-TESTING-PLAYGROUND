package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Signs (v0.1.5): Timber Signposts (73, a board on a post) and Timber Wall Signs (221..224, a board against the wall
 * to the north, south, west or east). Their text is block-entity data: four lines of up to 15 characters, stored by
 * position as {@code "<facing>|line1\nline2\nline3\nline4"} and saved in world.dat (SIGN tag). Facing: 0 N, 1 S, 2 W,
 * 3 E wall; 4 / 5 for a signpost read from the north / south.
 */
public final class MarshintineSigns {
    public static final int LINES = 4, LINE_CHARS = 15;
    public final Map<String, String> texts = new HashMap<>();

    // editing state
    public String editingKey;
    public final String[] lines = new String[LINES];
    public int line;
    public int facing;
    public boolean closeRequested;

    public static boolean isSign(int id) { int b = id & 0xFF; return b == 73 || (b >= 221 && b <= 224); }
    public static boolean isWallSign(int id) { int b = id & 0xFF; return b >= 221 && b <= 224; }

    /** Wall-sign id for a sign placed against the block at (wallDx, wallDz) from its cell. */
    public static int wallSignFor(int wallDx, int wallDz) {
        if (wallDz < 0) return 221; if (wallDz > 0) return 222; if (wallDx < 0) return 223; return 224;
    }

    /** The board box of a sign (cell-local). */
    public static float[] board(int id) {
        return switch (id & 0xFF) {
            case 221 -> new float[]{0.06f, 0.25f, 0f, 0.94f, 0.75f, 0.08f};
            case 222 -> new float[]{0.06f, 0.25f, 0.92f, 0.94f, 0.75f, 1f};
            case 223 -> new float[]{0f, 0.25f, 0.06f, 0.08f, 0.75f, 0.94f};
            case 224 -> new float[]{0.92f, 0.25f, 0.06f, 1f, 0.75f, 0.94f};
            default -> new float[]{0.06f, 0.5f, 0.46f, 0.94f, 1f, 0.54f};
        };
    }

    public static String key(int x, int y, int z) { return MarshintineStorage.chestKey(x, y, z); }   /* v0.1.123: each world's signs are its own */

    /** v0.1.123: the block at a position, so text is only drawn where a sign actually stands. */
    public interface BlockAt { int id(int x, int y, int z); }
    public BlockAt blockAt;

    /** v0.1.123: an older save kept every world's signs under plain keys; a sign found standing outside the Highlands takes its text over. */
    void adopt(String key) {
        if (!MarshintineStorage.legacyKeys || MarshintineStorage.keyDimension(key) == 0 || texts.containsKey(key)) return;
        String t = texts.remove(MarshintineStorage.plainKey(key));
        if (t != null) texts.put(key, t);
    }

    public static String encode(int facing, String[] ls) { return facing + "|" + String.join("\n", ls); }

    public static String[] decodeLines(String s) {
        String[] out = {"", "", "", ""};
        if (s == null) return out;
        int bar = s.indexOf('|');
        String[] ls = (bar >= 0 ? s.substring(bar + 1) : s).split("\n", -1);
        for (int i = 0; i < LINES && i < ls.length; i++) out[i] = MarshintineInk.clip(ls[i], LINE_CHARS);   /* v0.1.161 colour codes take no room */
        return out;
    }

    public static int decodeFacing(String s) {
        if (s == null || s.indexOf('|') < 0) return 4;
        String head = s.substring(0, s.indexOf('|'));
        if (head.indexOf(',') >= 0) head = head.substring(0, head.indexOf(','));   /* v0.1.143: "facing,colour" */
        try { return Integer.parseInt(head); } catch (NumberFormatException e) { return 4; }
    }

    public void beginEdit(int x, int y, int z, int facing) {
        editingKey = key(x, y, z); adopt(editingKey);
        String[] old = decodeLines(texts.get(editingKey));
        System.arraycopy(old, 0, lines, 0, LINES);
        String prev = texts.get(editingKey);
        this.facing = prev != null ? decodeFacing(prev) : facing;
        line = 0; closeRequested = false;
    }

    public void typeChar(int cp) {
        if (editingKey == null || cp < 32 || cp >= 127) return;
        if (MarshintineInk.visible(lines[line] + (char) cp) <= LINE_CHARS && lines[line].length() < LINE_CHARS * 3) lines[line] += (char) cp;   /* v0.1.161 codes are free */
        else if (line < LINES - 1) { line++; lines[line] += (char) cp; }
    }

    public void key(int key, int action) {
        if (editingKey == null || (action != GLFW_PRESS && action != GLFW_REPEAT)) return;
        switch (key) {
            case GLFW_KEY_BACKSPACE -> { if (!lines[line].isEmpty()) lines[line] = lines[line].substring(0, lines[line].length() - 1); else if (line > 0) line--; }
            case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER, GLFW_KEY_DOWN -> { if (line < LINES - 1) line++; }
            case GLFW_KEY_UP -> { if (line > 0) line--; }
            case GLFW_KEY_ESCAPE -> closeRequested = true;
            default -> { }
        }
    }

    /** Stores the edited text (an empty sign keeps no entry). */
    public void finishEdit() {
        if (editingKey == null) return;
        boolean empty = true; for (String l : lines) empty &= l.isBlank();
        String colour = MarshintineInk.colourField(texts.get(editingKey));   /* v0.1.143: rewriting a dyed sign keeps its colour (v0.1.161: any dye's) */
        if (empty) texts.remove(editingKey); else texts.put(editingKey, MarshintineInk.withField(encode(facing, lines), colour));
        editingKey = null; closeRequested = false;
    }

    public void remove(int x, int y, int z) { texts.remove(key(x, y, z)); MarshintineInk.forget(key(x, y, z)); }   /* v0.1.161 its glow and wax go with it */

    public boolean click(double mx, double my, int w, int h) {
        int cx = w / 2, y0 = h / 2 - 110;
        if (mx >= cx - 80 && mx < cx + 80 && my >= y0 + 190 && my < y0 + 220) { closeRequested = true; return true; }
        for (int i = 0; i < LINES; i++) if (mx >= cx - 150 && mx < cx + 150 && my >= y0 + 40 + i * 34 && my < y0 + 70 + i * 34) { line = i; return true; }
        return true;
    }

    public void render(BetaMenuSystem ui, int w, int h) {
        int cx = w / 2, y0 = h / 2 - 110;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.05f, 0.04f, 0.06f, 0.55f); BetaMenuSystem.fillRect(0, 0, w, h);
        glColor3f(0.36f, 0.24f, 0.14f); BetaMenuSystem.fillRect(cx - 170, y0, 340, 180);
        glColor3f(0.62f, 0.44f, 0.26f); BetaMenuSystem.fillRect(cx - 160, y0 + 10, 320, 160);
        ui.drawCentered(cx, y0 - 26, "EDIT SIGN", 1.6f, 0.98f, 0.86f, 0.70f);
        for (int i = 0; i < LINES; i++) {
            String t = lines[i] + (i == line && (System.currentTimeMillis() / 400) % 2 == 0 ? "_" : "");
            ui.drawCentered(cx, y0 + 48 + i * 34, t, 1.8f, 0.18f, 0.11f, 0.06f);
        }
        ui.drawButton(cx - 80, y0 + 190, 160, 30, "DONE", true);
    }

    /** Draws the text of every sign within reach of the camera on its board, in the world. */
    public void renderWorld(BetaMenuSystem ui, double camX, double camY, double camZ, java.util.function.IntPredicate unused) {
        if (texts.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_LINE_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE);
        java.util.List<String> adopt = new java.util.ArrayList<>();
        for (Map.Entry<String, String> e : texts.entrySet()) {
            int kd = MarshintineStorage.keyDimension(e.getKey());
            boolean oldKey = kd == 0 && MarshintineStorage.dimension != 0 && MarshintineStorage.legacyKeys;   /* an older save's sign, maybe in this world */
            if (kd != MarshintineStorage.dimension && !oldKey) continue;   /* v0.1.123: another world's sign */
            String[] p = MarshintineStorage.plainKey(e.getKey()).split(",");
            int x, y, z;
            try { x = Integer.parseInt(p[0]); y = Integer.parseInt(p[1]); z = Integer.parseInt(p[2]); } catch (RuntimeException ex) { continue; }
            if (Math.abs(x + 0.5 - camX) > 20 || Math.abs(y - camY) > 20 || Math.abs(z + 0.5 - camZ) > 20) continue;
            if (blockAt != null && !isSign(blockAt.id(x, y, z))) continue;   /* v0.1.123: no text floating where no sign stands (another world's, or one blown away) */
            if (oldKey) { if (!texts.containsKey(key(x, y, z))) adopt.add(key(x, y, z)); continue; }
            int f = decodeFacing(e.getValue());
            String[] ls = decodeLines(e.getValue());
            int sides = f >= 4 ? 2 : 1;
            for (int side = 0; side < sides; side++) {
                glPushMatrix();
                // board front centre and the direction the text faces
                double fx, fz; float rot;
                switch (f) {
                    case 0 -> { fx = x + 0.5; fz = z + 0.09; rot = 0f; }        // wall to the north, read from the south
                    case 1 -> { fx = x + 0.5; fz = z + 0.91; rot = 180f; }
                    case 2 -> { fx = x + 0.09; fz = z + 0.5; rot = 90f; }
                    case 3 -> { fx = x + 0.91; fz = z + 0.5; rot = 270f; }
                    default -> { boolean north = (side == 0) == (f == 4); fx = x + 0.5; fz = z + (north ? 0.455 : 0.545); rot = north ? 180f : 0f; }
                }
                double cy = f >= 4 ? y + 0.75 : y + 0.5;
                glTranslated(fx, cy, fz);
                glRotatef(rot, 0, 1, 0);
                float k = 0.0085f;
                glScalef(k, -k, k);
                float[] ink = MarshintineInk.signInk(e.getValue());   /* v0.1.143 dyed letters (v0.1.161: any of the fifty dyes) */
                boolean glow = MarshintineInk.glows(e.getKey());   /* v0.1.161 glow ink shines; plain ink darkens with the light round it */
                float lit = glow ? 1f : MarshintineInk.lightAt(x + 0.5, y + 0.5, z + 0.5);
                if (glow) { ink = new float[]{Math.min(1f, ink[0] * 0.55f + 0.45f), Math.min(1f, ink[1] * 0.55f + 0.45f), Math.min(1f, ink[2] * 0.55f + 0.45f)}; }
                for (int i = 0; i < LINES; i++) {
                    String t = ls[i];
                    int wpx = MarshintineInk.visible(t) * 6;
                    if (glow) MarshintineInk.rim(ui, -wpx / 2, -26 + i * 13, t, ink[0], ink[1], ink[2]);
                    MarshintineInk.drawCoded(ui, -wpx / 2, -26 + i * 13, t, 1.0f, ink[0], ink[1], ink[2], lit);
                }
                glPopMatrix();
            }
        }
        for (String k : adopt) adopt(k);   /* taken over after the loop, never during it */
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }
}
