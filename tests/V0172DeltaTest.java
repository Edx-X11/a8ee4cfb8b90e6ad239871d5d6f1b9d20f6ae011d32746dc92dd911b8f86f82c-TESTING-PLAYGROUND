package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** v0.1.72: the BurTINAIN Delta (Māddie's handbook) and its Fog Wraiths. */
public class V0172DeltaTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        BiomeProvider.Biome[] all = BiomeProvider.Biome.values();
        check(BiomeProvider.Biome.BURTINAIN_DELTA.ordinal() == BiomeProvider.Biome.LOWLANDS.ordinal() + 1 && all[all.length - 1].ordinal() >= BiomeProvider.Biome.BURTINAIN_DELTA.ordinal(), "the Delta is appended after the Lowlands (saved ordinals keep their meaning)");
        check(MarshintineWorld114.GEN_VERSION >= MarshintineDelta.GEN_VERSION, "generation version " + MarshintineWorld114.GEN_VERSION);

        // ---- where it is ----
        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 143; MarshintineTerrainGen.active = s;
        int DX = 3584, DZ = -832;
        check(BiomeProvider.landBiome(seed, DX, DZ) == BiomeProvider.Biome.BURTINAIN_DELTA && MarshintineDelta.weight(seed, DX, DZ) > 0.95, "a broad Delta at (" + DX + ", " + DZ + ") for seed " + seed);
        int deltaCols = 0, samples = 0;
        for (int x = -6000; x <= 6000; x += 200) for (int z = -6000; z <= 6000; z += 200) { samples++; if (BiomeProvider.landBiome(seed, x, z) == BiomeProvider.Biome.BURTINAIN_DELTA) deltaCols++; }
        double share = deltaCols * 100.0 / samples;
        check(share > 0.5 && share < 12, String.format("it covers a fair share of the land without taking over (%.1f%% of samples)", share));
        var old = MarshintineWorldgenSettings.defaults(); old.genVersion = 142; MarshintineTerrainGen.active = old;
        check(BiomeProvider.landBiome(seed, DX, DZ) != BiomeProvider.Biome.BURTINAIN_DELTA, "older realms don't get it");
        MarshintineTerrainGen.active = s;

        // ---- what it looks like ----
        int water = 0, reeds = 0, lily = 0, vines = 0, logs = 0, grass = 0, mud = 0, cols = 0; long surfSum = 0; int high = 0;
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) {
            var c = new InfiniteChunkWorld.Chunk(Math.floorDiv(DX, 16) + cx, Math.floorDiv(DZ, 16) + cz);
            MarshintineTerrainGen.generate(c, seed, null, s, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int surf = -999;
                for (int y = 140; y > 40; y--) {
                    int b = c.get(x, y, z) & 0xFF;
                    if (b == 99) reeds++; else if (b == 230) lily++; else if (b == 231) vines++; else if (b == 4) logs++;
                    if (surf == -999 && b != 0 && b != 99 && b != 230 && b != 231 && b != 5 && b != 4 && b != 100 && b != 9 && b != 101 && b != 234 && b != 235) surf = y;
                }
                if (surf == -999) continue;
                cols++; surfSum += surf; if (surf > InfiniteChunkWorld.SEA_LEVEL + 4) high++;
                int top = c.get(x, surf, z) & 0xFF;
                if (top == 6) water++; else if (top == 1 || top == 94) grass++; else if (top == 232 || top == 168) mud++;
            }
        }
        double meanSurf = surfSum / (double) cols;
        System.out.printf("  %d columns: water %d, grass/moss %d, mud %d; reeds %d, lily pads %d, vines %d, logs %d; mean surface %.1f%n", cols, water, grass, mud, reeds, lily, vines, logs, meanSurf);
        check(meanSurf > InfiniteChunkWorld.SEA_LEVEL - 1 && meanSurf < InfiniteChunkWorld.SEA_LEVEL + 3 && high < cols / 20, "low land: banks a block or two above the water");
        check(water > cols / 10 && water < cols / 2, "a braid of channels and pools (" + water * 100 / cols + "% water)");
        check(grass > cols / 4 && mud > 0, "grass and moss banks with mud at the water's edge");
        check(reeds > 150 && lily > 30, "reed beds and lily pads");
        check(vines > 40 && logs > 15, "weeping willows hung with vines");

        // ---- fog ----
        check(MarshintineDelta.fog(BiomeProvider.Biome.BURTINAIN_DELTA, 66) >= 0.79f && MarshintineDelta.fog(BiomeProvider.Biome.LOWLANDS, 66) == 0f && MarshintineDelta.fog(BiomeProvider.Biome.BURTINAIN_DELTA, 140) == 0f, "fog lies on the Delta (and thins as you climb out of it)");
        MarshintineAtmosphere.biomeHaar = 0.8f;
        for (int i = 0; i < 400; i++) MarshintineAtmosphere.update(0.05f, seed, 1000, 66, false, false);
        check(MarshintineAtmosphere.haar > 0.7f, "the haar thickens to the Delta's fog, even on a clear day (" + MarshintineAtmosphere.haar + ")");
        MarshintineAtmosphere.biomeHaar = 0f;
        for (int i = 0; i < 400; i++) MarshintineAtmosphere.update(0.05f, seed, 1000, 66, false, false);
        check(MarshintineAtmosphere.haar < 0.2f, "and lifts again once you leave");

        // ---- the Fog Wraith ----
        int W = MarshintineDelta.FOG_WRAITH;
        check(MarshintineHostiles.isHostile(W) && MarshintineHostiles.damage(MarshintineHostiles.create(W, 0, 0, 0, new Random(1))) == 3 && MarshintineHostiles.deathCause(W).contains("FOG WRAITH"), "Fog Wraiths are hostile, strike for 3");
        check("fog_wraith".equals(MarshintineMobTuning.name(W)) && MarshintineMobTuning.maxHp(W) == 12, "kind 30, 12 health");
        check(MarshintineHostileModels.handles(W), "it has its own model");
        int[] t = new int[256]; int clear = 0;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int c = MarshintineDelta.texel(MarshintineDelta.T_SHROUD, x, y, 0.5); if ((c >>> 24) < 200) clear++; }
        check(clear > 200, "its shroud is see-through");
        int[] hot = new int[36]; hot[3] = 23;
        check(MarshintineDelta.carriesPlants(hot) && !MarshintineDelta.carriesPlants(new int[36]), "a sapling in the hotbar counts as carrying a living plant");
        check(MarshintineDelta.isPlant(100) && MarshintineDelta.isPlant(358) && MarshintineDelta.isPlant(5) && !MarshintineDelta.isPlant(3), "ferns, flowers and leaves count; stone doesn't");
        check(MarshintineDelta.spawnHere(BiomeProvider.Biome.BURTINAIN_DELTA, 0.8f, new Random(2)) || MarshintineDelta.spawnHere(BiomeProvider.Biome.BURTINAIN_DELTA, 0.8f, new Random(3)), "they come in the Delta's fog");
        check(!MarshintineDelta.spawnHere(BiomeProvider.Biome.BURTINAIN_DELTA, 0.1f, new Random(2)) && !MarshintineDelta.spawnHere(BiomeProvider.Biome.LOWLANDS, 0.9f, new Random(2)), "not in clear air, not elsewhere");
        check(MarshintineDelta.fades(0.05f, 0.9f) && !MarshintineDelta.fades(0.7f, 0.9f) && !MarshintineDelta.fades(0.05f, 0.2f), "they fade when the fog lifts in daylight");

        // behaviour on a test plot
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 300;
        for (int x = -40; x <= 40; x += 16) for (int z = -40; z <= 40; z += 16) w.getBlock(x, 70, z);
        for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) { w.setBlock(x, Y, z, 1); for (int y = Y + 1; y < Y + 8; y++) w.setBlock(x, y, z, 0); if ((x * 7 + z * 3) % 11 == 0) { w.setBlock(x, Y + 1, z, 99); w.setBlock(x, Y + 2, z, 99); } }
        MarshintineHostiles.playerCreative = false;
        Random r = new Random(5);
        var m = MarshintineHostiles.create(W, 10.5, Y + 2, 0.5, r);
        MarshintineDelta.playerPlants = false;
        double closest = 99, maxUp = 0;
        for (int i = 0; i < 1200; i++) { MarshintinePassiveMobs.tick(m, w, r, 0.5, Y + 1, 0.5, 0, 0.05f); closest = Math.min(closest, Math.hypot(m.x - 0.5, m.z - 0.5)); maxUp = Math.max(maxUp, m.y - Y - 1); }
        check(closest < 1.6, "empty-handed, it glides right up to you (" + String.format("%.1f", closest) + ")");
        var m2 = MarshintineHostiles.create(W, 10.5, Y + 2, 0.5, r);
        MarshintineDelta.playerPlants = true;
        double nearest = 99;
        for (int i = 0; i < 1200; i++) { MarshintinePassiveMobs.tick(m2, w, r, 0.5, Y + 1, 0.5, 0, 0.05f); if (i > 200) nearest = Math.min(nearest, Math.hypot(m2.x - 0.5, m2.z - 0.5)); maxUp = Math.max(maxUp, m2.y - Y - 1); }
        check(nearest > 6, "carrying a plant, it keeps its distance (never nearer than " + String.format("%.1f", nearest) + ")");
        check(maxUp < 5, "it drifts low over the ground, never off into the sky (highest " + String.format("%.1f", maxUp) + ")");
        MarshintineDelta.playerPlants = false;

        // ---- data ----
        String mobs = Files.readString(Path.of("scripts/marshintine_mobs.rbis")), loot = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis"));
        check(mobs.contains("marshintine:fog_wraith") && loot.contains("marshintine:mobs/fog_wraith"), "scripts and loot table know the Fog Wraith");
        check(MarshintineBaa.EPITHETS.containsKey("BURTINAIN_DELTA"), "the Delta has its title line");

        System.out.println(fails == 0 ? "ALL " + n + " V0172 DELTA CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
