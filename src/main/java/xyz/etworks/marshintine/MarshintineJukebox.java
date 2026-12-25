package xyz.etworks.marshintine;

/**
 * The Highland Jukebox (block 60) takes music discs (Alpha v0.1.12). The disc inside is kept in the block's state
 * (meta 1-4 = discs 313-316), so it is saved with the realm and comes back out when the jukebox is broken.
 * <ul>
 *   <li>Right-click with a disc: puts it in and plays it (the tune fades with distance).</li>
 *   <li>Right-click a jukebox holding a disc: takes the disc out (it pops onto the top) and stops the tune.</li>
 *   <li>Right-click an empty jukebox with anything else: the old ballad, as before.</li>
 * </ul>
 */
public final class MarshintineJukebox {
    private MarshintineJukebox() {}

    public static final int JUKEBOX = 60;

    /** The disc item stored in a jukebox's state, or 0 (pure). */
    public static int discIn(int meta) {
        if (meta >= 1 && meta <= MarshintineMusic.DISC_COUNT) return MarshintineMusic.FIRST_DISC + meta - 1;
        if (meta >= 5 && meta < 5 + MarshintineMusic.PIANO_DISC_COUNT) return MarshintineMusic.FIRST_PIANO_DISC + meta - 5;   // v0.1.16 piano discs
        if (meta >= 12 && meta < 12 + MarshintineMusic.HOLLOW_DISC_COUNT) return MarshintineMusic.FIRST_HOLLOW_DISC + meta - 12;   // v0.1.52 Hollow discs (11 stays empty)
        if (meta >= 15 && meta < 15 + MarshintineMusic.SKY_DISC_COUNT) return MarshintineMusic.FIRST_SKY_DISC + meta - 15;   /* v0.1.114 Sky discs */
        if (meta >= 19 && meta < 19 + MarshintineMusic.DEEP_DISC_COUNT) return MarshintineMusic.FIRST_DEEP_DISC + meta - 19;   /* v0.1.126 deep discs */
        return 0;
    }
    /** The state that holds a disc item (pure). */
    public static int metaFor(int disc) {
        if (MarshintineMusic.disc(disc) != null) return disc - MarshintineMusic.FIRST_DISC + 1;
        if (MarshintineMusic.pianoDisc(disc) != null) return disc - MarshintineMusic.FIRST_PIANO_DISC + 5;
        if (MarshintineMusic.hollowDisc(disc) != null) return disc - MarshintineMusic.FIRST_HOLLOW_DISC + 12;
        if (MarshintineMusic.skyDisc(disc) != null) return disc - MarshintineMusic.FIRST_SKY_DISC + 15;   /* v0.1.114 */
        if (MarshintineMusic.deepDisc(disc) != null) return disc - MarshintineMusic.FIRST_DEEP_DISC + 19;   /* v0.1.126 */
        return 0;
    }

    /**
     * Where the playing jukebox sits for the listener (v0.1.16): {gain, pan, muffle}. Gain falls with distance (full within
     * 6 blocks, silent past 48); pan is the side it is on (-1 left .. 1 right, from the way the player faces); muffle grows
     * with each solid block between them (0 open .. 1 behind three or more walls). Pure, so tests can check it.
     */
    public static float[] spatial(double lx, double ly, double lz, float yawDeg, double sx, double sy, double sz, java.util.function.IntPredicate solidBetween) {
        double dx = sx - lx, dy = sy - ly, dz = sz - lz, dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double yr = Math.toRadians(yawDeg), rx = Math.cos(yr), rz = Math.sin(yr);   // the listener's right
        double hl = Math.sqrt(dx * dx + dz * dz);
        float pan = hl < 1e-6 ? 0f : (float) Math.max(-1, Math.min(1, (dx * rx + dz * rz) / hl));
        int walls = 0, steps = (int) Math.ceil(dist * 4);
        for (int i = 1; i < steps; i++) {   // sample the line between them four times per block
            double t = i / (double) steps;
            if (solidBetween.test((int) Math.round(t * 1000))) walls++;
        }
        return new float[]{(float) MarshintineMusic.attenuation(dist), pan, Math.min(1f, walls / 4f / 3f)};
    }

    /** Updates the jukebox voice from the player's place and the world (called every frame). Returns how audible it is (0..1). */
    public static double updateSpatial(MarshintineGameApp app) {
        MarshintineAudioMixer.Voice v = MarshintineAudioMixer.voice(MarshintineAudioMixer.JUKEBOX);
        if (!MarshintineMusic.discPlaying()) return 0;
        if (v != null && v.done) { MarshintineMusic.stopDisc(); return 0; }
        int x = MarshintineMusic.discX, y = MarshintineMusic.discY, z = MarshintineMusic.discZ;
        if (distance(app, x, y, z) > 1e8) { if (v != null) v.gain = 0f; return 0; }
        double lx = app.px, ly = app.py + 1.6, lz = app.pz, sx = x + 0.5, sy = y + 0.5, sz = z + 0.5;
        float[] s = spatial(lx, ly, lz, app.yaw, sx, sy, sz, k -> {
            double t = k / 1000.0; int bx = (int) Math.floor(lx + (sx - lx) * t), by = (int) Math.floor(ly + (sy - ly) * t), bz = (int) Math.floor(lz + (sz - lz) * t);
            if (bx == x && by == y && bz == z) return false;
            return MarshintineMeshBuilder.isCutOccluder(app.chunkWorld.getBlockIfLoaded(bx, by, bz));
        });
        if (v != null) { v.gain = s[0] * GameOptions.masterVolume * GameOptions.musicVolume; v.pan = s[1]; v.muffle = s[2]; }
        return s[0] * (1 - 0.5 * s[2]);
    }

    static double distance(MarshintineGameApp app, int x, int y, int z) {
        BetaMenuSystem.Screen s = app.menu.screen;
        if (s == BetaMenuSystem.Screen.TITLE || s == BetaMenuSystem.Screen.SELECT_REALM || s == BetaMenuSystem.Screen.CREATE_REALM) return 1e9;   // on the title screen: silent
        if (app.chunkWorld == null || app.chunkWorld.getBlockIfLoaded(x, y, z) != JUKEBOX) return 1e9;
        double dx = app.px - (x + 0.5), dy = app.py + 1.5 - (y + 0.5), dz = app.pz - (z + 0.5);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static void use(MarshintineGameApp app, int x, int y, int z) {
        int meta = app.chunkWorld.getMeta(x, y, z), inside = discIn(meta);
        if (inside != 0) {
            app.chunkWorld.setMeta(x, y, z, 0);
            if (MarshintineMusic.playingAt(x, y, z)) MarshintineMusic.stopDisc();
            app.drops.add(new MarshintineGameApp.ItemDrop(inside, x + 0.5, y + 1.1, z + 0.5));
            app.chat.addMessage("TOOK OUT: " + MarshintineMusic.discTitle(inside).toUpperCase());
            return;
        }
        int held = app.menu.invIds[app.selectedSlot];
        String title = MarshintineMusic.discTitle(held);
        if (title != null && app.menu.invCounts[app.selectedSlot] > 0) {
            app.consumeHeld();
            app.chunkWorld.setMeta(x, y, z, metaFor(held));
            MarshintineMusic.playDisc(held, x, y, z, () -> distance(app, x, y, z));
            app.chat.addMessage("NOW PLAYING: " + title.toUpperCase());
            { MarshintineSoundtrack.Plan pl = MarshintineMusic.planDisc(held); java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
              ev.put("disc", held); ev.put("title", title); ev.put("track", pl != null ? "marshintine:" + pl.id() : "marshintine:disc_" + held);
              MarshintineScripting.fire("disc_played", ev); }   /* v0.1.133: discs count towards the Compendium's music too */
            return;
        }
        SoundEngine.playHighlandMelody();
        app.chat.addMessage("NOW PLAYING: LOCH LOMOND BALLAD (PUT IN A MUSIC DISC FOR MORE)");
    }

    /** A broken jukebox drops its disc and falls silent. */
    static void onBroken(MarshintineGameApp app, int meta, int x, int y, int z) {
        int inside = discIn(meta);
        if (MarshintineMusic.playingAt(x, y, z)) MarshintineMusic.stopDisc();
        if (inside != 0) app.drops.add(new MarshintineGameApp.ItemDrop(inside, x + 0.5, y + 0.4, z + 0.5));
    }
}
