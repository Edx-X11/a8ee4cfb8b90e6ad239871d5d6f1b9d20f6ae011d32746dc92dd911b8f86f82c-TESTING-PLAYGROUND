package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.131 Soundscapes VI: The Clarsach: a harp the player can play, and The Five Knights disc. */
public class V01131ClarsachTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineAudioMixer.autoStart = false;
        MarshintineScripting.loadAll(Path.of("."));
        check(MarshintineClarsach.step(90f) == 0 && MarshintineClarsach.step(-90f) == 10 && MarshintineClarsach.step(0f) == 5, "looking down plays low, up plays high, ahead the middle");
        boolean rising = true; for (int s = 1; s <= 10; s++) rising &= MarshintineClarsach.hz(s) > MarshintineClarsach.hz(s - 1);
        check(rising && Math.abs(MarshintineClarsach.hz(0) - 220) < 0.01 && Math.abs(MarshintineClarsach.hz(10) - 880) < 0.01, "two octaves of A minor pentatonic, A3 to A5");
        boolean chords = true; for (int s = 0; s <= 10; s++) { int[] c = MarshintineClarsach.chord(s); chords &= c.length == 3 && c[0] >= 0 && c[2] <= 10 && c[0] < c[1] && c[1] < c[2]; }
        check(chords, "every chord is three rising notes inside the scale");
        Random rng = new Random(1);
        float[] p = MarshintineClarsach.pluck(330, 2.0, rng); float pk = 0; boolean nan = false; for (float v : p) { pk = Math.max(pk, Math.abs(v)); nan |= Float.isNaN(v); }
        double early = 0, late = 0; for (int i = 0; i < 4000; i++) { early += p[i] * p[i]; late += p[p.length - 8000 + i] * p[p.length - 8000 + i]; }
        check(!nan && pk > 0.5 && pk <= 0.81 && late < early * 0.3, "a plucked string rings out and dies away");
        int zc = 0; for (int i = 1; i < 22050; i++) if ((p[i - 1] < 0) != (p[i] < 0)) zc++;
        check(zc > 330 * 0.6 * 2 * 0.5 && zc < 330 * 2 * 2.5, "the pluck sounds near its pitch (" + zc + " zero crossings in 1 s)");
        float[] st = MarshintineClarsach.strum(3, rng); check(st.length > p.length && !Float.isNaN(st[st.length / 2]), "a strum rolls three strings");
        int[] g = {0, 87, 10, 10, 140, 10, 10, 10, 0};
        int[] r = MarshintineClarsach.recipe(g, 3, 3); check(r != null && r[0] == 636 && r[1] == 1, "rose gold, planks and string make a clarsach");
        int[] bad = g.clone(); bad[4] = 10; check(MarshintineClarsach.recipe(bad, 3, 3) == null, "no string, no harp");
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); m.setAccessible(true);
        int[] viaBook = (int[]) m.invoke(null, (Object) g);
        check(viaBook != null && viaBook[0] == 636, "the crafting grid knows the recipe");
        int[] icon = MarshintineClarsach.icon16(); int px = 0; for (int c : icon) if (c != 0) px++;
        check(icon.length == 256 && px > 40, "the clarsach has an icon (" + px + " pixels)");
        check(MarshintineItemRegistry.get(636) != null && MarshintineItemRegistry.get(636).displayName.contains("CLARSACH") && MarshintineItemRegistry.get(636).maxStack == 1, "the clarsach is a registered, unstackable item");
        MarshintineClarsach.cooldown = 0;
        check(MarshintineClarsach.play(0f, false), "right-click plays a note");
        check(!MarshintineClarsach.play(0f, false), "a short cooldown stops machine-gun notes");
        MarshintineClarsach.tick(0.2f); check(MarshintineClarsach.play(-45f, true), "after the cooldown, a strum");
        int id = 635;
        check(MarshintineMusic.planDisc(id) != null && MarshintineMusic.planDisc(id).id().equals("the_five_knights") && MarshintineMusic.planDisc(id).sections().length == 5, "The Five Knights has five passages");
        check(MarshintineJukebox.metaFor(id) == 25 && MarshintineJukebox.discIn(25) == id, "The Five Knights sits in a jukebox as state 25");
        int y = 0, c = 0; for (var t : MarshintineLootEngine.TABLES.entrySet()) for (var e : t.getValue().entries) { if (e.itemId == id && t.getKey().contains("yemora")) y++; if (e.itemId == 636) c++; }
        check(y >= 2, "the disc lies in the Fortress of Yemora (" + y + " tables)");
        check(c >= 2, "old harps turn up in village chests (" + c + " tables)");
        float[][] s = MarshintineSoundtrack.render(MarshintineMusic.planDisc(id)); boolean nn = false; for (float v : s[0]) nn |= Float.isNaN(v);
        check(!nn && s[0].length > 120 * MarshintineSoundtrack.RATE, "The Five Knights renders cleanly");
        System.out.println(fails == 0 ? "ALL " + n + " V01131 CHECKS PASSED" : fails + " OF " + n + " V01131 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
