package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.9 game glue: standing-stone portals and travel to the Misty Veil, the two bosses and their boss bars,
 * the Alchemy Cauldron, potions, splash vials, effects and the Master Runestones.
 */
final class MarshintineVeilGlue {
    final MarshintineGameApp app;
    int dimension = MarshintineMistyVeil.OVERWORLD;
    final List<MarshintineMistyVeil.Portal> portals = new ArrayList<>();
    int defeated;               // bit 1 Colossus, bit 2 Leviathan
    int bonuses;                // bit 1 Cairn's Ward, bit 2 Loch breath (player.dat BONU)
    final MarshintineAlchemy alchemy = new MarshintineAlchemy();
    float inPortal, travelCooldown, time;
    final List<float[]> splashes = new ArrayList<>();   // {x, y, z, life, r, g, b}
    String bossBar; float bossFrac;

    MarshintineVeilGlue(MarshintineGameApp app) { this.app = app; }

    void reset() { dimension = MarshintineMistyVeil.OVERWORLD; portals.clear(); defeated = 0; alchemy.cauldrons.clear(); alchemy.active.clear(); alchemy.thrown.clear(); MarshintineBosses.BOULDERS.clear(); MarshintineBosses.EVENTS.clear(); }

    final MarshintineMistyVeil.Blocks blocks = new MarshintineMistyVeil.Blocks() {
        public int id(int x, int y, int z) { return y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y ? 0 : app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return app.chunkWorld.getMeta(x, y, z); }
    };

    double speedMult() { return alchemy.has(2) ? 1.3 : 1.0; }
    float damageMult() { return (bonuses & 1) != 0 ? 0.8f : 1f; }
    boolean endlessBreath() { return (bonuses & 2) != 0 || alchemy.has(1); }
    boolean nightVision() { return alchemy.has(0); }

    // ------------------------------------------------------------------------------------------
    // Right-click
    // ------------------------------------------------------------------------------------------

    boolean rightClick() {
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        int[] t = app.targetBlock;
        int tid = t == null ? 0 : blocks.id(t[0], t[1], t[2]);
        if (held == 273 && tid == MarshintineNewBlocks.STANDING_STONE && app.chunkWorld.getMeta(t[0], t[1], t[2]) <= MarshintineBlockStates.STONE_RUNESTONE) {
            MarshintineMistyVeil.Portal p = MarshintineMistyVeil.findFrame(blocks, dimension, t[0], t[1], t[2]);
            if (p == null) { app.chat.addMessage("THE STONES STAY SILENT: A 4 X 5 RING WITH AT LEAST TWO RUNESTONES IS NEEDED"); return true; }
            for (MarshintineMistyVeil.Portal q : portals) if (q.dim == p.dim && q.x == p.x && q.y == p.y && q.z == p.z) { app.chat.addMessage("THE VEIL IS ALREADY OPEN"); return true; }
            portals.add(p); app.consumeHeld();
            app.chat.addMessage("THE SKEER SHARD SHATTERS AND MIST POURS BETWEEN THE STONES");
            SoundEngine.playMachine("cage", 1); return true;
        }
        if (tid == MarshintineNewBlocks.STANDING_STONE && app.chunkWorld.getMeta(t[0], t[1], t[2]) == MarshintineBlockStates.STONE_CAULDRON) {
            boolean heated = heated(t[0], t[1], t[2]);
            Object[] r = alchemy.use(MarshintineAlchemy.key(t[0], t[1], t[2]), held, heated);
            if (r == null) return false;
            app.chat.addMessage((String) r[0]);
            if ((int) r[2] == 1) app.consumeHeld();
            if ((int) r[3] == 1) app.menu.addItem(MarshintineAlchemy.EMPTY_BUCKET, 1);
            if ((int) r[1] != 0) app.menu.addItem((int) r[1], 1);
            SoundEngine.playSplash(); return true;
        }
        if (MarshintineAlchemy.isPotion(held)) {
            int e = held - MarshintineAlchemy.POTION0;
            drink(e); app.consumeHeld(); app.menu.addItem(MarshintineAlchemy.VIAL, 1);
            app.chat.addMessage("YOU DRINK THE " + MarshintineItemRegistry.get(held).displayName); return true;
        }
        if (MarshintineAlchemy.isSplash(held)) {
            double[] d = app.lookDir();
            alchemy.throwSplash(held - MarshintineAlchemy.SPLASH0, app.px, app.py + app.eyeHeight(), app.pz, d[0], d[1], d[2]);
            app.consumeHeld(); app.swingTimer = 1f; return true;
        }
        if (held == 296 || held == 297) {
            int bit = held == 296 ? 1 : 2;
            if ((bonuses & bit) != 0) { app.chat.addMessage("ITS POWER IS ALREADY YOURS"); return true; }
            bonuses |= bit; app.consumeHeld();
            app.chat.addMessage(held == 296 ? "THE CAIRN'S WARD SETTLES ON YOU: A FIFTH LESS DAMAGE, FOR GOOD" : "THE LOCH'S BREATH IS YOURS: YOU WILL NEVER RUN OUT OF AIR");
            SoundEngine.playMachine("twinkle", 0); return true;
        }
        return false;
    }

    boolean heated(int x, int y, int z) { int b = blocks.id(x, y - 1, z); return b == 72 || b == 39; }

    void drink(int e) {
        float heal = alchemy.apply(e);
        if (heal > 0) app.playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, app.playerHealth + (int) heal);
        if (e == 4) app.poisonTimer = 0f;
    }

    // ------------------------------------------------------------------------------------------
    // Ticking
    // ------------------------------------------------------------------------------------------

    void tick(float dt) {
        time += dt;
        alchemy.tickEffects(dt);
        alchemy.tickBrews(dt, k -> heated(MarshintineMarshdust.ux(k), MarshintineMarshdust.uy(k), MarshintineMarshdust.uz(k)));
        if (endlessBreath()) app.playerAir = 20;
        if (alchemy.has(4)) app.poisonTimer = 0f;
        alchemy.frostStep(app.chunkWorld, app.px, app.py, app.pz);
        alchemy.tickFrost(app.chunkWorld, dt);
        for (double[] b : alchemy.tickThrown(app.chunkWorld, dt)) {
            int e = (int) b[3];
            if (Math.hypot(app.px - b[0], app.pz - b[2]) < MarshintineAlchemy.SPLASH_RADIUS && Math.abs(app.py - b[1]) < 3) drink(e);
            for (MarshintineGameApp.MobEntity m : new ArrayList<>(app.mobs)) if (e == 3 && Math.hypot(m.x - b[0], m.z - b[2]) < MarshintineAlchemy.SPLASH_RADIUS && m.hp > 0) m.hp = Math.min((float) MarshintineMobTuning.maxHp(m.kind), m.hp + 8);
            float[] c = MarshintineAlchemy.COLOUR[e];
            for (int i = 0; i < 24; i++) splashes.add(new float[]{(float) b[0], (float) b[1], (float) b[2], 0.8f, c[0], c[1], c[2], (float) (Math.random() - 0.5) * 6, (float) Math.random() * 4, (float) (Math.random() - 0.5) * 6});
            SoundEngine.playSplash();
        }
        for (Iterator<float[]> it = splashes.iterator(); it.hasNext(); ) { float[] s = it.next(); s[3] -= dt; s[8] -= 9 * dt; s[0] += s[7] * dt; s[1] += s[8] * dt; s[2] += s[9] * dt; if (s[3] <= 0) it.remove(); }
        // portals
        if (travelCooldown > 0) travelCooldown -= dt;
        MarshintineMistyVeil.Portal here = null;
        for (MarshintineMistyVeil.Portal p : portals) if (p.dim == dimension && p.inside(app.px, app.py + 0.5, app.pz)) here = p;
        if (here != null && travelCooldown <= 0) {
            inPortal += dt;
            if (inPortal > 2f) {
                if (app.social.coop != null && (app.social.coop.hosting() || app.social.coop.connected())) { app.chat.addMessage("THE VEIL WON'T OPEN WHILE YOU ARE IN CO-OP (LEAVE OR STOP HOSTING FIRST)"); inPortal = -3f; }
                else travel(here);
            }
        } else inPortal = 0;
        // bosses
        if (dimension == MarshintineMistyVeil.VEIL) wakeBosses();
        bossBar = null;
        for (MarshintineGameApp.MobEntity m : app.mobs) if (MarshintineBosses.isBoss(m.kind) && Math.hypot(m.x - app.px, m.z - app.pz) < 64) {
            bossBar = MarshintineBosses.title(m.kind); bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (double[] e : MarshintineBosses.EVENTS) bossEvent(e);
        MarshintineBosses.EVENTS.clear();
        for (double[] b : MarshintineBosses.tickBoulders(app.chunkWorld, dt)) {
            if (Math.sqrt(sq(b[0] - app.px) + sq(b[1] - app.py - 0.9) + sq(b[2] - app.pz)) < 1.8) app.hurtPlayerBy(6f * damageMult(), "boulder", b[0], b[2]);
            SoundEngine.playBlock(3, true);
        }
    }

    static double sq(double v) { return v * v; }

    void bossEvent(double[] e) {
        double d = Math.hypot(app.px - e[1], app.pz - e[3]);
        switch ((int) e[0]) {
            case 1 -> { if (d < e[4] && Math.abs(app.py - e[2]) < 3) { app.hurtPlayerBy((float) e[5] * damageMult(), "slam", e[1], e[3]); app.vy = 6; app.vx += (app.px - e[1]) / Math.max(0.5, d) * 8; app.vz += (app.pz - e[3]) / Math.max(0.5, d) * 8; } SoundEngine.playMachine("blast", d); }
            case 2 -> SoundEngine.playBlock(3, true);
            case 3 -> { if (d < e[4] + 1) app.hurtPlayerBy((float) e[5] * damageMult(), "leviathan", e[1], e[3]); SoundEngine.playSplash(); }
            case 4 -> { if (d < e[4]) { app.vy = 11; app.hurtPlayerBy((float) e[5] * damageMult(), "spout", e[1], e[3]); } for (int i = 0; i < 30; i++) splashes.add(new float[]{(float) e[1], (float) e[2], (float) e[3], 1.2f, 0.7f, 0.85f, 1f, (float) (Math.random() - 0.5) * 2, 8 + (float) Math.random() * 6, (float) (Math.random() - 0.5) * 2}); SoundEngine.playSplash(); }
            case 5 -> { for (int i = 0; i < 2; i++) app.mobs.add(MarshintineHostiles.create(MarshintineHostiles.SKELETON, e[1] + (i == 0 ? 4 : -4), e[2], e[3] + 3, app.worldRng)); app.chat.addMessage("THE CAIRN CALLS ITS GUARD!"); }
            default -> { }
        }
    }

    void wakeBosses() {
        if ((defeated & 1) == 0 && Math.hypot(app.px - MarshintineMistyVeil.CAIRN[0], app.pz - MarshintineMistyVeil.CAIRN[1]) < 5 && !present(MarshintineBosses.COLOSSUS)) {
            app.mobs.add(new MarshintineGameApp.MobEntity(MarshintineBosses.COLOSSUS, MarshintineMistyVeil.CAIRN[0] + 0.5, MarshintineMistyVeil.GROUND + 3, MarshintineMistyVeil.CAIRN[1] + 9.5));
            app.chat.addMessage("THE GREAT CAIRN STIRS... THE CAIRN COLOSSUS RISES!");
            SoundEngine.playMachine("blast", 8);
        }
        if ((defeated & 2) == 0 && Math.hypot(app.px - MarshintineMistyVeil.LOCH[0], app.pz - MarshintineMistyVeil.LOCH[1]) < MarshintineMistyVeil.LOCH_R + 6 && !present(MarshintineBosses.LEVIATHAN)) {
            app.mobs.add(new MarshintineGameApp.MobEntity(MarshintineBosses.LEVIATHAN, MarshintineMistyVeil.LOCH[0] + 14, MarshintineMistyVeil.GROUND - 10, MarshintineMistyVeil.LOCH[1]));
            app.chat.addMessage("SOMETHING VAST MOVES UNDER THE ABYSSAL LOCH...");
        }
    }

    boolean present(int kind) { for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == kind) return true; return false; }

    /** Called when a boss dies. */
    void bossDefeated(int kind) {
        defeated |= kind == MarshintineBosses.COLOSSUS ? 1 : 2;
        app.chat.addMessage("THE " + MarshintineBosses.title(kind) + " IS DEFEATED!");
        fireworkSalute();
    }

    void fireworkSalute() { for (int i = 0; i < 3; i++) app.machines.fireworks.launch(0x400 | 0x100 | (1 << i) | 64, app.px + i * 2 - 2, app.py + 1, app.pz, 0, 0, 0); }

    // ------------------------------------------------------------------------------------------
    // Travel
    // ------------------------------------------------------------------------------------------

    void travel(MarshintineMistyVeil.Portal from) {
        int to = dimension == MarshintineMistyVeil.OVERWORLD ? MarshintineMistyVeil.VEIL : MarshintineMistyVeil.OVERWORLD;
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        switchDimension(to);
        // arrive at the same X/Z: find (or build) the way back
        int ax = (int) Math.floor(from.cx()), az = (int) Math.floor(from.cz());
        MarshintineMistyVeil.Portal back = null;
        for (MarshintineMistyVeil.Portal p : portals) if (p.dim == to && Math.abs(p.x - ax) < 16 && Math.abs(p.z - az) < 16) back = p;
        if (back == null) {
            int y = Math.max(InfiniteChunkWorld.SEA_LEVEL - 10, app.chunkWorld.findSurfaceY(ax, az) + 1);
            int x0 = from.alongX ? ax - 1 : ax, z0 = from.alongX ? az : az - 1;
            for (int[] b : MarshintineMistyVeil.returnFrame(x0, y, z0, from.alongX)) app.chunkWorld.setBlock(b[0], b[1], b[2], b[3], b[4]);
            for (int i = -1; i <= 2; i++) for (int k = -2; k <= 2; k++) {   // a stone landing under and in front of the frame
                int fx = from.alongX ? x0 + i : x0 + k, fz = from.alongX ? z0 + k : z0 + i;
                if (!MarshintineBlockProps.hasCollision(app.chunkWorld.getBlock(fx, y - 2, fz))) app.chunkWorld.setBlock(fx, y - 2, fz, 3);
                if (k != 0) for (int yy = y - 1; yy < y + 3; yy++) app.chunkWorld.setBlock(fx, yy, fz, 0);
            }
            back = new MarshintineMistyVeil.Portal(to, x0, y, z0, from.alongX);
            portals.add(back);
        }
        app.px = back.cx() + (back.alongX ? 0 : 1.5); app.py = back.y + 0.05; app.pz = back.cz() + (back.alongX ? 1.5 : 0);
        app.vx = app.vy = app.vz = 0;
        travelCooldown = 4f; inPortal = 0;
        app.chat.addMessage(to == MarshintineMistyVeil.VEIL ? "YOU STEP THROUGH INTO THE MISTY VEIL" : "YOU STEP BACK INTO THE OLD VALLEY");
    }

    /** Swaps the loaded world for the other dimension's (saving and loading its own regions). */
    void switchDimension(int to) {
        app.chunkWorld.chunks.clear();
        dimension = to;
        app.chunkWorld.dimension = to;
        MarshintineRegionStorage.dimension = to == MarshintineMistyVeil.VEIL ? MarshintineMistyVeil.DIR : null;
        app.mobs.removeIf(m -> !m.tamed);
        app.drops.clear();
        app.machines.carts.clear();
        MarshintineRegionStorage.loadRegionsIntoWorld(app.activeRealmName, app.activeRealmSeed, app.chunkWorld);
    }

    // ------------------------------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------------------------------

    /** The veils, splashes, thrown vials, boulders and the brew in nearby cauldrons. */
    void render() {
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false); glDisable(GL_CULL_FACE);
        glBegin(GL_QUADS);
        for (MarshintineMistyVeil.Portal p : portals) {
            if (p.dim != dimension || Math.hypot(p.cx() - app.px, p.cz() - app.pz) > 96) continue;
            for (int layer = 0; layer < 3; layer++) {
                float a = 0.32f + 0.12f * (float) Math.sin(time * 2 + layer * 2.1), off = (layer - 1) * 0.08f;
                glColor4f(0.82f + 0.1f * layer, 0.78f, 0.95f, a);
                if (p.alongX) { float z = p.z + 0.5f + off; glVertex3f(p.x, p.y, z); glVertex3f(p.x + 2, p.y, z); glVertex3f(p.x + 2, p.y + 3, z); glVertex3f(p.x, p.y + 3, z); }
                else { float x = p.x + 0.5f + off; glVertex3f(x, p.y, p.z); glVertex3f(x, p.y, p.z + 2); glVertex3f(x, p.y + 3, p.z + 2); glVertex3f(x, p.y + 3, p.z); }
            }
        }
        for (Map.Entry<Long, MarshintineAlchemy.Brew> e : alchemy.cauldrons.entrySet()) {
            int x = MarshintineMarshdust.ux(e.getKey()), y = MarshintineMarshdust.uy(e.getKey()), z = MarshintineMarshdust.uz(e.getKey());
            if (Math.abs(x - app.px) > 48 || Math.abs(z - app.pz) > 48) continue;
            float[] c = MarshintineAlchemy.brewColour(e.getValue());
            float h = y + 5 / 16f + e.getValue().doses * 3.3f / 16f, bub = e.getValue().effect >= 0 && !e.getValue().ready() ? 0.15f * (float) Math.abs(Math.sin(time * 6)) : 0;
            glColor4f(c[0] + bub, c[1] + bub, c[2] + bub, 0.85f);
            glVertex3f(x + 0.13f, h, z + 0.13f); glVertex3f(x + 0.13f, h, z + 0.87f); glVertex3f(x + 0.87f, h, z + 0.87f); glVertex3f(x + 0.87f, h, z + 0.13f);
        }
        for (float[] s : splashes) {
            float r = 0.06f; glColor4f(s[4], s[5], s[6], Math.min(1, s[3] * 1.5f));
            glVertex3f(s[0] - r, s[1] - r, s[2]); glVertex3f(s[0] + r, s[1] - r, s[2]); glVertex3f(s[0] + r, s[1] + r, s[2]); glVertex3f(s[0] - r, s[1] + r, s[2]);
        }
        glEnd();
        glDepthMask(true); glDisable(GL_BLEND);
        for (double[] t : alchemy.thrown) { float[] c = MarshintineAlchemy.COLOUR[(int) t[6]]; glColor3f(c[0], c[1], c[2]); glPushMatrix(); glTranslated(t[0], t[1], t[2]); MarshintineMachinesGlue.cubeQuads(-0.1f, -0.1f, -0.1f, 0.1f, 0.15f, 0.1f); glPopMatrix(); }
        for (double[] b : MarshintineBosses.BOULDERS) { glColor3f(0.48f, 0.48f, 0.45f); glPushMatrix(); glTranslated(b[0], b[1], b[2]); glRotatef((float) b[6] * 200, 1, 0.3f, 0); MarshintineMachinesGlue.cubeQuads(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f); glPopMatrix(); }
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** Boss bar and active effects in the HUD. */
    void renderHud(BetaMenuSystem m, int w, int h) {
        if (bossBar != null) {
            int bw = Math.min(420, w - 80), x0 = w / 2 - bw / 2, y0 = 22;
            glDisable(GL_TEXTURE_2D);
            glColor3f(0.12f, 0.08f, 0.12f); BetaMenuSystem.fillRect(x0 - 2, y0 - 2, bw + 4, 12);
            glColor3f(0.62f, 0.25f, 0.55f); BetaMenuSystem.fillRect(x0, y0, (int) (bw * Math.max(0, bossFrac)), 8);
            m.drawText(w / 2 - bossBar.length() * 4, y0 - 14, bossBar, 1.35f, 0.98f, 0.92f, 0.98f);
        }
        int y = h - 120;
        for (Map.Entry<Integer, Float> e : alchemy.active.entrySet()) {
            float[] c = MarshintineAlchemy.COLOUR[e.getKey()];
            int s = (int) Math.ceil(e.getValue());
            m.drawText(w - 230, y, MarshintineAlchemy.EFFECTS[e.getKey()].replace('_', ' ').toUpperCase(Locale.ROOT) + " " + s / 60 + ":" + String.format("%02d", s % 60), 1.2f, c[0], c[1], c[2]);
            y -= 16;
        }
        if (inPortal > 0.2f) { glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glColor4f(0.85f, 0.82f, 0.95f, Math.min(0.8f, inPortal / 2.5f)); BetaMenuSystem.fillRect(0, 0, w, h); glDisable(GL_BLEND); }
    }
}
