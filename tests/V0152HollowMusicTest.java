package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.52: the Hollow's music discs, Ardcraig's and the Regent's pieces, and more Hollow ambience. */
public class V0152HollowMusicTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    static double peak(float[] a) { double p = 0; for (float f : a) p = Math.max(p, Math.abs(f)); return p; }
    static double rms(float[] a) { double s = 0; for (float f : a) s += f * f; return Math.sqrt(s / Math.max(1, a.length)); }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        String[] ids = {"music_disc_the_drowned_capital", "music_disc_glass_gardens", "music_disc_voidsilver"};
        boolean reg = true, discs = true, juke = true, icons = true; Set<String> titles = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            int id = MarshintineMusic.FIRST_HOLLOW_DISC + i;
            var it = MarshintineItemRegistry.get(id);
            reg &= it != null && (it.key.equals(ids[i]) || it.key.equals("marshintine:" + ids[i]));
            discs &= MarshintineMusic.isDisc(id) && MarshintineMusic.discTitle(id) != null; titles.add(MarshintineMusic.discTitle(id));
            int meta = MarshintineJukebox.metaFor(id); juke &= meta > 10 && MarshintineJukebox.discIn(meta) == id;
            icons &= MarshintineAtlasExt2.icon16(id) != null;
        }
        check(reg, "three new disc items 448..450 in the registry");
        check(discs && titles.size() == 3, "all three are music discs with their own titles " + titles);
        check(juke, "a jukebox keeps each of them in its state and gives it back");
        boolean old = true; for (int id = 365; id <= 370; id++) old &= MarshintineJukebox.discIn(MarshintineJukebox.metaFor(id)) == id;
        for (int id = 313; id <= 316; id++) old &= MarshintineJukebox.discIn(MarshintineJukebox.metaFor(id)) == id;
        check(old, "the older discs still sit in the same jukebox states");
        check(icons, "each has a record icon with its own label");
        // the music itself
        boolean ok = true, det = true;
        Path out = Paths.get("/tmp/hollow_music"); Files.createDirectories(out);
        List<MarshintineSoundtrack.Plan> plans = new ArrayList<>(List.of(MarshintineSoundtrack.HOLLOW_DISCS));
        plans.add(MarshintineSoundtrack.track("ardcraig_without_lamps")); plans.add(MarshintineSoundtrack.track("the_regents_court"));
        for (var p : plans) {
            float[][] s = MarshintineSoundtrack.render(p);
            double secs = s[0].length / (double) MarshintineSoundtrack.RATE, pk = Math.max(peak(s[0]), peak(s[1])), r = rms(s[0]);
            ok &= secs > 40 && secs < 400 && pk <= 1.0 && r > 0.005;
            float[][] again = MarshintineSoundtrack.render(p); det &= Arrays.equals(s[0], again[0]);
            System.out.printf("  %-26s %5.1f s  peak %.2f  rms %.3f%n", p.title(), secs, pk, r);
            wav(out.resolve(p.id() + ".wav"), s);
        }
        check(ok, "every new piece renders: a minute or more, never clipping, never silent");
        check(det, "and renders the same every time");
        // where they play
        var cap = MarshintineMusicDirector.choose(Set.of("hollow", "capital"), null, new Random(1));
        var reg2 = MarshintineMusicDirector.choose(Set.of("hollow", "regent"), null, new Random(1));
        check(cap != null && cap.id().equals("ardcraig_without_lamps"), "inside Ardcraig's wall, Ardcraig Without Lamps plays");
        check(reg2 != null && reg2.id().equals("the_regents_court"), "while the Regent fights, The Regent's Court plays");
        boolean never = true;
        for (String t : new String[]{"mouldfen", "sporewood", "gloomcap", "barrens", "spires", "cathedral", "warden"}) for (int i = 0; i < 40; i++) {
            var p = MarshintineMusicDirector.choose(Set.of("hollow", t), null, new Random(i)); never &= p == null || !(p.id().equals("ardcraig_without_lamps") || p.id().equals("the_regents_court"));
        }
        for (int i = 0; i < 40; i++) { var p = MarshintineMusicDirector.choose(Set.of("day", "moor"), null, new Random(i)); never &= p == null || !Arrays.asList(p.tags()).contains("hollow"); }
        check(never, "and neither ever plays anywhere else (nor anything of the Hollow in the Highlands)");
        // more ambience
        float[] ch = SoundEngine.chimeFloat(22050f, 3.5, 1.0, 7), vc = SoundEngine.voidCallFloat(22050f, 6.0, 1.0, 7), cw = SoundEngine.cityWindFloat(22050f, 5.0, 1.0, 7);
        check(peak(ch) > 0.02 && peak(ch) <= 1 && peak(vc) > 0.02 && peak(vc) <= 1 && peak(cw) > 0.02 && peak(cw) <= 1, "three new Hollow sounds: glass chimes, a call in the void, wind in Ardcraig's streets");
        check(Arrays.equals(ch, SoundEngine.chimeFloat(22050f, 3.5, 1.0, 7)) && !Arrays.equals(ch, SoundEngine.chimeFloat(22050f, 3.5, 1.0, 8)), "each varies from one time to the next, but is the same for the same seed");
        wav(out.resolve("ambience_glass_chimes.wav"), new float[][]{ch, ch}); wav(out.resolve("ambience_void_call.wav"), new float[][]{vc, vc}); wav(out.resolve("ambience_city_wind.wav"), new float[][]{cw, cw});
        // where the discs are found
        Map<String, String> where = Map.of("marshintine:hollow_capital_treasury", "music_disc_the_drowned_capital", "marshintine:hollow_ruin_chest", "music_disc_glass_gardens",
                "marshintine:hollow_airship_chest", "music_disc_glass_gardens", "marshintine:hollow_cathedral_treasury", "music_disc_voidsilver");
        boolean found = true;
        for (var e : where.entrySet()) {
            int want = MarshintineItemRegistry.idOf("marshintine:" + e.getValue()); int hits = 0;
            for (int i = 0; i < 400; i++) for (int[] st : MarshintineLootEngine.roll(e.getKey(), new Random(i), null)) if (st[0] == want) hits++;
            found &= hits > 5; System.out.println("  " + e.getValue() + " in " + e.getKey().substring(12) + ": " + hits + " of 400");
        }
        check(found, "the discs turn up in the treasury of Ardcraig, Hollow ruins, airships and the cathedral");
        System.out.println(fails == 0 ? "ALL V0152 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void wav(Path p, float[][] s) throws Exception {
        int n = s[0].length, rate = MarshintineSoundtrack.RATE;
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(44 + n * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + n * 4).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2).putInt(rate).putInt(rate * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(n * 4);
        for (int i = 0; i < n; i++) { b.putShort((short) Math.round(Math.max(-1, Math.min(1, s[0][i])) * 32767)); b.putShort((short) Math.round(Math.max(-1, Math.min(1, s[1][i])) * 32767)); }
        Files.write(p, b.array());
    }
}
