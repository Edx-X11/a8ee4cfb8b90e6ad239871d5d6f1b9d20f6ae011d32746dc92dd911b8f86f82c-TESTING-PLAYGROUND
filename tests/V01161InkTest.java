package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.161 Ink and Colour: coloured torches, colour codes, every dye on signs, glow ink, wax. */
public class V01161InkTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        MarshintineStorage.dimension = 0;
        // ---- items ----
        check("items run to 767 or beyond", MarshintineItemRegistry.LAST_EXTRA >= 767);
        boolean reg = true, icons = true;
        for (int c = 1; c <= MarshintineInk.torches(); c++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(MarshintineInk.torchItem(c));
            reg &= d != null && d.placeableBlockId == 13 && d.placeMeta == MarshintineInk.torchMeta(c) && d.key.endsWith("_torch");
            int n = 0; for (int p : MarshintineInk.icon16(MarshintineInk.torchItem(c))) if (p != 0) n++;
            icons &= n > 12;
        }
        check("thirteen coloured torches place as torches in their colour", reg && MarshintineInk.torches() == 13);
        check("each has its own picture", icons);
        int gn = 0; for (int p : MarshintineInk.icon16(MarshintineInk.GLOW_INK)) if (p != 0) gn++;
        check("glow ink is registered with a picture", MarshintineItemRegistry.get(767) != null && "glow_ink".equals(MarshintineItemRegistry.get(767).key) && gn > 30);

        // ---- torch state ----
        check("plain torches keep their states", MarshintineInk.torchColour(0) == 0 && MarshintineInk.torchColour(4) == 0 && MarshintineInk.torchColour(8) == 0);
        int m = MarshintineInk.torchMeta(7) | 3;
        check("a coloured wall torch keeps its colour and its wall", MarshintineInk.torchColour(m) == 7 && MarshintineBlockStates.mount(m) == 3);
        check("and a burnt one too", MarshintineInk.torchColour(m | MarshintineLamps.BURNT) == 7);

        // ---- light ----
        int em = MarshintineLamps.emitAs(13, MarshintineInk.torchMeta(8));
        check("a coloured torch gives off its own light", MarshintineLamps.encoded(em) && MarshintineLamps.levelOf(em) == 14 && MarshintineLamps.colourOf(em) == 10);
        check("as far as a rose torch", Math.abs(MarshintineLamps.radius(em) - 8.5f) < 1e-6);
        check("a plain torch keeps the rose torch's warm light", MarshintineLamps.emitAs(13, 0) == 0);
        check("a burnt-out coloured torch gives none", MarshintineLamps.emitAs(13, MarshintineInk.torchMeta(8) | MarshintineLamps.BURNT) == 0);
        float[] blue = MarshintineLamps.rgbOf(em);
        check("the blue torch's light is blue", blue != null && blue[2] > blue[0] && blue[2] > blue[1]);
        boolean slots = true;
        for (int c = 1; c <= 13; c++) { int s = MarshintineLamps.colourSlot(MarshintineLamps.emitAs(13, MarshintineInk.torchMeta(c))); slots &= s >= 0 && s < MarshintineLightColours.SLOTS; }
        check("every torch colour finds a light colour", slots);
        check("a coloured torch drops itself", MarshintineLamps.dropFor(13, MarshintineInk.torchMeta(5)) == MarshintineInk.torchItem(5) && MarshintineLamps.dropFor(13, 0) == -1 && MarshintineLamps.dropFor(13, MarshintineInk.torchMeta(5) | MarshintineLamps.BURNT) == MarshintineLamps.STICK);

        // ---- recipes ----
        check("a torch and a scarlet dye make a scarlet torch", Arrays.equals(MarshintineInk.recipe(new int[]{13, 699}, 1, 2), new int[]{MarshintineInk.torchItem(1), 1}));
        check("either way round, side by side or stacked", Arrays.equals(MarshintineInk.recipe(new int[]{712, 13}, 2, 1), new int[]{MarshintineInk.torchItem(8), 1}));
        check("sea cyan finds cyan or teal", MarshintineInk.torchFor(283) == 6 || MarshintineInk.torchFor(283) == 7);
        check("gorse yellow finds gold", MarshintineInk.torchFor(688) == 3);
        check("bone white finds white", MarshintineInk.torchFor(681) == 12);
        check("eight torches round a dye make eight", Arrays.equals(MarshintineInk.recipe(new int[]{13, 13, 13, 13, 722, 13, 13, 13, 13}, 3, 3), new int[]{MarshintineInk.torchItem(5), 8}));
        check("a coloured torch can be dyed again", Arrays.equals(MarshintineInk.recipe(new int[]{MarshintineInk.torchItem(1), 712}, 1, 2), new int[]{MarshintineInk.torchItem(8), 1}));
        check("no dye, no torch", MarshintineInk.recipe(new int[]{13, 12}, 1, 2) == null && MarshintineInk.recipe(new int[]{3, 712}, 1, 2) == null);
        check("glow ink: glimmer dust and charcoal, for two", Arrays.equals(MarshintineInk.recipe(new int[]{508, 27}, 1, 2), new int[]{767, 2}) && Arrays.equals(MarshintineInk.recipe(new int[]{27, 508}, 2, 1), new int[]{767, 2}));
        boolean allDyes = true;
        for (MarshintineDyes.Dye d : MarshintineDyes.ALL) allDyes &= MarshintineInk.torchFor(d.id()) >= 1;
        check("every one of the fifty dyes colours a torch", allDyes);

        // ---- colour codes ----
        List<MarshintineInk.Run> r = MarshintineInk.runs("&cRED &aGREEN&r plain");
        check("codes split text into coloured runs", r.size() == 3 && r.get(0).text().equals("RED ") && r.get(0).rgb() == MarshintineInk.CODES[12] && r.get(1).rgb() == MarshintineInk.CODES[10] && r.get(2).rgb() == -1);
        check("codes take no room", MarshintineInk.visible("&cRED") == 3 && MarshintineInk.plain("&4A&fB").equals("AB"));
        check("an & that is no code stays", MarshintineInk.plain("inn & well").equals("inn & well") && MarshintineInk.plain("&zz").equals("&zz"));
        check("upper-case codes work", MarshintineInk.runs("&AX").get(0).rgb() == MarshintineInk.CODES[10]);
        check("a line keeps fifteen letters and all its codes", MarshintineInk.clip("&c123456789012345678", 15).equals("&c123456789012345") && MarshintineInk.visible(MarshintineInk.clip("&a&b&cABCDEFGHIJKLMNOP", 15)) == 15);
        check("sign lines are cut by what shows", MarshintineSigns.decodeLines("4|&aWELCOME TO THE GLEN")[0].equals("&aWELCOME TO THE "));
        check("sixteen code colours", MarshintineInk.CODES.length == 16);

        // ---- sign colours ----
        String hex = MarshintineInk.withField("4|HELLO", "#3EAA6E");
        float[] ink = MarshintineInk.signInk(hex);
        check("any dye's colour goes on a sign", hex.equals("4,#3EAA6E|HELLO") && Math.abs(ink[1] - 0xAA / 255f) < 1e-4);
        check("the facing survives", MarshintineSigns.decodeFacing(hex) == 4);
        check("the table's inks still read", MarshintineInk.signInk("4,2|X")[0] == MarshintineWriting.inkOf(2)[0]);
        check("a plain sign has the dark ink", MarshintineInk.signInk("4|X")[0] < 0.2f);
        check("rewriting keeps the colour field", MarshintineInk.colourField(hex).equals("#3EAA6E") && MarshintineInk.withField("5|A", MarshintineInk.colourField(hex)).equals("5,#3EAA6E|A"));

        // ---- glow and wax ----
        Path realm = Files.createTempDirectory("ink161");
        MarshintineInk.open(realm);
        String k = MarshintineSigns.key(4, 70, 4);
        MarshintineInk.setFlag(k, MarshintineInk.GLOW);
        check("glow ink makes a sign glow", MarshintineInk.glows(k) && !MarshintineInk.waxed(k));
        MarshintineInk.setFlag(k, MarshintineInk.WAXED);
        check("wax seals it, and it still glows", MarshintineInk.glows(k) && MarshintineInk.waxed(k));
        MarshintineInk.open(null);
        check("closing forgets", MarshintineInk.count() == 0);
        MarshintineInk.open(realm);
        check("both come back from the save", MarshintineInk.glows(k) && MarshintineInk.waxed(k));
        MarshintineSigns signs = new MarshintineSigns();
        signs.texts.put(k, "4|X");
        signs.remove(4, 70, 4);
        check("a broken sign takes its glow and wax with it", !MarshintineInk.glows(k) && MarshintineInk.count() == 0);
        MarshintineInk.open(null);
        MarshintineStorage.dimension = 2;
        check("signs in other worlds keep their own", !MarshintineSigns.key(4, 70, 4).equals(k));
        MarshintineStorage.dimension = 0;
        check("lightless default is full light", MarshintineInk.lightAt(0, 0, 0) == 1f);

        System.out.println(fail == 0 ? "ALL " + pass + " INK AND COLOUR CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
