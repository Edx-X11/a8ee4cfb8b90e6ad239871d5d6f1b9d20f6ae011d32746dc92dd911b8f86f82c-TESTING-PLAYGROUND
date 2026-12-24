package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.123 bug hunt 6: campfires and signs stay in their own world (they followed you through portals by position). */
public class V01123BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineStorage.dimension = 0;
        MarshintineCampfires fires = new MarshintineCampfires();
        check(fires.add(10, 64, 10, 46), "a trout goes on a Highland campfire");
        MarshintineStorage.dimension = MarshintineMistyVeil.VEIL;
        List<int[]> out = new ArrayList<>();
        fires.tick(5f, pos -> false, out);
        check(out.isEmpty(), "walking into the Veil (same X/Z) no longer tips the Highland fire's food out there");
        check(fires.contents(10, 64, 10) == null, "the Veil has no fire at those coordinates");
        MarshintineStorage.dimension = 0;
        float[] f = fires.contents(10, 64, 10);
        check(f != null && (int) f[0] == 46, "back home, the trout is still on the fire");
        out.clear(); fires.tick(1f, pos -> false, out);
        check(!out.isEmpty(), "a fire that is gone in its own world still gives back its food, as before");

        MarshintineSigns signs = new MarshintineSigns();
        MarshintineStorage.dimension = 0;
        check(MarshintineSigns.key(5, 6, 7).equals("5,6,7"), "Highland signs keep their saved keys");
        signs.texts.put("5,6,7", "0|HIGHLAND SIGN\n\n\n");
        MarshintineStorage.dimension = MarshintineOldKeeps.HOLLOW;
        signs.beginEdit(5, 6, 7, 0);
        String hk = MarshintineSigns.key(5, 6, 7);
        check(signs.texts.containsKey("5,6,7") && !signs.texts.containsKey(hk), "in a current save a Highland sign is never handed to a Hollow sign at the same spot");
        MarshintineStorage.legacyKeys = true;
        signs.texts.put("8,6,7", "0|OLD HOLLOW SIGN\n\n\n");
        signs.beginEdit(8, 6, 7, 0);
        String hk2 = MarshintineSigns.key(8, 6, 7);
        check(signs.texts.containsKey(hk2) && !signs.texts.containsKey("8,6,7") && signs.texts.get(hk2).contains("OLD HOLLOW SIGN"), "an older save's sign is taken over by the world it's edited in");
        MarshintineStorage.legacyKeys = false;
        BetaMenuSystem m = new BetaMenuSystem(java.nio.file.Files.createTempDirectory("v01123"));
        m.chestIds.put("1,2,3", new int[27]); m.chestIds.get("1,2,3")[0] = 85;
        String ck = MarshintineStorage.adopt(m, MarshintineStorage.chestKey(1, 2, 3));
        check(!m.chestIds.containsKey(ck) && m.chestIds.get("1,2,3")[0] == 85, "in a current save a Highland chest is never handed to a Hollow chest at the same spot");
        String life = java.nio.file.Files.readString(java.nio.file.Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        check(life.contains("| 2;") && life.contains("MarshintineStorage.legacyKeys = w != null && (w.flags & 2) == 0;"), "saves mark per-world keys, and only older saves are treated as legacy");
        MarshintineStorage.dimension = 0;
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine/MarshintineSigns.java"));
        check(src.contains("if (blockAt != null && !isSign(blockAt.id(x, y, z))) continue;"), "sign text is only drawn where a sign block stands");
        System.out.println(fails == 0 ? "ALL " + n + " V01123 CHECKS PASSED" : fails + " OF " + n + " V01123 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
