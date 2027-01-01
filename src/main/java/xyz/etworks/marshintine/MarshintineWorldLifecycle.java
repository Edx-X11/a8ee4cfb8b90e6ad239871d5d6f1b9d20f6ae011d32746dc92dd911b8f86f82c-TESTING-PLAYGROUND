package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.*;

/**
 * World lifecycle extraction: spawn/realm initialization, active-realm load/save, async save
 * snapshots and realm switching. All mutable resume/save data is snapshotted on the render thread
 * before being handed to {@link MarshintineSaveManager}, so disk I/O never blocks the main loop.
 */
public final class MarshintineWorldLifecycle {

    private final MarshintineGameApp app;

    public MarshintineWorldLifecycle(MarshintineGameApp app) {
        this.app = app;
    }

    /** Resets the chunk world for the given project, loading the active-realm save or picking a spawn. */
    public void initRealm(RbiContentLoader.LoadedProject proj) {
        if (app.activeRealmName != null) MarshintineRegionStorage.ensureLevelFile(app.activeRealmName, app.activeRealmSeed);   /* v0.1.174: whatever opens a realm (the menu, co-op, the showcase), an older one is moved to the new layout before anything reads it */
        InfiniteChunkWorld chunkWorld = app.chunkWorld;
        chunkWorld.strictAsync = false; // realm setup (spawn search, landmarks) is allowed to generate synchronously
        resetSessionState();
        openRulesAndPacks();   /* v0.1.168: the realm's data packs and game rules, before its land is made */
        chunkWorld.init(proj);
        if (app.activeRealmName != null) app.openCompendium(MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed));   // v0.1.20
        MarshintineVoidNet.state = app.activeRealmName == null ? new MarshintineVoidNet.State() : MarshintineVoidNet.load(MarshintineVoidNet.file(MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed)));   // v0.1.25
        MarshintineUndercityPower.restoreFlicker(null);
        MarshintineUndercityPower.load(app.activeRealmName == null ? null : MarshintineUndercityPower.file(MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed)));   /* v0.1.137 */
        MarshintineNexusHub.load(app.activeRealmName == null ? null : MarshintineNexusHub.file(MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed)));   /* v0.1.138 */
        app.airships.clear(); app.piloting = null;
        if (app.activeRealmName != null) { app.airships.addAll(MarshintineAirships.load(MarshintineAirships.file(MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed)))); for (MarshintineAirships.Ship sh : app.airships) app.nextShipId = Math.max(app.nextShipId, sh.id + 1); }   // v0.1.26
        if (!loadActiveRealm()) {
            app.menu.clearAllItems();   /* v0.1.168: the start the realm was made with (game rules starterKit and bonusBox) */
            if (MarshintineGameRules.current.is("starterKit")) MarshintineWorldStart.giveKit(app.menu.invIds, app.menu.invCounts);
            for (int[] st : MarshintineDataPacks.starterKit()) app.menu.giveOrDrop(st[0], st[1]);
            chunkWorld.settings().preset = MarshintineGameApp.newRealmPreset; MarshintinePresets.applyTo(chunkWorld.settings()); MarshintineTerrainGen.active = chunkWorld.settings();   // v0.1.20 world type
            chunkWorld.settings().structures = MarshintineWorldStart.newRealmStructures; MarshintineWorldStart.applyStructures(chunkWorld.settings());   // v0.1.69
            double[] presetSpawn = MarshintinePresets.spawn(chunkWorld.settings().preset);
            int bestSx = 8, bestSz = 8, bestSy = chunkWorld.findSurfaceY(8, 8);
            // Spawn on dry grass: never in water, on a beach or under the sea
            if (presetSpawn == null)   // v0.1.20: the presets choose their own start
            outerClear:
            for (int rad = 0; rad <= 256; rad += 4) {
                for (int ox = -rad; ox <= rad; ox += 4) {
                    for (int oz = -rad; oz <= rad; oz += 4) {
                        if (Math.max(Math.abs(ox), Math.abs(oz)) != rad) continue;   // walk the ring only
                        int sy = chunkWorld.findSurfaceY(ox, oz);
                        if (sy > InfiniteChunkWorld.SEA_LEVEL + 1 && chunkWorld.getBlock(ox, sy, oz) == MarshintineGameApp.GRASS
                            && chunkWorld.getBlock(ox, sy + 1, oz) == MarshintineGameApp.AIR
                            && chunkWorld.getBlock(ox, sy + 2, oz) == MarshintineGameApp.AIR) {
                            bestSx = ox; bestSz = oz; bestSy = sy;
                            break outerClear;
                        }
                    }
                }
            }
            app.px = bestSx + 0.5; app.pz = bestSz + 0.5; app.py = bestSy + 1.1;
            int cottageY = chunkWorld.findSurfaceY(bestSx + 10, bestSz + 10);
            if (presetSpawn != null) { chunkWorld.getOrCreateChunk(0, 0); chunkWorld.getOrCreateChunk(Math.floorDiv((int) Math.floor(presetSpawn[0]), 16), Math.floorDiv((int) Math.floor(presetSpawn[2]), 16)); app.px = presetSpawn[0]; app.py = presetSpawn[1]; app.pz = presetSpawn[2]; }
            else if (cottageY > InfiniteChunkWorld.SEA_LEVEL && chunkWorld.settings().structures) LandmarkBuilder.buildHighlandCottage(chunkWorld, bestSx + 10, cottageY, bestSz + 10);
            app.spawnX = app.px; app.spawnY = app.py; app.spawnZ = app.pz;
            // v0.1.69: the Skyblock chest, and the Bonus Chest when it was asked for
            if (chunkWorld.settings().preset == MarshintinePresets.SKYBLOCK) MarshintineWorldStart.placeSkyblockChest(chunkWorld, app.menu.chestIds, app.menu.chestCounts);
            else if (MarshintineGameRules.current.is("bonusBox") && !MarshintinePresets.empty(chunkWorld.settings().preset))
                MarshintineWorldStart.placeBonusChest(chunkWorld, (int) Math.floor(app.px), (int) Math.floor(app.py) - 1, (int) Math.floor(app.pz), app.menu.chestIds, app.menu.chestCounts);
        }
        for (int i = 0; i != 10; i++) {
            int mx = (int) app.px - 32 + app.worldRng.nextInt(64), mz = (int) app.pz - 32 + app.worldRng.nextInt(64), my = chunkWorld.findSurfaceY(mx, mz);
            boolean water = chunkWorld.getBlock(mx, my, mz) == MarshintineGameApp.WATER;
            app.mobs.add(new MarshintineGameApp.MobEntity(water || (i % 3 == 0), mx + 0.5, my + (water ? 2.2 : 1.1), mz + 0.5));
        }
        MarshintineBratGlue.worldLoaded(app.activeRealmName);   /* v0.1.148 BratRBI-iAPI */
    }

    /**
     * Snapshots the player (player.dat) and world state (world.dat) on the render thread and writes both into
     * the world's own folder on the save thread. Blocks are saved separately as .rbiregionsxla regions.
     */
    public void saveActiveRealm() {
        if (app.menu == null || app.activeRealmName == null) return;
        final java.nio.file.Path dir = MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed);
        MarshintineCompendium.current.save(MarshintineCompendium.file(dir, MarshintineSession.current.uuid()));   // v0.1.20
        try { MarshintineVoidNet.save(MarshintineVoidNet.file(dir), MarshintineVoidNet.state); } catch (java.io.IOException e) { System.out.println("[VOIDNET] save failed: " + e); }   // v0.1.25
        try { MarshintineNexusHub.save(MarshintineNexusHub.file(dir)); } catch (java.io.IOException e) { System.out.println("[NEXUS] save failed: " + e); }   /* v0.1.138 */
        try { MarshintineUndercityPower.save(MarshintineUndercityPower.file(dir)); } catch (java.io.IOException e) { System.out.println("[UNDERCITY] save failed: " + e); }   /* v0.1.137 */
        MarshintineFarTerrain.save();   /* v0.1.158 */
        MarshintineMasonry.save();   /* v0.1.160 masonry/: carved blocks */
        MarshintineKilns.save(app.menu);   /* v0.1.164 kilns.txt */
        MarshintineSmokeworks.save();   /* v0.1.177 smokeworks.txt */
        MarshintineIndustry.save();   /* v0.1.222 industry.txt */
        MarshintinePottery.save();   /* v0.1.180 flowerpots.txt */
        MarshintineBottles.save();   /* v0.1.181 jars.txt */
        MarshintineDrying.save();   /* v0.1.182 drying.txt */
        MarshintineLarder.save();   /* v0.1.185 larder.txt */
        MarshintineCommandCores.save();   /* v0.1.197 cores.txt */
        MarshintineLeads.save(app);   /* v0.1.201 garrons.txt */
        MarshintineRopes.save();   /* v0.1.204 spans.txt */
        MarshintineWayfinderCompass.save();   /* v0.1.205 compass.txt */
        try { MarshintineAirships.save(MarshintineAirships.file(dir), app.airships); } catch (java.io.IOException e) { System.out.println("[AIRSHIPS] save failed: " + e); }   // v0.1.26
        final MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.x = app.px; p.y = app.py; p.z = app.pz; p.yaw = app.yaw; p.pitch = app.pitch;
        System.arraycopy(app.menu.armorTags, 0, p.armorTags, 0, 4); p.xp = MarshintineExperience.save();   // v0.1.92
        System.arraycopy(app.menu.armorIds, 0, p.armor, 0, 4); p.gameMode = app.gameMode();   // v0.1.6 (v0.1.70: 3 is Spectator)
        p.bonuses = app.veil.bonuses;   // v0.1.9
        p.health = app.playerHealth; p.hunger = app.hungerState.hunger; p.saturation = app.hungerState.saturation; p.exhaustion = app.hungerState.exhaustion;
        System.arraycopy(app.menu.invIds, 0, p.invIds, 0, MarshintinePlayerData.INV_SLOTS);
        System.arraycopy(app.menu.invCounts, 0, p.invCounts, 0, MarshintinePlayerData.INV_SLOTS);
        System.arraycopy(app.menu.backpackIds, 0, p.backpackIds, 0, MarshintinePlayerData.BACKPACK_SLOTS);
        System.arraycopy(app.menu.invTags, 0, p.invTags, 0, MarshintinePlayerData.INV_SLOTS);
        System.arraycopy(app.menu.backpackTags, 0, p.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS);
        System.arraycopy(app.menu.backpackCounts, 0, p.backpackCounts, 0, MarshintinePlayerData.BACKPACK_SLOTS);
        MarshintineStorage.cofferToPlayer(app.menu, p); MarshintineBaubles.toPlayer(app.menu, p);   /* v0.1.112 */    // v0.1.13
        final MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.spawnX = app.spawnX; w.spawnY = app.spawnY; w.spawnZ = app.spawnZ; w.worldTime = (float) app.worldTicks;
        w.mined = BetterStatsTracker.blocksMined; w.placed = BetterStatsTracker.blocksPlaced;
        w.crystals = BetterStatsTracker.crystalsHarvested; w.sheep = BetterStatsTracker.sheepSheared;
        w.slept = BetterStatsTracker.timesSlept; w.enchanted = BetterStatsTracker.itemsEnchanted;
        w.walked = BetterStatsTracker.distanceWalked;
        w.genVersion = app.chunkWorld.settings().genVersion;   // v0.1.14
        w.preset = app.chunkWorld.settings().preset;   // v0.1.20
        w.flags = (app.chunkWorld.settings().structures ? 0 : 1) | 2;   // v0.1.69; v0.1.123: bit 1 = containers, signs and fires are keyed per world
        w.favour = MarshintineShrines.save();   // v0.1.75
        w.anchor = MarshintineRiftcraft.save();   // v0.1.80
        w.rifts = MarshintineVoidRifts.save();   // v0.1.81
        w.deep = MarshintineRootmother.save();   // v0.1.88
        w.ench = MarshintineEnchants.save();   // v0.1.92
        w.towers = MarshintineBattleTowers.save();   /* v0.1.101 */
        w.loaders = MarshintineAstral.save();   /* v0.1.97 chunk loaders */
        w.farm.addAll(MarshintineFarm.save()); w.oldCrops.addAll(MarshintineFarmingEngine.saveCrops()); w.oldTilled.addAll(MarshintineFarmingEngine.TILLED_SOIL);   // v0.1.71
        for (Map.Entry<String, int[]> e : app.menu.chestIds.entrySet()) {
            if (MarshintineStorage.personal(e.getKey())) continue;   // v0.1.13: the Veil Coffer store is saved with the player
            int[] cnts = app.menu.chestCounts.get(e.getKey());
            w.chestIds.put(e.getKey(), e.getValue() != null ? e.getValue().clone() : new int[27]);
            w.chestCounts.put(e.getKey(), cnts != null ? cnts.clone() : new int[27]);
        }
        w.gameMode = app.worldGameMode;
        for (MarshintineCurrach.Boat b : app.currachs.boats) w.boats.add(new double[]{b.x, b.y, b.z, MarshintineCurrach.savedYaw(b)});   // v0.1.19: skiffs tagged in the yaw
        for (MarshintineGameApp.ItemDrop d : app.drops) if (d.blockId != 0 && w.drops.size() < MarshintinePlayerData.MAX_SAVED_DROPS) w.drops.add(new double[]{d.blockId, d.tag, d.x, d.y, d.z});   // v0.1.17: items on the ground
        app.machines.save(w);   // v0.1.7 minecarts
        w.dimension = app.veil.dimension; w.defeated = app.veil.defeated;   // v0.1.9
        for (MarshintineMistyVeil.Portal pt : app.veil.portals) w.portals.add(new int[]{pt.dim, pt.x, pt.y, pt.z, pt.alongX ? 1 : 0});
        if (app.veil.hollowReturn != null) w.portals.add(new int[]{-2, app.veil.hollowReturn[0], app.veil.hollowReturn[1], app.veil.hollowReturn[2], app.veil.hollowReturn.length > 3 ? app.veil.hollowReturn[3] : 0});   // v0.1.46: the last number is the gate's type   // v0.1.22: the gate a Hollow trip returns to
        for (Map.Entry<String, int[]> e : app.menu.chestTags.entrySet()) w.chestTags.put(e.getKey(), e.getValue().clone());
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.tamed) { w.wolves.add(new double[]{m.x, m.y, m.z, m.collar + 16 * (m.coat & 3), m.sitting ? 1 : 0, m.hp < 0 ? MarshintineWildlife.WOLF_TAME_HP : m.hp}); w.wolfDims.add(app.veil.dimension); }
        for (Map.Entry<Integer, java.util.List<MarshintineGameApp.MobEntity>> e : app.veil.parkedWolves.entrySet())   /* v0.1.119: wolves left sitting in other worlds */
            for (MarshintineGameApp.MobEntity m : e.getValue()) { w.wolves.add(new double[]{m.x, m.y, m.z, m.collar + 16 * (m.coat & 3), 1, m.hp < 0 ? MarshintineWildlife.WOLF_TAME_HP : m.hp}); w.wolfDims.add(e.getKey()); }
        w.signs.putAll(app.signs.texts);
        w.fires.putAll(app.campfires.saveState());
        w.pendingLoot.putAll(MarshintineLootEngine.PENDING_CHEST_LOOT);   // visual polish: unopened structure chests survive a save
        for (Map.Entry<String, int[]> e : app.display.data.entrySet()) w.display.put(e.getKey(), e.getValue().clone());   // v0.1.13
        app.mapData.save();   // discovered map pixels and pins (v0.1.5)
        MarshintineScripting.saveState(MarshintinePlayerData.inData(dir, "scripts_state.properties"));   /* v0.1.174 data/ */   // quest progress and game.store_* (v0.1.4)
        final java.util.Map<Integer, String> palette = MarshintineIdPalette.current();   // v0.1.17
        MarshintineSaveManager.submit(() -> {
            try {
                MarshintineIdPalette.write(MarshintineIdPalette.file(dir), palette);
                MarshintinePlayerData.writePlayer(dir, p);
                MarshintinePlayerData.writeWorld(dir, w);
            } catch (Exception e) {
                System.err.println("[SAVE] could not write player/world data: " + e.getMessage());
            }
        });
    }

    /** Loads player.dat and world.dat for the active world. Returns false when this world has no player yet. */
    private boolean loadActiveRealm() {
        java.nio.file.Path dir = MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed);
        MarshintineScripting.loadState(MarshintinePlayerData.inData(dir, "scripts_state.properties"));
        MarshintineBooks.open(dir);                          // v0.1.5: books/book_<id>.dat
        MarshintineFarTerrain.open(dir);                     /* v0.1.158 far_lod/: the land seen, for the far view */
        MarshintineMasonry.openRealm(dir);                   /* v0.1.160 masonry/: carved blocks and the template book */
        MarshintineInk.open(dir);                            /* v0.1.161 signs_ink.txt: glowing and waxed signs */
        MarshintineItemNames.open(dir);                      /* v0.1.162 item_names.txt: names given at the anvil */
        MarshintineKilns.open(dir);                          /* v0.1.164 kilns.txt: each kiln's slots and fire */
        MarshintineSmokeworks.open(dir);                     /* v0.1.177 smokeworks.txt: smokehouses and bloomeries */
        MarshintineIndustry.open(dir);                       /* v0.1.222 industry.txt: millstones and saw benches */
        MarshintinePottery.open(dir);                        /* v0.1.180 flowerpots.txt: what grows in each flower pot */
        MarshintineBottles.open(dir);                        /* v0.1.181 jars.txt: what's in each jar and crock */
        MarshintineLarder.open(dir);                         /* v0.1.185 larder.txt: pots and food set down */
        MarshintineCommandCores.open(dir);                   /* v0.1.197 cores.txt: Command Cores */
        MarshintineLeads.open(dir);                          /* v0.1.201 garrons.txt: led, hitched and won-over creatures */
        MarshintineRopes.open(dir);                          /* v0.1.204 spans.txt: rope and chain fences, string lights */
        MarshintineWayfinderCompass.open(dir);               /* v0.1.205 compass.txt: your mark and where you fell */
        MarshintineDrying.open(dir);                         /* v0.1.182 drying.txt: what hangs on each rack */
        MarshintineWaystations.open(dir);
        MarshintineBees.open(dir);
        MarshintineBanners.open(dir); MarshintineBeds.open(dir);   /* v0.1.153 banners.txt (designs) and beds.txt (colours and sheets) */
        MarshintineLamps.open(app, dir);                     /* v0.1.151 candles.txt: the colours of placed Dyeable Candles */                           /* v0.1.150 bees.txt: the hives and the bees in them */                    /* v0.1.146 waystations.txt and warp_scrolls.txt */
        app.mapData.open(dir, app.activeRealmSeed);          // v0.1.5: maps/region_*.dat and pins
        MarshintinePlayerData.World w = MarshintinePlayerData.readWorld(dir);
        // v0.1.17: the realm's id palette: items whose ids moved since it was saved are renumbered below
        java.util.Map<Integer, Integer> remap = MarshintineIdPalette.open(dir);
        if (!remap.isEmpty()) System.out.println("[IDS] " + remap.size() + " item id(s) renumbered for this realm");
        // v0.1.14: an existing realm keeps the terrain it was made with; a brand-new one gets the current generator
        app.chunkWorld.settings().genVersion = w != null ? w.genVersion : MarshintineWorld114.GEN_VERSION;
        if (w != null) { app.chunkWorld.settings().preset = w.preset; MarshintinePresets.applyTo(app.chunkWorld.settings());   // v0.1.20
            app.chunkWorld.settings().structures = (w.flags & 1) == 0; MarshintineWorldStart.applyStructures(app.chunkWorld.settings()); }   // v0.1.69
        MarshintineStorage.legacyKeys = w != null && (w.flags & 2) == 0;   /* v0.1.123: only a save from before per-world keys may hand its plain keys to other worlds */
        MarshintineTerrainGen.active = app.chunkWorld.settings();
        if (w != null) {
            app.spawnX = w.spawnX; app.spawnY = w.spawnY; app.spawnZ = w.spawnZ; app.worldTicks = MarshintineDayCycle.ticksFromSaved(w.worldTime); app.worldTime = MarshintineDayCycle.sunPhase(app.worldTicks);
            BetterStatsTracker.blocksMined = w.mined; BetterStatsTracker.blocksPlaced = w.placed;
            BetterStatsTracker.crystalsHarvested = w.crystals; BetterStatsTracker.sheepSheared = w.sheep;
            BetterStatsTracker.timesSlept = w.slept; BetterStatsTracker.itemsEnchanted = w.enchanted;
            BetterStatsTracker.distanceWalked = w.walked;
            app.menu.chestIds.putAll(w.chestIds); app.menu.chestCounts.putAll(w.chestCounts);
            for (double[] b : w.boats) app.currachs.boats.add(MarshintineCurrach.fromSaved(b[0], b[1], b[2], (float) b[3]));
            app.machines.load(w);
            app.veil.defeated = w.defeated; app.veil.portals.clear();
            for (int[] pt : w.portals) {
                if (pt[0] == -2) { app.veil.hollowReturn = new int[]{pt[1], pt[2], pt[3], pt.length > 4 ? pt[4] : 0}; continue; }   // v0.1.22
                app.veil.portals.add(new MarshintineMistyVeil.Portal(pt[0], pt[1], pt[2], pt[3], pt[4] != 0));
            }
            if (w.dimension == MarshintineMistyVeil.VEIL) app.veil.switchDimension(MarshintineMistyVeil.VEIL);
            else if (w.dimension == MarshintineOldKeeps.HOLLOW) app.veil.switchDimension(MarshintineOldKeeps.HOLLOW);
            else if (w.dimension == MarshintineSky.SKY) app.veil.switchDimension(MarshintineSky.SKY);   // v0.1.94
            else if (w.dimension == MarshintineNexusHub.NEXUS) app.veil.switchDimension(MarshintineNexusHub.NEXUS);   /* v0.1.138 */
            app.menu.chestTags.putAll(w.chestTags);
            app.veil.parkedWolves.clear();
            boolean dims = w.wolfDims.size() == w.wolves.size();
            for (int i = 0; i < w.wolves.size(); i++) { double[] v = w.wolves.get(i); MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(MarshintineWildlife.WOLF, v[0], v[1], v[2]); m.tamed = true; m.collar = ((int) v[3]) & 15; m.coat = (((int) v[3]) >> 4) & 3; m.styled = true;   /* v0.1.203: the coat rides in the collar's upper bits */ m.sitting = v[4] != 0; m.hp = (float) v[5];
                int d = dims ? w.wolfDims.get(i) : app.veil.dimension;
                if (d == app.veil.dimension) app.mobs.add(m); else app.veil.parkedWolves.computeIfAbsent(d, k -> new java.util.ArrayList<>()).add(m); }   /* v0.1.119: each wolf back in its own world */
            MarshintineLeads.restore(app, app.veil.dimension);   /* v0.1.201 */
            app.signs.texts.putAll(w.signs);
            app.campfires.loadState(w.fires);
            for (Map.Entry<String, String> e : w.pendingLoot.entrySet()) MarshintineLootEngine.PENDING_CHEST_LOOT.putIfAbsent(e.getKey(), e.getValue());
            app.display.data.putAll(w.display);   // v0.1.13 frames, racks and armor stands
            for (double[] d : w.drops) { MarshintineGameApp.ItemDrop it = new MarshintineGameApp.ItemDrop(MarshintineIdPalette.map(remap, (int) d[0]), d[2], d[3], d[4]); it.tag = (int) d[1]; it.vy = 0; app.drops.add(it); }   // v0.1.17
            app.worldGameMode = w.gameMode;
            MarshintineRootmother.load(w.deep);   // v0.1.88
            MarshintineEnchants.load(w.ench);   // v0.1.92: before any item is drawn
            MarshintineBattleTowers.load(w.towers);   /* v0.1.101 */
            MarshintineAstral.load(w.loaders);   /* v0.1.97 */
            MarshintineVoidRifts.load(w.rifts);   // v0.1.79: no rift follows you between realms; v0.1.81: but its count of closed rifts and its Warden do
            MarshintineRiftcraft.load(w.anchor);   // v0.1.80: each realm its own anchor
            MarshintineShrines.load(w.favour);   // v0.1.75: blessings belong to their realm
            MarshintineFarm.load(w.farm); MarshintineFarmingEngine.reset(); MarshintineFarmingEngine.loadCrops(w.oldCrops, w.oldTilled);   // v0.1.71: farms belong to their realm and come back with it
            if (!remap.isEmpty()) {   // v0.1.17
                for (int[] ids : app.menu.chestIds.values()) MarshintineIdPalette.apply(remap, ids);
                MarshintineIdPalette.applyDisplay(remap, app.display.data);
                java.util.Map<String, float[]> fires = app.campfires.saveState(); MarshintineIdPalette.applyFires(remap, fires); app.campfires.loadState(fires);
            }
        } else {   // a brand-new realm: the mode chosen on the Create Realm screen
            MarshintineFarm.reset(); MarshintineFarmingEngine.reset(); MarshintineShrines.reset(); MarshintineVoidRifts.resetRealm(); MarshintineRootmother.reset(); MarshintineRiftcraft.reset(); MarshintineEnchants.resetRealm();   // v0.1.71: no farms carried over from another realm
            app.worldGameMode = MarshintineGameApp.newRealmCreative ? 1 : 0; MarshintineGameApp.newRealmCreative = false;
        }
        app.setGameMode(app.worldGameMode);
        if (MarshintineSingleLife.ended()) app.setGameMode(MarshintineSpectator.EXPLORER);   /* v0.1.169 an ended Single Life opens in Explorer mode */
        MarshintinePlayerData.Player p = MarshintinePlayerData.readPlayer(dir);
        MarshintineExperience.reset();   // v0.1.92: each realm its own levels
        if (p == null) return false;
        MarshintineExperience.load(p.xp);
        app.px = p.x; app.py = p.y; app.pz = p.z;
        if (Float.isFinite(p.yaw) && Float.isFinite(p.pitch)) { app.yaw = p.yaw % 360f; app.pitch = Math.max(-89f, Math.min(89f, p.pitch)); }
        app.playerHealth = p.health > 0 ? p.health : ToolAttributeSystem.maxPlayerHealth;
        app.hungerState.reset();
        app.hungerState.hunger = Math.max(0, Math.min(20, p.hunger));
        app.hungerState.saturation = Float.isNaN(p.saturation) ? Math.min(5f, app.hungerState.hunger) : Math.min(p.saturation, app.hungerState.hunger);
        if (!Float.isNaN(p.exhaustion)) app.hungerState.exhaustion = p.exhaustion;
        app.playerHunger = app.hungerState.hunger;
        System.arraycopy(p.invIds, 0, app.menu.invIds, 0, MarshintinePlayerData.INV_SLOTS);
        System.arraycopy(p.invCounts, 0, app.menu.invCounts, 0, MarshintinePlayerData.INV_SLOTS);
        System.arraycopy(p.backpackIds, 0, app.menu.backpackIds, 0, MarshintinePlayerData.BACKPACK_SLOTS);
        System.arraycopy(p.backpackCounts, 0, app.menu.backpackCounts, 0, MarshintinePlayerData.BACKPACK_SLOTS);
        System.arraycopy(p.invTags, 0, app.menu.invTags, 0, MarshintinePlayerData.INV_SLOTS);
        System.arraycopy(p.backpackTags, 0, app.menu.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS);
        System.arraycopy(p.armor, 0, app.menu.armorIds, 0, 4);
        System.arraycopy(p.armorTags, 0, app.menu.armorTags, 0, 4);   // v0.1.92
        MarshintineStorage.cofferFromPlayer(app.menu, p); MarshintineBaubles.fromPlayer(app.menu, p);   /* v0.1.112 */    // v0.1.13
        if (!remap.isEmpty()) {   // v0.1.17
            MarshintineIdPalette.apply(remap, app.menu.invIds); MarshintineIdPalette.apply(remap, app.menu.backpackIds); MarshintineIdPalette.apply(remap, app.menu.armorIds);
            MarshintineIdPalette.apply(remap, app.menu.packIds);   /* maintenance 2027-01-01: a worn pack's extra slots hold any item */
            for (java.util.Map.Entry<String, int[]> e : app.menu.chestIds.entrySet()) if (MarshintineStorage.personal(e.getKey())) MarshintineIdPalette.apply(remap, e.getValue());
        }
        app.setGameMode(p.gameMode >= 0 ? p.gameMode : app.worldGameMode);   // v0.1.70: Spectator is kept too
        if (MarshintineSingleLife.ended()) app.setGameMode(MarshintineSpectator.EXPLORER);   /* v0.1.169 */
        else if (MarshintineSingleLife.on() && app.gameMode() != MarshintineSpectator.SURVIVAL) app.setGameMode(MarshintineSpectator.SURVIVAL);   /* no way round one life */
        app.veil.bonuses = p.bonuses;   // v0.1.9
        if (w == null) { app.spawnX = app.px; app.spawnY = app.py; app.spawnZ = app.pz; }
        return true;
    }

    /**
     * Clears everything that belongs to the world being left: items, entities, drops, the fluid queue,
     * pending chest loot and per-world subsystems. Called before any world loads and when quitting to the title.
     */
    /**
     * v0.1.168: opens the realm's data packs (moving in any the Create Realm screen collected), reloads the game's data
     * when packs come or go, and loads the realm's game rules.
     */
    void openRulesAndPacks() {
        if (app.activeRealmName == null) return;
        java.nio.file.Path dir = MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed);
        boolean newRealm = !MarshintinePlayerData.hasWorld(dir);   /* v0.1.174 data/world.dat */
        java.nio.file.Path packs = dir.resolve(MarshintineDataPacks.DIR);
        if (newRealm) MarshintineWorldStart.takePendingPacks(packs);
        java.util.List<MarshintineDataPacks.Pack> all = MarshintineDataPacks.activate(packs);
        if (MarshintineDataPacks.any()) {
            MarshintineScripting.reload();
            RbiContentLoader.log("PACKS", MarshintineDataPacks.summary(all));
            if (newRealm) for (java.util.Map.Entry<String, Object> e : MarshintineDataPacks.ruleDefaults().entrySet()) MarshintineGameRules.pending.set(e.getKey(), String.valueOf(e.getValue()));
        } else if (!all.isEmpty()) RbiContentLoader.log("PACKS", MarshintineDataPacks.summary(all));
        { String pal = MarshintineBlockPalette.open(dir); if (pal != null) RbiContentLoader.log("PALETTE", pal); }   /* v0.1.170 the Flattening: names to ids, moved (after a backup) if ids changed */
        MarshintineGameRules.current = MarshintineGameRules.forRealm(dir, newRealm); MarshintineGameRules.currentDir = dir;
        MarshintineGameRules.current.applyToGame();
    }

    public void resetSessionState() {
        if (MarshintineDataPacks.any()) { MarshintineDataPacks.deactivate(); MarshintineScripting.reload(); }   /* v0.1.168: the last realm's packs go */
        else MarshintineDataPacks.deactivate();
        MarshintineGameRules.current = new MarshintineGameRules(); MarshintineGameRules.current.applyToGame(); MarshintineGameRules.currentDir = null;
        if (app.menu != null) app.menu.clearAllItems();
        app.mobs.clear(); app.harpoons.clear(); app.flying = false; app.creative = false;
        app.currachs.boats.clear(); app.riding = null; app.airships.clear(); app.piloting = null;   /* v0.1.26 */ app.signs.texts.clear(); app.campfires.clear();
        app.machines.reset(app.activeRealmSeed);   // v0.1.7 carts, rockets, cages
        app.veil.reset(); app.chunkWorld.dimension = 0; MarshintineRegionStorage.dimension = null;   // v0.1.9
        MarshintineFarTerrain.open(null);   /* v0.1.158 saves and closes the far land */
        MarshintineMasonry.save(); MarshintineMasonry.openRealm(null);   /* v0.1.160 */
        MarshintineInk.open(null);   /* v0.1.161 */
        MarshintineKilns.closeScreen(app.menu); MarshintineKilns.save(app.menu); MarshintineKilns.open(null);   /* v0.1.164 */
        MarshintineSmokeworks.save(); MarshintineSmokeworks.open(null);   /* v0.1.177 */
        MarshintineIndustry.save(); MarshintineIndustry.open(null); MarshintineIndustry.FOUND.clear();   /* v0.1.222 */
        MarshintinePottery.save(); MarshintinePottery.open(null);   /* v0.1.180 */
        MarshintineBottles.save(); MarshintineBottles.open(null);   /* v0.1.181 */
        MarshintineDrying.save(); MarshintineDrying.open(null);   /* v0.1.182 */
        MarshintineLarder.save(); MarshintineLarder.open(null);   /* v0.1.185 */
        MarshintineCommandCores.save(); MarshintineCommandCores.open(null);   /* v0.1.197 */
        MarshintineLeads.save(app); MarshintineLeads.open(null); app.mount = null;   /* v0.1.201 */
        MarshintineRopes.save(); MarshintineRopes.open(null); MarshintineSwingLanterns.FOUND.clear();   /* v0.1.204 */
        MarshintineItemNames.open(null);   /* v0.1.162 */
        app.mapData.open(null, 0L); MarshintineBooks.open(null); MarshintineWaystations.open(null); MarshintineBees.open(null); MarshintineLamps.open(app, null); MarshintineBanners.open(null); MarshintineBeds.open(null); app.thrownEggs.clear(); MarshintinePassiveMobs.pendingDrops.clear();
        app.drops.clear();
        MarshintineFluidEngine.reset();
        MarshintineFallingBlocks.clear();
        MarshintineLootEngine.resetDefaults();
        MarshintineScripting.loadState(null);   // forget the previous world's quest progress
        MarshintineSubsystemOrchestrator.resetAll();
        app.playerHealth = ToolAttributeSystem.maxPlayerHealth;
        app.playerHunger = 20; app.hungerState.reset();
        MarshintineExperience.reset(); MarshintineEnchants.resetRealm();   // v0.1.92
        MarshintineBattleTowers.load(null);   /* v0.1.101 */
        MarshintineAstral.load(null);   /* v0.1.97: no chunk loaders carried over */
        app.worldTicks = 0.0; app.worldTime = MarshintineDayCycle.sunPhase(0.0);
        app.sleepingTimer = 0f;
        app.display.clear();   // v0.1.13 frames, racks and armor stands
        app.vx = app.vy = app.vz = 0;
    }

    /** Queues all realm saves for the active game and waits for the writer thread to finish (window shutdown). */
    public void saveOnExit() {
        MarshintineBratGlue.worldUnloading(app.activeRealmName);   /* v0.1.148 BratRBI-iAPI */
        if (app.menu != null && app.menu.screen != BetaMenuSystem.Screen.TITLE) {
            app.menu.returnAllGridItems();   // the window closed with items on the cursor or in a grid: keep them
            MarshintineRealmStorage.saveRealmState(app.activeRealmName, app.activeRealmSeed, app.px, app.py, app.pz, app.yaw, app.pitch, app.playerHealth, app.playerHunger, 0);
            MarshintineRegionStorage.saveFullRealm(app.activeRealmName, app.activeRealmSeed, app.chunkWorld, app.px, app.py, app.pz, app.yaw, app.pitch, app.playerHealth, app.playerHunger, app.menu.invIds, app.menu.invCounts);
            saveActiveRealm();
        }
        MarshintineSaveManager.shutdown();
    }

    /** Saves realm files when returning to the title screen, then clears the session so nothing carries over. */
    public void saveForQuitToTitle() {
        MarshintineBratGlue.worldUnloading(app.activeRealmName);   /* v0.1.148 BratRBI-iAPI */
        MarshintineRealmStorage.saveRealmState(app.activeRealmName, app.activeRealmSeed, app.px, app.py, app.pz, app.yaw, app.pitch, app.playerHealth, app.playerHunger, 0);
        MarshintineRegionStorage.saveFullRealm(app.activeRealmName, app.activeRealmSeed, app.chunkWorld, app.px, app.py, app.pz, app.yaw, app.pitch, app.playerHealth, app.playerHunger, app.menu.invIds, app.menu.invCounts);
        saveActiveRealm();
        MarshintineSaveManager.flush();
        resetSessionState();
    }

    /** The project for a seed (v0.1.8 co-op guests open the host's seed). */
    public RbiContentLoader.LoadedProject projectFor(long seed) { return projectForSeed(app.baseProject, seed); }

    private static RbiContentLoader.LoadedProject projectForSeed(RbiContentLoader.LoadedProject base, long seed) {
        return new RbiContentLoader.LoadedProject(base.blocksCount(), base.itemsCount(), base.biomesCount(), base.recipesCount(),
                base.achievementsCount(), base.featuresCount(), base.scriptsCount(), base.activeStructures(), base.seaLevel(),
                base.overhangStrength(), base.cavernCarverEnabled(), seed);
    }

    /** Switches to a realm selected in the menu (flushes prior saves, loads realm save, then starts the loading screen). */
    public void launchRealm(BetaMenuSystem.RealmEntry realm, long window) {
        if (MarshintineRegionStorage.isLegacyRealm(realm.name, realm.numericSeed)) {
            // Older worlds are intentionally locked out: refuse to open (and never convert or overwrite) them
            realm.legacy = true;
            app.menu.realmNotice = "\"" + realm.name.toUpperCase() + "\" WAS MADE BEFORE " + MarshintineVersion.UPPER + " AND CANNOT BE OPENED";
            app.menu.screen = BetaMenuSystem.Screen.SELECT_REALM;
            return;
        }
        app.menu.realmNotice = null;
        String moved = MarshintineRegionStorage.ensureLevelFile(realm.name, realm.numericSeed);   /* v0.1.174: an older realm moves to the new layout first (after a backup) */
        app.activeRealmName = realm.name; app.activeRealmSeed = realm.numericSeed;
        RbiContentLoader.LoadedProject lp = projectForSeed(app.baseProject, realm.numericSeed);
        MarshintineSaveManager.flush();
        initRealm(lp);
        MarshintineRegionStorage.openRegions(app.activeRealmName, app.activeRealmSeed, app.chunkWorld);   /* v0.1.176 streamed */
        settleLoadedWater();
        saveActiveRealm();
        if (moved != null) app.chat.addMessage(moved.startsWith("realm moved") ? "THIS REALM WAS MOVED TO THE NEW FOLDER LAYOUT. A COPY OF THE OLD ONE IS IN ITS BACKUPS FOLDER." : "THE REALM COULD NOT BE MOVED TO THE NEW LAYOUT AND WAS LEFT AS IT WAS: " + moved.toUpperCase());
        MarshintineLoadingScreen.startForSpawn(Math.floorDiv((int) Math.floor(app.px), 16), Math.floorDiv((int) Math.floor(app.pz), 16), 1);
        app.menu.returnAllGridItems(); app.menu.screen = BetaMenuSystem.Screen.IN_GAME;
        app.cursorLocked = true; app.firstMouse = true;
        glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
    }

    /** Flowing water was saved as air: forget queued updates, then wake water next to openings in saved chunks. */
    private void settleLoadedWater() {
        MarshintineFluidEngine.reset();
        for (InfiniteChunkWorld.Chunk ch : app.chunkWorld.chunks.values()) {
            if (ch.modified) MarshintineFluidEngine.settleLoadedChunk(app.chunkWorld, ch);
        }
    }

    /** Joins a multiplayer host and loads the matching local realm save. */
    public void joinMultiplayer(String ip, String realmName, long seed, long window) {
        if (MarshintineRegionStorage.isLegacyRealm(realmName, seed)) {
            app.menu.realmNotice = "THE LOCAL COPY OF \"" + realmName.toUpperCase() + "\" IS A LEGACY WORLD AND CANNOT BE OPENED";
            return;
        }
        if (app.net.joinHost(ip)) {
            MarshintineRegionStorage.ensureLevelFile(realmName, seed);   /* v0.1.174: the local copy moves to the new layout too */
            app.activeRealmName = realmName; app.activeRealmSeed = seed;
            RbiContentLoader.LoadedProject lp = projectForSeed(app.baseProject, seed);
            MarshintineSaveManager.flush();
            initRealm(lp);
            MarshintineRegionStorage.openRegions(app.activeRealmName, app.activeRealmSeed, app.chunkWorld);   /* v0.1.176 streamed */
            settleLoadedWater();
            saveActiveRealm();
            MarshintineLoadingScreen.startForSpawn(Math.floorDiv((int) Math.floor(app.px), 16), Math.floorDiv((int) Math.floor(app.pz), 16), 1);
            app.menu.returnAllGridItems(); app.menu.screen = BetaMenuSystem.Screen.IN_GAME;
            app.cursorLocked = true; app.firstMouse = true;
            glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
        }
    }
}
