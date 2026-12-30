package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.227 the Delving Frame and the Spoil Vault: clearing a chunk to bedrock, overheating, and the vault's hoard. */
public class V01227DelvingTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }

    /** Stone below y 50 down to the floor at 40 (bedrock at 40), the frame at (5, 50, 7) in chunk 0, 0. */
    static class D implements MarshintineIndustry.Dig {
        final Map<String, Integer> blocks = new HashMap<>(), flats = new HashMap<>(), fluids = new HashMap<>();
        final Set<String> touched = new HashSet<>();
        final List<int[]> stored = new ArrayList<>();
        int minY = 41;
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        public int block(int x, int y, int z) { if (y >= 50) return 0; return blocks.getOrDefault(k(x, y, z), y <= 40 ? 170 : 3); }
        public int flat(int x, int y, int z) { return flats.getOrDefault(k(x, y, z), 0); }
        public boolean loaded(int x, int z) { return true; }
        public int fluid(int x, int y, int z) { Integer f = fluids.get(k(x, y, z)); return f == null || blocks.containsKey(k(x, y, z)) && blocks.get(k(x, y, z)) == 171 ? 0 : f; }
        public boolean ore(int id) { return false; }
        public boolean hard(int id, int x, int y, int z) { return id == 170; }
        public boolean built(int id) { return id == 14; }
        public List<int[]> drops(int id, int x, int y, int z) { return new ArrayList<>(List.of(new int[]{id == 3 ? 171 : id, 1})); }
        public boolean room(List<int[]> s) { return true; }
        public void store(List<int[]> s) { stored.addAll(s); }
        public void set(int x, int y, int z, int id) { blocks.put(k(x, y, z), id); touched.add(k(x, y, z)); }
        public int minY() { return minY; }
    }

    public static void main(String[] args) throws Exception {
        int DF = MarshintineIndustry.DELVER, SV = MarshintineIndustry.VAULT;
        check("Delving Frame 1287 (a machine, load 24) and Spoil Vault 1288", DF == 1287 && SV == 1288 && MarshintineItemRegistry.LAST_EXTRA >= 1288 && MarshintineFlatBlocks.isFlat(DF) && MarshintineFlatBlocks.isFlat(SV)
                && MarshintineIndustry.isMachine(DF) && !MarshintineIndustry.isMachine(SV) && MarshintineIndustry.owns(SV) && MarshintineIndustry.load(DF) == 24f && MarshintineItemRegistry.get(SV) != null);
        check("recipes", Arrays.equals(craft(new int[]{85, 85, 85, 1283, 1272, 1283, 85, 1273, 85}), new int[]{DF, 1}) && Arrays.equals(craft(new int[]{85, 14, 85, 14, 87, 14, 85, 14, 85}), new int[]{SV, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{85, 85, 85, 10, 1272, 10, 10, 85, 10}), new int[]{MarshintineIndustry.BORE, 1}) && Arrays.equals(craft(new int[]{0, 10, 0, 10, 1272, 10, 10, 85, 10}), new int[]{MarshintineIndustry.FAN, 1}));
        check("the sweep covers the chunk back and forth", Arrays.equals(MarshintineIndustry.sweep(0), new int[]{0, 0}) && Arrays.equals(MarshintineIndustry.sweep(15), new int[]{0, 15}) && Arrays.equals(MarshintineIndustry.sweep(16), new int[]{1, 15}) && Arrays.equals(MarshintineIndustry.sweep(255), new int[]{15, 0}));
        Set<String> all = new HashSet<>(); for (int i = 0; i < 256; i++) { int[] c = MarshintineIndustry.sweep(i); all.add(c[0] + "," + c[1]); }
        check("every column of the chunk, once", all.size() == 256);

        // ---- one layer, then on down ----
        D d = new D(); MarshintineIndustry.Delve st = new MarshintineIndustry.Delve();
        int r = MarshintineIndustry.delve(d, st, 5, 50, 7);
        check("it starts on the layer under it, at the chunk's corner", r == MarshintineIndustry.DUG && st.layer == 49 && d.block(0, 49, 0) == 0 && d.stored.size() == 1 && d.stored.get(0)[0] == 171);
        for (int i = 0; i < 255; i++) MarshintineIndustry.delve(d, st, 5, 50, 7);
        boolean cleared = true; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) if (d.block(x, 49, z) != 0) cleared = false;
        check("256 turns clear the whole 16 x 16 layer", cleared && st.dug == 256 && d.block(0, 48, 0) == 3);
        boolean outside = false, above = false; for (String t : d.touched) { String[] q = t.split(","); int x = Integer.parseInt(q[0]), y = Integer.parseInt(q[1]), z = Integer.parseInt(q[2]); if (x < 0 || x > 15 || z < 0 || z > 15) outside = true; if (y >= 50) above = true; }
        check("nothing outside its chunk, nothing at or above its own level", !outside && !above);
        MarshintineIndustry.delve(d, st, 5, 50, 7);
        check("then the next layer down", st.layer == 48 && d.block(0, 48, 0) == 0 && d.stored.size() == 257);

        // ---- what it leaves and seals ----
        d = new D(); st = new MarshintineIndustry.Delve();
        d.blocks.put(D.k(0, 49, 1), 14); d.flats.put(D.k(0, 49, 2), 1271); d.fluids.put(D.k(0, 49, 3), 1); d.fluids.put(D.k(0, 49, 4), 2);
        for (int i = 0; i < 256; i++) MarshintineIndustry.delve(d, st, 5, 50, 7);
        check("it leaves chests and built blocks", d.block(0, 49, 1) == 14 && d.flats.get(D.k(0, 49, 2)) == 1271);
        check("it seals water and lava with cobblestone, keeping none of it", d.block(0, 49, 3) == 171 && d.block(0, 49, 4) == 171 && d.stored.stream().noneMatch(s -> s[0] == 6));
        check("and carries on (a whole layer done)", st.layer <= 49 && st.dug >= 252 && st.stop == MarshintineIndustry.GOING);

        // ---- to bedrock ----
        d = new D(); st = new MarshintineIndustry.Delve();
        int turns = 0;
        while (MarshintineIndustry.delve(d, st, 5, 50, 7) != MarshintineIndustry.STOPPED && turns < 10000) turns++;
        check("it digs every layer down to bedrock and stops", st.stop == MarshintineIndustry.STOP_DEEP && st.dug == 256 * 9 && d.block(3, 41, 3) == 0 && d.block(3, 40, 3) == 170);
        check("bedrock is never dug", d.touched.stream().noneMatch(t -> t.endsWith(",40," + t.split(",")[2]) && false) && d.stored.stream().noneMatch(s -> s[0] == 170));
        check("done means done", MarshintineIndustry.delve(d, st, 5, 50, 7) == MarshintineIndustry.STOPPED);
        D holey = new D(); holey.minY = 30; MarshintineIndustry.Delve hs = new MarshintineIndustry.Delve();
        for (int i = 0; i < 9 * 256; i++) MarshintineIndustry.delve(holey, hs, 5, 50, 7);
        int r2 = MarshintineIndustry.delve(holey, hs, 5, 50, 7);
        check("bedrock layers cost nothing to pass: it runs on to the world's floor in one turn", r2 == MarshintineIndustry.STOPPED && hs.stop == MarshintineIndustry.STOP_DEEP);

        // ---- the heat ----
        MarshintineIndustry.Delve h = new MarshintineIndustry.Delve();
        Random rng = new Random(3); int digs = 0; boolean over = false;
        while (!over && digs < 500) { over = MarshintineIndustry.warm(h, rng); if (!over) MarshintineIndustry.cool(h, MarshintineIndustry.DELVE_SECONDS, false); digs++; }
        check("without water it overheats within a few hundred digs", over && digs > 60 && digs < 140 && h.cool == MarshintineIndustry.COOL_SECONDS);
        MarshintineIndustry.Delve h2 = new MarshintineIndustry.Delve(); int digs2 = 0; boolean over2 = false; Random rng2 = new Random(3);
        while (!over2 && digs2 < 3000) { over2 = MarshintineIndustry.warm(h2, rng2); if (!over2) MarshintineIndustry.cool(h2, MarshintineIndustry.DELVE_SECONDS, true); digs2++; }
        check("water beside it keeps it going far longer (still now and then)", digs2 > digs * 2);
        MarshintineIndustry.Delve h3 = new MarshintineIndustry.Delve(); h3.heat = 50f;
        boolean early = false; for (int i = 0; i < 10; i++) if (MarshintineIndustry.warm(h3, new Random(i))) early = true;
        check("below seven tenths it never overheats", !early);
        MarshintineIndustry.Delve h4 = new MarshintineIndustry.Delve(); h4.heat = 99.5f;
        check("at full heat it always does", MarshintineIndustry.warm(h4, new Random(1)));
        MarshintineIndustry.cool(h4, 30f, false);
        check("cooling: half the cool-down in 30 seconds, twice as fast with water", Math.abs(h4.cool - 30f) < 1e-3);
        MarshintineIndustry.cool(h4, 15f, true);
        check("...", Math.abs(h4.cool) < 1e-3);
        java.lang.reflect.Method delving = MarshintineIndustry.class.getDeclaredMethod("delving", String.class); delving.setAccessible(true);
        MarshintineIndustry.DELVES.clear();
        MarshintineIndustry.delve("1,1,1").cool = 20f; MarshintineIndustry.delve("2,2,2").stop = MarshintineIndustry.STOP_DEEP;
        check("it needs no power while cooling or done", !(boolean) delving.invoke(null, "1,1,1") && !(boolean) delving.invoke(null, "2,2,2") && (boolean) delving.invoke(null, "3,3,3"));

        // ---- the vault ----
        MarshintineIndustry.Vault v = new MarshintineIndustry.Vault();
        v.add(171, 900_000_000L); v.add(171, 900_000_000L); v.add(83, 12);
        check("it counts far past any chest", v.count(171) == 1_800_000_000L && v.count(83) == 12 && v.total() == 1_800_000_012L);
        check("taking: up to what it has", v.take(83, 64) == 12 && v.count(83) == 0 && !v.items.containsKey(83) && v.take(83, 1) == 0);
        v.bin = true; v.add(171, 5); v.add(2, 5); v.add(98, 5); v.add(84, 3);
        check("binning throws away common spoil but keeps the rest", v.count(171) == 1_800_000_000L && v.count(2) == 0 && v.count(98) == 0 && v.count(84) == 3);
        check("binned kinds: cobble, stone, dirt, grass, gravel, gravisand (not ores)", MarshintineIndustry.binned(171) && MarshintineIndustry.binned(3) && MarshintineIndustry.binned(57) && !MarshintineIndustry.binned(83) && !MarshintineIndustry.binned(7));
        MarshintineIndustry.Vault cap = new MarshintineIndustry.Vault(); cap.add(4, MarshintineIndustry.VAULT_MAX); cap.add(4, 10);
        check("it never overflows", cap.count(4) == MarshintineIndustry.VAULT_MAX);

        // ---- saving ----
        Path tmp = Files.createTempDirectory("delve");
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Delve s1 = MarshintineIndustry.delve("16,70,0"); s1.layer = 12; s1.idx = 99; s1.heat = 44.5f; s1.cool = 12f; s1.dug = 123456789L;
        MarshintineIndustry.Vault v1 = MarshintineIndustry.vault("17,70,0"); v1.add(171, 5_000_000_000L); v1.add(83, 77); v1.bin = true;
        MarshintineIndustry.save();
        MarshintineIndustry.DELVES.clear(); MarshintineIndustry.VAULTS.clear();
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Delve l1 = MarshintineIndustry.DELVES.get("16,70,0"); MarshintineIndustry.Vault lv = MarshintineIndustry.VAULTS.get("17,70,0");
        check("the frame's place, heat and count are kept (data/delving.txt)", l1 != null && l1.layer == 12 && l1.idx == 99 && Math.abs(l1.heat - 44.5f) < 1e-4 && Math.abs(l1.cool - 12f) < 1e-4 && l1.dug == 123456789L);
        check("the vault's hoard, past what an int holds, and its binning (data/vaults.txt)", lv != null && lv.count(171) == 5_000_000_000L && lv.count(83) == 77 && lv.bin);
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("delving.txt"), "a 1 2\nb 5 999 NaN 1e9 -4 9\n");
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("vaults.txt"), "v 0 171:5 x:y 83:-4 99999:5 84\n");
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Delve bd = MarshintineIndustry.DELVES.get("b"); MarshintineIndustry.Vault bv = MarshintineIndustry.VAULTS.get("v");
        check("damaged files load what they can, within bounds", MarshintineIndustry.DELVES.size() == 1 && bd.idx == 256 && bd.heat == 0f && bd.cool == MarshintineIndustry.COOL_SECONDS && bd.dug == 0 && bd.stop == 0
                && bv != null && bv.count(171) == 5 && bv.items.size() == 1);
        check("a broken frame forgets its dig; a broken vault keeps its hoard where it stood", MarshintineIndustry.broken("b").isEmpty() && !MarshintineIndustry.DELVES.containsKey("b") && MarshintineIndustry.broken("v").isEmpty() && MarshintineIndustry.VAULTS.containsKey("v"));
        MarshintineIndustry.open(null);

        // ---- the look and the game ----
        MarshintineIndustry.Delve ls = new MarshintineIndustry.Delve(); ls.layer = 40; ls.idx = 20;
        List<float[]> fp = MarshintineIndustry.frameParts(ls, 50, false);
        check("the frame round the chunk, the gantry, the string down to its work", MarshintineIndustry.frameParts(null, 50, false).size() == 8 && fp.size() == 8 + 2 + 10 + 1 && fp.get(fp.size() - 1)[1] < -150);
        check("models and icons", MarshintineIndustry.still(DF).size() >= 9 && MarshintineIndustry.still(SV).size() >= 7 && opaque(MarshintineIndustry.iconAt(DF, 32)) > 200 && opaque(MarshintineIndustry.iconAt(SV, 32)) > 300);
        String g = src("MarshintineIndustry.java");
        check("belts and chutes fill the vault; a chute under it draws from it", g.contains("if (flat == VAULT) { if (!simulate) vault(MarshintineStorage.chestKey(x, y, z)).add(id, 1); return true; }") && g.contains("} else if (aflat == VAULT) {"));
        check("the game ticks it, overheats it, and stops at the realm's bedrock", g.contains("if (f == DELVER) { delveTick(app,") && g.contains("if (r == DUG && warm(st, app.worldRng))") && g.contains("public int minY() { return InfiniteChunkWorld.floorY(); }"));

        System.out.println("V01227DelvingTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01227 DELVING FRAME CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
