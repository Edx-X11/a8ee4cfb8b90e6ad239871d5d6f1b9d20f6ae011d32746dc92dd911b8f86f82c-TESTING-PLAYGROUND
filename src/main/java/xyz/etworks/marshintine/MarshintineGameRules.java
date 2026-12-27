package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Alpha v0.1.167: a realm's game rules, kept in {@code gamerules.rbis} in the realm folder. Each rule is a true/false
 * switch or a number within a range; anything missing or out of range keeps its default, so a damaged file never
 * stops a realm. Servers change them with {@code /gamerule}; plugins read them through MarshServerApi.
 */
public final class MarshintineGameRules {
    public static final String FILE = "gamerules.rbis";

    /** One rule: its name, default, range (both 0 for a switch) and what it does. */
    public record Rule(String name, int def, int min, int max, String help) {
        boolean bool() { return min == 0 && max == 0; }
    }

    public static final List<Rule> RULES = List.of(
        new Rule("keepInventory", 0, 0, 0, "keep your things when you die"),
        new Rule("doDaylightCycle", 1, 0, 0, "the sun moves; false stops the clock"),
        new Rule("doWeatherCycle", 1, 0, 0, "the weather changes by itself"),
        new Rule("doMobSpawning", 1, 0, 0, "creatures appear in the world"),
        new Rule("mobGriefing", 1, 0, 0, "creatures can break and move blocks"),
        new Rule("doFireSpread", 1, 0, 0, "fire spreads to burnable blocks"),
        new Rule("naturalRegeneration", 1, 0, 0, "health comes back when you are fed"),
        new Rule("fallDamage", 1, 0, 0, "falling hurts"),
        new Rule("drowningDamage", 1, 0, 0, "running out of air hurts"),
        new Rule("fireDamage", 1, 0, 0, "fire and lava hurt"),
        new Rule("freezeDamage", 1, 0, 0, "deep cold hurts"),
        new Rule("pvp", 1, 0, 0, "players can hurt each other"),
        new Rule("doTileDrops", 1, 0, 0, "broken blocks drop themselves"),
        new Rule("doMobLoot", 1, 0, 0, "creatures drop loot"),
        new Rule("showDeathMessages", 1, 0, 0, "deaths are told in chat"),
        new Rule("announceFeats", 1, 0, 0, "achievements are told in chat"),
        new Rule("hungerDrain", 1, 0, 0, "hunger goes down over time"),
        new Rule("bonusBox", 0, 0, 0, "new players find a bonus box by the spawn instead of a starter kit"),
        new Rule("starterKit", 1, 0, 0, "new players start with the starter kit"),
        new Rule("spawnRadius", 8, 0, 128, "how far from the spawn point new players appear"),
        new Rule("randomTickSpeed", 3, 0, 100, "how fast crops grow and leaves fall; 0 stops them"),
        new Rule("playersSleepingPercent", 100, 0, 100, "how many players must sleep to skip the night"),
        new Rule("maxEntityCramming", 24, 0, 200, "creatures packed into one block before they are hurt"),
        new Rule("spectatorsGenerateChunks", 1, 0, 0, "spectators load new land"),
        // v0.1.169
        new Rule("allowCheats", 1, 0, 0, "commands such as /give, /time and /gamemode, and Creative mode, may be used"),
        new Rule("daySpeed", 100, 25, 400, "how fast the day passes, in percent (100 = a 20-minute day)"),
        new Rule("hungerRate", 100, 0, 400, "how fast you get hungry, in percent"),
        new Rule("fallDamagePercent", 100, 0, 400, "how much falling hurts, in percent"),
        new Rule("doThunderstorms", 1, 0, 0, "thunderstorms and lightning"),
        new Rule("doLeafDecay", 1, 0, 0, "leaves fall when their tree is cut"),
        new Rule("doCropGrowth", 1, 0, 0, "crops grow and farmland dries out"),
        new Rule("doSeasons", 1, 0, 0, "the seasons turn (when Seasons is on in the options)"),
        new Rule("doAmbientCreatures", 1, 0, 0, "lantern moths, gloomrays and sky creatures"),
        new Rule("doVoidRifts", 1, 0, 0, "void rifts tear open on dark nights"),
        new Rule("doBattleTowers", 1, 0, 0, "the Sky's battle towers wake and fight"),
        new Rule("doWildlife", 1, 0, 0, "deer, birds and other wild animals roam"),
        new Rule("doChampions", 1, 0, 0, "infernal champions appear in the Highlands"),
        new Rule("doFallingBlocks", 1, 0, 0, "sand and gravel fall when nothing holds them up"),
        new Rule("doFluidFlow", 1, 0, 0, "water and lava flow"),
        new Rule("keepExperience", 0, 0, 0, "keep all your levels when you die (otherwise half stay)"),
        new Rule("toolWear", 1, 0, 0, "tools and armour wear out"),
        new Rule("creatureCap", 12, 0, 64, "the most creatures that roam near you at once"),
        new Rule("itemDespawnMinutes", 5, 1, 60, "how long dropped items lie before they vanish"),
        new Rule("doItemPickup", 1, 0, 0, "walking over dropped items picks them up"),
        new Rule("deathCoordinates", 1, 0, 0, "tell you where you died"),
        // Single Life (set when the realm is made; not changed by hand)
        new Rule("singleLife", 0, 0, 0, "Single Life: one life; when you fall the realm ends and you wander on as an Explorer"),
        new Rule("singleLifeEnded", 0, 0, 0, "this Single Life realm has ended"),
        new Rule("singleLifeDay", 0, 0, 1000000, "the day a Single Life ended")
    );

    /** v0.1.169: rules a player can't change (Single Life's own; and in Single Life the screen is locked anyway). */
    public static final List<String> HIDDEN = List.of("singleLife", "singleLifeEnded", "singleLifeDay");

    /** v0.1.168: the rules single player uses (and shows on the Game Rules screen); the rest are for servers. */
    public static final List<String> SINGLE_PLAYER = List.of("keepInventory", "doDaylightCycle", "doWeatherCycle", "doMobSpawning", "fallDamage",
            "drowningDamage", "fireDamage", "naturalRegeneration", "hungerDrain", "doMobLoot", "showDeathMessages", "starterKit", "bonusBox",
            /* v0.1.169 */ "allowCheats", "daySpeed", "hungerRate", "fallDamagePercent", "doThunderstorms", "doLeafDecay", "doCropGrowth", "doSeasons",
            "doAmbientCreatures", "doVoidRifts", "doBattleTowers", "doWildlife", "doChampions", "doFallingBlocks", "doFluidFlow", "keepExperience", "toolWear",
            "creatureCap", "itemDespawnMinutes", "doItemPickup", "deathCoordinates");

    /** v0.1.168: the open realm's rules, and the rules a realm being created will get. */
    public static volatile MarshintineGameRules current = new MarshintineGameRules();
    public static volatile MarshintineGameRules pending = new MarshintineGameRules();
    /** v0.1.168: the open realm's folder, where the Game Rules screen saves the current rules (null: none open). */
    public static volatile Path currentDir;

    /** v0.1.168: "keepInventory" -> "KEEP INVENTORY" for the Game Rules screen. */
    public static String label(String name) {
        return switch (name) { case "doMobSpawning" -> "CREATURES APPEAR"; case "daySpeed" -> "DAY SPEED %"; case "hungerRate" -> "HUNGER RATE %"; case "fallDamagePercent" -> "FALL DAMAGE %";
            case "allowCheats" -> "CHEATS"; case "creatureCap" -> "CREATURES NEARBY"; case "itemDespawnMinutes" -> "ITEMS LAST (MIN)"; case "doAmbientCreatures" -> "AMBIENT CREATURES"; case "doMobLoot" -> "CREATURE LOOT"; case "doDaylightCycle" -> "DAYLIGHT CYCLE"; case "doWeatherCycle" -> "WEATHER CYCLE"; case "hungerDrain" -> "HUNGER";
            default -> name.replaceAll("([a-z])([A-Z])", "$1 $2").toUpperCase(java.util.Locale.ROOT); };
    }

    private final Map<String, Integer> values = new LinkedHashMap<>();
    public final List<String> warnings = new ArrayList<>();

    public MarshintineGameRules() { for (Rule r : RULES) values.put(r.name, r.def); }

    public static Rule rule(String name) {
        if (name == null) return null;
        for (Rule r : RULES) if (r.name.equalsIgnoreCase(name.trim())) return r;
        return null;
    }

    public int get(String name) { Rule r = rule(name); return r == null ? 0 : values.get(r.name); }
    public boolean is(String name) { return get(name) != 0; }

    /** The value as text ("true", "8"), or null for an unknown rule. */
    public String text(String name) { Rule r = rule(name); return r == null ? null : r.bool() ? String.valueOf(values.get(r.name) != 0) : String.valueOf(values.get(r.name)); }

    /** Sets a rule from text; returns an error message, or null when it was set. */
    public String set(String name, String value) {
        Rule r = rule(name);
        if (r == null) return "Unknown game rule: " + name;
        String v = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (r.bool()) {
            if (v.equals("true") || v.equals("on") || v.equals("1")) values.put(r.name, 1);
            else if (v.equals("false") || v.equals("off") || v.equals("0")) values.put(r.name, 0);
            else return r.name + " takes true or false";
        } else {
            try { double dv = Double.parseDouble(v); if (dv != Math.rint(dv)) throw new NumberFormatException(); int n = (int) dv; if (n < r.min || n > r.max) return r.name + " takes " + r.min + ".." + r.max; values.put(r.name, n); }
            catch (NumberFormatException e) { return r.name + " takes a number " + r.min + ".." + r.max; }
        }
        if (r.name.equals("keepInventory")) RbiScriptDatapackEngine.keepInventory = values.get(r.name) != 0;
        return null;
    }

    /** A copy (for the Create Realm screen's pending rules). */
    public MarshintineGameRules copy() { MarshintineGameRules g = new MarshintineGameRules(); g.values.putAll(values); return g; }

    /**
     * v0.1.168: the rules of a realm being opened in the game. A realm with no rules file is either new (it takes the
     * Create Realm screen's rules) or from before v0.1.168 (it keeps its things on death, as it always did).
     */
    public static MarshintineGameRules forRealm(Path realmDir, boolean newRealm) {
        if (realmDir != null && Files.isRegularFile(realmDir.resolve(FILE))) return load(realmDir);
        MarshintineGameRules g = newRealm ? pending.copy() : new MarshintineGameRules();
        if (!newRealm) g.set("keepInventory", "true");
        RbiScriptDatapackEngine.keepInventory = g.is("keepInventory");
        if (realmDir != null) try { Files.createDirectories(realmDir); g.save(realmDir); } catch (IOException ignored) { }
        return g;
    }

    /** v0.1.168: pushes the rules into the game's switches (mob spawning, fall damage, keep inventory, the clock). */
    public void applyToGame() {
        RbiScriptDatapackEngine.keepInventory = is("keepInventory");
        RbiScriptDatapackEngine.doDaylightCycle = is("doDaylightCycle");
        RbiScriptDatapackEngine.mobSpawning = is("doMobSpawning");
        RbiScriptDatapackEngine.fallDamage = is("fallDamage");
    }

    /** v0.1.168: the next value of a number rule on the Game Rules screen (a few useful steps, round and round). */
    public void step(String name) {
        Rule r = rule(name);
        if (r == null) return;
        if (r.bool()) { set(r.name, is(r.name) ? "false" : "true"); return; }
        int[] steps = switch (r.name) {
            case "spawnRadius" -> new int[]{0, 4, 8, 16, 32, 64, 128};
            case "randomTickSpeed" -> new int[]{0, 1, 3, 6, 10, 20, 50, 100};
            case "playersSleepingPercent" -> new int[]{0, 25, 50, 75, 100};
            case "maxEntityCramming" -> new int[]{0, 8, 24, 64, 200};
            case "daySpeed" -> new int[]{25, 50, 100, 200, 400};
            case "hungerRate", "fallDamagePercent" -> new int[]{0, 25, 50, 100, 200, 400};
            case "creatureCap" -> new int[]{0, 4, 8, 12, 24, 48, 64};
            case "itemDespawnMinutes" -> new int[]{1, 2, 5, 10, 30, 60};
            default -> new int[]{r.min, r.def, r.max};
        };
        int now = get(r.name), next = steps[0];
        for (int v : steps) if (v > now) { next = v; break; }
        set(r.name, String.valueOf(next));
    }

    public static MarshintineGameRules load(Path realmDir) {
        MarshintineGameRules g = new MarshintineGameRules();
        Path f = realmDir == null ? null : realmDir.resolve(FILE);
        if (f != null && Files.isRegularFile(f)) {
            try {
                Map<String, Object> m = MarshintineServerProperties.parse(Files.readString(f, StandardCharsets.UTF_8), g.warnings);
                for (Map.Entry<String, Object> e : m.entrySet()) {
                    String err = g.set(e.getKey(), String.valueOf(e.getValue()));
                    if (err != null) g.warnings.add(FILE + ": " + err);
                }
            } catch (IOException | RuntimeException e) { g.warnings.add("could not read " + FILE + ": " + e.getMessage()); }
        }
        RbiScriptDatapackEngine.keepInventory = g.is("keepInventory");
        return g;
    }

    public void save(Path realmDir) throws IOException {
        List<String> l = new ArrayList<>();
        l.add("// " + FILE + " - this realm's game rules (RBIScript). Change them here or with /gamerule <rule> <value>.");
        l.add("");
        l.add("game.rules({");
        for (Rule r : RULES) l.add("    " + r.name + ": " + text(r.name) + ",   // " + r.help + (r.bool() ? "" : " (" + r.min + ".." + r.max + ")"));
        l.add("})");
        MarshintineRegionStorage.writeAtomic(realmDir.resolve(FILE), l);
    }

    /** /gamerule [rule [value]] */
    public String command(String rest, Path realmDir) {
        String[] w = rest == null || rest.isBlank() ? new String[0] : rest.trim().split("\\s+");
        if (w.length == 0) {
            StringBuilder b = new StringBuilder("Game rules:");
            for (Rule r : RULES) b.append(' ').append(r.name).append('=').append(text(r.name));
            return b.toString();
        }
        Rule r = rule(w[0]);
        if (r == null) return "Unknown game rule: " + w[0];
        if (w.length == 1) return r.name + " = " + text(r.name) + " (" + r.help + ")";
        String err = set(r.name, w[1]);
        if (err != null) return err;
        if (realmDir != null) try { save(realmDir); } catch (IOException e) { return r.name + " = " + text(r.name) + " (not saved: " + e.getMessage() + ")"; }
        return r.name + " = " + text(r.name);
    }
}
