package xyz.etworks.marshintine;

public final class TinkerForgeSystem {
    public static final byte TINKER_STATION = 88, VEIN_HAMMER = 89, EXCAVATOR = 90, CLEAVER = 91;

    // 3-part modular assembly: [0]=Head Material (85=Cobalt, 87=RoseGold, 86=Amethyst, 7=RoseCrystal), [1]=Binding (10=Planks, 30=Wool, 35=RoseDust), [2]=Handle (12=Stick, 4=Log)
    public static int resolveForgedTool(int head, int binding, int handle) {
        boolean validHead = (head == 85 || head == 87 || head == 86 || head == 7);
        boolean validBind = (binding == 10 || binding == 30 || binding == 35);
        boolean validHandle = (handle == 12 || handle == 4);
        if (!validHead || !validBind || !validHandle) return 0;
        if (head == 85 || head == 7) return VEIN_HAMMER; // 3x3 Stone/Ore Vein Hammer
        if (head == 86) return EXCAVATOR;                // 3x3 Soil/Sand Excavator
        return CLEAVER;                                  // Rose Gold Broad Cleaver
    }

    public static String getPartTrait(int head, int binding, int handle) {
        String hTrait = switch (head) {
            case 85 -> "MOMENTUM (COBALT)";
            case 87 -> "SHARP EDGE (ROSE GOLD)";
            case 86 -> "CRYSTAL REACH (AMETHYST)";
            default -> "ROSE RESONANCE";
        };
        String rTrait = (handle == 4) ? " + REINFORCED LOG" : " + LIGHTWEIGHT STICK";
        return hTrait + rTrait;
    }
}