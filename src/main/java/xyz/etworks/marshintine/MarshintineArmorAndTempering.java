package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineArmorAndTempering {

    // 0 = Helmet, 1 = Chestplate, 2 = Leggings, 3 = Boots
    public static final String[] ARMOR_TIERS = new String[4];
    public static final int[] ARMOR_DEFENSE = new int[4];
    public static final Map<Integer, Integer> TEMPER_LEVELS = new ConcurrentHashMap<>();

    public static void reset() {
        Arrays.fill(ARMOR_TIERS, "NONE");
        Arrays.fill(ARMOR_DEFENSE, 0);
        TEMPER_LEVELS.clear();
    }

    public static int getTotalArmorDefense() {
        int sum = 0;
        for (int d : ARMOR_DEFENSE) sum += d;
        return Math.min(20, sum);
    }

    // Forge & equip next armor piece at Tinker Station (88) or Rose Kiln (8) using Heather Wool (30), Cobalt (85), Amethyst (86), or Rose Gold (87)
    public static String tryForgeOrEquipArmor(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if ((targetBlock != 88 && targetBlock != 8) || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (menu.invCounts[selectedSlot] < 2) return null;

        String tierName = null;
        int baseDef = 0;
        if (heldId == 30) { tierName = "HEATHER LEATHER"; baseDef = 2; }
        else if (heldId == 85) { tierName = "DEEP COBALT"; baseDef = 3; }
        else if (heldId == 86) { tierName = "HIGHLAND AMETHYST"; baseDef = 4; }
        else if (heldId == 87) { tierName = "E_DX ROSE-GOLD"; baseDef = 5; }
        if (tierName == null) return null;

        // Pick lowest-defense armor slot to upgrade/equip
        int bestSlot = 0;
        for (int i = 1; i < 4; i++) {
            if (ARMOR_DEFENSE[i] < ARMOR_DEFENSE[bestSlot]) bestSlot = i;
        }
        String[] slotNames = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
        ARMOR_TIERS[bestSlot] = tierName;
        ARMOR_DEFENSE[bestSlot] = baseDef;

        menu.invCounts[selectedSlot] -= 2;
        if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
        RecipeUnlockJournal.unlock(tierName + " " + slotNames[bestSlot], "ARMORY");
        return "[ARMORY] FORGED & EQUIPPED " + tierName + " " + slotNames[bestSlot] + " (TOTAL ARMOR: " + getTotalArmorDefense() + "/20)!";
    }

    // Temper any tool or weapon (15-17, 56, 89-91) at Tinker Station (88) using Rose Gold Ingot (87) in inventory
    public static String tryTemperHeldTool(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if (targetBlock != 88 || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        boolean isTool = (heldId >= 15 && heldId <= 17) || heldId == 56 || (heldId >= 89 && heldId <= 91);
        if (!isTool) return null;

        int ingotSlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            if ((menu.invIds[i] & 0xFFFF) == 87 && menu.invCounts[i] > 0) { ingotSlot = i; break; }
        }
        if (ingotSlot == -1) return null;

        int curLvl = TEMPER_LEVELS.getOrDefault(heldId, 0);
        if (curLvl >= 5) return "[TINKER FORGE] TOOL IS ALREADY MAX TEMPERED (+V)!";

        menu.invCounts[ingotSlot]--;
        if (menu.invCounts[ingotSlot] <= 0) { menu.invIds[ingotSlot] = 0; menu.invCounts[ingotSlot] = 0; }

        int nextLvl = curLvl + 1;
        TEMPER_LEVELS.put(heldId, nextLvl);
        return "[TINKER FORGE] TEMPERED HELD TOOL TO +" + nextLvl + " (SHARPNESS & HASTE BOOST)!";
    }

    public static float getToolDamageBonus(int heldId) {
        return TEMPER_LEVELS.getOrDefault(heldId, 0) * 1.5f;
    }
}