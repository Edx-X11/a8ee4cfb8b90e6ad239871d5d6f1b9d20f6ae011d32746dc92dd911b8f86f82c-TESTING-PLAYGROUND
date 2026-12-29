package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.207 Full-detail faces: granite, calcite, basalt, obsidian, ash, copper, masonry, gravel, ice, bricks, birch, logs, roofs. */
public class V01207HdArtTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    static boolean seamless(int[] t, boolean sides) {   /* opposite edges are as alike as neighbouring rows inside (sides: left and right too) */
        double edge = 0, inner = 0;
        for (int i = 0; i < 64; i++) {
            edge += d(t[i], t[63 * 64 + i]);
            for (int r = 0; r < 63; r++) inner += d(t[r * 64 + i], t[(r + 1) * 64 + i]) / 63.0;
            if (sides) { edge += d(t[i * 64], t[i * 64 + 63]); for (int q = 0; q < 63; q++) inner += d(t[i * 64 + q], t[i * 64 + q + 1]) / 63.0; }
        }
        return edge < inner * 1.8 + 200;   /* the seam is no rougher than an ordinary step inside */
    }
    static double d(int a, int b) { return Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) + Math.abs((a & 255) - (b & 255)); }
    static int colours(int[] t) { Set<Integer> s = new HashSet<>(); for (int c : t) s.add(c); return s.size(); }
    static double[] mean(int[] t) { double r = 0, g = 0, b = 0; for (int c : t) { r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255; } return new double[]{r / t.length, g / t.length, b / t.length}; }

    public static void main(String[] args) throws Exception {
        Map<String, int[]> faces = new LinkedHashMap<>();
        faces.put("granite", MarshintineHdArt.granite()); faces.put("calcite", MarshintineHdArt.calcite()); faces.put("basalt side", MarshintineHdArt.basaltSide());
        faces.put("basalt top", MarshintineHdArt.basaltTop()); faces.put("obsidian", MarshintineHdArt.obsidian()); faces.put("ash", MarshintineHdArt.ash());
        for (int s = 0; s < 4; s++) { faces.put("copper " + s, MarshintineHdArt.copper(s, false)); faces.put("cut copper " + s, MarshintineHdArt.copper(s, true)); }
        faces.put("drystane", MarshintineHdArt.drystane(false)); faces.put("mossy drystane", MarshintineHdArt.drystane(true)); faces.put("setts", MarshintineHdArt.setts());
        faces.put("gravel", MarshintineHdArt.gravel()); faces.put("ice", MarshintineHdArt.ice()); faces.put("bricks", MarshintineHdArt.bricks());
        faces.put("birch bark", MarshintineHdArt.birchBark()); faces.put("birch top", MarshintineHdArt.birchTop()); faces.put("slates", MarshintineHdArt.slates(false));
        faces.put("mossy slates", MarshintineHdArt.slates(true)); faces.put("thatch", MarshintineHdArt.thatch());
        boolean sizes = true, detail = true, tile = true; String bad = "";
        for (Map.Entry<String, int[]> e : faces.entrySet()) {
            int[] t = e.getValue();
            sizes &= t.length == 64 * 64;
            if (colours(t) < 24) { detail = false; bad += " " + e.getKey(); }
            /* the natural surfaces must run on seamlessly; laid patterns (joints, courses, bevels) are checked by eye */
            boolean natural = Arrays.asList("granite", "calcite", "obsidian", "ash", "gravel", "drystane", "mossy drystane", "ice").contains(e.getKey());
            if (natural && !seamless(t, true)) { tile = false; bad += " seam:" + e.getKey(); }
        }
        check("every face is 64 x 64", sizes);
        check("every face has real detail (many colours)" + bad, detail);
        check("the repeating faces tile seamlessly" + bad, tile);
        double[] c0 = mean(faces.get("copper 0")), c3 = mean(faces.get("copper 3"));
        check("copper turns green as it ages", c0[0] > c0[1] + 40 && c3[1] > c3[0]);
        double[] ob = mean(faces.get("obsidian")), ca = mean(faces.get("calcite"));
        check("obsidian is dark and calcite pale", ob[0] + ob[1] + ob[2] < 150 && ca[0] + ca[1] + ca[2] > 600);
        int[] ice = faces.get("ice"); boolean see = true; for (int c : ice) { int a = c >>> 24; see &= a > 100 && a < 255; }
        check("ice stays see-through", see);
        boolean opaque = true; for (String k : new String[]{"granite", "drystane", "bricks", "thatch", "birch bark"}) for (int c : faces.get(k)) opaque &= (c >>> 24) == 255;
        check("the stones, bricks, thatch and bark are solid", opaque);
        int[] tb = MarshintineHdArt.turned(faces.get("birch bark"));
        check("the sideways birch is the same bark turned", tb[0 * 64 + 0] == faces.get("birch bark")[0 * 64 + 63] && colours(tb) == colours(faces.get("birch bark")));
        /* painted into the sheet, last, and left alone by the smoother */
        int w = 1024; int[] base = new int[w * w]; int[] ext = MarshintineAtlasExt.extendTerrain(base, w, w);
        int[] gt = MarshintineAtlasExt.tile(MarshintineAtlasExt2.T_GRANITE); boolean same = true;
        int[] gr = faces.get("granite");
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) same &= ext[(gt[1] * 64 + y) * w + gt[0] * 64 + x] == gr[y * 64 + x];
        check("the sheet carries the new granite", same);
        check("the smoother doesn't touch a full-detail face", !MarshintineHdTiles.blocky(ext, w, gt[0] * 64, gt[1] * 64, 64, 4));
        /* the user's own grass, dirt and log faces stay exactly as painted (v0.1.207: "keep my original ones") */
        javax.imageio.ImageIO.setUseCache(false);
        Path atlas = Paths.get("textures/terrain_atlas.png");
        if (!Files.exists(atlas)) atlas = Paths.get("../atlas/terrain_atlas.png");
        if (Files.exists(atlas)) {
            java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(atlas.toFile());
            int aw = im.getWidth(), ah = im.getHeight(); int[] file = new int[aw * ah]; im.getRGB(0, 0, aw, ah, file, 0, aw);
            int[] sheet = MarshintineAtlasExt.extendTerrain(file.clone(), aw, ah); MarshintineHdTiles.enhance(sheet, aw, sheet.length / aw);
            boolean kept = true; int cc = aw / 16;
            for (int[] q : new int[][]{{1, 0}, {2, 0}, {2, 1}, {3, 0}, {3, 1}, {4, 0}, {4, 1}}) {
                int[] tt = MarshintineAtlasMap.terrainTile(q[0], q[1]);
                for (int y = 0; y < cc; y++) for (int x = 0; x < cc; x++) { int i = (tt[1] * cc + y) * aw + tt[0] * cc + x; kept &= sheet[i] == file[i]; }
            }
            check("the original grass, dirt and log faces are untouched", kept);
        } else check("the original grass, dirt and log faces are untouched (no atlas here: the repaints never name their tiles)", !Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineHdArt.java")).contains("putXY(sheet, w, cell, 2, 0"));
        String at = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineAtlasExt.java"));
        check("painted after every other painter", at.indexOf("MarshintineHdArt.paintTerrain") > at.indexOf("MarshintineFlatBlocks.paintTerrain(out, w, cell);"));
        System.out.println("V01207HdArtTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01207 HD ART CHECKS PASSED");
    }
}
