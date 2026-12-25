package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.39: procedurally written books of lore. Every journal a chest generates from this is its own: a title, an
 * author and two to four pages of diary entries, warnings, riddles, half-remembered hymns and buried-treasure notes,
 * put together from word lists in the voice of the place it was found (the cathedral, the Hollow, an Old Keep, a
 * village, the deep mines, the sky). A few pages carry real hints about the game.
 *
 * <p>A book is fully described by one number (its "lore number": a 29-bit seed whose low three bits are the family),
 * so it costs nothing to store: a chest slot keeps it as a negative stack tag, exactly like the handwritten journals
 * ({@link MarshintineBooks}). The same number always writes the same book.
 */
public final class MarshintineLoreGen {
    private MarshintineLoreGen() {}

    /** Stack tags at or beyond -PROC_BASE are generated books; smaller negative tags are the handwritten journals. */
    public static final int PROC_BASE = 1 << 30;
    public static final String[] FAMILIES = {"classic", "dwarven", "cathedral", "hollow", "keep", "village", "deep", "sky"};

    /** v0.1.50: a second set of families. Their lore numbers carry bit 29, which no earlier book has, so old books never change. */
    public static final String[] FAMILIES2 = {"capital", "echo", "keepers", "crypt", "mpn"};   /* v0.1.135: the Marshintine Portal Network */   /* v0.1.105: the Sky Crypts of the Eonfolk */   // v0.1.61: the Shattered Echo; v0.1.63: the Keepers of the Glass
    static final int EXT = 1 << 29;

    static int familyIndex(String f) {
        for (int i = 0; i < FAMILIES.length; i++) if (FAMILIES[i].equals(f)) return i;
        for (int i = 0; i < FAMILIES2.length; i++) if (FAMILIES2[i].equals(f)) return 8 + i;
        return 0;
    }

    /** The family a lore number was written for. */
    public static String familyOfLore(int lore) { return lore >= EXT ? FAMILIES2[Math.min(lore & 7, FAMILIES2.length - 1)] : FAMILIES[lore & 7]; }

    /** The lore number for a chest slot: the world, the chest's place and the slot decide it, so each book is unique. */
    public static int loreNumber(String family, long worldSeed, int x, int y, int z, int slot) {
        long h = MarshintineOldKeeps.hash(worldSeed, x, (long) z * 4096 + y, 0x10E0L + slot);
        int seed = (int) ((h >>> 7) & 0x3FFFFFF);   // 26 bits
        int fi = familyIndex(family);
        return fi >= 8 ? EXT | (seed << 3) | (fi - 8) : (seed << 3) | fi;
    }

    /** The negative stack tag that stands for a generated book. */
    public static int tagFor(int loreNumber) { return -(PROC_BASE + loreNumber); }
    public static boolean isGenerated(int tag) { return tag <= -PROC_BASE; }
    public static int loreNumberOf(int tag) { return -tag - PROC_BASE; }

    // ---- word lists (all our own) ---------------------------------------------------------------------------------------------
    static final String[] FIRST = {"Ailsa", "Morag", "Iain", "Fearchar", "Catriona", "Ewan", "Seonaid", "Ruaridh", "Kirsty", "Duncan", "Mairi", "Calum",
            "Eilidh", "Hamish", "Shona", "Lachlan", "Isobel", "Torquil", "Annag", "Murdo", "Flora", "Coinneach", "Beathag", "Gillies"};
    static final String[] SURNAME = {"MacRae", "Gunn", "Matheson", "Ross", "Sinclair", "Urquhart", "Mackay", "Fraser", "Munro", "Bain", "Rait",
            "Grant", "Chisholm", "Lindsay", "Calder", "Rennie", "Lyle", "Dunn", "Rowan", "Strachan"};
    static final String[] NUMBER_WORDS = {"two", "three", "four", "five", "seven", "nine", "eleven", "twelve", "forty", "a hundred"};
    static final String[] ORDINAL = {"first", "second", "third", "fourth", "fifth", "seventh", "ninth", "last"};
    static final String[] TIME = {"at first light", "after the bell", "when the lamps go out", "on the longest night", "before the frost", "at low tide",
            "when nobody is watching", "between one breath and the next", "an hour after midnight", "when the mist comes down"};
    static final String[] DIRECTION = {"north of", "south of", "east of", "west of", "beneath", "behind"};
    static final String[] STONE = {"grey", "pale", "black", "red", "mossy", "split", "flat", "carved"};
    static final String[] COLOUR = {"grey", "violet", "amber", "pale", "black", "red", "green as old copper", "the colour of ash"};

    record Family(String[] titleNouns, String[] places, String[] things, String[] creatures, String[] roles, String[] truths) {}

    static final Family[] FAM = {
        // classic: the Highlands
        new Family(new String[]{"Heather", "the Glen", "the Cairn", "the Loch", "Peat Smoke", "the Drove Road"},
                new String[]{"the cairn", "the loch", "the bog", "the old drove road", "the standing stone", "the ford", "the ruined bothy"},
                new String[]{"a silver brooch", "my father's dirk", "a jar of honey", "a rose crystal", "the deed to the croft", "a lock of hair"},
                new String[]{"the coos", "a wolf", "the drovi", "the crows", "a skeleton swordsman", "the bog slime"},
                new String[]{"Drover", "Crofter", "Shepherd", "Ferryman", "Cairn-keeper"},
                new String[]{"A rose crystal set in slate glows near as well as a lamp and never needs oil.",
                        "The ground that looks firmest by the loch swallows a boot whole.",
                        "Bones from the old ruins grind down to a meal the crops are glad of."}),
        // dwarven
        new Family(new String[]{"the Forge", "the Fourth Gallery", "the Runewright", "Cold Iron", "the Deep Hall"},
                new String[]{"the forge", "the aqueduct", "the fourth gallery", "the slate door", "the deep stair", "the vault"},
                new String[]{"a master runestone", "the forge key", "a bar of rose gold", "the gallery ledger", "my hammer"},
                new String[]{"the pale ones", "the deep miners", "the gaunt ones", "something with no lamp"},
                new String[]{"Forgemaster", "Runewright", "Gallery Warden", "Lamp-tender"},
                new String[]{"Corundum fired in the Rose Kiln comes out a blank runestone.",
                        "The runic slate glows because each block was cut with a working in it."}),
        // cathedral
        new Family(new String[]{"Vespers", "the Undercroft", "the Rose Window", "the Tenor Bell", "Compline", "the Choir", "the Fallen Spire"},
                new String[]{"the crypt", "the undercroft", "the choir stalls", "the north aisle", "the crossing", "the high altar", "the bell chamber", "the axial chapel"},
                new String[]{"the bell's tongue", "the reliquary", "the choir book", "a candle that will not light", "the sexton's key", "a pane of amber glass"},
                new String[]{"the choir", "the dead", "the Wraith", "something in a pale robe", "the singers"},
                new String[]{"Sexton", "Lay Brother", "Chorister", "Verger", "Glazier", "Bell-ringer"},
                new String[]{"Voidglass ground with rose dust stains red; with a gloamite shard, gold; two of it alone, violet.",
                        "Four hollow bricks dressed square make the pale cathedral stone.",
                        "The thing in the crypt calls the dead four at a time, and no more.",
                        "The bell can be heard far across the Hollow. Follow it."}),
        // the Hollow
        new Family(new String[]{"the Void", "the Isles", "Gloamite", "the Gate", "Mould", "the Drifting Dark"},
                new String[]{"the basalt spires", "the bone barrens", "the gloomcap wood", "the crystal shelf", "the ashen hush", "the root curtains", "the glowmire", "the glass garden"},
                new String[]{"a void eye", "a voidsilver ingot", "the airship's log", "a shard of gloamite", "my compass", "the blueprint"},
                new String[]{"the crawlers", "the drifters", "the Warden", "the mould", "the thing under the isle"},
                new String[]{"Airship Captain", "Spore-gatherer", "Voidwalker", "Rigger", "Naturalist"},
                new String[]{"The grey veins in the mould wake the crawlers if you run or dig nearby.",
                        "Voidglass over a torch makes a lamp.",
                        "Gloamite grows on the undersides of the isles.",
                        "A Wayfinder held in the Hollow points to the cathedral.",
                        "Some of the glass gardens in the void still keep sheep and coos.",
                        "The orbs in the dark are full of ore. Getting back is the hard part."}),
        // the Old Keeps
        new Family(new String[]{"the Keep", "the Gate Hall", "the Cells", "the Library", "the Void Eye", "Old Stone"},
                new String[]{"the gate hall", "the cells", "the library", "the store", "the stair below the stair", "the gatehouse"},
                new String[]{"a void eye", "the key to the cells", "the gate's twelfth eye", "a Wayfinder", "the keeper's chain"},
                new String[]{"the prisoners", "the pale ones", "the keeper", "the thing behind the gate"},
                new String[]{"Keeper", "Librarian", "Turnkey", "Watchman"},
                new String[]{"Twelve void eyes seat in the gate frame; then the dark opens.",
                        "A void eye ringed with cobalt makes a Wayfinder."}),
        // the abandoned villages
        new Family(new String[]{"the Kirk", "the Glen", "Leavings", "the Cellar", "the Last Harvest"},
                new String[]{"the kirk", "the cellar", "the well", "the last house on the left", "the mill", "the byre"},
                new String[]{"the kirk bell's tongue", "the minister's book", "a christening cup", "the cellar key", "salt for the sill"},
                new String[]{"the neighbours", "the thing in the cellar", "the minister", "the children", "nobody"},
                new String[]{"Minister", "Housekeeper", "Miller", "Schoolmistress"},
                new String[]{"Milk, sugar, an egg and wheat make a cake for the ceilidh."}),
        // the deep mines
        new Family(new String[]{"the Lower Heading", "Chalk", "the Seam", "the Gallery", "Lamp Oil"},
                new String[]{"the lower heading", "the spider gallery", "the flooded level", "the ore seam", "the cart road", "the shaft"},
                new String[]{"a lamp", "the pony's harness", "a pick with my name on it", "the shift ledger", "a vein of cobalt"},
                new String[]{"the pale miner", "the spiders", "the gaunt one", "the lost miners"},
                new String[]{"Foreman", "Hewer", "Shot-firer", "Pony boy"},
                new String[]{"The pale miner hears boots within sixteen paces and a pick within twenty-four. Creep past him.",
                        "Spiders keep to the galleries; bring a sword and leave the lamps."}),
        // the sky
        new Family(new String[]{"the High Pass", "Weather", "the Citadel", "Cloud", "the Wind"},
                new String[]{"the high pass", "the sky island", "the citadel", "the watchtower", "the cloud line"},
                new String[]{"a glider", "the lightning rod", "a feather from a sky wisp", "the citadel brick", "my spyglass"},
                new String[]{"the sentinel", "the wisps", "the storm", "the wind"},
                new String[]{"Weather-watcher", "Glider-wright", "Tower Warden", "Shepherd of the High Pass"},
                new String[]{"Lightning loves the tallest thing on the hill: put up a rod.",
                        "A glider will hold you a long while above the clouds."}),
    };

    /** v0.1.50: the second set, index-aligned with {@link #FAMILIES2}. */
    static final Family[] FAM2 = {
        // the Drowned Capital
        new Family(new String[]{"the Capital", "the Regent", "the Drowning", "the Last Decree", "the Throne", "Ardcraig", "the Rifts"},
                new String[]{"the throne room", "the palace stair", "the north gate", "the fountain square", "the lamplighters' lane", "the counting house", "the rift bridge", "the spire"},
                new String[]{"the Regent's seal", "the city charter", "a lamplighter's pole", "the census roll", "the treasury key", "a crown with one stone missing"},
                new String[]{"the Regent", "the court", "the dark", "the lamplighters", "the thing on the throne", "the crowds that are not there"},
                new String[]{"Lamplighter", "Court Clerk", "Gate Warden", "Mason", "Herald", "Steward"},
                new String[]{"The Regent never left the palace. Something still sits on the throne.",
                        "The treasury is behind the throne, and the throne is not empty.",
                        "The four avenues meet at the palace. Walk any of them inward.",
                        "The rifts opened in a single night, the night of the Last Decree.",
                        "Every lamp in the city went out at once. The fountains still glow; nobody knows why."}),
        // v0.1.61: the Shattered Echo, the Listening House
        new Family(new String[]{"the Echo", "the Answer", "the Listening", "the Choir", "the Deep Bell", "the Last Hymn", "the Shelves"},
                new String[]{"the nave", "the ninth shelf", "the reading bays", "the apse", "the west door", "the long corridor", "the cellar of hymns", "the bell pit"},
                new String[]{"a tuning fork of black iron", "the catalogue", "a choirbook with no notes in it", "the Abbess's ring", "a candle that will not light", "a page of silence"},
                new String[]{"the Echo", "the answer", "the choir that kept singing", "something under the floor", "the listeners", "a voice like my own"},
                new String[]{"Archivist", "Chorister", "Abbess", "Novice", "Bell-keeper", "Copyist"},
                new String[]{"They sang down into the rock to hear what sang back. Something did.",
                        "The lava behind the windows was put there on purpose. Light that no one has to tend.",
                        "The Abbess kept the best books by the altar, where the Echo would not reach.",
                        "Do not sing in the nave. It is still listening.",
                        "The corridor from the west door once led all the way up. It does not now."}),
        // v0.1.63: the Keepers of the Glass, who made the biospheres in the Hollow and the Kept Gardens deep below
        new Family(new String[]{"the Glass", "the Gardens", "the Keeping", "NeroStone", "the Seed Vault", "the Two Sets", "the Long Dark"},
                new String[]{"the void garden", "the deep garden", "the glassworks", "the seed vault", "the lamp room", "the bridge", "the potting shed", "the far sphere"},
                new String[]{"a pane of the first glass", "a pouch of heather seed", "a NeroStone the size of a fist", "the planting rota", "a lamb's bell", "the Keepers' key"},
                new String[]{"the dark", "the long winter", "the Hollow", "the gardeners who stayed", "the sheep", "the ones who went up"},
                new String[]{"Glasswright", "Gardener", "Keeper of the Lamps", "Shepherd", "Seed-warden", "Apprentice"},
                new String[]{"There are two sets of gardens: one adrift in the Hollow, one buried under the world. If one is lost, the other remembers.",
                        "We could not carry the sun down, so we made one. NeroStone keeps the days turning even here.",
                        "Every garden was planted from the same seed vault. The heather in the void and the heather in the deep are sisters.",
                        "The glass is thicker in the deep gardens. The rock is heavier than the dark.",
                        "The Keepers went up when the work was done. The gardens did not need us any more. The sheep say otherwise."}),
        // v0.1.105: the Eonfolk, who built the Temples of Eon and buried their dead in the isles, near the sun
        new Family(new String[]{"the Eonfolk", "the Last Sun", "the Long Morning", "Sky Brick", "the Tower", "the Starfall", "the Quiet Rock"},
                new String[]{"the temple of Eon", "the crypt under the meadow", "the long plains", "the Crokelins", "the battle tower", "the cloud road", "the foot of the Tower", "the crater"},
                new String[]{"a Sky Key worn smooth", "a lamp of Sunshard", "the temple's gold", "a Zephyrite ring", "a quantum shard that hums", "the funeral bell", "a feather from a cloud ram"},
                new String[]{"the falling stars", "the Golem in the tower", "the shardlings", "the dark below the clouds", "the ones who fell", "the sun that would not set"},
                new String[]{"Brickwright", "Grave-keeper", "Lamp-warden", "Star-watcher", "Cloud-shepherd", "Tower Mason", "Mourner"},
                new String[]{"We bury our dead in the rock of the isles, so they lie close to the sun and never fall.",
                        "A grave-light in the grass marks every crypt. Dig straight down beneath it.",
                        "The sun stopped in the long morning, the year the Tower broke. It has not moved since.",
                        "The Tower of Marshintine ran from the highest cloud to the lowest rock. Only its pieces stand now.",
                        "The stars still fall on the isles. Where they land the rock turns to astral metal.",
                        "We set a Golem at the top of every watchtower. They do not know the war is over."}),
        // v0.1.135: the Marshintine Portal Network, of the Kingdom of Tineri: timetables, tickets and notices from the villages
        new Family(new String[]{"the Nexus", "the Ring", "the Network", "the Last Timetable", "Tineri", "the Brass Wheel", "the Key"},
                new String[]{"the MPN station", "the trading post", "the hub at the crossroads", "the city gate", "the platform", "the ticket hall", "the Nexus market", "the long concourse"},
                new String[]{"a Nexus Portal Key", "a punched ticket", "the station clock", "a timetable for the summer crossings", "a brass token of Tineri", "a porter's lamp", "the stationmaster's ledger"},
                new String[]{"the war", "the famine", "the closing of the stations", "the dark portals", "the queue at the gate", "the last crossing"},
                new String[]{"Stationmaster", "Porter", "Clerk of the Network", "Lamplighter", "Ticket Inspector", "Traveller", "Courier of Tineri"},
                new String[]{"The Nexus can be seen from every field in Marshintine. On a clear night you can count its lamps.",
                        "No one walks to the Nexus. You need a Nexus Portal Key, and a station of the Network to use it in.",
                        "The Marshintine Portal Network runs stations at every hub, trading post and main city of the Kingdom of Tineri.",
                        "There are great gates in the other realms that open straight onto the Nexus. Few have ever seen one.",
                        "The Nexus is a market and a meeting place. There is no arena there, whatever the children say.",
                        "Every portal on the Nexus goes somewhere. When the war came, one by one they went dark.",
                        "Half the village went up to the Nexus on the last crossing. We were not on the list."}),
    };

    // ---- writing a book ---------------------------------------------------------------------------------------------------
    /** Writes the book for a lore number. */
    public static MarshintineBooks.Book generate(int lore) {
        Random r = new Random(lore * 0x9E3779B97F4A7C15L + 0x10E);
        Family f = lore >= EXT ? FAM2[Math.min(lore & 7, FAM2.length - 1)] : FAM[Math.floorMod(lore, 8)];
        MarshintineBooks.Book b = new MarshintineBooks.Book();
        b.pages.clear();
        b.signed = true;
        b.author = r.nextInt(3) == 0 ? "The " + pick(r, f.roles()) : r.nextInt(5) == 0 ? "No name" : pick(r, FIRST) + " " + pick(r, SURNAME);
        String t = title(r, f);
        if (t.length() > MarshintineBooks.MAX_TITLE) t = "Of " + cap(pick(r, f.titleNouns()).replaceFirst("^the ", ""));   // never cut a title off mid-phrase
        b.title = clip(t, MarshintineBooks.MAX_TITLE);
        int pages = 2 + r.nextInt(3);
        boolean hinted = false;
        for (int p = 0; p < pages; p++) {
            String page;
            if (!hinted && r.nextInt(3) == 0) { page = hint(r, f); hinted = true; }
            else page = switch (r.nextInt(6)) {
                case 0 -> diary(r, f);
                case 1 -> warning(r, f);
                case 2 -> riddle(r, f);
                case 3 -> buried(r, f);
                case 4 -> hymn(r, f);
                default -> omen(r, f);
            };
            b.pages.add(clip(page, MarshintineBooks.MAX_PAGE_CHARS));
        }
        if (r.nextInt(4) == 0) b.pages.add(pick(r, ENDINGS));
        return b;
    }

    static final String[] ENDINGS = {"The rest of the pages have been torn out.", "The last page is blank, but it has been pressed so hard with a pen that the words show through backwards.",
            "Someone has written underneath, in a different hand: it was not enough.", "The ink on the final page is still wet.", "Do not lend this book."};

    static String title(Random r, Family f) {
        String n = pick(r, f.titleNouns());
        return switch (r.nextInt(6)) {
            case 0 -> "Notes on " + n;
            case 1 -> "The " + cap(pick(r, ORDINAL)) + " Book of " + n;
            case 2 -> "Of " + n;
            case 3 -> "Psalm of " + n;
            case 4 -> "Ledger of " + n;
            default -> "Against " + n;
        };
    }

    static String diary(Random r, Family f) {
        int day = 2 + r.nextInt(90);
        String a = "Day " + day + ". " + cap(pick(r, f.creatures())) + " came " + pick(r, TIME) + ". I hid in " + pick(r, f.places()) + ".";
        String b = "Day " + (day + 1 + r.nextInt(3)) + ". " + pick(r, new String[]{"Nothing came.", "The same again, but closer.", "I counted " + pick(r, NUMBER_WORDS) + " of them.",
                "I have stopped writing down what I hear.", "I went back for " + pick(r, f.things()) + ". It was gone."});
        return a + "\n\n" + b;
    }

    static String warning(Random r, Family f) {
        String[][] acts = {{"go down to " + pick(r, f.places()) + " alone", "go"}, {"follow the light " + pick(r, TIME), "follow it"}, {"answer if it calls you by name", "answer"},
                {"carry " + pick(r, f.things()) + " past " + pick(r, f.places()), "carry it"}, {"count " + pick(r, f.creatures()) + " aloud", "count them"}};
        String[] act = acts[r.nextInt(acts.length)];
        String cons = pick(r, new String[]{"do it quickly", "do not look back", "leave something behind for " + pick(r, f.creatures()), "know that " + pick(r, f.creatures()) + " will know", "write your name here first"});
        return "Do not " + act[0] + ". Or " + act[1] + ", and " + cons + ".";
    }

    static String riddle(Random r, Family f) {
        String[][] pairs = {{"a crown", "head"}, {"an eye", "face"}, {"a mouth", "voice"}, {"a door", "house"}, {"a bell", "tongue"}, {"a road", "end"}, {"teeth", "hunger"}, {"a choir", "song"}};
        String[] a = pairs[r.nextInt(pairs.length)], b = pairs[r.nextInt(pairs.length)];
        while (b == a) b = pairs[r.nextInt(pairs.length)];
        return "I have " + a[0] + " and no " + a[1] + ". I have " + b[0] + " and no " + b[1] + ". I wait in " + pick(r, f.places()) + " " + pick(r, TIME) + ". What am I?\n\n" +
                pick(r, new String[]{"The answer is written on the next page.", "The answer has been scratched out.", "(Someone has written: " + pick(r, f.creatures()) + "?)", "Nobody has answered yet."});
    }

    static String buried(Random r, Family f) {
        return "I buried " + pick(r, f.things()) + " " + pick(r, DIRECTION) + " " + pick(r, f.places()) + ", " + pick(r, NUMBER_WORDS) + " paces, under the " + pick(r, STONE) + " stone. "
                + pick(r, new String[]{"If I do not come back for it, it is yours.", "Dig " + pick(r, TIME) + ", not before.", "Leave the other one where it is.", "It is still warm."});
    }

    static String hymn(Random r, Family f) {
        String n = pick(r, f.titleNouns()).replaceFirst("^the ", "");
        return pick(r, new String[]{"Glass of " + pick(r, COLOUR) + ", glass of night,", "Keep the " + n + ", keep the light,", "Ring the " + n + " and ring it low,"}) + "\n"
                + pick(r, new String[]{"none of them day,", "those who sing below,", "and turn the page away,", "and do not say its name,"}) + "\n"
                + pick(r, new String[]{"and the choir sang on without us.", "and the " + n + " remembered.", "and nothing answered back.", "and " + pick(r, f.creatures()) + " kept time."});
    }

    static String omen(Random r, Family f) {
        return "At " + pick(r, f.places()) + " " + pick(r, TIME) + ", " + pick(r, new String[]{"everything was quieter than it should be", "the air smelled of " + pick(r, new String[]{"rain", "candle smoke", "mould", "cold iron", "the sea"}), "there was one more door than yesterday", "the light turned " + pick(r, COLOUR)})
                + ". " + pick(r, new String[]{"I said nothing to the others.", "The " + pick(r, ORDINAL) + " sign. There will be " + pick(r, NUMBER_WORDS) + ".", "My grandmother had a word for this. I have forgotten it.", "I am writing this down so that I believe it."});
    }

    static String hint(Random r, Family f) {
        String pre = pick(r, new String[]{"One true thing, so you know the rest is true: ", "I learned this the hard way: ", "Remember this, if nothing else: ", ""}), t = pick(r, f.truths());
        return pre.isEmpty() ? t : pre + Character.toLowerCase(t.charAt(0)) + t.substring(1);
    }

    static String pick(Random r, String[] a) { return a[r.nextInt(a.length)]; }
    static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    /** Shortens to n characters at a sentence or word boundary. */
    static String clip(String s, int n) {
        if (s.length() <= n) return s;
        String t = s.substring(0, n);
        int cut = Math.max(t.lastIndexOf(". "), t.lastIndexOf(".\n"));
        if (cut > n / 2) return t.substring(0, cut + 1);
        int sp = t.lastIndexOf(' ');
        return (sp > 0 ? t.substring(0, sp) : t).trim();
    }
}
