package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.67: the monsters, rebuilt to the standard of the farm animals.
 *
 * <p>Every creature here is an original design. They share one rig: thighs and shins that bend at the knee as they
 * walk, upper arms and forearms that bend at the elbow, a head that turns and tilts to follow the player, a chest that
 * breathes, an attack swing that winds up and strikes, and a flinch when hurt. Each has its own painted tiles (faces
 * on the front of the head, ribs you can see through, banded spider legs and so on), tiles 64..127 of the mob sheet.
 *
 * <ul>
 *   <li><b>Skeleton Swordsman</b>: a skull with ember-lit sockets and a jaw that drops when it strikes, an open
 *       ribcage round a spine, a pelvis, a tartan sash, a fullered broadsword.</li>
 *   <li><b>Drovi</b>: a hunched bog-body, peat-dark and mossy, arms reaching ahead, a gaping mouth, frayed tartan
 *       rags and a matted scalp.</li>
 *   <li><b>Dreek</b>: drowned and teal, with gill slits, pearl eyes, kelp hanging from its shoulders and barnacles.</li>
 *   <li><b>Crag Spider</b>: a chitin head with eight eyes, fangs that open as it bites, a mossy patterned abdomen
 *       that sways, and eight banded two-jointed legs that step in the alternating gait of a real spider.</li>
 *   <li><b>Bog Slime</b>: a clear jelly round a glowing core with a face, squashing as it lands and stretching as it
 *       leaps, wobbling as it sits.</li>
 *   <li><b>Lost, Pale and Gaunt Miners</b>: a bearded miner with a lit helmet lamp and a satchel; a blind chalk-white
 *       one, hunched to listen; and a hulking cracked-stone one grown through with crystals.</li>
 *   <li><b>PaleSkeer</b>: very tall and thin, long arms, a narrow face with violet slits, its head tilting when it
 *       has been seen.</li>
 *   <li><b>Draggs</b>: a moss-grown skeleton archer with a heather sprig, drawing its bow before it shoots.</li>
 * </ul>
 */
public final class MarshintineHostileModels {
    private MarshintineHostileModels() {}

    // ---- tiles 64..127 -------------------------------------------------------------------------------------------
    static final int T_BONE = 64, T_SKULL_FACE = 65, T_SKULL_SIDE = 66, T_JAW = 67, T_RIBS = 68, T_SPINE = 69,
            T_DROVI_FACE = 70, T_DROVI_SKIN = 71, T_DROVI_RAGS = 72, T_DROVI_SCALP = 73, T_DREEK_FACE = 74, T_DREEK_SKIN = 75,
            T_SPIDER_FACE = 76, T_CHITIN = 77, T_ABDOMEN = 78, T_LEG = 79, T_FANG = 80, T_SLIME_FACE = 81, T_MINER_FACE = 82,
            T_BEARD = 83, T_PALE_FACE = 84, T_GAUNT_FACE = 85, T_SKEER_FACE = 86, T_LAMP = 87, T_LEATHER = 88, T_SASH = 89,
            T_BLADE = 90, T_HOOD = 91, T_KNUCKLE = 92, T_MOSS = 93, T_SKEER_SKIN = 94, T_DRAGGS_FACE = 95, T_EMBER = 96,
            T_KELP = 97, T_CANVAS = 98, T_HELMET = 99, T_CHALK = 100, T_GAUNT = 101, T_CRYSTAL = 102, T_SLIME_SKIN = 103,
            T_SLIME_CORE = 104, T_BARNACLE = 105, T_SATCHEL = 106, T_HEATHER = 107, T_BOW = 108, T_HAIR_SPIDER = 109,
            T_DROVI_TORSO = 110, T_MINER_TORSO = 111, T_SKEER_HEAD = 112, T_STRING = 113;

    static int argb(int a, int r, int g, int b) {
        return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }
    static int rgb(int r, int g, int b) { return argb(255, r, g, b); }
    static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
    static double hash(int x, int y, int s) { long h = x * 374761393L + y * 668265263L + s * 2246822519L; h = (h ^ (h >>> 13)) * 1274126177L; return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0; }
    static double vn(double x, double y, int s) {   // smooth value noise for blotches
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y); double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        double a = hash(x0, y0, s), b = hash(x0 + 1, y0, s), c = hash(x0, y0 + 1, s), d = hash(x0 + 1, y0 + 1, s);
        return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
    }

    /** One texel of the monsters' tiles (ARGB). x and y run 0..15, y from the top. */
    static int texel(int t, int x, int y, double n) {
        double cx = x - 7.5, cy = y - 7.5;
        return switch (t) {
            case T_BONE -> { double crack = (x * 5 + y * 3) % 17 == 0 ? 0.6 : 1; int v = (int) ((214 + n * 18 - y * 1.6) * crack); yield rgb(v, v - 6, v - 24); }
            case T_SKULL_FACE -> {
                boolean sock = (Math.hypot(x - 4.5, y - 6.5) < 2.3) || (Math.hypot(x - 10.5, y - 6.5) < 2.3);
                boolean ember = (Math.hypot(x - 4.5, y - 6.8) < 0.9) || (Math.hypot(x - 10.5, y - 6.8) < 0.9);
                boolean nose = y >= 9 && y <= 11 && Math.abs(cx) < (y - 8) * 0.6;
                boolean teeth = y >= 13 && x >= 3 && x <= 12 && (x % 2 == 0);
                int v = (int) (220 + n * 16 - Math.abs(cx) * 2.2);
                yield ember ? rgb(255, 120, 40) : sock ? rgb(26, 18, 16) : nose ? rgb(48, 38, 34) : teeth ? rgb(150, 140, 120) : rgb(v, v - 6, v - 22);
            }
            case T_SKULL_SIDE -> { int v = (int) (206 + n * 16 - Math.abs(cy) * 1.5 - (x < 4 ? 14 : 0)); yield rgb(v, v - 6, v - 24); }
            case T_JAW -> { boolean tooth = y < 4 && x % 2 == 1; int v = (int) (204 + n * 16); yield tooth ? rgb(238, 232, 214) : y < 4 ? rgb(40, 30, 28) : rgb(v, v - 6, v - 24); }
            case T_RIBS -> {   // rib bars with open gaps between (cutout), the edge darker
                boolean rib = (y % 4) < 2; if (!rib) yield argb(0, 0, 0, 0);
                int v = (int) (212 + n * 16 - ((y % 4) == 1 ? 26 : 0)); yield rgb(v, v - 6, v - 24);
            }
            case T_SPINE -> { boolean joint = y % 4 == 0; int v = (int) (joint ? 150 + n * 20 : 200 + n * 16); yield rgb(v, v - 8, v - 26); }
            case T_DROVI_FACE -> {   // sunken, shadowed eyes under a heavy brow; a slack, crooked mouth with broken teeth
                boolean brow = y == 4 && (x >= 2 && x <= 13);
                boolean eye = ((Math.abs(x - 4.5) < 1.7 && y >= 5 && y <= 7) || (Math.abs(x - 10.5) < 1.4 && y >= 6 && y <= 7));
                boolean glint = (x == 5 && y == 6) || (x == 10 && y == 7);
                int mouthTop = 11 + (x > 8 ? 1 : 0);
                boolean mouth = y >= mouthTop && y <= 13 && x >= 4 && x <= 11 && !(y == mouthTop && (x == 6 || x == 9));
                boolean tooth = y == mouthTop && (x == 6 || x == 9);
                if (brow) yield rgb(46, 40, 24);
                if (tooth) yield rgb(170, 160, 120);
                double rot = vn(x * 0.5, y * 0.5, 3);
                int r = (int) (92 + rot * 30 + n * 10), g = (int) (86 + rot * 22 + n * 8), b = (int) (54 + n * 10);
                yield glint ? rgb(170, 210, 120) : eye ? rgb(22, 20, 14) : mouth ? rgb(30, 18, 16) : rgb(r, g, b);
            }
            case T_DROVI_SKIN -> { double rot = vn(x * 0.45, y * 0.45, 5); boolean vein = Math.abs(Math.sin(x * 0.9 + y * 0.35)) < 0.08; int r = (int) (88 + rot * 34 + n * 12), g = (int) (82 + rot * 26 + n * 10), b = (int) (52 + n * 10); yield vein ? rgb(r - 30, g - 20, b - 6) : rgb(r, g, b); }
            case T_DROVI_RAGS -> {   // faded tartan, frayed at the bottom
                if (y >= 13 && hash(x, 1, 7) * 4 < y - 12) yield argb(0, 0, 0, 0);
                boolean lineA = x % 6 == 1 || y % 6 == 1, lineB = x % 6 == 4 || y % 6 == 4;
                int base = (int) (54 + n * 14 + vn(x * 0.3, y * 0.3, 9) * 16);
                yield lineA ? rgb(base + 40, base + 8, base + 30) : lineB ? rgb(base + 10, base + 30, base + 10) : rgb(base + 6, base, base - 6);
            }
            case T_DROVI_SCALP -> { double m = vn(x * 0.6, y * 0.6, 11); yield m > 0.55 ? rgb((int) (60 + n * 20), (int) (100 + n * 30), (int) (44 + n * 10)) : rgb((int) (40 + n * 14), (int) (32 + n * 10), (int) (24 + n * 8)); }
            case T_DREEK_FACE -> {
                boolean eye = (Math.hypot(x - 4.5, y - 6.5) < 1.6) || (Math.hypot(x - 10.5, y - 6.5) < 1.6);
                boolean gill = (x <= 1 || x >= 14) && y >= 9 && y <= 13 && y % 2 == 1;
                boolean mouth = y == 11 && Math.abs(cx) < 3;
                double s = Math.sin(x * 1.1 + y * 0.7);
                yield eye ? rgb(226, 236, 232) : gill ? rgb(30, 60, 64) : mouth ? rgb(24, 44, 46) : rgb((int) (60 + s * 10 + n * 12), (int) (122 + s * 14 + n * 12), (int) (116 + n * 12));
            }
            case T_DREEK_SKIN -> { boolean scale = ((x + (y / 2) * 2) % 4 == 0) && y % 2 == 0; double s = Math.sin(x * 1.1 + y * 0.7); yield scale ? rgb(40, 92, 90) : rgb((int) (56 + s * 10 + n * 14), (int) (116 + s * 14 + n * 14), (int) (110 + n * 12)); }
            case T_SPIDER_FACE -> {
                boolean big = (Math.hypot(x - 5, y - 6) < 1.7) || (Math.hypot(x - 10, y - 6) < 1.7);
                boolean small = (Math.hypot(x - 3, y - 3.5) < 0.9) || (Math.hypot(x - 12, y - 3.5) < 0.9) || (Math.hypot(x - 6.5, y - 3) < 0.8) || (Math.hypot(x - 8.5, y - 3) < 0.8)
                        || (Math.hypot(x - 2.5, y - 8) < 0.8) || (Math.hypot(x - 12.5, y - 8) < 0.8);
                boolean shine = (x == 4 || x == 9) && y == 5;
                int v = (int) (40 + n * 14 + (y > 10 ? -8 : 0));
                yield shine ? rgb(255, 200, 200) : big ? rgb(210, 24, 36) : small ? rgb(160, 20, 30) : rgb(v, v + 2, v + 10);
            }
            case T_CHITIN -> { boolean plate = x % 8 == 0 || y % 8 == 0; double hl = Math.max(0, 1 - Math.hypot(x - 5, y - 4) / 6.0); int v = (int) (46 + n * 12 + hl * 36); yield plate ? rgb(v - 18, v - 16, v - 10) : rgb(v, v + 2, v + 12); }
            case T_ABDOMEN -> {
                boolean chevron = Math.abs(Math.abs(cx) * 0.8 - (y % 6)) < 0.8 && y > 1;
                double moss = vn(x * 0.5, y * 0.5, 13);
                boolean hair = hash(x, y, 21) > 0.93;
                int v = (int) (50 + n * 14);
                yield hair ? rgb(120, 116, 104) : chevron ? rgb(150, 132, 80) : moss > 0.62 ? rgb((int) (62 + n * 16), (int) (104 + n * 22), (int) (52 + n * 10)) : rgb(v, v + 2, v + 10);
            }
            case T_LEG -> { boolean band = (y / 4) % 2 == 0; boolean hair = hash(x, y, 31) > 0.9; int v = (int) ((band ? 42 : 86) + n * 12); yield hair ? rgb(140, 132, 118) : rgb(v, v - 2, v + 6); }
            case T_FANG -> { int v = (int) (232 - y * 4 + n * 10); yield rgb(v, v - 10, v - 30); }
            case T_SLIME_FACE -> {
                boolean eye = (Math.hypot(x - 5, y - 6) < 1.5) || (Math.hypot(x - 10, y - 6) < 1.5);
                boolean mouth = y == 11 && x >= 5 && x <= 10 || (y == 10 && (x == 4 || x == 11));
                yield eye || mouth ? argb(240, 40, 52, 20) : argb(235, (int) (190 + n * 30), (int) (126 + n * 20), (int) (36 + n * 10));
            }
            case T_MINER_FACE -> {
                boolean eye = (x == 4 || x == 5 || x == 10 || x == 11) && (y == 6 || y == 7);
                boolean white = eye && (x == 4 || x == 10);
                boolean brow = (y == 4 || y == 5) && (x >= 3 && x <= 6 || x >= 9 && x <= 12);
                boolean beard = y >= 10 && hash(x, y, 41) > 0.15;
                boolean nose = y >= 7 && y <= 9 && (x == 7 || x == 8);
                yield white ? rgb(236, 232, 226) : eye ? rgb(38, 30, 26) : brow ? rgb(80, 60, 48) : beard ? rgb((int) (96 + n * 30), (int) (76 + n * 20), (int) (60 + n * 16)) : nose ? rgb(186, 136, 112) : rgb((int) (180 + n * 14), (int) (138 + n * 12), (int) (112 + n * 10));
            }
            case T_BEARD -> { boolean strand = (x % 2 == 0); int v = (int) (strand ? 96 + n * 30 : 76 + n * 20); yield y > 12 && hash(x, y, 43) > 0.6 ? argb(0, 0, 0, 0) : rgb(v, (int) (v * 0.8), (int) (v * 0.64)); }
            case T_PALE_FACE -> {
                boolean eye = (Math.hypot(x - 4.5, y - 7) < 1.8) || (Math.hypot(x - 10.5, y - 7) < 1.8);
                boolean scar = Math.abs(x - y * 0.5 - 6) < 0.5 && y > 8;
                int v = (int) (228 + n * 16);
                yield eye ? rgb(214, 232, 240) : scar ? rgb(180, 172, 170) : rgb(v, v, v - 8);
            }
            case T_GAUNT_FACE -> {   // two deep sockets, one lit by a crystal grown into it
                boolean eye = Math.hypot(x - 10.5, y - 6) < 1.5;
                boolean dead = Math.hypot(x - 4.5, y - 6) < 1.5;
                boolean mouth = y == 11 && x >= 5 && x <= 10;
                if (dead || mouth) yield rgb(30, 28, 34);
                boolean crack = Math.abs(Math.sin(x * 0.7 + y * 1.3)) < 0.1 || (x * 7 + y * 3) % 13 == 0;
                int v = (int) (100 + n * 26);
                yield eye ? rgb(255, 150, 200) : crack ? rgb(44, 42, 50) : rgb(v, v - 2, v + 4);
            }
            case T_SKEER_FACE -> {
                boolean slit = Math.abs(y - 7) < 0.6 && (Math.abs(x - 4.5) < 2.2 || Math.abs(x - 10.5) < 2.2);
                double mist = Math.sin(x * 0.9 + y * 0.4) * 0.5 + 0.5;
                int v = (int) (200 + mist * 20 + n * 10);
                yield slit ? rgb(200, 120, 255) : rgb(v - 6, v - 4, v + 8);
            }
            case T_LAMP -> { double d = Math.hypot(cx, cy); yield rgb(255, (int) Math.max(150, 246 - d * 10), (int) Math.max(60, 170 - d * 14)); }
            case T_LEATHER -> { boolean stitch = (x == 1 || x == 14) && y % 3 == 0; int v = (int) (88 + n * 18); yield stitch ? rgb(180, 160, 120) : rgb(v, (int) (v * 0.66), (int) (v * 0.42)); }
            case T_SASH -> { boolean a = x % 5 == 2, b = y % 5 == 2; int base = (int) (120 + n * 20); yield a && b ? rgb(40, 60, 40) : a || b ? rgb(30, (int) (90 + n * 20), 50) : rgb(base, 26, 30); }
            case T_BLADE -> { boolean fuller = x == 7 || x == 8; boolean edge = x <= 1 || x >= 14; int v = (int) (178 + n * 18 + (edge ? 40 : 0) - (fuller ? 34 : 0)); yield rgb(v, v + 4, v + 14); }
            case T_HOOD -> { int v = (int) (36 + n * 14 + vn(x * 0.4, y * 0.4, 51) * 10); yield rgb(v, v - 4, v + 6); }
            case T_KNUCKLE -> { int v = (int) (176 + n * 20); yield rgb(v, v - 8, v - 26); }
            case T_MOSS -> { if (y >= 12 && hash(x, y, 61) > 0.5) yield argb(0, 0, 0, 0); double m = vn(x * 0.7, y * 0.7, 63); yield rgb((int) (50 + m * 30 + n * 16), (int) (96 + m * 40 + n * 24), (int) (40 + n * 14)); }
            case T_SKEER_SKIN -> { boolean vein = Math.abs(Math.sin(x * 0.6 + y * 0.9)) < 0.06; double mist = Math.sin(x * 0.9 + y * 0.4) * 0.5 + 0.5; int v = (int) (196 + mist * 22 + n * 12); yield vein ? rgb(170, 150, 210) : rgb(v - 6, v - 4, v + 6); }
            case T_DRAGGS_FACE -> {
                int c = texel(T_SKULL_FACE, x, y, n);
                double moss = vn(x * 0.6, y * 0.6, 71);
                yield moss > 0.66 && !((Math.hypot(x - 4.5, y - 6.5) < 2.3) || (Math.hypot(x - 10.5, y - 6.5) < 2.3)) ? rgb((int) (60 + n * 16), (int) (108 + n * 24), (int) (48 + n * 10)) : c;
            }
            case T_EMBER -> rgb(255, (int) (150 + n * 60), (int) (60 + n * 30));
            case T_KELP -> { boolean strand = Math.sin(x * 2.2 + y * 0.35) > 0.1; yield strand ? argb(255, (int) (34 + n * 20), (int) (100 + n * 30), (int) (42 + n * 12)) : argb(0, 0, 0, 0); }
            case T_CANVAS -> { double w = Math.sin(x * 3.0) * Math.sin(y * 3.0); boolean patch = x >= 9 && x <= 13 && y >= 3 && y <= 7; yield patch ? rgb((int) (130 + n * 10), (int) (110 + n * 10), (int) (80 + n * 8)) : rgb((int) (110 + w * 10 + n * 14), (int) (88 + w * 8 + n * 10), (int) (60 + n * 8)); }
            case T_HELMET -> { boolean rim = y >= 13; int v = (int) (190 + n * 24 - y * 3); yield rim ? rgb(v - 50, (int) ((v - 50) * 0.78), (int) ((v - 50) * 0.36)) : rgb(v, (int) (v * 0.78), (int) (v * 0.36)); }
            case T_CHALK -> { int v = (int) (226 + n * 20); yield rgb(v, v, v - 8); }
            case T_GAUNT -> { boolean crack = (x * 7 + y * 3) % 11 == 0 || Math.abs(Math.sin(x * 0.7 + y * 1.3)) < 0.06; int v = (int) (96 + n * 26 + vn(x * 0.3, y * 0.3, 81) * 18); yield crack ? rgb(44, 42, 50) : rgb(v, v - 2, v + 4); }
            case T_CRYSTAL -> { double facet = Math.abs(cx) + Math.abs(cy) * 0.5; int v = (int) (240 - facet * 6 + n * 14); yield rgb(v, (int) (v * 0.56), (int) (v * 0.78)); }
            case T_SLIME_SKIN -> { double c = Math.hypot(cx, cy); boolean bubble = hash(x, y, 91) > 0.96; yield bubble ? argb(200, 230, 250, 180) : argb(140, (int) (140 + n * 20 - c * 2), (int) (170 + n * 20), (int) (70 + c * 3)); }
            case T_SLIME_CORE -> argb(230, (int) (190 + n * 30), (int) (126 + n * 20), (int) (36 + n * 10));
            case T_BARNACLE -> { boolean b = hash(x / 2, y / 2, 101) > 0.7; yield b ? rgb((int) (196 + n * 30), (int) (190 + n * 26), (int) (170 + n * 20)) : texel(T_DREEK_SKIN, x, y, n); }
            case T_SATCHEL -> { boolean flap = y < 6; boolean buckle = x >= 7 && x <= 8 && y >= 5 && y <= 7; int v = (int) ((flap ? 104 : 90) + n * 16); yield buckle ? rgb(200, 180, 90) : rgb(v, (int) (v * 0.7), (int) (v * 0.44)); }
            case T_HEATHER -> rgb((int) (150 + n * 50), (int) (70 + n * 30), (int) (170 + n * 50));
            case T_BOW -> { boolean grip = y >= 6 && y <= 9; int v = (int) ((grip ? 70 : 104) + n * 16); yield rgb(v, (int) (v * 0.72), (int) (v * 0.46)); }
            case T_HAIR_SPIDER -> { boolean hair = hash(x, y, 111) > 0.55; int v = (int) (46 + n * 14); yield hair ? rgb(v + 50, v + 46, v + 40) : rgb(v, v + 2, v + 10); }
            case T_DROVI_TORSO -> {   // rags over the chest with skin showing through the tears
                boolean tear = vn(x * 0.5, y * 0.5, 121) > 0.7;
                yield tear ? texel(T_DROVI_SKIN, x, y, n) : texel(T_DROVI_RAGS, x, Math.min(y, 12), n);
            }
            case T_MINER_TORSO -> {   // canvas jacket with braces and a belt
                boolean brace = x == 4 || x == 11, belt = y >= 13;
                yield belt ? texel(T_LEATHER, x, y, n) : brace ? rgb((int) (70 + n * 14), (int) (50 + n * 10), (int) (36 + n * 8)) : texel(T_CANVAS, x, y, n);
            }
            case T_SKEER_HEAD -> texel(T_SKEER_SKIN, x, y, n);
            case T_STRING -> rgb(230, 224, 210);
            case MarshintineDelta.T_HOOD_FACE, MarshintineDelta.T_SHROUD, MarshintineDelta.T_TATTER, MarshintineDelta.T_CLAW -> MarshintineDelta.texel(t, x, y, n);
            case MarshintineVoidRifts.T_CORE, MarshintineVoidRifts.T_EYE, MarshintineVoidRifts.T_SHARD -> MarshintineVoidRifts.texel(t, x, y, n);   // v0.1.79
            case MarshintineGloomrays.T_BACK, MarshintineGloomrays.T_BELLY, MarshintineGloomrays.T_SPOT -> MarshintineGloomrays.texel(t, x, y, n);   // v0.1.83
            case MarshintineLanternMoths.T_BODY, MarshintineLanternMoths.T_WING -> MarshintineLanternMoths.texel(t, x, y, n);   // v0.1.86
            case MarshintineRootmother.T_BARK, MarshintineRootmother.T_PITH -> MarshintineRootmother.texel(t, x, y, n);   // v0.1.88   // v0.1.72
            default -> rgb((int) (90 + n * 20), (int) (40 + n * 10), (int) (90 + n * 20));
        };
    }

    // ---- helpers --------------------------------------------------------------------------------------------------

    static void box(float x0, float y0, float z0, float x1, float y1, float z1, int tile) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, tile); }
    /** A box with a painted front (the face) and its own sides and top. */
    static void face(float x0, float y0, float z0, float x1, float y1, float z1, int front, int side, int top) {
        MarshintinePassiveMobs.boxT(x0, y0, z0, x1, y1, z1, top, side, front, side, side);
    }

    /** The parts of a humanoid and how it carries itself. */
    record Body(float height, float leg, float arm, float shoulders, float hunch, boolean reach, boolean longArms,
                int headFront, int headSide, int headTop, int torso, int torsoFront, int upperArm, int forearm, int hand,
                int thigh, int shin, int foot, boolean skeletal) {}

    /** How far through its strike the creature is: 0 at rest, rising to 1 at the blow and back (from m.swingAnim). */
    static float strike(MarshintineGameApp.MobEntity m) { return (float) Math.sin(Math.min(1f, Math.max(0f, m.swingAnim)) * Math.PI); }

    /**
     * Draws a humanoid on the shared rig and returns the height of its shoulders (for gear on top). The right hand
     * holds whatever is drawn by hand (may be null) at the end of the forearm.
     */
    static float humanoid(MarshintineGameApp.MobEntity m, Body b, Runnable inHand, Runnable onHead) {
        float k = b.height() / 1.85f, t = (float) (System.nanoTime() / 1e9 % 1000.0);
        float walk = m.walkAmount, ph = m.walkPhase;
        float swing = (float) Math.sin(ph) * 34f * walk;
        float legLen = 0.84f * k, thighLen = legLen * 0.5f, shinLen = legLen * 0.5f;
        float torsoLen = 0.66f * k, half = b.shoulders() * k;
        float breathe = 1f + 0.018f * (float) Math.sin(t * 2.1 + m.x);
        float bob = (float) Math.abs(Math.sin(ph)) * 0.04f * walk;
        float flinch = MarshintinePassiveMobs.hurt * 14f;
        float hit = strike(m);
        boolean seated = m.steed != null;   /* v0.1.202 a rider sits astride its steed: the hips sit where the creature stands */
        if (seated) { swing = 0f; bob = 0f; }
        glPushMatrix(); glTranslatef(0, seated ? -legLen : bob, 0);
        // legs: thigh swings at the hip, shin bends back at the knee as the leg trails
        for (int side = -1; side <= 1; side += 2) {
            float a = swing * side, knee = Math.max(0f, -(float) Math.sin(ph + (side < 0 ? 0 : Math.PI))) * 48f * walk + 4f;
            glPushMatrix(); glTranslatef(side * half * 0.48f, legLen, 0f);
            if (seated) { glRotatef(side * 32f, 0, 0, 1); glRotatef(62f, 1, 0, 0); knee = 78f; }   /* astride: thighs forward and apart, shins down the flanks */
            else glRotatef(a, 1, 0, 0);
            box(-b.leg() / 2, -thighLen, -b.leg() / 2, b.leg() / 2, 0f, b.leg() / 2, b.thigh());
            glTranslatef(0, -thighLen, 0); glRotatef(-knee, 1, 0, 0);   /* v0.1.202 fix: the knee bends the shin back, not forward */
            box(-b.leg() / 2 * 0.92f, -shinLen, -b.leg() / 2 * 0.92f, b.leg() / 2 * 0.92f, 0f, b.leg() / 2 * 0.92f, b.shin());
            box(-b.leg() / 2 * 1.05f, -shinLen, -b.leg() / 2 - 0.07f, b.leg() / 2 * 1.05f, -shinLen + 0.07f, b.leg() / 2 * 1.02f, b.foot());   // foot
            glPopMatrix();
        }
        // pelvis and body, leaning forward by the hunch (and back when hurt)
        glTranslatef(0, legLen, 0);
        glRotatef(-b.hunch() + flinch, 1, 0, 0);   /* v0.1.202 fix: a hunch leans forward (it leaned back), a flinch leans back */
        if (b.skeletal()) {
            box(-half * 0.7f, -0.02f, -0.07f, half * 0.7f, 0.12f, 0.07f, T_BONE);                        // pelvis
            box(-0.045f, 0.08f, -0.04f, 0.045f, torsoLen, 0.04f, T_SPINE);                              // spine
            glPushMatrix(); glScalef(1f, breathe, 1f);
            face(-half, torsoLen * 0.38f, -0.13f, half, torsoLen * 0.98f, 0.11f, T_RIBS, T_RIBS, T_BONE);   // ribcage you can see through
            glPopMatrix();
        } else {
            glPushMatrix(); glScalef(1f, breathe, 1f);
            face(-half, 0f, -0.13f * k, half, torsoLen, 0.13f * k, b.torsoFront(), b.torso(), b.torso());
            glPopMatrix();
        }
        // arms: upper arm from the shoulder, forearm bent at the elbow; reaching creatures hold them out ahead
        float armLen = (b.longArms() ? 1.0f : 0.7f) * k, upper = armLen * 0.52f, lower = armLen * 0.48f;
        for (int side = -1; side <= 1; side += 2) {
            glPushMatrix(); glTranslatef(side * (half + b.arm() / 2), torsoLen - 0.06f, 0f);
            float reach = b.reach() ? 78f + (float) Math.sin(t * 1.7 + side) * 6f : 0f;   /* v0.1.202 fix: reaching arms point ahead (they pointed backwards) */
            float raise = side == 1 ? -hit * 150f : -hit * 40f;
            glRotatef(reach + (b.reach() ? swing * 0.3f : -swing * side) + raise, 1, 0, 0);
            glRotatef(side * (4f + (b.reach() ? 6f : 0f)), 0, 0, 1);
            box(-b.arm() / 2, -upper, -b.arm() / 2, b.arm() / 2, 0f, b.arm() / 2, b.upperArm());
            glTranslatef(0, -upper, 0);
            float elbow = b.reach() ? -12f : -(12f + Math.max(0f, (float) Math.sin(ph + (side > 0 ? 0 : Math.PI))) * 26f * walk) - (side == 1 ? hit * 30f : 0f);
            glRotatef(elbow, 1, 0, 0);
            box(-b.arm() / 2 * 0.9f, -lower, -b.arm() / 2 * 0.9f, b.arm() / 2 * 0.9f, 0f, b.arm() / 2 * 0.9f, b.forearm());
            box(-b.arm() / 2 * 1.05f, -lower - 0.08f, -b.arm() / 2 * 1.05f, b.arm() / 2 * 1.05f, -lower, b.arm() / 2 * 1.05f, b.hand());
            if (side == 1 && inHand != null) { glTranslatef(0, -lower - 0.04f, 0); inHand.run(); }
            glPopMatrix();
        }
        // head: turns and tilts to look at the player
        float hs = 0.25f * Math.min(1.1f, Math.max(0.82f, k * 0.85f));
        glTranslatef(0, torsoLen, 0);
        glRotatef(-MarshintinePassiveMobs.clampAngle(m.headYaw, 70f), 0, 1, 0);
        glRotatef(MarshintinePassiveMobs.clampAngle(m.headPitch, 40f) + b.hunch() * 0.6f, 1, 0, 0);   /* (lifts the face back up from the hunch) */
        if (b.skeletal()) box(-0.05f, 0f, -0.05f, 0.05f, 0.08f, 0.05f, T_SPINE);   // neck
        face(-hs, 0.06f, -hs, hs, 0.06f + hs * 2, hs, b.headFront(), b.headSide(), b.headTop());
        if (onHead != null) { glPushMatrix(); glTranslatef(0, 0.06f, 0); onHead.run(); glPopMatrix(); }
        glPopMatrix();
        return legLen + torsoLen;
    }

    // ---- the creatures --------------------------------------------------------------------------------------------

    static final Body SKELETON = new Body(1.9f, 0.1f, 0.09f, 0.2f, 4f, false, false, T_SKULL_FACE, T_SKULL_SIDE, T_SKULL_SIDE, T_RIBS, T_RIBS,
            T_BONE, T_BONE, T_KNUCKLE, T_BONE, T_BONE, T_KNUCKLE, true);
    static final Body DRAGGS = new Body(1.9f, 0.1f, 0.09f, 0.2f, 6f, false, false, T_DRAGGS_FACE, T_SKULL_SIDE, T_MOSS, T_RIBS, T_RIBS,
            T_BONE, T_BONE, T_KNUCKLE, T_BONE, T_BONE, T_KNUCKLE, true);
    static final Body DROVI = new Body(1.85f, 0.2f, 0.18f, 0.25f, 16f, true, false, T_DROVI_FACE, T_DROVI_SKIN, T_DROVI_SCALP, T_DROVI_TORSO, T_DROVI_TORSO,
            T_DROVI_RAGS, T_DROVI_SKIN, T_DROVI_SKIN, T_DROVI_RAGS, T_DROVI_SKIN, T_DROVI_SKIN, false);
    static final Body DREEK = new Body(1.85f, 0.2f, 0.18f, 0.25f, 10f, true, false, T_DREEK_FACE, T_DREEK_SKIN, T_DREEK_SKIN, T_BARNACLE, T_DREEK_SKIN,
            T_DREEK_SKIN, T_DREEK_SKIN, T_DREEK_SKIN, T_DREEK_SKIN, T_BARNACLE, T_DREEK_SKIN, false);
    static final Body LOST_MINER = new Body(1.8f, 0.21f, 0.19f, 0.25f, 5f, false, false, T_MINER_FACE, T_DROVI_SCALP, T_DROVI_SCALP, T_MINER_TORSO, T_MINER_TORSO,
            T_CANVAS, T_CANVAS, T_LEATHER, T_CANVAS, T_CANVAS, T_LEATHER, false);
    static final Body PALE_MINER = new Body(1.8f, 0.19f, 0.17f, 0.23f, 22f, false, false, T_PALE_FACE, T_CHALK, T_CHALK, T_MINER_TORSO, T_MINER_TORSO,
            T_CHALK, T_CHALK, T_CHALK, T_CANVAS, T_CANVAS, T_LEATHER, false);
    static final Body GAUNT_MINER = new Body(2.05f, 0.27f, 0.25f, 0.3f, 12f, false, false, T_GAUNT_FACE, T_GAUNT, T_GAUNT, T_GAUNT, T_GAUNT,
            T_GAUNT, T_GAUNT, T_GAUNT, T_GAUNT, T_GAUNT, T_GAUNT, false);
    static final Body PALESKEER = new Body(2.9f, 0.13f, 0.12f, 0.19f, 3f, false, true, T_SKEER_FACE, T_SKEER_SKIN, T_SKEER_SKIN, T_SKEER_SKIN, T_SKEER_SKIN,
            T_SKEER_SKIN, T_SKEER_SKIN, T_SKEER_SKIN, T_SKEER_SKIN, T_SKEER_SKIN, T_SKEER_SKIN, false);

    /** True for the creatures drawn here (the rest keep their earlier models). */
    public static boolean handles(int kind) {
        return switch (kind) {
            case MarshintineHostiles.SKELETON, MarshintineHostiles.DRAGGS, MarshintineHostiles.DROVI, MarshintineHostiles.DREEK, MarshintineHostiles.CRAG_SPIDER,
                    MarshintineHostiles.BOG_SLIME, MarshintineHostiles.LOST_MINER, MarshintineHostiles.PALE_MINER, MarshintineHostiles.GAUNT_MINER,
                    MarshintineHostiles.PALESKEER, MarshintineDelta.FOG_WRAITH, MarshintineVoidRifts.RIFTLING, MarshintineVoidRifts.WARDEN, MarshintineGloomrays.GLOOMRAY, MarshintineLanternMoths.MOTH, MarshintineRootmother.MOTHER, MarshintineSkyCreatures.RAM, MarshintineSkyCreatures.RAY, MarshintineSkyCreatures.SHARDLING, MarshintineBattleTowers.GOLEM, MarshintineBees.BEE -> true;   /* v0.1.150 the bee */
            default -> false;
        };
    }

    public static void draw(MarshintineGameApp.MobEntity m) {
        float hit = strike(m);
        switch (m.kind) {
            case MarshintineHostiles.SKELETON -> humanoid(m, SKELETON, () -> sword(hit), () -> {
                float hs = 0.25f;
                // the jaw drops as it strikes
                glPushMatrix(); glTranslatef(0, 0.02f, -hs + 0.02f); glRotatef(hit * 25f, 1, 0, 0);
                face(-hs * 0.8f, -0.06f, -0.02f, hs * 0.8f, 0.04f, hs * 1.2f, T_JAW, T_BONE, T_BONE);
                glPopMatrix();
                box(-0.27f, 0.32f, -0.2f, -0.24f, 0.42f, 0.2f, T_SASH);   // a scrap of tartan tied round the brow
            });
            case MarshintineHostiles.DRAGGS -> {
                humanoid(m, DRAGGS, () -> bow(m), () -> {
                    box(-0.08f, 0.5f, -0.05f, 0.02f, 0.66f, 0.05f, T_HEATHER);   // a sprig of heather in the skull
                    box(-0.27f, 0.3f, -0.27f, 0.27f, 0.36f, 0.27f, T_MOSS);
                });
                box(-0.22f, 1.25f, -0.14f, 0.22f, 1.55f, 0.14f, T_MOSS);   // moss grown over the shoulders
            }
            case MarshintineHostiles.DROVI -> {
                humanoid(m, DROVI, null, () -> {
                    box(-0.26f, 0.42f, -0.26f, 0.26f, 0.5f, 0.26f, T_DROVI_SCALP);   // matted hair
                    box(-0.2f, 0.5f, -0.1f, 0.1f, 0.54f, 0.2f, T_MOSS);
                });
                box(-0.3f, 0.62f, -0.16f, 0.3f, 0.86f, 0.16f, T_DROVI_RAGS);   // the kilt, frayed
            }
            case MarshintineHostiles.DREEK -> {
                humanoid(m, DREEK, m.collar == 1 ? () -> harpoon() : null, null);
                for (int s = -1; s <= 1; s += 2) {   // kelp hanging from the shoulders, swaying
                    float sw = (float) Math.sin(m.walkPhase * 0.6 + s) * 8f;
                    glPushMatrix(); glTranslatef(s * 0.26f, 1.48f, 0.05f); glRotatef(sw, 1, 0, 0);
                    face(-0.06f, -0.6f, -0.01f, 0.06f, 0f, 0.01f, T_KELP, T_KELP, T_KELP);
                    glPopMatrix();
                }
            }
            case MarshintineHostiles.LOST_MINER -> {
                humanoid(m, LOST_MINER, () -> pickaxe(), () -> {
                    box(-0.28f, 0.44f, -0.28f, 0.28f, 0.58f, 0.28f, T_HELMET);
                    glPushMatrix();
                    glDisable(GL_LIGHTING);
                    float l = MarshintinePassiveMobs.light; MarshintinePassiveMobs.light = 1f;   // the lamp is lit
                    box(-0.08f, 0.46f, -0.33f, 0.08f, 0.58f, -0.28f, T_LAMP);
                    MarshintinePassiveMobs.light = l;
                    glPopMatrix();
                    face(-0.2f, -0.12f, -0.27f, 0.2f, 0.1f, -0.2f, T_BEARD, T_BEARD, T_BEARD);   // beard
                });
                box(0.2f, 0.82f, -0.12f, 0.36f, 1.0f, 0.1f, T_SATCHEL);
            }
            case MarshintineHostiles.PALE_MINER -> humanoid(m, PALE_MINER, () -> pickaxe(), () -> box(-0.27f, 0.44f, -0.27f, 0.27f, 0.54f, 0.27f, T_HELMET));
            case MarshintineHostiles.GAUNT_MINER -> {
                glPushMatrix(); glScalef(1.15f, 1.15f, 1.15f);
                humanoid(m, GAUNT_MINER, () -> mattock(hit), () -> {
                    // crystals grown out through the back of the skull, leaning outwards
                    glPushMatrix(); glTranslatef(-0.16f, 0.42f, 0.14f); glRotatef(28f, 0, 0, 1); glRotatef(-22f, 1, 0, 0);
                    box(-0.05f, 0f, -0.05f, 0.05f, 0.26f, 0.05f, T_CRYSTAL); glPopMatrix();
                    glPushMatrix(); glTranslatef(0.12f, 0.38f, 0.18f); glRotatef(-35f, 0, 0, 1); glRotatef(-30f, 1, 0, 0);
                    box(-0.04f, 0f, -0.04f, 0.04f, 0.18f, 0.04f, T_CRYSTAL); glPopMatrix();
                });
                box(-0.34f, 1.28f, 0.04f, -0.12f, 1.58f, 0.26f, T_CRYSTAL);
                box(0.14f, 1.1f, 0.06f, 0.34f, 1.42f, 0.24f, T_CRYSTAL);
                glPopMatrix();
            }
            case MarshintineHostiles.PALESKEER -> {
                if (m.anger > 0) m.headPitch = MarshintinePassiveMobs.clampAngle(m.headPitch, 40f);
                glPushMatrix();
                if (m.anger > 0) glRotatef((float) Math.sin(System.nanoTime() / 1e8) * 2f, 0, 0, 1);   // a tremor when it has been seen
                humanoid(m, PALESKEER, null, null);
                glPopMatrix();
            }
            case MarshintineHostiles.CRAG_SPIDER -> spider(m);
            case MarshintineDelta.FOG_WRAITH -> MarshintineDelta.draw(m);   // v0.1.72
            case MarshintineVoidRifts.RIFTLING -> MarshintineVoidRifts.draw(m);   // v0.1.79
            case MarshintineVoidRifts.WARDEN -> MarshintineVoidRifts.drawWarden(m);   // v0.1.81
            case MarshintineGloomrays.GLOOMRAY -> MarshintineGloomrays.draw(m);   // v0.1.83
            case MarshintineLanternMoths.MOTH -> MarshintineLanternMoths.draw(m);   // v0.1.86
            case MarshintineBees.BEE -> MarshintineBees.draw(m);   /* v0.1.150 */
            case MarshintineRootmother.MOTHER -> MarshintineRootmother.draw(m);   // v0.1.88
            case MarshintineSkyCreatures.RAM, MarshintineSkyCreatures.RAY, MarshintineSkyCreatures.SHARDLING, MarshintineBattleTowers.GOLEM -> MarshintineSkyCreatures.draw(m);   /* v0.1.99 */
            case MarshintineHostiles.BOG_SLIME -> slime(m);
            default -> { }
        }
    }

    static void sword(float hit) {
        glPushMatrix(); glRotatef(-80f, 1, 0, 0);
        box(-0.025f, -0.02f, -0.14f, 0.025f, 0.03f, 0.04f, T_LEATHER);   // grip
        box(-0.1f, -0.03f, -0.18f, 0.1f, 0.04f, -0.14f, T_KNUCKLE);       // guard
        box(-0.035f, -0.015f, -0.9f, 0.035f, 0.02f, -0.18f, T_BLADE);     // blade
        glPopMatrix();
    }
    static void pickaxe() {
        glPushMatrix(); glRotatef(-80f, 1, 0, 0);
        box(-0.025f, -0.02f, -0.6f, 0.025f, 0.03f, 0.06f, T_LEATHER);
        box(-0.035f, -0.12f, -0.66f, 0.035f, 0.16f, -0.58f, T_GAUNT);
        glPopMatrix();
    }
    static void mattock(float hit) {
        glPushMatrix(); glRotatef(-80f, 1, 0, 0);
        box(-0.03f, -0.03f, -0.8f, 0.03f, 0.03f, 0.06f, T_LEATHER);
        box(-0.09f, -0.12f, -0.9f, 0.09f, 0.22f, -0.72f, T_CRYSTAL);
        glPopMatrix();
    }
    static void harpoon() {
        glPushMatrix(); glRotatef(-80f, 1, 0, 0);
        box(-0.02f, -0.02f, -0.95f, 0.02f, 0.02f, 0.35f, T_LEATHER);
        box(-0.045f, -0.045f, -1.1f, 0.045f, 0.045f, -0.95f, T_BLADE);
        glPopMatrix();
    }
    static void bow(MarshintineGameApp.MobEntity m) {
        float draw = m.attackCooldown > 1.4f ? 0f : 1f - m.attackCooldown / 1.4f;   // drawn back as the next shot nears
        glPushMatrix(); glRotatef(-70f, 1, 0, 0);
        box(-0.02f, -0.45f, -0.06f, 0.02f, 0.45f, -0.02f, T_BOW);
        box(-0.006f, -0.42f, -0.02f + draw * 0.18f, 0.006f, 0.42f, -0.01f + draw * 0.18f, T_STRING);
        glPopMatrix();
    }

    /** Eight two-jointed legs stepping in the alternating gait of a spider, fangs that open as it bites. */
    static void spider(MarshintineGameApp.MobEntity m) {
        float ph = m.walkPhase * 1.7f, walk = m.walkAmount, t = (float) (System.nanoTime() / 1e9 % 1000.0);
        float bob = (float) Math.abs(Math.sin(ph * 2)) * 0.03f * walk + (float) Math.sin(t * 3) * 0.006f;
        float hit = strike(m);
        glPushMatrix(); glTranslatef(0, bob, 0);
        // abdomen, swaying a little behind the body
        glPushMatrix(); glTranslatef(0, 0.44f, 0.04f); glRotatef((float) Math.sin(ph) * 5f * walk, 0, 1, 0); glRotatef(14f, 1, 0, 0);   // slopes down behind
        MarshintinePassiveMobs.boxT(-0.3f, -0.2f, 0f, 0.3f, 0.22f, 0.7f, T_ABDOMEN, T_CHITIN, T_HAIR_SPIDER, T_ABDOMEN, T_HAIR_SPIDER);
        glPopMatrix();
        box(-0.22f, 0.32f, -0.4f, 0.22f, 0.62f, 0.06f, T_CHITIN);                                       // body
        glPushMatrix(); glTranslatef(0, 0.48f, -0.4f);
        glRotatef(-MarshintinePassiveMobs.clampAngle(m.headYaw, 30f), 0, 1, 0); glRotatef(MarshintinePassiveMobs.clampAngle(m.headPitch, 25f), 1, 0, 0);
        face(-0.17f, -0.14f, -0.3f, 0.17f, 0.12f, 0f, T_SPIDER_FACE, T_CHITIN, T_CHITIN);              // head with its eight eyes
        for (int s = -1; s <= 1; s += 2) {   // fangs, opening as it bites
            glPushMatrix(); glTranslatef(s * 0.07f, -0.1f, -0.29f); glRotatef(s * (8f + hit * 30f), 0, 1, 0);
            box(-0.025f, -0.14f, -0.05f, 0.025f, 0.02f, 0.0f, T_FANG);
            glPopMatrix();
            glPushMatrix(); glTranslatef(s * 0.15f, -0.08f, -0.26f); glRotatef(-30f + (float) Math.sin(t * 4 + s) * 8f, 1, 0, 0);   // palps
            box(-0.02f, -0.02f, -0.16f, 0.02f, 0.02f, 0f, T_LEG);
            glPopMatrix();
        }
        glPopMatrix();
        // legs: femur up and out, tibia down to the ground; legs 0 and 2 on one side step with 1 and 3 on the other
        for (int i = 0; i < 4; i++) for (int side = -1; side <= 1; side += 2) {
            boolean groupA = ((i % 2 == 0) == (side < 0));
            float cyc = (float) Math.sin(ph + (groupA ? 0 : Math.PI));
            float lift = Math.max(0f, cyc) * 18f * walk, stride = (float) Math.cos(ph + (groupA ? 0 : Math.PI)) * 14f * walk;
            glPushMatrix(); glTranslatef(side * 0.2f, 0.5f, -0.3f + i * 0.12f);
            glRotatef(side * (48f - i * 32f) + stride * side, 0, 1, 0);   // fanned from front to back
            glRotatef(side * (30f + lift), 0, 0, 1);                        // femur raised up and out
            float femur = 0.42f + (i == 0 || i == 3 ? 0.06f : 0f);
            box(side > 0 ? 0f : -femur, -0.035f, -0.035f, side > 0 ? femur : 0f, 0.035f, 0.035f, T_LEG);
            glTranslatef(side * femur, 0, 0);
            glRotatef(-side * (100f + lift * 0.5f), 0, 0, 1);               // tibia bent down to the ground
            box(side > 0 ? 0f : -0.56f, -0.028f, -0.028f, side > 0 ? 0.56f : 0f, 0.028f, 0.028f, T_LEG);
            glPopMatrix();
        }
        glPopMatrix();
    }

    /** A clear jelly round a glowing core with a face: squashes on landing, stretches as it leaps, wobbles at rest. */
    static void slime(MarshintineGameApp.MobEntity m) {
        float s = MarshintineHostiles.slimeScale(m.collar), t = (float) (System.nanoTime() / 1e9 % 1000.0);
        float stretch = m.onGround ? 1f - 0.12f * (float) Math.max(0, Math.sin(t * 9)) * 0.3f : 1f + (float) Math.min(0.25, Math.abs(m.vy) * 0.04);
        float wob = 1f + 0.03f * (float) Math.sin(t * 6 + m.x);
        glPushMatrix(); glScalef(s * wob / (float) Math.sqrt(stretch), s * stretch, s * wob / (float) Math.sqrt(stretch));
        glPushMatrix(); glTranslatef(0, 0.36f, 0);
        glRotatef(-MarshintinePassiveMobs.clampAngle(m.headYaw, 40f), 0, 1, 0);
        float l = MarshintinePassiveMobs.light; MarshintinePassiveMobs.light = Math.max(l, 0.85f);   // the core glows
        face(-0.2f, -0.18f, -0.2f, 0.2f, 0.18f, 0.2f, T_SLIME_FACE, T_SLIME_CORE, T_SLIME_CORE);
        MarshintinePassiveMobs.light = l;
        glPopMatrix();
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        box(-0.5f, 0f, -0.5f, 0.5f, 1f, 0.5f, T_SLIME_SKIN);
        glDepthMask(true); glDisable(GL_BLEND);
        glPopMatrix();
    }
}
