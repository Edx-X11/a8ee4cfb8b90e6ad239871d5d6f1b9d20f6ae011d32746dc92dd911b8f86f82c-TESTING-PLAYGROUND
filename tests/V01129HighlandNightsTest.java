package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.129 Soundscapes IV: Highland Nights: three pieces for the Highlands after dark, and a night disc. */
public class V01129HighlandNightsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        check(MarshintineSoundtrack.NIGHTS.length == 3, "three Highland night pieces");
        for (MarshintineSoundtrack.Plan p : MarshintineSoundtrack.NIGHTS) {
            check(Arrays.asList(p.tags()).contains("night") && Arrays.asList(p.tags()).contains("nightfall") && MarshintineSoundtrack.track(p.id()) == p, p.title() + " is a night piece");
            check(MarshintineSoundtrack.compose(p).stream().anyMatch(x -> x.inst() == MarshintineSoundtrack.Inst.SUB), p.title() + " sits on the sub");
        }
        Random rng = new Random(11); int night = 0, day = 0;
        String[][] places = {{"night", "moor", "calm"}, {"night", "water"}, {"night", "forest", "snow"}};
        for (int i = 0; i < 300; i++) if (Arrays.asList(MarshintineSoundtrack.NIGHTS).contains(MarshintineMusicDirector.choose(new HashSet<>(List.of(places[i % 3])), null, rng))) night++;
        String[][] days = {{"day", "moor", "calm"}, {"day", "water"}, {"day", "forest", "snow"}};
        for (int i = 0; i < 300; i++) if (Arrays.asList(MarshintineSoundtrack.NIGHTS).contains(MarshintineMusicDirector.choose(new HashSet<>(List.of(days[i % 3])), null, rng))) day++;
        check(night > 60, "after dark they come round often (" + night + " of 300)");
        check(day == 0, "by day they never play (" + day + ")");
        boolean under = false;
        for (int i = 0; i < 200; i++) { var p = MarshintineMusicDirector.choose(new HashSet<>(List.of("cave", "night")), null, rng); if (Arrays.asList(MarshintineSoundtrack.NIGHTS).contains(p)) under = true; }
        check(!under, "underground at night the caves keep their own music");
        int id = 634;
        check(MarshintineMusic.planDisc(id) != null && MarshintineMusic.planDisc(id).id().equals("highland_nocturne") && MarshintineJukebox.metaFor(id) == 24 && MarshintineJukebox.discIn(24) == id, "Highland Nocturne sits in a jukebox as state 24");
        int tables = 0; for (var t : MarshintineLootEngine.TABLES.values()) for (var e : t.entries) if (e.itemId == id) tables++;
        check(tables >= 3, "it turns up in abandoned villages, cellars and watchtowers (" + tables + " tables)");
        float[][] s = MarshintineSoundtrack.render(MarshintineSoundtrack.NIGHTS[1]);
        boolean nan = false; for (float v : s[0]) nan |= Float.isNaN(v);
        check(!nan && s[0].length > 120 * MarshintineSoundtrack.RATE, "The Loch at Midnight renders cleanly");
        System.out.println(fails == 0 ? "ALL " + n + " V01129 CHECKS PASSED" : fails + " OF " + n + " V01129 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
