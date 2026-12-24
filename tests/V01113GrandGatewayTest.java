package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.113 the Grand Gateway of Yemora and the fortress the war broke (generation 165), and the terrain shader's sheet height. */
public class V01113GrandGatewayTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Map<Long, InfiniteChunkWorld.Chunk> CH = new HashMap<>();
    static long seed = 20261220L;
    static InfiniteChunkWorld.Chunk chunk(int cx, int cz) { return CH.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> { InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineSky.generate(c, seed); return c; }); }
    static int id(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF; }
    static int meta(int x, int y, int z) { return chunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16)).meta(Math.floorMod(x, 16), y, Math.floorMod(z, 16)); }
    static final int HOST = MarshintineStates114.STONE_HOST;

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 165 && st.genVersion >= 165 && MarshintineYemoraFortress.grand(), "new realms generate at version 165");
        var f = MarshintineYemoraFortress.fortress(seed);
        int x = f.x(), z = f.z(), T = MarshintineYemoraFortress.TOP, GX = x + MarshintineYemoraFortress.GW_DX, Z0 = z + MarshintineYemoraFortress.GW_Z0,
            W = MarshintineYemoraFortress.GW_W, H = MarshintineYemoraFortress.GW_H, Y0 = T + MarshintineYemoraFortress.GW_Y0;

        // ---- the Grand Gateway
        boolean open = true; for (int dz = 0; dz < W; dz++) for (int dy = 0; dy < H; dy++) open &= id(GX, Y0 + dy, Z0 + dz) == 0;
        check(open && W >= 14 && H >= 24, "its opening is " + W + " wide and " + H + " tall, and clear");
        int lit = 0; for (int dz = -1; dz <= W; dz++) for (int dy = 0; dy <= H; dy++) if (meta(GX, Y0 + dy, Z0 + dz) == MarshintineSky.S_CHEVRON_LIT && id(GX, Y0 + dy, Z0 + dz) == HOST) lit++;
        check(lit >= 18, "lit chevrons ring the opening (" + lit + ")");
        int top = 0; for (int y = T + 60; y > T; y--) if (id(GX, y, Z0 + W / 2) == HOST) { top = y - T; break; }
        check(top >= 40 && top > MarshintineYemoraFortress.FLOORS * MarshintineYemoraFortress.STOREY + 2, "its crown rises " + top + " blocks, over the keep's roof");
        check(meta(GX, T + top, Z0 + W / 2) == MarshintineEonTemples.S_GOLD_BLOCK, "a gold finial on top");
        int keystone = 0; for (int y = Y0 + H; y < Y0 + H + 4; y++) if (meta(GX, y, Z0 + W / 2) == MarshintineSky.S_SUNSHARD_ORE) keystone++;
        check(keystone == 1, "a Sunshard keystone over the opening");
        check(meta(GX - 4, T + 1, Z0 + W / 2) == MarshintineEonTemples.S_MOSAIC && id(GX - 4, T + 2, Z0 + W / 2) == 0, "it stands on a mosaic dais you can walk onto");
        int braziers = 0; for (int dz = -20; dz <= 20; dz++) if (meta(GX, T + 10, z + dz) == MarshintineSky.S_SUNSHARD_ORE && id(GX, T + 10, z + dz) == HOST) braziers++;
        check(braziers == 2, "two braziers burn beside it");
        List<MarshintineMistyVeil.Portal> ps = MarshintineYemoraFortress.gatePortals(seed);
        Set<String> cover = new HashSet<>(); boolean dims = true;
        for (var p : ps) { dims &= p.dim == MarshintineSkyGate.CODE + MarshintineSky.SKY && !p.alongX && p.x == GX; for (int i = 0; i < 2; i++) for (int j = 0; j < 3; j++) cover.add((p.z + i) + "," + (p.y + j)); }
        check(ps.size() == (W / 2) * (H / 3) && cover.size() == W * H && dims, ps.size() + " Sky Gate openings tile the whole archway, none overlapping");
        boolean anywhere = true; for (double[] q : new double[][]{{GX + 0.5, Y0 + 0.2, Z0 + 0.5}, {GX + 0.5, Y0 + H - 0.5, Z0 + W - 0.5}, {GX + 0.5, Y0 + H / 2.0, Z0 + W / 2.0}}) { boolean in = false; for (var p : ps) in |= p.inside(q[0], q[1], q[2]); anywhere &= in; }
        check(anywhere, "step through anywhere, corner or middle, and it takes you");
        String vg = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        check(vg.contains("MarshintineYemoraFortress.gatePortals(app.chunkWorld.seed())"), "the gate system knows every opening");

        // ---- the ruin
        int[][] br = MarshintineYemoraFortress.breaches(f);
        boolean noSouth = true; for (int[] b : br) noSouth &= b[0] != 2;
        check(br.length == 3 && noSouth, "three breaches, none in the gatehouse's south wall");
        int torn = 0;
        for (int[] b : br) {
            int bx = switch (b[0]) { case 1 -> x + 46; case 3 -> x - 46; default -> x + b[1]; }, bz = switch (b[0]) { case 0 -> z - 46; case 2 -> z + 46; default -> z + b[1]; };
            if (id(bx, T + 14, bz) == 0) torn++;
        }
        check(torn == 3, "each breach tears the wall down (" + torn + "/3)");
        int whole = 0; for (int k = -36; k <= 36; k += 4) if (id(x + k, T + 3, z + 46) == HOST || Math.abs(k) <= 2) whole++;
        check(whole == 19, "the south wall still stands, with its gate");
        int merlons = 0, gone = 0; for (int k = -40; k <= 40; k++) if (((x + k + z + 46) & 1) == 0) { merlons++; if (id(x + k, T + 16, z + 46) == 0) gone++; }
        check(gone > merlons * 0.12 && gone < merlons * 0.5, "a share of the merlons are knocked off (" + gone + "/" + merlons + ")");
        int ft = MarshintineYemoraFortress.fallenTower(f), tx = x + ((ft >> 1) == 0 ? -46 : 46), tz = z + ((ft & 1) == 0 ? -46 : 46);
        check(id(tx + 7, T + 8, tz) == HOST && id(tx + 7, T + 22, tz) == 0, "one tower is thrown down to a stump");
        int towers = 0; for (int cx = -1; cx <= 1; cx += 2) for (int cz = -1; cz <= 1; cz += 2) if (id(x + cx * 46 + 7, T + 22, z + cz * 46) == HOST) towers++;
        check(towers == 3, "the other three stand (" + towers + ")");
        int holes = 0; for (int[] h : MarshintineYemoraFortress.roofHoles(f)) if (id(x + h[0], T + 37, z + h[1]) == 0) holes++;
        check(holes == 2 && id(x - 15, T + 37, z + 15) == HOST, "the keep's roof has fallen in twice, and stands elsewhere");
        int rubble = 0, onPath = 0;
        for (int dx = -44; dx <= 44; dx++) for (int dz = -44; dz <= 44; dz++) {
            if (Math.abs(dx) <= 19 && Math.abs(dz) <= 19) continue;
            if (id(x + dx, T + 1, z + dz) == HOST && (meta(x + dx, T + 1, z + dz) == MarshintineSky.S_CRACKED_SKY_BRICK || meta(x + dx, T + 1, z + dz) == MarshintineSky.S_SKY_BRICK) && MarshintineYemoraFortress.gateway(dx, dz, 1) == null) {
                rubble++; if ((Math.abs(dx) <= 1 && dz > 0) || (Math.abs(dz) <= 1 && dx > 0 && dx <= 30)) onPath++;
            }
        }
        check(rubble > 40 && onPath == 0, "rubble lies in the courtyard (" + rubble + "), off the paths");
        boolean chests = true; for (int[] c : MarshintineYemoraFortress.chests(f)) chests &= id(c[0], c[1], c[2]) == 14;
        check(chests, "every chest is still there");
        boolean heart = false; for (int[] c : MarshintineYemoraFortress.chests(f)) heart |= MarshintineYemoraFortress.LOOTS[c[3]].equals(MarshintineYemoraFortress.LOOT_HEART) && c[1] < T && id(c[0], c[1], c[2]) == 14;
        check(id(x, T + 1, z + 18) == 0 && heart, "the keep's door is open and the Heart's chest waits below");

        // ---- older realms keep the fortress whole
        st.genVersion = 164;
        boolean same = true; Random r = new Random(4);
        for (int i = 0; i < 4000; i++) { int px = x + r.nextInt(100) - 50, pz = z + r.nextInt(100) - 50, py = T + 1 + r.nextInt(40); same &= Arrays.equals(MarshintineYemoraFortress.block(f, px, py, pz), MarshintineYemoraFortress.block0(f, px, py, pz)); }
        check(same && !MarshintineYemoraFortress.grand() && MarshintineYemoraFortress.gatePortals(seed).size() == 1, "realms made at 164 keep the whole fortress and its small gate");
        st.genVersion = MarshintineWorld114.GEN_VERSION;

        // ---- the shader's sheet
        String tr = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineTerrainRenderer.java"));
        check(!tr.contains("vec2(16.0, 32.0)") && tr.contains("vec2(16.0, ATLAS_ROWS)") && MarshintineTerrainRenderer.withRows("x / ATLAS_ROWS").equals("x / " + MarshintineAtlasMap.ROWS + ".0"), "the terrain shader reads the sheet's real height (48 rows), so blocks show their own faces");

        System.out.println(fails == 0 ? "ALL " + n + " GRAND GATEWAY CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
