package xyz.etworks.marshintine;
import java.nio.file.*; import java.util.*; import java.io.*; import java.util.zip.*;
/** Region (.rbiregionsxla v2), player.dat/world.dat and legacy-lockout checks. Run with a temporary working directory. */
public class XlaTest {
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) System.exit(1); }
    public static void main(String[] a) throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        List<MarshintineRegionStorage.ChunkSnapshot> snaps = new ArrayList<>();
        int[] marks = {InfiniteChunkWorld.BASE_MIN_Y, -1, 0, 300, 911};   // v0.1.18: the legacy .rbiregionsxla covers the old Y -100..911
        for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) {
            InfiniteChunkWorld.Chunk c = w.getOrCreateChunk(cx, cz);
            for (int y : marks) c.set(3, y, 4, (byte) 7);
            c.set(5, 0, 5, (byte) 161);                                     // an id above 127 (ripe barley)
            snaps.add(new MarshintineRegionStorage.ChunkSnapshot(cx, cz, MarshintineRegionStorage.copyChunkBlocks(c)));
        }
        Path dir = Files.createTempDirectory("xla");
        Map<String, List<MarshintineRegionStorage.ChunkSnapshot>> byRegion = new HashMap<>();
        for (var s : snaps) byRegion.computeIfAbsent("r." + Math.floorDiv(s.cx, 32) + "." + Math.floorDiv(s.cz, 32), k -> new ArrayList<>()).add(s);
        long xlaBytes = 0;
        for (var e : byRegion.entrySet()) { Path p = dir.resolve(e.getKey() + ".rbiregionsxla"); MarshintineRegionStorage.writeXlaRegion(p, e.getValue()); xlaBytes += Files.size(p); }
        check(byRegion.size() == 4, "negative and positive chunk coordinates split into 4 region files");
        int stored = 0; for (var s : snaps) for (byte[] sec : s.sections) if (sec != null) stored++;
        System.out.printf("  16 chunks: %d of %d sections stored, %d bytes on disk%n", stored, 16 * InfiniteChunkWorld.SECTIONS, xlaBytes);
        check(stored < 16 * InfiniteChunkWorld.SECTIONS / 2, "empty sky sections are not stored");
        // round trip into a fresh world
        InfiniteChunkWorld w2 = new InfiniteChunkWorld(); w2.init(null);
        int total = 0; for (var e : byRegion.keySet()) total += MarshintineRegionStorage.readXlaRegion(dir.resolve(e + ".rbiregionsxla"), w2);
        check(total == 16, "all 16 chunks load back");
        boolean same = true;
        for (var s : snaps) { InfiniteChunkWorld.Chunk c = w2.chunks.get(InfiniteChunkWorld.key(s.cx, s.cz)); for (int i = 0; i < InfiniteChunkWorld.SECTIONS; i++) if (!Arrays.equals(c.sections[i], s.sections[i])) same = false; }
        check(same, "every section round-trips exactly");
        InfiniteChunkWorld.Chunk back = w2.chunks.get(InfiniteChunkWorld.key(-2, -2));
        boolean marksOk = true; for (int y : marks) marksOk &= back.get(3, y, 4) == 7;
        check(marksOk, "blocks at Y -100, -1, 0, 300 and 911 survive save and load");
        check((back.get(5, 0, 5) & 0xFF) == 161, "block ids above 127 survive save and load (161)");
        // corruption
        Path p0 = dir.resolve(byRegion.keySet().iterator().next() + ".rbiregionsxla");
        byte[] raw; try (InputStream in = new GZIPInputStream(Files.newInputStream(p0))) { raw = in.readAllBytes(); }
        raw[raw.length / 2] ^= 0x55;
        Path bad = dir.resolve("r.9.9.rbiregionsxla");
        try (OutputStream o = new GZIPOutputStream(Files.newOutputStream(bad))) { o.write(raw); }
        check(MarshintineRegionStorage.readXlaRegion(bad, new InfiniteChunkWorld()) == -1, "a damaged region is detected by its checksum and skipped");
        check(!Files.exists(p0.resolveSibling(p0.getFileName() + ".tmp")), "no temporary file is left behind after a save");
        // a v1 (Alpha 0.1.1, Y 0..127) region is refused, not converted
        Path v1 = dir.resolve("r.7.7.rbiregionsxla");
        ByteArrayOutputStream body = new ByteArrayOutputStream(); DataOutputStream d = new DataOutputStream(body);
        d.writeInt(0x52424958); d.writeInt(1); d.writeInt(16); d.writeInt(128); d.writeInt(16); d.writeInt(0);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32(); crc.update(body.toByteArray());
        try (DataOutputStream o = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(v1)))) { o.write(body.toByteArray()); o.writeLong(crc.getValue()); }
        check(MarshintineRegionStorage.readXlaRegion(v1, new InfiniteChunkWorld()) == -1, "an Alpha 0.1.1 (v1) region file is refused");

        // player.dat / world.dat per world
        Path worldA = MarshintineRealmStorage.getRealmFolder("Glen A", 1L), worldB = MarshintineRealmStorage.getRealmFolder("Glen B", 2L);
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.x = 10.5; p.y = -42.0; p.z = -7.5; p.yaw = 90f; p.pitch = -10f; p.health = 14; p.hunger = 17;
        p.invIds[0] = 143; p.invCounts[0] = 5; p.invIds[8] = 161; p.invCounts[8] = 64; p.backpackIds[3] = 156; p.backpackCounts[3] = 2;
        MarshintinePlayerData.writePlayer(worldA, p);
        MarshintinePlayerData.Player r = MarshintinePlayerData.readPlayer(worldA);
        check(r != null && r.x == 10.5 && r.y == -42.0 && r.health == 14 && r.hunger == 17, "player.dat restores position (also below Y 0), health and hunger");
        check(r.invIds[0] == 143 && r.invIds[8] == 161 && r.invCounts[8] == 64 && r.backpackIds[3] == 156, "inventory and backpack keep item ids above 127 (Paper 143, Ripe Barley 161, Sea Ice 156)");
        // v0.1.174 realm layout: a new realm keeps player.dat in its data/ folder, never loose beside the label
        check(Files.exists(MarshintineRealmLayout.data(worldA).resolve("player.dat")) && !Files.exists(worldA.resolve("player.dat"))
                && MarshintinePlayerData.readPlayer(worldB) == null, "player.dat lives in its own world's data folder; another world has none");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World();
        wd.spawnX = 1; wd.spawnY = 70; wd.spawnZ = 2; wd.worldTime = 0.3f; wd.chestIds.put("1,2,3", new int[27]); wd.chestIds.get("1,2,3")[4] = 165; wd.chestCounts.put("1,2,3", new int[27]);
        MarshintinePlayerData.writeWorld(worldA, wd);
        MarshintinePlayerData.World wr = MarshintinePlayerData.readWorld(worldA);
        check(wr != null && wr.chestIds.get("1,2,3")[4] == 165 && wr.spawnY == 70, "world.dat keeps chests (with id 165) and the spawn point");

        // legacy lockout: an old-format world folder is detected and never opened
        Path old = MarshintineRealmStorage.getRealmFolder("Old Glen", 3L);
        Files.write(old.resolve("level.rbinbt"), List.of("format=RBINBT_LEVEL_V2", "seed=3"));
        check(MarshintineRegionStorage.isLegacyRealm("Old Glen", 3L), "a v0.1.1 world (level format V2) is marked legacy");
        Path old2 = MarshintineRealmStorage.getRealmFolder("Older Glen", 4L);
        Files.createDirectories(old2.resolve("region")); Files.write(old2.resolve("region").resolve("r.0.0.rbiregion"), new byte[]{1});
        check(MarshintineRegionStorage.isLegacyRealm("Older Glen", 4L), "a v0.1.0 world (legacy region files, no level file) is marked legacy");
        MarshintineRegionStorage.ensureLevelFile("New Glen", 5L);
        check(!MarshintineRegionStorage.isLegacyRealm("New Glen", 5L) && !MarshintineRegionStorage.isLegacyRealm("Glen A", 1L), "new worlds are not legacy");
        check(Files.exists(old.resolve("level.rbinbt")) && Files.readAllLines(old.resolve("level.rbinbt")).get(0).equals("format=RBINBT_LEVEL_V2"), "legacy files are left untouched");
        System.out.println("ALL SAVE CHECKS PASSED");
    }
}
