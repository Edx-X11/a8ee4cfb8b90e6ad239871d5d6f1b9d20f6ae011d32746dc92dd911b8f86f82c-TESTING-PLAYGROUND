package xyz.etworks.marshintine;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.160 Highland Masonry in play: the chisels, the Bit Pouch, the Masonry Template, placing shaped blocks, opening
 * the benches and what a carved block gives back when broken. The data and the shapes are {@link MarshintineMasonry}.
 */
public final class MarshintineMasonryPlay {
    private MarshintineMasonryPlay() {}

    static long lostNoticeAt;

    /** The eye ray {ox, oy, oz, dx, dy, dz}. */
    static double[] ray(MarshintineGameApp app) {
        double yR = Math.toRadians(app.yaw), pR = Math.toRadians(app.pitch);
        return new double[]{app.px, app.py + app.eyeHeight(), app.pz, Math.sin(yR) * Math.cos(pR), -Math.sin(pR), -Math.cos(yR) * Math.cos(pR)};
    }

    /** Marks a cell's chunk (and a neighbour across an edge) to be drawn again. */
    public static void remesh(InfiniteChunkWorld w, int x, int z) {
        if (w == null) return;
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        for (int[] d : new int[][]{{0, 0}, {-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            if (d[0] != 0 && Math.floorMod(x, 16) != (d[0] < 0 ? 0 : 15)) continue;
            if (d[1] != 0 && Math.floorMod(z, 16) != (d[1] < 0 ? 0 : 15)) continue;
            InfiniteChunkWorld.Chunk c = w.chunks.get(InfiniteChunkWorld.key(cx + d[0], cz + d[1]));
            if (c != null) c.dirty = true;
        }
    }

    /** Right-click with a masonry tool, or on a bench. True when it did something. */
    public static boolean rightClick(MarshintineGameApp app, boolean sneak) {
        if (app.menu.invCounts[app.selectedSlot] <= 0 && app.targetBlock == null) return false;
        int held = app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] : 0;
        int tag = app.menu.invTags[app.selectedSlot];
        int[] t = app.targetBlock;
        // the benches open for anything but our own tools (sneak to place against them)
        if (t != null && !sneak && !isTool(held)) {
            int id = app.chunkWorld.getBlock(t[0], t[1], t[2]) & 0xFF, meta = app.chunkWorld.getMeta(t[0], t[1], t[2]);
            if (MarshintineMasonry.isBench(id, meta)) { openBench(app, MarshintineMasonry.isJoinerBench(id, meta) ? 1 : 0); return true; }
        }
        if (held == MarshintineMasonry.MASON_CHISEL || held == MarshintineMasonry.FINE_CHISEL || held == MarshintineMasonry.MASON_HAMMER) return chisel(app, held, tag, sneak);
        if (held == MarshintineMasonry.BIT_POUCH) return pouch(app, tag, sneak);
        if (held == MarshintineMasonry.TEMPLATE) return template(app, tag, sneak);
        if (held == MarshintineMasonry.SHAPED) return placeShaped(app, tag);
        return false;
    }
    static boolean isTool(int id) { return id == MarshintineMasonry.MASON_HAMMER || id == MarshintineMasonry.MASON_CHISEL || id == MarshintineMasonry.FINE_CHISEL || id == MarshintineMasonry.BIT_POUCH || id == MarshintineMasonry.TEMPLATE || id == MarshintineMasonry.SHAPED; }

    static void openBench(MarshintineGameApp app, int kind) {
        app.menu.benchKind = kind; app.menu.benchShape = -1;
        app.menu.screen = BetaMenuSystem.Screen.MASON_UI; app.cursorLocked = false;
        glfwSetInputMode(app.windowHandle, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true;
        SoundEngine.playBlock((byte) (kind == 1 ? 10 : 3), false);
    }

    /** The carve at a target cell, or a whole one of its block (null when it cannot be carved). */
    static MarshintineMasonry.Carve carveAt(MarshintineGameApp app, int[] t, int res) {
        int id = app.chunkWorld.getBlock(t[0], t[1], t[2]) & 0xFF, meta = app.chunkWorld.getMeta(t[0], t[1], t[2]);
        if (flatHere(app, t)) return null;   /* v0.1.172: flattened blocks and their shapes take no chisel yet */
        if (MarshintineMasonry.isCarved(id, meta)) {
            MarshintineMasonry.Carve c = MarshintineMasonry.get(t[0], t[1], t[2]);
            return c != null ? c : MarshintineMasonry.full(3, 0, res);   // a carved block whose record went missing carves as slate
        }
        if (!MarshintineMasonry.carvable(id, meta)) return null;
        return MarshintineMasonry.full(id, meta, res);
    }

    /** Writes a carve to a cell (null clears it to air), as one change shared with co-op. */
    static void write(MarshintineGameApp app, int x, int y, int z, MarshintineMasonry.Carve c) {
        boolean wasCarved = MarshintineMasonry.isCarved(app.chunkWorld.getBlock(x, y, z), app.chunkWorld.getMeta(x, y, z));
        if (c == null) {
            MarshintineMasonry.put(x, y, z, null);
            app.chunkWorld.setBlock(x, y, z, 0); app.net.sendBlock(x, y, z, 0);
            return;
        }
        if (c.full() && MarshintineMasonry.shapeOf(c.shape) < 0) {   // whole again: back to the plain block
            MarshintineMasonry.put(x, y, z, null);
            app.chunkWorld.setBlock(x, y, z, c.mat, c.matMeta); app.net.sendBlock(x, y, z, c.mat);
            return;
        }
        MarshintineMasonry.put(x, y, z, c);
        if (!wasCarved) { app.chunkWorld.setBlock(x, y, z, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED); app.net.sendBlock(x, y, z, MarshintineMasonry.HOST); }
        else remesh(app.chunkWorld, x, z);
    }

    // ---- the chisels ----------------------------------------------------------------------------------------------------
    static boolean chisel(MarshintineGameApp app, int held, int tag, boolean sneak) {
        int[] t = app.targetBlock;
        String tool = held == MarshintineMasonry.FINE_CHISEL ? "FINE-POINT CHISEL" : held == MarshintineMasonry.MASON_HAMMER ? "MASON'S HAMMER" : "MASON'S CHISEL";
        if (t == null) {
            if (!sneak) return false;
            int mode = (MarshintineMasonry.modeOf(tag) + 1) % 3;
            app.menu.invTags[app.selectedSlot] = (tag & ~3) | mode;
            app.chat.addMessage("THE " + tool + " NOW TAKES " + MarshintineMasonry.MODES[mode]);
            SoundEngine.playUiClick(); return true;
        }
        int res = grainFor(app, held, t);
        MarshintineMasonry.Carve c = carveAt(app, t, res);
        if (c == null) return false;
        boolean fresh = !MarshintineMasonry.isCarved(app.chunkWorld.getBlock(t[0], t[1], t[2]), app.chunkWorld.getMeta(t[0], t[1], t[2]));
        if (fresh && !MarshintineMasonry.roomAt(t[0], t[2])) { app.chat.addMessage("THIS CHUNK HOLDS AS MANY CARVED BLOCKS AS IT CAN (" + MarshintineMasonry.CHUNK_LIMIT + ")"); return true; }
        int mode = MarshintineMasonry.modeOf(tag);
        if (res == 16 && c.res == 8) c = MarshintineMasonry.fine(c);
        if (res == 8 && c.res == 16 && mode == 0) mode = 1;   // an eighth-part cut from a fine carving takes its eight sixteenth-parts
        double[] r = ray(app);
        int[] hit = MarshintineMasonry.aim(c, c.res, t[0], t[1], t[2], r[0], r[1], r[2], r[3], r[4], r[5]);
        if (hit == null) return true;
        Object[] cut = MarshintineMasonry.cut(c, hit[0], hit[1], hit[2], hit[3], mode);
        int took = (Integer) cut[1];
        if (took == 0) return true;
        write(app, t[0], t[1], t[2], (MarshintineMasonry.Carve) cut[0]);
        stash(app, c.mat, c.matMeta, took * (MarshintineMasonry.UNITS / (c.res * c.res * c.res)));
        SoundEngine.playBlock(c.mat, false); app.swingTimer = 1f;
        if (fresh) MarshintineScripting.fire("block_carved", java.util.Map.<String, Object>of("x", t[0], "y", t[1], "z", t[2]));
        return true;
    }

    /** The grain a tool works at: the fine chisel sixteenths, the Mason's Chisel eighths, the hammer the carving's own (eighths on a whole block). */
    static int grainFor(MarshintineGameApp app, int held, int[] t) {
        if (held == MarshintineMasonry.FINE_CHISEL) return 16;
        if (held == MarshintineMasonry.MASON_HAMMER && MarshintineMasonry.isCarved(app.chunkWorld.getBlock(t[0], t[1], t[2]), app.chunkWorld.getMeta(t[0], t[1], t[2]))) {
            MarshintineMasonry.Carve c = MarshintineMasonry.get(t[0], t[1], t[2]);
            if (c != null) return c.res;
        }
        return 8;
    }

    static boolean hammerWasDown;
    /**
     * v0.1.162 the Mason's Hammer: each strike (the attack button) knocks off exactly the part you aim at, the outline
     * showing it first. The hammer never digs. Called every frame; true while the hammer is in hand (so digging waits).
     */
    public static boolean hammerFrame(MarshintineGameApp app, boolean attackDown) {
        boolean holding = app.menu.invCounts[app.selectedSlot] > 0 && app.menu.invIds[app.selectedSlot] == MarshintineMasonry.MASON_HAMMER;
        boolean strike = holding && attackDown && !hammerWasDown;
        hammerWasDown = attackDown;
        if (strike && app.targetBlock != null) {
            if (!chisel(app, MarshintineMasonry.MASON_HAMMER, app.menu.invTags[app.selectedSlot], false)) { app.swingTimer = 1f; SoundEngine.playUiClick(); }
        }
        return holding;
    }

    /**
     * v0.1.162 the outline of exactly what a tool will do, drawn before you use it: the parts a chisel or the hammer will
     * cut, or where the Bit Pouch will set a part. Called while drawing the world (lines, world coordinates).
     */
    public static void drawPreview(MarshintineGameApp app) {
        int[] t = app.targetBlock;
        if (t == null || app.menu.invCounts[app.selectedSlot] <= 0) return;
        int held = app.menu.invIds[app.selectedSlot], tag = app.menu.invTags[app.selectedSlot];
        boolean cutter = held == MarshintineMasonry.MASON_CHISEL || held == MarshintineMasonry.FINE_CHISEL || held == MarshintineMasonry.MASON_HAMMER;
        if (!cutter && held != MarshintineMasonry.BIT_POUCH) return;
        int id = app.chunkWorld.getBlock(t[0], t[1], t[2]) & 0xFF, meta = app.chunkWorld.getMeta(t[0], t[1], t[2]);
        boolean carved = MarshintineMasonry.isCarved(id, meta);
        if (flatHere(app, t)) { app.chat.addMessage("GLASS, COPPER AND THE NEWER STONE CAN BE SHAPED AT A MASON'S BENCH, BUT NOT CHISELLED YET"); return; }   /* v0.1.172 */
        if (!carved && !MarshintineMasonry.carvable(id, meta)) return;
        double[] r = ray(app);
        float[] box;
        if (cutter) {
            int res = grainFor(app, held, t);
            MarshintineMasonry.Carve c = carved ? MarshintineMasonry.get(t[0], t[1], t[2]) : null;
            int work = res;
            if (c != null && c.res > res) work = c.res;
            MarshintineMasonry.Carve aimAt = c == null ? null : (c.res < work ? MarshintineMasonry.fine(c) : c);
            int mode = MarshintineMasonry.modeOf(tag);
            if (res == 8 && work == 16 && mode == 0) mode = 1;
            int[] hit = MarshintineMasonry.aim(aimAt, work, t[0], t[1], t[2], r[0], r[1], r[2], r[3], r[4], r[5]);
            if (hit == null) return;
            int[] b = MarshintineMasonry.cutBounds(work, hit[0], hit[1], hit[2], hit[3], mode);
            float k = 1f / work;
            box = new float[]{t[0] + b[0] * k, t[1] + b[1] * k, t[2] + b[2] * k, t[0] + b[3] * k, t[1] + b[4] * k, t[2] + b[5] * k};
            glColor3f(1.00f, 0.86f, 0.40f);
        } else {
            if (MarshintineMasonry.pouchUnits(tag) <= 0) return;
            MarshintineMasonry.Carve here = carved ? MarshintineMasonry.get(t[0], t[1], t[2]) : null;
            int res = here != null ? here.res : 8;
            int[] hit = MarshintineMasonry.aim(here, res, t[0], t[1], t[2], r[0], r[1], r[2], r[3], r[4], r[5]);
            if (hit == null) return;
            int[] n = step(hit[3]);
            float k = 1f / res;
            float px = t[0] + (hit[0] + n[0]) * k, py = t[1] + (hit[1] + n[1]) * k, pz = t[2] + (hit[2] + n[2]) * k;
            box = new float[]{px, py, pz, px + k, py + k, pz + k};
            glColor3f(0.55f, 0.92f, 1.00f);
        }
        float e = 0.004f;
        float x0 = box[0] - e, y0 = box[1] - e, z0 = box[2] - e, x1 = box[3] + e, y1 = box[4] + e, z1 = box[5] + e;
        glLineWidth(2.5f);
        glBegin(GL_LINES);
        glVertex3f(x0,y0,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y0,z1); glVertex3f(x1,y0,z1); glVertex3f(x0,y0,z1); glVertex3f(x0,y0,z1); glVertex3f(x0,y0,z0);
        glVertex3f(x0,y1,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y1,z1); glVertex3f(x1,y1,z1); glVertex3f(x0,y1,z1); glVertex3f(x0,y1,z1); glVertex3f(x0,y1,z0);
        glVertex3f(x0,y0,z0); glVertex3f(x0,y1,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y0,z1); glVertex3f(x1,y1,z1); glVertex3f(x0,y0,z1); glVertex3f(x0,y1,z1);
        glEnd();
    }

    /** Puts cut parts into a Bit Pouch the player carries (one of this material, else an empty one). */
    static void stash(MarshintineGameApp app, int mat, int meta, int units) {
        if (app.creative || units <= 0) return;
        int[] ids = app.menu.invIds, tags = app.menu.invTags, cnt = app.menu.invCounts;
        for (int pass = 0; pass < 2 && units > 0; pass++) {
            for (int i = 0; i < ids.length && units > 0; i++) {
                if (ids[i] != MarshintineMasonry.BIT_POUCH || cnt[i] <= 0) continue;
                boolean emptyPouch = MarshintineMasonry.pouchUnits(tags[i]) == 0;
                if (pass == 0 && emptyPouch || pass == 1 && !emptyPouch) continue;
                int[] r = MarshintineMasonry.intoPouch(tags[i], mat, meta, units);
                if (r == null) continue;
                tags[i] = r[0]; units -= r[1];
            }
        }
        if (units > 0 && System.currentTimeMillis() - lostNoticeAt > 30_000) {
            lostNoticeAt = System.currentTimeMillis();
            app.chat.addMessage("THE BITS CRUMBLE AWAY - CARRY A BIT POUCH TO KEEP THEM");
        }
    }

    // ---- the pouch ------------------------------------------------------------------------------------------------------
    static boolean pouch(MarshintineGameApp app, int tag, boolean sneak) {
        int[] t = app.targetBlock;
        int units = MarshintineMasonry.pouchUnits(tag);
        if (t == null) {
            if (!sneak) { app.chat.addMessage(MarshintineMasonry.pouchName(tag)); return true; }
            if (units < MarshintineMasonry.UNITS) { app.chat.addMessage("A WHOLE BLOCK NEEDS 4096 PARTS - " + MarshintineMasonry.pouchName(tag)); return true; }
            int item = MarshintineMasonry.itemFor(MarshintineMasonry.pouchMat(tag), MarshintineMasonry.pouchMeta(tag));
            app.menu.invTags[app.selectedSlot] = MarshintineMasonry.pouchTag(MarshintineMasonry.pouchMat(tag), MarshintineMasonry.pouchMeta(tag), units - MarshintineMasonry.UNITS);
            app.menu.giveOrDrop(item, 1, 0);
            SoundEngine.playPop(); return true;
        }
        int id = app.chunkWorld.getBlock(t[0], t[1], t[2]) & 0xFF, meta = app.chunkWorld.getMeta(t[0], t[1], t[2]);
        // sneak on a whole block: it crumbles into the pouch
        if (flatHere(app, t)) return true;   /* v0.1.172 */
        if (sneak && !MarshintineMasonry.isCarved(id, meta) && MarshintineMasonry.carvable(id, meta)) {
            int[] r = MarshintineMasonry.intoPouch(tag, id, meta, MarshintineMasonry.UNITS);
            if (r == null || r[1] < MarshintineMasonry.UNITS) { app.chat.addMessage(units > 0 ? "THIS POUCH HOLDS " + MarshintineMasonry.materialName(MarshintineMasonry.pouchMat(tag), MarshintineMasonry.pouchMeta(tag)) : "THE POUCH IS FULL"); return true; }
            app.menu.invTags[app.selectedSlot] = r[0];
            app.chunkWorld.setBlock(t[0], t[1], t[2], 0); app.net.sendBlock(t[0], t[1], t[2], 0);
            SoundEngine.playBlock((byte) id, true); app.swingTimer = 1f; return true;
        }
        if (units <= 0) { app.chat.addMessage("THE POUCH IS EMPTY - CHISEL A BLOCK, OR SNEAK AND USE IT ON ONE"); return true; }
        int mat = MarshintineMasonry.pouchMat(tag), mm = MarshintineMasonry.pouchMeta(tag);
        double[] r = ray(app);
        MarshintineMasonry.Carve here = MarshintineMasonry.isCarved(id, meta) ? MarshintineMasonry.get(t[0], t[1], t[2]) : null;
        int res = here != null ? here.res : 8;
        int[] hit = MarshintineMasonry.aim(here, res, t[0], t[1], t[2], r[0], r[1], r[2], r[3], r[4], r[5]);
        if (hit == null) return true;
        int[] n = step(hit[3]);
        int px = hit[0] + n[0], py = hit[1] + n[1], pz = hit[2] + n[2];
        int cx = t[0], cy = t[1], cz = t[2];
        if (px < 0 || py < 0 || pz < 0 || px >= res || py >= res || pz >= res) {   // over into the next cell (always, off a whole block)
            cx += px < 0 ? -1 : px >= res ? 1 : 0; cy += py < 0 ? -1 : py >= res ? 1 : 0; cz += pz < 0 ? -1 : pz >= res ? 1 : 0;
            px = Math.floorMod(px, res); py = Math.floorMod(py, res); pz = Math.floorMod(pz, res);
        }
        if (cy <= InfiniteChunkWorld.MIN_Y || cy >= InfiniteChunkWorld.MAX_Y) return true;
        int nid = app.chunkWorld.getBlock(cx, cy, cz) & 0xFF, nmeta = app.chunkWorld.getMeta(cx, cy, cz);
        MarshintineMasonry.Carve into;
        if (MarshintineMasonry.isCarved(nid, nmeta)) {
            into = MarshintineMasonry.get(cx, cy, cz);
            if (into == null) return true;
            if (into.mat != mat || (into.matMeta & 0xF) != mm) { app.chat.addMessage("A CARVING TAKES PARTS OF ITS OWN STONE OR WOOD ONLY"); return true; }
            if (into.res != res) { px = px * into.res / res; py = py * into.res / res; pz = pz * into.res / res; }
        } else if (nid == 0 || MarshintineBlockProps.isReplaceableVegetation((byte) nid)) {
            if (!MarshintineMasonry.roomAt(cx, cz)) { app.chat.addMessage("THIS CHUNK HOLDS AS MANY CARVED BLOCKS AS IT CAN (" + MarshintineMasonry.CHUNK_LIMIT + ")"); return true; }
            into = new MarshintineMasonry.Carve(mat, mm, res, -1, MarshintineMasonry.newBits(res));
        } else return true;
        int cost = MarshintineMasonry.UNITS / (into.res * into.res * into.res);
        if (units < cost && !app.creative) { app.chat.addMessage("NOT ENOUGH IN THE POUCH FOR A PART THIS SIZE"); return true; }
        MarshintineMasonry.Carve next = MarshintineMasonry.add(into, px, py, pz);
        if (next == null) return true;
        write(app, cx, cy, cz, next);
        if (!app.creative) app.menu.invTags[app.selectedSlot] = MarshintineMasonry.pouchTag(mat, mm, units - cost);
        SoundEngine.playBlock(mat, false); app.swingTimer = 1f;
        return true;
    }
    /** The step out of a face (dir as the mesher: 0 up, 1 down, 2 +z, 3 -z, 4 +x, 5 -x). */
    static int[] step(int dir) {
        return switch (dir) { case 0 -> new int[]{0, 1, 0}; case 1 -> new int[]{0, -1, 0}; case 2 -> new int[]{0, 0, 1}; case 3 -> new int[]{0, 0, -1}; case 4 -> new int[]{1, 0, 0}; default -> new int[]{-1, 0, 0}; };
    }

    // ---- the template ---------------------------------------------------------------------------------------------------
    static boolean template(MarshintineGameApp app, int tag, boolean sneak) {
        int[] t = app.targetBlock;
        if (t == null) {
            if (sneak) { app.menu.invTags[app.selectedSlot] = 0; app.chat.addMessage("THE TEMPLATE IS WIPED BLANK"); SoundEngine.playUiClick(); return true; }
            int rune = MarshintineMasonry.runeOf(tag);
            if (tag != 0 && rune < 0) { app.chat.addMessage(MarshintineMasonry.templateName(tag) + " - SNEAK AND USE IT IN THE AIR TO WIPE IT"); return true; }
            int next = (rune + 1) % MarshintineMasonry.RUNES.length;
            app.menu.invTags[app.selectedSlot] = next + 1;
            app.chat.addMessage("THE TEMPLATE NOW SHOWS THE RUNE OF " + MarshintineMasonry.RUNE_NAMES[next]);
            SoundEngine.playUiClick(); return true;
        }
        int id = app.chunkWorld.getBlock(t[0], t[1], t[2]) & 0xFF, meta = app.chunkWorld.getMeta(t[0], t[1], t[2]);
        if (sneak && MarshintineMasonry.isCarved(id, meta)) {
            MarshintineMasonry.Carve c = MarshintineMasonry.get(t[0], t[1], t[2]);
            if (c == null) return true;
            app.menu.invTags[app.selectedSlot] = MarshintineMasonry.remember(c);
            app.chat.addMessage("THE TEMPLATE REMEMBERS THIS SHAPE");
            SoundEngine.playChime(1.2, 0.4f); return true;
        }
        int rune = MarshintineMasonry.runeOf(tag);
        MarshintineMasonry.Carve shape = MarshintineMasonry.remembered(tag);
        if (rune < 0 && shape == null) { app.chat.addMessage("A BLANK TEMPLATE: SNEAK AND USE IT ON A CARVED BLOCK, OR USE IT IN THE AIR FOR A RUNE"); return true; }
        MarshintineMasonry.Carve c = carveAt(app, t, 16);
        if (c == null) return false;
        boolean fresh = !MarshintineMasonry.isCarved(id, meta);
        if (fresh && !MarshintineMasonry.roomAt(t[0], t[2])) { app.chat.addMessage("THIS CHUNK HOLDS AS MANY CARVED BLOCKS AS IT CAN (" + MarshintineMasonry.CHUNK_LIMIT + ")"); return true; }
        MarshintineMasonry.Carve next;
        if (rune >= 0) {
            double[] r = ray(app);
            int[] hit = MarshintineMasonry.aim(MarshintineMasonry.fine(c), 16, t[0], t[1], t[2], r[0], r[1], r[2], r[3], r[4], r[5]);
            if (hit == null) return true;
            next = MarshintineMasonry.rune(c, rune, hit[3]);
        } else next = MarshintineMasonry.toTemplate(c, shape);
        if (next == null) return true;
        int before = c.units(), after = next.units();
        write(app, t[0], t[1], t[2], next.empty() ? null : next);
        stash(app, c.mat, c.matMeta, before - after);
        SoundEngine.playBlock(c.mat, false); app.swingTimer = 1f;
        return true;
    }

    // ---- shaped blocks ---------------------------------------------------------------------------------------------------
    static boolean placeShaped(MarshintineGameApp app, int tag) {
        int[] t = app.targetBlock, p = app.placeBlock;
        if (t == null || p == null) return true;
        int sh = MarshintineMasonry.tagShape(tag);
        if (tag == 0 || sh >= MarshintineMasonry.shapes() || !MarshintineMasonry.carvable(MarshintineMasonry.tagMat(tag), MarshintineMasonry.tagMeta(tag))) { app.chat.addMessage("SHAPE A BLOCK AT A MASON'S OR JOINER'S BENCH TO GET ONE OF THESE"); return true; }
        int bx = p[0], by = p[1], bz = p[2];
        if (by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) return true;
        byte here = app.chunkWorld.getBlock(bx, by, bz);
        if (here != 0 && !MarshintineBlockProps.isReplaceableVegetation(here)) return true;
        if (!MarshintineMasonry.roomAt(bx, bz)) { app.chat.addMessage("THIS CHUNK HOLDS AS MANY CARVED BLOCKS AS IT CAN (" + MarshintineMasonry.CHUNK_LIMIT + ")"); return true; }
        int dy = t[1] - by;
        boolean flip = dy > 0;   // under a ceiling
        if (dy == 0) {   // against a side: upside down on its upper half
            double[] r = ray(app);
            int[] hit = MarshintineMasonry.aim(null, 16, t[0], t[1], t[2], r[0], r[1], r[2], r[3], r[4], r[5]);
            flip = hit != null && hit[1] >= 8;
        }
        int facing = MarshintineBlockStates.facingFromYaw(app.yaw);
        if (app.collidesBoxAt(bx, by, bz)) return true;
        MarshintineMasonry.Carve c = sh == 2   /* v0.1.164 stairs join their neighbours into corners */
                ? MarshintineMasonry.stair(MarshintineMasonry.tagMat(tag), MarshintineMasonry.tagMeta(tag), facing, flip, new int[]{2, facing})
                : MarshintineMasonry.shaped(MarshintineMasonry.tagMat(tag), MarshintineMasonry.tagMeta(tag), sh, facing, flip);
        MarshintineMasonry.put(bx, by, bz, c);
        app.chunkWorld.setBlock(bx, by, bz, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED);
        app.net.sendBlock(bx, by, bz, MarshintineMasonry.HOST);
        if (sh == 2) restairAround(app.chunkWorld, bx, by, bz, true);
        SoundEngine.playBlock(c.mat, false); app.swingTimer = 1f;
        app.consumeHeld();
        return true;
    }

    // ---- breaking --------------------------------------------------------------------------------------------------------
    /** A carved block was broken: its record goes, and (outside creative) it gives back its shape or its stone. */
    public static void broken(MarshintineGameApp app, int meta, int x, int y, int z) {
        if (meta != MarshintineMasonry.S_CARVED) return;
        MarshintineMasonry.Carve c = MarshintineMasonry.get(x, y, z);
        if (c == null) return;
        MarshintineMasonry.put(x, y, z, null);
        if (MarshintineMasonry.isAutoStair(c)) restairAround(app.chunkWorld, x, y, z, false);   /* v0.1.164 its neighbours straighten again */
        if (app.creative) return;
        for (int[] d : MarshintineMasonry.breakDrops(c)) {
            if (d[0] == MarshintineMasonry.BIT_POUCH) { stash(app, c.mat, c.matMeta, MarshintineMasonry.pouchUnits(d[2])); continue; }   // odd parts go into a pouch you carry
            for (int k = 0; k < d[1]; k++) { MarshintineGameApp.ItemDrop dr = new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5); dr.tag = d[2]; app.drops.add(dr); }
        }
    }

    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    /** v0.1.164: the laid facing of an auto stair at a place, the same way up, or -1. */
    static int stairFacing(InfiniteChunkWorld w, int x, int y, int z, boolean flip) {
        if (w != null && !MarshintineMasonry.isCarved(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) return -1;
        MarshintineMasonry.Carve c = MarshintineMasonry.get(x, y, z);
        return MarshintineMasonry.isAutoStair(c) && MarshintineMasonry.upsideDown(c) == flip ? MarshintineMasonry.laidFacing(c) : -1;
    }
    /** v0.1.164: gives an auto stair the shape its neighbours ask for; true when it changed. */
    public static boolean restair(InfiniteChunkWorld w, int x, int y, int z) {
        MarshintineMasonry.Carve c = MarshintineMasonry.get(x, y, z);
        if (!MarshintineMasonry.isAutoStair(c)) return false;
        boolean flip = MarshintineMasonry.upsideDown(c);
        int d = MarshintineMasonry.laidFacing(c);
        int[] sf = MarshintineMasonry.joinStair(d, dir -> stairFacing(w, x + DX[dir], y, z + DZ[dir], flip));
        MarshintineMasonry.Carve n = MarshintineMasonry.stair(c.mat, c.matMeta, d, flip, sf);
        if (n.shape == c.shape) return false;
        MarshintineMasonry.put(x, y, z, n);
        return true;
    }
    /** v0.1.164: re-shapes a stair (when self) and the stairs beside it, then redraws. */
    public static void restairAround(InfiniteChunkWorld w, int x, int y, int z, boolean self) {
        if (self) restair(w, x, y, z);
        for (int dir = 0; dir < 4; dir++) restair(w, x + DX[dir], y, z + DZ[dir]);
        remesh(w, x, z);
    }

    /** How long a carved block takes to dig, as its material. */
    public static int mineAs(int x, int y, int z) { MarshintineMasonry.Carve c = MarshintineMasonry.get(x, y, z); return c == null ? 3 : c.mat > 255 ? MarshintineFlatBlocks.mineAs(c.mat) : c.mat; }   /* v0.1.172 a shape of a flattened block digs like it */
    /** v0.1.172: true when the block aimed at is a flattened block, or a shape cut from one (neither takes a chisel yet). */
    static boolean flatHere(MarshintineGameApp app, int[] t) {
        if (app.chunkWorld.getFlatIfLoaded(t[0], t[1], t[2]) != 0) return true;
        MarshintineMasonry.Carve c = MarshintineMasonry.get(t[0], t[1], t[2]);
        return c != null && c.mat > 255 && MarshintineMasonry.isCarved(app.chunkWorld.getBlock(t[0], t[1], t[2]) & 0xFF, app.chunkWorld.getMeta(t[0], t[1], t[2]));
    }
    public static int mineMeta(int x, int y, int z) { MarshintineMasonry.Carve c = MarshintineMasonry.get(x, y, z); return c == null ? 0 : c.matMeta; }
}
