package xyz.etworks.marshintine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * v0.1.152 Leather and Curses: the curses, and dyed leather armour.
 *
 * <h2>Curses</h2>
 * Curses are enchantments ({@link MarshintineEnchants}, ids 34..38) that never come from the altar. They turn up on old
 * gear and books in chests, and an anvil carries a cursed book's curse onto an item like any other enchantment. They show
 * in red. Nothing takes them off.
 * <ul>
 *   <li><b>Curse of Binding</b> (armour): once worn it can't be taken off until you die (armour here never breaks).</li>
 *   <li><b>Curse of Vanishing</b> (anything enchantable): it's gone when you die (you keep the rest of your things).</li>
 *   <li><b>Curse of Brittleness</b> (tools and weapons): it wears twice as fast.</li>
 *   <li><b>Curse of the Bog</b> (armour): each cursed piece slows you by a tenth, as if wading through a peat bog.</li>
 *   <li><b>Curse of Hunger</b> (armour): while you wear it you grow hungry faster.</li>
 * </ul>
 *
 * <h2>Dyed leather</h2>
 * Leather armour takes the same dyes as the Dyeable Candle (all fifty), mixed the Minecraft way. Armour never wears in this
 * game, so the low 14 bits of its tag, which hold wear on tools, hold its colour instead: 5 bits red, 5 green, 4 blue
 * (16,384 shades), 0 for undyed. Enchanting keeps them, because it keeps the wear bits. A dyed piece washes back to plain
 * leather with Purified Water. Old chests hold leather armour in random colours.
 */
public final class MarshintineCurses {
    private MarshintineCurses() {}

    // ---- curses ------------------------------------------------------------------------------------------------------
    public static final int BINDING = 34, VANISHING = 35, BRITTLENESS = 36, BOG = 37, HUNGER = 38;
    public static final int FIRST = BINDING, LAST = HUNGER;
    public static boolean curse(int ench) { return ench >= FIRST && ench <= LAST; }

    /** Whether a tag carries a given curse. */
    public static boolean has(int tag, int curse) { return MarshintineEnchants.raw(tag, curse) > 0; }
    public static boolean anyCurse(int tag) { for (int k : MarshintineEnchants.of(tag).keySet()) if (curse(k)) return true; return false; }

    /** Armour slots whose binding was lifted by a death (until something else is put on there). */
    public static final boolean[] RELEASED = new boolean[4];

    /** Whether the piece in an armour slot may come off now. */
    public static boolean canRemove(int[] armourIds, int[] armourTags, int slot) {
        if (slot < 0 || slot >= 4 || armourIds[slot] == 0) return true;
        return RELEASED[slot] || !has(armourTags[slot], BINDING);
    }
    /** Something new went on in a slot: a binding there holds again. */
    public static void equipped(int slot) { if (slot >= 0 && slot < 4) RELEASED[slot] = false; }

    /** On death: bindings let go, and everything with the Curse of Vanishing is gone. Returns how many things vanished. */
    public static int died(BetaMenuSystem m) {
        java.util.Arrays.fill(RELEASED, true);
        int gone = 0;
        for (int i = 0; i < m.invIds.length; i++) if (m.invIds[i] != 0 && has(m.invTags[i], VANISHING)) { m.invIds[i] = 0; m.invCounts[i] = 0; m.invTags[i] = 0; gone++; }
        for (int a = 0; a < 4; a++) if (m.armorIds[a] != 0 && has(m.armorTags[a], VANISHING)) { m.armorIds[a] = 0; m.armorTags[a] = 0; gone++; }
        gone += vanish(m.backpackIds, m.backpackCounts, m.backpackTags) + vanish(m.packIds, m.packCounts, m.packTags);   /* maintenance 2027-01-01: the backpack and a worn pack too */
        return gone;
    }

    /** Empties every slot whose item carries the Curse of Vanishing; returns how many. */
    static int vanish(int[] ids, int[] counts, int[] tags) {
        int gone = 0;
        for (int i = 0; i < Math.min(ids.length, Math.min(counts.length, tags.length)); i++) if (ids[i] != 0 && has(tags[i], VANISHING)) { ids[i] = 0; counts[i] = 0; tags[i] = 0; gone++; }
        return gone;
    }

    /** How many worn pieces carry a curse. */
    public static int worn(int[] armourIds, int[] armourTags, int curse) {
        int n = 0; for (int a = 0; a < 4; a++) if (armourIds[a] != 0 && has(armourTags[a], curse)) n++; return n;
    }
    /** Walking speed under the Curse of the Bog: a tenth slower for each cursed piece. */
    public static double bogScale(int[] armourIds, int[] armourTags) { return 1.0 - 0.10 * worn(armourIds, armourTags, BOG); }
    /** Extra exhaustion a second under the Curse of Hunger (a quarter of a sprint's, per cursed piece). */
    public static float hungerPerSecond(int[] armourIds, int[] armourTags) { return 0.025f * worn(armourIds, armourTags, HUNGER); }
    /** Uses a cursed tool spends: twice as many under the Curse of Brittleness. */
    public static int brittle(int tag, int amount) { return has(tag, BRITTLENESS) ? amount * 2 : amount; }

    /** A curse that may go on this item, at random (or -1). */
    public static int pick(int item, Random rng) {
        int[] order = {BINDING, VANISHING, BRITTLENESS, BOG, HUNGER};
        int start = rng.nextInt(order.length);
        for (int i = 0; i < order.length; i++) { int c = order[(start + i) % order.length]; if (MarshintineEnchants.fits(c, item)) return c; }
        return -1;
    }

    /** Adds a curse to an item's tag (keeping its other enchantments and its wear or colour bits). */
    public static int withCurse(int item, int tag, int curse) {
        if (curse < 0) return tag;
        Map<Integer, Integer> m = new LinkedHashMap<>(MarshintineEnchants.of(tag));
        m.put(curse, 1);
        return MarshintineEnchants.withSet(tag, m);
    }

    /**
     * After a chest is filled (not the pristine treasure of temples, the tower crown or the Golem's hoard): leather armour
     * comes in random colours; one enchantable piece in six carries a curse; one enchanted book in eight carries a curse
     * beside its enchantments.
     */
    public static void dressLoot(int[] ids, int[] tags, Random rng, boolean pristine) {
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i] & 0xFFFF;
            if (id == 0) continue;
            if (isLeather(id) && rng.nextInt(4) != 0) tags[i] = withColour(tags[i], randomColour(rng));
            if (pristine) continue;
            if (id == MarshintineEnchants.BOOK && MarshintineEnchants.any(tags[i]) && rng.nextInt(8) == 0) {
                int c = new int[]{BINDING, VANISHING, BRITTLENESS, BOG, HUNGER}[rng.nextInt(5)];
                tags[i] = withCurse(id, tags[i], c);
            } else if (id != MarshintineEnchants.BOOK && MarshintineEnchants.enchantable(id) && rng.nextInt(6) == 0) {
                tags[i] = withCurse(id, tags[i], pick(id, rng));
            }
        }
    }

    // ---- dyed leather -----------------------------------------------------------------------------------------------
    public static final int LEATHER_FIRST = 258, LEATHER_LAST = 261, PURIFIED_WATER = 465;
    /** Plain leather's own colour (for the worn model). */
    public static final int PLAIN = MarshintineLeatherArt.PLAIN;   /* v0.1.153 one undyed brown everywhere */
    public static boolean isLeather(int id) { int i = id & 0xFFFF; return i >= LEATHER_FIRST && i <= LEATHER_LAST; }

    static final int COLOUR_MASK = MarshintineToolWear.WEAR_MASK;   // the low 14 bits
    public static boolean dyed(int tag) { return (tag & COLOUR_MASK) != 0; }
    /** 24-bit colour to the 14-bit code (never 0, which means undyed). */
    public static int encode(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        int c = ((r >> 3) << 9) | ((g >> 3) << 4) | (b >> 4);
        return c == 0 ? 1 : c;
    }
    /** The 14-bit code back to a colour (each channel from the middle of its step). */
    public static int decode(int code) {
        int r = ((code >> 9) & 31) * 255 / 31, g = ((code >> 4) & 31) * 255 / 31, b = (code & 15) * 255 / 15;
        return (r << 16) | (g << 8) | b;
    }
    public static int colourOf(int tag) { return dyed(tag) ? decode(tag & COLOUR_MASK) : PLAIN; }
    public static int withColour(int tag, int rgb) { return (tag & ~COLOUR_MASK) | encode(rgb); }
    public static int washed(int tag) { return tag & ~COLOUR_MASK; }

    /** A colour as old chests have them: one of the fifty dyes, or two of them mixed. */
    public static int randomColour(Random rng) {
        MarshintineDyes.Dye a = MarshintineDyes.ALL[rng.nextInt(MarshintineDyes.ALL.length)];
        if (rng.nextInt(3) != 0) return a.rgb();
        MarshintineDyes.Dye b = MarshintineDyes.ALL[rng.nextInt(MarshintineDyes.ALL.length)];
        return MarshintineLamps.rgbOfTag(MarshintineLamps.mix(0, new int[]{a.id(), b.id()}));
    }

    /**
     * Crafting with tags: a leather piece and one to eight dyes give the piece in the mixed colour (a dyed piece mixes its own
     * colour in, as in Minecraft); a dyed piece and Purified Water give it back plain. {id, 1, tag}, or null.
     */
    public static int[] dyeCraft(int[] grid, int[] tags) {
        if (grid == null) return null;
        int at = -1, water = 0; java.util.List<Integer> dyes = new java.util.ArrayList<>();
        for (int i = 0; i < grid.length; i++) {
            int v = grid[i] & 0xFFFF;
            if (v == 0) continue;
            if (isLeather(v)) { if (at >= 0) return null; at = i; }
            else if (v == PURIFIED_WATER) water++;
            else if (MarshintineLamps.dyeRgb(v) >= 0) dyes.add(v);
            else return null;
        }
        if (at < 0) return null;
        int tag = tags == null ? 0 : tags[at];
        if (water == 1 && dyes.isEmpty()) return dyed(tag) ? new int[]{grid[at] & 0xFFFF, 1, washed(tag)} : null;
        if (water != 0 || dyes.isEmpty() || dyes.size() > 8) return null;
        int start = dyed(tag) ? MarshintineLamps.DYED | decode(tag & COLOUR_MASK) : 0;
        int[] d = new int[dyes.size()]; for (int i = 0; i < d.length; i++) d[i] = dyes.get(i);
        int mixed = MarshintineLamps.rgbOfTag(MarshintineLamps.mix(start, d));
        return new int[]{grid[at] & 0xFFFF, 1, withColour(tag, mixed)};
    }

    /** The tooltip note for leather armour: its colour. */
    public static String note(int id, int tag) {
        if (!isLeather(id)) return "";
        return dyed(tag) ? " - DYED " + MarshintineLamps.hexLabel(colourOf(tag)) : " - PLAIN LEATHER: CRAFT WITH DYES TO COLOUR IT";
    }

    /** Paints a dyed leather piece's colour over its picture in a slot, keeping the picture's shape (and some of its shading). */
    public static void swatch(BetaMenuSystem menu, int x, int y, int sz, int id, int tag) {
        if (!isLeather(id) || !dyed(tag)) return;
        MarshintineLeatherArt.drawIcon(x, y, sz, id, colourOf(tag));   // the dyed picture: the grey base in its colour, the laces and buckles over it
    }
}
