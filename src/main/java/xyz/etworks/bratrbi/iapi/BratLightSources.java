package xyz.etworks.bratrbi.iapi;

import java.util.*;
import java.util.function.ToIntFunction;

/**
 * BratRBI-iAPI: the colours lights shine in. Handed to {@link BratEvents#LIGHT_SOURCES} listeners and filled again on
 * every start-up and /reload. A block can be given a colour ({@code 0xRRGGBB}), or be told to take its colour from its
 * own texture (the average of its bright pixels, saturated, as Better Light does), or be left to the game's default.
 * Only blocks that already give off light are lit by it: this sets colour, not brightness.
 */
public final class BratLightSources {
    /** Ask for a block's colour to come from its texture. */
    public static final int FROM_TEXTURE = -1;

    private final Map<Integer, Integer> colours = new LinkedHashMap<>();
    private final Map<Integer, String> owners = new HashMap<>();
    private final List<String> problems = new ArrayList<>();
    private final ToIntFunction<String> resolver;

    /** @param resolver turns a block name ({@code marshintine:rose_torch}, {@code rose_torch} or a number) into its id, or -1 */
    public BratLightSources(ToIntFunction<String> resolver) { this.resolver = resolver; }

    public BratLightSources colour(int blockId, int rgb) {
        if (blockId < 0 || blockId > 255) { problems.add("no block " + blockId); return this; }
        colours.put(blockId, rgb < 0 ? FROM_TEXTURE : rgb & 0xFFFFFF);
        owners.put(blockId, BratRBI.currentOwner());
        return this;
    }

    public BratLightSources colour(String block, int rgb) {
        int id = resolve(block);
        if (id < 0) { problems.add("no block named " + block); return this; }
        return colour(id, rgb);
    }

    /** Parses {@code #RRGGBB}, {@code RRGGBB} or {@code texture}. */
    public BratLightSources colour(String block, String colour) {
        int rgb = parse(colour);
        if (rgb == Integer.MIN_VALUE) { problems.add("bad colour for " + block + ": " + colour); return this; }
        return colour(block, rgb);
    }

    public BratLightSources fromTexture(String block) { return colour(block, FROM_TEXTURE); }
    public BratLightSources fromTexture(int blockId) { return colour(blockId, FROM_TEXTURE); }

    public int resolve(String block) {
        if (block == null) return -1;
        String b = block.trim();
        try { int n = Integer.parseInt(b); return n >= 0 && n <= 255 ? n : -1; } catch (NumberFormatException ignored) {}
        return resolver == null ? -1 : resolver.applyAsInt(b);
    }

    public static int parse(String colour) {
        if (colour == null) return Integer.MIN_VALUE;
        String c = colour.trim().toLowerCase(Locale.ROOT);
        if (c.equals("texture")) return FROM_TEXTURE;
        if (c.startsWith("#")) c = c.substring(1);
        if (c.startsWith("0x")) c = c.substring(2);
        if (c.length() != 6) return Integer.MIN_VALUE;
        try { return Integer.parseInt(c, 16); } catch (NumberFormatException e) { return Integer.MIN_VALUE; }
    }

    /** Every block given a colour: block id to {@code 0xRRGGBB} or {@link #FROM_TEXTURE}. */
    public Map<Integer, Integer> colours() { return Collections.unmodifiableMap(colours); }
    public String owner(int blockId) { return owners.getOrDefault(blockId, "?"); }
    public List<String> problems() { return Collections.unmodifiableList(problems); }
}
