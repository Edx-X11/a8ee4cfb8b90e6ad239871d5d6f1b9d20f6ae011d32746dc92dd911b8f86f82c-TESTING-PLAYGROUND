package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.192 Grassy Braes: bushy leaves, the renamed land-look switches, and the option. */
public class V01192BraesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        check("the land-look switches have our own name", Files.exists(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineBraes.java")));
        int left = 0; for (Path p : Files.newDirectoryStream(Paths.get("src/main/java/xyz/etworks/marshintine"), "*.java")) if (!p.getFileName().toString().equals("OptifineVisualEngine.java") && Files.readString(p).contains("OptifineVisualEngine")) left++;   /* (an old copy left in a folder is unused) */
        check("nothing still uses it", left == 0);
        check("bushy leaves on by default", GameOptions.bushyLeaves && MarshintineBraes.bushyLeaves);
        GameOptions.bushyLeaves = false; GameOptions.apply();
        check("the option reaches the mesher's switch", !MarshintineBraes.bushyLeaves);
        GameOptions.bushyLeaves = true; GameOptions.apply();
        String mesh = src("MarshintineMeshBuilder.java"), opts = src("GameOptions.java"), set = src("MarshintineSettingsScreen.java");
        check("only the outside of a tree gets bushy", mesh.contains("MarshintineBraes.bushyLeaves && leafOutside(lx, y, lz)") && mesh.contains("private boolean leafOutside("));
        check("crossed planes of the leaf's own texture and colour", mesh.contains("private void emitBushy(") && mesh.contains("r = leafR[ci]") && mesh.contains("crossSprite(snap.baseWx + lx + 0.5f + jx"));
        check("cherry blossom stays pink, the woods keep their colours", mesh.contains("if (b == 97) { r = 0.98f;") && mesh.contains("MarshintineFlatBlocks.ownColour(flatId)) { r = g = bl = 0.92f; }"));
        check("saved and shown", opts.contains("\"fx.bushyLeaves\"") && set.contains("\"LEAVES: \"") && set.contains("\"GRASSY BRAES: \""));
        check("toggling remeshes", set.contains("GameOptions.bushyLeaves = !GameOptions.bushyLeaves; GameOptions.apply(); remeshRequested = true;"));
        System.out.println("V01192BraesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01192 BRAES CHECKS PASSED");
        System.exit(0);
    }
}
