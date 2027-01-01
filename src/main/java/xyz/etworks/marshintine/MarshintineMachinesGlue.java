package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.7 game glue for the new engines: minecarts, fireworks, Monster Cages, machines (through the Marshdust
 * host), blasting charges, cobwebs, name tags and their rendering. Kept out of MarshintineGameApp so that class only
 * gains a handful of one-line hooks.
 */
final class MarshintineMachinesGlue {
    final MarshintineGameApp app;
    final List<MarshintineRails.Cart> carts = new ArrayList<>();
    MarshintineRails.Cart ridingCart;
    final Set<Long> detectorsOn = new HashSet<>();
    final MarshintineFireworks fireworks = new MarshintineFireworks();
    MarshintineMonsterCage cageEngine = new MarshintineMonsterCage(0);
    final List<int[]> nearCages = new ArrayList<>();
    final List<float[]> embers = new ArrayList<>();
    float cageScan, cartSound, time;
    boolean inWeb;
    static final String[] NAMES = {"Morag", "Hamish", "Ailsa", "Fergus", "Isla", "Callum", "Eilidh", "Angus", "Mhairi", "Ruaridh", "Kirsty", "Lachlan"};

    MarshintineMachinesGlue(MarshintineGameApp app) { this.app = app; }

    void reset(long seed) {
        carts.clear(); ridingCart = null; detectorsOn.clear(); fireworks.rockets.clear(); fireworks.sparks.clear();
        cageEngine = new MarshintineMonsterCage(seed); nearCages.clear(); embers.clear();
        MarshintineDeepStructures.reset(); MarshintineGeodes.reset(); MarshintineDwarvenCity.reset(); MarshintineVillages.reset();   // v0.1.14/v0.1.15 plans too
    }

    // ------------------------------------------------------------------------------------------
    // The machines' window on the game
    // ------------------------------------------------------------------------------------------

    final MarshintineMechanisms.Host host = new MarshintineMechanisms.Host() {
        @Override public void dropItem(int id, int count, int tag, double x, double y, double z, double vx, double vy, double vz) {
            for (int i = 0; i < count; i++) {
                MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(id, x + vx * 0.08, y, z + vz * 0.08);
                d.tag = tag; d.vy = Math.max(1.5, vy);
                app.drops.add(d);
            }
        }
        @Override public void shootArrow(int itemId, double x, double y, double z, double vx, double vy, double vz) {
            if (itemId == 280) app.venomArrows.add(new double[]{x, y, z, vx, vy, vz, x, z, 0});
            else app.arrows.add(new double[]{x, y, z, vx, vy, vz, 0.0});
        }
        @Override public void launchRocket(int tag, double x, double y, double z, double vx, double vy, double vz) {
            fireworks.launch(tag, x, y, z, vx, vy, vz);
            SoundEngine.playMachine("launch", dist(x, y, z));
        }
        @Override public float daylight() { return (float) Math.max(0, Math.min(1, 0.5 + Math.cos(app.worldTime * Math.PI * 2.0) * 0.9)); }
        @Override public double[] playerPos() { return new double[]{app.px, app.py, app.pz}; }
        @Override public int weather() { return app.weather == null ? 0 : switch (app.weather.current) { case RAIN -> 1; case SNOW -> 2; default -> 0; }; }
        @Override public void explosion(double x, double y, double z, float r) {
            double d = Math.sqrt(sq(app.px - x) + sq(app.py + 0.9 - y) + sq(app.pz - z));
            if (d < r * 2) {
                app.hurtPlayerBy((float) ((1 - d / (r * 2)) * 16), "blast", x, z);
                double k = (1 - d / (r * 2)) * 9 / Math.max(0.5, d);
                app.vx += (app.px - x) * k; app.vz += (app.pz - z) * k; app.vy += 4 * (1 - d / (r * 2));
            }
            for (MarshintineGameApp.MobEntity m : new ArrayList<>(app.mobs)) {
                double md = Math.sqrt(sq(m.x - x) + sq(m.y + 0.5 - y) + sq(m.z - z));
                if (md < r * 2) app.damageMob(m, (float) ((1 - md / (r * 2)) * 16), false);
            }
            for (Iterator<MarshintineRails.Cart> it = carts.iterator(); it.hasNext(); ) {
                MarshintineRails.Cart c = it.next();
                if (Math.sqrt(sq(c.x - x) + sq(c.y - y) + sq(c.z - z)) < r && c != ridingCart) { it.remove(); breakCart(c); }
            }
            for (int i = 0; i < 40; i++) {   // smoke and grit
                MarshintineFireworks.Spark s = new MarshintineFireworks.Spark();
                s.x = x; s.y = y; s.z = z; double a = Math.random() * Math.PI * 2, b = Math.random() * 2 - 1;
                s.vx = Math.cos(a) * 6 * Math.sqrt(1 - b * b); s.vz = Math.sin(a) * 6 * Math.sqrt(1 - b * b); s.vy = b * 6 + 2;
                s.life = s.max = 0.8f + (float) Math.random() * 0.6f; float g = 0.35f + (float) Math.random() * 0.3f; s.r = s.g = s.b = g;
                fireworks.sparks.add(s);
            }
            fireworks.flash = Math.max(fireworks.flash, 0.8f); fireworks.flashRgb = new float[]{1f, 0.75f, 0.4f};
        }
        @Override public void sound(String kind, double x, double y, double z) { MarshintineSubtitles.from(x, z); SoundEngine.playMachine(kind, dist(x, y, z)); }
        @Override public int[] takeDropAt(int x, int y, int z) {
            for (Iterator<MarshintineGameApp.ItemDrop> it = app.drops.iterator(); it.hasNext(); ) {
                MarshintineGameApp.ItemDrop d = it.next();
                if ((int) Math.floor(d.x) == x && (int) Math.floor(d.y - 0.2) == y && (int) Math.floor(d.z) == z) { it.remove(); return new int[]{d.blockId, 1, d.tag}; }
            }
            return null;
        }
        @Override public int[] containerIds(String key) { return app.menu.chestIds.computeIfAbsent(MarshintineStorage.adopt(app.menu, key), k -> new int[27]); }   // maintenance 2026-12-25: per-world keys, old saves adopted
        @Override public int[] containerCounts(String key) { return app.menu.chestCounts.computeIfAbsent(MarshintineStorage.adopt(app.menu, key), k -> new int[27]); }
        @Override public int[] containerTags(String key) { return app.menu.chestTags.computeIfAbsent(MarshintineStorage.adopt(app.menu, key), k -> new int[27]); }
        @Override public void blockBlasted(int x, int y, int z, int id, int meta) { onBroken(id, meta, x, y, z); MarshintineVoidNet.blockEvent(app, app.veil.blocks, "block_broken", id, x, y, z); }   /* v0.1.134 audit: a blasted bus no longer keeps working from thin air */   // maintenance 2026-12-25: blasts spill containers like breaking does
        @Override public boolean blastProof(int x, int y, int z) { return MarshintineVoidNet.protectedDrive(app.veil.blocks, x, y, z); }
        @Override public long seed() { return app.activeRealmSeed; }
    };

    final MarshintineRails.World railWorld = new MarshintineRails.World() {
        public int id(int x, int y, int z) { return y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y ? 0 : app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return app.chunkWorld.getMeta(x, y, z); }
        public void setMeta(int x, int y, int z, int m) { app.chunkWorld.setMeta(x, y, z, m); }
        public boolean solid(int x, int y, int z) { return y >= InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y && MarshintineBlockProps.hasCollision(app.chunkWorld.getBlockIfLoaded(x, y, z)) && id(x, y, z) != MarshintineNewBlocks.RAIL; }
        public boolean powered(int x, int y, int z) {
            MarshintineMarshdust l = app.logic();
            if (l.powerAt(x, y, z) || l.powerAt(x, y - 1, z)) return true;
            // a powered rail passes the signal along up to 8 rails of its line
            for (int d = 0; d < 4; d++) for (int i = 1; i <= 8; i++) {
                int nx = x + MarshintineRails.DIR[d][0] * i, nz = z + MarshintineRails.DIR[d][1] * i;
                if (id(nx, y, nz) != MarshintineNewBlocks.RAIL || MarshintineBlockStates.railKind(meta(nx, y, nz)) != 1) break;
                if (l.powerAt(nx, y, nz) || l.powerAt(nx, y - 1, nz)) return true;
            }
            return false;
        }
    };

    final MarshintineMonsterCage.Host cageHost = new MarshintineMonsterCage.Host() {
        public int id(int x, int y, int z) { return app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public boolean solid(int x, int y, int z) { return y >= InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y && MarshintineBlockProps.hasCollision(app.chunkWorld.getBlockIfLoaded(x, y, z)); }
        public int light(int x, int y, int z) { return MarshintineHostiles.lightAt(app.chunkWorld, x, y, z, host.daylight()); }
        public int countNear(int kind, double x, double y, double z, double r) {
            int n = 0; for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == kind && Math.abs(m.x - x) < r && Math.abs(m.y - y) < r && Math.abs(m.z - z) < r) n++; return n;
        }
        public void spawn(int kind, double x, double y, double z) {
            if (MarshintineHostiles.isHostile(kind)) app.mobs.add(MarshintineHostiles.create(kind, x, y, z, app.worldRng));
            else app.mobs.add(new MarshintineGameApp.MobEntity(kind, x, y, z));
            for (int i = 0; i < 12; i++) embers.add(new float[]{(float) x, (float) y + 0.5f, (float) z, 1.2f});
        }
    };

    double dist(double x, double y, double z) { return Math.sqrt(sq(app.px - x) + sq(app.py - y) + sq(app.pz - z)); }
    static double sq(double v) { return v * v; }

    // ------------------------------------------------------------------------------------------
    // Ticking
    // ------------------------------------------------------------------------------------------

    void tick(float dt, boolean fwd, boolean bck, boolean sneak) {
        time += dt;
        MarshintineMarshdust l = app.logic();
        l.mech.host = host;
        // chest minecarts left by mineshafts
        for (Iterator<int[]> it = MarshintineDeepStructures.PENDING_CARTS.iterator(); it.hasNext(); ) {
            int[] p = it.next();
            if (!app.chunkWorld.isAreaLoaded(p[0], p[2], 1)) continue;
            it.remove();
            MarshintineRails.Cart c = new MarshintineRails.Cart(p[0] + 0.5, p[1] + 0.0625, p[2] + 0.5, true);
            carts.add(c);
            List<int[]> loot = MarshintineLootEngine.roll(MarshintineDeepStructures.CART_LOOT, new Random(app.activeRealmSeed ^ (p[0] * 31L + p[2] * 17L + p[1])), null);
            for (int[] st : loot) l.mech.insert(c.key(), st[0], Math.max(1, st[1]), 0);
        }
        // minecarts
        Set<Long> occupied = new HashSet<>();
        for (MarshintineRails.Cart c : carts) {
            if (Math.abs(c.x - app.px) > 96 || Math.abs(c.z - app.pz) > 96 || !app.chunkWorld.isAreaLoaded((int) Math.floor(c.x), (int) Math.floor(c.z), 1)) continue;
            if (c == ridingCart) {
                double yr = Math.toRadians(app.yaw);
                if (fwd && c.speed < 3) MarshintineRails.push(c, Math.sin(yr), -Math.cos(yr), 3 * dt);
                if (bck) c.speed = Math.max(0, c.speed - 6 * dt);
            } else {   // walking into a cart shoves it
                double dx = c.x - app.px, dz = c.z - app.pz, d = Math.hypot(dx, dz);
                if (d < 0.9 && Math.abs(c.y - app.py) < 1.2 && Math.hypot(app.vx, app.vz) > 0.5) MarshintineRails.push(c, app.vx, app.vz, 4 * dt);
            }
            double sp = c.speed;
            MarshintineRails.tick(c, railWorld, dt, occupied);
            if (c.hurt > 0) c.hurt -= dt;
            c.light = MarshintineEntityLight.sample(app.chunkWorld, c.x, c.y + 0.4, c.z, app.px, app.py, app.pz, app.menu.invIds[app.selectedSlot], (float) app.worldTime);
            if (sp > 1 && c.onRail) { cartSound -= dt; if (cartSound <= 0) { cartSound = 0.35f; SoundEngine.playMachine("cart", dist(c.x, c.y, c.z)); } }
        }
        // carts bump into each other
        for (int i = 0; i < carts.size(); i++) for (int j = i + 1; j < carts.size(); j++) {
            MarshintineRails.Cart a = carts.get(i), b = carts.get(j);
            if (Math.abs(a.y - b.y) > 1 || Math.hypot(a.x - b.x, a.z - b.z) > 0.95) continue;
            double s = (a.speed + b.speed) / 2;
            MarshintineRails.push(b, b.x - a.x, b.z - a.z, s * 0.6); MarshintineRails.push(a, a.x - b.x, a.z - b.z, s * 0.6);
        }
        MarshintineRails.updateDetectors(railWorld, detectorsOn, occupied);
        if (ridingCart != null) {
            if (sneak || !carts.contains(ridingCart)) {
                MarshintineRails.Cart c = ridingCart; ridingCart = null;
                if (c != null) { app.py = MarshintineRails.seatY(c) + 0.6; app.px = c.x + 0.8; }
            } else { app.px = ridingCart.x; app.py = MarshintineRails.seatY(ridingCart); app.pz = ridingCart.z; app.vx = app.vz = 0; app.vy = 0; }
        }
        // fireworks
        fireworks.tick(dt);
        for (double[] b : fireworks.bursts) SoundEngine.playMachine("burst", dist(b[0], b[1], b[2]));
        // blasting debris
        for (int[] b : l.mech.blasted) if (Math.random() < 0.3) {
            MarshintineFireworks.Spark s = new MarshintineFireworks.Spark();
            s.x = b[0] + 0.5; s.y = b[1] + 0.5; s.z = b[2] + 0.5; s.vx = (Math.random() - 0.5) * 4; s.vy = 3 + Math.random() * 3; s.vz = (Math.random() - 0.5) * 4;
            s.life = s.max = 1f; s.r = 0.45f; s.g = 0.42f; s.b = 0.40f; fireworks.sparks.add(s);
        }
        // monster cages near the player
        cageScan -= dt;
        if (cageScan <= 0) { cageScan = 0.5f; scanCages(); }
        for (int[] c : nearCages) {
            if ((app.chunkWorld.getBlockIfLoaded(c[0], c[1], c[2]) & 0xFF) != MarshintineNewBlocks.MONSTER_CAGE) continue;
            int kind = app.chunkWorld.getMeta(c[0], c[1], c[2]) & 31;
            if (GameOptions.effectiveDifficulty() == 0 && MarshintineHostiles.isHostile(kind)) continue;   // peaceful
            int n = cageEngine.tick(cageHost, c[0], c[1], c[2], kind, app.px, app.py, app.pz, dt);
            if (n > 0) SoundEngine.playMachine("cage", dist(c[0], c[1], c[2]));
            if (MarshintineMonsterCage.active(c[0], c[1], c[2], app.px, app.py, app.pz) && Math.random() < dt * 6)
                embers.add(new float[]{c[0] + 0.2f + (float) Math.random() * 0.6f, c[1] + 0.1f, c[2] + 0.2f + (float) Math.random() * 0.6f, 1f});
        }
        for (Iterator<float[]> it = embers.iterator(); it.hasNext(); ) { float[] e = it.next(); e[1] += dt * 0.7f; e[3] -= dt; if (e[3] <= 0) it.remove(); }
        // cobwebs hold whatever walks into them
        int bx = (int) Math.floor(app.px), bz = (int) Math.floor(app.pz), by = (int) Math.floor(app.py);
        inWeb = isWeb(bx, by, bz) || isWeb(bx, by + 1, bz);
        if (inWeb) { app.vx *= 0.25; app.vz *= 0.25; app.vy = Math.max(app.vy * 0.25, -1.0); }
        for (MarshintineGameApp.MobEntity m : app.mobs) if (isWeb((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z)) && m.kind != MarshintineHostiles.CRAG_SPIDER) { m.vx *= 0.3; m.vz *= 0.3; }
    }

    boolean isWeb(int x, int y, int z) { return y >= InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y && (app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF) == MarshintineNewBlocks.COBWEB; }

    void scanCages() {
        nearCages.clear();
        int cx = (int) Math.floor(app.px), cy = (int) Math.floor(app.py), cz = (int) Math.floor(app.pz);
        for (int x = cx - 18; x <= cx + 18; x++) for (int z = cz - 18; z <= cz + 18; z++)
            for (int y = Math.max(InfiniteChunkWorld.MIN_Y, cy - 18); y <= Math.min(InfiniteChunkWorld.MAX_Y - 1, cy + 18); y++)
                if ((app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF) == MarshintineNewBlocks.MONSTER_CAGE) { nearCages.add(new int[]{x, y, z}); if (nearCages.size() >= 16) return; }
    }

    // ------------------------------------------------------------------------------------------
    // Using things
    // ------------------------------------------------------------------------------------------

    /** Right-click: carts, rockets, name tags, lighting charges, sensors and machine screens. True when handled. */
    boolean rightClick(long win) {
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        double[] d = app.lookDir(); double ey = app.py + app.eyeHeight();
        if (ridingCart != null) { ridingCart = null; app.py += 0.9; app.px += Math.sin(Math.toRadians(app.yaw)) * 1.0; app.pz -= Math.cos(Math.toRadians(app.yaw)) * 1.0; return true; }
        MarshintineRails.Cart aimed = MarshintineRails.aimed(carts, app.px, ey, app.pz, d[0], d[1], d[2], 4.0);
        if (aimed != null) {
            if (aimed.chest) { openContainer(win, aimed.key()); return true; }
            ridingCart = aimed; app.chat.addMessage("IN THE MINECART - W TO PUSH, S TO BRAKE, SNEAK TO GET OUT"); return true;
        }
        int[] t = app.targetBlock;
        int tid = t == null ? 0 : app.chunkWorld.getBlockIfLoaded(t[0], t[1], t[2]) & 0xFF;
        if (held == 286 || held == 287) {   // put a cart on a rail
            if (tid != MarshintineNewBlocks.RAIL) return false;
            carts.add(new MarshintineRails.Cart(t[0] + 0.5, t[1] + 0.0625, t[2] + 0.5, held == 287));
            app.consumeHeld(); SoundEngine.playBlock(3, false); app.swingTimer = 1f; return true;
        }
        if (held == MarshintineFireworks.ROCKET) {
            int tag = app.menu.invTags[app.selectedSlot];
            double lx, ly, lz;
            if (app.placeBlock != null) { lx = app.placeBlock[0] + 0.5; ly = app.placeBlock[1] + 0.1; lz = app.placeBlock[2] + 0.5; }
            else { lx = app.px + d[0] * 1.5; ly = ey + d[1] * 1.5; lz = app.pz + d[2] * 1.5; }
            host.launchRocket(tag, lx, ly, lz, 0, 0, 0);
            app.consumeHeld(); app.swingTimer = 1f; return true;
        }
        if (held == 293) {   // name tag
            MarshintineGameApp.MobEntity m = aimedMob(d, ey, 4.0);
            if (m == null) return false;
            if (m.name == null) {
                m.name = NAMES[Math.floorMod((int) (m.x * 31 + m.z * 17 + app.worldRng.nextInt(1000)), NAMES.length)];
                app.chat.addMessage("YOU NAME THE " + MarshintineMobTuning.NAMES[Math.max(0, Math.min(MarshintineMobTuning.NAMES.length - 1, m.kind))].toUpperCase(Locale.ROOT).replace('_', ' ') + " " + m.name.toUpperCase(Locale.ROOT));
                app.consumeHeld(); SoundEngine.playPop();
            } else app.chat.addMessage("THIS ONE IS ALREADY CALLED " + m.name.toUpperCase(Locale.ROOT));
            return true;
        }
        if (t == null) return false;
        if (tid == MarshintineNewBlocks.BLASTING_CHARGE && held == MarshintineItemRegistry.FLINT_AND_STEEL) {
            app.logic().mech.prime(t[0], t[1], t[2], MarshintineMechanisms.FUSE_SECONDS);
            app.swingTimer = 1f; return true;
        }
        if (tid == MarshintineNewBlocks.SENSOR) {
            if (app.logic().mech.toggleSensor(t[0], t[1], t[2])) {
                boolean night = MarshintineBlockStates.sensorKind(app.chunkWorld.getMeta(t[0], t[1], t[2])) == 1;
                app.chat.addMessage(night ? "SENSOR: NIGHT MODE" : "SENSOR: DAYLIGHT MODE"); SoundEngine.playMachine("click", 0); return true;
            }
            return false;
        }
        if (tid == MarshintineNewBlocks.HOPPER || tid == MarshintineNewBlocks.DISPENSER) { openContainer(win, MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(t[0], t[1], t[2]))); return true; }   // maintenance 2026-12-25: per world
        return false;
    }

    MarshintineGameApp.MobEntity aimedMob(double[] d, double ey, double reach) {
        MarshintineGameApp.MobEntity best = null; double bt = reach;
        for (MarshintineGameApp.MobEntity m : app.mobs) {
            double tt = MarshintineRails.rayBox(app.px, ey, app.pz, d[0], d[1], d[2], m.x - 0.45, m.y, m.z - 0.45, m.x + 0.45, m.y + 1.4, m.z + 0.45);
            if (tt >= 0 && tt < bt) { bt = tt; best = m; }
        }
        return best;
    }

    void openContainer(long win, String key) {
        app.menu.activeChestKey = key;
        app.menu.screen = BetaMenuSystem.Screen.CHEST_UI;
        app.cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); app.firstMouse = true;
    }

    /** Left-click on a cart: three hits break it into its item (a chest cart spills its load). */
    boolean leftClick() {
        double[] d = app.lookDir(); double ey = app.py + app.eyeHeight();
        MarshintineRails.Cart c = MarshintineRails.aimed(carts, app.px, ey, app.pz, d[0], d[1], d[2], 4.0);
        if (c == null || c == ridingCart) return false;
        c.hurt = 0.3f; SoundEngine.playBlock(3, true); app.swingTimer = 1f;
        if (++c.hits >= 3 || app.creative) { carts.remove(c); breakCart(c); }
        return true;
    }

    void breakCart(MarshintineRails.Cart c) {
        if (!app.creative) app.drops.add(new MarshintineGameApp.ItemDrop(c.chest ? 287 : 286, c.x, c.y + 0.4, c.z));
        spill(c.key(), c.x, c.y + 0.4, c.z);
    }

    /** Drops a container's items (hopper, dispenser or chest cart) and forgets it. */
    void spill(String key, double x, double y, double z) {
        int[] ids = app.menu.chestIds.remove(key), cnt = app.menu.chestCounts.remove(key), tags = app.menu.chestTags.remove(key);
        if (ids == null || cnt == null) return;
        if (app.social != null) app.social.containerChanged(key);   // maintenance 2026-12-30: co-op players forget it too (a guest breaking a shared chest left the host's copy to be spilled again)
        for (int i = 0; i < ids.length; i++) for (int k = 0; k < cnt[i] && ids[i] != 0; k++) {
            MarshintineGameApp.ItemDrop dr = new MarshintineGameApp.ItemDrop(ids[i], x, y, z); dr.tag = tags == null ? 0 : tags[i]; app.drops.add(dr);
        }
    }

    /** v0.1.253: what this player kept at a place in the stores each player keeps for themselves (a pot's or plate's food,
     *  a rack's hangings, a jar's food, a flower pot's plant, a millstone's or saw bench's load, a smokehouse's or bloomery's
     *  contents), as {id, count, tag} stacks, forgetting it. Shared records (chests, sorting gates, benches) aren't here. */
    static List<int[]> keptAt(String key) {
        List<int[]> out = new ArrayList<>();
        for (int[] d : MarshintineLarder.broken(key)) out.add(new int[]{d[0], d[1], 0});
        for (int[] d : MarshintineDrying.broken(key)) out.add(new int[]{d[0], 1, 0});
        for (int[] d : MarshintineBottles.broken(key)) out.add(new int[]{d[0], d[1], 0});
        int plant = MarshintinePottery.broken(key); if (plant != 0) out.add(new int[]{plant, 1, 0});
        for (int[] d : MarshintineIndustry.broken(key)) out.add(new int[]{d[0], d[1], 0});
        for (int[] d : MarshintineSmokeworks.broken(key)) out.add(new int[]{d[0], d[1], 0});
        return out;
    }
    /** v0.1.253: someone else in co-op broke the block at (x, y, z): what this player kept there drops for them to pick up,
     *  instead of staying keyed at the empty place (to come back if something is built there). */
    void remoteCleared(int x, int y, int z) {
        for (int[] d : keptAt(MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5));
    }

    /** After a v0.1.7 block was broken. */
    void onBroken(int id, int meta, int x, int y, int z) {
        MarshintineStaging.dirty(x, y, z);   /* v0.1.218 staging it held may come down */
        MarshintineTorches.popAround(app, x, y, z);   /* v0.1.149: torches standing on it or hung on it come off */
        if (id == MarshintineMasonry.HOST) MarshintineMasonryPlay.broken(app, meta, x, y, z);   /* v0.1.160 a carved block gives back its shape or its stone */
        MarshintineLamps.broken(app, id, meta, x, y, z);   /* v0.1.151 the rest of a group of candles */
        if (id == MarshintineStates114.STONE_HOST) MarshintineBees.broken(app, meta, x, y, z);   /* v0.1.150 a broken hive lets its bees out, or keeps them with Silk Touch */
        if (id == MarshintineNewBlocks.PISTON || id == MarshintineNewBlocks.PISTON_HEAD) app.logic().mech.onBroken(x, y, z, id, meta);
        if (id == MarshintineNewBlocks.RAIL) MarshintineRails.reshapeAround(railWorld, x, y, z);
        if (id == MarshintineNewBlocks.HOPPER || id == MarshintineNewBlocks.DISPENSER) spill(MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(x, y, z)), x + 0.5, y + 0.4, z + 0.5);   // maintenance 2026-12-25: per world
        if (id == MarshintineStates114.STONE_HOST && MarshintineLibrary.isState(meta)) { String k = MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(x, y, z)); spill(k, x + 0.5, y + 0.4, z + 0.5); app.social.containerChanged(k); }   /* v0.1.142 shelves and lecterns spill their books */
        if (id == MarshintineJukebox.JUKEBOX) MarshintineJukebox.onBroken(app, meta, x, y, z);   // v0.1.12 the disc pops out
        if (MarshintineChests.isChest(id)) MarshintineChests.broken(app.chestCells, x, y, z, meta);   /* v0.1.165 its partner is a single chest again */
        if (MarshintineChests.isChest(id)) {   /* v0.1.166 a tiered chest spills every page and gives back its bands */
            String base = MarshintineStorage.chestKey(x, y, z);
            for (int pg = 1; pg < 4; pg++) spill(MarshintineChests.pageKey(base, pg), x + 0.5, y + 0.4, z + 0.5);
            if (!app.creative) for (int b : MarshintineChests.refund(meta)) app.drops.add(new MarshintineGameApp.ItemDrop(b, x + 0.5, y + 0.4, z + 0.5));
        }
        for (int[] d : MarshintineLarder.broken(MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.5, z + 0.5));   /* v0.1.185 a pot spills what's in it, a plate its food */
        for (int[] d : MarshintineDrying.broken(MarshintineStorage.chestKey(x, y, z))) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.6, z + 0.5));   /* v0.1.182 a rack drops what hangs on it */
        for (int[] d : MarshintineBottles.broken(MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5));   /* v0.1.181 a jar spills its food */
        { int plant = MarshintinePottery.broken(MarshintineStorage.chestKey(x, y, z)); if (plant != 0) app.drops.add(new MarshintineGameApp.ItemDrop(plant, x + 0.5, y + 0.4, z + 0.5)); }   /* v0.1.180 a flower pot gives back its plant */
        for (int[] d : MarshintineIndustry.broken(MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5));   /* v0.1.222 a millstone or saw bench spills its load */
        for (int[] d : MarshintineSmokeworks.broken(MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5));   /* v0.1.177 a smokehouse or bloomery spills what it held */
        if (MarshintineKilns.isKiln(id)) for (int[] d : MarshintineKilns.broken(app.menu, MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add(new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5));   /* v0.1.164 a kiln spills what it held */
        if (MarshintineWaystations.isWay(id, meta)) MarshintineWaystations.broken(app, meta, x, y, z);   /* v0.1.146 both halves go; it leaves the network */
        // v0.1.13: frames, racks and armor stands let their items fall; barrels and crates spill like chests
        for (int[] d : app.display.broken(id, meta, x, y, z)) { MarshintineGameApp.ItemDrop dr = new MarshintineGameApp.ItemDrop(d[0], x + 0.5, y + 0.4, z + 0.5); dr.tag = d[2]; app.drops.add(dr); }
        if (id == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_BANNER_FOOT && (app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF) == MarshintineNewBlocks.STANDING_STONE && app.chunkWorld.getMeta(x, y + 1, z) == MarshintineDecor.SHAPE_BANNER_TOP) app.chunkWorld.setBlock(x, y + 1, z, 0);   /* v0.1.153 both halves of a banner go */
        if (id == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_BANNER_TOP && (app.chunkWorld.getBlockIfLoaded(x, y - 1, z) & 0xFF) == MarshintineNewBlocks.STANDING_STONE && app.chunkWorld.getMeta(x, y - 1, z) == MarshintineDecor.SHAPE_BANNER_FOOT) app.chunkWorld.setBlock(x, y - 1, z, 0);
        if (id == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_STAND_FOOT
                && (app.chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF) == MarshintineNewBlocks.STANDING_STONE && app.chunkWorld.getMeta(x, y + 1, z) == MarshintineDecor.SHAPE_STAND_TOP) app.chunkWorld.setBlock(x, y + 1, z, 0);
        if (id == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_STAND_TOP
                && (app.chunkWorld.getBlockIfLoaded(x, y - 1, z) & 0xFF) == MarshintineNewBlocks.STANDING_STONE && app.chunkWorld.getMeta(x, y - 1, z) == MarshintineDecor.SHAPE_STAND_FOOT) {
            app.chunkWorld.setBlock(x, y - 1, z, 0);
            if (!app.creative) app.drops.add(new MarshintineGameApp.ItemDrop(MarshintineDecor.ARMOR_STAND, x + 0.5, y - 0.6, z + 0.5));
        }
        if (id == MarshintineDecor.WOOD_HOST && (meta == MarshintineDecor.WOOD_BARREL || meta == MarshintineDecor.WOOD_CRATE)) spill(MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(x, y, z)), x + 0.5, y + 0.4, z + 0.5);
        if (id == 14) {   // visual polish: a broken chest spills its own load (rolling unopened loot first) and forgets it
            app.rollLootForChest(x, y, z);
            MarshintineLootEngine.PENDING_CHEST_LOOT.remove(MarshintineStorage.chestKey(x, y, z));
            spill(MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(x, y, z)), x + 0.5, y + 0.4, z + 0.5);   /* v0.1.122 */
        }
    }

    /** The item a broken v0.1.7 block drops (0 = nothing, -1 = the default drop). */
    static int dropFor(int id, int meta) {
        return switch (id) {
            case MarshintineNewBlocks.MONSTER_CAGE -> 0;
            case MarshintineNewBlocks.RAIL -> switch (MarshintineBlockStates.railKind(meta)) { case 1 -> 288; case 2 -> 289; default -> 246; };
            case MarshintineNewBlocks.PISTON -> (meta & MarshintineBlockStates.PISTON_STICKY) != 0 ? 290 : 248;
            case MarshintineNewBlocks.PISTON_HEAD -> 0;
            case MarshintineNewBlocks.DISPENSER -> (meta & MarshintineBlockStates.DISP_DROPPER) != 0 ? 291 : 251;
            case MarshintineNewBlocks.SENSOR -> MarshintineBlockStates.sensorKind(meta) == 2 ? 292 : MarshintineBlockStates.sensorKind(meta) == 3 ? MarshintineBaa.WIND_VANE : 252;
            // v0.1.12: each standing-stone state gives back its own item (the runestone block and cauldron used to come back as megaliths)
            case MarshintineNewBlocks.LILY_PAD -> MarshintineDecor.mountKind(id, meta) != 0 ? MarshintineDecor.dropFor(id, meta) : (meta & MarshintineBlockStates.SNOW_LAYER) != 0 ? 0 : -1;   // snow layers melt away in the hand
            case MarshintineNewBlocks.STANDING_STONE -> switch (meta) { case MarshintineBlockStates.STONE_RUNESTONE -> 294; case MarshintineBlockStates.STONE_CAULDRON -> 295;
                case MarshintineBlockStates.STONE_LIFT -> MarshintineBaa.CAIRN_LIFT; case MarshintineBlockStates.STONE_POT -> MarshintineBaa.STEW_POT; default -> MarshintineDecor.dropFor(id, meta); };
            default -> MarshintineDecor.dropFor(id, meta);   // v0.1.13 architecture states (-1 when not one of them)
        };
    }

    /** State of a v0.1.7 block placed from an item (Integer.MIN_VALUE when it isn't one of them). */
    int placeMeta(int block, int itemMeta, int dx, int dy, int dz, int bx, int by, int bz) {
        int f6 = MarshintineBlockStates.facing6FromLook(app.yaw, app.pitch);
        int decor = MarshintineDecor.placeState(block, itemMeta, MarshintineBlockStates.facingFromYaw(app.yaw), dx, dy, dz);   // v0.1.13
        if (decor != Integer.MIN_VALUE && block != MarshintineNewBlocks.STANDING_STONE && block != MarshintineNewBlocks.SENSOR) return decor;
        return switch (block) {
            case MarshintineNewBlocks.RAIL -> {
                int shape = MarshintineRails.pickShape(railWorld, bx, by, bz, MarshintineBlockStates.railKind(itemMeta) != 0,
                        MarshintineBlockStates.facingFromYaw(app.yaw) % 2 == 0 ? MarshintineBlockStates.RAIL_NS : MarshintineBlockStates.RAIL_EW);
                yield itemMeta | shape;
            }
            case MarshintineNewBlocks.PISTON -> (f6 ^ 1) | itemMeta;          // faces back towards the player, like a placed piston should
            case MarshintineNewBlocks.DISPENSER -> (f6 ^ 1) | itemMeta;
            case MarshintineNewBlocks.HOPPER -> dy != 0 ? 0 : (dz < 0 ? 2 : dz > 0 ? 3 : dx < 0 ? 4 : 5);
            case MarshintineNewBlocks.SENSOR -> itemMeta;
            case MarshintineNewBlocks.STANDING_STONE -> itemMeta;   // runestone blocks, cauldrons, Cairn Lifts and Stew Pots could not be placed before
            case MarshintineNewBlocks.SPELEOTHEM -> dy > 0 ? MarshintineBlockStates.SPEL_HANGING | 2 : 2;
            case MarshintineNewBlocks.MONSTER_CAGE -> MarshintineMobTuning.kindOf("drovi") & 31;
            default -> Integer.MIN_VALUE;
        };
    }

    // ------------------------------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------------------------------

    void render(float viewDist) {
        renderCarts(viewDist);
        renderPrimed();
        renderCages();
        renderSparks();
    }

    void renderCarts(float viewDist) {
        if (carts.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        float[][] parts = {
                {-0.48f, 0.10f, -0.62f, 0.48f, 0.18f, 0.62f},
                {-0.48f, 0.18f, -0.62f, -0.40f, 0.70f, 0.62f}, {0.40f, 0.18f, -0.62f, 0.48f, 0.70f, 0.62f},
                {-0.40f, 0.18f, -0.62f, 0.40f, 0.70f, -0.54f}, {-0.40f, 0.18f, 0.54f, 0.40f, 0.70f, 0.62f},
                {-0.50f, 0.00f, -0.50f, -0.42f, 0.14f, -0.30f}, {0.42f, 0.00f, -0.50f, 0.50f, 0.14f, -0.30f},
                {-0.50f, 0.00f, 0.30f, -0.42f, 0.14f, 0.50f}, {0.42f, 0.00f, 0.30f, 0.50f, 0.14f, 0.50f}};
        for (MarshintineRails.Cart c : carts) {
            if (Math.hypot(c.x - app.px, c.z - app.pz) > viewDist) continue;
            float light = Math.min(1.2f, c.light * (c.hurt > 0 ? 1.4f : 1f));
            glPushMatrix(); glTranslated(c.x, c.y, c.z); glRotatef(-c.yaw, 0, 1, 0); glRotatef(c.pitch, 1, 0, 0);
            for (int i = 0; i < parts.length; i++) {
                float[] p = parts[i];
                glPushMatrix(); glTranslatef(p[0], p[1], p[2]); glScalef(p[3] - p[0], p[4] - p[1], p[5] - p[2]);
                app.drawLitCube(i >= 5 ? 170 : 66, light, c.x, c.z);
                glPopMatrix();
            }
            if (c.chest) { glPushMatrix(); glTranslatef(-0.38f, 0.2f, -0.38f); glScalef(0.76f, 0.76f, 0.76f); app.drawLitCube(14, light, c.x, c.z); glPopMatrix(); }
            glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    void renderPrimed() {
        List<MarshintineMechanisms.Primed> ps = app.logic().mech.primed;
        if (ps.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT | GL_COLOR_BUFFER_BIT);
        for (MarshintineMechanisms.Primed p : ps) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(p.fuse * 18));
            float swell = 1f + (p.fuse < 1 ? (1 - p.fuse) * 0.12f : 0);
            glPushMatrix(); glTranslated(p.x, p.y, p.z); glScalef(swell, swell, swell); glTranslatef(-0.5f, 0, -0.5f);
            app.drawLitCube(MarshintineNewBlocks.BLASTING_CHARGE, 1f, p.x, p.z);
            if (pulse > 0.5f) {   // white flash
                glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
                glColor4f(1f, 1f, 1f, (pulse - 0.5f) * 1.2f);
                cubeQuads(-0.01f, -0.01f, -0.01f, 1.01f, 1.01f, 1.01f);
                glDisable(GL_BLEND);
            }
            glPopMatrix();
        }
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** The creature spinning inside each nearby cage and the embers around it. */
    void renderCages() {
        if (nearCages.isEmpty() && embers.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D);
        for (int[] c : nearCages) {
            if ((app.chunkWorld.getBlockIfLoaded(c[0], c[1], c[2]) & 0xFF) != MarshintineNewBlocks.MONSTER_CAGE) continue;
            int kind = app.chunkWorld.getMeta(c[0], c[1], c[2]) & 31;
            float[] col = MarshintineHostiles.isHostile(kind) ? kindColour(kind) : new float[]{0.9f, 0.9f, 0.9f};
            boolean act = MarshintineMonsterCage.active(c[0], c[1], c[2], app.px, app.py, app.pz);
            glPushMatrix(); glTranslated(c[0] + 0.5, c[1] + 0.12, c[2] + 0.5); glRotatef(MarshintineMonsterCage.spin(time, act), 0, 1, 0);
            glColor3f(col[0] * 0.8f, col[1] * 0.8f, col[2] * 0.8f); cubeQuads(-0.12f, 0.0f, -0.08f, 0.12f, 0.34f, 0.08f);   // body
            glColor3f(col[0], col[1], col[2]); cubeQuads(-0.10f, 0.34f, -0.10f, 0.10f, 0.54f, 0.10f);                     // head
            glColor3f(col[0] * 0.6f, col[1] * 0.6f, col[2] * 0.6f); cubeQuads(-0.10f, -0.10f, -0.04f, -0.02f, 0.0f, 0.04f); cubeQuads(0.02f, -0.10f, -0.04f, 0.10f, 0.0f, 0.04f);
            glPopMatrix();
        }
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glBegin(GL_QUADS);
        for (float[] e : embers) {
            float a = Math.min(1f, e[3]), r = 0.035f;
            glColor4f(1f, 0.45f + 0.3f * a, 0.1f, a);
            glVertex3f(e[0] - r, e[1] - r, e[2]); glVertex3f(e[0] + r, e[1] - r, e[2]); glVertex3f(e[0] + r, e[1] + r, e[2]); glVertex3f(e[0] - r, e[1] + r, e[2]);
            glVertex3f(e[0], e[1] - r, e[2] - r); glVertex3f(e[0], e[1] - r, e[2] + r); glVertex3f(e[0], e[1] + r, e[2] + r); glVertex3f(e[0], e[1] + r, e[2] - r);
        }
        glEnd();
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    static float[] kindColour(int kind) {
        return switch (kind) {
            case MarshintineHostiles.DROVI -> new float[]{0.45f, 0.55f, 0.38f};
            case MarshintineHostiles.SKELETON -> new float[]{0.90f, 0.88f, 0.80f};
            case MarshintineHostiles.BOG_SLIME -> new float[]{0.40f, 0.75f, 0.35f};
            case MarshintineHostiles.CRAG_SPIDER -> new float[]{0.30f, 0.26f, 0.28f};
            case MarshintineHostiles.LOST_MINER, MarshintineHostiles.PALE_MINER -> new float[]{0.70f, 0.66f, 0.60f};
            case MarshintineVoidRifts.RIFTLING, MarshintineVoidRifts.WARDEN -> new float[]{0.72f, 0.42f, 0.95f};   // v0.1.87: the deep and void creatures get their own map colours
            case MarshintineGloomrays.GLOOMRAY -> new float[]{0.24f, 0.78f, 0.68f};
            case MarshintineLanternMoths.MOTH -> new float[]{0.95f, 0.80f, 0.45f};
            case MarshintineRootmother.MOTHER -> new float[]{0.95f, 0.60f, 0.35f};   // v0.1.88
            case MarshintineSkyCreatures.RAM -> new float[]{0.95f, 0.96f, 1.0f};   /* v0.1.99 */
            case MarshintineSkyCreatures.RAY -> new float[]{0.50f, 0.70f, 0.95f};
            case MarshintineSkyCreatures.SHARDLING -> new float[]{0.40f, 0.95f, 0.92f};
            case MarshintineBattleTowers.GOLEM -> new float[]{0.92f, 0.86f, 0.70f};   /* v0.1.101 */
            default -> new float[]{0.62f, 0.50f, 0.78f};
        };
    }

    void renderSparks() {
        List<MarshintineFireworks.Spark> sp = fireworks.sparks;
        if (sp.isEmpty() && fireworks.rockets.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE); glDepthMask(false);
        double yr = Math.toRadians(app.yaw);
        float rx = (float) Math.cos(yr), rz = (float) Math.sin(yr);   // camera right vector (billboards)
        glBegin(GL_QUADS);
        for (MarshintineFireworks.Spark s : sp) {
            if (!MarshintineFireworks.visible(s, time)) continue;
            float a = Math.min(1f, s.life / s.max * 1.6f) * (s.trail ? 0.35f : 1f), r = s.trail ? 0.06f : 0.09f;
            glColor4f(s.r, s.g, s.b, a);
            float x = (float) s.x, y = (float) s.y, z = (float) s.z;
            glVertex3f(x - rx * r, y - r, z - rz * r); glVertex3f(x + rx * r, y - r, z + rz * r); glVertex3f(x + rx * r, y + r, z + rz * r); glVertex3f(x - rx * r, y + r, z - rz * r);
        }
        glEnd();
        glDepthMask(true); glDisable(GL_BLEND);
        for (MarshintineFireworks.Rocket r : fireworks.rockets) {   // the rocket body
            glColor3f(0.75f, 0.2f, 0.2f);
            glPushMatrix(); glTranslated(r.x, r.y, r.z); cubeQuads(-0.06f, -0.2f, -0.06f, 0.06f, 0.2f, 0.06f); glPopMatrix();
        }
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    static void cubeQuads(float x0, float y0, float z0, float x1, float y1, float z1) {
        glBegin(GL_QUADS);
        glVertex3f(x0, y1, z0); glVertex3f(x0, y1, z1); glVertex3f(x1, y1, z1); glVertex3f(x1, y1, z0);
        glVertex3f(x0, y0, z1); glVertex3f(x0, y0, z0); glVertex3f(x1, y0, z0); glVertex3f(x1, y0, z1);
        glVertex3f(x0, y0, z1); glVertex3f(x1, y0, z1); glVertex3f(x1, y1, z1); glVertex3f(x0, y1, z1);
        glVertex3f(x1, y0, z0); glVertex3f(x0, y0, z0); glVertex3f(x0, y1, z0); glVertex3f(x1, y1, z0);
        glVertex3f(x1, y0, z1); glVertex3f(x1, y0, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y1, z1);
        glVertex3f(x0, y0, z0); glVertex3f(x0, y0, z1); glVertex3f(x0, y1, z1); glVertex3f(x0, y1, z0);
        glEnd();
    }

    // ------------------------------------------------------------------------------------------
    // Saving carts (world.dat trailing CART tag)
    // ------------------------------------------------------------------------------------------

    void save(MarshintinePlayerData.World w) {
        for (MarshintineRails.Cart c : carts) w.carts.add(new double[]{c.x, c.y, c.z, c.chest ? 1 : 0, c.id});
    }

    void load(MarshintinePlayerData.World w) {
        carts.clear(); ridingCart = null;
        for (double[] c : w.carts) carts.add(new MarshintineRails.Cart(c[0], c[1], c[2], c[3] != 0, (int) c[4]));
    }
}
