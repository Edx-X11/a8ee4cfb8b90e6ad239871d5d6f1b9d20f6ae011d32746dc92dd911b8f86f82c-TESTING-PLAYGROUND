package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.268 the Butter Churn, Butter and Bannocks. */
public class V01268ButterChurnTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static boolean same(float[] q, float[] c, float k) { return Math.abs(q[7] - c[0] * k) < 1e-4 && Math.abs(q[8] - c[1] * k) < 1e-4 && Math.abs(q[9] - c[2] * k) < 1e-4; }
    static int coloured(List<float[]> parts, float[] c) { int n = 0; for (float[] q : parts) if (same(q, c, 1f) || same(q, c, 0.94f)) n++; return n; }
    public static void main(String[] args) throws Exception {
        int CH = MarshintineIndustry.CHURN, B = MarshintineIndustry.BUTTER, BN = MarshintineIndustry.BANNOCK, OATS = MarshintineLarder.OATS;
        check("the churn is block 1321, a machine; butter 1322 and bannock 1323 are items", CH == 1321 && B == 1322 && BN == 1323 && MarshintineItemRegistry.LAST_EXTRA >= 1323
            && MarshintineFlatBlocks.isFlat(CH) && MarshintineIndustry.isMachine(CH) && MarshintineItemRegistry.get(CH) != null && MarshintineItemRegistry.get(B) != null && MarshintineItemRegistry.get(BN) != null);
        check("recipe: planks round a bucket, a stick above, an axle below", Arrays.equals(MarshintineIndustry.recipe(new int[]{10, 12, 10, 10, 76, 10, 10, 1272, 10}, 3, 3), new int[]{CH, 1}));
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33ABAACAADA"));
        check("two oats and a butter make two bannocks, in any order", Arrays.equals(MarshintineLarder.recipe(new int[]{OATS, B, OATS}, 1, 3), new int[]{BN, 2}) && Arrays.equals(MarshintineLarder.recipe(new int[]{B, OATS, OATS}, 1, 3), new int[]{BN, 2}));
        check("three oats are still oatcakes", Arrays.equals(MarshintineLarder.recipe(new int[]{OATS, OATS, OATS}, 1, 3), new int[]{MarshintineLarder.OATCAKES, 3}));
        check("butter is a little food, a bannock fills you better than oatcakes", MarshintineFood.hunger(B) == 2 && MarshintineFood.hunger(BN) == 6 && MarshintineFood.hunger(BN) > MarshintineFood.hunger(MarshintineLarder.OATCAKES) && MarshintineFood.saturation(BN) >= 0.8f);
        check("both have icons of their own", MarshintineIndustry.drawsIcon(B) && MarshintineIndustry.drawsIcon(BN) && opaque(MarshintineIndustry.iconAt(B, 32)) > 150 && opaque(MarshintineIndustry.iconAt(BN, 32)) > 150);
        check("the churn's model and its flywheel", MarshintineIndustry.still(CH).size() >= 10 && MarshintineIndustry.turning(CH)[0].size() == 5 && opaque(MarshintineIndustry.iconAt(CH, 32)) > 150);

        MarshintineIndustry.Box b = new MarshintineIndustry.Box();
        check("empty, it has nothing to do", !MarshintineIndustry.churnBusy(b) && !MarshintineIndustry.working(CH, b));
        b.level = 2;
        check("with milk in, it works (and asks the shaft for power)", MarshintineIndustry.churnBusy(b) && MarshintineIndustry.working(CH, b));
        check("without power it waits", !MarshintineIndustry.churn(b, 0f, 100f) && b.level == 2 && b.done == 0f);
        boolean made = false; for (int t = 0; t < 60 * 7; t++) made |= MarshintineIndustry.churn(b, 1f, 1f / 60f);
        check("at full speed a bucket takes eight seconds, not seven", !made && b.level == 2);
        for (int t = 0; t < 60 * 2; t++) made |= MarshintineIndustry.churn(b, 1f, 1f / 60f);
        check("then it's two butter, and a bucket's less milk", made && b.out == B && b.outCount == 2 && b.level == 1);
        for (int t = 0; t < 60 * 20; t++) MarshintineIndustry.churn(b, 0.5f, 1f / 60f);
        check("at half speed the second takes sixteen", b.outCount == 4 && b.level == 0 && !MarshintineIndustry.churnBusy(b));
        b.level = 4; b.outCount = MarshintineIndustry.CAPACITY - 1;
        check("it stops when there's no room for two more", !MarshintineIndustry.churnBusy(b));

        /* what it shows */
        int x = 700; MarshintineIndustry.Box pb = MarshintineIndustry.box(MarshintineStorage.chestKey(x, 64, 0));
        int base = MarshintineIndustry.still(CH).size();
        check("empty, it's drawn plain", MarshintineIndustry.placed(CH, 0, x, 64, 0).size() == base);
        pb.level = 1;
        check("milk in it shows round the lid", coloured(MarshintineIndustry.placed(CH, 0, x, 64, 0), MarshintineIndustry.CROCK) == 1);
        pb.out = B; pb.outCount = 9;
        check("butter waiting sits in pats on the lid", coloured(MarshintineIndustry.placed(CH, 0, x, 64, 0), MarshintineIndustry.BUTTERY) == 3);
        pb.outCount = 2;
        check("one pat for a little", coloured(MarshintineIndustry.placed(CH, 0, x, 64, 0), MarshintineIndustry.BUTTERY) == 1);
        check("a Timber Chute under it takes the butter (it's a machine box)", MarshintineIndustry.isMachine(CH) && MarshintineIndustry.broken(MarshintineStorage.chestKey(x, 64, 0)).stream().anyMatch(s -> s[0] == B && s[1] == 2));

        String g = src("MarshintineIndustry.java");
        check("a milk bucket pours in and the bucket comes back", g.contains("b.level++; app.consumeHeld(); app.menu.giveOrDrop(MarshintineItemRegistry.HIGHLAND_BUCKET, 1);"));
        check("it ticks with the machines", g.contains("if (f == CHURN) { churnTick(app, p[0], p[1], p[2], s, dt); continue; }"));
        System.out.println("V01268ButterChurnTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01268 BUTTER CHURN CHECKS PASSED");
        else System.exit(1);
    }
}
