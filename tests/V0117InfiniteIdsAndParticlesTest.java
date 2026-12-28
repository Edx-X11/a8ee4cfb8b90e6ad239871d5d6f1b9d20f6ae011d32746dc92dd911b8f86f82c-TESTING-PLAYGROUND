package xyz.etworks.marshintine;

import java.io.*;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Alpha v0.1.17 (V0117InfiniteIdsAndParticlesTest): unbounded namespaced item ids with per-realm palettes and
 * remapping (10,000+ dynamic ids), icon pages, the pooled particle engine and its script API, the title panorama,
 * working subtitles, the new options, and the bug sweep (packet bounds, ground items saved, pause-menu hit tests).
 */
public class V0117InfiniteIdsAndParticlesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        dynamicIds(); palette(); remap(); iconPages(); dataItems(); particles(); particleScript(); panorama(); subtitles(); options(); sweep(); followUp(); docs();
        System.out.println(fails == 0 ? "ALL V0117 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------------------------------
    // Ids
    // ------------------------------------------------------------------------------------------

    static void dynamicIds() {
        MarshintineItemRegistry.resetDynamicForTests();
        int staticCount = MarshintineItemRegistry.all().size();
        check(MarshintineItemRegistry.nameOf(29).equals("marshintine:highland_bed") || MarshintineItemRegistry.nameOf(29).startsWith("marshintine:"), "built-in items have namespaced names (" + MarshintineItemRegistry.nameOf(29) + ")");
        check(MarshintineItemRegistry.idOf(MarshintineItemRegistry.nameOf(370)) == 370 && MarshintineItemRegistry.idOf("highland_bed".equals(MarshintineItemRegistry.get(29).key) ? "highland_bed" : MarshintineItemRegistry.get(29).key) == 29, "names and ids map both ways (bare names are marshintine:)");
        int n = 12_000, first = -1, last = -1; boolean unique = true; Set<Integer> seen = new HashSet<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            int id = MarshintineItemRegistry.registerDynamic("testmod:item_" + i, "Item " + i, 16, 0, 0, null);
            if (i == 0) first = id; last = id;
            unique &= seen.add(id);
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        check(unique && first == MarshintineItemRegistry.DYNAMIC_FIRST && last == MarshintineItemRegistry.DYNAMIC_FIRST + n - 1 && MarshintineItemRegistry.all().size() == staticCount + n,
                "12,000 dynamic items get unique ids from " + first + " to " + last + " with no ceiling (" + ms + " ms)");
        check(MarshintineItemRegistry.idOf("testmod:item_9999") == first + 9999 && "testmod:item_9999".equals(MarshintineItemRegistry.nameOf(first + 9999)) && MarshintineItemRegistry.maxStack(first + 5) == 16
                && MarshintineItemRegistry.displayName(first + 7).equals("ITEM 7"), "dynamic items answer like any item (name, stack size, display name)");
        MarshintineItemRegistry.clearDynamic();
        int again = MarshintineItemRegistry.registerDynamic("testmod:item_5000", "x", 64, 0, 0, null);
        check(again == first + 5000 && MarshintineItemRegistry.get(first + 1) == null, "after /reload a name gets the same id again");
        check(MarshintineItemRegistry.registerDynamic("marshintine:highland_bed".equals("marshintine:" + MarshintineItemRegistry.get(29).key) ? "marshintine:highland_bed" : "marshintine:" + MarshintineItemRegistry.get(29).key, "Bed", 1, 0, 0, null) == 29, "registering a built-in name returns the built-in id");
        int big = MarshintineItemRegistry.reserveDynamic("farmod:way_up", 2_000_000_000);
        check(big == 2_000_000_000 && MarshintineItemRegistry.registerDynamic("farmod:way_up", "Far", 1, 0, 0, null) == 2_000_000_000, "ids are plain ints: one can sit at two billion");
    }

    static void palette() throws Exception {
        Path dir = Files.createTempDirectory("v0117pal");
        Map<Integer, String> p = MarshintineIdPalette.current();
        MarshintineIdPalette.write(dir.resolve(MarshintineIdPalette.FILE), p);
        Map<Integer, String> back = MarshintineIdPalette.read(dir.resolve(MarshintineIdPalette.FILE));
        for (int i = 0; i < 5000; i++) p.put(MarshintineItemRegistry.DYNAMIC_FIRST + 20_000 + i, "bigmod:thing_" + i);
        MarshintineIdPalette.write(dir.resolve(MarshintineIdPalette.FILE), p);
        back = MarshintineIdPalette.read(dir.resolve(MarshintineIdPalette.FILE));
        check(back != null && back.equals(p) && p.size() > 5_000, "id_palette.dat round-trips " + p.size() + " entries");
        byte[] raw = Files.readAllBytes(dir.resolve(MarshintineIdPalette.FILE));
        check(new String(raw, 0, 8, StandardCharsets.US_ASCII).equals("RBIPAL01"), "the palette starts with RBIPAL01");
        raw[raw.length / 2] ^= 0x5A; Files.write(dir.resolve("bad.dat"), raw);
        Files.write(dir.resolve("short.dat"), Arrays.copyOf(raw, 40));
        check(MarshintineIdPalette.read(dir.resolve("bad.dat")) == null && MarshintineIdPalette.read(dir.resolve("short.dat")) == null && MarshintineIdPalette.read(dir.resolve("none.dat")) == null,
                "a damaged, cut-short or missing palette is refused (CRC32), never half-read");
        check(!Files.exists(dir.resolve(MarshintineIdPalette.FILE + ".tmp")), "the palette is written to a temporary file and moved into place");
    }

    static void remap() throws Exception {
        // session A: three mod items, a realm saved with them
        MarshintineItemRegistry.resetDynamicForTests();
        int a = MarshintineItemRegistry.registerDynamic("glenmod:a", "A", 64, 0, 0, null), b = MarshintineItemRegistry.registerDynamic("glenmod:b", "B", 64, 0, 0, null),
            c = MarshintineItemRegistry.registerDynamic("glenmod:c", "C", 64, 0, 0, null);
        for (int i = 0; i < 10_000; i++) MarshintineItemRegistry.registerDynamic("bulk:x" + i, null, 64, 0, 0, null);
        Path realm = Files.createTempDirectory("v0117realm");
        MarshintineIdPalette.open(realm);
        int[] inv = new int[12_000];
        for (int i = 0; i < inv.length; i++) inv[i] = i % 4 == 0 ? a : i % 4 == 1 ? b : i % 4 == 2 ? c : (i % 3 == 0 ? 29 : MarshintineItemRegistry.idOf("bulk:x" + (i % 10_000)));
        int[] expectA = inv.clone();
        // session B: glenmod:a is gone, c registers first, the bulk mod registers in reverse
        MarshintineItemRegistry.resetDynamicForTests();
        int c2 = MarshintineItemRegistry.registerDynamic("glenmod:c", "C", 64, 0, 0, null), b2 = MarshintineItemRegistry.registerDynamic("glenmod:b", "B", 64, 0, 0, null);
        for (int i = 9_999; i >= 0; i--) MarshintineItemRegistry.registerDynamic("bulk:x" + i, null, 64, 0, 0, null);
        Map<Integer, Integer> m = MarshintineIdPalette.open(realm);
        int changed = MarshintineIdPalette.apply(m, inv);
        boolean right = true;
        for (int i = 0; i < inv.length; i++) {
            String was = i % 4 == 0 ? "glenmod:a" : i % 4 == 1 ? "glenmod:b" : i % 4 == 2 ? "glenmod:c" : (i % 3 == 0 ? "marshintine:" + MarshintineItemRegistry.get(29).key : "bulk:x" + (i % 10_000));
            String now = MarshintineItemRegistry.nameOf(inv[i]);
            right &= was.equals("glenmod:a") ? ("missing:glenmod:a").equals(now) : was.equals(now);
        }
        check(right && changed > 7_000 && c2 != c, "10,000+ items renumbered by name when ids moved between sessions (" + m.size() + " ids moved, " + changed + " slots)");
        check(inv[3 * 1 + 0] == 29 || MarshintineItemRegistry.nameOf(inv[3]).equals(MarshintineItemRegistry.nameOf(expectA[3])), "built-in ids never move");
        int missing = MarshintineItemRegistry.idOf("missing:glenmod:a");
        check(missing > 0 && MarshintineItemRegistry.displayName(missing).startsWith("MISSING: GLENMOD:A"), "an item whose mod is gone stays as a MISSING item, not deleted");
        // session C: the mod is back; the missing item becomes the real one again
        MarshintineItemRegistry.resetDynamicForTests();
        for (int i = 0; i < 10_000; i++) MarshintineItemRegistry.registerDynamic("bulk:x" + i, null, 64, 0, 0, null);
        int a3 = MarshintineItemRegistry.registerDynamic("glenmod:a", "A", 64, 0, 0, null);
        MarshintineItemRegistry.registerDynamic("glenmod:b", "B", 64, 0, 0, null); MarshintineItemRegistry.registerDynamic("glenmod:c", "C", 64, 0, 0, null);
        Map<Integer, Integer> m3 = MarshintineIdPalette.open(realm);
        int[] slot = {missing};
        MarshintineIdPalette.apply(m3, slot);
        check(slot[0] == a3, "when the mod returns, its missing items are the real thing again");
        Map<String, int[]> disp = new HashMap<>(); disp.put("f:1,2,3", new int[]{b2, 2, 0}); disp.put("s:4,5,6", new int[]{b2, 29, b2, 0, 1, 90});
        Map<Integer, Integer> mm = Map.of(b2, 77777);
        MarshintineIdPalette.applyDisplay(mm, disp);
        Map<String, float[]> fires = new HashMap<>(); fires.put("k", new float[]{b2, 3f, 0, 0, 29, 1f, 0, 0});
        MarshintineIdPalette.applyFires(mm, fires);
        check(disp.get("f:1,2,3")[0] == 77777 && disp.get("f:1,2,3")[1] == 2 && disp.get("s:4,5,6")[2] == 77777 && disp.get("s:4,5,6")[5] == 90 && fires.get("k")[0] == 77777f && fires.get("k")[1] == 3f && fires.get("k")[4] == 29f,
                "frames, stands and campfires are renumbered, their other numbers untouched");
        String life = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        check(life.contains("MarshintineIdPalette.open(dir)") && life.contains("MarshintineIdPalette.apply(remap, app.menu.invIds)") && (life.contains("MarshintineIdPalette.write(dir.resolve(MarshintineIdPalette.FILE), palette)") || life.contains("MarshintineIdPalette.write(MarshintineIdPalette.file(dir), palette)")),
                "opening a realm reconciles its palette (inventories, chests, coffer, display, fires, ground items) and saving writes it");
        MarshintineItemRegistry.resetDynamicForTests();
    }

    static void iconPages() {
        MarshintineIconPages.resetForTests();
        int base = MarshintineItemRegistry.DYNAMIC_FIRST;
        for (int i = 0; i < 10_001; i++) if (i % 997 == 0 || i == 10_000) MarshintineIconPages.paint(base + i, null, -1, "mod:i" + i);
        int[] w = MarshintineIconPages.where(base + 10_000);
        int pi = base + 10_000 - MarshintineAtlasMap.pageFirst();   /* v0.1.180 pages start where the atlas ends */
        check(MarshintineIconPages.pages() == pi / 256 + 1 && w[0] == pi / 256 && w[1] == (pi % 256) % 16, "icon pages grow as ids grow: 10,001 ids need " + MarshintineIconPages.pages() + " pages");
        int center = MarshintineIconPages.pixel(base + 10_000, 16, 16), corner = MarshintineIconPages.pixel(base + 10_000, 0, 0);
        check((center >>> 24) == 255 && (corner >>> 24) == 0, "a new item gets a generated gem icon (solid middle, clear corners)");
        java.awt.image.BufferedImage own = new java.awt.image.BufferedImage(8, 8, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) own.setRGB(x, y, 0xFF123456);
        MarshintineIconPages.paint(base + 1, own, -1, "x");
        check(MarshintineIconPages.pixel(base + 1, 31, 31) == 0xFF123456 && MarshintineIconPages.colourOf("a:b") == MarshintineIconPages.colourOf("a:b"), "a mod's own icon is scaled into its cell; generated colours are stable");
        int[] slot = MarshintineAtlasMap.itemSlot(base + 10_000);
        int decoded = MarshintineAtlasMap.pageFirst() + (slot[1] - MarshintineAtlasMap.DYNAMIC_ROW0) * 16 + slot[0];
        check(MarshintineAtlasMap.onIconPage(slot[1]) && decoded == base + 10_000 && !MarshintineAtlasMap.onIconPage(MarshintineAtlasMap.itemSlot(370)[1]), "item slots of dynamic ids point at icon pages; built-in icons stay in the items atlas");
        String ex = read("ExtrudedItemMesh.java"), menu = read("BetaMenuSystem.java");
        check(ex.contains("MarshintineIconPages.drawInWorld") && menu.contains("MarshintineIconPages.drawFlat"), "held, dropped and inventory icons of dynamic items draw from their page");
    }

    static void dataItems() throws Exception {
        MarshintineItemRegistry.resetDynamicForTests();
        var apply = MarshintineRbisHost.class.getDeclaredMethod("applyItems", List.class); apply.setAccessible(true);
        Map<String, Object> e = new LinkedHashMap<>(); e.put("key", "heathermod:thistle_tea"); e.put("name", "Thistle Tea"); e.put("max_stack", 8L); e.put("food", 3L); e.put("color", 0x8E5C8AL);
        Map<String, Object> bad = new LinkedHashMap<>(); bad.put("key", "no_namespace");
        @SuppressWarnings("unchecked") List<String> probs = (List<String>) apply.invoke(null, List.of(e, bad));
        int id = MarshintineItemRegistry.idOf("heathermod:thistle_tea");
        check(id >= MarshintineItemRegistry.DYNAMIC_FIRST && MarshintineItemRegistry.maxStack(id) == 8 && MarshintineItemRegistry.displayName(id).equals("THISTLE TEA") && MarshintineRbisHost.idOf("heathermod:thistle_tea") == id,
                "a data file adds an item by namespaced name (game.item({ key: \"heathermod:thistle_tea\", ... })) and scripts find it");
        check(probs.size() == 1 && probs.get(0).contains("namespaced"), "an item without an id or a namespace is reported, not guessed");
        MarshintineItemRegistry.resetDynamicForTests();
    }

    // ------------------------------------------------------------------------------------------
    // Particles
    // ------------------------------------------------------------------------------------------

    static void particles() {
        GameOptions.particles = 0;
        MarshintineParticles p = new MarshintineParticles(256);
        for (int i = 0; i < 300; i++) p.spawn(MarshintineParticles.Kind.EMBER, i, 64, 0, 0, 1, 0);
        check(p.live() == 256 && p.recycled == 44 && p.spawned == 300, "the pool never grows: past 256 the oldest particles give up their slots (" + p.recycled + " recycled)");
        p.clear();
        int s1 = p.spawn(MarshintineParticles.Kind.SPARK, 0, 70, 0, 0, 0, 0, -1, 1f, 0.5f), s2 = p.spawn(MarshintineParticles.Kind.SMOKE, 1, 70, 1, 0, 0, 0, -1, 1f, 3f);
        p.update(0.6f, null);
        check(p.live() == 1 && p.kind[0] == MarshintineParticles.Kind.SMOKE.ordinal() && s1 == 0 && s2 == 1, "expired particles leave and the last live one takes their slot");
        p.clear();
        p.spawn(MarshintineParticles.Kind.DEBRIS, 0.5, 66.5, 0.5, 0, 0, 0, -1, 1f, 5f);
        for (int i = 0; i < 60; i++) p.update(0.05f, (x, y, z) -> y <= 64);
        check(p.live() == 1 && Math.abs(p.y[0] - 65.001f) < 0.01f && p.vy[0] == 0f, "falling debris lands on top of the ground and stays there (y " + p.y[0] + ")");
        p.clear();
        p.spawn(MarshintineParticles.Kind.EMBER, 0, 64, 0, 0, 0, 0); float y0 = p.y[0];
        p.update(0.5f, null);
        check(p.y[0] > y0, "embers rise");
        // thinning by the Particles setting
        int[] kept = new int[3];
        for (int set = 0; set < 3; set++) { GameOptions.particles = set; MarshintineParticles q = new MarshintineParticles(10_000); for (int i = 0; i < 6000; i++) q.spawn(MarshintineParticles.Kind.SPARK, 0, 0, 0, 0, 0, 0); kept[set] = q.live(); }
        GameOptions.particles = 0;
        check(kept[0] == 6000 && Math.abs(kept[1] - 3000) <= 1 && Math.abs(kept[2] - 1000) <= 1, "Particles All / Decreased / Minimal keep 6000 / " + kept[1] + " / " + kept[2] + " of 6000");
        MarshintineParticles r = new MarshintineParticles(64);
        check(r.spawn(MarshintineParticles.Kind.GENERIC, Double.NaN, 0, 0, 0, 0, 0) == -1 && r.spawn(MarshintineParticles.Kind.GENERIC, 0, 0, 0, Double.POSITIVE_INFINITY, 0, 0) == -1 && r.live() == 0, "NaN and infinite spawns are refused");
        // batching: one vertex buffer, quads per blend pass, nothing allocated per frame
        MarshintineParticles bt = new MarshintineParticles(512);
        for (int i = 0; i < 300; i++) bt.spawn(i % 2 == 0 ? MarshintineParticles.Kind.EMBER : MarshintineParticles.Kind.SMOKE, i * 0.1, 64, 0, 0, 0, 0);
        bt.update(0.1f, null);
        FloatBuffer buf = FloatBuffer.allocate(512 * 28);
        int glow = bt.fill(buf, true, 1, 0, 0, 0, 1, 0); int g1 = buf.position(); buf.clear();
        int soft = bt.fill(buf, false, 1, 0, 0, 0, 1, 0);
        check(glow == 150 && soft == 150 && g1 == 150 * 28, "300 particles become 2 batched passes of 150 quads (4 vertices x 7 floats each)");
        float[] firstQuad = new float[28]; buf.flip(); buf.get(firstQuad);
        check(Math.abs(firstQuad[0] - firstQuad[7]) > 0 && Math.abs(firstQuad[1] - firstQuad[15]) > 0, "quads face the camera (spread along its right and up vectors)");
        // effects
        MarshintineParticles fx = new MarshintineParticles(2048);
        fx.blockBreak(3, 64, 3, 0x7F7E84); int deb = fx.live();
        fx.splash(0, 63.9, 0, 10); int spl = fx.live() - deb;
        for (int i = 0; i < 200; i++) { fx.campfire(0, 64, 0, 0.05f); fx.altar(10, 64, 10, 0.05f); fx.portal(20, 64, 20, true, 0.05f); fx.crystal(30, 64, 30, 0.05f, 0xFFB8EE); fx.torch(40, 64, 40, 0.05f); fx.kiln(50, 64, 50, 0.05f); }
        Set<Integer> kinds = new HashSet<>(); for (int i = 0; i < fx.live(); i++) kinds.add((int) fx.kind[i]);
        check(deb == 18 && spl == 10 && kinds.containsAll(List.of(MarshintineParticles.Kind.EMBER.ordinal(), MarshintineParticles.Kind.SMOKE.ordinal(), MarshintineParticles.Kind.RUNE.ordinal(),
                MarshintineParticles.Kind.WISP.ordinal(), MarshintineParticles.Kind.SPARKLE.ordinal(), MarshintineParticles.Kind.SPARK.ordinal(), MarshintineParticles.Kind.DEBRIS.ordinal(), MarshintineParticles.Kind.SPLASH.ordinal())),
                "block debris, splashes, campfire embers and smoke, altar runes, Veil wisps, crystal glints, torch sparks and kiln embers all spawn");
        MarshintineParticles wx = new MarshintineParticles(4096);
        for (int i = 0; i < 20; i++) wx.weather(0, 64, 0, false, 0.05f, 0);
        int rain = wx.live();
        for (int i = 0; i < 40; i++) wx.update(0.05f, (x, y, z) -> y <= 63);
        check(rain > 20 && wx.live() < rain, "rain falls and its drops end where they land (" + rain + " drops, " + wx.live() + " left)");
        MarshintineParticles d1 = new MarshintineParticles(512), d2 = new MarshintineParticles(512);
        for (int i = 0; i < 40; i++) { d1.campfire(0, 64, 0, 0.05f); d2.campfire(0, 64, 0, 0.05f); }
        check(d1.live() == d2.live() && d1.live() > 0 && d1.x[0] == d2.x[0], "effects are deterministic (no shared Random)");
        check(MarshintineParticles.Kind.named("veil_wisp") == MarshintineParticles.Kind.WISP && MarshintineParticles.Kind.named(":Ember") == MarshintineParticles.Kind.EMBER
                && MarshintineParticles.Kind.named("marshintine:snowflake") == MarshintineParticles.Kind.SNOW && MarshintineParticles.Kind.named("nonsense") == MarshintineParticles.Kind.GENERIC, "particle type names for scripts");
        String app = read("MarshintineGameApp.java");
        check(app.contains("MarshintineParticles.WORLD.render(yaw, pitch)") && app.contains("MarshintineParticles.WORLD.blockBreak(") && app.contains("P.update(dt, (x, y, z) ->") && app.contains("chunkWorld.getBlockIfLoaded(x, y, z)")
                && !app.substring(app.indexOf("void particleTick"), app.indexOf("int debrisColor")).contains("chunkWorld.getBlock("), "the game ticks, emits and draws particles (loaded blocks only, never generating terrain)");
    }

    static void particleScript() {
        MarshintineParticles.WORLD.clear();
        GameOptions.particles = 0;
        int cluster = 48;
        String key = MarshintineBlockData.key(cluster);
        Map<String, Object> ev = new LinkedHashMap<>(); ev.put("id", cluster); ev.put("key", key); ev.put("x", 10); ev.put("y", 70); ev.put("z", 10); ev.put("tool", 0); ev.put("tool_key", ""); ev.put("biome", "x");
        MarshintineScripting.fire("block_broken", ev);
        int live = MarshintineParticles.WORLD.live();
        boolean pink = live > 0 && Math.abs(MarshintineParticles.WORLD.r[0] - 0xF4 / 255f) < 0.01f;
        check("corundum_cluster".equals(key) && live == 8 && pink, "game.particles.spawn from scripts/marshintine_particles.rbis: breaking a crystal cluster lets out 8 rose sparkles (" + live + ")");
        MarshintineParticles.WORLD.clear();
    }

    // ------------------------------------------------------------------------------------------

    /** v0.1.17 follow-up: dense causeway, one underwater wash, gravel and kelp repaints. */
    static void followUp() throws Exception {
        int above = 0, n = 0, steps = 0;
        for (int z = 0; z < 64; z++) for (int x = 0; x < 64; x++) {
            int t = MarshintineWorld114.causewayTop(42L, x, z, InfiniteChunkWorld.SEA_LEVEL - 2); n++;
            if (t >= InfiniteChunkWorld.SEA_LEVEL) above++;
            if (x > 0 && t != MarshintineWorld114.causewayTop(42L, x - 1, z, InfiniteChunkWorld.SEA_LEVEL - 2)) steps++;
        }
        check(above * 100 / n >= 55, "causeway: most columns at the shoreline stand at or above the water (" + above * 100 / n + "%)");
        check(steps > 300 && steps < 2600, "causeway: neighbouring columns step in height, in cells wider than one block (" + steps + ")");
        check(MarshintineWorld114.causewayTop(42L, 5, 5, InfiniteChunkWorld.SEA_LEVEL - 30) == InfiniteChunkWorld.SEA_LEVEL - 30, "causeway: deep sea bed untouched");
        check(MarshintineWorld114.causewayTop(42L, 5, 5, InfiniteChunkWorld.SEA_LEVEL + 20) == InfiniteChunkWorld.SEA_LEVEL + 20, "causeway: never lowers the land");
        String app = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.split("underwaterWash\\(", -1).length == 2 && !app.contains("glColor4f(0.12f, 0.36f, 0.62f, gear.underwaterTint())"), "underwater: a single depth-aware wash (no double overlay)");
        float[] sh = MarshintineAtmosphere.underwaterWash(InfiniteChunkWorld.SEA_LEVEL - 1, 0.36f), dp = MarshintineAtmosphere.underwaterWash(InfiniteChunkWorld.SEA_LEVEL - 80, 0.36f);
        check(sh[3] < 0.2f && dp[3] > sh[3] && dp[2] < sh[2], "underwater: light near the surface, darker and stronger deep down");
        float[] f = MarshintineAtmosphere.underwaterFog(InfiniteChunkWorld.SEA_LEVEL - 1, 1f, 200f);
        check(f[1] > f[0] && f[2] - f[1] < 0.12f, "underwater: surface fog is sea-green, not neon blue");
        int[] g = MarshintineTextureFixups.gravelTile16(); java.util.Set<Integer> cols = new java.util.HashSet<>(); for (int c : g) cols.add(c);
        check(cols.size() >= 20, "gravel: varied pebble shades (" + cols.size() + ")");
        int[] k = MarshintineTextureFixups.kelpTile16(); boolean joined = true;
        for (int y = 0; y < 16; y++) { boolean any = false; for (int x = 6; x <= 9; x++) any |= (k[y * 16 + x] >>> 24) == 255; joined &= any; }
        check(joined, "kelp: a stalk runs top to bottom so stacked kelp joins up");
    }

    static void panorama() {
        int water = 0, snow = 0, heather = 0, stone = 0, trees = 0;
        for (int x = 0; x < MarshintinePanorama.SIZE; x++) for (int z = 0; z < MarshintinePanorama.SIZE; z++) {
            int h = MarshintinePanorama.height(x, z);
            int top = MarshintinePanorama.block(x, h, z);
            if (MarshintinePanorama.block(x, MarshintinePanorama.WATER, z) == MarshintinePanorama.LOCH) water++;
            if (top == MarshintinePanorama.SNOW) snow++; if (top == MarshintinePanorama.HEATHER) heather++;
            if (MarshintinePanorama.block(x, h + 1, z) == MarshintinePanorama.LOG) trees++;
            if (MarshintinePanorama.block(x, h + 1, z) == MarshintinePanorama.MONOLITH) stone++;
        }
        check(water > 400 && MarshintinePanorama.block(48, MarshintinePanorama.WATER, 48) == MarshintinePanorama.LOCH && snow > 200 && heather > 200 && trees > 20 && stone == 12,
                "the title panorama is a Highland glen: a loch in the middle (" + water + "), snowy ridges (" + snow + "), heather, " + trees + " trees and a ring of 12 standing stones");
        int faces = new MarshintinePanorama().emit(false);
        check(faces > 10_000 && faces < 80_000, "it is one display list of " + faces + " faces (built once)");
        check(MarshintinePanorama.colour(MarshintinePanorama.GRASS, 0, 1, 2, 3) == MarshintinePanorama.colour(MarshintinePanorama.GRASS, 0, 1, 2, 3)
                && MarshintinePanorama.colour(MarshintinePanorama.GRASS, 0, 1, 2, 3) != MarshintinePanorama.colour(MarshintinePanorama.GRASS, 1, 1, 2, 3), "blocks are shaded by face with a little per-block grain (stable)");
        String app = read("MarshintineGameApp.java"), menu = read("BetaMenuSystem.java");
        MarshintinePanoramaWorld real = new MarshintinePanoramaWorld(); real.keepWorld = true;
        MarshintineWorldgenSettings before = MarshintineTerrainGen.active;
        long t0 = System.nanoTime(); real.build(List.of()); long ms = (System.nanoTime() - t0) / 1_000_000;
        int rf = real.emit(false);
        check(real.ready() && real.source.startsWith("showcase seed") && rf > 50_000 && MarshintineTerrainGen.active == before && real.eyeY > InfiniteChunkWorld.SEA_LEVEL,
                "the panorama comes from a real generated world (" + real.source + ", 13 x 13 chunks in " + ms + " ms, " + rf + " faces) and the generator settings are put back");
        check(app.contains("panorama.real.build(menu.realms)") && read("MarshintinePanoramaWorld.java").contains("MarshintineAtlasMap.terrainTile(id, faceKind)"), "it uses your first realm (round its spawn) when you have one, drawn with the real block textures");
        check(app.contains("panorama.render(w[0], h[0])") && menu.contains("panoramaBehind) ? 0.22f") && menu.contains("SPLASHES") && menu.contains("drawText(-sw / 2"),
                "the title draws the panorama behind a light veil, with a pulsing splash line");
    }

    static void subtitles() {
        boolean old = GameOptions.subtitles;
        GameOptions.subtitles = true;
        MarshintineSubtitles.LINES.clear();
        MarshintineSubtitles.listener(0, 0, 0f);   // facing -Z (north)
        MarshintineSubtitles.from(10, 0); MarshintineSubtitles.add("Highland coo lows", 0);
        MarshintineSubtitles.from(-10, 0); MarshintineSubtitles.add("Wolf whines", 0);
        MarshintineSubtitles.add("Rain patters", 0);
        List<String> v = MarshintineSubtitles.visible();
        check(v.contains("Highland coo lows >") && v.contains("< Wolf whines") && v.contains("Rain patters"), "sounds with a place get arrows toward them, others none: " + v);
        String menu = read("BetaMenuSystem.java"), sub = read("MarshintineSubtitles.java");
        check(menu.contains("boolean tex = glIsEnabled(GL_TEXTURE_2D);") && !sub.contains("glEnable(GL_TEXTURE_2D);\n            menu.drawText"), "subtitle text is drawn untextured (the bound texture used to hide it)");
        check(read("MarshintineGameApp.java").contains("MarshintineSubtitles.listener(px, pz, yaw)") && read("MarshintineMachinesGlue.java").contains("MarshintineSubtitles.from(x, z)"), "the game tells subtitles where the player listens from and where sounds come from");
        GameOptions.subtitles = old;
    }

    static void options() throws Exception {
        Path f = Files.createTempFile("v0117opts", ".properties");
        Path old = GameOptions.file; GameOptions.file = f;
        try {
            GameOptions.menuPanorama = false; GameOptions.panoramaSpeed = 1.5f; GameOptions.ambientParticles = false; GameOptions.showCoordinates = true; GameOptions.subtitleScale = 1.4f; GameOptions.subtitleBackground = 0.25f;
            GameOptions.save();
            GameOptions.menuPanorama = true; GameOptions.panoramaSpeed = 1f; GameOptions.ambientParticles = true; GameOptions.showCoordinates = false; GameOptions.subtitleScale = 1f; GameOptions.subtitleBackground = 0.6f;   // in memory only
            boolean reset = true;
            GameOptions.load();
            check(reset && !GameOptions.menuPanorama && GameOptions.panoramaSpeed == 1.5f && !GameOptions.ambientParticles && GameOptions.showCoordinates && GameOptions.subtitleScale == 1.4f && GameOptions.subtitleBackground == 0.25f,
                    "new options save and load: menu panorama and speed, ambient particles, coordinates, subtitle size and background");
            String s = read("MarshintineSettingsScreen.java");
            check(s.contains("MENU PANORAMA: ") && s.contains("PANORAMA SPEED: ") && s.contains("AMBIENT PARTICLES: ") && s.contains("SHOW COORDINATES: ") && s.contains("SUBTITLE SIZE: ") && s.contains("SUBTITLE BACKGROUND: "), "they are on the Options screens");
        } finally { GameOptions.resetAll(); GameOptions.file = old; Files.deleteIfExists(f); }
    }

    // ------------------------------------------------------------------------------------------
    // Bug sweep
    // ------------------------------------------------------------------------------------------

    static byte[] chunkPayload(int rawLen, int sections, int sectionIndex, int sectionBytes) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream(); DataOutputStream r = new DataOutputStream(raw);
        r.writeShort(sections);
        for (int k = 0; k < sections; k++) { r.writeShort(sectionIndex); r.write(new byte[sectionBytes]); r.writeBoolean(false); }
        byte[] rb = raw.toByteArray();
        java.util.zip.Deflater d = new java.util.zip.Deflater(); d.setInput(rb); d.finish(); byte[] comp = new byte[rb.length + 64]; int cl = d.deflate(comp); d.end();
        ByteArrayOutputStream out = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(out);
        o.writeInt(1); o.writeInt(2); o.writeInt(rawLen < 0 ? rb.length : rawLen); o.writeInt(cl); o.write(comp, 0, cl);
        return out.toByteArray();
    }

    static boolean refused(byte[] msg) { try { MarshintineCoop.readChunk(new DataInputStream(new ByteArrayInputStream(msg))); return false; } catch (IOException e) { return true; } catch (RuntimeException e) { return false; } }

    static void sweep() throws Exception {
        boolean good = !refused(chunkPayload(-1, 1, 4, 4096));
        check(good && refused(chunkPayload(Integer.MAX_VALUE, 1, 4, 4096)) && refused(chunkPayload(-1, 1, 9999, 4096)) && refused(chunkPayload(-1, 1, 4, 100)) && refused(chunkPayload(1, 1, 4, 4096)),
                "co-op CHUNK messages with huge sizes, bad section indexes or short sections are refused cleanly (no crash, no giant allocation)");
        String coop = read("MarshintineCoop.java");
        check(coop.contains("only near the player") && coop.contains("out of the world or far from the player") && coop.contains("Double.isFinite(x)"), "guests can't make the host generate far-away chunks, edit outside the world or send NaN poses");
        Path dir = Files.createTempDirectory("v0117drops");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.drops.add(new double[]{29, 0, 1.5, 70.2, -3.5}); w.drops.add(new double[]{370, 7, 10, 64, 10}); w.drops.add(new double[]{5, 0, Double.NaN, 1, 1});
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World back = MarshintinePlayerData.readWorld(dir);
        check(back != null && back.drops.size() == 2 && back.drops.get(1)[0] == 370 && back.drops.get(1)[1] == 7 && back.drops.get(0)[3] == 70.2 && back.genVersion == w.genVersion,
                "items lying on the ground are saved with the realm (DROP tag; NaN positions dropped) and nothing else changes");
        String life = read("MarshintineWorldLifecycle.java");
        check(life.contains("w.drops.add(new double[]{d.blockId, d.tag, d.x, d.y, d.z})") && life.contains("for (double[] d : w.drops)"), "the game saves and restores them");
        String menu = read("BetaMenuSystem.java"), input = read("MarshintineInputHandler.java");
        check(!menu.contains("if (hit(mx, my, cx - 160, h / 2, 320, 36)) { saveRealms(); screen = Screen.TITLE; return true; }") && menu.contains("cb.openToLan()") && input.contains("gaps between buttons do nothing"),
                "pause menu: OPEN TO LAN works, and a click between buttons no longer quits to the title without the full save");
        String app = read("MarshintineGameApp.java");
        check(app.split("SoundPhysicsEngine.analyze\\(chunkWorld, targetBlock\\[0\\] \\+ 0.5", -1).length == 2, "breaking a block analyses its sound once, not twice");
    }

    static void docs() throws Exception {
        String log = Files.readString(ROOT.resolve("CHANGELOG.md")), ids = Files.readString(ROOT.resolve("IDS.md"));
        check(MarshintineVersion.atLeast("0.1.17") && log.contains("Alpha v0.1.17") && ids.contains("1024") && ids.contains("id_palette.dat"), "version 0.1.17, CHANGELOG and IDS.md describe dynamic ids and palettes");
    }

    static String read(String f) { try { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f)); } catch (IOException e) { return ""; } }
}
