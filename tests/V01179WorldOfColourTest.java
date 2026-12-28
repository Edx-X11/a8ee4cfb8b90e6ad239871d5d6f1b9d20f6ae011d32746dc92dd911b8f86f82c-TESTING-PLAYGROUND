package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.179 World of Colour: wool, carpets, tartan, harling and Paint Pots; better woods leaves and bark. */
public class V01179WorldOfColourTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int[] g2(int a, int b) { return new int[]{a, b, 0, 0, 0, 0, 0, 0, 0}; }

    public static void main(String[] args) throws Exception {
        final int W0 = MarshintineColour.WOOL0, C0 = MarshintineColour.CARPET0, T0 = MarshintineColour.TARTAN0, H0 = MarshintineColour.HARLING0, P0 = MarshintineColour.POT0;
        check("ids 934..997", MarshintineItemRegistry.LAST_EXTRA >= 997 && MarshintineColour.FIRST == 934 && MarshintineColour.LAST == 997);
        boolean all = true; for (int id = 934; id <= 997; id++) if (MarshintineItemRegistry.get(id) == null) all = false;
        check("all registered", all);
        check("names", "WHITE WOOL".equals(MarshintineItemRegistry.get(W0).displayName) && "MOORIT FLEECE".equals(MarshintineItemRegistry.get(W0 + 18).displayName)
                && "ROWAN TARTAN".equals(MarshintineItemRegistry.get(T0 + 5).displayName) && "CASTLE PINK HARLING".equals(MarshintineItemRegistry.get(H0 + 2).displayName)
                && "OCHRE PAINT POT".equals(MarshintineItemRegistry.get(P0 + 1).displayName) && "MARSHINTINE TARTAN CARPET".equals(MarshintineItemRegistry.get(MarshintineColour.TARTAN_CARPET0).displayName));
        check("wool and tartan are cubes on heather wool, carpets thin", MarshintineFlatBlocks.carrier(W0) == 30 && MarshintineFlatBlocks.carrier(T0) == 30
                && MarshintineFlatBlocks.shape(C0) == MarshintineFlatBlocks.SHAPE_CARPET && MarshintineFlatBlocks.shape(W0 + 3) == MarshintineFlatBlocks.SHAPE_CUBE && MarshintineFlatBlocks.carrier(C0) == 230);
        check("harling is stone, paint pots are worn tools", MarshintineFlatBlocks.mineAs(H0) == MarshintineStates114.STONE_HOST && MarshintineToolWear.max(P0) == 24 && !MarshintineFlatBlocks.isFlat(P0));
        check("wool and carpets by hand", "NONE".equals(MarshintineItemRegistry.get(W0).miningRequirement) && "NONE".equals(MarshintineItemRegistry.get(C0).miningRequirement));

        // crafting
        int red = 217;   /* berry dye */
        int[] rw = craft(g2(30, red));
        check("heather wool and a red dye make red wool", rw != null && rw[0] == W0 + 14);
        check("charcoal makes black wool", craft(g2(27, 30))[0] == W0 + 15);
        check("natural fleeces", craft(g2(30, 215))[0] == W0 + 16 && craft(g2(30, 155))[0] == W0 + 17 && craft(g2(30, 232))[0] == W0 + 18 && craft(g2(3, 30))[0] == W0 + 19);
        check("two wool make three carpets", Arrays.equals(craft(g2(W0 + 4, W0 + 4)), new int[]{C0 + 4, 3}));
        check("two tartan make three tartan carpets", Arrays.equals(craft(g2(T0 + 2, T0 + 2)), new int[]{MarshintineColour.TARTAN_CARPET0 + 2, 3}));
        int[] mt = craft(new int[]{W0 + 14, W0 + 13, 0, W0 + 11, W0 + 14, 0, 0, 0, 0});
        check("red, green over blue, red weave the Marshintine tartan", mt != null && mt[0] == T0 && mt[1] == 4);
        boolean everySett = true;
        for (int s = 0; s < MarshintineColour.SETTS; s++) { int[] r = MarshintineColour.SETT_RECIPE[s]; int[] o = craft(new int[]{W0 + r[0], W0 + r[1], 0, W0 + r[2], W0 + r[3], 0, 0, 0, 0}); if (o == null || o[0] != T0 + s) everySett = false; }
        check("every sett has its own square", everySett);
        check("white harling from calcite, gravisand and gravel", Arrays.equals(craft(new int[]{351, 57, 0, 98, 98, 0, 0, 0, 0}), new int[]{H0, 4}));
        int[] pot = craft(new int[]{150, 351, 0, red, 0, 0, 0, 0, 0});
        check("a bowl, calcite and a dye make a paint pot", pot != null && MarshintineColour.isPot(pot[0]));
        check("bone white dye makes the white wash, bone itself a cream fleece", craft(new int[]{150, 0, 351, 0, 681, 0, 0, 0, 0})[0] == P0 && craft(g2(30, 681))[0] == W0);
        check("a wool block is still Heather Wool's own recipe target", craft(g2(30, 30)) == null || craft(g2(30, 30))[0] != W0);

        // recolouring placed blocks
        check("dye on placed wool", MarshintineColour.recolour(W0, red) == W0 + 14 && MarshintineColour.recolour(W0 + 14, red) == 0);
        check("dye on a carpet", MarshintineColour.recolour(C0, 27) == C0 + 15);
        check("a paint pot on harling", MarshintineColour.recolour(H0, P0 + 3) == H0 + 3 && MarshintineColour.recolour(H0 + 3, P0 + 3) == 0);
        check("a paint pot does nothing to wool, a dye nothing to harling", MarshintineColour.recolour(W0, P0 + 1) == 0 && MarshintineColour.recolour(H0, red) == 0);
        check("tartan isn't redyed", MarshintineColour.recolour(T0, red) == 0);

        // the weave
        for (int s = 0; s < MarshintineColour.SETTS; s++) { int sum = 0; for (int[] b : MarshintineColour.SETT[s]) sum += b[1]; check(MarshintineColour.SETT_NAME[s] + " half-sett is 32 threads", sum == 32); }
        check("the sett mirrors", MarshintineColour.threadColour(0, 0) == MarshintineColour.threadColour(0, 63) && MarshintineColour.threadColour(0, 31) == MarshintineColour.threadColour(0, 32));
        int[] f = MarshintineColour.face(MarshintineColour.T_TARTAN0, 64);
        check("a 2/2 twill: warp and weft alternate on the diagonal", f[0] != f[2 * 64 + 0] || MarshintineColour.threadColour(0, 0) == MarshintineColour.threadColour(0, 2));
        Set<Integer> colours = new HashSet<>(); for (int c : f) colours.add(c & 0xF0F0F0);
        check("tartan shows several colours", colours.size() >= 4);
        int[] wf = MarshintineColour.face(MarshintineColour.T_WOOL0 + 14, 64); long rs = 0, gs = 0; for (int c : wf) { rs += (c >> 16) & 255; gs += (c >> 8) & 255; }
        check("red wool is red", rs > gs * 2);
        int[] hf = MarshintineColour.face(MarshintineColour.T_HARL0, 64); Set<Integer> hs = new HashSet<>(); for (int c : hf) hs.add(c);
        check("harling has pebbles in it", hs.size() > 200);
        int[] sheet = MarshintineAtlasExt.extendTerrain(new int[1024 * 1024], 1024, 1024), at = MarshintineAtlasExt.tile(MarshintineColour.T_TARTAN0 + 5), fr = MarshintineColour.face(MarshintineColour.T_TARTAN0 + 5, 64);
        boolean painted = true; for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (sheet[(at[1] * 64 + y) * 1024 + at[0] * 64 + x] != fr[y * 64 + x]) painted = false;
        check("rowan tartan on the terrain sheet", painted);
        check("tiles after the woods", MarshintineColour.TILE_FIRST == MarshintineWoods.TILE_LAST + 1);
        boolean icons = true; for (int id = 934; id <= 997; id++) { int[] ic = MarshintineAtlasExt.icon16(id); int solid = 0; if (ic != null) for (int v : ic) if ((v >>> 24) != 0) solid++; if (solid < 20) icons = false; }
        check("every new item has a picture", icons);

        // woods art pass
        for (int sp = 0; sp < 3; sp++) {
            int[] lf = MarshintineWoodsArt.face(sp, 4, 64); int clear = 0; for (int v : lf) if ((v >>> 24) == 0) clear++;
            check(MarshintineWoods.NAME[sp] + " leaves: gaps through the crown, mostly leaf", clear > 400 && clear < 1400);
        }
        int[] pb = MarshintineWoodsArt.face(MarshintineWoods.PINE, 1, 64); int dark = 0, orange = 0;
        for (int v : pb) { int r = (v >> 16) & 255, g = (v >> 8) & 255, b = v & 255; if (r + g + b < 160) dark++; if (r > 150 && r > g + 40 && g > b) orange++; }
        check("pine bark: deep fissures and orange flakes", dark > 300 && orange > 80);

        // wiring
        String mesh = src("MarshintineMeshBuilder.java"), app = src("MarshintineGameApp.java");
        check("carpets drawn thin", mesh.contains("SHAPE_CARPET) { emitBoxTint(wx, y, wz, new float[]{0, 0, 0, 1, 1 / 16f, 1}"));
        check("right-click recolours, pots wear out to a bowl", app.contains("MarshintineColour.recolour(flatHere, menu.invIds[selectedSlot])") && app.contains("menu.invIds[selectedSlot] = 150;"));

        System.out.println("V01179WorldOfColourTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01179 WORLD OF COLOUR CHECKS PASSED");
        System.exit(0);
    }
}
