package xyz.etworks.marshintine;

import java.util.List;

/** v0.1.65: the title screen. Music of its own in the menus, and a panorama that looks across a glen. */
public class V0165TitleScreenTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static MarshintineMusicDirector.Ctx ctx(boolean inGame) {
        return new MarshintineMusicDirector.Ctx(inGame, BiomeProvider.Biome.HEATHER_MOORLAND, 80, 0.05, false, false, false, false, 0);
    }

    public static void main(String[] a) throws Exception {
        // ---- menu music ----
        MarshintineMusicDirector.reset();
        for (int s = 0; s < 3; s++) MarshintineAudioMixer.stop(s);
        GameOptions.masterVolume = 1f; GameOptions.musicVolume = 1f;
        MarshintineMusicDirector.menus = true;
        double t = 0;
        while (MarshintineMusicDirector.loading == null && t < 30) { MarshintineMusicDirector.tick(0.5f, ctx(false)); t += 0.5; }
        check(MarshintineMusicDirector.loading != null && t <= 6, "the title screen starts a piece after a short pause (" + t + " s)");
        MarshintineMusicDirector.loading.get();
        MarshintineMusicDirector.tick(0.05f, ctx(false));
        String menuPiece = MarshintineMusicDirector.nowPlaying();
        MarshintineAudioMixer.Voice v = MarshintineAudioMixer.voice(MarshintineMusicDirector.slot);
        check(!menuPiece.isEmpty() && v != null && v.gain > 0.1f, "and it is audible on the title screen (" + menuPiece + ")");
        MarshintineSoundtrack.Plan p = MarshintineSoundtrack.track(menuPiece);
        List<String> tags = p == null ? List.of() : List.of(p.tags());
        check(p != null && !tags.contains("cave") && !tags.contains("deep") && !tags.contains("veil") && !tags.contains("hollow"),
                "the menus play an open-air piece, never a cave, Veil or Hollow one");
        // into a realm: the menu piece stops and the world's music follows after quiet
        MarshintineMusicDirector.menus = false;
        MarshintineMusicDirector.tick(0.05f, ctx(true));
        check(MarshintineMusicDirector.nowPlaying().isEmpty() && MarshintineMusicDirector.silenceLeft() >= 19, "entering a realm stops the menu piece (" + MarshintineMusicDirector.silenceLeft() + " s of quiet)");
        // back out to the title: quiet, then menu music again
        MarshintineMusicDirector.menus = true;
        t = 0;
        while (MarshintineMusicDirector.loading == null && MarshintineMusicDirector.nowPlaying().isEmpty() && t < 30) { MarshintineMusicDirector.tick(0.5f, ctx(false)); t += 0.5; }
        check(t <= 6, "leaving a realm brings the menu music back (" + t + " s)");
        // while a realm loads (menus false and not in game): nothing plays
        MarshintineMusicDirector.menus = false;
        for (int i = 0; i < 10; i++) MarshintineMusicDirector.tick(0.1f, ctx(false));
        MarshintineAudioMixer.Voice w = MarshintineAudioMixer.voice(MarshintineMusicDirector.slot);
        check(w == null || w.gain == 0f, "while a realm loads the music is silent");

        // ---- the panorama ----
        for (long[] spec : new long[][]{{20261220L, 0, 0}, {12345L, 0, 0}, {987654321L, 300, -200}, {42L, 0, 0}}) {
            MarshintinePanoramaWorld.OVERRIDE = spec;
            MarshintinePanoramaWorld pw = new MarshintinePanoramaWorld(); pw.keepWorld = true;
            long t0 = System.nanoTime();
            pw.build(List.of());
            double secs = (System.nanoTime() - t0) / 1e9;
            int x = pw.cx * 16 + 8, z = pw.cz * 16 + 8;
            check(pw.ready() && Math.hypot(x - spec[1], z - spec[2]) <= 384 + 24, "seed " + spec[0] + ": the view is near the realm's spawn (" + x + ", " + z + ")");
            int ground = pw.world.highestBlockIfLoaded(x, z);
            int blocked = 0, total = 0;
            for (int k = 0; k < 16; k++) for (int d : new int[]{20, 40}) {
                double ang = k * Math.PI / 8;
                int h = pw.world.highestBlockIfLoaded(x + (int) (Math.cos(ang) * d), z + (int) (Math.sin(ang) * d));
                total++; if (h > pw.eyeY) blocked++;
            }
            check(blocked * 4 <= total, "seed " + spec[0] + ": an open view, little higher than the camera within 40 blocks (" + blocked + " of " + total + ")");
            check(pw.eyeY - ground >= 5 && pw.eyeY - ground <= 40, "seed " + spec[0] + ": the camera is a little above the ground (" + (pw.eyeY - ground) + " blocks), not high in the sky");
            int land = 0, all = 0;
            for (int k = 0; k < 16; k++) {
                double ang = k * Math.PI / 8;
                int h = pw.world.highestBlockIfLoaded(x + (int) (Math.cos(ang) * 140), z + (int) (Math.sin(ang) * 140));
                all++; if (h != Integer.MIN_VALUE) land++;
            }
            check(land == all, "seed " + spec[0] + ": there is land out to the fog (140 blocks) all round");
            check(secs < 12, "seed " + spec[0] + ": built in " + String.format("%.1f", secs) + " s");
        }
        MarshintinePanoramaWorld.OVERRIDE = null;
        System.out.println(fails == 0 ? "ALL V0165 CHECKS PASSED (" + n + ")" : fails + " of " + n + " V0165 CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
