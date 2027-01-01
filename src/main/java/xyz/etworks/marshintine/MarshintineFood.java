package xyz.etworks.marshintine;

/**
 * Food values: hunger points and saturation modifier per item id (v0.1.5). Built-ins come from the item registry and
 * the table below; {@code data/marshintine_items.rbis} overrides them with {@code food:} and {@code saturation:}.
 */
public final class MarshintineFood {
    private MarshintineFood() {}

    /** Ids up to 1023 (items above 255 since v0.1.6). */
    static final int N = MarshintineItemRegistry.DYNAMIC_FIRST;   /* v0.1.181: was 1024; built-in foods now go past it */
    static final int[] HUNGER = new int[N];
    static final float[] SAT = new float[N];
    static final int[] DEFAULT_HUNGER = new int[N];
    static final float[] DEFAULT_SAT = new float[N];

    /** {id, hunger, saturation x100} for items whose value differs from the registry's food number. */
    static final int[][] TABLE = {
            {24, 4, 30},   // highland apple
            {28, 6, 60},   // baked apple
            {46, 2, 10},   // raw loch trout
            {47, 8, 80},   // highland roast
            {102, 2, 10},  // wild (sweet) berries
            {145, 1, 5},   // sugar
            {147, 5, 60},  // barley bread
            {148, 7, 60},  // berry pie
            {149, 8, 60},  // roseberry stew
            {182, 2, 30},  // raw mutton
            {183, 3, 30},  // raw beef
            {187, 6, 60},  // highland porridge
            {188, 6, 80},  // roast mutton
            {189, 8, 80},  // roast beef
            {190, 2, 30},  // raw poultry
            {191, 6, 60},  // roast chicken / duck
            {192, 5, 60},  // cooked trout
            {193, 4, 50},  // fried egg
            {219, 3, 30},  // raw venison
            {274, 4, 10},  // cured flesh (v0.1.6, Drovi)
            {220, 8, 80},  // roast venison
            {MarshintineIndustry.BUTTER, 2, 20}, {MarshintineIndustry.BANNOCK, 6, 80},   /* v0.1.268 */
            {MarshintineIndustry.CROWDIE, 3, 50}, {MarshintineIndustry.CROWDIE_OATCAKES, 6, 90},   /* v0.1.269 */
    };

    static {
        for (int id = 1; id < N; id++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            if (d != null && d.foodRestore > 0f) { DEFAULT_HUNGER[id] = Math.round(d.foodRestore); DEFAULT_SAT[id] = 0.3f; }
        }
        for (int[] r : TABLE) { DEFAULT_HUNGER[r[0]] = r[1]; DEFAULT_SAT[r[0]] = r[2] / 100f; }
        for (int[] r : MarshintineSmokeworks.FOOD) { DEFAULT_HUNGER[r[0]] = r[1]; DEFAULT_SAT[r[0]] = r[2] / 100f; }   /* v0.1.177 smoked food */
        for (int[] r : MarshintineDrying.FOOD) { DEFAULT_HUNGER[r[0]] = r[1]; DEFAULT_SAT[r[0]] = r[2] / 100f; }   /* v0.1.182 jerky, dried fish, Monster Flesh */
        for (int[] r : MarshintineLarder.FOOD) { DEFAULT_HUNGER[r[0]] = r[1]; DEFAULT_SAT[r[0]] = r[2] / 100f; }
        for (int[] r : MarshintineCozy.FOOD) { DEFAULT_HUNGER[r[0]] = r[1]; DEFAULT_SAT[r[0]] = r[2] / 100f; }   /* v0.1.188 teas */   /* v0.1.185 the Larder's greens and dishes */
        for (int i = 0; i < MarshintineBottles.pickleCount(); i++) { int pk = MarshintineBottles.pickledAt(i); DEFAULT_HUNGER[pk] = MarshintineBottles.pickledHunger(i); DEFAULT_SAT[pk] = MarshintineBottles.pickledSaturation(i); }   /* v0.1.181 every food pickled */
        reset();
    }

    public static void reset() {
        System.arraycopy(DEFAULT_HUNGER, 0, HUNGER, 0, N);
        System.arraycopy(DEFAULT_SAT, 0, SAT, 0, N);
    }

    public static boolean isFood(int id) { return id > 0 && id < N && HUNGER[id] > 0; }
    public static int hunger(int id) { return id > 0 && id < N ? HUNGER[id] : 0; }
    public static float saturation(int id) { return id > 0 && id < N ? SAT[id] : 0f; }

    /** Applies one data entry ({@code food}, {@code saturation}). */
    public static void set(int id, Number food, Number sat) {
        if (id <= 0 || id >= N) return;
        if (food != null) HUNGER[id] = Math.max(0, Math.round(food.floatValue()));
        if (sat != null) SAT[id] = Math.max(0f, sat.floatValue());
    }
}
