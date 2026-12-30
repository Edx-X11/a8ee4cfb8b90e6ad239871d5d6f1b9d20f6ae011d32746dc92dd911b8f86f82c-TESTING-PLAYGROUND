package xyz.etworks.marshintine;

/**
 * Alpha v0.1.170 The Flattening: block commands that take names.
 *
 * <pre>
 *   /setblock x y z block            e.g. /setblock ~ ~-1 ~ marshintine:drystane
 *   /fill x1 y1 z1 x2 y2 z2 block [replace other]
 *   /blockat x y z                   says what stands there, by name and id
 * </pre>
 * Coordinates may be relative to the player ({@code ~}, {@code ~2}, {@code ~-1}). A block is a name
 * ({@code marshintine:granite_setts}, {@code timber_planks[1]}) or a number ({@code 25}, {@code 25:1}, or an unstated
 * block's own number such as {@code 349} for Basalt, v0.1.173). They are cheats:
 * blocked in a Single Life realm.
 */
public final class MarshintineBlockCommands {
    private MarshintineBlockCommands() {}

    /** The most blocks one /fill may change (32 x 32 x 32). */
    public static final int FILL_LIMIT = 32768;

    /** v0.1.173: whether the block at a cell is the one /fill was told to replace. */
    static boolean matches(InfiniteChunkWorld w, int x, int y, int z, int[] only, int onlyId) {
        int id = w.getBlockId(x, y, z);
        if (onlyId > 255 && MarshintineUnstated.isUnstated(onlyId)) return id <= 255 && MarshintineUnstated.idOf(id, w.getMeta(x, y, z)) == onlyId;
        return id == only[0] && (only[0] > 255 || w.getMeta(x, y, z) == only[1]);
    }

    /**
     * Maintenance 2026-12-30: told after a command replaced a block that keeps things by its place (a chest, kiln, rack,
     * jar, pot, workshop, barrel, shelf, bee home ...), with the old block's low byte and state, so the game can spill what
     * it held as breaking does. Without it the contents stayed keyed at the place and the next such block set there got them.
     */
    public interface Replaced { void replaced(int x, int y, int z, int id, int meta); }

    /** Maintenance 2026-12-30: whether the block at a cell (full id and state) keeps things by its place. */
    public static boolean keepsThings(int full, int meta) {
        if (MarshintineMechanisms.keepsByPlace(full, meta)) return true;
        if (full < 0 || full > 255) return false;   /* a flattened id's low byte means nothing */
        return MarshintineChests.isChest(full) || full == MarshintineNewBlocks.HOPPER || full == MarshintineNewBlocks.DISPENSER
                || MarshintineKilns.isKiln(full) || full == MarshintineJukebox.JUKEBOX || full == MarshintineMasonry.HOST;
    }

    /** Runs a block command, or returns null when cmd isn't one. */
    public static String run(String cmd, String[] a, InfiniteChunkWorld w, double px, double py, double pz) { return run(cmd, a, w, px, py, pz, null); }

    /** Runs a block command, telling {@code onReplace} (may be null) about every block with contents it replaced. */
    public static String run(String cmd, String[] a, InfiniteChunkWorld w, double px, double py, double pz, Replaced onReplace) {
        try {
            switch (cmd) {
                case "setblock": {
                    if (a.length < 4) return "USAGE: /SETBLOCK X Y Z BLOCK";
                    int x = coord(a[0], px), y = coord(a[1], py), z = coord(a[2], pz);
                    int[] b = MarshintineBlockNames.parse(a[3]);
                    if (b == null) return "NO BLOCK CALLED " + a[3].toUpperCase();
                    if (y <= InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return "THAT PLACE IS OUT OF THE WORLD";
                    put(w, x, y, z, b, onReplace);
                    return "SET " + x + " " + y + " " + z + " TO " + MarshintineBlockNames.nameOf(b[0], b[1]).toUpperCase();
                }
                case "fill": {
                    if (a.length < 7) return "USAGE: /FILL X1 Y1 Z1 X2 Y2 Z2 BLOCK [REPLACE BLOCK]";
                    int x1 = coord(a[0], px), y1 = coord(a[1], py), z1 = coord(a[2], pz), x2 = coord(a[3], px), y2 = coord(a[4], py), z2 = coord(a[5], pz);
                    int[] b = MarshintineBlockNames.parse(a[6]);
                    if (b == null) return "NO BLOCK CALLED " + a[6].toUpperCase();
                    int[] only = null;
                    if (a.length >= 9 && a[7].equalsIgnoreCase("replace")) { only = MarshintineBlockNames.parse(a[8]); if (only == null) return "NO BLOCK CALLED " + a[8].toUpperCase(); }
                    int onlyId = only == null ? 0 : MarshintineUnstated.identity(only[0], only[1]);   /* v0.1.173 "replace carved_pumpkin" takes every way it faces */
                    int lx = Math.min(x1, x2), hx = Math.max(x1, x2), ly = Math.max(InfiniteChunkWorld.MIN_Y + 1, Math.min(y1, y2)), hy = Math.min(InfiniteChunkWorld.MAX_Y - 1, Math.max(y1, y2)), lz = Math.min(z1, z2), hz = Math.max(z1, z2);
                    long vol = (long) (hx - lx + 1) * (hy - ly + 1) * (hz - lz + 1);
                    if (hy < ly) return "THAT PLACE IS OUT OF THE WORLD";
                    if (vol > FILL_LIMIT) return "TOO MANY BLOCKS (" + vol + "); /FILL CHANGES AT MOST " + FILL_LIMIT;
                    int n = 0;
                    for (int x = lx; x <= hx; x++) for (int y = ly; y <= hy; y++) for (int z = lz; z <= hz; z++) {
                        if (only != null && !matches(w, x, y, z, only, onlyId)) continue;
                        put(w, x, y, z, b, onReplace); n++;
                    }
                    return "FILLED " + n + " BLOCKS WITH " + MarshintineBlockNames.nameOf(b[0], b[1]).toUpperCase();
                }
                case "blockat": {
                    if (a.length < 3) return "USAGE: /BLOCKAT X Y Z";
                    int x = coord(a[0], px), y = coord(a[1], py), z = coord(a[2], pz);
                    int id = w.getBlockId(x, y, z), m = id > 255 ? 0 : w.getMeta(x, y, z);
                    int own = MarshintineUnstated.identity(id, m);   /* v0.1.173 an unstated block shows its own id, then where it is stored */
                    return x + " " + y + " " + z + ": " + MarshintineBlockNames.nameOf(id, m).toUpperCase() + " (" + (own != id ? own + ", STORED AS " : "") + id + (m != 0 ? ":" + m : "") + ")";
                }
                default: return null;
            }
        } catch (NumberFormatException e) { return "COORDINATES ARE NUMBERS, OR ~ FOR WHERE YOU STAND"; }
    }

    private static void put(InfiniteChunkWorld w, int x, int y, int z, int[] b, Replaced onReplace) {
        int full = w.getBlockId(x, y, z), meta = w.getMeta(x, y, z), low = w.getBlock(x, y, z) & 0xFF;
        boolean keeps = onReplace != null && keepsThings(full, meta);
        if (b[0] > 255) w.setBlockId(x, y, z, b[0]);
        else w.setBlock(x, y, z, b[0], b[1]);
        if (keeps && (w.getBlockId(x, y, z) != full || w.getMeta(x, y, z) != meta)) onReplace.replaced(x, y, z, low, meta);   /* the same block set again keeps what it holds */
    }

    /** A coordinate: a whole number, or ~ / ~n relative to the player. */
    static int coord(String s, double here) {
        s = s.trim();
        if (s.startsWith("~")) return (int) Math.floor(here) + (s.length() == 1 ? 0 : Integer.parseInt(s.substring(1)));
        return Integer.parseInt(s);
    }
}
