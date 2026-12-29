package xyz.etworks.marshintine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** v0.1.193 Fast Lane I: our own names, far animals thinking less often, the quiet log, the fast GPU on laptops. */
public class V01193FastLaneTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] args) throws Exception {
        String[] gone = {"FerriteChunkPool", "ModernFixEngine", "OptifineLagometer", "ReesesOptionsScreen", "SodiumRendererOpt", "StarlightNibbleEngine"};
        String[] ours = {"MarshintineChunkPool", "MarshintineFrameSteady", "MarshintineLagometer", "MarshintineVideoOptions", "MarshintineRenderTuning", "MarshintineLightWeave"};
        Path dir = Paths.get("src/main/java/xyz/etworks/marshintine");
        boolean have = true; for (String n : ours) if (!Files.exists(dir.resolve(n + ".java"))) have = false;
        check("borrowed class names are our own now", have);
        int uses = 0;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.java")) { for (Path p : ds) { String fn = p.getFileName().toString(); boolean old = false; for (String g : gone) if (fn.equals(g + ".java")) old = true; if (old) continue; String s = Files.readString(p); for (String g : gone) if (s.matches("(?s).*\\b" + g + "\\b.*")) uses++; } }
        check("and nothing uses the old names", uses == 0);
        String vo = Files.readString(dir.resolve("MarshintineVideoOptions.java"));
        check("no borrowed names on screen", !vo.contains("SODIUM") && !vo.contains("REESE") && vo.contains("FAST LANE VIDEO OPTIONS"));

        MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(0, 0, 70, 0);
        check("near animals tick every frame", MarshintineFastLane.mobStep(m, 10, false, 0.016f) == 0.016f);
        int ticks = 0; float total = 0;
        for (int i = 0; i < 60; i++) { float d = MarshintineFastLane.mobStep(m, 100, false, 1 / 60f); if (d > 0) { ticks++; total += d; } }
        check("far animals think about ten times a second", ticks >= 8 && ticks <= 11);
        check("and lose no time", Math.abs(total + m.farDt - 1f) < 0.01f);
        check("tamed animals and bosses always run", MarshintineFastLane.mobStep(m, 500, true, 0.016f) > 0.016f - 1e-6 && m.farDt == 0f);
        m.farDt = 3f;
        check("a long gap is capped", MarshintineFastLane.mobStep(m, 500, false, 0.016f) <= 0.25f);

        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        MarshintineQuietLog q = new MarshintineQuietLog(sink);
        PrintStream ps = new PrintStream(q, true, "UTF-8");
        for (int i = 0; i < 500; i++) ps.println("line " + i);
        q.flushNow();
        String out = sink.toString("UTF-8");
        boolean order = true; int at = -1; for (int i = 0; i < 500; i++) { int k = out.indexOf("line " + i + "\n", at + 1); if (k < 0 || k < at) { order = false; break; } at = k; }
        check("the quiet log keeps every line, in order", order && q.pending() == 0);
        ps.println("later"); Thread.sleep(600);
        check("and writes on its own soon after", sink.toString("UTF-8").contains("later"));
        check("the game's log uses it", Files.readString(dir.resolve("MarshintineLogManager.java")).contains("new MarshintineQuietLog(") && Files.readString(dir.resolve("MarshintineLogManager.java")).contains("MarshintineQuietLog.flushCurrent()"));

        String[] cmd = MarshintineFastLane.gpuPreferenceCommand("Windows 11", "C:\\Users\\a\\AppData\\Local\\Marshintine\\runtime\\bin\\javaw.exe");
        check("Windows: asks for the fast GPU for the game's own Java", cmd != null && Arrays.asList(cmd).contains("GpuPreference=2;") && Arrays.asList(cmd).contains("HKCU\\Software\\Microsoft\\DirectX\\UserGpuPreferences"));
        check("never for a shared system Java", MarshintineFastLane.gpuPreferenceCommand("Windows 11", "C:\\Program Files\\Java\\bin\\javaw.exe") == null);
        check("nothing to do off Windows", MarshintineFastLane.gpuPreferenceCommand("Linux", "/opt/marshintine/bin/java") == null && MarshintineFastLane.gpuPreferenceCommand("Mac OS X", "/Applications/Marshintine/java") == null);
        check("on by default, saved, shown", GameOptions.preferFastGpu && Files.readString(dir.resolve("GameOptions.java")).contains("\"fastlane.preferFastGpu\"") && Files.readString(dir.resolve("MarshintineSettingsScreen.java")).contains("\"FAST GPU: \""));
        check("short GPU names fit a button", MarshintineSettingsScreen.shortGpu("NVIDIA GeForce RTX 4060 Laptop GPU/PCIe/SSE2").length() <= 18);
        String app = Files.readString(dir.resolve("MarshintineGameApp.java"));
        check("wired: far animals, GPU name, GPU preference", app.contains("MarshintineFastLane.mobStep(m,") && app.contains("MarshintineFastLane.gpuName = String.valueOf(glGetString(GL_RENDERER))") && app.contains("MarshintineFastLane.preferFastGpu();"));

        System.out.println("V01193FastLaneTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01193 FAST LANE CHECKS PASSED");
        System.exit(0);
    }
}
