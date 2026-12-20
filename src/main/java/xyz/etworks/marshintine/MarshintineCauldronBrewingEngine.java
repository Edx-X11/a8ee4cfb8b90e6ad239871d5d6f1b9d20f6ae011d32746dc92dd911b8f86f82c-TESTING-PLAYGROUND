package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineCauldronBrewingEngine {

    public static class CauldronState {
        public final int x, y, z;
        public int waterLevel = 3; // 0..3 doses
        public String potionId = "WATER";
        public String form = "POTION"; // "POTION", "SPLASH", "LINGERING"
        public int amplifier = 1;
        public float durationSec = 90f;
        public float r = 0.25f, g = 0.55f, b = 0.96f;

        public CauldronState(int x, int y, int z) {
            this.x = x; this.y = y; this.z = z;
        }
    }

    public static final Map<String, CauldronState> CAULDRONS = new ConcurrentHashMap<>();

    public static void reset() {
        CAULDRONS.clear();
    }

    // Right-click a Slate Wall (66) basin above Campfire (72) or Magma (39) to fill, infuse ingredients, or bottle/drink!
    public static String tryInteractCauldron(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        if (world.getBlock(bx, by, bz) != 66) return null;

        byte below = world.getBlock(bx, by - 1, bz);
        boolean isHeated = (below == 72 || below == 39);
        String k = bx + "," + by + "," + bz;
        CauldronState c = CAULDRONS.get(k);
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;

        // 1. Fill Cauldron with Water Bucket (77)
        if (heldId == 77) {
            CauldronState fresh = new CauldronState(bx, by, bz);
            CAULDRONS.put(k, fresh);
            return "[CAULDRON] FILLED BREWING CAULDRON WITH LOCH WATER (3/3 DOSES)!";
        }

        if (c == null || c.waterLevel <= 0) return null;
        if (!isHeated) return "[CAULDRON] PLACE OVER A CAMPFIRE (72) OR MAGMA (39) TO HEAT THE BREW!";

        // 2. Drink / Bottle dose using Paper Cup (143) or Empty Bucket (76) or bare hand (0)
        if (heldId == 0 || heldId == 143 || heldId == 76) {
            if ("WATER".equals(c.potionId)) {
                return "[CAULDRON] BOILING WATER READY - ADD ROSEBERRIES (102), AMETHYST (86), SULFUR (96), LICHEN (95) OR TROUT (46)!";
            }
            c.waterLevel--;
            if (c.waterLevel <= 0) CAULDRONS.remove(k);
            applyBrewToPlayer(c);
            return "[CAULDRON] DRANK " + c.form + " OF " + c.potionId + " (" + c.waterLevel + "/3 DOSES LEFT)!";
        }

        // 3. Infuse Brewing Ingredients (inspired by Cauldron Brewing datapack & Brewing Extension)
        consumeOne(menu, selectedSlot);
        if (heldId == 102 && "WATER".equals(c.potionId)) {
            c.potionId = "AWKWARD"; c.r = 0.45f; c.g = 0.36f; c.b = 0.88f;
            return "[CAULDRON] BREWED AWKWARD BASE ELIXIR!";
        }
        if (heldId == 86) {
            if ("AWKWARD".equals(c.potionId)) {
                c.potionId = "REGENERATION"; c.r = 0.96f; c.g = 0.42f; c.b = 0.72f;
                return "[CAULDRON] BREWED ELIXIR OF ROSE REGENERATION!";
            } else {
                c.amplifier = 2; // Glowstone-style potency boost!
                return "[CAULDRON] INFUSED AMETHYST DUST -> POTENCY UPGRADED TO LEVEL II!";
            }
        }
        if (heldId == 96) {
            if ("AWKWARD".equals(c.potionId)) {
                c.potionId = "STRENGTH"; c.r = 0.96f; c.g = 0.56f; c.b = 0.22f;
                return "[CAULDRON] BREWED ELIXIR OF HIGHLAND STRENGTH!";
            } else {
                c.durationSec = 240f; // Redstone-style extended duration!
                return "[CAULDRON] INFUSED SULFUR -> DURATION EXTENDED TO 4:00!";
            }
        }
        if (heldId == 99) {
            c.potionId = "SWIFTNESS"; c.r = 0.38f; c.g = 0.84f; c.b = 0.96f;
            return "[CAULDRON] BREWED ELIXIR OF SWIFTNESS!";
        }
        if (heldId == 100) {
            c.potionId = "LEAPING"; c.r = 0.44f; c.g = 0.92f; c.b = 0.48f;
            return "[CAULDRON] BREWED ELIXIR OF HIGHLAND LEAPING!";
        }
        if (heldId == 95) {
            c.potionId = "NIGHT_VISION"; c.r = 0.34f; c.g = 0.44f; c.b = 0.94f;
            return "[CAULDRON] BREWED ELIXIR OF NIGHT VISION!";
        }
        if (heldId == 46) {
            c.potionId = "WATER_BREATHING"; c.r = 0.24f; c.g = 0.76f; c.b = 0.88f;
            return "[CAULDRON] BREWED ELIXIR OF LOCH WATER BREATHING!";
        }
        if (heldId == 97) {
            c.potionId = "SLOW_FALLING"; c.r = 0.96f; c.g = 0.86f; c.b = 0.94f;
            return "[CAULDRON] BREWED ELIXIR OF CHERRY-BLOSSOM SLOW FALLING!";
        }
        if (heldId == 94) {
            c.potionId = "TURTLE_MASTER"; c.r = 0.56f; c.g = 0.36f; c.b = 0.68f;
            return "[CAULDRON] BREWED ELIXIR OF CAIRN RESISTANCE!";
        }
        if (heldId == 39) { // Highland Magma
            c.potionId = "FIRE_RESISTANCE"; c.r = 0.98f; c.g = 0.52f; c.b = 0.16f;
            return "[CAULDRON] BREWED ELIXIR OF FIRE RESISTANCE!";
        }
        if (heldId == 13) {
            c.form = "SPLASH";
            return "[CAULDRON] CATALYZED INTO SPLASH POTION!";
        }
        if (heldId == 7) {
            c.form = "LINGERING";
            return "[CAULDRON] CATALYZED INTO LINGERING ROSE MIST POTION!";
        }
        return "[CAULDRON] INFUSED INGREDIENT INTO BREW!";
    }

    private static void applyBrewToPlayer(CauldronState c) {
        MarshintineAlchemyAndEffects.apply(c.potionId, c.potionId.replace('_', ' '), c.amplifier, c.durationSec);
        RecipeUnlockJournal.unlock("Cauldron Brew: " + c.potionId, "ALCHEMY");
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        if (menu.invCounts[slot] > 0) {
            menu.invCounts[slot]--;
            if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
        }
    }

    public static void renderCauldronLiquids3D() {
        if (CAULDRONS.isEmpty()) return;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        for (CauldronState c : CAULDRONS.values()) {
            if (c.waterLevel <= 0) continue;
            float topY = c.y + 0.55f + (c.waterLevel * 0.14f);
            glColor4f(c.r, c.g, c.b, 0.85f);
            glBegin(GL_QUADS);
            glVertex3f(c.x + 0.15f, topY, c.z + 0.15f);
            glVertex3f(c.x + 0.85f, topY, c.z + 0.15f);
            glVertex3f(c.x + 0.85f, topY, c.z + 0.85f);
            glVertex3f(c.x + 0.15f, topY, c.z + 0.85f);
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }
}