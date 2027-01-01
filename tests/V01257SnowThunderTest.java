package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.257 Highland Minds: snow sends them to cover as rain does; thunder spooks them. */
public class V01257SnowThunderTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double y, double z) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, y, z); m.yaw = 0; return m; }
    static MarshintineMinds.Mind mind(MarshintineGameApp.MobEntity m, float bold) { MarshintineMinds.Mind d = MarshintineMinds.born(m, new Random(1)); d.hunger = 0; d.tired = 0; d.bold = bold; d.social = 0.5f; MarshintineMinds.MINDS.put(m, d); return d; }
    public static void main(String[] args) throws Exception {
        boolean keepR = MarshintineHostiles.raining, keepS = MarshintineMinds.snowing;
        try {
            check("in snow, shelterers shelter and huddlers huddle; ducks don't care", MarshintineMinds.snowWay(MarshintinePassiveMobs.CHICKEN) == MarshintineMinds.RainWay.SHELTER
                    && MarshintineMinds.snowWay(MarshintinePassiveMobs.COO) == MarshintineMinds.RainWay.HUDDLE && MarshintineMinds.snowWay(MarshintinePassiveMobs.DUCK) == MarshintineMinds.RainWay.NONE);
            InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
            int Y = 400;
            for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
            for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) { w.setBlock(x, Y - 1, z, (byte) 1); for (int y = Y; y < Y + 12; y++) w.setBlock(x, y, z, (byte) 0); }
            for (int x = 3; x <= 9; x++) for (int z = -3; z <= 3; z++) w.setBlock(x, Y + 3, z, (byte) 10);
            MarshintineMinds.player(40, Y, 40, false, false, 1f, 0f);
            MarshintineHostiles.raining = false; MarshintineMinds.snowing = true;
            Random rng = new Random(5);
            MarshintineGameApp.MobEntity hen = mob(MarshintinePassiveMobs.CHICKEN, 6.5, Y, 0.5); MarshintineMinds.Mind dh = mind(hen, 0.5f);
            check("a hen under the roof in the snow stays there", MarshintineMinds.pick(hen, dh, w, rng) && hen.state == 0 && "sheltering from the snow".equals(dh.weather) && MarshintineMinds.describe(dh).endsWith(", sheltering from the snow"));
            MarshintineGameApp.MobEntity duck = mob(MarshintinePassiveMobs.DUCK, -5.5, Y, -8.5); MarshintineMinds.Mind dd = mind(duck, 0.5f);
            MarshintineMinds.pick(duck, dd, w, rng);
            check("a duck in the snow just carries on", dd.weather == null);
            MarshintineMinds.snowing = false;
            check("thunder frightens most close by, not at all past 48 blocks", MarshintineMinds.thunderFright(0) == 1f && MarshintineMinds.thunderFright(24) > 0.4f && MarshintineMinds.thunderFright(24) < 0.6f && MarshintineMinds.thunderFright(48) == 0f && MarshintineMinds.thunderFright(100) == 0f);
            List<MarshintineGameApp.MobEntity> mobs = new ArrayList<>();
            MarshintineGameApp.MobEntity nearCoo = mob(MarshintinePassiveMobs.COO, 4, Y, 0); MarshintineMinds.Mind dn = mind(nearCoo, 0.4f); mobs.add(nearCoo);
            MarshintineGameApp.MobEntity farCoo = mob(MarshintinePassiveMobs.COO, 40, Y, 0); MarshintineMinds.Mind df = mind(farCoo, 0.4f); mobs.add(farCoo);
            MarshintineGameApp.MobEntity outCoo = mob(MarshintinePassiveMobs.COO, 80, Y, 0); MarshintineMinds.Mind dout = mind(outCoo, 0.4f); mobs.add(outCoo);
            MarshintineGameApp.MobEntity sleeper = mob(MarshintinePassiveMobs.BAA, 0, Y, 6); MarshintineMinds.Mind ds = mind(sleeper, 0.4f); ds.asleep = true; mobs.add(sleeper);
            MarshintineMinds.thunder(0, 0, mobs, rng);
            check("a Coo near the strike bolts away from it (not from the player)", dn.fleeT > 0 && nearCoo.targetX > nearCoo.x + 4 && dn.mood == MarshintineMinds.Mood.FRIGHTENED);
            check("one farther off goes wary without running", df.fleeT <= 0 && df.alarm > 0f && df.mood == MarshintineMinds.Mood.WARY);
            check("one out of reach doesn't notice", dout.alarm == 0f && dout.fleeT <= 0);
            check("a sleeper close by wakes and runs", !ds.asleep && ds.fleeT > 0);
            MarshintineGameApp.MobEntity boldCoo = mob(MarshintinePassiveMobs.COO, 30, Y, 0); MarshintineMinds.Mind db = mind(boldCoo, 1f);
            MarshintineGameApp.MobEntity shyCoo = mob(MarshintinePassiveMobs.COO, 30, Y, 2); MarshintineMinds.Mind dsh = mind(shyCoo, 0f);
            MarshintineMinds.thunder(0, 0, new ArrayList<>(List.of(boldCoo, shyCoo)), rng);
            check("a bold animal minds it less than a shy one", db.alarm < dsh.alarm);
            String g = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
            check("the game tells them of each strike and of the snow", g.contains("MarshintineMinds.thunder(hit[0] + 0.5, hit[2] + 0.5, mobs, worldRng);") && g.contains("MarshintineMinds.snowing = weather.current == WeatherSystem.Weather.SNOW;")
                    && g.contains("SoundEngine.playThunder(dist)") && g.contains("MarshintineStratosphere.strikeRod("));
        } finally { MarshintineHostiles.raining = keepR; MarshintineMinds.snowing = keepS; }
        System.out.println("V01257SnowThunderTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01257 SNOW THUNDER CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
