package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.234 the Turntable. */
public class V01234TurntableTest {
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
        int TT = MarshintineIndustry.TURNTABLE;
        check("the turntable is block 1301, a machine (load 2)", TT == 1301 && MarshintineItemRegistry.LAST_EXTRA >= 1301 && MarshintineFlatBlocks.isFlat(TT) && MarshintineIndustry.isMachine(TT)
                && MarshintineIndustry.load(TT) == 2f && MarshintineItemRegistry.get(TT) != null && MarshintineIndustry.canLoad(TT, null, 171, 1) == 0);
        check("recipe", Arrays.equals(craft(new int[]{10, 10, 10, 25, 1272, 25, 25, 25, 25}), new int[]{TT, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{10, 85, 10, 10, 1272, 10, 25, 25, 25}), new int[]{MarshintineIndustry.PRESS, 1})
                && Arrays.equals(craft(new int[]{85, 25, 85, 25, 1273, 25, 85, 25, 85}), new int[]{MarshintineIndustry.BATTERY, 1}));
        check("it turns belts, fans and bellows", MarshintineIndustry.turns(MarshintineIndustry.BELT) && MarshintineIndustry.turns(MarshintineIndustry.FAN) && MarshintineIndustry.turns(MarshintineIndustry.BELLOWS));
        check("not machines that would be spoilt by it", !MarshintineIndustry.turns(MarshintineIndustry.WINDMILL) && !MarshintineIndustry.turns(MarshintineIndustry.DELVER) && !MarshintineIndustry.turns(0));
        check("a quarter turn each time: north, east, south, west, north", MarshintineIndustry.quarter(0) == 1 && MarshintineIndustry.quarter(1) == 2 && MarshintineIndustry.quarter(2) == 3 && MarshintineIndustry.quarter(3) == 0);
        check("keeping any other bits of the block's state", MarshintineIndustry.quarter(0x13) == 0x10 && MarshintineIndustry.quarter(0x22) == 0x23);
        int[] a = MarshintineIndustry.front(0), b = MarshintineIndustry.front(MarshintineIndustry.quarter(0));
        check("a turned belt carries the next way round", a[0] != b[0] || a[1] != b[1]);
        String g = src("MarshintineIndustry.java");
        check("it turns the block on it every three seconds at full speed, telling co-op", g.contains("cw.setMeta(x, y + 1, z, quarter(cw.getMeta(x, y + 1, z)));") && g.contains("if (app.net != null) app.net.sendBlock(x, y + 1, z,")
                && MarshintineIndustry.TURN_SECONDS == 3f);
        check("and whoever stands on it", g.contains("app.yaw += SPIN_DEG * speed * dt;"));
        check("model: a stone base and a turning top", MarshintineIndustry.still(TT).size() >= 2 && MarshintineIndustry.turning(TT)[0].size() >= 3 && opaque(MarshintineIndustry.iconAt(TT, 32)) > 300
                && g.contains("else if (id == TURNTABLE) glRotatef(spin * 0.25f, 0, 1, 0);"));
        System.out.println("V01234TurntableTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01234 TURNTABLE CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
