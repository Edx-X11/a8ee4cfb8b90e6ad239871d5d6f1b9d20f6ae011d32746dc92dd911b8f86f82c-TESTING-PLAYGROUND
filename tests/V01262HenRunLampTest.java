package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.262 a lamp by the hen run keeps the foxes off. */
public class V01262HenRunLampTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double y, double z) { return new MarshintineGameApp.MobEntity(kind, x, y, z); }
    /* v0.1.262 the fix found making the render: animals hopped fences as if they were one block tall */
    static void fencePen() throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 300;
        for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { for (int y = Y; y < Y + 6; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 1); }
        for (int i = -4; i <= 4; i++) { w.setBlock(i, Y, -4, (byte) 67); w.setBlock(i, Y, 4, (byte) 67); w.setBlock(-4, Y, i, (byte) 67); w.setBlock(4, Y, i, (byte) 67); }
        w.setBlock(0, Y, 4, (byte) 68);   /* a shut gate in the south side */
        check("a fence where the body stands is found", MarshintinePassiveMobs.fenceIn(w, 4.5, Y, 0.5) && MarshintinePassiveMobs.fenceIn(w, 0.5, Y, 4.5));
        check("open ground isn't a fence", !MarshintinePassiveMobs.fenceIn(w, 0.5, Y, 0.5));
        w.setBlock(8, Y, 8, (byte) 3);
        check("a stone block isn't either (they still hop single steps)", !MarshintinePassiveMobs.fenceIn(w, 8.5, Y, 8.5));
        Random rng = new Random(3);
        List<MarshintineGameApp.MobEntity> pen = new ArrayList<>();
        for (int i = 0; i < 10; i++) pen.add(new MarshintineGameApp.MobEntity(i % 2 == 0 ? MarshintinePassiveMobs.BAA : MarshintinePassiveMobs.CHICKEN, -2.5 + (i % 5), Y, -1.5 + (i / 5) * 2));
        int out = 0, tempted = 0;
        for (int t = 0; t < 60 * 120; t++) {
            boolean lure = t > 60 * 60;   /* the second minute: you stand outside the fence holding wheat */
            for (MarshintineGameApp.MobEntity m : pen) {
                MarshintinePassiveMobs.tick(m, w, rng, lure ? 0.5 : 60, Y, lure ? 7.5 : 60, lure ? 155 : 0, 1f / 60f);
                if (Math.abs(m.x) > 4 || Math.abs(m.z) > 4) out++;
                if (lure && m.kind == MarshintinePassiveMobs.BAA && m.z > 2.5) tempted++;
            }
        }
        check("sheep and hens in a fenced pen stay in it for two minutes (" + out + " frames out)", out == 0);
        check("tempted from outside, the sheep crowd the fence but don't hop it", tempted > 0);
    }
    public static void main(String[] args) throws Exception {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 400;
        for (int cx = -3; cx <= 2; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -30; x <= 20; x++) for (int z = -12; z <= 12; z++) { for (int y = Y; y < Y + 8; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 3); }
        int lantern = -1; for (int b = 1; b < 256; b++) if (MarshintineBlockData.lightLevel(b) >= 14 && MarshintineBlockStates.emitsLight(b, 0)) { lantern = b; break; }
        check("a lamp to test with", lantern > 0);
        w.setBlock(6, Y, 0, (byte) lantern);

        check("guard light matches the monsters' shy light", MarshintineFoxes.GUARD_LIGHT == MarshintineMonsterMinds.SHUN_LIGHT);
        check("a hen beside the lamp is guarded", MarshintineFoxes.lampGuarded(w, 5.5, Y, 0.5));
        check("a hen out in the dark isn't", !MarshintineFoxes.lampGuarded(w, -6.5, Y, 0.5));
        check("no world, no guard", !MarshintineFoxes.lampGuarded(null, 5.5, Y, 0.5));

        MarshintineGameApp.MobEntity fox = mob(MarshintineFauna.FOX, 0.5, Y, 0.5);
        MarshintineGameApp.MobEntity litHen = mob(MarshintinePassiveMobs.CHICKEN, 5.5, Y, 0.5);
        MarshintineGameApp.MobEntity darkHen = mob(MarshintinePassiveMobs.CHICKEN, -8.5, Y, 0.5);
        List<MarshintineGameApp.MobEntity> mobs = new ArrayList<>(List.of(fox, litHen, darkHen));
        check("the fox passes over the nearer hen by the lamp and takes the one in the dark", MarshintineFoxes.pickPrey(mobs, fox, w) == darkHen);
        mobs.remove(darkHen);
        check("with only the lamp-lit hen about, it takes none", MarshintineFoxes.pickPrey(mobs, fox, w) == null);
        MarshintineGameApp.MobEntity duck = mob(MarshintinePassiveMobs.DUCK, 6.5, Y, 1.5);
        mobs.add(duck);
        check("a duck by the lamp is as safe", MarshintineFoxes.pickPrey(mobs, fox, w) == null);
        w.setBlock(6, Y, 0, (byte) 0);
        check("take the lamp away and the hen is fair game again", MarshintineFoxes.pickPrey(mobs, fox, w) == litHen);

        MarshintineFoxes.Ways f = new MarshintineFoxes.Ways();
        f.prey = litHen; f.stalking = true;
        check("stalking a hen in the dark, it carries on", !MarshintineFoxes.giveUp(w, f) && f.prey == litHen && f.stalking);
        w.setBlock(6, Y, 0, (byte) lantern);
        check("the hen runs into lamp light: it gives up", MarshintineFoxes.giveUp(w, f) && f.prey == null && !f.stalking);
        f.prey = litHen; f.leaping = true;
        check("but a fox already in the air lands its pounce", !MarshintineFoxes.giveUp(w, f) && f.prey == litHen);

        String g = src("MarshintineFoxes.java");
        check("the hunt looks for the lamp about once a second, not while leaping",
            g.contains("if (f.prey != null && !f.leaping && (f.guardCheck -= dt) <= 0f) { f.guardCheck = 1f; if (giveUp(a.chunkWorld, f)) f.huntCd = 6f; }")
            && g.indexOf("giveUp(a.chunkWorld, f)") > g.indexOf("f.prey = findPrey(a, m);"));
        check("findPrey goes through the guarded pick", g.contains("return pickPrey(a.mobs, m, a.chunkWorld);"));
        fencePen();
        System.out.println("V01262HenRunLampTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01262 HEN RUN LAMP CHECKS PASSED");
        else System.exit(1);
    }
}
