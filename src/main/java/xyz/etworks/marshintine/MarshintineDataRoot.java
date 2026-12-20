package xyz.etworks.marshintine;

import java.nio.file.*;

/**
 * Points the game's writable files at the per-OS data folder (Alpha v0.1.10): realms, the realm list, options,
 * screenshots, guest profiles and (without a Desktop folder) logs. Game data, scripts, structures and mods stay next
 * to the program. See {@link MarshintinePlatformPaths} for which folder is chosen and for {@code --portable} /
 * {@code --migrate-data}.
 */
public final class MarshintineDataRoot {
    private MarshintineDataRoot() {}
    private static boolean applied;

    public static synchronized Path apply(String[] args) {
        Path root = MarshintinePlatformPaths.init(args);
        if (applied) return root;
        applied = true;
        if (!root.toAbsolutePath().normalize().equals(MarshintinePlatformPaths.programDir())) {
            MarshintineRealmStorage.REALMS_DIR = MarshintinePlatformPaths.realms(root);
            GameOptions.file = root.resolve("options.properties");
        }
        return root;
    }
}
