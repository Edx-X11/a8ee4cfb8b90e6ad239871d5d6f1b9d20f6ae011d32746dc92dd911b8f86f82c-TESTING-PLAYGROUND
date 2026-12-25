package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.135 The Nexus I: The Ring in the Sky: the wheel overhead, the Nexus Portal Key, and the MPN's papers. */
public class V01135NexusRingTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        double[] d = MarshintineNexus.direction();
        check(Math.abs(d[0] * d[0] + d[1] * d[1] + d[2] * d[2] - 1) < 1e-9, "the Nexus has one direction in the sky");
        check(d[0] > 0 && d[2] < 0 && d[1] > 0.8, "high in the north-east (east +x, north -z, well above the horizon)");
        check(MarshintineNexus.alpha(0f) == 1f && MarshintineNexus.alpha(1f) > 0.1f && MarshintineNexus.alpha(1f) < 0.4f, "bright at night, a pale ghost by day: it can always be seen");
        float[][] l = MarshintineNexus.lamps(0.3);
        boolean round = l.length == 48; for (float[] p : l) round &= Math.abs(Math.hypot(p[0], p[1]) - 13f) < 1e-3;
        check(round, "48 lamps on the rim of the wheel");
        float[][] l2 = MarshintineNexus.lamps(0.3 + Math.PI * 2 / 48);
        check(Math.abs(l2[0][0] - l[1][0]) < 1e-3 && Math.abs(l2[0][1] - l[1][1]) < 1e-3, "and the wheel turns");
        String sky = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/HorizonSkyRenderer.java"));
        check(sky.contains("MarshintineNexus.renderSky(day, time)"), "the sky pass draws it");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineNexus.visibility = ") && app.contains("MarshintineSky.SKY ? 1.8f"), "seen from the Highlands, nearer from the Sky, and nowhere else");
        // the key
        var def = MarshintineItemRegistry.get(MarshintineNexus.KEY);
        check(def != null && def.displayName.equals("NEXUS PORTAL KEY") && def.maxStack == 1, "the Nexus Portal Key is a registered, unstackable item (637)");
        int px = 0; for (int c : MarshintineNexus.icon16()) if (c != 0) px++;
        check(px > 30, "it has its own brass-and-violet icon (" + px + " pixels)");
        int tables = 0; for (var e : MarshintineLootEngine.TABLES.entrySet()) for (var en : e.getValue().entries) if (en.itemId == MarshintineNexus.KEY) tables++;
        check(tables >= 3, "keys turn up in abandoned villages, cellars and watchtowers (" + tables + " tables)");
        String toward = MarshintineNexus.keyMessage(45f, -58f), away = MarshintineNexus.keyMessage(225f, 30f), near = MarshintineNexus.keyMessage(45f, -30f);
        check(toward.contains("SINGS") && away.contains("NORTH-EAST") && near.contains("CLOSE"), "the key sings when you look at the ring, and leans toward it otherwise");
        String orch = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineSubsystemOrchestrator.java"));
        check(orch.contains("held == MarshintineNexus.KEY"), "right-clicking the key listens to it");
        // the papers
        int mpn = 0, other = 0;
        for (int x = 0; x < 40; x++) for (int s = 0; s < 4; s++) { String f = MarshintineNexus.bookFamily("marshintine:abandoned_village_chest", x * 7, x * 3, s); if (f.equals("mpn")) mpn++; else if (f.equals("village")) other++; }
        check(mpn > 20 && other > mpn, "about one village paper in four is the MPN's (" + mpn + " of " + (mpn + other) + ")");
        check(MarshintineNexus.bookFamily("marshintine:old_keep_library", 0, 0, 0).equals("keep") && MarshintineBooks.familyOf("marshintine:mpn_station").equals("mpn"), "other places keep their own books; MPN stations will have the Network's");
        int lore = MarshintineLoreGen.loreNumber("mpn", 12345L, 10, 64, 20, 3);
        check(MarshintineLoreGen.familyOfLore(lore).equals("mpn"), "an MPN lore number is an MPN book");
        MarshintineBooks.Book b = MarshintineLoreGen.generate(lore);
        String all = b.title + " " + String.join(" ", b.pages);
        check(b.pages.size() >= 2, "it has pages (" + b.title + ")");
        boolean knows = false; for (int i = 0; i < 40 && !knows; i++) { var bb = MarshintineLoreGen.generate(MarshintineLoreGen.loreNumber("mpn", 99L + i, i, 64, i * 3, i % 5)); String t = bb.title + String.join(" ", bb.pages); knows = t.contains("Nexus") || t.contains("Network") || t.contains("Tineri"); }
        check(knows, "the MPN's papers speak of the Nexus, the Network and Tineri");
        for (int i = 0; i < 400; i++) { int ln = MarshintineLoreGen.loreNumber("village", 7L + i, i, 64, i, i % 4); if (!MarshintineLoreGen.familyOfLore(ln).equals("village")) { check(false, "older village books are unchanged"); break; } if (i == 399) check(true, "older village books are unchanged"); }
        System.out.println(fails == 0 ? "ALL " + n + " V01135 CHECKS PASSED" : fails + " OF " + n + " V01135 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
