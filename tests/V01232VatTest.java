package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.232 the Mixing Vat: wool and harling coloured in bulk, a dye going four times as far. */
public class V01232VatTest {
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
        int VT = MarshintineIndustry.VAT;
        check("the vat is block 1299, a machine (load 3)", VT == 1299 && MarshintineItemRegistry.LAST_EXTRA >= 1299 && MarshintineFlatBlocks.isFlat(VT) && MarshintineIndustry.isMachine(VT)
                && MarshintineIndustry.load(VT) == 3f && MarshintineItemRegistry.get(VT) != null);
        check("recipe", Arrays.equals(craft(new int[]{10, 0, 10, 85, 1272, 85, 10, 10, 10}), new int[]{VT, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{10, 0, 10, 10, 85, 10, 0, 10, 0}), new int[]{MarshintineIndustry.CHUTE, 2})
                && Arrays.equals(craft(new int[]{10, 10, 10, 10, 0, 10, 10, 1272, 10}), new int[]{MarshintineIndustry.COMPOSTER, 1}));
        int dye = -1; for (int id = 681; id <= 724 && dye < 0; id++) if (MarshintineIndustry.colourant(id)) dye = id;
        check("dyes, and natural colourings like charcoal and bone, colour it", dye > 0 && MarshintineIndustry.colourant(27) && MarshintineIndustry.colourant(215));
        check("but not wool, harling or stone", !MarshintineIndustry.colourant(30) && !MarshintineIndustry.colourant(986) && !MarshintineIndustry.colourant(171));
        int[] byHand = MarshintineColour.recipe(new int[]{30, dye}, 1, 2);
        check("it colours wool as the crafting grid would", Arrays.equals(MarshintineIndustry.vatResult(30, dye), new int[]{byHand[0], 1}) && MarshintineColour.isWool(byHand[0]));
        check("charcoal makes black wool", MarshintineIndustry.vatResult(30, 27)[0] == MarshintineColour.WOOL0 + 15);
        int harl = -1; for (int id = 681; id <= 724; id++) { int[] r = MarshintineIndustry.vatResult(986, id); if (r != null) { harl = r[0]; break; } }
        check("and white harling, into a coloured wash", harl > 986 && MarshintineColour.isHarling(harl));
        check("nothing else", MarshintineIndustry.vatResult(171, dye) == null && MarshintineIndustry.work(VT, 171) == null && MarshintineIndustry.work(VT, 30) != null);

        MarshintineIndustry.Box b = new MarshintineIndustry.Box(); b.in = 30; b.inCount = 10;
        check("no dye: it waits (and wants no power)", !MarshintineIndustry.step(VT, b, 1f, 5f) && !MarshintineIndustry.working(VT, b));
        check("takes a dye: enough for four", MarshintineIndustry.takesDye(b, dye) && dyeIn(b, dye) && b.dyeLeft == 4);
        int other = -1; for (int id = dye + 1; id <= 724 && other < 0; id++) if (MarshintineIndustry.colourant(id) && id != dye) other = id;
        check("one dye at a time", !MarshintineIndustry.takesDye(b, other) && MarshintineIndustry.takesDye(b, dye));
        int made = 0; float t = 0; for (int i = 0; i < 200; i++) { if (MarshintineIndustry.step(VT, b, 1f, 0.1f)) made++; t += 0.1f; }
        check("one dye colours four, two seconds each, then it waits for more", made == 4 && b.outCount == 4 && b.out == byHand[0] && b.inCount == 6 && b.dyeLeft == 0 && b.dye == 0);
        check("then a different dye can go in", MarshintineIndustry.takesDye(b, other));
        MarshintineIndustry.Box full = new MarshintineIndustry.Box(); for (int i = 0; i < 64; i++) MarshintineIndustry.addDye(full, dye);
        check("it holds enough dye for 256", full.dyeLeft == 256 && !MarshintineIndustry.takesDye(full, dye));
        check("belts and chutes feed it wool or harling (its dye goes in apart)", MarshintineIndustry.canLoad(VT, null, 30, 5) == 5 && MarshintineIndustry.canLoad(VT, null, 986, 1) == 1 && MarshintineIndustry.canLoad(VT, null, dye, 1) == 0);

        Path tmp = Files.createTempDirectory("vat");
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Box k = MarshintineIndustry.box("1,2,3"); k.in = 30; k.inCount = 3; MarshintineIndustry.addDye(k, dye); MarshintineIndustry.addDye(k, dye);
        MarshintineIndustry.save(); MarshintineIndustry.BOXES.clear(); MarshintineIndustry.open(tmp);
        MarshintineIndustry.Box k2 = MarshintineIndustry.BOXES.get("1,2,3");
        check("its dye is kept with the realm", k2 != null && k2.dye == dye && k2.dyeLeft == 8 && k2.inCount == 3);
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("industry.txt"), "a 30 2 0 0 0 0 171 9\nb 30 2 0 0 0\n");
        MarshintineIndustry.open(tmp);
        check("a bad dye in the file is dropped; older lines still load", MarshintineIndustry.BOXES.get("a").dyeLeft == 0 && MarshintineIndustry.BOXES.get("b").inCount == 2);
        MarshintineIndustry.open(null);

        String g = src("MarshintineIndustry.java");
        check("a dye from a chest above, a belt or a chute goes into its dye", g.contains("if (f == VAT) dyeFromAbove(app, b, p[0], p[1], p[2]);") && g.contains("if (flat == VAT && colourant(id)) {"));
        check("its liquid shows its dye's colour", g.contains("int rgb = vb != null && vb.dyeLeft > 0 ? MarshintineDyes.rgb(vb.dye) : -1;"));
        check("model, paddle and icon", MarshintineIndustry.still(VT).size() >= 10 && MarshintineIndustry.turning(VT)[0].size() >= 2 && opaque(MarshintineIndustry.iconAt(VT, 32)) > 250);

        System.out.println("V01232VatTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01232 MIXING VAT CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
    static boolean dyeIn(MarshintineIndustry.Box b, int dye) { MarshintineIndustry.addDye(b, dye); return true; }
}
