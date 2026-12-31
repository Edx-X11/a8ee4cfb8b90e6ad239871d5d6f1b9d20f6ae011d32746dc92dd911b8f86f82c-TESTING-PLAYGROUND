package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Developer tool: takes a scripted set of screenshots for the docs and the wiki, then quits. Off unless the game is
 * started with {@code -Dmarshintine.showcase=<script file>}; it never runs for players.
 *
 * <p>Script lines (# starts a comment): {@code seed <n>}, {@code out <folder>}, {@code settle <seconds>}, {@code dimension <n>}, then one
 * shot per line (and optionally {@code distance <chunks>}): {@code shot <name> <x> <z> <height above ground> <yaw> <pitch> <time 0..1> <clear|rain|snow> [hud]}.
 * A shot may give {@code y=<n>} instead of a height to place the camera at an absolute Y.
 */
public final class MarshintineShowcase {
    private MarshintineShowcase() { }
    public static final String SCRIPT = System.getProperty("marshintine.showcase");
    public static final boolean ON = SCRIPT != null;

    static final java.util.Set<String> spawned = new java.util.HashSet<>();
    record Shot(String name, double x, double z, String height, float yaw, float pitch, float time, String weather, boolean hud, String page) { }
    static final List<Shot> SHOTS = new ArrayList<>();
    static final List<String[]> MASONS = new ArrayList<>();   /* v0.1.160 shaped x y z shape facing mat meta flip | runecut x y z rune faces mat meta */
    static boolean PLACE_ONCE;
    static final List<String[]> CORETEXTS = new ArrayList<>(); static int[] CORE_AT;   /* v0.1.197 */
    static final List<int[]> WORKSHOPS = new ArrayList<>(), TREES = new ArrayList<>(), POTPLANTS = new ArrayList<>(), JARFILLS = new ArrayList<>(), RACKHANGS = new ArrayList<>(), LARDER = new ArrayList<>();
    static final List<double[]> DROP_AT = new ArrayList<>();   /* v0.1.225 loose things set down for the shot (x y z id), once */
    static final List<double[]> MOB_AT = new ArrayList<>();   /* v0.1.247 creatures set down for the shot (x y z kind), once */
    static final List<int[]> KIT = new ArrayList<>(), PLACES = new ArrayList<>(), CANDLE_COLS = new ArrayList<>(), STANDS = new ArrayList<>();
    static final List<String[]> BANNERS = new ArrayList<>(), BEDS = new ArrayList<>();   /* v0.1.153 */
    static int XP_LEVEL = -1;
    static final int[] ARMOUR = new int[4];
    static final int[] BAUBLES = new int[8]; static int[] CANISTERS = {0, 0};   /* v0.1.112 */
    static long seed = 1L; static int dimension; static final List<double[]> SHIPS = new ArrayList<>(); static Path out = Paths.get("showcase"); static double settle = 20; static String bookText, bookTitle; static String ANVIL_NAME = null;   /* v0.1.162 */ public static boolean CLEAN = false;   /* v0.1.163 */
    static final List<int[]> KILN_FIRES = new ArrayList<>(), CHEST_LIDS = new ArrayList<>(); static int[] CHEST_UI_AT;
    static int[] ANCHOR = null; static int ANCHOR_Y = Integer.MIN_VALUE;
    static final int ANCHORED = Integer.MIN_VALUE + 4000;
    /** "a3" is three above the anchor's ground (kept as a marker until the land is there), anything else a plain height. */
    static boolean isBlank(java.awt.image.BufferedImage im) { for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if ((im.getRGB(x, y) >>> 24) != 0) return false; return true; }
    static int anchorY(String v) { return v.startsWith("a") ? ANCHORED + Integer.parseInt(v.substring(1)) : Integer.parseInt(v); }
    static boolean anchorReady(MarshintineGameApp g) {
        if (ANCHOR == null) return true;
        if (ANCHOR_Y != Integer.MIN_VALUE) return true;
        if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(ANCHOR[0], 16), Math.floorDiv(ANCHOR[1], 16)))) return false;
        for (int yy = 900; yy > 0; yy--) { int b = g.chunkWorld.getBlockIfLoaded(ANCHOR[0], yy, ANCHOR[1]) & 0xFF; if (b != 0 && b != 5 && b != 97 && b != 9 && b != 13) { ANCHOR_Y = yy; System.out.println("[SHOWCASE] anchor ground " + yy); return true; } }
        return false;
    }
    static int resolveY(int y) { return y >= ANCHORED - 1000 && y < ANCHORED + 1000 ? ANCHOR_Y + (y - ANCHORED) : y; }
    static int index = -1, frames; static double shotStart; static boolean started;

    static void load() {
        try {
            for (String raw : Files.readAllLines(Paths.get(SCRIPT))) {
                String l = raw.replaceAll("#.*", "").trim();
                if (l.isEmpty()) continue;
                String[] p = l.split("\\s+");
                switch (p[0]) {
                    case "seed" -> seed = Long.parseLong(p[1]);
                    case "out" -> out = Paths.get(p[1]);
                    case "settle" -> settle = Double.parseDouble(p[1]);
                    case "ship" -> SHIPS.add(new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4]), Double.parseDouble(p[5])});   // v0.1.26: kind x y z yaw
                    case "dimension" -> dimension = Integer.parseInt(p[1]);   // v0.1.22: 1 the Misty Veil, 2 the Hollow
                    case "preset" -> MarshintineGameApp.newRealmPreset = MarshintinePresets.of(p[1]);   // v0.1.45: the showcase realm's world type
                    case "anvilname" -> ANVIL_NAME = l.substring(9).trim();   /* v0.1.162 an _anvil shot names the sword instead */
                    case "booktext" -> bookText = l.substring(8).trim().replace("\\n", "\n");   // v0.1.39: a _lore shot shows this page instead
                    case "booktitle" -> bookTitle = l.substring(9).trim();
                    case "fardetail" -> GameOptions.farDetail = Integer.parseInt(p[1]);   /* v0.1.158 */
                    case "cloudmap" -> MarshintineVolumetricClouds.cloudMapPath = p[1];   /* v0.1.158 try a painted cloud map */
                    case "shaped", "runecut", "stair" -> MASONS.add(p);   /* v0.1.160; v0.1.164 stair x y z facing mat meta flip: laid stairs that join */
                    case "chestui" -> CHEST_UI_AT = new int[]{Integer.parseInt(p[1]), anchorY(p[2]), Integer.parseInt(p[3])};   /* v0.1.165 a shot named _chestui opens this chest (both halves filled) */
                    case "chestlid" -> CHEST_LIDS.add(new int[]{Integer.parseInt(p[1]), anchorY(p[2]), Integer.parseInt(p[3])});   /* v0.1.165 a chest with its lid held open */
                    case "kilnfire" -> KILN_FIRES.add(new int[]{Integer.parseInt(p[1]), anchorY(p[2]), Integer.parseInt(p[3])});   /* v0.1.164 a kiln with fuel and stone in it, burning */
                    case "signink" -> SIGN_INKS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4])});   /* v0.1.161 x y z flags (1 glow, 2 wax) */
                    case "cloudheight" -> MarshintineVolumetricClouds.cloudHeightPath = p[1];   /* v0.1.159 and a painted height map */
                    case "distance" -> { GameOptions.renderDistance = Integer.parseInt(p[1]); MarshintineRenderTuning.renderDistance = MarshintineFarTerrain.nearChunks(GameOptions.renderDistance); }   /* v0.1.157 up to 100 */
                    case "place" -> PLACES.add(new int[]{Integer.parseInt(p[1]), p[2].startsWith("g") ? Integer.MIN_VALUE + Integer.parseInt(p[2].substring(1)) : anchorY(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), p.length > 5 ? Integer.parseInt(p[5]) : 0});   // v0.1.92: x y z id meta (y "g1" = one above the ground)
                    case "baubles" -> { String[] q = p[1].split(","); for (int i = 0; i < 8 && i < q.length; i++) BAUBLES[i] = Integer.parseInt(q[i]); }   /* v0.1.112: amulet,ring,ring,belt,charm,charm,back,head */
                    case "canisters" -> CANISTERS = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2])};
                    case "xp" -> XP_LEVEL = Integer.parseInt(p[1]);   // v0.1.92
                    case "armour" -> { String[] q = p[1].split(","); for (int i = 0; i < 4 && i < q.length; i++) ARMOUR[i] = Integer.parseInt(q[i]); }   // v0.1.93 helmet,chest,legs,boots
                    case "book" -> GameOptions.recipeBook = Boolean.parseBoolean(p[1]);   // v0.1.93
                    case "kit" -> { KIT.clear(); for (String e : p[1].split(",")) { String[] q = e.split(":"); KIT.add(new int[]{Integer.parseInt(q[0]), q.length > 1 ? Integer.parseInt(q[1]) : 1, q.length > 2 ? Integer.parseInt(q[2]) : 0}); } }   // v0.1.91: slots from 0 as id:count:tag
                    case "title" -> { TITLE = p[1]; MarshintinePanoramaWorld.OVERRIDE = new long[]{Long.parseLong(p[2]), Long.parseLong(p[3]), Long.parseLong(p[4])}; }   // v0.1.65: the title screen over a seed and spot
                    case "signtext" -> SIGN_TEXTS.add(new String[]{p[1], p[2], p[3], l.substring(l.indexOf(p[4], l.indexOf(p[3]) + p[3].length())).trim().replace("\\n", "\n").replace('~', '#')});   /* v0.1.143: x y z facing[,dye]|lines (v0.1.161: ~rrggbb for a dye colour, # starts a comment here) */
                    case "veilportal", "skygate", "voidgate" -> FX_GATES.add(new int[]{p[0].equals("veilportal") ? 0 : p[0].equals("skygate") ? 1 : 2, Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])});   /* v0.1.147 portals for the particle shots */
                    case "banner", "wallbanner", "fenceflag", "bed" -> (p[0].equals("bed") ? BEDS : BANNERS).add(p);   /* v0.1.154 fenceflag x y z flag deg */   /* v0.1.153 banner x y z flag deg | wallbanner x y z flag deg | bed x y z colour dir flag|- */
                    case "stand" -> STANDS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), p[6].equals("-") ? -1 : p[6].startsWith("@") ? -2 - Integer.parseInt(p[6].substring(1)) : Integer.parseInt(p[6].replace("#", ""), 16)});   /* v0.1.153 @id: a set of four armour ids from id (helmet, chest, legs, boots) */   /* v0.1.152 an armour stand in a dyed leather set: x y z facing pose RRGGBB (- for plain) */
                    case "candlecol" -> CANDLE_COLS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4].replace("#", ""), 16)});   /* v0.1.151 a Dyeable Candle's colour: x y z RRGGBB */
                    case "span" -> SCENE_SPANS.add(new MarshintineRopes.Span(0, Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7]), p.length > 8 ? Integer.parseInt(p[8]) : 0));   /* v0.1.204 span ax ay az bx by bz style bulbs */
                    case "garronstyle" -> { int[] q = new int[9]; for (int i = 1; i < p.length && i <= 9; i++) q[i - 1] = p[i].startsWith("a") ? anchorY(p[i]) : Integer.parseInt(p[i]); GARRON_STYLES.add(q); }   /* v0.1.201 coat saddled pack leash kx ky kz baby, for each posed garron in turn */
                    case "bee" -> BEES.add(new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4]), p.length > 5 ? Double.parseDouble(p[5]) : 0});   /* v0.1.150 a bee hovering for a close-up: x y z yaw flags (1 pollen, 2 angry, 4 baby) */
                    case "anchor" -> ANCHOR = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2])};   /* v0.1.163 heights written a<N> are N above the ground at this column */
                    case "fill" -> { int x0 = Integer.parseInt(p[1]), x1 = Integer.parseInt(p[4]), z0 = Integer.parseInt(p[3]), z1 = Integer.parseInt(p[6]);   /* v0.1.163 fill x0 y0 z0 x1 y1 z1 id [meta] */
                        int y0 = anchorY(p[2]), y1 = anchorY(p[5]), id = Integer.parseInt(p[7]), mt = p.length > 8 ? Integer.parseInt(p[8]) : 0;
                        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) PLACES.add(new int[]{x, y, z, id, mt}); }
                    case "rackhang" -> RACKHANGS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6]), Integer.parseInt(p[7])});   /* v0.1.182 a drying rack: x y z and four items */
                    case "rainbow" -> MarshintineRainbow.hold = true;   /* v0.1.190 */
                    case "coretext" -> CORETEXTS.add(new String[]{p[1], p[2], p[3], p[4], raw.trim().split("\\s+", 6).length > 5 ? raw.trim().split("\\s+", 6)[5] : ""   /* the raw line: core text keeps its # notes */});   /* v0.1.197 coretext x y z commands|script TEXT (\n for new lines) */
                    case "kettle" -> { int[] q = new int[]{2, Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), p.length > 5 ? Integer.parseInt(p[5]) : 0}; LARDER.add(q); }   /* v0.1.188 kettle x y z herb|tea [cups] */
                    case "potfill", "serve" -> { int[] q = new int[p.length]; q[0] = p[0].equals("serve") ? 1 : 0; for (int i = 1; i < p.length; i++) q[i] = Integer.parseInt(p[i]); LARDER.add(q); }   /* v0.1.185 potfill x y z servings result | potfill x y z 0 ingredients..., serve x y z item */
                    case "jarfill" -> JARFILLS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6])});   /* v0.1.181 a filled jar: x y z food count pickled */
                    case "potplant" -> POTPLANTS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4])});   /* v0.1.180 a planted flower pot: x y z item */
                    case "workshop" -> WORKSHOPS.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5])});   /* v0.1.177 a working smokehouse or bloomery: x y z kind count (always fuelled) */
                    case "tree" -> TREES.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]), p.length > 5 ? Integer.parseInt(p[5]) : 1});   /* v0.1.178 a Highland Woods tree: x y z species seed */
                    case "mob" -> MOB_AT.add(new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), Integer.parseInt(p[4])});   /* v0.1.247 */
                    case "drop" -> DROP_AT.add(new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), Integer.parseInt(p[4])});   /* v0.1.225 */
                    case "placeonce" -> PLACE_ONCE = true;   /* v0.1.176: placed blocks are set once, never put back (they must come back from disk) */
                    case "clean" -> CLEAN = true;   /* v0.1.163 beauty shots: no HUD, no titles, no chat or toasts */
                    case "hold" -> HOLD = Integer.parseInt(p[1]);   /* v0.1.147 an item in hand (the Wayfinder) */
                    case "ucpower" -> UC_POWER = true;   /* v0.1.137: the Undercity Station in the shots is woken */
                    case "farmdemo" -> FARM_DEMO = true;   // v0.1.71: a farm on the stage (needs "stage")
                    case "stage" -> STAGE = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])};   // v0.1.67: an open grass yard (x y z = its centre floor)
                    case "nerodemo" -> NERO_DEMO = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])};   // v0.1.62: an underground garden lit by NeroStone
                    case "brightness" -> { GameOptions.brightness = Float.parseFloat(p[1]); MarshintineSettingsScreen.gammaBrightness = GameOptions.brightness; }   // v0.1.59: the brightness slider, for cave shots
                    case "betterlight" -> { GameOptions.betterLight = !p[1].equals("off"); MarshintineBetterLight.enabled = GameOptions.betterLight; }   /* v0.1.148: compare a shot with and without Better Light */
                    case "bloom" -> GameOptions.bloom = !p[1].equals("off");   // v0.1.29: compare a shot with and without bloom
                    case "shot" -> SHOTS.add(new Shot(p[1], Double.parseDouble(p[2]), Double.parseDouble(p[3]), p[4], Float.parseFloat(p[5]), Float.parseFloat(p[6]),
                            Float.parseFloat(p[7]), p[8], p.length > 9 && p[9].equals("hud"), java.util.Arrays.stream(p).filter(t -> t.startsWith("page=")).map(t -> t.substring(5)).findFirst().orElse(null)));   // v0.1.27 page=CONTROLS opens that options page
                    default -> { }
                }
            }
        } catch (Exception e) { System.out.println("[SHOWCASE] bad script: " + e); }
    }

    /** Called once a frame before anything else. */
    static void beforeFrame(MarshintineGameApp g, long window) {
        if (!started && TITLE == null) { load(); if (TITLE != null) { shotStart = glfwGetTime(); return; } }
        if (TITLE != null) return;   // v0.1.65: stay on the title screen; afterRender takes the picture
        if (!started) {
            started = true; if (SHOTS.isEmpty()) load();
            System.out.println("[SHOWCASE] " + SHOTS.size() + " shots, seed " + seed + " -> " + out.toAbsolutePath());
            g.activeRealmName = "showcase_" + seed; g.activeRealmSeed = seed;
            g.worldLifecycle.initRealm(g.worldLifecycle.projectFor(seed));
            MarshintineRegionStorage.openRegions(g.activeRealmName, g.activeRealmSeed, g.chunkWorld);   /* v0.1.176: shots stream their chunks like the game */
            g.menu.screen = BetaMenuSystem.Screen.IN_GAME;
            if (dimension != g.veil.dimension) g.veil.switchDimension(dimension);   /* v0.1.125: a script with no world set starts in the Highlands, whatever the last run saved */
            for (double[] s : SHIPS) g.airships.add(new MarshintineAirships.Ship(s[1], s[2], s[3], (float) s[4], (int) s[0], g.nextShipId++));
            g.creative = true; g.flying = true;
            next(g, window);
        }
        if (index < 0 || index >= SHOTS.size()) return;
        if (NERO_DEMO != null && !neroBuilt) buildNeroDemo(g);
        if (STAGE != null && !stageBuilt) buildStage(g);
        if (!SCENE_SPANS.isEmpty() && MarshintineRopes.SPANS.isEmpty()) MarshintineRopes.SPANS.addAll(SCENE_SPANS);   /* v0.1.204 */
        for (int i = 0; i < POSED_MOBS.size(); i++) {   // v0.1.67: creatures placed for a portrait hold their spot, mid-stride
            MarshintineGameApp.MobEntity pm = POSED_MOBS.get(i); double[] p0 = POSED.get(i);
            pm.x = p0[0]; pm.z = p0[1]; pm.yaw = pm.bodyYaw = (float) p0[2]; pm.headYaw = 0; pm.headPitch = -6f;
            pm.state = 0; pm.stateTimer = 5f; pm.walkAmount = 0.8f; pm.walkPhase = 1.1f + i * 0.7f; pm.vx = pm.vz = 0;
            if (MarshintineFoxes.owns(pm.kind) && index < SHOTS.size()) {   /* v0.1.221 _sleep _sit _stalk _dig _carry _snow: a fox or badger's pose */
                String nm = SHOTS.get(index).name(); MarshintineFoxes.Ways fw = MarshintineFoxes.of(pm);
                java.util.List<Integer> pins = new java.util.ArrayList<>();
                for (String[] tk : new String[][]{{"_sleep", "1"}, {"_sit", "2"}, {"_stalk", "3"}, {"_dig", "4"}, {"_stand", "5"}}) { int at = nm.indexOf(tk[0]); while (at >= 0) { pins.add(Integer.parseInt(tk[1])); at = nm.indexOf(tk[0], at + 1); } }
                fw.pin = pins.isEmpty() ? 0 : pins.get(i % pins.size());
                if (fw.pin != 0 && fw.pin != 5 && fw.pin != 3) pm.walkAmount = 0f;
                if (nm.contains("_carry") && i % 2 == 1) fw.item = MarshintineItemRegistry.RAW_VENISON;
                if (nm.contains("_snow") && pm.kind == MarshintineFoxes.FOX && i % 2 == 0) { pm.coat |= MarshintineFoxes.SNOW; pm.styled = true; } else if (!pm.styled) pm.styled = true;
            }
        }
    for (int i = 0; i < POSED_CHAMPS.size(); i++) {   /* v0.1.211 a champion holds its spot too, and holds its blows */
            InfernalChampionSystem.Champion c = POSED_CHAMPS.get(i); double[] p0 = POSED_CH.get(i);
            c.x = p0[0]; c.z = p0[1]; c.yaw = (float) p0[2]; c.vx = c.vz = 0; c.attackCd = 9f; c.specialCd = 9f; c.chargeT = 0f; c.rear = 0f; c.moving = 0.8f;
            if (!InfernalChampionSystem.CHAMPIONS.contains(c)) InfernalChampionSystem.CHAMPIONS.add(c);
        }
        Shot s = SHOTS.get(index);
        place(g, s);   // hold the camera still while the land loads in
        g.worldTicks = MarshintineDayCycle.ticksForPhase(s.time()); g.worldTime = MarshintineDayCycle.sunPhase(g.worldTicks);
        MarshintineVolumetricClouds.forceStorm = "storm".equals(s.weather());   /* v0.1.155 a thunderstorm sky */
        g.weather.current = switch (s.weather()) { case "rain", "storm" -> WeatherSystem.Weather.RAIN; case "snow" -> WeatherSystem.Weather.SNOW; default -> WeatherSystem.Weather.CLEAR; };
        g.hideHud = !s.hud();
        MarshintineGamepad.showcasePad = s.name().contains("_padps") ? "DualSense Wireless Controller" : s.name().contains("_padns") ? "Nintendo Switch Pro Controller" : s.name().contains("_pad") ? "Xbox Wireless Controller" : "";   /* v0.1.184 */
        if (!MarshintineGamepad.showcasePad.isEmpty()) GameOptions.gamepad = true;
        if (s.page() != null && s.page().startsWith("BOOK")) { MarshintineCompendium.open = true; MarshintineCompendium.page = s.page().contains(":") ? Integer.parseInt(s.page().substring(5)) : 0; for (String f : new String[]{"kettle_on", "wee_cuppa", "fire_in_the_grate", "take_a_seat", "lamplighter", "splash_of_colour", "hung_up", "after_the_rain", "snug"}) MarshintineCompendium.current.done.add(f); MarshintineCompendium.current.grant("summer_glimmers"); }   /* v0.1.200 page=BOOK:5 opens the Compendium on a page, with a feat just earned */
        else if (s.page() != null && s.page().startsWith("WORKSHOP")) { if (g.menu.skinImg != null && isBlank(g.menu.skinImg)) MarshintineSkinWorkshop.blank(g.menu.skinImg, g.menu.slimArms); if (s.page().contains(":")) { String[] wq = s.page().split(":"); g.menu.workshop.yaw = Float.parseFloat(wq[1]); if (wq.length > 2) g.menu.workshop.mirror = wq[2].equals("mirror"); } g.menu.screen = BetaMenuSystem.Screen.SKIN_WARDROBE; g.menu.workshop.gallery = false; }   /* v0.1.198 page=WORKSHOP[:yaw[:mirror]] opens the Skin Workshop */
        else if ("WARDROBE".equals(s.page())) { g.menu.screen = BetaMenuSystem.Screen.SKIN_WARDROBE; g.menu.workshop.openGallery(g.menu); }   /* v0.1.204 page=WARDROBE: the gallery */
        else if (s.page() != null && s.page().equals("CORE")) { if (CORE_AT == null && !CORETEXTS.isEmpty()) { String[] c0 = CORETEXTS.get(0); CORE_AT = new int[]{Integer.parseInt(c0[0]), resolveY(anchorY(c0[1])), Integer.parseInt(c0[2])}; } if (CORE_AT != null) for (String[] ct : CORETEXTS) { MarshintineCommandCores.Core core = MarshintineCommandCores.get(MarshintineStorage.chestKey(CORE_AT[0], CORE_AT[1], CORE_AT[2])); core.script = ct[3].equals("script"); core.text = ct[4].replace("\\n", "\n"); } if (CORE_AT != null) g.openCoreEditor(CORE_AT[0], CORE_AT[1], CORE_AT[2], Math.max(MarshintineCommandCores.CORE, g.chunkWorld.getFlatIfLoaded(CORE_AT[0], CORE_AT[1], CORE_AT[2]))); }   /* v0.1.197 page=CORE opens the last core given text */
        else if (s.page() != null && s.page().startsWith("F3")) { MarshintineSettingsScreen.open = false; g.menu.screen = BetaMenuSystem.Screen.IN_GAME; g.menu.showF3 = true; String[] fq = s.page().split(":"); GameOptions.fieldNotesPage = fq.length > 1 ? Integer.parseInt(fq[1]) : 0; MarshintineProfiler.current = MarshintineProfiler.ROOT; for (int qi = 2; qi < fq.length; qi++) { MarshintineProfiler.Node nn = MarshintineProfiler.current.kids.get(fq[qi].replace('_', ' ')); if (nn != null) MarshintineProfiler.current = nn; } }   /* page=F3:3:tick opens the wheel on a section */   /* v0.1.196 page=F3:3 shows that Field Notes page */
        else if (s.page() != null) { String pg = s.page(); if (pg.contains(":")) { GameOptions.flickersPage = Integer.parseInt(pg.substring(pg.indexOf(':') + 1)); pg = pg.substring(0, pg.indexOf(':')); }   /* page=RBIFLICKERS:2 opens that RBIFlickers page */
            MarshintineSettingsScreen.open = true; MarshintineSettingsScreen.page = MarshintineSettingsScreen.Page.valueOf(pg); g.menu.screen = BetaMenuSystem.Screen.PAUSED; }
        else if (MarshintineSettingsScreen.open) { MarshintineSettingsScreen.open = false; g.menu.screen = BetaMenuSystem.Screen.IN_GAME; }
        if (!s.name().matches(".*_(inv|leather|table|anvil|skyforge|altar|lore|crown|relic|fill|waygui|loom|smith|mason).*") && (g.menu.screen == BetaMenuSystem.Screen.INVENTORY || g.menu.screen == BetaMenuSystem.Screen.CRAFTING_TABLE || g.menu.screen == BetaMenuSystem.Screen.ANVIL_UI || g.menu.screen == BetaMenuSystem.Screen.LOOM_UI || g.menu.screen == BetaMenuSystem.Screen.SMITH_UI))
            g.menu.screen = BetaMenuSystem.Screen.IN_GAME;   /* v0.1.118: a screen opened for one shot no longer stays open for the next */
        if (s.name().contains("_rulesui")) {   /* v0.1.168 the Game Rules screen, a few rules changed */
            MarshintineGameRules.pending = new MarshintineGameRules();
            MarshintineGameRules.pending.set("keepInventory", "true"); MarshintineGameRules.pending.set("doWeatherCycle", "false"); MarshintineGameRules.pending.set("bonusBox", "true");
            g.menu.openGameRules(true);
        }
        if (s.name().contains("_rules2")) { MarshintineGameRules.pending = new MarshintineGameRules(); MarshintineGameRules.pending.set("daySpeed", "200"); MarshintineGameRules.pending.set("doSeasons", "false"); g.menu.openGameRules(true); g.menu.rulesPage = 1; }   /* v0.1.169 */
        if (s.name().contains("_slcreate")) { MarshintineGameApp.newRealmSingleLife = true; MarshintineGameRules.pending = new MarshintineGameRules(); g.menu.newRealmName = "One Life in the Glen"; g.menu.newRealmSeed = "505"; g.menu.screen = BetaMenuSystem.Screen.CREATE_REALM; }
        if (s.name().contains("_remember")) { g.menu.screen = BetaMenuSystem.Screen.IN_GAME; g.setGameMode(MarshintineSpectator.EXPLORER); g.rememberLines = MarshintineSingleLife.rememberLines(11, "FELL FROM A CRAG ABOVE THE LOCH"); g.rememberTimer = 6f; }
        if (s.name().contains("_explorer")) { g.menu.screen = BetaMenuSystem.Screen.IN_GAME; g.setGameMode(MarshintineSpectator.EXPLORER); g.rememberTimer = 0f; }
        if (s.name().contains("_createui")) {   /* v0.1.168 Create Realm with its new buttons */
            MarshintineGameRules.pending = new MarshintineGameRules(); MarshintineGameRules.pending.set("bonusBox", "true");
            g.menu.newRealmName = "Glen of Ailsa"; g.menu.newRealmSeed = "heather";
            g.menu.screen = BetaMenuSystem.Screen.CREATE_REALM;
        }
        if (s.name().contains("_inv") && g.menu.screen != BetaMenuSystem.Screen.INVENTORY) {   // v0.1.66: the inventory open over the view
            int[] ids = {24, 147, 12, 108, 85, 35, 102, 87, 41}, n = {2, 3, 8, 1, 6, 17, 5, 2, 1};
            for (int i = 0; i < ids.length; i++) { g.menu.invIds[i] = ids[i]; g.menu.invCounts[i] = n[i]; }
            g.menu.invIds[9] = 122; g.menu.invCounts[9] = 1; g.menu.invIds[12] = 147; g.menu.invCounts[12] = 12;
            g.menu.screen = BetaMenuSystem.Screen.INVENTORY;
        }
        if (s.name().contains("_leatherall") && g.menu.screen == BetaMenuSystem.Screen.INVENTORY) {   /* v0.1.152: every slot a leather piece, in 36 of the fifty dye colours */
            for (int i = 0; i < 36; i++) { g.menu.invIds[i] = 258 + (i % 4); g.menu.invCounts[i] = 1; g.menu.invTags[i] = MarshintineCurses.withColour(0, MarshintineDyes.ALL[(i * 7) % 50].rgb()); }
            for (int k = 0; k < 4; k++) { g.menu.armorIds[k] = 258 + k; g.menu.armorTags[k] = MarshintineCurses.withColour(0, MarshintineDyes.ALL[43 + k].rgb()); }
            g.menu.mouseX = 0; g.menu.mouseY = 0;
        } else
        if (s.name().contains("_leather") && g.menu.screen == BetaMenuSystem.Screen.INVENTORY) {   /* v0.1.152: dyed leather in natural colours, a cursed piece hovered */
            int[] cols = {0x8E4FB8, 0x2FA9BA, 0xB3262A, 0x5E7A2A, 0xD89A1E, 0x16224E, 0xF7C2D6, 0x6E7074, 0xC77A2A};
            for (int i = 0; i < 9; i++) { g.menu.invIds[9 + i] = 258 + (i % 4); g.menu.invCounts[9 + i] = 1; g.menu.invTags[9 + i] = MarshintineCurses.withColour(0, cols[i]); }
            g.menu.invIds[18] = 259; g.menu.invCounts[18] = 1; g.menu.invTags[18] = MarshintineCurses.withCurse(259, MarshintineCurses.withColour(0, 0x3E2A1E), MarshintineCurses.BINDING);
            g.menu.invIds[19] = 89; g.menu.invCounts[19] = 1; g.menu.invTags[19] = MarshintineCurses.withCurse(89, 0, MarshintineCurses.VANISHING);
            g.menu.invIds[20] = 261; g.menu.invCounts[20] = 1; g.menu.invTags[20] = MarshintineCurses.withCurse(261, MarshintineCurses.withColour(0, 0x5E6A1E), MarshintineCurses.BOG);
            int[] set = {0x2E5E2A, 0x2E5E2A, 0x8EA27A, 0x5E3A22};
            for (int k = 0; k < 4; k++) { g.menu.armorIds[k] = 258 + k; g.menu.armorTags[k] = MarshintineCurses.withColour(0, set[k]); }
            g.menu.mouseX = 450 + 14 + 18; g.menu.mouseY = 215 + 148 + 40 + 18;   // hover the bound chestplate
        }
        g.thirdPerson = s.name().contains("_tp"); frontAvatar = s.name().contains("_front");   /* v0.1.153 the player seen in third person (turned to face the camera) */
        if (s.name().contains("_wear")) { int[] set = s.name().contains("_wearb") ? new int[]{0x16224E, 0x16224E, 0x6E7074, 0x3E2A1E} : new int[]{0xB3262A, 0xB3262A, 0x5E3A22, 0x3E2A1E}; for (int k = 0; k < 4; k++) { g.menu.armorIds[k] = 258 + k; g.menu.armorTags[k] = MarshintineCurses.withColour(0, set[k]); } }
        for (String[] b : BANNERS) {   /* v0.1.153 */
            int x = Integer.parseInt(b[1]), y = Integer.parseInt(b[2]), z = Integer.parseInt(b[3]), deg = b.length > 5 ? Integer.parseInt(b[5]) : 0;
            if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)))) continue;
            int tag = 0; for (MarshintineFlags.Flag f : MarshintineFlags.ALL) if (f.key().equals(b[4])) tag = MarshintineBanners.tagOf(f.design());
            boolean wall = b[0].equals("wallbanner") || b[0].equals("fenceflag");
            g.chunkWorld.setBlock(x, y, z, MarshintineDecor.SHAPE_HOST, wall ? MarshintineDecor.SHAPE_WALL_BANNER : MarshintineDecor.SHAPE_BANNER_FOOT);
            if (!wall) g.chunkWorld.setBlock(x, y + 1, z, MarshintineDecor.SHAPE_HOST, MarshintineDecor.SHAPE_BANNER_TOP);
            g.display.data.put(MarshintineDisplay.key('b', x, y, z), new int[]{tag, deg, b[0].equals("fenceflag") ? 2 : wall ? 1 : 0});
        }
        for (String[] b : BEDS) {
            int x = Integer.parseInt(b[1]), y = Integer.parseInt(b[2]), z = Integer.parseInt(b[3]), col = Integer.parseInt(b[4]), dir = Integer.parseInt(b[5]);
            if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)))) continue;
            int hx = x + (dir == 1 ? 1 : dir == 3 ? -1 : 0), hz = z + (dir == 2 ? 1 : dir == 0 ? -1 : 0);
            g.chunkWorld.setBlock(x, y, z, 29, MarshintineBlockStates.bedMeta(dir)); g.chunkWorld.setBlock(hx, y, hz, 31, MarshintineBlockStates.bedMeta(dir));
            if (col >= 0) MarshintineBeds.placed(x, y, z, hx, hz, MarshintineBanners.FIRST_BED + col, 0);
            if (b.length > 6 && !b[6].equals("-")) for (MarshintineFlags.Flag f : MarshintineFlags.ALL) if (f.key().equals(b[6])) MarshintineBeds.laySheet(x, y, z, hx, hz, MarshintineBanners.tagOf(f.design()));
        }
        if (s.name().contains("_loom")) {   /* v0.1.153 the loom's screen: a banner with two layers, red dye, a Highland scroll, a pattern chosen */
            MarshintineBanners.Design d = MarshintineBanners.plain(0x1E3A2A).with(MarshintineBanners.index("border_2"), 0xC8B060).with(MarshintineBanners.index("saltire_4"), 0xF4F1E8);
            g.menu.loomIds[0] = MarshintineBanners.BANNER; g.menu.loomCounts[0] = 1; g.menu.loomTags[0] = MarshintineBanners.tagOf(d);
            g.menu.loomIds[1] = 217; g.menu.loomCounts[1] = 12; g.menu.loomIds[2] = MarshintineBanners.PATTERN_SCROLL; g.menu.loomCounts[2] = 1; g.menu.loomTags[2] = 1;
            MarshintineLoom.page = s.name().contains("_loomflags") ? 1 : 0; MarshintineLoom.flagCategory = 2; MarshintineLoom.scroll = s.name().contains("_loomflags") ? 0 : 6;
            MarshintineLoom.selected = s.name().contains("_loomflags") ? -1 : MarshintineBanners.index("thistle");
            if (s.name().contains("_loomdraw")) {   // the drawing page: a heart and a cross drawn by hand, mirrored
                MarshintineLoom.page = 2; java.util.Arrays.fill(MarshintineLoom.DRAFT, false);
                for (int y = 0; y < 40; y++) for (int x = 0; x < 20; x++) { double dx = Math.abs(x - 9.5), dy = y - 16; boolean heart = (dy < 0 && Math.hypot(dx - 3.5, dy + 1) < 4) || (dy >= -1 && dy < 9 && dx < 7.5 - dy * 0.85); if (heart || (Math.abs(x - 9.5) < 1 && y > 27 && y < 37) || (y == 31 && Math.abs(x - 9.5) < 4)) MarshintineLoom.DRAFT[y * 20 + x] = true; }
                MarshintineLoom.selected = MarshintineBanners.addCustom(MarshintineLoom.DRAFT);
            }
            if (s.name().contains("_loomtartan")) {   /* v0.1.183 the tartan page: red wool and berry dye, the Hollow Cathedral chosen */
                MarshintineLoom.page = 3; MarshintineLoom.selected = 7;
                g.menu.loomIds[0] = MarshintineColour.WOOL0 + 14; g.menu.loomCounts[0] = 8; g.menu.loomTags[0] = 0; g.menu.loomIds[2] = 0; g.menu.loomCounts[2] = 0;
            }
            g.menu.screen = BetaMenuSystem.Screen.LOOM_UI; g.menu.mouseX = 0; g.menu.mouseY = 0;
        }
        if (s.name().contains("_smith")) {   /* v0.1.154 the smithing table's screen: a Thistle template, an iron chestplate, Astral Gold */
            g.menu.smithIds[0] = MarshintineTrims.TEMPLATE; g.menu.smithCounts[0] = 1; g.menu.smithTags[0] = 1;
            g.menu.smithIds[1] = 123; g.menu.smithCounts[1] = 1; g.menu.smithTags[1] = 0;
            g.menu.smithIds[2] = 535; g.menu.smithCounts[2] = 4;
            int[] tools = {MarshintineTrims.TEMPLATE, MarshintineTrims.TEMPLATE, MarshintineTrims.TEMPLATE, 122, 124, 125, 412, 476, 86};
            int[] tt = {7, 101 + 9, 22, MarshintineTrims.apply(122, 0, 3, 275), MarshintineTrims.apply(124, 0, 5, 413), MarshintineTrims.apply(125, 0, 14, 87), 0, 0, 0};
            for (int i = 0; i < 9; i++) { g.menu.invIds[9 + i] = tools[i]; g.menu.invCounts[9 + i] = tools[i] >= 400 && tools[i] < 500 || tools[i] == 86 ? 8 : 1; g.menu.invTags[9 + i] = tt[i]; }
            int[] wt = {MarshintineToolWear.wears(267) ? 267 : 266, 383, 384, 385, 386, 387};
            for (int i = 0; i < wt.length; i++) { g.menu.invIds[18 + i] = wt[i]; g.menu.invCounts[18 + i] = 1; g.menu.invTags[18 + i] = MarshintineTrims.apply(wt[i], 0, 101 + (i * 3) % 20, MarshintineTrims.MATERIALS[(i * 5) % 16].item()); }
            g.menu.screen = BetaMenuSystem.Screen.SMITH_UI; g.menu.mouseX = 0; g.menu.mouseY = 0;
        }
        if (s.name().contains("_mason")) {   /* v0.1.160 a bench's screen: a stack laid in and the pillar chosen */
            g.menu.benchKind = s.name().contains("_masonj") ? 1 : 0;
            g.menu.benchIds[0] = g.menu.benchKind == 1 ? 10 : 25; g.menu.benchCounts[0] = 24; g.menu.benchTags[0] = 0; g.menu.benchShape = 6;
            int[] kit = {MarshintineMasonry.MASON_CHISEL, MarshintineMasonry.FINE_CHISEL, MarshintineMasonry.BIT_POUCH, MarshintineMasonry.TEMPLATE, MarshintineMasonry.SHAPED, MarshintineMasonry.SHAPED, MarshintineMasonry.SHAPED, 3, 10};
            int[] kt = {0, 2, MarshintineMasonry.pouchTag(3, 0, 9000), 3, MarshintineMasonry.shapedTag(3, 0, 2), MarshintineMasonry.shapedTag(25, 0, 9), MarshintineMasonry.shapedTag(10, 0, 0), 0, 0};
            for (int i = 0; i < 9; i++) { g.menu.invIds[9 + i] = kit[i]; g.menu.invCounts[9 + i] = kit[i] == MarshintineMasonry.SHAPED ? 16 : kit[i] < 256 ? 64 : 1; g.menu.invTags[9 + i] = kt[i]; }
            g.menu.screen = BetaMenuSystem.Screen.MASON_UI; g.menu.mouseX = 0; g.menu.mouseY = 0;
        }
        if (s.name().contains("_trims")) {   /* v0.1.154 every stand's armour trimmed, in different trims and materials */
            int n = 0;
            for (Map.Entry<String, int[]> e : g.display.data.entrySet()) {
                if (!e.getKey().contains("s:")) continue;
                int[] v = e.getValue(); if (v.length < 10) continue;
                for (int k = 0; k < 4; k++) if (v[k] != 0) v[6 + k] = MarshintineTrims.apply(v[k], v[6 + k], 1 + (n * 7) % MarshintineTrims.ARMOUR.length, MarshintineTrims.MATERIALS[(n * 3 + 1) % 16].item());
                n++;
            }
        }
        for (int[] st : STANDS) if (g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(st[0], 16), Math.floorDiv(st[2], 16)))) {   /* v0.1.152 */
            g.chunkWorld.setBlock(st[0], st[1], st[2], MarshintineDecor.SHAPE_HOST, MarshintineDecor.SHAPE_STAND_FOOT);
            g.chunkWorld.setBlock(st[0], st[1] + 1, st[2], MarshintineDecor.SHAPE_HOST, MarshintineDecor.SHAPE_STAND_TOP);
            int t = st[5] < 0 ? 0 : MarshintineCurses.withColour(0, st[5]);
            int b0 = st[5] <= -2 ? -2 - st[5] : 258;
            int[] set = b0 == 281 ? new int[]{281, 259, 260, 261} : new int[]{b0, b0 + 1, b0 + 2, b0 + 3};   // the miner's helm goes with plain leather
            int[] sv = {set[0], set[1], set[2], set[3], st[4], st[3], t, t, t, t};
            if (s.name().contains("_trims")) { int n = st[0] * 3 + st[2]; for (int k = 0; k < 4; k++) sv[6 + k] = MarshintineTrims.apply(sv[k], sv[6 + k], 1 + (n * 7 + k * 11) % MarshintineTrims.ARMOUR.length, MarshintineTrims.MATERIALS[(n * 5 + 2) % 16].item()); }   /* v0.1.154 */
            g.display.data.put(MarshintineDisplay.key('s', st[0], st[1], st[2]), sv);
        }
        for (int[] cc : CANDLE_COLS) MarshintineLamps.PLACED.put(MarshintineLamps.key(0, cc[0], cc[1], cc[2]), cc[3] & 0xFFFFFF);   /* v0.1.151 */
        for (Iterator<int[]> ti = TREES.iterator(); ti.hasNext(); ) { int[] tr = ti.next();   /* v0.1.178 */
            if (!g.chunkWorld.isAreaLoaded(tr[0], tr[2], 2) || (STAGE != null && !stageBuilt)) continue;
            int ty = resolveY(anchorY(String.valueOf(tr[1])));
            MarshintineWoods.build(g.woodsPut, tr[3], tr[0], ty, tr[2], new Random(tr[4])); ti.remove(); }
        for (int[] rh : RACKHANGS) { int ry = resolveY(anchorY(String.valueOf(rh[1]))); MarshintineDrying.Rack rr = new MarshintineDrying.Rack(); for (int i = 0; i < 4; i++) { rr.item[i] = rh[3 + i]; rr.time[i] = MarshintineDrying.dried(rh[3 + i]) ? MarshintineDrying.DRY_SECONDS : 40f; } MarshintineDrying.RACKS.put(MarshintineStorage.chestKey(rh[0], ry, rh[2]), rr); }   /* v0.1.182 */
        for (String[] ct : CORETEXTS) { int cy = resolveY(anchorY(ct[1])); MarshintineCommandCores.Core core = MarshintineCommandCores.get(MarshintineStorage.chestKey(Integer.parseInt(ct[0]), cy, Integer.parseInt(ct[2]))); core.script = ct[3].equals("script"); core.text = ct[4].replace("\\n", "\n"); CORE_AT = new int[]{Integer.parseInt(ct[0]), cy, Integer.parseInt(ct[2])}; }
        for (int[] lf : LARDER) { int ly = resolveY(anchorY(String.valueOf(lf[2]))); String lk = MarshintineStorage.chestKey(lf[1], ly, lf[3]);   /* v0.1.185 */
            if (lf[0] == 2) { MarshintineCozy.Kettle kt = new MarshintineCozy.Kettle(); kt.water = true; if (MarshintineCozy.isTea(lf[4])) { kt.tea = lf[4]; kt.cups = Math.max(1, lf[5]); } else { kt.herb = lf[4]; kt.time = 10f; } MarshintineCozy.KETTLES.put(lk, kt); continue; }   /* v0.1.188 */
            if (lf[0] == 1) MarshintineLarder.serve(lk, lf[4]);
            else { MarshintineLarder.Pot pt = new MarshintineLarder.Pot(); if (lf[4] > 0) { pt.servings = lf[4]; pt.result = lf[5]; } else for (int i = 5; i < lf.length && i - 5 < MarshintineLarder.POT_SLOTS; i++) pt.in[i - 5] = lf[i]; MarshintineLarder.POTS.put(lk, pt); } }
        for (int[] jf : JARFILLS) { int jy = resolveY(anchorY(String.valueOf(jf[1]))); MarshintineBottles.Jar jj = new MarshintineBottles.Jar(); jj.food = jf[3]; jj.count = jf[4]; jj.pickled = jf[5] != 0; jj.brine = jf[5] == 0; MarshintineBottles.JARS_HELD.put(MarshintineStorage.chestKey(jf[0], jy, jf[2]), jj); }   /* v0.1.181 */
        for (int[] pp : POTPLANTS) { int py = resolveY(anchorY(String.valueOf(pp[1]))); MarshintinePottery.PLANTS.put(MarshintineStorage.chestKey(pp[0], py, pp[2]), pp[3]); }   /* v0.1.180 */
        for (int[] ws : WORKSHOPS) { MarshintineSmokeworks.Box wb = MarshintineSmokeworks.box(MarshintineStorage.chestKey(ws[0], resolveY(anchorY(String.valueOf(ws[1]))), ws[2])); wb.kind = ws[3]; wb.in = ws[4]; wb.fuel = 600f; wb.cook = 1f; }   /* v0.1.177 kept working for the shot */
        boolean anchored = anchorReady(g);
        for (Iterator<int[]> pit = PLACES.iterator(); pit.hasNext(); ) { int[] pl = pit.next(); if (anchored && g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(pl[0], 16), Math.floorDiv(pl[2], 16)))) {   // v0.1.92
            if (PLACE_ONCE) pit.remove();
            int py = resolveY(pl[1]); pl[1] = py;
            if (py < Integer.MIN_VALUE + 1000) { int off = py - Integer.MIN_VALUE; py = 0; for (int yy = 400; yy > 0; yy--) { int b = g.chunkWorld.getBlockIfLoaded(pl[0], yy, pl[2]) & 0xFF; if (b != 0 && b != 5 && b != 97 && !(b == MarshintineStates114.STONE_HOST && yy > 0 && false)) { py = yy + off; break; } } pl[1] = py; System.out.println("[SHOWCASE] placed at y " + py); }
            g.chunkWorld.setBlock(pl[0], py, pl[2], pl[3], pl[4]);
        } }
        if (anchored && (STAGE == null || stageBuilt)) { for (double[] dp : DROP_AT) g.drops.add(new MarshintineGameApp.ItemDrop((int) dp[3], dp[0], dp[1], dp[2])); DROP_AT.clear(); for (double[] mp : MOB_AT) g.mobs.add(MarshintineHostiles.create((int) mp[3], mp[0], mp[1], mp[2], g.worldRng)); MOB_AT.clear(); }   /* v0.1.225 (v0.1.247 and creatures) */
        for (String[] q : MASONS) {   /* v0.1.160 carved blocks for the masonry shots */
            if (!anchored) break;
            int x = Integer.parseInt(q[1]), y = resolveY(anchorY(q[2])), z = Integer.parseInt(q[3]);
            if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)))) continue;
            if (STAGE != null && !stageBuilt) break;   // after the yard is cleared, or it clears them
            if (MarshintineMasonry.get(x, y, z) != null && MarshintineMasonry.isCarved(g.chunkWorld.getBlock(x, y, z), g.chunkWorld.getMeta(x, y, z))) continue;
            MarshintineMasonry.Carve c;
            if (q[0].equals("stair")) { int d = Integer.parseInt(q[4]); c = MarshintineMasonry.stair(Integer.parseInt(q[5]), Integer.parseInt(q[6]), d, q.length > 7 && q[7].equals("1"), new int[]{2, d}); MarshintineMasonry.put(x, y, z, c); g.chunkWorld.setBlock(x, y, z, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED); MarshintineMasonryPlay.restairAround(g.chunkWorld, x, y, z, true); continue; }
            if (q[0].equals("shaped")) c = MarshintineMasonry.shaped(Integer.parseInt(q[6]), Integer.parseInt(q[7]), Integer.parseInt(q[4]), Integer.parseInt(q[5]), q.length > 8 && q[8].equals("1"));
            else { c = MarshintineMasonry.full(Integer.parseInt(q[6]), Integer.parseInt(q[7]), 16); for (char f : q[5].toCharArray()) { MarshintineMasonry.Carve r = MarshintineMasonry.rune(c, Integer.parseInt(q[4]), f - '0'); if (r != null) c = r; } }
            MarshintineMasonry.put(x, y, z, c);
            g.chunkWorld.setBlock(x, y, z, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED);
        }
        if (!fxGatesAdded && !FX_GATES.isEmpty()) {   /* v0.1.147 */
            fxGatesAdded = true;
            for (int[] f : FX_GATES) {
                if (f[0] == 2) g.veil.gates.add(new int[]{f[1], f[2], f[3]});
                else g.veil.portals.add(new MarshintineMistyVeil.Portal(f[0] == 1 ? MarshintineSkyGate.CODE + g.veil.dimension : g.veil.dimension, f[1], f[2], f[3], true));
            }
        }
        if (!BEES.isEmpty() && g.mobs.stream().noneMatch(mm -> mm.kind == MarshintineBees.BEE) && g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv((int) Math.floor(BEES.get(0)[0]), 16), Math.floorDiv((int) Math.floor(BEES.get(0)[2]), 16)))) {   /* v0.1.150 (again if the realm's start cleared them) */
            beesAdded = true; MarshintineBees.showcaseHover = true;
            for (double[] b : BEES) {
                MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, b[0], b[1], b[2]);
                m.bodyYaw = m.yaw = (float) b[3]; int fl = (int) b[4];
                m.baby = (fl & 4) != 0; MarshintineBees.Bee st = MarshintineBees.state(m); st.nectar = (fl & 1) != 0; if ((fl & 2) != 0) st.anger = 999f;
                m.walkPhase = (float) (b[0] * 7 + b[2] * 3);
                g.mobs.add(m);
            }
        }
        if (CLEAN) g.hideHud = g.menu.screen == BetaMenuSystem.Screen.IN_GAME;   /* screens draw in full */
        if (anchorReady(g)) for (int[] cl : CHEST_LIDS) MarshintineChests.holdOpen(cl[0], resolveY(cl[1]), cl[2]);   /* v0.1.165 */
        if (anchorReady(g)) for (int[] kf : KILN_FIRES) {   /* v0.1.164 */
            int ky = resolveY(kf[1]);
            if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(kf[0], 16), Math.floorDiv(kf[2], 16)))) continue;
            MarshintineKilns.Box b = MarshintineKilns.box(MarshintineStorage.chestKey(kf[0], ky, kf[2]));
            b.ids[MarshintineKiln.IN_A] = 3; b.counts[MarshintineKiln.IN_A] = 64; b.ids[MarshintineKiln.FUEL] = 27; b.counts[MarshintineKiln.FUEL] = 64;
        }
        if (HOLD != 0) { g.menu.invIds[0] = HOLD; g.menu.invCounts[0] = 1; g.selectedSlot = 0; }
        for (int[] si : SIGN_INKS) MarshintineInk.FLAGS.put(MarshintineSigns.key(si[0], si[1], si[2]), si[3]);   /* v0.1.161 */
        for (String[] st : SIGN_TEXTS) g.signs.texts.put(MarshintineSigns.key(Integer.parseInt(st[0]), Integer.parseInt(st[1]), Integer.parseInt(st[2])), st[3]);   /* v0.1.143 */
        if (s.name().contains("_table") && g.menu.screen != BetaMenuSystem.Screen.CRAFTING_TABLE) g.menu.screen = BetaMenuSystem.Screen.CRAFTING_TABLE;   /* v0.1.95: the workbench and its recipe guide */
        if (s.name().contains("_fill") && g.menu.tableGrid[0] == 0 && g.menu.tableGrid[1] == 0) for (MarshintineRecipeGuide.Recipe r : MarshintineRecipeGuide.latest()) if (r.out() == 15) {   /* v0.1.95: a guide click */
            MarshintineRecipeGuide.fill(r, 1, 3, g.menu.tableGrid, g.menu.tableCounts, g.menu.tableGridTags, g.menu.invIds, g.menu.invCounts, g.menu.invTags); break; }
        if (XP_LEVEL >= 0) { MarshintineExperience.level = XP_LEVEL; MarshintineExperience.points = MarshintineExperience.toNext(XP_LEVEL) * 2 / 3; }
        if (s.name().contains("_anvil") && s.name().contains("_escroll") && g.menu.screen != BetaMenuSystem.Screen.ANVIL_UI) {   /* v0.1.145: an enchanted scroll going onto a sword */
            g.menu.anvilIds[0] = MarshintineHeartsteel.HS_SWORD; g.menu.anvilCounts[0] = 1;
            g.menu.anvilTags[0] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SHARPNESS, 2));
            g.menu.anvilIds[1] = MarshintineEnchantedScrolls.ENCHANTED_SCROLL; g.menu.anvilCounts[1] = 1;
            g.menu.anvilTags[1] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SHARPNESS, 2));
            g.menu.screen = BetaMenuSystem.Screen.ANVIL_UI;
        }
        if (s.name().contains("_anvil") && g.menu.screen != BetaMenuSystem.Screen.ANVIL_UI) {   // v0.1.92: a heartsteel sword and a book on the anvil
            g.menu.anvilIds[0] = MarshintineHeartsteel.HS_SWORD; g.menu.anvilCounts[0] = 1;
            g.menu.anvilTags[0] = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SHARPNESS, 3)), 1700);
            g.menu.anvilIds[1] = MarshintineEnchants.BOOK; g.menu.anvilCounts[1] = 1;
            g.menu.anvilTags[1] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SHARPNESS, 3, MarshintineEnchants.UNBREAKING, 2, MarshintineEnchants.HEARTDRINKER, 1));
            g.menu.screen = BetaMenuSystem.Screen.ANVIL_UI;
            if (ANVIL_NAME != null) {   /* v0.1.162 naming the sword, the field mid-typing */
                g.menu.anvilIds[1] = 0; g.menu.anvilCounts[1] = 0; g.menu.anvilTags[1] = 0;
                g.menu.anvilTrack(); g.menu.anvilName = ANVIL_NAME.replace('~', '#'); g.menu.anvilNaming = true;
            }
        }
        if (s.name().contains("_skyforge") && g.menu.screen != BetaMenuSystem.Screen.ANVIL_UI) {   /* v0.1.108: a Skyforged II sword and six Zephyrite on the Sky Forge */
            g.menu.skyForge = true;
            g.menu.anvilIds[0] = MarshintineHeartsteel.HS_SWORD; g.menu.anvilCounts[0] = 1;
            g.menu.anvilTags[0] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SKYFORGED, 2, MarshintineEnchants.SHARPNESS, 5));
            g.menu.anvilIds[1] = MarshintineSky.ZEPHYRITE; g.menu.anvilCounts[1] = 7;
            g.menu.screen = BetaMenuSystem.Screen.ANVIL_UI;
        }
        if (s.name().contains("_relic") && g.menu.screen != BetaMenuSystem.Screen.ANVIL_UI) {   /* v0.1.107: a relic book going onto an astral sword */
            g.menu.anvilIds[0] = MarshintineAstral.SWORD; g.menu.anvilCounts[0] = 1;
            g.menu.anvilTags[0] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SHARPNESS, 7, MarshintineEnchants.LOOTING, 3));
            g.menu.anvilIds[1] = MarshintineEnchants.BOOK; g.menu.anvilCounts[1] = 1;
            g.menu.anvilTags[1] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.SKYREND, 3, MarshintineEnchants.AETHERMEND, 1));
            g.menu.screen = BetaMenuSystem.Screen.ANVIL_UI;
        }
        if (s.name().contains("_crown") && g.menu.screen != BetaMenuSystem.Screen.CHEST_UI) {   /* v0.1.107: a Crown Treasury chest, dressed with relics */
            int[] ids = new int[27], cnts = new int[27], tags = new int[27];
            int[][] put = {{MarshintineAstral.SWORD, 1}, {MarshintineAstral.PICKAXE, 1}, {MarshintineStratosphere.HIGHLAND_GLIDER, 1}, {74, 1}, {MarshintineEnchants.BOOK, 1}, {MarshintineEnchants.BOOK, 1}, {MarshintineStarfall.ASTRAL_GOLD, 9}, {MarshintineAstral.ALLOY, 4}, {MarshintineAstral.CHESTPLATE, 1}, {MarshintineAstral.BOOTS, 1}};
            int[] at = {0, 1, 2, 3, 9, 10, 13, 22, 5, 6};
            for (int i = 0; i < put.length; i++) { ids[at[i]] = put[i][0]; cnts[at[i]] = put[i][1]; }
            java.util.Random rr = new java.util.Random(107);
            MarshintineEonTemples.dressLoot(ids, cnts, tags, rr);
            MarshintineSkyRelics.dress(ids, cnts, tags, rr, 1.0f);
            if (s.name().contains("_escroll")) { ids[3] = MarshintineEnchantedScrolls.ENCHANTED_SCROLL; cnts[3] = 1; tags[3] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.EFFICIENCY, 3)); ids[4] = MarshintineEnchantedScrolls.ENCHANTED_SCROLL; cnts[4] = 1; tags[4] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.UNBREAKING, 2)); }   /* v0.1.145: hover an enchanted scroll */
            if (s.name().contains("_elder")) { ids[3] = MarshintineEnchants.BOOK; cnts[3] = 1; tags[3] = MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineElder.GATEWALKER, 1)); }   /* v0.1.141: hover an Elder Tome */
            g.menu.activeChestKey = "showcase,crown"; g.menu.chestIds.put("showcase,crown", ids); g.menu.chestCounts.put("showcase,crown", cnts); g.menu.chestTags.put("showcase,crown", tags);
            for (int i = 0; i < 27; i++) if (ids[i] != 0) System.out.println("[SHOWCASE] crown " + i + ": " + MarshintineItemRegistry.get(ids[i]).displayName + " " + MarshintineEnchants.describe(tags[i]));
            g.menu.screen = BetaMenuSystem.Screen.CHEST_UI;
        }
        if (s.name().contains("_chestui") && CHEST_UI_AT != null && g.menu.screen != BetaMenuSystem.Screen.CHEST_UI) {   /* v0.1.165 a double chest, both halves stocked */
            int cy = resolveY(CHEST_UI_AT[1]);
            String k1 = MarshintineStorage.chestKey(CHEST_UI_AT[0], cy, CHEST_UI_AT[2]);
            int[] pt = MarshintineChests.partner(g.chestCells, CHEST_UI_AT[0], cy, CHEST_UI_AT[2]);
            int[][] stock = {{3, 64}, {25, 64}, {195, 40}, {10, 32}, {4, 16}, {27, 24}, {85, 9}, {13, 20}, {147, 6}, {188, 8}, {26, 18}, {12, 30}};
            java.util.List<String> recs = MarshintineChests.view(g.chestCells, CHEST_UI_AT[0], cy, CHEST_UI_AT[2], c -> MarshintineStorage.chestKey(c[0], c[1], c[2]));
            for (int h = 0; h < recs.size(); h++) {
                String kk = recs.get(h);
                int[] ids = new int[27], cnts = new int[27];
                for (int i = 0; i < 27; i++) if ((i * 7 + h * 3) % 5 < 3) { int[] st = stock[(i + h * 5) % stock.length]; ids[i] = st[0]; cnts[i] = st[1]; }
                g.menu.chestIds.put(kk, ids); g.menu.chestCounts.put(kk, cnts); g.menu.chestTags.put(kk, new int[27]);
            }
            g.menu.activeChestKey = k1; g.menu.chestOpenKey = k1; g.menu.chestPage = 0; g.menu.screen = BetaMenuSystem.Screen.CHEST_UI;
            MarshintineChests.holdOpen(CHEST_UI_AT[0], cy, CHEST_UI_AT[2]); if (pt != null) MarshintineChests.holdOpen(pt[0], pt[1], pt[2]);
            g.tickChests(0f);   /* the double chest's other half, this frame */
        }
        if (s.name().contains("_crown")) { g.menu.mouseX = 602; g.menu.mouseY = 256; }   /* hover the longbow for its tooltip */
        if (s.name().contains("_waygui") && g.menu.screen != BetaMenuSystem.Screen.WAYSTONE_UI) {   /* v0.1.146: the Worlds Waystones with a woken network across the dimensions */
            MarshintineWaystations.STATIONS.clear();
            Object[][] demo = {{"Heather Brae", 0, -398, 81, 41, 1}, {"Kinloch Rest", 0, 120, 74, -60, 2}, {"Ardach Watch", 0, 1167, 80, -306, 3}, {"Haar Cairn", MarshintineMistyVeil.VEIL, 52, 73, 47, 94},
                    {"Glassfall Steading", MarshintineOldKeeps.HOLLOW, 300, 140, 210, 25}, {"Cloudfoot Rise", MarshintineSky.SKY, 150, 322, -80, 1}, {"Concourse Gate", MarshintineNexusHub.NEXUS, 18, 201, 0, 10}, {"Morven Brae", 0, 840, 73, 964, 12}, {"Lochan Shieling", 0, -710, 79, -329, 98}};
            for (Object[] d : demo) {
                MarshintineWaystations.Station st = new MarshintineWaystations.Station();
                st.id = MarshintineWaystations.STATIONS.size() + 1; st.name = (String) d[0]; st.dim = (Integer) d[1]; st.x = (Integer) d[2]; st.y = (Integer) d[3]; st.z = (Integer) d[4]; st.iconId = (Integer) d[5]; st.active = true;
                if (st.iconId == 25) st.iconMeta = MarshintineOldKeeps.S_HOLLOWSTONE;
                MarshintineWaystations.STATIONS.add(st);
            }
            g.menu.waystoneHere = 1; g.menu.waystonePage = 0; g.menu.waystoneAction = id -> { };
            g.menu.screen = BetaMenuSystem.Screen.WAYSTONE_UI;
        }
        if (s.name().contains("_waygui")) { g.menu.mouseX = 640 - 198 + 18 + 4 * 40 + 18; g.menu.mouseY = 360 - 107 + 36 + 18; }   /* hover the Hollow's waystation */
        if (s.name().contains("_altar") && g.menu.screen != BetaMenuSystem.Screen.ENCHANT_UI) {   // v0.1.92: a book on the rune altar
            g.menu.enchantSlots[0] = s.name().contains("_escroll") ? MarshintineWriting.SCROLL : 144; g.menu.enchantCounts[0] = 3; g.menu.enchantSlots[2] = 185; g.menu.enchantCounts[2] = 6;   /* v0.1.145: "_escroll" puts blank scrolls on the base */
            g.menu.screen = BetaMenuSystem.Screen.ENCHANT_UI;
        }
        for (int a = 0; a < 4; a++) if (ARMOUR[a] != 0) { g.menu.armorIds[a] = ARMOUR[a]; g.menu.armorTags[a] = a == 1 ? MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.PROTECTION, 4)) : 0; }   // v0.1.93 (the chest piece enchanted)
        System.arraycopy(BAUBLES, 0, g.menu.baubleIds, 0, 8); g.menu.heartCanisters = CANISTERS[0]; g.menu.eonCanisters = CANISTERS[1];   /* v0.1.112 */
        for (int i = 0; i < KIT.size() && i < 36; i++) { int[] k = KIT.get(i); g.menu.invIds[i] = k[0]; g.menu.invCounts[i] = k[1]; g.menu.invTags[i] = k[2]; }   // v0.1.91
        if (s.name().contains("_ench")) for (int i = 0; i < 9; i++) if (g.menu.invIds[i] != 0 && MarshintineEnchants.enchantable(g.menu.invIds[i])) g.menu.invTags[i] = MarshintineToolWear.withWear(MarshintineEnchants.withSet(0, java.util.Map.of(MarshintineEnchants.UNBREAKING, 3)), MarshintineToolWear.wear(g.menu.invTags[i]));
        java.util.regex.Matcher lm = java.util.regex.Pattern.compile("_lscroll(\\d)_(\\d)").matcher(s.name());   /* v0.1.144: "_lscroll<dim>_<1 chart|0 lore>" breaks the seal of a scroll of that dimension here */
        if (lm.find() && !s.name().equals(lastScroll)) {
            lastScroll = s.name();
            int dim = Integer.parseInt(lm.group(1)); boolean chart = lm.group(2).equals("1");
            int ox = (int) Math.floor(g.px), oz = (int) Math.floor(g.pz);
            int tag = MarshintineLoreScrolls.tagFor(dim, chart, g.activeRealmSeed, ox, 64, oz, 0);
            MarshintineBooks.Book b = MarshintineLoreScrolls.write(tag, g.activeRealmSeed, ox, oz, g.chunkWorld.settings());
            g.menu.playerName = "Showcase";
            g.menu.book.open(b, -2);
            if (s.name().contains("_map") && !b.stamps.isEmpty()) { g.menu.book.spread = b.pages.size() - 1; g.menu.book.focus = g.menu.book.spread; }
            g.menu.screen = BetaMenuSystem.Screen.BOOK_UI;
            System.out.println("[SHOWCASE] scroll " + s.name() + ": " + b.title + " / " + String.join(" | ", b.pages));
            return;
        }
        java.util.regex.Matcher sm = java.util.regex.Pattern.compile("_scroll(\\d)_(\\d)").matcher(s.name());   /* v0.1.143: "_scroll<paper>_<ink>" (9 = plain); "_desk" opens it at the Writer's Table */
        if (sm.find() && !s.name().equals(lastScroll)) {
            lastScroll = s.name();
            MarshintineBooks.Book b = MarshintineLoreGen.generate(3);
            b.signed = !s.name().contains("_desk"); b.kind = 1;
            if (bookText != null) { b.pages.clear(); b.pages.add(bookText); }
            if (bookTitle != null) b.title = bookTitle;
            int pp = Integer.parseInt(sm.group(1)), ii = Integer.parseInt(sm.group(2));
            b.paper = MarshintineWriting.validDye(pp); b.ink = MarshintineWriting.validDye(ii);
            g.menu.playerName = "Showcase";
            g.menu.book.open(b, -2);
            if (s.name().contains("_desk")) { g.menu.book.atTable = true; g.menu.book.palette = 2; java.util.Arrays.fill(g.menu.book.dyes, true); }
            g.menu.screen = BetaMenuSystem.Screen.BOOK_UI;
            return;
        }
        java.util.regex.Matcher bm = java.util.regex.Pattern.compile("_lore(\\d+)").matcher(s.name());   // v0.1.39: "..._lore<n>" opens that generated book over the view
        if (bm.find() && g.menu.screen != BetaMenuSystem.Screen.BOOK_UI) {
            MarshintineBooks.Book b = MarshintineLoreGen.generate(Integer.parseInt(bm.group(1)));
            b.signed = true;
            if (bookText != null) { b.pages.clear(); b.pages.add(bookText); }
            if (bookTitle != null) b.title = bookTitle;
            g.menu.playerName = "Showcase";
            g.menu.book.open(b, -1);
            g.menu.screen = BetaMenuSystem.Screen.BOOK_UI;
        } else if (!bm.reset().find() && !s.name().contains("scroll") && g.menu.screen == BetaMenuSystem.Screen.BOOK_UI) g.menu.screen = BetaMenuSystem.Screen.IN_GAME;
    }

    static int[] NERO_DEMO = null;
    static boolean neroBuilt = false;

    /** v0.1.62: a sealed room deep underground, a meadow inside, its ceiling studded with NeroStone. */
    static int[] STAGE = null; static boolean FARM_DEMO = false; static boolean UC_POWER = false;
    static final List<String[]> SIGN_TEXTS = new ArrayList<>();
    static final List<int[]> SIGN_INKS = new ArrayList<>();
    static final List<int[]> FX_GATES = new ArrayList<>(); static int HOLD = 0; static boolean fxGatesAdded;
    static final List<double[]> BEES = new ArrayList<>(); static boolean beesAdded;
    static final List<int[]> GARRON_STYLES = new ArrayList<>(); static int garronsPosed;   /* v0.1.201 */
    static final List<MarshintineRopes.Span> SCENE_SPANS = new ArrayList<>();   /* v0.1.204 hung once the world is open */
    static String lastScroll = "";
    static final java.util.List<double[]> POSED = new java.util.ArrayList<>();
    static final java.util.List<MarshintineGameApp.MobEntity> POSED_MOBS = new java.util.ArrayList<>();
    static final java.util.List<double[]> POSED_CH = new java.util.ArrayList<>();   /* v0.1.211 */
    static final java.util.List<InfernalChampionSystem.Champion> POSED_CHAMPS = new java.util.ArrayList<>();
    static boolean stageBuilt = false;

    /** v0.1.67: clears a 40 x 40 yard of grass in the open (no trees, nothing above) for portraits of creatures. */
    static void buildStage(MarshintineGameApp g) {
        int x0 = STAGE[0] - 20, y0 = STAGE[1], z0 = STAGE[2] - 20, W = 40;
        for (int cx = Math.floorDiv(x0, 16); cx <= Math.floorDiv(x0 + W, 16); cx++) for (int cz = Math.floorDiv(z0, 16); cz <= Math.floorDiv(z0 + W, 16); cz++)
            if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(cx, cz))) return;
        stageBuilt = true;
        for (int x = x0; x < x0 + W; x++) for (int z = z0; z < z0 + W; z++) {
            for (int y = y0 - 3; y < y0; y++) g.chunkWorld.setBlock(x, y, z, (byte) 2);
            g.chunkWorld.setBlock(x, y0, z, (byte) 1);
            for (int y = y0 + 1; y < y0 + 40; y++) g.chunkWorld.setBlock(x, y, z, (byte) 0);
        }
        if (FARM_DEMO) buildFarm(g, STAGE[0], y0, STAGE[2]);
    }

    /** v0.1.71: four crops in strips with water between, young on the left to ripe on the right, then pumpkins. */
    static void buildFarm(MarshintineGameApp g, int cx, int y0, int cz) {
        InfiniteChunkWorld w = g.chunkWorld;
        int xs = cx - 12, len = 24;
        int[] kinds = {MarshintineFarm.BARLEY, MarshintineFarm.NEEPS, MarshintineFarm.TATTIES, MarshintineFarm.PUMPKIN_STEM};
        for (int k = 0; k < 4; k++) {
            int z = cz - 10 + k * 4;
            for (int x = xs; x < xs + len; x++) {
                boolean rich = k == 2 && x >= xs + len / 2;
                w.setBlock(x, y0, z, 2, MarshintineFarm.farmMeta(true, rich));
                w.setBlock(x, y0, z + 1, 2, MarshintineFarm.farmMeta(true, rich));
                if (k < 3) w.setBlock(x, y0, z + 2, MarshintineGameApp.WATER);
                int age = Math.min(7, (x - xs) * 8 / (len - 4));
                if (kinds[k] == MarshintineFarm.PUMPKIN_STEM) {
                    w.setBlock(x, y0 + 1, z, MarshintineFarm.FLOWER_HOST, MarshintineFarm.cropMeta(kinds[k], age));
                    if (age == 7 && (x & 1) == 0) w.setBlock(x, y0 + 1, z + 1, MarshintinePumpkins.STONE_HOST, MarshintinePumpkins.S_PUMPKIN);
                } else for (int dz = 0; dz < 2; dz++) w.setBlock(x, y0 + 1, z + dz, MarshintineFarm.FLOWER_HOST, MarshintineFarm.cropMeta(kinds[k], age));
            }
        }
        for (int x = cx - 8; x <= cx + 8; x += 2) {   // a row of carved pumpkins and jack o'lanterns facing south
            boolean jack = ((x - cx) / 2 & 1) == 0;
            w.setBlock(x, y0 + 1, cz + 6, MarshintinePumpkins.STONE_HOST, jack ? MarshintinePumpkins.S_JACK : MarshintinePumpkins.S_CARVED);
        }
        for (int x = cx - 12; x <= cx + 12; x += 6) w.setBlock(x, y0 + 1, cz + 9, MarshintinePumpkins.STONE_HOST, MarshintinePumpkins.S_PUMPKIN);
    }

    static void buildNeroDemo(MarshintineGameApp g) {
        int x0 = NERO_DEMO[0], y0 = NERO_DEMO[1], z0 = NERO_DEMO[2], W = 28, H = 12;
        for (int cx = Math.floorDiv(x0 - 2, 16); cx <= Math.floorDiv(x0 + W + 2, 16); cx++) for (int cz = Math.floorDiv(z0 - 2, 16); cz <= Math.floorDiv(z0 + W + 2, 16); cz++)
            if (!g.chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(cx, cz))) return;   // wait until it has all loaded
        neroBuilt = true;
        java.util.Random r = new java.util.Random(7);
        for (int x = x0 - 1; x <= x0 + W; x++) for (int z = z0 - 1; z <= z0 + W; z++) for (int y = y0 - 2; y <= y0 + H + 1; y++) {
            boolean shell = x < x0 || x >= x0 + W || z < z0 || z >= z0 + W || y < y0 || y > y0 + H;
            int id;
            if (shell) id = y == y0 + H + 1 && (x - x0) % 4 == 2 && (z - z0) % 4 == 2 && x >= x0 && x < x0 + W && z >= z0 && z < z0 + W ? -1 : 3;
            else if (y == y0) id = 1;
            else if (y == y0 + 1) { int k = r.nextInt(14); id = k == 0 ? 9 : k == 1 ? 100 : 0; }
            else id = 0;
            if (id == -1) g.chunkWorld.setBlock(x, y, z, MarshintineStates114.STONE_HOST, MarshintineNeroStone.S_NEROSTONE);
            else g.chunkWorld.setBlock(x, y, z, (byte) id);
        }
        for (int x = x0 + 16; x < x0 + 22; x++) for (int z = z0 + 6; z < z0 + 11; z++) { g.chunkWorld.setBlock(x, y0, z, (byte) 6); g.chunkWorld.setBlock(x, y0 + 1, z, (byte) 0); }   // a little pool
        for (int x = x0 - 1; x <= x0 + W; x++) for (int z = z0 - 1; z <= z0 + W; z++) g.chunkWorld.setBlock(x, y0 - 1, z, (byte) 2);
    }

    public static boolean frontAvatar;
    static void place(MarshintineGameApp g, Shot s) {
        double y;
        if (s.height().startsWith("y=")) y = Double.parseDouble(s.height().substring(2));
        else if (s.height().startsWith("c=")) y = 0;   // set below from the cathedral
        else if (s.height().startsWith("a=")) y = (ANCHOR_Y == Integer.MIN_VALUE ? 100 : ANCHOR_Y) + 1 + Double.parseDouble(s.height().substring(2));   /* v0.1.163 above the anchor's ground */
        else {
            int top = InfiniteChunkWorld.BASE_MIN_Y;
            for (int yy = 1400; yy > InfiniteChunkWorld.BASE_MIN_Y; yy--) if (g.chunkWorld.getBlockIfLoaded((int) Math.floor(s.x()), yy, (int) Math.floor(s.z())) != 0) { top = yy; break; }
            y = top + 1 + Double.parseDouble(s.height());
        }
        if (s.name().contains("_surv")) { if (g.creative || g.spectator) g.setGameMode(0); g.flying = true; }   // v0.1.92: a survival HUD (hearts, food, the experience bar)
        else if (s.name().contains("_spec") != g.spectator) { g.setGameMode(s.name().contains("_spec") ? MarshintineSpectator.SPECTATOR : MarshintineSpectator.CREATIVE); g.flying = true; }   // v0.1.70: "_spec" shots look through Spectator eyes
        g.px = s.x(); g.py = y; g.pz = s.z(); g.vx = g.vy = g.vz = 0; g.yaw = s.yaw(); g.pitch = s.pitch();
        if (s.name().startsWith("cat_")) {   // v0.1.36: x and z are the Hollow Cathedral's own (u, v), height "c=N" is N above its floor; yaw/pitch 999 look at its middle
            MarshintineHollowCathedral.Site c = MarshintineHollowCathedral.site(g.chunkWorld.seed());
            int u = (int) Math.round(s.x()), v = (int) Math.round(s.z());
            g.px = MarshintineHollowCathedral.wx(c, u, v) + 0.5; g.pz = MarshintineHollowCathedral.wz(c, u, v) + 0.5;
            if (s.height().startsWith("c=")) g.py = c.y() + Double.parseDouble(s.height().substring(2));
            double tx = MarshintineHollowCathedral.wx(c, 8, 0) + 0.5 - g.px, tz = MarshintineHollowCathedral.wz(c, 8, 0) + 0.5 - g.pz, ty = c.y() + 30 - g.py;
            if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
            if (s.yaw() == 998 || s.yaw() == 997) {   // along the nave towards the altar (998) or back to the west door (997)
                double ex = MarshintineHollowCathedral.wx(c, 1, 0) - MarshintineHollowCathedral.wx(c, 0, 0), ez = MarshintineHollowCathedral.wz(c, 1, 0) - MarshintineHollowCathedral.wz(c, 0, 0);
                if (s.yaw() == 997) { ex = -ex; ez = -ez; }
                g.yaw = (float) Math.toDegrees(Math.atan2(ex, -ez));
            }
            if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
        }
        if (s.name().startsWith("city_")) {   // v0.1.48: about the Drowned Capital; x, z its own (u, v), "c=N" above its plinth; 999 looks at the palace
            MarshintineCapital.Site c = MarshintineCapital.site(g.chunkWorld.seed());
            int u = (int) Math.round(s.x()), v = (int) Math.round(s.z());
            g.px = MarshintineCapital.wx(c, u, v) + 0.5; g.pz = MarshintineCapital.wz(c, u, v) + 0.5;
            if (s.height().startsWith("c=")) g.py = c.y() + Double.parseDouble(s.height().substring(2));
            double tx = MarshintineCapital.wx(c, 0, 0) + 0.5 - g.px, tz = MarshintineCapital.wz(c, 0, 0) + 0.5 - g.pz, ty = c.y() + 22 - g.py;
            if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
            if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
        }
        if (s.name().startsWith("keep_")) {   // v0.1.46: inside the nearest Old Keep; x, z from its middle, "c=N" above its floor; 999 looks at the Great Gate; "_open" sets every eye
            MarshintineOldKeeps.Keep k = MarshintineOldKeeps.nearest(g.chunkWorld.seed(), 0, 0);
            if (k != null) {
                g.px = k.x() + s.x() + 0.5; g.pz = k.z() + s.z() + 0.5;
                if (s.height().startsWith("c=")) g.py = k.y() + Double.parseDouble(s.height().substring(2));
                double tx = k.x() + 0.5 - g.px, tz = k.z() + MarshintineGreatGate.KEEP_PLANE + 1 - g.pz, ty = k.y() + 7 - g.py;
                if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
                if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
                if (s.name().contains("_open") && !spawned.contains(s.name()) && g.chunkWorld.getBlockIfLoaded(k.x() + 9, k.y() + 3, k.z()) != 0) {
                    spawned.add(s.name());
                    for (int[] q : MarshintineGreatGate.SOCKETS) g.chunkWorld.setMeta(k.x() + q[0], k.y() + q[1], k.z() + q[2], MarshintineGreatGate.S_SOCKET_EYE);
                    g.veil.addGate(new int[]{k.x(), k.y(), k.z(), MarshintineGreatGate.KEEP});
                }
            }
        }
        if (s.name().startsWith("orb")) {   // v0.1.43: "orb<n>_" about the n-th nearest ore orb; x, z offsets, "c=N" above its middle; 999 looks at it
            long sd = g.chunkWorld.seed(); java.util.List<MarshintineOreOrbs.Orb> all = new java.util.ArrayList<>();
            for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) all.addAll(MarshintineOreOrbs.of(sd, gx, gz));
            all.sort(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x(), q.z())));
            int n = s.name().length() > 3 && Character.isDigit(s.name().charAt(3)) ? s.name().charAt(3) - '0' : 0;
            if (n < all.size()) {
                MarshintineOreOrbs.Orb q = all.get(n);
                g.px = q.x() + s.x() + 0.5; g.pz = q.z() + s.z() + 0.5;
                if (s.height().startsWith("c=")) g.py = q.y() + Double.parseDouble(s.height().substring(2));
                double tx = q.x() + 0.5 - g.px, tz = q.z() + 0.5 - g.pz, ty = q.y() + 0.5 - g.py;
                if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
                if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
            }
        }
        if (s.name().startsWith("sph")) {   // v0.1.42: "sph<n>_" about the n-th nearest biosphere; x, z offsets from its centre, "c=N" above its floor; 999 looks at it
            long sd = g.chunkWorld.seed(); java.util.List<MarshintineHollowSpheres.Sphere> all = new java.util.ArrayList<>();
            for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) { MarshintineHollowSpheres.Sphere q = MarshintineHollowSpheres.of(sd, gx, gz); if (q != null) all.add(q); }
            all.sort(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x(), q.z())));
            int n = s.name().length() > 3 && Character.isDigit(s.name().charAt(3)) ? s.name().charAt(3) - '0' : 0;
            if (n < all.size()) {
                MarshintineHollowSpheres.Sphere q = all.get(n);
                g.px = q.x() + s.x() + 0.5; g.pz = q.z() + s.z() + 0.5;
                if (s.height().startsWith("c=")) g.py = q.y() + Double.parseDouble(s.height().substring(2));
                double tx = q.x() + 0.5 - g.px, tz = q.z() + 0.5 - g.pz, ty = q.y() + 2 - g.py;
                if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
                if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
            }
        }
        if (s.name().startsWith("th")) {   // v0.1.54: "th<n>_" about the n-th nearest Thorn cluster; x, y (c=N), z offsets from its knot; 999 looks at the knot
            java.util.List<MarshintineHollowThorns.Cluster> all = new java.util.ArrayList<>();
            long sd = g.chunkWorld.seed();
            for (int gx = -5; gx <= 5; gx++) for (int gz = -5; gz <= 5; gz++) { MarshintineHollowThorns.Cluster q = MarshintineHollowThorns.of(sd, gx, gz); if (q != null) all.add(q); }
            all.sort(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x(), q.z())));
            int n = s.name().length() > 2 && Character.isDigit(s.name().charAt(2)) ? s.name().charAt(2) - '0' : 0;
            if (n < all.size()) {
                MarshintineHollowThorns.Cluster q = all.get(n);
                double dy = s.height().startsWith("c=") ? Double.parseDouble(s.height().substring(2)) : 0;
                g.px = q.x() + 0.5 + s.x(); g.pz = q.z() + 0.5 + s.z(); g.py = q.y() + dy;
                double tx = q.x() + 0.5 - g.px, tz = q.z() + 0.5 - g.pz, ty = q.y() - g.py;
                if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
                if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
            }
        }
        if (s.name().startsWith("hx")) {   // v0.1.53: "hx<n>_" about the n-th nearest Void Strand; x, z offsets from its axis at that height, "c=N" is the height itself; 999 looks at the axis, pitch 999 level with it
            java.util.List<MarshintineHollowHelix.Helix> all = new java.util.ArrayList<>();
            long sd = g.chunkWorld.seed();
            for (int gx = -5; gx <= 5; gx++) for (int gz = -5; gz <= 5; gz++) { MarshintineHollowHelix.Helix q = MarshintineHollowHelix.of(sd, gx, gz); if (q != null) all.add(q); }
            all.sort(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x(), q.z())));
            int n = s.name().length() > 2 && Character.isDigit(s.name().charAt(2)) ? s.name().charAt(2) - '0' : 0;
            if (n < all.size()) {
                MarshintineHollowHelix.Helix q = all.get(n);
                double hy = s.height().startsWith("c=") ? Double.parseDouble(s.height().substring(2)) : 100;
                double ax = MarshintineHollowHelix.axisX(q, hy), az = MarshintineHollowHelix.axisZ(q, hy);
                g.px = ax + s.x(); g.pz = az + s.z(); g.py = hy;
                if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(ax - g.px, -(az - g.pz)));
                if (s.pitch() == 999) g.pitch = 0f;
            }
        }
        if (s.name().startsWith("br_")) {   // v0.1.41: about the first rope bridge from the home island; x along it from the middle, z to the side, "c=N" above the deck
            java.util.List<MarshintineHollowBridges.Bridge> hb = MarshintineHollowBridges.home(g.chunkWorld.seed());
            if (!hb.isEmpty()) {
                MarshintineHollowBridges.Bridge b = hb.get(0);
                double mid = (b.s1() + b.s2()) / 2, sx = mid + s.x();
                g.px = b.ax() + b.ux() * sx + b.uz() * s.z(); g.pz = b.az() + b.uz() * sx - b.ux() * s.z();
                if (s.height().startsWith("c=")) g.py = b.deckY(sx) + Double.parseDouble(s.height().substring(2));
                double tx = b.ax() + b.ux() * mid - g.px, tz = b.az() + b.uz() * mid - g.pz, ty = b.deckY(mid) - g.py;
                if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
                if (s.yaw() == 998) g.yaw = (float) Math.toDegrees(Math.atan2(b.ux(), -b.uz()));   // along the bridge
                if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
            }
        }
        if (s.name().startsWith("sky_")) {   // v0.1.39: x and z are offsets from the sky citadel nearest the origin, "c=N" is N above its platform; 999 looks at its keep
            MarshintineStratosphere.Citadel c = MarshintineStratosphere.citadelIn(g.chunkWorld.seed(), 0, 0);
            g.px = c.x() + s.x() + 0.5; g.pz = c.z() + s.z() + 0.5;
            if (s.height().startsWith("c=")) g.py = c.y() + Double.parseDouble(s.height().substring(2));
            double tx = c.x() + 0.5 - g.px, tz = c.z() + 0.5 - g.pz, ty = c.y() + 14 - g.py;
            if (s.yaw() == 999) g.yaw = (float) Math.toDegrees(Math.atan2(tx, -tz));
            if (s.pitch() == 999) g.pitch = (float) -Math.toDegrees(Math.atan2(ty, Math.hypot(tx, tz)));
        }
        if (s.name().contains("_anchor") && spawned.add(s.name() + "#anchor")) {   // v0.1.80: "..._anchor" sets a Rift Anchor on the ground four blocks ahead
            double yr = Math.toRadians(g.yaw);
            int ax = (int) Math.floor(g.px + Math.sin(yr) * 4), az = (int) Math.floor(g.pz - Math.cos(yr) * 4);
            if (g.chunkWorld.isAreaLoaded(ax, az, 0)) { int ay = g.chunkWorld.findSurfaceY(ax, az) + 1; g.chunkWorld.setBlock(ax, ay, az, (byte) MarshintineStates114.STONE_HOST); g.chunkWorld.setMeta(ax, ay, az, MarshintineRiftcraft.S_ANCHOR); }
        }
        if (s.name().contains("_rift") && spawned.add(s.name() + "#rift")) {   // v0.1.79: "..._rift" opens a void rift ten blocks ahead
            double yr = Math.toRadians(g.yaw);
            MarshintineVoidRifts.reset();
            MarshintineVoidRifts.openAt((int) Math.floor(g.px + Math.sin(yr) * 10), (int) Math.floor(g.pz - Math.cos(yr) * 10), new java.util.Random(3), g.riftWorld);
        }
        java.util.regex.Matcher cm = java.util.regex.Pattern.compile("_champ(\\d)(\\d)").matcher(s.name());   /* v0.1.211 "..._champ13" stands champion 1 (the Elder Coo) with modifier 3 (Ultra Armored) ahead */
        if (cm.find() && !spawned.contains(s.name() + "#c")) {
            spawned.add(s.name() + "#c");
            InfernalChampionSystem.CHAMPIONS.clear(); POSED_CH.clear(); POSED_CHAMPS.clear();
            double yr = Math.toRadians(g.yaw), ahead = s.name().contains("_near") ? 6 : 9;
            double x = g.px + Math.sin(yr) * ahead, z = g.pz - Math.cos(yr) * ahead;
            InfernalChampionSystem.Champion c = InfernalChampionSystem.make(Integer.parseInt(cm.group(1)), Integer.parseInt(cm.group(2)), x, g.py, z);
            float face = (float) Math.toDegrees(Math.atan2(g.px - x, -(g.pz - z)));
            if (s.name().contains("_side")) face += 65f;
            c.yaw = face; c.phase = 1.1f; c.posed = true;
            InfernalChampionSystem.CHAMPIONS.add(c); POSED_CH.add(new double[]{x, z, face}); POSED_CHAMPS.add(c);
        }
        java.util.regex.Matcher mm = java.util.regex.Pattern.compile("_mob(\\d+)").matcher(s.name());   // v0.1.38: "..._mob28" stands that creature 5 blocks ahead
        if (mm.find() && !spawned.contains(s.name())) {
            spawned.add(s.name());
            double yr = Math.toRadians(g.yaw);
            g.mobs.removeAll(POSED_MOBS); POSED.clear(); POSED_MOBS.clear();   // only this shot's creatures
            java.util.List<Integer> kinds = new java.util.ArrayList<>();
            do kinds.add(Integer.parseInt(mm.group(1))); while (mm.find());   // v0.1.67: several in a row, side by side
            for (int i = 0; i < kinds.size(); i++) {
                double side = (i - (kinds.size() - 1) / 2.0) * (s.name().contains("_near") ? 0.9 : 1.9), ahead = s.name().contains("_near") ? 2.4 : kinds.size() > 1 ? 6 : 5;   /* v0.1.203 _near: a close portrait */
                double x = g.px + Math.sin(yr) * ahead + Math.cos(yr) * side, z = g.pz - Math.cos(yr) * ahead + Math.sin(yr) * side;
                MarshintineGameApp.MobEntity mob = MarshintineHostiles.create(kinds.get(i), x, g.py, z, new java.util.Random(1));
                mob.yaw = mob.bodyYaw = (float) (g.yaw + 180);   // facing the camera
                if (s.name().contains("_side")) mob.yaw = mob.bodyYaw = mob.yaw + 65f;   /* v0.1.202 a three-quarter view */
                if (mob.kind == MarshintineFauna.STARBELL) { mob.y = g.py + 10; mob.hover = mob.y; }   /* v0.1.203 a starbell hangs in the sky */
                if (mob.kind == MarshintineGoats.GOAT) mob.coat = (i == 0 ? MarshintineGoats.BILLY : 0) | ((i * 3 + 1) % 4);   /* v0.1.210 a mixed herd led by a billy */
                if (mob.kind == MarshintineGoats.GOAT && s.name().contains("_kid") && i == kinds.size() - 1 && i > 0) { mob.baby = true; mob.growTimer = 1e6f; }   /* v0.1.212 the last of the herd a kid */
                g.mobs.add(mob); POSED.add(new double[]{x, z, mob.yaw}); POSED_MOBS.add(mob);
                if (MarshintineLeads.undead(mob.kind) && s.name().contains("_hunt")) {   /* v0.1.202 an undead steed with its rider */
                    MarshintineGameApp.MobEntity rd = MarshintineLeads.mountRider(g.mobs, mob, new java.util.Random(5));
                    POSED.add(new double[]{x, z, mob.yaw}); POSED_MOBS.add(rd);
                }
                if (mob.kind == MarshintineLeads.GARRON) {   /* v0.1.201 its coat, tack and lead */
                    int seen = garronsPosed++;   /* (styles are taken in order, across all the shots) */
                    int[] st = seen < GARRON_STYLES.size() ? GARRON_STYLES.get(seen) : new int[9];
                    mob.armour = st[8];   /* v0.1.202 */
                    mob.coat = st[0]; mob.saddled = st[1] != 0; mob.pack = st[2]; mob.leash = st[3]; mob.kx = st[4]; mob.ky = st[5]; mob.kz = st[6]; mob.baby = st[7] != 0; mob.bond = true; mob.gid = 1 + (int) seen;
                }
            }
            if (s.name().contains("_ride")) for (MarshintineGameApp.MobEntity pm : POSED_MOBS) if (pm.kind == MarshintineLeads.GARRON && pm.saddled) {   /* v0.1.201 a shot from the saddle */
                g.mount = pm; pm.x = g.px; pm.z = g.pz; pm.y = g.py; POSED.set(POSED_MOBS.indexOf(pm), new double[]{g.px, g.pz, g.yaw}); break;
            }
        }
    }

    static void next(MarshintineGameApp g, long window) {
        index++; frames = 0; shotStart = glfwGetTime();
        if (index >= SHOTS.size()) { System.out.println("[SHOWCASE] done"); glfwSetWindowShouldClose(window, true); }
    }

    /** Called after the frame is drawn, before the buffers swap. */
    static String TITLE;

    static void save(long window, Path f) {
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        try {
            Files.createDirectories(f.getParent());
            ByteBuffer buf = BufferUtils.createByteBuffer(w[0] * h[0] * 4);
            glReadBuffer(GL_BACK);
            glReadPixels(0, 0, w[0], h[0], GL_RGBA, GL_UNSIGNED_BYTE, buf);
            BufferedImage img = new BufferedImage(w[0], h[0], BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h[0]; y++) for (int x = 0; x < w[0]; x++) {
                int i = ((h[0] - 1 - y) * w[0] + x) * 4;
                img.setRGB(x, y, ((buf.get(i) & 0xFF) << 16) | ((buf.get(i + 1) & 0xFF) << 8) | (buf.get(i + 2) & 0xFF));
            }
            ImageIO.write(img, "PNG", f.toFile());
            System.out.println("[SHOWCASE] saved " + f);
        } catch (Exception e) { System.out.println("[SHOWCASE] capture failed: " + e); }
    }

    static void afterRender(MarshintineGameApp g, long window) {
        if (TITLE != null) {
            if (++frames < 30 || glfwGetTime() - shotStart < settle) return;
            save(window, out.resolve(TITLE + ".png")); System.exit(0);
        }
        if (index < 0 || index >= SHOTS.size()) return;
        frames++;
        if (frames < 30 || glfwGetTime() - shotStart < settle) return;
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        try {
            Files.createDirectories(out);
            ByteBuffer buf = BufferUtils.createByteBuffer(w[0] * h[0] * 4);
            glReadBuffer(GL_BACK);
            glReadPixels(0, 0, w[0], h[0], GL_RGBA, GL_UNSIGNED_BYTE, buf);
            BufferedImage img = new BufferedImage(w[0], h[0], BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h[0]; y++) for (int x = 0; x < w[0]; x++) {
                int i = ((h[0] - 1 - y) * w[0] + x) * 4;
                img.setRGB(x, y, ((buf.get(i) & 0xFF) << 16) | ((buf.get(i + 1) & 0xFF) << 8) | (buf.get(i + 2) & 0xFF));
            }
            Path f = out.resolve(SHOTS.get(index).name() + ".png");
            ImageIO.write(img, "PNG", f.toFile());
            System.out.println("[SHOWCASE] saved " + f + " after " + frames + " frames; chunks " + g.chunkWorld.chunks.size() + " in memory, " + MarshintineChunkStream.loaded + " read back, " + MarshintineChunkStream.evicted + " saved out");   /* v0.1.176 */
        } catch (Exception e) { System.out.println("[SHOWCASE] capture failed: " + e); }
        next(g, window);
    }
}
