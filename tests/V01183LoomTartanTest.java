package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.183 weaving tartan at the Loom: twelve setts, six of them the Loom's own. */
public class V01183LoomTartanTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        check("ids 1154..1165", MarshintineItemRegistry.LAST_EXTRA == 1165 && MarshintineColour.TARTAN_B0 == 1154 && MarshintineColour.LAST_B == 1165 && MarshintineColour.ALL_SETTS == 12);
        boolean all = true; for (int id = 1154; id <= 1165; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "HOLLOW CATHEDRAL TARTAN".equals(MarshintineItemRegistry.get(1155).displayName) && "STORM SENTINEL TARTAN CARPET".equals(MarshintineItemRegistry.get(1165).displayName));
        for (int s = 0; s < 12; s++) { int sum = 0; for (int[] b : MarshintineColour.SETT[s]) sum += b[1]; check(MarshintineColour.SETT_NAME[s] + " half-sett is 32 threads", sum == 32); }
        Set<String> setts = new HashSet<>(); for (int[][] st : MarshintineColour.SETT) setts.add(Arrays.deepToString(st));
        check("twelve different setts", setts.size() == 12 && MarshintineColour.SETT_NAME.length == 12 && MarshintineColour.SETT_KEY.length == 12);
        check("the sett of a block or carpet", MarshintineColour.settOf(974) == 0 && MarshintineColour.settOf(985) == 5 && MarshintineColour.settOf(1154) == 6 && MarshintineColour.settOf(1165) == 11 && MarshintineColour.settOf(986) == -1);
        check("blocks, carpets and tiles both ways", MarshintineColour.tartanBlock(7) == 1155 && MarshintineColour.tartanCarpet(7) == 1161 && MarshintineColour.tartanTile(7) == 425 && MarshintineColour.tartanTile(2) == 376);
        check("new tartans are wool cubes, their carpets thin", MarshintineFlatBlocks.carrier(1154) == 30 && MarshintineFlatBlocks.shape(1160) == MarshintineFlatBlocks.SHAPE_CARPET && MarshintineColour.isTartan(1159) && MarshintineColour.isCarpet(1163));
        check("two Loom tartans make three carpets", Arrays.equals(craft(new int[]{1156, 1156, 0, 0, 0, 0, 0, 0, 0}), new int[]{1162, 3}));
        check("the Loom's own setts aren't on the workbench", MarshintineFlatBlocks.get(1154).about().startsWith("Woven at the Loom"));
        check("tiles after the drying rack's", MarshintineColour.T_TARTAN_B0 == MarshintineDrying.TILE_LAST + 1 + 0 || MarshintineColour.T_TARTAN_B0 == 424);
        int[] f = MarshintineColour.face(425, 64), g = MarshintineColour.face(MarshintineColour.T_TARTAN0, 64);
        check("a new sett weaves its own cloth", !Arrays.equals(f, g));
        int[] sheet = MarshintineAtlasExt.extendTerrain(new int[1024 * 1024], 1024, 1024), at = MarshintineAtlasExt.tile(429), fr = MarshintineColour.face(429, 64);
        boolean painted = true; for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (sheet[(at[1] * 64 + y) * 1024 + at[0] * 64 + x] != fr[y * 64 + x]) painted = false;
        check("the Storm Sentinel on the terrain sheet", painted);
        boolean icons = true; for (int id = 1154; id <= 1165; id++) { int[] ic = MarshintineAtlasExt.pagedArt(id, 32); int solid = 0; for (int v : ic) if ((v >>> 24) != 0) solid++; if (solid < 200) icons = false; }
        check("every new tartan has a picture", icons);

        // the Loom
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("lt").resolve("realms.txt"));
        MarshintineLoom.page = 3; MarshintineLoom.selected = -1;
        check("needs wool", MarshintineLoom.result(m) == null && MarshintineLoom.note.contains("WOOL"));
        m.loomIds[0] = MarshintineColour.WOOL0 + 4; m.loomCounts[0] = 1;
        check("needs two", MarshintineLoom.result(m) == null);
        m.loomCounts[0] = 5;
        check("needs a dye", MarshintineLoom.result(m) == null && MarshintineLoom.note.contains("DYE"));
        m.loomIds[1] = 217; m.loomCounts[1] = 3;
        check("needs a sett chosen", MarshintineLoom.result(m) == null && MarshintineLoom.note.contains("SETT"));
        MarshintineLoom.selected = 9;
        int[] r = MarshintineLoom.result(m);
        check("weaves the gorse tartan", r != null && r[0] == 1157 && r[1] == 2 && r[2] == 1);
        MarshintineLoom.take(m);
        check("four come off the loom, two wool and one dye go", m.cursorId == 1157 && m.cursorCount == 4 && m.loomCounts[0] == 3 && m.loomCounts[1] == 2);
        MarshintineLoom.take(m);
        check("more stacks on the cursor", m.cursorCount == 8 && m.loomCounts[0] == 1 && m.loomCounts[1] == 1);
        MarshintineLoom.take(m);
        check("not with one wool left", m.cursorCount == 8 && m.loomCounts[0] == 1);
        MarshintineLoom.selected = 0; m.loomCounts[0] = 4;
        MarshintineLoom.take(m);
        check("a different sett won't stack on the cursor", m.cursorId == 1157 && m.cursorCount == 8 && m.loomCounts[0] == 4);
        check("wool and banners both go in the first slot", MarshintineLoom.fits(0, MarshintineColour.WOOL0 + 18) && MarshintineLoom.fits(0, MarshintineBanners.BANNER) && !MarshintineLoom.fits(0, 1154));
        MarshintineLoom.page = 0; MarshintineLoom.selected = -1;
        check("the banner pages still want a banner", MarshintineLoom.result(m) == null && MarshintineLoom.note.contains("BANNER"));
        String loom = src("MarshintineLoom.java");
        check("a fourth page, its swatches woven at full size", loom.contains("button(m, sx + 224, sy + 6, 68, \"TARTAN\", page == 3)") && loom.contains("MarshintineColour.face(MarshintineColour.tartanTile(k), 64)"));

        System.out.println("V01183LoomTartanTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01183 LOOM TARTAN CHECKS PASSED");
        System.exit(0);
    }
}
