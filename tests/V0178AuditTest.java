package xyz.etworks.marshintine;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.78: the audit. LAN block states, dead code removed, data references, and checks across the whole item set. */
public class V0178AuditTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static Object field(Object o, String name) throws Exception { var f = LanMultiplayer.class.getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    static void setField(Object o, String name, Object v) throws Exception { var f = LanMultiplayer.class.getDeclaredField(name); f.setAccessible(true); f.set(o, v); }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        // ---- LAN: block changes carry their state ----
        LanMultiplayer host = new LanMultiplayer();
        java.net.ServerSocket ss = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress());
        setField(host, "serverSocket", ss);
        ByteArrayOutputStream wire = new ByteArrayOutputStream();
        ((java.util.List<DataOutputStream>) field(host, "clientOuts")).add(new DataOutputStream(wire));
        check(host.isConnected(), "a hosting peer counts as connected");
        host.sendBlock(10, 70, -5, 25);
        host.sendBlock(10, 70, -5, 25);   // the same block twice in a frame goes once
        host.sendBlock(11, 70, -5, 9);
        check(wire.size() == 0, "changes wait for the end of the frame");
        host.flushBlocks((x, y, z) -> x == 10 ? 77 : 64 + 2 * 8 + 3);
        byte[] bytes = wire.toByteArray();
        check(bytes.length == 2 * 16, "two packets, one per block (" + bytes.length + " bytes)");
        LanMultiplayer peer = new LanMultiplayer();
        var rl = LanMultiplayer.class.getDeclaredMethod("readStreamLoop", DataInputStream.class); rl.setAccessible(true);
        rl.invoke(peer, new DataInputStream(new ByteArrayInputStream(bytes)));
        int[] b1 = peer.pendingBlocks.poll(), b2 = peer.pendingBlocks.poll();
        check(b1 != null && b1.length == 5 && b1[0] == 10 && b1[1] == 70 && b1[2] == -5 && b1[3] == 25 && b1[4] == 77, "the other side gets the block and its state (a shrine bowl)");
        check(b2 != null && b2[3] == 9 && b2[4] == 83, "a crop arrives at its age, not as a seedling");
        ByteArrayOutputStream old = new ByteArrayOutputStream(); DataOutputStream od = new DataOutputStream(old);
        od.writeByte(2); od.writeInt(1); od.writeInt(2); od.writeInt(3); od.writeByte(4);
        rl.invoke(peer, new DataInputStream(new ByteArrayInputStream(old.toByteArray())));
        int[] b3 = peer.pendingBlocks.poll();
        check(b3 != null && b3.length == 4 && b3[3] == 4, "the old id-only packet is still understood");
        host.flushBlocks(null);
        check(wire.size() == bytes.length, "nothing more to send after a flush");
        ss.close();
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("if (b.length > 4) chunkWorld.setMeta(b[0], b[1], b[2], b[4]);") && app.contains("net.flushBlocks((x, y, z) -> chunkWorld.getMeta(x, y, z));"), "the game applies incoming states and flushes its own each frame");

        // ---- dead code ----
        for (String dead : new String[]{"private boolean open(byte s", "populatePendingChestLoot", "renderBlockBreakStage3D", "renderTexturedHudOverlay", "handleCampfireOrKilnInteract", "mobBoxClear"})
            check(!app.contains(dead), "removed, unused: " + dead);

        // ---- data references ----
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (int id = 1; id <= MarshintineItemRegistry.lastId(); id++) { var d = MarshintineItemRegistry.get(id); if (d != null) keys.add(d.key); }
        java.util.List<String> unknown = new java.util.ArrayList<>();
        for (String f : new String[]{"chests.rbis", "mobs.rbis", "blocks.rbis", "fishing.rbis"}) {
            String s = Files.readString(Path.of("data/RBI_loot_tables/" + f));
            var m = java.util.regex.Pattern.compile("item: \"marshintine:([a-z0-9_]+)\"").matcher(s);
            while (m.find()) if (!keys.contains(m.group(1))) unknown.add(f + ":" + m.group(1));
        }
        check(unknown.isEmpty(), "every loot table names real items" + (unknown.isEmpty() ? "" : ": " + unknown));
        String recipes = Files.readString(Path.of("data/marshintine_recipes.rbis"));
        java.util.List<String> unknownR = new java.util.ArrayList<>(); int planned = 0;
        for (String block : recipes.split("game\\.recipe\\(")) {
            if (block.contains("planned: true")) { planned++; continue; }   // design notes for items not in the game yet
            var rm = java.util.regex.Pattern.compile("item: \"marshintine:([a-z0-9_]+)\"").matcher(block);
            while (rm.find()) if (!keys.contains(rm.group(1))) unknownR.add(rm.group(1));
        }
        check(unknownR.isEmpty(), "every recipe in the game names real items (" + planned + " planned ones aside)" + (unknownR.isEmpty() ? "" : ": " + unknownR));
        String plan = Files.readString(Path.of("data/marshintine_loot.rbis"));
        check(!plan.contains("wool_baa") && !plan.contains("rose_fox"), "no references to creatures that don't exist");

        // ---- every item ----
        int noIcon = 0, badStack = 0; java.util.List<String> missingIcons = new java.util.ArrayList<>();
        for (int id = 453; id <= MarshintineItemRegistry.LAST_EXTRA; id++) {
            var d = MarshintineItemRegistry.get(id);
            if (d == null) continue;
            if (MarshintineAtlasExt2.icon16(id) == null) { noIcon++; missingIcons.add(d.key); }
            if (d.isTool() && d.maxStack != 1) badStack++;
        }
        check(noIcon == 0, "every item since v0.1.71 has an icon" + (missingIcons.isEmpty() ? "" : ": " + missingIcons));
        check(badStack == 0, "tools never stack");
        int[] probe = {471, 476, 482, 488};
        boolean placeOk = true;
        for (int id : probe) { var d = MarshintineItemRegistry.get(id); if (d.placeableBlockId != 0) placeOk &= MarshintineStates114.dropFor(d.placeableBlockId, d.placeMeta) == id; }
        check(placeOk, "placeable new blocks drop themselves again");

        System.out.println(fails == 0 ? "ALL V0178 CHECKS PASSED (" + n + ")" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
