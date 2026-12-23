package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.91 Worn Edges: tools wear, break (but are kept), and mend. */
public class V0191ToolWearTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("wear").resolve("realms.txt"));
        MarshintineToolWear.menu = m;
        boolean[] exempt = {false}; MarshintineToolWear.exempt = () -> exempt[0];
        List<String> said = new ArrayList<>(); MarshintineToolWear.say = said::add;
        int[] fx = {0}; MarshintineToolWear.breakFx = () -> fx[0]++;

        // ---- every tool and weapon in the registry wears, armour and blocks don't ----
        int tools = 0, missing = 0, tooBig = 0; String firstMissing = "";
        for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            if (d == null || !d.isTool() || "ARMOR".equals(d.toolClass)) continue;
            tools++;
            if (!MarshintineToolWear.wears(id)) { missing++; if (firstMissing.isEmpty()) firstMissing = id + " " + d.key; }
            if (d.durability > MarshintineToolWear.WEAR_MASK) tooBig++;
        }
        check(tools >= 70 && missing == 0, "all " + tools + " tools wear (first without: " + firstMissing + ")");
        check(tooBig == 0, "every durability fits the 14 wear bits");
        check(!MarshintineToolWear.wears(1) && !MarshintineToolWear.wears(0), "blocks and air never wear");

        // ---- costs ----
        int pick = 15, sword = 105;   // wooden pickaxe (60), wooden sword (60)
        check(MarshintineToolWear.breakCost(pick, 1) == 1 && MarshintineToolWear.breakCost(sword, 1) == 2, "a block costs a pickaxe one use and a sword two");
        int flower = -1; for (int b = 1; b < 256 && flower < 0; b++) if (MarshintineBlockData.hardness(b) == 0f) flower = b;
        check(flower > 0 && MarshintineToolWear.breakCost(pick, flower) == 0, "a block with no hardness costs nothing");
        check(MarshintineToolWear.hitCost(sword) == 1 && MarshintineToolWear.hitCost(pick) == 2, "a blow costs a sword one use and a pickaxe two");

        // ---- wearing down, breaking, keeping ----
        m.invIds[0] = pick; m.invCounts[0] = 1; m.invTags[0] = 0;
        for (int i = 0; i < 59; i++) MarshintineToolWear.use(0, 1);
        check(MarshintineToolWear.wear(m.invTags[0]) == 59 && !MarshintineToolWear.brokenAt(0), "59 uses spent, one left");
        check(MarshintineToolWear.heldOrHand(0) == pick, "a worn tool still works");
        boolean broke = MarshintineToolWear.use(0, 1);
        check(broke && m.invIds[0] == pick && m.invCounts[0] == 1, "the last use breaks it but the tool stays in the slot");
        check(MarshintineToolWear.brokenAt(0) && MarshintineToolWear.heldOrHand(0) == 0, "a broken tool counts as a bare hand");
        check(fx[0] == 1 && said.size() == 1 && said.get(0).contains("BROKE") && said.get(0).contains("REPAIR SHARD"), "it cracks once with a line saying how to mend it");
        check(!MarshintineToolWear.use(0, 5) && fx[0] == 1, "a broken tool loses nothing more");
        check(MarshintineToolWear.tip("WOODEN PICKAXE", pick, m.invTags[0]).contains("BROKEN"), "its tip says BROKEN");
        check(MarshintineToolWear.barFill(pick, m.invTags[0]) == 1f && MarshintineToolWear.barColourFor(pick, m.invTags[0])[1] < 0.1f, "its bar is full dark red");
        check(!ToolAttributeSystem.damageTool(0, pick), "old callers are told it did not vanish (so they never clear the slot)");

        // ---- creative ----
        m.invTags[1] = 0; m.invIds[1] = sword; m.invCounts[1] = 1;
        exempt[0] = true; MarshintineToolWear.use(1, 10); exempt[0] = false;
        check(m.invTags[1] == 0, "creative and spectator wear nothing");

        // ---- wear bits leave the enchantment bits alone ----
        int ench = 5 << MarshintineToolWear.WEAR_BITS;
        m.invTags[1] = ench; MarshintineToolWear.use(1, 3);
        check(m.invTags[1] == (ench | 3), "wear lives in the low bits and keeps the high bits");

        // ---- mending two in a grid ----
        int[] grid = new int[9], tags = new int[9];
        grid[0] = pick; grid[4] = pick; tags[0] = 50; tags[4] = 40;
        int[] r = MarshintineToolWear.repair(grid, tags);
        check(r != null && r[0] == pick && r[1] == 1 && r.length == 3, "two worn pickaxes make one");
        check(r != null && MarshintineToolWear.left(pick, r[2]) == 10 + 20 + 3, "it keeps both tools' uses plus a twentieth (" + (r == null ? -1 : MarshintineToolWear.left(pick, r[2])) + ")");
        tags[0] = 0; tags[4] = 0;
        check(MarshintineToolWear.repair(grid, tags) == null, "two new tools are not joined");
        tags[0] = 60; grid[4] = sword; tags[4] = 10;
        check(MarshintineToolWear.repair(grid, tags) == null, "two different tools are not joined");
        grid[4] = pick; grid[8] = 1;
        check(MarshintineToolWear.repair(grid, tags) == null, "anything else in the grid stops it");
        grid[8] = 0; tags[0] = 60; tags[4] = 60;
        r = MarshintineToolWear.repair(grid, tags);
        check(r != null && MarshintineToolWear.left(pick, r[2]) == 3, "two broken tools mend to a little");
        System.arraycopy(new int[]{pick, 0, 0, 0, pick, 0, 0, 0, 0}, 0, m.tableGrid, 0, 9);
        m.tableGridTags[0] = 30; m.tableGridTags[4] = 30;
        int[] tr = m.getTableResult();
        check(tr[0] == pick && tr.length > 2, "the crafting table offers the mended tool");

        // ---- the tag follows the tool ----
        m.invIds[5] = 0; m.invCounts[5] = 0;
        for (int s = 0; s < 36; s++) { m.invIds[s] = 0; m.invCounts[s] = 0; m.invTags[s] = 0; }
        m.addItem(pick, 1, 42);
        check(m.invIds[0] == pick && m.invTags[0] == 42, "picking up a worn tool keeps its wear");
        m.addItem(pick, 1, 7);
        check(m.invIds[1] == pick && m.invTags[1] == 7, "a second one goes into its own slot with its own wear");
        check(BetaMenuSystem.keepsTag(pick) && !BetaMenuSystem.keepsTag(1), "tools keep their tags when they move, blocks don't");

        // ---- source hooks ----
        String g = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String in = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        String b = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java"));
        check(g.contains("MarshintineToolWear.useBreak(selectedSlot, menu.invIds[selectedSlot], tid & 0xFF)"), "breaking a block wears the held tool");
        check(g.contains("MarshintineToolWear.useHit(selectedSlot, held)"), "hitting a creature wears it");
        check(g.contains("MarshintineToolWear.useBreak(selectedSlot, tool, pid)"), "the abyss tunnel's second block wears it too");
        check(g.contains("int tool = MarshintineToolWear.heldOrHand(selectedSlot)") && in.contains("int heldHit = MarshintineToolWear.heldOrHand(app.selectedSlot)"), "a broken tool digs and hits like a hand");
        check(g.contains("menu.invTags[selectedSlot] = menu.invTags[rSlot]"), "the refill from the pack brings the tool's wear along");
        check(b.contains("drawInvSlot(int x, int y, int sz, int id, int count, int tag)") && g.contains("MarshintineToolWear.barFill(bid, menu.invTags[i])"), "slots and the hotbar draw the wear bar");

        System.out.println(fails == 0 ? "ALL " + n + " TOOL WEAR CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
