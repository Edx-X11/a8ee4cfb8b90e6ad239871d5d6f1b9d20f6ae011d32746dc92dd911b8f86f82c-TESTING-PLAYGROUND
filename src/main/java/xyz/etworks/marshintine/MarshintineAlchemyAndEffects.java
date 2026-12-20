package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineAlchemyAndEffects {

    public static class ActiveEffect {
        public final String id;
        public final String displayName;
        public final int amplifier; // 1 = normal, 2 = strong
        public float remainingSec;

        public ActiveEffect(String id, String displayName, int amplifier, float durationSec) {
            this.id = id;
            this.displayName = displayName;
            this.amplifier = amplifier;
            this.remainingSec = durationSec;
        }
    }

    public static final Map<String, ActiveEffect> ACTIVE = new ConcurrentHashMap<>();

    public static void reset() {
        ACTIVE.clear();
    }

    public static void apply(String id, String name, int amp, float durationSec) {
        ACTIVE.put(id, new ActiveEffect(id, name, amp, durationSec));
    }

    public static boolean has(String id) {
        ActiveEffect e = ACTIVE.get(id);
        return e != null && e.remainingSec > 0f;
    }

    public static int getAmp(String id) {
        ActiveEffect e = ACTIVE.get(id);
        return (e != null && e.remainingSec > 0f) ? e.amplifier : 0;
    }

    public static float getSpeedMultiplier() {
        int s = getAmp("SWIFTNESS");
        int v = getAmp("VIGOROUS");
        return 1.0f + (s * 0.22f) + (v * 0.12f);
    }

    public static float getJumpMultiplier() {
        int l = getAmp("LEAPING");
        return 1.0f + (l * 0.28f);
    }

    public static void tick(float dt) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Map.Entry<String, ActiveEffect>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            ActiveEffect e = it.next().getValue();
            e.remainingSec -= dt;
            if (e.remainingSec <= 0f) it.remove();
        }
    }

    public static String getActiveSummary() {
        if (ACTIVE.isEmpty()) return "None";
        StringBuilder sb = new StringBuilder();
        for (ActiveEffect e : ACTIVE.values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.displayName).append(" ").append(e.amplifier > 1 ? "II" : "I")
              .append(" (").append((int) Math.ceil(e.remainingSec)).append("s)");
        }
        return sb.toString();
    }
}