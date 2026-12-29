package xyz.etworks.marshintine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;

/** v0.1.213 Metalwork and doors at full detail. */
public class V01213MetalworkTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] args) throws Exception {
        BufferedImage im = ImageIO.read(new File(Files.exists(Paths.get("textures/terrain_atlas.png")) ? "textures/terrain_atlas.png" : "../atlas/terrain_atlas.png"));
        int w = im.getWidth(), h = im.getHeight(); int[] px = new int[w * h]; im.getRGB(0, 0, w, h, px, 0, w);
        int[] before = px.clone();
        int[] ext = MarshintineAtlasExt.extendTerrain(px, w, h);
        int cell = w / 16;
        check("38 faces remastered", MarshintineHdArt2.FACES.length == 38);
        int full = 0, sameShape = 0;
        for (int[] f : MarshintineHdArt2.FACES) {
            int[] t = MarshintineAtlasExt.tile(f[0]);
            if (!MarshintineHdTiles.blocky(ext, w, t[0] * cell, t[1] * cell, cell, cell / 16)) full++;
            /* the design stays: where the 16-pixel picture was clear, the remaster is clear too (at each 4x4 centre) */
            int solid16 = 0, solid64 = 0;   /* the design stays: as much of the face is solid as before (Scale2x only rounds corners and joins diagonals) */
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((ext[(t[1] * cell + y * 4) * w + t[0] * cell + x * 4] >>> 24) != 0) solid16++;
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if ((ext[(t[1] * cell + y) * w + t[0] * cell + x] >>> 24) != 0) solid64++;
            double ratio = solid64 / (16.0 * Math.max(1, solid16));
            if (ratio > 0.85 && ratio < 1.15) sameShape++; else System.out.println("tile " + f[0] + " coverage " + ratio);
        }
        check("none is left as a blown-up 16-pixel picture", full == MarshintineHdArt2.FACES.length);
        check("every one keeps its own design (as much of it solid as before)", sameShape == MarshintineHdArt2.FACES.length);
        int[] up = new int[256]; for (int i = 0; i < 256; i++) up[i] = (i % 16) >= 4 && (i % 16) < 8 ? 0xFF8A6A4A : 0;
        int[] bar = MarshintineHdArt2.remaster(up, MarshintineHdArt2.IRON, 0, 1);
        int left = bar[30 * 64 + 16], mid = bar[30 * 64 + 23], right = bar[30 * 64 + 31];
        check("a bar is lit on its left edge and shaded on its right", (left & 255) > (mid & 255) && (right & 255) < (mid & 255));
        check("the gap between bars stays clear", (bar[30 * 64 + 40] >>> 24) == 0);
        int[] cop = MarshintineHdArt2.remaster(up, MarshintineHdArt2.COPPER, 3, 1); int green = 0;
        for (int c : cop) if ((c >>> 24) != 0 && ((c >> 8) & 255) > ((c >> 16) & 255) + 20) green++;
        check("verdigris gathers on weathered copper", green > 10);
        check("the user's own grass, dirt and log faces are untouched", same(before, ext, w, 0, 0) && same(before, ext, w, 3, 0) && same(before, ext, w, 2, 0) && same(before, ext, w, 4, 1) && same(before, ext, w, 5, 1));
        check("it runs last, after the other full-detail repaints", Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineHdArt.java")).contains("MarshintineHdArt2.paintTerrain(sheet, w, cell);   /* v0.1.213"));
        System.out.println("V01213MetalworkTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01213 METALWORK CHECKS PASSED");
    }
    static boolean same(int[] a, int[] b, int w, int tx, int ty) {
        int cell = w / 16;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int i = (ty * cell + y) * w + tx * cell + x; if (a[i] != b[i]) return false; }
        return true;
    }
}
