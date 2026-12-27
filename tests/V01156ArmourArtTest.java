package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.156 Armour Art: plate-planned armour textures, shaded item pictures, trims as emblems and seam lines. */
public class V01156ArmourArtTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static double lum(int c) { return 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255); }
    static int at(int[] img, int x, int y) { return img[y * 64 + x]; }

    public static void main(String[] a) {
        // ---- the tones ----
        boolean rising = true;
        for (MarshintineArmourArt.Mat m : MarshintineArmourArt.MATS) { int[] t = MarshintineArmourArt.tones(m); for (int i = 1; i < 6; i++) rising &= lum(t[i]) >= lum(t[i - 1]) - 1; }
        check("each material has six tones, dark to light", rising);

        // ---- the plate plan ----
        MarshintineArmourArt.Mat iron = MarshintineArmourArt.MATS[0];
        check("the breastplate's keel catches the light", MarshintineArmourArt.plan(iron, 2, 3, 3, 3, 8, 12) == MarshintineArmourArt.T_HIGH);
        check("the pectoral plates cast a shadow", MarshintineArmourArt.plan(iron, 2, 3, 1, 5, 8, 12) == MarshintineArmourArt.T_DARK);
        check("a bright rim along the top", MarshintineArmourArt.plan(iron, 2, 2, 1, 0, 4, 12) == MarshintineArmourArt.T_LIGHT);
        check("a lit left edge and a shadowed right", MarshintineArmourArt.plan(iron, 2, 2, 0, 3, 4, 12) > MarshintineArmourArt.plan(iron, 2, 2, 3, 3, 4, 12));
        check("the helm has a brow band", MarshintineArmourArt.plan(iron, 1, 2, 3, 2, 8, 8) == MarshintineArmourArt.T_DARK);
        check("the helm has a crest", MarshintineArmourArt.plan(iron, 1, 0, 3, 3, 8, 8) == MarshintineArmourArt.T_HIGH);
        check("the pauldron has a lip", MarshintineArmourArt.plan(iron, 3, 3, 1, 4, 4, 12) == MarshintineArmourArt.T_DARK);
        check("the boot has a sole", MarshintineArmourArt.plan(iron, 4, 3, 1, 11, 4, 12) == MarshintineArmourArt.T_OUT);
        check("the belt runs dark round the hips", MarshintineArmourArt.plan(iron, 6, 2, 1, 8, 4, 12) == MarshintineArmourArt.T_OUT);
        check("the knee cop shines", MarshintineArmourArt.plan(iron, 5, 3, 1, 5, 4, 12) == MarshintineArmourArt.T_HIGH);

        // ---- the textures ----
        Set<Integer> chests = new HashSet<>();
        for (MarshintineArmourArt.Mat m : MarshintineArmourArt.MATS) {
            int[] l1 = MarshintineArmourArt.paint(m, 1), l2 = MarshintineArmourArt.paint(m, 2);
            check(m.prefix() + ": the face stays open", (at(l1, 8 + 3, 8 + 5) >>> 24) == 0);
            check(m.prefix() + ": the sleeve is whole", (at(l1, 44 + 1, 20 + 6) >>> 24) == 255);
            check(m.prefix() + ": the legs have no top", (at(l2, 4 + 1, 16 + 1) >>> 24) == 0);
            Set<Integer> colours = new HashSet<>(); for (int c : l1) if ((c >>> 24) != 0) colours.add(c);
            check(m.prefix() + ": shaded in many tones", colours.size() >= 6);
            check(m.prefix() + ": the keel is brighter than the plate beside it", lum(at(l1, 20 + 3, 20 + 3)) >= lum(at(l1, 20 + 4, 20 + 3)));
            chests.add(at(l1, 20 + 1, 20 + 3));
        }
        check("each material looks different", chests.size() == MarshintineArmourArt.MATS.length);
        int[] iron1 = MarshintineArmourArt.paint(iron, 1);
        check("iron has a nose guard", (at(iron1, 8 + 3, 8 + 3) >>> 24) == 255);
        check("gold has no nose guard", (at(MarshintineArmourArt.paint(MarshintineArmourArt.MATS[1], 1), 8 + 3, 8 + 3) >>> 24) == 0);
        int[] gold1 = MarshintineArmourArt.paint(MarshintineArmourArt.MATS[1], 1);
        check("a sapphire on the golden breastplate", (at(gold1, 20 + 4, 20 + 3) & 0xFFFFFF) == MarshintineArmourArt.MATS[1].accent());
        int[] wool1 = MarshintineArmourArt.paint(MarshintineArmourArt.MATS[3], 1); boolean red = false;
        for (int c : wool1) if ((c >>> 24) != 0 && (c >> 16 & 255) > (c >> 8 & 255) + 50 && (c >> 16 & 255) > 120) red = true;
        check("the wool set is knitted in a tartan with a red line", red);
        int[] void1 = MarshintineArmourArt.paint(MarshintineArmourArt.MATS[5], 1);
        check("voidsilver's core glows", (at(void1, 20 + 3, 20 + 2) & 0xFFFFFF) == MarshintineArmourArt.MATS[5].accent());
        check("leather keeps its own art", MarshintineArmourArt.of(258) == null);

        // ---- item pictures ----
        for (MarshintineArmourArt.Mat m : MarshintineArmourArt.MATS) for (int p = 0; p < 4; p++) {
            int[] ic = MarshintineArmourArt.icon(m, p); int n = 0; double hi = 0, lo = 999;
            for (int c : ic) if ((c >>> 24) != 0) { n++; hi = Math.max(hi, lum(c)); lo = Math.min(lo, lum(c)); }
            check(m.prefix() + " picture " + p + " is shaded from light to dark", n > 20 && hi - lo > 60);
        }

        // ---- trims ----
        Set<String> emblems = new HashSet<>(); boolean shaped = true, known = true;
        for (MarshintineTrims.ArmourTrim t : MarshintineTrims.ARMOUR) {
            String[] rows = MarshintineTrims.EMBLEMS.get(t.key());
            known &= rows != null && MarshintineTrims.LINES.containsKey(t.key());
            if (rows == null) continue;
            shaped &= rows.length == 6; int on = 0;
            for (String r : rows) { shaped &= r.length() == 6; for (char ch : r.toCharArray()) { shaped &= ch == '.' || ch == '#' || ch == '+'; if (ch != '.') on++; } }
            shaped &= on >= 6 && on <= 30;
            emblems.add(String.join("/", rows));
        }
        check("every armour trim has an emblem and a line", known);
        check("emblems are 6x6 pixel art", shaped);
        check("every emblem is its own", emblems.size() == MarshintineTrims.ARMOUR.length);
        boolean lines = true;
        for (String st : new HashSet<>(MarshintineTrims.LINES.values())) { int n = 0; for (int x = 0; x < 12; x++) for (int r = 0; r < 3; r++) if (MarshintineTrims.band(st, x, r) > 0) n++; lines &= n >= 4 && n < 36; }
        check("every line pattern draws a line", lines);
        boolean shade = true, bright = true, sized = true;
        for (int c = 1; c <= 30; c++) {
            int[] l1 = MarshintineTrims.layer(c, 1), l2 = MarshintineTrims.layer(c, 2); int n = 0, groove = 0, light = 0;
            for (int[] l : new int[][]{l1, l2}) for (int p : l) if ((p >>> 24) != 0) { n++; int k = p & 255; if (k < 100) groove++; if (k == 255) light++; }
            shade &= groove > 0; bright &= light > 0; sized &= n > 30 && n < 600;
        }
        check("trims sit in a groove of shadow", shade);
        check("trims catch the light", bright);
        check("trims are neither lost nor smothering", sized);
        check("the breastplate wears the emblem", MarshintineTrims.tone(1, 2, 3, 2, 3, 8, 12) >= 2);
        check("the helm's open face stays clear", MarshintineTrims.tone(1, 1, 3, 3, 5, 8, 8) == 0);
        check("boots trimmed only round the cuff", MarshintineTrims.tone(1, 4, 3, 1, 2, 4, 12) == 0);
        check("the item picture wears the emblem", MarshintineTrims.armourMask(1, 2, 3, 6, 6, 16, 16) || MarshintineTrims.armourMask(1, 2, 3, 7, 6, 16, 16));

        System.out.println(fail == 0 ? "ALL " + pass + " ARMOUR ART CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
