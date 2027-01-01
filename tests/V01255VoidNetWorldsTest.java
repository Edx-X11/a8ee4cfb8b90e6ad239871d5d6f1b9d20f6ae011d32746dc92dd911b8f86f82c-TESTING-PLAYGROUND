package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.255 the Void Storage Network keeps each world's parts apart. */
public class V01255VoidNetWorldsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    public static void main(String[] args) throws Exception {
        int dimKeep = MarshintineStorage.dimension; MarshintineVoidNet.State keep = MarshintineVoidNet.state;
        try {
            MarshintineVoidNet.state = new MarshintineVoidNet.State();
            MarshintineStorage.dimension = 0;
            check("in the Highlands a part's key is plain, as before", MarshintineVoidNet.key(3, 4, 5).equals("3,4,5"));
            MarshintineStorage.dimension = 2;
            check("in another world it carries the world, like a chest's", MarshintineVoidNet.key(3, 4, 5).equals("d2:3,4,5"));
            check("and its place reads back", java.util.Arrays.equals(MarshintineVoidNet.unkey("d2:3,4,5"), new int[]{3, 4, 5}) && java.util.Arrays.equals(MarshintineVoidNet.unkey("-7,60,9"), new int[]{-7, 60, 9}));
            MarshintineVoidNet.Drive high = new MarshintineVoidNet.Drive(); high.items.put(86, 9L);
            MarshintineVoidNet.state.drives.put("3,4,5", high);
            check("a Highland drive isn't the Veil drive at the same x,y,z (a new save)", !MarshintineVoidNet.key(3, 4, 5).equals("3,4,5") && MarshintineVoidNet.state.drives.get("3,4,5") == high
                    && !MarshintineVoidNet.state.drives.containsKey("d2:3,4,5"));
            MarshintineVoidNet.state = new MarshintineVoidNet.State(); MarshintineVoidNet.state.legacy = true;
            MarshintineVoidNet.Drive old = new MarshintineVoidNet.Drive(); old.items.put(86, 4L);
            MarshintineVoidNet.state.drives.put("3,4,5", old); MarshintineVoidNet.state.buses.put("3,4,6", 0);
            check("in a realm saved before, a Veil part takes over the plain record at its place", MarshintineVoidNet.key(3, 4, 5).equals("d2:3,4,5") && MarshintineVoidNet.state.drives.get("d2:3,4,5") == old
                    && !MarshintineVoidNet.state.drives.containsKey("3,4,5"));
            check("buses too", MarshintineVoidNet.key(3, 4, 6).equals("d2:3,4,6") && MarshintineVoidNet.state.buses.containsKey("d2:3,4,6") && !MarshintineVoidNet.state.buses.containsKey("3,4,6"));
            Path dir = Files.createTempDirectory("v01255"), f = dir.resolve("voidnet.dat");
            MarshintineVoidNet.save(f, MarshintineVoidNet.state);
            MarshintineVoidNet.State r = MarshintineVoidNet.load(f);
            check("saved as version 2: no longer a legacy file, keys kept", !r.legacy && r.drives.get("d2:3,4,5") != null && r.drives.get("d2:3,4,5").items.get(86) == 4L && r.buses.containsKey("d2:3,4,6"));
            byte[] b = Files.readAllBytes(f); b[7] = 1; Files.write(f, b);
            check("a version 1 file loads as legacy", MarshintineVoidNet.load(f).legacy);
            MarshintineStorage.dimension = 0;
            MarshintineVoidNet.state = new MarshintineVoidNet.State(); MarshintineVoidNet.state.legacy = true; MarshintineVoidNet.state.drives.put("8,8,8", old);
            check("in the Highlands a legacy plain record stays where it is", MarshintineVoidNet.key(8, 8, 8).equals("8,8,8") && MarshintineVoidNet.state.drives.get("8,8,8") == old);
            String src = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineVoidNet.java"));
            check("buses work only in their own world", src.contains("if (kd != MarshintineStorage.dimension && !(kd == 0 && state.legacy)) continue;"));
            check("the maintenance rules are still there", src.contains("if ((id & 0xFF) != STONE_HOST) return;") && src.contains("if (held != null && held.used() > 0) return;"));
        } finally { MarshintineStorage.dimension = dimKeep; MarshintineVoidNet.state = keep; }
        System.out.println("V01255VoidNetWorldsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01255 VOID NET WORLDS CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
