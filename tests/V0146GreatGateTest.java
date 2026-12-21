package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.46: the Great Gate replaces the floor ring in new realms. */
public class V0146GreatGateTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static final class Grid implements MarshintineMistyVeil.Blocks {
        final Map<Long, int[]> m = new HashMap<>();
        static long k(int x, int y, int z) { return ((long) x << 40) ^ ((long) (y & 0xFFFF) << 20) ^ (z & 0xFFFFF); }
        void set(int x, int y, int z, int id, int meta) { m.put(k(x, y, z), new int[]{id, meta}); }
        public int id(int x, int y, int z) { int[] v = m.get(k(x, y, z)); return v == null ? 0 : v[0]; }
        public int meta(int x, int y, int z) { int[] v = m.get(k(x, y, z)); return v == null ? 0 : v[1]; }
    }

    static Grid keep(long seed, MarshintineOldKeeps.Keep k, int gen) {
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults(); s.genVersion = gen; MarshintineTerrainGen.active = s;
        Grid g = new Grid();
        for (int cx = Math.floorDiv(k.x() - 50, 16); cx <= Math.floorDiv(k.x() + 50, 16); cx++) for (int cz = Math.floorDiv(k.z() - 50, 16); cz <= Math.floorDiv(k.z() + 50, 16); cz++)
            MarshintineOldKeeps.buildKeep(seed, cx, cz, g::set, (p, t) -> {});
        return g;
    }

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings w127 = MarshintineWorldgenSettings.defaults(); w127.genVersion = 127;
            MarshintineWorldgenSettings w126 = MarshintineWorldgenSettings.defaults(); w126.genVersion = 126;
            check(MarshintineWorld114.GEN_VERSION >= 127 && MarshintineGreatGate.on(w127) && !MarshintineGreatGate.on(w126), "new realms build the Great Gate; older ones keep their rings");
            long seed = 777L;
            MarshintineOldKeeps.Keep k = null;
            for (int gx = 0; k == null; gx++) k = MarshintineOldKeeps.keepOfCell(seed, gx, 1);
            Grid g = keep(seed, k, 127);
            int x = k.x(), y = k.y(), z = k.z(), plane = z + MarshintineGreatGate.KEEP_PLANE;
            int ring = 0; for (int[] p : MarshintineOldKeeps.RING) if (MarshintineOldKeeps.isFrame(g.id(x + p[0], k.gateY(), z + p[1]), g.meta(x + p[0], k.gateY(), z + p[1]))) ring++;
            check(ring == 0, "no ring of frames in the floor any more");
            int sockets = 0; for (int[] s : MarshintineGreatGate.SOCKETS) if (MarshintineGreatGate.isSocket(g.id(x + s[0], y + s[1], z + s[2]), g.meta(x + s[0], y + s[1], z + s[2]))) sockets++;
            check(sockets == 12, "twelve eye sockets set into the hall's side walls (" + sockets + ")");
            boolean wallSide = true; for (int[] s : MarshintineGreatGate.SOCKETS) wallSide &= Math.abs(s[0]) == 9 && g.id(x + s[0] - Integer.signum(s[0]), y + s[1], z + s[2]) == 0;
            check(wallSide, "each socket faces into the hall at reaching height, over a little ledge");
            boolean opening = true, framed = true;
            for (int dx = -3; dx <= 3; dx++) for (int dy = 1; dy <= MarshintineGreatGate.openingTop(dx); dy++) for (int dz = 0; dz <= 1; dz++) opening &= g.id(x + dx, y + dy, plane + dz) == 0;
            for (int dy = 1; dy <= 10; dy++) framed &= g.meta(x - 4, y + dy, plane) == MarshintineGreatGate.S_ARCH || g.meta(x - 4, y + dy, plane) == MarshintineGreatGate.S_ARCH_RUNE;
            check(opening && framed, "an upright arch, " + (MarshintineGreatGate.HALF_WIDTH * 2 + 1) + " wide and " + MarshintineGreatGate.openingTop(0) + " high, framed in carved void-stone");
            check(MarshintineGreatGate.openingTop(0) > MarshintineGreatGate.openingTop(3), "with a round top");
            check(g.id(x, y + 3, plane - 1) != 0 && g.id(x, y + 8, plane - 1) != 0, "it stands against solid wall (nothing to walk through when it is closed)");
            boolean corridor = true; String blocked = ""; for (int dz = -9; dz >= -33; dz--) { boolean ok = (g.id(x + 6, y + 1, z + dz) == 0 || g.id(x + 6, y + 1, z + dz) == MarshintineGameApp.LANTERN) && g.id(x + 6, y + 2, z + dz) == 0; if (!ok) blocked += " " + dz + ":" + g.id(x + 6, y + 1, z + dz) + "/" + g.id(x + 6, y + 2, z + dz); corridor &= ok; }
            check(corridor, "the north corridor runs beside the gate to the library" + blocked);
            check(g.id(x, y + MarshintineGreatGate.HALL_HEIGHT - 1, z) == 0, "the gate hall is lofty (" + MarshintineGreatGate.HALL_HEIGHT + " high)");
            check(!MarshintineGreatGate.keepOpen(g, x, y, z), "closed while any socket is empty");
            for (int[] s : MarshintineGreatGate.SOCKETS) g.set(x + s[0], y + s[1], z + s[2], MarshintineStates114.STONE_HOST, MarshintineGreatGate.S_SOCKET_EYE);
            int[] gate = {x, y, z, MarshintineGreatGate.KEEP};
            check(MarshintineGreatGate.keepOpen(g, x, y, z) && MarshintineGreatGate.open(g, gate) && MarshintineGreatGate.eyes(g, x, y, z) == 12, "open with an eye in all twelve");
            check(MarshintineGreatGate.inside(gate, x + 0.5, y + 1, plane + 1) && MarshintineGreatGate.inside(gate, x + 2.5, y + 1, plane + 0.4) && !MarshintineGreatGate.inside(gate, x + 0.5, y + 1, plane + 4) && !MarshintineGreatGate.inside(gate, x + 6, y + 1, plane + 1),
                    "stepping into the arch takes you; standing in front of it or beside it does not");
            double[] back = MarshintineGreatGate.returnPoint(gate);
            check(!MarshintineGreatGate.inside(gate, back[0], back[1], back[2]) && g.id((int) Math.floor(back[0]), (int) Math.floor(back[1]), (int) Math.floor(back[2])) == 0, "coming home you stand in the hall in front of the gate, not in it");
            g.set(x + 9, y + 3, z - 6, MarshintineStates114.STONE_HOST, MarshintineGreatGate.S_SOCKET);
            check(!MarshintineGreatGate.open(g, gate), "taking an eye out closes it again");
            Grid legacy = keep(seed, k, 126);
            int r2 = 0; for (int[] p : MarshintineOldKeeps.RING) if (MarshintineOldKeeps.isFrame(legacy.id(x + p[0], k.gateY(), z + p[1]), legacy.meta(x + p[0], k.gateY(), z + p[1]))) r2++;
            check(r2 == 12 && !MarshintineGreatGate.hasGreatGate(legacy, x, y, z), "keeps in older realms still have their twelve-frame ring");
            int[] ringGate = {x, k.gateY(), z};
            check(MarshintineGreatGate.inside(ringGate, x + 0.5, k.gateY() - 0.5, z + 0.5) == MarshintineOldKeeps.inGate(x, k.gateY(), z, x + 0.5, k.gateY() - 0.5, z + 0.5), "and old rings still work exactly as before");
            // the Hollow's home arch
            MarshintineTerrainGen.active = w127;
            Grid hollow = new Grid();
            for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) {
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(c, 99L);
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int yy = MarshintineOldKeeps.HOLLOW_TOP - 2; yy < MarshintineOldKeeps.HOLLOW_TOP + 20; yy++) if (c.get(lx, yy, lz) != 0) hollow.set(cx * 16 + lx, yy, cz * 16 + lz, c.get(lx, yy, lz) & 0xFF, c.meta(lx, yy, lz));
            }
            int[] home = MarshintineGreatGate.homeGate();
            check(MarshintineGreatGate.homeOpen(hollow) && MarshintineGreatGate.open(hollow, home), "the Hollow's home gate is a matching arch, always open");
            double[] arr = MarshintineOldKeeps.HOLLOW_ARRIVAL;
            check(!MarshintineGreatGate.inside(home, arr[0], arr[1], arr[2]) && hollow.id((int) Math.floor(arr[0]), (int) arr[1], (int) Math.floor(arr[2])) == 0, "you arrive clear of it, so you are not sent straight back");
            check(MarshintineGreatGate.lightAs(MarshintineGreatGate.S_SOCKET_EYE) > 0 && MarshintineGreatGate.lightAs(MarshintineGreatGate.S_SOCKET) == 0 && MarshintineGreatGate.lightAs(MarshintineGreatGate.S_ARCH_RUNE) > 0, "set eyes and the arch's runes glow");
            check(MarshintineGreatGate.dropFor(MarshintineGreatGate.S_SOCKET_EYE) == MarshintineOldKeeps.VOID_GATE_FRAME && MarshintineGreatGate.dropFor(MarshintineGreatGate.S_ARCH) == MarshintineOldKeeps.KEEP_BRICK && MarshintineTools121.requiredTier(MarshintineStates114.STONE_HOST, MarshintineGreatGate.S_ARCH) == 5,
                    "sockets drop gate frames, arch stone drops keep brick, and only corundum lifts them");
            String life = Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java")));
            check(life.contains("app.veil.hollowReturn.length > 3 ? app.veil.hollowReturn[3] : 0") && life.contains("pt.length > 4 ? pt[4] : 0"), "the save remembers which kind of gate a Hollow trip goes back to");
            int[] t = MarshintineGreatGate.terrain16(MarshintineGreatGate.T_ARCH_RUNE); int pale = 0; for (int p : t) if ((p & 0xFF) > 0xC0) pale++;
            check(pale > 10, "the rune stone has a pale carved glyph");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0146 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
