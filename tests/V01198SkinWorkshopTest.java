package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** v0.1.198 the Skin Workshop: the figure's layout, mirror painting, fill, undo and redo, and picking on the figure. */
public class V01198SkinWorkshopTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        for (boolean slim : new boolean[]{false, true}) {
            int[][] own = MarshintineSkinWorkshop.owners(slim); int used = 0; for (int[] o : own) if (o != null) used++;
            int expect = 0; for (MarshintineSkinWorkshop.Box b : MarshintineSkinWorkshop.boxes(slim)) expect += 2 * (b.w() * b.h() + b.d() * b.h() + b.w() * b.d());
            check("every face pixel of the " + (slim ? "slim" : "classic") + " figure has its own place on the sheet", used == expect);
        }
        check("the head's front is at 8,8 and its hat layer's front at 40,8", Arrays.equals(MarshintineSkinWorkshop.faceRect(MarshintineSkinWorkshop.boxes(false).get(0), MarshintineSkinWorkshop.F_FRONT), new int[]{8, 8, 8, 8})
                && Arrays.equals(MarshintineSkinWorkshop.faceRect(MarshintineSkinWorkshop.boxes(false).get(6), MarshintineSkinWorkshop.F_FRONT), new int[]{40, 8, 8, 8}));
        check("mirror: head front pixels swap across the middle", MarshintineSkinWorkshop.mirror(8, 10, false) == 10 * 64 + 15 && MarshintineSkinWorkshop.mirror(15, 10, false) == 10 * 64 + 8);
        int m = MarshintineSkinWorkshop.mirror(44, 20, false);   /* right arm, front, top-left */
        check("mirror: the right arm's front maps onto the left arm's front", m == 52 * 64 + 39);
        check("mirror: mirroring twice comes home", MarshintineSkinWorkshop.mirror(m % 64, m / 64, false) == 20 * 64 + 44);
        int ms = MarshintineSkinWorkshop.mirror(40, 20, false);   /* right arm, right side */
        check("mirror: a right side maps onto a left side", ms / 64 == 52 && ms % 64 >= 40 && ms % 64 < 44);
        check("mirror: an unused pixel has none", MarshintineSkinWorkshop.mirror(0, 0, false) == -1);
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        MarshintineSkinWorkshop.blank(im, false);
        check("a new blank skin covers every inner face and leaves the outer layer clear", (im.getRGB(9, 9) >>> 24) != 0 && (im.getRGB(20, 20) >>> 24) != 0 && (im.getRGB(41, 9) >>> 24) == 0);
        MarshintineSkinWorkshop ws = new MarshintineSkinWorkshop();
        ws.setColour(0xFF112233); ws.tool = MarshintineSkinWorkshop.Tool.PENCIL; ws.mirror = true;
        ws.apply(im, 10 * 64 + 9, false);
        check("pencil with mirror paints both sides", im.getRGB(9, 10) == 0xFF112233 && im.getRGB(14, 10) == 0xFF112233);
        ws.release(null == null ? new BetaMenuSystem(Files.createTempDirectory("ws")) : null);
        ws.undo(im);
        check("undo takes the stroke back", im.getRGB(9, 10) != 0xFF112233 && im.getRGB(14, 10) != 0xFF112233);
        ws.redo(im);
        check("redo puts it back", im.getRGB(9, 10) == 0xFF112233);
        BufferedImage flat = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) flat.setRGB(x, y, 0xFF808080);
        ws.mirror = false; ws.setColour(0xFFAA0000); ws.tool = MarshintineSkinWorkshop.Tool.FILL; ws.apply(flat, 10 * 64 + 10, false);
        int filled = 0; for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if (flat.getRGB(x, y) == 0xFFAA0000) filled++;
        check("fill stays on its own face (the head's front: 64 pixels)", filled == 64 && flat.getRGB(16, 10) == 0xFF808080);
        ws.tool = MarshintineSkinWorkshop.Tool.PICKER; ws.apply(flat, 30 * 64 + 20, false);
        check("the picker takes a colour and goes back to the pencil", ws.colour == 0xFF808080 && ws.tool == MarshintineSkinWorkshop.Tool.PENCIL);
        ws.tool = MarshintineSkinWorkshop.Tool.DARKEN; ws.apply(flat, 30 * 64 + 20, false);
        check("darken shades a pixel", (flat.getRGB(20, 30) & 0xFF) < 0x80);
        ws.tool = MarshintineSkinWorkshop.Tool.ERASER; ws.apply(flat, 30 * 64 + 20, false);
        check("the eraser clears", (flat.getRGB(20, 30) >>> 24) == 0);
        for (int i = 0; i < 100; i++) { ws.strokeOpen = false; ws.tool = MarshintineSkinWorkshop.Tool.PENCIL; ws.apply(flat, 21, false); }
        check("undo keeps the last 64 steps", ws.undo.size() == MarshintineSkinWorkshop.MAX_UNDO);
        for (int i = 0; i < 12; i++) ws.setColour(0xFF000000 | i);
        check("recent colours keep the last 8", ws.recent.size() == 8 && ws.recent.get(0) == 0xFF00000B);
        /* picking: the middle of the screen at the front view is the body's front */
        BetaMenuSystem ui = new BetaMenuSystem(Files.createTempDirectory("ws2")); ui.skinImg = im;
        MarshintineSkinWorkshop pv = new MarshintineSkinWorkshop(); pv.yaw = 0; pv.pitch = 0;
        int[] v = pv.view3d(1280, 720); int px = pv.pick3d(ui, (v[0] + v[2]) / 2.0 + 1, (v[1] + v[3]) / 2.0 - 10, 1280, 720, false);
        int[] o = px < 0 ? null : MarshintineSkinWorkshop.owners(false)[px];
        check("picking the middle of the figure finds the body's front", o != null && MarshintineSkinWorkshop.boxes(false).get(o[0]).part().equals("BODY") && o[1] == MarshintineSkinWorkshop.F_FRONT);
        pv.yaw = 180; int pb = pv.pick3d(ui, (v[0] + v[2]) / 2.0 + 1, (v[1] + v[3]) / 2.0 - 10, 1280, 720, false); int[] ob = pb < 0 ? null : MarshintineSkinWorkshop.owners(false)[pb];
        check("turned round, it finds the back", ob != null && ob[1] == MarshintineSkinWorkshop.F_BACK);
        pv.yaw = 0; int pl = pv.pick3d(ui, (v[0] + v[2]) / 2.0 - Math.min(v[2] - v[0], v[3] - v[1]) / 44.0 * 6, (v[1] + v[3]) / 2.0 - 10, 1280, 720, false); int[] ol = pl < 0 ? null : MarshintineSkinWorkshop.owners(false)[pl];
        check("left of the body on screen is the figure's right arm (sheet 40,16)", ol != null && MarshintineSkinWorkshop.boxes(false).get(ol[0]).u() == 40);
        pv.showPart[1] = false; pv.showOuter = false; int ph = pv.pick3d(ui, (v[0] + v[2]) / 2.0 + 1, (v[1] + v[3]) / 2.0 - 10, 1280, 720, false); int[] oh = ph < 0 ? null : MarshintineSkinWorkshop.owners(false)[ph];
        check("hiding the body lets you reach what's behind it", oh == null || !MarshintineSkinWorkshop.boxes(false).get(oh[0]).part().equals("BODY"));
        String menu = src("BetaMenuSystem.java");
        check("the old wardrobe opens the workshop", menu.contains("workshop.click(this, mx, my, w, h, rightClick)") && menu.contains("workshop.render(this, w, h)") && menu.contains("workshop.drag(this, mx, my, w, h, rightButton)"));

        System.out.println("V01198SkinWorkshopTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01198 SKIN WORKSHOP CHECKS PASSED");
        System.exit(0);
    }
}
