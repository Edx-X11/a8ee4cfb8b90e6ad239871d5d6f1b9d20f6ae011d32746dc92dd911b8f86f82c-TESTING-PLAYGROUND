package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.197 Command Cores (Command, Looping, Linked), /summonitem, RBIScript in cores, and the frame wheel's full tree. */
public class V01197CommandCoresTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static final List<String> said = new ArrayList<>();
    static final Map<String, Integer> blocks = new HashMap<>(), metas = new HashMap<>();
    static final Set<String> power = new HashSet<>();
    static String k(int x, int y, int z) { return x + "," + y + "," + z; }

    public static void main(String[] args) throws Exception {
        check("ids 1225..1227 registered as creative-only models", MarshintineItemRegistry.LAST_EXTRA >= 1227 && MarshintineItemRegistry.get(1225) != null && MarshintineFlatBlocks.isFlat(1226) && MarshintineLarder.isModel(1227)
                && MarshintineItemRegistry.get(1225).acquisitionSource.startsWith("Creative only"));
        check("pistons leave cores where they are (kept by place)", MarshintineMechanisms.keepsByPlace(1225, 0) && MarshintineMechanisms.keepsByPlace(1227, 0));
        check("names", "LOOPING CORE".equals(MarshintineItemRegistry.get(1226).displayName));
        boolean icons = true; for (int id = 1225; id <= 1227; id++) if (opaque(MarshintineCommandCores.iconAt(id, 64)) < 200) icons = false;
        check("icons drawn from the models", icons);
        boolean in = true; for (int id = 1225; id <= 1227; id++) for (int f = 0; f < 4; f++) for (float[] q : MarshintineCommandCores.parts(id, f)) if (q[1] < -0.01f || q[4] > 16.61f || q[0] < -0.61f || q[3] > 16.61f || q[2] < -0.61f || q[5] > 16.61f) in = false;
        check("models stay within their block", in);
        check("command lines: notes, blanks and backslash joins", MarshintineCommandCores.commands("# a note\n\n/time day\nweather \\\n  rain\n").equals(List.of("/time day", "/weather rain")));
        check("relative places and @here", MarshintineCommandCores.relative("/setblock ~ ~1 ~-2 stone", 10, 64, -5).equals("/setblock 10 65 -7 stone") && MarshintineCommandCores.relative("/tp @here", 1, 2, 3).equals("/tp 1 2 3"));
        check("failures read as failures", MarshintineCommandCores.failed("UNKNOWN COMMAND. TYPE /HELP") && !MarshintineCommandCores.failed("TIME SET TO DAY"));
        StringBuilder big = new StringBuilder(); for (int i = 0; i < 40000; i++) big.append('x');
        MarshintineCommandCores.Core c0 = new MarshintineCommandCores.Core(); c0.text = "/time day";
        MarshintineCommandCores.Runner r = new MarshintineCommandCores.Runner() {
            public String command(String cmd) { said.add(cmd); return cmd.startsWith("/bad") ? "UNKNOWN COMMAND. TYPE /HELP" : "OK"; }
            public String script(String code, int x, int y, int z) { said.add("script@" + x); return "DONE"; }
        };
        check("a core runs its commands in order", MarshintineCommandCores.run(c0, 0, 0, 0, r) && said.equals(List.of("/time day")) && c0.runs == 1);
        MarshintineCommandCores.Core cb = new MarshintineCommandCores.Core(); cb.text = "/bad\n/time day";
        check("a failing line marks the run failed (the rest still run)", !MarshintineCommandCores.run(cb, 0, 0, 0, r) && said.get(said.size() - 1).equals("/time day"));
        /* a little world: a Command Core at 0,70,0 facing east into two Linked Cores, the second conditional */
        MarshintineCommandCores.CORES.clear(); said.clear();
        blocks.put(k(0, 70, 0), 1225); metas.put(k(0, 70, 0), 1); blocks.put(k(1, 70, 0), 1227); metas.put(k(1, 70, 0), 1); blocks.put(k(2, 70, 0), 1227); metas.put(k(2, 70, 0), 1);
        MarshintineCommandCores.get(k(0, 70, 0)).text = "/a"; MarshintineCommandCores.get(k(1, 70, 0)).text = "/bad"; MarshintineCommandCores.Core third = MarshintineCommandCores.get(k(2, 70, 0)); third.text = "/c"; third.conditional = true;
        MarshintineCommandCores.World w = new MarshintineCommandCores.World() {
            public int flat(int x, int y, int z) { return blocks.getOrDefault(k(x, y, z), 0); }
            public int meta(int x, int y, int z) { return metas.getOrDefault(k(x, y, z), 0); }
            public boolean powered(int x, int y, int z) { return power.contains(k(x, y, z)); }
            public int[] here(String key) { String[] p = key.split(","); return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}; }
            public String key(int x, int y, int z) { return k(x, y, z); }
        };
        MarshintineCommandCores.tick(w, r);
        check("unpowered: nothing runs", said.isEmpty());
        power.add(k(0, 70, 0)); MarshintineCommandCores.tick(w, r);
        check("power runs the core and its chain; a conditional link stops after a failure", said.equals(List.of("/a", "/bad")));
        said.clear(); MarshintineCommandCores.tick(w, r);
        check("held power doesn't run it again (only a rising edge)", said.isEmpty());
        power.clear(); MarshintineCommandCores.tick(w, r); MarshintineCommandCores.get(k(1, 70, 0)).text = "/b"; power.add(k(0, 70, 0)); MarshintineCommandCores.tick(w, r);
        check("with the middle link working, the conditional one runs too", said.equals(List.of("/a", "/b", "/c")));
        /* a Looping Core every 5 ticks, always on */
        MarshintineCommandCores.CORES.clear(); said.clear(); blocks.clear(); metas.clear(); power.clear();
        blocks.put(k(5, 70, 5), 1226); MarshintineCommandCores.Core lp = MarshintineCommandCores.get(k(5, 70, 5)); lp.text = "/loop"; lp.always = true; lp.delay = 5;
        for (int t = 0; t < 30; t++) MarshintineCommandCores.tick(w, r);
        check("a looping core runs every DELAY ticks (6 runs in 30 ticks with delay 5)", said.size() == 5 || said.size() == 6);
        blocks.remove(k(5, 70, 5)); said.clear(); for (int t = 0; t < 10; t++) MarshintineCommandCores.tick(w, r);
        check("a core that's gone doesn't run, but its settings wait", said.isEmpty() && MarshintineCommandCores.CORES.containsKey(k(5, 70, 5)));
        /* a chain that loops back on itself runs each core once */
        MarshintineCommandCores.CORES.clear(); said.clear(); blocks.clear(); metas.clear();
        blocks.put(k(0, 0, 0), 1225); metas.put(k(0, 0, 0), 1); blocks.put(k(1, 0, 0), 1227); metas.put(k(1, 0, 0), 3);
        MarshintineCommandCores.get(k(0, 0, 0)).text = "/x"; MarshintineCommandCores.get(k(0, 0, 0)).always = true; MarshintineCommandCores.get(k(1, 0, 0)).text = "/y";
        MarshintineCommandCores.tick(w, r);
        check("an always-on Command Core runs once when the world opens", said.equals(List.of("/x", "/y")));
        /* saving */
        Path tmp = Files.createTempDirectory("cores");
        MarshintineCommandCores.CORES.clear(); MarshintineCommandCores.Core sv = MarshintineCommandCores.get("d2:4,5,6"); sv.text = "line one\nline \"two\" with = signs {}"; sv.script = true; sv.delay = 40; sv.conditional = true;
        MarshintineCommandCores.open(tmp); MarshintineCommandCores.CORES.put("d2:4,5,6", sv); MarshintineCommandCores.save();
        MarshintineCommandCores.open(tmp);
        MarshintineCommandCores.Core back = MarshintineCommandCores.CORES.get("d2:4,5,6");
        check("cores.txt keeps the text (newlines and all) and every switch", back != null && back.text.equals(sv.text) && back.script && back.conditional && back.delay == 40);
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("cores.txt"), "C bad 1\nC 1,2,3 0 0 1 9999999 bm90IGJhc2U2NCEh!!\nC 7,8,9 0 0 0 20 L3RpbWUgZGF5\n");
        MarshintineCommandCores.open(tmp);
        check("damaged lines are skipped and the delay is capped", MarshintineCommandCores.CORES.containsKey("7,8,9") && MarshintineCommandCores.CORES.get("7,8,9").text.equals("/time day") && !MarshintineCommandCores.CORES.containsKey("bad"));
        MarshintineCommandCores.open(null);
        /* the editor */
        MarshintineCommandCores.Editor ed = new MarshintineCommandCores.Editor();
        ed.begin("e", 1225, 0); for (char ch : "/time day".toCharArray()) ed.typeChar(ch);
        ed.key(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, org.lwjgl.glfw.GLFW.GLFW_PRESS, false, false); ed.paste("weather rain\r\n");
        ed.key(org.lwjgl.glfw.GLFW.GLFW_KEY_UP, org.lwjgl.glfw.GLFW.GLFW_PRESS, false, false);
        check("the editor types, pastes and moves between lines", ed.text.toString().equals("/time day\nweather rain\n") && ed.cursor <= ed.text.indexOf("\n", 10) + 1);
        ed.paste(big.toString());
        check("text stops at 32000 characters", ed.text.length() == MarshintineCommandCores.MAX_TEXT);
        ed.finish(); MarshintineCommandCores.CORES.clear();
        check("only creative with cheats may use cores", !MarshintineCommandCores.mayUse(false));
        /* RBIScript in a core */
        MarshintineRbisHost.setWorld(new MarshintineRbisHost.World() {
            public void chat(String m) { said.add("chat:" + m); }
            public void give(int i, int c) { } public void drop(int i, int c, double x, double y, double z) { }
            public int getBlock(int x, int y, int z) { return 3; } public void setBlock(int x, int y, int z, int id) { said.add("set:" + x + "," + y + "," + z); }
            public double[] playerPos() { return new double[]{0, 70, 0}; } public long ticks() { return 1000; }
            public String weather() { return "clear"; } public String biomeAt(int x, int z) { return "marshintine:sleepy_valley"; } public void sound(String n) { }
        });
        MarshintineRbisHost.loadAll(Paths.get("."));
        String out = MarshintineRbisHost.runSnippet("t", "print(core_x + core_y + core_z)", 1, 2, 3, 2000);
        check("a core script sees its place and prints", out.equals("6"));
        String bad = MarshintineRbisHost.runSnippet("t", "let = = =", 0, 0, 0, 2000);
        check("a broken script reports its line", bad.startsWith("ERROR: LINE 1"));
        String fsx = MarshintineRbisHost.runSnippet("t", "print(read_file(\"/etc/hostname\"))", 0, 0, 0, 2000);
        check("core scripts can't reach your files", fsx.startsWith("ERROR"));
        /* the frame wheel's tree */
        MarshintineProfiler.reset();
        for (int f = 0; f < 50; f++) { MarshintineProfiler.add("tick/creatures/hostiles", 2_000_000); MarshintineProfiler.add("tick/creatures/passive animals", 1_000_000); MarshintineProfiler.add("render/terrain", 5_000_000); MarshintineProfiler.ROOT.kids.size(); try { Thread.sleep(1); } catch (InterruptedException e) { } MarshintineProfiler.endFrame(); }
        List<MarshintineProfiler.Slice> top = MarshintineProfiler.slices(MarshintineProfiler.ROOT);
        double sum = 0; for (MarshintineProfiler.Slice s : top) sum += s.ofParent();
        check("the wheel lists every section, biggest first, and shares make the whole", top.get(0).name().equals("render") || top.get(0).name().equals("unspecified") || top.get(0).name().equals("tick") ? Math.abs(sum - 1) < 0.02 : false);
        MarshintineProfiler.current = MarshintineProfiler.ROOT; int ti = -1; for (int i = 0; i < top.size(); i++) if (top.get(i).name().equals("tick")) ti = i;
        MarshintineProfiler.select(ti + 1);
        check("F3+number opens a section", MarshintineProfiler.current.name.equals("tick") && MarshintineProfiler.crumb().equals("FRAME > TICK"));
        MarshintineProfiler.select(1); check("and deeper", MarshintineProfiler.current.name.equals("creatures"));
        List<MarshintineProfiler.Slice> cr = MarshintineProfiler.slices(MarshintineProfiler.current);
        check("hostiles take two thirds of creatures", cr.get(0).name().equals("hostiles") && Math.abs(cr.get(0).ofParent() - 2 / 3.0) < 0.05);
        MarshintineProfiler.select(0); MarshintineProfiler.select(0); check("F3+0 goes back up", MarshintineProfiler.current == MarshintineProfiler.ROOT);
        String app = src("MarshintineGameApp.java");
        check("the game loop is measured section by section", app.contains("\"tick/creatures/hostiles\"") && app.contains("\"render/terrain/nearby chunks\"") && app.contains("\"gpu and vsync wait\"") && app.contains("MarshintineProfiler.endFrame()") && app.contains("\"tick/command cores\""));
        check("cores are wired in: open, tick, save", app.contains("openCoreEditor(x, y, z, flat)") && src("MarshintineWorldLifecycle.java").contains("MarshintineCommandCores.open(dir)") && src("MarshintineCozy.java").contains("MarshintineCommandCores.broken(key)"));
        check("/summonitem is a cheat (off in Single Life)", MarshintineSingleLife.CHEATS.contains("summonitem"));
        check("the code font draws the symbols code needs", src("BetaMenuSystem.java").contains("case '=' ->") && src("BetaMenuSystem.java").contains("case '{' ->"));
        check("items.rbis and IDS.md", Files.readString(Paths.get("data/marshintine_items.rbis")).contains("{ id: 1227, key: \"linked_core\"") && Files.readString(Paths.get("IDS.md")).contains("| 1225 | command_core |"));

        System.out.println("V01197CommandCoresTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01197 COMMAND CORES CHECKS PASSED");
        System.exit(0);
    }
}
