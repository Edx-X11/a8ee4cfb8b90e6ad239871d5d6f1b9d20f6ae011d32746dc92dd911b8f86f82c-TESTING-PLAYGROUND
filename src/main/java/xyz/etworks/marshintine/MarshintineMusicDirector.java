package xyz.etworks.marshintine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The music director (Alpha v0.1.16) decides when music plays and which piece. Like the best sandbox soundtracks it is
 * mostly quiet: one piece, then 45 to 120 seconds of silence, then another chosen for where you are and what the world
 * is doing:
 * <ul>
 *   <li>The Misty Veil: <i>Silver Veil</i>. Deep underground (below Y -20): <i>Forges of the Ancients</i>; other caves:
 *       <i>Lanterns in the Deep</i>.</li>
 *   <li>Peaks above Y 150, glaciers and snowy crags: <i>Above the Cloud Deck</i>. Clear nights: <i>Starlight &amp;
 *       Aurora</i>. Dawn, lochs, rivers and coasts: <i>Dawn Over the Loch</i>. Moors, crags and valleys: <i>Heather &amp;
 *       Stone</i>. Woods, glades and rain: <i>Highland Drift</i>.</li>
 * </ul>
 * Each piece has tags and the context scores them; the last piece played is avoided. When you change realm or
 * dimension the playing piece cross-fades into the right one over 4 seconds (equal power: the loudness stays even
 * through the fade). Music ducks under a boss fight and under a jukebox you can hear. Scripts can call
 * {@code game.music.play(id)} and {@code game.music.set_mood(mood)}; every start fires {@code :music_track_start}.
 */
public final class MarshintineMusicDirector {
    private MarshintineMusicDirector() {}

    public static final double SILENCE_MIN = 45, SILENCE_MAX = 120, CROSSFADE = 4.0;
    public static final float BOSS_DUCK = 0.25f, MUSIC_LEVEL = 0.8f;

    /** What the game tells the director each frame. */
    public record Ctx(boolean inGame, BiomeProvider.Biome biome, double y, double sunPhase, boolean rain, boolean veil, boolean underground,
                      boolean boss, double jukebox) {
        /** 1 at noon, 0 at midnight. */
        double day() { return Math.cos(sunPhase * Math.PI * 2.0) * 0.5 + 0.5; }
        boolean dawn() { double d = day(); return d > 0.3 && d < 0.65 && Math.sin(sunPhase * Math.PI * 2.0) < 0; }
    }

    // ---- state (game thread) ----
    static double silence = 50;          // seconds of quiet left before the next piece
    static String current = "", last = "", moodOverride = null, pendingReason = "";
    static int slot = MarshintineAudioMixer.MUSIC_A;
    static double fade = -1;             // cross-fade progress (seconds), -1 when not fading
    static float duck = 1f;
    static boolean lastVeil, wasInGame;
    static CompletableFuture<float[][]> loading;
    static MarshintineSoundtrack.Plan loadingPlan;
    static final Random RNG = new Random();
    private static final ExecutorService RENDER = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "marsh-music-render"); t.setDaemon(true); return t; });
    private static final Map<String, float[][]> CACHE = new LinkedHashMap<>(4, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, float[][]> e) { return size() > 3; }
    };

    /** v0.1.65: set by the game each frame: a menu (the title, realm list, options) is open and no realm is loading. */
    public static volatile boolean menus;
    /** v0.1.132: set by the game: the camera is under water, so the music goes dull and a little quieter. */
    public static volatile boolean underwater;
    static String toast = ""; static double toastTime = -1;
    public static final double TOAST_SECONDS = 6;
    /** v0.1.132: the title of the piece that just began, for the small "now playing" line. */
    public static String toastTitle() { return toast; }
    /** 0..1: fades in over half a second, holds, fades out over the last two seconds. */
    public static float toastAlpha() {
        if (toastTime < 0) return 0f;
        double t = toastTime;
        return (float) Math.max(0, Math.min(1, Math.min(t / 0.5, (TOAST_SECONDS - t) / 2.0)));
    }
    static boolean inMenus;
    /** What the menus play: the title's golden hour over a loch. */
    static final java.util.Set<String> MENU_TAGS = java.util.Set.of("dawn", "water", "moor", "calm");

    static void stopAll() {
        for (int s = 0; s < 2; s++) MarshintineAudioMixer.stop(s);
        current = ""; loading = null; loadingPlan = null; fade = -1;
    }

    public static void reset() { silence = 45 + RNG.nextDouble() * 20; current = ""; last = ""; moodOverride = null; fade = -1; loading = null; loadingPlan = null; for (int s = 0; s < 2; s++) MarshintineAudioMixer.stop(s); }

    /** The current piece's id, or "" in silence. */
    public static String nowPlaying() { return current; }
    public static double silenceLeft() { return silence; }

    // ------------------------------------------------------------------------------------------
    // Choosing
    // ------------------------------------------------------------------------------------------

    /** The context's tags (also the moods scripts may set). */
    /** v0.1.23: the Hollow's biome tag ("mouldfen", "sporewood", "gloomcap", "barrens", "spires", or "warden" near it) while the player is there, else null. */
    public static volatile String hollow;
    /** v0.1.114: true while the player is in the Sky (its own soundtrack plays there and nowhere else). */
    public static volatile boolean sky;

    public static java.util.Set<String> tags(Ctx c) {
        java.util.Set<String> t = new java.util.HashSet<>();
        String h = hollow;
        if (h != null) { t.add("hollow"); t.add(h); return t; }
        if (c.veil()) { t.add("veil"); return t; }
        if (sky) { t.add("sky"); t.add(c.day() < 0.35 ? "night" : "day"); t.add("calm"); return t; }   /* v0.1.114 */
        if (c.underground()) { t.add(c.y() < -20 ? "deep" : "cave"); if (c.y() < -20) t.add("dwarven"); return t; }
        BiomeProvider.Biome b = c.biome();
        if (c.y() > 150 || b == BiomeProvider.Biome.GLACIAL_PEAKS || b == BiomeProvider.Biome.SNOWY_CRAGS) t.add("high");
        if (b != null && b.cold()) t.add("snow");
        if (c.day() < 0.35) t.add("night"); else t.add("day");
        if (c.dawn()) t.add("dawn");
        if (c.rain()) t.add("rain");
        if (b != null) switch (b) {
            case MISTY_LOCHS, VALLEY_RIVER, FROZEN_RIVER, SNOWY_SHORE, BASALT_CAUSEWAY, PEAT_BOG -> t.add("water");
            case HEATHER_MOORLAND, WINDSWEPT_CRAGS, SLEEPY_VALLEY, HIGHLAND_MEADOWS, GOLDEN_DUNES -> t.add("moor");
            case ROSEWOOD_FOREST, AUTUMN_WOODS, REDWOOD_FOREST, OLD_GROWTH_WOODLAND, SILVER_BIRCH_GLADE, MOSSY_TANGLEWOOD, SNOWY_WOODLAND -> t.add("forest");
            default -> { if (b.ocean) { t.add("water"); t.add("sea"); } }   /* v0.1.130 "sea" lets the ambience pick surf */
        }
        t.add("calm");
        return t;
    }

    /** The best piece for these tags (the last one played is avoided unless nothing else fits). Pure apart from rng. */
    public static MarshintineSoundtrack.Plan choose(java.util.Set<String> tags, String avoid, Random rng) {
        MarshintineSoundtrack.Plan best = null; double bestScore = -1;
        java.util.List<MarshintineSoundtrack.Plan> all = new java.util.ArrayList<>(java.util.List.of(MarshintineSoundtrack.TRACKS));
        all.addAll(java.util.List.of(MarshintineSoundtrack.HOLLOW));   // v0.1.23
        all.addAll(java.util.List.of(MarshintineSoundtrack.SKY));   /* v0.1.114 */
        all.addAll(java.util.List.of(MarshintineSoundtrack.DEPTHS));   /* v0.1.126 the caves and the deep */
        all.addAll(java.util.List.of(MarshintineSoundtrack.VEIL));   /* v0.1.128 the Misty Veil */
        all.addAll(java.util.List.of(MarshintineSoundtrack.NIGHTS));   /* v0.1.129 Highland nights */
        for (MarshintineSoundtrack.Plan p : all) {
            double s = 0;
            for (String tg : p.tags()) if (tags.contains(tg)) s += tg.equals("veil") || tg.equals("deep") || tg.equals("cave") || tg.equals("high") || tg.equals("hollow") ? 10 : tg.equals("calm") ? 0.5 : 3;
            java.util.List<String> pt = java.util.Arrays.asList(p.tags());
            boolean special = pt.contains("veil") || pt.contains("cave") || pt.contains("deep") || pt.contains("hollow");
            if (tags.contains("hollow") && !pt.contains("hollow")) s = -2;   // nothing from the Highlands plays in the Hollow
            if (tags.contains("sky") != pt.contains("sky")) s = -2;   /* v0.1.114: the Sky has its own music, and keeps it */
            if (pt.contains("cathedral") && !tags.contains("cathedral")) s = -1;   // v0.1.37: Vespers belongs to the cathedral alone
            if (pt.contains("capital") && !tags.contains("capital")) s = -1;       // v0.1.52: and Ardcraig's waltz to the city
            if (pt.contains("regent") && !tags.contains("regent")) s = -1;         // v0.1.52: the court only while the Regent fights
            if (special && s < 10) s = -1;   // the Veil and underground pieces never play in the open air
            if (pt.contains("nightfall") && !tags.contains("night")) s = -1;   /* v0.1.129: the night pieces wait for dark */
            if (p.id().equals(avoid)) s -= 5;   // not the same piece twice running, unless nothing else fits
            s += rng.nextDouble() * 0.9;      // a little variety between close scores
            if (s > bestScore) { bestScore = s; best = p; }
        }
        return best;
    }

    static java.util.Set<String> moodTags(String mood) {
        java.util.Set<String> t = new java.util.HashSet<>();
        switch (mood) {
            case "dawn" -> { t.add("dawn"); t.add("water"); }
            case "night" -> { t.add("night"); t.add("snow"); }
            case "deep" -> { t.add("deep"); t.add("dwarven"); }
            case "cave" -> t.add("cave");
            case "veil" -> t.add("veil");
            case "hollow" -> t.add("hollow");   // v0.1.23
            case "high" -> t.add("high");
            case "forest", "rain" -> { t.add("forest"); t.add("rain"); }
            default -> { t.add("moor"); t.add("day"); }   // "calm" and anything else
        }
        return t;
    }

    public static final String[] MOODS = {"auto", "calm", "dawn", "night", "forest", "rain", "high", "cave", "deep", "veil", "hollow"};

    // ------------------------------------------------------------------------------------------
    // Script hooks (game.music.*)
    // ------------------------------------------------------------------------------------------

    /** Starts a piece now (cross-fading over anything playing). Returns false for an unknown id. */
    public static boolean play(String id) {
        MarshintineSoundtrack.Plan p = MarshintineSoundtrack.track(id == null ? "" : id.replace("marshintine:", ""));
        if (p == null || java.util.Arrays.asList(MarshintineSoundtrack.DISCS).contains(p)) return false;
        begin(p, "script");
        return true;
    }

    /** Sets the mood the director chooses for ("auto" or null returns to following the world). */
    public static boolean setMood(String mood) {
        if (mood == null || mood.equals("auto")) { moodOverride = null; return true; }
        if (!java.util.Arrays.asList(MOODS).contains(mood)) return false;
        moodOverride = mood; return true;
    }

    static void begin(MarshintineSoundtrack.Plan p, String reason) {
        loadingPlan = p; pendingReason = reason;
        synchronized (CACHE) { float[][] c = CACHE.get(p.id()); if (c != null) { loading = CompletableFuture.completedFuture(c); return; } }
        loading = CompletableFuture.supplyAsync(() -> { float[][] a = MarshintineSoundtrack.render(p); synchronized (CACHE) { CACHE.put(p.id(), a); } return a; }, RENDER);
    }

    // ------------------------------------------------------------------------------------------
    // The frame tick
    // ------------------------------------------------------------------------------------------

    /** Called every frame on the game thread. */
    public static void tick(float dt, Ctx c) {
        float base = MUSIC_LEVEL * GameOptions.masterVolume * GameOptions.musicVolume;
        float duckTarget = (c.boss() ? BOSS_DUCK : 1f) * (float) (1.0 - 0.85 * Math.max(0, Math.min(1, c.jukebox())));
        duck += (duckTarget - duck) * Math.min(1f, dt * 1.5f);
        if (!c.inGame()) {
            // v0.1.65: the title screen and menus have music of their own, a calm golden-hour piece after a short pause
            // (leaving a realm stops its piece first); while a realm loads it is quiet
            if (wasInGame) { stopAll(); silence = 2.5 + RNG.nextDouble() * 2; }
            wasInGame = false; lastVeil = c.veil();
            if (!menus) {
                for (int s = 0; s < 2; s++) { MarshintineAudioMixer.Voice v = MarshintineAudioMixer.voice(s); if (v != null) v.gain = 0f; }
                return;
            }
            if (!inMenus && current.isEmpty()) silence = Math.min(silence, 2.5 + RNG.nextDouble() * 2);   // the game just opened
            inMenus = true;
        } else {
            if (inMenus) { stopAll(); silence = 20 + RNG.nextDouble() * 20; inMenus = false; }   // into a realm: the world's music takes over
            wasInGame = true;
        }
        // the realm or dimension changed while a piece plays: cross-fade into the fitting one
        if (c.inGame() && c.veil() != lastVeil) { lastVeil = c.veil(); if (!current.isEmpty()) begin(choose(tags(c), current, RNG), "realm"); }
        // a piece finished rendering: start it (cross-fading if another is playing)
        if (loading != null && loading.isDone()) {
            float[][] pcm = loading.getNow(null);
            MarshintineSoundtrack.Plan p = loadingPlan;
            loading = null;
            if (pcm != null && p != null) start(p, pcm, base * duck);
        }
        MarshintineAudioMixer.Voice cur = MarshintineAudioMixer.voice(slot), old = MarshintineAudioMixer.voice(1 - slot);
        if (fade >= 0) {   // equal-power cross-fade: cos for the old, sin for the new
            fade += dt;
            double t = Math.min(1, fade / CROSSFADE);
            if (cur != null) cur.gain = (float) (base * duck * Math.sin(t * Math.PI / 2));
            if (old != null) old.gain = (float) (base * duck * Math.cos(t * Math.PI / 2));
            if (t >= 1) { fade = -1; MarshintineAudioMixer.stop(1 - slot); }
        } else if (cur != null) cur.gain = base * duck;
        float muffle = underwater ? 0.85f : 0f;   /* v0.1.132 */
        if (cur != null) cur.muffle = muffle;
        if (old != null) old.muffle = muffle;
        if (toastTime >= 0) { toastTime += dt; if (toastTime > TOAST_SECONDS) toastTime = -1; }
        if (cur != null && (cur.done || cur.secondsLeft() <= 0)) {   // finished: silence, then the next
            MarshintineAudioMixer.stop(slot);
            last = current; current = "";
            silence = inMenus ? 15 + RNG.nextDouble() * 15 : SILENCE_MIN + RNG.nextDouble() * (SILENCE_MAX - SILENCE_MIN);
        }
        if (current.isEmpty() && loading == null) {
            silence -= dt;
            if (silence <= 0 && GameOptions.musicVolume > 0f && GameOptions.masterVolume > 0f && c.jukebox() < 0.2) {
                begin(choose(inMenus ? MENU_TAGS : moodOverride != null ? moodTags(moodOverride) : tags(c), last, RNG), inMenus ? "menu" : "world");
                silence = SILENCE_MIN;   // if it never arrives, try again later
            }
        }
    }

    static void start(MarshintineSoundtrack.Plan p, float[][] pcm, float gain) {
        boolean crossfade = !current.isEmpty() && MarshintineAudioMixer.voice(slot) != null;
        if (crossfade) slot = 1 - slot;
        MarshintineAudioMixer.Voice v = new MarshintineAudioMixer.Voice(p.id(), pcm, crossfade ? 0f : gain);
        MarshintineAudioMixer.play(slot, v);
        fade = crossfade ? 0 : -1;
        last = current; current = p.id();
        MarshintineSubtitles.add("Music: " + p.title(), 0);
        if (!"menu".equals(pendingReason)) { toast = p.title(); toastTime = 0; }   /* v0.1.132 */
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("track", "marshintine:" + p.id()); ev.put("title", p.title()); ev.put("reason", pendingReason); ev.put("seconds", MarshintineSoundtrack.seconds(p));
        MarshintineScripting.fire("music_track_start", ev);
        if (java.util.Arrays.asList(MarshintineSoundtrack.NIGHTS).contains(p)) MarshintineScripting.fire("night_music", ev);   /* v0.1.133 */
    }
}
