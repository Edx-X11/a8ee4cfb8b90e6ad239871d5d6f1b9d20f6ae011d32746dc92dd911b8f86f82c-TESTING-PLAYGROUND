package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.147: the enchanting script (asked for by Māddie): runes after the Elder and Younger Futhark and the
 * Anglo-Saxon futhorc, and Latin letters with marks (æ ß œ ī ë ï à ē ñ ō â é), each drawn by hand on a 5 x 7 grid.
 * The historical scripts are centuries old; these pixel forms are our own.
 *
 * <p>Words in it are made from syllables ("uré mōæ vâl"): plain letters are written as runes (a as the a-rune, f as
 * fehu, th as thorn), marked letters keep their marks. The altar writes a phrase in it for each binding, the rune
 * particles are its letters, and the open book on the altar shows lines of it.
 */
public final class MarshintineRunes {
    private MarshintineRunes() {}

    /** Glyphs by key: rune letters (a, b, d, e, f, g, h, i, j, k, l, m, n, o, p, r, s, t, u, w, z, þ, ŋ, ø) and marked letters. */
    public static final Map<Character, String[]> GLYPHS = new LinkedHashMap<>();
    static void g(char c, String... rows) { GLYPHS.put(c, rows); }
    static {
        // runes
        g('f', "1..1.", "1.1..", "11..1", "1..1.", "1.1..", "1....", "1....");   // fehu
        g('u', "111..", "1..1.", "1...1", "1...1", "1...1", "1...1", "1...1");   // uruz
        g('þ', "1....", "11...", "1.1..", "1..1.", "1.1..", "11...", "1....");   // thorn
        g('a', "1.1..", ".11..", "..1..", "..11.", "..1.1", "..1..", "..1..");   // ár
        g('r', "111..", "1..1.", "1..1.", "111..", "1.1..", "1..1.", "1...1");   // reid
        g('k', "..1..", "..1.1", "..11.", "..1..", "..1..", "..1..", "..1..");   // kaun
        g('g', ".....", "1...1", ".1.1.", "..1..", ".1.1.", "1...1", ".....");   // gebo
        g('w', "111..", "1..1.", "111..", "1....", "1....", "1....", "1....");   // wynn
        g('h', "..1..", "1.1.1", ".111.", "..1..", ".111.", "1.1.1", "..1..");   // hagall
        g('n', "..1..", "..1..", "1.1..", ".11..", "..11.", "..1.1", "..1..");   // naud
        g('i', "..1..", "..1..", "..1..", "..1..", "..1..", "..1..", "..1..");   // ísa
        g('j', "..1..", ".1...", "1.1..", ".1.1.", "..1.1", "...1.", "..1..");   // jera
        g('p', "1...1", "11.11", "1.1.1", "1...1", "1...1", "1....", "1....");   // perþ
        g('z', "1.1.1", ".111.", "..1..", "..1..", "..1..", "..1..", "..1..");   // algiz
        g('s', "1....", "11...", "1.1..", "..1..", "..1.1", "...11", "....1");   // sól
        g('t', "..1..", ".111.", "1.1.1", "..1..", "..1..", "..1..", "..1..");   // týr
        g('b', "11...", "1.1..", "1..1.", "111..", "1..1.", "1.1..", "11...");   // bjarkan
        g('e', "1...1", "11.11", "1.1.1", "1...1", "1...1", "1...1", "1...1");   // ehwaz
        g('m', "1...1", "11.11", "1.1.1", "11.11", "1...1", "1...1", "1...1");   // madr
        g('l', "..1..", "..11.", "..1.1", "..1..", "..1..", "..1..", "..1..");   // lögr
        g('ŋ', ".....", "..1..", ".1.1.", "1...1", ".1.1.", "..1..", ".....");   // ing
        g('d', "1...1", "11.11", "1.1.1", "1.1.1", "1.1.1", "11.11", "1...1");   // dagaz
        g('o', "..1..", ".1.1.", "1...1", ".1.1.", "..1..", ".1.1.", "1...1");   // othala
        g('ø', "..1..", "1.1.1", "..1..", "1.1.1", "..1..", "..1..", "..1..");
        // marked letters
        g('æ', ".....", ".....", "11.11", "..11.", ".1111", "1.1..", ".1.11");
        g('ß', ".11..", "1..1.", "1.1..", "1..1.", "1...1", "11.1.", "1....");
        g('œ', ".....", ".....", ".1.11", "1.11.", "1.111", "1.1..", ".1.11");
        g('ī', ".111.", ".....", "..1..", "..1..", "..1..", "..1..", ".111.");
        g('ë', ".1.1.", ".....", ".111.", "1...1", "11111", "1....", ".111.");
        g('ï', ".1.1.", ".....", "..1..", "..1..", "..1..", "..1..", "..1..");
        g('à', ".1...", "..1..", ".111.", "....1", ".1111", "1...1", ".1111");
        g('ē', ".111.", ".....", ".111.", "1...1", "11111", "1....", ".111.");
        g('ñ', ".1.11", "1.1..", ".....", "1.11.", "11..1", "1...1", "1...1");
        g('ō', ".111.", ".....", ".111.", "1...1", "1...1", "1...1", ".111.");
        g('â', "..1..", ".1.1.", ".111.", "....1", ".1111", "1...1", ".1111");
        g('é', "...1.", "..1..", ".111.", "1...1", "11111", "1....", ".111.");
        g('x', ".....", ".....", "1...1", ".1.1.", "..1..", ".1.1.", "1...1");
    }
    /** The sixteen runes the rune particles are drawn from. */
    public static final char[] PARTICLE_RUNES = {'f', 'u', 'þ', 'a', 'r', 'k', 'g', 'h', 'n', 'z', 's', 't', 'b', 'm', 'ŋ', 'o'};

    /** The glyph that writes a character (plain letters as runes; c as k, q as k, v as w, y as i), or null for a space. */
    public static String[] glyph(char c) {
        c = Character.toLowerCase(c);
        String[] g = GLYPHS.get(c);
        if (g != null) return g;
        return switch (c) { case 'c', 'q' -> GLYPHS.get('k'); case 'v' -> GLYPHS.get('w'); case 'y' -> GLYPHS.get('i'); default -> null; };
    }

    static final String[] SYLLABLES = {"ur", "é", "mō", "æ", "vâl", "ïn", "ßa", "œl", "ñe", "ka", "ri", "þor", "ēn", "gï", "sæ", "lœ", "dar", "fé", "hōl", "ax",
            "ŋa", "tīr", "bë", "ōs", "rūn", "wï", "jà", "zel", "mōr", "eld", "skā", "ðu", "nër", "fōr", "ās"};
    /** A phrase in the enchanting tongue, seeded: two to four words of one to three syllables, like "uré mōæ vâl". */
    public static String phrase(long seed) {
        Random r = new Random(seed * 0x9E3779B97F4A7C15L + 0x147);
        StringBuilder b = new StringBuilder();
        int words = 2 + r.nextInt(3);
        for (int w = 0; w < words; w++) {
            if (w > 0) b.append(' ');
            int syl = 1 + r.nextInt(3);
            for (int s = 0; s < syl; s++) b.append(SYLLABLES[r.nextInt(SYLLABLES.length)]);
        }
        return b.toString().replace('ā', 'a').replace('ū', 'u').replace('ð', 'þ');   // marks the grid has no glyph for become their plain rune
    }

    /** Each pixel of a phrase as {x, y} on the 5 x 7 grid (6 across per letter, 4 for a space): for drawing it with rectangles. */
    public static List<int[]> pixels(String text) {
        List<int[]> out = new ArrayList<>();
        int pen = 0;
        for (char c : text.toCharArray()) {
            String[] g = glyph(c);
            if (g == null) { pen += 4; continue; }
            for (int y = 0; y < 7; y++) for (int x = 0; x < 5; x++) if (g[y].charAt(x) == '1') out.add(new int[]{pen + x, y});
            pen += 6;
        }
        return out;
    }
    /** How wide a phrase is on the grid. */
    public static int width(String text) {
        int pen = 0;
        for (char c : text.toCharArray()) pen += glyph(c) == null ? 4 : 6;
        return Math.max(0, pen - 1);
    }
}
