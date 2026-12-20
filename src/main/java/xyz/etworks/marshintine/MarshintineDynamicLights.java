package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.21: moving light for the terrain shader. Up to {@link #SLOTS} point lights reach the shader each frame:
 * campfires (as before), dropped light-giving items (a torch thrown on the ground lights the floor), Sky Wisps and the
 * Lost Miners' belt lanterns. The nearest ones to the player win. Each slot is {x, y, z, w} where the whole part of w is
 * the radius in blocks and the fraction is the strength (0..0.99), so the shader array stays vec4[8].
 */
public final class MarshintineDynamicLights {
    private MarshintineDynamicLights() { }
    public static final int SLOTS = 8;

    /** A light: position, radius (blocks) and strength (0..1). */
    public record Light(double x, double y, double z, int radius, float strength) { }

    /** Encodes radius and strength in one float (see the class notes). */
    public static float pack(int radius, float strength) { return Math.max(1, Math.min(15, radius)) + Math.max(0f, Math.min(0.99f, strength)); }
    public static int radiusOf(float w) { return (int) Math.floor(w); }
    public static float strengthOf(float w) { return w - (float) Math.floor(w); }

    /** The light a dropped item gives: {radius, strength x100}, or null when it gives none. */
    public static int[] itemLight(int id) {
        if (id <= 0 || id > 255) return null;
        int lvl = MarshintineBlockData.lightLevel(id);
        if (lvl <= 0) return null;
        return new int[]{Math.max(3, Math.round(lvl * 0.6f)), Math.round(Math.min(99, lvl * 6.2f))};
    }

    /** Fills {@code out} (8 x vec4) with the lights nearest to (px, py, pz) within 48 blocks; the rest are zero. */
    public static int pick(List<Light> candidates, double px, double py, double pz, float[] out) {
        Arrays.fill(out, 0f);
        List<Light> near = new ArrayList<>();
        for (Light l : candidates) if (l.strength() > 0.01f && Math.abs(l.x() - px) < 48 && Math.abs(l.z() - pz) < 48 && Math.abs(l.y() - py) < 48) near.add(l);
        near.sort(Comparator.comparingDouble(l -> (l.x() - px) * (l.x() - px) + (l.y() - py) * (l.y() - py) + (l.z() - pz) * (l.z() - pz)));
        int n = Math.min(SLOTS, near.size());
        for (int i = 0; i < n; i++) {
            Light l = near.get(i);
            out[i * 4] = (float) l.x(); out[i * 4 + 1] = (float) l.y(); out[i * 4 + 2] = (float) l.z(); out[i * 4 + 3] = pack(l.radius(), l.strength());
        }
        return n;
    }

    /** The same falloff the shader uses: light at distance d from a light. */
    public static float at(Light l, double d) {
        double f = Math.max(0, Math.min(1, 1 - d / Math.max(1, l.radius())));
        return (float) (f * f * (3 - 2 * f) * l.strength());
    }
}
