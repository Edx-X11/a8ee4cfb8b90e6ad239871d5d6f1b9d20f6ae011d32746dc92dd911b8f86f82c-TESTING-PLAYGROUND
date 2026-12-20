package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Audit of the RBIScript content (data/*.rbis, data/RBI_loot_tables/*.rbis, scripts/*.rbis), v0.1.4.
 *
 * <p>Syntax is checked by RBIScript itself ({@code rbis check}, through {@link MarshintineRbisHost}). On top of that
 * every quoted {@code "marshintine:name"} reference is resolved: it must be a registry key (or a known alias), a
 * biome, a loot table, a structure, a quest or another id the content itself registers. Unresolved references are
 * listed with file:line. Run it from the project folder: {@code java ... xyz.etworks.marshintine.RbisValidator .}</p>
 */
public final class RbisValidator {
    private RbisValidator() {}

    public static final class Report {
        public final List<String> errors = new ArrayList<>();     // rbis check / runtime problems
        public final List<String> dangling = new ArrayList<>();   // ids referenced but never declared / registered
        public final List<String> warnings = new ArrayList<>();   // content problems (unknown ids in registries ...)
        public final Map<String, Integer> boundIds = new TreeMap<>();
        public int files = 0, references = 0;
        public boolean clean() { return errors.isEmpty() && dangling.isEmpty(); }
    }

    private static final Pattern REF = Pattern.compile("\"marshintine:([a-z][a-z0-9_/]*)\"");

    public static Report validate(Path rootDir) {
        Report rep = new Report();
        MarshintineRbisHost.Result r = MarshintineScripting.available() ? MarshintineRbisHost.lastResult() : null;
        if (r == null || r.files == 0) r = MarshintineScripting.loadAll(rootDir);
        if (r == null) { rep.errors.add("RBIScript engine (libs/rbis.jar) is not on the classpath"); return rep; }
        for (MarshintineRbisHost.Diagnostic d : r.diagnostics) rep.errors.add(d.toString());
        rep.warnings.addAll(r.problems);

        Set<String> known = new HashSet<>();
        known.addAll(MarshintineRbisHost.allIds());
        for (Map<String, Object> t : MarshintineRbisHost.lootTables()) known.add(String.valueOf(t.get("id")));
        for (BiomeProvider.Biome b : BiomeProvider.Biome.values()) known.add(MarshintineBiomeConfig.id(b));
        for (RbiNbtStructureEngine.RbiNbtBlueprint bp : RbiNbtStructureEngine.BLUEPRINTS) known.add(bp.id);
        for (String core : RbiNbtStructureEngine.CORE) known.add("marshintine:" + core);
        known.addAll(MarshintineLootEngine.TABLES.keySet());
        for (MarshintineSoundtrack.Plan t : MarshintineSoundtrack.TRACKS) known.add("marshintine:" + t.id());   // v0.1.16 game.music.play ids
        for (MarshintineSoundtrack.Plan t : MarshintineSoundtrack.HOLLOW) known.add("marshintine:" + t.id());   // v0.1.23

        for (Path p : MarshintineRbisHost.files(rootDir)) {
            rep.files++;
            String rel = rootDir.relativize(p).toString().replace('\\', '/');
            List<String> lines;
            try { lines = Files.readAllLines(p, StandardCharsets.UTF_8); } catch (Exception e) { rep.errors.add(rel + ": unreadable"); continue; }
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                int cut = line.indexOf("//");
                if (cut >= 0 && !inString(line, cut)) line = line.substring(0, cut);
                Matcher m = REF.matcher(line);
                while (m.find()) {
                    rep.references++;
                    String key = m.group(1), full = "marshintine:" + key;
                    if (known.contains(full)) continue;
                    int id = MarshintineRbisHost.idOf(key);
                    if (id >= 0) { rep.boundIds.put(full, id); continue; }
                    rep.dangling.add(rel + ":" + (i + 1) + ": " + full + " is not a registry key, biome, loot table, structure or registered id");
                }
            }
        }
        return rep;
    }

    private static boolean inString(String line, int idx) {
        int q = 0;
        for (int i = 0; i < idx; i++) if (line.charAt(i) == '"' && (i == 0 || line.charAt(i - 1) != '\\')) q++;
        return (q & 1) == 1;
    }

    /** Legacy helper: registry id for an RBIScript id ("marshintine:key"), or null. */
    public static Integer resolveRegistryId(String rbisId, String body) {
        int id = MarshintineRbisHost.idOf(rbisId);
        return id < 0 ? null : id;
    }

    public static Report validateAndLog(Path rootDir) {
        Report rep;
        try { rep = validate(rootDir); }
        catch (LinkageError e) { rep = new Report(); rep.errors.add("RBIScript engine missing: " + e); }
        RbiContentLoader.log("RBIS", "Validated " + rep.files + " RBIScript files: " + rep.references + " references, "
                + rep.errors.size() + " errors, " + rep.dangling.size() + " unresolved, " + rep.warnings.size() + " warnings");
        for (String e : rep.errors) RbiContentLoader.log("RBIS", "ERROR " + e);
        for (String d : rep.dangling) RbiContentLoader.log("RBIS", "UNRESOLVED " + d);
        return rep;
    }

    public static void main(String[] args) {
        Path root = Paths.get(args.length > 0 ? args[0] : ".").toAbsolutePath().normalize();
        RbiNbtStructureEngine.loadAllStructures();
        Report rep = validateAndLog(root);
        for (String w : rep.warnings) System.out.println("WARN " + w);
        System.out.println(rep.clean() ? "RBIScript content OK" : "RBIScript content has problems");
        System.exit(rep.clean() ? 0 : 1);
    }
}
