package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.81: The Void Awakens, part three. Great Rifts, the Rift Warden and the Void Heart. */
public class V0181RiftWardenTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    /** A flat world that keeps count of each kind alive. */
    static class Flat implements MarshintineVoidRifts.World {
        final Map<Integer, Integer> alive = new HashMap<>(); final List<Integer> drops = new ArrayList<>(); final List<String> said = new ArrayList<>();
        public int surfaceY(int x, int z) { return 80; }
        public byte block(int x, int y, int z) { return y <= 80 ? (byte) 1 : 0; }
        public void scar(int x, int y, int z) { }
        public void spawn(int kind, double x, double y, double z) { alive.merge(kind, 1, Integer::sum); }
        public int alive(int kind) { return alive.getOrDefault(kind, 0); }
        public void drop(int item, double x, double y, double z) { drops.add(item); }
        public void say(String line) { said.add(line); }
        boolean heard(String s) { for (String l : said) if (l.contains(s)) return true; return false; }
    }

    /** Ticks until a rift opens, then until it closes; true if one opened. */
    static boolean openRift(Flat w, Random rng) {
        for (float t = 0; t < 7200 && MarshintineVoidRifts.RIFTS.isEmpty(); t += 1f) MarshintineVoidRifts.tick(1f, true, 0, 81, 0, rng, w);
        return !MarshintineVoidRifts.RIFTS.isEmpty();
    }
    static void runOut(Flat w, Random rng, float secs) { for (float t = 0; t < secs && !MarshintineVoidRifts.RIFTS.isEmpty(); t += 1f) MarshintineVoidRifts.tick(1f, false, 0, 81, 0, rng, w); }

    public static void main(String[] a) throws Exception {
        String src = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVoidRifts.java"));
        // ---- the Warden ----
        int k = MarshintineVoidRifts.WARDEN;
        check(k == 32 && MarshintineMobTuning.kindOf("rift_warden") == 32 && MarshintineMobTuning.maxHp(32) == 240, "the Rift Warden is creature 32, 240 health");
        check(MarshintineHostiles.isHostile(32) && MarshintineHostileModels.handles(32) && MarshintineHostiles.isGuardian(32), "hostile, its own model, and it never despawns like common creatures");
        var mob = MarshintineHostiles.create(32, 0, 82, 0, new Random(1));
        check(MarshintineHostiles.damage(mob) == 7 && MarshintineHostiles.deathCause(32).contains("RIFT WARDEN"), "it hits for 7, and you know what killed you");
        check(MarshintineVoidRifts.wardenHunts(35, 4) && !MarshintineVoidRifts.wardenHunts(45, 0) && !MarshintineVoidRifts.wardenHunts(10, 20), "it hunts within 40 blocks");
        check(Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")).contains("m.kind == MarshintineVoidRifts.RIFTLING && MarshintineVoidRifts.fades"), "the dawn fade names only the Riftling");
        check(Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java")).contains("\"THE RIFT WARDEN\""), "a boss bar names it");
        String mobs = Files.readString(Path.of("data/RBI_loot_tables/mobs.rbis")), scripts = Files.readString(Path.of("scripts/marshintine_mobs.rbis"));
        check(mobs.contains("marshintine:mobs/rift_warden") && scripts.contains("game.mob(\"marshintine:rift_warden\""), "its loot and its entry in the creature data");
        check(src.contains("SUMMONS.add") && src.contains("stateTimer = 6f") && src.contains("m.name = \"THE RIFT WARDEN\""), "it summons Riftlings, steps behind you and is named");

        // ---- the Void Heart ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 497 && "void_heart".equals(MarshintineItemRegistry.get(497).key) && MarshintineItemRegistry.get(497).maxStack == 1, "item 497 Void Heart, one to a slot");
        int[] icon = MarshintineAtlasExt2.icon16(497);
        int lit = 0; if (icon != null) for (int p : icon) if ((p >>> 24) != 0) lit++;
        check(icon != null && lit > 60, "it has an icon (" + lit + " pixels)");
        check(Files.readString(Path.of("IDS.md")).contains("| 497 | void_heart |") && Files.readString(Path.of("data/marshintine_items.rbis")).contains("id: 497"), "listed in IDS.md and the item data");

        // ---- Great Rifts ----
        MarshintineVoidRifts.resetRealm();
        Flat w = new Flat(); Random rng = new Random(11);
        check(MarshintineVoidRifts.closed() == 0 && !MarshintineVoidRifts.greatDue(), "a new realm: no rifts seen, no Great Rift due");
        for (int i = 0; i < 3; i++) { check(openRift(w, rng) && !MarshintineVoidRifts.RIFTS.get(0).great, "rift " + (i + 1) + " is an ordinary rift"); runOut(w, rng, 400); }
        check(MarshintineVoidRifts.closed() == 3 && MarshintineVoidRifts.greatDue(), "three rifts closed: a Great Rift is due");
        check(openRift(w, rng) && MarshintineVoidRifts.RIFTS.get(0).great && w.heard("GREAT RIFT"), "the fourth is a Great Rift");
        MarshintineVoidRifts.tick(1f, false, 0, 81, 0, rng, w);
        check(w.alive(k) == 1 && w.heard("SOMETHING VAST"), "the Warden comes through it");
        for (int i = 0; i < 300; i++) MarshintineVoidRifts.tick(1f, false, 0, 81, 0, rng, w);
        check(MarshintineVoidRifts.RIFTS.size() == 1, "the Great Rift stays open long past a rift's life while its Warden stands");
        int before = MarshintineVoidRifts.closed();
        w.drops.clear();
        MarshintineVoidRifts.wardenSlain(); w.alive.put(k, 0);
        MarshintineVoidRifts.tick(1f, false, 0, 81, 0, rng, w);
        check(MarshintineVoidRifts.RIFTS.isEmpty() && w.drops.contains(MarshintineVoidRifts.VOID_HEART), "the Warden falls: the Great Rift closes at once and leaves the Void Heart");
        long shards = w.drops.stream().filter(d -> d == MarshintineVoidRifts.RIFT_SHARD).count();
        check(shards >= 6 && MarshintineVoidRifts.wardenDown() && MarshintineVoidRifts.closed() == before + 1, "and a heap of shards (" + shards + "); the Warden is down for this realm");
        check(!MarshintineVoidRifts.greatDue(), "no second Great Rift once its Warden has fallen");
        check(openRift(w, rng) && !MarshintineVoidRifts.RIFTS.get(0).great, "ordinary rifts go on opening");
        runOut(w, rng, 400);

        // ---- a Warden that leaves (the player went home) ----
        MarshintineVoidRifts.resetRealm(); Flat w2 = new Flat();
        MarshintineVoidRifts.load(new int[]{3, 0});
        check(MarshintineVoidRifts.greatDue() && MarshintineVoidRifts.closed() == 3, "the count comes back with the realm");
        openRift(w2, rng); MarshintineVoidRifts.tick(1f, false, 0, 81, 0, rng, w2);
        w2.alive.put(k, 0);   // gone without being killed
        w2.drops.clear(); runOut(w2, rng, 400);
        check(MarshintineVoidRifts.RIFTS.isEmpty() && !w2.drops.contains(MarshintineVoidRifts.VOID_HEART) && w2.heard("WILL RETURN") && MarshintineVoidRifts.greatDue(), "a Warden that wasn't slain leaves no heart and comes again");

        // ---- the recall across worlds ----
        MarshintineRiftcraft.reset();
        MarshintineRiftcraft.placed(10, 70, 10, 0);
        String[] why = new String[1];
        check(MarshintineRiftcraft.recallTo(1, why) == null && why[0].contains("VOID HEART"), "without a heart, another world's anchor is out of reach");
        double[] to = MarshintineRiftcraft.recallTo(1, why, true);
        check(to != null && to.length == 4 && (int) to[3] == 0 && to[1] == 71.0, "with one, the recall crosses to the anchor's world");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("veil.switchDimension((int) to[3])") && app.contains("MarshintineVoidRifts.wardenSlain()"), "the game switches worlds for it, and tells the rifts when the Warden dies");

        // ---- saving ----
        MarshintineVoidRifts.load(new int[]{5, 1});
        int[] s = MarshintineVoidRifts.save();
        check(s[0] == 5 && s[1] == 1, "the rift count and the fallen Warden are saved");
        Path dir = Files.createTempDirectory("v181");
        var wd = new MarshintinePlayerData.World(); wd.rifts = new int[]{7, 1};
        MarshintinePlayerData.writeWorld(dir, wd);
        var back = MarshintinePlayerData.readWorld(dir);
        check(back != null && back.rifts != null && back.rifts[0] == 7 && back.rifts[1] == 1, "through a real world.dat (RIFT tag)");
        MarshintineVoidRifts.resetRealm();
        check(MarshintineVoidRifts.closed() == 0 && !MarshintineVoidRifts.wardenDown(), "a brand-new realm starts from nothing");

        System.out.println(fails == 0 ? "ALL " + n + " V0181 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
