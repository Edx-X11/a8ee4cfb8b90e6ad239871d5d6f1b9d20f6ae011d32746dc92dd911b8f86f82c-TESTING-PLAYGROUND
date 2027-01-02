package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Daily maintenance checks that belong to no single version: full inventories, the Void Storage Network, airships, joining co-op, scrolling and small windows. */
public class MaintenanceTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        inventory(); terminal(); voidNetAudit(); airshipAudit(); marshdustAudit(); nightlyRelease(); machinesAudit(); nexusAudit(); beesAudit(); regionSaveAudit(); keptByPlaceAudit(); replacedAudit(); packAudit(); bandsAudit(); ciJdkFallback(); joining(); scrolling(); smallWindows();
        System.out.println(fails == 0 ? "ALL MAINTENANCE CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static BetaMenuSystem menu() throws Exception { return new BetaMenuSystem(Files.createTempDirectory("maint").resolve("realms.txt")); }
    static void fill(BetaMenuSystem m, int id, int count) { for (int i = 0; i < 36; i++) { m.invIds[i] = id; m.invCounts[i] = count; m.invTags[i] = 0; } }
    static int total(BetaMenuSystem m, int id) { int n = 0; for (int i = 0; i < 36; i++) if (m.invIds[i] == id) n += m.invCounts[i]; return n; }

    static void inventory() throws Exception {
        BetaMenuSystem m = menu(); List<int[]> ground = new ArrayList<>(); m.overflow = (id, n, t) -> ground.add(new int[]{id, n, t});
        fill(m, 2, 64);
        check(!m.hasRoom(3) && !m.hasRoom(2) && !m.addItem(3, 1) && total(m, 3) == 0, "a full inventory takes nothing and says so");
        m.invCounts[7] = 60;
        check(m.hasRoom(2) && !m.hasRoom(3) && m.addItemLeft(2, 10, 0) == 6 && m.invCounts[7] == 64, "a part that fits is added and the rest is reported");
        m.giveOrDrop(3, 5);
        check(ground.size() == 1 && Arrays.equals(ground.get(0), new int[]{3, 5, 0}), "what does not fit lands on the ground");
        ground.clear();
        m.craftGrid[1] = 10; m.craftCounts[1] = 12; m.tableGrid[4] = MarshintineFireworks.ROCKET; m.tableCounts[4] = 3; m.tableGridTags[4] = 77;
        m.cursorId = 5; m.cursorCount = 9; m.cursorTag = 0;
        m.returnAllGridItems();
        Set<String> g = new HashSet<>(); for (int[] d : ground) g.add(d[0] + "x" + d[1] + "#" + d[2]);
        check(g.equals(Set.of("10x12#0", MarshintineFireworks.ROCKET + "x3#77", "5x9#0")), "closing a crafting screen with a full inventory drops the grid and the cursor instead of deleting them " + g);
        check(m.craftGrid[1] == 0 && m.tableGrid[4] == 0 && m.tableGridTags[4] == 0 && m.cursorId == 0 && m.cursorCount == 0, "and leaves the grids empty");
        ground.clear(); Arrays.fill(m.invIds, 0); Arrays.fill(m.invCounts, 0);
        m.tableGrid[0] = MarshintineFireworks.ROCKET; m.tableCounts[0] = 3; m.tableGridTags[0] = 91; m.returnAllGridItems();
        check(m.invIds[0] == MarshintineFireworks.ROCKET && m.invCounts[0] == 3 && m.invTags[0] == 91 && ground.isEmpty(), "rockets come back from the grid as three, with their design");
        Arrays.fill(m.invIds, 0); Arrays.fill(m.invCounts, 0);
        check(m.addItem(2, 150) && total(m, 2) == 150, "more than one stack at once is spread over slots, not cut to 64");
        Arrays.fill(m.invIds, 0); Arrays.fill(m.invCounts, 0); m.giveOrDrop((byte) 200, 1);
        check(m.invIds[0] == 200, "an old byte-sized id above 127 arrives as the right item");
        check(!m.addItem(0, 5) && !m.addItem(3, 0) && m.addItemLeft(3, -4, 0) == 0 && total(m, 3) == 0, "nothing is given for no item or no count");
        String app = src("MarshintineGameApp.java");
        check(app.contains("d.age >= 0.25f && menu.addItem(d.blockId, 1, d.tag)) { SoundEngine.playPop(); it.remove(); }") && app.contains("menu.hasRoom(d.blockId)") && app.contains("menu.overflow ="),
                "a dropped item is only taken off the ground when it was picked up");
        String life = src("MarshintineWorldLifecycle.java"); int e = life.indexOf("void saveOnExit");
        check(life.indexOf("returnAllGridItems()", e) > 0 && life.indexOf("returnAllGridItems()", e) < life.indexOf("saveActiveRealm()", e), "closing the window hands back grid and cursor items before saving");
        List<String> bad = new ArrayList<>();
        try (var st = Files.list(ROOT.resolve("src/main/java/xyz/etworks/marshintine"))) {
            for (Path p : st.toList()) for (String l : Files.readString(p).split("\n")) if (l.matches(".*(^|[;{} )])(app\\.|g\\.)*menu\\.addItem\\(.*") && !l.contains("&& menu.addItem(")) bad.add(p.getFileName() + ": " + l.trim());
        }
        check(bad.isEmpty(), "nobody hands out items and ignores that they may not fit " + bad);
    }

    static void terminal() throws Exception {
        int sh = MarshintineStates114.STONE_HOST;
        Map<String, Integer> w = Map.of("0,0,0", MarshintineVoidNet.S_CORE, "1,0,0", MarshintineVoidNet.S_DRIVE, "0,1,0", MarshintineVoidNet.S_TERMINAL);
        MarshintineMistyVeil.Blocks b = new MarshintineMistyVeil.Blocks() {
            public int id(int x, int y, int z) { return w.containsKey(x + "," + y + "," + z) ? sh : 0; }
            public int meta(int x, int y, int z) { return w.getOrDefault(x + "," + y + "," + z, 0); }
        };
        MarshintineVoidNet.State keep = MarshintineVoidNet.state; MarshintineVoidNet.State s = MarshintineVoidNet.state = new MarshintineVoidNet.State();
        try {
            MarshintineVoidNet.Drive d = new MarshintineVoidNet.Drive(); d.cells.add(0); s.drives.put("1,0,0", d);
            MarshintineVoidNet.blocks = b; MarshintineVoidNet.terminalAt = new int[]{0, 1, 0}; MarshintineVoidNet.open();
            MarshintineVoidNet.Net n = MarshintineVoidNet.discover(b, 0, 1, 0);
            MarshintineVoidNet.insert(s, n, 86, 100);
            BetaMenuSystem m = menu(); fill(m, 2, 64); m.invIds[3] = 86; m.invCounts[3] = 60;
            int W = 1280, H = 720, x = W / 2 - 180 + 5, y = H / 2 - 230 + 72 + 5;
            MarshintineVoidNet.click(m, x, y, W, H, false);
            long net = MarshintineVoidNet.contents(s, n).getOrDefault(86, 0L);
            check(m.invCounts[3] == 64 && net == 96, "a terminal with room for 4 gives 4 and keeps 96 (it used to copy the 4): " + m.invCounts[3] + " + " + net);
            MarshintineVoidNet.click(m, x, y, W, H, false);
            check(total(m, 86) + MarshintineVoidNet.contents(s, n).get(86) == 160, "and with no room at all nothing is made or lost");
        } finally { MarshintineVoidNet.state = keep; MarshintineVoidNet.blocks = null; MarshintineVoidNet.terminalAt = null; }
    }

    /** 2026-12-22 audit of the Void Storage Network: ways a drive's items could be lost. */
    static void voidNetAudit() throws Exception {
        int sh = MarshintineStates114.STONE_HOST;
        Path dir = Files.createTempDirectory("vnaudit"), f = dir.resolve("voidnet.dat");
        MarshintineVoidNet.State s = new MarshintineVoidNet.State();
        MarshintineVoidNet.Drive d = new MarshintineVoidNet.Drive(); d.cells.add(1); d.items.put(86, 40L); d.items.put(987654, 12L); s.drives.put("3,4,5", d);
        check(MarshintineItemRegistry.get(987654) == null, "the test id 987654 is unknown to the game (stands for an item of a mod switched off)");
        MarshintineVoidNet.save(f, s);
        MarshintineVoidNet.State r = MarshintineVoidNet.load(f);
        MarshintineVoidNet.Drive rd = r.drives.get("3,4,5");
        check(rd != null && rd.items.getOrDefault(987654, 0L) == 12L && rd.items.getOrDefault(86, 0L) == 40L, "items of an unknown id survive loading (they were dropped, then gone at the next save)");
        MarshintineVoidNet.save(f, r);
        check(MarshintineVoidNet.load(f).drives.get("3,4,5").items.getOrDefault(987654, 0L) == 12L, "and survive the next save too");
        // a drive written with 6 cells (an old or damaged file): the reader must stay in step and still find the items and the next drive
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        try (java.io.DataOutputStream o = new java.io.DataOutputStream(bo)) {
            o.writeInt(0x564E4554); o.writeInt(1); o.writeInt(2);
            o.writeUTF("1,0,0"); o.writeInt(6); for (int i = 0; i < 6; i++) o.writeByte(0); o.writeInt(1); o.writeInt(86); o.writeLong(7);
            o.writeUTF("2,0,0"); o.writeInt(1); o.writeByte(2); o.writeInt(1); o.writeInt(86); o.writeLong(9);
            o.writeInt(1); o.writeUTF("9,9,9"); o.writeInt(0);
        }
        Files.write(f, bo.toByteArray());
        r = MarshintineVoidNet.load(f);
        MarshintineVoidNet.Drive a = r.drives.get("1,0,0"), b2 = r.drives.get("2,0,0");
        check(a != null && a.cells.size() == 4 && a.items.getOrDefault(86, 0L) == 7L && b2 != null && b2.items.getOrDefault(86, 0L) == 9L && r.buses.containsKey("9,9,9"),
                "a drive listing more than 4 cells keeps 4 and the rest of the file still reads right");
        // block events: only a broken network part forgets its drive, and never one holding items
        MarshintineVoidNet.State keep = MarshintineVoidNet.state; MarshintineVoidNet.state = s = new MarshintineVoidNet.State();
        try {
            MarshintineMistyVeil.Blocks air = new MarshintineMistyVeil.Blocks() { public int id(int x, int y, int z) { return 0; } public int meta(int x, int y, int z) { return 0; } };
            MarshintineVoidNet.Drive full = new MarshintineVoidNet.Drive(); full.cells.add(0); full.items.put(86, 5L); s.drives.put("1,2,3", full);
            MarshintineVoidNet.Drive empty = new MarshintineVoidNet.Drive(); empty.cells.add(0); s.drives.put("4,5,6", empty); s.buses.put("4,5,6", 0);
            MarshintineVoidNet.blockEvent(null, air, "block_broken", 1, 1, 2, 3);
            MarshintineVoidNet.blockEvent(null, air, "block_broken", 1, 4, 5, 6);
            check(s.drives.get("1,2,3") == full && s.drives.get("4,5,6") == empty && s.buses.containsKey("4,5,6"), "breaking stone (or anything not a network part) on a drive's x,y,z, e.g. in another dimension, leaves the drive alone");
            MarshintineVoidNet.blockEvent(null, air, "block_broken", sh, 1, 2, 3);
            check(s.drives.get("1,2,3") == full && full.items.get(86) == 5L, "a drive holding items is never forgotten, whatever broke it");
            MarshintineVoidNet.blockEvent(null, air, "block_broken", sh, 4, 5, 6);
            check(!s.drives.containsKey("4,5,6") && !s.buses.containsKey("4,5,6"), "an empty drive or bus that is broken is forgotten as before");
        } finally { MarshintineVoidNet.state = keep; }
        String app = src("MarshintineGameApp.java");
        check(app.contains("MarshintineVoidNet.blockEvent(this, veil.blocks, event, id, x, y, z)"), "block events tell the network which block broke");
        check(app.contains("hardness(tid & 0xFF) >= 0 && !guardedDrive) breakProgress = 1.0f"), "Creative's instant breaking no longer breaks a drive holding items (all its items were lost)");
        int pk = app.indexOf("if (pickarangActive)"), hit = app.indexOf("chunkWorld.setBlock(bx, by, bz, AIR)", pk), guard = app.indexOf("!MarshintineVoidNet.protectedDrive(veil.blocks, bx, by, bz)", pk);
        check(pk > 0 && guard > pk && guard < hit && app.substring(pk, hit).contains("MarshintineBlockData.hardness(hitB & 0xFF) >= 0"), "the Pickarang breaks neither unbreakable blocks nor a drive holding items");
    }

    static class G implements MarshintineCoop.Game {
        final InfiniteChunkWorld w = V016Test.flatWorld(); final List<String> lines = new CopyOnWriteArrayList<>(); volatile int slow;
        void nap() { if (slow > 0) try { Thread.sleep(slow); } catch (InterruptedException ignored) { } }
        public String realmName() { return "Glen"; } public long seed() { return 1; } public String dataHash() { return "0123456789"; }
        public InfiniteChunkWorld world() { return w; } public float worldTime() { return 0; } public String weather() { return "CLEAR"; }
        public byte[] loadGuest(UUID u) { nap(); return null; }   // a slow disk
        public void chat(String l) { lines.add(l); }
        public void applyKv(String ns, String key, int[] v) { }
    }

    /** 2026-12-23 audit of MarshintineAirships: dimensions, airships.dat reading, ships wedged in blocks, the cargo hold's spill. */
    static void airshipAudit() throws Exception {
        Path dir = Files.createTempDirectory("ships"), f = dir.resolve("airships.dat");
        MarshintineAirships.Ship a = new MarshintineAirships.Ship(10, 80, 20, 90f, 0, 1), b = new MarshintineAirships.Ship(-5, 120, 7, 180f, 1, 2), c = new MarshintineAirships.Ship(0, 70, 0, 0f, 0, 3);
        a.dim = 0; b.dim = MarshintineOldKeeps.HOLLOW;
        MarshintineAirships.save(f, List.of(a, b, c));
        List<MarshintineAirships.Ship> r = MarshintineAirships.load(f);
        check(r.size() == 3 && r.get(0).dim == 0 && r.get(1).dim == MarshintineOldKeeps.HOLLOW && r.get(2).dim == MarshintineAirships.ANY_DIM, "airships.dat keeps each ship's dimension");
        check(MarshintineAirships.here(r.get(0), 0) && !MarshintineAirships.here(r.get(0), MarshintineOldKeeps.HOLLOW) && MarshintineAirships.here(r.get(1), MarshintineOldKeeps.HOLLOW) && !MarshintineAirships.here(r.get(1), 0),
                "a ship built in the Hollow is not in the Old Valley at the same x, z (and the other way round)");
        // a version 1 file, as v0.1.26..v0.1.86 wrote it, with a damaged record in the middle, a bad yaw and a height far above the world
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(); java.io.DataOutputStream o = new java.io.DataOutputStream(bo);
        o.writeInt(0x41534850); o.writeInt(1); o.writeInt(3);
        o.writeDouble(1); o.writeDouble(70); o.writeDouble(2); o.writeFloat(Float.NaN); o.writeInt(0); o.writeInt(4);
        o.writeDouble(1); o.writeDouble(70); o.writeDouble(2); o.writeFloat(0); o.writeInt(9); o.writeInt(5);
        o.writeDouble(3); o.writeDouble(1e9); o.writeDouble(4); o.writeFloat(-450f); o.writeInt(1); o.writeInt(6);
        Files.write(f, bo.toByteArray());
        r = MarshintineAirships.load(f);
        check(r.size() == 2 && r.get(0).id == 4 && r.get(1).id == 6 && r.get(0).dim == MarshintineAirships.ANY_DIM && MarshintineAirships.here(r.get(0), 0) && MarshintineAirships.here(r.get(0), MarshintineOldKeeps.HOLLOW),
                "an older airships.dat loads every good ship, still shown in any dimension until flown");
        check(r.get(0).yaw == 0f && r.get(1).yaw == 270f && r.get(1).y <= InfiniteChunkWorld.MAX_Y - 10, "a bad yaw is reset, a yaw is kept in 0..360 and a height above the world comes back inside it");
        // version 2 with a damaged record: the dimensions still line up with the ships kept
        bo = new java.io.ByteArrayOutputStream(); o = new java.io.DataOutputStream(bo);
        o.writeInt(0x41534850); o.writeInt(2); o.writeInt(2);
        o.writeDouble(Double.NaN); o.writeDouble(70); o.writeDouble(2); o.writeFloat(0); o.writeInt(0); o.writeInt(1);
        o.writeDouble(1); o.writeDouble(70); o.writeDouble(2); o.writeFloat(0); o.writeInt(1); o.writeInt(2);
        o.writeInt(1); o.writeInt(MarshintineOldKeeps.HOLLOW);
        Files.write(f, bo.toByteArray());
        r = MarshintineAirships.load(f);
        check(r.size() == 1 && r.get(0).id == 2 && r.get(0).dim == MarshintineOldKeeps.HOLLOW, "a skipped record does not shift the dimensions of the rest");
        byte[] whole = bo.toByteArray(); Files.write(f, Arrays.copyOf(whole, whole.length - 6));
        r = MarshintineAirships.load(f);
        check(r.size() == 1 && r.get(0).id == 2, "a file cut short still gives back the ships read before the cut");
        // a long flight keeps the yaw small
        MarshintineAirships.Ship s = new MarshintineAirships.Ship(0.5, 100, 0.5, 350f, 0, 9);
        MarshintineAirships.Solid air = (x, y, z) -> false;
        for (int i = 0; i < 2000; i++) MarshintineAirships.tick(s, air, 0, 1, 0, 0.05);
        check(s.yaw >= 0f && s.yaw < 360f, "turning for a long time keeps the heading in 0..360 (" + s.yaw + ")");
        // a ship with a block placed inside it can climb out; a free ship still stops at a wall
        MarshintineAirships.Ship w = new MarshintineAirships.Ship(0.5, 100, 0.5, 0f, 0, 10);
        MarshintineAirships.Solid one = (x, y, z) -> x == 0 && z == 0 && y == 99;   // in the hull, in the middle of the ship
        check(MarshintineAirships.blocked(w, one, w.x, w.y, w.z), "(the test block is inside the ship)");
        for (int i = 0; i < 120; i++) MarshintineAirships.tick(w, one, 0, 0, 1, 0.05);
        check(w.y > 103 && !MarshintineAirships.blocked(w, one, w.x, w.y, w.z), "a ship wedged round a block is no longer stuck for good");
        MarshintineAirships.Ship v = new MarshintineAirships.Ship(0.5, 100, 0.5, 0f, 0, 11);
        MarshintineAirships.Solid wall = (x, y, z) -> z <= -8;
        for (int i = 0; i < 400; i++) MarshintineAirships.tick(v, wall, 1, 0, 0, 0.05);
        check(v.z > -5 && !MarshintineAirships.blocked(v, wall, v.x, v.y, v.z), "a free ship still stops at a wall (" + v.z + ")");
        String app = src("MarshintineGameApp.java"), glue = src("MarshintineVeilGlue.java");
        int t = app.indexOf("void tickAirships("), l = app.indexOf("boolean airshipLeftClick()"), rr = app.indexOf("void renderAirships()"), aim = app.indexOf("Ship aimedAirship(");
        check(app.indexOf("MarshintineAirships.here(", t) > t && app.indexOf("MarshintineAirships.here(", t) < app.indexOf("void leaveAirship()", t)
                && app.indexOf("MarshintineAirships.here(", rr) > rr && app.indexOf("MarshintineAirships.here(", aim) > aim && app.indexOf("MarshintineAirships.here(", aim) < app.indexOf("boolean airshipRightClick()"),
                "ships are ticked, drawn and aimed at only in their own dimension");
        check(app.contains("n.dim = chunkWorld.dimension;") && app.contains("piloting = s; riding = null; s.dim = chunkWorld.dimension;"), "a launched or piloted ship takes the dimension it is in");
        int sw = glue.indexOf("void switchDimension(");
        check(glue.indexOf("app.piloting = null;", sw) > sw && glue.indexOf("app.piloting = null;", sw) < glue.indexOf("loadRegionsIntoWorld", sw), "changing dimension lets go of the helm, so the player is not pulled back to the ship");
        check(app.indexOf("machines.spill(s.holdKey()", l) > l && app.indexOf("machines.spill(s.holdKey()", l) < rr && !app.substring(l, rr).contains("Math.min(64, cnt[i])"),
                "a packed-up cargo ship spills its hold with every item's tag (written books, rockets) and forgets the hold's tags");
    }

    /** 2026-12-24 audit of MarshintineMarshdust across a change of dimension (the loaded world is cleared and refilled, often at the same chunk keys). */
    static InfiniteChunkWorld.Chunk slab(InfiniteChunkWorld w, int cx, int cz) {
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 60; y <= 64; y++) c.set(x, y, z, (byte) 3);
        w.chunks.put(InfiniteChunkWorld.key(cx, cz), c);
        return c;
    }

    static void marshdustAudit() throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 99L));
        InfiniteChunkWorld.Chunk c = slab(w, 0, 0);
        c.set(2, 65, 2, (byte) MarshintineMarshdust.LEVER_ON); c.set(3, 65, 2, (byte) MarshintineNewBlocks.MARSH_LAMP);
        MarshintineMarshdust old = w.logic = new MarshintineMarshdust(w);
        for (int i = 0; i < 6; i++) w.logic.update(MarshintineMarshdust.TICK);
        check((w.getMeta(3, 65, 2) & MarshintineBlockStates.LAMP_LIT) != 0, "(a marsh lamp beside a lever that is on lights up)");
        // the other dimension: the same chunk key, a different lamp and lever
        w.chunks.clear();
        c = slab(w, 0, 0);
        c.set(5, 65, 6, (byte) MarshintineMarshdust.LEVER_ON); c.set(6, 65, 6, (byte) MarshintineNewBlocks.MARSH_LAMP);
        for (int i = 0; i < 6; i++) old.update(MarshintineMarshdust.TICK);
        boolean staleDead = (w.getMeta(6, 65, 6) & MarshintineBlockStates.LAMP_LIT) == 0;
        w.logic = new MarshintineMarshdust(w);   // what switchDimension now does (logic = null; the game makes a new one)
        for (int i = 0; i < 6; i++) w.logic.update(MarshintineMarshdust.TICK);
        check(staleDead && (w.getMeta(6, 65, 6) & MarshintineBlockStates.LAMP_LIT) != 0,
                "Marshdust works in the new dimension's chunks: a kept logic never indexed them (" + staleDead + "), a fresh one does");
        String glue = src("MarshintineVeilGlue.java");
        int sw = glue.indexOf("void switchDimension(int to)"), nul = glue.indexOf("app.chunkWorld.logic = null;", sw), load = glue.indexOf("loadRegionsIntoWorld", sw);
        check(sw > 0 && nul > sw && nul < load, "switchDimension drops the Marshdust logic (index, pending ticks, primed charges) before the new dimension loads");
        check(glue.indexOf("app.piloting = null;", sw) > sw && glue.indexOf("app.piloting = null;", sw) < load, "switchDimension lets go of the airship helm (restored 2026-12-24 after a later commit dropped it)");
    }

    /** 2026-12-24: the nightly pre-release is named after the next version (v0.1.102 released -> v0.1.103_Nightly), one at a time. */
    static void nightlyRelease() throws Exception {
        String wf = Files.readString(ROOT.resolve(".github/workflows/release.yml"), StandardCharsets.UTF_8);
        int night = wf.indexOf("NT=\"v${V%.*}.$(( ${V##*.} + 1 ))_Nightly\"");
        check(night > 0 && wf.indexOf("gh release create \"$NT\"", night) > night && wf.indexOf("--prerelease", night) > night,
                "the nightly is published as v<next version>_Nightly, a pre-release");
        check(wf.indexOf("select(endswith(\"_Nightly\"))", night) > night && wf.indexOf("for t in nightly ", night) > night && wf.indexOf("gh release delete \"$t\"", night) > night,
                "older nightlies and the old 'nightly' tag are removed first, so only one is ever listed");
        check(wf.contains("\"!v*_Nightly\""), "a nightly's v-tag never starts a release run of its own");
        int rel = wf.indexOf("gh release create \"v$V\"");
        check(rel > 0 && wf.indexOf("gh release delete \"v${V}_Nightly\"", rel) > rel && wf.indexOf("gh release delete \"v${V}_Nightly\"", rel) < night,
                "publishing a version removes the nightly that led to it (v0.1.105 out -> v0.1.105_Nightly goes)");
        String j = "[{\"html_url\":\"https://github.com/a/b/releases/tag/v0.1.103_Nightly\",\"tag_name\":\"v0.1.103_Nightly\",\"name\":\"Marshintine v0.1.103_Nightly\",\"prerelease\":true,\"published_at\":\"2026-12-25T03:17:00Z\"},"
                + "{\"html_url\":\"https://github.com/a/b/releases/tag/v0.1.102\",\"tag_name\":\"v0.1.102\",\"name\":\"Marshintine Alpha v0.1.102\",\"prerelease\":false,\"published_at\":\"2026-12-24T02:14:01Z\"}]";
        var rs = xyz.etworks.marshlauncher.LauncherContent.parseReleases(j);
        var up = xyz.etworks.marshlauncher.LauncherContent.newerRelease(rs, "0.1.101");
        var none = xyz.etworks.marshlauncher.LauncherContent.newerRelease(rs, "0.1.102");
        var forced = xyz.etworks.marshlauncher.LauncherContent.newerRelease(List.of(new xyz.etworks.marshlauncher.LauncherContent.Release("v0.1.103_Nightly", "n", "https://github.com/a", "2026-12-25", false)), "0.1.102");
        check(rs.size() == 2 && rs.get(0).prerelease() && up != null && up.tag().equals("v0.1.102") && none == null && forced == null,
                "the launcher lists the nightly but never offers it as an update (even if it were not marked pre-release)");
    }

    /** 2026-12-25 audit of MarshintineMechanisms (hoppers, dispensers, blasting charges) and its game glue. */
    static void machinesAudit() throws Exception {
        Map<String, int[]> ids = new HashMap<>(), cnt = new HashMap<>(), tags = new HashMap<>();
        List<int[]> blasted = new ArrayList<>();
        MarshintineMechanisms.Host h = new MarshintineMechanisms.Host() {
            @Override public int[] containerIds(String k) { return ids.computeIfAbsent(k, q -> new int[27]); }
            @Override public int[] containerCounts(String k) { return cnt.computeIfAbsent(k, q -> new int[27]); }
            @Override public int[] containerTags(String k) { return tags.computeIfAbsent(k, q -> new int[27]); }
            @Override public void blockBlasted(int x, int y, int z, int id, int meta) { blasted.add(new int[]{x, y, z, id}); }
            @Override public boolean blastProof(int x, int y, int z) { return x == 9 && y == 65 && z == 9; }
        };
        int before = MarshintineStorage.dimension;
        try {
            InfiniteChunkWorld w = new InfiniteChunkWorld();
            w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 99L));
            InfiniteChunkWorld.Chunk c = slab(w, 0, 0);
            c.set(2, 65, 2, (byte) MarshintineNewBlocks.HOPPER); c.set(2, 66, 2, (byte) 14);
            MarshintineMarshdust md = new MarshintineMarshdust(w); md.mech.host = h;
            // a Highland chest at the same coordinates (plain key) and the Sky's own chest above the hopper
            ids.put("2,66,2", new int[27]); cnt.put("2,66,2", new int[27]); ids.get("2,66,2")[0] = 3; cnt.get("2,66,2")[0] = 10;
            MarshintineStorage.dimension = 3;
            check(MarshintineMechanisms.key(2, 66, 2).equals("d3:2,66,2"), "machines use the world's own container key outside the Highlands (" + MarshintineMechanisms.key(2, 66, 2) + ")");
            h.containerIds("d3:2,66,2")[0] = 4; h.containerCounts("d3:2,66,2")[0] = 5;
            md.mech.tickHopper(1L, 2, 65, 2);
            int[] hi = h.containerIds("d3:2,65,2"), hc = h.containerCounts("d3:2,65,2");
            check(hi[0] == 4 && hc[0] == 1 && cnt.get("2,66,2")[0] == 10 && h.containerCounts("d3:2,66,2")[0] == 4 && !ids.containsKey("2,65,2"),
                    "a hopper in the Sky pulls from the Sky's chest above it, never from the Highland chest at the same coordinates");
            MarshintineStorage.dimension = 0;
            check(MarshintineMechanisms.key(2, 66, 2).equals("2,66,2"), "Highland keys stay plain (old saves read as before)");
            // blasts: containers are handed back to the game to spill; protected blocks stay
            c.set(9, 65, 9, (byte) 3);
            md.mech.explode(2.5, 65.5, 2.5, 3.6f);
            boolean chestHanded = false, hopperHanded = false;
            for (int[] b : blasted) { if (b[3] == 14) chestHanded = true; if (b[3] == MarshintineNewBlocks.HOPPER) hopperHanded = true; }
            check(chestHanded && hopperHanded && (w.getBlockIfLoaded(2, 66, 2) & 0xFF) == 0, "a blast hands each chest and hopper it removes to the game (which spills their items)");
            blasted.clear();
            md.mech.explode(9.5, 65.5, 9.5, 3.6f);
            boolean touched = false; for (int[] b : blasted) if (b[0] == 9 && b[1] == 65 && b[2] == 9) touched = true;
            check(!touched && (w.getBlockIfLoaded(9, 65, 9) & 0xFF) == 3 && !blasted.isEmpty(), "a blast leaves a blast-proof block (a Void Drive holding items) in place");
        } finally { MarshintineStorage.dimension = before; }
        String glue = src("MarshintineMachinesGlue.java");
        int rc = glue.indexOf("boolean rightClick(long win)"), ob = glue.indexOf("void onBroken(int id, int meta"), df = glue.indexOf("static int dropFor(");
        check(glue.indexOf("tid == MarshintineNewBlocks.HOPPER || tid == MarshintineNewBlocks.DISPENSER) { openContainer(win, MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(", rc) > rc
                && glue.indexOf("MarshintineNewBlocks.DISPENSER) spill(MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(x, y, z))", ob) > ob
                && !glue.substring(rc, df).contains("t[0] + \",\" + t[1]") && !glue.substring(ob, df).contains("spill(x + \",\""),
                "hoppers and dispensers open and spill under the world's own key");
        // v0.1.134 extended blockBlasted to tell the Void Storage Network too (fine): keep onBroken first in it
        check(glue.contains("public void blockBlasted(int x, int y, int z, int id, int meta) { onBroken(id, meta, x, y, z);")
                && glue.contains("public boolean blastProof(int x, int y, int z) { return MarshintineVoidNet.protectedDrive(")
                && glue.contains("chestIds.computeIfAbsent(MarshintineStorage.adopt(app.menu, key)"),
                "the game's machine host spills blasted blocks, guards full Void Drives and adopts old saves' keys");
    }

    /** 2026-12-29: blocks that keep their contents by place (v0.1.177..185 workshops, racks, jars, pots) and the pieces that move or replace them. */
    static void keptByPlaceAudit() throws Exception {
        MarshintineItemRegistry.get(MarshintineDrying.RACK);   // registers the flattened blocks
        int before = MarshintineStorage.dimension;
        try {
            MarshintineStorage.dimension = 0;
            InfiniteChunkWorld w = new InfiniteChunkWorld();
            w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 99L));
            InfiniteChunkWorld.Chunk c = slab(w, 0, 0);
            MarshintineMarshdust md = new MarshintineMarshdust(w);
            int east = 5;   // facing6 +x
            // a drying rack with a piece on it in front of a piston: the push is refused, the rack and its piece stay together
            w.setBlock(2, 65, 2, MarshintineNewBlocks.PISTON, east);
            w.setBlock(3, 65, 2, MarshintineDrying.RACK);
            MarshintineDrying.RACKS.clear();
            MarshintineDrying.use(MarshintineStorage.chestKey(3, 65, 2), 183, new int[1], new String[1]);
            boolean pushed = md.mech.extend(2, 65, 2);
            check(!pushed && w.getBlockIdIfLoaded(3, 65, 2) == MarshintineDrying.RACK && w.getBlockIdIfLoaded(4, 65, 2) == 0 && MarshintineDrying.rack("3,65,2") != null,
                    "a piston can't push a drying rack away from what hangs on it (the piece stayed behind at the old place)");
            // a plain flattened block still moves
            w.setBlock(3, 65, 2, 0); w.setBlock(3, 65, 2, 772);
            check(md.mech.extend(2, 65, 2) && w.getBlockIdIfLoaded(4, 65, 2) == 772, "ordinary blocks (Drystane) are still pushed");
            // every block that keeps things by its place
            int[] kept = {MarshintineSmokeworks.SMOKEHOUSE, MarshintineSmokeworks.BLOOMERY, MarshintineDrying.RACK, MarshintineBottles.CROCK, MarshintineBottles.GLASS_JAR,
                    MarshintineLarder.POT, MarshintineLarder.PLATE};
            boolean all = true; for (int id : kept) all &= MarshintineMechanisms.keepsByPlace(id, 0);
            check(all && MarshintineMechanisms.keepsByPlace(MarshintineDecor.WOOD_HOST, MarshintineDecor.WOOD_BARREL) && MarshintineMechanisms.keepsByPlace(29, 0)
                    && MarshintineMechanisms.keepsByPlace(MarshintineStates114.STONE_HOST, MarshintineLibrary.S_SHELF),
                    "smokehouses, bloomeries, racks, jars, crocks, pots, plates, barrels, beds and shelves all stay put");
            check(!MarshintineMechanisms.keepsByPlace(10, 0) && !MarshintineMechanisms.keepsByPlace(MarshintineStates114.STONE_HOST, 0) && !MarshintineMechanisms.keepsByPlace(3, 0)
                    && !MarshintineMechanisms.keepsByPlace(MarshintineBottles.SEA_BOTTLE, 0), "planks, smooth stone, stone and an empty-bottle block still move");
            // a sticky piston won't pull one either
            w.setBlock(6, 65, 5, MarshintineNewBlocks.PISTON, east | MarshintineBlockStates.PISTON_STICKY | MarshintineBlockStates.PISTON_EXTENDED);
            w.setBlock(7, 65, 5, MarshintineNewBlocks.PISTON_HEAD, east); w.setBlock(8, 65, 5, MarshintineLarder.POT);
            md.mech.retract(6, 65, 5);
            check(w.getBlockIdIfLoaded(8, 65, 5) == MarshintineLarder.POT && w.getBlockIdIfLoaded(7, 65, 5) == 0, "a sticky piston leaves a Cooking Pot where it is");
            MarshintineDrying.RACKS.clear();
        } finally { MarshintineStorage.dimension = before; }
        // drying: rain is asked per rack
        MarshintineDrying.RACKS.clear(); MarshintineDrying.CHANGED.clear();
        MarshintineDrying.use("1,64,1", 183, new int[1], new String[1]); MarshintineDrying.use("d2:1,64,1", 183, new int[1], new String[1]);
        MarshintineDrying.tick(4f, k -> !k.startsWith("d2:"));
        check(MarshintineDrying.rack("1,64,1").time[0] == 0f && MarshintineDrying.rack("d2:1,64,1").time[0] == 4f, "a rack out of the rain keeps drying while another stands in it");
        MarshintineDrying.tick(4f, true);
        check(MarshintineDrying.rack("d2:1,64,1").time[0] == 4f, "the old all-or-nothing rain switch still works");
        MarshintineDrying.RACKS.clear(); MarshintineDrying.CHANGED.clear();
        String app = src("MarshintineGameApp.java");
        int rr = app.indexOf("boolean rainOnRack(String key)");
        check(app.contains("MarshintineDrying.tick(dt, this::rainOnRack)") && rr > 0 && app.indexOf("MarshintineOldKeeps.HOLLOW || d == MarshintineNexusHub.NEXUS) return false;", rr) > rr
                && app.indexOf("top == Integer.MIN_VALUE || top <= at[1]", rr) > rr, "rain stops a rack only out in the open, never in the Hollow or the Nexus");
        check(app.contains("if (at != null && chunkWorld.getFlatIfLoaded(at[0], at[1], at[2]) == MarshintineDrying.RACK) chunkWorld.setMeta(")
                && app.contains("if (at != null && MarshintineLarder.isModel(chunkWorld.getFlatIfLoaded(at[0], at[1], at[2]))) chunkWorld.setMeta(")
                && app.contains("if (MarshintineBottles.isJar(chunkWorld.getFlatIfLoaded(x, y, z))) chunkWorld.setMeta(x, y, z, (chunkWorld.getMeta(x, y, z) & 3) | MarshintineBottles.metaBits(k));"),
                "a finished rack, pot or jar redraws only itself, never whatever block was set in its place (its state bits used to be written over that block's)");
    }

    /** 2026-12-30: /setblock and /fill over blocks that keep things by place; co-op players told when a container is spilled. */
    static void replacedAudit() throws Exception {
        MarshintineItemRegistry.get(MarshintineDrying.RACK);   // registers the flattened blocks
        int before = MarshintineStorage.dimension;
        try {
            MarshintineStorage.dimension = 0;
            InfiniteChunkWorld w = new InfiniteChunkWorld();
            w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 99L));
            slab(w, 0, 0);
            List<int[]> told = new ArrayList<>();
            MarshintineBlockCommands.Replaced rec = (x, y, z, id, meta) -> told.add(new int[]{x, y, z, id, meta});
            w.setBlock(2, 65, 2, 14, 1);
            String r = MarshintineBlockCommands.run("setblock", new String[]{"2", "65", "2", "3"}, w, 0, 65, 0, rec);
            check(r != null && r.startsWith("SET") && w.getBlockId(2, 65, 2) == 3 && told.size() == 1 && told.get(0)[3] == 14 && told.get(0)[4] == 1 && told.get(0)[0] == 2,
                    "/setblock over a chest tells the game (old id and state) so its load is spilled, not left keyed at the place for the next chest");
            told.clear();
            w.setBlock(4, 65, 4, 14, 2);
            MarshintineBlockCommands.run("setblock", new String[]{"4", "65", "4", "14:2"}, w, 0, 65, 0, rec);
            check(told.isEmpty() && w.getBlockId(4, 65, 4) == 14, "the same chest set again keeps what it holds");
            told.clear();
            w.setBlock(6, 65, 6, MarshintineDrying.RACK); w.setBlock(7, 65, 6, 3);
            MarshintineBlockCommands.run("fill", new String[]{"6", "65", "6", "7", "65", "6", "0"}, w, 0, 65, 0, rec);
            check(told.size() == 1 && told.get(0)[0] == 6 && w.getBlockId(6, 65, 6) == 0 && w.getBlockId(7, 65, 6) == 0,
                    "/fill tells the game about a drying rack it replaced, and not about plain stone");
            told.clear();
            w.setBlock(9, 65, 9, MarshintineDecor.WOOD_HOST, MarshintineDecor.WOOD_BARREL);
            MarshintineBlockCommands.run("setblock", new String[]{"9", "65", "9", "0"}, w, 0, 65, 0, null);
            check(w.getBlockId(9, 65, 9) == 0, "the old call without a listener still works");
            check(MarshintineBlockCommands.keepsThings(14, 0) && MarshintineBlockCommands.keepsThings(MarshintineNewBlocks.HOPPER, 0) && MarshintineBlockCommands.keepsThings(MarshintineNewBlocks.DISPENSER, 0)
                    && MarshintineBlockCommands.keepsThings(MarshintineKilns.KILN, 0) && MarshintineBlockCommands.keepsThings(MarshintineJukebox.JUKEBOX, 0)
                    && MarshintineBlockCommands.keepsThings(MarshintineLarder.POT, 0) && MarshintineBlockCommands.keepsThings(MarshintineDecor.WOOD_HOST, MarshintineDecor.WOOD_CRATE),
                    "chests, hoppers, dispensers, kilns, jukeboxes, pots and crates count as holding things");
            check(!MarshintineBlockCommands.keepsThings(3, 0) && !MarshintineBlockCommands.keepsThings(10, 0) && !MarshintineBlockCommands.keepsThings(772, 0)
                    && !MarshintineBlockCommands.keepsThings(14 + 256 * 4, 0), "stone, planks, Drystane and a flattened id whose low byte looks like a chest don't");
        } finally { MarshintineStorage.dimension = before; }
        String app = src("MarshintineGameApp.java"), glue = src("MarshintineMachinesGlue.java");
        check(app.contains("MarshintineBlockCommands.run(cmd, args, g.chunkWorld, g.px, g.py, g.pz, (x, y, z, id, meta) -> g.machines.onBroken(id, meta, x, y, z))"),
                "the game spills what /setblock and /fill replaced through the same path as breaking (MachinesGlue.onBroken)");
        int sp = glue.indexOf("void spill(String key, double x, double y, double z)");
        check(sp > 0 && glue.indexOf("if (app.social != null) app.social.containerChanged(key);", sp) > sp && glue.indexOf("if (app.social != null) app.social.containerChanged(key);", sp) < glue.indexOf("void onBroken(", sp),
                "a spilled container is forgotten by co-op players too (a guest breaking a shared chest left the host's copy to spill again)");
    }

    /** 2026-12-25: api.adoptium.net went offline; arm64 runners have no cached Temurin, so every Linux aarch64 build failed. */
    /** 2026-12-26: the Nexus and the Undercity (v0.1.135..139): co-op, and their realm files. */
    /** 2027-01-01: a worn pack's extra 18 slots, and the backpack, on every path that gathers, clears or carries a player's things. */
    static void packAudit() throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("pack").resolve("realms.txt"));
        m.baubleIds[6] = MarshintineBaubles.DELVERS_PACK; m.invIds[0] = 3; m.invCounts[0] = 5;
        m.backpackIds[17] = 10; m.backpackCounts[17] = 20;
        m.packIds[0] = 13; m.packCounts[0] = 9; m.packTags[0] = 77; m.packIds[17] = 4; m.packCounts[17] = 64;
        List<int[]> c = MarshintineDeathCairn.carried(m);
        check(c.size() == 4 && c.stream().anyMatch(s -> s[0] == 13 && s[1] == 9 && s[2] == 77) && c.stream().anyMatch(s -> s[0] == 4 && s[1] == 64),
                "the death cairn gathers a worn pack's extra slots too (slots 19..36 of a Rucksack or Delver's Pack were kept through death)");
        MarshintineDeathCairn.clear(m);
        boolean empty = true; for (int i = 0; i < 18; i++) empty &= m.packIds[i] == 0 && m.packCounts[i] == 0 && m.packTags[i] == 0;
        check(empty && MarshintineDeathCairn.carried(m).isEmpty() && m.baubleIds[6] == MarshintineBaubles.DELVERS_PACK,
                "and clearing empties them (an Explorer carries nothing), while the pack itself, a bauble, stays worn");
        int fullSlots = 36 + 4 + 18 + 18;
        check(fullSlots <= MarshintineDeathCairn.MAX_CHESTS * 27, "three cairn chests hold a full inventory, armour, backpack and pack (" + fullSlots + " stacks)");
        int vanish = MarshintineCurses.withCurse(89, 0, MarshintineCurses.VANISHING);
        m.backpackIds[3] = 89; m.backpackCounts[3] = 1; m.backpackTags[3] = vanish; m.backpackIds[4] = 89; m.backpackCounts[4] = 1;
        m.packIds[5] = 89; m.packCounts[5] = 1; m.packTags[5] = vanish; m.packIds[6] = 89; m.packCounts[6] = 1;
        int gone = MarshintineCurses.died(m);
        check(gone == 2 && m.backpackIds[3] == 0 && m.backpackTags[3] == 0 && m.packIds[5] == 0 && m.packCounts[5] == 0 && m.backpackIds[4] == 89 && m.packIds[6] == 89,
                "the Curse of Vanishing takes cursed things from the backpack and a worn pack too (only the inventory and armour were looked at)");
        String life = src("MarshintineWorldLifecycle.java"), social = src("MarshintineSocialGlue.java");
        check(life.contains("MarshintineIdPalette.apply(remap, app.menu.packIds);"),
                "a changed id palette (a mod switched off or added) remaps a worn pack's extra slots like the inventory and backpack");
        int pb = social.indexOf("byte[] playerBytes()"), ap = social.indexOf("void applyPlayerBytes(byte[] st)");
        check(pb > 0 && social.indexOf("System.arraycopy(app.menu.backpackTags, 0, p.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS); System.arraycopy(app.menu.armorTags, 0, p.armorTags, 0, 4);", pb) > pb
                        && social.indexOf("System.arraycopy(app.menu.backpackTags, 0, p.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS)", pb) < ap,
                "the state a co-op host keeps for a guest carries the backpack's and armour's tags (enchantments, dyes, written books were lost on rejoining)");
        check(ap > 0 && social.indexOf("System.arraycopy(p.backpackTags, 0, app.menu.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS); System.arraycopy(p.armorTags, 0, app.menu.armorTags, 0, 4);", ap) > ap,
                "and the guest takes them back when it rejoins");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.x = 1; p.y = 70; p.z = 2; p.backpackTags[5] = 123; p.armorTags[2] = 456; p.packIds[3] = 13; p.packCounts[3] = 2; p.packTags[3] = 9; p.baubles[6] = MarshintineBaubles.RUCKSACK;
        Path dir = Files.createTempDirectory("packsave");
        MarshintinePlayerData.writePlayer(dir, p);
        MarshintinePlayerData.Player q = MarshintinePlayerData.readPlayer(dir);
        check(q != null && q.backpackTags[5] == 123 && q.armorTags[2] == 456 && q.packIds[3] == 13 && q.packCounts[3] == 2 && q.packTags[3] == 9 && q.baubles[6] == MarshintineBaubles.RUCKSACK,
                "player.dat keeps backpack and armour tags, the pack's slots and the worn pack (the bytes co-op sends)");
    }

    static void nexusAudit() throws Exception {
        String glue = src("MarshintineMachinesGlue.java");
        check(glue.contains("MarshintineVoidNet.blockEvent(app, app.veil.blocks, \"block_broken\", id, x, y, z); }"), "a blast tells the Void Storage Network about each block it removes (v0.1.134)");
        Path dir = Files.createTempDirectory("nexus");
        Path nf = MarshintineNexusHub.file(dir);
        double[] keep = MarshintineNexusHub.returnPos;
        try {
            MarshintineNexusHub.returnPos = new double[]{-1203.5, 11.0, 84.25};
            MarshintineNexusHub.save(nf);
            MarshintineNexusHub.returnPos = null; MarshintineNexusHub.load(nf);
            check(MarshintineNexusHub.returnPos != null && MarshintineNexusHub.returnPos[0] == -1203.5 && MarshintineNexusHub.returnPos[1] == 11.0 && MarshintineNexusHub.returnPos[2] == 84.25
                    && !Files.exists(nf.resolveSibling(nf.getFileName() + ".tmp")), "nexus.txt keeps the crossing point through a save and load, written atomically");
            for (String bad : new String[]{"return NaN 70 4", "return 4 Infinity 4", "return 1e300 70 4", "return 4 -Infinity NaN"}) {
                Files.writeString(nf, "# damaged\n" + bad + "\n");
                MarshintineNexusHub.load(nf);
                check(MarshintineNexusHub.returnPos == null, "a damaged nexus.txt (" + bad + ") is ignored, so the way home falls back to the spawn");
            }
            Files.writeString(nf, "return 10.5 99999 -3.5\n"); MarshintineNexusHub.load(nf);
            check(MarshintineNexusHub.returnPos != null && MarshintineNexusHub.returnPos[1] <= InfiniteChunkWorld.MAX_Y - 2, "an out-of-range height is pulled back inside the world");
            MarshintineNexusHub.returnPos = null; MarshintineNexusHub.save(nf);
            check(!Files.exists(nf), "with no crossing point the file is removed");
        } finally { MarshintineNexusHub.returnPos = keep; }
        String nexus = src("MarshintineNexusHub.java"), power = src("MarshintineUndercityPower.java");
        int sv = nexus.indexOf("public static void save(Path f)"), sv2 = power.indexOf("public static void save(Path f)");
        check(nexus.indexOf("MarshintineRegionStorage.writeAtomic(f,", sv) > sv && nexus.indexOf("Files.write(f,", sv) < 0
                && power.indexOf("MarshintineRegionStorage.writeAtomic(f, lines)", sv2) > sv2 && power.indexOf("Files.write(f,", sv2) < 0,
                "nexus.txt and undercity.txt are written atomically (a crash mid-save keeps the old file)");
        Path uf = MarshintineUndercityPower.file(dir);
        Files.writeString(uf, "# test\n2400 -4800 3 1\n7200 2400 2 0\n");
        MarshintineUndercityPower.load(uf); MarshintineUndercityPower.save(uf); MarshintineUndercityPower.load(uf);
        List<String> ul = Files.readAllLines(uf);
        check(ul.contains("2400 -4800 3 1") && ul.contains("7200 2400 2 0") && !Files.exists(uf.resolveSibling(uf.getFileName() + ".tmp")), "undercity.txt keeps every station's breakers and power through a save and load " + ul);
        MarshintineUndercityPower.load(null);
        int pt = power.indexOf("static boolean portal(MarshintineGameApp app"), co = power.indexOf("if (inCoop(app))", pt), cr = power.indexOf("MarshintineNexusHub.cross(app);", pt), home = power.indexOf("MarshintineNexusHub.goHome(app, false);", pt);
        check(pt > 0 && co > pt && cr > co && home > pt && home < co, "the Nexus portal refuses to cross while hosting or joined to co-op (going home is always allowed)");
        check(power.contains("app.social.coop.hosting() || app.social.coop.connected()"), "co-op is hosting or connected, as at the other gates");
    }

    /** 2026-12-27: bees (v0.1.150): bees taken out of the world by a change of world were lost; a blast kept a colony with Silk Touch. */
    static void beesAudit() throws Exception {
        Map<String, MarshintineBees.Hive> keepH = new LinkedHashMap<>(MarshintineBees.HIVES);
        try {
            MarshintineBees.HIVES.clear(); MarshintineBees.STATE.clear();
            MarshintineBees.Hive h = new MarshintineBees.Hive(1, 10, 64, -7, true); MarshintineBees.HIVES.put(h.key(), h);
            MarshintineBees.Hive same = new MarshintineBees.Hive(0, 10, 64, -7, false); MarshintineBees.HIVES.put(same.key(), same);
            MarshintineGameApp.MobEntity away = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 12, 65, -6), here = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 11, 65, -6),
                    dead = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 13, 65, -6), stung = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 14, 65, -6);
            for (MarshintineGameApp.MobEntity m : List.of(away, here, dead, stung)) { MarshintineBees.Bee b = MarshintineBees.state(m); b.hasHome = true; b.hd = 1; b.hx = 10; b.hy = 64; b.hz = -7; }
            MarshintineBees.state(away).nectar = true; MarshintineBees.state(stung).stung = true;
            MarshintineBees.killed(dead);
            MarshintineBees.settleRemoved(List.of(here));   // the world changed: only 'here' is still in the game's list
            check(h.inside.size() == 1 && h.inside.get(0).nectar && same.inside.isEmpty(), "a bee taken out of the world by a change of world goes back into its own hive, in its own world (" + h.inside.size() + "/" + same.inside.size() + ")");
            check(MarshintineBees.STATE.size() == 1 && MarshintineBees.STATE.containsKey(here), "a bee still in the world keeps its mind; killed and stung bees are not sent home");
            MarshintineGameApp.MobEntity a2 = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 0, 0, 0), a3 = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 0, 0, 0), a4 = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, 0, 0, 0);
            for (MarshintineGameApp.MobEntity m : List.of(a2, a3, a4)) { MarshintineBees.Bee b = MarshintineBees.state(m); b.hasHome = true; b.hd = 1; b.hx = 10; b.hy = 64; b.hz = -7; }
            MarshintineBees.settleRemoved(List.of());
            check(h.inside.size() == MarshintineBees.MAX_BEES && MarshintineBees.STATE.isEmpty(), "a hive never holds more than its three bees");
            Path dir = Files.createTempDirectory("bees");
            MarshintineBees.open(dir);
            MarshintineBees.Hive far = new MarshintineBees.Hive(2, -40, 120, 33, false); MarshintineBees.HIVES.put(far.key(), far);
            MarshintineGameApp.MobEntity out = new MarshintineGameApp.MobEntity(MarshintineBees.BEE, -39, 121, 33);
            MarshintineBees.Bee ob = MarshintineBees.state(out); ob.hasHome = true; ob.hd = 2; ob.hx = -40; ob.hy = 120; ob.hz = 33;
            MarshintineBees.save();
            MarshintineBees.open(dir);
            MarshintineBees.Hive back = MarshintineBees.hive(2, -40, 120, 33);
            check(back != null && back.inside.size() == 1 && !Files.exists(dir.resolve("bees.txt.tmp")), "a bee out flying from a hive in another world is saved with its hive (bees.txt, atomic)");
            MarshintineBees.open(null);
        } finally { MarshintineBees.HIVES.clear(); MarshintineBees.HIVES.putAll(keepH); MarshintineBees.STATE.clear(); }
        String bees = src("MarshintineBees.java"), game = src("MarshintineGameApp.java");
        check(bees.contains("settleRemoved(g.mobs);") && !bees.contains("STATE.keySet().removeIf(m -> !g.mobs.contains(m))"), "the bee tick sends home the bees the game removed, instead of forgetting them");
        int dm = game.indexOf("void damageMob(MobEntity m, float dmg, boolean byPlayer)"), rm = game.indexOf("mobs.remove(m);", dm), kl = game.indexOf("MarshintineBees.killed(m);", dm);
        check(dm > 0 && rm > dm && kl > rm && kl - rm < 120, "a bee killed in damageMob is marked killed, so it is not sent back to its hive");
        check(bees.contains("boolean silk = byHand(g, x, y, z) && g.heldEnch(MarshintineEnchants.SILK_TOUCH) > 0;"), "a blast never keeps a colony in the item because of the Silk Touch tool in the player's hand");
        check(bees.contains("Hive h = HIVES.get(key(b.hd, b.hx, b.hy, b.hz));") && bees.contains("b.hd == h.dim && b.hx == h.x"), "a bee's home is looked up in the world its hive is in");
    }

    /** Maintenance 2026-12-28: v0.1.174 .rbiregionxli saves never write over a region they could not read; layout moves keep every .old. */
    static InfiniteChunkWorld.Chunk chunkWith(int cx, int cz, int id) {
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
        int s = InfiniteChunkWorld.sectionOf(64); c.sections[s] = new byte[4096]; Arrays.fill(c.sections[s], (byte) id);
        return c;
    }
    static void regionSaveAudit() throws Exception {
        Path dir = Files.createTempDirectory("xlisave");
        Path rf = dir.resolve("r.0.0" + MarshintineRegionXli.EXT);
        MarshintineRegionXli.save(rf, List.of(MarshintineRegionXli.snapshotOf(chunkWith(1, 1, 3)), MarshintineRegionXli.snapshotOf(chunkWith(2, 1, 4))));
        byte[] good = Files.readAllBytes(rf);
        // a region written by a newer version: refused, left byte for byte
        byte[] newer = good.clone(); newer[11] = 2; Files.write(rf, newer);
        boolean refused = false;
        try { MarshintineRegionXli.save(rf, List.of(MarshintineRegionXli.snapshotOf(chunkWith(3, 1, 5)))); } catch (MarshintineRegionXli.NewerRegionException e) { refused = true; }
        check(refused && Arrays.equals(newer, Files.readAllBytes(rf)), "a region saved by a newer version is never written over (its other chunks used to be wiped)");
        // a region that can't be read right now (here: a folder in its place): the save throws, nothing is touched
        Path locked = dir.resolve("r.5.5" + MarshintineRegionXli.EXT); Files.createDirectories(locked);
        boolean threw = false;
        try { MarshintineRegionXli.save(locked, List.of(MarshintineRegionXli.snapshotOf(chunkWith(160, 160, 5)))); } catch (java.io.IOException e) { threw = true; }
        check(threw && Files.isDirectory(locked), "a region that can't be read is skipped this save, not replaced by the changed chunks alone");
        // a damaged region: kept beside it as .damaged before the save replaces it
        byte[] bad = good.clone(); bad[bad.length - 1] ^= 0x5A; Files.write(rf, bad);
        boolean wrote = MarshintineRegionXli.save(rf, List.of(MarshintineRegionXli.snapshotOf(chunkWith(3, 1, 5))));
        Path aside = dir.resolve(rf.getFileName() + ".damaged");
        check(wrote && Files.exists(aside) && Arrays.equals(bad, Files.readAllBytes(aside)) && MarshintineRegionXli.readIndex(rf) != null,
                "a damaged region is kept as .damaged (byte for byte) before the save writes a new one");
        Files.write(rf, bad);
        MarshintineRegionXli.save(rf, List.of(MarshintineRegionXli.snapshotOf(chunkWith(3, 1, 6))));
        check(Files.exists(dir.resolve(rf.getFileName() + ".damaged2")) && Arrays.equals(bad, Files.readAllBytes(aside)), "a second damaged copy never replaces the first (.damaged2)");
        // the normal path is unchanged: chunks not given are kept
        Path rg = dir.resolve("r.1.0" + MarshintineRegionXli.EXT);
        MarshintineRegionXli.save(rg, List.of(MarshintineRegionXli.snapshotOf(chunkWith(33, 1, 3)), MarshintineRegionXli.snapshotOf(chunkWith(34, 1, 4))));
        MarshintineRegionXli.save(rg, List.of(MarshintineRegionXli.snapshotOf(chunkWith(34, 1, 7))));
        check(MarshintineRegionXli.readIndex(rg).size() == 2 && !Files.exists(dir.resolve(rg.getFileName() + ".damaged")), "a readable region keeps the chunks a save doesn't give, and nothing is set aside");
        // one bad region never stops the others in a save
        String rs = src("MarshintineRegionStorage.java");
        int at = rs.indexOf("MarshintineRegionXli.save(MarshintineRealmLayout.regions(root)");
        check(at > 0 && rs.substring(Math.max(0, at - 12), at).contains("try {") && rs.substring(at, at + 400).contains("catch (Exception one)"), "saveFullRealmSnapshot saves each region in its own try");
        check(src("MarshintineRegionXli.java").contains("Map<Integer, Entry> have = existing(path);"), "MarshintineRegionXli.save reads the old region through existing(), not readIndex()");
        // the layout move keeps both files, and never an earlier .old
        Path from = dir.resolve("from.txt"), to = dir.resolve("moved").resolve("world.dat");
        Files.createDirectories(to.getParent()); Files.writeString(to, "now"); Files.writeString(to.resolveSibling("world.dat.old"), "first"); Files.writeString(from, "second");
        MarshintineRealmLayout.moveIfThere(from, to);
        check(Files.readString(to).equals("now") && Files.readString(to.resolveSibling("world.dat.old")).equals("first") && Files.readString(to.resolveSibling("world.dat.old2")).equals("second"),
                "the v0.1.174 layout move keeps the file there, an earlier .old, and the moved one (.old2)");
    }

    static void ciJdkFallback() throws Exception {
        for (String f : new String[]{".github/workflows/release.yml", ".github/workflows/ci.yml"}) {
            String wf = Files.readString(ROOT.resolve(f), StandardCharsets.UTF_8);
            int setups = 0, from = 0; while ((from = wf.indexOf("distribution: temurin", from) + 1) > 0) setups++;
            int fallbacks = 0; from = 0; while ((from = wf.indexOf("if: steps.jdk.outcome == 'failure'", from) + 1) > 0) fallbacks++;
            int soft = 0; from = 0; while ((from = wf.indexOf("id: jdk\n        continue-on-error: true", from) + 1) > 0) soft++;
            check(setups > 0 && setups == fallbacks && setups == soft && wf.contains("distribution: zulu"),
                    f + ": every Temurin JDK step may fail and is followed by a Zulu fallback (" + setups + "/" + soft + "/" + fallbacks + ")");
        }
    }

    static void joining() throws Exception {
        G hg = new G(); MarshintineCoop host = new MarshintineCoop(hg, V018Test.sess("Keeper"), null); host.openToLan = true; host.maxGuests = 1;
        host.host(0); AtomicBoolean run = new AtomicBoolean(true);
        Thread tick = new Thread(() -> { while (run.get()) { host.hostTick(0, 80, 0, 0, 0, true); Thread.onSpinWait(); } }, "maint-tick"); tick.setDaemon(true);
        List<MarshintineCoop> all = new ArrayList<>(); ExecutorService ex = Executors.newFixedThreadPool(4);
        try {
            hg.slow = 60; tick.start();
            MarshintineSession ailsa = V018Test.sess("Ailsa"); String bad = null;
            for (int i = 0; i < 8 && bad == null; i++) {   // each of these is also a rejoin while the old link is still open, on a realm with one place
                MarshintineCoop c = new MarshintineCoop(new G(), ailsa, null); all.add(c); bad = c.join("127.0.0.1", host.port(), "0123456789");
            }
            check(bad == null, "a player joins, and rejoins into their own place on a full realm, while the host is ticking" + (bad == null ? "" : ": " + bad));
            Thread.sleep(300);
            check(host.players.size() == 1 && hg.lines.stream().noneMatch(l -> l.contains("left the realm")), "a replaced link does not announce that the player left");
            MarshintineCoop late = new MarshintineCoop(new G(), V018Test.sess("Brodie"), null); all.add(late);
            String full = late.join("127.0.0.1", host.port(), "0123456789");
            check(full != null && full.contains("full"), "someone else is still told the realm is full: " + full);
            host.maxGuests = 3; List<Future<String>> f = new ArrayList<>();
            for (String nm : List.of("Catriona", "Dougal", "Eilidh", "Fergus")) f.add(ex.submit(() -> { MarshintineCoop c = new MarshintineCoop(new G(), V018Test.sess(nm), null); synchronized (all) { all.add(c); } return String.valueOf(c.join("127.0.0.1", host.port(), "0123456789")); }));
            int in = 0; List<String> said = new ArrayList<>(); for (Future<String> x : f) { String r = x.get(30, TimeUnit.SECONDS); said.add(r); if (r.equals("null")) in++; }
            check(in == 2 && host.players.size() == 3, "four at the door for two places: two get in " + said);
            hg.lines.clear(); host.command("/kick Ailsa", new double[3]);
            for (int i = 0; i < 100 && hg.lines.stream().noneMatch(l -> l.equals("Ailsa left the realm")); i++) Thread.sleep(20);
            check(hg.lines.contains("Ailsa left the realm") && host.players.size() == 2, "a kicked player is announced as gone (their avatar goes too)");
        } finally { run.set(false); tick.join(2000); ex.shutdownNow(); host.stopHosting(); }
    }

    static void scrolling() throws Exception {
        MarshintineControls.listSteps(-1); MarshintineControls.listSteps(1);
        check(MarshintineControls.listSteps(1) == 1 && MarshintineControls.listSteps(-1) == -1 && MarshintineControls.listSteps(3) == 3, "a mouse notch is one row");
        int rows = 0; for (int i = 0; i < 40; i++) rows += MarshintineControls.listSteps(-0.125);
        check(rows == -5, "forty small touchpad steps are five rows, not forty: " + rows);
        check(MarshintineControls.listSteps(0) == 0 && MarshintineControls.listSteps(Double.NaN) == 0 && Math.abs(MarshintineControls.listSteps(1e9)) <= 64, "odd scroll values are harmless");
        MarshintineControls.listSteps(-1);
        MarshintineCatalogScreen c = new MarshintineCatalogScreen(); c.open();
        c.scroll(-1); int one = c.scrollRows; for (int i = 0; i < 500; i++) c.scroll(-1); int end = c.scrollRows; c.scroll(1);
        check(one == 1 && end == c.maxScroll() && c.scrollRows == end - 1, "the catalog scrolls a row at a time and stops at its end");
        BetaMenuSystem m = menu(); m.screen = BetaMenuSystem.Screen.CHEST_UI; m.activeChestKey = "1,2,3"; m.invIds[9] = 2; m.invCounts[9] = 20;
        int W = 1280, H = 720; double sx = W / 2 - 190 + 14 + 5, sy = H / 2 - 145 + 148 + 5;
        MarshintineControls.listSteps(1);
        for (int i = 0; i < 16; i++) m.handleScroll(sx, sy, W, H, 0.125);
        check(m.cursorCount == 2 && m.invCounts[9] == 18, "scrolling over a slot on a touchpad takes items one by one: " + m.cursorCount);
        check(JeiItemBrowser.rowShown(126, 100) && JeiItemBrowser.rowShown(334, 100) && !JeiItemBrowser.rowShown(338, 100) && src("JeiItemBrowser.java").split("rowShown\\(cy, py0\\)", -1).length == 3,
                "recipe book: the rows you see are the rows you can click");
    }

    static void smallWindows() throws Exception {
        check(MarshintineHiDpi.fit(1f, 1280, 720) == 1f && MarshintineHiDpi.fit(1.5f, 1280, 720) == 1.5f && MarshintineHiDpi.fit(2f, 1920, 1080) == 2f, "a scale that fits is left alone");
        check(MarshintineHiDpi.fit(2f, 1280, 720) == 1.5f, "200% on the default window becomes the largest that fits (150%)");
        boolean ok = true;
        for (float s : GameOptions.UI_SCALES) for (int[] win : new int[][]{{800, 480}, {1024, 600}, {1280, 720}, {1366, 768}, {1920, 1080}, {3840, 2160}, {720, 1280}, {640, 480}}) {
            float f = MarshintineHiDpi.fit(s, win[0], win[1]); int w = MarshintineHiDpi.uiSize(win[0], f), h = MarshintineHiDpi.uiSize(win[1], f);
            ok &= f <= s && w >= MarshintineHiDpi.MIN_UI_W && h >= MarshintineHiDpi.MIN_UI_H;
        }
        check(ok, "every UI scale leaves room for the biggest screens in every usual window");
        int H = MarshintineHiDpi.MIN_UI_H, y0 = H / 2 - 230;
        check(y0 >= 0 && y0 + 470 <= H, "the Void Terminal fits the smallest UI");
        check(MarshintineHiDpi.fit(1f, 1, 1) == 1f && MarshintineHiDpi.fit(1f, 200, 100) == 0.5f && MarshintineHiDpi.fit(0.5f, 100, 50) == 0.5f, "a tiny or minimised window never makes the UI vanish");
    }

    /** Maintenance 2027-01-02: machines and swinging lanterns the mesher finds, listed once per place whatever band they were meshed in. */
    static void bandsAudit() throws Exception {
        MarshintineItemRegistry.get(1);
        MarshintineIndustry.FOUND.clear(); MarshintineIndustry.BANDS.clear();
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            InfiniteChunkWorld.Chunk ch = new InfiniteChunkWorld.Chunk(dx, dz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y <= 60; y++) ch.set(x, y, z, (byte) 3);
            w.chunks.put(InfiniteChunkWorld.key(dx, dz), ch);
        }
        w.setBlockId(5, 61, 5, MarshintineIndustry.MILLSTONE);
        InfiniteChunkWorld.Chunk c0 = w.chunks.get(InfiniteChunkWorld.key(0, 0));
        MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c0, 1L, 8, 64, 8, 0, 0.5f), 1);
        check(MarshintineIndustry.places().size() == 1, "a meshed millstone is found once");
        int base1 = MarshintineMeshBuilder.captureSnapshot(w, c0, 1L, 8, 64, 8, 0, 0.5f).yBase;
        w.chunks.get(InfiniteChunkWorld.key(1, 0)).set(3, -40, 3, (byte) 3);   // a neighbour reaches lower: the column's band starts lower
        int base2 = MarshintineMeshBuilder.captureSnapshot(w, c0, 1L, 8, 64, 8, 0, 0.5f).yBase;
        MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c0, 1L, 8, 64, 8, 0, 0.5f), 1);
        int raw = 0; for (int[] f : MarshintineIndustry.FOUND.values()) raw += f.length / 5;
        check(base1 != base2 && raw == 1 && MarshintineIndustry.FOUND.size() == 1 && MarshintineIndustry.places().size() == 1,
                "meshed again under a lower band, it is still listed once (it was listed twice: ticked at twice the speed and drawn twice) " + base1 + "/" + base2 + " raw " + raw);
        w.setBlockId(5, 61, 5, 0); w.setBlock(5, 61, 5, (byte) 0);
        MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c0, 1L, 8, 64, 8, 0, 0.5f), 1);
        check(MarshintineIndustry.FOUND.isEmpty() && MarshintineIndustry.places().isEmpty() && MarshintineIndustry.BANDS.isEmpty(), "broken and meshed again, nothing is left behind to draw (a ghost millstone stayed)");
        MarshintineIndustry.FOUND.put(1L, new int[]{1, 2, 3, MarshintineIndustry.MILLSTONE, 0}); MarshintineIndustry.FOUND.put(2L, new int[]{1, 2, 3, MarshintineIndustry.MILLSTONE, 0, 4, 5, 6, MarshintineIndustry.SAW, 0});
        check(MarshintineIndustry.places().size() == 2, "places() gives each place once even when two keys hold it");
        MarshintineIndustry.FOUND.clear();
        // the swinging lanterns share the same keeping
        MarshintineSwingLanterns.FOUND.clear(); MarshintineSwingLanterns.BANDS.clear();
        MarshintineSwingLanterns.begin(); MarshintineSwingLanterns.found(3, 70, 3, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING); MarshintineSwingLanterns.publish(0, 0, 0, 90);
        MarshintineSwingLanterns.begin(); MarshintineSwingLanterns.found(3, -7000, 3, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING); MarshintineSwingLanterns.publish(0, 0, -7008, 40);
        MarshintineSwingLanterns.begin(); MarshintineSwingLanterns.found(19, 70, 3, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING); MarshintineSwingLanterns.publish(16, 0, 0, 90);
        MarshintineSwingLanterns.begin(); MarshintineSwingLanterns.found(3, 70, 3, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING); MarshintineSwingLanterns.publish(0, 0, -48, 138);
        check(MarshintineSwingLanterns.count() == 3, "a lantern meshed in a taller band replaces its old band; the deep band and the next column stay (" + MarshintineSwingLanterns.count() + ")");
        MarshintineSwingLanterns.begin(); MarshintineSwingLanterns.publish(0, 0, 16, 64);
        check(MarshintineSwingLanterns.count() == 2, "a band meshed with no lantern clears the overlapping old band");
        MarshintineSwingLanterns.FOUND.clear(); MarshintineSwingLanterns.BANDS.clear();
        String mb = src("MarshintineMeshBuilder.java"), ind = src("MarshintineIndustry.java");
        check(mb.contains("MarshintineSwingLanterns.publish(s.baseWx, s.baseWz, s.yBase, s.yCount); MarshintineIndustry.publish(s.baseWx, s.baseWz, s.yBase, s.yCount);"), "the mesher passes each band's height");
        check(ind.contains("app.chunkWorld.getFlatIfLoaded(x, y, z) != id) continue;") && ind.contains("app.chunkWorld.getFlatIfLoaded(x, y, z) != DELVER) continue;"),
                "machines are drawn only where the block still is (after another realm or world opens at the same place)");
    }
}
