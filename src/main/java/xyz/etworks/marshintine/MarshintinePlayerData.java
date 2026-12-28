package xyz.etworks.marshintine;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Per-world save files inside the world's own folder ({@code realms/<name>_<seed>/}):
 * <ul>
 *   <li>{@code player.dat}: position, look, health, hunger, hotbar/inventory and backpack (int item ids); since v0.1.5 an
 *       optional trailing {@code HUNG} tag holds saturation and exhaustion (older readers ignore it, older files
 *       simply lack it, so the format version stays 3)</li>
 *   <li>{@code world.dat}: spawn point, time of day, statistics and chest contents (int item ids); since v0.1.5 an
 *       optional trailing {@code BOAT} tag lists the currachs and {@code CTAG} the book ids on chest stacks</li>
 * </ul>
 * Both are GZIP'd, versioned, CRC-checked and written atomically. Nothing about the player is global any
 * more, so a new or different world always starts from its own state.
 */
public final class MarshintinePlayerData {
    private MarshintinePlayerData() {}

    public static final int PLAYER_MAGIC = 0x52424950; // "RBIP"
    public static final int WORLD_MAGIC = 0x52424957;  // "RBIW"
    public static final int VERSION = 3;               // = MarshintineRegionStorage.SAVE_FORMAT_VERSION
    public static final int HUNGER_TAG = 0x48554E47;  // "HUNG" (v0.1.5 trailing tag)
    public static final int BOAT_TAG = 0x424F4154;    // "BOAT" (v0.1.5 trailing tag in world.dat)
    public static final int TAGS_TAG = 0x54414753;    // "TAGS" (v0.1.5 trailing tag in player.dat: book ids on stacks)
    public static final int CHEST_TAGS_TAG = 0x43544147; // "CTAG" (v0.1.5 trailing tag in world.dat)
    public static final int ARMOR_TAG = 0x41524D52, MODE_TAG = 0x474D4F44;   // "ARMR", "GMOD" (v0.1.6 trailing tags)
    public static final int WOLF_TAG = 0x574F4C46, SIGN_TAG = 0x5349474E, FIRE_TAG = 0x46495245; // "WOLF", "SIGN", "FIRE" (v0.1.5)
    public static final int CART_TAG = 0x43415254;
    public static final int PRESET_TAG = 0x50525354;   // "PRST" (v0.1.20 world type in world.dat)   // "CART" (v0.1.7 minecarts: x, y, z, chest, id)
    public static final int BONUS_TAG = 0x424F4E55, VEIL_TAG = 0x5645494C;   // "BONU" (player), "VEIL" (world): v0.1.9
    /** "PLOT" (world, visual polish): unopened structure chests {"x,y,z" -> loot table}, so saved chunks keep their loot. */
    public static final int LOOT_TAG = 0x504C4F54;
    /** "DISP" (world, v0.1.13): what item frames, weapon racks and armor stands hold (see MarshintineDisplay). */
    public static final int DISP_TAG = 0x44495350;
    /** v0.1.14: "GENV" world.dat trailing tag, the terrain generation version (absent: 113, a realm from before v0.1.14). */
    public static final int GENV_TAG = 0x47454E56;
    public static final int FARM_TAG = 0x4641524D;    // "FARM" (v0.1.71: farm positions, old-style crops and tilled soil)
    public static final int TOWR_TAG = 0x544F5752;   /* "TOWR" world: Battle Tower floors cleared, {x, z, mask} each (v0.1.101) */
    public static final int CLDR_TAG = 0x434C4452;   /* "CLDR" world: chunk loaders, dimension x y z each (v0.1.97) */
    /** "BAUB" (player, v0.1.112): the worn baubles {8 ids, 8 tags}, the canisters used {hearts, eons} and a pack's extra 18 slots {id, count, tag}. */
    public static final int BAUB_TAG = 0x42415542;
    public static final int WDIM_TAG = 0x57444D53;   /* "WDMS" world (v0.1.118 bug hunt): the world each tamed wolf is in, one int per WOLF entry; written last */
    public static final int ENCH_TAG = 0x454E4348, XPLV_TAG = 0x58504C56, ARMT_TAG = 0x41524D54;   // "ENCH" world: the realm's enchantment sets; "XPLV", "ARMT" player: experience and armour tags (v0.1.92)
    public static final int DEEP_TAG = 0x44454550;    // "DEEP" (v0.1.88: {roothearts broken, Rootmother down})
    public static final int RIFT_TAG = 0x52494654;    // "RIFT" (v0.1.81: {rifts closed, Warden down})
    public static final int ANCR_TAG = 0x414E4352;    // "ANCR" (v0.1.80: the Rift Anchor, {x, y, z, dimension})
    public static final int SHRN_TAG = 0x5348524E;    // "SHRN" (v0.1.75: a god's blessing and the gods' anger, {god, seconds, seconds})
    public static final int WFLAG_TAG = 0x57464C47;   // "WFLG" (v0.1.69 realm flags: bit 0 = made with structures off)
    /** "DROP" (v0.1.17 trailing tag in world.dat): items lying on the ground {id, tag, x, y, z} survive a save. */
    public static final int DROP_TAG = 0x44524F50;
    public static final int MAX_SAVED_DROPS = 2048;
    /** "VCOF" (player, v0.1.13): the Veil Coffer store that follows its player to every coffer. */
    public static final int COFFER_TAG = 0x56434F46;
    public static final int INV_SLOTS = 36, BACKPACK_SLOTS = 18, CHEST_SLOTS = 27;

    /** Everything stored in player.dat. */
    public static final class Player {
        public double x, y, z;
        public float yaw, pitch;
        public int health, hunger;
        /** v0.1.5 hunger state; NaN when the file predates it. */
        public float saturation = Float.NaN, exhaustion = Float.NaN;
        /** v0.1.5 stack tags (book ids) of the inventory and backpack slots (trailing TAGS tag). */
        public final int[] invTags = new int[INV_SLOTS], backpackTags = new int[BACKPACK_SLOTS];
        public final int[] invIds = new int[INV_SLOTS], invCounts = new int[INV_SLOTS];
        public final int[] backpackIds = new int[BACKPACK_SLOTS], backpackCounts = new int[BACKPACK_SLOTS];
        /** v0.1.6 armour (helmet, chestplate, leggings, boots) and game mode (0 survival, 1 creative; -1 = world default). */
        public final int[] armor = new int[4];
        public final int[] armorTags = new int[4];   // v0.1.92 enchantments on armour
        public int[] xp = null;                       // v0.1.92 {level, points}
        /** v0.1.13 the player's own Veil Coffer store (27 slots; trailing VCOF tag): ids, counts, tags. */
        public final int[] cofferIds = new int[27], cofferCounts = new int[27], cofferTags = new int[27];
        public int gameMode = -1;
        /** v0.1.9 Master Runestone gifts: bit 1 the Cairn's Ward, bit 2 the Loch's breath. */
        public int bonuses;
        /** v0.1.112 baubles: 8 slots and their tags, the canisters used, and a worn pack's extra 18 slots. */
        public final int[] baubles = new int[8], baubleTags = new int[8];
        public int hearts, eons;
        public final int[] packIds = new int[18], packCounts = new int[18], packTags = new int[18];
    }

    /** Everything stored in world.dat. */
    public static final class World {
        public double spawnX, spawnY, spawnZ;
        /** Tick of the 24,000-tick day (saves before v0.1.3 held a 0..1 sun phase; see MarshintineDayCycle). */
        public float worldTime;
        public int mined, placed, crystals, sheep, slept, enchanted;
        public double walked;
        public final Map<String, int[]> chestIds = new HashMap<>();
        public final Map<String, int[]> chestCounts = new HashMap<>();
        /** v0.1.5 currachs: {x, y, z, yaw} each (trailing BOAT tag). */
        public final java.util.List<double[]> boats = new java.util.ArrayList<>();
        /** v0.1.9: the dimension the player is in, the bosses beaten (bits 1, 2) and the lit portals {dim, x, y, z, alongX}. */
        public int dimension, defeated;
        public final java.util.List<int[]> portals = new java.util.ArrayList<>();
        /** v0.1.14: terrain generation version (GENV tag); a world.dat without the tag is from before v0.1.14. */
        public int genVersion = MarshintineWorld114.GEN_VERSION;
        public int preset;   // v0.1.20 world type
        public int flags;    // v0.1.69: bit 0 = structures off
        /** v0.1.71: positions the farm looks after {x, y, z}; old-style crops "x,y,z,TYPE,stage,progress"; old tilled soil "x,y,z". */
        public final java.util.List<int[]> farm = new java.util.ArrayList<>();
        public float[] favour = null;   // v0.1.75 {god, blessing seconds, anger seconds}
        public int[] anchor = null;     // v0.1.80 {x, y, z, dimension}
        public int[] rifts = null;      // v0.1.81 {rifts closed, Warden down}
        public int[] deep = null;       // v0.1.88 {roothearts broken, Rootmother down}
        public int[] ench = null;       // v0.1.92 the enchantment set table (MarshintineEnchants.save)
        public int[] towers = null;     /* v0.1.101 Battle Towers (MarshintineBattleTowers.save) */
        public int[] loaders = null;    /* v0.1.97 chunk loaders (MarshintineAstral.save) */
        public final java.util.List<String> oldCrops = new java.util.ArrayList<>(), oldTilled = new java.util.ArrayList<>();
        /** v0.1.7 minecarts: {x, y, z, chest 0/1, id} each (trailing CART tag; chest carts keep their load under "cart:id"). */
        public final java.util.List<double[]> carts = new java.util.ArrayList<>();
        /** v0.1.5 stack tags of chest slots (trailing CTAG tag). */
        public final Map<String, int[]> chestTags = new HashMap<>();
        /** v0.1.5 tamed wolves {x, y, z, collar, sitting (0/1), hp} (trailing WOLF tag). */
        public final java.util.List<double[]> wolves = new java.util.ArrayList<>();
        /** v0.1.119: the dimension of each wolf, in the same order (trailing WDMS tag; empty in older saves = all in the saved dimension). */
        public final java.util.List<Integer> wolfDims = new java.util.ArrayList<>();
        /** v0.1.5 sign texts by "x,y,z" (trailing SIGN tag) and campfire contents by "x,y,z" (FIRE tag). */
        public final Map<String, String> signs = new HashMap<>();
        public final Map<String, float[]> fires = new HashMap<>();
        /** Structure chests not yet opened, by coordinate (trailing PLOT tag). */
        public final Map<String, String> pendingLoot = new HashMap<>();
        /** Display blocks' contents by key (trailing DISP tag, v0.1.13). */
        public final Map<String, int[]> display = new HashMap<>();
        /** v0.1.17: items on the ground, {id, tag, x, y, z}. */
        public final List<double[]> drops = new ArrayList<>();
        /** v0.1.6 game mode new players start in (0 survival, 1 creative; trailing GMOD tag). */
        public int gameMode = 0;
    }

    /**
     * The player file of the realm: {@code players/<uuid>.dat} for the signed-in profile (v0.1.8). Older realms keep
     * their {@code player.dat}; it is read when the profile has no file yet and is never overwritten.
     */
    public static Path playerFile(Path worldDir) {
        MarshintineSession s = MarshintineSession.current;
        return s == null ? legacyPlayerFile(worldDir) : MarshintineSession.playerFile(worldDir, s.uuid());
    }
    /** The pre-v0.1.8 player file: data/player.dat since v0.1.174 (a realm not yet moved keeps it beside the label). */
    public static Path legacyPlayerFile(Path worldDir) { return inData(worldDir, "player.dat"); }
    /** world.dat (time, containers, signs ...): data/world.dat since v0.1.174 (a realm not yet moved keeps it in the realm folder). */
    public static Path worldFile(Path worldDir) { return inData(worldDir, "world.dat"); }
    /** True when the realm has a world.dat (it has been played). */
    public static boolean hasWorld(Path worldDir) { return worldDir != null && Files.exists(worldFile(worldDir)); }

    /** v0.1.174: a realm file kept in data/, or where an older realm still has it until it is moved. */
    static Path inData(Path root, String name) {
        Path now = MarshintineRealmLayout.data(root).resolve(name), old = root.resolve(name);
        return !Files.exists(now) && Files.exists(old) && MarshintineRealmLayout.needsUpgrade(root) ? old : now;
    }

    // ------------------------------------------------------------------------------------------

    public static void writePlayer(Path worldDir, Player p) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buf);
        out.writeInt(PLAYER_MAGIC); out.writeInt(VERSION);
        out.writeDouble(p.x); out.writeDouble(p.y); out.writeDouble(p.z);
        out.writeFloat(p.yaw); out.writeFloat(p.pitch);
        out.writeInt(p.health); out.writeInt(p.hunger);
        out.writeInt(INV_SLOTS);
        for (int i = 0; i < INV_SLOTS; i++) { out.writeInt(p.invIds[i]); out.writeInt(p.invCounts[i]); }
        out.writeInt(BACKPACK_SLOTS);
        for (int i = 0; i < BACKPACK_SLOTS; i++) { out.writeInt(p.backpackIds[i]); out.writeInt(p.backpackCounts[i]); }
        if (!Float.isNaN(p.saturation)) { out.writeInt(HUNGER_TAG); out.writeFloat(p.saturation); out.writeFloat(Float.isNaN(p.exhaustion) ? 0f : p.exhaustion); }
        boolean anyTag = false; for (int t : p.invTags) anyTag |= t != 0; for (int t : p.backpackTags) anyTag |= t != 0;
        if (anyTag) { out.writeInt(TAGS_TAG); for (int t : p.invTags) out.writeInt(t); for (int t : p.backpackTags) out.writeInt(t); }
        boolean anyArmor = false; for (int a : p.armor) anyArmor |= a != 0;
        if (anyArmor) { out.writeInt(ARMOR_TAG); for (int a : p.armor) out.writeInt(a); }
        if (p.gameMode >= 0) { out.writeInt(MODE_TAG); out.writeInt(p.gameMode); }
        if (p.bonuses != 0) { out.writeInt(BONUS_TAG); out.writeInt(p.bonuses); }
        boolean coffer = false; for (int c : p.cofferCounts) coffer |= c != 0;
        if (p.xp != null && p.xp.length >= 2 && (p.xp[0] > 0 || p.xp[1] > 0)) { out.writeInt(XPLV_TAG); out.writeInt(p.xp[0]); out.writeInt(p.xp[1]); }   // v0.1.92
        boolean anyArmT = false; for (int t : p.armorTags) anyArmT |= t != 0;
        if (anyArmT) { out.writeInt(ARMT_TAG); for (int t : p.armorTags) out.writeInt(t); }
        boolean baub = p.hearts != 0 || p.eons != 0; for (int b : p.baubles) baub |= b != 0; for (int c : p.packCounts) baub |= c != 0;   /* v0.1.112: written last, so an older build reads everything before it */
        if (coffer) { out.writeInt(COFFER_TAG); for (int i = 0; i < 27; i++) { out.writeInt(p.cofferIds[i]); out.writeInt(p.cofferCounts[i]); out.writeInt(p.cofferTags[i]); } }
        if (baub) { out.writeInt(BAUB_TAG); for (int i = 0; i < 8; i++) out.writeInt(p.baubles[i]); for (int i = 0; i < 8; i++) out.writeInt(p.baubleTags[i]);
            out.writeInt(p.hearts); out.writeInt(p.eons);
            for (int i = 0; i < 18; i++) { out.writeInt(p.packIds[i]); out.writeInt(p.packCounts[i]); out.writeInt(p.packTags[i]); } }
        Path pf = playerFile(worldDir);
        if (pf.getParent() != null) Files.createDirectories(pf.getParent());
        writeChecked(pf, buf.toByteArray());
    }

    /** Reads player.dat, or returns null when the world has no player file yet (or it is unreadable). */
    public static Player readPlayer(Path worldDir) {
        try {
            Path pf = playerFile(worldDir);
            if (!Files.exists(pf)) pf = legacyPlayerFile(worldDir);   // a realm from before v0.1.8
            DataInputStream in = readChecked(pf, PLAYER_MAGIC);
            if (in == null) return null;
            Player p = new Player();
            p.x = in.readDouble(); p.y = in.readDouble(); p.z = in.readDouble();
            p.yaw = in.readFloat(); p.pitch = in.readFloat();
            p.health = in.readInt(); p.hunger = in.readInt();
            int n = in.readInt();
            for (int i = 0; i < n; i++) { int id = in.readInt(), c = in.readInt(); if (i < INV_SLOTS) { p.invIds[i] = id; p.invCounts[i] = c; } }
            int b = in.readInt();
            for (int i = 0; i < b; i++) { int id = in.readInt(), c = in.readInt(); if (i < BACKPACK_SLOTS) { p.backpackIds[i] = id; p.backpackCounts[i] = c; } }
            while (in.available() >= 4) {   // optional trailing tags, any order (v0.1.5)
                int tag = in.readInt();
                if (tag == HUNGER_TAG && in.available() >= 8) {
                    float sat = in.readFloat(), ex = in.readFloat();
                    if (Float.isFinite(sat)) p.saturation = Math.max(0f, Math.min(20f, sat));
                    if (Float.isFinite(ex)) p.exhaustion = Math.max(0f, Math.min(40f, ex));
                } else if (tag == TAGS_TAG && in.available() >= 4 * (INV_SLOTS + BACKPACK_SLOTS)) {
                    for (int i = 0; i < INV_SLOTS; i++) p.invTags[i] = in.readInt();
                    for (int i = 0; i < BACKPACK_SLOTS; i++) p.backpackTags[i] = in.readInt();
                } else if (tag == ARMOR_TAG && in.available() >= 16) {
                    for (int i = 0; i < 4; i++) p.armor[i] = in.readInt();
                } else if (tag == MODE_TAG && in.available() >= 4) {
                    p.gameMode = MarshintineSpectator.clampMode(in.readInt());   // v0.1.70: 3 is Spectator
                } else if (tag == COFFER_TAG && in.available() >= 27 * 12) {
                    for (int i = 0; i < 27; i++) { p.cofferIds[i] = in.readInt(); p.cofferCounts[i] = in.readInt(); p.cofferTags[i] = in.readInt(); }
                } else if (tag == XPLV_TAG && in.available() >= 8) { p.xp = new int[]{in.readInt(), in.readInt()};   // v0.1.92
                } else if (tag == ARMT_TAG && in.available() >= 16) { for (int i = 0; i < 4; i++) p.armorTags[i] = in.readInt();
                } else if (tag == BAUB_TAG && in.available() >= 4 * (16 + 2 + 54)) {   // v0.1.112
                    for (int i = 0; i < 8; i++) p.baubles[i] = in.readInt();
                    for (int i = 0; i < 8; i++) p.baubleTags[i] = in.readInt();
                    p.hearts = Math.max(0, Math.min(MarshintineBaubles.MAX_HEARTS, in.readInt())); p.eons = Math.max(0, Math.min(MarshintineBaubles.MAX_EONS, in.readInt()));
                    for (int i = 0; i < 18; i++) { p.packIds[i] = in.readInt(); p.packCounts[i] = in.readInt(); p.packTags[i] = in.readInt(); }
                } else if (tag == BONUS_TAG && in.available() >= 4) {
                    p.bonuses = in.readInt() & 3;
                } else break;
            }
            if (!Double.isFinite(p.x) || !Double.isFinite(p.y) || !Double.isFinite(p.z)) return null;
            sanitize(p.invIds, p.invCounts); sanitize(p.backpackIds, p.backpackCounts); sanitize(p.cofferIds, p.cofferCounts); sanitize(p.packIds, p.packCounts);   // v0.1.32 (v0.1.112 the pack)
            p.health = Math.max(0, Math.min(40, p.health)); p.hunger = Math.max(0, Math.min(20, p.hunger));
            return p;
        } catch (Exception e) {
            System.err.println("[SAVE] player.dat unreadable: " + e.getMessage());
            return null;
        }
    }

    /** v0.1.32: a slot with no item or a count outside 1..9999 is emptied (never a negative or runaway stack). */
    static void sanitize(int[] ids, int[] counts) {
        if (ids == null || counts == null) return;
        for (int i = 0; i < Math.min(ids.length, counts.length); i++) if (ids[i] == 0 || counts[i] <= 0 || counts[i] > 9999) { ids[i] = 0; counts[i] = 0; }
    }

    public static void writeWorld(Path worldDir, World w) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buf);
        out.writeInt(WORLD_MAGIC); out.writeInt(VERSION);
        out.writeDouble(w.spawnX); out.writeDouble(w.spawnY); out.writeDouble(w.spawnZ);
        out.writeFloat(w.worldTime);
        out.writeInt(w.mined); out.writeInt(w.placed); out.writeInt(w.crystals); out.writeInt(w.sheep);
        out.writeInt(w.slept); out.writeInt(w.enchanted); out.writeDouble(w.walked);
        out.writeInt(w.chestIds.size());
        for (Map.Entry<String, int[]> e : w.chestIds.entrySet()) {
            out.writeUTF(e.getKey());
            int[] ids = e.getValue(), cnts = w.chestCounts.get(e.getKey());
            for (int i = 0; i < CHEST_SLOTS; i++) {
                out.writeInt(ids != null && i < ids.length ? ids[i] : 0);
                out.writeInt(cnts != null && i < cnts.length ? cnts[i] : 0);
            }
        }
        if (w.gameMode != 0) { out.writeInt(MODE_TAG); out.writeInt(w.gameMode); }
        if (!w.boats.isEmpty()) {
            out.writeInt(BOAT_TAG); out.writeInt(w.boats.size());
            for (double[] b : w.boats) { out.writeDouble(b[0]); out.writeDouble(b[1]); out.writeDouble(b[2]); out.writeFloat((float) b[3]); }
        }
        java.util.List<Map.Entry<String, int[]>> ct = new java.util.ArrayList<>();
        for (Map.Entry<String, int[]> e : w.chestTags.entrySet()) { boolean any = false; for (int t : e.getValue()) any |= t != 0; if (any) ct.add(e); }
        if (!ct.isEmpty()) {
            out.writeInt(CHEST_TAGS_TAG); out.writeInt(ct.size());
            for (Map.Entry<String, int[]> e : ct) { out.writeUTF(e.getKey()); for (int i = 0; i < CHEST_SLOTS; i++) out.writeInt(i < e.getValue().length ? e.getValue()[i] : 0); }
        }
        if (!w.wolves.isEmpty()) {
            out.writeInt(WOLF_TAG); out.writeInt(w.wolves.size());
            for (double[] v : w.wolves) for (int i = 0; i < 6; i++) out.writeDouble(v[i]);
        }
        if (!w.signs.isEmpty()) {
            out.writeInt(SIGN_TAG); out.writeInt(w.signs.size());
            for (Map.Entry<String, String> e : w.signs.entrySet()) { out.writeUTF(e.getKey()); out.writeUTF(e.getValue()); }
        }
        if (!w.fires.isEmpty()) {
            out.writeInt(FIRE_TAG); out.writeInt(w.fires.size());
            for (Map.Entry<String, float[]> e : w.fires.entrySet()) { out.writeUTF(e.getKey()); out.writeInt(e.getValue().length); for (float f : e.getValue()) out.writeFloat(f); }
        }
        if (w.dimension != 0 || w.defeated != 0 || !w.portals.isEmpty()) {
            out.writeInt(VEIL_TAG); out.writeInt(w.dimension); out.writeInt(w.defeated); out.writeInt(w.portals.size());
            for (int[] p : w.portals) for (int i = 0; i < 5; i++) out.writeInt(p[i]);
        }
        if (!w.carts.isEmpty()) {
            out.writeInt(CART_TAG); out.writeInt(w.carts.size());
            for (double[] c : w.carts) { out.writeDouble(c[0]); out.writeDouble(c[1]); out.writeDouble(c[2]); out.writeInt((int) c[3]); out.writeInt((int) c[4]); }
        }
        if (!w.pendingLoot.isEmpty()) {
            out.writeInt(LOOT_TAG); out.writeInt(w.pendingLoot.size());
            for (Map.Entry<String, String> e : w.pendingLoot.entrySet()) { out.writeUTF(e.getKey()); out.writeUTF(e.getValue()); }
        }
        if (!w.display.isEmpty()) { out.writeInt(DISP_TAG); MarshintineDisplay.write(out, w.display); }
        if (!w.drops.isEmpty()) {   // v0.1.17
            int n = Math.min(MAX_SAVED_DROPS, w.drops.size());
            out.writeInt(DROP_TAG); out.writeInt(n);
            for (int i = 0; i < n; i++) { double[] d = w.drops.get(i); out.writeInt((int) d[0]); out.writeInt((int) d[1]); out.writeDouble(d[2]); out.writeDouble(d[3]); out.writeDouble(d[4]); }
        }
        out.writeInt(GENV_TAG); out.writeInt(w.genVersion);   // v0.1.14
        if (w.preset != 0) { out.writeInt(PRESET_TAG); out.writeInt(w.preset); }   // v0.1.20 (older versions stop reading here, harmlessly)
        if (w.flags != 0) { out.writeInt(WFLAG_TAG); out.writeInt(w.flags); }   // v0.1.69
        if (!w.farm.isEmpty() || !w.oldCrops.isEmpty() || !w.oldTilled.isEmpty()) {   // v0.1.71
            out.writeInt(FARM_TAG); out.writeInt(w.farm.size());
            for (int[] p : w.farm) { out.writeInt(p[0]); out.writeInt(p[1]); out.writeInt(p[2]); }
            out.writeInt(w.oldCrops.size()); for (String s : w.oldCrops) out.writeUTF(s);
            out.writeInt(w.oldTilled.size()); for (String s : w.oldTilled) out.writeUTF(s);
        }
        if (w.anchor != null && w.anchor.length >= 4) { out.writeInt(ANCR_TAG); for (int i = 0; i < 4; i++) out.writeInt(w.anchor[i]); }   // v0.1.80
        if (w.rifts != null && w.rifts.length >= 2) { out.writeInt(RIFT_TAG); out.writeInt(w.rifts[0]); out.writeInt(w.rifts[1]); }   // v0.1.81
        if (w.deep != null && w.deep.length >= 2) { out.writeInt(DEEP_TAG); out.writeInt(w.deep[0]); out.writeInt(w.deep[1]); }   // v0.1.88
        if (w.ench != null && w.ench.length > 1) { out.writeInt(ENCH_TAG); out.writeInt(w.ench.length); for (int v : w.ench) out.writeInt(v); }   // v0.1.92
        if (w.towers != null && w.towers.length > 0) { out.writeInt(TOWR_TAG); out.writeInt(w.towers.length); for (int v : w.towers) out.writeInt(v); }   /* v0.1.101 */
        if (w.loaders != null && w.loaders.length > 0) { out.writeInt(CLDR_TAG); out.writeInt(w.loaders.length); for (int v : w.loaders) out.writeInt(v); }   /* v0.1.97 */
        if (w.favour != null && w.favour.length >= 3 && (w.favour[1] > 0f || w.favour[2] > 0f)) { out.writeInt(SHRN_TAG); out.writeInt((int) w.favour[0]); out.writeFloat(w.favour[1]); out.writeFloat(w.favour[2]); }   // v0.1.75
        if (!w.wolfDims.isEmpty() && w.wolfDims.size() == w.wolves.size()) { out.writeInt(WDIM_TAG); out.writeInt(w.wolfDims.size()); for (int d : w.wolfDims) out.writeInt(d); }   /* v0.1.119: last, so older readers stop here having read everything else */
        writeChecked(worldFile(worldDir), buf.toByteArray());
    }

    public static World readWorld(Path worldDir) {
        try {
            DataInputStream in = readChecked(worldFile(worldDir), WORLD_MAGIC);
            if (in == null) return null;
            World w = new World();
            w.genVersion = MarshintineWorld114.LEGACY_VERSION;   // replaced by the GENV tag when the save has one
            w.spawnX = in.readDouble(); w.spawnY = in.readDouble(); w.spawnZ = in.readDouble();
            w.worldTime = in.readFloat();
            w.mined = in.readInt(); w.placed = in.readInt(); w.crystals = in.readInt(); w.sheep = in.readInt();
            w.slept = in.readInt(); w.enchanted = in.readInt(); w.walked = in.readDouble();
            int chests = in.readInt();
            for (int c = 0; c < chests; c++) {
                String k = in.readUTF();
                int[] ids = new int[CHEST_SLOTS], cnts = new int[CHEST_SLOTS];
                for (int i = 0; i < CHEST_SLOTS; i++) { ids[i] = in.readInt(); cnts[i] = in.readInt(); }
                w.chestIds.put(k, ids); w.chestCounts.put(k, cnts);
            }
            while (in.available() >= 8) {   // optional trailing tags, any order (v0.1.5)
                int tag = in.readInt();
                if (tag == MODE_TAG) { w.gameMode = MarshintineSpectator.clampMode(in.readInt()); }
                else if (tag == BOAT_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 28; i++) {
                        double x = in.readDouble(), y = in.readDouble(), z = in.readDouble(); float yaw = in.readFloat();
                        if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) w.boats.add(new double[]{x, y, z, yaw});
                    }
                } else if (tag == CHEST_TAGS_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 2; i++) {
                        String k = in.readUTF(); int[] t = new int[CHEST_SLOTS];
                        for (int j = 0; j < CHEST_SLOTS; j++) t[j] = in.readInt();
                        w.chestTags.put(k, t);
                    }
                } else if (tag == WDIM_TAG) {   /* v0.1.119 */
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 4; i++) w.wolfDims.add(in.readInt());
                } else if (tag == WOLF_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 48; i++) { double[] v = new double[6]; for (int j = 0; j < 6; j++) v[j] = in.readDouble(); if (Double.isFinite(v[0]) && Double.isFinite(v[1]) && Double.isFinite(v[2])) w.wolves.add(v); }
                } else if (tag == SIGN_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 4; i++) { String k = in.readUTF(); w.signs.put(k, in.readUTF()); }
                } else if (tag == VEIL_TAG) {
                    { int d = in.readInt(); w.dimension = d == 1 || d == 2 ? d : 0; } w.defeated = in.readInt() & 15;   // v0.1.22: 2 = the Hollow, bit 4 = the Warden; v0.1.38: bit 8 = the Vesper Wraith
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 20; i++) { int[] p = new int[5]; for (int j = 0; j < 5; j++) p[j] = in.readInt(); w.portals.add(p); }
                } else if (tag == CART_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 32; i++) {
                        double x = in.readDouble(), y = in.readDouble(), z = in.readDouble(); int chest = in.readInt(), id = in.readInt();
                        if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) w.carts.add(new double[]{x, y, z, chest, id});
                    }
                } else if (tag == GENV_TAG) { w.genVersion = in.readInt();   // v0.1.14
                } else if (tag == WFLAG_TAG) { w.flags = in.readInt();   // v0.1.69
                } else if (tag == DEEP_TAG) { w.deep = new int[]{in.readInt(), in.readInt()};   // v0.1.88
                } else if (tag == TOWR_TAG) { int n = in.readInt(); if (n < 0 || n > 300_000 || in.available() < 4L * n) break; w.towers = new int[n]; for (int i = 0; i < n; i++) w.towers[i] = in.readInt();   /* v0.1.101 */
                } else if (tag == CLDR_TAG) { int n = in.readInt(); if (n < 0 || n > 400_000 || in.available() < 4L * n) break; w.loaders = new int[n]; for (int i = 0; i < n; i++) w.loaders[i] = in.readInt();   /* v0.1.97 */
                } else if (tag == ENCH_TAG) { int n = in.readInt(); if (n < 0 || n > 4_000_000 || in.available() < 4L * n) break; w.ench = new int[n]; for (int i = 0; i < n; i++) w.ench[i] = in.readInt();   // v0.1.92
                } else if (tag == RIFT_TAG) { w.rifts = new int[]{in.readInt(), in.readInt()};   // v0.1.81
                } else if (tag == ANCR_TAG) { w.anchor = new int[]{in.readInt(), in.readInt(), in.readInt(), in.readInt()};   // v0.1.80
                } else if (tag == SHRN_TAG) { w.favour = new float[]{in.readInt(), in.readFloat(), in.readFloat()};   // v0.1.75
                } else if (tag == FARM_TAG) {   // v0.1.71
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 12; i++) w.farm.add(new int[]{in.readInt(), in.readInt(), in.readInt()});
                    int m = in.available() >= 4 ? in.readInt() : 0;
                    for (int i = 0; i < m && in.available() >= 2; i++) w.oldCrops.add(in.readUTF());
                    int t = in.available() >= 4 ? in.readInt() : 0;
                    for (int i = 0; i < t && in.available() >= 2; i++) w.oldTilled.add(in.readUTF());
                } else if (tag == PRESET_TAG) { int p = in.readInt(); w.preset = p >= 0 && p < MarshintinePresets.IDS.length ? p : 0;   // v0.1.20
                } else if (tag == DROP_TAG) {   // v0.1.17
                    int n = in.readInt();
                    for (int i = 0; i < Math.min(n, MAX_SAVED_DROPS) && in.available() >= 32; i++) {
                        int id = in.readInt(), t = in.readInt(); double x = in.readDouble(), y = in.readDouble(), z = in.readDouble();
                        if (id > 0 && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) w.drops.add(new double[]{id, t, x, y, z});
                    }
                } else if (tag == DISP_TAG) { MarshintineDisplay.read(in, w.display);
                } else if (tag == LOOT_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 4; i++) { String k = in.readUTF(); w.pendingLoot.put(k, in.readUTF()); }
                } else if (tag == FIRE_TAG) {
                    int n = in.readInt();
                    for (int i = 0; i < n && in.available() >= 6; i++) { String k = in.readUTF(); int len = in.readInt(); float[] f = new float[Math.max(0, Math.min(64, len))]; for (int j = 0; j < len; j++) { float v = in.readFloat(); if (j < f.length) f[j] = v; } w.fires.put(k, f); }
                } else break;
            }
            return w;
        } catch (Exception e) {
            System.err.println("[SAVE] world.dat unreadable: " + e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------

    /** GZIP(body + CRC32 of body), written to a temporary file and moved into place. */
    private static void writeChecked(Path file, byte[] body) throws IOException {
        Files.createDirectories(file.getParent());
        CRC32 crc = new CRC32(); crc.update(body);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp)))) {
            out.write(body);
            out.writeLong(crc.getValue());
        }
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Returns a stream positioned after magic+version, or null if the file is missing; throws if damaged. */
    private static DataInputStream readChecked(Path file, int magic) throws IOException {
        if (!Files.isRegularFile(file)) return null;
        byte[] all;
        try (var in = new GZIPInputStream(Files.newInputStream(file))) { all = in.readAllBytes(); }
        if (all.length < 16) throw new IOException("truncated");
        CRC32 crc = new CRC32(); crc.update(all, 0, all.length - 8);
        long stored = new DataInputStream(new ByteArrayInputStream(all, all.length - 8, 8)).readLong();
        if (stored != crc.getValue()) throw new IOException("checksum mismatch");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(all, 0, all.length - 8));
        if (in.readInt() != magic) throw new IOException("wrong file type");
        int v = in.readInt();
        if (v != VERSION) throw new IOException("save format v" + v + " is not supported by Alpha " + MarshintineVersion.NUMBER);
        return in;
    }
}
