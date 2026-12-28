package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class MarshintineRealmStorage {

    /** Where worlds live; {@link MarshintineDataRoot#apply} points it at the OS data folder (v0.1.10). */
    public static Path REALMS_DIR = Paths.get("realms");

    public static void ensureRealmsFolder() {
        try {
            Files.createDirectories(REALMS_DIR);
            // Migrate any legacy root-level realm_* files into realms/
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(Paths.get("."), "realm_*")) {
                for (Path old : stream) {
                    Path target = REALMS_DIR.resolve(old.getFileName());
                    if (!Files.exists(target)) {
                        Files.move(old, target);
                    }
                }
            } catch (Exception ignored) {}
        } catch (Exception e) {
            System.err.println("[REALMS] Failed to create realms directory: " + e.getMessage());
        }
    }

    public static Path getRealmFolder(String realmName, long seed) {
        ensureRealmsFolder();
        String clean = (realmName == null || realmName.isBlank()) ? "highland_realm" : realmName.trim().toLowerCase();
        clean = clean.replaceAll("[^a-z0-9_\\-]+", "_").replaceAll("^_+|_+$", "");
        if (clean.isEmpty()) clean = "highland_realm";
        Path dir = REALMS_DIR.resolve(clean + "_" + Long.toUnsignedString(seed, 16));
        try {
            Files.createDirectories(dir);
        } catch (Exception ignored) {}
        return dir;
    }

    public static void saveRealmState(String realmName, long seed, double px, double py, double pz, float yaw, float pitch, int health, int hunger, int dayCounter) {
        final String rn = realmName;
        final long savedAt = System.currentTimeMillis();
        MarshintineSaveManager.submit(() -> saveRealmStateNow(rn, seed, px, py, pz, yaw, pitch, health, hunger, dayCounter, savedAt));
    }

    private static void saveRealmStateNow(String realmName, long seed, double px, double py, double pz, float yaw, float pitch, int health, int hunger, int dayCounter, long savedAt) {
        try {
            Path dir = getRealmFolder(realmName, seed);
            Path meta = MarshintinePlayerData.inData(dir, "realm.dat");   /* v0.1.174 data/realm.dat */
            Files.createDirectories(meta.getParent());
            List<String> lines = Arrays.asList(
                "name=" + (realmName == null ? "Highland Realm" : realmName),
                "seed=" + seed,
                "px=" + px,
                "py=" + py,
                "pz=" + pz,
                "yaw=" + yaw,
                "pitch=" + pitch,
                "health=" + health,
                "hunger=" + hunger,
                "day=" + dayCounter,
                "savedAt=" + savedAt
            );
            Files.write(meta, lines, StandardCharsets.UTF_8);
            System.out.println("[REALMS] Saved realm -> " + dir.toAbsolutePath());
        } catch (Exception e) {
            System.err.println("[REALMS] Save failed: " + e.getMessage());
        }
    }

    public static Map<String, String> loadRealmState(String realmName, long seed) {
        Map<String, String> out = new HashMap<>();
        try {
            Path meta = MarshintinePlayerData.inData(getRealmFolder(realmName, seed), "realm.dat");   /* v0.1.174 */
            if (!Files.exists(meta)) return out;
            for (String raw : Files.readAllLines(meta, StandardCharsets.UTF_8)) {
                int eq = raw.indexOf('=');
                if (eq > 0) {
                    out.put(raw.substring(0, eq).trim(), raw.substring(eq + 1).trim());
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static void deleteRealmFolder(String realmName, long seed) {
        try {
            Path dir = getRealmFolder(realmName, seed);
            if (Files.exists(dir)) {
                Files.walk(dir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
            }
        } catch (Exception ignored) {}
    }
}