package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v0.1.95: the recipe guide works out what you can craft from what you carry, and fills the grid for you.
 *
 * The game's recipes live in code (BetaMenuSystem.matchBetaRecipe and the recipe() hooks it calls), so the
 * guide does not keep a second copy of them. Instead it tries every recipe shape the game uses
 * ({@link #SHAPES}, one letter per distinct ingredient) with the items in your inventory, and keeps every
 * layout the game turns into something. The search runs on a worker thread and is redone only when the set
 * of item kinds you carry changes, not their counts.
 */
public final class MarshintineRecipeGuide {
    private MarshintineRecipeGuide() {}

    /**
     * Every recipe shape the game matches: rows, columns, then the pattern read row by row, one letter per
     * distinct ingredient and a dot for an empty cell. Collected from the recipe code (V0195 checks it stays
     * complete), plus row-by-row layouts for the shapeless recipes.
     */
    static final String[] SHAPES = {
            "11A",
            "12AA",
            "12AB",
            "13AAA",
            "13AAB",
            "13ABB",
            "13ABC",
            "13ABA",   /* v0.1.239 the shaft clutch */
            "21AA",
            "21AB",
            "22AAAA",
            "22AAAB",
            "22AABB",
            "22ABBA",
            "22ABBB",
            "23.A.A.A",
            "23.A.B.B",
            "23.A.BAB",
            "23A.A.A.",
            "23A.AA.A",
            "23A.AAAA",
            "23A.ABBB",
            "23AAAA..",
            "23AAAA.A",
            "23AAAAA.",
            "23AAAAAA",
            "23AAAAAB",
            "23AAAAB.",
            "23AAAABB",
            "23AAAB..",
            "23AAAB.B",
            "23AAABB.",
            "23AAABBB",
            "23AABB..",
            "23ABAAAA",
            "23ABAC.C",
            "23ABACCC",
            "31AAA",
            "31AAB",
            "31ABB",
            "31ABC",
            "32.A.A.A",
            "32.A.B.B",
            "32.A.BAB",
            "32A.A.A.",
            "32A.AAAA",
            "32A.ABBB",
            "32AAAAAA",
            "32AAAB.B",
            "32AAABBB",
            "32ABAAAA",
            "32ABAC.C",
            "32ABACCC",
            "33...A.AA.A",
            "33...AAAA.A",
            "33..A.B.B..",
            "33.A..A..B.",
            "33.A..A.ABA",
            "33.A..B..A.",
            "33.A..B..B.",
            "33.A..B..C.",
            "33.A..B.CDC",
            "33.A.ABA.A.",
            "33.A.ABACCC",
            "33.A.BBBCCC",
            "33.AA.B..B.",
            "33.AA.BA.B.",
            "33.ABA.B.AB",
            "33A..AA.AAA",
            "33A.A.A.A.A",
            "33A.AA.A...",
            "33A.AA.AAAA",
            "33A.AAAAA.A",
            "33A.AAAAAAA",
            "33A.AABA.A.",
            "33A.AABAA.A",
            "33.A.BBB.B.", "33..AAA.AA.", "33A.AABAAAA", "33A.AABAACA",
            "33AAABCBBBB", "33ABAACAADA", "33ABAACAAAA", "33.A..A.BB.",
            "33AA..B..B.",
            "33AA.AB..B.",
            "33AAA.A.ABA",
            "33AAA.B..B.",
            "33AAAA.A...",
            "33AAAA.AA.A",
            "33AAAA.AAAA",
            "33AAAA.AABA",
            "33AAAAAA.B.",
            "33AAAAAAA..",
            "33AAAAAAAA.",
            "33AAAAAAAAA",
            "33AAAAAAAAB",
            "33AAAAAAAB.",
            "33AAAAAAABB",
            "33AAAAAAB..",
            "33AAAAAABB.",
            "33AAAAABB..",
            "33AAAABAAAA",
            "33AAAABAACA",
            "33AAABBB.C.",
            "33AAABBBAAA",
            "33AAABCBBDB",
            "33ABA.C..C.",
            "33ABAA.AABA",
            "33ABAAAA.A.",
            "33ABAACAAAA",
            "33ABABABABA",
            "33ABABCBABA"
    };

    /** Hard stop for one search, so a huge inventory can never stall the worker. */
    static final int MAX_TRIES = 3_000_000;

    /** Something the game would craft: the 3x3 layout (top-left aligned), what comes out, and whether it fits the 2x2 inventory grid. */
    public record Recipe(int[] grid, int out, int outCount, boolean small) {
        /** How many of each item one craft takes. */
        public Map<Integer, Integer> needs() {
            Map<Integer, Integer> m = new HashMap<>();
            for (int v : grid) if (v != 0) m.merge(v, 1, Integer::sum);
            return m;
        }
        /** Layout as text, for a stable order. */
        String key() { return Arrays.toString(grid); }
    }

    /** The game's recipe check: a 3x3 grid in, {id, count} out ({0, 0} or null when nothing matches). */
    public interface Matcher { int[] match(int[] grid9); }

    /** Totals per item kind across the given slots (empty slots skipped). */
    public static Map<Integer, Integer> totals(int[] ids, int[] counts) {
        Map<Integer, Integer> m = new HashMap<>();
        for (int i = 0; i < ids.length; i++) if (ids[i] > 0 && counts[i] > 0) m.merge(ids[i], counts[i], Integer::sum);
        return m;
    }

    /** Every recipe that can be made at least once from the given totals. */
    public static List<Recipe> discover(Map<Integer, Integer> have, Matcher m) {
        int[] kinds = have.keySet().stream().mapToInt(Integer::intValue).sorted().toArray();
        List<Recipe> found = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int[] tries = {0};
        for (String s : SHAPES) {
            int h = s.charAt(0) - '0', w = s.charAt(1) - '0';
            String pat = s.substring(2);
            int roles = 0; int[] need = new int[9];
            for (char c : pat.toCharArray()) if (c != '.') { int r = c - 'A'; roles = Math.max(roles, r + 1); need[r]++; }
            int[] pick = new int[roles];
            search(kinds, have, m, h, w, pat, need, pick, 0, found, seen, tries);
            if (tries[0] >= MAX_TRIES) break;
        }
        found.sort((a, b) -> {
            int c = MarshintineItemRegistry.displayName(a.out()).compareTo(MarshintineItemRegistry.displayName(b.out()));
            return c != 0 ? c : a.key().compareTo(b.key());
        });
        return found;
    }

    private static void search(int[] kinds, Map<Integer, Integer> have, Matcher m, int h, int w, String pat, int[] need, int[] pick, int depth,
                               List<Recipe> found, Set<String> seen, int[] tries) {
        if (tries[0] >= MAX_TRIES) return;
        if (depth == pick.length) {
            int[] g = new int[9];
            for (int r = 0; r < h; r++) for (int c = 0; c < w; c++) {
                char ch = pat.charAt(r * w + c);
                g[r * 3 + c] = ch == '.' ? 0 : pick[ch - 'A'];
            }
            tries[0]++;
            int[] res;
            try { res = m.match(g); } catch (RuntimeException e) { res = null; }
            if (res == null || res.length < 2 || res[0] == 0 || res[1] <= 0) return;
            Recipe rec = new Recipe(g, res[0], res[1], h <= 2 && w <= 2);
            if (seen.add(rec.out() + "=" + new java.util.TreeMap<>(rec.needs()))) found.add(rec);   // one entry per thing and ingredient list: mirrored and shapeless layouts are the same recipe
            return;
        }
        outer:
        for (int k : kinds) {
            for (int j = 0; j < depth; j++) if (pick[j] == k) continue outer;
            if (have.getOrDefault(k, 0) < need[depth]) continue;
            pick[depth] = k;
            search(kinds, have, m, h, w, pat, need, pick, depth + 1, found, seen, tries);
        }
    }

    /** How many times the recipe can be made from the totals, at most {@code cap}. */
    public static int sets(Recipe r, Map<Integer, Integer> have, int cap) {
        int n = cap;
        for (Map.Entry<Integer, Integer> e : r.needs().entrySet()) n = Math.min(n, have.getOrDefault(e.getKey(), 0) / e.getValue());
        return Math.max(0, n);
    }

    /**
     * Lays {@code sets} crafts of the recipe into a grid ({@code size} 2 or 3 wide) from the inventory, moving
     * plain stacks before worn or enchanted ones. The grid must be empty. Returns false, changing nothing, when
     * the items are not there.
     */
    public static boolean fill(Recipe r, int sets, int size, int[] gridIds, int[] gridCounts, int[] gridTags, int[] invIds, int[] invCounts, int[] invTags) {
        if (sets <= 0 || (size == 2 && !r.small())) return false;
        for (int i = 0; i < gridIds.length; i++) if (gridIds[i] != 0 && gridCounts[i] > 0) return false;
        if (sets(r, totals(invIds, invCounts), sets) < sets) return false;
        int[] ids = invIds.clone(), counts = invCounts.clone(), tags = invTags.clone();
        int[] gi = new int[gridIds.length], gc = new int[gridIds.length], gt = new int[gridIds.length];
        for (int cell = 0; cell < 9; cell++) {
            int id = r.grid()[cell];
            if (id == 0) continue;
            int row = cell / 3, col = cell % 3;
            if (row >= size || col >= size) return false;
            int dst = row * size + col, left = sets;
            for (int pass = 0; pass < 2 && left > 0; pass++) {
                for (int i = 0; i < ids.length && left > 0; i++) {
                    if (ids[i] != id || counts[i] <= 0) continue;
                    boolean tagged = tags[i] != 0;
                    if (pass == 0 && tagged) continue;
                    int take;
                    if (tagged) { if (gc[dst] > 0) continue; take = 1; gt[dst] = tags[i]; }   // a worn or enchanted item keeps its cell to itself
                    else { if (gt[dst] != 0) continue; take = Math.min(left, counts[i]); }
                    gi[dst] = id; gc[dst] += take;
                    counts[i] -= take; left -= take;
                    if (counts[i] == 0) { ids[i] = 0; tags[i] = 0; }
                }
            }
            if (left > 0) return false;
        }
        System.arraycopy(ids, 0, invIds, 0, ids.length); System.arraycopy(counts, 0, invCounts, 0, counts.length); System.arraycopy(tags, 0, invTags, 0, tags.length);
        System.arraycopy(gi, 0, gridIds, 0, gi.length); System.arraycopy(gc, 0, gridCounts, 0, gc.length);
        if (gridTags != null) System.arraycopy(gt, 0, gridTags, 0, gt.length);
        return true;
    }

    // ------------------------------------------------------------------ the background search

    private static volatile List<Recipe> latest = List.of();
    private static volatile Set<Integer> latestKinds = Set.of();
    private static volatile boolean busy;
    private static Thread worker;

    /** The last finished search (empty until the first one finishes). */
    public static List<Recipe> latest() { return latest; }
    public static boolean busy() { return busy; }

    /** Starts a new search when the item kinds differ from the last one. Cheap to call every frame. */
    public static synchronized void refresh(Map<Integer, Integer> have, Matcher m) {
        Set<Integer> kinds = new HashSet<>(have.keySet());
        if (kinds.equals(latestKinds) || busy) return;
        latestKinds = kinds;
        busy = true;
        Map<Integer, Integer> copy = new HashMap<>(have);
        worker = new Thread(() -> {
            try { latest = discover(copy, m); }
            catch (Throwable t) { latest = List.of(); }
            finally { busy = false; }
        }, "marshintine-recipe-guide");
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    /** Forget the cached search (a new realm, or a reload of the data). */
    public static synchronized void reset() { latest = List.of(); latestKinds = Set.of(); }
}
