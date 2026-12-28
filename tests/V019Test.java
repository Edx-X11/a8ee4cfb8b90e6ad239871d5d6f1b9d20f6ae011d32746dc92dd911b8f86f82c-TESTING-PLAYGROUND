package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Alpha v0.1.9 checks: standing-stone portals, the Misty Veil, the bosses, alchemy and saves. */
public class V019Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        registry(); portals(); veil(); bosses(); alchemy(); saves();
        System.out.println(fails == 0 ? "ALL V019 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void registry() {
        check(Integer.parseInt(MarshintineVersion.NUMBER.substring(4)) >= 9, "version is Alpha 0.1.9 or later");
        check(MarshintineItemRegistry.get(255) != null && MarshintineItemRegistry.get(255).key.equals("slate_megalith") && MarshintineItemRegistry.MAX_ID == 255, "block 255 (the last block id) is the standing stone");
        String[] keys = {"runestone_block", "alchemy_cauldron", "master_runestone_cairn", "master_runestone_loch", "jellyfish_biolume", "venom_gland", "glass_vial",
                "potion_night_vision", "potion_water_breathing", "potion_swiftness", "potion_healing", "potion_poison_resistance", "potion_frost_walker",
                "splash_night_vision", "splash_water_breathing", "splash_swiftness", "splash_healing", "splash_poison_resistance", "splash_frost_walker"};
        boolean ok = true, icons = true;
        for (int i = 0; i < keys.length; i++) { var d = MarshintineItemRegistry.get(294 + i); ok &= d != null && d.key.equals(keys[i]); icons &= MarshintineItemIcons.icon16(294 + i) != null; }
        check(ok && MarshintineItemRegistry.LAST_EXTRA >= 312, "items 294..312 are the v0.1.9 items");
        check(icons, "each has an icon");
        check(Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{3, 3, 3, 3, 197, 3, 3, 3, 3}, 3, 3), new int[]{294, 1}) && Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{3, 195, 3, 195, 3, 195, 3, 195, 3}, 3, 3), new int[]{255, 4}),
                "runestone blocks and megaliths are craftable");
        check(Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{304, 196}, 1, 2), new int[]{310, 1}) && Arrays.equals(BetaMenuSystem.machineRecipe(new int[]{194, 0, 194, 0, 194, 0}, 2, 3), new int[]{300, 3}),
                "a potion and sulfur make a splash vial; rose glass makes vials");
        List<int[]> loot = MarshintineLootEngine.roll("marshintine:mobs/cairn_colossus", new Random(1), null), loot2 = MarshintineLootEngine.roll("marshintine:mobs/loch_leviathan", new Random(1), null);
        check(loot.stream().anyMatch(s -> s[0] == 296) && loot2.stream().anyMatch(s -> s[0] == 297), "each boss drops its Master Runestone");
    }

    static MarshintineMistyVeil.Blocks view(InfiniteChunkWorld w) {
        return new MarshintineMistyVeil.Blocks() {
            public int id(int x, int y, int z) { return w.getBlockIfLoaded(x, y, z) & 0xFF; }
            public int meta(int x, int y, int z) { return w.getMeta(x, y, z); }
        };
    }

    static void frame(InfiniteChunkWorld w, int x0, int y0, int z, int runes) {
        int n = 0;
        for (int i = -1; i <= 2; i++) for (int j = -1; j <= 3; j++) {
            boolean edge = i == -1 || i == 2 || j == -1 || j == 3;
            if (!edge) continue;
            w.setBlock(x0 + i, y0 + j, z, 255, n++ < runes ? MarshintineBlockStates.STONE_RUNESTONE : 0);
        }
    }

    static void portals() {
        InfiniteChunkWorld w = V016Test.flatWorld();
        frame(w, 2, 65, 4, 3);
        MarshintineMistyVeil.Portal p = MarshintineMistyVeil.findFrame(view(w), 0, 1, 67, 4);
        check(p != null && p.alongX && p.x == 2 && p.y == 65 && p.z == 4, "a 4x5 ring of standing stones with runestones is a portal frame");
        check(p != null && p.inside(2.5, 65.2, 4.5) && p.inside(3.5, 67.0, 4.3) && !p.inside(4.5, 65.2, 4.5), "the veil fills the 2x3 opening");
        InfiniteChunkWorld w2 = V016Test.flatWorld(); frame(w2, 2, 65, 4, 1);
        check(MarshintineMistyVeil.findFrame(view(w2), 0, 1, 67, 4) == null, "one runestone is not enough");
        InfiniteChunkWorld w3 = V016Test.flatWorld(); frame(w3, 2, 65, 4, 4); w3.setBlock(3, 66, 4, 3);
        check(MarshintineMistyVeil.findFrame(view(w3), 0, 1, 67, 4) == null, "a blocked opening doesn't light");
        InfiniteChunkWorld w4 = V016Test.flatWorld();
        for (int[] b : MarshintineMistyVeil.returnFrame(5, 66, -3, false)) w4.setBlock(b[0], b[1], b[2], b[3], b[4]);
        check(MarshintineMistyVeil.frameOk(view(w4), 5, 66, -3, false), "the return frame built on arrival is a valid frame");
    }

    static void veil() {
        long seed = 12345L;
        InfiniteChunkWorld w = new InfiniteChunkWorld();
        w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed));
        w.dimension = MarshintineMistyVeil.VEIL;
        Chunk c = w.getOrCreateChunk(2, 3);
        int top = -999; for (int y = 120; y > 40; y--) if (c.get(5, y, 5) != 0) { top = y; break; }
        check(top > 55 && top < 90, "the Misty Veil is moorland around Y 70 (" + top + ")");
        int cx = MarshintineMistyVeil.CAIRN[0], cz = MarshintineMistyVeil.CAIRN[1];
        int stones = 0;
        for (int x = cx - 16; x <= cx + 16; x++) for (int z = cz - 16; z <= cz + 16; z++) for (int y = 70; y < 80; y++) if ((w.getBlock(x, y, z) & 0xFF) == 255) stones++;
        check(stones > 30, "the Great Cairn's ring of standing stones stands at " + cx + "," + cz + " (" + stones + " stones)");
        int lx = MarshintineMistyVeil.LOCH[0], lz = MarshintineMistyVeil.LOCH[1], depth = 0;
        for (int y = MarshintineMistyVeil.GROUND; y > 0; y--) { if ((w.getBlock(lx, y, lz) & 0xFF) == 6) depth++; else if (depth > 0) break; }
        check(depth > 30, "the Abyssal Loch is deep (" + depth + " blocks of water)");
        String old = MarshintineRegionStorage.dimension;
        MarshintineRegionStorage.dimension = MarshintineMistyVeil.DIR;
        Path root = MarshintineRegionStorage.initWorldDirectories("v019test", 1L);
        MarshintineRegionStorage.dimension = old;
        check(root.toString().replace('\\', '/').endsWith("worlds/misty_veil") && Files.isDirectory(root.resolve("regions")), "Veil regions are saved under the realm's worlds/misty_veil (dimensions/misty_veil before v0.1.174)");
        try { Path realm = MarshintineRealmStorage.getRealmFolder("v019test", 1L); try (var s = Files.walk(realm)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); } } catch (Exception ignored) { }
    }

    static void bosses() {
        InfiniteChunkWorld w = V016Test.flatWorld();
        MarshintineGameApp.MobEntity col = new MarshintineGameApp.MobEntity(MarshintineBosses.COLOSSUS, 0.5, 65, 0.5);
        MarshintineBosses.EVENTS.clear(); MarshintineBosses.BOULDERS.clear();
        Random r = new Random(3);
        for (int i = 0; i < 60; i++) MarshintineBosses.steer(col, w, r, 3, 65, 0, 0.05f);
        check(MarshintineBosses.EVENTS.stream().anyMatch(e -> e[0] == 1 && e[5] == MarshintineBosses.SLAM_DAMAGE), "close up, the Colossus winds up and slams");
        MarshintineBosses.EVENTS.clear();
        col.timer = 0;
        for (int i = 0; i < 4; i++) MarshintineBosses.steer(col, w, r, 20, 65, 0, 0.05f);
        check(!MarshintineBosses.BOULDERS.isEmpty(), "at range it throws boulders");
        col.hp = 140;
        MarshintineBosses.steer(col, w, r, 20, 65, 0, 0.05f); MarshintineBosses.steer(col, w, r, 20, 65, 0, 0.05f);
        check(MarshintineBosses.EVENTS.stream().filter(e -> e[0] == 5).count() == 1, "below half health it calls its guard, once");
        MarshintineGameApp.MobEntity lev = new MarshintineGameApp.MobEntity(MarshintineBosses.LEVIATHAN, MarshintineMistyVeil.LOCH[0] + 14, 60, MarshintineMistyVeil.LOCH[1]);
        boolean wasVuln = MarshintineBosses.vulnerable(lev);
        for (int i = 0; i < 260; i++) MarshintineBosses.steer(lev, w, r, 0, 200, 0, 0.05f);
        check(wasVuln && !MarshintineBosses.vulnerable(lev), "the Leviathan dives every 12 s and can't be hurt while deep");
        MarshintineBosses.EVENTS.clear(); lev.state = 0; lev.stateTimer = 0; lev.timer = 0;
        double px = MarshintineMistyVeil.LOCH[0] + 2, pz = MarshintineMistyVeil.LOCH[1];
        lev.x = px + 1; lev.z = pz; lev.y = 68;
        MarshintineBosses.steer(lev, w, r, px, 68, pz, 0.05f);
        check(MarshintineBosses.EVENTS.stream().anyMatch(e -> e[0] == 3), "it surges at swimmers in its loch");
    }

    static void alchemy() {
        MarshintineAlchemy al = new MarshintineAlchemy();
        long k = MarshintineAlchemy.key(1, 65, 1);
        check(al.use(k, 185, true)[0].toString().contains("WATER BUCKET"), "an empty cauldron asks for water");
        Object[] r = al.use(k, MarshintineAlchemy.WATER_BUCKET, true);
        check((int) r[3] == 1 && al.cauldrons.get(k).doses == 3, "a water bucket fills it (3 doses) and you keep the bucket");
        check(al.use(k, 185, false)[0].toString().contains("COLD"), "cold water won't brew");
        r = al.use(k, 185, true);
        check((int) r[2] == 1 && al.cauldrons.get(k).effect == 0, "glow dust goes in for Night Vision");
        check(al.use(k, MarshintineAlchemy.VIAL, true)[0].toString().contains("NOT READY"), "it has to brew first");
        al.tickBrews(5, x -> true); al.tickBrews(5.1f, x -> true);
        r = al.use(k, MarshintineAlchemy.VIAL, true);
        check((int) r[1] == 301 && al.cauldrons.get(k).doses == 2, "after 10 s a vial takes a Potion of Night Vision");
        al.apply(0); al.apply(2);
        check(al.has(0) && al.has(2), "drinking gives the effect");
        al.tickEffects(181);
        check(!al.has(0) && !al.has(2), "effects wear off after 3 minutes");
        check(al.apply(3) == 8f, "healing heals at once");
        InfiniteChunkWorld w = V016Test.flatWorld();
        al.throwSplash(1, 0.5, 66, 0.5, 1, 0, 0);
        List<double[]> burst = new ArrayList<>();
        for (int i = 0; i < 100 && burst.isEmpty(); i++) burst.addAll(al.tickThrown(w, 0.05f));
        check(burst.size() == 1 && burst.get(0)[3] == 1, "a thrown splash vial bursts where it lands");
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w.setBlock(x + 10, 64, z + 10, 6);
        al.apply(5);
        int n = al.frostStep(w, 10.5, 65.0, 10.5);
        check(n > 5 && (w.getBlockIfLoaded(10, 64, 10) & 0xFF) == 156, "Frost Walker freezes the water underfoot (" + n + ")");
        al.tickFrost(w, 8.1f);
        check((w.getBlockIfLoaded(10, 64, 10) & 0xFF) == 6, "and the ice melts back after 8 s");
    }

    static void saves() throws Exception {
        Path dir = Files.createTempDirectory("v019");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.dimension = 1; w.defeated = 2; w.portals.add(new int[]{0, 5, 66, -3, 1}); w.portals.add(new int[]{1, 5, 70, -3, 1});
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(dir);
        check(back.dimension == 1 && back.defeated == 2 && back.portals.size() == 2 && back.portals.get(1)[2] == 70, "world.dat keeps the dimension, beaten bosses and lit portals (VEIL tag)");
        MarshintineSession.current = null;
        MarshintinePlayerData.Player p = new MarshintinePlayerData.Player(); p.bonuses = 3;
        MarshintinePlayerData.writePlayer(dir, p);
        check(MarshintinePlayerData.readPlayer(dir).bonuses == 3, "player.dat keeps the Master Runestone gifts (BONU tag)");
    }
}
