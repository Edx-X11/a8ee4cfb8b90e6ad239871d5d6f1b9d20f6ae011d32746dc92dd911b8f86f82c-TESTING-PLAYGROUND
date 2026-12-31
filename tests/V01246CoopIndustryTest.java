package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.246 co-op sharing for sorting gates and millwright's benches. */
public class V01246CoopIndustryTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        MarshintineIndustry.SORTS.clear(); MarshintineIndustry.BENCHES.clear();
        MarshintineIndustry.applySort("0:4,70,-2", new int[]{141});
        check("a gate's setting from co-op is kept", MarshintineIndustry.SORTS.get("0:4,70,-2") == 141 && Arrays.equals(MarshintineIndustry.sortRecord("0:4,70,-2"), new int[]{141}));
        MarshintineIndustry.applySort("0:4,70,-2", null);
        check("and cleared", !MarshintineIndustry.SORTS.containsKey("0:4,70,-2") && MarshintineIndustry.sortRecord("0:4,70,-2") == null);
        MarshintineIndustry.applySort("0:1,1,1", new int[]{999999}); MarshintineIndustry.applySort("0:1,1,2", new int[]{141, 2}); MarshintineIndustry.applySort("0:1,1,3", new int[]{-4}); MarshintineIndustry.applySort(null, new int[]{141});
        check("nonsense from co-op is never kept", MarshintineIndustry.SORTS.isEmpty());
        int[] belt = {30, 30, 30, 10, 1272, 10, 0, 0, 0, MarshintineIndustry.BELT, 6};
        MarshintineIndustry.applyBench("0:2,70,-2", belt);
        check("a bench's recipe from co-op is kept, as a copy", Arrays.equals(MarshintineIndustry.BENCHES.get("0:2,70,-2"), belt) && MarshintineIndustry.BENCHES.get("0:2,70,-2") != belt
                && Arrays.equals(MarshintineIndustry.benchRecord("0:2,70,-2"), belt));
        MarshintineIndustry.applyBench("0:2,70,-2", null);
        check("and cleared", !MarshintineIndustry.BENCHES.containsKey("0:2,70,-2"));
        MarshintineIndustry.applyBench("0:3,1,1", new int[]{1, 2, 3});
        MarshintineIndustry.applyBench("0:3,1,2", new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, MarshintineIndustry.BELT, 6});
        MarshintineIndustry.applyBench("0:3,1,3", new int[]{999999, 0, 0, 0, 0, 0, 0, 0, 0, MarshintineIndustry.BELT, 6});
        MarshintineIndustry.applyBench("0:3,1,4", new int[]{30, 0, 0, 0, 0, 0, 0, 0, 0, 999999, 6});
        MarshintineIndustry.applyBench("0:3,1,5", new int[]{30, 0, 0, 0, 0, 0, 0, 0, 0, MarshintineIndustry.BELT, 0});
        check("broken bench records from co-op are never kept", MarshintineIndustry.BENCHES.isEmpty());
        String g = src("MarshintineIndustry.java"), sg = src("MarshintineSocialGlue.java");
        check("setting or clearing a gate tells co-op", g.contains("SORTS.put(ck, held); shareSort(app, ck);") && g.contains("SORTS.remove(ck); shareSort(app, ck);"));
        check("learning or forgetting a recipe tells co-op", g.contains("BENCHES.put(ck, l); shareBench(app, ck);") && g.contains("BENCHES.remove(ck); shareBench(app, ck);"));
        check("a new gate or bench on an old spot clears it for co-op too", g.contains("if (id == SORTER) shareSort(app, MarshintineStorage.chestKey(p[0], p[1], p[2]));") && g.contains("if (id == BENCH) shareBench(app, MarshintineStorage.chestKey(p[0], p[1], p[2]));"));
        check("co-op applies both kinds", sg.contains("else if (\"sort\".equals(ns)) MarshintineIndustry.applySort(key, v);") && sg.contains("else if (\"bench\".equals(ns)) MarshintineIndustry.applyBench(key, v);"));
        check("and someone joining gets them all", sg.contains("m.put(new String[]{\"sort\", k}, r);") && sg.contains("m.put(new String[]{\"bench\", k}, r);"));
        check("sent through the shared-record channel (which doesn't echo what it's applying)", sg.contains("void industryChanged(String ns, String key, int[] v) { if (coop != null) coop.sendKv(ns, key, v); }")
                && src("MarshintineCoop.java").contains("if (applyingRemote) return;"));
        System.out.println("V01246CoopIndustryTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01246 CO-OP INDUSTRY CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
