package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineHusbandryEngine {

    public static class AnimalState {
        public boolean isBaby;
        public float growthTimer;   // Counts down from 90s to 0s for babies
        public float loveTimer;     // Active heart-particle mating window
        public float breedCooldown; // Prevents instant re-breeding
        public float shearCooldown; // Wool regrowth timer for Highland Baas
        public float eggTimer;      // Egg-laying timer for adult Chickens

        public AnimalState(boolean isBaby) {
            this.isBaby = isBaby;
            this.growthTimer = isBaby ? 90.0f : 0f;
            this.eggTimer = 45.0f + (float) (Math.random() * 45.0);
        }
    }

    public static final Map<Object, AnimalState> STATES = new ConcurrentHashMap<>();

    public static void reset() {
        STATES.clear();
    }

    public static AnimalState getState(Object entity) {
        return STATES.computeIfAbsent(entity, k -> new AnimalState(false));
    }

    public static boolean isBaby(Object entity) {
        AnimalState s = STATES.get(entity);
        return s != null && s.isBaby;
    }

    // Returns status message if player interacted with a nearby animal (breed, shear, or milk), or null
    public static String tryInteractAnimals(
            double px, double py, double pz, float yawDeg, float pitchDeg,
            BetaMenuSystem menu, int selectedSlot) {
        if (menu == null || selectedSlot < 0 || selectedSlot >= menu.invIds.length) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;

        double yawRad = Math.toRadians(yawDeg);
        double pitchRad = Math.toRadians(pitchDeg);
        // Same forward vector as the game's block targeting (yaw 0 looks toward -Z)
        double dx = Math.sin(yawRad) * Math.cos(pitchRad);
        double dy = -Math.sin(pitchRad);
        double dz = -Math.cos(yawRad) * Math.cos(pitchRad);

        HorizonWildlifeSystem.ExtendedFauna bestChicken = null;
        double bestDist = 4.2;

        for (HorizonWildlifeSystem.ExtendedFauna f : HorizonWildlifeSystem.EXTENDED_FAUNA) {
            if (!"CHICKEN".equals(f.kind)) continue;
            double toX = f.x - px, toY = (f.y + 0.35) - (py + 1.55), toZ = f.z - pz;
            double proj = toX * dx + toY * dy + toZ * dz;
            if (proj < 0.2 || proj > bestDist) continue;
            double perpSq = (toX * toX + toY * toY + toZ * toZ) - proj * proj;
            if (perpSq <= 0.75 * 0.75) {
                bestChicken = f;
                bestDist = proj;
            }
        }

        if (bestChicken != null) {
            AnimalState st = getState(bestChicken);
            // Feed Barley/Seeds (100) or Sweet Roseberries (102) to trigger Love Mode or speed baby growth
            if (heldId == 100 || heldId == 102) {
                consumeOne(menu, selectedSlot);
                if (st.isBaby) {
                    st.growthTimer = Math.max(0f, st.growthTimer - 25.0f);
                    if (st.growthTimer == 0f) st.isBaby = false;
                    return "[HUSBANDRY] FED BABY CHICK (GROWTH ACCELERATED)!";
                }
                if (st.breedCooldown > 0f) {
                    return "[HUSBANDRY] CHICKEN IS RESTING BEFORE BREEDING AGAIN.";
                }
                st.loveTimer = 25.0f;
                // Check for a nearby mate in Love Mode
                for (HorizonWildlifeSystem.ExtendedFauna mate : HorizonWildlifeSystem.EXTENDED_FAUNA) {
                    if (mate == bestChicken || !"CHICKEN".equals(mate.kind)) continue;
                    AnimalState mateSt = getState(mate);
                    double distSq = (mate.x - bestChicken.x) * (mate.x - bestChicken.x)
                                  + (mate.z - bestChicken.z) * (mate.z - bestChicken.z);
                    if (mateSt.loveTimer > 0f && distSq <= 6.0 * 6.0) {
                        st.loveTimer = 0f;
                        mateSt.loveTimer = 0f;
                        st.breedCooldown = 45.0f;
                        mateSt.breedCooldown = 45.0f;
                        HorizonWildlifeSystem.ExtendedFauna baby = new HorizonWildlifeSystem.ExtendedFauna(
                            "CHICKEN", (bestChicken.x + mate.x) * 0.5f, bestChicken.y, (bestChicken.z + mate.z) * 0.5f, 1
                        );
                        STATES.put(baby, new AnimalState(true));
                        HorizonWildlifeSystem.EXTENDED_FAUNA.add(baby);
                        return "[HUSBANDRY] BRED A BABY HIGHLAND CHICK!";
                    }
                }
                return "[HUSBANDRY] HIGHLAND CHICKEN ENTERED LOVE MODE - FEED A MATE NEARBY!";
            }
        }
        return null;
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        if (menu.invCounts[slot] > 0) {
            menu.invCounts[slot]--;
            if (menu.invCounts[slot] <= 0) {
                menu.invIds[slot] = 0;
                menu.invCounts[slot] = 0;
            }
        }
    }

    public static void tick(float dt, BetaMenuSystem menu) {
        for (HorizonWildlifeSystem.ExtendedFauna f : HorizonWildlifeSystem.EXTENDED_FAUNA) {
            if (!"CHICKEN".equals(f.kind)) continue;
            AnimalState st = getState(f);
            if (st.loveTimer > 0f) st.loveTimer = Math.max(0f, st.loveTimer - dt);
            if (st.breedCooldown > 0f) st.breedCooldown = Math.max(0f, st.breedCooldown - dt);
            if (st.isBaby) {
                st.growthTimer -= dt;
                if (st.growthTimer <= 0f) {
                    st.isBaby = false;
                }
            } else {
                st.eggTimer -= dt;
                if (st.eggTimer <= 0f) {
                    st.eggTimer = 75.0f + (float) (Math.random() * 45.0);
                    if (menu != null) {
                        menu.addItem((byte) 100, 1); // Fresh farm forage / nesting drop
                    }
                }
            }
        }
    }

    public static void renderLoveHearts3D() {
        glDisable(GL_TEXTURE_2D);
        double bob = Math.sin(System.currentTimeMillis() * 0.008) * 0.08;
        for (HorizonWildlifeSystem.ExtendedFauna f : HorizonWildlifeSystem.EXTENDED_FAUNA) {
            AnimalState st = STATES.get(f);
            if (st == null || st.loveTimer <= 0f) continue;
            float hx = f.x;
            float hy = f.y + 0.95f + (float) bob;
            float hz = f.z;
            float s = 0.08f;
            glColor3f(0.98f, 0.36f, 0.68f);
            glBegin(GL_QUADS);
            glVertex3f(hx - s, hy + s, hz); glVertex3f(hx + s, hy + s, hz);
            glVertex3f(hx + s, hy - s, hz); glVertex3f(hx - s, hy - s, hz);
            glVertex3f(hx, hy + s, hz - s); glVertex3f(hx, hy + s, hz + s);
            glVertex3f(hx, hy - s, hz + s); glVertex3f(hx, hy - s, hz - s);
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }
}