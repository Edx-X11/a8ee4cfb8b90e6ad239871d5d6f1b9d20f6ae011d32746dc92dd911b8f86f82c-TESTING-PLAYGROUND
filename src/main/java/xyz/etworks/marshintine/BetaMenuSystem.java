package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class BetaMenuSystem {
    public MarshintineCommandCores.Editor coreEditor; public boolean coreRunRequested;   /* v0.1.197 the Command Core editor */
    public enum Screen { TITLE, SELECT_REALM, CREATE_REALM, IN_GAME, PAUSED, INVENTORY, CRAFTING_TABLE, CHEST_UI, KILN_UI, SKIN_WARDROBE, MULTIPLAYER, ENCHANT_UI, TINKER_UI, BOOK_UI, SIGN_UI, CATALOG, MODS, VOID_TERMINAL, ANVIL_UI, WAYSTONE_UI, LOOM_UI, SMITH_UI, MASON_UI, GAME_RULES, CORE_UI } public final int[] tinkerSlots = new int[3]; public final int[] tinkerCounts = new int[3]; public final int[] enchantSlots = new int[3]; public final int[] enchantCounts = new int[3]; public int enchantSeed = 101, enchantPower = 0; public final int[] backpackIds = new int[18]; public final int[] backpackCounts = new int[18]; public String directIpInput = "127.0.0.1"; public LanMultiplayer net;
    public final int[] invIds = new int[36];
    public final int[] invCounts = new int[36];
    public final int[] craftGrid = new int[4];
    public final int[] craftCounts = new int[4];
    public final int[] tableGrid = new int[9];
    public final int[] tableCounts = new int[9];
    public final Map<String, int[]> chestIds = new HashMap<>();
    public final Map<String, int[]> chestCounts = new HashMap<>();
    public String activeChestKey = "0,0,0";
    /** Title of the open 27-slot container (chest, barrel, crate, hopper or cart; v0.1.13). */
    public String chestTitle = "STORAGE CHEST";
    /** v0.1.13: keys of the containers near the player (for Quick-Stack), and a hook told when a container's contents change. */
    public java.util.function.Supplier<List<String>> nearbyContainers;
    public java.util.function.Consumer<String> containerChanged;

    void drawSmallButton(int x, int y, int w, int h, String label, double mx, double my) {
        boolean over = hit(mx, my, x, y, w, h);
        glDisable(GL_TEXTURE_2D);
        glColor3f(over ? 0.30f : 0.20f, over ? 0.18f : 0.13f, over ? 0.34f : 0.24f); fillRect(x, y, w, h);
        strokeRect(x, y, w, h, 0.96f, 0.45f, 0.71f);
        drawCentered(x + w / 2, y + (h - 9) / 2, label, 1.4f, 0.99f, 0.97f, 0.98f);
    }
    /** Kiln slots (v0.1.5): input A, fuel, output, input B (see MarshintineKiln). */
    public final int[] kilnSlots = new int[MarshintineKiln.SLOTS];
    public final int[] kilnCounts = new int[MarshintineKiln.SLOTS];
    public final MarshintineKiln.State kilnState = new MarshintineKiln.State();
    /**
     * Stack tags (v0.1.5): a Book & Quill or Signed Journal carries its bookId (positive = a book file of this world,
     * negative = one of the pre-written explorer journals). Tags follow their item through clicks, shift-clicks,
     * drags, chests, the backpack, the cursor and dropped items; tagged items never stack.
     */
    public final int[] invTags = new int[36], backpackTags = new int[18];
    public int cursorTag = 0;
    public final int[] loomIds = new int[3], loomCounts = new int[3], loomTags = new int[3];
    public final int[] benchIds = new int[1], benchCounts = new int[1], benchTags = new int[1]; public int benchKind, benchShape = -1;   /* v0.1.160 the Mason's and Joiner's Benches */
    public final int[] smithIds = new int[3], smithCounts = new int[3], smithTags = new int[3];   /* v0.1.154 the smithing table: template, piece, material */   /* v0.1.153 the loom: banner, dye, pattern scroll */
    public final Map<String, int[]> chestTags = new HashMap<>();
    /** v0.1.168: the Game Rules screen edits the new realm's rules (from Create Realm) or the open realm's (from the game menu). */
    public boolean rulesForNew = true;
    public void openGameRules(boolean forNew) { rulesForNew = forNew; rulesPage = 0; screen = Screen.GAME_RULES; }
    static final int RULES_PER_PAGE = 22; int rulesPage;
    /** v0.1.169: the realm list's Single Life lines, read from each realm's rules (refreshed every few seconds). */
    final java.util.Map<String, String> lifeLines = new java.util.HashMap<>(); long lifeLinesAt;
    MarshintineGameRules editedRules() { return rulesForNew ? MarshintineGameRules.pending : MarshintineGameRules.current; }
    long packCountAt; int packCount;
    /** v0.1.40: how many of an item fit in one slot (its own limit: beds, tools, buckets and runestones stack lower than 64). */
    public static int cap(int id) { return MarshintineStorage.maxStack(id); }
    /** v0.1.151: items that stack only with the same tag (Dyeable Candles by colour, bee homes by their colony, filled bee jars). */
    public static boolean byTag(int id) { int i = id & 0xFFFF; return i == MarshintineLamps.DYEABLE || i == MarshintineBees.BEE_NEST || i == MarshintineBees.BEEHIVE || i == MarshintineBees.BEE_JAR_FULL || i == MarshintineBanners.BANNER || i == MarshintineBanners.DYEABLE_BED || i == MarshintineBanners.PATTERN_SCROLL || i == MarshintineTrims.TEMPLATE; }   /* v0.1.153 banners stack only with the same design, scrolls with the same set */
    public static boolean tagged(int id) { return byTag(id) || id == 206 || id == 207 || id == MarshintineFireworks.STAR || id == MarshintineFireworks.ROCKET || MarshintineWriting.isScroll(id); }   /* v0.1.144 bug hunt: scrolls carry their writing in the tag too (moving one lost it) */
    /** v0.1.91: what keeps its tag when it moves: tagged items, and tools (their tag is their wear). */
    public static boolean keepsTag(int id) { return tagged(id) || (id & 0xFFFF) == MarshintineEnchants.BOOK || MarshintineEnchantedScrolls.is(id) || MarshintineWaystations.isWarpScroll(id) || MarshintineToolWear.wears(id) || MarshintineEnchants.enchantable(id); }   // v0.1.92: and anything that can carry enchantments
    /** The open book (v0.1.5) and who signs it; bookAction gets 1 = embed map, 2 = signed. */
    public final MarshintineBookScreen book = new MarshintineBookScreen();
    public String playerName = "A Highlander";
    /** The sign being edited (v0.1.5). */
    public MarshintineSigns signs;
    /** v0.1.6: armour slots (helmet, chestplate, leggings, boots), the creative catalog and the selected hotbar slot. */
    public final int[] armorIds = new int[4];
    public final MarshintineCatalogScreen catalog = new MarshintineCatalogScreen();
    public int hotbarSelected = 0;
    public java.util.function.IntConsumer bookAction = a -> { };
    /** The tag array that belongs to an id array (inventory, backpack or a chest), or null. */
    public int[] tagsOf(int[] ids) {
        if (ids == invIds) return invTags;
        if (ids == backpackIds) return backpackTags;
        if (ids == packIds) return packTags;   // v0.1.112
        if (ids == craftGrid) return craftGridTags;
        if (ids == tableGrid) return tableGridTags;
        if (ids == enchantSlots) return enchantTags;   // v0.1.92
        if (ids == tinkerSlots) return tinkerTags;
        if (ids == anvilIds) return anvilTags;
        for (Map.Entry<String, int[]> e : chestIds.entrySet()) if (e.getValue() == ids) return chestTags.computeIfAbsent(e.getKey(), k -> new int[27]);
        return null;
    }
    static int tagAt(int[] tags, int i) { return tags == null || i < 0 || i >= tags.length ? 0 : tags[i]; }
    static void setTag(int[] tags, int i, int v) { if (tags != null && i >= 0 && i < tags.length) tags[i] = v; }
    public float kilnFuelTime = 0f, kilnCookTime = 0f;
    public int cursorId = 0;
    public int cursorCount = 0;
    public int terrainTexId = 0, itemsTexId = 0;
    public double mouseX = 0, mouseY = 0; public boolean shiftDown = false; public final JeiItemBrowser jei = new JeiItemBrowser(); private int lastDragSlot = -1; private long lastClickMs = 0L; private int lastClickId = 0;
    private String hoverTip = null;
    /** v0.1.160: a plain tip for a bench button. */
    public void hoverTipForBench(String t) { hoverTip = t; richTip = null; }
    private java.util.List<MarshintineTooltip.Line> richTip = null;   /* v0.1.140 clean item tooltips */
    public Path skinsDir, skinFile; public final List<Path> skinList = new ArrayList<>(); public int selectedSkinIdx = 0;
    public java.awt.image.BufferedImage skinImg;
    public boolean slimArms = false;
    public int activeColor = 0xFFF472B6;

    public static final class RealmEntry {
        public final String name, seedText;
        public final long numericSeed;
        public boolean favorite;
        /** Cached check: saved by an older version that this one cannot open (null = not checked yet). */
        public Boolean legacy = null;
        public boolean isLegacy() {
            if (legacy == null) legacy = MarshintineRegionStorage.isLegacyRealm(name, numericSeed);
            return legacy;
        }
        public RealmEntry(String name, String seedText, long numericSeed, boolean favorite) {
            this.name = name; this.seedText = seedText; this.numericSeed = numericSeed; this.favorite = favorite;
        }
    }

    public Screen screen = Screen.TITLE;
    public boolean showF3 = false;
    public final List<RealmEntry> realms = new ArrayList<>();
    public int selectedRealmIdx = 0, activeInputField = 0;
    /** One-line notice shown on the realm list (e.g. why an old world cannot be opened); null = none. */
    public String realmNotice = null;
    public String newRealmName = "Old Valley", newRealmSeed = "";
    private final Path saveIndexPath;

    static { MarshintineRealmStorage.ensureRealmsFolder(); }
    public BetaMenuSystem(Path gameRoot) {
        this.saveIndexPath = MarshintinePlatformPaths.dataFor(gameRoot).resolve("save").resolve("realms_index.txt");
        this.skinsDir = gameRoot.resolve("skins"); refreshSkinList();
        loadSkinSheet();
        loadRealms();
    }

    public void refreshSkinList() {
        skinList.clear();
        try { Files.createDirectories(skinsDir); try (var s = Files.list(skinsDir)) { s.filter(p -> p.toString().toLowerCase().endsWith(".png")).sorted().forEach(skinList::add); } } catch (Exception ignored) {}
        if (skinList.isEmpty()) skinList.add(skinsDir.resolve("default_skin.png"));
        selectedSkinIdx = Math.max(0, Math.min(selectedSkinIdx, skinList.size() - 1));
        skinFile = skinList.get(selectedSkinIdx); loadSkinSheet();
    }
    public void cycleSkin(int d) { if (!skinList.isEmpty()) { selectedSkinIdx = Math.floorMod(selectedSkinIdx + d, skinList.size()); skinFile = skinList.get(selectedSkinIdx); loadSkinSheet(); } }
    public void saveSkinCopy() {
        try { Files.createDirectories(skinsDir); Path c = skinsDir.resolve("custom_skin_" + (System.currentTimeMillis() % 100000) + ".png"); javax.imageio.ImageIO.write(skinImg, "PNG", c.toFile()); refreshSkinList(); selectedSkinIdx = Math.max(0, skinList.indexOf(c)); skinFile = skinList.get(selectedSkinIdx); } catch (Exception ignored) {}
    }
    public void importSkinPng() {
        try { java.awt.FileDialog fd = new java.awt.FileDialog((java.awt.Frame) null, "Import Skin PNG", java.awt.FileDialog.LOAD); fd.setFile("*.png"); fd.setVisible(true); if (fd.getFile() != null) { Path d = skinsDir.resolve(fd.getFile()); Files.copy(Paths.get(fd.getDirectory(), fd.getFile()), d, StandardCopyOption.REPLACE_EXISTING); refreshSkinList(); selectedSkinIdx = Math.max(0, skinList.indexOf(d)); skinFile = skinList.get(selectedSkinIdx); loadSkinSheet(); } } catch (Exception ignored) {}
    }
    public void loadSkinSheet() {
        try { if (Files.exists(skinFile)) skinImg = javax.imageio.ImageIO.read(skinFile.toFile()); } catch (Exception ignored) {}
        if (skinImg == null) skinImg = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
    }
    public void saveSkinSheet() {
        try { Files.createDirectories(skinFile.getParent()); javax.imageio.ImageIO.write(skinImg, "PNG", skinFile.toFile()); } catch (Exception ignored) {}
    }

    public boolean addItem(int id, int count) { return addItem(id, count, 0); }

    /** Adds items to the inventory; a tagged item (book) goes alone into an empty slot with its tag. */
    public boolean addItem(int id, int count, int tag) { return id != 0 && count > 0 && addItemLeft(id, count, tag) == 0; }

    /** Adds what fits and returns how many did not. Callers that hand items over must deal with the rest ({@link #giveOrDrop} does). */
    public int addItemLeft(int id, int count, int tag) {
        if (id < 0) id &= 0xFF;   // an old byte-sized id above 127
        if (id == 0 || count <= 0) return 0;
        int left = count;
        if (byTag(id)) {   /* v0.1.151: onto a stack with the same tag first */
            int cap = cap(id);
            for (int i = 0; i != 36 && left > 0; i++) if (invIds[i] == id && invTags[i] == tag && invCounts[i] < cap) { int add = Math.min(cap - invCounts[i], left); invCounts[i] += add; left -= add; }
        }
        if (keepsTag(id)) {
            for (int i = 0; i != 36 && left > 0; i++) if (invIds[i] == 0) { invIds[i] = id; invCounts[i] = Math.min(cap(id), left); invTags[i] = tag; left -= invCounts[i]; }
        } else {
            int cap = cap(id);
            for (int i = 0; i != 36 && left > 0; i++) if (invIds[i] == id && invCounts[i] < cap) { int add = Math.min(cap - invCounts[i], left); invCounts[i] += add; left -= add; }
            for (int i = 0; i != 36 && left > 0; i++) if (invIds[i] == 0) { invIds[i] = id; invCounts[i] = Math.min(cap, left); invTags[i] = 0; left -= invCounts[i]; }
        }
        if (left < count) RecipeUnlockJournal.onItemObtained(id);
        return left;
    }

    /** True when at least one of this item fits in the inventory. */
    public boolean hasRoom(int id) {
        for (int i = 0; i != 36; i++) if (invIds[i] == 0 || (invIds[i] == id && invCounts[i] < cap(id) && !tagged(id))) return true;
        return false;
    }

    /** Where items go that no longer fit: the game drops them at the player's feet. */
    public interface Overflow { void drop(int id, int count, int tag); }
    public Overflow overflow;

    /** Gives items to the player; whatever does not fit lands on the ground instead of vanishing. */
    public void giveOrDrop(int id, int count) { giveOrDrop(id, count, 0); }
    public void giveOrDrop(int id, int count, int tag) {
        if (id < 0) id &= 0xFF;
        int left = addItemLeft(id, count, tag);
        if (left > 0 && overflow != null) overflow.drop(id, left, tag);
    }

    public void tickKiln(float dt) {
        MarshintineKiln.tick(kilnState, kilnSlots, kilnCounts, dt);
        kilnCookTime = MarshintineKiln.progress(kilnState) * 3.0f; kilnFuelTime = kilnState.burnLeft;
    }
    public int[] getCraftResult() {
        int[] rp = MarshintineToolWear.repair(craftGrid, craftGridTags);   // v0.1.91: two worn tools make one
        if (rp != null) return rp;
        int[] dc = MarshintineLamps.dyeCraft(craftGrid, craftGridTags);   /* v0.1.151 Dyeable Candles mix their colour */
        if (dc != null) return dc;
        int[] lc = MarshintineCurses.dyeCraft(craftGrid, craftGridTags);   /* v0.1.152 dyed (and washed) leather */
        if (lc != null) return lc;
        int[] bc = bannerAndBedCraft(craftGrid, craftGridTags); if (bc != null) return bc;   /* v0.1.153 */
        int[] fw = MarshintineFireworks.craft(craftGrid, craftGridTags);   // v0.1.7 shapeless firework recipes
        return fw != null ? fw : matchBetaRecipe(new int[]{craftGrid[0], craftGrid[1], 0, craftGrid[2], craftGrid[3], 0, 0, 0, 0});
    }
    /** v0.1.153: a plain banner and a dye (base colour), the Dyeable Bed and dyes (mixed colour), a bed and a dye (the nearest coloured bed). */
    static int[] bannerAndBedCraft(int[] grid, int[] tags) {
        int[] r = MarshintineBanners.dyeCraft(grid, tags); if (r != null) return r;
        r = MarshintineTrims.copyCraft(grid, tags); if (r != null) return r;   /* v0.1.154 a template copied */
        r = MarshintineBeds.dyeCraft(grid, tags); if (r != null) return r;
        return MarshintineBeds.recolour(grid);
    }
    public int[] getTableResult() {
        int[] rp = MarshintineToolWear.repair(tableGrid, tableGridTags);   // v0.1.91
        if (rp != null) return rp;
        int[] dc = MarshintineLamps.dyeCraft(tableGrid, tableGridTags);   /* v0.1.151 */
        if (dc != null) return dc;
        int[] lc = MarshintineCurses.dyeCraft(tableGrid, tableGridTags);   /* v0.1.152 */
        if (lc != null) return lc;
        int[] bc = bannerAndBedCraft(tableGrid, tableGridTags); if (bc != null) return bc;   /* v0.1.153 */
        int[] fw = MarshintineFireworks.craft(tableGrid, tableGridTags);
        return fw != null ? fw : matchBetaRecipe(tableGrid);
    }

    /** Armour patterns for every set: cobalt ingot (iron), rose gold, rose crystal, wool, leather and corundum (v0.1.6). */
    static int[] armourRecipe(int[] p, int h, int w) {
        if (w != 3) return null;
        int m = 0;
        for (int v : p) if (v != 0) { if (m == 0) m = v; else if (v != m) return null; }
        int base = switch (m) { case 85 -> 122; case 87 -> 126; case 7 -> 130; case 30 -> 134; case 184 -> 258; case 48 -> 262; case 539 -> 545; case 558 -> 566; default -> 0; };   /* v0.1.110 the Harvester's set, woven of bloomgrain */   /* v0.1.97 astral alloy */
        if (base == 0) return null;
        String shape = new StringBuilder().append(h).append(':').append(java.util.Arrays.stream(p).mapToObj(v -> v == 0 ? "." : "#").reduce("", String::concat)).toString();
        return switch (shape) {
            case "2:####.#" -> new int[]{base, 1};          // helmet
            case "3:#.#######" -> new int[]{base + 1, 1};   // chestplate
            case "3:####.##.#" -> new int[]{base + 2, 1};   // leggings
            case "2:#.##.#" -> new int[]{base + 3, 1};      // boots
            default -> null;
        };
    }

    /** v0.1.7 shaped recipes over the trimmed pattern p (h rows, w columns); null when none matches. */
    static int[] machineRecipe(int[] p, int h, int w) {
        final int I = 85, G = 87, S = 12, M = 237, C = 171, P = 10;
        if (h == 3 && w == 3) {
            if (eq(p, I, 0, I, I, S, I, I, 0, I)) return new int[]{246, 16};
            if (eq(p, G, 0, G, G, S, G, G, M, G)) return new int[]{288, 6};
            if (eq(p, I, 0, I, I, 241, I, I, M, I)) return new int[]{289, 6};
            if (eq(p, P, P, P, C, I, C, C, M, C)) return new int[]{248, 1};
            if (eq(p, I, 0, I, I, 14, I, 0, I, 0)) return new int[]{250, 1};
            if (eq(p, C, C, C, C, 74, C, C, M, C)) return new int[]{251, 1};
            if (eq(p, C, C, C, C, 0, C, C, M, C)) return new int[]{291, 1};
            if (eq(p, 194, 194, 194, 65, 65, 65, 0, 48, 0)) return new int[]{252, 1};
            if (eq(p, 3, 273, 3, 3, M, 3, 3, 3, 3)) return new int[]{292, 1};
            if (eq(p, 196, 57, 196, 57, 196, 57, 196, 57, 196)) return new int[]{253, 1};
            // v0.1.9: standing stones and the cauldron
            if (eq(p, 3, 195, 3, 195, 3, 195, 3, 195, 3)) return new int[]{255, 4};
            if (eq(p, 3, 3, 3, 3, 197, 3, 3, 3, 3)) return new int[]{294, 1};
            if (eq(p, I, 0, I, I, 0, I, I, I, I)) return new int[]{295, 1};
            // [[Baa Added Ideas]] (v0.1.12)
            if (eq(p, 3, 3, 3, 3, 255, 3, 3, M, 3)) return new int[]{317, 2};
            if (eq(p, 0, P, 0, 0, S, 0, 3, M, 3)) return new int[]{323, 1};
        }
        if (h == 2 && w == 3 && eq(p, I, S, I, I, I, I)) return new int[]{318, 1};   // Highland Stew Pot
        if (h == 2 && w == 3 && eq(p, I, 0, I, I, I, I)) return new int[]{286, 1};
        if (h == 2 && w == 1 && p[0] == 14 && p[1] == 286) return new int[]{287, 1};
        if (h == 2 && w == 1 && p[0] == 277 && p[1] == 248) return new int[]{290, 1};
        if (h == 2 && w == 3 && eq(p, 194, 0, 194, 0, 194, 0)) return new int[]{300, 3};   // glass vials (v0.1.9)
        if (p.length == 2 && (MarshintineAlchemy.isPotion(p[0]) && p[1] == 196 || MarshintineAlchemy.isPotion(p[1]) && p[0] == 196))
            return new int[]{(MarshintineAlchemy.isPotion(p[0]) ? p[0] : p[1]) + 6, 1};   // splash vial
        if (h == 1 && w == 1 && p[0] == 9) return new int[]{282, 2};
        if (h == 1 && w == 1 && p[0] == 275) return new int[]{283, 2};
        return null;
    }

    static boolean eq(int[] p, int... want) { return java.util.Arrays.equals(p, want); }

    // ------------------------------------------------------------------ v0.1.95 the recipe guide

    /** The game's whole shaped-recipe check over a 3x3 grid, for the recipe guide's search. */
    static int[] probeRecipe(int[] g) { return matchBetaRecipe(g.clone()); }

    static final int GUIDE_ROW_H = 24, GUIDE_TOP = 50, GUIDE_ROWS = 8, GUIDE_PREVIEW_Y = 254;
    int guideScroll = 0;
    MarshintineRecipeGuide.Recipe guideHover = null;

    /** Inventory plus whatever already sits in the open grid: the grid is handed back before a fill. */
    java.util.Map<Integer, Integer> guideTotals() {
        java.util.Map<Integer, Integer> t = MarshintineRecipeGuide.totals(invIds, invCounts);
        int[] g = screen == Screen.CRAFTING_TABLE ? tableGrid : craftGrid, c = screen == Screen.CRAFTING_TABLE ? tableCounts : craftCounts;
        for (int i = 0; i < g.length; i++) if (g[i] > 0 && c[i] > 0) t.merge(g[i], c[i], Integer::sum);
        return t;
    }

    /** The recipes worth listing here: the ones that fit this grid first, then the workbench ones. */
    java.util.List<MarshintineRecipeGuide.Recipe> guideList() {
        java.util.List<MarshintineRecipeGuide.Recipe> all = MarshintineRecipeGuide.latest(), out = new java.util.ArrayList<>();
        boolean table = screen == Screen.CRAFTING_TABLE;
        for (MarshintineRecipeGuide.Recipe r : all) if (table || r.small()) out.add(r);
        if (!table) for (MarshintineRecipeGuide.Recipe r : all) if (!r.small()) out.add(r);
        return out;
    }

    void drawRecipeGuide(int bx, int by) {
        java.util.Map<Integer, Integer> have = guideTotals();
        MarshintineRecipeGuide.refresh(have, BetaMenuSystem::probeRecipe);
        java.util.List<MarshintineRecipeGuide.Recipe> list = guideList();
        boolean table = screen == Screen.CRAFTING_TABLE;
        int fits = 0; for (MarshintineRecipeGuide.Recipe r : list) if (table || r.small()) fits++;
        String head = MarshintineRecipeGuide.busy() && list.isEmpty() ? "LOOKING..." : list.isEmpty() ? "NOTHING YET - GATHER LOGS" : "YOU CAN MAKE " + fits + (fits == 1 ? " THING" : " THINGS");
        drawText(bx + 10, by + 32, head, 1.1f, 0.72f, 0.65f, 0.77f);
        guideScroll = Math.max(0, Math.min(guideScroll, Math.max(0, list.size() - GUIDE_ROWS)));
        guideHover = null;
        for (int row = 0; row < GUIDE_ROWS && guideScroll + row < list.size(); row++) {
            MarshintineRecipeGuide.Recipe r = list.get(guideScroll + row);
            int y = by + GUIDE_TOP + row * GUIDE_ROW_H;
            boolean ok = table || r.small(), hov = hit(mouseX, mouseY, bx + 4, y, 190, GUIDE_ROW_H - 2);
            if (hov) { guideHover = r; glDisable(GL_TEXTURE_2D); glColor3f(0.24f, 0.18f, 0.28f); fillRect(bx + 4, y, 190, GUIDE_ROW_H - 2); }
            drawInvSlot(bx + 8, y, 22, r.out(), r.outCount());
            String name = MarshintineItemRegistry.displayName(r.out());
            if (name.length() > 17) name = name.substring(0, 16) + ".";
            if (ok) drawText(bx + 36, y + 8, name, 1.1f, 0.62f, 0.95f, 0.66f);
            else drawText(bx + 36, y + 8, name, 1.1f, 0.55f, 0.52f, 0.58f);
            int n = MarshintineRecipeGuide.sets(r, have, 64);
            String cnt = ok ? "X" + n : "BENCH";
            drawText(bx + 192 - cnt.length() * 7, y + 8, cnt, 1.1f, ok ? 0.99f : 0.55f, ok ? 0.85f : 0.52f, ok ? 0.45f : 0.58f);
            if (hov) hoverTip = ok ? "CLICK: FILL THE GRID - SHIFT: FILL AS MANY AS YOU CAN" : "NEEDS A WORKBENCH (3X3)";
        }
        if (list.size() > GUIDE_ROWS) {   // a thin scroll bar
            glDisable(GL_TEXTURE_2D); glColor3f(0.30f, 0.24f, 0.34f); fillRect(bx + 193, by + GUIDE_TOP, 3, GUIDE_ROWS * GUIDE_ROW_H);
            int barH = Math.max(12, GUIDE_ROWS * GUIDE_ROW_H * GUIDE_ROWS / list.size()), barY = (GUIDE_ROWS * GUIDE_ROW_H - barH) * guideScroll / Math.max(1, list.size() - GUIDE_ROWS);
            glColor3f(0.96f, 0.45f, 0.71f); fillRect(bx + 193, by + GUIDE_TOP + barY, 3, barH);
        }
        MarshintineRecipeGuide.Recipe pv = guideHover != null ? guideHover : list.isEmpty() ? null : list.get(Math.min(guideScroll, list.size() - 1));
        if (pv != null) {   // the layout, so the recipe can be learnt as well as filled
            drawText(bx + 10, by + GUIDE_PREVIEW_Y, "LAYOUT", 1.0f, 0.72f, 0.65f, 0.77f);
            for (int c = 0; c < 9; c++) drawInvSlot(bx + 70 + (c % 3) * 22, by + GUIDE_PREVIEW_Y - 4 + (c / 3) * 22, 20, pv.grid()[c], pv.grid()[c] == 0 ? 0 : 1);
            drawText(bx + 142, by + GUIDE_PREVIEW_Y + 18, "->", 1.2f, 0.96f, 0.45f, 0.71f);
            drawInvSlot(bx + 160, by + GUIDE_PREVIEW_Y + 12, 26, pv.out(), pv.outCount());
        }
    }

    /** Click on a guide row: hand the grid back, then lay one craft (shift: as many as you can) into it. */
    boolean clickRecipeGuide(double mx, double my, int bx, int by) {
        java.util.List<MarshintineRecipeGuide.Recipe> list = guideList();
        for (int row = 0; row < GUIDE_ROWS && guideScroll + row < list.size(); row++) {
            int y = by + GUIDE_TOP + row * GUIDE_ROW_H;
            if (!hit(mx, my, bx + 4, y, 190, GUIDE_ROW_H - 2)) continue;
            MarshintineRecipeGuide.Recipe r = list.get(guideScroll + row);
            boolean table = screen == Screen.CRAFTING_TABLE;
            if (!table && !r.small()) { SoundEngine.playUiClick(); return true; }
            int[] g = table ? tableGrid : craftGrid, c = table ? tableCounts : craftCounts, t = table ? tableGridTags : craftGridTags;
            giveBack(g, c, t);
            int sets = shiftDown ? MarshintineRecipeGuide.sets(r, MarshintineRecipeGuide.totals(invIds, invCounts), 64) : 1;
            if (MarshintineRecipeGuide.fill(r, sets, table ? 3 : 2, g, c, t, invIds, invCounts, invTags)) SoundEngine.playPop(); else SoundEngine.playUiClick();
            return true;
        }
        return false;
    }

    /** Tags of the 2x2 and 3x3 crafting grids, so tagged items (firework stars) keep theirs while crafting (v0.1.7). */
    public final int[] craftGridTags = new int[4], tableGridTags = new int[9];
    /** v0.1.92: tags for the altar and tinker slots (so a tool laid there keeps its wear and enchantments), the armour, and the anvil. */
    public final int[] enchantTags = new int[3], tinkerTags = new int[3], armorTags = new int[4];
    public final int[] anvilIds = new int[2], anvilCounts = new int[2], anvilTags = new int[2];
    /** v0.1.112 Baubles: the eight accessory slots (amulet, ring, ring, belt, charm, charm, back, head), the heart canisters used, and a pack's slots past the backpack's 18. */
    public final int[] baubleIds = new int[MarshintineBaubles.SLOTS], baubleTags = new int[MarshintineBaubles.SLOTS];
    public int heartCanisters = 0, eonCanisters = 0;
    public final int[] packIds = new int[MarshintineBaubles.PACK_EXTRA], packCounts = new int[MarshintineBaubles.PACK_EXTRA], packTags = new int[MarshintineBaubles.PACK_EXTRA];
    /** How many backpack slots are open: 18 with the old backpack carried, or a worn pack's own size. */
    public int backpackCapacity() { return MarshintineBaubles.capacity(hasBackpack(), baubleIds[6]); }
    static final int BAUBLE_DX = 384, BAUBLE_W = 92, BAUBLE_H = 222;
    static int baubleX(int i) { return BAUBLE_DX + 8 + (i % 2) * 40; }
    static int baubleY(int i) { return 26 + (i / 2) * 40; }
    public final java.util.Random bindRng = new java.util.Random();

    private static int[] matchBetaRecipe(int[] g) {
        int minR = 3, maxR = -1, minC = 3, maxC = -1, count = 0;
        for (int r = 0; r != 3; r++) for (int c = 0; c != 3; c++) if (g[r * 3 + c] != 0) { minR = Math.min(minR, r); maxR = Math.max(maxR, r); minC = Math.min(minC, c); maxC = Math.max(maxC, c); count++; }
        if (count == 0) return new int[]{0, 0};
        int h = maxR - minR + 1, w = maxC - minC + 1;
        int[] p = new int[h * w];
        for (int r = 0; r != h; r++) for (int c = 0; c != w; c++) p[r * w + c] = g[(minR + r) * 3 + (minC + c)];
        { int[] wood = MarshintineWoods.recipe(p, h, w); if (wood != null) return wood; MarshintineWoods.asTimber(p); }   /* v0.1.178 the woods' logs make their planks; otherwise they work as timber */
        if (h == 1 && w == 1 && p[0] == 4) return new int[]{10, 4};
        if (h == 2 && w == 1) { if (p[0] == 10 && p[1] == 10) return new int[]{12, 4}; if ((p[0] == 7 || p[0] == 27) && p[1] == 12) return new int[]{13, 4}; }
        if (h == 2 && w == 2 && p[0] == 10 && p[1] == 10 && p[2] == 10 && p[3] == 10) return new int[]{11, 1};
        if (h == 2 && w == 2 && p[0] == 12 && p[1] == 12 && p[2] == 12 && p[3] == 12) return new int[]{30, 1};
        if (h == 3 && w == 1 && p[0] == 3 && p[1] == 3 && p[2] == 12) return new int[]{20, 1};
        if (h == 3 && w == 1 && p[0] == 3 && p[1] == 12 && p[2] == 12) return new int[]{19, 1};
        if (h == 3 && w == 3) {
            if (p[0]==0 && p[1]==12 && p[2]==30 && p[3]==12 && p[4]==0 && p[5]==30 && p[6]==0 && p[7]==12 && p[8]==30) return new int[]{74, 1};
            if (p[0]==0 && p[1]==7 && p[2]==0 && p[3]==0 && p[4]==12 && p[5]==0 && p[6]==0 && p[7]==30 && p[8]==0) return new int[]{75, 8};
            if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==10 && p[4]==10 && p[5]==10 && p[6]==0 && p[7]==12 && p[8]==0) return new int[]{73, 3};
            if (p[0]==0 && p[1]==12 && p[2]==0 && p[3]==12 && p[4]==7 && p[5]==12 && p[6]==4 && p[7]==4 && p[8]==4) return new int[]{72, 1};
            if (p[0]==12 && p[1]==0 && p[2]==12 && p[3]==12 && p[4]==12 && p[5]==12 && p[6]==12 && p[7]==0 && p[8]==12) return new int[]{70, 3};
            if (p[0]==10 && p[1]==0 && p[2]==0 && p[3]==10 && p[4]==10 && p[5]==0 && p[6]==10 && p[7]==10 && p[8]==10) return new int[]{53, 4};
            if (p[0]==0 && p[1]==7 && p[2]==0 && p[3]==3 && p[4]==3 && p[5]==3 && p[6]==25 && p[7]==25 && p[8]==25) return new int[]{38, 1}; if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==12 && p[4]==12 && p[5]==12 && p[6]==10 && p[7]==10 && p[8]==10) return new int[]{40, 1}; if (p[0]==30 && p[1]==10 && p[2]==30 && p[3]==30 && p[4]==14 && p[5]==30 && p[6]==30 && p[7]==30 && p[8]==30) return new int[]{41, 1}; if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==10 && p[4]==7 && p[5]==10 && p[6]==10 && p[7]==10 && p[8]==10) return new int[]{60, 1}; if (p[0]==25 && p[1]==25 && p[2]==25 && p[3]==25 && p[4]==13 && p[5]==25 && p[6]==25 && p[7]==25 && p[8]==25) return new int[]{82, 1}; if (p[0]==3 && p[1]==0 && p[2]==3 && p[3]==0 && p[4]==3 && p[5]==0 && p[6]==3 && p[7]==0 && p[8]==3) return new int[]{44, 4};
            if (p[0]==0 && p[1]==7 && p[2]==0 && p[3]==3 && p[4]==3 && p[5]==3 && p[6]==25 && p[7]==25 && p[8]==25) return new int[]{38, 1}; if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==12 && p[4]==12 && p[5]==12 && p[6]==10 && p[7]==10 && p[8]==10) return new int[]{40, 1}; if (p[0]==30 && p[1]==10 && p[2]==30 && p[3]==30 && p[4]==14 && p[5]==30 && p[6]==30 && p[7]==30 && p[8]==30) return new int[]{41, 1}; if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==10 && p[4]==7 && p[5]==10 && p[6]==10 && p[7]==10 && p[8]==10) return new int[]{60, 1}; if (p[0]==25 && p[1]==25 && p[2]==25 && p[3]==25 && p[4]==13 && p[5]==25 && p[6]==25 && p[7]==25 && p[8]==25) return new int[]{82, 1}; if (p[0]==3 && p[1]==0 && p[2]==3 && p[3]==0 && p[4]==3 && p[5]==0 && p[6]==3 && p[7]==0 && p[8]==3) return new int[]{44, 4};
            if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==10 && p[4]==0 && p[5]==10 && p[6]==10 && p[7]==10 && p[8]==10) return new int[]{14, 1};
            if (p[0]==3 && p[1]==3 && p[2]==3 && p[3]==3 && p[4]==0 && p[5]==3 && p[6]==3 && p[7]==3 && p[8]==3) return new int[]{8, 1};
            if (p[0]==10 && p[1]==10 && p[2]==10 && p[3]==0 && p[4]==12 && p[5]==0 && p[6]==0 && p[7]==12 && p[8]==0) return new int[]{15, 1};
            if (p[0]==3 && p[1]==3 && p[2]==3 && p[3]==0 && p[4]==12 && p[5]==0 && p[6]==0 && p[7]==12 && p[8]==0) return new int[]{16, 1};
            if (p[0]==7 && p[1]==7 && p[2]==7 && p[3]==0 && p[4]==12 && p[5]==0 && p[6]==0 && p[7]==12 && p[8]==0) return new int[]{17, 1};
            if (p[0]==12 && p[1]==0 && p[2]==12 && p[3]==12 && p[4]==12 && p[5]==12 && p[6]==12 && p[7]==0 && p[8]==12) return new int[]{21, 2};
        }
        if (h == 3 && w == 2 && p[0]==3 && p[1]==3 && p[2]==3 && p[3]==12 && p[4]==0 && p[5]==12) return new int[]{18, 1};
        if (h == 2 && w == 1 && p[0] == 155 && p[1] == 150) return new int[]{187, 1};   // highland porridge: wheat over a bowl (v0.1.5)
        if (h == 2 && w == 3 && p[0] == 10 && p[1] == 0 && p[2] == 10 && p[3] == 10 && p[4] == 10 && p[5] == 10) return new int[]{202, 1}; // wooden currach
        if (h == 3 && w == 1 && p[0] == 99 && p[1] == 99 && p[2] == 99) return new int[]{203, 1}; // reed snorkel
        if (h == 2 && w == 2 && p[0] == 143 && p[1] == 143 && p[2] == 143 && p[3] == 143) return new int[]{205, 1}; // parchment map (v0.1.5)
        if (h == 2 && w == 2 && p[0] == 57 && p[1] == 57 && p[2] == 57 && p[3] == 57) return new int[]{229, 1};   // sandstone (v0.1.6)
        // Armour (v0.1.6): the classic helmet / chestplate / leggings / boots patterns, one set per material
        int[] armour = armourRecipe(p, h, w);
        if (armour != null) return armour;
        // v0.1.7 rails, carts, machines, sensors, charges and dyes
        int[] v17 = machineRecipe(p, h, w);
        if (v17 != null) return v17;
        int[] v113 = MarshintineDecor.recipe(p, h, w);   // v0.1.13 architecture, display and storage
        if (v113 != null) return v113;
        int[] v114 = MarshintineStates114.recipe(p, h, w);   // v0.1.14 basalt bricks, birch, crystals, flowers, Dwarven tools
        if (v114 != null) return v114;
        int[] v118 = MarshintineVerticality.recipe(p, h, w);   // v0.1.18 rope, grappling hook, waystone lift, depth-slice map
        if (v118 != null) return v118;
        int[] v119 = MarshintineStratosphere.recipe(p, h, w);   // v0.1.19 glider, wind skiff, lightning rod, citadel brick
        if (v119 != null) return v119;
        int[] v121 = MarshintineTools121.recipe(p, h, w);   // v0.1.21 corundum upgrades and broadswords
        if (v121 != null) return v121;
        int[] v122 = MarshintineOldKeeps.recipe(p, h, w);   // v0.1.22 void eye, wayfinder, keep brick, hollow blade
        if (v122 != null) return v122;
        int[] v123 = MarshintineHollowBiomes.recipe(p, h, w);   // v0.1.23 mould, gloomcap lantern, stem planks
        if (v123 != null) return v123;
        int[] v124 = MarshintineHollowRuins.recipe(p, h, w);   // v0.1.24 voidsilver tools and armour, hollow brick, bone block
        if (v124 != null) return v124;
        int[] v171 = MarshintinePumpkins.recipe(p, h, w);   // v0.1.71 jack o'lanterns, seeds, pie
        if (v171 != null) return v171;
        int[] v171f = MarshintineFarm.recipe(p, h, w);   // v0.1.71 bone meal, compost, clapshot
        if (v171f != null) return v171f;
        int[] v198 = MarshintineEonTemples.recipe(p, h, w);   /* v0.1.98 marble, pillars, mosaic, astral gold blocks */
        if (v198 != null) return v198;
        int[] v1109 = MarshintineSkyFarm.recipe(p, h, w);   /* v0.1.109 the Sky Gardens */
        if (v1109 != null) return v1109;
        int[] v1108 = MarshintineSkyForge.recipe(p, h, w);   /* v0.1.108 the Sky Forge */
        if (v1108 != null) return v1108;
        int[] v1102 = MarshintineAerclouds.recipe(p, h, w);   /* v0.1.102 Springcloud and Driftcloud */
        if (v1102 != null) return v1102;
        int[] v197 = MarshintineAstral.recipe(p, h, w);   /* v0.1.97 astral alloy, chunk loader */
        if (v197 != null) return v197;
        int[] v194 = MarshintineSky.recipe(p, h, w);   // v0.1.94 skyroot planks
        if (v194 != null) return v194;
        int[] v192 = MarshintineAnvil.recipe(p, h, w);   // v0.1.92 repair shards and the anvil
        if (v192 != null) return v192;
        int[] v189 = MarshintineHeartsteel.recipe(p, h, w);   // v0.1.89 heartsteel and the Twinheart
        if (v189 != null) return v189;
        int[] v186 = MarshintineLanternMoths.recipe(p, h, w);   // v0.1.86 the Moth Jar
        if (v186 != null) return v186;
        int[] v183 = MarshintineGloomrays.recipe(p, h, w);   // v0.1.83 the Abyss Lantern
        if (v183 != null) return v183;
        int[] v180 = MarshintineRiftcraft.recipe(p, h, w);   // v0.1.80 the Rift Anchor
        if (v180 != null) return v180;
        int[] v176 = MarshintineEmberForge.recipe(p, h, w);   // v0.1.76 the garnet tools and ember brick
        if (v176 != null) return v176;
        int[] v175 = MarshintineShrines.recipe(p, h, w);   // v0.1.75 changing coins
        if (v175 != null) return v175;
        int[] v162 = MarshintineNeroStone.recipe(p, h, w);   // v0.1.62 NeroStone
        if (v162 != null) return v162;
        int[] v125 = MarshintineVoidNet.recipe(p, h, w);   // v0.1.25 the Void Storage Network
        if (v125 != null) return v125;
        int[] v129 = MarshintineHollowDepths.recipe(p, h, w);   // v0.1.29 bleached stem planks, voidglass lamp, root ladders
        if (v129 != null) return v129;
        int[] v136 = MarshintineHollowCathedral.recipe(p, h, w);   // v0.1.36 cathedral stone, tracery, slates, stained windows, floor
        if (v136 != null) return v136;
        // Broadswords (v0.1.6): two of the material over material-stick-material
        if (h == 3 && w == 3 && p[0] == 0 && p[2] == 0 && p[3] == 0 && p[5] == 0 && p[7] == 12 && p[1] == p[4] && p[4] == p[6] && p[6] == p[8]) {
            int sw = switch (p[1]) { case 10 -> 266; case 3 -> 267; case 85 -> 268; case 48 -> 269; default -> 0; };
            if (sw != 0) return new int[]{sw, 1};
        }
        if (h == 3 && w == 3 && p[2] == 85 && p[4] == 12 && p[6] == 12 && p[0] == 0 && p[1] == 0 && p[3] == 0 && p[5] == 0 && p[7] == 0 && p[8] == 0) return new int[]{270, 1}; // sea harpoon
        if (h == 3 && w == 3 && p[0] == 10 && p[1] == 85 && p[2] == 10 && p[3] == 10 && p[4] == 10 && p[5] == 10 && p[6] == 0 && p[7] == 10 && p[8] == 0) return new int[]{271, 1}; // wooden shield
        if (h == 3 && w == 3 && p[0] == 85 && p[1] == 10 && p[2] == 85 && p[3] == 85 && p[4] == 85 && p[5] == 85 && p[6] == 0 && p[7] == 85 && p[8] == 0) return new int[]{272, 1}; // iron shield
        // Hostile-creature drops (v0.1.6)
        if (h == 3 && w == 3) { boolean all = true; for (int v : p) all &= v == 276; if (all) return new int[]{85, 1}; }            // 9 iron scraps -> cobalt ingot
        if (h == 1 && w == 1 && p[0] == 278) return new int[]{140, 2};                                                         // spider silk -> 2 string
        if (h == 2 && w == 2 && p[0] == 279 && p[1] == 279 && p[2] == 279 && p[3] == 279) return new int[]{94, 1};              // moss clumps -> lush cave moss
        if (h == 2 && w == 1 && p[0] == 258 && p[1] == 82) return new int[]{281, 1};                                           // miner's lantern helm
        // Marshdust parts (v0.1.6)
        if (h == 2 && w == 1 && p[0] == 237 && p[1] == 12) return new int[]{238, 1};                       // marshdust torch
        if (h == 2 && w == 3 && p[0] == 238 && p[1] == 237 && p[2] == 238 && p[3] == 3 && p[4] == 3 && p[5] == 3) return new int[]{239, 1}; // repeater
        if (h == 1 && w == 1 && p[0] == 3) return new int[]{240, 1};                                        // slate button
        if (h == 1 && w == 1 && p[0] == 10) return new int[]{256, 1};                                       // wooden button
        if (h == 1 && w == 2 && p[0] == 3 && p[1] == 3) return new int[]{241, 1};                           // slate pressure plate
        if (h == 1 && w == 2 && p[0] == 10 && p[1] == 10) return new int[]{257, 1};                         // wooden pressure plate
        if (h == 3 && w == 2 && p[0] == 3 && p[1] == 3 && p[2] == 3 && p[3] == 3 && p[4] == 3 && p[5] == 3) return new int[]{242, 1}; // heavy slate door
        if (h == 3 && w == 3 && p[0] == 0 && p[1] == 237 && p[2] == 0 && p[3] == 237 && p[4] == 82 && p[5] == 237 && p[6] == 0 && p[7] == 237 && p[8] == 0) return new int[]{244, 1}; // marsh lamp
        if (h == 1 && w == 1 && p[0] == 100) return new int[]{216, 2};   // heather dye (v0.1.5)
        if (h == 1 && w == 1 && p[0] == 102) return new int[]{217, 2};   // berry dye
        if (h == 1 && w == 1 && (p[0] == 196 || p[0] == 164)) return new int[]{218, 2};   // sulfur dye (sulfur crystal or yellow coral)
        if (h == 1 && w == 2 && ((p[0] == 144 && p[1] == 142) || (p[0] == 142 && p[1] == 144))) return new int[]{206, 1}; // book & quill
        if (h == 3 && w == 3 && p[0] == 153 && p[1] == 153 && p[2] == 153 && (p[3] == 145 || p[3] == 102) && p[4] == 154 && (p[5] == 145 || p[5] == 102)
                && p[6] == 155 && p[7] == 155 && p[8] == 155) return new int[]{146, 1}; // cake: milk / sugar or berries, egg / wheat
        if (h == 1 && w == 3 && p[0] == 155 && p[1] == 155 && p[2] == 155) return new int[]{147, 1}; // barley bread
        if (h == 2 && w == 3 && p[0] == 10 && p[1] == 0 && p[2] == 10 && p[3] == 0 && p[4] == 10 && p[5] == 0) return new int[]{150, 4}; // bowls
        if (h == 1 && w == 3 && p[0] == 10 && p[1] == 10 && p[2] == 10) return new int[]{65, 6};   // timber slabs
        if (h == 1 && w == 3 && p[0] == 171 && p[1] == 171 && p[2] == 171) return new int[]{179, 6}; // cobblestone slabs
        if (h == 2 && w == 3 && count == 6 && p[0]==12 && p[1]==12 && p[2]==12 && p[3]==12 && p[4]==12 && p[5]==12) return new int[]{22, 2};
        if (h == 2 && w == 3 && p[0]==30 && p[1]==30 && p[2]==30 && p[3]==10 && p[4]==10 && p[5]==10) return new int[]{29, 1};
        int[] shapes = MarshintineToolShapes.recipe(p, h, w);   // v0.1.76 fix: every material's axe, hoe, shovel and sword in the grid
        if (shapes != null) return shapes;
        int[] v1116 = MarshintineSeas.recipe(p, h, w);   /* v0.1.116 the Cobalt and Sky Rods */
        if (v1116 != null) return v1116;
        int[] v1170 = MarshintineFlatBlocks.recipe(p, h, w);   /* v0.1.170 drystane, setts and ashlar */
        if (v1170 != null) return v1170;
        int[] v1166 = MarshintineChests.recipe(p, h, w);   /* v0.1.166 chest bands */
        if (v1166 != null) return v1166;
        int[] v1161 = MarshintineInk.recipe(p, h, w);   /* v0.1.161 coloured torches and glow ink */
        if (v1161 != null) return v1161;
        int[] v1160 = MarshintineMasonryArt.recipe(p, h, w);   /* v0.1.160 chisels, the pouch, templates and the benches */
        if (v1160 != null) return v1160;
        int[] v1154 = MarshintineTrims.recipe(p, h, w);   /* v0.1.154 the smithing table */
        if (v1154 != null) return v1154;
        int[] v1153 = MarshintineBanners.recipe(p, h, w);   /* v0.1.153 the banner and the loom */
        if (v1153 != null) return v1153;
        int[] v1151 = MarshintineLamps.recipe(p, h, w);   /* v0.1.151 candles (and their dyes), sea lamps, Marshstone lamps */
        if (v1151 != null) return v1151;
        int[] v1150 = MarshintineBees.recipe(p, h, w);   /* v0.1.150 hives, bottles, honey and wax blocks, the bee jar, the extractor */
        if (v1150 != null) return v1150;
        int[] v1146 = MarshintineWaystations.recipe(p, h, w);   /* v0.1.146 the waystation */
        if (v1146 != null) return v1146;
        int[] v1143 = MarshintineWriting.recipe(p, h, w);   /* v0.1.143 scrolls and the Writer's Table */
        if (v1143 != null) return v1143;
        int[] v1142 = MarshintineLibrary.recipe(p, h, w);   /* v0.1.142 the chiseled bookshelf and the lectern */
        if (v1142 != null) return v1142;
        int[] v1136 = MarshintineUndercity.recipe(p, h, w);   /* v0.1.136 the Void Star */
        if (v1136 != null) return v1136;
        int[] v1131 = MarshintineClarsach.recipe(p, h, w);   /* v0.1.131 the clarsach */
        if (v1131 != null) return v1131;
        int[] v1112 = MarshintineBaubles.recipe(p, h, w);   /* v0.1.112 baubles, packs and heart canisters */
        if (v1112 != null) return v1112;
        int[] dyes = MarshintineDyes.recipe(p, h, w);   /* v0.1.151 a source on its own makes two of its dye (after every older recipe) */
        if (dyes != null) return dyes;
        int[] padded = paddedModuleRecipe(p, h, w);   // v0.1.76 fix: axes and hoes of the later materials in the grid
        if (padded != null) return padded;
        return new int[]{0, 0};
    }

    /**
     * v0.1.76 fix: a pattern two columns wide (an axe or a hoe) reaches the modules trimmed to 3 x 2, but they check
     * their tool shapes as 3 x 3 grids, so a Voidsilver (or Garnet) axe or hoe crafted from the recipe book but never in
     * the grid. Tries the pattern in both placements of a 3 x 3 grid.
     */
    private static int[] paddedModuleRecipe(int[] p, int h, int w) {
        if (h != 3 || w != 2) return null;
        for (int off = 0; off <= 1; off++) {
            int[] g = new int[9];
            for (int r = 0; r < 3; r++) for (int c = 0; c < 2; c++) g[r * 3 + c + off] = p[r * 2 + c];
            for (java.util.function.Function<int[], int[]> f : PADDED) { int[] o = f.apply(g); if (o != null && o[0] != 0) return o; }
        }
        return null;
    }

    private static final java.util.List<java.util.function.Function<int[], int[]>> PADDED = java.util.List.of(
            g -> MarshintineHollowRuins.recipe(g, 3, 3), g -> MarshintineEmberForge.recipe(g, 3, 3), g -> MarshintineStates114.recipe(g, 3, 3),
            g -> MarshintineOldKeeps.recipe(g, 3, 3), g -> MarshintineTools121.recipe(g, 3, 3));

    public void loadRealms() {
        realms.clear();
        try { if (Files.exists(saveIndexPath)) for (String l : Files.readAllLines(saveIndexPath, StandardCharsets.UTF_8)) { String[] p = l.split("\\|", -1); if (p.length == 4) realms.add(new RealmEntry(p[0], p[1], Long.parseLong(p[2]), "1".equals(p[3]))); } } catch (Exception ignored) {}
        if (realms.isEmpty()) { realms.add(new RealmEntry("Marshintine Valley", "Wolferus God Of Time", RbiContentLoader.resolveSeed("Wolferus God Of Time"), true)); saveRealms(); }
        sortRealms();
    }
    public void saveRealms() {
        try { Files.createDirectories(saveIndexPath.getParent()); List<String> lines = new ArrayList<>(); for (RealmEntry r : realms) lines.add(r.name.replace("|","") + "|" + r.seedText.replace("|","") + "|" + r.numericSeed + "|" + (r.favorite ? "1" : "0")); Files.write(saveIndexPath, lines, StandardCharsets.UTF_8); } catch (Exception ignored) {}
    }
    public void sortRealms() { realms.sort((a, b) -> Boolean.compare(b.favorite, a.favorite)); }
    public void handleCharInput(int cp) { if (screen == Screen.ANVIL_UI && anvilNaming && anvilName != null) { if (cp >= 32 && cp < 127 && anvilName.length() < MarshintineItemNames.MAX_RAW && MarshintineInk.visible(anvilName + (char) cp) <= MarshintineItemNames.MAX_VISIBLE) anvilName += (char) cp; return; }   /* v0.1.162 */
        if (screen == Screen.VOID_TERMINAL) { MarshintineVoidNet.typeChar(cp); return; } if (screen == Screen.CATALOG) { catalog.typeChar(cp); return; } if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && jei.searchFocused && cp >= 32 && cp < 127 && jei.searchQuery.length() < 18) { jei.searchQuery += (char) cp; return; } if (screen == Screen.MULTIPLAYER && directIpInput.length() < 64 && cp > 32 && cp < 127) directIpInput += (char) cp; else if (screen == Screen.CREATE_REALM && textChar(cp)) {   /* v0.1.31: printable text only (names are written into level and realm files) */ if (activeInputField == 0 && newRealmName.length() != 28) newRealmName += (char) cp; else if (activeInputField == 1 && newRealmSeed.length() != 36) newRealmSeed += (char) cp; } }
    /** v0.1.31: a character a name or seed field may take: printable, in the basic plane, no '|' (the realm list's separator). */
    static boolean textChar(int cp) {
        if (cp < 32 || cp > 0xFFFF || cp == '|' || cp == 127 || Character.isISOControl(cp)) return false;
        int t = Character.getType(cp);
        return t != Character.LINE_SEPARATOR && t != Character.PARAGRAPH_SEPARATOR && t != Character.SURROGATE && t != Character.FORMAT && t != Character.PRIVATE_USE && t != Character.UNASSIGNED;
    }
    public void handleBackspace() { if (screen == Screen.ANVIL_UI && anvilNaming && anvilName != null) { if (!anvilName.isEmpty()) anvilName = anvilName.substring(0, anvilName.length() - 1); return; }   /* v0.1.162 */
        if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && jei.searchFocused && !jei.searchQuery.isEmpty()) { jei.searchQuery = jei.searchQuery.substring(0, jei.searchQuery.length() - 1); return; } if (screen == Screen.MULTIPLAYER && !directIpInput.isEmpty()) directIpInput = directIpInput.substring(0, directIpInput.length() - 1); else if (screen == Screen.CREATE_REALM) { if (activeInputField == 0 && !newRealmName.isEmpty()) newRealmName = newRealmName.substring(0, newRealmName.length() - 1); else if (activeInputField == 1 && !newRealmSeed.isEmpty()) newRealmSeed = newRealmSeed.substring(0, newRealmSeed.length() - 1); } }
    /** The title and pause menus' IRC CHAT button (the game points it at the social screen's chat tab). */
    public Runnable openChat;
    /** v0.1.17: the title panorama is drawn behind this frame, so the title only darkens it a little. */
    public boolean panoramaBehind;
    /** v0.1.17: title splash lines (one is picked each time the game starts). */
    static final String[] SPLASHES = {"NOW WITH BAGPIPES!", "MIND THE MIDGES!", "HAAR TODAY, GONE TOMORROW!", "100% HEATHER!", "BRING A FLASK!",
            "THE LOCH HAS A SECRET!", "COOS INCLUDED!", "SIX THOUSAND PARTICLES!", "STONE CIRCLES ARE OLDER THAN YOU!", "TATTIES AND NEEPS!",
            "SAY IT WITH A RUNE!", "NAE BOTHER!", "ALSO TRY BAA!", "INFINITE IDS!", "WRAP UP WARM!", "THE GLEN REMEMBERS!"};
    static final String SPLASH = SPLASHES[(int) Math.floorMod(System.nanoTime() ^ 0x5DEECE66DL, (long) SPLASHES.length)];
    static String splash() { return SPLASH; }
    public interface RealmLauncher { void launchRealm(RealmEntry realm); void joinMultiplayer(String ip, String realmName, long seed); void openToLan(); void quitGame(); }

    public boolean handleClick(double mx, double my, int w, int h, boolean rightClick, RealmLauncher cb) {
        pressIds = null; splitSeed = null;   /* v0.1.153 mouse tweaks: a new press starts a new gesture */
        if (screen == Screen.IN_GAME) return false;
        int cx = w / 2;
        if (screen == Screen.TITLE) {
            if (hit(mx, my, cx - 160, h / 2 - 20, 156, 36)) { screen = Screen.SELECT_REALM; return true; }
            if (hit(mx, my, cx + 4, h / 2 - 20, 156, 36)) { screen = Screen.MULTIPLAYER; MarshintineMultiplayer.open(); return true; }   // v0.1.20
            if (hit(mx, my, cx - 160, h / 2 + 28, 156, 36)) { screen = Screen.SKIN_WARDROBE; return true; }
            if (hit(mx, my, cx + 4, h / 2 + 28, 156, 36)) { screen = Screen.MODS; MarshintineModManager.selected = -1; MarshintineModManager.status = ""; return true; }
            if (hit(mx, my, cx - 160, h / 2 + 76, 320, 36)) { MarshintineSettingsScreen.openMain(); return true; }
            if (hit(mx, my, cx - 160, h / 2 + 124, 320, 36)) { cb.quitGame(); return true; }
            if (hit(mx, my, cx - 160, h / 2 + 172, 320, 36)) { if (openChat != null) openChat.run(); return true; }
        } else if (screen == Screen.MULTIPLAYER) {   // v0.1.20
            return MarshintineMultiplayer.click(this, mx, my, w, h);
        } else if (screen == Screen.MODS) {
            return MarshintineModManager.click(this, mx, my, w, h);
        } else if (screen == Screen.SKIN_WARDROBE) {
            int gridX = cx - 40, gridY = 86, cell = 5;
            if (hit(mx, my, gridX, gridY, 64 * cell, 64 * cell) && skinImg != null) { int px = (int) ((mx - gridX) / cell), py = (int) ((my - gridY) / cell); if (px >= 0 && px != 64 && py >= 0 && py != 64) { skinImg.setRGB(px, py, activeColor); saveSkinSheet(); } return true; }
            int[] pal = { 0xFFF472B6, 0xFFB91C1C, 0xFFE2E8F0, 0xFF334155, 0xFF1E1B2E, 0x00000000 };
            for (int i = 0; i != pal.length; i++) if (hit(mx, my, cx - 40 + i * 44, 420, 36, 28)) { activeColor = pal[i]; return true; }
            if (hit(mx, my, cx - 260, 336, 86, 30)) { cycleSkin(-1); return true; }
            if (hit(mx, my, cx - 166, 336, 86, 30)) { cycleSkin(1); return true; }
            if (hit(mx, my, cx - 260, 372, 180, 30)) { slimArms = !slimArms; return true; }
            if (hit(mx, my, cx - 260, 408, 180, 30)) { importSkinPng(); return true; }
            if (hit(mx, my, cx - 260, 444, 180, 30)) { saveSkinCopy(); return true; }
            if (hit(mx, my, cx - 160, h - 54, 320, 34)) { saveSkinSheet(); screen = Screen.TITLE; return true; }
        } else if (screen == Screen.SELECT_REALM) {
            int listTop = 90, rowH = 44;
            for (int i = 0; i != Math.min(6, realms.size()); i++) {
                int ry = listTop + i * (rowH + 6);
                if (hit(mx, my, cx + 175, ry + 6, 32, 32)) { realms.get(i).favorite = !realms.get(i).favorite; sortRealms(); saveRealms(); return true; }
                if (hit(mx, my, cx - 210, ry, 420, rowH)) { selectedRealmIdx = i; return true; }
            }
            int by = h - 96;
            if (hit(mx, my, cx - 210, by, 204, 34) && !realms.isEmpty()) { cb.launchRealm(realms.get(selectedRealmIdx)); return true; }
            if (hit(mx, my, cx + 6, by, 204, 34)) { newRealmName = "New Realm"; newRealmSeed = ""; activeInputField = 0; MarshintineGameApp.newRealmCreative = false; MarshintineGameApp.newRealmSingleLife = false; MarshintineGameRules.pending = new MarshintineGameRules(); if (MarshintineWorldStart.newRealmBonusChest) MarshintineGameRules.pending.set("bonusBox", "true"); screen = Screen.CREATE_REALM; return true; }
            if (hit(mx, my, cx - 210, by + 42, 132, 34) && realms.size() != 1 && !realms.get(selectedRealmIdx).favorite) { realms.remove(selectedRealmIdx); selectedRealmIdx = Math.max(0, selectedRealmIdx - 1); saveRealms(); return true; }
            if (hit(mx, my, cx - 66, by + 42, 276, 34)) { screen = Screen.TITLE; return true; }
        } else if (screen == Screen.CREATE_REALM) {
            if (hit(mx, my, cx - 180, 145, 360, 34)) { activeInputField = 0; return true; }
            if (hit(mx, my, cx - 180, 225, 360, 34)) { activeInputField = 1; return true; }
            if (hit(mx, my, cx - 180, 300, 360, 34)) { if (MarshintineGameApp.newRealmSingleLife) { MarshintineGameApp.newRealmSingleLife = false; MarshintineGameApp.newRealmCreative = false; } else if (MarshintineGameApp.newRealmCreative) { MarshintineGameApp.newRealmCreative = false; MarshintineGameApp.newRealmSingleLife = true; } else MarshintineGameApp.newRealmCreative = true; return true; }   /* v0.1.169 Survival, Creative, Single Life */
            if (hit(mx, my, cx - 180, 342, 360, 34)) { MarshintineGameApp.newRealmPreset = (MarshintineGameApp.newRealmPreset + 1) % MarshintinePresets.IDS.length; return true; }   // v0.1.20
            if (hit(mx, my, cx - 180, 384, 176, 34)) { MarshintineWorldStart.newRealmStructures = !MarshintineWorldStart.newRealmStructures; return true; }   // v0.1.69
            if (hit(mx, my, cx + 4, 384, 176, 34)) { MarshintineWorldStart.nextStart(MarshintineGameRules.pending); return true; }   /* v0.1.168: kit, bonus box, both or nothing */
            if (hit(mx, my, cx - 180, 426, 176, 34)) { openGameRules(true); return true; }   /* v0.1.168 */
            if (hit(mx, my, cx + 4, 426, 176, 34)) { java.nio.file.Path pd = MarshintineWorldStart.pendingPacks(); MarshintineDataPacks.writeReadme(pd); MarshintineWorldStart.openFolder(pd); packCountAt = 0; return true; }
            if (hit(mx, my, cx - 180, h - 110, 360, 36) && MarshintineGameApp.newRealmSingleLife) MarshintineSingleLife.applyToNew(MarshintineGameRules.pending);   /* v0.1.169 */
            if (hit(mx, my, cx - 180, h - 110, 360, 36)) { String name = newRealmName.isBlank() ? "Unnamed Realm" : newRealmName.trim(); RealmEntry created = new RealmEntry(name, newRealmSeed.trim(), RbiContentLoader.resolveSeed(newRealmSeed), false); realms.add(0, created); sortRealms(); selectedRealmIdx = realms.indexOf(created); saveRealms(); cb.launchRealm(created); return true; }
            if (hit(mx, my, cx - 180, h - 64, 360, 36)) { screen = Screen.SELECT_REALM; return true; }
        } else if (screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE || screen == Screen.CHEST_UI || screen == Screen.KILN_UI) {
            int px0 = cx - 190, py0 = h / 2 - 145;
            if ((screen == Screen.INVENTORY || screen == Screen.CHEST_UI) && cursorId == 0) {   // v0.1.13 Sort and Quick-Stack
                int top = panelTop(py0);
                if (chestPaged() && hit(mx, my, px0 + 168, top + 7, 28, 20)) { chestPage = Math.max(0, chestPage - 1); SoundEngine.playUiClick(); return true; }
                if (chestPaged() && hit(mx, my, px0 + 200, top + 7, 28, 20)) { chestPage = Math.min((chestView.size() + 1) / 2 - 1, chestPage + 1); SoundEngine.playUiClick(); return true; }
                if (hit(mx, my, px0 + 236, top + 7, 66, 20)) {
                    if (screen == Screen.CHEST_UI) { for (String sk : chestPartnerKey == null ? new String[]{activeChestKey} : new String[]{activeChestKey, chestPartnerKey}) { int[] cIds = chestIds.computeIfAbsent(sk, k -> new int[27]), cCnts = chestCounts.computeIfAbsent(sk, k -> new int[27]);
                        MarshintineStorage.sort(cIds, cCnts, chestTags.computeIfAbsent(sk, k -> new int[27]), 0, 27); if (containerChanged != null) containerChanged.accept(sk); } }
                    else MarshintineStorage.sort(invIds, invCounts, invTags, 9, 36);
                    SoundEngine.playPop(); return true;
                }
                if (hit(mx, my, px0 + 306, top + 7, 66, 20)) {
                    List<String> keys = new ArrayList<>(nearbyContainers != null ? nearbyContainers.get() : List.of());
                    if (screen == Screen.CHEST_UI && !keys.contains(activeChestKey)) keys.add(0, activeChestKey);
                    List<int[][]> cs = new ArrayList<>();
                    for (String k : keys) cs.add(new int[][]{chestIds.computeIfAbsent(k, q -> new int[27]), chestCounts.computeIfAbsent(k, q -> new int[27])});
                    int moved = MarshintineStorage.quickStack(invIds, invCounts, invTags, 9, 36, cs);
                    if (moved > 0 && containerChanged != null) for (String k : keys) containerChanged.accept(k);
                    SoundEngine.playPop(); return true;
                }
            }
            if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && GameOptions.recipeBook && px0 - 208 >= 6 && clickRecipeGuide(mx, my, px0 - 208, py0)) return true;   /* v0.1.95 the recipe guide fills the grid */
            if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && hit(mx, my, px0 + BOOK_BTN_X, py0 + BOOK_BTN_Y, 26, 20)) { GameOptions.recipeBook = !GameOptions.recipeBook; GameOptions.save(); SoundEngine.playUiClick(); return true; }   // v0.1.93 the recipe book button
            if (screen == Screen.INVENTORY) for (int a = 0; a < 4; a++) if (hit(mx, my, px0 + armourSlotX(a), py0 + armourSlotY(a), 36, 36)) {   // v0.1.6 armour slots (v0.1.93: 2x2)
                if ((cursorId == 0 || MarshintineCombatGear.slotOf(cursorId) == a) && !MarshintineCurses.canRemove(armorIds, armorTags, a)) { boundTold = MarshintineCurses.BINDING; SoundEngine.playUiClick(); }   /* v0.1.152 the Curse of Binding holds it on */
                else if (cursorId == 0 || MarshintineCombatGear.slotOf(cursorId) == a) { if (cursorId != 0) MarshintineCurses.equipped(a); int o = armorIds[a], ot = armorTags[a]; armorIds[a] = cursorId; armorTags[a] = cursorId == 0 ? 0 : cursorTag; cursorId = o; cursorCount = o == 0 ? 0 : 1; cursorTag = o == 0 ? 0 : ot; SoundEngine.playPop(); }   // v0.1.92: armour keeps its enchantments
                return true;
            }
            if (screen == Screen.INVENTORY) for (int i = 0; i < MarshintineBaubles.SLOTS; i++) if (hit(mx, my, px0 + baubleX(i), py0 + baubleY(i), 36, 36)) { clickBauble(i); return true; }   // v0.1.112
            if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && jei.handleClick(mx, my, w, h, rightClick, this)) return true; if (screen == Screen.INVENTORY) {
            { int cap = backpackCapacity();   // v0.1.112: the old backpack's 18, or a worn pack's 18, 27 or 36
                for (int i = 0; i < cap; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 332 + (i / 9) * 40, 36, 36)) {
                    int[] ids = i < 18 ? backpackIds : packIds, cnts = i < 18 ? backpackCounts : packCounts; int k = i < 18 ? i : i - 18;
                    if (shiftDown) quickMove(ids, cnts, k, invIds, invCounts, 0, 36);
                    else swapSlot(ids, cnts, rightClick, k);
                    return true;
                }
            }
                for (int r = 0; r != 2; r++) for (int c = 0; c != 2; c++) if (hit(mx, my, px0 + INV_CRAFT_X + c * 40, py0 + INV_CRAFT_Y + r * 40, 36, 36)) { swapSlot(craftGrid, craftCounts, rightClick, r * 2 + c); return true; }
                if (hit(mx, my, px0 + INV_OUT_X, py0 + INV_TOP_Y, 36, 36)) { takeOutput(getCraftResult(), craftGrid, craftCounts, 4); return true; }
            } else if (screen == Screen.CRAFTING_TABLE) {
                for (int r = 0; r != 3; r++) for (int c = 0; c != 3; c++) if (hit(mx, my, px0 + 135 + c * 40, py0 + 22 + r * 40, 36, 36)) { swapSlot(tableGrid, tableCounts, rightClick, r * 3 + c); return true; }
                if (hit(mx, my, px0 + 296, py0 + 60, 40, 40)) { takeOutput(getTableResult(), tableGrid, tableCounts, 9); return true; }
            } else if (screen == Screen.CHEST_UI) {
                if (chestPartnerKey != null) {   /* v0.1.165 a double chest: its other half's rows sit in a panel above */
                    int[] pIds = chestIds.computeIfAbsent(chestPartnerKey, k -> new int[27]), pCnts = chestCounts.computeIfAbsent(chestPartnerKey, k -> new int[27]);
                    for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, partnerRowY(py0, i / 9), 36, 36)) { swapSlot(pIds, pCnts, rightClick, i); return true; }
                }
                int[] cIds = chestIds.computeIfAbsent(activeChestKey, k -> new int[27]); int[] cCnts = chestCounts.computeIfAbsent(activeChestKey, k -> new int[27]);
                for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 22 + (i / 9) * 40, 36, 36)) { swapSlot(cIds, cCnts, rightClick, i); return true; }
            } else {
                if (shiftDown) {   // v0.1.13: shift-click takes a kiln slot (or its output) straight back to the inventory
                    int[][] kz = {{KILN_AX, KILN_AY, 36, MarshintineKiln.IN_A}, {KILN_BX, KILN_AY, 36, MarshintineKiln.IN_B}, {KILN_FX, KILN_FY, 36, MarshintineKiln.FUEL}, {KILN_OX, KILN_OY, 40, 2}};
                    for (int[] q : kz) if (hit(mx, my, px0 + q[0], py0 + q[1], q[2], q[2]) && kilnCounts[q[3]] != 0) { quickMove(kilnSlots, kilnCounts, q[3], invIds, invCounts, 0, 36); SoundEngine.playPop(); return true; }
                }
                if (hit(mx, my, px0 + KILN_AX, py0 + KILN_AY, 36, 36)) { swapSlot(kilnSlots, kilnCounts, rightClick, MarshintineKiln.IN_A); return true; }
                if (hit(mx, my, px0 + KILN_BX, py0 + KILN_AY, 36, 36)) { swapSlot(kilnSlots, kilnCounts, rightClick, MarshintineKiln.IN_B); return true; }
                if (hit(mx, my, px0 + KILN_FX, py0 + KILN_FY, 36, 36)) { swapSlot(kilnSlots, kilnCounts, rightClick, MarshintineKiln.FUEL); return true; }
                if (hit(mx, my, px0 + KILN_OX, py0 + KILN_OY, 40, 40) && kilnCounts[2] != 0 && (cursorId == 0 || (cursorId == kilnSlots[2] && cursorCount + kilnCounts[2] <= cap(kilnSlots[2])))) { cursorId = kilnSlots[2]; cursorCount += kilnCounts[2]; kilnSlots[2] = 0; kilnCounts[2] = 0; return true; }
            }
for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, 36)) { swapSlot(invIds, invCounts, rightClick, 9 + i); return true; }
for (int i = 0; i != 9; i++) if (hit(mx, my, px0 + 14 + i * 40, py0 + 276, 36, 36)) { if (ToolAttributeSystem.slotEnchantName.containsKey(500) && cursorId == enchantSlots[0]) { ToolAttributeSystem.slotEnchantName.put(i, ToolAttributeSystem.slotEnchantName.remove(500)); ToolAttributeSystem.slotEnchantLevel.put(i, ToolAttributeSystem.slotEnchantLevel.remove(500)); } swapSlot(invIds, invCounts, rightClick, i); return true; }
} else if (screen == Screen.WAYSTONE_UI) {
    return clickWaystones(mx, my, w, h);   /* v0.1.146 */
} else if (screen == Screen.LOOM_UI) {
    return MarshintineLoom.click(this, mx, my, w, h, rightClick);   /* v0.1.153 */
} else if (screen == Screen.SMITH_UI) {
    return MarshintineSmithing.click(this, mx, my, w, h, rightClick);   /* v0.1.154 */
} else if (screen == Screen.MASON_UI) {
    return MarshintineMasonryBench.click(this, mx, my, w, h, rightClick);   /* v0.1.160 */
} else if (screen == Screen.ANVIL_UI) {
    return clickAnvil(mx, my, w, h, rightClick);   // v0.1.92
} else if (screen == Screen.ENCHANT_UI) {
    return clickRuneAltar(mx, my, w, h, rightClick);
} else if (screen == Screen.SIGN_UI) {
    if (signs != null) signs.click(mx, my, w, h);
    return true;
} else if (screen == Screen.CORE_UI) {   /* v0.1.197 */
    if (coreEditor != null && "run".equals(coreEditor.click(mx, my, w, h))) coreRunRequested = true;
    return true;
} else if (screen == Screen.CATALOG) {
    catalog.click(this, mx, my, w, h, shiftDown, hotbarSelected);
    return true;
} else if (screen == Screen.VOID_TERMINAL) {   // v0.1.25
    MarshintineVoidNet.click(this, mx, my, w, h, rightClick);
    return true;
} else if (screen == Screen.BOOK_UI) {
    boolean hasMap = false; for (int i = 0; i < 36; i++) if (invIds[i] == 205 && invCounts[i] > 0) hasMap = true;
    int act = book.click(mx, my, w, h, hasMap, playerName);
    if (act != 0) bookAction.accept(act);
    return true;
} else if (screen == Screen.GAME_RULES) {   /* v0.1.168 */
    MarshintineGameRules r = editedRules();
    java.util.List<String> names = MarshintineGameRules.SINGLE_PLAYER;
    int pages = (names.size() + RULES_PER_PAGE - 1) / RULES_PER_PAGE;
    if (pages > 1 && hit(mx, my, cx - 214, h - 64, 44, 36)) { rulesPage = Math.max(0, rulesPage - 1); return true; }
    if (pages > 1 && hit(mx, my, cx + 170, h - 64, 44, 36)) { rulesPage = Math.min(pages - 1, rulesPage + 1); return true; }
    boolean locked = !rulesForNew && MarshintineSingleLife.on();   /* v0.1.169: no changing the rules of one life */
    for (int i = rulesPage * RULES_PER_PAGE; i < Math.min(names.size(), (rulesPage + 1) * RULES_PER_PAGE) && !locked; i++) {
        int k = i - rulesPage * RULES_PER_PAGE;
        int bx = k % 2 == 0 ? cx - 306 : cx + 6, by = 108 + (k / 2) * 38;
        if (hit(mx, my, bx, by, 300, 32)) {
            r.step(names.get(i)); SoundEngine.playUiClick();
            if (!rulesForNew) { r.applyToGame(); if (MarshintineGameRules.currentDir != null) try { r.save(MarshintineGameRules.currentDir); } catch (java.io.IOException ignored) { } }
            return true;
        }
    }
    if (hit(mx, my, cx - 160, h - 64, 320, 36)) { screen = rulesForNew ? Screen.CREATE_REALM : Screen.PAUSED; return true; }
} else if (screen == Screen.PAUSED) {
// v0.1.17 bug sweep: the pause menu's buttons are handled by MarshintineInputHandler against the drawn rectangles; the
// old rectangles here no longer matched (a click between OPTIONS and OPEN TO LAN quit to the title without the full save).
if (hit(mx, my, cx - 160, h / 2 + 20, 320, 34) && cb != null) { cb.openToLan(); return true; }
}
return true;
}
    private void takeOutput(int[] res, int[] grid, int[] counts, int sz) {
        boolean tagRes = res.length > 2;   // v0.1.7 fireworks carry a tag and never merge with the cursor
        if (res[0] != 0 && (cursorId == 0 || (!tagRes && cursorId == res[0] && cursorCount + res[1] <= cap(res[0])))) {
            cursorId = res[0]; cursorCount += res[1];
            if (tagRes) cursorTag = res[2];
            if (tagRes && MarshintineCurses.isLeather(res[0]) && MarshintineCurses.dyed(res[2])) MarshintineScripting.fire("leather_dyed", Map.of("colour", MarshintineLamps.hex(MarshintineCurses.colourOf(res[2]))));   /* v0.1.152 */
            int[] gt = tagsOf(grid); if (gt != null) for (int i = 0; i != sz; i++) if (counts[i] == 1) gt[i] = 0;
            int buckets = 0; for (int i = 0; i != sz; i++) if (grid[i] == 153 && counts[i] != 0) buckets++;
            if (res[0] == 146 && buckets > 0) giveOrDrop(76, buckets);   // the cake gives its milk buckets back empty (v0.1.5)
            for (int i = 0; i != sz; i++) if (counts[i] != 0) { counts[i]--; if (counts[i] == 0) grid[i] = 0; }
        }
    }
    private void quickMove(int[] srcIds, int[] srcCounts, int idx, int[] dstIds, int[] dstCounts, int dstStart, int dstEnd) {
        int id = srcIds[idx]; int cnt = srcCounts[idx];
        if (id == 0 || cnt == 0) return;
        if (keepsTag(id)) {
            int[] st = tagsOf(srcIds), dt = tagsOf(dstIds);
            for (int i = dstStart; i != dstEnd; i++) if (dstIds[i] == 0) { dstIds[i] = id; dstCounts[i] = cnt; setTag(dt, i, tagAt(st, idx)); srcIds[idx] = 0; srcCounts[idx] = 0; setTag(st, idx, 0); return; }
            return;
        }
        for (int i = dstStart; i != dstEnd; i++) {
            if (dstIds[i] == id && dstCounts[i] < cap(id)) {
                int add = Math.min(cap(id) - dstCounts[i], cnt);
                dstCounts[i] += add; cnt -= add;
                if (cnt == 0) { srcIds[idx] = 0; srcCounts[idx] = 0; return; }
            }
        }
        for (int i = dstStart; i != dstEnd; i++) {
            if (dstIds[i] == 0) { dstIds[i] = id; dstCounts[i] = cnt; srcIds[idx] = 0; srcCounts[idx] = 0; return; }
        }
        srcCounts[idx] = cnt;
    }

    public boolean handleScroll(double mx, double my, int w, int h, double yoff) {
        if (screen == Screen.CATALOG) { catalog.scroll(yoff); return true; }
        if (screen == Screen.VOID_TERMINAL) { MarshintineVoidNet.scrollBy(yoff); return true; }   // v0.1.25
        if (screen == Screen.LOOM_UI) { if (MarshintineLoom.scrollBy(this, mx, my, w, h, yoff)) return true; }   /* v0.1.153 */
        if (screen != Screen.INVENTORY && screen != Screen.CRAFTING_TABLE && screen != Screen.CHEST_UI && screen != Screen.KILN_UI && screen != Screen.LOOM_UI) return false; if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && mx > w - 216) { jei.scroll.addScroll((float) (-yoff * 38.0)); return true; }
        if ((screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) && GameOptions.recipeBook) { int gx = w / 2 - 190 - 208, gy = h / 2 - 145; if (gx >= 6 && hit(mx, my, gx, gy, 198, 326)) { guideScroll += yoff > 0 ? -1 : yoff < 0 ? 1 : 0; if (guideScroll < 0) guideScroll = 0; return true; } }   /* v0.1.95 */
        int steps = MarshintineControls.listSteps(yoff); if (steps == 0) return true;   // a touchpad's small steps add up to one item
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, 36)) { scrollSlots(invIds, invCounts, 9 + i, steps); return true; }
        for (int i = 0; i != 9; i++) if (hit(mx, my, px0 + 14 + i * 40, py0 + 276, 36, 36)) { scrollSlots(invIds, invCounts, i, steps); return true; }
        if (screen == Screen.CHEST_UI) {
            int[] cIds = chestIds.computeIfAbsent(activeChestKey, k -> new int[27]); int[] cCnts = chestCounts.computeIfAbsent(activeChestKey, k -> new int[27]);
            for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 22 + (i / 9) * 40, 36, 36)) { scrollSlots(cIds, cCnts, i, steps); return true; }
        }
        return true;
    }

    public void resetDrag() { lastDragSlot = -1; if (split != null || pressIds != null) { split = null; splitSeed = null; pressIds = null; } }

    public void handleDrag(double mx, double my, int w, int h, boolean rightButton) {
        if (screen == Screen.LOOM_UI) { MarshintineLoom.drag(this, mx, my, w, h, rightButton); return; }   /* v0.1.153 painting a pattern */
        if (screen != Screen.INVENTORY && screen != Screen.CRAFTING_TABLE && screen != Screen.CHEST_UI) return;
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        if (screen == Screen.INVENTORY) {
            
            for (int r = 0; r != 2; r++) for (int c = 0; c != 2; c++) if (hit(mx, my, px0 + INV_CRAFT_X + c * 40, py0 + INV_CRAFT_Y + r * 40, 36, 36)) { dragSlot(craftGrid, craftCounts, 100 + r * 2 + c, r * 2 + c, rightButton); return; }
        } else if (screen == Screen.CRAFTING_TABLE) {
            for (int r = 0; r != 3; r++) for (int c = 0; c != 3; c++) if (hit(mx, my, px0 + 135 + c * 40, py0 + 22 + r * 40, 36, 36)) { dragSlot(tableGrid, tableCounts, 200 + r * 3 + c, r * 3 + c, rightButton); return; }
        } else {
            int[] cIds = chestIds.computeIfAbsent(activeChestKey, k -> new int[27]); int[] cCnts = chestCounts.computeIfAbsent(activeChestKey, k -> new int[27]);
            for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 22 + (i / 9) * 40, 36, 36)) { dragSlot(cIds, cCnts, 300 + i, i, rightButton); return; }
        }
        for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, 36)) { dragSlot(invIds, invCounts, 9 + i, 9 + i, rightButton); return; }
        for (int i = 0; i != 9; i++) if (hit(mx, my, px0 + 14 + i * 40, py0 + 276, 36, 36)) { dragSlot(invIds, invCounts, i, i, rightButton); return; }
    }

    // ---- v0.1.153 Mouse Tweaks: our own take on the mod's dragging and wheel tricks -----------------------------------
    int[] pressIds; int pressIdx = -1;               // the slot the button went down on (the click has already dealt with it)
    int[] splitSeed; int[] splitSeedIds, splitSeedCounts;   // a whole stack just set down by a left click: {slot, id, count}
    /** A live even split: the slots dragged over, what each held before, and the pool being spread. */
    static final class Split { final java.util.List<int[]> ids = new java.util.ArrayList<>(), counts = new java.util.ArrayList<>(); final java.util.List<Integer> idx = new java.util.ArrayList<>(), before = new java.util.ArrayList<>(); int id, pool; }
    Split split;

    /** True if slot idx of ids is in the live split (so the slot can be drawn marked). */
    public boolean inSplit(int[] ids, int idx) { if (split == null) return false; for (int k = 0; k < split.idx.size(); k++) if (split.ids.get(k) == ids && split.idx.get(k) == idx) return true; return false; }

    /** Spreads the pool evenly over the split's slots, as far as each has room; what is left stays on the cursor. */
    void spreadSplit() {
        Split s = split; int n = s.idx.size(), cap = cap(s.id);
        for (int k = 0; k < n; k++) { int[] I = s.ids.get(k), C = s.counts.get(k); int i = s.idx.get(k); C[i] = s.before.get(k); I[i] = C[i] == 0 ? 0 : s.id; }
        int left = s.pool, each = s.pool / n;
        for (int k = 0; k < n; k++) { int[] I = s.ids.get(k), C = s.counts.get(k); int i = s.idx.get(k); int put = Math.min(each, cap - C[i]); if (put > 0) { I[i] = s.id; C[i] += put; left -= put; } }
        cursorId = left > 0 ? s.id : 0; cursorCount = left; cursorTag = 0;
    }
    boolean takesSplit(int[] ids, int[] counts, int idx, int id) { return ids[idx] == 0 || (ids[idx] == id && counts[idx] < cap(id)); }

    private void dragSlot(int[] ids, int[] counts, int uid, int idx, boolean rightButton) {
        if (uid == lastDragSlot) return;
        boolean first = lastDragSlot == -1;
        lastDragSlot = uid;
        if (first && ids == pressIds && idx == pressIdx) return;   // the press already acted on this slot (no second item on a right-drag)
        if (!GameOptions.mouseTweaks) {   // the old behaviour only
            if (rightButton && cursorId != 0 && cursorCount != 0 && !tagged(cursorId) && (ids[idx] == 0 || (ids[idx] == cursorId && counts[idx] < cap(cursorId)))) { ids[idx] = cursorId; counts[idx]++; cursorCount--; if (cursorCount == 0) cursorId = 0; }
            else if (!rightButton && shiftDown && ids[idx] != 0) swapSlot(ids, counts, false, idx);
            return;
        }
        if (rightButton) {   // right-drag: one item into every slot passed over
            if (cursorId != 0 && cursorCount != 0 && !tagged(cursorId) && (ids[idx] == 0 || (ids[idx] == cursorId && counts[idx] < cap(cursorId)))) { ids[idx] = cursorId; counts[idx]++; cursorCount--; if (cursorCount == 0) cursorId = 0; SoundEngine.playUiClick(); }
            return;
        }
        if (shiftDown) { if (ids[idx] != 0) swapSlot(ids, counts, false, idx); return; }   // shift-drag: each stack passed over moves across
        if (split == null && splitSeed != null && cursorId == 0) {   // the stack just set down starts an even split as soon as the drag leaves it
            int si = splitSeed[0], sid = splitSeed[1], sc = splitSeed[2];
            if (splitSeedIds[si] == sid && splitSeedCounts[si] == sc && takesSplit(ids, counts, idx, sid)) {
                split = new Split(); split.id = sid; split.pool = sc;
                split.ids.add(splitSeedIds); split.counts.add(splitSeedCounts); split.idx.add(si); split.before.add(0);
                splitSeedCounts[si] = 0; splitSeedIds[si] = 0; splitSeed = null;
            } else if (splitSeedIds[si] != sid || splitSeedCounts[si] != sc) splitSeed = null;   // the stack was moved: no split (passing a different item keeps it waiting)
        }
        if (split != null) {
            if (inSplit(ids, idx) || !takesSplit(ids, counts, idx, split.id) || split.idx.size() >= split.pool) return;
            split.ids.add(ids); split.counts.add(counts); split.idx.add(idx); split.before.add(ids[idx] == 0 ? 0 : counts[idx]);
            spreadSplit(); SoundEngine.playUiClick();
            return;
        }
        if (cursorId != 0 && !keepsTag(cursorId) && ids[idx] == cursorId && cursorCount < cap(cursorId)) {   // holding a stack: drag over its like to gather them up
            int take = Math.min(cap(cursorId) - cursorCount, counts[idx]); cursorCount += take; counts[idx] -= take; if (counts[idx] == 0) ids[idx] = 0;
            SoundEngine.playPop();
        }
    }
    private void scrollSlots(int[] ids, int[] counts, int idx, int steps) {
        if (GameOptions.wheelTweak && cursorId == 0 && wheelTransfer(ids, counts, idx, steps)) return;   /* v0.1.153 mouse tweaks: the wheel moves items between sections */
        for (int k = Math.min(64, Math.abs(steps)); k > 0; k--) scrollSlot(ids, counts, idx, steps > 0);
    }

    /** The other side of a slot for the wheel: chest and inventory swap; in the inventory, the hotbar and the main rows. {ids, counts, from, to} */
    Object[] otherSide(int[] ids, int idx) {
        if (screen == Screen.CHEST_UI) {
            int[] cIds = chestIds.computeIfAbsent(activeChestKey, k -> new int[27]), cCnts = chestCounts.computeIfAbsent(activeChestKey, k -> new int[27]);
            return ids == invIds ? new Object[]{cIds, cCnts, 0, 27} : new Object[]{invIds, invCounts, 0, 36};
        }
        if (ids != invIds) return null;
        return idx < 9 ? new Object[]{invIds, invCounts, 9, 36} : new Object[]{invIds, invCounts, 0, 9};
    }

    /** Wheel down over a slot sends one item across (onto a like stack first, then a free slot); wheel up pulls one of the same item back into it. */
    boolean wheelTransfer(int[] ids, int[] counts, int idx, int steps) {
        Object[] o = otherSide(ids, idx); if (o == null) return false;
        int[] oi = (int[]) o[0], oc = (int[]) o[1]; int from = (Integer) o[2], to = (Integer) o[3];
        boolean moved = false;
        for (int k = Math.min(64, Math.abs(steps)); k > 0; k--) {
            if (steps < 0) {   // push one away
                int id = ids[idx]; if (id == 0 || counts[idx] <= 0 || keepsTag(id)) break;
                int dst = -1;
                for (int i = from; i < to && dst < 0; i++) if (oi[i] == id && oc[i] < cap(id)) dst = i;
                for (int i = from; i < to && dst < 0; i++) if (oi[i] == 0) dst = i;
                if (dst < 0) break;
                oi[dst] = id; oc[dst]++; counts[idx]--; if (counts[idx] == 0) ids[idx] = 0; moved = true;
            } else {           // pull one in
                int id = ids[idx]; if (id == 0 || keepsTag(id) || counts[idx] >= cap(id)) break;
                int src = -1;
                for (int i = to - 1; i >= from && src < 0; i--) if (oi[i] == id && oc[i] > 0) src = i;
                if (src < 0) break;
                oc[src]--; if (oc[src] == 0) oi[src] = 0; counts[idx]++; moved = true;
            }
        }
        if (moved) SoundEngine.playUiClick();
        return moved || steps < 0;   // wheel up with nothing like it on the other side: the old pick-up onto the cursor (the touchpad fix)
    }
    private void scrollSlot(int[] ids, int[] counts, int idx, boolean pullOne) {
        if (tagged(cursorId) || tagged(ids[idx])) return;
        if (pullOne && ids[idx] != 0 && counts[idx] != 0 && (cursorId == 0 || (cursorId == ids[idx] && cursorCount < cap(cursorId)))) {
            cursorId = ids[idx]; cursorCount++; counts[idx]--; if (counts[idx] == 0) ids[idx] = 0;
        } else if (!pullOne && cursorId != 0 && cursorCount != 0 && (ids[idx] == 0 || (ids[idx] == cursorId && counts[idx] < cap(cursorId)))) {
            ids[idx] = cursorId; counts[idx]++; cursorCount--; if (cursorCount == 0) cursorId = 0;
        }
    }
    private void gatherMatching(int[] ids, int[] counts, int targetId) {
        int cap = cap(targetId);
        if (targetId == 0 || cursorCount >= cap || tagged(targetId)) return;
        for (int i = 0; i != ids.length; i++) {
            if (ids[i] == targetId && counts[i] != 0) {
                int take = Math.min(cap - cursorCount, counts[i]);
                cursorCount += take; counts[i] -= take;
                if (counts[i] == 0) ids[i] = 0;
                if (cursorCount >= cap) return;
            }
        }
    }
    public static boolean hasItemGlint(int id, int slotIdx) {
        return ToolAttributeSystem.slotEnchantName.containsKey(slotIdx)
            || id == 87 || id == 89 || id == 90 || id == 91 || id == 92 || id == 93;
    }
    public void craftAllGrid(int[] ids, int[] counts) {
        int safety = 0;
        while (safety++ < 64) {
            int[] craftGridIds = new int[9]; int[] craftGridCounts = new int[9]; int[] res = new int[]{0, 0};
            if (res == null || res[0] == 0) break;
            if (!addItem(res[0], res[1])) break;
            for (int i = 0; i < ids.length; i++) if (counts[i] > 0) { counts[i]--; if (counts[i] == 0) ids[i] = 0; }
        }
    }
    public boolean handleCraftingTweaksKey(int key, int selectedHotbarSlot) {
        if (screen == Screen.INVENTORY) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_R) { CraftingTweaksEngine.rotateGrid(craftGrid, craftCounts, 2); SoundEngine.playPop(); return true; }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_B) { CraftingTweaksEngine.balanceGrid(tableGrid, tableCounts); SoundEngine.playPop(); return true; }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_C) { returnAllGridItems(); SoundEngine.playPop(); return true; }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_K && CraftingTweaksEngine.compressHeldStack(this, selectedHotbarSlot)) { SoundEngine.playPop(); return true; }
        } else if (screen == Screen.CRAFTING_TABLE) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_R) { CraftingTweaksEngine.rotateGrid(tableGrid, tableCounts, 3); SoundEngine.playPop(); return true; }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_B) { CraftingTweaksEngine.balanceGrid(tableGrid, tableCounts); SoundEngine.playPop(); return true; }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_C) { returnAllGridItems(); SoundEngine.playPop(); return true; }
        }
        return false;
    }
    public void returnAllGridItems() {
        // Hand back whatever is still sitting in the 2x2 inventory grid and the 3x3 table grid.
        giveBack(craftGrid, craftCounts, craftGridTags); giveBack(tableGrid, tableCounts, tableGridTags);
        giveBack(enchantSlots, enchantCounts, enchantTags); giveBack(tinkerSlots, tinkerCounts, tinkerTags); giveBack(anvilIds, anvilCounts, anvilTags);   // v0.1.92: with their tags
        anvilNaming = false; anvilName = null; anvilSeenId = -1;   /* v0.1.162 */
        giveBack(loomIds, loomCounts, loomTags);   /* v0.1.153 */
        giveBack(smithIds, smithCounts, smithTags);   /* v0.1.154 */
        giveBack(benchIds, benchCounts, benchTags);   /* v0.1.160 */
        if (cursorId != 0 && cursorCount > 0) giveOrDrop(cursorId, cursorCount, cursorTag);
        cursorId = 0; cursorCount = 0; cursorTag = 0;
    }
    private void giveBack(int[] ids, int[] counts, int[] tags) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] != 0 && counts[i] > 0) giveOrDrop(ids[i], counts[i], tagAt(tags, i));   // tags too: fireworks keep their colours
            ids[i] = 0; counts[i] = 0; if (tags != null) tags[i] = 0;
        }
    }
    /** Clean slate for a world without a player.dat: empty inventory, backpack, grids, cursor and chests, then the starter kit. */
    public void resetForNewRealm() {
        clearAllItems();
        MarshintineWorldStart.giveKit(invIds, invCounts);   // v0.1.69: a wooden pickaxe and a wooden axe (it was two pickaxes)
    }
    /** Empties every item container (used when a world is unloaded so nothing leaks into the next world). */
    public void clearAllItems() { java.util.Arrays.fill(armorIds, 0);
        java.util.Arrays.fill(invIds, 0); java.util.Arrays.fill(invCounts, 0);
        java.util.Arrays.fill(backpackIds, 0); java.util.Arrays.fill(backpackCounts, 0);
        java.util.Arrays.fill(invTags, 0); java.util.Arrays.fill(backpackTags, 0); chestTags.clear(); cursorTag = 0;
        java.util.Arrays.fill(craftGrid, 0); java.util.Arrays.fill(craftCounts, 0);
        java.util.Arrays.fill(tableGrid, 0); java.util.Arrays.fill(tableCounts, 0);
        java.util.Arrays.fill(kilnSlots, 0); java.util.Arrays.fill(kilnCounts, 0);
        java.util.Arrays.fill(enchantSlots, 0); java.util.Arrays.fill(enchantCounts, 0);
        java.util.Arrays.fill(tinkerSlots, 0); java.util.Arrays.fill(tinkerCounts, 0);
        java.util.Arrays.fill(enchantTags, 0); java.util.Arrays.fill(tinkerTags, 0); java.util.Arrays.fill(armorTags, 0);   // v0.1.92
        java.util.Arrays.fill(anvilIds, 0); java.util.Arrays.fill(anvilCounts, 0); java.util.Arrays.fill(anvilTags, 0);
        java.util.Arrays.fill(baubleIds, 0); java.util.Arrays.fill(baubleTags, 0); heartCanisters = 0; eonCanisters = 0;   // v0.1.112
        java.util.Arrays.fill(packIds, 0); java.util.Arrays.fill(packCounts, 0); java.util.Arrays.fill(packTags, 0);
        chestIds.clear(); chestCounts.clear();
        cursorId = 0; cursorCount = 0;
    }
    public boolean hasBackpack() {
        for (int i = 0; i != 36; i++) if (invIds[i] == 41 && invCounts[i] != 0) return true;
        return false;
    }
    public boolean tryShiftMoveInv(int idx) {
        if (!shiftDown || invIds[idx] == 0 || invCounts[idx] <= 0) return false;
        int id = invIds[idx]; int cnt = invCounts[idx];
        if (screen == Screen.INVENTORY && MarshintineBaubles.isBauble(id) && invCounts[idx] == 1) {   // v0.1.112: shift-click puts a bauble on
            for (int b = 0; b < MarshintineBaubles.SLOTS; b++) if (baubleIds[b] == 0 && MarshintineBaubles.fits(b, id) && (b != 6 || MarshintineBaubles.mayChangeBack(hasBackpack(), 0, id, backpackCounts, packCounts))) {
                baubleIds[b] = id; baubleTags[b] = invTags[idx]; invIds[idx] = 0; invCounts[idx] = 0; invTags[idx] = 0; SoundEngine.playPop(); return true; }
        }
        int start = (idx < 9) ? 9 : 0, end = (idx < 9) ? 36 : 9;
        if (keepsTag(id)) {
            for (int s2 = start; s2 < end; s2++) if (invIds[s2] == 0) { invIds[s2] = id; invCounts[s2] = cnt; invTags[s2] = invTags[idx]; invIds[idx] = 0; invCounts[idx] = 0; invTags[idx] = 0; return true; }
            return true;
        }
        for (int s = start; s < end; s++) {
            if (invIds[s] == id && invCounts[s] < cap(id)) {
                int add = Math.min(cap(id) - invCounts[s], cnt);
                invCounts[s] += add; cnt -= add;
                if (cnt == 0) { invIds[idx] = 0; invCounts[idx] = 0; return true; }
            }
        }
        for (int s = start; s < end; s++) {
            if (invIds[s] == 0) {
                invIds[s] = id; invCounts[s] = cnt;
                invIds[idx] = 0; invCounts[idx] = 0; return true;
            }
        }
        invCounts[idx] = cnt;
        return true;
    }
    private void swapSlot(int[] ids, int[] counts, boolean rightClick, int idx) { pressIds = ids; pressIdx = idx; if (ids == invIds && tryShiftMoveInv(idx)) return;
        if (shiftDown && ids == invIds) {
            if (screen == Screen.CHEST_UI) { int[] cIds = chestIds.computeIfAbsent(activeChestKey, k -> new int[27]); int[] cCnts = chestCounts.computeIfAbsent(activeChestKey, k -> new int[27]); quickMove(invIds, invCounts, idx, cIds, cCnts, 0, 27);
                if (chestPartnerKey != null && invCounts[idx] > 0) quickMove(invIds, invCounts, idx, chestIds.computeIfAbsent(chestPartnerKey, k -> new int[27]), chestCounts.computeIfAbsent(chestPartnerKey, k -> new int[27]), 0, 27);   /* v0.1.165 a double chest's other half takes the rest */
                return; }
            if (screen == Screen.KILN_UI) {   // fuel to the fuel slot, anything else to the first free input
                int sid = invIds[idx];
                if (MarshintineKiln.fuelSeconds(sid) > 0f && (kilnSlots[1] == 0 || kilnSlots[1] == sid) && (kilnSlots[0] != sid && kilnSlots[3] != sid)) quickMove(invIds, invCounts, idx, kilnSlots, kilnCounts, 1, 2);
                else if (kilnSlots[0] == 0 || kilnSlots[0] == sid) quickMove(invIds, invCounts, idx, kilnSlots, kilnCounts, 0, 1);
                else quickMove(invIds, invCounts, idx, kilnSlots, kilnCounts, 3, 4);
                return;
            }
            if (idx < 9) quickMove(invIds, invCounts, idx, invIds, invCounts, 9, 36); else quickMove(invIds, invCounts, idx, invIds, invCounts, 0, 9);
            return;
        }
        if (shiftDown && screen == Screen.CHEST_UI) { quickMove(ids, counts, idx, invIds, invCounts, 0, 36); return; }
        if (!rightClick && cursorId != 0 && ids[idx] == 0 && !tagged(cursorId)) {
            long now = System.currentTimeMillis();
            if (now - lastClickMs < 320L && lastClickId == cursorId) { gatherMatching(invIds, invCounts, cursorId); lastClickMs = 0L; return; }
        }
        if (rightClick && cursorId == 0 && ids[idx] != 0 && counts[idx] > 1) {
            int half = (counts[idx] + 1) / 2;
            cursorId = ids[idx]; cursorCount = half; counts[idx] -= half;
            return;
        }
        if (!rightClick && cursorId == 0 && ids[idx] != 0) { lastClickMs = System.currentTimeMillis(); lastClickId = ids[idx]; }
        int[] tg = tagsOf(ids);
        if (rightClick && !tagged(cursorId) && !tagged(ids[idx])) {
            if (cursorId == 0 && ids[idx] != 0 && counts[idx] != 0) { int half = (counts[idx] + 1) / 2; cursorId = ids[idx]; cursorCount = half; counts[idx] -= half; if (counts[idx] == 0) ids[idx] = 0; }
            else if (cursorId != 0 && (ids[idx] == 0 || (ids[idx] == cursorId && counts[idx] < cap(cursorId)))) { ids[idx] = cursorId; counts[idx]++; cursorCount--; if (cursorCount == 0) cursorId = 0; }
            return;
        }
        if (cursorId == 0) { cursorId = ids[idx]; cursorCount = counts[idx]; cursorTag = tagAt(tg, idx); ids[idx] = 0; counts[idx] = 0; setTag(tg, idx, 0); }
        else if (ids[idx] == 0) { if (!keepsTag(cursorId) && cursorCount > 1) splitSeed = new int[]{idx, cursorId, cursorCount}; splitSeedIds = ids; splitSeedCounts = counts; ids[idx] = cursorId; counts[idx] = cursorCount; setTag(tg, idx, cursorTag); cursorId = 0; cursorCount = 0; cursorTag = 0; }   /* v0.1.153: the stack may yet be spread by dragging on */
        else if (ids[idx] == cursorId && (!tagged(cursorId) || (byTag(cursorId) && tagAt(tg, idx) == cursorTag))) { int m = Math.max(0, Math.min(cap(cursorId) - counts[idx], cursorCount)); counts[idx] += m; cursorCount -= m; if (cursorCount == 0) cursorId = 0; }
        else { int tid = ids[idx]; int tc = counts[idx]; int tt = tagAt(tg, idx); ids[idx] = cursorId; counts[idx] = cursorCount; setTag(tg, idx, cursorTag); cursorId = tid; cursorCount = tc; cursorTag = tt; }
    }
    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void draw2DSkinPreview(int ox, int oy, int scale) {
        if (skinImg == null) return;
        drawSkinRegion(ox + 4 * scale, oy, 8, 8, 8, 8, scale);
        drawSkinRegion(ox + 4 * scale, oy, 40, 8, 8, 8, scale);
        drawSkinRegion(ox + 4 * scale, oy + 8 * scale, 20, 20, 8, 12, scale);
        int aw = slimArms ? 3 : 4;
        drawSkinRegion(ox + (4 - aw) * scale, oy + 8 * scale, 44, 20, aw, 12, scale);
        drawSkinRegion(ox + 12 * scale, oy + 8 * scale, 36, 52, aw, 12, scale);
        drawSkinRegion(ox + 4 * scale, oy + 20 * scale, 4, 20, 4, 12, scale);
        drawSkinRegion(ox + 8 * scale, oy + 20 * scale, 20, 52, 4, 12, scale);
    }

    private void drawSkinRegion(int dx, int dy, int sx, int sy, int sw, int sh, int scale) {
        for (int y = 0; y != sh; y++) for (int x = 0; x != sw; x++) {
            if (sx + x >= skinImg.getWidth() || sy + y >= skinImg.getHeight()) continue;
            int argb = skinImg.getRGB(sx + x, sy + y);
            int a = (argb >>> 24) & 0xFF;
            if (a != 0) {
                glColor4f(((argb >>> 16) & 0xFF) / 255f, ((argb >>> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, a / 255f);
                fillRect(dx + x * scale, dy + y * scale, scale, scale);
            }
        }
    }

    public void renderOverlay(int w, int h, int fps, double px, double py, double pz, float yaw, long seed, String realmName) {
        hoverTip = null; richTip = null;
        glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_TEXTURE_2D);
        glMatrixMode(GL_PROJECTION); glLoadIdentity(); glOrtho(0, w, h, 0, -1, 1);
        glMatrixMode(GL_MODELVIEW); glLoadIdentity();

        if (screen == Screen.IN_GAME) {
            if (false && showF3) {
                long maxMb = Runtime.getRuntime().maxMemory() / (1024 * 1024), usedMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
                drawText(10, 10, "MARSHINTINE " + MarshintineVersion.UPPER + " (" + fps + " FPS)", 2.0f, 0.99f, 0.97f, 0.98f);
                drawText(10, 32, String.format("XYZ: %.2f / %.2f / %.2f  YAW: %.1f", px, py, pz, yaw), 1.8f, 0.96f, 0.45f, 0.71f);
                drawText(10, 52, "REALM: " + realmName.toUpperCase() + "  SEED: " + seed, 1.8f, 0.72f, 0.65f, 0.77f);
                drawText(w - 290, 10, "MEM: " + usedMb + "MB / " + maxMb + "MB", 1.8f, 0.99f, 0.97f, 0.98f);
            }
            return;
        }

        glColor4f(0.09f, 0.07f, 0.11f, (screen == Screen.TITLE && panoramaBehind) ? 0.22f : (screen == Screen.PAUSED || screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE || screen == Screen.CHEST_UI || screen == Screen.KILN_UI) ? 0.78f : 1.0f);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        fillRect(0, 0, w, h);

        int cx = w / 2;
        if (screen == Screen.TITLE) {
            drawCentered(cx, h / 2 - 120, "MARSHINTINE", 4.5f, 0.96f, 0.45f, 0.71f);
            drawCentered(cx, h / 2 - 72, "OLD VALLEY " + MarshintineVersion.UPPER, 2.0f, 0.72f, 0.65f, 0.77f);
            // v0.1.17: a splash line under the title, pulsing gently (original Highland phrases)
            float pulse = 1f + 0.06f * (float) Math.sin(System.nanoTime() / 1.6e8);
            glPushMatrix(); glTranslatef(cx + 190, h / 2 - 96, 0); glRotatef(-14f, 0, 0, 1); glScalef(pulse, pulse, 1f);
            String sp = splash(); int sw = (int) (sp.length() * 6 * 1.5f);
            drawText(-sw / 2, -5, sp, 1.5f, 1f, 0.92f, 0.25f);
            glPopMatrix();
            drawText(8, h - 18, "MARSHINTINE " + MarshintineVersion.UPPER + "  (" + MarshintineItemRegistry.all().size() + " ITEMS)", 1.1f, 0.85f, 0.8f, 0.9f);
            drawButton(cx - 160, h / 2 - 20, 156, 36, "SINGLEPLAYER", true);
            drawButton(cx + 4, h / 2 - 20, 156, 36, "MULTIPLAYER", true);   // v0.1.20
            drawButton(cx - 160, h / 2 + 28, 156, 36, "SKIN WARDROBE", true);
            drawButton(cx + 4, h / 2 + 28, 156, 36, "MODS", true);   // v0.1.20 mod manager
            drawButton(cx - 160, h / 2 + 76, 320, 36, "OPTIONS...", true);
            drawButton(cx - 160, h / 2 + 124, 320, 36, "QUIT GAME", true);
            drawButton(cx - 160, h / 2 + 172, 320, 36, "IRC CHAT (P2P)", true);
        } else if (screen == Screen.MULTIPLAYER) {   // v0.1.20
            MarshintineMultiplayer.render(this, w, h);
        } else if (screen == Screen.MODS) {
            MarshintineModManager.render(this, w, h);
        } else if (screen == Screen.SKIN_WARDROBE) {
            drawCentered(cx, 34, "SKIN WARDROBE & PIXEL EDITOR", 2.4f, 0.99f, 0.97f, 0.98f);
            String fname = skinFile != null ? skinFile.getFileName().toString().toUpperCase() : "DEFAULT_SKIN.PNG";
            drawCentered(cx - 170, 62, fname + " (" + (selectedSkinIdx + 1) + "/" + Math.max(1, skinList.size()) + ")", 1.4f, 0.96f, 0.45f, 0.71f);
            glColor3f(0.14f, 0.11f, 0.17f); fillRect(cx - 260, 82, 180, 246); strokeRect(cx - 260, 82, 180, 246, 0.96f, 0.45f, 0.71f);
            draw2DSkinPreview(cx - 234, 94, 7);
            drawButton(cx - 260, 336, 86, 30, "PREV", true);
            drawButton(cx - 166, 336, 86, 30, "NEXT", true);
            drawButton(cx - 260, 372, 180, 30, slimArms ? "ARMS: SLIM 3PX" : "ARMS: CLASSIC 4PX", true);
            drawButton(cx - 260, 408, 180, 30, "IMPORT PNG", true);
            drawButton(cx - 260, 444, 180, 30, "SAVE COPY", true);
            int gridX = cx - 40, gridY = 86, cell = 5;
            glColor3f(0.07f, 0.06f, 0.09f); fillRect(gridX - 2, gridY - 2, 64 * cell + 4, 64 * cell + 4);
            strokeRect(gridX - 2, gridY - 2, 64 * cell + 4, 64 * cell + 4, 0.96f, 0.45f, 0.71f);
            if (skinImg != null) drawSkinRegion(gridX, gridY, 0, 0, 64, 64, cell);
            int[] pal = { 0xFFF472B6, 0xFFB91C1C, 0xFFE2E8F0, 0xFF334155, 0xFF1E1B2E, 0x00000000 };
            for (int i = 0; i != pal.length; i++) {
                int c = pal[i]; glColor3f(((c >>> 16) & 0xFF) / 255f, ((c >>> 8) & 0xFF) / 255f, (c & 0xFF) / 255f);
                fillRect(cx - 40 + i * 44, 420, 36, 28);
                strokeRect(cx - 40 + i * 44, 420, 36, 28, activeColor == c ? 0.96f : 0.35f, activeColor == c ? 0.45f : 0.25f, activeColor == c ? 0.71f : 0.42f);
            }
            drawButton(cx - 160, h - 54, 320, 34, "SAVE & DONE", true);
        }        else if (screen == Screen.SELECT_REALM) {
            drawCentered(cx, 38, "SELECT REALM (CLICK STAR TO FAVORITE)", 2.4f, 0.99f, 0.97f, 0.98f);
            for (int i = 0; i != Math.min(6, realms.size()); i++) {
                RealmEntry r = realms.get(i); int ry = 90 + i * 50; boolean sel = (i == selectedRealmIdx);
                glColor3f(sel ? 0.22f : 0.14f, sel ? 0.16f : 0.11f, sel ? 0.27f : 0.17f); fillRect(cx - 210, ry, 420, 44);
                strokeRect(cx - 210, ry, 420, 44, sel ? 0.96f : 0.35f, sel ? 0.45f : 0.25f, sel ? 0.71f : 0.42f);
                drawText(cx - 198, ry + 8, r.name.toUpperCase(), 2.0f, 0.99f, 0.97f, 0.98f);
                if (r.isLegacy()) drawText(cx - 198, ry + 26, "LEGACY WORLD (PRE-V0.1.2) - CANNOT OPEN", 1.5f, 0.95f, 0.48f, 0.42f);
                else { if (System.currentTimeMillis() - lifeLinesAt > 3000) { lifeLines.clear(); lifeLinesAt = System.currentTimeMillis(); }
                    String life = lifeLines.computeIfAbsent(r.name + "|" + r.numericSeed, k -> MarshintineSingleLife.listLine(MarshintineRealmStorage.getRealmFolder(r.name, r.numericSeed)));   /* v0.1.169 */
                    drawText(cx - 198, ry + 26, "SEED: " + r.numericSeed, 1.5f, 0.72f, 0.65f, 0.77f);
                    if (!life.isEmpty()) drawText(cx - 40, ry + 26, (life.contains("ENDED") ? "(X) " : "") + life, 1.5f, life.contains("ENDED") ? 0.80f : 0.96f, life.contains("ENDED") ? 0.62f : 0.45f, life.contains("ENDED") ? 0.66f : 0.71f); }
                drawText(cx + 182, ry + 11, r.favorite ? "*" : "-", 2.6f, r.favorite ? 0.96f : 0.45f, r.favorite ? 0.45f : 0.38f, r.favorite ? 0.71f : 0.50f);
            }
            int by = h - 96;
            if (realmNotice != null) drawCentered(cx, by - 24, realmNotice, 1.6f, 0.98f, 0.55f, 0.48f);
            drawButton(cx - 210, by, 204, 34, "PLAY SELECTED REALM", !realms.isEmpty() && !realms.get(Math.min(selectedRealmIdx, realms.size() - 1)).isLegacy()); drawButton(cx + 6, by, 204, 34, "CREATE NEW REALM", true);
            drawButton(cx - 210, by + 42, 132, 34, "DELETE", realms.size() != 1 && !realms.get(selectedRealmIdx).favorite); drawButton(cx - 66, by + 42, 276, 34, "CANCEL", true);
        } else if (screen == Screen.CREATE_REALM) {
            drawCentered(cx, 50, "CREATE NEW REALM", 2.6f, 0.99f, 0.97f, 0.98f);
            drawText(cx - 180, 124, "REALM NAME", 1.7f, 0.72f, 0.65f, 0.77f); drawInputBox(cx - 180, 145, 360, 34, newRealmName, activeInputField == 0);
            drawText(cx - 180, 204, "SEED FOR THE REALM GENERATOR", 1.7f, 0.72f, 0.65f, 0.77f); drawInputBox(cx - 180, 225, 360, 34, newRealmSeed, activeInputField == 1);
            drawText(cx - 180, 268, "LEAVE BLANK FOR A RANDOM REALM", 1.5f, 0.96f, 0.45f, 0.71f);
            drawButton(cx - 180, 300, 360, 34, "GAME MODE: " + (MarshintineGameApp.newRealmSingleLife ? "SINGLE LIFE" : MarshintineGameApp.newRealmCreative ? "CREATIVE" : "SURVIVAL"), true);   // v0.1.6 (v0.1.169 Single Life)
            if (MarshintineGameApp.newRealmSingleLife && hit(mouseX, mouseY, cx - 180, 300, 360, 34)) hoverTip = "PERMADEATH: ONE LIFE. WHEN YOU FALL THE REALM ENDS AND YOU WANDER ON AS AN EXPLORER";
            drawButton(cx - 180, 342, 360, 34, "WORLD TYPE: " + MarshintinePresets.NAMES[MarshintineGameApp.newRealmPreset], true);   // v0.1.20
            drawButton(cx - 180, 384, 176, 34, "STRUCTURES: " + (MarshintineWorldStart.newRealmStructures ? "ON" : "OFF"), true);   // v0.1.69
            drawButton(cx + 4, 384, 176, 34, MarshintineWorldStart.START_NAMES[MarshintineWorldStart.startChoice(MarshintineGameRules.pending)], true);   /* v0.1.168 */
            if (hit(mouseX, mouseY, cx + 4, 384, 176, 34)) hoverTip = "WHAT YOU START WITH: THE STARTER KIT, A BONUS BOX BY THE SPAWN, BOTH OR NOTHING";
            if (System.currentTimeMillis() - packCountAt > 1000) { packCountAt = System.currentTimeMillis(); packCount = MarshintineWorldStart.pendingPackCount(); }
            drawButton(cx - 180, 426, 176, 34, "GAME RULES...", true);
            drawButton(cx + 4, 426, 176, 34, packCount == 0 ? "DATA PACKS..." : "DATA PACKS: " + packCount, true);
            if (hit(mouseX, mouseY, cx + 4, 426, 176, 34)) hoverTip = "OPENS A FOLDER: PUT DATA PACKS IN IT AND THEY JOIN THE NEW REALM";
            drawButton(cx - 180, h - 110, 360, 36, "CREATE NEW REALM", true); drawButton(cx - 180, h - 64, 360, 36, "CANCEL", true);
        } else if (screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE || screen == Screen.CHEST_UI || screen == Screen.KILN_UI) {
            int px0 = cx - 190, py0 = h / 2 - 145;
            int top = panelTop(py0);   /* v0.1.165 a double chest's screen is one tall panel: its six rows together */
            glColor3f(0.15f, 0.12f, 0.18f); fillRect(px0, top, 380, 326 + py0 - top); strokeRect(px0, top, 380, 326 + py0 - top, 0.96f, 0.45f, 0.71f);
            if (screen == Screen.INVENTORY || screen == Screen.CHEST_UI) {   // v0.1.13 storage quality of life
                drawSmallButton(px0 + 236, top + 7, 66, 20, "SORT", mouseX, mouseY); drawSmallButton(px0 + 306, top + 7, 66, 20, "STACK", mouseX, mouseY);
                if (hit(mouseX, mouseY, px0 + 236, top + 7, 66, 20)) hoverTip = screen == Screen.CHEST_UI ? "SORT THIS CONTAINER" : "SORT YOUR INVENTORY";
                if (hit(mouseX, mouseY, px0 + 306, top + 7, 66, 20)) hoverTip = "QUICK-STACK INTO NEARBY CHESTS, BARRELS AND CRATES";
            }
            if (screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) drawBookButton(px0 + BOOK_BTN_X, py0 + BOOK_BTN_Y);   // v0.1.93
            if (chestPaged()) {   /* v0.1.166 more than six rows: turn the pages */
                drawSmallButton(px0 + 168, top + 7, 28, 20, "<", mouseX, mouseY); drawSmallButton(px0 + 200, top + 7, 28, 20, ">", mouseX, mouseY);
            }
            String ttl = screen == Screen.CHEST_UI ? chestTitle : (screen == Screen.KILN_UI ? "ROSE KILN" : screen == Screen.INVENTORY ? "INVENTORY" : "CRAFTING");
            float ts = screen == Screen.CHEST_UI ? Math.min(1.8f, ((chestPaged() ? 160 : 216) - 16) / (6f * Math.max(1, ttl.length()))) : 1.8f;   /* v0.1.166 a long chest name fits beside the buttons */
            drawText(px0 + 16, top + 10 + (int) ((1.8f - ts) * 3.5f), ttl, ts, 0.99f, 0.97f, 0.98f);
            if (screen == Screen.INVENTORY) {
            
                // v0.1.66: one slot size and the grid's own 40-pixel columns: armour under columns 1-4, the 2x2 grid under
                // 6-7, an arrow, the result under 9 (all lined up with the rows below)
                for (int a = 0; a < 4; a++) drawInvSlot(px0 + armourSlotX(a), py0 + armourSlotY(a), 36, armorIds[a], armorIds[a] == 0 ? 0 : 1, armorTags[a]);   // v0.1.6 armour (v0.1.93: 2x2)
                drawText(px0 + INV_ARMOR_X, py0 + INV_ARMOR_Y + 84, "ARMOUR " + (int) MarshintineCombatGear.points(armorIds), 1.2f, 0.72f, 0.65f, 0.77f);
                glDisable(GL_TEXTURE_2D); glColor3f(0.06f, 0.05f, 0.08f); fillRect(px0 + 106, py0 + 30, 98, 100); strokeRect(px0 + 106, py0 + 30, 98, 100, 0.32f, 0.24f, 0.39f);   // v0.1.93 the player, in 3D
                if (avatarDrawer != null) avatarDrawer.draw(px0 + INV_MODEL_CX, py0 + INV_MODEL_FOOT, 44f, mouseX, mouseY);
                for (int r = 0; r != 2; r++) for (int c = 0; c != 2; c++) drawInvSlot(px0 + INV_CRAFT_X + c * 40, py0 + INV_CRAFT_Y + r * 40, 36, craftGrid[r * 2 + c], craftCounts[r * 2 + c], craftGridTags[r * 2 + c]);
                drawArrow(px0 + INV_CRAFT_X + 82, py0 + INV_TOP_Y + 18, 30);
                int[] res = getCraftResult(); drawInvSlot(px0 + INV_OUT_X, py0 + INV_TOP_Y, 36, res[0], res[1], res.length > 2 ? res[2] : 0);
                glDisable(GL_TEXTURE_2D); glColor3f(0.30f, 0.22f, 0.36f); fillRect(px0 + 14, py0 + 134, 352, 2);   // a line between the top and the inventory
            } else if (screen == Screen.CRAFTING_TABLE) {
                for (int r = 0; r != 3; r++) for (int c = 0; c != 3; c++) drawInvSlot(px0 + 135 + c * 40, py0 + 22 + r * 40, 36, tableGrid[r * 3 + c], tableCounts[r * 3 + c], tableGridTags[r * 3 + c]);
                drawArrow(px0 + 261, py0 + 79, 30);   // v0.1.66
                int[] res = getTableResult(); drawInvSlot(px0 + 296, py0 + 60, 40, res[0], res[1], res.length > 2 ? res[2] : 0);
            } else if (screen == Screen.CHEST_UI) {
                if (chestPartnerKey != null) {   /* v0.1.165 the other half of a double chest, in a panel above */
                    int[] pIds = chestIds.computeIfAbsent(chestPartnerKey, k -> new int[27]), pCnts = chestCounts.computeIfAbsent(chestPartnerKey, k -> new int[27]);
                    for (int i = 0; i != 27; i++) drawInvSlot(px0 + 14 + (i % 9) * 40, partnerRowY(py0, i / 9), 36, pIds[i], pCnts[i], tagAt(tagsOf(pIds), i));
                }
                int[] cIds = chestIds.computeIfAbsent(activeChestKey, k -> new int[27]); int[] cCnts = chestCounts.computeIfAbsent(activeChestKey, k -> new int[27]);
                for (int i = 0; i != 27; i++) drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 22 + (i / 9) * 40, 36, cIds[i], cCnts[i], tagAt(tagsOf(cIds), i));
            } else {
                drawKiln(px0, py0);
            }
            for (int i = 0; i != 27; i++) drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, invIds[9 + i], invCounts[9 + i], invTags[9 + i]);
            for (int i = 0; i != 9; i++) drawInvSlot(px0 + 14 + i * 40, py0 + 276, 36, invIds[i], invCounts[i], invTags[i]);
            if (screen == Screen.INVENTORY || screen == Screen.CRAFTING_TABLE) {
        if (screen == Screen.INVENTORY && backpackCapacity() > 0) {   // v0.1.112: a worn pack opens up to four rows
            int cap = backpackCapacity(), rows = (cap + 8) / 9, ph = 12 + rows * 40;
            glDisable(GL_TEXTURE_2D); glColor3f(0.14f, 0.10f, 0.17f); fillRect(px0, py0 + 324, 380, ph); strokeRect(px0, py0 + 324, 380, ph, 0.96f, 0.45f, 0.71f);
            for (int i = 0; i < cap; i++) { boolean lo = i < 18; int k = lo ? i : i - 18;
                drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 332 + (i / 9) * 40, 36, lo ? backpackIds[k] : packIds[k], lo ? backpackCounts[k] : packCounts[k], lo ? backpackTags[k] : packTags[k]); }
        }
        if (screen == Screen.INVENTORY) drawBaubles(px0, py0);   // v0.1.112 jei.render(this, w, h, mouseX, mouseY, 0.016f);
            int bx = px0 - 208, by = py0;
            if (bx >= 6 && GameOptions.recipeBook) {   // v0.1.66: only when the window has room for it (it was cut off at the left edge); v0.1.93: and the book is open
            glDisable(GL_TEXTURE_2D); glColor3f(0.13f, 0.10f, 0.16f); fillRect(bx, by, 198, 326); strokeRect(bx, by, 198, 326, 0.96f, 0.45f, 0.71f);
            drawText(bx + 10, by + 10, "RECIPE GUIDE", 1.6f, 0.96f, 0.45f, 0.71f);
            drawRecipeGuide(bx, by);   /* v0.1.95 */
            }
        }
        if (cursorId != 0) drawIsometricBlock((int) mouseX - 12, (int) mouseY - 12, 24, cursorId);
            else if (richTip != null || hoverTip != null) drawRichTip(richTip != null ? richTip : MarshintineTooltip.plain(hoverTip, 1.5f), mouseX, mouseY, w, h);   /* v0.1.140 clean tooltips: short wrapped lines, never across the screen */
        } else if (screen == Screen.WAYSTONE_UI) {
            drawWaystones(w, h);   /* v0.1.146 the Worlds Waystones */
        } else if (screen == Screen.LOOM_UI) {
            MarshintineLoom.draw(this, w, h);   /* v0.1.153 */
        } else if (screen == Screen.SMITH_UI) {
            MarshintineSmithing.draw(this, w, h);   /* v0.1.154 */
        } else if (screen == Screen.MASON_UI) {
            MarshintineMasonryBench.draw(this, w, h);   /* v0.1.160 */
        } else if (screen == Screen.ANVIL_UI) {
            drawAnvil(w, h);   // v0.1.92
        } else if (screen == Screen.ENCHANT_UI) {
            drawRuneAltar(w, h);
        } else if (screen == Screen.BOOK_UI) {
            book.render(this, w, h, 0.016f);
        } else if (screen == Screen.SIGN_UI) {
            if (signs != null) signs.render(this, w, h);
        } else if (screen == Screen.CORE_UI) {   /* v0.1.197 */
            if (coreEditor != null) coreEditor.render(this, w, h);
        } else if (screen == Screen.CATALOG) {
            catalog.render(this, w, h, mouseX, mouseY);
        } else if (screen == Screen.VOID_TERMINAL) {   // v0.1.25
            MarshintineVoidNet.render(this, w, h);
        } else if (screen == Screen.TINKER_UI) {
            int px0 = cx - 190, py0 = h / 2 - 145;
            glColor3f(0.15f, 0.12f, 0.18f); fillRect(px0, py0, 380, 326); strokeRect(px0, py0, 380, 326, 0.96f, 0.45f, 0.71f);
            drawText(px0 + 16, py0 + 10, "TINKER STATION - MODULAR FORGE", 1.7f, 0.96f, 0.45f, 0.71f);
            drawText(px0 + 36, py0 + 34, "HEAD   BIND  HANDLE", 1.25f, 0.72f, 0.65f, 0.77f);
            for (int ts = 0; ts != 3; ts++) drawInvSlot(px0 + 36 + ts * 52, py0 + 52, 36, tinkerSlots[ts], tinkerCounts[ts]);
            int forged = TinkerForgeSystem.resolveForgedTool(tinkerSlots[0], tinkerSlots[1], tinkerSlots[2]);
            drawInvSlot(px0 + 258, py0 + 52, 44, forged, forged != 0 ? 1 : 0);
            String trait = forged != 0 ? TinkerForgeSystem.getPartTrait(tinkerSlots[0], tinkerSlots[1], tinkerSlots[2]) : "COBALT/AMETHYST + PLANKS + STICK";
            drawText(px0 + 20, py0 + 108, trait, 1.25f, 0.52f, 0.92f, 0.72f);
            for (int i = 0; i != 27; i++) drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, invIds[9 + i], invCounts[9 + i], invTags[9 + i]);
            for (int i = 0; i != 9; i++) drawInvSlot(px0 + 14 + i * 40, py0 + 276, 36, invIds[i], invCounts[i], invTags[i]);
            if (cursorId != 0) drawIsometricBlock((int) mouseX - 12, (int) mouseY - 12, 24, cursorId);
            else if (richTip != null || hoverTip != null) drawRichTip(richTip != null ? richTip : MarshintineTooltip.plain(hoverTip, 1.4f), mouseX, mouseY, w, h);   /* v0.1.140 clean tooltips: short wrapped lines, never across the screen */
        } else if (screen == Screen.GAME_RULES) {   /* v0.1.168 */
            MarshintineGameRules r = editedRules();
            drawCentered(cx, 40, "GAME RULES", 2.6f, 0.99f, 0.97f, 0.98f);
            drawCentered(cx, 74, rulesForNew ? "FOR THE NEW REALM" : "FOR THIS REALM (SAVED AT ONCE)", 1.5f, 0.72f, 0.65f, 0.77f);
            java.util.List<String> names = MarshintineGameRules.SINGLE_PLAYER;
            int pages = (names.size() + RULES_PER_PAGE - 1) / RULES_PER_PAGE; rulesPage = Math.max(0, Math.min(pages - 1, rulesPage));
            boolean locked = !rulesForNew && MarshintineSingleLife.on();
            if (locked) drawCentered(cx, 92, "A SINGLE LIFE REALM'S RULES CAN'T BE CHANGED", 1.4f, 0.98f, 0.55f, 0.48f);
            for (int i = rulesPage * RULES_PER_PAGE; i < Math.min(names.size(), (rulesPage + 1) * RULES_PER_PAGE); i++) {
                int k = i - rulesPage * RULES_PER_PAGE;
                String n = names.get(i); int bx = k % 2 == 0 ? cx - 306 : cx + 6, by = 108 + (k / 2) * 38;
                drawButton(bx, by, 300, 32, MarshintineGameRules.label(n) + ": " + (MarshintineGameRules.rule(n).min() == 0 && MarshintineGameRules.rule(n).max() == 0 ? (r.is(n) ? "ON" : "OFF") : r.text(n)), true);
                if (hit(mouseX, mouseY, bx, by, 300, 32)) hoverTip = MarshintineGameRules.rule(n).help().toUpperCase(java.util.Locale.ROOT);
            }
            drawButton(cx - 160, h - 64, 320, 36, "DONE", true);
            if (pages > 1) { drawButton(cx - 214, h - 64, 44, 36, "<", rulesPage > 0); drawButton(cx + 170, h - 64, 44, 36, ">", rulesPage < pages - 1); drawCentered(cx, h - 84, "PAGE " + (rulesPage + 1) + " OF " + pages, 1.4f, 0.72f, 0.65f, 0.77f); }
        } else if (screen == Screen.PAUSED) { drawCentered(cx, h / 2 - 110, "GAME MENU", 2.8f, 0.99f, 0.97f, 0.98f); drawButton(cx - 160, h / 2 + 146, 320, 34, MarshintineSingleLife.on() ? "GAME RULES (SINGLE LIFE)" : "GAME RULES...", true); drawButton(cx - 160, h / 2 - 64, 320, 34, "BACK TO GAME", true); drawButton(cx - 160, h / 2 - 22, 320, 34, "OPTIONS...", true); drawButton(cx - 160, h / 2 + 20, 320, 34, (net != null && net.isHosting()) ? "LAN ACTIVE (PORT 25575)" : "OPEN TO LAN", true); drawButton(cx - 160, h / 2 + 62, 320, 34, "SAVE AND QUIT TO TITLE", true); drawButton(cx - 160, h / 2 + 104, 320, 34, "IRC CHAT (P2P)", true); }
    }
    // ---- Rose Kiln screen (v0.1.5): two inputs, fuel with a burning flame, progress arrow, output ----
    static final int KILN_AX = 104, KILN_BX = 146, KILN_AY = 26, KILN_FX = 125, KILN_FY = 98, KILN_OX = 262, KILN_OY = 56;

    private void drawKiln(int px0, int py0) {
        drawInvSlot(px0 + KILN_AX, py0 + KILN_AY, 36, kilnSlots[MarshintineKiln.IN_A], kilnCounts[MarshintineKiln.IN_A]);
        drawInvSlot(px0 + KILN_BX, py0 + KILN_AY, 36, kilnSlots[MarshintineKiln.IN_B], kilnCounts[MarshintineKiln.IN_B]);
        drawInvSlot(px0 + KILN_FX, py0 + KILN_FY, 36, kilnSlots[MarshintineKiln.FUEL], kilnCounts[MarshintineKiln.FUEL]);
        drawInvSlot(px0 + KILN_OX, py0 + KILN_OY, 40, kilnSlots[MarshintineKiln.OUT], kilnCounts[MarshintineKiln.OUT]);
        glDisable(GL_TEXTURE_2D);
        // flame: a stack of rows that shrinks from the top as the fuel burns
        float fl = MarshintineKiln.flame(kilnState);
        int fx = px0 + KILN_FX + 8, fy = py0 + 68, fh = 24;
        glColor3f(0.20f, 0.14f, 0.22f); fillRect(fx, fy, 20, fh);
        int lit = Math.round(fh * fl);
        for (int r = 0; r < lit; r++) {
            float t = r / (float) fh;
            glColor3f(1.0f, 0.42f + 0.45f * t, 0.30f + 0.35f * t);
            int inset = (int) (t * 7);
            fillRect(fx + inset, fy + fh - 1 - r, 20 - inset * 2, 1);
        }
        // arrow: shaft and head fill left to right with progress
        int ax = px0 + 196, ay = py0 + 68, aw = 50;
        glColor3f(0.20f, 0.14f, 0.22f); fillRect(ax, ay, aw - 12, 12); fillRect(ax + aw - 12, ay - 6, 12, 24);
        float pr = MarshintineKiln.progress(kilnState);
        int fill = Math.round(aw * pr);
        glColor3f(0.96f, 0.45f, 0.71f);
        fillRect(ax, ay, Math.min(fill, aw - 12), 12);
        if (fill > aw - 12) { int head = fill - (aw - 12); for (int c = 0; c < head; c++) { int half = 12 - c; fillRect(ax + aw - 12 + c, ay + 6 - half, 1, half * 2); } }
        MarshintineKiln.Recipe r = kilnState.current;
        String note = r != null ? "-> " + blockFullName(r.out) + (r.outCount > 1 ? " X" + r.outCount : "")
                : (kilnSlots[0] != 0 || kilnSlots[3] != 0) ? "NO KILN RECIPE" : "INPUTS  /  FUEL BELOW";
        drawText(px0 + 16, py0 + 132, note, 1.2f, 0.96f, 0.72f, 0.84f);
    }

    // ---- Runestone altar (v0.1.5) at the Enchanting Table: dark purple and pink ----
    /** Rune outputs and their costs: {output id, rose crystal shards, glow dust}; each also takes one base. */
    public static final int[][] RUNES = {{198, 2, 1}, {199, 3, 0}, {200, 1, 2}, {201, 2, 2}};
    static final String[] RUNE_NAMES = {"LOCH LUNG", "CRAG CLIMBER", "SHEPHERD'S CHARM", "FEATHER FALL"};
    static final String[] RUNE_TIPS = {"SWIM FASTER, BREATHE LONGER", "MINE STONE FASTER", "BONUS WOOL, TWIN YOUNG", "SOFTER LANDINGS"};

    /** True when the altar slots hold a base (paper or blank runestone) and enough shards and dust for rune r. */
    public boolean canEngrave(int r) {
        boolean base = (enchantSlots[0] == 143 || enchantSlots[0] == 197) && enchantCounts[0] > 0;
        int shards = enchantSlots[1] == 186 ? enchantCounts[1] : 0;
        int dust = enchantSlots[2] == 185 ? enchantCounts[2] : 0;
        return base && shards >= RUNES[r][1] && dust >= RUNES[r][2];
    }

    /** Engraves rune r: uses the base, shards and dust and puts the runestone on the cursor (or in the inventory). */
    public boolean engrave(int r) {
        if (!canEngrave(r)) return false;
        int out = RUNES[r][0];
        if (cursorId != 0 && !addItem(out, 1)) return false;
        enchantCounts[0]--; if (enchantCounts[0] == 0) enchantSlots[0] = 0;
        if (RUNES[r][1] > 0) { enchantCounts[1] -= RUNES[r][1]; if (enchantCounts[1] == 0) enchantSlots[1] = 0; }
        if (RUNES[r][2] > 0) { enchantCounts[2] -= RUNES[r][2]; if (enchantCounts[2] == 0) enchantSlots[2] = 0; }
        if (cursorId == 0) { cursorId = out; cursorCount = 1; }
        SoundEngine.playPop();
        return true;
    }

    static final int ALTAR_SX = 22, ALTAR_SY = 34;

    // ---- v0.1.92 binding books at the altar --------------------------------------------------------------------------
    /** A plain book on the altar's base binds enchantments instead of engraving a rune. */
    public boolean bindingBook() { return (enchantSlots[0] == 144 || bindingScroll()) && enchantCounts[0] > 0; }
    /** v0.1.145: a blank scroll (nothing written on it) on the base binds an enchanted scroll, for about half the cost. */
    public boolean bindingScroll() { return enchantSlots[0] == MarshintineWriting.SCROLL && enchantTags[0] == 0 && enchantCounts[0] > 0; }
    public int bindLevels(int t) { return bindingScroll() ? MarshintineEnchantedScrolls.bindLevels(t) : MarshintineEnchants.TIERS[t][0]; }
    public int bindDust(int t) { return bindingScroll() ? MarshintineEnchantedScrolls.bindDust(t) : MarshintineEnchants.TIERS[t][1]; }
    /** Whether tier t can be bound now: a book, the rose dust, and the levels (free in creative). */
    public boolean canBind(int t) {
        int[] tier = MarshintineEnchants.TIERS[t];
        int dust = enchantSlots[2] == 185 ? enchantCounts[2] : 0;
        boolean free = MarshintineToolWear.exempt.getAsBoolean();
        return bindingBook() && dust >= bindDust(t) && (free || MarshintineExperience.level >= bindLevels(t));
    }
    /** Binds a book of tier t: spends the book, dust and levels and hands over an enchanted book. */
    public boolean bind(int t) {
        if (!canBind(t)) return false;
        boolean scroll = bindingScroll();
        int levels = bindLevels(t), dust = bindDust(t), out = scroll ? MarshintineEnchantedScrolls.ENCHANTED_SCROLL : MarshintineEnchants.BOOK;
        int tag = MarshintineEnchants.withSet(0, scroll ? MarshintineEnchantedScrolls.roll(t, bindRng) : MarshintineEnchants.rollBook(t, bindRng));
        if (cursorId != 0 && !addItem(out, 1, tag)) return false;
        if (!MarshintineToolWear.exempt.getAsBoolean()) MarshintineExperience.spend(levels);
        enchantCounts[0]--; if (enchantCounts[0] == 0) enchantSlots[0] = 0;
        enchantCounts[2] -= dust; if (enchantCounts[2] <= 0) { enchantSlots[2] = 0; enchantCounts[2] = 0; }
        if (cursorId == 0) { cursorId = out; cursorCount = 1; cursorTag = tag; }
        SoundEngine.playChime(1.2, 0.9f);
        lastBound = MarshintineEnchants.describe(tag);
        lastPhrase = MarshintineRunes.phrase(tag * 31L + bindRng.nextInt());   /* v0.1.147 the altar speaks the binding in the enchanting tongue */
        if (onBound != null) onBound.run();
        return true;
    }
    /** What the last book bound held (shown under the buttons). */
    public String lastBound = "";
    /** v0.1.147: the phrase the altar wrote for the last binding, and what the game does when something is bound (a burst over the altar). */
    public String lastPhrase = "";
    public Runnable onBound;
    /** v0.1.147: writes a phrase in the enchanting script, a pixel square per stroke (s pixels each). */
    public void drawRunes(int x, int y, String text, int s, float r, float g, float b) {
        glDisable(GL_TEXTURE_2D); glColor3f(r, g, b);
        for (int[] p : MarshintineRunes.pixels(text)) fillRect(x + p[0] * s, y + p[1] * s, s, s);
    }

    // ---- v0.1.92 the anvil -------------------------------------------------------------------------------------------
    /** v0.1.108: whether the anvil screen is showing the Sky Forge. */
    public boolean skyForge = false;

    /** v0.1.162 the anvil's name field: what is typed (null until an item is laid on it), whether it has the keyboard. */
    public String anvilName = null; public boolean anvilNaming = false;
    /** v0.1.165 the other half of an open double chest (its key), or null; its rows are shown in a panel above. */
    public String chestPartnerKey = null; static final int PARTNER_H = 128;
    /** v0.1.166 the open chest's own key, every record its screen shows, and the page (two records a page). */
    public String chestOpenKey = null; public java.util.List<String> chestView = null; public int chestPage = 0;
    boolean chestPaged() { return screen == Screen.CHEST_UI && chestView != null && chestView.size() > 2; }
    /** The top of the storage panel: higher by the partner's rows when a double chest is open. */
    int panelTop(int py0) { return screen == Screen.CHEST_UI && chestPartnerKey != null ? py0 - PARTNER_H : py0; }
    /** A double chest's other half: its rows sit straight above the open half's, in the same grid. */
    static int partnerRowY(int py0, int row) { return py0 - 98 + row * 40; }   // straight above the open half, the same 4-pixel gaps
    int anvilSeenId = -1, anvilSeenTag = -1;
    /** Fills the name field with the left item's own name whenever a different item is laid there. */
    public void anvilTrack() {
        if (anvilIds[0] == anvilSeenId && anvilTags[0] == anvilSeenTag) return;
        anvilSeenId = anvilIds[0]; anvilSeenTag = anvilTags[0];
        if (anvilIds[0] == 0) { anvilName = null; anvilNaming = false; return; }
        if (!keepsTag(anvilIds[0])) { anvilName = null; anvilNaming = false; return; }   /* plain stacks can't hold a name */
        String n = MarshintineItemNames.of(anvilTags[0]); anvilName = n == null ? "" : n;
    }
    public MarshintineAnvil.Work anvilWork() { if (!skyForge) { anvilTrack(); return MarshintineItemNames.rename(MarshintineAnvil.work(anvilIds[0], anvilCounts[0], anvilTags[0], anvilIds[1], anvilCounts[1], anvilTags[1]), anvilIds[0], anvilCounts[0], anvilTags[0], anvilName); }   /* v0.1.162 naming */
        if (skyForge) return MarshintineSkyForge.work(anvilIds[0], anvilCounts[0], anvilTags[0], anvilIds[1], anvilCounts[1], anvilTags[1]); return MarshintineAnvil.work(anvilIds[0], anvilCounts[0], anvilTags[0], anvilIds[1], anvilCounts[1], anvilTags[1]); }

    /** Takes the anvil's work onto the cursor, paying its levels. */
    public boolean takeAnvil() {
        MarshintineAnvil.Work wk = anvilWork();
        if (wk == null || cursorId != 0 || !MarshintineAnvil.pay(wk)) return false;
        cursorId = wk.id(); cursorCount = wk.count(); cursorTag = wk.tag();
        anvilCounts[0] -= wk.takeLeft(); if (anvilCounts[0] <= 0) { anvilIds[0] = 0; anvilCounts[0] = 0; anvilTags[0] = 0; }
        anvilCounts[1] -= wk.takeRight(); if (anvilCounts[1] <= 0) { anvilIds[1] = 0; anvilCounts[1] = 0; anvilTags[1] = 0; }
        SoundEngine.playBlock(MarshintineGameApp.STONE, false); SoundEngine.playChime(0.7, 0.6f);
        return true;
    }

    static final int ANVIL_AX = 34, ANVIL_BX = 124, ANVIL_OX = 262, ANVIL_Y = 50;

    private void drawAnvil(int w, int h) {
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        glDisable(GL_TEXTURE_2D);
        if (skyForge) {   /* v0.1.108: the Sky Forge, in sky blue and gold */
            glColor3f(0.07f, 0.09f, 0.14f); fillRect(px0, py0, 380, 326); strokeRect(px0, py0, 380, 326, 0.95f, 0.78f, 0.36f);
            glColor3f(0.10f, 0.14f, 0.22f); fillRect(px0 + 8, py0 + 26, 364, 112); strokeRect(px0 + 8, py0 + 26, 364, 112, 0.30f, 0.55f, 0.90f);
            drawText(px0 + 16, py0 + 8, "SKY FORGE", 1.7f, 0.98f, 0.86f, 0.46f);
        } else {
        glColor3f(0.08f, 0.08f, 0.10f); fillRect(px0, py0, 380, 326); strokeRect(px0, py0, 380, 326, 0.62f, 0.66f, 0.78f);
        glColor3f(0.13f, 0.13f, 0.16f); fillRect(px0 + 8, py0 + 26, 364, 112); strokeRect(px0 + 8, py0 + 26, 364, 112, 0.36f, 0.38f, 0.46f);
        drawText(px0 + 16, py0 + 8, "HIGHLAND ANVIL", 1.7f, 0.84f, 0.88f, 0.98f);
        }
        if (!skyForge) {   /* v0.1.162 the name field: give any item a name of its own (& colour codes work) */
            anvilTrack();
            int fx = px0 + 168, fy = py0 + 6, fw = 204, fh = 17;
            glDisable(GL_TEXTURE_2D); glColor3f(anvilNaming ? 0.04f : 0.10f, anvilNaming ? 0.04f : 0.10f, anvilNaming ? 0.06f : 0.12f); fillRect(fx, fy, fw, fh);
            strokeRect(fx, fy, fw, fh, anvilNaming ? 0.96f : 0.42f, anvilNaming ? 0.84f : 0.44f, anvilNaming ? 0.40f : 0.52f);
            if (anvilName == null) drawText(fx + 6, fy + 5, anvilIds[0] == 0 ? "LAY A TOOL OR ARMOUR TO NAME IT" : "THIS CAN'T TAKE A NAME", 0.95f, 0.42f, 0.42f, 0.48f);
            else if (anvilName.isEmpty() && !anvilNaming) drawText(fx + 6, fy + 5, "CLICK TO NAME IT", 0.95f, 0.55f, 0.55f, 0.62f);
            else {
                String show = anvilName; while (MarshintineInk.visible(show) > 30) show = show.substring(1);
                MarshintineInk.drawLine(this, fx + 6, fy + 5, show + (anvilNaming && (System.currentTimeMillis() / 400) % 2 == 0 ? "_" : ""), 1.0f, 0.96f, 0.96f, 0.98f, -1);
            }
        }
        drawInvSlot(px0 + ANVIL_AX, py0 + ANVIL_Y, 36, anvilIds[0], anvilCounts[0], anvilTags[0]);
        drawText(px0 + ANVIL_AX + 54, py0 + ANVIL_Y + 12, "+", 1.8f, 0.80f, 0.82f, 0.90f);
        drawInvSlot(px0 + ANVIL_BX, py0 + ANVIL_Y, 36, anvilIds[1], anvilCounts[1], anvilTags[1]);
        glDisable(GL_TEXTURE_2D); glColor3f(0.80f, 0.82f, 0.90f); drawArrow(px0 + 180, py0 + ANVIL_Y + 18, 60);
        MarshintineAnvil.Work wk = anvilWork();
        boolean show = wk != null && wk.id() != 0 && !wk.tooCostly();
        drawInvSlot(px0 + ANVIL_OX, py0 + ANVIL_Y - 4, 44, show ? wk.id() : 0, show ? wk.count() : 0, show ? wk.tag() : 0);
        String line; float r = 0.62f, g = 0.98f, b = 0.42f;
        if (wk == null) { line = skyForge ? "LAY A WEAPON OR TOOL, THEN SKY ORE" : anvilIds[0] == 0 ? "LAY A TOOL OR BOOK ON THE LEFT" : "NOTHING TO DO WITH THESE"; r = 0.60f; g = 0.60f; b = 0.66f; }
        else if (wk.id() == 0) { line = wk.note(); r = 0.90f; g = 0.60f; b = 0.40f; }
        else if (wk.tooCostly()) { line = "TOO COSTLY (" + wk.cost() + " LEVELS)"; r = 0.95f; g = 0.35f; b = 0.35f; }
        else { boolean can = MarshintineAnvil.canPay(wk); line = "COST: " + wk.cost() + (wk.cost() == 1 ? " LEVEL" : " LEVELS") + (wk.note().isEmpty() ? "" : "  (" + wk.note() + ")"); if (!can) { r = 0.95f; g = 0.35f; b = 0.35f; } }
        drawText(px0 + 18, py0 + 100, line, 1.15f, r, g, b);
        String lv = "YOUR LEVEL: " + MarshintineExperience.level; drawText(px0 + 362 - lv.length() * 6, py0 + 102, lv, 1.0f, 0.62f, 0.98f, 0.42f);
        if (show && MarshintineEnchants.any(wk.tag())) {   /* v0.1.107: what the result carries, gold when a Sky relic is in it */
            String gives = MarshintineEnchants.describe(wk.tag()); boolean sky = MarshintineSkyRelics.isRelicTag(wk.tag());
            if (gives.length() > 58) gives = gives.substring(0, 56) + "..";
            drawText(px0 + 18, py0 + 120, gives, 1.0f, sky ? 0.98f : 0.70f, sky ? 0.84f : 0.80f, sky ? 0.40f : 0.95f);
        }
        for (int i = 0; i != 27; i++) drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, invIds[9 + i], invCounts[9 + i], invTags[9 + i]);
        for (int i = 0; i != 9; i++) drawInvSlot(px0 + 14 + i * 40, py0 + 276, 36, invIds[i], invCounts[i], invTags[i]);
        if (cursorId != 0) drawIsometricBlock((int) mouseX - 12, (int) mouseY - 12, 24, cursorId);
        else if (richTip != null || hoverTip != null) drawRichTip(richTip != null ? richTip : MarshintineTooltip.plain(hoverTip, 1.1f), mouseX, mouseY, w, h);   /* v0.1.140 clean tooltips: short wrapped lines, never across the screen */
    }

    /** v0.1.153: clicks on the inventory's rows under a station's panel (shared by the loom). */
    boolean clickInventoryRows(double mx, double my, int w, int h, boolean rightClick) {
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, 36)) { swapSlot(invIds, invCounts, rightClick, 9 + i); return true; }
        for (int i = 0; i != 9; i++) if (hit(mx, my, px0 + 14 + i * 40, py0 + 276, 36, 36)) { swapSlot(invIds, invCounts, rightClick, i); return true; }
        return true;
    }
    private boolean clickAnvil(double mx, double my, int w, int h, boolean rightClick) {
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        boolean field = !skyForge && hit(mx, my, px0 + 168, py0 + 6, 204, 17);   /* v0.1.162 the name field takes the keyboard */
        anvilNaming = field && anvilName != null;
        if (field) return true;
        if (hit(mx, my, px0 + ANVIL_AX, py0 + ANVIL_Y, 36, 36)) { swapSlot(anvilIds, anvilCounts, rightClick, 0); return true; }
        if (hit(mx, my, px0 + ANVIL_BX, py0 + ANVIL_Y, 36, 36)) { swapSlot(anvilIds, anvilCounts, rightClick, 1); return true; }
        if (hit(mx, my, px0 + ANVIL_OX, py0 + ANVIL_Y - 4, 44, 44)) { if (!takeAnvil()) SoundEngine.playUiClick(); return true; }
        for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, 36)) { swapSlot(invIds, invCounts, rightClick, 9 + i); return true; }
        for (int i = 0; i != 9; i++) if (hit(mx, my, px0 + 14 + i * 40, py0 + 276, 36, 36)) { swapSlot(invIds, invCounts, rightClick, i); return true; }
        return true;
    }

    // ---- v0.1.146 the Worlds Waystones ----------------------------------------------------------------------------------
    /** The waystation the screen was opened at, the page shown, and what happens when one is clicked (set by the game). */
    public int waystoneHere = 0, waystonePage = 0;
    public java.util.function.IntConsumer waystoneAction = id -> { };
    static final int WAY_W = 396, WAY_H = 214;

    private void drawWaystones(int w, int h) {
        java.util.List<MarshintineWaystations.Station> net = MarshintineWaystations.network();
        int pages = Math.max(1, (net.size() + MarshintineWaystations.PER_PAGE - 1) / MarshintineWaystations.PER_PAGE);
        waystonePage = Math.max(0, Math.min(pages - 1, waystonePage));
        int px0 = w / 2 - WAY_W / 2, py0 = h / 2 - WAY_H / 2;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.07f, 0.06f, 0.11f); fillRect(px0, py0, WAY_W, WAY_H); strokeRect(px0, py0, WAY_W, WAY_H, 0.44f, 0.86f, 0.96f);
        drawText(px0 + 14, py0 + 9, MarshintineWaystations.TITLE, 1.7f, 0.62f, 0.90f, 1.0f);
        drawText(px0 + WAY_W - 120, py0 + 12, net.size() + (net.size() == 1 ? " WOKEN" : " WOKEN") + (pages > 1 ? "  " + (waystonePage + 1) + "/" + pages : ""), 1.0f, 0.55f, 0.70f, 0.80f);
        java.util.List<MarshintineTooltip.Line> tip = null;
        for (int i = 0; i < MarshintineWaystations.PER_PAGE; i++) {
            int x = px0 + 18 + (i % 9) * 40, y = py0 + 36 + (i / 9) * 40, k = waystonePage * MarshintineWaystations.PER_PAGE + i;
            MarshintineWaystations.Station s = k < net.size() ? net.get(k) : null;
            drawInvSlot(x, y, 36, s == null ? 0 : MarshintineWaystations.iconItem(s.iconId, s.iconMeta), s == null ? 0 : 1);   /* a count of 1 shows the icon with no number */
            if (s != null && s.id == waystoneHere) { glDisable(GL_TEXTURE_2D); strokeRect(x - 1, y - 1, 38, 38, 0.44f, 0.86f, 0.96f); }
            if (s != null && hit(mouseX, mouseY, x, y, 36, 36)) {
                tip = new java.util.ArrayList<>();
                MarshintineTooltip.add(tip, s.name.toUpperCase(java.util.Locale.ROOT), new float[]{0.62f, 0.90f, 1f}, 1.5f, 0);
                MarshintineTooltip.add(tip, s.dimName().toUpperCase(java.util.Locale.ROOT), MarshintineTooltip.LABEL, 1.15f, 0);
                MarshintineTooltip.add(tip, "X " + s.x + "  Y " + s.y + "  Z " + s.z, MarshintineTooltip.DESC, 1.05f, 0);
                MarshintineTooltip.add(tip, s.id == waystoneHere ? "YOU ARE HERE" : "CLICK TO WARP HERE", s.id == waystoneHere ? MarshintineTooltip.NOTE : MarshintineTooltip.ENCH, 1.1f, 0);
            }
        }
        int by = py0 + WAY_H - 40;
        drawButton(px0 + 18, by, 70, 26, "<", waystonePage > 0);
        drawButton(px0 + WAY_W - 88, by, 70, 26, ">", waystonePage < pages - 1);
        drawCentered(w / 2, by + 8, net.size() <= 1 ? "WAKE MORE WAYSTATIONS TO WARP BETWEEN THEM" : "CLICK A WAYSTATION TO WARP THERE", 1.0f, 0.60f, 0.74f, 0.84f);
        if (tip != null) drawRichTip(tip, mouseX, mouseY, w, h);
    }

    private boolean clickWaystones(double mx, double my, int w, int h) {
        java.util.List<MarshintineWaystations.Station> net = MarshintineWaystations.network();
        int px0 = w / 2 - WAY_W / 2, py0 = h / 2 - WAY_H / 2, by = py0 + WAY_H - 40;
        int pages = Math.max(1, (net.size() + MarshintineWaystations.PER_PAGE - 1) / MarshintineWaystations.PER_PAGE);
        if (hit(mx, my, px0 + 18, by, 70, 26) && waystonePage > 0) { waystonePage--; return true; }
        if (hit(mx, my, px0 + WAY_W - 88, by, 70, 26) && waystonePage < pages - 1) { waystonePage++; return true; }
        for (int i = 0; i < MarshintineWaystations.PER_PAGE; i++) {
            int x = px0 + 18 + (i % 9) * 40, y = py0 + 36 + (i / 9) * 40, k = waystonePage * MarshintineWaystations.PER_PAGE + i;
            if (k < net.size() && hit(mx, my, x, y, 36, 36)) { if (net.get(k).id != waystoneHere) waystoneAction.accept(net.get(k).id); return true; }
        }
        return true;
    }

    private void drawRuneAltar(int w, int h) {
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.10f, 0.05f, 0.14f); fillRect(px0, py0, 380, 326); strokeRect(px0, py0, 380, 326, 0.96f, 0.45f, 0.71f);
        glColor3f(0.16f, 0.07f, 0.21f); fillRect(px0 + 8, py0 + 26, 364, 112); strokeRect(px0 + 8, py0 + 26, 364, 112, 0.55f, 0.24f, 0.52f);
        drawText(px0 + 16, py0 + 8, "RUNESTONE ALTAR", 1.7f, 0.98f, 0.55f, 0.78f);
        String[] lbl = {"BASE", "SHARDS", "DUST"};
        for (int i = 0; i < 3; i++) {
            drawText(px0 + ALTAR_SX, py0 + ALTAR_SY + i * 34 + 10, lbl[i], 1.0f, 0.78f, 0.52f, 0.80f);
            drawInvSlot(px0 + ALTAR_SX + 50, py0 + ALTAR_SY + i * 34, 30, enchantSlots[i], enchantCounts[i], enchantTags[i]);
        }
        if (bindingBook()) for (int t = 0; t < 3; t++) {   // v0.1.92: a book on the base binds enchantments instead
            boolean ok = canBind(t);
            int bx = px0 + 128, by = py0 + 32 + t * 30;
            glDisable(GL_TEXTURE_2D);
            glColor3f(ok ? 0.20f : 0.12f, ok ? 0.30f : 0.08f, ok ? 0.12f : 0.15f); fillRect(bx, by, 236, 26);
            strokeRect(bx, by, 236, 26, ok ? 0.62f : 0.36f, ok ? 0.98f : 0.22f, ok ? 0.42f : 0.40f);
            drawText(bx + 6, by + 7, "BIND A " + MarshintineEnchants.TIER_NAMES[t] + (bindingScroll() ? " SCROLL  " : " BOOK  ") + bindLevels(t) + " LV " + bindDust(t) + "D", 1.1f, ok ? 0.86f : 0.50f, ok ? 0.99f : 0.42f, ok ? 0.70f : 0.55f);
            if (hit(mouseX, mouseY, bx, by, 236, 26)) hoverTip = bindingScroll() ? (t == 0 ? "ONE ENCHANTMENT, FAINT" : t == 1 ? "ONE ENCHANTMENT, A LITTLE STRONGER" : "ONE ENCHANTMENT, AS STRONG AS A SCROLL HOLDS") : t == 0 ? "ONE WEAK ENCHANTMENT" : t == 1 ? "ONE OR TWO, MIDDLING" : "UP TO THREE, STRONG";
        }
        if (bindingBook()) {
            drawText(px0 + 130, py0 + 124, "YOUR LEVEL: " + MarshintineExperience.level, 1.0f, 0.62f, 0.98f, 0.42f);
            String ph = lastPhrase.isEmpty() ? MarshintineRunes.phrase(enchantSeed) : lastPhrase;   /* v0.1.147 the enchanting tongue */
            int pw = MarshintineRunes.width(ph);
            if (pw * 2 <= 170) drawRunes(px0 + 364 - pw * 2, py0 + 122, ph, 2, 0.78f, 0.55f, 0.98f);
            else drawRunes(px0 + 364 - pw, py0 + 125, ph, 1, 0.78f, 0.55f, 0.98f);
        }
        else for (int r = 0; r < 4; r++) {
            boolean ok = canEngrave(r);
            int bx = px0 + 128, by = py0 + 32 + r * 26;
            glDisable(GL_TEXTURE_2D);
            glColor3f(ok ? 0.34f : 0.14f, ok ? 0.12f : 0.08f, ok ? 0.36f : 0.17f); fillRect(bx, by, 236, 22);
            strokeRect(bx, by, 236, 22, ok ? 0.98f : 0.36f, ok ? 0.52f : 0.22f, ok ? 0.78f : 0.40f);
            drawText(bx + 6, by + 5, RUNE_NAMES[r] + "  " + RUNES[r][1] + "S " + RUNES[r][2] + "D", 1.15f, ok ? 0.99f : 0.50f, ok ? 0.86f : 0.42f, ok ? 0.95f : 0.55f);
            if (hit(mouseX, mouseY, bx, by, 236, 22)) hoverTip = RUNE_TIPS[r];
        }
        for (int i = 0; i != 27; i++) drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, invIds[9 + i], invCounts[9 + i], invTags[9 + i]);
        for (int i = 0; i != 9; i++) drawInvSlot(px0 + 14 + i * 40, py0 + 276, 36, invIds[i], invCounts[i], invTags[i]);
        if (cursorId != 0) drawIsometricBlock((int) mouseX - 12, (int) mouseY - 12, 24, cursorId);
        else if (richTip != null || hoverTip != null) drawRichTip(richTip != null ? richTip : MarshintineTooltip.plain(hoverTip, 1.2f), mouseX, mouseY, w, h);   /* v0.1.140 clean tooltips: short wrapped lines, never across the screen */
    }

    /** Altar clicks: its three slots, the rune buttons, then the inventory. */
    private boolean clickRuneAltar(double mx, double my, int w, int h, boolean rightClick) {
        int cx = w / 2, px0 = cx - 190, py0 = h / 2 - 145;
        for (int i = 0; i < 3; i++) if (hit(mx, my, px0 + ALTAR_SX + 50, py0 + ALTAR_SY + i * 34, 30, 30)) { swapSlot(enchantSlots, enchantCounts, rightClick, i); return true; }
        if (bindingBook()) { for (int t = 0; t < 3; t++) if (hit(mx, my, px0 + 128, py0 + 32 + t * 30, 236, 26)) { bind(t); return true; } }   // v0.1.92
        else for (int r = 0; r < 4; r++) if (hit(mx, my, px0 + 128, py0 + 32 + r * 26, 236, 22)) { engrave(r); return true; }
        for (int i = 0; i != 27; i++) if (hit(mx, my, px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, 36)) { swapSlot(invIds, invCounts, rightClick, 9 + i); return true; }
        for (int i = 0; i != 9; i++) if (hit(mx, my, px0 + 14 + i * 40, py0 + 276, 36, 36)) { swapSlot(invIds, invCounts, rightClick, i); return true; }
        return true;
    }

    /** v0.1.66: the plain inventory's top row, on the same 40-pixel columns as the slots below it. */
    static final int INV_TOP_Y = 56, INV_ARMOR_X = 14, INV_CRAFT_X = 214, INV_CRAFT_Y = 36, INV_OUT_X = 334;
    /** v0.1.93: armour as a 2x2 block on the left, the player beside it, and the recipe-book button. */
    static final int INV_ARMOR_Y = 30, INV_MODEL_CX = 156, INV_MODEL_FOOT = 128, BOOK_BTN_X = 204, BOOK_BTN_Y = 7;
    static int armourSlotX(int a) { return INV_ARMOR_X + (a % 2) * 40; }
    static int armourSlotY(int a) { return INV_ARMOR_Y + (a / 2) * 40; }
    /** Draws the player in the inventory: centre x, feet y, pixels per block, and where the mouse is (the player looks at it). */
    public interface AvatarDrawer { void draw(int cx, int footY, float scale, double lookX, double lookY); }
    public AvatarDrawer avatarDrawer;

    /** A small right-pointing arrow, len pixels long, centred on y. */
    void drawArrow(int x, int y, int len) {
        glDisable(GL_TEXTURE_2D); glColor3f(0.72f, 0.65f, 0.77f);
        fillRect(x, y - 2, len - 8, 4);
        glBegin(GL_TRIANGLES); glVertex2f(x + len - 10, y - 8); glVertex2f(x + len, y); glVertex2f(x + len - 10, y + 8); glEnd();
    }

    /** v0.1.93: the recipe-book button: a small book, green-edged while the guide is open. */
    void drawBookButton(int x, int y) {
        boolean on = GameOptions.recipeBook, hov = hit(mouseX, mouseY, x, y, 26, 20);
        glDisable(GL_TEXTURE_2D);
        glColor3f(hov ? 0.26f : 0.18f, hov ? 0.20f : 0.14f, hov ? 0.30f : 0.22f); fillRect(x, y, 26, 20);
        strokeRect(x, y, 26, 20, on ? 0.55f : 0.50f, on ? 0.95f : 0.40f, on ? 0.45f : 0.56f);
        glColor3f(0.55f, 0.20f, 0.30f); fillRect(x + 6, y + 4, 14, 12);     // the cover
        glColor3f(0.92f, 0.88f, 0.78f); fillRect(x + 8, y + 5, 11, 10);     // the pages
        glColor3f(0.40f, 0.12f, 0.22f); fillRect(x + 6, y + 4, 2, 12);      // the spine
        glColor3f(0.55f, 0.50f, 0.44f); for (int l = 0; l < 3; l++) fillRect(x + 10, y + 7 + l * 3, 7, 1);
        if (hov) hoverTip = on ? "HIDE THE RECIPE BOOK" : "SHOW THE RECIPE BOOK";
    }

    /**
     * v0.1.93: the enchanted shimmer: bright bands of pink, rose and violet sweeping across the item, added on top of
     * its colours. A stencil keeps it to the item's own pixels (where the window has a stencil buffer; otherwise it
     * falls on the whole square, fainter).
     */
    public void drawEnchantShimmer(int x, int y, int sz, int id) {
        float t = (System.currentTimeMillis() % 600_000L) / 1000f;
        float wave = 0.5f + 0.5f * (float) Math.sin(t * 2.6f - x * 0.035f - y * 0.02f);   // a glint that travels along the slots
        float[] c = shimmerAt(0.5f, 0.5f, t + x * 0.004f);
        float k = 0.45f + 0.85f * wave * wave;
        tintR = c[0] * k; tintG = c[1] * k; tintB = c[2] * k; tintA = 1f;
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);   // added on top: only the item's own pixels light up
        drawIsometricBlock(x, y, sz, id);
        tintR = tintG = tintB = tintA = 1f;
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDisable(GL_TEXTURE_2D);
    }
    /** v0.1.93: a colour every icon colour is multiplied by (the shimmer pass sets it; normally white). */
    public static float tintR = 1f, tintG = 1f, tintB = 1f, tintA = 1f;
    static void ic(float r, float g, float b) { glColor4f(r * tintR, g * tintG, b * tintB, tintA); }

    /** The shimmer's colour and strength at a point of the item (0..1 across), at time t: {r, g, b, a}. */
    public static float[] shimmerAt(float u, float v, float t) {
        float d = u * 0.8f + v * 0.55f;                               // along the diagonal
        float p1 = frac(d - t * 0.45f), p2 = frac(d * 1.3f + 0.5f - t * 0.31f);
        float band = (float) Math.max(Math.exp(-Math.pow((p1 - 0.5f) / 0.09f, 2)), 0.55 * Math.exp(-Math.pow((p2 - 0.5f) / 0.06f, 2)));
        float a = 0.10f + 0.55f * band;                               // a soft glow everywhere, bright in the bands
        float hue = 0.5f + 0.5f * (float) Math.sin(t * 1.3f + d * 4.0f);
        // hot pink -> rose -> violet
        float r = 1.0f, g = 0.22f + 0.14f * (1f - hue) + 0.18f * band, b = 0.62f + 0.35f * hue;
        return new float[]{r, Math.min(1f, g), Math.min(1f, b), Math.min(0.85f, a)};
    }
    static float frac(float f) { return f - (float) Math.floor(f); }

    /** v0.1.112: a click on a bauble slot swaps it with the cursor, when the cursor's item fits (and a pack only comes off when its extra slots are empty). */
    void clickBauble(int i) {
        if (cursorId != 0 && (!MarshintineBaubles.fits(i, cursorId) || cursorCount != 1)) { hoverTip = "ONLY A " + MarshintineBaubles.SLOT_NAME[i] + " GOES HERE"; return; }
        if (i == 6 && !MarshintineBaubles.mayChangeBack(hasBackpack(), baubleIds[6], cursorId, backpackCounts, packCounts)) { hoverTip = "EMPTY THE PACK FIRST"; SoundEngine.playUiClick(); return; }
        int o = baubleIds[i], ot = baubleTags[i];
        baubleIds[i] = cursorId; baubleTags[i] = cursorId == 0 ? 0 : cursorTag;
        cursorId = o; cursorCount = o == 0 ? 0 : 1; cursorTag = o == 0 ? 0 : ot;
        SoundEngine.playPop();
    }

    static final String[] BAUBLE_LABEL = {"AMU", "RING", "RING", "BELT", "CHRM", "CHRM", "BACK", "HEAD"};

    /** v0.1.112: the bauble column to the right of the inventory, with the hearts the canisters have given. */
    void drawBaubles(int px0, int py0) {
        int bx = px0 + BAUBLE_DX;
        glDisable(GL_TEXTURE_2D); glColor3f(0.15f, 0.12f, 0.18f); fillRect(bx, py0, BAUBLE_W, BAUBLE_H); strokeRect(bx, py0, BAUBLE_W, BAUBLE_H, 0.96f, 0.45f, 0.71f);
        drawText(bx + 9, py0 + 9, "BAUBLES", 1.2f, 0.99f, 0.97f, 0.98f);
        for (int i = 0; i < MarshintineBaubles.SLOTS; i++) {
            int x = px0 + baubleX(i), y = py0 + baubleY(i);
            drawInvSlot(x, y, 36, baubleIds[i], baubleIds[i] == 0 ? 0 : 1, baubleTags[i]);
            if (baubleIds[i] == 0) { glDisable(GL_TEXTURE_2D); drawText(x + 4, y + 14, BAUBLE_LABEL[i], 0.8f, 0.42f, 0.34f, 0.50f);
                if (hit(mouseX, mouseY, x, y, 36, 36)) hoverTip = MarshintineBaubles.SLOT_NAME[i] + " SLOT"; }
        }
        int extra = MarshintineBaubles.bonusMaxHp() / 2;
        glDisable(GL_TEXTURE_2D);
        drawText(bx + 9, py0 + 190, "+" + extra + " HEARTS", 1.1f, 0.94f, 0.36f, 0.44f);
        drawText(bx + 9, py0 + 205, heartCanisters + "/10  " + eonCanisters + "/5", 0.9f, 0.72f, 0.65f, 0.77f);
        if (hit(mouseX, mouseY, bx, py0 + 186, BAUBLE_W, 32)) hoverTip = "HEARTGLASS CANISTERS " + heartCanisters + "/10, EON CANISTERS " + eonCanisters + "/5";
    }

    public void drawInvSlot(int x, int y, int sz, int id, int count) { drawInvSlot(x, y, sz, id, count, 0); }
    /** v0.1.91: with the slot's tag, so a worn tool shows its wear bar. */
    public void drawInvSlot(int x, int y, int sz, int id, int count, int tag) {
        glDisable(GL_TEXTURE_2D);
        boolean hovered = hit(mouseX, mouseY, x, y, sz, sz);
        glColor3f(hovered ? 0.16f : 0.08f, hovered ? 0.12f : 0.06f, hovered ? 0.20f : 0.10f); fillRect(x, y, sz, sz);
        strokeRect(x, y, sz, sz, hovered ? 0.96f : 0.32f, hovered ? 0.45f : 0.24f, hovered ? 0.71f : 0.39f);
        if (id != 0 && count != 0) {
            drawIsometricBlock(x + 6, y + 5, sz - 12, id);
            MarshintineLamps.swatch(this, x + 6, y + 5, sz - 12, id, tag);   /* v0.1.151 a Dyeable Candle's colour */
            MarshintineCurses.swatch(this, x + 6, y + 5, sz - 12, id, tag);   /* v0.1.152 dyed leather */
            MarshintineBanners.slotIcon(this, x + 6, y + 5, sz - 12, id, tag);   /* v0.1.153 the banner's own design */
            MarshintineNamedWares.slotIcon(this, x + 6, y + 5, sz - 12, id, tag);   /* v0.1.194 a pack's picture for a named or enchanted item */
            MarshintineBeds.swatch(this, x + 6, y + 5, sz - 12, id, tag);
            if (tag != 0) MarshintineTrims.slotOverlay(x + 6, y + 5, sz - 12, id, tag);   /* v0.1.154 the trim over the picture */
            MarshintineMasonryArt.slotIcon(this, x + 6, y + 5, sz - 12, id, tag);   /* v0.1.160 a shaped block shows its own shape and stone */
            if (count != 1) { glDisable(GL_TEXTURE_2D); String num = String.valueOf(count); drawText(x + sz - (num.length() * 9) - 3, y + sz - 12, num, 1.4f, 0.99f, 0.97f, 0.98f); }
            if (hasItemGlint(id, x * 31 + y) || hasItemGlint(id, -1) || MarshintineEnchants.any(tag)) drawEnchantShimmer(x + 6, y + 5, sz - 12, id);   // v0.1.93: a pink shimmer over the item itself
            if (MarshintineToolWear.wears(id)) {   // v0.1.91: real wear, carried in the slot's tag
                if (MarshintineToolWear.showsBar(id, tag)) { float f = MarshintineToolWear.barFill(id, tag); float[] c = MarshintineToolWear.barColourFor(id, tag);
                    glDisable(GL_TEXTURE_2D); glColor3f(0.05f, 0.05f, 0.05f); fillRect(x + 4, y + sz - 6, sz - 8, 3);
                    glColor3f(c[0], c[1], c[2]); fillRect(x + 4, y + sz - 6, Math.max(1, (int) ((sz - 8) * f)), 3); }
                if (hovered) { hoverTip = MarshintineToolWear.tip(blockFullName(id), id, tag) + (MarshintineEnchants.any(tag) ? " - " + MarshintineEnchants.describe(tag) : "") + MarshintineSkyRelics.tipSuffix(tag);
                    richTip = MarshintineTooltip.forItem(blockFullName(id), tag, MarshintineToolWear.left(id, tag) + "/" + MarshintineToolWear.max(id), MarshintineToolWear.isBroken(id, tag), null); }
            } else if (MarshintineEnchants.any(tag)) { if (hovered) { hoverTip = blockFullName(id) + " - " + MarshintineEnchants.describe(tag) + MarshintineSkyRelics.tipSuffix(tag); richTip = MarshintineTooltip.forItem(blockFullName(id), tag, "", false, MarshintineBaubles.tip(id) + MarshintineEnchantedScrolls.note(id) + MarshintineLamps.note(id, tag) + MarshintineCurses.note(id, tag)); }   // v0.1.92 books and armour (v0.1.145: and scrolls)
            } else if (ToolAttributeSystem.isToolOrWeapon(id)) {
                int maxD = ToolAttributeSystem.getMaxDurability(id), curD = ToolAttributeSystem.getDurability(x * 31 + y, id);
                float pct = Math.max(0f, Math.min(1f, (float) curD / Math.max(1, maxD)));
                glDisable(GL_TEXTURE_2D); glColor3f(0.1f, 0.1f, 0.1f); fillRect(x + 4, y + sz - 6, sz - 8, 3);
                glColor3f(1f - pct, pct, 0.25f); fillRect(x + 4, y + sz - 6, (int) ((sz - 8) * pct), 3);
                if (hovered) { int sIdx = (y > 400) ? ((x - ((1280 - 396) / 2 + 14)) / 40) : -1; String ench = ToolAttributeSystem.slotEnchantName.containsKey(sIdx) ? " [" + ToolAttributeSystem.slotEnchantName.get(sIdx) + " " + ToolAttributeSystem.slotEnchantLevel.get(sIdx) + "]" : ""; hoverTip = blockFullName(id) + " (" + curD + "/" + maxD + ")" + ench; richTip = MarshintineTooltip.forItem(blockFullName(id), tag, curD + "/" + maxD, false, ench.isEmpty() ? null : ench.trim()); }
            } else if (hovered) { hoverTip = MarshintineItemNames.shown(MarshintineMasonryArt.nameFor(id, tag), tag) + MarshintineBaubles.tip(id); richTip = MarshintineWaystations.isWarpScroll(id) ? MarshintineWaystations.tooltip(tag) : MarshintineWriting.writable(id) ? MarshintineWriting.tooltip(id, tag, MarshintineMasonryArt.nameFor(id, tag)) : MarshintineTooltip.forItem(MarshintineItemNames.shown(MarshintineMasonryArt.nameFor(id, tag), tag), tag, "", false, MarshintineItemNames.note(MarshintineMasonryArt.nameFor(id, tag), tag) + MarshintineBaubles.tip(id) + MarshintineEnchantedScrolls.note(id) + MarshintineLamps.note(id, tag) + MarshintineCurses.note(id, tag) + MarshintineBanners.note(id, tag) + MarshintineTrims.note(id, tag)); }   // v0.1.112: what a bauble does
        }
    }

    /** v0.1.152: set when the Curse of Binding refused to let armour go (the game reads and clears it, to say why). */
    public int boundTold = 0;

    /**
     * v0.1.152: draws a flat item's picture again in one colour over the first, at the given strength: the texture's alpha
     * keeps its shape (texture environment BLEND, with the colour as both the fragment and the environment colour).
     */
    public void drawTintedIcon(int x, int y, int sz, int id, int rgb, float strength) {
        int bid = id >= MarshintineAtlasMap.FIRST_EXTRA ? id : id & 0xFF;
        if (bid == 0 || !MarshintineAtlasMap.isFlatItem(bid) || itemsTexId == 0) return;
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, itemsTexId);
        boolean wasBlend = glIsEnabled(GL_BLEND);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        java.nio.FloatBuffer env = org.lwjgl.BufferUtils.createFloatBuffer(4).put(new float[]{r, g, b, 1f}); env.flip();
        glTexEnvfv(GL_TEXTURE_ENV, GL_TEXTURE_ENV_COLOR, env);
        glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_BLEND);
        int[] uv = MarshintineAtlasMap.itemSlot(bid);
        float u0 = uv[0] / 16f, v0 = MarshintineAtlasMap.tv(uv[1]), u1 = u0 + 1f / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;
        glColor4f(r, g, b, strength); glBegin(GL_QUADS);
        glTexCoord2f(u0, v0); glVertex2f(x, y); glTexCoord2f(u1, v0); glVertex2f(x + sz, y); glTexCoord2f(u1, v1); glVertex2f(x + sz, y + sz); glTexCoord2f(u0, v1); glVertex2f(x, y + sz);
        glEnd();
        glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_MODULATE);
        if (!wasBlend) glDisable(GL_BLEND);
        glColor4f(1f, 1f, 1f, 1f); glDisable(GL_TEXTURE_2D);
    }

    public void drawIsometricBlock(int x, int y, int sz, int id) {
        int bid = id >= MarshintineAtlasMap.FIRST_EXTRA ? id : id & 0xFF;
        if (bid == 0) return;
        if (MarshintineAtlasMap.pagedId(bid)) { MarshintineIconPages.drawFlat(bid, x, y, sz, 0); glDisable(GL_TEXTURE_2D); return; }   // v0.1.17 icon pages
        if (MarshintineAtlasMap.isFlatItem(bid)) {
            if (itemsTexId == 0) return;
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, itemsTexId);
            int[] uv = MarshintineAtlasMap.itemSlot(bid);
            float u0 = uv[0] / 16f, v0 = MarshintineAtlasMap.tv(uv[1]), u1 = u0 + 1f / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;   // v0.1.13: 16 x 32 sheet
            ic(1f, 1f, 1f); glBegin(GL_QUADS);
            glTexCoord2f(u0, v0); glVertex2f(x, y); glTexCoord2f(u1, v0); glVertex2f(x + sz, y); glTexCoord2f(u1, v1); glVertex2f(x + sz, y + sz); glTexCoord2f(u0, v1); glVertex2f(x, y + sz);
            glEnd(); glDisable(GL_TEXTURE_2D); return;
        }
        if (terrainTexId == 0) return;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        int[] uvTop = MarshintineAtlasMap.terrainTile(bid, 0), uvSide = MarshintineAtlasMap.terrainTile(bid, 1);
        float[] shape = MarshintineAtlasMap.iconShape(bid);   // v0.1.14 texture audit: slabs, walls and troughs show their own shapes
        float cx = x + sz * 0.5f, cy = y + sz * 0.5f, rx = sz * 0.44f * shape[1], ry = sz * 0.24f * shape[1], h = sz * 0.46f * shape[0];
        float u0 = uvTop[0] / 16f, v0 = MarshintineAtlasMap.tv(uvTop[1]), u1 = u0 + 1f / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;
        float tr = bid == 1 ? 0.42f : (bid == 5 ? 0.36f : 1f), tg = bid == 1 ? 0.78f : (bid == 5 ? 0.72f : 1f), tb = bid == 1 ? 0.35f : (bid == 5 ? 0.31f : 1f);
        glBegin(GL_QUADS);
        ic(tr, tg, tb); glTexCoord2f(u0, v0); glVertex2f(cx, cy - h); glTexCoord2f(u1, v0); glVertex2f(cx + rx, cy - h + ry); glTexCoord2f(u1, v1); glVertex2f(cx, cy - h + ry * 2); glTexCoord2f(u0, v1); glVertex2f(cx - rx, cy - h + ry);
        float su0 = uvSide[0] / 16f, sv0 = MarshintineAtlasMap.tv(uvSide[1]), su1 = su0 + 1f / 16f, sv1 = sv0 + MarshintineAtlasMap.ROW_V;
        float sr = (bid == 5 ? 0.36f : 1f), sg = (bid == 5 ? 0.72f : 1f), sb = (bid == 5 ? 0.31f : 1f);
        ic(sr * 0.82f, sg * 0.82f, sb * 0.82f); glTexCoord2f(su0, sv0); glVertex2f(cx - rx, cy - h + ry); glTexCoord2f(su1, sv0); glVertex2f(cx, cy - h + ry * 2); glTexCoord2f(su1, sv1); glVertex2f(cx, cy + ry * 2); glTexCoord2f(su0, sv1); glVertex2f(cx - rx, cy + ry);
        ic(sr * 0.62f, sg * 0.62f, sb * 0.62f); glTexCoord2f(su0, sv0); glVertex2f(cx, cy - h + ry * 2); glTexCoord2f(su1, sv0); glVertex2f(cx + rx, cy - h + ry); glTexCoord2f(su1, sv1); glVertex2f(cx + rx, cy + ry); glTexCoord2f(su0, sv1); glVertex2f(cx, cy + ry * 2);
        glEnd(); glDisable(GL_TEXTURE_2D);
    }

    public static String blockFullName(int id) {
        return switch (id) {
            case 1 -> "HIGHLAND GRASS"; case 2 -> "VALLEY SOIL"; case 3 -> "HIGHLAND SLATE"; case 4 -> "TIMBER LOG"; case 5 -> "VALLEY LEAVES";
            case 7 -> "ROSE CRYSTAL"; case 8 -> "ROSE KILN"; case 9 -> "WILD ROSE"; case 10 -> "TIMBER PLANKS"; case 11 -> "CRAFTING TABLE";
            case 12 -> "STICK"; case 13 -> "ROSE TORCH"; case 14 -> "STORAGE CHEST"; case 15 -> "WOODEN PICKAXE"; case 16 -> "STONE PICKAXE";
            case 17 -> "ROSE CRYSTAL PICKAXE"; case 18 -> "STONE AXE"; case 19 -> "STONE SHOVEL"; case 20 -> "STONE SWORD"; case 21 -> "WOODEN LADDER";
            case 22 -> "TIMBER FENCE"; case 23 -> "VALLEY SAPLING"; case 24 -> "HIGHLAND APPLE"; case 25 -> "SMOOTH STONE"; case 26 -> "CLEAR GLASS";
            case 27 -> "CHARCOAL"; case 28 -> "BAKED APPLE"; case 29 -> "HIGHLAND BED"; case 30 -> "HEATHER WOOL"; case 32 -> "HIGHLAND SNOW"; case 33 -> "TIMBER DOOR"; case 34 -> "HIGHLAND LEVER"; case 35 -> "ROSE DUST"; case 38 -> "ROSE ENCHANTING TABLE"; case 39 -> "HIGHLAND MAGMA"; case 40 -> "OAK BOOKSHELF"; case 42 -> "BOG QUICKSAND"; case 41 -> "HIGHLAND BACKPACK"; case 43 -> "LOG TURNER"; case 44 -> "IRON GRATE"; case 45 -> "TIMBER POST"; case 46 -> "LOCH TROUT"; case 47 -> "HIGHLAND ROAST"; case 48 -> "CORUNDUM CLUSTER"; case 49 -> "CRYSTAL LAMP"; case 50 -> "BOTTLED CLOUD"; case 51 -> "SKY CLOUD"; case 52 -> "TIMBER VERTICAL SLAB"; case 53 -> "TIMBER STAIRS"; case 54 -> "TINY POTATO"; case 55 -> "IRON ROD BREAKER"; case 56 -> "ROSE PICKARANG"; case 57 -> "GRAVISAND"; case 58 -> "STONE BRICK LAMP"; case 59 -> "HOLLOW TIMBER LOG"; case 60 -> "HIGHLAND JUKEBOX"; case 61 -> "TIMBER STOOL"; case 62 -> "PAPER LANTERN"; case 63 -> "GOLDEN THATCH"; case 64 -> "FEEDING TROUGH"; case 65 -> "TIMBER SLAB"; case 66 -> "SLATE WALL"; case 67 -> "TIMBER FENCE"; case 68 -> "TIMBER FENCE GATE"; case 69 -> "CLEAR GLASS PANE"; case 70 -> "TIMBER LADDER"; case 72 -> "HIGHLAND CAMPFIRE"; case 73 -> "TIMBER SIGNPOST"; case 74 -> "HIGHLAND LONGBOW"; case 75 -> "ROSE ARROWS"; case 76 -> "HIGHLAND BUCKET"; case 77 -> "LOCH WATER BUCKET"; case 78 -> "WAYFINDER COMPASS"; case 79 -> "HIGHLAND SHEARS"; case 80 -> "ROSE QUARTZ CLOCK"; case 81 -> "ROSE SPYGLASS"; case 82 -> "HIGHLAND LANTERN"; case 83 -> "DEEP COBALT ORE"; case 84 -> "DEEP AMETHYST ORE"; case 85 -> "COBALT INGOT"; case 86 -> "HIGHLAND AMETHYST"; case 87 -> "ROSE GOLD INGOT"; case 88 -> "TINKER STATION"; case 89 -> "COBALT VEIN HAMMER"; case 90 -> "AMETHYST EXCAVATOR"; case 91 -> "ROSE GOLD CLEAVER"; case 92 -> "INFERNAL LOOT BAG"; case 93 -> "ROSE GOLD CHARM"; case 94 -> "LUSH CAVE MOSS"; case 95 -> "GLOWING CAVE LICHEN"; case 96 -> "SULFUR STONE"; case 97 -> "CHERRY BLOSSOM LEAVES"; case 98 -> "HIGHLAND GRAVEL"; case 99 -> "LOCH SUGAR REEDS"; case 100 -> "HEATHER FERN"; case 101 -> "HIGHLAND BERRY BUSH"; case 102 -> "SWEET ROSEBERRIES"; case 6 -> "LOCH WATER"; case 31 -> "HIGHLAND BED HEAD"; case 36 -> "TIMBER DOOR"; case 37 -> "HIGHLAND LEVER"; case 71 -> "TIMBER FENCE GATE"; default -> { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id < 0 ? id & 0xFF : id); /* items above 255 keep their own name */ yield d != null ? d.displayName : "BLOCK"; }
        };
    }

    public void drawButton(int x, int y, int w, int h, String label, boolean enabled) { glColor3f(enabled ? 0.18f : 0.11f, enabled ? 0.14f : 0.09f, enabled ? 0.22f : 0.13f); fillRect(x, y, w, h); strokeRect(x, y, w, h, enabled ? 0.96f : 0.25f, enabled ? 0.45f : 0.20f, enabled ? 0.71f : 0.30f); drawCentered(x + w / 2, y + (h - 12) / 2, label, 1.8f, enabled ? 0.99f : 0.45f, enabled ? 0.97f : 0.40f, enabled ? 0.98f : 0.50f); }
    private void drawInputBox(int x, int y, int w, int h, String val, boolean focused) { glColor3f(0.06f, 0.05f, 0.08f); fillRect(x, y, w, h); strokeRect(x, y, w, h, focused ? 0.96f : 0.35f, focused ? 0.45f : 0.25f, focused ? 0.71f : 0.42f); drawText(x + 10, y + 10, val + (focused ? "_" : ""), 1.8f, 0.99f, 0.97f, 0.98f); }
    static void fillRect(int x, int y, int w, int h) { glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd(); }
    static void strokeRect(int x, int y, int w, int h, float r, float g, float b) { glColor3f(r, g, b); glLineWidth(2.0f); glBegin(GL_LINE_LOOP); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd(); }
    public void drawCentered(int cx, int y, String text, float s, float r, float g, float b) { drawText(cx - (int) (text.length() * 6 * s) / 2, y, text, s, r, g, b); }
    /** v0.1.140: a clean tooltip panel: dark violet glass, a two-tone violet border, and short coloured lines. */
    private void drawRichTip(java.util.List<MarshintineTooltip.Line> lines, double mouseX, double mouseY, int w, int h) {
        int tw = MarshintineTooltip.width(lines), th = MarshintineTooltip.height(lines);
        int tx = (int) mouseX + 14, ty = (int) mouseY - 12;
        if (tx + tw > w - 4) tx = (int) mouseX - tw - 14;
        tx = Math.max(4, tx); ty = Math.max(4, Math.min(ty, h - th - 4));
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.06f, 0.02f, 0.09f, 0.94f); fillRect(tx, ty, tw, th);
        glBegin(GL_QUADS);   // the border: brighter violet at the top fading darker at the bottom
        float[] top = {0.42f, 0.16f, 0.78f}, bot = {0.20f, 0.06f, 0.40f};
        glColor4f(top[0], top[1], top[2], 1f); glVertex2f(tx + 1, ty + 1); glVertex2f(tx + tw - 1, ty + 1); glVertex2f(tx + tw - 1, ty + 3); glVertex2f(tx + 1, ty + 3);
        glColor4f(bot[0], bot[1], bot[2], 1f); glVertex2f(tx + 1, ty + th - 3); glVertex2f(tx + tw - 1, ty + th - 3); glVertex2f(tx + tw - 1, ty + th - 1); glVertex2f(tx + 1, ty + th - 1);
        for (int side = 0; side < 2; side++) { float x0 = side == 0 ? tx + 1 : tx + tw - 3;
            glColor4f(top[0], top[1], top[2], 1f); glVertex2f(x0, ty + 1); glVertex2f(x0 + 2, ty + 1);
            glColor4f(bot[0], bot[1], bot[2], 1f); glVertex2f(x0 + 2, ty + th - 1); glVertex2f(x0, ty + th - 1); }
        glEnd();
        int y = ty + 7;
        for (MarshintineTooltip.Line l : lines) { if (l.text().indexOf('&') >= 0) MarshintineInk.drawLine(this, tx + 9 + l.indent(), y, l.text(), l.scale(), l.r(), l.g(), l.b(), -1); else drawText(tx + 9 + l.indent(), y, l.text(), l.scale(), l.r(), l.g(), l.b()); y += MarshintineTooltip.lineHeight(l); }   /* v0.1.162 coloured item names */
    }

    public void drawText(int x, int y, String text, float s, float r, float g, float b) { drawText(x, y, text, s, r, g, b, 1f); }
    /** Vector text (v0.1.17: always drawn untextured, so a texture left bound by the caller can't hide it; alpha for fades). */
    public void drawText(int x, int y, String text, float s, float r, float g, float b, float a) {
        boolean tex = glIsEnabled(GL_TEXTURE_2D);
        if (tex) glDisable(GL_TEXTURE_2D);
        glColor4f(r, g, b, a); glLineWidth(Math.max(1.5f, s)); glBegin(GL_LINES); for (int i = 0; i != text.length(); i++) drawGlyph(x + i * 6 * s, y, text.charAt(i), s); glEnd();
        if (tex) glEnable(GL_TEXTURE_2D);
    }
    private static void drawGlyph(float x, float y, char c, float s) {
        String segs = switch (Character.toUpperCase(c)) {
            case 'A' -> "0601 0110 1030 3041 4146 0343";   /* v0.1.17 follow-up: full-height capital A */ case 'B' -> "0006 0030 3041 4133 0333 3344 4436 3606"; case 'C' -> "4130 3010 1001 0105 0516 1636 3645"; case 'D' -> "0006 0030 3041 4145 4536 3606"; case 'E' -> "4000 0006 0646 0333"; case 'F' -> "4000 0006 0333"; case 'G' -> "4130 3010 1001 0105 0516 1646 4643 4323"; case 'H' -> "0006 4046 0343"; case 'I' -> "1030 2026 1636"; case 'J' -> "4045 4536 3616 1605"; case 'K' -> "0006 4003 0346"; case 'L' -> "0006 0646"; case 'M' -> "0600 0023 2340 4046"; case 'N' -> "0600 0046 4640"; case 'O', '0' -> "1030 3041 4145 4536 3616 1605 0501 0110"; case 'P' -> "0600 0030 3041 4133 3303"; case 'Q' -> "1030 3041 4144 4436 3616 1605 0501 0110 2446"; case 'R' -> "0600 0030 3041 4133 3303 2346"; case 'S' -> "4130 3010 1001 0113 1333 3344 4436 3616 1605"; case 'T' -> "0040 2026"; case 'U' -> "0005 0516 1636 3645 4540"; case 'V' -> "0026 2640"; case 'W' -> "0006 0624 2446 4640"; case 'X' -> "0046 4006"; case 'Y' -> "0023 4023 2326"; case 'Z' -> "0040 4006 0646"; case '1' -> "1120 2026 1636"; case '2' -> "0110 1030 3041 4106 0646"; case '3' -> "0110 1030 3041 4133 2333 3344 4436 3616 1605"; case '4' -> "3630 3004 0444"; case '5' -> "4000 0003 0333 3344 4436 3616 1605"; case '6' -> "3010 1001 0105 0516 1636 3645 4533 3303"; case '7' -> "0040 4016"; case '8' -> "1030 3041 4133 3313 1301 0110 1304 0416 1636 3644 4433"; case '9' -> "4313 1302 0210 1030 3041 4145 4536 3616"; case ':' -> "2122 2425"; case '.' -> "2526"; case '-' -> "1333"; case '_' -> "0646"; case '/' -> "0640"; case '(' -> "3021 2125 2536"; case ')' -> "1021 2125 2516"; case '*' -> "2125 0244 4204"; case '%' -> "0640 0011 3546"; case '+' -> "2125 0343"; case '&' -> "4410 1030 3021 2104 0415 1536 3646"; case '>' -> "0023 2306"; case '<' -> "4023 2346"; case ',' -> "2537"; case '\'' -> "2022"; case '=' -> "0242 0444"; case '"' -> "1012 3032"; case '{' -> "3020 2022 2213 1324 2426 2636"; case '}' -> "1020 2022 2233 3324 2426 2616"; case '[' -> "3020 2026 2636"; case ']' -> "1020 2026 2616"; case '~' -> "0312 1234 3443"; case '@' -> "3313 1315 1535 3531 3110 1001 0105 0516 1646"; case '#' -> "1016 3036 0242 0444"; case '!' -> "2024 2526"; case '?' -> "0110 1030 3041 4123 2324 2526"; case ';' -> "2122 2537"; case '|' -> "2026"; case '$' -> "4130 3010 1001 0113 1333 3344 4436 3616 1605 2026"; case '^' -> "0220 2042"; case '\\' -> "0046"; default -> "";   /* v0.1.197 the symbols code needs (Command Cores) */
        };
        for (String seg : segs.split(" ")) if (seg.length() == 4) { glVertex2f(x + (seg.charAt(0) - '0') * s, y + (seg.charAt(1) - '0') * s); glVertex2f(x + (seg.charAt(2) - '0') * s, y + (seg.charAt(3) - '0') * s); }
    }
}
