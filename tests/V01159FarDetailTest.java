package xyz.etworks.marshintine;

/** v0.1.159 Far Detail: finer cells at every level, texture speckle, corner shade, round tree crowns; fuller clouds from Māddie's cloud map and a height map. */
public class V01159FarDetailTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    /** v0.1.158's steps, to prove every level got finer. */
    static int old(double d, int detail) {
        if (detail >= 2) return d < 256 ? 1 : d < 512 ? 2 : d < 1024 ? 4 : 8;
        if (detail == 1) return d < 384 ? 2 : d < 896 ? 4 : 8;
        return d < 512 ? 4 : d < 1024 ? 8 : 16;
    }

    public static void main(String[] a) throws Exception {
        // ---- every level finer ----
        boolean never = true, someFiner[] = new boolean[3];
        for (int lvl = 0; lvl < 3; lvl++) for (int d = 0; d < 3000; d += 16) {
            int now = MarshintineFarTerrain.step(d, lvl), was = old(d, lvl);
            never &= now <= was; if (now < was) someFiner[lvl] = true;
        }
        check("no level got coarser anywhere", never);
        check("LOW got finer", someFiner[0]);
        check("MEDIUM got finer", someFiner[1]);
        check("HIGH got finer", someFiner[2]);
        check("levels stay in order", MarshintineFarTerrain.step(300, 0) >= MarshintineFarTerrain.step(300, 1) && MarshintineFarTerrain.step(300, 1) >= MarshintineFarTerrain.step(300, 2));
        check("steps stay powers of two", Integer.bitCount(MarshintineFarTerrain.step(5000, 0)) == 1 && Integer.bitCount(MarshintineFarTerrain.step(700, 1)) == 1);

        // ---- texture speckle ----
        MarshintineFarTerrain.coloursReady = false;
        MarshintineFarTerrain.fillColours((id, face) -> {
            if (id == 3) return face == 2 ? 0x505050 : face == 3 ? 0x707070 : face == 4 ? 0x909090 : face == 5 ? 0xB0B0B0 : 0x808080;   /* patchy stone */
            if (id == 57) return face >= 2 ? (face < 4 ? 0xD4C494 : 0xDCCC9C) : 0xD8C898;                                               /* smooth sand */
            return 0x808080;
        });
        float lo = 9, hi = 0;
        for (int q = 0; q < 4; q++) { lo = Math.min(lo, MarshintineFarTerrain.SPECK[3 * 4 + q]); hi = Math.max(hi, MarshintineFarTerrain.SPECK[3 * 4 + q]); }
        check("stone quarters darker and lighter than its average", lo < 0.9f && hi > 1.1f);
        check("speckle kept within reason", lo >= 0.78f && hi <= 1.22f);
        float sandSpread = 0;
        for (int q = 0; q < 4; q++) sandSpread = Math.max(sandSpread, Math.abs(MarshintineFarTerrain.SPECK[57 * 4 + q] - 1f));
        check("sand stays smooth", sandSpread < 0.05f);
        java.util.Set<Integer> shades = new java.util.HashSet<>();
        for (int x = 0; x < 64; x++) shades.add(MarshintineFarTerrain.speck(3, 0x808080, x, 7, 1));
        check("stone cells take several shades", shades.size() >= 3 && shades.size() <= 4);
        int fine = 0, coarse = 0;
        for (int x = 0; x < 64; x++) { fine += Math.abs((MarshintineFarTerrain.speck(3, 0x808080, x, 9, 1) & 255) - 128); coarse += Math.abs((MarshintineFarTerrain.speck(3, 0x808080, x, 9, 8) & 255) - 128); }
        check("coarse cells speckle softer", coarse < fine);
        check("unknown blocks are not speckled", MarshintineFarTerrain.speck(200, 0x808080, 3, 3, 1) == 0x808080);

        // ---- corner shade ----
        MarshintineFarTerrain.Tile t = new MarshintineFarTerrain.Tile(0, 0, 64);
        java.util.Arrays.fill(t.h, 70f); java.util.Arrays.fill(t.col, 0x808080);
        t.h[t.at(1, 1)] = 74f;
        MarshintineFarTerrain.shadeCorners(t);
        check("a top beside a rise is shaded", (t.col[t.at(0, 1)] & 255) < 128 && (t.col[t.at(1, 0)] & 255) < 128);
        check("the rise itself is not", t.col[t.at(1, 1)] == 0x808080);
        check("open ground is not", t.col[t.at(3, 3)] == 0x808080);
        t.h[t.at(3, 2)] = 74f; t.h[t.at(2, 3)] = 74f; t.h[t.at(3, 4)] = 74f; java.util.Arrays.fill(t.col, 0x808080);
        MarshintineFarTerrain.shadeCorners(t);
        check("deeper corners darker", (t.col[t.at(3, 3)] & 255) < (t.col[t.at(2, 2)] & 255));
        t.water[t.at(0, 0)] = true; t.h[t.at(0, 0)] = 60f; java.util.Arrays.fill(t.col, 0x808080);
        MarshintineFarTerrain.shadeCorners(t);
        check("water is never shaded", t.col[t.at(0, 0)] == 0x808080);

        // ---- round crowns ----
        MarshintineFarTerrain.open(null);
        MarshintineWorldgenSettings s = MarshintineWorldgenSettings.defaults();
        long seed = 20261227L;
        int bestTx = 0, bestTz = 0, bestRaised = -1;
        for (int tz = -3; tz <= 3 && bestRaised < 200; tz++) for (int tx = -3; tx <= 3 && bestRaised < 200; tx++) {
            MarshintineFarTerrain.Tile c = MarshintineFarTerrain.make(seed, tx, tz, 8, s);
            int green = 0; for (int i = 0; i < c.col.length; i++) if ((c.col[i] >> 8 & 255) > (c.col[i] >> 16 & 255) + 25) green++;
            if (green > bestRaised) { bestRaised = green; bestTx = tx; bestTz = tz; }
        }
        MarshintineFarTerrain.Tile f1 = MarshintineFarTerrain.make(seed, bestTx, bestTz, 1, s);
        int wide = 0, tall = 0;
        for (int j = 1; j < f1.n - 1; j++) for (int i = 1; i < f1.n - 1; i++) {
            int k = f1.at(i, j);
            if (f1.h[k] - f1.h[f1.at(i - 1, j)] >= 3 && f1.h[f1.at(i + 1, j)] - f1.h[f1.at(i - 1, j)] >= 3) wide++;
            if (f1.h[k] - f1.h[f1.at(i - 1, j)] >= 3) tall++;
        }
        check("single-block cells grow trees", tall > 20);
        check("their crowns are wider than one block", wide > tall / 4);
        MarshintineFarTerrain.Tile f2 = MarshintineFarTerrain.make(seed, bestTx + 1, bestTz, 1, s);
        int same = 0, all = 0;
        for (int j = 0; j < f1.n; j++) { all++; if (Math.abs(f1.h[f1.at(f1.n, j)] - f2.h[f2.at(0, j)]) < 0.01f) same++; }
        check("neighbouring tiles agree on the crowns along their seam", same >= all * 0.97);
        MarshintineFarTerrain.Tile f4 = MarshintineFarTerrain.make(seed, bestTx, bestTz, 4, s);
        check("coarse cells keep single crowns", f4.n == 64);


        // ---- clouds: the shipped cloud map and the height map ----
        java.nio.file.Path shipped = java.nio.file.Paths.get("textures/environment/cloud_map.png");
        java.awt.image.BufferedImage cm = java.nio.file.Files.isRegularFile(shipped) ? javax.imageio.ImageIO.read(shipped.toFile()) : null;
        check("the game ships M\u0101ddie's cloud map", cm != null && cm.getWidth() >= 256);
        int n = 128; float[] shape = new float[n * n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { double dx = x - 64, dy = y - 64; shape[y * n + x] = (float) Math.max(0, 1 - Math.sqrt(dx * dx + dy * dy) / 40); }
        float[] hs = MarshintineVolumetricClouds.heightSheet(shape, null, n, 7L);
        boolean inRange = true; for (float v : hs) inRange &= v >= 0f && v <= 1f;
        check("heights stay 0..1", inRange);
        check("a cloud stands taller in its middle than at its edge", hs[64 * n + 64] > hs[64 * n + 100] + 0.2f);
        java.awt.image.BufferedImage ramp = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) { int g = x * 4; ramp.setRGB(x, y, g << 16 | g << 8 | g); }
        float[] hp = MarshintineVolumetricClouds.heightSheet(shape, ramp, n, 7L);
        check("a painted height map leads the heights", hp[64 * n + 120] > hp[64 * n + 8] + 0.4f);
        check("the cloud shader reads the height map", MarshintineVolumetricClouds.FS.contains("uHeight") && MarshintineVolumetricClouds.FS.contains("tall"));

        java.nio.file.Path root = java.nio.file.Files.createTempDirectory("clouds159");
        java.awt.image.BufferedImage tiny = new java.awt.image.BufferedImage(8, 4, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.nio.file.Files.createDirectories(root.resolve("textures/environment"));
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", root.resolve("textures/environment/cloud_map.png").toFile());
        MarshintineVolumetricClouds.gameRoot = root;
        java.awt.image.BufferedImage got = MarshintineVolumetricClouds.environment(null, "cloud_map.png");
        check("the game folder's own cloud map is found", got != null && got.getWidth() == 16);
        java.nio.file.Path pack = root.resolve("resourcepacks/b_pack/textures/environment");
        java.nio.file.Files.createDirectories(pack);
        javax.imageio.ImageIO.write(tiny, "png", pack.resolve("cloud_map.png").toFile());
        got = MarshintineVolumetricClouds.environment(null, "cloud_map.png");
        check("a resource pack's cloud map comes first", got != null && got.getWidth() == 8);
        try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(root.resolve("resourcepacks/a_pack.zip")))) {
            z.putNextEntry(new java.util.zip.ZipEntry("textures/environment/cloud_height.png"));
            javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(5, 5, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", z); z.closeEntry();
        }
        got = MarshintineVolumetricClouds.cloudHeight();
        check("a zipped pack can give a height map", got != null && got.getWidth() == 5);
        check("no height map means none", MarshintineVolumetricClouds.environment(null, "nothing_here.png") == null);
        MarshintineVolumetricClouds.gameRoot = null;

        System.out.println(fail == 0 ? "ALL " + pass + " FAR DETAIL CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
