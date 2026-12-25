package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.127 Soundscapes II: The Hollow Breathes: four drone pieces for the Hollow and two Hollow discs. */
public class V01127HollowBreathesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        String[] ids = {"spore_drift", "the_barrens_breathe", "gloam", "between_void_and_light"};
        for (String id : ids) {
            MarshintineSoundtrack.Plan p = MarshintineSoundtrack.track(id);
            check(p != null && Arrays.asList(MarshintineSoundtrack.HOLLOW).contains(p) && Arrays.asList(p.tags()).contains("hollow"), id + " is a Hollow piece");
            long d = p == null ? 0 : MarshintineSoundtrack.compose(p).stream().filter(x -> x.inst() == MarshintineSoundtrack.Inst.DRONE).count();
            check(d > 10, (p == null ? id : p.title()) + " is built on the drone (" + d + ")");
        }
        Random rng = new Random(5); int fresh = 0, outside = 0;
        Set<String> hollow = MarshintineMusicDirector.moodTags("hollow");
        for (int i = 0; i < 300; i++) { var p = MarshintineMusicDirector.choose(hollow, null, rng); if (Arrays.asList(ids).contains(p.id())) fresh++; if (!Arrays.asList(p.tags()).contains("hollow")) outside++; }
        check(fresh > 30, "in the Hollow the new pieces come round (" + fresh + " of 300)");
        check(outside == 0, "nothing from the Highlands plays in the Hollow");
        boolean leak = false;
        for (int i = 0; i < 300; i++) if (Arrays.asList(ids).contains(MarshintineMusicDirector.choose(new HashSet<>(List.of("day", "moor")), null, rng).id())) leak = true;
        check(!leak, "and the Hollow's pieces never play in the Highlands");
        for (int i = 2; i < 4; i++) {
            int id = MarshintineMusic.FIRST_DEEP_DISC + i;
            check(MarshintineMusic.planDisc(id) == MarshintineSoundtrack.DEEP_DISCS[i] && MarshintineJukebox.metaFor(id) == 19 + i && MarshintineJukebox.discIn(19 + i) == id,
                    MarshintineItemRegistry.get(id).displayName + " plays " + MarshintineSoundtrack.DEEP_DISCS[i].title() + " in jukebox state " + (19 + i));
            boolean inLoot = false; for (var t : MarshintineLootEngine.TABLES.values()) for (var e : t.entries) if (e.itemId == id && t.id.contains("hollow") || e.itemId == id && t.id.contains("abyss")) inLoot = true;
            check(inLoot, "it is found in the Hollow");
        }
        float[][] s = MarshintineSoundtrack.render(MarshintineSoundtrack.track("the_barrens_breathe"));
        boolean nan = false; for (float v : s[0]) nan |= Float.isNaN(v);
        check(!nan && s[0].length > 120 * MarshintineSoundtrack.RATE, "The Barrens Breathe renders cleanly, over two minutes");
        check(MarshintineItemRegistry.LAST_EXTRA >= 632, "items reach 632");
        System.out.println(fails == 0 ? "ALL " + n + " V01127 CHECKS PASSED" : fails + " OF " + n + " V01127 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
