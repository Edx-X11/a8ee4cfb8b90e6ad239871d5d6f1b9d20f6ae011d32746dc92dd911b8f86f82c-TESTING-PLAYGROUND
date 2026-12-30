package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintineAtlasExt.*;

/**
 * Atlas extension art added after v0.1.13: the v0.1.14 terrain faces (extension tiles 24..54), the icons of items 349
 * and up, and the texture-audit fixes for ids that used to share one picture. Everything is drawn in memory at
 * startup; the atlas PNG files are never changed.
 */
public final class MarshintineAtlasExt2 {
    private MarshintineAtlasExt2() {}

    public static final int T_BASALT_SIDE = 24, T_BASALT_TOP = 25, T_GRANITE = 26, T_CALCITE = 27, T_DARK_BRICKS = 28,
            T_BUDDING_ROSE = 29, T_BUDDING_CORUNDUM = 30,
            T_ROSE_CLUSTER = 31,   // 31..34: full cluster, small, medium, large bud
            T_COR_CLUSTER = 35,    // 35..38
            T_MARSH_CLUSTER = 39,  // 39..42
            T_GORSE = 43, T_BLUEBELLS = 44, T_THISTLE = 45, T_LEAF_LITTER = 46,
            T_BIRCH_BARK = 47, T_BIRCH_TOP = 48, T_BIRCH_BARK_H = 49, T_LOG_BARK_H = 50, T_LOG_MOSSY = 51,
            T_SKY_CLOUD = 52, T_GRAVISAND = 53, T_MEGALITH = 54;
    public static final int FIRST_TILE = 24, LAST_TILE = 54;

    public static int[] tile(int index) { return MarshintineAtlasExt.tile(index); }

    /** Texture-audit redirects: ids whose faces used to be another block's picture (v0.1.14), or null. */
    public static int[] auditTile(int id, int faceKind) {
        return switch (id) {
            case 51 -> tile(T_SKY_CLOUD);          // Sky Cloud no longer wears Heather Wool
            case 57 -> tile(T_GRAVISAND);          // Gravisand no longer looks like Bog Quicksand
            case 255 -> tile(T_MEGALITH);          // Slate Megalith no longer wears Stone Brick Lamp
            default -> null;
        };
    }

    // ---- sheet painting ---------------------------------------------------------------------------------------
    /** Paints the v0.1.14 terrain tiles into an extended sheet (cell = atlas cell size in pixels). */
    static void paintTerrain(int[] sheet, int w, int cell) {
        int[] bark = read16(sheet, w, cell, MarshintineAtlasMap.builtinTile(4, 1));
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) {
            int[] t = tile(i);
            MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i, bark));
        }
    }

    /** Fixes item-sheet icons that used to repeat another item's picture (v0.1.14 texture audit). */
    static void fixItems(int[] sheet, int w, int cell) {
        for (int id : new int[]{67, 70, 281}) {
            int[] s = MarshintineAtlasMap.itemSlot(id);
            int[] icon = auditIcon(id);
            if (icon != null) MarshintineAtlasExt.paint(sheet, w, s[0] * cell, s[1] * cell, cell, icon);
        }
    }

    /** A 16x16 sample of one sheet cell (nearest pixel), for art derived from an existing face. */
    static int[] read16(int[] sheet, int w, int cell, int[] tile) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int idx = (tile[1] * cell + y * cell / 16) * w + tile[0] * cell + x * cell / 16;
            t[y * 16 + x] = idx >= 0 && idx < sheet.length ? sheet[idx] : 0xFF6B4E30;
        }
        return t;
    }

    static int[] turned(int[] src) { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) t[y * 16 + x] = src[x * 16 + (15 - y)]; return t; }

    // ---- terrain faces ------------------------------------------------------------------------------------------
    public static int[] terrain16(int i) { return terrain16(i, null); }

    static int[] terrain16(int i, int[] bark) {
        int[] t = new int[256];
        if (bark == null) { bark = new int[256]; for (int k = 0; k < 256; k++) bark[k] = shade(0xFF6E5236, 0.8f + ((k * 7 + (k >> 4)) % 5) * 0.08f); }
        switch (i) {
            case T_BASALT_SIDE -> {   // dark grey column faces split by vertical joints, a cross-crack every few blocks
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int c = 0xFF3A3B40;
                    if (x == 0 || x == 7 || x == 15) c = 0xFF232428;
                    else if (x == 1 || x == 8) c = 0xFF4A4C52;
                    t[y * 16 + x] = c;
                }
                for (int x = 1; x < 7; x++) px(t, x, 5, 0xFF2B2C31);
                for (int x = 8; x < 15; x++) px(t, x, 11, 0xFF2B2C31);
                noise(t, 241, 0.22f);
            }
            case T_BASALT_TOP -> {   // the hexagonal column end with a lighter rim
                rect(t, 0, 0, 15, 15, 0xFF2A2B30);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double dx = Math.abs(x - 7.5), dy = Math.abs(y - 7.5);
                    double hex = Math.max(dx * 0.866 + dy * 0.5, dy);   // pointy hexagon distance
                    if (hex < 6.6) t[y * 16 + x] = hex > 5.4 ? 0xFF55575E : 0xFF404248;
                }
                noise(t, 243, 0.25f);
            }
            case T_GRANITE -> {   // speckled pink-grey with black mica and white quartz
                rect(t, 0, 0, 15, 15, 0xFFA48C82);
                for (int k = 0; k < 256; k++) {
                    int h = hash(k, 26, 1) & 31;
                    if (h < 3) t[k] = 0xFF2C2828; else if (h < 7) t[k] = 0xFFE2D8D0; else if (h < 12) t[k] = 0xFFB87C6C;
                }
                noise(t, 26, 0.12f);
            }
            case T_CALCITE -> {   // chalky white with faint grey banding
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) t[y * 16 + x] = ((y + (x >> 2)) % 6 == 0) ? 0xFFCFCFC8 : 0xFFE9E8E2;
                noise(t, 27, 0.08f);
            }
            case T_DARK_BRICKS -> {   // dark slate bricks, dressed and tightly jointed (Dwarven work)
                rect(t, 0, 0, 15, 15, 0xFF33343B);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int row = y / 4, off = (row & 1) * 4;
                    if (y % 4 == 3 || (x + off) % 8 == 7) t[y * 16 + x] = 0xFF1C1C22;
                    else if (y % 4 == 0) t[y * 16 + x] = 0xFF43444C;
                }
                noise(t, 28, 0.14f);
            }
            case T_BUDDING_ROSE, T_BUDDING_CORUNDUM -> {   // crystal rock studded with the seeds of new crystal
                int base = i == T_BUDDING_ROSE ? 0xFFB0587A : 0xFF8E5C9C, hi = i == T_BUDDING_ROSE ? 0xFFF2A6C4 : 0xFFD2A8EE;
                rect(t, 0, 0, 15, 15, base);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((x * 3 + y * 5) % 11 == 0) t[y * 16 + x] = shade(base, 0.7f);
                int[][] seeds = {{3, 3}, {11, 4}, {6, 10}, {12, 12}, {2, 13}};
                for (int[] s : seeds) { px(t, s[0], s[1], hi); px(t, s[0] + 1, s[1], 0xFFFFFFFF); px(t, s[0], s[1] + 1, shade(hi, 0.8f)); }
                noise(t, i, 0.1f);
            }
            case T_ROSE_CLUSTER, T_ROSE_CLUSTER + 1, T_ROSE_CLUSTER + 2, T_ROSE_CLUSTER + 3 -> crystal(t, i - T_ROSE_CLUSTER, 0xFFE87AA6, 0xFFFFD2E4);
            case T_COR_CLUSTER, T_COR_CLUSTER + 1, T_COR_CLUSTER + 2, T_COR_CLUSTER + 3 -> crystal(t, i - T_COR_CLUSTER, 0xFFB07ADC, 0xFFEBD4FF);
            case T_MARSH_CLUSTER, T_MARSH_CLUSTER + 1, T_MARSH_CLUSTER + 2, T_MARSH_CLUSTER + 3 -> crystal(t, i - T_MARSH_CLUSTER, 0xFFC23A2E, 0xFFFF9A6E);
            case T_GORSE -> {   // a spiny green bush starred with yellow flowers
                for (int y = 4; y < 16; y++) for (int x = 1; x < 15; x++) if (Math.hypot(x - 7.5, (y - 10) * 1.3) < 7 && (hash(x, y, 43) & 3) != 0) t[y * 16 + x] = (hash(x, y, 44) & 1) == 0 ? 0xFF2F5A28 : 0xFF3F7230;
                for (int k = 0; k < 18; k++) { int x = 2 + (hash(k, 1, 43) & 11), y = 5 + (hash(k, 2, 43) & 9); if (t[y * 16 + x] != 0) { px(t, x, y, 0xFFFFD43A); px(t, x, y - 1, 0xFFF0B820); } }
            }
            case T_BLUEBELLS -> {   // arching stems hung with blue bells
                for (int s = 0; s < 3; s++) {
                    int bx = 3 + s * 4;
                    for (int y = 6; y < 16; y++) px(t, bx + (y < 9 ? (y - 9) / 2 : 0), y, 0xFF3C7A34);
                    for (int b = 0; b < 3; b++) { int x = bx - 2 + b, y = 7 + b * 2; px(t, x, y, 0xFF4E62D8); px(t, x, y + 1, 0xFF3846B4); }
                }
                for (int x = 1; x < 15; x += 3) { px(t, x, 15, 0xFF2E6428); px(t, x + 1, 14, 0xFF2E6428); }
            }
            case T_THISTLE -> {   // a purple tufted head on a spiny stalk
                for (int y = 6; y < 16; y++) px(t, 7, y, 0xFF4C7A40);
                for (int y = 9; y < 15; y += 2) { px(t, 6, y, 0xFF5E8E4C); px(t, 8, y + 1, 0xFF5E8E4C); px(t, 5, y + 1, 0xFF6E9A58); px(t, 9, y, 0xFF6E9A58); }
                rect(t, 5, 4, 9, 6, 0xFF5E7A44);
                for (int x = 4; x <= 10; x++) for (int y = 0; y <= 4; y++) if (Math.abs(x - 7) <= 1 + y / 2 && (hash(x, y, 45) & 3) != 0) px(t, x, y, (x + y) % 2 == 0 ? 0xFFA44CC8 : 0xFFC878E4);
            }
            case T_LEAF_LITTER -> {   // scattered golden and russet birch leaves, gaps between them
                for (int k = 0; k < 30; k++) {
                    int x = hash(k, 3, 46) & 15, y = hash(k, 4, 46) & 15, c = (hash(k, 5, 46) & 3) == 0 ? 0xFFB8642A : (hash(k, 6, 46) & 1) == 0 ? 0xFFE8B83C : 0xFFD49A2C;
                    px(t, x, y, c); px(t, x + 1, y, shade(c, 0.9f)); px(t, x, y + 1, shade(c, 0.85f));
                }
            }
            case T_BIRCH_BARK, T_BIRCH_BARK_H -> {   // chalk-white bark with black lenticels and scars
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) t[y * 16 + x] = (x == 0 || x == 15) ? 0xFFCFCBBE : 0xFFE8E4D8;
                int[][] marks = {{2, 2, 4}, {9, 4, 5}, {5, 9, 3}, {11, 12, 4}, {1, 13, 2}};
                for (int[] m : marks) for (int k = 0; k < m[2]; k++) px(t, m[0] + k, m[1], 0xFF2A2624);
                px(t, 12, 7, 0xFF3A3430); px(t, 13, 7, 0xFF3A3430); px(t, 4, 6, 0xFF8A8478);
                noise(t, 47, 0.06f);
                if (i == T_BIRCH_BARK_H) t = turned(t);
            }
            case T_BIRCH_TOP -> {   // pale rings inside a thin white bark ring
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    t[y * 16 + x] = d > 7.0 ? 0xFFE8E4D8 : ((int) d % 2 == 0 ? 0xFFD8C69A : 0xFFC8B282);
                }
            }
            case T_LOG_BARK_H -> t = turned(bark);   // timber bark with the grain running sideways
            case T_LOG_MOSSY -> {   // the top of a fallen log, bark under soft green moss
                int[] b = turned(bark);
                for (int k = 0; k < 256; k++) t[k] = (hash(k, 51, 2) & 7) < 5 || (k / 16 >= 4 && k / 16 <= 11 && (hash(k, 51, 3) & 3) != 0) ? mix(0xFF4E8A34, 0xFF6CA846, (hash(k, 51, 4) & 255) / 255f) : b[k];
            }
            case T_SKY_CLOUD -> {   // soft white billows with blue-grey shadows (no longer heather wool)
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double v = Math.sin(x * 0.7) + Math.cos(y * 0.6 + x * 0.2);
                    t[y * 16 + x] = v > 0.6 ? 0xFFFCFDFF : v > -0.4 ? 0xFFE6ECF6 : 0xFFC8D2E2;
                }
            }
            case T_GRAVISAND -> {   // grey-violet sand with dark heavy grains that sink (no longer bog quicksand)
                rect(t, 0, 0, 15, 15, 0xFF8C8698);
                for (int k = 0; k < 256; k++) { int h = hash(k, 53, 1) & 15; if (h < 3) t[k] = 0xFF4A4654; else if (h < 5) t[k] = 0xFFB0AAC0; }
                noise(t, 53, 0.1f);
            }
            case T_MEGALITH -> {   // a weathered standing stone face: lichen spots and a faded spiral carving
                rect(t, 0, 0, 15, 15, 0xFF6E7278);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((hash(x, y, 54) & 15) == 0) t[y * 16 + x] = 0xFF9AA86A;
                for (int a = 0; a < 40; a++) { double r = 1 + a * 0.13, ang = a * 0.55; px(t, (int) Math.round(7.5 + Math.cos(ang) * r), (int) Math.round(7.5 + Math.sin(ang) * r), 0xFF4C5056); }
                noise(t, 54, 0.12f);
            }
            default -> { }
        }
        return t;
    }

    /** A crystal sprite: stage 0 a full cluster of points, 1..3 a small, medium or large bud. */
    static void crystal(int[] t, int stage, int body, int light) {
        int[][] points = stage == 0 ? new int[][]{{7, 1, 3}, {3, 5, 2}, {11, 4, 2}, {5, 8, 2}, {10, 8, 2}}
                : stage == 1 ? new int[][]{{7, 11, 2}} : stage == 2 ? new int[][]{{7, 7, 2}, {4, 11, 1}} : new int[][]{{7, 3, 3}, {4, 8, 2}, {11, 9, 1}};
        for (int[] p : points) {
            int x0 = p[0], top = p[1], hw = p[2];
            for (int y = top; y < 16; y++) {
                int half = Math.min(hw, (y - top + 1) / 2);
                for (int x = x0 - half; x <= x0 + half; x++) px(t, x, y, x < x0 ? light : x == x0 ? mix(light, body, 0.4f) : body);
            }
            px(t, x0, top, 0xFFFFFFFF);
        }
    }

    // ---- item icons -------------------------------------------------------------------------------------------
    /** v0.1.16 disc label colours (items 365..370). */
    static final int[] DISC_LABELS = {0xFF8A5A3A, 0xFF5E7A44, 0xFF3A78B0, 0xFFE8A6C8, 0xFFB8D068, 0xFF7ADCC8};
    /** v0.1.52: the Hollow discs' labels: Ardcraig gold, glass-garden green, voidsilver violet. */
    static final int[] HOLLOW_DISC_LABELS = {0xFFD8A43A, 0xFF8CE0B0, 0xFF9A6AE0};
    /** v0.1.114: the Sky discs' labels: feather white, Eloyion gold, Yemora blue, Sky Gate cyan. */
    static final int[] SKY_DISC_LABELS = {0xFFF4F6FF, 0xFFF0D478, 0xFF5E7ACC, 0xFF7CE0FF};
    static final int[] DEEP_DISC_LABELS = {0xFF8A6A3C, 0xFF6E7A86, 0xFF3A2650, 0xFFE8B850, 0xFFC8D2DC, 0xFF283C78, 0xFFB03A3A};   /* v0.1.131: the knights' crimson */   /* v0.1.129: midnight blue */   /* v0.1.128: mist silver */   /* v0.1.126: peat brown, slate grey; v0.1.127: void purple, lantern gold */

    /** A music disc: a dark grooved record with a coloured label and a sheen. */
    static int[] disc(int label) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            if (d > 7.4) continue;
            int c = d < 2.4 ? (d < 0.9 ? 0xFF101012 : label) : ((int) (d * 2) % 2 == 0 ? 0xFF1C1C22 : 0xFF26262E);
            if (d >= 2.4 && x + y >= 13 && x + y <= 15 && x > y) c = 0xFF5A5A68;   // sheen
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Icon of a v0.1.14 item (349..364) or a v0.1.16 disc (365..370), or null. */
    static int[] icon16(int id) {
        if (MarshintineFlatBlocks.isFlat(id)) return MarshintineFlatBlocks.icon16(id);   /* v0.1.170 */
        if (id >= MarshintineSmokeworks.FIRST_ITEM && id <= MarshintineSmokeworks.LAST) return MarshintineSmokeworks.icon16(id);
        if (id == MarshintineWoods.ROWAN_BERRIES) return MarshintineWoods.icon16(id);   /* v0.1.178 */
        if (MarshintineColour.isPot(id)) return MarshintineColour.icon16(id);   /* v0.1.179 Paint Pots */
        if (id == MarshintinePottery.KNIFE) return MarshintinePottery.icon16(id);   /* v0.1.180 */
        if (id == MarshintineBottles.SALT || MarshintineBottles.isPickled(id)) return MarshintineBottles.icon16(id);   /* v0.1.181 */
        if (MarshintineLarder.owns(id)) return MarshintineLarder.icon16(id);   /* v0.1.185 */
        if (MarshintineIndustry.owns(id) || MarshintineIndustry.isGrit(id)) return MarshintineSmokeworksArt.down16(MarshintineIndustry.iconAt(id, 64), 64);   /* v0.1.222 */
        if (MarshintineCozy.owns(id)) return MarshintineCozy.icon16(id);   /* v0.1.188 */
        if (MarshintineLeads.owns(id)) return MarshintineSmokeworksArt.down16(MarshintineLeads.iconAt(id, 64), 64);   /* v0.1.201 */
        if (MarshintineRopes.owns(id)) return MarshintineSmokeworksArt.down16(MarshintineRopes.iconAt(id, 64), 64);   /* v0.1.204 */
        if (MarshintineGoats.owns(id)) return MarshintineSmokeworksArt.down16(MarshintineGoats.iconAt(id, 64), 64);   /* v0.1.210 */
        if (MarshintineCarpentry.owns(id)) return MarshintineSmokeworksArt.down16(MarshintineCarpentry.iconAt(id, 64), 64);   /* v0.1.216 */
        if (MarshintineDrying.owns(id) && id != MarshintineDrying.RACK) return MarshintineDrying.icon16(id);   /* v0.1.182 */   /* v0.1.177 bog iron, the bloom, smoked food */
        if (id >= 365 && id <= 370) return disc(DISC_LABELS[id - 365]);
        if (id >= MarshintineMusic.FIRST_HOLLOW_DISC && id < MarshintineMusic.FIRST_HOLLOW_DISC + MarshintineMusic.HOLLOW_DISC_COUNT) return disc(HOLLOW_DISC_LABELS[id - MarshintineMusic.FIRST_HOLLOW_DISC]);   // v0.1.52
        if (id == MarshintineNeroStone.NEROSTONE) return MarshintineNeroStone.icon16();   // v0.1.62
        if (id == MarshintineWorldStart.LAVA_BUCKET) return MarshintineWorldStart.icon16();   // v0.1.69
        if (id >= MarshintinePumpkins.PUMPKIN && id <= MarshintinePumpkins.PUMPKIN_PIE) return MarshintinePumpkins.icon16(id);   // v0.1.71
        if (id >= MarshintineFarm.BARLEY_SEEDS && id <= MarshintineFarm.COMPOST) return MarshintineFarm.icon16(id);
        if (id == MarshintineLopan.PURIFIED_WATER || id == MarshintineLopan.ELDER_STONE) return MarshintineLopan.icon16(id);   // v0.1.73
        if (MarshintineShrines.isCoin(id)) return MarshintineShrines.icon16(id);   // v0.1.75
        if (id >= MarshintineEmberForge.EMBER_GARNET && id <= MarshintineEmberForge.EMBER_BRICK) return MarshintineEmberForge.icon16(id);   // v0.1.76
        if (id >= MarshintineHollowBelow.GLOAMITE_PICKAXE && id <= MarshintineHollowBelow.LUMEN_MOSS) return MarshintineHollowBelow.icon16(id);   // v0.1.77
        if (id == MarshintineVoidRifts.RIFT_SHARD || id == MarshintineVoidRifts.VOID_SCAR || id == MarshintineVoidRifts.VOID_HEART) return MarshintineVoidRifts.icon16(id);   // v0.1.79
        if (id >= MarshintineRiftcraft.RIFT_PICKAXE && id <= MarshintineRiftcraft.RIFT_ANCHOR) return MarshintineRiftcraft.icon16(id);   // v0.1.80
        if ((id >= MarshintineAbyss.ABYSSITE && id <= MarshintineAbyss.ABYSSITE_SWORD) || id == MarshintineAbyss.ROOTHEART || id == MarshintineAbyss.ABYSS_ROOT) return MarshintineAbyss.icon16(id);   // v0.1.82, v0.1.85
        if (id == MarshintineGloomrays.GLOOM_MEMBRANE || id == MarshintineGloomrays.ABYSS_LANTERN) return MarshintineGloomrays.icon16(id);   // v0.1.83
        if (id == MarshintineLanternMoths.GLIMMER_DUST || id == MarshintineLanternMoths.MOTH_JAR) return MarshintineLanternMoths.icon16(id);   // v0.1.86
        if (MarshintineRootwood.isRootwood(id)) return MarshintineRootwood.icon16(id);   // v0.1.87
        if (id == MarshintineRootmother.HEARTSEED) return MarshintineRootmother.icon16(id);   // v0.1.88
        if (id >= MarshintineHeartsteel.TWINHEART && id <= MarshintineHeartsteel.HS_SWORD) return MarshintineHeartsteel.icon16(id);   // v0.1.89
        if (id >= MarshintineAnvil.BOOK && id <= MarshintineAnvil.ANVIL) return MarshintineAnvil.icon16(id);   // v0.1.92
        if (id >= MarshintineSky.ZEPHYRITE && id <= MarshintineSky.CRACKED_SKY_BRICK) return MarshintineSky.icon16(id);   // v0.1.94
        if (id >= MarshintineStarfall.FIRST_ITEM && id <= MarshintineStarfall.LAST_ITEM) return MarshintineStarfall.icon16(id);   // v0.1.96
        if (id >= MarshintineAstral.FIRST_ITEM && id <= MarshintineAstral.LAST_ITEM) return MarshintineAstral.icon16(id);   // v0.1.97
        if (id >= MarshintineEonTemples.FIRST_ITEM && id <= MarshintineEonTemples.LAST_ITEM) return MarshintineEonTemples.icon16(id);   // v0.1.98
        if (id >= MarshintineAerclouds.FIRST_ITEM && id <= MarshintineAerclouds.LAST_ITEM) return MarshintineAerclouds.icon16(id);   /* v0.1.102 */
        if (id == MarshintineSkyForge.SKY_FORGE) return MarshintineSkyForge.icon16(id);   /* v0.1.108 */
        if (id >= MarshintineSkyFarm.FIRST_ITEM && id <= MarshintineSkyFarm.LAST_ITEM) return MarshintineSkyFarm.icon16(id);   /* v0.1.109 */
        if (id >= MarshintineEloyion.FIRST_ITEM && id <= MarshintineEloyion.LAST_ITEM) return MarshintineEloyion.icon16(id);   /* v0.1.110 */
        if (id >= MarshintineMusic.FIRST_SKY_DISC && id < MarshintineMusic.FIRST_SKY_DISC + MarshintineMusic.SKY_DISC_COUNT) return disc(SKY_DISC_LABELS[id - MarshintineMusic.FIRST_SKY_DISC]);   /* v0.1.114 */
        if (id >= MarshintineMusic.FIRST_DEEP_DISC && id < MarshintineMusic.FIRST_DEEP_DISC + MarshintineMusic.DEEP_DISC_COUNT) return disc(DEEP_DISC_LABELS[id - MarshintineMusic.FIRST_DEEP_DISC]);   /* v0.1.126 */
        if (id == MarshintineClarsach.ID) return MarshintineClarsach.icon16();   /* v0.1.131 */
        if (id == MarshintineNexus.KEY) return MarshintineNexus.icon16();   /* v0.1.135 */
        if (id >= MarshintineUndercity.SKY_PANEL && id <= MarshintineUndercity.STATION_TILE) return MarshintineUndercity.icon16(id);   /* v0.1.136 */
        if (id == MarshintineUndercity.VOID_STAR) return MarshintineUndercity.starIcon16();   /* v0.1.136 */
        if (id == MarshintineLibrary.CHISELED || id == MarshintineLibrary.LECTERN) return MarshintineLibrary.icon16(id);   /* v0.1.142 */
        if (id >= MarshintineWriting.WRITERS_TABLE && id <= MarshintineWriting.WRITTEN_SCROLL) return MarshintineWriting.icon16(id);   /* v0.1.143 */
        if (id == MarshintineEnchantedScrolls.ENCHANTED_SCROLL) return MarshintineEnchantedScrolls.icon16();   /* v0.1.145 */
        if (id == MarshintineWaystations.WAYSTATION || id == MarshintineWaystations.WARP_SCROLL) return MarshintineWaystations.icon16(id);   /* v0.1.146 */
        if (id >= MarshintineBees.FIRST_ITEM && id <= MarshintineBees.LAST_ITEM) return MarshintineBees.icon16(id);   /* v0.1.150 */
        if (id >= MarshintineLamps.FIRST_ITEM && id <= MarshintineLamps.LAST_ITEM) return MarshintineLamps.icon16(id);   /* v0.1.151 */
        if (MarshintineDyes.isNew(id)) return MarshintineDyes.icon16(id);   /* v0.1.151 the new dyes */
        if (id >= MarshintineBanners.FIRST_ITEM && id <= MarshintineBanners.LAST_ITEM) return MarshintineBanners.icon16(id);   /* v0.1.153 */
        if (id >= MarshintineTrims.FIRST_ITEM && id <= MarshintineTrims.LAST_ITEM) return MarshintineTrims.icon16(id);   /* v0.1.154 */
        if (MarshintineChests.isBand(id)) return MarshintineChests.icon16(id);   /* v0.1.166 */
        if (MarshintineMasonry.isItem(id)) return MarshintineMasonryArt.icon16(id);   /* v0.1.160; v0.1.162 the hammer */
        if (id >= MarshintineInk.FIRST_ITEM && id <= MarshintineInk.LAST_ITEM) return MarshintineInk.icon16(id);   /* v0.1.161 */
        if (id >= MarshintineBaubles.FIRST_ITEM && id <= MarshintineBaubles.LAST_ITEM) return MarshintineBaubles.icon16(id);   /* v0.1.112 */
        if (id >= MarshintineSeas.FIRST_ITEM && id <= MarshintineSeas.LAST_ITEM) return MarshintineSeas.icon16(id);   /* v0.1.116 */
        if (id >= MarshintineBaubles.FISH_FIRST && id <= MarshintineBaubles.FISH_LAST) return MarshintineBaubles.icon16(id);   /* v0.1.117 */
        if (id >= MarshintineBiomes174.RUST_STONE && id <= MarshintineBiomes174.BLEACHED_STONE) return MarshintineBiomes174.icon16(id);   // v0.1.74
        if (id == MarshintineStratosphere.LIGHTNING_ROD || id == MarshintineStratosphere.CITADEL_BRICK) {   // v0.1.19 blocks
            int[] c = new int[256];
            boolean rod = id == MarshintineStratosphere.LIGHTNING_ROD;
            cube(c, MarshintineAtlasExt3.terrain16(rod ? MarshintineAtlasExt3.T_ROD_TOP : MarshintineAtlasExt3.T_CITADEL), MarshintineAtlasExt3.terrain16(rod ? MarshintineAtlasExt3.T_ROD_SIDE : MarshintineAtlasExt3.T_CITADEL));
            return c;
        }
        if (id >= MarshintineStratosphere.FIRST_ITEM && id <= MarshintineStratosphere.LAST_ITEM) return MarshintineAtlasExt3.icon16(id);   // v0.1.19
        if (id >= MarshintineTools121.FIRST_ITEM && id <= MarshintineTools121.LAST_ITEM) return MarshintineTools121.icon16(id);   // v0.1.21
        if (id >= MarshintineOldKeeps.FIRST_ITEM && id <= MarshintineOldKeeps.LAST_ITEM) return MarshintineOldKeeps.icon16(id);   // v0.1.22
        if (id >= MarshintineHollowBiomes.FIRST_ITEM && id <= MarshintineHollowBiomes.LAST_ITEM) return MarshintineHollowBiomes.icon16(id);   // v0.1.23
        if (id >= MarshintineHollowRuins.FIRST_ITEM && id <= MarshintineHollowRuins.LAST_ITEM) return MarshintineHollowRuins.icon16(id);   // v0.1.24
        if (id >= MarshintineVoidNet.FIRST_ITEM && id <= MarshintineVoidNet.LAST_ITEM) return MarshintineVoidNet.icon16(id);   // v0.1.25
        if (id >= MarshintineAirships.FIRST_ITEM && id <= MarshintineAirships.LAST_ITEM) return MarshintineAirships.icon16(id);
        if (id >= MarshintineHollowDepths.FIRST_ITEM && id <= MarshintineHollowDepths.LAST_ITEM) return MarshintineHollowDepths.icon16(id);   // v0.1.29
        if (id >= MarshintineHollowCathedral.FIRST_ITEM && id <= MarshintineHollowCathedral.LAST_ITEM) return MarshintineHollowCathedral.icon16(id);   // v0.1.36
        if (id >= MarshintineVerticality.FIRST_ITEM && id <= MarshintineVerticality.LAST_ITEM) {   // v0.1.18
            if (id == MarshintineVerticality.OBSIDIAN || id == MarshintineVerticality.HIGHLAND_ASH || id == MarshintineVerticality.WAYSTONE_LIFT) {
                int[] c = new int[256];
                int ti = id == MarshintineVerticality.OBSIDIAN ? MarshintineAtlasExt3.T_OBSIDIAN : id == MarshintineVerticality.HIGHLAND_ASH ? MarshintineAtlasExt3.T_ASH : MarshintineAtlasExt3.T_LIFT_SIDE;
                cube(c, MarshintineAtlasExt3.terrain16(id == MarshintineVerticality.WAYSTONE_LIFT ? MarshintineAtlasExt3.T_LIFT_TOP : ti), MarshintineAtlasExt3.terrain16(ti));
                return c;
            }
            return MarshintineAtlasExt3.icon16(id);
        }
        int[] t = new int[256];
        switch (id) {
            case MarshintineStates114.BASALT -> cube(t, terrain16(T_BASALT_TOP), terrain16(T_BASALT_SIDE));
            case MarshintineStates114.GRANITE -> cube(t, terrain16(T_GRANITE), terrain16(T_GRANITE));
            case MarshintineStates114.CALCITE -> cube(t, terrain16(T_CALCITE), terrain16(T_CALCITE));
            case MarshintineStates114.DARK_SLATE_BRICKS -> cube(t, terrain16(T_DARK_BRICKS), terrain16(T_DARK_BRICKS));
            case MarshintineStates114.BUDDING_ROSE -> cube(t, terrain16(T_BUDDING_ROSE), terrain16(T_BUDDING_ROSE));
            case MarshintineStates114.BUDDING_CORUNDUM -> cube(t, terrain16(T_BUDDING_CORUNDUM), terrain16(T_BUDDING_CORUNDUM));
            case MarshintineStates114.ROSE_CLUSTER -> t = terrain16(T_ROSE_CLUSTER);
            case MarshintineStates114.MARSHDUST_CLUSTER -> t = terrain16(T_MARSH_CLUSTER);
            case MarshintineStates114.GORSE -> t = terrain16(T_GORSE);
            case MarshintineStates114.BLUEBELLS -> t = terrain16(T_BLUEBELLS);
            case MarshintineStates114.THISTLE -> t = terrain16(T_THISTLE);
            case MarshintineStates114.LEAF_LITTER -> {   // a little heap of golden leaves
                int[] l = terrain16(T_LEAF_LITTER);
                for (int y = 6; y < 15; y++) for (int x = 1; x < 15; x++) if (Math.hypot(x - 7.5, (y - 11) * 1.6) < 7) t[y * 16 + x] = l[y * 16 + x] != 0 ? l[y * 16 + x] : 0xFFC88A2A;
            }
            case MarshintineStates114.BIRCH_LOG -> cube(t, terrain16(T_BIRCH_TOP), terrain16(T_BIRCH_BARK));
            case MarshintineStates114.DWARVEN_MATTOCK -> {   // a broad corundum-edged head on a dark handle
                for (int k = 0; k < 11; k++) { px(t, 3 + k, 14 - k, 0xFF4A3424); px(t, 4 + k, 14 - k, 0xFF6A4C30); }
                for (int x = 4; x <= 14; x++) { int y = 3 + Math.abs(x - 10) / 2; px(t, x, y, 0xFF8A8C96); px(t, x, y + 1, 0xFF5E606A); }
                px(t, 4, 5, 0xFFC890F0); px(t, 4, 6, 0xFFA868D8); px(t, 14, 5, 0xFFC890F0); px(t, 14, 6, 0xFFA868D8);
            }
            case MarshintineStates114.DWARVEN_WAR_AXE -> {   // a bearded axe blade with a violet corundum edge
                for (int k = 0; k < 12; k++) { px(t, 3 + k, 15 - k, 0xFF4A3424); px(t, 2 + k, 15 - k, 0xFF2E2016); }
                for (int y = 1; y <= 8; y++) for (int x = 9; x <= 14; x++) if (x - 9 <= (y < 5 ? y + 1 : 9 - y) + 1) px(t, x, y, x == 14 || (x - 9) == (y < 5 ? y + 1 : 9 - y) + 1 ? 0xFFC890F0 : 0xFF9A9CA6);
            }
            case MarshintineStates114.TREASURY_KEY -> {   // a heavy iron key with a rune-cut bow
                for (int y = 2; y <= 7; y++) for (int x = 2; x <= 7; x++) if (Math.hypot(x - 4.5, y - 4.5) < 3 && Math.hypot(x - 4.5, y - 4.5) > 1.3) px(t, x, y, 0xFFB0A070);
                for (int k = 0; k < 8; k++) px(t, 6 + k, 6 + k, 0xFFC8B880);
                px(t, 11, 13, 0xFFC8B880); px(t, 12, 12, 0xFFC8B880); px(t, 13, 11, 0xFFC8B880); px(t, 10, 12, 0xFF8A7A50);
                px(t, 4, 4, 0xFFF2A6C4);
            }
            default -> { return null; }
        }
        return t;
    }

    /** Distinct icons for items that used to repeat another item's picture (texture audit, v0.1.14). */
    static int[] auditIcon(int id) {
        int[] t = new int[256];
        switch (id) {
            case 70 -> {   // Timber Ladder: dark squared rails with pegged rungs (the Wooden Ladder keeps its light round rungs)
                for (int y = 0; y < 16; y++) { px(t, 3, y, 0xFF4E3620); px(t, 4, y, 0xFF5E4228); px(t, 11, y, 0xFF4E3620); px(t, 12, y, 0xFF5E4228); }
                for (int y = 2; y < 16; y += 4) { for (int x = 5; x <= 10; x++) px(t, x, y, 0xFF7A5634); px(t, 4, y, 0xFF2A1C10); px(t, 11, y, 0xFF2A1C10); }
            }
            case 67 -> {   // Timber Fence Variant: pointed pickets joined by two rails
                for (int p = 0; p < 4; p++) { int x = 1 + p * 4; for (int y = 3; y < 16; y++) { px(t, x, y, 0xFF8C6A42); px(t, x + 1, y, 0xFF7A5A36); } px(t, x, 2, 0xFF9C7A50); px(t, x + 1, 2, 0xFF9C7A50); px(t, x, 1, 0xFF9C7A50); }
                for (int x = 0; x < 16; x++) { px(t, x, 6, 0xFF6A4C2C); px(t, x, 12, 0xFF6A4C2C); }
            }
            case 281 -> {   // Miner's Lantern Helm: a dented gold cap with a glowing lantern on the brow
                for (int y = 4; y <= 11; y++) for (int x = 2; x <= 13; x++) if (Math.hypot((x - 7.5) / 6.0, (y - 11) / 7.0) < 1) px(t, x, y, y < 6 ? 0xFFF2D266 : 0xFFD8AE3E);
                for (int x = 1; x <= 14; x++) px(t, x, 12, 0xFF9A7428);
                rect(t, 6, 5, 9, 8, 0xFF4A3A1C); rect(t, 7, 6, 8, 7, 0xFFFFF4B0);
                px(t, 5, 6, 0xFFFFE890); px(t, 10, 6, 0xFFFFE890);
            }
            default -> { return null; }
        }
        return t;
    }
}
