package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.216 Carpentry: timber framing at the Joiner's Bench, cut with tiered carpenter's tools. */
public class V01216CarpentryTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int solid(int shape) { int n = 0; for (int y = 0; y < 16; y++) for (int a = 0; a < 16; a++) for (int s = 0; s < 16; s++) if (MarshintineMasonry.shapeAt(shape, s, y, a)) n++; return n; }

    public static void main(String[] args) throws Exception {
        check("thirteen framing shapes after the fifteen", MarshintineMasonry.BASE_SHAPES == 15 && MarshintineMasonry.shapes() == 28 && MarshintineCarpentry.FIRST_SHAPE == 15
                && MarshintineMasonry.SHAPE_NAMES[15].equals("TIMBER POST") && MarshintineMasonry.SHAPE_NAMES[27].equals("HAMMERBEAM BRACKET"));
        check("the old shapes are as they were", MarshintineMasonry.SHAPE_NAMES[14].equals("PILLAR CAPITAL") && MarshintineMasonry.SHAPE_YIELD[7] == 8 && solid(0) == 2048);
        boolean allSome = true, noneFull = true;
        for (int s = 15; s < 28; s++) { int n = solid(s); allSome &= n > 60; noneFull &= n < 4096 * 3 / 4; }
        check("every framing shape is something and none is a whole block", allSome && noneFull);
        boolean panels = true;
        for (int s = 18; s <= 24; s++) for (int y = 0; y < 16; y++) for (int a = 0; a < 13; a++) for (int x = 0; x < 16; x++) if (MarshintineMasonry.shapeAt(s, x, y, a)) panels = false;
        check("frame panels lie flush against the far side, three parts thick", panels && MarshintineMasonry.shapeAt(18, 0, 0, 15) && MarshintineMasonry.shapeAt(18, 0, 0, 13));
        check("a frame has a hole in the middle for the wall behind to show", !MarshintineMasonry.shapeAt(18, 7, 7, 15));
        check("the beam rests at the bottom of its block, on the post below", MarshintineMasonry.shapeAt(16, 0, 0, 7) && !MarshintineMasonry.shapeAt(16, 0, 8, 7) && MarshintineMasonry.shapeAt(15, 7, 15, 7));
        check("a brace climbs from near and low to far and high", MarshintineMasonry.shapeAt(17, 7, 0, 0) && MarshintineMasonry.shapeAt(17, 7, 15, 15) && !MarshintineMasonry.shapeAt(17, 7, 15, 0));
        check("the moulded beam is chamfered and twisted", !MarshintineMasonry.shapeAt(26, 5, 0, 4) && MarshintineMasonry.shapeAt(26, 5, 3, 7) && solid(26) < solid(16) + 16 * 7 * 8);
        /* v0.1.217 one grid: members line up */
        int edge = 0; for (int x = 0; x < 16; x++) if (MarshintineMasonry.shapeAt(18, x, 7, 14)) edge++;
        int post = 0; for (int x = 0; x < 16; x++) if (MarshintineMasonry.shapeAt(15, x, 7, 7)) post++;
        check("two frame panels side by side make a post as wide as a timber post", edge == 6 && post == 6);
        boolean tie = true; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (MarshintineMasonry.shapeAt(16, x, y, 7) != (y <= 5)) tie = false;
        boolean trussTie = true; for (int y = 0; y <= 5; y++) for (int x = 0; x < 16; x++) if (!MarshintineMasonry.shapeAt(25, x, y, 7)) trussTie = false;
        check("a truss stands on a tie as deep as a beam, so the two line up", tie && trussTie);
        boolean core = true; for (int sh : new int[]{15, 16, 25, 26, 27}) for (int a2 = 0; a2 < 16; a2++) if ((a2 < 5 || a2 > 10) && MarshintineMasonry.shapeAt(sh, 7, 3, a2)) core = false;
        check("posts, beams, trusses and brackets share one six-part core", core);
        boolean vee = true, raft = true;
        for (int y = 3; y <= 9; y++) { boolean any = false; for (int x = 3; x <= 7; x++) any |= MarshintineMasonry.shapeAt(23, x, y, 14); vee &= any; }   /* where the V stands clear of the frame */
        for (int y = 6; y <= 11; y++) { boolean any = false; for (int x = 0; x <= 5; x++) any |= MarshintineMasonry.shapeAt(25, x, y, 7); raft &= any; }   /* where the rafter stands clear of the king post */
        check("the chevron and the truss's rafters are unbroken lines", vee && raft);
        boolean sym = true; for (int sh = 18; sh <= 25; sh++) if (sh != 19 && sh != 24) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int a2 = sh == 25 ? 7 : 14; if (MarshintineMasonry.shapeAt(sh, x, y, a2) != MarshintineMasonry.shapeAt(sh, 15 - x, y, a2)) sym = false; }
        check("the symmetric panels are exactly symmetric", sym);
        /* tiers */
        check("seven tools, tier 1 to 7", MarshintineCarpentry.tier(MarshintineCarpentry.MALLET) == 1 && MarshintineCarpentry.tier(MarshintineCarpentry.HEARTSTEEL_SAW) == 7 && MarshintineCarpentry.tier(12) == 0);
        check("shapes need rising tiers, from the mallet's posts to the heartsteel hammerbeam", MarshintineCarpentry.tierFor(15) == 1 && MarshintineCarpentry.tierFor(16) == 1 && MarshintineCarpentry.tierFor(27) == 7 && MarshintineCarpentry.tierFor(3) == 0);
        boolean rising = true; for (int s = 16; s < 28; s++) rising &= MarshintineCarpentry.tierFor(s) >= MarshintineCarpentry.tierFor(s - 1);
        check("tiers never fall along the page", rising);
        check("a better tool cuts one more piece for every two tiers to spare", MarshintineCarpentry.yield(15, 1) == 4 && MarshintineCarpentry.yield(15, 3) == 5 && MarshintineCarpentry.yield(15, 7) == 7 && MarshintineCarpentry.yield(27, 7) == 1);
        /* the tools in the pack */
        int[] ids = new int[36], cnt = new int[36], tags = new int[36];
        check("no tool, no framing", MarshintineCarpentry.bestTier(ids, cnt, tags) == 0);
        ids[4] = MarshintineCarpentry.COBALT_SAW; cnt[4] = 1; ids[9] = MarshintineCarpentry.MALLET; cnt[9] = 1;
        check("the best tool carried counts", MarshintineCarpentry.bestTier(ids, cnt, tags) == 3 && MarshintineCarpentry.bestToolSlot(ids, cnt, tags) == 4);
        tags[4] = MarshintineToolWear.withWear(0, MarshintineToolWear.max(MarshintineCarpentry.COBALT_SAW));
        check("a worn-out saw doesn't", MarshintineCarpentry.bestTier(ids, cnt, tags) == 1);
        check("tools wear (they are tools of their tier)", MarshintineToolWear.max(MarshintineCarpentry.MALLET) == 60 && MarshintineToolWear.max(MarshintineCarpentry.HEARTSTEEL_SAW) == 2400
                && MarshintineItemRegistry.get(MarshintineCarpentry.GARNET_SAW).toolTier == 5);
        /* recipes */
        int[] r1 = MarshintineCarpentry.recipe(new int[]{10, 10, 12}, 1, 3), r2 = MarshintineCarpentry.recipe(new int[]{12, 85, 85}, 1, 3), r3 = MarshintineCarpentry.recipe(new int[]{517, 517, 12}, 3, 1);
        check("two of the material and a stick in a row make the tool", r1 != null && r1[0] == MarshintineCarpentry.MALLET && r2 != null && r2[0] == MarshintineCarpentry.COBALT_SAW && r3 != null && r3[0] == MarshintineCarpentry.HEARTSTEEL_SAW);
        check("nothing else does", MarshintineCarpentry.recipe(new int[]{85, 141, 12}, 1, 3) == null && MarshintineCarpentry.recipe(new int[]{3, 3, 12}, 1, 3) == null && MarshintineCarpentry.recipe(new int[]{85, 85}, 1, 2) == null);
        int[] viaLarder = MarshintineLarder.recipe(new int[]{141, 141, 12}, 1, 3);
        check("the crafting table knows them", viaLarder != null && viaLarder[0] == MarshintineCarpentry.FLINT_SAW);
        boolean reg = true; for (int id = MarshintineCarpentry.FIRST; id <= MarshintineCarpentry.LAST; id++) reg &= MarshintineItemRegistry.get(id) != null && MarshintineItemRegistry.get(id).acquisitionSource.startsWith("Craft:");
        check("registered, with how to make them", reg && MarshintineItemRegistry.LAST_EXTRA >= 1270);
        boolean icons = true; Set<String> seen = new HashSet<>();
        for (int id = MarshintineCarpentry.FIRST; id <= MarshintineCarpentry.LAST; id++) { int[] ic = MarshintineCarpentry.iconAt(id, 32); int op = 0; for (int c : ic) if ((c >>> 24) != 0) op++; icons &= op > 60; seen.add(Arrays.toString(ic)); }
        check("each has its own picture", icons && seen.size() == 7);
        /* shaped blocks of the new shapes work like the rest */
        MarshintineMasonry.Carve c = MarshintineMasonry.shaped(10, 0, 18, 1, false);
        check("a frame panel turns with the way you face", c.shape == (18 | 1 << 8) && MarshintineMasonry.shapeOf(c.shape) == 18);
        int tag = MarshintineMasonry.shapedTag(10, 0, 27);
        check("shaped items keep the framing shape", MarshintineMasonry.tagShape(tag) == 27 && MarshintineMasonry.shapedName(tag).endsWith("HAMMERBEAM BRACKET"));
        String bench = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineMasonryBench.java"));
        check("the Joiner's Bench has a Framing page, the Mason's doesn't", bench.contains("m.benchKind == 1 && page == 1 ? MarshintineMasonry.BASE_SHAPES : 0") && bench.contains("m.benchKind != 1 || toolTier(m) < MarshintineCarpentry.tierFor(shape)"));
        check("a cut wears the tool and earns the feats", bench.contains("MarshintineToolWear.withWear(m.invTags[ts], MarshintineToolWear.wear(m.invTags[ts]) + 1)") && bench.contains("FEATS.add(\"timber_framed\")")
                && Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")).contains("for (String fe : MarshintineCarpentry.takeFeats()) feat(fe);"));
        System.out.println("V01216CarpentryTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01216 CARPENTRY CHECKS PASSED");
    }
}
