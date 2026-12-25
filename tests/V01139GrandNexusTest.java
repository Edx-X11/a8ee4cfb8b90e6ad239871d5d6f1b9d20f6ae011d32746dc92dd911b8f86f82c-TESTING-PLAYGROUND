package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.139 The Nexus V: The Grand Nexus: the Nexus rebuilt as a megastructure, a sphere of iron and brass with its rings, spire and spindle. */
public class V01139GrandNexusTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static boolean is(int[] v, int id, int meta) { return v != null && v[0] == id && v[1] == meta; }
    static boolean solid(int[] v) { return v != null && v[0] != 0; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        int B = MarshintineNexusHub.BASE, R = MarshintineNexusHub.R, H = 25, IRON = MarshintineNexusHub.S_IRON;
        // the sphere
        int shell = 0, ironN = 0;
        for (int i = 0; i < 360; i += 5) for (int lat = -50; lat <= 50; lat += 10) {
            double t = Math.toRadians(i), l = Math.toRadians(lat), rr = (R - 1) * Math.cos(l);
            int[] v = MarshintineNexusHub.block((int) Math.floor(Math.cos(t) * rr), B + (int) Math.round((R - 1) * Math.sin(l)), (int) Math.floor(Math.sin(t) * rr));
            if (solid(v)) shell++; if (is(v, H, IRON)) ironN++;
        }
        check(shell > 700, "a closed sphere of " + (R * 2) + " blocks across (" + shell + " of 792 shell samples)");
        check(ironN > 200, "plated in riveted iron with brass seams (" + ironN + " iron)");
        check(MarshintineNexusHub.block(0, B + R - 2, 0) != null && !is(MarshintineNexusHub.block(20, B + R - 6, 0), H, IRON), "a dome of skylights on top");
        check(MarshintineNexusHub.block(0, B + 20, 0) == null || MarshintineNexusHub.block(0, B + 20, 0)[0] == 0 || MarshintineNexusHub.block(0, B + 20, 0)[0] == 25, "hollow inside");
        // the belt and doorways
        check(solid(MarshintineNexusHub.block(61, B + 4, 5)) && is(MarshintineNexusHub.block(0, B + 3, 58), 0, 0), "a belt round the equator with doorways onto the bridges");
        // spire, antennae, spindle, lower ring
        check(solid(MarshintineNexusHub.block(0, B + R + 10, 0)) && solid(MarshintineNexusHub.block(0, MarshintineNexusHub.SPIRE_TOP - 2, 0)), "a crown and a spire on top, " + (MarshintineNexusHub.SPIRE_TOP - B) + " blocks above the equator");
        check(solid(MarshintineNexusHub.block(8, B + 90, 3)), "antenna masts beside the spire");
        check(solid(MarshintineNexusHub.block(0, B - 80, 0)) && solid(MarshintineNexusHub.block(9, B - 80, 0)) && MarshintineNexusHub.block(12, B - 80, 0) == null, "a spindle hangs beneath, ten blocks thick");
        check(solid(MarshintineNexusHub.block(28, B - 77, 0)), "with a ring of its own");
        check(solid(MarshintineNexusHub.block(0, MarshintineNexusHub.ANTENNA_BOTTOM + 2, 0)) && MarshintineNexusHub.SPIRE_TOP - MarshintineNexusHub.ANTENNA_BOTTOM > 220, "end to end over 220 blocks tall");
        check(solid(MarshintineNexusHub.block(72, B + MarshintineNexusHub.RING_B, 0)), "a lantern ring above the equator");
        // the Ring of Gates
        boolean ring = true; for (int i = 0; i < 360; i += 7) { double t = Math.toRadians(i); if (!solid(MarshintineNexusHub.block((int) Math.floor(Math.cos(t) * 78), B, (int) Math.floor(Math.sin(t) * 78)))) ring = false; }
        check(ring, "the Ring of Gates goes all the way round");
        boolean bridges = true; for (int i = 0; i < 12; i++) { double t = i * Math.PI / 6; if (!solid(MarshintineNexusHub.block((int) Math.floor(Math.cos(t) * 67), B, (int) Math.floor(Math.sin(t) * 67)))) bridges = false; }
        check(bridges, "twelve bridges from the belt to the ring");
        check(MarshintineNexusHub.block(66, B, 30) == null || MarshintineNexusHub.block(66, B, 30)[0] == 0, "open space between the bridges");
        int dead = 0, live = 0;
        for (int x = -86; x <= 86; x++) for (int z = -86; z <= 86; z++) { int[] v = MarshintineNexusHub.block(x, B + 4, z); if (is(v, H, MarshintineUndercity.S_DEAD_PORTAL)) dead++; if (is(v, H, MarshintineUndercity.S_LIVE_PORTAL)) live++; }
        check(live >= 4 && live <= 7 && dead >= 44, "twelve great gates on the ring: eleven dead, one live (" + live + ", " + dead + ")");
        check(is(MarshintineNexusHub.block(0, B + 4, MarshintineNexusHub.GATE_R), H, MarshintineUndercity.S_LIVE_PORTAL), "the live gate is the southern one");
        double[] ar = MarshintineNexusHub.arrival();
        check(solid(MarshintineNexusHub.block((int) Math.floor(ar[0]), (int) ar[1] - 1, (int) Math.floor(ar[2]))) && is(MarshintineNexusHub.block((int) Math.floor(ar[0]), (int) ar[1], (int) Math.floor(ar[2])), 0, 0), "you arrive on the ring deck in front of it");
        int chests = 0, wool = 0;
        for (int x = -86; x <= 86; x++) for (int z = -86; z <= 86; z++) { int[] v = MarshintineNexusHub.block(x, B + 1, z); if (v != null && v[0] == 14) chests++; int[] w = MarshintineNexusHub.block(x, B + 4, z); if (w != null && w[0] == 30) wool++; }
        check(wool > 100 && chests >= 1 && chests <= 6, "traders' stalls round the ring (" + chests + " chests)");
        // inside
        check(is(MarshintineNexusHub.block(22, B, 0), 6, 0), "a canal round the Concourse's heart");
        int globe = 0; for (int y = B + 4; y <= B + 25; y++) for (int x = -11; x <= 11; x++) if (solid(MarshintineNexusHub.block(x, y, 0))) globe++;
        check(globe > 40 && is(MarshintineNexusHub.block(0, B + 34, 0), 82, 0), "a great riveted globe on a dais, with a tower and a lamp on top (" + globe + ")");
        int logs = 0, lamps = 0;
        for (int x = -52; x <= 52; x++) for (int z = -52; z <= 52; z++) for (int y = B + 1; y <= B + 6; y++) { int[] v = MarshintineNexusHub.block(x, y, z); if (v == null) continue; if (v[0] == 4) logs++; if (v[0] == 82) lamps++; }
        check(logs >= 30 && lamps >= 20, "garden trees, candles and lamp posts (" + logs + " logs, " + lamps + " lamps)");
        int galA = 0, galB = 0;
        for (int x = -54; x <= 54; x++) for (int z = -54; z <= 54; z++) { if (is(MarshintineNexusHub.block(x, B + MarshintineNexusHub.GALLERY_A, z), H, MarshintineUndercity.S_TILE)) galA++; if (is(MarshintineNexusHub.block(x, B + MarshintineNexusHub.GALLERY_B, z), H, MarshintineUndercity.S_TILE)) galB++; }
        check(galA > 800 && galB > 600, "two galleries round the walls (" + galA + ", " + galB + ")");
        int ladders = 0; for (int x = -54; x <= 54; x++) for (int z = -54; z <= 54; z++) if (is(MarshintineNexusHub.block(x, B + 8, z), 70, 0)) ladders++;
        check(ladders >= 4, "ladders up to them (" + ladders + ")");
        check(is(MarshintineNexusHub.block(6, B + R - 8, 0), H, MarshintineNeroStone.S_NEROSTONE), "a NeroStone chandelier under the dome");
        // titles, tiles, wiring
        check(MarshintineNexusHub.title(0, B + 1, 30)[2].contains("Concourse") && MarshintineNexusHub.title(0, B + 1, 78)[2].contains("Gates") && MarshintineNexusHub.title(40, B + 15, 0)[2].contains("galleries"), "titles for the Concourse, the galleries and the Ring of Gates");
        int[] it = MarshintineNexusHub.iron16(); boolean opaque = true; for (int px : it) if ((px >>> 24) != 0xFF) opaque = false;
        check(opaque && MarshintineStates114.cubeTile(25, IRON, 2) != null, "the riveted iron block has its own opaque tile (state 125, tile 218)");
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0); MarshintineNexusHub.generate(c, 1L);
        check(c.get(0, B - 80, 0) != 0 && c.get(0, MarshintineNexusHub.SPIRE_TOP - 2, 0) != 0, "the chunk generator writes it from the antenna to the spire");
        String mb = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        check(mb.contains("MarshintineMeshBuilder.noDeepCut = to == MarshintineNexusHub.NEXUS"), "the mesher draws the Nexus's underside (no deep cut there)");
        System.out.println(fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
