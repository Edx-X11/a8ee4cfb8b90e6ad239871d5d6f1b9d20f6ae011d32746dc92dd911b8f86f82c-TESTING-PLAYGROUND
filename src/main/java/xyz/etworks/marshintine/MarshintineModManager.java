package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.20: the in-game mod manager (title screen > MODS). Lists every {@code .rbicrate} in {@code mods/}, whether
 * it is mounted, switched off or failed its checks, and switches crates on or off ({@code mods/disabled.txt}). Changes
 * take effect on {@code /reload} or the next start; the RELOAD button re-mounts at once from the title screen.
 */
public final class MarshintineModManager {
    private MarshintineModManager() { }
    public static Path root = Paths.get("");
    public static int selected = -1;
    public static String status = "";

    /** One row: file name, state (ON, OFF, FAILED) and a note. */
    public record Row(String file, String state, String note) { }

    public static List<Row> rows() {
        Set<String> off = MarshintineModCrates.disabled(root);
        Set<String> mounted = new HashSet<>();
        for (MarshintineModCrates.Mounted m : MarshintineModCrates.mounted()) mounted.add(m.name);
        List<Row> out = new ArrayList<>();
        for (Path p : MarshintineModCrates.crateFiles(root)) {
            String f = p.getFileName().toString(), name = f.substring(0, f.length() - ".rbicrate".length()).replaceAll("[^A-Za-z0-9_.-]", "_");
            String problem = null;
            for (String pr : MarshintineModCrates.problems()) if (pr.contains(f)) problem = pr;
            if (off.contains(f)) out.add(new Row(f, "OFF", "switched off"));
            else if (problem != null) out.add(new Row(f, "FAILED", problem.replace("mod " + f + " skipped: ", "")));
            else out.add(new Row(f, mounted.contains(name) ? "ON" : "ON (RELOAD)", mounted.contains(name) ? "loaded" : "loads on the next reload"));
        }
        return out;
    }

    public static void toggle(int i) {
        List<Row> r = rows();
        if (i < 0 || i >= r.size()) return;
        try { MarshintineModCrates.setEnabled(root, r.get(i).file(), r.get(i).state().equals("OFF")); status = "SAVED - RELOAD TO APPLY"; }
        catch (Exception e) { status = "COULD NOT SAVE: " + e.getMessage(); }
    }

    public static void reload() {
        MarshintineScripting.reload();   // mounts the crates again and reloads every data file and script
        List<String> bad = MarshintineModCrates.problems();
        status = bad.isEmpty() ? "MODS RELOADED (" + MarshintineModCrates.mounted().size() + " ON)" : bad.size() + " MOD(S) FAILED - SEE THE LIST";
    }

    public static void render(BetaMenuSystem m, int w, int h) {
        int cx = w / 2;
        m.drawCentered(cx, 34, "MODS (.RBICRATE)", 2.6f, 0.99f, 0.97f, 0.98f);
        MarshintineMultiplayer.panel(cx - 320, 70, cx + 320, h - 130, 0.06f, 0.04f, 0.08f, 0.75f);
        List<Row> rows = rows();
        if (rows.isEmpty()) m.drawCentered(cx, 120, "NO MODS YET: PUT .RBICRATE FILES IN THE MODS FOLDER", 1.3f, 0.7f, 0.65f, 0.75f);
        float y = 82;
        for (int i = 0; i < rows.size() && y < h - 160; i++, y += 40) {
            Row r = rows.get(i);
            if (i == selected) MarshintineMultiplayer.panel(cx - 316, y - 4, cx + 316, y + 34, 0.36f, 0.16f, 0.34f, 0.9f);
            boolean on = r.state().startsWith("ON");
            MarshintineMultiplayer.txt(m, cx - 304, y, r.file().toUpperCase(Locale.ROOT), 1.4f, 1f, 0.92f, 0.96f);
            MarshintineMultiplayer.txt(m, cx + 180, y, r.state(), 1.3f, on ? 0.6f : 1f, on ? 0.95f : 0.55f, on ? 0.6f : 0.5f);
            MarshintineMultiplayer.txt(m, cx - 304, y + 18, r.note().toUpperCase(Locale.ROOT), 1.0f, 0.7f, 0.65f, 0.78f);
        }
        m.drawButton(cx - 320, h - 116, 206, 32, "SWITCH ON / OFF", selected >= 0);
        m.drawButton(cx - 104, h - 116, 206, 32, "RELOAD MODS", true);
        m.drawButton(cx + 112, h - 116, 208, 32, "BACK", true);
        if (!status.isEmpty()) m.drawCentered(cx, h - 70, status, 1.3f, 1f, 0.75f, 0.45f);
    }

    public static boolean click(BetaMenuSystem m, double mx, double my, int w, int h) {
        int cx = w / 2; float y = 82;
        int n = rows().size();
        for (int i = 0; i < n && y < h - 160; i++, y += 40) if (MarshintineMultiplayer.in(mx, my, cx - 316, y - 4, 632, 38)) { selected = i; return true; }
        if (MarshintineMultiplayer.in(mx, my, cx - 320, h - 116, 206, 32)) { toggle(selected); return true; }
        if (MarshintineMultiplayer.in(mx, my, cx - 104, h - 116, 206, 32)) { reload(); return true; }
        if (MarshintineMultiplayer.in(mx, my, cx + 112, h - 116, 208, 32)) { m.screen = BetaMenuSystem.Screen.TITLE; return true; }
        return false;
    }
}
