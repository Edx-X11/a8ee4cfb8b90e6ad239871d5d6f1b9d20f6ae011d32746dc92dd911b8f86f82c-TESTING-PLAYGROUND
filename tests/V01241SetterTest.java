package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.241 the Block Setter. */
public class V01241SetterTest {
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
        int ST = MarshintineIndustry.SETTER;
        check("the block setter is block 1308, a machine (load 1)", ST == 1308 && MarshintineItemRegistry.LAST_EXTRA >= 1308 && MarshintineFlatBlocks.isFlat(ST) && MarshintineIndustry.isMachine(ST)
                && MarshintineIndustry.owns(ST) && MarshintineIndustry.load(ST) == 1f && MarshintineItemRegistry.get(ST) != null && MarshintineIndustry.canLoad(ST, null, 171, 1) == 0);
        check("recipe", Arrays.equals(craft(new int[]{10, 85, 10, 171, 1272, 171, 171, 171, 171}), new int[]{ST, 1}));
        check("the breaker's recipe unchanged", Arrays.equals(craft(new int[]{85, 85, 85, 171, 1272, 171, 171, 171, 171}), new int[]{MarshintineIndustry.BREAKER, 1}));
        check("it sets cobblestone and planks", MarshintineIndustry.settable(171) == 171 && MarshintineIndustry.settable(10) == 10);
        check("not chests, nor machines or other industry blocks", MarshintineIndustry.settable(14) == 0 && MarshintineIndustry.settable(ST) == 0 && MarshintineIndustry.settable(MarshintineIndustry.BELT) == 0);
        check("not tools, food or nothing", MarshintineIndustry.settable(15) == 0 && MarshintineIndustry.settable(0) == 0 && MarshintineIndustry.settable(-3) == 0);
        int solid = 0, notSolid = 0;
        for (int id = 1; id < 256; id++) { int b = MarshintineIndustry.settable(id); if (b > 0) { if (MarshintineMeshBuilder.isCutOccluder((byte) b)) solid++; else notSolid++; } }
        check("only solid full cubes", solid > 10 && notSolid == 0);
        String g = src("MarshintineIndustry.java");
        check("it waits while someone stands in the way, and only asks for power with work", g.contains("if (app.collidesBoxAt(tx, y, tz)) { SETTING.put(k, 1f); return; }")
                && g.contains("c[3] == SETTER ? !SETTER_IDLE.contains(key(c[0], c[1], c[2])) :"));
        check("it takes from a chest beside it but never the space it sets into, and tells co-op", g.contains("if (d[1] == 0 && d[0] == f[0] && d[2] == f[1]) continue;")
                && g.contains("if (app.social != null) app.social.containerChanged(ck);") && g.contains("if (app.net != null) app.net.sendBlock(tx, y, tz, b);"));
        check("it sets into air or water, never lava or something built", g.contains("return (b == 0 || b == 6) && app.chunkWorld.getFlatIfLoaded(x, y, z) == 0 && !MarshintineLava.isLava(app.chunkWorld, x, y, z);"));
        int chute = g.indexOf("if (f == CHUTE) { chuteTick(app, p[0], p[1], p[2], dt);"), machinesOnly = g.indexOf("            if (!isMachine(f)) continue;\n            if (f == HARVESTER)");
        check("fix: chutes tick in the game (before the machines-only line; a chute isn't a machine)", chute > 0 && machinesOnly > 0 && chute < machinesOnly && !MarshintineIndustry.isMachine(MarshintineIndustry.CHUTE));
        check("model: stone body, pusher and a turning hand-wheel", MarshintineIndustry.still(ST).size() >= 8 && MarshintineIndustry.turning(ST)[0].size() >= 2 && opaque(MarshintineIndustry.iconAt(ST, 32)) > 300
                && g.contains("else if (id == SETTER) glRotatef(spin * 0.5f, 0, 1, 0);"));
        System.out.println("V01241SetterTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01241 BLOCK SETTER CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
