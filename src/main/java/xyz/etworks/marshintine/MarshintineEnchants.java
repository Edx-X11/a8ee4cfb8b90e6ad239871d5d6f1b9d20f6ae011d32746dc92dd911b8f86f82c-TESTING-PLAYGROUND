package xyz.etworks.marshintine;

import java.util.*;

/**
 * v0.1.92 The Anvil and the Book: enchantments that belong to the item.
 *
 * <p>A tool, weapon, armour piece, glider or enchanted book carries its enchantments in the high bits of its slot tag
 * (the low {@link MarshintineToolWear#WEAR_BITS} bits are its wear). Those bits hold a number into the realm's table
 * of enchantment sets: the same set always gets the same number, and the table is saved in world.dat (the ENCH tag),
 * so the enchantments follow the item through chests, drops and saves.</p>
 *
 * <p>Enchantments come from binding a book at the rune altar (paid for in experience levels and rose dust) and from
 * loot; an anvil moves them from books onto items, and joins books and like items together.</p>
 */
public final class MarshintineEnchants {
    private MarshintineEnchants() {}

    /** Where an enchantment may go. */
    public enum Fits { WEARING, DIGGER, PICK_SHOVEL_AXE, BLADE, SWORD, ARMOUR, BOOTS, HELMET, GLIDER, BOW, FORGEABLE, ROD, ANY }   /* v0.1.152 ANY: whatever can be enchanted (the Curse of Vanishing) */

    /** One enchantment: its saved id (append only), name, top level, where it goes, cost per level and how often books find it. */
    public record Ench(int id, String key, String name, int maxLevel, Fits fits, int cost, int weight, String what) { }

    public static final int UNBREAKING = 0, MENDING = 1, EFFICIENCY = 2, FORTUNE = 3, SILK_TOUCH = 4, EMBERTOUCH = 5,
            SHARPNESS = 6, VOIDBANE = 7, KNOCKBACK = 8, FIRE_ASPECT = 9, LOOTING = 10, HEARTDRINKER = 11,
            PROTECTION = 12, FEATHER_FALLING = 13, SWIFTNESS = 14, UPDRAFT = 15, TIDEBREATH = 16, POWER = 17,
            SKYREND = 18, EONWARD = 19, CLOUDSTEP = 20, AETHERMEND = 21, GALEWING = 22, SKYHARVEST = 23, STARSHOT = 24;   /* v0.1.107 the Sky relics */
    /** v0.1.108: the Sky Forge's temper, I to V (never from the altar or loot). */
    public static final int SKYFORGED = 25;
    /** v0.1.116 The Seas Open: the fishing enchantments. */
    public static final int LURE = 26, DEEP_LUCK = 27;

    /** The first Sky relic: relics never come from the altar (weight 0) and are found only in Sky loot. */
    public static final int RELIC_FIRST = SKYREND;
    public static boolean relic(int id) { return id >= RELIC_FIRST && id < LURE; }   /* v0.1.116: the fishing enchantments are not relics */

    public static final Ench[] ALL = {
        new Ench(UNBREAKING, "unbreaking", "UNBREAKING", 3, Fits.WEARING, 2, 10, "SOME USES COST NOTHING"),
        new Ench(MENDING, "mending", "MENDING", 1, Fits.WEARING, 4, 2, "EXPERIENCE YOU GATHER MENDS IT"),
        new Ench(EFFICIENCY, "efficiency", "EFFICIENCY", 5, Fits.DIGGER, 1, 10, "DIGS FASTER"),
        new Ench(FORTUNE, "fortune", "FORTUNE", 3, Fits.DIGGER, 3, 4, "MORE FROM ORES AND CRYSTALS"),
        new Ench(SILK_TOUCH, "silk_touch", "SILK TOUCH", 1, Fits.PICK_SHOVEL_AXE, 4, 2, "BLOCKS DROP THEMSELVES"),
        new Ench(EMBERTOUCH, "embertouch", "EMBERTOUCH", 1, Fits.PICK_SHOVEL_AXE, 3, 3, "SMELTS WHAT IT DIGS"),
        new Ench(SHARPNESS, "sharpness", "SHARPNESS", 5, Fits.BLADE, 1, 10, "HITS HARDER"),
        new Ench(VOIDBANE, "voidbane", "VOIDBANE", 5, Fits.BLADE, 2, 5, "HITS VOID AND DEEP CREATURES MUCH HARDER"),
        new Ench(KNOCKBACK, "knockback", "KNOCKBACK", 2, Fits.SWORD, 1, 5, "KNOCKS CREATURES FURTHER"),
        new Ench(FIRE_ASPECT, "fire_aspect", "FIRE ASPECT", 2, Fits.SWORD, 2, 4, "SETS CREATURES SMOULDERING"),
        new Ench(LOOTING, "looting", "LOOTING", 3, Fits.SWORD, 3, 4, "CREATURES DROP MORE"),
        new Ench(HEARTDRINKER, "heartdrinker", "HEARTDRINKER", 2, Fits.SWORD, 4, 2, "A KILL GIVES YOU HEALTH"),
        new Ench(PROTECTION, "protection", "PROTECTION", 4, Fits.ARMOUR, 1, 10, "LESS DAMAGE OF EVERY KIND"),
        new Ench(FEATHER_FALLING, "feather_falling", "FEATHER FALLING", 4, Fits.BOOTS, 1, 5, "SOFTER LANDINGS"),
        new Ench(SWIFTNESS, "swiftness", "SWIFTNESS", 3, Fits.BOOTS, 2, 4, "WALK FASTER"),
        new Ench(UPDRAFT, "updraft", "UPDRAFT", 3, Fits.GLIDER, 2, 4, "GLIDES SINK SLOWER"),
        new Ench(TIDEBREATH, "tidebreath", "TIDEBREATH", 3, Fits.HELMET, 2, 4, "HOLD YOUR BREATH LONGER"),
        new Ench(POWER, "power", "POWER", 5, Fits.BOW, 1, 8, "ARROWS HIT HARDER"),
        new Ench(SKYREND, "skyrend", "SKYREND", 3, Fits.BLADE, 5, 0, "HITS HARDER, TWICE AS HARD IN THE SKY"),
        new Ench(EONWARD, "eonward", "EONWARD", 3, Fits.ARMOUR, 5, 0, "THE EONFOLK'S WARD: LESS DAMAGE, PAST WHAT PROTECTION ALLOWS"),
        new Ench(CLOUDSTEP, "cloudstep", "CLOUDSTEP", 2, Fits.BOOTS, 5, 0, "FALLS HURT HALF AS MUCH A LEVEL"),
        new Ench(AETHERMEND, "aethermend", "AETHERMEND", 1, Fits.WEARING, 6, 0, "MENDS ITSELF WHILE YOU CARRY IT"),
        new Ench(GALEWING, "galewing", "GALEWING", 3, Fits.GLIDER, 5, 0, "GLIDES FASTER"),
        new Ench(SKYHARVEST, "skyharvest", "SKYHARVEST", 2, Fits.DIGGER, 6, 0, "A CHANCE OF TWICE THE DROPS FROM ANYTHING"),
        new Ench(STARSHOT, "starshot", "STARSHOT", 3, Fits.BOW, 5, 0, "ARROWS FLY FASTER AND STRIKE HARDER"),
        new Ench(SKYFORGED, "skyforged", "SKYFORGED", 5, Fits.FORGEABLE, 3, 0, "TEMPERED AT THE SKY FORGE: HITS HARDER, DIGS FASTER"),
        new Ench(LURE, "lure", "LURE", 3, Fits.ROD, 1, 8, "FISH BITE SOONER"),   /* v0.1.116 */
        new Ench(DEEP_LUCK, "luck_of_the_deep", "LUCK OF THE DEEP", 3, Fits.ROD, 2, 5, "MORE TREASURE, AND NOW AND THEN AN EXTRA FISH"),
        // v0.1.141 the elder enchantments of the Nexus: only from Elder Tomes in the Archive of the Network (weight 0: never the altar)
        new Ench(MarshintineElder.GATEWALKER, "gatewalker", "GATEWALKER", 1, Fits.BOOTS, 6, 0, "THE GATE-PORTERS' STRIDE: WALK FASTER, LAND SOFTER"),
        new Ench(MarshintineElder.HEARTFLAME, "heartflame", "HEARTFLAME", 2, Fits.SWORD, 6, 0, "THE GLOBE'S FLAME: SETS CREATURES ALIGHT, AND A KILL HEALS YOU"),
        new Ench(MarshintineElder.KEYWRIGHT, "keywright", "KEYWRIGHT", 1, Fits.DIGGER, 6, 0, "THE GATEWRIGHTS' TOUCH: DIGS FASTER, FINDS MORE"),
        new Ench(MarshintineElder.AEGIS, "tineris_aegis", "TINERI'S AEGIS", 2, Fits.ARMOUR, 6, 0, "THE CROWN'S WARD: LESS DAMAGE, PAST WHAT PROTECTION ALLOWS"),
        new Ench(MarshintineElder.VOIDSEALED, "voidsealed", "VOIDSEALED", 1, Fits.WEARING, 6, 0, "SEALED WITH A WORD OF THE VOID: HARDLY WEARS, AND MENDS ITSELF"),
        new Ench(MarshintineElder.DOCKMASTER, "dockmasters_eye", "DOCKMASTER'S EYE", 2, Fits.BOW, 6, 0, "ARROWS FLY TRUE AND STRIKE HARD"),
        // v0.1.152 the curses (weight 0: never the altar; found on old gear and books in chests)
        new Ench(MarshintineCurses.BINDING, "binding_curse", "CURSE OF BINDING", 1, Fits.ARMOUR, 1, 0, "ONCE WORN, IT WON'T COME OFF UNTIL YOU DIE"),
        new Ench(MarshintineCurses.VANISHING, "vanishing_curse", "CURSE OF VANISHING", 1, Fits.ANY, 1, 0, "IT VANISHES WHEN YOU DIE"),
        new Ench(MarshintineCurses.BRITTLENESS, "brittleness_curse", "CURSE OF BRITTLENESS", 1, Fits.WEARING, 1, 0, "IT WEARS TWICE AS FAST"),
        new Ench(MarshintineCurses.BOG, "bog_curse", "CURSE OF THE BOG", 1, Fits.ARMOUR, 1, 0, "HEAVY AS WET PEAT: EACH CURSED PIECE SLOWS YOU A TENTH"),
        new Ench(MarshintineCurses.HUNGER, "hunger_curse", "CURSE OF HUNGER", 1, Fits.ARMOUR, 1, 0, "WEARING IT, YOU GROW HUNGRY FASTER"),
    };

    /** Pairs that never sit on one item together. */
    static final int[][] CONFLICTS = {{FORTUNE, SILK_TOUCH}, {SILK_TOUCH, EMBERTOUCH}, {SHARPNESS, VOIDBANE}, {SILK_TOUCH, SKYHARVEST}};

    public static Ench get(int id) { return id >= 0 && id < ALL.length ? ALL[id] : null; }

    public static boolean conflict(int a, int b) {
        for (int[] c : CONFLICTS) if ((c[0] == a && c[1] == b) || (c[0] == b && c[1] == a)) return true;
        return false;
    }

    // ------------------------------------------------------------------ the set table

    /** The realm's sets; a set is a sorted array of {id, level} pairs flattened. Index 0 is "no enchantments". */
    static final List<int[]> SETS = new ArrayList<>();
    static final Map<String, Integer> INDEX = new HashMap<>();
    /** The most sets the 18 high tag bits can number. */
    public static final int MAX_SETS = 1 << (32 - MarshintineToolWear.WEAR_BITS - 1);   // keeps the tag positive
    static { resetRealm(); }

    public static void resetRealm() { SETS.clear(); INDEX.clear(); SETS.add(new int[0]); INDEX.put("", 0); }

    static String keyOf(int[] set) { StringBuilder b = new StringBuilder(); for (int i = 0; i < set.length; i += 2) b.append(set[i]).append('=').append(set[i + 1]).append(';'); return b.toString(); }

    /** The highest level a set may hold: the altar's top, or two past it for classics of III or more (v0.1.107: found only in the Sky). */
    public static int topLevel(int id) { Ench e = get(id); return e == null ? 0 : !relic(id) && e.maxLevel() >= 3 ? e.maxLevel() + 2 : e.maxLevel(); }

    /** Sorts, drops empty levels and caps each at its top. */
    static int[] canonical(Map<Integer, Integer> m) {
        TreeMap<Integer, Integer> t = new TreeMap<>();
        for (Map.Entry<Integer, Integer> e : m.entrySet()) { if (MarshintineTrims.isTrimKey(e.getKey()) || MarshintineItemNames.isNameKey(e.getKey())) { if (e.getValue() != 0) t.put(e.getKey(), e.getValue()); continue; }   /* v0.1.154 a trim rides along as one entry */
            Ench en = get(e.getKey()); if (en != null && e.getValue() > 0) t.put(e.getKey(), Math.min(topLevel(e.getKey()), e.getValue())); }
        int[] out = new int[t.size() * 2]; int i = 0;
        for (Map.Entry<Integer, Integer> e : t.entrySet()) { out[i++] = e.getKey(); out[i++] = e.getValue(); }
        return out;
    }

    /** The number for a set of enchantments (adds it to the table the first time). */
    public static int intern(Map<Integer, Integer> m) {
        int[] set = canonical(m);
        String k = keyOf(set);
        Integer have = INDEX.get(k);
        if (have != null) return have;
        if (SETS.size() >= MAX_SETS) return 0;
        SETS.add(set); INDEX.put(k, SETS.size() - 1);
        return SETS.size() - 1;
    }

    /** The enchantments in a slot tag, id to level (empty when none). */
    public static Map<Integer, Integer> of(int tag) {
        int idx = tag >>> MarshintineToolWear.WEAR_BITS;
        Map<Integer, Integer> m = new LinkedHashMap<>();
        if (idx <= 0 || idx >= SETS.size()) return m;
        int[] s = SETS.get(idx);
        for (int i = 0; i + 1 < s.length; i += 2) if (!MarshintineTrims.isTrimKey(s[i]) && !MarshintineItemNames.isNameKey(s[i])) m.put(s[i], s[i + 1]);   /* v0.1.154 trims are not enchantments; v0.1.162 nor are names */
        return m;
    }

    /** The level of one enchantment in a tag. */
    /** The level of an enchantment on an item, counting what its elder enchantments add (v0.1.141). */
    public static int level(int tag, int ench) {
        int l = raw(tag, ench);
        if (tag >>> MarshintineToolWear.WEAR_BITS <= 0 || MarshintineElder.elder(ench) || MarshintineElder.blocked(tag, ench)) return l;
        return l + MarshintineElder.bonus(tag, ench);
    }
    /** The level written on the item itself, without elder bonuses. */
    public static int raw(int tag, int ench) {
        int idx = tag >>> MarshintineToolWear.WEAR_BITS;
        if (idx <= 0 || idx >= SETS.size()) return 0;
        int[] s = SETS.get(idx);
        for (int i = 0; i + 1 < s.length; i += 2) if (s[i] == ench) return s[i + 1];
        return 0;
    }

    public static boolean any(int tag) { int idx = tag >>> MarshintineToolWear.WEAR_BITS; if (idx <= 0 || idx >= SETS.size()) return false; int[] s = SETS.get(idx); for (int i = 0; i < s.length; i += 2) if (!MarshintineTrims.isTrimKey(s[i]) && !MarshintineItemNames.isNameKey(s[i])) return true; return false; }   /* v0.1.154: a trim alone does not glint */

    /** v0.1.154: the trim in a tag's record, {pattern code, material code}, or null. */
    public static int[] trimOf(int tag) {
        int idx = tag >>> MarshintineToolWear.WEAR_BITS;
        if (idx <= 0 || idx >= SETS.size()) return null;
        int[] s = SETS.get(idx);
        for (int i = 0; i + 1 < s.length; i += 2) if (MarshintineTrims.isTrimKey(s[i])) return new int[]{s[i] - MarshintineTrims.TRIM_KEY, s[i + 1]};
        return null;
    }
    /** v0.1.154: the tag with a new trim (replacing any), its enchantments and wear kept. */
    public static int withTrim(int tag, int pattern, int material) {
        Map<Integer, Integer> m = new LinkedHashMap<>(of(tag));
        m.put(MarshintineTrims.TRIM_KEY + pattern, material);
        int nm = nameNumber(tag); if (nm > 0) m.put(MarshintineItemNames.NAME_KEY, nm);   /* v0.1.162 the name stays */
        return (intern(m) << MarshintineToolWear.WEAR_BITS) | MarshintineToolWear.wear(tag);
    }

    /** The tag with these enchantments and its wear kept. */
    public static int withSet(int tag, Map<Integer, Integer> m) {   /* v0.1.154: the trim already on the item stays, whatever is enchanted */
        int[] t = trimOf(tag);
        boolean hasTrim = false; for (int k : m.keySet()) if (MarshintineTrims.isTrimKey(k)) hasTrim = true;
        if (t != null && !hasTrim) { m = new LinkedHashMap<>(m); m.put(MarshintineTrims.TRIM_KEY + t[0], t[1]); }
        int nm = nameNumber(tag); if (nm > 0 && !m.containsKey(MarshintineItemNames.NAME_KEY)) { m = new LinkedHashMap<>(m); m.put(MarshintineItemNames.NAME_KEY, nm); }   /* v0.1.162 so is its name */
        return (intern(m) << MarshintineToolWear.WEAR_BITS) | MarshintineToolWear.wear(tag);
    }

    /** v0.1.162: the name number a tag's record carries, 0 for none. */
    static int nameNumber(int tag) {
        int idx = tag >>> MarshintineToolWear.WEAR_BITS;
        if (idx <= 0 || idx >= SETS.size()) return 0;
        int[] s = SETS.get(idx);
        for (int i = 0; i + 1 < s.length; i += 2) if (MarshintineItemNames.isNameKey(s[i])) return s[i + 1];
        return 0;
    }

    /** For world.dat: {count, then for each set after 0: n pairs, pairs...}. */
    public static int[] save() {
        List<Integer> out = new ArrayList<>(); out.add(SETS.size() - 1);
        for (int i = 1; i < SETS.size(); i++) { int[] s = SETS.get(i); out.add(s.length / 2); for (int v : s) out.add(v); }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    /** From world.dat; keeps every number exactly where it was. */
    public static void load(int[] data) {
        resetRealm();
        if (data == null || data.length == 0) return;
        int p = 0, n = data[p++];
        for (int i = 0; i < n && p < data.length; i++) {
            int pairs = Math.max(0, Math.min(64, data[p++]));
            int[] s = new int[pairs * 2];
            for (int j = 0; j < s.length && p < data.length; j++) s[j] = data[p++];
            SETS.add(s); INDEX.putIfAbsent(keyOf(s), SETS.size() - 1);
        }
    }

    // ------------------------------------------------------------------ what goes where

    public static final int BOOK = 523;   // the enchanted book (its tag is its set)

    /** Whether an enchantment may go on this item (books take anything). */
    public static boolean fits(int ench, int item) {
        item &= 0xFFFF;
        if (item == BOOK) return true;
        Ench e = get(ench);
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(item);
        if (e == null || d == null) return false;
        String c = d.toolClass == null ? "" : d.toolClass;
        int armourSlot = MarshintineCombatGear.slotOf(item);
        boolean armour = "ARMOR".equals(c) || armourSlot >= 0;
        boolean glider = item == MarshintineStratosphere.HIGHLAND_GLIDER;
        return switch (e.fits()) {
            case WEARING -> MarshintineToolWear.wears(item);   // armour doesn't wear, so Unbreaking and Mending stay off it
            case DIGGER -> c.equals("PICKAXE") || c.equals("AXE") || c.equals("SHOVEL") || c.equals("HOE");
            case PICK_SHOVEL_AXE -> c.equals("PICKAXE") || c.equals("AXE") || c.equals("SHOVEL");
            case BLADE -> c.equals("SWORD") || c.equals("AXE");
            case SWORD -> c.equals("SWORD");
            case ARMOUR -> armour;
            case BOOTS -> armour && armourSlot == 3;
            case HELMET -> armour && armourSlot == 0;
            case GLIDER -> glider;
            case BOW -> c.equals("BOW");
            case ROD -> c.equals("ROD");   /* v0.1.116 */
            case ANY -> armour || glider || MarshintineToolWear.wears(item) || c.equals("BOW") || c.equals("ROD");   /* v0.1.152 */
            case FORGEABLE -> c.equals("PICKAXE") || c.equals("AXE") || c.equals("SHOVEL") || c.equals("HOE") || c.equals("SWORD") || c.equals("BOW");
        };
    }

    /** Whether anything at all can be put on this item. */
    public static boolean enchantable(int item) {
        if ((item & 0xFFFF) == 0) return false;
        for (Ench e : ALL) if (fits(e.id(), item)) return true;
        return false;
    }

    static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
    public static String roman(int l) { return l >= 0 && l < ROMAN.length ? ROMAN[l] : String.valueOf(l); }

    /** "SHARPNESS III, UNBREAKING II" or "". */
    public static String describe(int tag) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : of(tag).entrySet()) { if (b.length() > 0) b.append(", "); b.append(get(e.getKey()).name()).append(' ').append(roman(e.getValue())); }
        return b.toString();
    }

    // ------------------------------------------------------------------ books from the altar

    /** Altar tiers: {levels it costs, rose dust it takes, lowest and highest share of top level, how many enchantments}. */
    public static final int[][] TIERS = {{3, 1, 1}, {8, 2, 2}, {15, 3, 3}};
    public static final String[] TIER_NAMES = {"FAINT", "BRIGHT", "BLAZING"};

    /** A random book of tier 0..2: its enchantment set (id to level). */
    public static Map<Integer, Integer> rollBook(int tier, Random rng) {
        tier = Math.max(0, Math.min(2, tier));
        Map<Integer, Integer> m = new LinkedHashMap<>();
        int want = 1 + (tier == 0 ? 0 : rng.nextInt(TIERS[tier][2]));
        for (int tries = 0; m.size() < want && tries < 40; tries++) {
            int total = 0; for (Ench e : ALL) total += e.weight();
            int r = rng.nextInt(total), pick = 0;
            for (Ench e : ALL) { r -= e.weight(); if (r < 0) { pick = e.id(); break; } }
            if (m.containsKey(pick)) continue;
            boolean clash = false; for (int h : m.keySet()) clash |= conflict(h, pick);
            if (clash) continue;
            int top = get(pick).maxLevel();
            float share = switch (tier) { case 0 -> 0.2f + rng.nextFloat() * 0.3f; case 1 -> 0.4f + rng.nextFloat() * 0.4f; default -> 0.7f + rng.nextFloat() * 0.3f; };
            m.put(pick, Math.max(1, Math.min(top, Math.round(top * share))));
        }
        return m;
    }

    // ------------------------------------------------------------------ joining at the anvil

    /** What joining {@code add} onto {@code base} gives, and its cost in levels (0 when nothing changes). */
    public record Join(Map<Integer, Integer> result, int cost, int skipped) { }

    /** Puts the enchantments of {@code add} onto an item of id {@code item} that has {@code base}. */
    public static Join join(int item, Map<Integer, Integer> base, Map<Integer, Integer> add) {
        Map<Integer, Integer> out = new LinkedHashMap<>(base);
        int cost = 0, skipped = 0;
        for (Map.Entry<Integer, Integer> e : add.entrySet()) {
            int id = e.getKey(), lv = e.getValue();
            Ench en = get(id);
            if (en == null || !fits(id, item)) { skipped++; continue; }
            boolean clash = false; for (int h : out.keySet()) clash |= h != id && conflict(h, id);
            if (clash) { skipped++; continue; }
            int had = out.getOrDefault(id, 0);
            int now = had == lv ? Math.min(en.maxLevel(), lv + 1) : Math.max(had, lv);
            if (now > had) { out.put(id, now); cost += en.cost() * now; }
        }
        return new Join(out, cost, skipped);
    }

    // ------------------------------------------------------------------ effects

    /** Fortune's multiplier for one ore: 1, or up to level + 1. */
    public static int fortuneRoll(int lvl, Random rng) { return lvl <= 0 ? 1 : 1 + Math.max(0, rng.nextInt(lvl + 2) - 1); }

    /** Extra loot rolls from Looting: each level has a one-in-three chance of another roll. */
    public static int lootingRolls(int lvl, Random rng) { int n = 0; for (int i = 0; i < lvl; i++) if (rng.nextInt(3) == 0) n++; return n; }

    /** The creatures Voidbane is for: the void and the deep (kinds 31 to 35) and anything met in the Hollow. */
    public static boolean voidKind(int kind, boolean inHollow) { return inHollow || (kind >= 31 && kind <= 35); }

    /** Extra damage from Sharpness and Voidbane on a blade with this tag. */
    public static float extraDamage(int tag, int kind, boolean inHollow) {
        float d = 0f;
        int sh = level(tag, SHARPNESS); if (sh > 0) d += 0.5f + sh;
        int vb = level(tag, VOIDBANE); if (vb > 0 && voidKind(kind, inHollow)) d += 2.5f * vb;
        return d;
    }

    /** What's left of a blow after Protection on the four armour pieces: 4% a level, at most 60% off. */
    public static float protectionScale(int[] armourTags) {
        int sum = 0, ward = 0; if (armourTags != null) for (int t : armourTags) { sum += level(t, PROTECTION); ward += level(t, EONWARD); }
        return 1f - Math.min(ward > 0 ? 0.75f : 0.6f, 0.04f * sum + 0.05f * ward);   /* v0.1.107 Eonward goes past Protection's cap */
    }

    /** What Silk Touch gives for a block: the block itself when it has an item and normally drops something else; 0 to drop as usual. */
    public static int silkDrop(int block) {
        int id = block & 0xFF;
        if (id == 0 || id == MarshintineStates114.STONE_HOST) return 0;   // a host's look lives in its meta, which an item can't carry
        if (MarshintineItemRegistry.get(id) == null) return 0;
        int normal = MarshintineBlockData.dropId(id);
        return normal == id ? 0 : id;
    }

    /** What Embertouch makes of a drop: its kiln result, or the drop unchanged. */
    public static int emberSmelt(int drop) {
        MarshintineSmeltingEngine.SmeltRecipe r = MarshintineSmeltingEngine.RECIPES.get(drop);
        return r == null || r.outputId <= 0 ? drop : r.outputId;
    }

    /** The most an anvil job may cost. */
    public static final int TOO_COSTLY = 30;
}
