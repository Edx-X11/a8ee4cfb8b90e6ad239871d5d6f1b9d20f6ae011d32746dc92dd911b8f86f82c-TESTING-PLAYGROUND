package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.235 Platform Stops. */
public class V01235PlatformTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    /** A little world: air everywhere but the given solid blocks and stops. */
    static final class W implements MarshintineIndustry.World {
        final Map<String, Integer> solid = new HashMap<>(), flat = new HashMap<>();
        public int block(int x, int y, int z) { return solid.getOrDefault(x + "," + y + "," + z, 0); }
        public int flat(int x, int y, int z) { return flat.getOrDefault(x + "," + y + "," + z, 0); }
        public int meta(int x, int y, int z) { return 0; }
        public int fluidLevel(int x, int y, int z) { return 0; }
        public boolean loaded(int x, int z) { return true; }
        W stop(int x, int y, int z) { flat.put(x + "," + y + "," + z, MarshintineIndustry.STOP); solid.put(x + "," + y + "," + z, MarshintineIndustry.CARRIER); return this; }
        W rock(int x, int y, int z) { solid.put(x + "," + y + "," + z, 1); return this; }
    }
    public static void main(String[] args) throws Exception {
        int ST = MarshintineIndustry.STOP;
        check("the platform stop is block 1302, a machine (load 3)", ST == 1302 && MarshintineItemRegistry.LAST_EXTRA >= 1302 && MarshintineFlatBlocks.isFlat(ST) && MarshintineIndustry.isMachine(ST)
                && MarshintineIndustry.load(ST) == 3f && MarshintineItemRegistry.get(ST) != null && MarshintineIndustry.canLoad(ST, null, 171, 1) == 0);
        check("recipe: two stops", Arrays.equals(craft(new int[]{10, 10, 10, 371, 1272, 371, 25, 25, 25}), new int[]{ST, 2}));
        check("the turntable's recipe unchanged", Arrays.equals(craft(new int[]{10, 10, 10, 25, 1272, 25, 25, 25, 25}), new int[]{MarshintineIndustry.TURNTABLE, 1}));
        /* front(0) is (0, -1): a stop facing meta 0 looks toward -z */
        int[] pr = MarshintineIndustry.partner(new W().stop(0, 70, 0).stop(0, 70, -10), 0, 70, 0, 0);
        check("two stops across open ground find each other", pr != null && pr[0] == 0 && pr[2] == -10 && pr[3] == 9 && pr[4] == 0);
        check("only along the way it faces", MarshintineIndustry.partner(new W().stop(0, 70, 0).stop(0, 70, -10), 0, 70, 0, 2) == null);
        check("not through rock", MarshintineIndustry.partner(new W().stop(0, 70, 0).stop(0, 70, -10).rock(0, 70, -5), 0, 70, 0, 0) == null);
        check("not out of reach", MarshintineIndustry.partner(new W().stop(0, 70, 0).stop(0, 70, -40), 0, 70, 0, 0) == null);
        check("not right beside each other", MarshintineIndustry.partner(new W().stop(0, 70, 0).stop(0, 70, -1), 0, 70, 0, 0) == null);
        int[] lift = MarshintineIndustry.partner(new W().stop(3, 70, 3).stop(3, 80, 3), 3, 70, 3, 1);
        check("one straight above makes a lift", lift != null && lift[1] == 80 && lift[3] == 9 && lift[4] == 1);
        check("a lift needs room to ride", MarshintineIndustry.partner(new W().stop(3, 70, 3).stop(3, 73, 3), 3, 70, 3, 1) == null);
        check("a lift stops low enough for you to fit under the top stop", MarshintineIndustry.travel(9, true) == 6 && MarshintineIndustry.travel(9, false) == 8);
        double[] r = MarshintineIndustry.shuttle(0, 1, 0, 8, 1f, 1f);
        check("the deck runs out at 2.5 blocks a second", Math.abs(r[0] - 2.5) < 1e-9 && r[1] == 1);
        r = MarshintineIndustry.shuttle(7, 1, 0, 8, 1f, 1f);
        check("waits at the far end, then comes back", r[0] == 8 && r[1] == -1 && r[2] == MarshintineIndustry.PLATFORM_WAIT);
        double[] r2 = MarshintineIndustry.shuttle(r[0], (int) r[1], r[2], 8, 1f, 1f);
        check("standing still while it waits", r2[0] == 8 && r2[2] == 1.0);
        r = MarshintineIndustry.shuttle(0.5, -1, 0, 8, 1f, 1f);
        check("and waits again at home", r[0] == 0 && r[1] == 1 && r[2] == MarshintineIndustry.PLATFORM_WAIT);
        r = MarshintineIndustry.shuttle(3, 1, 0, 8, 0f, 1f);
        check("no power, no movement", r[0] == 3);
        check("standing on a deck", MarshintineIndustry.onDeck(5.5, 70.5, 5.5, 5.9, 70.5, 5.2) && !MarshintineIndustry.onDeck(5.5, 70.5, 5.5, 6.8, 70.5, 5.5)
                && !MarshintineIndustry.onDeck(5.5, 70.5, 5.5, 5.5, 71.5, 5.5) && !MarshintineIndustry.onDeck(5.5, 70.5, 5.5, 5.5, 69.5, 5.5));
        String g = src("MarshintineIndustry.java"), a = src("MarshintineGameApp.java");
        check("the movement takes the deck's ride, unless you jump", a.contains("double[] pc = MarshintineIndustry.carry(this, dt); if (pc != null && vy <= pc[3] + 0.5)") && a.contains("py = pc[1]; vy = 0; onGround = true; peakFallY = py;"));
        check("a deck goes when its stops do, and two stops run one deck", g.contains("DECKS.values().removeIf(d -> !d.seen);") && g.contains("if (d.seen) return;"));
        check("model: a stop with a turning pulley, and a deck", MarshintineIndustry.still(ST).size() >= 4 && MarshintineIndustry.turning(ST)[0].size() >= 2 && MarshintineIndustry.turning(ST)[1].size() >= 1
                && MarshintineIndustry.deckModel().size() >= 5 && opaque(MarshintineIndustry.iconAt(ST, 32)) > 300 && g.contains("else if (id == STOP) glRotatef(spin, 1, 0, 0);"));
        System.out.println("V01235PlatformTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01235 PLATFORM STOP CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
