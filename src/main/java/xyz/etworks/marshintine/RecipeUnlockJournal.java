package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class RecipeUnlockJournal {
    public static final class Toast {
        public final String title, subtitle;
        public float timer = 4.2f;
        public Toast(String title, String subtitle) { this.title = title; this.subtitle = subtitle; }
    }

    public static final Set<String> UNLOCKED = new LinkedHashSet<>();
    public static final List<Toast> TOASTS = new ArrayList<>();
    public static boolean journalOpen = false;

    public static void clear() { UNLOCKED.clear(); TOASTS.clear(); journalOpen = false; }

    public static void onItemObtained(int id) {
        switch (id) {
            case 4 -> unlock("TIMBER CARPENTRY", "PLANKS, STICKS, CRAFTING TABLE & CHEST");
            case 7 -> unlock("ROSE CRYSTAL ARTISAN", "ROSE PICKAXE, SWORD, KILN & ENCHANT TABLE");
            case 30 -> unlock("HIGHLAND WEAVER", "HIGHLAND BED, STOOL & QUARK BACKPACK");
            case 46 -> unlock("LOCH ANGLER", "CAMPFIRE ROASTING & ROSE KILN COOKING");
            case 85, 86, 87 -> unlock("TINKERS MASTER SMITH", "TINKER STATION, VEIN HAMMER & CLEAVER");
            case 92 -> unlock("CAIRN CHAMPION SLAYER", "INFERNAL LOOT BAG & VITALITY CHARM");
        }
    }

    public static void unlock(String title, String subtitle) {
        if (UNLOCKED.add(title)) {
            TOASTS.add(new Toast(title, subtitle));
        }
    }

    public static void tick(float dt) {
        Iterator<Toast> it = TOASTS.iterator();
        while (it.hasNext()) {
            Toast t = it.next();
            t.timer -= dt;
            if (t.timer <= 0f) it.remove();
        }
    }

    public static void renderHud(BetaMenuSystem ui, int w, int h) {
        if (!TOASTS.isEmpty()) {
            Toast t = TOASTS.get(0);
            int bx = w - 310, by = 14;
            glDisable(GL_TEXTURE_2D);
            glColor3f(0.10f, 0.08f, 0.14f);
            glBegin(GL_QUADS); glVertex2f(bx, by); glVertex2f(bx + 296, by); glVertex2f(bx + 296, by + 48); glVertex2f(bx, by + 48); glEnd();
            glColor3f(0.96f, 0.45f, 0.71f);
            glBegin(GL_LINE_LOOP); glVertex2f(bx, by); glVertex2f(bx + 296, by); glVertex2f(bx + 296, by + 48); glVertex2f(bx, by + 48); glEnd();
            ui.drawText(bx + 10, by + 8, "RECIPE UNLOCKED: " + t.title, 1.25f, 0.96f, 0.45f, 0.71f);
            ui.drawText(bx + 10, by + 26, t.subtitle, 1.15f, 0.99f, 0.97f, 0.98f);
        }
        if (journalOpen) {
            int px = w / 2 - 210, py = h / 2 - 140;
            glDisable(GL_TEXTURE_2D);
            glColor3f(0.11f, 0.09f, 0.15f);
            glBegin(GL_QUADS); glVertex2f(px, py); glVertex2f(px + 420, py); glVertex2f(px + 420, py + 280); glVertex2f(px, py + 280); glEnd();
            glColor3f(0.96f, 0.45f, 0.71f);
            glBegin(GL_LINE_LOOP); glVertex2f(px, py); glVertex2f(px + 420, py); glVertex2f(px + 420, py + 280); glVertex2f(px, py + 280); glEnd();
            ui.drawText(px + 16, py + 12, "HIGHLAND RECIPE & MILESTONE JOURNAL (" + UNLOCKED.size() + "/6)", 1.45f, 0.96f, 0.45f, 0.71f);
            int row = 0;
            for (String u : UNLOCKED) {
                ui.drawText(px + 18, py + 44 + row * 34, "[UNLOCKED] " + u, 1.35f, 0.48f, 0.92f, 0.68f);
                row++;
            }
            if (UNLOCKED.isEmpty()) ui.drawText(px + 18, py + 48, "MINE TIMBER, ROSE CRYSTALS & ORES TO UNLOCK!", 1.25f, 0.80f, 0.76f, 0.84f);
            ui.drawText(px + 16, py + 254, "PRESS [J] OR [ESC] TO CLOSE JOURNAL", 1.2f, 0.75f, 0.70f, 0.80f);
        }
    }
}