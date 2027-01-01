package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.254 audit of the Undercity station sync: co-op shares each station's state; only the station's own blocks change. */
public class V01254UndercitySyncTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        MarshintineUndercityPower.load(null);
        MarshintineUndercity.Station st = new MarshintineUndercity.Station(1200, -3400);
        check("a fresh load hasn't heard from a host", !MarshintineUndercityPower.remoteSeen);
        MarshintineUndercityPower.throwBreaker(st, 0); MarshintineUndercityPower.throwBreaker(st, 1);
        Map<String, int[]> rec = MarshintineUndercityPower.allRecords();
        check("a station part-way woken is a shared record", rec.size() == 1 && Arrays.equals(rec.get("1200,-3400"), new int[]{2, 0}));
        MarshintineUndercityPower.load(null);
        check("a guest takes the host's state", MarshintineUndercityPower.applyRemote("1200,-3400", new int[]{3, 1}) && MarshintineUndercityPower.powered(st) && MarshintineUndercityPower.breakers(st) == 3 && MarshintineUndercityPower.remoteSeen);
        check("and checks it: bad keys and values are refused, numbers clamped", !MarshintineUndercityPower.applyRemote("nope", new int[]{1, 0}) && !MarshintineUndercityPower.applyRemote("1,2,3", new int[]{1, 0})
                && !MarshintineUndercityPower.applyRemote("5,6", new int[]{1}) && MarshintineUndercityPower.applyRemote("5,6", new int[]{99, 7})
                && MarshintineUndercityPower.breakers(new MarshintineUndercity.Station(5, 6)) == 3 && MarshintineUndercityPower.powered(new MarshintineUndercity.Station(5, 6)));
        check("a removed record puts a station back to cold", MarshintineUndercityPower.applyRemote("5,6", null) && !MarshintineUndercityPower.powered(new MarshintineUndercity.Station(5, 6)));
        check("not in co-op: not a guest", !MarshintineUndercityPower.coopGuest(null));
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getOrCreateChunk(0, 0);
        w.setBlock(3, 100, 3, MarshintineUndercity.HOST, MarshintineUndercity.S_BREAKER_OFF);
        w.setBlock(4, 100, 3, 35, MarshintineUndercity.S_BREAKER_OFF);
        check("the station's own block is its own; a player's block with the same state number isn't", MarshintineUndercityPower.own(w, 3, 100, 3) && !MarshintineUndercityPower.own(w, 4, 100, 3) && !MarshintineUndercityPower.own(w, 9999, 100, 9999));
        String p = src("MarshintineUndercityPower.java");
        check("sync and flicker change only the station's own blocks", p.contains("m != MarshintineUndercity.S_BREAKER_ON || !own(w, p[0], p[1], p[2])) continue;") && p.contains("&& own(w, st.x(), cy, st.z())")
                && p.contains("S_DEAD_PORTAL && own(w, st.x() + dx, y, az)") && p.contains("isFlickering(x, y, z) || !own(w, x, y, z)) continue;") && p.contains("if (m != RED && m != VIOLET || !own(w, x, y, z)) continue;")
                && p.contains("if (mm != RED && mm != VIOLET || !own(w, x, yy, z)) continue;"));
        check("a guest leaves the flicker to the host and syncs only with the host's state", p.contains("if (!guest || remoteSeen) sync(app, st, slow);") && p.contains("if (!guest) tickFlicker(app, st, dt);"));
        check("throwing a breaker or waking the city is shared", p.split("share\\(app, st\\); sync\\(app, st, true\\);").length == 3);
        String g = src("MarshintineSocialGlue.java");
        check("the game carries the records both ways", g.contains("else if (\"ucity\".equals(ns)) MarshintineUndercityPower.applyRemote(key, v);") && g.contains("MarshintineUndercityPower.allRecords().entrySet()"));
        check("undercity.txt is still written atomically", p.contains("MarshintineRegionStorage.writeAtomic(f, lines)"));
        MarshintineUndercityPower.load(null);
        System.out.println("V01254UndercitySyncTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01254 UNDERCITY SYNC CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
