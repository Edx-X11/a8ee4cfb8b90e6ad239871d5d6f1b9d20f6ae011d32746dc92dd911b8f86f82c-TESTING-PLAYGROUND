package xyz.etworks.marshintine;

import org.lwjgl.glfw.*;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryUtil;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

public final class MarshintineGameApp {
    // Extracted subsystems (rendering, input handling, world lifecycle)
    final MarshintineTerrainRenderer terrainRenderer = new MarshintineTerrainRenderer();
    final MarshintinePostFx postFx = new MarshintinePostFx();   // v0.1.12 bloom and colour-vision filter
    final MarshintineWorldLifecycle worldLifecycle = new MarshintineWorldLifecycle(this);
    private static final float FIXED_PHYSICS_DT = 1.0f / 120.0f;
    private static final int MAX_PHYSICS_STEPS = 8;
    private float physicsAccumulator = 0f;
    private float slowSubsystemsAccum = 0f;
    // State fields below are package-private so the extracted renderer/input/lifecycle collaborators can share them.
    int deepReleaseTick = 0; double grappleVx = 0, grappleVz = 0; float grappleTime = 0f; int sliceOffset = 0; int[] slicePixels = null; int sliceY = Integer.MIN_VALUE, sliceAge = 0;   // v0.1.18
    /** v0.1.18 block lookup over loaded chunks only (rope, grapple, lifts, updrafts, the depth-slice map). */
    // ---- v0.1.19 seasons and thunderstorms ----------------------------------------------------------------------
    MarshintineStratosphere.Storms storms;
    MarshintineStratosphere.Season season() { return MarshintineStratosphere.season((long) Math.floor(worldTicks / MarshintineDayCycle.TICKS_PER_DAY), GameOptions.seasons && MarshintineGameRules.current.is("doSeasons")); }
    /** v0.1.19: Storm Sentinels on the citadel walk-ways and Sky Wisps in the air around it (by day as well: they are not afraid of light). */
    // ---- v0.1.20 Highland Compendium ----------------------------------------------------------------------------
    void openCompendium(java.nio.file.Path realmFolder) {
        MarshintineCompendium c = MarshintineCompendium.load(MarshintineCompendium.file(realmFolder, MarshintineSession.current.uuid()));
        c.onEarned = a -> { chat.addMessage("ADVANCEMENT MADE: " + a.title().toUpperCase(java.util.Locale.ROOT)); SoundEngine.playPop(); social.advancementEarned(a); };
        MarshintineCompendium.current = c;
    }
    float compendiumTimer;
    void compendiumTick() {
        compendiumTimer += 0.5f;
        if (compendiumTimer < 1f) return;
        compendiumTimer = 0f;
        java.util.Set<String> carried = new java.util.HashSet<>();
        for (int i = 0; i < menu.invIds.length; i++) if (menu.invIds[i] != 0 && menu.invCounts[i] > 0) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(menu.invIds[i]); if (d != null) carried.add(d.key); }
        MarshintineCompendium.current.tick(py, (long) Math.floor(worldTicks / MarshintineDayCycle.TICKS_PER_DAY), carried);
    }

    void trySpawnGuardian() {
        double a = worldRng.nextDouble() * Math.PI * 2, r = 16 + worldRng.nextDouble() * 24;
        int x = (int) Math.floor(px + Math.cos(a) * r), z = (int) Math.floor(pz + Math.sin(a) * r);
        if (!chunkWorld.isAreaLoaded(x, z, 1)) return;
        int y;
        if (worldRng.nextBoolean()) { y = chunkWorld.findSurfaceY(x, z) + 1; if (chunkWorld.getBlockIfLoaded(x, y, z) != AIR || chunkWorld.getBlockIfLoaded(x, y + 1, z) != AIR) return; }
        else { y = (int) Math.floor(py) + worldRng.nextInt(17) - 4; if (chunkWorld.getBlockIfLoaded(x, y, z) != AIR) return; }
        int kind = MarshintineStratosphere.guardianAt(chunkWorld.seed(), x, y, z, storms != null && storms.storming);
        if (kind == 0) return;
        if (kind == MarshintineStratosphere.SENTINEL && !MarshintineBlockProps.hasCollision(chunkWorld.getBlockIfLoaded(x, y - 1, z))) return;
        mobs.add(MarshintineHostiles.create(kind, x + 0.5, y, z + 0.5, worldRng));
    }

    void tickStorms(float dt) {
        MarshintineStratosphere.Season se = season();
        if (se != lastSeason) {   // v0.1.19: the land changes colour with the season
            lastSeason = se;
            MarshintineMeshBuilder.seasonTint = se == MarshintineStratosphere.Season.SUMMER ? null : MarshintineStratosphere.foliageTint(se);
            if (chunkWorld != null) for (var rc : chunkWorld.chunks.values()) rc.dirty = true;
        }
        if (storms == null) storms = new MarshintineStratosphere.Storms(chunkWorld.seed());
        int[] at = storms.tick(dt, weather.current == WeatherSystem.Weather.RAIN, season(), px, pz);
        if (!MarshintineHostiles.pendingStrikes.isEmpty()) { at = MarshintineHostiles.pendingStrikes.remove(0); MarshintineHostiles.pendingStrikes.clear(); }   // a Storm Sentinel called it
        if (at == null) return;
        int[] hit = MarshintineStratosphere.strikeTarget(vertBlocks, (x, z) -> {
            for (int y = (int) Math.min(InfiniteChunkWorld.MAX_Y - 1, py + 96); y > py - 96; y--) if (chunkWorld.getBlockIfLoaded(x, y, z) != 0) return y;
            return (int) py - 96;
        }, at[0], at[1]);
        double dist = Math.hypot(hit[0] + 0.5 - px, hit[2] + 0.5 - pz);
        SoundEngine.playThunder(dist);
        lightningFlash = 1f;
        MarshintineMinds.thunder(hit[0] + 0.5, hit[2] + 0.5, mobs, worldRng);   /* v0.1.257 the strike spooks the animals round it */
        bolt = MarshintineStratosphere.boltPath(chunkWorld.seed(), hit[0], hit[1], hit[2]); boltTime = 0.35f;
        if (hit[3] == 1) MarshintineStratosphere.strikeRod(hit[0], hit[1], hit[2]);   // the rod takes it: a 15-strength Marshdust pulse
        else if (dist < 3.0 && Math.abs(hit[1] + 1 - py) < 3.0 && !creative) hurtPlayer(5, "STRUCK BY LIGHTNING");
    }
    float lightningFlash, glideWear;
    java.util.List<double[]> bolt; float boltTime;
    MarshintineStratosphere.Season lastSeason;

    /** A bright jagged bolt for a moment after a strike. */
    void drawBolt() {
        if (bolt == null || boltTime <= 0f) return;
        boltTime -= lastFrameDt;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_LINE_BIT | GL_COLOR_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_FOG); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        float a = Math.max(0f, Math.min(1f, boltTime / 0.35f));
        for (int pass = 0; pass < 2; pass++) {
            glLineWidth(pass == 0 ? 7f : 2.5f);
            if (pass == 0) glColor4f(0.55f, 0.65f, 1f, 0.45f * a); else glColor4f(0.95f, 0.97f, 1f, a);
            glBegin(GL_LINE_STRIP); for (double[] p : bolt) glVertex3d(p[0], p[1], p[2]); glEnd();
        }
        glPopAttrib();
        if (boltTime <= 0f) bolt = null;
    }

    /** The cirrus layer: big soft translucent cells at Y 1100, seen from far below as streaks and from above as a floor of haze. */
    void drawCirrus(float time, float day) {
        if (!MarshintineStratosphere.on(chunkWorld.settings())) return;
        final int cell = 48, n = 22;
        double y = MarshintineStratosphere.CIRRUS_Y;
        int ox = (int) Math.floor(px / cell), oz = (int) Math.floor(pz / cell);
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        float b = Math.max(0.25f, day);
        glBegin(GL_QUADS);
        for (int gx = -n; gx < n; gx++) for (int gz = -n; gz < n; gz++) {
            double x0 = (ox + gx) * cell, z0 = (oz + gz) * cell;
            double c = MarshintineStratosphere.cirrus(activeRealmSeed, x0 + cell / 2.0, z0 + cell / 2.0, time);
            if (c < 0.05) continue;
            double edge = Math.max(Math.abs(gx + 0.5), Math.abs(gz + 0.5)) / n;
            float al = (float) (c * 0.5 * (1 - edge * edge));
            glColor4f(0.96f * b, 0.97f * b, 1f * b, al);
            glVertex3d(x0, y, z0); glVertex3d(x0 + cell, y, z0); glVertex3d(x0 + cell, y, z0 + cell); glVertex3d(x0, y, z0 + cell);
        }
        glEnd();
        glDepthMask(true);
        glPopAttrib();
    }

    final MarshintineVerticality.Blocks vertBlocks = new MarshintineVerticality.Blocks() {
        public int at(int x, int y, int z) { return y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y ? 0 : chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y ? 0 : chunkWorld.getMeta(x, y, z); }
    }; int widgetsTexId = 0, meshPadBaseX = Integer.MIN_VALUE, meshPadBaseZ = Integer.MIN_VALUE; final byte[][][] meshPadBlocks = new byte[18][16][18]; final float[][] meshPadSky = new float[18][18]; double peakFallY = 90.0; boolean wasAirborne = false; float foodSaturationTimer = 0f, foodRegenTick = 0f, passiveSpawnTimer = 0f, submergedAir = 10.0f, drownTick = 0f;
    int chunksRebuiltThisFrame = 0;
    static final byte WOOD = 4, COBALT_ORE = 83, AMETHYST_ORE = 84, COBALT_INGOT = 85, AMETHYST_GEM = 86, ROSE_GOLD = 87, TINKER_STATION = 88, VEIN_HAMMER = 89, EXCAVATOR = 90, CLEAVER = 91, LOOT_BAG = 92, ROSE_CHARM = 93, LANTERN = 82, LUSH_MOSS = 94, GLOW_LICHEN = 95, SULFUR_STONE = 96, CHERRY_LEAVES = 97, GRAVEL = 98, SUGAR_REEDS = 99, HEATHER_FERN = 100, BERRY_BUSH = 101, ROSE_BERRY = 102, SHEARS = 79, SPYGLASS = 81, AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, WATER = 6, ROSE_CRYSTAL = 7, ROSE_KILN = 8, ROSE_FLOWER = 9, PLANKS = 10, CRAFTING_TABLE = 11, TORCH = 13, CHEST = 14, SAPLING = 23, SMOOTH_STONE = 25, CLEAR_GLASS = 26, BED = 29, WOOL = 30, BED_HEAD = 31, SNOW_BLOCK = 32, DOOR_CLOSED = 33, LEVER_OFF = 34, ROSE_DUST = 35, DOOR_OPEN = 36, LEVER_ON = 37, ENCHANT_TABLE = 38, MAGMA = 39, BOOKSHELF = 40, QUICKSAND = 42, BACKPACK = 41, LOG_TURNER = 43, IRON_GRATE = 44, TIMBER_POST = 45, CORUNDUM_CLUSTER = 48, CRYSTAL_LAMP = 49, BOTTLED_CLOUD = 50, SKY_CLOUD = 51, VERTICAL_SLAB = 52, TIMBER_STAIRS = 53, TINY_POTATO = 54, IRON_ROD = 55, PICKARANG = 56, GRAVISAND = 57, STONE_LAMP = 58, HOLLOW_LOG = 59, JUKEBOX = 60, STOOL = 61, PAPER_LANTERN = 62, THATCH = 63, FEEDING_TROUGH = 64, TIMBER_SLAB = 65, SLATE_WALL = 66, TIMBER_FENCE = 67, FENCE_GATE = 68, GLASS_PANE = 69, LADDER = 70, FENCE_GATE_OPEN = 71, CAMPFIRE = 72, SIGNPOST = 73, LONGBOW = 74, ARROW = 75, BUCKET_EMPTY = 76, BUCKET_WATER = 77;
    /** v0.1.40: dropped items: how long an ordinary one lasts, and the most kept at once (the oldest ordinary ones go first). */
    static final float DROP_LIFETIME = 300f; static final int MAX_DROPS = 2000;
    /** Written books and fireworks (tagged items) never time out, since each is one of a kind; anything below the world is gone. */
    static boolean dropExpired(ItemDrop d) {
        if (d.y < InfiniteChunkWorld.MIN_Y - 64) return true;
        return d.age > MarshintineGameRules.current.get("itemDespawnMinutes") * 60f && !BetaMenuSystem.tagged(d.blockId) && d.tag == 0;
    }
    static void trimDrops(List<ItemDrop> drops) {
        List<ItemDrop> plain = new ArrayList<>();
        for (ItemDrop d : drops) if (!BetaMenuSystem.tagged(d.blockId) && d.tag == 0) plain.add(d);
        plain.sort((a, b) -> Float.compare(b.age, a.age));
        java.util.Set<ItemDrop> gone = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int i = 0; i < plain.size() && drops.size() - gone.size() > MAX_DROPS; i++) gone.add(plain.get(i));
        drops.removeIf(gone::contains);
    }
    static final class ItemDrop { int blockId, tag; double x, y, z, vy; float age, light = -1f, lightAge; ItemDrop(int id, double x, double y, double z) { this.blockId = id; this.x = x; this.y = y; this.z = z; this.vy = 3.2; } }
    static final class MobEntity {
        boolean isWisp, sheared, baby, onGround; int kind, state; double x, y, z, vx, vy, vz, targetX, targetZ;
        float hp = -1f, hurtTimer;   // v0.1.4 combat: health (lazy from MarshintineMobTuning) and red hurt flash
        float attackCooldown;        // v0.1.5: Ultra Elder Coo butt cooldown
        float eggTimer = -1f, flap;  // v0.1.5 birds: time to the next egg, wing flap phase
        boolean tamed, sitting, stag, driven; float anger; int collar; MobEntity target;   float farDt;   /* v0.1.193 Fast Lane: time saved up between a far animal's thinking steps */   // v0.1.5 wildlife (wolves, deer)
        String name;                 // v0.1.7: given with a Name Tag (named creatures never wander off)
        float yaw, timer, bodyYaw, headYaw, graze, walkPhase, walkAmount, stateTimer, growTimer;
        float smoulder;              // v0.1.76: seconds left burning after a garnet sword's blow
        float headPitch, swingAnim, pathTimer; int[][] path; int pathIdx; boolean pathDrop, pathActive;   // v0.1.67 monsters: head tilt, strike, route
        int leash, kx, ky, kz, coat, pack, gid, temper; boolean bond, saddled;   /* v0.1.201 leads (0 none, 1 the player, 2 a knot at kx ky kz) and garrons */
        float love, breedCooldown; boolean styled; double hover;   /* v0.1.203 breeding, a wolf's coat once given, a starbell's height */
        int armour; MobEntity steed, rider;   /* v0.1.202 garron armour (0 none, 1 leather, 2 cobalt, 3 astral); what a monster rides, and who rides it */
        /** Legacy constructor: a wisp, or a random Baa / Coo. */
        MobEntity(boolean isWisp, double x, double y, double z) { this(isWisp ? MarshintinePassiveMobs.WISP : (java.util.concurrent.ThreadLocalRandom.current().nextInt(10) < 6 ? MarshintinePassiveMobs.BAA : MarshintinePassiveMobs.COO), x, y, z); }
        MobEntity(int kind, double x, double y, double z) {
            this.kind = kind; this.isWisp = kind == MarshintinePassiveMobs.WISP; this.x = x; this.y = y; this.z = z;
            this.yaw = this.bodyYaw = java.util.concurrent.ThreadLocalRandom.current().nextFloat() * 360f;
        }
    }

    final InfiniteChunkWorld chunkWorld = new InfiniteChunkWorld(); final WeatherSystem weather = new WeatherSystem(); final LanMultiplayer net = new LanMultiplayer(); final SlashCommandSystem chat = new SlashCommandSystem(); final RbiChunkPreGenerator rbiChunk = new RbiChunkPreGenerator(); float netSyncTimer = 0f;
    final List<ItemDrop> drops = new ArrayList<>();
    final List<MobEntity> mobs = new ArrayList<>(); final List<double[]> arrows = new ArrayList<>();
    float aetherClock;   /* v0.1.107 Aethermend's clock */
    final Random worldRng = new Random();
    double px = 8.5, py = 74.0, pz = 8.5, vx = 0, vy = 0, vz = 0, spawnX = 8.5, spawnY = 74.0, spawnZ = 8.5, lastMouseX = 640, lastMouseY = 360, walkBobTime = 0;
    float mobCallTimer = 8f;
    /** Smoothed 0..1: how much open sky the camera can see (0 deep underground, 1 in the open). Drives cave fog and rain muffling. */
    float skyExposure = 1f;

    /** Share of the columns around the camera whose highest block is below the eyes (or far overhead, like a sky island). */
    float sampleSkyExposure() {
        if (chunkWorld == null) return 1f;
        int ex = (int) Math.floor(px), ez = (int) Math.floor(pz), ey = (int) Math.floor(py + eyeHeight());
        float open = 0f, total = 0f;
        for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) {
            int top = chunkWorld.highestBlockIfLoaded(ex + dx, ez + dz);
            if (top == Integer.MIN_VALUE) continue;
            float w = (dx == 0 && dz == 0) ? 3f : (Math.abs(dx) + Math.abs(dz) <= 4 ? 1.5f : 1f);
            total += w;
            if (top < ey || (top - ey > 28 && ey > InfiniteChunkWorld.SEA_LEVEL - 10)) open += w;   // v0.1.30: a far roof (sky island, citadel) counts as open only near the surface; deep caves were 'open'
        }
        return total == 0f ? 1f : open / total;
    }
    // ---------------------------------------------------------------------------------------------
    // RBIScript (v0.1.4): world access for scripts, world-state globals for rules, enter_biome events
    // ---------------------------------------------------------------------------------------------
    BiomeProvider.Biome currentBiome = BiomeProvider.Biome.HIGHLAND_MEADOWS;
    private BiomeProvider.Biome scriptBiome = null;
    private float scriptStateTimer = 0f;

    /** Samples the player's biome twice a second, updates rule globals and sends :enter_biome on a change. */
    void tickScripting(float dt) {
        MarshintineBratGlue.tick((long) worldTicks);   /* v0.1.148 BratRBI-iAPI tick listeners */
        scriptStateTimer -= dt;
        if (scriptStateTimer > 0f && scriptBiome != null) return;
        scriptStateTimer = 0.5f;
        int bx = (int) Math.floor(px), bz = (int) Math.floor(pz);
        currentBiome = BiomeProvider.getBiomeAt(activeRealmSeed, bx, bz);
        HorizonSkyRenderer.auroraStrength = BiomeProvider.auroraStrength(activeRealmSeed, bx, bz);
        compendiumTick();   // v0.1.20
        if (!MarshintineScripting.available()) return;
        MarshintineScripting.setState("time_of_day", MarshintineDayCycle.partOfDay(worldTicks).toLowerCase(java.util.Locale.ROOT));
        MarshintineScripting.setState("weather", weather.current.name().toLowerCase(java.util.Locale.ROOT));
        MarshintineScripting.setState("player_y", (long) Math.floor(py));
        MarshintineScripting.setState("day", (long) Math.floor(worldTicks / MarshintineDayCycle.TICKS_PER_DAY));
        MarshintineScripting.setState("hunger", (long) hungerState.hunger);
        if (currentBiome != scriptBiome && menu != null && menu.screen == BetaMenuSystem.Screen.IN_GAME) {
            BiomeProvider.Biome prev = scriptBiome;
            scriptBiome = currentBiome;
            MarshintineScripting.setState("biome", MarshintineBiomeConfig.id(currentBiome));
            java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
            ev.put("biome", MarshintineBiomeConfig.id(currentBiome));
            ev.put("name", MarshintineBiomeConfig.get().displayName[currentBiome.ordinal()]);
            ev.put("previous", prev == null ? "none" : MarshintineBiomeConfig.id(prev));
            ev.put("x", bx); ev.put("y", (int) Math.floor(py)); ev.put("z", bz);
            MarshintineScripting.fire("enter_biome", ev);
        }
    }

    /** What sandboxed scripts may do to this game (chat, give, drop, read and set blocks, sounds). */
    MarshintineRbisHost.World scriptWorld() {
        final MarshintineGameApp g = this;
        return new MarshintineRbisHost.World() {
            @Override public void chat(String msg) { g.chat.addMessage(msg); }
            @Override public void give(int itemId, int count) { if (g.menu != null) g.menu.giveOrDrop(itemId, count); }
            @Override public void drop(int itemId, int count, double x, double y, double z) { for (int i = 0; i < count; i++) g.drops.add(new ItemDrop(itemId, x, y, z)); }
            @Override public int getBlock(int x, int y, int z) { return g.chunkWorld.identityIfLoaded(x, y, z); }   /* v0.1.170 full ids; v0.1.173 an unstated block answers with its own id (Basalt is 349, as game.id("basalt") says) */
            @Override public void setBlock(int x, int y, int z, int id) { if (g.chunkWorld.isAreaLoaded(x, z, 0)) { g.chunkWorld.setBlock(x, y, z, id);   /* v0.1.170 a flattened id keeps its bits */ g.net.sendBlock(x, y, z, id); } }
            @Override public double[] playerPos() { return new double[]{g.px, g.py, g.pz}; }
            @Override public long ticks() { return (long) g.worldTicks; }
            @Override public String weather() { return g.weather.current.name().toLowerCase(java.util.Locale.ROOT); }
            @Override public String biomeAt(int x, int z) { return MarshintineBiomeConfig.id(BiomeProvider.getBiomeAt(g.activeRealmSeed, x, z)); }
            @Override public void sound(String name) {
                switch (name) { case "pop" -> SoundEngine.playPop(); case "chime" -> SoundEngine.playMobCall(MarshintinePassiveMobs.WISP, 2.0); case "click" -> SoundEngine.playUiClick(); default -> SoundEngine.playPop(); }
            }
        };
    }

    /** /reload: validates and hot-reloads every .rbis file; reports errors in chat and remeshes on success. */
    String reloadScripts() {
        MarshintineRbisHost.Result r = MarshintineScripting.reload();
        if (r == null) return "RBISCRIPT ENGINE NOT FOUND (LIBS/RBIS.JAR)";
        if (!r.ok()) {
            int shown = 0;
            for (MarshintineRbisHost.Diagnostic d : r.diagnostics) { if (shown++ < 3) chat.addMessage(d.file + (d.line > 0 ? ":" + d.line : "") + " " + d.message); }
            return "RELOAD FAILED: " + r.diagnostics.size() + " ERROR(S), NOTHING CHANGED";
        }
        MarshintineSettingsScreen.remeshRequested = true;   // new tiles, render passes and light levels
        scriptBiome = null;
        for (int i = 0; i < Math.min(2, r.problems.size()); i++) chat.addMessage("WARN " + r.problems.get(i));
        return "RELOADED " + r.summary();
    }

    /** Commands typed in chat act on this game (previously chat had no host and every line failed). */
    SlashCommandSystem.CommandHost commandHost() {
        final MarshintineGameApp g = this;
        return new SlashCommandSystem.CommandHost() {
            @Override public void setTime(float phase) { g.worldTicks = MarshintineDayCycle.ticksForPhase(phase); g.worldTime = MarshintineDayCycle.sunPhase(g.worldTicks); }
            @Override public void setWeather(WeatherSystem.Weather w) { g.weather.current = w; }
            @Override public void teleport(double x, double y, double z) { g.px = x; g.py = Math.max(InfiniteChunkWorld.MIN_Y, Math.min(InfiniteChunkWorld.MAX_Y - 2, y)); g.pz = z; g.vy = 0; }
            @Override public void giveItem(byte id, int count) { g.menu.giveOrDrop(id & 0xFF, count); }
            @Override public void giveItemId(int id, int count) { g.menu.giveOrDrop(id, count); }
            @Override public void giveTagged(int id, int count, int tag) { g.menu.giveOrDrop(id, count, tag); }   /* v0.1.197 /summonitem */
            @Override public void dropTagged(int id, int count, int tag, double x, double y, double z) { for (int i = 0; i < Math.min(count, 256); i++) { MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(id, x, y, z); d.tag = tag; g.drops.add(d); } }
            @Override public String blockCommand(String cmd, String[] args) { return g.social.coop != null && g.social.coop.connected() ? null /* a guest asks the host */ : MarshintineBlockCommands.run(cmd, args, g.chunkWorld, g.px, g.py, g.pz, (x, y, z, id, meta) -> g.machines.onBroken(id, meta, x, y, z)); }   /* v0.1.170 */   // maintenance 2026-12-30: /setblock and /fill spill what a replaced block held
            @Override public String setGameMode(String mode) {
                int m = MarshintineSpectator.parse(mode);   // v0.1.70: spectator too
                if (m < 0) return "USAGE: /GAMEMODE SURVIVAL | CREATIVE | SPECTATOR";
                g.setGameMode(m);
                return MarshintineSpectator.hint(m);
            }
            @Override public void healFull() { g.playerHealth = ToolAttributeSystem.maxPlayerHealth; g.playerHunger = 20; g.playerAir = 20; }
            @Override public void buildStructure(String type) { g.chat.addMessage("STRUCTURES ARE PLACED BY WORLD GENERATION"); }
            @Override public void rbiChunkCmd(String action, int val) { if ("radius".equalsIgnoreCase(action)) { MarshintineRenderTuning.renderDistance = Math.max(2, Math.min(12, val)); GameOptions.renderDistance = MarshintineRenderTuning.renderDistance; } }
            @Override public void setMaxHealth(int val) { ToolAttributeSystem.maxPlayerHealth = val; g.playerHealth = Math.min(g.playerHealth, val); }
            @Override public String resolvePlaceholders(String raw) { return PlaceholderFormatter.parse(raw, g.playerName, g.px, g.py, g.pz, g.playerHealth, g.activeRealmSeed, g.worldTime, g.currentFps, g.chunkWorld.chunks.size()); }
            @Override public String runFrameSteady() { return "CHUNKS LOADED: " + g.chunkWorld.chunks.size(); }
            @Override public void spawnInfernal() { g.chat.addMessage("NOTHING STIRS"); }
            @Override public String reloadTextures() { return "RESTART THE GAME TO RELOAD TEXTURES"; }
            @Override public String reloadScripts() { return g.reloadScripts(); }
            @Override public String social(String raw) { return g.social.chatHook(raw); }
            @Override public String gameRule(String rest) { if (MarshintineGameRules.currentDir == null) return null; String r = MarshintineGameRules.current.command(rest, MarshintineGameRules.currentDir); MarshintineGameRules.current.applyToGame(); return r; }   /* v0.1.168 */
            @Override public String remoteCommand(String raw) { MarshintineCoop c = g.social.coop; if (c == null || !c.connected()) return null; c.sendChat(raw.length() > 256 ? raw.substring(0, 256) : raw); return ""; }   /* v0.1.167 */
        };
    }
    /** Tick of the 24,000-tick (20 minute) day; worldTime is the sun phase derived from it. */
    double worldTicks = 0.0;
    float yaw = 180f, pitch = 12f, breakProgress = 0f, worldTime = 0f, leafDecayTimer = 0f, stepTimer = 0f, caveSoundTimer = 12f, swingTimer = 0f, sleepingTimer = 0f, bedSleepYaw = 0f, sleepStartTicks = 0f, soundEnvTimer = 0f;
    boolean skyFall = false;   // v0.1.94: falling out of the Sky (no fall damage until you land)
    boolean onGround = false, cursorLocked = true, firstMouse = true, thirdPerson = false, showChunkBorders = false, hideHud = false;
    int selectedSlot = 0, terrainTexId, guiTexId, itemsTexId, skinTexId, currentFps = 60, frameCounter = 0, playerHealth = 16, playerAir = 20, playerHunger = 20; int colorGradeMode = 0; BiomeProvider.Biome activeChunkBiome = BiomeProvider.Biome.HIGHLAND_MEADOWS; final float[][] chunkGrassR = new float[16][16], chunkGrassG = new float[16][16], chunkGrassB = new float[16][16], chunkLeafR = new float[16][16], chunkLeafG = new float[16][16], chunkLeafB = new float[16][16]; boolean pickarangActive = false; float pickarangTime = 0f, smoothZoomFov = 0f, lastFrameDt = 0.016f; double prX, prY, prZ, prVx, prVy, prVz; float dynLightTimer = 0f, sprintFov = 0f, airTimer = 0f, charmRegenTimer = 0f, walkBobPhase = 0f, handSwayX = 0f, handSwayY = 0f; int lastDynBx = 0, lastDynBz = 0;
    double fpsTimer = 0.0, fallStartY = 74.0;
    /** v0.1.5 hunger / saturation / exhaustion (playerHunger mirrors hunger for older code). */
    final MarshintineHunger hungerState = new MarshintineHunger();
    /** v0.1.5 carried runestones and diving gear. */
    final MarshintineGear gear = new MarshintineGear();
    /** One coo spawn in this many becomes an Ultra Elder Coo (v0.1.5). */
    static final int ELDER_COO_RARITY = 40;
    /** v0.1.5 Wooden Currachs in the world, and the one being ridden (or null). */
    final MarshintineCurrach currachs = new MarshintineCurrach(); MarshintineCurrach.Boat riding = null; MobEntity mount;   /* v0.1.201 the garron ridden */
    final java.util.List<MarshintineAirships.Ship> airships = new java.util.ArrayList<>(); MarshintineAirships.Ship piloting; int nextShipId = 1;   // v0.1.26
    /** v0.1.5 hydrothermal vents near the player: {x, topY, z, columnHeight}; rescanned twice a second. */
    final java.util.List<int[]> nearVents = new java.util.ArrayList<>(); float ventScanTimer = 0f;
    /** v0.1.5 Phase C: the charted map of this world, thrown eggs {x, y, z, vx, vy, vz, age}, the map HUD texture. */
    final MarshintineMapData mapData = new MarshintineMapData();
    /** v0.1.5 Phase D: sign texts and campfire cooking; campfires near the player {x, y, z} for light, smoke and warmth. */
    final MarshintineSigns signs = new MarshintineSigns();
    final MarshintineCampfires campfires = new MarshintineCampfires();
    final java.util.List<int[]> nearFires = new java.util.ArrayList<>();
    boolean chilled = false;
    final java.util.List<double[]> thrownEggs = new java.util.ArrayList<>();
    int mapTexId = 0; int[] mapPixels; boolean mapDirty = false; int mapRevisionShown = -1, mapCx, mapCz;
    static final int MAP_SIZE = 128;
    /** The game window (set once it exists). */
    long windowHandle = 0;
    final MarshintineCurrach.Blocks boatBlocks = (bx, by, bz) -> (by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) ? 0 : chunkWorld.getBlock(bx, by, bz) & 0xFF;
    float suffocateTimer = 0f, drownDamageTimer = 0f, hurtFlash = 0f; int buriedBlock = 0; boolean onLadder = false, inStaging = false;
    int[] targetBlock = null, placeBlock = null;
    /** v0.1.164 the kilns' view of the world. */
    final MarshintineKilns.World kilnWorld = new MarshintineKilns.World() {
        public int id(int x, int y, int z) { return chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return chunkWorld.getMeta(x, y, z); }
        public boolean loaded(int x, int z) { return chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); }
        public void setMeta(int x, int y, int z, int m) { chunkWorld.setMeta(x, y, z, m); }
    };
    /** v0.1.178 where a sapling of the woods grows its tree. */
    final MarshintineWoods.Put woodsPut = new MarshintineWoods.Put() {
        public int get(int x, int y, int z) { return y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y ? 1 : chunkWorld.identityIfLoaded(x, y, z); }
        public void set(int x, int y, int z, int id, int meta) { if (y > InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y) chunkWorld.setBlock(x, y, z, id, meta); }
    };
    /** v0.1.177 the smokehouses' and bloomeries' view of the world. */
    /** v0.1.181 jars pickle in their own time; the ones that turned redraw. */
    void tickJars(float dt) {
        MarshintineBottles.tick(dt);
        MarshintineDrying.tick(dt, this::rainOnRack);   /* v0.1.182 racks dry in the open, not in the rain */   // maintenance 2026-12-29: rain asked per rack
        for (String k : MarshintineDrying.takeChanged()) { int[] at = keyHere(k); if (at != null && chunkWorld.getFlatIfLoaded(at[0], at[1], at[2]) == MarshintineDrying.RACK) chunkWorld.setMeta(at[0], at[1], at[2], (chunkWorld.getMeta(at[0], at[1], at[2]) & 3) | MarshintineDrying.stateBits(k)); }
        MarshintineLarder.tick(dt, k -> { int[] at = keyHere(k); if (at == null || !chunkWorld.isAreaLoaded(at[0], at[2], 0)) return false; return MarshintineLarder.heatsBelow(chunkWorld, at[0], at[1], at[2]); });   /* v0.1.185 pots simmer over a fire (v0.1.188 kettles brew, and a Croft Stove heats too) */
        for (String k : MarshintineCozy.takeWhistles()) { int[] at = keyHere(k); if (at != null && Math.abs(at[0] - px) < 24 && Math.abs(at[2] - pz) < 24) SoundEngine.playKettleWhistle(); }   /* v0.1.188 */
        for (String k : MarshintineLarder.takeChanged()) { int[] at = keyHere(k); if (at != null && MarshintineLarder.isModel(chunkWorld.getFlatIfLoaded(at[0], at[1], at[2]))) chunkWorld.setMeta(at[0], at[1], at[2], (chunkWorld.getMeta(at[0], at[1], at[2]) & 0x83) | MarshintineLarder.stateBits(k)); }
        for (String k : MarshintineBottles.takeRipened()) {
            String pos = k;
            if (k.startsWith("d")) { int c = k.indexOf(':'); if (c < 0 || !k.substring(1, c).equals(String.valueOf(MarshintineStorage.dimension))) continue; pos = k.substring(c + 1); }
            else if (MarshintineStorage.dimension != 0) continue;
            String[] p = pos.split(",");
            try { int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]); if (MarshintineBottles.isJar(chunkWorld.getFlatIfLoaded(x, y, z))) chunkWorld.setMeta(x, y, z, (chunkWorld.getMeta(x, y, z) & 3) | MarshintineBottles.metaBits(k)); }   // maintenance 2026-12-29: only onto the jar itself
            catch (RuntimeException ignored) { }
        }
    }
    /**
     * Maintenance 2026-12-29: whether rain falls on the drying rack a storage key names. Never in the Hollow or the Nexus
     * (no weather there); in this world only when nothing stands above the rack; a rack in another world or an unloaded
     * chunk is taken as out in the open.
     */
    boolean rainOnRack(String key) {
        if (weather.current != WeatherSystem.Weather.RAIN) return false;
        int d = MarshintineStorage.keyDimension(key);
        if (d == MarshintineOldKeeps.HOLLOW || d == MarshintineNexusHub.NEXUS) return false;
        int[] at = keyHere(key);
        if (at == null) return true;
        int top = chunkWorld.highestBlockIfLoaded(at[0], at[2]);
        return top == Integer.MIN_VALUE || top <= at[1];
    }
    /** v0.1.182: the block a storage key names, when it is in this dimension; else null. */
    static int[] keyHere(String k) {
        String pos = k;
        if (k.startsWith("d")) { int c = k.indexOf(':'); if (c < 0 || !k.substring(1, c).equals(String.valueOf(MarshintineStorage.dimension))) return null; pos = k.substring(c + 1); }
        else if (MarshintineStorage.dimension != 0) return null;
        String[] p = pos.split(",");
        try { return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}; } catch (RuntimeException e) { return null; }
    }
    final MarshintineSmokeworks.World smokeWorld = new MarshintineSmokeworks.World() {
        public int flat(int x, int y, int z) { return chunkWorld.getFlatIfLoaded(x, y, z); }
        public boolean loaded(int x, int z) { return chunkWorld.chunks.containsKey(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); }
        public int meta(int x, int y, int z) { return chunkWorld.getMeta(x, y, z); }
        public void setMeta(int x, int y, int z, int m) { chunkWorld.setMeta(x, y, z, m); }
    };
    /** v0.1.165 the chests' view of the world. */
    final MarshintineChests.Cells chestCells = new MarshintineChests.Cells() {
        public int id(int x, int y, int z) { return chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return chunkWorld.getMeta(x, y, z); }
        public void setMeta(int x, int y, int z, int m) { chunkWorld.setMeta(x, y, z, m); }
    };
    /** v0.1.165: the open chest's place, and keeps the double chest's other half and both lids in step. */
    void tickChests(float dt) {
        int[] open = null;
        if (menu.screen != BetaMenuSystem.Screen.CHEST_UI) menu.chestOpenKey = null;
        else if (menu.chestOpenKey != null && menu.chestView != null && !menu.chestView.contains(menu.activeChestKey) && !menu.chestOpenKey.equals(menu.activeChestKey)) menu.chestOpenKey = null;   // another container was opened
        if (menu.screen == BetaMenuSystem.Screen.CHEST_UI && menu.chestOpenKey != null && MarshintineStorage.keyDimension(menu.chestOpenKey) == MarshintineStorage.dimension) {
            try { int[] p = MarshintineMasonry.pos(menu.chestOpenKey); if (MarshintineChests.isChest(chestCells.id(p[0], p[1], p[2]))) open = p; } catch (RuntimeException ignored) { }
        }
        int[] partner = open == null ? null : MarshintineChests.partner(chestCells, open[0], open[1], open[2]);
        if (partner != null && !MarshintineStorage.chestKey(partner[0], partner[1], partner[2]).equals(menu.chestPartnerKey) && menu.chestView == null) rollLootForChest(partner[0], partner[1], partner[2]);
        if (open == null) { if (menu.chestView != null) { menu.chestView = null; menu.chestPartnerKey = null; } }
        else {   /* v0.1.166 the records of a chest (its tier's pages, and its other half's), two to a page */
            java.util.List<String> view = MarshintineChests.view(chestCells, open[0], open[1], open[2], c -> MarshintineStorage.chestKey(c[0], c[1], c[2]));
            if (partner != null && menu.chestView == null) rollLootForChest(partner[0], partner[1], partner[2]);
            menu.chestView = view;
            int pages = (view.size() + 1) / 2;
            menu.chestPage = Math.max(0, Math.min(pages - 1, menu.chestPage));
            int i = menu.chestPage * 2;
            if (i + 1 < view.size()) { menu.chestPartnerKey = view.get(i); menu.activeChestKey = view.get(i + 1); }
            else { menu.chestPartnerKey = null; menu.activeChestKey = view.get(i); }
            int om = chestCells.meta(open[0], open[1], open[2]);
            menu.chestTitle = MarshintineChests.title(om, partner != null) + (pages > 1 ? "  " + (menu.chestPage + 1) + "/" + pages : "");
        }
        MarshintineChests.tick(chestCells, chunkWorld, open, dt);
    }
    String playerName = "TheWolferus", seedArg = "", activeRealmName = "Marshintine Valley";
    long activeRealmSeed = 0L;
    BetaMenuSystem menu;
    final MarshintinePanorama panorama = new MarshintinePanorama();   // v0.1.17 title screen
    RbiContentLoader.LoadedProject baseProject;

    public static void main(String[] args) { if (MarshintineDedicatedServer.wanted(args)) { MarshintineDedicatedServer.main(args); return; } MarshintineDataRoot.apply(args); MarshintineLogManager.init(); MarshintineRealmStorage.ensureRealmsFolder(); MarshintineLuantiPolishEngine.loadConfig(); GameOptions.load(); MarshintineFastLane.preferFastGpu(); System.out.println("[BOOT] Launching MarshintineGameApp..."); new MarshintineGameApp().run(args); System.out.println("[BOOT] run() finished."); }

    /** v0.1.25: the running game, for crash reports. */
    static volatile MarshintineGameApp current;

    private void run(String[] args) { current = this; System.out.println("[STEP 0] Inside run()"); System.out.flush();
        for (int i = 0; i != args.length; i++) {
            if ("--user".equals(args[i]) && i + 1 != args.length) playerName = args[++i];
            if ("--seed".equals(args[i]) && i + 1 != args.length) seedArg = args[++i];
            if ("--preset".equals(args[i]) && i + 1 != args.length) newRealmPreset = MarshintinePresets.of(args[++i]);   // v0.1.20
            if ("--bonus-chest".equals(args[i])) { MarshintineWorldStart.newRealmBonusChest = true; MarshintineGameRules.pending.set("bonusBox", "true"); }      // v0.1.69
            if ("--no-structures".equals(args[i])) MarshintineWorldStart.newRealmStructures = false;   // v0.1.69
        }
        // v0.1.8: the signed profile the launcher started us with (or an unverified guest)
        MarshintineSession.current = MarshintineSession.fromArgs(args, System.getenv(), System.currentTimeMillis() / 1000);
        playerName = MarshintineSession.current.username();
        System.out.println("[PROFILE] " + MarshintineSession.current.display() + (MarshintineSession.current.verified ? " (verified)" : " - " + MarshintineSession.current.problem));
        Path gameRoot = Paths.get("").toAbsolutePath().normalize();
        System.out.println("[STEP 1] Loading project..."); RbiNbtStructureEngine.loadAllStructures(); MarshintineScripting.setWorld(scriptWorld()); MarshintineScripting.loadAll(gameRoot); MarshintineBratGlue.start(); MarshintineLeatherArt.load(gameRoot); MarshintineNamedWares.load(gameRoot);   /* v0.1.194 */ MarshintineVolumetricClouds.gameRoot = gameRoot; MarshintineInk.light = (lx, ly, lz) -> MarshintineEntityLight.sample(chunkWorld, lx, ly, lz, px, py, pz, menu.invIds[selectedSlot], (float) worldTime);   /* v0.1.161 sign letters darken with the light */   /* v0.1.159 cloud map and height map from the game folder or a resource pack */ MarshintineFlags.loadExtra(gameRoot); MarshintineBanners.loadLibrary(gameRoot);   /* v0.1.152 leather pictures (and a resource pack's, if one is there) */   /* v0.1.148 BratRBI-iAPI: mods start, then light colours */ baseProject = RbiContentLoader.loadProject(gameRoot, seedArg); RbisValidator.validateAndLog(gameRoot); System.out.println("[STEP 2] Project loaded.");
        activeRealmSeed = baseProject.resolvedSeed();
        menu = new BetaMenuSystem(gameRoot);
        menu.avatarDrawer = this::drawInventoryAvatar;   // v0.1.93 the player in the inventory
        MarshintineToolWear.menu = menu; MarshintineToolWear.exempt = () -> creative || spectator || !MarshintineGameRules.current.is("toolWear");   /* v0.1.169 rule */   // v0.1.91 tool wear
        MarshintineToolWear.say = s -> chat.addMessage(s);
        MarshintineToolWear.breakFx = () -> { SoundEngine.playBlock(PLANKS, true); MarshintineParticles.WORLD.blockBreak((int) Math.floor(px), (int) Math.floor(py + 1.2), (int) Math.floor(pz), 0x8A7A62); };
        menu.overflow = (id, n, tag) -> { for (int k = 0; k < Math.min(n, 640); k++) { ItemDrop d = new ItemDrop(id, px, py + 0.6, pz); d.tag = tag; drops.add(d); } };
        menu.net = net; net.startLanScanner();
        social.init(gameRoot);   // v0.1.8 friends, chat mesh and co-op
        menu.openChat = social::openChat;   // IRC CHAT button on the title and pause menus
        MarshintineModManager.root = java.nio.file.Paths.get("").toAbsolutePath();   // v0.1.20 mod manager
        MarshintineMultiplayer.load(MarshintinePlatformPaths.dataFor(java.nio.file.Paths.get("")).resolve("servers.txt"));   // v0.1.20 saved servers
        MarshintineMultiplayer.joiner = (host, port) -> {
            String r = social.join(host, port);
            if (r != null && r.startsWith("JOINED")) { cursorLocked = true; org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true; chat.addMessage(r); }
            return r;
        };
        menu.giveOrDrop(GRASS, 16); menu.giveOrDrop(STONE, 16); menu.giveOrDrop(LOG, 8); menu.giveOrDrop(ROSE_CRYSTAL, 4);
        if (!seedArg.isBlank()) { menu.returnAllGridItems(); menu.screen = BetaMenuSystem.Screen.IN_GAME; }
        MarshintineAudioMixer.start();   // v0.1.16: one stereo mixer for the soundtrack and jukeboxes (the director picks the music)
        System.out.println("[STEP 3] Initializing realm..."); worldLifecycle.initRealm(baseProject); System.out.println("[STEP 4] Realm initialized.");

        System.out.println("[TRACE] Entering GLFW window setup..."); if (!glfwInit()) throw new IllegalStateException("Failed to initialize GLFW");
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 2); glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 1);
        System.out.println("[STEP 5] Creating GLFW window..."); long window = glfwCreateWindow(1280, 720, "Marshintine " + MarshintineVersion.NAME + " - Infinite Old Valley (" + playerName + ")", 0, 0); windowHandle = window;
        if (window == 0) throw new RuntimeException("Failed to create GLFW window");
        System.out.println("[STEP 6] Window created: " + window); glfwMakeContextCurrent(window); glfwShowWindow(window); GameOptions.applyVsync(window); GL.createCapabilities(); try { MarshintineFastLane.gpuName = String.valueOf(glGetString(GL_RENDERER)); System.out.println("[FAST LANE] graphics: " + MarshintineFastLane.gpuName); } catch (Throwable ignored) { }   /* v0.1.193 */ org.lwjgl.glfw.GLFW.glfwSetFramebufferSizeCallback(window, (winH, nw, nh) -> { if (nw > 0 && nh > 0) glViewport(0, 0, nw, nh); });

        // DISABLED_BY_UWU: MarshintineAtlasGenerator.ensureAtlases(gameRoot.resolve("textures"));
        terrainTexId = loadPngTexture(gameRoot.resolve("textures/terrain_atlas.png")); MarshintineBratGlue.texturesReady(); menu.terrainTexId = terrainTexId;
        guiTexId = loadPngTexture(gameRoot.resolve("textures/gui_atlas.png")); widgetsTexId = guiTexId;
        itemsTexId = loadPngTexture(gameRoot.resolve("textures/items_atlas.png")); ExtrudedItemMesh.init(gameRoot.resolve("textures/items_atlas.png")); menu.itemsTexId = itemsTexId;
        skinTexId = loadPngTexture(menu.skinFile);
        // v0.1.13 storage and display hooks: Quick-Stack finds containers within 8 blocks; changes go to co-op players
        menu.nearbyContainers = () -> MarshintineStorage.nearbyContainers(chunkWorld, menu.chestIds.keySet(), px, py + 1, pz, 8);
        menu.containerChanged = k -> social.containerChanged(k);
        display.listener = (k, v) -> social.displayChanged(k, v);
        terrainRenderer.init();
        cursorLocked = (menu.screen == BetaMenuSystem.Screen.IN_GAME);
        if (glfwRawMouseMotionSupported()) glfwSetInputMode(window, GLFW_RAW_MOUSE_MOTION, GLFW_TRUE); glfwSetInputMode(window, GLFW_CURSOR, cursorLocked ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL);
        MarshintineInputHandler.install(window, this);

        glfwShowWindow(window);
        double lastTime = glfwGetTime();
        while (!glfwWindowShouldClose(window)) {
            double now = glfwGetTime(); float dt = MarshintineFrameSteady.clampDeltaTime((float) (now - lastTime)); lastFrameDt = dt; lastTime = now; MarshintineLarder.animateFire(terrainTexId, MarshintineBetterLight.terrainW, now);   /* v0.1.186 the campfire's flames play */
            frameCounter++; fpsTimer += dt;
            if (MarshintineShowcase.ON) MarshintineShowcase.beforeFrame(this, window);   // developer screenshot tool (off for players)
            if (fpsTimer >= 0.5) { currentFps = (int) Math.round(frameCounter / fpsTimer); frameCounter = 0; fpsTimer = 0.0; }
            for (int ai = arrows.size() - 1; ai >= 0; ai--) {
            double[] ar = arrows.get(ai);
            ar[6] += dt; ar[4] -= 18.0 * dt;
            ar[0] += ar[3] * dt; ar[1] += ar[4] * dt; ar[2] += ar[5] * dt;
            boolean hit = false;
            for (MobEntity am : new java.util.ArrayList<>(mobs)) {   // v0.1.92 fix: rose arrows hit creatures now (Power adds to it)
                if (ar[6] > 0.05 && Math.hypot(am.x - ar[0], am.z - ar[2]) <= 0.8 && ar[1] >= am.y - 0.2 && ar[1] <= am.y + 2.0) { damageMob(am, 4f + 1.5f * (float) (ar.length > 7 ? ar[7] : 0) + MarshintineSkyRelics.starshotDamage(ar.length > 8 ? (int) ar[8] : 0) + (float) (ar.length > 9 ? ar[9] : 0), true);   /* v0.1.108: [9] the bow's Skyforged rank */ hit = true; break; }
            }
            if (!hit) for (int ci = HorizonWildlifeSystem.CRITTERS.size() - 1; ci >= 0; ci--) {
                HorizonWildlifeSystem.Critter c = HorizonWildlifeSystem.CRITTERS.get(ci);
                if (Math.hypot(c.x - ar[0], c.z - ar[2]) <= 0.95 && Math.abs((c.y + 0.5) - ar[1]) <= 0.95) {
                    drops.add(new ItemDrop((byte) 46, c.x, c.y + 0.4, c.z));
                    HorizonWildlifeSystem.CRITTERS.remove(ci);
                    SoundEngine.playBlock(GRASS, true); hit = true; break;
                }
            }
            if (hit || ar[6] > 4.0 || isSolid(chunkWorld.getBlock((int)Math.floor(ar[0]), (int)Math.floor(ar[1]), (int)Math.floor(ar[2])))) arrows.remove(ai);
        }
        for (double[] ar : arrows) {
            glPushMatrix(); glTranslated(ar[0], ar[1], ar[2]);
            glScalef(0.45f, 0.45f, 0.45f); int[] arrowUv = MarshintineAtlasMap.itemSlot(ARROW); ExtrudedItemMesh.drawExtrudedItem(itemsTexId, arrowUv[0], arrowUv[1]);
            glPopMatrix();
        }
        if (pickarangActive) {
            pickarangTime += dt;
            if (pickarangTime < 0.75f) {
                prX += prVx * dt; prY += prVy * dt; prZ += prVz * dt;
                int bx = (int) Math.floor(prX), by = (int) Math.floor(prY), bz = (int) Math.floor(prZ);
                byte hitB = (by > InfiniteChunkWorld.MIN_Y && by < InfiniteChunkWorld.MAX_Y) ? chunkWorld.getBlock(bx, by, bz) : 0;
                if (hitB != 0 && hitB != 6 && hitB != 14 && (hitB & 0xFF) != MarshintineItemRegistry.BEDROCK && MarshintineBlockData.hardness(hitB & 0xFF) >= 0 && !MarshintineVoidNet.protectedDrive(veil.blocks, bx, by, bz)) {   // maintenance 2026-12-22: not unbreakable blocks or a drive holding items
                    if (MarshintineWaterlogging.isWaterlogged(hitB)) chunkWorld.setWater(bx, by, bz, 0); else chunkWorld.setBlock(bx, by, bz, AIR);
                    spawnBlockDrops(hitB & 0xFF, bx, by, bz, 1); fireBlockEvent("block_broken", hitB & 0xFF, bx, by, bz, 56);
                    SoundEngine.playBlock(hitB, true); BetterStatsTracker.blocksMined++; MarshintineParticles.WORLD.blockBreak(bx, by, bz, debrisColor(hitB));
                    pickarangTime = 0.75f; // Bounce back after mining!
                }
            } else {
                double dx = px - prX, dy = (py + 1.2) - prY, dz = pz - prZ;
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d < 1.2 || pickarangTime > 2.4f) { pickarangActive = false; SoundEngine.playPop(); }
                else { prX += (dx / d) * 20.0 * dt; prY += (dy / d) * 20.0 * dt; prZ += (dz / d) * 20.0 * dt; }
            }
        }
        finishHomeRespawn();   /* v0.1.120 */
        MarshintineBaubles.sync(menu.baubleIds, menu.heartCanisters, menu.eonCanisters);   /* v0.1.112 the worn baubles */
        boolean hasCharm = MarshintineBaubles.has(ROSE_CHARM);   /* v0.1.112: the Rose Gold Charm works hung in a charm slot too */
        for (int ci = 0; ci != 36 && !hasCharm; ci++) if ((menu.invIds[ci] & 0xFFFF) == ROSE_CHARM && menu.invCounts[ci] != 0) { hasCharm = true; break; }
        boolean twin = false;   // v0.1.89: the Twinheart
        for (int ci = 0; ci != 36 && !twin; ci++) twin = (menu.invIds[ci] & 0xFFFF) == MarshintineHeartsteel.TWINHEART && menu.invCounts[ci] != 0;
        int targetMaxHp = (twin ? MarshintineHeartsteel.TWIN_MAX_HP : hasCharm ? 30 : 20) + MarshintineBaubles.bonusMaxHp();   /* v0.1.112 canisters and the Locket */
        playerHealth = Math.min(targetMaxHp, playerHealth + MarshintineHeartsteel.regen(dt, twin, playerHealth < targetMaxHp));
        if (ToolAttributeSystem.maxPlayerHealth != targetMaxHp) {
            ToolAttributeSystem.maxPlayerHealth = targetMaxHp;
            if (playerHealth > targetMaxHp) playerHealth = targetMaxHp;
        }
        { int mend = creative ? 0 : MarshintineBaubles.regen(dt, playerHealth > 0 && playerHealth < targetMaxHp); if (mend > 0) playerHealth = Math.min(targetMaxHp, playerHealth + mend); }   /* v0.1.112 the Circlet and the Girdle */
        {   // v0.1.88: the Heartseed heals as you carry it
            boolean seed = false;
            for (int ci = 0; ci != 36 && !seed; ci++) seed = (menu.invIds[ci] & 0xFFFF) == MarshintineRootmother.HEARTSEED && menu.invCounts[ci] != 0;
            playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + MarshintineRootmother.seedRegen(dt, seed, playerHealth < ToolAttributeSystem.maxPlayerHealth));
        }
        if (hasCharm && playerHealth < ToolAttributeSystem.maxPlayerHealth) {
            charmRegenTimer += dt;
            if (charmRegenTimer >= 3.5f) { charmRegenTimer = 0f; playerHealth++; }
        }
        if (MarshintineBraes.getHeldLightBoost(menu.invIds[selectedSlot]) > 0f) {
            dynLightTimer += dt;
            int cbx = (int) Math.floor(px), cbz = (int) Math.floor(pz);
            if (dynLightTimer >= 0.35f && (Math.abs(cbx - lastDynBx) >= 2 || Math.abs(cbz - lastDynBz) >= 2)) {
                dynLightTimer = 0f; lastDynBx = cbx; lastDynBz = cbz;
                int ccx = Math.floorDiv(cbx, 16), ccz = Math.floorDiv(cbz, 16);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    InfiniteChunkWorld.Chunk ch = chunkWorld.chunks.get(InfiniteChunkWorld.key(ccx + dx, ccz + dz));
                    if (ch != null) ch.dirty = true;
                }
            }
        }
                byte footBlk = chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 0.1), (int) Math.floor(pz)); if (wet(footBlk) || MarshintineConnectShapes.isLadder(footBlk) || onLadder || chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py - 0.15), (int) Math.floor(pz)) == SKY_CLOUD) {
            peakFallY = py; wasAirborne = false;
        } else if (!onGround) {
            if (!wasAirborne || py > peakFallY) peakFallY = py;
            wasAirborne = true;
        } else if (wasAirborne) {
            double dropDist = peakFallY - py;
            wasAirborne = false;
            if (!spectator) { int fx = (int) Math.floor(px), fy = (int) Math.floor(py - 0.1), fz = (int) Math.floor(pz);   // v0.1.71: landing hard tramples farmland (sneak to step lightly)
                if (MarshintineFarm.trample(chunkWorld, fx, fy, fz, dropDist, GameOptions.isDown(window, GameOptions.Key.SNEAK), worldRng, this::dropItem)) SoundEngine.playBlock(DIRT, true); }
            if (RbiScriptDatapackEngine.fallDamage && dropDist > 3.6 && !MarshintineShrines.blessed(MarshintineShrines.LUTH)) {   // v0.1.75: Luth of the Wind
                int dmg = gear.fallDamage(dropDist) * MarshintineGameRules.current.get("fallDamagePercent") / 100;   // v0.1.5: Feather Fall runestone (v0.1.169: fallDamagePercent)
                if (MarshintineSky.soft(chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py - 0.1), (int) Math.floor(pz)), chunkWorld.getMeta((int) Math.floor(px), (int) Math.floor(py - 0.1), (int) Math.floor(pz)))) dmg = 0;   // v0.1.94: clouds are soft
                { int ff = MarshintineEnchants.level(menu.armorTags[3], MarshintineEnchants.FEATHER_FALLING); if (ff > 0) dmg = (int) Math.floor(dmg * (1.0 - 0.18 * ff)); }   // v0.1.92
                dmg = MarshintineAstral.fall(dmg, menu.armorIds);   /* v0.1.97: the astral set */
                dmg = MarshintineSkyRelics.cloudstep(dmg, MarshintineEnchants.level(menu.armorTags[3], MarshintineEnchants.CLOUDSTEP));   /* v0.1.107 Cloudstep */
                dmg = MarshintineBaubles.fall(dmg);   /* v0.1.112 Feather Charms */
                for (int s = 0; s < 9; s++) {
                    if ("FEATHER_FALLING".equals(ToolAttributeSystem.slotEnchantName.get(s))) {
                        dmg = Math.max(0, dmg - ToolAttributeSystem.slotEnchantLevel.getOrDefault(s, 1) * 2);
                    }
                }
                if (dmg > 0) { SoundEngine.playBlock(STONE, true); hurtPlayer(dmg, "FELL FROM A HIGHLAND CLIFF"); }
            }
            peakFallY = py;
        }
        // v0.1.5 hunger: drain from exhaustion, regenerate when well fed, starve when empty
        if (creative) { hungerState.reset(); playerAir = 20; }   // v0.1.6: no hunger or drowning in Creative
        if (!MarshintineGameRules.current.is("hungerDrain")) hungerState.exhaustion = 0f;   /* v0.1.168 game rules */
        else { float rate = MarshintineGameRules.current.get("hungerRate") / 100f; if (rate != 1f && hungerState.exhaustion > lastExhaustion) hungerState.exhaustion = lastExhaustion + (hungerState.exhaustion - lastExhaustion) * rate; }   /* v0.1.169 hungerRate */
        int hungerHp = hungerState.tick(dt, playerHealth, ToolAttributeSystem.maxPlayerHealth, GameOptions.effectiveDifficulty());
        if (hungerHp > 0 && !MarshintineGameRules.current.is("naturalRegeneration")) hungerHp = 0;
        if (hungerHp > 0) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + hungerHp);
        else if (hungerHp < 0) hurtPlayer(-hungerHp, "STARVED IN THE HIGHLANDS");
        playerHunger = hungerState.hunger; lastExhaustion = hungerState.exhaustion;
        MarshintineRiftcraft.tick(dt);   // v0.1.80
        { int mend = MarshintineShrines.tick(dt); if (mend > 0 && playerHealth > 0) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + mend); }   // v0.1.75 blessings
        hurtFlash = Math.max(0f, hurtFlash - dt);
        passiveSpawnTimer += dt;
        if (passiveSpawnTimer >= 4.5f) {
            passiveSpawnTimer = 0f;
            boolean bioWorld = veil.dimension == MarshintineMistyVeil.OVERWORLD && chunkWorld.settings().preset == MarshintinePresets.BIOSPHERES;   // v0.1.45: the Biospheres world type
            MarshintineHollowSpheres.Sphere keptSph = veil.dimension == MarshintineMistyVeil.OVERWORLD && !bioWorld ? MarshintineDeepSpheres.near(chunkWorld.seed(), px, py, pz) : null;   // v0.1.63: the Kept Gardens deep below
            if (RbiScriptDatapackEngine.mobSpawning && ((veil.dimension == MarshintineOldKeeps.HOLLOW && MarshintineHollowSpheres.on(MarshintineTerrainGen.active)) || bioWorld || keptSph != null) && mobs.size() < 48) {   // the dome counts its own animals; the Hollow's creatures do not crowd them out   // v0.1.44: Highland animals live in the biospheres
                MarshintineHollowSpheres.Sphere sph = keptSph != null ? keptSph : bioWorld ? MarshintineBiosphereWorld.near(chunkWorld.seed(), px, pz) : MarshintineHollowSpheres.near(chunkWorld.seed(), px, pz);
                if (sph != null && mobs.stream().filter(m -> MarshintineHollowSpheres.inside(sph, m.x, m.y, m.z)).count() < MarshintineHollowSpheres.MAX_ANIMALS) {
                    for (int tries = 0, kind = MarshintineHollowSpheres.animal(worldRng), made = 0; tries < 6 && made < 2; tries++) {   // a pair of one kind
                        double[] sp = MarshintineHollowSpheres.spawnPoint(chunkWorld.seed(), sph, worldRng);
                        if (sp == null) continue;
                        byte feet = chunkWorld.getBlockIfLoaded((int) Math.floor(sp[0]), (int) sp[1], (int) Math.floor(sp[2]));
                        if (chunkWorld.getBlockIfLoaded((int) Math.floor(sp[0]), (int) sp[1] - 1, (int) Math.floor(sp[2])) == GRASS && (feet == AIR || feet == ROSE_FLOWER || feet == HEATHER_FERN)) {
                            mobs.add(new MobEntity(kind, sp[0], sp[1], sp[2])); made++;
                        }
                    }
                }
            }
            if (RbiScriptDatapackEngine.mobSpawning && mobs.size() < MarshintineGameRules.current.get("creatureCap") && chunkWorld != null && veil.dimension != MarshintineOldKeeps.HOLLOW && veil.dimension != MarshintineNexusHub.NEXUS && veil.dimension != MarshintineSky.SKY) {   // v0.1.24: no Highland animals in the Hollow; v0.1.99: nor in the Sky, which has its own
                double sx = px + (worldRng.nextBoolean() ? 1 : -1) * (16.0 + worldRng.nextDouble() * 18.0);
                double sz = pz + (worldRng.nextBoolean() ? 1 : -1) * (16.0 + worldRng.nextDouble() * 18.0);
                int bx = (int) Math.floor(sx), bz = (int) Math.floor(sz);
                int surf = chunkWorld.isAreaLoaded(bx, bz, 0) ? chunkWorld.findSurfaceY(bx, bz) : -1;
                byte ground = surf > 0 ? chunkWorld.getBlockIfLoaded(bx, surf, bz) : 0;
                if (surf > 56 && surf < 140 && (ground == GRASS || ground == (byte) MarshintineItemRegistry.HIGHLAND_SNOW) && chunkWorld.getBlockIfLoaded(bx, surf + 1, bz) == AIR) {
                    boolean night = Math.cos(worldTime * Math.PI * 2.0) < -0.2;
                    // v0.1.5: a flock of chickens on open grassland, or ducks on nearby water
                    if (!night && worldRng.nextInt(BIRD_SPAWN_ONE_IN) == 0 && mobs.size() < 14) spawnBirds(sx, sz, surf);
                    if (worldRng.nextInt(3) == 0 && mobs.size() < 18) spawnWildlife(sx, sz, surf);
                    // Herd weights per biome come from data/marshintine_biomes.rbis (Sleepy Valley: big herds) (v0.1.4)
                    BiomeProvider.Biome sb = BiomeProvider.getBiomeAt(activeRealmSeed, bx, bz);
                    MarshintineBiomeConfig.Snapshot bc = MarshintineBiomeConfig.get();
                    double wb = bc.baa[sb.ordinal()], wc = bc.coo[sb.ordinal()];
                    if (night && worldRng.nextInt(4) == 0) {
                        mobs.add(new MobEntity(MarshintinePassiveMobs.WISP, sx, surf + 1.6, sz));
                    } else if (wb + wc > 0 && worldRng.nextDouble() < Math.min(1.0, (wb + wc) / 2.0)) {
                        int kind = worldRng.nextDouble() * (wb + wc) < wb ? MarshintinePassiveMobs.BAA : MarshintinePassiveMobs.COO;
                        // v0.1.5: now and then a lone Ultra Elder Coo instead of a coo herd (never two near each other)
                        if (kind == MarshintinePassiveMobs.COO && worldRng.nextInt(ELDER_COO_RARITY) == 0 && mobs.stream().noneMatch(e -> e.kind == MarshintinePassiveMobs.ELDER_COO)
                                && (sb == BiomeProvider.Biome.HIGHLAND_MEADOWS || sb == BiomeProvider.Biome.SLEEPY_VALLEY || sb == BiomeProvider.Biome.WINDSWEPT_CRAGS || sb == BiomeProvider.Biome.OLD_GROWTH_WOODLAND)) {
                            mobs.add(new MobEntity(MarshintinePassiveMobs.ELDER_COO, sx, surf + 1.0, sz));
                            kind = -1;
                        }
                        int herd = kind < 0 ? 0 : (wb + wc) >= 4 ? 2 + worldRng.nextInt(3) : 1;
                        for (int hI = 0; hI < herd && mobs.size() < 16; hI++) {
                            double hx = sx + (hI == 0 ? 0 : worldRng.nextDouble() * 4 - 2), hz = sz + (hI == 0 ? 0 : worldRng.nextDouble() * 4 - 2);
                            int hs = chunkWorld.isAreaLoaded((int) Math.floor(hx), (int) Math.floor(hz), 0) ? chunkWorld.findSurfaceY((int) Math.floor(hx), (int) Math.floor(hz)) : -1;
                            if (hs < 0 || Math.abs(hs - surf) > 2) continue;
                            mobs.add(new MobEntity(kind, hx, hs + 1.0, hz));
                        }
                    }
                }
            }
        }
        aetherClock += dt; if (aetherClock >= MarshintineSkyRelics.MEND_EVERY) { aetherClock = 0f; MarshintineSkyRelics.aethermend(menu); }   /* v0.1.107 Aethermend */
        boolean headSubmerged = wet(chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 1.5), (int) Math.floor(pz)));
        if (headSubmerged) {
            submergedAir = Math.max(0f, submergedAir - dt / (1f + MarshintineEnchants.level(menu.armorTags[0], MarshintineEnchants.TIDEBREATH)));   // v0.1.92 Tidebreath
            if (submergedAir == 0f) {
                drownTick += dt;   /* v0.1.125: drowning damage and death are handled with the air bubbles below (hurtPlayer); the old respawn here could never run */
            }
        } else {
            submergedAir = Math.min(10.0f, submergedAir + dt * 3.5f);
        }
        MarshintineGamepad.tick(this, window, dt); MarshintineSubtitles.tick(dt); MarshintineSubtitles.listener(px, pz, yaw);   // v0.1.12 (v0.1.17: where the player listens from)
        if (menu.screen == BetaMenuSystem.Screen.IN_GAME) MarshintineBaa.tick(this, window, dt);   // [[Baa Added Ideas]]
        if (menu.screen == BetaMenuSystem.Screen.IN_GAME) altarBooks.tick(this, dt);   // visual polish: floating altar books
        musicTick(dt);   // v0.1.16 music director and jukebox
        if (menu.screen == BetaMenuSystem.Screen.IN_GAME) particleTick(dt);   // v0.1.17 particle engine
        if (menu.screen == BetaMenuSystem.Screen.TITLE) panorama.tick(dt);   // v0.1.17 title panorama
        if (menu.screen == BetaMenuSystem.Screen.IN_GAME && chunkWorld != null) MarshintineGeodes.tick(dt, chunkWorld, px, py, pz, worldRng, social.coop == null || !social.coop.connected());   // v0.1.14 budding crystal and chimes
        if (lastScreen == BetaMenuSystem.Screen.CHEST_UI && menu.screen != BetaMenuSystem.Screen.CHEST_UI) { social.containerChanged(menu.activeChestKey); if (menu.chestView != null) { for (String vk : menu.chestView) social.containerChanged(vk); } else if (menu.chestPartnerKey != null) social.containerChanged(menu.chestPartnerKey);   /* v0.1.165 both halves; v0.1.166 every page */ if (MarshintineStorage.personal(menu.activeChestKey)) SoundEngine.playCoffer(false); }   // v0.1.13 co-op containers
        lastScreen = menu.screen;
        if (MarshintineSettingsScreen.rawMouseDirty) { MarshintineSettingsScreen.rawMouseDirty = false; MarshintineControls.applyRawMouse(window); }   // v0.1.27
        if (MarshintineSettingsScreen.vsyncDirty) { MarshintineSettingsScreen.vsyncDirty = false; GameOptions.applyVsync(window); }
        if (MarshintineSettingsScreen.remeshRequested) { MarshintineSettingsScreen.remeshRequested = false; if (chunkWorld != null) for (var rc : chunkWorld.chunks.values()) rc.dirty = true; }
        if (menu.screen != BetaMenuSystem.Screen.IN_GAME && menu.screen != BetaMenuSystem.Screen.PAUSED) { { long _pf = MarshintineProfiler.start(); renderFrame(window, (float) now); MarshintineProfiler.end("render", _pf); } if (MarshintineShowcase.ON) MarshintineShowcase.afterRender(this, window); { long _pf = MarshintineProfiler.start(); glfwSwapBuffers(window); glfwPollEvents(); MarshintineProfiler.end("gpu and vsync wait", _pf); } MarshintineProfiler.endFrame(); double effectiveCap = (MarshintineSettingsScreen.fpsCap > 0) ? MarshintineSettingsScreen.fpsCap : 1000.0; double framePacerTarget = now + (1.0 / effectiveCap) * 0.94; while (org.lwjgl.glfw.GLFW.glfwGetTime() < framePacerTarget) { Thread.onSpinWait(); } continue; } MarshintineLuantiPolishEngine.tickControls(window, dt, chat, menu.screen == BetaMenuSystem.Screen.IN_GAME && !chat.chatOpen);
        String suiteMsg = MarshintineEngineSuite.tickQuickKeys(window, menu.screen == BetaMenuSystem.Screen.IN_GAME && !chat.isOpen()); if (suiteMsg != null) chat.addMessage(suiteMsg);
        MarshintineMovementFeel.tick(window, dt, onGround, Math.abs(vx) + Math.abs(vz) > 0.05, GameOptions.isDown(window, GameOptions.Key.SNEAK)); MarshintineCompanionEngine.tick(dt, chunkWorld, px, py, pz, menu); if (menu.screen == BetaMenuSystem.Screen.IN_GAME) { if (MarshintineGameRules.current.is("doFluidFlow")) MarshintineFluidEngine.tick(chunkWorld, dt); if (MarshintineGameRules.current.is("doFallingBlocks")) MarshintineFallingBlocks.tick(chunkWorld, dt, (id, dx, dy, dz) -> drops.add(new ItemDrop(id, dx, dy, dz))); } chat.tick(dt); RecipeUnlockJournal.tick(dt); handSwayX *= Math.max(0f, 1f - dt * 12f); handSwayY *= Math.max(0f, 1f - dt * 12f); slowSubsystemsAccum += dt; if (slowSubsystemsAccum >= 0.20f) { float sDt = slowSubsystemsAccum; slowSubsystemsAccum = 0f; if (RbiScriptDatapackEngine.mobSpawning && MarshintineGameRules.current.is("doWildlife") && veil.dimension != MarshintineNexusHub.NEXUS) HorizonWildlifeSystem.tick(chunkWorld, px, py, pz, sDt); HighlandWeatherEngine.tick(sDt, px, py, pz); MarshintineFishingEngine.tick(sDt, px, py, pz); if (MarshintineFishingEngine.isLineCast && !MarshintineSeas.isRod(menu.invIds[selectedSlot])) MarshintineFishingEngine.reset();   /* v0.1.119: switching away from the rod reels the line in */ MarshintineForagingEngine.tick(sDt, chunkWorld); MarshintineFertilizerAndWatering.tick(sDt); MarshintineFarmingEngine.tick(sDt, chunkWorld); MarshintineHusbandryEngine.tick(sDt, menu); if (veil.dimension != MarshintineNexusHub.NEXUS && MarshintineGameRules.current.is("doWildlife")) HorizonWildlifeSystem.tickExtendedFauna(sDt, (float) px, (float) py, (float) pz, menu.invIds[selectedSlot]); if (MarshintineGameRules.current.is("doChampions") && veil.dimension != MarshintineOldKeeps.HOLLOW && veil.dimension != MarshintineSky.SKY && veil.dimension != MarshintineNexusHub.NEXUS) InfernalChampionSystem.tick(chunkWorld, px, py, pz, sDt); else if (!InfernalChampionSystem.CHAMPIONS.isEmpty()) InfernalChampionSystem.clear();   /* v0.1.24: no Highland champions in the Hollow; v0.1.106: nor in the Sky */ MarshintineChunkPool.tickPrune(chunkWorld, px, pz, sDt); }






        if (menu.screen == BetaMenuSystem.Screen.IN_GAME && !chat.chatOpen) {
            physicsAccumulator += Math.min(dt, 0.05f);
            int physSteps = 0;
            while (physicsAccumulator >= FIXED_PHYSICS_DT && physSteps < MAX_PHYSICS_STEPS) {
                { long _pf = MarshintineProfiler.start(); updatePhysicsAndBreaking(window, FIXED_PHYSICS_DT); MarshintineProfiler.end("tick", _pf); }
                physicsAccumulator -= FIXED_PHYSICS_DT;
                physSteps++;
            }
            if (physSteps >= MAX_PHYSICS_STEPS) physicsAccumulator = 0f;
        } else physicsAccumulator = 0f;
            { long _pf = MarshintineProfiler.start(); renderFrame(window, (float) now); MarshintineProfiler.end("render", _pf); } if (MarshintineShowcase.ON) MarshintineShowcase.afterRender(this, window);
            { long _pf = MarshintineProfiler.start(); glfwSwapBuffers(window); glfwPollEvents(); MarshintineProfiler.end("gpu and vsync wait", _pf); } MarshintineProfiler.endFrame();   /* v0.1.197 the frame wheel's tree */ double effectiveCap = (MarshintineSettingsScreen.fpsCap > 0) ? MarshintineSettingsScreen.fpsCap : 1000.0; double framePacerTarget = now + (1.0 / effectiveCap) * 0.94; while (org.lwjgl.glfw.GLFW.glfwGetTime() < framePacerTarget) { Thread.onSpinWait(); }
        }
        worldLifecycle.saveOnExit();
        MarshintineAsyncMesher.shutdown(); MarshintineAsyncChunkWorker.shutdown();
        terrainRenderer.cleanup(chunkWorld); postFx.cleanup();
        glfwDestroyWindow(window); glfwTerminate();
    }

    private void updatePhysicsAndBreaking(long window, float dt) {
        Iterator<ItemDrop> it = drops.iterator();
        while (it.hasNext()) {
            ItemDrop d = it.next(); d.age += dt; d.vy -= 18.0 * dt; double ny = d.y + d.vy * dt;
            int bx = (int) Math.floor(d.x), by = (int) Math.floor(ny - 0.14), bz = (int) Math.floor(d.z);
            double dTop = by >= InfiniteChunkWorld.MIN_Y && by < InfiniteChunkWorld.MAX_Y ? MarshintineNaturalSlabs.top(chunkWorld.getBlock(bx, by, bz), chunkWorld.getMeta(bx, by, bz)) : 1.0;   /* v0.1.155 a drop rests on a natural slab */
            if (by >= InfiniteChunkWorld.MIN_Y && by < InfiniteChunkWorld.MAX_Y && isSolid(chunkWorld.getBlock(bx, by, bz)) && ny - 0.14 - by < dTop) { d.y = by + dTop + 0.14; d.vy = 0; } else d.y = ny;
            double dx = px - d.x, dy = (py + 0.8) - d.y, dz = pz - d.z, dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist != 0 && dist <= 1.8 * MarshintineBaubles.pullScale() && menu.hasRoom(d.blockId)) { d.x += (dx / dist) * 6.5 * dt; d.y += (dy / dist) * 6.5 * dt; d.z += (dz / dist) * 6.5 * dt; }
            if (!spectator && dist <= 0.75 && MarshintineGameRules.current.is("doItemPickup") && d.age >= 0.25f && menu.addItem(d.blockId, 1, d.tag)) { SoundEngine.playPop(); it.remove(); }   // full inventory: it stays on the ground
            else if (dropExpired(d)) it.remove();   // v0.1.40: ordinary drops go after 5 minutes, and anything that falls into the void goes at once
        }
        if (drops.size() > MAX_DROPS) trimDrops(drops);
        if (swingTimer != 0f) swingTimer = Math.max(0f, swingTimer - dt * 3.5f); if (sleepingTimer != 0f) { sleepingTimer = Math.max(0f, sleepingTimer - dt); worldTicks = MarshintineDayCycle.sleepTicks(sleepStartTicks, 1f - sleepingTimer / 2.2f); worldTime = MarshintineDayCycle.sunPhase(worldTicks); if (sleepingTimer == 0f) weather.current = WeatherSystem.Weather.CLEAR; return; }   // visual polish: an eased fade to sunrise
        while (!net.pendingBlocks.isEmpty()) { int[] b = net.pendingBlocks.poll(); if (b != null && b[1] >= InfiniteChunkWorld.MIN_Y && b[1] < InfiniteChunkWorld.MAX_Y && Math.abs((double) b[0] - px) < 4096 && Math.abs((double) b[2] - pz) < 4096) { if (b[3] > 255) chunkWorld.setBlock(b[0], b[1], b[2], b[3]); else chunkWorld.setBlock(b[0], b[1], b[2], (byte) b[3]); /* v0.1.170 flattened ids (packet 4) */ if (b.length > 4) chunkWorld.setMeta(b[0], b[1], b[2], b[4]); } }   // audit: in the world and near us; v0.1.78: with its state
        net.flushBlocks((x, y, z) -> chunkWorld.getMeta(x, y, z));   // v0.1.78: this frame's changes go out with their states
        if (net.isConnected()) { netSyncTimer += dt; if (netSyncTimer >= 0.05f) { netSyncTimer = 0f; net.sendMove(playerName, px, py, pz, yaw, pitch, menu.invIds[selectedSlot]); } }
        { long _pf = MarshintineProfiler.start(); tickChests(dt); MarshintineProfiler.end("tick/blocks/chests", _pf); } { long _pf = MarshintineProfiler.start(); MarshintineKilns.tick(menu, kilnWorld, dt); MarshintineProfiler.end("tick/blocks/kilns", _pf); } MarshintineKilns.breathe(kilnWorld, px, py, pz, dt, (long) (worldTicks * 7919));   /* v0.1.164 every kiln keeps its own fire */ MarshintineSmokeworks.tick(smokeWorld, dt); MarshintineSmokeworks.breathe(smokeWorld, px, py, pz, dt, (long) (worldTicks * 6151));   /* v0.1.177 */ tickJars(dt); if (MarshintineGameRules.current.is("doDaylightCycle")) worldTicks = MarshintineDayCycle.advance(worldTicks, dt * MarshintineGameRules.current.get("daySpeed") / 100f);   /* v0.1.168 game rule */ worldTime = MarshintineSky.sunPhase(veil.dimension, MarshintineDayCycle.sunPhase(worldTicks)); /* v0.1.103 the Sky is always day */ tickScripting(dt); if (MarshintineGameRules.current.is("doWeatherCycle")) weather.tick(dt, currentBiome, py - MarshintineStratosphere.snowLineShift(season())); if (MarshintineGameRules.current.is("doThunderstorms")) tickStorms(dt); soundEnvTimer += dt; if (soundEnvTimer >= 0.25f) { soundEnvTimer = 0f; SoundEngine.currentEnv = SoundPhysicsEngine.analyze(chunkWorld, px, py + 1.5, pz, px, py + 1.5, pz); }
        leafDecayTimer += dt; // (held torches light the world in the terrain shader now; no re-meshing while one is held)
        skyExposure += (sampleSkyExposure() - skyExposure) * Math.min(1f, dt * 1.6f);
        weather.tickAudio(dt, skyExposure < 0.2f);
        if (MarshintineGameRules.current.is("doLeafDecay")) { long _pf = MarshintineProfiler.start(); MarshintineLeafDecay.tick(chunkWorld, dt, this::spawnLeafDrop); MarshintineProfiler.end("tick/world/leaf decay", _pf); }   // v0.1.66
        { long _pf = MarshintineProfiler.start(); tickHotSprings(dt); MarshintineProfiler.end("tick/world/hot springs", _pf); }   // v0.1.73
        { long _pf = MarshintineProfiler.start(); MarshintineGlassworks.tick(chunkWorld, px, pz, dt, worldRng); MarshintineProfiler.end("tick/world/copper weathering", _pf); }   /* v0.1.171 copper bars weather */
        farmTimer += dt;
        loaderTimer += dt;
        if (loaderTimer >= 1.5f) { loaderTimer = 0f; MarshintineAstral.keepLoaded(chunkWorld); }   /* v0.1.97 chunk loaders */
        if (farmTimer >= 0.5f && !MarshintineGameRules.current.is("doCropGrowth")) farmTimer = 0f;   /* v0.1.169 */
        if (farmTimer >= 0.5f) {   // v0.1.71 the farm: hydration, growth, pumpkins, crops popping off
            { long _pf = MarshintineProfiler.start(); MarshintineFarm.tick(chunkWorld, farmTimer, px, pz, weather.current == WeatherSystem.Weather.RAIN, season(), worldRng, this::dropItem); MarshintineProfiler.end("tick/world/crops", _pf); }
            farmTimer = 0f;
        }
        if (leafDecayTimer > 0.5f) {
            leafDecayTimer = 0f;
            for (int a = 0; a != 48; a++) {
                int x = (int) px + worldRng.nextInt(64) - 32, y = 12 + worldRng.nextInt(100), z = (int) pz + worldRng.nextInt(64) - 32;
                if (!chunkWorld.isAreaLoaded(x, z, 3)) continue; // random ticks never force worldgen on the main thread
                byte b = chunkWorld.getBlockIfLoaded(x, y, z);
                if (b == GRASS) {
                    if (y + 1 < InfiniteChunkWorld.MAX_Y && isSolid(chunkWorld.getBlock(x, y + 1, z)) && !MarshintineNaturalSlabs.keepsGrass(chunkWorld.getBlock(x, y + 1, z), chunkWorld.getMeta(x, y + 1, z))) chunkWorld.setBlock(x, y, z, DIRT);   /* v0.1.155 grass under a natural slab stays grass */
                    else { int nx = x + worldRng.nextInt(3) - 1, ny = y + worldRng.nextInt(5) - 3, nz = z + worldRng.nextInt(3) - 1; if (ny >= InfiniteChunkWorld.MIN_Y && ny < InfiniteChunkWorld.MAX_Y && chunkWorld.getBlock(nx, ny, nz) == DIRT && (ny + 1 == 128 || !isSolid(chunkWorld.getBlock(nx, ny + 1, nz)))) chunkWorld.setBlock(nx, ny, nz, GRASS); }
                } else if (b == LEAVES && !hasNearbyLog(x, y, z)) { chunkWorld.setBlock(x, y, z, AIR); spawnLeafDrop(x, y, z); }
                else if (b == SAPLING && MarshintineWoods.isSapling(chunkWorld.getFlatIfLoaded(x, y, z))) { if (worldRng.nextInt(18) == 0) MarshintineWoods.grow(woodsPut, chunkWorld.getFlatIfLoaded(x, y, z), x, y, z, worldRng); }   /* v0.1.178 */
                else if (b == SAPLING && worldRng.nextInt(18) == 0) { int h = 4 + worldRng.nextInt(3); for (int ty = 0; ty != h + 1; ty++) chunkWorld.setBlock(x, y + ty, z, LOG); for (int lx = -2; lx != 3; lx++) for (int lz = -2; lz != 3; lz++) for (int ly = h - 1; ly != h + 2; ly++) if (Math.abs(lx) + Math.abs(lz) + Math.abs(ly - h) != 4 && chunkWorld.getBlock(x + lx, y + ly, z + lz) == AIR) chunkWorld.setBlock(x + lx, y + ly, z + lz, LEAVES); }
            }
        }
        boolean fwd = GameOptions.isDown(window, GameOptions.Key.FORWARD), bck = GameOptions.isDown(window, GameOptions.Key.BACK);
        boolean lft = GameOptions.isDown(window, GameOptions.Key.LEFT), rgt = GameOptions.isDown(window, GameOptions.Key.RIGHT);
        boolean jmp = GameOptions.isDown(window, GameOptions.Key.JUMP), snk = GameOptions.isDown(window, GameOptions.Key.SNEAK);
        updateFlightToggle(jmp, dt);
        if (flying) peakFallY = py;
        if (skyFall) { peakFallY = py; if (vy < -14) vy = -14; if (onGround || veil.dimension != MarshintineMistyVeil.OVERWORLD) skyFall = false; }   // v0.1.94: a soft fall out of the Sky
                boolean spr = GameOptions.isDown(window, GameOptions.Key.SPRINT) && fwd && !snk && hungerState.canSprint(); MarshintineMinds.player(px, py, pz, spr, snk, (float) Math.max(0, Math.min(1, 0.5 + Math.cos(worldTime * Math.PI * 2.0) * 0.9)), dt);   /* v0.1.219 what the animals sense */
        sprintFov += ((spr ? 4.2f : 0f) - sprintFov) * Math.min(1f, dt * 10f);
        byte bodyBlk = chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 0.4), (int) Math.floor(pz));
        byte headBlk = chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 1.5), (int) Math.floor(pz));
        boolean inWater = (wet(bodyBlk) || wet(headBlk));
        boolean inLava = MarshintineLava.isLava(chunkWorld, (int) Math.floor(px), (int) Math.floor(py + 0.4), (int) Math.floor(pz)) || MarshintineLava.isLava(chunkWorld, (int) Math.floor(px), (int) Math.floor(py + 1.5), (int) Math.floor(pz));   // v0.1.60
        { int burn = MarshintineBaubles.burn(MarshintineLava.burn(inLava && !creative, dt), worldRng); if (burn > 0 && MarshintineGameRules.current.is("fireDamage")) hurtPlayer(burn, inLava ? "SWAM IN LAVA" : "BURNED TO A CRISP"); }
        byte feetCell = chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz));
        onLadder = MarshintineConnectShapes.isLadder(feetCell) || MarshintineConnectShapes.isLadder(chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 1.0), (int) Math.floor(pz)));
        MarshintineStaging.feet = py; MarshintineStaging.sneaking = snk && !flying; inStaging = !spectator && MarshintineStaging.inside(chunkWorld, px, py, pz); onLadder |= inStaging;   /* v0.1.218 Timber Staging */
        // Suffocation (v0.1.5): eyes inside a solid opaque block hurt 1 HP every 0.5 s (the overlay hides the inside)
        int eyeCellY = (int) Math.floor(py + eyeHeight());
        byte eyeBlk = (eyeCellY >= InfiniteChunkWorld.MIN_Y && eyeCellY < InfiniteChunkWorld.MAX_Y) ? chunkWorld.getBlock((int) Math.floor(px), eyeCellY, (int) Math.floor(pz)) : 0;
        buriedBlock = !spectator && MarshintineSurvival.suffocates(eyeBlk) ? (eyeBlk & 0xFF) : 0;   // v0.1.70: spectators see through rock
        if (buriedBlock != 0) { suffocateTimer += dt; if (suffocateTimer >= 0.5f) { suffocateTimer -= 0.5f; hurtPlayer(1, "SUFFOCATED IN A WALL"); } } else suffocateTimer = 0f;
        boolean inQuicksand = (bodyBlk == QUICKSAND || headBlk == QUICKSAND || chunkWorld.getBlock((int)Math.floor(px), (int)Math.floor(py - 0.1), (int)Math.floor(pz)) == QUICKSAND);
        if (inQuicksand) { vy = jmp ? 2.6 : -0.65; onGround = false; }
        gear.refresh(menu.invIds, menu.invCounts);
        boolean aboveHeadWet = wet(chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 2.5), (int) Math.floor(pz)));
        if (wet(headBlk) && gear.snorkelBreathes(true, aboveHeadWet)) { airTimer = 0f; drownDamageTimer = 0f; playerAir = 20; }
        else if (wet(headBlk) && !MarshintineShrines.blessed(MarshintineShrines.CAOL)) { airTimer += dt; if (airTimer >= gear.airInterval() * MarshintineBaubles.airScale()) {   /* v0.1.112 Loch Rings */ airTimer = 0f; if (playerAir > 0) playerAir--; }
            if (playerAir == 0) { drownDamageTimer += dt; if (drownDamageTimer >= 1.0f) { drownDamageTimer -= 1.0f; SoundEngine.playBlock(WATER, true); if (MarshintineGameRules.current.is("drowningDamage")) hurtPlayer(2, "DROWNED IN A HIGHLAND LOCH"); } } else drownDamageTimer = 0f; }
        else { airTimer = 0f; drownDamageTimer = 0f; playerAir = 20; }
        tickBoats(dt, fwd, bck, lft, rgt, snk);
        tickAirships(dt, fwd, bck, lft, rgt, snk, jmp, GameOptions.isDown(window, GameOptions.Key.SPRINT));   // v0.1.26
        { long _pf = MarshintineProfiler.start(); tickPhaseC(dt); MarshintineProfiler.end("tick/creatures/farm animals and eggs", _pf); }
        spawnJellyfish(dt); spawnShoreLife(dt);
        spawnWolfPacks(dt);   /* v0.1.95 */
        { long _pf = MarshintineProfiler.start(); tickHostiles(dt); MarshintineProfiler.end("tick/creatures/hostiles", _pf); }   // v0.1.6 hostile creatures
        { long _pf = MarshintineProfiler.start(); tickCampfires(dt); MarshintineProfiler.end("tick/blocks/campfires", _pf); }
        { long _pf = MarshintineProfiler.start(); tickLogic(dt); MarshintineProfiler.end("tick/marshdust signals", _pf); }
        coreTickTimer += dt; while (coreTickTimer >= 0.05f) { coreTickTimer -= 0.05f; if (MarshintineCommandCores.CORES.isEmpty()) continue; long _pf = MarshintineProfiler.start(); MarshintineCommandCores.tick(coreWorld, coreRunner); MarshintineProfiler.end("tick/command cores", _pf); }   /* v0.1.197 twenty core ticks a second */   // Marshdust signals (v0.1.6)
        { long _pf = MarshintineProfiler.start(); machines.tick(dt, fwd, bck, snk); MarshintineProfiler.end("tick/machines", _pf); }   // v0.1.7 minecarts, fireworks, monster cages, cobwebs
        { long _pf = MarshintineProfiler.start(); social.tick(dt); MarshintineProfiler.end("tick/co-op and chat", _pf); }                    // v0.1.8 co-op and chat mesh
        { long _pf = MarshintineProfiler.start(); veil.tick(dt); MarshintineProfiler.end("tick/misty veil", _pf); }                      // v0.1.9 portals, bosses, potions
        { long _pf = MarshintineProfiler.start(); MarshintineVoidNet.tick(this, veil.blocks, dt); MarshintineProfiler.end("tick/void storage", _pf); }   // v0.1.25 import and export buses
        { long _pf = MarshintineProfiler.start(); tickHarpoons(dt); MarshintineProfiler.end("tick/creatures/harpoons", _pf); }
        menu.hotbarSelected = selectedSlot;
        if (!cursorLocked || menu.screen != BetaMenuSystem.Screen.IN_GAME) MarshintineControls.releaseMouseLatches();   // v0.1.27
        combatRightClick(!spectator && cursorLocked && menu.screen == BetaMenuSystem.Screen.IN_GAME && MarshintineControls.useHeld(windowHandle));
        if (spectatorToast > 0f) spectatorToast = Math.max(0f, spectatorToast - dt);
        if (rememberTimer > 0f) rememberTimer = Math.max(0f, rememberTimer - dt);   /* v0.1.169 */
        MarshintineWindAudio.update(py);   // high-altitude wind (Weather slider)
        ventScanTimer -= dt; if (ventScanTimer <= 0f) { ventScanTimer = 0.5f; scanVents(); }
        for (int[] v : nearVents) if (Math.abs(px - (v[0] + 0.5)) < 0.7 && Math.abs(pz - (v[2] + 0.5)) < 0.7 && py >= v[1] && py < v[1] + v[3]) { vy = Math.min(vy + 14.0 * dt, 3.5); }   // vent updraft
        if (riding != null || piloting != null) { onGround = true; vx = vy = vz = 0; peakFallY = py; wasAirborne = false; }
        if (mount != null && (snk || !mobs.contains(mount) || riding != null || piloting != null || spectator)) MarshintineLeads.dismount(this);   /* v0.1.201 sneak to get down */
        double mf = (fwd ? 1 : 0) - (bck ? 1 : 0), ms = (rgt ? 1 : 0) - (lft ? 1 : 0), len = Math.hypot(mf, ms);
        double padScale = 1.0;
        if (len == 0) { double[] pad = MarshintineGamepad.move(); if (pad != null) { mf = pad[0]; ms = pad[1]; len = Math.hypot(mf, ms); padScale = Math.min(1.0, len); } }   /* v0.1.184 analog walking: tilt a little to creep */
        if (riding != null || piloting != null) { mf = 0; ms = 0; len = 0; }
        if (len != 0) { BetterStatsTracker.distanceWalked += 4.317 * dt * padScale; walkBobPhase += dt * (spr ? 13.5f : 9.5f) * (float) padScale;
            mf = mf / len * padScale; ms = ms / len * padScale; walkBobTime += dt * (spr ? 12.0 : 9.0); stepTimer += dt;
            if (inWater && riding == null && !spectator && stepTimer >= (onGround ? 0.42f : 0.62f)) { stepTimer = 0f; if (onGround) SoundEngine.playSplash(); else SoundEngine.playSwimStroke(); MarshintineParticles.WORLD.splash(px, Math.floor(py) + 0.9, pz, onGround ? 6 : 3); }   // v0.1.5 splashes, visual polish swim strokes
            if (onGround && !inWater && stepTimer >= 0.42f && wet(feetCell)) { stepTimer = 0f; SoundEngine.playSplash(); }   /* visual polish: paddling in the shallows splashes */
            if (onGround && !inWater && stepTimer >= 0.42f) { stepTimer = 0f; int bx = (int) Math.floor(px), by = (int) Math.floor(py - 0.2), bz = (int) Math.floor(pz); if (by >= InfiniteChunkWorld.MIN_Y && by < InfiniteChunkWorld.MAX_Y && chunkWorld.getBlock(bx, by, bz) != AIR) SoundEngine.playStep((byte) MarshintineNaturalSlabs.soundAs(chunkWorld.getBlock(bx, by, bz), chunkWorld.getMeta(bx, by, bz))); }
        }
        if (py <= InfiniteChunkWorld.SEA_LEVEL - 18 && veil.dimension == MarshintineMistyVeil.OVERWORLD) { caveSoundTimer -= dt; if (caveSoundTimer <= 0f) {   // v0.1.29 fix: overworld only (it rumbled in the Hollow)
            caveSoundTimer = 18f + worldRng.nextFloat() * 14f;
            int cb = MarshintineCaveBiomes.on(MarshintineTerrainGen.active) ? MarshintineCaveBiomes.biomeAt(activeRealmSeed, (int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)) : MarshintineCaveBiomes.ORDINARY;
            switch (cb) {   // v0.1.30: each cave biome sounds like itself
                case MarshintineCaveBiomes.FLOODED -> { SoundEngine.playCaveDrip(); caveSoundTimer *= 0.4f; }
                case MarshintineCaveBiomes.GLIMMER -> { SoundEngine.playChime(0.8 + worldRng.nextDouble() * 0.7, 0.7f); SoundEngine.playChime(1.0 + worldRng.nextDouble() * 0.5, 0.4f); caveSoundTimer *= 0.6f; }
                case MarshintineCaveBiomes.MAGMA_TUBES -> { SoundEngine.playMagmaBubble(); caveSoundTimer *= 0.6f; }
                case MarshintineCaveBiomes.CHASM -> { SoundEngine.playCaveAmbience(); SoundEngine.playChasmFall(); }
                default -> SoundEngine.playCaveAmbience();
            }
        } }
        double spd = (1.0 + 0.08 * MarshintineEnchants.level(menu.armorTags[3], MarshintineEnchants.SWIFTNESS)) * (snk ? 1.8 : (spr ? 5.612 : 4.317)) * veil.speedMult() * MarshintineShrines.speedScale() * MarshintineCurses.bogScale(menu.armorIds, menu.armorTags) /* v0.1.152 the Curse of the Bog */, rad = Math.toRadians(yaw), sin = Math.sin(rad), cos = Math.cos(rad);
        boolean swimming = inWater && !inQuicksand;
        spd *= MarshintineBaubles.speedScale();   /* v0.1.112 Stag's Rings */
        if (swimming) spd *= gear.swimFactor();
        if (flying) spd = spr ? 21.0 : 10.9;                     // v0.1.6 creative flight
        else if (blocking) spd = Math.min(spd, 1.8);             // a raised shield slows you to a walk
        if (mount != null) { spd = MarshintineLeads.rideSpeed(spr) * (swimming ? 0.45 : 1.0); peakFallY = py; }   /* v0.1.201 on a garron: walk on or gallop; it takes the falls */
        vx = (mf * sin + ms * cos) * spd; vz = (-mf * cos + ms * sin) * spd;
        if (grappleTime > 0f) { grappleTime -= dt; vx += grappleVx; vz += grappleVz; grappleVx *= Math.max(0.0, 1.0 - dt * 1.6); grappleVz *= Math.max(0.0, 1.0 - dt * 1.6); peakFallY = py; }   // v0.1.18 grappling hook
        if (swimming) {
            // Classic swimming (v0.1.5): 0.8 drag per tick, slow sinking, Space swims up
            vy = MarshintineSurvival.swimVy(vy, jmp, dt);
            if (len != 0 || jmp) hungerState.addExhaustion(MarshintineHunger.EX_SWIM_BLOCK * (float) (Math.hypot(vx, vz) + Math.abs(vy)) * dt);
        } else if (flying) {
            vy = jmp ? 8.0 : (snk ? -8.0 : 0.0);
            if (snk && onGround) flying = false;   // land
        } else {
            if (jmp && onGround) { vy = MarshintineStratosphere.jumpVy(8.4 * MarshintineBaubles.jumpScale(), py) * (mount != null ? MarshintineLeads.JUMP_SCALE : 1.0);   /* v0.1.201 a garron jumps higher */   /* v0.1.112 the Hare's-foot Charm */ onGround = false; hungerState.addExhaustion(spr ? MarshintineHunger.EX_SPRINT_JUMP : MarshintineHunger.EX_JUMP); }
            vy -= 28.0 * dt;
        }
        if (spr && len != 0 && !swimming) hungerState.addExhaustion(MarshintineHunger.EX_SPRINT_BLOCK * (float) spd * dt);
        if (!creative && !spectator) { float ch = MarshintineCurses.hungerPerSecond(menu.armorIds, menu.armorTags); if (ch > 0) hungerState.addExhaustion(ch * dt); }   /* v0.1.152 the Curse of Hunger */
        if (!spectator) { double[] hv = MarshintineBees.honey(chunkWorld, px, py, pz, vx, vy, vz, onGround); vx = hv[0]; vy = hv[1]; vz = hv[2]; if (hv[3] > 0) peakFallY = py; }   /* v0.1.150 honey blocks */
        double[] specPos = null, specVel = null;   // v0.1.70: spectators fly through everything
        if (chairSeat != null) {   /* v0.1.191 sitting on a chair or stool: sneak (or lose the chair) to stand */
            int sf = chunkWorld.getFlatIfLoaded(chairSeat[0], chairSeat[1], chairSeat[2]);
            if (snk || !MarshintineHome.seat(sf) || riding != null || piloting != null) { py = chairSeat[1] + 1.0; chairSeat = null; vy = 0; }
            else { specPos = new double[]{chairSeat[0] + 0.5, chairSeat[1] + MarshintineHome.seatHeight(sf) - 0.75 + SEAT_DROP, chairSeat[2] + 0.5}; specVel = new double[3]; }
        }
        if (spectator && riding == null && piloting == null) { specVel = MarshintineSpectator.velocity(mf, ms, jmp, snk, yaw, spectatorSpeed, GameOptions.isDown(window, GameOptions.Key.SPRINT)); specPos = MarshintineSpectator.move(px, py, pz, specVel, dt); if (explorer) { vx = specVel[0]; vy = specVel[1]; vz = specVel[2]; specPos = null; } }   /* v0.1.169 an Explorer flies but stays solid */
        double nx = px + vx * dt; boolean hitX = collidesBox(nx, py, pz); if (hitX && specPos == null) { double up = stepUp(nx, py, pz); if (up > 0) { py += up; stepEye -= (float) up; hitX = false; } }   /* v0.1.155 walk up half steps */ if (!hitX && (!snk || !onGround || hasSupport(nx, py, pz))) px = nx;
        double nz = pz + vz * dt; boolean hitZ = collidesBox(px, py, nz); if (hitZ && specPos == null) { double up = stepUp(px, py, nz); if (up > 0) { py += up; stepEye -= (float) up; hitZ = false; } } if (!hitZ && (!snk || !onGround || hasSupport(px, py, nz))) pz = nz;
        stepEye *= (float) Math.exp(-dt * 13.0);
        // Auto-jump: walking into a one-block step with room above it hops up (Options > Controls)
        if (GameOptions.autoJump && onGround && !snk && !inWater && len != 0 && vy <= 0
                && ((hitX && !collidesBox(px + vx * 0.12, py + 1.05, pz)) || (hitZ && !collidesBox(px, py + 1.05, pz + vz * 0.12)))) { vy = 8.4; onGround = false; }
        // Ladders (v0.1.5): Forward into the wall or Jump climbs, sneaking slides down slowly, falling is capped
        if (onLadder) vy = inStaging ? MarshintineStaging.climbVy(vy, jmp, snk) : MarshintineSurvival.ladderVy(vy, jmp || (fwd && (hitX || hitZ)), snk);
        if (riding == null && !flying && !spectator) { double lift = MarshintineIndustry.liftVy(this, jmp, snk); if (!Double.isNaN(lift)) { vy = lift; peakFallY = py; onGround = false; } }   /* v0.1.233 a Lift Winch holds you in its shaft */
        if (riding == null && !flying && !spectator) { double[] pc = MarshintineIndustry.carry(this, dt); if (pc != null && vy <= pc[3] + 0.5) { if (!collidesBox(px + pc[0], py, pz)) px += pc[0]; if (!collidesBox(px, py, pz + pc[2])) pz += pc[2]; py = pc[1]; vy = 0; onGround = true; peakFallY = py; } }   /* v0.1.235 a platform deck carries you */
        if (riding == null && !onLadder && !snk) {   // v0.1.18 thermal updrafts over open magma
            double ud = MarshintineVerticality.updraft(vertBlocks, px, py, pz);
            if (ud > 0) { vy = MarshintineVerticality.liftVy(vy, ud, dt); peakFallY = py; onGround = false; }
        }
        if (riding == null && !flying && !swimming && !onLadder && menu.invIds[selectedSlot] == MarshintineStratosphere.HIGHLAND_GLIDER && !MarshintineToolWear.brokenAt(selectedSlot)) {   // v0.1.19 Highland Glider
            double[] gv = {vx, vy, vz}; double wx = vx, wz = vz;
            if (MarshintineStratosphere.glide(gv, yaw, MarshintineVerticality.updraft(vertBlocks, px, py, pz), dt, onGround, MarshintineSkyRelics.galewing(heldEnch(MarshintineEnchants.GALEWING)))) {
                vx = gv[0]; vy = gv[1]; vz = gv[2]; peakFallY = py;   // no fall damage while gliding
                if (vy < 0) vy *= 1.0 - 0.15 * heldEnch(MarshintineEnchants.UPDRAFT);   // v0.1.92 Updraft
                glideWear += dt; if (glideWear >= 1f && !creative) { glideWear = 0f; if (ToolAttributeSystem.damageTool(selectedSlot, MarshintineStratosphere.HIGHLAND_GLIDER)) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; chat.addMessage("YOUR GLIDER TORE"); } }   // v0.1.20 balance: 400 s of flight
                double gx = px + (gv[0] - wx) * dt, gz = pz + (gv[2] - wz) * dt;   // walking already moved us by the input velocity; add the rest
                if (!collidesBox(gx, py, pz)) px = gx;
                if (!collidesBox(px, py, gz)) pz = gz;
            }
        }
        // Breaching the surface: swimming into a shore or boat edge with Space hops up onto it
        if (riding == null && swimming && jmp) for (MarshintineCurrach.Boat b : currachs.boats) if (Math.hypot(b.x - px, b.z - pz) < 1.3 && Math.abs(b.y - py) < 1.2) { riding = b; break; }   // climb into a currach from the water
        if (riding == null && swimming && jmp && (hitX || hitZ) && !wet(headBlk) && !collidesBox(px + vx * 0.12, py + 1.05, pz + vz * 0.12)) vy = MarshintineSurvival.BREACH_HOP_VY;
        if (!spectator && riding == null && piloting == null && vy < 0) { int fx = (int) Math.floor(px), fz = (int) Math.floor(pz); int k = MarshintineAerclouds.driftBelow(y -> (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) ? 0 : (chunkWorld.getBlock(fx, y, fz) & 0xFF) | (chunkWorld.getMeta(fx, y, fz) << 8), (int) Math.floor(py + 0.01)); if (k >= 0) { vy = MarshintineAerclouds.driftVy(vy, k); peakFallY = py; } }   /* v0.1.102 a Driftcloud's warmth */
        double ny = py + vy * dt; if (riding != null || piloting != null) { /* seated: the boat carries the player */ } else if (!collidesBox(px, ny, pz)) { py = ny; onGround = false; } else { double bounce = 0; if (vy < 0 && !spectator) { int fx = (int) Math.floor(px), fy = (int) Math.floor(ny - 0.05), fz = (int) Math.floor(pz); if (MarshintineAerclouds.spring(chunkWorld.getBlock(fx, fy, fz), chunkWorld.getMeta(fx, fy, fz))) bounce = MarshintineAerclouds.bounceVy(vy, snk); }   /* v0.1.102 a Springcloud throws you back up */
            if (bounce > 0) { vy = bounce; onGround = false; peakFallY = py; wasAirborne = false; } else { if (vy < 0) onGround = true; vy = 0; } }
        if (specPos != null) { px = specPos[0]; py = specPos[1]; pz = specPos[2]; vx = specVel[0]; vy = specVel[1]; vz = specVel[2]; onGround = false; peakFallY = py; grappleTime = 0f; }
        if (mount != null) MarshintineLeads.carry(this, dt);   /* v0.1.201 */

        int heldForMobs = spectator ? 0 : menu.invIds[selectedSlot] & 0xFFFF;   // v0.1.70: animals don't follow a spectator's wheat
        MarshintinePassiveMobs.worldMobs = mobs;
        for (MobEntity m : mobs) {
            if (m == mount) continue;   /* v0.1.201 the rider moves it */
            if (!chunkWorld.isAreaLoaded((int) Math.floor(m.x), (int) Math.floor(m.z), 1)) continue; // freeze mobs near unloaded chunks
            float mdt = MarshintineFastLane.mobStep(m, Math.max(Math.abs(m.x - px), Math.abs(m.z - pz)), m.tamed || MarshintineBosses.isBoss(m.kind), dt);   /* v0.1.193 Fast Lane: far animals think less often */
            if (mdt > 0f) { long _pf = MarshintineProfiler.start(); MarshintinePassiveMobs.tick(m, chunkWorld, worldRng, px, py, pz, heldForMobs, mdt); MarshintineProfiler.end("tick/creatures/passive animals", _pf); }
        }
        { long _pf = MarshintineProfiler.start(); MarshintineLeads.tick(this, dt); MarshintineProfiler.end("tick/creatures/leads", _pf); }   /* v0.1.201 */
        { long _pf = MarshintineProfiler.start(); MarshintineFauna.styleWolves(this); MarshintineBreeding.tick(this, dt); MarshintineFauna.skyTick(this, dt); MarshintineGoats.tick(this, dt); MarshintineFoxes.tick(this, dt); MarshintineIndustry.tick(this, dt); for (String fe : MarshintineCarpentry.takeFeats()) feat(fe);   /* v0.1.216 feats earned at the Joiner's Bench */ MarshintineProfiler.end("tick/creatures/breeding and starbells", _pf); }   /* v0.1.203 */
        { long _pf = MarshintineProfiler.start(); MarshintineRopes.tick(this, dt); MarshintineSwingLanterns.tick(this, dt); MarshintineStaging.tick(this); MarshintineProfiler.end("tick/ropes and lanterns", _pf); }   /* v0.1.204 */
        if (GameOptions.effectiveDifficulty() == 0) mobs.removeIf(MarshintineGameApp::peacefulRemoves);   /* v0.1.204 fix: on Peaceful no monster stays, whatever spawned it (structures, rifts, spawners, riders) */
        // v0.1.5 wildlife: wolf bites on other mobs, and who hurt the player (tamed wolves answer)
        for (MobEntity[] bite : new java.util.ArrayList<>(MarshintineWildlife.pendingBites)) if (mobs.contains(bite[1])) { SoundEngine.playMobCall(MarshintineWildlife.WOLF, Math.hypot(bite[0].x - px, bite[0].z - pz)); damageMob(bite[1], MarshintineWildlife.WOLF_BITE_MOB, false); }
        MarshintineWildlife.pendingBites.clear();
        if (MarshintinePassiveMobs.pendingPlayerDamage > 0) {
            int pd = MarshintinePassiveMobs.pendingPlayerDamage; MarshintinePassiveMobs.pendingPlayerDamage = 0;
            MobEntity by = MarshintinePassiveMobs.lastAttacker; MarshintinePassiveMobs.lastAttacker = null; String champCause = InfernalChampionSystem.takeCause();
            MarshintineWildlife.setPackTarget(by, mobs);
            boolean wolf = by != null && by.kind == MarshintineWildlife.WOLF;
            SoundEngine.playMobCall(wolf ? MarshintineWildlife.WOLF : MarshintinePassiveMobs.ELDER_COO, 1.0);
            String cause = by != null && MarshintineHostiles.isHostile(by.kind) ? MarshintineHostiles.deathCause(by.kind) : wolf ? "MAULED BY A HIGHLAND WOLF" : champCause != null ? champCause : "TRAMPLED BY THE ULTRA ELDER COO";   /* v0.1.211 the champion that struck */
            hurtPlayerBy(pd, cause, by != null ? by.x : px, by != null ? by.z : pz);
        }
        // Now and then a nearby animal calls out (Mobs volume)
        mobCallTimer -= dt;
        if (mobCallTimer <= 0f) {
            mobCallTimer = 6f + worldRng.nextFloat() * 10f;
            MobEntity caller = null; double best = 20.0;
            for (MobEntity m : mobs) { double d = Math.hypot(m.x - px, m.z - pz); if (d < best && worldRng.nextInt(3) != 0) { best = d; caller = m; } }
            if (caller != null) {
                MarshintineSubtitles.from(caller.x, caller.z);   // v0.1.17: the subtitle points at the creature
                if (caller.kind == MarshintineWildlife.WOLF && caller.tamed && caller.hp >= 0 && caller.hp < MarshintineWildlife.WOLF_TAME_HP * 0.3) SoundEngine.playWolfWhine(best);
                else SoundEngine.playMobCall(caller.kind, best);
            }
        }
        // Wisps fade away at dawn; everything far from the player despawns
        boolean daytime = Math.cos(worldTime * Math.PI * 2.0) > -0.2;
        mobs.removeIf(m -> !m.tamed && !MarshintineLeads.keeps(m) && ((m.isWisp && daytime && worldRng.nextInt(400) == 0) || Math.hypot(m.x - px, m.z - pz) > 96));
        hearts.removeIf(hp -> (hp[3] += dt) > 1.2);
        { int got = MarshintineExperience.tick(dt, px, py, pz); if (got > 0 && !spectator) gainXp(got);   // v0.1.92 experience motes drift in
          orbSpark += dt; if (orbSpark > 0.06f) { orbSpark = 0f; for (double[] o : MarshintineExperience.ORBS) if (Math.abs(o[0] - px) < 48 && Math.abs(o[2] - pz) < 48) MarshintineParticles.WORLD.spawn(MarshintineParticles.Kind.SPARKLE, o[0], o[1], o[2], 0, 0.2, 0, o[3] >= 10 ? 0xFFE86A : o[3] >= 3 ? 0xC8F05A : 0x8CE85A, 0.22f, o[3] >= 10 ? 2.4f : o[3] >= 3 ? 1.8f : 1.3f); } }

        targetBlock = null; placeBlock = null;
        double eyeY = py + eyeHeight(), yR = Math.toRadians(yaw), pR = Math.toRadians(pitch);
        double dx = Math.sin(yR) * Math.cos(pR), dy = -Math.sin(pR), dz = -Math.cos(yR) * Math.cos(pR);
        int prevX = (int) Math.floor(px), prevY = (int) Math.floor(eyeY), prevZ = (int) Math.floor(pz);
        for (double t = 0.1; t <= 4.5; t += 0.05) {
            int bx = (int) Math.floor(px + dx * t), by = (int) Math.floor(eyeY + dy * t), bz = (int) Math.floor(pz + dz * t);
            if (by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) break;
            byte b = chunkWorld.getBlock(bx, by, bz);
            // plants only count inside their compact selection box (v0.1.4), so the ray can pass beside them
            if (b != AIR && b != WATER && MarshintineBlockProps.selectionContains(b, chunkWorld.getMeta(bx, by, bz), px + dx * t - bx, eyeY + dy * t - by, pz + dz * t - bz) && (!MarshintineMasonry.isCarved(b, chunkWorld.getMeta(bx, by, bz)) || MarshintineMasonry.rayHits(bx, by, bz, px, eyeY, pz, dx, dy, dz))) {   /* v0.1.160 through the cut-away parts of a carving */ targetBlock = new int[]{bx, by, bz}; placeBlock = (prevX == bx && prevY == by && prevZ == bz) ? new int[]{bx, by + 1, bz} : new int[]{prevX, prevY, prevZ}; break; }   /* v0.1.155: through the open top of a half block, place above it */
            if (bx == prevX && by == prevY && bz == prevZ) continue;
            prevX = bx; prevY = by; prevZ = bz;
        }

        if (spectator) { targetBlock = null; placeBlock = null; breakProgress = 0f; }   // v0.1.70: nothing to aim at
        boolean hammerHeld = MarshintineMasonryPlay.hammerFrame(this, cursorLocked && menu.screen == BetaMenuSystem.Screen.IN_GAME && MarshintineControls.attackHeld(window) && aimedMob(3.5) == null);   /* v0.1.162 the Mason's Hammer strikes off parts, never digs */
        if (!hammerHeld && cursorLocked && menu.screen == BetaMenuSystem.Screen.IN_GAME && MarshintineControls.attackHeld(window) && targetBlock != null && aimedMob(3.5) == null) {
            byte tid = chunkWorld.getBlock(targetBlock[0], targetBlock[1], targetBlock[2]); int tool = MarshintineToolWear.heldOrHand(selectedSlot);   // v0.1.91: a broken tool digs like a hand
            // Hardness and the right tool come from data/marshintine_blocks.rbis (v0.1.4); hardness -1 cannot be broken
            // v0.1.69: the classic timings (MarshintineMining): speed / hardness / 30 a tick, / 100 without a good enough tool
            int tflat = chunkWorld.getFlatIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]);   /* v0.1.171 a flattened block digs like the block it names (glass slabs dig like glass) */
            boolean carvedT = MarshintineMasonry.isCarved(tid, chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]));   /* v0.1.160 a carved block digs as its stone or wood */
            boolean harvest = carvedT ? MarshintineTools121.canHarvest(tool, MarshintineMasonryPlay.mineAs(targetBlock[0], targetBlock[1], targetBlock[2]), MarshintineMasonryPlay.mineMeta(targetBlock[0], targetBlock[1], targetBlock[2])) : tflat != 0 ? MarshintineTools121.canHarvest(tool, MarshintineFlatBlocks.mineAs(tflat), 0) : MarshintineTools121.canHarvest(tool, tid & 0xFF, chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]));
            int mineId = carvedT ? MarshintineMasonryPlay.mineAs(targetBlock[0], targetBlock[1], targetBlock[2]) : tflat != 0 ? MarshintineFlatBlocks.mineAs(tflat) : MarshintinePumpkins.mineAs(tid, chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]));   // v0.1.71: pumpkins cut like wood
            int effLvl = Math.max("EFFICIENCY".equals(ToolAttributeSystem.slotEnchantName.get(selectedSlot)) ? ToolAttributeSystem.slotEnchantLevel.getOrDefault(selectedSlot, 1) : 0, heldEnch(MarshintineEnchants.EFFICIENCY));   // v0.1.92
            float mult = MarshintineMining.perSecond(mineId, tool, harvest, effLvl, gear.miningMultiplier(MarshintineBlockData.tool(mineId))) * MarshintineShrines.miningScale() * MarshintineSkyForge.digScale(heldEnch(MarshintineEnchants.SKYFORGED) > 0 ? menu.invTags[selectedSlot] : 0) * MarshintineBaubles.digScale();   /* v0.1.112 Miner's Bands */   // v0.1.75: Gormal, or the gods' anger; v0.1.108 Skyforged
            boolean guardedDrive = MarshintineVoidNet.protectedDrive(veil.blocks, targetBlock[0], targetBlock[1], targetBlock[2]);
            if (MarshintineCommandCores.owns(tflat) && !MarshintineCommandCores.mayUse(creative)) { mult = 0f; if (breakProgress == 0f) chat.addMessage("ONLY A CREATIVE PLAYER WITH CHEATS ON CAN BREAK A COMMAND CORE"); breakProgress = 0.001f; }   /* v0.1.197 */
            if (guardedDrive) { mult = 0f; if (breakProgress == 0f) chat.addMessage("EMPTY THE VOID DRIVE FIRST (TAKE ITS ITEMS OUT AT A TERMINAL)"); breakProgress = 0.001f; }   // v0.1.25
            breakProgress += dt * mult;
            if (creative && MarshintineBlockData.hardness(tid & 0xFF) >= 0 && !guardedDrive) breakProgress = 1.0f;   // v0.1.6: instant breaking (maintenance 2026-12-22: never a drive holding items, which lost them all)
            if (MarshintineCommandCores.owns(tflat) && !MarshintineCommandCores.mayUse(creative)) breakProgress = Math.min(breakProgress, 0.001f);   /* v0.1.197 a Command Core needs creative with cheats on, even for creative's instant breaking */
            if (breakProgress >= 1.0f && isOre(tid & 0xFF)) { MarshintineHostiles.oreX = targetBlock[0]; MarshintineHostiles.oreY = targetBlock[1]; MarshintineHostiles.oreZ = targetBlock[2]; MarshintineHostiles.oreTime = MarshintineHostiles.now; }
            if (breakProgress >= 1.0f) { MarshintineHollowRuins.heardAt = MarshintineHostiles.now; hungerState.addExhaustion(MarshintineHunger.EX_MINE); lastBrokenMeta = chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]);
                abyssTunnel(tool, tid & 0xFF, lastBrokenMeta, targetBlock);   // v0.1.82
                { int fed = MarshintineRootwood.feedOnBreak(tool, worldRng); if (fed > 0 && !creative) hungerState.eat(fed, 0.2f); }   // v0.1.87: the root drinks from the stone
                if (!creative && harvest && heldEnch(MarshintineEnchants.SILK_TOUCH) == 0) { int bxp = MarshintineExperience.forBlock(tid, lastBrokenMeta, isOre(tid & 0xFF)); if (bxp > 0) MarshintineExperience.drop(targetBlock[0] + 0.5, targetBlock[1] + 0.3, targetBlock[2] + 0.5, bxp, worldRng); }   // v0.1.92 experience
                if ((tid & 0xFF) == MarshintineStates114.STONE_HOST && lastBrokenMeta == MarshintineAbyss.S_ROOTHEART && veil.dimension == MarshintineOldKeeps.HOLLOW && !creative) rootheartBroken(targetBlock);   // v0.1.88
                if (!creative && (tid & 0xFF) == MarshintineStates114.STONE_HOST && MarshintineShrines.isShrine(lastBrokenMeta)) { chat.addMessage(MarshintineShrines.desecrate()); SoundEngine.playChime(0.5, 0.8f); }   // v0.1.75: the gods are offended
                if (MarshintineWaterlogging.isWaterlogged(tid)) { chunkWorld.setWater(targetBlock[0], targetBlock[1], targetBlock[2], 0); net.sendBlock(targetBlock[0], targetBlock[1], targetBlock[2], WATER); } else { chunkWorld.setBlock(targetBlock[0], targetBlock[1], targetBlock[2], AIR); net.sendBlock(targetBlock[0], targetBlock[1], targetBlock[2], AIR); } // waterlogged blocks leave their water behind
                if (tid == BED || tid == BED_HEAD) { int[] pt = bedPartner(targetBlock[0], targetBlock[1], targetBlock[2], tid == BED_HEAD, lastBrokenMeta); if (pt != null) chunkWorld.setBlock(pt[0], pt[1], pt[2], AIR); /* visual polish: only this bed's other half */ { int[] br = MarshintineBeds.broken(targetBlock[0], targetBlock[1], targetBlock[2], pt == null ? targetBlock[0] : pt[0], pt == null ? targetBlock[2] : pt[2]); ItemDrop bd = new ItemDrop(br[0], targetBlock[0]+0.5, targetBlock[1]+0.4, targetBlock[2]+0.5); bd.tag = br[1]; drops.add(bd); if (br[2] >= 0) { ItemDrop sd = new ItemDrop(MarshintineBanners.BANNER, targetBlock[0]+0.5, targetBlock[1]+0.5, targetBlock[2]+0.5); sd.tag = br[2]; drops.add(sd); } } }   /* v0.1.153 a coloured bed comes back as itself, with its sheet's banner */ else if (tid == LEAVES) spawnLeafDrop(targetBlock[0], targetBlock[1], targetBlock[2]);
                else if (tid == LEAVES && tool == SHEARS) { drops.add(new ItemDrop(LEAVES, targetBlock[0] + 0.5, targetBlock[1] + 0.4, targetBlock[2] + 0.5)); } else { int fortune = (tid == ROSE_CRYSTAL || tid == AMETHYST_ORE) ? ToolAttributeSystem.getFortuneBonus(selectedSlot) : 1; if (isOre(tid & 0xFF) || tid == ROSE_CRYSTAL || tid == AMETHYST_ORE) fortune = Math.max(fortune, MarshintineEnchants.fortuneRoll(heldEnch(MarshintineEnchants.FORTUNE), worldRng)); /* v0.1.92 */ breakingTool = tool; spawnBlockDrops(tid & 0xFF, targetBlock[0], targetBlock[1], targetBlock[2], fortune); } fireBlockEvent("block_broken", tid & 0xFF, targetBlock[0], targetBlock[1], targetBlock[2], tool); BetterStatsTracker.blocksMined++; if (tid == ROSE_CRYSTAL || tid == AMETHYST_ORE) BetterStatsTracker.crystalsHarvested++; if (MarshintineToolWear.wears(menu.invIds[selectedSlot]) ? MarshintineToolWear.useBreak(selectedSlot, menu.invIds[selectedSlot], tid & 0xFF) && false /* kept broken */ : ToolAttributeSystem.damageTool(selectedSlot, tool)) {
                menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0;
                for (int rSlot = 9; rSlot != 36; rSlot++) {
                    if (menu.invIds[rSlot] == tool && menu.invCounts[rSlot] != 0) {
                        menu.invIds[selectedSlot] = tool; menu.invCounts[selectedSlot] = menu.invCounts[rSlot]; menu.invTags[selectedSlot] = menu.invTags[rSlot]; menu.invTags[rSlot] = 0;   // v0.1.91: its wear comes along
                        menu.invIds[rSlot] = 0; menu.invCounts[rSlot] = 0; SoundEngine.playPop(); break;
                    }
                }
            }
                SoundEngine.currentEnv = SoundPhysicsEngine.analyze(chunkWorld, targetBlock[0] + 0.5, targetBlock[1] + 0.5, targetBlock[2] + 0.5, px, py + 1.5, pz); SoundEngine.playBlock(tid, true); MarshintineParticles.WORLD.blockBreak(targetBlock[0], targetBlock[1], targetBlock[2], debrisColor(tid)); if (tid == DOOR_CLOSED || tid == DOOR_OPEN) { if (chunkWorld.getBlock(targetBlock[0], targetBlock[1]+1, targetBlock[2]) == tid) chunkWorld.setBlock(targetBlock[0], targetBlock[1]+1, targetBlock[2], AIR); if (chunkWorld.getBlock(targetBlock[0], targetBlock[1]-1, targetBlock[2]) == tid) chunkWorld.setBlock(targetBlock[0], targetBlock[1]-1, targetBlock[2], AIR); } breakOtherDoorHalf(tid & 0xFF, targetBlock[0], targetBlock[1], targetBlock[2]); machines.onBroken(tid & 0xFF, lastBrokenMeta, targetBlock[0], targetBlock[1], targetBlock[2]); breakProgress = 0.0f;
            }
        } else breakProgress = 0.0f;
    }

    private void spawnLeafDrop(int x, int y, int z) {
        int wl = MarshintineFlatBlocks.takeReplaced(x, y, z, LEAVES);   /* v0.1.178 a fallen leaf of the woods drops its own */
        if (MarshintineWoods.isLeaves(wl)) { for (int[] d : MarshintineWoods.leafDrops(wl, worldRng)) dropItem(x, y, z, d[0], d[1]); return; }
        int r = worldRng.nextInt(100);
        if (r != 0 && r <= 5) drops.add(new ItemDrop(SAPLING, x + 0.5, y + 0.4, z + 0.5));
        else if (r >= 6 && r <= 13) drops.add(new ItemDrop((byte) 12, x + 0.5, y + 0.4, z + 0.5));
        else if (r >= 14 && r <= 16) drops.add(new ItemDrop((byte) 24, x + 0.5, y + 0.4, z + 0.5));
    }
    private boolean hasNearbyLog(int cx, int cy, int cz) {
        for (int dx = -4; dx != 5; dx++) for (int dy = -4; dy != 5; dy++) for (int dz = -4; dz != 5; dz++)
            if (cy + dy >= InfiniteChunkWorld.MIN_Y && cy + dy < InfiniteChunkWorld.MAX_Y && chunkWorld.getBlock(cx + dx, cy + dy, cz + dz) == LOG) return true;
        return false;
    }
    /** v0.1.155: eye offset after stepping up a half step, eased back to 0 so the view glides up instead of jumping. */
    float stepEye = 0f;
    /** v0.1.157: far terrain is drawn from the surface world only (not deep underground, where it would show through caves). */
    boolean spectatorNoClipFarSkip() { return py < InfiniteChunkWorld.SEA_LEVEL - 40; }
    /** v0.1.155: the far plane this frame (the volumetric clouds keep inside it). */
    double cloudFar = 1000.0;
    /** v0.1.155: how far to rise to walk onto a ledge no higher than a slab (0 when it is higher, or when not on the ground). */
    double stepUp(double x, double y, double z) {
        if (!onGround || flying || riding != null || piloting != null || vy > 0.01) return 0;
        for (double s = 0.0625; s <= 0.5625 + 1e-9; s += 0.0625) if (!collidesBox(x, y + s, z)) return s;
        return 0;
    }
    boolean collidesBoxAt(int bx, int by, int bz) { return bx >= Math.floor(px - 0.30) && bx <= Math.floor(px + 0.30) && by >= Math.floor(py) && by <= Math.floor(py + 1.80) && bz >= Math.floor(pz - 0.30) && bz <= Math.floor(pz + 0.30); }
    private boolean hasSupport(double x, double y, double z) { int by = (int) Math.floor(y - 0.15); for (double ox : new double[]{-0.28, 0.28}) for (double oz : new double[]{-0.28, 0.28}) { if (by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) continue; byte b = chunkWorld.getBlock((int) Math.floor(x + ox), by, (int) Math.floor(z + oz)); if (!MarshintineConnectShapes.isShaped(b) && isSolid(b)) return true; } return !collidesBox(x, y, z) && collidesBox(x, y - 0.15, z); }
    /** Player box against blocks: full cells, or the boxes of walls and fences (which stand 1.5 tall, so the cell below counts too). */
    boolean collidesBox(double x, double y, double z) { for (int bx = (int) Math.floor(x - 0.30); bx <= (int) Math.floor(x + 0.30); bx++) for (int by = (int) Math.floor(y) - 1; by <= (int) Math.floor(y + 1.80); by++) for (int bz = (int) Math.floor(z - 0.30); bz <= (int) Math.floor(z + 0.30); bz++) { boolean inBody = by >= (int) Math.floor(y); if (by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) { if (inBody) return true; continue; } byte b = chunkWorld.getBlock(bx, by, bz); if ((b & 0xFF) == MarshintineStaging.CARRIER && chunkWorld.getFlatIfLoaded(bx, by, bz) == MarshintineStaging.STAGING) { if (MarshintineStaging.deckHits(by, y, y + 1.80)) return true; continue; }   /* v0.1.218 only the deck */ if (MarshintineDecor.mayCollide(b)) { int dc = MarshintineDecor.collides(b, chunkWorld.getMeta(bx, by, bz), worldCells, bx, by, bz, x - 0.30, y, z - 0.30, x + 0.30, y + 1.80, z + 0.30); if (dc == 1) return true; if (dc == 0) continue; } if (MarshintineConnectShapes.isShaped(b)) { if (MarshintineConnectShapes.boxHits(b, worldLookup, bx, by, bz, x - 0.30, y, z - 0.30, x + 0.30, y + 1.80, z + 0.30)) return true; } else if (inBody && isSolid(b)) return true; } return false; }
    /** v0.1.13: block and state lookup in world coordinates (roof shapes and decor collision). */
    final MarshintineDecor.Cells worldCells = new MarshintineDecor.Cells() {
        public int id(int x, int y, int z) { return chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return chunkWorld.getMeta(x, y, z); }
    };
    final MarshintineConnectShapes.Lookup worldLookup = (lx, ly, lz) -> (ly < InfiniteChunkWorld.MIN_Y || ly >= InfiniteChunkWorld.MAX_Y) ? 0 : chunkWorld.getBlock(lx, ly, lz);
    /** Water, or a waterlogged sea plant (kelp, sea grass, coral fan): swimmable. */
    static boolean wet(byte b) { return b == WATER || MarshintineMeshBuilder.isWaterlogged(b); }
    private static boolean isSolid(byte b) { return MarshintineBlockProps.hasCollision(b); }
    private void renderFrame(long window, float time) { long st0 = System.nanoTime();
        // During play, world reads never generate terrain on this thread (missing chunks are queued for the workers).
        chunkWorld.strictAsync = (menu.screen != BetaMenuSystem.Screen.TITLE && menu.screen != BetaMenuSystem.Screen.SELECT_REALM && menu.screen != BetaMenuSystem.Screen.CREATE_REALM) && !MarshintineLoadingScreen.active;
        chunksRebuiltThisFrame = 0;
        int[] w = new int[1], h = new int[1]; glfwGetFramebufferSize(window, w, h);
        glViewport(0, 0, Math.max(1, w[0]), Math.max(1, h[0])); MarshintineHiDpi.toUi(window, w, h); if (menu.screen == BetaMenuSystem.Screen.TITLE || menu.screen == BetaMenuSystem.Screen.SELECT_REALM || menu.screen == BetaMenuSystem.Screen.CREATE_REALM || menu.screen == BetaMenuSystem.Screen.SKIN_WARDROBE) { glClearColor(0.11f, 0.09f, 0.14f, 1.0f); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT); menu.panoramaBehind = menu.screen == BetaMenuSystem.Screen.TITLE && GameOptions.menuPanorama; if (menu.panoramaBehind) { if (panorama.real == null) { panorama.real = new MarshintinePanoramaWorld(); panorama.real.build(menu.realms); } panorama.terrainTex = terrainTexId; panorama.render(w[0], h[0]); } menu.renderOverlay(w[0], h[0], currentFps, px, py, pz, yaw, activeRealmSeed, activeRealmName); if (MarshintineLoadingScreen.active) MarshintineLoadingScreen.stepAndRender(chunkWorld, menu, px, py, pz, this::rebuildChunk, w[0], h[0]); if (MarshintineSettingsScreen.open) MarshintineSettingsScreen.render(menu, w[0], h[0]); if (social.open) social.render(menu, w[0], h[0]); return; }
        float stormDim = (weather.current != WeatherSystem.Weather.CLEAR) ? 0.68f : 1.0f; float day = (float) Math.max(0.18, (Math.cos(worldTime * Math.PI * 2.0) * 0.5 + 0.5) * stormDim);
        int held = menu.invIds[selectedSlot];
        final float gR = 0f, gB = 0f; // a held torch no longer tints the whole sky and fog
        // Fog fades from the sky colour to cave darkness (6, 6, 10) as the camera loses sight of the sky
        float ex = Math.min(1f, skyExposure * 2f), caveR = 6f / 255f, caveG = 6f / 255f, caveB = 10f / 255f;
        float fogR = caveR + (0.68f * day - caveR) * ex, fogG = caveG + (0.78f * day - caveG) * ex, fogB = caveB + (0.92f * day - caveB) * ex;
        if (veil.dimension == MarshintineMistyVeil.VEIL) { fogR = 0.80f * Math.max(0.35f, day); fogG = 0.78f * Math.max(0.35f, day); fogB = 0.86f * Math.max(0.35f, day); }   // v0.1.9 the white haar
        else if (veil.dimension == MarshintineOldKeeps.HOLLOW) { float[] hz = MarshintineHollowBiomes.haze(activeRealmSeed, px, py, pz); fogR = hz[0]; fogG = hz[1]; fogB = hz[2]; }   // v0.1.22 the Hollow's dark; v0.1.23 its haze, by biome
        else if (veil.dimension == MarshintineSky.SKY) { float[] sk = MarshintineSky.fog(ex); fogR = sk[0]; fogG = sk[1]; fogB = sk[2]; }
        else if (veil.dimension == MarshintineNexusHub.NEXUS) { fogR = 0.02f; fogG = 0.025f; fogB = 0.06f; }   /* v0.1.138 space */   /* v0.1.130: a softer, deeper blue up here */
        { int bxp = (int) Math.floor(px), bzp = (int) Math.floor(pz); MarshintineAtmosphere.biomeHaar = veil.dimension == MarshintineMistyVeil.OVERWORLD && MarshintineDelta.on(chunkWorld.settings()) ? MarshintineDelta.fog(BiomeProvider.getBiomeAt(activeRealmSeed, bxp, bzp), py) : 0f; }   // v0.1.72
        MarshintineAtmosphere.update(lastFrameDt, activeRealmSeed, worldTicks, py, weather.current == WeatherSystem.Weather.RAIN, veil.dimension == MarshintineMistyVeil.VEIL);   // v0.1.12 sea haar
        if (veil.dimension == MarshintineMistyVeil.OVERWORLD) { float[] dg = MarshintineVolumetricClouds.duskGlow(worldTime, weather.current != WeatherSystem.Weather.CLEAR); float kk = dg[3] * ex * 0.42f; fogR += (dg[0] * day - fogR) * kk; fogG += (dg[1] * day - fogG) * kk; fogB += (dg[2] * day - fogB) * kk; }   /* v0.1.157 the haze warms at dawn and dusk, so the far land meets the glowing sky */
        if (MarshintineAtmosphere.haar > 0f) { float[] hf = MarshintineAtmosphere.fogColour(fogR, fogG, fogB, day); fogR = hf[0]; fogG = hf[1]; fogB = hf[2]; }
        float waterMurk = 1f;   // visual polish: under water the view closes in and darkens with depth
        double eyeY = py + eyeHeight();
        if (veil.dimension == MarshintineMistyVeil.OVERWORLD) {   // v0.1.18: vertical streaming of the deep strata, and the void fog
            MarshintineDeepStrata.stream(chunkWorld, activeRealmSeed, px, py, pz, Math.max(2, Math.min(8, MarshintineRenderTuning.renderDistance)), 12);
            if ((++deepReleaseTick & 255) == 0) MarshintineDeepStrata.release(chunkWorld, py, 10);
            float[] vf = MarshintineAtmosphere.voidFog(eyeY, MarshintineRenderTuning.renderDistance * 15.5f, GameOptions.voidFog);
            if (vf[4] > 0f) { fogR = fogR + (vf[0] - fogR) * vf[4]; fogG = fogG + (vf[1] - fogG) * vf[4]; fogB = fogB + (vf[2] - fogB) * vf[4]; waterMurk = vf[3]; }
        }
        eyeSubmerged = false;
        if (MarshintineLava.isLava(chunkWorld, (int) Math.floor(px), (int) Math.floor(eyeY), (int) Math.floor(pz))) {   // v0.1.60: eyes in lava
            float[] mk = MarshintineLava.fog(); fogR = mk[0]; fogG = mk[1]; fogB = mk[2]; waterMurk = mk[3];
        } else if (eyeSubmerged = wet(chunkWorld.getBlockIfLoaded((int) Math.floor(px), (int) Math.floor(eyeY), (int) Math.floor(pz)))) {   /* v0.1.132 the sound hears it too */
            float[] mk = MarshintineAtmosphere.underwaterFog(eyeY, day, MarshintineRenderTuning.renderDistance * 15.5f);
            fogR = mk[0]; fogG = mk[1]; fogB = mk[2]; waterMurk = mk[3];
        }
        float ucFog = 1f;   /* v0.1.136: under the Undercity's false sky the air is clear and blue, not cave-dark */
        if (veil.dimension == MarshintineMistyVeil.OVERWORLD && !eyeSubmerged) {
            MarshintineUndercity.Station ucs = MarshintineUndercity.inside(activeRealmSeed, px, eyeY, pz);
            if (ucs != null) { float[] uf = MarshintineUndercity.fog(ucs, px, eyeY, pz, day, MarshintineUndercityPower.powered(ucs));   /* v0.1.137 haze in the vault's lower half */ fogR = uf[0]; fogG = uf[1]; fogB = uf[2]; ucFog = uf[3]; }
        }
        MarshintineTerrainRenderer.fogScale = (veil.dimension == MarshintineMistyVeil.VEIL ? 0.45f : veil.dimension == MarshintineOldKeeps.HOLLOW ? 0.6f : veil.dimension == MarshintineNexusHub.NEXUS ? 3.0f : 1f) * MarshintineAtmosphere.fogScale() * waterMurk * ucFog;
        MarshintineTerrainRenderer.fogR = fogR; MarshintineTerrainRenderer.fogG = fogG; MarshintineTerrainRenderer.fogB = fogB;
        MarshintineTerrainRenderer.daylight = veil.dimension == MarshintineNexusHub.NEXUS ? 0.82f : Math.max(0.16f, veil.dimension == MarshintineSky.SKY ? day * MarshintineSky.LIGHT : day);   /* v0.1.138 an unclouded sun in space */   /* v0.1.130 the Sky was too bright */ MarshintineTerrainRenderer.sunPhase = worldTime;
        MarshintineTerrainRenderer.brightness = veil.nightVision() ? 1.0f : GameOptions.brightness;   // v0.1.9 Night Vision
        if (veil.nightVision()) MarshintineTerrainRenderer.daylight = Math.max(MarshintineTerrainRenderer.daylight, 0.75f);
        MarshintineTerrainRenderer.minAmbient = 0.035f + GameOptions.brightness * 0.05f;
        // Held light: a local glow round the player's eyes (never a global boost)
        float heldRadius = held == 13 ? 14f : (held == 82 || held == 175 ? 12f : (held == 7 || held == 8 ? 10f : (held == 238 ? 9f : 0f)));
        {   // v0.1.18: the held light takes its block's colour, and the sun's direction drives the Lighting Quality High shading
            float[] hc = MarshintineBetterLight.emitterRgb(held == 8 ? 13 : held & 0xFF);   /* v0.1.148: exact given colours too */
            MarshintineTerrainRenderer.heldR = hc[0]; MarshintineTerrainRenderer.heldG = hc[1]; MarshintineTerrainRenderer.heldB = hc[2];
            double sa = worldTime * Math.PI * 2.0;
            MarshintineTerrainRenderer.sunX = (float) Math.sin(sa); MarshintineTerrainRenderer.sunY = (float) Math.cos(sa); MarshintineTerrainRenderer.sunZ = 0.3f;
        }
        if (menu.armorIds[MarshintineCombatGear.HELMET] == 281) heldRadius = Math.max(heldRadius, 12f);   // Miner's Lantern Helm (v0.1.6)
        MarshintineTerrainRenderer.heldRadius = Math.max(1f, heldRadius);
        MarshintineTerrainRenderer.heldStrength = heldRadius > 0f ? 0.94f + (float) Math.sin(time * 11.0) * 0.05f : 0f;
        MarshintineTerrainRenderer.heldX = (float) px; MarshintineTerrainRenderer.heldY = (float) (py + eyeHeight()); MarshintineTerrainRenderer.heldZ = (float) pz;
        postFx.begin(MarshintineHiDpi.fbW, MarshintineHiDpi.fbH); glClearColor(fogR, fogG, fogB, 1.0f); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST); glShadeModel(GL_SMOOTH); glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.2f);
        if (MarshintineRenderTuning.fogEnabled) {
            MarshintineFarTerrain.fogBlocks = veil.dimension == MarshintineMistyVeil.OVERWORLD && MarshintineFarTerrain.far(GameOptions.renderDistance) ? GameOptions.renderDistance * 16f * 0.97f : 0f;
            float fogEnd = MarshintineFarTerrain.viewBlocks(GameOptions.renderDistance, veil.dimension == MarshintineMistyVeil.OVERWORLD && MarshintineFarTerrain.far(GameOptions.renderDistance)) * 0.97f * (veil.dimension == MarshintineMistyVeil.VEIL ? 0.45f : veil.dimension == MarshintineOldKeeps.HOLLOW ? 0.6f : 1f) * MarshintineAtmosphere.fogScale() * waterMurk * ucFog;   // v0.1.9 thick haar in the Veil, v0.1.12 sea haar, visual polish murk
            glEnable(GL_FOG); glFogi(GL_FOG_MODE, GL_LINEAR); glFogf(GL_FOG_START, fogEnd * MarshintineFarTerrain.fogStart()); glFogf(GL_FOG_END, fogEnd);
            glFogfv(GL_FOG_COLOR, new float[]{fogR, fogG, fogB, 1.0f});
        } else glDisable(GL_FOG);
        glMatrixMode(GL_PROJECTION); glLoadIdentity();
        boolean optiZoom = (menu.screen == BetaMenuSystem.Screen.IN_GAME && !chat.isOpen() && MarshintineControls.rawDown(window, GameOptions.Key.ZOOM.code)); smoothZoomFov += ((optiZoom ? 23.0f : 0f) - smoothZoomFov) * Math.min(1f, lastFrameDt * 12f); boolean zooming = optiZoom || (menu.screen == BetaMenuSystem.Screen.IN_GAME && menu.invIds[selectedSlot] == SPYGLASS && MarshintineControls.useHeld(window)); double aspect = (double) Math.max(1, w[0]) / Math.max(1, h[0]), top = Math.tan(Math.toRadians(Math.max(9.5, (zooming && !optiZoom ? 11.5 : (MarshintineLuantiPolishEngine.baseFov * 0.5 + sprintFov - smoothZoomFov))))) * 0.08;
        double farPlane = Math.max(320.0, MarshintineRenderTuning.renderDistance * 16 * 1.6 + Math.abs(InfiniteChunkWorld.CLOUD_HEIGHT - py) + 120.0); boolean farLand = veil.dimension == MarshintineMistyVeil.OVERWORLD && MarshintineFarTerrain.far(GameOptions.renderDistance); if (farLand) farPlane = Math.max(farPlane, GameOptions.renderDistance * 16 * 1.45 + 200.0);   /* v0.1.157 far terrain */ if (MarshintineSettingsScreen.renderClouds && MarshintineVolumetricClouds.active()) farPlane = Math.max(farPlane, MarshintineVolumetricClouds.FAR_PLANE);   /* v0.1.155 the cloud sheets reach far */ cloudFar = Math.min(farLand ? 2600.0 : 1400.0, farPlane); glFrustum(-top * aspect, top * aspect, -top, top, farLand ? 0.1 : 0.08, Math.min(farLand ? 2600.0 : 1400.0, farPlane)); MarshintinePostFx.near = farLand ? 0.1f : 0.08f; MarshintinePostFx.far = (float) Math.min(farLand ? 2600.0 : 1400.0, farPlane);   /* v0.1.188 for the depth of field */
        glMatrixMode(GL_MODELVIEW); glLoadIdentity();
        boolean snk = GameOptions.isDown(window, GameOptions.Key.SNEAK);
        boolean sleeping = sleepingTimer != 0f;
        double camEyeY = py + eyeHeight() + stepEye;   /* v0.1.155 eased half steps */
        MarshintineAtmosphere.step(lastFrameDt, (Math.abs(vx) + Math.abs(vz) > 0.05 && onGround) ? 4.3 : 0.0, onGround, false);
        if (!thirdPerson && !sleeping) { float[] bb = MarshintineAtmosphere.bob(); if (bb[1] != 0f) { glTranslatef(bb[0], bb[1], 0f); glRotatef(bb[2], 0, 0, 1); glRotatef(bb[3], 1, 0, 0); } }   // v0.1.12 view bobbing
        if (thirdPerson && !sleeping) { float tp = thirdPersonDistance(camEyeY); glTranslatef(0f, tp > 1.2f ? -0.35f : 0f, -tp); }
        if (GameOptions.damageTilt && hurtFlash > 0f && !thirdPerson) glRotatef(hurtFlash * 11f, 0, 0, 1);   // v0.1.27 hurt tilt
        glRotatef(pitch, 1, 0, 0); glRotatef(yaw, 0, 1, 0);
        glTranslated(-px, -camEyeY, -pz);
        glDisable(GL_TEXTURE_2D); glDisable(GL_FOG); glDepthMask(false);
        float sx = (float) px, sy = (float) py, sz = (float) pz;
        float dome = day * (0.06f + 0.94f * ex); glBegin(GL_TRIANGLE_FAN); glColor3f(0.42f * dome, 0.64f * dome, 0.96f * dome); glVertex3f(sx, sy + 110f, sz); glColor3f(fogR, fogG, fogB);
        float[] glow = veil.dimension == MarshintineMistyVeil.OVERWORLD || veil.dimension == MarshintineSky.SKY ? MarshintineVolumetricClouds.duskGlow(worldTime, weather.current != WeatherSystem.Weather.CLEAR) : null;   /* v0.1.155 dawn and dusk warm the sky on the sun's side */
        for (int i = 0; i != 33; i++) { double a = (i % 32) * (Math.PI * 2.0 / 32.0); if (glow != null) { float k = glow[3] * ex * (float) Math.pow(Math.max(0.0, Math.cos(a) * glow[4]), 3.0); glColor3f(fogR + (glow[0] - fogR) * k, fogG + (glow[1] - fogG) * k, fogB + (glow[2] - fogB) * k); } glVertex3f(sx + (float) Math.cos(a) * 190f, sy - 10f, sz + (float) Math.sin(a) * 190f); }
        glEnd(); if (camEyeY >= InfiniteChunkWorld.BASE_MIN_Y || ex > 0.5f) HorizonSkyRenderer.renderCelestials(px, py, pz, worldTime, day, time); glDepthMask(true);   /* v0.1.175: no sun or stars through the unstreamed rock of the deep strata */ glEnable(GL_FOG); glEnable(GL_TEXTURE_2D);
        if (veil.dimension == MarshintineMistyVeil.OVERWORLD) MarshintineFarTerrain.captureSome(chunkWorld, 3);   /* v0.1.158 the land you have seen, for the far view */
        if (farLand) MarshintineFarTerrain.fillColours(this::atlasColour);
        if (farLand && !spectatorNoClipFarSkip()) { long _pf = MarshintineProfiler.start(); MarshintineFarTerrain.render(activeRealmSeed, px, py, pz, GameOptions.renderDistance, day, MarshintineVolumetricClouds.sunDir(worldTime)); MarshintineProfiler.end("render/terrain/far terrain", _pf); }   /* v0.1.157 the land past the full chunks */
        glBindTexture(GL_TEXTURE_2D, terrainTexId);
        long _pfT = MarshintineProfiler.start(); terrainRenderer.renderTerrain(chunkWorld, px, py, pz, yaw, lastFrameDt, time, activeRealmSeed, held, MarshintineSettingsScreen.renderWater, day, gR, gB); MarshintineProfiler.add("render/terrain/nearby chunks", System.nanoTime() - _pfT);
        long stTerrain = System.nanoTime();
        long stWater = System.nanoTime();
        // Dropped items: lit like terrain (sky x daylight, block light, ambient) and face-shaded; light emitters glow (v0.1.4).
        // Texturing is re-enabled and the right atlas bound for every drop: the contact shadow turns texturing off, which
        // used to leave cube drops (logs, leaves, cobblestone ...) as untextured grey boxes.
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        int heldNow = menu.invIds[selectedSlot];
        for (ItemDrop d : drops) { HorizonShadowRenderer.drawContactShadow(chunkWorld, d.x, d.y, d.z, 0.20f);
            if (d.light < 0f || (d.lightAge += lastFrameDt) > 0.25f) {
                d.lightAge = 0f;
                d.light = MarshintineEntityLight.emissive(d.blockId) ? 1f : MarshintineEntityLight.sample(chunkWorld, d.x, d.y, d.z, px, py, pz, heldNow, time);
            }
            glPushMatrix(); glTranslated(d.x, d.y + Math.sin(time * 3.5 + d.age * 2.0) * 0.08, d.z); glRotatef((time * 90f + d.age * 120f) % 360f, 0, 1, 0);
            if (heldAsCube(d.blockId & 0xFFFF)) {   /* v0.1.205 a dropped block is a little cube (the newer blocks were flat cut-outs) */
                glScalef(0.26f, 0.26f, 0.26f); glTranslatef(-0.5f, -0.5f, -0.5f);
                drawLitCube(d.blockId & 0xFFFF, d.light, d.x, d.z);
            } else if (MarshintineAtlasMap.isFlatItem(d.blockId >= MarshintineAtlasMap.FIRST_EXTRA ? d.blockId : d.blockId & 0xFF)) {
                glScalef(0.42f, 0.42f, 0.42f); int[] duv = MarshintineAtlasMap.itemSlot(d.blockId); ExtrudedItemMesh.drawExtrudedItem(itemsTexId, duv[0], duv[1], d.light);
            } else {
                glScalef(0.26f, 0.26f, 0.26f); glTranslatef(-0.5f, -0.5f, -0.5f);
                drawLitCube(d.blockId & 0xFF, d.light, d.x, d.z);
            }
            glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
        glDisable(GL_TEXTURE_2D);
        { long _pf = MarshintineProfiler.start(); MarshintinePassiveMobs.render(mobs, chunkWorld, px, pz, day); MarshintineLeads.render(this); MarshintineRopes.render(this); MarshintineSwingLanterns.render(this); MarshintineIndustry.render(this); MarshintineProfiler.end("render/entities and effects/animals", _pf); }
        { long _pf = MarshintineProfiler.start(); renderBoats(); MarshintineProfiler.end("render/entities and effects/boats", _pf); }
        { long _pf = MarshintineProfiler.start(); renderAirships(); MarshintineProfiler.end("render/entities and effects/airships", _pf); }   // v0.1.26
        { long _pf = MarshintineProfiler.start(); machines.render(MarshintineRenderTuning.renderDistance * 16 + 8); MarshintineProfiler.end("render/entities and effects/machines and carts", _pf); }   // v0.1.7 carts, charges, cages, sparks
        { long _pf = MarshintineProfiler.start(); social.renderWorld(); MarshintineProfiler.end("render/entities and effects/co-op players", _pf); }                                          // v0.1.8 co-op avatars
        { long _pf = MarshintineProfiler.start(); veil.render(); MarshintineProfiler.end("render/entities and effects/misty veil", _pf); }                                                 // v0.1.9 veils, brews, splashes, boulders
        MarshintineAltarBook.render(this);                             /* v0.1.147 the rune altars' floating books */
        altarBooks.render(time, day);                                  // visual polish: books over enchanting tables
        MarshintineChests.renderLids(chestCells, terrainTexId, px, py, pz, menu.invIds[selectedSlot], (float) worldTime, chunkWorld);   /* v0.1.165 raised chest lids */
        { long _pf = MarshintineProfiler.start(); display.render(this, px, py, pz, day, time); MarshintineProfiler.end("render/entities and effects/frames and racks", _pf); }
        MarshintineBeds.render(this, px, py, pz, Math.max(0.55f, day));   /* v0.1.153 banner bedsheets */                   // v0.1.13 framed items, racked weapons, dressed armor stands
        renderVentBubbles(time);
        renderEggs();
        { long _pf = MarshintineProfiler.start(); renderCampfires(time); MarshintineProfiler.end("render/entities and effects/campfires", _pf); }
        { long _pf = MarshintineProfiler.start(); MarshintineParticles.WORLD.render(yaw, pitch); MarshintineProfiler.end("render/entities and effects/particles", _pf); }   // v0.1.17: every particle, two batched draw calls
        if (!venomArrows.isEmpty()) {   // venom arrows: a dark shaft with a green tip
            glDisable(GL_TEXTURE_2D); glLineWidth(3f); glBegin(GL_LINES);
            for (double[] va : venomArrows) {
                double l = Math.max(0.01, Math.sqrt(va[3] * va[3] + va[4] * va[4] + va[5] * va[5]));
                glColor3f(0.35f, 0.26f, 0.16f); glVertex3d(va[0] - va[3] / l * 0.7, va[1] - va[4] / l * 0.7, va[2] - va[5] / l * 0.7);
                glColor3f(0.40f, 0.85f, 0.30f); glVertex3d(va[0], va[1], va[2]);
            }
            glEnd(); glColor3f(1f, 1f, 1f); glEnable(GL_TEXTURE_2D);
        }
        for (MarshintineCombatGear.Harpoon hp : harpoons) {   // thrown harpoons
            int[] uv = MarshintineAtlasMap.itemSlot(MarshintineCombatGear.SEA_HARPOON);
            glPushMatrix(); glTranslated(hp.x, hp.y, hp.z);
            glRotatef((float) Math.toDegrees(Math.atan2(hp.vx, -hp.vz)), 0, -1, 0); glRotatef(-90f, 1, 0, 0); glRotatef(45f, 0, 0, 1);
            glScalef(0.7f, 0.7f, 0.7f); ExtrudedItemMesh.drawExtrudedItem(itemsTexId, uv[0], uv[1]); glPopMatrix();
        }
        if (signs.blockAt == null) signs.blockAt = (gx, gy, gz) -> chunkWorld.getBlockIfLoaded(gx, gy, gz) & 0xFF;   /* v0.1.123 */
        { long _pf = MarshintineProfiler.start(); signs.renderWorld(menu, px, py + eyeHeight(), pz, null); MarshintineProfiler.end("render/entities and effects/signs", _pf); }
        glBindTexture(GL_TEXTURE_2D, terrainTexId); MarshintineFallingBlocks.render(chunkWorld, px, py, pz, menu.invIds[selectedSlot], time);
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT); HorizonWildlifeSystem.render(chunkWorld, terrainTexId); glPopAttrib(); // loch trout
        if (veil.dimension == MarshintineNexusHub.NEXUS) MarshintineNexusHub.renderSpace(px, py + eyeHeight(), pz, time);   /* v0.1.138 stars and the world below */
        if (MarshintineSettingsScreen.renderClouds && veil.dimension != MarshintineNexusHub.NEXUS && !(MarshintineVolumetricClouds.active() && MarshintineVolumetricClouds.render(px, py + eyeHeight() + stepEye, pz, time, worldTime, worldTicks, activeRealmSeed, weather.current != WeatherSystem.Weather.CLEAR, storms != null && storms.storming, fogR, fogG, fogB, cloudFar, veil.dimension == MarshintineSky.SKY ? MarshintineSky.CLOUD_LIGHT : 1f))) MarshintineCloudRenderer.render(px, py, pz, time, veil.dimension == MarshintineSky.SKY ? day * MarshintineSky.CLOUD_LIGHT : day, activeRealmSeed, MarshintineRenderTuning.renderDistance);   /* v0.1.155 volumetric clouds (the classic tiles when chosen, or when the shader cannot be built) */   /* v0.1.130 softer clouds in the Sky */
        if (MarshintineSettingsScreen.renderClouds && veil.dimension != MarshintineNexusHub.NEXUS && !MarshintineVolumetricClouds.active()) drawCirrus(time, day);   /* v0.1.155 the flat cirrus only with the classic clouds */   // v0.1.19 the high cirrus veil at Y 1100
        drawBolt();
        if (MarshintineRenderTuning.weatherParticles && veil.dimension != MarshintineOldKeeps.HOLLOW && veil.dimension != MarshintineNexusHub.NEXUS) {   // v0.1.24: no rain or snow in the Hollow
 weather.render(px, py, pz, chunkWorld, GameOptions.weatherParticleCount(260)); } if (chunkWorld.getBlockIfLoaded((int)Math.floor(px), (int)Math.floor(py + 1.5), (int)Math.floor(pz)) == WATER) HorizonSkyRenderer.renderUnderwaterCaustics(px, py, pz, day, time); InfernalChampionSystem.render3D(terrainTexId, time, day); MarshintineCompanionRenderer3D.renderCompanions3D(px, pz); if (thirdPerson && !sleeping) { HorizonShadowRenderer.drawContactShadow(chunkWorld, px, py, pz, 0.42f); drawAvatar(snk); }
        if (targetBlock != null && breakProgress != 0.0f) drawBreakCracks(targetBlock[0], targetBlock[1], targetBlock[2], breakProgress);
        if (showChunkBorders) {
            int bx0 = Math.floorDiv((int) Math.floor(px), 16) * 16, bz0 = Math.floorDiv((int) Math.floor(pz), 16) * 16;
            glLineWidth(1.5f); glBegin(GL_LINES);
            for (int step = 0; step <= 16; step += 4) {
                glColor3f(step == 0 || step == 16 ? 0.96f : 0.38f, step == 0 || step == 16 ? 0.45f : 0.85f, step == 0 || step == 16 ? 0.71f : 0.96f);
                float yLo = InfiniteChunkWorld.MIN_Y, yHi = InfiniteChunkWorld.MAX_Y;
                glVertex3f(bx0 + step, yLo, bz0); glVertex3f(bx0 + step, yHi, bz0);
                glVertex3f(bx0 + step, yLo, bz0 + 16); glVertex3f(bx0 + step, yHi, bz0 + 16);
                glVertex3f(bx0, yLo, bz0 + step); glVertex3f(bx0, yHi, bz0 + step);
                glVertex3f(bx0 + 16, yLo, bz0 + step); glVertex3f(bx0 + 16, yHi, bz0 + step);
            }
            // Section boundaries (16-high) within 64 blocks of the player
            int secLo = Math.max(InfiniteChunkWorld.MIN_Y, InfiniteChunkWorld.MIN_Y + ((int) Math.floor(py) - 64 - InfiniteChunkWorld.MIN_Y) / 16 * 16);
            for (int y = secLo; y <= Math.min(InfiniteChunkWorld.MAX_Y, (int) py + 64); y += 16) {
                glColor3f(0.98f, 0.75f, 0.35f);
                glVertex3f(bx0, y, bz0); glVertex3f(bx0 + 16, y, bz0); glVertex3f(bx0 + 16, y, bz0); glVertex3f(bx0 + 16, y, bz0 + 16);
                glVertex3f(bx0 + 16, y, bz0 + 16); glVertex3f(bx0, y, bz0 + 16); glVertex3f(bx0, y, bz0 + 16); glVertex3f(bx0, y, bz0);
            }
            glEnd();
        }
        if (targetBlock != null && !hideHud) {   /* v0.1.234 F1 hides the block outline too, for clean screenshots */
            glLineWidth(2.0f); glColor3f(0.96f, 0.45f, 0.71f);
            float[] sb = MarshintineBlockProps.selectionBox(chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]), chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]));
            if (MarshintineMasonry.isCarved(chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]), chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]))) sb = MarshintineMasonry.bounds(MarshintineMasonry.get(targetBlock[0], targetBlock[1], targetBlock[2]));   /* v0.1.162 the outline hugs a carving */
            float x0 = targetBlock[0] + sb[0] - 0.003f, x1 = targetBlock[0] + sb[3] + 0.003f, y0 = targetBlock[1] + sb[1] - 0.003f, y1 = targetBlock[1] + sb[4] + 0.003f, z0 = targetBlock[2] + sb[2] - 0.003f, z1 = targetBlock[2] + sb[5] + 0.003f;
            glBegin(GL_LINES);
            glVertex3f(x0,y0,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y0,z1); glVertex3f(x1,y0,z1); glVertex3f(x0,y0,z1); glVertex3f(x0,y0,z1); glVertex3f(x0,y0,z0);
            glVertex3f(x0,y1,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y1,z1); glVertex3f(x1,y1,z1); glVertex3f(x0,y1,z1); glVertex3f(x0,y1,z1); glVertex3f(x0,y1,z0);
            glVertex3f(x0,y0,z0); glVertex3f(x0,y1,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y0,z1); glVertex3f(x1,y1,z1); glVertex3f(x0,y0,z1); glVertex3f(x0,y1,z1);
            glEnd();
            MarshintineMasonryPlay.drawPreview(this);   /* v0.1.162 exactly what a chisel, the hammer or the pouch will do */
        }
        MarshintineCozy.renderHalos(px, py + eyeHeight(), pz, (float) Math.max(0, Math.min(1, -Math.cos(worldTime * Math.PI * 2.0) * 1.6 + 0.3)));   /* v0.1.188 soft glows round lights */
        MarshintineRainbow.render(px, py + eyeHeight(), pz, -MarshintineTerrainRenderer.sunX, MarshintineTerrainRenderer.sunY, 0f);   /* v0.1.190 (the sky draws its sun at -sunX) */
        { long _pf = MarshintineProfiler.start(); MarshintineCritters.render(px, py + eyeHeight(), pz); MarshintineProfiler.end("render/entities and effects/critters", _pf); }   /* v0.1.189 */
        postFx.end(); long stEnt = System.nanoTime(); if (menu.screen == BetaMenuSystem.Screen.IN_GAME) { if (!thirdPerson && !sleeping && !hideHud && !spectator && GameOptions.showHand) drawHand(); drawHud(w[0], h[0]); if (sleeping) drawSleepFade(w[0], h[0]); if (!MarshintineShowcase.CLEAN) chat.render(menu, w[0], h[0]); social.renderNameTags(menu, w[0], h[0], py + eyeHeight(), GameOptions.fov); veil.renderHud(menu, w[0], h[0]); MarshintineSubtitles.render(menu, w[0], h[0]); if (!hideHud) MarshintineCompendium.renderToast(menu, w[0], lastFrameDt);   /* v0.1.30: F1 hides toasts too; they wait */ if (org.lwjgl.glfw.GLFW.glfwGetKey(window, org.lwjgl.glfw.GLFW.GLFW_KEY_TAB) == org.lwjgl.glfw.GLFW.GLFW_PRESS && !chat.isOpen()) social.renderTabList(menu, w[0], h[0]); if (MarshintineCompendium.open) MarshintineCompendium.render(menu, w[0], h[0]); MarshintineAccessibility.renderHud(this, menu, w[0], h[0]); MarshintineBaa.renderHud(this, menu, w[0], h[0]); social.render(menu, w[0], h[0]); InfernalChampionSystem.renderBossBar(menu, w[0], px, pz); if (!menu.showF3 && !MarshintineShowcase.CLEAN) RecipeUnlockJournal.renderHud(menu, w[0], h[0]); if (BetterStatsTracker.statsOpen) BetterStatsTracker.render(menu, w[0], h[0], playerName); } if (MarshintineVideoOptions.open) MarshintineVideoOptions.render(menu, w[0], h[0]);
        menu.renderOverlay(w[0], h[0], currentFps, px, py, pz, yaw, activeRealmSeed, activeRealmName); if (MarshintineLoadingScreen.active) MarshintineLoadingScreen.stepAndRender(chunkWorld, menu, px, py, pz, this::rebuildChunk, w[0], h[0]); if (MarshintineSettingsScreen.open) MarshintineSettingsScreen.render(menu, w[0], h[0]); if (menu.screen == BetaMenuSystem.Screen.PAUSED) MarshintineSubtitles.render(menu, w[0], h[0]); if (social.open && menu.screen != BetaMenuSystem.Screen.IN_GAME) social.render(menu, w[0], h[0]); if (menu.screen == BetaMenuSystem.Screen.IN_GAME && (frameCounter % 30 == 0)) { long stEnd = System.nanoTime(); System.out.println("[STAGE-MS] total=" + ((stEnd - st0)/1_000_000L) + "ms (terrain=" + ((stTerrain - st0)/1_000_000L) + "ms water=" + ((stWater - stTerrain)/1_000_000L) + "ms ent=" + ((stEnt - stWater)/1_000_000L) + "ms hud=" + ((stEnd - stEnt)/1_000_000L) + "ms) | fps=" + currentFps); }
        
        MarshintineFieldNotes.stages(st0, stTerrain, stWater, stEnt, System.nanoTime());   /* v0.1.196 the frame wheel's clock */
        MarshintineProfiler.add("render/terrain", stTerrain - st0); MarshintineProfiler.add("render/water and glass", stWater - stTerrain); MarshintineProfiler.add("render/entities and effects", stEnt - stWater); MarshintineProfiler.add("render/hud and menus", System.nanoTime() - stEnt);   /* v0.1.197 */
        if (menu.screen == BetaMenuSystem.Screen.IN_GAME && menu.showF3) {
            int tid = targetBlock != null ? chunkWorld.identityIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]) : 0;   /* v0.1.173 the block's own id: flattened or unstated, not its host */
            MarshintineFieldNotes.render(menu, this, w[0], h[0], currentFps, px, py, pz, yaw, pitch, activeRealmSeed, activeRealmName, chunkWorld.chunks.size(), targetBlock, tid, showChunkBorders); }
        }
    /** Synchronous mesh build used by the loading screen; in-game chunks are meshed off-thread by MarshintineTerrainRenderer. */
    private void rebuildChunk(InfiniteChunkWorld.Chunk c) {
        terrainRenderer.rebuildChunkSync(chunkWorld, c, activeRealmSeed, px, py, pz, menu.invIds[selectedSlot], (float) glfwGetTime());
    }


    private int[] getReacharoundTarget(int heldItem) {
        if (targetBlock != null || heldItem == 0 || heldItem == 12 || (heldItem >= 15 && heldItem <= 20) || heldItem == 24 || heldItem == 27 || heldItem == 28 || heldItem == 35 || heldItem == 41 || heldItem == 43) return null;
        if (pitch < 28f || pitch > 78f) return null;
        int fx = (int) Math.floor(px), fy = (int) Math.floor(py - 0.15), fz = (int) Math.floor(pz);
        if (!isSolid(chunkWorld.getBlockIfLoaded(fx, fy, fz))) return null;
        int dir = Math.floorMod((int) Math.round(yaw / 90.0), 4);
        int tx = fx + (dir == 1 ? 1 : (dir == 3 ? -1 : 0));
        int tz = fz + (dir == 2 ? 1 : (dir == 0 ? -1 : 0));
        int ty = pitch > 55f ? fy - 1 : fy;
        if (ty > InfiniteChunkWorld.MIN_Y && ty < InfiniteChunkWorld.MAX_Y && chunkWorld.getBlock(tx, ty, tz) == AIR && !collidesBoxAt(tx, ty, tz)) return new int[]{tx, ty, tz};
        return null;
    }
    private void drawHand() { float time = (float) glfwGetTime();
        glClear(GL_DEPTH_BUFFER_BIT); glMatrixMode(GL_PROJECTION); glLoadIdentity(); double top = Math.tan(Math.toRadians(35.0)) * 0.05; glFrustum(-top * 1.6, top * 1.6, -top, top, 0.05, 10.0);
        glMatrixMode(GL_MODELVIEW); glLoadIdentity();
        float[] sway = MarshintineAtmosphere.sway(yaw, pitch, lastFrameDt); glTranslatef(sway[0] * -0.004f, sway[1] * 0.004f, 0f); glRotatef(sway[0] * 0.5f, 0, 1, 0); glRotatef(sway[1] * 0.5f, 1, 0, 0);   // v0.1.12 held-item sway
        float swing = breakProgress != 0f ? (float) Math.sin(breakProgress * Math.PI * 6.0) * 28f : (float) Math.sin(swingTimer * Math.PI) * 32f;
        glTranslatef(0.46f + (float) Math.cos(walkBobTime) * 0.03f, -0.44f - (float) Math.abs(Math.sin(walkBobTime)) * 0.03f, -0.85f);
        glRotatef(-28f - swing, 1, 0, 0); glRotatef(35f, 0, 1, 0);
        int held = menu.invIds[selectedSlot];
        if (held == 0 || menu.invCounts[selectedSlot] == 0) {
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, skinTexId); glColor3f(1f, 1f, 1f);
            float aw = menu.slimArms ? 0.14f : 0.18f; drawSkinCube(-aw * 0.5f, -0.35f, -0.09f, aw * 0.5f, 0.25f, 0.09f, 44, 20, 4, 12);
        } else if (held == BED) {
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
            glScalef(0.24f, 0.12f, 0.24f); glTranslatef(-0.5f, 0f, -0.5f);
            glBegin(GL_QUADS);
            drawFace(BED, 0, 0, 0, 0, 1.0f, tileUv(BED, 0));
            drawFace(BED, 0, 0, 0, 2, 0.85f, tileUv(PLANKS, 0));
            drawFace(BED, 0, 0, 0, 5, 0.70f, tileUv(PLANKS, 0));
            glEnd();
        } else if (heldAsCube(held)) {   /* v0.1.204 a flattened block that is a cube (planks, logs, stone...) is held as a cube, not a cut-out */
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId); glColor3f(1f, 1f, 1f); glScalef(0.28f, 0.28f, 0.28f);
            glBegin(GL_QUADS); drawFace(0, 0, 0, 0, 0, 1f, MarshintineFlatBlocks.tile(held, 0)); drawFace(0, 0, 0, 0, 2, 0.85f, MarshintineFlatBlocks.tile(held, 1)); drawFace(0, 0, 0, 0, 5, 0.7f, MarshintineFlatBlocks.tile(held, 1)); glEnd();
        } else if (MarshintineAtlasMap.isFlatItem(held)) {
            int[] uv = MarshintineAtlasMap.itemSlot(held);
            glScalef(0.42f, 0.42f, 0.42f);
            { MarshintineItemRegistry.ItemDef hd = MarshintineItemRegistry.get(held); if (hd != null && hd.isTool()) glScalef(1f, 1f, 2.2f); }   /* v0.1.204 tools are chunkier in the hand */
            ExtrudedItemMesh.drawExtrudedItem(itemsTexId, uv[0], uv[1]); if (menu.invTags[selectedSlot] != 0) MarshintineTrims.heldOverlay(held, menu.invTags[selectedSlot], 1f);   /* v0.1.154 the trim on the tool in your hand */ if (BetaMenuSystem.hasItemGlint(held, selectedSlot) || MarshintineEnchants.any(menu.invTags[selectedSlot])) { glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); float[] gc = BetaMenuSystem.shimmerAt(0.5f, 0.5f, time); glBlendFunc(GL_SRC_ALPHA, GL_ONE); glColor4f(gc[0], gc[1], gc[2], 0.16f + 0.12f * (float)Math.sin(time * 2.6)); drawBox(-0.22f, -0.22f, -0.06f, 0.22f, 0.22f, 0.06f); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glEnable(GL_TEXTURE_2D); }
        } else {
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId); glColor3f(1f, 1f, 1f); glScalef(0.28f, 0.28f, 0.28f);
            glBegin(GL_QUADS); drawFace(held, 0, 0, 0, 0, 1f, tileUv(held, 0)); drawFace(held, 0, 0, 0, 2, 0.85f, tileUv(held, 1)); drawFace(held, 0, 0, 0, 5, 0.7f, tileUv(held, 1)); glEnd();
        }
    }
    /** v0.1.204: what Peaceful sends away: every monster but the bosses, the harmless ones and any held on a lead. */
    static boolean peacefulRemoves(MobEntity m) {
        if (m.leash != 0 || MarshintineBosses.isBoss(m.kind)) return false;
        if (MarshintineHostiles.isHostile(m.kind)) return !MarshintineHostiles.isHarmless(m.kind);
        return MarshintineLeads.undead(m.kind) && !m.bond;
    }
    /** v0.1.204: a flattened block drawn as a full cube in the hand (not a model, a pane, a slab, a door or the like). */
    /** v0.1.205 a flattened block's face tile (0 top, 1 side, 2 bottom), the side standing in for a missing one. */
    static int[] flatFace(int id, int k) { int[] t = MarshintineFlatBlocks.tile(id, k); return t != null ? t : MarshintineFlatBlocks.tile(id, 1); }
    static boolean heldAsCube(int id) {
        if (!MarshintineFlatBlocks.isFlat(id) || MarshintineFlatBlocks.shape(id) != MarshintineFlatBlocks.SHAPE_CUBE) return false;
        if (MarshintineLarder.isModel(id) || MarshintinePottery.isModel(id) || MarshintineBottles.isModel(id) || id == MarshintineDrying.RACK) return false;
        return MarshintineFlatBlocks.tile(id, 0) != null && MarshintineFlatBlocks.tile(id, 1) != null;
    }
    private void drawAvatar(boolean snk) {
        boolean seat = seated();   // visual polish: sitting in a currach or minecart, knees bent
        glPushMatrix(); glTranslated(px, py - (snk ? 0.15 : 0.0) - (seat ? SEAT_DROP : 0.0), pz); glRotatef(180f - (sleepingTimer != 0f ? bedSleepYaw : yaw), 0, 1, 0); if (sleepingTimer != 0f) { glTranslatef(0f, 0.22f, -0.65f); glRotatef(90f, 1, 0, 0); }
        if (MarshintineShowcase.frontAvatar) glRotatef(180f, 0, 1, 0);   /* v0.1.153 showcase: face the camera */
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, skinTexId); glColor3f(1f, 1f, 1f);
        float swing = seat ? 0f : (float) Math.sin(walkBobTime) * 28f, aw = menu.slimArms ? 0.1875f : 0.25f;
        glPushMatrix(); glTranslatef(0f, 1.50f, 0f); glRotatef(pitch * 0.6f, 1, 0, 0);
        drawMcPart(-0.25f, 0f, -0.25f, 0.25f, 0.50f, 0.25f, 0, 0, 8, 8, 8);
        drawMcPart(-0.275f, -0.025f, -0.275f, 0.275f, 0.525f, 0.275f, 32, 0, 8, 8, 8); wear(0, aw);
        glPopMatrix();
        drawMcPart(-0.25f, 0.75f, -0.125f, 0.25f, 1.50f, 0.125f, 16, 16, 8, 12, 4);
        drawMcPart(-0.265f, 0.735f, -0.14f, 0.265f, 1.515f, 0.14f, 16, 32, 8, 12, 4); wear(1, aw);
        glPushMatrix(); glTranslatef(-0.25f - aw * 0.5f, 1.45f, 0f); glRotatef(swing, 1, 0, 0);
        drawMcPart(-aw * 0.5f, -0.70f, -0.125f, aw * 0.5f, 0.05f, 0.125f, 40, 16, menu.slimArms ? 3 : 4, 12, 4);
        drawMcPart(-aw * 0.54f, -0.715f, -0.14f, aw * 0.54f, 0.065f, 0.14f, 40, 32, menu.slimArms ? 3 : 4, 12, 4); wear(2, aw);
        int h3 = menu.invIds[selectedSlot]; if (h3 != 0 && menu.invCounts[selectedSlot] != 0) { glTranslatef(0f, -0.68f, 0.18f); glScalef(0.22f, 0.22f, 0.22f); glBindTexture(GL_TEXTURE_2D, terrainTexId); glBegin(GL_QUADS); for (int f = 0; f != 6; f++) drawFace(h3, 0, 0, 0, f, 0.9f, tileUv(h3, f == 0 ? 0 : 1)); glEnd(); glBindTexture(GL_TEXTURE_2D, skinTexId); }
        glPopMatrix();
        glPushMatrix(); glTranslatef(0.25f + aw * 0.5f, 1.45f, 0f); glRotatef(-swing, 1, 0, 0);
        drawMcPart(-aw * 0.5f, -0.70f, -0.125f, aw * 0.5f, 0.05f, 0.125f, 32, 48, menu.slimArms ? 3 : 4, 12, 4);
        drawMcPart(-aw * 0.54f, -0.715f, -0.14f, aw * 0.54f, 0.065f, 0.14f, 48, 48, menu.slimArms ? 3 : 4, 12, 4); wear(2, aw);
        glPopMatrix();
        glPushMatrix(); glTranslatef(-0.125f, 0.75f, 0f); glRotatef(seat ? -88f : -swing, 1, 0, 0); drawMcPart(-0.125f, -0.75f, -0.125f, 0.125f, 0f, 0.125f, 0, 16, 4, 12, 4); drawMcPart(-0.14f, -0.765f, -0.14f, 0.14f, 0.015f, 0.14f, 0, 32, 4, 12, 4); wear(3, aw); glPopMatrix();
        glPushMatrix(); glTranslatef(0.125f, 0.75f, 0f); glRotatef(seat ? -84f : swing, 1, 0, 0); drawMcPart(-0.125f, -0.75f, -0.125f, 0.125f, 0f, 0.125f, 16, 48, 4, 12, 4); drawMcPart(-0.14f, -0.765f, -0.14f, 0.14f, 0.015f, 0.14f, 0, 48, 4, 12, 4); wear(3, aw); glPopMatrix();
        glPopMatrix();
    }
    /**
     * v0.1.93: the player in the inventory, in 3D, turning to look at the mouse. Drawn into the flat GUI with depth on
     * and z squashed so it fits the GUI's depth range; the skin, outer layers, armour colours and held item as in
     * third person.
     */
    void drawInventoryAvatar(int cx, int footY, float s, double lookX, double lookY) {
        float dx = (float) (lookX - cx), dy = (float) (lookY - (footY - s * 1.62f));
        float bodyYaw = (float) Math.toDegrees(Math.atan(dx / 60f)) * 0.45f, headYaw = (float) Math.toDegrees(Math.atan(dx / 60f)) * 0.9f;
        float headPitch = (float) Math.toDegrees(Math.atan(dy / 60f)) * 0.5f;
        boolean cull = glIsEnabled(GL_CULL_FACE);
        glDisable(GL_CULL_FACE); glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);   // the skin's see-through layer pixels stay see-through
        glPushMatrix();
        glTranslatef(cx, footY, 0f); glScalef(s, -s, -s * 0.0015f);   // the GUI's depth runs the other way
        glRotatef(180f - bodyYaw, 0, 1, 0);   // face the viewer
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, skinTexId); glColor3f(1f, 1f, 1f);
        float aw = menu.slimArms ? 0.1875f : 0.25f, idle = (float) Math.sin(glfwGetTime() * 1.6) * 3f;
        glPushMatrix(); glTranslatef(0f, 1.50f, 0f); glRotatef(bodyYaw - headYaw, 0, 1, 0); glRotatef(headPitch, 1, 0, 0);
        drawMcPart(-0.25f, 0f, -0.25f, 0.25f, 0.50f, 0.25f, 0, 0, 8, 8, 8);
        drawMcPart(-0.275f, -0.025f, -0.275f, 0.275f, 0.525f, 0.275f, 32, 0, 8, 8, 8); wear(0, aw);
        glPopMatrix();
        drawMcPart(-0.25f, 0.75f, -0.125f, 0.25f, 1.50f, 0.125f, 16, 16, 8, 12, 4);
        drawMcPart(-0.265f, 0.735f, -0.14f, 0.265f, 1.515f, 0.14f, 16, 32, 8, 12, 4); wear(1, aw);
        glPushMatrix(); glTranslatef(-0.25f - aw * 0.5f, 1.45f, 0f); glRotatef(idle, 1, 0, 0); glRotatef(-4f, 0, 0, 1);
        drawMcPart(-aw * 0.5f, -0.70f, -0.125f, aw * 0.5f, 0.05f, 0.125f, 40, 16, menu.slimArms ? 3 : 4, 12, 4);
        drawMcPart(-aw * 0.54f, -0.715f, -0.14f, aw * 0.54f, 0.065f, 0.14f, 40, 32, menu.slimArms ? 3 : 4, 12, 4); wear(2, aw);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0.25f + aw * 0.5f, 1.45f, 0f); glRotatef(-idle, 1, 0, 0); glRotatef(4f, 0, 0, 1);
        drawMcPart(-aw * 0.5f, -0.70f, -0.125f, aw * 0.5f, 0.05f, 0.125f, 32, 48, menu.slimArms ? 3 : 4, 12, 4);
        drawMcPart(-aw * 0.54f, -0.715f, -0.14f, aw * 0.54f, 0.065f, 0.14f, 48, 48, menu.slimArms ? 3 : 4, 12, 4); wear(2, aw);
        glPopMatrix();
        glPushMatrix(); glTranslatef(-0.125f, 0.75f, 0f); drawMcPart(-0.125f, -0.75f, -0.125f, 0.125f, 0f, 0.125f, 0, 16, 4, 12, 4); drawMcPart(-0.14f, -0.765f, -0.14f, 0.14f, 0.015f, 0.14f, 0, 32, 4, 12, 4); wear(3, aw); glPopMatrix();
        glPushMatrix(); glTranslatef(0.125f, 0.75f, 0f); drawMcPart(-0.125f, -0.75f, -0.125f, 0.125f, 0f, 0.125f, 16, 48, 4, 12, 4); drawMcPart(-0.14f, -0.765f, -0.14f, 0.14f, 0.015f, 0.14f, 0, 48, 4, 12, 4); wear(3, aw); glPopMatrix();
        glPopMatrix();   // the same skin, layers and arm width as in third person (armour shows in its slots)
        glDisable(GL_ALPHA_TEST);
        glDisable(GL_DEPTH_TEST); if (cull) glEnable(GL_CULL_FACE);
        glDisable(GL_TEXTURE_2D); glColor3f(1f, 1f, 1f);
    }

    /** v0.1.93: worn armour on the inventory model, as tinted shells over the body (the armour's own colour). */
    /** v0.1.153: armour on one part of the player's figure, in Minecraft's shapes (0 head, 1 body, 2 an arm, 3 a leg); the skin is bound again after. */
    private void wear(int part, float aw) {
        int[] ids = menu.armorIds, tg = menu.armorTags;
        if (ids[0] == 0 && ids[1] == 0 && ids[2] == 0 && ids[3] == 0) return;
        boolean alpha = glIsEnabled(GL_ALPHA_TEST), blend = glIsEnabled(GL_BLEND);
        switch (part) {
            case 0 -> MarshintineArmourModel.head(ids, tg, 1f);
            case 1 -> MarshintineArmourModel.body(ids, tg, 1f);
            case 2 -> MarshintineArmourModel.arm(ids, tg, 1f, aw);
            default -> MarshintineArmourModel.leg(ids, tg, 1f);
        }
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, skinTexId); glColor3f(1f, 1f, 1f);
        if (alpha) { glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f); }
        if (blend) glEnable(GL_BLEND);
    }
    private void drawArmourShells() {
        glDisable(GL_TEXTURE_2D);
        for (int a = 0; a < 4; a++) {
            int id = menu.armorIds[a];
            if (id == 0) continue;
            if (MarshintineCurses.isLeather(id)) {   /* v0.1.152 textured leather, dyed or plain, as in Minecraft */
                int t = menu.armorTags[a];
                switch (a) {
                    case 0 -> MarshintineLeatherArt.helmet(t, 1f, -0.29f, 1.72f, -0.29f, 0.29f, 2.04f, 0.29f);
                    case 1 -> MarshintineLeatherArt.chest(t, 1f, -0.29f, 0.98f, -0.16f, 0.29f, 1.53f, 0.16f);
                    case 2 -> MarshintineLeatherArt.chest(t, 0.95f, -0.27f, 0.42f, -0.15f, 0.27f, 0.96f, 0.15f);
                    default -> { MarshintineLeatherArt.boot(t, 1f, -0.27f, -0.02f, -0.16f, -0.01f, 0.20f, 0.16f); MarshintineLeatherArt.boot(t, 1f, 0.01f, -0.02f, -0.16f, 0.27f, 0.20f, 0.16f); }
                }
                glDisable(GL_TEXTURE_2D);
                continue;
            }
            int rgb = MarshintineCombatGear.colourOf(id);
            float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
            glColor3f(r, g, b);
            switch (a) {
                case 0 -> drawBox(-0.29f, 1.72f, -0.29f, 0.29f, 2.04f, 0.29f);                      // helmet
                case 1 -> drawBox(-0.29f, 0.98f, -0.16f, 0.29f, 1.53f, 0.16f);                       // chest
                case 2 -> drawBox(-0.27f, 0.42f, -0.15f, 0.27f, 0.96f, 0.15f);                       // leggings
                default -> { drawBox(-0.27f, -0.02f, -0.16f, -0.01f, 0.20f, 0.16f); drawBox(0.01f, -0.02f, -0.16f, 0.27f, 0.20f, 0.16f); }   // boots
            }
            if (MarshintineEnchants.any(menu.armorTags[a])) {   // enchanted armour glows pink too
                glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE);
                float[] c = BetaMenuSystem.shimmerAt(0.3f, a * 0.25f, (float) glfwGetTime());
                glColor4f(c[0], c[1], c[2], 0.35f);
                switch (a) {
                    case 0 -> drawBox(-0.295f, 1.715f, -0.295f, 0.295f, 2.045f, 0.295f);
                    case 1 -> drawBox(-0.295f, 0.975f, -0.165f, 0.295f, 1.535f, 0.165f);
                    case 2 -> drawBox(-0.275f, 0.415f, -0.155f, 0.275f, 0.965f, 0.155f);
                    default -> drawBox(-0.275f, -0.025f, -0.165f, 0.275f, 0.205f, 0.165f);
                }
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            }
        }
        glColor3f(1f, 1f, 1f);
    }

    private static void drawMcPart(float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int w, int h, int d) {
        glBegin(GL_QUADS);
        // Top (+Y)
        float u0 = (u + d) / 64f, v0 = v / 64f, u1 = (u + d + w) / 64f, v1 = (v + d) / 64f;
        glTexCoord2f(u0, v0); glVertex3f(x0,y1,z0); glTexCoord2f(u0, v1); glVertex3f(x0,y1,z1); glTexCoord2f(u1, v1); glVertex3f(x1,y1,z1); glTexCoord2f(u1, v0); glVertex3f(x1,y1,z0);
        // Bottom (-Y)
        u0 = (u + d + w) / 64f; v0 = v / 64f; u1 = (u + d + w * 2) / 64f; v1 = (v + d) / 64f;
        glTexCoord2f(u0, v0); glVertex3f(x0,y0,z1); glTexCoord2f(u0, v1); glVertex3f(x0,y0,z0); glTexCoord2f(u1, v1); glVertex3f(x1,y0,z0); glTexCoord2f(u1, v0); glVertex3f(x1,y0,z1);
        // Front (+Z)
        u0 = (u + d) / 64f; v0 = (v + d) / 64f; u1 = (u + d + w) / 64f; v1 = (v + d + h) / 64f;
        glTexCoord2f(u0, v1); glVertex3f(x0,y0,z1); glTexCoord2f(u1, v1); glVertex3f(x1,y0,z1); glTexCoord2f(u1, v0); glVertex3f(x1,y1,z1); glTexCoord2f(u0, v0); glVertex3f(x0,y1,z1);
        // Back (-Z)
        u0 = (u + d * 2 + w) / 64f; v0 = (v + d) / 64f; u1 = (u + d * 2 + w * 2) / 64f; v1 = (v + d + h) / 64f;
        glTexCoord2f(u0, v1); glVertex3f(x1,y0,z0); glTexCoord2f(u1, v1); glVertex3f(x0,y0,z0); glTexCoord2f(u1, v0); glVertex3f(x0,y1,z0); glTexCoord2f(u0, v0); glVertex3f(x1,y1,z0);
        // Left (+X)
        u0 = (u + d + w) / 64f; v0 = (v + d) / 64f; u1 = (u + d * 2 + w) / 64f; v1 = (v + d + h) / 64f;
        glTexCoord2f(u0, v1); glVertex3f(x1,y0,z1); glTexCoord2f(u1, v1); glVertex3f(x1,y0,z0); glTexCoord2f(u1, v0); glVertex3f(x1,y1,z0); glTexCoord2f(u0, v0); glVertex3f(x1,y1,z1);
        // Right (-X)
        u0 = u / 64f; v0 = (v + d) / 64f; u1 = (u + d) / 64f; v1 = (v + d + h) / 64f;
        glTexCoord2f(u0, v1); glVertex3f(x0,y0,z0); glTexCoord2f(u1, v1); glVertex3f(x0,y0,z1); glTexCoord2f(u1, v0); glVertex3f(x0,y1,z1); glTexCoord2f(u0, v0); glVertex3f(x0,y1,z0);
        glEnd();
    }
    void drawBreakCracks(int bx, int by, int bz, float progress) {
        int stage = Math.min(9, Math.max(0, (int) (progress * 10.0f)));
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        glEnable(GL_BLEND); glBlendFunc(GL_DST_COLOR, GL_SRC_COLOR); glDepthMask(false);
        float u0 = stage / 16f, v0 = MarshintineAtlasMap.tv(15), u1 = u0 + 1 / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V, e = 0.002f;
        glColor4f(1f, 1f, 1f, 0.85f);
        glBegin(GL_QUADS);
        glTexCoord2f(u0, v0); glVertex3f(bx - e, by + 1 + e, bz - e); glTexCoord2f(u0, v1); glVertex3f(bx - e, by + 1 + e, bz + 1 + e); glTexCoord2f(u1, v1); glVertex3f(bx + 1 + e, by + 1 + e, bz + 1 + e); glTexCoord2f(u1, v0); glVertex3f(bx + 1 + e, by + 1 + e, bz - e);
        glTexCoord2f(u0, v1); glVertex3f(bx - e, by - e, bz + 1 + e); glTexCoord2f(u1, v1); glVertex3f(bx + 1 + e, by - e, bz + 1 + e); glTexCoord2f(u1, v0); glVertex3f(bx + 1 + e, by + 1 + e, bz + 1 + e); glTexCoord2f(u0, v0); glVertex3f(bx - e, by + 1 + e, bz + 1 + e);
        glTexCoord2f(u0, v1); glVertex3f(bx + 1 + e, by - e, bz - e); glTexCoord2f(u1, v1); glVertex3f(bx - e, by - e, bz - e); glTexCoord2f(u1, v0); glVertex3f(bx - e, by + 1 + e, bz - e); glTexCoord2f(u0, v0); glVertex3f(bx + 1 + e, by + 1 + e, bz - e);
        glTexCoord2f(u0, v1); glVertex3f(bx + 1 + e, by - e, bz + 1 + e); glTexCoord2f(u1, v1); glVertex3f(bx + 1 + e, by - e, bz - e); glTexCoord2f(u1, v0); glVertex3f(bx + 1 + e, by + 1 + e, bz - e); glTexCoord2f(u0, v0); glVertex3f(bx + 1 + e, by + 1 + e, bz + 1 + e);
        glTexCoord2f(u0, v1); glVertex3f(bx - e, by - e, bz - e); glTexCoord2f(u1, v1); glVertex3f(bx - e, by - e, bz + 1 + e); glTexCoord2f(u1, v0); glVertex3f(bx - e, by + 1 + e, bz + 1 + e); glTexCoord2f(u0, v0); glVertex3f(bx - e, by + 1 + e, bz - e);
        glEnd(); glDepthMask(true); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }
    /** Eye height above the feet: smoothed sneak offset + eased view bob, or pillow height while asleep. */
    /** How far a seated player sits below standing height (visual polish). */
    static final double SEAT_DROP = 0.48;
    boolean seated() { return riding != null || piloting != null || machines.ridingCart != null || chairSeat != null; }
    /** v0.1.191 the chair or stool you're sitting on ({x, y, z}), or null. */
    int[] chairSeat;

    double eyeHeight() {
        if (sleepingTimer != 0f) return 0.62;
        if (seated()) return 1.62 - SEAT_DROP + MarshintineMovementFeel.getCameraYOffset();
        if (mount != null) return 1.62 + MarshintineLeads.SADDLE_LIFT + MarshintineMovementFeel.getCameraYOffset();   /* v0.1.201 in the saddle */
        return 1.62 + MarshintineMovementFeel.getCameraYOffset();
    }

    /** Third-person boom length, shortened so the camera never passes through solid blocks. */
    private float thirdPersonDistance(double eyeY) {
        double yR = Math.toRadians(yaw), pR = Math.toRadians(pitch);
        double fx = Math.sin(yR) * Math.cos(pR), fy = -Math.sin(pR), fz = -Math.cos(yR) * Math.cos(pR);
        final double max = 3.8;
        for (double t = 0.2; t <= max; t += 0.1) {
            int bx = (int) Math.floor(px - fx * t), by = (int) Math.floor(eyeY - fy * t), bz = (int) Math.floor(pz - fz * t);
            if (by < InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y) continue;
            if (isSolid(chunkWorld.getBlockIfLoaded(bx, by, bz))) return (float) Math.max(0.3, t - 0.3);
        }
        return (float) max;
    }

    /** Eyes-closing fade drawn over the HUD while the player sleeps in a bed. */
    private void drawSleepFade(int w, int h) {
        float total = 2.2f, t = Math.max(0f, Math.min(1f, 1f - sleepingTimer / total));
        float alpha = t < 0.25f ? t / 0.25f * 0.92f : (t > 0.8f ? (1f - t) / 0.2f * 0.92f : 0.92f);
        glDisable(GL_DEPTH_TEST); glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glMatrixMode(GL_PROJECTION); glLoadIdentity(); glOrtho(0, w, h, 0, -1, 1); glMatrixMode(GL_MODELVIEW); glLoadIdentity();
        glColor4f(0.04f, 0.03f, 0.07f, alpha);
        glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();
        glColor4f(1f, 1f, 1f, 1f); glEnable(GL_TEXTURE_2D);
    }

    /** v0.1.70: a small SPECTATOR tag at the bottom, and the fly speed for a moment after it changes. */
    /** v0.1.132: when a new piece begins, its title fades in at the top right for a few seconds. */
    private void drawNowPlaying(int w, int h) {
        float a = MarshintineMusicDirector.toastAlpha();
        if (a <= 0.01f || !GameOptions.musicToasts) return;
        String s = "~ " + MarshintineMusicDirector.toastTitle().toUpperCase() + " ~";
        float tw = s.length() * 8f * 1.0f;
        menu.drawText((int) (w - tw - 18), MarshintineCompendium.toastShowing() ? 74 : 14, s, 1.0f, 0.92f * a + 0.08f * (1 - a), 0.90f * a, 0.80f * a);
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** v0.1.75: the god's blessing (or the gods' anger) and the time left, at the top left. */
    private void drawFavourHud() {
        String s = MarshintineShrines.hudLine();
        if (s == null) return;
        int c = MarshintineShrines.hudColour();
        float tw = s.length() * 8f * 1.1f;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.08f, 0.06f, 0.10f, 0.5f); glBegin(GL_QUADS); glVertex2f(8, 8); glVertex2f(22 + tw, 8); glVertex2f(22 + tw, 30); glVertex2f(8, 30); glEnd();
        menu.drawText(15, 13, s, 1.1f, ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
        glColor4f(1f, 1f, 1f, 1f);
    }

    private void drawSpectatorHud(int w, int h) {
        if (rememberTimer > 0f && rememberLines != null) {   /* v0.1.169 the end of a Single Life */
            float a = Math.min(1f, rememberTimer / 1.5f) * Math.min(1f, (9f - rememberTimer) * 1.5f);
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glColor4f(0.05f, 0.03f, 0.06f, 0.78f * a); glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();
            for (int i = 0; i < rememberLines.length; i++) {
                float sc = i == 0 ? 3.0f : 1.7f; String t = rememberLines[i];
                menu.drawCentered(w / 2, (int) (h * 0.34f) + (i == 0 ? 0 : 40 + i * 30), t, sc, i == 0 ? 0.99f : 0.82f, i == 0 ? 0.80f : 0.75f, i == 0 ? 0.88f : 0.86f);
            }
        }
        String tag = explorer ? "EXPLORER" : "SPECTATOR";
        float tw = tag.length() * 8f * 1.3f;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.08f, 0.06f, 0.10f, 0.55f); glBegin(GL_QUADS); glVertex2f(w / 2f - tw / 2 - 10, h - 40); glVertex2f(w / 2f + tw / 2 + 10, h - 40); glVertex2f(w / 2f + tw / 2 + 10, h - 16); glVertex2f(w / 2f - tw / 2 - 10, h - 40 + 24); glEnd();
        menu.drawText((int) (w / 2f - tw / 2), h - 35, tag, 1.3f, 0.80f, 0.86f, 0.98f);
        if (spectatorToast > 0f) {
            String s = MarshintineSpectator.speedLabel(spectatorSpeed);
            float a = Math.min(1f, spectatorToast * 2f), sw = s.length() * 8f * 1.2f;
            menu.drawText((int) (w / 2f - sw / 2), h - 62, s, 1.2f, 0.96f * a + 0.04f, 0.90f * a + 0.1f, 0.62f * a + 0.38f);
        }
        glColor4f(1f, 1f, 1f, 1f);
    }

    private void drawHud(int w, int h) {
        glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glMatrixMode(GL_PROJECTION); glLoadIdentity(); glOrtho(0, w, h, 0, -1, 1); glMatrixMode(GL_MODELVIEW); glLoadIdentity();
        drawBuriedOverlay(w, h);
        drawHeldMap(w, h);
        MarshintineWayfinderCompass.render(this, menu, w, h, lastFrameDt);   /* v0.1.205 the compass dial */
        if (GameOptions.showCoordinates && !menu.showF3) {   // v0.1.17 option
            String[] dirs = {"NORTH", "EAST", "SOUTH", "WEST"};   // yaw 0 looks along -Z (see lookDir)
            String facing = dirs[Math.floorMod(Math.round(yaw / 90f), 4)];
            menu.drawText(8, h - 92, String.format(java.util.Locale.ROOT, "XYZ %d / %d / %d  FACING %s", (int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz), facing), 1.1f, 0.95f, 0.95f, 0.95f);
        }
        if (chilled) {   // frost creeping in at the screen edges while the cold bites (v0.1.5)
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            int e = Math.max(24, w / 18);
            glBegin(GL_QUADS);
            glColor4f(0.82f, 0.92f, 1f, 0.32f); glVertex2f(0, 0); glVertex2f(w, 0); glColor4f(0.82f, 0.92f, 1f, 0f); glVertex2f(w, e); glVertex2f(0, e);
            glColor4f(0.82f, 0.92f, 1f, 0f); glVertex2f(0, h - e); glVertex2f(w, h - e); glColor4f(0.82f, 0.92f, 1f, 0.32f); glVertex2f(w, h); glVertex2f(0, h);
            glColor4f(0.82f, 0.92f, 1f, 0.32f); glVertex2f(0, 0); glColor4f(0.82f, 0.92f, 1f, 0f); glVertex2f(e, 0); glVertex2f(e, h); glColor4f(0.82f, 0.92f, 1f, 0.32f); glVertex2f(0, h);
            glColor4f(0.82f, 0.92f, 1f, 0f); glVertex2f(w - e, 0); glColor4f(0.82f, 0.92f, 1f, 0.32f); glVertex2f(w, 0); glVertex2f(w, h); glColor4f(0.82f, 0.92f, 1f, 0f); glVertex2f(w - e, h);
            glEnd(); glColor4f(1f, 1f, 1f, 1f);
        }
        if (hurtFlash > 0f) { glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glColor4f(0.75f, 0.08f, 0.12f, hurtFlash * 0.6f); glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd(); }
        glDisable(GL_TEXTURE_2D); glColor3f(0.99f, 0.97f, 0.98f); int cx = w / 2, cy = h / 2;
        if (!hideHud) {   // F1 hides the HUD (the key was read but nothing checked it)
        byte aimId = targetBlock != null ? chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]) : (byte) 0; boolean aimMob = false; for (MobEntity m : mobs) if (!m.isWisp && Math.hypot(m.x - px, m.z - pz) <= 3.5 && Math.abs(m.y - py) <= 2.2) aimMob = true; DynamicCrosshairRenderer.render(w, h, aimId, menu.invIds[selectedSlot], breakProgress, aimMob);
        int[] reach = getReacharoundTarget(menu.invIds[selectedSlot]);
        if (reach != null) {
            glDisable(GL_TEXTURE_2D); glColor3f(0.96f, 0.45f, 0.71f); glLineWidth(2.0f);
            int rcx = w / 2, rcy = h / 2 + 16;
            glBegin(GL_LINES); glVertex2f(rcx - 6, rcy - 3); glVertex2f(rcx, rcy + 4); glVertex2f(rcx, rcy + 4); glVertex2f(rcx + 6, rcy - 3); glEnd();
        }
        }
        if (lightningFlash > 0.01f) {   // v0.1.19 the sky lights up when lightning strikes
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glColor4f(0.86f, 0.9f, 1f, 0.42f * lightningFlash);
            glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();
            glEnable(GL_TEXTURE_2D);
            lightningFlash = Math.max(0f, lightningFlash - 0.08f);
        }
        if (wet(chunkWorld.getBlockIfLoaded((int) Math.floor(px), (int) Math.floor(py + 1.5), (int) Math.floor(pz)))) {   // v0.1.17 follow-up: one soft depth-aware wash plus a vignette
            float[] uw = MarshintineAtmosphere.underwaterWash(py + 1.5, gear.underwaterTint());
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glColor4f(uw[0], uw[1], uw[2], uw[3]);
            glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();
            float ev = Math.min(w, h) * 0.28f;
            glBegin(GL_QUADS);
            glColor4f(uw[0] * 0.4f, uw[1] * 0.4f, uw[2] * 0.4f, uw[4]); glVertex2f(0, 0); glVertex2f(w, 0); glColor4f(0f, 0f, 0f, 0f); glVertex2f(w, ev); glVertex2f(0, ev);
            glColor4f(0f, 0f, 0f, 0f); glVertex2f(0, h - ev); glVertex2f(w, h - ev); glColor4f(uw[0] * 0.4f, uw[1] * 0.4f, uw[2] * 0.4f, uw[4]); glVertex2f(w, h); glVertex2f(0, h);
            glColor4f(uw[0] * 0.4f, uw[1] * 0.4f, uw[2] * 0.4f, uw[4]); glVertex2f(0, 0); glColor4f(0f, 0f, 0f, 0f); glVertex2f(ev, 0); glVertex2f(ev, h); glColor4f(uw[0] * 0.4f, uw[1] * 0.4f, uw[2] * 0.4f, uw[4]); glVertex2f(0, h);
            glColor4f(0f, 0f, 0f, 0f); glVertex2f(w - ev, 0); glColor4f(uw[0] * 0.4f, uw[1] * 0.4f, uw[2] * 0.4f, uw[4]); glVertex2f(w, 0); glVertex2f(w, h); glColor4f(0f, 0f, 0f, 0f); glVertex2f(w - ev, h);
            glEnd();
        }
        if (colorGradeMode != 0) {
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            if (colorGradeMode == 1) glColor4f(1.0f, 0.78f, 0.42f, 0.11f);
            else if (colorGradeMode == 2) glColor4f(0.96f, 0.38f, 0.72f, 0.12f);
            else glColor4f(0.75f, 0.82f, 0.72f, 0.08f);
            glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();
        }
        if (hideHud) { glDisable(GL_TEXTURE_2D); return; }   // F1: screen effects stay, the HUD goes
        if (menu.invIds[selectedSlot] == MarshintineVerticality.DEPTH_SLICE_MAP) drawDepthSlice(w, h);   // v0.1.18 (and the FPS box is drawn once, not twice)
        if (!menu.showF3 && MarshintineRenderTuning.showFpsHud) {
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glColor4f(0.08f, 0.06f, 0.10f, 0.65f); glBegin(GL_QUADS); glVertex2f(8, 8); glVertex2f(118, 8); glVertex2f(118, 26); glVertex2f(8, 26); glEnd();
            menu.drawText(14, 12, currentFps + " FPS", 1.4f, 0.96f, 0.45f, 0.71f);
        }
        if (spectator) { drawSpectatorHud(w, h); glDisable(GL_TEXTURE_2D); return; }   // v0.1.70: no hotbar, hearts or hunger
        if (windowHandle != 0 && cursorLocked && GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK)) {   /* v0.1.219 Highland Minds: sneak and look at an animal to read it */
            MobEntity am = aimedMob(8.0); MarshintineMinds.Mind md = am == null ? null : MarshintineMinds.of(am);
            String mindLine = md != null ? MarshintineMinds.describe(md) : MarshintineMonsterMinds.readable(am) ? MarshintineMonsterMinds.describe(am) : null;   /* v0.1.248 monsters too */
            if (mindLine != null) { String t = ((am.name != null ? am.name : MarshintineMobTuning.name(am.kind)) + ": " + mindLine).toUpperCase(java.util.Locale.ROOT); int tx = (w - t.length() * 10) / 2;
                glEnable(GL_TEXTURE_2D); menu.drawText(tx + 1, h / 2 + 29, t, 1.4f, 0.05f, 0.05f, 0.05f); menu.drawText(tx, h / 2 + 28, t, 1.4f, 0.96f, 0.92f, 0.78f); }
        }
        int slotSize = 44, startX = (w - slotSize * 9) / 2, startY = h - slotSize - 16;
        drawArmorBar(startX, startY - 38);   // v0.1.6
        if (!creative) {   // v0.1.92 the experience bar, with the level in the middle
            glDisable(GL_TEXTURE_2D); int bw = slotSize * 9 - 8, bx0 = startX + 4, by0 = startY - 4;
            glColor3f(0.06f, 0.08f, 0.05f); menu.fillRect(bx0, by0, bw, 3);
            glColor3f(0.55f, 0.92f, 0.30f); menu.fillRect(bx0, by0, (int) (bw * MarshintineExperience.progress()), 3);
            if (MarshintineExperience.level > 0) { String lv = String.valueOf(MarshintineExperience.level); int lx = startX + slotSize * 9 / 2 - lv.length() * 5; menu.drawText(lx + 1, startY - 17, lv, 1.4f, 0.05f, 0.10f, 0.03f); menu.drawText(lx, startY - 18, lv, 1.4f, 0.62f, 0.98f, 0.40f); }
        }
        drawFavourHud();   // v0.1.75 blessing or anger
        drawNowPlaying(w, h);   /* v0.1.132 */
        // Hearts from the GUI atlas (10 hearts = 20 health); Creative has no health or hunger bar
        if (!creative) for (int hIdx = 0, hMax = Math.max(10, (ToolAttributeSystem.maxPlayerHealth + 1) / 2); hIdx < hMax; hIdx++) {   /* v0.1.112: past ten hearts, rows stack upwards */
            int hx = startX + (hIdx % 10) * 17, hy = startY - 20 - (hIdx / 10) * 18;
            int hp = playerHealth - hIdx * 2;
            if (poisonTimer > 0f && hp >= 1) drawWidgetTileTinted(hp >= 2 ? 2 : 1, 1, hx, hy, 16f, 16f, 1f, 0.45f, 0.95f, 0.35f, 1f);   // poisoned: green hearts
            else drawWidgetTile2D(hp >= 2 ? 2 : (hp == 1 ? 1 : 0), 1, hx, hy, 16f, 16f);
        }
        // Hunger drumsticks (v0.1.5): right side above the hotbar, shaking when saturation is gone; air bubbles above them
        boolean shake = hungerState.jitters();
        long shakeSeed = (long) (worldTicks * (hungerState.hunger <= 6 ? 2.0 : 1.0));
        if (!creative) for (int fIdx = 0; fIdx != 10; fIdx++) {
            int fx = startX + slotSize * 9 - (fIdx + 1) * 17 + 1, fy = startY - 20;
            if (shake) fy += (int) (((shakeSeed * 31 + fIdx * 17) * 2654435761L >>> 40) % 3) - 1;
            int pts = hungerState.hunger - fIdx * 2;
            drawWidgetTileTinted(9, 1, fx, fy, 16f, 16f, 1f, 0.22f, 0.22f, 0.26f, 0.85f);   // empty drumstick
            if (pts >= 2) drawWidgetTile2D(9, 1, fx, fy, 16f, 16f);
            else if (pts == 1) drawWidgetTileTinted(9, 1, fx + 8, fy, 8f, 16f, 0.5f, 1f, 1f, 1f, 1f);   // half (right half)
        }
        if (playerAir < 20) {
            for (int bIdx = 0; bIdx != 10; bIdx++) {
                int bx = startX + slotSize * 9 - (bIdx + 1) * 17 + 1, by = startY - 38;
                if (playerAir - bIdx * 2 >= 1) drawWidgetTile2D(6, 1, bx, by, 16f, 16f);
            }
        }
        for (int i = 0; i != 9; i++) {
            int sx = startX + i * slotSize;
            drawWidgetTile2D(i, 2, sx, startY, slotSize, slotSize);
            if (i == selectedSlot) drawWidgetTile2D(9, 2, sx - 3, startY - 3, slotSize + 6, slotSize + 6);
            int bid = menu.invIds[i]; int bcnt = menu.invCounts[i];
            if (bid != 0 && bcnt != 0 && MarshintineToolWear.showsBar(bid, menu.invTags[i])) { float wf = MarshintineToolWear.barFill(bid, menu.invTags[i]); float[] wc = MarshintineToolWear.barColourFor(bid, menu.invTags[i]); glDisable(GL_TEXTURE_2D);   // v0.1.91 wear bar
                glColor3f(0.05f, 0.05f, 0.05f); menu.fillRect(sx + 5, startY + slotSize - 7, slotSize - 10, 3); glColor3f(wc[0], wc[1], wc[2]); menu.fillRect(sx + 5, startY + slotSize - 7, Math.max(1, (int) ((slotSize - 10) * wf)), 3); }
            if (bid != 0 && bcnt != 0) { menu.drawIsometricBlock(sx + 6, startY + 5, slotSize - 12, bid); MarshintineNamedWares.slotIcon(menu, sx + 6, startY + 5, slotSize - 12, bid, menu.invTags[i]); MarshintineLamps.swatch(menu, sx + 6, startY + 5, slotSize - 12, bid, menu.invTags[i]); MarshintineCurses.swatch(menu, sx + 6, startY + 5, slotSize - 12, bid, menu.invTags[i]); if (MarshintineEnchants.any(menu.invTags[i]) || BetaMenuSystem.hasItemGlint(bid, -1)) menu.drawEnchantShimmer(sx + 6, startY + 5, slotSize - 12, bid); /* v0.1.93 */ if (bcnt != 1) { glDisable(GL_TEXTURE_2D); String num = String.valueOf(bcnt); menu.drawText(sx + slotSize - (num.length() * 9) - 3, startY + slotSize - 13, num, 1.4f, 0.99f, 0.97f, 0.98f); } }
        }
        MarshintineGamepad.renderPrompts(menu, startX, startY, slotSize, w, h);   /* v0.1.184 button prompts beside the hotbar */
        glDisable(GL_TEXTURE_2D);
    }

    private void drawFace(int b, int x, int y, int z, int dir, float shade, int[] uv) {
        if (ContinuityCtm.enabled && (b == CLEAR_GLASS || b == BOOKSHELF) && (x != 0 || y != 0 || z != 0)) {
            ContinuityCtm.drawConnectedFace(chunkWorld, (byte) b, x, y, z, dir, shade, uv);
            return;
        }
        boolean betterGrassSide = (x != 0 || z != 0) && MarshintineBraes.isBetterGrassSide(chunkWorld, (byte) b, x, y, z, dir); int[] effUv = betterGrassSide ? tileUv(GRASS, 0) : uv; float u0 = effUv[0] / 16f, v0 = MarshintineAtlasMap.tv(effUv[1]), u1 = u0 + 1 / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;
        float daySky = (float) Math.max(0.18, Math.cos(worldTime * Math.PI * 2.0) * 0.5 + 0.5);
        float depthSky = y < 56 ? Math.max(0.14f, (y - 16) / 40.0f) : 1.0f;
        float sky = depthSky;
        float blk = (x == 0 && y == 0 && z == 0) ? 0f : BlockLightEngine.sampleLight(chunkWorld, x + 0.5, y + 0.5, z + 0.5, px, py, pz, menu.invIds[selectedSlot], (float) glfwGetTime());
        boolean preview = (x == 0 && y == 0 && z == 0);
        float[] previewGrass = null;
        if (preview && (b == GRASS || b == LEAVES)) previewGrass = BiomeProvider.sampleBlendedGrass(activeRealmSeed, (int) Math.floor(px), (int) Math.floor(pz));
        float lit = preview ? 1.0f : Math.min(1.0f, Math.max(sky, blk));
        float rTint = 1.0f + blk * 0.16f, gTint = 1.0f + blk * 0.04f, bTint = 1.0f + blk * 0.10f;
        float baseR = shade * lit * rTint, baseG = shade * lit * gTint, baseB = shade * lit * bTint;
        if (b == GRASS && (dir == 0 || betterGrassSide)) {
            int lx = x & 15, lz = z & 15;
            float grR = preview ? previewGrass[0] : chunkGrassR[lx][lz];
            float grG = preview ? previewGrass[1] : chunkGrassG[lx][lz];
            float grB = preview ? previewGrass[2] : chunkGrassB[lx][lz];
            boolean adjSnow = (x != 0 || z != 0) && MarshintineBraes.hasAdjacentSnow(chunkWorld, x, y, z);
            baseR = (adjSnow ? 0.86f : grR) * lit * rTint * (betterGrassSide ? shade : 1f);
            baseG = (adjSnow ? 0.90f : grG) * lit * gTint * (betterGrassSide ? shade : 1f);
            baseB = (adjSnow ? 0.96f : grB) * lit * bTint * (betterGrassSide ? shade : 1f);
        } else if (b == LEAVES) {
            int lx = x & 15, lz = z & 15;
            float lfR, lfG, lfB;
            if (preview) {
                boolean aut = BiomeProvider.getBiomeAt(activeRealmSeed, (int) Math.floor(px), (int) Math.floor(pz)) == BiomeProvider.Biome.AUTUMN_WOODS;
                lfR = aut ? 0.92f : (previewGrass[0] * 0.85f);
                lfG = aut ? 0.56f : (previewGrass[1] * 0.92f);
                lfB = aut ? 0.22f : (previewGrass[2] * 0.88f);
            } else {
                lfR = chunkLeafR[lx][lz]; lfG = chunkLeafG[lx][lz]; lfB = chunkLeafB[lx][lz];
            }
            baseR = lfR * shade * lit * rTint;
            baseG = lfG * shade * lit * gTint;
            baseB = lfB * shade * lit * bTint;
        }
        float[] ao = (x == 0 && y == 0 && z == 0) ? new float[]{1f, 1f, 1f, 1f} : HorizonVertexAo.sampleFaceAo(chunkWorld, x, y, z, dir);
        switch (dir) {
            case 0 -> { glColor3f(baseR*ao[0], baseG*ao[0], baseB*ao[0]); glTexCoord2f(u0, v0); glVertex3f(x, y + 1, z); glColor3f(baseR*ao[1], baseG*ao[1], baseB*ao[1]); glTexCoord2f(u0, v1); glVertex3f(x, y + 1, z + 1); glColor3f(baseR*ao[2], baseG*ao[2], baseB*ao[2]); glTexCoord2f(u1, v1); glVertex3f(x + 1, y + 1, z + 1); glColor3f(baseR*ao[3], baseG*ao[3], baseB*ao[3]); glTexCoord2f(u1, v0); glVertex3f(x + 1, y + 1, z); }
            case 1 -> { glColor3f(baseR*ao[0], baseG*ao[0], baseB*ao[0]); glTexCoord2f(u0, v0); glVertex3f(x, y, z + 1); glColor3f(baseR*ao[1], baseG*ao[1], baseB*ao[1]); glTexCoord2f(u0, v1); glVertex3f(x, y, z); glColor3f(baseR*ao[2], baseG*ao[2], baseB*ao[2]); glTexCoord2f(u1, v1); glVertex3f(x + 1, y, z); glColor3f(baseR*ao[3], baseG*ao[3], baseB*ao[3]); glTexCoord2f(u1, v0); glVertex3f(x + 1, y, z + 1); }
            case 2 -> { glColor3f(baseR*ao[0], baseG*ao[0], baseB*ao[0]); glTexCoord2f(u0, v1); glVertex3f(x, y, z + 1); glColor3f(baseR*ao[1], baseG*ao[1], baseB*ao[1]); glTexCoord2f(u1, v1); glVertex3f(x + 1, y, z + 1); glColor3f(baseR*ao[2], baseG*ao[2], baseB*ao[2]); glTexCoord2f(u1, v0); glVertex3f(x + 1, y + 1, z + 1); glColor3f(baseR*ao[3], baseG*ao[3], baseB*ao[3]); glTexCoord2f(u0, v0); glVertex3f(x, y + 1, z + 1); }
            case 3 -> { glColor3f(baseR*ao[0], baseG*ao[0], baseB*ao[0]); glTexCoord2f(u0, v1); glVertex3f(x + 1, y, z); glColor3f(baseR*ao[1], baseG*ao[1], baseB*ao[1]); glTexCoord2f(u1, v1); glVertex3f(x, y, z); glColor3f(baseR*ao[2], baseG*ao[2], baseB*ao[2]); glTexCoord2f(u1, v0); glVertex3f(x, y + 1, z); glColor3f(baseR*ao[3], baseG*ao[3], baseB*ao[3]); glTexCoord2f(u0, v0); glVertex3f(x + 1, y + 1, z); }
            case 4 -> { glColor3f(baseR*ao[0], baseG*ao[0], baseB*ao[0]); glTexCoord2f(u0, v1); glVertex3f(x + 1, y, z + 1); glColor3f(baseR*ao[1], baseG*ao[1], baseB*ao[1]); glTexCoord2f(u1, v1); glVertex3f(x + 1, y, z); glColor3f(baseR*ao[2], baseG*ao[2], baseB*ao[2]); glTexCoord2f(u1, v0); glVertex3f(x + 1, y + 1, z); glColor3f(baseR*ao[3], baseG*ao[3], baseB*ao[3]); glTexCoord2f(u0, v0); glVertex3f(x + 1, y + 1, z + 1); }
            case 5 -> { glColor3f(baseR*ao[0], baseG*ao[0], baseB*ao[0]); glTexCoord2f(u0, v1); glVertex3f(x, y, z); glColor3f(baseR*ao[1], baseG*ao[1], baseB*ao[1]); glTexCoord2f(u1, v1); glVertex3f(x, y, z + 1); glColor3f(baseR*ao[2], baseG*ao[2], baseB*ao[2]); glTexCoord2f(u1, v0); glVertex3f(x, y + 1, z + 1); glColor3f(baseR*ao[3], baseG*ao[3], baseB*ao[3]); glTexCoord2f(u0, v0); glVertex3f(x, y + 1, z); }
        }
    }
    private static void drawBox(float x0, float y0, float z0, float x1, float y1, float z1) { glBegin(GL_QUADS); glVertex3f(x0,y1,z0); glVertex3f(x0,y1,z1); glVertex3f(x1,y1,z1); glVertex3f(x1,y1,z0); glVertex3f(x0,y0,z1); glVertex3f(x0,y0,z0); glVertex3f(x1,y0,z0); glVertex3f(x1,y0,z1); glVertex3f(x0,y0,z1); glVertex3f(x1,y0,z1); glVertex3f(x1,y1,z1); glVertex3f(x0,y1,z1); glVertex3f(x1,y0,z0); glVertex3f(x0,y0,z0); glVertex3f(x0,y1,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y0,z1); glVertex3f(x1,y0,z0); glVertex3f(x1,y1,z0); glVertex3f(x1,y1,z1); glVertex3f(x0,y0,z0); glVertex3f(x0,y0,z1); glVertex3f(x0,y1,z1); glVertex3f(x0,y1,z0); glEnd(); }
    private static void drawSkinCube(float x0, float y0, float z0, float x1, float y1, float z1, int tx, int ty, int tw, int th) { float u0 = tx / 64f, v0 = ty / 64f, u1 = (tx + tw) / 64f, v1 = (ty + th) / 64f; glBegin(GL_QUADS); glTexCoord2f(u0, v0); glVertex3f(x0,y1,z0); glTexCoord2f(u0, v1); glVertex3f(x0,y1,z1); glTexCoord2f(u1, v1); glVertex3f(x1,y1,z1); glTexCoord2f(u1, v0); glVertex3f(x1,y1,z0); glTexCoord2f(u0, v1); glVertex3f(x0,y0,z1); glTexCoord2f(u1, v1); glVertex3f(x1,y0,z1); glTexCoord2f(u1, v0); glVertex3f(x1,y1,z1); glTexCoord2f(u0, v0); glVertex3f(x0,y1,z1); glTexCoord2f(u0, v1); glVertex3f(x1,y0,z0); glTexCoord2f(u1, v1); glVertex3f(x0,y0,z0); glTexCoord2f(u1, v0); glVertex3f(x0,y1,z0); glTexCoord2f(u0, v0); glVertex3f(x1,y1,z0); glTexCoord2f(u0, v1); glVertex3f(x1,y0,z1); glTexCoord2f(u1, v1); glVertex3f(x1,y0,z0); glTexCoord2f(u1, v0); glVertex3f(x1,y1,z0); glTexCoord2f(u0, v0); glVertex3f(x1,y1,z1); glTexCoord2f(u0, v1); glVertex3f(x0,y0,z0); glTexCoord2f(u1, v1); glVertex3f(x0,y0,z1); glTexCoord2f(u1, v0); glVertex3f(x0,y1,z1); glTexCoord2f(u0, v0); glVertex3f(x0,y1,z0); glEnd(); }
    /** Item dropped by a broken block: the block itself for the classic blocks, the registry drop for 156+. */
    /**
     * A unit cube (0..1) of a block drawn with terrain-atlas tiles, directional face shading and one light value.
     * Used for dropped block items and falling blocks. Grass tops and leaves take the biome tint.
     */
    void drawLitCube(int id, float light, double wx, double wz) {
        float[] tint = (id == GRASS || id == LEAVES) ? BiomeProvider.sampleBlendedGrass(activeRealmSeed, (int) Math.floor(wx), (int) Math.floor(wz)) : null;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        glBegin(GL_QUADS);
        for (int f = 0; f < 6; f++) {
            int[] uv = id > 255 ? flatFace(id, f == 0 ? 0 : (f == 1 ? 2 : 1)) : tileUv(id, f == 0 ? 0 : (f == 1 ? 2 : 1));   /* v0.1.205 flattened blocks too */
            float u0 = uv[0] / 16f, v0 = MarshintineAtlasMap.tv(uv[1]), u1 = u0 + 1 / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;
            float shade = f == 0 ? MarshintineEntityLight.SHADE_TOP : f == 1 ? MarshintineEntityLight.SHADE_BOTTOM : (f <= 3 ? MarshintineEntityLight.SHADE_Z : MarshintineEntityLight.SHADE_X);
            float r = light * shade, g = r, b = r;
            if (tint != null && (f == 0 || id == LEAVES)) { float k = id == LEAVES ? 0.88f : 1f; r *= tint[0] * k; g *= tint[1] * k; b *= tint[2] * k; }
            glColor3f(r, g, b);
            switch (f) {
                case 0 -> { glTexCoord2f(u0, v0); glVertex3f(0, 1, 0); glTexCoord2f(u0, v1); glVertex3f(0, 1, 1); glTexCoord2f(u1, v1); glVertex3f(1, 1, 1); glTexCoord2f(u1, v0); glVertex3f(1, 1, 0); }
                case 1 -> { glTexCoord2f(u0, v0); glVertex3f(0, 0, 0); glTexCoord2f(u1, v0); glVertex3f(1, 0, 0); glTexCoord2f(u1, v1); glVertex3f(1, 0, 1); glTexCoord2f(u0, v1); glVertex3f(0, 0, 1); }
                case 2 -> { glTexCoord2f(u1, v1); glVertex3f(0, 0, 0); glTexCoord2f(u1, v0); glVertex3f(0, 1, 0); glTexCoord2f(u0, v0); glVertex3f(1, 1, 0); glTexCoord2f(u0, v1); glVertex3f(1, 0, 0); }
                case 3 -> { glTexCoord2f(u0, v1); glVertex3f(0, 0, 1); glTexCoord2f(u1, v1); glVertex3f(1, 0, 1); glTexCoord2f(u1, v0); glVertex3f(1, 1, 1); glTexCoord2f(u0, v0); glVertex3f(0, 1, 1); }
                case 4 -> { glTexCoord2f(u0, v1); glVertex3f(0, 0, 0); glTexCoord2f(u1, v1); glVertex3f(0, 0, 1); glTexCoord2f(u1, v0); glVertex3f(0, 1, 1); glTexCoord2f(u0, v0); glVertex3f(0, 1, 0); }
                default -> { glTexCoord2f(u1, v1); glVertex3f(1, 0, 0); glTexCoord2f(u1, v0); glVertex3f(1, 1, 0); glTexCoord2f(u0, v0); glVertex3f(1, 1, 1); glTexCoord2f(u0, v1); glVertex3f(1, 0, 1); }
            }
        }
        glEnd();
    }

    /** The mob under the crosshair within reach (and in front of any targeted block), or null. */
    MobEntity aimedMob(double reach) {
        double eyeY = py + eyeHeight(), yR = Math.toRadians(yaw), pR = Math.toRadians(pitch);
        double dx = Math.sin(yR) * Math.cos(pR), dy = -Math.sin(pR), dz = -Math.cos(yR) * Math.cos(pR);
        double limit = reach;
        if (targetBlock != null) limit = Math.min(limit, Math.sqrt(sq(targetBlock[0] + 0.5 - px) + sq(targetBlock[1] + 0.5 - eyeY) + sq(targetBlock[2] + 0.5 - pz)) + 0.4);
        MobEntity best = null; double bestT = limit;
        for (MobEntity m : mobs) {
            double cy = m.y + (m.isWisp ? 0.4 : (m.baby ? 0.4 : 0.7));
            double ox = m.x - px, oy = cy - eyeY, oz = m.z - pz;
            double t = ox * dx + oy * dy + oz * dz;
            if (t < 0 || t > bestT) continue;
            double rx = ox - dx * t, ry = oy - dy * t, rz = oz - dz * t;
            double rad = m.isWisp ? 0.45 : (m.baby ? 0.5 : 0.75);
            if (rx * rx + ry * ry + rz * rz <= rad * rad) { best = m; bestT = t; }
        }
        return best;
    }

    private static double sq(double v) { return v * v; }

    /** Hits a mob with the held item; at 0 health it drops its loot table (data/RBI_loot_tables/mobs.rbis). */
    void attackMob(MobEntity m, int held) { hungerState.addExhaustion(MarshintineHunger.EX_ATTACK);
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(held);
        float dmg = (d != null && d.isTool() ? Math.max(1f, d.attackDamage) : 1f) * MarshintineShrines.damageScale() + MarshintineBaubles.meleeBonus();   /* v0.1.112 the Duelist's Ring and the Wolf-fang Charm */   // v0.1.75: Fearghal of the Blade
        if (d != null && d.isTool()) { if (MarshintineToolWear.wears(held)) MarshintineToolWear.useHit(selectedSlot, held); else ToolAttributeSystem.damageTool(selectedSlot, held); }   // v0.1.91
        if (held == MarshintineEmberForge.GARNET_SWORD) m.smoulder = MarshintineEmberForge.SMOULDER_SECONDS;   // v0.1.76
        if (held != 0) {   // v0.1.92 enchantments on the blade
            dmg += MarshintineEnchants.extraDamage(menu.invTags[selectedSlot], m.kind, veil.dimension == MarshintineOldKeeps.HOLLOW);
            dmg += MarshintineSkyRelics.rend(menu.invTags[selectedSlot], veil.dimension == MarshintineSky.SKY);   /* v0.1.107 Skyrend */
            if (!MarshintineToolWear.brokenAt(selectedSlot)) dmg += MarshintineSkyForge.bonus(menu.invTags[selectedSlot]);   /* v0.1.108 Skyforged */
            int fa = MarshintineEnchants.level(menu.invTags[selectedSlot], MarshintineEnchants.FIRE_ASPECT); if (fa > 0) m.smoulder = Math.max(m.smoulder, 3f * fa);
        }
        int knock = held == 0 ? 0 : MarshintineEnchants.level(menu.invTags[selectedSlot], MarshintineEnchants.KNOCKBACK);
        boolean riftThrow = (held == MarshintineRiftcraft.RIFT_SWORD || held == MarshintineHeartsteel.HS_SWORD) && MarshintineMobTuning.maxHp(m.kind) < 100;   // v0.1.80: not the great ones
        // v0.1.5: a struck wild wolf calls its pack; tamed wolves join the player's fight
        if (m.kind == MarshintineWildlife.WOLF && !m.tamed) MarshintineWildlife.angerPack(m, mobs);
        else MarshintineWildlife.setPackTarget(m, mobs);
        damageMob(m, dmg, true);
        if (knock > 0 && mobs.contains(m)) { double kx = m.x - px, kz = m.z - pz, kl = Math.max(0.01, Math.hypot(kx, kz)); m.vx += kx / kl * 3.0 * knock; m.vz += kz / kl * 3.0 * knock; }   // v0.1.92 Knockback
        if (riftThrow && mobs.contains(m)) {   // v0.1.80: through a tear, a few blocks on
            double[] to = MarshintineRiftcraft.throwTo(px, pz, m.x, m.y, m.z);
            if (!MarshintinePassiveMobs.collides(chunkWorld, to[0], to[1], to[2])) {
                MarshintineParticles.WORLD.portal((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), true, 1f);
                m.x = to[0]; m.y = to[1]; m.z = to[2]; m.vx = m.vy = m.vz = 0;
                MarshintineParticles.WORLD.portal((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), true, 1f);
            }
        }
    }

    /** v0.1.92: the level of an enchantment on the held item (none on a broken one). */
    int heldEnch(int ench) { return MarshintineToolWear.brokenAt(selectedSlot) ? 0 : MarshintineEnchants.level(menu.invTags[selectedSlot], ench); }
    float orbSpark = 0f;

    /** v0.1.92: experience reaches the player: Mending takes its share first, the rest adds up into levels. */
    void gainXp(int amount) {
        int left = MarshintineExperience.mend(menu, selectedSlot, amount);
        int up = MarshintineExperience.add(left);
        SoundEngine.playChime(1.8 + worldRng.nextDouble() * 0.3, 0.18f);
        if (up > 0) { SoundEngine.playChime(1.0, 0.7f); if (MarshintineExperience.level % 5 == 0) chat.addMessage("LEVEL " + MarshintineExperience.level); }
    }

    /** Hurts a mob (from the player or a tamed wolf); at 0 HP it dies, drops its loot table and fires mob_killed. */
    void damageMob(MobEntity m, float dmg, boolean byPlayer) {
        if (MarshintineBosses.isBoss(m.kind) && !MarshintineBosses.vulnerable(m)) return;   // v0.1.9: the Leviathan is out of reach while it dives
        if (m.hp < 0) m.hp = (float) MarshintineWildlife.maxHp(m) * (m.baby ? 0.5f : 1f);
        dmg = MarshintineLeads.armourDamage(m, dmg);   /* v0.1.202 barding */
        m.hp -= dmg; m.hurtTimer = 0.35f;
        if (m.kind == MarshintineBees.BEE && byPlayer) MarshintineBees.struck(this, m);   /* v0.1.150 strike one, and they all come */
        double sx = byPlayer ? px : m.x - 0.01, sz = byPlayer ? pz : m.z;
        double kx = m.x - sx, kz = m.z - sz, kl = Math.max(0.01, Math.hypot(kx, kz));
        double kb = m.kind == MarshintineHostiles.GAUNT_MINER ? 0.6 : 3.0;   // Gaunt Miners barely budge (v0.1.6)
        m.vx += kx / kl * kb; m.vz += kz / kl * kb; m.vy = Math.max(m.vy, kb > 1 ? 3.4 : 1.0);
        MarshintineSubtitles.from(m.x, m.z); SoundEngine.playMobCall(m.kind, byPlayer ? 1.0 : Math.hypot(m.x - px, m.z - pz));
        if (m.hp > 0) return;
        mobs.remove(m);
        if (m.kind == MarshintineBees.BEE) MarshintineBees.killed(m);   // maintenance 2026-12-27: a dead bee is not sent back to its hive
        MarshintineLeads.died(this, m);   /* v0.1.201 its lead, saddle and saddlebags fall where it fell */
        MarshintineFauna.died(this, m);   /* v0.1.203 a starbell leaves glimmer dust */
        MarshintineGoats.died(this, m);   /* v0.1.210 a goat leaves a horn */
        String name = MarshintineMobTuning.name(m.kind);
        if (MarshintineBosses.isBoss(m.kind)) veil.bossDefeated(m.kind);   // v0.1.9
        if (m.kind == MarshintineOldKeeps.WARDEN) veil.wardenDefeated();   // v0.1.22
        if (m.kind == MarshintineHollowCathedral.WRAITH) veil.wraithDefeated();   // v0.1.38
        if (m.kind == MarshintineCapital.REGENT) veil.regentDefeated(m);   // v0.1.51
        if (byPlayer && !creative) { int mxp = MarshintineExperience.forMob(m.kind, m.baby); if (mxp > 0) MarshintineExperience.drop(m.x, m.y, m.z, mxp, worldRng);   // v0.1.92 experience
            int hd = heldEnch(MarshintineEnchants.HEARTDRINKER); if (hd > 0) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + 2 * hd); }
        if (byPlayer && MarshintineRootwood.feedOnKill(menu.invIds[selectedSlot] & 0xFFFF) > 0 && !creative) hungerState.eat(MarshintineRootwood.feedOnKill(menu.invIds[selectedSlot] & 0xFFFF), 0.3f);   // v0.1.87
        if (byPlayer && ((menu.invIds[selectedSlot] & 0xFFFF) == MarshintineAbyss.ABYSSITE_SWORD || (menu.invIds[selectedSlot] & 0xFFFF) == MarshintineHeartsteel.HS_SWORD)) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + MarshintineAbyss.SWORD_HEAL);   // v0.1.82
        if (m.kind == MarshintineRootmother.MOTHER) { MarshintineRootmother.slain(); chat.addMessage("THE ROOTMOTHER FALLS. THE ROOTS GO STILL"); }   // v0.1.88
        if (m.kind == MarshintineBattleTowers.GOLEM && MarshintineBattleTowers.golemSlain(chunkWorld.seed(), m.x, m.y + 0.5, m.z)) chat.addMessage("THE TOWER GOLEM CRUMBLES. THE TOWER IS YOURS");   /* v0.1.101 */
        if (m.kind == MarshintineVoidRifts.WARDEN) { MarshintineVoidRifts.wardenSlain(); MarshintineParticles.WORLD.rift((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), 1f, 0f); }   // v0.1.81: its Great Rift closes
        if (m.kind == MarshintineHostiles.BOG_SLIME) mobs.addAll(MarshintineHostiles.split(m, worldRng));   // big slimes split (v0.1.6)
        if (m.kind == MarshintineHostiles.DREEK && m.collar == 1 && worldRng.nextInt(4) == 0) drops.add(new ItemDrop(MarshintineCombatGear.SEA_HARPOON, m.x, m.y + 0.5, m.z));
        if (m.kind == MarshintineHostiles.BOG_SLIME && m.collar < 2) { /* only the smallest slimes leave globules */ }
        else if (!m.baby && MarshintineGameRules.current.is("doMobLoot")) {   /* v0.1.168 game rule */
            int rolls = 1 + (byPlayer ? MarshintineEnchants.lootingRolls(heldEnch(MarshintineEnchants.LOOTING), worldRng) + MarshintineBaubles.extraLootRolls(worldRng) : 0);   // v0.1.92 Looting; v0.1.112 the Luckpenny
            for (int roll = 0; roll < rolls; roll++)
            for (int[] st : MarshintineLootEngine.roll("marshintine:mobs/" + name, worldRng, null))
                for (int k = 0; k < Math.min(16, st[1]); k++) drops.add(new ItemDrop(st[0], m.x, m.y + 0.5, m.z));
        }
        if (byPlayer) for (int k = MarshintineBaubles.shards(m.kind, m.baby, worldRng); k > 0; k--) drops.add(new ItemDrop(MarshintineBaubles.HEART_SHARD, m.x, m.y + 0.5, m.z));   /* v0.1.112 Heart Shards */
        SoundEngine.playPop();
        java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
        ev.put("mob", name); ev.put("x", m.x); ev.put("y", m.y); ev.put("z", m.z); ev.put("baby", m.baby);
        MarshintineScripting.fire("mob_killed", ev);
    }

    /** Floating hearts {x, y, z, age} over freshly tamed or healed wolves. */
    final java.util.List<double[]> hearts = new java.util.ArrayList<>();

    /** Right-click on a wolf: bone tames a wild one; on a tamed one dye recolours the collar, meat heals, else sit / follow. */
    boolean wolfRightClick() {
        MobEntity m = aimedMob(3.5);
        if (m == null || m.kind != MarshintineWildlife.WOLF) return false;
        int held = menu.invIds[selectedSlot]; boolean have = menu.invCounts[selectedSlot] > 0;
        if (!m.tamed) {
            if (held != MarshintineItemRegistry.BONE || !have || m.anger > 0) return false;
            consumeHeld();
            if (MarshintineWildlife.tryTame(m, worldRng)) { for (int k = 0; k < 6; k++) hearts.add(new double[]{m.x + worldRng.nextDouble() - 0.5, m.y + 0.9, m.z + worldRng.nextDouble() - 0.5, -k * 0.1}); chat.addMessage("THE WOLF IS YOURS - RIGHT-CLICK TO SIT OR FOLLOW"); }
            else SoundEngine.playMobCall(MarshintineWildlife.WOLF, 1.0);
            return true;
        }
        int collar = MarshintineWildlife.collarFor(held);
        if (have && collar >= 0) { m.collar = collar; consumeHeld(); return true; }
        if (have && MarshintineWildlife.isMeat(held) && m.hp < MarshintineWildlife.WOLF_TAME_HP) {
            m.hp = (float) Math.min(MarshintineWildlife.WOLF_TAME_HP, m.hp + MarshintineFood.hunger(held) * 2);
            consumeHeld(); hearts.add(new double[]{m.x, m.y + 0.9, m.z, 0});
            return true;
        }
        m.sitting = !m.sitting; m.target = null;
        return true;
    }

    /** v0.1.16: tells the music director where the player is and what is happening; places the jukebox sound. */
    void musicTick(float dt) {
        boolean inGame = musicMood() != MarshintineMusic.Mood.NONE;
        double jukebox = inGame && chunkWorld != null ? MarshintineJukebox.updateSpatial(this) : 0;
        boolean boss = false;
        if (inGame) for (MobEntity m : mobs) if (MarshintineBosses.isBoss(m.kind) && m.hp > 0 && Math.abs(m.x - px) < 64 && Math.abs(m.z - pz) < 64 && Math.abs(m.y - py) < 48) { boss = true; break; }
        MarshintineMusicDirector.menus = !inGame && menu != null && !MarshintineLoadingScreen.active && !MarshintineShowcase.ON;   // v0.1.65: menu music
        MarshintineMusicDirector.hollow = veil != null && veil.dimension == MarshintineOldKeeps.HOLLOW ? hollowMusicTag() : null;   // v0.1.23
        MarshintineMusicDirector.sky = veil != null && veil.dimension == MarshintineSky.SKY;   /* v0.1.114 the Sky's own soundtrack */
        MarshintineMusicDirector.Ctx musicCtx = new MarshintineMusicDirector.Ctx(inGame, currentBiome, py, worldTime,
                HighlandWeatherEngine.weatherState == 1 || HighlandWeatherEngine.weatherState == 2, veil != null && veil.dimension == MarshintineMistyVeil.VEIL,
                py <= InfiniteChunkWorld.SEA_LEVEL - 18 && skyExposure < 0.3f, boss, jukebox);
        MarshintineMusicDirector.tick(dt, musicCtx);
        MarshintineClarsach.tick(dt);   /* v0.1.131 */
        if (inGame && (!MarshintineShowcase.ON || MarshintineShowcase.UC_POWER)) MarshintineUndercityPower.tick(this, dt);
        if (inGame) MarshintineNexusHub.tick(this);   /* v0.1.138 off the edge of the wheel */   /* v0.1.137 the city wakes */
        MarshintineNexus.visibility = veil == null ? 0f : veil.dimension == MarshintineMistyVeil.OVERWORLD ? 1f : veil.dimension == MarshintineSky.SKY ? 1.8f : 0f;   /* v0.1.135 the ring in the sky */
        MarshintineMusicDirector.underwater = inGame && eyeSubmerged; MarshintineAmbience.underwater = inGame && eyeSubmerged; MarshintineAmbience.openness = Math.max(0f, Math.min(1f, skyExposure * 2f));   /* v0.1.132 */
        MarshintineAmbience.update(inGame && !MarshintineShowcase.ON ? MarshintineMusicDirector.tags(musicCtx) : null, dt);   /* v0.1.130 the living land */
    }

    /** What kind of music fits right now (v0.1.12; v0.1.16 uses it to tell when the player is in a realm). */
    MarshintineMusic.Mood musicMood() {
        if (menu == null || (menu.screen != BetaMenuSystem.Screen.IN_GAME && menu.screen != BetaMenuSystem.Screen.PAUSED && menu.screen != BetaMenuSystem.Screen.INVENTORY)) return MarshintineMusic.Mood.NONE;
        if (veil != null && (veil.dimension == MarshintineMistyVeil.VEIL || veil.dimension == MarshintineOldKeeps.HOLLOW)) return MarshintineMusic.Mood.VEIL;
        if (py <= InfiniteChunkWorld.SEA_LEVEL - 18 && skyExposure < 0.3f) return MarshintineMusic.Mood.CAVE;
        double day = Math.cos(worldTime * Math.PI * 2.0) * 0.5 + 0.5;
        return day < 0.35 ? MarshintineMusic.Mood.NIGHT : MarshintineMusic.Mood.DAY;
    }

    void consumeHeld() { if (creative) return; menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; } }

    /** Item a broken block drops (data/marshintine_blocks.rbis dropId; 0 = nothing). */
    static int blockDropId(int id) { return MarshintineBlockData.dropId(id); }

    static int blockDropCount(int id) { return MarshintineBlockData.rollDropCount(id, java.util.concurrent.ThreadLocalRandom.current()); }

    /**
     * Spawns what a broken block yields: its block loot table (data/RBI_loot_tables/blocks.rbis) when it has one,
     * else its dropId x dropMin..dropMax. Fortune multiplies the counts.
     */
    // ------------------------------------------------------------------------------------------
    // v0.1.6 Marshdust logic: placing, using and ticking
    // ------------------------------------------------------------------------------------------

    /** v0.1.9 the Misty Veil, bosses and alchemy. */
    final MarshintineVeilGlue veil = new MarshintineVeilGlue(this);
    /** v0.1.8 friends, chat mesh and co-op. */
    final MarshintineSocialGlue social = new MarshintineSocialGlue(this);
    final MarshintineAltarBooks altarBooks = new MarshintineAltarBooks();
    final MarshintineDisplay display = new MarshintineDisplay();   // v0.1.13 frames, racks and armor stands
    BetaMenuSystem.Screen lastScreen;
    /** Saves the realm we are leaving before joining someone's co-op realm. */
    void saveForCoop() { if (activeRealmName != null) worldLifecycle.saveActiveRealm(); }

    /** v0.1.7 minecarts, fireworks, monster cages and machine glue. */
    final MarshintineMachinesGlue machines = new MarshintineMachinesGlue(this);

    MarshintineMarshdust logic() {
        if (chunkWorld.logic == null) chunkWorld.logic = new MarshintineMarshdust(chunkWorld);
        return chunkWorld.logic;
    }

    /** Ticks the signal logic, presses plates under the player, mobs and (wooden plates) items, and plays clicks. */
    void tickLogic(float dt) {
        MarshintineMarshdust l = logic();
        if (!spectator) pressPlate(l, px, py, pz, true);   // v0.1.70: a spectator weighs nothing
        for (MobEntity m : mobs) pressPlate(l, m.x, m.y, m.z, true);
        for (ItemDrop d : drops) pressPlate(l, d.x, d.y - 0.3, d.z, false);
        l.update(dt);
        for (int[] p : l.popped) {
            int item = p[3] == MarshintineNewBlocks.BUTTON && (p[4] & MarshintineBlockStates.BTN_WOOD) != 0 ? 256
                    : p[3] == MarshintineNewBlocks.PRESSURE_PLATE && (p[4] & MarshintineBlockStates.PLATE_WOOD) != 0 ? 257 : p[3];
            drops.add(new ItemDrop(item, p[0] + 0.5, p[1] + 0.3, p[2] + 0.5));
        }
        l.popped.clear();
        for (int[] t : l.toggled) {
            double dist = Math.hypot(t[0] + 0.5 - px, t[2] + 0.5 - pz);
            if (dist > 24) continue;
            if (t[3] == MarshintineNewBlocks.SLATE_DOOR) SoundEngine.playBlock(STONE, false);
            else if (t[3] == MarshintineNewBlocks.BUTTON || t[3] == MarshintineNewBlocks.PRESSURE_PLATE) SoundEngine.playBlock(t[3] == MarshintineNewBlocks.PRESSURE_PLATE ? STONE : PLANKS, false);
            else if (t[3] != MarshintineNewBlocks.MARSH_LAMP) SoundEngine.playBlock(PLANKS, false);
        }
    }

    private void pressPlate(MarshintineMarshdust l, double x, double y, double z, boolean living) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y + 0.05), bz = (int) Math.floor(z);
        if ((chunkWorld.getBlockIfLoaded(bx, by, bz) & 0xFF) != MarshintineNewBlocks.PRESSURE_PLATE) return;
        if (!living && (chunkWorld.getMeta(bx, by, bz) & MarshintineBlockStates.PLATE_WOOD) == 0) return;   // only wooden plates feel items
        l.stepOnPlate(bx, by, bz);
    }

    /** Right-click on a button, repeater or trapdoor. */
    boolean logicRightClick(int id, int x, int y, int z) {
        if (id == MarshintineNewBlocks.BUTTON) { if (logic().pressButton(x, y, z)) SoundEngine.playBlock(STONE, false); swingTimer = 1f; return true; }
        if (id == MarshintineNewBlocks.MARSHDUST_REPEATER) { logic().cycleRepeater(x, y, z); SoundEngine.playBlock(STONE, false); return true; }
        int flatHere = chunkWorld.getFlatIfLoaded(x, y, z);   /* v0.1.172 glass and copper doors and trapdoors */
        MarshintineFlatBlocks.Def flatDef = flatHere != 0 ? MarshintineFlatBlocks.get(flatHere) : null;
        if (flatHere != 0 && menu.invIds[selectedSlot] == MarshintinePottery.KNIFE && menu.invCounts[selectedSlot] > 0 && MarshintinePottery.carveNext(flatHere) != 0 && !MarshintineToolWear.isBroken(MarshintinePottery.KNIFE, menu.invTags[selectedSlot])) {   /* v0.1.180 carve the next design */
            int carved = MarshintinePottery.carveNext(flatHere);
            chunkWorld.setBlock(x, y, z, carved, chunkWorld.getMeta(x, y, z)); net.sendBlock(x, y, z, carved);
            if (!creative) MarshintineToolWear.use(selectedSlot, 1);
            chat.addMessage(MarshintineItemRegistry.get(carved).displayName);
            SoundEngine.playBlock(168, false); swingTimer = 1f; return true;
        }
        if (flatHere == MarshintineDrying.RACK) {   /* v0.1.182 hang a piece up, or take one down */
            int held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] : 0;
            int[] got = new int[1]; String[] msg = new String[1];
            String key = MarshintineStorage.chestKey(x, y, z);
            int r = MarshintineDrying.use(key, held, got, msg);
            if (r == 1 && !creative) { menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; } }
            if (r == 2) drops.add(new ItemDrop(got[0], x + 0.5, y + 0.6, z + 0.5));
            if (msg[0] != null) chat.addMessage(msg[0]);
            if (r != 0) { chunkWorld.setMeta(x, y, z, (chunkWorld.getMeta(x, y, z) & 3) | MarshintineDrying.stateBits(key)); SoundEngine.playBlock(10, false); swingTimer = 1f; return true; }
            if (held == 0 || msg[0] != null) return true;
        }
        if (flatHere == MarshintineBottles.PRESS) {   /* v0.1.181 the press: set it, or press glass and clay */
            int held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] : 0, m = chunkWorld.getMeta(x, y, z);
            if (held == 0) {
                chunkWorld.setMeta(x, y, z, m ^ MarshintineBottles.JARS);
                chat.addMessage(MarshintineBottles.jarMode(m ^ MarshintineBottles.JARS) ? "THE PRESS IS SET FOR JARS" : "THE PRESS IS SET FOR BOTTLES");
                SoundEngine.playBlock(10, false); swingTimer = 1f; return true;
            }
            int[] made = MarshintineBottles.press(m, held);
            if (made != null) {
                if (!creative && menu.invCounts[selectedSlot] < made[2]) { chat.addMessage("IT TAKES " + made[2] + " CLAY"); return true; }
                if (!creative) { menu.invCounts[selectedSlot] -= made[2]; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; } }
                for (int k = 0; k < made[1]; k++) drops.add(new ItemDrop(made[0], x + 0.5, y + 1.1, z + 0.5));
                SoundEngine.playBlock(25, false); swingTimer = 1f; return true;
            }
        }
        if (MarshintineBottles.isJar(flatHere)) {   /* v0.1.181 brine, food in, food out */
            int held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] : 0;
            int[] got = new int[1]; String[] msg = new String[1];
            String key = MarshintineStorage.chestKey(x, y, z);
            int r = MarshintineBottles.use(key, held, got, msg);
            if (r == 1 && !creative) { menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; } }
            if (r == 2) drops.add(new ItemDrop(got[0], x + 0.5, y + 0.7, z + 0.5));
            if (msg[0] != null) chat.addMessage(msg[0]);
            int m = chunkWorld.getMeta(x, y, z) & 3;
            chunkWorld.setMeta(x, y, z, m | MarshintineBottles.metaBits(key) | (r != 0 ? 16 * (1 - ((chunkWorld.getMeta(x, y, z) >> 4) & 1)) : (chunkWorld.getMeta(x, y, z) & 16)));   /* bit 4 flips so a new count redraws */
            if (r != 0 || held == 0 || msg[0] != null) { if (r != 0) SoundEngine.playBlock(26, false); swingTimer = 1f; return true; }
        }
        if (MarshintinePottery.isFlowerPot(flatHere)) {   /* v0.1.180 plant a flower pot, or take its plant back */
            int held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] : 0;
            int[] got = new int[1];
            int r = MarshintinePottery.use(MarshintineStorage.chestKey(x, y, z), held, got);
            if (r == 1) {
                if (!creative) { menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; } }
                chunkWorld.setMeta(x, y, z, chunkWorld.getMeta(x, y, z) | MarshintinePottery.PLANTED);
                SoundEngine.playBlock(2, false); swingTimer = 1f; return true;
            }
            if (r == 2) {
                drops.add(new ItemDrop(got[0], x + 0.5, y + 0.6, z + 0.5));
                chunkWorld.setMeta(x, y, z, chunkWorld.getMeta(x, y, z) & ~MarshintinePottery.PLANTED);
                SoundEngine.playBlock(2, false); swingTimer = 1f; return true;
            }
        }
        int recol = flatHere != 0 ? MarshintineColour.recolour(flatHere, menu.invIds[selectedSlot]) : 0;   /* v0.1.179 a dye on wool or a carpet, a Paint Pot on harling */
        if (recol != 0) {
            chunkWorld.setBlock(x, y, z, recol, chunkWorld.getMeta(x, y, z)); net.sendBlock(x, y, z, recol);
            if (!creative) {
                int held = menu.invIds[selectedSlot];
                if (MarshintineColour.isPot(held)) { if (MarshintineToolWear.use(selectedSlot, 1) || MarshintineToolWear.isBroken(held, menu.invTags[selectedSlot])) { menu.invIds[selectedSlot] = 150; menu.invTags[selectedSlot] = 0; menu.invCounts[selectedSlot] = 1; chat.addMessage("THE PAINT POT IS EMPTY"); } }
                else { menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; } }
            }
            SoundEngine.playBlock(30, false); swingTimer = 1f; return true;
        }
        if (MarshintineIndustry.owns(flatHere) && !(MarshintineIndustry.owns(menu.invIds[selectedSlot] & 0xFFFF) && menu.invCounts[selectedSlot] > 0)) { MarshintineIndustry.use(this, flatHere, x, y, z); swingTimer = 1f; return true; }   /* v0.1.222 load or empty a machine, or hear how much power is about */
        if (MarshintineSmokeworks.isWorkshop(flatHere)) {   /* v0.1.177 load, feed or empty a smokehouse or bloomery */
            MarshintineSmokeworks.use(flatHere, MarshintineStorage.chestKey(x, y, z), new MarshintineSmokeworks.Hand() {
                public int held() { return menu.invIds[selectedSlot]; }
                public int heldCount() { return menu.invCounts[selectedSlot]; }
                public void take(int n) { if (creative) return; menu.invCounts[selectedSlot] -= n; if (menu.invCounts[selectedSlot] <= 0) { menu.invCounts[selectedSlot] = 0; menu.invIds[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; } }
                public void give(int id, int n) { menu.giveOrDrop(id, n); }
                public void say(String s) { chat.addMessage(s); }
            });
            SoundEngine.playBlock(flatHere, false); swingTimer = 1f; return true;
        }
        if (flatDef != null && (flatDef.shape() == MarshintineFlatBlocks.SHAPE_DOOR || flatDef.shape() == MarshintineFlatBlocks.SHAPE_TRAPDOOR)) {
            if (!flatDef.handOpen()) { chat.addMessage("THIS IRON-FRAMED " + (flatDef.shape() == MarshintineFlatBlocks.SHAPE_DOOR ? "DOOR" : "TRAPDOOR") + " ONLY MOVES WITH A MARSHDUST SIGNAL"); return true; }
            int m = chunkWorld.getMeta(x, y, z);
            if (flatDef.shape() == MarshintineFlatBlocks.SHAPE_TRAPDOOR) chunkWorld.setMeta(x, y, z, m ^ MarshintineBlockStates.TRAP_OPEN);
            else {
                chunkWorld.setMeta(x, y, z, m ^ MarshintineBlockStates.DOOR_OPEN);
                int py = (m & MarshintineBlockStates.DOOR_TOP) != 0 ? y - 1 : y + 1;
                if (chunkWorld.getFlatIfLoaded(x, py, z) == flatHere) chunkWorld.setMeta(x, py, z, chunkWorld.getMeta(x, py, z) ^ MarshintineBlockStates.DOOR_OPEN);
            }
            SoundEngine.playBlock(flatHere, false); swingTimer = 1f; return true;
        }
        if (id == MarshintineNewBlocks.TRAPDOOR) {
            int m = chunkWorld.getMeta(x, y, z);
            chunkWorld.setMeta(x, y, z, m ^ MarshintineBlockStates.TRAP_OPEN);
            SoundEngine.playBlock(PLANKS, false); return true;
        }
        if (id == MarshintineNewBlocks.SLATE_DOOR) {
            int held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] : 0;
            if (held == MarshintineStates114.TREASURY_KEY) {   // v0.1.14: a Treasury Key turns any heavy slate door, both halves
                boolean open = MarshintineStates114.turnKey(chunkWorld, x, y, z);
                SoundEngine.playBlock(STONE, false);
                chat.addMessage(open ? "THE TREASURY KEY TURNS. THE SLATE DOOR GRINDS OPEN" : "THE SLATE DOOR GRINDS SHUT");
                return true;
            }
            chat.addMessage("A HEAVY SLATE DOOR ONLY MOVES WITH A MARSHDUST SIGNAL (OR A TREASURY KEY)"); return true;
        }
        return false;
    }

    /** Places v0.1.6 blocks that need a state from the face clicked and the way the player looks. */
    boolean placeLogic(int held) {
        if (placeBlock == null || targetBlock == null || menu.invCounts[selectedSlot] <= 0) return false;
        if ((held & 0xFFFF) == MarshintineStaging.STAGING) return MarshintineStaging.place(this);
        if (MarshintineIndustry.owns(held & 0xFFFF)) return MarshintineIndustry.place(this, held & 0xFFFF);   /* v0.1.222 an axle along the face clicked, the rest facing you */   /* v0.1.218 Timber Staging: its reach, and quick towers */
        MarshintineItemRegistry.ItemDef def = MarshintineItemRegistry.get(held);
        int block = def != null && def.block ? def.placeableBlockId : 0;
        int flatPlace = 0;   /* v0.1.172: a flattened door or trapdoor places as its carrier does (facing, two halves), then keeps its own id */
        if (MarshintineFlatBlocks.isFlat(block)) {
            int fs = MarshintineFlatBlocks.shape(block);
            if (fs != MarshintineFlatBlocks.SHAPE_DOOR && fs != MarshintineFlatBlocks.SHAPE_TRAPDOOR && !MarshintineSmokeworks.isWorkshop(block) && !MarshintinePottery.isModel(block) && !MarshintineBottles.isModel(block) && block != MarshintineDrying.RACK && !MarshintineLarder.isModel(block)) return false;   /* v0.1.177 workshops turn to you */   /* v0.1.170 other flattened blocks place as plain blocks (their low byte must never pass for a legacy id) */
            flatPlace = block; block = MarshintineFlatBlocks.carrier(block);
        }
        int bx = placeBlock[0], by = placeBlock[1], bz = placeBlock[2];
        int dx = targetBlock[0] - bx, dy = targetBlock[1] - by, dz = targetBlock[2] - bz;
        int facing = MarshintineBlockStates.facingFromYaw(yaw);
        int meta;
        switch (block) {
            case MarshintineNewBlocks.MARSHDUST_WIRE, MarshintineNewBlocks.PRESSURE_PLATE, MarshintineNewBlocks.MARSHDUST_REPEATER -> {
                if (!MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(bx, by - 1, bz))) return true;   // needs solid ground
                meta = block == MarshintineNewBlocks.MARSHDUST_REPEATER ? MarshintineBlockStates.repeater(facing, 1, false) : def.placeMeta;
            }
            case MarshintineTorches.TORCH -> {   /* v0.1.149: on the floor, or hung on the wall clicked; never on a ceiling */
                int mt = MarshintineTorches.mountFor(dx, dy, dz);
                if (mt < 0) return true;
                if (mt == 0 && !MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(bx, by - 1, bz))) return true;   // needs something solid to stand on
                if (mt != 0 && !MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]))) return true;   // and a solid wall to hang on
                meta = mt | (def.placeMeta & 0xF0);   /* v0.1.161 a coloured torch keeps its colour */
            }
            case MarshintineNewBlocks.MARSHDUST_TORCH, MarshintineNewBlocks.BUTTON -> {
                if (dy > 0 && block == MarshintineNewBlocks.MARSHDUST_TORCH) return true;      // torches don't hang from ceilings
                if (dy > 0) return true;
                meta = MarshintineBlockStates.mountFor(dx, dy, dz) | def.placeMeta;
            }
            case MarshintineNewBlocks.SLATE_DOOR -> {
                if (by + 1 >= InfiniteChunkWorld.MAX_Y || chunkWorld.getBlock(bx, by + 1, bz) != AIR || collidesBoxAt(bx, by + 1, bz)) return true;
                meta = facing << 2;
            }
            case MarshintineNewBlocks.TRAPDOOR -> {
                int hinge = dy == 0 ? (dz < 0 ? 0 : dx > 0 ? 1 : dz > 0 ? 2 : 3) : facing;
                meta = hinge | (dy > 0 ? MarshintineBlockStates.TRAP_TOP : 0);
            }
            case MarshintineNewBlocks.LILY_PAD -> {
                meta = def.placeMeta != 0 ? MarshintineDecor.placeState(block, def.placeMeta, facing, dx, dy, dz) : worldRng.nextInt(4);   // v0.1.13 frames and racks
            }
            default -> {
                if (flatPlace != 0 && (MarshintineSmokeworks.isWorkshop(flatPlace) || MarshintinePottery.isModel(flatPlace) || MarshintineBottles.isModel(flatPlace) || flatPlace == MarshintineDrying.RACK || MarshintineLarder.isModel(flatPlace))) { meta = MarshintineKilns.placeMeta(yaw) | (flatPlace == MarshintineLarder.PLATE ? MarshintineLarder.REAL_PLATE : 0); break; }   /* v0.1.180 a jug's spout turns from you too */   /* v0.1.177 its front turns to you */
                if ((block & 0xFF) == MarshintineKilns.KILN) { meta = MarshintineKilns.placeMeta(yaw); break; }
                if ((block & 0xFF) == MarshintineChests.CHEST) { meta = MarshintineChests.place(chestCells, bx, by, bz, yaw); break; }   /* v0.1.165 front to you; joins a chest beside it */   /* v0.1.164 the kiln's mouth turns to you */
                if (block == MarshintineStates114.STONE_HOST && (def.placeMeta == MarshintinePumpkins.S_CARVED || def.placeMeta == MarshintinePumpkins.S_JACK)) { meta = MarshintinePumpkins.placeState(def.placeMeta, yaw); break; }   // v0.1.71: the face turns to you
                if (block == MarshintineDecor.SHAPE_HOST && def.placeMeta == MarshintineDecor.SHAPE_BANNER_FOOT) {   /* v0.1.153 a banner: on a wall when a side was clicked, standing on top of a block; never on a ceiling */
                    if (dy > 0) return true;
                    if (dy == 0 && !MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2])) && !MarshintineConnectShapes.isFence(chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]))) return true;   /* v0.1.154 or on a fence post, as a flag */
                    meta = dy == 0 ? MarshintineDecor.SHAPE_WALL_BANNER : MarshintineDecor.SHAPE_BANNER_FOOT; break;
                }
                if (block == MarshintineDecor.SHAPE_HOST && def.placeMeta == MarshintineDecor.SHAPE_LOOM) { meta = MarshintineDecor.SHAPE_LOOM + (facing & 3); break; }   /* v0.1.153 the loom faces you */
                if (block == MarshintineDecor.SHAPE_HOST && def.placeMeta == MarshintineDecor.SHAPE_SMITHING) { meta = MarshintineDecor.SHAPE_SMITHING + (facing & 3); break; }   /* v0.1.154 */
                if (block == MarshintineDecor.SHAPE_HOST && (def.placeMeta == MarshintineMasonry.S_MASON_BENCH || def.placeMeta == MarshintineMasonry.S_JOINER_BENCH)) { meta = def.placeMeta + (facing & 3); break; }   /* v0.1.160 the benches face you */
                if (block == MarshintineStates114.STONE_HOST && MarshintineBees.turnsToPlayer(def.placeMeta)) { meta = MarshintineBees.placeState(def.placeMeta, yaw); break; }   /* v0.1.150 a hive's mouth turns to you */
                meta = machines.placeMeta(block, def.placeMeta, dx, dy, dz, bx, by, bz);   // v0.1.7 rails and machines
                if (meta == Integer.MIN_VALUE) return false;
                if (block == MarshintineNewBlocks.RAIL && !MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(bx, by - 1, bz))) return true;
            }
        }
        if (by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y || collidesBoxAt(bx, by, bz)) return true;
        byte here = chunkWorld.getBlock(bx, by, bz);
        if (here != AIR && !MarshintineBlockProps.isReplaceableVegetation(here)) return true;
        if (!MarshintineStates114.canStay(block, meta, MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(bx, by - 1, bz)), MarshintineMeshBuilder.isCutOccluder(chunkWorld.getBlockIfLoaded(bx, by + 1, bz)))) return true;   // v0.1.14 flowers, crystals, leaf litter need support
        boolean stand = block == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_STAND_FOOT;   // v0.1.13 armor stands are 2 tall
        boolean banner = block == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_BANNER_FOOT;   /* v0.1.153 a standing banner is 2 tall */
        if (banner && (by + 1 >= InfiniteChunkWorld.MAX_Y || chunkWorld.getBlock(bx, by + 1, bz) != AIR || collidesBoxAt(bx, by + 1, bz))) return true;
        boolean way = block == MarshintineStates114.STONE_HOST && meta == MarshintineWaystations.S_BASE;   /* v0.1.146 waystations are 2 tall */
        if (way && (by + 1 >= InfiniteChunkWorld.MAX_Y || chunkWorld.getBlock(bx, by + 1, bz) != AIR || collidesBoxAt(bx, by + 1, bz))) return true;
        if (stand && (by + 1 >= InfiniteChunkWorld.MAX_Y || chunkWorld.getBlock(bx, by + 1, bz) != AIR || collidesBoxAt(bx, by + 1, bz))) return true;
        chunkWorld.setBlock(bx, by, bz, flatPlace != 0 ? flatPlace : block, meta);
        if (stand) { chunkWorld.setBlock(bx, by + 1, bz, block, MarshintineDecor.SHAPE_STAND_TOP); display.placeStand(bx, by, bz, yaw); }
        if (banner) chunkWorld.setBlock(bx, by + 1, bz, block, MarshintineDecor.SHAPE_BANNER_TOP);
        if (banner || (block == MarshintineNewBlocks.STANDING_STONE && meta == MarshintineDecor.SHAPE_WALL_BANNER)) display.placeBanner(bx, by, bz, menu.invTags[selectedSlot], !banner, yaw, dx, dz); if (!banner && dy == 0 && MarshintineConnectShapes.isFence(chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]))) { int[] bv = display.data.get(MarshintineDisplay.key('b', bx, by, bz)); if (bv != null) bv[2] = 2; }   /* v0.1.154 a flag flying from the post */
        if (way) { chunkWorld.setBlock(bx, by + 1, bz, block, MarshintineWaystations.S_TOP); MarshintineWaystations.placed(this, bx, by, bz); }
        if (block == MarshintineStates114.STONE_HOST && MarshintineBees.isHome(meta)) MarshintineBees.placed(this, bx, by, bz, meta, menu.invTags[selectedSlot]);
        if (block == MarshintineStates114.CLUSTER_HOST && MarshintineLamps.isCustom(meta)) MarshintineLamps.placed(this, bx, by, bz, menu.invTags[selectedSlot]);   /* v0.1.151 a Dyeable Candle keeps its colour */   /* v0.1.150 a carried colony moves in */
        if (block == MarshintineNewBlocks.SLATE_DOOR) chunkWorld.setBlock(bx, by + 1, bz, flatPlace != 0 ? flatPlace : block, meta | MarshintineBlockStates.DOOR_TOP);
        if (block == MarshintineNewBlocks.RAIL) MarshintineRails.reshapeAround(machines.railWorld, bx, by, bz);
        net.sendBlock(bx, by, bz, flatPlace != 0 ? flatPlace : block);
        fireBlockEvent("block_placed", flatPlace != 0 ? flatPlace : block, bx, by, bz, -1);
        SoundEngine.playBlock(block == MarshintineNewBlocks.SLATE_DOOR ? STONE : (byte) block, false); swingTimer = 1f;
        consumeHeld();
        return true;
    }

    // ------------------------------------------------------------------------------------------
    // v0.1.6 Phase C: game modes, creative flight and catalog, armour, shields and the harpoon
    // ------------------------------------------------------------------------------------------

    boolean creative = false, flying = false, blocking = false;
    /** Game mode the realm being created will start in (set on the Create Realm screen). */
    static boolean newRealmCreative = false;
    /** v0.1.169: the realm being created is Single Life (one life, then Explorer). */
    static boolean newRealmSingleLife = false;
    /** v0.1.169: the "Highlands remember you" screen after a Single Life ends. */
    float rememberTimer = 0f; String[] rememberLines;
    /** v0.1.20: the world type of the next new realm (CREATE NEW REALM, or --preset from MarshLauncher). */
    static int newRealmPreset = MarshintinePresets.DEFAULT;
    int worldGameMode = 0;
    private float jumpTapTimer = 0f, armorRemainder = 0f;
    private boolean jumpWasDown = false, rightWasDown = false;
    final java.util.List<MarshintineCombatGear.Harpoon> harpoons = new java.util.ArrayList<>();

    /** v0.1.70 Spectator: no collision, always flying, touches nothing (see MarshintineSpectator). */
    /** v0.1.132: the camera is under water this frame (music and the land's sound go dull). */
    volatile boolean eyeSubmerged;
    /** v0.1.169: Explorer mode (a spectator who stays solid; see MarshintineSpectator.EXPLORER). */
    boolean explorer = false;
    boolean spectator = false; int spectatorSpeed = MarshintineSpectator.DEFAULT_SPEED; float spectatorToast = 0f;

    /** 0 Survival, 1 Creative, 3 Spectator (the number saved with the player and the realm). */
    int gameMode() { return explorer ? MarshintineSpectator.EXPLORER : spectator ? MarshintineSpectator.SPECTATOR : creative ? MarshintineSpectator.CREATIVE : MarshintineSpectator.SURVIVAL; }

    void setGameMode(int mode) {
        mode = MarshintineSpectator.clampMode(mode);
        boolean was = spectator;
        explorer = mode == MarshintineSpectator.EXPLORER;
        spectator = mode == MarshintineSpectator.SPECTATOR || explorer;
        applyCreative(mode != MarshintineSpectator.SURVIVAL);
        if (explorer) { MarshintineDeathCairn.clear(menu); menu.returnAllGridItems(); MarshintineDeathCairn.clear(menu); }   /* v0.1.169 an Explorer carries nothing */
        if (spectator) {
            flying = true; vx = vy = vz = 0; peakFallY = py; blocking = false; breakProgress = 0f;
            if (riding != null) riding = null;
            if (piloting != null) piloting = null;
            spectatorToast = 2.5f;
        } else if (was) {
            flying = creative;
            peakFallY = py; vy = 0;
            freeFromBlocks();   // leaving Spectator inside rock would suffocate you: rise to the nearest open space
        }
    }

    void setGameMode(boolean c) { setGameMode(c ? MarshintineSpectator.CREATIVE : MarshintineSpectator.SURVIVAL); }

    /** Lifts the player straight up to the first spot where they fit (up to 96 blocks); stays put if there is none. */
    void freeFromBlocks() {
        if (!collidesBox(px, py, pz)) return;
        double fy = Math.floor(py);
        for (int up = 1; up <= 96 && fy + up < InfiniteChunkWorld.MAX_Y - 2; up++) if (!collidesBox(px, fy + up, pz)) { py = fy + up; return; }
    }

    private void applyCreative(boolean c) {
        creative = c;
        if (!c) flying = false;
        if (c) { playerHealth = ToolAttributeSystem.maxPlayerHealth; hungerState.reset(); playerHunger = hungerState.hunger; playerAir = 20; }
    }

    /** Space pressed twice within 0.3 s toggles flight in Creative. */
    void updateFlightToggle(boolean jmp, float dt) {
        jumpTapTimer = Math.max(0f, jumpTapTimer - dt);
        if (jmp && !jumpWasDown) {
            if ((creative || (menu != null && MarshintineEloyion.wingsOn(menu.armorIds))) && !spectator && jumpTapTimer > 0f) { flying = !flying; jumpTapTimer = 0f; if (flying) vy = 0; }   /* v0.1.110: or with the Eloyion Wings on */
            else jumpTapTimer = 0.3f;
        }
        jumpWasDown = jmp;
        if (!MarshintineEloyion.mayFly(creative, spectator, menu == null ? null : menu.armorIds)) flying = false;   /* v0.1.110: take the wings off and you fall */
        if (spectator) flying = true;   // v0.1.70: a spectator never lands
    }

    /** Damage from a mob, an arrow or a blast: the shield blocks frontal hits, then armour takes its share. */
    void hurtPlayerBy(float dmg, String cause, double fromX, double fromZ) {
        if (creative || dmg <= 0) return;
        dmg *= veil.damageMult() * MarshintineBaubles.hitScale();   // v0.1.9 the Cairn's Ward; v0.1.112 the Warding Amulet and Rowan Charms
        int held = menu.invIds[selectedSlot];
        if (blocking && MarshintineCombatGear.isShield(held) && !MarshintineToolWear.brokenAt(selectedSlot) && MarshintineCombatGear.inFront(px, pz, yaw, fromX, fromZ)) {
            dmg *= 1f - MarshintineCombatGear.blockFraction(held);
            SoundEngine.playBlock(held == MarshintineCombatGear.IRON_SHIELD ? STONE : PLANKS, false);
            ToolAttributeSystem.damageTool(selectedSlot, held);
        }
        float left = MarshintineCombatGear.reduce(dmg, MarshintineCombatGear.points(menu.armorIds)) * MarshintineEnchants.protectionScale(menu.armorTags) + armorRemainder;   // v0.1.92 Protection
        int whole = (int) Math.floor(left);
        armorRemainder = left - whole;
        if (whole > 0) hurtPlayer(whole, cause);
    }

    void openCatalog() {
        menu.catalog.open();
        menu.screen = BetaMenuSystem.Screen.CATALOG; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }

    /** v0.1.25: the Void Terminal's screen. */
    void openVoidTerminal() {
        MarshintineVoidNet.open();
        menu.screen = BetaMenuSystem.Screen.VOID_TERMINAL; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }
    void closeVoidTerminal() {
        menu.screen = BetaMenuSystem.Screen.IN_GAME; cursorLocked = true;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true;
    }

    void closeCatalog() {
        menu.cursorId = 0; menu.cursorCount = 0; menu.cursorTag = 0;
        menu.screen = BetaMenuSystem.Screen.IN_GAME; cursorLocked = true;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true;
    }

    /** Right-click with armour (equip), a shield (raise while held) or the harpoon (throw). Called every frame. */
    boolean combatRightClick(boolean rightDown) {
        int held = menu.invIds[selectedSlot];
        boolean pressed = rightDown && !rightWasDown;
        rightWasDown = rightDown;
        blocking = rightDown && MarshintineCombatGear.isShield(held) && menu.invCounts[selectedSlot] > 0;
        if (!pressed || menu.invCounts[selectedSlot] <= 0) return blocking;
        int slot = MarshintineCombatGear.slotOf(held);
        if (slot >= 0) {
            if (!MarshintineCurses.canRemove(menu.armorIds, menu.armorTags, slot)) { chat.addMessage("THE CURSE OF BINDING HOLDS YOUR " + new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"}[slot] + " ON"); MarshintineScripting.fire("curse_bound", java.util.Map.of()); return true; }   /* v0.1.152 */
            int old = menu.armorIds[slot], oldTag = menu.armorTags[slot];
            menu.armorIds[slot] = held; menu.armorTags[slot] = menu.invTags[selectedSlot];   /* v0.1.152 fix: the tags (enchantments, curses, colour) go with the pieces */
            MarshintineCurses.equipped(slot);
            if (old != 0) { menu.invIds[selectedSlot] = old; menu.invTags[selectedSlot] = oldTag; } else { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; menu.invTags[selectedSlot] = 0; }
            SoundEngine.playBlock(WOOL, false); swingTimer = 1f;
            return true;
        }
        if (held == MarshintineCombatGear.SEA_HARPOON) {
            double yR = Math.toRadians(yaw), pR = Math.toRadians(pitch), s = MarshintineCombatGear.THROW_SPEED;
            double dx = Math.sin(yR) * Math.cos(pR), dy = -Math.sin(pR), dz = -Math.cos(yR) * Math.cos(pR);
            MarshintineCombatGear.Harpoon hp = new MarshintineCombatGear.Harpoon(px + dx * 0.6, py + eyeHeight() - 0.1, pz + dz * 0.6, dx * s, dy * s, dz * s);
            hp.durability = 1;
            harpoons.add(hp);
            if (!creative) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
            SoundEngine.playSplash(); swingTimer = 1f;
            return true;
        }
        return blocking;
    }

    /** Thrown harpoons: hit the first mob in their path, then lie where they stop until picked up. */
    void tickHarpoons(float dt) {
        for (java.util.Iterator<MarshintineCombatGear.Harpoon> it = harpoons.iterator(); it.hasNext(); ) {
            MarshintineCombatGear.Harpoon hp = it.next();
            if (!hp.stuck) {
                MarshintineCombatGear.step(hp, chunkWorld, dt);
                for (MobEntity m : new java.util.ArrayList<>(mobs)) {
                    if (Math.abs(m.x - hp.x) < 0.7 && Math.abs(m.z - hp.z) < 0.7 && hp.y > m.y - 0.2 && hp.y < m.y + 1.8) {
                        damageMob(m, 8f, true); hp.stuck = true; hp.vx = hp.vy = hp.vz = 0; break;
                    }
                }
            }
            if (hp.stuck || hp.age > 20f) {
                drops.add(new ItemDrop(MarshintineCombatGear.SEA_HARPOON, hp.x, hp.y + 0.2, hp.z));
                it.remove();
            }
        }
    }

    /** Armour bar: 10 small shields above the hearts, each one 2 points. */
    void drawArmorBar(int startX, int y) {
        float pts = MarshintineCombatGear.points(menu.armorIds);
        if (pts <= 0 || creative) return;
        glDisable(GL_TEXTURE_2D);
        for (int i = 0; i < 10; i++) {
            float v = pts - i * 2;
            int x = startX + i * 17;
            glColor4f(0.20f, 0.18f, 0.24f, 0.85f);
            glBegin(GL_QUADS); glVertex2f(x + 2, y + 1); glVertex2f(x + 14, y + 1); glVertex2f(x + 14, y + 10); glVertex2f(x + 2, y + 10); glEnd();
            glBegin(GL_TRIANGLES); glVertex2f(x + 2, y + 10); glVertex2f(x + 14, y + 10); glVertex2f(x + 8, y + 15); glEnd();
            if (v <= 0) continue;
            float right = v >= 2 ? 13 : 8;
            glColor4f(0.80f, 0.82f, 0.88f, 1f);
            glBegin(GL_QUADS); glVertex2f(x + 3, y + 2); glVertex2f(x + right, y + 2); glVertex2f(x + right, y + 10); glVertex2f(x + 3, y + 10); glEnd();
            glBegin(GL_TRIANGLES); glVertex2f(x + 3, y + 10); glVertex2f(x + right, y + 10); glVertex2f(x + 8, y + 14); glEnd();
        }
        glColor4f(1f, 1f, 1f, 1f); glEnable(GL_TEXTURE_2D);
    }

    // ------------------------------------------------------------------------------------------
    // v0.1.6 Phase D: hostile creatures, venom arrows and poison
    // ------------------------------------------------------------------------------------------

    static boolean isOre(int id) { return id == 83 || id == 84 || id == 169 || id == 7 || id == 236 || id == 96; }

    float lastExhaustion = 0f;   /* v0.1.169 */
    float hostileSpawnTimer = 0f, poisonTimer = 0f, poisonTick = 0f, sunBurnTimer = 0f;
    /** Flying venom arrows: {x, y, z, vx, vy, vz, fromX, fromZ, age}. */
    final java.util.List<double[]> venomArrows = new java.util.ArrayList<>();
    public static final int HOSTILE_CAP = 14;

    void tickHostiles(float dt) {
        float day = (float) Math.max(0, Math.min(1, 0.5 + Math.cos(worldTime * Math.PI * 2.0) * 0.9));
        MarshintineHostiles.daylight = day;
        MarshintineHostiles.playerYaw = yaw; MarshintineHostiles.playerPitch = pitch; MarshintineHostiles.playerEyeY = py + eyeHeight();
        MarshintineHostiles.playerSneaking = GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK);
        MarshintineHostiles.playerMoving = Math.hypot(vx, vz) > 0.5;
        { int held = spectator ? 0 : menu.invIds[selectedSlot] & 0xFFFF; MarshintineMonsterMinds.playerCarriesLight = held > 0 && (MarshintineHollowBelow.heldLight(held) != null || MarshintineDynamicLights.itemLight(held) != null); }   /* v0.1.250 cave dwellers see a light in hand */
        MarshintineHostiles.raining = weather.current == WeatherSystem.Weather.RAIN;
        MarshintineMinds.snowing = weather.current == WeatherSystem.Weather.SNOW;   /* v0.1.257 */
        MarshintineHostiles.playerCreative = creative;
        MarshintineHostiles.now += dt;
        MarshintineDelta.playerPlants = MarshintineDelta.carriesPlants(menu.invIds) || MarshintineShrines.blessed(MarshintineShrines.MORAG);   // v0.1.75: the Mist-Mother's children MarshintineDelta.haar = MarshintineAtmosphere.haar;   // v0.1.72
        // sunlight, rain and water
        sunBurnTimer += dt;
        boolean burnTick = sunBurnTimer >= 1f;
        if (burnTick) sunBurnTimer = 0f;
        {   // v0.1.79: rifts tear open on dark nights under the open sky
            boolean riftNight = Math.cos(worldTime * Math.PI * 2.0) < -0.35;
            boolean ok = MarshintineVoidRifts.allowed(riftNight, veil.dimension == MarshintineMistyVeil.OVERWORLD, skyExposure > 0.5f, RbiScriptDatapackEngine.mobSpawning, GameOptions.effectiveDifficulty()) && !creative && !spectator;
            if (!MarshintineGameRules.current.is("doVoidRifts")) ok = false;   /* v0.1.169 rule */
            MarshintineVoidRifts.tick(dt, ok, px, py, pz, worldRng, riftWorld);
            for (MarshintineVoidRifts.Rift r : MarshintineVoidRifts.RIFTS) MarshintineParticles.WORLD.rift(r.x, r.y, r.z, dt, r.age);
        }
        {   // v0.1.83: Gloomrays wheel round the Abyssal Spires
            MarshintineGloomrays.lanternHeld = (menu.invIds[selectedSlot] & 0xFFFF) == MarshintineGloomrays.ABYSS_LANTERN;
            boolean ok = MarshintineGloomrays.allowed(veil.dimension, py, MarshintineAbyss.active(), RbiScriptDatapackEngine.mobSpawning, GameOptions.effectiveDifficulty()) && !creative && !spectator;
            if (!MarshintineGameRules.current.is("doAmbientCreatures")) ok = false;   /* v0.1.169 rule */
            MarshintineGloomrays.tick(dt, ok, chunkWorld.seed(), px, py, pz, worldRng, riftWorld);
            for (double[] s : MarshintineRootmother.SUMMONS) riftWorld.spawn(MarshintineGloomrays.GLOOMRAY, s[0], s[1], s[2]);   // v0.1.88: the Rootmother's Gloomrays
            MarshintineRootmother.SUMMONS.clear();
            MarshintineLanternMoths.heartHeld = (menu.invIds[selectedSlot] & 0xFFFF) == MarshintineAbyss.ROOTHEART;   // v0.1.86: Lantern Moths round the roothearts
            boolean moths = MarshintineLanternMoths.allowed(veil.dimension, MarshintineAbyss.rootsOn(), RbiScriptDatapackEngine.mobSpawning) && !spectator;
            MarshintineLanternMoths.tick(dt, moths && MarshintineGameRules.current.is("doAmbientCreatures"), chunkWorld.seed(), px, py, pz, worldRng, riftWorld);
            MarshintineBees.tick(this, dt);   /* v0.1.150 bees, hives and honey */
            MarshintineSkyCreatures.tick(dt, MarshintineSkyCreatures.allowed(veil.dimension, RbiScriptDatapackEngine.mobSpawning) && MarshintineGameRules.current.is("doAmbientCreatures") && !spectator, GameOptions.effectiveDifficulty() > 0 && !creative, chunkWorld.seed(), px, py, pz, worldRng, riftWorld);   /* v0.1.99 the Sky's creatures */
            { String tw = MarshintineBattleTowers.tick(dt, veil.dimension == MarshintineSky.SKY && MarshintineGameRules.current.is("doBattleTowers") && !spectator && !creative && GameOptions.effectiveDifficulty() > 0, chunkWorld.seed(), px, py, pz, worldRng, riftWorld); if (tw != null) chat.addMessage(tw); }   /* v0.1.101 the Battle Towers wake */
        }
        if (burnTick) for (MobEntity m : new java.util.ArrayList<>(mobs)) if (m.smoulder > 0f) {   // v0.1.76: struck by a garnet sword
            m.smoulder = Math.max(0f, m.smoulder - 1f);
            MarshintineParticles.WORLD.campfire((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), 0.5f);
            damageMob(m, 1f, true);
        }
        for (MobEntity m : new java.util.ArrayList<>(mobs)) {
            if (!MarshintineHostiles.isHostile(m.kind)) continue;
            double d = Math.hypot(m.x - px, m.z - pz);
            if (d > 80 && m.name == null && !MarshintineLeads.keeps(m)) { if (m.kind == MarshintineBees.BEE) MarshintineBees.sendHome(m); mobs.remove(m); continue; }     // wandered off: gone (named ones stay; v0.1.150 a bee goes back into its hive)
            if (!burnTick) continue;
            boolean sky = MarshintineHostiles.skyAbove(chunkWorld, m.x, m.y, m.z);
            boolean wet = MarshintinePassiveMobs.wetAt(chunkWorld, m.x, m.y + 0.5, m.z);
            if (MarshintineHostiles.burnsInSun(m.kind) && sky && day > 0.6f && !wet && !MarshintineHostiles.raining) damageMob(m, 1f, false);
            if (m.kind == MarshintineVoidRifts.RIFTLING && MarshintineVoidRifts.fades(day)) { MarshintineParticles.WORLD.portal((int) Math.floor(m.x), (int) Math.floor(m.y), (int) Math.floor(m.z), true, 1f); mobs.remove(m); continue; }   // v0.1.79: gone at dawn
            if (m.kind == MarshintineDelta.FOG_WRAITH && MarshintineDelta.fades(MarshintineAtmosphere.haar, day)) { MarshintineParticles.WORLD.splash(m.x, m.y + 1, m.z, 8); mobs.remove(m); continue; }   // v0.1.72: gone with the fog
            if (m.kind == MarshintineHostiles.PALESKEER && (wet || (sky && MarshintineHostiles.raining))) {
                damageMob(m, 1f, false);
                if (mobs.contains(m)) MarshintineHostiles.teleportNear(m, chunkWorld, worldRng, m.x, m.y, m.z, 8 + worldRng.nextInt(8));
            }
        }
        // arrows the Draggs loosed this frame
        for (double[] a : MarshintineHostiles.pendingArrows) venomArrows.add(new double[]{a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], 0});
        MarshintineHostiles.pendingArrows.clear();
        for (java.util.Iterator<double[]> it = venomArrows.iterator(); it.hasNext(); ) {
            double[] a = it.next();
            a[8] += dt;
            a[4] -= MarshintineHostiles.ARROW_GRAVITY * dt;
            double nx = a[0] + a[3] * dt, ny = a[1] + a[4] * dt, nz = a[2] + a[5] * dt;
            if (Math.abs(nx - px) < 0.4 && Math.abs(nz - pz) < 0.4 && ny > py && ny < py + 1.8) {
                hurtPlayerBy(2f, MarshintineHostiles.deathCause(MarshintineHostiles.DRAGGS), a[6], a[7]);
                if (!creative && !(blocking && MarshintineCombatGear.isShield(menu.invIds[selectedSlot]) && MarshintineCombatGear.inFront(px, pz, yaw, a[6], a[7]))) poisonTimer = Math.max(poisonTimer, 5f);
                it.remove(); continue;
            }
            byte b = chunkWorld.getBlockIfLoaded((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz));
            if ((MarshintineBlockProps.hasCollision(b) && b != WATER) || a[8] > 6) { it.remove(); continue; }
            a[0] = nx; a[1] = ny; a[2] = nz;
        }
        // poison: hearts turn green and drain one at a time, never below one heart's half
        if (poisonTimer > 0f) {
            poisonTimer = Math.max(0f, poisonTimer - dt);
            poisonTick += dt;
            if (poisonTick >= 1.2f) { poisonTick = 0f; if (playerHealth > 1 && !creative) { playerHealth--; hurtFlash = 0.2f; } }
        } else poisonTick = 0f;
        // spawning
        hostileSpawnTimer += dt;
        if (hostileSpawnTimer < 1f) return;
        hostileSpawnTimer = 0f;
        if (GameOptions.effectiveDifficulty() == 0 || creative) return;   // Peaceful: none
        int near = 0;
        for (MobEntity m : mobs) if (MarshintineHostiles.isHostile(m.kind) && !MarshintineHostiles.isHarmless(m.kind) && Math.hypot(m.x - px, m.z - pz) < 64) near++;   // v0.1.87: moths don't fill the monsters' room
        if (near >= HOSTILE_CAP) return;
        if (veil.dimension == MarshintineMistyVeil.OVERWORLD && MarshintineDeepSpheres.near(activeRealmSeed, px, py, pz) != null) return;   // v0.1.63: the Kept Gardens keep the dark out
        if (veil.dimension == MarshintineMistyVeil.OVERWORLD && MarshintineUndercity.inVault(MarshintineUndercity.inside(activeRealmSeed, px, py, pz), px, pz)) return;
        if (veil.dimension == MarshintineNexusHub.NEXUS) return;   /* v0.1.138: the Nexus is a place of trade, not of monsters */   /* v0.1.136: nothing hunts under the false sun */
        trySpawnHostile(day);
    }

    /** v0.1.23: the Hollow piece that fits where the player is. */
    String hollowMusicTag() {
        for (MobEntity m : mobs) if (m.kind == MarshintineOldKeeps.WARDEN && Math.hypot(m.x - px, m.z - pz) < 48) return "warden";
        if (MarshintineHollowCathedral.onGrounds(activeRealmSeed, px, pz)) return "cathedral";   // v0.1.37
        for (MobEntity m : mobs) if (m.kind == MarshintineCapital.REGENT && Math.hypot(m.x - px, m.z - pz) < 48) return "regent";   // v0.1.52: the court plays while it fights
        if (MarshintineCapital.inCity(activeRealmSeed, px, pz)) return "capital";   // v0.1.52: Ardcraig's own waltz (v0.1.50 used the barrens piece)
        return switch (MarshintineHollowBiomes.biomeAt(activeRealmSeed, px, pz)) {
            case MarshintineHollowBiomes.SPOREWOOD -> "sporewood"; case MarshintineHollowBiomes.GLOOMCAP_FOREST -> "gloomcap";
            case MarshintineHollowBiomes.BONE_BARRENS, MarshintineHollowDepths.ASHEN_HUSH -> "barrens"; case MarshintineHollowBiomes.BASALT_SPIRES, MarshintineHollowDepths.CRYSTAL_SHELF -> "spires";
            case MarshintineHollowDepths.ROOTWOOD_HANG -> "sporewood"; case MarshintineHollowDepths.GLOWMIRE -> "gloomcap"; default -> "mouldfen";
        };
    }

    /** v0.1.23: Mould Crawlers on the isles' tops, Spore Drifters in the air above them. */
    void trySpawnHollow() {
        double a = worldRng.nextDouble() * Math.PI * 2, r = 14 + worldRng.nextDouble() * 22;
        int x = (int) Math.floor(px + Math.cos(a) * r), z = (int) Math.floor(pz + Math.sin(a) * r);
        if (!chunkWorld.isAreaLoaded(x, z, 1) || Math.hypot(x, z) < 12) return;   // the gate yard stays quiet
        int[] col = MarshintineHollowBiomes.column(activeRealmSeed, x, z);
        if (col == null) return;
        int y = col[1] + 1;
        if (chunkWorld.getBlockIfLoaded(x, y, z) != AIR && (chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF) != MarshintineStates114.FLOWER_HOST) return;
        boolean drifter = worldRng.nextInt(3) == 0;
        if (drifter) y += 2 + worldRng.nextInt(4);
        mobs.add(MarshintineHostiles.create(drifter ? MarshintineHollowBiomes.DRIFTER : MarshintineHollowBiomes.CRAWLER, x + 0.5, y, z + 0.5, worldRng));
    }

    void trySpawnHostile(float day) {
        if (veil.dimension == MarshintineOldKeeps.HOLLOW) { trySpawnHollow(); return; }   // v0.1.23
        if (MarshintineStratosphere.on(chunkWorld.settings()) && py > MarshintineStratosphere.CITADEL_MIN_Y - 80) { trySpawnGuardian(); return; }   // v0.1.19
        double a = worldRng.nextDouble() * Math.PI * 2, r = 24 + worldRng.nextDouble() * 20;
        int x = (int) Math.floor(px + Math.cos(a) * r), z = (int) Math.floor(pz + Math.sin(a) * r);
        if (!chunkWorld.isAreaLoaded(x, z, 1)) return;
        BiomeProvider.Biome b = BiomeProvider.getBiomeAt(activeRealmSeed, x, z);
        // pick a height: the surface, a cave pocket near the player's height, or open water
        int surf = chunkWorld.findSurfaceY(x, z);
        int y; boolean surface;
        if (worldRng.nextBoolean() || py > surf - 8) { y = surf + 1; surface = true; }
        else {
            y = Integer.MIN_VALUE; surface = false;
            for (int k = 0; k < 12 && y == Integer.MIN_VALUE; k++) {
                int ty = (int) Math.floor(py) + worldRng.nextInt(33) - 16;
                if (ty <= InfiniteChunkWorld.MIN_Y + 2 || ty >= surf - 3) continue;
                if (chunkWorld.getBlockIfLoaded(x, ty, z) == AIR && chunkWorld.getBlockIfLoaded(x, ty + 1, z) == AIR && MarshintineBlockProps.hasCollision(chunkWorld.getBlockIfLoaded(x, ty - 1, z))) y = ty;
            }
            if (y == Integer.MIN_VALUE) return;
        }
        byte at = chunkWorld.getBlockIfLoaded(x, y, z);
        boolean water = wet(at) && wet(chunkWorld.getBlockIfLoaded(x, y + 1, z));
        if (water) {   // Dreeks spawn near the sea floor
            y = surf + 1 + worldRng.nextInt(3);
            if (!wet(chunkWorld.getBlockIfLoaded(x, y, z))) return;
        } else if (at != AIR || chunkWorld.getBlockIfLoaded(x, y + 1, z) != AIR) return;
        if (!water && surface && MarshintineDelta.spawnHere(b, MarshintineAtmosphere.haar, worldRng) && Math.hypot(x + 0.5 - px, z + 0.5 - pz) >= 18) {   // v0.1.72: Fog Wraiths, day or night, while the fog lies
            int wraiths = 0; for (MobEntity m : mobs) if (m.kind == MarshintineDelta.FOG_WRAITH) wraiths++;
            if (wraiths < 5) mobs.add(MarshintineHostiles.create(MarshintineDelta.FOG_WRAITH, x + 0.5, y + 0.6, z + 0.5, worldRng));
            return;
        }
        int light = MarshintineHostiles.lightAt(chunkWorld, x, y, z, day);
        if (!water && light > (surface ? MarshintineBiomes174.spawnLight(b) : 7)) return;   // v0.1.74: the Badlands' scars keep the dark close, even by day
        if (water && day > 0.6f && y > InfiniteChunkWorld.SEA_LEVEL - 20) return;
        int kind = MarshintineHostiles.pickKind(b, y, surface && !MarshintineTerrainRenderer.hasRoofAbove(chunkWorld, x + 0.5, y + 1.5, z + 0.5), water, worldRng);
        if (kind < 0) return;
        if (kind == MarshintineHostiles.BOG_SLIME && surface && b != BiomeProvider.Biome.PEAT_BOG) return;
        if (Math.hypot(x + 0.5 - px, z + 0.5 - pz) < 20) return;
        mobs.add(MarshintineHostiles.create(kind, x + 0.5, y, z + 0.5, worldRng));
    }

    /** State of the block broken last (read before it turned to air), for drops that depend on it (v0.1.6). */
    int lastBrokenMeta = 0;
    /** v0.1.79: what the rifts may do to the world. */
    final MarshintineVoidRifts.World riftWorld = new MarshintineVoidRifts.World() {
        public int surfaceY(int x, int z) { return chunkWorld.isAreaLoaded(x, z, 0) ? chunkWorld.findSurfaceY(x, z) : -1; }
        public byte block(int x, int y, int z) { return chunkWorld.getBlockIfLoaded(x, y, z); }
        public void scar(int x, int y, int z) { chunkWorld.setBlock(x, y, z, (byte) MarshintineStates114.STONE_HOST); chunkWorld.setMeta(x, y, z, MarshintineVoidRifts.S_VOID_SCAR); net.sendBlock(x, y, z, MarshintineStates114.STONE_HOST); }
        public void spawn(int kind, double x, double y, double z) { mobs.add(MarshintineHostiles.create(kind, x, y, z, worldRng)); MarshintineParticles.WORLD.portal((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), true, 1f); }
        public int alive(int kind) { int n = 0; for (MobEntity m : mobs) if (m.kind == kind) n++; return n; }
        public void drop(int item, double x, double y, double z) { drops.add(new ItemDrop(item, x, y, z)); }
        public void say(String line) { chat.addMessage(line); SoundEngine.playChime(0.45, 0.8f); }
    };

    /** A heavy slate door is two blocks: breaking one half removes the other (v0.1.6). */
    void breakOtherDoorHalf(int id, int x, int y, int z) {
        if (id != MarshintineNewBlocks.SLATE_DOOR) return;
        for (int dy = -1; dy <= 1; dy += 2) if ((chunkWorld.getBlockIfLoaded(x, y + dy, z) & 0xFF) == MarshintineNewBlocks.SLATE_DOOR) chunkWorld.setBlock(x, y + dy, z, AIR);
    }

    /** The tool that broke the block being dropped (-1 = not a player's hand, e.g. explosions). */
    int breakingTool = -1;
    float loaderTimer = 0f;   /* v0.1.97 */
    float farmTimer = 0f, springTimer = 0f; boolean springToldOnce = false;

    /** v0.1.73: bathing in a hot spring (in water within three blocks of a vent) heals a point every two seconds. */
    void tickHotSprings(float dt) {
        boolean soaking = false;
        if (!spectator && wet(chunkWorld.getBlockIfLoaded((int) Math.floor(px), (int) Math.floor(py + 0.4), (int) Math.floor(pz))))
            for (int[] s : particleSources) if (s[0] == 5 && Math.abs(s[1] + 0.5 - px) < 3.5 && Math.abs(s[3] + 0.5 - pz) < 3.5 && py > s[2] && py < s[2] + 4) { soaking = true; break; }
        if (!soaking) { springTimer = 0f; return; }
        if (!springToldOnce) { springToldOnce = true; chat.addMessage("THE SPRING'S WARMTH SOAKS INTO YOU"); }
        springTimer += dt;
        if (springTimer >= MarshintineLopan.SPRING_HEAL_SECONDS) { springTimer = 0f; if (playerHealth < ToolAttributeSystem.maxPlayerHealth) playerHealth++; poisonTimer = Math.max(0f, poisonTimer - 2f); }
    }

    /**
     * v0.1.75: a coin laid in a shrine's offering bowl asks its god for a blessing (see MarshintineShrines); with an empty
     * hand the shrine tells you whose it is. True when something happened.
     */
    /** v0.1.88: a rootheart was broken: count it, warn as the roots stir, and on the ninth heart wake the Rootmother. */
    void rootheartBroken(int[] tb) {
        int before = MarshintineRootmother.broken();
        double[] rise = MarshintineRootmother.heartBroken(chunkWorld.seed(), tb[0], tb[1], tb[2], riftWorld.alive(MarshintineRootmother.MOTHER));
        int now = MarshintineRootmother.broken();
        if (MarshintineRootmother.motherDown()) return;
        if (now != before && now == MarshintineRootmother.HEARTS_TO_WAKE / 2) chat.addMessage("THE ROOTS TREMBLE AS THE HEART COMES AWAY");
        if (now != before && now == MarshintineRootmother.HEARTS_TO_WAKE) chat.addMessage("THE ROOTS STIR. TAKE ONE MORE HEART AND SOMETHING WILL ANSWER");
        if (rise != null) {
            riftWorld.spawn(MarshintineRootmother.MOTHER, rise[0], rise[1], rise[2]);
            chat.addMessage("THE ROOTS SHUDDER. SOMETHING VAST CLIMBS UP OUT OF THE DARK");
        }
    }

    /** v0.1.82: the abyssite pickaxe and shovel take the block above or below along (sneak to dig just one). */
    void abyssTunnel(int tool, int tid, int tmeta, int[] tb) {
        if (creative || spectator || !MarshintineAbyss.isTunnelTool(tool) || GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK)) return;
        int x = tb[0], y = tb[1] + MarshintineAbyss.partnerDy(tb[1], (int) Math.floor(py)), z = tb[2];
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y || !chunkWorld.isAreaLoaded(x, z, 0)) return;
        int pid = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF, pm = chunkWorld.getMeta(x, y, z);
        if (MarshintineWaterlogging.isWaterlogged(pid) || MarshintineVoidNet.protectedDrive(veil.blocks, x, y, z)) return;
        if (!MarshintineAbyss.takesAlong(tid, tmeta, pid, pm, isOre(pid)) || !MarshintineTools121.canHarvest(tool, pid, pm)) return;
        chunkWorld.setBlock(x, y, z, AIR); net.sendBlock(x, y, z, AIR);
        breakingTool = tool; spawnBlockDrops(pid, x, y, z, 1); fireBlockEvent("block_broken", pid, x, y, z, tool);
        MarshintineParticles.WORLD.blockBreak(x, y, z, 0x7A7470);
        MarshintineToolWear.useBreak(selectedSlot, tool, pid);   // v0.1.91: the second block wears the tool too
    }

    /** v0.1.80: sneak and use a Rift Shard to step back through to your Rift Anchor (the shard is spent). */
    boolean riftRecall() {
        if (spectator) return false;
        if ((menu.invIds[selectedSlot] & 0xFFFF) != MarshintineVoidRifts.RIFT_SHARD || !GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK)) return false;
        int[] a = MarshintineRiftcraft.anchor();
        if (a != null && a[3] == veil.dimension && chunkWorld.isAreaLoaded(a[0], a[2], 0)
                && ((chunkWorld.getBlockIfLoaded(a[0], a[1], a[2]) & 0xFF) != MarshintineStates114.STONE_HOST || chunkWorld.getMeta(a[0], a[1], a[2]) != MarshintineRiftcraft.S_ANCHOR)) {
            MarshintineRiftcraft.broken(a[0], a[1], a[2], a[3]); chat.addMessage("YOUR RIFT ANCHOR IS GONE"); return true;   // blown up, or taken some other way
        }
        String[] why = new String[1];
        boolean heart = false;
        for (int s = 0; s < menu.invIds.length && !heart; s++) heart = ((menu.invIds[s] & 0xFFFF) == MarshintineVoidRifts.VOID_HEART || (menu.invIds[s] & 0xFFFF) == MarshintineHeartsteel.TWINHEART) && menu.invCounts[s] > 0;   // v0.1.89: or the Twinheart   // v0.1.81
        double[] to = MarshintineRiftcraft.recallTo(veil.dimension, why, heart);
        if (to == null) { chat.addMessage(why[0]); return true; }
        if ((int) to[3] != veil.dimension && social.coop != null && (social.coop.hosting() || social.coop.connected())) { chat.addMessage("THE VOID HEART WON'T PULL YOU ACROSS THE WORLDS WHILE YOU ARE IN CO-OP"); return true; }   /* v0.1.121: like the gates; the shard is kept */
        MarshintineParticles.WORLD.portal((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz), true, 1f);
        consumeHeld();
        if ((int) to[3] != veil.dimension) {   // v0.1.81: the Void Heart carries you between worlds
            worldLifecycle.saveActiveRealm(); MarshintineSaveManager.flush();
            veil.switchDimension((int) to[3]);
            chat.addMessage("THE VOID HEART PULLS YOU ACROSS THE WORLDS");
        }
        px = to[0]; py = to[1]; pz = to[2]; vx = vy = vz = 0; peakFallY = py;
        MarshintineParticleFx.burst("marshintine:rift_recall", px, py + 1, pz);   /* v0.1.147 */
        MarshintineParticles.WORLD.portal((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz), true, 1f);
        SoundEngine.playChime(0.7, 0.9f); chat.addMessage("YOU STEP THROUGH TO YOUR RIFT ANCHOR"); swingTimer = 1f;
        return true;
    }

    boolean shrineRightClick() {
        if (spectator || targetBlock == null) return false;
        if ((chunkWorld.getBlockIfLoaded(targetBlock[0], targetBlock[1], targetBlock[2]) & 0xFF) != MarshintineStates114.STONE_HOST) return false;
        int god = MarshintineShrines.godOf(chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]));
        if (god < 0) return false;
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (!MarshintineShrines.isCoin(held)) {
            if (held != 0) return false;
            chat.addMessage("A SHRINE TO " + MarshintineShrines.TITLES[god] + ". LAY A COIN IN THE BOWL TO ASK A BLESSING"); swingTimer = 1f; return true;
        }
        boolean[] spent = new boolean[1];
        String msg = MarshintineShrines.offer(god, held, spent);
        if (spent[0]) consumeHeld();
        chat.addMessage(msg); SoundEngine.playChime(spent[0] ? 1.2 : 0.6, 0.7f); swingTimer = 1f;
        return true;
    }


    /**
     * v0.1.73: a Glass Vial dipped in a Fountain of Elders' water fills with Purified Water; drinking it heals you fully
     * and clears poison, and gives the vial back. True when something happened.
     */
    boolean lopanRightClick() {
        if (spectator) return false;
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (held == MarshintineLopan.PURIFIED_WATER) {
            playerHealth = ToolAttributeSystem.maxPlayerHealth; poisonTimer = 0f;
            consumeHeld(); if (!creative) menu.giveOrDrop(MarshintineLopan.GLASS_VIAL, 1);
            SoundEngine.playChime(1.4, 0.6f); chat.addMessage("PURIFIED WATER: YOU FEEL THE ELDERS' CALM"); swingTimer = 1f; return true;
        }
        if (held != MarshintineLopan.GLASS_VIAL) return false;
        double eyeY = py + eyeHeight(), yR = Math.toRadians(yaw), pR = Math.toRadians(pitch);
        double dx = Math.sin(yR) * Math.cos(pR), dy = -Math.sin(pR), dz = -Math.cos(yR) * Math.cos(pR);
        for (double t = 0.2; t <= 5.0; t += 0.1) {
            int bx = (int) Math.floor(px + dx * t), by = (int) Math.floor(eyeY + dy * t), bz = (int) Math.floor(pz + dz * t);
            if (MarshintineLopan.fountainWater(chunkWorld, bx, by, bz)) {
                consumeHeld(); menu.giveOrDrop(MarshintineLopan.PURIFIED_WATER, 1);
                SoundEngine.playSplash(); chat.addMessage("YOU FILL THE VIAL FROM THE FOUNTAIN OF ELDERS"); swingTimer = 1f; return true;
            }
            byte b = chunkWorld.getBlockIfLoaded(bx, by, bz);
            if (b != AIR && b != WATER) break;
        }
        return false;
    }

    /** v0.1.71: drops count of an item at the middle of a block. */
    void dropItem(int x, int y, int z, int item, int count) {
        for (int i = 0; i < count; i++) drops.add(new ItemDrop(item, x + 0.3 + worldRng.nextDouble() * 0.4, y + 0.4, z + 0.3 + worldRng.nextDouble() * 0.4));
    }

    /**
     * v0.1.71 the farm's right-click: carve a pumpkin with shears, till with a hoe, plant, bone meal, compost, or pick a
     * ripe crop by hand. True when something happened.
     */
    boolean farmRightClick() {
        if (targetBlock == null || spectator) return false;
        int x = targetBlock[0], y = targetBlock[1], z = targetBlock[2];
        int held = menu.invIds[selectedSlot] & 0xFFFF, id = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF, meta = chunkWorld.getMeta(x, y, z);
        if (held == SHEARS && MarshintinePumpkins.isPlainPumpkin(id, meta)) {
            chunkWorld.setMeta(x, y, z, MarshintinePumpkins.placeState(MarshintinePumpkins.S_CARVED, yaw));
            dropItem(x, y, z, MarshintinePumpkins.PUMPKIN_SEEDS, 4);
            if (!creative && ToolAttributeSystem.damageTool(selectedSlot, held)) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
            SoundEngine.playBlock(PLANKS, false); swingTimer = 1f; return true;
        }
        if (held == MarshintineFarm.BONE_MEAL && MarshintineFarm.boneMeal(chunkWorld, x, y, z, worldRng)) {
            consumeHeld(); MarshintineParticles.WORLD.splash(x + 0.5, y + 0.8, z + 0.5, 6); SoundEngine.playPop(); swingTimer = 1f; return true;
        }
        if (held == MarshintineIndustry.TUSHKAR && (id == MarshintineIndustry.PEAT_BLOCK || id == 1 || id == 2)) {   /* v0.1.271 cutting peat */
            int n = MarshintineIndustry.cutPeat(chunkWorld, x, y, z, worldRng);
            if (n <= 0) { chat.addMessage("A TUSHKAR CUTS PEAT: FIND A PEAT BOG AND USE IT ON THE PEAT"); return true; }
            if (net != null) net.sendBlock(x, y, z, 0);
            dropItem(x, y, z, MarshintineIndustry.PEAT_TURF, n); SoundEngine.playBlock(2, true); MarshintineParticles.WORLD.blockBreak(x, y, z, debrisColor(2));
            return true;
        }
        if (held == MarshintineIndustry.FULL_CAN && MarshintineFarm.waterBed(chunkWorld, x, y, z) > 0) {   /* v0.1.260 a splash from the can */
            if (!creative) menu.invIds[selectedSlot] = MarshintineIndustry.WATERING_CAN;
            MarshintineParticles.WORLD.splash(x + 0.5, y + 1.0, z + 0.5, 12); SoundEngine.playPop(); swingTimer = 1f; return true;
        }
        if (held == MarshintineFarm.COMPOST && MarshintineFarm.compost(chunkWorld, x, y, z)) {
            consumeHeld(); SoundEngine.playBlock(DIRT, false); chat.addMessage("THE SOIL IS RICH NOW: CROPS GROW FASTER AND GIVE MORE"); swingTimer = 1f; return true;
        }
        { int gb = MarshintineSkyFarm.pick(chunkWorld, x, y, z, worldRng); if (gb > 0) { dropItem(x, y, z, MarshintineSkyFarm.GLOW_BERRIES, gb * MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng)); SoundEngine.playPop(); swingTimer = 1f; return true; } }   /* v0.1.109 glowvines */
        if (held == MarshintineSkyFarm.GLOW_BERRIES && y > py + 1.4 && MarshintineSkyFarm.hang(chunkWorld, x, y, z)) { consumeHeld(); SoundEngine.playBlock(GRASS, false); swingTimer = 1f; return true; }   /* held up to a ceiling: a new vine */
        java.util.List<int[]> picked = MarshintineFarm.handPick(chunkWorld, x, y, z, worldRng, season());
        if (picked != null) { int hv = MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng); for (int[] s : picked) dropItem(x, y, z, s[0], s[1] * hv); SoundEngine.playPop(); swingTimer = 1f; return true; }
        { java.util.List<int[]> lp = MarshintineLarder.handPick(chunkWorld, x, y, z, worldRng); if (lp != null) { int hv = MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng); for (int[] s : lp) dropItem(x, y, z, s[0], s[1] * hv); net.sendBlock(x, y, z, chunkWorld.getFlatIfLoaded(x, y, z)); SoundEngine.playPop(); swingTimer = 1f; return true; } }   /* v0.1.185 kail and Glowbells picked by hand */
        if (MarshintineLarder.kindForSeed(held) >= 0 && MarshintineLarder.plant(chunkWorld, x, y, z, held) >= 0) {   /* v0.1.185 oats, kail, leeks and Glowbells */
            net.sendBlock(x, y + 1, z, chunkWorld.getFlatIfLoaded(x, y + 1, z)); consumeHeld(); SoundEngine.playBlock(GRASS, false); swingTimer = 1f; return true;
        }
        if (MarshintineFarm.kindForItem(held) >= 0 && MarshintineFarm.plant(chunkWorld, x, y, z, held) >= 0) {
            consumeHeld(); SoundEngine.playBlock(GRASS, false); swingTimer = 1f; return true;
        }
        if (MarshintineFarm.till(chunkWorld, x, y, z, held)) {
            SoundEngine.playBlock(DIRT, false);
            if (!creative && ToolAttributeSystem.damageTool(selectedSlot, held)) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
            swingTimer = 1f; return true;
        }
        return false;
    }
    /** v0.1.185 the Larder: the cooking pot, plates and food set down (before eating, so a dish in hand is set down or served). */
    boolean larderRightClick() {
        if (targetBlock == null || spectator) return false;
        int x = targetBlock[0], y = targetBlock[1], z = targetBlock[2];
        int flat = chunkWorld.getFlatIfLoaded(x, y, z), held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] & 0xFFFF : 0;
        boolean sneak = windowHandle != 0 && GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK);
        String key = MarshintineStorage.chestKey(x, y, z);
        if (MarshintineCommandCores.owns(flat)) {   /* v0.1.197 a Command Core: only a creative player with cheats on may open it */
            if (MarshintineCommandCores.mayUse(creative)) { openCoreEditor(x, y, z, flat); return true; }
            chat.addMessage("ONLY A CREATIVE PLAYER WITH CHEATS ON CAN USE A COMMAND CORE"); return true;
        }
        if (MarshintineLanterns.isLantern(flat) && held == 0) {   /* v0.1.195 a lantern: change its glow, or (sneaking) hang it up / stand it down */
            int m = chunkWorld.getMeta(x, y, z);
            m = sneak ? m ^ MarshintineLanterns.HANGING : MarshintineLanterns.withColour(m, MarshintineLanterns.colour(m) + 1);
            feat(sneak ? (MarshintineLanterns.hanging(m) ? "lantern_hung" : "lantern_stood") : "lantern_recoloured");   /* v0.1.200 Feats */
            chunkWorld.setMeta(x, y, z, m); net.sendBlock(x, y, z, flat); SoundEngine.playBlock(PLANKS, false); swingTimer = 1f; return true;
        }
        if (MarshintineHome.seat(flat) && held == 0 && chairSeat == null && riding == null && piloting == null && !sneak) {   /* v0.1.191 sit down */
            chairSeat = new int[]{x, y, z}; feat("sat_down"); swingTimer = 0f; chat.addMessage("SNEAK TO STAND UP"); return true;
        }
        if (flat == MarshintineCozy.KETTLE) {   /* v0.1.188 the Copper Kettle */
            boolean heated = MarshintineLarder.heatsBelow(chunkWorld, x, y, z);
            int[] got = new int[1]; String[] msg = new String[1];
            int r = MarshintineCozy.use(key, held, heated, got, msg);
            if ((r & 1) != 0) consumeHeld();
            if ((r & 2) != 0 && got[0] != 0) menu.giveOrDrop(got[0], 1);
            if (msg[0] != null) chat.addMessage(msg[0]);
            if (r != 0) { chunkWorld.setMeta(x, y, z, (chunkWorld.getMeta(x, y, z) & 3) | MarshintineLarder.stateBits(key)); SoundEngine.playBlock(WATER, false); swingTimer = 1f; }
            return r != 0 || held == 0 || msg[0] != null;
        }
        if (flat == MarshintineLarder.POT) {
            boolean heated = MarshintineLarder.heatsBelow(chunkWorld, x, y, z);
            int[] got = new int[1]; String[] msg = new String[1];
            int r = MarshintineLarder.usePot(key, held, heated, got, msg);
            if (r == 1 || r == 3) consumeHeld();
            if (r >= 2) menu.giveOrDrop(got[0], 1);
            if (msg[0] != null) chat.addMessage(msg[0]);
            if (r != 0) { chunkWorld.setMeta(x, y, z, (chunkWorld.getMeta(x, y, z) & 3) | MarshintineLarder.stateBits(key)); SoundEngine.playBlock(r == 1 ? WATER : PLANKS, false); swingTimer = 1f; }
            return r != 0 || held == 0 || msg[0] != null;
        }
        if (flat == MarshintineLarder.PLATE) {
            int on = MarshintineLarder.servedAt(key), m = chunkWorld.getMeta(x, y, z);
            boolean realPlate = (m & MarshintineLarder.REAL_PLATE) != 0;
            if (on == 0) {
                if (held != 0 && MarshintineLarder.servable(held)) { MarshintineLarder.serve(key, held); consumeHeld(); chunkWorld.setMeta(x, y, z, (m & 0x83) | MarshintineLarder.stateBits(key)); SoundEngine.playBlock(168, false); swingTimer = 1f; return true; }
                return false;
            }
            if (held != 0) return false;
            if (!sneak && !hungerState.wantsFood()) { chat.addMessage("YOU'RE FULL"); return true; }
            MarshintineLarder.unserve(key);
            if (sneak) menu.giveOrDrop(on, 1);
            else { eatFood(on); if (MarshintineLarder.inBowl(on)) menu.giveOrDrop(150, 1); }
            if (realPlate) chunkWorld.setMeta(x, y, z, m & 0x83);
            else { chunkWorld.setBlock(x, y, z, 0); net.sendBlock(x, y, z, 0); }
            swingTimer = 1f; return true;
        }
        if (sneak && held != 0 && MarshintineLarder.servable(held) && placeBlock != null && placeBlock[1] == y + 1 && placeBlock[0] == x && placeBlock[2] == z
                && placeBlock[1] < InfiniteChunkWorld.MAX_Y && (chunkWorld.getBlockIfLoaded(x, y + 1, z) & 0xFF) == 0 && isSolid(chunkWorld.getBlock(x, y, z))) {   /* set it down on top of a block */
            String k2 = MarshintineStorage.chestKey(x, y + 1, z);
            MarshintineLarder.serve(k2, held);
            chunkWorld.setBlock(x, y + 1, z, MarshintineLarder.PLATE, MarshintineKilns.placeMeta(yaw) | MarshintineLarder.stateBits(k2));
            net.sendBlock(x, y + 1, z, MarshintineLarder.PLATE);
            consumeHeld(); SoundEngine.playBlock(168, false); swingTimer = 1f; return true;
        }
        return false;
    }
    /** Eats a food (from a plate) as if it were held: hunger, glow, and the scripting event. */
    void eatFood(int id) {
        hungerState.eat(MarshintineFood.hunger(id), MarshintineFood.saturation(id));
        playerHunger = hungerState.hunger;
        if (MarshintineLarder.glows(id)) veil.alchemy.active.merge(0, MarshintineLarder.GLOW_SECONDS, Math::max);
        SoundEngine.playBlock(GRASS, false);
        java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
        ev.put("item", id); ev.put("key", MarshintineItemRegistry.get(id) != null ? MarshintineItemRegistry.get(id).key : String.valueOf(id));
        ev.put("hunger", hungerState.hunger); ev.put("saturation", (double) hungerState.saturation);
        MarshintineScripting.fire("food_eaten", ev);
    }
    void spawnBlockDrops(int id, int x, int y, int z, int fortune) {
        int flatWas = id > 255 && MarshintineFlatBlocks.isFlat(id) ? id : MarshintineFlatBlocks.takeReplaced(x, y, z, id);   /* v0.1.170 a flattened block drops itself, however it was broken */
        if (flatWas != 0) id = MarshintineFlatBlocks.mineAs(flatWas);   /* v0.1.171: the harvest rule of the block it digs like */
        if (creative) { if (MarshintineSigns.isSign(id)) signs.remove(x, y, z); return; }   // Creative breaking drops nothing
        if (breakingTool >= 0 && !MarshintineTools121.canHarvest(breakingTool, id, lastBrokenMeta)) { breakingTool = -1; return; }   // v0.1.21 harvest tiers
        if (flatWas != 0 && MarshintineWoods.isLeaves(flatWas) && menu.invIds[selectedSlot] != 79) {   /* v0.1.178 the woods' leaves drop saplings, sticks and berries (shears keep the leaves) */
            breakingTool = -1;
            for (int[] d : MarshintineWoods.leafDrops(flatWas, worldRng)) dropItem(x, y, z, d[0], d[1]);
            return;
        }
        if (MarshintineLarder.isCrop(flatWas)) {   /* v0.1.185 a crop gives its harvest when ripe, its seed back when not */
            breakingTool = -1;
            int soil = y - 1 >= InfiniteChunkWorld.MIN_Y ? chunkWorld.getMeta(x, y - 1, z) : 0;
            for (int[] d : MarshintineLarder.drops(flatWas, MarshintineFarm.isFarmland(chunkWorld.getBlockIfLoaded(x, y - 1, z), soil) && MarshintineFarm.isRich(soil), worldRng)) dropItem(x, y, z, d[0], d[1] * (MarshintineLarder.ripe(flatWas) ? MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng) : 1));
            return;
        }
        if (flatWas == MarshintineLarder.PLATE && (lastBrokenMeta & MarshintineLarder.REAL_PLATE) == 0) { breakingTool = -1; return; }   /* v0.1.185 food set down without a plate drops only itself (spilled by the glue) */
        if (flatWas == 0 && (id & 0xFF) == MarshintineLarder.LICHEN_ID && MarshintineLarder.lichenBulb(worldRng)) dropItem(x, y, z, MarshintineLarder.GLOWBELL_BULB, 1);   /* v0.1.185 */
        if (flatWas == 0 && (id & 0xFF) == HEATHER_FERN && veil.dimension == MarshintineMistyVeil.OVERWORLD) { int sd = MarshintineLarder.fernSeed(worldRng); if (sd != 0) dropItem(x, y, z, sd, 1); }   /* v0.1.185 wild oats, kail and leeks */
        if (flatWas == MarshintineBottles.SHALE && worldRng.nextInt(3) == 0) dropItem(x, y, z, MarshintineBottles.SALT, 1);   /* v0.1.181 sea salt from the shale */
        if (flatWas != 0) { breakingTool = -1; drops.add(new ItemDrop(flatWas, x + 0.5, y + 0.4, z + 0.5)); return; }
        int digTool = breakingTool;   // v0.1.76: a hot garnet tool smelts what it digs
        breakingTool = -1;
        if (MarshintineSigns.isSign(id)) signs.remove(x, y, z);   // v0.1.5: a broken sign forgets its text
        // wooden buttons and plates come back as their own items (v0.1.6)
        if ((id & 0xFF) == MarshintineNewBlocks.BUTTON && (lastBrokenMeta & MarshintineBlockStates.BTN_WOOD) != 0) { drops.add(new ItemDrop(256, x + 0.5, y + 0.4, z + 0.5)); return; }
        if ((id & 0xFF) == MarshintineNewBlocks.PRESSURE_PLATE && (lastBrokenMeta & MarshintineBlockStates.PLATE_WOOD) != 0) { drops.add(new ItemDrop(257, x + 0.5, y + 0.4, z + 0.5)); return; }
        if ((id & 0xFF) == MarshintineNewBlocks.SLATE_DOOR && (lastBrokenMeta & MarshintineBlockStates.DOOR_TOP) != 0) return;   // the lower half drops the door
        if (MarshintineFarm.isCrop(id, lastBrokenMeta)) {   // v0.1.71: a crop gives its harvest when ripe, its seed back when not
            int soil = y - 1 >= InfiniteChunkWorld.MIN_Y ? chunkWorld.getMeta(x, y - 1, z) : 0;
            for (int[] s : MarshintineFarm.drops(MarshintineFarm.kind(lastBrokenMeta), MarshintineFarm.age(lastBrokenMeta), MarshintineFarm.isFarmland(chunkWorld.getBlockIfLoaded(x, y - 1, z), soil) && MarshintineFarm.isRich(soil), season(), worldRng)) dropItem(x, y, z, s[0], s[1] * (MarshintineFarm.age(lastBrokenMeta) >= MarshintineFarm.RIPE ? MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng) : 1));   /* v0.1.110 the Harvester's set */
            return;
        }
        if ((id & 0xFF) == HEATHER_FERN && veil.dimension == MarshintineSky.SKY) { int r = worldRng.nextInt(20); if (r < 5) dropItem(x, y, z, r == 0 ? MarshintineSkyFarm.SKY_CARROT : MarshintineSkyFarm.BLOOM_SEEDS, MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng)); }   /* v0.1.109: the Sky's ferns hide bloom seeds, now and then a carrot */
        else if ((id & 0xFF) == HEATHER_FERN && worldRng.nextInt(6) == 0) dropItem(x, y, z, MarshintineFarm.BARLEY_SEEDS, MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng));   // v0.1.71: seeds in the grass
        if ((id & 0xFF) == 232 && worldRng.nextInt(5) == 0) dropItem(x, y, z, MarshintineSmokeworks.BOG_IRON, 1);   /* v0.1.177 bog iron in one turf of peat in five */
        int v17 = MarshintineMachinesGlue.dropFor(id & 0xFF, lastBrokenMeta);   // v0.1.7 rails, pistons, droppers, sensors, cages
        if (v17 >= 0) { if (v17 > 0) drops.add(new ItemDrop(v17, x + 0.5, y + 0.4, z + 0.5)); return; }
        int digTag = digTool >= 0 && digTool == menu.invIds[selectedSlot] ? menu.invTags[selectedSlot] : 0;   // v0.1.92 Silk Touch and Embertouch
        if (MarshintineEnchants.level(digTag, MarshintineEnchants.SILK_TOUCH) > 0) { int self = MarshintineEnchants.silkDrop(id); if (self > 0) { drops.add(new ItemDrop(self, x + 0.5, y + 0.4, z + 0.5)); return; } }
        boolean ember = MarshintineEnchants.level(digTag, MarshintineEnchants.EMBERTOUCH) > 0;
        java.util.List<int[]> stacks;
        String table = MarshintineLootEngine.blockTableFor(id);
        if (table != null) stacks = MarshintineLootEngine.roll(table, worldRng, MarshintineBiomeConfig.id(BiomeProvider.getBiomeAt(activeRealmSeed, x, z)));
        else {
            int d = MarshintineBlockData.dropId(id), n = MarshintineBlockData.rollDropCount(id, worldRng);
            stacks = d == 0 || n <= 0 ? java.util.List.of() : java.util.List.of(new int[]{d, n});
        }
        if (MarshintineBaa.richVein(activeRealmSeed, id & 0xFF, x, y, z)) stacks = MarshintineBaa.enrich(stacks);   // [[Baa Added Ideas]] rich veins
        for (int[] st : stacks) {
            if (st[0] <= 0 || MarshintineItemRegistry.get(st[0]) == null) continue;
            int n = Math.min(64, st[1] * Math.max(1, fortune)), dropId = MarshintineEmberForge.smelted(digTool, st[0]);
            if (MarshintineSkyRelics.harvest(MarshintineEnchants.level(digTag, MarshintineEnchants.SKYHARVEST), worldRng)) n = Math.min(64, n * 2);   /* v0.1.107 Skyharvest */
            if (ember && dropId == st[0]) dropId = MarshintineEnchants.emberSmelt(st[0]);
            if (dropId != st[0]) MarshintineParticles.WORLD.campfire(x, y, z, 0.4f);   // a puff of heat
            if (MarshintineRiftcraft.isPocketTool(digTool)) { menu.giveOrDrop(dropId, n); continue; }   // v0.1.80: straight into the pack
            for (int k = 0; k < n; k++) drops.add(new ItemDrop(dropId, x + 0.5, y + 0.4, z + 0.5));
        }
    }

    /** Sends a block event (block_broken / block_placed) to the RBIScript behaviour scripts. */
    void fireBlockEvent(String event, int id, int x, int y, int z, int tool) {
        if ("block_broken".equals(event)) MarshintineLeafDecay.blockBroken(chunkWorld, id, x, y, z, worldRng);   // v0.1.66: the tree's leaves fall
        if ((id & 0xFF) == MarshintineStates114.STONE_HOST) {   // v0.1.80: setting down or breaking a Rift Anchor
            if ("block_placed".equals(event) && chunkWorld.getMeta(x, y, z) == MarshintineRiftcraft.S_ANCHOR) { MarshintineRiftcraft.placed(x, y, z, veil.dimension); chat.addMessage("YOUR RIFT ANCHOR IS SET. SNEAK AND USE A RIFT SHARD TO RETURN TO IT"); }
            if ("block_broken".equals(event) && lastBrokenMeta == MarshintineRiftcraft.S_ANCHOR && MarshintineRiftcraft.broken(x, y, z, veil.dimension)) chat.addMessage("YOUR RIFT ANCHOR LETS GO");
        }
        MarshintineVoidNet.blockEvent(this, veil.blocks, event, id, x, y, z);   // v0.1.25 buses and drives
        if (!MarshintineScripting.available()) return;
        java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
        ev.put("id", id); ev.put("key", String.valueOf(MarshintineBlockData.key(id)));
        ev.put("x", x); ev.put("y", y); ev.put("z", z);
        int st = y >= InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y ? chunkWorld.getMeta(x, y, z) : 0, item = MarshintineDecor.dropFor(id, st);
        ev.put("state", st);   // v0.1.13: the block's state, and the v0.1.13 item it is (roofs, battlements, ...) when it is one
        MarshintineItemRegistry.ItemDef idf = item > 0 ? MarshintineItemRegistry.get(item) : null;
        ev.put("item_key", idf != null ? idf.key : "");   // always present, so scripts can compare it
        if (tool >= 0) { ev.put("tool", tool); MarshintineItemRegistry.ItemDef td = MarshintineItemRegistry.get(tool); ev.put("tool_key", td == null ? "hand" : td.key); }
        ev.put("biome", MarshintineBiomeConfig.id(BiomeProvider.getBiomeAt(activeRealmSeed, x, z)));
        MarshintineScripting.fire(event, ev);
    }

    private static int[] tileUv(int b, int fg) { return MarshintineAtlasMap.terrainTile(b & 0xFF, fg); }
    static int loadPngTexture(Path path) { int texId = glGenTextures(); glBindTexture(GL_TEXTURE_2D, texId); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE); try { BufferedImage img = ImageIO.read(path.toFile()); int w = img.getWidth(), h = img.getHeight(); int[] pixels = new int[w * h]; img.getRGB(0, 0, w, h, pixels, 0, w); if (path.getFileName() != null && path.getFileName().toString().equals("terrain_atlas.png")) { int[] items = null; int iw = 0, ih = 0; try { BufferedImage it = ImageIO.read(path.resolveSibling("items_atlas.png").toFile()); if (it != null) { iw = it.getWidth(); ih = it.getHeight(); items = new int[iw * ih]; it.getRGB(0, 0, iw, ih, items, 0, iw); } } catch (Exception ignoredItems) {} MarshintineTextureFixups.fixTerrain(pixels, w, h, items, iw, ih); pixels = MarshintineAtlasExt.extendTerrain(pixels, w, h); h = pixels.length / w; MarshintineHdTiles.enhance(pixels, w, h);   /* v0.1.206 the 16-pixel faces smoothed to match the rest */ MarshintineArtPack.applyTerrain(pixels, w, Paths.get("").toAbsolutePath());   /* v0.1.199 resource packs may replace any block picture (in memory only) */ MarshintineBetterLight.terrainPixels = pixels; MarshintineBetterLight.terrainW = w;   /* v0.1.148 texture light colours */   /* v0.1.13: 16 x 32 sheet in memory */ } else if (path.getFileName() != null && path.getFileName().toString().equals("items_atlas.png")) { int[][] terr = MarshintineTextureFixups.readSiblingTerrain(path); if (terr != null) MarshintineTextureFixups.fixItems(pixels, w, h, terr[0], terr[1][0], terr[1][1]); else MarshintineTextureFixups.fixItems(pixels, w, h); pixels = MarshintineAtlasExt.extendItems(pixels, w, h); h = pixels.length / w; MarshintineArtPack.applyItems(pixels, w, Paths.get("").toAbsolutePath());   /* v0.1.199 and any item picture */ } ByteBuffer buf = MemoryUtil.memAlloc(w * h * 4); for (int argb : pixels) buf.put((byte) ((argb >>> 16) & 0xFF)).put((byte) ((argb >>> 8) & 0xFF)).put((byte) (argb & 0xFF)).put((byte) ((argb >>> 24) & 0xFF)); buf.flip(); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf); MemoryUtil.memFree(buf); if (path.getFileName() != null && path.getFileName().toString().equals("terrain_atlas.png")) MarshintineMipmaps.upload(pixels, w, h);   /* v0.1.204 no more shimmering leaves */ } catch (Exception e) { ByteBuffer fb = MemoryUtil.memAlloc(4).put((byte) 244).put((byte) 114).put((byte) 182).put((byte) 255).flip(); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, fb); MemoryUtil.memFree(fb); } return texId; }

    /**
     * Buried camera (v0.1.5): with the eyes inside a solid block the whole view is covered by that block's own texture,
     * darkened, so nothing behind the walls can be seen.
     */
    private void drawBuriedOverlay(int w, int h) {
        if (buriedBlock == 0 || terrainTexId == 0) return;
        int[] uv = tileUv(buriedBlock, 1);
        float u0 = uv[0] / 16f, v0 = MarshintineAtlasMap.tv(uv[1]), t = 1f / 16f, tvv = MarshintineAtlasMap.ROW_V;
        float tiles = Math.max(1f, h / 128f), tx = tiles * w / (float) h;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId); glDisable(GL_BLEND);
        glColor4f(0.16f, 0.15f, 0.17f, 1f);
        glBegin(GL_QUADS);
        for (int iy = 0; iy < Math.ceil(tiles); iy++) for (int ix = 0; ix < Math.ceil(tx); ix++) {
            float x0 = ix * w / tx, y0 = iy * h / tiles, x1 = (ix + 1) * w / tx, y1 = (iy + 1) * h / tiles;
            glTexCoord2f(u0, v0); glVertex2f(x0, y0); glTexCoord2f(u0 + t, v0); glVertex2f(x1, y0);
            glTexCoord2f(u0 + t, v0 + tvv); glVertex2f(x1, y1); glTexCoord2f(u0, v0 + tvv); glVertex2f(x0, y1);
        }
        glEnd();
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** Widget tile, tinted; uFrac &lt; 1 draws only the right part of the tile (half drumsticks). */
    private void drawWidgetTileTinted(int col, int row, float x, float y, float w, float h, float uFrac, float r, float g, float b, float a) {
        if (widgetsTexId == 0) return;
        float u1 = (col + 1) / 16.0f, u0 = u1 - uFrac / 16.0f, v0 = row / 16.0f, v1 = (row + 1) / 16.0f;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, widgetsTexId); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(r, g, b, a);
        glBegin(GL_QUADS);
        glTexCoord2f(u0, v0); glVertex2f(x, y); glTexCoord2f(u1, v0); glVertex2f(x + w, y); glTexCoord2f(u1, v1); glVertex2f(x + w, y + h); glTexCoord2f(u0, v1); glVertex2f(x, y + h);
        glEnd();
        glColor4f(1f, 1f, 1f, 1f);
    }

    static final int BIRD_SPAWN_ONE_IN = 3;

    /**
     * Campfires (v0.1.5): slow cooking (cooked food pops off the fire; a fire that was broken drops its raw food),
     * and warmth: in snowy biomes at night or in snowfall the cold drains hunger faster unless a campfire is within 5
     * blocks.
     */
    void tickCampfires(float dt) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        campfires.tick(dt, p -> (chunkWorld.getBlockIfLoaded(p[0], p[1], p[2]) & 0xFF) == 72 || !chunkWorld.isAreaLoaded(p[0], p[2], 0), out);
        for (int[] o : out) { drops.add(new ItemDrop(o[3], o[0] + 0.5, o[1] + 0.7, o[2] + 0.5)); SoundEngine.playPop(); }
        double t = org.lwjgl.glfw.GLFW.glfwGetTime();
        java.util.List<MarshintineDynamicLights.Light> lights = new java.util.ArrayList<>();
        for (int[] f : nearFires) {   // flickering firelight for the terrain shader
            float flick = 0.78f + 0.12f * (float) Math.sin(t * 9.3 + f[0] * 1.7) + 0.07f * (float) Math.sin(t * 23.1 + f[2] * 2.9) + 0.03f * (float) Math.sin(t * 41.0);
            lights.add(new MarshintineDynamicLights.Light(f[0] + 0.5, f[1] + 0.6, f[2] + 0.5, 9, flick, MarshintineBetterLight.emitterRgb(72)));
        }
        { int[] hl = spectator ? null : MarshintineHollowBelow.heldLight(menu.invIds[selectedSlot] & 0xFFFF);   // v0.1.77: light in hand
          if (hl != null) lights.add(new MarshintineDynamicLights.Light(px, py + 1.2, pz, hl[0], hl[1] / 100f, MarshintineBetterLight.emitterRgb(95) /* the Hollow's glows: lichen green */)); }
        for (MarshintineVoidRifts.Rift r : MarshintineVoidRifts.RIFTS) lights.add(new MarshintineDynamicLights.Light(r.x + 0.5, r.y + 2.0, r.z + 0.5, 11, 0.85f, MarshintineDynamicLights.RIFT));   // v0.1.79: a rift glows
        for (ItemDrop d : drops) {   // v0.1.21: a dropped torch, lantern or lamp lights the ground around it
            int[] il = MarshintineDynamicLights.itemLight(d.blockId);
            if (il != null) lights.add(new MarshintineDynamicLights.Light(d.x, d.y + 0.3, d.z, il[0], il[1] / 100f, MarshintineBetterLight.emitterRgb(d.blockId & 0xFF)));   /* v0.1.148 in its own colour */
        }
        for (MobEntity m : mobs) {   // v0.1.21: glowing creatures
            if (m.kind == MarshintineStratosphere.WISP) lights.add(new MarshintineDynamicLights.Light(m.x, m.y + 0.6, m.z, 6, 0.6f, MarshintineDynamicLights.WISP));
            else if (m.kind == MarshintineHostiles.LOST_MINER) lights.add(new MarshintineDynamicLights.Light(m.x, m.y + 1.0, m.z, 5, 0.5f, MarshintineBetterLight.emitterRgb(82)));   /* a lantern */
        }
        MarshintineDynamicLights.pick(lights, px, py, pz, MarshintineTerrainRenderer.FIRES, MarshintineTerrainRenderer.FIRE_RGB);
        boolean night = Math.cos(worldTime * Math.PI * 2.0) < -0.2;
        boolean warm = MarshintineShrines.blessed(MarshintineShrines.AODH) || MarshintineCozy.warmLeft > 0;   // v0.1.75: Aodh of the Hearth (v0.1.188: or a cup of tea)
        for (int[] f : nearFires) if (Math.hypot(f[0] + 0.5 - px, f[2] + 0.5 - pz) <= MarshintineCampfires.WARM_RADIUS && Math.abs(f[1] - py) < 4) warm = true;
        chilled = !warm && veil.dimension == MarshintineMistyVeil.OVERWORLD && skyExposure > 0.25f && currentBiome != null && MarshintineCampfires.chilly(currentBiome, night, weather.current == WeatherSystem.Weather.SNOW) && !wet(chunkWorld.getBlock((int) Math.floor(px), (int) Math.floor(py + 0.5), (int) Math.floor(pz)));   // v0.1.29: overworld only (the Veil and the Hollow had its frost); v0.1.30: and only with some open sky (not deep in a cave)
        if (chilled) hungerState.addExhaustion(MarshintineCampfires.CHILL_EXHAUSTION_PER_S * dt);
    }

    /** Right-click on a campfire: put raw food on it (up to four), or say what cooks there. */
    boolean campfireRightClick(int x, int y, int z) {
        int held = menu.invIds[selectedSlot];
        if (menu.invCounts[selectedSlot] > 0 && MarshintineCampfires.cooked(held) != 0) {
            if (campfires.add(x, y, z, held)) { consumeHeld(); SoundEngine.playBlock(LOG, false); swingTimer = 1f; }
            else chat.addMessage("THE CAMPFIRE IS FULL - FOUR AT A TIME");
            return true;
        }
        chat.addMessage("CAMPFIRE: RAW MEAT, FISH, EGGS AND APPLES COOK HERE SLOWLY (4 AT A TIME)");
        return true;
    }

    /** Places a signpost (on top of a block) or a wall sign (on a side) from the held Timber Signpost, then opens the editor. */
    boolean signPlace() {
        if (menu.invIds[selectedSlot] != 73 || menu.invCounts[selectedSlot] <= 0 || placeBlock == null || targetBlock == null) return false;
        int bx = placeBlock[0], by = placeBlock[1], bz = placeBlock[2];
        if (by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y - 1 || chunkWorld.getBlock(bx, by, bz) != AIR) return true;
        int dx = targetBlock[0] - bx, dy = targetBlock[1] - by, dz = targetBlock[2] - bz;
        int id, facing;
        if (dy == 0 && (dx != 0 || dz != 0)) { id = MarshintineSigns.wallSignFor(dx, dz); facing = id - 221; }
        else { id = 73; double r = Math.toRadians(yaw); facing = (-Math.cos(r) > 0) ? 5 : 4; }   // read from where you stand
        chunkWorld.setBlock(bx, by, bz, (byte) id);
        consumeHeld(); SoundEngine.playBlock(PLANKS, false);
        openSignEditor(bx, by, bz, facing);
        return true;
    }

    void openSignEditor(int x, int y, int z, int facing) {
        signs.beginEdit(x, y, z, facing);
        menu.signs = signs;
        menu.screen = BetaMenuSystem.Screen.SIGN_UI; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }

    /** v0.1.197 Command Cores: open the editor (creative, cheats on), save on close, run on request, and the runner. */
    void openCoreEditor(int x, int y, int z, int kind) {
        if (menu.coreEditor == null) menu.coreEditor = new MarshintineCommandCores.Editor();
        menu.coreEditor.begin(MarshintineStorage.chestKey(x, y, z), kind, windowHandle); coreAt = new int[]{x, y, z};
        menu.screen = BetaMenuSystem.Screen.CORE_UI; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }
    int[] coreAt;
    void closeCoreEditor() {
        if (menu.coreEditor != null) menu.coreEditor.finish();
        menu.screen = BetaMenuSystem.Screen.IN_GAME; cursorLocked = true;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true;
    }
    void runCoreNow() {
        if (menu.coreEditor == null || menu.coreEditor.core == null || coreAt == null) return;
        MarshintineCommandCores.run(menu.coreEditor.core, coreAt[0], coreAt[1], coreAt[2], coreRunner);
    }
    final MarshintineCommandCores.Runner coreRunner = new MarshintineCommandCores.Runner() {
        public String command(String cmd) { return chat.runQuiet(cmd, "Command Core", commandHost()); }
        public String script(String code, int x, int y, int z) { return MarshintineRbisHost.runSnippet("core_" + x + "_" + y + "_" + z, code, x, y, z, 250); }
    };
    final MarshintineCommandCores.World coreWorld = new MarshintineCommandCores.World() {
        public int flat(int x, int y, int z) { return chunkWorld.getFlatIfLoaded(x, y, z); }
        public int meta(int x, int y, int z) { return chunkWorld.getMeta(x, y, z); }
        public boolean powered(int x, int y, int z) { return chunkWorld.logic != null && chunkWorld.logic.powerAt(x, y, z); }
        public int[] here(String key) { return keyHere(key); }
        public String key(int x, int y, int z) { return MarshintineStorage.chestKey(x, y, z); }
    };
    float coreTickTimer;

    void closeSignEditor() {
        signs.finishEdit();
        menu.screen = BetaMenuSystem.Screen.IN_GAME; cursorLocked = true;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true;
    }

    // ---- v0.1.17 particles ----------------------------------------------------------------------
    final java.util.List<int[]> particleSources = new java.util.ArrayList<>();   // {kind, x, y, z}: 0 torch, 1 kiln, 2 altar, 3 crystal
    final java.util.List<int[]> leafSources = new java.util.ArrayList<>();   /* v0.1.147 {block, x, y, z}: leaves with air under them */
    /** v0.1.147: a falling leaf's colour: the leaf block's own colour, tinted for the season (cherry blossom stays pink). */
    int leafColour(int block) {
        int c = debrisColors[block & 0xFF];
        if (block == 97) return c != 0 ? c : 0xF4B6CE;
        if (c == 0) c = 0x5FA048;
        float[] t = MarshintineMeshBuilder.seasonTint;
        if (t == null) return c;
        int r = Math.min(255, (int) (((c >> 16) & 255) * t[0])), g = Math.min(255, (int) (((c >> 8) & 255) * t[1])), b = Math.min(255, (int) ((c & 255) * t[2]));
        return (r << 16) | (g << 8) | b;
    }
    float particleScanTimer = 0f;
    int[] atlasPixels; int atlasW, atlasH; final int[] debrisColors = new int[256];

    /** v0.1.188 Cozy I: tall smoke from fires and stove pipes, a crackle when one is near, halos round lights, steam off kettles. */
    /** v0.1.200 Feats: a game event for the Compendium and for scripts (each one is told once a session). */
    final java.util.Set<String> featsTold = new java.util.HashSet<>();
    void feat(String event) { if (featsTold.add(event)) MarshintineScripting.fire(event, new java.util.LinkedHashMap<>()); }
    float featTimer;
    void cozyTick(MarshintineParticles P, float dt) {
        featTimer += dt;
        if (featTimer >= 1f) { featTimer = 0f;   /* once a second: the moments the Hearth & Home feats are about */
            if (MarshintineRainbow.strength() > 0.3f) feat("rainbow_seen");
            if (MarshintineRainAudio.roof > 0.5f && weather.current == WeatherSystem.Weather.RAIN) feat("rain_on_roof");
            if (MarshintineAmbience.dawn > 0.5f) feat("dawn_chorus");
            if (MarshintineCritters.count(MarshintineCritters.Kind.GLIMMER) >= 12) feat("glimmers_seen");
        }
        MarshintineCozy.HALOS.clear();
        double nearest = 99, wx = Math.sin(worldTime * 7.0) * 0.6, wz = Math.cos(worldTime * 5.0) * 0.4;
        for (int[] f : nearFires) {
            boolean stove = f.length >= 4;
            if (GameOptions.ambientParticles) MarshintineCozy.smoke(P, f[0], f[1], f[2], stove, dt, wx, wz);
            nearest = Math.min(nearest, Math.sqrt(Math.pow(f[0] + 0.5 - px, 2) + Math.pow(f[1] + 0.5 - py, 2) + Math.pow(f[2] + 0.5 - pz, 2)));
            MarshintineCozy.halo(f[0] + 0.5, f[1] + (stove ? 0.4 : 0.55), f[2] + 0.5, stove ? 1.5f : 2.0f, 0xFF9A48, 0.62f);
        }
        MarshintineCozy.crackle(nearest, dt);
        for (int[] s : particleSources) {
            if (s[0] == 0) { int b = chunkWorld.getBlockIfLoaded(s[1], s[2], s[3]) & 0xFF; double[] tp = b == MarshintineTorches.TORCH ? MarshintineTorches.tip(chunkWorld.getMeta(s[1], s[2], s[3])) : new double[]{0.5, 0.75, 0.5};
                MarshintineCozy.halo(s[1] + tp[0], s[2] + tp[1], s[3] + tp[2], 0.9f, b == MarshintineNewBlocks.MARSHDUST_TORCH ? 0xFF5A40 : 0xFFB070, 0.45f); }
            else if (s[0] == 8) { int cm = chunkWorld.getMeta(s[1], s[2], s[3]); if (MarshintineLamps.isCandleMeta(cm) && MarshintineLamps.lit(cm)) for (double[] f : MarshintineLamps.flames(cm)) MarshintineCozy.halo(s[1] + f[0], s[2] + f[1] + 0.04, s[3] + f[2], 0.5f, 0xFFC080, 0.42f); }
            else if (s[0] == 1) MarshintineCozy.halo(s[1] + 0.5, s[2] + 0.5, s[3] + 0.5, 1.1f, 0xFF8A40, 0.22f);
        }
        {   /* v0.1.189 Cozy II: glimmers, flutterbies and lamp moths */
            java.util.List<double[]> flames = new java.util.ArrayList<>();
            for (float[] h : MarshintineCozy.HALOS) flames.add(new double[]{h[0], h[1], h[2]});
            float daylight = (float) Math.cos(worldTime * Math.PI * 2.0);
            MarshintineCritters.tick(dt, new MarshintineCritters.Env() {
                public int block(int x, int y, int z) { return y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y ? 0 : chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; }
                public boolean solid(int x, int y, int z) { return y >= InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y && isSolid(chunkWorld.getBlockIfLoaded(x, y, z)); }
            }, px, py, pz, daylight, weather.current != WeatherSystem.Weather.CLEAR, season(), veil.dimension == MarshintineMistyVeil.OVERWORLD, GameOptions.littleLives, flames);
            MarshintineAmbience.dawn = daylight > -0.25f && daylight < 0.35f && Math.sin(worldTime * Math.PI * 2.0) < 0 ? 1f : 0f;
            MarshintineAmbience.winter = season() == MarshintineStratosphere.Season.WINTER;   /* v0.1.190 Cozy III */
            MarshintineAmbience.warmNight = daylight < -0.2f && !MarshintineAmbience.winter && weather.current == WeatherSystem.Weather.CLEAR;
            float roof = 0f;   /* v0.1.190: rain on the roof, when the block over your head is the top of the world here */
            if (weather.current == WeatherSystem.Weather.RAIN && veil.dimension == MarshintineMistyVeil.OVERWORLD) {
                int ex = (int) Math.floor(px), ey = (int) Math.floor(py + eyeHeight()), ez = (int) Math.floor(pz);
                for (int d = 1; d <= 10 && ey + d < InfiniteChunkWorld.MAX_Y; d++) if (isSolid(chunkWorld.getBlockIfLoaded(ex, ey + d, ez))) { int top = chunkWorld.highestBlockIfLoaded(ex, ez); if (top == Integer.MIN_VALUE || top <= ey + d) roof = MarshintineCozy.roofLevel(d); break; }
            }
            MarshintineRainAudio.roof = roof;
            MarshintineRainbow.tick(dt, weather.current == WeatherSystem.Weather.RAIN, MarshintineTerrainRenderer.sunY, veil.dimension == MarshintineMistyVeil.OVERWORLD);   /* v0.1.190 a rainbow after the rain */
        }
        for (String k : MarshintineCozy.keys()) {   // kettles: a wisp while it brews, a steady plume when ready
            MarshintineCozy.Kettle kt = MarshintineCozy.kettle(k); int[] at = keyHere(k);
            if (kt == null || at == null || Math.abs(at[0] - px) > 24 || Math.abs(at[2] - pz) > 24 || !GameOptions.ambientParticles) continue;
            boolean hot = MarshintineLarder.heatsBelow(chunkWorld, at[0], at[1], at[2]);
            float rate = kt.cups > 0 ? (hot ? 5f : 1.2f) : kt.water && kt.herb != 0 && hot ? 1.5f + 3f * kt.time / MarshintineCozy.BREW_SECONDS : 0f;
            if (rate > 0 && worldRng.nextFloat() < dt * rate) { double[] sp = MarshintineCozy.spoutTip(chunkWorld.getMeta(at[0], at[1], at[2]));
                double sink = (chunkWorld.getBlockIfLoaded(at[0], at[1] - 1, at[2]) & 0xFF) == 72 ? MarshintineLarder.ON_FIRE_DROP / 16.0 : 0;   /* sat down in a campfire */
                P.spawn(MarshintineParticles.Kind.SMOKE, at[0] + sp[0], at[1] + sp[1] - sink, at[2] + sp[2], sp[3] * 0.5 + (worldRng.nextFloat() - 0.5) * 0.1, 0.6, sp[4] * 0.5 + (worldRng.nextFloat() - 0.5) * 0.1, 0xF2F4F6, 0.55f, 1.4f); }
        }
    }

    /** Moves the particles on, lets nearby torches, kilns, altars, crystals, campfires, portals and the weather emit. */
    void particleTick(float dt) {
        MarshintineParticles P = MarshintineParticles.WORLD;
        P.update(dt, (x, y, z) -> { if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return false; int b = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; return b != 0 && b != WATER && !MarshintineAtlasMap.isCrossSprite(b); });
        particleScanTimer -= dt;
        if (particleScanTimer <= 0f) {
            particleScanTimer = 0.5f;
            particleSources.clear(); leafSources.clear();
            int cx = (int) Math.floor(px), cy = (int) Math.floor(py), cz = (int) Math.floor(pz);
            for (int x = cx - 12; x <= cx + 12; x++) for (int z = cz - 12; z <= cz + 12; z++) for (int y = cy - 6; y <= cy + 8; y++) {
                if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) continue;
                int b = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF;
                int kind = b == 13 || b == MarshintineNewBlocks.MARSHDUST_TORCH ? 0 : b == 8 ? 1 : b == 38 ? 2 : b == 48 ? 3 : -1;
                if (b == 13 && (chunkWorld.getMeta(x, y, z) & MarshintineLamps.BURNT) != 0) kind = -1;   /* v0.1.151 a burnt-out torch is cold */
                if (b == 48 && MarshintineLamps.isCandleMeta(chunkWorld.getMeta(x, y, z))) kind = MarshintineLamps.lit(chunkWorld.getMeta(x, y, z)) ? 8 : -1;   /* v0.1.151 candle flames */
                if (b == MarshintineStates114.STONE_HOST && veil.dimension == MarshintineOldKeeps.HOLLOW && chunkWorld.getMeta(x, y, z) == MarshintineHollowRuins.S_VENT) kind = 4;   // v0.1.24 ember vents
                if (b == MarshintineStates114.STONE_HOST && veil.dimension == MarshintineMistyVeil.OVERWORLD && chunkWorld.getMeta(x, y, z) == MarshintineLopan.S_VENT) kind = 5;   // v0.1.73 hot spring vents
                if (b == MarshintineStates114.STONE_HOST) { int mm = chunkWorld.getMeta(x, y, z); if (mm == MarshintineUndercity.S_LIVE_PORTAL) kind = 6; else if (mm == MarshintineWaystations.S_TOP_LIT) kind = 7; }   /* v0.1.147 live portals, woken waystations */
                if ((b == 5 || b == 97) && leafSources.size() < 64 && (chunkWorld.getBlockIfLoaded(x, y - 1, z) & 0xFF) == 0) leafSources.add(new int[]{b, x, y, z});   /* v0.1.147 falling leaves */
                if (kind >= 0 && particleSources.size() < 96) particleSources.add(new int[]{kind, x, y, z});
            }
        }
        if (GameOptions.ambientParticles) for (int[] s : particleSources) switch (s[0]) {
            case 0 -> { if ((chunkWorld.getBlockIfLoaded(s[1], s[2], s[3]) & 0xFF) == MarshintineTorches.TORCH) { double[] tp = MarshintineTorches.tip(chunkWorld.getMeta(s[1], s[2], s[3])); P.torchAt(s[1] + tp[0], s[2] + tp[1], s[3] + tp[2], dt); } else P.torch(s[1], s[2], s[3], dt); }   /* v0.1.149 the flame burns at the tip */
            case 1 -> P.kiln(s[1], s[2], s[3], dt);
            case 8 -> { int cm = chunkWorld.getMeta(s[1], s[2], s[3]); if (MarshintineLamps.isCandleMeta(cm) && MarshintineLamps.lit(cm)) for (double[] f : MarshintineLamps.flames(cm)) P.candleAt(s[1] + f[0], s[2] + f[1], s[3] + f[2], dt); }   /* v0.1.151 */
            case 2 -> MarshintineParticleFx.play(P, "marshintine:rune_altar", s[1] + 0.5, s[2] + 1.0, s[3] + 0.5, true, dt);   /* v0.1.147 glyphs drawn into the floating book */
            case 6 -> MarshintineParticleFx.play(P, "marshintine:nexus_portal", s[1] + 0.5, s[2], s[3] + 0.5, true, dt / 6f);   /* v0.1.147 (a live portal is about six blocks: share the rate) */
            case 7 -> MarshintineParticleFx.play(P, "marshintine:waystation", s[1] + 0.5, s[2] + 0.5, s[3] + 0.5, true, dt);   /* v0.1.147 */
            case 4 -> P.campfire(s[1], s[2], s[3], dt);   // v0.1.24 an ember vent breathes smoke and sparks
            case 5 -> P.steam(s[1], s[2], s[3], dt);   // v0.1.73 a hot spring steams
            default -> P.crystal(s[1], s[2], s[3], dt, 0xFFB8EE);
        }
        for (int[] f : nearFires) if (f.length < 4) P.campfire(f[0], f[1], f[2], dt);
        { long _pf = MarshintineProfiler.start(); cozyTick(P, dt); MarshintineProfiler.end("tick/cozy", _pf); }   /* v0.1.188 smoke columns, crackle, halos, kettle steam */
        MarshintineParticleFx.sync();   /* v0.1.147 data-driven styles and effects */
        if (GameOptions.ambientParticles) {   /* v0.1.147: the portals' own particles, and leaves falling */
            for (MarshintineMistyVeil.Portal p : veil.portals) {
                boolean sky = p.dim == MarshintineSkyGate.CODE + veil.dimension;
                if ((p.dim != veil.dimension && !sky) || Math.abs(p.cx() - px) > 40 || Math.abs(p.cz() - pz) > 40) continue;
                MarshintineParticleFx.play(P, sky ? "marshintine:sky_gate" : "marshintine:veil_portal", p.alongX ? p.x + 1.0 : p.x + 0.5, p.y, p.alongX ? p.z + 0.5 : p.z + 1.0, p.alongX, dt);
            }
            for (int[] g : veil.gates) {
                if (Math.abs(g[0] - px) > 48 || Math.abs(g[2] - pz) > 48) continue;
                if (g.length > 3 && g[3] != MarshintineGreatGate.RING) MarshintineParticleFx.play(P, "marshintine:great_gate", g[0] + 0.5, g[1] + 1, MarshintineGreatGate.plane(g) + 1.0, true, dt);
                else MarshintineParticleFx.play(P, "marshintine:void_gate", g[0] + 0.5, g[1] + 0.2, g[2] + 0.5, true, dt);
            }
            float leafRate = MarshintineParticleFx.leafRate(season());
            for (int[] l : leafSources) MarshintineParticleFx.leaves(P, l[1], l[2], l[3], leafColour(l[0]), l[0] == 97 ? leafRate * MarshintineCritters.PETAL_BOOST : leafRate, dt, l[0] == 97);   /* cherry blossom drops petals (v0.1.189: three times as many, a soft pink fall) */
        }
        if (veil.dimension == MarshintineOldKeeps.HOLLOW && GameOptions.ambientParticles) {   // v0.1.23: spores drifting through the Hollow's haze
            int rgb = MarshintineHollowBiomes.sporeColour(activeRealmSeed, px, pz), hb = MarshintineHollowBiomes.biomeAt(activeRealmSeed, px, pz);
            double rise = MarshintineHollowDepths.moteRise(hb), rate = MarshintineHollowDepths.moteRate(hb);   // v0.1.29: ash falls in the Ashen Hush
            for (int n = (int) Math.floor(dt * rate + worldRng.nextDouble()); n > 0; n--)
                P.spawn(MarshintineParticles.Kind.WISP, px + (worldRng.nextDouble() - 0.5) * 28, py + worldRng.nextDouble() * (rise < 0 ? 14 : 10) - (rise < 0 ? -2 : 3), pz + (worldRng.nextDouble() - 0.5) * 28,
                        (worldRng.nextDouble() - 0.5) * 0.3, rise + worldRng.nextDouble() * 0.12, (worldRng.nextDouble() - 0.5) * 0.3, rgb, 0.6f, 5f + (float) worldRng.nextDouble() * 3f);
        }
        for (MarshintineMistyVeil.Portal pt : veil.portals) if (pt.dim == veil.dimension && Math.abs(pt.x - px) < 24 && Math.abs(pt.z - pz) < 24) P.portal(pt.x, pt.y, pt.z, pt.alongX, dt);
        if (weather.current != WeatherSystem.Weather.CLEAR && veil.dimension != MarshintineOldKeeps.HOLLOW && chunkWorld.highestBlockIfLoaded((int) Math.floor(px), (int) Math.floor(pz)) <= py + 2)
            P.weather(px, py, pz, weather.current == WeatherSystem.Weather.SNOW, dt, 0);
    }

    /** v0.1.158: average colour of a block's top (face 0) or side (face 1) picture, for the far land. */
    int atlasColour(int id, int face) {
        if (face == 1) return debrisColor(id);
        if (atlasPixels == null) debrisColor(id);
        if (atlasPixels == null) return 0;
        int[] t = MarshintineAtlasMap.terrainTile(id & 0xFF, 0);
        int cell = atlasW / 16, rows = Math.max(1, atlasH / cell);
        if (t[1] >= rows) return 0;
        if (face >= 2 && face <= 5) {   /* v0.1.159: the texture's four brightness quarters (darkest first), for far-land speckle */
            java.util.List<Integer> px = new java.util.ArrayList<>();
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int p = atlasPixels[(t[1] * cell + y) * atlasW + t[0] * cell + x]; if ((p >>> 24) >= 128) px.add(p); }
            if (px.isEmpty()) return 0;
            px.sort(java.util.Comparator.comparingInt(p -> ((p >> 16) & 0xFF) * 3 + ((p >> 8) & 0xFF) * 6 + (p & 0xFF)));
            int q = face - 2, a = px.size() * q / 4, e = Math.max(a + 1, px.size() * (q + 1) / 4);
            long qr = 0, qg = 0, qb = 0;
            for (int i = a; i < e; i++) { int p = px.get(i); qr += (p >> 16) & 0xFF; qg += (p >> 8) & 0xFF; qb += p & 0xFF; }
            int m = e - a;
            return (int) (qr / m) << 16 | (int) (qg / m) << 8 | (int) (qb / m);
        }
        long r = 0, g = 0, b = 0, n = 0;
        for (int y = 0; y < cell; y += 2) for (int x = 0; x < cell; x += 2) {
            int p = atlasPixels[(t[1] * cell + y) * atlasW + t[0] * cell + x];
            if ((p >>> 24) < 128) continue;
            r += (p >> 16) & 0xFF; g += (p >> 8) & 0xFF; b += p & 0xFF; n++;
        }
        return n == 0 ? 0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** Average colour of a block's side picture in the terrain atlas as it is in memory (read once from the GPU, never written anywhere). */
    int debrisColor(int id) {
        id &= 0xFF;
        if (debrisColors[id] != 0) return debrisColors[id];
        try {
            if (atlasPixels == null && terrainTexId != 0) {
                glBindTexture(GL_TEXTURE_2D, terrainTexId);
                atlasW = glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH); atlasH = glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_HEIGHT);
                java.nio.ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(atlasW * atlasH * 4);
                glGetTexImage(GL_TEXTURE_2D, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
                atlasPixels = new int[atlasW * atlasH];
                for (int i = 0; i < atlasPixels.length; i++) atlasPixels[i] = ((buf.get(i * 4 + 3) & 0xFF) << 24) | ((buf.get(i * 4) & 0xFF) << 16) | ((buf.get(i * 4 + 1) & 0xFF) << 8) | (buf.get(i * 4 + 2) & 0xFF);
            }
            if (atlasPixels == null) return 0x8A7A68;
            int[] t = MarshintineAtlasMap.terrainTile(id, 1);
            int cell = atlasW / 16, rows = Math.max(1, atlasH / cell);
            if (t[1] >= rows) return debrisColors[id] = 0x8A7A68;
            long r = 0, g = 0, b = 0, n = 0;
            for (int y = 0; y < cell; y += 2) for (int x = 0; x < cell; x += 2) {
                int p = atlasPixels[(t[1] * cell + y) * atlasW + t[0] * cell + x];
                if ((p >>> 24) < 128) continue;
                r += (p >> 16) & 0xFF; g += (p >> 8) & 0xFF; b += p & 0xFF; n++;
            }
            int c = n == 0 ? 0x8A7A68 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
            return debrisColors[id] = c == 0 ? 0x010101 : c;
        } catch (RuntimeException e) { return 0x8A7A68; }
    }

    /** Food cooking on nearby campfires (their smoke and embers are particles since v0.1.17). */
    void renderCampfires(float time) {
        if (nearFires.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        for (int[] f : nearFires) {
            float[] c = campfires.contents(f[0], f[1], f[2]);
            if (c == null) continue;
            for (int i = 0; i < MarshintineCampfires.SLOTS; i++) {
                int id = (int) c[i * 2];
                if (id == 0) continue;
                double ox = (i % 2 == 0 ? 0.3 : 0.7), oz = (i < 2 ? 0.3 : 0.7);
                glPushMatrix(); glTranslated(f[0] + ox, f[1] + 0.42, f[2] + oz); glRotatef(90f, 1, 0, 0); glRotatef(i * 90f, 0, 0, 1); glScalef(0.24f, 0.24f, 0.24f);
                int[] uv = MarshintineAtlasMap.itemSlot(id);
                float doneness = Math.min(1f, c[i * 2 + 1] / MarshintineCampfires.COOK_SECONDS);
                ExtrudedItemMesh.drawExtrudedItem(itemsTexId, uv[0], uv[1], 1f - doneness * 0.35f);
                glPopMatrix();
            }
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /** Wolf packs, red deer, puffins and seals (v0.1.5); jellyfish come from {@link #spawnJellyfish}. */
    void spawnWildlife(double sx, double sz, int surf) {
        int bx = (int) Math.floor(sx), bz = (int) Math.floor(sz);
        BiomeProvider.Biome b = BiomeProvider.getBiomeAt(activeRealmSeed, bx, bz);
        long wildWolves = mobs.stream().filter(m -> m.kind == MarshintineWildlife.WOLF && !m.tamed).count();
        if ((b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND || b == BiomeProvider.Biome.SNOWY_WOODLAND) && wildWolves == 0 && worldRng.nextInt(2) == 0) {
            int n = 3 + worldRng.nextInt(3);
            for (int k = 0; k < n; k++) addOnGround(MarshintineWildlife.WOLF, sx + worldRng.nextDouble() * 4 - 2, sz + worldRng.nextDouble() * 4 - 2, surf, k == n - 1 && worldRng.nextBoolean());
            return;
        }
        if (b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND || b == BiomeProvider.Biome.WINDSWEPT_CRAGS || b == BiomeProvider.Biome.SILVER_BIRCH_GLADE) {   // v0.1.14: red deer in the birch glades
            int n = 2 + worldRng.nextInt(3);
            for (int k = 0; k < n; k++) { MobEntity d = addOnGround(MarshintineWildlife.DEER, sx + worldRng.nextDouble() * 5 - 2.5, sz + worldRng.nextDouble() * 5 - 2.5, surf, false); if (d != null && k == 0) d.stag = true; }
            return;
        }
        if (MarshintineLeads.spawnSteeds(this, sx, sz, surf, b, Math.cos(worldTime * Math.PI * 2.0) > -0.2, weather.current == WeatherSystem.Weather.RAIN)) return;   /* v0.1.202 rare: skeleton and bog garrons, most with a rider */
        if (MarshintineGoats.spawn(this, sx, sz, surf, b)) return;   /* v0.1.210 feral goats on the crags and peaks */
        if (MarshintineFauna.spawn(this, sx, sz, surf, b, Math.cos(worldTime * Math.PI * 2.0) > -0.2)) return;   /* v0.1.203 foxes, hares, wildcats, badgers and red squirrels */
        if (MarshintineLeads.grazes(b) && worldRng.nextInt(3) == 0) MarshintineLeads.spawnHerd(this, sx, sz, surf);   /* v0.1.201 garrons on the meadows, moors and lowlands */
    }

    float wolfPackTimer = 0f;

    /** v0.1.95: wolf packs roll on their own so herds of sheep and cattle no longer crowd them out. */
    void spawnWolfPacks(float dt) {
        wolfPackTimer -= dt;
        if (wolfPackTimer > 0f) return;
        wolfPackTimer = MarshintineWolfPacks.ROLL_SECONDS;
        if (!RbiScriptDatapackEngine.mobSpawning || chunkWorld == null || veil.dimension != 0) return;
        if (mobs.size() >= MarshintineWolfPacks.MAX_MOBS || worldRng.nextInt(MarshintineWolfPacks.ONE_IN) != 0) return;
        if (mobs.stream().filter(m -> m.kind == MarshintineWildlife.WOLF && !m.tamed).count() >= MarshintineWolfPacks.MAX_WILD) return;
        double ang = worldRng.nextDouble() * Math.PI * 2, d = 22 + worldRng.nextDouble() * 18;
        int bx = (int) Math.floor(px + Math.cos(ang) * d), bz = (int) Math.floor(pz + Math.sin(ang) * d);
        if (!chunkWorld.isAreaLoaded(bx, bz, 0)) return;
        if (!MarshintineWolfPacks.wolfBiome(BiomeProvider.getBiomeAt(activeRealmSeed, bx, bz))) return;
        int surf = chunkWorld.findSurfaceY(bx, bz);
        if (surf <= InfiniteChunkWorld.SEA_LEVEL - 4) return;
        if (!MarshintineWolfPacks.groundOk(chunkWorld.getBlockIfLoaded(bx, surf, bz) & 0xFF) || chunkWorld.getBlockIfLoaded(bx, surf + 1, bz) == WATER) return;
        int n = MarshintineWolfPacks.packSize(worldRng.nextInt(3));
        for (int k = 0; k < n; k++) addOnGround(MarshintineWildlife.WOLF, bx + 0.5 + worldRng.nextDouble() * 4 - 2, bz + 0.5 + worldRng.nextDouble() * 4 - 2, surf, k == n - 1 && worldRng.nextBoolean());
    }

    float shoreSpawnTimer = 0f;

    /** Puffins and seals on Snowy Shore and survival-island beaches. */
    void spawnShoreLife(float dt) {
        shoreSpawnTimer -= dt;
        if (shoreSpawnTimer > 0f) return;
        shoreSpawnTimer = 5f;
        if (mobs.size() >= 18 || mobs.stream().filter(m -> m.kind == MarshintineWildlife.PUFFIN || m.kind == MarshintineWildlife.SEAL).count() >= 8) return;
        double ang = worldRng.nextDouble() * Math.PI * 2, d = 18 + worldRng.nextDouble() * 16;
        int bx = (int) Math.floor(px + Math.cos(ang) * d), bz = (int) Math.floor(pz + Math.sin(ang) * d);
        if (!chunkWorld.isAreaLoaded(bx, bz, 0) || MarshintineTerrainGen.active == null) return;
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        MarshintineTerrainGen.column(activeRealmSeed, bx, bz, MarshintineTerrainGen.active, ci);
        int surf = chunkWorld.findSurfaceY(bx, bz);
        if (surf < InfiniteChunkWorld.SEA_LEVEL || surf > InfiniteChunkWorld.SEA_LEVEL + 5) return;
        boolean shore = ci.biome == BiomeProvider.Biome.SNOWY_SHORE || ci.biome == BiomeProvider.Biome.BASALT_CAUSEWAY || (ci.islandDist >= 0 && !ci.ocean);   // v0.1.14: seals haul out on the causeway
        if (!shore) return;
        boolean seals = worldRng.nextInt(3) == 0;
        int n = seals ? 1 + worldRng.nextInt(3) : 3 + worldRng.nextInt(3);
        for (int k = 0; k < n; k++) addOnGround(seals ? MarshintineWildlife.SEAL : MarshintineWildlife.PUFFIN, bx + 0.5 + worldRng.nextDouble() * 4 - 2, bz + 0.5 + worldRng.nextDouble() * 4 - 2, surf, false);
    }

    MobEntity addOnGround(int kind, double x, double z, int surfHint, boolean baby) {
        int hx = (int) Math.floor(x), hz = (int) Math.floor(z);
        if (!chunkWorld.isAreaLoaded(hx, hz, 0)) return null;
        int hs = chunkWorld.findSurfaceY(hx, hz);
        if (hs < 0 || Math.abs(hs - surfHint) > 3) return null;
        MobEntity m = new MobEntity(kind, x, hs + 1.0, z);
        if (baby) { m.baby = true; m.growTimer = 240f; }
        mobs.add(m);
        return m;
    }

    float jellySpawnTimer = 0f;

    /** Glowing jellyfish drift in deep tropical seas and coral trenches between Y 20 and -75. */
    void spawnJellyfish(float dt) {
        jellySpawnTimer -= dt;
        if (jellySpawnTimer > 0f) return;
        jellySpawnTimer = 3f;
        if (py > InfiniteChunkWorld.SEA_LEVEL + 24) return;
        if (mobs.stream().filter(m -> m.kind == MarshintineWildlife.JELLYFISH).count() >= 10) return;
        int x = (int) Math.floor(px) + worldRng.nextInt(41) - 20, z = (int) Math.floor(pz) + worldRng.nextInt(41) - 20;
        if (!chunkWorld.isAreaLoaded(x, z, 0)) return;
        BiomeProvider.Biome b = BiomeProvider.getBiomeAt(activeRealmSeed, x, z);
        if (b != BiomeProvider.Biome.DEEP_TROPICAL_SEA && b != BiomeProvider.Biome.DEEP_CORAL_SEA && b != BiomeProvider.Biome.CORAL_SEA && b != BiomeProvider.Biome.TROPICAL_SEA) return;
        int y = -75 + worldRng.nextInt(96);
        for (int k = 0; k < 3; k++) {
            double jx = x + worldRng.nextDouble() * 3, jy = y + worldRng.nextDouble() * 3, jz = z + worldRng.nextDouble() * 3;
            if (MarshintinePassiveMobs.wetAt(chunkWorld, jx, jy, jz) && MarshintinePassiveMobs.wetAt(chunkWorld, jx, jy + 1, jz)) mobs.add(new MobEntity(MarshintineWildlife.JELLYFISH, jx, jy, jz));
        }
    }

    /** Chickens in meadows, valleys and woods; Highland Ducks on ponds, rivers and Sleepy Valley shores. */
    void spawnBirds(double sx, double sz, int surf) {
        int bx = (int) Math.floor(sx), bz = (int) Math.floor(sz);
        BiomeProvider.Biome b = BiomeProvider.getBiomeAt(activeRealmSeed, bx, bz);
        // water within 8 blocks at sea level? then ducks (in duck country)
        boolean duckLand = b == BiomeProvider.Biome.SLEEPY_VALLEY || b == BiomeProvider.Biome.VALLEY_RIVER || b == BiomeProvider.Biome.MISTY_LOCHS || b == BiomeProvider.Biome.HIGHLAND_MEADOWS;
        if (duckLand) for (int r = 0; r < 24; r++) {
            int wx = bx + worldRng.nextInt(17) - 8, wz = bz + worldRng.nextInt(17) - 8;
            if (!chunkWorld.isAreaLoaded(wx, wz, 0)) continue;
            int top = InfiniteChunkWorld.SEA_LEVEL;
            if (chunkWorld.getBlockIfLoaded(wx, top, wz) == WATER && chunkWorld.getBlockIfLoaded(wx, top + 1, wz) == AIR) {
                int n = 2 + worldRng.nextInt(2);
                for (int k = 0; k < n; k++) { MobEntity d = new MobEntity(MarshintinePassiveMobs.DUCK, wx + 0.5 + k * 0.6, top + 0.8, wz + 0.5); if (k == n - 1 && worldRng.nextBoolean()) { d.baby = true; d.growTimer = 240f; } mobs.add(d); }
                return;
            }
        }
        boolean chickenLand = b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.SLEEPY_VALLEY || b == BiomeProvider.Biome.AUTUMN_WOODS
                || b == BiomeProvider.Biome.ROSEWOOD_FOREST || b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND || b == BiomeProvider.Biome.MISTY_LOCHS;
        if (!chickenLand || chunkWorld.getBlockIfLoaded(bx, surf, bz) != GRASS) return;
        int n = 2 + worldRng.nextInt(3);
        for (int k = 0; k < n; k++) mobs.add(new MobEntity(MarshintinePassiveMobs.CHICKEN, sx + worldRng.nextDouble() * 3 - 1.5, surf + 1.0, sz + worldRng.nextDouble() * 3 - 1.5));
    }

    /** v0.1.5 Phase C per frame: eggs laid by birds, thrown eggs, map charting. */
    void tickPhaseC(float dt) {
        for (double[] d : MarshintinePassiveMobs.pendingDrops) drops.add(new ItemDrop((int) d[0], d[1], d[2], d[3]));
        MarshintinePassiveMobs.pendingDrops.clear();
        for (java.util.Iterator<double[]> it = thrownEggs.iterator(); it.hasNext(); ) {
            double[] e = it.next();
            e[4] -= 20.0 * dt; e[6] += dt;
            double nx = e[0] + e[3] * dt, ny = e[1] + e[4] * dt, nz = e[2] + e[5] * dt;
            boolean hit = e[6] > 6 || isSolid(boatBlocks.at((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz)) == 0 ? AIR : (byte) boatBlocks.at((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz)));
            MobEntity struck = null;
            for (MobEntity m : mobs) if (Math.abs(m.x - nx) < 0.5 && Math.abs(m.z - nz) < 0.5 && ny > m.y && ny < m.y + 1.2) { struck = m; break; }
            if (hit || struck != null) {
                it.remove();
                SoundEngine.playPop();
                if (struck != null) { struck.hurtTimer = 0.2f; struck.vy = Math.max(struck.vy, 2.0); }
                // one egg in eight hatches a chick (and, rarely, three more)
                if (worldRng.nextInt(8) == 0) {
                    int n = worldRng.nextInt(32) == 0 ? 4 : 1;
                    for (int k = 0; k < n && mobs.size() < 32; k++) { MobEntity chick = new MobEntity(MarshintinePassiveMobs.CHICKEN, e[0] + k * 0.3, Math.floor(e[1]) + (hit ? 1.0 : 0.2), e[2]); chick.baby = true; chick.growTimer = 240f; mobs.add(chick); }
                }
                continue;
            }
            e[0] = nx; e[1] = ny; e[2] = nz;
        }
        // the Parchment Map charts the land while it is carried
        boolean carriesMap = false; for (int i = 0; i < 36; i++) if (menu.invIds[i] == MarshintineItemRegistry.PARCHMENT_MAP && menu.invCounts[i] > 0) carriesMap = true;
        if (carriesMap) mapData.discover((int) Math.floor(px), (int) Math.floor(pz), 64, 180, MarshintineTerrainGen.active);
        if (menu.screen == BetaMenuSystem.Screen.BOOK_UI && menu.book.closeRequested) closeBook();
    }

    /** Right-click with eggs, books, maps and cake (v0.1.5). Returns true when handled. */
    boolean phaseCRightClick(long win) {
        int held = menu.invIds[selectedSlot] & 0xFFFF; boolean have = menu.invCounts[selectedSlot] > 0;
        boolean sneak = GameOptions.isDown(win, GameOptions.Key.SNEAK);
        // eat a slice of a placed cake
        if (targetBlock != null) {
            int tb = chunkWorld.getBlock(targetBlock[0], targetBlock[1], targetBlock[2]) & 0xFF;
            if (MarshintineConnectShapes.isCake(tb) && !(sneak && held != 0)) {
                if (!hungerState.wantsFood()) { chat.addMessage("YOU ARE TOO FULL FOR CAKE"); return true; }
                hungerState.eat(CAKE_SLICE_HUNGER, CAKE_SLICE_SATURATION); playerHunger = hungerState.hunger;
                chunkWorld.setBlock(targetBlock[0], targetBlock[1], targetBlock[2], tb == MarshintineItemRegistry.CAKE_BLOCK_LAST ? AIR : (byte) (tb + 1));
                SoundEngine.playBlock(GRASS, false); swingTimer = 1f;
                return true;
            }
        }
        if (!have) return false;
        if (held == 154) {   // egg
            double[] d = lookDir(); double ey = py + eyeHeight();
            thrownEggs.add(new double[]{px + d[0] * 0.4, ey + d[1] * 0.4, pz + d[2] * 0.4, d[0] * 14, d[1] * 14 + 2, d[2] * 14, 0});
            menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
            swingTimer = 1f; SoundEngine.playPop();
            return true;
        }
        if (held == MarshintineItemRegistry.PARCHMENT_MAP && sneak) {
            boolean added = mapData.togglePin((int) Math.floor(px), (int) Math.floor(pz));
            chat.addMessage(added ? "PIN DROPPED ON YOUR MAP AT X " + (int) Math.floor(px) + " Z " + (int) Math.floor(pz) : "PIN REMOVED FROM YOUR MAP");
            mapRevisionShown = -1;
            return true;
        }
        if (held == MarshintineItemRegistry.BOOK_AND_QUILL || held == MarshintineItemRegistry.SIGNED_JOURNAL || MarshintineWriting.isScroll(held)) { openBook(selectedSlot); return true; }   /* v0.1.143 scrolls */
        if (held == MarshintineItemRegistry.CAKE && placeBlock != null) {
            int bx = placeBlock[0], by = placeBlock[1], bz = placeBlock[2];
            if (by <= InfiniteChunkWorld.MIN_Y || by >= InfiniteChunkWorld.MAX_Y - 1 || collidesBoxAt(bx, by, bz)) return true;
            if (!isSolid(chunkWorld.getBlock(bx, by - 1, bz))) return true;   // cake needs something under it
            chunkWorld.setBlock(bx, by, bz, (byte) MarshintineItemRegistry.CAKE_BLOCK);
            menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
            SoundEngine.playBlock(WOOL, false);
            return true;
        }
        return false;
    }

    static final int CAKE_SLICE_HUNGER = 2; static final float CAKE_SLICE_SATURATION = 0.1f;

    /** Opens the book in an inventory slot: a fresh Book & Quill gets its id; explorer journals become real books. */
    void openBook(int slot) {
        int tag = menu.invTags[slot];
        MarshintineBooks.Book b;
        if (tag == 0) { b = MarshintineBooks.create(); if (MarshintineWriting.isScroll(menu.invIds[slot])) { b.kind = 1; MarshintineBooks.save(b); } menu.invTags[slot] = b.id; }
        else if (tag < 0) { b = MarshintineBooks.resolve(tag, activeRealmSeed, (int) Math.floor(px), (int) Math.floor(pz), MarshintineTerrainGen.active); menu.invTags[slot] = b.id; }
        else b = MarshintineBooks.load(tag);
        if (menu.invIds[slot] == MarshintineItemRegistry.SIGNED_JOURNAL || menu.invIds[slot] == MarshintineWriting.WRITTEN_SCROLL) b.signed = true;
        if (MarshintineWriting.isScroll(menu.invIds[slot])) b.kind = 1;
        menu.playerName = playerName;
        menu.book.open(b, slot);
        menu.bookAction = act -> {
            if (act == 1) MarshintineBooks.embedMap(menu.book.book, menu.book.focus, mapData, (int) Math.floor(px), (int) Math.floor(pz), mapData.pins);
            if (act == 2 && menu.book.slot >= 0 && menu.invIds[menu.book.slot] == MarshintineItemRegistry.BOOK_AND_QUILL) menu.invIds[menu.book.slot] = MarshintineItemRegistry.SIGNED_JOURNAL;
            if (act == 2 && menu.book.slot >= 0 && menu.invIds[menu.book.slot] == MarshintineWriting.SCROLL) menu.invIds[menu.book.slot] = MarshintineWriting.WRITTEN_SCROLL;   /* v0.1.143 */
            if (act >= 100) { MarshintineWriting.dye(this, act); menu.book.dyes = MarshintineWriting.dyesCarried(this); }   /* v0.1.143 the Writer's Table */
            if (act == 3 && menu.book.book.banner == 0) {   /* v0.1.154 a banner bound into the book */
                for (int i = 0; i < 36; i++) if ((menu.invIds[i] & 0xFFFF) == MarshintineBanners.BANNER && menu.invCounts[i] > 0) {
                    menu.book.book.banner = menu.invTags[i] + 1;
                    if (!creative && --menu.invCounts[i] <= 0) { menu.invIds[i] = 0; menu.invCounts[i] = 0; menu.invTags[i] = 0; }
                    MarshintineBooks.save(menu.book.book); break;
                }
                menu.book.hasBanner = hasBanner();
            }
            if (act == 4 && menu.book.book.banner > 0) { menu.giveOrDrop(MarshintineBanners.BANNER, 1, menu.book.book.banner - 1); menu.book.book.banner = 0; MarshintineBooks.save(menu.book.book); menu.book.hasBanner = hasBanner(); }
        };
        menu.book.hasBanner = hasBanner();
        menu.screen = BetaMenuSystem.Screen.BOOK_UI; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }

    boolean hasBanner() { for (int i = 0; i < 36; i++) if ((menu.invIds[i] & 0xFFFF) == MarshintineBanners.BANNER && menu.invCounts[i] > 0) return true; return false; }

    /** v0.1.146: the Worlds Waystones screen, opened at waystation {@code hereId}. */
    void openWaystones(int hereId) {
        menu.waystoneHere = hereId; menu.waystonePage = 0;
        menu.waystoneAction = id -> {
            MarshintineWaystations.Station s = MarshintineWaystations.find(id);
            menu.screen = BetaMenuSystem.Screen.IN_GAME; cursorLocked = true;
            org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true;
            if (s != null) MarshintineWaystations.warp(this, s, "YOU STEP THROUGH THE WAYSTONES TO ");
        };
        menu.screen = BetaMenuSystem.Screen.WAYSTONE_UI; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }

    /** v0.1.142: reads a lectern's book in the book view, read only (nothing is written back). */
    void openLecternBook(int tag) {
        MarshintineBooks.Book b;
        if (tag < 0) b = MarshintineBooks.resolve(tag, activeRealmSeed, (int) Math.floor(px), (int) Math.floor(pz), MarshintineTerrainGen.active);
        else if (tag > 0) b = MarshintineBooks.load(tag);
        else b = null;
        if (b == null) { chat.addMessage("The book on the lectern is blank."); return; }
        b.signed = true;
        menu.playerName = playerName;
        menu.book.open(b, -2);
        menu.bookAction = act -> { };
        menu.screen = BetaMenuSystem.Screen.BOOK_UI; cursorLocked = false;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
    }

    void closeBook() {
        if (menu.book.book != null && menu.book.slot != -2 && !(menu.book.book.signed && menu.invIds[Math.max(0, menu.book.slot)] == MarshintineItemRegistry.SIGNED_JOURNAL && menu.book.book.pages.isEmpty())) MarshintineBooks.save(menu.book.book);
        if (menu.book.book != null) MarshintineWriting.forget(menu.book.book.id);   /* v0.1.143 tooltips read the saved title again */
        menu.book.book = null; menu.book.closeRequested = false; menu.book.atTable = false;
        menu.screen = BetaMenuSystem.Screen.IN_GAME; cursorLocked = true;
        org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED); firstMouse = true;
    }

    /** Thrown eggs as small white cubes, and hearts over tamed wolves. */
    void renderEggs() {
        if (!hearts.isEmpty()) {
            glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT); glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE);
            glBegin(GL_QUADS);
            for (double[] h : hearts) {
                if (h[3] < 0) continue;
                double y = h[1] + h[3] * 0.8, r = 0.07;
                glColor3f(0.92f, 0.22f, 0.34f);
                glVertex3d(h[0] - r, y, h[2]); glVertex3d(h[0], y - r * 1.4, h[2]); glVertex3d(h[0] + r, y, h[2]); glVertex3d(h[0], y + r * 0.5, h[2]);
                glVertex3d(h[0] - r * 1.3, y + r * 0.6, h[2]); glVertex3d(h[0] - r, y, h[2]); glVertex3d(h[0], y + r * 0.5, h[2]); glVertex3d(h[0] - r * 0.5, y + r * 1.1, h[2]);
                glVertex3d(h[0] + r * 0.5, y + r * 1.1, h[2]); glVertex3d(h[0], y + r * 0.5, h[2]); glVertex3d(h[0] + r, y, h[2]); glVertex3d(h[0] + r * 1.3, y + r * 0.6, h[2]);
            }
            glEnd(); glPopAttrib(); glColor3f(1f, 1f, 1f);
        }
        if (thrownEggs.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        for (double[] e : thrownEggs) {
            double r = 0.07;
            for (int f = 0; f < 3; f++) {
                glColor3f(f == 0 ? 0.98f : 0.86f, f == 0 ? 0.96f : 0.84f, f == 0 ? 0.90f : 0.78f);
                if (f == 0) { glVertex3d(e[0] - r, e[1] + r, e[2] - r); glVertex3d(e[0] - r, e[1] + r, e[2] + r); glVertex3d(e[0] + r, e[1] + r, e[2] + r); glVertex3d(e[0] + r, e[1] + r, e[2] - r); }
                if (f == 1) { glVertex3d(e[0] - r, e[1] - r, e[2] + r); glVertex3d(e[0] + r, e[1] - r, e[2] + r); glVertex3d(e[0] + r, e[1] + r, e[2] + r); glVertex3d(e[0] - r, e[1] + r, e[2] + r);
                              glVertex3d(e[0] + r, e[1] - r, e[2] - r); glVertex3d(e[0] - r, e[1] - r, e[2] - r); glVertex3d(e[0] - r, e[1] + r, e[2] - r); glVertex3d(e[0] + r, e[1] + r, e[2] - r); }
                if (f == 2) { glVertex3d(e[0] + r, e[1] - r, e[2] + r); glVertex3d(e[0] + r, e[1] - r, e[2] - r); glVertex3d(e[0] + r, e[1] + r, e[2] - r); glVertex3d(e[0] + r, e[1] + r, e[2] + r);
                              glVertex3d(e[0] - r, e[1] - r, e[2] - r); glVertex3d(e[0] - r, e[1] - r, e[2] + r); glVertex3d(e[0] - r, e[1] + r, e[2] + r); glVertex3d(e[0] - r, e[1] + r, e[2] - r); }
            }
        }
        glEnd();
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /** The held Parchment Map: a parchment panel with the charted land around you, pins and a heading arrow. */
    void drawHeldMap(int w, int h) {
        if ((menu.invIds[selectedSlot] & 0xFFFF) != MarshintineItemRegistry.PARCHMENT_MAP || menu.invCounts[selectedSlot] <= 0) return;
        int cx = (int) Math.floor(px), cz = (int) Math.floor(pz);
        if (mapTexId == 0) { mapTexId = glGenTextures(); glBindTexture(GL_TEXTURE_2D, mapTexId); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST); mapRevisionShown = -1; }
        if (mapRevisionShown != mapData.revision || cx != mapCx || cz != mapCz) {
            mapRevisionShown = mapData.revision; mapCx = cx; mapCz = cz;
            int[] p = mapData.render(cx, cz, MAP_SIZE, 0xFFE6D8B4);
            java.nio.ByteBuffer buf = MemoryUtil.memAlloc(MAP_SIZE * MAP_SIZE * 4);
            for (int c : p) buf.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) 255);
            buf.flip();
            glBindTexture(GL_TEXTURE_2D, mapTexId);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, MAP_SIZE, MAP_SIZE, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            MemoryUtil.memFree(buf);
        }
        int size = 224, x0 = w - size - 24, y0 = h / 2 - size / 2 - 40;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.56f, 0.40f, 0.26f); glBegin(GL_QUADS); glVertex2f(x0 - 10, y0 - 10); glVertex2f(x0 + size + 10, y0 - 10); glVertex2f(x0 + size + 10, y0 + size + 10); glVertex2f(x0 - 10, y0 + size + 10); glEnd();
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, mapTexId); glColor3f(1f, 1f, 1f);
        glBegin(GL_QUADS); glTexCoord2f(0, 0); glVertex2f(x0, y0); glTexCoord2f(1, 0); glVertex2f(x0 + size, y0); glTexCoord2f(1, 1); glVertex2f(x0 + size, y0 + size); glTexCoord2f(0, 1); glVertex2f(x0, y0 + size); glEnd();
        glDisable(GL_TEXTURE_2D);
        float scale = size / (float) MAP_SIZE;
        for (int[] pin : mapData.pins) {
            float dx = (pin[0] - cx) * scale, dz = (pin[1] - cz) * scale;
            if (Math.abs(dx) > size / 2f - 4 || Math.abs(dz) > size / 2f - 4) continue;
            float mx = x0 + size / 2f + dx, my = y0 + size / 2f + dz;
            glColor3f(0.78f, 0.12f, 0.16f); glBegin(GL_QUADS); glVertex2f(mx - 3, my - 3); glVertex2f(mx + 3, my - 3); glVertex2f(mx + 3, my + 3); glVertex2f(mx - 3, my + 3); glEnd();
        }
        // player arrow (north up; yaw 0 faces -Z, i.e. up on the map)
        float ax = x0 + size / 2f, ay = y0 + size / 2f; double r = Math.toRadians(yaw);
        float fx = (float) Math.sin(r), fz = (float) -Math.cos(r), sx2 = -fz, sz2 = fx;
        glColor3f(0.20f, 0.14f, 0.10f);
        glBegin(GL_TRIANGLES);
        glVertex2f(ax + fx * 9, ay + fz * 9); glVertex2f(ax - fx * 5 + sx2 * 5, ay - fz * 5 + sz2 * 5); glVertex2f(ax - fx * 5 - sx2 * 5, ay - fz * 5 - sz2 * 5);
        glEnd();
        glColor3f(0.98f, 0.94f, 0.84f);
        glBegin(GL_TRIANGLES);
        glVertex2f(ax + fx * 6, ay + fz * 6); glVertex2f(ax - fx * 3 + sx2 * 3, ay - fz * 3 + sz2 * 3); glVertex2f(ax - fx * 3 - sx2 * 3, ay - fz * 3 - sz2 * 3);
        glEnd();
        menu.drawText(x0, y0 + size + 16, "X " + cx + "  Z " + cz + "   SNEAK+USE: PIN", 1.1f, 0.98f, 0.92f, 0.80f);
    }

    // ---- v0.1.26: airships ------------------------------------------------------------------------------------------
    final MarshintineAirships.Solid shipSolid = (x, y, z) -> { if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return false; int b = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; return b != 0 && b != WATER && MarshintineBlockProps.hasCollision(b); };

    /** Ticks every nearby airship; the piloted one takes W / S (throttle), A / D (turn), Jump (climb) and Sprint (descend); Sneak leaves the helm. */
    void tickAirships(float dt, boolean fwd, boolean bck, boolean lft, boolean rgt, boolean snk, boolean up, boolean down) {
        int dim = chunkWorld.dimension;
        if (piloting != null && !MarshintineAirships.here(piloting, dim)) piloting = null;   // 2026-12-23: after a change of dimension the player stays where they arrived
        if (piloting != null && (snk || !airships.contains(piloting))) { leaveAirship(); }
        for (MarshintineAirships.Ship s : airships) {
            if (!MarshintineAirships.here(s, dim)) continue;   // 2026-12-23: a ship flies only in its own dimension
            if (Math.hypot(s.x - px, s.z - pz) > 160 || !chunkWorld.isAreaLoaded((int) Math.floor(s.x), (int) Math.floor(s.z), 1)) continue;
            boolean mine = s == piloting;
            MarshintineAirships.tick(s, shipSolid, mine ? (fwd ? 1 : 0) - (bck ? 1 : 0) : 0, mine ? (rgt ? 1 : 0) - (lft ? 1 : 0) : 0, mine ? (up ? 1 : 0) - (down ? 1 : 0) : 0, dt);
            s.light = MarshintineEntityLight.sample(chunkWorld, s.x, s.y + 1, s.z, px, py, pz, menu.invIds[selectedSlot], (float) worldTime);
        }
        if (piloting != null) { double[] h = MarshintineAirships.helm(piloting); px = h[0]; py = h[1]; pz = h[2]; vx = vy = vz = 0; peakFallY = py; }
    }

    void leaveAirship() {
        MarshintineAirships.Ship s = piloting; piloting = null;
        if (s == null) return;
        double[] h = MarshintineAirships.helm(s); px = h[0]; py = h[1] + 0.1; pz = h[2];
        for (int k = 0; k < 6 && collidesBox(px, py, pz); k++) py += 0.5;
        peakFallY = py;
    }

    /** The airship the player is looking at within reach, or null. */
    MarshintineAirships.Ship aimedAirship(double reach) {
        double[] d = lookDir(); double ey = py + eyeHeight();
        for (double t = 0; t <= reach; t += 0.25) {
            double x = px + d[0] * t, y = ey + d[1] * t, z = pz + d[2] * t;
            for (MarshintineAirships.Ship s : airships) {
                if (!MarshintineAirships.here(s, chunkWorld.dimension)) continue;
                double r = Math.toRadians(s.yaw), fx = Math.sin(r), fz = -Math.cos(r), dx = x - s.x, dz = z - s.z;
                double along = dx * fx + dz * fz, across = -dx * fz + dz * fx;
                if (Math.abs(along) <= s.halfLen() + 0.6 && Math.abs(across) <= s.halfBeam() + 0.3 && y >= s.y - 1 && y <= s.y + 6.5) return s;
            }
        }
        return null;
    }

    /** Right click: leave the helm, take the helm, open a cargo hold (sneaking), or launch an airship kit. */
    boolean airshipRightClick() {
        if (piloting != null) { leaveAirship(); return true; }
        MarshintineAirships.Ship s = aimedAirship(6.0);
        boolean sneak = GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK);
        if (s != null && s.kind == 1 && sneak) {
            menu.chestTitle = "CARGO HOLD"; menu.activeChestKey = s.holdKey(); menu.screen = BetaMenuSystem.Screen.CHEST_UI;
            cursorLocked = false; org.lwjgl.glfw.GLFW.glfwSetInputMode(windowHandle, org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); firstMouse = true;
            return true;
        }
        if (s != null) {
            piloting = s; riding = null; s.dim = chunkWorld.dimension;   // 2026-12-23: a ship from an older save belongs from now on where it is flown
            chat.addMessage(s.kind == 0 ? "AT THE HELM OF THE HIGHLAND AIRSHIP - W/S THROTTLE, A/D TURN, JUMP CLIMBS, SPRINT DESCENDS, SNEAK LEAVES" : "AT THE HELM OF THE CARGO SHIP - W/S THROTTLE, A/D TURN, JUMP CLIMBS, SPRINT DESCENDS, SNEAK LEAVES (SNEAK+USE ON DECK: THE HOLD)");
            return true;
        }
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if ((held == MarshintineAirships.PASSENGER_KIT || held == MarshintineAirships.CARGO_KIT) && menu.invCounts[selectedSlot] > 0) {
            double r = Math.toRadians(yaw);
            MarshintineAirships.Ship n = new MarshintineAirships.Ship(px + Math.sin(r) * 7, py + 2, pz - Math.cos(r) * 7, yaw, held == MarshintineAirships.CARGO_KIT ? 1 : 0, nextShipId++);
            n.dim = chunkWorld.dimension;   // 2026-12-23
            if (MarshintineAirships.blocked(n, shipSolid, n.x, n.y, n.z)) { chat.addMessage("NOT ENOUGH OPEN SKY HERE TO LAUNCH AN AIRSHIP"); return true; }
            airships.add(n);
            menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
            SoundEngine.playBlock(PLANKS, false); chat.addMessage("THE AIRSHIP IS AFLOAT - RIGHT-CLICK IT TO TAKE THE HELM");
            return true;
        }
        return false;
    }

    /** Left click on an airship: five hits pack it back into its kit (a cargo hold's goods spill out). */
    boolean airshipLeftClick() {
        MarshintineAirships.Ship s = aimedAirship(5.0);
        if (s == null || s == piloting) return false;
        s.hits++; s.hurt = 0.3f; SoundEngine.playBlock(PLANKS, true);
        if (s.hits >= 5) {
            airships.remove(s);
            drops.add(new ItemDrop(s.kind == 1 ? MarshintineAirships.CARGO_KIT : MarshintineAirships.PASSENGER_KIT, s.x, s.y + 0.5, s.z));
            machines.spill(s.holdKey(), s.x, s.y + 0.5, s.z);   // 2026-12-23: goods keep their tags (written books, rockets) and the hold's tags are forgotten with it
        }
        return true;
    }

    /** The Airship Wright's Bench: holding a blueprint, build the best ship the inventory pays for. */
    void airshipBench() {
        int[] ids = menu.invIds, cnt = menu.invCounts;
        boolean cargo = MarshintineAirships.canBuild(ids, cnt, MarshintineAirships.CARGO_COST) && GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK);
        int[][] cost = cargo ? MarshintineAirships.CARGO_COST : MarshintineAirships.PASSENGER_COST;
        if (!MarshintineAirships.canBuild(ids, cnt, cost)) {
            chat.addMessage("AIRSHIP: " + MarshintineAirships.costText(MarshintineAirships.PASSENGER_COST));
            chat.addMessage("CARGO SHIP (SNEAK+USE): " + MarshintineAirships.costText(MarshintineAirships.CARGO_COST));
            return;
        }
        MarshintineAirships.pay(ids, cnt, cost);
        menu.giveOrDrop(cargo ? MarshintineAirships.CARGO_KIT : MarshintineAirships.PASSENGER_KIT, 1);
        SoundEngine.playMachine("twinkle", 0);
        chat.addMessage(cargo ? "THE WRIGHT'S BENCH TURNS OUT A HIGHLAND CARGO SHIP" : "THE WRIGHT'S BENCH TURNS OUT A HIGHLAND AIRSHIP");
    }

    void renderAirships() {
        if (airships.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        for (MarshintineAirships.Ship s : airships) {
            if (!MarshintineAirships.here(s, chunkWorld.dimension) || Math.hypot(s.x - px, s.z - pz) > MarshintineRenderTuning.renderDistance * 16 + 16) continue;
            float light = Math.min(1.2f, s.light * (s.hurt > 0 ? 1.3f : 1f));
            glPushMatrix(); glTranslated(s.x, s.y + Math.sin(s.bob * 0.9) * 0.08, s.z); glRotatef(-s.yaw, 0, 1, 0);
            for (float[] p : MarshintineAirships.model(s.kind)) {
                glPushMatrix(); glTranslatef(p[0], p[1], p[2]); glScalef(p[3] - p[0], p[4] - p[1], p[5] - p[2]);
                drawLitCube((int) p[6], light, s.x, s.z);
                glPopMatrix();
            }
            glPopMatrix();
        }
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    /** Ticks every nearby currach; the ridden one takes W / S / A / D and carries the player, Sneak leaves it. */
    void tickBoats(float dt, boolean fwd, boolean bck, boolean lft, boolean rgt, boolean snk) {
        if (riding != null && (snk || !currachs.boats.contains(riding))) {
            MarshintineCurrach.Boat b = riding; riding = null;
            if (b != null) { px = b.x; pz = b.z; py = MarshintineCurrach.seatY(b) + 0.6; for (int k = 0; k < 6 && collidesBox(px, py, pz); k++) py += 0.5; }
        }
        for (MarshintineCurrach.Boat b : currachs.boats) {
            if (Math.hypot(b.x - px, b.z - pz) > 96 || !chunkWorld.isAreaLoaded((int) Math.floor(b.x), (int) Math.floor(b.z), 1)) continue;
            boolean mine = b == riding;
            if (b.skiff) MarshintineCurrach.tickSkiff(b, boatBlocks, mine && fwd, mine && bck, mine ? (rgt ? 1 : 0) - (lft ? 1 : 0) : 0,
                    MarshintineStratosphere.wind(chunkWorld.seed(), worldTicks / 20.0, b.y, storms != null && storms.storming), dt);   // v0.1.19 Wind Skiff
            else MarshintineCurrach.tick(b, boatBlocks, mine ? (fwd ? 1 : 0) - (bck ? 1 : 0) : 0, mine ? (rgt ? 1 : 0) - (lft ? 1 : 0) : 0, dt);
            b.light = MarshintineEntityLight.sample(chunkWorld, b.x, b.y + 0.3, b.z, px, py, pz, menu.invIds[selectedSlot], (float) worldTime);
        }
        if (riding != null) { px = riding.x; py = MarshintineCurrach.seatY(riding); pz = riding.z; }
    }

    /** Finds magma vent mouths under water around the player and how tall their bubble columns are. */
    void scanVents() {
        nearVents.clear();
        int cx = (int) Math.floor(px), cy = (int) Math.floor(py), cz = (int) Math.floor(pz);
        nearFires.clear();   // campfires for flickering light, smoke and warmth (v0.1.5)
        for (int x = cx - 14; x <= cx + 14 && nearFires.size() < 8; x++) for (int z = cz - 14; z <= cz + 14 && nearFires.size() < 8; z++)
            for (int y = Math.max(InfiniteChunkWorld.MIN_Y, cy - 8); y <= Math.min(InfiniteChunkWorld.MAX_Y - 1, cy + 8); y++)
                { int fb = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF; if (fb == 72) { nearFires.add(new int[]{x, y, z}); break; } if (fb == 58 && (chunkWorld.getFlatIfLoaded(x, y, z) == MarshintineCozy.STOVE || chunkWorld.getFlatIfLoaded(x, y, z) == MarshintineHome.FIREPLACE)) { nearFires.add(new int[]{x, y, z, 1}); break; } }   /* v0.1.188 a Croft Stove warms and flickers like a campfire */
        if (cy > InfiniteChunkWorld.SEA_LEVEL + 8) return;
        for (int x = cx - 16; x <= cx + 16 && nearVents.size() < 32; x++) for (int z = cz - 16; z <= cz + 16; z++) {
            for (int y = Math.max(InfiniteChunkWorld.MIN_Y + 1, cy - 28); y <= Math.min(InfiniteChunkWorld.SEA_LEVEL, cy + 12); y++) {
                if ((chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF) != 39 || !wet(chunkWorld.getBlockIfLoaded(x, y + 1, z))) continue;
                int hgt = 0; while (hgt < 40 && wet(chunkWorld.getBlockIfLoaded(x, y + 1 + hgt, z))) hgt++;
                nearVents.add(new int[]{x, y + 1, z, hgt});
                break;
            }
        }
    }

    /** Rising bubble columns over vents (Particles setting thins them out). */
    void renderVentBubbles(float time) {
        if (nearVents.isEmpty()) return;
        int per = GameOptions.particles == 0 ? 10 : GameOptions.particles == 1 ? 5 : 2;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glBegin(GL_QUADS);
        for (int[] v : nearVents) {
            for (int i = 0; i < per; i++) {
                float seedA = (v[0] * 31 + v[2] * 17 + i * 13) % 97 / 97f;
                float rise = ((time * 1.7f + seedA * v[3] + i * 0.61f) % Math.max(1, v[3]));
                double bx = v[0] + 0.5 + Math.sin(time * 2.1 + i * 1.9 + seedA * 6) * 0.18, by = v[1] + rise, bz = v[2] + 0.5 + Math.cos(time * 1.7 + i * 2.3) * 0.18;
                float r = 0.04f + 0.03f * ((i * 7) % 3), a = 0.55f * (1f - rise / Math.max(1f, v[3]) * 0.6f);
                glColor4f(0.80f, 0.95f, 1.0f, a);
                glVertex3d(bx - r, by - r, bz); glVertex3d(bx + r, by - r, bz); glVertex3d(bx + r, by + r, bz); glVertex3d(bx - r, by + r, bz);
                glVertex3d(bx, by - r, bz - r); glVertex3d(bx, by - r, bz + r); glVertex3d(bx, by + r, bz + r); glVertex3d(bx, by + r, bz - r);
            }
        }
        glEnd();
        glPopAttrib();
        glColor4f(1f, 1f, 1f, 1f);
    }

    double[] lookDir() { double yR = Math.toRadians(yaw), pR = Math.toRadians(pitch); return new double[]{Math.sin(yR) * Math.cos(pR), -Math.sin(pR), -Math.cos(yR) * Math.cos(pR)}; }

    /** Right click: place a currach on water from the item, board the aimed one, or leave the ridden one. */
    /** v0.1.18: rope coils, the grappling hook and waystone lifts. True when the right-click was used. */
    /** v0.1.18: the depth-slice map panel (top right): the layer at the player's feet plus the sneak-scroll offset. */
    void drawDepthSlice(int w, int h) {
        final int n = 64, cell = 3, x0 = w - n * cell - 16, y0 = 40;
        int y = (int) Math.floor(py) + sliceOffset;
        if (slicePixels == null || y != sliceY || ++sliceAge > 10) { slicePixels = MarshintineVerticality.slice(vertBlocks, (int) Math.floor(px), y, (int) Math.floor(pz), n); sliceY = y; sliceAge = 0; }
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.06f, 0.05f, 0.08f, 0.78f);
        glBegin(GL_QUADS); glVertex2f(x0 - 6, y0 - 22); glVertex2f(x0 + n * cell + 6, y0 - 22); glVertex2f(x0 + n * cell + 6, y0 + n * cell + 6); glVertex2f(x0 - 6, y0 + n * cell + 6); glEnd();
        glBegin(GL_QUADS);
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            int c = slicePixels[j * n + i];
            glColor3f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
            float qx = x0 + i * cell, qy = y0 + j * cell;
            glVertex2f(qx, qy); glVertex2f(qx + cell, qy); glVertex2f(qx + cell, qy + cell); glVertex2f(qx, qy + cell);
        }
        glEnd();
        menu.drawText(x0, y0 - 18, "DEPTH SLICE Y " + y + (sliceOffset != 0 ? " (" + (sliceOffset > 0 ? "+" : "") + sliceOffset + ")" : ""), 1.1f, 0.96f, 0.45f, 0.71f);
    }

    boolean verticalityRightClick(boolean sneaking) {
        int held = menu.invIds[selectedSlot];
        if (targetBlock != null && held == 0 && chunkWorld.getBlock(targetBlock[0], targetBlock[1], targetBlock[2]) == (byte) MarshintineVerticality.ROPE_BLOCK
                && chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]) == MarshintineVerticality.ROPE_META) {
            int n = MarshintineVerticality.coilRope(vertBlocks, (x, y, z, id) -> chunkWorld.setBlock(x, y, z, (byte) id), targetBlock[0], targetBlock[1], targetBlock[2]);
            if (n > 0) { menu.giveOrDrop(MarshintineVerticality.ROPE_COIL, 1); SoundEngine.playPop(); chat.addMessage("COILED " + n + " BLOCKS OF ROPE"); return true; }
        }
        if (held == MarshintineVerticality.ROPE_COIL && placeBlock != null) {
            int n = MarshintineVerticality.hangRope(vertBlocks, (x, y, z, id) -> { chunkWorld.setBlock(x, y, z, (byte) id); chunkWorld.setMeta(x, y, z, MarshintineVerticality.ROPE_META); }, placeBlock[0], placeBlock[1], placeBlock[2]);
            if (n > 0) { consumeHeld(); SoundEngine.playBlock(MarshintineVerticality.ROPE_BLOCK, false); swingTimer = 1f; return true; }
            return false;
        }
        if (held == MarshintineVerticality.GRAPPLING_HOOK) {
            double[] d = lookDir(); double ey = py + eyeHeight();
            double[] pull = MarshintineVerticality.grapple(vertBlocks, px, ey, pz, d[0], d[1], d[2]);
            swingTimer = 1f;
            if (pull == null) { chat.addMessage("THE HOOK FINDS NOTHING WITHIN 32 BLOCKS"); return true; }
            grappleVx = pull[0]; grappleVz = pull[2]; vy = pull[1]; grappleTime = (float) Math.min(1.6, 0.25 + pull[3] / 18.0); onGround = false;
            SoundEngine.playSwimStroke();
            return true;
        }
        if (targetBlock != null && MarshintineVerticality.isLiftStone(chunkWorld.getBlock(targetBlock[0], targetBlock[1], targetBlock[2]), chunkWorld.getMeta(targetBlock[0], targetBlock[1], targetBlock[2]))
                && Math.abs(Math.floor(px) - targetBlock[0]) < 1 && Math.abs(Math.floor(pz) - targetBlock[2]) < 1 && Math.abs(py - (targetBlock[1] + 1)) < 1.2) {
            int to = MarshintineVerticality.liftTarget(vertBlocks, targetBlock[0], targetBlock[1], targetBlock[2], sneaking);
            if (to == Integer.MIN_VALUE) { chat.addMessage(sneaking ? "NO WAYSTONE LIFT BELOW THIS ONE" : "NO WAYSTONE LIFT ABOVE THIS ONE"); return true; }
            py = to; vy = 0; peakFallY = py; MarshintineDeepStrata.stream(chunkWorld, activeRealmSeed, px, py, pz, 2, 64);
            SoundEngine.playPop(); chat.addMessage("WAYSTONE LIFT: Y " + to);
            return true;
        }
        return false;
    }

    boolean boatRightClick() {
        double[] d = lookDir(); double ey = py + eyeHeight();
        if (riding != null) { riding = null; px += Math.sin(Math.toRadians(yaw)) * 1.2; pz -= Math.cos(Math.toRadians(yaw)) * 1.2; py += 0.8; return true; }
        MarshintineCurrach.Boat aimedBoat = currachs.aimed(px, ey, pz, d[0], d[1], d[2], 4.0);
        if (aimedBoat != null) { riding = aimedBoat; chat.addMessage(aimedBoat.skiff ? "ABOARD THE WIND SKIFF - W RAISES THE SAIL, S BRAKES, A/D STEER, SNEAK TO LEAVE" : "ABOARD THE CURRACH - W/S ROW, A/D STEER, SNEAK TO LEAVE"); return true; }
        int heldBoat = menu.invIds[selectedSlot] & 0xFFFF;
        if ((heldBoat == MarshintineItemRegistry.WOODEN_CURRACH || heldBoat == MarshintineStratosphere.WIND_SKIFF) && menu.invCounts[selectedSlot] > 0) {
            double[] spot = MarshintineCurrach.placeSpot(boatBlocks, px, ey, pz, d[0], d[1], d[2], 5.0);
            if (spot == null) return false;
            currachs.boats.add(new MarshintineCurrach.Boat(spot[0], spot[1], spot[2], yaw, heldBoat == MarshintineStratosphere.WIND_SKIFF));
            menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
            SoundEngine.playBlock(PLANKS, false);
            return true;
        }
        return false;
    }

    /** Left click on a currach: three hits break it into its item. */
    boolean boatLeftClick() {
        double[] d = lookDir(); double ey = py + eyeHeight();
        MarshintineCurrach.Boat b = currachs.aimed(px, ey, pz, d[0], d[1], d[2], 4.0);
        if (b == null || b == riding) return false;
        SoundEngine.playBlock(PLANKS, true);
        if (MarshintineCurrach.hit(b)) { currachs.boats.remove(b); drops.add(new ItemDrop(b.skiff ? MarshintineStratosphere.WIND_SKIFF : MarshintineItemRegistry.WOODEN_CURRACH, b.x, b.y + 0.4, b.z)); }
        return true;
    }

    /** Draws every currach near the camera: a planked hull with ribs, gunwales and a thwart seat. */
    void renderBoats() {
        if (currachs.boats.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        float[][] parts = {
                {-0.50f, 0.00f, -0.80f, 0.50f, 0.08f, 0.80f},   // bottom
                {-0.50f, 0.08f, -0.80f, -0.42f, 0.52f, 0.80f},  // port side
                {0.42f, 0.08f, -0.80f, 0.50f, 0.52f, 0.80f},    // starboard side
                {-0.42f, 0.08f, -0.80f, 0.42f, 0.46f, -0.72f},  // bow
                {-0.42f, 0.08f, 0.72f, 0.42f, 0.46f, 0.80f},    // stern
                {-0.42f, 0.30f, -0.06f, 0.42f, 0.36f, 0.10f},   // thwart seat
                {-0.56f, 0.52f, -0.80f, -0.42f, 0.58f, 0.80f},  // port gunwale
                {0.42f, 0.52f, -0.80f, 0.56f, 0.58f, 0.80f}};   // starboard gunwale
        for (MarshintineCurrach.Boat b : currachs.boats) {
            if (Math.hypot(b.x - px, b.z - pz) > MarshintineRenderTuning.renderDistance * 16 + 8) continue;
            float light = b.light * (b.hurtTimer > 0 ? 1.3f : 1f);
            glPushMatrix(); glTranslated(b.x, b.y, b.z); glRotatef(-b.yaw, 0, 1, 0);
            glRotatef((float) Math.sin(b.bob * 1.3) * 2.5f, 0, 0, 1);
            for (int i = 0; i < parts.length; i++) {
                float[] p = parts[i];
                glPushMatrix(); glTranslatef(p[0], p[1], p[2]); glScalef(p[3] - p[0], p[4] - p[1], p[5] - p[2]);
                drawLitCube(i >= 6 ? LOG : PLANKS, Math.min(1.2f, light), b.x, b.z);
                glPopMatrix();
            }
            if (b.skiff) {   // v0.1.19: a mast and a heather-wool sail that swings to the wind
                glPushMatrix(); glTranslatef(-0.05f, 0.36f, -0.25f); glScalef(0.1f, 2.4f, 0.1f); drawLitCube(LOG, Math.min(1.2f, light), b.x, b.z); glPopMatrix();
                double[] wd = MarshintineStratosphere.wind(chunkWorld.seed(), worldTicks / 20.0, b.y, storms != null && storms.storming);
                float swing = (float) Math.max(-50, Math.min(50, Math.toDegrees(Math.atan2(Math.sin(wd[0] - Math.toRadians(b.yaw)), Math.cos(wd[0] - Math.toRadians(b.yaw)))) * 0.4));
                glPushMatrix(); glTranslatef(0f, 1.0f, -0.2f); glRotatef(swing, 0, 1, 0); glTranslatef(0f, 0f, 0.05f);
                glScalef(0.06f, 1.6f, 1.05f); drawLitCube(30, Math.min(1.2f, light), b.x, b.z); glPopMatrix();
            }
            glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /**
     * Damages the player (v0.1.5): adds exhaustion, flashes the screen and, at 0 HP, respawns at the bed or world spawn
     * with full health and food. Every damage source goes through here.
     */
    /**
     * v0.1.118: the respawn point always lies in the Highlands (beds set it only there), so a death in the Veil, the
     * Hollow or the Sky first carries the player home. Before this they woke at the overworld's bed coordinates inside
     * the other world, often in the void or inside rock.
     */
    void homeForRespawn() {
        if (veil == null || veil.dimension == MarshintineMistyVeil.OVERWORLD) return;
        homePending = true;   /* v0.1.120: done at the top of the next tick; a death can come from inside a loop over the mobs, and changing worlds there rebuilt that list mid-loop */
    }
    boolean homePending;

    /** v0.1.120: carries out a respawn's journey home at a safe point in the tick. */
    void finishHomeRespawn() {
        if (!homePending) return;
        homePending = false;
        if (veil == null || veil.dimension == MarshintineMistyVeil.OVERWORLD) return;
        worldLifecycle.saveActiveRealm(); MarshintineSaveManager.flush();
        veil.switchDimension(MarshintineMistyVeil.OVERWORLD);
        px = spawnX; py = spawnY; pz = spawnZ; vx = vy = vz = 0; peakFallY = py; wasAirborne = false;
    }

    void hurtPlayer(int dmg, String cause) {
        if (dmg <= 0 || creative) return;   // v0.1.6: nothing hurts in Creative
        playerHealth = Math.max(0, playerHealth - dmg);
        hungerState.addExhaustion(MarshintineHunger.EX_DAMAGE);
        hurtFlash = 0.35f;
        if (playerHealth == 0 && MarshintineSingleLife.on() && !explorer) {   /* v0.1.169 Single Life: the realm ends here */
            int gone = MarshintineCurses.died(menu);
            String at = MarshintineDeathCairn.build(this, px, py, pz, spawnX, spawnY, spawnZ);
            long day = (long) Math.floor(worldTicks / MarshintineDayCycle.TICKS_PER_DAY);
            MarshintineSingleLife.end(day);
            playerHealth = ToolAttributeSystem.maxPlayerHealth; hungerState.reset(); playerHunger = 20; playerAir = 20; submergedAir = 10f;
            setGameMode(MarshintineSpectator.EXPLORER);
            if (py < InfiniteChunkWorld.MIN_Y + 4) { double[] home = {spawnX, spawnY, spawnZ}; px = home[0]; py = home[1]; pz = home[2]; }   // out of the void
            freeFromBlocks(); vx = vy = vz = 0; peakFallY = py;
            rememberLines = MarshintineSingleLife.rememberLines(day, cause); rememberTimer = 9f;
            if (gone > 0) chat.addMessage(gone == 1 ? "SOMETHING CURSED VANISHED WITH YOU" : gone + " CURSED THINGS VANISHED WITH YOU");
            if (at != null) chat.addMessage("YOUR THINGS LIE IN A CAIRN AT " + at);
            chat.addMessage(cause + " - YOUR SINGLE LIFE HAS ENDED");
            if (MarshintineGameRules.current.is("showDeathMessages")) social.playerDied(cause);
            worldLifecycle.saveActiveRealm();
            return;
        }
        if (playerHealth == 0) {
            MarshintineWayfinderCompass.died(px, pz);   /* v0.1.205 the compass can lead back */
            if (MarshintineGameRules.current.is("deathCoordinates")) chat.addMessage("YOU DIED AT " + (int) Math.floor(px) + " " + (int) Math.floor(py) + " " + (int) Math.floor(pz));   /* v0.1.169 */
            int vanishedFirst = MarshintineCurses.died(menu);   /* v0.1.152 bindings let go; the Curse of Vanishing takes its things (v0.1.168: before the cairn) */
            String cairn = MarshintineGameRules.current.is("keepInventory") ? null : MarshintineDeathCairn.build(this, px, py, pz, spawnX, spawnY, spawnZ);   /* v0.1.168 */
            playerHealth = ToolAttributeSystem.maxPlayerHealth;
            hungerState.reset(); playerHunger = 20; playerAir = 20; submergedAir = 10f;
            homeForRespawn();   /* v0.1.118: the respawn point is in the Highlands; dying in another world brings you home first */
            px = spawnX; py = spawnY; pz = spawnZ; vx = vy = vz = 0; peakFallY = py; wasAirborne = false;
            if (!MarshintineGameRules.current.is("keepExperience")) MarshintineExperience.died();   // v0.1.92: half your levels stay (v0.1.169: keepExperience keeps them all)
            int vanished = vanishedFirst;
            if (cairn != null) chat.addMessage("YOUR THINGS ARE IN A CAIRN AT " + cairn);
            if (vanished > 0) { chat.addMessage(vanished == 1 ? "SOMETHING CURSED VANISHED WITH YOUR DEATH" : vanished + " CURSED THINGS VANISHED WITH YOUR DEATH"); MarshintineScripting.fire("curse_vanished", java.util.Map.of("count", (long) vanished)); }
            chat.addMessage(cause + " - RESPAWNED AT BED"); if (MarshintineGameRules.current.is("showDeathMessages")) social.playerDied(cause);   // v0.1.20 death message for everyone in the realm
        }
    }

    /** v0.1.112: uses a held heart canister (one more heart for good, while there is room). */
    boolean useCanister() {
        int id = menu.invIds[selectedSlot] & 0xFFFF;
        if (menu.invCounts[selectedSlot] == 0 || (id != MarshintineBaubles.HEART_CANISTER && id != MarshintineBaubles.EON_CANISTER)) return false;
        int[] after = MarshintineBaubles.useCanister(id, menu.heartCanisters, menu.eonCanisters);
        if (after == null) { chat.addMessage(id == MarshintineBaubles.HEART_CANISTER ? "YOUR HEART HOLDS ALL THE HEARTGLASS IT CAN" : "YOUR HEART HOLDS ALL THE EON IT CAN"); return true; }
        menu.heartCanisters = after[0]; menu.eonCanisters = after[1];
        menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
        MarshintineBaubles.sync(menu.baubleIds, menu.heartCanisters, menu.eonCanisters);
        ToolAttributeSystem.maxPlayerHealth += id == MarshintineBaubles.EON_CANISTER ? 4 : 2;
        playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + (id == MarshintineBaubles.EON_CANISTER ? 4 : 2));
        SoundEngine.playPop(); swingTimer = 1.0f;
        chat.addMessage("YOUR HEART GROWS STRONGER");
        return true;
    }

    /** Eats the held food if the hunger bar has room (v0.1.5). */
    boolean eatHeld() {
        int id = menu.invIds[selectedSlot] & 0xFFFF;
        if (MarshintineCozy.isTea(id) && menu.invCounts[selectedSlot] > 0) {   /* v0.1.188 tea: drunk whenever you like, and the cup comes back */
            hungerState.eat(MarshintineFood.hunger(id), MarshintineFood.saturation(id)); playerHunger = hungerState.hunger;
            float mend = MarshintineCozy.drink(id); feat("tea_drunk");   /* v0.1.200 Feats */
            if (mend > 0) playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, playerHealth + Math.round(mend));
            if (id == MarshintineCozy.GLOWBELL_TEA) veil.alchemy.active.merge(0, MarshintineCozy.GLOW_SECONDS, Math::max);
            menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
            menu.giveOrDrop(MarshintineCozy.CUP, 1);
            chat.addMessage("WARM THROUGH");
            SoundEngine.playBlock(WATER, false); swingTimer = 1.0f;
            return true;
        }
        if (!MarshintineFood.isFood(id) || menu.invCounts[selectedSlot] == 0 || !hungerState.wantsFood()) return false;
        hungerState.eat(MarshintineFood.hunger(id), MarshintineFood.saturation(id));
        playerHunger = hungerState.hunger;
        { float sick = MarshintineDrying.poisonOnEat(id, worldRng); if (sick > 0 && !creative) { poisonTimer = Math.max(poisonTimer, sick); chat.addMessage(id == MarshintineDrying.MONSTER_FLESH ? "THAT WAS A MISTAKE" : "IT DISAGREES WITH YOU"); } }   /* v0.1.182 */
        menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] == 0) menu.invIds[selectedSlot] = 0;
        if (MarshintineLarder.inBowl(id)) menu.giveOrDrop(150, 1);   /* v0.1.185 the bowl comes back */
        if (MarshintineLarder.glows(id)) veil.alchemy.active.merge(0, MarshintineLarder.GLOW_SECONDS, Math::max);   /* v0.1.185 Glowbells: eyes sharp in the dark */
        SoundEngine.playBlock(GRASS, false); swingTimer = 1.0f;
        java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
        ev.put("item", id); ev.put("key", MarshintineItemRegistry.get(id) != null ? MarshintineItemRegistry.get(id).key : String.valueOf(id));
        ev.put("hunger", hungerState.hunger); ev.put("saturation", (double) hungerState.saturation);
        MarshintineScripting.fire("food_eaten", ev);
        return true;
    }

    private void drawWidgetTile2D(int col, int row, float x, float y, float w, float h) {
        if (widgetsTexId == 0) return;
        float u0 = col / 16.0f, v0 = row / 16.0f;
        float u1 = (col + 1) / 16.0f, v1 = (row + 1) / 16.0f;
        glEnable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, widgetsTexId);
        glColor4f(1f, 1f, 1f, 1f);
        glBegin(GL_QUADS);
        glTexCoord2f(u0, v0); glVertex2f(x, y);
        glTexCoord2f(u1, v0); glVertex2f(x + w, y);
        glTexCoord2f(u1, v1); glVertex2f(x + w, y + h);
        glTexCoord2f(u0, v1); glVertex2f(x, y + h);
        glEnd();
    }



    /** First time a generated treasure chest is opened, fills it from its loot table (rolled once, then saved with the realm). */
    /**
     * The other half of a bed (visual polish): beds placed now carry their direction (foot to head) in their state, so
     * breaking one breaks exactly its partner, never a neighbouring bed; older beds fall back to the one matching half.
     */
    /** v0.1.153: a banner used on a bed lays it as the sheet; sneaking with an empty hand takes the sheet back. True when handled. */
    boolean bedSheetUse() {
        if (targetBlock == null) return false;
        int x = targetBlock[0], y = targetBlock[1], z = targetBlock[2];
        int tid = chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF, meta = chunkWorld.getMeta(x, y, z);
        int[] pt = bedPartner(x, y, z, tid == BED_HEAD, meta);
        int ox = pt == null ? x : pt[0], oz = pt == null ? z : pt[2];
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (held == MarshintineBanners.BANNER && menu.invCounts[selectedSlot] > 0) {
            if (MarshintineBeds.laySheet(x, y, z, ox, oz, menu.invTags[selectedSlot])) { consumeHeld(); SoundEngine.playPop(); chat.addMessage("THE BANNER IS LAID AS THE BEDSHEET"); }
            else chat.addMessage("THIS BED ALREADY HAS A SHEET - SNEAK WITH AN EMPTY HAND TO TAKE IT OFF");
            return true;
        }
        if (held == 0 && windowHandle != 0 && GameOptions.isDown(windowHandle, GameOptions.Key.SNEAK) && MarshintineBeds.sheetAt(x, y, z) >= 0) {
            int t = MarshintineBeds.takeSheet(x, y, z, ox, oz);
            if (t >= 0) { menu.giveOrDrop(MarshintineBanners.BANNER, 1, t); SoundEngine.playPop(); }
            return true;
        }
        return false;
    }
    int[] bedPartner(int x, int y, int z, boolean head, int meta) {
        byte want = head ? BED : BED_HEAD;
        if ((meta & MarshintineBlockStates.BED_ORIENTED) != 0) {
            int[] d = MarshintineBlockStates.bedStep(meta);
            int px2 = head ? x - d[0] : x + d[0], pz2 = head ? z - d[1] : z + d[1];
            return chunkWorld.getBlockIfLoaded(px2, y, pz2) == want ? new int[]{px2, y, pz2} : null;
        }
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            if (chunkWorld.getBlockIfLoaded(x + d[0], y, z + d[1]) == want && (chunkWorld.getMeta(x + d[0], y, z + d[1]) & MarshintineBlockStates.BED_ORIENTED) == 0) return new int[]{x + d[0], y, z + d[1]};
        return null;
    }

    /** An item model in the world (a held-style flat item or a little lit cube), as dropped items are drawn. */
    void drawItemModel(int id, float light, double x, double z) {
        if (MarshintineAtlasMap.isFlatItem(id >= MarshintineAtlasMap.FIRST_EXTRA ? id : id & 0xFF)) {
            int[] uv = MarshintineAtlasMap.itemSlot(id); ExtrudedItemMesh.drawExtrudedItem(itemsTexId, uv[0], uv[1], light);
        } else {
            glPushMatrix(); glScalef(0.6f, 0.6f, 0.6f); glTranslatef(-0.5f, -0.5f, -0.5f); drawLitCube(id & 0xFF, light, x, z); glPopMatrix();
        }
    }

    /** v0.1.13: right-click on a frame, rack, armor stand, barrel or crate. True when handled. */
    boolean decorRightClick(long win, int hit) {
        if (targetBlock == null) return false;
        int x = targetBlock[0], y = targetBlock[1], z = targetBlock[2], meta = chunkWorld.getMeta(x, y, z);
        if (MarshintineDecor.isContainer(hit, meta) && hit != 14) {   // barrels and crates open even with a block on top
            boolean coffer = hit == MarshintineDecor.SHAPE_HOST;   // a Veil Coffer opens the player's own store, the same from every coffer
            menu.chestTitle = MarshintineDecor.containerTitle(hit, meta);
            menu.activeChestKey = coffer ? MarshintineStorage.COFFER_KEY : MarshintineStorage.adopt(menu, MarshintineStorage.chestKey(x, y, z)); menu.screen = BetaMenuSystem.Screen.CHEST_UI;
            cursorLocked = false; glfwSetInputMode(win, GLFW_CURSOR, GLFW_CURSOR_NORMAL); firstMouse = true;
            if (coffer) SoundEngine.playCoffer(true); else { rollLootForChest(x, y, z); SoundEngine.playBlock(PLANKS, false); }   // v0.1.14: sunken barrels carry loot
            return true;
        }
        boolean sneak = GameOptions.isDown(win, GameOptions.Key.SNEAK);
        int held = menu.invCounts[selectedSlot] > 0 ? menu.invIds[selectedSlot] : 0, tag = menu.invTags[selectedSlot];
        int[] r = display.use(hit, meta, x, y, z, held, tag, sneak);
        if (r == null) return false;
        if (r[0] == 1) consumeHeld();
        if (r.length > 2 && r[1] != 0 && r[2] > 0) menu.giveOrDrop(r[1], r[2], r.length > 3 ? r[3] : 0);
        SoundEngine.playPop(); swingTimer = 1f;
        return true;
    }

    void rollLootForChest(int wx, int wy, int wz) {
        String key = MarshintineStorage.adopt(menu, MarshintineStorage.chestKey(wx, wy, wz));   /* v0.1.122: each world's chests are its own */
        if (menu.chestIds.containsKey(key)) return;
        String table = MarshintineLootEngine.PENDING_CHEST_LOOT.get(key);   // v0.1.14: Dwarven City chests hold Dwarven journals
        java.util.List<int[]> loot = MarshintineLootEngine.rollChestLootIfPending(wx, wy, wz, activeRealmSeed);
        if (loot == null || loot.isEmpty()) return;
        int[] ids = new int[27]; int[] cnts = new int[27]; int slot = 0;
        boolean skyRuin = MarshintineSkyGate.LOOT.equals(table);   // v0.1.94: the gate ruins' tools are old and worn
        for (int[] st : loot) {
            if (slot >= 27) break;
            if (st[0] <= 0 || st[0] > MarshintineItemRegistry.lastId() || st[1] <= 0) continue;
            ids[slot] = st[0]; cnts[slot] = st[1];
            /* v0.1.118: a roll bigger than the item's stack (two enchanted books in the crypt's heart, the tower crown and the battle tower top) is split over
               several slots; before, two books shared one slot and one enchantment */
            int cap = Math.max(1, BetaMenuSystem.tagged(st[0]) ? 1 : MarshintineItemRegistry.get(st[0]) == null ? 64 : MarshintineItemRegistry.get(st[0]).maxStack);
            if (cnts[slot] > cap && !BetaMenuSystem.tagged(st[0])) {
                int rest = cnts[slot] - cap; cnts[slot] = cap;
                while (rest > 0 && slot + 1 < 27) { slot++; ids[slot] = st[0]; cnts[slot] = Math.min(cap, rest); rest -= cnts[slot]; }
            }
            if (BetaMenuSystem.tagged(st[0]) && !BetaMenuSystem.byTag(st[0]) && !MarshintineWriting.isScroll(st[0])) {   /* v0.1.152: candles and hives are no journals */   // explorer journals: one per slot, each a pre-written text (v0.1.5)
                cnts[slot] = 1;
                // v0.1.39: two in three are written for this chest alone (unique to the world and the place); the rest are the handwritten books of its kind
                menu.chestTags.computeIfAbsent(key, k -> new int[27])[slot] = worldRng.nextInt(3) == 0 || (table.startsWith("marshintine:mpn_") && worldRng.nextInt(2) == 0) || MarshintineSkyFarm.LOOT.equals(table) || MarshintineYemoraFortress.LOOT_ARCHIVE.equals(table) ? -MarshintineBooks.pickJournal(table, worldRng)
                        : MarshintineLoreGen.tagFor(MarshintineLoreGen.loreNumber(MarshintineNexus.bookFamily(table, wx, wz, slot), activeRealmSeed, wx, wy, wz, slot));   /* v0.1.135: some village papers are the MPN's */
            }
            slot++;
        }
        boolean nexusPapers = MarshintineNexusHub.LOOT_STALL.equals(table) || MarshintineElder.LOOT_ARCHIVE.equals(table);
        if (slot < 27 && (MarshintineLoreScrolls.CIST_LOOT.equals(table) || worldRng.nextInt(nexusPapers ? 2 : 6) == 0)) {   /* v0.1.144: a sealed scroll, a chart or lore of the dimension the chest stands in */
            ids[slot] = MarshintineWriting.WRITTEN_SCROLL; cnts[slot] = 1;
            menu.chestTags.computeIfAbsent(key, k -> new int[27])[slot] = MarshintineLoreScrolls.tagFor(MarshintineLoreScrolls.scrollDim(veil.dimension), worldRng.nextInt(2) == 0, activeRealmSeed, wx, wy, wz, slot);
            slot++;
        }
        if (slot < 27 && worldRng.nextInt(5) == 0) {   /* v0.1.145: one old chest in five keeps an enchanted scroll */
            Map<Integer, Integer> es = MarshintineEnchantedScrolls.roll(worldRng.nextInt(10) < 6 ? 0 : worldRng.nextInt(10) < 8 ? 1 : 2, worldRng);
            if (!es.isEmpty()) { ids[slot] = MarshintineEnchantedScrolls.ENCHANTED_SCROLL; cnts[slot] = 1; menu.chestTags.computeIfAbsent(key, k -> new int[27])[slot] = MarshintineEnchants.withSet(0, es); slot++; }
        }
        if (slot < 27 && worldRng.nextInt(4) == 0) {   // v0.1.92: one old chest in four keeps an enchanted book
            int tier = worldRng.nextInt(10) < 6 ? 0 : worldRng.nextInt(10) < 8 ? 1 : 2;
            ids[slot] = MarshintineEnchants.BOOK; cnts[slot] = 1;
            menu.chestTags.computeIfAbsent(key, k -> new int[27])[slot] = MarshintineEnchants.withSet(0, MarshintineEnchants.rollBook(tier, worldRng));
        }
        if (MarshintineShatteredTower.LOOT_CROWN.equals(table)) MarshintineEonTemples.dressLoot(ids, cnts, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode()));   /* v0.1.106 the Crown Treasury */
        if (MarshintineBattleTowers.LOOT_TOP.equals(table)) MarshintineEonTemples.dressLoot(ids, cnts, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode()));   /* v0.1.101 the Golem's hoard is pristine too */
        if (MarshintineEonTemples.LOOT.equals(table)) MarshintineEonTemples.dressLoot(ids, cnts, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode()));   /* v0.1.98 temple treasure is pristine */
        if (skyRuin) MarshintineSkyGate.dressLoot(ids, cnts, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode()));
        if (veil.dimension == MarshintineNexusHub.NEXUS && MarshintineElder.LOOT_ARCHIVE.equals(table)) MarshintineElder.dress(ids, cnts, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode() ^ 0xE1DE5L));   /* v0.1.141 the Elder Tomes */
        if (veil.dimension == MarshintineSky.SKY) MarshintineSkyRelics.dress(ids, cnts, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode() ^ 0x5E1C5L), MarshintineSkyRelics.richness(table));   /* v0.1.107 Sky relics */
        boolean pristine = MarshintineShatteredTower.LOOT_CROWN.equals(table) || MarshintineBattleTowers.LOOT_TOP.equals(table) || MarshintineEonTemples.LOOT.equals(table);
        MarshintineCurses.dressLoot(ids, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode() ^ 0xC0125EL), pristine);
        MarshintineBanners.dressLoot(table, ids, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode() ^ 0xBA22E2L));
        MarshintineTrims.dressLoot(table, ids, menu.chestTags.computeIfAbsent(key, k -> new int[27]), new java.util.Random(activeRealmSeed ^ key.hashCode() ^ 0x7217E5L));   /* v0.1.154 templates of the place's own trims */   /* v0.1.153 pattern scrolls of the place's own set */   /* v0.1.152 dyed leather, and curses on old gear */
        menu.chestIds.put(key, ids); menu.chestCounts.put(key, cnts);
        InfiniteChunkWorld.Chunk ch = chunkWorld.chunks.get(InfiniteChunkWorld.key(Math.floorDiv(wx, 16), Math.floorDiv(wz, 16)));
        if (ch != null) ch.modified = true; // keep the looted chunk in the save so the chest is never re-rolled
    }



    boolean handleLochFishingRightClick() {
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        boolean wasCast = MarshintineFishingEngine.isLineCast;
        if (!wasCast && MarshintineSeas.isRod(held) && MarshintineToolWear.brokenAt(selectedSlot)) { chat.addMessage("[LOCH ANGLER] THE LINE IS SNAPPED: MEND THE ROD AT AN ANVIL"); return true; }   /* v0.1.119 */
        int[] catchRes = MarshintineFishingEngine.toggleCastOrReel(chunkWorld, px, py, pz, yaw, pitch, held);
        if (catchRes == null) return false;
        if (!wasCast && MarshintineFishingEngine.isLineCast) {   /* v0.1.116: the world, the rod and its enchantments */
            MarshintineFishingEngine.dimension = veil == null ? 0 : veil.dimension; MarshintineFishingEngine.rod = held;
            MarshintineFishingEngine.lure = heldEnch(MarshintineEnchants.LURE); MarshintineFishingEngine.luck = heldEnch(MarshintineEnchants.DEEP_LUCK); }
        if (!wasCast && MarshintineFishingEngine.isLineCast)   // remember which water the bobber landed in (biome-aware catches)
            MarshintineFishingEngine.bobberBiome = MarshintineBiomeConfig.id(BiomeProvider.getBiomeAt(activeRealmSeed, (int) Math.floor(MarshintineFishingEngine.bobberX), (int) Math.floor(MarshintineFishingEngine.bobberZ)));
        SoundEngine.playPop();
        if (catchRes[0] > 0 && catchRes[1] > 0) {
            menu.giveOrDrop(catchRes[0], catchRes[1], catchRes.length > 2 ? catchRes[2] : 0);   /* v0.1.116: a Fisher's Log keeps its book */
            if (MarshintineSeas.isRod(menu.invIds[selectedSlot])) MarshintineToolWear.use(selectedSlot, 1);   /* v0.1.119: rods wear one use a catch (the Cobalt and Sky Rods never wore, though they showed durability) */
            if (catchRes.length > 2 && catchRes[2] < 0) chat.addMessage("[LOCH ANGLER] A WATERLOGGED BOOK ON THE HOOK!");
            MarshintineItemRegistry.ItemDef cd = MarshintineItemRegistry.get(catchRes[0]);
            chat.addMessage("[LOCH ANGLER] REELED IN " + (cd == null ? "ID " + catchRes[0] : cd.displayName) + " x" + catchRes[1] + "!");
            java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
            ev.put("item", catchRes[0]); ev.put("count", catchRes[1]); ev.put("biome", MarshintineFishingEngine.bobberBiome);
            MarshintineScripting.fire("fish_caught", ev);
        } else if (MarshintineFishingEngine.isLineCast) {
            chat.addMessage("[LOCH ANGLER] LINE CAST INTO LOCH - WATCH FOR THE BOBBER DIP!");
        }
        return true;
    }

    boolean handleWaystoneRightClick(int bx, int by, int bz, byte blockId) {
        if (blockId != 7 && blockId != 49) return false;
        String res = MarshintineWaystoneEngine.interactWaystone(bx, by, bz);
        SoundEngine.playPop();
        if (res.startsWith("WARP:")) {
            MarshintineWaystoneEngine.Waystone dest = MarshintineWaystoneEngine.getSelectedDestination();
            if (dest != null) {
                px = dest.x; py = dest.y; pz = dest.z;
                peakFallY = py;
                chat.addMessage("[WAYSTONE] WARPED TO " + dest.name + "!");
            }
        } else {
            chat.addMessage("[WAYSTONE] " + res);
        }
        return true;
    }

    boolean handleBerryBushRightClick(int bx, int by, int bz, byte blockId) {
        if (blockId != 101) return false;
        int picked = MarshintineForagingEngine.harvestBerryBush(chunkWorld, bx, by, bz);
        if (picked > 0) {
            SoundEngine.playPop();
            menu.giveOrDrop(102, picked);
            RecipeUnlockJournal.unlock("Sweet Roseberries (102)", "FORAGING");
            chat.addMessage("[FORAGING] HARVESTED SWEET ROSEBERRIES x" + picked + " (BUSH WILL REGROW)");
            return true;
        }
        return false;
    }

    boolean handleFarmingRightClick(int bx, int by, int bz) {
        int heldItem = menu.invIds[selectedSlot] & 0xFFFF;
        if (chunkWorld.getBlock(bx, by, bz) == 27 && (GameOptions.isDown(org.lwjgl.glfw.GLFW.glfwGetCurrentContext(), GameOptions.Key.SNEAK) ? org.lwjgl.glfw.GLFW.GLFW_PRESS : 0) == org.lwjgl.glfw.GLFW.GLFW_PRESS) { String shipMsg = MarshintineShippingAndMarket.tryShipHeldProduce(menu, selectedSlot); if (shipMsg != null) { SoundEngine.playPop(); chat.addMessage("[SHIPPING BIN] " + shipMsg); return true; } }
        int splashed = MarshintineFertilizerAndWatering.tryWateringCanSplash(bx, by, bz, heldItem); if (splashed > 0) { SoundEngine.playPop(); chat.addMessage("[WATERING CAN] HYDRATED " + splashed + " FARMLAND PLOTS FOR 120s!"); return true; }
        if (MarshintineFarmingEngine.isTilled(bx, by, bz)) {   /* v0.1.134: per world */ String fertMsg = MarshintineFertilizerAndWatering.tryApplySoilFertilizer(bx, by, bz, heldItem); if (fertMsg != null) { SoundEngine.playPop(); menu.invCounts[selectedSlot]--; if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; } chat.addMessage("[FERTILIZER] APPLIED " + fertMsg); return true; } }
        int held = menu.invIds[selectedSlot] & 0xFFFF;

        // 1. Harvest mature crop if targeted
        int[] harvest = MarshintineFarmingEngine.tryHarvestCrop(chunkWorld, bx, by, bz);
        if (harvest != null) {
            SoundEngine.playPop();
            int hvm = MarshintineEloyion.harvestMultiplier(menu.armorIds, worldRng);   /* v0.1.110 */
            if (harvest[0] > 0 && harvest[1] > 0) menu.giveOrDrop(harvest[0], harvest[1] * hvm);
            if (harvest[2] > 0 && harvest[3] > 0) menu.giveOrDrop(harvest[2], harvest[3]);
            chat.addMessage("[FARMING] HARVESTED MATURE CROP!");
            return true;
        }

        // 2. Fertilize growing crop with Highland Amethyst (86) or Sulfur Stone (96)
        if (MarshintineFarmingEngine.tryFertilize(chunkWorld, bx, by, bz, held)) {
            SoundEngine.playPop();
            menu.invCounts[selectedSlot]--;
            if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
            chat.addMessage("[FARMING] FERTILIZED CROP (+1 GROWTH STAGE)!");
            return true;
        }

        // 3. Plant seeds/saplings on top of targeted soil block
        String plantedMsg = MarshintineFarmingEngine.tryPlantCrop(chunkWorld, bx, by, bz, held);
        if (plantedMsg != null) {
            SoundEngine.playPop();
            menu.invCounts[selectedSlot]--;
            if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
            chat.addMessage("[FARMING] " + plantedMsg);
            return true;
        }

        // 4. Till Grass/Dirt/Moss into Farmland with Shovel (17), Excavator (90), Hammer (89) or Stick (12)
        if (MarshintineFarmingEngine.tryTillSoil(chunkWorld, bx, by, bz, held)) {
            SoundEngine.playPop();
            boolean wet = MarshintineFarmingEngine.isHydrated(chunkWorld, bx, by, bz);
            chat.addMessage(wet ? "[FARMING] TILLED HYDRATED FARMLAND (2.5x GROWTH)" : "[FARMING] TILLED DRY FARMLAND (PLACE NEAR LOCH WATER)");
            return true;
        }
        return false;
    }

    boolean handleAnimalHusbandryRightClick() {
        int held = menu.invIds[selectedSlot] & 0xFFFF;

        // 1. Check ExtendedFauna (Chickens breeding & baby feeding)
        String msg = MarshintineHusbandryEngine.tryInteractAnimals(px, py, pz, yaw, pitch, menu, selectedSlot);
        if (msg != null) {
            SoundEngine.playPop();
            chat.addMessage(msg);
            return true;
        }

        // 2. v0.1.203: breeding is in MarshintineBreeding (feed two of a kind, and they find each other)
        return MarshintineBreeding.rightClick(this);
    }
}
