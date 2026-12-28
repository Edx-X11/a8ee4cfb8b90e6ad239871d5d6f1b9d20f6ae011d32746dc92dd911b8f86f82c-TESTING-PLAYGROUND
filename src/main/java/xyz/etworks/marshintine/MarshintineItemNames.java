package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * v0.1.162 named items. Any item can be given a name of its own at the Highland Anvil: a sword called "Old Morag", a
 * pick called "&6Gold Digger", a book, a banner: anything that keeps its make when moved (plain stacks don't), (the &-colour codes of signs work here too). The name rides in the item's tag record
 * beside its enchantments and trim, as one entry {NAME_KEY, number}; the names themselves are kept per realm in
 * item_names.txt, one per line, so a number always means the same name. Naming costs a level; a blank name takes the
 * name off again for nothing.
 */
public final class MarshintineItemNames {
    private MarshintineItemNames() { }

    /** The record key a name rides under (enchantments are small numbers, trims 10001..10999). */
    public static final int NAME_KEY = 20000;
    /** The most letters a name shows, and the most it may hold with its colour codes. */
    public static final int MAX_VISIBLE = 24, MAX_RAW = 48;

    static final List<String> NAMES = new ArrayList<>();
    static final Map<String, Integer> INDEX = new HashMap<>();
    static Path file;
    /** Told of each new name (co-op shares them); key "n" + number, value the letters. */
    public static BiConsumer<String, int[]> onChange;
    static { reset(); }

    static void reset() { NAMES.clear(); INDEX.clear(); NAMES.add(""); }

    public static boolean isNameKey(int k) { return k == NAME_KEY; }

    /** Cleans a typed name: printable letters only, trimmed, capped. Empty when nothing is left. */
    public static String clean(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c >= 32 && c < 127) b.append(c); }
        String t = b.toString().strip();
        if (t.length() > MAX_RAW) t = t.substring(0, MAX_RAW);
        while (MarshintineInk.visible(t) > MAX_VISIBLE && !t.isEmpty()) t = t.substring(0, t.length() - 1);
        if (MarshintineInk.plain(t).isBlank()) return "";
        return t;
    }

    /** The number for a name (adds it the first time); 0 for none. */
    public static int intern(String name) {
        String n = clean(name);
        if (n.isEmpty()) return 0;
        Integer have = INDEX.get(n);
        if (have != null) return have;
        NAMES.add(n); int i = NAMES.size() - 1; INDEX.put(n, i);
        save();
        BiConsumer<String, int[]> c = onChange; if (c != null) c.accept("n" + i, n.chars().toArray());
        return i;
    }

    /** The name an item tag carries, or null. */
    public static String of(int tag) {
        int idx = tag >>> MarshintineToolWear.WEAR_BITS;
        if (idx <= 0 || idx >= MarshintineEnchants.SETS.size()) return null;
        int[] s = MarshintineEnchants.SETS.get(idx);
        for (int i = 0; i + 1 < s.length; i += 2) if (s[i] == NAME_KEY) { int n = s[i + 1]; return n > 0 && n < NAMES.size() ? NAMES.get(n) : null; }
        return null;
    }

    /** The tag with this name (or none, for a blank name); enchantments, trim and wear kept. */
    public static int withName(int tag, String name) {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        int idx = tag >>> MarshintineToolWear.WEAR_BITS;
        if (idx > 0 && idx < MarshintineEnchants.SETS.size()) { int[] s = MarshintineEnchants.SETS.get(idx); for (int i = 0; i + 1 < s.length; i += 2) if (s[i] != NAME_KEY) m.put(s[i], s[i + 1]); }
        int n = intern(name);
        if (n > 0) m.put(NAME_KEY, n);
        return (MarshintineEnchants.intern(m) << MarshintineToolWear.WEAR_BITS) | MarshintineToolWear.wear(tag);
    }

    /** The name a slot shows: its own name when it has one, else what it is. */
    public static String shown(String what, int tag) { String n = of(tag); return n == null ? what : n; }

    /** The tooltip note under a named item, saying what it really is. */
    public static String note(String what, int tag) { return of(tag) == null ? "" : " - " + what; }

    /** The anvil's naming: the item on the left (and anything the right adds) given the typed name. Null when nothing changes. */
    public static MarshintineAnvil.Work rename(MarshintineAnvil.Work base, int lid, int lcount, int ltag, String typed) {
        if (typed == null || !BetaMenuSystem.keepsTag(lid)) return base;   /* only what keeps its tag when moved (tools, armour, books...) can hold a name */
        String want = clean(typed), have = of(base != null && base.id() != 0 ? base.tag() : ltag);
        boolean same = want.isEmpty() ? have == null : want.equals(have);
        if (base != null && base.id() != 0) {
            if (same) return base;
            return new MarshintineAnvil.Work(base.id(), base.count(), withName(base.tag(), want), base.cost() + (want.isEmpty() ? 0 : 1), base.takeLeft(), base.takeRight(), base.note().isEmpty() ? (want.isEmpty() ? "NAME TAKEN OFF" : "NAMED") : base.note());
        }
        if (base != null) return base;
        if ((lid & 0xFFFF) == 0 || lcount <= 0 || same) return null;
        if (want.isEmpty() && have == null) return null;
        return new MarshintineAnvil.Work(lid, lcount, withName(ltag, want), want.isEmpty() ? 0 : 1, lcount, 0, want.isEmpty() ? "NAME TAKEN OFF" : "NAMED");
    }

    // ------------------------------------------------------------------ the realm's names

    public static void open(Path realmFolder) {
        reset();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("item_names.txt");   /* v0.1.174 */
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) { NAMES.add(l); INDEX.putIfAbsent(l, NAMES.size() - 1); }
        } catch (Exception e) { System.err.println("[NAMES] " + e); }
    }

    static void save() {
        if (file == null) return;
        try {
            MarshintineRegionStorage.writeAtomic(file, new ArrayList<>(NAMES.subList(1, NAMES.size())));
        } catch (Exception e) { System.err.println("[NAMES] " + e); }
    }

    /** A name from another player (co-op): set at its number, so both sides read the same names. */
    public static void applyRemote(String key, int[] v) {
        if (key == null || !key.startsWith("n") || v == null) return;
        try {
            int i = Integer.parseInt(key.substring(1));
            if (i <= 0 || i > 100000) return;
            StringBuilder b = new StringBuilder(); for (int c : v) if (c >= 32 && c < 127) b.append((char) c);
            while (NAMES.size() <= i) NAMES.add("");
            NAMES.set(i, b.toString()); INDEX.put(b.toString(), i);
            save();
        } catch (NumberFormatException ignored) { }
    }

    public static Map<String, int[]> allRecords() {
        Map<String, int[]> m = new LinkedHashMap<>();
        for (int i = 1; i < NAMES.size(); i++) m.put("n" + i, NAMES.get(i).chars().toArray());
        return m;
    }
}
