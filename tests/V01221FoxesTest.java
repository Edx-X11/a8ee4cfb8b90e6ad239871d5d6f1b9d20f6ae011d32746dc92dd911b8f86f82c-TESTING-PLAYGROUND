package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.221 Foxes and badgers: hunting, carrying, sleeping curled, sitting, digging and a badger's temper. */
public class V01221FoxesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static MarshintineGameApp.MobEntity mob(int kind, double x, double z) { MarshintineGameApp.MobEntity m = new MarshintineGameApp.MobEntity(kind, x, 64, z); m.yaw = 0; m.onGround = true; return m; }

    public static void main(String[] args) throws Exception {
        int FOX = MarshintineFoxes.FOX, BADGER = MarshintineFoxes.BADGER;
        check("foxes and badgers", MarshintineFoxes.owns(FOX) && MarshintineFoxes.owns(BADGER) && !MarshintineFoxes.owns(MarshintineFauna.HARE));
        check("prey: chickens, ducks and hares; not sheep or wolves", MarshintineFoxes.isPrey(MarshintinePassiveMobs.CHICKEN) && MarshintineFoxes.isPrey(MarshintinePassiveMobs.DUCK) && MarshintineFoxes.isPrey(MarshintineFauna.HARE)
                && !MarshintineFoxes.isPrey(MarshintinePassiveMobs.BAA) && !MarshintineFoxes.isPrey(MarshintineWildlife.WOLF));
        check("picks up food, eggs and (a fox) bones; not cobblestone", MarshintineFoxes.wants(FOX, 154) && MarshintineFoxes.wants(BADGER, 154) && MarshintineFoxes.wants(FOX, MarshintineItemRegistry.RAW_VENISON)
                && MarshintineFoxes.wants(FOX, MarshintineItemRegistry.BONE) && !MarshintineFoxes.wants(BADGER, MarshintineItemRegistry.BONE) && !MarshintineFoxes.wants(FOX, 4));

        MarshintineBreeding.held = 0;
        MarshintineGameApp.MobEntity fox = mob(FOX, 0, 0), hen = mob(MarshintinePassiveMobs.CHICKEN, 0, -8);
        MarshintineFoxes.Ways f = MarshintineFoxes.of(fox); f.prey = hen;
        double s = MarshintineFoxes.steer(fox, 40, 64, 40, 0.05f);
        check("far from its prey it stalks, low and slow", fox.driven && f.stalking && s == MarshintineFoxes.STALK_SPEED && fox.targetZ == hen.z);
        hen.z = -2.5;
        s = MarshintineFoxes.steer(fox, 40, 64, 40, 0.05f);
        check("close enough, it leaps", f.leaping && !f.stalking && fox.vy > 6 && s == MarshintineFoxes.LEAP_SPEED);
        MarshintineGameApp.MobEntity fox2 = mob(FOX, 0, 50), hen2 = mob(MarshintinePassiveMobs.CHICKEN, 0, 42);
        MarshintineFoxes.Ways f2 = MarshintineFoxes.of(fox2); f2.prey = hen2;
        s = MarshintineFoxes.steer(fox2, 0, 64, 53, 0.05f);
        check("you come too close: it gives up the hunt, and its mind decides", Double.isNaN(s) && f2.prey == null && !f2.stalking);
        MarshintineGameApp.MobEntity fox3 = mob(FOX, 0, 100); MarshintineFoxes.Ways f3 = MarshintineFoxes.of(fox3); f3.sitT = 5f;
        s = MarshintineFoxes.steer(fox3, 40, 64, 40, 0.05f);
        check("sitting, it stays put", s == 0 && fox3.driven && fox3.state == 0);
        MarshintineGameApp.MobEntity fox4 = mob(FOX, 0, 150); MarshintineFoxes.Ways f4 = MarshintineFoxes.of(fox4); f4.pin = 1; f4.prey = hen;
        check("asleep, it does nothing of its own", Double.isNaN(MarshintineFoxes.steer(fox4, 40, 64, 40, 0.05f)) && MarshintineFoxes.asleep(fox4));

        MarshintineGameApp.MobEntity badger = mob(BADGER, 0, 200); MarshintineFoxes.Ways fb = MarshintineFoxes.of(badger); fb.anger = 5f;
        int before = MarshintinePassiveMobs.pendingPlayerDamage;
        s = MarshintineFoxes.steer(badger, 0, 64, 201, 0.05f);
        check("a badger that was hit turns on you, and bites", badger.driven && badger.state == MarshintinePassiveMobs.FOLLOW && s > 1.5 && (MarshintinePassiveMobs.pendingPlayerDamage > before || GameOptions.effectiveDifficulty() == 0) && fb.biteCd > 0);
        MarshintinePassiveMobs.pendingPlayerDamage = before;
        MarshintineGameApp.MobEntity b2 = mob(BADGER, 0, 300); MarshintineFoxes.Ways fb2 = MarshintineFoxes.of(b2); fb2.digT = 3f;
        check("digging, it stays put", MarshintineFoxes.steer(b2, 40, 64, 40, 0.05f) == 0);
        check("night animals in the shade: foxes sleep by day", MarshintineMinds.species(FOX).nocturnal() && MarshintineMinds.species(BADGER).nocturnal());

        String fx = src("MarshintineFoxes.java"), fa = src("MarshintineFauna.java"), app = src("MarshintineGameApp.java"), mi = src("MarshintineMinds.java");
        check("a pounce that lands bites its prey", fx.contains("a.damageMob(f.prey, BITE, false)"));
        check("it lets go of what it carries when hurt or killed", fx.contains("letGo(a, m, f);") && fa.contains("MarshintineFoxes.died(app, m);"));
        check("it eats what it carries when hungry", fx.contains("if (f.item != 0 && edible(f.item) && f.hunger > 0.25f)"));
        check("snow foxes in snowy country", fx.contains("if (m.kind == FOX && snowy(a, m)) m.coat |= SNOW;"));
        check("wired: fauna steering and drawing, the frame tick, the shade before sleep, pairs of foxes", fa.contains("MarshintineFoxes.steer(m, px, py, pz, dt)") && fa.contains("MarshintineFoxes.drawFox(m)") && fa.contains("MarshintineFoxes.drawBadger(m)")
                && app.contains("MarshintineFoxes.tick(this, dt);") && mi.contains("night animals find shade under a tree first") && fa.contains("kind = FOX; n = 1 + r.nextInt(2);"));

        System.out.println("V01221FoxesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01221 FOXES CHECKS PASSED");
        System.exit(0);
    }
}
