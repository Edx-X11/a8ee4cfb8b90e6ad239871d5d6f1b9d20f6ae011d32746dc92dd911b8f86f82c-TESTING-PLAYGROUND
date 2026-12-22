package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.73: the Lopan Isles (Māddie's handbook): archipelagos, hot springs, the Fountain of Elders, Purified Water. */
public class V0173LopanTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        BiomeProvider.Biome[] all = BiomeProvider.Biome.values();
        check(BiomeProvider.Biome.LOPAN_ISLES.ordinal() == BiomeProvider.Biome.BURTINAIN_DELTA.ordinal() + 1 && all.length > BiomeProvider.Biome.LOPAN_ISLES.ordinal(), "the Lopan Isles are appended after the Delta");
        check(MarshintineWorld114.GEN_VERSION >= MarshintineLopan.GEN_VERSION, "generation version " + MarshintineWorld114.GEN_VERSION);

        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 144; MarshintineTerrainGen.active = s;
        int count = 0; boolean allOpenWarm = true;
        MarshintineLopan.Archipelago near = null;
        for (int gx = -8; gx <= 8; gx++) for (int gz = -8; gz <= 8; gz++) {
            var ar = MarshintineLopan.at(seed, gx, gz, s);
            if (ar == null) continue;
            count++;
            if (MarshintineTerrainGen.continentalness(seed, ar.cx(), ar.cz(), s) > s.coastThreshold - 0.12 || MarshintineTerrainGen.oceanTemperature(seed, ar.cx(), ar.cz()) < 0.15) allOpenWarm = false;
            if (near == null || Math.hypot(ar.cx(), ar.cz()) < Math.hypot(near.cx(), near.cz())) near = ar;
        }
        check(count >= 4 && count <= 60, "archipelagos are scattered through the seas (" + count + " in 17 x 17 cells of 640)");
        check(allOpenWarm, "only in open, unfrozen sea");
        check(near != null && near.isles().size() >= 3 && near.isles().size() <= 5 && !near.springs().isEmpty(), "each has three to five isles and hot springs");

        var main = near.isles().get(0);
        var ci = MarshintineTerrainGen.column(seed, main.x(), main.z(), s, null);
        check(ci.biome == BiomeProvider.Biome.LOPAN_ISLES && ci.surface > InfiniteChunkWorld.SEA_LEVEL + 8, "the main isle rises well out of the sea (" + ci.surface + ")");
        var edge = MarshintineTerrainGen.column(seed, main.x() + (int) main.r() + 14, main.z(), s, null);
        check(edge.surface < InfiniteChunkWorld.SEA_LEVEL && edge.surface > InfiniteChunkWorld.SEA_LEVEL - 14, "turquoise shallows round it (" + edge.surface + ")");
        var old = MarshintineWorldgenSettings.defaults(); old.genVersion = 143; MarshintineTerrainGen.active = old;
        var ciOld = MarshintineTerrainGen.column(seed, main.x(), main.z(), old, null);
        check(ciOld.biome != BiomeProvider.Biome.LOPAN_ISLES && ciOld.surface < InfiniteChunkWorld.SEA_LEVEL, "older realms keep their open sea");
        MarshintineTerrainGen.active = s;

        // ---- the Fountain of Elders ----
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, java.util.List.of(), InfiniteChunkWorld.SEA_LEVEL, 1.0, true, seed));
        MarshintineTerrainGen.active = w.settings();
        check(w.settings().genVersion >= 144, "a new realm is made at generation " + w.settings().genVersion);
        int fx = near.fx(), fz = near.fz();
        for (int dx = -32; dx <= 32; dx += 16) for (int dz = -32; dz <= 32; dz += 16) w.getBlock(fx + dx, 70, fz + dz);
        int base = (int) Math.floor(MarshintineLopan.height(seed, fx, fz, w.settings()));
        int elder = 0, pool = 0;
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) for (int y = base - 3; y <= base + 3; y++) {
            if ((w.getBlockIfLoaded(fx + dx, y, fz + dz) & 0xFF) == 25 && w.getMeta(fx + dx, y, fz + dz) == MarshintineLopan.S_ELDER) elder++;
            if (MarshintineLopan.fountainWater(w, fx + dx, y, fz + dz)) pool++;
        }
        check(elder > 100 && pool >= 20, "a platform and basin of elder stone round a pool (" + elder + " stones, " + pool + " cells of fountain water)");
        check((w.getBlockIfLoaded(fx, base + 4, fz) & 0xFF) == MarshintineGameApp.CRYSTAL_LAMP, "a lamp on the pillar");
        check((w.getBlockIfLoaded(fx + 3, base + 1, fz) & 0xFF) == 25 && w.getMeta(fx + 3, base + 1, fz) == MarshintineLopan.S_ELDER && !MarshintineLopan.fountainWater(w, fx + 3, base + 1, fz), "a basin wall of elder stone holds the pool in");

        // ---- a hot spring ----
        var sp = near.springs().get(0);
        for (int dx = -16; dx <= 16; dx += 16) for (int dz = -16; dz <= 16; dz += 16) w.getBlock(sp.x() + dx, 70, sp.z() + dz);
        int sb = (int) Math.floor(MarshintineLopan.height(seed, sp.x(), sp.z(), w.settings()));
        boolean vent = (w.getBlockIfLoaded(sp.x(), sb - 2, sp.z()) & 0xFF) == 25 && w.getMeta(sp.x(), sb - 2, sp.z()) == MarshintineLopan.S_VENT;
        boolean water = w.getBlockIfLoaded(sp.x(), sb, sp.z()) == MarshintineGameApp.WATER && w.getBlockIfLoaded(sp.x(), sb - 1, sp.z()) == MarshintineGameApp.WATER;
        int calcite = 0;
        for (int dx = -sp.r() - 2; dx <= sp.r() + 2; dx++) for (int dz = -sp.r() - 2; dz <= sp.r() + 2; dz++) if ((w.getBlockIfLoaded(sp.x() + dx, sb, sp.z() + dz) & 0xFF) == 25 && w.getMeta(sp.x() + dx, sb, sp.z() + dz) == MarshintineStates114.S_CALCITE) calcite++;
        check(vent && water && calcite >= 6, "a spring: a pool two deep over a vent, rimmed with calcite (" + calcite + ")");

        // ---- blocks and items ----
        check(MarshintineStates114.cubeTile(25, MarshintineLopan.S_ELDER, 2) != null && MarshintineStates114.cubeTile(25, MarshintineLopan.S_VENT, 0) != null, "elder stone and vents have their own faces");
        check(MarshintineStates114.dropFor(25, MarshintineLopan.S_ELDER) == 466 && MarshintineStates114.dropFor(25, MarshintineLopan.S_VENT) == MarshintineStates114.CALCITE, "elder stone drops itself, a vent drops calcite");
        var pw = MarshintineItemRegistry.get(465); var es = MarshintineItemRegistry.get(466);
        check(pw != null && "PURIFIED WATER".equals(pw.displayName) && es != null && es.placeMeta == MarshintineLopan.S_ELDER, "Purified Water and Elder Stone are registered");
        check(MarshintineAtlasExt2.icon16(465) != null && MarshintineAtlasExt2.icon16(466) != null, "with icons");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")), in = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        check(app.contains("MarshintineLopan.S_VENT) kind = 5") && app.contains("case 5 -> P.steam("), "springs steam");
        check(app.contains("void tickHotSprings(") && app.contains("playerHealth++") && app.contains("tickHotSprings(dt);"), "bathing in a spring heals");
        check(app.contains("boolean lopanRightClick()") && in.indexOf("app.lopanRightClick()") < in.indexOf("app.farmRightClick()") && in.indexOf("app.lopanRightClick()") > 0, "a vial fills at the fountain, and Purified Water is drunk");
        check(MarshintineBaa.EPITHETS.containsKey("LOPAN_ISLES"), "the isles have their title line");

        System.out.println(fails == 0 ? "ALL " + n + " V0173 LOPAN CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
