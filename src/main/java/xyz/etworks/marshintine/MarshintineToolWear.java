package xyz.etworks.marshintine;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * v0.1.91 Worn Edges: tools wear out.
 *
 * <p>Every tool, weapon and shield with a durability in the item registry now loses a use when it does its work: one
 * for a block it breaks (two for a sword, none for a block with no hardness), one for a sword's blow and two for any
 * other tool swung at a creature. At its last use it breaks, with a crack, a puff of splinters and a line in chat.</p>
 *
 * <p>The wear lives in the slot's tag (the same per-slot int that books and fireworks already carry), so it follows the
 * tool through the cursor, chests, the backpack, drops on the ground and the save file without a new save version.
 * The low 14 bits of a tool's tag are the uses it has spent (0 is a new tool); the bits above are kept for its
 * enchantments (v0.1.92), so wear never disturbs them.</p>
 *
 * <p>Two of the same tool laid together in a crafting grid make one, with the uses left on both plus a twentieth of a
 * new one as a bonus for the smithing. Creative and spectator players never wear anything.</p>
 *
 * <p>A tool at its last use is not lost: it stays in the slot BROKEN, working no better than a bare hand, until it is
 * mended (two of a kind in a grid, or at an anvil with a repair shard from v0.1.92).</p>
 */
public final class MarshintineToolWear {
    private MarshintineToolWear() {}

    /** The player's menu, so wear can be spent from a slot; set by the game when the menu is made. */
    public static BetaMenuSystem menu;
    /** True while nothing wears (creative or spectator). */
    public static BooleanSupplier exempt = () -> false;
    /** Chat line when a tool breaks. */
    public static Consumer<String> say = s -> { };
    /** Sound and splinters when a tool breaks. */
    public static Runnable breakFx = () -> { };
    /** The low bits of a tag that hold wear; the rest belong to enchantments. */
    public static final int WEAR_BITS = 14, WEAR_MASK = (1 << WEAR_BITS) - 1;
    /** The wear part of a tag. */
    public static int wear(int tag) { return tag & WEAR_MASK; }
    /** The tag with its wear replaced and everything else kept. */
    public static int withWear(int tag, int wear) { return (tag & ~WEAR_MASK) | Math.max(0, Math.min(WEAR_MASK, wear)); }
    /** The repair bonus: a twentieth of a new tool. */
    public static final int REPAIR_BONUS_PARTS = 20;

    /** The uses a new one of this item has, or 0 when it never wears. */
    public static int max(int id) {
        id &= 0xFFFF;
        if (id == 0) return 0;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        if (d == null) return 0;
        if ("ARMOR".equals(d.toolClass) || d.maxStack != 1) return 0;   // armour sits in its own slots, which hold no tags
        return Math.max(0, Math.min(WEAR_MASK, d.durability));
    }

    /** Whether this item wears out. */
    public static boolean wears(int id) { return max(id) > 0; }

    /** Uses left on a tool worn by {@code tag}. */
    public static int left(int id, int tag) { return Math.max(0, max(id) - wear(tag)); }

    /** How much of the tool is left, 0..1 (1 for anything that never wears). */
    public static float fraction(int id, int tag) {
        int m = max(id);
        return m <= 0 ? 1f : Math.max(0f, Math.min(1f, (m - wear(tag)) / (float) m));
    }

    /** Whether the slot's wear bar should show: only once the tool has been used. */
    public static boolean showsBar(int id, int tag) { return wear(tag) > 0 && wears(id); }

    /** The bar's colour for what is left: green when new, through yellow, to red near the end. */
    public static float[] barColour(float f) { return new float[]{Math.min(1f, 2f * (1f - f)), Math.min(1f, 2f * f), 0.15f}; }

    /** How much of the slot's bar to fill: what is left, or all of it (in dark red) for a broken tool. */
    public static float barFill(int id, int tag) { return isBroken(id, tag) ? 1f : fraction(id, tag); }
    /** The bar's colour for this tool: green to red, or a dull dark red once broken. */
    public static float[] barColourFor(int id, int tag) { return isBroken(id, tag) ? new float[]{0.45f, 0.04f, 0.04f} : barColour(fraction(id, tag)); }

    /** Uses a block costs: none with no hardness, two with a sword, otherwise one. */
    public static int breakCost(int tool, int block) {
        if (!wears(tool)) return 0;
        if (MarshintineBlockData.hardness(block & 0xFF) == 0f) return 0;
        return isSword(tool) ? 2 : 1;
    }

    /** Uses a blow at a creature costs: one with a sword (or a shield's block), two with anything else. */
    public static int hitCost(int tool) { return !wears(tool) ? 0 : isSword(tool) ? 1 : 2; }

    static boolean isSword(int id) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id & 0xFFFF);
        return d != null && "SWORD".equals(d.toolClass);
    }

    /** Whether this tool is used up (kept, but no better than a hand). */
    public static boolean isBroken(int id, int tag) { return wears(id) && wear(tag) >= max(id); }

    /** Whether the tool in the inventory slot is broken. */
    public static boolean brokenAt(int slot) {
        BetaMenuSystem m = menu;
        return m != null && slot >= 0 && slot < m.invIds.length && m.invCounts[slot] > 0 && isBroken(m.invIds[slot], m.invTags[slot]);
    }

    /** What the slot's item counts as when used: the item, or 0 (a bare hand) when it is a broken tool. */
    public static int heldOrHand(int slot) {
        BetaMenuSystem m = menu;
        if (m == null || slot < 0 || slot >= m.invIds.length) return 0;
        return brokenAt(slot) ? 0 : m.invIds[slot];
    }

    /** Spends uses from the inventory slot; returns true on the use that broke it. The tool always stays in the slot. */
    public static boolean use(int slot, int amount) {
        BetaMenuSystem m = menu;
        if (m == null || amount <= 0 || slot < 0 || slot >= m.invIds.length || exempt.getAsBoolean()) return false;
        int id = m.invIds[slot] & 0xFFFF;
        if (m.invCounts[slot] <= 0 || !wears(id)) return false;
        amount = MarshintineCurses.brittle(m.invTags[slot], amount);   /* v0.1.152 the Curse of Brittleness */
        if (MarshintineAstral.wearless(id)) return false;   /* v0.1.97: astral tools never wear in the Sky */
        int ub = Math.max("UNBREAKING".equals(ToolAttributeSystem.slotEnchantName.get(slot)) ? ToolAttributeSystem.slotEnchantLevel.getOrDefault(slot, 0) : 0,
                MarshintineEnchants.level(m.invTags[slot], MarshintineEnchants.UNBREAKING));   // v0.1.92: Unbreaking on the item itself
        if (ub > 0) {
            int lvl = ub, kept = 0;
            for (int i = 0; i < amount; i++) if (Math.random() < lvl / (lvl + 1.0)) kept++;
            amount -= kept;
            if (amount <= 0) return false;
        }
        int had = wear(m.invTags[slot]), worn = had + amount, mx = max(id);
        if (had >= mx) return false;   // already broken: nothing more to lose
        if (worn < mx) { m.invTags[slot] = withWear(m.invTags[slot], worn); return false; }
        m.invTags[slot] = withWear(m.invTags[slot], mx);   // broken, but kept for mending
        String name = BetaMenuSystem.blockFullName(id);
        say.accept("YOUR " + (name == null ? "TOOL" : name.toUpperCase()) + " BROKE: MEND IT AT AN ANVIL WITH A REPAIR SHARD");
        breakFx.run();
        return true;
    }

    /** Wear for breaking {@code block} with the tool in {@code slot}. */
    public static boolean useBreak(int slot, int tool, int block) { return use(slot, breakCost(tool, block)); }

    /** Wear for a blow at a creature with the tool in {@code slot}. */
    public static boolean useHit(int slot, int tool) { return use(slot, hitCost(tool)); }

    /**
     * Two of the same worn tool, alone in a crafting grid, make one: {id, 1, wear}. Null for anything else, and for two
     * new tools (joining them would only lose one).
     */
    public static int[] repair(int[] grid, int[] tags) {
        int a = -1, b = -1;
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] == 0) continue;
            if (a < 0) a = i; else if (b < 0) b = i; else return null;
        }
        if (b < 0) return null;
        int id = grid[a] & 0xFFFF;
        if (id != (grid[b] & 0xFFFF) || !wears(id)) return null;
        int ta = BetaMenuSystem.tagAt(tags, a), tb = BetaMenuSystem.tagAt(tags, b);
        if (wear(ta) <= 0 && wear(tb) <= 0) return null;
        int m = max(id);
        int leftover = left(id, ta) + left(id, tb) + Math.max(1, m / REPAIR_BONUS_PARTS);
        return new int[]{id, 1, withWear(ta & ~WEAR_MASK, Math.max(0, m - leftover))};   // keeps the first tool's enchantments
    }

    /** The hover line: "NAME (left/max)". */
    public static String tip(String name, int id, int tag) { return isBroken(id, tag) ? name + " (BROKEN: MEND AT AN ANVIL)" : name + " (" + left(id, tag) + "/" + max(id) + ")"; }
}
