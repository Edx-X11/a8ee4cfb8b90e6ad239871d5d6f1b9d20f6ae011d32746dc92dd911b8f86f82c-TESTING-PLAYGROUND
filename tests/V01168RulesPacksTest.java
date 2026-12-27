package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** v0.1.168 Rules and Packs: game rules in single player, the start choice, data packs (.rbis, .rbijson, .rbipack), the death cairn. */
public class V01168RulesPacksTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("v01168");

        // ---------------- game rules for realms ----------------
        Path oldRealm = tmp.resolve("old"), newRealm = tmp.resolve("new");
        Files.createDirectories(oldRealm);
        MarshintineGameRules.pending = new MarshintineGameRules();
        MarshintineGameRules.pending.set("keepInventory", "false"); MarshintineGameRules.pending.set("doMobLoot", "false");
        MarshintineGameRules or = MarshintineGameRules.forRealm(oldRealm, false), nr = MarshintineGameRules.forRealm(newRealm, true);
        check("a realm from before v0.1.168 keeps its things on death, as it always did", or.is("keepInventory") && Files.isRegularFile(oldRealm.resolve("gamerules.rbis")));
        check("a new realm takes the Create Realm screen's rules", !nr.is("keepInventory") && !nr.is("doMobLoot") && Files.readString(newRealm.resolve("gamerules.rbis")).contains("doMobLoot: false"));
        MarshintineGameRules.pending.set("doMobLoot", "true");
        check("and keeps them (its file wins after that)", !MarshintineGameRules.forRealm(newRealm, true).is("doMobLoot"));
        check("the pending rules are a copy, not shared", nr != MarshintineGameRules.pending && nr.copy().is("keepInventory") == nr.is("keepInventory"));
        nr.set("doMobSpawning", "false"); nr.set("fallDamage", "false"); nr.set("doDaylightCycle", "false"); nr.set("keepInventory", "true");
        nr.applyToGame();
        check("rules reach the game's switches", !RbiScriptDatapackEngine.mobSpawning && !RbiScriptDatapackEngine.fallDamage && !RbiScriptDatapackEngine.doDaylightCycle && RbiScriptDatapackEngine.keepInventory);
        new MarshintineGameRules().applyToGame();
        check("and back", RbiScriptDatapackEngine.mobSpawning && RbiScriptDatapackEngine.fallDamage && !RbiScriptDatapackEngine.keepInventory);
        boolean allKnown = true; for (String n : MarshintineGameRules.SINGLE_PLAYER) allKnown &= MarshintineGameRules.rule(n) != null;
        check("every rule on the single-player screen exists", allKnown && MarshintineGameRules.SINGLE_PLAYER.size() == 13);
        MarshintineGameRules st = new MarshintineGameRules();
        st.step("keepInventory"); boolean on = st.is("keepInventory"); st.step("keepInventory");
        List<Integer> radii = new ArrayList<>(); for (int i = 0; i < 8; i++) { st.step("spawnRadius"); radii.add(st.get("spawnRadius")); }
        check("a switch flips, a number steps round", on && !st.is("keepInventory") && radii.equals(List.of(16, 32, 64, 128, 0, 4, 8, 16)));
        check("labels read well", MarshintineGameRules.label("keepInventory").equals("KEEP INVENTORY") && MarshintineGameRules.label("doMobSpawning").equals("CREATURES APPEAR") && MarshintineGameRules.label("hungerDrain").equals("HUNGER"));

        // ---------------- the start choice ----------------
        MarshintineGameRules sc = new MarshintineGameRules();
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 5; i++) { seen.add(MarshintineWorldStart.START_NAMES[MarshintineWorldStart.startChoice(sc)]); MarshintineWorldStart.nextStart(sc); }
        check("start with the kit, a bonus box, both or nothing", seen.equals(List.of("STARTER KIT", "BONUS BOX", "KIT AND BOX", "NOTHING", "STARTER KIT")));
        check("the choice is the starterKit and bonusBox rules", !sc.is("starterKit") && sc.is("bonusBox"));

        // ---------------- JSON ----------------
        Object j = MarshintineDataPacks.Json.parse("{ // a comment\n \"a\": [1, 2.5, true, null, \"x\\\"y\\u0041\"], \"b\": {\"c\": -3}, }");
        check("JSON reads with comments and a trailing comma", j instanceof Map<?, ?> m && ((List<?>) m.get("a")).equals(Arrays.asList(1L, 2.5, true, null, "x\"yA")) && ((Map<?, ?>) m.get("b")).get("c").equals(-3L));
        String err = ""; try { MarshintineDataPacks.Json.parse("{\n  \"a\": [1, 2\n}"); } catch (IllegalArgumentException e) { err = e.getMessage(); }
        check("a JSON mistake names its line", err.startsWith("line 3"));
        check("text is escaped for RBIScript, braces included", MarshintineDataPacks.lit("say {hi} \"there\"\n").equals("\"say \\{hi} \\\"there\\\"\\n\"") && MarshintineDataPacks.lit(Map.of("odd key", 1)).equals("{\"odd key\": 1}"));
        String bad = ""; try { MarshintineDataPacks.toRbis(Map.of("lewt_tables", List.of()), "x.rbijson"); } catch (IllegalArgumentException e) { bad = e.getMessage(); }
        check("a misspelt section is an error, not silence", bad.contains("unknown section \"lewt_tables\""));
        check("plural and singular kinds both work", "recipe".equals(MarshintineDataPacks.kindOf("recipes")) && "biome".equals(MarshintineDataPacks.kindOf("biome")) && "quest".equals(MarshintineDataPacks.kindOf("quests")));

        // ---------------- data packs ----------------
        Path dp = tmp.resolve("realm/datapacks");
        Path p1 = dp.resolve("highland_feast");
        Files.createDirectories(p1.resolve("data/RBI_loot_tables"));
        Files.writeString(p1.resolve("pack.rbijson"), "{\"pack\": {\"name\": \"Highland Feast\", \"description\": \"More food\", \"version\": \"1.2\", \"game_min\": \"0.1.160\"}}");
        Files.writeString(p1.resolve("data/feast.rbijson"), String.join("\n",
            "{",
            "  \"loot_tables\": [ {\"id\": \"packtest:chests/picnic\", \"rolls\": 2, \"entries\": [ {\"item\": 13, \"weight\": 3, \"count\": [1, 4]} ]} ],",
            "  \"recipes\": [ {\"id\": \"packtest:oatcake\", \"shape\": [\"OO\"], \"key\": {\"O\": 3}, \"result\": {\"item\": 3, \"count\": 2}, \"note\": \"a {braced} note\"} ],",
            "  \"recipe\": [ {\"id\": \"packtest:roast\", \"station\": \"rose_kiln\", \"craft_time_ticks\": 60, \"inputs\": [ {\"item\": \"marshintine:salmon\", \"count\": 1} ], \"output\": {\"item\": \"marshintine:cooked_salmon\", \"count\": 1}} ],",
            "  \"game_rules\": {\"keepInventory\": true, \"randomTickSpeed\": 6},",
            "  \"starter_kit\": [ {\"item\": 13, \"count\": 6} ]",
            "}"));
        Files.writeString(p1.resolve("data/RBI_loot_tables/extra.rbis"), "game.loot_table(\"packtest:chests/extra\", rolls: 1, entries: [{item: 3, weight: 1}])\n");
        // a zipped pack (a folder inside the zip)
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(dp.resolve("zipped.rbipack")))) {
            z.putNextEntry(new ZipEntry("zipped/pack.rbijson")); z.write("{\"pack\": {\"version\": \"0.3\"}}".getBytes()); z.closeEntry();
            z.putNextEntry(new ZipEntry("zipped/data/z.rbis")); z.write("game.loot_table(\"packtest:chests/zipped\", rolls: 1, entries: [{item: 3, weight: 1}])\n".getBytes()); z.closeEntry();
            z.putNextEntry(new ZipEntry("../../escape.rbis")); z.write("x".getBytes()); z.closeEntry();
        }
        Files.writeString(dp.resolve("single.rbis"), "game.loot_table(\"packtest:chests/single\", rolls: 1, entries: [{item: 3, weight: 1}])\n");
        Path old = dp.resolve("oldpack"); Files.createDirectories(old.resolve("data"));
        Files.writeString(old.resolve("pack.rbijson"), "{\"pack\": {\"game_max\": \"0.1.100\"}}");
        Path off = dp.resolve("offpack"); Files.createDirectories(off.resolve("data"));
        Path broken = dp.resolve("brokenjson"); Files.createDirectories(broken.resolve("data"));
        Files.writeString(broken.resolve("data/b.rbijson"), "{\"loot_tables\": [ {\"id\": \"x\" ");
        Files.writeString(dp.resolve("disabled.txt"), "# off\noffpack\n");
        List<MarshintineDataPacks.Pack> all = MarshintineDataPacks.activate(dp);
        Map<String, MarshintineDataPacks.Pack> by = new HashMap<>(); for (MarshintineDataPacks.Pack p : all) by.put(p.name, p);
        check("folder, zipped and one-file packs load", by.get("highland_feast").loaded() && by.get("zipped").loaded() && by.get("single").loaded());
        check("a pack's manifest is read", by.get("highland_feast").version.equals("1.2") && by.get("highland_feast").description.equals("More food") && by.get("zipped").version.equals("0.3"));
        check("an outdated pack is skipped with the reason", !by.get("oldpack").loaded() && by.get("oldpack").why.contains("outdated"));
        check("disabled.txt switches a pack off", !by.get("offpack").loaded() && by.get("offpack").why.contains("disabled.txt"));
        check("broken JSON is reported with its line, not fatal", !by.get("brokenjson").loaded() && by.get("brokenjson").why.contains("line 1"));
        check("nothing escapes a zipped pack", !Files.exists(tmp.resolve("realm/escape.rbis")) && !Files.exists(dp.resolve("escape.rbis")) && !Files.exists(tmp.resolve("escape.rbis")));
        check("pack rule defaults and starter items are collected", MarshintineDataPacks.ruleDefaults().get("keepInventory").equals(true) && MarshintineDataPacks.ruleDefaults().get("randomTickSpeed").equals(6L)
                && MarshintineDataPacks.starterKit().size() == 1 && MarshintineDataPacks.starterKit().get(0)[1] == 6);
        check("JSON became RBIScript in .generated/", Files.readString(p1.resolve(".generated/data/feast.rbis")).contains("game.loot_table(\"packtest:chests/picnic\", rolls: 2") && Files.readString(p1.resolve(".generated/data/feast.rbis")).contains("\\{braced}"));
        check("the summary says what loaded", MarshintineDataPacks.summary(all).startsWith("3 of 6 data packs loaded"));
        List<java.nio.file.Path> dataFiles = MarshintineDataPacks.files("data"), lootFiles = MarshintineDataPacks.files("loot");
        check("their files join the game's data", dataFiles.size() == 3 && lootFiles.size() == 1);
        MarshintineRbisHost.Result res = MarshintineScripting.loadAll(ROOT);
        Set<String> ids = new HashSet<>(); for (Map<String, Object> t : MarshintineRbisHost.lootTables()) ids.add(String.valueOf(t.get("id")));
        check("and load with it: loot tables from JSON, RBIScript, zip and single file", res != null && res.diagnostics.isEmpty() && ids.containsAll(List.of("packtest:chests/picnic", "packtest:chests/extra", "packtest:chests/zipped", "packtest:chests/single")));
        check("a Rose Kiln recipe from JSON applies cleanly", res != null && res.problems.stream().noneMatch(x -> x.contains("packtest:roast")) && MarshintineRbisHost.entry("recipe", "packtest:roast") != null);
        check("a recipe from JSON is registered", MarshintineRbisHost.entry("recipe", "packtest:oatcake") != null && "a {braced} note".equals(MarshintineRbisHost.entry("recipe", "packtest:oatcake").get("note")));
        MarshintineDataPacks.deactivate();
        MarshintineScripting.loadAll(ROOT);
        Set<String> after = new HashSet<>(); for (Map<String, Object> t : MarshintineRbisHost.lootTables()) after.add(String.valueOf(t.get("id")));
        check("closing the realm takes the packs away again", !after.contains("packtest:chests/picnic") && MarshintineRbisHost.entry("recipe", "packtest:oatcake") == null && !MarshintineDataPacks.any());
        MarshintineDataPacks.writeReadme(dp);
        check("datapacks/README.txt explains the folder", Files.readString(dp.resolve("README.txt")).contains("disabled.txt"));

        // ---------------- packs collected before the realm exists ----------------
        Path savedRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms");
        try {
            Path pend = MarshintineWorldStart.pendingPacks();
            Files.createDirectories(pend.resolve("mypack/data"));
            Files.writeString(pend.resolve("one.rbijson"), "{}"); Files.writeString(pend.resolve("README.txt"), "x");
            check("the Create Realm screen counts waiting packs", MarshintineWorldStart.pendingPackCount() == 2);
            Path into = tmp.resolve("realms/r1/datapacks");
            MarshintineWorldStart.takePendingPacks(into);
            check("and the new realm takes them", Files.isDirectory(into.resolve("mypack")) && Files.isRegularFile(into.resolve("one.rbijson")) && MarshintineWorldStart.pendingPackCount() == 0 && Files.isRegularFile(into.resolve("README.txt")));
        } finally { MarshintineRealmStorage.REALMS_DIR = savedRealms; }

        // ---------------- the death cairn ----------------
        BetaMenuSystem menu = new BetaMenuSystem(tmp.resolve("realms.txt"));
        menu.invIds[0] = 3; menu.invCounts[0] = 64; menu.invIds[35] = 13; menu.invCounts[35] = 9; menu.invTags[35] = 77;
        menu.armorIds[1] = 300; menu.armorTags[1] = 5; menu.backpackIds[2] = 10; menu.backpackCounts[2] = 32;
        List<int[]> c = MarshintineDeathCairn.carried(menu);
        check("everything carried is gathered, tags and armour too", c.size() == 4 && c.stream().anyMatch(s -> s[0] == 13 && s[1] == 9 && s[2] == 77) && c.stream().anyMatch(s -> s[0] == 300 && s[1] == 1 && s[2] == 5));
        MarshintineDeathCairn.clear(menu);
        check("and the player is left empty-handed", MarshintineDeathCairn.carried(menu).isEmpty());
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        int[] sp = MarshintineDeathCairn.spot(w, 10, 70, 10, 3);
        check("a cairn finds room for its chests", sp != null && sp[1] == 70);
        check("never below the world", !MarshintineDeathCairn.free(w, 0, InfiniteChunkWorld.MIN_Y, 0));

        System.out.println("== V01168RulesPacksTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
