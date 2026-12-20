package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

public final class RbiScriptDatapackEngine {
    public static final String[] WORLD_TYPES = {
        "MARSHINTINE HIGHLANDS",
        "AETHERIC LOCH ARCHIPELAGO",
        "CAIRNGORM PERMAFROST",
        "EMERALD GLEN RAINFOREST",
        "ROSE GEODE ABYSS"
    };

    public static int selectedWorldType = 0;
    public static boolean bonusStarterChest = true;
    public static boolean doDaylightCycle = true;
    public static boolean keepInventory = false;
    public static boolean mobSpawning = true;
    public static float foliageDensityMultiplier = 1.0f;
    public static boolean cherryGrovesEnabled = true;
    public static boolean npcVillagesEnabled = true;
    public static boolean fallDamage = true;
    public static String customSeedInput = "";
    public static int loadedScriptsCount = 0;

    public static final List<int[]> SCRIPT_STARTER_ITEMS = new ArrayList<>();

    public static void reloadDatapacks() {
        SCRIPT_STARTER_ITEMS.clear();
        loadedScriptsCount = 0;
        try {
            Path dir = Paths.get("datapacks");
            Files.createDirectories(dir);
            Path sample = dir.resolve("highland_welcome.rbiscript");
            if (!Files.exists(sample)) {
                Files.writeString(sample,
                    "# Marshintine .rbiscript Datapack\n" +
                    "# Commands: give <id> <count> | gamerule <rule> <true/false>\n" +
                    "give 13 6\n" +
                    "give 24 3\n"
                );
            }
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.rbiscript")) {
                for (Path p : stream) {
                    loadedScriptsCount++;
                    for (String raw : Files.readAllLines(p)) {
                        String line = raw.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        String[] parts = line.split("\\s+");
                        if (parts[0].equalsIgnoreCase("give") && parts.length >= 3) {
                            SCRIPT_STARTER_ITEMS.add(new int[]{Integer.parseInt(parts[1]), Integer.parseInt(parts[2])});
                        } else if (parts[0].equalsIgnoreCase("gamerule") && parts.length >= 3) {
                            boolean val = Boolean.parseBoolean(parts[2]);
                            switch (parts[1].toLowerCase()) {
                                case "dodaylightcycle" -> doDaylightCycle = val;
                                case "keepinventory" -> keepInventory = val;
                                case "mobspawning" -> mobSpawning = val;
                                case "falldamage" -> fallDamage = val;
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    public static long resolveSeed() {
        if (customSeedInput == null || customSeedInput.isBlank()) return System.currentTimeMillis();
        try { return Long.parseLong(customSeedInput.trim()); }
        catch (NumberFormatException e) { return customSeedInput.trim().hashCode(); }
    }

    public static void spawnBonusChest(InfiniteChunkWorld world, int px, int py, int pz) {
        if (!bonusStarterChest || world == null) return;
        int cx = px + 2, cz = pz;
        int cy = world.findSurfaceY(cx, cz) + 1;
        if (cy > 2 && cy < 126) {
            world.setBlock(cx, cy, cz, (byte) 27); // Timber Chest
            if (cy + 1 < 127) world.setBlock(cx, cy + 1, cz, (byte) 13); // Rose Torch on top
        }
    }
}