package xyz.etworks.marshintine;

/**
 * v0.1.69: how a new realm starts, and the Lava Bucket (asked for by Māddie).
 *
 * <ul>
 *   <li><b>Starter kit</b>: a wooden pickaxe and a wooden axe (it used to be two pickaxes), slate, planks, torches and
 *       apples.</li>
 *   <li><b>Bonus Chest</b> (CREATE NEW REALM > BONUS CHEST): a chest beside the spawn with a modest head start: logs,
 *       planks, sticks, a stone axe and pickaxe, food and torches.</li>
 *   <li><b>Structures</b> (CREATE NEW REALM > STRUCTURES): off makes a realm without villages, ruins, dungeons,
 *       mineshafts, sea temples, sky citadels, dwarven cities, cottages and the buried halls of the deep. The Old
 *       Keeps stay, as they hold the way to the Hollow. Saved with the realm, so it never changes for it.</li>
 *   <li><b>Skyblock</b>: a chest on the island with everything for a cobblestone generator and a start: a Lava Bucket,
 *       two Water Buckets, saplings, sugar reeds, berries, seeds, bone meal, a little dirt and food.</li>
 *   <li><b>Lava Bucket</b> (item 452): an empty bucket now scoops a lava source (it used to refuse: "the bucket would
 *       melt"), and pours one out again.</li>
 * </ul>
 */
public final class MarshintineWorldStart {
    private MarshintineWorldStart() {}

    public static final int LAVA_BUCKET = 452;

    /** Chosen on CREATE NEW REALM (and by MarshLauncher's flags). */
    public static boolean newRealmBonusChest = false, newRealmStructures = true;

    /** v0.1.168: where the Create Realm screen collects data packs before the realm exists (realms/.new_realm_datapacks). */
    public static java.nio.file.Path pendingPacks() { return MarshintineRealmStorage.REALMS_DIR.resolve(".new_realm_datapacks"); }

    /** v0.1.168: how many packs are waiting for the next new realm (the Create Realm screen's button counts them). */
    public static int pendingPackCount() {
        java.nio.file.Path d = pendingPacks();
        if (!java.nio.file.Files.isDirectory(d)) return 0;
        try (java.util.stream.Stream<java.nio.file.Path> s = java.nio.file.Files.list(d)) {
            return (int) s.filter(p -> { String n = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT); return !n.startsWith(".") && !n.equals("readme.txt") && !n.equals("disabled.txt"); }).count();
        } catch (java.io.IOException e) { return 0; }
    }

    /** v0.1.168: moves the waiting packs into a new realm's datapacks/ folder. */
    public static void takePendingPacks(java.nio.file.Path into) {
        java.nio.file.Path d = pendingPacks();
        MarshintineDataPacks.writeReadme(into);
        if (!java.nio.file.Files.isDirectory(d)) return;
        try (java.util.stream.Stream<java.nio.file.Path> s = java.nio.file.Files.list(d)) {
            for (java.nio.file.Path p : s.toList()) {
                String n = p.getFileName().toString();
                if (n.equalsIgnoreCase("README.txt")) continue;
                java.nio.file.Files.move(p, into.resolve(n), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (java.io.IOException e) { System.err.println("[PACKS] could not move the new realm's data packs: " + e.getMessage()); }
    }

    /** v0.1.168: opens a folder in the system's file manager (Explorer, Finder or the desktop's own). */
    public static boolean openFolder(java.nio.file.Path dir) {
        try {
            java.nio.file.Files.createDirectories(dir);
            String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
            String[] cmd = os.contains("win") ? new String[]{"explorer.exe", dir.toAbsolutePath().toString()} : os.contains("mac") ? new String[]{"open", dir.toAbsolutePath().toString()} : new String[]{"xdg-open", dir.toAbsolutePath().toString()};
            new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return true;
        } catch (Exception e) { return false; }
    }

    /** v0.1.168: the Create Realm screen's start choice from the starterKit and bonusBox rules. */
    public static final String[] START_NAMES = {"STARTER KIT", "BONUS BOX", "KIT AND BOX", "NOTHING"};
    public static int startChoice(MarshintineGameRules r) { boolean k = r.is("starterKit"), b = r.is("bonusBox"); return k && b ? 2 : k ? 0 : b ? 1 : 3; }
    public static void nextStart(MarshintineGameRules r) {
        int n = (startChoice(r) + 1) % 4;
        r.set("starterKit", n == 0 || n == 2 ? "true" : "false"); r.set("bonusBox", n == 1 || n == 2 ? "true" : "false");
    }

    /** The starter kit: slot, item, count. */
    public static final int[][] KIT = {{0, 3, 16}, {1, 10, 16}, {2, 13, 8}, {3, 15, 1}, {4, 103, 1}, {5, 24, 4}};

    public static void giveKit(int[] ids, int[] counts) {
        for (int[] k : KIT) { ids[k[0]] = k[1]; counts[k[0]] = k[2]; }
    }

    /** What the Bonus Chest holds: {item, count}. */
    public static final int[][] BONUS = {{4, 8}, {10, 12}, {12, 8}, {18, 1}, {16, 1}, {24, 6}, {147, 3}, {13, 8}, {23, 2}};

    /** The Skyblock chest: a cobblestone generator (a lava bucket, two water buckets) and the means to grow. */
    public static final int[][] SKYBLOCK = {{LAVA_BUCKET, 1}, {77, 1}, {77, 1}, {23, 3}, {99, 2}, {102, 3}, {100, 4}, {2, 6}, {24, 4}, {147, 2}, {13, 4},
            {215, 4}};   // bones

    /** Fills a 27-slot chest in order. */
    public static void fill(int[] ids, int[] counts, int[][] contents) {
        for (int i = 0; i < contents.length && i < ids.length; i++) { ids[i] = contents[i][0]; counts[i] = contents[i][1]; }
    }

    /**
     * Places the Bonus Chest on dry ground a couple of blocks from the spawn, with a torch on each side, and returns its
     * chest key ("x,y,z"), or null when there is nowhere to put it.
     */
    public static String placeBonusChest(InfiniteChunkWorld w, int sx, int sy, int sz, java.util.Map<String, int[]> chestIds, java.util.Map<String, int[]> chestCounts) {
        int[][] tries = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {3, 1}, {-3, -1}};
        for (int[] t : tries) {
            int x = sx + t[0], z = sz + t[1];
            int y = w.findSurfaceY(x, z);
            if (Math.abs(y - sy) > 3 || y <= InfiniteChunkWorld.SEA_LEVEL) continue;
            int ground = w.getBlock(x, y, z) & 0xFF;
            if (ground == 6 || !MarshintinePassiveMobs.solid((byte) ground)) continue;
            w.setBlock(x, y + 1, z, (byte) 14);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}}) {
                int tx = x + d[0], tz = z + d[1], ty = w.findSurfaceY(tx, tz);
                if (Math.abs(ty - y) <= 1 && (w.getBlock(tx, ty + 1, tz) & 0xFF) == 0) w.setBlock(tx, ty + 1, tz, (byte) 13);
            }
            String key = x + "," + (y + 1) + "," + z;
            int[] ids = new int[MarshintinePlayerData.CHEST_SLOTS], counts = new int[MarshintinePlayerData.CHEST_SLOTS];
            fill(ids, counts, BONUS);
            chestIds.put(key, ids); chestCounts.put(key, counts);
            return key;
        }
        return null;
    }

    /** The Skyblock island's chest, on the grass beside the tree; returns its key. */
    public static String placeSkyblockChest(InfiniteChunkWorld w, java.util.Map<String, int[]> chestIds, java.util.Map<String, int[]> chestCounts) {
        int x = 6, y = 63, z = 3;
        w.setBlock(x, y, z, (byte) 14);
        String key = x + "," + y + "," + z;
        int[] ids = new int[MarshintinePlayerData.CHEST_SLOTS], counts = new int[MarshintinePlayerData.CHEST_SLOTS];
        fill(ids, counts, SKYBLOCK);
        chestIds.put(key, ids); chestCounts.put(key, counts);
        return key;
    }

    /** True when the realm's structures are switched on (the default). */
    public static boolean structures(MarshintineWorldgenSettings s) { return s == null || s.structures; }

    /** Switching structures off also turns off the generator's own structure switches. */
    public static void applyStructures(MarshintineWorldgenSettings s) {
        if (s.structures) return;
        s.useDungeons = false; s.useMineShafts = false; s.useTemples = false;
    }

    // ---- the Lava Bucket ------------------------------------------------------------------------------------------

    /** An empty bucket at a lava source scoops it up: the source goes, the bucket becomes a Lava Bucket. */
    public static boolean scoopLava(InfiniteChunkWorld w, int x, int y, int z) {
        if (!MarshintineLava.isLava(w, x, y, z) || w.getFluidLevel(x, y, z) != 0) return false;
        w.setBlock(x, y, z, (byte) 0);
        return true;
    }

    /** Pours a Lava Bucket into an open cell (air, or flowing water it then meets). */
    public static boolean pourLava(InfiniteChunkWorld w, int x, int y, int z) {
        if (y <= InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return false;
        int b = w.getBlock(x, y, z) & 0xFF;
        if (b != 0 && !MarshintineBlockProps.letsFallingBlockThrough((byte) b)) return false;
        MarshintineLava.set(w, x, y, z, 0);
        return true;
    }

    /** The Lava Bucket's icon: a dark iron pail brimming with glowing lava. */
    public static int[] icon16() {
        int[] c = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int col = 0;
            boolean pail = y >= 4 && y <= 14 && x >= 2 + (y - 4) / 5 && x <= 13 - (y - 4) / 5;
            boolean rim = y == 4 && x >= 2 && x <= 13;
            boolean handle = (y == 1 || y == 2) && (x == 3 || x == 12) || y == 0 && x >= 4 && x <= 11;
            boolean lava = y == 5 && x >= 3 && x <= 12 || y == 6 && x >= 4 && x <= 11;
            if (handle) col = 0xFF6E6E78;
            if (pail) { int v = 120 - (x - 3) * 4 - (y > 12 ? 20 : 0); col = 0xFF000000 | (v << 16) | (v << 8) | (v + 10); }
            if (rim) col = 0xFF9A9AA6;
            if (lava) { boolean hot = (x + y) % 3 == 0; col = hot ? 0xFFFFD050 : 0xFFF06018; }
            if (pail && (x == 2 + (y - 4) / 5 || x == 13 - (y - 4) / 5 || y == 14)) col = 0xFF34343C;
            c[y * 16 + x] = col;
        }
        return c;
    }
}
