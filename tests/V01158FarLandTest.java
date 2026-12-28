package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.158 Far Land: detail levels, real colours, the land you have seen (captured, saved, used), columns with sides. */
public class V01158FarLandTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        // ---- detail ----
        check("HIGH goes down to single blocks near", MarshintineFarTerrain.step(100, 2) == 1 && MarshintineFarTerrain.step(500, 2) == 2 && MarshintineFarTerrain.step(2000, 2) == 8);
        check("MEDIUM starts at single blocks (v0.1.159)", MarshintineFarTerrain.step(100, 1) == 1 && MarshintineFarTerrain.step(300, 1) == 2 && MarshintineFarTerrain.step(600, 1) == 4);
        check("LOW is the light one", MarshintineFarTerrain.step(100, 0) == 2 && MarshintineFarTerrain.step(2000, 0) == 16);
        check("three detail names", MarshintineFarTerrain.DETAIL_NAMES.length == 3);
        int fd = GameOptions.farDetail;
        check("MEDIUM by default", fd == 1);

        // ---- colours ----
        MarshintineFarTerrain.fillColours((id, face) -> id == 1 && face == 0 ? 0x808080 : id == 5 ? 0x606060 : id == 3 ? 0x777777 : 0x445566);
        check("colours come from the textures", MarshintineFarTerrain.coloursReady && MarshintineFarTerrain.TOP[3] == 0x777777);
        int t = MarshintineFarTerrain.tint(0x808080, 0.5f, 1f, 0.25f);
        check("grass is tinted like the near land", (t >> 16 & 255) == 64 && (t >> 8 & 255) == 128 && (t & 255) == 32);
        check("a tree crown is likelier in woods than on moors", MarshintineFarTerrain.treeChance(10) > MarshintineFarTerrain.treeChance(50) && MarshintineFarTerrain.treeChance(999) == 0f);

        // ---- the land you have seen ----
        Path dir = Files.createTempDirectory("farlod");
        MarshintineFarTerrain.open(dir);
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(3, -2);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { for (int y = 60; y <= 70; y++) c.set(x, y, z, (byte) 3); c.set(x, 71, z, (byte) 1); }
        c.set(5, 72, 5, (byte) 9);                                  // a flower: seen through
        for (int y = 72; y <= 90; y++) c.set(9, y, 9, (byte) 3);    // a tower
        c.set(2, 72, 2, (byte) 5);                                  // leaves
        MarshintineFarTerrain.capture(c);
        int[] flat = MarshintineFarTerrain.captured(3 * 16 + 5, -2 * 16 + 5, 1);
        check("a seen column gives its real top", flat != null && flat[0] == 72 && flat[1] == 1);
        check("flowers are seen through", flat != null && flat[1] != 9);
        int[] tower = MarshintineFarTerrain.captured(3 * 16 + 8, -2 * 16 + 8, 2);
        check("a coarse cell keeps its tallest column", tower != null && tower[0] == 91 && tower[1] == 3);
        int[] leaf = MarshintineFarTerrain.captured(3 * 16 + 2, -2 * 16 + 2, 1);
        check("leaves count as the top", leaf != null && leaf[1] == 5);
        check("unseen land is left to the generator", MarshintineFarTerrain.captured(5000, 5000, 4) == null);
        check("a seen chunk marks its tiles for rebuilding", !MarshintineFarTerrain.STALE.isEmpty());
        MarshintineFarTerrain.save();
        boolean file = Files.isRegularFile(MarshintineRealmLayout.dataDir(dir).resolve("far_lod").resolve("r.0.-1.lod"));
        check("the far land is saved with the realm", file);
        check("no temp file is left behind", !Files.exists(MarshintineRealmLayout.dataDir(dir).resolve("far_lod").resolve("r.0.-1.lod.tmp")));
        MarshintineFarTerrain.open(null);
        check("closing forgets it", MarshintineFarTerrain.captured(3 * 16 + 5, -2 * 16 + 5, 1) == null);
        MarshintineFarTerrain.open(dir);
        MarshintineFarTerrain.loadRegions(3 * 16, -2 * 16, 3 * 16 + 15, -2 * 16 + 15);
        int[] back = MarshintineFarTerrain.captured(3 * 16 + 8, -2 * 16 + 8, 2);
        check("coming back, it is read from disk", back != null && back[0] == 91);

        // ---- tiles use it ----
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        MarshintineFarTerrain.Tile tile = MarshintineFarTerrain.make(20261227L, 0, -1, 2, s);
        int k = tile.at((3 * 16 + 8) / 2, (-2 * 16 + 8 + 256) / 2);
        check("a far tile shows the real tower", tile.h[k] == 91);
        boolean sides = false;
        for (int v : tile.side) if (v != 0) { sides = true; break; }
        check("columns have side colours", sides);
        MarshintineFarTerrain.open(null);

        System.out.println(fail == 0 ? "ALL " + pass + " FAR LAND CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
