package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.228 the Stone Grinder, Pebbles, Pebble Paving, and the link into the Void Storage Network. */
public class V01228GrinderTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }

    public static void main(String[] args) throws Exception {
        int GR = MarshintineIndustry.GRINDER, PB = MarshintineIndustry.PEBBLES, PV = MarshintineIndustry.PAVING;
        check("grinder 1289 (machine), pebbles 1290 (item), paving 1291 (a plain block)", GR == 1289 && PB == 1290 && PV == 1291 && MarshintineItemRegistry.LAST_EXTRA >= 1291
                && MarshintineFlatBlocks.isFlat(GR) && MarshintineIndustry.isMachine(GR) && !MarshintineFlatBlocks.isFlat(PB) && MarshintineItemRegistry.get(PB) != null
                && MarshintineFlatBlocks.isFlat(PV) && !MarshintineIndustry.owns(PV) && MarshintineFlatBlocks.carrier(PV) == 171 && MarshintineItemRegistry.get(PV) != null);
        check("recipes: grinder, two pavings from four pebbles", Arrays.equals(craft(new int[]{171, 171, 171, 85, 1272, 85, 171, 171, 171}), new int[]{GR, 1})
                && Arrays.equals(craft(new int[]{PB, PB, 0, PB, PB, 0, 0, 0, 0}), new int[]{PV, 2}));
        check("the millstone's recipe is untouched", Arrays.equals(craft(new int[]{171, 171, 171, 0, 1272, 0, 171, 171, 171}), new int[]{MarshintineIndustry.MILLSTONE, 1}));
        check("it grinds stone to four, cobblestone to three, gravel to two", Arrays.equals(MarshintineIndustry.work(GR, 3), new int[]{PB, 4}) && Arrays.equals(MarshintineIndustry.work(GR, 171), new int[]{PB, 3})
                && Arrays.equals(MarshintineIndustry.work(GR, 98), new int[]{PB, 2}) && MarshintineIndustry.work(GR, 4) == null);
        check("the millstone still makes gravel of cobblestone (each its own)", Arrays.equals(MarshintineIndustry.work(MarshintineIndustry.MILLSTONE, 171), new int[]{98, 1}));
        MarshintineIndustry.Box b = new MarshintineIndustry.Box(); b.in = 3; b.inCount = 2;
        boolean out1 = false; float t = 0; while (!out1 && t < 10) { out1 = MarshintineIndustry.step(GR, b, 1f, 0.1f); t += 0.1f; }
        check("three seconds a stone at full speed", out1 && Math.abs(t - 3f) < 0.15f && b.outCount == 4 && b.out == PB && b.inCount == 1);
        check("belts and chutes feed it", MarshintineIndustry.canLoad(GR, null, 171, 5) == 5 && MarshintineIndustry.canLoad(GR, null, 4, 1) == 0);

        // ---- the paving's look ----
        int[] f = MarshintineIndustry.pavingFace(16);
        int dark = 0, light = 0; Set<Integer> shades = new HashSet<>();
        for (int c : f) { int l = ((c >> 16) & 255) + ((c >> 8) & 255) + (c & 255); if (l < 240) dark++; else light++; shades.add(c); }
        check("paving: pebbles in mortar, many shades, fully opaque", opaque(f) == 256 && dark > 20 && light > 120 && shades.size() > 30);
        double edgeDiff = 0, inner = 0;
        for (int y = 0; y < 16; y++) { edgeDiff += Math.abs(((f[y * 16] >> 8) & 255) - ((f[y * 16 + 15] >> 8) & 255)); for (int x = 0; x < 15; x++) inner += Math.abs(((f[y * 16 + x] >> 8) & 255) - ((f[y * 16 + x + 1] >> 8) & 255)); }
        edgeDiff /= 16; inner /= 16 * 15;
        check("it tiles without a seam (across its edge no harsher than within it)", edgeDiff < inner * 2.0);
        int[] f64 = MarshintineIndustry.pavingFace(64);
        check("drawn at any size (64 for the high-detail sheet)", f64.length == 4096 && opaque(f64) == 4096);
        check("pebbles and the grinder have icons", opaque(MarshintineIndustry.iconAt(PB, 32)) > 80 && opaque(MarshintineIndustry.iconAt(GR, 32)) > 250 && MarshintineIndustry.drawsIcon(PB) && !MarshintineIndustry.drawsIcon(PV));
        check("the paving's item icon shows its pebbles", opaque(MarshintineFlatBlocks.icon16(PV)) > 150);
        check("the paving's tile is painted into the terrain sheet", src("MarshintineAtlasExt.java").contains("MarshintineIndustry.paintTerrain(out, w, cell);   /* v0.1.228 Pebble Paving */")
                && MarshintineIndustry.T_PAVING == 477 && MarshintineAtlasExt.tile(477)[1] < 48);

        // ---- the Void link ----
        MarshintineVoidNet.State st = new MarshintineVoidNet.State();
        MarshintineVoidNet.Drive dr = new MarshintineVoidNet.Drive(); dr.cells.add(0); st.drives.put("0,0,0", dr);   /* one 1k cell */
        MarshintineVoidNet.Net on = new MarshintineVoidNet.Net(List.of("0,0,0"), true, 3), off = new MarshintineVoidNet.Net(List.of("0,0,0"), false, 3);
        MarshintineIndustry.Vault v = new MarshintineIndustry.Vault(); v.add(171, 100); v.add(83, 20);
        check("an unpowered network takes nothing", MarshintineIndustry.pushToNet(v, st, off, 64) == 0 && v.count(171) == 100);
        int moved = MarshintineIndustry.pushToNet(v, st, on, 64);
        check("64 a second, the first kinds first", moved == 64 && v.count(171) == 36 && v.count(83) == 20 && dr.items.get(171) == 64);
        MarshintineIndustry.pushToNet(v, st, on, 64);
        check("then the rest, kinds emptied out of the vault", v.count(171) == 0 && v.count(83) == 0 && !v.items.containsKey(171) && dr.items.get(171) == 100 && dr.items.get(83) == 20);
        MarshintineIndustry.Vault big = new MarshintineIndustry.Vault(); big.add(3, 5000);
        int total = 0; for (int i = 0; i < 40; i++) total += MarshintineIndustry.pushToNet(big, st, on, 64);
        check("never more than the drives can hold", total == 1024 - 120 && big.count(3) == 5000 - total && dr.used() == 1024);
        MarshintineIndustry.Vault cells = new MarshintineIndustry.Vault(); cells.add(MarshintineVoidNet.CELL_1K, 2);
        MarshintineVoidNet.State st2 = new MarshintineVoidNet.State(); MarshintineVoidNet.Drive d2 = new MarshintineVoidNet.Drive(); d2.cells.add(2); st2.drives.put("0,0,0", d2);
        check("cells are never put inside cells", MarshintineIndustry.pushToNet(cells, st2, on, 64) == 0 && cells.count(MarshintineVoidNet.CELL_1K) == 2);
        String g = src("MarshintineIndustry.java");
        check("belts and chutes deliver into any network part (powered, with room, nothing tagged)", g.contains("if (flat == 0 && MarshintineVoidNet.isPart(b, cw.getMeta(x, y, z))) {")
                && g.contains("if (BetaMenuSystem.tagged(id) || MarshintineVoidNet.cellTier(id) >= 0) return false;") && g.contains("MarshintineVoidNet.free(MarshintineVoidNet.state, n) <= 0"));
        check("networks are looked up once a frame", g.contains("NETS.clear();   /* v0.1.228") && g.contains("if (n == null) { n = MarshintineVoidNet.discover(app.veil.blocks, x, y, z); NETS.put(k, n); }"));
        check("a vault beside a network part feeds it each second", g.contains("if (f == VAULT) { vaultTick(app, p[0], p[1], p[2], dt); continue; }") && g.contains("pushToNet(v, MarshintineVoidNet.state, netAt(app, cx, cy, cz), NET_PUSH)"));

        System.out.println("V01228GrinderTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01228 GRINDER CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
