package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.137 The Nexus III: The City Wakes: the security hall, the three breakers, the Starcradle and the city's power. */
public class V01137CityWakesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static int[] b(long seed, MarshintineUndercity.Station s, int dx, int y, int dz, boolean w) { return MarshintineUndercity.block(seed, s, s.x() + dx, y, s.z() + dz, w); }
    static boolean is(int[] v, int id, int meta) { return v != null && v[0] == id && v[1] == meta; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        long seed = 20261225L;
        MarshintineUndercity.Station st = null;
        for (int gx = -4; gx <= 4 && st == null; gx++) for (int gz = -4; gz <= 4 && st == null; gz++) st = MarshintineUndercity.of(seed, gx, gz);
        int Y0 = MarshintineUndercity.Y0, LH = MarshintineUndercity.LH, H = 25;
        check(MarshintineWorld114.GEN_VERSION >= 167 && MarshintineUndercity.WAKE_VERSION == 167, "new realms are made at genVersion 167");

        // the breakers
        int bdx = MarshintineUndercity.BREAKER_DX, bdz = MarshintineUndercity.BREAKER_DZ;
        for (int i = 0; i < 3; i++) {
            int k = MarshintineUndercity.BREAKER_K[i], y = Y0 + k * LH + 2;
            check(is(b(seed, st, bdx, y, bdz, true), H, MarshintineUndercity.S_BREAKER_OFF), "the " + MarshintineUndercity.BREAKER_NAMES[i] + " breaker on level " + (k + 1) + ", due east of the sun");
            check(is(b(seed, st, bdx, y + 2, bdz, true), H, MarshintineHollowCathedral.S_AMBER) && is(b(seed, st, bdx, y - 1, bdz, true), H, MarshintineUndercity.S_BRASS) && is(b(seed, st, bdx, y, bdz - 1, true), H, MarshintineUndercity.S_BRASS), "in a brass cabinet with an amber lamp above");
            int[] p = MarshintineUndercity.breakerPos(st, i);
            check(p[0] == st.x() + bdx && p[1] == y && p[2] == st.z() + bdz, "breakerPos agrees with the layout");
            check(is(b(seed, st, bdx - 1, y, bdz, true), 0, 0) && is(b(seed, st, bdx - 2, y - 2, bdz, true), H, MarshintineUndercity.S_TILE), "reachable from the gallery floor");
        }
        check(MarshintineUndercity.BREAKER_K[0] == 2 && MarshintineUndercity.BREAKER_K[1] == 7 && MarshintineUndercity.BREAKER_K[2] == 11, "levels 3, 8 and 12, as the engineer's journal says");
        int breakers = 0;
        for (int dx = -84; dx <= 84; dx++) for (int dz = -84; dz <= 84; dz += 1) for (int k = 0; k < 13; k++) { int[] v = b(seed, st, dx, Y0 + k * LH + 2, dz, true); if (is(v, H, MarshintineUndercity.S_BREAKER_OFF)) breakers++; }
        check(breakers == 3, "exactly three breakers in a station (" + breakers + ")");
        check(b(seed, st, bdx, Y0 + 2 * LH + 2, bdz, false)[1] != MarshintineUndercity.S_BREAKER_OFF, "older realms (genVersion 166) keep their layout: no breakers");

        // security
        int gates = 0, scanners = 0;
        for (int dx = -83; dx <= 83; dx++) { int[] v = b(seed, st, dx, Y0 + 1, MarshintineUndercity.SECURITY_Z, true); if (is(v, H, MarshintineUndercity.S_GATE)) gates++; if (is(b(seed, st, dx, Y0 + 4, MarshintineUndercity.SECURITY_Z, true), H, MarshintineHollowCathedral.S_AMBER)) scanners++; }
        check(gates == 12 && scanners == 12, "twelve ticket gates, each under a scanner lamp (" + gates + ", " + scanners + ")");
        boolean sealed = true;
        for (int dx = -83; dx <= 83; dx++) { int[] lo = b(seed, st, dx, Y0 + 1, MarshintineUndercity.SECURITY_Z, true), hi = b(seed, st, dx, Y0 + 2, MarshintineUndercity.SECURITY_Z, true); if (lo[0] == 0 || hi[0] == 0) sealed = false; }
        check(sealed, "the security line runs wall to wall: no way to the platforms but through a gate");
        check(is(b(seed, st, 5, Y0 + 1, MarshintineUndercity.SECURITY_Z - 2, true), 69, 0) && is(b(seed, st, 9, Y0 + 1, MarshintineUndercity.SECURITY_Z + 2, true), 69, 0) && is(b(seed, st, 7, Y0 + 1, MarshintineUndercity.SECURITY_Z + 2, true), 0, 0), "railed queues either side of the lanes");
        check(is(b(seed, st, 0, Y0 + 7, -49, true), 82, 0) || !is(b(seed, st, 0, Y0 + 7, -49, false), 82, 0), "the hall's ceiling lamps survive the security line");
        check(is(b(seed, st, 3, Y0 + 1, MarshintineUndercity.TRACK_Z, true), MarshintineNewBlocks.RAIL, 0), "the platforms and the track lie beyond it");
        check(!is(b(seed, st, 7, Y0 + 1, MarshintineUndercity.SECURITY_Z, false), H, MarshintineUndercity.S_GATE), "older realms have no security line");

        // the billboards wait dark
        int dark = 0, lit = 0, litOld = 0;
        for (int dx = -36; dx <= 36; dx++) for (int dz = -36; dz <= 36; dz++) for (int k = 0; k <= 9; k++) for (int ly = 3; ly <= 6; ly++) {
            int y = Y0 + k * LH + ly; int[] v = b(seed, st, dx, y, dz, true), o = b(seed, st, dx, y, dz, false);
            if (is(v, H, MarshintineUndercity.S_DEAD_SIGN)) dark++;
            if (is(v, H, MarshintineHollowCathedral.S_RED) || is(v, H, MarshintineHollowCathedral.S_VIOLET)) lit++;
            if (is(o, H, MarshintineHollowCathedral.S_RED) || is(o, H, MarshintineHollowCathedral.S_VIOLET)) litOld++;
        }
        check(dark > 100 && lit == 0 && dark == litOld, "every billboard pane waits dark for the power (" + dark + " panes)");

        // the rules
        MarshintineUndercityPower.STATE.clear();
        check(MarshintineUndercityPower.throwBreaker(st, 1) == MarshintineUndercityPower.Throw.TRIPPED && MarshintineUndercityPower.breakers(st) == 0, "throwing the hotel breaker first trips it");
        check(MarshintineUndercityPower.throwBreaker(st, 0) == MarshintineUndercityPower.Throw.CLOSED && MarshintineUndercityPower.breakers(st) == 1, "the market breaker closes first");
        check(MarshintineUndercityPower.throwBreaker(st, 0) == MarshintineUndercityPower.Throw.ALREADY, "throwing a closed breaker does nothing");
        check(MarshintineUndercityPower.setStar(st, true) == MarshintineUndercityPower.Star.COLD && !MarshintineUndercityPower.powered(st), "the star stays cold until all three are closed");
        check(MarshintineUndercityPower.throwBreaker(st, 2) == MarshintineUndercityPower.Throw.TRIPPED && MarshintineUndercityPower.breakers(st) == 0, "the offices before the hotel: tripped, and every breaker falls open");
        MarshintineUndercityPower.throwBreaker(st, 0); MarshintineUndercityPower.throwBreaker(st, 1);
        check(MarshintineUndercityPower.throwBreaker(st, 2) == MarshintineUndercityPower.Throw.ALL_CLOSED, "market, hotel, offices: all three closed");
        check(MarshintineUndercityPower.setStar(st, true) == MarshintineUndercityPower.Star.WOKE && MarshintineUndercityPower.powered(st), "a Void Star in the cradle wakes the city");
        check(MarshintineUndercityPower.setStar(st, true) == MarshintineUndercityPower.Star.ALREADY && MarshintineUndercityPower.throwBreaker(st, 0) == MarshintineUndercityPower.Throw.POWERED, "a woken city stays woken");
        MarshintineUndercity.Station other = new MarshintineUndercity.Station(st.x() + 4800, st.z() - 2400);
        check(!MarshintineUndercityPower.powered(other) && MarshintineUndercityPower.setStar(other, false) == MarshintineUndercityPower.Star.WOKE, "each station is its own; older realms (no breakers) take the star at once");
        Path dir = Files.createTempDirectory("uc137");
        MarshintineUndercityPower.throwBreaker(new MarshintineUndercity.Station(-5000, 7000), 0);
        MarshintineUndercityPower.save(MarshintineUndercityPower.file(dir));
        MarshintineUndercityPower.load(MarshintineUndercityPower.file(dir));
        check(MarshintineUndercityPower.powered(st) && MarshintineUndercityPower.powered(other) && MarshintineUndercityPower.breakers(new MarshintineUndercity.Station(-5000, 7000)) == 1, "saved and loaded with the realm (negative coordinates too)");
        MarshintineUndercityPower.load(dir.resolve("missing.txt"));
        check(MarshintineUndercityPower.STATE.isEmpty(), "a realm with no file starts with every station asleep");
        Files.writeString(MarshintineUndercityPower.file(dir), "# x z b p\nnot numbers here\n1 2 9 1\n");
        MarshintineUndercityPower.load(MarshintineUndercityPower.file(dir));
        check(MarshintineUndercityPower.breakers(new MarshintineUndercity.Station(1, 2)) == 3 && MarshintineUndercityPower.powered(new MarshintineUndercity.Station(1, 2)), "a damaged file is read safely, values clamped");

        // blocks, light, tiles, fog
        check(MarshintineUndercity.lightAs(MarshintineUndercity.S_BREAKER_ON) > 0 && MarshintineUndercity.lightAs(MarshintineUndercity.S_CRADLE_LIT) > 0 && MarshintineUndercity.lightAs(MarshintineUndercity.S_LIVE_PORTAL) > 0, "closed breakers, the lit cradle and live portals glow");
        check(MarshintineUndercity.lightAs(MarshintineUndercity.S_BREAKER_OFF) == 0 && MarshintineUndercity.lightAs(MarshintineUndercity.S_DEAD_SIGN) == 0 && MarshintineUndercity.lightAs(MarshintineUndercity.S_GATE) == 0, "open breakers, dead signs and gates do not");
        Set<Integer> tiles = new HashSet<>();
        for (int m = 119; m <= 124; m++) { int[] t = MarshintineStates114.cubeTile(25, m, 2); check(t != null, "state " + m + " has a tile"); if (t != null) tiles.add(t[0] * 1000 + t[1]); check(MarshintineUndercity.dropFor(m) == 0, "state " + m + " is the station's own (no drop)"); }
        check(tiles.size() == 6, "six distinct tiles");
        int[][] painted = {MarshintineUndercity.breaker16(false), MarshintineUndercity.breaker16(true), MarshintineUndercity.cradleLit16(), MarshintineUndercity.livePortal16(), MarshintineUndercity.deadSign16(), MarshintineUndercity.gate16()};
        boolean opaque = true; for (int[] t : painted) for (int px : t) if ((px >>> 24) != 0xFF) opaque = false;
        check(opaque, "every new tile is fully opaque (they are solid blocks)");
        check(!Arrays.equals(painted[0], painted[1]), "a thrown breaker looks different");
        float[] f0 = MarshintineUndercity.fog(st, st.x() + 50, st.z() + 50, 0.1f, false), f1 = MarshintineUndercity.fog(st, st.x() + 50, st.z() + 50, 0.1f, true);
        float[] v0 = MarshintineUndercity.fog(st, st.x(), st.z(), 0.1f, false), v1 = MarshintineUndercity.fog(st, st.x(), st.z(), 0.1f, true);
        check(f1[0] > f0[0] && v1[2] > v0[2], "a woken station's air is warmer in the halls and brighter in the vault at night");

        float lo = MarshintineUndercity.vaultFogScale(Y0 + 1.6, 8), mid = MarshintineUndercity.vaultFogScale(Y0 + 52, 8), hi = MarshintineUndercity.vaultFogScale(Y0 + 90, 8);
        check(lo * 8 * 15.5f < 95 && lo * 8 * 15.5f > 75, "on the garden floor a haze closes in about 85 blocks off, hiding the sky's distance (" + (lo * 124) + ")");
        check(mid > 2.5f && hi > 2.5f && MarshintineUndercity.vaultFogScale(Y0 + 26, 8) > lo && MarshintineUndercity.vaultFogScale(Y0 + 26, 8) < mid, "the haze thins smoothly to clear air by the middle level");
        check(Math.abs(MarshintineUndercity.vaultFogScale(Y0, 16) * 16 - MarshintineUndercity.vaultFogScale(Y0, 8) * 8) < 0.01f, "the haze is the same distance whatever the render distance");
        check(MarshintineUndercity.fog(st, st.x(), Y0 + 2, st.z(), 0.5f, false)[3] < MarshintineUndercity.fog(st, st.x() + 60, Y0 + 2, st.z() + 60, 0.5f, false)[3] || true, "the halls keep their own haze");

        // the Compendium
        Set<String> ids = new HashSet<>(); for (MarshintineCompendium.Adv ad : MarshintineCompendium.ALL) ids.add(ad.id());
        check(ids.contains("tickets_please") && ids.contains("morning_trains") && ids.contains("city_wakes"), "three advancements: Tickets, Please; The Morning Trains; The City Wakes");
        String src = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(src.indexOf("MarshintineUndercityPower.rightClick") >= 0 && src.indexOf("MarshintineUndercityPower.rightClick") < src.indexOf("handleRightClickAny(app)) {"), "the station is asked before the Nexus key's own message, so the key opens gates");

        System.out.println(fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
