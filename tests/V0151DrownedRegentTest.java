package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.51: the Drowned Regent, the only thing left alive in Ardcraig. */
public class V0151DrownedRegentTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            int R = MarshintineCapital.REGENT;
            check(R == 29 && "drowned_regent".equals(MarshintineMobTuning.name(R)) && MarshintineMobTuning.maxHp(R) >= 250, "the Drowned Regent is creature 29 with " + (int) MarshintineMobTuning.maxHp(R) + " health");
            check(MarshintineHostiles.isGuardian(R) && MarshintineHostiles.isHostile(R), "it is a hostile guardian (never despawns, never wanders off)");
            var m = MarshintineHostiles.create(R, 0, 0, 0, new Random(1));
            check(MarshintineHostiles.damage(m) == 8 && MarshintineHostiles.deathCause(R).contains("REGENT"), "it hits for 8 and has its own death message: " + MarshintineHostiles.deathCause(R));
            long seed = 20261236L; var s = MarshintineCapital.site(seed);
            double[] sp = MarshintineCapital.regentSpawn(seed);
            int sx = (int) Math.floor(sp[0]), sy = (int) Math.floor(sp[1]), sz = (int) Math.floor(sp[2]);
            var c = new InfiniteChunkWorld.Chunk(Math.floorDiv(sx, 16), Math.floorDiv(sz, 16)); MarshintineHollowBiomes.generate(c, seed);
            int below = c.get(Math.floorMod(sx, 16), sy - 1, Math.floorMod(sz, 16)) & 0xFF, at = c.get(Math.floorMod(sx, 16), sy, Math.floorMod(sz, 16)) & 0xFF, head = c.get(Math.floorMod(sx, 16), sy + 1, Math.floorMod(sz, 16)) & 0xFF;
            check(below != 0 && at == 0 && head == 0, "it rises standing on its throne's seat, with room above it");
            check(MarshintineCapital.inHall(seed, sp[0], sp[1], sp[2]), "the throne is inside the great hall");
            double gx = MarshintineCapital.wx(s, 0, 11) + 0.5, gz = MarshintineCapital.wz(s, 0, 11) + 0.5, nx = MarshintineCapital.wx(s, 0, -2) + 0.5, nz = MarshintineCapital.wz(s, 0, -2) + 0.5;
            check(!MarshintineCapital.nearThrone(seed, gx, s.y() + 4, gz) && MarshintineCapital.nearThrone(seed, nx, s.y() + 4, nz), "it stays still while you stand in the hall door, and rises once you walk in towards it");
            check(!MarshintineCapital.nearThrone(seed, MarshintineCapital.wx(s, 0, -40), s.y() + 4, MarshintineCapital.wz(s, 0, -40)) && !MarshintineCapital.nearThrone(seed, nx, s.y() + 40, nz), "nowhere else in the city wakes it (not outside, not up on the roof)");
            int n = 0; boolean leg = false;
            for (int i = 0; i < 100; i++) for (int[] st : MarshintineLootEngine.roll("marshintine:mobs/drowned_regent", new Random(i), null)) { n++; leg |= st[0] > 0; }
            check(MarshintineLootEngine.has("marshintine:mobs/drowned_regent") && n > 500 && leg, "it drops a king's ransom (" + n / 100 + " stacks a time on average)");
            check(MarshintineCompendium.ALL.stream().anyMatch(x -> x.id().equals("last_decree")) && MarshintineCompendium.ALL.stream().anyMatch(x -> x.id().equals("drowned_capital")), "the Compendium has 'A City Without Lamps' and 'The Last Decree'");
            check(MarshintineCapital.REGENT_BIT == 16 && (MarshintineCapital.REGENT_BIT & (1 | 2 | MarshintineOldKeeps.WARDEN_BIT | MarshintineHollowCathedral.WRAITH_BIT)) == 0, "its defeat is remembered in a bit of its own");
            check(MarshintineVeilGlue.DECREES.length >= 5, "it has decrees to shout before each blast");
            MarshintineWorldgenSettings v128 = MarshintineWorldgenSettings.defaults(); v128.genVersion = 128; MarshintineTerrainGen.active = v128;
            check(!MarshintineCapital.nearThrone(seed, nx, s.y() + 4, nz), "capitals from before the throne existed (v0.1.48/49 realms) have no Regent waiting");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0151 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
