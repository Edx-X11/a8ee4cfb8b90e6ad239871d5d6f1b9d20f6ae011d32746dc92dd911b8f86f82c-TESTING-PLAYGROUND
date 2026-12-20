package xyz.etworks.marshintine;

/**
 * Carried gear (v0.1.5): runestones, the Reed Snorkel and the Rose-Glass Diving Helm work while they are anywhere in
 * the 36 inventory slots, like the Rose Charm. Pure logic, refreshed once a frame from the inventory.
 *
 * <ul>
 *   <li>Loch Lung: swimming 1.55x faster, air lasts twice as long.</li>
 *   <li>Crag Climber: pickaxe blocks break 1.6x faster.</li>
 *   <li>Shepherd's Charm: one extra wool per shearing; breeding gives twins.</li>
 *   <li>Feather Fall: falls hurt 3 HP less and start hurting 3 blocks later.</li>
 *   <li>Reed Snorkel: no air is lost while the head is within one block of the surface.</li>
 *   <li>Diving Helm: air lasts three times as long (stacks with Loch Lung) and the water looks clearer.</li>
 * </ul>
 */
public final class MarshintineGear {
    public boolean lochLung, cragClimber, shepherd, featherFall, snorkel, helm;

    public void refresh(int[] ids, int[] counts) {
        lochLung = cragClimber = shepherd = featherFall = snorkel = helm = false;
        for (int i = 0; i < ids.length && i < 36; i++) {
            if (counts[i] <= 0) continue;
            switch (ids[i]) {
                case 198 -> lochLung = true;
                case 199 -> cragClimber = true;
                case 200 -> shepherd = true;
                case 201 -> featherFall = true;
                case 203 -> snorkel = true;
                case 204 -> helm = true;
                default -> { }
            }
        }
    }

    /** Horizontal swim speed as a fraction of walking speed. */
    public double swimFactor() { return MarshintineSurvival.SWIM_SPEED_FACTOR * (lochLung ? 1.55 : 1.0); }

    /** Seconds per air unit lost underwater (20 units = a full meter). */
    public float airInterval() { return 0.75f * (lochLung ? 2f : 1f) * (helm ? 3f : 1f); }

    /** True when the snorkel keeps the player breathing: head under, but the block above the head is not water. */
    public boolean snorkelBreathes(boolean headWet, boolean aboveHeadWet) { return snorkel && headWet && !aboveHeadWet; }

    public float miningMultiplier(int toolClass) { return cragClimber && toolClass == 1 ? 1.6f : 1f; }

    public int extraWool() { return shepherd ? 1 : 0; }

    public int youngPerBreeding() { return shepherd ? 2 : 1; }

    /** Fall damage after Feather Fall: drop distance in blocks to damage. */
    public int fallDamage(double drop) {
        double safe = featherFall ? 6.6 : 3.6;
        if (drop <= safe) return 0;
        int dmg = (int) Math.floor(drop - 3.0);
        return Math.max(0, featherFall ? dmg - 3 : dmg);
    }

    /** Underwater tint alpha: the helm clears the water. */
    public float underwaterTint() { return helm ? 0.14f : 0.36f; }
}
