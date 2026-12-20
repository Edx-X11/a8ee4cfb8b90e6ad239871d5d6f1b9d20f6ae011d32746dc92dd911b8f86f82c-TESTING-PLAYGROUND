package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.9 alchemy: the Alchemy Cauldron (block 255, state 2), six potions, splash vials and the effects they give.
 *
 * <p>Brewing: right-click the cauldron with a Water Bucket (3 doses). It must stand on a campfire or magma. Add one
 * ingredient; after {@link #BREW_SECONDS} it is ready (the water turns the potion's colour) and each Glass Vial takes a
 * dose.
 * <pre>
 *   Glow Dust          -> Night Vision        3 min
 *   Jellyfish Biolume  -> Water Breathing     3 min
 *   Sugar              -> Swiftness           3 min (+30 % speed)
 *   Sweet Roseberries  -> Healing             at once (+8 health)
 *   Venom Gland        -> Poison Resistance   3 min (and cures poison)
 *   Skeer Shard        -> Frost Walker        2 min (water freezes under your feet for 8 s)
 * </pre>
 * A potion and a Sulfur Crystal craft a splash vial; thrown, it bursts on impact and gives its effect to everyone within 4 blocks.
 */
public final class MarshintineAlchemy {
    public static final float BREW_SECONDS = 10f, SPLASH_RADIUS = 4f;
    public static final int VIAL = 300, POTION0 = 301, SPLASH0 = 307, WATER_BUCKET = 77, EMPTY_BUCKET = 76;
    public static final String[] EFFECTS = {"night_vision", "water_breathing", "swiftness", "healing", "poison_resistance", "frost_walker"};
    public static final int[] INGREDIENT = {185, 298, 145, 102, 299, 273};
    public static final float[] DURATION = {180, 180, 180, 0, 180, 120};
    public static final float[][] COLOUR = {{0.25f, 0.35f, 0.95f}, {0.25f, 0.75f, 0.85f}, {0.75f, 0.85f, 0.95f}, {0.95f, 0.25f, 0.35f}, {0.45f, 0.75f, 0.30f}, {0.70f, 0.90f, 1.0f}};

    /** One cauldron's brew. */
    public static final class Brew { public int doses, effect = -1; public float time; public boolean ready() { return effect >= 0 && time >= BREW_SECONDS; } }

    public final Map<Long, Brew> cauldrons = new HashMap<>();
    /** Active effects on the player: effect index -> seconds left. */
    public final Map<Integer, Float> active = new LinkedHashMap<>();
    /** Thrown splash vials: {x, y, z, vx, vy, vz, effect}. */
    public final List<double[]> thrown = new ArrayList<>();
    /** Ice laid by Frost Walker: {x, y, z, seconds left}. */
    public final List<int[]> frosted = new ArrayList<>();
    public final List<float[]> frostTimers = new ArrayList<>();

    public static int effectOfIngredient(int item) { for (int i = 0; i < INGREDIENT.length; i++) if (INGREDIENT[i] == item) return i; return -1; }
    public static boolean isPotion(int id) { return id >= POTION0 && id < POTION0 + 6; }
    public static boolean isSplash(int id) { return id >= SPLASH0 && id < SPLASH0 + 6; }

    /**
     * Uses a held item on a cauldron. Returns {message, itemToGive (0 none), consumeHeld 0/1, giveBucket 0/1} or null.
     */
    public Object[] use(long key, int held, boolean heated) {
        Brew b = cauldrons.get(key);
        if (held == WATER_BUCKET) {
            Brew fresh = new Brew(); fresh.doses = 3; cauldrons.put(key, fresh);
            return new Object[]{"THE CAULDRON IS FULL OF WATER (3 DOSES)" + (heated ? "" : " - LIGHT A FIRE UNDER IT"), 0, 1, 1};
        }
        if (b == null || b.doses <= 0) return held == VIAL || effectOfIngredient(held) >= 0 ? new Object[]{"FILL THE CAULDRON WITH A WATER BUCKET FIRST", 0, 0, 0} : null;
        int e = effectOfIngredient(held);
        if (e >= 0) {
            if (!heated) return new Object[]{"THE WATER IS COLD - IT NEEDS A CAMPFIRE OR MAGMA UNDERNEATH", 0, 0, 0};
            if (b.effect >= 0) return new Object[]{"SOMETHING IS ALREADY BREWING", 0, 0, 0};
            b.effect = e; b.time = 0;
            return new Object[]{"YOU STIR IN THE " + MarshintineItemRegistry.get(held).displayName + "...", 0, 1, 0};
        }
        if (held == VIAL) {
            if (b.effect < 0) return new Object[]{"IT'S ONLY HOT WATER - ADD AN INGREDIENT", 0, 0, 0};
            if (!b.ready()) return new Object[]{"NOT READY YET (" + (int) Math.ceil(BREW_SECONDS - b.time) + " S)", 0, 0, 0};
            b.doses--;
            int potion = POTION0 + b.effect;
            if (b.doses <= 0) cauldrons.remove(key);
            return new Object[]{"YOU BOTTLE A " + MarshintineItemRegistry.get(potion).displayName, potion, 1, 0};
        }
        return null;
    }

    /** Cauldrons brew only while heated. */
    public void tickBrews(float dt, java.util.function.LongPredicate heated) {
        for (Map.Entry<Long, Brew> e : cauldrons.entrySet()) if (e.getValue().effect >= 0 && heated.test(e.getKey())) e.getValue().time += dt;
    }

    /** Applies a potion; returns health to add (healing) or 0. */
    public float apply(int effect) {
        if (effect == 3) return 8f;
        if (effect == 4) active.remove(-1);   // (poison is cleared by the game)
        active.merge(effect, DURATION[effect], Math::max);
        return 0f;
    }

    public boolean has(int effect) { return active.getOrDefault(effect, 0f) > 0; }

    public void tickEffects(float dt) {
        for (Iterator<Map.Entry<Integer, Float>> it = active.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Float> e = it.next();
            e.setValue(e.getValue() - dt);
            if (e.getValue() <= 0) it.remove();
        }
    }

    public void throwSplash(int effect, double x, double y, double z, double dx, double dy, double dz) {
        thrown.add(new double[]{x, y, z, dx * 14, dy * 14 + 3, dz * 14, effect});
    }

    /** Moves thrown vials; returns the ones that burst this tick as {x, y, z, effect}. */
    public List<double[]> tickThrown(InfiniteChunkWorld w, float dt) {
        List<double[]> burst = new ArrayList<>();
        for (Iterator<double[]> it = thrown.iterator(); it.hasNext(); ) {
            double[] t = it.next();
            t[4] -= 20 * dt; t[0] += t[3] * dt; t[1] += t[4] * dt; t[2] += t[5] * dt;
            if (MarshintineBlockProps.hasCollision(w.getBlockIfLoaded((int) Math.floor(t[0]), (int) Math.floor(t[1]), (int) Math.floor(t[2]))) || t[1] < InfiniteChunkWorld.MIN_Y) {
                it.remove(); burst.add(new double[]{t[0], t[1] + 0.3, t[2], t[6]});
            }
        }
        return burst;
    }

    /** Frost Walker: freezes still water (sources) around the feet into ice that melts back after 8 s. */
    public int frostStep(InfiniteChunkWorld w, double px, double py, double pz) {
        if (!has(5)) return 0;
        int n = 0, by = (int) Math.floor(py - 0.1) ;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (dx * dx + dz * dz > 5) continue;
            int x = (int) Math.floor(px) + dx, z = (int) Math.floor(pz) + dz;
            if ((w.getBlockIfLoaded(x, by, z) & 0xFF) != 6 || w.getFluidLevel(x, by, z) != 0 || (w.getBlockIfLoaded(x, by + 1, z) & 0xFF) != 0) continue;
            w.setBlock(x, by, z, 156);
            frosted.add(new int[]{x, by, z}); frostTimers.add(new float[]{8f});
            n++;
        }
        return n;
    }

    public void tickFrost(InfiniteChunkWorld w, float dt) {
        for (int i = frosted.size() - 1; i >= 0; i--) {
            float[] t = frostTimers.get(i); t[0] -= dt;
            if (t[0] > 0) continue;
            int[] p = frosted.remove(i); frostTimers.remove(i);
            if ((w.getBlockIfLoaded(p[0], p[1], p[2]) & 0xFF) == 156) w.setBlock(p[0], p[1], p[2], 6);
        }
    }

    public static float[] brewColour(Brew b) { return b == null || b.effect < 0 ? new float[]{0.25f, 0.45f, 0.85f} : COLOUR[b.effect]; }

    public static long key(int x, int y, int z) { return MarshintineMarshdust.pack(x, y, z); }
}
