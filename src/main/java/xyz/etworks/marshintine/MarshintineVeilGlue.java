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
    /** v0.1.119: tamed wolves told to sit, kept in the world they sit in while the player is elsewhere (before, every wolf followed the player between worlds, at its old coordinates). */
    final java.util.Map<Integer, java.util.List<MarshintineGameApp.MobEntity>> parkedWolves = new java.util.HashMap<>();
    boolean companionsPending;
    final List<MarshintineMistyVeil.Portal> portals = new ArrayList<>();
    int defeated;               // bit 1 Colossus, bit 2 Leviathan
    int bonuses;                // bit 1 Cairn's Ward, bit 2 Loch breath (player.dat BONU)
    final MarshintineAlchemy alchemy = new MarshintineAlchemy();
    float inPortal, travelCooldown, time;
    final List<float[]> splashes = new ArrayList<>();   // {x, y, z, life, r, g, b}
    String bossBar; float bossFrac;
    // v0.1.22: open Void Gates near the player {x, frameY, z}, where a Hollow trip returns to, timers
    final List<int[]> gates = new ArrayList<>();
    int[] hollowReturn;
    float gateScan, inGate, wardenTimer;
    float crackleTimer = 8f, droneTimer = 20f;   // v0.1.23 the Hollow's ambience
    float chimeTimer = 10f, callTimer = 45f, windTimer = 6f;   // v0.1.52 more of it: glass chimes, calls in the void, wind in Ardcraig
    float bellTimer = 6f, choirTimer = 8f; boolean cathedralFound, capitalFound;
    float decreeTimer = 6f; boolean lastDecree;   // v0.1.51 the Drowned Regent   // v0.1.37 the cathedral's bell; its title shown once a visit
    float hushScan, hushCooldown, ventHurt;       // v0.1.24 hush veins and ember vents
    final java.util.Set<Integer> hollowBiomesSeen = new java.util.HashSet<>();
    boolean keepFound;

    MarshintineVeilGlue(MarshintineGameApp app) { this.app = app; }

    void reset() { MarshintineStorage.dimension = 0; MarshintineStorage.legacyKeys = false; parkedWolves.clear(); dimension = MarshintineMistyVeil.OVERWORLD; portals.clear(); gates.clear(); hollowReturn = null; inGate = 0; keepFound = false; defeated = 0; alchemy.cauldrons.clear(); alchemy.active.clear(); alchemy.thrown.clear(); MarshintineBosses.BOULDERS.clear(); MarshintineBosses.EVENTS.clear(); }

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
        if (t != null && MarshintineVoidNet.rightClick(app, blocks, t[0], t[1], t[2], held)) return true;   // v0.1.25 the Void Storage Network
        if (t != null && tid == MarshintineStates114.STONE_HOST && blocks.meta(t[0], t[1], t[2]) == MarshintineAirships.S_BENCH) { app.airshipBench(); return true; }   // v0.1.26
        if (t != null && (held == MarshintineOldKeeps.VOID_EYE || held == 0) && MarshintineGreatGate.isSocket(tid, blocks.meta(t[0], t[1], t[2]))) {   // v0.1.46 the Great Gate's wall sockets
            boolean eyed = MarshintineGreatGate.isEyed(tid, blocks.meta(t[0], t[1], t[2]));
            if (!eyed && held == 0) return false;
            if (!eyed) { app.chunkWorld.setMeta(t[0], t[1], t[2], MarshintineGreatGate.S_SOCKET_EYE); app.consumeHeld(); SoundEngine.playMachine("twinkle", 0); }
            MarshintineOldKeeps.Keep k = MarshintineOldKeeps.nearest(app.chunkWorld.seed(), t[0] + 0.5, t[2] + 0.5);
            if (k != null && MarshintineGreatGate.keepOpen(blocks, k.x(), k.y(), k.z())) {
                boolean fresh = addGate(new int[]{k.x(), k.y(), k.z(), MarshintineGreatGate.KEEP});
                app.chat.addMessage(fresh ? "THE GREAT GATE WAKES: A STARLESS DARK FILLS THE ARCH" : "THE GREAT GATE STANDS OPEN");
                if (fresh) SoundEngine.playMachine("blast", 4);
            } else if (k != null) app.chat.addMessage((eyed ? "THE EYE IS SET. " : "THE VOID EYE SETTLES INTO THE SOCKET. ") + MarshintineGreatGate.eyes(blocks, k.x(), k.y(), k.z()) + " OF 12 SOCKETS HOLD AN EYE");
            return true;
        }
        if (t != null && (held == MarshintineOldKeeps.VOID_EYE || held == 0) && MarshintineOldKeeps.isFrame(tid, blocks.meta(t[0], t[1], t[2]))) {   // v0.1.22 Void Gate
            boolean eyed = MarshintineOldKeeps.isEyed(tid, blocks.meta(t[0], t[1], t[2]));
            if (!eyed && held == 0) return false;
            if (!eyed) {
                app.chunkWorld.setMeta(t[0], t[1], t[2], MarshintineOldKeeps.S_GATE_FRAME_EYE);
                app.consumeHeld();
                SoundEngine.playMachine("twinkle", 0);
            }
            int[] g = MarshintineOldKeeps.gateOf(blocks, t[0], t[1], t[2]);
            if (g != null) {
                boolean fresh = addGate(g);
                app.chat.addMessage(fresh ? "THE VOID GATE OPENS: THE PIT FILLS WITH A STARLESS DARK" : "THE VOID GATE STANDS OPEN");
                if (fresh) SoundEngine.playMachine("blast", 4);
            } else app.chat.addMessage(eyed ? "THE EYE IS SET. EVERY FRAME ROUND THE PIT NEEDS ONE" : "THE VOID EYE SETTLES INTO THE FRAME");
            return true;
        }
        if (held == MarshintineSky.SKY_KEY && MarshintineSkyGate.ringBlock(tid, app.chunkWorld.getMeta(t[0], t[1], t[2]))) {   // v0.1.94: wake a Sky Gate
            if (dimension != MarshintineMistyVeil.OVERWORLD && dimension != MarshintineSky.SKY) { app.chat.addMessage("THE KEY WON'T TURN HERE: THE SKY IS TOO FAR AWAY"); return true; }
            MarshintineMistyVeil.Portal p = MarshintineSkyGate.findFrame(blocks, dimension, t[0], t[1], t[2]);
            if (p == null) { app.chat.addMessage("THE GATE STAYS DARK: ITS RING IS BROKEN (MEND IT WITH SKY BRICKS) OR ITS MIDDLE IS BLOCKED"); return true; }
            for (MarshintineMistyVeil.Portal q : portals) if (q.dim == p.dim && q.x == p.x && q.y == p.y && q.z == p.z) { app.chat.addMessage("THE SKY GATE IS ALREADY OPEN"); return true; }
            portals.add(p); app.consumeHeld();
            for (int[] ch : MarshintineSkyGate.chevrons(p)) if (app.chunkWorld.getBlock(ch[0], ch[1], ch[2]) == (byte) MarshintineStates114.STONE_HOST && app.chunkWorld.getMeta(ch[0], ch[1], ch[2]) == MarshintineSky.S_CHEVRON) app.chunkWorld.setBlock(ch[0], ch[1], ch[2], MarshintineStates114.STONE_HOST, MarshintineSky.S_CHEVRON_LIT);
            app.chat.addMessage("THE KEY TURNS. THE CHEVRONS LIGHT ONE BY ONE AND THE RING FILLS WITH OPEN SKY");
            SoundEngine.playGlassChimes(); SoundEngine.playMachine("blast", 2); return true;
        }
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
            if ((int) r[3] == 1) app.menu.giveOrDrop(MarshintineAlchemy.EMPTY_BUCKET, 1);
            if ((int) r[1] != 0) app.menu.giveOrDrop((int) r[1], 1);
            SoundEngine.playSplash(); return true;
        }
        if (MarshintineAlchemy.isPotion(held)) {
            int e = held - MarshintineAlchemy.POTION0;
            drink(e); app.consumeHeld(); app.menu.giveOrDrop(MarshintineAlchemy.VIAL, 1);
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
        // v0.1.94: Sky Gates (their own timer, so walking from one kind of gate into another doesn't add up)
        MarshintineMistyVeil.Portal skyHere = null;
        for (MarshintineMistyVeil.Portal p : portals) if (p.dim == MarshintineSkyGate.CODE + dimension && p.inside(app.px, app.py + 0.5, app.pz)) skyHere = p;
        if (skyHere != null && travelCooldown <= 0) {
            inSkyGate += dt;
            if (inSkyGate > 2f) {
                if (app.social.coop != null && (app.social.coop.hosting() || app.social.coop.connected())) { app.chat.addMessage("THE SKY GATE WON'T TAKE YOU WHILE YOU ARE IN CO-OP (LEAVE OR STOP HOSTING FIRST)"); inSkyGate = 0; travelCooldown = 4f; }
                else travelSky(skyHere);
            }
        } else inSkyGate = 0;
        if (dimension == MarshintineSky.SKY && app.py < MarshintineSky.FALL_Y) fallFromSky();   // v0.1.94: off the bottom of the Sky
        if (companionsPending && app.chunkWorld.isAreaLoaded((int) Math.floor(app.px), (int) Math.floor(app.pz), 1)) {   /* v0.1.119: following wolves arrive at the player's side, not at their old coordinates in the new world */
            companionsPending = false;
            for (MarshintineGameApp.MobEntity m : app.mobs) if (m.tamed && !m.sitting) { m.x = app.px + (Math.random() - 0.5); m.y = app.py; m.z = app.pz + (Math.random() - 0.5); m.vy = 0; }
        }
        // v0.1.22: Void Gates and the Hollow
        gateScan -= dt;
        if (gateScan <= 0f) { gateScan = 0.5f; scanGates(); }
        int[] gateHere = null;
        for (int[] g : gates) if (MarshintineGreatGate.inside(g, app.px, app.py, app.pz)) gateHere = g;
        if (gateHere != null && travelCooldown <= 0) {
            inGate += dt;
            if (inGate > 1.5f) {
                if (app.social.coop != null && (app.social.coop.hosting() || app.social.coop.connected())) { app.chat.addMessage("THE VOID GATE WON'T TAKE YOU WHILE YOU ARE IN CO-OP (LEAVE OR STOP HOSTING FIRST)"); inGate = -3f; }
                else if (dimension == MarshintineMistyVeil.OVERWORLD) enterHollow(gateHere);
                else if (dimension == MarshintineOldKeeps.HOLLOW) leaveHollow();
            }
        } else inGate = 0;
        if (dimension == MarshintineOldKeeps.HOLLOW) hollowTick(dt);
        // bosses
        if (dimension == MarshintineMistyVeil.VEIL) wakeBosses();
        bossBar = null;
        for (MarshintineGameApp.MobEntity m : app.mobs) if (MarshintineBosses.isBoss(m.kind) && Math.hypot(m.x - app.px, m.z - app.pz) < 64) {
            bossBar = MarshintineBosses.title(m.kind); bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineOldKeeps.WARDEN && Math.hypot(m.x - app.px, m.z - app.pz) < 64) {
            bossBar = "THE HOLLOW WARDEN"; bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineHollowCathedral.WRAITH && Math.hypot(m.x - app.px, m.z - app.pz) < 48) {   // v0.1.38
            bossBar = "THE VESPER WRAITH"; bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineCapital.REGENT && Math.hypot(m.x - app.px, m.z - app.pz) < 48) {   // v0.1.51
            bossBar = "THE DROWNED REGENT"; bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineVoidRifts.WARDEN && Math.hypot(m.x - app.px, m.z - app.pz) < 64) {   // v0.1.81
            bossBar = "THE RIFT WARDEN"; bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineRootmother.MOTHER && Math.hypot(m.x - app.px, m.z - app.pz) < 64) {   // v0.1.88
            bossBar = "THE ROOTMOTHER"; bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
        }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineBattleTowers.GOLEM && Math.hypot(m.x - app.px, m.z - app.pz) < 48) {   /* v0.1.101 */
            bossBar = "THE TOWER GOLEM"; bossFrac = (m.hp < 0 ? 1f : m.hp / (float) MarshintineMobTuning.maxHp(m.kind));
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

    /** v0.1.51: what the Regent says before each blast. */
    static final String[] DECREES = {"BY ORDER OF THE REGENT: KNEEL!", "BY ORDER OF THE REGENT: BE COUNTED!", "BY ORDER OF THE REGENT: THE LAMPS ARE FORBIDDEN!",
            "BY ORDER OF THE REGENT: THE GATES ARE SHUT!", "BY ORDER OF THE REGENT: BE STILL!"};

    /** Called when a boss dies. */
    void bossDefeated(int kind) {
        defeated |= kind == MarshintineBosses.COLOSSUS ? 1 : 2;
        app.chat.addMessage("THE " + MarshintineBosses.title(kind) + " IS DEFEATED!");
        fireworkSalute();
    }

    /** v0.1.38: the Vesper Wraith dies: the crypt falls quiet. */
    void wraithDefeated() {
        defeated |= MarshintineHollowCathedral.WRAITH_BIT;
        app.chat.addMessage("THE VESPER WRAITH IS SILENCED! THE CATHEDRAL'S TREASURY IS YOURS");
        SoundEngine.playCathedralBell(0.9, true);
        fireworkSalute();
    }

    /** v0.1.51: the Drowned Regent falls: its crown rolls free and Ardcraig is quiet at last. */
    void regentDefeated(MarshintineGameApp.MobEntity m) {
        defeated |= MarshintineCapital.REGENT_BIT;
        lastDecree = false;
        app.chat.addMessage("THE DROWNED REGENT FALLS. ARDCRAIG IS QUIET AT LAST");
        SoundEngine.playCathedralBell(0.7, true);
        fireworkSalute();
    }

    /** v0.1.22: the Hollow Warden dies. */
    void wardenDefeated() {
        defeated |= MarshintineOldKeeps.WARDEN_BIT;
        app.chat.addMessage("THE HOLLOW WARDEN IS UNMADE! THE GATE HOME STILL STANDS OPEN");
        fireworkSalute();
    }

    // ------------------------------------------------------------------------------------------
    // v0.1.22: Void Gates and the Hollow
    // ------------------------------------------------------------------------------------------

    boolean addGate(int[] g) {
        for (int[] q : gates) if (q[0] == g[0] && q[1] == g[1] && q[2] == g[2]) return false;
        gates.add(g.clone());
        return true;
    }

    /** Drops gates whose ring has broken, finds the nearest keep's gate (and the Hollow's own), notes a keep found. */
    void scanGates() {
        if (dimension == MarshintineSky.SKY && app.chunkWorld != null) {   /* v0.1.111: the Fortress of Yemora's gateway stands open */
            for (MarshintineMistyVeil.Portal fp : MarshintineYemoraFortress.gatePortals(app.chunkWorld.seed()))   /* v0.1.113: every opening of the Grand Gateway */
            if (fp != null && Math.hypot(fp.cx() - app.px, fp.z - app.pz) < 96) { boolean have = false; for (MarshintineMistyVeil.Portal q : portals) have |= q.dim == fp.dim && q.x == fp.x && q.y == fp.y && q.z == fp.z; if (!have) portals.add(fp); }
        }
        gates.removeIf(g -> !MarshintineGreatGate.open(blocks, g));
        if (dimension == MarshintineMistyVeil.OVERWORLD && app.chunkWorld != null) {
            MarshintineOldKeeps.Keep k = MarshintineOldKeeps.nearest(app.chunkWorld.seed(), app.px, app.pz);
            if (k != null && Math.hypot(k.x() - app.px, k.z() - app.pz) < 64) {
                if (MarshintineOldKeeps.gateOpen(blocks, k.x(), k.gateY(), k.z())) addGate(new int[]{k.x(), k.gateY(), k.z(), MarshintineGreatGate.RING});
                if (MarshintineGreatGate.keepOpen(blocks, k.x(), k.y(), k.z())) addGate(new int[]{k.x(), k.y(), k.z(), MarshintineGreatGate.KEEP});   // v0.1.46
                if (!keepFound && k.inside(app.px, app.py, app.pz) && (MarshintineOldKeeps.isFrame(blocks.id(k.x(), k.gateY(), k.z() - 2), blocks.meta(k.x(), k.gateY(), k.z() - 2)) || MarshintineGreatGate.hasGreatGate(blocks, k.x(), k.y(), k.z()))) {
                    keepFound = true;
                    app.chat.addMessage("YOU HAVE FOUND AN OLD KEEP");
                    MarshintineScripting.fire("keep_found", new java.util.LinkedHashMap<>(Map.of("x", (double) k.x(), "y", (double) k.y(), "z", (double) k.z())));
                }
            }
        }
        if (dimension == MarshintineOldKeeps.HOLLOW) {
            int[] h = MarshintineOldKeeps.HOLLOW_GATE;
            if (MarshintineOldKeeps.gateOpen(blocks, h[0], h[1], h[2])) addGate(new int[]{h[0], h[1], h[2], MarshintineGreatGate.RING});
            if (MarshintineGreatGate.homeOpen(blocks)) addGate(MarshintineGreatGate.homeGate());   // v0.1.46 the home arch
        }
    }

    void enterHollow(int[] from) {
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        hollowReturn = from.clone();
        switchDimension(MarshintineOldKeeps.HOLLOW);
        app.chunkWorld.getOrCreateChunk(0, 0);
        double[] a = MarshintineOldKeeps.HOLLOW_ARRIVAL;
        app.px = a[0]; app.py = a[1] + 0.05; app.pz = a[2];
        app.vx = app.vy = app.vz = 0; app.peakFallY = app.py; app.wasAirborne = false;   /* v0.1.120: no fall damage carried through a teleport */
        travelCooldown = 4f; inGate = 0; wardenTimer = 0;
        app.chat.addMessage("YOU FALL THROUGH THE VOID GATE INTO THE HOLLOW");
        MarshintineParticleFx.burst("marshintine:hollow_cross", app.px, app.py + 1, app.pz);   /* v0.1.147 */
        MarshintineScripting.fire("hollow_entered", new java.util.LinkedHashMap<>());
    }

    void leaveHollow() {
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        switchDimension(MarshintineMistyVeil.OVERWORLD);
        int[] r = hollowReturn;
        if (r != null) {
            app.chunkWorld.getOrCreateChunk(Math.floorDiv(r[0], 16), Math.floorDiv(r[2] + 3, 16));
            double[] at = MarshintineGreatGate.returnPoint(r);   // beside the ring, or in front of the Great Gate
            app.chunkWorld.getOrCreateChunk(Math.floorDiv((int) Math.floor(at[0]), 16), Math.floorDiv((int) Math.floor(at[2]), 16));
            app.px = at[0]; app.py = at[1]; app.pz = at[2];
        } else {
            app.px = 0.5; app.pz = 0.5; app.py = app.chunkWorld.findSurfaceY(0, 0) + 1.05;
        }
        app.vx = app.vy = app.vz = 0; app.peakFallY = app.py; app.wasAirborne = false;   /* v0.1.120 */
        travelCooldown = 4f; inGate = 0;
        MarshintineParticleFx.burst("marshintine:hollow_cross", app.px, app.py + 1, app.pz);   /* v0.1.147 */
        app.chat.addMessage(r != null && r.length > 3 && r[3] == MarshintineGreatGate.KEEP ? "YOU STEP OUT OF THE GREAT GATE INTO THE OLD KEEP" : "YOU CLIMB OUT OF THE PIT INTO THE OLD KEEP");
    }

    void hollowTick(float dt) {
        double[] a = MarshintineOldKeeps.HOLLOW_ARRIVAL;
        if (app.py < MarshintineOldKeeps.HOLLOW_FLOOR) {   // fallen into the void: dragged back, at a price (v0.1.53: the Hollow now runs down to -900, was -16)
            app.hurtPlayerBy(6f, "void", app.px, app.pz);
            if (app.homePending || dimension != MarshintineOldKeeps.HOLLOW) return;   /* v0.1.120: the void's price killed the player, who now respawns at home: don't drop them at the Hollow's arrival coordinates in the Highlands */
            app.px = a[0]; app.py = a[1] + 0.05; app.pz = a[2]; app.vx = app.vy = app.vz = 0;
            app.peakFallY = app.py; app.wasAirborne = false;   /* v0.1.120: the drag back costs what it says, not a second fall on landing */
            app.chat.addMessage("THE HOLLOW DRAGS YOU BACK FROM THE DARK");
        }
        // v0.1.23: a radiative crackle now and then, the Hollow's hum, and a note of every biome walked
        crackleTimer -= dt; droneTimer -= dt;
        boolean hush = app.chunkWorld != null && MarshintineHollowDepths.hushed(MarshintineHollowBiomes.biomeAt(app.chunkWorld.seed(), app.px, app.pz));   // v0.1.29: the Ashen Hush is nearly silent
        if (crackleTimer <= 0f) { crackleTimer = (hush ? 30f : 6f) + (float) Math.random() * 16f; SoundEngine.playHollowCrackle(Math.random() * (hush ? 0.2 : 1.0)); }
        if (droneTimer <= 0f) { droneTimer = 22f + (float) Math.random() * 30f; SoundEngine.playHollowDrone(); }
        if (app.chunkWorld != null) {   // v0.1.52
            long sd = app.chunkWorld.seed();
            chimeTimer -= dt; callTimer -= dt; windTimer -= dt;
            if (MarshintineCapital.inCity(sd, app.px, app.pz)) {
                if (windTimer <= 0f) { windTimer = 14f + (float) Math.random() * 12f; SoundEngine.playCityWind(); }
            } else if (MarshintineHollowSpheres.on(MarshintineTerrainGen.active) && MarshintineHollowSpheres.near(sd, app.px, app.pz) != null) {
                if (chimeTimer <= 0f) { chimeTimer = 12f + (float) Math.random() * 14f; SoundEngine.playGlassChimes(); }
            } else if (callTimer <= 0f) { callTimer = 70f + (float) Math.random() * 60f; SoundEngine.playVoidCall(); }
        }
        // v0.1.37: the cathedral's bell carries across the void, louder the nearer you are: follow it
        if (app.chunkWorld != null) {
            double cd = MarshintineHollowCathedral.distance(app.chunkWorld.seed(), app.px, app.pz);
            bellTimer -= dt;
            if (bellTimer <= 0f) {
                bellTimer = 40f + (float) Math.random() * 35f;
                double v = MarshintineHollowCathedral.bellVolume(cd);
                if (v > 0.02) SoundEngine.playCathedralBell(v, cd < 120);
            }
            if (!cathedralFound && MarshintineHollowCathedral.onGrounds(app.chunkWorld.seed(), app.px, app.pz)) {
                cathedralFound = true;
                app.chat.addMessage("THE HOLLOW CATHEDRAL");
                MarshintineScripting.fire("hollow_cathedral_found", new java.util.LinkedHashMap<>());
            }
            if (!capitalFound && MarshintineCapital.inCity(app.chunkWorld.seed(), app.px, app.pz)) {   // v0.1.50
                capitalFound = true;
                app.chat.addMessage("ARDCRAIG, THE DROWNED CAPITAL");
                MarshintineScripting.fire("hollow_capital_found", new java.util.LinkedHashMap<>());
            }
        }
        if (app.chunkWorld != null && hollowBiomesSeen.add(MarshintineHollowBiomes.biomeAt(app.chunkWorld.seed(), app.px, app.pz)) && hollowBiomesSeen.size() == MarshintineHollowBiomes.NAMES.length)   // v0.1.29: all nine
            MarshintineScripting.fire("hollow_all_biomes", new java.util.LinkedHashMap<>());
        // v0.1.24: ember vents burn what stands on them; hush veins hear running and digging and wake the crawlers
        ventHurt -= dt;
        int fx = (int) Math.floor(app.px), fy = (int) Math.floor(app.py - 0.1), fz = (int) Math.floor(app.pz);
        if (ventHurt <= 0f && blocks.id(fx, fy, fz) == MarshintineStates114.STONE_HOST && blocks.meta(fx, fy, fz) == MarshintineHollowRuins.S_VENT) { ventHurt = 0.8f; app.hurtPlayerBy(2f, "vent", app.px, app.pz); }
        hushCooldown -= dt; hushScan -= dt;
        boolean loud = Math.hypot(app.vx, app.vz) > 5.0 || MarshintineHostiles.now - MarshintineHollowRuins.heardAt < 1.5;
        if (hushScan <= 0f && hushCooldown <= 0f && loud) {
            hushScan = 0.5f;
            int[] v = hushVeinNear(fx, fy, fz, 7);
            if (v != null) {
                hushCooldown = 15f;
                SoundEngine.playHushVein();
                int n = 1 + (int) (Math.random() * 2);
                for (int i = 0; i < n; i++) app.mobs.add(MarshintineHostiles.create(MarshintineHollowBiomes.CRAWLER, v[0] + 0.5 + (i * 2 - 1), v[1] + 1, v[2] + 0.5, app.worldRng));
            }
        }
        // v0.1.38: the Vesper Wraith rises when you come near the crypt's treasury, and calls up the dead to help it
        if (app.chunkWorld != null) {
            long seed = app.chunkWorld.seed();
            boolean wraith = present(MarshintineHollowCathedral.WRAITH);
            if ((defeated & MarshintineHollowCathedral.WRAITH_BIT) == 0 && !wraith && MarshintineHollowCathedral.nearTreasury(seed, app.px, app.py, app.pz)) {
                double[] s = MarshintineHollowCathedral.wraithSpawn(seed);
                app.mobs.add(MarshintineHostiles.create(MarshintineHollowCathedral.WRAITH, s[0], s[1], s[2], app.worldRng));
                app.chat.addMessage("THE VESPER WRAITH RISES FROM BETWEEN THE TOMBS!");
                SoundEngine.playCathedralBell(1.0, true);
                choirTimer = 8f;
            }
            if (wraith) {
                choirTimer -= dt;
                int risen = 0; for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineHostiles.SKELETON && MarshintineHollowCathedral.inCrypt(seed, m.x, m.y, m.z)) risen++;
                if (choirTimer <= 0f && MarshintineHollowCathedral.inCrypt(seed, app.px, app.py, app.pz)) {
                    choirTimer = 14f + (float) Math.random() * 6f;
                    for (MarshintineGameApp.MobEntity w : new java.util.ArrayList<>(app.mobs)) if (w.kind == MarshintineHollowCathedral.WRAITH) {
                        int call = Math.min(2, MarshintineHollowCathedral.MAX_RISEN - risen);
                        for (int i = 0; i < call; i++) app.mobs.add(MarshintineHostiles.create(MarshintineHostiles.SKELETON, w.x + (i == 0 ? 2.5 : -2.5), w.y + 0.2, w.z + 1.5, app.worldRng));
                        if (call > 0) app.chat.addMessage("THE WRAITH CALLS THE DEAD FROM THEIR TOMBS");
                    }
                }
            }
        }
        // v0.1.51: the Drowned Regent sits up on its throne when you walk into its hall, and speaks its decrees
        if (app.chunkWorld != null) {
            long seed = app.chunkWorld.seed();
            boolean regent = present(MarshintineCapital.REGENT);
            if ((defeated & MarshintineCapital.REGENT_BIT) == 0 && !regent && MarshintineCapital.nearThrone(seed, app.px, app.py, app.pz)) {
                double[] s = MarshintineCapital.regentSpawn(seed);
                app.mobs.add(MarshintineHostiles.create(MarshintineCapital.REGENT, s[0], s[1], s[2], app.worldRng));
                app.chat.addMessage("THE DROWNED REGENT RISES FROM THE THRONE OF ARDCRAIG!");
                SoundEngine.playCathedralBell(1.0, true);
                decreeTimer = 7f; lastDecree = false;
            }
            if (regent) for (MarshintineGameApp.MobEntity r : app.mobs) if (r.kind == MarshintineCapital.REGENT) {
                decreeTimer -= dt;
                boolean half = r.hp > 0 && r.hp < MarshintineMobTuning.maxHp(r.kind) / 2;
                if (half && !lastDecree) {   // once, at half strength: back to the throne, and a great blast through the hall
                    lastDecree = true;
                    double[] s = MarshintineCapital.regentSpawn(seed);
                    r.x = s[0]; r.y = s[1]; r.z = s[2]; r.vx = r.vz = 0;
                    app.chat.addMessage("THE LAST DECREE: NONE SHALL LEAVE!");
                    bossEvent(new double[]{1, r.x, r.y, r.z, 10, 7});
                    decreeTimer = 5f;
                } else if (decreeTimer <= 0f && Math.hypot(r.x - app.px, r.z - app.pz) < 14) {   // a decree: a ring of force around the Regent
                    decreeTimer = (half ? 7f : 10f) + (float) Math.random() * 3f;
                    app.chat.addMessage(DECREES[(int) (Math.random() * DECREES.length)]);
                    bossEvent(new double[]{1, r.x, r.y, r.z, 6, half ? 6 : 5});
                }
                break;
            }
        }
        if ((defeated & MarshintineOldKeeps.WARDEN_BIT) == 0 && !present(MarshintineOldKeeps.WARDEN) && Math.hypot(app.px, app.pz) < MarshintineOldKeeps.ISLAND_R) {
            wardenTimer += dt;
            if (wardenTimer > 3f) {
                double[] s = MarshintineOldKeeps.WARDEN_SPAWN;
                app.mobs.add(MarshintineHostiles.create(MarshintineOldKeeps.WARDEN, s[0], s[1], s[2], app.worldRng));
                app.chat.addMessage("THE HOLLOW WARDEN RISES OUT OF THE DARK!");
                SoundEngine.playMachine("blast", 8);
                wardenTimer = 0;
            }
        } else wardenTimer = 0;
    }

    /** The nearest Hush Vein within r blocks of (x, y, z), or null. */
    int[] hushVeinNear(int x, int y, int z, int r) {
        for (int dy = -3; dy <= 2; dy++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
            if (blocks.id(x + dx, y + dy, z + dz) == MarshintineStates114.STONE_HOST && blocks.meta(x + dx, y + dy, z + dz) == MarshintineHollowRuins.S_HUSH) return new int[]{x + dx, y + dy, z + dz};
        return null;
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
        app.vx = app.vy = app.vz = 0; app.peakFallY = app.py; app.wasAirborne = false;   /* v0.1.120 */
        travelCooldown = 4f; inPortal = 0;
        app.chat.addMessage(to == MarshintineMistyVeil.VEIL ? "YOU STEP THROUGH INTO THE MISTY VEIL" : "YOU STEP BACK INTO THE OLD VALLEY");
        MarshintineParticleFx.burst("marshintine:veil_cross", app.px, app.py + 1, app.pz);   /* v0.1.147 */
    }

    float inSkyGate;

    /** v0.1.94: through a Sky Gate, up into the Sky or back down, to the same X and Z, with a gate built for the way back. */
    void travelSky(MarshintineMistyVeil.Portal from) {
        int to = MarshintineSkyGate.destination(dimension);
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        switchDimension(to);
        int ax = (int) Math.floor(from.cx()), az = (int) Math.floor(from.cz());
        MarshintineMistyVeil.Portal back = null;
        for (MarshintineMistyVeil.Portal p : portals) if (p.dim == MarshintineSkyGate.CODE + to && Math.abs(p.x - ax) < 16 && Math.abs(p.z - az) < 16) back = p;
        if (back == null) {
            app.chunkWorld.getOrCreateChunk(Math.floorDiv(ax, 16), Math.floorDiv(az, 16));
            int y = to == MarshintineSky.SKY ? MarshintineSkyGate.skyArrivalY(app.chunkWorld.seed(), ax, az) : Math.max(InfiniteChunkWorld.SEA_LEVEL + 1, app.chunkWorld.findSurfaceY(ax, az) + 1);
            int x0 = from.alongX ? ax - 1 : ax, z0 = from.alongX ? az : az - 1;
            for (int i = -2; i <= 3; i++) for (int k = -3; k <= 3; k++) {   // a landing under and round the gate, and room to stand
                int fx = from.alongX ? x0 + i : x0 + k, fz = from.alongX ? z0 + k : z0 + i;
                if (!MarshintineBlockProps.hasCollision(app.chunkWorld.getBlock(fx, y - 1, fz))) { app.chunkWorld.setBlock(fx, y - 1, fz, MarshintineStates114.STONE_HOST, MarshintineSky.S_SKY_BRICK); }
                for (int yy = y; yy < y + 4; yy++) app.chunkWorld.setBlock(fx, yy, fz, 0);
            }
            for (int[] b : MarshintineSkyGate.frame(x0, y, z0, from.alongX, true)) app.chunkWorld.setBlock(b[0], b[1], b[2], b[3], b[4]);
            back = new MarshintineMistyVeil.Portal(MarshintineSkyGate.CODE + to, x0, y, z0, from.alongX);
            portals.add(back);
        }
        app.px = back.cx() + (back.alongX ? 0 : 1.5); app.py = back.y + 0.05; app.pz = back.cz() + (back.alongX ? 1.5 : 0);
        app.vx = app.vy = app.vz = 0; app.peakFallY = app.py; app.wasAirborne = false;   /* v0.1.120 */
        travelCooldown = 4f; inSkyGate = 0; inPortal = 0;
        app.chat.addMessage(to == MarshintineSky.SKY ? "YOU RISE THROUGH THE GATE INTO THE SKY" : "YOU STEP DOWN THROUGH THE GATE INTO THE OLD VALLEY");
        MarshintineParticleFx.burst("marshintine:sky_cross", app.px, app.py + 1, app.pz);   /* v0.1.147 */
        MarshintineScripting.fire(to == MarshintineSky.SKY ? "sky_entered" : "sky_left", new java.util.LinkedHashMap<>());
    }

    /** v0.1.94: off the bottom of the Sky: down through the clouds onto the Highlands below, falling softly. */
    void fallFromSky() {
        app.worldLifecycle.saveActiveRealm();
        MarshintineSaveManager.flush();
        double x = app.px, z = app.pz;
        switchDimension(MarshintineMistyVeil.OVERWORLD);
        app.chunkWorld.getOrCreateChunk(Math.floorDiv((int) Math.floor(x), 16), Math.floorDiv((int) Math.floor(z), 16));
        app.px = x; app.pz = z; app.py = Math.max(InfiniteChunkWorld.SEA_LEVEL + 60, app.chunkWorld.findSurfaceY((int) Math.floor(x), (int) Math.floor(z)) + 90);
        app.vx = app.vz = 0; app.vy = -4;
        app.skyFall = true;
        travelCooldown = 4f;
        app.chat.addMessage("YOU FALL OUT OF THE SKY, DOWN THROUGH THE CLOUDS TOWARDS THE HIGHLANDS");
    }

    /** Swaps the loaded world for the other dimension's (saving and loading its own regions). */
    void switchDimension(int to) {
        app.chunkWorld.chunks.clear();
        app.chunkWorld.logic = null;   // 2026-12-24: Marshdust starts afresh: its index, pending ticks and primed charges belonged to the dimension left behind

        int from = dimension;
        dimension = to;
        MarshintineStorage.dimension = to;   /* v0.1.122: container keys follow the world */
        MarshintineMeshBuilder.noDeepCut = to == MarshintineNexusHub.NEXUS;   /* v0.1.139: the Nexus's underside must be drawn */
        MarshintineSky.active = to == MarshintineSky.SKY;   // v0.1.94: the mesher tints the Sky's grass by its own biomes
        app.chunkWorld.dimension = to;
        MarshintineRegionStorage.dimension = to == MarshintineMistyVeil.VEIL ? MarshintineMistyVeil.DIR : to == MarshintineOldKeeps.HOLLOW ? MarshintineOldKeeps.DIR : to == MarshintineSky.SKY ? MarshintineSky.DIR : to == MarshintineNexusHub.NEXUS ? MarshintineNexusHub.DIR : null;   // v0.1.94 the Sky
        gates.clear(); inGate = 0;   // v0.1.22
        java.util.List<MarshintineGameApp.MobEntity> led = MarshintineLeads.leaving(app, from, to);   /* v0.1.201 led creatures come along; hitched ones wait */
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.tamed && m.sitting && from != to) parkedWolves.computeIfAbsent(from, k -> new java.util.ArrayList<>()).add(m);
        if (from != to) app.mobs.removeIf(m -> !m.tamed || m.sitting); else app.mobs.removeIf(m -> !m.tamed);   /* v0.1.119: sitting wolves stay where they sit */
        java.util.List<MarshintineGameApp.MobEntity> back = from != to ? parkedWolves.remove(to) : null;
        if (back != null) app.mobs.addAll(back);
        for (MarshintineGameApp.MobEntity m : led) if (!app.mobs.contains(m)) app.mobs.add(m);
        companionsPending = from != to;
        app.drops.clear();
        app.machines.carts.clear();
        MarshintineFishingEngine.reset();   /* v0.1.121: a line cast in one world doesn't stay in the water of the next */
        app.piloting = null;   // 2026-12-23: the helm is let go; the ship stays in the dimension it was flying in
        MarshintineVoidRifts.leaveWorld(); MarshintineRootmother.SUMMONS.clear();   // v0.1.90: rifts and boss summons don't follow you between worlds
        MarshintineRegionStorage.openRegions(app.activeRealmName, app.activeRealmSeed, app.chunkWorld);   /* v0.1.176 streamed; was loadRegionsIntoWorld, which read every saved chunk */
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
            boolean skyGate = p.dim == MarshintineSkyGate.CODE + dimension;   // v0.1.94: Sky Gates show pale open sky
            if ((p.dim != dimension && !skyGate) || Math.hypot(p.cx() - app.px, p.cz() - app.pz) > 96) continue;
            for (int layer = 0; layer < 3; layer++) {
                float a = 0.32f + 0.12f * (float) Math.sin(time * 2 + layer * 2.1), off = (layer - 1) * 0.08f;
                if (skyGate) { float[] sc = MarshintineSkyGate.colour(layer, time); glColor4f(sc[0], sc[1], sc[2], sc[3]); } else
                glColor4f(0.82f + 0.1f * layer, 0.78f, 0.95f, a);
                if (p.alongX) { float z = p.z + 0.5f + off; glVertex3f(p.x, p.y, z); glVertex3f(p.x + 2, p.y, z); glVertex3f(p.x + 2, p.y + 3, z); glVertex3f(p.x, p.y + 3, z); }
                else { float x = p.x + 0.5f + off; glVertex3f(x, p.y, p.z); glVertex3f(x, p.y, p.z + 2); glVertex3f(x, p.y + 3, p.z + 2); glVertex3f(x, p.y + 3, p.z); }
            }
        }
        for (int[] g : gates) {   // v0.1.46: an open Great Gate's arch, a standing veil of starless dark with drifting motes
            if (g.length < 4 || g[3] == MarshintineGreatGate.RING || Math.hypot(g[0] - app.px, g[2] - app.pz) > 96) continue;
            float z = MarshintineGreatGate.plane(g) + 1.0f, x0 = g[0] - MarshintineGreatGate.HALF_WIDTH, x1 = g[0] + MarshintineGreatGate.HALF_WIDTH + 1, y0 = g[1] + 1, y1 = g[1] + 1 + MarshintineGreatGate.openingTop(0);
            float pulse = 0.88f + 0.06f * (float) Math.sin(time * 1.3);
            glColor4f(0.03f, 0.02f, 0.07f, pulse);
            glVertex3f(x0, y0, z); glVertex3f(x1, y0, z); glVertex3f(x1, y1, z); glVertex3f(x0, y1, z);
            for (int i = 0; i < 24; i++) {
                float fx = x0 + 0.3f + ((i * 37) % 64) / 10f, fy = y0 + 0.4f + (float) ((((i * 53) % 100) / 10.0 + time * 0.35 * (1 + i % 3)) % (y1 - y0 - 0.8)), s = 0.05f;
                float a = 0.35f + 0.4f * (float) Math.sin(time * 1.7 + i * 1.3);
                glColor4f(0.72f, 0.62f, 1f, a);
                glVertex3f(fx - s, fy - s, z - 0.01f); glVertex3f(fx + s, fy - s, z - 0.01f); glVertex3f(fx + s, fy + s, z - 0.01f); glVertex3f(fx - s, fy + s, z - 0.01f);
            }
        }
        for (int[] g : gates) {   // v0.1.22: an open Void Gate's pit, a starless dark with a few drifting motes
            if ((g.length > 3 && g[3] != MarshintineGreatGate.RING) || Math.hypot(g[0] - app.px, g[2] - app.pz) > 96) continue;
            float y = g[1] + 0.75f;
            glColor4f(0.03f, 0.02f, 0.07f, 0.94f);
            glVertex3f(g[0] - 1, y, g[2] - 1); glVertex3f(g[0] - 1, y, g[2] + 2); glVertex3f(g[0] + 2, y, g[2] + 2); glVertex3f(g[0] + 2, y, g[2] - 1);
            for (int i = 0; i < 9; i++) {
                float fx = g[0] - 0.8f + ((i * 37) % 26) / 10f, fz = g[2] - 0.8f + ((i * 53) % 26) / 10f, s = 0.04f;
                float a = 0.4f + 0.4f * (float) Math.sin(time * 1.7 + i * 1.3);
                glColor4f(0.72f, 0.62f, 1f, a);
                glVertex3f(fx - s, y + 0.01f, fz - s); glVertex3f(fx - s, y + 0.01f, fz + s); glVertex3f(fx + s, y + 0.01f, fz + s); glVertex3f(fx + s, y + 0.01f, fz - s);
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
        if ((app.menu.invIds[app.selectedSlot] & 0xFFFF) == MarshintineOldKeeps.WAYFINDER && app.chunkWorld != null) {   // v0.1.22
            String s = dimension == MarshintineMistyVeil.OVERWORLD ? MarshintineOldKeeps.wayfinderText(app.chunkWorld.seed(), app.px, app.py, app.pz)
                    : dimension == MarshintineOldKeeps.HOLLOW ? MarshintineHollowCathedral.wayfinderText(app.chunkWorld.seed(), app.px, app.py, app.pz)   // v0.1.37: in the Hollow it finds the cathedral
                    : "THE WAYFINDER SPINS IDLY: NO KEEP LIES IN THIS PLACE";
            m.drawText(w / 2 - s.length() * 4, bossBar != null ? 48 : 30, s, 1.2f, 0.82f, 0.74f, 1f);
            MarshintineWayfinderDial.draw(app, w / 2, (bossBar != null ? 48 : 30) + 46);   /* v0.1.147 the needle points the way */
            glEnable(GL_TEXTURE_2D);
        }
        if (inGate > 0.2f) { glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glColor4f(0.05f, 0.02f, 0.1f, Math.min(0.9f, inGate / 1.6f)); BetaMenuSystem.fillRect(0, 0, w, h); glDisable(GL_BLEND); glEnable(GL_TEXTURE_2D); }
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
