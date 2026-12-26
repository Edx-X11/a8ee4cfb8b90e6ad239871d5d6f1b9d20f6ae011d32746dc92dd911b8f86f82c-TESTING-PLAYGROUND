package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.144 "Scrolls of the Realm": sealed scrolls found in chests in every dimension.
 *
 * <p>Two kinds, both written for the world they are found in:
 * <ul>
 *   <li><b>Explorer's charts</b>, like explorer maps: a note in the voice of the dimension and a drawn map of a real
 *       place nearby (an Old Keep, a sea temple, the Thorns, a Sky Crypt, a gate of the Ring...), an X on it, its
 *       name and its coordinates. The chart is drawn from the world's own terrain, so the land on it is the land
 *       you will walk over. Outside the Highlands it is drawn in that dimension's own colours: hollowstone over the
 *       void, isles over the cloud floor, the moor and its lochs, the iron sphere of the Nexus and its Ring.</li>
 *   <li><b>Lore scrolls</b>: two or three pages in the voice of the dimension (Highland travellers, cairn-singers of
 *       the Veil, Keepers of the Glass, Eonfolk skywrights, Ring surveyors), which speak of real places near where
 *       they were opened, in words rather than numbers.</li>
 * </ul>
 *
 * <p>A sealed scroll costs nothing to store: like the generated lore books ({@link MarshintineLoreGen}), it is one
 * negative stack tag. Its lore number uses family slot 5 of the second set of families (never used before), and
 * carries the dimension and the kind; the same tag in the same world always writes the same scroll. It is written
 * out ("the seal broken") the first time it is opened, at the place it is opened.
 */
public final class MarshintineLoreScrolls {
    private MarshintineLoreScrolls() {}

    public static final int FAMILY = 5;
    public static final int HIGHLANDS = 0, VEIL = 1, HOLLOW = 2, SKY = 3, NEXUS = 4;
    public static final String[] DIM_NAMES = {"the Highlands", "the Misty Veil", "the Hollow", "the Sky", "the Nexus"};
    /** Paper and ink dyes per dimension (indices into {@link MarshintineWriting#DYES}; -1 plain). */
    public static final int[] PAPER = {-1, 7, 6, 7, 5}, INK = {-1, 0, 7, 4, 6};
    /** The loot table of the Veil's cists: always holds a scroll. */
    public static final String CIST_LOOT = "marshintine:veil_cist";

    // ---- the tag -------------------------------------------------------------------------------------------------------------
    /** The lore number of a sealed scroll found in a chest slot. */
    public static int loreNumber(int dim, boolean chart, long worldSeed, int x, int y, int z, int slot) {
        long h = MarshintineOldKeeps.hash(worldSeed, x, (long) z * 4096 + y, 0x5C2011L + slot);
        int seed22 = (int) ((h >>> 9) & 0x3FFFFF);
        int payload = (seed22 << 4) | ((chart ? 1 : 0) << 3) | (Math.floorMod(dim, 8) & 7);
        return MarshintineLoreGen.EXT | (payload << 3) | FAMILY;
    }
    public static int tagFor(int dim, boolean chart, long worldSeed, int x, int y, int z, int slot) {
        return MarshintineLoreGen.tagFor(loreNumber(dim, chart, worldSeed, x, y, z, slot));
    }
    /** True for the tag of a sealed scroll. */
    public static boolean isSealed(int tag) {
        if (!MarshintineLoreGen.isGenerated(tag)) return false;
        int n = MarshintineLoreGen.loreNumberOf(tag);
        return n >= MarshintineLoreGen.EXT && (n & 7) == FAMILY;
    }
    static int payload(int lore) { return (lore & ~MarshintineLoreGen.EXT) >>> 3; }
    public static int dimOf(int tag) { return Math.min(NEXUS, payload(MarshintineLoreGen.loreNumberOf(tag)) & 7); }
    public static boolean isChart(int tag) { return ((payload(MarshintineLoreGen.loreNumberOf(tag)) >> 3) & 1) == 1; }

    /** The dimension a chest stands in, as a scroll dimension. */
    public static int scrollDim(int dimension) {
        return dimension == MarshintineMistyVeil.VEIL ? VEIL : dimension == MarshintineOldKeeps.HOLLOW ? HOLLOW
                : dimension == MarshintineSky.SKY ? SKY : dimension == MarshintineNexusHub.NEXUS ? NEXUS : HIGHLANDS;
    }

    // ---- map codes beyond the Highland ones (MarshintineMapData.COLORS 12..21) ---------------------------------------------
    public static final byte VOID = 12, STONE = 13, MOULD = 14, MOOR = 15, LOCH = 16, CLOUD = 17, ISLE = 18, IRON = 19, BRASS = 20, ASH = 21, PALE_INK = 22;

    // ---- places ----------------------------------------------------------------------------------------------------------
    /** A place a scroll can point to: its name, where it is (y = Integer.MIN_VALUE when it is not worth saying) and a line about it. */
    public record Place(String name, int x, int y, int z, String note) {}

    /** The real places of a dimension near (x, z), nearest first. */
    public static List<Place> placesNear(int dim, long seed, int x, int z, MarshintineWorldgenSettings s) {
        List<Place> out = new ArrayList<>();
        switch (dim) {
            case VEIL -> {
                out.add(new Place("THE GREAT CAIRN", MarshintineMistyVeil.CAIRN[0], MarshintineMistyVeil.GROUND + 2, MarshintineMistyVeil.CAIRN[1],
                        "A ring of megaliths round a stone dais. Something old sleeps under it, and it does not like to be woken."));
                out.add(new Place("THE GREAT LOCH", MarshintineMistyVeil.LOCH[0], Integer.MIN_VALUE, MarshintineMistyVeil.LOCH[1],
                        "Still silver water, deeper than it has any right to be."));
                if (cistsOn(s)) {
                    int gx = Math.floorDiv(x, CIST_CELL), gz = Math.floorDiv(z, CIST_CELL);
                    for (int i = -2; i <= 2; i++) for (int k = -2; k <= 2; k++) {
                        int[] c = cist(seed, gx + i, gz + k);
                        if (c != null && Math.hypot(c[0] - x, c[1] - z) > 12)
                            out.add(new Place("A SCRIBE'S CIST", c[0], c[2], c[1], "A little cairn of mossy stones with a lichen-lit marker beside it. Lift the capstone."));
                    }
                }
            }
            case HOLLOW -> {
                if (MarshintineHollowCathedral.on(s)) { MarshintineHollowCathedral.Site c = MarshintineHollowCathedral.site(seed);
                    out.add(new Place("THE HOLLOW CATHEDRAL", c.x(), c.y(), c.z(), "Its west front faces the void. The bells have not rung in a very long time.")); }
                if (MarshintineCapital.on(s)) { MarshintineCapital.Site c = MarshintineCapital.site(seed);
                    out.add(new Place("THE DROWNED CAPITAL", c.x(), c.y(), c.z(), "A whole city on a broken plinth. Cross the rifts by the stone bridges, not by jumping.")); }
                if (MarshintineHollowThorns.on(s)) { MarshintineHollowThorns.Cluster c = MarshintineHollowThorns.nearest(seed, x, z, 2);
                    if (c != null) out.add(new Place("THE THORNS", c.x(), c.y(), c.z(), "Black spikes round a knot of rock. A lamp burns in a chamber at its heart, and there is a chest beside it.")); }
                if (MarshintineHollowHelix.on(s)) { MarshintineHollowHelix.Helix c = MarshintineHollowHelix.nearest(seed, x, z, 2);
                    if (c != null) out.add(new Place("A VOID STRAND", c.x(), Integer.MIN_VALUE, c.z(), "Two strands winding down past the isles, with three stone fonts of still water in the middle.")); }
                out.add(new Place("THE HOME ISLAND", 0, MarshintineOldKeeps.HOLLOW_TOP, 0, "The gate home stands among six pillars and their lamps."));
            }
            case SKY -> {
                MarshintineSkyCrypts.Crypt best = null; double bd = Double.MAX_VALUE;
                for (MarshintineSky.Isle i : MarshintineSky.islesNear(seed, x - 900, z - 900, x + 900, z + 900)) {
                    MarshintineSkyCrypts.Crypt c = MarshintineSkyCrypts.crypt(i);
                    if (c == null) continue;
                    double d = Math.hypot(c.markX() - x, c.markZ() - z);
                    if (d > 12 && d < bd) { bd = d; best = c; }
                }
                if (best != null) out.add(new Place("A SKY CRYPT", best.markX(), best.markY(), best.markZ(), "A sealed tomb of the Eonfolk under the turf of its isle. The marker stone stands over the door."));
                MarshintineSkyDomes.Ring rb = null; bd = Double.MAX_VALUE;
                for (MarshintineSkyDomes.Ring r : MarshintineSkyDomes.ringsNear(seed, x - 900, z - 900, x + 900, z + 900)) {
                    double d = Math.hypot(r.x() - x, r.z() - z);
                    if (d > 12 && d < bd) { bd = d; rb = r; }
                }
                if (rb != null) out.add(new Place("A SKY OUTPOST", rb.x(), rb.y(), rb.z(), "A ring of glass domes with a keeper's outpost among them, and a chest the keeper left behind."));
                out.add(new Place("THE GATE ISLE", 0, Integer.MIN_VALUE, 0, "Where the Sky Gates bring you. Every road in the Sky starts there."));
            }
            case NEXUS -> {
                int base = MarshintineNexusHub.BASE;
                int[][] hatches = {{18, 0}, {0, 18}, {-18, 0}, {0, -18}};
                int[] hb = hatches[0];
                for (int[] h : hatches) if (Math.hypot(h[0] - x, h[1] - z) < Math.hypot(hb[0] - x, hb[1] - z)) hb = h;
                out.add(new Place("THE ARCHIVE OF THE NETWORK", hb[0], base + MarshintineNexusHub.ARCHIVE_FLOOR, hb[1],
                        "Under the Concourse floor. Go down the ladder hatch; the Elder Tomes are kept in the chests round the walls."));
                for (int k = 0; k < 12; k++) {
                    double a = k * Math.PI / 6;
                    String n = k == 11 ? "THE QUIET GATE" : "THE GATE TO " + MarshintineNexusHub.GATE_NAMES[k].toUpperCase(Locale.ROOT);
                    out.add(new Place(n, (int) Math.round(Math.cos(a) * MarshintineNexusHub.GATE_R), base, (int) Math.round(Math.sin(a) * MarshintineNexusHub.GATE_R),
                            k == MarshintineNexusHub.LIVE_GATE ? "The one gate on the Ring that still answers. It goes down to the Undercity."
                                    : k == 11 ? "No name is painted on it. Do not stand too long in front of it." : "Dead for now. Its far side sleeps."));
                }
                for (int k = 0; k < 12; k++) if (Math.floorMod(k * 7 + 3, 4) == 0) {
                    double a = k * Math.PI / 6 + Math.PI / 12;
                    out.add(new Place("A TRADER'S STALL", (int) Math.round(Math.cos(a) * 81), base + 1, (int) Math.round(Math.sin(a) * 81),
                            "A counter under a white canopy, midway between two gates. The trader left in a hurry."));
                }
            }
            default -> {
                if (MarshintineOldKeeps.on(s)) { MarshintineOldKeeps.Keep k = MarshintineOldKeeps.nearest(seed, x, z);
                    if (k != null) out.add(new Place("AN OLD KEEP", k.x(), k.gateY(), k.z(), "Its gate hall lies underground, with a library to the north and the cells to the south.")); }
                int[] t = MarshintineBooks.nearestSeaTemple(seed, x, z, s);
                if (t != null) out.add(new Place("A SUNKEN SEA TEMPLE", t[0], Integer.MIN_VALUE, t[1], "Under the waves. Bring something to breathe with."));
                int[] isl = MarshintineBooks.nearestSkyIsland(seed, x, z);
                if (isl != null) out.add(new Place("A SKY ISLAND", isl[0], Integer.MIN_VALUE, isl[1], "It floats high over the land. Look up, and build up."));
                int[] tr = MarshintineDwarvenCity.nearestTreasury(seed, x, z);
                if (tr != null) out.add(new Place("A DWARVEN TREASURY", tr[0], tr.length > 2 ? tr[2] : Integer.MIN_VALUE, tr[1], "Deep in the rock, at the heart of a dwarven city. Dig down."));
                if (MarshintineSkyGate.on(s)) {
                    int gx = Math.floorDiv(x, MarshintineSkyGate.CELL), gz = Math.floorDiv(z, MarshintineSkyGate.CELL);
                    for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                        MarshintineSkyGate.Site g = MarshintineSkyGate.site(seed, gx + i, gz + k, s);
                        if (g != null) out.add(new Place("A RUINED SKY GATE", g.x(), g.base(), g.z(), "A broken ring of stone. Mend it, and it opens onto the Sky."));
                    }
                }
                if (MarshintineShrines.on(s)) {
                    int gx = Math.floorDiv(x, MarshintineShrines.CELL), gz = Math.floorDiv(z, MarshintineShrines.CELL);
                    for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                        MarshintineShrines.Site g = MarshintineShrines.site(seed, gx + i, gz + k, s);
                        if (g != null) out.add(new Place("THE SHRINE OF " + MarshintineShrines.NAMES[g.god()], g.x(), g.base(), g.z(), "A wayside shrine. Leave a coin in the bowl, and the god may remember you."));
                    }
                }
            }
        }
        out.sort(Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.z() - z)));
        return out;
    }

    // ---- the Veil's cists (worldgen, v0.1.144, genVersion 168) -----------------------------------------------------------
    public static final int CIST_VERSION = 168, CIST_CELL = 112;
    public static boolean cistsOn(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= CIST_VERSION; }
    /** The cist of a Veil cell as {x, z, chest y}, or null (one cell in three has none; never in a loch or by the Great Cairn). */
    public static int[] cist(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed ^ 0xC157L, gx, gz, 7);
        if (Math.floorMod(h, 3) == 0) return null;
        int x = gx * CIST_CELL + 16 + (int) Math.floorMod(h >>> 8, CIST_CELL - 32), z = gz * CIST_CELL + 16 + (int) Math.floorMod(h >>> 24, CIST_CELL - 32);
        if (Math.hypot(x - MarshintineMistyVeil.CAIRN[0], z - MarshintineMistyVeil.CAIRN[1]) < MarshintineMistyVeil.CAIRN_R + 20) return null;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (MarshintineMistyVeil.loch(seed, x + dx, z + dz)) return null;
        return new int[]{x, z, MarshintineMistyVeil.height(seed, x, z) + 1};
    }

    /** Builds the parts of any cist that fall in this Veil chunk: a little cairn of mossy stones over a chest, a capstone, and a lichen-lit marker stone. */
    public static void buildCists(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s) {
        if (!cistsOn(s)) return;
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int gx = Math.floorDiv(bx - 4, CIST_CELL); gx <= Math.floorDiv(bx + 19, CIST_CELL); gx++)
            for (int gz = Math.floorDiv(bz - 4, CIST_CELL); gz <= Math.floorDiv(bz + 19, CIST_CELL); gz++) {
                int[] t = cist(seed, gx, gz);
                if (t == null) continue;
                int y = t[2];
                for (int dx = -1; dx <= 3; dx++) for (int dz = -1; dz <= 1; dz++) {
                    int x = t[0] + dx, z = t[1] + dz, lx = x - bx, lz = z - bz;
                    if (lx < 0 || lz < 0 || lx > 15 || lz > 15) continue;
                    if (dx == 3) {   // the marker stone
                        if (dz != 0) continue;
                        for (int yy = MarshintineMistyVeil.height(seed, x, z) + 1; yy <= y + 2; yy++) c.set(lx, yy, lz, CIST_STANDING);
                        c.set(lx, y + 3, lz, CIST_LICHEN);
                        continue;
                    }
                    if (dx == 2) continue;
                    for (int yy = MarshintineMistyVeil.height(seed, x, z) + 1; yy < y; yy++) c.set(lx, yy, lz, CIST_COBBLE);   // level footing
                    if (dx == 0 && dz == 0) {
                        c.set(lx, y, lz, CIST_CHEST);
                        MarshintineLootEngine.registerLootChest(x, y, z, CIST_LOOT);
                        c.set(lx, y + 1, lz, CIST_COBBLE);   // the capstone
                        c.set(lx, y + 2, lz, CIST_MOSSY);
                    } else {
                        c.set(lx, y, lz, (dx + dz) % 2 == 0 ? CIST_MOSSY : CIST_COBBLE);
                        if (dx == 0 || dz == 0) c.set(lx, y + 1, lz, CIST_MOSSY);
                    }
                }
            }
    }
    static final byte CIST_COBBLE = (byte) 171, CIST_MOSSY = (byte) 172, CIST_STANDING = (byte) 255, CIST_LICHEN = 95, CIST_CHEST = 14;

    // ---- writing a scroll ------------------------------------------------------------------------------------------------
    /** Breaks the seal: writes the scroll for a tag, opened at (x, z). */
    public static MarshintineBooks.Book write(int tag, long worldSeed, int x, int z, MarshintineWorldgenSettings s) {
        int dim = dimOf(tag);
        boolean chart = isChart(tag);
        int lore = MarshintineLoreGen.loreNumberOf(tag);
        Random r = new Random(lore * 0x9E3779B97F4A7C15L ^ worldSeed ^ 0x5C2011L);
        MarshintineBooks.Book b = new MarshintineBooks.Book();
        b.pages.clear();
        b.signed = true; b.kind = 1;
        b.paper = PAPER[dim]; b.ink = INK[dim];
        b.author = author(r, dim);
        List<Place> places = placesNear(dim, worldSeed, x, z, s);
        if (chart && !places.isEmpty()) {
            Place p = places.get(Math.min(places.size() - 1, r.nextInt(Math.min(3, places.size()))));   // one of the nearest three
            b.title = chartTitle(p.name());
            b.pages.add(MarshintineLoreGen.clip(chartNote(r, dim, p, x, z), MarshintineBooks.MAX_PAGE_CHARS));
            MarshintineBooks.Stamp st = new MarshintineBooks.Stamp();
            int d = (int) Math.round(Math.hypot(p.x() - x, p.z() - z));
            st.step = Math.max(dim == NEXUS ? 6 : 4, Math.min(32, (int) Math.ceil(d / 13.0)));
            st.cx = p.x(); st.cz = p.z();
            st.cells = snapshot(dim, worldSeed, p.x(), p.z(), st.step, s);
            trail(st, x, z);
            st.pins.add(new int[]{0, 0});
            String coords = "X " + p.x() + (p.y() != Integer.MIN_VALUE ? "  Y " + p.y() : "") + "  Z " + p.z();
            st.label = (p.name() + "  " + coords).length() <= LABEL_MAX ? p.name() + "  " + coords : coords;   // the name is on the first page anyway
            b.pages.add("X marks the place. The dotted line runs from where this chart was opened.");
            b.stamps.put(b.pages.size() - 1, st);
        } else {
            b.title = MarshintineLoreGen.clip(pick(r, TITLES[dim]), MarshintineBooks.MAX_TITLE);
            int pages = 2 + r.nextInt(2);
            for (int i = 0; i < pages; i++) {
                String page;
                if (i == 0) page = pick(r, OPEN[dim]);
                else if (i == 1 && !places.isEmpty()) {
                    Place p = places.get(r.nextInt(Math.min(3, places.size())));
                    page = MarshintineLoreGen.cap(pick(r, NEAR[dim]).replace("{PLACE}", inSentence(p.name()))
                            .replace("{WAY}", roughWay(p.x() - x, p.z() - z)));
                    if (page.length() + 1 + p.note().length() <= MarshintineBooks.MAX_PAGE_CHARS) page += " " + p.note();
                } else page = pick(r, CLOSE[dim]);
                b.pages.add(MarshintineLoreGen.clip(page, MarshintineBooks.MAX_PAGE_CHARS));
            }
        }
        return b;
    }

    /** A chart's title that fits whole: "Chart: Old Keep", else the place's own name, else "Explorer's Chart". Never cut mid-phrase. */
    static String chartTitle(String name) {
        String bare = titleCase(name).replaceFirst("^(A|An|The) ", "");
        if (("Chart: " + bare).length() <= MarshintineBooks.MAX_TITLE) return "Chart: " + bare;
        return bare.length() <= MarshintineBooks.MAX_TITLE ? bare : "Explorer's Chart";
    }

    /** A place's name in the middle of a sentence: "the Hollow Cathedral", "a Sky Crypt". */
    static String inSentence(String name) {
        String t = titleCase(name);
        for (String a : new String[]{"A ", "An ", "The "}) if (t.startsWith(a)) return a.toLowerCase(Locale.ROOT) + t.substring(a.length());
        return t;
    }

    /** The longest chart label that fits under the map on a scroll. */
    public static final int LABEL_MAX = 36;

    /** The note on a chart's first page: where the place is from where it was opened, in the dimension's voice. */
    static String chartNote(Random r, int dim, Place p, int x, int z) {
        double dx = p.x() - x, dz = p.z() - z, d = Math.hypot(dx, dz);
        String where = d < 24 ? "right here, near enough to throw a stone at" : paces(d) + " " + compass(dx, dz) + " of where you broke the seal";
        String core = titleCase(p.name()) + " lies " + where + ". " + p.note(), full = pick(r, CHART_OPEN[dim]) + " " + core;
        return full.length() <= MarshintineBooks.MAX_PAGE_CHARS ? full : core;   // the place matters more than the flourish
    }

    static String paces(double d) {
        long n = Math.round(d / 10.0) * 10;
        return n + " paces";
    }

    /** "north-east" etc.: 0 = north (-z), clockwise. */
    public static String compass(double dx, double dz) {
        String[] dirs = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        double ang = Math.toDegrees(Math.atan2(dx, -dz));
        return dirs[(int) Math.floorMod(Math.round(ang / 45.0), 8)];
    }
    static String roughWay(double dx, double dz) {
        double d = Math.hypot(dx, dz);
        return (d < 80 ? "close by, to the " : d < 400 ? "a fair walk to the " : "far off to the ") + compass(dx, dz);
    }

    static String titleCase(String s) {
        StringBuilder b = new StringBuilder();
        boolean up = true;
        for (char c : s.toLowerCase(Locale.ROOT).toCharArray()) { b.append(up ? Character.toUpperCase(c) : c); up = c == ' ' || c == '-'; }
        return b.toString().replace(" Of ", " of ").replace(" The ", " the ").replace(" To ", " to ");
    }

    static String author(Random r, int dim) {
        return switch (dim) {
            case VEIL -> pick(r, new String[]{"A cairn-singer", "The last piper of the Veil", "A drover lost in the haar", "Someone who stayed too long"});
            case HOLLOW -> pick(r, new String[]{"A Keeper of the Glass", "Brother Ansgar of the Cathedral", "A rope-walker", "The Keepers' second archivist"});
            case SKY -> pick(r, new String[]{"An Eonfolk skywright", "A cloud-shepherd", "Wing-sister Ilse", "A crypt-warden of Eon"});
            case NEXUS -> "Ring Surveyor No. " + (2 + r.nextInt(40));
            default -> pick(r, MarshintineLoreGen.FIRST) + " " + pick(r, MarshintineLoreGen.SURNAME);
        };
    }

    // ---- drawing a chart ---------------------------------------------------------------------------------------------------
    /** A 32 x 32 chart around (cx, cz), one cell per {@code step} blocks, in the dimension's colours. */
    public static byte[] snapshot(int dim, long seed, int cx, int cz, int step, MarshintineWorldgenSettings s) {
        if (dim == HIGHLANDS) return s == null ? new byte[1024] : MarshintineMapData.generatedSnapshot(seed, cx, cz, step, s);
        byte[] out = new byte[1024];
        boolean capital = dim == HOLLOW && MarshintineCapital.on(s), cathedral = dim == HOLLOW && MarshintineHollowCathedral.on(s);
        MarshintineHollowThorns.Cluster thorns = dim == HOLLOW && MarshintineHollowThorns.on(s) ? MarshintineHollowThorns.nearest(seed, cx, cz, 2) : null;
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            int wx = cx + (x - 16) * step, wz = cz + (y - 16) * step;
            out[y * 32 + x] = switch (dim) {
                case VEIL -> MarshintineMistyVeil.loch(seed, wx, wz) ? LOCH
                        : Math.hypot(wx - MarshintineMistyVeil.CAIRN[0], wz - MarshintineMistyVeil.CAIRN[1]) < MarshintineMistyVeil.CAIRN_R ? MarshintineMapData.ROCK
                        : MarshintineMistyVeil.height(seed, wx, wz) > MarshintineMistyVeil.GROUND + 4 ? MarshintineMapData.GRASS_HIGH : MOOR;
                case HOLLOW -> {
                    int[] col = MarshintineHollowBiomes.column(seed, wx, wz);
                    if (col == null && capital && MarshintineCapital.inCity(seed, wx, wz)) yield STONE;   // the Drowned Capital's plinth
                    if (col == null && cathedral && MarshintineHollowCathedral.onGrounds(seed, wx, wz)) yield STONE;   // the Cathedral's rock
                    if (col == null && thorns != null && Math.hypot(wx - thorns.x(), wz - thorns.z()) <= thorns.coreR() + 2) yield MarshintineMapData.ROCK;   // the Thorns' knot
                    yield col == null ? VOID : col[2] == 1 ? ASH : col[2] == 2 ? MarshintineMapData.ROCK : col[2] == 0 ? MOULD : STONE;
                }
                case SKY -> MarshintineSky.topAt(seed, wx, wz) == Integer.MIN_VALUE ? CLOUD : ISLE;
                default -> nexusCell(wx, wz);
            };
        }
        return out;
    }

    /** The Nexus seen from above: the iron sphere, its brass belt, the bridges, the Ring of Gates and the gates themselves. */
    static byte nexusCell(int x, int z) {
        double r = Math.hypot(x + 0.5, z + 0.5), a = Math.atan2(z + 0.5, x + 0.5);
        double sec = Math.PI / 6, off = Math.abs(Math.IEEEremainder(a, sec)) * r;   // distance from the nearest gate line
        if (r <= MarshintineNexusHub.R) return IRON;
        if (r <= MarshintineNexusHub.BELT + 2) return BRASS;
        if (r >= MarshintineNexusHub.RING_IN && r <= MarshintineNexusHub.RING_OUT) return off < 4 && r >= MarshintineNexusHub.GATE_R - 2 ? BRASS : IRON;
        if (r < MarshintineNexusHub.RING_IN && off < 2.5) return BRASS;   // the twelve bridges
        return VOID;
    }

    /** Inks a dotted line on a chart from the place it was opened (x, z) towards the X, where it falls on the chart. */
    static void trail(MarshintineBooks.Stamp st, int x, int z) {
        double sx = 16 + (x - st.cx) / (double) st.step, sz = 16 + (z - st.cz) / (double) st.step;
        int n = (int) Math.ceil(Math.hypot(sx - 16, sz - 16));
        for (int i = 1; i < n; i += 2) {
            double t = i / (double) n;
            int cx = (int) Math.floor(sx + (16 - sx) * t), cz = (int) Math.floor(sz + (16 - sz) * t);
            if (cx < 0 || cz < 0 || cx >= 32 || cz >= 32 || (Math.abs(cx - 16) <= 1 && Math.abs(cz - 16) <= 1)) continue;
            st.cells[cz * 32 + cx] = ink(st.cells[cz * 32 + cx]);
        }
        int ox = (int) Math.floor(sx), oz = (int) Math.floor(sz);
        if (ox >= 0 && oz >= 0 && ox < 32 && oz < 32) st.cells[oz * 32 + ox] = ink(st.cells[oz * 32 + ox]);
    }

    /** Dark ink on light ground, pale ink on the dark ground (the void, Nexus iron, deep water). */
    static byte ink(byte under) { return under == VOID || under == IRON || under == MarshintineMapData.DEEP ? PALE_INK : (byte) MarshintineMapData.COAST_INK; }

    static String pick(Random r, String[] a) { return a[r.nextInt(a.length)]; }

    // ---- the words (all our own) ----------------------------------------------------------------------------------------
    static final String[][] CHART_OPEN = {
            {"Drawn from my own feet, so trust it.", "I paced this out twice, the second time sober.", "For whoever finds this before the rain does:",
                    "My grandfather drew the first of these. This is the copy.", "Keep to the high ground and you will not go far wrong."},
            {"The haar lifts for an hour at dusk. Walk then.", "I followed the lichen-lights and drew what they showed me.",
                    "The stones moved while I drew them. Not much. Enough.", "Sing as you walk, so the moor knows you are not lost."},
            {"Count the isles, not the steps; steps lie in the Hollow.", "Charted from the rope-bridges, with a lamp and a steady hand.",
                    "The Keepers forbid these charts. That is why I made one.", "The void below has no bottom that anyone has found. Mind it."},
            {"Drawn from the wing, over the cloud floor.", "The isles drift, but not as much as they say.", "A skywright's chart, given freely.",
                    "Follow the warm wind, then read on."},
            {"Survey of the Ring, filed in triplicate, one copy lost.", "Official route, for the use of travellers and Ring staff only.",
                    "This survey supersedes all earlier surveys.", "Please return this chart to the Concourse desk when finished."},
    };
    static final String[][] TITLES = {
            {"A Drover's Notes", "Letters Never Sent", "What the Peat Remembers", "On the Old Roads", "A Shepherd's Almanac", "Rain and Stone"},
            {"Songs for the Haar", "The Cairn-Singer's Leaf", "Below the White", "Lament for the Pipes", "Where the Lichen Lights"},
            {"Litany of the Glass", "The Rope-Walker's Ledger", "Notes from the Underside", "A Keeper Doubts", "What Hangs Below"},
            {"Eon's Long Afternoon", "The Skywright's Primer", "Hymn of the Cloud Floor", "Crypt-Warden's Watch", "Of Wings and Weather"},
            {"Ring Staff Bulletin", "Notice to Travellers", "Survey Annex, Unfiled", "Concourse Lost Property", "Gatekeepers' Minutes"},
    };
    static final String[][] OPEN = {
            {"The road west was washed out again, so I took the hill path, and that is how I came to be writing this by a fire that will not stay lit.",
                    "My mother said never to sleep in a ruin. I am sleeping in a ruin. I will tell her if I see her again.",
                    "Three days of rain, one day of midges, and today the sun, which feels like a trick.",
                    "Whoever keeps this chest: I took two copper and left this scroll. I think that is fair."},
            {"There is no sun in the Veil, only a brightness behind the white, and it never moves.",
                    "The moor is quiet in a way the Highlands never are. Even the wind waits to be spoken to.",
                    "I came through the stones to find my brother. I found his pipes, and nothing else.",
                    "The haar has a taste here, like cold iron and old smoke."},
            {"We hang over nothing. Every morning I check the rope, and every morning it holds, and still I check it.",
                    "The Keepers say the Glass remembers everything that falls past it. I hope it forgets me.",
                    "The mould on the isles glows faintly when nobody is looking. I have tried looking quickly. It knows.",
                    "Brother Ansgar says the Cathedral was built upside down, and righted itself. He says a great many things."},
            {"Above the clouds the afternoon never ends. I have stopped counting days and started counting meals.",
                    "Eon built the crypts so the dead could see the sun forever. It seemed kind once.",
                    "The isles drift a hand's width a year. My grandmother's isle was once in sight of the Gate.",
                    "The crokelins are singing again, which means rain below and none for us."},
            {"NOTICE: The Concourse clock is correct. Do not adjust the Concourse clock.",
                    "Bulletin, Ring staff only: gate inspections continue on the usual rota, though nothing answers but the Undercity line.",
                    "Lost on the Ring: one brass key, one umbrella, one sense of direction. Enquire at the Concourse desk.",
                    "The Network once carried a hundred thousand travellers a day. Today the survey counted one, and it was the surveyor."},
    };
    static final String[][] NEAR = {
            {"There is {PLACE} {WAY}, I am told, though I have not gone myself.", "Someone at the inn swore by {PLACE}, {WAY}.",
                    "If you have the legs for it, {PLACE} is {WAY}."},
            {"The singers speak of {PLACE}, {WAY}.", "Walk with the stones on your left and you come to {PLACE}, {WAY}.", "{PLACE} lies {WAY}, if the haar lets you find it."},
            {"The Keepers' charts mark {PLACE}, {WAY}.", "From the last bridge I could see {PLACE}, {WAY}.", "Ansgar went to {PLACE}, {WAY}, and came back quieter."},
            {"From the wing you can see {PLACE}, {WAY}.", "The skywrights still visit {PLACE}, {WAY}.", "My mother was born near {PLACE}, {WAY}."},
            {"Travellers are reminded that {PLACE} is {WAY}.", "Staff are asked to keep clear of {PLACE}, {WAY}.", "The survey places {PLACE} {WAY}."},
    };
    static final String[][] CLOSE = {
            {"If you read this, light a fire for me, and keep it lit longer than I could.", "The rest of the page is a list of sheep, all named.",
                    "I am going on in the morning. If you find the rest of my papers, burn the poems.", "Written by a fire that went out at the end of this line."},
            {"When the pipes play by themselves, do not follow the tune.", "I am going back through the stones. Or I am staying. The ink has run here.",
                    "Leave the cairns as you find them. Every stone is somebody's.", "The page ends in a verse of a song nobody sings any more."},
            {"If the rope goes slack, do not look down. Look for the next isle.", "The last lines are scratched out so hard the scroll is torn.",
                    "The Glass hums tonight. The Keepers will not say why.", "Signed with a thumbprint in grey dust."},
            {"May your wings hold and your isle stay near.", "Under the last line, a little drawing of a bird with a key in its beak.",
                    "If you find a crypt open, close it. Some of them were closed for a reason.", "The ink here is blue as the deep sky, and still a little wet."},
            {"This notice will remain in force until further notice.", "Ring staff are thanked for their patience. The Network will resume shortly.",
                    "Please do not feed the void.", "Stamped twice in brass ink: RECEIVED, and underneath it, FORGOTTEN."},
    };
}
