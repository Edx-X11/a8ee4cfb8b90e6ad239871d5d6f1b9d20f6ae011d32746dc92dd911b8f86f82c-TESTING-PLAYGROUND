package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.*;

/** v0.1.174: .rbiregionxli regions and the new realm layout (worlds/, data/, players/, realm.rbinbt), with the one-time upgrade. */
public class V01174RealmLayoutTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    static InfiniteChunkWorld.Chunk sample(int cx, int cz, int salt) {
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
        int s = InfiniteChunkWorld.sectionOf(64), t = InfiniteChunkWorld.sectionOf(80);
        c.sections[s] = new byte[4096]; c.sections[t] = new byte[4096];
        c.meta = new byte[InfiniteChunkWorld.SECTIONS][]; c.meta[s] = new byte[4096];
        c.ext = new short[InfiniteChunkWorld.SECTIONS][]; c.ext[t] = new short[4096];
        for (int i = 0; i < 4096; i++) { c.sections[s][i] = (byte) (i < 256 ? 3 : 0); c.sections[t][i] = (byte) (i % 7 == 0 ? 26 : 0); }
        c.sections[s][300] = 25; c.meta[s][300] = 3;                  // Basalt (unstated 349)
        c.sections[s][301] = 25; c.meta[s][301] = 57;                 // Carved Pumpkin in its state 2
        c.sections[s][302] = 53; c.meta[s][302] = 5;                  // Timber Stairs in a plain state
        c.sections[s][303] = (byte) (10 + salt);                      // varies per sample
        c.sections[t][7] = 26; c.ext[t][7] = (short) 869;             // a flattened block (Copper Glass) on its carrier
        return c;
    }

    static boolean same(InfiniteChunkWorld.Chunk a, InfiniteChunkWorld.Chunk b) {
        if (a.cx != b.cx || a.cz != b.cz) return false;
        for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
            if (!Arrays.equals(a.sections[s], b.sections[s])) return false;
            byte[] ma = a.meta == null ? null : a.meta[s], mb = b.meta == null ? null : b.meta[s];
            if (ma != null && !allZero(ma) || mb != null && !allZero(mb)) { if (ma == null || mb == null || !Arrays.equals(ma, mb)) return false; }
            short[] ea = a.ext == null ? null : a.ext[s], eb = b.ext == null ? null : b.ext[s];
            if (ea != null || eb != null) { if (ea == null || eb == null || !Arrays.equals(ea, eb)) return false; }
        }
        return true;
    }
    static boolean allZero(byte[] a) { for (byte x : a) if (x != 0) return false; return true; }

    /** The ids in the first section palette of an encoded chunk. */
    static int[] firstPalette(byte[] blob) throws Exception {
        Inflater inf = new Inflater(true); inf.setInput(blob);
        byte[] out = new byte[1 << 20]; int n = inf.inflate(out); inf.end();
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(out, 0, n));
        in.readInt(); in.readInt(); in.readUnsignedShort(); in.readInt();
        int size = in.readUnsignedShort(); int[] p = new int[size];
        for (int i = 0; i < size; i++) p[i] = in.readInt();
        return p;
    }

    static List<String> tree(Path root) throws IOException {
        List<String> l = new ArrayList<>();
        try (Stream<Path> s = Files.walk(root)) { for (Path p : s.toList()) if (Files.isRegularFile(p)) l.add(root.relativize(p).toString().replace('\\', '/')); }
        Collections.sort(l);
        return l;
    }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("layout174");

        // ---------------- XLI: chunks ----------------
        InfiniteChunkWorld.Chunk c0 = sample(3, -2, 0);
        byte[] blob = MarshintineRegionXli.encode(MarshintineRegionXli.snapshotOf(c0));
        InfiniteChunkWorld.Chunk back = MarshintineRegionXli.decode(blob);
        check("a chunk reads back exactly (legacy, states, flattened, unstated)", same(c0, back));
        int[] pal = firstPalette(blob);
        Set<Integer> ps = new HashSet<>(); for (int p : pal) ps.add(p);
        check("the palette holds blocks by their own ids (Basalt 349, Carved Pumpkin 454), not their host", ps.contains(349) && ps.contains(454) && ps.contains(53) && !ps.contains(25));
        check("an unstated block's state is saved as its own (the pumpkin's 2), and reads back as the host's 57", back.meta[InfiniteChunkWorld.sectionOf(64)][301] == 57 && back.sections[InfiniteChunkWorld.sectionOf(64)][301] == 25);
        check("slots", MarshintineRegionXli.slotOf(0, 0) == 0 && MarshintineRegionXli.slotOf(31, 31) == 1023 && MarshintineRegionXli.slotOf(-1, -1) == 1023 && MarshintineRegionXli.slotOf(33, 1) == 33);

        // ---------------- XLI: files ----------------
        Path rf = tmp.resolve("r.0.0" + MarshintineRegionXli.EXT);
        List<MarshintineRegionStorage.ChunkSnapshot> two = List.of(MarshintineRegionXli.snapshotOf(sample(1, 1, 0)), MarshintineRegionXli.snapshotOf(sample(2, 1, 1)));
        int w0 = MarshintineRegionXli.written, u0 = MarshintineRegionXli.unchanged;
        check("a new region is written", MarshintineRegionXli.save(rf, two) && MarshintineRegionXli.written == w0 + 1);
        long mod = Files.getLastModifiedTime(rf).toMillis(); byte[] before = Files.readAllBytes(rf);
        Thread.sleep(20);
        check("saving the same chunks again writes nothing", !MarshintineRegionXli.save(rf, two) && MarshintineRegionXli.unchanged == u0 + 1 && Arrays.equals(before, Files.readAllBytes(rf)));
        Map<Integer, MarshintineRegionXli.Entry> i1 = MarshintineRegionXli.readIndex(rf);
        InfiniteChunkWorld.Chunk changed = sample(2, 1, 5);
        check("a changed chunk rewrites the region", MarshintineRegionXli.save(rf, List.of(MarshintineRegionXli.snapshotOf(changed))));
        Map<Integer, MarshintineRegionXli.Entry> i2 = MarshintineRegionXli.readIndex(rf);
        int sa = MarshintineRegionXli.slotOf(1, 1), sb = MarshintineRegionXli.slotOf(2, 1);
        check("the chunk not given is kept byte for byte, the given one replaced", i2.size() == 2 && Arrays.equals(i1.get(sa).blob(), i2.get(sa).blob()) && !Arrays.equals(i1.get(sb).blob(), i2.get(sb).blob()) && i1.get(sa).savedAt() == i2.get(sa).savedAt());
        List<InfiniteChunkWorld.Chunk> got = MarshintineRegionXli.parse(rf);
        InfiniteChunkWorld.Chunk g2 = got.stream().filter(c -> c.cx == 2).findFirst().orElse(null);
        check("and it reads back as the new chunk", got.size() == 2 && g2 != null && same(g2, changed));
        // damage one chunk's bytes: the other still loads
        byte[] bytes = Files.readAllBytes(rf);
        int headLen = 8 + 16 + 2 * 22;
        int offB = i2.get(sb).blob().length;   // payload order is by slot: sa first, then sb
        bytes[headLen + i2.get(sa).blob().length + offB / 2] ^= 0x5A;
        Path bad = tmp.resolve("r.1.0" + MarshintineRegionXli.EXT); Files.write(bad, bytes);
        int dmg = MarshintineRegionXli.damagedChunks;
        List<InfiniteChunkWorld.Chunk> survived = MarshintineRegionXli.parse(bad);
        check("a damaged chunk is skipped and counted; the rest of the region loads", survived != null && survived.size() == 1 && survived.get(0).cx == 1 && MarshintineRegionXli.damagedChunks == dmg + 1);
        bytes = Files.readAllBytes(rf); bytes[20] ^= 0x01; Path badIdx = tmp.resolve("r.2.0" + MarshintineRegionXli.EXT); Files.write(badIdx, bytes);
        check("a damaged index is refused as a whole", MarshintineRegionXli.parse(badIdx) == null && MarshintineRegionXli.parse(tmp.resolve("missing.rbiregionxli")) == null);

        // ---------------- the layout ----------------
        Path saveRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms");
        try {
            Path root = MarshintineRealmStorage.getRealmFolder("Old Glen", 0xABCL);
            check("names", MarshintineRealmLayout.worldName(null).equals("highlands") && MarshintineRealmLayout.worldName(MarshintineSky.DIR).equals("sky") && MarshintineRealmLayout.worldName(MarshintineOldKeeps.DIR).equals("hollow")
                    && MarshintineRealmLayout.worldName(MarshintineMistyVeil.DIR).equals("misty_veil") && MarshintineRealmLayout.worldName(MarshintineNexusHub.DIR).equals("nexus"));
            check("an empty (new) realm needs no upgrade", !MarshintineRealmLayout.needsUpgrade(root));
            // an old-layout realm, as v0.1.173 left it
            Files.writeString(root.resolve("level.rbinbt"), MarshintineRegionStorage.LEVEL_FORMAT_LINE + "\nsaveFormat=3\nrealmName=Old Glen\nseed=2748\n");
            Files.createDirectories(root.resolve("region"));
            InfiniteChunkWorld.Chunk hc = sample(0, 0, 2), hc2 = sample(5, 7, 3), sc = sample(-1, 4, 4);
            MarshintineRegionXlav.write(root.resolve("region").resolve("r.0.0" + MarshintineRegionXlav.EXT), List.of(MarshintineRegionXli.snapshotOf(hc), MarshintineRegionXli.snapshotOf(hc2)));
            Files.writeString(root.resolve("region").resolve("r.9.9" + MarshintineRegionXlav.EXT), "not a region");
            Path skyReg = root.resolve("dimensions").resolve(MarshintineSky.DIR).resolve("region");
            Files.createDirectories(skyReg);
            MarshintineRegionXlav.write(skyReg.resolve("r.-1.0" + MarshintineRegionXlav.EXT), List.of(MarshintineRegionXli.snapshotOf(sc)));
            Files.createDirectories(root.resolve("dimensions").resolve(MarshintineSky.DIR).resolve("playerdata"));
            Files.createDirectories(root.resolve("dimensions").resolve(MarshintineSky.DIR).resolve("entities"));
            Files.writeString(root.resolve("dimensions").resolve(MarshintineSky.DIR).resolve("entities").resolve("entities.rbinbt"), "format=RBINBT_ENTITIES_V1\n");
            Files.write(root.resolve("world.dat"), new byte[]{1, 2, 3});
            Files.writeString(root.resolve("realm.dat"), "name=Old Glen\n");
            Files.writeString(root.resolve("bees.txt"), "hives\n");
            Files.writeString(root.resolve("nexus.txt"), "# The Nexus\n");
            Files.writeString(root.resolve("scripts_state.properties"), "quest.x=1\n");
            Files.write(root.resolve("id_palette.dat"), new byte[]{9});
            Files.createDirectories(root.resolve("books")); Files.writeString(root.resolve("books").resolve("book_1.dat"), "b");
            Files.createDirectories(root.resolve("masonry")); Files.writeString(root.resolve("masonry").resolve("templates.txt"), "t");
            Files.createDirectories(root.resolve("compendium")); Files.writeString(root.resolve("compendium").resolve("u1.txt"), "done x\n");
            Files.createDirectories(root.resolve("players")); Files.write(root.resolve("players").resolve("u1.dat"), new byte[]{7});
            Files.createDirectories(root.resolve("data")); Files.writeString(root.resolve("data").resolve("world_structures.rbinbt"), "format=RBINBT_DATA_V2\n");
            Files.createDirectories(root.resolve("entities")); Files.writeString(root.resolve("entities").resolve("entities.rbinbt"), "format=RBINBT_ENTITIES_V1\n");
            Files.createDirectories(root.resolve("stats")); Files.writeString(root.resolve("stats").resolve("advancements.rbinbt"), "format=RBINBT_STATS_V1\n");
            Files.writeString(root.resolve(MarshintineGameRules.FILE), "game.rules({ keepInventory: true })\n");
            Files.writeString(root.resolve(MarshintineBlockPalette.FILE), "format 1\n");
            Files.createDirectories(root.resolve("datapacks").resolve("pack1")); Files.writeString(root.resolve("datapacks").resolve("pack1").resolve("pack.rbijson"), "{}");
            List<String> oldTree = tree(root);

            check("an old realm needs the upgrade; it is not a legacy (locked) realm", MarshintineRealmLayout.needsUpgrade(root) && !MarshintineRegionStorage.isLegacyRealm("Old Glen", 0xABCL));
            check("before the upgrade, files are still found where they are", MarshintinePlayerData.worldFile(root).equals(root.resolve("world.dat")) && MarshintineRealmLayout.dataDir(root).equals(root));
            String note = MarshintineRegionStorage.ensureLevelFile("Old Glen", 0xABCL);
            check("opening it moves it, and says so (" + note + ")", note != null && note.startsWith("realm moved to the v0.1.174 layout") && note.contains("2 region(s) (3 chunks)"));
            Path bak;
            try (Stream<Path> s = Files.list(root.resolve("backups"))) { bak = s.filter(p -> p.getFileName().toString().startsWith("pre_layout_")).findFirst().orElse(null); }
            check("the whole old realm was copied to backups first, file for file", bak != null && tree(bak).equals(oldTree));
            List<String> now = tree(root);
            now.removeIf(p -> p.startsWith("backups/"));
            List<String> want = List.of(
                    "blocks.palette", "data/bees.txt", "data/books/book_1.dat", "data/id_palette.dat", "data/masonry/templates.txt", "data/nexus.txt", "data/realm.dat", "data/scripts_state.properties", "data/world.dat",
                    "datapacks/pack1/pack.rbijson", "gamerules.rbis", "players/compendium/u1.txt", "players/u1.dat", "realm.rbinbt",
                    "worlds/highlands/entities/entities.rbinbt", "worlds/highlands/regions/r.0.0.rbiregionxli", "worlds/highlands/stats/advancements.rbinbt", "worlds/highlands/structures/world_structures.rbinbt",
                    "worlds/sky/entities/entities.rbinbt", "worlds/sky/regions/r.-1.0.rbiregionxli");
            check("everything is in its new place, nothing else is left (" + now + ")", now.equals(want));
            List<String> label = Files.readAllLines(MarshintineRealmLayout.label(root));
            check("realm.rbinbt is the old label plus the layout", label.get(0).equals(MarshintineRegionStorage.LEVEL_FORMAT_LINE) && label.contains("layout=2") && label.contains("realmName=Old Glen") && !Files.exists(root.resolve("level.rbinbt")));
            List<InfiniteChunkWorld.Chunk> hl = MarshintineRegionXli.parse(MarshintineRealmLayout.regions(MarshintineRealmLayout.world(root, null)).resolve("r.0.0.rbiregionxli"));
            List<InfiniteChunkWorld.Chunk> sk = MarshintineRegionXli.parse(MarshintineRealmLayout.regions(MarshintineRealmLayout.world(root, MarshintineSky.DIR)).resolve("r.-1.0.rbiregionxli"));
            hl.sort(Comparator.comparingInt(c -> c.cx));
            check("the converted regions hold the same chunks", hl.size() == 2 && same(hl.get(0), hc) && same(hl.get(1), hc2) && sk.size() == 1 && same(sk.get(0), sc));
            check("the unreadable old region was kept in the backup, and reported", Files.exists(bak.resolve("region").resolve("r.9.9" + MarshintineRegionXlav.EXT)) && note.contains("r.9.9"));
            check("a moved realm needs nothing more; opening it again changes nothing", !MarshintineRealmLayout.needsUpgrade(root) && MarshintineRealmLayout.upgrade(root) == null && MarshintineRegionStorage.ensureLevelFile("Old Glen", 0xABCL) == null && !MarshintineRegionStorage.isLegacyRealm("Old Glen", 0xABCL));

            // ---------------- the game uses the new places ----------------
            check("realm state lives in data/", MarshintinePlayerData.worldFile(root).equals(root.resolve("data/world.dat")) && MarshintineVoidNet.file(root).equals(root.resolve("data/voidnet.dat"))
                    && MarshintineNexusHub.file(root).equals(root.resolve("data/nexus.txt")) && MarshintineAirships.file(root).equals(root.resolve("data/airships.dat")) && MarshintineIdPalette.file(root).equals(root.resolve("data/id_palette.dat"))
                    && MarshintineUndercityPower.file(root).equals(root.resolve("data/undercity.txt")) && MarshintineRealmLayout.dataDir(root).equals(root.resolve("data")));
            check("the Compendium lives with the players", MarshintineCompendium.file(root, new UUID(1, 2)).equals(root.resolve("players/compendium/" + new UUID(1, 2) + ".txt")));
            String saveDim = MarshintineRegionStorage.dimension;
            try {
                MarshintineRegionStorage.dimension = null;
                check("the Highlands are worlds/highlands", MarshintineRegionStorage.initWorldDirectories("Old Glen", 0xABCL).equals(root.resolve("worlds/highlands")));
                MarshintineRegionStorage.dimension = MarshintineOldKeeps.DIR;
                check("the Hollow is worlds/hollow, made with its folders", MarshintineRegionStorage.initWorldDirectories("Old Glen", 0xABCL).equals(root.resolve("worlds/hollow")) && Files.isDirectory(root.resolve("worlds/hollow/regions")) && Files.isDirectory(root.resolve("worlds/hollow/structures")));
                MarshintineRegionStorage.dimension = null;
                InfiniteChunkWorld w = new InfiniteChunkWorld();
                MarshintineRegionStorage.loadRegionsIntoWorld("Old Glen", 0xABCL, w);
                check("the game loads the converted Highlands", w.chunks.size() == 2 && same(w.chunks.get(InfiniteChunkWorld.key(5, 7)), hc2));
                InfiniteChunkWorld.Chunk edit = w.chunks.get(InfiniteChunkWorld.key(5, 7));
                edit.sections[InfiniteChunkWorld.sectionOf(64)][999] = 1;
                MarshintineRegionStorage.saveFullRealm("Old Glen", 0xABCL, w, 0, 70, 0, 0, 0, 20, 20, null, null);
                MarshintineSaveManager.flush();
                InfiniteChunkWorld w2 = new InfiniteChunkWorld();
                MarshintineRegionStorage.loadRegionsIntoWorld("Old Glen", 0xABCL, w2);
                check("a save writes .rbiregionxli into worlds/highlands/regions and loads back", w2.chunks.size() == 2 && w2.chunks.get(InfiniteChunkWorld.key(5, 7)).sections[InfiniteChunkWorld.sectionOf(64)][999] == 1);
                List<String> l2 = Files.readAllLines(MarshintineRealmLayout.label(root));
                check("the save keeps realm.rbinbt current and writes no old-layout files", l2.contains("layout=2") && l2.stream().anyMatch(x -> x.startsWith("lastPlayed=")) && !Files.exists(root.resolve("level.rbinbt")) && !Files.exists(root.resolve("region")) && !Files.exists(root.resolve("dimensions")));
                // a brand-new realm goes straight to the new layout
                Path fresh = MarshintineRealmStorage.getRealmFolder("New Glen", 7L);
                MarshintineRegionStorage.ensureLevelFile("New Glen", 7L);
                InfiniteChunkWorld w3 = new InfiniteChunkWorld(); w3.chunks.put(InfiniteChunkWorld.key(0, 0), sample(0, 0, 9)); w3.chunks.get(InfiniteChunkWorld.key(0, 0)).modified = true;
                MarshintineRegionStorage.saveFullRealm("New Glen", 7L, w3, 0, 70, 0, 0, 0, 20, 20, null, null);
                MarshintineRealmStorage.saveRealmState("New Glen", 7L, 0, 70, 0, 0, 0, 20, 20, 0);
                MarshintineSaveManager.flush();
                check("a new realm is made in the new layout", Files.exists(fresh.resolve("realm.rbinbt")) && Files.exists(fresh.resolve("worlds/highlands/regions/r.0.0.rbiregionxli")) && Files.exists(fresh.resolve("data/realm.dat")) && !Files.exists(fresh.resolve("realm.dat")) && !Files.exists(fresh.resolve("level.rbinbt")));
                // an old realm is never saved over before it is moved
                Path half = MarshintineRealmStorage.getRealmFolder("Half Glen", 8L);
                Files.writeString(half.resolve("level.rbinbt"), MarshintineRegionStorage.LEVEL_FORMAT_LINE + "\n");
                MarshintineRegionStorage.saveFullRealm("Half Glen", 8L, w3, 0, 70, 0, 0, 0, 20, 20, null, null);
                MarshintineSaveManager.flush();
                check("a realm not yet moved is not saved over in the new layout", !Files.exists(half.resolve("worlds")) && !Files.exists(half.resolve("realm.rbinbt")));
            } finally { MarshintineRegionStorage.dimension = saveDim; }
            // the block palette converts .rbiregionxli
            check("the block palette finds and rewrites .rbiregionxli regions", MarshintineBlockPalette.regions(root).stream().allMatch(p -> p.toString().endsWith(MarshintineRegionXli.EXT)) && MarshintineBlockPalette.regions(root).size() >= 2);
        } finally { MarshintineRealmStorage.REALMS_DIR = saveRealms; }

        String src = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"), StandardCharsets.UTF_8);
        String srv = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineDedicatedServer.java"), StandardCharsets.UTF_8);
        check("the game, a joining player and the server all move a realm before reading it", src.contains("String moved = MarshintineRegionStorage.ensureLevelFile(realm.name, realm.numericSeed);") && src.contains("MarshintineRegionStorage.ensureLevelFile(realmName, seed);   /* v0.1.174: the local copy")
                && srv.indexOf("String moved = MarshintineRegionStorage.ensureLevelFile(realmName, seed)") < srv.indexOf("saved = MarshintinePlayerData.readWorld(dir);") && srv.contains("equals(MarshintineRealmLayout.BACKUPS)) continue;") && src.contains("if (app.activeRealmName != null) MarshintineRegionStorage.ensureLevelFile(app.activeRealmName, app.activeRealmSeed);   /* v0.1.174: whatever opens a realm"));

        System.out.println("V01174RealmLayoutTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01174 TESTS PASSED");
        else System.exit(1);
    }
}
