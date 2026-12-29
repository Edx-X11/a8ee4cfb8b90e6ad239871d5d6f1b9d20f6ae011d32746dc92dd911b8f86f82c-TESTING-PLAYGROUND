package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.210: feral goats, drinking horns and the 27 horns.
 * <ul>
 *   <li><b>Feral goats</b> (kind 50), like the wild goats of Skye: long shaggy coats in white, black, brown or
 *       piebald, beards, golden eyes. They live high on the crags and peaks (and now and then on the moor), in herds
 *       of two to four with one billy. They're wary of you, leap up ledges two blocks high, and the billy, with his
 *       great swept-back horns, will lower his head and charge if you crowd him or strike him. Now and then a goat
 *       sheds a <b>Goat Horn</b> (billies more often). They come to wheat, oats and kail, and breed like the others.</li>
 *   <li><b>Drinking Horn</b>: a Goat Horn and Coo Leather. Fill it at the crafting table with wheat (ale), sugar
 *       (mead), wheat and charcoal (whisky), or a potion: it holds three drafts (two of a potion). Ale feeds you a
 *       little, mead heals a little, whisky keeps the cold out for three minutes, a potion works as the potion.</li>
 *   <li><b>The 27 horns</b>: a Goat Horn and one thing more at the crafting table make a horn to blow. Each sounds
 *       its own note and does its own thing: call the coos, the sheep or the hens to you, rally your wolves, call your
 *       garron, scatter monsters, bring the starbells down, or work like a potion for you. Blow it by using it; a horn
 *       needs eight seconds to be blown again.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineGoats {
    private MarshintineGoats() {}

    public static final int GOAT = 50;
    public static final int GOAT_HORN = 1234, DRINKING_HORN = 1235, FILLED_HORN = 1236, FIRST_HORN = 1237;
    /** Mob sheet tiles 210..217. */
    public static final int G_WHITE = 210, G_BLACK = 211, G_BROWN = 212, G_HORN = 213, G_HOOF = 214, G_EYE = 215, G_NOSE = 216, G_SHAG = 217, M_FIRST = 210, M_LAST = 217;
    /** v0.1.211 long locks in each coat colour, and the pink of an ear (creature sheet tiles 222..225). */
    public static final int G_LOCK_WHITE = 222, G_LOCK_BLACK = 223, G_LOCK_BROWN = 224, G_EAR_IN = 225, M2_FIRST = 222, M2_LAST = 225;
    /** v0.1.211 a grown goat stands about as tall as a sheep: the model is drawn 1.45 times its old size. */
    public static final float SIZE = 1.45f;
    public static final String[] COATS = {"WHITE", "BLACK", "BROWN", "PIEBALD"};
    /** Coat bit for a billy. */
    public static final int BILLY = 16;

    // ---- the horns ----------------------------------------------------------------------------------------------------
    public static final int CALL = 0, WOLVES = 1, GARRON = 2, SCARE = 3, STARBELL = 4, POTION = 5, WARMTH = 6, HEAL = 7, FARM = 8, PETS = 9;
    /** {key, name, ingredient description, effect, parameter, ingredient id, note (Hz), band colour}. */
    public static final Object[][] HORNS = {
            {"byre_horn", "HORN OF THE BYRE", "Wheat", CALL, MarshintinePassiveMobs.COO, 155, 196.0, 0xC89A3C},
            {"fold_horn", "HORN OF THE FOLD", "Heather Dye", CALL, MarshintinePassiveMobs.BAA, 216, 220.0, 0x9A5AB0},
            {"henwife_horn", "HEN-WIFE'S HORN", "an Egg", CALL, -2, 154, 294.0, 0xE8DCC0},
            {"stalkers_horn", "STALKER'S HORN", "Raw Venison", CALL, MarshintineWildlife.DEER, 219, 165.0, 0x8A4A30},
            {"selkie_call", "SELKIE CALL", "a Loch Trout", CALL, MarshintineWildlife.SEAL, 46, 247.0, 0x4A7A9A},
            {"pack_horn", "PACK HORN", "a Bone", WOLVES, 0, 215, 147.0, 0xD8D0C0},
            {"drovers_horn", "DROVER'S HORN", "Iron Scraps", GARRON, 0, 276, 175.0, 0x6E6A64},
            {"herd_horn", "HERD HORN", "a Rope Coil", CALL, GOAT, 371, 185.0, 0xB0905A},
            {"racing_horn", "RACING HORN", "Sugar", POTION, 2, 145, 330.0, 0xF0F0F0},
            {"lantern_horn", "LANTERN HORN", "Glow Dust", POTION, 0, 185, 262.0, 0xF2D25A},
            {"selkie_horn", "SELKIE HORN", "Jellyfish Biolume", POTION, 1, 298, 233.0, 0x5ACAE0},
            {"frost_horn", "FROST HORN", "a Skeer Shard", POTION, 5, 273, 277.0, 0xBCE8F4},
            {"healers_horn", "HEALER'S HORN", "Sweet Roseberries", HEAL, 0, 102, 349.0, 0xD8406A},
            {"hearth_horn", "HEARTH HORN", "Charcoal", WARMTH, 0, 27, 156.0, 0x3A3632},
            {"war_horn", "WAR HORN", "Flint", SCARE, 14, 141, 131.0, 0x7A2A24},
            {"thunder_horn", "THUNDER HORN", "a Sulfur Crystal", SCARE, 24, 196, 110.0, 0xE8D040},
            {"starbell_horn", "STARBELL HORN", "Glimmer Dust", STARBELL, 0, -3, 392.0, 0xE0B4F0},
            {"puffin_whistle", "PUFFIN WHISTLE", "a Feather", CALL, MarshintineWildlife.PUFFIN, 142, 440.0, 0xF07A2A},
            {"fox_horn", "FOX HORN", "Rowan Berries", CALL, MarshintineFauna.FOX, -4, 311.0, 0xD8702A},
            {"hare_horn", "HARE HORN", "Oats", CALL, MarshintineFauna.HARE, -5, 370.0, 0xB09A7A},
            {"squirrel_horn", "SQUIRREL HORN", "an Apple", CALL, MarshintineFauna.SQUIRREL, -6, 415.0, 0xB4502A},
            {"shepherds_horn", "SHEPHERD'S HORN", "String", FARM, 0, 140, 208.0, 0xE8E4D8},
            {"wood_horn", "WOOD HORN", "a Moss Clump", CALL, MarshintineFauna.BADGER, 279, 139.0, 0x5A7A3A},
            {"crystal_horn", "CRYSTAL HORN", "a Rose Crystal Shard", POTION, 0, 186, 523.0, 0xF4A8CC},
            {"iron_horn", "IRON HORN", "a Cobalt Ingot", SCARE, 18, 85, 123.0, 0x4A5A8A},
            {"gold_horn", "GOLD HORN", "a Rose Gold Ingot", PETS, 0, 87, 262.0, 0xE8B05A},
            {"antidote_horn", "ANTIDOTE HORN", "a Venom Gland", POTION, 4, 299, 196.0, 0x7AC04A}};
    public static final int LAST = FIRST_HORN + HORNS.length - 1;

    public static boolean owns(int id) { return id >= GOAT_HORN && id <= LAST; }
    public static boolean isHorn(int id) { return id >= FIRST_HORN && id <= LAST; }

    /** The ingredient that makes a horn (some come from other modules). */
    public static int ingredient(int horn) {
        int v = (int) HORNS[horn][5];
        return switch (v) {
            case -3 -> MarshintineBreeding.GLIMMER_DUST;
            case -4 -> MarshintineWoods.ROWAN_BERRIES;
            case -5 -> MarshintineLarder.OATS;
            case -6 -> 24;   /* apple */
            default -> v;
        };
    }

    // ---- recipes --------------------------------------------------------------------------------------------------------
    static final int LEATHER = 184, WHEAT = 155, SUGAR = 145, CHARCOAL = 27;

    /** The untagged recipes: a Drinking Horn, and the 27 horns (a Goat Horn and one thing more, in any two cells). */
    public static int[] recipe(int[] p, int h, int w) {
        int n = 0, a = 0, b = 0;
        for (int v : p) if (v != 0) { if (n == 0) a = v & 0xFFFF; else b = v & 0xFFFF; n++; }
        if (n != 2) return null;
        if (a != GOAT_HORN && b == GOAT_HORN) { int t = a; a = b; b = t; }
        if (a != GOAT_HORN) return null;
        if (b == LEATHER) return new int[]{DRINKING_HORN, 1};
        for (int i = 0; i < HORNS.length; i++) if (ingredient(i) == b) return new int[]{FIRST_HORN + i, 1};
        return null;
    }

    /** Contents of a filled horn's tag: low 4 bits what (1 ale, 2 mead, 3 whisky, 4..9 the potions 0..5), next 2 drafts. */
    public static final int ALE = 1, MEAD = 2, WHISKY = 3, POTION0 = 4;
    public static int tagOf(int what, int drafts) { return (what & 15) | ((drafts & 3) << 4); }
    public static int what(int tag) { return tag & 15; }
    public static int drafts(int tag) { return (tag >> 4) & 3; }
    public static String contents(int tag) {
        int w = what(tag);
        if (w == ALE) return "HEATHER ALE"; if (w == MEAD) return "MEAD"; if (w == WHISKY) return "WHISKY";
        if (w >= POTION0 && w < POTION0 + 6) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(MarshintineAlchemy.POTION0 + w - POTION0); return d == null ? "A POTION" : d.displayName; }
        return "NOTHING";
    }

    /** Filling a Drinking Horn at the crafting table (shapeless): the result carries what it holds in its tag. */
    public static int[] craft(int[] grid, int[] tags) {
        int horn = 0, wheat = 0, sugar = 0, coal = 0, potion = -1, other = 0;
        for (int v : grid) {
            if (v == 0) continue;
            int id = v & 0xFFFF;
            if (id == DRINKING_HORN) horn++;
            else if (id == WHEAT) wheat++;
            else if (id == SUGAR) sugar++;
            else if (id == CHARCOAL) coal++;
            else if (MarshintineAlchemy.isPotion(id)) { if (potion >= 0) other++; potion = id - MarshintineAlchemy.POTION0; }
            else other++;
        }
        if (horn != 1 || other > 0) return null;
        if (potion >= 0 && wheat == 0 && sugar == 0 && coal == 0) return new int[]{FILLED_HORN, 1, tagOf(POTION0 + potion, 2)};
        if (potion >= 0) return null;
        if (wheat == 1 && coal == 1 && sugar == 0) return new int[]{FILLED_HORN, 1, tagOf(WHISKY, 3)};
        if (wheat == 1 && coal == 0 && sugar == 0) return new int[]{FILLED_HORN, 1, tagOf(ALE, 3)};
        if (sugar == 1 && wheat == 0 && coal == 0) return new int[]{FILLED_HORN, 1, tagOf(MEAD, 3)};
        return null;
    }

    // ---- using them -------------------------------------------------------------------------------------------------------
    static float cooldown = 0f;
    /** Animals called by a horn, and how long they keep coming. */
    static final Map<MarshintineGameApp.MobEntity, Float> CALLED = new WeakHashMap<>();
    /** A charging billy's push on the player, waiting for the game to apply it. */
    static double pushX, pushZ;

    /** Whether a horn has called this animal (it comes to you, whatever it was doing). */
    public static boolean called(MarshintineGameApp.MobEntity m) { Float t = CALLED.get(m); return t != null && t > 0; }

    /** Using a horn, a drinking horn or a filled one. */
    public static boolean rightClick(MarshintineGameApp app) {
        int slot = app.selectedSlot;
        if (app.menu.invCounts[slot] <= 0) return false;
        int id = app.menu.invIds[slot] & 0xFFFF;
        if (id == FILLED_HORN) { drink(app, slot); return true; }
        if (id == DRINKING_HORN) { app.chat.addMessage("FILL IT AT THE CRAFTING TABLE: WHEAT FOR ALE, SUGAR FOR MEAD, WHEAT AND CHARCOAL FOR WHISKY, OR A POTION"); return true; }
        if (!isHorn(id)) return false;
        if (cooldown > 0) { app.chat.addMessage("YOU'RE STILL OUT OF BREATH"); return true; }
        cooldown = 8f;
        blow(app, id - FIRST_HORN);
        app.swingTimer = 1f;
        return true;
    }

    static void drink(MarshintineGameApp app, int slot) {
        int tag = app.menu.invTags[slot], w = what(tag), left = drafts(tag);
        if (left <= 0) { app.menu.invIds[slot] = DRINKING_HORN; app.menu.invTags[slot] = 0; return; }
        String name = contents(tag);
        if (w == ALE) app.hungerState.eat(3, 0.6f);
        else if (w == MEAD) app.playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, app.playerHealth + 4);
        else if (w == WHISKY) MarshintineCozy.warmLeft = Math.max(MarshintineCozy.warmLeft, 180f);
        else if (w >= POTION0 && w < POTION0 + 6) app.veil.drink(w - POTION0);
        left--;
        if (left <= 0) { app.menu.invIds[slot] = DRINKING_HORN; app.menu.invTags[slot] = 0; }
        else app.menu.invTags[slot] = tagOf(w, left);
        app.chat.addMessage("YOU DRINK FROM THE HORN: " + name + (left > 0 ? " (" + left + " LEFT)" : " (EMPTY)"));
        SoundEngine.playSplash();
        app.feat("horn_drunk");
    }

    /** Blowing horn {@code i}: its note, then what it does. */
    static void blow(MarshintineGameApp app, int i) {
        Object[] h = HORNS[i];
        int effect = (int) h[3], param = (int) h[4];
        SoundEngine.playHorn((double) h[6]);
        String said;
        switch (effect) {
            case CALL -> {
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) if (callable(m, param) && near(app, m, 64)) { CALLED.put(m, 25f); n++; }
                said = n == 0 ? "NOTHING ANSWERS" : n == 1 ? "ONE ANSWERS THE CALL" : n + " ANSWER THE CALL";
            }
            case FARM -> {
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) if ((m.kind == MarshintinePassiveMobs.COO || m.kind == MarshintinePassiveMobs.BAA || m.kind == MarshintinePassiveMobs.CHICKEN
                        || m.kind == MarshintinePassiveMobs.DUCK || m.kind == GOAT) && near(app, m, 64)) { CALLED.put(m, 25f); n++; }
                said = n == 0 ? "THE HILLS ARE QUIET" : "THE BEASTS COME DOWN TO YOU (" + n + ")";
            }
            case WOLVES -> {
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineWildlife.WOLF && m.tamed && near(app, m, 96)) { m.sitting = false; CALLED.put(m, 20f); n++; }
                said = n == 0 ? "NO PACK OF YOURS HEARS IT" : "YOUR PACK COMES RUNNING (" + n + ")";
            }
            case GARRON -> {
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineLeads.GARRON && m.bond && near(app, m, 128)) { CALLED.put(m, 30f); n++; }
                said = n == 0 ? "NO GARRON OF YOURS HEARS IT" : "YOUR GARRON LIFTS ITS HEAD AND COMES";
            }
            case PETS -> {
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) if ((m.tamed || m.bond) && near(app, m, 128)) { m.sitting = false; CALLED.put(m, 30f); n++; }
                said = n == 0 ? "NONE OF YOURS HEARS IT" : "ALL YOURS COME TO YOU (" + n + ")";
            }
            case SCARE -> {
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) {
                    if (!MarshintineHostiles.isHostile(m.kind) || MarshintineBosses.isBoss(m.kind)) continue;
                    double dx = m.x - app.px, dz = m.z - app.pz, d = Math.hypot(dx, dz);
                    if (d > param || d < 1e-3) continue;
                    double k = (param - d) / param * 9 + 3;
                    m.vx += dx / d * k; m.vz += dz / d * k; m.vy = Math.max(m.vy, 3.5); n++;
                }
                said = n == 0 ? "THE NOTE ROLLS AWAY OVER THE HILLS" : "THE NOTE SCATTERS THEM (" + n + ")";
            }
            case STARBELL -> {
                boolean night = Math.cos(app.worldTime * Math.PI * 2.0) < -0.2;
                int n = 0;
                for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineFauna.STARBELL) { m.hover = app.py + 5; n++; }
                if (n == 0 && night && app.veil.dimension == MarshintineMistyVeil.OVERWORLD) {
                    MarshintineGameApp.MobEntity s = new MarshintineGameApp.MobEntity(MarshintineFauna.STARBELL, app.px + 4, app.py + 14, app.pz + 4);
                    s.hover = app.py + 6; app.mobs.add(s); n = 1;
                }
                said = n == 0 ? "THE STARBELLS ONLY HEAR IT AT NIGHT" : "A STARBELL DRIFTS DOWN TO YOU";
            }
            case POTION -> { app.veil.drink(param); if (i == 23) app.veil.drink(2); said = "YOU FEEL IT IN YOUR CHEST"; }
            case WARMTH -> { MarshintineCozy.warmLeft = Math.max(MarshintineCozy.warmLeft, 120f); said = "A WARMTH SPREADS THROUGH YOU"; }
            case HEAL -> {
                app.playerHealth = Math.min(ToolAttributeSystem.maxPlayerHealth, app.playerHealth + 3);
                for (MarshintineGameApp.MobEntity m : app.mobs) if ((m.tamed || m.bond) && near(app, m, 16)) m.hp = Math.min((float) MarshintineMobTuning.maxHp(m.kind), Math.max(m.hp, 0) + 6);
                said = "THE NOTE SOOTHES YOU AND YOURS";
            }
            default -> said = "";
        }
        if (!said.isEmpty()) app.chat.addMessage((String) h[1] + ": " + said);
        app.feat("horn_blown");
    }

    static boolean near(MarshintineGameApp app, MarshintineGameApp.MobEntity m, double r) { return Math.hypot(m.x - app.px, m.z - app.pz) <= r && Math.abs(m.y - app.py) < 40; }
    static boolean callable(MarshintineGameApp.MobEntity m, int param) {
        if (param == -2) return m.kind == MarshintinePassiveMobs.CHICKEN || m.kind == MarshintinePassiveMobs.DUCK;
        return m.kind == param && !MarshintineHostiles.isHostile(m.kind);
    }

    // ---- the goats --------------------------------------------------------------------------------------------------------
    public static boolean billy(MarshintineGameApp.MobEntity m) { return (m.coat & BILLY) != 0 && !m.baby; }

    /** A goat's steering: wary of you, a leaper up ledges, and the billy charges when crowded or struck. -1 never. */
    public static double steer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, float dt) {
        m.driven = false;
        double dx = px - m.x, dz = pz - m.z, dist = Math.hypot(dx, dz);
        if (m.timer > 0) m.timer = Math.max(0f, m.timer - dt);
        if (m.attackCooldown > 0) m.attackCooldown = Math.max(0f, m.attackCooldown - dt);
        boolean food = MarshintineBreeding.likes(m.kind, MarshintineBreeding.held);
        if (billy(m)) {
            if (m.hurtTimer > 0.3f) m.timer = 6f;                                                   /* struck: he's coming */
            else if (!food && dist < 4.5 && Math.abs(py - m.y) < 2 && m.timer <= 0 && m.attackCooldown <= 0 && rng.nextFloat() < dt * 0.25f) m.timer = 4f;   /* crowded */
            if (m.timer > 0 && dist < 20 && m.leash == 0) {
                m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = px; m.targetZ = pz;
                if (dist < 1.5 && Math.abs(py - m.y) < 1.8 && m.attackCooldown <= 0) {
                    m.attackCooldown = 3f; m.timer = 0f;
                    if (GameOptions.effectiveDifficulty() > 0) { MarshintinePassiveMobs.pendingPlayerDamage += 2; MarshintinePassiveMobs.lastAttacker = m; }
                    double l = Math.max(0.01, dist); pushX += dx / l * 7.0; pushZ += dz / l * 7.0;
                    SoundEngine.playMachine("piston_out", 0); m.vy = Math.max(m.vy, 2.0);
                }
                return 2.7;
            }
        }
        double s = !food && !called(m) ? MarshintineFauna.flee(m, dx, dz, dist, py, false, billy(m) ? 3.5 : 6, 2.1) : 1.0;
        /* ledges: when the way ahead is a step or two up, a goat simply leaps it */
        if (m.onGround && m.walkAmount > 0.15f) {
            double r = Math.toRadians(m.yaw), ax = m.x + Math.sin(r) * 0.7, az = m.z - Math.cos(r) * 0.7;
            boolean step1 = MarshintinePassiveMobs.collides(w, ax, m.y + 0.2, az), step2 = MarshintinePassiveMobs.collides(w, ax, m.y + 1.2, az), clear = !MarshintinePassiveMobs.collides(w, ax, m.y + 2.2, az);
            if (step1 && step2 && clear) m.vy = 7.6;
            else if (step1 && !step2) m.vy = Math.max(m.vy, 5.2);
            else if (rng.nextFloat() < dt * 0.05f) m.vy = 4.0;   /* a skip for the joy of it */
        }
        return s;
    }

    /** Once a frame: calls wear off, a billy's push lands, goats shed horns now and then. */
    public static void tick(MarshintineGameApp app, float dt) {
        if (cooldown > 0) cooldown = Math.max(0f, cooldown - dt);
        for (Iterator<Map.Entry<MarshintineGameApp.MobEntity, Float>> it = CALLED.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<MarshintineGameApp.MobEntity, Float> e = it.next();
            float t = e.getValue() - dt;
            MarshintineGameApp.MobEntity m = e.getKey();
            if (t <= 0 || !app.mobs.contains(m) || Math.hypot(m.x - app.px, m.z - app.pz) < 2.5) it.remove();
            else e.setValue(t);
        }
        if (pushX != 0 || pushZ != 0) { app.vx += pushX; app.vz += pushZ; app.vy = Math.max(app.vy, 4.0); pushX = 0; pushZ = 0; }
        for (MarshintineGameApp.MobEntity m : app.mobs) {
            if (m.kind != GOAT || m.baby || Math.hypot(m.x - app.px, m.z - app.pz) > 48) continue;
            if (app.worldRng.nextFloat() < dt / (billy(m) ? 480f : 960f)) {
                app.drops.add(new MarshintineGameApp.ItemDrop(GOAT_HORN, m.x, m.y + 0.5, m.z));
                app.feat("goat_horn_found");
            }
        }
    }

    /** Herds of two to four on the crags and peaks (a few on the moor), each with one billy. */
    public static boolean spawn(MarshintineGameApp app, double sx, double sz, int surf, BiomeProvider.Biome b) {
        boolean high = b == BiomeProvider.Biome.WINDSWEPT_CRAGS || b == BiomeProvider.Biome.SNOWY_CRAGS || b == BiomeProvider.Biome.ALPINE_CLOUD_PEAKS;
        boolean moor = b == BiomeProvider.Biome.HEATHER_MOORLAND && surf > InfiniteChunkWorld.SEA_LEVEL + 24;
        Random r = app.worldRng;
        if (!(high && r.nextInt(6) == 0) && !(moor && r.nextInt(18) == 0)) return false;
        int already = 0; for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == GOAT) already++;
        if (already >= 8) return false;
        int n = 2 + r.nextInt(3), coat = r.nextInt(4);
        for (int k = 0; k < n; k++) {
            boolean kid = k == n - 1 && n > 2 && r.nextInt(2) == 0;
            MarshintineGameApp.MobEntity m = app.addOnGround(GOAT, sx + r.nextDouble() * 5 - 2.5, sz + r.nextDouble() * 5 - 2.5, surf, kid);
            if (m == null) continue;
            int c = r.nextInt(4) == 0 ? r.nextInt(4) : coat;
            m.coat = c | (k == 0 ? BILLY : 0);
        }
        return true;
    }

    /** A goat that falls leaves a horn one time in three (always, a billy). */
    public static void died(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        if (m.kind != GOAT || m.baby) return;
        if (billy(m) || app.worldRng.nextInt(3) == 0) app.drops.add(new MarshintineGameApp.ItemDrop(GOAT_HORN, m.x, m.y + 0.4, m.z));
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------------
    static void b(float x0, float y0, float z0, float x1, float y1, float z1, int t) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, t); }
    static int coatTile(MarshintineGameApp.MobEntity m, boolean front) {
        int c = m.coat & 3;
        if (c == 3) return front ? G_WHITE : G_BLACK;
        return c == 1 ? G_BLACK : c == 2 ? G_BROWN : G_WHITE;
    }

    static int lockTile(MarshintineGameApp.MobEntity m, boolean front) {
        int c = coatTile(m, front);
        return c == G_BLACK ? G_LOCK_BLACK : c == G_BROWN ? G_LOCK_BROWN : G_LOCK_WHITE;
    }

    /**
     * v0.1.211 the goat in full: jointed legs with split hooves and shaggy breeches, a barrel body with a shoulder hump,
     * long locks down the flanks and belly that sway as it walks, a maned neck, a long face with nose, nostrils, mouth
     * and a chewing jaw, golden eyes under a brow, drooping ears pink inside, a beard in locks, ridged horns and a
     * flicking tail. Babies are scaled by the creature renderer.
     */
    public static void draw(MarshintineGameApp.MobEntity m) {
        float t = MarshintineFauna.time(m);
        boolean bil = billy(m);
        int coat = coatTile(m, false), fore = coatTile(m, true), lock = lockTile(m, false), foreLock = lockTile(m, true);
        glScalef(SIZE, SIZE, SIZE);
        /* legs: thigh, knee, cannon and a split hoof */
        float ph = m.walkPhase * 1.2f, wa = m.walkAmount;
        float[][] L = {{-0.105f, -0.27f, 0f, 0}, {0.105f, -0.27f, (float) Math.PI, 0}, {-0.105f, 0.27f, (float) Math.PI, 1}, {0.105f, 0.27f, 0f, 1}};
        for (float[] l : L) {
            boolean hind = l[3] > 0;
            float sw = (float) Math.sin(ph + l[2]), bend = Math.max(0f, (float) Math.cos(ph + l[2])) * 38f * wa;
            int up = hind ? coat : fore, upLock = hind ? lock : foreLock;
            glPushMatrix(); glTranslatef(l[0], 0.42f, l[1]); glRotatef(sw * 30f * wa + (hind ? -14f : 0f), 1, 0, 0);
            b(-0.045f, -0.21f, -0.045f, 0.045f, 0.01f, 0.045f, up);
            b(-0.058f, -0.15f, -0.055f, 0.058f, 0.0f, 0.058f, upLock);                       /* shaggy breeches */
            glTranslatef(0f, -0.21f, 0f); glRotatef(hind ? 14f + bend * 0.8f : -bend, 1, 0, 0);
            b(-0.04f, -0.02f, -0.042f, 0.04f, 0.02f, 0.042f, up);                              /* the knee */
            b(-0.03f, -0.18f, -0.03f, 0.03f, 0f, 0.03f, up);
            b(-0.034f, -0.15f, 0.022f, -0.008f, -0.125f, 0.04f, G_HOOF);                       /* dewclaw */
            b(-0.036f, -0.21f, -0.045f, -0.003f, -0.17f, 0.03f, G_HOOF);                       /* the two halves of the hoof */
            b(0.003f, -0.21f, -0.045f, 0.036f, -0.17f, 0.03f, G_HOOF);
            glPopMatrix();
        }
        /* the body */
        float breathe = (float) Math.sin(t * 1.6f) * 0.006f;
        b(-0.17f, 0.38f + breathe, -0.34f, 0.17f, 0.64f + breathe, 0.36f, coat);              /* barrel */
        b(-0.15f, 0.63f + breathe, -0.3f, 0.15f, 0.68f + breathe, 0.32f, coat);               /* rounded back */
        b(-0.14f, 0.34f, -0.26f, 0.14f, 0.39f, 0.28f, coat);                                   /* belly */
        b(-0.18f, 0.42f, -0.4f, 0.18f, 0.7f, -0.12f, fore);                                    /* deep shoulders */
        b(-0.12f, 0.69f, -0.36f, 0.12f, 0.74f, -0.16f, foreLock);                              /* the hump over the withers */
        b(-0.165f, 0.4f, 0.14f, 0.165f, 0.63f, 0.4f, coat);                                    /* rump */
        /* long locks down the flanks and under the belly, swaying as it walks */
        float sway = (float) Math.sin(m.walkPhase * 1.2f) * 0.02f * wa;
        for (int sd = -1; sd <= 1; sd += 2) for (int k = 0; k < 6; k++) {
            float z0 = -0.34f + k * 0.12f, len = 0.17f + ((k * 7 + (sd > 0 ? 1 : 0)) % 3) * 0.045f, s2 = sway * (k % 2 == 0 ? 1 : -1) * sd;
            float x0 = sd < 0 ? -0.198f : 0.168f;
            b(x0, 0.6f - len + s2, z0, x0 + 0.03f, 0.62f, z0 + 0.11f, k < 2 ? foreLock : lock);
        }
        for (int k = 0; k < 5; k++) {
            float x0 = -0.13f + k * 0.055f;
            b(x0, 0.27f + sway * (k % 2 == 0 ? 1 : -1), -0.22f, x0 + 0.05f, 0.35f, 0.24f, lock);
        }
        /* the tail, flicking now and then */
        float flick = (float) Math.max(0, Math.sin(t * 1.3f) - 0.6) * 90f;
        glPushMatrix(); glTranslatef(0f, 0.64f, 0.39f); glRotatef(-30f - flick, 1, 0, 0);
        b(-0.035f, 0f, -0.03f, 0.035f, 0.08f, 0.03f, coat);
        b(-0.03f, 0.07f, -0.035f, 0.03f, 0.12f, 0.025f, lock);
        glPopMatrix();
        /* the neck and head: head up, looking about, down to graze */
        glPushMatrix(); glTranslatef(0f, 0.62f, -0.34f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(-28f + m.graze * 70f, 1, 0, 0);
        b(-0.085f, -0.06f, -0.2f, 0.085f, 0.16f, 0.04f, fore);                                 /* neck */
        b(-0.035f, 0.15f, -0.2f, 0.035f, 0.21f, 0.05f, foreLock);                              /* its mane */
        b(-0.07f, -0.1f, -0.16f, 0.07f, -0.04f, 0.02f, foreLock);                              /* the ruff under the throat */
        glTranslatef(0f, 0.14f, -0.18f); glRotatef(40f - m.graze * 20f, 1, 0, 0);
        b(-0.09f, -0.07f, -0.19f, 0.09f, 0.08f, 0.02f, fore);                                  /* skull */
        b(-0.075f, 0.075f, -0.17f, 0.075f, 0.1f, -0.01f, fore);                                /* the crown of the head */
        b(-0.065f, -0.08f, -0.3f, 0.065f, 0.03f, -0.17f, fore);                                /* long face */
        b(-0.05f, -0.075f, -0.345f, 0.05f, 0.01f, -0.29f, fore);                               /* muzzle */
        b(-0.042f, -0.045f, -0.352f, 0.042f, 0.008f, -0.343f, G_NOSE);                         /* the nose pad */
        b(-0.034f, -0.03f, -0.355f, -0.016f, -0.012f, -0.35f, G_HOOF);                         /* nostrils */
        b(0.016f, -0.03f, -0.355f, 0.034f, -0.012f, -0.35f, G_HOOF);
        float chew = (float) Math.max(0, Math.sin(t * 6f)) * 0.012f * (m.graze > 0.3f ? 1 : 0);
        b(-0.046f, -0.07f, -0.351f, 0.046f, -0.064f, -0.3f, G_HOOF);                          /* the line of the mouth */
        b(-0.045f, -0.11f - chew, -0.33f, 0.045f, -0.07f - chew, -0.19f, fore);               /* lower jaw, chewing */
        /* the beard in three locks; a billy's is long */
        float beard = bil ? 0.17f : 0.09f;
        for (int k = -1; k <= 1; k++)
            b(k * 0.022f - 0.012f, -0.11f - chew - beard * (k == 0 ? 1f : 0.8f), -0.3f, k * 0.022f + 0.012f, -0.1f - chew, -0.24f, k == 0 ? G_SHAG : foreLock);
        for (int sd = -1; sd <= 1; sd += 2) {
            float ex = sd < 0 ? -0.096f : 0.088f;
            b(ex, -0.005f, -0.155f, ex + 0.008f, 0.035f, -0.11f, G_EYE);                        /* golden eyes with bar pupils */
            b(sd < 0 ? -0.098f : 0.075f, 0.035f, -0.165f, sd < 0 ? -0.075f : 0.098f, 0.05f, -0.1f, fore);   /* the brow */
            float earFlick = (float) Math.max(0, Math.sin(t * 0.9f + sd * 1.7f) - 0.93) * 300f;
            glPushMatrix(); glTranslatef(sd * 0.09f, 0.045f, -0.06f); glRotatef(sd * 70f, 0, 0, 1); glRotatef(18f + earFlick, 1, 0, 0);
            b(-0.03f, 0f, -0.022f, 0.03f, 0.13f, 0.016f, fore);                                /* drooping ears */
            b(-0.02f, 0.015f, -0.026f, 0.02f, 0.115f, -0.02f, G_EAR_IN);
            glPopMatrix();
            /* horns: thick at the base and ridged; the billy's sweep back and out in a long arc, a nanny's short and curved */
            glPushMatrix(); glTranslatef(sd * 0.05f, 0.08f, -0.08f);
            b(-0.04f, -0.01f, -0.04f, 0.04f, 0.03f, 0.04f, G_HORN);
            int segs = m.baby ? 1 : bil ? 7 : 4; float len = bil ? 0.07f : 0.062f, wdt = bil ? 0.036f : 0.028f;
            glRotatef(-20f, 1, 0, 0);
            for (int k = 0; k < segs; k++) {
                b(-wdt, 0f, -wdt, wdt, len, wdt, G_HORN);
                if (k % 2 == 1) b(-wdt * 1.12f, len * 0.4f, -wdt * 1.12f, wdt * 1.12f, len * 0.6f, wdt * 1.12f, G_HORN);   /* a ridge */
                glTranslatef(0f, len * 0.92f, 0f);
                glRotatef(bil ? 22f : 30f, 1, 0, 0); glRotatef(sd * (bil ? 9f : 6f), 0, 0, 1);
                wdt *= 0.9f;
            }
            glPopMatrix();
        }
        glPopMatrix();
    }

    /** Mob sheet tiles 210..217 (16 x 16). */
    public static int texel(int t, int x, int y, double nn) {
        int n = (int) (nn * 18);
        double hair = Math.sin(x * 2.3 + Math.sin(y * 0.7) * 2.0) * 0.5 + Math.sin(y * 0.9 + x * 0.3) * 0.3;
        return switch (t) {
            case G_WHITE -> { int v = (int) (226 + hair * 14) - n; yield MarshintineFauna.rgb(v, v - 4, v - 12); }
            case G_BLACK -> { int v = (int) (40 + hair * 10) - n / 3; yield MarshintineFauna.rgb(v + 2, v, v - 2); }
            case G_BROWN -> MarshintineFauna.rgb((int) (128 + hair * 14) - n, (int) (88 + hair * 10) - n, (int) (56 + hair * 6) - n / 2);
            case G_HORN -> { boolean ring = y % 3 == 0; int v = ring ? 112 : 150 - n / 2; yield MarshintineFauna.rgb(v + 20, v + 6, v - 18); }
            case G_HOOF -> MarshintineFauna.rgb(52 - n / 3, 46 - n / 3, 40 - n / 3);
            case G_EYE -> (x > 2 && x < 13 && y > 3 && y < 12) ? ((y == 7 || y == 8) && x > 4 && x < 11 ? MarshintineFauna.rgb(18, 14, 10) : MarshintineFauna.rgb(216, 170, 52)) : MarshintineFauna.rgb(40, 32, 24);
            case G_NOSE -> MarshintineFauna.rgb(70 - n / 2, 58 - n / 2, 54 - n / 2);
            case G_LOCK_WHITE, G_LOCK_BLACK, G_LOCK_BROWN -> {   /* v0.1.211 long hair: strands running down, darker between, lighter at the tips */
                boolean gap = ((x + (int) (Math.sin(y * 0.6 + x) * 1.2)) % 4) == 0;
                double tip = y / 15.0;
                int[] base = t == G_LOCK_BLACK ? new int[]{44, 42, 40} : t == G_LOCK_BROWN ? new int[]{130, 90, 58} : new int[]{224, 218, 206};
                double f = (gap ? 0.72 : 1.0) * (0.94 + tip * 0.12) - n / 220.0;
                yield MarshintineFauna.rgb((int) (base[0] * f), (int) (base[1] * f), (int) (base[2] * f));
            }
            case G_EAR_IN -> MarshintineFauna.rgb(214 - n, 150 - n, 146 - n);
            default -> {   /* G_SHAG: long hair hanging in locks, light and dark */
                boolean lock = ((x + (int) (nn * 3)) % 3) == 0;
                int v = (int) (lock ? 92 : 132 + hair * 20) - n / 2;
                yield MarshintineFauna.rgb(v, v - 6, v - 14);
            }
        };
    }

    // ---- icons ----------------------------------------------------------------------------------------------------------
    /** Item pictures (S x S, ARGB): a curved goat horn; the drinking horn with its strap and rim; each horn with its band. */
    public static int[] iconAt(int id, int S) {
        int[] px = new int[S * S];
        boolean drinking = id == DRINKING_HORN || id == FILLED_HORN, blowing = isHorn(id);
        int band = blowing ? (int) HORNS[id - FIRST_HORN][7] : 0;
        double sc = S / 16.0;
        /* the horn: an arc from the bell (lower left) curling up to the tip (upper right), tapering */
        for (int k = 0; k <= 200; k++) {
            double u = k / 200.0;
            double ang = Math.PI * (0.95 - 0.75 * u);
            double cx = 8.2 + Math.cos(ang) * 6.0, cy = 9.2 - Math.sin(ang) * 6.0 + u * 2.2;
            double rad = 2.6 * (1 - u) + 0.5;
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                double fx = (x + 0.5) / sc, fy = (y + 0.5) / sc, d = Math.hypot(fx - cx, fy - cy);
                if (d > rad) continue;
                double shade = 1.0 - (fy - cy + rad) / (2 * rad) * 0.45;
                boolean ring = ((int) (u * 22)) % 4 == 0;
                int r = (int) ((ring ? 176 : 214) * shade - u * 60), g = (int) ((ring ? 148 : 190) * shade - u * 70), bb = (int) ((ring ? 108 : 144) * shade - u * 80);
                if (blowing && u > 0.42 && u < 0.5) { r = ((band >> 16) & 255); g = (band >> 8) & 255; bb = band & 255; r = (int) (r * shade); g = (int) (g * shade); bb = (int) (bb * shade); }
                if (drinking && u < 0.06) { r = (int) (214 * shade); g = (int) (216 * shade); bb = (int) (222 * shade); }   /* a silver rim at the mouth */
                if (blowing && u > 0.93) { r = (int) (200 * shade); g = (int) (180 * shade); bb = (int) (110 * shade); }    /* a brass mouthpiece */
                px[y * S + x] = MarshintineFauna.rgb(r, g, bb);
            }
        }
        if (drinking) {   /* a leather strap from rim to tip */
            for (int k = 0; k <= 80; k++) {
                double u = k / 80.0, fx = 3.0 + u * 10.0, fy = 4.0 + Math.sin(u * Math.PI) * -2.5 + 0.5;
                int x = (int) (fx * sc), y = (int) (fy * sc);
                for (int dy = 0; dy < Math.max(1, (int) sc); dy++) for (int dx = 0; dx < Math.max(1, (int) sc); dx++) { int xx = x + dx, yy = y + dy; if (xx >= 0 && yy >= 0 && xx < S && yy < S) px[yy * S + xx] = MarshintineFauna.rgb(112, 70, 40); }
            }
        }
        if (id == FILLED_HORN) {   /* something dark and good at the mouth */
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                double fx = (x + 0.5) / sc, fy = (y + 0.5) / sc;
                if (Math.hypot(fx - 2.6, fy - 9.0) < 1.6) px[y * S + x] = MarshintineFauna.rgb(170, 104, 40);
            }
        }
        return px;
    }
}
