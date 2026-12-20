package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

/** Alpha v0.1.25, "The Hollow Awakens" part 3: the Void Storage Network, derelict airships and classic crash reports. */
public class V0125VoidNetAndDerelictsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }
    static final int SH = MarshintineStates114.STONE_HOST;

    static final class Grid implements MarshintineMistyVeil.Blocks {
        final Map<String, int[]> m = new HashMap<>();
        void set(int x, int y, int z, int meta) { m.put(x + "," + y + "," + z, new int[]{SH, meta}); }
        public int id(int x, int y, int z) { int[] v = m.get(x + "," + y + "," + z); return v == null ? 0 : v[0]; }
        public int meta(int x, int y, int z) { int[] v = m.get(x + "," + y + "," + z); return v == null ? 0 : v[1]; }
    }

    public static void main(String[] a) throws Exception {
        items(); network(); saving(); derelicts(); crash(); wiring();
        System.out.println(fails == 0 ? "ALL V0125 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void items() {
        boolean ok = MarshintineItemRegistry.LAST_EXTRA >= 433, icons = true;
        for (int id = 423; id <= 433; id++) {
            ok &= MarshintineItemRegistry.get(id) != null;
            int[] ic = id <= 431 ? MarshintineVoidNet.icon16(id) : MarshintineAirships.icon16(id); int lit = 0; if (ic != null) for (int p : ic) if ((p >>> 24) != 0) lit++;
            icons &= lit > 30;
        }
        check(ok && icons, "items 423..433 registered with painted icons");
        boolean faces = true; for (int s = MarshintineVoidNet.S_CORE; s <= MarshintineAirships.S_BENCH; s++) for (int d = 0; d < 6; d++) faces &= MarshintineStates114.cubeTile(SH, s, d) != null;
        check(faces && MarshintineStates114.dropFor(SH, MarshintineVoidNet.S_TERMINAL) == 426 && MarshintineStates114.dropFor(SH, MarshintineAirships.S_BENCH) == 433, "states 29..35 have faces and drop their items");
        int G = 413, V = 412, E = 390, B = 405;
        check(Arrays.equals(MarshintineVoidNet.recipe(new int[]{G, V, G, V, E, V, G, V, G}, 3, 3), new int[]{423, 1}) && Arrays.equals(MarshintineVoidNet.recipe(new int[]{V, G, G, 0}, 2, 2), new int[]{424, 8})
                && Arrays.equals(MarshintineVoidNet.recipe(new int[]{B, B, B, B, 14, B, B, V, B}, 3, 3), new int[]{425, 1}) && Arrays.equals(MarshintineVoidNet.recipe(new int[]{G, G, G, G, V, 0, 0, 0, 0}, 3, 3), new int[]{429, 1}),
                "recipes for the core, cables, drive and cells");
    }

    static void network() {
        Grid g = new Grid();
        g.set(0, 0, 0, MarshintineVoidNet.S_CORE);
        for (int x = 1; x <= 5; x++) g.set(x, 0, 0, MarshintineVoidNet.S_CABLE);
        g.set(6, 0, 0, MarshintineVoidNet.S_DRIVE); g.set(3, 1, 0, MarshintineVoidNet.S_TERMINAL); g.set(5, 0, 1, MarshintineVoidNet.S_DRIVE);
        g.set(20, 0, 0, MarshintineVoidNet.S_TERMINAL);   // not connected
        MarshintineVoidNet.State s = new MarshintineVoidNet.State();
        MarshintineVoidNet.Drive d1 = new MarshintineVoidNet.Drive(); d1.cells.add(0); s.drives.put("6,0,0", d1);
        MarshintineVoidNet.Drive d2 = new MarshintineVoidNet.Drive(); d2.cells.add(1); s.drives.put("5,0,1", d2);
        MarshintineVoidNet.Net n = MarshintineVoidNet.discover(g, 3, 1, 0);
        check(n.powered() && n.drives().size() == 2 && n.nodes() == 9, "a terminal finds its core and both drives through the cables (" + n.nodes() + " parts)");
        check(!MarshintineVoidNet.discover(g, 20, 0, 0).powered(), "an unconnected terminal stays dark");
        check(MarshintineVoidNet.free(s, n) == 1024 + 8192, "capacity is the sum of the cells (1k + 8k)");
        int in1 = MarshintineVoidNet.insert(s, n, 412, 5000), in2 = MarshintineVoidNet.insert(s, n, 3, 6000);
        check(in1 == 5000 && in2 == 9216 - 5000, "items fill the drives up to capacity and no further (" + in1 + " + " + in2 + ")");
        var c = MarshintineVoidNet.contents(s, n);
        check(c.get(412) == 5000L && c.get(3) == 4216L, "the terminal lists everything, totalled across drives");
        int out = MarshintineVoidNet.extract(s, n, 412, 64);
        check(out == 64 && MarshintineVoidNet.contents(s, n).get(412) == 4936L, "taking a stack out");
        check(MarshintineVoidNet.insert(s, n, MarshintineVoidNet.CELL_1K, 1) == 0, "cells can't be stored inside cells");
        MarshintineVoidNet.Net dark = new MarshintineVoidNet.Net(n.drives(), false, n.nodes());
        check(MarshintineVoidNet.insert(s, dark, 3, 1) == 0 && MarshintineVoidNet.extract(s, dark, 3, 1) == 0, "without a core nothing moves");
        // buses: import empties a chest into the network, export fills a chest with one item
        int[] ids = new int[27], cnt = new int[27]; ids[0] = 86; cnt[0] = 40; ids[5] = 86; cnt[5] = 40;
        MarshintineVoidNet.State keep = MarshintineVoidNet.state; MarshintineVoidNet.state = s;
        MarshintineVoidNet.extract(s, n, 3, 4216); MarshintineVoidNet.extract(s, n, 412, 4936);
        MarshintineVoidNet.importFrom(ids, cnt, n);
        check(cnt[0] == 0 && ids[0] == 0 && cnt[5] == 16 && MarshintineVoidNet.contents(s, n).get(86) == 64L, "an import bus pulls 64 items a second");
        int[] eid = new int[27], ec = new int[27];
        MarshintineVoidNet.exportTo(eid, ec, n, 86);
        check(eid[0] == 86 && ec[0] == 64 && !MarshintineVoidNet.contents(s, n).containsKey(86), "an export bus sends its chosen item into the chest");
        MarshintineVoidNet.state = keep;
        // protected drive
        MarshintineVoidNet.State p = new MarshintineVoidNet.State(); MarshintineVoidNet.Drive full = new MarshintineVoidNet.Drive(); full.cells.add(0); full.items.put(3, 5L); p.drives.put("6,0,0", full);
        MarshintineVoidNet.state = p;
        check(MarshintineVoidNet.protectedDrive(g, 6, 0, 0) && !MarshintineVoidNet.protectedDrive(g, 5, 0, 1), "a drive holding items can't be broken");
        MarshintineVoidNet.state = keep;
    }

    static void saving() throws Exception {
        MarshintineVoidNet.State s = new MarshintineVoidNet.State();
        MarshintineVoidNet.Drive d = new MarshintineVoidNet.Drive(); d.cells.add(2); d.cells.add(0); d.items.put(412, 123456L); d.items.put(3, 7L); s.drives.put("10,-40,3", d);
        s.buses.put("1,2,3", 86);
        Path f = Files.createTempDirectory("vnet").resolve("voidnet.dat");
        MarshintineVoidNet.save(f, s);
        MarshintineVoidNet.State r = MarshintineVoidNet.load(f);
        MarshintineVoidNet.Drive rd = r.drives.get("10,-40,3");
        check(rd != null && rd.cells.equals(List.of(2, 0)) && rd.items.get(412) == 123456L && r.buses.get("1,2,3") == 86, "voidnet.dat keeps drives, cells, contents and bus settings");
        Files.writeString(f, "garbage");
        check(MarshintineVoidNet.load(f).drives.isEmpty(), "a damaged file loads as empty instead of crashing");
    }

    static void derelicts() {
        long seed = 20261225L;
        int n = 0; MarshintineAirships.Derelict any = null;
        for (int gx = -3; gx <= 3; gx++) for (int gz = -3; gz <= 3; gz++) { var d = MarshintineAirships.derelictOf(seed, gx, gz); if (d != null) { n++; if (any == null) any = d; } }
        check(n >= 5 && n <= 30, "derelict airships drift through the Hollow (" + n + " in 49 cells)");
        Map<String, int[]> blocks = new HashMap<>();
        MarshintineAirships.build(seed, any, (x, y, z, id, meta) -> blocks.put(x + "," + y + "," + z, new int[]{id, meta}), null);
        long planks = blocks.values().stream().filter(v -> v[0] == 10).count(), wool = blocks.values().stream().filter(v -> v[0] == 30).count(), chests = blocks.values().stream().filter(v -> v[0] == 14).count();
        check(planks > 80 && wool > 100 && chests == 1, "each has a plank hull, a torn wool envelope and a hold chest (" + planks + " planks, " + wool + " wool)");
        check(Files.exists(ROOT.resolve("data/RBI_loot_tables/chests.rbis")) && src0("MarshintineHollowBiomes.java").contains("MarshintineAirships.decorate(c, seed)"), "they generate with the Hollow and have their own loot");
    }
    static String src0(String f) { try { return src(f); } catch (Exception e) { return ""; } }

    static void crash() {
        String t = MarshintineLogManager.crashText("Render thread", new IllegalStateException("the loch overflowed"), LocalDateTime.of(2026, 12, 20, 23, 30), 42L);
        check(t.startsWith("---- Marshintine Crash Report ----\n// ") && t.contains("Description: Unexpected error: the loch overflowed") && t.contains("-- System Details --") && t.contains("Marshintine Version: " + MarshintineVersion.NAME),
                "crash reports look like the classic ones");
        Set<String> q = new HashSet<>(); for (long s = 0; s < 400; s++) q.add(MarshintineLogManager.quip(s));
        check(q.size() >= 15 && q.contains("Overloaded with Baa. Try again.") && q.contains("How did you get here?"), "with a quip at the top (" + q.size() + " of them)");
        check(MarshintineLogManager.describe(new OutOfMemoryError()).startsWith("Ran out of memory"), "and a plain description");
    }

    static void wiring() throws Exception {
        String g = src("MarshintineGameApp.java"), b = src("BetaMenuSystem.java"), l = src("MarshintineWorldLifecycle.java"), i = src("MarshintineInputHandler.java");
        check(b.contains("MarshintineVoidNet.render(this, w, h)") && b.contains("MarshintineVoidNet.click(this, mx, my, w, h, rightClick)") && i.contains("MarshintineVoidNet.key(key, action)"), "the terminal screen draws, clicks and types");
        check(g.contains("MarshintineVoidNet.tick(this, veil.blocks, dt)") && g.contains("MarshintineVoidNet.blockEvent(") && g.contains("MarshintineVoidNet.protectedDrive("), "buses tick; parts register; full drives are protected");
        check(l.contains("MarshintineVoidNet.save(") && l.contains("MarshintineVoidNet.load("), "the network saves with the realm");
        check(MarshintineVersion.NUMBER.compareTo("0.1.25") >= 0, "version 0.1.25 or later");
    }
}
