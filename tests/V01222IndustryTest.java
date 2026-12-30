package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.222 Highland Industry I: waterwheels, windmills, axles, gear housings, millstones and saw benches. */
public class V01222IndustryTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }

    /** A test world: blocks, flattened ids, metas and fluid levels by place; air everywhere else. */
    static final class W implements MarshintineIndustry.World {
        final Map<String, int[]> cells = new HashMap<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        void set(int x, int y, int z, int block, int flat, int meta, int fluid) { cells.put(k(x, y, z), new int[]{block, flat, meta, fluid}); }
        void part(int x, int y, int z, int flat, int meta) { set(x, y, z, 195, flat, meta, 0); }
        int[] c(int x, int y, int z) { return cells.getOrDefault(k(x, y, z), new int[4]); }
        public int flat(int x, int y, int z) { return c(x, y, z)[1]; }
        public int meta(int x, int y, int z) { return c(x, y, z)[2]; }
        public int block(int x, int y, int z) { return c(x, y, z)[0]; }
        public int fluidLevel(int x, int y, int z) { return c(x, y, z)[3]; }
        public boolean loaded(int x, int z) { return true; }
        List<int[]> places() { List<int[]> l = new ArrayList<>(); for (String s : cells.keySet()) { String[] p = s.split(","); if (MarshintineIndustry.owns(flat(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])))) l.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}); } return l; }
    }
    static void load(int x, int y, int z, int id, int n) { MarshintineIndustry.Box b = MarshintineIndustry.box(MarshintineStorage.chestKey(x, y, z)); b.in = id; b.inCount = n; }

    public static void main(String[] args) throws Exception {
        int AX = MarshintineIndustry.AXLE, HO = MarshintineIndustry.HOUSING, WW = MarshintineIndustry.WATERWHEEL, WM = MarshintineIndustry.WINDMILL, MS = MarshintineIndustry.MILLSTONE, SB = MarshintineIndustry.SAW;
        boolean reg = MarshintineItemRegistry.LAST_EXTRA >= 1277;
        for (int id = 1272; id <= 1277; id++) if (MarshintineItemRegistry.get(id) == null || !MarshintineFlatBlocks.isFlat(id) || MarshintineFlatBlocks.carrier(id) != 195 || !MarshintineIndustry.owns(id)) reg = false;
        check("six blocks, 1272..1277, solid flattened models", reg && AX == 1272 && SB == 1277);
        check("recipes: axle, housing, waterwheel, windmill, millstone, saw bench", Arrays.equals(craft(new int[]{12, 0, 0, 10, 0, 0, 12, 0, 0}), new int[]{AX, 4})
                && Arrays.equals(craft(new int[]{10, 10, 10, 10, AX, 10, 10, 10, 10}), new int[]{WW, 1}) && Arrays.equals(craft(new int[]{30, 12, 30, 12, AX, 12, 30, 12, 30}), new int[]{WM, 1})
                && Arrays.equals(craft(new int[]{171, 171, 171, 0, AX, 0, 171, 171, 171}), new int[]{MS, 1}) && Arrays.equals(craft(new int[]{0, 10, 0, 10, AX, 10, 0, 85, 0}), new int[]{HO, 1})
                && Arrays.equals(craft(new int[]{0, 85, 0, 10, 10, 10, 12, 0, 12}), new int[]{SB, 1}));
        check("planks of any wood will do", Arrays.equals(craft(new int[]{12, 0, 0, MarshintineWoods.PINE_PLANKS, 0, 0, 12, 0, 0}), new int[]{AX, 4}));
        check("the millstone grinds", Arrays.equals(MarshintineIndustry.work(MS, 171), new int[]{98, 1}) && Arrays.equals(MarshintineIndustry.work(MS, 98), new int[]{57, 1})
                && Arrays.equals(MarshintineIndustry.work(MS, 229), new int[]{57, 4}) && Arrays.equals(MarshintineIndustry.work(MS, MarshintineItemRegistry.BONE), new int[]{463, 4}) && MarshintineIndustry.work(MS, 4) == null);
        check("the saw bench saws: six planks from a log, four sticks from planks", Arrays.equals(MarshintineIndustry.work(SB, 4), new int[]{10, 6}) && Arrays.equals(MarshintineIndustry.work(SB, MarshintineWoods.PINE_LOG), new int[]{MarshintineWoods.PINE_PLANKS, 6})
                && Arrays.equals(MarshintineIndustry.work(SB, 10), new int[]{12, 4}) && MarshintineIndustry.work(SB, 171) == null);
        check("an axle passes turning along its axis only", MarshintineIndustry.reaches(AX, 2, 0, 0, 1) && MarshintineIndustry.reaches(AX, 2, 0, 0, -1) && !MarshintineIndustry.reaches(AX, 2, 1, 0, 0)
                && MarshintineIndustry.reaches(AX, 1, 0, 1, 0) && !MarshintineIndustry.reaches(AX, 1, 0, 0, 1) && MarshintineIndustry.reaches(HO, 0, 1, 0, 0) && MarshintineIndustry.reaches(HO, 0, 0, -1, 0));

        // a waterwheel in a still pool driving two millstones through a gear housing
        W w = new W();
        w.part(0, 64, 0, WW, 0); w.set(0, 63, 0, 6, 0, 0, 0);
        w.part(0, 64, 1, AX, 2); w.part(0, 64, 2, HO, 0); w.part(1, 64, 2, MS, 0); w.part(-1, 64, 2, MS, 0);
        MarshintineIndustry.BOXES.clear();
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("turning freely with nothing to do: full speed", MarshintineIndustry.speedAt(1, 64, 2) == 1f && MarshintineIndustry.speedAt(0, 64, 1) == 1f);
        check("a still pool gives 4 power", MarshintineIndustry.output(w, WW, 0, 0, 64, 0, 1f) == 4f);
        load(1, 64, 2, 171, 10); load(-1, 64, 2, 171, 10);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("two working millstones need 8: half speed", Math.abs(MarshintineIndustry.speedAt(1, 64, 2) - 0.5f) < 1e-4 && Math.abs(MarshintineIndustry.speedAt(0, 64, 0) - 0.5f) < 1e-4);
        w.set(0, 63, 0, 6, 0, 0, 3);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("flowing water gives 8: full speed again", MarshintineIndustry.output(w, WW, 0, 0, 64, 0, 1f) == 8f && MarshintineIndustry.speedAt(-1, 64, 2) == 1f);
        w.set(0, 63, 0, 0, 0, 0, 0);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("out of the water it stops", MarshintineIndustry.speedAt(1, 64, 2) == 0f);
        w.set(0, 63, 0, 6, 0, 0, 0); w.part(0, 64, 1, AX, 0);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("an axle set the wrong way breaks the line", MarshintineIndustry.speedAt(1, 64, 2) == 0f && MarshintineIndustry.speedAt(0, 64, 0) > 0f);
        w.part(0, 64, 1, AX, 2); w.part(0, 64, 3, MS, 0); load(0, 64, 3, 171, 1);
        w.part(0, 64, 4, AX, 2);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("a machine takes power but doesn't pass it on", MarshintineIndustry.speedAt(0, 64, 4) == 0f && MarshintineIndustry.speedAt(0, 64, 3) > 0f);

        // the windmill
        W m = new W(); m.part(0, 120, 0, WM, 0);
        float high = MarshintineIndustry.output(m, WM, 0, 0, 120, 0, 1f), storm = MarshintineIndustry.output(m, WM, 0, 0, 120, 0, 1.8f);
        W low = new W(); low.part(0, 66, 0, WM, 0);
        float near = MarshintineIndustry.output(low, WM, 0, 0, 66, 0, 1f);
        check("a windmill gives more the higher it stands, more in a storm", high > near && near >= 2f && high <= 16f && storm > high);
        m.set(1, 121, -1, 3, 0, 0, 0); m.set(-1, 119, -1, 3, 0, 0, 0); m.set(2, 120, -1, 3, 0, 0, 0);
        check("its sails need open air, a block out in front", MarshintineIndustry.output(m, WM, 0, 0, 120, 0, 1f) == 0f);
        W tower = new W(); tower.part(0, 120, 0, WM, 0); for (int y = 100; y < 120; y++) tower.set(0, y, 0, 3, 0, 0, 0);
        check("its own tower is no trouble: the sails turn in front of it", MarshintineIndustry.output(tower, WM, 0, 0, 120, 0, 1f) > 0f);
        W side = new W(); side.part(0, 120, 0, WM, 1); side.set(0, 121, 1, 3, 0, 0, 0);
        check("turned to face east, its sails sweep the north-south plane", MarshintineIndustry.output(side, WM, 1, 0, 120, 0, 1f) > 0f && MarshintineIndustry.axisOf(WM, 1) == 0);

        // the work
        MarshintineIndustry.Box b = new MarshintineIndustry.Box(); b.in = 171; b.inCount = 2;
        boolean out = false; for (int i = 0; i < 39; i++) out |= MarshintineIndustry.step(MS, b, 1f, 0.1f);
        check("a millstone at full speed grinds a cobble in four seconds", !out && MarshintineIndustry.step(MS, b, 1f, 0.11f) && b.out == 98 && b.outCount == 1 && b.inCount == 1);
        MarshintineIndustry.Box h = new MarshintineIndustry.Box(); h.in = 4; h.inCount = 1;
        for (int i = 0; i < 39; i++) MarshintineIndustry.step(SB, h, 0.5f, 0.1f);
        check("at half speed it takes twice as long", h.outCount == 0 && MarshintineIndustry.step(SB, h, 0.5f, 0.15f) && h.outCount == 6 && h.inCount == 0 && h.in == 0);
        MarshintineIndustry.Box f = new MarshintineIndustry.Box(); f.in = 4; f.inCount = 5; f.out = 10; f.outCount = 60;
        check("full: it waits to be emptied", !MarshintineIndustry.step(SB, f, 1f, 10f) && !MarshintineIndustry.working(SB, f));
        check("without power nothing happens", !MarshintineIndustry.step(MS, b, 0f, 100f));
        MarshintineIndustry.Box sp = MarshintineIndustry.box("t:spill"); sp.in = 171; sp.inCount = 3; sp.out = 98; sp.outCount = 2;
        List<int[]> spill = MarshintineIndustry.broken("t:spill");
        check("broken, it spills what it held", spill.size() == 2 && spill.get(0)[1] == 3 && spill.get(1)[1] == 2 && MarshintineIndustry.peek("t:spill") == null);

        Path tmp = Files.createTempDirectory("ind");
        Files.createDirectories(MarshintineRealmLayout.dataDir(tmp));
        MarshintineIndustry.open(tmp); MarshintineIndustry.Box sv = MarshintineIndustry.box("1,64,2"); sv.in = 98; sv.inCount = 7; sv.out = 57; sv.outCount = 3; sv.done = 0.5f;
        MarshintineIndustry.save(); MarshintineIndustry.open(null); MarshintineIndustry.open(tmp);
        MarshintineIndustry.Box back = MarshintineIndustry.peek("1,64,2");
        check("machines remember their load (industry.txt)", back != null && back.in == 98 && back.inCount == 7 && back.out == 57 && back.outCount == 3 && Math.abs(back.done - 0.5f) < 1e-4);
        MarshintineIndustry.open(null);

        boolean icons = true; for (int id = 1272; id <= 1277; id++) if (opaque(MarshintineIndustry.iconAt(id, 64)) < 300) icons = false;
        check("icons", icons);
        boolean inside = true; for (int id = 1272; id <= 1277; id++) { for (float[] q : MarshintineIndustry.still(id)) if (q[1] < -0.01f || q[4] > 16.01f) inside = false; }
        check("still parts stay in their block", inside);

        String app = src("MarshintineGameApp.java"), mb = src("MarshintineMeshBuilder.java");
        check("wired: tick, render, use, place", app.contains("MarshintineIndustry.tick(this, dt);") && app.contains("MarshintineIndustry.render(this);") && app.contains("MarshintineIndustry.use(this, flatHere, x, y, z)") && app.contains("return MarshintineIndustry.place(this, held & 0xFFFF);"));
        check("wired: meshed as entities, not cubes", mb.contains("MarshintineIndustry.found(s.baseWx + lx") && mb.contains("MarshintineIndustry.begin()") && mb.contains("MarshintineIndustry.publish("));
        check("wired: spilled when broken, kept by place, saved with the realm", src("MarshintineMachinesGlue.java").contains("MarshintineIndustry.broken(") && src("MarshintineMechanisms.java").contains("MarshintineIndustry.isMachine(full)")
                && src("MarshintineWorldLifecycle.java").contains("MarshintineIndustry.open(dir)") && MarshintineMechanisms.keepsByPlace(MS, 0) && MarshintineMechanisms.keepsByPlace(SB, 0) && !MarshintineMechanisms.keepsByPlace(AX, 0));
        check("chests: one above feeds a machine, one below takes its work", src("MarshintineIndustry.java").contains("feedFromAbove(app, f, b, p[0], p[1], p[2]);") && src("MarshintineIndustry.java").contains("emptyBelow(app, b, p[0], p[1], p[2]);"));
        check("items.rbis and IDS.md", Files.readString(Paths.get("data/marshintine_items.rbis")).contains("{ id: 1277, key: \"saw_bench\"") && Files.readString(Paths.get("IDS.md")).contains("| 1272 | timber_axle |"));

        System.out.println("V01222IndustryTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01222 INDUSTRY CHECKS PASSED");
        System.exit(0);
    }
}
