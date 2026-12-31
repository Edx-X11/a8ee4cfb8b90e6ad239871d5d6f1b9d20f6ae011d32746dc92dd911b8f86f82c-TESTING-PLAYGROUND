package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.251 the Belt Gate. */
public class V01251BeltGateTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int G = MarshintineIndustry.BELT_GATE, BELT = MarshintineIndustry.BELT, WIRE = MarshintineNewBlocks.MARSHDUST_WIRE;
        check("the belt gate is block 1313, walk-through like a belt", G == 1313 && MarshintineItemRegistry.LAST_EXTRA >= 1313 && MarshintineFlatBlocks.isFlat(G)
                && MarshintineFlatBlocks.carrier(G) == MarshintineIndustry.WALK && MarshintineIndustry.owns(G) && !MarshintineIndustry.isMachine(G) && MarshintineItemRegistry.get(G) != null);
        check("recipe: a cobalt ingot, a belt and marshdust in a row", Arrays.equals(MarshintineIndustry.recipe(new int[]{85, BELT, WIRE}, 1, 3), new int[]{G, 1}) && MarshintineIndustry.recipe(new int[]{WIRE, BELT, 85}, 1, 3) == null);
        check("the trip's recipe unchanged", Arrays.equals(MarshintineIndustry.recipe(new int[]{WIRE, BELT, 85}, 3, 1), new int[]{MarshintineIndustry.TRIP, 1}));
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("13ABC"));
        check("it turns with the belts and draws like one", MarshintineIndustry.reaches(G, 0, 1, 0, 0) && !MarshintineIndustry.reaches(G, 0, 0, 1, 0) && MarshintineIndustry.carries(G));
        check("with no Marshdust at all the bar is up", !MarshintineIndustry.gateShut(null, 0, 70, 0));
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        check("unpowered in a world: up", !MarshintineIndustry.gateShut(w, 3, 70, 3));
        String g = src("MarshintineIndustry.java");
        check("the bar is down while Marshdust powers it", g.contains("return lg != null && lg.powerAt(x, y, z);"));
        check("then what's on it waits (after the trip's signal, before it moves)", g.contains("if (here == BELT_GATE && gateShut(cw, bx, by, bz)) continue;")
                && g.indexOf("if (here == BELT_GATE && gateShut(") > g.indexOf("if (here == TRIP) NEXT_GAUGE.put(") && g.indexOf("if (here == BELT_GATE && gateShut(") < g.indexOf("double[] n = beltMove(meta, d.x, d.z, sp, dt);"));
        check("belts carry things on to it and deliveries land on it like a belt", g.contains("if (next == BELT_GATE) { d.x = n[0]; d.z = n[1]; continue; }") && g.contains("if (flat == BELT_GATE) flat = BELT;")
                && g.contains("here != SORTER && here != BELT_GATE && here != JUNCTION && here != TRIP ||"));
        check("it draws power like a belt", g.contains("else if (c[3] == BELT_GATE) demand += BELT_LOAD;"));
        check("model: belt, rails, posts and a bar", MarshintineIndustry.still(G).size() >= 10 && opaque(MarshintineIndustry.iconAt(G, 32)) > 250);
        System.out.println("V01251BeltGateTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01251 BELT GATE CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
