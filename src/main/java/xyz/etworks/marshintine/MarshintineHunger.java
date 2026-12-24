package xyz.etworks.marshintine;

/**
 * Hunger, saturation and exhaustion (v0.1.5). Pure logic, no rendering or world access, so it can be unit tested.
 *
 * <ul>
 *   <li>hunger 0..20 (ten drumsticks), saturation 0..hunger, exhaustion 0..4 (overflow carries).</li>
 *   <li>Each time exhaustion passes 4 it drops by 4 and takes 1 saturation, or 1 hunger once saturation is empty.</li>
 *   <li>Regeneration: full hunger with saturation left heals 1 HP every 0.5 s; hunger 18+ heals 1 HP every 4 s.
 *       Healing costs exhaustion (up to 6 per heart).</li>
 *   <li>Hunger 6 or less: no sprinting. Hunger 0: 1 HP every 4 s, down to 10 HP on Easy, 1 HP on Normal, death on Hard.</li>
 *   <li>Peaceful: no drain; hunger refills.</li>
 * </ul>
 */
public final class MarshintineHunger {
    public static final int MAX = 20;
    public static final int PEACEFUL = 0, EASY = 1, NORMAL = 2, HARD = 3;

    // Exhaustion costs (per event, or per block moved)
    public static final float EX_SPRINT_BLOCK = 0.1f, EX_SWIM_BLOCK = 0.015f, EX_JUMP = 0.05f, EX_SPRINT_JUMP = 0.2f,
            EX_MINE = 0.005f, EX_ATTACK = 0.1f, EX_DAMAGE = 0.1f, EX_REGEN_MAX = 6f;
    public static final float FAST_REGEN_S = 0.5f, SLOW_REGEN_S = 4f, STARVE_S = 4f;
    /** Float clocks summed from small frame times fall a hair short; this keeps the intervals exact. */
    static final float EPS = 1e-4f;

    public int hunger = MAX;
    public float saturation = 5f, exhaustion = 0f;
    float regenTimer = 0f, starveTimer = 0f;

    public void reset() { hunger = MAX; saturation = 5f; exhaustion = 0f; regenTimer = 0f; starveTimer = 0f; }

    public void addExhaustion(float e) { if (e > 0) exhaustion = Math.min(40f, exhaustion + e * MarshintineShrines.hungerScale() * MarshintineBaubles.hungerScale()); }   /* v0.1.112 the Drover's Belt */   // v0.1.75: Eilid's blessing, the gods' anger

    public boolean canSprint() { return hunger > 6; }

    /** Eats food worth {@code food} hunger points; saturation gained is food * satMod * 2, never above hunger. */
    public void eat(int food, float satMod) {
        hunger = Math.min(MAX, hunger + Math.max(0, food));
        saturation = Math.min(hunger, saturation + food * satMod * 2f);
    }

    /** True when eating would help (not full). */
    public boolean wantsFood() { return hunger < MAX; }

    /**
     * Advances the clocks by dt seconds and returns the change in health (positive heals, negative starves).
     * The caller applies it and handles death.
     */
    public int tick(float dt, int health, int maxHealth, int difficulty) {
        if (difficulty == PEACEFUL) {
            exhaustion = 0f;
            regenTimer += dt;
            if (regenTimer >= FAST_REGEN_S - EPS) {
                regenTimer = 0f;
                if (hunger < MAX) hunger++;
                if (saturation < hunger) saturation = Math.min(hunger, saturation + 1f);
                return health < maxHealth ? 1 : 0;
            }
            return 0;
        }
        while (exhaustion >= 4f) {
            exhaustion -= 4f;
            if (saturation > 0f) saturation = Math.max(0f, saturation - 1f);
            else hunger = Math.max(0, hunger - 1);
        }
        if (saturation > hunger) saturation = hunger;
        int delta = 0;
        if (hunger >= MAX && saturation > 0f && health < maxHealth) {
            regenTimer += dt;
            if (regenTimer >= FAST_REGEN_S - EPS) {
                regenTimer -= FAST_REGEN_S;
                addExhaustion(Math.min(saturation, EX_REGEN_MAX));
                delta = 1;
            }
        } else if (hunger >= 18 && health < maxHealth) {
            regenTimer += dt;
            if (regenTimer >= SLOW_REGEN_S - EPS) {
                regenTimer -= SLOW_REGEN_S;
                addExhaustion(EX_REGEN_MAX);
                delta = 1;
            }
        } else regenTimer = 0f;
        if (hunger == 0) {
            starveTimer += dt;
            if (starveTimer >= STARVE_S - EPS) {
                starveTimer -= STARVE_S;
                int floor = difficulty == EASY ? 10 : (difficulty == NORMAL ? 1 : 0);
                if (health > floor) delta -= 1;
            }
        } else starveTimer = 0f;
        return delta;
    }

    /** Drumsticks shake when saturation is empty, faster as hunger runs low. */
    public boolean jitters() { return saturation <= 0f || hunger <= 6; }
}
