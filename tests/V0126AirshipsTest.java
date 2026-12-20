package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.26, "The Hollow Awakens" part 4: Highland airships, built at the Wright's Bench and flown anywhere. */
public class V0126AirshipsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        items(); building(); flight(); saving(); wiring();
        System.out.println(fails == 0 ? "ALL V0126 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void items() {
        boolean ok = MarshintineItemRegistry.LAST_EXTRA >= 435 && MarshintineItemRegistry.get(434).key.equals("highland_airship") && MarshintineItemRegistry.get(435).key.equals("highland_cargo_ship");
        int lit = 0; for (int id : new int[]{434, 435}) for (int p : MarshintineAirships.icon16(id)) if ((p >>> 24) != 0) lit++;
        check(ok && lit > 120, "the two airship kits (434, 435) are registered with icons");
        float[][] pm = MarshintineAirships.model(0), cm = MarshintineAirships.model(1);
        boolean env = false, hold = false; for (float[] p : pm) env |= p[6] == 30; for (float[] p : cm) hold |= p[6] == 14;
        check(pm.length >= 15 && env && hold && cm.length > pm.length, "each ship has a hull, rails, helm, rigging and an envelope; the cargo ship has its hold");
    }

    static void building() {
        int[] ids = new int[36], cnt = new int[36];
        check(!MarshintineAirships.canBuild(ids, cnt, MarshintineAirships.PASSENGER_COST), "an empty inventory builds nothing");
        int i = 0; for (int[] c : MarshintineAirships.PASSENGER_COST) { ids[i] = c[0]; cnt[i] = c[1] + 1; i++; }
        check(MarshintineAirships.canBuild(ids, cnt, MarshintineAirships.PASSENGER_COST) && !MarshintineAirships.canBuild(ids, cnt, MarshintineAirships.CARGO_COST), "a blueprint and the materials build an airship, not yet a cargo ship");
        MarshintineAirships.pay(ids, cnt, MarshintineAirships.PASSENGER_COST);
        boolean ones = true; for (int k = 0; k < i; k++) ones &= cnt[k] == 1;
        check(ones, "building takes exactly the cost");
        check(MarshintineAirships.costText(MarshintineAirships.CARGO_COST).startsWith("2 AIRSHIP BLUEPRINT"), "the bench tells you the cost");
    }

    static void flight() {
        Set<String> wall = new HashSet<>();
        for (int y = 0; y < 200; y++) for (int z = -50; z < 50; z++) wall.add(60 + "," + y + "," + z);   // a cliff at x = 60
        MarshintineAirships.Solid w = (x, y, z) -> wall.contains(x + "," + y + "," + z) || y < 20;
        MarshintineAirships.Ship s = new MarshintineAirships.Ship(0, 100, 0, 90f, 0, 1);   // facing +x
        for (int k = 0; k < 200; k++) MarshintineAirships.tick(s, w, 1, 0, 0, 0.05);
        check(s.x > 40 && s.x < 60 - s.halfLen() + 0.5 && Math.abs(s.z) < 0.5, "full throttle flies it forward until the cliff stops it (x " + Math.round(s.x) + ")");
        double sp = Math.hypot(s.vx, s.vz);
        check(sp <= s.maxSpeed() + 1e-6, "never faster than its top speed");
        MarshintineAirships.Ship c = new MarshintineAirships.Ship(0, 100, 0, 0f, 0, 2);
        for (int k = 0; k < 40; k++) MarshintineAirships.tick(c, w, 0, 0, 1, 0.05);
        check(c.y > 105, "Jump climbs (" + Math.round(c.y) + ")");
        for (int k = 0; k < 400; k++) MarshintineAirships.tick(c, w, 0, 0, -1, 0.05);
        check(c.y >= 20 && c.y < 30, "Sprint descends until the ground stops it (" + Math.round(c.y) + ")");
        MarshintineAirships.Ship t = new MarshintineAirships.Ship(0, 100, 0, 0f, 0, 3);
        for (int k = 0; k < 20; k++) MarshintineAirships.tick(t, w, 0, 1, 0, 0.05);
        check(t.yaw > 60 && t.yaw < 80, "A/D turns it (" + Math.round(t.yaw) + " degrees in a second)");
        MarshintineAirships.Ship idle = new MarshintineAirships.Ship(0, 100, 0, 0f, 1, 4); idle.vx = 6;
        for (int k = 0; k < 200; k++) MarshintineAirships.tick(idle, w, 0, 0, 0, 0.05);
        check(Math.abs(idle.vx) < 0.2 && Math.abs(idle.y - 100) < 0.01, "left alone it slows to a stop and hangs in the air");
        MarshintineAirships.Ship cargo = new MarshintineAirships.Ship(0, 100, 0, 0f, 1, 5), pass = new MarshintineAirships.Ship(0, 100, 0, 0f, 0, 6);
        check(cargo.maxSpeed() < pass.maxSpeed() && cargo.halfLen() > pass.halfLen() && cargo.holdKey().equals("airship:5"), "the cargo ship is bigger and slower, with its own hold");
        double[] h = MarshintineAirships.helm(pass);
        check(Math.abs(h[0]) < 1e-6 && h[2] > 1.5 && h[1] > pass.y, "the helm stands on deck toward the stern");
    }

    static void saving() throws Exception {
        List<MarshintineAirships.Ship> ships = List.of(new MarshintineAirships.Ship(10.5, 200, -40.25, 33f, 1, 7), new MarshintineAirships.Ship(-1, 64, 2, 270f, 0, 8));
        Path f = Files.createTempDirectory("ash").resolve("airships.dat");
        MarshintineAirships.save(f, ships);
        List<MarshintineAirships.Ship> r = MarshintineAirships.load(f);
        check(r.size() == 2 && r.get(0).kind == 1 && r.get(0).id == 7 && r.get(0).z == -40.25 && r.get(1).yaw == 270f, "airships.dat keeps every ship where it was left");
        Files.writeString(f, "nonsense"); check(MarshintineAirships.load(f).isEmpty(), "a damaged file loads as none");
    }

    static void wiring() throws Exception {
        String g = src("MarshintineGameApp.java"), i = src("MarshintineInputHandler.java"), v = src("MarshintineVeilGlue.java"), l = src("MarshintineWorldLifecycle.java");
        check(g.contains("tickAirships(dt, fwd, bck, lft, rgt, snk, jmp, GameOptions.isDown(window, GameOptions.Key.SPRINT))") && g.contains("renderAirships();"), "airships tick and draw");
        check(i.contains("app.airshipRightClick()") && i.contains("app.airshipLeftClick()") && v.contains("app.airshipBench()"), "right-click takes the helm or launches a kit; five hits pack it up; the bench builds");
        check(g.contains("menu.activeChestKey = s.holdKey()") && g.contains("riding != null || piloting != null"), "the cargo hold opens as a chest; the pilot is carried");
        check(l.contains("MarshintineAirships.save(") && l.contains("MarshintineAirships.load("), "ships save with the realm");
        check(MarshintineVersion.NUMBER.compareTo("0.1.26") >= 0, "version 0.1.26 or later");
    }
}
