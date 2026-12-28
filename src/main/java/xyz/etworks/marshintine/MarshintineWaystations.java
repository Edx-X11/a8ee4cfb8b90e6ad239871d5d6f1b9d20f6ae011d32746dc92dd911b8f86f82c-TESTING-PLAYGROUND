package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Alpha v0.1.146: waystations, the "Worlds Waystones" network and warp scrolls (asked for by Māddie, in the spirit of
 * the Waystones mods; the model, art and words are all our own).
 *
 * <p>A <b>waystation</b> is a carved standing stone two blocks tall: a stepped plinth (Smooth Stone state
 * {@link #S_BASE}) under a tapering shaft with a band of runes and a capstone ({@link #S_TOP}, {@link #S_TOP_LIT}
 * once it is woken). They can be crafted, and a small named <b>waystation tower</b> stands here and there in the
 * Highlands (realms of generation 169 or later) with one on its roof.
 *
 * <p><b>Waking.</b> Use a waystation and its runes light: it joins the realm's network. Every woken waystation is
 * linked to every other. Use a woken one and the <b>Worlds Waystones</b> screen opens: a chest-like grid with one
 * slot for each woken waystation, in every dimension, shown by the block it stands on. Click one to warp there.
 * Waystations that have never been woken do not appear.
 *
 * <p><b>Warp scrolls.</b> Use a waystation holding a scroll and the scroll is bound to it: it becomes a warp scroll.
 * A signed scroll keeps its own title as its name; a blank or unsigned one takes the waystation's name. Read a warp
 * scroll anywhere, in any dimension, to warp to its waystation; the scroll crumbles as you go. If its waystation has
 * been broken, the scroll fizzles and is kept.
 *
 * <p>Saved per realm in {@code waystations.txt} ({@code id|dim|x|y|z|active|iconId|iconMeta|name}) and
 * {@code warp_scrolls.txt} ({@code id|station|name}). Waystations replace the old prototype waystones (right-clicking
 * a crystal lamp), which were never saved.
 */
public final class MarshintineWaystations {
    private MarshintineWaystations() {}

    public static final int WAYSTATION = 648, WARP_SCROLL = 649;
    public static final int S_BASE = 136, S_TOP = 137, S_TOP_LIT = 138;
    public static final int T_STONE = 231, T_CAP = 232, T_RUNES = 233, T_RUNES_LIT = 234;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;

    public static boolean isState(int meta) { return meta == S_BASE || meta == S_TOP || meta == S_TOP_LIT; }
    public static boolean isWay(int id, int meta) { return (id & 0xFF) == STONE_HOST && isState(meta); }
    public static boolean isWarpScroll(int id) { return (id & 0xFFFF) == WARP_SCROLL; }

    // ---- the registry --------------------------------------------------------------------------------------------------------
    public static final class Station {
        public int id, dim, x, y, z, iconId, iconMeta;
        public boolean active;
        public String name = "";
        public String dimName() { return MarshintineLoreScrolls.DIM_NAMES[MarshintineLoreScrolls.scrollDim(dim)]; }
    }
    public record Scroll(int id, int station, String name) {}

    public static final List<Station> STATIONS = new ArrayList<>();
    public static final Map<Integer, Scroll> SCROLLS = new HashMap<>();
    static Path dir;
    static int nextId = 1, nextScroll = 1;

    /** Loads a realm's waystations (null closes). */
    public static void open(Path realmDir) {
        STATIONS.clear(); SCROLLS.clear(); nextId = 1; nextScroll = 1; dir = MarshintineRealmLayout.dataDir(realmDir);   /* v0.1.174 data/ */
        if (dir == null) return;
        try {
            Path f = dir.resolve("waystations.txt");
            if (Files.isRegularFile(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = l.split("\\|", 9);
                if (p.length < 9) continue;
                try {
                    Station s = new Station();
                    s.id = Integer.parseInt(p[0]); s.dim = Integer.parseInt(p[1]); s.x = Integer.parseInt(p[2]); s.y = Integer.parseInt(p[3]); s.z = Integer.parseInt(p[4]);
                    s.active = p[5].equals("1"); s.iconId = Integer.parseInt(p[6]); s.iconMeta = Integer.parseInt(p[7]); s.name = clean(p[8]);
                    if (s.id <= 0 || find(s.id) != null) continue;
                    STATIONS.add(s); nextId = Math.max(nextId, s.id + 1);
                } catch (NumberFormatException ignored) { }
            }
            Path g = dir.resolve("warp_scrolls.txt");
            if (Files.isRegularFile(g)) for (String l : Files.readAllLines(g, StandardCharsets.UTF_8)) {
                String[] p = l.split("\\|", 3);
                if (p.length < 3) continue;
                try { Scroll sc = new Scroll(Integer.parseInt(p[0]), Integer.parseInt(p[1]), clean(p[2])); if (sc.id() > 0) { SCROLLS.put(sc.id(), sc); nextScroll = Math.max(nextScroll, sc.id() + 1); } } catch (NumberFormatException ignored) { }
            }
        } catch (IOException ignored) { }
    }

    public static void save() {
        if (dir == null) return;
        StringBuilder a = new StringBuilder(), b = new StringBuilder();
        for (Station s : STATIONS) a.append(s.id).append('|').append(s.dim).append('|').append(s.x).append('|').append(s.y).append('|').append(s.z).append('|').append(s.active ? 1 : 0)
                .append('|').append(s.iconId).append('|').append(s.iconMeta).append('|').append(clean(s.name)).append('\n');
        for (Scroll s : SCROLLS.values()) b.append(s.id()).append('|').append(s.station()).append('|').append(clean(s.name())).append('\n');
        try {
            Files.createDirectories(dir);
            MarshintineRegionStorage.writeAtomic(dir.resolve("waystations.txt"), a.toString().lines().toList());   /* atomic, like every realm file (maintenance 2026-12-26) */
            MarshintineRegionStorage.writeAtomic(dir.resolve("warp_scrolls.txt"), b.toString().lines().toList());
        } catch (IOException ignored) { }
    }
    static void write(Path f, String text) throws IOException {
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
    static String clean(String s) { String t = s == null ? "" : s.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim(); return t.length() > NAME_MAX ? t.substring(0, NAME_MAX) : t; }
    public static final int NAME_MAX = 24;

    public static Station find(int id) { for (Station s : STATIONS) if (s.id == id) return s; return null; }
    public static Station at(int dim, int x, int y, int z) { for (Station s : STATIONS) if (s.dim == dim && s.x == x && s.y == y && s.z == z) return s; return null; }
    /** The woken waystations, in the order they were made. */
    public static List<Station> network() { List<Station> out = new ArrayList<>(); for (Station s : STATIONS) if (s.active) out.add(s); return out; }

    /** The waystation for a base block, made (unwoken) the first time it is asked for, named for its place. */
    public static Station register(long seed, int dim, int x, int y, int z, int iconId, int iconMeta) {
        Station s = at(dim, x, y, z);
        if (s != null) return s;
        s = new Station();
        s.id = nextId++; s.dim = dim; s.x = x; s.y = y; s.z = z; s.iconId = iconId; s.iconMeta = iconMeta;
        s.name = uniqueName(nameFor(seed, dim, x, z));
        STATIONS.add(s);
        save();
        return s;
    }
    public static void remove(int dim, int x, int y, int z) { if (STATIONS.removeIf(s -> s.dim == dim && s.x == x && s.y == y && s.z == z)) save(); }

    /** A Highland name for a place: "Rowan Cairn", "Kinloch Rest". */
    public static String nameFor(long seed, int dim, int x, int z) {
        long h = MarshintineOldKeeps.hash(seed ^ 0x3A75L, x, z, dim);
        String[] a = dim == MarshintineOldKeeps.HOLLOW ? HOLLOW_A : dim == MarshintineSky.SKY ? SKY_A : dim == MarshintineMistyVeil.VEIL ? VEIL_A : dim == MarshintineNexusHub.NEXUS ? NEXUS_A : HIGH_A;
        return a[(int) Math.floorMod(h, a.length)] + " " + SUFFIX[(int) Math.floorMod(h >>> 20, SUFFIX.length)];
    }
    static String uniqueName(String base) {
        String n = base; int k = 2;
        while (true) { boolean taken = false; for (Station s : STATIONS) if (s.name.equalsIgnoreCase(n)) taken = true; if (!taken) return n; n = base + " " + roman(k++); }
    }
    static String roman(int k) { return k <= 10 ? new String[]{"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"}[k] : String.valueOf(k); }
    static final String[] HIGH_A = {"Rowan", "Heather", "Kinloch", "Ardach", "Corrie", "Bracken", "Larach", "Morven", "Tullich", "Fearn", "Stane", "Birkin", "Craigie", "Lochan", "Drumore", "Altan"};
    static final String[] VEIL_A = {"Haar", "Pale", "Lichen", "Silver", "Hollow-Moor", "Mistle", "Cairnside", "Whitewater"};
    static final String[] HOLLOW_A = {"Rope-End", "Glassfall", "Deepmould", "Lampwick", "Underhang", "Ashen", "Keeper's", "Strand"};
    static final String[] SKY_A = {"Cloudfoot", "Eonwind", "Highsun", "Featherfall", "Skyhold", "Driftwood", "Zephyr", "Crokelin"};
    static final String[] NEXUS_A = {"Concourse", "Ringside", "Brass", "Gatewalk", "Spindle", "Archive"};
    static final String[] SUFFIX = {"Cairn", "Rest", "Watch", "Steading", "Ford", "Crossing", "Brae", "Height", "Stone", "Rise", "Shieling", "Gate"};

    /** The waystation whose base or top is the block at (x, y, z) in this world, or null. */
    public static int[] baseOf(InfiniteChunkWorld w, int x, int y, int z) {
        int id = w.getBlockIfLoaded(x, y, z) & 0xFF;
        if (id != STONE_HOST) return null;
        int m = w.getMeta(x, y, z);
        if (m == S_BASE) return new int[]{x, y, z};
        if (m == S_TOP || m == S_TOP_LIT) return new int[]{x, y - 1, z};
        return null;
    }

    /** The item a block stands for in the waystation screen (Smooth Stone states show what they drop). */
    public static int iconItem(int id, int meta) {
        id &= 0xFF;
        if (id == 0) return 3;
        if (id == STONE_HOST || id == MarshintineStates114.FLOWER_HOST) { int d = MarshintineStates114.dropFor(id, meta); return d > 0 ? d : 3; }
        return id;
    }

    // ---- using things ----------------------------------------------------------------------------------------------------
    /** Right-click: wake a waystation, bind a scroll to it or open the network; or read a warp scroll. */
    public static boolean rightClick(MarshintineGameApp app) {
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        int[] b = app.targetBlock == null ? null : baseOf(app.chunkWorld, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);
        if (b != null) {
            int dim = app.veil.dimension;
            int under = app.chunkWorld.getBlockIfLoaded(b[0], b[1] - 1, b[2]);
            Station s = register(app.activeRealmSeed, dim, b[0], b[1], b[2], under & 0xFF, app.chunkWorld.getMeta(b[0], b[1] - 1, b[2]));
            if (!s.active) {
                s.active = true;
                s.iconId = under & 0xFF; s.iconMeta = app.chunkWorld.getMeta(b[0], b[1] - 1, b[2]);
                app.chunkWorld.setBlock(b[0], b[1] + 1, b[2], STONE_HOST, S_TOP_LIT);
                save();
                SoundEngine.playChime(0.9, 0.9f);
                app.chat.addMessage("WAYSTATION WOKEN: " + s.name.toUpperCase(Locale.ROOT) + ". IT JOINS THE WORLDS WAYSTONES.");
                return true;
            }
            if (MarshintineWriting.isScroll(held)) { bind(app, s); return true; }
            app.openWaystones(s.id);
            return true;
        }
        if (isWarpScroll(held)) { readWarpScroll(app); return true; }
        return false;
    }

    /** A scroll in hand bound to a waystation: a signed scroll keeps its title; any other takes the waystation's name. */
    static void bind(MarshintineGameApp app, Station s) {
        int slot = app.selectedSlot, id = app.menu.invIds[slot], tag = app.menu.invTags[slot];
        String name = s.name;
        if ((id & 0xFFFF) == MarshintineWriting.WRITTEN_SCROLL && tag > 0) {
            MarshintineBooks.Book bk = MarshintineBooks.load(tag);
            if (bk != null && bk.title != null && !bk.title.isBlank()) name = bk.title;
        }
        Scroll sc = new Scroll(nextScroll++, s.id, clean(name));
        SCROLLS.put(sc.id(), sc);
        save();
        app.menu.invIds[slot] = WARP_SCROLL; app.menu.invCounts[slot] = 1; app.menu.invTags[slot] = sc.id();
        SoundEngine.playChime(1.3, 0.8f);
        app.chat.addMessage("THE SCROLL IS BOUND TO " + s.name.toUpperCase(Locale.ROOT) + (name.equals(s.name) ? "" : " (AS \"" + name.toUpperCase(Locale.ROOT) + "\")") + ".");
    }

    static void readWarpScroll(MarshintineGameApp app) {
        int slot = app.selectedSlot;
        Scroll sc = SCROLLS.get(app.menu.invTags[slot]);
        Station s = sc == null ? null : find(sc.station());
        if (s == null) { app.chat.addMessage("THE WARP SCROLL FIZZLES: ITS WAYSTATION IS GONE."); SoundEngine.playPop(); return; }
        app.menu.invCounts[slot]--; if (app.menu.invCounts[slot] <= 0) { app.menu.invIds[slot] = 0; app.menu.invCounts[slot] = 0; app.menu.invTags[slot] = 0; }
        SCROLLS.remove(sc.id()); save();
        warp(app, s, "THE SCROLL CRUMBLES TO ASH. YOU ARRIVE AT ");
    }

    /** Warps to a waystation, across dimensions when it stands in another. Lands on the side away from where it was approached, clear of the stone. */
    public static void warp(MarshintineGameApp app, Station s, String how) {
        if (s.dim == app.veil.dimension) MarshintineParticleFx.burst("marshintine:warp_arrive", app.px, app.py + 1, app.pz);   /* v0.1.147 where you leave from */
        if (s.dim != app.veil.dimension) {
            app.worldLifecycle.saveActiveRealm();
            MarshintineSaveManager.flush();
            app.veil.switchDimension(s.dim);
        }
        int[] spot = landing(app.chunkWorld, s);
        app.px = spot[0] + 0.5; app.py = spot[1] + 0.05; app.pz = spot[2] + 0.5;
        app.vx = app.vy = app.vz = 0; app.peakFallY = app.py; app.wasAirborne = false;
        app.veil.travelCooldown = 3f;
        SoundEngine.playPortalHum();
        MarshintineParticleFx.burst("marshintine:warp_arrive", app.px, app.py + 1, app.pz);   /* v0.1.147 and where you arrive */
        app.chat.addMessage(how + s.name.toUpperCase(Locale.ROOT) + " (" + s.dimName().toUpperCase(Locale.ROOT) + ").");
    }

    /** Where to stand beside a waystation: the first of the four sides with two clear blocks over solid ground (in front, by default). */
    static int[] landing(InfiniteChunkWorld w, Station s) {
        int[][] d = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        for (int[] o : d) {
            int x = s.x + o[0], z = s.z + o[1];
            byte feet = w.getBlockIfLoaded(x, s.y, z), head = w.getBlockIfLoaded(x, s.y + 1, z);
            if (!MarshintineBlockProps.hasCollision(feet) && !MarshintineBlockProps.hasCollision(head)) return new int[]{x, s.y, z};
        }
        return new int[]{s.x, s.y + 2, s.z};   // on top, if hemmed in on every side (or the chunks are not in yet)
    }

    // ---- the screen ------------------------------------------------------------------------------------------------------
    public static final String TITLE = "WORLDS WAYSTONES";
    public static final int PER_PAGE = 27;

    /** A warp scroll's tooltip. */
    public static List<MarshintineTooltip.Line> tooltip(int tag) {
        List<MarshintineTooltip.Line> out = new ArrayList<>();
        Scroll sc = SCROLLS.get(tag);
        Station s = sc == null ? null : find(sc.station());
        MarshintineTooltip.add(out, sc == null ? "WARP SCROLL" : sc.name().toUpperCase(Locale.ROOT), new float[]{0.62f, 0.86f, 1f}, 1.5f, 0);
        MarshintineTooltip.add(out, "WARP SCROLL", MarshintineTooltip.LABEL, 1.15f, 0);
        if (s == null) MarshintineTooltip.add(out, sc == null ? "Use it on a waystation to bind it." : "Its waystation is gone.", MarshintineTooltip.BAD, 1.05f, 0);
        else {
            MarshintineTooltip.add(out, "TO " + s.name.toUpperCase(Locale.ROOT) + ", " + s.dimName().toUpperCase(Locale.ROOT), MarshintineTooltip.DESC, 1.05f, 0);
            MarshintineTooltip.add(out, "Read it to warp there. It crumbles as you go.", MarshintineTooltip.NOTE, 1.05f, 0);
        }
        return out;
    }

    /** {@code /waystone name <name>} renames the waystation you are looking at. */
    public static String command(MarshintineGameApp app, String raw) {
        String[] w = raw.trim().split("\\s+", 3);
        if (w.length < 3 || !w[1].equalsIgnoreCase("name")) return "USAGE: /WAYSTONE NAME <NEW NAME> (LOOK AT A WAYSTATION)";
        int[] b = app.targetBlock == null ? null : baseOf(app.chunkWorld, app.targetBlock[0], app.targetBlock[1], app.targetBlock[2]);
        if (b == null) return "LOOK AT A WAYSTATION TO NAME IT";
        Station s = register(app.activeRealmSeed, app.veil.dimension, b[0], b[1], b[2], app.chunkWorld.getBlockIfLoaded(b[0], b[1] - 1, b[2]) & 0xFF, app.chunkWorld.getMeta(b[0], b[1] - 1, b[2]));
        String n = clean(w[2]);
        if (n.isEmpty()) return "A WAYSTATION NEEDS A NAME";
        s.name = n; save();
        return "THE WAYSTATION IS NOW CALLED " + n.toUpperCase(Locale.ROOT);
    }

    // ---- placing and breaking --------------------------------------------------------------------------------------------
    /** After the base is placed (the top is set by the placer): the new waystation, not yet woken. */
    public static void placed(MarshintineGameApp app, int x, int y, int z) {
        Station s = register(app.activeRealmSeed, app.veil.dimension, x, y, z, app.chunkWorld.getBlockIfLoaded(x, y - 1, z) & 0xFF, app.chunkWorld.getMeta(x, y - 1, z));
        app.chat.addMessage("A WAYSTATION: " + s.name.toUpperCase(Locale.ROOT) + ". USE IT TO WAKE IT. (/WAYSTONE NAME <NAME> TO RENAME IT.)");
    }
    /** One half broken: the other half goes too (it drops nothing; the broken half drops the waystation), and it leaves the network. */
    public static void broken(MarshintineGameApp app, int meta, int x, int y, int z) {
        int by = meta == S_BASE ? y : y - 1;
        int other = meta == S_BASE ? y + 1 : y - 1;
        if (isWay(app.chunkWorld.getBlockIfLoaded(x, other, z), app.chunkWorld.getMeta(x, other, z))) app.chunkWorld.setBlock(x, other, z, 0);
        remove(app.veil.dimension, x, by, z);
    }

    // ---- crafting --------------------------------------------------------------------------------------------------------
    /** Workbench: . K . / S R S / S S S (a skeer shard over a rose crystal, set in Highland Slate) makes a waystation. */
    public static int[] recipe(int[] g, int h, int w) {
        final int K = 273, R = 7, S = 3;
        if (g != null && h == 3 && w == 3 && Arrays.equals(g, new int[]{0, K, 0, S, R, S, S, S, S})) return new int[]{WAYSTATION, 1};
        return null;
    }

    // ---- blocks and art --------------------------------------------------------------------------------------------------
    public static int[] cubeTile(int meta, int dir) {
        if (meta == S_BASE) return MarshintineAtlasExt.tile(dir <= 1 ? T_CAP : T_STONE);
        if (meta == S_TOP) return MarshintineAtlasExt.tile(dir <= 1 ? T_CAP : T_RUNES);
        if (meta == S_TOP_LIT) return MarshintineAtlasExt.tile(dir <= 1 ? T_CAP : T_RUNES_LIT);
        return null;
    }
    public static int dropFor(int meta) { return isState(meta) ? WAYSTATION : 0; }
    public static int lightAs(int meta) { return meta == S_TOP_LIT ? MarshintineGameApp.TORCH : 0; }

    static int stone(int x, int y, int k) {   // dressed grey slate with a little speckle
        int h = (x * 41 + y * 113 + k * 17) & 15;
        int v = 0x76 + (h < 2 ? -14 : h > 13 ? 10 : 0) + ((x + y) % 7 == 0 ? -6 : 0);
        return 0xFF000000 | (v << 16) | ((v + 2) << 8) | (v + 8);
    }
    public static int[] stone16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = stone(x, y, 1);
            if (y == 0 || y == 15 || x == 0 || x == 15) c = 0xFF4E4E58;   // the dressed edge
            else if (y == 5 || y == 10) c = 0xFF60606A;   // coursing lines
            t[y * 16 + x] = c;
        }
        return t;
    }
    public static int[] cap16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = stone(x, y, 3);
            int r = Math.max(Math.abs(x * 2 - 15), Math.abs(y * 2 - 15));
            if (r >= 13) c = 0xFF4E4E58; else if (r == 7 || r == 8) c = 0xFF666670;   // a carved square on the top
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** The rune band: four carved runes, dark, or lit sea-blue when woken. */
    public static int[] runes16(boolean lit) {
        int[] t = stone16();
        int[][] glyph = {{1, 1, 0}, {0, 1, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 0}};
        for (int g = 0; g < 4; g++) for (int gy = 0; gy < 5; gy++) for (int gx = 0; gx < 3; gx++) {
            int bit = glyph[(gy + g * 2) % 5][(gx + g) % 3];
            if (bit == 0) continue;
            int x = 1 + g * 4 + gx, y = 5 + gy;
            if (x > 14) continue;
            t[y * 16 + x] = lit ? (gy == 2 ? 0xFFE6FBFF : 0xFF6FE0F6) : 0xFF3A3A44;
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_STONE, stone16());
        MarshintinePumpkins.put(sheet, w, cell, T_CAP, cap16());
        MarshintinePumpkins.put(sheet, w, cell, T_RUNES, runes16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_RUNES_LIT, runes16(true));
    }
    public static int[] icon16(int id) {
        if (id == WAYSTATION) {   // a little standing stone with its lit runes
            int[] t = new int[256];
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                int half = y < 2 ? 1 : y < 12 ? 2 + (y < 6 ? 0 : 1) : 4 + (y >= 14 ? 1 : 0);
                if (Math.abs(x * 2 - 15) / 2 >= half) continue;
                int c = stone(x, y, 5);
                if (y == 7 && (x % 2 == 0)) c = 0xFF6FE0F6;
                if (y == 0 || Math.abs(x * 2 - 15) / 2 == half - 1) c = 0xFF4E4E58;
                t[y * 16 + x] = c;
            }
            return t;
        }
        if (id == WARP_SCROLL) {   // a scroll tied with a sea-blue ribbon, a rune glowing on it
            int[] t = MarshintineWriting.scroll16(true);
            for (int i = 0; i < 256; i++) {
                if ((t[i] >>> 24) == 0) continue;
                int x = i % 16, y = i / 16;
                if (Math.abs(x + y - 15) <= 1) t[i] = 0xFF2F9FC4;
            }
            for (int[] p : new int[][]{{7, 7}, {8, 8}, {6, 9}, {9, 6}}) t[p[1] * 16 + p[0]] = 0xFFBFF4FF;
            return t;
        }
        return null;
    }

    // ---- waystation towers (Highlands, generation 169) --------------------------------------------------------------------
    public static final int TOWER_VERSION = 169, TOWER_CELL = 448;
    public static final String TOWER_LOOT = "marshintine:waystation_tower";
    public static boolean towersOn(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= TOWER_VERSION && s.preset == 0; }
    public record Tower(int x, int z, int base, String name) {}
    static final Map<String, Tower> TOWERS = new HashMap<>();
    static final Tower NO_TOWER = new Tower(0, 0, 0, "");

    /** The tower of a cell: one cell in two, on dry, fairly level ground. */
    public static Tower tower(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        String key = seed + ":" + gx + ":" + gz + ":" + s.treeLine;
        synchronized (TOWERS) { Tower t = TOWERS.get(key); if (t != null) return t == NO_TOWER ? null : t; }
        Tower made = findTower(seed, gx, gz, s);
        synchronized (TOWERS) { if (TOWERS.size() > 4096) TOWERS.clear(); TOWERS.put(key, made == null ? NO_TOWER : made); }
        return made;
    }
    static Tower findTower(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        long h = MarshintineOldKeeps.hash(seed ^ 0x70E4L, gx, gz, 11);
        if (Math.floorMod(h, 2) == 0) return null;
        for (int k = 0; k < 4; k++) {
            long r = MarshintineOldKeeps.hash(h, k, 3, 5);
            int x = gx * TOWER_CELL + 40 + (int) Math.floorMod(r >>> 4, TOWER_CELL - 80), z = gz * TOWER_CELL + 40 + (int) Math.floorMod(r >>> 28, TOWER_CELL - 80);
            MarshintineTerrainGen.ColumnInfo ci = MarshintineTerrainGen.column(seed, x, z, s, new MarshintineTerrainGen.ColumnInfo());
            if (!MarshintineShrines.dryLand(ci, s)) continue;
            int lo = ci.surface, hi = ci.surface; boolean ok = true;
            for (int[] d : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
                MarshintineTerrainGen.ColumnInfo e = MarshintineTerrainGen.column(seed, x + d[0], z + d[1], s, new MarshintineTerrainGen.ColumnInfo());
                if (!MarshintineShrines.dryLand(e, s)) { ok = false; break; }
                lo = Math.min(lo, e.surface); hi = Math.max(hi, e.surface);
            }
            if (!ok || hi - lo > 4 || ci.surface + TOWER_H + 4 >= InfiniteChunkWorld.MAX_Y) continue;
            return new Tower(x, z, hi, nameFor(seed, 0, x, z));
        }
        return null;
    }
    public static final int TOWER_H = 9;
    static final byte COBBLE = (byte) 171, MOSSY = (byte) 172, PLANKS = 10, LADDER = 70, CHEST = 14, LAMP = 49, AIR = 0;

    /** Writes the parts of nearby towers that fall in this chunk. */
    public static void generateTowers(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s) {
        if (!towersOn(s)) return;
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int gx = Math.floorDiv(bx - 4, TOWER_CELL); gx <= Math.floorDiv(bx + 19, TOWER_CELL); gx++)
            for (int gz = Math.floorDiv(bz - 4, TOWER_CELL); gz <= Math.floorDiv(bz + 19, TOWER_CELL); gz++) {
                if (Math.floorMod(MarshintineOldKeeps.hash(seed ^ 0x70E4L, gx, gz, 11), 2) == 0) continue;   // cheap test first
                Tower t = tower(seed, gx, gz, s);
                if (t != null && t.x() + 3 >= bx && t.x() - 3 <= bx + 15 && t.z() + 3 >= bz && t.z() - 3 <= bz + 15) buildTower(c, seed, t);
            }
    }

    /** A five-by-five tower of mossy cobble: a door to the south, a ladder up the north wall, a chest, and a waystation on the battlemented roof. */
    static void buildTower(InfiniteChunkWorld.Chunk c, long seed, Tower t) {
        int g = t.base();   // ground floor sits on this
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz, dx = x - t.x(), dz = z - t.z();
            if (Math.abs(dx) > 2 || Math.abs(dz) > 2) continue;
            boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            for (int y = g - 4; y <= g; y++) c.set(lx, y, lz, COBBLE);   // footing
            for (int y = g + 1; y <= g + TOWER_H + 3; y++) c.set(lx, y, lz, AIR);
            long hh = MarshintineOldKeeps.hash(seed, x, z, 9);
            for (int y = g + 1; y <= g + TOWER_H; y++) {
                if (wall) c.set(lx, y, lz, (hh >>> (y & 31) & 3) == 0 ? MOSSY : COBBLE);
            }
            if (!wall) { c.set(lx, g, lz, PLANKS); c.set(lx, g + TOWER_H, lz, PLANKS); }   // floor and roof
            if (wall && (dx + dz) % 2 == 0) c.set(lx, g + TOWER_H + 1, lz, COBBLE);   // battlements
            if (wall && Math.abs(dx) == 2 && Math.abs(dz) == 2) c.set(lx, g + TOWER_H + 1, lz, LAMP);   // a lamp on each corner
            if (dz == 2 && dx == 0) { c.set(lx, g + 1, lz, AIR); c.set(lx, g + 2, lz, AIR); }   // the door
            if (dz == 2 && dx == 0) c.set(lx, g + 5, lz, AIR);   // a window over it
            if (dx == 2 && dz == 0) c.set(lx, g + 5, lz, AIR);
            if (dx == -2 && dz == 0) c.set(lx, g + 5, lz, AIR);
            if (dz == -1 && dx == 0) {   // the ladder up the north wall, through a hatch in the roof
                for (int y = g + 1; y <= g + TOWER_H; y++) { c.set(lx, y, lz, LADDER); c.setMeta(lx, y, lz, 2); }
            }
            if (dx == 1 && dz == -1) { c.set(lx, g + 1, lz, CHEST); MarshintineLootEngine.registerLootChest(x, g + 1, z, TOWER_LOOT); }
            if (dx == 0 && dz == 0) {   // the waystation on the roof, asleep
                c.set(lx, g + TOWER_H + 1, lz, (byte) STONE_HOST); c.setMeta(lx, g + TOWER_H + 1, lz, S_BASE);
                c.set(lx, g + TOWER_H + 2, lz, (byte) STONE_HOST); c.setMeta(lx, g + TOWER_H + 2, lz, S_TOP);
            }
        }
    }
}
