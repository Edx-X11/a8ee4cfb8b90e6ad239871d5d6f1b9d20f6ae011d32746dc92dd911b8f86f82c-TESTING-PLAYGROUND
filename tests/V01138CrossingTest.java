package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.138 The Nexus IV: The Crossing: the wheel in space, the twelve gates, the way there through a woken station and back. */
public class V01138CrossingTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static boolean is(int[] v, int id, int meta) { return v != null && v[0] == id && v[1] == meta; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        int B = MarshintineNexusHub.BASE, H = 25;
        check(MarshintineNexusHub.NEXUS == 4 && MarshintineNexusHub.NEXUS != MarshintineSky.SKY && MarshintineNexusHub.NEXUS != MarshintineOldKeeps.HOLLOW && MarshintineNexusHub.NEXUS != MarshintineMistyVeil.VEIL, "the Nexus is a world of its own (dimension 4)");
        // (v0.1.139 rebuilt the Nexus as a sphere: its shape is checked in V01139GrandNexusTest)
        double[] ar = MarshintineNexusHub.arrival();
        int ax = (int) Math.floor(ar[0]), ay = (int) Math.floor(ar[1]), az = (int) Math.floor(ar[2]);
        int[] under = MarshintineNexusHub.block(ax, ay - 1, az);
        check(under != null && under[0] == H && is(MarshintineNexusHub.block(ax, ay, az), 0, 0) && is(MarshintineNexusHub.block(ax, ay + 1, az), 0, 0), "you arrive standing on the ring with room to stand");
        check(Math.hypot(ar[0], ar[2] - MarshintineNexusHub.GATE_R) < 5, "right in front of the gate you came through");
        // saving
        Path dir = Files.createTempDirectory("nx138");
        MarshintineNexusHub.returnPos = new double[]{-1200.5, -93.0, 3401.25};
        MarshintineNexusHub.save(MarshintineNexusHub.file(dir));
        MarshintineNexusHub.returnPos = null;
        MarshintineNexusHub.load(MarshintineNexusHub.file(dir));
        check(MarshintineNexusHub.returnPos != null && MarshintineNexusHub.returnPos[0] == -1200.5 && MarshintineNexusHub.returnPos[2] == 3401.25, "where you crossed from is saved with the realm");
        MarshintineNexusHub.returnPos = null; MarshintineNexusHub.save(MarshintineNexusHub.file(dir));
        check(!Files.exists(MarshintineNexusHub.file(dir)), "no file when there's nothing to remember");
        // titles and the Compendium
        check(MarshintineCompendium.find("nexus") != null && MarshintineCompendium.find("nexus").trigger().equals("event:nexus_reached"), "advancement The Crossing");
        check(MarshintineNexusHub.FALL_Y < MarshintineNexusHub.ANTENNA_BOTTOM && MarshintineNexusHub.FALL_Y > MarshintineNexusHub.ANTENNA_BOTTOM - 60, "step off the edge and you fall back to the world, below the lowest point");
        // the wiring
        String icw = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/InfiniteChunkWorld.java"));
        String glue = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        String life = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(icw.contains("MarshintineNexusHub.generate(c, seed())"), "the chunk world generates the Nexus in its dimension");
        check(glue.contains("MarshintineNexusHub.DIR") && !MarshintineNexusHub.DIR.equals(MarshintineSky.DIR), "the Nexus keeps its own region files");
        check(life.contains("switchDimension(MarshintineNexusHub.NEXUS)") && life.contains("MarshintineNexusHub.save(") && life.contains("MarshintineNexusHub.load("), "a realm saved on the Nexus loads there again");
        check(app.contains("veil.dimension == MarshintineNexusHub.NEXUS) return;") && app.contains("renderSpace("), "no monsters on the Nexus; stars and the world below are drawn");
        check(app.contains("veil.dimension != MarshintineNexusHub.NEXUS) InfernalChampionSystem.tick(") && app.contains("veil.dimension != MarshintineNexusHub.NEXUS) HorizonWildlifeSystem.tick("), "no Highland champions or wildlife wander the Nexus");
        String hub = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineNexusHub.java"));
        check(hub.contains("app.mobs.removeIf(m -> !m.tamed)") && hub.contains("InfernalChampionSystem.clear()") && hub.contains("SUMMONS.clear()"), "no bosses on the Nexus: every boss, champion and wild mob is cleared away, tamed companions kept");
        check(app.contains("app.chunkWorld.logic = null;") || glue.contains("app.chunkWorld.logic = null;"), "maintenance: Marshdust still starts afresh on every world switch");

        System.out.println(fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
