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
            "abyss"};    // v0.1.84 A Climber's Notes

    /** v0.1.39: the family of books a chest of this loot table holds. */
    public static String familyOf(String lootTable) {
        String t = lootTable == null ? "" : lootTable;
        if (t.startsWith("marshintine:dwarven")) return "dwarven";
        if (t.startsWith("marshintine:hollow_cathedral")) return "cathedral";
        if (t.startsWith("marshintine:hollow_capital")) return "capital";   // v0.1.50
        if (t.startsWith("marshintine:shattered_echo")) return "echo";      // v0.1.61
        if (t.startsWith("marshintine:deep_sphere")) return "keepers";      // v0.1.63
        if (t.startsWith("marshintine:sky_crypt") || t.startsWith("marshintine:shattered_tower") || t.startsWith("marshintine:tower_crown")) return "crypt";   /* v0.1.105 the Eonfolk; v0.1.106 their tower */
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
        for (int i = 0; i < FAMILY.length; i++) if (FAMILY[i].equals(fam)) pool.add(i + 1);
        if (pool.isEmpty()) for (int i = 0; i < CLASSIC_JOURNALS; i++) pool.add(i + 1);
        return pool.get(rng.nextInt(pool.size()));   // v0.1.39: each kind of place has its own books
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
