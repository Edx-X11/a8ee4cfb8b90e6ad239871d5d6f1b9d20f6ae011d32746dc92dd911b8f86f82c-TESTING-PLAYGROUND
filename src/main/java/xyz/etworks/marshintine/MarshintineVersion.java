package xyz.etworks.marshintine;

/** Single source of the game version shown in the window title, menus and F3 overlay. */
public final class MarshintineVersion {
    private MarshintineVersion() {}
    public static final String NUMBER = "0.1.39";
    public static final String NAME = "Alpha v" + NUMBER;          // "Alpha v0.1.3"
    public static final String UPPER = "ALPHA V" + NUMBER;          // for the pixel font
}
