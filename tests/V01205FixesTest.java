package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.205 Playtest Fixes: lava, beds, doors, slabs, the wayfinder compass, moorland granite, lanterns, water sounds, cubes. */
public class V01205FixesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        String mesh = src("MarshintineMeshBuilder.java"), app = src("MarshintineGameApp.java"), in = src("MarshintineInputHandler.java");
        /* lava */
        check("lava is shaped by emitLava, not drawn as a cube", mesh.contains("if (b == WATER) return false;   /* v0.1.205") && mesh.contains("emitLava(lx, y, lz); continue; }"));
        check("lava slopes at its corners", mesh.contains("private float lavaCorner(") && mesh.contains("lavaCorner(lx + 1, y, lz + 1)"));
        int[] lt = MarshintineLavaArt.lava16();
        boolean opaque = true; Set<Integer> cols = new HashSet<>(); for (int p : lt) { opaque &= (p >>> 24) == 255; cols.add(p & 0xFFFFFF); }
        check("the new lava face is opaque and varied", opaque && cols.size() >= 8);
        boolean seamless = true; for (int i = 0; i < 16; i++) seamless &= Math.abs(MarshintineLavaArt.heat(0, i) - MarshintineLavaArt.heat(16, i)) < 0.05 && Math.abs(MarshintineLavaArt.heat(i, 0) - MarshintineLavaArt.heat(i, 16)) < 0.05;
        check("the lava face tiles seamlessly", seamless);
        /* beds */
        check("coloured beds can be placed", MarshintineInputHandler.placesAsBlock(MarshintineBanners.FIRST_BED) && MarshintineInputHandler.placesAsBlock(MarshintineBanners.FIRST_BED + 6) && MarshintineInputHandler.placesAsBlock(MarshintineBanners.DYEABLE_BED));
        int[] foot = MarshintineAtlasMap.terrainTile(29, 0), head = MarshintineAtlasMap.terrainTile(31, 0);
        check("the bed's foot is the blanket half, the head the pillow half", foot[0] == 6 && foot[1] == 8 && head[0] == 7 && head[1] == 8);
        check("the Highland Bed wears whole tartan with a real sheet", mesh.contains("MarshintineBedArt.T_TARTAN") && mesh.contains("(br + bg + bb < 2.999f || tartan)"));
        int[] tt = MarshintineBedArt.tartan16(); Set<Integer> tc = new HashSet<>(); for (int p : tt) tc.add(p);
        check("the tartan is woven in several colours", tc.size() >= 10);
        /* doors */
        int[] dt = MarshintineDoorArt.half(true), db = MarshintineDoorArt.half(false);
        int woody = 0; for (int p : db) { int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255; if (r > g && g > b && r - b > 40) woody++; }
        check("the timber door is wood-coloured", woody > 150);
        boolean glass = false; for (int p : dt) { int r = (p >> 16) & 255, b = p & 255; if (b > r + 20) glass = true; }
        check("its upper half has a window", glass);
        check("the timber door uses its own tiles", mesh.contains("MarshintineDoorArt.T_TOP : MarshintineDoorArt.T_BOTTOM") && !Files.readString(Paths.get("data/marshintine_blocks.rbis")).contains("name: \"Timber Door\", tile: [2, 5]"));
        /* slabs */
        int stone = MarshintineNaturalSlabs.metaFor(1 == 1 ? 3 : 0), dirt = MarshintineNaturalSlabs.metaFor(2);
        check("a stone slab gives a cobblestone slab", MarshintineNaturalSlabs.drop(stone) == 179);
        int a = MarshintineNaturalSlabs.drop(dirt), b = MarshintineNaturalSlabs.drop(dirt), c = MarshintineNaturalSlabs.drop(dirt), d = MarshintineNaturalSlabs.drop(dirt);
        check("two dirt slabs give one dirt block", (a == 2 ? 1 : 0) + (b == 2 ? 1 : 0) + (c == 2 ? 1 : 0) + (d == 2 ? 1 : 0) == 2 && a + b + c + d == 4);
        /* compass */
        check("ahead is 0, right is 90", Math.abs(MarshintineWayfinderCompass.bearing(0, 0, 0f, 0, -10)) < 0.01 && Math.abs(MarshintineWayfinderCompass.bearing(0, 0, 0f, 10, 0) - 90) < 0.01);
        check("turning round turns the needle", Math.abs(Math.abs(MarshintineWayfinderCompass.bearing(0, 0, 180f, 0, -10)) - 180) < 0.01 && Math.abs(MarshintineWayfinderCompass.bearing(0, 0, 90f, 10, 0)) < 0.01);
        MarshintineStorage.dimension = 0;
        MarshintineWayfinderCompass.marked = false; MarshintineWayfinderCompass.fell = false;
        check("home is known in the Highlands only", MarshintineWayfinderCompass.known(0, 0) && !MarshintineWayfinderCompass.known(0, 3) && !MarshintineWayfinderCompass.known(1, 0));
        Path tmp = Files.createTempDirectory("compass205");
        MarshintineWayfinderCompass.open(tmp);
        MarshintineWayfinderCompass.died(12.5, -40.25);
        MarshintineWayfinderCompass.marked = true; MarshintineWayfinderCompass.markDim = 0; MarshintineWayfinderCompass.markX = 3; MarshintineWayfinderCompass.markZ = 4; MarshintineWayfinderCompass.save();
        MarshintineWayfinderCompass.open(tmp);
        check("the mark and the last fall are kept", MarshintineWayfinderCompass.fell && MarshintineWayfinderCompass.fallX == 12.5 && MarshintineWayfinderCompass.fallZ == -40.25 && MarshintineWayfinderCompass.marked && MarshintineWayfinderCompass.markZ == 4);
        MarshintineWayfinderCompass.open(null);
        check("the compass is hooked in", in.contains("MarshintineWayfinderCompass.rightClick(app") && app.contains("MarshintineWayfinderCompass.render(this, menu") && app.contains("MarshintineWayfinderCompass.died(px, pz)")
                && src("MarshintineWorldLifecycle.java").contains("MarshintineWayfinderCompass.open(dir)") && src("MarshintineWorldLifecycle.java").contains("MarshintineWayfinderCompass.save()"));
        /* moorland */
        check("generation 178 weathers moorland granite", MarshintineWorld114.GEN_VERSION >= 178 && MarshintineWorld114.MOOR_VERSION == 178 && src("MarshintineWorld114.java").contains("boolean weathered = granite && moor178(s)"));
        /* lanterns */
        check("old lanterns are drawn as the new Iron Lantern", mesh.contains("emitParts(wx, y, wz, MarshintineLanterns.IRON_LANTERN, 0)") && mesh.contains("MarshintineSwingLanterns.found(wx, y, wz, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING)"));
        /* sounds */
        float[] st = SoundEngine.waterFloat(true, 0.5, 7L);
        int peak = 0; float pv = 0; for (int i = 0; i < st.length; i++) if (Math.abs(st[i]) > pv) { pv = Math.abs(st[i]); peak = i; }
        check("a swimming stroke peaks early and drains away (not a breath)", peak < st.length / 3);
        float[] shore = MarshintineAmbience.loop(MarshintineAmbience.Bed.WATER);
        double hi = 0, all = 0; for (int i = 1; i < shore.length; i++) { double dd = shore[i] - shore[i - 1]; hi += dd * dd; all += shore[i] * shore[i]; }
        check("the shore is a soft low wash, not hiss", all > 0 && hi / all < 0.05);
        /* cubes */
        check("dropped blocks are little cubes", app.contains("if (heldAsCube(d.blockId & 0xFFFF)) {   /* v0.1.205") && app.contains("flatFace(id, f == 0 ? 0 : (f == 1 ? 2 : 1))"));
        System.out.println("V01205FixesTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01205 FIXES CHECKS PASSED");
    }
}
