package xyz.etworks.marshintine;

import java.util.Locale;

import static org.lwjgl.opengl.GL11.*;

/**
 * Colour-vision markers (Alpha v0.1.12). With a colour-vision mode on (Options &gt; Accessibility), everything the
 * game says with colour alone is also said with words or shapes, on top of the screen filter in
 * {@link MarshintinePostFx}:
 * <ul>
 *   <li>Marshdust wire, torches, repeaters, lamps and rails in the crosshair show their state in words
 *       ("POWER 7", "OFF", "LIT", "ACTIVE").</li>
 *   <li>Poison shows a "POISONED" tag beside the hearts (as well as the green hearts) with the seconds left.</li>
 *   <li>A jukebox in the crosshair says which disc it holds.</li>
 * </ul>
 */
public final class MarshintineAccessibility {
    private MarshintineAccessibility() {}

    /** Words for a block's state, or "" when its state carries no colour-only information (pure, for tests). */
    public static String stateWords(int id, int meta) {
        return switch (id) {
            case MarshintineNewBlocks.MARSHDUST_WIRE -> "MARSHDUST: " + (MarshintineBlockStates.power(meta) == 0 ? "UNPOWERED" : "POWER " + MarshintineBlockStates.power(meta));
            case MarshintineNewBlocks.MARSHDUST_TORCH -> "MARSHDUST TORCH: " + ((meta & MarshintineBlockStates.TORCH_OFF) != 0 ? "OFF" : "ON");
            case MarshintineNewBlocks.MARSHDUST_REPEATER -> "REPEATER: " + ((meta & 16) != 0 ? "ON" : "OFF") + ", DELAY " + (((meta >> 2) & 3) + 1);
            case MarshintineNewBlocks.MARSH_LAMP -> "MARSH LAMP: " + ((meta & MarshintineBlockStates.LAMP_LIT) != 0 ? "LIT" : "DARK");
            case MarshintineNewBlocks.RAIL -> ((meta >> 4) & 3) == 0 ? "" : (((meta >> 4) & 3) == 1 ? "POWERED RAIL: " : "DETECTOR RAIL: ") + ((meta & 64) != 0 ? "ACTIVE" : "INACTIVE");
            case MarshintineNewBlocks.SENSOR -> MarshintineBlockStates.sensorKind(meta) == 3 ? "WIND VANE: POWER " + (meta & 15) : "SENSOR: LEVEL " + (meta & 15);
            case MarshintineJukebox.JUKEBOX -> MarshintineJukebox.discIn(meta) == 0 ? "JUKEBOX: EMPTY" : "JUKEBOX: " + MarshintineMusic.discTitle(MarshintineJukebox.discIn(meta)).toUpperCase(Locale.ROOT);
            default -> "";
        };
    }

    public static void renderHud(MarshintineGameApp app, BetaMenuSystem menu, int w, int h) {
        if (GameOptions.colorblind == 0 || app.menu.screen != BetaMenuSystem.Screen.IN_GAME) return;
        glEnable(GL_TEXTURE_2D);
        int[] t = app.targetBlock;
        if (t != null && app.chunkWorld != null) {
            int id = app.chunkWorld.getBlockIfLoaded(t[0], t[1], t[2]) & 0xFF;
            String words = stateWords(id, app.chunkWorld.getMeta(t[0], t[1], t[2]));
            if (!words.isEmpty()) menu.drawCentered(w / 2, h / 2 + 16, words, 1.2f, 1f, 1f, 1f);
        }
        if (app.poisonTimer > 0f) menu.drawText(w / 2 - 91, h - 74, "POISONED " + (int) Math.ceil(app.poisonTimer) + "S", 1.1f, 1f, 1f, 0.6f);
    }
}
