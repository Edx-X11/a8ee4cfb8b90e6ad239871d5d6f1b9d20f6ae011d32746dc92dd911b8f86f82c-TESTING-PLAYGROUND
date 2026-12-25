package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.128 Soundscapes III: Mist and Silver: the tide pattern, three pieces for the Misty Veil and its disc. */
public class V01128MistAndSilverTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        check(MarshintineSoundtrack.VEIL.length == 3, "three new Veil pieces");
        for (MarshintineSoundtrack.Plan p : MarshintineSoundtrack.VEIL) {
            check(Arrays.asList(p.tags()).contains("veil") && MarshintineSoundtrack.track(p.id()) == p, p.title() + " belongs to the Veil");
            List<MarshintineSoundtrack.Note> notes = MarshintineSoundtrack.compose(p);
            check(notes.stream().anyMatch(x -> x.inst() == MarshintineSoundtrack.Inst.DRONE), p.title() + " rests on the drone");
        }
        List<MarshintineSoundtrack.Note> tide = MarshintineSoundtrack.compose(MarshintineSoundtrack.VEIL[0]);
        long plucks = tide.stream().filter(x -> x.inst() == MarshintineSoundtrack.Inst.PLUCK).count();
        float minPan = 1, maxPan = -1; for (var x : tide) if (x.inst() == MarshintineSoundtrack.Inst.PLUCK) { minPan = Math.min(minPan, x.pan()); maxPan = Math.max(maxPan, x.pan()); }
        check(plucks > 100 && minPan < -0.5f && maxPan > 0.5f, "the tide sweeps its pluck notes from left to right (" + plucks + " notes)");
        Random rng = new Random(9); int fresh = 0; boolean onlyVeil = true;
        Set<String> veil = MarshintineMusicDirector.moodTags("veil");
        for (int i = 0; i < 200; i++) { var p = MarshintineMusicDirector.choose(veil, null, rng); if (Arrays.asList(MarshintineSoundtrack.VEIL).contains(p)) fresh++; onlyVeil &= Arrays.asList(p.tags()).contains("veil"); }
        check(fresh > 60 && onlyVeil, "in the Veil the new pieces come round, and only Veil music plays (" + fresh + " of 200)");
        boolean leak = false; for (int i = 0; i < 200; i++) if (Arrays.asList(MarshintineSoundtrack.VEIL).contains(MarshintineMusicDirector.choose(new HashSet<>(List.of("day", "moor")), null, rng))) leak = true;
        check(!leak, "they stay out of the Highlands");
        int id = 633;
        check(MarshintineMusic.planDisc(id) != null && MarshintineMusic.planDisc(id).id().equals("silver_and_salt") && MarshintineJukebox.metaFor(id) == 23 && MarshintineJukebox.discIn(23) == id, "Silver & Salt sits in a jukebox as state 23");
        boolean boss = false, fish = false;
        for (var t : MarshintineLootEngine.TABLES.values()) for (var e : t.entries) if (e.itemId == id) { if (t.id.contains("colossus") || t.id.contains("leviathan")) boss = true; if (t.id.contains("fishing/veil")) fish = true; }
        check(boss && fish, "it comes from the Veil's bosses and, rarely, from fishing in the Veil");
        float[][] s = MarshintineSoundtrack.render(MarshintineSoundtrack.VEIL[1]);
        boolean nan = false; for (float v : s[0]) nan |= Float.isNaN(v);
        check(!nan && s[0].length > 120 * MarshintineSoundtrack.RATE, "Skeer Glass renders cleanly");
        System.out.println(fails == 0 ? "ALL " + n + " V01128 CHECKS PASSED" : fails + " OF " + n + " V01128 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
