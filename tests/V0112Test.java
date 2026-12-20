package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.12 checks: water, haar, bloom, bobbing and sway, composed music and the jukebox, gamepads, subtitles, accessibility and options. */
public class V0112Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        options(); haar(); motion(); shaders(); music(); jukebox(); gamepad(); subtitles(); access();
        System.out.println(fails == 0 ? "ALL V0112 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void options() throws Exception {
        check(Integer.parseInt(MarshintineVersion.NUMBER.split("\\.")[2]) >= 12 || !MarshintineVersion.NUMBER.startsWith("0.1."), "version is Alpha v0.1.12 or later");
        Path f = Files.createTempFile("v0112opt", ".properties"), keep = GameOptions.file;
        try {
            GameOptions.file = f; GameOptions.resetAll();
            check(GameOptions.fancyWater && GameOptions.bloom && GameOptions.seaHaar && GameOptions.viewBobbing && GameOptions.itemSway && !GameOptions.subtitles && GameOptions.colorblind == 0 && GameOptions.gamepad,
                    "defaults: fancy water, bloom, haar, bobbing and sway on; subtitles and colour filter off; gamepad on");
            GameOptions.fancyWater = false; GameOptions.bloom = false; GameOptions.seaHaar = false; GameOptions.viewBobbing = false; GameOptions.itemSway = false;
            GameOptions.subtitles = true; GameOptions.colorblind = 2; GameOptions.gamepad = false; GameOptions.gamepadLook = 0.8f; GameOptions.uiScale = 1.5f;
            GameOptions.save();
            String txt = Files.readString(f);
            GameOptions.resetAll(); GameOptions.load();
            check(!GameOptions.fancyWater && !GameOptions.bloom && !GameOptions.seaHaar && !GameOptions.viewBobbing && !GameOptions.itemSway && GameOptions.subtitles && GameOptions.colorblind == 2
                    && !GameOptions.gamepad && Math.abs(GameOptions.gamepadLook - 0.8f) < 1e-4 && Math.abs(GameOptions.uiScale - 1.5f) < 1e-4, "every new option survives options.properties");
            check(txt.contains("fx.fancyWater=false") && txt.contains("access.colorblind=2") && txt.contains("gamepad.look="), "they are saved under readable keys");
            Files.writeString(f, "access.colorblind=9\nfx.bloom=maybe\n");
            GameOptions.load();
            check(GameOptions.colorblind == 0 && GameOptions.bloom, "bad values fall back to the defaults");
        } finally { GameOptions.file = keep; GameOptions.resetAll(); }
        Set<String> pages = new HashSet<>();
        for (MarshintineSettingsScreen.Page p : MarshintineSettingsScreen.Page.values()) pages.add(p.name());
        check(pages.contains("EFFECTS") && pages.contains("ACCESS"), "the options screen has Water/Bloom/Haar and Accessibility pages");
        check(Arrays.equals(GameOptions.UI_SCALES, new float[]{0.75f, 1.0f, 1.25f, 1.5f, 2.0f}), "UI scale steps 75%..200%");
    }

    static void haar() {
        int days = 0;
        for (int d = 0; d < 3000; d++) if (MarshintineAtmosphere.haarDay(26L, d)) days++;
        check(days > 850 && days < 1200, "about one morning in three has a sea haar (" + days + "/3000)");
        int hd = 0; while (!MarshintineAtmosphere.haarDay(26L, hd)) hd++;
        float dawn = MarshintineAtmosphere.target(26L, hd, 23600, 66, false, false), noon = MarshintineAtmosphere.target(26L, hd, 6000, 66, false, false);
        check(dawn > 0.95f && noon == 0f, "it is thickest just after sunrise and gone by midday");
        check(MarshintineAtmosphere.target(26L, hd, 23600, 100, false, false) < 0.6f && MarshintineAtmosphere.target(26L, hd, 23600, 130, false, false) == 0f, "it thins with height and is gone above Y 120");
        check(MarshintineAtmosphere.target(26L, hd, 23600, 66, false, true) == 0f, "the Misty Veil keeps its own haar");
        check(MarshintineAtmosphere.target(26L, hd, 2500, 66, true, false) > MarshintineAtmosphere.target(26L, hd, 2500, 66, false, false), "rain makes it linger");
        check(MarshintineAtmosphere.target(26L, hd, 23600, 66, false, false) == MarshintineAtmosphere.target(26L, hd, 23600, 66, false, false), "the same realm and day always gives the same haar");
        MarshintineAtmosphere.haar = 1f;
        float[] c = MarshintineAtmosphere.fogColour(0.68f, 0.78f, 0.92f, 1f);
        check(MarshintineAtmosphere.fogScale() < 0.3f && Math.abs(c[0] - c[2]) < Math.abs(0.68f - 0.92f), "a full haar pulls the fog in and greys it");
        MarshintineAtmosphere.haar = 0f;
        check(MarshintineAtmosphere.fogScale() == 1f, "no haar, no change");
    }

    static void motion() {
        GameOptions.viewBobbing = true;
        for (int i = 0; i < 60; i++) MarshintineAtmosphere.step(1 / 60f, 4.3, true, false);
        float[] b = MarshintineAtmosphere.bob();
        check(MarshintineAtmosphere.bobAmount > 0.6f && (b[0] != 0 || b[1] != 0), "walking bobs the view");
        GameOptions.viewBobbing = false;
        check(Arrays.equals(MarshintineAtmosphere.bob(), new float[4]), "view bobbing can be switched off");
        GameOptions.viewBobbing = true;
        for (int i = 0; i < 120; i++) MarshintineAtmosphere.step(1 / 60f, 0, true, false);
        check(MarshintineAtmosphere.bobAmount < 0.05f, "standing still settles the view");
        GameOptions.itemSway = true;
        MarshintineAtmosphere.sway(0f, 0f, 1 / 60f);
        float[] s = MarshintineAtmosphere.sway(40f, 0f, 1 / 60f);
        check(s[0] > 0f && s[0] <= 14f, "a quick turn makes the hand trail (and the lag is capped)");
        for (int i = 0; i < 200; i++) s = MarshintineAtmosphere.sway(40f, 0f, 1 / 60f);
        check(Math.abs(s[0]) < 0.05f, "the hand catches up");
        check(Math.abs(MarshintineAtmosphere.sway(-179f, 0f, 1 / 60f)[0]) <= 14f, "turning past 180 degrees does not fling the hand");
        GameOptions.itemSway = false;
        check(Arrays.equals(MarshintineAtmosphere.sway(90f, 30f, 1 / 60f), new float[2]), "held-item sway can be switched off");
        GameOptions.itemSway = true;
    }

    static boolean balanced(String s) { int d = 0; for (char c : s.toCharArray()) { if (c == '{') d++; if (c == '}') d--; if (d < 0) return false; } return d == 0; }

    static void shaders() {
        String w = MarshintineTerrainRenderer.WATER_FS;
        check(w.startsWith("#version 120") && balanced(w) && w.contains("uSun") && w.contains("fres") && w.contains("uFogRange"), "the Fancy water shader has waves, Fresnel reflection, sun glint and fog");
        float[] noon = MarshintineTerrainRenderer.sunDirection(0f), night = MarshintineTerrainRenderer.sunDirection(0.5f);
        check(noon[1] > 0.9f && night[1] < -0.9f, "the sun is overhead at noon and below at midnight");
        for (String fs : new String[]{MarshintinePostFx.BRIGHT_FS, MarshintinePostFx.BLUR_FS, MarshintinePostFx.COMPOSITE_FS, MarshintinePostFx.VS})
            check(fs.startsWith("#version 120") && balanced(fs), "post-processing shader is well formed (" + fs.lines().skip(1).findFirst().orElse("").trim() + ")");
        float[] grey = MarshintinePostFx.daltonize(0.5f, 0.5f, 0.5f, 1);
        check(Math.abs(grey[0] - 0.5f) < 0.03f && Math.abs(grey[1] - 0.5f) < 0.03f && Math.abs(grey[2] - 0.5f) < 0.03f, "the colour filter leaves greys alone");
        check(Arrays.equals(MarshintinePostFx.daltonize(0.9f, 0.1f, 0.1f, 0), new float[]{0.9f, 0.1f, 0.1f}), "mode OFF changes nothing");
        boolean moved = true;
        for (int m = 1; m <= 3; m++) { float[] r = MarshintinePostFx.daltonize(0.9f, 0.15f, 0.1f, m), g = MarshintinePostFx.daltonize(0.15f, 0.8f, 0.2f, m);
            moved &= Math.abs(r[2] - 0.1f) > 0.02f || Math.abs(r[1] - 0.15f) > 0.02f || Math.abs(g[2] - 0.2f) > 0.02f; }
        check(moved, "deuteranopia, protanopia and tritanopia each shift hard-to-tell colours");
    }

    static void music() {
        MarshintineMusic.Piece p = MarshintineMusic.DISCS[0];
        List<MarshintineMusic.Note> n1 = MarshintineMusic.compose(p), n2 = MarshintineMusic.compose(p);
        check(n1.equals(n2) && n1.size() > 60, "a disc is composed note for note the same every time (" + n1.size() + " notes)");
        long t0 = System.nanoTime();
        Set<Integer> hashes = new HashSet<>(); Set<String> titles = new HashSet<>();
        for (MarshintineMusic.Piece d : MarshintineMusic.DISCS) {
            short[] pcm = MarshintineMusic.render(d);
            int peak = 0; long energy = 0; for (short s : pcm) { peak = Math.max(peak, Math.abs(s)); energy += Math.abs(s); }
            double secs = pcm.length / (double) MarshintineMusic.RATE;
            check(secs > 40 && secs < 240 && peak > 20000 && peak <= 32000 && energy / pcm.length > 600, d.title() + ": " + Math.round(secs) + " s, audible and never clipping");
            hashes.add(Arrays.hashCode(pcm)); titles.add(d.title());
        }
        double ms = (System.nanoTime() - t0) / 1e6;
        check(hashes.size() == 4 && titles.size() == 4, "four different tunes");
        check(ms < 20000, "all four render in " + Math.round(ms) + " ms (in the background, before playing)");
        Set<String> voices = new HashSet<>();
        for (MarshintineMusic.Piece d : MarshintineMusic.DISCS) for (MarshintineMusic.Note n : MarshintineMusic.compose(d)) voices.add(n.voice());
        check(voices.containsAll(List.of("harp", "whistle", "fiddle", "pad", "drone", "bell")), "the instruments: clarsach, whistle, fiddle, pad, drone and bells");
        boolean inKey = true;
        for (MarshintineMusic.Note n : MarshintineMusic.compose(MarshintineMusic.DISCS[2])) { int pc = Math.floorMod(n.midi() - 62, 12); boolean ok = false; for (int s : MarshintineMusic.MIXOLYDIAN) ok |= s == pc; inKey &= ok; }
        check(inKey, "The Clachan Reel stays in D Mixolydian");
        for (MarshintineMusic.Mood m : new MarshintineMusic.Mood[]{MarshintineMusic.Mood.DAY, MarshintineMusic.Mood.NIGHT, MarshintineMusic.Mood.CAVE, MarshintineMusic.Mood.VEIL}) {
            MarshintineMusic.Piece a = MarshintineMusic.ambient(m, 7L), b = MarshintineMusic.ambient(m, 8L);
            check(MarshintineMusic.render(a).length > MarshintineMusic.RATE * 20 && !MarshintineMusic.compose(a).equals(MarshintineMusic.compose(b)), "ambient " + m + " music is new each time");
        }
        check(MarshintineMusic.attenuation(3) == 1.0 && MarshintineMusic.attenuation(20) < 1.0 && MarshintineMusic.attenuation(20) > MarshintineMusic.attenuation(40) && MarshintineMusic.attenuation(60) == 0.0, "a jukebox fades with distance and is silent beyond 48 blocks");
    }

    static void jukebox() {
        boolean ok = true, icons = true;
        String[] keys = {"music_disc_heather_brae", "music_disc_haar_loch", "music_disc_clachan_reel", "music_disc_standing_stones"};
        for (int i = 0; i < 4; i++) { var d = MarshintineItemRegistry.get(313 + i); ok &= d != null && d.key.equals(keys[i]); icons &= MarshintineItemIcons.icon16(313 + i) != null; }
        check(ok && MarshintineItemRegistry.LAST_EXTRA >= 316, "items 313..316 are the music discs");
        check(icons, "each disc has its own icon");
        for (int i = 313; i <= 316; i++) check(MarshintineJukebox.discIn(MarshintineJukebox.metaFor(i)) == i, "disc " + i + " round-trips through the jukebox state");
        check(MarshintineJukebox.metaFor(85) == 0 && MarshintineJukebox.discIn(0) == 0, "other items don't go in; an empty jukebox holds nothing");
        Set<Integer> found = new HashSet<>();
        Random r = new Random(4);
        for (String t : new String[]{"slate_dungeon_chest", "complex_floor_1", "complex_floor_2", "complex_floor_3", "complex_floor_4", "complex_floor_5", "mineshaft_cart_chest", "spider_gallery_chest"})
            for (int i = 0; i < 400; i++) for (int[] s : MarshintineLootEngine.roll("marshintine:" + t, r, null)) if (s[0] >= 313 && s[0] <= 316) found.add(s[0]);
        check(found.equals(Set.of(313, 314, 315, 316)), "all four discs turn up in chests");
    }

    static void gamepad() {
        check(MarshintineGamepad.deadzone(0.1f) == 0f && MarshintineGamepad.deadzone(1f) == 1f && MarshintineGamepad.deadzone(-1f) == -1f && MarshintineGamepad.deadzone(0.59f) > 0.45f && MarshintineGamepad.deadzone(0.59f) < 0.55f, "stick dead zone and rescaling");
        check(MarshintineGamepad.lookSpeed(0f) == 60f && MarshintineGamepad.lookSpeed(1f) == 380f && MarshintineGamepad.lookSpeed(0.5f) == 220f, "look speed 60-380 degrees a second");
        check(!MarshintineGamepad.keyDown(GameOptions.Key.FORWARD) && !MarshintineGamepad.mouseHeld(0) && MarshintineGamepad.connectedName().isEmpty(), "no gamepad, no input");
    }

    static void subtitles() {
        GameOptions.subtitles = false; MarshintineSubtitles.add("Splash", 0);
        check(MarshintineSubtitles.visible().isEmpty(), "subtitles stay off until switched on");
        GameOptions.subtitles = true;
        MarshintineSubtitles.add("Wolf howls", 1); MarshintineSubtitles.add("Wolf howls", 1); MarshintineSubtitles.add("Splash", -1);
        check(MarshintineSubtitles.visible().equals(List.of("Wolf howls >", "< Splash")), "a repeated sound refreshes its line; arrows show the side");
        MarshintineSubtitles.tick(MarshintineSubtitles.SHOW + 0.1);
        check(MarshintineSubtitles.visible().isEmpty(), "lines fade after three seconds");
        // yaw 0 faces -Z in this camera; its right-hand side is +X
        check(MarshintineSubtitles.side(0, 0, 0f, 10, 0) == 1 && MarshintineSubtitles.side(0, 0, 0f, -10, 0) == -1 && MarshintineSubtitles.side(0, 0, 0f, 0, -10) == 0, "sounds to the right, left and ahead");
        check(MarshintineSubtitles.mobCall(0).equals("Sheep bleats") && MarshintineSubtitles.mobCall(6).equals("Wolf howls"), "creature calls are named");
        GameOptions.subtitles = false;
    }

    static void access() {
        check(MarshintineAccessibility.stateWords(MarshintineNewBlocks.MARSHDUST_WIRE, 7).equals("MARSHDUST: POWER 7") && MarshintineAccessibility.stateWords(MarshintineNewBlocks.MARSHDUST_WIRE, 0).equals("MARSHDUST: UNPOWERED"), "Marshdust power is spelled out");
        check(MarshintineAccessibility.stateWords(MarshintineNewBlocks.MARSH_LAMP, MarshintineBlockStates.LAMP_LIT).endsWith("LIT") && MarshintineAccessibility.stateWords(MarshintineNewBlocks.MARSHDUST_TORCH, MarshintineBlockStates.TORCH_OFF).endsWith("OFF"), "lamps and torches say lit or off");
        check(MarshintineAccessibility.stateWords(MarshintineJukebox.JUKEBOX, 3).contains("CLACHAN REEL") && MarshintineAccessibility.stateWords(3, 0).isEmpty(), "a jukebox names its disc; plain blocks say nothing");
        check(MarshintineHiDpi.uiSize(1920, 2.0f) == 960, "UI scale 200% halves the UI units");
    }
}
