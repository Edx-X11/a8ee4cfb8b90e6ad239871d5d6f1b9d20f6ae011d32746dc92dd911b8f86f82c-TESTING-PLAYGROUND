package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.20: the Highland Compendium (key L). Advancements in five tabs, a bestiary and a biome almanac, kept per
 * player (by profile UUID) inside each realm as {@code compendium/<uuid>.txt}.
 *
 * <p>Advancements are earned from what the game already reports to scripts ({@link #observe}: block_broken,
 * mob_killed, enter_biome, fish_caught, food_eaten and so on) and from a once-a-second look at the player
 * ({@link #tick}: height, items carried, days survived). Scripts can grant one with {@code game.advancements.grant(id)}.
 * Earning one shows a toast in the top-right corner.</p>
 */
public final class MarshintineCompendium {

    public enum Tab { HIGHLANDS, DEPTHS, SKIES, CRAFT, BATTLE, HEARTH }
    public static final String[] PAGES = {"HIGHLANDS", "DEPTHS", "SKIES", "CRAFT & BUILD", "BATTLE", "HEARTH & HOME", "BESTIARY", "ALMANAC"};   /* v0.1.200 Feats: Hearth & Home */

    /** An advancement: it is earned when its trigger fires ({@code kind:arg}). */
    public record Adv(String id, Tab tab, String title, String desc, String trigger) { }

    public static final List<Adv> ALL = List.of(
            // Highlands: exploring the surface
            new Adv("first_steps", Tab.HIGHLANDS, "First Steps", "Enter a realm of the Old Valley.", "days:0"),
            new Adv("wanderer", Tab.HIGHLANDS, "Wanderer", "Visit 5 different biomes.", "biomes:5"),
            new Adv("cartographer", Tab.HIGHLANDS, "Cartographer", "Visit 15 different biomes.", "biomes:15"),
            new Adv("heather_and_gorse", Tab.HIGHLANDS, "Purple Hills", "Walk the Heather Moorland.", "biome:heather_moorland"),
            new Adv("causeway", Tab.HIGHLANDS, "Giants' Steps", "Stand on the Basalt Causeway.", "biome:basalt_causeway"),
            new Adv("week_survived", Tab.HIGHLANDS, "A Week in the Glen", "Survive 7 days.", "days:7"),
            new Adv("all_seasons", Tab.HIGHLANDS, "Turn of the Year", "Survive 28 days: a whole year of seasons.", "days:28"),
            new Adv("lend_an_ear", Tab.HIGHLANDS, "Lend an Ear", "Hear 10 different pieces of music.", "heard:10"),   /* v0.1.133 Soundscapes */
            new Adv("every_note", Tab.HIGHLANDS, "Every Note", "Hear 40 different pieces of music.", "heard:40"),
            new Adv("night_music", Tab.HIGHLANDS, "After Dark", "Hear one of the pieces that only play at night.", "event:night_music"),
            new Adv("angler", Tab.HIGHLANDS, "Loch Angler", "Catch a fish.", "event:fish_caught"),
            new Adv("stung", Tab.HIGHLANDS, "Did You Get Stung?", "Get stung by a bee.", "event:bee_stung"),   /* v0.1.150 Bees and Honey */
            new Adv("sweet", Tab.HIGHLANDS, "Sweet as Honey", "Bottle honey from a full hive.", "have:honey_bottle"),
            new Adv("bee_our_guest", Tab.HIGHLANDS, "Bee Our Guest", "Take honey from a hive with a campfire under it, without angering the bees.", "event:honey_calm"),
            new Adv("busy_bees", Tab.HIGHLANDS, "The Birds and the Bees", "Breed two bees with flowers.", "event:bee_bred"),
            new Adv("moving_house", Tab.HIGHLANDS, "Moving House", "Move a hive with its bees inside, using Silk Touch.", "event:bees_moved"),
            new Adv("bee_in_a_jar", Tab.HIGHLANDS, "Bee in a Jar", "Catch a bee in a Bee Jar.", "event:bee_caught"),
            new Adv("sticky", Tab.HIGHLANDS, "Sticky Situation", "Slide down the side of a Honey Block.", "event:honey_slide"),
            new Adv("keeper", Tab.CRAFT, "Keeper of the Hive", "Have a Honey Extractor bottle honey for you.", "event:honey_extracted"),
            new Adv("waxed", Tab.CRAFT, "Waxing Lyrical", "Render honeycomb into beeswax.", "have:beeswax"),
            new Adv("candlelight", Tab.HIGHLANDS, "Candlelight", "Light a beeswax candle.", "event:candle_lit"),   /* v0.1.151 Lights of the Realm */
            new Adv("four_wicks", Tab.CRAFT, "Four Wicks", "Stand four candles together in one block.", "event:candles_four"),
            new Adv("rekindled", Tab.HIGHLANDS, "Rekindled", "Light an old burnt-out torch again.", "event:torch_relit"),
            new Adv("sea_glow", Tab.HIGHLANDS, "Light Beneath the Waves", "Hold a Sea Lamp.", "have:sea_lamp"),
            new Adv("marsh_heart", Tab.CRAFT, "A Heart of Marshdust", "Make a Marshstone Lamp.", "have:marshstone_lamp"),
            new Adv("bound", Tab.HIGHLANDS, "Bound for Good", "Try to take off armour held by the Curse of Binding.", "event:curse_bound"),   /* v0.1.152 Leather and Curses */
            new Adv("vanished", Tab.HIGHLANDS, "Gone with the Ghost", "Lose something to the Curse of Vanishing.", "event:curse_vanished"),
            new Adv("dyed_leather", Tab.CRAFT, "Dressed to Dye", "Dye a piece of leather armour.", "event:leather_dyed"),
            new Adv("banner_woven", Tab.CRAFT, "Weaver of the Glen", "Weave a pattern onto a banner at a Loom.", "event:banner_woven"),   /* v0.1.153 */
            new Adv("flag_woven", Tab.CRAFT, "Under Many Flags", "Weave a whole flag at a Loom.", "event:flag_woven"),
            new Adv("item_trimmed", Tab.CRAFT, "AranTrumrr", "Lay a trim on armour or a tool at a Smithing Table.", "event:item_trimmed"),   /* v0.1.154 */
            new Adv("pattern_drawn", Tab.CRAFT, "Hand of the Weaver", "Draw a banner pattern of your own at a Loom.", "event:pattern_drawn"),
            // Depths
            new Adv("below_sea", Tab.DEPTHS, "Under the Hill", "Go below Y 0.", "below:0"),
            new Adv("old_floor", Tab.DEPTHS, "Past the Old Floor", "Go below Y -100, where the world once ended.", "below:-100"),
            new Adv("deep_strata", Tab.DEPTHS, "The Second Deep", "Go below Y -700.", "below:-700"),
            new Adv("void_fog", Tab.DEPTHS, "Into the Void Fog", "Go below Y -1900.", "below:-1900"),
            new Adv("cobalt", Tab.DEPTHS, "Blue in the Rock", "Mine deep cobalt ore.", "break:deep_cobalt_ore"),
            new Adv("rose_crystal", Tab.DEPTHS, "Rose Light", "Mine a rose crystal.", "break:rose_crystal"),
            new Adv("obsidian", Tab.DEPTHS, "Glass of the Ashlands", "Carry obsidian.", "have:obsidian"),
            new Adv("old_keep", Tab.DEPTHS, "The Old Keep", "Find a buried Old Keep.", "event:keep_found"),           // v0.1.22
            new Adv("void_eye", Tab.DEPTHS, "An Eye for the Dark", "Carry a Void Eye.", "have:void_eye"),
            new Adv("the_hollow", Tab.DEPTHS, "Beyond the Gate", "Step through a Void Gate into the Hollow.", "event:hollow_entered"),
            new Adv("gloomcap", Tab.DEPTHS, "Light in the Gloom", "Carry a Gloomcap from the Gloomcap Forest.", "have:gloomcap"),   // v0.1.23
            new Adv("voidsilver", Tab.DEPTHS, "Silver of the Void", "Smelt a Voidsilver Ingot.", "have:voidsilver_ingot"),   // v0.1.24
            new Adv("gloamite", Tab.DEPTHS, "Light from Below", "Carry a Gloamite Shard from under a Hollow isle.", "have:gloamite_shard"),
            new Adv("hollow_wanderer", Tab.DEPTHS, "The Hollow Awakens", "Walk all nine of the Hollow's biomes.", "event:hollow_all_biomes"),
            new Adv("hollow_cathedral", Tab.DEPTHS, "Vespers in the Void", "Find the Hollow Cathedral (a Wayfinder knows the way).", "event:hollow_cathedral_found"),   // v0.1.37
            new Adv("drowned_capital", Tab.DEPTHS, "A City Without Lamps", "Walk through the wall of Ardcraig, the Drowned Capital.", "event:hollow_capital_found"),   // v0.1.51
            new Adv("undercity", Tab.DEPTHS, "Mind the Gap", "Find an Undercity Station of the Marshintine Portal Network.", "event:undercity_found"),   /* v0.1.136 */
            new Adv("tickets_please", Tab.DEPTHS, "Tickets, Please", "Pass an Undercity ticket gate with a Nexus Portal Key.", "event:undercity_gate"),   /* v0.1.137 */
            new Adv("morning_trains", Tab.DEPTHS, "The Morning Trains", "Close an Undercity Station's three breakers in the right order.", "event:undercity_breakers"),   /* v0.1.137 */
            new Adv("nexus", Tab.SKIES, "The Crossing", "Cross from a woken Undercity Station to the Nexus.", "event:nexus_reached"),   /* v0.1.138 */
            new Adv("city_wakes", Tab.DEPTHS, "The City Wakes", "Set a Void Star in a Starcradle and wake an Undercity Station.", "event:city_wakes"),   /* v0.1.137 */
            new Adv("kept_garden", Tab.DEPTHS, "A Garden Kept", "Find a biosphere far below the world, lit by a sun of NeroStone.", "event:deep_sphere_found"),   // v0.1.63
            new Adv("shattered_echo", Tab.DEPTHS, "Something Answered", "Find the Shattered Echo, a ruined library far below the world.", "event:shattered_echo_found"),   // v0.1.61
            new Adv("stained_light", Tab.DEPTHS, "Stained Light", "Carry an amber window from the cathedral.", "have:amber_window"),
            // Skies
            new Adv("above_clouds", Tab.SKIES, "Above the Clouds", "Climb above Y 260.", "above:260"),
            new Adv("thin_air", Tab.SKIES, "Thin Air", "Climb above Y 900.", "above:900"),
            new Adv("cirrus", Tab.SKIES, "Through the Veil", "Climb above the cirrus at Y 1100.", "above:1100"),
            new Adv("glider", Tab.SKIES, "Wings of Wool", "Carry a Highland Glider.", "have:highland_glider"),
            new Adv("storm_core", Tab.SKIES, "Heart of the Storm", "Take a Storm Core from a Storm Sentinel.", "have:storm_core"),
            new Adv("rod", Tab.SKIES, "Catch the Lightning", "Carry a Lightning Rod.", "have:lightning_rod"),
            // Craft & build
            new Adv("planks", Tab.CRAFT, "Timber!", "Carry timber planks.", "have:timber_planks"),
            new Adv("kiln", Tab.CRAFT, "Fired Up", "Carry a Rose Kiln.", "have:rose_kiln"),
            new Adv("skiff", Tab.CRAFT, "Before the Wind", "Carry a Wind Skiff.", "have:wind_skiff"),
            new Adv("marshdust", Tab.CRAFT, "Live Wire", "Carry Marshdust.", "have:marshdust"),
            new Adv("corundum", Tab.CRAFT, "The Hardest Edge", "Carry a Corundum Pickaxe.", "have:corundum_pickaxe"),   // v0.1.22
            new Adv("builder", Tab.CRAFT, "Builder", "Place 500 blocks.", "places:500"),
            new Adv("first_note", Tab.CRAFT, "A Tune of Your Own", "Play a note on a Clarsach.", "event:clarsach_played"),   /* v0.1.133 */
            new Adv("bard", Tab.CRAFT, "Bard of the Glen", "Play 200 notes on a Clarsach.", "notes:200"),
            new Adv("remembered", Tab.CRAFT, "Remembered", "Carry The Five Knights music disc.", "have:music_disc_the_five_knights"),
            new Adv("cook", Tab.CRAFT, "Hearty Fare", "Eat something.", "event:food_eaten"),
            // Battle
            new Adv("first_blood", Tab.BATTLE, "First Blood", "Defeat a hostile creature.", "kills:1"),
            new Adv("hunter", Tab.BATTLE, "Hunter of the Glens", "Defeat 50 hostile creatures.", "kills:50"),
            new Adv("gaunt", Tab.BATTLE, "Crystal Breaker", "Defeat a Gaunt Miner.", "kill:gaunt_miner"),
            new Adv("sentinel", Tab.BATTLE, "Storm Breaker", "Defeat a Storm Sentinel.", "kill:storm_sentinel"),
            new Adv("colossus", Tab.BATTLE, "Cairn Fallen", "Defeat the Cairn Colossus.", "kill:cairn_colossus"),
            new Adv("leviathan", Tab.BATTLE, "Loch Stilled", "Defeat the Abyssal Loch Leviathan.", "kill:loch_leviathan"),
            new Adv("warden", Tab.BATTLE, "Warden of Nothing", "Defeat the Hollow Warden.", "kill:hollow_warden"),   // v0.1.22
            new Adv("last_vespers", Tab.BATTLE, "Last Vespers", "Silence the Vesper Wraith in the cathedral's crypt.", "kill:vesper_wraith"),   // v0.1.38
            new Adv("last_decree", Tab.BATTLE, "The Last Decree", "Bring down the Drowned Regent on its throne in Ardcraig.", "kill:drowned_regent"),   // v0.1.51
            new Adv("crawler", Tab.BATTLE, "Mould Remover", "Defeat a Mould Crawler.", "kill:mould_crawler"),   // v0.1.23
            new Adv("voidsilver_armour", Tab.BATTLE, "Clad in the Void", "Carry a Voidsilver Chestplate.", "have:voidsilver_chestplate"),   // v0.1.24
            /* v0.1.200 Feats: Hearth & Home, the cozy side of the Highlands */
            new Adv("kettle_on", Tab.HEARTH, "Put the Kettle On", "Carry a Copper Kettle.", "have:copper_kettle"),
            new Adv("wee_cuppa", Tab.HEARTH, "A Wee Cuppa", "Drink a cup of tea.", "event:tea_drunk"),
            new Adv("fire_in_the_grate", Tab.HEARTH, "Fire in the Grate", "Carry a Croft Stove.", "have:croft_stove"),
            new Adv("take_a_seat", Tab.HEARTH, "Take a Seat", "Sit down on a chair or stool.", "event:sat_down"),
            new Adv("set_the_table", Tab.HEARTH, "Set the Table", "Carry an Earthenware Plate.", "have:earthenware_plate"),
            new Adv("green_fingers", Tab.HEARTH, "Green Fingers", "Carry a Terracotta Flower Pot.", "have:terracotta_flower_pot"),
            new Adv("weaver", Tab.HEARTH, "Weaver of the Glen", "Weave a Misty Veil tartan at the Loom.", "have:misty_veil_tartan"),
            new Adv("lamplighter", Tab.HEARTH, "Lamplighter", "Carry an Iron Lantern.", "have:iron_lantern"),
            new Adv("copper_glow", Tab.HEARTH, "Copper Glow", "Carry a Copper Lantern.", "have:copper_lantern"),
            new Adv("splash_of_colour", Tab.HEARTH, "A Splash of Colour", "Change a lantern's glow.", "event:lantern_recoloured"),
            new Adv("hung_up", Tab.HEARTH, "Hung on a Chain", "Hang a lantern up.", "event:lantern_hung"),
            new Adv("whats_in_a_name", Tab.HEARTH, "What's in a Name", "Name something at the anvil.", "event:item_named"),
            new Adv("snug", Tab.HEARTH, "Snug as a Bug", "Hear the rain on your own roof.", "event:rain_on_roof"),
            new Adv("after_the_rain", Tab.HEARTH, "After the Rain", "See a rainbow.", "event:rainbow_seen"),
            new Adv("dawn_chorus", Tab.HEARTH, "Dawn Chorus", "Be up to hear the birds sing the sun up.", "event:dawn_chorus"),
            new Adv("summer_glimmers", Tab.HEARTH, "Summer Glimmers", "Stand among a dozen glimmers on a summer night.", "event:glimmers_seen"),
            new Adv("on_a_lead", Tab.HIGHLANDS, "On a Lead", "Put a creature on a lead.", "event:lead_tied"),   /* v0.1.201 */
            new Adv("hitched", Tab.HIGHLANDS, "Hitched", "Tie a creature to a fence.", "event:hitched"),
            new Adv("hill_pony", Tab.HIGHLANDS, "A Pony of the Hills", "Win a garron over with apples, oats or wheat.", "event:garron_bonded"),
            new Adv("in_the_saddle", Tab.HIGHLANDS, "In the Saddle", "Ride a garron.", "event:garron_ridden"),
            new Adv("packhorse", Tab.HIGHLANDS, "Packhorse", "Strap a chest or a barrel on a garron.", "event:garron_packed"),
            new Adv("barded", Tab.BATTLE, "Barded", "Put armour on your garron.", "event:garron_armoured"),   /* v0.1.202 */
            new Adv("bone_rider", Tab.BATTLE, "The Bone Rider", "Saddle a skeleton or bog garron once its rider has fallen.", "event:undead_steed"),
            new Adv("young_ones", Tab.HIGHLANDS, "Young Ones", "Breed two animals.", "event:animals_bred"),   /* v0.1.203 */
            new Adv("wild_friend", Tab.HIGHLANDS, "A Wild Friend", "Win a wildcat over with fish.", "event:wildcat_tamed"),
            new Adv("strung_up", Tab.HIGHLANDS, "Strung Up", "Hang a rope or chain between two posts.", "event:span_strung"),   /* v0.1.204 */
            new Adv("fairy_lights", Tab.HIGHLANDS, "Fairy Lights", "String festoon lights between two posts or lanterns.", "event:string_lights"),
            new Adv("shed_horn", Tab.HIGHLANDS, "Shed on the Crags", "Find a horn a feral goat has shed.", "event:goat_horn_found"),   /* v0.1.210 */
            new Adv("sound_the_horn", Tab.HIGHLANDS, "Sound the Horn", "Blow a horn of your own making.", "event:horn_blown"),
            new Adv("slainte", Tab.HIGHLANDS, "Slainte", "Drink from a drinking horn.", "event:horn_drunk"),
            new Adv("champion_of_the_glen", Tab.BATTLE, "Champion of the Glen", "Fell a champion.", "event:champion_felled"),   /* v0.1.211 */
            new Adv("the_elder_falls", Tab.BATTLE, "The Elder Falls", "Fell the Ultra Elder Coo.", "event:elder_felled"),
            new Adv("timber_framer", Tab.CRAFT, "Timber Framer", "Cut timber framing at the Joiner's Bench.", "event:timber_framed"),   /* v0.1.216 */
            new Adv("master_carpenter", Tab.CRAFT, "Master Carpenter", "Cut a hammerbeam bracket with a Heartsteel Saw.", "event:hammerbeam_made"));

    static final Set<String> HOSTILE_NAMES = Set.of("paleskeer", "drovi", "dreek", "skeleton_swordsman", "bog_slime", "crag_spider", "draggs",
            "lost_miner", "pale_miner", "gaunt_miner", "storm_sentinel", "sky_wisp", "cairn_colossus", "loch_leviathan");

    // ---- one player's progress ----------------------------------------------------------------------------------------
    public final Set<String> done = new LinkedHashSet<>();
    public final Map<String, Integer> kills = new TreeMap<>();
    public final Set<String> biomes = new TreeSet<>();
    public int placed;
    /** v0.1.133: the pieces of music heard in this realm (track ids) and the notes played on a clarsach. */
    public final Set<String> heard = new TreeSet<>();
    public int notes;
    final Deque<String[]> toasts = new ArrayDeque<>();
    /** v0.1.133: an advancement toast is showing in the top-right corner (the music title moves down out of its way). */
    public static boolean toastShowing() { return !current.toasts.isEmpty(); }
    float toastTime;
    /** Called once for each newly earned advancement (chat line, sound, co-op broadcast). */
    public java.util.function.Consumer<Adv> onEarned = a -> { };

    public static Adv find(String id) { for (Adv a : ALL) if (a.id().equals(id)) return a; return null; }
    public int hostileKills() { int n = 0; for (var e : kills.entrySet()) if (HOSTILE_NAMES.contains(e.getKey())) n += e.getValue(); return n; }

    /** Grants an advancement (true when it is new). */
    public boolean grant(String id) {
        Adv a = find(id);
        if (a == null || !done.add(id)) return false;
        toasts.add(new String[]{"FEAT EARNED!", a.title().toUpperCase(Locale.ROOT)});   /* v0.1.200 Feats */
        onEarned.accept(a);
        return true;
    }

    /** Checks every trigger that depends on counts. */
    void recheck() {
        for (Adv a : ALL) {
            if (done.contains(a.id())) continue;
            String[] t = a.trigger().split(":", 2);
            boolean ok = switch (t[0]) {
                case "biomes" -> biomes.size() >= Integer.parseInt(t[1]);
                case "biome" -> biomes.contains(t[1]);
                case "kills" -> hostileKills() >= Integer.parseInt(t[1]);
                case "kill" -> kills.getOrDefault(t[1], 0) > 0;
                case "places" -> placed >= Integer.parseInt(t[1]);
                case "heard" -> heard.size() >= Integer.parseInt(t[1]);   /* v0.1.133 */
                case "notes" -> notes >= Integer.parseInt(t[1]);
                default -> false;
            };
            if (ok) grant(a.id());
        }
    }

    /** A game event (the same ones scripts receive). */
    public void observe(String event, Map<String, Object> data) {
        switch (event) {
            case "mob_killed" -> kills.merge(String.valueOf(data.get("mob")), 1, Integer::sum);
            case "enter_biome" -> biomes.add(String.valueOf(data.get("biome")).replace("marshintine:", ""));
            case "block_placed" -> placed++;
            case "music_track_start", "disc_played" -> { if ("menu".equals(data.get("reason"))) break; Object tr = data.get("track"); if (tr != null) heard.add(String.valueOf(tr).replace("marshintine:", "")); }   /* v0.1.133 */
            case "clarsach_played" -> notes++;
            case "block_broken" -> {
                String key = String.valueOf(data.get("key"));
                for (Adv a : ALL) if (a.trigger().equals("break:" + key)) grant(a.id());
            }
            default -> { }
        }
        for (Adv a : ALL) if (a.trigger().equals("event:" + event)) grant(a.id());
        recheck();
    }

    /** Once a second: where the player is and what they carry. */
    public void tick(double y, long day, Collection<String> carriedKeys) {
        for (Adv a : ALL) {
            if (done.contains(a.id())) continue;
            String[] t = a.trigger().split(":", 2);
            boolean ok = switch (t[0]) {
                case "below" -> y < Integer.parseInt(t[1]);
                case "above" -> y > Integer.parseInt(t[1]);
                case "days" -> day >= Integer.parseInt(t[1]);
                case "have" -> carriedKeys.contains(t[1]);
                default -> false;
            };
            if (ok) grant(a.id());
        }
    }

    // ---- saving -------------------------------------------------------------------------------------------------------
    public static Path file(Path realmFolder, UUID player) { return MarshintineRealmLayout.players(realmFolder).resolve("compendium").resolve(player + ".txt"); }   /* v0.1.174 players/compendium/ */

    public void save(Path f) {
        try {
            StringBuilder b = new StringBuilder("# Highland Compendium (Marshintine v0.1.20)\n");
            for (String d : done) b.append("done ").append(d).append('\n');
            for (var e : kills.entrySet()) b.append("kill ").append(e.getKey()).append(' ').append(e.getValue()).append('\n');
            for (String bi : biomes) b.append("biome ").append(bi).append('\n');
            b.append("placed ").append(placed).append('\n');
            for (String t : heard) b.append("heard ").append(t).append('\n');   /* v0.1.133 (older versions skip these lines) */
            b.append("notes ").append(notes).append('\n');
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            Files.writeString(tmp, b, StandardCharsets.UTF_8);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) { System.out.println("[COMPENDIUM] could not save: " + e.getMessage()); }
    }

    public static MarshintineCompendium load(Path f) {
        MarshintineCompendium c = new MarshintineCompendium();
        try {
            if (Files.exists(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = l.trim().split("\\s+");
                if (p.length < 2 || p[0].startsWith("#")) continue;
                switch (p[0]) {
                    case "done" -> { if (find(p[1]) != null) c.done.add(p[1]); }
                    case "kill" -> { if (p.length > 2) try { c.kills.put(p[1], Math.max(0, Integer.parseInt(p[2]))); } catch (NumberFormatException ignored) { } }
                    case "biome" -> c.biomes.add(p[1]);
                    case "placed" -> { try { c.placed = Math.max(0, Integer.parseInt(p[1])); } catch (NumberFormatException ignored) { } }
                    case "heard" -> c.heard.add(p[1]);   /* v0.1.133 */
                    case "notes" -> { try { c.notes = Math.max(0, Integer.parseInt(p[1])); } catch (NumberFormatException ignored) { } }
                    default -> { }
                }
            }
        } catch (Exception e) { System.out.println("[COMPENDIUM] could not read " + f + ": " + e.getMessage()); }
        return c;
    }

    // ---- the screen ---------------------------------------------------------------------------------------------------
    public static boolean open;
    public static int page;
    /** The progress shown and updated in game (set by the game when a realm opens). */
    public static MarshintineCompendium current = new MarshintineCompendium();

    public static void turnPage(int d) { page = Math.floorMod(page + d, PAGES.length); }

    static void panel(float x0, float y0, float x1, float y1, float r, float g, float b, float a) {
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(r, g, b, a); glBegin(GL_QUADS); glVertex2f(x0, y0); glVertex2f(x1, y0); glVertex2f(x1, y1); glVertex2f(x0, y1); glEnd();
    }

    /** Lines for a page (used by the screen and the tests). */
    public List<String> pageLines(int p, String[] biomeIds) {
        List<String> out = new ArrayList<>();
        if (p < Tab.values().length) {   /* v0.1.200: as many feat pages as tabs, then the bestiary and the almanac */
            Tab t = Tab.values()[p];
            for (Adv a : ALL) if (a.tab() == t) out.add((done.contains(a.id()) ? "[X] " : "[ ] ") + a.title().toUpperCase(Locale.ROOT) + " - " + a.desc());
        } else if (p == Tab.values().length) {
            for (String n : MarshintineMobTuning.NAMES) {
                int k = kills.getOrDefault(n, 0);
                out.add(String.format(Locale.ROOT, "%-22s %s", n.replace('_', ' ').toUpperCase(Locale.ROOT), k > 0 ? "DEFEATED " + k : HOSTILE_NAMES.contains(n) ? "NOT YET MET" : "-"));
            }
        } else {
            int seen = 0;
            for (String b : biomeIds) { boolean v = biomes.contains(b); if (v) seen++; out.add((v ? "[X] " : "[ ] ") + b.replace('_', ' ').toUpperCase(Locale.ROOT)); }
            out.add(0, "BIOMES VISITED: " + seen + " OF " + biomeIds.length);
        }
        return out;
    }

    public static void render(BetaMenuSystem menu, int w, int h) {
        MarshintineCompendium c = current;
        float x0 = w * 0.12f, y0 = h * 0.1f, x1 = w * 0.88f, y1 = h * 0.9f;
        panel(x0, y0, x1, y1, 0.08f, 0.05f, 0.11f, 0.9f);
        panel(x0, y0, x1, y0 + 44, 0.36f, 0.16f, 0.34f, 0.95f);
        txt(menu, x0 + 16, y0 + 12, "HIGHLAND COMPENDIUM   FEATS " + c.done.size() + " / " + ALL.size(), 2f, 1f, 0.86f, 0.95f);
        float tx = x0 + 16;
        for (int i = 0; i < PAGES.length; i++) {
            boolean sel = i == page;
            txt(menu, tx, y0 + 56, PAGES[i], 1.3f, sel ? 1f : 0.62f, sel ? 0.55f : 0.55f, sel ? 0.8f : 0.62f);
            tx += PAGES[i].length() * 9.5f + 22;
        }
        String[] ids = new String[BiomeProvider.Biome.values().length];
        for (int i = 0; i < ids.length; i++) ids[i] = MarshintineBiomeConfig.id(BiomeProvider.Biome.values()[i]).replace("marshintine:", "");
        float ly = y0 + 86;
        for (String l : c.pageLines(page, ids)) {
            if (ly > y1 - 30) break;
            boolean doneLine = l.startsWith("[X]");
            txt(menu, x0 + 20, ly, l, 1.25f, doneLine ? 0.7f : 0.9f, doneLine ? 0.95f : 0.88f, doneLine ? 0.6f : 0.92f);
            ly += 19;
        }
        txt(menu, x0 + 16, y1 - 22, "LEFT / RIGHT: PAGE    L OR ESC: CLOSE    K: STATISTICS", 1.1f, 0.7f, 0.62f, 0.75f);
        glEnable(GL_TEXTURE_2D);
    }

    /** The toast in the top-right corner (call every frame in game). */
    public static void renderToast(BetaMenuSystem menu, int w, float dt) {
        MarshintineCompendium c = current;
        if (c.toasts.isEmpty()) return;
        c.toastTime += dt;
        String[] t = c.toasts.peek();
        float slide = Math.min(1f, Math.min(c.toastTime, 4f - c.toastTime) * 4f);
        float x1 = w - 12, x0 = x1 - 300 * slide;
        panel(x0, 12, x1, 64, 0.12f, 0.07f, 0.16f, 0.92f);
        panel(x0, 12, x0 + 4, 64, 0.96f, 0.45f, 0.71f, 1f);
        if (slide > 0.9f) { txt(menu, x0 + 14, 20, t[0], 1.2f, 0.96f, 0.75f, 0.35f); txt(menu, x0 + 14, 40, t[1], 1.4f, 1f, 1f, 1f); }
        glEnable(GL_TEXTURE_2D);
        if (c.toastTime >= 4f) { c.toasts.poll(); c.toastTime = 0f; }
    }

    static void txt(BetaMenuSystem m, float x, float y, String s, float sc, float r, float g, float b) { m.drawText(Math.round(x), Math.round(y), s, sc, r, g, b); }
}
