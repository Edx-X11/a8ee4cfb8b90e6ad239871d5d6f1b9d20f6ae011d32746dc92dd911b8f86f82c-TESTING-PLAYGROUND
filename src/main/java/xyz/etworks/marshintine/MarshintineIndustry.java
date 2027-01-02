package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.222 Highland Industry I: Wheels and Shafts. Turning power from water and wind, carried on timber axles,
 * driving the first machines.
 * <ul>
 *   <li><b>Waterwheel:</b> set it with water beside or under it. Still water turns it gently (4 power); flowing water
 *       twice as hard (8).</li>
 *   <li><b>Sail Windmill:</b> four canvas sails that need open air around them. The higher it stands the more wind it
 *       catches (2 to 16 power), more again in rain and most in a storm.</li>
 *   <li><b>Timber Axle:</b> carries turning power in a straight line, along the way it was set. A <b>Gear Housing</b>
 *       joins axles on any of its six sides, to turn corners and branch.</li>
 *   <li><b>Millstone:</b> grinds Cobblestone into Highland Gravel, Gravel into Gravisand, Sandstone into four Gravisand
 *       and a Bone into four Bone Meal (load 4).</li>
 *   <li><b>Saw Bench:</b> cuts any log into six of its planks (four by hand) and planks into four sticks (load 4).</li>
 * </ul>
 * Everything joined by axles shares its power: when the machines need more than the wheels give, everything turns
 * slower. A chest on top of a machine feeds it; a chest under it takes what it makes; otherwise use the machine to load
 * it or take its work out. Machines remember what they hold (data/industry.txt) and spill it when broken.
 *
 * <p><b>Alpha v0.1.223 Highland Industry II:</b> the <b>Hand Crank</b> (use it to wind it: 6 power for four seconds, a
 * little tiring), the <b>Trip Hammer</b> (crushes Deep Cobalt Ore and Rose Crystal into two grit each, and grit smelts
 * in the kiln: two ingots from one ore) and the <b>Croft Harvester</b> (works the crops in a 9 x 9 patch round it:
 * cuts what's ripe, replants from the harvest, and puts the crop in a chest beside it or on the ground). The kiln now
 * smelts Deep Cobalt Ore and Rose Crystal itself.</p>
 *
 * <p><b>Alpha v0.1.224 Highland Industry III: the Bore Rig.</b> A timber derrick that drives a bore straight down
 * under itself. On each layer it takes the ores in the 5 x 5 square round the shaft (packing each hole with cobblestone),
 * then bores on down through the rock, sending everything it digs to a chest beside it. It stops at water, lava,
 * unbreakable rock, a protected drive or anything built, and after 96 blocks; it waits (needing no power) while its chest
 * is full. Its depth and finds are kept in data/bore.txt.</p>
 *
 * <p><b>Alpha v0.1.225 Belts and Chutes.</b> A <b>Conveyor Belt</b> turns with the network it joins (along its sides,
 * from an axle or housing at either end or side) and carries what lies on it the way it was set, a block a second at
 * full speed; at its end it hands things into a chest, a machine that works them, a chute or the next belt, or tips them
 * off. A <b>Timber Chute</b> needs no power: it takes what lands on it, what a belt brings it and what's in a chest or
 * machine above it, and passes it down into whatever is below (a chest, a machine, a belt or another chute), one thing at
 * a time.</p>
 *
 * <p><b>Alpha v0.1.226 the Winnowing Fan.</b> A fan on the network (it needs 2) blows along the way it faces, six blocks
 * or until something solid: it drives loose things before it, and what it blows through changes them. Past water it
 * <b>washes</b> them (gravel to flint, now and then bog iron; grit with a chance of a little more; dyed wool back to
 * plain); past fire, lava, magma or a lit kiln it <b>bakes</b> them as the kiln would. At the end of its draught it
 * blows them into a chest, a machine or a chute.</p>
 *
 * <p><b>Alpha v0.1.227 the Delving Frame and the Spoil Vault.</b> The Delving Frame works the whole chunk it stands in,
 * layer by layer from the one under it, down to bedrock: its gantry runs over the chunk and its drill head digs one
 * block at a time (open ground costs nothing), sending everything to a Spoil Vault beside it. Water and lava it seals
 * with cobblestone; chests, built blocks, protected drives and bedrock it leaves. It runs hot: each dig warms it, and past
 * seven tenths there's a growing chance it overheats and stops for a minute to cool (it always does at full heat). Water
 * beside it cools it twice as fast. The Spoil Vault keeps a count of each thing put in it, with no practical limit;
 * belts and chutes fill it, a chute under it draws from it, and it can throw away cobblestone, dirt and gravel.</p>
 *
 * <p><b>Alpha v0.1.228 the Stone Grinder, Pebble Paving and the Void link.</b> The <b>Stone Grinder</b> (load 4) rolls
 * stone into four <b>Pebbles</b>, cobblestone into three and gravel into two; four pebbles lay two blocks of
 * <b>Pebble Paving</b>. Belts and chutes that end in a part of the <b>Void Storage Network</b> put what they carry into
 * it, and a Spoil Vault touching a part of a powered network sends its hoard into the network's drives, 64 a second.</p>
 *
 * <p><b>Alpha v0.1.229 the Power Update.</b> All on the same turning power: the <b>Biofuel Generator</b> burns plant
 * matter and wood for a steady 8; the <b>Composter</b> turns four plant things into a bone meal; the <b>Solar Panel</b>
 * gives up to 3 under open sky by day (less in rain, none at night); the <b>Flywheel Battery</b> takes in spare power
 * and gives up to 8 back when the network needs more than it has; the <b>Wind Turbine</b> is the windmill's big
 * brother, 6 to 32 power by height with a seven-block disc of open air.</p>
 *
 * <p><b>Alpha v0.1.230 Highland Industry IV: the Bellows.</b> A pair of leather bellows on the network (load 3) set
 * beside a Rose Kiln blows its fire hotter: the kiln works up to twice as fast with one, three times with two or more
 * (its fuel burns as fast, so each piece costs the same).</p>
 *
 * <p><b>Alpha v0.1.231 the Screw Press.</b> A timber press with a great iron screw (load 4, four seconds a piece):
 * raw hide into leather, honeycomb into two beeswax, loch sugar reeds into three sheets of paper, rowan berries into two
 * berry dye.</p>
 *
 * <p><b>Alpha v0.1.232 the Mixing Vat.</b> A hooped timber vat with a stirring paddle (load 3): give it Heather Wool
 * or white harling and a dye, and it colours them two seconds a piece, as the crafting grid would, but each dye goes
 * four times as far. Its dye is held apart from what it colours; both come by hand, from a chest above, or by belt or
 * chute, and the liquid shows the dye's colour.</p>
 *
 * <p><b>Alpha v0.1.233 Highland Industry V: the Lift Winch.</b> A timber winch with a rope drum (load 4) that works
 * the open shaft under it, up to 48 blocks: stand in its shaft and it holds you; Jump and it winds you up, Sneak and it
 * lets you down. Its rope and hook hang down to whoever is on it, and while you're on it you don't fall.</p>
 *
 * <p><b>Alpha v0.1.234 the Turntable.</b> A stone base with a turning timber top (load 2). It turns a belt, fan or
 * bellows set on it a quarter turn every three seconds at full speed (a belt on a turntable sends things each way in
 * turn: a splitter), and slowly turns whoever stands on it.</p>
 *
 * <p><b>Alpha v0.1.235 Platform Stops.</b> Two stops facing each other on one level, or one straight above the other,
 * with open space between (up to 32 blocks): powered, a timber deck shuttles between them, waits at each end and carries
 * whoever stands on it. One above the other they make a lift.</p>
 *
 * <p><b>Alpha v0.1.236 the Sorting Gate.</b> A belt with a timber arch over it. Use it holding something and it sorts
 * that out: those things turn off to its right, everything else carries straight on. It turns with the belts.</p>
 *
 * <p><b>Alpha v0.1.237 the Millwright's Bench.</b> Crafts by itself. Lay a recipe out in the top-left three by three of the
 * chest on top, as on a crafting table (or just put in enough for one), then use the bench holding one of what you want:
 * it reads the layout (or works the recipe out with the recipe guide's search) and keeps it. Driven by an axle (load 3), it makes one batch every four seconds at full speed into the chest (or the
 * belt or chute) below.</p>
 *
 * <p><b>Alpha v0.1.238 the Chest Gauge.</b> Set against a chest (or a machine): its needle shows how full it is, and it
 * gives Marshdust wire beside it a signal of 1 to 15 by how full (none when it's empty).</p>
 *
 * <p><b>Alpha v0.1.239 the Shaft Clutch.</b> An axle that lets go while Marshdust powers it: the shaft beyond stops,
 * and starts again when the signal goes. With a Chest Gauge, a machine can stop itself when its chest is full.</p>
 *
 * <p><b>Alpha v0.1.240 the Rock Breaker.</b> Breaks the block in front of it, the harder the slower, and puts what it
 * drops into a chest beside it. It leaves chests, machines, water, lava and unbreakable rock alone. Beside a spring
 * of cobble (water meeting lava) it makes an endless stone line.</p>
 *
 * <p><b>Alpha v0.1.241 the Block Setter.</b> Takes solid blocks out of a chest beside it and sets them in front of it,
 * one at a time, whenever that space is empty. With a Rock Breaker it makes a line that sets and breaks; alone it
 * builds walls, fills gaps and plugs shafts.</p>
 *
 * <p><b>Alpha v0.1.242 the Gleaner.</b> A turning rope net on a frame: it gathers loose things lying within three
 * blocks into a chest beside it, leaving what's riding on belts, and named or enchanted things, alone.</p>
 *
 * <p><b>Alpha v0.1.243 the Bucket Elevator.</b> Stack them into a column: what a belt, chute or machine puts into the
 * bottom is lifted to the top and passed into whatever the top one faces (or tipped out into open air there). The
 * column turns like an axle, up and down, and draws a belt's share of power for each block.</p>
 *
 * <p><b>Alpha v0.1.244 the Belt Crossing.</b> Where two belt lines cross: things carry on the way they came in, so the
 * lines pass through each other. Something set straight onto it goes the way it faces.</p>
 *
 * <p><b>Alpha v0.1.245 the Belt Trip.</b> A piece of belt with a little timber flap: while something rides over it,
 * Marshdust wire beside it gets a full signal (through the gauges' signal map).</p>
 *
 * <p><b>Alpha v0.1.246 co-op.</b> What each Sorting Gate sorts out ("sort") and each Millwright's Bench's recipe
 * ("bench") are shared with co-op players like chests are: sent when they change, and all of them when someone joins.</p>
 *
 * <p><b>Alpha v0.1.251 the Belt Gate.</b> A piece of belt with an iron bar across it: while Marshdust powers it, the bar
 * is down and what rides onto it waits there; with no power it lifts and they go on. A Chest Gauge or Belt Trip can
 * work it, so a line stops when its chest is full.</p>
 *
 * <p><b>Alpha v0.1.252 the Belt Fork.</b> A piece of belt with an iron splitter: what comes on to it goes straight on and
 * off to its right in turn, so one line feeds two machines or chests evenly. (And the Gleaner leaves alone whatever rides
 * on any piece of belt, not only plain belts and sorting gates.)</p>
 *
 * <p><b>Alpha v0.1.258 the Rain Barrel.</b> A timber barrel that fills with rain under open sky, a bucket about every
 * minute, up to four (kept in its state bits, so it needs no file of its own). Buckets go in and out, and with water in
 * it, it keeps farmland within four blocks wet as loch water does.</p>
 *
 * <p><b>Alpha v0.1.260 the Watering Can.</b> An item: fill it at a Rain Barrel (a bucket's worth), and a splash wets the
 * three-by-three bed of farmland round where it lands for ten minutes, wherever the water is.</p>
 *
 * <p><b>Alpha v0.1.261 the Scarecrow.</b> A post with a crossbar, a sacking coat and a straw head under a hat: hungry hares
 * (which nibble crops since v0.1.261) won't raid crops within eight blocks of one.</p>
 */
public final class MarshintineIndustry {
    private MarshintineIndustry() {}

    public static final int AXLE = 1272, HOUSING = 1273, WATERWHEEL = 1274, WINDMILL = 1275, MILLSTONE = 1276, SAW = 1277, FIRST = 1272, LAST = 1280;
    public static final int BORE = 1283;   /* v0.1.224 */
    public static final int BELT = 1284, CHUTE = 1285;   /* v0.1.225 */
    public static final int FAN = 1286;   /* v0.1.226 */
    public static final int DELVER = 1287, VAULT = 1288;   /* v0.1.227 */
    public static final int GRINDER = 1289, PEBBLES = 1290, PAVING = 1291, T_PAVING = 477;   /* v0.1.228 */
    public static final int BIOGEN = 1292, COMPOSTER = 1293, SOLAR = 1294, BATTERY = 1295, TURBINE = 1296;   /* v0.1.229 */
    public static final int BELLOWS = 1297;   /* v0.1.230 */
    public static final int PRESS = 1298;   /* v0.1.231 */
    public static final int VAT = 1299;   /* v0.1.232 */
    public static final int WINCH = 1300;   /* v0.1.233 */
    public static final int TURNTABLE = 1301;   /* v0.1.234 */
    public static final float TURN_SECONDS = 3f, TURNTABLE_LOAD = 2f, SPIN_DEG = 45f;
    public static final int STOP = 1302, PLATFORM_REACH = 32;   /* v0.1.235 */
    public static final int SORTER = 1303;   /* v0.1.236 */
    public static final int BENCH = 1304;   /* v0.1.237 */
    public static final int GAUGE = 1305;   /* v0.1.238 */
    public static final int CLUTCH = 1306, CLUTCH_OFF = 4;   /* v0.1.239 (its state's bit 4: let go) */
    public static final int BREAKER = 1307;   /* v0.1.240 */
    public static final int SETTER = 1308;   /* v0.1.241 */
    public static final int GLEANER = 1309, GLEAN_REACH = 3;   /* v0.1.242 */
    public static final int ELEVATOR = 1310, ELEVATOR_REACH = 64;   /* v0.1.243 */
    public static final int JUNCTION = 1311;   /* v0.1.244 */
    public static final int TRIP = 1312;   /* v0.1.245 */
    public static final int BELT_GATE = 1313;   /* v0.1.251 */
    public static final int BELT_FORK = 1314;   /* v0.1.252 */
    public static final int RAIN_BARREL = 1315;   /* v0.1.258 */
    public static final int WATERING_CAN = 1316, FULL_CAN = 1317;   /* v0.1.260 items */
    public static final int SCARECROW = 1318;   /* v0.1.261 */
    public static final int NEST_BOX = 1319;   /* v0.1.263 */
    public static final int FELLER = 1320;   /* v0.1.264 */
    public static final int CHURN = 1321, BUTTER = 1322, BANNOCK = 1323;   /* v0.1.268 the churn (a block), butter and bannocks (items) */
    public static final int TUSHKAR = 1327, PEAT_TURF = 1328, DRIED_PEAT = 1329;   /* v0.1.271 peat: the spade, the wet turf and the dried fuel (items) */
    public static final int CHEESE_PRESS = 1324, CROWDIE = 1325, CROWDIE_OATCAKES = 1326;   /* v0.1.269 the press (a block), crowdie and crowdie and oatcakes (items) */
    public static final float GLEANER_LOAD = 1f, GLEAN_SECONDS = 0.4f;
    public static final float SETTER_LOAD = 1f, SET_SECONDS = 1.5f;
    public static final float BREAKER_LOAD = 2f;
    public static final float BENCH_LOAD = 3f, BENCH_SECONDS = 4f;
    public static final float STOP_LOAD = 3f, PLATFORM_SPEED = 2.5f, PLATFORM_WAIT = 2f;
    public static final int WINCH_REACH = 48;
    public static final float WINCH_LOAD = 4f, LIFT_UP = 5f, LIFT_DOWN = 4f;
    static final int ROPE = 371;
    public static final float VAT_SECONDS = 2f, VAT_LOAD = 3f;
    public static final int VAT_DYE_PIECES = 4, VAT_DYE_MAX = 256, VAT_WHITE_HARLING = 986;
    public static final float PRESS_SECONDS = 4f;
    public static final float BELLOWS_LOAD = 3f, BELLOWS_MAX = 3f;
    public static final float BIOGEN_POWER = 8f, SOLAR_POWER = 3f, BATTERY_RATE = 8f, BATTERY_CAPACITY = 4000f, COMPOST_SECONDS = 2f, COMPOSTER_LOAD = 2f;
    public static final int COMPOST_PER_MEAL = 4;
    /** Sunlight 0..1 where the panels are (set each frame from the time of day and the weather). */
    public static float sun = 1f;
    public static final float GRIND_SECONDS = 3f;
    public static final int NET_PUSH = 64;
    public static final float DELVE_SECONDS = 0.8f, DELVE_LOAD = 24f, HEAT_PER_DIG = 1.2f, COOL_PER_SECOND = 0.6f, RISKY_HEAT = 70f, FULL_HEAT = 100f, COOL_SECONDS = 60f;
    public static final long VAULT_MAX = 1_000_000_000_000L;
    public static final int FAN_RANGE = 6;
    public static final float FAN_LOAD = 2f, FAN_PUSH = 2.5f, TREAT_SECONDS = 1.5f;
    public static final int AIR_STREAM = 0, WASH = 1, BAKE = 2;
    public static final float BELT_SPEED = 1.0f, BELT_LOAD = 0.5f, CHUTE_SECONDS = 0.4f;
    public static final int WALK = 230, BELT_CROWD = 4, CHUTE_CHAIN = 8;
    public static final int BORE_RADIUS = 2, BORE_DEPTH = 96;
    public static final float BORE_SECONDS = 2.5f, BORE_LOAD = 8f;
    public static final int CRANK = 1278, HAMMER = 1279, HARVESTER = 1280, COBALT_GRIT = 1281, ROSE_GRIT = 1282, FIRST_ITEM = 1281, LAST_ITEM = 1282;   /* v0.1.223 */
    static final int COBALT_ORE = 83, ROSE_CRYSTAL = 7, ROSE_GOLD = 87;
    public static final float CRANK_POWER = 6f, CRANK_SECONDS = 4f, HAMMER_SECONDS = 5f, HAMMER_LOAD = 6f, HARVEST_SECONDS = 1.5f;
    public static final int REACH = 4;
    public static final int CARRIER = 195;
    static final int FLINT = 141, BOG_IRON = 912, WOOL_FIRST = 934, WOOL_DYED_LAST = 949;   /* v0.1.226 */
    static final int HIDE = 1137;   /* v0.1.230 Raw Hide */
    static final int LEATHER_ITEM = 184, HONEYCOMB = 652, BEESWAX = 655, REEDS = 99, PAPER = 143, ROWAN = 932, BERRY_DYE = 217;   /* v0.1.231 */
    static final int KILN = 8, GLASS = 26, SMOOTH = 25, CHARCOAL = 27, SULFUR = 196, LAVA_BUCKET = 452;   /* v0.1.229 */
    static final int PLANKS = 10, LOG = 4, STICK = 12, COBBLE = 171, GRAVEL = 98, SAND = 57, SANDSTONE = 229, BONE = MarshintineItemRegistry.BONE, BONE_MEAL = 463,
            WOOL = 30, COBALT = 85, SKY_LOG = 530, SKY_PLANKS = 531, CHEST = 14;
    public static final float LOAD = 4f, MILL_SECONDS = 4f, SAW_SECONDS = 2f, TURN_DEG = 120f;
    public static final int CAPACITY = 64;
    static final int W = MarshintineHome.T_WOOD, S = MarshintineHome.T_STONE, C = MarshintineHome.T_CLOTH, M = MarshintineLanterns.T_METAL;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST || id == BORE || id == BELT || id == CHUTE || id == FAN || id == DELVER || id == VAULT || id == GRINDER || id >= BIOGEN && id <= TURBINE || id == BELLOWS || id == PRESS || id == VAT || id == WINCH || id == TURNTABLE || id == STOP || id == SORTER || id == BENCH || id == GAUGE || id == CLUTCH || id == BREAKER || id == SETTER || id == GLEANER || id == ELEVATOR || id == JUNCTION || id == TRIP || id == BELT_GATE || id == BELT_FORK || id == RAIN_BARREL || id == SCARECROW || id == NEST_BOX || id == FELLER || id == CHURN || id == CHEESE_PRESS; }
    public static boolean isMachine(int id) { return id == MILLSTONE || id == SAW || id == HAMMER || id == HARVESTER || id == BORE || id == FAN || id == DELVER || id == GRINDER || id == COMPOSTER || id == BELLOWS || id == PRESS || id == VAT || id == WINCH || id == TURNTABLE || id == STOP || id == BENCH || id == BREAKER || id == SETTER || id == GLEANER || id == FELLER || id == CHURN; }
    /** Items whose icons are drawn here (the grits and pebbles), as well as every industry block. */
    public static boolean drawsIcon(int id) { return owns(id) || isGrit(id) || id == PEBBLES || id == WATERING_CAN || id == FULL_CAN || id == BUTTER || id == BANNOCK || id == CROWDIE || id == CROWDIE_OATCAKES || id == TUSHKAR || id == PEAT_TURF || id == DRIED_PEAT; }   /* v0.1.260 the cans */   /* v0.1.268 butter and bannocks */
    public static boolean isGenerator(int id) { return id == WATERWHEEL || id == WINDMILL || id == CRANK || id == BIOGEN || id == SOLAR || id == TURBINE; }
    public static boolean isGrit(int id) { return id == COBALT_GRIT || id == ROSE_GRIT; }
    static float load(int machine) { return machine == HAMMER ? HAMMER_LOAD : machine == BORE ? BORE_LOAD : machine == FAN ? FAN_LOAD : machine == DELVER ? DELVE_LOAD : machine == COMPOSTER ? COMPOSTER_LOAD : machine == BELLOWS ? BELLOWS_LOAD : machine == VAT ? VAT_LOAD : machine == WINCH ? WINCH_LOAD : machine == TURNTABLE ? TURNTABLE_LOAD : machine == STOP ? STOP_LOAD : machine == BENCH ? BENCH_LOAD : machine == BREAKER ? BREAKER_LOAD : machine == SETTER ? SETTER_LOAD : machine == GLEANER ? GLEANER_LOAD : machine == FELLER ? FELLER_LOAD : machine == CHURN ? CHURN_LOAD : LOAD; }
    /** Meta: an axle's axis (0 x, 1 y, 2 z); anything else's facing (0..3, as MarshintineBlockStates). */
    public static int axisOf(int flat, int meta) {
        if (flat == AXLE) return meta & 3;
        if (flat == CLUTCH) return (meta & CLUTCH_OFF) != 0 ? -1 : meta & 3;   /* v0.1.239 an axle, till Marshdust makes it let go */
        if (flat == CRANK || flat == SOLAR) return 1;   /* a crank (or a solar panel) turns an axle or housing under it (or over it) */
        if (isGenerator(flat)) return (meta & 1) == 0 ? 2 : 0;   /* facing north/south: its axle runs along z */
        return -1;
    }

    static final String[][] DEFS = {
            {"timber_axle", "TIMBER AXLE", "Craft: a Stick, Timber Planks and a Stick in a column (makes four). Carries turning power in a line, along the way it was set"},
            {"gear_housing", "GEAR HOUSING", "Craft: four Timber Planks round a Timber Axle, a Cobalt Ingot under it. Joins axles on any of its six sides"},
            {"waterwheel", "WATERWHEEL", "Craft: eight Timber Planks round a Timber Axle. Set it with water beside or under it: still water gives 4 power, flowing water 8"},
            {"sail_windmill", "SAIL WINDMILL", "Craft: Heather Wool in the corners, Sticks on the sides and a Timber Axle in the middle. Needs open air round its sails; the higher, the more power (2 to 16), more in rain and storms"},
            {"millstone", "MILLSTONE", "Craft: three Cobblestone, a Timber Axle in the middle, three Cobblestone. Driven by an axle: grinds cobblestone to gravel, gravel to gravisand, sandstone to four gravisand, bones to four bone meal"},
            {"saw_bench", "SAW BENCH", "Craft: a Cobalt Ingot over three Timber Planks over two Sticks at the sides. Driven by an axle: cuts a log into six planks, planks into four sticks"},
            {"hand_crank", "HAND CRANK", "Craft: two Sticks over a Stick over Timber Planks. Set it on an axle or gear housing and use it to wind it: 6 power for four seconds"},
            {"trip_hammer", "TRIP HAMMER", "Craft: three Cobalt Ingots, a Timber Axle in the middle, three Cobblestone. Driven by an axle (load 6): crushes Deep Cobalt Ore or Rose Crystal into two grit, and grit smelts in the kiln"},
            {"croft_harvester", "CROFT HARVESTER", "Craft: three Sticks over Timber Planks, a Timber Axle and Timber Planks, over three Timber Planks. Driven by an axle: cuts the ripe crops in a 9 by 9 patch round it, replants them, and puts the harvest in a chest beside it"}};
    static void register() {
        for (int i = 0; i < DEFS.length; i++) {
            int id = FIRST + i; boolean stone = id == MILLSTONE || id == HAMMER;
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, DEFS[i][0], DEFS[i][1], CARRIER, stone ? S : W, stone ? S : W, stone ? S : W, DEFS[i][2],
                    MarshintineFlatBlocks.SHAPE_CUBE, false, stone ? MarshintineFlatBlocks.STONE_CARRIER : PLANKS, stone ? MarshintineFlatBlocks.STONE_CARRIER : PLANKS, 0));
        }
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BELT, "conveyor_belt", "CONVEYOR BELT", WALK, W, W, W,   /* v0.1.225 */
                "Craft: three Heather Wool over Timber Planks, a Timber Axle and Timber Planks (makes six). Turns with the axles that join it and carries what lies on it the way it was set: into a chest, a machine, a chute or the next belt",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(CHUTE, "timber_chute", "TIMBER CHUTE", CARRIER, W, W, W,
                "Craft: Timber Planks either side of an empty middle, Timber Planks either side of a Cobalt Ingot, and Timber Planks under the middle (makes two). Takes what lands on it, what a belt brings and what a chest or machine above holds, and passes it down",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(FAN, "winnowing_fan", "WINNOWING FAN", CARRIER, W, W, W,   /* v0.1.226 */
                "Craft: Timber Planks over Timber Planks, a Timber Axle and Timber Planks, over Timber Planks, a Cobalt Ingot and Timber Planks. Driven by an axle (load 2): blows loose things along six blocks. Past water it washes them, past fire or lava it bakes them",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(CHEESE_PRESS, "cheese_press", "CHEESE PRESS", CARRIER, W, W, W,   /* v0.1.269 */
                "Craft: Timber Planks round a Bowl, a Stick above it. Pour a Milk Bucket in (you keep the bucket; it holds three). It needs no power: each bucket presses into two Crowdie in a minute. Use it to take them, or a Timber Chute under it does. Broken, its milk is spilt",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(CHURN, "butter_churn", "BUTTER CHURN", CARRIER, W, W, W,   /* v0.1.268 */
                "Craft: Timber Planks round a Highland Bucket, a Stick above it and an Axle below. Pour a Milk Bucket in (you keep the bucket; it holds three). Driven by an axle (load 1.5), it churns each bucket into two Butter: use it to take them, or a Timber Chute under it does",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(FELLER, "timber_feller", "TIMBER FELLER", CARRIER, W, W, W,   /* v0.1.264 */
                "Craft: three Cobalt Ingots over Timber Planks, a Saw Bench and Timber Planks, over three Timber Planks. Driven by an axle (load 2): when a grown tree stands in front of it, it fells the whole tree into a chest beside it and plants a sapling in its place. It takes longer the bigger the tree, and waits while the chest is full",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(NEST_BOX, "nest_box", "NEST BOX", CARRIER, W, W, W,   /* v0.1.263 */
                "Craft: Timber Planks round Wheat, open at the top. A timber box lined with straw: a hen that lays within four blocks lays into it, up to sixteen eggs. Use it to take them; a Timber Chute under it takes them too. Broken, it drops them",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(SCARECROW, "scarecrow", "SCARECROW", WALK, W, W, W,   /* v0.1.261 */
                "Craft: Wool over three Sticks in a row, over a Stick. A post with a crossbar, a sacking coat and a straw head under a hat: hungry hares won't raid crops within eight blocks of it",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(RAIN_BARREL, "rain_barrel", "RAIN BARREL", CARRIER, W, W, W,   /* v0.1.258 */
                "Craft: Timber Planks round a Cobalt Ingot, open at the top. A timber barrel with iron hoops: out under the sky it fills with rain, a bucket about every minute, up to four. An empty Highland Bucket takes a bucket of water from it; a Loch Water Bucket tips one in. With water in it, it keeps farmland within four blocks wet",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BELT_FORK, "belt_fork", "BELT FORK", WALK, W, W, W,   /* v0.1.252 */
                "Craft: a Cobalt Ingot between two Conveyor Belts. A piece of belt with an iron splitter: what comes on to it goes straight on and off to its right in turn, so one line feeds two. It turns with the belts",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BELT_GATE, "belt_gate", "BELT GATE", WALK, W, W, W,   /* v0.1.251 */
                "Craft: a Cobalt Ingot, a Conveyor Belt and Marshdust in a row. A piece of belt with an iron bar across it: while Marshdust powers it, what rides onto it waits there; with no power it goes on. It turns with the belts",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(TRIP, "belt_trip", "BELT TRIP", WALK, W, W, W,   /* v0.1.245 */
                "Craft: Marshdust over a Conveyor Belt over a Cobalt Ingot. A piece of belt with a timber flap: while something rides over it, Marshdust wire beside it gets a full signal. It turns with the belts",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(JUNCTION, "belt_crossing", "BELT CROSSING", WALK, W, W, W,   /* v0.1.244 */
                "Craft: four Conveyor Belts round a Cobalt Ingot. Where two belt lines cross: things go straight on the way they came in, so the lines pass through each other. It turns with the belts",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(ELEVATOR, "bucket_elevator", "BUCKET ELEVATOR", CARRIER, W, W, W,   /* v0.1.243 */
                "Craft (makes three): Timber Planks either side of a Conveyor Belt, three rows. Stack them into a column: what a belt, chute or machine puts into the bottom is lifted to the top and passed into what the top one faces, or tipped out there. It turns with an axle beside any of its blocks",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(GLEANER, "gleaner", "GLEANER", CARRIER, W, W, W,   /* v0.1.242 */
                "Craft: three Rope Coils over Timber Planks either side of a Timber Axle, over three Timber Planks. Driven by an axle (load 1), it gathers loose things lying within three blocks into a chest beside it, leaving what rides on belts alone",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(SETTER, "block_setter", "BLOCK SETTER", CARRIER, S, S, S,   /* v0.1.241 */
                "Craft: Timber Planks either side of a Cobalt Ingot, over Cobblestone either side of a Timber Axle, over three Cobblestone. Driven by an axle (load 1), it takes solid blocks from a chest beside it and sets them in front of it whenever that space is empty",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BREAKER, "rock_breaker", "ROCK BREAKER", CARRIER, S, S, S,   /* v0.1.240 */
                "Craft: three Cobalt Ingots over Cobblestone either side of a Timber Axle, over three Cobblestone. Driven by an axle (load 2), it breaks the block in front of it, the harder the slower, into a chest beside it. It leaves chests, machines, water, lava and unbreakable rock alone",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(CLUTCH, "shaft_clutch", "SHAFT CLUTCH", CARRIER, W, W, W,   /* v0.1.239 */
                "Craft: a Timber Axle, Marshdust and a Timber Axle in a row. Lies like an axle and passes the turning on, but lets go while Marshdust powers it, so the shaft beyond stops. With a Chest Gauge, a machine can stop when its chest is full",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(GAUGE, "chest_gauge", "CHEST GAUGE", WALK, W, W, W,   /* v0.1.238 */
                "Craft: Marshdust over Timber Planks either side of Glass, over a Cobalt Ingot. Set it facing a chest or a machine: its needle shows how full it is, and Marshdust wire beside it gets a signal of 1 to 15 by how full",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BENCH, "millwrights_bench", "MILLWRIGHT'S BENCH", CARRIER, W, W, W,   /* v0.1.237 */
                "Craft: three Timber Planks over a Cobalt Ingot, a Chest and a Cobalt Ingot, over three Timber Planks. Crafts by itself: lay a recipe out in the top-left of the chest on top, as on a crafting table, use the bench holding one of what it makes, and driven by an axle (load 3) it makes it every four seconds into the chest, belt or chute below",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(SORTER, "sorting_gate", "SORTING GATE", WALK, W, W, W,   /* v0.1.236 */
                "Craft: Timber Planks round a Conveyor Belt, with a Cobalt Ingot at the top. A belt with an arch over it: use it holding something and those things turn off to its right, everything else carries straight on. It turns with the belts",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(STOP, "platform_stop", "PLATFORM STOP", CARRIER, W, S, S,   /* v0.1.235 */
                "Craft (makes two): three Timber Planks over a Rope Coil either side of a Timber Axle, over three Smooth Stone. Face two across open space on one level, or set one straight above another, up to 32 blocks apart. Driven by an axle (load 3), a timber deck shuttles between them and carries whoever stands on it",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(TURNTABLE, "turntable", "TURNTABLE", CARRIER, W, S, S,   /* v0.1.234 */
                "Craft: three Timber Planks over Smooth Stone either side of a Timber Axle, over three Smooth Stone. Driven by an axle (load 2): turns a belt, fan or bellows set on it a quarter turn every three seconds (a belt on it is a splitter), and turns whoever stands on it",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(WINCH, "lift_winch", "LIFT WINCH", CARRIER, W, W, W,   /* v0.1.233 */
                "Craft: three Timber Planks over a Cobalt Ingot, a Timber Axle and a Cobalt Ingot, over Timber Planks, a Rope Coil and Timber Planks. Driven by an axle (load 4), set over an open shaft: stand in the shaft and Jump to be wound up, Sneak to be let down",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(VAT, "mixing_vat", "MIXING VAT", CARRIER, W, W, W,   /* v0.1.232 */
                "Craft: Timber Planks either side of an empty top, a Cobalt Ingot either side of a Timber Axle, three Timber Planks. Driven by an axle (load 3): colours Heather Wool and white harling with a dye, each dye going four times as far",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(PRESS, "screw_press", "SCREW PRESS", CARRIER, W, W, W,   /* v0.1.231 */
                "Craft: Timber Planks either side of a Cobalt Ingot, Timber Planks either side of a Timber Axle, three Smooth Stone. Driven by an axle (load 4): raw hide into leather, honeycomb into beeswax, sugar reeds into paper, rowan berries into berry dye",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BELLOWS, "bellows", "BELLOWS", CARRIER, W, W, W,   /* v0.1.230 */
                "Craft: three Timber Planks over Raw Hide, a Timber Axle and Raw Hide, over Timber Planks, a Cobalt Ingot and Timber Planks. Driven by an axle (load 3), set beside a Rose Kiln: it works up to twice as fast with one, three times with two",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
        String[][] pw = {   /* v0.1.229 the power update */
                {"biofuel_generator", "BIOFUEL GENERATOR", "Craft: Cobblestone round a Rose Kiln, a Timber Axle under it. Burns plant matter and wood (leaves, crop scraps, sticks, planks, logs, charcoal) for a steady 8 power; feed it by hand, from a chest on top, or by belt or chute"},
                {"composter", "COMPOSTER", "Craft: Timber Planks round an empty middle, a Timber Axle under it. Driven by an axle (load 2): four leaves, seeds, crops or other plant things make a bone meal"},
                {"solar_panel", "SOLAR PANEL", "Craft: three Glass over three Cobalt Ingots, a Timber Axle under the middle. Set it on an axle or gear housing: up to 3 power under open sky by day, less in rain, none at night"},
                {"flywheel_battery", "FLYWHEEL BATTERY", "Craft: Cobalt Ingots in the corners, Smooth Stone at the sides, a Gear Housing in the middle. Takes in spare power and gives up to 8 back when the network needs more; holds 4000"},
                {"wind_turbine", "WIND TURBINE", "Craft: three Sail Windmills over a Cobalt Ingot, a Timber Axle and a Cobalt Ingot, over a Cobalt Ingot, a Gear Housing and a Cobalt Ingot. Needs a seven-block disc of open air: 6 to 32 power by height, more in rain and storms"}};
        for (int i = 0; i < pw.length; i++) { int id = BIOGEN + i; boolean stone = id == BIOGEN || id == BATTERY;
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, pw[i][0], pw[i][1], CARRIER, stone ? S : W, stone ? S : W, stone ? S : W, pw[i][2],
                    MarshintineFlatBlocks.SHAPE_CUBE, false, stone ? MarshintineFlatBlocks.STONE_CARRIER : PLANKS, stone ? MarshintineFlatBlocks.STONE_CARRIER : PLANKS, 0)); }
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(GRINDER, "stone_grinder", "STONE GRINDER", CARRIER, S, S, S,   /* v0.1.228 */
                "Craft: three Cobblestone, a Cobalt Ingot either side of a Timber Axle, three Cobblestone. Driven by an axle (load 4): rolls stone into four pebbles, cobblestone into three, gravel into two",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(PAVING, "pebble_paving", "PEBBLE PAVING", COBBLE, T_PAVING, T_PAVING, T_PAVING,
                "Craft: four Pebbles in a square (makes two). Rounded pebbles of grey, blue and brown set close in mortar, for paths, yards and causeways",
                MarshintineFlatBlocks.SHAPE_CUBE, false, COBBLE, COBBLE, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(DELVER, "delving_frame", "DELVING FRAME", CARRIER, W, W, W,   /* v0.1.227 */
                "Craft: three Cobalt Ingots over a Bore Rig, a Timber Axle and a Bore Rig, over a Cobalt Ingot, a Gear Housing and a Cobalt Ingot. Driven by axles (load 24): digs out the whole chunk under it down to bedrock into a Spoil Vault beside it. It runs hot and stops now and then to cool; water beside it helps",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(VAULT, "spoil_vault", "SPOIL VAULT", CARRIER, S, S, S,
                "Craft: Cobalt Ingots in the corners, Chests at the sides and a Rose Gold Ingot in the middle. Keeps a count of each thing put in it, with no practical limit. Use it holding something to take a stack of that; empty-handed to see what's in it; sneaking to throw away cobblestone, dirt and gravel or keep them",
                MarshintineFlatBlocks.SHAPE_CUBE, false, MarshintineFlatBlocks.STONE_CARRIER, MarshintineFlatBlocks.STONE_CARRIER, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(BORE, "bore_rig", "BORE RIG", CARRIER, W, W, W,   /* v0.1.224 */
                "Craft: three Cobalt Ingots over Timber Planks, a Timber Axle and Timber Planks, over Timber Planks, a Cobalt Ingot and Timber Planks. Driven by an axle (load 8): bores down under itself, takes the ores round the shaft and puts what it digs in a chest beside it",
                MarshintineFlatBlocks.SHAPE_CUBE, false, PLANKS, PLANKS, 0));
    }
    static boolean planks(int id) { return id == PLANKS || id == SKY_PLANKS || (MarshintineFlatBlocks.isFlat(id) && MarshintineFlatBlocks.carrier(id) == PLANKS && MarshintineWoods.owns(id)); }
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 1 && p[0] == STICK && planks(p[1]) && p[2] == STICK) return new int[]{AXLE, 4};
        if (h == 1 && w == 3 && p[0] == AXLE && p[1] == GAUGE_DUST && p[2] == AXLE) return new int[]{CLUTCH, 1};   /* v0.1.239 */
        if (h == 3 && w == 1 && p[0] == GAUGE_DUST && p[1] == BELT && p[2] == COBALT) return new int[]{TRIP, 1};   /* v0.1.245 */
        if (h == 1 && w == 3 && p[0] == COBALT && p[1] == BELT && p[2] == GAUGE_DUST) return new int[]{BELT_GATE, 1};   /* v0.1.251 */
        if (h == 1 && w == 3 && p[0] == BELT && p[1] == COBALT && p[2] == BELT) return new int[]{BELT_FORK, 1};   /* v0.1.252 */
        if (h == 3 && w == 2 && p[0] == STICK && p[1] == STICK && p[2] == 0 && p[3] == STICK && p[4] == 0 && planks(p[5])) return new int[]{CRANK, 1};   /* v0.1.223 */
        if (h == 2 && w == 3 && p[0] == WOOL && p[1] == WOOL && p[2] == WOOL && planks(p[3]) && p[4] == AXLE && planks(p[5])) return new int[]{BELT, 6};   /* v0.1.225 */
        if (h == 2 && w == 2 && p[0] == PEBBLES && p[1] == PEBBLES && p[2] == PEBBLES && p[3] == PEBBLES) return new int[]{PAVING, 2};   /* v0.1.228 */
        if (h == 3 && w == 3 && planks(p[0]) && p[1] == 0 && planks(p[2]) && planks(p[3]) && p[4] == COBALT && planks(p[5]) && p[6] == 0 && planks(p[7]) && p[8] == 0) return new int[]{CHUTE, 2};
        if (h != 3 || w != 3) return null;
        if (planks(p[0]) && p[1] == COBALT && planks(p[2]) && planks(p[3]) && p[4] == BELT && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{SORTER, 1};   /* v0.1.236 */
        if (planks(p[0]) && planks(p[1]) && planks(p[2]) && p[3] == COBALT && p[4] == CHEST && p[5] == COBALT && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{BENCH, 1};   /* v0.1.237 */
        if (planks(p[0]) && p[1] == 0 && planks(p[2]) && planks(p[3]) && p[4] == COBALT && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{RAIN_BARREL, 1};   /* v0.1.258 */
        if (p[0] == 0 && p[1] == 0 && p[2] == COBALT && p[3] == COBALT && p[4] == COBALT && p[5] == 0 && p[6] == COBALT && p[7] == COBALT && p[8] == 0) return new int[]{WATERING_CAN, 1};   /* v0.1.260 */
        if (p[0] == 0 && p[1] == STICK && p[2] == 0 && p[3] == 0 && p[4] == STICK && p[5] == 0 && p[6] == COBALT && p[7] == COBALT && p[8] == 0) return new int[]{TUSHKAR, 1};   /* v0.1.271 */
        if (planks(p[0]) && p[1] == STICK && planks(p[2]) && planks(p[3]) && p[4] == MarshintineItemRegistry.BOWL && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{CHEESE_PRESS, 1};   /* v0.1.269 */
        if (planks(p[0]) && p[1] == STICK && planks(p[2]) && planks(p[3]) && p[4] == MarshintineItemRegistry.HIGHLAND_BUCKET && planks(p[5]) && planks(p[6]) && p[7] == AXLE && planks(p[8])) return new int[]{CHURN, 1};   /* v0.1.268 */
        if (p[0] == COBALT && p[1] == COBALT && p[2] == COBALT && planks(p[3]) && p[4] == SAW && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{FELLER, 1};   /* v0.1.264 */
        if (planks(p[0]) && p[1] == 0 && planks(p[2]) && planks(p[3]) && p[4] == MarshintineItemRegistry.WHEAT && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{NEST_BOX, 1};   /* v0.1.263 */
        if (p[0] == 0 && p[1] >= WOOL_FIRST && p[1] <= WOOL_DYED_LAST && p[2] == 0 && p[3] == STICK && p[4] == STICK && p[5] == STICK && p[6] == 0 && p[7] == STICK && p[8] == 0) return new int[]{SCARECROW, 1};   /* v0.1.261 */
        if (planks(p[0]) && p[1] == BELT && planks(p[2]) && planks(p[3]) && p[4] == BELT && planks(p[5]) && planks(p[6]) && p[7] == BELT && planks(p[8])) return new int[]{ELEVATOR, 3};   /* v0.1.243 */
        if (p[0] == 0 && p[1] == BELT && p[2] == 0 && p[3] == BELT && p[4] == COBALT && p[5] == BELT && p[6] == 0 && p[7] == BELT && p[8] == 0) return new int[]{JUNCTION, 1};   /* v0.1.244 */
        if (p[0] == 0 && p[1] == GAUGE_DUST && p[2] == 0 && planks(p[3]) && p[4] == GLASS && planks(p[5]) && p[6] == 0 && p[7] == COBALT && p[8] == 0) return new int[]{GAUGE, 1};   /* v0.1.238 */
        int c = p[4];
        if (c == AXLE) {
            boolean ring = true; for (int i : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) if (!planks(p[i])) ring = false;
            if (ring) return new int[]{WATERWHEEL, 1};
            if (p[0] == WOOL && p[2] == WOOL && p[6] == WOOL && p[8] == WOOL && p[1] == STICK && p[3] == STICK && p[5] == STICK && p[7] == STICK) return new int[]{WINDMILL, 1};
            if (p[0] == COBBLE && p[1] == COBBLE && p[2] == COBBLE && p[3] == 0 && p[5] == 0 && p[6] == COBBLE && p[7] == COBBLE && p[8] == COBBLE) return new int[]{MILLSTONE, 1};
            if (p[0] == 0 && planks(p[1]) && p[2] == 0 && planks(p[3]) && planks(p[5]) && p[6] == 0 && p[7] == COBALT && p[8] == 0) return new int[]{HOUSING, 1};
            if (p[0] == COBALT && p[1] == COBALT && p[2] == COBALT && p[3] == 0 && p[5] == 0 && p[6] == COBBLE && p[7] == COBBLE && p[8] == COBBLE) return new int[]{HAMMER, 1};   /* v0.1.223 */
            if (p[0] == COBALT && p[1] == COBALT && p[2] == COBALT && p[3] == COBBLE && p[5] == COBBLE && p[6] == COBBLE && p[7] == COBBLE && p[8] == COBBLE) return new int[]{BREAKER, 1};   /* v0.1.240 */
            if (planks(p[0]) && p[1] == COBALT && planks(p[2]) && p[3] == COBBLE && p[5] == COBBLE && p[6] == COBBLE && p[7] == COBBLE && p[8] == COBBLE) return new int[]{SETTER, 1};   /* v0.1.241 */
            if (p[0] == ROPE && p[1] == ROPE && p[2] == ROPE && planks(p[3]) && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{GLEANER, 1};   /* v0.1.242 */
            if (p[0] == STICK && p[1] == STICK && p[2] == STICK && planks(p[3]) && planks(p[5]) && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{HARVESTER, 1};
            if (p[0] == COBALT && p[1] == COBALT && p[2] == COBALT && planks(p[3]) && planks(p[5]) && planks(p[6]) && p[7] == COBALT && planks(p[8])) return new int[]{BORE, 1};   /* v0.1.224 */
            if (p[0] == 0 && planks(p[1]) && p[2] == 0 && planks(p[3]) && planks(p[5]) && planks(p[6]) && p[7] == COBALT && planks(p[8])) return new int[]{FAN, 1};   /* v0.1.226 */
            if (p[0] == COBALT && p[1] == COBALT && p[2] == COBALT && p[3] == BORE && p[5] == BORE && p[6] == COBALT && p[7] == HOUSING && p[8] == COBALT) return new int[]{DELVER, 1};   /* v0.1.227 */
            if (p[0] == COBBLE && p[1] == COBBLE && p[2] == COBBLE && p[3] == COBALT && p[5] == COBALT && p[6] == COBBLE && p[7] == COBBLE && p[8] == COBBLE) return new int[]{GRINDER, 1};   /* v0.1.228 */
            if (planks(p[0]) && planks(p[1]) && planks(p[2]) && p[3] == HIDE && p[5] == HIDE && planks(p[6]) && p[7] == COBALT && planks(p[8])) return new int[]{BELLOWS, 1};   /* v0.1.230 */
            if (planks(p[0]) && p[1] == COBALT && planks(p[2]) && planks(p[3]) && planks(p[5]) && p[6] == SMOOTH && p[7] == SMOOTH && p[8] == SMOOTH) return new int[]{PRESS, 1};   /* v0.1.231 */
            if (planks(p[0]) && p[1] == 0 && planks(p[2]) && p[3] == COBALT && p[5] == COBALT && planks(p[6]) && planks(p[7]) && planks(p[8])) return new int[]{VAT, 1};   /* v0.1.232 */
            if (planks(p[0]) && planks(p[1]) && planks(p[2]) && p[3] == COBALT && p[5] == COBALT && planks(p[6]) && p[7] == ROPE && planks(p[8])) return new int[]{WINCH, 1};   /* v0.1.233 */
            if (planks(p[0]) && planks(p[1]) && planks(p[2]) && p[3] == SMOOTH && p[5] == SMOOTH && p[6] == SMOOTH && p[7] == SMOOTH && p[8] == SMOOTH) return new int[]{TURNTABLE, 1};   /* v0.1.234 */
            if (planks(p[0]) && planks(p[1]) && planks(p[2]) && p[3] == ROPE && p[5] == ROPE && p[6] == SMOOTH && p[7] == SMOOTH && p[8] == SMOOTH) return new int[]{STOP, 2};   /* v0.1.235 they come in pairs */
            if (p[0] == WINDMILL && p[1] == WINDMILL && p[2] == WINDMILL && p[3] == COBALT && p[5] == COBALT && p[6] == COBALT && p[7] == HOUSING && p[8] == COBALT) return new int[]{TURBINE, 1};   /* v0.1.229 */
        }
        if (p[0] == 0 && p[1] == COBALT && p[2] == 0 && planks(p[3]) && planks(p[4]) && planks(p[5]) && p[6] == STICK && p[7] == 0 && p[8] == STICK) return new int[]{SAW, 1};
        if (p[0] == COBALT && p[1] == CHEST && p[2] == COBALT && p[3] == CHEST && p[4] == ROSE_GOLD && p[5] == CHEST && p[6] == COBALT && p[7] == CHEST && p[8] == COBALT) return new int[]{VAULT, 1};   /* v0.1.227 */
        if (p[0] == COBBLE && p[1] == COBBLE && p[2] == COBBLE && p[3] == COBBLE && p[4] == KILN && p[5] == COBBLE && p[6] == COBBLE && p[7] == AXLE && p[8] == COBBLE) return new int[]{BIOGEN, 1};   /* v0.1.229 */
        if (planks(p[0]) && planks(p[1]) && planks(p[2]) && planks(p[3]) && p[4] == 0 && planks(p[5]) && planks(p[6]) && p[7] == AXLE && planks(p[8])) return new int[]{COMPOSTER, 1};
        if (p[0] == GLASS && p[1] == GLASS && p[2] == GLASS && p[3] == COBALT && p[4] == COBALT && p[5] == COBALT && p[6] == 0 && p[7] == AXLE && p[8] == 0) return new int[]{SOLAR, 1};
        if (p[0] == COBALT && p[1] == SMOOTH && p[2] == COBALT && p[3] == SMOOTH && p[4] == HOUSING && p[5] == SMOOTH && p[6] == COBALT && p[7] == SMOOTH && p[8] == COBALT) return new int[]{BATTERY, 1};
        return null;
    }

    // ---- what the machines make ---------------------------------------------------------------------------------------
    /** {output, count} for one item put in, or null when this machine won't take it. */
    public static int[] work(int machine, int in) {
        if (machine == MILLSTONE) {
            if (in == COBBLE) return new int[]{GRAVEL, 1};
            if (in == GRAVEL) return new int[]{SAND, 1};
            if (in == SANDSTONE) return new int[]{SAND, 4};
            if (in == BONE) return new int[]{BONE_MEAL, 4};
            return null;
        }
        if (machine == COMPOSTER) return compostable(in) ? new int[]{BONE_MEAL, 1} : null;   /* v0.1.229 (one meal for every four put in) */
        if (machine == VAT) return vatBase(in) ? new int[]{in, 1} : null;   /* v0.1.232 what it colours (the colour comes from its dye: see vatResult) */
        if (machine == PRESS) {   /* v0.1.231 */
            if (in == HIDE) return new int[]{LEATHER_ITEM, 1};
            if (in == HONEYCOMB) return new int[]{BEESWAX, 2};
            if (in == REEDS) return new int[]{PAPER, 3};
            if (in == ROWAN) return new int[]{BERRY_DYE, 2};
            return null;
        }
        if (machine == BIOGEN) return burnSeconds(in) > 0 ? new int[]{0, 0} : null;
        if (machine == GRINDER) {   /* v0.1.228 */
            if (in == 3) return new int[]{PEBBLES, 4};
            if (in == COBBLE) return new int[]{PEBBLES, 3};
            if (in == GRAVEL) return new int[]{PEBBLES, 2};
            return null;
        }
        if (machine == HAMMER) {   /* v0.1.223 */
            if (in == COBALT_ORE) return new int[]{COBALT_GRIT, 2};
            if (in == ROSE_CRYSTAL) return new int[]{ROSE_GRIT, 2};
            return null;
        }
        if (machine == SAW) {
            if (in == LOG) return new int[]{PLANKS, 6};
            if (in == SKY_LOG) return new int[]{SKY_PLANKS, 6};
            if (MarshintineWoods.isLog(in)) return new int[]{MarshintineWoods.planks(MarshintineWoods.species(in)), 6};
            if (planks(in)) return new int[]{STICK, 4};
            return null;
        }
        return null;
    }

    /** One machine's load: what is in it, what is ready, and how far along the current piece is (for a composter, how many it has composted towards the next meal). */
    public static final class Box { public int in, inCount, out, outCount, level, dye, dyeLeft; public float done; boolean empty() { return inCount <= 0 && outCount <= 0 && done <= 0 && level <= 0 && dyeLeft <= 0; } }
    static final Map<String, Box> BOXES = new LinkedHashMap<>();
    static Path file;
    public static Box box(String key) { return BOXES.computeIfAbsent(key, k -> new Box()); }
    public static Box peek(String key) { return BOXES.get(key); }

    /** Advances one machine by dt seconds at the given speed (0..1); true when a piece came out. */
    public static boolean step(int machine, Box b, float speed, float dt) {
        if (machine == COMPOSTER) return compost(b, speed, dt);   /* v0.1.229 */
        if (machine == VAT) return vatStep(b, speed, dt);   /* v0.1.232 */
        if (b.inCount <= 0 || speed <= 0f) return false;
        int[] r = work(machine, b.in);
        if (r == null) { b.done = 0f; return false; }
        if (b.outCount > 0 && b.out != r[0] || b.outCount + r[1] > CAPACITY) return false;   /* full: waits to be emptied */
        b.done += dt * speed / (machine == MILLSTONE ? MILL_SECONDS : machine == HAMMER ? HAMMER_SECONDS : machine == GRINDER ? GRIND_SECONDS : machine == PRESS ? PRESS_SECONDS : SAW_SECONDS);
        if (b.done < 1f) return false;
        b.done = 0f; b.inCount--; b.out = r[0]; b.outCount += r[1];
        if (b.inCount <= 0) { b.in = 0; b.inCount = 0; }
        return true;
    }
    public static boolean working(int machine, Box b) { if (machine == CHURN) return churnBusy(b);   /* v0.1.268 */
        if (machine == VAT) return vatReady(b); return b != null && b.inCount > 0 && work(machine, b.in) != null && (b.outCount == 0 || b.out == work(machine, b.in)[0]) && b.outCount + work(machine, b.in)[1] <= CAPACITY; }

    // ---- the turning network -------------------------------------------------------------------------------------------
    /** The world as the machines see it. */
    public interface World {
        int flat(int x, int y, int z);
        int meta(int x, int y, int z);
        int block(int x, int y, int z);
        int fluidLevel(int x, int y, int z);
        boolean loaded(int x, int z);
    }
    static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    /** Whether this block passes turning to its neighbour that way. */
    public static boolean reaches(int flat, int meta, int dx, int dy, int dz) {
        if (flat == HOUSING || isMachine(flat)) return true;
        if (flat == BELT) return dy == 0;   /* v0.1.225 a belt turns with whatever joins it at its ends or sides */
        if (flat == SORTER) return dy == 0;   /* v0.1.236 and so does a sorting gate */
        if (flat == TRIP) return dy == 0;   /* v0.1.245 a trip turns with the belts */
        if (flat == BELT_GATE) return dy == 0;   /* v0.1.251 so does a gate */
        if (flat == BELT_FORK) return dy == 0;   /* v0.1.252 and a fork */
        if (flat == JUNCTION) return dy == 0;   /* v0.1.244 a crossing turns with the belts, like a belt */
        if (flat == ELEVATOR) return true;   /* v0.1.243 an elevator column turns up and down, and with what joins it at its sides */
        if (flat == BIOGEN || flat == BATTERY) return true;   /* v0.1.229 */
        if (flat == CHUTE) return false;
        int a = axisOf(flat, meta);
        if (a < 0) return false;
        return a == 0 ? dy == 0 && dz == 0 : a == 1 ? dx == 0 && dz == 0 : dx == 0 && dy == 0;
    }
    static boolean carries(int flat) { return flat == AXLE || flat == CLUTCH || flat == HOUSING || flat == BELT || flat == SORTER || flat == ELEVATOR || flat == JUNCTION || flat == TRIP || flat == BELT_GATE || flat == BELT_FORK || flat == BATTERY || isGenerator(flat); }
    static boolean water(int b) { return b == 6 || MarshintineWaterlogging.isWaterlogged(b); }

    /** The power a generator gives where it stands (0 when it can't turn). */
    public static float output(World w, int flat, int meta, int x, int y, int z, float weather) {
        if (flat == WATERWHEEL) {
            boolean wet = false, flowing = false;
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {1, -1, 0}, {-1, -1, 0}, {0, -1, 1}, {0, -1, -1}}) {
                int bx = x + d[0], by = y + d[1], bz = z + d[2];
                if (!water(w.block(bx, by, bz))) continue;
                wet = true; if (w.fluidLevel(bx, by, bz) != 0) flowing = true;
            }
            return !wet ? 0f : flowing ? 8f : 4f;
        }
        if (flat == CRANK) return cranked(x, y, z) > 0 ? CRANK_POWER : 0f;
        if (flat == BIOGEN) { Box b = BOXES.get(MarshintineStorage.chestKey(x, y, z)); return b != null && b.done > 0 ? BIOGEN_POWER : 0f; }   /* v0.1.229 while it burns */
        if (flat == SOLAR) {   /* v0.1.229 open sky above it, by day */
            for (int k = 1; k <= 6; k++) { int bb = w.block(x, y + k, z); if (bb != 0 && bb != WALK || w.flat(x, y + k, z) != 0) return 0f; }
            return SOLAR_POWER * Math.max(0f, Math.min(1f, sun));
        }
        if (flat == TURBINE) {   /* v0.1.229 a seven-block disc of open air in front of it */
            int a = axisOf(flat, meta), open = 0, total = 0, fx = front(meta)[0], fz = front(meta)[1];
            for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
                int bx = (a == 0 ? x : x + u) + fx, bz = (a == 0 ? z + u : z) + fz, by = y + v;
                total++; if (w.block(bx, by, bz) == 0 && w.flat(bx, by, bz) == 0) open++;
            }
            if (open < total - 3) return 0f;
            return Math.max(6f, Math.min(32f, 8f + (y - InfiniteChunkWorld.SEA_LEVEL) / 4f)) * weather;
        }
        if (flat == WINDMILL) {
            int a = axisOf(flat, meta), open = 0, total = 0, fx = front(meta)[0], fz = front(meta)[1];
            for (int u = -2; u <= 2; u++) for (int v = -2; v <= 2; v++) {   /* the plane its sails sweep, a block out in front */
                int bx = (a == 0 ? x : x + u) + fx, bz = (a == 0 ? z + u : z) + fz, by = y + v;
                total++; if (w.block(bx, by, bz) == 0 && w.flat(bx, by, bz) == 0) open++;
            }
            if (open < total - 2) return 0f;
            float base = Math.max(2f, Math.min(16f, 4f + (y - InfiniteChunkWorld.SEA_LEVEL) / 8f));
            return base * weather;
        }
        return 0f;
    }

    /** Which way a facing (0..3) looks out: the model's front (built facing north) turned as the block is. */
    public static int[] front(int meta) { return switch (meta & 3) { case 1 -> new int[]{1, 0}; case 2 -> new int[]{0, 1}; case 3 -> new int[]{-1, 0}; default -> new int[]{0, -1}; }; }

    /** Every network's speed by block (0..1), and its supply and demand, from the last solve. */
    static final Map<Long, Float> SPEED = new ConcurrentHashMap<>();
    static final Map<Long, float[]> POWER = new ConcurrentHashMap<>();
    static final Map<Long, Float> ANGLE = new ConcurrentHashMap<>();
    public static float speedAt(int x, int y, int z) { return SPEED.getOrDefault(key(x, y, z), 0f); }
    /** Cranks still turning: seconds left by place. Harvesters with ripe crops in reach (they need power only then). */
    static final Map<Long, Float> CRANKED = new ConcurrentHashMap<>();
    static final Set<Long> HARVESTING = ConcurrentHashMap.newKeySet();
    static final Map<Long, Float> REAP = new ConcurrentHashMap<>();
    public static float cranked(int x, int y, int z) { return CRANKED.getOrDefault(key(x, y, z), 0f); }
    public static void wind(int x, int y, int z) { CRANKED.put(key(x, y, z), CRANK_SECONDS); }
    /** v0.1.229 each battery's charge (power-seconds) by place, and what flows in (+) or out (-) of it since the last solve. */
    static final Map<String, Float> CHARGE = new LinkedHashMap<>();
    static final Map<Long, Float> FLOW = new ConcurrentHashMap<>();
    public static float charge(String key) { return CHARGE.getOrDefault(key, 0f); }
    /** Charges or drains a battery over dt by what flows; true when it just filled or ran dry (the networks are worked out again). */
    public static boolean flow(String key, float rate, float dt) {
        float c = CHARGE.getOrDefault(key, 0f), n = Math.max(0f, Math.min(BATTERY_CAPACITY, c + rate * dt));
        if (n > 0) CHARGE.put(key, n); else CHARGE.remove(key);
        return rate > 0 && n >= BATTERY_CAPACITY && c < BATTERY_CAPACITY || rate < 0 && n <= 0 && c > 0;
    }

    /**
     * Works out every network among these places: what joins what (both sides must reach each other), the power the
     * generators give, what the working machines need, and so how fast each network turns.
     */
    public static void solve(World w, Collection<int[]> places, float weather) {
        FLOW.clear();
        Map<Long, int[]> at = new HashMap<>();
        for (int[] p : places) { int f = w.flat(p[0], p[1], p[2]); if (owns(f)) at.put(key(p[0], p[1], p[2]), new int[]{p[0], p[1], p[2], f, w.meta(p[0], p[1], p[2])}); }
        Set<Long> seen = new HashSet<>();
        Map<Long, Float> speed = new HashMap<>(); Map<Long, float[]> power = new HashMap<>();
        for (Map.Entry<Long, int[]> e : at.entrySet()) {
            if (seen.contains(e.getKey()) || !carries(e.getValue()[3])) continue;
            List<int[]> net = new ArrayList<>(); List<int[]> machines = new ArrayList<>();
            ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(e.getValue()); seen.add(e.getKey());
            while (!q.isEmpty()) {
                int[] c = q.poll(); net.add(c);
                if (isMachine(c[3])) { machines.add(c); continue; }   /* machines take power; they don't pass it on */
                for (int[] d : SIDES) {
                    if (!reaches(c[3], c[4], d[0], d[1], d[2])) continue;
                    long k = key(c[0] + d[0], c[1] + d[1], c[2] + d[2]);
                    int[] n = at.get(k);
                    if (n == null || seen.contains(k) || !reaches(n[3], n[4], -d[0], -d[1], -d[2])) continue;
                    seen.add(k); q.add(n);
                }
            }
            float supply = 0, demand = 0;
            for (int[] c : net) if (isGenerator(c[3])) supply += output(w, c[3], c[4], c[0], c[1], c[2], weather); else if (c[3] == BELT || c[3] == SORTER || c[3] == ELEVATOR) demand += BELT_LOAD; else if (c[3] == JUNCTION || c[3] == TRIP) demand += BELT_LOAD; else if (c[3] == BELT_GATE) demand += BELT_LOAD; else if (c[3] == BELT_FORK) demand += BELT_LOAD;
            for (int[] c : machines) if (c[3] == BELLOWS ? true : c[3] == WINCH || c[3] == TURNTABLE || c[3] == STOP ? true : c[3] == BENCH ? BENCHES.containsKey(MarshintineStorage.chestKey(c[0], c[1], c[2])) : c[3] == BREAKER ? !BREAKER_IDLE.contains(key(c[0], c[1], c[2])) : c[3] == SETTER ? !SETTER_IDLE.contains(key(c[0], c[1], c[2])) : c[3] == GLEANER ? !GLEANER_IDLE.contains(key(c[0], c[1], c[2])) : c[3] == FELLER ? !FELLER_IDLE.contains(key(c[0], c[1], c[2])) : c[3] == DELVER ? delving(MarshintineStorage.chestKey(c[0], c[1], c[2])) : c[3] == FAN ? true : c[3] == BORE ? boring(MarshintineStorage.chestKey(c[0], c[1], c[2])) : c[3] == HARVESTER ? HARVESTING.contains(key(c[0], c[1], c[2])) : working(c[3], BOXES.get(MarshintineStorage.chestKey(c[0], c[1], c[2])))) demand += load(c[3]);
            float gen = supply;
            for (int[] c : net) { if (c[3] != BATTERY) continue; long k = key(c[0], c[1], c[2]); String bk = MarshintineStorage.chestKey(c[0], c[1], c[2]);   /* v0.1.229 batteries even it out */
                float have = CHARGE.getOrDefault(bk, 0f);
                if (demand > supply && have > 0) { float give = Math.min(BATTERY_RATE, demand - supply); supply += give; FLOW.put(k, -give); }
                else if (gen > demand && have < BATTERY_CAPACITY) { float take = Math.min(BATTERY_RATE, gen - demand); gen -= take; FLOW.put(k, take); }
                else FLOW.put(k, 0f); }
            float s = supply <= 0 ? 0f : demand <= 0 ? 1f : Math.min(1f, supply / demand);
            for (int[] c : net) { long k = key(c[0], c[1], c[2]); speed.put(k, s); power.put(k, new float[]{supply, demand}); }
        }
        SPEED.keySet().retainAll(at.keySet()); POWER.keySet().retainAll(at.keySet());
        for (Long k : at.keySet()) { SPEED.put(k, speed.getOrDefault(k, 0f)); POWER.put(k, power.getOrDefault(k, new float[2])); }
    }
    static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF); }

    // ---- the mesher notes where they are (drawn each frame, turning) --------------------------------------------------
    static final Map<Long, int[]> FOUND = new ConcurrentHashMap<>();
    static final ThreadLocal<int[]> BUF = ThreadLocal.withInitial(() -> new int[0]);
    static final ThreadLocal<Integer> COUNT = ThreadLocal.withInitial(() -> 0);
    public static void begin() { COUNT.set(0); }
    public static void found(int x, int y, int z, int id, int meta) {
        int n = COUNT.get(); int[] b = BUF.get();
        if (b.length < (n + 1) * 5) { b = Arrays.copyOf(b, Math.max(40, b.length * 2)); BUF.set(b); }
        b[n * 5] = x; b[n * 5 + 1] = y; b[n * 5 + 2] = z; b[n * 5 + 3] = id; b[n * 5 + 4] = meta;
        COUNT.set(n + 1);
    }
    public static void publish(int baseWx, int baseWz, int yBase) { publish(baseWx, baseWz, yBase, 16); }
    /**
     * Maintenance 2027-01-02: a column's band starts at the lowest section in use round it, so a machine meshed again
     * after a neighbour loaded or someone dug lower came under a second key: it was ticked twice a frame (twice the
     * speed) and drawn twice, and once broken its old copy stayed drawn. Older overlapping bands of the column go now.
     */
    public static void publish(int baseWx, int baseWz, int yBase, int yCount) {
        MarshintineSwingLanterns.replaceBand(FOUND, BANDS, MarshintineSwingLanterns.sectionKey(baseWx, baseWz, yBase), baseWx, baseWz, yBase, yCount, BUF.get(), COUNT.get());
    }
    static final Map<Long, int[]> BANDS = new ConcurrentHashMap<>();
    /** Every industry block found, once each (maintenance 2027-01-02: never twice, whatever the bands). */
    static List<int[]> places() {
        List<int[]> l = new ArrayList<>(); Set<Long> seen = new HashSet<>();
        for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) if (seen.add(key(a[i], a[i + 1], a[i + 2]))) l.add(new int[]{a[i], a[i + 1], a[i + 2]});
        return l;
    }

    // ---- the game -----------------------------------------------------------------------------------------------------
    static float solveT;
    static World of(MarshintineGameApp app) {
        InfiniteChunkWorld cw = app.chunkWorld;
        return new World() {
            public int flat(int x, int y, int z) { return cw.getFlatIfLoaded(x, y, z); }
            public int meta(int x, int y, int z) { return cw.getMeta(x, y, z); }
            public int block(int x, int y, int z) { return cw.getBlockIfLoaded(x, y, z) & 0xFF; }
            public int fluidLevel(int x, int y, int z) { return cw.getFluidLevel(x, y, z); }
            public boolean loaded(int x, int z) { return cw.loadedAt(x, z); }
        };
    }
    /** Sunlight on the panels: by the time of day (none at night), less in rain, least in a storm. */
    static float sunlight(MarshintineGameApp app) {
        float day = (float) Math.max(0, Math.min(1, Math.cos(app.worldTime * Math.PI * 2.0) * 1.4 + 0.2));
        float wet = MarshintineVolumetricClouds.forceStorm ? 0.2f : app.weather.current == WeatherSystem.Weather.RAIN ? 0.4f : 1f;
        return day * wet;
    }
    static float weather(MarshintineGameApp app) {
        if (MarshintineVolumetricClouds.forceStorm) return 1.8f;
        return app.weather.current == WeatherSystem.Weather.RAIN ? 1.4f : 1f;
    }

    /** Once a frame: the networks (twice a second), the machines' work, chests above and below, and the turning. */
    static void tick(MarshintineGameApp app, float dt) {
        if (app.chunkWorld == null) return;
        World w = of(app);
        NETS.clear();   /* v0.1.228 networks are looked up afresh each frame */
        GAUGE_LEVEL = NEXT_GAUGE; NEXT_GAUGE = new ConcurrentHashMap<>();   /* v0.1.238 last frame's gauges are what the wires see */
        DECKS.values().removeIf(d -> !d.seen); for (Deck d : DECKS.values()) { d.seen = false; d.dx = d.dy = d.dz = 0; }   /* v0.1.235 a deck goes when its stops do */
        sun = sunlight(app);   /* v0.1.229 */
        MarshintineKilns.industryWorld = app.chunkWorld;   /* v0.1.230 */
        belts(app, dt); if (!PENDING.isEmpty()) { app.drops.addAll(PENDING); PENDING.clear(); }   /* v0.1.225 */
        for (Iterator<Map.Entry<Long, Float>> it = CRANKED.entrySet().iterator(); it.hasNext(); ) { Map.Entry<Long, Float> e = it.next(); float t = e.getValue() - dt; if (t <= 0) { it.remove(); solveT = 0f; } else e.setValue(t); }
        if ((solveT -= dt) <= 0f) { solveT = 0.5f; solve(w, places(), weather(app)); }
        for (int[] p : places()) {
            int f = w.flat(p[0], p[1], p[2]); long k = key(p[0], p[1], p[2]);
            float s = SPEED.getOrDefault(k, 0f);
            if (s > 0) ANGLE.merge(k, dt * TURN_DEG * s, (a, b) -> (a + b) % 360f);
            if (f == VAULT) { vaultTick(app, p[0], p[1], p[2], dt); continue; }   /* v0.1.228 */
            if (f == BATTERY) { if (flow(MarshintineStorage.chestKey(p[0], p[1], p[2]), FLOW.getOrDefault(k, 0f), dt)) solveT = 0f; continue; }   /* v0.1.229 */
            if (f == BIOGEN) {   /* v0.1.229 fed like a machine, burning down */
                String gk = MarshintineStorage.chestKey(p[0], p[1], p[2]); Box gb = box(gk);
                feedFromAbove(app, f, gb, p[0], p[1], p[2]);
                boolean was = gb.done > 0; burn(gb, dt);
                if (was != gb.done > 0) solveT = 0f;
                if (gb.done > 0 && app.worldRng.nextInt(30) == 0) MarshintineParticles.WORLD.campfire(p[0], p[1] + 1, p[2], 0.2f);
                if (gb.empty()) BOXES.remove(gk);
                continue;
            }
            if (f == CLUTCH) { clutchTick(app, p[0], p[1], p[2]); continue; }   /* v0.1.239 */
            if (f == GAUGE) { int lv = gaugeLevel(app, p[0], p[1], p[2]); if (lv > 0) NEXT_GAUGE.put(key(p[0], p[1], p[2]), lv); continue; }   /* v0.1.238 */
            if (f == RAIN_BARREL) { barrelTick(app, p[0], p[1], p[2], dt); continue; }   /* v0.1.258 */
            if (f == CHEESE_PRESS) { pressCheese(BOXES.get(MarshintineStorage.chestKey(p[0], p[1], p[2])), dt); continue; }   /* v0.1.269 */
            if (f == CHUTE) { chuteTick(app, p[0], p[1], p[2], dt); if (!PENDING.isEmpty()) { app.drops.addAll(PENDING); PENDING.clear(); } continue; }   /* v0.1.225 (v0.1.241: before the machines-only line, as a chute isn't a machine; it was never reached) */
            if (!isMachine(f)) continue;
            if (f == HARVESTER) { harvest(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.223 */
            if (f == BORE) { boreTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.224 */
            if (f == DELVER) { delveTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.227 */
            if (f == TURNTABLE) { turntableTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.234 */
            if (f == STOP) { stopTick(app, p[0], p[1], p[2], dt); continue; }   /* v0.1.235 */
            if (f == BREAKER) { breakerTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.240 */
            if (f == SETTER) { setterTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.241 */
            if (f == GLEANER) { gleanerTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.242 */
            if (f == FELLER) { fellerTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.264 */
            if (f == CHURN) { churnTick(app, p[0], p[1], p[2], s, dt); continue; }   /* v0.1.268 */
            if (f == BENCH) { benchTick(app, p[0], p[1], p[2], s, dt); if (!PENDING.isEmpty()) { app.drops.addAll(PENDING); PENDING.clear(); } continue; }   /* v0.1.237 */
            if (f == BELLOWS || f == WINCH) continue;   /* v0.1.230 its kiln asks how hard it blows (v0.1.233 and the player asks the winch) */
            if (f == FAN) { fanTick(app, p[0], p[1], p[2], s, dt); if (!PENDING.isEmpty()) { app.drops.addAll(PENDING); PENDING.clear(); } continue; }   /* v0.1.226 */
            String ck = MarshintineStorage.chestKey(p[0], p[1], p[2]);
            Box b = box(ck);
            feedFromAbove(app, f, b, p[0], p[1], p[2]);
            if (f == VAT) dyeFromAbove(app, b, p[0], p[1], p[2]);   /* v0.1.232 */
            if (step(f, b, s, dt)) SoundEngine.playBlock(f == SAW || f == PRESS ? PLANKS : f == GRINDER ? GRAVEL : 171, true);
            emptyBelow(app, b, p[0], p[1], p[2]);
            if (b.empty()) BOXES.remove(ck);
        }
    }
    static void feedFromAbove(MarshintineGameApp app, int machine, Box b, int x, int y, int z) {
        if (b.inCount >= CAPACITY || !MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF)) return;
        String ck = MarshintineStorage.chestKey(x, y + 1, z);
        int[] ids = app.menu.chestIds.get(ck), counts = app.menu.chestCounts.get(ck);
        if (ids == null || counts == null) return;
        for (int i = 0; i < ids.length; i++) {
            if (counts[i] <= 0 || work(machine, ids[i]) == null || b.inCount > 0 && b.in != ids[i]) continue;
            b.in = ids[i]; b.inCount++; counts[i]--; if (counts[i] <= 0) { counts[i] = 0; ids[i] = 0; }
            if (app.social != null) app.social.containerChanged(ck);
            return;
        }
    }
    static void emptyBelow(MarshintineGameApp app, Box b, int x, int y, int z) {
        if (b.outCount <= 0 || !MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y - 1, z) & 0xFF)) return;
        String ck = MarshintineStorage.chestKey(x, y - 1, z);
        int[] ids = app.menu.chestIds.computeIfAbsent(ck, kk -> new int[27]), counts = app.menu.chestCounts.computeIfAbsent(ck, kk -> new int[27]);
        int stack = Math.max(1, MarshintineItemRegistry.maxStack(b.out));
        boolean moved = false;
        for (int i = 0; i < ids.length && b.outCount > 0; i++) {
            if (counts[i] > 0 && ids[i] != b.out) continue;
            int n = Math.min(b.outCount, stack - counts[i]); if (n <= 0) continue;
            ids[i] = b.out; counts[i] += n; b.outCount -= n; moved = true;
        }
        if (b.outCount <= 0) { b.outCount = 0; b.out = 0; }
        if (moved && app.social != null) app.social.containerChanged(ck);
    }

    /** Places the held industry block: an axle along the face clicked, anything else facing the player. */
    static boolean place(MarshintineGameApp app, int id) {
        int[] t = app.targetBlock, p = app.placeBlock;
        if (t == null || p == null) return false;
        InfiniteChunkWorld cw = app.chunkWorld;
        if (p[1] < InfiniteChunkWorld.MIN_Y || p[1] >= InfiniteChunkWorld.MAX_Y || cw.getBlockIfLoaded(p[0], p[1], p[2]) != 0 && !water(cw.getBlockIfLoaded(p[0], p[1], p[2]) & 0xFF)) return true;
        if (app.collidesBoxAt(p[0], p[1], p[2])) return true;
        int dx = t[0] - p[0], dy = t[1] - p[1], dz = t[2] - p[2];
        int meta = id == AXLE || id == CLUTCH ? (dx != 0 ? 0 : dy != 0 ? 1 : 2) : MarshintineBlockStates.facingFromYaw(app.yaw) & 3;   /* (v0.1.239 a clutch lies like an axle) */
        cw.setBlockId(p[0], p[1], p[2], id); cw.setMeta(p[0], p[1], p[2], meta);
        if (id == SORTER) SORTS.remove(MarshintineStorage.chestKey(p[0], p[1], p[2]));   /* v0.1.236 a new gate starts empty */
        if (id == BENCH) BENCHES.remove(MarshintineStorage.chestKey(p[0], p[1], p[2]));   /* v0.1.237 and a new bench knows no recipe */
        if (id == SORTER) shareSort(app, MarshintineStorage.chestKey(p[0], p[1], p[2]));   /* v0.1.246 and co-op hears it */
        if (id == BENCH) shareBench(app, MarshintineStorage.chestKey(p[0], p[1], p[2]));
        if (app.net != null) app.net.sendBlock(p[0], p[1], p[2], id);
        app.consumeHeld(); SoundEngine.playBlock(id, false); app.swingTimer = 1f; solveT = 0f;
        return true;
    }

    /** Uses a machine (load it, take its work, or hear how it's doing) or any other part (how much power is about). */
    static void use(MarshintineGameApp app, int flat, int x, int y, int z) {
        String ck = MarshintineStorage.chestKey(x, y, z);
        int held = app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] & 0xFFFF : 0;
        float[] pw = POWER.getOrDefault(key(x, y, z), new float[2]); float sp = speedAt(x, y, z);
        String power = sp <= 0 ? "NO POWER" : Math.round(sp * 100) + "% SPEED (" + fmt(pw[0]) + " POWER, " + fmt(pw[1]) + " NEEDED)";
        if (flat == CRANK) {   /* v0.1.223 wind it */
            wind(x, y, z); solveT = 0f; app.hungerState.addExhaustion(0.4f); SoundEngine.playBlock(PLANKS, false);
            app.chat.addMessage("YOU WIND THE CRANK: " + fmt(CRANK_POWER) + " POWER FOR " + fmt(CRANK_SECONDS) + " SECONDS");
            return;
        }
        if (flat == BORE) { app.chat.addMessage(describe(BORES.get(ck), power)); return; }   /* v0.1.224 */
        if (flat == DELVER) { app.chat.addMessage(describeDelve(DELVES.get(ck), y, power)); return; }   /* v0.1.227 */
        if (flat == RAIN_BARREL) { useBarrel(app, held, x, y, z); return; }   /* v0.1.258 */
        if (flat == NEST_BOX) { useNest(app, ck); return; }   /* v0.1.263 */
        if (flat == CHURN) { useChurn(app, held, ck, power); return; }   /* v0.1.268 */
        if (flat == CHEESE_PRESS) { useCheesePress(app, held, ck); return; }   /* v0.1.269 */
        if (flat == FELLER) { app.chat.addMessage(describeFeller(FELL.get(key(x, y, z)), FELLER_IDLE.contains(key(x, y, z)), power)); return; }   /* v0.1.264 */
        if (flat == SCARECROW) { app.chat.addMessage("THE SCARECROW: HUNGRY HARES WON'T RAID CROPS WITHIN " + SCARE_REACH + " BLOCKS OF IT"); return; }   /* v0.1.261 */
        if (flat == BELT_FORK) { app.chat.addMessage("THE BELT FORK: WHAT COMES ON TO IT GOES STRAIGHT ON AND OFF TO ITS RIGHT IN TURN, SO ONE LINE FEEDS TWO (" + power + ")"); return; }   /* v0.1.252 */
        if (flat == BELT_GATE) { app.chat.addMessage("THE BELT GATE: " + (gateShut(app.chunkWorld, x, y, z) ? "MARSHDUST POWERS IT: THE BAR IS DOWN AND THINGS WAIT ON IT" : "NO POWER: THE BAR IS UP AND THINGS GO ON. POWER IT WITH MARSHDUST (A CHEST GAUGE OR BELT TRIP WILL DO) TO HOLD THEM") + " (" + power + ")"); return; }   /* v0.1.251 */
        if (flat == TRIP) { app.chat.addMessage("THE BELT TRIP: " + (gaugeAt(x, y, z) > 0 ? "SOMETHING IS ON IT: MARSHDUST BESIDE IT HAS A FULL SIGNAL" : "NOTHING ON IT. WHILE SOMETHING RIDES OVER IT, MARSHDUST WIRE BESIDE IT GETS A FULL SIGNAL") + " (" + power + ")"); return; }   /* v0.1.245 */
        if (flat == JUNCTION) { app.chat.addMessage("THE BELT CROSSING: THINGS GO STRAIGHT ON THE WAY THEY CAME IN, SO TWO BELT LINES PASS THROUGH EACH OTHER. WHAT'S SET STRAIGHT ONTO IT GOES " + dirName(app.chunkWorld.getMeta(x, y, z)) + " (" + power + ")"); return; }   /* v0.1.244 */
        if (flat == ELEVATOR) { int ty = elevatorTop(of(app), x, y, z); app.chat.addMessage("THE BUCKET ELEVATOR: " + (ty - y + 1) + " BLOCKS OF COLUMN FROM HERE UP, OUT OF THE TOP ONE'S FRONT. " + (sp <= 0 ? "STILL: IT TURNS WITH AN AXLE OR HOUSING BESIDE ANY OF ITS BLOCKS" : "RUNNING") + " (" + power + ")"); return; }   /* v0.1.243 */
        if (flat == GLEANER) { int n = 0; for (MarshintineGameApp.ItemDrop d : app.drops) if (gleanable(app, d, x, y, z)) n++; app.chat.addMessage("THE GLEANER: " + (n == 0 ? "NOTHING LYING WITHIN " + GLEAN_REACH + " BLOCKS" : n + (n == 1 ? " THING" : " THINGS") + " LYING WITHIN " + GLEAN_REACH + " BLOCKS FOR A CHEST BESIDE IT") + " (" + power + ")"); return; }   /* v0.1.242 */
        if (flat == SETTER) { int[] f = front(app.chunkWorld.getMeta(x, y, z)); int nx = blockBeside(app, x, y, z, f, false); boolean open = frontOpen(app, x + f[0], y, z + f[1]);   /* v0.1.241 */
            app.chat.addMessage("THE BLOCK SETTER: " + (!open ? "THE SPACE IN FRONT OF IT IS TAKEN" : nx <= 0 ? "NO SOLID BLOCKS IN A CHEST BESIDE IT" : "SETTING " + itemName(nx) + " IN FRONT OF IT, ONE EVERY " + fmt(SET_SECONDS) + " SECONDS AT FULL SPEED") + " (" + power + ")"); return; }
        if (flat == BREAKER) { int[] f = front(app.chunkWorld.getMeta(x, y, z)); int tid = app.chunkWorld.getBlockIfLoaded(x + f[0], y, z + f[1]) & 0xFF; int why = breakable(digOf(app, x, y, z), x + f[0], y, z + f[1]);   /* v0.1.240 */
            app.chat.addMessage("THE ROCK BREAKER: " + (why == BREAK_OK ? "BREAKING THE " + itemName(tid) + " IN FRONT OF IT, ONE EVERY " + fmt(Math.round(breakSeconds(tid) * 10) / 10f) + " SECONDS AT FULL SPEED, INTO A CHEST BESIDE IT" : BREAK_WHY[why]) + " (" + power + ")"); return; }
        if (flat == CLUTCH) { boolean off = (app.chunkWorld.getMeta(x, y, z) & CLUTCH_OFF) != 0; app.chat.addMessage("THE SHAFT CLUTCH: " + (off ? "LET GO BY MARSHDUST: THE SHAFT BEYOND IS STILL" : "ENGAGED: IT PASSES THE TURNING ON. POWER IT WITH MARSHDUST TO LET GO") + " (" + power + ")"); return; }   /* v0.1.239 */
        if (flat == GAUGE) { int[] f = front(app.chunkWorld.getMeta(x, y, z)); float fill = fillOf(app, x + f[0], y, z + f[1]); app.chat.addMessage("THE CHEST GAUGE: " + (fill < 0 ? "IT READS NOTHING. SET IT AGAINST A CHEST OR A MACHINE" : Math.round(fill * 100) + "% FULL, A SIGNAL OF " + level(fill))); return; }   /* v0.1.238 */
        if (flat == BENCH) {   /* v0.1.237 learn a recipe from the chest above, clear it, or say what it makes */
            int[] r = BENCHES.get(ck);
            if (held > 0) {
                String ak = MarshintineStorage.chestKey(x, y + 1, z);
                int[] ids = app.menu.chestIds.get(ak), counts = app.menu.chestCounts.get(ak);
                if (!MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF) || ids == null || counts == null) { app.chat.addMessage("THE MILLWRIGHT'S BENCH: SET A CHEST ON TOP, LAY THE RECIPE FOR " + itemName(held) + " OUT IN ITS TOP-LEFT AS ON A CRAFTING TABLE, THEN USE THE BENCH HOLDING ONE"); return; }
                int[] l = layoutRecipe(ids, held, BetaMenuSystem::probeRecipe);
                if (l == null) l = learn(MarshintineRecipeGuide.totals(ids, counts), held, BetaMenuSystem::probeRecipe);
                if (l == null) { app.chat.addMessage("THE MILLWRIGHT'S BENCH: IT CAN'T WORK OUT HOW TO MAKE " + itemName(held) + ". LAY THE RECIPE OUT IN THE TOP-LEFT OF THE CHEST ON TOP, AS ON A CRAFTING TABLE"); return; }
                BENCHES.put(ck, l); shareBench(app, ck); solveT = 0f; SoundEngine.playBlock(PLANKS, false);
                app.chat.addMessage("THE MILLWRIGHT'S BENCH: IT WILL MAKE " + l[10] + " " + itemName(l[9]) + " FROM " + needsText(l));
                return;
            }
            if (MarshintineStaging.sneaking && r != null) { BENCHES.remove(ck); shareBench(app, ck); solveT = 0f; app.chat.addMessage("THE MILLWRIGHT'S BENCH: IT HAS FORGOTTEN ITS RECIPE"); return; }
            app.chat.addMessage("THE MILLWRIGHT'S BENCH: " + (r == null ? "NO RECIPE. LAY ONE OUT IN THE TOP-LEFT OF THE CHEST ON TOP, AS ON A CRAFTING TABLE, THEN USE THE BENCH HOLDING ONE OF WHAT IT MAKES" : "MAKING " + r[10] + " " + itemName(r[9]) + " FROM " + needsText(r) + " EVERY " + fmt(BENCH_SECONDS) + " SECONDS AT FULL SPEED. SNEAK AND USE IT EMPTY-HANDED TO CLEAR IT") + " (" + power + ")");
            return;
        }
        if (flat == SORTER) {   /* v0.1.236 set what it sorts out, or clear it */
            int had = SORTS.getOrDefault(ck, 0);
            if (held > 0 && !BetaMenuSystem.tagged(held)) { SORTS.put(ck, held); shareSort(app, ck); app.chat.addMessage("THE SORTING GATE: SORTING OUT " + itemName(held) + ". THOSE TURN OFF TO ITS RIGHT, EVERYTHING ELSE CARRIES ON"); SoundEngine.playBlock(PLANKS, false); return; }
            if (MarshintineStaging.sneaking && had > 0) { SORTS.remove(ck); shareSort(app, ck); app.chat.addMessage("THE SORTING GATE: SORTING NOTHING NOW. EVERYTHING CARRIES STRAIGHT ON"); return; }
            app.chat.addMessage("THE SORTING GATE: " + (had > 0 ? "SORTING OUT " + itemName(had) + " TO ITS RIGHT. SNEAK AND USE IT EMPTY-HANDED TO CLEAR IT" : "SORTING NOTHING. USE IT HOLDING SOMETHING TO SORT THAT OUT") + " (" + power + ")");
            return;
        }
        if (flat == STOP) { int[] pr = partner(of(app), x, y, z, app.chunkWorld.getMeta(x, y, z)); app.chat.addMessage("THE PLATFORM STOP: " + (pr == null ? "NO OTHER STOP. FACE ANOTHER ONE ACROSS OPEN SPACE ON THIS LEVEL (UP TO " + PLATFORM_REACH + " BLOCKS), OR SET ONE STRAIGHT ABOVE" : (pr[4] == 1 ? "A LIFT TO THE STOP " : "A PLATFORM TO THE STOP ") + (Math.abs(pr[0] - x) + Math.abs(pr[1] - y) + Math.abs(pr[2] - z)) + " BLOCKS AWAY" + (sp <= 0 ? ", STILL" : "")) + " (" + power + ")"); return; }   /* v0.1.235 */
        if (flat == TURNTABLE) { int on = app.chunkWorld.getFlatIfLoaded(x, y + 1, z); app.chat.addMessage("THE TURNTABLE: " + (sp <= 0 ? "STILL" : turns(on) ? "TURNING THE " + itemName(on) + " ON IT A QUARTER TURN EVERY " + fmt(Math.round(TURN_SECONDS / Math.max(0.05f, sp) * 10) / 10f) + " SECONDS" : "TURNING. SET A BELT, FAN OR BELLOWS ON IT AND IT TURNS THAT TOO") + " (" + power + ")"); return; }   /* v0.1.234 */
        if (flat == WINCH) { int d = shaftDepth(of(app), x, y, z); app.chat.addMessage("THE LIFT WINCH: " + (d <= 0 ? "ITS SHAFT IS BLOCKED: IT NEEDS OPEN AIR UNDER IT" : d + " BLOCKS OF SHAFT UNDER IT") + (sp <= 0 ? ". IT NEEDS POWER" : ". STAND IN ITS SHAFT: JUMP TO GO UP, SNEAK TO GO DOWN") + " (" + power + ")"); return; }   /* v0.1.233 */
        if (flat == BELLOWS) { float bo = 1f + Math.min(1f, sp); boolean kiln = false; for (int[] d : BESIDE) if (MarshintineKilns.isKiln(app.chunkWorld.getBlockIfLoaded(x + d[0], y + d[1], z + d[2]) & 0xFF)) kiln = true;
            app.chat.addMessage("THE BELLOWS: " + (sp <= 0 ? "STILL (" + power + ")" : kiln ? "BLOWING THE KILN BESIDE IT " + fmt(Math.round(bo * 10) / 10f) + " TIMES AS HOT, " + power : "BLOWING, BUT THERE'S NO KILN BESIDE IT")); return; }   /* v0.1.230 */
        if (flat == BATTERY) { app.chat.addMessage(batteryText(ck, FLOW.getOrDefault(key(x, y, z), 0f))); return; }   /* v0.1.229 */
        if (flat == SOLAR) { float o = output(of(app), SOLAR, 0, x, y, z, 1f); app.chat.addMessage("THE SOLAR PANEL: " + (o <= 0 ? (sun <= 0.01f ? "NO SUN" : "IT NEEDS OPEN SKY ABOVE IT") : fmt(Math.round(o * 10) / 10f) + " POWER") + " (" + power + ")"); return; }
        if (flat == TURBINE && sp <= 0) { app.chat.addMessage("THE WIND TURBINE ISN'T TURNING: ITS BLADES NEED A SEVEN-BLOCK DISC OF OPEN AIR IN FRONT"); return; }
        if (flat == BIOGEN) {
            Box gb = box(ck);
            if (held != 0 && burnSeconds(held) > 0 && (gb.inCount == 0 || gb.in == held)) {
                int n = Math.min(app.menu.invCounts[app.selectedSlot], CAPACITY - gb.inCount);
                if (n > 0) { gb.in = held; gb.inCount += n; if (!app.creative) { app.menu.invCounts[app.selectedSlot] -= n; if (app.menu.invCounts[app.selectedSlot] <= 0) { app.menu.invCounts[app.selectedSlot] = 0; app.menu.invIds[app.selectedSlot] = 0; app.menu.invTags[app.selectedSlot] = 0; } } }
                app.chat.addMessage("FED " + n + " " + itemName(held) + " TO THE BIOFUEL GENERATOR"); return;
            }
            app.chat.addMessage("THE BIOFUEL GENERATOR: " + (gb.done > 0 ? "BURNING (" + Math.round(gb.done) + " SECONDS LEFT), " + fmt(BIOGEN_POWER) + " POWER" : "COLD") + (gb.inCount > 0 ? ", " + gb.inCount + " " + itemName(gb.in) + " TO BURN" : ". IT BURNS LEAVES, CROP SCRAPS, STICKS, PLANKS, LOGS AND CHARCOAL"));
            return;
        }
        if (flat == VAULT) { useVault(app, ck, held); return; }
        if (flat == FAN) { int[] st = stream(of(app), app.chunkWorld.getMeta(x, y, z), x, y, z); int last = 0; for (int v : st) if (v > 0) last = v; app.chat.addMessage("THE WINNOWING FAN: " + (sp <= 0 ? "STILL (" + power + ")" : "BLOWING " + dirName(app.chunkWorld.getMeta(x, y, z)) + (last == WASH ? " THROUGH WATER: IT WASHES WHAT IT BLOWS" : last == BAKE ? " THROUGH FIRE: IT BAKES WHAT IT BLOWS" : ": NOTHING TO WASH OR BAKE IN ITS WAY") + ", " + power)); return; }   /* v0.1.226 */
        if (flat == BELT) { app.chat.addMessage("THE CONVEYOR BELT: " + (sp <= 0 ? "STILL. IT TURNS WITH AN AXLE OR GEAR HOUSING AT ITS END OR SIDE" : "RUNNING " + dirName(app.chunkWorld.getMeta(x, y, z)) + ", " + power)); return; }   /* v0.1.225 */
        if (flat == CHUTE) { app.chat.addMessage("THE TIMBER CHUTE: IT TAKES WHAT LANDS ON IT AND WHAT A CHEST OR MACHINE ABOVE HOLDS, AND PASSES IT DOWN"); return; }
        if (flat == HARVESTER) {
            app.chat.addMessage("THE CROFT HARVESTER: " + (HARVESTING.contains(key(x, y, z)) ? "RIPE CROPS IN REACH, " + power : "NOTHING RIPE IN ITS 9 BY 9 PATCH (" + power + ")"));
            return;
        }
        if (!isMachine(flat)) {
            String what = flat == WATERWHEEL ? "THE WATERWHEEL" : flat == WINDMILL ? "THE WINDMILL" : flat == HOUSING ? "THE GEAR HOUSING" : "THE AXLE";
            if (sp <= 0 && isGenerator(flat)) app.chat.addMessage(what + " ISN'T TURNING: " + (flat == WATERWHEEL ? "IT NEEDS WATER BESIDE OR UNDER IT" : "ITS SAILS NEED OPEN AIR ROUND THEM"));
            else app.chat.addMessage(what + ": " + power);
            return;
        }
        Box b = box(ck);
        if (flat == VAT && held != 0 && colourant(held)) {   /* v0.1.232 */
            if (!takesDye(b, held)) { app.chat.addMessage(b.dyeLeft >= VAT_DYE_MAX ? "THE MIXING VAT HAS ALL THE DYE IT CAN HOLD" : "THE MIXING VAT HAS " + itemName(b.dye) + " IN IT: ONE DYE AT A TIME"); return; }
            int n = 0; while (n < app.menu.invCounts[app.selectedSlot] && takesDye(b, held)) { addDye(b, held); n++; }
            if (!app.creative) { app.menu.invCounts[app.selectedSlot] -= n; if (app.menu.invCounts[app.selectedSlot] <= 0) { app.menu.invCounts[app.selectedSlot] = 0; app.menu.invIds[app.selectedSlot] = 0; app.menu.invTags[app.selectedSlot] = 0; } }
            app.chat.addMessage("ADDED " + n + " " + itemName(held) + " TO THE MIXING VAT: ENOUGH FOR " + b.dyeLeft + (sp <= 0 ? ". IT NEEDS POWER" : ""));
            solveT = 0f;
            return;
        }
        if (flat == VAT && held == 0 && b.outCount <= 0) { app.chat.addMessage(b.dyeLeft > 0 ? "THE MIXING VAT HOLDS " + itemName(b.dye) + ", ENOUGH FOR " + b.dyeLeft + (b.inCount > 0 ? ", AND " + b.inCount + " " + itemName(b.in) + " TO COLOUR" : ". GIVE IT HEATHER WOOL OR WHITE HARLING") + " (" + power + ")" : "THE MIXING VAT IS EMPTY (" + power + "). GIVE IT HEATHER WOOL OR WHITE HARLING AND A DYE: EACH DYE COLOURS FOUR"); return; }
        String name = flat == MILLSTONE ? "MILLSTONE" : flat == HAMMER ? "TRIP HAMMER" : flat == GRINDER ? "STONE GRINDER" : flat == COMPOSTER ? "COMPOSTER" : flat == PRESS ? "SCREW PRESS" : flat == VAT ? "MIXING VAT" : "SAW BENCH";
        if (held != 0 && work(flat, held) != null) {
            if (b.inCount > 0 && b.in != held) { app.chat.addMessage("THE " + name + " IS WORKING " + itemName(b.in) + ": ONE KIND AT A TIME"); return; }
            int n = Math.min(app.menu.invCounts[app.selectedSlot], CAPACITY - b.inCount);
            if (n <= 0) { app.chat.addMessage("THE " + name + " IS FULL (" + CAPACITY + ")"); return; }
            b.in = held; b.inCount += n;
            if (!app.creative) { app.menu.invCounts[app.selectedSlot] -= n; if (app.menu.invCounts[app.selectedSlot] <= 0) { app.menu.invCounts[app.selectedSlot] = 0; app.menu.invIds[app.selectedSlot] = 0; app.menu.invTags[app.selectedSlot] = 0; } }
            app.chat.addMessage("LOADED " + n + " " + itemName(held) + " INTO THE " + name + (sp <= 0 ? ". IT NEEDS POWER: AN AXLE FROM A WATERWHEEL OR WINDMILL" : ""));
            solveT = 0f;
            return;
        }
        if (b.outCount > 0) { app.menu.giveOrDrop(b.out, b.outCount); app.chat.addMessage("TOOK " + b.outCount + " " + itemName(b.out)); b.outCount = 0; b.out = 0; return; }
        if (b.inCount > 0) { app.chat.addMessage("THE " + name + " IS WORKING " + b.inCount + " " + itemName(b.in) + ": " + power); return; }
        app.chat.addMessage("THE " + name + " IS EMPTY (" + power + "). " + (flat == MILLSTONE ? "IT GRINDS COBBLESTONE, GRAVEL, SANDSTONE AND BONES" : flat == HAMMER ? "IT CRUSHES DEEP COBALT ORE AND ROSE CRYSTAL INTO GRIT" : flat == GRINDER ? "IT ROLLS STONE, COBBLESTONE AND GRAVEL INTO PEBBLES" : flat == COMPOSTER ? "FOUR LEAVES, SEEDS OR CROPS MAKE A BONE MEAL" : flat == PRESS ? "IT PRESSES RAW HIDE, HONEYCOMB, SUGAR REEDS AND ROWAN BERRIES" : flat == VAT ? "IT COLOURS HEATHER WOOL AND WHITE HARLING WITH A DYE" : "IT CUTS LOGS AND PLANKS"));
    }
    static String fmt(float f) { return f == Math.floor(f) ? String.valueOf((int) f) : String.format(Locale.ROOT, "%.1f", f); }
    static String itemName(int id) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); return d == null ? "?" : d.displayName; }

    /** What a broken machine spills: {id, count} pairs (its box is forgotten). */
    public static List<int[]> broken(String key) {
        DELVES.remove(key);   /* v0.1.227 (a Spoil Vault's hoard stays where it stood: set a vault there again to reach it) */
        CHARGE.remove(key);   /* v0.1.229 a broken battery's spin is lost */
        BORES.remove(key);   /* v0.1.224 a rig set down again starts from its own block (it passes the open shaft quickly) */
        Box b = BOXES.remove(key); List<int[]> out = new ArrayList<>();
        if (b == null) return out;
        if (b.inCount > 0 && b.in != 0) out.add(new int[]{b.in, b.inCount});
        if (b.outCount > 0 && b.out != 0) out.add(new int[]{b.out, b.outCount});
        return out;
    }

    /**
     * v0.1.270 forgets every machine's work in hand: progress, stalls and timers kept by place. They're keyed by position
     * alone, so before this a Rock Breaker half through a block, a Feller's felled count or a barrel's rain went on at the
     * same coordinates in the next realm opened. None of it is saved (industry.txt keeps the boxes, bores, delving,
     * batteries, sorts and benches, each reloaded by its own open).
     */
    static void forgetWork() {
        CRANKED.clear(); HARVESTING.clear(); REAP.clear(); FLOW.clear(); DRILL.clear(); CHUTED.clear();
        FELLER_IDLE.clear(); FELL.clear(); BARREL_FILL.clear(); FORK_TURN.clear(); FORKWAY.clear(); HEADING.clear();
        GLEANER_IDLE.clear(); GLEANING.clear(); SETTER_IDLE.clear(); SETTING.clear(); BREAKER_IDLE.clear(); BREAKING.clear();
        DECKS.clear(); TURNED.clear(); LINKED.clear(); synchronized (TREATING) { TREATING.clear(); }
    }
    public static void open(Path realmFolder) {
        BOXES.clear(); SPEED.clear(); POWER.clear(); ANGLE.clear();
        forgetWork();   /* v0.1.270 no machine's half-done work, stall or timer carries from one realm into the next */
        openBores(realmFolder);   /* v0.1.224 */
        openDelving(realmFolder);   /* v0.1.227 */
        openBatteries(realmFolder);   /* v0.1.229 */
        openSorts(realmFolder);   /* v0.1.236 */
        openBenches(realmFolder);   /* v0.1.237 */
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("industry.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 6) continue;
                try {
                    Box b = new Box();
                    b.in = Integer.parseInt(p[1]); b.inCount = clamp(Integer.parseInt(p[2])); b.out = Integer.parseInt(p[3]); b.outCount = clamp(Integer.parseInt(p[4]));
                    float d = Float.parseFloat(p[5]); b.done = Float.isFinite(d) ? Math.max(0f, Math.min(600f, d)) : 0f;   /* v0.1.229 a generator's fire keeps its seconds */
                    if (p.length > 6) b.level = Math.max(0, Math.min(COMPOST_PER_MEAL - 1, Integer.parseInt(p[6])));
                    if (p.length > 8) { int dy = Integer.parseInt(p[7]), dl = Integer.parseInt(p[8]); if (colourant(dy) && dl > 0) { b.dye = dy; b.dyeLeft = Math.min(VAT_DYE_MAX, dl); } }   /* v0.1.232 */
                    if (MarshintineItemRegistry.get(b.in) == null) { b.in = 0; b.inCount = 0; }
                    if (MarshintineItemRegistry.get(b.out) == null) { b.out = 0; b.outCount = 0; }
                    if (!b.empty()) BOXES.put(p[0], b);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static int clamp(int n) { return Math.max(0, Math.min(CAPACITY, n)); }
    public static void save() {
        saveBores();   /* v0.1.224 */
        saveDelving();   /* v0.1.227 */
        saveBatteries();   /* v0.1.229 */
        saveSorts();   /* v0.1.236 */
        saveBenches();   /* v0.1.237 */
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Box> e : BOXES.entrySet()) { Box b = e.getValue(); if (!b.empty()) lines.add(e.getKey() + " " + b.in + " " + b.inCount + " " + b.out + " " + b.outCount + " " + b.done + " " + b.level + " " + b.dye + " " + b.dyeLeft); }
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- the Croft Harvester (v0.1.223) --------------------------------------------------------------------------------
    /** What one ripe crop gives, and what it becomes after (replanted from the harvest when there's a seed in it). */
    public interface Crops {
        /** The crop at a place: {kind code, ripe 0/1}, or null when none. Kind codes: farm kinds 0.., Larder kinds 100... */
        int[] crop(int x, int y, int z);
        /** Cuts it: the harvest (seed for replanting already taken out when it was replanted). */
        List<int[]> cut(int x, int y, int z);
    }
    /** Ripe crops in the patch round a harvester (y - 1 .. y + 1), nearest first. */
    public static List<int[]> ripeAround(Crops c, int x, int y, int z) {
        List<int[]> l = new ArrayList<>();
        for (int dy = -1; dy <= 1; dy++) for (int dx = -REACH; dx <= REACH; dx++) for (int dz = -REACH; dz <= REACH; dz++) {
            int[] k = c.crop(x + dx, y + dy, z + dz);
            if (k != null && k[1] == 1) l.add(new int[]{x + dx, y + dy, z + dz});
        }
        l.sort(Comparator.comparingInt(a -> Math.abs(a[0] - x) + Math.abs(a[2] - z)));
        return l;
    }
    static Crops cropsOf(MarshintineGameApp app) {
        InfiniteChunkWorld w = app.chunkWorld;
        return new Crops() {
            public int[] crop(int x, int y, int z) {
                int flat = w.getFlatIfLoaded(x, y, z);
                if (MarshintineLarder.isCrop(flat)) return new int[]{100 + MarshintineLarder.cropKind(flat), MarshintineLarder.ripe(flat) ? 1 : 0};
                int b = w.getBlockIfLoaded(x, y, z) & 0xFF, m = w.getMeta(x, y, z);
                if (!MarshintineFarm.isCrop(b, m)) return null;
                int k = MarshintineFarm.kind(m);
                if (k == MarshintineFarm.PUMPKIN_STEM || k == MarshintineFarm.MELON_STEM) return null;   /* stems are left to grow their fruit */
                return new int[]{k, MarshintineFarm.age(m) >= MarshintineFarm.RIPE ? 1 : 0};
            }
            public List<int[]> cut(int x, int y, int z) {
                int flat = w.getFlatIfLoaded(x, y, z);
                MarshintineFarm.inDim(w.dimension);
                if (MarshintineLarder.isCrop(flat)) {
                    int k = MarshintineLarder.cropKind(flat);
                    if (MarshintineLarder.regrows(k)) { List<int[]> d = MarshintineLarder.handPick(w, x, y, z, app.worldRng); return d == null ? new ArrayList<>() : d; }
                    int below = w.getMeta(x, y - 1, z);
                    boolean rich = MarshintineFarm.isFarmland(w.getBlockIfLoaded(x, y - 1, z), below) && MarshintineFarm.isRich(below);
                    List<int[]> d = MarshintineLarder.drops(flat, rich, app.worldRng);
                    if (takeSeed(d, MarshintineLarder.seedOf(k))) { w.setBlock(x, y, z, MarshintineLarder.crop(k, 0)); MarshintineFarm.track(x, y, z); } else w.setBlock(x, y, z, 0);
                    return d;
                }
                int m = w.getMeta(x, y, z), k = MarshintineFarm.kind(m);
                int below = w.getMeta(x, y - 1, z);
                List<int[]> d = MarshintineFarm.drops(k, MarshintineFarm.age(m), MarshintineFarm.isRich(below), app.season(), app.worldRng);
                if (takeSeed(d, MarshintineFarm.seedFor(k))) { w.setMeta(x, y, z, MarshintineFarm.cropMeta(k, 0)); MarshintineFarm.track(x, y, z); } else w.setBlock(x, y, z, 0);
                return d;
            }
        };
    }
    /** Takes one seed out of a harvest for replanting; false when there was none. */
    public static boolean takeSeed(List<int[]> d, int seed) {
        for (Iterator<int[]> it = d.iterator(); it.hasNext(); ) { int[] s = it.next(); if (s[0] == seed && s[1] > 0) { if (--s[1] <= 0) it.remove(); return true; } }
        return false;
    }
    static void harvest(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        long k = key(x, y, z);
        Crops c = cropsOf(app);
        List<int[]> ripe = ripeAround(c, x, y, z);
        if (ripe.isEmpty()) { if (HARVESTING.remove(k)) solveT = 0f; return; }
        if (HARVESTING.add(k)) solveT = 0f;
        if (speed <= 0) return;
        float t = REAP.getOrDefault(k, 0f) + dt * speed / HARVEST_SECONDS;
        if (t < 1f) { REAP.put(k, t); return; }
        REAP.put(k, 0f);
        int[] at = ripe.get(0);
        List<int[]> got = c.cut(at[0], at[1], at[2]);
        SoundEngine.playBlock(MarshintineFarm.FLOWER_HOST, true);
        app.net.sendBlock(at[0], at[1], at[2], app.chunkWorld.getFlatIfLoaded(at[0], at[1], at[2]) != 0 ? app.chunkWorld.getFlatIfLoaded(at[0], at[1], at[2]) : app.chunkWorld.getBlockIfLoaded(at[0], at[1], at[2]) & 0xFF);
        for (int[] s : got) if (s[1] > 0) store(app, x, y, z, s[0], s[1]);
    }
    /** Into a chest beside the harvester (any side, below first), or onto the ground on top of it. */
    static void store(MarshintineGameApp app, int x, int y, int z, int id, int n) {
        for (int[] d : new int[][]{{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}}) {
            int cx = x + d[0], cy = y + d[1], cz = z + d[2];
            if (!MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(cx, cy, cz) & 0xFF)) continue;
            String ck = MarshintineStorage.chestKey(cx, cy, cz);
            int[] ids = app.menu.chestIds.computeIfAbsent(ck, kk -> new int[27]), counts = app.menu.chestCounts.computeIfAbsent(ck, kk -> new int[27]);
            int stack = Math.max(1, MarshintineItemRegistry.maxStack(id));
            for (int i = 0; i < ids.length && n > 0; i++) {
                if (counts[i] > 0 && ids[i] != id) continue;
                int m = Math.min(n, stack - counts[i]); if (m <= 0) continue;
                ids[i] = id; counts[i] += m; n -= m;
            }
            if (app.social != null) app.social.containerChanged(ck);
            if (n <= 0) return;
        }
        for (int i = 0; i < n; i++) app.drops.add(new MarshintineGameApp.ItemDrop(id, x + 0.5, y + 1.1, z + 0.5));
    }

    // ---- the Bore Rig (v0.1.224) ---------------------------------------------------------------------------------------
    /** One rig's progress: how deep its shaft is, how far through the current layer's ores it has looked, and why it stopped. */
    public static final class Bore { public int depth, scan, ores, stop; public boolean waiting; }
    public static final int GOING = 0, STOP_WATER = 1, STOP_LAVA = 2, STOP_ROCK = 3, STOP_BUILT = 4, STOP_DEEP = 5;
    static final String[] STOPS = {"", "IT HIT WATER", "IT HIT LAVA", "IT HIT ROCK IT CAN'T BORE", "SOMETHING BUILT IS IN ITS WAY", "IT HAS BORED AS DEEP AS IT CAN"};
    static final Map<String, Bore> BORES = new LinkedHashMap<>();
    static final Map<Long, Float> DRILL = new ConcurrentHashMap<>();
    static Path boreFile;
    public static Bore bore(String key) { return BORES.computeIfAbsent(key, k -> new Bore()); }
    /** Whether a rig wants power: still boring and not waiting on its chest. */
    static boolean boring(String key) { Bore b = BORES.get(key); return b == null || b.stop == GOING && !b.waiting; }

    /** What the rig sees and does in the world. */
    public interface Dig {
        int block(int x, int y, int z);
        int flat(int x, int y, int z);
        boolean loaded(int x, int z);
        /** 0 none, 1 water, 2 lava. */
        int fluid(int x, int y, int z);
        boolean ore(int id);
        /** Can't be bored: unbreakable rock, bedrock, a protected drive, below the world. */
        boolean hard(int id, int x, int y, int z);
        /** Something built that it mustn't dig: a chest or other container. */
        boolean built(int id);
        List<int[]> drops(int id, int x, int y, int z);
        boolean room(List<int[]> stacks);
        void store(List<int[]> stacks);
        void set(int x, int y, int z, int id);
        int minY();
    }
    /** What one turn of work did. */
    public static final int WAITED = 0, DUG = 1, STOPPED = -1;
    /**
     * One turn of the rig at (x, y, z): the next ore on its layer, else the next block of its shaft. Looking over stone
     * and passing through open shaft cost nothing; only digging does. Returns DUG, WAITED (its chest is full, or the
     * ground isn't loaded) or STOPPED.
     */
    public static int bore(Dig d, Bore b, int x, int y, int z) {
        if (b.stop != GOING) return STOPPED;
        int side = 2 * BORE_RADIUS + 1;
        for (int budget = 0; budget < 4000; budget++) {
            if (b.depth >= 1 && b.scan < side * side) {   /* this layer's ores */
                int i = b.scan, dx = i % side - BORE_RADIUS, dz = i / side - BORE_RADIUS, ly = y - b.depth;
                if (dx == 0 && dz == 0) { b.scan++; continue; }
                int bx = x + dx, bz = z + dz;
                if (!d.loaded(bx, bz)) { b.waiting = true; return WAITED; }
                int id = d.block(bx, ly, bz);
                if (d.flat(bx, ly, bz) == 0 && d.ore(id) && !d.hard(id, bx, ly, bz)) {
                    List<int[]> got = d.drops(id, bx, ly, bz);
                    if (!d.room(got)) { b.waiting = true; return WAITED; }
                    d.set(bx, ly, bz, COBBLE); d.store(got); b.scan++; b.ores++; b.waiting = false;
                    return DUG;
                }
                b.scan++;
                continue;
            }
            if (b.depth >= BORE_DEPTH) return stop(b, STOP_DEEP);
            int ty = y - b.depth - 1;
            if (ty < d.minY()) return stop(b, STOP_DEEP);
            if (!d.loaded(x, z)) { b.waiting = true; return WAITED; }
            int fl = d.fluid(x, ty, z);
            if (fl == 1) return stop(b, STOP_WATER);
            if (fl == 2) return stop(b, STOP_LAVA);
            int id = d.block(x, ty, z);
            if (d.flat(x, ty, z) != 0 || d.built(id)) return stop(b, STOP_BUILT);
            if (id != 0 && d.hard(id, x, ty, z)) return stop(b, STOP_ROCK);
            if (id == 0) { b.depth++; b.scan = 0; continue; }   /* open shaft or a cave: on down */
            List<int[]> got = d.drops(id, x, ty, z);
            if (!d.room(got)) { b.waiting = true; return WAITED; }
            d.set(x, ty, z, 0); d.store(got); b.depth++; b.scan = 0; b.waiting = false;
            return DUG;
        }
        return DUG;   /* a long way through open caves: carry on next turn */
    }
    static int stop(Bore b, int why) { b.stop = why; b.waiting = false; return STOPPED; }
    static String describe(Bore b, String power) {
        if (b == null) return "THE BORE RIG HASN'T STARTED (" + power + "). IT BORES DOWN UNDER ITSELF AND NEEDS A CHEST BESIDE IT";
        String found = b.ores == 1 ? "1 ORE" : b.ores + " ORES";
        if (b.stop != GOING) return "THE BORE RIG HAS STOPPED " + b.depth + " BLOCKS DOWN: " + STOPS[b.stop] + " (" + found + " TAKEN)";
        if (b.waiting) return "THE BORE RIG IS WAITING " + b.depth + " BLOCKS DOWN: IT NEEDS ROOM IN A CHEST BESIDE IT (" + found + " TAKEN)";
        return "THE BORE RIG: " + b.depth + " BLOCKS DOWN, " + found + " TAKEN, " + power;
    }

    static Dig digOf(MarshintineGameApp app, int x, int y, int z) {
        InfiniteChunkWorld w = app.chunkWorld;
        return new Dig() {
            public int block(int bx, int by, int bz) { return w.getBlockIfLoaded(bx, by, bz) & 0xFF; }
            public int flat(int bx, int by, int bz) { return w.getFlatIfLoaded(bx, by, bz); }
            public boolean loaded(int bx, int bz) { return w.loadedAt(bx, bz); }
            public int fluid(int bx, int by, int bz) {
                int b = w.getBlockIfLoaded(bx, by, bz) & 0xFF;
                if (MarshintineLava.isLava(w, bx, by, bz)) return 2;
                return water(b) ? 1 : 0;
            }
            public boolean ore(int id) { return MarshintineGameApp.isOre(id); }
            public boolean hard(int id, int bx, int by, int bz) {
                return id == MarshintineItemRegistry.BEDROCK || MarshintineBlockData.hardness(id) < 0 || MarshintineVoidNet.protectedDrive(app.veil.blocks, bx, by, bz);
            }
            public boolean built(int id) { return MarshintineChests.isChest(id) || id == CHEST || id == MarshintineGameApp.ROSE_KILN; }
            public List<int[]> drops(int id, int bx, int by, int bz) {
                List<int[]> stacks;
                String table = MarshintineLootEngine.blockTableFor(id);
                if (table != null) stacks = MarshintineLootEngine.roll(table, app.worldRng, MarshintineBiomeConfig.id(BiomeProvider.getBiomeAt(app.activeRealmSeed, bx, bz)));
                else { int dd = MarshintineBlockData.dropId(id), n = MarshintineBlockData.rollDropCount(id, app.worldRng); stacks = dd == 0 || n <= 0 ? List.of() : List.of(new int[]{dd, n}); }
                List<int[]> out = new ArrayList<>();
                for (int[] st : stacks) if (st[0] > 0 && st[1] > 0 && MarshintineItemRegistry.get(st[0]) != null) out.add(new int[]{st[0], Math.min(64, st[1])});
                return out;
            }
            public boolean room(List<int[]> stacks) { return roomBeside(app, x, y, z, stacks); }
            public void store(List<int[]> stacks) { for (int[] st : stacks) MarshintineIndustry.store(app, x, y, z, st[0], st[1]); }
            public void set(int bx, int by, int bz, int id) {
                w.setBlock(bx, by, bz, id);
                if (app.net != null) app.net.sendBlock(bx, by, bz, id);
                SoundEngine.playBlock(id == 0 ? 3 : id, true);
            }
            public int minY() { return InfiniteChunkWorld.MIN_Y; }
        };
    }
    /** Whether the chests beside a machine (as store() fills them) can take all these stacks. */
    static boolean roomBeside(MarshintineGameApp app, int x, int y, int z, List<int[]> stacks) {
        if (stacks.isEmpty()) return true;
        Map<String, int[][]> trial = new LinkedHashMap<>();
        for (int[] d : new int[][]{{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}}) {
            int cx = x + d[0], cy = y + d[1], cz = z + d[2];
            if (!MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(cx, cy, cz) & 0xFF)) continue;
            String ck = MarshintineStorage.chestKey(cx, cy, cz);
            int[] ids = app.menu.chestIds.get(ck), counts = app.menu.chestCounts.get(ck);
            trial.put(ck, new int[][]{ids == null ? new int[27] : ids.clone(), counts == null ? new int[27] : counts.clone()});
        }
        if (trial.isEmpty()) return false;
        return fits(new ArrayList<>(trial.values()), stacks);
    }
    /** Fills copies of chests ({ids, counts}) as store() would: true when every stack fits. */
    public static boolean fits(List<int[][]> chests, List<int[]> stacks) {
        for (int[] st : stacks) {
            int n = st[1], stack = Math.max(1, MarshintineItemRegistry.maxStack(st[0]));
            for (int[][] c : chests) for (int i = 0; i < c[0].length && n > 0; i++) {
                if (c[1][i] > 0 && c[0][i] != st[0]) continue;
                int m = Math.min(n, stack - c[1][i]); if (m <= 0) continue;
                c[0][i] = st[0]; c[1][i] += m; n -= m;
            }
            if (n > 0) return false;
        }
        return true;
    }
    static void boreTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        String ck = MarshintineStorage.chestKey(x, y, z);
        Bore b = bore(ck);
        if (b.stop != GOING) return;
        long k = key(x, y, z);
        if (b.waiting) {   /* waiting on its chest needs no power: look again every couple of seconds */
            float t = DRILL.getOrDefault(k, 0f) + dt / BORE_SECONDS;
            if (t < 1f) { DRILL.put(k, t); return; }
            DRILL.put(k, 0f);
            if (bore(digOf(app, x, y, z), b, x, y, z) != WAITED) solveT = 0f;
            return;
        }
        if (speed <= 0) return;
        float t = DRILL.getOrDefault(k, 0f) + dt * speed / BORE_SECONDS;
        if (t < 1f) { DRILL.put(k, t); return; }
        DRILL.put(k, 0f);
        if (bore(digOf(app, x, y, z), b, x, y, z) != DUG) solveT = 0f;
    }
    static void openBores(Path realmFolder) {
        BORES.clear(); DRILL.clear();
        boreFile = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("bore.txt");
        if (boreFile == null || !Files.isRegularFile(boreFile)) return;
        try {
            for (String l : Files.readAllLines(boreFile)) {
                String[] q = l.trim().split(" ");
                if (q.length < 5) continue;
                try {
                    Bore b = new Bore();
                    b.depth = Math.max(0, Math.min(BORE_DEPTH, Integer.parseInt(q[1])));
                    b.scan = Math.max(0, Math.min(99, Integer.parseInt(q[2])));
                    b.ores = Math.max(0, Integer.parseInt(q[3]));
                    int st = Integer.parseInt(q[4]); b.stop = st >= 0 && st < STOPS.length ? st : GOING;
                    BORES.put(q[0], b);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static void saveBores() {
        if (boreFile == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Bore> e : BORES.entrySet()) { Bore b = e.getValue(); lines.add(e.getKey() + " " + b.depth + " " + b.scan + " " + b.ores + " " + b.stop); }
        try { MarshintineRegionStorage.writeAtomic(boreFile, lines); } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- belts and chutes (v0.1.225) -------------------------------------------------------------------------------------
    static String dirName(int meta) { return switch (meta & 3) { case 1 -> "EAST"; case 2 -> "SOUTH"; case 3 -> "WEST"; default -> "NORTH"; }; }
    /**
     * Where a thing on a belt goes in dt: along the belt's way at its speed, drawn in toward the belt's middle line.
     * Returns {x, z}.
     */
    public static double[] beltMove(int meta, double x, double z, float speed, float dt) {
        int[] f = front(meta);
        double d = BELT_SPEED * speed * dt, pull = Math.min(1.0, dt * 4.0);
        double nx = x + f[0] * d, nz = z + f[1] * d;
        if (f[0] == 0) nx += (Math.floor(x) + 0.5 - x) * pull; else nz += (Math.floor(z) + 0.5 - z) * pull;
        return new double[]{nx, nz};
    }
    /** How many of these a chest's slots ({ids, counts}) take; with simulate, nothing changes. */
    public static int insert(int[] ids, int[] counts, int id, int n, boolean simulate) {
        int stack = Math.max(1, MarshintineItemRegistry.maxStack(id)), left = n;
        for (int i = 0; i < ids.length && left > 0; i++) {
            if (counts[i] > 0 && ids[i] != id) continue;
            int m = Math.min(left, stack - counts[i]); if (m <= 0) continue;
            if (!simulate) { ids[i] = id; counts[i] += m; }
            left -= m;
        }
        return n - left;
    }
    /** How many of this a machine takes in (it works one kind at a time, up to its capacity). */
    public static int canLoad(int machine, Box b, int id, int n) {
        if (machine == HARVESTER || machine == BORE || machine == FAN || machine == DELVER || machine == BELLOWS || machine == WINCH || machine == TURNTABLE || machine == STOP || machine == BENCH || machine == BREAKER || machine == SETTER || machine == GLEANER || work(machine, id) == null) return 0;   /* (a biofuel generator takes its fuel too) */
        if (b != null && b.inCount > 0 && b.in != id) return 0;
        return Math.max(0, Math.min(n, CAPACITY - (b == null ? 0 : b.inCount)));
    }
    /**
     * Hands one of something into the block at (x, y, z): a chest, a machine that works it, a chute (which passes it on
     * down) or a belt (it's set on it). True when it was taken; with simulate, only whether it would be.
     */
    static boolean deliver(MarshintineGameApp app, int x, int y, int z, int id, boolean simulate, int depth) {
        if (id <= 0 || depth > CHUTE_CHAIN || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return false;
        InfiniteChunkWorld cw = app.chunkWorld;
        int b = cw.getBlockIfLoaded(x, y, z) & 0xFF, flat = cw.getFlatIfLoaded(x, y, z);
        if (flat == 0 && MarshintineChests.isChest(b)) {
            String ck = MarshintineStorage.chestKey(x, y, z);
            int[] ids = app.menu.chestIds.computeIfAbsent(ck, kk -> new int[27]), counts = app.menu.chestCounts.computeIfAbsent(ck, kk -> new int[27]);
            if (insert(ids, counts, id, 1, simulate) < 1) return false;
            if (!simulate && app.social != null) app.social.containerChanged(ck);
            return true;
        }
        if (flat == VAT && colourant(id)) {   /* v0.1.232 a dye into the vat's dye */
            String ck = MarshintineStorage.chestKey(x, y, z);
            if (!takesDye(BOXES.get(ck), id)) return false;
            if (!simulate) addDye(box(ck), id);
            return true;
        }
        if (isMachine(flat) || flat == BIOGEN) {
            String ck = MarshintineStorage.chestKey(x, y, z);
            if (canLoad(flat, BOXES.get(ck), id, 1) < 1) return false;
            if (!simulate) { Box bx = box(ck); bx.in = id; bx.inCount++; }
            return true;
        }
        if (flat == CHUTE) return deliver(app, x, y - 1, z, id, simulate, depth + 1);
        if (flat == VAULT) { if (!simulate) vault(MarshintineStorage.chestKey(x, y, z)).add(id, 1); return true; }   /* v0.1.227 it takes anything */
        if (flat == 0 && MarshintineVoidNet.isPart(b, cw.getMeta(x, y, z))) {   /* v0.1.228 into the Void Storage Network */
            if (BetaMenuSystem.tagged(id) || MarshintineVoidNet.cellTier(id) >= 0) return false;
            MarshintineVoidNet.Net n = netAt(app, x, y, z);
            if (!n.powered() || MarshintineVoidNet.free(MarshintineVoidNet.state, n) <= 0) return false;
            return simulate || MarshintineVoidNet.insert(MarshintineVoidNet.state, n, id, 1) == 1;
        }
        if (flat == ELEVATOR) {   /* v0.1.243 up the column and out of the top one's front */
            if (speedAt(x, y, z) <= 0) return false;
            int ty = elevatorTop(of(app), x, y, z);
            int[] f = front(cw.getMeta(x, ty, z));
            int ox = x + f[0], oz = z + f[1];
            if (deliver(app, ox, ty, oz, id, simulate, depth + 1)) return true;
            if ((cw.getBlockIfLoaded(ox, ty, oz) & 0xFF) != 0 || cw.getFlatIfLoaded(ox, ty, oz) != 0 || !cw.loadedAt(ox, oz)) return false;
            if (!simulate) { MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(id, ox + 0.5, ty + 0.3, oz + 0.5); d.age = 0.3f; PENDING.add(d); SoundEngine.playBlock(PLANKS, true); }   /* tipped out at the top */
            return true;
        }
        if (flat == JUNCTION) flat = BELT;   /* v0.1.244 a crossing takes things like a belt */
        if (flat == TRIP) flat = BELT;   /* v0.1.245 and so does a trip */
        if (flat == BELT_GATE) flat = BELT;   /* v0.1.251 and a gate */
        if (flat == BELT_FORK) flat = BELT;   /* v0.1.252 and a fork */
        if (flat == BELT || flat == SORTER) {   /* v0.1.236 a sorting gate takes things like a belt */
            int crowd = 0;
            for (MarshintineGameApp.ItemDrop d : app.drops) if ((int) Math.floor(d.x) == x && (int) Math.floor(d.z) == z && Math.abs(d.y - (y + 0.2)) < 0.6) crowd++;
            for (MarshintineGameApp.ItemDrop d : PENDING) if ((int) Math.floor(d.x) == x && (int) Math.floor(d.z) == z && Math.abs(d.y - (y + 0.2)) < 0.6) crowd++;
            if (crowd >= BELT_CROWD) return false;
            if (!simulate) { MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(id, x + 0.5, y + 0.2, z + 0.5); d.age = 0.3f; d.vy = 0; PENDING.add(d); }
            return true;
        }
        return false;
    }
    /** Drops set on belts this frame: added once nothing is walking the list. */
    static final List<MarshintineGameApp.ItemDrop> PENDING = new ArrayList<>();
    /** Every thing lying on a running belt moves along it; at its end it's handed on, or tips off into the open. */
    static void belts(MarshintineGameApp app, float dt) {
        InfiniteChunkWorld cw = app.chunkWorld;
        for (Iterator<MarshintineGameApp.ItemDrop> it = app.drops.iterator(); it.hasNext(); ) {
            MarshintineGameApp.ItemDrop d = it.next();
            int bx = (int) Math.floor(d.x), by = (int) Math.floor(d.y - 0.1), bz = (int) Math.floor(d.z);
            int here = by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y ? 0 : cw.getFlatIfLoaded(bx, by, bz);
            if (here != BELT && here != BELT_FORK && here != SORTER && here != BELT_GATE && here != JUNCTION && here != TRIP || d.y > by + 0.6) continue;   /* v0.1.236 sorting gates too (v0.1.244 and crossings) */
            if (d.y < by + 0.2) { d.y = by + 0.2; d.vy = 0; }   /* a belt holds up what's on it, bridging or not */
            if (here == TRIP) NEXT_GAUGE.put(key(bx, by, bz), TRIP_SIGNAL);   /* v0.1.245 something on the trip: a full signal */
            if (here == BELT_GATE && gateShut(cw, bx, by, bz)) continue;   /* v0.1.251 the bar is down: it waits */
            float sp = speedAt(bx, by, bz);
            if (sp <= 0) continue;
            int meta = cw.getMeta(bx, by, bz);
            if (here == SORTER) meta = sortedWay(meta, sample(bx, by, bz), d.blockId, d.tag);   /* v0.1.236 */
            if (here == BELT_FORK) meta = forkWay(FORKWAY.get(d), meta); else FORKWAY.remove(d);   /* v0.1.252 the way the fork gave it */
            if (here == JUNCTION) meta = crossingWay(HEADING.get(d), meta); else HEADING.remove(d);   /* v0.1.244 on through a crossing the way it came in */
            double[] n = beltMove(meta, d.x, d.z, sp, dt);
            int nx = (int) Math.floor(n[0]), nz = (int) Math.floor(n[1]);
            if (nx == bx && nz == bz) { d.x = n[0]; d.z = n[1]; continue; }
            int next = cw.getFlatIfLoaded(nx, by, nz);
            if (next == TRIP) { d.x = n[0]; d.z = n[1]; continue; }   /* v0.1.245 on to a trip */
            if (next == BELT_GATE) { d.x = n[0]; d.z = n[1]; continue; }   /* v0.1.251 on to a gate */
            if (next == BELT_FORK) { if (here != BELT_FORK) FORKWAY.put(d, forkChoose(key(nx, by, nz), cw.getMeta(nx, by, nz))); d.x = n[0]; d.z = n[1]; continue; }   /* v0.1.252 on to a fork, which sends it one way or the other in turn */
            if (next == JUNCTION) { if (here != JUNCTION) HEADING.put(d, meta & 3); d.x = n[0]; d.z = n[1]; continue; }   /* v0.1.244 into a crossing, remembering which way */
            if (next == BELT || next == SORTER) { d.x = n[0]; d.z = n[1]; continue; }   /* on to the next belt (or sorting gate) */
            if (d.tag == 0 && deliver(app, nx, by, nz, d.blockId, false, 0)) { it.remove(); continue; }   /* into a chest, machine or chute at the end (named or enchanted things stay out) */
            int ahead = cw.getBlockIfLoaded(nx, by, nz) & 0xFF;
            if (ahead == 0 && cw.getFlatIfLoaded(nx, by, nz) == 0) { d.x = n[0]; d.z = n[1]; }   /* tips off the end */
        }
    }
    static final Map<Long, Float> CHUTED = new ConcurrentHashMap<>();
    /** A chute: one thing every so often, from on top of it or a chest or machine above, down into what's below. */
    static void chuteTick(MarshintineGameApp app, int x, int y, int z, float dt) {
        long k = key(x, y, z);
        float t = CHUTED.getOrDefault(k, 0f) + dt / CHUTE_SECONDS;
        if (t < 1f) { CHUTED.put(k, t); return; }
        CHUTED.put(k, 0f);
        InfiniteChunkWorld cw = app.chunkWorld;
        for (Iterator<MarshintineGameApp.ItemDrop> it = app.drops.iterator(); it.hasNext(); ) {   /* what's landed on it */
            MarshintineGameApp.ItemDrop d = it.next();
            if (d.tag != 0 || (int) Math.floor(d.x) != x || (int) Math.floor(d.z) != z || d.y < y + 0.9 || d.y > y + 1.6) continue;
            if (deliver(app, x, y - 1, z, d.blockId, false, 1)) { it.remove(); return; }
        }
        int above = cw.getBlockIfLoaded(x, y + 1, z) & 0xFF, aflat = cw.getFlatIfLoaded(x, y + 1, z);
        if (aflat == 0 && MarshintineChests.isChest(above)) {
            String ck = MarshintineStorage.chestKey(x, y + 1, z);
            int[] ids = app.menu.chestIds.get(ck), counts = app.menu.chestCounts.get(ck);
            if (ids == null || counts == null) return;
            for (int i = 0; i < ids.length; i++) {
                if (counts[i] <= 0 || ids[i] <= 0 || !deliver(app, x, y - 1, z, ids[i], true, 1)) continue;
                deliver(app, x, y - 1, z, ids[i], false, 1);
                if (--counts[i] <= 0) { counts[i] = 0; ids[i] = 0; }
                if (app.social != null) app.social.containerChanged(ck);
                return;
            }
        } else if (aflat == VAULT) {   /* v0.1.227 a chute under a vault draws from it */
            Vault v = VAULTS.get(MarshintineStorage.chestKey(x, y + 1, z));
            if (v == null) return;
            for (Map.Entry<Integer, Long> e : v.items.entrySet()) {
                if (e.getValue() <= 0 || !deliver(app, x, y - 1, z, e.getKey(), true, 1)) continue;
                deliver(app, x, y - 1, z, e.getKey(), false, 1); v.take(e.getKey(), 1);
                return;
            }
        } else if (aflat == CHEESE_PRESS) {   /* v0.1.269 a cheese press's crowdie */
            Box cb = BOXES.get(MarshintineStorage.chestKey(x, y + 1, z));
            if (cb == null || cb.outCount <= 0 || !deliver(app, x, y - 1, z, cb.out, true, 1)) return;
            deliver(app, x, y - 1, z, cb.out, false, 1);
            if (--cb.outCount <= 0) { cb.outCount = 0; cb.out = 0; }
        } else if (aflat == NEST_BOX) {   /* v0.1.263 a nest box's eggs */
            Box nb = BOXES.get(MarshintineStorage.chestKey(x, y + 1, z));
            if (nb == null || nb.outCount <= 0 || !deliver(app, x, y - 1, z, nb.out, true, 1)) return;
            deliver(app, x, y - 1, z, nb.out, false, 1);
            if (--nb.outCount <= 0) { nb.outCount = 0; nb.out = 0; }
        } else if (isMachine(aflat)) {
            Box b = BOXES.get(MarshintineStorage.chestKey(x, y + 1, z));
            if (b == null || b.outCount <= 0 || !deliver(app, x, y - 1, z, b.out, true, 1)) return;
            deliver(app, x, y - 1, z, b.out, false, 1);
            if (--b.outCount <= 0) { b.outCount = 0; b.out = 0; }
        }
    }

    // ---- the Spoil Vault (v0.1.227) -----------------------------------------------------------------------------------
    /** A vault's hoard: a count of each kind, in the order they first came, and whether it throws away the common spoil. */
    public static final class Vault {
        public final LinkedHashMap<Integer, Long> items = new LinkedHashMap<>(); public boolean bin;
        public long count(int id) { return items.getOrDefault(id, 0L); }
        /** Puts n in (or throws them away if it bins that kind); true either way. */
        public boolean add(int id, long n) {
            if (id <= 0 || n <= 0) return false;
            if (bin && binned(id)) return true;
            items.merge(id, n, (a, b) -> Math.min(VAULT_MAX, a + b));
            return true;
        }
        /** Takes up to n out; how many came. */
        public long take(int id, long n) {
            long have = count(id), got = Math.min(have, Math.max(0, n));
            if (got <= 0) return 0;
            if (have - got <= 0) items.remove(id); else items.put(id, have - got);
            return got;
        }
        public long total() { long t = 0; for (long v : items.values()) t += v; return t; }
    }
    /** The common spoil a vault can throw away: cobblestone, stone, dirt, grass, gravel, gravisand. */
    public static boolean binned(int id) { return id == COBBLE || id == 3 || id == 2 || id == 1 || id == GRAVEL || id == SAND; }
    static final Map<String, Vault> VAULTS = new LinkedHashMap<>();
    public static Vault vault(String key) { return VAULTS.computeIfAbsent(key, k -> new Vault()); }
    static void useVault(MarshintineGameApp app, String ck, int held) {
        Vault v = vault(ck);
        if (MarshintineStaging.sneaking) { v.bin = !v.bin; app.chat.addMessage(v.bin ? "THE SPOIL VAULT NOW THROWS AWAY COBBLESTONE, STONE, DIRT, GRAVEL AND GRAVISAND" : "THE SPOIL VAULT NOW KEEPS EVERYTHING"); return; }
        if (held != 0 && v.count(held) > 0) {
            int stack = Math.max(1, MarshintineItemRegistry.maxStack(held));
            long got = v.take(held, stack);
            app.menu.giveOrDrop(held, (int) got);
            app.chat.addMessage("TOOK " + got + " " + itemName(held) + " (" + v.count(held) + " LEFT)");
            return;
        }
        if (v.items.isEmpty()) { app.chat.addMessage("THE SPOIL VAULT IS EMPTY" + (v.bin ? " (IT THROWS AWAY COMMON SPOIL)" : "") + ". FILL IT FROM A DELVING FRAME, A BELT OR A CHUTE"); return; }
        List<Map.Entry<Integer, Long>> l = new ArrayList<>(v.items.entrySet());
        l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        StringBuilder sb = new StringBuilder("THE SPOIL VAULT HOLDS ");
        for (int i = 0; i < Math.min(6, l.size()); i++) { if (i > 0) sb.append(", "); sb.append(String.format(Locale.ROOT, "%,d", l.get(i).getValue())).append(' ').append(itemName(l.get(i).getKey())); }
        if (l.size() > 6) sb.append(" AND ").append(l.size() - 6).append(" MORE KINDS");
        sb.append(". HOLD SOMETHING AND USE IT TO TAKE A STACK");
        app.chat.addMessage(sb.toString());
    }

    // ---- co-op: sorting gates and benches (v0.1.246) ------------------------------------------------------------------
    /** The shared record for a gate: what it sorts out, or null when nothing. */
    public static int[] sortRecord(String key) { Integer v = SORTS.get(key); return v == null || v <= 0 ? null : new int[]{v}; }
    /** The shared record for a bench: its 11 numbers, or null when it knows no recipe. */
    public static int[] benchRecord(String key) { int[] r = BENCHES.get(key); return r == null ? null : r.clone(); }
    static void shareSort(MarshintineGameApp app, String key) { if (app.social != null) app.social.industryChanged("sort", key, sortRecord(key)); }
    static void shareBench(MarshintineGameApp app, String key) { if (app.social != null) app.social.industryChanged("bench", key, benchRecord(key)); }
    /** A gate record from co-op: kept only when it names a real item; null clears it. */
    public static void applySort(String key, int[] v) {
        if (key == null) return;
        if (v == null || v.length != 1 || v[0] <= 0 || MarshintineItemRegistry.get(v[0]) == null) { SORTS.remove(key); return; }
        SORTS.put(key, v[0]);
    }
    /** A bench record from co-op: kept only when it's a whole recipe of real things; null clears it. */
    public static void applyBench(String key, int[] v) {
        if (key == null) return;
        if (v == null || v.length != 11 || v[9] <= 0 || v[10] <= 0 || MarshintineItemRegistry.get(v[9]) == null) { BENCHES.remove(key); return; }
        for (int i = 0; i < 9; i++) if (v[i] < 0 || v[i] > 0 && MarshintineItemRegistry.get(v[i]) == null) { BENCHES.remove(key); return; }
        if (needs(v).isEmpty()) { BENCHES.remove(key); return; }
        BENCHES.put(key, v.clone());
    }

    // ---- peat (v0.1.271) -----------------------------------------------------------------------------------------------
    /** The peat bogs' own Peat block (worldgen, dug with a shovel for one block of fuel). */
    public static final int PEAT_BLOCK = 232;
    /** Whether a tushkar cuts here: a Peat block from the bogs. */
    public static boolean bog(InfiniteChunkWorld w, int x, int y, int z) {
        return w != null && w.getFlatIfLoaded(x, y, z) == 0 && (w.getBlockIfLoaded(x, y, z) & 0xFF) == PEAT_BLOCK;
    }
    /** Cuts a Peat block with the tushkar: it's gone, and gives this many turves (two, now and then three); 0 where it isn't peat. */
    public static int cutPeat(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        if (!bog(w, x, y, z)) return 0;
        w.setBlock(x, y, z, 0);
        return rng.nextInt(3) == 0 ? 3 : 2;
    }
    static final float[] PEAT_WET = {0.23f, 0.17f, 0.11f}, PEAT_DRY = {0.42f, 0.31f, 0.21f}, TUSK_HANDLE = {0.55f, 0.40f, 0.24f};
    /** v0.1.271 a turf of peat: a rough brick, dark and wet, or paler and cracked once dried. */
    static List<float[]> peatParts(boolean dry) {
        float[] c = dry ? PEAT_DRY : PEAT_WET; List<float[]> l = new ArrayList<>();
        l.add(p(2, 0, 4, 14, 6, 12, C, c, 1f)); l.add(p(3, 6, 5, 13, 7, 11, C, c, dry ? 1.1f : 0.9f));
        if (dry) { l.add(p(6, 6.9f, 5, 6.6f, 7.2f, 11, C, c, 0.6f)); l.add(p(9.5f, 6.9f, 5, 10.1f, 7.2f, 11, C, c, 0.6f)); }
        else l.add(p(2.4f, 2, 3.8f, 13.6f, 2.6f, 12.2f, C, c, 0.75f));
        return l;
    }
    /** v0.1.271 the tushkar: a long handle and a narrow iron blade with its wing at a right angle. */
    static List<float[]> tushkarParts() {
        List<float[]> l = new ArrayList<>();
        l.add(p(7.2f, 5, 7.2f, 8.8f, 16, 8.8f, W, TUSK_HANDLE, 1f)); l.add(p(6, 15, 7.4f, 10, 16, 8.6f, W, TUSK_HANDLE, 0.9f));
        l.add(p(6.5f, 0, 7.4f, 9.5f, 5.5f, 8.6f, M, IRON, 1f)); l.add(p(9.5f, 0, 7.4f, 11.5f, 4.5f, 8.6f, M, IRON, 0.9f));
        return l;
    }

    // ---- the cheese press (v0.1.269) -----------------------------------------------------------------------------------
    public static final int CHEESE_MAX = COMPOST_PER_MEAL - 1, CHEESE_YIELD = 2;   /* three buckets, as the churn */
    public static final float CHEESE_SECONDS = 60f;
    /** Whether the press has milk to press and room for what it makes. */
    public static boolean cheeseBusy(Box b) { return b != null && b.level > 0 && (b.outCount == 0 || b.out == CROWDIE) && b.outCount + CHEESE_YIELD <= CAPACITY; }
    /** Presses for dt (no power: time does it): true when a bucket's worth has become crowdie. */
    public static boolean pressCheese(Box b, float dt) {
        if (!cheeseBusy(b)) return false;
        b.done += dt / CHEESE_SECONDS;
        if (b.done < 1f) return false;
        b.done = 0f; b.level--; b.out = CROWDIE; b.outCount += CHEESE_YIELD;
        return true;
    }
    static void useCheesePress(MarshintineGameApp app, int held, String ck) {
        Box b = box(ck);
        if (held == MarshintineItemRegistry.MILK_BUCKET) {
            if (b.level >= CHEESE_MAX) { app.chat.addMessage("THE CHEESE PRESS IS FULL (" + CHEESE_MAX + " BUCKETS)"); return; }
            b.level++; app.consumeHeld(); app.menu.giveOrDrop(MarshintineItemRegistry.HIGHLAND_BUCKET, 1); SoundEngine.playBlock(PLANKS, false);
            app.chat.addMessage("YOU POUR THE MILK INTO THE CHEESE PRESS (" + b.level + " OF " + CHEESE_MAX + "): CROWDIE IN A MINUTE");
            return;
        }
        if (b.out == CROWDIE && b.outCount > 0) {
            int n = b.outCount; app.menu.giveOrDrop(CROWDIE, n); b.outCount = 0; b.out = 0; SoundEngine.playPop();
            app.chat.addMessage("YOU TAKE " + n + " CROWDIE FROM THE PRESS");
            return;
        }
        app.chat.addMessage(b.level > 0 ? "THE CHEESE PRESS: " + b.level + (b.level == 1 ? " BUCKET" : " BUCKETS") + " OF CURDS, " + Math.round(b.done * 100) + "% PRESSED" : "THE CHEESE PRESS IS EMPTY: POUR IN A MILK BUCKET");
    }
    static final float[] CURD = {0.95f, 0.94f, 0.88f};
    /** v0.1.269 a round of crowdie in muslin on a board. */
    static List<float[]> crowdieParts() {
        List<float[]> l = new ArrayList<>();
        l.add(p(1, 0, 3, 15, 1, 13, W, OAK, 1f));
        l.add(p(3, 1, 4, 13, 7, 12, C, CURD, 1f)); l.add(p(4, 1, 3, 12, 7, 13, C, CURD, 0.97f)); l.add(p(4, 7, 5, 12, 7.6f, 11, C, CURD, 1.03f));
        l.add(p(2.8f, 3.6f, 3.8f, 13.2f, 4.3f, 12.2f, C, SACKING, 0.9f));
        return l;
    }

    static final float[] OATCAKE_C = {0.82f, 0.70f, 0.48f};
    /** v0.1.269 two oatcake farls, crowdie spread on the top one. */
    static List<float[]> crowdieOatcakeParts() {
        List<float[]> l = new ArrayList<>();
        l.add(p(1, 0, 2, 11, 2, 12, C, OATCAKE_C, 0.92f)); l.add(p(5, 2, 4, 15, 4, 14, C, OATCAKE_C, 1f));
        l.add(p(6.5f, 4, 5.5f, 13.5f, 6, 12.5f, C, CURD, 1f)); l.add(p(8, 6, 7, 12, 6.8f, 11, C, CURD, 1.03f));
        return l;
    }

    // ---- the butter churn (v0.1.268) -----------------------------------------------------------------------------------
    public static final int CHURN_MAX = COMPOST_PER_MEAL - 1, CHURN_YIELD = 2;   /* v0.1.269 three buckets: the most a box's level loads as (it shares the composter's field; a fourth was lost on reloading) */
    public static final float CHURN_LOAD = 1.5f, CHURN_SECONDS = 8f;
    /** Whether the churn has milk to churn and room for what it makes. */
    public static boolean churnBusy(Box b) { return b != null && b.level > 0 && (b.outCount == 0 || b.out == BUTTER) && b.outCount + CHURN_YIELD <= CAPACITY; }
    /** Churns for dt at this speed: true when a bucket's worth has turned to butter. */
    public static boolean churn(Box b, float speed, float dt) {
        if (!churnBusy(b) || speed <= 0) return false;
        b.done += dt * speed / CHURN_SECONDS;
        if (b.done < 1f) return false;
        b.done = 0f; b.level--; b.out = BUTTER; b.outCount += CHURN_YIELD;
        return true;
    }
    static void churnTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        Box b = BOXES.get(MarshintineStorage.chestKey(x, y, z));
        if (churn(b, speed, dt)) { SoundEngine.playBlock(PLANKS, false); if (app.social != null) app.social.containerChanged(MarshintineStorage.chestKey(x, y, z)); }
    }
    /** A milk bucket pours in (the bucket comes back); otherwise it gives its butter, or says how it's doing. */
    static void useChurn(MarshintineGameApp app, int held, String ck, String power) {
        Box b = box(ck);
        if (held == MarshintineItemRegistry.MILK_BUCKET) {
            if (b.level >= CHURN_MAX) { app.chat.addMessage("THE BUTTER CHURN IS FULL (" + CHURN_MAX + " BUCKETS)"); return; }
            b.level++; app.consumeHeld(); app.menu.giveOrDrop(MarshintineItemRegistry.HIGHLAND_BUCKET, 1); SoundEngine.playBlock(PLANKS, false);
            app.chat.addMessage("YOU POUR THE MILK INTO THE BUTTER CHURN (" + b.level + " OF " + CHURN_MAX + ")" + (power.startsWith("NO") ? ". IT NEEDS AN AXLE TURNING" : ""));
            return;
        }
        if (b.out == BUTTER && b.outCount > 0) {
            int n = b.outCount; app.menu.giveOrDrop(BUTTER, n); b.outCount = 0; b.out = 0; SoundEngine.playPop();
            app.chat.addMessage("YOU TAKE " + n + " BUTTER FROM THE CHURN");
            return;
        }
        app.chat.addMessage(b.level > 0 ? "THE BUTTER CHURN: " + b.level + (b.level == 1 ? " BUCKET" : " BUCKETS") + " OF MILK, " + Math.round(b.done * 100) + "% CHURNED (" + power + ")" : "THE BUTTER CHURN IS EMPTY: POUR IN A MILK BUCKET (" + power + ")");
    }
    static final float[] BUTTERY = {0.97f, 0.86f, 0.42f}, BANNOCK_C = {0.80f, 0.63f, 0.38f}, CROCK = {0.90f, 0.89f, 0.86f};
    /** v0.1.268 a pat of butter on a white dish. */
    static List<float[]> butterParts() {
        List<float[]> l = new ArrayList<>();
        l.add(p(1.5f, 0, 3, 14.5f, 1, 13, C, CROCK, 1f)); l.add(p(3, 0, 1.5f, 13, 1, 14.5f, C, CROCK, 0.97f));
        l.add(p(4, 1, 5, 12, 6, 11, C, BUTTERY, 1f)); l.add(p(4.6f, 6, 5.6f, 11.4f, 6.5f, 10.4f, C, BUTTERY, 1.06f));
        return l;
    }
    /** v0.1.268 a round bannock, scored in four. */
    static List<float[]> bannockParts() {
        List<float[]> l = new ArrayList<>();
        l.add(p(2, 0, 4, 14, 3.5f, 12, C, BANNOCK_C, 1f)); l.add(p(4, 0, 2, 12, 3.5f, 14, C, BANNOCK_C, 0.97f)); l.add(p(3, 0, 3, 13, 3.5f, 13, C, BANNOCK_C, 0.99f));
        l.add(p(7.5f, 3.5f, 2.6f, 8.5f, 3.8f, 13.4f, C, BANNOCK_C, 0.7f)); l.add(p(2.6f, 3.5f, 7.5f, 13.4f, 3.8f, 8.5f, C, BANNOCK_C, 0.7f));
        return l;
    }

    // ---- the timber feller (v0.1.264) ----------------------------------------------------------------------------------
    public static final int FELL_REACH = 5, FELL_HEIGHT = 40, FELL_MAX = 160, FELL_LEAVES = 3;
    public static final float FELLER_LOAD = 2f, FELL_PER_LOG = 0.5f, FELL_MIN = 2f;
    static final Set<Long> FELLER_IDLE = ConcurrentHashMap.newKeySet();
    /** By feller: {progress 0..1, seconds to the next look, logs in the tree it last saw, trees felled}. */
    static final Map<Long, float[]> FELL = new ConcurrentHashMap<>();
    /** The log this cell holds, as a full id (a Scots pine, rowan or alder log, or a valley log, 4), or 0. */
    static int logAt(InfiniteChunkWorld w, int x, int y, int z) {
        int fl = w.getFlatIfLoaded(x, y, z);
        if (fl != 0) return MarshintineWoods.isLog(fl) ? fl : 0;
        return (w.getBlockIfLoaded(x, y, z) & 0xFF) == MarshintineWoods.LOG ? MarshintineWoods.LOG : 0;
    }
    /** Whether this cell holds leaves of the same tree as this log. */
    static boolean leafOf(InfiniteChunkWorld w, int log, int x, int y, int z) {
        int fl = w.getFlatIfLoaded(x, y, z);
        if (log == MarshintineWoods.LOG) return fl == 0 && MarshintineLeafDecay.isLeaf(w.getBlockIfLoaded(x, y, z) & 0xFF);
        return fl == MarshintineWoods.leaves(MarshintineWoods.species(log));
    }
    /**
     * The tree whose trunk stands at (x, y, z): its logs as {x, y, z}, the base first, or an empty list when it isn't one:
     * not a log, too big (more than FELL_MAX logs, or reaching past FELL_REACH across or FELL_HEIGHT up: a building, not a
     * tree), or with fewer than FELL_LEAVES leaves on it (a log wall or a fallen trunk). It never goes below the base.
     */
    public static List<int[]> treeAt(InfiniteChunkWorld w, int x, int y, int z) {
        List<int[]> logs = new ArrayList<>();
        int log = w == null ? 0 : logAt(w, x, y, z);
        if (log == 0) return logs;
        Set<Long> seen = new HashSet<>(); ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x, y, z}); seen.add(key(x, y, z));
        int leaves = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll(); logs.add(c);
            if (logs.size() > FELL_MAX) return new ArrayList<>();
            for (int[] d : SIDES) if (leaves < FELL_LEAVES && leafOf(w, log, c[0] + d[0], c[1] + d[1], c[2] + d[2])) leaves++;
            for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dy == 0 && dz == 0) continue;
                int nx = c[0] + dx, ny = c[1] + dy, nz = c[2] + dz;
                if (ny < y || ny - y > FELL_HEIGHT || logAt(w, nx, ny, nz) != log || !seen.add(key(nx, ny, nz))) continue;
                if (Math.abs(nx - x) > FELL_REACH || Math.abs(nz - z) > FELL_REACH) return new ArrayList<>();
                q.add(new int[]{nx, ny, nz});
            }
        }
        return leaves >= FELL_LEAVES ? logs : new ArrayList<>();
    }
    /** Seconds to fell a tree of this many logs at full speed. */
    public static float fellSeconds(int logs) { return Math.max(FELL_MIN, logs * FELL_PER_LOG); }
    /** What a felled log of this kind gives. */
    public static int logDrop(int log) { return log == MarshintineWoods.LOG ? MarshintineBlockData.dropId(MarshintineWoods.LOG) : log; }
    /** The sapling that grows this kind of tree, as a full id. */
    public static int saplingFor(int log) { return log == MarshintineWoods.LOG ? MarshintineWoods.SAPLING : MarshintineWoods.sapling(MarshintineWoods.species(log)); }
    /** Fells the tree (its logs gone, the valley's leaves set falling) and plants its sapling at the base if it stands on grass or dirt: true if it did. */
    public static boolean fell(InfiniteChunkWorld w, List<int[]> tree, Random rng) {
        if (tree.isEmpty()) return false;
        int[] base = tree.get(0); int log = logAt(w, base[0], base[1], base[2]);
        for (int[] c : tree) w.setBlock(c[0], c[1], c[2], 0);
        for (int i = 0; i < tree.size(); i += 3) { int[] c = tree.get(i); MarshintineLeafDecay.blockBroken(w, MarshintineWoods.LOG, c[0], c[1], c[2], rng); }   /* v0.1.265 every kind's leaves (the woods' leaves stand on the valley's leaf block), not just the valley's */
        int under = w.getBlockIfLoaded(base[0], base[1] - 1, base[2]) & 0xFF;
        if (w.getFlatIfLoaded(base[0], base[1] - 1, base[2]) != 0 || under != MarshintineWoods.GRASS && under != MarshintineWoods.DIRT || log == 0) return false;
        w.setBlock(base[0], base[1], base[2], saplingFor(log), 0);
        return true;
    }
    static void fellerTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        long k = key(x, y, z);
        InfiniteChunkWorld w = app.chunkWorld;
        int[] f = front(w.getMeta(x, y, z));
        int tx = x + f[0], tz = z + f[1];
        float[] s = FELL.computeIfAbsent(k, kk -> new float[4]);
        s[1] -= dt;
        if (s[1] <= 0f) { s[1] = 1f; s[2] = treeAt(w, tx, y, tz).size(); }   /* a look each second: a tree is costly to find */
        boolean idle = s[2] <= 0;
        if (idle != FELLER_IDLE.contains(k)) { if (idle) FELLER_IDLE.add(k); else FELLER_IDLE.remove(k); solveT = 0f; }
        if (idle) { s[0] = 0f; return; }
        if (speed <= 0) return;
        s[0] = Math.min(1f, s[0] + dt * speed / fellSeconds((int) s[2]));
        if (app.worldRng.nextInt(10) == 0) MarshintineParticles.WORLD.blockBreak(tx, y, tz, app.debrisColor(MarshintineWoods.LOG));   /* chips from the trunk */
        if (s[0] < 1f) return;
        List<int[]> tree = treeAt(w, tx, y, tz);
        if (tree.isEmpty()) { s[0] = 0f; s[2] = 0f; return; }
        int drop = logDrop(logAt(w, tx, y, tz));
        List<int[]> got = new ArrayList<>(); for (int n = tree.size(); n > 0; n -= 64) got.add(new int[]{drop, Math.min(64, n)});
        if (!roomBeside(app, x, y, z, got)) return;   /* waits for room in its chest */
        fell(w, tree, app.worldRng);
        if (app.net != null) { for (int[] c : tree) app.net.sendBlock(c[0], c[1], c[2], 0); int sap = w.getFlatIfLoaded(tx, y, tz); app.net.sendBlock(tx, y, tz, sap != 0 ? sap : w.getBlockIfLoaded(tx, y, tz) & 0xFF); }
        for (int[] st : got) store(app, x, y, z, st[0], st[1]);
        SoundEngine.playBlock(MarshintineWoods.LOG, true);
        s[0] = 0f; s[1] = 0f; s[2] = 0f; s[3]++;
    }
    static String describeFeller(float[] s, boolean idle, String power) {
        String felled = s == null || s[3] <= 0 ? "" : ", " + (int) s[3] + ((int) s[3] == 1 ? " TREE" : " TREES") + " FELLED";
        if (idle || s == null || s[2] <= 0) return "THE TIMBER FELLER: NO GROWN TREE IN FRONT OF IT (" + power + felled + "). IT NEEDS A CHEST BESIDE IT";
        return "THE TIMBER FELLER: FELLING A TREE OF " + (int) s[2] + " LOGS, " + Math.round(s[0] * 100) + "% THROUGH (" + power + felled + ")";
    }

    // ---- the nest box (v0.1.263) ---------------------------------------------------------------------------------------
    public static final int NEST_REACH = 4, NEST_MAX = 16;
    /** The nearest nest box with room within NEST_REACH blocks across (two down, one up) of a hen at (x, y, z), as {x, y, z}, or null. */
    public static int[] nestNear(InfiniteChunkWorld w, double x, double y, double z) {
        if (w == null) return null;
        int hx = (int) Math.floor(x), hy = (int) Math.floor(y), hz = (int) Math.floor(z); int[] best = null; int bd = Integer.MAX_VALUE;
        for (int dx = -NEST_REACH; dx <= NEST_REACH; dx++) for (int dz = -NEST_REACH; dz <= NEST_REACH; dz++) for (int dy = -2; dy <= 1; dy++) {
            if (w.getFlatIfLoaded(hx + dx, hy + dy, hz + dz) != NEST_BOX || nestEggs(hx + dx, hy + dy, hz + dz) >= NEST_MAX) continue;
            int d = dx * dx + dz * dz + dy * dy;
            if (d < bd) { bd = d; best = new int[]{hx + dx, hy + dy, hz + dz}; }
        }
        return best;
    }
    /** Eggs in the nest box at this place. */
    public static int nestEggs(int x, int y, int z) { Box b = BOXES.get(MarshintineStorage.chestKey(x, y, z)); return b == null || b.out != MarshintineItemRegistry.EGG ? 0 : b.outCount; }
    /** A hen at (x, y, z) lays: into the nearest nest box with room, if there is one (true), else it's left to drop (false). */
    public static boolean layInNest(InfiniteChunkWorld w, double x, double y, double z) {
        int[] n = nestNear(w, x, y, z);
        if (n == null) return false;
        Box b = box(MarshintineStorage.chestKey(n[0], n[1], n[2]));
        b.out = MarshintineItemRegistry.EGG; b.outCount = Math.min(NEST_MAX, b.outCount + 1);
        return true;
    }
    static void useNest(MarshintineGameApp app, String ck) {
        Box b = BOXES.get(ck); int n = b == null || b.out != MarshintineItemRegistry.EGG ? 0 : b.outCount;
        if (n <= 0) { app.chat.addMessage("THE NEST BOX IS EMPTY. A HEN THAT LAYS WITHIN " + NEST_REACH + " BLOCKS LAYS INTO IT"); return; }
        app.menu.giveOrDrop(MarshintineItemRegistry.EGG, n); b.outCount = 0; b.out = 0; SoundEngine.playPop();
        app.chat.addMessage("YOU TAKE " + n + (n == 1 ? " EGG" : " EGGS") + " FROM THE NEST BOX");
    }

    // ---- the scarecrow (v0.1.261) ---------------------------------------------------------------------------------------
    public static final int SCARE_REACH = 8;
    /** Whether a scarecrow stands within SCARE_REACH blocks across (and three up or down) of this place. */
    public static boolean scarecrowNear(InfiniteChunkWorld w, int x, int y, int z) {
        if (w == null) return false;
        for (int dx = -SCARE_REACH; dx <= SCARE_REACH; dx++) for (int dz = -SCARE_REACH; dz <= SCARE_REACH; dz++) for (int dy = -3; dy <= 3; dy++)
            if (w.getFlatIfLoaded(x + dx, y + dy, z + dz) == SCARECROW) return true;
        return false;
    }

    // ---- the watering can (v0.1.260) -----------------------------------------------------------------------------------
    /** A tin can: a body, a spout reaching up and out, a handle over the top; a full one shows water. */
    static List<float[]> canParts(boolean full) {
        List<float[]> l = new ArrayList<>();
        l.add(p(4, 1, 5, 11, 9, 11, M, IRON, 1f));
        l.add(p(3.6f, 1, 4.6f, 11.4f, 2, 11.4f, M, IRON, 0.8f)); l.add(p(3.6f, 8, 4.6f, 11.4f, 9, 11.4f, M, IRON, 0.8f));
        l.add(p(11, 4, 7.2f, 12.5f, 6, 8.8f, M, IRON, 0.95f)); l.add(p(12.5f, 6, 7.3f, 13.8f, 8.5f, 8.7f, M, IRON, 0.95f)); l.add(p(13.6f, 8.5f, 7f, 15f, 10f, 9f, M, IRON, 1f));
        l.add(p(6.5f, 9, 7.4f, 7.5f, 13, 8.6f, M, IRON, 0.9f)); l.add(p(7.5f, 12.2f, 7.4f, 9f, 13.2f, 8.6f, M, IRON, 0.9f)); l.add(p(9f, 9, 7.4f, 10f, 13.2f, 8.6f, M, IRON, 0.9f));
        if (full) l.add(p(4.5f, 8.6f, 5.5f, 10.5f, 9.05f, 10.5f, C, WATERY, 1f));
        return l;
    }

    // ---- the rain barrel (v0.1.258) ------------------------------------------------------------------------------------
    public static final int BARREL_MAX = 4, BARREL_SHIFT = 2;
    public static final float BARREL_SECONDS = 60f;   /* a bucket of rain about every minute */
    /** Buckets of water in a barrel with this state (its state's bits 2..4; bits 0..1 stay as they are). */
    public static int barrelLevel(int meta) { return Math.max(0, Math.min(BARREL_MAX, (meta >> BARREL_SHIFT) & 7)); }
    public static int barrelMeta(int meta, int level) { return (meta & 3) | (Math.max(0, Math.min(BARREL_MAX, level)) << BARREL_SHIFT); }
    /** Whether a rain barrel with water stands here (for the farm's "water near"). */
    public static boolean barrelWater(InfiniteChunkWorld w, int x, int y, int z) {
        return w != null && w.getFlatIfLoaded(x, y, z) == RAIN_BARREL && barrelLevel(w.getMeta(x, y, z)) > 0;
    }
    static final Map<Long, Float> BARREL_FILL = new ConcurrentHashMap<>();
    /** Out in the rain with open sky above, a barrel fills. */
    static void barrelTick(MarshintineGameApp app, int x, int y, int z, float dt) {
        long k = key(x, y, z);
        int m = app.chunkWorld.getMeta(x, y, z), lv = barrelLevel(m);
        if (lv >= BARREL_MAX || !MarshintineHostiles.raining || !MarshintineFarm.skyOpen(app.chunkWorld, x, y, z)) { BARREL_FILL.remove(k); return; }
        float t = BARREL_FILL.getOrDefault(k, 0f) + dt;
        if (t < BARREL_SECONDS) { BARREL_FILL.put(k, t); return; }
        BARREL_FILL.remove(k);
        app.chunkWorld.setMeta(x, y, z, barrelMeta(m, lv + 1));
    }
    /** An empty bucket takes a bucket of water; a full one tips one in; anything else: how full it is. */
    static void useBarrel(MarshintineGameApp app, int held, int x, int y, int z) {
        int m = app.chunkWorld.getMeta(x, y, z), lv = barrelLevel(m);
        if (held == MarshintineItemRegistry.HIGHLAND_BUCKET && lv > 0) {
            app.chunkWorld.setMeta(x, y, z, barrelMeta(m, lv - 1));
            app.consumeHeld(); app.menu.giveOrDrop(MarshintineItemRegistry.LOCH_WATER_BUCKET, 1); SoundEngine.playBlock(PLANKS, false);
            app.chat.addMessage("YOU FILL THE BUCKET FROM THE RAIN BARREL (" + (lv - 1) + " OF " + BARREL_MAX + " LEFT)");
            return;
        }
        if (held == WATERING_CAN && lv > 0) {   /* v0.1.260 a can takes a bucket's worth */
            app.chunkWorld.setMeta(x, y, z, barrelMeta(m, lv - 1));
            app.menu.invIds[app.selectedSlot] = FULL_CAN; SoundEngine.playBlock(PLANKS, false);
            app.chat.addMessage("YOU FILL THE WATERING CAN FROM THE RAIN BARREL (" + (lv - 1) + " OF " + BARREL_MAX + " LEFT)");
            return;
        }
        if (held == MarshintineItemRegistry.LOCH_WATER_BUCKET && lv < BARREL_MAX) {
            app.chunkWorld.setMeta(x, y, z, barrelMeta(m, lv + 1));
            app.consumeHeld(); app.menu.giveOrDrop(MarshintineItemRegistry.HIGHLAND_BUCKET, 1); SoundEngine.playBlock(PLANKS, false);
            app.chat.addMessage("YOU TIP THE WATER INTO THE RAIN BARREL (" + (lv + 1) + " OF " + BARREL_MAX + ")");
            return;
        }
        app.chat.addMessage("THE RAIN BARREL: " + (lv == 0 ? "EMPTY" : lv + " OF " + BARREL_MAX + " BUCKETS OF WATER") + (MarshintineHostiles.raining && MarshintineFarm.skyOpen(app.chunkWorld, x, y, z) && lv < BARREL_MAX ? ", FILLING IN THE RAIN" : "")
                + ". AN EMPTY BUCKET TAKES WATER; WITH WATER IN IT, IT KEEPS FARMLAND WITHIN FOUR BLOCKS WET");
    }

    // ---- the belt fork (v0.1.252) ---------------------------------------------------------------------------------------
    /** The way each thing on a fork was sent (forgotten as soon as it's off). */
    static final Map<MarshintineGameApp.ItemDrop, Integer> FORKWAY = Collections.synchronizedMap(new WeakHashMap<>());
    /** Whether each fork sends the next thing off to its right (it starts straight on). Not saved: a fork forgets on reload. */
    static final Map<Long, Boolean> FORK_TURN = new ConcurrentHashMap<>();
    /** The way the fork at this key sends the next thing on to it, and turn the fork for the one after. */
    public static int forkChoose(long key, int forkMeta) {
        boolean turn = FORK_TURN.getOrDefault(key, false);
        FORK_TURN.put(key, !turn);
        return turn ? quarter(forkMeta) : forkMeta;
    }
    /** The way a thing goes on a fork: the way it was sent, else straight on. */
    public static int forkWay(Integer sent, int forkMeta) { return sent != null ? sent : forkMeta; }
    /** Any piece of belt things ride on (v0.1.252). */
    public static boolean beltCell(int flat) { return flat == BELT || flat == SORTER || flat == BELT_GATE || flat == JUNCTION || flat == TRIP || flat == BELT_FORK; }

    // ---- the belt gate (v0.1.251) ---------------------------------------------------------------------------------------
    /** Whether the gate's bar is down: Marshdust powers it. */
    static boolean gateShut(InfiniteChunkWorld w, int x, int y, int z) { MarshintineMarshdust lg = w == null ? null : w.logic; return lg != null && lg.powerAt(x, y, z); }

    // ---- the belt trip (v0.1.245) ---------------------------------------------------------------------------------------
    static final int TRIP_SIGNAL = 15;

    // ---- the belt crossing (v0.1.244) ----------------------------------------------------------------------------------
    /** Which way each thing on a crossing came in (forgotten as soon as it's off). */
    static final Map<MarshintineGameApp.ItemDrop, Integer> HEADING = Collections.synchronizedMap(new WeakHashMap<>());
    /** The way a thing goes on a crossing: the way it came in, else the way the crossing faces. */
    public static int crossingWay(Integer cameIn, int crossingMeta) { return cameIn != null ? cameIn & 3 : crossingMeta & 3; }

    // ---- the bucket elevator (v0.1.243) --------------------------------------------------------------------------------
    /** The height of the top of the elevator column standing on (x, y, z), up to ELEVATOR_REACH. */
    public static int elevatorTop(World w, int x, int y, int z) {
        int ty = y;
        while (ty - y < ELEVATOR_REACH && w.flat(x, ty + 1, z) == ELEVATOR) ty++;
        return ty;
    }

    // ---- the gleaner (v0.1.242) ----------------------------------------------------------------------------------------
    static final Set<Long> GLEANER_IDLE = ConcurrentHashMap.newKeySet();
    static final Map<Long, Float> GLEANING = new ConcurrentHashMap<>();
    /** Whether a thing lying at (dx, dy, dz) from the gleaner's middle is in its reach: within GLEAN_REACH blocks every way. */
    public static boolean inReach(double dx, double dy, double dz) { return Math.abs(dx) <= GLEAN_REACH + 0.5 && Math.abs(dy) <= GLEAN_REACH + 0.5 && Math.abs(dz) <= GLEAN_REACH + 0.5; }
    /** Whether the gleaner at (x, y, z) may gather this drop: in reach, settled a moment, not named or enchanted, not riding a belt or sorting gate. */
    static boolean gleanable(MarshintineGameApp app, MarshintineGameApp.ItemDrop d, int x, int y, int z) {
        if (d.tag != 0 || d.age < 1f || !inReach(d.x - (x + 0.5), d.y - (y + 0.5), d.z - (z + 0.5))) return false;
        int under = app.chunkWorld.getFlatIfLoaded((int) Math.floor(d.x), (int) Math.floor(d.y - 0.1), (int) Math.floor(d.z));
        if (beltCell(under)) return false;   /* v0.1.252 nor any other piece of belt */
        return under != BELT && under != SORTER;
    }
    static void gleanerTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        long k = key(x, y, z);
        MarshintineGameApp.ItemDrop found = null;
        for (MarshintineGameApp.ItemDrop d : app.drops) if (gleanable(app, d, x, y, z) && roomBeside(app, x, y, z, List.of(new int[]{d.blockId, 1}))) { found = d; break; }
        boolean idle = found == null;
        if (idle != GLEANER_IDLE.contains(k)) { if (idle) GLEANER_IDLE.add(k); else GLEANER_IDLE.remove(k); solveT = 0f; }
        if (idle || speed <= 0) { GLEANING.remove(k); return; }
        float t = GLEANING.getOrDefault(k, 0f) + dt * speed / GLEAN_SECONDS;
        if (t < 1f) { GLEANING.put(k, t); return; }
        GLEANING.put(k, 0f);
        if (!app.drops.remove(found)) return;
        store(app, x, y, z, found.blockId, 1);
        MarshintineParticles.WORLD.blockBreak((int) Math.floor(found.x), (int) Math.floor(found.y), (int) Math.floor(found.z), 0xC8B48A);
    }

    // ---- the block setter (v0.1.241) -----------------------------------------------------------------------------------
    static final Set<Long> SETTER_IDLE = ConcurrentHashMap.newKeySet();
    static final Map<Long, Float> SETTING = new ConcurrentHashMap<>();
    /** The block an item sets, when the setter may set it: a solid full cube, not a chest; else 0. */
    public static int settable(int itemId) {
        if (itemId <= 0 || BetaMenuSystem.tagged(itemId)) return 0;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(itemId);
        if (d == null || !d.block) return 0;
        int b = d.placeableBlockId > 0 ? d.placeableBlockId : itemId < 256 ? itemId : 0;
        if (b <= 0 || b > 255 || MarshintineChests.isChest(b) || b == CHEST || MarshintineFlatBlocks.isFlat(itemId) || !MarshintineMeshBuilder.isCutOccluder((byte) b)) return 0;
        return b;
    }
    /** Whether the space in front is open for a block: air or water, nothing built there. */
    static boolean frontOpen(MarshintineGameApp app, int x, int y, int z) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y || !app.chunkWorld.loadedAt(x, z)) return false;
        int b = app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF;
        return (b == 0 || b == 6) && app.chunkWorld.getFlatIfLoaded(x, y, z) == 0 && !MarshintineLava.isLava(app.chunkWorld, x, y, z);
    }
    /** The first settable item in a chest beside the setter (not the one in front); with take, one is taken out. */
    static int blockBeside(MarshintineGameApp app, int x, int y, int z, int[] f, boolean take) {
        for (int[] d : new int[][]{{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}}) {
            if (d[1] == 0 && d[0] == f[0] && d[2] == f[1]) continue;
            int cx = x + d[0], cy = y + d[1], cz = z + d[2];
            if (!MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(cx, cy, cz) & 0xFF)) continue;
            String ck = MarshintineStorage.chestKey(cx, cy, cz);
            int[] ids = app.menu.chestIds.get(ck), counts = app.menu.chestCounts.get(ck);
            if (ids == null || counts == null) continue;
            for (int i = 0; i < ids.length; i++) {
                if (counts[i] <= 0 || settable(ids[i]) == 0) continue;
                int id = ids[i];
                if (take) { if (--counts[i] <= 0) { counts[i] = 0; ids[i] = 0; } if (app.social != null) app.social.containerChanged(ck); }
                return id;
            }
        }
        return 0;
    }
    static void setterTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        long k = key(x, y, z);
        int[] f = front(app.chunkWorld.getMeta(x, y, z));
        int tx = x + f[0], tz = z + f[1];
        boolean idle = !frontOpen(app, tx, y, tz) || blockBeside(app, x, y, z, f, false) <= 0;
        if (idle != SETTER_IDLE.contains(k)) { if (idle) SETTER_IDLE.add(k); else SETTER_IDLE.remove(k); solveT = 0f; }
        if (idle) { SETTING.remove(k); return; }
        if (speed <= 0) return;
        float t = SETTING.getOrDefault(k, 0f) + dt * speed / SET_SECONDS;
        if (t < 1f) { SETTING.put(k, t); return; }
        if (app.collidesBoxAt(tx, y, tz)) { SETTING.put(k, 1f); return; }   /* someone's standing there: wait */
        SETTING.put(k, 0f);
        int item = blockBeside(app, x, y, z, f, true);
        int b = settable(item);
        if (b <= 0) return;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(item);
        app.chunkWorld.setBlock(tx, y, tz, b);
        if (d != null && d.placeMeta != 0) app.chunkWorld.setMeta(tx, y, tz, d.placeMeta);
        if (app.net != null) app.net.sendBlock(tx, y, tz, b);
        SoundEngine.playBlock(b, false);
    }

    // ---- the rock breaker (v0.1.240) -----------------------------------------------------------------------------------
    public static final int BREAK_OK = 0, BREAK_EMPTY = 1, BREAK_FLUID = 2, BREAK_KEPT = 3, BREAK_HARD = 4, BREAK_UNLOADED = 5;
    static final String[] BREAK_WHY = {"", "NOTHING IN FRONT OF IT TO BREAK", "WATER OR LAVA IN FRONT OF IT: IT LEAVES THOSE ALONE", "A CHEST OR A MACHINE IN FRONT OF IT: IT LEAVES THOSE ALONE", "ROCK IN FRONT OF IT THAT CAN'T BE BROKEN", "THE GROUND IN FRONT ISN'T LOADED"};
    /** Breakers with nothing to break: they don't ask for power. */
    static final Set<Long> BREAKER_IDLE = ConcurrentHashMap.newKeySet();
    static final Map<Long, Float> BREAKING = new ConcurrentHashMap<>();
    /** How long a block takes at full speed: a second, and a second more for each point of hardness. */
    public static float breakSeconds(int id) { return 1f + Math.max(0f, Math.min(8f, MarshintineBlockData.hardness(id))); }
    /** Whether the block at (x, y, z) is one a breaker may break, else why not. */
    public static int breakable(Dig d, int x, int y, int z) {
        if (!d.loaded(x, z)) return BREAK_UNLOADED;
        if (d.fluid(x, y, z) != 0) return BREAK_FLUID;
        int id = d.block(x, y, z);
        if (d.flat(x, y, z) != 0 || d.built(id)) return BREAK_KEPT;
        if (id == 0 || id == WALK) return BREAK_EMPTY;
        if (d.hard(id, x, y, z)) return BREAK_HARD;
        return BREAK_OK;
    }
    /** Breaks it into the chests beside the breaker: DUG, WAITED (no room) or STOPPED (nothing it may break). */
    public static int breakBlock(Dig d, int x, int y, int z) {
        if (breakable(d, x, y, z) != BREAK_OK) return STOPPED;
        List<int[]> got = d.drops(d.block(x, y, z), x, y, z);
        if (!d.room(got)) return WAITED;
        d.set(x, y, z, 0); d.store(got);
        return DUG;
    }
    static void breakerTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        long k = key(x, y, z);
        int[] f = front(app.chunkWorld.getMeta(x, y, z));
        int tx = x + f[0], tz = z + f[1];
        Dig d = digOf(app, x, y, z);
        boolean idle = breakable(d, tx, y, tz) != BREAK_OK;
        if (idle != BREAKER_IDLE.contains(k)) { if (idle) BREAKER_IDLE.add(k); else BREAKER_IDLE.remove(k); solveT = 0f; }
        if (idle) { BREAKING.remove(k); return; }
        if (speed <= 0) return;
        int tid = d.block(tx, y, tz);
        float t = BREAKING.getOrDefault(k, 0f) + dt * speed / breakSeconds(tid);
        if (app.worldRng.nextInt(12) == 0) MarshintineParticles.WORLD.blockBreak(tx, y, tz, app.debrisColor(tid));   /* chips of the block it works on */
        if (t < 1f) { BREAKING.put(k, t); return; }
        if (breakBlock(d, tx, y, tz) == WAITED) { BREAKING.put(k, 1f); return; }   /* (waits for room in its chest) */
        BREAKING.put(k, 0f);
    }

    // ---- the shaft clutch (v0.1.239) -----------------------------------------------------------------------------------
    /** A clutch's state with Marshdust on or off: the let-go bit set or cleared, the rest kept. */
    public static int clutchMeta(int meta, boolean powered) { return powered ? meta | CLUTCH_OFF : meta & ~CLUTCH_OFF; }
    static void clutchTick(MarshintineGameApp app, int x, int y, int z) {
        MarshintineMarshdust lg = app.chunkWorld.logic;
        boolean powered = lg != null && lg.powerAt(x, y, z);
        int m = app.chunkWorld.getMeta(x, y, z), want = clutchMeta(m, powered);
        if (want == m) return;
        app.chunkWorld.setMeta(x, y, z, want);
        if (app.net != null) app.net.sendBlock(x, y, z, app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF);
        solveT = 0f;   /* the shafts on either side are worked out afresh */
        SoundEngine.playBlock(171, true);
    }

    // ---- the chest gauge (v0.1.238) ------------------------------------------------------------------------------------
    static final int GAUGE_DUST = MarshintineNewBlocks.MARSHDUST_WIRE;
    /** Each gauge's signal (1..15) by its place; the wires read the last frame's. */
    static volatile Map<Long, Integer> GAUGE_LEVEL = new ConcurrentHashMap<>();
    static Map<Long, Integer> NEXT_GAUGE = new ConcurrentHashMap<>();
    /** The signal a gauge here gives (0 when there's none): read by the Marshdust wires. */
    public static int gaugeAt(int x, int y, int z) { Map<Long, Integer> m = GAUGE_LEVEL; return m.isEmpty() ? 0 : m.getOrDefault(key(x, y, z), 0); }
    /** How full a chest's slots are, 0..1 (each slot counted against its own stack size). */
    public static float fill(int[] ids, int[] counts) {
        if (ids == null || counts == null || ids.length == 0) return 0f;
        float f = 0f;
        for (int i = 0; i < ids.length; i++) if (ids[i] > 0 && counts[i] > 0) f += Math.min(1f, counts[i] / (float) Math.max(1, MarshintineItemRegistry.maxStack(ids[i])));
        return f / ids.length;
    }
    /** The signal for how full: nothing when empty, 1 for a little, 15 when full. */
    public static int level(float fill) { return fill <= 0f ? 0 : Math.max(1, Math.min(15, 1 + (int) Math.floor(fill * 14f + 1e-4f))); }
    /** How full what's at (x, y, z) is, 0..1, or -1 when it's neither a chest nor a machine. */
    static float fillOf(MarshintineGameApp app, int x, int y, int z) {
        int b = app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF, fl = app.chunkWorld.getFlatIfLoaded(x, y, z);
        if (fl == 0 && MarshintineChests.isChest(b)) { String ck = MarshintineStorage.chestKey(x, y, z); int[] ids = app.menu.chestIds.get(ck); return ids == null ? 0f : fill(ids, app.menu.chestCounts.get(ck)); }
        if (isMachine(fl)) { Box bx = BOXES.get(MarshintineStorage.chestKey(x, y, z)); return bx == null ? 0f : Math.min(1f, (bx.inCount + bx.outCount) / (2f * CAPACITY)); }
        return -1f;
    }
    static int gaugeLevel(MarshintineGameApp app, int x, int y, int z) {
        int[] f = front(app.chunkWorld.getMeta(x, y, z));
        float fl = fillOf(app, x + f[0], y, z + f[1]);
        return fl < 0 ? 0 : level(fl);
    }

    // ---- the millwright's bench (v0.1.237) ----------------------------------------------------------------------------------
    /** Each bench's recipe, by its place: the 3x3 grid, then what comes out and how many: 11 numbers. */
    static final Map<String, int[]> BENCHES = new ConcurrentHashMap<>();
    /** The chest slots read as a crafting grid: the first three of each of its top three rows. */
    public static final int[] LAYOUT = {0, 1, 2, 9, 10, 11, 18, 19, 20};
    /** The recipe laid out in a chest's top-left three by three, as 11 numbers, when the game makes this thing from it; else null. */
    public static int[] layoutRecipe(int[] chestIds, int target, MarshintineRecipeGuide.Matcher m) {
        if (target <= 0 || chestIds == null || chestIds.length < 21) return null;
        int[] g = new int[9]; boolean any = false;
        for (int i = 0; i < 9; i++) { g[i] = Math.max(0, chestIds[LAYOUT[i]]); any |= g[i] > 0; }
        if (!any) return null;
        int[] res;
        try { res = m.match(g.clone()); } catch (RuntimeException e) { return null; }
        if (res == null || res.length < 2 || res[0] != target || res[1] <= 0) return null;
        int[] l = Arrays.copyOf(g, 11); l[9] = res[0]; l[10] = res[1];
        return l;
    }
    /** The recipe for this thing that the game finds in these items (enough for one), as 11 numbers, or null. */
    public static int[] learn(Map<Integer, Integer> have, int target, MarshintineRecipeGuide.Matcher m) {
        if (target <= 0 || have.isEmpty()) return null;
        for (MarshintineRecipeGuide.Recipe r : MarshintineRecipeGuide.discover(have, m)) {
            if (r.out() != target) continue;
            int[] l = Arrays.copyOf(r.grid(), 11); l[9] = r.out(); l[10] = r.outCount();
            return l;
        }
        return null;
    }
    /** How many of each thing one batch takes. */
    public static Map<Integer, Integer> needs(int[] recipe) {
        Map<Integer, Integer> m = new TreeMap<>();
        for (int i = 0; i < 9; i++) if (recipe[i] > 0) m.merge(recipe[i], 1, Integer::sum);
        return m;
    }
    static String needsText(int[] recipe) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : needs(recipe).entrySet()) { if (b.length() > 0) b.append(", "); b.append(e.getValue()).append(" ").append(itemName(e.getKey())); }
        return b.toString();
    }
    /** Takes what one batch needs out of a chest's slots; with simulate, only says whether it's all there. */
    public static boolean take(int[] ids, int[] counts, Map<Integer, Integer> needs, boolean simulate) {
        for (Map.Entry<Integer, Integer> e : needs.entrySet()) {
            int have = 0;
            for (int i = 0; i < ids.length; i++) if (ids[i] == e.getKey() && counts[i] > 0) have += counts[i];
            if (have < e.getValue()) return false;
        }
        if (simulate) return true;
        for (Map.Entry<Integer, Integer> e : needs.entrySet()) {
            int left = e.getValue();
            for (int i = 0; i < ids.length && left > 0; i++) {
                if (ids[i] != e.getKey() || counts[i] <= 0) continue;
                int n = Math.min(left, counts[i]); counts[i] -= n; left -= n;
                if (counts[i] <= 0) { counts[i] = 0; ids[i] = 0; }
            }
        }
        return true;
    }
    static void benchTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        String ck = MarshintineStorage.chestKey(x, y, z);
        Box b = BOXES.get(ck);
        if (b != null) {
            emptyBelow(app, b, x, y, z);
            if (b.outCount > 0 && deliver(app, x, y - 1, z, b.out, false, 1)) { if (--b.outCount <= 0) { b.outCount = 0; b.out = 0; } }   /* or onto a belt or chute below */
            if (b.empty()) BOXES.remove(ck);
        }
        int[] r = BENCHES.get(ck);
        if (r == null || speed <= 0) return;
        Box bx = box(ck);
        if (bx.outCount > 0 && (bx.out != r[9] || bx.outCount + r[10] > CAPACITY)) return;   /* full: wait for it to be taken */
        bx.done += dt * speed / BENCH_SECONDS;
        if (bx.done < 1f) return;
        bx.done = 0f;
        if (!MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF)) return;
        String ak = MarshintineStorage.chestKey(x, y + 1, z);
        int[] ids = app.menu.chestIds.get(ak), counts = app.menu.chestCounts.get(ak);
        Map<Integer, Integer> need = needs(r);
        if (ids == null || counts == null || !take(ids, counts, need, true)) return;
        int[] res = BetaMenuSystem.probeRecipe(Arrays.copyOf(r, 9));
        if (res == null || res.length < 2 || res[0] != r[9] || res[1] <= 0) return;   /* (the recipe is checked each time) */
        take(ids, counts, need, false);
        if (app.social != null) app.social.containerChanged(ak);
        bx.out = res[0]; bx.outCount += res[1];
        SoundEngine.playBlock(PLANKS, true);
        emptyBelow(app, bx, x, y, z);
    }
    static Path benchFile;
    static void openBenches(Path realmFolder) {
        BENCHES.clear();
        benchFile = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("benches.txt");
        if (benchFile == null || !Files.isRegularFile(benchFile)) return;
        try {
            for (String l : Files.readAllLines(benchFile)) {
                String[] q = l.trim().split(" ");
                if (q.length < 12) continue;
                try {
                    int[] r = new int[11]; boolean ok = true;
                    for (int i = 0; i < 11; i++) { r[i] = Integer.parseInt(q[i + 1]); if (r[i] < 0 || r[i] > 0 && i != 10 && MarshintineItemRegistry.get(r[i]) == null) ok = false; }
                    if (ok && r[9] > 0 && r[10] > 0 && !needs(r).isEmpty()) BENCHES.put(q[0], r);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static void saveBenches() {
        if (benchFile == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, int[]> e : BENCHES.entrySet()) { StringBuilder b = new StringBuilder(e.getKey()); for (int v : e.getValue()) b.append(' ').append(v); lines.add(b.toString()); }
        try { MarshintineRegionStorage.writeAtomic(benchFile, lines); } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- the sorting gate (v0.1.236) -----------------------------------------------------------------------------------
    /** What each sorting gate sorts out, by its place. */
    static final Map<String, Integer> SORTS = new ConcurrentHashMap<>();
    static int sample(int x, int y, int z) { return SORTS.getOrDefault(MarshintineStorage.chestKey(x, y, z), 0); }
    /** The way a gate set to meta sends this thing: a quarter turn right when it's what the gate sorts out (named or enchanted things never match). */
    public static int sortedWay(int meta, int sample, int id, int tag) { return sample > 0 && tag == 0 && id == sample ? quarter(meta) : meta; }
    static Path sortFile;
    static void openSorts(Path realmFolder) {
        SORTS.clear();
        sortFile = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("sorters.txt");
        if (sortFile == null || !Files.isRegularFile(sortFile)) return;
        try {
            for (String l : Files.readAllLines(sortFile)) {
                String[] q = l.trim().split(" ");
                if (q.length < 2) continue;
                try { int id = Integer.parseInt(q[1]); if (id > 0 && MarshintineItemRegistry.get(id) != null) SORTS.put(q[0], id); } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static void saveSorts() {
        if (sortFile == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : SORTS.entrySet()) if (e.getValue() > 0) lines.add(e.getKey() + " " + e.getValue());
        try { MarshintineRegionStorage.writeAtomic(sortFile, lines); } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- platform stops (v0.1.235) ------------------------------------------------------------------------------------
    static boolean open(World w, int x, int y, int z) { int b = w.block(x, y, z); return (b == 0 || b == WALK || water(b)) && w.flat(x, y, z) == 0; }
    /** The stop this one runs to: straight up first, then along its facing; {x, y, z, open cells between, 1 when it's a lift}, or null. */
    public static int[] partner(World w, int x, int y, int z, int meta) {
        for (int k = 1; k <= PLATFORM_REACH; k++) {
            if (w.flat(x, y + k, z) == STOP) { if (k >= 5) return new int[]{x, y + k, z, k - 1, 1}; break; }
            if (!open(w, x, y + k, z)) break;
        }
        int[] f = front(meta);
        for (int k = 1; k <= PLATFORM_REACH; k++) {
            int ax = x + f[0] * k, az = z + f[1] * k;
            if (w.flat(ax, y, az) == STOP) return k >= 2 ? new int[]{ax, y, az, k - 1, 0} : null;
            if (!open(w, ax, y, az)) return null;
        }
        return null;
    }
    /** How far a deck goes between its stops: every open cell on a level, and on a lift low enough that you fit under the top stop. */
    public static double travel(int cells, boolean lift) { return Math.max(0, lift ? cells - 3 : cells - 1); }
    /** One step of a deck's run: {t, dir, wait}. It runs at PLATFORM_SPEED times the shaft speed and waits PLATFORM_WAIT at each end. */
    public static double[] shuttle(double t, int dir, double wait, double tmax, float speed, float dt) {
        if (speed <= 0) return new double[]{t, dir, wait};
        if (wait > 0) return new double[]{t, dir, Math.max(0, wait - dt)};
        t += dir * PLATFORM_SPEED * speed * dt;
        if (t >= tmax) return new double[]{tmax, -1, PLATFORM_WAIT};
        if (t <= 0) return new double[]{0, 1, PLATFORM_WAIT};
        return new double[]{t, dir, 0};
    }
    /** Whether someone with feet at (px, py, pz) stands on a deck whose top middle is (cx, top, cz). */
    public static boolean onDeck(double cx, double top, double cz, double px, double py, double pz) {
        return Math.abs(px - cx) <= 0.8 && Math.abs(pz - cz) <= 0.8 && py >= top - 0.4 && py <= top + 0.3;
    }
    static final class Deck { double t, wait, cx, top, cz, dx, dy, dz; int dir = 1; boolean seen; }
    static final Map<Long, Deck> DECKS = new ConcurrentHashMap<>();
    static void stopTick(MarshintineGameApp app, int x, int y, int z, float dt) {
        World w = of(app);
        int[] pr = partner(w, x, y, z, app.chunkWorld.getMeta(x, y, z));
        if (pr == null) return;
        boolean lift = pr[4] == 1;
        long ka = key(x, y, z), kb = key(pr[0], pr[1], pr[2]);
        boolean origin = lift || ka < kb;   /* the lower stop of a lift, else the smaller key, works out where the deck is */
        int ox = origin ? x : pr[0], oy = origin ? y : pr[1], oz = origin ? z : pr[2], ex = origin ? pr[0] : x, ez = origin ? pr[2] : z;
        long pk = key(ox, oy, oz);
        Deck d = DECKS.computeIfAbsent(pk, k -> new Deck());
        if (d.seen) return;   /* the other stop has run it this frame */
        d.seen = true;
        float sp = Math.max(speedAt(x, y, z), speedAt(pr[0], pr[1], pr[2]));
        double[] r = shuttle(d.t, d.dir, d.wait, travel(pr[3], lift), sp, dt);
        d.t = r[0]; d.dir = (int) r[1]; d.wait = r[2];
        int sx = Integer.signum(ex - ox), sz = Integer.signum(ez - oz);
        double cx = lift ? ox + 0.5 : ox + 0.5 + sx * (1 + d.t), cz = lift ? oz + 0.5 : oz + 0.5 + sz * (1 + d.t), top = lift ? oy + 1.5 + d.t : oy + 0.5;
        if (d.cx != 0 || d.top != 0 || d.cz != 0) { d.dx = cx - d.cx; d.dy = top - d.top; d.dz = cz - d.cz; }
        if (Math.abs(d.dx) > 1 || Math.abs(d.dy) > 1 || Math.abs(d.dz) > 1) d.dx = d.dy = d.dz = 0;
        d.cx = cx; d.top = top; d.cz = cz;
    }
    /** The game's side, called from the player's movement: {dx, top, dz, rise per second} for the deck you stand on, or null. */
    public static double[] carry(MarshintineGameApp app, float dt) {
        if (DECKS.isEmpty()) return null;
        for (Deck d : DECKS.values()) if (d.seen && onDeck(d.cx, d.top, d.cz, app.px, app.py, app.pz)) return new double[]{d.dx, d.top, d.dz, dt > 0 ? d.dy / dt : 0};
        return null;
    }
    static List<float[]> deckModel() {
        List<float[]> l = new ArrayList<>();
        l.add(p(0, 0, 0, 16, 8, 16, W, OAK, 1f));
        for (int k = 0; k < 4; k++) l.add(p(0, 7.95f, 1.5f + k * 4, 16, 8.15f, 2.2f + k * 4, W, DARK, 1f));   /* the plank seams */
        l.add(p(-0.1f, 1, -0.1f, 16.1f, 2.5f, 16.1f, M, IRON, 0.9f));   /* an iron band round it */
        return l;
    }

    // ---- the turntable (v0.1.234) ------------------------------------------------------------------------------------
    /** What a turntable turns: things that face a way. */
    public static boolean turns(int flat) { return flat == BELT || flat == FAN || flat == BELLOWS; }
    /** A quarter turn clockwise of a facing meta, keeping any other bits. */
    public static int quarter(int meta) { return (meta & ~3) | ((meta + 1) & 3); }
    static final Map<Long, Float> TURNED = new ConcurrentHashMap<>();
    static void turntableTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        if (speed <= 0) return;
        InfiniteChunkWorld cw = app.chunkWorld;
        if (!app.spectator && app.riding == null && Math.floor(app.px) == x && Math.floor(app.pz) == z && app.py >= y + 0.95 && app.py < y + 1.3) app.yaw += SPIN_DEG * speed * dt;   /* whoever stands on it turns with it */
        long k = key(x, y, z);
        float t = TURNED.getOrDefault(k, 0f) + dt * speed / TURN_SECONDS;
        if (t < 1f) { TURNED.put(k, t); return; }
        TURNED.put(k, 0f);
        int on = cw.getFlatIfLoaded(x, y + 1, z);
        if (!turns(on)) return;
        cw.setMeta(x, y + 1, z, quarter(cw.getMeta(x, y + 1, z)));
        if (app.net != null) app.net.sendBlock(x, y + 1, z, cw.getBlockIfLoaded(x, y + 1, z) & 0xFF);
        SoundEngine.playBlock(PLANKS, false);
        solveT = 0f;
    }

    // ---- the lift winch (v0.1.233) -----------------------------------------------------------------------------------
    /** How many blocks of open shaft are under a winch (open air, water or walk-through things), up to WINCH_REACH. */
    public static int shaftDepth(World w, int x, int y, int z) {
        int d = 0;
        for (int k = 1; k <= WINCH_REACH; k++) {
            int b = w.block(x, y - k, z), f = w.flat(x, y - k, z);
            if (!(b == 0 || b == WALK || water(b)) || f != 0 && f != BELT) break;
            d = k;
        }
        return d;
    }
    /** The winch a player at (px, py, pz) hangs from: the first winch straight above within reach through open shaft, else null. {x, y, z} */
    public static int[] winchAbove(World w, double px, double py, double pz) {
        int x = (int) Math.floor(px), z = (int) Math.floor(pz), y0 = (int) Math.floor(py);
        if (Math.abs(px - (x + 0.5)) > 0.42 || Math.abs(pz - (z + 0.5)) > 0.42) return null;   /* in the shaft, not at its edge */
        for (int y = y0; y <= y0 + WINCH_REACH; y++) {
            int f = w.flat(x, y, z);
            if (f == WINCH) return new int[]{x, y, z};
            int b = w.block(x, y, z);
            if (!(b == 0 || b == WALK || water(b)) || f != 0 && f != BELT) return null;
        }
        return null;
    }
    /** The rise a powered winch gives: up with Jump, down with Sneak, held still with neither; NaN when it isn't holding you. */
    public static double liftVy(float speed, boolean up, boolean down) {
        if (speed <= 0) return Double.NaN;
        if (up && !down) return LIFT_UP * speed;
        if (down && !up) return -LIFT_DOWN * speed;
        return 0.0;
    }
    /** Who the winches hold this frame (for the rope drawn down to them). */
    static final Map<Long, double[]> HOLDING = new ConcurrentHashMap<>();
    /** The game's side: called from the player's movement. */
    public static double liftVy(MarshintineGameApp app, boolean up, boolean down) {
        HOLDING.clear();
        if (app.chunkWorld == null || FOUND.isEmpty()) return Double.NaN;
        int[] wc = winchAbove(of(app), app.px, app.py, app.pz);
        if (wc == null || wc[1] - app.py < 1.9) return Double.NaN;   /* (a winch right overhead is only a ceiling) */
        double v = liftVy(speedAt(wc[0], wc[1], wc[2]), up, down);
        if (!Double.isNaN(v)) HOLDING.put(key(wc[0], wc[1], wc[2]), new double[]{app.px, app.py + 1.85, app.pz});
        return v;
    }

    // ---- the mixing vat (v0.1.232) ------------------------------------------------------------------------------------
    /** What the vat colours: Heather Wool and white harling. */
    public static boolean vatBase(int id) { return id == WOOL || id == VAT_WHITE_HARLING; }
    /** A dye (or a natural colouring, as bone, wheat, peat or charcoal) that the crafting grid colours Heather Wool with. */
    public static boolean colourant(int id) {
        if (id <= 0 || vatBase(id)) return false;
        int[] r = MarshintineColour.recipe(new int[]{WOOL, id}, 1, 2);
        return r != null && MarshintineColour.isWool(r[0]);
    }
    /** What one piece of this becomes with this dye (as the crafting grid would), or null when they don't go together. */
    public static int[] vatResult(int base, int dye) {
        if (!vatBase(base) || !colourant(dye)) return null;
        int[] r = MarshintineColour.recipe(new int[]{base, dye}, 1, 2);
        return r == null || r[0] == base ? null : new int[]{r[0], 1};
    }
    public static boolean takesDye(Box b, int dye) { return colourant(dye) && (b == null || b.dyeLeft <= 0 || b.dye == dye) && (b == null ? 0 : b.dyeLeft) + VAT_DYE_PIECES <= VAT_DYE_MAX; }
    public static void addDye(Box b, int dye) { if (b.dyeLeft <= 0) b.dye = dye; b.dyeLeft += VAT_DYE_PIECES; }
    static boolean vatReady(Box b) {
        if (b == null || b.inCount <= 0 || b.dyeLeft <= 0) return false;
        int[] r = vatResult(b.in, b.dye);
        return r != null && (b.outCount == 0 || b.out == r[0]) && b.outCount + 1 <= CAPACITY;
    }
    /** Colours one piece every VAT_SECONDS, using one share of its dye. True when one came out. */
    static boolean vatStep(Box b, float speed, float dt) {
        if (speed <= 0 || !vatReady(b)) return false;
        b.done += dt * speed / VAT_SECONDS;
        if (b.done < 1f) return false;
        b.done = 0f;
        int[] r = vatResult(b.in, b.dye);
        b.inCount--; if (b.inCount <= 0) { b.in = 0; b.inCount = 0; }
        b.dyeLeft--; if (b.dyeLeft <= 0) { b.dyeLeft = 0; b.dye = 0; }
        b.out = r[0]; b.outCount++;
        return true;
    }
    static void dyeFromAbove(MarshintineGameApp app, Box b, int x, int y, int z) {
        if (!MarshintineChests.isChest(app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF)) return;
        String ck = MarshintineStorage.chestKey(x, y + 1, z);
        int[] ids = app.menu.chestIds.get(ck), counts = app.menu.chestCounts.get(ck);
        if (ids == null || counts == null || b.dyeLeft > VAT_DYE_PIECES) return;   /* keep a little ahead, not the whole chest */
        for (int i = 0; i < ids.length; i++) {
            if (counts[i] <= 0 || !takesDye(b, ids[i])) continue;
            addDye(b, ids[i]); counts[i]--; if (counts[i] <= 0) { counts[i] = 0; ids[i] = 0; }
            if (app.social != null) app.social.containerChanged(ck);
            return;
        }
    }

    // ---- the bellows (v0.1.230) ---------------------------------------------------------------------------------------
    /** How much faster a kiln works for the bellows beside it: 1 + the speed of each, at most BELLOWS_MAX. */
    public interface Near { int flat(int x, int y, int z); float speed(int x, int y, int z); }
    public static float kilnBoost(Near n, int x, int y, int z) {
        float b = 1f;
        for (int[] d : BESIDE) if (n.flat(x + d[0], y + d[1], z + d[2]) == BELLOWS) b += Math.max(0f, Math.min(1f, n.speed(x + d[0], y + d[1], z + d[2])));
        return Math.min(BELLOWS_MAX, b);
    }
    /** The game's side: called by the kilns each frame. */
    public static float kilnBoost(InfiniteChunkWorld w, int x, int y, int z) {
        if (w == null || SPEED.isEmpty()) return 1f;
        return kilnBoost(new Near() { public int flat(int a, int b, int c) { return w.getFlatIfLoaded(a, b, c); } public float speed(int a, int b, int c) { return speedAt(a, b, c); } }, x, y, z);
    }

    // ---- the power update (v0.1.229) --------------------------------------------------------------------------------
    /** Plant things a composter takes and a biofuel generator burns. */
    public static boolean compostable(int id) {
        return id == 5 || id == 97 || id == 23 || id == 100 || id == 99 || id == 101 || id == 102 || id == 9 || id == 932 || id >= 1182 && id <= 1187
                || id == MarshintineFarm.BARLEY_SEEDS || id == MarshintineFarm.NEEP || id == MarshintineFarm.TATTIE || id == MarshintineFarm.COMPOST || id == MarshintinePumpkins.PUMPKIN_SEEDS
                || MarshintineWoods.isLeaves(id) || MarshintineWoods.isSapling(id);
    }
    /** Seconds one of this burns in the biofuel generator: plant matter and wood (its own fuel time), never sulphur, soil or lava. */
    public static float burnSeconds(int id) {
        if (id == SULFUR || id == LAVA_BUCKET || id == 1 || id == 2 || id <= 0) return 0f;
        if (compostable(id)) return 6f;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        return d == null || d.fuelTicks <= 0 ? 0f : d.fuelTicks / 20f;
    }
    /** A composter's step: each thing takes COMPOST_SECONDS; every fourth makes a bone meal. True when a meal came out. */
    static boolean compost(Box b, float speed, float dt) {
        if (b.inCount <= 0 || speed <= 0f || !compostable(b.in)) return false;
        if (b.outCount > 0 && b.out != BONE_MEAL || b.outCount >= CAPACITY) return false;
        b.done += dt * speed / COMPOST_SECONDS;
        if (b.done < 1f) return false;
        b.done = 0f; b.inCount--; if (b.inCount <= 0) { b.in = 0; b.inCount = 0; }
        if (++b.level < COMPOST_PER_MEAL) return false;
        b.level = 0; b.out = BONE_MEAL; b.outCount++;
        return true;
    }
    /** A generator's fire: burns down what's lit, lights the next when it's out. done = seconds of fire left. */
    public static void burn(Box b, float dt) {
        if (b.done > 0) { b.done = Math.max(0f, b.done - dt); return; }
        if (b.inCount <= 0) return;
        float t = burnSeconds(b.in);
        if (t <= 0) return;
        b.done = t; b.inCount--; if (b.inCount <= 0) { b.in = 0; b.inCount = 0; }
    }
    static String batteryText(String key, float flow) {
        float c = charge(key);
        return "THE FLYWHEEL BATTERY: " + Math.round(c * 100f / BATTERY_CAPACITY) + "% (" + Math.round(c) + " OF " + Math.round(BATTERY_CAPACITY) + ")" + (flow > 0 ? ", TAKING IN " + fmt(flow) + " A SECOND" : flow < 0 ? ", GIVING " + fmt(-flow) + " A SECOND" : "");
    }
    static Path batteryFile;
    static void openBatteries(Path realmFolder) {
        CHARGE.clear(); FLOW.clear();
        batteryFile = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("batteries.txt");
        if (batteryFile == null || !Files.isRegularFile(batteryFile)) return;
        try {
            for (String l : Files.readAllLines(batteryFile)) {
                String[] q = l.trim().split(" ");
                if (q.length < 2) continue;
                try { float c = Float.parseFloat(q[1]); if (Float.isFinite(c) && c > 0) CHARGE.put(q[0], Math.min(BATTERY_CAPACITY, c)); } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static void saveBatteries() {
        if (batteryFile == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Float> e : CHARGE.entrySet()) if (e.getValue() > 0) lines.add(e.getKey() + " " + e.getValue());
        try { MarshintineRegionStorage.writeAtomic(batteryFile, lines); } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- the Void link (v0.1.228) ---------------------------------------------------------------------------------------
    /** Networks found this frame (a network is looked up once a frame, however many things go into it). */
    static final Map<String, MarshintineVoidNet.Net> NETS = new HashMap<>();
    static MarshintineVoidNet.Net netAt(MarshintineGameApp app, int x, int y, int z) {
        String k = x + "," + y + "," + z;
        MarshintineVoidNet.Net n = NETS.get(k);
        if (n == null) { n = MarshintineVoidNet.discover(app.veil.blocks, x, y, z); NETS.put(k, n); }
        return n;
    }
    /**
     * Moves up to budget things from a vault into a network: kinds in the order they came, never more than the network
     * has room for. Returns how many moved.
     */
    public static int pushToNet(Vault v, MarshintineVoidNet.State st, MarshintineVoidNet.Net n, int budget) {
        if (!n.powered()) return 0;
        int moved = 0;
        for (Iterator<Map.Entry<Integer, Long>> it = v.items.entrySet().iterator(); it.hasNext() && moved < budget; ) {
            Map.Entry<Integer, Long> e = it.next();
            if (BetaMenuSystem.tagged(e.getKey()) || MarshintineVoidNet.cellTier(e.getKey()) >= 0) continue;
            int want = (int) Math.min(e.getValue(), budget - moved);
            int put = MarshintineVoidNet.insert(st, n, e.getKey(), want);
            if (put <= 0) continue;
            moved += put;
            if (e.getValue() - put <= 0) it.remove(); else e.setValue(e.getValue() - put);
        }
        return moved;
    }
    static final Map<Long, Float> LINKED = new ConcurrentHashMap<>();
    /** A vault touching a part of a powered network sends its hoard on, 64 a second. */
    static void vaultTick(MarshintineGameApp app, int x, int y, int z, float dt) {
        long k = key(x, y, z);
        float t = LINKED.getOrDefault(k, 0f) + dt;
        if (t < 1f) { LINKED.put(k, t); return; }
        LINKED.put(k, 0f);
        Vault v = VAULTS.get(MarshintineStorage.chestKey(x, y, z));
        if (v == null || v.items.isEmpty()) return;
        for (int[] d : BESIDE) {
            int cx = x + d[0], cy = y + d[1], cz = z + d[2];
            if (app.chunkWorld.getFlatIfLoaded(cx, cy, cz) != 0 || !MarshintineVoidNet.isPart(app.chunkWorld.getBlockIfLoaded(cx, cy, cz), app.chunkWorld.getMeta(cx, cy, cz))) continue;
            if (pushToNet(v, MarshintineVoidNet.state, netAt(app, cx, cy, cz), NET_PUSH) > 0) return;
        }
    }

    // ---- pebbles and paving (v0.1.228) ------------------------------------------------------------------------------
    /** A little heap of rounded pebbles, grey, blue and brown. */
    public static int[] pebbleIcon(int S) {
        int[] t = new int[S * S];
        Random r = new Random(1290L);
        int[] cols = {0x9A9890, 0x7E8A96, 0xA08A70, 0x6E6C68, 0xB8B4AA};
        for (int g = 0; g < 11; g++) {
            double cx = 0.2 + r.nextDouble() * 0.6, cy = 0.45 + r.nextDouble() * 0.4, rad = 0.09 + r.nextDouble() * 0.05;
            int c = cols[r.nextInt(cols.length)];
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                double u = (x + 0.5) / S - cx, v = ((y + 0.5) / S - cy) * 1.25, d = Math.sqrt(u * u + v * v);
                if (d > rad) continue;
                float lit = (float) (1.05 - (u + v) * 1.6 - d / rad * 0.25);
                t[y * S + x] = 0xFF000000 | shade(c, lit);
            }
        }
        return t;
    }
    static int shade(int rgb, float f) {
        int rr = Math.min(255, Math.max(0, (int) (((rgb >> 16) & 255) * f))), gg = Math.min(255, Math.max(0, (int) (((rgb >> 8) & 255) * f))), bb = Math.min(255, Math.max(0, (int) ((rgb & 255) * f)));
        return rr << 16 | gg << 8 | bb;
    }
    /** The paving's face: pebbles set close in dark mortar, each its own shade, catching the light at the top. Tiles seamlessly. */
    public static int[] pavingFace(int S) {
        int[] t = new int[S * S];
        int n = 3;   /* pebbles across (big enough to read as pebbles at 16 pixels) */
        double[][] cx = new double[n][n], cy = new double[n][n]; int[][] col = new int[n][n];
        Random r = new Random(477L);
        int[] cols = {0x9A978E, 0x7C8894, 0xA08868, 0x75736E, 0xB2AEA2, 0x8E8A72, 0x6F7C86};
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { cx[i][j] = (i + 0.25 + r.nextDouble() * 0.5) / n; cy[i][j] = (j + 0.25 + r.nextDouble() * 0.5) / n; col[i][j] = cols[r.nextInt(cols.length)]; }
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            double u = (x + 0.5) / S, v = (y + 0.5) / S, best = 9, second = 9; int bi = 0, bj = 0; double bx = 0, by = 0;
            for (int i = -1; i <= n; i++) for (int j = -1; j <= n; j++) {
                int ii = Math.floorMod(i, n), jj = Math.floorMod(j, n);
                double px = cx[ii][jj] + Math.floorDiv(i, n), py = cy[ii][jj] + Math.floorDiv(j, n);
                double d = Math.hypot(u - px, v - py);
                if (d < best) { second = best; best = d; bi = ii; bj = jj; bx = u - px; by = v - py; } else if (d < second) second = d;
            }
            double edge = second - best;
            if (edge < 0.05) { t[y * S + x] = 0xFF000000 | shade(0x4A4640, 0.85f + (float) (edge * 4)); continue; }   /* the mortar */
            float lit = (float) (1.02 - (bx + by) * 1.6 + Math.min(edge, 0.12) * 1.5 + (((x * 7 + y * 13) % 5) - 2) * 0.015);
            t[y * S + x] = 0xFF000000 | shade(col[bi][bj], lit);
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_PAVING, pavingFace(16)); }

    // ---- the Delving Frame (v0.1.227) ---------------------------------------------------------------------------------
    /** A frame's progress: the layer it's working, how far across it, its heat, how long it still has to cool, how much it has dug. */
    public static final class Delve { public int layer = Integer.MIN_VALUE, idx, stop; public float heat, cool; public long dug; public boolean waiting; }
    static final Map<String, Delve> DELVES = new LinkedHashMap<>();
    static final Map<Long, Float> DELVE_T = new ConcurrentHashMap<>();
    static Path delveFile, vaultFile;
    public static Delve delve(String key) { return DELVES.computeIfAbsent(key, k -> new Delve()); }
    /** Whether a frame wants power: digging, not cooling, not waiting, not done. */
    static boolean delving(String key) { Delve d = DELVES.get(key); return d == null || d.stop == GOING && !d.waiting && d.cool <= 0; }
    /** The place in the chunk of step i of a layer (a back-and-forth sweep): {dx, dz} from the chunk's corner. */
    public static int[] sweep(int i) { int row = i / 16, col = i % 16; return new int[]{row, (row & 1) == 0 ? col : 15 - col}; }
    /**
     * One turn of the frame at (x, y, z): the next block of its chunk to dig, from the layer under it down. Open ground,
     * bedrock and what it leaves cost nothing; water and lava it seals with cobblestone. Returns DUG, WAITED or STOPPED
     * (it has reached the bottom).
     */
    public static int delve(Dig d, Delve st, int x, int y, int z) {
        if (st.stop != GOING) return STOPPED;
        if (st.layer == Integer.MIN_VALUE) { st.layer = y - 1; st.idx = 0; }
        int x0 = Math.floorDiv(x, 16) * 16, z0 = Math.floorDiv(z, 16) * 16;
        for (int budget = 0; budget < 6000; budget++) {
            if (st.layer < d.minY()) return stop(st, STOP_DEEP);
            if (st.idx >= 256) { st.layer--; st.idx = 0; continue; }
            int[] c = sweep(st.idx);
            int bx = x0 + c[0], bz = z0 + c[1], by = st.layer;
            if (!d.loaded(bx, bz)) { st.waiting = true; return WAITED; }
            if (d.fluid(bx, by, bz) != 0) { d.set(bx, by, bz, COBBLE); st.idx++; st.waiting = false; return DUG; }   /* sealed, and left */
            int id = d.block(bx, by, bz);
            if (id == 0 && d.flat(bx, by, bz) == 0) { st.idx++; continue; }
            if (d.flat(bx, by, bz) != 0 || d.built(id) || d.hard(id, bx, by, bz)) { st.idx++; continue; }   /* left as it is */
            List<int[]> got = d.drops(id, bx, by, bz);
            if (!d.room(got)) { st.waiting = true; return WAITED; }
            d.set(bx, by, bz, 0); d.store(got); st.idx++; st.dug++; st.waiting = false;
            return DUG;
        }
        return DUG;
    }
    static int stop(Delve st, int why) { st.stop = why; st.waiting = false; return STOPPED; }
    /** A dig's heat; true when it overheats (sure at full heat, a growing chance past seven tenths). */
    public static boolean warm(Delve st, Random rng) {
        st.heat = Math.min(FULL_HEAT, st.heat + HEAT_PER_DIG);
        if (st.heat >= FULL_HEAT || st.heat > RISKY_HEAT && rng.nextFloat() < (st.heat - RISKY_HEAT) / 300f) { st.cool = COOL_SECONDS; return true; }
        return false;
    }
    /** Cooling over dt (twice as fast with water beside it), and the cool-down after an overheat. */
    public static void cool(Delve st, float dt, boolean water) {
        float k = water ? 2f : 1f;
        st.heat = Math.max(0f, st.heat - dt * COOL_PER_SECOND * k);
        if (st.cool > 0) st.cool = Math.max(0f, st.cool - dt * k);
    }
    static String describeDelve(Delve st, int y, String power) {
        if (st == null || st.layer == Integer.MIN_VALUE) return "THE DELVING FRAME HASN'T STARTED (" + power + "). IT DIGS OUT ITS CHUNK UNDER IT INTO A SPOIL VAULT BESIDE IT";
        String where = (y - st.layer) + " LAYERS DOWN (Y " + st.layer + "), " + Math.round(st.idx * 100f / 256f) + "% ACROSS, " + String.format(Locale.ROOT, "%,d", st.dug) + " DUG";
        String heat = " HEAT " + Math.round(st.heat) + "%";
        if (st.stop != GOING) return "THE DELVING FRAME HAS REACHED BEDROCK: " + String.format(Locale.ROOT, "%,d", st.dug) + " DUG";
        if (st.cool > 0) return "THE DELVING FRAME IS COOLING (" + Math.round(st.cool) + " SECONDS): " + where + "," + heat;
        if (st.waiting) return "THE DELVING FRAME IS WAITING: IT NEEDS A SPOIL VAULT (OR A CHEST WITH ROOM) BESIDE IT. " + where;
        return "THE DELVING FRAME: " + where + "," + heat + ", " + power;
    }
    static final int[][] BESIDE = {{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};
    static String vaultBeside(MarshintineGameApp app, int x, int y, int z) {
        for (int[] d : BESIDE) if (app.chunkWorld.getFlatIfLoaded(x + d[0], y + d[1], z + d[2]) == VAULT) return MarshintineStorage.chestKey(x + d[0], y + d[1], z + d[2]);
        return null;
    }
    static boolean waterBeside(MarshintineGameApp app, int x, int y, int z) {
        for (int[] d : BESIDE) if (water(app.chunkWorld.getBlockIfLoaded(x + d[0], y + d[1], z + d[2]) & 0xFF)) return true;
        return false;
    }
    static void delveTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        String ck = MarshintineStorage.chestKey(x, y, z);
        Delve st = delve(ck);
        boolean wet = waterBeside(app, x, y, z);
        boolean wasCooling = st.cool > 0;
        cool(st, dt, wet);
        if (wasCooling) {
            if (app.worldRng.nextInt(4) == 0) MarshintineParticles.WORLD.campfire(x, y, z, dt * 4);
            if (st.cool <= 0) solveT = 0f;
            return;
        }
        if (st.stop != GOING) return;
        long k = key(x, y, z);
        boolean waiting = st.waiting;
        float t = DELVE_T.getOrDefault(k, 0f) + dt * (waiting ? 1f : speed) / DELVE_SECONDS;
        if (!waiting && speed <= 0) return;
        if (t < 1f) { DELVE_T.put(k, t); return; }
        DELVE_T.put(k, 0f);
        String vk = vaultBeside(app, x, y, z);
        Dig base = digOf(app, x, y, z);
        Dig dg = new Dig() {   /* into the vault beside it (else a chest), down to bedrock */
            public int block(int a, int b, int c) { return base.block(a, b, c); }
            public int flat(int a, int b, int c) { return base.flat(a, b, c); }
            public boolean loaded(int a, int c) { return base.loaded(a, c); }
            public int fluid(int a, int b, int c) { return base.fluid(a, b, c); }
            public boolean ore(int id) { return base.ore(id); }
            public boolean hard(int id, int a, int b, int c) { return base.hard(id, a, b, c); }
            public boolean built(int id) { return base.built(id); }
            public List<int[]> drops(int id, int a, int b, int c) { return base.drops(id, a, b, c); }
            public boolean room(List<int[]> stacks) { return vk != null || base.room(stacks); }
            public void store(List<int[]> stacks) { if (vk == null) { base.store(stacks); return; } Vault v = vault(vk); for (int[] s : stacks) v.add(s[0], s[1]); }
            public void set(int a, int b, int c, int id) { base.set(a, b, c, id); }
            public int minY() { return InfiniteChunkWorld.floorY(); }
        };
        int r = delve(dg, st, x, y, z);
        if (r == DUG && warm(st, app.worldRng)) {
            solveT = 0f;
            SoundEngine.playBlock(39, false);
            if (Math.abs(app.px - x) < 48 && Math.abs(app.pz - z) < 48) app.chat.addMessage("THE DELVING FRAME HAS OVERHEATED AND STOPPED TO COOL" + (wet ? "" : ". WATER BESIDE IT WOULD COOL IT FASTER"));
        }
        if (r != DUG || waiting) solveT = 0f;
    }
    static void openDelving(Path realmFolder) {
        DELVES.clear(); VAULTS.clear(); DELVE_T.clear();
        Path dir = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder);
        delveFile = dir == null ? null : dir.resolve("delving.txt"); vaultFile = dir == null ? null : dir.resolve("vaults.txt");
        try {
            if (delveFile != null && Files.isRegularFile(delveFile)) for (String l : Files.readAllLines(delveFile)) {
                String[] q = l.trim().split(" ");
                if (q.length < 7) continue;
                try {
                    Delve d = new Delve();
                    d.layer = Integer.parseInt(q[1]); d.idx = Math.max(0, Math.min(256, Integer.parseInt(q[2])));
                    float h = Float.parseFloat(q[3]), c = Float.parseFloat(q[4]);
                    d.heat = Float.isFinite(h) ? Math.max(0f, Math.min(FULL_HEAT, h)) : 0f; d.cool = Float.isFinite(c) ? Math.max(0f, Math.min(COOL_SECONDS, c)) : 0f;
                    d.dug = Math.max(0L, Long.parseLong(q[5]));
                    int st = Integer.parseInt(q[6]); d.stop = st == STOP_DEEP ? STOP_DEEP : GOING;
                    if (d.layer < InfiniteChunkWorld.MIN_Y - 1 || d.layer >= InfiniteChunkWorld.MAX_Y) d.layer = Integer.MIN_VALUE;
                    DELVES.put(q[0], d);
                } catch (NumberFormatException ignored) { }
            }
            if (vaultFile != null && Files.isRegularFile(vaultFile)) for (String l : Files.readAllLines(vaultFile)) {
                String[] q = l.trim().split(" ");
                if (q.length < 2) continue;
                Vault v = new Vault(); v.bin = q[1].equals("1");
                for (int i = 2; i < q.length; i++) {
                    String[] kv = q[i].split(":");
                    if (kv.length != 2) continue;
                    try { int id = Integer.parseInt(kv[0]); long n = Long.parseLong(kv[1]); if (n > 0 && MarshintineItemRegistry.get(id) != null) v.items.put(id, Math.min(VAULT_MAX, n)); } catch (NumberFormatException ignored) { }
                }
                VAULTS.put(q[0], v);
            }
        } catch (Exception e) { System.err.println("[INDUSTRY] " + e); }
    }
    static void saveDelving() {
        try {
            if (delveFile != null) {
                List<String> lines = new ArrayList<>();
                for (Map.Entry<String, Delve> e : DELVES.entrySet()) { Delve d = e.getValue(); if (d.layer != Integer.MIN_VALUE) lines.add(e.getKey() + " " + d.layer + " " + d.idx + " " + d.heat + " " + d.cool + " " + d.dug + " " + d.stop); }
                MarshintineRegionStorage.writeAtomic(delveFile, lines);
            }
            if (vaultFile != null) {
                List<String> lines = new ArrayList<>();
                for (Map.Entry<String, Vault> e : VAULTS.entrySet()) {
                    Vault v = e.getValue();
                    if (v.items.isEmpty() && !v.bin) continue;
                    StringBuilder sb = new StringBuilder(e.getKey()).append(' ').append(v.bin ? 1 : 0);
                    for (Map.Entry<Integer, Long> it : v.items.entrySet()) sb.append(' ').append(it.getKey()).append(':').append(it.getValue());
                    lines.add(sb.toString());
                }
                MarshintineRegionStorage.writeAtomic(vaultFile, lines);
            }
        } catch (Exception ex) { System.err.println("[INDUSTRY] " + ex); }
    }

    // ---- the winnowing fan (v0.1.226) ---------------------------------------------------------------------------------
    /** What the fan does to a thing in each of the blocks before it: -1 nothing (blocked), else AIR_STREAM, WASH or BAKE. */
    public interface Air { boolean open(int x, int y, int z); boolean water(int x, int y, int z); boolean hot(int x, int y, int z); }
    public static int[] stream(Air a, int meta, int x, int y, int z) {
        int[] f = front(meta), out = new int[FAN_RANGE];
        int state = AIR_STREAM;
        for (int i = 0; i < FAN_RANGE; i++) {
            int cx = x + f[0] * (i + 1), cz = z + f[1] * (i + 1);
            if (a.water(cx, y, cz)) { state = WASH; out[i] = WASH; continue; }
            if (a.hot(cx, y, cz)) { state = BAKE; out[i] = BAKE; continue; }
            if (!a.open(cx, y, cz)) { for (int j = i; j < FAN_RANGE; j++) out[j] = -1; break; }
            out[i] = state;
        }
        return out;
    }
    static int[] stream(World w, int meta, int x, int y, int z) {
        return stream(new Air() {
            public boolean open(int bx, int by, int bz) { int b = w.block(bx, by, bz), fl = w.flat(bx, by, bz); return (b == 0 || b == WALK) && (fl == 0 || fl == BELT); }
            public boolean water(int bx, int by, int bz) { return MarshintineIndustry.water(w.block(bx, by, bz)) && !MarshintineLava.isLava((byte) w.block(bx, by, bz), w.meta(bx, by, bz)); }
            public boolean hot(int bx, int by, int bz) { int b = w.block(bx, by, bz); return w.flat(bx, by, bz) == 0 && MarshintineLarder.heats(b, w.meta(bx, by, bz), MarshintineLava.isLava((byte) b, w.meta(bx, by, bz))); }
        }, meta, x, y, z);
    }
    /** What washing makes of one thing: {id, count} stacks (the thing itself is used up), or null when water does nothing to it. */
    public static List<int[]> wash(int id, Random rng) {
        List<int[]> l = new ArrayList<>();
        if (id == GRAVEL) { l.add(new int[]{FLINT, 1}); if (rng.nextInt(4) == 0) l.add(new int[]{BOG_IRON, 1}); return l; }
        if (isGrit(id)) { l.add(new int[]{id, rng.nextInt(3) == 0 ? 2 : 1}); return l; }
        if (id >= WOOL_FIRST && id <= WOOL_DYED_LAST && id != WOOL) { l.add(new int[]{WOOL, 1}); return l; }
        return null;
    }
    /** What baking makes of one thing (as the kiln would), or null. */
    public static int[] bake(int id) {
        MarshintineKiln.Recipe r = MarshintineKiln.find(new int[]{id, 0, 0, 0, 0}, new int[]{1, 0, 0, 0, 0});
        return r == null || r.out <= 0 ? null : new int[]{r.out, Math.max(1, r.outCount)};
    }
    static final Map<MarshintineGameApp.ItemDrop, float[]> TREATING = new WeakHashMap<>();
    /** Blows the things in the fan's draught along, washes or bakes them, and blows them into a chest or machine at its end. */
    static void fanTick(MarshintineGameApp app, int x, int y, int z, float speed, float dt) {
        if (speed <= 0) return;
        InfiniteChunkWorld cw = app.chunkWorld;
        int meta = cw.getMeta(x, y, z);
        int[] f = front(meta), st = stream(of(app), meta, x, y, z);
        int reach = 0; while (reach < FAN_RANGE && st[reach] >= 0) reach++;
        for (Iterator<MarshintineGameApp.ItemDrop> it = app.drops.iterator(); it.hasNext(); ) {
            MarshintineGameApp.ItemDrop d = it.next();
            int dx = (int) Math.floor(d.x) - x, dz = (int) Math.floor(d.z) - z, by = (int) Math.floor(d.y - 0.1);
            if (by != y) continue;
            int i = f[0] != 0 ? dx * f[0] - 1 : dz * f[1] - 1;
            if (i < 0 || i >= reach || (f[0] != 0 ? dz != 0 : dx != 0)) continue;
            double step = FAN_PUSH * speed * dt;
            double nx = d.x + f[0] * step, nz = d.z + f[1] * step;
            int ni = f[0] != 0 ? ((int) Math.floor(nx) - x) * f[0] - 1 : ((int) Math.floor(nz) - z) * f[1] - 1;
            if (ni >= reach && reach < FAN_RANGE) {   /* the draught's end: blow it into what stands there */
                if (d.tag == 0 && deliver(app, x + f[0] * (reach + 1), y, z + f[1] * (reach + 1), d.blockId, false, 0)) { it.remove(); continue; }
            } else { d.x = nx; d.z = nz; }
            if (d.tag != 0 || st[i] == AIR_STREAM) continue;
            float[] t = TREATING.computeIfAbsent(d, k -> new float[2]);
            if ((int) t[1] != st[i]) { t[0] = 0f; t[1] = st[i]; }
            t[0] += dt * speed;
            if (t[0] < TREAT_SECONDS) continue;
            t[0] = 0f;
            List<int[]> got;
            if (st[i] == WASH) got = wash(d.blockId, app.worldRng);
            else { int[] bk = bake(d.blockId); got = bk == null ? null : new ArrayList<>(List.of(bk)); }
            if (got == null) { t[0] = -1e9f; continue; }   /* nothing this does to it: it just blows on */
            it.remove(); TREATING.remove(d);
            if (st[i] == BAKE) MarshintineParticles.WORLD.campfire((int) Math.floor(d.x), y, (int) Math.floor(d.z), 0.4f); else MarshintineParticles.WORLD.splash(d.x, d.y, d.z, 4);
            for (int[] g : got) for (int k = 0; k < g[1]; k++) { MarshintineGameApp.ItemDrop nd = new MarshintineGameApp.ItemDrop(g[0], d.x, d.y, d.z); nd.vy = 0; nd.age = 0.3f; PENDING.add(nd); TREATING.put(nd, new float[]{-1e9f, st[i]});   /* what it made isn't done over again in the same stream */
            }
        }
    }

    // ---- grit (v0.1.223) -----------------------------------------------------------------------------------------------
    /** A heap of crushed ore: angular grains, cobalt blue or rose pink, glinting. */
    public static int[] gritIcon(int id, int S) {
        int[] t = new int[S * S];
        int base = id == COBALT_GRIT ? 0x3E5FA8 : 0xC86E8C, hi = id == COBALT_GRIT ? 0x8FB2F0 : 0xF2B3C6, lo = id == COBALT_GRIT ? 0x223868 : 0x7A3550;
        java.util.Random r = new java.util.Random(id * 31L);
        for (int g = 0; g < 70; g++) {
            double a = r.nextDouble(), u = r.nextDouble();
            double gx = 0.5 + (u - 0.5) * 0.82 * (1 - a * 0.55), gy = 0.88 - a * 0.62 + (r.nextDouble() - 0.5) * 0.06;   /* a heap: wide at the foot, peaked */
            int c = r.nextInt(5) == 0 ? hi : r.nextInt(3) == 0 ? lo : base, sz = Math.max(1, S / 16 + r.nextInt(Math.max(1, S / 20)));
            int px = (int) (gx * S), py = (int) (gy * S);
            for (int yy = 0; yy < sz; yy++) for (int xx = 0; xx < sz; xx++) { int X = px + xx, Y = py + yy; if (X >= 0 && X < S && Y >= 0 && Y < S) t[Y * S + X] = 0xFF000000 | c; }
        }
        return t;
    }

    // ---- the look (sixteenths; drawn each frame so the turning parts turn) -------------------------------------------
    static final float[] BELTING = {0.36f, 0.26f, 0.19f}, SLAT = {0.24f, 0.17f, 0.12f}, ROSE = {0.86f, 0.55f, 0.58f}, HOT = {1f, 0.45f, 0.2f};
    static final float[] DIAL = {0.92f, 0.88f, 0.76f}, NEEDLE = {0.55f, 0.12f, 0.10f};   /* v0.1.238 */
    static final float[] LEATHER = {0.46f, 0.3f, 0.2f};   /* v0.1.230 */
    static final float[] ROPE_TAN = {0.74f, 0.62f, 0.42f};   /* v0.1.233 */
    static final float[] COMPOST = {0.25f, 0.18f, 0.12f}, PANEL = {0.18f, 0.26f, 0.48f}, BLADE = {0.95f, 0.94f, 0.9f};   /* v0.1.229 */
    static final float[] WATERY = {0.22f, 0.36f, 0.42f};   /* v0.1.258 the water in a rain barrel */
    static final float[] EGGSHELL = {0.93f, 0.86f, 0.74f};   /* v0.1.263 the nest box */
    static final float[] SACKING = {0.58f, 0.50f, 0.38f}, STRAW = {0.86f, 0.74f, 0.42f};   /* v0.1.261 the scarecrow */
    static final float[] OAK = {0.62f, 0.45f, 0.29f}, DARK = {0.42f, 0.30f, 0.19f}, IRON = {0.34f, 0.35f, 0.39f}, STONE = {0.74f, 0.72f, 0.68f}, CANVAS = {0.93f, 0.9f, 0.82f};
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }
    /** v0.1.265 the still parts of a block where it stands: a rain barrel's water as high as it holds, a nest box's eggs as many as it holds. */
    public static List<float[]> placed(int flat, int meta, int x, int y, int z) {
        if (flat == RAIN_BARREL) return barrelParts(barrelLevel(meta));
        if (flat == NEST_BOX) return nestParts(eggsShown(nestEggs(x, y, z)));
        if (showsLoad(flat)) { List<float[]> l = new ArrayList<>(still(flat)); addLoad(flat, BOXES.get(MarshintineStorage.chestKey(x, y, z)), l); return l; }   /* v0.1.266 */
        return still(flat);
    }
    // ---- loads you can see (v0.1.266) ----------------------------------------------------------------------------------
    /** Machines that show what's in them and what's ready. */
    public static boolean showsLoad(int flat) { return flat == MILLSTONE || flat == SAW || flat == HAMMER || flat == GRINDER || flat == PRESS || flat == COMPOSTER || flat == VAT || flat == BIOGEN || flat == CHURN || flat == CHEESE_PRESS; }   /* v0.1.267 the vat and the generator */   /* v0.1.268 the churn */
    static final float[] L_STONE = {0.52f, 0.51f, 0.49f}, L_GRAVEL = {0.50f, 0.46f, 0.42f}, L_SAND = {0.86f, 0.78f, 0.58f}, L_SANDSTONE = {0.80f, 0.70f, 0.50f},
            L_BONE = {0.92f, 0.90f, 0.84f}, L_MEAL = {0.97f, 0.96f, 0.93f}, L_COBALT = {0.42f, 0.46f, 0.56f}, L_COBALT_GRIT = {0.26f, 0.36f, 0.66f},
            L_ROSE = {0.88f, 0.56f, 0.66f}, L_PEBBLE = {0.66f, 0.65f, 0.62f}, L_BARK = {0.40f, 0.28f, 0.17f}, L_HIDE = {0.72f, 0.58f, 0.42f},
            L_LEATHER = {0.48f, 0.30f, 0.17f}, L_HONEY = {0.90f, 0.70f, 0.24f}, L_WAX = {0.94f, 0.84f, 0.52f}, L_REEDS = {0.48f, 0.62f, 0.30f},
            L_PAPER = {0.94f, 0.92f, 0.86f}, L_BERRY = {0.78f, 0.22f, 0.18f};
    /** The colour of a load of this: what it is, near enough to know it at a glance (sacking for anything else). */
    public static float[] loadColour(int id) {
        if (id == COBBLE || id == 3) return L_STONE;
        if (id == GRAVEL) return L_GRAVEL;
        if (id == SAND) return L_SAND;
        if (id == SANDSTONE) return L_SANDSTONE;
        if (id == BONE) return L_BONE;
        if (id == BONE_MEAL) return L_MEAL;
        if (id == COBALT_ORE) return L_COBALT;
        if (id == COBALT_GRIT) return L_COBALT_GRIT;
        if (id == ROSE_CRYSTAL || id == ROSE_GRIT) return L_ROSE;
        if (id == PEBBLES) return L_PEBBLE;
        if (id == LOG || id == SKY_LOG || MarshintineWoods.isLog(id)) return L_BARK;
        if (planks(id) || id == STICK) return OAK;
        if (id == HIDE) return L_HIDE;
        if (id == LEATHER_ITEM) return L_LEATHER;
        if (id == HONEYCOMB) return L_HONEY;
        if (id == BEESWAX) return L_WAX;
        if (id == REEDS) return L_REEDS;
        if (id == PAPER) return L_PAPER;
        if (id == ROWAN || id == BERRY_DYE) return L_BERRY;
        if (id == WOOL) return L_WOOL;   /* v0.1.267 */
        if (MarshintineColour.isWool(id)) return rgbF(MarshintineColour.WOOL_RGB[id - MarshintineColour.WOOL0]);
        if (MarshintineColour.isHarling(id)) return rgbF(MarshintineColour.WASH_RGB[id - MarshintineColour.HARLING0]);
        return SACKING;
    }
    static final float[] L_WOOL = {0.88f, 0.85f, 0.80f}, COLD = {0.10f, 0.09f, 0.08f};
    static float[] rgbF(int rgb) { return new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f}; }
    /** v0.1.267 the colour of a mixing vat's dye: the dye's own, or the wool it makes for the older dyes. */
    public static float[] dyeColour(int dye) {
        int rgb = MarshintineDyes.rgb(dye);
        if (rgb >= 0) return rgbF(rgb);
        int[] r = dye > 0 ? vatResult(WOOL, dye) : null;
        return r != null && MarshintineColour.isWool(r[0]) ? rgbF(MarshintineColour.WOOL_RGB[r[0] - MarshintineColour.WOOL0]) : SACKING;
    }
    /** v0.1.267 how high a mixing vat's dye stands: a film for the last of it, near the brim from about a dozen dyes' worth. */
    public static float vatTop(int dyeLeft) { return dyeLeft <= 0 ? 0f : 1.5f + 9.5f * Math.min(1f, 0.15f + dyeLeft / 48f); }
    /** How high a heap of n stands, up to max: a little for one, full from about a dozen. */
    public static float heap(int n, float max) { return n <= 0 ? 0f : max * Math.min(1f, 0.3f + n / 16f); }
    /** Adds what the machine holds (its load) and what it has made (ready to take), where each sits on it. */
    static void addLoad(int flat, Box b, List<float[]> l) {
        int in = b == null ? 0 : b.inCount, out = b == null ? 0 : b.outCount;
        float[] ci = b == null ? SACKING : loadColour(b.in), co = b == null ? SACKING : loadColour(b.out);
        switch (flat) {
            case MILLSTONE -> {   /* the grist heaped on the runner round the spindle, as a miller pours it; the meal lining the trough, up over its lip */
                if (in > 0) { float h = heap(in, 0.9f); l.add(p(3.5f, 12.5f, 3.5f, 12.5f, 12.5f + h, 12.5f, C, ci, 1f)); l.add(p(5, 12.5f + h, 4.2f, 11, 12.5f + h + 0.5f * h, 8.8f, C, ci, 0.9f)); }
                if (out > 0) { float t = 7.1f + Math.min(0.5f, out / 64f); l.add(p(0.2f, 6, 0.2f, 15.8f, t, 1.4f, C, co, 1f)); l.add(p(0.2f, 6, 14.6f, 15.8f, t, 15.8f, C, co, 1f)); l.add(p(0.2f, 6, 1.4f, 1.4f, t, 14.6f, C, co, 0.95f)); l.add(p(14.6f, 6, 1.4f, 15.8f, t, 14.6f, C, co, 0.95f)); }
            }
            case SAW -> {   /* logs lying to the left of the blade, boards stacked to its right */
                if (in > 0) { float h = heap(in, 3.5f); l.add(p(1.5f, 12, 4, 6.5f, 12 + h, 12, C, ci, 1f)); l.add(p(1.5f, 12 + h - 0.3f, 3.8f, 6.5f, 12 + h, 4, C, ci, 0.8f)); }
                if (out > 0) { int rows = Math.min(5, 1 + out / 12); for (int r = 0; r < rows; r++) l.add(p(9.5f + (r % 2) * 0.3f, 12 + r * 0.7f, 4, 14.5f + (r % 2) * 0.3f, 12.6f + r * 0.7f, 12, C, co, r % 2 == 0 ? 1f : 0.9f)); }
            }
            case HAMMER -> {   /* ore to the right on the bed, grit to the left */
                if (in > 0) { float h = heap(in, 2.5f); l.add(p(11, 4, 2, 15, 4 + h, 8, C, ci, 1f)); l.add(p(11.6f, 4 + h, 2.8f, 14.4f, 4 + h + 0.8f, 7.2f, C, ci, 0.88f)); }
                if (out > 0) { float h = heap(out, 1.6f); l.add(p(1, 4, 2, 5, 4 + h, 8, C, co, 1f)); l.add(p(1.6f, 4 + h, 2.8f, 4.4f, 4 + h + 0.5f, 7.2f, C, co, 0.9f)); }
            }
            case GRINDER -> {   /* stone filling the hopper; pebbles gathering at the front */
                if (in > 0) l.add(p(3, 12, 3, 13, 12 + heap(in, 3.6f), 13, C, ci, 1f));
                if (out > 0) { float h = heap(out, 1.5f); l.add(p(3, 5, 0.4f, 13, 5 + h, 3.8f, C, co, 1f)); }
            }
            case PRESS -> {   /* laid on the board under the platen; what it pressed at the front */
                if (in > 0) l.add(p(4, 4, 4, 12, 4 + heap(in, 0.9f), 12, C, ci, 1f));
                if (out > 0) { float h = heap(out, 2f); l.add(p(4, 3, 0.5f, 12, 3 + h, 3.5f, C, co, 1f)); }
            }
            case COMPOSTER -> {   /* the heap rises and falls with what's in it; bone meal on top when there's some to take */
                l.removeIf(q -> q[7] == COMPOST[0] && q[8] == COMPOST[1] && q[9] == COMPOST[2]);
                float top = 1 + heap(in, 9f);
                l.add(p(2, 0, 2, 14, top, 14, W, COMPOST, 1f));
                if (out > 0) l.add(p(3, top, 3, 13, top + 0.5f, 13, C, L_MEAL, 1f));
            }
            case VAT -> {   /* v0.1.267 its dye in its own colour, as high as is left; the wool to colour afloat in it; the coloured cloth folded on the rim */
                int dyeLeft = b == null ? 0 : b.dyeLeft;
                float top = vatTop(dyeLeft);
                if (dyeLeft > 0) l.add(p(3, 1.5f, 3, 13, top, 13, C, dyeColour(b.dye), 1f));
                if (in > 0) { float y0 = dyeLeft > 0 ? Math.max(1.5f, top - 0.6f) : 1.5f, h = Math.min(2.2f, 0.9f + in * 0.15f); l.add(p(4.5f, y0, 9.2f, 9.5f, y0 + h, 12.5f, C, ci, 1f)); }
                if (out > 0) { int folds = Math.min(4, 1 + out / 6); for (int f = 0; f < folds; f++) l.add(p(10.2f, 13 + f * 0.8f, 10.2f, 15.4f, 13.7f + f * 0.8f, 15.4f, C, co, f % 2 == 0 ? 1f : 0.92f)); }
            }
            case CHEESE_PRESS -> {   /* v0.1.269 curds showing at the mould's rim while there's milk in it; crowdie rounds waiting on the board */
                if (b != null && b.level > 0) l.add(p(4.2f, 6.6f, 4.2f, 11.8f, 7.02f, 11.8f, C, CURD, 1f));
                if (out > 0) { int n = Math.min(4, 1 + (out - 1) / 4); float[][] at = {{0.6f, 0.6f}, {12.4f, 0.6f}, {0.6f, 12.4f}, {12.4f, 12.4f}}; for (int k = 0; k < n; k++) l.add(p(at[k][0], 2, at[k][1], at[k][0] + 3, 4.2f, at[k][1] + 3, C, CURD, k % 2 == 0 ? 1f : 0.95f)); }
            }
            case CHURN -> {   /* v0.1.268 its butter in pats on the lid; a splash of milk round the lid while there's milk in it */
                if (b != null && b.level > 0) l.add(p(3.3f, 14.6f, 3.3f, 12.7f, 14.9f, 12.7f, C, CROCK, 1f));
                if (out > 0) { float[][] at = {{4, 4.2f}, {9.6f, 4.2f}, {4, 9.6f}}; int pats = Math.min(3, 1 + (out - 1) / 4); for (int k = 0; k < pats; k++) l.add(p(at[k][0], 15, at[k][1], at[k][0] + 2.4f, 15.9f, at[k][1] + 2.2f, C, BUTTERY, k % 2 == 0 ? 1f : 0.94f)); }
            }
            case BIOGEN -> {   /* v0.1.267 the door glows only while it burns; the fuel waiting to go in stacked on top */
                if (b == null || b.done <= 0) { l.removeIf(q -> q[7] == HOT[0] * 1.2f && q[8] == HOT[1] * 1.2f && q[9] == HOT[2] * 1.2f); l.add(p(6, 3.5f, -0.6f, 10, 6.5f, 0, M, COLD, 1f)); }
                if (in > 0) { float h = heap(in, 3f); l.add(p(1, 12, 1, 8, 12 + h, 7, C, ci, 1f)); l.add(p(1.6f, 12 + h, 1.6f, 7.4f, 12 + h + 0.6f, 6.4f, C, ci, 0.9f)); }
            }
            default -> { }
        }
    }
    /** Eggs to show in a nest box holding n: none for none, one for the first, up to four for a full box. */
    public static int eggsShown(int n) { return n <= 0 ? 0 : Math.min(4, 1 + (n - 1) * 4 / NEST_MAX); }
    /** v0.1.265 a low timber box with corner posts, straw heaped inside, and this many eggs (0..4) in the straw. */
    public static List<float[]> nestParts(int eggs) {
        List<float[]> l = new ArrayList<>();
        l.add(p(1, 0, 1, 15, 1, 15, W, DARK, 1f));
        l.add(p(2, 0, 1, 14, 7, 2.5f, W, OAK, 1f)); l.add(p(2, 0, 13.5f, 14, 8, 15, W, OAK, 1f));
        l.add(p(1, 0, 2.5f, 2.5f, 7.5f, 13.5f, W, OAK, 0.95f)); l.add(p(13.5f, 0, 2.5f, 15, 7.5f, 13.5f, W, OAK, 0.95f));
        for (float[] c : new float[][]{{1, 1}, {13, 1}, {1, 13}, {13, 13}}) l.add(p(c[0], 0, c[1], c[0] + 2, 8.6f, c[1] + 2, W, DARK, 1f));   /* corner posts */
        l.add(p(2.5f, 1, 2.5f, 13.5f, 5, 13.5f, C, STRAW, 1f)); l.add(p(3.5f, 5, 3.5f, 12.5f, 5.8f, 12.5f, C, STRAW, 0.9f));
        l.add(p(2.8f, 4.6f, 5, 4.2f, 6.4f, 5.6f, C, STRAW, 0.82f)); l.add(p(11.6f, 4.6f, 9.6f, 13, 6.2f, 10.2f, C, STRAW, 0.82f));   /* stray stalks */
        float[][] at = {{5, 6}, {8.6f, 7.6f}, {6.2f, 9.6f}, {9.4f, 4.6f}};
        for (int e = 0; e < Math.min(4, eggs); e++) l.add(p(at[e][0], 5.4f, at[e][1], at[e][0] + 2.4f, 8.2f, at[e][1] + 2.4f, C, EGGSHELL, e % 2 == 0 ? 1f : 0.93f));
        return l;
    }
    /** v0.1.265 a tall timber barrel: a base, staves round the sides with darker joints, three iron hoops, a rim, and water at this level (0..BARREL_MAX). */
    public static List<float[]> barrelParts(int level) {
        List<float[]> l = new ArrayList<>();
        l.add(p(2, 0, 2, 14, 1, 14, W, DARK, 1f));
        l.add(p(2, 0, 1, 14, 15, 2, W, OAK, 1f)); l.add(p(2, 0, 14, 14, 15, 15, W, OAK, 1f));
        l.add(p(1, 0, 2, 2, 15, 14, W, OAK, 0.95f)); l.add(p(14, 0, 2, 15, 15, 14, W, OAK, 0.95f));
        for (float v : new float[]{5, 8, 11}) { l.add(p(v - 0.2f, 0.5f, 0.85f, v + 0.2f, 14.5f, 1.05f, W, DARK, 0.85f)); l.add(p(v - 0.2f, 0.5f, 14.95f, v + 0.2f, 14.5f, 15.15f, W, DARK, 0.85f)); l.add(p(0.85f, 0.5f, v - 0.2f, 1.05f, 14.5f, v + 0.2f, W, DARK, 0.85f)); l.add(p(14.95f, 0.5f, v - 0.2f, 15.15f, 14.5f, v + 0.2f, W, DARK, 0.85f)); }   /* stave joints */
        for (float h : new float[]{2, 7.2f, 12.4f}) {
            l.add(p(1.8f, h, 0.7f, 14.2f, h + 1.4f, 1.2f, M, IRON, 1f)); l.add(p(1.8f, h, 14.8f, 14.2f, h + 1.4f, 15.3f, M, IRON, 1f));
            l.add(p(0.7f, h, 1.8f, 1.2f, h + 1.4f, 14.2f, M, IRON, 1f)); l.add(p(14.8f, h, 1.8f, 15.3f, h + 1.4f, 14.2f, M, IRON, 1f));
        }
        l.add(p(1, 15, 1, 15, 15.6f, 2, W, DARK, 1f)); l.add(p(1, 15, 14, 15, 15.6f, 15, W, DARK, 1f)); l.add(p(1, 15, 2, 2, 15.6f, 14, W, DARK, 1f)); l.add(p(14, 15, 2, 15, 15.6f, 14, W, DARK, 1f));   /* the rim */
        int lv = Math.max(0, Math.min(BARREL_MAX, level));
        if (lv > 0) { float top = 1 + lv * 13f / BARREL_MAX; l.add(p(2, top - 0.6f, 2, 14, top, 14, C, WATERY, 1f)); }
        return l;
    }
    /** The still parts, drawn as if facing north (generators' axles along z). */
    public static List<float[]> still(int flat) {
        List<float[]> l = new ArrayList<>();
        switch (flat) {
            case HOUSING -> {
                l.add(p(1, 1, 1, 15, 15, 15, W, DARK, 1f));
                for (int cx : new int[]{0, 13}) for (int cy : new int[]{0, 13}) for (int cz : new int[]{0, 13}) l.add(p(cx, cy, cz, cx + 3, cy + 3, cz + 3, M, IRON, 1f));   /* iron corners */
            }
            case WATERWHEEL -> { l.add(p(5, 5, 0, 11, 11, 3, W, DARK, 0.9f)); l.add(p(5, 5, 13, 11, 11, 16, W, DARK, 0.9f)); }   /* bearings at either end */
            case WINDMILL -> { l.add(p(2, 2, 4, 14, 14, 16, W, DARK, 1f)); l.add(p(1, 13, 3, 15, 15, 16, W, OAK, 0.9f)); }   /* the mill's cap */
            case MILLSTONE -> { l.add(p(1, 0, 1, 15, 6, 15, S, STONE, 0.92f)); l.add(p(0, 5, 0, 16, 7, 16, W, DARK, 0.9f)); }   /* the bed stone in a wooden trough */
            case SAW -> {
                l.add(p(0, 10, 3, 16, 12, 13, W, OAK, 1f));   /* the bench top */
                for (float[] g : new float[][]{{1, 3.5f}, {13, 3.5f}, {1, 10.5f}, {13, 10.5f}}) l.add(p(g[0], 0, g[1], g[0] + 2, 10, g[1] + 2, W, DARK, 0.9f));
                l.add(p(7.4f, 10, 3, 8.6f, 12.1f, 13, W, DARK, 0.5f));   /* the slot */
            }
            case CRANK -> { l.add(p(4, 0, 4, 12, 3, 12, W, DARK, 0.95f)); l.add(p(6.5f, 3, 6.5f, 9.5f, 6, 9.5f, M, IRON, 1f)); }   /* a wooden boss with an iron collar */
            case HAMMER -> {
                l.add(p(1, 0, 3, 15, 4, 13, S, STONE, 0.9f)); l.add(p(5, 4, 1, 11, 7, 7, M, IRON, 0.95f));   /* the bed and its anvil */
                l.add(p(1, 4, 11, 4, 14, 14, W, DARK, 1f)); l.add(p(12, 4, 11, 15, 14, 14, W, DARK, 1f)); l.add(p(1, 12, 11, 15, 14, 14, W, OAK, 0.95f));   /* the frame the helve swings in */
            }
            case NEST_BOX -> l.addAll(nestParts(2));   /* v0.1.263 (v0.1.265 as many eggs as it holds, where it stands) */
            case SCARECROW -> {   /* v0.1.261 a post and crossbar, a sacking coat, a straw head, a dark hat */
                l.add(p(7.2f, 0, 7.2f, 8.8f, 13, 8.8f, W, DARK, 1f));
                l.add(p(1, 10, 7.3f, 15, 11.2f, 8.7f, W, DARK, 1f));
                l.add(p(5, 5.5f, 6.2f, 11, 11.6f, 9.8f, C, SACKING, 1f)); l.add(p(2, 9.6f, 6.6f, 5, 11.6f, 9.4f, C, SACKING, 0.92f)); l.add(p(11, 9.6f, 6.6f, 14, 11.6f, 9.4f, C, SACKING, 0.92f));
                l.add(p(6, 11.6f, 6, 10, 15, 10, C, STRAW, 1f));
                l.add(p(5, 14.6f, 5, 11, 15.2f, 11, W, DARK, 0.8f)); l.add(p(6.4f, 15.2f, 6.4f, 9.6f, 16, 9.6f, W, DARK, 0.8f));
            }
            case RAIN_BARREL -> l.addAll(barrelParts(BARREL_MAX));   /* v0.1.258 (v0.1.265 taller, its water as high as it holds) */
            case BELT_FORK -> {   /* v0.1.252 a belt between rails, an iron splitter wedge on the left half pointing back, a post at its tail */
                l.add(p(0, 0, 0, 2, 3.5f, 16, W, DARK, 1f)); l.add(p(14, 0, 0, 16, 3.5f, 16, W, DARK, 1f));
                l.add(p(2, 0, 0.5f, 14, 2, 2.5f, M, IRON, 0.9f)); l.add(p(2, 0, 13.5f, 14, 2, 15.5f, M, IRON, 0.9f));
                l.add(p(2, 2, 0, 14, 2.8f, 16, C, BELTING, 1f));
                l.add(p(7.4f, 2.8f, 5, 8.6f, 6, 13, M, IRON, 1f)); l.add(p(8.6f, 2.8f, 9, 11, 6, 10.2f, M, IRON, 1f)); l.add(p(11, 2.8f, 10.2f, 14, 6, 11.4f, M, IRON, 1f));
                l.add(p(7, 2.8f, 12.5f, 9, 9, 14.5f, W, OAK, 1f)); l.add(p(6.6f, 9, 12.1f, 9.4f, 9.8f, 14.9f, M, IRON, 0.9f));
            }
            case BELT_GATE -> {   /* v0.1.251 a belt between rails, an iron bar across it between two posts */
                l.add(p(0, 0, 0, 2, 3.5f, 16, W, DARK, 1f)); l.add(p(14, 0, 0, 16, 3.5f, 16, W, DARK, 1f));
                l.add(p(2, 0, 0.5f, 14, 2, 2.5f, M, IRON, 0.9f)); l.add(p(2, 0, 13.5f, 14, 2, 15.5f, M, IRON, 0.9f));
                l.add(p(2, 2, 0, 14, 2.8f, 16, C, BELTING, 1f));
                l.add(p(0, 3.5f, 6.5f, 2.5f, 9, 9.5f, W, OAK, 1f)); l.add(p(13.5f, 3.5f, 6.5f, 16, 9, 9.5f, W, OAK, 1f));
                l.add(p(2.5f, 4, 7.3f, 13.5f, 5.2f, 8.7f, M, IRON, 1f));
                l.add(p(0.5f, 9, 7, 2, 9.6f, 9, M, IRON, 0.9f)); l.add(p(14, 9, 7, 15.5f, 9.6f, 9, M, IRON, 0.9f));
            }
            case TRIP -> {   /* v0.1.245 a belt between rails, a timber flap hung from an iron rod over it */
                l.add(p(0, 0, 0, 2, 3.5f, 16, W, DARK, 1f)); l.add(p(14, 0, 0, 16, 3.5f, 16, W, DARK, 1f));
                l.add(p(2, 0, 0.5f, 14, 2, 2.5f, M, IRON, 0.9f)); l.add(p(2, 0, 13.5f, 14, 2, 15.5f, M, IRON, 0.9f));
                l.add(p(2, 2, 0, 14, 2.8f, 16, C, BELTING, 1f));
                l.add(p(0, 3.5f, 7, 2, 8, 9, W, OAK, 1f)); l.add(p(14, 3.5f, 7, 16, 8, 9, W, OAK, 1f)); l.add(p(0, 7, 7.5f, 16, 7.8f, 8.5f, M, IRON, 1f));
                l.add(p(4, 4.2f, 7.6f, 12, 7, 8.4f, W, OAK, 0.92f));
            }
            case JUNCTION -> {   /* v0.1.244 two belts crossing, a corner post at each corner */
                l.add(p(0, 0, 0, 16, 2, 16, W, DARK, 1f));
                l.add(p(2, 2, 0, 14, 2.8f, 16, C, BELTING, 1f)); l.add(p(0, 2.05f, 2, 16, 2.85f, 14, C, BELTING, 0.92f));
                for (int k = 0; k < 4; k++) l.add(p(k % 2 == 0 ? 0 : 13.5f, 0, k < 2 ? 0 : 13.5f, k % 2 == 0 ? 2.5f : 16, 4, k < 2 ? 2.5f : 16, W, OAK, 1f));
                l.add(p(6.5f, 2.9f, 6.5f, 9.5f, 3.2f, 9.5f, M, IRON, 1f));
            }
            case ELEVATOR -> {   /* v0.1.243 a timber casing, open at the front where the buckets climb */
                l.add(p(0, 0, 0, 2, 16, 2, W, DARK, 1f)); l.add(p(14, 0, 0, 16, 16, 2, W, DARK, 1f)); l.add(p(0, 0, 14, 2, 16, 16, W, DARK, 1f)); l.add(p(14, 0, 14, 16, 16, 16, W, DARK, 1f));
                l.add(p(0.3f, 0, 2, 1.8f, 16, 14, W, OAK, 1f)); l.add(p(14.2f, 0, 2, 15.7f, 16, 14, W, OAK, 1f)); l.add(p(2, 0, 14.2f, 14, 16, 15.7f, W, OAK, 1f));
                l.add(p(7.4f, 0, 3, 8.6f, 16, 4.2f, C, BELTING, 1f));
            }
            case GLEANER -> {   /* v0.1.242 a timber frame on a plank base, an iron hoop round the top */
                l.add(p(0, 0, 0, 16, 3, 16, W, OAK, 1f));
                l.add(p(0, 3, 0, 2, 13, 2, W, DARK, 1f)); l.add(p(14, 3, 0, 16, 13, 2, W, DARK, 1f)); l.add(p(0, 3, 14, 2, 13, 16, W, DARK, 1f)); l.add(p(14, 3, 14, 16, 13, 16, W, DARK, 1f));
                l.add(p(0, 12, 0, 16, 13.5f, 2, M, IRON, 0.9f)); l.add(p(0, 12, 14, 16, 13.5f, 16, M, IRON, 0.9f)); l.add(p(0, 12, 2, 2, 13.5f, 14, M, IRON, 0.9f)); l.add(p(14, 12, 2, 16, 13.5f, 14, M, IRON, 0.9f));
            }
            case SETTER -> {   /* v0.1.241 a stone body in a timber frame, a timber pusher with iron studs at the front */
                l.add(p(1, 0, 3, 15, 14, 16, S, STONE, 0.9f));
                l.add(p(0, 0, 2, 2, 16, 4, W, DARK, 1f)); l.add(p(14, 0, 2, 16, 16, 4, W, DARK, 1f)); l.add(p(0, 14, 2, 16, 16, 16, W, DARK, 1f));
                l.add(p(3, 3, 0.6f, 13, 13, 3, W, OAK, 1f));
                for (int k = 0; k < 4; k++) l.add(p(k % 2 == 0 ? 4 : 10.5f, k < 2 ? 4 : 10.5f, 0.2f, k % 2 == 0 ? 5.5f : 12, k < 2 ? 5.5f : 12, 0.7f, M, IRON, 1f));
            }
            case CHEESE_PRESS -> {   /* v0.1.269 a board with a drain lip, a round hooped mould, two posts and a crossbeam, the screw and its follower */
                l.add(p(0, 0, 0, 16, 2, 16, W, OAK, 1f)); l.add(p(6.5f, 0.6f, -0.8f, 9.5f, 1.6f, 0.2f, W, DARK, 1f));
                l.add(p(4, 2, 3, 12, 7, 13, W, OAK, 0.95f)); l.add(p(3, 2, 4, 13, 7, 12, W, OAK, 0.92f));
                l.add(p(3.8f, 3, 2.8f, 12.2f, 4, 13.2f, M, IRON, 0.9f)); l.add(p(2.8f, 3, 3.8f, 13.2f, 4, 12.2f, M, IRON, 0.9f));
                l.add(p(0.5f, 2, 6.5f, 2.5f, 15, 9.5f, W, DARK, 1f)); l.add(p(13.5f, 2, 6.5f, 15.5f, 15, 9.5f, W, DARK, 1f)); l.add(p(0.5f, 13, 6.5f, 15.5f, 15, 9.5f, W, DARK, 1f));
                l.add(p(7.2f, 7.5f, 7.2f, 8.8f, 16.5f, 8.8f, M, IRON, 1f)); l.add(p(5, 16, 7.6f, 11, 16.8f, 8.4f, M, IRON, 0.95f));
                l.add(p(4.5f, 7, 4.5f, 11.5f, 8, 11.5f, W, OAK, 1f));
            }
            case CHURN -> {   /* v0.1.268 a tall staved churn on a board, iron hoops, a lid and its dasher, a gear box at the front */
                l.add(p(2, 0, 2, 14, 1, 14, W, DARK, 1f));
                l.add(p(4, 1, 3, 12, 14, 13, W, OAK, 1f)); l.add(p(3, 1, 4, 13, 14, 12, W, OAK, 0.95f));
                for (float yy : new float[]{3, 10.5f}) { l.add(p(3.8f, yy, 2.8f, 12.2f, yy + 1, 13.2f, M, IRON, 0.9f)); l.add(p(2.8f, yy, 3.8f, 13.2f, yy + 1, 12.2f, M, IRON, 0.9f)); }
                l.add(p(3.5f, 14, 3.5f, 12.5f, 15, 12.5f, W, DARK, 1f));
                l.add(p(7.4f, 15, 7.4f, 8.6f, 19, 8.6f, W, OAK, 1f)); l.add(p(5.5f, 18.4f, 7.6f, 10.5f, 19.2f, 8.4f, W, DARK, 1f));
                l.add(p(6, 5.5f, 1.8f, 10, 10.5f, 3, W, DARK, 1f));
            }
            case FELLER -> {   /* v0.1.264 a timber body on a stone sill, an arm out to the front carrying the blade's hub */
                l.add(p(0, 0, 4, 16, 3, 16, S, STONE, 0.9f));
                l.add(p(1, 3, 5, 15, 12, 16, W, OAK, 1f));
                l.add(p(0, 3, 4, 2, 13, 6, W, DARK, 1f)); l.add(p(14, 3, 4, 16, 13, 6, W, DARK, 1f)); l.add(p(0, 12, 4, 16, 13.5f, 16, W, DARK, 1f));
                l.add(p(6.5f, 6.5f, 2, 9.5f, 9.5f, 5, M, IRON, 1f));
            }
            case BREAKER -> {   /* v0.1.240 a stone body in a timber frame, an iron bearing at the front */
                l.add(p(1, 0, 3, 15, 14, 16, S, STONE, 0.9f));
                l.add(p(0, 0, 2, 2, 16, 4, W, DARK, 1f)); l.add(p(14, 0, 2, 16, 16, 4, W, DARK, 1f)); l.add(p(0, 14, 2, 16, 16, 16, W, DARK, 1f));
                l.add(p(5.5f, 5.5f, 1.5f, 10.5f, 10.5f, 3, M, IRON, 1f));
            }
            case CLUTCH -> {   /* v0.1.239 a timber yoke round the jaws with an iron fork */
                l.add(p(2, 0, 6, 14, 2.5f, 10, W, DARK, 1f)); l.add(p(2, 2.5f, 7, 3.5f, 12, 9, W, DARK, 1f)); l.add(p(12.5f, 2.5f, 7, 14, 12, 9, W, DARK, 1f)); l.add(p(2, 12, 7, 14, 13.5f, 9, W, DARK, 1f));
            }
            case GAUGE -> {   /* v0.1.238 a timber plaque against the chest, a pale dial in an iron rim */
                l.add(p(2, 2, 0, 14, 14, 2.5f, W, OAK, 1f));
                l.add(p(3.5f, 3.5f, 2.5f, 12.5f, 12.5f, 3, C, DIAL, 1f));
                l.add(p(3, 3, 2.4f, 12.5f, 3.6f, 3.3f, M, IRON, 1f)); l.add(p(3, 12.4f, 2.4f, 13, 13, 3.3f, M, IRON, 1f)); l.add(p(3, 3, 2.4f, 3.6f, 13, 3.3f, M, IRON, 1f)); l.add(p(12.4f, 3, 2.4f, 13, 13, 3.3f, M, IRON, 1f));
                l.add(p(7.3f, 7.3f, 3, 8.7f, 8.7f, 3.6f, M, IRON, 1f));
            }
            case BENCH -> {   /* v0.1.237 a timber bench on four legs, a shelf under it, a vice at the front and a tool rack behind */
                l.add(p(0, 11, 0, 16, 14, 16, W, OAK, 1f));
                l.add(p(0.5f, 0, 0.5f, 3, 11, 3, W, DARK, 1f)); l.add(p(13, 0, 0.5f, 15.5f, 11, 3, W, DARK, 1f)); l.add(p(0.5f, 0, 13, 3, 11, 15.5f, W, DARK, 1f)); l.add(p(13, 0, 13, 15.5f, 11, 15.5f, W, DARK, 1f));
                l.add(p(1, 3, 1, 15, 4.5f, 15, W, OAK, 0.85f));
                l.add(p(3, 8.5f, -1, 7, 13, 0.5f, M, IRON, 0.95f)); l.add(p(4.5f, 9.8f, -2.2f, 5.5f, 10.8f, -1, M, IRON, 1f));
                l.add(p(2, 14, 13.5f, 14, 16, 15, W, DARK, 1f));
            }
            case SORTER -> {   /* v0.1.236 a belt between rails, under a timber arch with an iron vane pointing right */
                l.add(p(0, 0, 0, 2, 3.5f, 16, W, DARK, 1f)); l.add(p(14, 0, 0, 16, 3.5f, 16, W, DARK, 1f));
                l.add(p(2, 0, 0.5f, 14, 2, 2.5f, M, IRON, 0.9f)); l.add(p(2, 0, 13.5f, 14, 2, 15.5f, M, IRON, 0.9f));
                l.add(p(2, 2, 0, 14, 2.8f, 16, C, BELTING, 1f));
                l.add(p(0, 3.5f, 6.5f, 2, 12, 9.5f, W, OAK, 1f)); l.add(p(14, 3.5f, 6.5f, 16, 12, 9.5f, W, OAK, 1f)); l.add(p(0, 12, 6, 16, 14, 10, W, OAK, 1f));
                l.add(p(9, 9, 7.4f, 15.5f, 10.6f, 8.6f, M, IRON, 1f)); l.add(p(13.5f, 8, 7.2f, 15.5f, 11.6f, 8.8f, M, IRON, 1f));
            }
            case STOP -> { l.add(p(0, 0, 0, 16, 4, 16, S, STONE, 0.86f)); l.add(p(1, 4, 6, 4, 15, 10, W, OAK, 1f)); l.add(p(12, 4, 6, 15, 15, 10, W, OAK, 1f)); l.add(p(0.5f, 14, 5, 15.5f, 16, 11, W, DARK, 1f)); l.add(p(3.8f, 7.5f, 7.5f, 12.2f, 8.5f, 8.5f, M, IRON, 1f)); }   /* v0.1.235 a stone foot, two posts, a beam and the pulley's iron axle */
            case TURNTABLE -> { l.add(p(0, 0, 0, 16, 12, 16, S, STONE, 0.86f)); l.add(p(-0.1f, 10, -0.1f, 16.1f, 11.5f, 16.1f, M, IRON, 0.9f)); }   /* v0.1.234 a stone base, an iron band */
            case WINCH -> {   /* v0.1.233 two timber cheeks on a frame over the shaft, the rope's eye under the drum */
                l.add(p(0, 0, 0, 16, 2, 3, W, DARK, 1f)); l.add(p(0, 0, 13, 16, 2, 16, W, DARK, 1f)); l.add(p(0, 0, 3, 3, 2, 13, W, DARK, 1f)); l.add(p(13, 0, 3, 16, 2, 13, W, DARK, 1f));
                l.add(p(0, 2, 5, 3, 15, 11, W, OAK, 1f)); l.add(p(13, 2, 5, 16, 15, 11, W, OAK, 1f));
                l.add(p(0, 14, 5, 16, 16, 11, W, DARK, 1f));
            }
            case VAT -> {   /* v0.1.232 a round-ish timber vat of staves, iron hoops */
                l.add(p(2, 0, 2, 14, 1.5f, 14, W, DARK, 1f));
                l.add(p(1, 0, 3, 3, 13, 13, W, OAK, 1f)); l.add(p(13, 0, 3, 15, 13, 13, W, OAK, 1f)); l.add(p(3, 0, 1, 13, 13, 3, W, OAK, 0.95f)); l.add(p(3, 0, 13, 13, 13, 15, W, OAK, 0.95f));
                for (float yy : new float[]{2.5f, 9.5f}) { l.add(p(0.6f, yy, 2.6f, 3.2f, yy + 1, 13.4f, M, IRON, 0.9f)); l.add(p(12.8f, yy, 2.6f, 15.4f, yy + 1, 13.4f, M, IRON, 0.9f)); l.add(p(2.6f, yy, 0.6f, 13.4f, yy + 1, 3.2f, M, IRON, 0.9f)); l.add(p(2.6f, yy, 12.8f, 13.4f, yy + 1, 15.4f, M, IRON, 0.9f)); }
            }
            case PRESS -> {   /* v0.1.231 a stone bed, two timber cheeks and a crown beam */
                l.add(p(0, 0, 0, 16, 3, 16, S, STONE, 0.88f)); l.add(p(3, 3, 3, 13, 4, 13, W, DARK, 0.9f));
                l.add(p(0, 3, 5, 3, 16, 11, W, OAK, 1f)); l.add(p(13, 3, 5, 16, 16, 11, W, OAK, 1f));
                l.add(p(0, 13, 5, 16, 16, 11, W, DARK, 1f));
            }
            case BELLOWS -> {   /* v0.1.230 two timber boards with a leather bag between, a nozzle to the front */
                l.add(p(1, 0, 3, 15, 2, 15, W, OAK, 1f)); l.add(p(6.5f, 0.5f, 0, 9.5f, 3.5f, 3, M, IRON, 1f));
                l.add(p(4, 2, 5, 12, 4, 7, W, DARK, 0.9f));
            }
            case BIOGEN -> {   /* v0.1.229 a stone firebox with an iron door and a chimney */
                l.add(p(0, 0, 0, 16, 12, 16, S, STONE, 0.85f)); l.add(p(-0.2f, 10, -0.2f, 16.2f, 12, 16.2f, M, IRON, 0.9f));
                l.add(p(4, 2, -0.4f, 12, 8, 0.2f, M, IRON, 0.8f)); l.add(p(6, 3.5f, -0.6f, 10, 6.5f, 0, M, HOT, 1.2f));   /* the door, a glow through it */
                l.add(p(10, 12, 9, 14, 26, 13, S, STONE, 0.8f)); l.add(p(9.5f, 25, 8.5f, 14.5f, 27, 13.5f, M, IRON, 0.9f));
            }
            case COMPOSTER -> {   /* v0.1.229 a slatted timber bin of dark compost */
                for (float sx : new float[]{0, 14}) l.add(p(sx, 0, 0, sx + 2, 14, 16, W, OAK, 1f));
                for (float sz : new float[]{0, 14}) l.add(p(2, 0, sz, 14, 14, sz + 2, W, OAK, 1f));
                for (float yy : new float[]{3.5f, 7.5f, 11.5f}) { l.add(p(-0.1f, yy, -0.1f, 16.1f, yy + 0.8f, 0.3f, W, DARK, 0.9f)); l.add(p(-0.1f, yy, 15.7f, 16.1f, yy + 0.8f, 16.1f, W, DARK, 0.9f)); l.add(p(-0.1f, yy, 0.3f, 0.3f, yy + 0.8f, 15.7f, W, DARK, 0.9f)); l.add(p(15.7f, yy, 0.3f, 16.1f, yy + 0.8f, 15.7f, W, DARK, 0.9f)); }   /* v0.1.266 bands round the outside (they were solid slabs, lidding the bin) */
                l.add(p(2, 0, 2, 14, 10, 14, W, COMPOST, 1f));
            }
            case SOLAR -> {   /* v0.1.229 a panel of dark blue glass cells in an iron frame, on a post */
                l.add(p(6.5f, 0, 6.5f, 9.5f, 9, 9.5f, M, IRON, 0.9f));
                l.add(p(0, 9, 0, 16, 10.5f, 16, M, IRON, 0.95f));
                for (int cx = 0; cx < 3; cx++) for (int cz = 0; cz < 3; cz++) l.add(p(1 + cx * 4.8f, 10.5f, 1 + cz * 4.8f, 5.4f + cx * 4.8f, 11, 5.4f + cz * 4.8f, C, PANEL, 1.1f));
            }
            case BATTERY -> {   /* v0.1.229 a heavy flywheel in a timber frame on a stone foot */
                l.add(p(0, 0, 0, 16, 3, 16, S, STONE, 0.9f));
                for (float[] g : new float[][]{{0, 0}, {14, 0}, {0, 14}, {14, 14}}) l.add(p(g[0], 3, g[1], g[0] + 2, 16, g[1] + 2, W, DARK, 1f));
                l.add(p(0, 14, 0, 16, 16, 2, W, OAK, 1f)); l.add(p(0, 14, 14, 16, 16, 16, W, OAK, 1f));
            }
            case TURBINE -> {   /* v0.1.229 a long nacelle on a post, the hub out in front */
                l.add(p(4, 4, 3, 12, 12, 16, M, IRON, 0.95f)); l.add(p(3.5f, 3.5f, 13, 12.5f, 12.5f, 16.5f, W, DARK, 1f));
                l.add(p(6.5f, 0, 9, 9.5f, 4, 12, M, IRON, 0.85f));
            }
            case GRINDER -> {   /* v0.1.228 a stone bed, a timber hopper over two iron rollers */
                l.add(p(0, 0, 0, 16, 5, 16, S, STONE, 0.9f));
                l.add(p(0, 5, 2, 2, 12, 14, W, DARK, 1f)); l.add(p(14, 5, 2, 16, 12, 14, W, DARK, 1f));
                l.add(p(1, 12, 1, 15, 16, 3, W, OAK, 1f)); l.add(p(1, 12, 13, 15, 16, 15, W, OAK, 1f)); l.add(p(1, 12, 3, 3, 16, 13, W, OAK, 1f)); l.add(p(13, 12, 3, 15, 16, 13, W, OAK, 1f));
            }
            case DELVER -> {   /* v0.1.227 an iron-bound engine house with a vent stack */
                l.add(p(0, 0, 0, 16, 3, 16, S, STONE, 0.9f));
                l.add(p(1, 3, 1, 15, 13, 15, W, DARK, 1f));
                for (float[] g : new float[][]{{0, 0}, {14, 0}, {0, 14}, {14, 14}}) l.add(p(g[0], 3, g[1], g[0] + 2, 14, g[1] + 2, M, IRON, 0.95f));
                l.add(p(0, 12, 0, 16, 14, 16, M, IRON, 0.9f));
                l.add(p(10, 14, 2, 14, 24, 6, S, STONE, 0.85f)); l.add(p(9.5f, 23, 1.5f, 14.5f, 25, 6.5f, M, IRON, 0.9f));   /* the vent stack */
                l.add(p(4, 13.5f, 8, 9, 16, 13, M, IRON, 1f));   /* the gear box */
            }
            case VAULT -> {   /* v0.1.227 a squat iron-bound strongbox of stone */
                l.add(p(0, 0, 0, 16, 16, 16, S, STONE, 0.82f));
                for (float yy : new float[]{2, 13}) { l.add(p(-0.2f, yy, -0.2f, 16.2f, yy + 1.5f, 16.2f, M, IRON, 0.95f)); }
                for (float[] g : new float[][]{{-0.2f, -0.2f}, {14.2f, -0.2f}, {-0.2f, 14.2f}, {14.2f, 14.2f}}) l.add(p(g[0], 0, g[1], g[0] + 2, 16, g[1] + 2, M, IRON, 0.9f));
                l.add(p(6, 6, -0.4f, 10, 10, 0.2f, M, ROSE, 1.1f));   /* the lock plate */
            }
            case FAN -> {   /* v0.1.226 a timber casing, an iron ring round its mouth */
                l.add(p(0, 0, 6, 16, 16, 16, W, DARK, 1f));
                l.add(p(0, 0, 2, 2, 16, 6, W, OAK, 1f)); l.add(p(14, 0, 2, 16, 16, 6, W, OAK, 1f)); l.add(p(2, 0, 2, 14, 2, 6, W, OAK, 1f)); l.add(p(2, 14, 2, 14, 16, 6, W, OAK, 1f));
                l.add(p(-0.2f, -0.2f, 1.5f, 16.2f, 1.2f, 3, M, IRON, 0.95f)); l.add(p(-0.2f, 14.8f, 1.5f, 16.2f, 16.2f, 3, M, IRON, 0.95f));
                l.add(p(6.5f, 6.5f, 5, 9.5f, 9.5f, 6.1f, M, IRON, 1f));
            }
            case BELT -> {   /* v0.1.225 a leather belt between timber rails, a roller at each end */
                l.add(p(0, 0, 0, 2, 3.5f, 16, W, DARK, 1f)); l.add(p(14, 0, 0, 16, 3.5f, 16, W, DARK, 1f));
                l.add(p(2, 0, 0.5f, 14, 2, 2.5f, M, IRON, 0.9f)); l.add(p(2, 0, 13.5f, 14, 2, 15.5f, M, IRON, 0.9f));
                l.add(p(2, 2, 0, 14, 2.8f, 16, C, BELTING, 1f));
            }
            case CHUTE -> {   /* v0.1.225 a timber hopper narrowing to a spout, bound in iron */
                l.add(p(0, 10, 0, 16, 16, 2, W, OAK, 1f)); l.add(p(0, 10, 14, 16, 16, 16, W, OAK, 1f)); l.add(p(0, 10, 2, 2, 16, 14, W, OAK, 1f)); l.add(p(14, 10, 2, 16, 16, 14, W, OAK, 1f));
                l.add(p(2, 10, 2, 14, 11, 14, W, DARK, 0.8f));
                l.add(p(-0.2f, 12, -0.2f, 16.2f, 13, 16.2f, M, IRON, 0.95f));
                l.add(p(4, 4, 4, 12, 10, 12, W, OAK, 0.95f)); l.add(p(6, 0, 6, 10, 4, 10, W, DARK, 1f)); l.add(p(5.6f, 2, 5.6f, 10.4f, 3, 10.4f, M, IRON, 1f));
            }
            case BORE -> {   /* v0.1.224 a timber derrick on a stone collar */
                l.add(p(0, 0, 0, 16, 3, 5, S, STONE, 0.9f)); l.add(p(0, 0, 11, 16, 3, 16, S, STONE, 0.9f));
                l.add(p(0, 0, 5, 5, 3, 11, S, STONE, 0.9f)); l.add(p(11, 0, 5, 16, 3, 11, S, STONE, 0.9f));   /* the collar round the bore hole */
                for (float[] g : new float[][]{{0.5f, 0.5f}, {13.5f, 0.5f}, {0.5f, 13.5f}, {13.5f, 13.5f}}) l.add(p(g[0], 3, g[1], g[0] + 2, 16, g[1] + 2, W, DARK, 1f));   /* the legs */
                for (float h : new float[]{8f}) { l.add(p(0.5f, h, 0.5f, 15.5f, h + 1.5f, 2.5f, W, OAK, 0.9f)); l.add(p(0.5f, h, 13.5f, 15.5f, h + 1.5f, 15.5f, W, OAK, 0.9f)); l.add(p(0.5f, h, 2.5f, 2.5f, h + 1.5f, 13.5f, W, OAK, 0.9f)); l.add(p(13.5f, h, 2.5f, 15.5f, h + 1.5f, 13.5f, W, OAK, 0.9f)); }   /* a girth of rails */
                l.add(p(0, 14, 0, 16, 16, 3, W, OAK, 1f)); l.add(p(0, 14, 13, 16, 16, 16, W, OAK, 1f)); l.add(p(5, 14.4f, 3, 11, 16, 13, M, IRON, 0.95f));   /* the crown beams and the iron gear box */
                for (float[] g : new float[][]{{3, 3}, {11, 3}, {3, 11}, {11, 11}}) l.add(p(g[0], 16, g[1], g[0] + 2, 27, g[1] + 2, W, DARK, 1f));   /* the tower above, narrowing */
                l.add(p(3, 21, 3, 13, 22, 5, W, OAK, 0.9f)); l.add(p(3, 21, 11, 13, 22, 13, W, OAK, 0.9f));
                l.add(p(2.5f, 27, 2.5f, 13.5f, 29, 13.5f, W, OAK, 1f));   /* the crown block */
                l.add(p(7.2f, 29, 5, 8.8f, 34, 6, W, DARK, 1f)); l.add(p(7.2f, 29, 10, 8.8f, 34, 11, W, DARK, 1f));   /* the sheave's cheeks */
                l.add(p(7.6f, 29.5f, 6, 8.4f, 33.5f, 10, M, IRON, 1.1f));   /* the sheave */
            }
            case HARVESTER -> {
                l.add(p(0, 0, 0, 16, 4, 16, W, DARK, 0.95f));   /* the base */
                for (float[] g : new float[][]{{0, 0}, {14, 0}, {0, 14}, {14, 14}}) l.add(p(g[0], 4, g[1], g[0] + 2, 14, g[1] + 2, W, OAK, 1f));
                l.add(p(0, 14, 0, 16, 16, 16, W, OAK, 0.9f));   /* the roof */
            }
            default -> { }
        }
        return l;
    }
    /**
     * The turning parts at rest, in two sets: the first drawn as it is, the second turned an eighth more (so a wheel
     * of boxes reads as round). The turning axis runs along z through the middle (for the millstone, y; for the saw, x).
     */
    public static List<float[]>[] turning(int flat) {
        @SuppressWarnings("unchecked") List<float[]>[] s = new List[]{new ArrayList<float[]>(), new ArrayList<float[]>()};
        switch (flat) {
            case GLEANER -> {   /* v0.1.242 a rope net on four turning arms round a post */
                s[0].add(p(7, 3, 7, 9, 15, 9, W, OAK, 1f));
                s[0].add(p(2.5f, 9, 7.4f, 13.5f, 10, 8.6f, W, DARK, 1f)); s[0].add(p(7.4f, 9, 2.5f, 8.6f, 10, 13.5f, W, DARK, 1f));
                for (int k = 0; k < 4; k++) s[1].add(p(k < 2 ? 3 : 7.4f, 4, k < 2 ? 7.4f : 3, k < 2 ? 13 : 8.6f, 9, k < 2 ? 8.6f : 13, C, ROPE_TAN, 0.9f));
            }
            case SETTER -> { s[0].add(p(5, 16, 5, 11, 17.4f, 11, M, IRON, 1f)); s[1].add(p(5.05f, 16.02f, 5.05f, 10.95f, 17.35f, 10.95f, M, IRON, 1f)); s[0].add(p(7.4f, 17.3f, 4, 8.6f, 18, 12, W, DARK, 1f)); }   /* v0.1.241 a turning hand-wheel on top */
            case CHURN -> { for (int k = 0; k < 4; k++) s[0].add(rot(p(7.4f, 8, 0.8f, 8.6f, 12.5f, 1.8f, M, IRON, 1f), k)); s[0].add(p(6.8f, 6.8f, 0.5f, 9.2f, 9.2f, 2, M, IRON, 1.05f)); }   /* v0.1.268 a flywheel on its front */
            case FELLER -> {   /* v0.1.264 a round iron saw blade at the front, turning, with its teeth */
                s[0].add(p(3, 5.5f, 0.6f, 13, 10.5f, 1.6f, M, IRON, 1f)); s[0].add(p(5.5f, 3, 0.6f, 10.5f, 13, 1.6f, M, IRON, 1f));
                s[1].add(p(4, 4, 0.6f, 12, 12, 1.6f, M, IRON, 0.92f));
                s[0].add(p(7.3f, 13, 0.7f, 8.7f, 14.6f, 1.5f, M, IRON, 0.8f)); s[0].add(p(7.3f, 1.4f, 0.7f, 8.7f, 3, 1.5f, M, IRON, 0.8f)); s[0].add(p(1.4f, 7.3f, 0.7f, 3, 8.7f, 1.5f, M, IRON, 0.8f)); s[0].add(p(13, 7.3f, 0.7f, 14.6f, 8.7f, 1.5f, M, IRON, 0.8f));   /* teeth */
                s[1].add(p(11.2f, 11.2f, 0.7f, 12.8f, 12.8f, 1.5f, M, IRON, 0.8f)); s[1].add(p(3.2f, 3.2f, 0.7f, 4.8f, 4.8f, 1.5f, M, IRON, 0.8f)); s[1].add(p(3.2f, 11.2f, 0.7f, 4.8f, 12.8f, 1.5f, M, IRON, 0.8f)); s[1].add(p(11.2f, 3.2f, 0.7f, 12.8f, 4.8f, 1.5f, M, IRON, 0.8f));
                s[0].add(p(7, 7, 0.2f, 9, 9, 2.2f, W, DARK, 1f));
            }
            case BREAKER -> {   /* v0.1.240 a spiked iron head turning at the front */
                s[0].add(p(3, 3, 0, 13, 13, 1.6f, M, IRON, 1f)); s[1].add(p(3.05f, 3.05f, 0.02f, 12.95f, 12.95f, 1.55f, M, IRON, 0.92f));
                s[0].add(p(7, 1, -0.8f, 9, 3, 0.4f, M, IRON, 0.8f)); s[0].add(p(7, 13, -0.8f, 9, 15, 0.4f, M, IRON, 0.8f)); s[0].add(p(1, 7, -0.8f, 3, 9, 0.4f, M, IRON, 0.8f)); s[0].add(p(13, 7, -0.8f, 15, 9, 0.4f, M, IRON, 0.8f));
            }
            case CLUTCH -> {   /* v0.1.239 two shaft halves meeting in iron jaws */
                s[0].add(p(6, 6, 0, 10, 10, 6.5f, W, OAK, 1f)); s[0].add(p(6, 6, 9.5f, 10, 10, 16, W, OAK, 1f));
                s[0].add(p(5, 5, 5.5f, 11, 11, 7.5f, M, IRON, 1f)); s[0].add(p(5, 5, 8.5f, 11, 11, 10.5f, M, IRON, 1f));
                s[1].add(p(6.5f, 4.6f, 7.5f, 9.5f, 11.4f, 8.5f, M, IRON, 0.85f));
            }
            case AXLE -> {
                s[0].add(p(6, 6, 0, 10, 10, 16, W, OAK, 1f));
                s[0].add(p(5.6f, 5.6f, 1, 10.4f, 10.4f, 2.5f, M, IRON, 1f)); s[0].add(p(5.6f, 5.6f, 13.5f, 10.4f, 10.4f, 15, M, IRON, 1f));
            }
            case HOUSING -> { for (int k = 0; k < 2; k++) { s[k].add(p(7, 15, 2.5f, 9, 16.4f, 13.5f, M, IRON, 0.9f)); s[k].add(p(2.5f, 15, 7, 13.5f, 16.4f, 9, M, IRON, 0.9f)); } s[0].add(p(5.5f, 15, 5.5f, 10.5f, 16.6f, 10.5f, M, IRON, 1f)); }   /* a cog turning on top */
            case WATERWHEEL -> {
                s[0].add(p(6, 6, 0, 10, 10, 16, W, OAK, 1f));   /* the axle through it */
                for (int k = 0; k < 8; k++) {
                    List<float[]> t = s[k % 2]; int q = k / 2;   /* q quarter-turns, then (odd) an eighth more */
                    t.add(rot(p(7.2f, 8, 4.5f, 8.8f, 29, 5.7f, W, DARK, 0.92f), q)); t.add(rot(p(7.2f, 8, 10.3f, 8.8f, 29, 11.5f, W, DARK, 0.92f), q));   /* spokes, both sides */
                    t.add(rot(p(7.0f, 22, 3.5f, 9.0f, 30, 12.5f, W, OAK, 1f), q));   /* a paddle */
                    t.add(rot(p(-0.6f, 28, 3.8f, 16.6f, 29.6f, 5.2f, W, DARK, 0.85f), q)); t.add(rot(p(-0.6f, 28, 10.8f, 16.6f, 29.6f, 12.2f, W, DARK, 0.85f), q));   /* the rims */
                }
            }
            case WINDMILL -> {
                s[0].add(p(5, 5, -7, 11, 11, 4, W, OAK, 1f));   /* the hub on its windshaft, out in front of the cap */
                for (int k = 0; k < 4; k++) {
                    List<float[]> t = s[0];
                    t.add(rot(p(7, 8, -7, 9, 48, -5, W, DARK, 1f), k));   /* the stock */
                    t.add(rot(p(9, 14, -6.4f, 19, 47, -5.6f, C, CANVAS, 1f), k));   /* the canvas */
                    for (int r = 0; r < 5; r++) t.add(rot(p(9, 14 + r * 8, -7.2f, 19.5f, 15 + r * 8, -4.8f, W, OAK, 0.9f), k));   /* the bars across it */
                    t.add(rot(p(18.5f, 14, -7.2f, 19.5f, 47, -4.8f, W, OAK, 0.9f), k));
                }
            }
            case MILLSTONE -> {
                for (int k = 0; k < 2; k++) s[k].add(p(2, 7, 2, 14, 12.5f, 14, S, STONE, k == 0 ? 1f : 0.96f));   /* the runner stone, round in two squares */
                s[0].add(p(7, 12.5f, 7, 9, 16, 9, W, DARK, 1f)); s[0].add(p(7, 13.5f, 9, 9, 15, 15.5f, W, OAK, 1f));   /* spindle and handle */
            }
            case SAW -> { for (int k = 0; k < 2; k++) s[k].add(p(7.6f, 6, 3, 8.4f, 16, 13, M, IRON, k == 0 ? 1.15f : 1.05f)); }   /* the blade, round in two squares */
            case CRANK -> { s[0].add(p(7, 6, 7, 9, 9, 9, W, DARK, 1f)); s[0].add(p(7, 7, 7, 15, 9, 9, W, OAK, 1f)); s[0].add(p(13.5f, 9, 7, 15.5f, 14, 9, W, OAK, 1.05f)); }   /* the arm and its handle */
            case HAMMER -> { s[0].add(p(7, 11, 3, 9, 13, 13.5f, W, OAK, 1f)); s[0].add(p(5.5f, 7.5f, 2, 10.5f, 12.5f, 6, M, IRON, 1f)); }   /* the helve and its head */
            case BENCH -> { s[0].add(p(9, 14, 5, 13, 15.2f, 9, M, IRON, 1f)); s[1].add(p(9.05f, 14.02f, 5.05f, 12.95f, 15.15f, 8.95f, M, IRON, 1f)); s[0].add(p(10.6f, 14, 6.6f, 11.4f, 16, 7.4f, W, DARK, 1f)); }   /* a little brace-wheel turning on the top */
            case STOP -> { s[0].add(p(5, 5, 5, 11, 11, 11, W, OAK, 1f)); s[1].add(p(5.05f, 5, 5, 10.95f, 11, 11, W, OAK, 1f)); s[0].add(p(4.6f, 7.4f, 4.6f, 11.4f, 8.6f, 11.4f, C, ROPE_TAN, 1f)); }   /* the pulley wheel, eight-sided, and its rope */
            case TURNTABLE -> { s[0].add(p(2.5f, 12, 2.5f, 13.5f, 15.9f, 13.5f, W, OAK, 1f)); s[1].add(p(2.5f, 12.05f, 2.5f, 13.5f, 15.95f, 13.5f, W, OAK, 1f)); s[0].add(p(3, 15.9f, 7.3f, 13, 16.2f, 8.7f, W, DARK, 1f)); s[0].add(p(6, 15.95f, 6, 10, 16.25f, 10, M, IRON, 1f)); }   /* the timber top, an octagon of two squares (the second set turns 45 degrees on), a mark across it and its iron boss */
            case WINCH -> { for (int k = 0; k < 2; k++) { s[k].add(p(3, 5.5f, 5.5f, 13, 10.5f, 10.5f, W, OAK, k == 0 ? 1f : 0.94f)); s[k].add(p(4.5f, 5.2f, 5.2f, 11.5f, 10.8f, 10.8f, C, ROPE_TAN, 1f)); } s[0].add(p(-0.6f, 7.4f, 7.4f, 16.6f, 8.6f, 8.6f, M, IRON, 1f)); }   /* the drum wound with rope, round in two squares, on its iron axle */
            case VAT -> { s[0].add(p(7.2f, 6, 7.2f, 8.8f, 17, 8.8f, W, DARK, 1f)); s[0].add(p(4, 7, 7.5f, 12, 10, 8.5f, W, OAK, 1f)); }   /* the stirring paddle */
            case PRESS -> { s[0].add(p(7, 7, 7, 9, 16.5f, 9, M, IRON, 1f)); s[0].add(p(3.5f, 5, 3.5f, 12.5f, 7, 12.5f, W, OAK, 1f)); s[0].add(p(4, 16.5f, 7.4f, 12, 17.5f, 8.6f, M, IRON, 1f)); }   /* the screw, its platen and the tommy bar */
            case BELLOWS -> { s[0].add(p(1.6f, 2, 4, 14.4f, 7, 14.4f, C, LEATHER, 1f)); s[0].add(p(1, 7, 3, 15, 9, 15, W, OAK, 1f)); }   /* the bag and top board, pumping (render) */
            case BIOGEN -> { for (int k = 0; k < 4; k++) s[0].add(rot(p(7.4f, 8, 16.2f, 8.6f, 14.5f, 17.2f, M, IRON, 1f), k)); s[0].add(p(6.5f, 6.5f, 16, 9.5f, 9.5f, 17.6f, M, IRON, 1.05f)); }   /* a flywheel on its back */
            case COMPOSTER -> { s[0].add(p(7.2f, 9, 7.2f, 8.8f, 16, 8.8f, W, DARK, 1f)); s[0].add(p(3, 9.5f, 7.4f, 13, 10.5f, 8.6f, W, OAK, 1f)); }   /* the stirring paddle */
            case BATTERY -> { for (int k = 0; k < 2; k++) s[k].add(p(2.5f, 5, 2.5f, 13.5f, 12, 13.5f, S, STONE, k == 0 ? 1f : 0.94f)); s[0].add(p(7, 3, 7, 9, 14, 9, M, IRON, 1f)); s[0].add(p(2.4f, 8, 7.4f, 13.6f, 9, 8.6f, M, IRON, 0.9f)); }   /* the flywheel, round in two squares, and its spindle */
            case TURBINE -> { s[0].add(p(6, 6, 0, 10, 10, 4, M, IRON, 1.05f)); }   /* the hub; its three blades are drawn turning in render() */
            case GRINDER -> { for (int k = 0; k < 2; k++) { s[k].add(p(2, 5.5f, 4.2f, 14, 11.5f, 7.6f, M, IRON, k == 0 ? 1f : 0.92f)); s[k].add(p(2, 5.5f, 8.4f, 14, 11.5f, 11.8f, M, IRON, k == 0 ? 0.95f : 0.88f)); } }   /* the rollers, round in two squares */
            case DELVER -> { s[0].add(p(1, 14, 7.2f, 3.5f, 16.5f, 8.8f, M, IRON, 1f)); for (int k = 0; k < 4; k++) s[0].add(rot(p(7.2f, 8, -0.6f, 8.8f, 13.5f, 0.4f, M, IRON, 1f), k)); }   /* a flywheel on its front */
            case FAN -> {   /* v0.1.226 four canvas vanes on timber arms, turning about the way it blows */
                for (int k = 0; k < 4; k++) { List<float[]> t = s[0]; int q = k;
                    t.add(rot(p(7.2f, 8, 3.6f, 8.8f, 14.8f, 4.6f, W, DARK, 1f), q)); t.add(rot(p(8.8f, 9.5f, 3.8f, 12.8f, 14.6f, 4.4f, C, CANVAS, 1f), q)); }
                s[0].add(p(6.8f, 6.8f, 3.2f, 9.2f, 9.2f, 5, W, OAK, 1.05f));
            }
            case BORE -> {   /* v0.1.224 the drill rod through the gear box, a capstan wheel on it */
                s[0].add(p(7, -0.5f, 7, 9, 27, 9, M, IRON, 1f));
                for (int k = 0; k < 2; k++) { s[k].add(p(2.5f, 11, 7.3f, 13.5f, 12.2f, 8.7f, W, OAK, 1f)); s[k].add(p(7.3f, 11, 2.5f, 8.7f, 12.2f, 13.5f, W, OAK, 1f)); }
                s[0].add(p(6, 10.5f, 6, 10, 12.7f, 10, M, IRON, 1.05f));
            }
            case HARVESTER -> { s[0].add(p(7, 7, 1, 9, 9, 15, W, DARK, 1f)); for (int k = 0; k < 4; k++) s[k % 2].add(rot(p(11.5f, 7.3f, 1.5f, 13.5f, 8.7f, 14.5f, W, OAK, 0.95f), k / 2 * 2)); for (int k = 0; k < 4; k++) s[k % 2].add(rot(p(8, 7.6f, 7.4f, 11.5f, 8.4f, 8.6f, W, DARK, 0.85f), k / 2 * 2)); }   /* the reel: slats on spokes round an axle */
            default -> { }
        }
        return s;
    }
    /** A copy of a part drawn in toward the middle (for icons of things bigger than their block). */
    static float[] shrink(float[] q, float f) { float[] c = q.clone(); for (int k : new int[]{0, 1, 3, 4}) c[k] = 8 + (c[k] - 8) * f; return c; }
    /** A copy of the parts darkened by the light where they are. */
    static List<float[]> lit(List<float[]> parts, float light) {
        List<float[]> l = new ArrayList<>(parts.size());
        for (float[] q : parts) { float[] c = q.clone(); c[7] *= light; c[8] *= light; c[9] *= light; l.add(c); }
        return l;
    }
    /** A quarter-turn q times about the middle, in the plane of x and y. */
    static float[] rot(float[] b, int q) {
        for (int i = 0; i < (q & 3); i++) { float x0 = b[0], y0 = b[1], x1 = b[3], y1 = b[4]; b[0] = 16 - y1; b[3] = 16 - y0; b[1] = x0; b[4] = x1; }
        return b;
    }

    /** Draws every industry block near the camera: still parts, then the turning ones at their angle. */
    static void render(MarshintineGameApp app) {
        if (FOUND.isEmpty() || app.terrainTexId == 0) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, app.terrainTexId);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        float light = Math.max(0.35f, (float) Math.max(0, Math.min(1, 0.5 + Math.cos(app.worldTime * Math.PI * 2.0) * 0.9)));
        for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) {
            int x = a[i], y = a[i + 1], z = a[i + 2], id = a[i + 3], meta = a[i + 4];
            if (Math.abs(x - app.px) > 80 || Math.abs(z - app.pz) > 80) continue;
            if (app.chunkWorld != null && app.chunkWorld.getFlatIfLoaded(x, y, z) != id) continue;   /* maintenance 2027-01-02 not where it's gone (broken, another realm or world) */
            float ang = ANGLE.getOrDefault(key(x, y, z), 0f);
            glPushMatrix(); glTranslated(x + 0.5, y + 0.5, z + 0.5);
            orient(id, meta);
            glTranslated(-0.5, -0.5, -0.5);
            MarshintineSwingLanterns.drawParts(lit(placed(id, meta, x, y, z), light));   /* v0.1.265 as it stands: a barrel's water, a box's eggs */
            List<float[]>[] tp = turning(id);
            for (int set = 0; set < 2; set++) {
                if (tp[set].isEmpty()) continue;
                glPushMatrix(); glTranslated(0.5, 0.5, 0.5);
                float spin = ang + set * 45f;
                if (id == BELLOWS) { float squeeze = 0.55f + 0.45f * Math.abs((float) Math.cos(Math.toRadians(ang * 1.5))); glTranslated(0, -0.375, 0); glScalef(1f, squeeze, 1f); glTranslated(0, 0.375, 0); }   /* v0.1.230 the bag squeezes and fills */
                else if (id == HAMMER) { glTranslated(0, 0.25, 0.25); glRotatef(Math.abs((float) Math.sin(Math.toRadians(ang * 2))) * 28f, 1, 0, 0); glTranslated(0, -0.25, -0.25); }   /* the helve lifts and falls */
                else if (id == MILLSTONE || id == HOUSING || id == CRANK || id == BORE) glRotatef(spin, 0, 1, 0);
                else if (id == COMPOSTER || id == BATTERY || id == PRESS) glRotatef(spin, 0, 1, 0);
                else if (id == VAT) glRotatef(spin, 0, 1, 0);   /* v0.1.232 */
                else if (id == WINCH) glRotatef(spin, 1, 0, 0);   /* v0.1.233 the drum turns about its axle */
                else if (id == TURNTABLE) glRotatef(spin * 0.25f, 0, 1, 0);   /* v0.1.234 the top turns slowly */
                else if (id == STOP) glRotatef(spin, 1, 0, 0);   /* v0.1.235 the pulley turns */
                else if (id == SETTER) glRotatef(spin * 0.5f, 0, 1, 0);   /* v0.1.241 its hand-wheel turns */
                else if (id == GLEANER) glRotatef(spin * 0.6f, 0, 1, 0);   /* v0.1.242 its net turns about the post */
                else if (id == BENCH) { glTranslated(0.375, 0, -0.0625); glRotatef(spin, 0, 1, 0); glTranslated(-0.375, 0, 0.0625); }   /* v0.1.237 the brace-wheel turns about its own middle */   /* v0.1.229 (and the press's screw, v0.1.231) */ else if (id == SAW || id == GRINDER) glRotatef(spin, 1, 0, 0); else glRotatef(spin, 0, 0, 1);
                glTranslated(-0.5, -0.5, -0.5);
                MarshintineSwingLanterns.drawParts(lit(tp[set], light));
                glPopMatrix();
            }
            if (id == WINCH) {   /* v0.1.233 the rope down to whoever it holds, with its hook */
                double[] h = HOLDING.get(key(x, y, z));
                if (h != null) {
                    float drop = (float) Math.max(0, (y + 0.3) - h[1]) * 16f;
                    List<float[]> rp = new ArrayList<>();
                    rp.add(p(7.5f, 6 - drop, 7.5f, 8.5f, 6, 8.5f, C, ROPE_TAN, 1f));
                    rp.add(p(6.6f, 4 - drop, 7.2f, 9.4f, 6 - drop, 8.8f, M, IRON, 1f));
                    MarshintineSwingLanterns.drawParts(lit(rp, light));
                }
            }
            if (id == VAT) {   /* v0.1.232 the liquid, the colour of its dye (water when there's none) */
                Box vb = BOXES.get(MarshintineStorage.chestKey(x, y, z));
                int rgb = vb != null && vb.dyeLeft > 0 ? MarshintineDyes.rgb(vb.dye) : -1;
                if (rgb < 0 && vb != null && vb.dyeLeft > 0) { int[] r = vatResult(WOOL, vb.dye); if (r != null) rgb = MarshintineColour.WOOL_RGB[r[0] - MarshintineColour.WOOL0]; }
                float[] c = rgb < 0 ? new float[]{0.28f, 0.42f, 0.55f} : new float[]{((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f};
                List<float[]> liq = new ArrayList<>(); liq.add(p(3, 1.5f, 3, 13, vb != null && (vb.inCount > 0 || vb.dyeLeft > 0) ? 11.5f : 6f, 13, C, c, 1f));
                MarshintineSwingLanterns.drawParts(lit(liq, light));
            }
            if (id == TURBINE) {   /* v0.1.229 three long blades, a third of a turn apart */
                for (int k = 0; k < 3; k++) { glPushMatrix(); glTranslated(0.5, 0.5, 0.5); glRotatef(ang * 1.6f + k * 120f, 0, 0, 1); glTranslated(-0.5, -0.5, -0.5); MarshintineSwingLanterns.drawParts(lit(blade(), light)); glPopMatrix(); }
            }
            if (id == ELEVATOR) {   /* v0.1.243 its buckets climb the belt as it turns */
                List<float[]> bk = new ArrayList<>();
                float ph = ((ang * 2f) % 360f) / 360f * 16f;
                for (int k = 0; k < 3; k++) { float yy = (k * 16f / 3f + ph) % 16f; bk.add(p(4.5f, yy, 1.2f, 11.5f, Math.min(16f, yy + 2.6f), 4.6f, M, IRON, 0.95f)); }
                MarshintineSwingLanterns.drawParts(lit(bk, light));
            }
            if (id == GAUGE) {   /* v0.1.238 the needle swings with how full the chest is */
                int lv = gaugeAt(x, y, z);
                glPushMatrix(); glTranslated(0.5, 0.5, 0.2); glRotatef(120f - lv * 16f, 0, 0, 1); glTranslated(-0.5, -0.5, -0.2);
                List<float[]> nd = new ArrayList<>(); nd.add(p(7.6f, 8, 3.1f, 8.4f, 12, 3.5f, C, NEEDLE, 1f));
                MarshintineSwingLanterns.drawParts(lit(nd, light));
                glPopMatrix();
            }
            if (id == SORTER) {   /* v0.1.236 its slats run too */
                List<float[]> sl = new ArrayList<>();
                float ph = ((ang * 3f) % 360f) / 360f * 16f;
                for (int k = 0; k < 4; k++) { float zz = (k * 4 + 16 - ph) % 16f; sl.add(p(2.2f, 2.8f, zz, 13.8f, 3.05f, Math.min(16f, zz + 1.2f), C, SLAT, 1f)); }
                MarshintineSwingLanterns.drawParts(lit(sl, light));
            }
            if (id == BELT) {   /* v0.1.225 the belt's cross slats run along it as it turns */
                List<float[]> sl = new ArrayList<>();
                float ph = ((ang * 3f) % 360f) / 360f * 16f;
                for (int k = 0; k < 4; k++) { float zz = (k * 4 + 16 - ph) % 16f; sl.add(p(2.2f, 2.8f, zz, 13.8f, 3.05f, Math.min(16f, zz + 1.2f), C, SLAT, 1f)); }
                MarshintineSwingLanterns.drawParts(lit(sl, light));
            }
            if (id == BORE) {   /* v0.1.224 the bore's rods down the shaft, turning, and its bit at the foot */
                Bore bb = BORES.get(MarshintineStorage.chestKey(x, y, z));
                int depth = bb == null ? 0 : Math.min(bb.depth, BORE_DEPTH);
                if (depth > 0) {
                    glPushMatrix(); glTranslated(0.5, 0.5, 0.5); glRotatef(ang, 0, 1, 0); glTranslated(-0.5, -0.5, -0.5);
                    MarshintineSwingLanterns.drawParts(lit(rods(depth), light));
                    glPopMatrix();
                }
            }
            glPopMatrix();
        }
        for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) if (a[i + 3] == DELVER) {   /* v0.1.227 the frame over its chunk, the gantry and the drill head */
            int x = a[i], y = a[i + 1], z = a[i + 2];
            if (Math.abs(x - app.px) > 96 || Math.abs(z - app.pz) > 96) continue;
            if (app.chunkWorld != null && app.chunkWorld.getFlatIfLoaded(x, y, z) != DELVER) continue;   /* maintenance 2027-01-02 */
            Delve st = DELVES.get(MarshintineStorage.chestKey(x, y, z));
            glPushMatrix(); glTranslated(Math.floorDiv(x, 16) * 16, y, Math.floorDiv(z, 16) * 16);
            MarshintineSwingLanterns.drawParts(lit(frameParts(st, y, st != null && st.cool > 0), light));
            glPopMatrix();
        }
        for (Deck d : DECKS.values()) {   /* v0.1.235 the platform decks */
            if (!d.seen || Math.abs(d.cx - app.px) > 80 || Math.abs(d.cz - app.pz) > 80) continue;
            glPushMatrix(); glTranslated(d.cx - 0.5, d.top - 0.5, d.cz - 0.5);
            MarshintineSwingLanterns.drawParts(lit(deckModel(), light));
            glPopMatrix();
        }
        glPopAttrib(); glColor3f(1f, 1f, 1f);
    }
    /** The frame round its chunk (in sixteenths from the chunk's corner at the frame's height), and the gantry over the layer's work. */
    public static List<float[]> frameParts(Delve st, int y, boolean hot) {
        List<float[]> l = new ArrayList<>();
        float t = 18, b = 14;   /* the rails run just over the frame's own level */
        l.add(p(0, b, 0, 256, t, 3, M, IRON, 0.9f)); l.add(p(0, b, 253, 256, t, 256, M, IRON, 0.9f));
        l.add(p(0, b, 3, 3, t, 253, M, IRON, 0.9f)); l.add(p(253, b, 3, 256, t, 253, M, IRON, 0.9f));
        for (float[] g : new float[][]{{0, 0}, {252, 0}, {0, 252}, {252, 252}}) l.add(p(g[0], -16, g[1], g[0] + 4, 22, g[1] + 4, W, DARK, 1f));   /* the corner posts */
        if (st == null || st.layer == Integer.MIN_VALUE) return l;
        int[] c = sweep(Math.min(255, st.idx));
        float gx = c[0] * 16 + 6, hz = c[1] * 16 + 8;
        l.add(p(gx, t, 0, gx + 4, t + 4, 256, W, OAK, 1f));   /* the gantry across */
        l.add(p(gx - 2, t - 1, hz - 4, gx + 6, t + 5, hz + 4, M, hot ? HOT : IRON, 1f));   /* the carriage */
        int depth = Math.max(0, Math.min(160, y - st.layer));
        for (int d = 0; d < depth; d++) l.add(p(gx + 1, -16f * d - 16, hz - 1, gx + 3, -16f * d, hz + 1, M, IRON, 0.85f));   /* the drill string */
        float foot = -16f * depth;
        l.add(p(gx - 1, foot - 3, hz - 3, gx + 5, foot + 3, hz + 3, M, hot ? HOT : IRON, 1.15f));   /* the drill head */
        return l;
    }
    /** Turns the model's frame (built facing north, turning about z) to the block's own. */
    /** One wind turbine blade, from the hub outward (three blocks long), tapering. */
    public static List<float[]> blade() {
        List<float[]> l = new ArrayList<>();
        l.add(p(6.8f, 10, 1, 9.2f, 26, 2.6f, W, BLADE, 1f)); l.add(p(7.0f, 26, 1.1f, 9.0f, 42, 2.5f, W, BLADE, 0.97f)); l.add(p(7.3f, 42, 1.3f, 8.7f, 56, 2.3f, W, BLADE, 0.94f));
        return l;
    }
    /** The bore's rods, a block at a time, from its foot up to the rig; jointed with iron and a cobalt bit at the bottom. */
    public static List<float[]> rods(int depth) {
        List<float[]> l = new ArrayList<>();
        for (int d = 1; d <= depth; d++) {
            float y0 = -16f * d;
            l.add(p(7.2f, y0, 7.2f, 8.8f, y0 + 16, 8.8f, M, IRON, 0.9f));
            l.add(p(6.6f, y0 + 14.6f, 6.6f, 9.4f, y0 + 16, 9.4f, M, IRON, 1f));   /* a joint */
        }
        float foot = -16f * depth;
        l.add(p(5.5f, foot, 5.5f, 10.5f, foot + 3, 10.5f, M, IRON, 1.15f)); l.add(p(6.5f, foot - 0.01f, 6.5f, 9.5f, foot + 0.5f, 9.5f, M, IRON, 0.7f));   /* the bit */
        return l;
    }
    static void orient(int id, int meta) {
        if (id == CLUTCH) { int a = meta & 3; if (a == 0) glRotatef(90f, 0, 1, 0); else if (a == 1) glRotatef(90f, 1, 0, 0); }   /* v0.1.239 lies like an axle (and its yoke turns with it) */
        if (id == AXLE) { int a = meta & 3; if (a == 0) glRotatef(90f, 0, 1, 0); else if (a == 1) glRotatef(90f, 1, 0, 0); return; }
        if (id == HOUSING || id == MILLSTONE || id == CRANK || id == BORE || id == CHUTE || id == VAULT || id == SOLAR || id == BATTERY || id == COMPOSTER || id == PRESS || id == VAT || id == TURNTABLE) return;
        glRotatef(-90f * (meta & 3), 0, 1, 0);
    }

    /** Icons: the still and turning parts together, as at rest. */
    public static int[] iconAt(int id, int S) {
        if (isGrit(id)) return gritIcon(id, S);
        if (id == WATERING_CAN || id == FULL_CAN) return MarshintineHome.iconFromParts(canParts(id == FULL_CAN), S, (tile, size) -> tile == M ? MarshintineLanterns.face(tile, size) : MarshintineHome.face(tile, size));   /* v0.1.260 */
        if (id == PEBBLES) return pebbleIcon(S);   /* v0.1.228 */
        if (id == TUSHKAR || id == PEAT_TURF || id == DRIED_PEAT) return MarshintineHome.iconFromParts(id == TUSHKAR ? tushkarParts() : peatParts(id == DRIED_PEAT), S, (tile, size) -> tile == M ? MarshintineLanterns.face(tile, size) : MarshintineHome.face(tile, size));   /* v0.1.271 */
        if (id == CROWDIE_OATCAKES) return MarshintineHome.iconFromParts(crowdieOatcakeParts(), S, (tile, size) -> MarshintineHome.face(tile, size));   /* v0.1.269 */
        if (id == CROWDIE) return MarshintineHome.iconFromParts(crowdieParts(), S, (tile, size) -> MarshintineHome.face(tile, size));   /* v0.1.269 */
        if (id == BUTTER || id == BANNOCK) return MarshintineHome.iconFromParts(id == BUTTER ? butterParts() : bannockParts(), S, (tile, size) -> MarshintineHome.face(tile, size));   /* v0.1.268 */
        List<float[]> l = new ArrayList<>(still(id)); List<float[]>[] t = turning(id); l.addAll(t[0]);
        if (id == TURBINE) {   /* v0.1.229 the nacelle at its own size, the long blades drawn in to fit */
            List<float[]> m = new ArrayList<>();
            for (float[] q : l) m.add(shrink(q, 0.8f));
            for (float[] q : blade()) { m.add(shrink(q, 0.22f)); m.add(shrink(rot(q.clone(), 2), 0.22f)); }
            l = m;
        }
        if (id == WATERWHEEL || id == WINDMILL) { List<float[]> m = new ArrayList<>(); for (float[] q : l) { float[] c = q.clone(); float s = 16f / 60f; for (int k : new int[]{0, 1, 3, 4}) c[k] = 8 + (c[k] - 8) * (id == WINDMILL ? s : 0.5f); m.add(c); } l = m; }
        return MarshintineHome.iconFromParts(l, S, (tile, size) -> tile == M ? MarshintineLanterns.face(tile, size) : MarshintineHome.face(tile, size));
    }
}
