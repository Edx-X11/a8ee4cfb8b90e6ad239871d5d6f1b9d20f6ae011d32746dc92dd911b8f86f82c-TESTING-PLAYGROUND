package xyz.etworks.marshintine;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * The OPTIONS... screens, reachable from the title screen and the GAME MENU: a main page (FOV) with
 * Video Settings, Audio and Music, Controls (keybinds) and an RBIFlickers sub-page.
 *
 * Values live in {@link GameOptions}; changes apply live and every Done button writes options.properties.
 * The static fields below are the engine switches other classes already read; {@link GameOptions#apply()}
 * keeps them in step.
 */
public class MarshintineSettingsScreen {

    public static boolean open = false; public static boolean chunkFadeIn = true;
    public static boolean fastLeaves = true;
    public static boolean smoothLighting = true;
    public static boolean renderWater = true;
    public static boolean renderClouds = true;
    public static boolean autoJump = false;
    public static boolean soundEnabled = true;
    public static int fpsCap = 0;
    public static int chunkUpdatesPerFrame = 2;
    public static float mouseSensitivity = 0.5f;
    public static float gammaBrightness = 0.5f;

    static final String[] FLICKER_PAGES = {"VISUALS", "WORLD", "PERFORMANCE", "TOOLS"};   /* v0.1.196 */
    public enum Page { MAIN, VIDEO, RBIFLICKERS, AUDIO, CONTROLS, EFFECTS, ACCESS, KEYBINDS, GAMEPAD }   /* v0.1.184 GAMEPAD */
    public static Page page = Page.MAIN;

    /** Set when an option needs every chunk re-meshed (lighting, grass, CTM); the game loop clears it. */
    public static volatile boolean remeshRequested = false;
    /** Set when VSync changed; the game loop applies it on the GL thread and clears it. */
    public static volatile boolean vsyncDirty = false;
    /** v0.1.27: set when Raw Mouse Input changed; the game loop applies it on the main thread. */
    public static volatile boolean rawMouseDirty = false;
    /** Key being rebound on the Controls page, or null. */
    public static GameOptions.Key awaitingKey = null;
    /** Slider currently dragged (index into the page's slider list), or -1. */
    private static int dragSlider = -1;
    /** v0.1.27: which page of the Key Binds list is showing. */
    static int bindPage = 0;
    static final int BINDS_PER_PAGE = 20;
    /** Key Binds order: movement and actions on page 1, the hotbar and screen keys on page 2. */
    static final GameOptions.Key[] BIND_ORDER = bindOrder();
    private static GameOptions.Key[] bindOrder() {
        GameOptions.Key[] K = {GameOptions.Key.FORWARD, GameOptions.Key.BACK, GameOptions.Key.LEFT, GameOptions.Key.RIGHT, GameOptions.Key.JUMP, GameOptions.Key.SNEAK,
            GameOptions.Key.SPRINT, GameOptions.Key.ATTACK, GameOptions.Key.USE, GameOptions.Key.PICK, GameOptions.Key.INVENTORY, GameOptions.Key.DROP,
            GameOptions.Key.CHAT, GameOptions.Key.COMMAND, GameOptions.Key.PERSPECTIVE, GameOptions.Key.ZOOM, GameOptions.Key.JOURNAL, GameOptions.Key.COMPENDIUM,
            GameOptions.Key.STATS, GameOptions.Key.SOCIAL};
        java.util.LinkedHashSet<GameOptions.Key> all = new java.util.LinkedHashSet<>(java.util.Arrays.asList(K));
        all.addAll(java.util.Arrays.asList(GameOptions.Key.values()));   // anything added later lands at the end
        return all.toArray(new GameOptions.Key[0]);
    }
    private static String lastSaveNote = "";

    // Layout: a two-column grid of buttons centred on screen
    private static final int BW = 300, BH = 30, GAP = 8, ROW = BH + 8;

    /** Opens the options at the main page (call from the title screen or the game menu). */
    public static void openMain() {
        if (GameOptions.renderDistance <= MarshintineFarTerrain.NEAR_CAP) GameOptions.renderDistance = MarshintineRenderTuning.renderDistance; // keep in step with the +/- hotkeys (v0.1.157: not past the full chunks)
        GameOptions.fov = Math.round(MarshintineLuantiPolishEngine.baseFov);
        page = Page.MAIN; awaitingKey = null; dragSlider = -1; lastSaveNote = "";
        open = true;
    }

    /** ESC: cancels a pending rebind, otherwise acts like Done on the current page. */
    public static void back() {
        if (awaitingKey != null) { awaitingKey = null; return; }
        if (MarshintineGamepad.awaiting != null) { MarshintineGamepad.awaiting = null; return; }   /* v0.1.184 */
        done();
    }

    private static void done() {
        boolean ok = GameOptions.save();
        MarshintineLuantiPolishEngine.saveConfig();
        lastSaveNote = ok ? "" : "COULD NOT SAVE OPTIONS.PROPERTIES";
        dragSlider = -1; awaitingKey = null; MarshintineGamepad.awaiting = null;
        if (page == Page.RBIFLICKERS || page == Page.EFFECTS) page = Page.VIDEO;
        else if (page == Page.KEYBINDS || page == Page.GAMEPAD) page = Page.CONTROLS;   // v0.1.27 (v0.1.184 and the controller page)
        else if (page != Page.MAIN) page = Page.MAIN;
        else { open = false; MarshintineVideoOptions.open = false; }
    }

    /** Key callback hook: completes a rebind. Returns true when the key press was consumed. */
    public static boolean captureKey(int key, int action) {
        if (!open || awaitingKey == null || action != GLFW_PRESS) return open && awaitingKey != null;
        if (key == GLFW_KEY_ESCAPE) { awaitingKey = null; return true; }
        if (key == GLFW_KEY_UNKNOWN) return true;
        awaitingKey.code = key;
        awaitingKey = null;
        return true;
    }

    /** v0.1.27 mouse callback hook: a mouse button pressed while a binding waits becomes that binding. */
    public static boolean captureMouse(int button, int action) {
        if (!open || awaitingKey == null) return false;
        if (action != GLFW_PRESS) return true;
        if (!MarshintineControls.isMouseCode(button)) return true;
        awaitingKey.code = button;
        awaitingKey = null;
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // Widgets: each page is a list of rows; a row holds one full-width or two half-width widgets
    // ---------------------------------------------------------------------------------------------

    private interface Slider { float get(); void set(float v); String label(); }

    private static final class Widget {
        final int x, y, w, h; final String label; final Runnable onClick; final Slider slider; final boolean highlight;
        Widget(int x, int y, int w, int h, String label, Runnable onClick, Slider slider, boolean highlight) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.label = label; this.onClick = onClick; this.slider = slider; this.highlight = highlight;
        }
        boolean hit(double mx, double my) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }
    }

    private static java.util.List<Widget> layout(int w, int h) {
        java.util.List<Widget> out = new java.util.ArrayList<>();
        int cx = w / 2, left = cx - BW - GAP / 2, right = cx + GAP / 2, full = BW * 2 + GAP;
        int top = Math.max(70, h / 2 - 190);
        switch (page) {
            case MAIN -> {
                int y = top;
                out.add(slider(left, y, full, new Slider() {
                    public float get() { return (GameOptions.fov - 60) / 50f; }
                    public void set(float v) { GameOptions.fov = 60 + Math.round(v * 50f); GameOptions.apply(); }
                    public String label() { return "FOV: " + (GameOptions.fov == 70 ? "NORMAL" : (GameOptions.fov == 110 ? "QUAKE PRO" : GameOptions.fov)); }
                }));
                y += ROW + 16;
                out.add(button(left, y, BW, "VIDEO SETTINGS...", () -> page = Page.VIDEO));
                out.add(button(right, y, BW, "AUDIO AND MUSIC...", () -> page = Page.AUDIO));
                y += ROW;
                out.add(button(left, y, BW, "CONTROLS...", () -> page = Page.CONTROLS));
                out.add(button(right, y, BW, "RBIFLICKERS...", () -> page = Page.RBIFLICKERS));
                y += ROW;
                if (GameOptions.serverDifficulty >= 0)   // v0.1.34: the server you joined decides; your own setting comes back when you leave
                    out.add(button(left, y, BW, "DIFFICULTY: " + GameOptions.DIFFICULTY_NAMES[GameOptions.effectiveDifficulty()] + " BY SERVER", () -> { }));
                else out.add(button(left, y, BW, "DIFFICULTY: " + GameOptions.DIFFICULTY_NAMES[GameOptions.difficulty], () -> { GameOptions.difficulty = (GameOptions.difficulty + 1) % 4; GameOptions.apply(); }));
                out.add(button(right, y, BW, "ACCESSIBILITY...", () -> page = Page.ACCESS));
                y += ROW + 24;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case VIDEO -> {
                int y = top;
                out.add(slider(left, y, BW, new Slider() {
                    public float get() { return (GameOptions.renderDistance - 2) / (float) (MarshintineFarTerrain.MAX_DISTANCE - 2); }   /* v0.1.157 2..100 */
                    public void set(float v) { GameOptions.renderDistance = 2 + Math.round(v * (MarshintineFarTerrain.MAX_DISTANCE - 2)); GameOptions.apply(); }
                    public String label() { return "RENDER DISTANCE: " + GameOptions.renderDistance + " CHUNKS" + (MarshintineFarTerrain.far(GameOptions.renderDistance) ? " (FAR LAND)" : ""); }
                }));
                out.add(button(right, y, BW, "CLOUDS: " + GameOptions.cloudsLabel(), () -> { GameOptions.nextClouds(); GameOptions.apply(); }));   /* v0.1.155 VOLUMETRIC / CLASSIC / OFF */
                y += ROW;
                out.add(button(left, y, BW, "SMOOTH LIGHTING: " + new String[]{"OFF", "CLASSIC", "ENHANCED"}[GameOptions.aoMode], () -> { GameOptions.aoMode = (GameOptions.aoMode + 1) % 3; GameOptions.apply(); remeshRequested = true; }));   // v0.1.18 AO modes
                out.add(button(right, y, BW, "VSYNC: " + onOff(GameOptions.vsync), () -> { GameOptions.vsync = !GameOptions.vsync; GameOptions.apply(); vsyncDirty = true; }));
                y += ROW;
                out.add(button(left, y, BW, "MAX FPS: " + (GameOptions.maxFps == 0 ? "UNLIMITED" : GameOptions.maxFps), () -> {
                    GameOptions.maxFps = GameOptions.maxFps == 30 ? 60 : GameOptions.maxFps == 60 ? 120 : GameOptions.maxFps == 120 ? 0 : 30;
                    GameOptions.apply();
                }));
                out.add(slider(right, y, BW, new Slider() {
                    public float get() { return GameOptions.brightness; }
                    public void set(float v) { GameOptions.brightness = Math.round(v * 100f) / 100f; GameOptions.apply(); }
                    public String label() {
                        float b = GameOptions.brightness;
                        return "BRIGHTNESS: " + (b <= 0.001f ? "MOODY" : (b >= 0.999f ? "BRIGHT" : "+" + Math.round(b * 100f) + "%"));
                    }
                }));
                y += ROW;
                String[] parts = {"ALL", "DECREASED", "MINIMAL"};
                out.add(button(left, y, BW, "PARTICLES: " + parts[GameOptions.particles], () -> { GameOptions.particles = (GameOptions.particles + 1) % 3; GameOptions.apply(); }));
                out.add(button(right, y, BW, "RBIFLICKERS...", () -> page = Page.RBIFLICKERS));
                y += ROW;
                out.add(button(left, y, BW, "WATER, BLOOM, HAAR...", () -> page = Page.EFFECTS));
                out.add(button(right, y, BW, "FAR LAND DETAIL: " + MarshintineFarTerrain.DETAIL_NAMES[GameOptions.farDetail], () -> { GameOptions.farDetail = (GameOptions.farDetail + 1) % 3; GameOptions.apply(); MarshintineFarTerrain.reset(); }));   /* v0.1.158 */
                y += ROW + 24;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case EFFECTS -> {   // v0.1.12
                int y = top;
                out.add(button(left, y, BW, "WATER: " + (GameOptions.fancyWater ? "FANCY" : "FAST"), () -> { GameOptions.fancyWater = !GameOptions.fancyWater; GameOptions.apply(); }));
                out.add(button(right, y, BW, "BLOOM: " + onOff(GameOptions.bloom), () -> { GameOptions.bloom = !GameOptions.bloom; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "SEA HAAR: " + onOff(GameOptions.seaHaar), () -> { GameOptions.seaHaar = !GameOptions.seaHaar; GameOptions.apply(); }));
                out.add(button(right, y, BW, "VIEW BOBBING: " + onOff(GameOptions.viewBobbing), () -> { GameOptions.viewBobbing = !GameOptions.viewBobbing; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "HELD ITEM SWAY: " + onOff(GameOptions.itemSway), () -> { GameOptions.itemSway = !GameOptions.itemSway; GameOptions.apply(); }));
                out.add(button(right, y, BW, "AREA TITLES: " + onOff(GameOptions.wayfarerTitles), () -> { GameOptions.wayfarerTitles = !GameOptions.wayfarerTitles; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "SNOW DRIFTS: " + onOff(GameOptions.snowDrifts), () -> { GameOptions.snowDrifts = !GameOptions.snowDrifts; GameOptions.apply(); }));
                out.add(button(right, y, BW, "AMBIENT PARTICLES: " + onOff(GameOptions.ambientParticles), () -> { GameOptions.ambientParticles = !GameOptions.ambientParticles; GameOptions.apply(); }));   // v0.1.17
                y += ROW;
                out.add(button(left, y, BW, "MENU PANORAMA: " + onOff(GameOptions.menuPanorama), () -> { GameOptions.menuPanorama = !GameOptions.menuPanorama; GameOptions.apply(); }));
                out.add(slider(right, y, BW, new Slider() {
                    public float get() { return (GameOptions.panoramaSpeed - 0.25f) / 1.75f; }
                    public void set(float v) { GameOptions.panoramaSpeed = Math.round((0.25f + v * 1.75f) * 20f) / 20f; GameOptions.apply(); }
                    public String label() { return "PANORAMA SPEED: " + Math.round(GameOptions.panoramaSpeed * 100f) + "%"; }
                }));
                y += ROW;
                out.add(button(left, y, BW, "LIGHTING QUALITY: " + new String[]{"LOW", "MEDIUM", "HIGH"}[GameOptions.lightingQuality], () -> { GameOptions.lightingQuality = (GameOptions.lightingQuality + 1) % 3; GameOptions.apply(); }));   // v0.1.18
                out.add(button(right, y, BW, "BETTER LIGHT: " + onOff(GameOptions.betterLight), () -> { GameOptions.betterLight = !GameOptions.betterLight; GameOptions.apply(); remeshRequested = true; }));   // v0.1.148
                y += ROW;
                out.add(button(left, y, BW, "SHOW COORDINATES: " + onOff(GameOptions.showCoordinates), () -> { GameOptions.showCoordinates = !GameOptions.showCoordinates; GameOptions.apply(); }));
                out.add(button(right, y, BW, "VOID FOG: " + onOff(GameOptions.voidFog), () -> { GameOptions.voidFog = !GameOptions.voidFog; GameOptions.apply(); }));   // v0.1.18
                y += ROW;
                out.add(button(left, y, BW, "SEASONS: " + onOff(GameOptions.seasons), () -> { GameOptions.seasons = !GameOptions.seasons; GameOptions.apply(); }));   // v0.1.19
                out.add(button(right, y, BW, "LIGHT FLICKER: " + onOff(GameOptions.lightFlicker), () -> { GameOptions.lightFlicker = !GameOptions.lightFlicker; GameOptions.apply(); }));   // v0.1.21
                y += ROW;
                out.add(button(left, y, BW, "DEPTH OF FIELD: " + MarshintinePostFx.DOF_NAMES[GameOptions.depthOfField], () -> { GameOptions.depthOfField = (GameOptions.depthOfField + 1) % 3; GameOptions.apply(); }));   /* v0.1.188 */
                out.add(button(right, y, BW, "COLOUR GRADE: " + MarshintinePostFx.GRADE_NAMES[GameOptions.colourGrade], () -> { GameOptions.colourGrade = (GameOptions.colourGrade + 1) % 3; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "LIGHT HALOS: " + onOff(GameOptions.lightHalos), () -> { GameOptions.lightHalos = !GameOptions.lightHalos; GameOptions.apply(); }));   /* v0.1.188 */
                out.add(button(right, y, BW, "LITTLE LIVES: " + onOff(GameOptions.littleLives), () -> { GameOptions.littleLives = !GameOptions.littleLives; GameOptions.apply(); }));   /* v0.1.189 glimmers, flutterbies, lamp moths */
                y += ROW + 24;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case ACCESS -> {   // v0.1.12
                int y = top;
                out.add(button(left, y, BW, "UI SCALE: " + Math.round(GameOptions.uiScale * 100f) + "%" + (MarshintineHiDpi.uiScale() < GameOptions.uiScale - 0.005f ? " (FITS " + Math.round(MarshintineHiDpi.uiScale() * 100f) + "%)" : ""), () -> {
                    float[] s = GameOptions.UI_SCALES; int i = 0;
                    while (i < s.length && s[i] <= GameOptions.uiScale + 0.01f) i++;
                    GameOptions.uiScale = i >= s.length ? s[0] : s[i]; GameOptions.apply();
                }));
                out.add(button(right, y, BW, "SUBTITLES: " + onOff(GameOptions.subtitles), () -> { GameOptions.subtitles = !GameOptions.subtitles; GameOptions.apply(); }));
                y += ROW;
                out.add(slider(left, y, BW, new Slider() {   // v0.1.17
                    public float get() { return (GameOptions.subtitleScale - 0.8f) / 0.8f; }
                    public void set(float v) { GameOptions.subtitleScale = Math.round((0.8f + v * 0.8f) * 20f) / 20f; GameOptions.apply(); }
                    public String label() { return "SUBTITLE SIZE: " + Math.round(GameOptions.subtitleScale * 100f) + "%"; }
                }));
                out.add(slider(right, y, BW, new Slider() {
                    public float get() { return GameOptions.subtitleBackground; }
                    public void set(float v) { GameOptions.subtitleBackground = Math.round(v * 20f) / 20f; GameOptions.apply(); }
                    public String label() { return "SUBTITLE BACKGROUND: " + Math.round(GameOptions.subtitleBackground * 100f) + "%"; }
                }));
                y += ROW;
                out.add(button(left, y, full, "MUSIC TITLES: " + onOff(GameOptions.musicToasts) + "  (SHOW EACH NEW PIECE'S NAME)", () -> { GameOptions.musicToasts = !GameOptions.musicToasts; GameOptions.apply(); }));   /* v0.1.132 */
                y += ROW;
                out.add(button(left, y, full, "COLOUR VISION: " + GameOptions.COLORBLIND_NAMES[GameOptions.colorblind] + (GameOptions.colorblind == 0 ? "" : " (FILTER + MARKERS)"),
                        () -> { GameOptions.colorblind = (GameOptions.colorblind + 1) % 4; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "GAMEPAD: " + (GameOptions.gamepad ? (MarshintineGamepad.connectedName().isEmpty() ? "ON (NONE FOUND)" : "ON") : "OFF"), () -> { GameOptions.gamepad = !GameOptions.gamepad; GameOptions.apply(); }));
                out.add(slider(right, y, BW, new Slider() {
                    public float get() { return GameOptions.gamepadLook; }
                    public void set(float v) { GameOptions.gamepadLook = Math.round(v * 100f) / 100f; GameOptions.apply(); }
                    public String label() { return "STICK LOOK SPEED: " + Math.round(GameOptions.gamepadLook * 200f) + "%"; }
                }));
                y += ROW;   // v0.1.27
                out.add(button(left, y, BW, "DAMAGE TILT: " + onOff(GameOptions.damageTilt), () -> GameOptions.damageTilt = !GameOptions.damageTilt));
                out.add(button(right, y, BW, "SHOW HAND: " + onOff(GameOptions.showHand), () -> GameOptions.showHand = !GameOptions.showHand));
                y += ROW;   /* v0.1.153 Mouse Tweaks */
                out.add(button(left, y, BW, "DRAG TWEAKS: " + onOff(GameOptions.mouseTweaks), () -> GameOptions.mouseTweaks = !GameOptions.mouseTweaks));
                out.add(button(right, y, BW, "WHEEL MOVES ITEMS: " + onOff(GameOptions.wheelTweak), () -> GameOptions.wheelTweak = !GameOptions.wheelTweak));
                y += ROW + 24;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case RBIFLICKERS -> {   /* v0.1.196: four pages (Visuals, World, Performance, Tools) with tabs */
                int y = top - 34, tw = (full - 3 * 6) / 4;
                for (int t = 0; t < FLICKER_PAGES.length; t++) { final int tt = t;
                    out.add(button(left + t * (tw + 6), y, tw, (GameOptions.flickersPage == t ? "> " : "") + FLICKER_PAGES[t] + (GameOptions.flickersPage == t ? " <" : ""), () -> GameOptions.flickersPage = tt)); }
                y = top + 8;
                switch (Math.floorMod(GameOptions.flickersPage, FLICKER_PAGES.length)) {
                    case 0 -> {
                        out.add(button(left, y, BW, "GRASSY BRAES: " + onOff(GameOptions.betterGrass), () -> { GameOptions.betterGrass = !GameOptions.betterGrass; GameOptions.apply(); remeshRequested = true; }));
                        out.add(button(right, y, BW, "BETTER SNOW: " + onOff(GameOptions.betterSnow), () -> { GameOptions.betterSnow = !GameOptions.betterSnow; GameOptions.apply(); remeshRequested = true; }));
                        y += ROW;
                        out.add(button(left, y, BW, "SMART LEAVES: " + onOff(GameOptions.smartLeaves), () -> { GameOptions.smartLeaves = !GameOptions.smartLeaves; GameOptions.apply(); remeshRequested = true; }));
                        out.add(button(right, y, BW, "LEAVES: " + (GameOptions.bushyLeaves ? "BUSHY" : "FLAT"), () -> { GameOptions.bushyLeaves = !GameOptions.bushyLeaves; GameOptions.apply(); remeshRequested = true; }));   /* v0.1.192 Grassy Braes */
                        y += ROW;
                        out.add(button(left, y, BW, "EMISSIVE ORES: " + onOff(GameOptions.emissiveOres), () -> { GameOptions.emissiveOres = !GameOptions.emissiveOres; GameOptions.apply(); remeshRequested = true; }));
                        out.add(button(right, y, BW, "CONNECTED TEXTURES: " + onOff(GameOptions.connectedTextures), () -> { GameOptions.connectedTextures = !GameOptions.connectedTextures; GameOptions.apply(); remeshRequested = true; }));
                        y += ROW;
                        out.add(button(left, y, BW, "LIGHT HALOS: " + onOff(GameOptions.lightHalos), () -> { GameOptions.lightHalos = !GameOptions.lightHalos; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "WATER: " + (GameOptions.fancyWater ? "FANCY" : "FAST"), () -> { GameOptions.fancyWater = !GameOptions.fancyWater; GameOptions.apply(); }));
                    }
                    case 1 -> {
                        out.add(button(left, y, BW, "LITTLE LIVES: " + onOff(GameOptions.littleLives), () -> { GameOptions.littleLives = !GameOptions.littleLives; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "SEASONS: " + onOff(GameOptions.seasons), () -> { GameOptions.seasons = !GameOptions.seasons; GameOptions.apply(); }));
                        y += ROW;
                        out.add(button(left, y, BW, "SEA HAAR: " + onOff(GameOptions.seaHaar), () -> { GameOptions.seaHaar = !GameOptions.seaHaar; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "SNOW DRIFTS: " + onOff(GameOptions.snowDrifts), () -> { GameOptions.snowDrifts = !GameOptions.snowDrifts; GameOptions.apply(); }));
                        y += ROW;
                        out.add(button(left, y, BW, "AMBIENT PARTICLES: " + onOff(GameOptions.ambientParticles), () -> { GameOptions.ambientParticles = !GameOptions.ambientParticles; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "LIGHT FLICKER: " + onOff(GameOptions.lightFlicker), () -> { GameOptions.lightFlicker = !GameOptions.lightFlicker; GameOptions.apply(); }));
                        y += ROW;
                        out.add(button(left, y, BW, "VOID FOG: " + onOff(GameOptions.voidFog), () -> { GameOptions.voidFog = !GameOptions.voidFog; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "CLOUDS: " + GameOptions.cloudsLabel(), () -> { GameOptions.nextClouds(); GameOptions.apply(); }));
                    }
                    case 2 -> {
                        out.add(button(left, y, BW, "FAST GPU: " + onOff(GameOptions.preferFastGpu) + (MarshintineFastLane.gpuName.isEmpty() ? "" : " (" + shortGpu(MarshintineFastLane.gpuName) + ")"), () -> { GameOptions.preferFastGpu = !GameOptions.preferFastGpu; GameOptions.apply(); if (GameOptions.preferFastGpu) MarshintineFastLane.preferFastGpu(); }));   /* v0.1.193 Fast Lane */
                        out.add(button(right, y, BW, "VSYNC: " + onOff(GameOptions.vsync), () -> { GameOptions.vsync = !GameOptions.vsync; GameOptions.apply(); vsyncDirty = true; }));
                        y += ROW;
                        out.add(button(left, y, BW, "SMOOTH LIGHTING: " + new String[]{"OFF", "CLASSIC", "ENHANCED"}[GameOptions.aoMode], () -> { GameOptions.aoMode = (GameOptions.aoMode + 1) % 3; GameOptions.apply(); remeshRequested = true; }));
                        out.add(button(right, y, BW, "FAST LANE VIDEO OPTIONS...", () -> MarshintineVideoOptions.open = true));
                    }
                    default -> {
                        out.add(button(left, y, BW, "LAGOMETER: " + onOff(GameOptions.lagometer), () -> { GameOptions.lagometer = !GameOptions.lagometer; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "FPS BADGE: " + onOff(GameOptions.fpsHud), () -> { GameOptions.fpsHud = !GameOptions.fpsHud; GameOptions.apply(); }));
                        y += ROW;
                        out.add(button(left, y, BW, "SHOW COORDINATES: " + onOff(GameOptions.showCoordinates), () -> { GameOptions.showCoordinates = !GameOptions.showCoordinates; GameOptions.apply(); }));
                        out.add(button(right, y, BW, "F3 PAGE: " + MarshintineFieldNotes.PAGES[Math.floorMod(GameOptions.fieldNotesPage, 4)], MarshintineFieldNotes::cycle));
                        y += ROW;
                        out.add(new Widget(left, y, full, BH, "F3 FIELD NOTES: F3+P NEXT PAGE, F3+G CHUNK BORDERS. THE PROFILER PAGE SHOWS THE FRAME WHEEL.", null, null, false));
                    }
                }
                y = top + 8 + 4 * ROW + 24;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case AUDIO -> {
                int y = top;
                out.add(slider(left, y, full, volume("MASTER VOLUME", () -> GameOptions.masterVolume, v -> GameOptions.masterVolume = v)));
                y += ROW + 8;
                out.add(slider(left, y, BW, volume("MUSIC", () -> GameOptions.musicVolume, v -> GameOptions.musicVolume = v)));
                out.add(slider(right, y, BW, volume("BLOCKS AND AMBIENT", () -> GameOptions.blockVolume, v -> GameOptions.blockVolume = v)));
                y += ROW;
                out.add(slider(left, y, BW, volume("MOBS", () -> GameOptions.mobVolume, v -> GameOptions.mobVolume = v)));
                out.add(slider(right, y, BW, volume("WEATHER", () -> GameOptions.weatherVolume, v -> GameOptions.weatherVolume = v)));
                y += ROW;   // v0.1.28: the output and its buffer
                out.add(button(left, y, BW, "OUTPUT BUFFER: " + GameOptions.AUDIO_BUFFER_NAMES[GameOptions.audioBuffer], () -> { GameOptions.audioBuffer = (GameOptions.audioBuffer + 1) % 3; MarshintineAudioMixer.reopen = true; }));
                out.add(new Widget(right, y, BW, BH, "OUTPUT: " + MarshintineAudioMixer.outputText(), null, null, false));
                y += ROW + 24;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case CONTROLS -> {   // v0.1.27: mouse, touchpad and toggle options; the bindings have their own page
                int y = top;
                out.add(slider(left, y, BW, new Slider() {
                    public float get() { return GameOptions.mouseSensitivity; }
                    public void set(float v) { GameOptions.mouseSensitivity = Math.round(v * 100f) / 100f; GameOptions.apply(); }
                    public String label() { return "SENSITIVITY: " + Math.round(GameOptions.mouseSensitivity * 200f) + "%"; }
                }));
                out.add(button(right, y, BW, "INVERT MOUSE Y: " + onOff(GameOptions.invertMouseY), () -> { GameOptions.invertMouseY = !GameOptions.invertMouseY; GameOptions.apply(); }));
                y += ROW;
                out.add(slider(left, y, BW, new Slider() {
                    public float get() { return (GameOptions.scrollSensitivity - 0.25f) / 2.75f; }
                    public void set(float v) { GameOptions.scrollSensitivity = Math.round((0.25f + v * 2.75f) * 20f) / 20f; }
                    public String label() { return "SCROLL SPEED: " + Math.round(GameOptions.scrollSensitivity * 100f) + "%"; }
                }));
                out.add(button(right, y, BW, "INVERT SCROLL: " + onOff(GameOptions.invertScroll), () -> GameOptions.invertScroll = !GameOptions.invertScroll));
                y += ROW;
                out.add(button(left, y, BW, "CTRL+CLICK AS USE: " + onOff(GameOptions.ctrlClickUse), () -> GameOptions.ctrlClickUse = !GameOptions.ctrlClickUse));
                out.add(button(right, y, BW, "RAW MOUSE INPUT: " + onOff(GameOptions.rawMouse), () -> { GameOptions.rawMouse = !GameOptions.rawMouse; rawMouseDirty = true; }));
                y += ROW;
                out.add(button(left, y, BW, "BREAK: " + (GameOptions.toggleAttack ? "TAP TO TOGGLE" : "HOLD"), () -> { GameOptions.toggleAttack = !GameOptions.toggleAttack; MarshintineControls.releaseMouseLatches(); }));
                out.add(button(right, y, BW, "AUTO-JUMP: " + onOff(GameOptions.autoJump), () -> { GameOptions.autoJump = !GameOptions.autoJump; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "SNEAK: " + (GameOptions.toggleSneak ? "TOGGLE" : "HOLD"), () -> { GameOptions.toggleSneak = !GameOptions.toggleSneak; MarshintineControls.clearLatches(); }));
                out.add(button(right, y, BW, "SPRINT: " + (GameOptions.toggleSprint ? "TOGGLE" : "HOLD"), () -> { GameOptions.toggleSprint = !GameOptions.toggleSprint; MarshintineControls.clearLatches(); }));
                y += ROW;
                out.add(button(left, y, BW, "TOUCHPAD PRESET", () -> {   // one click: what most trackpad players want
                    GameOptions.toggleAttack = true; GameOptions.ctrlClickUse = true; GameOptions.rawMouse = false; rawMouseDirty = true;
                    GameOptions.scrollSensitivity = 0.5f; MarshintineControls.clearLatches();
                }));
                out.add(button(right, y, BW, "MOUSE PRESET", () -> {
                    GameOptions.toggleAttack = false; GameOptions.ctrlClickUse = MarshintineControls.isMac(); GameOptions.scrollSensitivity = 1f; MarshintineControls.clearLatches();
                }));
                y += ROW + 8;
                out.add(button(left, y, BW, "KEY BINDS...", () -> { page = Page.KEYBINDS; bindPage = 0; }));
                out.add(button(right, y, BW, "CONTROLLER...", () -> page = Page.GAMEPAD));   /* v0.1.184 */
                y += ROW + 16;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case GAMEPAD -> {   /* v0.1.184 Controller Overhaul: layout, sticks, prompts, and every button rebound by pressing it */
                int y = Math.max(40, h / 2 - 250);
                MarshintinePadBinds.Family fam = MarshintineGamepad.family();
                String pad = MarshintineGamepad.connectedName();
                out.add(button(left, y, BW, "CONTROLLER: " + (GameOptions.gamepad ? (pad.isEmpty() ? "ON (NONE FOUND)" : "ON") : "OFF"), () -> { GameOptions.gamepad = !GameOptions.gamepad; GameOptions.apply(); }));
                out.add(button(right, y, BW, "LAYOUT: " + MarshintinePadBinds.layout, () -> { MarshintinePadBinds.Layout[] ls = MarshintinePadBinds.Layout.values(); MarshintinePadBinds.layout = ls[(MarshintinePadBinds.layout.ordinal() + 1) % ls.length]; GameOptions.apply(); }));
                y += ROW;
                out.add(slider(left, y, BW, new Slider() {
                    public float get() { return GameOptions.gamepadLook; }
                    public void set(float v) { GameOptions.gamepadLook = Math.round(v * 100f) / 100f; GameOptions.apply(); }
                    public String label() { return "LOOK SPEED: " + Math.round(GameOptions.gamepadLook * 200f) + "%"; }
                }));
                out.add(slider(right, y, BW, new Slider() {
                    public float get() { return (GameOptions.gamepadLookY - 0.25f) / 1.25f; }
                    public void set(float v) { GameOptions.gamepadLookY = Math.round((0.25f + v * 1.25f) * 20f) / 20f; GameOptions.apply(); }
                    public String label() { return "UP AND DOWN: " + Math.round(GameOptions.gamepadLookY * 100f) + "% OF ACROSS"; }
                }));
                y += ROW;
                out.add(slider(left, y, BW, new Slider() {
                    public float get() { return (GameOptions.gamepadDeadzone - 0.05f) / 0.35f; }
                    public void set(float v) { GameOptions.gamepadDeadzone = Math.round((0.05f + v * 0.35f) * 100f) / 100f; GameOptions.apply(); }
                    public String label() { return "DEAD ZONE: " + Math.round(GameOptions.gamepadDeadzone * 100f) + "%"; }
                }));
                out.add(button(right, y, BW, "AIM CURVE: " + MarshintinePadBinds.CURVES[GameOptions.gamepadCurve], () -> { GameOptions.gamepadCurve = (GameOptions.gamepadCurve + 1) % 3; GameOptions.apply(); }));
                y += ROW;
                out.add(button(left, y, BW, "INVERT LOOK (PAD): " + onOff(GameOptions.gamepadInvertY), () -> { GameOptions.gamepadInvertY = !GameOptions.gamepadInvertY; GameOptions.apply(); }));
                out.add(slider(right, y, BW, new Slider() {
                    public float get() { return GameOptions.gamepadPointer; }
                    public void set(float v) { GameOptions.gamepadPointer = Math.round(v * 100f) / 100f; GameOptions.apply(); }
                    public String label() { return "MENU POINTER SPEED: " + Math.round(GameOptions.gamepadPointer * 200f) + "%"; }
                }));
                y += ROW;
                out.add(button(left, y, BW, "BUTTON PROMPTS: " + onOff(GameOptions.gamepadPrompts), () -> { GameOptions.gamepadPrompts = !GameOptions.gamepadPrompts; GameOptions.apply(); }));
                out.add(button(right, y, BW, "RESET BUTTONS", () -> { MarshintinePadBinds.resetCustom(); MarshintinePadBinds.layout = MarshintinePadBinds.Layout.CLASSIC; GameOptions.apply(); }));
                y += ROW + 10;
                MarshintinePadBinds.Action[] acts = MarshintinePadBinds.Action.values();
                for (int i = 0; i < acts.length; i++) {
                    MarshintinePadBinds.Action a = acts[i];
                    boolean wait = MarshintineGamepad.awaiting == a;
                    String lab = a.label + ": " + (wait ? "> PRESS A BUTTON <" : MarshintinePadBinds.label(fam, MarshintinePadBinds.input(a)));
                    out.add(button(i % 2 == 0 ? left : right, y, BW, lab, () -> MarshintineGamepad.awaiting = MarshintineGamepad.awaiting == a ? null : a));
                    if (i % 2 == 1) y += ROW - 4;
                }
                y += ROW + 6;
                out.add(button(cx - BW / 2, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
            case KEYBINDS -> {   // v0.1.27: every action, keyboard or mouse, a page at a time
                int y = Math.max(56, h / 2 - 236);
                GameOptions.Key[] keys = BIND_ORDER;
                int pages = (keys.length + BINDS_PER_PAGE - 1) / BINDS_PER_PAGE;
                bindPage = Math.max(0, Math.min(pages - 1, bindPage));
                int from = bindPage * BINDS_PER_PAGE, to = Math.min(keys.length, from + BINDS_PER_PAGE), n = to - from;
                int kh = 26, krow = kh + 5, half = (n + 1) / 2;
                for (int i = 0; i < n; i++) {
                    GameOptions.Key k = keys[from + i];
                    int col = i < half ? 0 : 1, rowI = i < half ? i : i - half;
                    int bx = col == 0 ? left : right, by = y + rowI * krow;
                    boolean waiting = awaitingKey == k;
                    boolean clash = !waiting && clashes(k);
                    String val = waiting ? "> PRESS A KEY OR BUTTON <" : GameOptions.keyName(k.code) + (clash ? " (TWICE)" : "");
                    out.add(new Widget(bx, by, BW, kh, k.label.toUpperCase() + ": " + val, () -> awaitingKey = (awaitingKey == k ? null : k), null, waiting || clash));
                }
                y += half * krow + 12;
                final int pg = pages;
                out.add(button(left, y, BW, "< PAGE " + (bindPage + 1) + " OF " + pages, () -> { bindPage = (bindPage + pg - 1) % pg; awaitingKey = null; }));
                out.add(button(right, y, BW, "PAGE " + ((bindPage + 1) % pages + 1) + " >", () -> { bindPage = (bindPage + 1) % pg; awaitingKey = null; }));
                y += ROW;
                out.add(button(left, y, BW, "RESET KEYS", () -> { GameOptions.resetKeys(); awaitingKey = null; }));
                out.add(button(right, y, BW, "DONE", MarshintineSettingsScreen::done));
            }
        }
        return out;
    }

    private static boolean clashes(GameOptions.Key k) {
        for (GameOptions.Key o : GameOptions.Key.values()) if (o != k && o.code == k.code) return true;
        return false;
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    private static Widget button(int x, int y, int w, String label, Runnable r) { return new Widget(x, y, w, BH, label, r, null, false); }

    private static Widget slider(int x, int y, int w, Slider s) { return new Widget(x, y, w, BH, null, null, s, false); }

    private static Slider volume(String name, java.util.function.Supplier<Float> g, java.util.function.Consumer<Float> s) {
        return new Slider() {
            public float get() { return g.get(); }
            public void set(float v) { s.accept(Math.round(v * 100f) / 100f); GameOptions.apply(); }
            public String label() { return name + ": " + (g.get() <= 0.001f ? "OFF" : GameOptions.percent(g.get())); }
        };
    }

    // ---------------------------------------------------------------------------------------------
    // Input
    // ---------------------------------------------------------------------------------------------

    public static boolean handleClick(double mx, double my, int w, int h, long window) {
        if (!open) return false;
        java.util.List<Widget> ws = layout(w, h);
        for (int i = 0; i < ws.size(); i++) {
            Widget wd = ws.get(i);
            if (!wd.hit(mx, my)) continue;
            if (wd.slider != null) { dragSlider = i; setSlider(wd, mx); }
            else if (wd.onClick != null) { wd.onClick.run(); SoundEngine.playUiClick(); }
            return true;
        }
        if (awaitingKey != null) awaitingKey = null; // clicking elsewhere cancels a rebind
        return true;
    }

    /** Mouse moved with the left button held: drags the slider grabbed by the last click. */
    public static void handleDrag(double mx, double my, int w, int h) {
        if (!open || dragSlider < 0) return;
        java.util.List<Widget> ws = layout(w, h);
        if (dragSlider < ws.size() && ws.get(dragSlider).slider != null) setSlider(ws.get(dragSlider), mx);
    }

    public static void releaseDrag() { dragSlider = -1; }

    private static void setSlider(Widget wd, double mx) {
        float v = (float) ((mx - (wd.x + 4)) / Math.max(1, wd.w - 8));
        wd.slider.set(Math.max(0f, Math.min(1f, v)));
    }

    // ---------------------------------------------------------------------------------------------
    // Drawing (dark purple buttons with the pink border, like the rest of the menus)
    // ---------------------------------------------------------------------------------------------

    public static void render(BetaMenuSystem menu, int w, int h) {
        if (!open) return;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.08f, 0.06f, 0.11f, 1f);   // v0.1.27: opaque, so the pause menu never shows through
        rect(0, 0, w, h);

        int cx = w / 2;
        String title = switch (page) {
            case MAIN -> "OPTIONS"; case VIDEO -> "VIDEO SETTINGS"; case RBIFLICKERS -> "RBIFLICKERS";
            case AUDIO -> "AUDIO AND MUSIC"; case CONTROLS -> "MOUSE, TOUCHPAD AND CONTROLS"; case KEYBINDS -> "KEY BINDS";
            case EFFECTS -> "WATER, BLOOM AND HAAR"; case ACCESS -> "ACCESSIBILITY"; case GAMEPAD -> "CONTROLLER";
        };
        java.util.List<Widget> ws = layout(w, h);
        int titleY = ws.isEmpty() ? 40 : ws.get(0).y - 46;
        menu.drawCentered(cx, titleY, title, 2.6f, 0.99f, 0.97f, 0.98f);
        if (page == Page.KEYBINDS) menu.drawCentered(cx, titleY + 26, "CLICK AN ACTION, THEN PRESS A KEY OR MOUSE BUTTON. ESC CANCELS.", 1.1f, 0.72f, 0.65f, 0.77f);
        if (page == Page.GAMEPAD) menu.drawCentered(cx, titleY + 26, MarshintineGamepad.connectedName().isEmpty() ? "NO CONTROLLER FOUND: PLUG ONE IN ANY TIME" : MarshintineGamepad.connectedName().toUpperCase(java.util.Locale.ROOT) + "  (" + MarshintineGamepad.family() + " BUTTONS)  CLICK AN ACTION, THEN PRESS ITS BUTTON", 1.1f, 0.72f, 0.65f, 0.77f);
        if (page == Page.CONTROLS) menu.drawCentered(cx, titleY + 26, "TOUCHPAD: TRY THE PRESET, OR BIND BREAK AND PLACE TO KEYS IN KEY BINDS", 1.1f, 0.72f, 0.65f, 0.77f);

        double mx = menu.mouseX, my = menu.mouseY;
        for (Widget wd : ws) {
            boolean hover = wd.hit(mx, my);
            if (wd.slider != null) drawSlider(menu, wd, hover);
            else drawButton(menu, wd, hover);
        }
        if (!lastSaveNote.isEmpty()) menu.drawCentered(cx, h - 30, lastSaveNote, 1.3f, 0.96f, 0.45f, 0.45f);
        glEnable(GL_TEXTURE_2D);
    }

    private static void drawButton(BetaMenuSystem menu, Widget wd, boolean hover) {
        glColor3f(hover ? 0.24f : 0.18f, hover ? 0.18f : 0.14f, hover ? 0.30f : 0.22f);
        rect(wd.x, wd.y, wd.w, wd.h);
        float br = wd.highlight ? 1.0f : 0.96f, bg = wd.highlight ? 0.82f : (hover ? 0.62f : 0.45f), bb = wd.highlight ? 0.40f : 0.71f;
        outline(wd.x, wd.y, wd.w, wd.h, br, bg, bb);
        float s = wd.h < BH ? 1.4f : 1.6f;
        fitText(menu, wd.x + wd.w / 2, wd.y + (wd.h - (int) (6 * s)) / 2, wd.label, s, wd.w - 12);
    }

    private static void drawSlider(BetaMenuSystem menu, Widget wd, boolean hover) {
        glColor3f(0.11f, 0.09f, 0.14f);
        rect(wd.x, wd.y, wd.w, wd.h);
        float v = Math.max(0f, Math.min(1f, wd.slider.get()));
        int fill = (int) ((wd.w - 8) * v);
        glColor3f(0.42f, 0.18f, 0.36f);
        rect(wd.x + 4, wd.y + 4, fill, wd.h - 8);
        int knobX = wd.x + 4 + fill - 4;
        glColor3f(hover ? 1.0f : 0.96f, hover ? 0.62f : 0.45f, hover ? 0.82f : 0.71f);
        rect(knobX, wd.y + 2, 8, wd.h - 4);
        outline(wd.x, wd.y, wd.w, wd.h, 0.96f, hover ? 0.62f : 0.45f, 0.71f);
        fitText(menu, wd.x + wd.w / 2, wd.y + (wd.h - 10) / 2, wd.slider.label(), 1.6f, wd.w - 12);
    }

    /** Centred text, shrunk to fit inside maxW pixels. */
    private static void fitText(BetaMenuSystem menu, int cx, int y, String text, float s, int maxW) {
        float fit = Math.min(s, maxW / Math.max(1f, text.length() * 6f));
        int yy = y + (int) ((s - fit) * 3f);
        menu.drawCentered(cx, yy, text, fit, 0.99f, 0.97f, 0.98f);
    }

    private static void rect(int x, int y, int w, int h) {
        glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
    }

    private static void outline(int x, int y, int w, int h, float r, float g, float b) {
        glColor3f(r, g, b); glLineWidth(2.0f);
        glBegin(GL_LINE_LOOP); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
    }

    /** True while the options are open and a slider is held (the game skips other drag handling). */
    public static boolean dragging() { return open && dragSlider >= 0; }
    /** v0.1.193: a graphics card's name short enough for a button. */
    static String shortGpu(String g) { String t = g.replaceAll("(?i)\\(R\\)|\\(TM\\)", "").replaceAll("\\s*\\(.*$", "").replaceAll("(?i)/PCIe/SSE2|Graphics|Corporation|NVIDIA |AMD |Intel ", "").replaceAll("\\s+", " ").trim(); return t.length() > 18 ? t.substring(0, 18) : t; }

}
