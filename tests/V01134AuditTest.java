package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.134 Audit IX: crops and watering per world, blasted network buses, menu music, the ambience on a quick turn back. */
public class V01134AuditTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineAudioMixer.autoStart = false;
        // ---- crops belong to their world
        MarshintineFarmingEngine.reset(); MarshintineStorage.dimension = 0;
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.getOrCreateChunk(0, 0);
        int x = 5, y = 70, z = 5;
        w.setBlock(x, y, z, (byte) 1);   // a stalk stands in the Highlands
        MarshintineFarmingEngine.FarmPlot p = new MarshintineFarmingEngine.FarmPlot(x, y, z, "BARLEY");
        MarshintineFarmingEngine.ACTIVE_CROPS.put(MarshintineStorage.chestKey(x, y, z), p);
        check(p.dim == 0, "a crop planted in the Highlands remembers the Highlands");
        // go to the Hollow: the same x,y,z is empty air there
        MarshintineStorage.dimension = MarshintineOldKeeps.HOLLOW;
        InfiniteChunkWorld hollow = new InfiniteChunkWorld(); hollow.getOrCreateChunk(0, 0);
        int stage = p.stage; byte before = hollow.getBlock(x, y, z);
        for (int i = 0; i < 200; i++) MarshintineFarmingEngine.tick(1f, hollow);
        check(MarshintineFarmingEngine.ACTIVE_CROPS.containsValue(p), "the Highland crop is not forgotten while you are in the Hollow (was: deleted as 'broken')");
        check(p.stage == stage && hollow.getBlock(x, y, z) == before, "nor does it grow there, or put stalks into the Hollow");
        MarshintineStorage.dimension = 0;
        // save and load keeps the world
        MarshintineFarmingEngine.FarmPlot q = new MarshintineFarmingEngine.FarmPlot(9, 70, 9, "ROSEBERRY"); q.dim = MarshintineOldKeeps.HOLLOW;
        MarshintineFarmingEngine.ACTIVE_CROPS.put("d" + q.dim + ":9,70,9", q);
        List<String> saved = MarshintineFarmingEngine.saveCrops();
        check(saved.stream().anyMatch(s -> s.startsWith("9,70,9,ROSEBERRY") && s.endsWith("," + MarshintineOldKeeps.HOLLOW)) && saved.stream().anyMatch(s -> s.startsWith("5,70,5,BARLEY") && s.split(",").length == 6), "Hollow crops save a seventh field; Highland lines stay as they were");
        MarshintineFarmingEngine.reset(); MarshintineFarmingEngine.loadCrops(saved, List.of());
        check(MarshintineFarmingEngine.ACTIVE_CROPS.containsKey("5,70,5") && MarshintineFarmingEngine.ACTIVE_CROPS.containsKey("d" + MarshintineOldKeeps.HOLLOW + ":9,70,9")
                && MarshintineFarmingEngine.ACTIVE_CROPS.get("d" + MarshintineOldKeeps.HOLLOW + ":9,70,9").dim == MarshintineOldKeeps.HOLLOW, "and load back into their own worlds");
        MarshintineFarmingEngine.reset(); MarshintineFarmingEngine.loadCrops(List.of("1,70,1,BARLEY,2,0.5"), List.of());
        check(MarshintineFarmingEngine.ACTIVE_CROPS.get("1,70,1").dim == 0 && MarshintineFarmingEngine.ACTIVE_CROPS.get("1,70,1").stage == 2, "an old six-field crop line still loads (as a Highland crop)");
        // tilled soil per world
        MarshintineFarmingEngine.reset(); MarshintineFarmingEngine.TILLED_SOIL.add("3,69,3");
        check(MarshintineFarmingEngine.isTilled(3, 69, 3), "Highland soil is tilled in the Highlands");
        MarshintineStorage.dimension = MarshintineOldKeeps.HOLLOW;
        check(!MarshintineFarmingEngine.isTilled(3, 69, 3), "but not at the same place in the Hollow");
        // sprinklers: per world, and their keys still parse outside the Highlands
        MarshintineFertilizerAndWatering.reset();
        MarshintineFertilizerAndWatering.registerSprinkler(20, 70, 20);
        boolean parsed = true; try { check(MarshintineFertilizerAndWatering.isSoilMoistOrSprinkled(21, 70, 21), "a sprinkler in the Hollow waters the Hollow"); } catch (RuntimeException e) { parsed = false; }
        check(parsed, "a Hollow sprinkler's key (d2:...) no longer breaks the watering check");
        MarshintineStorage.dimension = 0;
        check(!MarshintineFertilizerAndWatering.isSoilMoistOrSprinkled(21, 70, 21), "and does nothing for the Highlands");
        MarshintineFertilizerAndWatering.reset(); MarshintineFarmingEngine.reset();
        // ---- blasts reach the VoidNet
        String glue = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMachinesGlue.java"));
        check(glue.contains("blockBlasted") && glue.contains("MarshintineVoidNet.blockEvent(app, app.veil.blocks, \"block_broken\""), "a blasted bus or drive tells the VoidNet it is gone");
        check(glue.contains("onBroken(id, meta, x, y, z)"), "and blasts still spill containers (maintenance 2026-12-25)");
        // ---- menu music does not count as heard
        MarshintineCompendium c = new MarshintineCompendium(); MarshintineCompendium.current = c;
        MarshintineScripting.fire("music_track_start", new HashMap<>(Map.of("track", "marshintine:title_theme", "reason", "menu")));
        check(c.heard.isEmpty(), "the title screen's music does not count towards Lend an Ear");
        MarshintineScripting.fire("music_track_start", new HashMap<>(Map.of("track", "marshintine:dawn_over_the_loch", "reason", "world")));
        check(c.heard.contains("dawn_over_the_loch"), "music heard in the world does");
        // ---- the ambience on a quick turn back
        GameOptions.weatherVolume = 1f; SoundEngine.masterVolume = 1f; MarshintineAmbience.openness = 1f; MarshintineAmbience.underwater = false;
        MarshintineAmbience.BedStream st = new MarshintineAmbience.BedStream();
        float[] l = new float[2048], r = new float[2048];
        MarshintineAmbience.update(new HashSet<>(List.of("moor", "day")), 0.01);
        for (int k = 0; k < 150; k++) st.add(l, r, 2048);
        double moorGain = st.ga;
        MarshintineAmbience.update(new HashSet<>(List.of("water", "day")), 0.01); st.add(l, r, 64);
        MarshintineAmbience.update(new HashSet<>(List.of("moor", "day")), 0.01); st.add(l, r, 64);
        check(st.on == MarshintineAmbience.Bed.MOOR && st.ga > moorGain * 0.9, "stepping to the loch and straight back keeps the moor playing on (no restart from silence, no click)");
        MarshintineAmbience.update(null, 0.01);
        MarshintineStorage.dimension = 0;
        System.out.println(fails == 0 ? "ALL " + n + " V01134 CHECKS PASSED" : fails + " OF " + n + " V01134 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
