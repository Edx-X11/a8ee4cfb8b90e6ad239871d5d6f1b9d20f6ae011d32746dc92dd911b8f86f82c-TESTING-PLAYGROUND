package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.126 Soundscapes I: Under the Hill: the drone, four pieces for the caves and the deep, and two discs. */
public class V01126UnderTheHillTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        check(MarshintineSoundtrack.DEPTHS.length == 4 && MarshintineSoundtrack.DEEP_DISCS.length >= 2, "four cave and deep pieces, two discs (more Soundscapes discs follow them)");
        for (MarshintineSoundtrack.Plan p : MarshintineSoundtrack.DEPTHS) {
            List<MarshintineSoundtrack.Note> notes = MarshintineSoundtrack.compose(p);
            long drones = notes.stream().filter(x -> x.inst() == MarshintineSoundtrack.Inst.DRONE).count(), subs = notes.stream().filter(x -> x.inst() == MarshintineSoundtrack.Inst.SUB).count();
            check(drones > 10 && subs > 10, p.title() + ": built on the drone and the sub (" + drones + " drones, " + subs + " sub notes)");
            check(Arrays.asList(p.tags()).contains("cave") || Arrays.asList(p.tags()).contains("deep"), p.title() + " belongs underground");
            check(MarshintineSoundtrack.track(p.id()) == p, p.title() + " can be found by id");
        }
        float[][] s = MarshintineSoundtrack.render(MarshintineSoundtrack.DEPTHS[0]);
        double rms = 0; boolean nan = false; for (float v : s[0]) { nan |= Float.isNaN(v); rms += v * v; } rms = Math.sqrt(rms / s[0].length);
        check(!nan && rms > 0.03 && s[0].length > 60 * MarshintineSoundtrack.RATE, "Drip Stone renders: over a minute, audible, no broken samples (rms " + String.format("%.3f", rms) + ")");
        Random rng = new Random(3); int depths = 0;
        Set<String> cave = MarshintineMusicDirector.moodTags("cave"), deep = MarshintineMusicDirector.moodTags("deep");
        for (int i = 0; i < 200; i++) { var p = MarshintineMusicDirector.choose(i % 2 == 0 ? cave : deep, null, rng); if (Arrays.asList(MarshintineSoundtrack.DEPTHS).contains(p)) depths++; }
        check(depths > 40, "underground, the new pieces come round often (" + depths + " of 200)");
        Set<String> day = new HashSet<>(List.of("day", "moor"));
        boolean leaks = false; for (int i = 0; i < 200; i++) if (Arrays.asList(MarshintineSoundtrack.DEPTHS).contains(MarshintineMusicDirector.choose(day, null, rng))) leaks = true;
        check(!leaks, "they never play on a sunny moor");
        for (int i = 0; i < 2; i++) {
            int id = MarshintineMusic.FIRST_DEEP_DISC + i;
            check(MarshintineMusic.isDisc(id) && MarshintineMusic.planDisc(id) == MarshintineSoundtrack.DEEP_DISCS[i], MarshintineItemRegistry.get(id).displayName + " plays " + MarshintineSoundtrack.DEEP_DISCS[i].title());
            check(MarshintineJukebox.metaFor(id) == 19 + i && MarshintineJukebox.discIn(19 + i) == id, "it sits in a jukebox as state " + (19 + i));
            check(MarshintineItemRegistry.get(id).maxStack == 1, "a disc stacks to one");
        }
        boolean found629 = false, found630 = false;
        for (var t : MarshintineLootEngine.TABLES.values()) for (var e : t.entries) { if (e.itemId == 629) found629 = true; if (e.itemId == 630) found630 = true; }
        check(found629 && found630, "both discs can be found in chests");
        check(MarshintineItemRegistry.LAST_EXTRA >= 630, "items reach 630");
        System.out.println(fails == 0 ? "ALL " + n + " V01126 CHECKS PASSED" : fails + " OF " + n + " V01126 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
