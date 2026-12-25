package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.114 Skysong: the Sky's own six pieces, its four music discs, the sub bass and the pluck. */
public class V01114SkysongTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        var sky = MarshintineSoundtrack.SKY; var discs = MarshintineSoundtrack.SKY_DISCS;
        Set<String> ids = new HashSet<>(); boolean tagged = true;
        for (var p : sky) { ids.add(p.id()); tagged &= Arrays.asList(p.tags()).contains("sky"); }
        for (var p : discs) ids.add(p.id());
        List<MarshintineSoundtrack.Plan> older = new ArrayList<>(List.of(MarshintineSoundtrack.TRACKS)); older.addAll(List.of(MarshintineSoundtrack.DISCS)); older.addAll(List.of(MarshintineSoundtrack.HOLLOW)); older.addAll(List.of(MarshintineSoundtrack.HOLLOW_DISCS));
        boolean clash = false; for (var p : older) clash |= ids.contains(p.id());
        check(sky.length == 6 && discs.length == 4 && ids.size() == 10 && !clash && tagged, "six Sky pieces and four Sky discs, each its own");
        boolean newMotifs = true;
        for (var p : sky) for (var o : older) newMotifs &= !Arrays.deepEquals(p.motif(), o.motif());
        for (var p : discs) for (var o : older) newMotifs &= !Arrays.deepEquals(p.motif(), o.motif());
        check(newMotifs, "every motif is new (none borrowed from the older pieces)");
        boolean sub = false, pluck = false; for (var p : sky) for (var note : MarshintineSoundtrack.compose(p)) { sub |= note.inst() == MarshintineSoundtrack.Inst.SUB; pluck |= note.inst() == MarshintineSoundtrack.Inst.PLUCK; }
        check(sub && pluck, "the Sky pieces use the new sub bass and the pluck");
        boolean oldSame = true; for (var p : older) if (!p.lh().equals("drone") && !p.lh().equals("heartbeat")) for (var note : MarshintineSoundtrack.compose(p)) oldSame &= note.inst() != MarshintineSoundtrack.Inst.SUB && note.inst() != MarshintineSoundtrack.Inst.PLUCK;
        check(oldSame, "the older pieces are untouched (no sub bass or pluck in them; the v0.1.127 Soundscapes pieces aside)");
        boolean clean = true, lengths = true; double lowShare = 0;
        List<MarshintineSoundtrack.Plan> mine = new ArrayList<>(List.of(sky)); mine.addAll(List.of(discs));
        for (var p : mine) {
            float[][] s = MarshintineSoundtrack.render(p);
            double secs = s[0].length / (double) MarshintineSoundtrack.RATE, rms = 0; float pk = 0;
            for (int i = 0; i < s[0].length; i++) { float v = s[0][i]; if (!Float.isFinite(v)) clean = false; rms += v * v; pk = Math.max(pk, Math.abs(v)); }
            rms = Math.sqrt(rms / s[0].length);
            clean &= pk <= 0.81f && rms > 0.04;
            lengths &= secs > 60 && secs < 240;
            if (p.lh().equals("lullaby")) {   // a lullaby's weight sits low: compare a one-pole low-pass with the whole
                double lp = 0, lo = 0, all = 0; for (int i = 0; i < s[0].length; i++) { lp += (s[0][i] - lp) * 0.02; lo += lp * lp; all += s[0][i] * s[0][i]; }
                lowShare = Math.max(lowShare, lo / Math.max(1e-9, all));
            }
        }
        check(clean, "all ten render clean: no clipping, no silence");
        check(lengths, "each runs between one and four minutes");
        check(lowShare > 0.25, "the lullabies carry a deep sub bass (" + (int) (lowShare * 100) + "% of their energy below ~70 Hz)");
        check(Arrays.equals(MarshintineSoundtrack.render(sky[1])[0], MarshintineSoundtrack.render(sky[1])[0]), "rendering is deterministic");

        // ---- the director
        MarshintineMusicDirector.sky = true;
        var ctx = new MarshintineMusicDirector.Ctx(true, BiomeProvider.Biome.HIGHLAND_MEADOWS, 160, 0.0, false, false, false, false, 0);
        Set<String> tags = MarshintineMusicDirector.tags(ctx);
        boolean always = true; Random r = new Random(1); Set<String> heard = new HashSet<>();
        for (int i = 0; i < 300; i++) { var p = MarshintineMusicDirector.choose(tags, null, r); always &= Arrays.asList(p.tags()).contains("sky"); heard.add(p.id()); }
        check(tags.contains("sky") && always && heard.size() >= 3, "in the Sky only the Sky's pieces play (" + heard.size() + " heard by day)");
        MarshintineMusicDirector.sky = false;
        Set<String> land = MarshintineMusicDirector.tags(ctx); boolean never = true;
        for (int i = 0; i < 300; i++) never &= !Arrays.asList(MarshintineMusicDirector.choose(land, null, r).tags()).contains("sky");
        check(never, "and they never play in the Highlands");
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(g.contains("MarshintineMusicDirector.sky = veil != null && veil.dimension == MarshintineSky.SKY"), "the game tells the director when you are in the Sky");

        // ---- the discs
        boolean discsOk = true, juke = true, icons = true; Set<Integer> metas = new HashSet<>();
        for (int id = 596; id <= 599; id++) {
            discsOk &= MarshintineMusic.planDisc(id) == discs[id - 596] && MarshintineMusic.isDisc(id) && MarshintineMusic.discTitle(id).equals(discs[id - 596].title()) && MarshintineItemRegistry.get(id) != null;
            int m = MarshintineJukebox.metaFor(id); juke &= MarshintineJukebox.discIn(m) == id; metas.add(m);
            icons &= MarshintineItemIcons.icon16(id) != null;
        }
        for (int id : new int[]{313, 314, 315, 316, 365, 366, 367, 368, 369, 370, 448, 449, 450}) juke &= !metas.contains(MarshintineJukebox.metaFor(id)) && MarshintineJukebox.discIn(MarshintineJukebox.metaFor(id)) == id;
        check(discsOk && MarshintineItemRegistry.LAST_EXTRA >= 599, "items 596..599 are the Sky's discs: Featherfall, Lullaby for the Eloyion, The Knights of Yemora, Through the Sky Gate");
        check(juke && metas.size() == 4, "a Highland Jukebox holds each, apart from every older disc");
        check(icons, "each has its own label colour");
        String loot = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis")), items = Files.readString(Path.of("data/marshintine_items.rbis")), idsDoc = Files.readString(Path.of("IDS.md"));
        boolean found = true; for (int id = 596; id <= 599; id++) { String k = MarshintineItemRegistry.get(id).key; found &= loot.contains("marshintine:" + k + "\"") && items.contains("id: " + id + ",") && idsDoc.contains("| " + id + " |"); }
        check(found, "they lie in Sky chests (crypts, outposts, the tower, the Archive, the temples) and are listed in the data");

        System.out.println(fails == 0 ? "ALL " + n + " SKYSONG CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
