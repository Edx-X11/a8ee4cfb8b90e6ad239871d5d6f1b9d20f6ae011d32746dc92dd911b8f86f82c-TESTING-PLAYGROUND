package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineBaublesAndCharms {

    public enum SlotType {
        AMULET,
        RING_LEFT,
        RING_RIGHT,
        BELT,
        CROWN,
        CLOAK,
        CHARM
    }

    public static class BaubleItem {
        public final String id;
        public final String name;
        public final SlotType slot;
        public final int sourceItemId;
        public final String perkSummary;

        public BaubleItem(String id, String name, SlotType slot, int sourceItemId, String perkSummary) {
            this.id = id;
            this.name = name;
            this.slot = slot;
            this.sourceItemId = sourceItemId;
            this.perkSummary = perkSummary;
        }
    }

    public static final Map<SlotType, BaubleItem> EQUIPPED = new ConcurrentHashMap<>();
    public static final Map<Integer, BaubleItem> CATALOG = new LinkedHashMap<>();

    static {
        reg(93,  new BaubleItem("VITALITY_AMULET", "Rose Gold Vitality Amulet",   SlotType.AMULET,     93,  "+4 Max HP & Steady Rose Regen"));
        reg(86,  new BaubleItem("AMETHYST_RING",   "Highland Amethyst Ring",      SlotType.RING_LEFT,  86,  "+25% Mining & Geode Fortune"));
        reg(85,  new BaubleItem("COBALT_RING",     "Deep Cobalt Magnet Ring",     SlotType.RING_RIGHT, 85,  "+1.5 Block Reach & Knockback Guard"));
        reg(100, new BaubleItem("HEATHER_BELT",    "Woven Heather Strider Belt",  SlotType.BELT,       100, "+20% Sprint Speed & Step Assist"));
        reg(7,   new BaubleItem("ROSE_CROWN",      "E_DX Rose Crystal Circlet",   SlotType.CROWN,      7,   "Cave Night-Sight & +15% Aura"));
        reg(30,  new BaubleItem("WRAITH_CLOAK",    "Heather Fleece Feather Cloak",SlotType.CLOAK,      30,  "-60% Fall Damage & Gale Stability"));
        reg(92,  new BaubleItem("INFERNAL_CHARM",  "Cairn Wraith Sovereign Charm",SlotType.CHARM,      92,  "+3.5 Melee Attack & Fire Ward"));
    }

    private static void reg(int itemId, BaubleItem item) {
        CATALOG.put(itemId, item);
    }

    public static void reset() {
        EQUIPPED.clear();
    }

    public static boolean hasBauble(String id) {
        for (BaubleItem b : EQUIPPED.values()) {
            if (b.id.equals(id)) return true;
        }
        return false;
    }

    // Shift+Right-Click air/ground with a Bauble item (or run /bauble) to equip/unequip into its 7-slot Bauble belt!
    public static String tryEquipFromHand(BetaMenuSystem menu, int selectedSlot) {
        if (menu == null || selectedSlot < 0 || selectedSlot >= menu.invIds.length) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        BaubleItem spec = CATALOG.get(heldId);
        if (spec == null || menu.invCounts[selectedSlot] <= 0) return null;

        BaubleItem prev = EQUIPPED.put(spec.slot, spec);
        menu.invCounts[selectedSlot]--;
        if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
        if (prev != null) {
            menu.addItem((byte) prev.sourceItemId, 1);
        }
        RecipeUnlockJournal.unlock("Bauble: " + spec.name, "BAUBLES");
        return "[BAUBLES] EQUIPPED [" + spec.slot.name() + "]: " + spec.name.toUpperCase() + " (" + spec.perkSummary + ")";
    }

    public static int getBonusMaxHealth() {
        return hasBauble("VITALITY_AMULET") ? 4 : 0;
    }

    public static float getBonusMeleeDamage() {
        return hasBauble("INFERNAL_CHARM") ? 3.5f : 0f;
    }

    public static float getSpeedBonus() {
        return hasBauble("HEATHER_BELT") ? 0.20f : 0f;
    }

    public static String getSummary() {
        if (EQUIPPED.isEmpty()) return "Empty (Hold Rose Charm 93, Amethyst 86, Cobalt 85, Heather 100, Wool 30 & Shift+Right-Click or /bauble)";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<SlotType, BaubleItem> e : EQUIPPED.entrySet()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(e.getKey().name()).append(": ").append(e.getValue().name);
        }
        return sb.toString();
    }
}