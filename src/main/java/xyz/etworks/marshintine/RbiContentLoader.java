package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Stream;

public final class RbiContentLoader {
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("HH:mm:ss");

    public record LoadedProject(
        int blocksCount, int itemsCount, int biomesCount, int recipesCount,
        int achievementsCount, int featuresCount, int scriptsCount,
        List<String> activeStructures, int seaLevel, double overhangStrength,
        boolean cavernCarverEnabled, long resolvedSeed
    ) {}

    public static void log(String tag, String msg) {
        System.out.println("[" + LocalTime.now().format(TS) + "] [" + tag + "] " + msg);
        System.out.flush();
    }

    public static LoadedProject loadProject(Path rootDir, String seedInput) {
        int blocks = 0, items = 0, biomes = 0, recipes = 0, achievements = 0, features = 0, scripts = 0;
        int seaLevel = 63;
        double overhang = 1.45;
        boolean caverns = true;
        List<String> activeStructures = new ArrayList<>();

        Path dataDir = rootDir.resolve("data");
        if (Files.isDirectory(dataDir)) {
            try (Stream<Path> walk = Files.walk(dataDir)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".rbis")).sorted().toList()) {
                    String src = Files.readString(p, StandardCharsets.UTF_8);
                    blocks += count(src, "\\bdata_block\\b");
                    items += count(src, "\\bdata_item\\b");
                    biomes += count(src, "\\bdata_biome\\b");
                    recipes += count(src, "\\bdata_recipe\\b");
                    achievements += count(src, "\\bdata_achievement\\b");
                    features += count(src, "\\bdata_feature\\b");
                    Matcher mSea = Pattern.compile("sea_level\\s*:\\s*(\\d+)").matcher(src);
                    if (mSea.find()) seaLevel = Integer.parseInt(mSea.group(1));
                    Matcher mOver = Pattern.compile("overhang_(?:strength|factor)\\s*:\\s*([0-9.]+)").matcher(src);
                    if (mOver.find()) overhang = Double.parseDouble(mOver.group(1));
                    if (src.contains("cavern_carver")) caverns = !src.contains("enabled: false");
                }
            } catch (Exception e) { log("WARN", "Error scanning data/: " + e.getMessage()); }
        }

        Path scriptsDir = rootDir.resolve("scripts");
        if (Files.isDirectory(scriptsDir)) {
            try (Stream<Path> walk = Files.walk(scriptsDir)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".rbis")).toList()) {
                    String src = Files.readString(p, StandardCharsets.UTF_8);
                    scripts += Math.max(1, count(src, "\\bbehavior\\b"));
                }
            } catch (Exception e) { log("WARN", "Error scanning scripts/: " + e.getMessage()); }
        }

        Path structDir = rootDir.resolve("structures");
        if (Files.isDirectory(structDir)) {
            try (Stream<Path> walk = Files.walk(structDir)) {
                for (Path p : walk.filter(f -> f.toString().endsWith(".rbinbt")).toList()) {
                    String rel = structDir.relativize(p).toString().replace('\\', '/');
                    if (rel.startsWith("workingon_struct/") || rel.contains("/workingon_")) continue;
                    String src = Files.readString(p, StandardCharsets.UTF_8);
                    Matcher mId = Pattern.compile("rbinbt\\s+\"([^\"]+)\"").matcher(src);
                    activeStructures.add(mId.find() ? mId.group(1) : rel);
                }
            } catch (Exception e) { log("WARN", "Error scanning structures/: " + e.getMessage()); }
        }

        // v0.1.4: the RBIScript host knows the real counts (the regex scan above only sees the old declaration syntax)
        try {
            if (MarshintineScripting.available()) {
                MarshintineRbisHost.Result r = MarshintineRbisHost.lastResult();
                if (r != null && r.files > 0) {
                    blocks = r.blocks; items = r.items; biomes = r.biomes; scripts = r.scripts;
                    recipes = MarshintineRbisHost.entries("recipe").size();
                    achievements = MarshintineRbisHost.entries("achievement").size();
                    features = MarshintineRbisHost.entries("feature").size();
                }
            }
        } catch (LinkageError ignored) { }
        if (!RbiNbtStructureEngine.BLUEPRINTS.isEmpty()) {
            activeStructures.clear();
            for (RbiNbtStructureEngine.RbiNbtBlueprint bp : RbiNbtStructureEngine.BLUEPRINTS) activeStructures.add(bp.id);
        }

        long seed = resolveSeed(seedInput);
        log("DATA", String.format("Loaded %d blocks, %d items, %d biomes, %d recipes, %d achievements, %d features, %d behaviors",
            blocks, items, biomes, recipes, achievements, features, scripts));
        log("STRUCT", "Active .rbinbt landmarks (" + activeStructures.size() + ", skipped workingon_struct): " + activeStructures);
        log("WORLDGEN", "Seed=" + seed + " · sea_level=" + seaLevel + " · overhang=" + overhang + " · caverns=" + caverns);
        return new LoadedProject(blocks, items, biomes, recipes, achievements, features, scripts, activeStructures, seaLevel, overhang, caverns, seed);
    }

    public static long resolveSeed(String raw) {
        if (raw == null || raw.isBlank()) return mix64(new SecureRandom().nextLong());
        String t = raw.trim();
        try { return Long.parseLong(t); }
        catch (NumberFormatException ignored) {
            long h = 0xcbf29ce484222325L;
            for (byte b : t.getBytes(StandardCharsets.UTF_8)) { h ^= (b & 0xFFL); h *= 0x100000001b3L; }
            return mix64(h);
        }
    }

    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    private static int count(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int c = 0; while (m.find()) c++; return c;
    }
}