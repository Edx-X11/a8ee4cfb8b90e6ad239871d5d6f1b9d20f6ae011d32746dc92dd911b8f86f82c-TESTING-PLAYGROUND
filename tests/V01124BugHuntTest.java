package xyz.etworks.marshintine;

/** v0.1.124 bug hunt 7: item frames, weapon racks and armour stands keep to their own world. */
public class V01124BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineDisplay d = new MarshintineDisplay();
        MarshintineStorage.dimension = 0; MarshintineStorage.legacyKeys = false;
        String hk = MarshintineDisplay.key('f', 3, 70, 3);
        check(hk.equals("f:3,70,3"), "Highland frames keep their saved keys");
        d.put(hk, new int[]{85, 1, 0});
        MarshintineStorage.dimension = MarshintineMistyVeil.VEIL;
        String vk = MarshintineDisplay.key('f', 3, 70, 3);
        check(!vk.equals(hk) && d.data.get(vk) == null && d.data.get(hk)[0] == 85, "a Veil frame at the same spot (portals share X and Z) is empty, not the Highland frame's item");
        check(MarshintineDisplay.keyWorld(vk) == MarshintineMistyVeil.VEIL && MarshintineDisplay.bare(vk).equals(hk), "a Veil display key names its world");
        MarshintineStorage.legacyKeys = true;
        d.put("r:9,70,9", new int[]{266, 0});
        String rk = MarshintineDisplay.key('r', 9, 70, 9);
        check(d.data.containsKey(rk) && !d.data.containsKey("r:9,70,9"), "an older save's rack in the Veil is taken over there");
        MarshintineStorage.legacyKeys = false; MarshintineStorage.dimension = 0;
        System.out.println(fails == 0 ? "ALL " + n + " V01124 CHECKS PASSED" : fails + " OF " + n + " V01124 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
