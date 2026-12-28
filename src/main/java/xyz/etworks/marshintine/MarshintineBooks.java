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
        /** v0.1.143: 0 a book, 1 a scroll; the dyed page colour and ink colour (indices into MarshintineWriting.DYES, -1 plain). */
        public int kind = 0, paper = -1, ink = -1;
        /** v0.1.154: a banner bound into the book (its design tag + 1; 0 none), shown down the pages' outer margins. */
        public int banner = 0;
        public final List<String> pages = new ArrayList<>(List.of(""));
        public final Map<Integer, Stamp> stamps = new HashMap<>();
    }

    static Path dir;

    /** The books folder of the open world ({@code null} = none). */
    public static void open(Path realmDir) { dir = realmDir == null ? null : MarshintineRealmLayout.dataDir(realmDir).resolve("books"); }   /* v0.1.174 data/books */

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
        if (b.kind != 0) sb.append("kind=").append(b.kind).append('\n');   // v0.1.143 (optional: older books read as plain books)
        if (b.paper >= 0) sb.append("paper=").append(b.paper).append('\n');
        if (b.ink >= 0) sb.append("ink=").append(b.ink).append('\n');
        if (b.banner > 0) sb.append("banner=").append(b.banner).append('\n');   /* v0.1.154 */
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
                    case "kind" -> b.kind = Integer.parseInt(v.trim()) == 1 ? 1 : 0;
                    case "paper" -> b.paper = MarshintineWriting.validDye(Integer.parseInt(v.trim()));
                    case "ink" -> b.ink = MarshintineWriting.validDye(Integer.parseInt(v.trim()));
                    case "banner" -> b.banner = Math.max(0, Integer.parseInt(v.trim()));   /* v0.1.154 */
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
            {"The Currach Lass Ledger", "Morag Dunn", "sea_temple",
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
            {"Currach Lass Ledger II", "Morag Dunn", "sky_island",
                    "The tide carried me under an island in the sky. Its shadow went over the boat like a cloud with roots.",
                    "I copied its outline from the water. Climb high enough and you will find it again."},
            // v0.1.14: Dwarven City journals (only found in Dwarven City chests; see pickJournal)
            {"The Last Forgemaster", "Durran Coalhand", "dwarven_city",
                    "The kilns are banked and the lamps on the Marshdust line still burn. We leave the hall as it stands; no hand of ours will break what our fathers cut.",
                    "The treasury is sealed behind the slate door. Its lever sits where the forge-light never reaches.",
                    "Whoever finds this: the pale ones came up from below. Do not linger in the galleries after the lamps go dim."},
            {"Fourth Gallery Ledger", "Brenna Stonesong", "dwarven_city",
                    "Eleven families on the fourth gallery. Water rations from the aqueduct, two measures a day until the channel flooded.",
                    "When the deep miners stopped answering the bell we sealed the lower stair. I drew the way to the vault on the last page, in case the rest of us do not come back for it."},
            {"Runes of the Grand Forge", "Ailig the Runewright", "dwarven_city",
                    "A Master Runestone wants three things: corundum fired true, a steady altar, and patience. We had all three, once.",
                    "The runic slate along the halls glows because each block was cut with a working in it. It will glow long after the last of us.",
                    "I hid the finest of my stones in the treasury. The map is on the next page; the guards are not."},
            // ---- v0.1.39: books of lore and riddles, each family found only in its own kind of place (see FAMILY) ----
            // the Hollow Cathedral
            {"Vespers, the Last Office", "The Sexton", "none",
                    "Ring once for the living. Ring twice for the drowned. Ring three times, and something in the crypt sits up to listen.",
                    "I have stopped the bell's tongue with cloth. It rings anyway. You will hear it from far across the dark before you see a single spire.",
                    "Do not open the box at the east end of the undercroft. Or open it, and do not stop to read what is written on the tombs."},
            {"Hymnal, Water-Stained", "No name on the flyleaf", "none",
                    "Glass of ember, glass of night, glass of the honey lamp: three colours, and none of them day.",
                    "Two of the night make violet. The red is ground from roses. The gold is carried up from under the isles, where the shards grow.",
                    "The last verse has been scratched out so hard the page is torn. Only one line is left: and the choir sang on without us."},
            {"The Mason's Tally", "Cuthbert Lyle, Master Mason", "none",
                    "Four hollow bricks, dressed square, make the pale stone. Four pale stones, carved, make the lace that hangs in the windows.",
                    "Pale stone and bone, laid crosswise, make the floor the priests walked. Three slates in a row make the scales of the roof.",
                    "We built it upside down first, in the rock, and only then the right way up. The crypt is the first cathedral. The rest is its shadow."},
            {"Choirmaster's Complaint", "Brother Anselm", "none",
                    "He would not let the singing stop. When the living stopped coming he taught the dead to keep time instead.",
                    "Four voices, never more; the fifth always falls apart. He holds his lantern out as if the dark owed him something.",
                    "If you mean to end him, end him quickly. He grows no stronger, but the choir grows no smaller while he stands."},
            {"A Letter Never Sent", "Elinor", "none",
                    "My dear, the north spire fell in the night, and there was no wind. In the morning the stones lay in a line, as if they had walked.",
                    "I count the stars through the hole in the nave roof. There are fewer every year, or the hole is getting smaller. I cannot tell which.",
                    "I will come home when the bell stops. Do not wait up."},
            {"Psalm Without Numbers", "Unsigned", "none",
                    "Who keeps the gate keeps nothing. Who keeps the nothing keeps the gate.",
                    "The rose has twelve petals and a heart that burns. The rose has sixteen petals and a heart that burns. Both roses are the same rose.",
                    "Turn the page.",
                    "The page has turned you."},
            // the Hollow's ruins and derelict airships
            {"Log of the Gloaming Wren", "Captain Isa Calder", "none",
                    "Lost the north on the second day. There is no north in the Hollow, only the bell. Steer by the bell.",
                    "The hull groans near the basalt; the spires are warm to the touch. Took on gloamite from under an isle. It lights the hold like a hearth.",
                    "If this book is found and I am not: the Wright's Bench still works. Two blueprints and the will to leave."},
            {"Spore Notes", "Dr Alasdair Rennie", "none",
                    "The grey veins in the mould are listening. Break stone near them, or run, and the crawlers come. Walk softly. Dig softer.",
                    "Voidglass over a torch makes a lamp that never asks for oil. Three hanging roots, one above another, will hold a careful climber.",
                    "Specimen 14 is still moving in its jar. I have stopped labelling them."},
            {"The Warden's Riddle", "Unknown", "none",
                    "I have a crown and no head. I have an eye and no face. I stand where you arrive and I do not let you leave.",
                    "Answer: you already know. Everyone who comes through the gate meets me first.",
                    "Strike low when I lunge. I am slow to turn."},
            {"Ashen Hymn", "No name", "none",
                    "In the grey place nothing sings. Even the crackle holds its breath.",
                    "Count the isles of the Hollow by their colours: mould, spore, cap, bone, spire, crystal, ash, root and moss. Walk all nine and the Hollow will know your name."},
            // the Old Keeps
            {"The Gatekeeper's Primer", "Librarian of the Keep", "none",
                    "A void eye in every socket of the frame. When the twelfth is seated, the dark opens, and the air that comes through smells of mould.",
                    "Beyond the gate lies the Hollow: isles in the void and no sky at all. Far out from the gate, at {CATHEDRAL}, a bell still rings.",
                    "A Wayfinder will find what the Hollow hides. Make it from a void eye ringed with cobalt."},
            {"Scratched on a Cell Wall", "A prisoner", "none",
                    "Day 40. The pale ones walk when the lamps go out.",
                    "Day 41. The lamps went out.",
                    "Day 4"},
            {"Unwise Stars", "Keeper Moira Lindsay", "none",
                    "The keeps were not built to keep anyone out. Read the walls again: every arrow slit points inward.",
                    "Below the store there is a stair below the stair. I have not gone down it. I have heard it come up."},
            // the abandoned villages
            {"Kirk Register", "The Minister", "none",
                    "No births this year. No deaths either. Only leavings: the Frasers, the Munros, the widow at the ford.",
                    "On still nights we hear a bell that is not ours. Ours has no tongue; we took it out when the trouble began.",
                    "Whoever reads this, the last door on the left was never ours to lock."},
            {"The Housekeeper's Book", "Agnes Rait", "none",
                    "For the ceilidh cake: milk, sugar, an egg and wheat. For the guest who will not leave: salt on the sill.",
                    "Whoever lives here next: the cellar stays shut. It is not empty, and it is not hungry, and those are not the same thing."},
            // the deep mines and the complex
            {"Shift Notes", "Foreman Dougal Bain", "none",
                    "Mind the pale miner. He hears your boots within sixteen paces and your pick within twenty-four. Creep, and he hears nothing at all.",
                    "Lost two lamps and a pony in the spider gallery. Bring a sword and leave the lamps.",
                    "The deeper levels are warmer than they ought to be. The stone hums. Nobody is down there. Somebody is down there."},
            {"Chalk on a Slate", "No name", "none",
                    "Down twenty. Down forty. Down sixty. The stone goes on.",
                    "Down a hundred. Water. Down two hundred. Light, where no light should be. The dwarves were here first.",
                    "I am going back up."},
            // the sky islands and watchtowers
            {"Weather Book, High Pass", "Fearghas of the High Pass", "none",
                    "Lightning loves the tallest thing on the hill. Put up a rod and keep your own head lower than it.",
                    "Above the clouds the wind is honest. A glider will hold you for a long while; a skiff will hold you for longer, if you can bear the noise.",
                    "The citadels in the sky were built by someone who expected to be attacked from below."},
            // v0.1.50: the Drowned Capital
            {"The Census of Ardcraig", "Court Clerk Una Calder", "none",
                    "Households counted this year: four hundred and twelve. Lamps lit each night: nine hundred. Gates: four. Regents: one.",
                    "The Regent has asked for the census again. Households counted: four hundred and twelve. Then the same count the next morning, and none of them had left.",
                    "The Regent has asked a third time. I have stopped counting the people. I count the doors that are still shut."},
            {"Lamplighter's Round", "Torquil the Lamplighter", "none",
                    "North gate to the fountain square, the square to the palace stair, the stair to the spire. Two hundred lamps before the bell.",
                    "Tonight the lamps would not take. I struck the flint till my hands bled. Behind me, the ones I had lit went out one by one.",
                    "If you find my pole, leave it. Light nothing in this city. It notices."},
            {"The Last Decree", "Herald of the Regent", "none",
                    "By order of the Regent: the gates shall be opened to the dark, that Ardcraig may stand above every other city and never fall.",
                    "By order of the Regent: none shall leave. The rifts are a blessing. The quiet is a blessing.",
                    "By order of the Regent: the throne room is closed. The Regent will see no one. The Regent will see everyone, in time."},
            // v0.1.61: the Shattered Echo
            {"Rule of the House", "Abbess Morag Sinclair", "none",
                    "We are a house of listening. We read by day and by night we sing, low, down into the rock, and we write down what the rock sings back.",
                    "No sister shall sing alone. No sister shall sing louder than the one beside her. No sister shall answer, whatever she hears.",
                    "The lava behind the glass is our lamp and our warning. If the windows ever go dark, leave the books. Leave by the west door."},
            {"Catalogue, Shelf Nine", "Archivist Lachlan Reid", "none",
                    "Shelf nine: the echoes, as written down. Volume one, the first year: wind, water, the hum of the stone. Volume two: footsteps.",
                    "Volume three: our own hymns, sung back a day late. Volume four: our hymns, sung back a day early.",
                    "Volume five is blank. Volume six is blank. Volume seven is in my hand, and I have not written it yet, and it is full."},
            {"The Answer", "No name", "none",
                    "Last night the whole choir sang, all of us, as loud as we could, because the Abbess said we must know.",
                    "It answered. Not an echo. An answer. The vault cracked from end to end and the shelves came down like trees.",
                    "I am writing this in the corridor. Behind me it is singing our hymn, in all our voices, and one more."},
            // v0.1.63: the Keepers of the Glass
            {"Seeding Plan", "Glasswright Isla Munro", "none",
                    "Nine gardens set adrift in the Hollow, where the dark is wide. Nine more sunk in the rock, where the dark is close. Each kept from the same seed vault.",
                    "If the void gardens fail, the deep ones remember. If the deep ones fail, look up. One set must always be living.",
                    "The spheres are glass on hollowstone, the same in both places, so that whoever finds one knows the other."},
            {"On NeroStone", "Keeper of the Lamps", "none",
                    "We cannot carry the sun down a thousand blocks. So we made one: rose gold round a crystal lamp, coaxed until it learned the sky.",
                    "It keeps the hours. At noon it blazes; at dusk it goes gold; at night it sleeps. The sheep cannot tell the difference.",
                    "One stone lights a well. A ceiling of them lights a meadow. Set them four apart."},
            {"The Last Keeper", "No name", "none",
                    "The others have gone up. The work is done, they said: the gardens will keep themselves now.",
                    "I stayed for the lambing. Then for the heather. Then because the loch was so still that I could see the false sun in it.",
                    "If you are reading this, I went up at last. Mind the bridge. Close the door. Count the sheep."},
            {"A Traveler's Handbook", "Lady A", "none",   // v0.1.75: from the original Marshintine campaign
                    "Welcome to Marshintine. Whether you are here to explore, to trade or only passing through, this little book covers what you will want to know to get by.",
                    "THE LANDS. The mainland holds everything from glens and forests to bogs and mountains. Off the warm coasts lie the Lopan Isles: quiet, kindly people, and hot springs that mend you while you soak.",
                    "Seek the Fountain of Elders on Lopan. A vial of its water is rare and dear, a couple of silver coins a bottle, and it heals you whole.",
                    "The BurTINAIN Delta is foggy and full of strange creatures. Ghostly things rise in the haar, but they shun living plants: carry some flowers or saplings and they will keep their distance.",
                    "The Badlands are a wasteland of banded mesas, with magic left over from the war and monsters that walk even by day. Best avoided unless you are experienced.",
                    "MONEY. Four kinds of coin are used. Platinum Crowns are very rare. Then Gold Plated and Silver Plated Copper, then Copper Coins and Half Coppers for every day. Always carry some copper: many small places take nothing bigger.",
                    "Coins change at any crafting table: two Half Coppers to a Copper, nine of a coin to one of the next. The economy is still shaky after the last big war, so prices change fast.",
                    "GODS. Ten gods are worshipped everywhere, and their shrines stand by the roads: a paved court, four lanterns and a bowl on a carved stone. Farmers, mages and warriors each have their patrons.",
                    "Aodh keeps the hearth, Brigh the furrow, Caol the tides, Daire the deer. Eilid weaves, Fearghal guards the blade, Gormal the stone, Luth the wind. Morag is mother of the mist; Sith is the quiet.",
                    "Lay a coin in a shrine's bowl and its god may bless you, the longer the dearer the coin. Respect the shrines: breaking one offends the gods, and only silver or better will make amends.",
                    "Forbidden magic and items are banned in most places. Old stories tell of hidden gods beyond the ten, and of powers best left sleeping. Safe travels.\n\nWritten and distributed by Lady A."},
            {"The Forge-Book", "Warden Eithne", "none",   // v0.1.76: the Keepers' forges in the Ember Abyss
                    "Below the gardens the rock runs hot, and here we work. The others shape glass; the forge-wardens shape what holds it. Every hoop and hinge of the gardens was beaten out on these anvils.",
                    "The garnets grow in the basalt like seeds in fruit. Struck free they are dull; in the hearth they wake, red all through, and they keep that heat in them for a lifetime.",
                    "A garnet pick does not only break the stone. It leaves the ore already run, the sand already glass. The apprentices think it a trick. It is only patience, folded into the edge.",
                    "Mind the lake. The bridges were laid true, but the lava rises in the dry years and falls in the wet. Count the lamps along the parapet as you cross; there should be six on every side.",
                    "When the gardens are sealed we will bank the hearths and climb. Leave the doors open. Whoever comes after may need the warmth more than we did.\n\n- Warden Eithne, the Forge-Book"},
            {"A Climber's Notes", "Ishbel Rennie", "none",   // v0.1.84: the Climbers' Rests in the Abyssal Spires
                    "Day nine below the Underhangs. The spires go down further than the rope does. We cut this room into the rock halfway up so there would be somewhere to sleep that the rays could not reach.",
                    "The rays circle and circle, and when you look away they come. Face them and they pull off and climb. They hate a light held steady; Calum swears they will not come near the blue lamps at all.",
                    "The indigo stone in the skin of the spire rings when you strike it, like a glass with water in. Only the voidsilver picks will bite it. It is lighter than it looks and it does not dull.",
                    "Calum made a pick of it today, and it took two blocks with every swing, as if the rock wanted to be a doorway. We have tunnelled more in an afternoon than in the whole of last week.",
                    "We are going down to the roots tomorrow. If we are not back, the room is yours. Leave a lamp lit on the ledge for whoever climbs up after.\n\n- Ishbel Rennie"},
            // v0.1.109 the Farmer's Logs of the Sky Gardens (family "farm"): 29 logs by six farmers of the High Isles; the last six are rare finds
            {"High Croft: Good Years", "Ailsa Brannoch of the High Croft", "none",
                    "Bloomgrain in by the second week of the long light. Nine sacks. The heads were so heavy with blossom the rows looked like snow.\n\nSent six sacks down through the Gate to the market at Strathmor. Got back iron, wool, and a letter from my sister.",
                    "The carrots up here grow sweet as honey. Rory says it is the thin air. I say it is the soil, which has never been rained on by anything but the clouds we pass through.",
                    "Traders came up the Gate stair with mules. They will not look over the edge. One asked how we sleep with nothing under us. I told him the same way he sleeps with nothing over him."},
            {"High Croft: Fewer Carts", "Ailsa Brannoch of the High Croft", "none",
                    "One cart this month. The carter says the war has reached the lowland roads and the Gate at Strathmor hums wrong. He would not stay the night.",
                    "Copper is worth nothing below. He paid us in half coppers and apologised for it. A sack of bloomgrain for a fistful of half coppers. Before the war it was a silver.",
                    "Rory gilded a carrot with gold from the fallen star in the north field. The old Eonfolk trick. I said he spent good gold on a carrot. He said gold does not feed anyone."},
            {"High Croft: Gate Dark", "Ailsa Brannoch of the High Croft", "none",
                    "The Strathmor Gate is dark. No hum, no light in the ring. We sent the boy down with a lantern on a rope and he came back saying the stair stops in the clouds.",
                    "No more iron. Rory mends the hoes with skyroot and patience. We have the melons and the pond and the bread. We will not starve. We will not trade again either, not like before.",
                    "The Dunvane cottage across the gap is empty. Their door is wedged and their scarecrow still stands. I took their seeds so their field would not go to waste."},
            {"High Croft: Last Page", "Ailsa Brannoch of the High Croft", "none",
                    "Rory says there is a way down past the edge with the glowvines for a rope. I told him the vines will not hold a man. He says they held the berries a hundred years, they can hold him a day.",
                    "If you are reading this you came up from below, so the Gates must work again. The seeds are in the chest. The pond has trout if you are patient. The bloomgrain wants water and nothing else.",
                    "Keep the field going. It was here before me and before the Brannochs. Someone should be here after.\n\n- A.B."},
            {"Tormod: Why I Came Up", "Tormod Fairlie, once of the Ardmeadow", "none",
                    "I farmed the Ardmeadow forty years, as my father did. Grass to a horse's belly, larks you could not count, barley from the river to the hills. Catriona kept the bees. The girls kept me.",
                    "There is no Ardmeadow now. The travellers call it the Badlands. I will not call it that. It is a grave, and graves should keep their names.",
                    "I came up the Gate with one sack of seed and my father's hoe. The air is thin. Good. It is hard to weep when you are short of breath."},
            {"Tormod: The Red Seasons", "Tormod Fairlie, once of the Ardmeadow", "none",
                    "The War of Realms came to us slowly, then all at once. First the levies, then the prices, then the soldiers sleeping in the barn and eating the seed corn.",
                    "Then Lord Vesprinc's host came out of the Garden of Hollow, and the last mages of the free realms met them in our meadow. They fought for three days and the sky turned the colour of a bruise.",
                    "When it was done the grass was glass, the river ran rust, and the stones stood up out of the ground in great red spires. Nothing grows there. Things walk there. I have seen them."},
            {"Tormod: Eilidh, Morven", "Tormod Fairlie, once of the Ardmeadow", "none",
                    "Eilidh was nine. She could name every bird in the Ardmeadow by its song and she wanted a pony more than she wanted to breathe.",
                    "Morven was five and afraid of nothing. Not the bull, not the dark, not the soldiers. She told a captain his boots were dirty. He laughed.",
                    "I was at Strathmor with the cart on the third day. I came home to a field of glass. I looked for them a year. I am still looking, I think, every time I close my eyes."},
            {"Tormod: Bloomgrain", "Tormod Fairlie, once of the Ardmeadow", "none",
                    "The Brannochs gave me bloom seed. It grows like barley but it flowers, white and pink, and the bees up here love it. Catriona would have loved it too.",
                    "First harvest: four sacks. Baked a bloomer and could not eat it. Sat with it on the table until it went stale. Fed it to the gulls in the end.",
                    "Second harvest: six sacks. Ate the bread this time. It tasted of nothing much. That is progress, Ailsa says."},
            {"Tormod: In the Melons", "Tormod Fairlie, once of the Ardmeadow", "none",
                    "Something came up the Gate stair last night. I heard it in the melon rows. It was not a man. It did not walk like a man.",
                    "I know that walk. I saw it in the Ardmeadow, after. The Badlands do not stay put, I think. The magic crawls outward like damp up a wall.",
                    "I sat up with the lantern and the hoe. It did not come again. In the morning there was a rose crystal in the soil where it had stood, and the melons round it had all split."},
            {"Tormod: Copper", "Tormod Fairlie, once of the Ardmeadow", "none",
                    "A woman from Lopan came up looking for seed. She said they give houses away there, free, to anyone who needs one. I thought she was mocking me. She was not.",
                    "She said I should come. Lopara has hot springs and fishing docks and nobody asks where you came from. I said I had a field. She said fields are everywhere.",
                    "She is wrong. This one is mine. I paid for it with everything I had and everything I was. Gave her two sacks of bloom seed and would not take her coppers."},
            {"MacRath Ledger: Spring", "Seonag MacRath", "none",
                    "Uisdean has dug the new channel so the water runs right down the middle of the field. Every row within four steps of it. He is very proud. I have let him be.",
                    "Planted melons by the pond. The stems climb nowhere, they just sprawl and set fruit on the bare soil beside them, so leave room. Tell the boys. Tell them when they come home.",
                    "No letter this month."},
            {"MacRath Ledger: Levy", "Uisdean MacRath", "none",
                    "They took Iain and Donnchadh for the war in the spring of the red year. Iain was seventeen. Donnchadh lied about his age to go with his brother.",
                    "The recruiter promised they would guard the Gates and never see a battle. He promised it with his hand on the shrine of Fearghal of the Blade. I should have known that god keeps no promises but his own.",
                    "Seonag writes to them every week. The letters go down the Gate and nothing comes back up."},
            {"MacRath: Harvest Home", "Seonag MacRath", "none",
                    "Best harvest we have had. Bloomgrain, carrots, eleven melons. Uisdean set the jack o' lantern on the scarecrow and we sat out till the stars came round under the isle.",
                    "I set four places at the table without thinking. Uisdean did not say anything. He just ate his bread and held my hand under the table.",
                    "Eleven melons and nobody to eat them."},
            {"MacRath Ledger: Word", "Uisdean MacRath", "none",
                    "A soldier came up the Gate today, one arm in a sling and no badge left on his coat. He had walked from the Ardmeadow front. He knew the boys' names.",
                    "He said Donnchadh carried his brother off the field after the mages broke the line. He said they were together at the end. He said it was quick.",
                    "I do not know if he was telling the truth or being kind. I have decided it does not matter. Seonag has stopped setting the places. I have started."},
            {"Grizel's Accounts", "Grizel Dunvane", "none",
                    "Bloomgrain, one sack: before the war one silver. In the first year of the war four coppers. Now a half copper and a promise, and the promise is worth more than the coin.",
                    "The banks below have stopped trusting each other. The traders have stopped trusting the banks. Nobody has stopped trusting bread. Remember that.",
                    "Took my bees down to the Gate to sell. Came back with my bees."},
            {"Grizel: Leaving", "Grizel Dunvane", "none",
                    "We are going. Lopan, if the boats still run. Free houses, they say. My knees cannot do another winter up here with no coal coming.",
                    "I have wedged the door and left the scarecrow. Let the crows think somebody still minds the field. Somebody should.",
                    "Ailsa, if you find this, the seeds are under the third flagstone. The good ones. Not the ones in the chest. Love to Rory."},
            {"Grizel: On Gilding", "Grizel Dunvane", "none",
                    "Gilded carrot, as the old folk made it: one sky carrot, eight pieces of the star-gold, a steady hand at the bench. It keeps a body going a whole day's march.",
                    "The Gate wardens lived on them in the Eonfolk days, they say, stood a month at their posts with a pocketful and nothing else.",
                    "We could feed a garrison with what this croft grows. Nobody has asked. I think the war has forgotten the Sky is here, and I think that is the kindest thing it ever did."},
            {"Fionnlagh: A Blessing", "Brother Fionnlagh, keeper of Brigh's shrine", "none",
                    "Brigh of the Furrow is the farmers' god, and a patient one. She asks a share of the first sheaf and a prayer at sowing, and she gives back the harvest twice over.",
                    "I have blessed every field on these isles. The soil up here is old and sweet. It has never been salted by war or burned by spell. Brigh is very fond of it.",
                    "Lay a sheaf on her bowl before you sow. It costs you nothing you will miss."},
            {"Fionnlagh: Forbidden", "Brother Fionnlagh, keeper of Brigh's shrine", "none",
                    "The law below bans forbidden magic now, and arrests those who use it. They are thirty years late. The Ardmeadow was burned by magic that was perfectly legal at the time.",
                    "I walked the Badlands once, after. Rose crystal growing out of the scars like frost. Corundum where the grass was. A heat in the ground that never cools.",
                    "The scribes of Eon say the demons there are the Deronxin's work, the thing Vesprinc loosed when he broke the tower. I prayed for them anyway. I do not know which of the ten gods would listen."},
            {"Fionnlagh: Tormod", "Brother Fionnlagh, keeper of Brigh's shrine", "none",
                    "Tormod came to the shrine today and laid a whole loaf on Brigh's bowl, not a sheaf. Then he sat on the step until dark and did not say a word.",
                    "When he got up he said his wife used to make the harvest prayer every year, and he never learned it, and now he will never get it right.",
                    "I told him Brigh does not need it right. She needs it said. He said it then, badly. I have never heard it said better."},
            {"Calum's Notebook", "Calum Strachan, aged ten", "none",
                    "My name is Calum and I live with Mistress Brannoch since my mam and da went to the war. They are coming back after. Mistress Brannoch says I can write in this.",
                    "I am in charge of the pond. There are trout in it. If you stand still for ages they come to look at your shadow. I caught two today with the rod Rory made me.",
                    "The glowvines under the isle light up at night like a ceiling full of lanterns. I can see them from my bed if I lean out. Mistress Brannoch says do not lean out."},
            {"Calum: Carrots", "Calum Strachan, aged ten", "none",
                    "You can eat a sky carrot straight out of the ground, Rory says, but you have to knock the dirt off first or it crunches wrong.",
                    "I planted my own row. Mine are the wonky ones at the end. They are growing slower than the others but Mistress Brannoch says that is because they are thinking about it.",
                    "I am going to gild one when I am bigger. Then I will be the first boy in the Sky to eat gold."},
            {"Calum: Waiting", "Calum Strachan, aged ten", "none",
                    "Still no letter. Mistress Brannoch says the Gate is broken and that is why. When it is fixed there will be a whole sack of letters all at once.",
                    "I am keeping a list of things to tell them. Two trout. Wonky carrots. The thing in Tormod's melons. Tormod let me hold his hoe. It was his da's.",
                    "The list is very long now. I hope they come back soon so I do not forget any of it."},
            {"A Letter Never Sent", "Tormod Fairlie", "none",
                    "Catriona. I am writing this because Brother Fionnlagh says I should, and because there is nobody else to tell.",
                    "The bees took to the bloomgrain. I brought one skep up from the Ardmeadow that last autumn and it lived. Your bees. They are the only thing of ours that came through.",
                    "I have planted a row of barley at the end of the field. It grows badly up here. I do not care. It is the Ardmeadow's barley. Tell the girls I am keeping it for them.\n\n- T."},
            {"When the Meadows Burned", "Tormod Fairlie", "none",
                    "I have never written this down. I will write it once and then I will put this book where nobody finds it.",
                    "From the Strathmor road I saw the light come down on the Ardmeadow like a hand pressing a candle out. No sound. The sound came after. It knocked the horse off its feet a mile away.",
                    "By the time I reached the river the water was red and hot. The house was a shape of glass. I sat in the road until a soldier lifted me onto a cart. I do not remember the rest of that year."},
            {"A Battle-Mage Confesses", "unsigned", "none",
                    "I farm melons now, on an isle no one visits, under a name that is not mine. Before that I was the third of the seven who held the line at the Ardmeadow.",
                    "We were told the enemy had a storm-engine in the valley. There was no engine. There were farms. We burned the meadow to glass to stop an army that was not there.",
                    "I have read that the Badlands are cursed. They are not cursed. They are exactly what we made them. If any of the seven read this: we owe a debt no harvest pays."},
            {"The Last Harvest Fair", "a poster pasted in a ledger", "none",
                    "THE HARVEST FAIR OF THE HIGH ISLES. Come one, come all, up the Gate stair at Strathmor. Bloomer loaves baked fresh. Melon-throwing for the young. Gilded carrots, two silvers each.",
                    "Blessing of the fields by the keeper of Brigh's shrine. The Brannoch pipes. A dance on the Concourse of the great tower, by kind leave of nobody, for there is nobody left to ask.",
                    "In a farmer's hand, underneath: We held it the year before the war. Two hundred came up. I counted. Next year we will hold it again if it is only the six of us and the scarecrow."},
            {"A Traveller at the Croft", "Lady A", "none",
                    "Notes for the next edition of the handbook. The isles above the clouds are farmed, still, by a handful of folk who came up before the last big war and never went back down.",
                    "Free bread to any traveller who arrives hungry. Copper not accepted, or wanted. The bloomer loaf is excellent. The golden carrot is not a joke and will keep you on your feet all day.",
                    "They asked me not to put their names in the book. I have not. But if you find a scarecrow wearing a jack o' lantern on a quiet isle, knock. You will be fed."},
            {"The Hidden Harvest God", "Brother Fionnlagh", "none",
                    "Everyone knows the ten. Fewer know there were older ones, and fewer still will say their names. The Eonfolk carved one on the tower's lowest gallery: a woman with a sheaf in one hand and a sickle in the other.",
                    "The farmers here leave the first melon of the year on the tower's step for her. Nobody taught them to. They say their grandmothers did.",
                    "I have not reported this to the temple. Old gods are not forbidden, exactly. But I would rather Brigh did not hear of it. Even gods can be jealous of a good harvest."},
            // v0.1.110 the Eloyion parchments (family "crypt": the Shattered Tower and the Sky Crypts); the last three are rare
            {"Of the Anruni Eloyion", "a scribe of Eon", "none",
                    "Before the gates, before the crofts, the Tower of Marshintine stood alone above the clouds. From its heart it made the anruni Eloyion: the keepers, the guardians of Eon and of every realm beneath.",
                    "They were tall and quiet and winged in white, and they did not eat or sleep. They walked the galleries of the tower and the isles around it, and where they walked, things grew.",
                    "We asked them once what they guarded us from. They said: from what we might become. We did not understand them then."},
            {"The Rise of Vesprinc", "a scribe of Eon", "none",
                    "Lord Vesprinc came out of the Garden of Hollow with an army and a hunger. He wanted every realm under one hand, and the realms would not kneel, so he broke them one by one.",
                    "The old nations fell in a generation. The valley kingdoms, the river lords, the hill folk of the Ardmeadow. Each had a name and a crown. Each is a line in this ledger now.",
                    "The Eloyion would not take a side. They said the tower was not theirs to spend. Vesprinc heard that, and turned his eyes to the tower."},
            {"The Shattering", "a scribe of Eon", "none",
                    "In the final days of the War of Realms, Vesprinc's host climbed the tower from the root. The Eloyion held every gallery and lost every gallery, and at the break they could hold no more.",
                    "He did not take the tower. He shattered it. The middle of it simply went, and the light that ran up its heart was laid bare to the sky, and something came out of the wound.",
                    "We call it the Deronxin. I do not know what it is. I only know what it did."},
            {"What the Deronxin Did", "a scribe of Eon", "none",
                    "It passed through the anruni Eloyion first. They did not fall. They stood where they were, wings half-open, and turned to stone. You can see them still, on every gallery, facing the stair.",
                    "Then it went down through the clouds. Everything living that it touched changed or died. Some changed and lived, and wished they had not. The beasts you meet in the dark are its work.",
                    "The tower's heart still burns. I think that is why the Deronxin did not take it all. I think the light is still fighting."},
            {"The Five of Yemora", "a scribe of Eon", "none",
                    "Five knights of Yemora came up the broken stair when no one else would. They carried no banner. They went past the stone Eloyion and did not look at them.",
                    "They found Vesprinc at the break, drinking the light. They could not kill him. Nothing could kill him by then. So they bound him instead, and carried him somewhere no one goes.",
                    "Escoterra, they called it: the place between the void and light, where none go and none come back. The five went in with him. The binding took their lives and then their very souls. It held."},
            {"After the Binding", "a crofter's daughter", "none",
                    "Mother says the war ended the day the five went into Escoterra. Father says the war never ended, it just ran out of people to fight it.",
                    "We still farm. The bloomgrain does not know there was a war. The Gate traders come less each year, and the ones who come are changed: grey in the face, quiet, wrong in the hands.",
                    "I have started counting the families on the isles. Eleven, when I began this book. Eight now."},
            {"On the Eloyion's Gear", "a tinker of the High Isles", "none",
                    "Where an Eloyion stood, sometimes there is a pin or a buckle left on the gallery floor, a feather of white metal, a strap of something like leather that will not rot.",
                    "The forge at the top of the tower is theirs. It still takes sky ore and still tempers a blade, though nobody living knows the words that went with it.",
                    "Of their wings I have found none. The old songs say a pair lies at the crown, the last guardian's, unclaimed. The songs say a great many things."},
            {"The Last Eloyion", "unsigned, in silver ink", "none",
                    "I am the last of the anruni who was not on the galleries that day. I was at the crown, tending the forge. The Deronxin came up the heart and passed around me. I do not know why.",
                    "I have taken off my wings and laid them in the treasury. A guardian with no one left to guard has no use for them.",
                    "If you are reading this, you are alive, which means something survived us all. Take the wings. Guard something. That is all we ever were."},
            {"A Knight's Oath", "Smerkin Vasteel Croti, the Candle of Eons", "none",
                    "We are five, and we go up tomorrow. I write this so someone knows our names: Ava Luvien, Skarini Asfell, Zariel FurrTail, Scortin Van Douric, and I, Smerkin Vasteel Croti. Knights of Yemora.",
                    "We cannot win against him. We know this. We can carry him. The Eloyion taught us the binding when the tower still stood: it needs five, and it takes all five.",
                    "To whoever finds this: do not go looking for Escoterra. Do not open what we closed. Grow something. Raise someone. Make the cost worth paying."},
            {"Ledger of the Living", "a crofter's daughter, many years on", "none",
                    "Two families now. Then one. Then only me and the bees and the trout in the pond.",
                    "I do not know how long ago the war was. Longer than my life. The animals do not seem to mind that we are gone. The beasts in the dark mind less than that.",
                    "I am leaving this book on the tower's step, where the stone guardians can watch over it. If you are the one who comes after: the fields are yours. Be kind to them."},
            // v0.1.111 the Archive of Yemora (family "yemora": the Fortress of Yemora and the Crypt of Eons); the last four are rare
            {"The Rule of Yemora", "the Knights of Yemora", "none",
                    "Article the first. A knight of Yemora serves no lord, no crown and no realm, but the realms entire. Article the second. A knight carries no banner but the plain grey cloak.",
                    "Article the third. What a knight learns, a knight writes, and what is written is kept in the Archive of the fortress, for those who come after.",
                    "Article the fourth. When the Eloyion call, the knights answer. Article the fifth. There is no article the fifth. The founders left it blank, for the oath we would one day need."},
            {"Of the Fortress", "Smerkin Vasteel Croti, Knight of Eloyion", "none",
                    "The fortress was raised on the low rock below the isles, where the Eloyion said no storm would reach it. The keep has four floors: the hall, the Archive, the knights' hall and the chapel.",
                    "The gate in the courtyard opens to the valley. We ride down through it to the Highlands when the realms need us, and come back up the same way. Keep it clear of nests.",
                    "Under the keep the stair goes down into the old rock. That is not our place. That is the Eonfolk's. Go down only to keep it, never to take."},
            {"The Archive Catalogue", "Ava Luvien, Key Keeper of Yemora", "none",
                    "Shelves one to forty: the realms before the war. Their kings, their roads, their quarrels. Shelves forty to ninety: the Eloyion's sayings, as best as we could take them down.",
                    "Shelves ninety to the end: the war. I add to them every day now. I have run out of shelf and started on the floor.",
                    "A reader's note: the books do not leave the Archive. I hold its keys, and I know every one. If you are reading this somewhere else, someone has broken the rule, and I hope it was worth it."},
            {"The Crypt of Eons", "Ava Luvien, Key Keeper of Yemora", "none",
                    "The Eonfolk did not burn their dead or give them to the clouds. They laid them in the deep rock under this fortress, before there was a fortress, in a maze cut so that no thief would find the end of it.",
                    "We built over it with their leave. Our charge was to keep it, and I keep its keys. No knight has taken so much as a grave-coin from it.",
                    "At the far end of the maze lies the Heart of Eons, the oldest of the dead. A guardian stands before it. Do not wake him. He is stone now, like the others, but I would not wager on it."},
            {"Muster Roll", "Smerkin Vasteel Croti", "none",
                    "Knights at muster in the first year of the war: two hundred and twelve. In the third year: ninety. In the fifth: thirty-one. Each name was written here once. The ink has gone the way of the knights.",
                    "The rest are not dead, all of them. Some went home to their realms when Vesprinc took them. Some went to him. I do not judge the first. I will not forgive the second.",
                    "Five of us are left who knew the Eloyion by name: Ava Luvien, Skarini Asfell, Zariel FurrTail, Scortin Van Douric and Smerkin Vasteel Croti. I write it here so the fortress remembers, even if the realms do not."},
            {"Skarini's Sword-Book", "Skarini Asfell, Knight of Light and Life", "none",
                    "Against the hollow-born: strike low, they are top-heavy. Against the changed beasts: light, and fire, and do not let them close. Against Vesprinc: nothing I know will do.",
                    "I have tempered my blade at the Eloyion's forge in the tower five times. The smith of the crown says no blade can take a sixth. I asked him to try. He refused.",
                    "Note for the squires: keep your edge, keep your cloak dry, and never fight on the stair. The steps are worn and the drop is very long."},
            {"Scortin and the Gate", "Scortin Van Douric, Knight of the Sea", "none",
                    "Rode down through the courtyard gate today with Skarini. Came out on the cliffs above Lopan with nothing round us but sea-pinks and a very surprised coo.",
                    "The fisherfolk had not seen a knight in a year. They gave us smoked trout and asked if the war was over. Skarini said nearly. She was lying, and they knew it.",
                    "On the way back up, the gate stuttered. A breath of dark in the ring, then sky again. I have told Ava. She wrote it down. That is what we do now, instead of mending things."},
            {"The Garden of Hollow", "Zariel FurrTail, Knight of Void and Magic", "none",
                    "Lord Vesprinc's seat lies in the Hollow beneath the world, in a garden that grows in the dark. We sent riders to treat with him in the first year. Two came back.",
                    "They said the garden is beautiful. That is what frightened them most. Flowers that turn to watch you, and fountains of something that is not water.",
                    "He told them every realm would be his garden, and kept, and safe, and quiet. He meant it kindly, I think. That is the worst of him."},
            {"Last Orders", "Smerkin Vasteel Croti, the Candle of Eons", "none",
                    "To all knights still on the rolls, wherever this finds you. The tower is broken. The Eloyion are stone. The fortress is to be held as long as one knight lives.",
                    "The Five go up the tower tomorrow. We will not come down. Zariel has taught us the binding, and it needs us all.",
                    "The Archive is yours now. Read it. Add to it. Keep the crypt. Keep the gate clear. And if the Highlands ever ask after the knights of Yemora, tell them we went to work."},
            {"The Squire's Diary", "Moire, squire of Yemora", "none",
                    "I am the last one in the fortress. The squires were sent home when the Five went up the tower. I hid in the Archive until the boats had gone. I wanted to see them come back.",
                    "They did not come back. The light at the top of the tower went out on the third night, then came back fainter. Zariel said it would, if the binding held. So it held.",
                    "I sweep the hall every morning and I read a shelf every day. At this rate I will have read the whole Archive in eleven years. I have nothing but time."},
            {"Moire, Years On", "Moire, squire of Yemora", "none",
                    "I have read the war shelves now. All of them. I know where every one of the realms fell and who was there when it did.",
                    "There are no more travellers on the gate. The last were valley folk, grey and coughing, who stayed a week and then walked back through to die at home. I gave them the hall's best bread.",
                    "I have started a new shelf. It is for whoever comes next. It is very short so far."},
            {"A Map of the Labyrinth", "unknown", "none",
                    "I drew this map of the crypt and then burned it, because the Rule says the dead are not for finding. Here is what I will tell you instead.",
                    "The stair comes down in the middle. The Heart is as far from the middle as the maze can take you. Every dead end has either a grave, a chest, or nothing, and nothing is the most common.",
                    "Keep one hand on the wall and you will always find your way out. You will not always find your way in."},
            {"The Fifth Article", "Zariel FurrTail, Knight of Void and Magic", "none",
                    "The founders left the fifth article blank for the oath we would one day need. Tonight I have written it.",
                    "Article the fifth. When the realms can be saved by no other means, five knights shall give themselves to the binding, and go where none go, and not come back.",
                    "We signed it in the chapel by Sunshard light. Ava, Skarini, Scortin, Smerkin, and I. My hand did not shake. I am proud of that."},
            {"Zariel to the Archive", "Zariel FurrTail, Guardian of Realms", "none",
                    "To the Archive, my oldest friend. I leave you in Moire's keeping. She is twelve and fierce and reads faster than I ever did.",
                    "Escoterra is the space between the void and light. The Eloyion showed it to me once in a mirror of the tower's glass. It is not dark. It is not anything. Five souls will be enough to fill the door.",
                    "Every book in you was written so that someone would not have to make our mistakes. Let them be read. That is the whole of my will."},
            {"The Heart of Eons", "a grave inscription, copied out", "none",
                    "HERE LIES THE FIRST OF EON, WHO SAW THE TOWER RAISED AND ASKED IT FOR NOTHING.",
                    "HERE STANDS HER GUARDIAN, WHO ASKED THE TOWER FOR NOTHING EITHER, AND WAS GIVEN A WATCH TO KEEP.",
                    "IF YOU HAVE COME THIS FAR, YOU HAVE WALKED THE WHOLE MAZE. TAKE WHAT IS LEFT IN THE CHEST. WE HAVE NO MORE USE FOR IT, AND YOU, IT SEEMS, HAVE A LONG WAY STILL TO GO."},
            {"Vesprinc's Letter", "Lord Vesprinc of the Garden of Hollow", "none",
                    "To the knights of Yemora. You keep a library and you keep a tomb. You keep everything, except the peace. I offer you the peace.",
                    "Kneel and I will make a garden of every realm: no hunger, no winter, no war, only the quiet of growing things. Refuse and I will take the tower, and you will learn how little your books can hold back.",
                    "You will refuse. I have read your Rule. It is a beautiful Rule. I will keep a copy in my garden when you are gone."},
            // v0.1.115 the Five by name (family "yemora"), and why the villages stand empty (family "village")
            {"The Key Keeper", "Ava Luvien, Knight of Death and Woe", "none",
                    "They call me the Knight of Death and Woe, as if I brought them. I only sit with them. When a realm falls, someone must stay with the dying and close their eyes. That has been my work.",
                    "I am the Key Keeper too. I hold the keys of the Archive, of the Crypt of Eons, and of one door more, which I will not name here. A key is only a promise that something stays shut.",
                    "If the Five do not come back, the keys go into the Heart's chest. Whoever walks the whole maze has earned the right to hold them. Hold them kindly."},
            {"Light of the Meadowland", "Skarini Asfell, Knight of Light and Life", "none",
                    "I was born in the Meadowland, where the grass grew to a horse's belly and the larks never stopped. I swore to guard it. I am the Knight of Light and Life, and I could not keep a single field.",
                    "Vesprinc's fire went through the Meadowland in one night. What the fire left, the leftover magic took. They call it the Badlands now. Demons walk where the bee-skeps stood.",
                    "If any of my people still live, I hope they went up to the isles. Grass grows up there. Tell them Skarini is sorry. Tell them the light is not out, only far away."},
            {"Guardian of Realms", "Zariel FurrTail, Knight of Void and Magic", "none",
                    "Every realm touches every other, if you know where to stand. Long before the war the realms built the Nexus: a ring of portals, each gate tied to the next, so a crofter could walk to a city in a step.",
                    "I kept the Nexus. When Vesprinc's armies came through it, I closed the gates one by one. Some closed with people still inside. I hear them sometimes, in the hum of a cold portal.",
                    "The forbidden magic was forbidden for a reason. I know it better than anyone living, and I have used it only twice. The binding will be the third time, and the last."},
            {"Tides of Lopan", "Scortin Van Douric, Knight of the Sea", "none",
                    "I am Scortin Van Douric, Knight of the Sea and guardian of Lopan. People think the war was fought on land. They never saw the harbour at Lopan the night the fleets burned.",
                    "Every inch of the world was touched. The fishing docks, the hot springs, the free houses by the shore. The Deronxin went into the water too. The fish came up changed, or not at all.",
                    "I have asked the fisherfolk to stay in the isles. The sea will heal before the land does. It always has. When it does, someone must remember how to mend a net."},
            {"The Candle of Eons", "Smerkin Vasteel Croti, Knight of Eloyion", "none",
                    "The Eloyion gave me a candle when I was made a knight. It burns without wax in the chapel of this fortress. They called me the Candle of Eons after it. A candle's work is to be seen in the dark.",
                    "I am the knight of the Eloyion and of the sky realm. I learned their speech, rode their winds and tended their forge. When they turned to stone, I was the only one who could still read their names.",
                    "Tomorrow the candle goes out, because I go with it. Do not light another. Light a hearth instead, and cook something for whoever comes through the gate."},
            {"The Lost Names", "Moire, squire of Yemora", "none",
                    "There were hundreds of us once. Knights of the hills and the coasts, of the deep roads and the far realms. Their names were written in the Muster Roll, and the Archive kept them all.",
                    "But ink fades, and the war shelves were damp, and the damp got in. I have gone through every page. Most of the names are only shapes now, like footprints in sand after the tide.",
                    "Five I know, because everyone knows them. The rest are lost to the sands of time. I have left a blank page at the end of the Roll. If you remember one, write it in."},
            {"The Empty Larder", "Una Bain, alewife of Glenlorne", "none",
                    "The barley failed the second year of the war, and the third. The traders stopped coming. We ate the seed corn in the spring, which every child knows you must never do.",
                    "Old Murdo said the land was sick, not lazy. He was right. Things grew wrong after the tower broke, too fast and grey, and tasted of nothing.",
                    "The ones with legs to walk have gone. I am staying with the alehouse. Somebody should be here to pour a drink if they ever come home."},
            {"The Grey Cough", "the physician of Strathmore", "none",
                    "It begins as a tickle and a tiredness. Then the cough, then the greyness in the skin. It came with the Deronxin, I am sure of it, carried on the wind from the broken tower.",
                    "I have tried willow, honey, peat smoke and every prayer to Brigh I know. Some get well. Most do not. The children do best. I do not know why.",
                    "I have marked the doors of the houses where it has been. If you find a red mark on a door, the house is clean now. It is only empty."},
            {"Notice: The Nexus Gate", "posted on the well, by the reeve", "none",
                    "By order of the reeve. The Nexus gate on the hill will open at dawn on the first of the month, for the last time. Any household wishing to leave must be at the stones with no more than one cart.",
                    "The gate goes to the free cities, where there is food and no cough. The Guardian of Realms has promised it will hold for one more crossing. After that it closes.",
                    "Bring your elders. Bring your animals if they will walk. Leave the doors open, so the place does not feel shut up. Brigh of the Furrow keep you."},
            {"Left Behind", "a child's slate, chalked", "none",
                    "Everyone went through the Nexus. I was in the hayloft. I did not hear the horn. When I came down the stones were dark and quiet and there was nobody.",
                    "I have the dog and the hens. I sleep in the reeve's house now because it has the best bed. I am not afraid. The dog is a bit afraid.",
                    "If the gate ever opens again, please tell my mam I fed the hens every day."},
            {"The Last Ceilidh", "Ewan, fiddler of Achnacree", "none",
                    "We had one more dance before the crossing. Every fiddle in the glen, and the old pipes, and Ishbel singing the long songs. Nobody cried until the last tune.",
                    "I am leaving my fiddle on the bench in the hall. It is a good fiddle and it does not want to go to the city. It wants to be played in a room with a peat fire.",
                    "If you play it, play the reel quick and the lament slow. That is the only rule."},
            {"What the Nexus Is", "a scholar of the free cities", "none",
                    "Before the war the Nexus joined every realm: the Highlands, the Hollow, the isles of the sky, the far coasts. A ring of gates, each keyed to its neighbours, older than any crown.",
                    "Zariel FurrTail closed most of it to stop Vesprinc's armies. The rest went dark when the Five went into Escoterra. Whatever powered the gates was bound up with them.",
                    "There are stones on hilltops still that hum on still nights. I think the Nexus is not gone. I think it is waiting for someone with the right key."},
            // v0.1.116 the Fisher's Logs (family "fisher": fishing treasure, sunken lochs, sea temples); the last two are rare
            {"Harbour Ledger, Lopan", "Fenella Gow, harbourmistress of Lopan", "none",
                    "Boats out this morning: forty-one. Boats in by dark: forty-one. Herring: two hundred crans. I have written those words every day for thirty years and I never thought I would miss them.",
                    "The free houses on the shore are full of folk from inland now. They come for the hot springs and the fish, and because nobody has ever been turned away from Lopan. Nobody will be.",
                    "Boats out this morning: twelve. Boats in by dark: nine. I have stopped writing the herring."},
            {"The Silver Darlings", "Kirsty Mair, herring girl", "none",
                    "We follow the shoals round the coast, the gutting crews, three to a barrel. Knife, salt, pack. Our hands are cut to ribbons by the end of the season and we sing the whole time.",
                    "This year the herring came in thin and wrong-coloured, and some had too many fins. We gutted them anyway. You do not waste a fish. Granny says the sea has caught the war.",
                    "If you find this, the season is over and we have gone home. Wherever home is now. Keep your knife sharp. Sing."},
            {"Night of the Fleets", "Iain Ruadh, boatman of the BurTINAIN Delta", "none",
                    "I saw it from the Delta. Every ship in the bay alight, from the harbour wall to the point. Vesprinc's fire on the water. It does not go out when it touches the sea. It goes down.",
                    "We poled the flat boats out through the reeds and took off who we could. Fishwives. A cooper. A boy with a cat in his shirt. The Knight of the Sea came behind us on the tide, driving the fire back.",
                    "Scortin Van Douric held the harbour mouth till dawn, alone, with the burning fleet at his back. Every soul in the Delta that night owes him a life. I owe him nine."},
            {"Delta Tide Tables", "Iain Ruadh, boatman", "none",
                    "High water at the Delta mouth: an hour after moonrise, near enough. Low water: when the herons stand on the third sandbar. The tide has never lied to me, not once, not even in the war.",
                    "Since the tower broke, the tide has a second pull in it some nights, a little one, like something under the water breathing in. I have marked those nights with a ring.",
                    "There are more rings every year. I do not know what it means. I only know the sea is still the sea, and a boat still floats, and that is enough to be going on with."},
            {"A Net-Maker's Notes", "Old Dougal, net-maker of Lopan", "none",
                    "A good net is mostly holes. People laugh when I say it, but it is true. The knot holds the hole open, and the hole lets the small ones go. That is the whole trade.",
                    "I have mended nets for the Knight of the Sea himself. He brought them torn from the harbour fight and asked me not to tell anyone what had torn them. I have not, till now.",
                    "Teeth. Long ones, a hand apart. I mended it anyway. A net is a net."},
            {"The Hot Springs", "a bath-keeper of Lopan", "none",
                    "People think the springs are for washing. They are for remembering you are warm. In the worst winter of the war we had three hundred souls sleeping round the pools.",
                    "The water comes up hot from the old rock and smells of eggs and iron. The Badlands folk say it is leftover magic. If so, it is the only kind magic left in the world.",
                    "Bring your own towel. Leave your sword at the door. That rule is older than me and older than the war, and it held through all of it."},
            {"Fishing in the Sky", "Breac, angler of the High Isles", "none",
                    "You would not think there were fish in the Sky. There are. The ponds on the farming isles have skyfin, which swim on fins as wide as a gull's, and cloud carp, which are fat and gold and stupid.",
                    "The trick is patience and a light line. The Sky Rod helps. Zephyrite in the grip sings when something takes the hook, a little high note you feel in your teeth.",
                    "Cook a cloud carp slow with bloomer bread and you will forget the war for an evening. That is worth a great deal. That is worth almost anything."},
            {"Eels of the Hollow", "Morag, eel-catcher", "none",
                    "Down in the Hollow there are pools that never see daylight, and in them the gloomfish hunt by their own lamps. You fish for them in the dark and strike at the light.",
                    "The voidling eels are worse. They are long and slick and violet and they know when you are watching. Smoke them over peat and they are the best thing you will ever eat.",
                    "My granda said the Hollow was not always like this. Before Vesprinc made his garden there, it had rivers. The eels remember. They swim in circles where the rivers used to run."},
            {"Scortin's Last Letter", "Scortin Van Douric, Knight of the Sea", "none",
                    "To the fisherfolk of Lopan. I go up the tower with the others tomorrow. I am not coming back. I wanted you to hear it from me and not from a stranger on the pier.",
                    "Stay in the isles until the sea is clean. It will be. The sea always heals before the land does. Teach the children to mend nets and read tides, and never fish the black water.",
                    "When the herring come back silver, eat one for me. Fried, with oats. I have had worse last wishes from better knights. Your friend, always, Scortin."},
            {"The Changed Fish", "a physician of the free cities", "none",
                    "I have studied the catch from every coast since the Deronxin. One fish in forty is changed: extra fins, wrong colours, eyes where eyes should not be. Fewer every year.",
                    "The sea is diluting it. That is the only word I have. The poison goes down into the deep and spreads thin, and the shoals swim through it and come out cleaner than they went in.",
                    "In a hundred years the sea may be as it was. The land will take longer. Perhaps a thousand. Fish, then, and be glad of it. The sea is the first thing in the world to heal."},
            // v0.1.136 the Undercity Stations of the Marshintine Portal Network (family "mpn"); the last three named in RARE are rare
            {"Stationmaster's Daybook", "Alasdair Fenwick, Stationmaster, MPN", "none",
                    "Fourteen crossings to the Nexus today and two back. The queue at the security hall reached the gardens by noon. I have asked Tineri for a second scanning arch. I will be told no.",
                    "Our false sun failed for nine minutes at the third bell. The gardeners say the roses noticed. The Void Star is old. The engineers swear it has a hundred years in it. I have heard engineers swear before.",
                    "Note for whoever keeps this book after me: the breakers are thrown in the order the trains ran. Traders' trains at first light, guests' trains at mid-morning, the clerks last of all. Never the other way."},
            {"Security Hall Rules", "Marshintine Portal Network, by order of the Crown of Tineri", "none",
                    "1. No traveller passes to the platforms without a Nexus Portal Key. The key is your ticket, your passport and your name. Lose it and you are no one, as far as the Network is concerned.",
                    "2. All bags through the arch. Nothing that glows, hums, bites or is on fire. Void-touched goods to be declared at the brass desk. 3. Wolves only on a lead. Sheep only with a permit.",
                    "4. The gates open for a key and close behind you. Do not hold them for your friends. Your friends have keys of their own, or they have no business at the Nexus."},
            {"A Porter's Lament", "Dougie Rennie, porter, platform two", "none",
                    "Thirteen levels. Thirteen! And every lady in the hotel has a trunk the size of a croft and wants it brought down to the platform by the stairs because the lifts are 'unbecoming'. My back is unbecoming.",
                    "Best tip I ever had was off a knight. Big quiet fellow with wet boots who smelled of the sea. Gave me a silver and said look after the station, it is older than you think. I did not know what he meant.",
                    "If the lights ever go out down here, mind the gaps on platform two. The edge is brass and it gets slippy. I have fished three clerks out of the track trench in my time and only one said thank you."},
            {"The False Sky", "Morag Lindsay, painter of the vault", "none",
                    "They gave me the ceiling of the Great Vault and a hundred apprentices and said: make them forget they are under the hill. So I painted the sky over Glen Rannoch on a June morning, cloud by cloud.",
                    "The engineers set the sun into it, a great disc of NeroStone, and stars of NeroStone all about it so every corner of the garden has its light. When they lit it for the first time I cried. So did the engineers.",
                    "If you are reading this in the dark, the sky is still up there. Paint does not die. Only the sun does, and suns can be lit again, if you have a star to give them."},
            {"Brass Lantern Register", "front desk, levels six to eleven", "none",
                    "Room 6-14: a merchant of Lopan, three nights, paid in herring scrip, which we do not take, but he was charming. Room 7-02: two Eloyion scholars, asked for the room nearest the sky. We had to explain about the paint.",
                    "Room 9-11: a lady with a clarsach who played every night until the guests on nine complained and then the guests on ten asked for more. Room 10-05: no name given. Paid in gold. Never came out.",
                    "Last entry. All guests to the platforms by order of the Network. The last crossing leaves at the sixth bell. Take only what you can carry. Leave your keys at the desk if you are not going up."},
            {"A Trader's Ledger", "Fiona Baird, cloth and wool, market level three", "none",
                    "Sold today: eleven bolts of heather tweed to a Nexus buyer, four to the hotel, one to a girl who could not afford it and paid half. Bought: dye from the Delta. Rent to the Network: too much.",
                    "The concourse never sleeps. When the surface is dark the false sun keeps us selling, and when the surface is bright nobody down here knows it. I have not seen a real sunset in four years.",
                    "The billboards went out on level three today, all but one, the red one for Lopan herring, which flickers. I find I cannot bear the flicker. I sold my stall to my sister. She does not mind the flicker."},
            {"The Engineer's Notebook", "Iain Strachan, chief engineer, power hall", "none",
                    "The whole Undercity runs on one Void Star set in the Starcradle beneath the false sun, in the middle of the pond. The water keeps it cool. The gardeners think the pond is decorative. Let them.",
                    "Three breakers carry its light up the city: one on the market levels, one in the hotel, one with the clerks. Each sits behind a brass door due east of the sun on its level. Throw them in the wrong order and they trip.",
                    "A Void Star can be made: the eye of the void at its heart, gloamite on its four sides, voidsilver at its four corners. Or found: we keep a spare or two in the lockers in the maintenance tunnels, behind the arch wall."},
            {"Billboards of Level Two", "a market boy", "none",
                    "My favourite is the violet one for the Nexus Market Hall that shows a wheel turning, and the red one for Tineri's Brass Lager that shows a man falling off a stool. I have watched it fall four thousand times.",
                    "Mam says they cost more to light than the whole of our village above. Da says the Network can afford it. Mam says the Network can afford anything except to tell us what is happening in the war.",
                    "Tonight half the boards went dark and the other half flickered like they were frightened. The man still fell off his stool. I think he will be falling off it when we are all long gone."},
            {"Letter from the Nexus", "Eilidh, to her brother in the Undercity", "none",
                    "You would not believe it, Ruaridh. The Nexus is one great brass wheel turning in the stars and every portal on its rim goes somewhere. I stood on the market deck and watched the whole world go round below me.",
                    "There are folk here from places I have never heard of, through portals that open on deserts and glass forests and cities underwater. Nobody fights. The MPN will not allow it. Everyone trades, eats and argues.",
                    "Come up on the summer crossing. Bring your key, and do not let Mam keep it in the tea caddy again. If they close the stations I want you here with me, not down there in the dark."},
            {"Notice to All Staff", "The Directorate of the Marshintine Portal Network", "none",
                    "By order of the Crown of Tineri, all crossings to the Nexus are suspended from the sixth bell until further notice. Staff will assist travellers to the surface. Portal arches will be shut down level by level.",
                    "Keys are to be retained by their holders. The Network will honour every key when service resumes. Service will resume. The Directorate wishes to be absolutely clear on this point.",
                    "Stationmasters are reminded that the Void Star is the property of the Crown. It is not to be removed from its cradle except by an engineer of the Network. Signed, for the Directorate, in haste."},
            {"The Knight in the Vault", "Ailsa Munro, gardener, the Great Vault", "none",
                    "A knight came down to the gardens today in armour the colour of a winter loch. She asked my name and the names of the roses, and I told her. She said her name was Zariel and that she was very tired.",
                    "She asked how long the false sun would burn if the city were empty. I said as long as the star lasted and nobody pulled the breakers. She thanked me and walked back up to the platforms. She did not take a train.",
                    "Next morning half the portals on the arch wall had gone dark. The Stationmaster says the Knight of Void closed them to stop the enemy following our people up. I watered the roses. Someone has to."},
            {"Security Officer's Log", "Sgt. Callum Ross, security hall", "none",
                    "Turned back today: a man with a bag of live eels, a woman with a lit lantern in a hatbox, a goat. Passed: four hundred and twelve keys. One forged key, very good, brass and violet glass. I kept it. Do not tell the Sergeant-Major.",
                    "Queue at the scanner arch since dawn. Rumours of the war coming south. Everyone wants to go up. The arch hums when a true key goes through and stays silent for a false one. It has never once been wrong.",
                    "They have ordered us to stay on the gates until the last crossing has gone. After that I am to lock the hall and go up myself. I do not think there will be a train for me. I have left the gates open for the key-holders."},
            {"Summer Crossings", "Marshintine Portal Network", "none",
                    "First crossing: first light. Traders and their goods. Second crossing: mid-morning. Hotel guests and the general public. Third crossing: noon. Clerks, couriers and the business of the Crown.",
                    "Evening crossings at the sixth and ninth bells. The last crossing of the day leaves when the false sun dims. Travellers are asked to be on the platform when the arch begins to hum, not after.",
                    "Note: during repairs the order of the morning crossings may not be changed. The Network's breakers are set to it, and so are its clerks, and the clerks are harder to reset."},
            {"Undercity Stew", "the kitchens of the Brass Lantern", "none",
                    "Mutton from the glens above, neeps and tatties from the vault gardens, barley from the Delta, and a pinch of Lopan salt. Stew for as long as it takes a train to reach the Nexus and come back.",
                    "The chef says the secret is the water from the pond under the false sun. The engineers say the water is cooling a star and we should not be putting it in the stew. The chef says that is the secret.",
                    "If you are reading this and the kitchens are cold, make it anyway. Folk have always come home to this stew. Maybe they still will."},
            {"The Child Who Stayed", "a page torn from a schoolbook", "none",
                    "My name is Isla and I am nine. Everybody went up on the last crossing but Gran could not climb the stairs and the lifts are off so we stayed. Gran says somebody has to look after the gardens.",
                    "We have the whole hotel to ourselves. I sleep in a different room every night. Level ten has the best beds. The billboards still flicker on level two. I named the man on the stool Archibald.",
                    "Gran is asleep a lot now. I keep the pond clear so the star stays cool, like the engineer told me. If anybody comes, the key is in the box behind the brass desk. I am sorry I drew on the walls."},
            {"Station Council Minutes", "Clerk of the Council, offices, level thirteen", "none",
                    "Present: the Stationmaster, the Chief Engineer, the Head of the Hotel, the Market Warden. Item one: the billboards on level two. Resolved: they are vulgar and they stay, as they pay for the gardens.",
                    "Item two: the Void Star. The Chief Engineer reports it at nine parts in ten. Resolved: to ask Tineri for a new star within the decade. The Clerk notes Tineri has been asked within the decade for four decades.",
                    "Item three: the war. Discussion. No resolution. The Clerk notes that the Stationmaster asked for these minutes to record that the Undercity has never closed in three hundred years. It is recorded."},
            {"A Courier's Map", "a courier of Tineri", "none",
                    "Thirteen levels. One: the platforms and the gardens. Two to five: the market, and the concourse round the vault. Six to eleven: the Brass Lantern hotel. Twelve and thirteen: the Network's offices.",
                    "Stairs climb the galleries, east and west by turns. The sky bridges cross the vault on five and ten. The shaft up to the station house comes out at the north-east corner. Mind the top rungs; they are loose.",
                    "The breaker rooms are the brass doors due east of the sun: market on three, hotel on eight, offices on twelve. The Starcradle is on the little island in the pond. Do not swim in the pond. It is warmer than it looks."},
            {"Lament for the Arch Wall", "a poet of the platforms", "none",
                    "Twelve arches on the wall of platform two, and every one a door to somewhere. Glass seas. Burning cities. A library with no ceiling. I have stood before them all with my key in my hand and gone nowhere.",
                    "Tonight they went out, one by one, from east to west, like lamps in a street when the last house goes to bed. The glass inside them went dark violet, and still. A frozen swirl. The doors are shut.",
                    "They say a key still opens them, if the city wakes. They say a lot of things on platform two."},
            {"Brass Lager Board", "written on the back of a billboard panel", "none",
                    "TINERI'S BRASS LAGER: BREWED UNDER THE HILL, DRUNK ON THE NEXUS. Two coppers a pint at every station of the Network. Ask for it by name. If the barman says no, ask again louder.",
                    "(underneath, in pencil:) The man on the stool was modelled on my uncle Archie, who fell off a stool in the Brass Lantern every Thursday for thirty years. He was paid two coppers for the likeness.",
                    "(underneath, in another hand:) Archie went up on the last crossing. The man on the stool stayed. Someone should switch the board back on for him one day."},
            {"The Gardener's Almanac", "Ailsa Munro, gardener", "none",
                    "The false sun has no seasons, so neither do the vault gardens. The roses bloom all year and the heather never knows when to stop. The six trees by the path were planted from Glen Rannoch seed.",
                    "When the sun dims the gardens sulk. When it fails they die in a month. I keep a bucket of soil from every bed in the old service way behind the arch wall, in case anyone ever needs to plant it all again.",
                    "If you find the vault dark and grey, light the sun first and plant second. The roses will forgive you. The heather will not, but heather never forgives anyone, and it grows back anyway."},
            {"Last Crossing", "Alasdair Fenwick, Stationmaster", "none",
                    "The last crossing to the Nexus left at the sixth bell. Four thousand souls on one train. The arch hummed louder than I have ever heard it and the platform shook, and then it was quiet.",
                    "I have thrown the breakers back in the order the book says, offices first, then the hotel, then the market, so the city goes to sleep and does not trip. The billboards flicker as it fades. The sun dims.",
                    "I am leaving the star in its cradle. A Void Star never quite goes out. Whoever comes after: close the breakers the right way round, market, hotel, offices, and set a star in the cradle, and the city will wake. Mind the gap."},
            {"For the Knight of Void", "left on the arch wall", "none",
                    "Zariel FurrTail. You closed the doors of the Nexus so the enemy could not follow us up, and then you went into Escoterra with the others and did not come back. We know. We are not angry.",
                    "The Network kept the keys. The station kept the star. We kept your roses, the blue ones by the pond. If any of the doors you closed can be opened again, it will be from here, and by someone with a key.",
                    "Rest, Knight of Void and Magic, Guardian of Realms. The realms are quiet now. We will keep the lamps until someone comes to light them."},
            {"The Engineer's Boy", "Rab Strachan, aged fourteen", "none",
                    "My da is the chief engineer and he says I am not allowed in the power hall, so I go when he is asleep. The Void Star sits in its cradle like a little black sun with violet coming out of the edges.",
                    "Da showed me the breakers once. You throw them market, hotel, offices, like the morning trains. He said if you throw them wrong they trip and the whole city has to wait while they cool. You can hear them fizz.",
                    "He says a city with no star is just a very big cellar. I asked if a star can be made. He said yes, if you go to the Hollow and come back, which nobody does any more. I am going to, one day."},
            {"Notice: Lost Property", "platform two", "none",
                    "Found on the platforms and held at the brass desk: one umbrella, black; one sheep, Highland, answering to Morag; one Nexus Portal Key, violet glass, unclaimed; one heart, broken, owner known.",
                    "Items not claimed within thirty days will be sold in the market on level three, except the sheep, who has been adopted by the gardens and has eaten most of the heather, to the gardener's despair.",
                    "The key will be kept. Keys are never sold. Every key is a ticket to the Nexus, and the Network never sells a ticket twice."},
            {"Glossary of the Network", "a clerk's crib sheet, offices", "none",
                    "MPN: the Marshintine Portal Network, of the Kingdom of Tineri. The Nexus: the station in the sky. Undercity: a station of the Network under the hill. Key: your ticket. Arch: a portal. Dead arch: a closed one.",
                    "Starcradle: the seat of the Void Star, beneath the false sun. Breaker: one of three switches that carry the star's light up the levels. Trip: what a breaker does when you throw it in the wrong order. Fizz: the sound it makes.",
                    "Security hall: where a key is checked. Scanner arch: hums for a true key. Last crossing: do not ask the old porters about it. They will cry, and then they will tell you, and then you will cry."},
            // v0.1.140 the Nexus: the Ring of Gates, the Globe of Tineri, and how the gates were closed (family "nexus"; The Quiet Gate and The Crown's Last Decree are rare)
            {"Timetable of the Ring", "a clerk's board, the Ring of Gates", "none",
                    "Gates of the Ring, sunwise from the east. One: Tineri, the Crown City. Two: the Seas of Lopan. Three: Meadowland. Four: the Undercity line. Five: the Sky Realm of Eon. Six: the Garden of Hollow.",
                    "Seven: the Misty Veil. Eight: Yemora, fortress of the Knights. Nine: the BurTINAIN Delta. Ten: the Badlands. Eleven: the Tower of Mershintine. Twelve: no name is painted. The clerks call it the quiet gate.",
                    "All gates open at the first bell and close at the twelfth. Keys are checked on the bridges. Passengers for the quiet gate will report to the Knight of Death and Woe, and to no one else. There have never been any."},
            {"Ring Porter's Rules", "pinned inside a stall", "none",
                    "One. Never stand in a gate when it hums. Two. Never carry a lamp through the Veil gate; it goes out and the dark remembers you. Three. Keep the sheep off the bridges. Four. Smile at the Lopan sailors. They bite.",
                    "Five. When a gate goes dead, it is not broken. It is waiting for the far side. A gate needs both ends awake, like a conversation. You cannot shout into an empty room and call it talking.",
                    "Six. If a passenger asks for the quiet gate, send for the Knight of Death and Woe at once, and do not let them out of your sight. Seven. Tip your porter. Eight. There is no rule eight. Nine. See rule six."},
            {"A Tineri Trader's Ledger", "Morven Galt, stall nineteen", "none",
                    "Sold: four bolts of Meadowland linen, a crate of Lopan pearls, nine jars of Highland honey, one brass globe (small, for a child). Bought: Delta salt, Badlands copper, a map of the Veil I am fairly sure is upside down.",
                    "Rent to the Network: twelve coppers a week for a stall on the ring, forty for the concourse. The Crown takes a tithe on every key. The Kingdom of Tineri ran most of Marshintine, and it ran it from this ring.",
                    "Last entry. The gates are closing one by one, sunwise. The Delta gate went at noon. They say the Knight of Void is shutting them so the enemy cannot follow. I have shut my stall. I am going down the Undercity line."},
            {"Concourse Guidebook", "for visitors, price one copper", "none",
                    "Welcome to the Nexus, heart of the Marshintine Portal Network, raised above the world by the Kingdom of Tineri. Pass the bridges from the Ring of Gates and enter the Grand Concourse beneath the Dome of a Thousand Lights.",
                    "At its centre stands the Globe of Tineri, iron and brass, on which every city of the Network is marked. The flame inside it was lit by the first gatewrights and has never been allowed to go out. Please do not climb it.",
                    "Galleries above offer the finest view in the world, which is to say, of the world. Lifts are by ladder. Meals are served on the first gallery. Sky ships berth at the docking arms below the Ring. Mind the edge."},
            {"The Globe of Tineri", "Iselin Gow, gatewright", "none",
                    "The globe in the Concourse is not an ornament. It is the Network's map and its heart. Every gate on the ring is tuned to a point on its iron, and the heart-flame inside keeps the tuning true.",
                    "While the flame burns the gates remember where they lead. If it ever went out, every gate would forget at once, and the Network would be nothing but brass arches standing in the dark, humming to nobody.",
                    "So we keep it fed, day and night, with a sliver of void star. If you are reading this and the flame still burns, then someone is still keeping it. Or something is. Thank them, whoever they are."},
            {"Gatewright's Notes", "Iselin Gow, gatewright", "none",
                    "A gate is two arches and a promise. The key carries the promise: it tells the arch where you mean to go and that you have paid. The arch asks the far arch if it is listening. If it is, the way opens.",
                    "So a dead gate is not dead. It is an arch whose far side has gone to sleep. Wake the far station and the gate will wake with it, as the Undercity line woke when its city's star was set.",
                    "I have left a list of the far stations in the Network office below the Concourse. Some are under hills, some under the sea, some in places best left asleep. Start with the near ones. Leave the quiet gate alone."},
            {"Closing of the Gates", "Zariel FurrTail", "none",
                    "I am closing the gates of the Nexus, sunwise, from the Crown City to the Tower. The enemy came up the Garden gate in the night and we held him on the bridges. He must not reach the Ring again.",
                    "Each gate I close I seal with a word of the Void, so it cannot be forced from the far side, only woken from this one, by a key and a star. Our people will come home that way, one day, when it is safe.",
                    "I leave the Undercity line till last, so the stragglers can get down. Then I go to Escoterra with the others. Keep the lamps lit, porters. Keep the flame fed. I will not be long. I am, of course, lying."},
            {"The Quiet Gate", "Ava Luvien, Key keeper", "none",
                    "The twelfth gate has no name because naming it would open it. It leads to Escoterra, between the void and light, where we have sealed Lord Vesprinc of the Garden of Hollow, and where I keep the only key.",
                    "I have taken the key from the Network's vault and I carry it myself. Death and woe are my office: I am used to holding the things that no one else should hold. No porter, no clerk, no Crown may ask me for it.",
                    "If you find this gate humming, run. If you find it open, it is too late to run, so close it behind you and come and find me. Bring a star. Bring the others, if any of us are left. Bring a sword."},
            {"Dockmaster's Log", "the docking arms, below the Ring", "none",
                    "Berthed today: the Lantern of Lopan, out of the Seas with pearls and salt; the Glen Rannoch, out of the Highlands with wool; two Eonfolk skiffs from the Sky Realm, crewed by people who will not tell me their names.",
                    "The arms hold six ships. The seventh always circles until a berth is free, and complains. Sky ships are a nuisance; gates are cheaper. But you cannot put a herd of Highland cattle through an arch. We have tried.",
                    "Last entry. No ships today. No ships yesterday. The Eonfolk skiffs left without paying and the Lopan captain wept on the arm. They say the Seas are at war. I am sealing the berths and going home."},
            {"A Letter Home", "Kirsty, aged nine", "none",
                    "Dear Gran. The Nexus is enormous. It is a ball made of iron the size of a mountain and there is a garden inside it and a giant globe with a fire in it. Da says the fire is older than you, which I said was not possible.",
                    "We went up to the top gallery and looked down at the world through the window and it is BLUE. Marshintine is mostly blue. I saw Lopan and I think I saw our glen but Da says it was a cloud.",
                    "There is a man who lights the lamps in the dome with a pole as long as a boat. He let me hold it. We are coming home on the Undercity line on Thursday. I am bringing you a brass globe. It is small. Love, Kirsty."},
            {"The Crown's Last Decree", "sealed with the Crown of Tineri", "none",
                    "By the Crown of Tineri, to every station of the Marshintine Portal Network: the war has reached the Ring. The Nexus is to be emptied. Every soul is to go down the lines to the stations and the stations to the hills.",
                    "The keys are to be kept, not destroyed. The stars are to be left in their cradles. The flame in the Globe is to be fed by whoever stays. The gates are to be sealed by the Knight of Void, and opened by no one in our lifetimes.",
                    "When the world is safe again, let the Network be woken from the bottom up, station by station, gate by gate, by whoever holds a key and the patience to use it. The Crown will not be here. The Network will."},
            {"Lamplighter of the Dome", "Tam Baird, lamplighter", "none",
                    "Nine hundred lamps in the Dome of a Thousand Lights. Nobody has ever counted the other hundred. I light them from the first gallery with a pole and a long arm and a longer patience, starting from the east.",
                    "The NeroStone ring under the apex lights itself, being NeroStone, and the skylights let in the sun, being skylights, so really I am there for the lamps nobody else can reach, and for the company of the globe.",
                    "When the Nexus empties I will stay and keep the flame. Someone has to. If you come up the line one day and find the lamps lit and the flame burning and an old man asleep on the gallery: wake him gently. He was waiting."},
    };

    /** v0.1.39: which family each book belongs to, index-aligned with JOURNALS (chests pick from their own family). */
    static final String[] FAMILY = {"classic", "classic", "classic", "classic", "classic", "dwarven", "dwarven", "dwarven",
            "cathedral", "cathedral", "cathedral", "cathedral", "cathedral", "cathedral",
            "hollow", "hollow", "hollow", "hollow",
            "keep", "keep", "keep",
            "village", "village",
            "deep", "deep",
            "sky",
            "capital", "capital", "capital",
            "echo", "echo", "echo",
            "keepers", "keepers", "keepers",
            "classic",   // v0.1.75 Lady A's handbook travels with the classic journals
            "keepers",   // v0.1.76 the Forge-Book
            "abyss",     // v0.1.84 A Climber's Notes
            "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm", "farm",
            "farm", "farm", "farm", "farm", "farm", "farm",   /* v0.1.109 the Farmer's Logs (the last six are rare) */
            "crypt", "crypt", "crypt", "crypt", "crypt", "crypt", "crypt", "crypt", "crypt", "crypt",   /* v0.1.110 the Eloyion parchments (the last three are rare) */
            "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "yemora",
            "yemora", "yemora", "yemora", "yemora", "yemora", "yemora", "village", "village", "village", "village", "village", "village", "fisher", "fisher", "fisher", "fisher", "fisher", "fisher", "fisher", "fisher", "fisher", "fisher",
            "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn", "mpn",   /* v0.1.136 the Undercity's twenty-five */
            "nexus", "nexus", "nexus", "nexus", "nexus", "nexus", "nexus", "nexus", "nexus", "nexus", "nexus", "nexus"};   /* v0.1.140 the Nexus's twelve */   /* v0.1.115 the Five by name; the empty villages (rare: The Candle of Eons, What the Nexus Is) */   /* v0.1.111 the Archive of Yemora (the last four are rare) */

    /** v0.1.39: the family of books a chest of this loot table holds. */
    public static String familyOf(String lootTable) {
        String t = lootTable == null ? "" : lootTable;
        if (t.startsWith("marshintine:nexus")) return "nexus";   /* v0.1.140 the Nexus's own twelve */
        if (t.startsWith("marshintine:mpn")) return "mpn";   /* v0.1.135 the Marshintine Portal Network */
        if (t.startsWith("marshintine:dwarven")) return "dwarven";
        if (t.startsWith("marshintine:hollow_cathedral")) return "cathedral";
        if (t.startsWith("marshintine:hollow_capital")) return "capital";   // v0.1.50
        if (t.startsWith("marshintine:shattered_echo")) return "echo";      // v0.1.61
        if (t.startsWith("marshintine:deep_sphere")) return "keepers";      // v0.1.63
        if (t.startsWith("marshintine:sky_crypt") || t.startsWith("marshintine:shattered_tower") || t.startsWith("marshintine:tower_crown")) return "crypt";   /* v0.1.105 the Eonfolk; v0.1.106 their tower */
        if (t.startsWith("marshintine:sky_farm")) return "farm";
        if (t.startsWith("marshintine:fishing") || t.startsWith("marshintine:sunken_loch") || t.startsWith("marshintine:sea_temple")) return "fisher";   /* v0.1.116 the Fisher's Logs */
        if (t.startsWith("marshintine:yemora") || t.startsWith("marshintine:crypt_of_eons")) return "yemora";   /* v0.1.111 the Fortress of Yemora */   /* v0.1.109 the Sky farmsteads */
        if (t.startsWith("marshintine:ember_forge")) return "keepers";      // v0.1.76
        if (t.startsWith("marshintine:abyss")) return "abyss";              // v0.1.84
        if (t.startsWith("marshintine:hollow")) return "hollow";
        if (t.startsWith("marshintine:old_keep")) return "keep";
        if (t.contains("village")) return "village";
        if (t.startsWith("marshintine:complex") || t.contains("mineshaft") || t.contains("ore_heading") || t.contains("spider_gallery") || t.contains("slate_dungeon")) return "deep";
        if (t.contains("sky_island") || t.contains("watchtower")) return "sky";
        return "classic";
    }

    /** How many of {@link #JOURNALS} are the classic explorer journals (the rest are Dwarven City journals, v0.1.14). */
    static final int CLASSIC_JOURNALS = 5;

    /** A 1-based journal number for a chest of the given loot table: Dwarven City chests get Dwarven journals. */
    public static int pickJournal(String lootTable, java.util.Random rng) {
        String fam = familyOf(lootTable);
        java.util.List<Integer> pool = new java.util.ArrayList<>();
        boolean wantRare = rng.nextInt(100) < RARE_PERCENT;   /* v0.1.109: rare, one-of-a-kind books turn up about one time in eight */
        for (int i = 0; i < FAMILY.length; i++) if (FAMILY[i].equals(fam) && rare(i + 1) == wantRare) pool.add(i + 1);
        if (pool.isEmpty()) for (int i = 0; i < FAMILY.length; i++) if (FAMILY[i].equals(fam)) pool.add(i + 1);
        if (pool.isEmpty()) for (int i = 0; i < CLASSIC_JOURNALS; i++) pool.add(i + 1);
        return pool.get(rng.nextInt(pool.size()));   // v0.1.39: each kind of place has its own books
    }

    public static int journalCount() { return JOURNALS.length; }

    /** v0.1.109: books found only rarely (one chest in eight of their family picks from these). */
    static final java.util.Set<String> RARE = java.util.Set.of("Last Crossing", "For the Knight of Void", "The Engineer's Boy", "A Letter Never Sent", "When the Meadows Burned", "A Battle-Mage Confesses", "The Last Harvest Fair", "A Traveller at the Croft", "The Hidden Harvest God", "The Last Eloyion", "A Knight's Oath", "Ledger of the Living", "The Fifth Article", "Zariel to the Archive", "The Heart of Eons", "Vesprinc's Letter", "The Candle of Eons", "What the Nexus Is", "Scortin's Last Letter", "The Changed Fish", "The Quiet Gate", "The Crown's Last Decree");
    public static final int RARE_PERCENT = 12;
    /** Whether the k-th journal (1-based) is a rare find. */
    public static boolean rare(int k) { return k >= 1 && k <= JOURNALS.length && RARE.contains(JOURNALS[k - 1][0]); }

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
        if (MarshintineLoreScrolls.isSealed(tag)) {   // v0.1.144: a sealed scroll, its seal broken here
            Book g = MarshintineLoreScrolls.write(tag, worldSeed, x, z, s);
            g.id = newId(); maxIssued = g.id;
            save(g);
            return g;
        }
        if (MarshintineLoreGen.isGenerated(tag)) {   // v0.1.39: a book written for this one chest
            Book g = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumberOf(tag));
            g.id = newId(); maxIssued = g.id;
            for (int i = 0; i < g.pages.size(); i++) g.pages.set(i, fillIn(g.pages.get(i), worldSeed));
            save(g);
            return g;
        }
        int k = -tag;
        Book b = prewritten(k);
        b.id = newId(); maxIssued = b.id;
        for (int i = 0; i < b.pages.size(); i++) b.pages.set(i, fillIn(b.pages.get(i), worldSeed));   // v0.1.39: this world's places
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

    /** v0.1.39: fills a book's place-holders with this world's places ({CATHEDRAL}: the Hollow Cathedral's X and Z). */
    public static String fillIn(String page, long worldSeed) {
        if (!page.contains("{CATHEDRAL}")) return page;
        String where = "the far edge of the isles";
        if (MarshintineHollowCathedral.on(MarshintineTerrainGen.active)) {
            MarshintineHollowCathedral.Site c = MarshintineHollowCathedral.site(worldSeed);
            where = "X " + MarshintineHollowCathedral.wx(c, 26, 0) + ", Z " + MarshintineHollowCathedral.wz(c, 26, 0);
        }
        return page.replace("{CATHEDRAL}", where);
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
