package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.203: more Highland animals, a finer wolf, and the starbells.
 * <ul>
 *   <li><b>Red fox</b> (woods, meadows and moors): russet, black socks and ear backs, a white bib and a white-tipped
 *       brush; skittish, and now and then it pounces on something in the grass.</li>
 *   <li><b>Mountain hare</b> (moors, crags and snow): long black-tipped ears, long hind legs, a hopping run; it bolts
 *       when you come near, unless you bring kail, leeks or oats.</li>
 *   <li><b>Highland wildcat</b> (old woods): a big striped tabby with a blunt, black-ringed tail. Wary; win one over
 *       with fish and it follows you (use it with an empty hand to make it sit or stand).</li>
 *   <li><b>Badger</b> (woods, by night): low and broad, grey with a striped face; it trundles.</li>
 *   <li><b>Red squirrel</b> (woods): a tiny russet thing with ear tufts and a great curling tail, that sits up to
 *       nibble.</li>
 *   <li><b>Starbell</b>: a great, slow sky jelly that drifts high over the land on clear nights, its bell pulsing with
 *       soft light and its long trailing tentacles twinkling. Harmless. It sinks down to you if you hold up glimmer
 *       dust, and you can put one on a lead like a lantern on a string. It fades at dawn.</li>
 *   <li><b>Wolves</b> get a finer model (jointed legs, a deep chest and thick ruff, a long muzzle, amber eyes, ears that
 *       turn, a bushy tail that wags) and four coats: grey, timber, arctic white (in the snow) and black.</li>
 * </ul>
 */
public final class MarshintineFauna {
    private MarshintineFauna() {}

    public static final int FOX = 44, HARE = 45, WILDCAT = 46, BADGER = 47, SQUIRREL = 48, STARBELL = 49, FIRST = 44, LAST = 49;
    /** Mob sheet tiles 186..209. */
    public static final int F_FOX = 186, F_FOX_WHITE = 187, F_FOX_BLACK = 188, F_HARE = 189, F_HARE_WHITE = 190, F_CAT = 191, F_CAT_RING = 192,
            F_BADGER = 193, F_BADGER_BLACK = 194, F_BADGER_WHITE = 195, F_SQUIRREL = 196, F_SQUIRREL_CREAM = 197,
            F_BELL = 198, F_BELL_CORE = 199, F_TENTACLE = 200, F_FRILL = 201,
            W_TIMBER = 202, W_ARCTIC = 203, W_BLACK = 204, W_EYE = 205, F_CAT_EYE = 206, F_PINK = 207, F_WHISKER = 208, W_GREY = 209,
            M_FIRST = 186, M_LAST = 209;
    public static final String[] WOLF_COATS = {"GREY", "TIMBER", "ARCTIC", "BLACK"};

    public static boolean owns(int kind) { return kind >= FIRST && kind <= LAST; }
    /** Set each tick by the game: is the sun up? */
    static boolean daylight = true;

    static void b(float x0, float y0, float z0, float x1, float y1, float z1, int t) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, t); }
    static float time(MarshintineGameApp.MobEntity m) { return (float) ((System.nanoTime() % 1_000_000_000_000L) / 1e9) + (System.identityHashCode(m) % 97) * 0.37f; }

    // ---- behaviour --------------------------------------------------------------------------------------------------------
    /**
     * Steering for the new animals: the speed to use, or -1 when the creature moved itself (the starbell). The shy
     * ones bolt from you unless you hold their food; a won-over wildcat follows you about.
     */
    public static double steer(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, float dt) {
        m.driven = false;
        double dx = px - m.x, dz = pz - m.z, dist = Math.hypot(dx, dz);
        boolean food = MarshintineBreeding.likes(m.kind, MarshintineBreeding.held);
        switch (m.kind) {
            case STARBELL -> { drift(m, rng, px, py, pz, food, dt); return -1; }
            case WILDCAT -> {
                if (m.bond) {
                    if (m.sitting) { m.driven = true; m.state = 0; m.stateTimer = 5f; return 0; }
                    if (dist > 24 && m.leash == 0) {   /* lost you: turns up at your heel */
                        for (int k = 0; k < 8; k++) {
                            double tx = px + rng.nextInt(5) - 2 + 0.5, tz = pz + rng.nextInt(5) - 2 + 0.5;
                            if (Math.hypot(tx - px, tz - pz) < 1.2) continue;
                            if (!MarshintinePassiveMobs.collides(w, tx, py, tz) && MarshintinePassiveMobs.collides(w, tx, py - 0.6, tz)) { m.x = tx; m.y = py; m.z = tz; m.vy = 0; break; }
                        }
                        return 0;
                    }
                    if (dist > 5) { m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW; m.targetX = px; m.targetZ = pz; return dist > 9 ? 2.0 : 1.3; }
                    return 1.0;
                }
                return flee(m, dx, dz, dist, py, food, 6, 2.2);
            }
            case FOX -> {
                { double fs = MarshintineFoxes.steer(m, px, py, pz, dt); if (!Double.isNaN(fs)) return fs; }   /* v0.1.221 hunting, fetching, sitting */
                if (!m.driven && m.onGround && rng.nextFloat() < dt * 0.05f && dist > 8) { m.vy = 5.5; m.graze = 0f; }   /* a pounce on something in the grass */
                return flee(m, dx, dz, dist, py, food, 7, 2.3);
            }
            case HARE -> {
                double s = flee(m, dx, dz, dist, py, food, 8, 2.8);
                if (m.walkAmount > 0.3f && m.onGround && rng.nextFloat() < dt * 2.5f) m.vy = 3.6;   /* hop, hop */
                return s;
            }
            case SQUIRREL -> { double s = flee(m, dx, dz, dist, py, food, 5, 2.4); return s; }
            case BADGER -> { { double bs = MarshintineFoxes.steer(m, px, py, pz, dt); if (!Double.isNaN(bs)) return bs; }   /* v0.1.221 temper, fetching, digging */ if (daylight && !MarshintineMinds.applies(m)) { m.state = 0; m.stateTimer = 2f; m.driven = true; return 0; } return 0.8; }   /* asleep by day */
            default -> { return 1.0; }
        }
    }
    static double flee(MarshintineGameApp.MobEntity m, double dx, double dz, double dist, double py, boolean food, double near, double speed) {
        if (MarshintineMinds.applies(m)) return 1.0;   /* v0.1.220 Highland Minds: it has to notice you first (MarshintineMinds) */
        if (food || dist >= near || Math.abs(py - m.y) > 5 || m.leash != 0) return 1.0;
        m.driven = true; m.state = MarshintinePassiveMobs.FOLLOW;
        double l = Math.max(0.01, dist);
        m.targetX = m.x - dx / l * 8; m.targetZ = m.z - dz / l * 8;
        return speed;
    }

    /** The starbell drifts high and slow, pulsing; it sinks to you for glimmer dust, follows a lead, and twinkles. */
    static void drift(MarshintineGameApp.MobEntity m, Random rng, double px, double py, double pz, boolean dust, float dt) {
        if (m.hover == 0) m.hover = m.y;
        double dx = px - m.x, dz = pz - m.z, d = Math.hypot(dx, dz);
        double targetY = m.hover;
        if (m.leash == 1) targetY = py + 5.0;
        else if (m.leash == 2) targetY = m.ky + 5.0;
        else if (dust && d < 40) {
            targetY = py + 4.0;
            if (d > 4) { m.x += dx / d * 1.4 * dt; m.z += dz / d * 1.4 * dt; m.yaw = (float) Math.toDegrees(Math.atan2(dx, -dz)); }
        } else {
            m.yaw += (float) Math.sin(m.walkPhase * 0.05f) * 6f * dt;
            double r = Math.toRadians(m.yaw);
            m.x += Math.sin(r) * 0.5 * dt; m.z -= Math.cos(r) * 0.5 * dt;
        }
        float pulse = (float) Math.sin(m.walkPhase * 0.9f);
        m.y += (targetY - m.y) * Math.min(1.0, dt * 0.35) + pulse * 0.25 * dt;
        m.walkPhase += dt * 1.4f; m.walkAmount = 0f; m.bodyYaw = m.yaw; m.onGround = false;
        float s = m.baby ? 0.5f : 1f;
        if (rng.nextFloat() < dt * 5f) {   /* the tentacles twinkle */
            double a = rng.nextDouble() * Math.PI * 2, rr = rng.nextDouble() * 1.3 * s;
            int[] cols = {0xFFC8EE, 0xC8E6FF, 0xFFF4C8, 0xD8C8FF};
            MarshintineParticles.WORLD.spawn(MarshintineParticles.Kind.SPARKLE, m.x + Math.cos(a) * rr, m.y - rng.nextDouble() * 3.6 * s, m.z + Math.sin(a) * rr,
                    0, -0.15, 0, cols[rng.nextInt(cols.length)], 1.3f, 1.6f);
        }
    }

    /** Taming a wildcat with fish, and telling a won-over one to sit or stand. */
    public static boolean rightClick(MarshintineGameApp app) {
        MarshintineGameApp.MobEntity m = app.aimedMob(3.5);
        if (m == null || m.kind != WILDCAT) return false;
        int id = app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] & 0xFFFF : 0;
        if (!m.bond) {
            if (!MarshintineBreeding.fish(id)) return false;
            app.consumeHeld(); app.swingTimer = 1.0f;
            if (app.worldRng.nextInt(3) == 0) {
                m.bond = true; m.sitting = true; MarshintineBreeding.hearts(app, m, 6);
                app.chat.addMessage("THE WILDCAT TRUSTS YOU. USE IT WITH AN EMPTY HAND TO MAKE IT SIT OR STAND");
                app.feat("wildcat_tamed");
            } else app.chat.addMessage("THE WILDCAT TAKES THE FISH, AND KEEPS ITS DISTANCE");
            return true;
        }
        if (id == 0) { m.sitting = !m.sitting; app.swingTimer = 1.0f; return true; }
        return false;
    }

    /** At night, under a clear sky, starbells come drifting over now and then (a few at a time). */
    static float skyTimer = 10f;
    public static void skyTick(MarshintineGameApp app, float dt) {
        daylight = Math.cos(app.worldTime * Math.PI * 2.0) > -0.2;
        if (daylight) {   /* they fade with the dawn, unless held on a lead */
            for (Iterator<MarshintineGameApp.MobEntity> it = app.mobs.iterator(); it.hasNext(); ) {
                MarshintineGameApp.MobEntity m = it.next();
                if (m.kind == STARBELL && m.leash == 0 && !m.bond && app.worldRng.nextInt(240) == 0) {
                    MarshintineParticles.WORLD.spawn(MarshintineParticles.Kind.SPARKLE, m.x, m.y, m.z, 0, 0.4, 0, 0xFFE0F4, 2f, 2f);
                    it.remove();
                }
            }
            return;
        }
        if ((skyTimer -= dt) > 0) return;
        skyTimer = 25f + app.worldRng.nextFloat() * 30f;
        if (app.chunkWorld == null || app.veil.dimension != 0 || app.weather.current != WeatherSystem.Weather.CLEAR || !RbiScriptDatapackEngine.mobSpawning) return;
        int here = 0; for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == STARBELL) here++;
        if (here >= 4 || app.mobs.size() >= 40) return;
        int n = 1 + (app.worldRng.nextInt(3) == 0 ? 1 + app.worldRng.nextInt(2) : 0);
        double a = app.worldRng.nextDouble() * Math.PI * 2, r = 22 + app.worldRng.nextDouble() * 28;
        for (int k = 0; k < n && here + k < 4; k++) {
            double x = app.px + Math.cos(a) * r + k * 6, z = app.pz + Math.sin(a) * r + k * 4;
            double y = Math.min(InfiniteChunkWorld.SEA_LEVEL + 180.0, Math.max(app.py + 26 + app.worldRng.nextDouble() * 22, InfiniteChunkWorld.SEA_LEVEL + 50.0));
            MarshintineGameApp.MobEntity s = new MarshintineGameApp.MobEntity(STARBELL, x, y, z);
            s.hover = y; s.baby = app.worldRng.nextInt(5) == 0; if (s.baby) s.growTimer = MarshintineBreeding.GROW_SECONDS;
            app.mobs.add(s);
        }
    }

    /** Herds and families of the new ground animals, by biome. True when some came. */
    public static boolean spawn(MarshintineGameApp app, double sx, double sz, int surf, BiomeProvider.Biome b, boolean day) {
        Random r = app.worldRng;
        boolean woods = b == BiomeProvider.Biome.OLD_GROWTH_WOODLAND || b == BiomeProvider.Biome.SNOWY_WOODLAND || b == BiomeProvider.Biome.SILVER_BIRCH_GLADE
                || b == BiomeProvider.Biome.AUTUMN_WOODS || b == BiomeProvider.Biome.SNOWY_SPRUCE_FOREST || b == BiomeProvider.Biome.MOUNTAIN_FOREST_EDGE || b == BiomeProvider.Biome.CRIMSON_GOLD_AUTUMN;
        boolean open = b == BiomeProvider.Biome.HIGHLAND_MEADOWS || b == BiomeProvider.Biome.HEATHER_MOORLAND || b == BiomeProvider.Biome.LOWLANDS;
        boolean high = b == BiomeProvider.Biome.WINDSWEPT_CRAGS || b == BiomeProvider.Biome.SNOWY_CRAGS || b == BiomeProvider.Biome.SNOWY_TUNDRA;
        int kind = -1, n = 1;
        int roll = r.nextInt(12);
        if (woods && !day && roll == 0) kind = BADGER;
        else if (woods && roll == 1) kind = WILDCAT;
        else if (woods && roll <= 4) { kind = SQUIRREL; n = 1 + r.nextInt(2); }
        else if ((woods || open) && roll == 5) { kind = FOX; n = 1 + r.nextInt(2); }   /* v0.1.221 often a pair (the last sometimes a kit) */
        else if ((open || high) && roll <= 8) { kind = HARE; n = 1 + r.nextInt(3); }
        if (kind < 0) return false;
        int already = 0; for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == kind && !m.bond) already++;
        if (already >= (kind == SQUIRREL || kind == HARE ? 5 : 2)) return false;
        for (int k = 0; k < n; k++) app.addOnGround(kind, sx + r.nextDouble() * 4 - 2, sz + r.nextDouble() * 4 - 2, surf, k == n - 1 && n > 1 && r.nextInt(3) == 0);
        return true;
    }

    /** What falls when it falls. */
    public static void died(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        MarshintineFoxes.died(app, m);   /* v0.1.221 what a fox or badger carried falls too */
        if (m.kind == STARBELL) for (int k = 0; k < (m.baby ? 1 : 3); k++) app.drops.add(new MarshintineGameApp.ItemDrop(MarshintineBreeding.GLIMMER_DUST, m.x, m.y, m.z));
    }

    /** A wolf's coat by where it was born: arctic in the snow, else mostly grey, some timber, the odd black. */
    public static int wolfCoat(BiomeProvider.Biome b, Random r) {
        if (b == BiomeProvider.Biome.SNOWY_WOODLAND || b == BiomeProvider.Biome.SNOWY_TUNDRA || b == BiomeProvider.Biome.SNOWY_CRAGS || b == BiomeProvider.Biome.SNOWY_SPRUCE_FOREST || b == BiomeProvider.Biome.GLACIAL_PEAKS)
            return r.nextInt(5) == 0 ? 0 : 2;
        int k = r.nextInt(10); return k < 6 ? 0 : k < 9 ? 1 : 3;
    }
    /** Wolves meet the world without a coat: this gives one, the first time, from where they stand. */
    public static void styleWolves(MarshintineGameApp app) {
        for (MarshintineGameApp.MobEntity m : app.mobs) if (m.kind == MarshintineWildlife.WOLF && !m.styled) {
            m.styled = true;
            if (m.tamed) continue;   /* (tamed wolves keep the coat they were saved with) */
            m.coat = wolfCoat(BiomeProvider.getBiomeAt(app.activeRealmSeed, (int) Math.floor(m.x), (int) Math.floor(m.z)), app.worldRng);
        }
    }

    // ---- drawing ----------------------------------------------------------------------------------------------------------
    public static void draw(MarshintineGameApp.MobEntity m) {
        switch (m.kind) {
            case FOX -> MarshintineFoxes.drawFox(m);   /* v0.1.221 */
            case HARE -> drawHare(m);
            case WILDCAT -> drawCat(m);
            case BADGER -> MarshintineFoxes.drawBadger(m);   /* v0.1.221 */
            case SQUIRREL -> drawSquirrel(m);
            case STARBELL -> drawStarbell(m);
            default -> { }
        }
    }

    /** Four jointed legs for the small animals: thigh/forearm then shin, a paw; hind legs angled. */
    static void legs(MarshintineGameApp.MobEntity m, float hipY, float halfX, float frontZ, float backZ, float upper, float lower, float w, int top, int bottom, float stride) {
        float ph = m.walkPhase * 1.2f, wa = m.walkAmount;
        float[][] L = {{-halfX, frontZ, 0f, 0}, {halfX, frontZ, (float) Math.PI, 0}, {-halfX, backZ, (float) Math.PI, 1}, {halfX, backZ, 0f, 1}};
        for (float[] l : L) {
            boolean hind = l[3] > 0;
            float s = (float) Math.sin(ph + l[2]), bend = Math.max(0f, (float) Math.cos(ph + l[2])) * 40f * wa;
            glPushMatrix(); glTranslatef(l[0], hipY, l[1]); glRotatef(s * stride * wa + (hind ? -18f : 0f), 1, 0, 0);
            b(-w / 2, -upper, -w / 2, w / 2, 0.01f, w / 2, top);
            glTranslatef(0f, -upper, 0f); glRotatef(hind ? 18f + bend * 0.8f : -bend, 1, 0, 0);
            b(-w * 0.4f, -lower, -w * 0.4f, w * 0.4f, 0f, w * 0.4f, bottom);
            b(-w * 0.5f, -lower - 0.025f, -w * 0.7f, w * 0.5f, -lower + 0.02f, w * 0.45f, bottom);   /* paw */
            glPopMatrix();
        }
    }

    static void drawFox(MarshintineGameApp.MobEntity m) {
        float t = time(m);
        legs(m, 0.3f, 0.075f, -0.2f, 0.22f, 0.15f, 0.14f, 0.06f, F_FOX, F_FOX_BLACK, 34f);
        b(-0.11f, 0.24f, -0.27f, 0.11f, 0.43f, 0.27f, F_FOX);                          /* body */
        b(-0.1f, 0.22f, -0.3f, 0.1f, 0.38f, -0.14f, F_FOX_WHITE);                       /* white bib */
        b(-0.12f, 0.26f, -0.3f, 0.12f, 0.45f, -0.12f, F_FOX);                           /* shoulders */
        /* the brush: long, full, carried low, white at the tip */
        float sw = (float) Math.sin(t * 1.5f) * 8f + (float) Math.sin(m.walkPhase * 0.6f) * 10f * m.walkAmount;
        glPushMatrix(); glTranslatef(0f, 0.38f, 0.26f); glRotatef(112f, 1, 0, 0);   /* back and a little down */ glRotatef(sw, 0, 0, 1);
        b(-0.06f, -0.04f, -0.06f, 0.06f, 0.2f, 0.07f, F_FOX);
        b(-0.085f, 0.18f, -0.08f, 0.085f, 0.42f, 0.09f, F_FOX);
        b(-0.06f, 0.42f, -0.06f, 0.06f, 0.52f, 0.07f, F_FOX_WHITE);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, 0.42f, -0.28f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(-12f + m.graze * 30f, 1, 0, 0);
        b(-0.1f, -0.06f, -0.14f, 0.1f, 0.1f, 0.04f, F_FOX);                              /* head */
        b(-0.11f, -0.07f, -0.1f, 0.11f, 0.0f, 0.02f, F_FOX_WHITE);                       /* white cheeks */
        b(-0.045f, -0.06f, -0.3f, 0.045f, 0.02f, -0.13f, F_FOX);                         /* narrow snout */
        b(-0.04f, -0.07f, -0.29f, 0.04f, -0.04f, -0.14f, F_FOX_WHITE);                   /* its white underside */
        b(-0.02f, -0.01f, -0.31f, 0.02f, 0.025f, -0.29f, MarshintinePassiveMobs.T_DARK);  /* nose */
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.102f : 0.072f, 0.02f, -0.15f, sd < 0 ? -0.072f : 0.102f, 0.05f, -0.13f, W_EYE);   /* amber eyes */
            float flick = (float) Math.max(0, Math.sin(t * 1.1f + sd) - 0.94) * 250f;
            glPushMatrix(); glTranslatef(sd * 0.06f, 0.1f, -0.03f); glRotatef(-sd * 10f, 0, 0, 1); glRotatef(flick, 1, 0, 0);
            b(-0.035f, 0f, -0.015f, 0.035f, 0.08f, 0.02f, F_FOX);                         /* tall ears */
            b(-0.02f, 0.08f, -0.01f, 0.02f, 0.12f, 0.015f, F_FOX_BLACK);
            b(-0.03f, 0.0f, 0.02f, 0.03f, 0.08f, 0.024f, F_FOX_BLACK);                   /* black backs */
            glPopMatrix();
        }
        glPopMatrix();
    }

    static void drawHare(MarshintineGameApp.MobEntity m) {
        float t = time(m), hop = (float) Math.abs(Math.sin(m.walkPhase * 1.1f)) * m.walkAmount;
        glPushMatrix(); glTranslatef(0f, hop * 0.05f, 0f);
        /* long hind legs folded under, little forelegs */
        for (int sd = -1; sd <= 1; sd += 2) {
            glPushMatrix(); glTranslatef(sd * 0.08f, 0.2f, 0.12f); glRotatef(-40f + hop * 70f, 1, 0, 0);
            b(-0.04f, -0.16f, -0.05f, 0.04f, 0.02f, 0.07f, F_HARE);
            glTranslatef(0f, -0.16f, 0f); glRotatef(40f - hop * 40f, 1, 0, 0);
            b(-0.035f, -0.04f, -0.2f, 0.035f, 0.0f, 0.03f, F_HARE_WHITE);               /* the long foot */
            glPopMatrix();
            glPushMatrix(); glTranslatef(sd * 0.05f, 0.16f, -0.13f); glRotatef(-hop * 40f, 1, 0, 0);
            b(-0.025f, -0.16f, -0.025f, 0.025f, 0.0f, 0.025f, F_HARE);
            glPopMatrix();
        }
        b(-0.1f, 0.12f, -0.17f, 0.1f, 0.32f, 0.2f, F_HARE);                              /* body, round-backed */
        b(-0.085f, 0.11f, -0.12f, 0.085f, 0.16f, 0.16f, F_HARE_WHITE);                   /* white belly */
        b(-0.08f, 0.3f, -0.1f, 0.08f, 0.35f, 0.16f, F_HARE);
        b(-0.04f, 0.2f, 0.2f, 0.04f, 0.27f, 0.25f, F_HARE_WHITE);                       /* the white scut */
        glPushMatrix(); glTranslatef(0f, 0.32f, -0.17f); glRotatef(-m.headYaw, 0, 1, 0);
        b(-0.07f, -0.04f, -0.13f, 0.07f, 0.09f, 0.02f, F_HARE);                          /* head */
        b(-0.045f, -0.04f, -0.17f, 0.045f, 0.04f, -0.12f, F_HARE_WHITE);                 /* muzzle */
        b(-0.015f, 0.0f, -0.175f, 0.015f, 0.025f, -0.165f, F_PINK);
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.075f : 0.06f, 0.02f, -0.09f, sd < 0 ? -0.06f : 0.075f, 0.06f, -0.05f, MarshintinePassiveMobs.T_DARK);   /* big dark eyes */
            float twitch = (float) Math.sin(t * 2.3f + sd * 2f) * 6f;
            glPushMatrix(); glTranslatef(sd * 0.035f, 0.08f, 0.0f); glRotatef(18f + twitch, 1, 0, 0); glRotatef(-sd * 8f, 0, 0, 1);
            b(-0.022f, 0f, -0.012f, 0.022f, 0.2f, 0.014f, F_HARE);                       /* long ears */
            b(-0.022f, 0.18f, -0.012f, 0.022f, 0.24f, 0.014f, MarshintinePassiveMobs.T_DARK);   /* black tips */
            glPopMatrix();
        }
        glPopMatrix();
        glPopMatrix();
    }

    static void drawCat(MarshintineGameApp.MobEntity m) {
        float t = time(m);
        boolean sit = m.sitting;
        if (sit) {
            for (int sd = -1; sd <= 1; sd += 2) {
                b(sd * 0.07f - 0.035f, 0f, -0.2f, sd * 0.07f + 0.035f, 0.26f, -0.14f, F_CAT);       /* straight forelegs */
                b(sd * 0.09f - 0.05f, 0f, -0.02f, sd * 0.09f + 0.05f, 0.12f, 0.16f, F_CAT);         /* folded hind legs */
            }
            glPushMatrix(); glTranslatef(0f, 0.08f, 0.06f); glRotatef(-48f, 1, 0, 0);
            b(-0.11f, -0.02f, -0.24f, 0.11f, 0.17f, 0.12f, F_CAT);
            glPopMatrix();
        } else {
            legs(m, 0.26f, 0.07f, -0.19f, 0.2f, 0.13f, 0.12f, 0.065f, F_CAT, F_CAT, 32f);
            b(-0.11f, 0.2f, -0.26f, 0.11f, 0.38f, 0.26f, F_CAT);                        /* body: long and strong */
            b(-0.12f, 0.22f, -0.27f, 0.12f, 0.4f, -0.12f, F_CAT);
        }
        /* the tail: thick to the end, ringed, with a blunt black tip */
        float sw = (float) Math.sin(t * 0.9f) * 14f;
        glPushMatrix(); glTranslatef(0f, sit ? 0.05f : 0.33f, sit ? 0.15f : 0.26f); glRotatef(sit ? 96f : 62f, 1, 0, 0);   /* out behind, curling round on the ground when it sits */ glRotatef(sw, 0, 0, 1);
        b(-0.05f, 0f, -0.05f, 0.05f, 0.34f, 0.05f, F_CAT_RING);
        b(-0.052f, 0.3f, -0.052f, 0.052f, 0.38f, 0.052f, MarshintinePassiveMobs.T_DARK);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, sit ? 0.36f : 0.38f, sit ? -0.17f : -0.27f); glRotatef(-m.headYaw, 0, 1, 0);
        b(-0.1f, -0.05f, -0.11f, 0.1f, 0.1f, 0.05f, F_CAT);                               /* broad head */
        b(-0.115f, -0.06f, -0.06f, 0.115f, 0.03f, 0.03f, F_CAT);                          /* ruffed cheeks */
        b(-0.05f, -0.06f, -0.16f, 0.05f, 0.02f, -0.1f, F_CAT);                            /* muzzle */
        b(-0.015f, -0.005f, -0.165f, 0.015f, 0.02f, -0.155f, F_PINK);                    /* nose */
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.09f : 0.04f, 0.01f, -0.115f, sd < 0 ? -0.04f : 0.09f, 0.055f, -0.105f, F_CAT_EYE);   /* green eyes */
            b(sd < 0 ? -0.17f : 0.05f, -0.03f, -0.15f, sd < 0 ? -0.05f : 0.17f, -0.025f, -0.145f, F_WHISKER);  /* whiskers */
            b(sd * 0.065f - 0.035f, 0.1f, -0.04f, sd * 0.065f + 0.035f, 0.17f, 0.02f, F_CAT);                 /* ears */
        }
        glPopMatrix();
    }

    static void drawBadger(MarshintineGameApp.MobEntity m) {
        float waddle = (float) Math.sin(m.walkPhase * 1.1f) * 4f * m.walkAmount;
        legs(m, 0.15f, 0.11f, -0.2f, 0.2f, 0.08f, 0.07f, 0.08f, F_BADGER_BLACK, F_BADGER_BLACK, 24f);
        glPushMatrix(); glRotatef(waddle, 0, 0, 1);
        b(-0.17f, 0.1f, -0.28f, 0.17f, 0.33f, 0.3f, F_BADGER);                           /* low, broad, grizzled */
        b(-0.18f, 0.12f, -0.2f, 0.18f, 0.3f, 0.2f, F_BADGER);
        b(-0.14f, 0.08f, -0.24f, 0.14f, 0.13f, 0.26f, F_BADGER_BLACK);                   /* dark underside */
        b(-0.05f, 0.24f, 0.3f, 0.05f, 0.3f, 0.38f, F_BADGER);                            /* stubby tail */
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, 0.22f, -0.28f); glRotatef(-m.headYaw, 0, 1, 0); glRotatef(10f, 1, 0, 0);
        b(-0.1f, -0.06f, -0.14f, 0.1f, 0.08f, 0.02f, F_BADGER_WHITE);                    /* the white face */
        b(-0.07f, -0.05f, -0.15f, -0.035f, 0.085f, 0.02f, F_BADGER_BLACK);                /* the two black stripes */
        b(0.035f, -0.05f, -0.15f, 0.07f, 0.085f, 0.02f, F_BADGER_BLACK);
        b(-0.045f, -0.06f, -0.25f, 0.045f, 0.01f, -0.13f, F_BADGER_WHITE);               /* snout */
        b(-0.025f, -0.03f, -0.255f, 0.025f, 0.01f, -0.245f, MarshintinePassiveMobs.T_DARK);
        b(-0.06f, 0.0f, -0.155f, -0.045f, 0.025f, -0.15f, MarshintinePassiveMobs.T_DARK); b(0.045f, 0.0f, -0.155f, 0.06f, 0.025f, -0.15f, MarshintinePassiveMobs.T_DARK);
        for (int sd = -1; sd <= 1; sd += 2) b(sd * 0.09f - 0.025f, 0.06f, -0.02f, sd * 0.09f + 0.025f, 0.1f, 0.01f, F_BADGER_WHITE);   /* white-tipped ears */
        glPopMatrix();
    }

    static void drawSquirrel(MarshintineGameApp.MobEntity m) {
        float t = time(m);
        boolean up = m.graze > 0.3f || m.state == 0;   /* sits up to nibble */
        float sw = (float) Math.sin(t * 2.5f) * 6f;
        if (up) {
            b(-0.05f, 0f, -0.02f, 0.05f, 0.05f, 0.1f, F_SQUIRREL);                       /* haunches */
            b(-0.06f, 0.02f, -0.06f, 0.06f, 0.2f, 0.06f, F_SQUIRREL);
            b(-0.045f, 0.03f, -0.07f, 0.045f, 0.17f, -0.05f, F_SQUIRREL_CREAM);
            b(-0.03f, 0.13f, -0.1f, 0.03f, 0.16f, -0.06f, F_SQUIRREL);                    /* paws held to its mouth */
        } else {
            legs(m, 0.08f, 0.035f, -0.07f, 0.07f, 0.05f, 0.04f, 0.03f, F_SQUIRREL, F_SQUIRREL, 40f);
            b(-0.05f, 0.05f, -0.1f, 0.05f, 0.14f, 0.1f, F_SQUIRREL);
            b(-0.04f, 0.045f, -0.08f, 0.04f, 0.07f, 0.08f, F_SQUIRREL_CREAM);
        }
        /* the great tail, curling up over its back */
        glPushMatrix(); glTranslatef(0f, up ? 0.04f : 0.12f, up ? 0.09f : 0.1f); glRotatef(sw, 0, 0, 1);
        b(-0.04f, 0f, 0f, 0.04f, 0.08f, 0.09f, F_SQUIRREL);
        b(-0.05f, 0.08f, 0.04f, 0.05f, 0.2f, 0.12f, F_SQUIRREL);
        b(-0.05f, 0.2f, 0.0f, 0.05f, 0.27f, 0.1f, F_SQUIRREL);
        b(-0.04f, 0.24f, -0.06f, 0.04f, 0.3f, 0.02f, F_SQUIRREL);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0f, up ? 0.2f : 0.13f, up ? -0.02f : -0.1f); glRotatef(-m.headYaw, 0, 1, 0);
        b(-0.045f, 0f, -0.07f, 0.045f, 0.075f, 0.02f, F_SQUIRREL);
        b(-0.03f, 0f, -0.09f, 0.03f, 0.04f, -0.06f, F_SQUIRREL_CREAM);
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.048f : 0.035f, 0.03f, -0.06f, sd < 0 ? -0.035f : 0.048f, 0.055f, -0.04f, MarshintinePassiveMobs.T_DARK);
            b(sd * 0.025f - 0.012f, 0.07f, -0.02f, sd * 0.025f + 0.012f, 0.13f, 0.005f, F_SQUIRREL);    /* ear tufts */
        }
        glPopMatrix();
    }

    /** The starbell: a glowing bell of soft light, a frilled rim, four long frilly arms and a curtain of fine tentacles. */
    static void drawStarbell(MarshintineGameApp.MobEntity m) {
        float t = time(m), pulse = (float) Math.sin(m.walkPhase * 0.9f);
        float squeeze = 1f + pulse * 0.07f, lift = 1f - pulse * 0.05f;
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false); glDisable(GL_CULL_FACE);
        glPushMatrix(); glScalef(squeeze, lift, squeeze);
        /* the bell: layers narrowing to a dome */
        float[][] dome = {{0f, 0.3f, 1.6f}, {0.3f, 0.65f, 1.52f}, {0.65f, 0.95f, 1.34f}, {0.95f, 1.2f, 1.06f}, {1.2f, 1.38f, 0.7f}, {1.38f, 1.46f, 0.36f}};
        for (float[] d : dome) b(-d[2], d[0], -d[2], d[2], d[1], d[2], F_BELL);
        b(-0.55f, 0.3f, -0.55f, 0.55f, 0.95f, 0.55f, F_BELL_CORE);                          /* the glowing heart */
        for (int k = 0; k < 4; k++) {                                                         /* the four lobes of light inside */
            double a = k * Math.PI / 2 + 0.4;
            float cx = (float) Math.cos(a) * 0.75f, cz = (float) Math.sin(a) * 0.75f;
            b(cx - 0.22f, 0.6f, cz - 0.22f, cx + 0.22f, 0.9f, cz + 0.22f, F_BELL_CORE);
        }
        for (int k = 0; k < 16; k++) {                                                        /* the frilled rim, rippling */
            double a = k * Math.PI * 2 / 16;
            float cx = (float) Math.cos(a) * 1.55f, cz = (float) Math.sin(a) * 1.55f, wv = (float) Math.sin(t * 2.2f + k * 0.8f) * 0.07f;
            b(cx - 0.2f, -0.18f + wv, cz - 0.2f, cx + 0.2f, 0.04f, cz + 0.2f, F_FRILL);
        }
        glPopMatrix();
        /* four long frilly arms from the middle */
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2;
            glPushMatrix(); glTranslatef((float) Math.cos(a) * 0.3f, 0f, (float) Math.sin(a) * 0.3f);
            for (int s = 0; s < 7; s++) {
                float sway = (float) Math.sin(t * 0.9f + s * 0.6f + k) * 0.12f * (s + 1) * 0.3f;
                float w = 0.16f - s * 0.012f;
                b(-w + sway, -0.45f * (s + 1), -w * 0.5f, w + sway, -0.45f * s, w * 0.5f, F_FRILL);
            }
            glPopMatrix();
        }
        /* a curtain of fine tentacles from the rim, swaying, long */
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI * 2 / 24;
            float cx = (float) Math.cos(a) * 1.4f, cz = (float) Math.sin(a) * 1.4f;
            int segs = 7 + (k * 7) % 4;
            for (int s = 0; s < segs; s++) {
                float sway = (float) Math.sin(t * 1.1f + s * 0.5f + k * 0.7f) * 0.06f * s;
                b(cx - 0.03f + sway, -0.5f * (s + 1), cz - 0.03f, cx + 0.03f + sway, -0.5f * s, cz + 0.03f, F_TENTACLE);
            }
        }
        glDepthMask(true);
        glPopAttrib();
    }

    // ---- the finer wolf (v0.1.203) ---------------------------------------------------------------------------------------
    public static int wolfTile(MarshintineGameApp.MobEntity m) { int c = m.coat & 3; return c == 1 ? W_TIMBER : c == 2 ? W_ARCTIC : c == 3 ? W_BLACK : W_GREY; }
    public static int wolfPale(MarshintineGameApp.MobEntity m) { int c = m.coat & 3; return c == 3 ? W_GREY : c == 2 ? F_FOX_WHITE : MarshintinePassiveMobs.T_WOLF_LIGHT; }

    /**
     * A wolf of the hills (original): long, jointed legs, a deep chest and a thick ruff over the shoulders, a tucked
     * waist, a long muzzle with a pale jaw, amber eyes, ears that turn and flick, a bushy tail that drops with its
     * health and wags when it's yours; sitting, it folds its hind legs and sits up.
     */
    public static void drawWolf(MarshintineGameApp.MobEntity m, int collarTile) {
        float t = time(m);
        int coat = wolfTile(m), pale = wolfPale(m), dark = MarshintinePassiveMobs.T_DARK;
        boolean sit = m.sitting;
        float wa = sit ? 0f : m.walkAmount, ph = m.walkPhase * 1.2f;
        float bob = (float) Math.abs(Math.sin(ph)) * 0.02f * wa;
        if (!sit) legs(m, 0.42f, 0.09f, -0.26f, 0.28f, 0.22f, 0.2f, 0.075f, coat, coat, 36f);
        else for (int sd = -1; sd <= 1; sd += 2) {
            b(sd * 0.085f - 0.035f, 0f, -0.3f, sd * 0.085f + 0.035f, 0.42f, -0.23f, coat);    /* straight forelegs */
            b(sd * 0.085f - 0.045f, -0.005f, -0.34f, sd * 0.085f + 0.045f, 0.03f, -0.24f, coat);   /* forepaws */
            b(sd * 0.11f - 0.06f, 0f, -0.06f, sd * 0.11f + 0.06f, 0.18f, 0.2f, coat);          /* folded haunches */
            b(sd * 0.11f - 0.04f, -0.005f, -0.14f, sd * 0.11f + 0.04f, 0.03f, 0.0f, coat);     /* hind feet forward */
        }
        glPushMatrix(); glTranslatef(0f, bob, 0f);
        if (sit) { glTranslatef(0f, 0.12f, 0.06f); glRotatef(-38f, 1, 0, 0); glTranslatef(0f, -0.38f, 0f); }
        b(-0.13f, 0.36f, -0.06f, 0.13f, 0.6f, 0.34f, coat);                                  /* the waist and back */
        b(-0.155f, 0.32f, -0.36f, 0.155f, 0.66f, -0.04f, coat);                              /* the deep chest */
        b(-0.18f, 0.4f, -0.4f, 0.18f, 0.72f, -0.16f, coat);                                  /* the ruff over the shoulders */
        b(-0.14f, 0.3f, -0.4f, 0.14f, 0.44f, -0.2f, pale);                                    /* pale throat and chest */
        b(-0.11f, 0.34f, -0.04f, 0.11f, 0.38f, 0.28f, pale);                                 /* pale belly */
        b(-0.14f, 0.4f, 0.28f, 0.14f, 0.62f, 0.38f, coat);                                   /* the haunches */
        /* the tail: low with hurt, high and wagging when it's yours */
        float wag = m.tamed && !sit ? (float) Math.sin(t * 9f) * 22f : (float) Math.sin(t * 1.2f) * 5f;
        glPushMatrix(); glTranslatef(0f, 0.56f, 0.37f); glRotatef(-(MarshintineWildlife.tailAngle(m) - 20f) - 30f, 1, 0, 0); glRotatef(wag, 0, 0, 1);
        b(-0.045f, -0.04f, 0f, 0.045f, 0.05f, 0.16f, coat);
        b(-0.065f, -0.06f, 0.14f, 0.065f, 0.07f, 0.34f, coat);                               /* bushy */
        b(-0.045f, -0.04f, 0.34f, 0.045f, 0.05f, 0.42f, m.coat == 2 ? coat : dark);          /* a dark tip */
        glPopMatrix();
        if (m.tamed) {                                                                       /* the collar, and a wee brass tag */
            b(-0.16f, 0.56f, -0.42f, 0.16f, 0.62f, -0.34f, collarTile);
            b(-0.02f, 0.5f, -0.43f, 0.02f, 0.56f, -0.42f, MarshintineLeads.G_ARM_ASTRAL);
        }
        glPopMatrix();
        /* the head */
        float pant = !sit && wa > 0.6f ? 1f : 0f;
        glPushMatrix(); glTranslatef(0f, (sit ? 0.74f : 0.64f) + bob, sit ? -0.38f : -0.4f); glRotatef(-m.headYaw, 0, 1, 0);
        glRotatef((float) Math.sin(t * 0.5f) * 3f + (m.tamed && sit ? (float) Math.sin(t * 0.3f) * 8f : 0f), 0, 0, 1);   /* a head tilt */
        b(-0.12f, -0.06f, -0.16f, 0.12f, 0.14f, 0.04f, coat);                                /* skull */
        b(-0.15f, -0.08f, -0.1f, 0.15f, 0.06f, 0.06f, coat);                                 /* the cheek ruff */
        b(-0.065f, -0.06f, -0.34f, 0.065f, 0.04f, -0.15f, coat);                             /* the long muzzle */
        b(-0.06f, -0.08f, -0.32f, 0.06f, -0.05f, -0.14f, pale);                              /* pale jaw */
        b(-0.03f, 0.0f, -0.345f, 0.03f, 0.04f, -0.33f, dark);                                /* nose */
        b(-0.066f, -0.055f, -0.33f, 0.066f, -0.048f, -0.2f, dark);                           /* the line of the mouth */
        if (pant > 0) b(-0.025f, -0.1f, -0.3f, 0.025f, -0.06f, -0.24f, F_PINK);              /* tongue out, running */
        int eye = m.anger > 0 ? MarshintinePassiveMobs.T_EYE_RED : W_EYE;
        for (int sd = -1; sd <= 1; sd += 2) {
            b(sd < 0 ? -0.105f : 0.055f, 0.03f, -0.165f, sd < 0 ? -0.055f : 0.105f, 0.07f, -0.158f, eye);
            float flick = (float) Math.max(0, Math.sin(t * 0.8f + sd * 1.9f) - 0.94) * 260f, turn = (float) Math.sin(t * 0.35f + sd) * 14f;
            glPushMatrix(); glTranslatef(sd * 0.07f, 0.14f, -0.06f); glRotatef(-sd * 8f + (m.anger > 0 ? sd * 25f : 0f), 0, 0, 1); glRotatef(flick, 1, 0, 0); glRotatef(turn * sd, 0, 1, 0);
            b(-0.045f, 0f, -0.02f, 0.045f, 0.09f, 0.025f, coat);                              /* pointed ears */
            b(-0.025f, 0.09f, -0.012f, 0.025f, 0.13f, 0.018f, coat);
            b(-0.03f, 0.01f, -0.024f, 0.03f, 0.09f, -0.02f, dark);
            glPopMatrix();
        }
        glPopMatrix();
    }

    // ---- art --------------------------------------------------------------------------------------------------------------
    static int rgb(int r, int g, int b) { return argb(255, r, g, b); }
    static int argb(int a, int r, int g, int b) { return (c(a) << 24) | (c(r) << 16) | (c(g) << 8) | c(b); }
    static int c(int v) { return Math.max(0, Math.min(255, v)); }
    /** Mob sheet tiles 186..209 (16 x 16). The starbell's are partly see-through. */
    public static int texel(int t, int x, int y, double nn) {
        int n = (int) (nn * 18);
        double fur = Math.sin(x * 1.9 + Math.sin(y * 0.8) * 1.4);
        return switch (t) {
            case F_FOX -> rgb((int) (200 + fur * 10) - n, (int) (96 + fur * 7) - n / 2, (int) (40 + fur * 3) - n / 3);
            case F_FOX_WHITE -> rgb(240 - n / 2, 236 - n / 2, 226 - n / 2);
            case F_FOX_BLACK -> { int v = (int) (40 + fur * 6) - n / 3; yield rgb(v, v - 4, v - 6); }
            case F_HARE -> rgb((int) (146 + fur * 10) - n, (int) (124 + fur * 8) - n, (int) (100 + fur * 6) - n);
            case F_HARE_WHITE -> rgb(236 - n / 2, 232 - n / 2, 224 - n / 2);
            case F_CAT -> {   /* tabby: bold dark stripes on a grey-brown ground */
                boolean stripe = ((y + (int) (Math.sin(x * 0.6) * 2)) % 5) < 2;
                yield stripe ? rgb(56 - n / 2, 48 - n / 2, 40 - n / 2) : rgb((int) (150 + fur * 8) - n, (int) (132 + fur * 7) - n, (int) (104 + fur * 5) - n);
            }
            case F_CAT_RING -> (y % 5 < 2) ? rgb(36, 30, 26) : rgb(160 - n, 140 - n, 110 - n);
            case F_BADGER -> { boolean grizzle = ((x * 5 + y * 3 + (int) (nn * 7)) % 4) == 0; int v = grizzle ? 196 - n : 128 - n; yield rgb(v, v - 2, v - 6); }
            case F_BADGER_BLACK -> rgb(32 + n / 3, 30 + n / 3, 30 + n / 3);
            case F_BADGER_WHITE -> rgb(238 - n / 2, 236 - n / 2, 230 - n / 2);
            case F_SQUIRREL -> rgb((int) (180 + fur * 12) - n, (int) (76 + fur * 8) - n / 2, (int) (34 + fur * 4) - n / 3);
            case F_SQUIRREL_CREAM -> rgb(238 - n / 2, 222 - n / 2, 190 - n / 2);
            case F_BELL -> {   /* soft rose-violet glass, brighter at a few points of light */
                double d = Math.hypot(x - 7.5, y - 7.5);
                boolean star = ((x * 7 + y * 11) % 23) == 0;
                if (star) yield argb(235, 255, 246, 255);
                yield argb((int) (118 + Math.sin(d * 0.9) * 22), (int) (222 + d * 2), (int) (168 + d * 3), 250);
            }
            case F_BELL_CORE -> { double d = Math.hypot(x - 7.5, y - 7.5); yield argb((int) (170 - d * 6), 255, (int) (226 - d * 4), (int) (250 - d * 2)); }
            case F_TENTACLE -> {   /* fine, pale and blue, with sparks of light */
                boolean spark = ((x + y * 5) % 9) == 0;
                yield spark ? argb(240, 255, 255, 236) : argb(130, 186, 214, 255);
            }
            case F_FRILL -> { double s = Math.sin(x * 1.3 + y * 0.9); yield argb((int) (150 + s * 30), (int) (210 + s * 20), (int) (160 + s * 20), 255); }
            case W_TIMBER -> rgb((int) (128 + fur * 12) - n, (int) (104 + fur * 10) - n, (int) (78 + fur * 8) - n);
            case W_ARCTIC -> rgb((int) (232 + fur * 6) - n / 2, (int) (232 + fur * 6) - n / 2, (int) (226 + fur * 6) - n / 2);
            case W_BLACK -> { int v = (int) (40 + fur * 8) - n / 3; yield rgb(v, v, v + 4); }
            case W_EYE -> (x > 3 && x < 12 && y > 3 && y < 12) ? ((x >= 7 && x <= 8) ? rgb(20, 16, 12) : rgb(230, 170, 40)) : rgb(30, 24, 20);
            case F_CAT_EYE -> (x > 2 && x < 13 && y > 3 && y < 12) ? ((x == 7 || x == 8) ? rgb(16, 16, 10) : rgb(150, 200, 70)) : rgb(40, 36, 28);
            case F_PINK -> rgb(222 - n / 2, 140 - n / 2, 150 - n / 2);
            case F_WHISKER -> rgb(246, 246, 240);
            default -> {   /* W_GREY: a wolf's grey, with darker guard hairs along the back */
                double s3 = Math.sin(x * 1.7 + y * 0.9);
                boolean guard = y < 4 && ((x + (int) (nn * 4)) % 3 == 0);
                int v = (int) (128 + s3 * 14) - n;
                yield guard ? rgb(v - 40, v - 42, v - 44) : rgb(v, v - 2, v - 6);
            }
        };
    }
}
