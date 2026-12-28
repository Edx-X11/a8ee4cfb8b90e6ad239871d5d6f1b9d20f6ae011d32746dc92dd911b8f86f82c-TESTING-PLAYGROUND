package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.32: save files under damage: atomic writes, damaged level files repaired, corrupt data refused safely. */
public class V0132SaveAuditTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("saveaudit");
        Path oldRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms");
        try { level(tmp); atomic(tmp); corrupt(tmp); player(tmp); } finally { MarshintineRealmStorage.REALMS_DIR = oldRealms; }
        System.out.println(fails == 0 ? "ALL V0132 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void level(Path tmp) throws Exception {
        long seed = 4711L;
        MarshintineRegionStorage.ensureLevelFile("Glen Tilt", seed);
        Path root = MarshintineRealmStorage.getRealmFolder("Glen Tilt", seed), level = MarshintineRealmLayout.label(root);   /* v0.1.174 realm.rbinbt */
        check(!MarshintineRegionStorage.isLegacyRealm("Glen Tilt", seed), "a new realm is current");
        // the crash case: the level file is cut to nothing while the realm has modern regions
        Files.createDirectories(root.resolve("worlds/highlands/regions"));
        Files.write(root.resolve("worlds/highlands/regions").resolve("r.0.0" + MarshintineRegionXli.EXT), new byte[]{1, 2, 3});
        Files.write(level, new byte[0]);
        boolean legacy = MarshintineRegionStorage.isLegacyRealm("Glen Tilt", seed);
        String repaired = Files.readString(level, StandardCharsets.UTF_8);
        check(!legacy && repaired.contains(MarshintineRegionStorage.LEVEL_FORMAT_LINE) && repaired.contains("seed=4711"),
                "an emptied level file beside modern regions no longer locks the realm away as 'legacy'; it is rewritten");
        // a truly old realm is still recognised
        Path old = MarshintineRealmStorage.getRealmFolder("Old Glen", 99L);
        Files.createDirectories(old.resolve("region"));
        Files.write(old.resolve("region").resolve("r.0.0" + MarshintineRegionStorage.LEGACY_EXT), new byte[]{1});
        Files.writeString(old.resolve("level.rbinbt"), "format=SOMETHING_OLDER\n");
        check(MarshintineRegionStorage.isLegacyRealm("Old Glen", 99L), "a realm from before the current format is still told apart");
    }

    static void atomic(Path tmp) throws Exception {
        Path f = tmp.resolve("atomic").resolve("x.rbinbt");
        MarshintineRegionStorage.writeAtomic(f, List.of("a=1", "b=2"));
        MarshintineRegionStorage.writeAtomic(f, List.of("a=3"));
        check(Files.readAllLines(f).equals(List.of("a=3")) && !Files.exists(f.resolveSibling("x.rbinbt.tmp")), "writeAtomic replaces the whole file and leaves no temp file behind");
        String rs = src("MarshintineRegionStorage.java");
        int direct = 0; for (String l : rs.split("\n")) if (l.contains("Files.write(root.resolve(") || l.contains("Files.write(level,")) direct++;
        check(direct == 0 && (rs.contains("writeAtomic(root.resolve(\"level.rbinbt\")") || rs.contains("writeAtomic(MarshintineRealmLayout.label(realmRoot)")), "level, structure, entity and stats files are all written atomically");
        Path ships = tmp.resolve("ships").resolve("airships.dat");
        Files.createDirectories(ships.getParent());
        MarshintineAirships.save(ships, List.of(new MarshintineAirships.Ship(1, 2, 3, 45f, 1, 7)));
        List<MarshintineAirships.Ship> back = MarshintineAirships.load(ships);
        check(back.size() == 1 && back.get(0).kind == 1 && back.get(0).id == 7 && !Files.exists(ships.resolveSibling("airships.dat.tmp")), "airships save atomically and load back");
        Path fd = tmp.resolve("friends");
        MarshintineFriends fr = new MarshintineFriends(); fr.save(fd);
        check(Files.exists(fd.resolve("friends.rbis")) && !Files.exists(fd.resolve("friends.rbis.tmp")) && src("MarshintineFriends.java").contains("writeAtomic(dir.resolve(\"friends.rbis\")"), "the friends list saves atomically");
    }

    static void corrupt(Path tmp) throws Exception {
        Random r = new Random(5);
        byte[] junk = new byte[3000]; r.nextBytes(junk);
        Path v = tmp.resolve("voidnet.dat"), s = tmp.resolve("airships_bad.dat"), c = tmp.resolve("compendium.rbinbt"), g = tmp.resolve("r.1.1" + MarshintineRegionXlav.EXT);
        Files.write(v, junk); Files.write(s, junk); Files.write(c, junk); Files.write(g, junk);
        boolean ok = true;
        try {
            ok &= MarshintineVoidNet.load(v).drives.isEmpty();
            ok &= MarshintineAirships.load(s).isEmpty();
            ok &= MarshintineCompendium.load(c) != null;
            RbiContentLoader.LoadedProject lp = new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 1L);
            InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(lp);
            MarshintineRegionXlav.read(g, w);
        } catch (Throwable t) { ok = false; System.out.println("  threw: " + t); }
        check(ok, "random junk in the Void Network, airship, Compendium and region files is refused without a crash");
        // a valid header followed by a truncation
        byte[] good;
        Path ships = tmp.resolve("ships2.dat");
        MarshintineAirships.save(ships, List.of(new MarshintineAirships.Ship(1, 2, 3, 0f, 0, 1), new MarshintineAirships.Ship(4, 5, 6, 0f, 0, 2)));
        good = Files.readAllBytes(ships);
        Files.write(ships, Arrays.copyOf(good, good.length - 10));
        check(MarshintineAirships.load(ships).size() == 1, "a cut-off airship file keeps the ships it could read");
    }

    static void player(Path tmp) throws Exception {
        Path wd = tmp.resolve("pw"); Files.createDirectories(wd);
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.x = 1; p.y = 70; p.z = 2; p.health = 999; p.hunger = -5;
        p.invIds[0] = 3; p.invCounts[0] = -12;
        p.invIds[1] = 4; p.invCounts[1] = 32;
        p.invIds[2] = 5; p.invCounts[2] = 2_000_000;
        MarshintinePlayerData.writePlayer(wd, p);
        MarshintinePlayerData.Player q = MarshintinePlayerData.readPlayer(wd);
        check(q != null && q.invIds[0] == 0 && q.invCounts[0] == 0 && q.invIds[1] == 4 && q.invCounts[1] == 32 && q.invIds[2] == 0 && q.health == 40 && q.hunger == 0,
                "a loaded player never has a negative or runaway stack, or impossible health and hunger");
    }
}
