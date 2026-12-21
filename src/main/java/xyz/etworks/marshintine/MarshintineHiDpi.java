package xyz.etworks.marshintine;

import static org.lwjgl.glfw.GLFW.glfwGetWindowSize;

/**
 * HiDPI and UI scale (Alpha v0.1.10).
 * <p>
 * GLFW reports two sizes: the window size in screen points (what the cursor position uses) and the framebuffer size
 * in pixels (what OpenGL draws into). On a Retina Mac, a Windows 150% display or a Wayland HiDPI output they differ.
 * The 3D view always fills the framebuffer, but every menu and HUD is laid out in <em>UI units</em>: one unit per
 * screen point divided by {@link GameOptions#uiScale}. Rendering passes the UI size to the overlays (the projection
 * stretches it over the framebuffer) and input converts cursor positions the same way, so clicks land where things
 * are drawn on any display.
 */
public final class MarshintineHiDpi {
    private MarshintineHiDpi() {}

    /** Last framebuffer and window sizes seen by {@link #toUi}. */
    public static volatile int fbW = 1, fbH = 1, winW = 1, winH = 1;

    /** The smallest UI the biggest screens (inventory with the recipe book, the Void Terminal) fit in. */
    public static final int MIN_UI_W = 800, MIN_UI_H = 480;

    /** The UI scale in use: the chosen one, made smaller when the window is too small to hold the screens at that size. */
    public static float uiScale() { float s = GameOptions.uiScale; return fit(s >= 0.5f && s <= 3f ? s : 1f, winW, winH); }

    /** Pure part of {@link #uiScale}: windows not seen yet (size 1) leave the scale alone. */
    public static float fit(float s, int w, int h) {
        if (w <= 1 || h <= 1) return s;
        return Math.max(Math.min(s, 0.5f), Math.min(s, Math.min(w / (float) MIN_UI_W, h / (float) MIN_UI_H)));
    }

    /** UI units for a length in screen points (pure, for tests). */
    public static int uiSize(int points, float scale) { return Math.max(1, Math.round(points / scale)); }

    /** Pixels per screen point of the current display (2.0 on a Retina screen). */
    public static double contentScale() { return winW > 0 ? (double) fbW / winW : 1.0; }

    /** Called right after glViewport: remembers the framebuffer size and turns {@code w}/{@code h} into UI units. */
    public static void toUi(long window, int[] w, int[] h) {
        fbW = Math.max(1, w[0]); fbH = Math.max(1, h[0]);
        int[] ww = new int[1], wh = new int[1];
        glfwGetWindowSize(window, ww, wh);
        if (ww[0] <= 0 || wh[0] <= 0) { ww[0] = fbW; wh[0] = fbH; }   // minimised: keep something sane
        winW = ww[0]; winH = wh[0];
        float s = uiScale();
        w[0] = uiSize(winW, s); h[0] = uiSize(winH, s);
    }

    /** A cursor coordinate in screen points as UI units. */
    public static double ux(double points) { return points / uiScale(); }
    /** A window length in screen points as UI units. */
    public static int uw(int points) { return uiSize(points, uiScale()); }

    /** Converts a cursor position and window size (as GLFW returns them) to UI units in place. */
    public static void inUi(double[] x, double[] y, int[] w, int[] h) {
        x[0] = ux(x[0]); y[0] = ux(y[0]); w[0] = uw(w[0]); h[0] = uw(h[0]);
    }
}
