package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Rose Kiln recipes and smelting (v0.1.5). Recipes come from {@code data/marshintine_recipes.rbis} (station
 * {@code :rose_kiln}), on top of built-in ones that keep the kiln working when the file is missing. A recipe has one
 * or two inputs with counts, an output with a count and a time in ticks (20 a second).
 *
 * <p>The kiln has four slots: {@link #IN_A}, {@link #FUEL}, {@link #OUT} and {@link #IN_B}. Fuel burns for the
 * item's {@code fuel} ticks; a recipe only starts when its whole input is in the input slots and the output slot can
 * take the result.</p>
 */
public final class MarshintineKiln {
    private MarshintineKiln() {}

    public static final int IN_A = 0, FUEL = 1, OUT = 2, IN_B = 3, SLOTS = 4;

    public static final class Recipe {
        public final String id;
        public final int inA, countA, inB, countB, out, outCount, ticks;
        public Recipe(String id, int inA, int countA, int inB, int countB, int out, int outCount, int ticks) {
            this.id = id; this.inA = inA; this.countA = countA; this.inB = inB; this.countB = countB;
            this.out = out; this.outCount = outCount; this.ticks = Math.max(1, ticks);
        }
        public float seconds() { return ticks / 20f; }
        @Override public String toString() { return id + " (" + inA + "x" + countA + (inB != 0 ? " + " + inB + "x" + countB : "") + " -> " + out + "x" + outCount + ")"; }
    }

    static final List<Recipe> BUILTIN = withPottery(List.of(
            new Recipe("marshintine:smooth_stone", 3, 1, 0, 0, 25, 1, 60),
            new Recipe("marshintine:clear_glass", 2, 1, 0, 0, 26, 1, 60),
            new Recipe("marshintine:charcoal", 4, 1, 0, 0, 27, 1, 60),
            new Recipe("marshintine:baked_apple", 24, 1, 0, 0, 28, 1, 60),
            new Recipe("marshintine:roast_mutton", 182, 1, 0, 0, 188, 1, 60),
            new Recipe("marshintine:roast_beef", 183, 1, 0, 0, 189, 1, 60),
            new Recipe("marshintine:roast_poultry", 190, 1, 0, 0, 191, 1, 60),
            new Recipe("marshintine:cook_trout", 46, 1, 0, 0, 192, 1, 60),
            new Recipe("marshintine:cook_salmon", 600, 1, 0, 0, 601, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_pike", 602, 1, 0, 0, 603, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_char", 604, 1, 0, 0, 605, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_kipper", 606, 1, 0, 0, 607, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_mackerel", 608, 1, 0, 0, 609, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_crab", 610, 1, 0, 0, 611, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_skyfin", 612, 1, 0, 0, 613, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_cloud_carp", 614, 1, 0, 0, 615, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_gloomfish", 616, 1, 0, 0, 617, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_eel", 618, 1, 0, 0, 619, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:cook_mistfish", 620, 1, 0, 0, 621, 1, 60),   /* v0.1.116 */
            new Recipe("marshintine:fry_egg", 154, 1, 0, 0, 193, 1, 40),
            new Recipe("marshintine:roast_venison", 219, 1, 0, 0, 220, 1, 60),
            new Recipe("marshintine:barley_bread", 155, 3, 0, 0, 147, 1, 80),
            new Recipe("marshintine:rose_glass", 57, 1, 0, 0, 194, 1, 60),
            new Recipe("marshintine:highland_bricks", 168, 1, 0, 0, 195, 1, 80),
            new Recipe("marshintine:sulfur_crystal", 96, 1, 0, 0, 196, 2, 60),
            new Recipe("marshintine:blank_runestone", 48, 1, 0, 0, 197, 1, 100),
            new Recipe("marshintine:diving_helm", 194, 3, 48, 2, 204, 1, 200),
            new Recipe("marshintine:beeswax", MarshintineBees.HONEYCOMB, 1, 0, 0, MarshintineBees.BEESWAX, 1, 80),   /* v0.1.150 */
            new Recipe("marshintine:charcoal_scots_pine", MarshintineWoods.PINE_LOG, 1, 0, 0, 27, 1, 60),   /* v0.1.178 */
            new Recipe("marshintine:charcoal_rowan", MarshintineWoods.ROWAN_LOG, 1, 0, 0, 27, 1, 60),
            new Recipe("marshintine:charcoal_alder", MarshintineWoods.ALDER_LOG, 1, 0, 0, 27, 1, 60),
            new Recipe("marshintine:iron_from_bloom", MarshintineSmokeworks.IRON_BLOOM, 1, 0, 0, MarshintineSmokeworks.COBALT, 1, 100),   /* v0.1.177 */
            new Recipe("marshintine:cobalt_from_ore", 83, 1, 0, 0, 85, 1, 100),   /* v0.1.223 fix: Deep Cobalt Ore had no kiln recipe */
            new Recipe("marshintine:rose_gold_from_crystal", 7, 1, 0, 0, 87, 1, 100),
            new Recipe("marshintine:cobalt_from_grit", MarshintineIndustry.COBALT_GRIT, 1, 0, 0, 85, 1, 60),   /* v0.1.223 Trip Hammer grit */
            new Recipe("marshintine:rose_gold_from_grit", MarshintineIndustry.ROSE_GRIT, 1, 0, 0, 87, 1, 60)));

    /** v0.1.180: every unfired pot, jug, urn and flower pot fires to terracotta. */
    static List<Recipe> withPottery(List<Recipe> base) { List<Recipe> l = new ArrayList<>(base); l.addAll(MarshintinePottery.kilnRecipes()); l.addAll(MarshintineBottles.kilnRecipes()); /* v0.1.181 */ return List.copyOf(l); }

    static volatile List<Recipe> recipes = BUILTIN;

    public static List<Recipe> recipes() { return recipes; }

    /** Rebuilds the recipe list from {@code game.recipe(...)} entries (station :rose_kiln, not planned). */
    public static void apply(Map<String, Map<String, Object>> entries, List<String> problems) {
        List<Recipe> list = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> e : entries.entrySet()) {
            Map<String, Object> r = e.getValue();
            if (!"rose_kiln".equals(String.valueOf(r.get("station")).replaceFirst("^:", ""))) continue;   /* v0.1.168: "rose_kiln" from a JSON pack too */
            if (Boolean.TRUE.equals(r.get("planned"))) continue;
            Recipe rec = parse(e.getKey(), r, problems);
            if (rec != null) list.add(rec);
        }
        // built-ins whose input no data recipe uses stay available
        for (Recipe b : BUILTIN) {
            boolean covered = false;
            for (Recipe d : list) if (d.inA == b.inA && d.inB == b.inB) covered = true;
            if (!covered) list.add(b);
        }
        recipes = List.copyOf(list);
    }

    public static void reset() { recipes = BUILTIN; }

    @SuppressWarnings("unchecked")
    static Recipe parse(String id, Map<String, Object> r, List<String> problems) {
        Object ins = r.get("inputs"), outO = r.get("output");
        if (!(ins instanceof List<?> inList) || inList.isEmpty() || inList.size() > 2 || !(outO instanceof Map<?, ?> outM)) {
            problems.add("kiln recipe " + id + ": needs 1 or 2 inputs and an output"); return null;
        }
        int[] ids = new int[2], counts = new int[2];
        for (int i = 0; i < inList.size(); i++) {
            if (!(inList.get(i) instanceof Map<?, ?> m)) { problems.add("kiln recipe " + id + ": input " + (i + 1) + " is not a table"); return null; }
            ids[i] = MarshintineRbisHost.idOf(m.get("item"));
            counts[i] = m.get("count") instanceof Number n ? Math.max(1, n.intValue()) : 1;
            if (ids[i] <= 0) { problems.add("kiln recipe " + id + ": unknown input " + m.get("item")); return null; }
        }
        int out = MarshintineRbisHost.idOf(outM.get("item"));
        if (out <= 0) { problems.add("kiln recipe " + id + ": unknown output " + outM.get("item")); return null; }
        int oc = outM.get("count") instanceof Number n ? Math.max(1, n.intValue()) : 1;
        int ticks = r.get("craft_time_ticks") instanceof Number n ? n.intValue() : 60;
        return new Recipe(id, ids[0], counts[0], ids[1], counts[1], out, oc, ticks);
    }

    /** Burn time of a fuel item in seconds (0 = not fuel). */
    public static float fuelSeconds(int id) {
        if (id <= 0) return 0f;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        // registry fuel is in classic furnace ticks (200 ticks = one item); one kiln item takes about 3 s
        if (d != null && d.fuelTicks > 0) return d.fuelTicks * 0.015f;
        if (MarshintineWoods.fuelSeconds(id) > 0f) return MarshintineWoods.fuelSeconds(id);   /* v0.1.178 the woods burn like timber */
        return switch (id) {
            case 4, 10 -> 4.5f; case 12 -> 1.5f; case 7, 27, 169 -> 24f;
            default -> 0f;
        };
    }

    /** True when both input slots, in any order, hold a recipe's full input. */
    static boolean matches(Recipe r, int[] ids, int[] counts) {
        if (r.inB == 0) {
            return (ids[IN_A] == r.inA && counts[IN_A] >= r.countA && (ids[IN_B] == 0 || counts[IN_B] == 0))
                    || (ids[IN_B] == r.inA && counts[IN_B] >= r.countA && (ids[IN_A] == 0 || counts[IN_A] == 0));
        }
        return (ids[IN_A] == r.inA && counts[IN_A] >= r.countA && ids[IN_B] == r.inB && counts[IN_B] >= r.countB)
                || (ids[IN_A] == r.inB && counts[IN_A] >= r.countB && ids[IN_B] == r.inA && counts[IN_B] >= r.countA);
    }

    /** The recipe the input slots hold, or null. */
    public static Recipe find(int[] ids, int[] counts) {
        for (Recipe r : recipes) if (matches(r, ids, counts)) return r;
        return null;
    }

    /** True when the output slot can take the recipe's result. */
    static boolean outputFits(Recipe r, int[] ids, int[] counts) {
        if (ids[OUT] == 0 || counts[OUT] == 0) return true;
        int max = MarshintineItemRegistry.get(r.out) != null ? MarshintineItemRegistry.get(r.out).maxStack : 64;
        return ids[OUT] == r.out && counts[OUT] + r.outCount <= max;
    }

    /** Burn and cook state; the slots live in the menu. */
    public static final class State {
        public float burnLeft, burnTotal, cook;
        public Recipe current;
    }

    /** Advances the kiln by dt seconds: lights fuel when needed, cooks, and moves finished items to the output. */
    public static void tick(State st, int[] ids, int[] counts, float dt) {
        Recipe r = find(ids, counts);
        boolean canCook = r != null && outputFits(r, ids, counts);
        if (st.current != r) { st.current = r; st.cook = 0f; }
        if (st.burnLeft > 0f) st.burnLeft = Math.max(0f, st.burnLeft - dt);
        if (canCook && st.burnLeft <= 0f) {
            float f = fuelSeconds(ids[FUEL]);
            if (f > 0f && counts[FUEL] > 0) {
                st.burnLeft = st.burnTotal = f;
                counts[FUEL]--;
                if (counts[FUEL] == 0) ids[FUEL] = 0;
            }
        }
        if (canCook && st.burnLeft > 0f) {
            st.cook += dt;
            if (st.cook >= r.seconds() - 1e-4f) {
                st.cook = 0f;
                take(r, ids, counts);
                if (ids[OUT] == 0 || counts[OUT] == 0) { ids[OUT] = r.out; counts[OUT] = r.outCount; }
                else counts[OUT] += r.outCount;
            }
        } else if (!canCook) st.cook = 0f;
        else st.cook = Math.max(0f, st.cook - dt * 2f);   // fuel ran out: progress cools back down
    }

    static void take(Recipe r, int[] ids, int[] counts) {
        for (int slot : new int[]{IN_A, IN_B}) {
            if (ids[slot] == r.inA && r.countA > 0) { counts[slot] -= r.countA; if (counts[slot] <= 0) { ids[slot] = 0; counts[slot] = 0; } }
            else if (r.inB != 0 && ids[slot] == r.inB) { counts[slot] -= r.countB; if (counts[slot] <= 0) { ids[slot] = 0; counts[slot] = 0; } }
        }
    }

    /** 0..1 cooking progress for the arrow. */
    public static float progress(State st) { return st.current == null ? 0f : Math.min(1f, st.cook / st.current.seconds()); }
    /** 0..1 fuel left for the flame. */
    public static float flame(State st) { return st.burnTotal <= 0f ? 0f : Math.min(1f, st.burnLeft / st.burnTotal); }
}
