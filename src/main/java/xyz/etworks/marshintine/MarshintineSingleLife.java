package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Alpha v0.1.169: Single Life, Marshintine's permadeath mode. A realm made in Single Life gives you one life: the
 * difficulty is Hard and can't be changed, cheats are off (no Creative, no commands that give or change things, no
 * Game Rules screen or /gamerule), and when you fall the realm ends.
 *
 * <p>Ending is not deletion. Your things go into a death cairn where you fell (whatever keepInventory says), a screen
 * says "The Highlands remember you" with the days you lasted, and you wander on as an <b>Explorer</b>: flying, never
 * hurt, touching nothing, carrying nothing, but solid, so the world keeps its secrets. The realm stays in the list
 * marked as ended, and opens in Explorer mode from then on.
 */
public final class MarshintineSingleLife {
    private MarshintineSingleLife() {}

    /** Commands that count as cheats (locked when the allowCheats rule is off, as in Single Life and the demo). */
    public static final List<String> CHEATS = List.of("give", "summonitem", "item", "gamemode", "gm", "time", "weather", "tp", "teleport", "heal", "attribute", "build",
            "summon", "spawn", "rbichunk", "gamerule", "infernal", "kill", "xp", "enchant", "effect", "fly", "god", "creative", "survival", "spectator",
            "setblock", "fill");   /* v0.1.170 */

    public static boolean on() { return MarshintineGameRules.current.is("singleLife"); }
    public static boolean ended() { return on() && MarshintineGameRules.current.is("singleLifeEnded"); }
    public static boolean cheatsAllowed() { return MarshintineGameRules.current.is("allowCheats") && !on(); }

    /** Is this chat command a cheat that the open realm doesn't allow? */
    public static boolean blocked(String command) {
        if (command == null) return false;
        String c = command.trim().toLowerCase(Locale.ROOT).replaceFirst("^/", "").split("\\s+", 2)[0];
        return !cheatsAllowed() && CHEATS.contains(c);
    }

    /** The difficulty to play at: Single Life is always Hard. */
    public static int difficulty(int chosen) { return on() ? MarshintineHunger.HARD : chosen; }

    /** Rules for a new Single Life realm: one life, Hard, no cheats, and a cairn on death. */
    public static void applyToNew(MarshintineGameRules r) {
        r.set("singleLife", "true"); r.set("singleLifeEnded", "false"); r.set("allowCheats", "false"); r.set("keepInventory", "false");
    }

    /** Marks the open realm as ended on this day and saves its rules. */
    public static void end(long day) {
        MarshintineGameRules r = MarshintineGameRules.current;
        r.set("singleLifeEnded", "true");
        r.set("singleLifeDay", String.valueOf(Math.max(0, Math.min(1_000_000, day))));
        Path d = MarshintineGameRules.currentDir;
        if (d != null) try { r.save(d); } catch (IOException e) { System.err.println("[SINGLE LIFE] could not save: " + e.getMessage()); }
    }

    /** The realm list's line for a realm folder: "" for an ordinary realm. Reads its gamerules.rbis. */
    public static String listLine(Path realmDir) {
        if (realmDir == null || !java.nio.file.Files.isRegularFile(realmDir.resolve(MarshintineGameRules.FILE))) return "";
        MarshintineGameRules r = MarshintineGameRules.load(realmDir);
        if (!r.is("singleLife")) return "";
        return r.is("singleLifeEnded") ? "SINGLE LIFE: ENDED ON DAY " + (r.get("singleLifeDay") + 1) : "SINGLE LIFE";
    }

    /** The lines of the screen shown when a Single Life ends. */
    public static String[] rememberLines(long day, String cause) {
        long days = day + 1;
        return new String[]{"THE HIGHLANDS REMEMBER YOU", (cause == null ? "YOU FELL" : cause) , "YOU LASTED " + days + (days == 1 ? " DAY" : " DAYS"), "YOU WILL WANDER ON AS AN EXPLORER"};
    }
}
