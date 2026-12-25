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
        // the concourse
        check(is(MarshintineNexusHub.block(0, B + 20, 3), H, MarshintineUndercity.S_BRASS) && is(MarshintineNexusHub.block(0, B + 33, 0), H, MarshintineNeroStone.S_NEROSTONE), "a brass clock tower with a NeroStone lamp at its crown");
        check(is(MarshintineNexusHub.block(0, B + 24, 3), H, MarshintineHollowCathedral.S_AMBER) && is(MarshintineNexusHub.block(3, B + 24, 0), H, MarshintineHollowCathedral.S_AMBER), "amber clock faces on its sides");
        check(is(MarshintineNexusHub.block(0, B + 1, 3), 0, 0), "doors into the tower");
        check(is(MarshintineNexusHub.block(13, B, 0), 6, 0) && is(MarshintineNexusHub.block(13, B - 1, 0), H, MarshintineUndercity.S_BRASS), "a canal of water round the heart, in brass");
        check(is(MarshintineNexusHub.block(8, B, 2), H, MarshintineUndercity.S_TILE), "a plaza of station tile");
        int keel = 0; for (int y = B - 20; y < B; y++) if (MarshintineNexusHub.block(0, y, 8) != null) keel++;
        check(keel >= 10 && MarshintineNexusHub.block(28, B - 8, 0) == null, "a keel under the plaza, deep at the middle and thin at the edge (" + keel + ")");
        int logs = 0, lamps = 0;
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) for (int y = B + 1; y <= B + 5; y++) { int[] v = MarshintineNexusHub.block(x, y, z); if (v == null) continue; if (v[0] == 4) logs++; if (v[0] == 82) lamps++; }
        check(logs >= 24 && lamps >= 12, "garden trees and lamp posts on the concourse (" + logs + " logs, " + lamps + " lamps)");
        // spokes and ring
        boolean spokes = true;
        for (int i = 0; i < 12; i++) { double t = i * Math.PI / 6; int x = (int) Math.floor(Math.cos(t) * 50), z = (int) Math.floor(Math.sin(t) * 50); int[] v = MarshintineNexusHub.block(x, B, z); if (v == null || v[0] != H) spokes = false; }
        check(spokes, "twelve spokes out to the ring");
        check(MarshintineNexusHub.block(35, B, 35) == null, "open space between the spokes");
        check(MarshintineNexusHub.block(0, B, -74) != null && MarshintineNexusHub.block(52, B, 52) != null, "the outer ring goes all the way round");
        check(MarshintineNexusHub.block(120, B, 0) == null && MarshintineNexusHub.block(0, B - 40, 0) == null && MarshintineNexusHub.block(0, B + 60, 0) == null, "beyond it, empty space");
        // the gates
        int dead = 0, live = 0;
        for (int x = -80; x <= 80; x++) for (int z = -80; z <= 80; z++) { int[] v = MarshintineNexusHub.block(x, B + 4, z); if (is(v, H, MarshintineUndercity.S_DEAD_PORTAL)) dead++; if (is(v, H, MarshintineUndercity.S_LIVE_PORTAL)) live++; }
        check(live >= 4 && live <= 7 && dead >= 11 * 4, "twelve great gates on the ring: eleven dead, one live (" + live + " live, " + dead + " dead cells at eye height)");
        check(is(MarshintineNexusHub.block(0, B + 4, MarshintineNexusHub.GATE_R), H, MarshintineUndercity.S_LIVE_PORTAL), "the live gate is the southern one, the Undercity line");
        double[] ar = MarshintineNexusHub.arrival();
        int ax = (int) Math.floor(ar[0]), ay = (int) Math.floor(ar[1]), az = (int) Math.floor(ar[2]);
        int[] under = MarshintineNexusHub.block(ax, ay - 1, az);
        check(under != null && under[0] == H && is(MarshintineNexusHub.block(ax, ay, az), 0, 0) && is(MarshintineNexusHub.block(ax, ay + 1, az), 0, 0), "you arrive standing on the ring with room to stand");
        check(Math.hypot(ar[0], ar[2] - MarshintineNexusHub.GATE_R) < 5, "right in front of the gate you came through");
        int chests = 0, wool = 0;
        for (int x = -80; x <= 80; x++) for (int z = -80; z <= 80; z++) { int[] v = MarshintineNexusHub.block(x, B + 1, z); if (v != null && v[0] == 14) chests++; int[] w = MarshintineNexusHub.block(x, B + 4, z); if (w != null && w[0] == 30) wool++; }
        check(wool > 100 && chests >= 1 && chests <= 6, "traders' stalls round the ring under canopies, a few with a chest left behind (" + chests + " chests)");
        // generation
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 4);
        MarshintineNexusHub.generate(c, 1L);
        int solid = 0; for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = B - 20; y <= B + 10; y++) if (c.get(lx, y, lz) != 0) solid++;
        check(solid > 200, "the wheel is written into its chunks (" + solid + " blocks in one)");
        InfiniteChunkWorld.Chunk far = new InfiniteChunkWorld.Chunk(40, 40);
        MarshintineNexusHub.generate(far, 1L);
        boolean empty = true; for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = 0; y < 300; y += 7) if (far.get(lx, y, lz) != 0) empty = false;
        check(empty, "far chunks are empty space");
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
        check(MarshintineNexusHub.title(0, B, 10)[2].contains("Concourse") && MarshintineNexusHub.title(0, B, 74)[2].contains("Gates"), "titles: the Grand Concourse, the Ring of Gates");
        check(MarshintineCompendium.find("nexus") != null && MarshintineCompendium.find("nexus").trigger().equals("event:nexus_reached"), "advancement The Crossing");
        check(MarshintineNexusHub.FALL_Y < B - 20 && MarshintineNexusHub.FALL_Y > B - 100, "step off the edge and you fall back to the world, below the keel");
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
