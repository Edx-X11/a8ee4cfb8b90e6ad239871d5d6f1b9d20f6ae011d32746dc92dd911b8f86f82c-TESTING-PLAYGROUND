package xyz.etworks.marshintine;

/**
 * Alpha v0.1.193 "Fast Lane I": small speed-ups that change nothing you can see.
 * <ul>
 *   <li><b>Far animals think less often.</b> An animal more than {@link #FAR} blocks away saves up its time and takes
 *       one step every {@link #STEP} seconds instead of one every frame (tamed animals and bosses always run every
 *       frame). Nothing that far is close enough to see move in fine detail.</li>
 *   <li><b>The log is written off the game thread</b> ({@link MarshintineQuietLog}).</li>
 *   <li><b>The fast graphics card on laptops</b> ({@link #gpuPreferenceCommand}).</li>
 * </ul>
 */
public final class MarshintineFastLane {
    private MarshintineFastLane() {}

    public static final double FAR = 64;
    public static final float STEP = 0.1f;

    /** How much time a mob's tick should cover this frame (0 = skip it this frame). */
    public static float mobStep(MarshintineGameApp.MobEntity m, double dist, boolean always, float dt) {
        if (always || dist <= FAR) { float d = dt + m.farDt; m.farDt = 0f; return Math.min(d, 0.25f); }
        m.farDt += dt;
        if (m.farDt < STEP) return 0f;
        float d = Math.min(m.farDt, 0.25f); m.farDt = 0f; return d;
    }

    /**
     * The Windows command that asks for the high-performance graphics card for one program (the per-app setting in
     * Windows' Graphics settings), or null where it doesn't apply. Only for the game's own bundled Java, never a
     * shared system one, so no other program is affected.
     */
    public static String[] gpuPreferenceCommand(String os, String javaExe) {
        if (os == null || javaExe == null || !os.toLowerCase(java.util.Locale.ROOT).contains("win")) return null;
        String low = javaExe.toLowerCase(java.util.Locale.ROOT).replace('/', '\\');
        if (!low.contains("\\marshintine\\") || !low.endsWith(".exe")) return null;
        return new String[]{"reg", "add", "HKCU\\Software\\Microsoft\\DirectX\\UserGpuPreferences", "/v", javaExe.replace('/', '\\'), "/t", "REG_SZ", "/d", "GpuPreference=2;", "/f"};
    }
    /** Asks Windows (once, at start) to run the game's bundled Java on the fast GPU, when the option is on. */
    public static void preferFastGpu() {
        if (!GameOptions.preferFastGpu) return;
        String exe = ProcessHandle.current().info().command().orElse(null);
        String[] cmd = gpuPreferenceCommand(System.getProperty("os.name"), exe);
        if (cmd == null) return;
        try { new ProcessBuilder(cmd).redirectErrorStream(true).start(); System.out.println("[FAST LANE] asked Windows to use the high-performance GPU for " + exe + " (from the next start)"); }
        catch (Exception e) { System.out.println("[FAST LANE] couldn't set the GPU preference: " + e.getMessage()); }
    }
    /** The graphics card in use, for Options (set once the window is up). */
    public static volatile String gpuName = "";
}
