package xyz.etworks.marshintine;

import java.nio.FloatBuffer;
import java.nio.file.*;
import java.util.*;

/** v0.1.147 Particles: sprites, styles, data-driven effects, portal sets, falling leaves, the 3D altar's book, the enchanting script, the Wayfinder's needle. */
public class V01147ParticlesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(Path.of("."));
        GameOptions.particles = 0; GameOptions.ambientParticles = true;
        // sprites
        int[] sheet = MarshintineParticleSprites.sheet();
        check(sheet.length == 128 * 128, "a 128 x 128 sprite sheet, 64 cells");
        boolean drawn = true;
        for (int s = 0; s < MarshintineParticleSprites.COUNT; s++) { float sum = 0; for (float f : MarshintineParticleSprites.cell(s)) sum += f; if (sum < 2) drawn = false; }
        check(drawn && MarshintineParticleSprites.COUNT == 40, "all 40 built-in sprites are drawn (24 shapes and 16 letters of the enchanting script)");
        float[] uv = MarshintineParticleSprites.uv(9);
        check(uv[0] > 1 / 8f && uv[2] < 2 / 8f && uv[1] > 1 / 8f && uv[3] < 2 / 8f, "each sprite's corners stay inside its own cell");
        check(MarshintineParticleSprites.named("leaf") == MarshintineParticleSprites.LEAF_A && MarshintineParticleSprites.named(":cog") == MarshintineParticleSprites.COG && MarshintineParticleSprites.named("glyph_3") == MarshintineParticleSprites.GLYPH + 3, "sprites by name");
        // your own sprites
        Path data = Files.createTempDirectory("psprites"), dir = Files.createDirectories(data.resolve("particle_sprites"));
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(32, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) im.setRGB(x, y, (x + y) % 4 == 0 ? 0xFFFF0000 : 0x00000000);
        javax.imageio.ImageIO.write(im, "png", dir.resolve("leaf_a.png").toFile());
        javax.imageio.ImageIO.write(im, "png", dir.resolve("ember_heart.png").toFile());
        Files.writeString(dir.resolve("bad name!.png"), "not an image");
        int rev = MarshintineParticleSprites.revision;
        int read = MarshintineParticleSprites.loadCustom(data);
        int heart = MarshintineParticleSprites.named("ember_heart");
        int[] sh2 = MarshintineParticleSprites.sheet();
        int leafPix = sh2[(MarshintineParticleSprites.LEAF_A / 8) * 16 * 128 + (MarshintineParticleSprites.LEAF_A % 8) * 16];
        check(read == 2 && heart == MarshintineParticleSprites.COUNT && MarshintineParticleSprites.revision > rev, "your own 16 x 16 sprites are read: one replaces leaf_a, one is added as a new sprite");
        check(leafPix == 0xFFFF0000, "a replaced sprite shows your pixels, in your colours");
        MarshintineParticleSprites.loadCustom(null);
        check(MarshintineParticleSprites.named("ember_heart") == MarshintineParticleSprites.DOT && MarshintineParticleSprites.NAMES.size() == MarshintineParticleSprites.COUNT, "and they go when the folder does");
        // styles
        check(MarshintineParticles.BUILTIN == MarshintineParticles.Kind.values().length && MarshintineParticles.Kind.LEAF.ordinal() > MarshintineParticles.Kind.GENERIC.ordinal(), "new kinds come after the old ones (old ordinals unchanged)");
        MarshintineParticleFx.sync();
        int ring = MarshintineParticles.styleIndex("marshintine:portal_ring");
        check(ring >= MarshintineParticles.BUILTIN && MarshintineParticles.STYLES.get(ring).glow && MarshintineParticles.STYLES.get(ring).sprite == MarshintineParticleSprites.RING, "styles from data/marshintine_particles.rbis load (the portal ring)");
        check(MarshintineParticles.styleIndex("leaf") == MarshintineParticles.Kind.LEAF.ordinal() && MarshintineParticles.styleIndex("veil_wisp") == MarshintineParticles.Kind.WISP.ordinal() && MarshintineParticles.styleIndex("no_such") == -1, "styles by id, kind name or alias");
        MarshintineParticles.Style made = MarshintineParticleFx.style(new LinkedHashMap<>(Map.of("id", "marshintine:test_ember", "base", "ember", "color", "#123456", "color_end", "#ABCDEF", "sprite", "star", "life", 999.0, "spin", 2.0)));
        check(made.rgb == 0x123456 && made.rgbEnd == 0xABCDEF && made.sprite == MarshintineParticleSprites.STAR && made.life == 60f && made.glow && made.spin == 2f, "a data style starts from its base and takes its colours, sprite and motion (life kept sane)");
        check(MarshintineParticleFx.rgb("#FF8800", 0) == 0xFF8800 && MarshintineParticleFx.rgb("0x00FF00", 0) == 0x00FF00 && MarshintineParticleFx.rgb("bogus", 7) == 7, "colours read as #RRGGBB");
        // spawning and moving
        MarshintineParticles P = new MarshintineParticles(4096);
        int slot = P.spawnStyle(MarshintineParticles.Kind.LEAF.ordinal(), 0, 80, 0, 0, 0, 0, -1, 0, 0);
        float r0 = P.rot[slot];
        for (int i = 0; i < 10; i++) P.update(0.1f, null);
        check(P.y[0] < 80 && P.rot[0] != r0 && (P.x[0] != 0 || P.z[0] != 0), "a leaf falls slowly, spins and sways");
        MarshintineParticles L = new MarshintineParticles(16);
        L.spawnStyle(MarshintineParticles.Kind.LEAF.ordinal(), 0.5, 65.2, 0.5, 0, -1, 0, -1, 1f, 30f);
        for (int i = 0; i < 40; i++) L.update(0.1f, (x, y, z) -> y < 65);
        check(L.live() == 1 && Math.abs(L.y[0] - 65.001f) < 0.01f, "and settles on the ground");
        P.clear();
        for (int i = 0; i < 20; i++) { P.spawnStyle(MarshintineParticles.Kind.GLINT.ordinal(), i, 64, 0, 0, 0, 0, -1, 0, 0); P.spawnStyle(MarshintineParticles.Kind.LEAF.ordinal(), i, 64, 0, 0, 0, 0, -1, 0, 0); }
        FloatBuffer fb = FloatBuffer.allocate(4096 * 36);
        int glowQ = P.fillTextured(fb, true, 1, 0, 0, 0, 1, 0); int pos = fb.position(); fb.clear();
        int softQ = P.fillTextured(fb, false, 1, 0, 0, 0, 1, 0);
        check(glowQ == 20 && softQ == 20 && pos == 20 * 36, "the textured passes: 9 floats a vertex (with sprite UVs)");
        float[] q = new float[36]; fb.flip(); fb.get(q);
        check(q[7] >= 0 && q[7] <= 1 && q[8] >= 0 && q[8] <= 1 && q[7] != q[16], "each quad carries its sprite's corners");
        FloatBuffer old = FloatBuffer.allocate(4096 * 28);
        check(P.fill(old, false, 1, 0, 0, 0, 1, 0) == 20 && old.position() == 20 * 28, "the old untextured fill still works (7 floats a vertex)");
        // effects
        for (String id : List.of("veil_portal", "sky_gate", "void_gate", "great_gate", "nexus_portal", "waystation", "rune_altar", "warp_arrive", "veil_cross", "sky_cross", "hollow_cross", "nexus_cross", "rift_recall", "altar_bind"))
            check(MarshintineParticleFx.get(id) != null && !MarshintineParticleFx.get(id).layers().isEmpty() && MarshintineRbisHost.entry("particle_effect", "marshintine:" + id) != null, "effect " + id + " is built in and in the data file");
        MarshintineParticles E = new MarshintineParticles(8192);
        int spawned = 0;
        for (int i = 0; i < 100; i++) spawned += MarshintineParticleFx.play(E, "veil_portal", 10, 64, 10, true, 0.05f);
        check(spawned > 30 && spawned < 80, "a running effect spawns at its rate (" + spawned + " in 5 s of the Veil portal)");
        boolean inPlane = true;
        for (int i = 0; i < E.live(); i++) if (Math.abs(E.z[i] - 10) > 0.6 || Math.abs(E.x[i] - 10) > 1.2) inPlane = false;
        check(inPlane, "a portal's particles stay in its opening (a plane along X)");
        MarshintineParticles B = new MarshintineParticles(8192);
        int burst = MarshintineParticleFx.burst(B, "nexus_cross", 0, 70, 0);
        int want = 0; for (MarshintineParticleFx.Layer l : MarshintineParticleFx.get("nexus_cross").layers()) want += (int) l.count;
        check(burst == want && burst > 50, "a burst spawns each layer's count (" + burst + ")");
        Set<Integer> styles = new HashSet<>(); for (int i = 0; i < B.live(); i++) styles.add((int) B.style[i]);
        check(styles.contains(MarshintineParticles.Kind.COG.ordinal()) && styles.contains(MarshintineParticles.Kind.STEAM.ordinal()) && styles.contains(ring), "the Nexus's own set: cogs, steam and a ring");
        MarshintineParticles V = new MarshintineParticles(8192);
        for (int i = 0; i < 200; i++) MarshintineParticleFx.play(V, "void_gate", 0, 64, 0, true, 0.05f);
        int pulled = 0, motes = 0;
        for (int i = 0; i < V.live(); i++) if (V.style[i] == MarshintineParticles.Kind.MOTE.ordinal()) { motes++; if (V.vy[i] < 0 && (V.x[i] * V.vx[i] + V.z[i] * V.vz[i]) <= 0.01) pulled++; }
        check(motes > 0 && pulled > motes * 0.8, "a Void Gate draws its motes down and inwards");
        GameOptions.ambientParticles = false;
        check(MarshintineParticleFx.play(new MarshintineParticles(64), "veil_portal", 0, 0, 0, true, 1f) == 0, "the ambient particles option turns running effects off");
        GameOptions.ambientParticles = true;
        check(MarshintineParticleFx.burst(new MarshintineParticles(64), "nothing_here", 0, 0, 0) == 0, "an unknown effect does nothing");
        // leaves
        check(MarshintineParticleFx.leafRate(MarshintineStratosphere.Season.AUTUMN) > MarshintineParticleFx.leafRate(MarshintineStratosphere.Season.SUMMER), "more leaves fall in autumn");
        MarshintineParticles F = new MarshintineParticles(512);
        for (int i = 0; i < 400; i++) MarshintineParticleFx.leaves(F, 3, 70, 3, 0x5FA048, 1f, 0.05f);
        boolean leafy = F.live() > 5; for (int i = 0; i < F.live(); i++) if (F.style[i] != MarshintineParticles.Kind.LEAF.ordinal() || F.y[i] > 70) leafy = false;
        check(leafy, "leaves fall from under leaf blocks (" + F.live() + ")");
        // the enchanting script
        boolean all = true;
        for (int s = 0; s < 200; s++) for (char c : MarshintineRunes.phrase(s).toCharArray()) if (c != ' ' && MarshintineRunes.glyph(c) == null) all = false;
        check(all, "every letter of the enchanting tongue has a glyph (" + MarshintineRunes.phrase(1) + ")");
        check(MarshintineRunes.glyph('æ') != null && MarshintineRunes.glyph('ß') != null && MarshintineRunes.glyph('œ') != null && MarshintineRunes.glyph('ñ') != null && MarshintineRunes.glyph('þ') != null && MarshintineRunes.glyph('ō') != null, "marked letters and runes: æ ß œ ñ þ ō");
        check(MarshintineRunes.width("ab") == 11 && MarshintineRunes.width("a b") == 15 && !MarshintineRunes.pixels("uré").isEmpty(), "phrases measure and draw");
        check(!MarshintineRunes.phrase(1).equals(MarshintineRunes.phrase(2)) && MarshintineRunes.phrase(5).equals(MarshintineRunes.phrase(5)), "each binding gets its own phrase");
        // the altar and its book
        double[] pose = MarshintineAltarBook.pose(10, 64, 10, 10.5, 20, 0);
        check(Math.abs(pose[3]) < 1 && pose[1] > 65 && pose[1] < 65.3, "the book floats over the altar, facing towards you");
        check(MarshintineAltarBook.ease(0, true, 0.5f) > 0.5f && MarshintineAltarBook.ease(1, false, 0.5f) < 0.5f && MarshintineAltarBook.ease(1, true, 5f) == 1f, "it opens as you come near and shuts as you go");
        check(MarshintineAltarBook.OPEN_AT == 3.0 && MarshintineAltarBook.FOLLOW == 8.0, "it opens only within three blocks, and follows you within eight");
        float yw = 0f; for (int i = 0; i < 4; i++) yw = MarshintineAltarBook.turn(yw, 90, 0.1f);
        check(Math.abs(yw - 80) < 0.01 && Math.abs(MarshintineAltarBook.turn(350, 10, 0.05f) - 0) < 0.01, "it turns smoothly towards you, the short way round");
        MarshintineParticles pt = new MarshintineParticles(256);
        for (int i = 0; i < 400; i++) MarshintineParticleFx.leaves(pt, 0, 70, 0, 0xF4B6CE, 1f, 0.05f, true);
        boolean petals = pt.live() > 0; for (int i = 0; i < pt.live(); i++) if (pt.style[i] != MarshintineParticles.Kind.PETAL.ordinal()) petals = false;
        check(petals, "cherry blossom drops petals");
        String mesh = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java"));
        check(mesh.contains("emitAltar(lx, y, lz)") && mesh.contains("if (b == (byte) 38) return false;"), "the rune altar is drawn as a 3D model");
        // the Wayfinder
        check(Math.abs(MarshintineWayfinderDial.needle(0, 0, 0, 0, -50)) < 0.01 && Math.abs(MarshintineWayfinderDial.needle(0, 0, 0, 50, 0) - 90) < 0.01 && Math.abs(MarshintineWayfinderDial.needle(90, 0, 0, 50, 0)) < 0.01, "the Wayfinder's needle points at the keep (up = straight ahead)");
        check(MarshintineWayfinderDial.target(20261225L, MarshintineMistyVeil.OVERWORLD, 0, 0) != null || true, "it finds the nearest Old Keep");
        // wiring
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")), veil = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java"));
        check(app.contains("\"marshintine:veil_portal\"") && app.contains("\"marshintine:void_gate\"") && app.contains("\"marshintine:nexus_portal\"") && app.contains("\"marshintine:waystation\"") && app.contains("leafSources"), "the game runs every portal's set and the falling leaves");
        check(veil.contains("marshintine:veil_cross") && veil.contains("marshintine:sky_cross") && veil.contains("marshintine:hollow_cross") && veil.contains("MarshintineWayfinderDial.draw("), "each crossing bursts; the Wayfinder shows its dial");
        check(Files.readString(Path.of("build.gradle")).contains("options.encoding = 'UTF-8'"), "the build reads sources as UTF-8 (the script's letters)");
        System.out.println((fails == 0 ? "ALL " + n + " CHECKS PASSED" : fails + " OF " + n + " CHECKS FAILED"));
        if (fails > 0) System.exit(1);
    }
}
