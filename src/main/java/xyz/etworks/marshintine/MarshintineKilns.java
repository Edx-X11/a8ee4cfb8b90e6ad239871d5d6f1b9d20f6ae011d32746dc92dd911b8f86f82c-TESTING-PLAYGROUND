package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.1.164 kilns that each keep their own fire. Before, every Rose Kiln in a realm shared one set of slots, and it only
 * cooked while the screen was open. Now each kiln (keyed by its place, like containers) keeps its own inputs, fuel,
 * output and fire, and goes on cooking while you are away, as long as its land is loaded. A kiln that is burning shows
 * it: state bit {@link #LIT} is set, so its mouth glows, it lights the room and it breathes flame and smoke.
 * The block's state is its facing in bits 0..1 (the way its mouth looks) and the lit bit. Saved in kilns.txt.
 */
public final class MarshintineKilns {
    private MarshintineKilns() { }

    public static final int KILN = 8, LIT = 4;

    /** One kiln's slots and fire. */
    public static final class Box {
        public final int[] ids = new int[MarshintineKiln.SLOTS], counts = new int[MarshintineKiln.SLOTS];
        public final MarshintineKiln.State st = new MarshintineKiln.State();
        boolean empty() { for (int c : counts) if (c > 0) return false; return st.burnLeft <= 0f; }
    }

    static final Map<String, Box> BOXES = new LinkedHashMap<>();
    /** The kiln whose screen is open (its slots live in the menu meanwhile), or null. */
    static String openKey;
    static Path file;

    public static Box box(String key) { return BOXES.computeIfAbsent(key, k -> new Box()); }
    public static Box peek(String key) { return BOXES.get(key); }

    public static boolean isKiln(int id) { return (id & 0xFF) == KILN; }
    public static int facing(int meta) { return meta & 3; }
    public static boolean lit(int meta) { return (meta & LIT) != 0; }
    /** The state a kiln is placed in: its mouth turned to the player who places it. */
    public static int placeMeta(double yaw) { return (MarshintineBlockStates.facingFromYaw(yaw) + 2) & 3; }

    // ------------------------------------------------------------------ the screen

    /** Opens a kiln: its slots and fire go into the menu while the screen is up. */
    public static void open(BetaMenuSystem menu, String key) {
        closeScreen(menu);
        Box b = box(key);
        System.arraycopy(b.ids, 0, menu.kilnSlots, 0, MarshintineKiln.SLOTS);
        System.arraycopy(b.counts, 0, menu.kilnCounts, 0, MarshintineKiln.SLOTS);
        copy(b.st, menu.kilnState);
        openKey = key;
    }

    /** Puts the open kiln's slots and fire back into its box (the screen was closed, or the realm is saving). */
    public static void closeScreen(BetaMenuSystem menu) {
        if (openKey == null) return;
        Box b = box(openKey);
        System.arraycopy(menu.kilnSlots, 0, b.ids, 0, MarshintineKiln.SLOTS);
        System.arraycopy(menu.kilnCounts, 0, b.counts, 0, MarshintineKiln.SLOTS);
        copy(menu.kilnState, b.st);
        java.util.Arrays.fill(menu.kilnSlots, 0); java.util.Arrays.fill(menu.kilnCounts, 0);
        menu.kilnState.burnLeft = menu.kilnState.burnTotal = menu.kilnState.cook = 0f; menu.kilnState.current = null;
        openKey = null;
    }

    static void copy(MarshintineKiln.State a, MarshintineKiln.State b) { b.burnLeft = a.burnLeft; b.burnTotal = a.burnTotal; b.cook = a.cook; b.current = a.current; }

    // ------------------------------------------------------------------ every frame

    /** The view a tick needs: the world for a kiln's block, and where to put a state change. */
    public interface World { int id(int x, int y, int z); int meta(int x, int y, int z); boolean loaded(int x, int z); void setMeta(int x, int y, int z, int meta); }

    /**
     * Cooks in every kiln of this world whose land is loaded; the open one cooks in the menu. Sets each kiln's lit bit
     * when its fire catches or dies. Kilns that are gone are forgotten.
     */
    /** v0.1.230 the world the bellows stand in (set by the game; null in tests and on the menu screen). */
    public static InfiniteChunkWorld industryWorld;
    public static void tick(BetaMenuSystem menu, World w, float dt) {
        if (openKey != null && menu.screen != BetaMenuSystem.Screen.KILN_UI) closeScreen(menu);
        for (Iterator<Map.Entry<String, Box>> it = BOXES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Box> e = it.next();
            String k = e.getKey();
            if (MarshintineStorage.keyDimension(k) != MarshintineStorage.dimension) continue;
            int[] p = MarshintineMasonry.pos(k);
            if (p == null || !w.loaded(p[0], p[2])) continue;
            if (!isKiln(w.id(p[0], p[1], p[2]))) { if (!k.equals(openKey)) it.remove(); continue; }
            Box b = e.getValue();
            boolean burning;
            float kdt = dt * MarshintineIndustry.kilnBoost(industryWorld, p[0], p[1], p[2]);   /* v0.1.230 bellows beside it blow it hotter */
            if (k.equals(openKey)) { MarshintineKiln.tick(menu.kilnState, menu.kilnSlots, menu.kilnCounts, kdt); burning = menu.kilnState.burnLeft > 0f; }
            else { MarshintineKiln.tick(b.st, b.ids, b.counts, kdt); burning = b.st.burnLeft > 0f; }
            int m = w.meta(p[0], p[1], p[2]);
            if (burning != lit(m)) w.setMeta(p[0], p[1], p[2], burning ? m | LIT : m & ~LIT);
        }
    }

    /** True when the kiln at a place is burning (for the screen's title and the flames). */
    public static boolean burning(String key) {
        if (key.equals(openKey)) return false;
        Box b = BOXES.get(key); return b != null && b.st.burnLeft > 0f;
    }

    /** Flame and smoke from the mouths and chimneys of burning kilns near the player. */
    public static void breathe(World w, double px, double py, double pz, float dt, long seed) {
        for (Map.Entry<String, Box> e : BOXES.entrySet()) {
            if (MarshintineStorage.keyDimension(e.getKey()) != MarshintineStorage.dimension) continue;
            int[] p = MarshintineMasonry.pos(e.getKey());
            if (p == null) continue;
            double dx = p[0] + 0.5 - px, dy = p[1] + 0.5 - py, dz = p[2] + 0.5 - pz;
            if (dx * dx + dy * dy + dz * dz > 40 * 40 || !w.loaded(p[0], p[2])) continue;
            int m = w.meta(p[0], p[1], p[2]);
            if (!isKiln(w.id(p[0], p[1], p[2])) || !lit(m)) continue;
            double[] mouth = mouth(facing(m));
            double r = rnd(seed++);
            if (r < dt * 6) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.FLAME.ordinal(), p[0] + mouth[0] + (rnd(seed++) - 0.5) * 0.3, p[1] + 0.32, p[2] + mouth[1] + (rnd(seed++) - 0.5) * 0.3, 0, 0.05, 0, 0xFFA048, 0.5f, 0.45f);
            if (rnd(seed++) < dt * 2.5) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SMOKE.ordinal(), p[0] + 0.5 + chimney(facing(m))[0], p[1] + 1.05, p[2] + 0.5 + chimney(facing(m))[1], 0, 0.5, 0, 0x7A7672, 0.6f, 2.2f);
        }
    }
    static double rnd(long s) { s = s * 6364136223846793005L + 1442695040888963407L; s ^= s >>> 33; return (s >>> 11) * 0x1.0p-53; }
    /** Where a kiln's mouth is (block-local x, z) for its facing (0 N, 1 E, 2 S, 3 W). */
    static double[] mouth(int f) {
        return switch (f & 3) { case 0 -> new double[]{0.5, 0.06}; case 1 -> new double[]{0.94, 0.5}; case 2 -> new double[]{0.5, 0.94}; default -> new double[]{0.06, 0.5}; };
    }
    /** The chimney sits towards the back. */
    static double[] chimney(int f) {
        return switch (f & 3) { case 0 -> new double[]{0, 0.12}; case 1 -> new double[]{-0.12, 0}; case 2 -> new double[]{0, -0.12}; default -> new double[]{0.12, 0}; };
    }

    /** What a broken kiln spills: {id, count} pairs (its box is forgotten). */
    public static List<int[]> broken(BetaMenuSystem menu, String key) {
        if (key.equals(openKey)) closeScreen(menu);
        Box b = BOXES.remove(key);
        List<int[]> out = new ArrayList<>();
        if (b != null) for (int i = 0; i < MarshintineKiln.SLOTS; i++) if (b.ids[i] != 0 && b.counts[i] > 0) out.add(new int[]{b.ids[i], b.counts[i]});
        return out;
    }

    // ------------------------------------------------------------------ the realm's kilns

    public static void open(Path realmFolder) {
        BOXES.clear(); openKey = null;
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("kilns.txt");   /* v0.1.174 */
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 1 + 2 * MarshintineKiln.SLOTS + 3) continue;
                try {
                    Box b = new Box();
                    for (int i = 0; i < MarshintineKiln.SLOTS; i++) { b.ids[i] = Integer.parseInt(p[1 + i]); b.counts[i] = Math.max(0, Integer.parseInt(p[1 + MarshintineKiln.SLOTS + i])); if (b.counts[i] == 0) b.ids[i] = 0; }
                    int o = 1 + 2 * MarshintineKiln.SLOTS;
                    b.st.burnLeft = Math.max(0f, Float.parseFloat(p[o])); b.st.burnTotal = Math.max(0f, Float.parseFloat(p[o + 1])); b.st.cook = Math.max(0f, Float.parseFloat(p[o + 2]));
                    BOXES.put(p[0], b);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[KILNS] " + e); }
    }

    public static void save(BetaMenuSystem menu) {
        if (file == null) return;
        if (openKey != null && menu != null) {   // the open kiln's slots are in the menu: write them without closing it
            Box b = box(openKey);
            System.arraycopy(menu.kilnSlots, 0, b.ids, 0, MarshintineKiln.SLOTS); System.arraycopy(menu.kilnCounts, 0, b.counts, 0, MarshintineKiln.SLOTS); copy(menu.kilnState, b.st);
        }
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Box> e : BOXES.entrySet()) {
            Box b = e.getValue();
            if (b.empty()) continue;
            StringBuilder s = new StringBuilder(e.getKey());
            for (int v : b.ids) s.append(' ').append(v);
            for (int v : b.counts) s.append(' ').append(v);
            s.append(' ').append(b.st.burnLeft).append(' ').append(b.st.burnTotal).append(' ').append(b.st.cook);
            lines.add(s.toString());
        }
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[KILNS] " + ex); }
    }
}
