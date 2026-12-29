package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.206 Polish: smoothed 16-pixel faces, softer synthesized sounds, lava that makes new sources. */
public class V01206PolishTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        int w = 1024, cell = 64, h = 128;   /* 16 x 2 faces of 64 */
        int[] px = new int[w * h];
        Random r = new Random(5);
        int[] small = new int[256];
        for (int i = 0; i < 256; i++) small[i] = (i % 5 == 0) ? 0 : 0xFF000000 | ((i * 37) & 0xFF) << 16 | ((i * 11) & 0xFF) << 8 | 90;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) px[y * w + x] = small[(y / 4) * 16 + x / 4];                 /* face 0: a 16-pixel picture blown up */
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) px[y * w + cell + x] = 0xFF000000 | r.nextInt(0xFFFFFF);      /* face 1: real detail */
        int[] before = px.clone();
        GameOptions.hdTiles = true;
        int n = MarshintineHdTiles.enhance(px, w, h);
        check("only the blocky face is redrawn (empty faces are skipped)", n == 1);
        boolean detailKept = true; for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) detailKept &= px[y * w + cell + x] == before[y * w + cell + x];
        check("a face with real detail is left exactly as it was", detailKept);
        boolean changed = false, alphaKept = true;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) { int a = px[y * w + x], b = before[y * w + x]; if (a != b) changed = true; if (((a >>> 24) == 0) != ((MarshintineHdTiles.scale2x(MarshintineHdTiles.scale2x(small, 16), 32)[y * 64 + x] >>> 24) == 0)) alphaKept = false; }
        check("the blocky face is redrawn", changed);
        check("see-through pixels follow the smoothed shape, never grain", alphaKept);
        int[] up = MarshintineHdTiles.scale2x(small, 16);
        Set<Integer> cols = new HashSet<>(); for (int c : small) cols.add(c);
        boolean noNew = true; for (int c : up) noNew &= cols.contains(c);
        check("Scale2x adds no new colours", noNew && up.length == 1024);
        int[] diag = new int[16]; for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) diag[y * 4 + x] = x >= y ? 1 : 2;
        int[] d2 = MarshintineHdTiles.scale2x(diag, 4);
        check("Scale2x smooths a diagonal step", d2[1 * 8 + 0] == 2 || d2[0 * 8 + 1] == 1);
        check("a blocky face is recognised and a detailed one is not", MarshintineHdTiles.blocky(before, w, 0, 0, cell, 4) && !MarshintineHdTiles.blocky(before, w, cell, 0, cell, 4));
        int g = MarshintineHdTiles.grain(0xFF808080, 3, 7);
        check("the grain is gentle", Math.abs(((g >> 16) & 255) - 128) <= 8 && (g >>> 24) == 255 && MarshintineHdTiles.grain(0x00123456, 3, 7) == 0x00123456);
        GameOptions.hdTiles = false;
        int[] px2 = before.clone();
        check("video.hdTiles=false leaves the sheet alone", MarshintineHdTiles.enhance(px2, w, h) == 0 && Arrays.equals(px2, before));
        GameOptions.hdTiles = true;
        check("the option is saved", src("GameOptions.java").contains("p.setProperty(\"video.hdTiles\""));
        check("the game smooths its terrain sheet before resource packs", src("MarshintineGameApp.java").contains("MarshintineHdTiles.enhance(pixels, w, h);   /* v0.1.206 the 16-pixel faces smoothed to match the rest */ MarshintineArtPack.applyTerrain"));
        String se = src("SoundEngine.java");
        check("synthesized sounds are filtered and softly limited", se.contains("n1 += na * ((RNG.nextDouble() * 2.0 - 1.0) - n1); n2 += na * (n1 - n2);") && se.contains("buf[i] = (float) Math.tanh(raw[i]);   /* v0.1.206"));
        check("lava makes new sources like water", src("MarshintineFluidEngine.java").contains("if (sources >= 2 && supported) desired = SOURCE;"));
        System.out.println("V01206PolishTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01206 POLISH CHECKS PASSED");
    }
}
