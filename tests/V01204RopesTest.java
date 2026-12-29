package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.204 Ropes and Lights: spans, string lights, swinging lanterns, the skin gallery, cubes in hand, mipmaps, Peaceful. */
public class V01204RopesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        check("festoon lights are item 1233", MarshintineItemRegistry.get(1233) != null && MarshintineItemRegistry.get(1233).key.equals("festoon_lights") && MarshintineItemRegistry.LAST_EXTRA == 1233);
        int[] f = MarshintineCozy.recipe(new int[]{13, 371, 13}, 1, 3);
        check("rose torch, rope coil, rose torch: two festoons", f != null && f[0] == 1233 && f[1] == 2);
        check("lead, rope, chains and festoons each make a span", MarshintineRopes.styleFor(MarshintineLeads.LEAD) == 0 && MarshintineRopes.styleFor(371) == 1 && MarshintineRopes.styleFor(1223) == 2 && MarshintineRopes.styleFor(1224) == 3 && MarshintineRopes.styleFor(1233) == 4 && MarshintineRopes.styleFor(1) < 0);
        boolean back = true; for (int s = 0; s <= 4; s++) back &= MarshintineRopes.styleFor(MarshintineRopes.itemFor(s)) == s;
        check("each style gives back its item", back);
        check("fences, posts, walls and lanterns take a span", MarshintineRopes.anchorKind(67, 0, 0) == 1 && MarshintineRopes.anchorKind(45, 0, 0) == 2 && MarshintineRopes.anchorKind(66, 0, 0) == 3
                && MarshintineRopes.anchorKind(0, MarshintineLanterns.IRON_LANTERN, 0) == 4 && MarshintineRopes.anchorKind(0, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING) == 5 && MarshintineRopes.anchorKind(1, 0, 0) == 0);
        MarshintineRopes.SPANS.clear();
        check("a span can go 16 blocks", MarshintineRopes.canSpan(0, 70, 0, 16, 70, 0, 0) == null && MarshintineRopes.canSpan(0, 70, 0, 17, 70, 0, 0) != null && MarshintineRopes.canSpan(0, 70, 0, 1, 70, 0, 0) != null);
        MarshintineRopes.SPANS.add(new MarshintineRopes.Span(0, 0, 70, 0, 6, 71, 2, 4, 3));
        check("but not twice between the same ends (either way round)", MarshintineRopes.canSpan(6, 71, 2, 0, 70, 0, 0) != null && MarshintineRopes.canSpan(6, 71, 2, 0, 70, 0, 1) == null);
        MarshintineRopes.Span s = MarshintineRopes.parse(MarshintineRopes.line(MarshintineRopes.SPANS.get(0)));
        check("spans.txt keeps everything", s != null && s.ax == 0 && s.ay == 70 && s.bx == 6 && s.by == 71 && s.bz == 2 && s.style == 4 && s.bulbs == 3 && s.dim == 0);
        check("damaged or too-long lines are skipped", MarshintineRopes.parse("S 0 0 0 0 40 0 0 1 0") == null && MarshintineRopes.parse("S x") == null && MarshintineRopes.parse("S 0 0 0 0 1 0 0 9 0") == null);
        MarshintineRopes.SPANS.clear();
        check("five bulb sets", MarshintineRopes.BULBS.length == 5 && MarshintineRopes.bulbColour(1, 0) != MarshintineRopes.bulbColour(1, 1));
        double[] mid = MarshintineRopes.at(0, 70, 0, 10, 70, 0, 1.0, 0f, 0.5), end = MarshintineRopes.at(0, 70, 0, 10, 70, 0, 1.0, 0f, 1.0);
        check("a span sags in the middle and meets its ends", Math.abs(mid[1] - 69.0) < 1e-9 && Math.abs(end[0] - 10) < 1e-9 && Math.abs(end[1] - 70) < 1e-9);
        int[] ic = MarshintineRopes.iconAt(1233, 32); int n = 0; for (int v : ic) if ((v >>> 24) != 0) n++;
        check("the festoon has an icon", n > 60);

        MarshintineSwingLanterns.FOUND.clear();
        MarshintineSwingLanterns.begin();
        MarshintineSwingLanterns.found(3, 80, 5, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING);
        MarshintineSwingLanterns.found(4, 80, 5, MarshintineLanterns.COPPER_LANTERN, MarshintineLanterns.HANGING | 8);
        MarshintineSwingLanterns.publish(0, 0, 64);
        check("the mesher's hanging lanterns are noted per section", MarshintineSwingLanterns.count() == 2);
        MarshintineSwingLanterns.begin(); MarshintineSwingLanterns.publish(0, 0, 64);
        check("…and forgotten when the section has none", MarshintineSwingLanterns.count() == 0);
        check("only hanging lanterns swing", MarshintineSwingLanterns.swings(MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING) && !MarshintineSwingLanterns.swings(MarshintineLanterns.IRON_LANTERN, 0) && !MarshintineSwingLanterns.swings(MarshintineLanterns.IRON_CHAIN, MarshintineLanterns.HANGING));

        int[] px = new int[128 * 128]; Arrays.fill(px, 0xFF336699); for (int i = 0; i < 64; i++) px[i] = 0;
        int[] h = MarshintineMipmaps.half(px, 128, 128);
        check("a mip level halves the sheet and keeps solid colour", h.length == 64 * 64 && h[64 * 63] == 0xFF336699);
        int[] cut = {0xFF00FF00, 0x00000000, 0xFF00FF00, 0x00000000};
        check("a half-covered cut-out stays solid (trees don't thin out)", (MarshintineMipmaps.half(cut, 2, 2)[0] >>> 24) == 255);

        check("planks and logs from the flattened blocks are held as cubes", MarshintineGameApp.heldAsCube(921) && !MarshintineGameApp.heldAsCube(MarshintineLanterns.IRON_LANTERN) && !MarshintineGameApp.heldAsCube(5));

        MarshintineGameApp.MobEntity skel = new MarshintineGameApp.MobEntity(MarshintineHostiles.SKELETON, 0, 0, 0), coo = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.COO, 0, 0, 0);
        MarshintineGameApp.MobEntity boss = new MarshintineGameApp.MobEntity(MarshintineBosses.COLOSSUS, 0, 0, 0), led = new MarshintineGameApp.MobEntity(MarshintineHostiles.SKELETON, 0, 0, 0);
        led.leash = 1;
        MarshintineGameApp.MobEntity steed = new MarshintineGameApp.MobEntity(MarshintineLeads.SKELETON_GARRON, 0, 0, 0), mine = new MarshintineGameApp.MobEntity(MarshintineLeads.SKELETON_GARRON, 0, 0, 0); mine.bond = true;
        check("Peaceful sends monsters and wild undead steeds away", MarshintineGameApp.peacefulRemoves(skel) && MarshintineGameApp.peacefulRemoves(steed));
        check("…but not animals, bosses, led creatures or your own steed", !MarshintineGameApp.peacefulRemoves(coo) && !MarshintineGameApp.peacefulRemoves(boss) && !MarshintineGameApp.peacefulRemoves(led) && !MarshintineGameApp.peacefulRemoves(mine));

        String app = src("MarshintineGameApp.java"), mesh = src("MarshintineMeshBuilder.java"), ws = src("MarshintineSkinWorkshop.java"), menu = src("BetaMenuSystem.java"), atm = src("MarshintineAtmosphere.java"), feel = src("MarshintineMovementFeel.java"), snd = src("SoundEngine.java"), life = src("MarshintineWorldLifecycle.java");
        check("spans and lanterns tick and draw", app.contains("MarshintineRopes.tick(this, dt); MarshintineSwingLanterns.tick(this, dt);") && app.contains("MarshintineRopes.render(this); MarshintineSwingLanterns.render(this);"));
        check("the mesher leaves hanging lanterns to swing", mesh.contains("MarshintineSwingLanterns.swings(") && mesh.contains("MarshintineSwingLanterns.begin();") && mesh.contains("MarshintineSwingLanterns.publish("));
        check("spans.txt opens, saves and closes", life.contains("MarshintineRopes.open(dir)") && life.contains("MarshintineRopes.save();") && life.contains("MarshintineRopes.open(null)"));
        check("the lead is a twisted rope now", src("MarshintineLeads.java").contains("MarshintineRopes.rope(bx, by, bz, ax, ay, az"));
        check("the wardrobe opens on the gallery", menu.contains("workshop.openGallery(this)") && ws.contains("\"WEAR\", \"EDIT\", \"NEW SKIN\", \"IMPORT PNG\", \"DONE\"") && ws.contains("if (gallery) return clickGallery("));
        check("gentler view bobbing, counted once", atm.contains("s * 0.028f * a, -c * 0.032f * a") && feel.contains("return sneakEyeOffset;"));
        check("tools are chunkier in the hand", app.contains("hd.isTool()) glScalef(1f, 1f, 2.2f)"));
        check("leaves rustle softly", snd.contains("rustle(vol * 0.85") && snd.contains("two gentle low-pass stages"));
        check("the terrain atlas gets mipmaps", app.contains("MarshintineMipmaps.upload(pixels, w, h)") && src("GameOptions.java").contains("video.mipmaps"));
        check("spans tie on before wolves and ropes", src("MarshintineInputHandler.java").indexOf("MarshintineRopes.rightClick(") < src("MarshintineInputHandler.java").indexOf("app.wolfRightClick()"));
        check("no champions on Peaceful", src("InfernalChampionSystem.java").contains("if (GameOptions.effectiveDifficulty() == 0) { CHAMPIONS.clear(); return; }"));
        check("field notes count lanterns and spans", src("MarshintineFieldNotes.java").contains("\"   LANTERNS: \" + MarshintineSwingLanterns.count()"));

        System.out.println("V01204RopesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01204 ROPES CHECKS PASSED");
        System.exit(0);
    }
}
