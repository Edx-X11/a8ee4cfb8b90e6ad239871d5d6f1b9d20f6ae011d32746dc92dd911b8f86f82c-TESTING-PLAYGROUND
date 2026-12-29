package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.ZipFile;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.194 "Named Wares": resource packs can give an item its own picture by what it's called or what's on it.
 *
 * <p>A pack in the game folder's {@code resourcepacks/} (a folder or a .zip) adds {@code marshintine/wares.rbis}, one
 * rule per line, and the pictures beside it in {@code marshintine/wares/}:
 * <pre>
 * { item: "iron_broadsword", name: "Old Morag", texture: "old_morag.png" }
 * { item: "rose_gold_cleaver", name: "*Butcher*", texture: "butcher.png" }
 * { item: "highland_shears", enchanted: true, texture: "bright_shears.png" }
 * { item: "*_pickaxe", name: "Gold Digger", texture: "gold_digger.png" }
 * </pre>
 * {@code item} is an item key (or its number), {@code name} the name given at the Highland Anvil (colour codes and
 * case don't matter; {@code *} matches anything), {@code enchanted} true or false. A rule needs an item and at least
 * one of name or enchanted. Pictures are square PNGs of any size from 16 to 128 pixels, so packs can be 16x up to 64x
 * and beyond. The first rule that fits wins, packs taken in name order. The picture shows in the inventory, chests and
 * the hotbar.
 */
public final class MarshintineNamedWares {
    private MarshintineNamedWares() {}

    /** One rule. */
    public record Rule(String itemPattern, String namePattern, Boolean enchanted, String texture, String pack) {}
    static final List<Rule> RULES = new ArrayList<>();
    static final Map<String, int[]> PIXELS = new HashMap<>();   // texture path -> {size, argb...}
    static final Map<String, Integer> GL_TEX = new HashMap<>();
    public static String source = "";

    static final Pattern PAIR = Pattern.compile("(\\w+)\\s*:\\s*(\"([^\"]*)\"|true|false|-?\\d+)");

    /** Parses one rule line (pure); null for comments, blanks and lines that don't make a rule. */
    public static Rule parse(String line, String pack) {
        String t = line.trim();
        if (t.isEmpty() || t.startsWith("//") || t.startsWith("#") || !t.contains("{")) return null;
        String item = null, name = null, tex = null; Boolean ench = null;
        Matcher m = PAIR.matcher(t);
        while (m.find()) {
            String k = m.group(1).toLowerCase(Locale.ROOT), v = m.group(3) != null ? m.group(3) : m.group(2);
            switch (k) {
                case "item" -> item = v.trim().toLowerCase(Locale.ROOT);
                case "name" -> name = v;
                case "texture" -> tex = v.trim();
                case "enchanted" -> ench = Boolean.parseBoolean(v);
                default -> { }
            }
        }
        if (item == null || item.isEmpty() || tex == null || tex.isEmpty() || (name == null && ench == null)) return null;
        if (tex.contains("..") || tex.startsWith("/") || tex.contains("\\") || tex.contains(":")) return null;   // pictures stay inside the pack
        return new Rule(item, name, ench, tex, pack);
    }

    /** Whether a pattern with * wildcards matches (case-insensitive). */
    public static boolean glob(String pattern, String s) {
        if (pattern == null) return true;
        if (s == null) return false;
        StringBuilder re = new StringBuilder();
        for (String part : pattern.toLowerCase(Locale.ROOT).split("\\*", -1)) { if (re.length() > 0) re.append(".*"); re.append(Pattern.quote(part)); }
        return s.toLowerCase(Locale.ROOT).matches(re.toString());
    }
    /** A name as the player sees it: colour codes gone, spaces tidied. */
    public static String plain(String name) { return name == null ? null : name.replaceAll("&[0-9a-fk-orA-FK-OR]", "").replaceAll("\\s+", " ").trim(); }

    /** The rule for an item, or null (pure, given the rules). */
    public static Rule match(List<Rule> rules, int id, String key, String name, boolean enchanted) {
        String plainName = plain(name);
        for (Rule r : rules) {
            boolean itemOk = r.itemPattern().equals(String.valueOf(id)) || glob(r.itemPattern(), key);
            if (!itemOk) continue;
            if (r.namePattern() != null && (plainName == null || plainName.isEmpty() || !glob(plain(r.namePattern()), plainName))) continue;
            if (r.enchanted() != null && r.enchanted() != enchanted) continue;
            return r;
        }
        return null;
    }

    // ---- loading -----------------------------------------------------------------------------------------------------
    /** Reads every pack's rules and pictures (call at start, or on /reload). */
    public static synchronized void load(Path gameRoot) {
        RULES.clear(); PIXELS.clear(); source = "";
        synchronized (GL_TEX) { for (int t : GL_TEX.values()) pendingDelete.add(t); GL_TEX.clear(); }
        if (gameRoot == null) return;
        Path packs = gameRoot.resolve("resourcepacks");
        if (!Files.isDirectory(packs)) return;
        try (var list = Files.list(packs)) {
            for (Path p : (Iterable<Path>) list.sorted()::iterator) takeFrom(p);
        } catch (Exception e) { System.err.println("[WARES] " + e); }
        if (!RULES.isEmpty()) System.out.println("[WARES] " + RULES.size() + " named-ware rules from " + source);
    }
    static final List<Integer> pendingDelete = new ArrayList<>();

    static void takeFrom(Path pack) {
        String packName = pack.getFileName().toString();
        try (ZipFile zip = Files.isRegularFile(pack) && packName.toLowerCase(Locale.ROOT).endsWith(".zip") ? new ZipFile(pack.toFile()) : null) {
            if (zip == null && !Files.isDirectory(pack)) return;
            String text = readText(pack, zip, "marshintine/wares.rbis");
            if (text == null) return;
            int before = RULES.size();
            for (String line : text.split("\\R")) {
                Rule r = parse(line, packName);
                if (r == null) continue;
                int[] px = readImage(pack, zip, "marshintine/wares/" + r.texture());
                if (px == null) { System.err.println("[WARES] " + packName + ": no picture " + r.texture()); continue; }
                PIXELS.put(packName + "/" + r.texture(), px);
                RULES.add(r);
            }
            if (RULES.size() > before) source = source.isEmpty() ? packName : source + ", " + packName;
        } catch (Exception e) { System.err.println("[WARES] " + packName + ": " + e); }
    }
    static String readText(Path pack, ZipFile zip, String path) throws Exception {
        if (zip != null) { var e = zip.getEntry(path); if (e == null) return null; try (var in = zip.getInputStream(e)) { return new String(in.readNBytes(1 << 20), java.nio.charset.StandardCharsets.UTF_8); } }
        Path f = pack.resolve(path); return Files.isRegularFile(f) && Files.size(f) < (1 << 20) ? Files.readString(f) : null;
    }
    /** A square picture of 16..128 pixels as {size, argb...}, or null. */
    static int[] readImage(Path pack, ZipFile zip, String path) throws Exception {
        BufferedImage im;
        if (zip != null) { var e = zip.getEntry(path); if (e == null) return null; try (var in = zip.getInputStream(e)) { im = javax.imageio.ImageIO.read(in); } }
        else { Path f = pack.resolve(path); if (!Files.isRegularFile(f)) return null; im = javax.imageio.ImageIO.read(f.toFile()); }
        return pixels(im);
    }
    /** {size, argb...} from an image (pure): square, 16..128 px; else null. */
    public static int[] pixels(BufferedImage im) {
        if (im == null || im.getWidth() != im.getHeight() || im.getWidth() < 16 || im.getWidth() > 128) return null;
        int s = im.getWidth(); int[] o = new int[1 + s * s]; o[0] = s;
        for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) o[1 + y * s + x] = im.getRGB(x, y);
        return o;
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------
    /** The rule for a slot's item, if any. */
    public static Rule forSlot(int id, int tag) {
        if (RULES.isEmpty() || id == 0) return null;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id & 0xFFFF);
        return match(RULES, id & 0xFFFF, d == null ? String.valueOf(id) : d.key, MarshintineItemNames.of(tag), MarshintineEnchants.any(tag));
    }
    /** Draws a slot's own picture over its usual icon when a pack names one. */
    public static void slotIcon(BetaMenuSystem menu, int x, int y, int sz, int id, int tag) {
        Rule r = forSlot(id, tag);
        if (r == null) return;
        int tex = texture(r.pack() + "/" + r.texture());
        if (tex == 0) return;
        glDisable(GL_TEXTURE_2D); glColor3f(0.08f, 0.06f, 0.10f); menu.fillRect(x - 1, y - 1, sz + 2, sz + 2);   // cover the usual icon
        glEnable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glBindTexture(GL_TEXTURE_2D, tex); glColor4f(1f, 1f, 1f, 1f);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(x, y); glTexCoord2f(1, 0); glVertex2f(x + sz, y);
        glTexCoord2f(1, 1); glVertex2f(x + sz, y + sz); glTexCoord2f(0, 1); glVertex2f(x, y + sz);
        glEnd();
        glDisable(GL_TEXTURE_2D);
    }
    static int texture(String key) {
        synchronized (GL_TEX) {
            for (int t : pendingDelete) glDeleteTextures(t); pendingDelete.clear();
            Integer t = GL_TEX.get(key);
            if (t != null) return t;
            int[] px = PIXELS.get(key);
            if (px == null) return 0;
            int s = px[0]; java.nio.ByteBuffer b = org.lwjgl.BufferUtils.createByteBuffer(s * s * 4);
            for (int i = 0; i < s * s; i++) { int c = px[1 + i]; b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24)); }
            b.flip();
            int id = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, s, s, 0, GL_RGBA, GL_UNSIGNED_BYTE, b);
            GL_TEX.put(key, id);
            return id;
        }
    }
    public static List<Rule> rules() { return Collections.unmodifiableList(RULES); }
}
