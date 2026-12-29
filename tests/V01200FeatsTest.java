package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.200 Feats: the Compendium's Hearth & Home page, the toast, and the moments that earn them. */
public class V01200FeatsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        long hearth = MarshintineCompendium.ALL.stream().filter(a -> a.tab() == MarshintineCompendium.Tab.HEARTH).count();
        check("sixteen Hearth & Home feats", hearth == 16);
        check("a Hearth & Home page before the bestiary and almanac", MarshintineCompendium.PAGES[5].equals("HEARTH & HOME") && MarshintineCompendium.PAGES[6].equals("BESTIARY") && MarshintineCompendium.PAGES[7].equals("ALMANAC"));
        Set<String> ids = new HashSet<>(); for (MarshintineCompendium.Adv a : MarshintineCompendium.ALL) ids.add(a.id());
        check("feat ids are unique", ids.size() == MarshintineCompendium.ALL.size());
        boolean keys = true;
        for (MarshintineCompendium.Adv a : MarshintineCompendium.ALL) if (a.tab() == MarshintineCompendium.Tab.HEARTH && a.trigger().startsWith("have:")) { String k = a.trigger().substring(5); if (MarshintineItemRegistry.all().stream().noneMatch(d -> d.key.equals(k))) { keys = false; System.out.println("  no item " + k); } }
        check("every item a feat asks for exists", keys);
        MarshintineCompendium c = new MarshintineCompendium();
        for (String e : new String[]{"tea_drunk", "sat_down", "lantern_recoloured", "lantern_hung", "item_named", "rain_on_roof", "rainbow_seen", "dawn_chorus", "glimmers_seen"}) c.observe(e, new LinkedHashMap<>());
        check("each moment earns its feat", c.done.containsAll(List.of("wee_cuppa", "take_a_seat", "splash_of_colour", "hung_up", "whats_in_a_name", "snug", "after_the_rain", "dawn_chorus", "summer_glimmers")));
        c.tick(70, 1, List.of("copper_kettle", "iron_lantern", "misty_veil_tartan"));
        check("carrying things earns theirs", c.done.containsAll(List.of("kettle_on", "lamplighter", "weaver")) && !c.done.contains("copper_glow"));
        check("the toast says FEAT EARNED", c.toasts.stream().allMatch(t -> t[0].equals("FEAT EARNED!")));
        List<String> page = c.pageLines(5, new String[0]);
        check("the Hearth & Home page lists them, ticked when done", page.size() == 16 && page.stream().anyMatch(l -> l.startsWith("[X] A WEE CUPPA")) && page.stream().anyMatch(l -> l.startsWith("[ ] COPPER GLOW")));
        check("the bestiary and almanac moved one page on", c.pageLines(7, new String[]{"x"}).get(0).startsWith("BIOMES VISITED") && !c.pageLines(6, new String[0]).isEmpty());
        String app = src("MarshintineGameApp.java"), menu = src("BetaMenuSystem.java");
        check("the moments are told from the game", app.contains("feat(\"tea_drunk\")") && app.contains("feat(\"sat_down\")") && app.contains("\"lantern_recoloured\"") && app.contains("feat(\"rainbow_seen\")") && app.contains("feat(\"rain_on_roof\")") && app.contains("feat(\"dawn_chorus\")") && app.contains("feat(\"glimmers_seen\")") && menu.contains("fire(\"item_named\""));
        check("each moment is told once a session (no spam)", app.contains("if (featsTold.add(event))"));

        System.out.println("V01200FeatsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01200 FEATS CHECKS PASSED");
        System.exit(0);
    }
}
