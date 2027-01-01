package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.253 co-op: when someone else breaks a rack, pot, jar or workshop, this player's share of what was kept there comes out. */
public class V01253CoopKeptTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        String key = MarshintineStorage.chestKey(11, 70, -4);
        MarshintinePottery.PLANTS.put(key, 38);
        MarshintineDrying.Rack r = new MarshintineDrying.Rack(); r.item[0] = 12; r.item[1] = 13; MarshintineDrying.RACKS.put(key, r);
        List<int[]> got = MarshintineMachinesGlue.keptAt(key);
        int plants = 0, hung = 0; for (int[] d : got) { if (d[0] == 38) plants += d[1]; if (d[0] == 12 || d[0] == 13) hung += d[1]; }
        check("what a flower pot and a rack kept there comes out", plants == 1 && hung == 2 && got.size() == 3);
        check("and is forgotten, so it can't come back if something is built there", !MarshintinePottery.PLANTS.containsKey(key) && !MarshintineDrying.RACKS.containsKey(key) && MarshintineMachinesGlue.keptAt(key).isEmpty());
        check("an empty place gives nothing", MarshintineMachinesGlue.keptAt(MarshintineStorage.chestKey(0, 64, 0)).isEmpty());
        String m = src("MarshintineMachinesGlue.java");
        check("it covers pots and plates, racks, jars, flower pots, workshops and smokehouses", m.contains("for (int[] d : MarshintineLarder.broken(key))") && m.contains("for (int[] d : MarshintineDrying.broken(key))")
                && m.contains("for (int[] d : MarshintineBottles.broken(key))") && m.contains("int plant = MarshintinePottery.broken(key);") && m.contains("for (int[] d : MarshintineIndustry.broken(key))") && m.contains("for (int[] d : MarshintineSmokeworks.broken(key))"));
        check("the player's share drops where the block stood", m.contains("for (int[] d : keptAt(MarshintineStorage.chestKey(x, y, z))) for (int k = 0; k < d[1]; k++) app.drops.add("));
        String c = src("MarshintineCoop.java");
        check("the host: a guest breaking it lets go of the host's share", c.contains("game.world().setBlock(x, y, z, id, meta);\n                    if (id == 0 && was > 0) game.remoteCleared(x, y, z, was, wasMeta);")
                || c.contains("game.world().setBlock(x, y, z, id, meta);\r\n                    if (id == 0 && was > 0) game.remoteCleared(x, y, z, was, wasMeta);"));
        check("a guest: the host or another guest breaking it lets go of the guest's share", c.contains("if (was != id) game.world().setBlock(x, y, z, id, m); else game.world().setMeta(x, y, z, m); if (id == 0 && was > 0) game.remoteCleared(x, y, z, was, wasMeta);"));
        check("only when it's cleared to air (a block changing its look keeps its things)", c.split("game.remoteCleared\\(").length == 3 && c.indexOf("if (id == 0 && was > 0) game.remoteCleared") > 0);
        check("the game passes it on", src("MarshintineSocialGlue.java").contains("@Override public void remoteCleared(int x, int y, int z, int oldId, int oldMeta) { app.machines.remoteCleared(x, y, z); }"));
        check("the break rules the maintenance runs keep are still there", m.contains("if (app.social != null) app.social.containerChanged(key);") && src("MarshintineSocialGlue.java").contains("app.chunkWorld.changeListener = (x, y, z, id, meta) -> { if (!coop.applyingRemote) coop.requestBlock(x, y, z, id, meta); };"));
        String sg = src("MarshintineSocialGlue.java");
        check("a guest's saturation, exhaustion and levels are kept by the host", sg.contains("p.saturation = app.hungerState.saturation; p.exhaustion = app.hungerState.exhaustion; p.xp = MarshintineExperience.save();"));
        check("and given back, with hunger, which was kept but never given back", sg.contains("app.hungerState.hunger = Math.max(0, Math.min(20, p.hunger)); app.playerHunger = app.hungerState.hunger;")
                && sg.contains("if (p.xp != null) MarshintineExperience.load(p.xp);") && sg.indexOf("if (p.xp != null) MarshintineExperience.load(p.xp);") > sg.indexOf("void applyPlayerBytes("));
        java.nio.file.Path tmp = java.nio.file.Files.createTempDirectory("v01253");
        MarshintinePlayerData.Player a = new MarshintinePlayerData.Player(); a.hunger = 13; a.saturation = 4.5f; a.exhaustion = 1.25f; a.xp = new int[]{7, 3};
        MarshintineSession keep = MarshintineSession.current; MarshintineSession.current = null;
        MarshintinePlayerData.Player b;
        try { MarshintinePlayerData.writePlayer(tmp, a); b = MarshintinePlayerData.readPlayer(tmp); } finally { MarshintineSession.current = keep; }
        check("the player file carries them (round trip)", b != null && b.hunger == 13 && b.saturation == 4.5f && b.exhaustion == 1.25f && b.xp != null && b.xp[0] == 7 && b.xp[1] == 3);
        System.out.println("V01253CoopKeptTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01253 COOP KEPT CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
