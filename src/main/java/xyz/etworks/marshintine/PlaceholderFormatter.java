package xyz.etworks.marshintine;

public final class PlaceholderFormatter {
    public static String parse(String text, String playerName, double px, double py, double pz, int health, long seed, float worldTime, int fps, int chunks) {
        if (text == null || !text.contains("%")) return text;
        String biome = BiomeProvider.getBiomeAt(seed, (int) Math.floor(px), (int) Math.floor(pz)).displayName;
        String timeStr = (worldTime < 0.25f || worldTime > 0.75f) ? "DAYLIGHT" : "NIGHTFALL";
        return text
            .replace("%player:name%", playerName)
            .replace("%player:pos%", String.format("%.1f, %.1f, %.1f", px, py, pz))
            .replace("%player:health%", health + "/" + ToolAttributeSystem.maxPlayerHealth)
            .replace("%world:biome%", biome)
            .replace("%world:time%", timeStr)
            .replace("%server:fps%", String.valueOf(fps))
            .replace("%server:chunks%", String.valueOf(chunks))
            .replace("%stats:mined%", String.valueOf(BetterStatsTracker.blocksMined));
    }
}