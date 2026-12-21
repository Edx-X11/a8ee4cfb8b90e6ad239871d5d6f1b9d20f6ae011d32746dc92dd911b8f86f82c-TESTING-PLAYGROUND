package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.43: ore orbs in the Hollow's void. */
public class V0143OreOrbsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 125 && MarshintineOreOrbs.on(on), "new realms get ore orbs (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            int min = 9999, max = 0; int[] kinds = new int[4]; boolean clear = true, sized = true;
            for (long seed = 1; seed <= 8; seed++) {
                int n = 0;
                for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) for (MarshintineOreOrbs.Orb o : MarshintineOreOrbs.of(seed, gx, gz)) {
                    n++; kinds[o.kind()]++;
                    sized &= o.r() >= 3 && o.r() <= 5;
                    for (int dx = -o.r(); dx <= o.r(); dx++) for (int dz = -o.r(); dz <= o.r(); dz++) {
                        int[] col = MarshintineHollowBiomes.column(seed, o.x() + dx, o.z() + dz);
                        if (col != null && col[1] >= o.y() - o.r() - 2 && col[0] <= o.y() + o.r() + 2) clear = false;
                    }
                    MarshintineHollowSpheres.Sphere s = MarshintineHollowSpheres.of(seed, gx, gz);
                    if (s != null && Math.sqrt(Math.pow(s.x() - o.x(), 2) + Math.pow(s.y() - o.y(), 2) + Math.pow(s.z() - o.z(), 2)) < s.r() + o.r() + 2) clear = false;
                    clear &= !MarshintineHollowCathedral.near(seed, o.x(), o.z(), o.r() + 4) && Math.hypot(o.x(), o.z()) > MarshintineOldKeeps.ISLAND_R + 10;
                }
                min = Math.min(min, n); max = Math.max(max, n);
            }
            check(min >= 80 && max <= 220, "a good scattering in every realm (" + min + " to " + max + ")");
            check(kinds[0] > kinds[1] && kinds[1] > kinds[2] && kinds[2] > kinds[3] && kinds[3] > 0, "cobalt the commonest, then amethyst, rose crystal, and voidsilver the rarest " + Arrays.toString(kinds));
            check(sized, "orbs are small: radius 3 to 5");
            check(clear, "no orb touches an isle, a biosphere, the home island or the cathedral");
            long seed = 20261236L;
            MarshintineOreOrbs.Orb o = null;
            for (int gx = -8; gx <= 8 && o == null; gx++) for (int gz = -8; gz <= 8 && o == null; gz++) for (var q : MarshintineOreOrbs.of(seed, gx, gz)) if (q.r() == 5) { o = q; break; }
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(Math.floorDiv(o.x(), 16), Math.floorDiv(o.z(), 16));
            MarshintineHollowBiomes.generate(c, seed);
            int lx = Math.floorMod(o.x(), 16), lz = Math.floorMod(o.z(), 16);
            check((c.get(lx, o.y(), lz) & 0xFF) == MarshintineHollowRuins.STONE_HOST && c.meta(lx, o.y(), lz) == MarshintineHollowRuins.S_GLOAMITE, "a glowing gloamite heart at the middle");
            int glass = 0, ore = 0, air = 0;
            for (int dy = -o.r(); dy <= o.r(); dy++) {
                int id = c.get(lx, o.y() + dy, lz) & 0xFF;
                if (id == MarshintineGameApp.CLEAR_GLASS) glass++;
                if (id == MarshintineGameApp.COBALT_ORE || id == MarshintineGameApp.AMETHYST_ORE || id == MarshintineGameApp.ROSE_CRYSTAL || (id == MarshintineHollowRuins.STONE_HOST && c.meta(lx, o.y() + dy, lz) == MarshintineHollowRuins.S_VOIDSILVER)) ore++;
            }
            for (int dy : new int[]{o.r() + 2, -o.r() - 2}) if ((c.get(lx, o.y() + dy, lz) & 0xFF) == 0) air++;
            check(ore >= 2, "packed with ore (" + ore + " on one line through it)");
            check(air == 2, "hanging in open void, nothing above or below");
            int shellGlass = 0, shell = 0;
            for (int i = 0; i < 64; i++) {
                double th = i * 0.7, ph = (i % 8) * Math.PI / 8;
                int x = o.x() + (int) Math.round(Math.cos(th) * Math.sin(ph) * o.r()), y = o.y() + (int) Math.round(Math.cos(ph) * o.r()), z = o.z() + (int) Math.round(Math.sin(th) * Math.sin(ph) * o.r());
                if (Math.floorDiv(x, 16) != c.cx || Math.floorDiv(z, 16) != c.cz) continue;
                int id = c.get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF;
                if (id != 0) shell++;
                if (id == MarshintineGameApp.CLEAR_GLASS) shellGlass++;
            }
            check(shellGlass > 0 && shellGlass < shell, "a cracked glass casing: part glass, part bare ore (" + shellGlass + " of " + shell + ")");
            MarshintineWorldgenSettings lv = MarshintineWorldgenSettings.defaults(); lv.genVersion = 124; MarshintineTerrainGen.active = lv;
            InfiniteChunkWorld.Chunk legacy = new InfiniteChunkWorld.Chunk(c.cx, c.cz);
            MarshintineHollowBiomes.generate(legacy, seed);
            check((legacy.get(lx, o.y(), lz) & 0xFF) == 0, "realms made before v0.1.43 generate exactly as before");
            MarshintineOreOrbs.CACHE.clear(); MarshintineTerrainGen.active = on;
            boolean same = false; for (var q : MarshintineOreOrbs.of(seed, Math.floorDiv(o.x(), 96), Math.floorDiv(o.z(), 96))) same |= q.equals(o);
            check(same, "the same realm always has the same orbs");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0143 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
