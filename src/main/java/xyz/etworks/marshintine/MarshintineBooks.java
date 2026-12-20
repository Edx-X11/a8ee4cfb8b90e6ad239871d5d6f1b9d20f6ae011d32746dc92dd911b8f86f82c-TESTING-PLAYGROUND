package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Books (v0.1.5): Book & Quill (206) and Signed Journal (207). A book stack carries its bookId as a stack tag; the
 * pages live in {@code realms/<name>_<seed>/books/book_<id>.dat}, a small UTF-8 key=value file.
 *
 * <p>Negative tags name the pre-written explorer journals found in chests. The first time one is opened it is
 * copied into a real book of the world; journals that carry a treasure map get a map stamp of the nearest sky island
 * or ruined sea temple, drawn from the world generator.</p>
 */
public final class MarshintineBooks {
    private MarshintineBooks() {}

    public static final int MAX_PAGES = 50, MAX_PAGE_CHARS = 280, MAX_TITLE = 24;

    /** A map printed on a page: centre, cell size in blocks, 32 x 32 colour codes and pins relative to the centre. */
    public static final class Stamp {
        public int cx, cz, step = 4;
        public byte[] cells = new byte[32 * 32];
        public final List<int[]> pins = new ArrayList<>();
        public String label = "";
    }

    public static final class Book {
        public int id;
        public String title = "", author = "";
        public boolean signed;
        public final List<String> pages = new ArrayList<>(List.of(""));
        public final Map<Integer, Stamp> stamps = new HashMap<>();
    }

    static Path dir;

    /** The books folder of the open world ({@code null} = none). */
    public static void open(Path realmDir) { dir = realmDir == null ? null : realmDir.resolve("books"); }

    public static Path file(int id) { return dir == null ? null : dir.resolve("book_" + id + ".dat"); }

    /** The next unused book id (1, 2, ...). */
    public static int newId() {
        int max = 0;
        if (dir != null && Files.isDirectory(dir)) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "book_*.dat")) {
                for (Path p : ds) {
                    String n = p.getFileName().toString();
                    try { max = Math.max(max, Integer.parseInt(n.substring(5, n.length() - 4))); } catch (NumberFormatException ignored) { }
                }
            } catch (IOException ignored) { }
        }
        return Math.max(max, maxIssued) + 1;
    }
    static int maxIssued = 0;

    public static Book create() {
        Book b = new Book();
        b.id = newId(); maxIssued = b.id;
        save(b);
        return b;
    }

    static String esc(String s) { return s.replace("\\", "\\\\").replace("\n", "\\n").replace("=", "\\e"); }
    static String unesc(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) { char n = s.charAt(++i); sb.append(n == 'n' ? '\n' : n == 'e' ? '=' : n); }
            else sb.append(c);
        }
        return sb.toString();
    }

    public static String serialize(Book b) {
        StringBuilder sb = new StringBuilder("# Marshintine book (Alpha v0.1.5)\n");
        sb.append("id=").append(b.id).append('\n');
        sb.append("title=").append(esc(b.title)).append('\n');
        sb.append("author=").append(esc(b.author)).append('\n');
        sb.append("signed=").append(b.signed).append('\n');
        sb.append("pages=").append(b.pages.size()).append('\n');
        for (int i = 0; i < b.pages.size(); i++) sb.append("page.").append(i).append('=').append(esc(b.pages.get(i))).append('\n');
        for (Map.Entry<Integer, Stamp> e : b.stamps.entrySet()) {
            Stamp s = e.getValue();
            StringBuilder hex = new StringBuilder();
            for (byte c : s.cells) hex.append(Character.forDigit((c >> 4) & 15, 16)).append(Character.forDigit(c & 15, 16));
            StringBuilder pins = new StringBuilder();
            for (int[] p : s.pins) pins.append(pins.length() == 0 ? "" : ";").append(p[0]).append(':').append(p[1]);
            sb.append("stamp.").append(e.getKey()).append('=').append(s.cx).append(',').append(s.cz).append(',').append(s.step)
                    .append(',').append(hex).append(',').append(pins).append(',').append(esc(s.label)).append('\n');
        }
        return sb.toString();
    }

    public static Book parse(String text) {
        Book b = new Book();
        b.pages.clear();
        Map<Integer, String> pages = new TreeMap<>();
        for (String line : text.split("\n")) {
            if (line.startsWith("#") || !line.contains("=")) continue;
            int eq = line.indexOf('=');
            String k = line.substring(0, eq), v = line.substring(eq + 1);
            try {
                switch (k) {
                    case "id" -> b.id = Integer.parseInt(v.trim());
                    case "title" -> b.title = unesc(v);
                    case "author" -> b.author = unesc(v);
                    case "signed" -> b.signed = Boolean.parseBoolean(v.trim());
                    default -> {
                        if (k.startsWith("page.")) pages.put(Integer.parseInt(k.substring(5)), unesc(v));
                        else if (k.startsWith("stamp.")) {
                            String[] p = v.split(",", 6);
                            Stamp s = new Stamp();
                            s.cx = Integer.parseInt(p[0]); s.cz = Integer.parseInt(p[1]); s.step = Integer.parseInt(p[2]);
                            for (int i = 0; i < 1024 && i * 2 + 1 < p[3].length(); i++) s.cells[i] = (byte) Integer.parseInt(p[3].substring(i * 2, i * 2 + 2), 16);
                            if (p.length > 4 && !p[4].isEmpty()) for (String pin : p[4].split(";")) { String[] xy = pin.split(":"); s.pins.add(new int[]{Integer.parseInt(xy[0]), Integer.parseInt(xy[1])}); }
                            if (p.length > 5) s.label = unesc(p[5]);
                            b.stamps.put(Integer.parseInt(k.substring(6)), s);
                        }
                    }
                }
            } catch (RuntimeException ignored) { }
        }
        for (String p : pages.values()) if (b.pages.size() < MAX_PAGES) b.pages.add(p);
        if (b.pages.isEmpty()) b.pages.add("");
        return b;
    }

    public static Book load(int id) {
        Path f = file(id);
        if (f == null || !Files.isRegularFile(f)) { Book b = new Book(); b.id = id; return b; }
        try { Book b = parse(Files.readString(f, StandardCharsets.UTF_8)); b.id = id; return b; }
        catch (IOException e) { Book b = new Book(); b.id = id; return b; }
    }

    public static void save(Book b) {
        Path f = file(b.id);
        if (f == null) return;
        try {
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            Files.writeString(tmp, serialize(b), StandardCharsets.UTF_8);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            System.err.println("[BOOKS] could not save book " + b.id + ": " + e.getMessage());
        }
    }

    // ---- editing rules ----

    /** Appends typed text to a page, honouring the page length. Returns false when the page is full. */
    public static boolean type(Book b, int page, String text) {
        if (b.signed || page < 0 || page >= b.pages.size()) return false;
        String p = b.pages.get(page);
        if (p.length() + text.length() > MAX_PAGE_CHARS) return false;
        b.pages.set(page, p + text);
        return true;
    }

    public static void backspace(Book b, int page) {
        if (b.signed || page < 0 || page >= b.pages.size()) return;
        String p = b.pages.get(page);
        if (!p.isEmpty()) b.pages.set(page, p.substring(0, p.length() - 1));
    }

    /** Makes sure a page exists (new blank pages up to the limit). */
    public static boolean ensurePage(Book b, int page) {
        if (page >= MAX_PAGES) return false;
        while (b.pages.size() <= page) b.pages.add("");
        return true;
    }

    public static void sign(Book b, String title, String author) {
        b.title = title.isBlank() ? "Untitled Journal" : title.trim();
        if (b.title.length() > MAX_TITLE) b.title = b.title.substring(0, MAX_TITLE);
        b.author = author == null || author.isBlank() ? "A Highlander" : author;
        b.signed = true;
        while (b.pages.size() > 1 && b.pages.get(b.pages.size() - 1).isEmpty() && !b.stamps.containsKey(b.pages.size() - 1)) b.pages.remove(b.pages.size() - 1);
    }

    /** Stamps the map around (cx, cz) and the given pins (world coords) onto a page. */
    public static void embedMap(Book b, int page, MarshintineMapData map, int cx, int cz, List<int[]> worldPins) {
        if (b.signed) return;
        ensurePage(b, page);
        Stamp s = new Stamp();
        s.cx = cx; s.cz = cz; s.step = 4;
        s.cells = map.snapshot(cx, cz, s.step);
        for (int[] p : worldPins) {
            int dx = p[0] - cx, dz = p[1] - cz;
            if (Math.abs(dx) < 16 * s.step && Math.abs(dz) < 16 * s.step) s.pins.add(new int[]{dx, dz});
        }
        s.label = "X " + cx + "  Z " + cz;
        b.stamps.put(page, s);
    }

    // ---- pre-written explorer journals (original texts) ----

    /** {title, author, treasure kind (none / sky_island / sea_temple), pages...} */
    static final String[][] JOURNALS = {
            {"Notes from the Glen", "Elspeth Rowan", "none",
                    "The heather is thick this year. The coos stand in it to their bellies and will not be hurried.\n\nI left bread on the cairn for whoever passes next.",
                    "Lantern oil is dear. A rose crystal set in slate glows near as well and never needs feeding.",
                    "If you read this, mind the bog by the loch. The ground that looks firmest swallows a boot whole."},
            {"Ledger of the Currach Lass", "Morag Dunn", "sea_temple",
                    "Rowed out past the shelf where the water turns from green to ink. Something pale lies on the floor below: walls, a doorway, sunk long ago.",
                    "Marked it on the page that follows. Take a diving helm, or a lung runestone, and a good deal of nerve.",
                    "The kelp grows tall around it. Bubbles rise further out where the floor runs hot."},
            {"The Cloud Shepherd", "Fearghas of the High Pass", "sky_island",
                    "Above the clouds, at first light, I saw land floating. Grass and heather on top, crystal glinting underneath.",
                    "I drew where it hangs. No ladder is tall enough; you will have to build your own way up.",
                    "Some say the standing stones up there were raised before the valley had a name."},
            {"Field Book of Corundum", "Isla MacLeod", "none",
                    "Corundum grows in the dark caves, clustered like frost. Fire it in the Rose Kiln and it turns to a blank runestone, smooth and waiting.",
                    "At the altar the stone takes a rune: shards for strength, glow dust for the lighter charms.",
                    "The great old coo of the meadows carries runes in its hide, they say. I would not try to collect them."},
            {"Second Ledger of the Currach Lass", "Morag Dunn", "sky_island",
                    "The tide carried me under an island in the sky. Its shadow went over the boat like a cloud with roots.",
                    "I copied its outline from the water. Climb high enough and you will find it again."},
            // v0.1.14: Dwarven City journals (only found in Dwarven City chests; see pickJournal)
            {"Tally of the Last Forgemaster", "Durran Coalhand", "dwarven_city",
                    "The kilns are banked and the lamps on the Marshdust line still burn. We leave the hall as it stands; no hand of ours will break what our fathers cut.",
                    "The treasury is sealed behind the slate door. Its lever sits where the forge-light never reaches.",
                    "Whoever finds this: the pale ones came up from below. Do not linger in the galleries after the lamps go dim."},
            {"Gallery Ledger, Fourth Level", "Brenna Stonesong", "dwarven_city",
                    "Eleven families on the fourth gallery. Water rations from the aqueduct, two measures a day until the channel flooded.",
                    "When the deep miners stopped answering the bell we sealed the lower stair. I drew the way to the vault on the last page, in case the rest of us do not come back for it."},
            {"Runes of the Grand Forge", "Ailig the Runewright", "dwarven_city",
                    "A Master Runestone wants three things: corundum fired true, a steady altar, and patience. We had all three, once.",
                    "The runic slate along the halls glows because each block was cut with a working in it. It will glow long after the last of us.",
                    "I hid the finest of my stones in the treasury. The map is on the next page; the guards are not."},
    };

    /** How many of {@link #JOURNALS} are the classic explorer journals (the rest are Dwarven City journals, v0.1.14). */
    static final int CLASSIC_JOURNALS = 5;

    /** A 1-based journal number for a chest of the given loot table: Dwarven City chests get Dwarven journals. */
    public static int pickJournal(String lootTable, java.util.Random rng) {
        boolean dwarven = lootTable != null && lootTable.startsWith("marshintine:dwarven");
        int n = dwarven ? JOURNALS.length - CLASSIC_JOURNALS : CLASSIC_JOURNALS;
        return (dwarven ? CLASSIC_JOURNALS : 0) + 1 + rng.nextInt(Math.max(1, n));
    }

    public static int journalCount() { return JOURNALS.length; }

    /** The k-th pre-written journal (1-based) as an unsaved book; treasure stamps are added by {@link #resolve}. */
    public static Book prewritten(int k) {
        String[] j = JOURNALS[Math.floorMod(k - 1, JOURNALS.length)];
        Book b = new Book();
        b.pages.clear();
        for (int i = 3; i < j.length; i++) b.pages.add(j[i]);
        b.title = j[0]; b.author = j[1]; b.signed = true;
        return b;
    }

    /** Treasure kind of the k-th journal. */
    public static String treasure(int k) { return JOURNALS[Math.floorMod(k - 1, JOURNALS.length)][2]; }

    /**
     * Turns a pre-written journal (negative tag) into a real book of this world, with its treasure map stamped near
     * (x, z). Returns the new book (already saved).
     */
    public static Book resolve(int tag, long worldSeed, int x, int z, MarshintineWorldgenSettings s) {
        int k = -tag;
        Book b = prewritten(k);
        b.id = newId(); maxIssued = b.id;
        String kind = treasure(k);
        int[] target = kind.equals("sky_island") ? nearestSkyIsland(worldSeed, x, z) : kind.equals("sea_temple") ? nearestSeaTemple(worldSeed, x, z, s)
                : kind.equals("dwarven_city") ? MarshintineDwarvenCity.nearestTreasury(worldSeed, x, z) : null;
        if (target != null) {
            Stamp st = new Stamp();
            st.cx = target[0]; st.cz = target[1]; st.step = 6;
            st.cells = s == null ? new byte[1024] : MarshintineMapData.generatedSnapshot(worldSeed, target[0], target[1], st.step, s);
            st.pins.add(new int[]{0, 0});
            st.label = (kind.equals("sky_island") ? "SKY ISLAND" : kind.equals("dwarven_city") ? "DWARVEN TREASURY  Y " + target[2] : "SEA TEMPLE") + "  X " + target[0] + "  Z " + target[1];
            b.pages.add("");
            b.stamps.put(b.pages.size() - 1, st);
        }
        save(b);
        return b;
    }

    public static int[] nearestSkyIsland(long seed, int x, int z) {
        int cell = MarshintineSkyIslandsGen.cellChunks(0) * 16;
        int gx = Math.floorDiv(x, cell), gz = Math.floorDiv(z, cell);
        int[] best = null; long bd = Long.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            MarshintineSkyIslandsGen.Island is = MarshintineSkyIslandsGen.islandForCell(seed, gx + dx, gz + dz, 0);
            long d = (long) (is.cx - x) * (is.cx - x) + (long) (is.cz - z) * (is.cz - z);
            if (d < bd) { bd = d; best = new int[]{is.cx, is.cz}; }
        }
        return best;
    }

    /** The nearest chunk within 64 chunks that the generator would give a ruined sea temple, as a block centre, or null. */
    public static int[] nearestSeaTemple(long seed, int x, int z, MarshintineWorldgenSettings s) {
        if (s == null) return null;
        int ccx = Math.floorDiv(x, 16), ccz = Math.floorDiv(z, 16);
        for (int r = 0; r <= 64; r++) {
            int[] best = null; long bd = Long.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                if (!MarshintineTerrainGen.seaTempleChunk(seed, ccx + dx, ccz + dz, s)) continue;
                long d = (long) dx * dx + (long) dz * dz;
                if (d < bd) { bd = d; best = new int[]{(ccx + dx) * 16 + 7, (ccz + dz) * 16 + 7}; }
            }
            if (best != null) return best;
        }
        return null;
    }
}
