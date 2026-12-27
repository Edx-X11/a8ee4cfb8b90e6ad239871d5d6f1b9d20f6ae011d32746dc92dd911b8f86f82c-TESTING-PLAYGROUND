package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.zip.*;

/** v0.1.153 reinforced leather pictures: painted originals, dye only on the leather, steel and straps untouched, packs override. */
public class V01153LeatherArtTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] t) { int n = 0; for (int p : t) if ((p >>> 24) > 0) n++; return n; }
    public static void main(String[] a) throws Exception {
        MarshintineLeatherArt.load(null);
        check("painted source", MarshintineLeatherArt.source.equals("painted"));
        for (int p = 0; p < 4; p++) {
            int[] b = MarshintineLeatherArt.itemBase[p], o = MarshintineLeatherArt.itemOver[p];
            check("piece " + p + " has leather", opaque(b) > 30);
            check("piece " + p + " has fittings", opaque(o) >= 6);
            boolean grey = true; for (int q : b) if ((q >>> 24) > 0 && !((q >> 16 & 255) == (q >> 8 & 255) && (q >> 8 & 255) == (q & 255))) grey = false;
            check("piece " + p + " base is grey (takes any dye)", grey);
            boolean steel = false; for (int q : o) if (q == MarshintineLeatherArt.STEEL_HI) steel = true;
            check("piece " + p + " has bright steel", steel);
            boolean inside = true; for (int i = 0; i < 256; i++) if ((o[i] >>> 24) > 0 && (b[i] >>> 24) == 0) inside = false;
            check("piece " + p + " fittings sit on the leather", inside);
            int[] red = MarshintineLeatherArt.icon(p, 0xB3262A), blue = MarshintineLeatherArt.icon(p, 0x2FA9BA);
            boolean sameSteel = true, dyedDiffers = false;
            for (int i = 0; i < 256; i++) { if ((o[i] >>> 24) == 255 && red[i] != blue[i]) sameSteel = false; if ((o[i] >>> 24) == 0 && (b[i] >>> 24) > 0 && red[i] != blue[i]) dyedDiffers = true; }
            check("piece " + p + " steel never takes dye", sameSteel);
            check("piece " + p + " leather takes dye", dyedDiffers);
        }
        int[] l1 = MarshintineLeatherArt.layer1, l1o = MarshintineLeatherArt.layer1Over, l2 = MarshintineLeatherArt.layer2;
        check("layer 1 helmet brow painted, face open", (l1[9 * 64 + 12] >>> 24) == 255 && (l1[13 * 64 + 12] >>> 24) == 0);
        check("layer 1 chest front painted", (l1[25 * 64 + 22] >>> 24) == 255);
        check("layer 1 arm painted", (l1[25 * 64 + 46] >>> 24) == 255);
        check("layer 2 legs painted", (l2[25 * 64 + 6] >>> 24) == 255);
        check("layer 1 has steel fittings", opaque(l1o) > 40);
        check("undyed is a deep brown", MarshintineLeatherArt.colourFor(0) == MarshintineLeatherArt.PLAIN && (MarshintineLeatherArt.PLAIN >> 16 & 255) > (MarshintineLeatherArt.PLAIN & 255));
        // a resource pack (zip) in the game folder overrides the helmet only
        Path root = Files.createTempDirectory("lart"); Files.createDirectories(root.resolve("resourcepacks"));
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) img.setRGB(x, y, 0xFF808080);
        Path zp = root.resolve("resourcepacks/test_pack.zip");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(zp))) {
            z.putNextEntry(new ZipEntry("assets/minecraft/textures/item/leather_helmet.png")); javax.imageio.ImageIO.write(img, "png", z); z.closeEntry();
        }
        int[] chestBefore = MarshintineLeatherArt.itemBase[1].clone();
        MarshintineLeatherArt.load(root);
        check("the pack is used", MarshintineLeatherArt.source.equals("test_pack.zip"));
        check("helmet from the pack (32px scaled to 16)", MarshintineLeatherArt.itemBase[0][0] == 0xFF808080 && MarshintineLeatherArt.itemBase[0][255] == 0xFF808080);
        check("chestplate stays painted", java.util.Arrays.equals(chestBefore, MarshintineLeatherArt.itemBase[1]));
        // an unzipped pack folder works too
        Path root2 = Files.createTempDirectory("lart2"); Path f = root2.resolve("resourcepacks/MyPack/assets/minecraft/textures/models/armor"); Files.createDirectories(f);
        BufferedImage l = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB); l.setRGB(5, 5, 0xFF112233); javax.imageio.ImageIO.write(l, "png", f.resolve("leather_layer_1.png").toFile());
        MarshintineLeatherArt.load(root2);
        check("folder pack layer", MarshintineLeatherArt.source.equals("MyPack") && MarshintineLeatherArt.layer1[5 * 64 + 5] == 0xFF112233);
        // a broken zip falls back to painted
        Path root3 = Files.createTempDirectory("lart3"); Files.createDirectories(root3.resolve("resourcepacks")); Files.write(root3.resolve("resourcepacks/bad.zip"), new byte[]{1, 2, 3});
        MarshintineLeatherArt.load(root3); check("broken pack: painted", MarshintineLeatherArt.source.equals("painted") && opaque(MarshintineLeatherArt.itemBase[0]) > 30);
        // every other armour material has its own painted look on the same layout
        int[] ids = {122, 123, 124, 125, 126, 130, 134, 262, 281, 419, 545, 566};
        for (int id : ids) check("material for " + id, MarshintineArmourArt.of(id) != null);
        check("leather and the wings are not repainted", MarshintineArmourArt.of(258) == null && MarshintineArmourArt.of(MarshintineEloyion.WINGS) == null);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (MarshintineArmourArt.Mat m : MarshintineArmourArt.MATS) {
            int[] a1 = MarshintineArmourArt.paint(m, 1), a2 = MarshintineArmourArt.paint(m, 2);
            check(m.prefix() + " helmet face open", (a1[(8 + 5) * 64 + 8 + 3] >>> 24) == 0 && (a1[(8 + 1) * 64 + 8 + 3] >>> 24) == 255);
            check(m.prefix() + " boot only round the foot", (a1[(20 + 2) * 64 + 4 + 1] >>> 24) == 0 && (a1[(20 + 10) * 64 + 4 + 1] >>> 24) == 255);
            check(m.prefix() + " waist only round the hips", (a2[(20 + 2) * 64 + 20 + 3] >>> 24) == 0 && (a2[(20 + 10) * 64 + 20 + 3] >>> 24) == 255);
            check(m.prefix() + " chest painted", (a1[(20 + 6) * 64 + 20 + 3] >>> 24) == 255 && (a1[(20 + 6) * 64 + 44 + 1] >>> 24) == 255);
            seen.add(a1[(20 + 6) * 64 + 20 + 3]);
        }
        check("each material looks different", seen.size() >= 8);
        // atlas paint
        MarshintineLeatherArt.load(null);
        System.out.println(fail == 0 ? "ALL " + pass + " LEATHER ART CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
