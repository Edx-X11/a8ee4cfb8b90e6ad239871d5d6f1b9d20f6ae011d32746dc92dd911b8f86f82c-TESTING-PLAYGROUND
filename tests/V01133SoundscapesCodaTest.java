package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.133 Soundscapes VIII: Coda: the Compendium listens: pieces heard, clarsach notes, night music; music titles step aside for toasts. */
public class V01133SoundscapesCodaTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineAudioMixer.autoStart = false;
        MarshintineCompendium c = new MarshintineCompendium(); MarshintineCompendium.current = c;
        for (String id : new String[]{"lend_an_ear", "every_note", "night_music", "first_note", "bard", "remembered"}) check(MarshintineCompendium.find(id) != null, "the Compendium has " + id);
        for (int i = 0; i < 9; i++) MarshintineScripting.fire("music_track_start", new HashMap<>(Map.of("track", "marshintine:t" + i)));
        check(!c.done.contains("lend_an_ear") && c.heard.size() == 9, "nine pieces heard: not yet");
        MarshintineScripting.fire("music_track_start", new HashMap<>(Map.of("track", "marshintine:t3")));
        check(!c.done.contains("lend_an_ear"), "hearing the same piece again does not count");
        MarshintineScripting.fire("disc_played", new HashMap<>(Map.of("track", "marshintine:under_the_hill", "disc", 629)));
        check(c.done.contains("lend_an_ear"), "a jukebox disc makes ten: Lend an Ear");
        check(MarshintineSoundtrack.TRACKS.length + MarshintineSoundtrack.NIGHTS.length + MarshintineSoundtrack.DEPTHS.length + MarshintineSoundtrack.VEIL.length + MarshintineSoundtrack.HOLLOW.length + MarshintineSoundtrack.SKY.length
                + MarshintineSoundtrack.DISCS.length + MarshintineSoundtrack.HOLLOW_DISCS.length + MarshintineSoundtrack.SKY_DISCS.length + MarshintineSoundtrack.DEEP_DISCS.length >= 40, "there are at least 40 pieces to hear for Every Note");
        MarshintineScripting.fire("night_music", new HashMap<>(Map.of("track", "marshintine:owl_light")));
        check(c.done.contains("night_music"), "a night piece earns After Dark");
        MarshintineClarsach.cooldown = 0; MarshintineClarsach.play(0f, false);
        check(c.done.contains("first_note") && c.notes == 1, "the first clarsach note earns A Tune of Your Own");
        for (int i = 0; i < 199; i++) { MarshintineClarsach.cooldown = 0; MarshintineClarsach.play(i % 180 - 90, false); }
        check(c.done.contains("bard") && c.notes == 200, "two hundred notes make a Bard of the Glen");
        Path tmp = Files.createTempDirectory("comp133"); Path f = tmp.resolve("p.txt"); c.save(f);
        MarshintineCompendium back = MarshintineCompendium.load(f);
        check(back.heard.equals(c.heard) && back.notes == 200 && back.done.contains("bard"), "pieces heard and notes played survive a save");
        String txt = Files.readString(f);
        check(txt.contains("heard under_the_hill") && txt.contains("notes 200"), "they are written as plain lines older versions skip");
        Files.writeString(f, "# old\ndone first_steps\nplaced 4\n"); MarshintineCompendium old = MarshintineCompendium.load(f);
        check(old.heard.isEmpty() && old.notes == 0 && old.placed == 4, "an older Compendium file still loads");
        // the director names night pieces
        String dir = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMusicDirector.java"));
        check(dir.contains("fire(\"night_music\""), "the director tells the Compendium when a night piece starts");
        // toasts and the music title share the corner
        MarshintineCompendium.current = new MarshintineCompendium();
        check(!MarshintineCompendium.toastShowing(), "no toast, the title sits at the top");
        MarshintineCompendium.current.grant("first_steps");
        check(MarshintineCompendium.toastShowing(), "while an advancement toast shows, the music title moves down");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineCompendium.toastShowing() ? 74 : 14"), "drawNowPlaying steps out of the way");
        System.out.println(fails == 0 ? "ALL " + n + " V01133 CHECKS PASSED" : fails + " OF " + n + " V01133 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
