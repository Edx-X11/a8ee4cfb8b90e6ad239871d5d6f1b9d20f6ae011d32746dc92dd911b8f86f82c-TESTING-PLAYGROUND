package xyz.etworks.marshintine;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.117 fishing baubles: the Loch Pearl, the Angler's Charm, the Pearl Ring, the Tidewarden Amulet and the Net-Maker's Belt. */
public class V01117FishingBaublesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        Set<Integer> art = new HashSet<>(); boolean named = true;
        for (int id = 624; id <= 628; id++) { named &= MarshintineItemRegistry.get(id) != null; int[] ic = MarshintineItemIcons.icon16(id); if (ic != null) art.add(Arrays.hashCode(ic)); }
        check(named && art.size() == 5 && MarshintineItemRegistry.LAST_EXTRA >= 628, "items 624..628 exist, each with its own picture");
        check(MarshintineBaubles.fits(4, 625) && MarshintineBaubles.fits(1, 626) && MarshintineBaubles.fits(0, 627) && MarshintineBaubles.fits(3, 628) && !MarshintineBaubles.isBauble(624),
                "the Angler's Charm is a charm, the Pearl Ring a ring, the Tidewarden an amulet, the Net-Maker's Belt a belt; the pearl is not worn");
        MarshintineBaubles.reset();
        double base = MarshintineSeas.treasureChance(139, 0); float bite0 = MarshintineBaubles.biteScale();
        MarshintineBaubles.sync(new int[]{627, 626, 626, 628, 625, 625, 0, 594}, 0, 0);
        check(Math.abs(MarshintineSeas.treasureChance(139, 0) - (base + 0.11)) < 1e-9, "two Angler's Charms and the Tidewarden: treasure eleven points likelier");
        check(Math.abs(MarshintineBaubles.biteScale() - 1.6f * 1.24f) < 1e-4 && bite0 == 1f, "two Pearl Rings and the Fisher's Cap: fish bite far sooner");
        Random r = new Random(5); int fish = 0, caught = 0;
        for (int i = 0; i < 4000; i++) { int[] c = MarshintineSeas.roll(MarshintineSky.SKY, null, 139, 0, r); if (c != null && MarshintineSeas.isRaw(c[0])) { caught++; fish += c[1]; } }
        double avg = fish / (double) caught;
        check(avg > 1.25 && avg < 1.6, "the Tidewarden and the Net-Maker's Belt bring up bigger catches (" + String.format("%.2f", avg) + " fish a catch)");
        MarshintineBaubles.reset(); fish = 0; caught = 0;
        for (int i = 0; i < 4000; i++) { int[] c = MarshintineSeas.roll(MarshintineSky.SKY, null, 139, 0, r); if (c != null && MarshintineSeas.isRaw(c[0])) { caught++; fish += c[1]; } }
        check(fish == caught && MarshintineSeas.treasureChance(139, 0) == 0.05, "without them, one fish a catch and treasure one in twenty, as before");
        Method mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int[] ch = (int[]) mbr.invoke(null, (Object) new int[]{0, 140, 0, 0, 142, 0, 0, 46, 0});
        int[] ring = (int[]) mbr.invoke(null, (Object) new int[]{0, 87, 0, 87, 624, 87, 0, 87, 0});
        int[] belt = (int[]) mbr.invoke(null, (Object) new int[]{0, 140, 0, 184, 140, 184, 0, 140, 0});
        int[] none = (int[]) mbr.invoke(null, (Object) new int[]{0, 85, 0, 85, 627, 85, 0, 85, 0});
        check(ch != null && ch[0] == 625 && ring != null && ring[0] == 626 && belt != null && belt[0] == 628, "the charm, the ring and the belt are crafted");
        check(none == null || none[0] != 627, "the Tidewarden Amulet cannot be crafted: it is Scortin's");
        String loot = Files.readString(Path.of("data/RBI_loot_tables/fishing.rbis")) + Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        boolean found = true; for (int id = 624; id <= 628; id++) found &= loot.contains("marshintine:" + MarshintineItemRegistry.get(id).key + "\"");
        check(found, "all five come up as fishing treasure or lie in sunken lochs, sea temples and huts");
        String ids = Files.readString(Path.of("IDS.md")), items = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int i = 624; i <= 628; i++) listed &= ids.contains("| " + i + " |") && items.contains("id: " + i + ",");
        check(listed, "IDS.md and the items data list them");
        System.out.println(fails == 0 ? "ALL " + n + " FISHING BAUBLE CHECKS PASSED" : fails + " OF " + n + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
