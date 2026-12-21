package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.23, "The Hollow Awakens" part 1: the Hollow's biomes, mould and mushrooms, haze, creatures, ambience and music. */
public class V0123HollowAwakensTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        { MarshintineWorldgenSettings legacy = MarshintineWorldgenSettings.defaults(); legacy.genVersion = 126; MarshintineTerrainGen.active = legacy; }   // v0.1.46: these checks are of the ring gate, which realms made before v0.1.46 keep
        items(); biomes(); terrain(); creatures(); ambience(); music(); wiring();
        System.out.println(fails == 0 ? "ALL V0123 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void items() throws Exception {
        String[] keys = {"hollow_mould", "fungal_stem", "grey_cap", "gloomcap", "hollow_shroom", "spore_tuft", "mould_spores"};
        boolean ok = MarshintineItemRegistry.LAST_EXTRA >= 403, icons = true;
        for (int i = 0; i < keys.length; i++) {
            var d = MarshintineItemRegistry.get(397 + i);
            ok &= d != null && d.key.equals(keys[i]);
            int[] ic = MarshintineHollowBiomes.icon16(397 + i); int lit = 0; if (ic != null) for (int p : ic) if ((p >>> 24) != 0) lit++;
            icons &= lit > 30;
        }
        check(ok && icons, "items 397..403 registered, each with a painted icon");
        boolean tiles = true;
        for (int t = MarshintineHollowBiomes.FIRST_TILE; t <= MarshintineHollowBiomes.LAST_TILE; t++) for (int p : MarshintineHollowBiomes.terrain16(t)) tiles &= p != 0xFFFF00FF;
        check(tiles && MarshintineHollowBiomes.FIRST_TILE > MarshintineOldKeeps.LAST_TILE, "new faces painted after v0.1.22's tiles");
        int SH = MarshintineStates114.STONE_HOST, FH = MarshintineStates114.FLOWER_HOST;
        check(MarshintineStates114.cubeTile(SH, MarshintineHollowBiomes.S_MOULD, 0) != null && MarshintineStates114.cubeTile(SH, MarshintineHollowBiomes.S_GLOOMCAP, 3) != null
                && MarshintineStates114.spriteTile(FH, MarshintineHollowBiomes.F_SHROOM) != null && MarshintineStates114.spriteTile(FH, MarshintineHollowBiomes.F_SPORE_TUFT) != null, "mould, stems, caps and the two sprites have faces");
        check(MarshintineStates114.dropFor(SH, MarshintineHollowBiomes.S_GLOOMCAP) == 400 && MarshintineStates114.dropFor(FH, MarshintineHollowBiomes.F_SHROOM) == 401 && MarshintineStates114.dropFor(SH, MarshintineHollowBiomes.S_MOULD) == 397, "and drop their items");
        check(Arrays.equals(MarshintineHollowBiomes.recipe(new int[]{403, 3, 0, 0}, 2, 2), new int[]{397, 2}) && Arrays.equals(MarshintineHollowBiomes.recipe(new int[]{0, 55, 0, 0, 400, 0, 0, 55, 0}, 3, 3), new int[]{82, 1})
                && Arrays.equals(MarshintineHollowBiomes.recipe(new int[]{398, 0, 0, 0}, 2, 2), new int[]{10, 3}), "recipes: mould from spores, a gloomcap lantern, planks from a stem");
        String rec = Files.readString(ROOT.resolve("data/marshintine_recipes.rbis")), it = Files.readString(ROOT.resolve("data/marshintine_items.rbis"));
        check(rec.contains("marshintine:fungal_planks") && it.contains("id: 403, key: \"mould_spores\""), "the RBIScript data lists them");
    }

    static void biomes() {
        long seed = 4242L;
        int[] count = new int[MarshintineHollowBiomes.NAMES.length]; int isles = 0;   // v0.1.29: nine biomes, the first five checked here
        for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++) for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(seed, gx, gz)) if (is != null) { count[is.biome()]++; isles++; }
        boolean all = true; for (int bi = 0; bi < 5; bi++) all &= count[bi] > 0;
        check(all && isles > 60, "five biomes across " + isles + " isles: " + Arrays.toString(count));
        check(MarshintineHollowBiomes.biomeAt(seed, 3, 3) == MarshintineHollowBiomes.MOULDFEN, "the home island sits in the Mouldfen");
        Set<String> hazes = new HashSet<>(); for (float[] h : MarshintineHollowBiomes.HAZE) hazes.add(Arrays.toString(h));
        check(hazes.size() == MarshintineHollowBiomes.HAZE.length, "each biome has its own haze");
        boolean far = false; for (int x = MarshintineHollowBiomes.ISLE_REACH + 60; x < 1500; x += 3) if (MarshintineHollowBiomes.column(seed, x, -11) != null) far = true;
        check(!far, "past the last isles there is only dark");
    }

    static void terrain() {
        long seed = 4242L;
        // find a Sporewood isle and a Basalt Spires isle
        MarshintineHollowBiomes.Isle spore = null, basalt = null, barren = null;
        for (int gx = -7; gx <= 7; gx++) for (int gz = -7; gz <= 7; gz++) for (MarshintineHollowBiomes.Isle is : MarshintineHollowBiomes.islesOf(seed, gx, gz)) if (is != null && is.r() >= 14) {
            if (is.biome() == MarshintineHollowBiomes.SPOREWOOD && spore == null) spore = is;
            if (is.biome() == MarshintineHollowBiomes.BASALT_SPIRES && basalt == null) basalt = is;
            if (is.biome() == MarshintineHollowBiomes.BONE_BARRENS && barren == null) barren = is;
        }
        check(spore != null && basalt != null && barren != null, "big isles of the Sporewood, Spires and Barrens exist");
        int stems = 0, caps = 0, mould = 0, sprites = 0;
        for (int cx = Math.floorDiv(spore.x() - spore.r(), 16); cx <= Math.floorDiv(spore.x() + spore.r(), 16); cx++)
            for (int cz = Math.floorDiv(spore.z() - spore.r(), 16); cz <= Math.floorDiv(spore.z() + spore.r(), 16); cz++) {
                InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
                MarshintineHollowBiomes.generate(c, seed);
                for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) for (int y = spore.y() - 10; y < spore.y() + 30; y++) {
                    int id = c.get(lx, y, lz) & 0xFF, m = c.meta(lx, y, lz);
                    if (id == MarshintineStates114.STONE_HOST && m == MarshintineHollowBiomes.S_STEM) stems++;
                    if (id == MarshintineStates114.STONE_HOST && (m == MarshintineHollowBiomes.S_GREY_CAP || m == MarshintineHollowBiomes.S_GLOOMCAP)) caps++;
                    if (id == MarshintineStates114.STONE_HOST && m == MarshintineHollowBiomes.S_MOULD) mould++;
                    if (id == MarshintineStates114.FLOWER_HOST && m >= 4) sprites++;
                }
            }
        check(stems > 20 && caps > 60 && mould > 200 && sprites > 10, "a Sporewood isle grows giant mushrooms on mould (stems " + stems + ", caps " + caps + ", mould " + mould + ", small growth " + sprites + ")");
        int[] b = MarshintineHollowBiomes.column(seed, barren.x(), barren.z()), s = MarshintineHollowBiomes.column(seed, basalt.x(), basalt.z());
        check(b != null && b[2] == 1 && s != null && s[2] == 2, "the Barrens are pale ash; the Spires are basalt");
        int spire = 0; for (int dx = -basalt.r(); dx <= basalt.r(); dx++) for (int dz = -basalt.r(); dz <= basalt.r(); dz++) { int[] c = MarshintineHollowBiomes.column(seed, basalt.x() + dx, basalt.z() + dz); if (c != null) spire = Math.max(spire, c[1] - basalt.y()); }
        check(spire >= 8, "basalt spires rise well above their isle (" + spire + " blocks)");
        // the home island still has its gate and landing
        InfiniteChunkWorld.Chunk home = new InfiniteChunkWorld.Chunk(0, 0); MarshintineHollowBiomes.generate(home, seed);
        double[] arr = MarshintineOldKeeps.HOLLOW_ARRIVAL;
        check((home.get((int) arr[0], (int) arr[1] - 1, (int) arr[2]) & 0xFF) == MarshintineStates114.STONE_HOST && home.get((int) arr[0], (int) arr[1], (int) arr[2]) == 0
                && home.meta(1, MarshintineOldKeeps.HOLLOW_GATE[1], 2) == MarshintineOldKeeps.S_GATE_FRAME_EYE, "the home island keeps its open gate and a clear landing");
    }

    static void creatures() {
        int C = MarshintineHollowBiomes.CRAWLER, D = MarshintineHollowBiomes.DRIFTER;
        check(MarshintineMobTuning.name(C).equals("mould_crawler") && MarshintineMobTuning.name(D).equals("spore_drifter") && MarshintineHostiles.isHostile(C) && MarshintineHostiles.isHostile(D),
                "Mould Crawlers (26) and Spore Drifters (27) are hostile");
        check(MarshintineHostiles.damage(MarshintineHostiles.create(C, 0, 0, 0, new Random(1))) == 3 && MarshintineHostiles.deathCause(D).contains("SPORE DRIFTER"), "they hurt and are named in death messages");
    }

    static void ambience() {
        byte[] cr = SoundEngine.crackleBuffer(22050f, 1.4, 0.5, 1.0, 7L), dr = SoundEngine.droneBuffer(22050f, 4.0, 1.0, 7L);
        int loud = 0, peak = 0; for (byte b : cr) { if (Math.abs(b) > 20) loud++; peak = Math.max(peak, Math.abs(b)); }
        check(peak > 30 && loud > 20 && loud < cr.length / 8, "the radiative crackle is sharp, sparse clicks (" + loud + " loud samples of " + cr.length + ")");
        int dpeak = 0; double energy = 0; for (byte b : dr) { dpeak = Math.max(dpeak, Math.abs(b)); energy += b * b; }
        check(dpeak > 10 && energy / dr.length > 4, "the Hollow's hum is a sustained drone");
        check(!Arrays.equals(SoundEngine.crackleBuffer(22050f, 1.4, 0.5, 1.0, 7L), SoundEngine.crackleBuffer(22050f, 1.4, 0.5, 1.0, 8L)), "no two crackles are the same");
    }

    static void music() {
        check(MarshintineSoundtrack.HOLLOW.length >= 6 && MarshintineSoundtrack.TRACKS.length == 8, "the Hollow has its own pieces, six or more (the Highlands keep their eight)");
        Set<String> ids = new HashSet<>(); for (var p : MarshintineSoundtrack.HOLLOW) ids.add(p.id());
        check(ids.size() == MarshintineSoundtrack.HOLLOW.length && MarshintineSoundtrack.track("the_warden_waits") != null, "distinct pieces, playable by id");
        float[][] pcm = MarshintineSoundtrack.render(MarshintineSoundtrack.HOLLOW[0]);
        double e = 0; for (float v : pcm[0]) e += v * v;
        check(pcm[0].length > MarshintineSoundtrack.RATE * 20 && e > 1, "Mould & Mist renders to real music");
        Random r = new Random(3);
        boolean hollowOnly = true, sporeFits = false;
        for (int i = 0; i < 40; i++) {
            var p = MarshintineMusicDirector.choose(Set.of("hollow", "sporewood"), "", r);
            hollowOnly &= Arrays.asList(p.tags()).contains("hollow");
            sporeFits |= p.id().equals("the_sporewood");
        }
        check(hollowOnly && sporeFits, "in the Hollow only Hollow music plays, and the Sporewood gets its own piece");
        boolean highlands = true;
        for (int i = 0; i < 40; i++) highlands &= !Arrays.asList(MarshintineMusicDirector.choose(Set.of("moor", "day"), "", r).tags()).contains("hollow");
        check(highlands, "and none of it plays in the Highlands");
    }

    static void wiring() throws Exception {
        String g = src("MarshintineGameApp.java"), v = src("MarshintineVeilGlue.java"), m = src("MarshintineMeshBuilder.java"), b = src("MarshintineBaa.java");
        check(g.contains("MarshintineHollowBiomes.haze(activeRealmSeed, px, py, pz)") && g.contains("veil.dimension == MarshintineOldKeeps.HOLLOW ? 0.6f"), "the haze tints and thickens the fog by biome");
        check(g.contains("P.spawn(MarshintineParticles.Kind.WISP") && g.contains("sporeColour"), "spores drift in the air");
        check(g.contains("if (veil.dimension == MarshintineOldKeeps.HOLLOW) { trySpawnHollow(); return; }"), "the Hollow spawns its own creatures and no Highland ones");
        check(v.contains("SoundEngine.playHollowCrackle(") && v.contains("SoundEngine.playHollowDrone()"), "crackles and hums play now and then");
        check(m.contains("MarshintineHollowBiomes.S_GLOOMCAP") && b.contains("MarshintineHollowBiomes.NAMES[b]"), "gloomcaps glow; each biome shows its own area title");
        check(MarshintineVersion.NUMBER.compareTo("0.1.23") >= 0, "version 0.1.23 or later");
    }
}
