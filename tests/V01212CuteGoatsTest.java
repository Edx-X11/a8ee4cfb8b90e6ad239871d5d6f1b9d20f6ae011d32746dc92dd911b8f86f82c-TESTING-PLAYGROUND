package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.212 Cute goats: stylised, with painted faces. */
public class V01212CuteGoatsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int r(int c) { return (c >> 16) & 255; } static int g(int c) { return (c >> 8) & 255; } static int b(int c) { return c & 255; }

    public static void main(String[] args) throws Exception {
        check("goats stay sheep-sized", MarshintineGoats.SIZE >= 1.4f);
        check("six face tiles after the locks, painted with the rest", MarshintineGoats.G_FACE_WHITE == 226 && MarshintineGoats.G_SIDE_BROWN == 231 && MarshintineGoats.M2_LAST == 231);
        for (int t = 226; t <= 228; t++) {
            int eye = MarshintineGoats.texel(t, 3, 7, 0.5), shine = MarshintineGoats.texel(t, 3, 6, 0.5), eye2 = MarshintineGoats.texel(t, 12, 7, 0.5);
            check("face " + t + ": two big dark eyes with a shine", r(eye) < 50 && r(eye2) < 50 && r(shine) > 240 && g(shine) > 240);
            int cheek = MarshintineGoats.texel(t, 2, 10, 0.5);
            check("face " + t + ": rosy cheeks", r(cheek) > g(cheek) + 30);
        }
        int side = MarshintineGoats.texel(MarshintineGoats.G_SIDE_WHITE, 7, 7, 0.5);
        check("the side of the head has an eye too", r(side) < 50);
        int nose = MarshintineGoats.texel(MarshintineGoats.G_NOSE, 7, 4, 0.5), nostril = MarshintineGoats.texel(MarshintineGoats.G_NOSE, 5, 5, 0.5), smile = MarshintineGoats.texel(MarshintineGoats.G_NOSE, 7, 11, 0.5);
        check("a pink nose, nostrils and a smile", r(nose) > 220 && g(nose) < 180 && r(nostril) < 140 && r(smile) < 150);
        int w = MarshintineGoats.texel(MarshintineGoats.G_WHITE, 5, 5, 0.5), bk = MarshintineGoats.texel(MarshintineGoats.G_BLACK, 5, 5, 0.5), br = MarshintineGoats.texel(MarshintineGoats.G_BROWN, 5, 5, 0.5);
        check("clean coats: bright white, soft black, warm brown", r(w) > 220 && r(bk) < 70 && r(br) > g(br) + 30);
        int lo = 255, hi = 0; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int c = r(MarshintineGoats.texel(MarshintineGoats.G_WHITE, x, y, 0.5)); lo = Math.min(lo, c); hi = Math.max(hi, c); }
        check("a white coat is clean, not speckled (soft shading only)", hi - lo < 40);
        String src = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGoats.java"));
        check("the head wears its painted face", src.contains("MarshintinePassiveMobs.boxT(-0.12f, -0.1f, -0.2f, 0.12f, 0.12f, 0.02f, fore, fore, face, fore, side);"));
        check("kids are all head, without horns", src.contains("if (m.baby) glScalef(1.3f, 1.3f, 1.3f);") && src.contains("if (m.baby) continue;"));
        System.out.println("V01212CuteGoatsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01212 CUTE GOATS CHECKS PASSED");
    }
}
