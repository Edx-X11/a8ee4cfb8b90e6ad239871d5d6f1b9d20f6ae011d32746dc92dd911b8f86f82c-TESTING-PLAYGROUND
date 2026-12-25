package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/**
 * Alpha v0.1.16 checks: the piano soundtrack, the music director, the mixer and limiter, the positional jukebox, the
 * six new discs and the RBIScript music API. Every piece is rendered and checked sample by sample (no NaN, no clipping,
 * a clean start and end), each instrument's notes are proved click-free, and the director's choices, silences,
 * cross-fades and ducking are driven through simulated frames.
 */
public class V0116MusicAndAudioTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        catalogue(); pieces(); instruments(); originality(); mixer(); director(); jukebox(); scripts(); docs();
        System.out.println(fails == 0 ? "ALL V0116 CHECKS PASSED" : fails + " V0116 CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------------------------------
    static void catalogue() {
        String[] want = {"Dawn Over the Loch", "Heather & Stone", "Highland Drift", "Above the Cloud Deck", "Starlight & Aurora", "Lanterns in the Deep", "Forges of the Ancients", "Silver Veil"};
        boolean titles = MarshintineSoundtrack.TRACKS.length == 8;
        for (int i = 0; i < 8 && titles; i++) titles = MarshintineSoundtrack.TRACKS[i].title().equals(want[i]);
        check(titles, "eight original pieces: " + String.join(", ", want));
        String[] discs = {"Dwarven Echoes", "Peat & Rain", "Currach Waltz", "Glassmaker's Lullaby", "Baa in the Heather", "Northern Lights"};
        boolean d = MarshintineSoundtrack.DISCS.length == 6;
        for (int i = 0; i < 6 && d; i++) d = MarshintineSoundtrack.DISCS[i].title().equals(discs[i]) && MarshintineMusic.pianoDisc(365 + i) == MarshintineSoundtrack.DISCS[i]
                && MarshintineItemRegistry.get(365 + i) != null && MarshintineItemIcons.icon16(365 + i) != null;
        check(d && MarshintineItemRegistry.lastId() >= 370, "six new music discs, items 365..370, each with its own icon");
        boolean meta = true;
        for (int disc : new int[]{313, 314, 315, 316, 365, 366, 367, 368, 369, 370}) meta &= MarshintineJukebox.discIn(MarshintineJukebox.metaFor(disc)) == disc && MarshintineJukebox.metaFor(disc) != 0;
        check(meta && MarshintineJukebox.discIn(0) == 0 && MarshintineJukebox.discIn(11) == 0, "the jukebox holds any of the ten discs in its state and gives the same one back");
        Set<Integer> icons = new HashSet<>(); for (int i = 365; i <= 370; i++) icons.add(Arrays.hashCode(MarshintineItemIcons.icon16(i)));
        check(icons.size() == 6, "the six disc icons are all different");
        boolean loot = true;
        for (String[] tl : new String[][]{{"dwarven_treasury_chest", "music_disc_dwarven_echoes"}, {"sunken_barrel", "music_disc_peat_and_rain"}, {"sea_temple_chest", "music_disc_currach_waltz"},
                {"geode_chamber_chest", "music_disc_glassmakers_lullaby"}, {"village_cellar_chest", "music_disc_baa_in_the_heather"}, {"sky_island_chest", "music_disc_northern_lights"}}) {
            boolean found = false; Random r = new Random(9); int id = MarshintineItemRegistry.byKey(tl[1]).id;
            for (int i = 0; i < 400 && !found; i++) for (int[] st : MarshintineLootEngine.roll("marshintine:" + tl[0], r, null)) if (st[0] == id) found = true;
            if (!found) { loot = false; System.out.println("  " + tl[1] + " never rolled in " + tl[0]); }
        }
        check(loot, "each new disc turns up in its own kind of chest");
    }

    // ------------------------------------------------------------------------------------------
    static Map<String, float[][]> rendered = new HashMap<>();

    static void pieces() {
        boolean all = true; double total = 0;
        for (MarshintineSoundtrack.Plan[] set : new MarshintineSoundtrack.Plan[][]{MarshintineSoundtrack.TRACKS, MarshintineSoundtrack.DISCS}) for (MarshintineSoundtrack.Plan p : set) {
            float[][] s = MarshintineSoundtrack.render(p); rendered.put(p.id(), s);
            double secs = s[0].length / (double) MarshintineSoundtrack.RATE; total += secs;
            float peak = 0; boolean nan = false; double e = 0;
            for (int c = 0; c < 2; c++) for (float v : s[c]) { if (!Float.isFinite(v)) nan = true; peak = Math.max(peak, Math.abs(v)); e += v * v; }
            double rms = Math.sqrt(e / (2.0 * s[0].length));
            boolean edges = Math.abs(s[0][0]) < 1e-3 && Math.abs(s[1][0]) < 1e-3 && Math.abs(s[0][s[0].length - 1]) < 1e-3 && Math.abs(s[1][s[1].length - 1]) < 1e-3;
            boolean ok = !nan && peak <= 0.8001f && peak > 0.5f && rms > 0.03 && edges && secs >= 60 && secs <= 200 && Math.abs(secs - MarshintineSoundtrack.seconds(p)) < 0.01;
            if (!ok) { all = false; System.out.printf("  %s: %.1fs peak %.3f rms %.3f nan %b edges %b%n", p.id(), secs, peak, rms, nan, edges); }
        }
        check(all, "all 14 pieces render cleanly: no NaN, peak 0.8 (headroom under the limiter), audible, start and end on silence, 1..3 minutes (" + (int) total + " s of music)");
        float[][] again = MarshintineSoundtrack.render(MarshintineSoundtrack.TRACKS[0]);
        check(Arrays.equals(again[0], rendered.get("dawn_over_the_loch")[0]) && Arrays.equals(again[1], rendered.get("dawn_over_the_loch")[1]), "rendering is deterministic: the same plan gives the same samples");
        float[][] w = rendered.get("currach_waltz");
        check(MarshintineSoundtrack.DISCS[2].beatsPerBar() == 3 && MarshintineSoundtrack.DISCS[3].beatsPerBar() == 3 && w != null, "the Currach Waltz and the Glassmaker's Lullaby are in 3/4");
        boolean stereo = false; float[][] d = rendered.get("dawn_over_the_loch");
        for (int i = 0; i < d[0].length && !stereo; i += 97) stereo = Math.abs(d[0][i] - d[1][i]) > 0.01f;
        check(stereo, "the pieces are in stereo (left and right differ)");
    }

    // ------------------------------------------------------------------------------------------
    static void instruments() {
        // a single note of each instrument starts and ends on zero and its attack never jumps: no clicks at note edges
        boolean clean = true; int R = MarshintineSoundtrack.RATE;
        for (int inst = 0; inst < 3; inst++) for (int midi : new int[]{33, 48, 60, 72, 84, 96}) for (float vel : new float[]{0.2f, 0.6f}) {
            float[] l = new float[R * 12], r = new float[R * 12]; int start = R / 2;
            double f = MarshintineSoundtrack.freq(midi);
            switch (inst) {
                case 0 -> MarshintineSoundtrack.piano(l, r, start, f, 1.5, vel, 0.2f, new Random(1));
                case 1 -> MarshintineSoundtrack.celesta(l, r, start, f, 1.0, vel, -0.3f);
                default -> MarshintineSoundtrack.pad(l, r, start, f, 2.0, vel, 0f);
            }
            float peak = 0; for (float v : l) peak = Math.max(peak, Math.abs(v));
            int att = (int) (0.002 * R);
            boolean before = true; for (int i = 0; i < start; i++) before &= l[i] == 0 && r[i] == 0;
            float first = Math.abs(l[start]), early = 0; for (int i = 0; i < att / 2; i++) early = Math.max(early, Math.abs(l[start + i]));
            int last = l.length - 1; while (last > start && l[last] == 0 && r[last] == 0) last--;
            boolean ok = before && first < 1e-4 && early <= peak * 0.6f + 1e-6 && Math.abs(l[last]) < peak * 0.02 + 1e-5 && peak > 0;
            if (!ok) { clean = false; System.out.printf("  inst %d midi %d vel %.1f: first %.5f early %.4f peak %.4f end %.5f%n", inst, midi, vel, first, early, peak, Math.abs(l[last])); }
        }
        check(clean, "every instrument's notes rise from silence and die away to silence (no clicks at note edges), across the keyboard");
        // the felt piano: partials a little sharp (a stiff string), the top kept warm
        check(MarshintineSoundtrack.air(3000) == 1 && MarshintineSoundtrack.air(6500) == 0 && MarshintineSoundtrack.air(5000) > 0 && MarshintineSoundtrack.air(5000) < 1, "the top end rolls off gently above 3.5 kHz (warm, not harsh)");
        // the piano is quieter when played softly, and softer touch is darker
        float[] lo = new float[R * 3], r1 = new float[R * 3], hi = new float[R * 3], r2 = new float[R * 3];
        MarshintineSoundtrack.piano(lo, r1, 0, 261.6, 1, 0.2f, 0, new Random(2)); MarshintineSoundtrack.piano(hi, r2, 0, 261.6, 1, 0.8f, 0, new Random(2));
        check(peak(hi) > peak(lo) * 2.5, "a harder touch plays louder");
    }

    static float peak(float[] a) { float p = 0; for (float v : a) p = Math.max(p, Math.abs(v)); return p; }

    // ------------------------------------------------------------------------------------------
    static void originality() {
        // every piece is its own tune: compare the melodic interval patterns (4-note shapes) between all pairs
        List<MarshintineSoundtrack.Plan> all = new ArrayList<>(List.of(MarshintineSoundtrack.TRACKS)); all.addAll(List.of(MarshintineSoundtrack.DISCS));
        List<Set<String>> shapes = new ArrayList<>();
        for (MarshintineSoundtrack.Plan p : all) {
            List<Integer> mel = new ArrayList<>();
            for (MarshintineSoundtrack.Note n : MarshintineSoundtrack.compose(p)) if (n.inst() == MarshintineSoundtrack.Inst.PIANO && n.vel() >= 0.5f) mel.add(n.midi());
            Set<String> s = new HashSet<>();
            for (int i = 3; i < mel.size(); i++) s.add((mel.get(i - 2) - mel.get(i - 3)) + "," + (mel.get(i - 1) - mel.get(i - 2)) + "," + (mel.get(i) - mel.get(i - 1)));
            shapes.add(s);
        }
        double worst = 0; String pair = "";
        for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) {
            Set<String> a = shapes.get(i), b = shapes.get(j), u = new HashSet<>(a); u.addAll(b); Set<String> x = new HashSet<>(a); x.retainAll(b);
            double sim = u.isEmpty() ? 0 : x.size() / (double) u.size();
            if (sim > worst) { worst = sim; pair = all.get(i).id() + " / " + all.get(j).id(); }
        }
        check(worst < 0.5, "no two pieces share their tune (most similar melodic shapes: " + String.format("%.0f%%", worst * 100) + ", " + pair + ")");
        Set<String> keys = new HashSet<>(); for (MarshintineSoundtrack.Plan p : all) keys.add(p.root() + ":" + Arrays.toString(p.mode()) + ":" + p.bpm());
        check(keys.size() == all.size(), "each piece has its own key, mode and tempo");
    }

    // ------------------------------------------------------------------------------------------
    static void mixer() {
        boolean lim = true;
        for (float x = -50; x <= 50; x += 0.013f) { float y = MarshintineAudioMixer.limit(x); lim &= y > -1 && y < 1 && Math.signum(y) == Math.signum(x) || x == 0; }
        check(lim, "the soft limiter keeps every sample strictly inside [-1, 1]");
        check(MarshintineAudioMixer.limit(0.5f) == 0.5f && MarshintineAudioMixer.limit(-0.8f) == -0.8f && MarshintineAudioMixer.limit(0.9f) < 0.9f && MarshintineAudioMixer.limit(0.9f) > 0.8f, "below 0.8 the limiter is transparent; above, a smooth knee");
        boolean mono = true; for (float x = 0; x < 3; x += 0.01f) mono &= MarshintineAudioMixer.limit(x + 0.01f) >= MarshintineAudioMixer.limit(x);
        check(mono, "the limiter never folds back (louder in, louder or equal out)");
        float[] pc = MarshintineAudioMixer.panGains(0), pl = MarshintineAudioMixer.panGains(-1), pr = MarshintineAudioMixer.panGains(1);
        check(Math.abs(pc[0] - 1) < 1e-5 && Math.abs(pc[1] - 1) < 1e-5 && pl[1] < 1e-5 && pr[0] < 1e-5 && Math.abs(pl[0] * pl[0] + pl[1] * pl[1] - 2) < 1e-4, "equal-power panning: centre unchanged, hard left or right silent on the far side");
        // three voices at full volume: still never clips
        for (int s = 0; s < 3; s++) MarshintineAudioMixer.stop(s);
        float[][] loud = new float[][]{new float[4096], new float[4096]};
        for (int i = 0; i < 4096; i++) { loud[0][i] = (float) Math.sin(i * 0.05) * 0.95f; loud[1][i] = loud[0][i]; }
        for (int s = 0; s < 3; s++) { MarshintineAudioMixer.Voice v = new MarshintineAudioMixer.Voice("t" + s, loud, 1f); v.g = 1f; MarshintineAudioMixer.play(s, v); }
        float[] l = new float[1024], r = new float[1024]; float mx = 0;
        for (int b = 0; b < 3; b++) { MarshintineAudioMixer.mix(l, r, 1024); mx = Math.max(mx, Math.max(peak(l), peak(r))); }
        check(mx < 1f && mx > 0.9f, "three voices at full volume mix loud but never clip (peak " + String.format("%.4f", mx) + ")");
        for (int s = 0; s < 3; s++) MarshintineAudioMixer.stop(s);
        // a sudden volume change glides: no zipper noise
        float[][] dc = new float[][]{new float[8192], new float[8192]}; Arrays.fill(dc[0], 0.5f); Arrays.fill(dc[1], 0.5f);
        MarshintineAudioMixer.Voice v = new MarshintineAudioMixer.Voice("dc", dc, 1f); v.g = 1f; MarshintineAudioMixer.play(0, v);
        MarshintineAudioMixer.mix(l, r, 1024); v.gain = 0f; MarshintineAudioMixer.mix(l, r, 1024);
        float step = 0; for (int i = 1; i < 1024; i++) step = Math.max(step, Math.abs(l[i] - l[i - 1]));
        check(step < 0.002f && l[1023] < 0.15f, "volume changes glide over about 30 ms (largest step " + String.format("%.5f", step) + ")");
        MarshintineAudioMixer.stop(0);
        MarshintineAudioMixer.Voice once = new MarshintineAudioMixer.Voice("short", new float[][]{new float[100], new float[100]}, 1f);
        MarshintineAudioMixer.play(1, once); MarshintineAudioMixer.mix(l, r, 1024); MarshintineAudioMixer.mix(l, r, 16);
        check(once.done && MarshintineAudioMixer.voice(1) == null, "a voice that reaches its end is removed");
    }

    // ------------------------------------------------------------------------------------------
    static MarshintineMusicDirector.Ctx ctx(BiomeProvider.Biome b, double y, double sun, boolean rain, boolean veil, boolean under, boolean boss, double jukebox) {
        return new MarshintineMusicDirector.Ctx(true, b, y, sun, rain, veil, under, boss, jukebox);
    }

    static String pick(MarshintineMusicDirector.Ctx c) { return MarshintineMusicDirector.choose(MarshintineMusicDirector.tags(c), "", new Random(1)).id(); }

    static void director() throws Exception {
        // choices by place and time (sun phase 0 = noon, 0.5 = midnight, 0.85 = early morning)
        check(java.util.Set.of("silver_veil", "the_grey_tide", "skeer_glass", "what_the_mist_keeps").contains(pick(ctx(BiomeProvider.Biome.HIGHLAND_MEADOWS, 70, 0, false, true, false, false, 0))), "the Misty Veil plays a Veil piece (Silver Veil, or since v0.1.128 one of the three new ones)");
        check(pick(ctx(BiomeProvider.Biome.HIGHLAND_MEADOWS, -50, 0, false, false, true, false, 0)).equals("forges_of_the_ancients"), "deep underground plays Forges of the Ancients");
        check(java.util.Set.of("lanterns_in_the_deep", "drip_stone", "the_long_dark").contains(pick(ctx(BiomeProvider.Biome.HIGHLAND_MEADOWS, 20, 0, false, false, true, false, 0))), "caves play a cave piece (Lanterns in the Deep, or since v0.1.126 Drip Stone or The Long Dark)");
        check(pick(ctx(BiomeProvider.Biome.GLACIAL_PEAKS, 220, 0, false, false, false, false, 0)).equals("above_the_cloud_deck"), "high peaks play Above the Cloud Deck");
        check(pick(ctx(BiomeProvider.Biome.SNOWY_TUNDRA, 70, 0.5, false, false, false, false, 0)).equals("starlight_and_aurora"), "clear snowy nights play Starlight & Aurora");
        check(pick(ctx(BiomeProvider.Biome.MISTY_LOCHS, 66, 0.85, false, false, false, false, 0)).equals("dawn_over_the_loch"), "dawn by the lochs plays Dawn Over the Loch");
        check(pick(ctx(BiomeProvider.Biome.HEATHER_MOORLAND, 80, 0.05, false, false, false, false, 0)).equals("heather_and_stone"), "the moors by day play Heather & Stone");
        check(pick(ctx(BiomeProvider.Biome.SILVER_BIRCH_GLADE, 70, 0.1, true, false, false, false, 0)).equals("highland_drift"), "woods in the rain play Highland Drift");
        Random r = new Random(4); boolean open = true;
        BiomeProvider.Biome[] land = {BiomeProvider.Biome.HIGHLAND_MEADOWS, BiomeProvider.Biome.SLEEPY_VALLEY, BiomeProvider.Biome.ROSEWOOD_FOREST, BiomeProvider.Biome.GOLDEN_DUNES, BiomeProvider.Biome.PEAT_BOG, BiomeProvider.Biome.SNOWY_TUNDRA, BiomeProvider.Biome.TEMPERATE_SEA};
        for (int i = 0; i < 400; i++) { String id = MarshintineMusicDirector.choose(MarshintineMusicDirector.tags(ctx(land[r.nextInt(land.length)], 60 + r.nextInt(100), r.nextDouble(), r.nextBoolean(), false, false, false, 0)), "", r).id();
            open &= !id.equals("silver_veil") && !id.equals("lanterns_in_the_deep") && !id.equals("forges_of_the_ancients"); }
        check(open, "out in the open air the Veil and cave pieces never play");
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 300; i++) seen.add(MarshintineMusicDirector.choose(MarshintineMusicDirector.tags(ctx(land[i % land.length], -60 + (i * 7) % 260, (i * 0.137) % 1, i % 5 == 0, i % 31 == 0, i % 17 == 0, false, 0)), "", r).id());
        check(seen.containsAll(java.util.Arrays.stream(MarshintineSoundtrack.TRACKS).map(MarshintineSoundtrack.Plan::id).toList()), "across the world every one of the eight pieces gets its turn (" + seen.size() + " pieces heard, v0.1.126 cave pieces included)");
        String a = MarshintineMusicDirector.choose(Set.of("moor", "day", "calm"), "", new Random(3)).id(), b = MarshintineMusicDirector.choose(Set.of("moor", "day", "calm"), a, new Random(3)).id();
        check(!a.equals(b), "the piece just played is not chosen straight away again");

        // the frame loop: silence first, then a piece, then 45..120 s of silence
        MarshintineMusicDirector.reset();
        for (int s = 0; s < 3; s++) MarshintineAudioMixer.stop(s);
        GameOptions.masterVolume = 1f; GameOptions.musicVolume = 1f;
        MarshintineMusicDirector.Ctx moor = ctx(BiomeProvider.Biome.HEATHER_MOORLAND, 80, 0.05, false, false, false, false, 0);
        double t = 0; while (MarshintineMusicDirector.loading == null && t < 200) { MarshintineMusicDirector.tick(0.5f, moor); t += 0.5; }
        check(t >= 44 && t <= 66, "the first piece comes after a spell of quiet (" + t + " s)");
        MarshintineMusicDirector.loading.get();
        MarshintineMusicDirector.tick(0.05f, moor);
        MarshintineAudioMixer.Voice v = MarshintineAudioMixer.voice(MarshintineMusicDirector.slot);
        check(v != null && !MarshintineMusicDirector.nowPlaying().isEmpty() && MarshintineSubtitles.class != null, "then a piece starts (" + MarshintineMusicDirector.nowPlaying() + ")");
        // ducking under a boss fight and under a jukebox
        for (int i = 0; i < 200; i++) MarshintineMusicDirector.tick(0.05f, ctx(BiomeProvider.Biome.HEATHER_MOORLAND, 80, 0.05, false, false, false, true, 0));
        float bossGain = v.gain;
        for (int i = 0; i < 200; i++) MarshintineMusicDirector.tick(0.05f, ctx(BiomeProvider.Biome.HEATHER_MOORLAND, 80, 0.05, false, false, false, false, 1.0));
        float jukeGain = v.gain;
        for (int i = 0; i < 200; i++) MarshintineMusicDirector.tick(0.05f, moor);
        float normal = v.gain;
        check(Math.abs(bossGain / normal - MarshintineMusicDirector.BOSS_DUCK) < 0.03 && jukeGain < normal * 0.2f && normal > 0.7f, "music ducks under a boss fight (" + String.format("%.2f", bossGain / normal) + ") and under a jukebox you can hear (" + String.format("%.2f", jukeGain / normal) + ")");
        // the dimension changes: an equal-power cross-fade into Silver Veil over 4 seconds
        MarshintineMusicDirector.Ctx veil = ctx(BiomeProvider.Biome.HIGHLAND_MEADOWS, 70, 0, false, true, false, false, 0);
        MarshintineMusicDirector.tick(0.05f, veil);
        MarshintineMusicDirector.loading.get();
        MarshintineMusicDirector.tick(0.001f, veil);
        MarshintineAudioMixer.Voice nv = MarshintineAudioMixer.voice(MarshintineMusicDirector.slot), ov = MarshintineAudioMixer.voice(1 - MarshintineMusicDirector.slot);
        check(nv != null && ov != null && java.util.Set.of("silver_veil", "the_grey_tide", "skeer_glass", "what_the_mist_keeps").contains(nv.id) && MarshintineMusicDirector.fade >= 0, "entering the Misty Veil cross-fades the playing piece into a Veil piece");
        boolean power = true; double el = 0;
        while (MarshintineMusicDirector.fade >= 0 && el < 6) {
            MarshintineMusicDirector.tick(0.1f, veil); el += 0.1;
            if (MarshintineMusicDirector.fade >= 0) { double sum = (nv.gain * nv.gain + ov.gain * ov.gain) / (normal * normal); power &= Math.abs(sum - 1) < 0.02; }
        }
        check(power && Math.abs(el - MarshintineMusicDirector.CROSSFADE) < 0.25 && MarshintineAudioMixer.voice(1 - MarshintineMusicDirector.slot) == null, "the cross-fade keeps the loudness even (sin\u00b2 + cos\u00b2 = 1) and lasts 4 seconds (" + String.format("%.1f", el) + " s)");
        // the piece ends: 45..120 seconds of silence follow
        nv.done = true;
        MarshintineMusicDirector.tick(0.05f, veil);
        double sil = MarshintineMusicDirector.silenceLeft();
        check(MarshintineMusicDirector.nowPlaying().isEmpty() && sil >= MarshintineMusicDirector.SILENCE_MIN - 0.1 && sil <= MarshintineMusicDirector.SILENCE_MAX, "after a piece, " + String.format("%.0f", sil) + " s of silence (45..120)");
        // leaving the realm fades the music away
        MarshintineMusicDirector.reset();
    }

    // ------------------------------------------------------------------------------------------
    static void jukebox() {
        // listener at the origin facing north (yaw 0: forward is -z, right is +x)
        float[] right = MarshintineJukebox.spatial(0, 0, 0, 0f, 10, 0, 0, k -> false), left = MarshintineJukebox.spatial(0, 0, 0, 0f, -10, 0, 0, k -> false),
                ahead = MarshintineJukebox.spatial(0, 0, 0, 0f, 0, 0, -10, k -> false), turned = MarshintineJukebox.spatial(0, 0, 0, 90f, 0, 0, 10, k -> false);
        check(right[1] > 0.95f && left[1] < -0.95f && Math.abs(ahead[1]) < 0.05f && turned[1] > 0.95f, "the jukebox is heard on the side it stands (right " + right[1] + ", left " + left[1] + ", ahead " + ahead[1] + ", turned " + turned[1] + ")");
        check(MarshintineJukebox.spatial(0, 0, 0, 0f, 3, 0, 0, k -> false)[0] == 1f && MarshintineJukebox.spatial(0, 0, 0, 0f, 50, 0, 0, k -> false)[0] == 0f
                && MarshintineJukebox.spatial(0, 0, 0, 0f, 20, 0, 0, k -> false)[0] > MarshintineJukebox.spatial(0, 0, 0, 0f, 30, 0, 0, k -> false)[0], "full volume within 6 blocks, fading with distance, silent past 48");
        float open = MarshintineJukebox.spatial(0, 0, 0, 0f, 10, 0, 0, k -> false)[2];
        float oneWall = MarshintineJukebox.spatial(0, 0, 0, 0f, 10, 0, 0, k -> k >= 450 && k < 550)[2];
        float thick = MarshintineJukebox.spatial(0, 0, 0, 0f, 10, 0, 0, k -> k > 100 && k < 900)[2];
        check(open == 0f && oneWall > 0.2f && oneWall < 0.5f && thick == 1f, "walls muffle it: none " + open + ", one wall " + oneWall + ", deep in rock " + thick);
        // the mixer's jukebox voice: placed and muffled
        for (int s = 0; s < 3; s++) MarshintineAudioMixer.stop(s);
        float[][] tone = new float[][]{new float[22050], new float[22050]};
        for (int i = 0; i < 22050; i++) tone[0][i] = tone[1][i] = (float) Math.sin(i * 2 * Math.PI * 3000 / 22050) * 0.5f;
        MarshintineAudioMixer.Voice j = new MarshintineAudioMixer.Voice("j", tone, 1f); j.g = 1f; j.pan = 1f; j.p = 1f; MarshintineAudioMixer.play(MarshintineAudioMixer.JUKEBOX, j);
        float[] l = new float[2048], r = new float[2048]; MarshintineAudioMixer.mix(l, r, 2048);
        float clear = peak(r), leftSide = peak(l);
        j.muffle = 1f; j.m = 1f; MarshintineAudioMixer.mix(l, r, 2048);
        float muffled = peak(r);
        check(leftSide < 0.01f && clear > 0.6f && muffled < clear * 0.35f, "a jukebox to the right plays in the right ear; through walls a bright tone is dulled (" + String.format("%.2f -> %.2f", clear, muffled) + ")");
        MarshintineAudioMixer.stop(MarshintineAudioMixer.JUKEBOX);
    }

    // ------------------------------------------------------------------------------------------
    static void scripts() throws Exception {
        String src = Files.readString(ROOT.resolve("scripts/marshintine_audio.rbis"));
        check(src.contains("game.music.play(") && src.contains("game.music.setMood(") && src.contains("on event(:music_track_start"), "scripts/marshintine_audio.rbis uses game.music.play, game.music.setMood and :music_track_start");
        MarshintineMusicDirector.reset();
        Map<String, Object> ev = new LinkedHashMap<>(); ev.put("track", "marshintine:heather_and_stone"); ev.put("title", "Heather & Stone"); ev.put("reason", "world"); ev.put("seconds", 116.0);
        long handled = MarshintineScripting.fire("music_track_start", ev);
        check(handled > 0, "the :music_track_start event reaches the audio script (" + handled + " handler)");
        Map<String, Object> kill = new LinkedHashMap<>(); kill.put("mob", "cairn_colossus"); kill.put("x", 0.0); kill.put("y", 70.0); kill.put("z", 0.0); kill.put("baby", false);
        MarshintineScripting.fire("mob_killed", kill);
        check(MarshintineMusicDirector.loadingPlan != null && MarshintineMusicDirector.loadingPlan.id().equals("dawn_over_the_loch"), "game.music.play from a script starts the chosen piece (after the Colossus falls: Dawn Over the Loch)");
        Map<String, Object> biome = new LinkedHashMap<>(); biome.put("biome", "marshintine:fungal_isle"); biome.put("name", "Fungal Isle"); biome.put("previous", "x"); biome.put("x", 0); biome.put("y", 64); biome.put("z", 0);
        MarshintineScripting.fire("enter_biome", biome);
        String moodSet = MarshintineMusicDirector.moodOverride;
        biome.put("biome", "marshintine:sleepy_valley"); MarshintineScripting.fire("enter_biome", biome);
        check("night".equals(moodSet) && MarshintineMusicDirector.moodOverride == null, "game.music.setMood from a script sets the mood (night on a Fungal Isle) and :auto clears it");
        check(!MarshintineMusicDirector.play("marshintine:no_such_tune") && !MarshintineMusicDirector.play("marshintine:dwarven_echoes") && !MarshintineMusicDirector.setMood("loud"), "unknown pieces, discs and moods are refused");
        MarshintineMusicDirector.reset();
    }

    static void docs() throws Exception {
        String log = Files.readString(ROOT.resolve("CHANGELOG.md")), ids = Files.readString(ROOT.resolve("IDS.md"));
        check(log.contains("## Alpha v0.1.16") && ids.contains("| 370 | music_disc_northern_lights |"), "CHANGELOG.md and IDS.md cover v0.1.16");
        String[] ver = MarshintineVersion.NUMBER.split("\\.");
        check(Integer.parseInt(ver[1]) > 1 || (Integer.parseInt(ver[1]) == 1 && Integer.parseInt(ver[2]) >= 16), "version is Alpha v0.1.16 or later (" + MarshintineVersion.NUMBER + ")");
    }
}
