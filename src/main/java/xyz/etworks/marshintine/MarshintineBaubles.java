package xyz.etworks.marshintine;

import java.util.Random;

/**
 * v0.1.112 Baubles: eight accessory slots beside the inventory, heart canisters, and packs worn on the back.
 *
 * <ul>
 *   <li><b>Slots</b>: an amulet, two rings, a belt, two charms, the back and the head. Each takes only its own kind of
 *       bauble. The Eloyion Wings and the packs go on the back, and the Rose Gold Charm hangs in a charm slot.</li>
 *   <li><b>Heart canisters</b>: use one to raise your health for good. A Heartglass Canister adds a heart (up to ten),
 *       and an Eon Canister adds two (up to five). Heart Shards fall from monsters, three in a hundred, and from every
 *       boss.</li>
 *   <li><b>Packs</b>: a Highland Satchel, a Drover's Rucksack or a Delver's Pack opens a backpack of 18, 27 or 36
 *       slots without carrying the old backpack. A pack only comes off when the slots it alone holds are empty.</li>
 * </ul>
 *
 * <p>The worn baubles are mirrored into {@link #worn} every tick so the game's hooks can ask about them cheaply.</p>
 */
public final class MarshintineBaubles {
    private MarshintineBaubles() {}

    public static final int HEART_SHARD = 571, HEART_CANISTER = 572, EON_CANISTER = 573;
    public static final int SATCHEL = 574, RUCKSACK = 575, DELVERS_PACK = 576;
    public static final int LOCKET = 577, FURROW = 578, SEEKER = 579, WARDING = 580;
    public static final int STAG_RING = 581, MINER_BAND = 582, EMBER_RING = 583, LOCH_RING = 584, DUELIST_RING = 585;
    public static final int FORAGER_BELT = 586, DROVER_BELT = 587, HEARTH_GIRDLE = 588;
    public static final int FEATHER_CHARM = 589, LUCKPENNY = 590, HARE_CHARM = 591, ROWAN_CHARM = 592, WOLF_FANG = 593;
    public static final int FISHER_CAP = 594, CIRCLET = 595;
    /** v0.1.117 the fishing baubles, and the Loch Pearl they are set with. */
    public static final int LOCH_PEARL = 624, ANGLER_CHARM = 625, PEARL_RING = 626, TIDEWARDEN = 627, NETMAKER_BELT = 628;
    public static final int FISH_FIRST = LOCH_PEARL, FISH_LAST = NETMAKER_BELT;
    public static final int FIRST_ITEM = HEART_SHARD, LAST_ITEM = CIRCLET;
    public static final int ROSE_CHARM = 93, BACKPACK = 41;

    /** The slots, in order: amulet, ring, ring, belt, charm, charm, back, head. */
    public static final int SLOTS = 8;
    public static final int AMULET = 0, RING = 1, BELT = 2, CHARM = 3, BACK = 4, HEAD = 5;
    public static final int[] SLOT_KIND = {AMULET, RING, RING, BELT, CHARM, CHARM, BACK, HEAD};
    public static final String[] SLOT_NAME = {"AMULET", "RING", "RING", "BELT", "CHARM", "CHARM", "BACK", "HEAD"};
    public static final int MAX_HEARTS = 10, MAX_EONS = 5, PACK_EXTRA = 18;

    /** What kind of slot an item goes in, or -1. */
    public static int kindOf(int id) {
        id &= 0xFFFF;
        if (id >= SATCHEL && id <= DELVERS_PACK || id == MarshintineEloyion.WINGS) return BACK;
        if (id >= LOCKET && id <= WARDING) return AMULET;
        if (id >= STAG_RING && id <= DUELIST_RING) return RING;
        if (id >= FORAGER_BELT && id <= HEARTH_GIRDLE) return BELT;
        if (id >= FEATHER_CHARM && id <= WOLF_FANG || id == ROSE_CHARM) return CHARM;
        if (id == FISHER_CAP || id == CIRCLET) return HEAD;
        if (id == ANGLER_CHARM) return CHARM; if (id == PEARL_RING) return RING; if (id == TIDEWARDEN) return AMULET; if (id == NETMAKER_BELT) return BELT;   /* v0.1.117 */
        return -1;
    }

    public static boolean isBauble(int id) { return kindOf(id) >= 0; }

    /** What a bauble or canister does, for its tooltip (" - ..."), or "". */
    public static String tip(int id) {
        String s = switch (id & 0xFFFF) {
            case HEART_SHARD -> "CRAFT INTO CANISTERS";
            case HEART_CANISTER -> "USE: +1 HEART FOR GOOD";
            case EON_CANISTER -> "USE: +2 HEARTS FOR GOOD";
            case SATCHEL -> "BACK: 18-SLOT PACK";
            case RUCKSACK -> "BACK: 27-SLOT PACK";
            case DELVERS_PACK -> "BACK: 36-SLOT PACK";
            case LOCKET -> "AMULET: +2 HEARTS";
            case FURROW -> "AMULET: +25% DOUBLE HARVEST";
            case SEEKER -> "AMULET: +25% EXPERIENCE";
            case WARDING -> "AMULET: -12% DAMAGE";
            case STAG_RING -> "RING: +10% SPEED";
            case MINER_BAND -> "RING: +20% DIGGING";
            case EMBER_RING -> "RING: HALF BURNING";
            case LOCH_RING -> "RING: DOUBLE BREATH";
            case DUELIST_RING -> "RING: +1 DAMAGE";
            case FORAGER_BELT -> "BELT: PULL ITEMS FROM AFAR";
            case DROVER_BELT -> "BELT: -30% HUNGER";
            case HEARTH_GIRDLE -> "BELT: SLOW MENDING";
            case FEATHER_CHARM -> "CHARM: HALF FALL DAMAGE";
            case LUCKPENNY -> "CHARM: MORE MONSTER LOOT";
            case HARE_CHARM -> "CHARM: HIGHER JUMPS";
            case ROWAN_CHARM -> "CHARM: -10% DAMAGE";
            case WOLF_FANG -> "CHARM: +1 DAMAGE";
            case FISHER_CAP -> "HEAD: FISH BITE SOONER";
            case CIRCLET -> "HEAD: MENDING";
            case LOCH_PEARL -> "SET IT IN A PEARL RING";
            case ANGLER_CHARM -> "CHARM: MORE FISHING TREASURE";
            case PEARL_RING -> "RING: FISH BITE SOONER";
            case TIDEWARDEN -> "AMULET: TREASURE AND BIGGER CATCHES";
            case NETMAKER_BELT -> "BELT: SOMETIMES A DOUBLE CATCH";
            default -> "";
        };
        return s.isEmpty() ? "" : " - " + s;
    }

    /** Whether the item may go in the slot. */
    public static boolean fits(int slot, int id) { return slot >= 0 && slot < SLOTS && id != 0 && kindOf(id) == SLOT_KIND[slot]; }

    // ------------------------------------------------------------------ what is worn

    static final int[] worn = new int[SLOTS];
    static int hearts, eons;

    /** Copies the worn baubles and the canisters used (called every tick, and on load). */
    public static void sync(int[] baubles, int heartCount, int eonCount) {
        for (int i = 0; i < SLOTS; i++) worn[i] = baubles == null || i >= baubles.length ? 0 : baubles[i] & 0xFFFF;
        hearts = Math.max(0, Math.min(MAX_HEARTS, heartCount)); eons = Math.max(0, Math.min(MAX_EONS, eonCount));
    }

    public static void reset() { java.util.Arrays.fill(worn, 0); hearts = 0; eons = 0; regenClock = 0; }

    /** Whether a bauble is worn. */
    public static boolean has(int id) { for (int w : worn) if (w == id) return true; return false; }

    /** How many of a bauble are worn (two rings or two charms of a kind count twice). */
    public static int count(int id) { int n = 0; for (int w : worn) if (w == id) n++; return n; }

    // ------------------------------------------------------------------ saving

    /** Copies the menu's baubles, canisters and pack into a player record. */
    public static void toPlayer(BetaMenuSystem m, MarshintinePlayerData.Player p) {
        System.arraycopy(m.baubleIds, 0, p.baubles, 0, SLOTS); System.arraycopy(m.baubleTags, 0, p.baubleTags, 0, SLOTS);
        p.hearts = m.heartCanisters; p.eons = m.eonCanisters;
        System.arraycopy(m.packIds, 0, p.packIds, 0, PACK_EXTRA); System.arraycopy(m.packCounts, 0, p.packCounts, 0, PACK_EXTRA); System.arraycopy(m.packTags, 0, p.packTags, 0, PACK_EXTRA);
    }

    /** Copies a player record's baubles, canisters and pack into the menu (and mirrors them for the hooks). */
    public static void fromPlayer(BetaMenuSystem m, MarshintinePlayerData.Player p) {
        for (int i = 0; i < SLOTS; i++) { int id = p.baubles[i]; boolean ok = id == 0 || fits(i, id); m.baubleIds[i] = ok ? id : 0; m.baubleTags[i] = ok ? p.baubleTags[i] : 0; }
        m.heartCanisters = Math.max(0, Math.min(MAX_HEARTS, p.hearts)); m.eonCanisters = Math.max(0, Math.min(MAX_EONS, p.eons));
        System.arraycopy(p.packIds, 0, m.packIds, 0, PACK_EXTRA); System.arraycopy(p.packCounts, 0, m.packCounts, 0, PACK_EXTRA); System.arraycopy(p.packTags, 0, m.packTags, 0, PACK_EXTRA);
        sync(m.baubleIds, m.heartCanisters, m.eonCanisters);
    }

    // ------------------------------------------------------------------ effects

    /** Extra health (half-hearts) from canisters and the Heartglass Locket. */
    public static int bonusMaxHp() { return hearts * 2 + eons * 4 + (has(LOCKET) ? 4 : 0); }

    /** Damage from any blow: the Warding Amulet takes 12%, each Rowan Charm 10% more. */
    public static float hitScale() { float s = has(WARDING) ? 0.88f : 1f; for (int i = 0; i < count(ROWAN_CHARM); i++) s *= 0.90f; return s; }

    /** Fall damage: each Feather Charm halves it. */
    public static int fall(int dmg) { for (int i = 0; i < count(FEATHER_CHARM); i++) dmg /= 2; return dmg; }

    /** Digging speed: each Miner's Band adds 20%. */
    public static float digScale() { return 1f + 0.20f * count(MINER_BAND); }

    /** Walking speed: each Stag's Ring adds 10%. */
    public static double speedScale() { return 1.0 + 0.10 * count(STAG_RING); }

    /** Jump height: a Hare's-foot Charm adds about 12%. */
    public static double jumpScale() { return has(HARE_CHARM) ? 1.06 : 1.0; }

    /** How long a breath lasts under water: each Loch Ring doubles it. */
    public static float airScale() { return 1 << Math.min(2, count(LOCH_RING)); }

    /** Burning: an Ember Ring halves it (with chance rounding), two put it out. */
    public static int burn(int dmg, Random rng) {
        int n = count(EMBER_RING);
        if (dmg <= 0 || n == 0) return dmg;
        if (n >= 2) return 0;
        int half = dmg / 2; if ((dmg & 1) == 1 && rng.nextBoolean()) half++;
        return half;
    }

    /** Extra melee damage: a Duelist's Ring and a Wolf-fang Charm each add one. */
    public static float meleeBonus() { return count(DUELIST_RING) + count(WOLF_FANG); }

    /** How far loose items fly to you: the Forager's Belt reaches three times as far. */
    public static double pullScale() { return has(FORAGER_BELT) ? 3.0 : 1.0; }

    /** Hunger: the Drover's Belt makes it drain 30% slower. */
    public static float hungerScale() { return has(DROVER_BELT) ? 0.7f : 1f; }

    /** Experience: the Seeker's Amulet adds a quarter. */
    public static int xp(int amount) { return has(SEEKER) && amount > 0 ? amount + Math.max(1, amount / 4) : amount; }

    /** Extra chance of a double harvest from the Amulet of the Furrow. */
    public static double harvestBonus() { return has(FURROW) ? 0.25 : 0.0; }

    /** Each Luckpenny Charm gives a monster a 15% chance of an extra roll of loot. */
    public static int extraLootRolls(Random rng) { int n = 0; for (int i = 0; i < count(LUCKPENNY); i++) if (rng.nextDouble() < 0.15) n++; return n; }

    /** How fast fish bite: the Fisher's Cap makes them bite 60% sooner, each Pearl Ring 12% more. */
    public static float biteScale() { return (has(FISHER_CAP) ? 1.6f : 1f) * (1f + 0.12f * count(PEARL_RING)); }

    /** v0.1.117: how much likelier treasure is: three points for each Angler's Charm, five for the Tidewarden Amulet. */
    public static double treasureBonus() { return 0.03 * count(ANGLER_CHARM) + (has(TIDEWARDEN) ? 0.05 : 0); }

    /** v0.1.117: the chance of one more fish from the Tidewarden Amulet. */
    public static double extraFishChance() { return has(TIDEWARDEN) ? 0.15 : 0; }

    /** v0.1.117: the chance the Net-Maker's Belt doubles a catch of fish. */
    public static double doubleCatchChance() { return has(NETMAKER_BELT) ? 0.20 : 0; }

    static float regenClock;

    /** Health mended this tick: the Highland Circlet heals one every 8 seconds, the Girdle of the Hearth every 12 (together, faster). */
    public static int regen(float dt, boolean hurt) {
        double rate = (has(CIRCLET) ? 1 / 8.0 : 0) + (has(HEARTH_GIRDLE) ? 1 / 12.0 : 0);
        if (rate <= 0 || !hurt) { regenClock = 0; return 0; }
        regenClock += dt * rate;
        int n = (int) (regenClock + 1e-6); regenClock -= n;
        return n;
    }

    // ------------------------------------------------------------------ packs

    /** The backpack a worn pack opens. */
    public static int packSize(int id) { return switch (id & 0xFFFF) { case SATCHEL -> 18; case RUCKSACK -> 27; case DELVERS_PACK -> 36; default -> 0; }; }

    /** How many backpack slots are open: the old backpack carried gives 18, a pack on the back its own size. */
    public static int capacity(boolean carryingBackpack, int back) { return Math.max(carryingBackpack ? 18 : 0, packSize(back)); }

    /**
     * Whether the back slot may change from its pack to another item: every slot the new capacity loses must be empty
     * (the backpack's own 18 and the pack's extra 18).
     */
    public static boolean mayChangeBack(boolean carryingBackpack, int oldBack, int newBack, int[] backCounts, int[] packCounts) {
        int now = capacity(carryingBackpack, oldBack), next = capacity(carryingBackpack, newBack);
        for (int i = next; i < now; i++) {
            int c = i < 18 ? (backCounts == null ? 0 : backCounts[i]) : (packCounts == null ? 0 : packCounts[i - 18]);
            if (c != 0) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ canisters and shards

    /** Uses a canister: {hearts, eons} after, or null when it can't be used (not a canister, or already full). */
    public static int[] useCanister(int id, int heartCount, int eonCount) {
        id &= 0xFFFF;
        if (id == HEART_CANISTER && heartCount < MAX_HEARTS) return new int[]{heartCount + 1, eonCount};
        if (id == EON_CANISTER && eonCount < MAX_EONS) return new int[]{heartCount, eonCount + 1};
        return null;
    }

    /** Heart Shards a slain mob leaves: three in a hundred monsters drop one, every boss two to four. */
    public static int shards(int kind, boolean baby, Random rng) {
        if (baby) return 0;
        if (MarshintineBosses.isBoss(kind)) return 2 + rng.nextInt(3);
        if (MarshintineHostiles.isHostile(kind)) return rng.nextInt(100) < 3 ? 1 : 0;
        return 0;
    }

    // ------------------------------------------------------------------ recipes

    static final int COBALT = 85, ROSE_GOLD = 87, AMETHYST = 86, STRING = 140, FEATHER = 142, LEATHER = 184, BONE = 215, VIAL = 300,
            BREAD = 147, STICK = 12, FISHING_ROD = 139;

    /**
     * Shaped 3 x 3 recipes:
     * <ul>
     *   <li>a ring is four ingots in a plus round its stone;</li>
     *   <li>an amulet is three string over its setting, with its stone below;</li>
     *   <li>a belt is a row of leather, buckle and leather between two string;</li>
     *   <li>a charm is a string over two pieces of its charm, in a column;</li>
     *   <li>a circlet or cap is a crown of five over its centre;</li>
     *   <li>a pack is eight pieces round its core: leather round string makes a satchel, leather round a satchel a
     *       rucksack, cobalt round a rucksack a delver's pack;</li>
     *   <li>a canister is four shards in a plus round a glass vial; an Eon Canister is four Sunshard in a plus and four
     *       Astral Gold at the corners round a Heartglass Canister.</li>
     * </ul>
     */
    public static int[] recipe(int[] grid, int h, int w) {
        if (grid == null || grid.length != h * w) return null;
        int[] p;   // the crafting grid comes trimmed to its filled rows and columns: pad charms and crowns back out
        if (h == 3 && w == 3) p = grid;
        else if (h == 3 && w == 1) p = new int[]{0, grid[0], 0, 0, grid[1], 0, 0, grid[2], 0};
        else if (h == 2 && w == 3) p = new int[]{grid[0], grid[1], grid[2], grid[3], grid[4], grid[5], 0, 0, 0};
        else return null;
        // plus shapes: corners empty, the four sides the same
        if (p[0] == 0 && p[2] == 0 && p[6] == 0 && p[8] == 0 && p[1] != 0 && p[1] == p[3] && p[1] == p[5] && p[1] == p[7]) {
            int a = p[1], c = p[4];
            if (a == HEART_SHARD && c == VIAL) return new int[]{HEART_CANISTER, 1};
            if (a == ROSE_GOLD && c == AMETHYST) return new int[]{STAG_RING, 1};
            if (a == COBALT && c == AMETHYST) return new int[]{MINER_BAND, 1};
            if (a == ROSE_GOLD && c == MarshintineSky.SUNSHARD) return new int[]{EMBER_RING, 1};
            if (a == COBALT && c == VIAL) return new int[]{LOCH_RING, 1};
            if (a == COBALT && c == BONE) return new int[]{DUELIST_RING, 1};
        }
        if (p[1] == MarshintineSky.SUNSHARD && p[3] == MarshintineSky.SUNSHARD && p[5] == MarshintineSky.SUNSHARD && p[7] == MarshintineSky.SUNSHARD
                && p[0] == MarshintineStarfall.ASTRAL_GOLD && p[2] == MarshintineStarfall.ASTRAL_GOLD && p[6] == MarshintineStarfall.ASTRAL_GOLD && p[8] == MarshintineStarfall.ASTRAL_GOLD
                && p[4] == HEART_CANISTER) return new int[]{EON_CANISTER, 1};
        // rings of eight round a core
        boolean ring = p[0] != 0; for (int i = 0; i < 9; i++) if (i != 4) ring &= p[i] == p[0];
        if (ring) {
            if (p[0] == LEATHER && p[4] == STRING) return new int[]{SATCHEL, 1};
            if (p[0] == LEATHER && p[4] == SATCHEL) return new int[]{RUCKSACK, 1};
            if (p[0] == COBALT && p[4] == RUCKSACK) return new int[]{DELVERS_PACK, 1};
        }
        // amulets: three string, the setting, the stone
        if (p[0] == STRING && p[1] == STRING && p[2] == STRING && p[3] == 0 && p[5] == 0 && p[6] == 0 && p[8] == 0) {
            if (p[4] == ROSE_GOLD && p[7] == HEART_SHARD) return new int[]{LOCKET, 1};
            if (p[4] == ROSE_GOLD && p[7] == MarshintineSkyFarm.BLOOMGRAIN) return new int[]{FURROW, 1};
            if (p[4] == COBALT && p[7] == AMETHYST) return new int[]{SEEKER, 1};
            if (p[4] == COBALT && p[7] == MarshintineSky.ZEPHYRITE) return new int[]{WARDING, 1};
        }
        // belts: string, then leather - buckle - leather, then string
        if (p[0] == 0 && p[1] == STRING && p[2] == 0 && p[3] == LEATHER && p[5] == LEATHER && p[6] == 0 && p[7] == STRING && p[8] == 0) {
            if (p[4] == COBALT) return new int[]{FORAGER_BELT, 1};
            if (p[4] == BREAD) return new int[]{DROVER_BELT, 1};
            if (p[4] == HEART_SHARD) return new int[]{HEARTH_GIRDLE, 1};
        }
        // charms: a string over two pieces, down the middle
        if (p[0] == 0 && p[2] == 0 && p[3] == 0 && p[5] == 0 && p[6] == 0 && p[8] == 0 && p[1] == STRING) {
            if (p[4] == FEATHER && p[7] == FEATHER) return new int[]{FEATHER_CHARM, 1};
            if (p[4] == ROSE_GOLD && p[7] == ROSE_GOLD) return new int[]{LUCKPENNY, 1};
            if (p[4] == LEATHER && p[7] == FEATHER) return new int[]{HARE_CHARM, 1};
            if (p[4] == STICK && p[7] == MarshintineSkyFarm.GLOW_BERRIES) return new int[]{ROWAN_CHARM, 1};
            if (p[4] == BONE && p[7] == BONE) return new int[]{WOLF_FANG, 1};
        }
        // crowns: a row of three, two at the sides, the centre
        if (p[0] != 0 && p[0] == p[1] && p[0] == p[2] && p[0] == p[3] && p[0] == p[5] && p[6] == 0 && p[7] == 0 && p[8] == 0) {
            if (p[0] == ROSE_GOLD && p[4] == HEART_SHARD) return new int[]{CIRCLET, 1};
            if (p[0] == LEATHER && p[4] == FISHING_ROD) return new int[]{FISHER_CAP, 1};
        }
        // v0.1.117 fishing baubles: the Angler's Charm (string, feather, trout), the Pearl Ring (rose gold round a Loch Pearl), the Net-Maker's Belt (string for a buckle)
        if (p[0] == 0 && p[2] == 0 && p[3] == 0 && p[5] == 0 && p[6] == 0 && p[8] == 0 && p[1] == STRING && p[4] == FEATHER && p[7] == 46) return new int[]{ANGLER_CHARM, 1};
        if (p[0] == 0 && p[2] == 0 && p[6] == 0 && p[8] == 0 && p[1] == ROSE_GOLD && p[3] == ROSE_GOLD && p[5] == ROSE_GOLD && p[7] == ROSE_GOLD && p[4] == LOCH_PEARL) return new int[]{PEARL_RING, 1};
        if (p[0] == 0 && p[1] == STRING && p[2] == 0 && p[3] == LEATHER && p[4] == STRING && p[5] == LEATHER && p[6] == 0 && p[7] == STRING && p[8] == 0) return new int[]{NETMAKER_BELT, 1};
        return null;
    }

    /** One grid of every recipe, for the tests and the audit: {output, the 9 cells}. */
    public static int[][] examples() {
        int Z = MarshintineSky.ZEPHYRITE, S = MarshintineSky.SUNSHARD, G = MarshintineStarfall.ASTRAL_GOLD;
        return new int[][]{
            {HEART_CANISTER, 0, HEART_SHARD, 0, HEART_SHARD, VIAL, HEART_SHARD, 0, HEART_SHARD, 0},
            {EON_CANISTER, G, S, G, S, HEART_CANISTER, S, G, S, G},
            {SATCHEL, LEATHER, LEATHER, LEATHER, LEATHER, STRING, LEATHER, LEATHER, LEATHER, LEATHER},
            {RUCKSACK, LEATHER, LEATHER, LEATHER, LEATHER, SATCHEL, LEATHER, LEATHER, LEATHER, LEATHER},
            {DELVERS_PACK, COBALT, COBALT, COBALT, COBALT, RUCKSACK, COBALT, COBALT, COBALT, COBALT},
            {LOCKET, STRING, STRING, STRING, 0, ROSE_GOLD, 0, 0, HEART_SHARD, 0},
            {FURROW, STRING, STRING, STRING, 0, ROSE_GOLD, 0, 0, MarshintineSkyFarm.BLOOMGRAIN, 0},
            {SEEKER, STRING, STRING, STRING, 0, COBALT, 0, 0, AMETHYST, 0},
            {WARDING, STRING, STRING, STRING, 0, COBALT, 0, 0, Z, 0},
            {STAG_RING, 0, ROSE_GOLD, 0, ROSE_GOLD, AMETHYST, ROSE_GOLD, 0, ROSE_GOLD, 0},
            {MINER_BAND, 0, COBALT, 0, COBALT, AMETHYST, COBALT, 0, COBALT, 0},
            {EMBER_RING, 0, ROSE_GOLD, 0, ROSE_GOLD, S, ROSE_GOLD, 0, ROSE_GOLD, 0},
            {LOCH_RING, 0, COBALT, 0, COBALT, VIAL, COBALT, 0, COBALT, 0},
            {DUELIST_RING, 0, COBALT, 0, COBALT, BONE, COBALT, 0, COBALT, 0},
            {FORAGER_BELT, 0, STRING, 0, LEATHER, COBALT, LEATHER, 0, STRING, 0},
            {DROVER_BELT, 0, STRING, 0, LEATHER, BREAD, LEATHER, 0, STRING, 0},
            {HEARTH_GIRDLE, 0, STRING, 0, LEATHER, HEART_SHARD, LEATHER, 0, STRING, 0},
            {FEATHER_CHARM, 0, STRING, 0, 0, FEATHER, 0, 0, FEATHER, 0},
            {LUCKPENNY, 0, STRING, 0, 0, ROSE_GOLD, 0, 0, ROSE_GOLD, 0},
            {HARE_CHARM, 0, STRING, 0, 0, LEATHER, 0, 0, FEATHER, 0},
            {ROWAN_CHARM, 0, STRING, 0, 0, STICK, 0, 0, MarshintineSkyFarm.GLOW_BERRIES, 0},
            {WOLF_FANG, 0, STRING, 0, 0, BONE, 0, 0, BONE, 0},
            {FISHER_CAP, LEATHER, LEATHER, LEATHER, LEATHER, FISHING_ROD, LEATHER, 0, 0, 0},
            {CIRCLET, ROSE_GOLD, ROSE_GOLD, ROSE_GOLD, ROSE_GOLD, HEART_SHARD, ROSE_GOLD, 0, 0, 0},
        };
    }

    // ------------------------------------------------------------------ art

    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }

    static void disc(int[] t, double cx, double cy, double r, int c, int edge) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy);
            if (d <= r) t[y * 16 + x] = d > r - 1 ? edge : c;
        }
    }

    static void hoop(int[] t, double cx, double cy, double r, double thick, int c, int dark) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy);
            if (d <= r && d >= r - thick) t[y * 16 + x] = (x + y) % 4 == 0 ? dark : c;
        }
    }

    static void heart(int[] t, int ox, int oy, int c, int edge, int shine) {
        String[] rows = {".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};
        for (int y = 0; y < rows.length; y++) for (int x = 0; x < 7; x++) if (rows[y].charAt(x) == 'X') {
            boolean e = x == 0 || x == 6 || y == rows.length - 1 || rows[y].charAt(x - 1) == '.' || rows[y].charAt(x + 1) == '.' || (y > 0 && rows[y - 1].charAt(x) == '.');
            px(t, ox + x, oy + y, e ? edge : c);
        }
        px(t, ox + 1, oy + 1, shine);
    }

    static final int GOLD = 0xFFE8C05A, GOLD_D = 0xFFA87C2A, COB = 0xFF8AA6C8, COB_D = 0xFF4E6A8E, LEA = 0xFF9A6238, LEA_D = 0xFF6A3E1E, STR = 0xFFE6DCC4;

    /** The stone colour of each bauble. */
    static int gem(int id) {
        return switch (id) {
            case STAG_RING, MINER_BAND, SEEKER -> 0xFFB070E0;   // amethyst
            case EMBER_RING -> 0xFFFF9A30;
            case LOCH_RING -> 0xFF60C8E8;
            case DUELIST_RING -> 0xFFEDE6D2;
            case LOCKET, HEARTH_GIRDLE, CIRCLET -> 0xFFE8344A;
            case FURROW -> 0xFFE0C860;
            case WARDING -> 0xFF8CF0C8;
            default -> 0xFFFFFFFF;
        };
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case HEART_SHARD -> {   // a broken red shard with a white glint
                int[][] pts = {{7, 3}, {8, 3}, {6, 4}, {7, 4}, {8, 4}, {9, 4}, {5, 5}, {6, 5}, {7, 5}, {8, 5}, {9, 5}, {5, 6}, {6, 6}, {7, 6}, {8, 6}, {9, 6}, {10, 6},
                        {6, 7}, {7, 7}, {8, 7}, {9, 7}, {10, 7}, {6, 8}, {7, 8}, {8, 8}, {9, 8}, {7, 9}, {8, 9}, {9, 9}, {7, 10}, {8, 10}, {8, 11}};
                for (int[] q : pts) px(t, q[0], q[1], (q[0] + q[1]) % 3 == 0 ? 0xFFB01830 : 0xFFE8344A);
                px(t, 7, 4, 0xFFFFE0E8); px(t, 6, 5, 0xFFFFB0C0);
            }
            case HEART_CANISTER, EON_CANISTER -> {   // a glass vessel with a heart inside, banded in gold or in starlight
                boolean eon = id == EON_CANISTER;
                for (int y = 3; y <= 13; y++) for (int x = 3; x <= 12; x++) px(t, x, y, (x == 3 || x == 12 || y == 13) ? 0xFFB8D0E0 : 0x66C8E0F0);
                for (int x = 4; x <= 11; x++) { px(t, x, 2, eon ? 0xFF7CE0FF : GOLD); px(t, x, 1, eon ? 0xFF3A9ACC : GOLD_D); }
                heart(t, 5, 6, eon ? 0xFFFFD040 : 0xFFE8344A, eon ? 0xFFC08A10 : 0xFF901020, 0xFFFFFFFF);
                if (eon) { px(t, 4, 4, 0xFFFFFFFF); px(t, 11, 11, 0xFFFFFFFF); }
            }
            case SATCHEL, RUCKSACK, DELVERS_PACK -> {   // a leather bag, bigger and better bound by rank
                int k = id - SATCHEL, top = 5 - k, base = id == DELVERS_PACK ? COB : LEA, dark = id == DELVERS_PACK ? COB_D : LEA_D;
                for (int y = top; y <= 14; y++) for (int x = 3 - (k > 0 ? 1 : 0); x <= 12 + (k > 0 ? 1 : 0); x++) px(t, x, y, (x + y * 3) % 7 == 0 ? dark : base);
                for (int x = 4; x <= 11; x++) px(t, x, top + 3, dark);
                for (int y = top - 2; y <= top; y++) { px(t, 6, y, STR); px(t, 9, y, STR); } px(t, 7, top - 2, STR); px(t, 8, top - 2, STR);
                px(t, 7, top + 4, GOLD); px(t, 8, top + 4, GOLD);
                if (k >= 1) for (int y = top + 6; y <= 13; y++) { px(t, 4, y, LEA_D); px(t, 11, y, LEA_D); }
                if (k == 2) { px(t, 7, top + 8, 0xFFE0E8F0); px(t, 8, top + 8, 0xFFE0E8F0); }
            }
            case LOCKET, FURROW, SEEKER, WARDING -> {   // a chain falling to a pendant
                int metal = id == LOCKET || id == FURROW ? GOLD : COB, md = id == LOCKET || id == FURROW ? GOLD_D : COB_D;
                for (int k = 0; k < 6; k++) { px(t, 3 + k / 2 * 1 + k / 3, 2 + k, (k & 1) == 0 ? md : metal); px(t, 12 - k / 2 - k / 3, 2 + k, (k & 1) == 0 ? md : metal); }
                disc(t, 8, 11, 3.6, metal, md);
                if (id == LOCKET) heart(t, 5, 9, 0xFFE8344A, 0xFF901020, 0xFFFFC0C8);
                else disc(t, 8, 11, 2.0, gem(id), shade(gem(id)));
                if (id == FURROW) { px(t, 8, 9, 0xFF6CA846); px(t, 7, 10, 0xFF6CA846); }
            }
            case STAG_RING, MINER_BAND, EMBER_RING, LOCH_RING, DUELIST_RING -> {   // a band with its stone set on top
                int metal = id == STAG_RING || id == EMBER_RING ? GOLD : COB, md = id == STAG_RING || id == EMBER_RING ? GOLD_D : COB_D;
                hoop(t, 8, 9.5, 5, 1.8, metal, md);
                disc(t, 8, 4.5, 2.4, gem(id), shade(gem(id)));
                px(t, 7, 4, 0xFFFFFFFF);
                if (id == STAG_RING) { px(t, 5, 2, 0xFFC8A070); px(t, 4, 1, 0xFFC8A070); px(t, 11, 2, 0xFFC8A070); px(t, 12, 1, 0xFFC8A070); }
            }
            case FORAGER_BELT, DROVER_BELT, HEARTH_GIRDLE -> {   // a leather strap and its buckle
                for (int x = 1; x <= 14; x++) for (int y = 6; y <= 10; y++) px(t, x, y, y == 6 || y == 10 ? LEA_D : (x % 4 == 0 ? LEA_D : LEA));
                int b = id == FORAGER_BELT ? COB : id == DROVER_BELT ? 0xFFD8B860 : 0xFFE8344A;
                for (int y = 5; y <= 11; y++) for (int x = 6; x <= 10; x++) if (y == 5 || y == 11 || x == 6 || x == 10) px(t, x, y, b);
                px(t, 8, 8, id == HEARTH_GIRDLE ? 0xFFFFC040 : GOLD);
            }
            case FEATHER_CHARM, LUCKPENNY, HARE_CHARM, ROWAN_CHARM, WOLF_FANG, ROSE_CHARM -> {   // a string loop and its token
                for (int y = 1; y <= 5; y++) { px(t, 6 + (y > 3 ? 1 : 0), y, STR); px(t, 10 - (y > 3 ? 1 : 0), y, STR); } px(t, 7, 1, STR); px(t, 8, 1, STR); px(t, 9, 1, STR);
                switch (id) {
                    case FEATHER_CHARM -> { for (int k = 0; k < 9; k++) { px(t, 8, 6 + k, 0xFFF4F4FF); if (k > 1) { px(t, 7 - k / 4, 6 + k, 0xFFD8DCEC); px(t, 9 + k / 4, 6 + k, 0xFFD8DCEC); } } }
                    case LUCKPENNY -> { disc(t, 8, 10, 4, GOLD, GOLD_D); px(t, 8, 8, GOLD_D); px(t, 7, 10, GOLD_D); px(t, 9, 10, GOLD_D); px(t, 8, 12, GOLD_D); px(t, 7, 8, 0xFFFFF0B0); }
                    case HARE_CHARM -> { for (int y = 6; y <= 13; y++) for (int x = 6; x <= 10; x++) if (Math.hypot(x - 8, y - 10) < 3.4) px(t, x, y, (x + y) % 3 == 0 ? 0xFFB09070 : 0xFFD8C0A0); px(t, 6, 14, 0xFFE8E0D0); px(t, 10, 14, 0xFFE8E0D0); }
                    case ROWAN_CHARM -> { for (int y = 6; y <= 13; y++) px(t, 8, y, 0xFF6A4A2A); px(t, 6, 9, 0xFF6A4A2A); px(t, 10, 11, 0xFF6A4A2A); disc(t, 6, 12, 1.4, 0xFFE03020, 0xFFA01810); disc(t, 10, 13, 1.4, 0xFFE03020, 0xFFA01810); px(t, 5, 8, 0xFF5E9A3E); px(t, 11, 10, 0xFF5E9A3E); }
                    case WOLF_FANG -> { for (int y = 6; y <= 14; y++) { int w = Math.max(0, 3 - (y - 6) / 3); for (int x = 8 - w; x <= 8 + w - (y > 11 ? 1 : 0); x++) px(t, x, y, x == 8 - w ? 0xFFC8BCA0 : 0xFFF0EADA); } }
                    default -> { disc(t, 8, 10, 3.6, 0xFFF08CB0, 0xFFC0587C); }
                }
            }
            case LOCH_PEARL -> { disc(t, 8, 8, 4.2, 0xFFF4F0EC, 0xFFC8C0D0); px(t, 6, 6, 0xFFFFFFFF); px(t, 7, 6, 0xFFFFFFFF); px(t, 6, 7, 0xFFFFFFFF); px(t, 10, 11, 0xFFB8B0C8); }
            case PEARL_RING -> { hoop(t, 8, 9.5, 5, 1.8, GOLD, GOLD_D); disc(t, 8, 4.5, 2.4, 0xFFF4F0EC, 0xFFC8C0D0); px(t, 7, 4, 0xFFFFFFFF); }
            case TIDEWARDEN -> {   // a sea-green pendant on a cobalt chain, a wave in its face
                for (int k = 0; k < 6; k++) { px(t, 3 + k / 2 + k / 3, 2 + k, (k & 1) == 0 ? COB_D : COB); px(t, 12 - k / 2 - k / 3, 2 + k, (k & 1) == 0 ? COB_D : COB); }
                disc(t, 8, 11, 3.8, 0xFF3AA89A, 0xFF1E6A62); px(t, 6, 11, 0xFFE8F8F4); px(t, 7, 10, 0xFFE8F8F4); px(t, 8, 11, 0xFFE8F8F4); px(t, 9, 10, 0xFFE8F8F4); px(t, 10, 11, 0xFFE8F8F4);
            }
            case NETMAKER_BELT -> {   // a strap of knotted net cord
                for (int x = 1; x <= 14; x++) for (int y = 6; y <= 10; y++) px(t, x, y, (x + y) % 2 == 0 ? 0xFFD8CCA8 : (y == 6 || y == 10 ? 0xFF8A7A58 : 0x00000000));
                for (int y = 5; y <= 11; y++) for (int x = 6; x <= 10; x++) if (y == 5 || y == 11 || x == 6 || x == 10) px(t, x, y, 0xFF6A8AC0);
                px(t, 8, 8, 0xFFF4F0EC);
            }
            case ANGLER_CHARM -> {   // a string loop and a little feathered fly
                for (int y = 1; y <= 5; y++) { px(t, 6 + (y > 3 ? 1 : 0), y, STR); px(t, 10 - (y > 3 ? 1 : 0), y, STR); } px(t, 7, 1, STR); px(t, 8, 1, STR); px(t, 9, 1, STR);
                for (int y = 6; y <= 12; y++) px(t, 8, y, 0xFFB8B8C8); px(t, 7, 13, 0xFFB8B8C8); px(t, 6, 12, 0xFFB8B8C8);
                for (int k = 0; k < 4; k++) { px(t, 9 + k / 2, 7 + k, 0xFFE8344A); px(t, 10 + k / 2, 7 + k, 0xFFF0D478); }
            }
            case FISHER_CAP -> {   // a waxed fisherman's cap with a fly hooked in the band
                for (int y = 4; y <= 9; y++) for (int x = 4; x <= 11; x++) if (Math.hypot(x + 0.5 - 8, (y + 0.5 - 9) * 1.3) < 4.8) px(t, x, y, (x + y) % 4 == 0 ? 0xFF2E4A5E : 0xFF3E6A7E);
                for (int x = 2; x <= 14; x++) { px(t, x, 10, 0xFF2A3E4E); px(t, x, 11, 0xFF203040); }
                for (int x = 4; x <= 11; x++) px(t, x, 9, 0xFFC8A060);
                px(t, 10, 8, 0xFFE8344A); px(t, 11, 7, 0xFFF0D478);
            }
            case CIRCLET -> {   // a thin gold band with a ruby heart at the brow
                for (int x = 1; x <= 14; x++) { int y = 9 + (int) Math.round(Math.abs(x - 7.5) / 3.5); px(t, x, y, GOLD); px(t, x, y + 1, GOLD_D); }
                for (int x : new int[]{3, 12}) { px(t, x, 8, GOLD); px(t, x, 7, GOLD); }
                heart(t, 5, 3, 0xFFE8344A, 0xFF901020, 0xFFFFC0C8);
            }
            default -> { return null; }
        }
        return t;
    }

    static int shade(int argb) {
        int r = ((argb >> 16) & 255) * 2 / 3, g = ((argb >> 8) & 255) * 2 / 3, b = (argb & 255) * 2 / 3;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
