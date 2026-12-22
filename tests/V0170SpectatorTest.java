package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.70: Spectator mode (fly through blocks, touch nothing, the wheel sets the speed, saved with the player). */
public class V0170SpectatorTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        // ---- modes and commands ----
        check(MarshintineSpectator.parse("spectator") == 3 && MarshintineSpectator.parse("sp") == 3 && MarshintineSpectator.parse("3") == 3, "/gamemode spectator, sp and 3 all mean Spectator");
        check(MarshintineSpectator.parse("creative") == 1 && MarshintineSpectator.parse("S") == 0 && MarshintineSpectator.parse("adventure") == -1, "the other words still work, unknown ones are refused");
        check(MarshintineSpectator.clampMode(2) == 0 && MarshintineSpectator.clampMode(99) == 0 && MarshintineSpectator.clampMode(3) == 3, "a saved 2 or junk number reads as Survival, 3 stays Spectator");
        check(MarshintineSpectator.hint(3).contains("SPECTATOR"), "the chat line names the mode");

        // ---- speed ----
        int d = MarshintineSpectator.DEFAULT_SPEED;
        check(MarshintineSpectator.speed(d, false) == MarshintineSpectator.BASE_SPEED, "the default speed matches Creative flight");
        check(MarshintineSpectator.stepSpeed(d, 100) == MarshintineSpectator.SPEEDS.length - 1 && MarshintineSpectator.stepSpeed(d, -100) == 0, "the wheel stops at the slowest and fastest steps");
        check(MarshintineSpectator.speed(d + 1, false) > MarshintineSpectator.speed(d, false) && MarshintineSpectator.speed(d, true) == 2 * MarshintineSpectator.speed(d, false), "wheel up is faster, Sprint doubles it");
        check(MarshintineSpectator.speedLabel(d).equals("FLY SPEED x1") && MarshintineSpectator.speedLabel(4).equals("FLY SPEED x1.5"), "the speed label reads cleanly (" + MarshintineSpectator.speedLabel(4) + ")");

        // ---- movement: through anything, inside the world ----
        double[] v = MarshintineSpectator.velocity(1, 0, false, false, 0, d, false);
        check(Math.abs(v[0]) < 1e-9 && v[2] < 0 && v[1] == 0, "forward at yaw 0 flies along -Z (north), level");
        double[] up = MarshintineSpectator.velocity(0, 0, true, false, 0, 0, false), up2 = MarshintineSpectator.velocity(0, 0, true, false, 0, d, false);
        check(up[1] > 0 && up[1] < up2[1], "Space rises, and slowly at the slowest speed");
        double[] floor = MarshintineSpectator.move(0, InfiniteChunkWorld.MIN_Y + 2, 0, new double[]{0, -1000, 0}, 1);
        double[] roof = MarshintineSpectator.move(0, InfiniteChunkWorld.MAX_Y - 4, 0, new double[]{0, 1000, 0}, 1);
        check(floor[1] >= InfiniteChunkWorld.MIN_Y + 1 && roof[1] <= InfiniteChunkWorld.MAX_Y - 2, "you can't fly out of the bottom or top of the world");

        // ---- the game itself ----
        MarshintineGameApp g = new MarshintineGameApp();
        g.chunkWorld.init(null);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 40; y < 70; y++) g.chunkWorld.setBlock(x, y, z, (byte) 3);
        g.px = 0.5; g.py = 50; g.pz = 0.5;
        g.setGameMode(3);
        check(g.spectator && g.creative && g.flying && g.gameMode() == 3, "Spectator: flying, no harm, mode number 3");
        g.playerHealth = 10; g.hurtPlayer(6, "TEST");
        check(g.playerHealth == 10, "nothing hurts a spectator");
        g.updateFlightToggle(true, 0.01f); g.updateFlightToggle(false, 0.01f); g.updateFlightToggle(true, 0.01f);
        check(g.flying, "double-tapping Space doesn't drop a spectator out of the air");
        check(g.collidesBox(g.px, g.py, g.pz), "(set-up: the spectator is inside solid rock)");
        g.setGameMode(0);
        check(!g.spectator && !g.creative && !g.flying, "back to Survival");
        check(!g.collidesBox(g.px, g.py, g.pz) && g.py >= 70, "leaving Spectator inside rock lifts you to open air (y " + g.py + ")");
        g.setGameMode(true);
        check(g.creative && !g.spectator && g.gameMode() == 1, "Creative still works through the old switch");

        // ---- saved with the player ----
        Path dir = Files.createTempDirectory("spec170");
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
        p.gameMode = 3;
        MarshintinePlayerData.writePlayer(dir, p);
        check(MarshintinePlayerData.readPlayer(dir).gameMode == 3, "Spectator survives a save and reload");

        // ---- every way of touching the world is closed (source checks) ----
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String in = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(app.contains("if (spectator) { targetBlock = null;"), "no block is targeted, so nothing breaks or gets an outline");
        check(app.contains("if (!spectator && dist <= 0.75"), "items on the ground are not picked up");
        check(app.contains("if (!spectator) pressPlate(l, px, py, pz, true)"), "pressure plates ignore a spectator");
        check(app.contains("combatRightClick(!spectator"), "no shield, bow or other held use");
        check(app.contains("!spectator && GameOptions.showHand") && app.contains("drawSpectatorHud"), "no hand or hotbar, a SPECTATOR tag instead");
        check(app.contains("!spectator && MarshintineSurvival.suffocates"), "no buried overlay, so you see the caves around you");
        check(in.contains("if (app.spectator && app.menu.screen == BetaMenuSystem.Screen.IN_GAME) return;"), "clicks do nothing in the world");
        check(in.contains("if (app.spectator) return;   // v0.1.70: no inventory"), "E opens nothing");
        check(in.contains("&& !app.spectator) {") && in.contains("app.spectatorSpeed = MarshintineSpectator.stepSpeed"), "no dropping items, and the wheel sets the speed");

        System.out.println(fails == 0 ? "ALL " + n + " V0170 SPECTATOR CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
