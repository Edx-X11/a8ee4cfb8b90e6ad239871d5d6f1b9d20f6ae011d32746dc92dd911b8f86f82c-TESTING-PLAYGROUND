package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.225 Belts and Chutes: the belt's network and movement, handing things on, and the chute. */
public class V01225BeltsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static final class W implements MarshintineIndustry.World {
        final Map<String, int[]> cells = new HashMap<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        void part(int x, int y, int z, int flat, int meta) { cells.put(k(x, y, z), new int[]{195, flat, meta, 0}); }
        void water(int x, int y, int z) { cells.put(k(x, y, z), new int[]{6, 0, 0, 0}); }
        int[] c(int x, int y, int z) { return cells.getOrDefault(k(x, y, z), new int[4]); }
        public int flat(int x, int y, int z) { return c(x, y, z)[1]; }
        public int meta(int x, int y, int z) { return c(x, y, z)[2]; }
        public int block(int x, int y, int z) { return c(x, y, z)[0]; }
        public int fluidLevel(int x, int y, int z) { return c(x, y, z)[3]; }
        public boolean loaded(int x, int z) { return true; }
        List<int[]> places() { List<int[]> l = new ArrayList<>(); for (String s : cells.keySet()) { if (cells.get(s)[1] == 0) continue; String[] p = s.split(","); l.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}); } return l; }
    }

    public static void main(String[] args) throws Exception {
        int BL = MarshintineIndustry.BELT, CH = MarshintineIndustry.CHUTE, AX = MarshintineIndustry.AXLE, WW = MarshintineIndustry.WATERWHEEL, HS = MarshintineIndustry.HOUSING;
        check("belt 1284 (walk-through) and chute 1285 are industry blocks", BL == 1284 && CH == 1285 && MarshintineItemRegistry.LAST_EXTRA >= 1285 && MarshintineFlatBlocks.isFlat(BL) && MarshintineFlatBlocks.isFlat(CH)
                && MarshintineIndustry.owns(BL) && MarshintineIndustry.owns(CH) && !MarshintineIndustry.isMachine(BL) && !MarshintineIndustry.isMachine(CH)
                && MarshintineFlatBlocks.carrier(BL) == 230 && MarshintineFlatBlocks.carrier(CH) == 195 && MarshintineItemRegistry.get(BL) != null && MarshintineItemRegistry.get(CH) != null);
        check("recipes: six belts, two chutes", Arrays.equals(craft(new int[]{30, 30, 30, 10, AX, 10, 0, 0, 0}), new int[]{BL, 6}) && Arrays.equals(craft(new int[]{10, 0, 10, 10, 85, 10, 0, 10, 0}), new int[]{CH, 2}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{0, 10, 0, 10, AX, 10, 0, 85, 0}), new int[]{HS, 1}) && Arrays.equals(craft(new int[]{30, 12, 30, 12, AX, 12, 30, 12, 30}), new int[]{MarshintineIndustry.WINDMILL, 1})
                && Arrays.equals(craft(new int[]{85, 85, 85, 10, AX, 10, 10, 85, 10}), new int[]{MarshintineIndustry.BORE, 1}));

        // ---- the belt's network ----
        W w = new W();
        w.water(0, 10, 1); w.part(0, 10, 0, WW, 0);   /* a waterwheel turning along z */
        w.part(0, 10, -1, AX, 2);
        for (int z = -2; z >= -5; z--) w.part(0, 10, z, BL, 0);   /* four belts in a line north */
        w.part(1, 10, -5, BL, 1); w.part(2, 10, -5, BL, 1);   /* turning east at the end */
        MarshintineIndustry.solve(w, w.places(), 1f);
        float s0 = MarshintineIndustry.speedAt(0, 10, -2), s1 = MarshintineIndustry.speedAt(2, 10, -5);
        float[] pw = MarshintineIndustry.POWER.get(MarshintineIndustry.key(0, 10, -2));
        check("an axle turns a belt line, round its corner (4 power, 6 belts need 3)", s0 == 1f && s1 == 1f && pw != null && pw[0] == 4f && pw[1] == 3f);
        for (int z = -6; z >= -11; z--) w.part(0, 10, z, BL, 0);
        w.part(1, 10, -11, BL, 1); w.part(2, 10, -11, BL, 1);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("more belts than the wheel can drive run slower", MarshintineIndustry.speedAt(0, 10, -2) > 0.5f && MarshintineIndustry.speedAt(0, 10, -2) < 1f);
        W lone = new W(); lone.part(5, 10, 5, BL, 0); lone.part(5, 10, 6, BL, 0);
        MarshintineIndustry.solve(lone, lone.places(), 1f);
        check("a belt with nothing turning it stands still", MarshintineIndustry.speedAt(5, 10, 5) == 0f);
        check("a belt joins only at its level (no turning up or down)", MarshintineIndustry.reaches(BL, 0, 1, 0, 0) && MarshintineIndustry.reaches(BL, 0, 0, 0, 1) && !MarshintineIndustry.reaches(BL, 0, 0, 1, 0) && !MarshintineIndustry.reaches(BL, 0, 0, -1, 0));
        check("a chute takes no turning", !MarshintineIndustry.reaches(CH, 0, 1, 0, 0) && !MarshintineIndustry.reaches(CH, 0, 0, 1, 0));

        // ---- moving along ----
        double[] m = MarshintineIndustry.beltMove(0, 3.5, 7.5, 1f, 0.5f);
        check("a north belt carries half a block in half a second at full speed", Math.abs(m[0] - 3.5) < 1e-9 && Math.abs(m[1] - 7.0) < 1e-9);
        m = MarshintineIndustry.beltMove(1, 3.2, 7.9, 0.5f, 1f);
        check("an east belt at half speed: half a block, drawn to its middle", Math.abs(m[0] - 3.7) < 1e-9 && m[1] < 7.9 && m[1] >= 7.5);
        m = MarshintineIndustry.beltMove(2, 3.5, 7.5, 1f, 0.25f); double[] m3 = MarshintineIndustry.beltMove(3, 3.5, 7.5, 1f, 0.25f);
        check("south and west", Math.abs(m[1] - 7.75) < 1e-9 && Math.abs(m3[0] - 3.25) < 1e-9);
        check("items run away from you: placed facing north it carries north", Arrays.equals(MarshintineIndustry.front(MarshintineBlockStates.facingFromYaw(0)), new int[]{0, -1}));

        // ---- chests and machines ----
        int[] ids = new int[27], counts = new int[27];
        check("into an empty chest", MarshintineIndustry.insert(ids, counts, 171, 1, false) == 1 && ids[0] == 171 && counts[0] == 1);
        for (int i = 1; i < 27; i++) { ids[i] = 3; counts[i] = 64; } counts[0] = 64;
        check("a full chest takes nothing (and simulate changes nothing)", MarshintineIndustry.insert(ids, counts, 171, 1, true) == 0 && MarshintineIndustry.insert(ids, counts, 98, 1, false) == 0 && counts[0] == 64);
        MarshintineIndustry.Box b = new MarshintineIndustry.Box();
        check("a millstone takes cobblestone, not logs", MarshintineIndustry.canLoad(MarshintineIndustry.MILLSTONE, b, 171, 1) == 1 && MarshintineIndustry.canLoad(MarshintineIndustry.MILLSTONE, b, 4, 1) == 0);
        b.in = 171; b.inCount = 64;
        check("nor more than it holds, nor a second kind", MarshintineIndustry.canLoad(MarshintineIndustry.MILLSTONE, b, 171, 1) == 0 && MarshintineIndustry.canLoad(MarshintineIndustry.MILLSTONE, b, 98, 1) == 0);
        check("the harvester and bore rig take nothing in", MarshintineIndustry.canLoad(MarshintineIndustry.HARVESTER, null, 171, 1) == 0 && MarshintineIndustry.canLoad(MarshintineIndustry.BORE, null, 171, 1) == 0);
        check("the saw and the trip hammer take their own", MarshintineIndustry.canLoad(MarshintineIndustry.SAW, null, 4, 3) == 3 && MarshintineIndustry.canLoad(MarshintineIndustry.HAMMER, null, 83, 1) == 1);

        // ---- the look ----
        check("models: belt rails and belting, chute funnel", MarshintineIndustry.still(BL).size() >= 5 && MarshintineIndustry.still(CH).size() >= 8);
        check("icons drawn", opaque(MarshintineIndustry.iconAt(BL, 32)) > 60 && opaque(MarshintineIndustry.iconAt(CH, 32)) > 150);

        // ---- the game ----
        String g = src("MarshintineIndustry.java");
        check("belts move drops each frame, hold them up, and hand them on at the end", g.contains("belts(app, dt);") && g.contains("if (d.y < by + 0.2) { d.y = by + 0.2; d.vy = 0; }") && g.contains("deliver(app, nx, by, nz, d.blockId, false, 0)"));
        check("named or enchanted things are never stuffed into chests", g.contains("d.tag == 0 && deliver(") && g.contains("if (d.tag != 0 || (int) Math.floor(d.x) != x"));
        check("drops set on belts wait until the list isn't being walked", g.contains("PENDING.add(d)") && g.contains("app.drops.addAll(PENDING); PENDING.clear();") && !g.contains("app.drops.add(d); }"));
        check("chutes chain (to a limit) and tell co-op when chests change", g.contains("if (flat == CHUTE) return deliver(app, x, y - 1, z, id, simulate, depth + 1);") && g.contains("depth > CHUTE_CHAIN")
                && g.contains("if (!simulate && app.social != null) app.social.containerChanged(ck);"));
        check("a chute pulls from a machine's work above it", g.contains("} else if (isMachine(aflat)) {") && g.contains("if (--b.outCount <= 0) { b.outCount = 0; b.out = 0; }"));
        check("a belt full of things takes no more", g.contains("if (crowd >= BELT_CROWD) return false;"));

        System.out.println("V01225BeltsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01225 BELTS AND CHUTES CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
