package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.5 Phase D checks: wolves, deer, puffins, seals, jellyfish, campfires, signs, bones, dyes, saves. */
public class V015DTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final long SEED = 12345L;
    static InfiniteChunkWorld w;

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        registry();
        world();
        wolves();
        wildlife();
        campfires();
        signs();
        saves();
        crafting();
        loot();
        System.out.println(fails == 0 ? "ALL V015 PHASE D CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void registry() {
        check(MarshintineItemRegistry.MAX_ID >= 224 && MarshintineItemRegistry.get(215).key.equals("bone") && MarshintineItemRegistry.get(224).key.equals("timber_wall_sign_e"),
                "ids append-only up to 224 (bone 215, dyes 216-218, venison 219-220, wall signs 221-224)");
        boolean icons = true; for (int id = 215; id <= 220; id++) icons &= MarshintineItemIcons.has(id);
        check(icons, "bone, dyes and venison have drawn icons");
        check(MarshintineFood.isFood(219) && MarshintineFood.isFood(220), "raw and roast venison are food");
        String[] names = {"wolf", "red_deer", "puffin", "seal", "jellyfish"};
        boolean ok = true; for (int k = 0; k < 5; k++) ok &= MarshintineMobTuning.name(6 + k).equals(names[k]);
        check(ok, "mob kinds 6..10 are wolf, red_deer, puffin, seal, jellyfish");
        check(MarshintineKiln.recipes().stream().anyMatch(k -> k.inA == 219 && k.out == 220), "the Rose Kiln roasts venison");
    }

    static void world() {
        WorldgenTest.S = MarshintineTerrainGen.active;
        w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, SEED));
        WorldgenTest.w = w;
    }

    static int[] landSpot() {
        int[] land = WorldgenTest.find(c -> !c.ocean && c.biome == BiomeProvider.Biome.HIGHLAND_MEADOWS && c.surface > 66 && c.surface < 90 && c.river <= 0);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) w.getOrCreateChunk(Math.floorDiv(land[0], 16) + dx, Math.floorDiv(land[1], 16) + dz);
        return land;
    }

    static MarshintineGameApp.MobEntity wolf(double x, double y, double z) { return new MarshintineGameApp.MobEntity(MarshintineWildlife.WOLF, x, y, z); }

    static void wolves() {
        int[] land = landSpot();
        int gx = land[0], gz = land[1], gy = w.findSurfaceY(gx, gz) + 1;
        // taming: about 1 in 3
        Random rng = new Random(3); int tamed = 0;
        for (int i = 0; i < 3000; i++) if (MarshintineWildlife.tryTame(wolf(0, 0, 0), rng)) tamed++;
        check(tamed > 900 && tamed < 1100, "a bone tames a wolf about 1 time in 3 (" + tamed + "/3000)");
        MarshintineGameApp.MobEntity t = wolf(gx + 0.5, gy, gz + 0.5);
        while (!MarshintineWildlife.tryTame(t, rng)) { }
        check(t.tamed && t.sitting && t.collar == MarshintineWildlife.COLLAR_RED && t.hp == 20f, "a tamed wolf sits, wears a red collar and has 20 health");
        MarshintineGameApp.MobEntity angry = wolf(0, 0, 0); angry.anger = 5;
        check(!MarshintineWildlife.tryTame(angry, new Random(0)) && !angry.tamed, "an angry wolf cannot be tamed");
        check(MarshintineWildlife.collarFor(216) == 1 && MarshintineWildlife.collarFor(218) == 2 && MarshintineWildlife.collarFor(217) == 0 && MarshintineWildlife.collarFor(100) == -1,
                "dyes give purple, yellow and red collars");
        check(MarshintineWildlife.isMeat(219) && MarshintineWildlife.isMeat(220) && !MarshintineWildlife.isMeat(215), "venison is meat; bones are not");
        // tail
        t.hp = 20; float full = MarshintineWildlife.tailAngle(t); t.hp = 5; float low = MarshintineWildlife.tailAngle(t); t.hp = 20;
        check(full > 60 && low < 25 && low > 0, "the tail droops with health (" + full + " -> " + low + " degrees)");
        // sitting stays put
        List<MarshintineGameApp.MobEntity> mobs = new ArrayList<>(); mobs.add(t);
        MarshintinePassiveMobs.worldMobs = mobs;
        Random r = new Random(1);
        double sx = t.x, sz = t.z;
        for (int i = 0; i < 100; i++) MarshintinePassiveMobs.tick(t, w, r, gx + 8.5, gy, gz + 0.5, 0, 0.05f);
        check(Math.hypot(t.x - sx, t.z - sz) < 0.3, "a sitting wolf stays where it is");
        // follow
        t.sitting = false;
        for (int i = 0; i < 200; i++) MarshintinePassiveMobs.tick(t, w, r, gx + 8.5, gy, gz + 0.5, 0, 0.05f);
        double d = Math.hypot(t.x - (gx + 8.5), t.z - (gz + 0.5));
        check(d < 5.5, "a following wolf comes to the player (" + String.format("%.1f", d) + " blocks)");
        // teleport
        double far = MarshintineWildlife.TELEPORT_DIST + 8;
        int py = w.findSurfaceY(gx + (int) far, gz) + 1;
        boolean tp = false;
        for (int i = 0; i < 40 && !tp; i++) {
            MarshintinePassiveMobs.tick(t, w, r, gx + far + 0.5, py, gz + 0.5, 0, 0.05f);
            if (Math.hypot(t.x - (gx + far + 0.5), t.z - (gz + 0.5)) < 4) tp = true;
        }
        check(tp, "a follower more than 12 blocks away teleports next to the player");
        // pack anger
        MarshintineGameApp.MobEntity a1 = wolf(gx, gy, gz), a2 = wolf(gx + 5, gy, gz), a3 = wolf(gx + 40, gy, gz);
        List<MarshintineGameApp.MobEntity> pack = new ArrayList<>(List.of(a1, a2, a3, t));
        MarshintineWildlife.angerPack(a1, pack);
        check(a1.anger > 0 && a2.anger > 0 && a3.anger == 0 && t.anger == 0, "striking a wild wolf angers the pack within 16 blocks, not tamed wolves");
        // angry wolf bites the player
        MarshintinePassiveMobs.worldMobs = pack;
        MarshintinePassiveMobs.pendingPlayerDamage = 0;
        a1.x = gx + 0.5; a1.z = gz + 0.5; a1.y = gy;
        for (int i = 0; i < 60; i++) MarshintinePassiveMobs.tick(a1, w, r, gx + 1.3, gy, gz + 0.5, 0, 0.05f);
        check(MarshintinePassiveMobs.pendingPlayerDamage >= MarshintineWildlife.WOLF_BITE_PLAYER && MarshintinePassiveMobs.lastAttacker == a1, "an angry wolf bites the player (" + MarshintinePassiveMobs.pendingPlayerDamage + " damage)");
        // tamed wolf targets what hurt the player
        MarshintineGameApp.MobEntity coo = new MarshintineGameApp.MobEntity(1, gx + 2.5, gy, gz + 0.5);
        pack.add(coo);
        MarshintineWildlife.setPackTarget(coo, pack);
        check(t.target == coo && a1.target == null, "tamed wolves take the player's target; wild ones do not");
        t.x = gx + 1.5; t.z = gz + 0.5; t.y = gy; t.attackCooldown = 0;
        MarshintineWildlife.pendingBites.clear();
        for (int i = 0; i < 40; i++) { coo.x = gx + 2.5; coo.z = gz + 0.5; MarshintinePassiveMobs.tick(t, w, r, gx + 0.5, gy, gz + 6.5, 0, 0.05f); }
        check(!MarshintineWildlife.pendingBites.isEmpty() && MarshintineWildlife.pendingBites.get(0)[1] == coo, "a tamed wolf bites its target");
        MarshintineWildlife.setPackTarget(t, pack);
        check(t.target == coo, "a tamed wolf never targets another tamed wolf");
    }

    static void wildlife() {
        int[] land = landSpot();
        int gx = land[0], gz = land[1], gy = w.findSurfaceY(gx, gz) + 1;
        MarshintineGameApp.MobEntity deer = new MarshintineGameApp.MobEntity(MarshintineWildlife.DEER, gx + 0.5, gy, gz + 0.5);
        deer.yaw = deer.bodyYaw = 90f;   /* v0.1.220 Highland Minds: a deer has to notice you first, so it faces you */
        MarshintinePassiveMobs.worldMobs = new ArrayList<>(List.of(deer));
        Random r = new Random(2);
        double before = Math.hypot(deer.x - (gx + 4.5), deer.z - (gz + 0.5));
        for (int i = 0; i < 60; i++) MarshintinePassiveMobs.tick(deer, w, r, gx + 4.5, gy, gz + 0.5, 0, 0.05f);
        double after = Math.hypot(deer.x - (gx + 4.5), deer.z - (gz + 0.5));
        check(after > before + 2, "red deer that see you flee (" + String.format("%.1f -> %.1f", before, after) + ")");
        // puffins and seals float
        int[] sea = WorldgenTest.find(c -> c.ocean && !c.deep && c.surface < 56 && c.biome == BiomeProvider.Biome.TEMPERATE_SEA);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(Math.floorDiv(sea[0], 16) + dx, Math.floorDiv(sea[1], 16) + dz);
        for (int kind : new int[]{MarshintineWildlife.PUFFIN, MarshintineWildlife.SEAL}) {
            MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, sea[0] + 0.5, 66, sea[1] + 0.5);
            double lo = 99, hi = -99;
            for (int i = 0; i < 300; i++) { MarshintinePassiveMobs.tick(m, w, r, sea[0] + 40, 64, sea[1] + 40, 0, 0.05f); if (i > 150) { lo = Math.min(lo, m.y); hi = Math.max(hi, m.y); } }
            check(lo > 64.3 && hi < 65.0, MarshintineMobTuning.name(kind) + " floats on the sea (" + String.format("%.2f..%.2f", lo, hi) + ")");
        }
        // jellyfish stay in water
        int[] deep = WorldgenTest.find(c -> c.ocean && c.deep && c.surface < 10);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(Math.floorDiv(deep[0], 16) + dx, Math.floorDiv(deep[1], 16) + dz);
        int floor = w.findSurfaceY(deep[0], deep[1]);
        MarshintineGameApp.MobEntity jelly = new MarshintineGameApp.MobEntity(MarshintineWildlife.JELLYFISH, deep[0] + 0.5, Math.min(15, floor + 12), deep[1] + 0.5);
        boolean wet = true;
        for (int i = 0; i < 2000; i++) { MarshintinePassiveMobs.tick(jelly, w, r, deep[0] + 50, 64, deep[1] + 50, 0, 0.05f); wet &= MarshintinePassiveMobs.wetAt(w, jelly.x, jelly.y, jelly.z); }
        check(wet, "a jellyfish drifts for 100 s without leaving the water");
        check(MarshintineWildlife.surfaceSwimmer(MarshintineWildlife.PUFFIN) && !MarshintineWildlife.surfaceSwimmer(MarshintineWildlife.DEER), "puffins and seals swim at the surface; deer do not");
    }

    static void campfires() {
        MarshintineCampfires c = new MarshintineCampfires();
        boolean all = true; for (int i = 0; i < 4; i++) all &= c.add(1, 2, 3, 219);
        check(all && !c.add(1, 2, 3, 183), "a campfire holds four foods at a time");
        check(!c.add(5, 5, 5, 215) && MarshintineCampfires.cooked(215) == 0, "bones do not cook");
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < 29; i++) c.tick(1f, p -> true, out);
        check(out.isEmpty(), "nothing is done after 29 s");
        for (int i = 0; i < 2; i++) c.tick(1f, p -> true, out);
        check(out.size() == 4 && out.stream().allMatch(o -> o[3] == 220 && o[0] == 1 && o[1] == 2 && o[2] == 3), "after 30 s four roast venison come off the fire");
        check(c.contents(1, 2, 3) == null || allEmpty(c.contents(1, 2, 3)), "the fire is empty again");
        c.add(1, 2, 3, 183); out.clear();
        c.tick(1f, p -> false, out);
        check(out.size() == 1 && out.get(0)[3] == 183, "breaking the campfire gives the raw food back");
        check(MarshintineCampfires.cooked(182) == 188 && MarshintineCampfires.cooked(154) == 193 && MarshintineCampfires.cooked(46) == 192, "mutton, eggs and trout cook on a campfire");
        check(MarshintineCampfires.chilly(BiomeProvider.Biome.SNOWY_WOODLAND, true, false) && MarshintineCampfires.chilly(BiomeProvider.Biome.SNOWY_TUNDRA, false, true)
                && !MarshintineCampfires.chilly(BiomeProvider.Biome.SNOWY_TUNDRA, false, false) && !MarshintineCampfires.chilly(BiomeProvider.Biome.HIGHLAND_MEADOWS, true, true),
                "the chill bites in snowy biomes at night or in snowfall only");
        // exhaustion from 60 s of chill
        MarshintineHunger h = new MarshintineHunger();
        float sat = h.saturation;
        for (int i = 0; i < 60; i++) h.addExhaustion(MarshintineCampfires.CHILL_EXHAUSTION_PER_S);
        check(h.exhaustion > 0.5f || h.saturation < sat, "a minute in the cold drains hunger");
    }

    static boolean allEmpty(float[] f) { for (int i = 0; i < f.length; i += 2) if (f[i] != 0) return false; return true; }

    static void signs() {
        check(MarshintineSigns.wallSignFor(0, -1) == 221 && MarshintineSigns.wallSignFor(0, 1) == 222 && MarshintineSigns.wallSignFor(-1, 0) == 223 && MarshintineSigns.wallSignFor(1, 0) == 224,
                "a wall sign faces away from the block it hangs on");
        MarshintineSigns s = new MarshintineSigns();
        s.beginEdit(10, 70, -4, 2);
        for (char ch : "WELCOME TO GLEN".toCharArray()) s.typeChar(ch);
        s.typeChar('X');   // wraps onto line 2
        s.key(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, org.lwjgl.glfw.GLFW.GLFW_PRESS);
        for (char ch : "MORAY".toCharArray()) s.typeChar(ch);
        s.key(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE, org.lwjgl.glfw.GLFW.GLFW_PRESS);
        s.finishEdit();
        String v = s.texts.get("10,70,-4");
        String[] ls = MarshintineSigns.decodeLines(v);
        check(v != null && MarshintineSigns.decodeFacing(v) == 2 && ls[0].equals("WELCOME TO GLEN") && ls[1].equals("X") && ls[2].equals("MORA"),
                "sign editing: 15 characters a line, wrap, Enter, Backspace (" + Arrays.toString(ls) + ")");
        s.beginEdit(10, 70, -4, 0);
        check(s.lines[0].equals("WELCOME TO GLEN") && s.facing == 2, "re-editing a sign loads its text and keeps its facing");
        for (int i = 0; i < 4; i++) s.lines[i] = "";
        s.finishEdit();
        check(!s.texts.containsKey("10,70,-4"), "a sign cleared of text keeps no entry");
        s.texts.put("1,2,3", MarshintineSigns.encode(4, new String[]{"A", "", "", ""}));
        s.remove(1, 2, 3);
        check(s.texts.isEmpty(), "breaking a sign removes its text");
        check(MarshintineSigns.isSign(73) && MarshintineSigns.isSign(223) && !MarshintineSigns.isSign(72) && MarshintineSigns.isWallSign(221) && !MarshintineSigns.isWallSign(73),
                "signpost 73 and wall signs 221..224 are signs");
        check(!MarshintineBlockProps.defaultCollision(222) && !MarshintineBlockProps.isFullCube(222), "wall signs are passable and not full cubes");
    }

    static void saves() throws Exception {
        Path dir = Files.createTempDirectory("v015dsave");
        MarshintinePlayerData.World wd = new MarshintinePlayerData.World();
        wd.spawnY = 70; wd.worldTime = 1200;
        wd.wolves.add(new double[]{1.5, 70, -3.5, 2, 1, 14});
        wd.signs.put("4,70,9", MarshintineSigns.encode(5, new String[]{"HELLO", "THERE", "", "!"}));
        wd.fires.put("8,64,8", new float[]{219, 12.5f, 0, 0, 183, 3f, 0, 0});
        wd.boats.add(new double[]{0, 64.8, 0, 90});
        MarshintinePlayerData.writeWorld(dir, wd);
        MarshintinePlayerData.World r = MarshintinePlayerData.readWorld(dir);
        check(r.wolves.size() == 1 && r.wolves.get(0)[3] == 2 && r.wolves.get(0)[4] == 1 && r.wolves.get(0)[5] == 14, "world.dat keeps tamed wolves (collar, sitting, health)");
        check(wd.signs.get("4,70,9").equals(r.signs.get("4,70,9")), "world.dat keeps sign text");
        float[] f = r.fires.get("8,64,8");
        check(f != null && f[0] == 219 && Math.abs(f[1] - 12.5f) < 1e-4 && f[4] == 183, "world.dat keeps food on campfires");
        check(r.boats.size() == 1 && r.worldTime == 1200, "earlier trailing tags still load alongside");
        // old saves without the tags still load
        MarshintinePlayerData.World plain = new MarshintinePlayerData.World(); plain.spawnY = 66;
        Path d2 = Files.createTempDirectory("v015dplain");
        MarshintinePlayerData.writeWorld(d2, plain);
        MarshintinePlayerData.World r2 = MarshintinePlayerData.readWorld(d2);
        check(r2 != null && r2.wolves.isEmpty() && r2.signs.isEmpty() && r2.fires.isEmpty() && r2.spawnY == 66, "a world without wolves, signs or fires loads cleanly");
        // campfire state round trip through the class
        MarshintineCampfires c = new MarshintineCampfires(); c.loadState(r.fires);
        check(c.contents(8, 64, 8) != null && c.contents(8, 64, 8)[0] == 219, "campfire contents reload into the game");
    }

    static void crafting() throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v015dcraft"));
        int[][] cases = {{100, 216}, {102, 217}, {196, 218}, {164, 218}};
        for (int[] c : cases) {
            Arrays.fill(m.tableGrid, 0); m.tableGrid[4] = c[0];
            int[] res = m.getTableResult();
            check(res != null && res[0] == c[1] && res[1] == 2, MarshintineItemRegistry.get(c[0]).key + " crafts into 2 " + MarshintineItemRegistry.get(c[1]).key);
        }
    }

    static void loot() {
        Random rng = new Random(9);
        int ven = 0, lea = 0, bones = 0, fishBones = 0;
        for (int i = 0; i < 200; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/red_deer", rng, null)) { if (e[0] == 219) ven += e[1]; if (e[0] == 184) lea += e[1]; }
        check(ven >= 200 && lea > 100, "red deer drop venison and leather (" + ven + ", " + lea + " from 200)");
        for (int i = 0; i < 400; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/wisp", rng, null)) if (e[0] == 215) bones += e[1];
        check(bones > 60 && bones < 140, "wisps of the deep drop bones about 1 time in 4 (" + bones + "/400)");
        for (int i = 0; i < 1000; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:fishing/catch", rng, null)) if (e[0] == 215) fishBones += e[1];
        check(fishBones > 10, "fishing sometimes hooks a bone (" + fishBones + "/1000)");
        int grave = 0;
        for (int i = 0; i < 200; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:forgotten_grave_chest", rng, null)) if (e[0] == 215) grave++;
        check(grave > 80, "forgotten graves hold bones (" + grave + "/200)");
        check(MarshintineLootEngine.roll("marshintine:mobs/wolf", rng, null).isEmpty(), "wolves drop nothing");
        int glow = 0; for (int i = 0; i < 200; i++) for (int[] e : MarshintineLootEngine.roll("marshintine:mobs/jellyfish", rng, null)) if (e[0] == 185) glow += e[1];
        check(glow > 40, "jellyfish sometimes leave glow dust (" + glow + "/200)");
        check(MarshintineWindAudio.strengthAt(100) == 0f && MarshintineWindAudio.strengthAt(180) > 0.4f && MarshintineWindAudio.strengthAt(400) == 1f, "high-altitude wind fades in above Y 120");
        float[] loop = MarshintineWindAudio.loop();
        float peak = 0; for (float v : loop) peak = Math.max(peak, Math.abs(v));
        check(loop.length == (int) (MarshintineWindAudio.RATE * MarshintineWindAudio.LOOP_SECONDS) && peak > 0.5f && peak <= 0.91f && Math.abs(loop[0] - loop[loop.length - 1]) < 0.1f,
                "the synthesised wind loop is normalised and seamless");
    }
}
