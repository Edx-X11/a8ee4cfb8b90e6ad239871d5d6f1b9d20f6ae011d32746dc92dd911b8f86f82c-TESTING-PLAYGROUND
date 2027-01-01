package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.203: breeding and favourite foods.
 * <ul>
 *   <li>Every animal has its own foods. Hold one and that animal follows you (within eight blocks).</li>
 *   <li>Feed a grown animal its food and it is ready to breed for half a minute (hearts). Two of a kind that are both
 *       ready walk to each other and a young one is born between them; then both rest for five minutes. Wolves must be
 *       tamed, garrons and wildcats won over.</li>
 *   <li>Young ones follow a grown animal of their kind and grow up in five minutes; feeding one speeds it up.</li>
 *   <li>A foal takes after its parents' coats (with now and then a surprise), a pup after its parents' coats and
 *       collar, and the young of tamed or won-over parents are yours too.</li>
 * </ul>
 */
public final class MarshintineBreeding {
    private MarshintineBreeding() {}

    public static final float LOVE_SECONDS = 30f, REST_SECONDS = 300f, GROW_SECONDS = 300f, GROW_FEED = 30f;
    public static final double FIND = 8.0, MEET = 1.3;
    public static final int MAX_OF_A_KIND = 24;
    static final int HEATHER = 100, WHEAT = 155, APPLE = 24, GLIMMER_DUST = 508;
    static final int[] FISH = {46, 600, 602, 604, 606, 608};
    /** What the animal in PassiveMobs.tick is being shown (set there each tick). */
    static int held;

    static boolean in(int id, int... ids) { for (int v : ids) if (v == id) return true; return false; }
    static boolean fish(int id) { return in(id, FISH); }

    /** The foods an animal of this kind likes: it follows them, and breeds on them. */
    public static boolean likes(int kind, int id) {
        if (id <= 0) return false;
        return switch (kind) {
            case MarshintinePassiveMobs.BAA, MarshintinePassiveMobs.COO -> in(id, WHEAT, HEATHER, APPLE);
            case MarshintinePassiveMobs.CHICKEN, MarshintinePassiveMobs.DUCK -> in(id, WHEAT, MarshintineLarder.OATS, MarshintineLarder.KAIL_SEEDS);
            case MarshintineWildlife.DEER -> in(id, APPLE, MarshintineWoods.ROWAN_BERRIES, MarshintineLarder.OATS);
            case MarshintineWildlife.WOLF -> MarshintineWildlife.isMeat(id);
            case MarshintineWildlife.PUFFIN, MarshintineWildlife.SEAL -> fish(id);
            case MarshintineLeads.GARRON -> MarshintineLeads.food(id);
            case MarshintineFauna.FOX -> in(id, MarshintineWoods.ROWAN_BERRIES) || MarshintineWildlife.isMeat(id);
            case MarshintineFauna.HARE -> in(id, MarshintineLarder.KAIL, MarshintineLarder.LEEK, MarshintineLarder.OATS);
            case MarshintineFauna.WILDCAT -> fish(id);
            case MarshintineFauna.BADGER -> in(id, APPLE, MarshintineWoods.ROWAN_BERRIES) || MarshintineWildlife.isMeat(id);
            case MarshintineFauna.SQUIRREL -> in(id, MarshintineWoods.ROWAN_BERRIES, APPLE, MarshintineLarder.OATS);
            case MarshintineFauna.STARBELL -> id == GLIMMER_DUST;
            case MarshintineGoats.GOAT -> in(id, WHEAT, MarshintineLarder.OATS, MarshintineLarder.KAIL);   /* v0.1.210 */
            default -> false;
        };
    }
    /** Shy wild animals that still come to their food (wolves don't; they want taming first). */
    public static boolean calmWild(int kind) { return kind == MarshintineWildlife.DEER || kind == MarshintineWildlife.PUFFIN || kind == MarshintineWildlife.SEAL; }
    /** Whether holding this makes the animal follow you. */
    public static boolean tempts(MarshintineGameApp.MobEntity m, int id) {
        if (m.kind == MarshintineWildlife.WOLF || m.kind == MarshintineFauna.STARBELL) return false;   /* (tamed wolves follow anyway; starbells come down on their own) */
        if (MarshintineWildlife.isWild(m.kind) && !calmWild(m.kind)) return false;
        return likes(m.kind, id);
    }
    /** Old animals of the game that never breed. */
    public static boolean breeds(int kind) {
        return kind == MarshintinePassiveMobs.BAA || kind == MarshintinePassiveMobs.COO || kind == MarshintinePassiveMobs.CHICKEN || kind == MarshintinePassiveMobs.DUCK
                || kind == MarshintineWildlife.DEER || kind == MarshintineWildlife.WOLF || kind == MarshintineWildlife.PUFFIN || kind == MarshintineWildlife.SEAL
                || kind == MarshintineLeads.GARRON || MarshintineFauna.owns(kind) || kind == MarshintineGoats.GOAT;
    }
    /** Ready to be put in the mood: grown, rested, and (for wolves, garrons and wildcats) yours. */
    public static boolean canBreed(MarshintineGameApp.MobEntity m) {
        if (!breeds(m.kind) || m.baby || m.love > 0 || m.breedCooldown > 0) return false;
        if (m.kind == MarshintineWildlife.WOLF) return m.tamed;
        if (m.kind == MarshintineLeads.GARRON || m.kind == MarshintineFauna.WILDCAT) return m.bond;
        return true;
    }

    /** Right-click with food on an animal: grow the young, or ready the grown to breed. */
    public static boolean rightClick(MarshintineGameApp app) {
        int id = app.menu.invCounts[app.selectedSlot] > 0 ? app.menu.invIds[app.selectedSlot] & 0xFFFF : 0;
        MarshintineGameApp.MobEntity m = app.aimedMob(3.5);
        if (m == null || !breeds(m.kind) || !likes(m.kind, id)) return false;
        if (m.kind == MarshintineWildlife.WOLF && (!m.tamed || (m.hp >= 0 && m.hp < MarshintineWildlife.maxHp(m)))) return false;   /* taming and healing are the wolf's own */
        if ((m.kind == MarshintineLeads.GARRON || m.kind == MarshintineFauna.WILDCAT) && !m.bond) return false;   /* winning one over first */
        if (m.kind == MarshintineLeads.GARRON && m.hp >= 0 && m.hp < MarshintineLeads.maxHp(m)) return false;
        return feed(app, m);
    }
    static boolean feed(MarshintineGameApp app, MarshintineGameApp.MobEntity m) {
        if (m.baby) {
            m.growTimer = Math.max(0f, m.growTimer - GROW_FEED);
            app.consumeHeld(); app.swingTimer = 1.0f; SoundEngine.playPop(); hearts(app, m, 1); MarshintineMinds.fed(m, app.worldRng);   /* v0.1.219 Highland Minds */
            return true;
        }
        if (!canBreed(m)) {
            if (m.breedCooldown > 0) app.chat.addMessage("IT HAS HAD ITS YOUNG; GIVE IT A WHILE");
            return true;
        }
        m.love = LOVE_SECONDS;
        app.consumeHeld(); app.swingTimer = 1.0f; SoundEngine.playPop(); hearts(app, m, 4); MarshintineMinds.fed(m, app.worldRng);   /* v0.1.219 Highland Minds */
        return true;
    }
    static void hearts(MarshintineGameApp app, MarshintineGameApp.MobEntity m, int n) {
        for (int k = 0; k < n; k++) app.hearts.add(new double[]{m.x + app.worldRng.nextDouble() - 0.5, m.y + height(m), m.z + app.worldRng.nextDouble() - 0.5, -k * 0.12});
    }
    static double height(MarshintineGameApp.MobEntity m) {
        return m.kind == MarshintineLeads.GARRON ? 1.6 : m.kind == MarshintinePassiveMobs.COO ? 1.4 : MarshintineFauna.owns(m.kind) ? 0.7 : 1.0;
    }

    /** Each tick: lovers find each other, the young follow, timers run down. */
    public static void tick(MarshintineGameApp app, float dt) {
        if (app.chunkWorld == null) return;
        List<MarshintineGameApp.MobEntity> born = new ArrayList<>();
        for (MarshintineGameApp.MobEntity m : app.mobs) {
            if (m.breedCooldown > 0) m.breedCooldown = Math.max(0f, m.breedCooldown - dt);
            if (m == app.mount) continue;
            if (m.love > 0) {
                m.love = Math.max(0f, m.love - dt);
                if (app.worldRng.nextFloat() < dt * 1.2f) hearts(app, m, 1);
                MarshintineGameApp.MobEntity mate = null; double best = FIND;
                for (MarshintineGameApp.MobEntity o : app.mobs) {
                    if (o == m || o.kind != m.kind || o.love <= 0 || o.baby || o == app.mount) continue;
                    double d = Math.hypot(o.x - m.x, o.z - m.z);
                    if (d < best && Math.abs(o.y - m.y) < 3) { best = d; mate = o; }
                }
                if (mate == null) continue;
                if (best <= MEET) {
                    m.love = mate.love = 0f; m.breedCooldown = mate.breedCooldown = REST_SECONDS;
                    long here = 0; for (MarshintineGameApp.MobEntity o : app.mobs) if (o.kind == m.kind && Math.hypot(o.x - m.x, o.z - m.z) < 32) here++;
                    if (here >= MAX_OF_A_KIND) continue;
                    int n = Math.max(1, app.gear.youngPerBreeding());   /* the Shepherd's Charm: twins */
                    for (int k = 0; k < n; k++) born.add(young(m, mate, app.worldRng, k));
                    hearts(app, m, 6);
                    app.feat("animals_bred");
                } else walkTo(app, m, mate.x, mate.z, dt, 1.6);
            } else if (m.baby && !MarshintineLeads.undead(m.kind) && m.leash == 0) {
                MarshintineGameApp.MobEntity parent = null; double best = 16;
                for (MarshintineGameApp.MobEntity o : app.mobs) {
                    if (o.kind != m.kind || o.baby) continue;
                    double d = Math.hypot(o.x - m.x, o.z - m.z);
                    if (d < best) { best = d; parent = o; }
                }
                if (parent != null && best > 4.0) walkTo(app, m, parent.x, parent.z, dt, 1.2);
            }
        }
        app.mobs.addAll(born);
    }
    static void walkTo(MarshintineGameApp app, MarshintineGameApp.MobEntity m, double tx, double tz, float dt, double speed) {
        if (m.kind == MarshintineFauna.STARBELL) { double d = Math.hypot(tx - m.x, tz - m.z); if (d > 1e-6) { m.x += (tx - m.x) / d * speed * dt; m.z += (tz - m.z) / d * speed * dt; } return; }
        double dx = tx - m.x, dz = tz - m.z, d = Math.hypot(dx, dz);
        if (d < 1e-6) return;
        double nx = m.x + dx / d * speed * dt, nz = m.z + dz / d * speed * dt;
        if (!MarshintinePassiveMobs.collides(app.chunkWorld, nx, m.y, nz)) { m.x = nx; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(app.chunkWorld, nx, m.y + 1.05, nz) && !MarshintinePassiveMobs.fenceIn(app.chunkWorld, nx, m.y, nz)) { m.y += 1.05; m.x = nx; m.z = nz; }   /* v0.1.262 not over a fence */
        float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw += MarshintineLeads.wrap(want - m.yaw) * Math.min(1f, dt * 5f); m.bodyYaw = m.yaw;
        m.walkAmount = Math.max(m.walkAmount, 0.6f); m.walkPhase += dt * 8f;
    }

    /** A young one between two parents, taking after them. */
    public static MarshintineGameApp.MobEntity young(MarshintineGameApp.MobEntity a, MarshintineGameApp.MobEntity b, Random r, int k) {
        MarshintineGameApp.MobEntity y = new MarshintineGameApp.MobEntity(a.kind, (a.x + b.x) / 2 + k * 0.5, Math.max(a.y, b.y), (a.z + b.z) / 2);
        y.baby = true; y.growTimer = GROW_SECONDS;
        if (a.kind == MarshintineLeads.GARRON) {
            int colour = r.nextInt(10) == 0 ? MarshintineLeads.randomColour(r) : (r.nextBoolean() ? MarshintineLeads.colour(a) : MarshintineLeads.colour(b));
            y.coat = colour | (MarshintineLeads.randomMarking(r) << 4);
            y.bond = a.bond && b.bond;
        } else if (a.kind == MarshintineWildlife.WOLF) {
            y.coat = r.nextInt(8) == 0 ? r.nextInt(4) : (r.nextBoolean() ? a.coat : b.coat) & 3; y.styled = true;
            if (a.tamed && b.tamed) { y.tamed = true; y.collar = a.collar; y.hp = (float) MarshintineWildlife.WOLF_TAME_HP * 0.5f; }
        } else if (a.kind == MarshintineFauna.WILDCAT) {
            y.bond = a.bond && b.bond;
        }
        return y;
    }
}
