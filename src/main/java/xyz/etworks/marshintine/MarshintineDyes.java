package xyz.etworks.marshintine;

/**
 * v0.1.151 Dyes of the Highlands: fifty dyes, each ground from something in the world that could really give a colour:
 * flowers, leaves, mosses, mushrooms, roots and fruit, clays, ores and crystals. The six older dyes (heather, berry,
 * sulfur, rose pink, sea cyan, peat amber) are part of the set; the forty-four new ones are items 681..724.
 *
 * <p>One source item makes two of its dye. Every dye mixes into a Dyeable Candle ({@link MarshintineLamps#mix}), and Charcoal
 * and Bone still count as black and white where the older recipes take them.
 */
public final class MarshintineDyes {
    private MarshintineDyes() {}

    public static final int FIRST_NEW = 681, LAST_NEW = 724;

    /** One dye: item id, key, name, colour, the item it is ground from. */
    public record Dye(int id, String key, String name, int rgb, int source) {}

    public static final Dye[] ALL = {
            // the older six
            new Dye(216, "heather_dye", "HEATHER DYE", 0x8E4FB8, 100),
            new Dye(217, "berry_dye", "BERRY DYE", 0xB3262A, 102),
            new Dye(218, "sulfur_dye", "SULFUR DYE", 0xF2D23A, 196),
            new Dye(282, "rose_pink_dye", "ROSE PINK DYE", 0xF08FB4, 9),
            new Dye(283, "sea_cyan_dye", "SEA CYAN DYE", 0x2FA9BA, 275),
            new Dye(347, "peat_amber_dye", "PEAT AMBER DYE", 0xC77A2A, 232),
            // whites, blacks and greys
            new Dye(681, "bone_white_dye", "BONE WHITE DYE", 0xF4F1E8, 463),          // bone meal
            new Dye(682, "charcoal_black_dye", "CHARCOAL BLACK DYE", 0x1E1C1C, 27),   // charcoal
            new Dye(683, "flint_grey_dye", "FLINT GREY DYE", 0x6E7074, 141),          // flint
            new Dye(684, "ash_grey_dye", "ASH GREY DYE", 0xA8A6A2, 376),              // highland ash
            new Dye(685, "tattie_cream_dye", "TATTIE CREAM DYE", 0xEADDB0, 460),      // tatties
            new Dye(686, "straw_dye", "STRAW DYE", 0xE2C877, 155),                    // wheat
            new Dye(687, "sandstone_buff_dye", "SANDSTONE BUFF DYE", 0xD9B98A, 229),  // sandstone
            // yellows and golds
            new Dye(688, "gorse_yellow_dye", "GORSE YELLOW DYE", 0xFFD21F, 357),      // gorse
            new Dye(689, "autumn_gold_dye", "AUTUMN GOLD DYE", 0xD89A1E, 360),        // golden leaf litter
            new Dye(690, "glowberry_gold_dye", "GLOWBERRY GOLD DYE", 0xF6B73C, 565),  // glow berries
            new Dye(691, "lichen_lime_dye", "LICHEN LIME DYE", 0xB4E04A, 95),         // glowing cave lichen
            // oranges and browns
            new Dye(692, "pumpkin_orange_dye", "PUMPKIN ORANGE DYE", 0xE8761C, 454),  // a carved pumpkin (a whole one gives seeds)
            new Dye(693, "tangerine_dye", "TANGERINE DYE", 0xFF9A3C, 560),            // sky carrot
            new Dye(694, "terracotta_dye", "TERRACOTTA DYE", 0xB45A3A, 168),          // clay
            new Dye(695, "rust_dye", "RUST DYE", 0x9A3E1E, 276),                      // iron scraps
            new Dye(696, "mushroom_brown_dye", "MUSHROOM BROWN DYE", 0x7A5236, 227),  // brown mushroom cap
            new Dye(697, "fawn_dye", "FAWN DYE", 0xB08A62, 235),                      // brown toadstool
            new Dye(698, "reed_khaki_dye", "REED KHAKI DYE", 0xA89A5E, 99),           // loch sugar reeds
            // reds and pinks
            new Dye(699, "toadstool_scarlet_dye", "TOADSTOOL SCARLET DYE", 0xE0281E, 234),  // red toadstool
            new Dye(700, "garnet_crimson_dye", "GARNET CRIMSON DYE", 0x8E1030, 476),  // ember garnet
            new Dye(701, "watermelon_dye", "WATERMELON DYE", 0xF2546A, 563),          // two melon slices side by side (one gives seeds)
            new Dye(702, "coral_pink_dye", "CORAL PINK DYE", 0xF77E8E, 162),          // pink coral
            new Dye(703, "coral_salmon_dye", "CORAL SALMON DYE", 0xF5926A, 165),      // coral fan
            new Dye(704, "blossom_pink_dye", "BLOSSOM PINK DYE", 0xF7C2D6, 97),       // cherry blossom leaves
            new Dye(705, "rose_quartz_dye", "ROSE QUARTZ DYE", 0xE7A6C2, 186),        // rose crystal shard
            // purples
            new Dye(706, "thistle_mauve_dye", "THISTLE MAUVE DYE", 0xB070C8, 359),    // thistle
            new Dye(707, "amethyst_violet_dye", "AMETHYST VIOLET DYE", 0x7A3EC8, 86), // highland amethyst
            new Dye(708, "neep_plum_dye", "NEEP PLUM DYE", 0x6E2A5E, 459),            // neeps (the purple of the root)
            new Dye(709, "gloamite_dusk_dye", "GLOAMITE DUSK DYE", 0x5A3A8A, 413),    // gloamite shard
            new Dye(710, "spore_lilac_dye", "SPORE LILAC DYE", 0xC6A8E8, 402),        // spore tuft
            new Dye(711, "gloomcap_indigo_dye", "GLOOMCAP INDIGO DYE", 0x3A2E8E, 400),// gloomcap
            // blues
            new Dye(712, "bluebell_blue_dye", "BLUEBELL BLUE DYE", 0x4A62D8, 358),    // bluebells
            new Dye(713, "cobalt_blue_dye", "COBALT BLUE DYE", 0x1E48B8, 85),         // cobalt ingot
            new Dye(714, "abyss_navy_dye", "ABYSS NAVY DYE", 0x16224E, 498),          // abyssite
            new Dye(715, "coral_blue_dye", "CORAL BLUE DYE", 0x3E9AE8, 163),          // blue coral
            new Dye(716, "periwinkle_dye", "PERIWINKLE DYE", 0x8C9AF0, 237),          // marshdust
            new Dye(717, "lumen_aqua_dye", "LUMEN AQUA DYE", 0x5EE8D8, 488),          // lumen moss
            new Dye(718, "shroom_teal_dye", "SHROOM TEAL DYE", 0x1E8E8A, 401),        // hollow shroom
            // greens
            new Dye(719, "leaf_green_dye", "LEAF GREEN DYE", 0x4E9A2E, 5),            // valley leaves
            new Dye(720, "moss_green_dye", "MOSS GREEN DYE", 0x5E7A2A, 279),          // moss clump
            new Dye(721, "kelp_olive_dye", "KELP OLIVE DYE", 0x5E6A1E, 167),          // kelp
            new Dye(722, "lily_jade_dye", "LILY JADE DYE", 0x3EAA6E, 230),            // lily pad
            new Dye(723, "vine_forest_dye", "VINE FOREST DYE", 0x2E5E2A, 231),        // climbing vines
            new Dye(724, "scrub_sage_dye", "SCRUB SAGE DYE", 0x8EA27A, 233),          // scrub bush
    };

    static final Dye[] BY_ID = new Dye[1024];
    static final Dye[] BY_SOURCE = new Dye[1024];
    static {
        for (Dye d : ALL) { BY_ID[d.id] = d; if (d.id >= FIRST_NEW) BY_SOURCE[d.source] = d; }
    }

    static final int WATERMELON_SOURCE = 563;
    public static boolean isNew(int id) { return id >= FIRST_NEW && id <= LAST_NEW; }
    public static Dye of(int id) { return id >= 0 && id < BY_ID.length ? BY_ID[id] : null; }

    /** A dye's colour (Charcoal and Bone count as black and white), or -1 when the item is no dye. */
    public static int rgb(int item) {
        if (item == 27) return 0x1E1C1C;
        if (item == 215) return 0xF9F7F0;
        Dye d = of(item);
        return d == null ? -1 : d.rgb;
    }

    /** One source on its own makes two of its dye (new dyes; the older six keep their own recipes). */
    public static int[] recipe(int[] g, int h, int w) {
        if (g != null && h == 1 && w == 2 && g[0] == WATERMELON_SOURCE && g[1] == WATERMELON_SOURCE) return new int[]{BY_SOURCE[WATERMELON_SOURCE].id, 2};
        if (g == null || h != 1 || w != 1 || g[0] <= 0 || g[0] >= BY_SOURCE.length || g[0] == WATERMELON_SOURCE) return null;
        Dye d = BY_SOURCE[g[0]];
        return d == null ? null : new int[]{d.id, 2};
    }

    /** A dye's picture: a little heap of powder in its colour, lit from the top left. */
    public static int[] icon16(int id) {
        int[] c = new int[256];
        Dye d = of(id);
        if (d == null) return c;
        int r0 = d.rgb >> 16 & 255, g0 = d.rgb >> 8 & 255, b0 = d.rgb & 255;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = (x - 7.5) / 6.2, dy = (y - 11.0) / 4.6;
            double heap = 1 - dx * dx - (dy < 0 ? dy * dy * 0.55 : dy * dy * 2.6);
            if (y < 5 || heap <= 0) continue;
            double light = 0.78 + 0.34 * (1 - (x + (y - 5) * 0.8) / 18.0);
            long h = MarshintineNoise.hash(0xD7E5L + id, x, y);
            double grain = 0.92 + ((h >>> 11) & 255) / 255.0 * 0.16;
            double k = light * grain * (heap < 0.12 ? 0.8 : 1);
            c[y * 16 + x] = 0xFF000000 | (cl((int) (r0 * k)) << 16) | (cl((int) (g0 * k)) << 8) | cl((int) (b0 * k));
        }
        return c;
    }
    static int cl(int v) { return v < 0 ? 0 : Math.min(255, v); }
}
