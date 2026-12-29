package xyz.etworks.marshintine;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Player options, kept in a UTF-8 {@code options.properties} file next to the game.
 *
 * Every value has a default and is range-checked on load, so a missing, empty or hand-broken file
 * never stops the game: bad keys simply fall back. {@link #save()} is called from every Options
 * screen's Done button and writes atomically (temp file, then move).
 */
public final class GameOptions {
    private GameOptions() {}

    public static Path file = Paths.get("options.properties");

    // ---- General -------------------------------------------------------------------------------
    public static int fov = 75;                     // 60..110 degrees (vertical)

    // ---- Video ---------------------------------------------------------------------------------
    public static int renderDistance = 6;           // chunk radius 2..100 (v0.1.157: past 12, far terrain)
    public static boolean clouds = true;            // 3D / Off
    public static boolean volumetricClouds = true;
    public static int farDetail = 1;                /* v0.1.158 FAR LAND DETAIL: 0 LOW, 1 MEDIUM, 2 HIGH */  /* v0.1.155 VOLUMETRIC (true) or CLASSIC tiles, when clouds are on */
    public static boolean smoothLighting = true;
    public static boolean vsync = true;
    public static int maxFps = 0;                   // 30, 60, 120 or 0 = unlimited
    public static float brightness = 0.5f;          // 0 = moody .. 1 = bright
    public static int particles = 0;                // 0 = all, 1 = decreased, 2 = minimal
    // RBIFlickers toggles
    public static boolean betterGrass = true, betterSnow = true, smartLeaves = true, emissiveOres = true,
            connectedTextures = true, lagometer = false, fpsHud = true;

    // ---- Audio (0..1) --------------------------------------------------------------------------
    public static float masterVolume = 0.85f, musicVolume = 0.7f, blockVolume = 1.0f, mobVolume = 1.0f, weatherVolume = 0.8f;
    /** v0.1.28: audio output buffer 0 small (less delay), 1 normal, 2 large (for crackles on a busy machine). */
    public static int audioBuffer = 1;
    public static final String[] AUDIO_BUFFER_NAMES = {"SMALL", "NORMAL", "LARGE"};

    // ---- Controls ------------------------------------------------------------------------------
    public static float mouseSensitivity = 0.5f;    // slider 0..1; 0.5 is the classic feel
    public static boolean invertMouseY = false;
    public static boolean autoJump = false;
    // ---- v0.1.27: touchpad and mouse options (MarshintineControls) ------------------------------
    /** Toggle instead of hold for sneak, sprint and attack (tap once to start mining, again to stop). */
    public static boolean toggleSneak = false, toggleSprint = false, toggleAttack = false;
    /** Ctrl+Click acts as Use / Place (a one-button trackpad's right click). On by default on macOS. */
    public static boolean ctrlClickUse = MarshintineControls.isMac();
    /** Unaccelerated mouse motion where supported (best for mice, usually off for touchpads). */
    public static boolean rawMouse = false;
    /** Hotbar scroll speed (0.25..3) and direction; fractional touchpad steps add up (see MarshintineControls). */
    public static float scrollSensitivity = 1f;
    public static boolean invertScroll = false;
    /** v0.1.27 settings: the camera tilts when you are hurt; the hand and held item show in first person. */
    public static boolean damageTilt = true, showHand = true;
    /** v0.1.132: show the title of each new piece of music for a moment at the top right. */
    public static boolean musicToasts = true;
    /** v0.1.93: whether the recipe guide beside the inventory and crafting table is open (the book button toggles it). */
    public static boolean recipeBook = true;
    public static boolean mouseTweaks = true, wheelTweak = true;   /* v0.1.153 Mouse Tweaks-style dragging, and the wheel moving items between sections */

    // ---- Display (v0.1.10) ----------------------------------------------------------------------
    /** Menu and HUD size: 1.0 is one UI unit per screen point; HiDPI screens are handled on top (MarshintineHiDpi). */
    public static float uiScale = 1.0f;

    // ---- Effects and accessibility (v0.1.12) ----------------------------------------------------
    /** v0.1.188: depth of field 0 off / 1 soft / 2 strong; colour grade 0 off / 1 warm / 2 film. Both off by default. */
    public static int depthOfField = 0, colourGrade = 0;
    /** v0.1.188: soft warm glows round lights (on by default). */
    public static boolean lightHalos = true;
    public static int fieldNotesPage = 0;   /* v0.1.196 the F3 page (MarshintineFieldNotes) */
    public static int flickersPage = 0;   /* v0.1.196 the RBIFlickers page last open */
    /** v0.1.192 Grassy Braes: bushy leaves (on by default). */
    public static boolean bushyLeaves = true;
    /** v0.1.193 Fast Lane: ask Windows to run the game's own Java on the high-performance graphics card (laptops with two). */
    public static boolean preferFastGpu = true;
    /** v0.1.189: glimmers, flutterbies and lamp moths (on by default). */
    public static boolean littleLives = true;
    public static boolean fancyWater = true, bloom = true, seaHaar = true, viewBobbing = true, itemSway = true;
    public static boolean mipmaps = true;   /* v0.1.204 */
    public static boolean hdTiles = true;   /* v0.1.206 smooth the 16-pixel faces (MarshintineHdTiles) */
    public static boolean subtitles = false, gamepad = true;
    // ---- v0.1.17: menu, HUD and subtitle options ------------------------------------------------
    /** The moving Highland panorama behind the title screen, and how fast it turns (0.25..2). */
    public static boolean menuPanorama = true;
    public static float panoramaSpeed = 1f;
    /** Torch sparks, kiln embers, altar runes and crystal glints (the Particles setting still thins them). */
    public static boolean ambientParticles = true;
    /** v0.1.18: the void fog that closes in below Y -1900. */
    public static boolean voidFog = true;
    /** v0.1.19: seasons turn every 7 days (off: an endless summer). */
    public static boolean seasons = true;
    /** v0.1.21: torch and lamp light breathes a little. */
    public static boolean lightFlicker = true;
    /** v0.1.18: ambient occlusion 0 OFF, 1 CLASSIC, 2 ENHANCED (smoothLighting stays as "AO on" for older code), and
     *  lighting quality 0 LOW (single warm block light), 1 MEDIUM (RGB block light), 2 HIGH (RGB + sun-side shading). */
    public static int aoMode = 1, lightingQuality = 2;
    /** v0.1.148 Better Light: smooth corner light (a BratRBI-iAPI built-in mod). */
    public static boolean betterLight = true;
    /** X / Y / Z and the facing in the corner of the screen. */
    public static boolean showCoordinates = false;
    /** Subtitle text size (0.8..1.6) and background opacity (0..1). */
    public static float subtitleScale = 1f, subtitleBackground = 0.6f;
    /** [[Baa Added Ideas]]: area titles when you travel, and weather snow drifts / frost. */
    public static boolean wayfarerTitles = true, snowDrifts = true;
    /** 0 off, 1 deuteranopia, 2 protanopia, 3 tritanopia: a colour filter plus shape markers (MarshintineAccessibility). */
    public static int colorblind = 0;
    public static final String[] COLORBLIND_NAMES = {"OFF", "DEUTERANOPIA", "PROTANOPIA", "TRITANOPIA"};
    /** Right-stick look speed, slider 0..1 (0.5 is about 220 degrees a second at full tilt). */
    public static float gamepadLook = 0.5f;
    /** v0.1.184 Controller Overhaul: the sticks' dead zone, the look response curve (MarshintinePadBinds.CURVES), its own invert, separate vertical speed, button prompts, and the menu pointer's speed. */
    public static float gamepadDeadzone = 0.15f, gamepadLookY = 0.75f, gamepadPointer = 0.5f;
    public static int gamepadCurve = 1;
    public static boolean gamepadInvertY = false, gamepadPrompts = true;
    /** The UI scale steps the options screen cycles through. */
    public static final float[] UI_SCALES = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};

    // ---- Gameplay (v0.1.5) ----------------------------------------------------------------------
    /** 0 peaceful, 1 easy, 2 normal, 3 hard: how far starvation goes (see MarshintineHunger). */
    public static int difficulty = 2;
    /** v0.1.34: the difficulty a server you joined runs at (-1: none). Never saved; cleared when you leave. */
    public static volatile int serverDifficulty = -1;
    /** The difficulty in force: the server's while joined to one, else your own. */
    public static int effectiveDifficulty() { int s = serverDifficulty; return MarshintineSingleLife.difficulty(s >= 0 && s <= 3 ? s : difficulty); }   /* v0.1.169 Single Life is Hard */
    public static final String[] DIFFICULTY_NAMES = {"PEACEFUL", "EASY", "NORMAL", "HARD"};

    /** Rebindable actions, in the order the Controls screen lists them. */
    public enum Key {
        FORWARD("Walk Forward", GLFW_KEY_W), LEFT("Strafe Left", GLFW_KEY_A), BACK("Walk Backward", GLFW_KEY_S),
        RIGHT("Strafe Right", GLFW_KEY_D), JUMP("Jump", GLFW_KEY_SPACE), SNEAK("Sneak", GLFW_KEY_LEFT_SHIFT),
        SPRINT("Sprint", GLFW_KEY_LEFT_CONTROL), INVENTORY("Inventory", GLFW_KEY_E), DROP("Drop Item", GLFW_KEY_Q),
        HOTBAR_1("Hotbar 1", GLFW_KEY_1), HOTBAR_2("Hotbar 2", GLFW_KEY_2), HOTBAR_3("Hotbar 3", GLFW_KEY_3),
        HOTBAR_4("Hotbar 4", GLFW_KEY_4), HOTBAR_5("Hotbar 5", GLFW_KEY_5), HOTBAR_6("Hotbar 6", GLFW_KEY_6),
        HOTBAR_7("Hotbar 7", GLFW_KEY_7), HOTBAR_8("Hotbar 8", GLFW_KEY_8), HOTBAR_9("Hotbar 9", GLFW_KEY_9),
        DEBUG("Debug Screen", GLFW_KEY_F3),
        // v0.1.27: mouse actions and the old fixed keys are rebindable too (codes 0..7 are mouse buttons)
        ATTACK("Attack / Break", GLFW_MOUSE_BUTTON_LEFT), USE("Use / Place", GLFW_MOUSE_BUTTON_RIGHT),
        PICK("Pick Block", GLFW_MOUSE_BUTTON_MIDDLE), CHAT("Open Chat", GLFW_KEY_T), COMMAND("Open Command", GLFW_KEY_SLASH),
        PERSPECTIVE("Perspective", GLFW_KEY_F5), ZOOM("Zoom", GLFW_KEY_F4), JOURNAL("Recipe Journal", GLFW_KEY_J),
        COMPENDIUM("Compendium", GLFW_KEY_L), STATS("Statistics", GLFW_KEY_K), SOCIAL("Social", GLFW_KEY_F6),
        HIDE_HUD("Hide HUD", GLFW_KEY_F1), SCREENSHOT("Screenshot", GLFW_KEY_F2);

        public final String label;
        public final int defaultCode;
        public int code;
        Key(String label, int def) { this.label = label; this.defaultCode = def; this.code = def; }
        public String propertyName() { return "key." + name().toLowerCase(); }
    }

    // ---------------------------------------------------------------------------------------------

    public static void resetKeys() { for (Key k : Key.values()) k.code = k.defaultCode; }

    /** Restores every option to its default (keys included). */
    public static void resetAll() {
        fov = 75; renderDistance = 6; clouds = true; volumetricClouds = true; smoothLighting = true; vsync = true; maxFps = 0; brightness = 0.5f;
        particles = 0; betterGrass = true; betterSnow = true; smartLeaves = true; emissiveOres = true; connectedTextures = true;
        lagometer = false; fpsHud = true;
        masterVolume = 0.85f; musicVolume = 0.7f; blockVolume = 1.0f; mobVolume = 1.0f; weatherVolume = 0.8f; audioBuffer = 1;
        mouseSensitivity = 0.5f; invertMouseY = false; autoJump = false; uiScale = 1.0f;
        toggleSneak = false; toggleSprint = false; toggleAttack = false; ctrlClickUse = MarshintineControls.isMac(); rawMouse = false;
        scrollSensitivity = 1f; invertScroll = false; damageTilt = true; showHand = true; recipeBook = true; mouseTweaks = true; wheelTweak = true; musicToasts = true;
        fancyWater = true; bloom = true; depthOfField = 0; colourGrade = 0; lightHalos = true; fieldNotesPage = 0; flickersPage = 0; bushyLeaves = true; preferFastGpu = true; littleLives = true; seaHaar = true; viewBobbing = true; itemSway = true; subtitles = false; gamepad = true; menuPanorama = true; panoramaSpeed = 1f; ambientParticles = true; voidFog = true; seasons = true; lightFlicker = true; aoMode = 1; lightingQuality = 2; betterLight = true; showCoordinates = false; subtitleScale = 1f; subtitleBackground = 0.6f; colorblind = 0; gamepadLook = 0.5f; gamepadDeadzone = 0.15f; gamepadLookY = 0.75f; gamepadPointer = 0.5f; gamepadCurve = 1; gamepadInvertY = false; gamepadPrompts = true; MarshintinePadBinds.layout = MarshintinePadBinds.Layout.CLASSIC; MarshintinePadBinds.resetCustom(); wayfarerTitles = true; snowDrifts = true; difficulty = 2;
        resetKeys();
    }

    /** Reads {@link #file} if present (missing or bad keys keep their defaults), then {@link #apply()}. */
    public static void load() {
        resetAll();
        if (Files.isRegularFile(file)) {
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(file); Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("[OPTIONS] could not read " + file + " (" + e.getMessage() + "), using defaults");
                p = new Properties();
            }
            fov = intIn(p, "fov", fov, 60, 110);
            renderDistance = intIn(p, "renderDistance", renderDistance, 2, MarshintineFarTerrain.MAX_DISTANCE);
            clouds = bool(p, "clouds", clouds);
            volumetricClouds = bool(p, "volumetricClouds", volumetricClouds);
            farDetail = intIn(p, "farDetail", farDetail, 0, 2);
            smoothLighting = bool(p, "smoothLighting", smoothLighting);
            vsync = bool(p, "vsync", vsync);
            int fps = intIn(p, "maxFps", maxFps, 0, 1000);
            maxFps = (fps == 30 || fps == 60 || fps == 120) ? fps : 0;
            brightness = floatIn(p, "brightness", brightness, 0f, 1f);
            particles = intIn(p, "particles", particles, 0, 2);
            betterGrass = bool(p, "rbiflickers.betterGrass", betterGrass);
            betterSnow = bool(p, "rbiflickers.betterSnow", betterSnow);
            smartLeaves = bool(p, "rbiflickers.smartLeaves", smartLeaves);
            emissiveOres = bool(p, "rbiflickers.emissiveOres", emissiveOres);
            connectedTextures = bool(p, "rbiflickers.connectedTextures", connectedTextures);
            lagometer = bool(p, "rbiflickers.lagometer", lagometer);
            fpsHud = bool(p, "rbiflickers.fpsHud", fpsHud);
            masterVolume = floatIn(p, "volume.master", masterVolume, 0f, 1f);
            musicVolume = floatIn(p, "volume.music", musicVolume, 0f, 1f);
            blockVolume = floatIn(p, "volume.blocks", blockVolume, 0f, 1f);
            mobVolume = floatIn(p, "volume.mobs", mobVolume, 0f, 1f);
            weatherVolume = floatIn(p, "volume.weather", weatherVolume, 0f, 1f);
            audioBuffer = intIn(p, "audio.buffer", audioBuffer, 0, 2);
            mouseSensitivity = floatIn(p, "mouseSensitivity", mouseSensitivity, 0f, 1f);
            uiScale = floatIn(p, "uiScale", uiScale, 0.5f, 3f);
            fancyWater = bool(p, "fx.fancyWater", fancyWater);
            bloom = bool(p, "fx.bloom", bloom);
            lightHalos = bool(p, "fx.halos", lightHalos);
            fieldNotesPage = intIn(p, "f3.page", fieldNotesPage, 0, 3); flickersPage = intIn(p, "flickers.page", flickersPage, 0, 3);
            bushyLeaves = bool(p, "fx.bushyLeaves", bushyLeaves);
            preferFastGpu = bool(p, "fastlane.preferFastGpu", preferFastGpu);
            littleLives = bool(p, "fx.critters", littleLives);
            try { depthOfField = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("fx.dof", "0").trim()))); } catch (NumberFormatException e) { depthOfField = 0; }
            try { colourGrade = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("fx.grade", "0").trim()))); } catch (NumberFormatException e) { colourGrade = 0; }
            seaHaar = bool(p, "fx.seaHaar", seaHaar);
            viewBobbing = bool(p, "fx.viewBobbing", viewBobbing);
            mipmaps = bool(p, "video.mipmaps", mipmaps);
            hdTiles = bool(p, "video.hdTiles", hdTiles);
            itemSway = bool(p, "fx.itemSway", itemSway);
            subtitles = bool(p, "access.subtitles", subtitles);
            subtitleScale = floatIn(p, "access.subtitleScale", subtitleScale, 0.8f, 1.6f);
            subtitleBackground = floatIn(p, "access.subtitleBackground", subtitleBackground, 0f, 1f);
            menuPanorama = bool(p, "menu.panorama", menuPanorama);
            panoramaSpeed = floatIn(p, "menu.panoramaSpeed", panoramaSpeed, 0.25f, 2f);
            ambientParticles = bool(p, "fx.ambientParticles", ambientParticles);
            voidFog = bool(p, "fx.voidFog", voidFog);
            seasons = bool(p, "game.seasons", seasons);
            lightFlicker = bool(p, "fx.lightFlicker", lightFlicker);
            aoMode = (int) floatIn(p, "video.aoMode", smoothLighting ? aoMode : 0, 0f, 2f);
            lightingQuality = (int) floatIn(p, "video.lightingQuality", lightingQuality, 0f, 2f);
            betterLight = bool(p, "video.betterLight", betterLight);
            showCoordinates = bool(p, "hud.coordinates", showCoordinates);
            colorblind = intIn(p, "access.colorblind", colorblind, 0, 3);
            gamepad = bool(p, "gamepad.enabled", gamepad);
            gamepadLook = floatIn(p, "gamepad.look", gamepadLook, 0f, 1f);
            gamepadDeadzone = floatIn(p, "gamepad.deadzone", gamepadDeadzone, 0.05f, 0.4f);   /* v0.1.184 */
            gamepadLookY = floatIn(p, "gamepad.lookY", gamepadLookY, 0.25f, 1.5f);
            gamepadPointer = floatIn(p, "gamepad.pointer", gamepadPointer, 0f, 1f);
            gamepadCurve = intIn(p, "gamepad.curve", gamepadCurve, 0, 2);
            gamepadInvertY = bool(p, "gamepad.invertY", gamepadInvertY);
            gamepadPrompts = bool(p, "gamepad.prompts", gamepadPrompts);
            MarshintinePadBinds.load(p);
            wayfarerTitles = bool(p, "baa.wayfarerTitles", wayfarerTitles);
            snowDrifts = bool(p, "baa.snowDrifts", snowDrifts);
            invertMouseY = bool(p, "invertMouseY", invertMouseY);
            autoJump = bool(p, "autoJump", autoJump);
            difficulty = intIn(p, "difficulty", difficulty, 0, 3);
            toggleSneak = bool(p, "controls.toggleSneak", toggleSneak);
            toggleSprint = bool(p, "controls.toggleSprint", toggleSprint);
            toggleAttack = bool(p, "controls.toggleAttack", toggleAttack);
            ctrlClickUse = bool(p, "controls.ctrlClickUse", ctrlClickUse);
            rawMouse = bool(p, "controls.rawMouse", rawMouse);
            scrollSensitivity = floatIn(p, "controls.scrollSensitivity", scrollSensitivity, 0.25f, 3f);
            invertScroll = bool(p, "controls.invertScroll", invertScroll);
            damageTilt = bool(p, "fx.damageTilt", damageTilt);
            showHand = bool(p, "hud.showHand", showHand);
            musicToasts = bool(p, "audio.musicToasts", musicToasts);   /* v0.1.132 */
            recipeBook = bool(p, "gui.recipeBook", recipeBook);   // v0.1.93
            mouseTweaks = bool(p, "gui.mouseTweaks", mouseTweaks); wheelTweak = bool(p, "gui.wheelTweak", wheelTweak);   /* v0.1.153 */
            for (Key k : Key.values()) {   // v0.1.27: 0..7 are mouse buttons; anything else invalid keeps the default
                int c = intIn(p, k.propertyName(), k.defaultCode, GLFW_MOUSE_BUTTON_1, GLFW_KEY_LAST);
                k.code = MarshintineControls.validCode(c) ? c : k.defaultCode;
            }
        }
        apply();
    }

    /** Writes every option to {@link #file} (atomically) and returns true on success. */
    public static boolean save() {
        Properties p = new Properties();
        p.setProperty("fov", Integer.toString(fov));
        p.setProperty("renderDistance", Integer.toString(renderDistance));
        p.setProperty("clouds", Boolean.toString(clouds));
        p.setProperty("volumetricClouds", Boolean.toString(volumetricClouds));
        p.setProperty("farDetail", Integer.toString(farDetail));
        p.setProperty("smoothLighting", Boolean.toString(smoothLighting));
        p.setProperty("vsync", Boolean.toString(vsync));
        p.setProperty("maxFps", Integer.toString(maxFps));
        p.setProperty("brightness", fmt(brightness));
        p.setProperty("particles", Integer.toString(particles));
        p.setProperty("rbiflickers.betterGrass", Boolean.toString(betterGrass));
        p.setProperty("rbiflickers.betterSnow", Boolean.toString(betterSnow));
        p.setProperty("rbiflickers.smartLeaves", Boolean.toString(smartLeaves));
        p.setProperty("rbiflickers.emissiveOres", Boolean.toString(emissiveOres));
        p.setProperty("rbiflickers.connectedTextures", Boolean.toString(connectedTextures));
        p.setProperty("rbiflickers.lagometer", Boolean.toString(lagometer));
        p.setProperty("rbiflickers.fpsHud", Boolean.toString(fpsHud));
        p.setProperty("volume.master", fmt(masterVolume));
        p.setProperty("volume.music", fmt(musicVolume));
        p.setProperty("volume.blocks", fmt(blockVolume));
        p.setProperty("volume.mobs", fmt(mobVolume));
        p.setProperty("volume.weather", fmt(weatherVolume));
        p.setProperty("audio.buffer", Integer.toString(audioBuffer));
        p.setProperty("mouseSensitivity", fmt(mouseSensitivity));
        p.setProperty("uiScale", fmt(uiScale));
        p.setProperty("fx.fancyWater", Boolean.toString(fancyWater));
        p.setProperty("fx.bloom", Boolean.toString(bloom));
        p.setProperty("fx.halos", Boolean.toString(lightHalos));
        p.setProperty("f3.page", Integer.toString(fieldNotesPage)); p.setProperty("flickers.page", Integer.toString(flickersPage));
        p.setProperty("fx.bushyLeaves", Boolean.toString(bushyLeaves));
        p.setProperty("fastlane.preferFastGpu", Boolean.toString(preferFastGpu));
        p.setProperty("fx.critters", Boolean.toString(littleLives));
        p.setProperty("fx.dof", Integer.toString(depthOfField));
        p.setProperty("fx.grade", Integer.toString(colourGrade));
        p.setProperty("fx.seaHaar", Boolean.toString(seaHaar));
        p.setProperty("fx.viewBobbing", Boolean.toString(viewBobbing));
        p.setProperty("video.mipmaps", Boolean.toString(mipmaps));
        p.setProperty("video.hdTiles", Boolean.toString(hdTiles));
        p.setProperty("fx.itemSway", Boolean.toString(itemSway));
        p.setProperty("access.subtitles", Boolean.toString(subtitles));
        p.setProperty("access.subtitleScale", fmt(subtitleScale));
        p.setProperty("access.subtitleBackground", fmt(subtitleBackground));
        p.setProperty("menu.panorama", Boolean.toString(menuPanorama));
        p.setProperty("menu.panoramaSpeed", fmt(panoramaSpeed));
        p.setProperty("fx.ambientParticles", Boolean.toString(ambientParticles));
        p.setProperty("fx.voidFog", Boolean.toString(voidFog));
        p.setProperty("game.seasons", Boolean.toString(seasons));
        p.setProperty("fx.lightFlicker", Boolean.toString(lightFlicker));
        p.setProperty("video.aoMode", Integer.toString(aoMode));
        p.setProperty("video.lightingQuality", Integer.toString(lightingQuality));
        p.setProperty("video.betterLight", Boolean.toString(betterLight));
        p.setProperty("hud.coordinates", Boolean.toString(showCoordinates));
        p.setProperty("access.colorblind", Integer.toString(colorblind));
        p.setProperty("gamepad.enabled", Boolean.toString(gamepad));
        p.setProperty("gamepad.look", fmt(gamepadLook));
        p.setProperty("gamepad.deadzone", fmt(gamepadDeadzone)); p.setProperty("gamepad.lookY", fmt(gamepadLookY)); p.setProperty("gamepad.pointer", fmt(gamepadPointer));   /* v0.1.184 */
        p.setProperty("gamepad.curve", Integer.toString(gamepadCurve)); p.setProperty("gamepad.invertY", Boolean.toString(gamepadInvertY)); p.setProperty("gamepad.prompts", Boolean.toString(gamepadPrompts));
        MarshintinePadBinds.save(p);
        p.setProperty("baa.wayfarerTitles", Boolean.toString(wayfarerTitles));
        p.setProperty("baa.snowDrifts", Boolean.toString(snowDrifts));
        p.setProperty("invertMouseY", Boolean.toString(invertMouseY));
        p.setProperty("autoJump", Boolean.toString(autoJump));
        p.setProperty("difficulty", Integer.toString(difficulty));
        p.setProperty("controls.toggleSneak", Boolean.toString(toggleSneak));
        p.setProperty("controls.toggleSprint", Boolean.toString(toggleSprint));
        p.setProperty("controls.toggleAttack", Boolean.toString(toggleAttack));
        p.setProperty("controls.ctrlClickUse", Boolean.toString(ctrlClickUse));
        p.setProperty("controls.rawMouse", Boolean.toString(rawMouse));
        p.setProperty("controls.scrollSensitivity", fmt(scrollSensitivity));
        p.setProperty("controls.invertScroll", Boolean.toString(invertScroll));
        p.setProperty("fx.damageTilt", Boolean.toString(damageTilt));
        p.setProperty("hud.showHand", Boolean.toString(showHand));
        p.setProperty("audio.musicToasts", Boolean.toString(musicToasts));   /* v0.1.132 */
        p.setProperty("gui.recipeBook", Boolean.toString(recipeBook));   // v0.1.93
        p.setProperty("gui.mouseTweaks", Boolean.toString(mouseTweaks)); p.setProperty("gui.wheelTweak", Boolean.toString(wheelTweak));   /* v0.1.153 */
        for (Key k : Key.values()) p.setProperty(k.propertyName(), Integer.toString(k.code));
        try {
            Path abs = file.toAbsolutePath();
            if (abs.getParent() != null) Files.createDirectories(abs.getParent());
            Path tmp = abs.resolveSibling(abs.getFileName() + ".tmp");
            // Plain key=value lines in a stable, sorted order (every value is a number, boolean or key code)
            StringBuilder sb = new StringBuilder("# Marshintine options (UTF-8). Delete this file to restore the defaults.\n");
            for (String k : new java.util.TreeSet<>(p.stringPropertyNames())) sb.append(k).append('=').append(p.getProperty(k)).append('\n');
            try (OutputStream out = Files.newOutputStream(tmp); Writer w = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
                w.write(sb.toString());
            }
            try { Files.move(tmp, abs, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (IOException atomicUnsupported) { Files.move(tmp, abs, StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (IOException e) {
            System.err.println("[OPTIONS] could not save " + file + ": " + e.getMessage());
            return false;
        }
    }

    /** Pushes the options into the engine switches that read them (no GL or GLFW calls). */
    public static void apply() {
        MarshintineLuantiPolishEngine.baseFov = fov;
        MarshintineLuantiPolishEngine.currentFov = fov;
        MarshintineRenderTuning.renderDistance = MarshintineFarTerrain.nearChunks(renderDistance);   /* v0.1.157 full chunks stop at 12; the far terrain draws the rest */
        MarshintineRenderTuning.showFpsHud = fpsHud;
        MarshintineSettingsScreen.renderClouds = clouds;
        MarshintineSettingsScreen.smoothLighting = smoothLighting;
        MarshintineSettingsScreen.fpsCap = maxFps;
        MarshintineSettingsScreen.autoJump = autoJump;
        MarshintineSettingsScreen.gammaBrightness = brightness;
        MarshintineSettingsScreen.mouseSensitivity = mouseSensitivity;
        smoothLighting = aoMode > 0;   // v0.1.18
        MarshintineBraes.smoothLighting = smoothLighting;
        MarshintineMeshBuilder.aoEnhanced = aoMode == 2;
        MarshintineBetterLight.enabled = betterLight;   // v0.1.148
        MarshintineTerrainRenderer.rgbLight = lightingQuality >= 1 ? 1f : 0f;
        MarshintineTerrainRenderer.sunShade = lightingQuality >= 2 ? 1f : 0f;
        MarshintineBraes.betterGrass = betterGrass;
        MarshintineBraes.bushyLeaves = bushyLeaves;   /* v0.1.192 */
        MarshintineBraes.betterSnow = betterSnow;
        MarshintineBraes.smartLeaves = smartLeaves;
        MarshintineBraes.emissiveTextures = emissiveOres;
        ContinuityCtm.enabled = connectedTextures;
        MarshintineLagometer.enabled = lagometer;
        MarshintineEngineSuite.vsyncEnabled = vsync;
        SoundEngine.masterVolume = masterVolume;
    }

    /** Applies VSync to the window (needs the GL context; call on the main thread). */
    public static void applyVsync(long window) {
        if (window != 0L) glfwSwapInterval(vsync ? 1 : 0);
    }

    // ---- Derived values used by the game -------------------------------------------------------

    /** Degrees of camera turn per pixel of mouse movement (0.5 on the slider = the classic 0.12). */
    public static float mouseDegreesPerPixel() {
        return (float) (0.12 * Math.pow(2.0, (mouseSensitivity - 0.5) * 3.0));
    }

    /** Number of rain/snow streaks drawn for the particle setting. */
    public static int weatherParticleCount(int max) {
        return switch (particles) { case 1 -> max / 2; case 2 -> max / 6; default -> max; };
    }

    public static boolean isDown(long window, Key k) {
        return MarshintineControls.down(window, k);   // v0.1.27: keys or mouse buttons, toggle sneak/sprint; v0.1.12 gamepads
    }

    /** Hotbar slot (0..8) bound to a key code, or -1. */
    public static int hotbarSlotFor(int keyCode) {
        Key[] bar = {Key.HOTBAR_1, Key.HOTBAR_2, Key.HOTBAR_3, Key.HOTBAR_4, Key.HOTBAR_5, Key.HOTBAR_6, Key.HOTBAR_7, Key.HOTBAR_8, Key.HOTBAR_9};
        for (int i = 0; i < bar.length; i++) if (bar[i].code == keyCode) return i;
        return -1;
    }

    public static String percent(float v) { return Math.round(v * 100f) + "%"; }

    /** Short display name for a GLFW key code (the menu font is upper-case only). */
    public static String keyName(int code) {
        if (MarshintineControls.isMouseCode(code)) return MarshintineControls.mouseName(code);   // v0.1.27
        if (code >= GLFW_KEY_A && code <= GLFW_KEY_Z) return String.valueOf((char) ('A' + code - GLFW_KEY_A));
        if (code >= GLFW_KEY_0 && code <= GLFW_KEY_9) return String.valueOf((char) ('0' + code - GLFW_KEY_0));
        if (code >= GLFW_KEY_F1 && code <= GLFW_KEY_F25) return "F" + (code - GLFW_KEY_F1 + 1);
        if (code >= GLFW_KEY_KP_0 && code <= GLFW_KEY_KP_9) return "NUM " + (code - GLFW_KEY_KP_0);
        return switch (code) {
            case GLFW_KEY_SPACE -> "SPACE";
            case GLFW_KEY_LEFT_SHIFT -> "L SHIFT"; case GLFW_KEY_RIGHT_SHIFT -> "R SHIFT";
            case GLFW_KEY_LEFT_CONTROL -> "L CTRL"; case GLFW_KEY_RIGHT_CONTROL -> "R CTRL";
            case GLFW_KEY_LEFT_ALT -> "L ALT"; case GLFW_KEY_RIGHT_ALT -> "R ALT";
            case GLFW_KEY_TAB -> "TAB"; case GLFW_KEY_CAPS_LOCK -> "CAPS";
            case GLFW_KEY_ENTER -> "ENTER"; case GLFW_KEY_BACKSPACE -> "BACKSPACE";
            case GLFW_KEY_UP -> "UP"; case GLFW_KEY_DOWN -> "DOWN"; case GLFW_KEY_LEFT -> "LEFT"; case GLFW_KEY_RIGHT -> "RIGHT";
            case GLFW_KEY_INSERT -> "INSERT"; case GLFW_KEY_DELETE -> "DELETE"; case GLFW_KEY_HOME -> "HOME"; case GLFW_KEY_END -> "END";
            case GLFW_KEY_PAGE_UP -> "PG UP"; case GLFW_KEY_PAGE_DOWN -> "PG DOWN";
            case GLFW_KEY_GRAVE_ACCENT -> "GRAVE"; case GLFW_KEY_MINUS -> "-"; case GLFW_KEY_EQUAL -> "EQUALS";
            case GLFW_KEY_LEFT_BRACKET -> "L BRACKET"; case GLFW_KEY_RIGHT_BRACKET -> "R BRACKET";
            case GLFW_KEY_SEMICOLON -> "SEMICOLON"; case GLFW_KEY_APOSTROPHE -> "QUOTE"; case GLFW_KEY_COMMA -> "COMMA";
            case GLFW_KEY_PERIOD -> "."; case GLFW_KEY_SLASH -> "/"; case GLFW_KEY_BACKSLASH -> "BACKSLASH";
            default -> "KEY " + code;
        };
    }

    // ---- Parsing helpers -------------------------------------------------------------------------

    private static String fmt(float v) { return String.format(java.util.Locale.ROOT, "%.3f", v); }

    private static int intIn(Properties p, String k, int def, int lo, int hi) {
        String s = p.getProperty(k);
        if (s == null) return def;
        try { int v = Integer.parseInt(s.trim()); return (v < lo || v > hi) ? def : v; }
        catch (NumberFormatException e) { return def; }
    }

    private static float floatIn(Properties p, String k, float def, float lo, float hi) {
        String s = p.getProperty(k);
        if (s == null) return def;
        try {
            float v = Float.parseFloat(s.trim());
            if (Float.isNaN(v) || Float.isInfinite(v)) return def;
            return Math.max(lo, Math.min(hi, v));
        } catch (NumberFormatException e) { return def; }
    }

    private static boolean bool(Properties p, String k, boolean def) {
        String s = p.getProperty(k);
        if (s == null) return def;
        s = s.trim().toLowerCase();
        if (s.equals("true") || s.equals("on") || s.equals("1") || s.equals("yes")) return true;
        if (s.equals("false") || s.equals("off") || s.equals("0") || s.equals("no")) return false;
        return def;
    }

    /** v0.1.155: the CLOUDS button's label and its next state (VOLUMETRIC, CLASSIC, OFF, round again). */
    public static String cloudsLabel() { return !clouds ? "OFF" : volumetricClouds ? "VOLUMETRIC" : "CLASSIC"; }
    public static void nextClouds() {
        if (!clouds) { clouds = true; volumetricClouds = true; }
        else if (volumetricClouds) volumetricClouds = false;
        else clouds = false;
    }
}
