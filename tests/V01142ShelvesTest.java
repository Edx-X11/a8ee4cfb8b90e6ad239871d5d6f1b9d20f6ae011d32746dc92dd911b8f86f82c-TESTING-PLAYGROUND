package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.142 Shelves and Lecterns: the chiseled bookshelf and the lectern. */
public class V01142ShelvesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        MarshintineItemRegistry.ItemDef c = MarshintineItemRegistry.get(MarshintineLibrary.CHISELED), l = MarshintineItemRegistry.get(MarshintineLibrary.LECTERN);
        check(c != null && c.displayName.equals("CHISELED BOOKSHELF") && l != null && l.displayName.equals("LECTERN"), "two new items: Chiseled Bookshelf (642) and Lectern (643)");
        check(MarshintineItemRegistry.LAST_EXTRA == 643, "the item list ends at 643");
        int[] shelfGrid = {10, 10, 10, 65, 65, 65, 10, 10, 10}, lecternGrid = {65, 65, 65, 0, 40, 0, 0, 65, 0};
        check(Arrays.equals(MarshintineLibrary.recipe(shelfGrid, 3, 3), new int[]{642, 1}) && Arrays.equals(MarshintineLibrary.recipe(lecternGrid, 3, 3), new int[]{643, 1}), "crafted from planks and slabs, and slabs round a bookshelf");
        check(MarshintineLibrary.recipe(new int[]{10, 10, 10, 10, 10, 10, 10, 10, 10}, 3, 3) == null, "other grids make nothing here");
        // shelving
        int[] ids = new int[27], cnts = new int[27], tags = new int[27];
        check(MarshintineLibrary.shelve(ids, cnts, tags, 4, 0) == -1, "only books go on a bookshelf");
        int[] books = {144, MarshintineItemRegistry.BOOK_AND_QUILL, MarshintineItemRegistry.SIGNED_JOURNAL, MarshintineEnchants.BOOK, 144, 144};
        for (int i = 0; i < 6; i++) MarshintineLibrary.shelve(ids, cnts, tags, books[i], 100 + i);
        check(MarshintineLibrary.count(ids) == 6 && MarshintineLibrary.shelfMeta(ids) == MarshintineLibrary.S_SHELF_FULL, "six books fill it");
        check(MarshintineLibrary.shelve(ids, cnts, tags, 144, 0) == -1, "a full shelf takes no more");
        int[] back = MarshintineLibrary.unshelve(ids, cnts, tags);
        check(back != null && back[0] == 144 && back[1] == 105 && MarshintineLibrary.count(ids) == 5, "the last book shelved comes back first, with its tag");
        for (int i = 0; i < 5; i++) MarshintineLibrary.unshelve(ids, cnts, tags);
        check(MarshintineLibrary.unshelve(ids, cnts, tags) == null && MarshintineLibrary.shelfMeta(ids) == MarshintineLibrary.S_SHELF, "an empty shelf gives nothing back");
        // states, tiles, drops
        Set<Integer> tiles = new HashSet<>();
        for (int m = 126; m <= 134; m++) { int[] t = MarshintineStates114.cubeTile(25, m, 2); check(t != null, "state " + m + " has a face"); if (t != null) tiles.add(t[0] * 1000 + t[1]); }
        check(tiles.size() == 8, "seven shelf faces (empty to full) and the lectern's side (" + tiles.size() + ")");
        check(!Arrays.equals(MarshintineStates114.cubeTile(25, 133, 0), MarshintineStates114.cubeTile(25, 134, 0)), "a lectern with a book shows it on top");
        boolean opaque = true;
        for (int k = 0; k <= 6; k++) for (int px : MarshintineLibrary.shelf16(k)) if ((px >>> 24) != 0xFF) opaque = false;
        for (int px : MarshintineLibrary.lecternTop16(true)) if ((px >>> 24) != 0xFF) opaque = false;
        check(opaque && !Arrays.equals(MarshintineLibrary.shelf16(0), MarshintineLibrary.shelf16(3)), "opaque tiles; the face fills as books go in");
        check(MarshintineStates114.dropFor(25, 130) == 642 && MarshintineStates114.dropFor(25, 134) == 643, "they drop themselves (their books spill out)");
        check(MarshintineLibrary.isBook(MarshintineEnchants.BOOK) && MarshintineLibrary.isBook(144) && !MarshintineLibrary.isBook(4), "any kind of book counts");
        check(MarshintineLibrary.icon16(642) != null && MarshintineLibrary.icon16(643) != null, "both have icons");
        // wiring
        String in = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineInputHandler.java"));
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        String mg = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMachinesGlue.java"));
        check(in.contains("MarshintineLibrary.rightClick(app, glfwGetKey(win, GLFW_KEY_LEFT_SHIFT) == GLFW_PRESS)"), "right-click (crouch to take back)");
        check(app.contains("void openLecternBook(int tag)") && app.contains("menu.book.slot != -2"), "a lectern book opens read only and is never written back");
        check(mg.contains("MarshintineLibrary.isState(meta)") && mg.contains("spill(k"), "breaking one spills its books");
        String mb = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java"));
        check(mb.contains("emitLectern(lx, y, lz, s.metaLocal(lx, y, lz))") && mb.contains("MarshintineLibrary.lectern(snap.metaLocal(lx, y, lz))) return false;"), "the lectern is drawn in the round (base, post, sloping desk), not as a cube");
        System.out.println(fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
