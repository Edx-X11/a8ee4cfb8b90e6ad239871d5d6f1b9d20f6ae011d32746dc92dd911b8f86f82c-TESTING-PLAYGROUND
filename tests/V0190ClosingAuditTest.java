package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.90: the closing audit of the Void Awakens and the Depths Awaken (v0.1.79 to v0.1.89). */
public class V0190ClosingAuditTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static class Flat implements MarshintineVoidRifts.World {
        final Map<Integer, Integer> alive = new HashMap<>(); final List<Integer> drops = new ArrayList<>();
        public int surfaceY(int x, int z) { return 80; }
        public byte block(int x, int y, int z) { return y <= 80 ? (byte) 1 : 0; }
        public void scar(int x, int y, int z) { }
        public void spawn(int kind, double x, double y, double z) { alive.merge(kind, 1, Integer::sum); }
        public int alive(int kind) { return alive.getOrDefault(kind, 0); }
        public void drop(int item, double x, double y, double z) { drops.add(item); }
        public void say(String line) { }
    }

    public static void main(String[] a) throws Exception {
        // ---- rifts don't follow you between worlds ----
        MarshintineVoidRifts.resetRealm();
        Flat w = new Flat(); Random rng = new Random(4);
        for (float t = 0; t < 7200 && MarshintineVoidRifts.RIFTS.isEmpty(); t += 1f) MarshintineVoidRifts.tick(1f, true, 0, 81, 0, rng, w);
        check(!MarshintineVoidRifts.RIFTS.isEmpty(), "a rift opens");
        MarshintineVoidRifts.leaveWorld();
        check(MarshintineVoidRifts.RIFTS.isEmpty() && MarshintineVoidRifts.SUMMONS.isEmpty(), "leaving the world leaves its rifts behind");
        String glue = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        check(glue.contains("MarshintineVoidRifts.leaveWorld(); MarshintineRootmother.SUMMONS.clear();"), "every world switch does so, and drops any queued boss summons");
        // ---- a Warden met some other way can't close a later Great Rift for free ----
        MarshintineVoidRifts.resetRealm();
        MarshintineVoidRifts.wardenSlain();
        MarshintineVoidRifts.load(new int[]{3, 0});
        Flat w2 = new Flat();
        for (float t = 0; t < 7200 && MarshintineVoidRifts.RIFTS.isEmpty(); t += 1f) MarshintineVoidRifts.tick(1f, true, 0, 81, 0, rng, w2);
        MarshintineVoidRifts.wardenSlain();   // nothing open yet that is great? (it is now: the fourth rift)
        check(MarshintineVoidRifts.RIFTS.get(0).great, "the Great Rift opens");
        MarshintineVoidRifts.resetRealm(); MarshintineVoidRifts.load(new int[]{3, 0});
        MarshintineVoidRifts.wardenSlain();   // no rift open at all
        Flat w3 = new Flat();
        for (float t = 0; t < 7200 && MarshintineVoidRifts.RIFTS.isEmpty(); t += 1f) MarshintineVoidRifts.tick(1f, true, 0, 81, 0, rng, w3);
        for (int i = 0; i < 5; i++) MarshintineVoidRifts.tick(1f, false, 0, 81, 0, rng, w3);
        check(!MarshintineVoidRifts.RIFTS.isEmpty() && !w3.drops.contains(MarshintineVoidRifts.VOID_HEART), "a Warden slain with no Great Rift open doesn't hand over the next one's heart");
        MarshintineVoidRifts.resetRealm();

        // ---- every id of the arc is in place ----
        boolean items = true;
        for (int id = 489; id <= 522; id++) { var d = MarshintineItemRegistry.get(id); items &= d != null && MarshintineAtlasExt2.icon16(id) != null; if (d == null || MarshintineAtlasExt2.icon16(id) == null) System.out.println("  missing " + id); }
        check(items, "items 489..522 all exist and all have icons");
        String ids = Files.readString(Path.of("IDS.md")), data = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int id = 489; id <= 522; id++) listed &= ids.contains("| " + id + " | ") && data.contains("id: " + id + ",");
        check(listed, "and are all listed in IDS.md and the item data");
        int H = MarshintineStates114.STONE_HOST; boolean faces = true;
        for (int st : new int[]{83, 84, 85, 86, 87, 88}) faces &= MarshintineStates114.cubeTile(H, st, 0) != null && MarshintineStates114.dropFor(H, st) > 0;
        check(faces, "the arc's six block states (83..88) all have faces and drops");
        boolean mobs = true; String loot = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis")), scripts = Files.readString(Path.of("scripts/marshintine_mobs.rbis"));
        for (int k = 31; k <= 35; k++) { String nm = MarshintineMobTuning.NAMES[k]; mobs &= MarshintineHostileModels.handles(k) && loot.contains("marshintine:mobs/" + nm) && scripts.contains("game.mob(\"marshintine:" + nm + "\""); }
        check(mobs, "the arc's five creatures (31..35) all have models, loot and creature data");
        check(MarshintineWorld114.GEN_VERSION >= 151, "new realms generate at version 151 or later (spires, rests, roots)");
        String readme = Files.readString(Path.of("README.md"));
        check(readme.contains("**The Void Awakens**") && readme.contains("**The Depths Awaken**") && readme.contains("**The Two Hearts**"), "the README describes both arcs and where they meet");
        System.out.println(fails == 0 ? "ALL " + n + " V0190 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
