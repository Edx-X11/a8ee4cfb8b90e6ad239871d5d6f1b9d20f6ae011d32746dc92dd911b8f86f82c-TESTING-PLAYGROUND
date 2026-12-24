package xyz.etworks.marshintine;

import java.util.*;

/**
 * v0.1.92: experience. Ores, creatures and the kiln give it out as little green-gold motes that drift to you; it adds
 * up into levels, which the rune altar and the anvil spend. Any you gather while holding or wearing a Mending item
 * goes into mending it first.
 *
 * <p>Each level takes a little longer than the last ({@link #toNext}). Dying costs half your levels, not all of them.</p>
 */
public final class MarshintineExperience {
    private MarshintineExperience() {}

    public static int level = 0, points = 0;
    /** Total ever gathered (shown in the stats screen). */
    public static long gathered = 0;

    /** Points from one level to the next. */
    public static int toNext(int lvl) { return 12 + 4 * Math.max(0, lvl); }

    /** How far through this level, 0..1 (the bar). */
    public static float progress() { return Math.max(0f, Math.min(1f, points / (float) toNext(level))); }

    /** Adds points (after mending has taken its share) and rolls them into levels. Returns levels gained. */
    public static int add(int amount) {
        if (amount <= 0) return 0;
        gathered += amount;
        points += amount;
        int up = 0;
        while (points >= toNext(level)) { points -= toNext(level); level++; up++; }
        return up;
    }

    /** Spends whole levels; false (and nothing spent) when there aren't enough. */
    public static boolean spend(int levels) {
        if (levels <= 0) return true;
        if (level < levels) return false;
        level -= levels; points = Math.min(points, toNext(level) - 1);
        return true;
    }

    /** On death: half the levels stay, the points toward the next go. */
    public static void died() { level = level / 2; points = 0; }

    public static void reset() { level = 0; points = 0; gathered = 0; ORBS.clear(); }

    public static int[] save() { return new int[]{level, points}; }
    public static void load(int[] d) { level = 0; points = 0; if (d != null && d.length >= 2) { level = Math.max(0, Math.min(10000, d[0])); points = Math.max(0, Math.min(toNext(level) - 1, d[1])); } }

    /**
     * Mending: experience goes into mending worn Mending tools in the hotbar first (the held one before the rest), two
     * uses for each point. Returns the points left over for levels.
     */
    public static int mend(BetaMenuSystem m, int selected, int amount) {
        if (m == null || amount <= 0) return amount;
        for (int k = -1; k < 9 && amount > 0; k++) {
            int s = k < 0 ? selected : k;
            if (k >= 0 && s == selected) continue;
            if (s < 0 || s >= 9 || m.invCounts[s] <= 0) continue;
            int tag = m.invTags[s];
            if (MarshintineEnchants.level(tag, MarshintineEnchants.MENDING) <= 0 || !MarshintineToolWear.wears(m.invIds[s])) continue;
            int worn = MarshintineToolWear.wear(tag);
            if (worn <= 0) continue;
            int fix = Math.min(worn, amount * 2);
            m.invTags[s] = MarshintineToolWear.withWear(tag, worn - fix);
            amount -= (fix + 1) / 2;
        }
        return Math.max(0, amount);
    }

    // ------------------------------------------------------------------ what gives how much

    /** Experience from breaking a block id (ores and crystals only). */
    public static int forBlock(int id, int meta, boolean ore) {
        id &= 0xFF;
        if ((id == MarshintineStates114.STONE_HOST) && meta == MarshintineAbyss.S_ABYSSITE_ORE) return 7;
        if (!ore) return 0;
        float h = MarshintineBlockData.hardness(id);
        return Math.max(1, Math.min(6, Math.round(h)));
    }

    /** Experience from a creature: bosses and guardians most, hostiles some, the gentle ones a little. */
    public static int forMob(int kind, boolean baby) {
        if (baby) return 0;
        if (MarshintineBosses.isBoss(kind) || kind == MarshintineVoidRifts.WARDEN || kind == MarshintineRootmother.MOTHER || kind == MarshintineBattleTowers.GOLEM
                || kind == MarshintineOldKeeps.WARDEN || kind == MarshintineHollowCathedral.WRAITH || kind == MarshintineCapital.REGENT) return 120;
        if (MarshintineHostiles.isHostile(kind)) return 5;
        return 2;
    }

    // ------------------------------------------------------------------ the motes

    /** A mote on its way: {x, y, z, value, age}. */
    public static final List<double[]> ORBS = new ArrayList<>();

    /** Scatters motes worth {@code amount} around a point (split into a few). */
    public static void drop(double x, double y, double z, int amount, Random rng) {
        amount = MarshintineBaubles.xp(amount);   /* v0.1.112 the Seeker's Amulet */
        while (amount > 0) {
            int v = amount >= 20 ? 10 : amount >= 6 ? 3 : 1;
            amount -= v;
            ORBS.add(new double[]{x + (rng.nextDouble() - 0.5) * 0.8, y + 0.3 + rng.nextDouble() * 0.4, z + (rng.nextDouble() - 0.5) * 0.8, v, 0});
            if (ORBS.size() > 400) ORBS.remove(0);
        }
    }

    /** Moves the motes toward the player; returns what reached them this tick. Motes last five minutes. */
    public static int tick(float dt, double px, double py, double pz) {
        int got = 0;
        for (Iterator<double[]> it = ORBS.iterator(); it.hasNext(); ) {
            double[] o = it.next();
            o[4] += dt;
            double dx = px - o[0], dy = py + 0.8 - o[1], dz = pz - o[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (o[4] > 0.4 && d < 0.9) { got += (int) o[3]; it.remove(); continue; }
            if (o[4] > 300) { it.remove(); continue; }
            if (o[4] > 0.4 && d < 7) { double s = Math.min(d, dt * (3 + (7 - d) * 1.5)); o[0] += dx / d * s; o[1] += dy / d * s; o[2] += dz / d * s; }
        }
        return got;
    }
}
