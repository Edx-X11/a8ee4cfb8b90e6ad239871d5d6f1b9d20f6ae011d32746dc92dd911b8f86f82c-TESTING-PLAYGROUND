package xyz.etworks.marshintine;

import java.util.*;

public final class ToolAttributeSystem {
    // AttributeFix: Uncapped attribute ceilings (up to 1024 health, level X enchants)
    public static int maxPlayerHealth = 20;
    public static final Map<Integer, Integer> slotDurability = new HashMap<>();
    public static final Map<Integer, String> slotEnchantName = new HashMap<>();
    public static final Map<Integer, Integer> slotEnchantLevel = new HashMap<>();

    public static boolean isToolOrWeapon(int id) {
        return (id >= 15 && id <= 20) || (id >= 89 && id <= 91);
    }

    public static int getMaxDurability(int id) {
        int unbreaking = 0;
        return switch (id) {
            case 15 -> 60;
            case 16, 18, 19, 20 -> 156;
            case 17 -> 512; case 89, 90, 91 -> 850;
            default -> 0;
        } + unbreaking;
    }

    public static int getDurability(int slot, int id) {
        if (!isToolOrWeapon(id)) return 0;
        return slotDurability.computeIfAbsent(slot, s -> getMaxDurability(id));
    }

    public static boolean damageTool(int slot, int id) {
        if (MarshintineToolWear.menu != null && MarshintineToolWear.wears(id)) { MarshintineToolWear.use(slot, 1); return false; }   // v0.1.91: real wear in the slot's tag; a broken tool is kept
        if (!isToolOrWeapon(id)) return false;
        int lvl = slotEnchantLevel.getOrDefault(slot, 0);
        if ("UNBREAKING".equals(slotEnchantName.get(slot)) && Math.random() < (lvl * 0.15)) return false;
        int cur = getDurability(slot, id) - 1;
        if (cur <= 0) {
            slotDurability.remove(slot);
            slotEnchantName.remove(slot);
            slotEnchantLevel.remove(slot);
            return true; // Tool broke!
        }
        slotDurability.put(slot, cur);
        return false;
    }

    public static void clearSlot(int slot) {
        slotDurability.remove(slot);
        slotEnchantName.remove(slot);
        slotEnchantLevel.remove(slot);
    }

    public static float getMiningBonus(int slot) {
        if ("EFFICIENCY".equals(slotEnchantName.get(slot))) {
            return 1.0f + slotEnchantLevel.getOrDefault(slot, 1) * 0.45f;
        }
        return 1.0f;
    }

    public static int getFortuneBonus(int slot) {
        if ("FORTUNE".equals(slotEnchantName.get(slot))) {
            return 1 + (int) (Math.random() * (slotEnchantLevel.getOrDefault(slot, 1) + 1));
        }
        return 1;
    }
}