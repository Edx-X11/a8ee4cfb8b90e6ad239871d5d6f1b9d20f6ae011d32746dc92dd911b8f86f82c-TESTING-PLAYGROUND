package xyz.etworks.marshintine;

/**
 * Alpha v0.1.216 Carpentry: timber framing at the Joiner's Bench.
 *
 * <ul>
 * <li><b>The carpenter's tools</b>, one for each tool tier: a Wooden Mallet (tier 1), then the Flint, Cobalt, Rose
 *     Crystal, Garnet, Voidsilver and Heartsteel Saws (tiers 2 to 7). Craft one with two of its material and a stick in a
 *     row (the mallet: two planks and a stick).</li>
 * <li><b>The Framing page</b> of the Joiner's Bench: thirteen timber-frame shapes, in any wood. Each needs a tool of
 *     its tier in your pack; the best one you carry is used. Every cut wears it a little, and a better tool than a
 *     shape needs cuts one more piece for every two tiers it has to spare.</li>
 * <li>The frame panels are thin and lie flush against the far side of their block, so set against a wall of plaster,
 *     daub, brick or stone they make a timbered front. Posts, beams and braces stand in the middle of their block.</li>
 * </ul>
 * The shapes are ordinary bench shapes (numbers {@link #FIRST_SHAPE} up, append only), so they place, turn, flip,
 * collide, light, save and break back like every other shaped block.
 */
public final class MarshintineCarpentry {
    private MarshintineCarpentry() { }

    public static final int MALLET = 1264, FLINT_SAW = 1265, COBALT_SAW = 1266, ROSE_SAW = 1267, GARNET_SAW = 1268, VOIDSILVER_SAW = 1269, HEARTSTEEL_SAW = 1270;
    public static final int FIRST = 1264, LAST = 1270;
    /** Per tool, tier 1..7: {item, material it's made of (0 = any planks), durability}. */
    static final int[][] TOOLS = {{MALLET, 0, 60}, {FLINT_SAW, 141, 150}, {COBALT_SAW, 85, 250}, {ROSE_SAW, 7, 512}, {GARNET_SAW, 476, 1000}, {VOIDSILVER_SAW, 412, 1561}, {HEARTSTEEL_SAW, 517, 2400}};
    public static final String[] TOOL_KEYS = {"wooden_mallet", "flint_saw", "cobalt_saw", "rose_crystal_saw", "garnet_saw", "voidsilver_saw", "heartsteel_saw"};
    public static final String[] TOOL_NAMES = {"WOODEN MALLET", "FLINT SAW", "COBALT SAW", "ROSE CRYSTAL SAW", "GARNET SAW", "VOIDSILVER SAW", "HEARTSTEEL SAW"};
    static final String[] MATERIAL_NAMES = {"planks", "Flint", "Cobalt Ingots", "Rose Crystal", "Ember Garnets", "Voidsilver Ingots", "Heartsteel"};
    static final int STICK = 12;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    /** A carpenter's tool's tier (1..7), or 0. */
    public static int tier(int id) { return owns(id) ? id - FIRST + 1 : 0; }
    public static int durability(int tier) { return TOOLS[tier - 1][2]; }
    public static String toolName(int tier) { return TOOL_NAMES[tier - 1]; }
    public static String recipeText(int tier) { return "Craft: two " + MATERIAL_NAMES[tier - 1] + " and a stick in a row"; }

    // ---- the framing shapes -------------------------------------------------------------------------------------------
    /** The first framing shape's number among the bench shapes. */
    public static final int FIRST_SHAPE = 15;
    public static final String[] SHAPE_NAMES = {"TIMBER POST", "TIMBER BEAM", "TIMBER BRACE", "TIMBER FRAME", "BRACED FRAME", "CLOSE STUDDING",
            "CROSSED FRAME", "MULLIONED FRAME", "CHEVRON FRAME", "CURVED BRACE FRAME", "ROOF TRUSS", "MOULDED BEAM", "HAMMERBEAM BRACKET"};
    /** The tool tier each needs. */
    public static final int[] SHAPE_TIER = {1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7};
    public static final int[] SHAPE_YIELD = {4, 4, 4, 2, 2, 2, 2, 2, 2, 2, 1, 2, 1};
    public static int count() { return SHAPE_NAMES.length; }
    public static boolean isFraming(int shape) { return shape >= FIRST_SHAPE && shape < FIRST_SHAPE + count(); }
    public static int tierFor(int shape) { return isFraming(shape) ? SHAPE_TIER[shape - FIRST_SHAPE] : 0; }
    /** Pieces from one block with a tool of this tier: one more for every two tiers to spare. */
    public static int yield(int shape, int toolTier) {
        int i = shape - FIRST_SHAPE;
        return SHAPE_YIELD[i] + Math.max(0, (toolTier - SHAPE_TIER[i]) / 2);
    }

    /**
     * Solid parts of a framing shape in the bench frame (s across, y up, a away from you, 0..15).
     *
     * <p>v0.1.217 one grid for everything: posts, beams and braces are six parts square and centred, as are the truss
     * and the hammerbeam; a frame panel's edge members are three parts, so two panels side by side make one six-part
     * post or rail, the same as a timber post or beam. Diagonals run exactly corner to corner, and inner members
     * (studs, mullions, king posts) are centred and four parts wide.
     */
    public static boolean shapeAt(int shape, int s, int y, int a) {
        boolean face = a >= 13;                                          /* a frame panel: three parts thick, against the far side */
        boolean core = a >= 5 && a <= 10;                                /* the six-part middle that posts, beams and trusses share */
        boolean border = s < 3 || s > 12 || y < 3 || y > 12;
        boolean mid = s >= 6 && s <= 9;                                  /* a centred four-part member */
        return switch (shape - FIRST_SHAPE) {
            case 0 -> s >= 5 && s <= 10 && core;                         /* a square post */
            case 1 -> y <= 5 && core;                                    /* a beam across the bottom of its block, resting on the posts below */
            case 2 -> s >= 5 && s <= 10 && diag(a, y);                   /* a knee brace rising away from you, corner to corner */
            case 3 -> face && border;
            case 4 -> face && (border || diag(s, y));
            case 5 -> face && (y < 3 || y > 12 || s < 3 || s > 12 || mid);   /* close studding: even studs between a sill and a head */
            case 6 -> face && (border || diag(s, y) || diag(15 - s, y));
            case 7 -> face && (border || mid || y >= 6 && y <= 9);
            case 8 -> face && (border || vee(s, y));
            case 9 -> face && (border || curved(s, y));
            case 10 -> core && (y <= 5 || mid || rafter(s, y));           /* a king-post truss on a tie as deep as a beam, so it lines up with the beams beside it */
            case 11 -> moulded(s, y, a);
            case 12 -> core && hammerbeam(s, y);
            default -> false;
        };
    }
    /** On the corner-to-corner diagonal, three parts wide. */
    static boolean diag(int u, int v) { return Math.abs(u - v) <= 1; }
    /** A clean V from the two top corners down to the middle of the sill. */
    static boolean vee(int s, int y) { double h = Math.min(s + 0.5, 15.5 - s); return Math.abs((y + 0.5) - (16 - 2 * h)) / Math.sqrt(5) <= 1.25; }
    /** The rafters, from the two bottom corners up to the head of the king post. */
    static boolean rafter(int s, int y) { double h = Math.min(s + 0.5, 15.5 - s); return Math.abs((y + 0.5) - 2 * h) / Math.sqrt(5) <= 0.95; }
    /** A curved brace sweeping from the lower left corner to the upper right one, three parts wide. */
    static boolean curved(int s, int y) {
        double ds = s - 15.5, dy = y + 0.5, r = Math.sqrt(ds * ds + dy * dy);
        return r >= 13.0 && r <= 16.0;
    }
    /** A beam with chamfered arrises and a rope moulding twisting along its face, on the same six-part core. */
    static boolean moulded(int s, int y, int a) {
        if (y > 5 || a < 5 || a > 10) return false;
        if ((y == 0 || y == 5) && (a == 5 || a == 10)) return false;              /* the chamfers */
        if (a == 5 && y >= 1 && y <= 4 && (s + y) % 3 == 0) return false;        /* the rope's twist, cut into the face toward you */
        return true;
    }
    /** A hammerbeam bracket: a wall post, a hammer beam out from it on a curved brace, and a pendant at the beam's end. */
    static boolean hammerbeam(int s, int y) {
        if (s <= 2) return true;                                                  /* the wall post */
        if (y >= 10 && y <= 13) return true;                                      /* the hammer beam */
        double ds = s - 15.5, dy = y + 0.5, r = Math.sqrt(ds * ds + dy * dy);
        if (s <= 11 && y <= 9 && r >= 10.5 && r <= 13.5) return true;            /* the curved brace beneath it */
        return s >= 12 && s <= 15 && y >= 5 && y <= 9 && !(y == 5 && (s == 12 || s == 15));   /* the pendant, its foot rounded */
    }

    // ---- the tools ------------------------------------------------------------------------------------------------------
    /** The best carpenter's tool in the player's pack (its slot), or -1. */
    public static int bestToolSlot(int[] invIds, int[] invCounts, int[] invTags) {
        int best = -1, bt = 0;
        for (int i = 0; i < invIds.length; i++) {
            int t = tier(invIds[i]);
            if (t > bt && invCounts[i] > 0 && MarshintineToolWear.left(invIds[i], invTags[i]) > 0) { bt = t; best = i; }   /* a worn-out tool doesn't count */
        }
        return best;
    }
    public static int bestTier(int[] invIds, int[] invCounts, int[] invTags) { int s = bestToolSlot(invIds, invCounts, invTags); return s < 0 ? 0 : tier(invIds[s]); }

    /** Feats earned at the bench, for the game to pass on (the menu can't reach the game). */
    static final java.util.List<String> FEATS = new java.util.ArrayList<>();
    public static java.util.List<String> takeFeats() { java.util.List<String> l = new java.util.ArrayList<>(FEATS); FEATS.clear(); return l; }

    static boolean planks(int id) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        return d != null && d.block && d.key.endsWith("planks") && MarshintineMasonryBench.materialOf(id, 1) != null;
    }
    /** Two of a tool's material and a stick in a row (either way round): {tool, 1}. */
    public static int[] recipe(int[] p, int h, int w) {
        int[] row = null;
        if (h == 1 && w == 3) row = p;
        else if (h == 3 && w == 1) row = p;
        if (row == null) return null;
        int m = -1, a = row[0], b = row[1], c = row[2];
        if (c == STICK && a == b) m = a; else if (a == STICK && b == c) m = b;
        if (m <= 0) return null;
        if (planks(m)) return new int[]{MALLET, 1};
        for (int t = 1; t < TOOLS.length; t++) if (TOOLS[t][1] == m) return new int[]{TOOLS[t][0], 1};
        return null;
    }

    // ---- pictures -------------------------------------------------------------------------------------------------------
    static final int[][] BLADE = {{0, 0, 0}, {120, 112, 104}, {74, 110, 168}, {226, 128, 168}, {196, 58, 42}, {150, 160, 206}, {150, 32, 44}};
    public static int[] iconAt(int id, int S) {
        int[] px = new int[S * S];
        int t = tier(id);
        if (t == 0) return px;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            double u = (x + 0.5) / S, v = (y + 0.5) / S, n = MarshintineHdArt.lattice(x, y, S, 7 + t) * 0.12 - 0.06;
            int c = 0;
            if (t == 1) {   /* a mallet: a round wooden head on a handle */
                boolean head = Math.abs(u - 0.5) < 0.30 && v > 0.12 && v < 0.42;
                boolean handle = Math.abs(u - 0.5) < 0.06 && v >= 0.42 && v < 0.92;
                if (head) { double g = Math.sin(u * 40) * 0.06; c = rgb(170 * (1 + g + n), 122 * (1 + g + n), 70 * (1 + g + n)); if (v < 0.16 || v > 0.38) c = mul(c, 0.8); }
                else if (handle) c = rgb(128 * (1 + n), 88 * (1 + n), 52 * (1 + n));
            } else {   /* a saw: a toothed blade on a wooden handle, the blade in its material */
                double bu = u * 0.85 + v * 0.15;
                boolean blade = v > 0.30 && v < 0.62 - (bu - 0.1) * 0.18 && u > 0.08 && u < 0.72;
                boolean teeth = !blade && v >= 0.62 - (bu - 0.1) * 0.18 && v < 0.68 - (bu - 0.1) * 0.18 && u > 0.08 && u < 0.72 && ((int) (u * S / 2.0) % 2 == 0);
                boolean grip = u >= 0.70 && u < 0.92 && v > 0.24 && v < 0.70 && !(u > 0.76 && u < 0.86 && v > 0.36 && v < 0.56);
                int[] m = BLADE[t - 1];
                if (blade || teeth) { double sh = blade && v < 0.36 ? 1.2 : 1.0; c = rgb(m[0] * sh * (1 + n), m[1] * sh * (1 + n), m[2] * sh * (1 + n)); }
                else if (grip) c = rgb(124 * (1 + n), 80 * (1 + n), 46 * (1 + n));
            }
            px[y * S + x] = c;
        }
        outline(px, S);
        return px;
    }
    static int rgb(double r, double g, double b) { return MarshintineHdArt.rgb(r, g, b); }
    static int mul(int c, double f) { return rgb(((c >> 16) & 255) * f, ((c >> 8) & 255) * f, (c & 255) * f); }
    static void outline(int[] px, int S) {
        int[] o = px.clone();
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            if ((o[y * S + x] >>> 24) != 0) continue;
            boolean near = false;
            for (int k = 0; k < 4 && !near; k++) { int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), ny = y + (k == 2 ? 1 : k == 3 ? -1 : 0); if (nx >= 0 && ny >= 0 && nx < S && ny < S && (o[ny * S + nx] >>> 24) != 0) near = true; }
            if (near) px[y * S + x] = 0xFF241A14;
        }
    }
}
