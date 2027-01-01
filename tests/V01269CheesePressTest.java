package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.269 the Cheese Press, Crowdie, and the fix to a churn's milk on loading. */
public class V01269CheesePressTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static boolean same(float[] q, float[] c, float k) { return Math.abs(q[7] - c[0] * k) < 1e-4 && Math.abs(q[8] - c[1] * k) < 1e-4 && Math.abs(q[9] - c[2] * k) < 1e-4; }
    static int coloured(List<float[]> parts, float[] c) { int n = 0; for (float[] q : parts) if (same(q, c, 1f) || same(q, c, 0.95f)) n++; return n; }
    public static void main(String[] args) throws Exception {
        int P = MarshintineIndustry.CHEESE_PRESS, CR = MarshintineIndustry.CROWDIE, CO = MarshintineIndustry.CROWDIE_OATCAKES;
        check("the press is block 1324; crowdie 1325 and crowdie and oatcakes 1326 are items", P == 1324 && CR == 1325 && CO == 1326 && MarshintineItemRegistry.LAST_EXTRA >= 1326
            && MarshintineFlatBlocks.isFlat(P) && MarshintineIndustry.owns(P) && !MarshintineIndustry.isMachine(P) && MarshintineItemRegistry.get(CR) != null && MarshintineItemRegistry.get(CO) != null);
        check("recipe: planks round a bowl, a stick above", Arrays.equals(MarshintineIndustry.recipe(new int[]{10, 12, 10, 10, 150, 10, 10, 10, 10}, 3, 3), new int[]{P, 1}));
        check("the churn's recipe is still the churn's", Arrays.equals(MarshintineIndustry.recipe(new int[]{10, 12, 10, 10, 76, 10, 10, 1272, 10}, 3, 3), new int[]{MarshintineIndustry.CHURN, 1}));
        check("the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33ABAACAAAA"));
        check("a crowdie and an oatcake make crowdie and oatcakes", Arrays.equals(MarshintineLarder.recipe(new int[]{CR, MarshintineLarder.OATCAKES}, 1, 2), new int[]{CO, 1}));
        check("crowdie is a small food; with oatcakes it fills you better than either", MarshintineFood.hunger(CR) == 3 && MarshintineFood.hunger(CO) == 6 && MarshintineFood.hunger(CO) > MarshintineFood.hunger(MarshintineLarder.OATCAKES) + 2);
        check("icons for the press, crowdie and the dish", opaque(MarshintineIndustry.iconAt(P, 32)) > 150 && opaque(MarshintineIndustry.iconAt(CR, 32)) > 150 && opaque(MarshintineIndustry.iconAt(CO, 32)) > 150);

        MarshintineIndustry.Box b = new MarshintineIndustry.Box();
        check("empty, nothing to press", !MarshintineIndustry.cheeseBusy(b) && !MarshintineIndustry.pressCheese(b, 100f));
        b.level = 2;
        boolean made = false; for (int t = 0; t < 59; t++) made |= MarshintineIndustry.pressCheese(b, 1f);
        check("no power needed, but it takes a minute", !made && b.level == 2);
        for (int t = 0; t < 2; t++) made |= MarshintineIndustry.pressCheese(b, 1f);
        check("a minute on: two crowdie and a bucket less", made && b.out == CR && b.outCount == 2 && b.level == 1);
        b.level = 3; b.outCount = MarshintineIndustry.CAPACITY - 1;
        check("it stops when there's no room for two more", !MarshintineIndustry.cheeseBusy(b));

        int x = 800; MarshintineIndustry.Box pb = MarshintineIndustry.box(MarshintineStorage.chestKey(x, 64, 0));
        int base = MarshintineIndustry.still(P).size();
        check("empty, drawn plain", MarshintineIndustry.placed(P, 0, x, 64, 0).size() == base);
        pb.level = 1;
        check("curds show at the mould's rim while there's milk in it", coloured(MarshintineIndustry.placed(P, 0, x, 64, 0), MarshintineIndustry.CURD) == 1);
        pb.out = CR; pb.outCount = 16;
        check("crowdie rounds wait on the board, up to four", coloured(MarshintineIndustry.placed(P, 0, x, 64, 0), MarshintineIndustry.CURD) == 5);
        check("a push keeps its contents with it", MarshintineMechanisms.keepsByPlace(P, 0));
        check("broken, the crowdie drops (the milk is spilt)", MarshintineIndustry.broken(MarshintineStorage.chestKey(x, 64, 0)).stream().anyMatch(s -> s[0] == CR && s[1] == 16));

        /* the fix: a full churn survives a reload (the load clamps the field to the composter's three, so three is the most it holds) */
        Path dir = Files.createTempDirectory("v01269");
        MarshintineIndustry.open(dir);
        MarshintineIndustry.Box cb = MarshintineIndustry.box(MarshintineStorage.chestKey(900, 64, 0)); cb.level = MarshintineIndustry.CHURN_MAX;
        MarshintineIndustry.save();
        MarshintineIndustry.open(dir);
        MarshintineIndustry.Box back = MarshintineIndustry.box(MarshintineStorage.chestKey(900, 64, 0));
        check("a churn saved full (three buckets) loads full: nothing lost on reload", MarshintineIndustry.CHURN_MAX == 3 && MarshintineIndustry.CHEESE_MAX == 3 && back.level == 3);
        check("the churn and press hold no more than a box level loads as", MarshintineIndustry.CHURN_MAX <= MarshintineIndustry.COMPOST_PER_MEAL - 1 && MarshintineIndustry.CHEESE_MAX <= MarshintineIndustry.COMPOST_PER_MEAL - 1);

        String g = src("MarshintineIndustry.java");
        check("it presses with time, not power, in the places loop", g.contains("if (f == CHEESE_PRESS) { pressCheese(BOXES.get(MarshintineStorage.chestKey(p[0], p[1], p[2])), dt); continue; }"));
        check("a Timber Chute under it takes the crowdie, in its own branch", g.contains("} else if (aflat == CHEESE_PRESS) {   /* v0.1.269 a cheese press's crowdie */"));
        System.out.println("V01269CheesePressTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01269 CHEESE PRESS CHECKS PASSED");
        else System.exit(1);
    }
}
