package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class MarshintineVillagerPersistence {

    public static void save() {
        try {
            Path dir = Paths.get("saves");
            Files.createDirectories(dir);
            String data = MarshintineVillagerReputation.renownScore + "\n"
                        + MarshintineVillagerReputation.tradesCompleted + "\n"
                        + MarshintineVillagerQuestBoard.activeIndex + "\n";
            Files.writeString(dir.resolve("village_renown.dat"), data, StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    public static void load() {
        try {
            Path file = Paths.get("saves", "village_renown.dat");
            if (!Files.exists(file)) return;
            String[] lines = Files.readString(file, StandardCharsets.UTF_8).split("\\R");
            if (lines.length >= 1) MarshintineVillagerReputation.renownScore = Integer.parseInt(lines[0].trim());
            if (lines.length >= 2) MarshintineVillagerReputation.tradesCompleted = Integer.parseInt(lines[1].trim());
            if (lines.length >= 3) MarshintineVillagerQuestBoard.activeIndex = Integer.parseInt(lines[2].trim());
        } catch (Exception ignored) {}
    }
}