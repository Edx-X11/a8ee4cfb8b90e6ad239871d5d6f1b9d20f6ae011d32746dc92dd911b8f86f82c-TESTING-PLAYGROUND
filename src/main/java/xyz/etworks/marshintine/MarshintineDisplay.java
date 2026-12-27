package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * Display blocks (Alpha v0.1.13): item frames, weapon racks and armor stands.
 *
 * <p>What each one holds lives here, keyed by the block's coordinates, and is saved in world.dat (trailing DISP tag)
 * and shared with co-op guests. Keys: {@code f:x,y,z} a frame {item, turn 0..7, tag}; {@code r:x,y,z} a rack
 * {item, item}; {@code s:x,y,z} an armor stand (at its foot) {helmet, chest, legs, boots, pose 0..3, yaw}.</p>
 *
 * <p>Frames holding Parchment Maps that sit side by side on the same wall join into one mural: each frame shows its
 * own part of a map of the land round the mural. Models are drawn from coloured boxes and the item art: original.</p>
 */
public final class MarshintineDisplay {
    public final Map<String, int[]> data = new ConcurrentHashMap<>();
    /** Called when an entry changes (co-op sends it on). Key, value (null = removed). */
    public interface Listener { void changed(String key, int[] value); }
    public Listener listener;

    static String key(char kind, int x, int y, int z) {   /* v0.1.124: frames, racks and stands outside the Highlands carry their world ("d<world>|f:x,y,z") */
        String k = kind + ":" + x + "," + y + "," + z;
        int d = MarshintineStorage.dimension;
        if (d == 0) return k;
        String dk = "d" + d + "|" + k;
        Map<String, int[]> m = live;
        if (MarshintineStorage.legacyKeys && m != null && !m.containsKey(dk)) { int[] v = m.remove(k); if (v != null) m.put(dk, v); }   /* an older save's display, taken over by the world it's used in */
        return dk;
    }
    static Map<String, int[]> live;
    { live = data; }

    /** v0.1.124: the world a display key belongs to, and the key without it. */
    static int keyWorld(String k) { if (k == null || !k.startsWith("d")) return 0; int b = k.indexOf('|'); try { return b > 1 ? Integer.parseInt(k.substring(1, b)) : 0; } catch (NumberFormatException e) { return 0; } }
    static String bare(String k) { int b = k == null ? -1 : k.indexOf('|'); return b < 0 ? k : k.substring(b + 1); }
    static final int MAP = 205;

    void put(String k, int[] v) { if (v == null) data.remove(k); else data.put(k, v); if (listener != null) listener.changed(k, v); }

    public void clear() { data.clear(); murals.clear(); }

    // ---- what fits where --------------------------------------------------------------------------------
    /** Broadswords, the Sea Harpoon and pickaxes hang on a weapon rack. */
    public static boolean rackable(int id) {
        if (id >= 266 && id <= 270) return true;
        MarshintineItemRegistry.ItemDef d = id > 0 ? MarshintineItemRegistry.get(id) : null;
        return d != null && d.key != null && (d.key.endsWith("pickaxe") || d.key.endsWith("broadsword") || d.key.endsWith("harpoon"));
    }

    // ---- placing and using ----------------------------------------------------------------------------------
    /** v0.1.153: a banner's entry {design tag, facing in degrees, 1 on a wall}. Standing ones face the player; wall ones face out of the wall. */
    void placeBanner(int x, int y, int z, int tag, boolean wall, float yaw, int dx, int dz) {
        int deg = wall ? Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz))), 360) : Math.floorMod((int) Math.round(Math.round(yaw / 22.5f) * 22.5) + 180, 360);
        put(key('b', x, y, z), new int[]{tag, deg, wall ? 1 : 0});
    }
    static int bannerFootY(int meta, int y) { return meta == MarshintineDecor.SHAPE_BANNER_TOP ? y - 1 : y; }

    void placeStand(int x, int y, int z, float yaw) {
        int deg = Math.floorMod(Math.round(yaw / 45f) * 45 + 180, 360);   // it faces the player who placed it
        put(key('s', x, y, z), new int[]{0, 0, 0, 0, 0, deg});
    }

    /**
     * v0.1.152: a stand's entry with room for its armour's tags: {helmet, chest, legs, boots, pose, facing, and the four
     * pieces' tags}. Older saves stored only the first six; they gain the rest (empty).
     */
    static int[] standOf(int[] v) {
        int[] out = new int[10];
        if (v != null) System.arraycopy(v, 0, out, 0, Math.min(v.length, 10));
        return out;
    }

    /** Foot of the armor stand at (x, y, z) (the top half points down to it). */
    static int standFootY(int meta, int y) { return meta == MarshintineDecor.SHAPE_STAND_TOP ? y - 1 : y; }

    /**
     * Right-click on a display block. Returns true when handled. {@code held} is the item in hand (0 for none); the
     * returned array tells the caller what to do with the hand: {consume 1?, give item, give count} (null = nothing).
     */
    public int[] use(int id, int meta, int x, int y, int z, int held, int heldTag, boolean sneak) {
        int kind = MarshintineDecor.mountKind(id, meta);
        if (kind == MarshintineDecor.MOUNT_FRAME) {
            String k = key('f', x, y, z); int[] v = data.get(k);
            if ((v == null || v[0] == 0) && held != 0) { put(k, new int[]{held, 0, heldTag}); return new int[]{1, 0, 0}; }
            if (v != null && v[0] != 0) {
                if (sneak) { put(k, null); return new int[]{0, v[0], 1, v[2]}; }   // sneak-right-click takes it back
                put(k, new int[]{v[0], (v[1] + 1) & 7, v[2]}); return new int[]{0, 0, 0};
            }
            return new int[]{0, 0, 0};
        }
        if (kind == MarshintineDecor.MOUNT_RACK) {
            String k = key('r', x, y, z); int[] v = data.getOrDefault(k, new int[2]).clone();
            if (held != 0 && rackable(held)) {
                int slot = v[0] == 0 ? 0 : v[1] == 0 ? 1 : -1;
                if (slot < 0) return new int[]{0, 0, 0};
                v[slot] = held; put(k, v); return new int[]{1, 0, 0};
            }
            if (held == 0) {
                int slot = v[1] != 0 ? 1 : v[0] != 0 ? 0 : -1;
                if (slot < 0) return new int[]{0, 0, 0};
                int got = v[slot]; v[slot] = 0; put(k, v[0] == 0 && v[1] == 0 ? null : v); return new int[]{0, got, 1};
            }
            return new int[]{0, 0, 0};
        }
        if ((id & 0xFF) == MarshintineDecor.SHAPE_HOST && (meta == MarshintineDecor.SHAPE_STAND_FOOT || meta == MarshintineDecor.SHAPE_STAND_TOP)) {
            int fy = standFootY(meta, y);
            String k = key('s', x, fy, z); int[] v = standOf(data.get(k));
            if (sneak && held == 0) { v[4] = (v[4] + 1) & 3; put(k, v); return new int[]{0, 0, 0}; }
            int slot = held != 0 ? MarshintineCombatGear.slotOf(held) : -1;
            if (slot >= 0) {   // dress it, handing back what it wore (v0.1.152: with the tags: enchantments, curses, colour)
                int old = v[slot], oldTag = v[6 + slot]; v[slot] = held; v[6 + slot] = heldTag; put(k, v);
                return new int[]{1, old, old != 0 ? 1 : 0, oldTag};
            }
            if (held == 0) {   // undress it, head first
                for (int s = 0; s < 4; s++) if (v[s] != 0) { int got = v[s], tag = v[6 + s]; v[s] = 0; v[6 + s] = 0; put(k, v); return new int[]{0, got, 1, tag}; }
            }
            return new int[]{0, 0, 0};
        }
        return null;
    }

    /** What a broken display block lets fall: {itemId, count, tag}... Also forgets its entry. */
    public List<int[]> broken(int id, int meta, int x, int y, int z) {
        List<int[]> out = new ArrayList<>();
        if (MarshintineDecor.isBanner(id, meta)) {   /* v0.1.153 the banner comes back with its design */
            String k = key('b', x, bannerFootY(meta, y), z); int[] v = data.get(k);
            out.add(new int[]{MarshintineBanners.BANNER, 1, v == null ? 0 : v[0]});
            put(k, null);
            return out;
        }
        int kind = MarshintineDecor.mountKind(id, meta);
        if (kind == MarshintineDecor.MOUNT_FRAME) { int[] v = data.get(key('f', x, y, z)); if (v != null && v[0] != 0) out.add(new int[]{v[0], 1, v[2]}); put(key('f', x, y, z), null); }
        if (kind == MarshintineDecor.MOUNT_RACK) { int[] v = data.get(key('r', x, y, z)); if (v != null) for (int i = 0; i < 2; i++) if (v[i] != 0) out.add(new int[]{v[i], 1, 0}); put(key('r', x, y, z), null); }
        if ((id & 0xFF) == MarshintineDecor.SHAPE_HOST && (meta == MarshintineDecor.SHAPE_STAND_FOOT || meta == MarshintineDecor.SHAPE_STAND_TOP)) {
            String k = key('s', x, standFootY(meta, y), z); int[] v = data.get(k);
            if (v != null) for (int i = 0; i < 4; i++) if (v[i] != 0) out.add(new int[]{v[i], 1, v.length > 6 + i ? v[6 + i] : 0});   /* v0.1.152 with their tags */
            put(k, null);
        }
        return out;
    }

    // ---- saving --------------------------------------------------------------------------------------------
    public static void write(java.io.DataOutputStream out, Map<String, int[]> d) throws java.io.IOException {
        out.writeInt(d.size());
        for (Map.Entry<String, int[]> e : d.entrySet()) { out.writeUTF(e.getKey()); out.writeByte(e.getValue().length); for (int v : e.getValue()) out.writeInt(v); }
    }

    public static void read(java.io.DataInputStream in, Map<String, int[]> d) throws java.io.IOException {
        int n = in.readInt();
        for (int i = 0; i < n && in.available() >= 3; i++) {
            String k = in.readUTF(); int len = in.readUnsignedByte(); int[] v = new int[len];
            for (int j = 0; j < len; j++) v[j] = in.readInt();
            String bk = bare(k); if (bk.length() > 2 && "frsb".indexOf(bk.charAt(0)) >= 0 && bk.charAt(1) == ':') d.put(k, v);   /* v0.1.153 banners ('b'); worlds' keys too */
        }
    }

    // ---- map murals -------------------------------------------------------------------------------------------
    /** A frame's part of a mural: {columns, rows, column, row} (1, 1, 0, 0 for a map on its own). Pure, for the tests. */
    public static int[] muralCell(Map<String, int[]> d, InfiniteChunkWorld w, int x, int y, int z, int side) {
        // walk along the wall (the axis across the side's direction) and up/down while neighbours also hold maps
        int ax = side == 0 || side == 2 ? 1 : 0, az = side == 1 || side == 3 ? 1 : 0;
        if (side > 3) { ax = 1; az = 0; }
        int left = 0, right = 0, down = 0, up = 0;
        while (holdsMap(d, w, x - ax * (left + 1), y, z - az * (left + 1), side)) left++;
        while (holdsMap(d, w, x + ax * (right + 1), y, z + az * (right + 1), side)) right++;
        while (holdsMap(d, w, x, y - (down + 1), z, side)) down++;
        while (holdsMap(d, w, x, y + up + 1, z, side)) up++;
        int cols = left + right + 1, rows = up + down + 1;
        int col = left, row = up;
        if (side == 0 || side == 1) col = right;   // as seen from in front of the wall, so the mural reads left to right
        if (side > 3) { rows = 1; row = 0; }
        return new int[]{cols, rows, col, row};
    }

    static boolean holdsMap(Map<String, int[]> d, InfiniteChunkWorld w, int x, int y, int z, int side) {
        int[] v = d.get(key('f', x, y, z));
        if (v == null || v[0] != MAP || w == null) return v != null && v[0] == MAP && w == null;
        int id = w.getBlockIfLoaded(x, y, z) & 0xFF, m = w.getMeta(x, y, z);
        return MarshintineDecor.mountKind(id, m) == MarshintineDecor.MOUNT_FRAME && MarshintineDecor.mountSide(m) == side;
    }

    final Map<String, int[]> murals = new HashMap<>();   // mural origin -> {texture, revision}

    // ---- drawing ---------------------------------------------------------------------------------------------
    interface ItemDrawer { void draw(int id, float light, double x, double z); }

    void render(MarshintineGameApp app, double px, double py, double pz, float day, double time) {
        if (data.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        float light = Math.max(0.55f, day);
        for (Map.Entry<String, int[]> e : data.entrySet()) {
            if (keyWorld(e.getKey()) != MarshintineStorage.dimension) continue;   /* v0.1.124: another world's display */
            String k = bare(e.getKey()); int[] v = e.getValue();
            int c1 = k.indexOf(','), c2 = k.indexOf(',', c1 + 1);
            int x, y, z;
            try { x = Integer.parseInt(k.substring(2, c1)); y = Integer.parseInt(k.substring(c1 + 1, c2)); z = Integer.parseInt(k.substring(c2 + 1)); } catch (Exception ex) { continue; }
            if (Math.abs(x - px) > 64 || Math.abs(z - pz) > 64 || Math.abs(y - py) > 48) continue;
            int id = app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF, meta = app.chunkWorld.getMeta(x, y, z);
            char kind = k.charAt(0);
            if (kind == 'f' && MarshintineDecor.mountKind(id, meta) == MarshintineDecor.MOUNT_FRAME && v[0] != 0) drawFrameItem(app, x, y, z, MarshintineDecor.mountSide(meta), v, light);
            else if (kind == 'r' && MarshintineDecor.mountKind(id, meta) == MarshintineDecor.MOUNT_RACK) drawRack(app, x, y, z, MarshintineDecor.mountSide(meta), v, light);
            else if (kind == 's' && id == MarshintineDecor.SHAPE_HOST && meta == MarshintineDecor.SHAPE_STAND_FOOT) drawStand(x, y, z, v, light);
            else if (kind == 'b' && id == MarshintineDecor.SHAPE_HOST && (meta == MarshintineDecor.SHAPE_BANNER_FOOT || meta == MarshintineDecor.SHAPE_WALL_BANNER)) { if (v.length > 2 && v[2] == 2) MarshintineBanners.drawFlag(x, y, z, v[0], v.length > 1 ? v[1] : 0, light, time); else MarshintineBanners.draw(x, y, z, v[0], v.length > 2 && v[2] == 1, v.length > 1 ? v[1] : 0, light, time); }   /* v0.1.153 */
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /** Rotates the GL frame so +Z points out of the wall a mount hangs on, origin at the board's face centre. */
    static void faceOut(int x, int y, int z, int side, float lift) {
        glTranslated(x + 0.5, y + 0.5, z + 0.5);
        switch (side) {
            case 0 -> { glTranslatef(0, 0, -0.5f + lift); }
            case 1 -> { glRotatef(-90, 0, 1, 0); glTranslatef(0, 0, -0.5f + lift); }
            case 2 -> { glRotatef(180, 0, 1, 0); glTranslatef(0, 0, -0.5f + lift); }
            case 3 -> { glRotatef(90, 0, 1, 0); glTranslatef(0, 0, -0.5f + lift); }
            case 4 -> { glRotatef(-90, 1, 0, 0); glTranslatef(0, 0, -0.5f + lift); }
            default -> { glRotatef(90, 1, 0, 0); glTranslatef(0, 0, -0.5f + lift); }
        }
    }

    void drawFrameItem(MarshintineGameApp app, int x, int y, int z, int side, int[] v, float light) {
        glPushMatrix();
        faceOut(x, y, z, side, 0.075f);
        if (v[0] == MAP && app.mapData != null) {
            int[] cell = muralCell(data, app.chunkWorld, x, y, z, side);
            int tex = muralTexture(app, x, y, z, side, cell);
            if (tex != 0) {
                glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, tex); glColor3f(light, light, light);
                float u0 = cell[2] / (float) cell[0], u1 = (cell[2] + 1) / (float) cell[0], t0 = cell[3] / (float) cell[1], t1 = (cell[3] + 1) / (float) cell[1];
                float s = cell[0] == 1 && cell[1] == 1 ? 0.40f : 0.5f;   // murals run edge to edge
                glBegin(GL_QUADS);
                glTexCoord2f(u0, t1); glVertex3f(-s, -s, 0); glTexCoord2f(u1, t1); glVertex3f(s, -s, 0);
                glTexCoord2f(u1, t0); glVertex3f(s, s, 0); glTexCoord2f(u0, t0); glVertex3f(-s, s, 0);
                glEnd();
                glPopMatrix();
                return;
            }
        }
        glRotatef(v[1] * 45f, 0, 0, 1);
        glScalef(0.62f, 0.62f, 0.62f);
        drawItem(app, v[0], light, x, z);
        glPopMatrix();
    }

    int muralTexture(MarshintineGameApp app, int x, int y, int z, int side, int[] cell) {
        // the mural's origin cell names it; its texture shows the land round the mural, re-rendered when the map changes
        int ax = side == 0 || side == 2 ? 1 : 0, az = side == 1 || side == 3 ? 1 : 0;
        int along = (side == 0 || side == 1) ? -(cell[0] - 1 - cell[2]) : -cell[2];
        int ox = x + ax * along, oz = z + az * along, oy = y + cell[3];
        String mk = side + ":" + ox + "," + oy + "," + oz + ":" + cell[0] + "x" + cell[1];
        int[] m = murals.get(mk);
        if (m != null && m[1] == app.mapData.revision) return m[0];
        int size = 64 * Math.max(cell[0], cell[1]);
        size = Math.min(512, Math.max(64, Integer.highestOneBit(size * 2 - 1)));
        int[] p = app.mapData.render(ox + ax * cell[0] / 2, oz + az * cell[0] / 2, size, 0xFFE6D8B4);
        int tex = m != null ? m[0] : glGenTextures();
        java.nio.ByteBuffer buf = org.lwjgl.system.MemoryUtil.memAlloc(size * size * 4);
        for (int c : p) buf.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) 255);
        buf.flip();
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size, size, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        org.lwjgl.system.MemoryUtil.memFree(buf);
        if (murals.size() > 16) { for (int[] old : murals.values()) glDeleteTextures(old[0]); murals.clear(); }
        murals.put(mk, new int[]{tex, app.mapData.revision});
        return tex;
    }

    void drawItem(MarshintineGameApp app, int id, float light, double x, double z) {
        app.drawItemModel(id, light, x, z);
    }

    void drawRack(MarshintineGameApp app, int x, int y, int z, int side, int[] v, float light) {
        for (int i = 0; i < 2; i++) {
            if (v[i] == 0) continue;
            glPushMatrix();
            faceOut(x, y, z, side, 0.11f);
            glTranslatef(i == 0 ? -0.22f : 0.22f, 0.05f, 0);
            glRotatef(i == 0 ? 45f : -45f + 90f, 0, 0, 1);
            glScalef(0.78f, 0.78f, 0.78f);
            drawItem(app, v[i], light, x, z);
            glPopMatrix();
        }
    }

    /** Armour colour for a mannequin piece, by the item's material. */
    static float[] armourColour(int id, int tag) {   /* v0.1.152: dyed leather shows its colour */
        if (MarshintineCurses.isLeather(id) && MarshintineCurses.dyed(tag)) { int c = MarshintineCurses.colourOf(tag); return new float[]{(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }
        return armourColour(id);
    }
    static float[] armourColour(int id) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        String k = d == null || d.key == null ? "" : d.key;
        if (k.startsWith("leather")) return new float[]{0.55f, 0.34f, 0.18f};
        if (k.contains("corundum")) return new float[]{0.35f, 0.62f, 0.86f};
        if (k.contains("rose_gold") || k.contains("gold") || k.contains("lantern")) return new float[]{0.90f, 0.70f, 0.24f};
        if (k.contains("rose")) return new float[]{0.92f, 0.48f, 0.68f};
        if (k.contains("wool")) return new float[]{0.62f, 0.48f, 0.74f};
        return new float[]{0.74f, 0.76f, 0.80f};   // cobalt iron and slate
    }

    /** The four poses: {left arm, right arm, head tilt, lean} in degrees. */
    static final float[][] POSES = {{0, 0, 0, 0}, {-70, 20, 8, 0}, {-150, -150, -10, 0}, {30, -60, 15, 6}};

    static int tagOf(int[] v, int slot) { return v.length > 6 + slot ? v[6 + slot] : 0; }

    /** v0.1.153: an armour stand in Minecraft's proportions (two blocks of figure on a slate plate), wearing armour in Minecraft's shapes. */
    void drawStand(int x, int y, int z, int[] v, float light) {
        final float U = 1f / 16f;
        glPushMatrix();
        glTranslated(x + 0.5, y, z + 0.5);
        glRotatef(-v[5], 0, 1, 0);
        glDisable(GL_TEXTURE_2D);
        float[] pose = POSES[v[4] & 3];
        float w = light;
        int[] ids = {v[0], v[1], v[2], v[3]}, tg = {tagOf(v, 0), tagOf(v, 1), tagOf(v, 2), tagOf(v, 3)};
        glColor3f(0.42f * w, 0.44f * w, 0.48f * w); MarshintineAltarBooks.box(-6 * U, 0f, -6 * U, 6 * U, U, 6 * U);   // slate base plate, 12 px
        glTranslatef(0, U, 0);   // the figure stands on the plate
        glRotatef(pose[3], 1, 0, 0);
        float wr = 0.62f * w, wg = 0.42f * w, wb = 0.24f * w;
        glColor3f(wr, wg, wb);
        MarshintineAltarBooks.box(-4 * U, 12 * U, -U, 4 * U, 14 * U, U);         // hip bar
        MarshintineAltarBooks.box(-3 * U, 14 * U, -U, -U, 21 * U, U);            // two body sticks
        MarshintineAltarBooks.box(U, 14 * U, -U, 3 * U, 21 * U, U);
        MarshintineAltarBooks.box(-6 * U, 21 * U, -1.5f * U, 6 * U, 24 * U, 1.5f * U);   // shoulder plank, 12 px
        glPushMatrix(); glTranslatef(0, 24 * U, 0); glRotatef(pose[2], 1, 0, 0);
        glColor3f(wr, wg, wb); MarshintineAltarBooks.box(-U, 0f, -U, U, 7 * U, U);   // neck stick
        MarshintineArmourModel.head(ids, tg, w);
        glPopMatrix();
        MarshintineArmourModel.body(ids, tg, w);
        for (int side = -1; side <= 1; side += 2) {   // arms hang from the shoulders
            glPushMatrix(); glTranslatef(side * 6 * U, 22 * U, 0); glRotatef(side < 0 ? pose[1] : pose[0], 1, 0, 0);
            glColor3f(wr, wg, wb); MarshintineAltarBooks.box(-U, -0.70f, -U, U, 0.05f, U);
            MarshintineArmourModel.arm(ids, tg, w, 0.25f);
            glPopMatrix();
        }
        for (int side = -1; side <= 1; side += 2) {   // legs from the hips
            glPushMatrix(); glTranslatef(side * 2 * U, 12 * U, 0);
            glColor3f(wr, wg, wb); MarshintineAltarBooks.box(-U, -11 * U, -U, U, 0f, U);
            MarshintineArmourModel.leg(ids, tg, w);
            glPopMatrix();
        }
        glPopMatrix();
        glDisable(GL_TEXTURE_2D);
    }
}
