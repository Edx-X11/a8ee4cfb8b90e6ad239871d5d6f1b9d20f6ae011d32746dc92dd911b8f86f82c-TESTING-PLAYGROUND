package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.84: The Depths Awaken, part three. The Climbers' Rests carved into the Abyssal Spires. */
public class V0184ClimbersRestTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static Map<Long, InfiniteChunkWorld.Chunk> build(long seed, MarshintineAbyss.Spire s) {
        Map<Long, InfiniteChunkWorld.Chunk> m = new HashMap<>();
        for (int cx = Math.floorDiv(s.x() - 30, 16); cx <= Math.floorDiv(s.x() + 30, 16); cx++)
            for (int cz = Math.floorDiv(s.z() - 30, 16); cz <= Math.floorDiv(s.z() + 30, 16); cz++) {
                var c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineAbyss.apply(c, seed); m.put(InfiniteChunkWorld.key(cx, cz), c);
            }
        return m;
    }
    static int b(Map<Long, InfiniteChunkWorld.Chunk> m, int x, int y, int z) { var c = m.get(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); return c == null ? -1 : c.get(x & 15, y, z & 15) & 0xFF; }
    static int meta(Map<Long, InfiniteChunkWorld.Chunk> m, int x, int y, int z) { var c = m.get(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); return c == null ? -1 : c.meta(x & 15, y, z & 15); }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        var s150 = MarshintineWorldgenSettings.defaults(); s150.genVersion = 150; MarshintineTerrainGen.active = s150;
        check(MarshintineWorld114.GEN_VERSION >= 150, "new realms are generated at version 150");
        int spires = 0, rests = 0; MarshintineAbyss.Spire one = null; MarshintineAbyss.Rest rest = null;
        for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) {
            var s = MarshintineAbyss.of(seed, gx, gz);
            if (s == null) continue;
            spires++;
            var r = MarshintineAbyss.rest(seed, s);
            if (r == null) continue;
            rests++;
            if (r.floor() < MarshintineAbyss.BASE_Y + 40 || r.floor() > s.tip() - 40 || r.r() < 3 || r.r() > 5) check(false, "a rest out of place: " + r);
            if (one == null) { one = s; rest = r; }
        }
        check(rests > spires / 6 && rests < spires / 2, "about one spire in three where it's thick enough (" + rests + " of " + spires + ")");
        MarshintineLootEngine.class.getName();
        var m = build(seed, one);
        int H = MarshintineStates114.STONE_HOST;
        check(b(m, rest.cx(), rest.floor() + 1, rest.cz()) == 14, "a chest stands in the middle of the floor");
        boolean room = true, floor = true;
        for (int dx = -rest.r(); dx <= rest.r(); dx++) for (int dz = -rest.r(); dz <= rest.r(); dz++) {
            if (Math.hypot(dx, dz) > rest.r()) continue;
            for (int dy = 1; dy <= 5; dy++) if (!(dx == 0 && dz == 0 && dy == 1)) room &= b(m, rest.cx() + dx, rest.floor() + dy, rest.cz() + dz) == 0;
            floor &= b(m, rest.cx() + dx, rest.floor(), rest.cz() + dz) == H && meta(m, rest.cx() + dx, rest.floor(), rest.cz() + dz) == MarshintineHollowRuins.S_BRICK;
        }
        check(room, "a round room five blocks high, carved clean");
        check(floor, "with a floor of hollow brick");
        int moss = 0;
        for (int dx = -rest.r(); dx <= rest.r(); dx++) for (int dz = -rest.r(); dz <= rest.r(); dz++)
            if (b(m, rest.cx() + dx, rest.floor() + 6, rest.cz() + dz) == H && meta(m, rest.cx() + dx, rest.floor() + 6, rest.cz() + dz) == MarshintineHollowBelow.S_LUMEN_MOSS) moss++;
        check(moss >= 8, "lit by a ring of lumen moss round the ceiling (" + moss + ")");
        // walk out through the doorway
        double fx = Math.cos(rest.face()), fz = Math.sin(rest.face());
        boolean open = true; int out = -1;
        for (int step = 0; step <= 30; step++) {
            int x = (int) Math.round(rest.cx() + fx * step), z = (int) Math.round(rest.cz() + fz * step);
            boolean air = true; for (int dy = 2; dy <= 3; dy++) air &= b(m, x, rest.floor() + dy, z) == 0;
            open &= air;
            if (step > rest.r() && MarshintineAbyss.at(seed, one, x, rest.floor() + 2, z) == 0) { out = step; break; }
        }
        check(open && out > 0, "a doorway leads straight out of the spire (" + out + " blocks)");
        int landing = 0;
        for (int step = out - 1; step <= out + 3; step++) {
            int x = (int) Math.round(rest.cx() + fx * step), z = (int) Math.round(rest.cz() + fz * step);
            if (b(m, x, rest.floor(), z) == H) landing++;
        }
        check(landing >= 3, "a brick landing juts out beyond it (" + landing + ")");
        String chests = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(chests.contains("game.loot_table(\"" + MarshintineAbyss.REST_LOOT + "\"") && chests.contains("marshintine:abyss_lantern"), "its chest has its own loot");
        check("abyss".equals(MarshintineBooks.familyOf(MarshintineAbyss.REST_LOOT)) && MarshintineBooks.FAMILY.length == MarshintineBooks.JOURNALS.length && "abyss".equals(MarshintineBooks.FAMILY[java.util.stream.IntStream.range(0, MarshintineBooks.JOURNALS.length).filter(k -> MarshintineBooks.JOURNALS[k][0].equals("A Climber's Notes")).findFirst().orElse(0)]), "and a climber's notes of its own");
        boolean lore = false; for (String[] j : MarshintineBooks.JOURNALS) lore |= j[0].equals("A Climber's Notes");
        check(lore, "A Climber's Notes is in the library");
        // older realms
        var s149 = MarshintineWorldgenSettings.defaults(); s149.genVersion = 149; MarshintineTerrainGen.active = s149;
        var m2 = build(seed, one);
        check(b(m2, rest.cx(), rest.floor() + 1, rest.cz()) != 14 && b(m2, rest.cx(), rest.floor() + 3, rest.cz()) == H, "realms from v0.1.82 keep their spires solid");
        System.out.println(fails == 0 ? "ALL " + n + " V0184 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
