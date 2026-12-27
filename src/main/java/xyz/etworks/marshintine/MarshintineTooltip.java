package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * v0.1.140: clean tooltips. An item's tooltip is a small panel of short lines, never one long strip across the screen:
 * the name (gold when enchanted or a relic), its durability, then "ENCHANTMENTS:" with each enchantment in amber and what
 * it does beneath it in a dim grey, then any note (a Sky Relic, what a bauble does). Lines wrap at {@link #MAX_CHARS}
 * characters, and plain tips (button hints) wrap the same way. Laid out here; drawn by the menu. Written from scratch.
 */
public final class MarshintineTooltip {
    private MarshintineTooltip() {}

    /** One line of a tooltip: its text, colour and size, and how far it is indented. */
    public record Line(String text, float r, float g, float b, float scale, int indent) { }

    /** Longest line, in characters, before it wraps. */
    public static final int MAX_CHARS = 38;
    static final float[] NAME = {1f, 1f, 1f}, GOLD = {1f, 0.92f, 0.36f}, LABEL = {0.70f, 0.70f, 0.74f}, ENCH = {1f, 0.66f, 0.16f},
            DESC = {0.52f, 0.52f, 0.56f}, RELIC = {0.80f, 0.58f, 1f}, BAD = {1f, 0.36f, 0.34f}, NOTE = {0.62f, 0.86f, 0.70f},
            ELDER = {0.42f, 0.92f, 0.88f};

    static void add(List<Line> out, String text, float[] c, float scale, int indent) {
        for (String s : wrap(text, Math.max(10, (int) (MAX_CHARS * 1.3f / scale) - indent / 6))) out.add(new Line(s, c[0], c[1], c[2], scale, indent));
    }

    /** Breaks text into lines of at most max characters, at spaces where it can. */
    public static List<String> wrap(String text, int max) {
        List<String> out = new ArrayList<>();
        String t = text == null ? "" : text.trim();
        while (t.length() > max) {
            int cut = t.lastIndexOf(' ', max);
            if (cut <= max / 3) cut = max;
            out.add(t.substring(0, cut).trim());
            t = t.substring(cut).trim();
        }
        if (!t.isEmpty() || out.isEmpty()) out.add(t);
        return out;
    }

    /** The tooltip for an item. durability: "384/384", "" for none; broken: shown as needing mending; note: an extra line. */
    public static List<Line> forItem(String name, int tag, String durability, boolean broken, String note) {
        List<Line> out = new ArrayList<>();
        boolean ench = MarshintineEnchants.any(tag), relic = MarshintineSkyRelics.isRelicTag(tag), elder = MarshintineElder.isElderTag(tag);
        if (elder && name != null && name.contains("ENCHANTED BOOK")) name = "NEXUS ELDER TOME";
        add(out, name, elder ? ELDER : ench || relic ? GOLD : NAME, 1.5f, 0);
        if (broken) add(out, "BROKEN: MEND AT AN ANVIL", BAD, 1.15f, 0);
        else if (durability != null && !durability.isEmpty()) add(out, "DURABILITY: " + durability.replace("/", " / "), LABEL, 1.15f, 0);
        if (ench) {
            add(out, "ENCHANTMENTS:", LABEL, 1.15f, 0);
            for (Map.Entry<Integer, Integer> e : MarshintineEnchants.of(tag).entrySet()) {
                MarshintineEnchants.Ench d = MarshintineEnchants.get(e.getKey());
                if (d == null) continue;
                boolean el = MarshintineElder.elder(e.getKey()), cursed = MarshintineCurses.curse(e.getKey());
                add(out, cursed ? d.name() : d.name() + " " + MarshintineEnchants.roman(e.getValue()), cursed ? BAD : el ? ELDER : ENCH, 1.3f, 8);   /* v0.1.152 curses in red */
                if (d.what() != null && !d.what().isEmpty()) add(out, d.what(), DESC, 1.05f, 8);
                if (el) add(out, MarshintineElder.countsAs(e.getKey(), e.getValue()), DESC, 1.05f, 8);
            }
        }
        if (relic) add(out, "SKY RELIC", RELIC, 1.15f, 0);
        if (elder) add(out, "ELDER ENCHANTMENT OF THE NEXUS", ELDER, 1.15f, 0);
        if (note != null && !note.isBlank()) add(out, note.startsWith(" - ") ? note.substring(3) : note.trim(), NOTE, 1.1f, 0);
        return out;
    }

    /** A plain one-line tip (a button's hint), wrapped. */
    public static List<Line> plain(String text, float scale) {
        List<Line> out = new ArrayList<>();
        add(out, text, NAME, scale, 0);
        return out;
    }

    /** Pixel width and height of a tooltip. */
    public static int width(List<Line> lines) { int w = 0; for (Line l : lines) w = Math.max(w, (int) (MarshintineInk.visible(l.text()) * 6 * l.scale()) + l.indent()); return w + 18; }   /* v0.1.162 colour codes take no room */
    public static int lineHeight(Line l) { return (int) (7 * l.scale()) + 6; }
    public static int height(List<Line> lines) { int h = 0; for (Line l : lines) h += lineHeight(l); return h + 12; }
}
