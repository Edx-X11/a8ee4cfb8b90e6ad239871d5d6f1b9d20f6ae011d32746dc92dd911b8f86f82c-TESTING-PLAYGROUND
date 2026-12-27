package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.169 Single Life: permadeath with Explorer mode, cheats locked, and two dozen more game rules. */
public class V01169SingleLifeTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("v01169");

        // ---------------- the new rules ----------------
        List<String> added = List.of("allowCheats", "daySpeed", "hungerRate", "fallDamagePercent", "doThunderstorms", "doLeafDecay", "doCropGrowth", "doSeasons",
                "doAmbientCreatures", "doVoidRifts", "doBattleTowers", "doWildlife", "doChampions", "doFallingBlocks", "doFluidFlow", "keepExperience", "toolWear",
                "creatureCap", "itemDespawnMinutes", "doItemPickup", "deathCoordinates");
        boolean all = true; for (String n : added) all &= MarshintineGameRules.rule(n) != null && MarshintineGameRules.SINGLE_PLAYER.contains(n);
        check(added.size() + " new rules, all on the single-player screen", all && MarshintineGameRules.RULES.size() >= 24 + added.size() + 3);
        boolean hiddenOff = true; for (String n : MarshintineGameRules.HIDDEN) hiddenOff &= MarshintineGameRules.rule(n) != null && !MarshintineGameRules.SINGLE_PLAYER.contains(n);
        check("Single Life's own rules exist but aren't on the screen", hiddenOff);
        MarshintineGameRules g = new MarshintineGameRules();
        check("sensible defaults", g.get("daySpeed") == 100 && g.get("hungerRate") == 100 && g.get("fallDamagePercent") == 100 && g.get("creatureCap") == 12 && g.get("itemDespawnMinutes") == 5
                && g.is("allowCheats") && g.is("toolWear") && !g.is("keepExperience") && g.is("doItemPickup") && g.is("deathCoordinates"));
        List<Integer> speeds = new ArrayList<>(); for (int i = 0; i < 5; i++) { g.step("daySpeed"); speeds.add(g.get("daySpeed")); }
        check("day speed steps 200, 400, 25, 50, 100", speeds.equals(List.of(200, 400, 25, 50, 100)));
        check("ranges are kept", g.set("daySpeed", "1000") != null && g.set("hungerRate", "0") == null && g.get("hungerRate") == 0 && g.set("itemDespawnMinutes", "0") != null);
        check("their labels read well", MarshintineGameRules.label("daySpeed").equals("DAY SPEED %") && MarshintineGameRules.label("allowCheats").equals("CHEATS") && MarshintineGameRules.label("doCropGrowth").equals("DO CROP GROWTH"));
        boolean everyHelp = true; for (MarshintineGameRules.Rule r : MarshintineGameRules.RULES) everyHelp &= r.help() != null && r.help().length() > 8 && r.def() >= r.min() && (r.max() == 0 || r.def() <= r.max());
        check("every rule explains itself and starts in range", everyHelp);
        int perPage = BetaMenuSystem.RULES_PER_PAGE, pages = (MarshintineGameRules.SINGLE_PLAYER.size() + perPage - 1) / perPage;
        check("the rules screen pages them (" + pages + " pages)", pages == 2 && 108 + (perPage / 2) * 38 < 720 - 90);
        Path rd = tmp.resolve("r"); Files.createDirectories(rd);
        g.set("doSeasons", "false"); g.set("creatureCap", "24"); g.save(rd);
        MarshintineGameRules back = MarshintineGameRules.load(rd);
        check("the new rules save and load", !back.is("doSeasons") && back.get("creatureCap") == 24 && back.warnings.isEmpty());

        // ---------------- Single Life ----------------
        MarshintineGameRules.current = new MarshintineGameRules();
        check("an ordinary realm allows cheats", MarshintineSingleLife.cheatsAllowed() && !MarshintineSingleLife.blocked("/give 3 64") && MarshintineSingleLife.difficulty(1) == 1);
        MarshintineGameRules.current.set("allowCheats", "false");
        check("allowCheats off locks the cheat commands only", MarshintineSingleLife.blocked("/give 3 64") && MarshintineSingleLife.blocked("gamemode creative") && MarshintineSingleLife.blocked("/gamerule keepInventory true")
                && !MarshintineSingleLife.blocked("/help") && !MarshintineSingleLife.blocked("/msg ailsa hi") && !MarshintineSingleLife.blocked(null));
        MarshintineGameRules sl = new MarshintineGameRules();
        MarshintineSingleLife.applyToNew(sl);
        check("a new Single Life realm: one life, no cheats, a cairn on death", sl.is("singleLife") && !sl.is("singleLifeEnded") && !sl.is("allowCheats") && !sl.is("keepInventory"));
        MarshintineGameRules.current = sl; MarshintineGameRules.currentDir = rd;
        check("Single Life is always Hard", MarshintineSingleLife.difficulty(0) == 3 && MarshintineSingleLife.difficulty(2) == 3);
        sl.set("allowCheats", "true");
        check("and allows no cheats even if the rule were switched back on", !MarshintineSingleLife.cheatsAllowed() && MarshintineSingleLife.blocked("/time day"));
        check("before the fall the realm hasn't ended", MarshintineSingleLife.on() && !MarshintineSingleLife.ended());
        MarshintineSingleLife.end(11);
        check("the fall ends it and saves the day", MarshintineSingleLife.ended() && MarshintineGameRules.load(rd).is("singleLifeEnded") && MarshintineGameRules.load(rd).get("singleLifeDay") == 11);
        check("the realm list says so", MarshintineSingleLife.listLine(rd).equals("SINGLE LIFE: ENDED ON DAY 12"));
        Path live = tmp.resolve("live"); Files.createDirectories(live); MarshintineGameRules lr = new MarshintineGameRules(); MarshintineSingleLife.applyToNew(lr); lr.save(live);
        Path plain = tmp.resolve("plain"); Files.createDirectories(plain); new MarshintineGameRules().save(plain);
        check("a living Single Life realm, and an ordinary one", MarshintineSingleLife.listLine(live).equals("SINGLE LIFE") && MarshintineSingleLife.listLine(plain).isEmpty() && MarshintineSingleLife.listLine(tmp.resolve("none")).isEmpty());
        String[] lines = MarshintineSingleLife.rememberLines(0, "FELL FROM A CRAG");
        check("the Highlands remember you", lines[0].equals("THE HIGHLANDS REMEMBER YOU") && lines[1].equals("FELL FROM A CRAG") && lines[2].equals("YOU LASTED 1 DAY") && lines[3].contains("EXPLORER")
                && MarshintineSingleLife.rememberLines(6, null)[2].equals("YOU LASTED 7 DAYS"));

        // ---------------- Explorer mode ----------------
        check("Explorer is its own game mode number", MarshintineSpectator.EXPLORER == 4 && MarshintineSpectator.clampMode(4) == 4 && MarshintineSpectator.clampMode(2) == MarshintineSpectator.SURVIVAL);
        BetaMenuSystem menu = new BetaMenuSystem(tmp.resolve("realms.txt"));
        menu.invIds[3] = 3; menu.invCounts[3] = 5; menu.armorIds[0] = 300;
        MarshintineDeathCairn.clear(menu);
        check("an Explorer carries nothing", MarshintineDeathCairn.carried(menu).isEmpty());
        MarshintineGameRules.current = new MarshintineGameRules(); MarshintineGameRules.currentDir = null;

        System.out.println("== V01169SingleLifeTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
