package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Subtitles for sounds (Alpha v0.1.12; Options &gt; Accessibility). Each sound the game makes adds a short line in
 * the bottom-right corner, with an arrow when it comes from the left or right; a repeated sound refreshes its line
 * instead of stacking. Lines fade after three seconds.
 *
 * <p>v0.1.17: they work now. The lines were drawn while a texture was still bound, which hid the text; text is now
 * always drawn untextured (see BetaMenuSystem.drawText). Sounds that come from a place (creatures, machines, crystals,
 * jukeboxes) say where: {@link #from} before the sound gives its position and the line gets a left or right arrow
 * from where the player is facing. Subtitles also show on the pause menu, and fade smoothly. Options: on/off, the
 * background's opacity and the text size.</p>
 */
public final class MarshintineSubtitles {
    private MarshintineSubtitles() {}

    static final class Line { String text; int dir; double until; }
    static final List<Line> LINES = new ArrayList<>();
    public static final double SHOW = 3.0;
    static double clock;
    static double lx, lz; static float lyaw; static boolean haveListener;
    static double nx, nz; static boolean nextFrom;

    /** Where the player is and faces (each frame). */
    public static void listener(double x, double z, float yaw) { lx = x; lz = z; lyaw = yaw; haveListener = true; }

    /** The position of the next sound (its subtitle gets an arrow toward it). */
    public static void from(double x, double z) { nx = x; nz = z; nextFrom = true; }

    /** Adds or refreshes a subtitle; dir is -1 left, 0 ahead or unknown, 1 right. Safe from any thread. */
    public static void add(String text, int dir) {
        if (dir == 0 && nextFrom && haveListener) dir = side(lx, lz, lyaw, nx, nz);
        nextFrom = false;
        if (!GameOptions.subtitles || text == null || text.isBlank()) return;
        synchronized (LINES) {
            for (Line l : LINES) if (l.text.equals(text)) { l.dir = dir; l.until = clock + SHOW; return; }
            Line l = new Line(); l.text = text; l.dir = dir; l.until = clock + SHOW;
            LINES.add(l);
            while (LINES.size() > 6) LINES.remove(0);
        }
    }

    /** -1, 0 or 1: which side a sound at (sx, sz) is on for a player at (px, pz) facing yaw (pure, for tests). */
    public static int side(double px, double pz, float yaw, double sx, double sz) {
        double dx = sx - px, dz = sz - pz;
        if (dx * dx + dz * dz < 4) return 0;
        double a = Math.toRadians(yaw);
        double right = dx * Math.cos(a) + dz * Math.sin(a);   // the camera's right-hand axis
        double len = Math.sqrt(dx * dx + dz * dz);
        return right > len * 0.35 ? 1 : right < -len * 0.35 ? -1 : 0;
    }

    /** What is shown now (for tests and the HUD). */
    public static List<String> visible() {
        synchronized (LINES) {
            List<String> out = new ArrayList<>();
            for (Line l : LINES) out.add((l.dir < 0 ? "< " : "") + l.text + (l.dir > 0 ? " >" : ""));
            return out;
        }
    }

    public static void tick(double dt) {
        clock += dt;
        synchronized (LINES) { LINES.removeIf(l -> l.until < clock); }
    }

    public static void render(BetaMenuSystem menu, int w, int h) {
        if (!GameOptions.subtitles) return;
        List<Line> copy;
        synchronized (LINES) { copy = new ArrayList<>(LINES); }
        if (copy.isEmpty()) return;
        float sc = GameOptions.subtitleScale, lineH = 14 * sc;
        int y = (int) (h - 70 - copy.size() * lineH);
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_CURRENT_BIT | GL_LINE_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_DEPTH_TEST); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        for (Line l : copy) {
            float a = (float) Math.max(0.0, Math.min(1.0, (l.until - clock) / 0.6));
            String s = (l.dir < 0 ? "< " : "  ") + l.text.toUpperCase(Locale.ROOT) + (l.dir > 0 ? " >" : "  ");
            int tw = (int) (s.length() * 6.6f * sc) + 10;
            glColor4f(0f, 0f, 0f, GameOptions.subtitleBackground * a);
            glBegin(GL_QUADS); glVertex2f(w - tw - 8, y - 2); glVertex2f(w - 8, y - 2); glVertex2f(w - 8, y + lineH - 2); glVertex2f(w - tw - 8, y + lineH - 2); glEnd();
            menu.drawText(w - tw - 3, y + 1, s, 1.1f * sc, 1f, 1f, 1f, a);
            y += (int) lineH;
        }
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** Words for a creature kind's call. */
    static String mobCall(int kind) {
        String n = kind >= 0 && kind < MarshintineMobTuning.NAMES.length ? MarshintineMobTuning.NAMES[kind].replace('_', ' ') : "creature";
        return switch (n) {
            case "baa" -> "Sheep bleats"; case "coo" -> "Highland coo lows"; case "chicken" -> "Chicken clucks"; case "duck" -> "Duck quacks";
            case "wolf" -> "Wolf howls"; case "red deer" -> "Deer calls"; case "puffin" -> "Puffin calls"; case "seal" -> "Seal barks";
            default -> Character.toUpperCase(n.charAt(0)) + n.substring(1) + " sounds";
        };
    }
}
