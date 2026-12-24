package xyz.etworks.marshintine;

import java.util.*;

/**
 * Campfire cooking and warmth (v0.1.5). A Highland Campfire holds up to four raw foods at once and cooks each slowly
 * (30 seconds); cooked food pops off the fire. Standing within 5 blocks of a campfire keeps you warm in snowy biomes,
 * where the cold otherwise drains hunger faster at night and in snowfall.
 */
public final class MarshintineCampfires {
    public static final int SLOTS = 4;
    public static final float COOK_SECONDS = 30f, WARM_RADIUS = 5f, CHILL_EXHAUSTION_PER_S = 0.012f;

    /** Per campfire "x,y,z": {item, seconds} x 4. */
    private final Map<String, float[]> fires = new HashMap<>();
    { live = fires; }

    /** Cooked result of a raw food, or 0 when it does not cook on a campfire. */
    public static int cooked(int raw) {
        return switch (raw) {
            case 182 -> 188; case 183 -> 189; case 190 -> 191; case 46 -> 192; case 154 -> 193; case 219 -> 220; case 24 -> 28;
            default -> 0;
        };
    }

    public static String key(int x, int y, int z) { String k = MarshintineStorage.chestKey(x, y, z); adoptOld(k); return k; }   /* v0.1.123: each world's fires are its own */

    /** v0.1.123: an older save's fire outside the Highlands moves to its world's key when it's next used there. */
    static Map<String, float[]> live;
    static void adoptOld(String k) {
        Map<String, float[]> f = live;
        if (f == null || !MarshintineStorage.legacyKeys || MarshintineStorage.keyDimension(k) == 0 || f.containsKey(k)) return;
        float[] v = f.remove(MarshintineStorage.plainKey(k));
        if (v != null) f.put(k, v);
    }

    /** Puts one raw food on the fire; false when it cannot cook here or all four places are taken. */
    public boolean add(int x, int y, int z, int raw) {
        if (cooked(raw) == 0) return false;
        float[] f = fires.computeIfAbsent(key(x, y, z), k -> new float[SLOTS * 2]);
        for (int i = 0; i < SLOTS; i++) if (f[i * 2] == 0) { f[i * 2] = raw; f[i * 2 + 1] = 0; return true; }
        return false;
    }

    /** What sits on a fire: {item, progress 0..1} per place (item 0 = empty). */
    public float[] contents(int x, int y, int z) { return fires.get(key(x, y, z)); }

    /**
     * Cooks every fire; finished food is reported as {x, y, z, cookedId} to {@code out}. Fires that are no longer
     * campfires (checked with {@code stillFire}) drop their raw food instead.
     */
    public void tick(float dt, java.util.function.Predicate<int[]> stillFire, List<int[]> out) {
        for (Iterator<Map.Entry<String, float[]>> it = fires.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, float[]> e = it.next();
            if (MarshintineStorage.keyDimension(e.getKey()) != MarshintineStorage.dimension) continue;   /* v0.1.123: a fire in another world waits there, untouched (it used to tip its food out here, at the same coordinates) */
            String[] p = MarshintineStorage.plainKey(e.getKey()).split(",");
            int[] pos = {Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
            float[] f = e.getValue();
            boolean alive = stillFire.test(pos);
            boolean any = false;
            for (int i = 0; i < SLOTS; i++) {
                int id = (int) f[i * 2];
                if (id == 0) continue;
                if (!alive) { out.add(new int[]{pos[0], pos[1], pos[2], id}); f[i * 2] = 0; continue; }
                f[i * 2 + 1] += dt;
                if (f[i * 2 + 1] >= COOK_SECONDS) { out.add(new int[]{pos[0], pos[1], pos[2], cooked(id)}); f[i * 2] = 0; f[i * 2 + 1] = 0; }
                else any = true;
            }
            if (!any) it.remove();
        }
    }

    /** True when a cold-biome chill applies: snowy land at night or in snowfall. */
    public static boolean chilly(BiomeProvider.Biome b, boolean night, boolean snowing) {
        boolean cold = b == BiomeProvider.Biome.SNOWY_TUNDRA || b == BiomeProvider.Biome.SNOWY_SHORE || b == BiomeProvider.Biome.SNOWY_WOODLAND
                || b == BiomeProvider.Biome.SNOWY_CRAGS || b == BiomeProvider.Biome.FROZEN_RIVER;
        return cold && (night || snowing);
    }

    public void clear() { fires.clear(); }

    public Map<String, float[]> saveState() { Map<String, float[]> m = new HashMap<>(); for (Map.Entry<String, float[]> e : fires.entrySet()) m.put(e.getKey(), e.getValue().clone()); return m; }

    public void loadState(Map<String, float[]> m) {
        fires.clear();
        for (Map.Entry<String, float[]> e : m.entrySet()) if (e.getValue().length == SLOTS * 2) fires.put(e.getKey(), e.getValue().clone());
    }
}
