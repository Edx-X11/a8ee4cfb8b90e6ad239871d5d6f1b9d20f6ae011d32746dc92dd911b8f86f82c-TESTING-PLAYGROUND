package xyz.etworks.marshintine;

import xyz.etworks.bratrbi.iapi.*;

import java.nio.file.*;
import java.util.*;

/** v0.1.148: BratRBI-iAPI (identifiers, events, registries, mods, light sources) and Better Light. */
public class V01148BratLightTest {
    static int pass, fail;
    static void check(boolean ok, String what) { if (ok) pass++; else { fail++; System.out.println("FAIL: " + what); } }

    public static void main(String[] a) throws Exception {
        // --- identifiers
        check(BratIdentifier.of("Rose_Torch").toString().equals("marshintine:rose_torch"), "a bare name belongs to the game, case folded");
        check(BratIdentifier.of("mymod:glow/jar").namespace().equals("mymod") && BratIdentifier.of("mymod:glow/jar").path().equals("glow/jar"), "namespace and path split");
        check(BratIdentifier.tryOf("bad name!") == null, "a bad name is refused");

        // --- events: priority order, a throwing listener is skipped and reported
        BratEvent<List<String>> ev = new BratEvent<>("test");
        ev.register(BratEvent.LATE, l -> l.add("late"));
        ev.register(BratEvent.EARLY, l -> l.add("early"));
        ev.register(l -> { throw new IllegalStateException("boom"); });
        ev.register(l -> l.add("normal"));
        List<String> got = new ArrayList<>();
        int ran = ev.fire(got);
        check(got.equals(List.of("early", "normal", "late")), "listeners run in priority order: " + got);
        check(ran == 3 && ev.problems().size() == 1 && ev.problems().get(0).contains("boom"), "a broken listener is skipped and reported");

        // --- registries: append-only, numbers stable, frozen after start-up
        BratRegistry<String> reg = new BratRegistry<>("things");
        check(reg.register("a", "A") == 0 && reg.register("mymod:b", "B") == 1, "entries are numbered in order");
        boolean dup = false; try { reg.register("a", "again"); } catch (IllegalArgumentException e) { dup = true; }
        check(dup && reg.get("a").equals("A"), "a taken name keeps its thing");
        reg.freeze(); boolean late = false; try { reg.register("c", "C"); } catch (IllegalStateException e) { late = true; }
        check(late && reg.size() == 2 && reg.idAt(1).toString().equals("mymod:b"), "nothing is added after freezing");

        // --- mods: stages run in order for every mod; a failing stage is reported; duplicates refused
        BratRBI.resetForTests();
        List<String> log = new ArrayList<>();
        BratRBI.register(new BratMod() {
            public String id() { return "one"; }
            public void preInit() { log.add("one:pre:" + BratRBI.currentOwner()); }
            public void init() { log.add("one:init"); }
            public void postInit() { log.add("one:post"); }
        });
        BratRBI.register(new BratMod() {
            public String id() { return "two"; }
            public void preInit() { log.add("two:pre"); }
            public void init() { throw new RuntimeException("two broke"); }
            public void postInit() { log.add("two:post"); }
        });
        check(!BratRBI.register(new BratMod() { public String id() { return "one"; } }), "a second mod with the same id is refused");
        List<BratRBI.Stage> stages = new ArrayList<>();
        BratRBI.stageHook = stages::add;
        BratRBI.start();
        check(log.equals(List.of("one:pre:one", "two:pre", "one:init", "one:post", "two:post")), "every mod's stage runs before the next stage: " + log);
        check(BratRBI.problems().stream().anyMatch(p -> p.contains("two broke")) && BratRBI.stage() == BratRBI.Stage.READY, "a failing stage is reported and start-up carries on");
        check(stages.equals(List.of(BratRBI.Stage.PRE_INIT, BratRBI.Stage.INIT, BratRBI.Stage.POST_INIT)), "each stage is handed on (to scripts)");
        check(!BratRBI.register(new BratMod() { public String id() { return "three"; } }), "no mod joins after start-up");

        // --- light sources
        BratLightSources ls = new BratLightSources(MarshintineBetterLight::blockId);
        ls.colour("marshintine:monster_cage", "#FF8800").fromTexture("rose_crystal").colour("no_such_block", 0x123456).colour("49", "zzz");
        check(ls.colours().get(245) == 0xFF8800 && ls.colours().get(7) == BratLightSources.FROM_TEXTURE, "colours by name, number and \"texture\"");
        check(ls.problems().size() == 2, "unknown blocks and bad colours are reported: " + ls.problems());
        check(MarshintineBetterLight.blockId("Rose Torch") == 13 && MarshintineBetterLight.blockId("othermod:rose_torch") == -1, "block names resolve (other namespaces do not name game blocks)");

        // --- palette slots
        MarshintineLightColours.clearGiven();
        check(MarshintineLightColours.of(245) == MarshintineLightColours.CORUNDUM, "without a given colour a block keeps its built-in one");
        int s1 = MarshintineLightColours.give(245, 1f, 0.53f, 0f);
        check(s1 >= 8 && MarshintineLightColours.of(245) == s1, "a new colour takes a free slot (8..15)");
        int s2 = MarshintineLightColours.give(7, 1f, 0.53f, 0.001f);
        check(s2 == s1, "a near-identical colour shares the slot");
        check(MarshintineLightColours.give(48, 0.52f, 0.70f, 1.0f) == MarshintineLightColours.MARSHDUST, "a colour equal to a built-in uses the built-in slot");
        for (int i = 0; i < 12; i++) MarshintineLightColours.give(100 + i, (float) Math.random(), (float) Math.random(), 1f);
        check(MarshintineLightColours.of(111) >= 0 && MarshintineLightColours.of(111) < 16, "when the slots are full the nearest colour is shared");
        float pk = MarshintineLightColours.pack(0.75f, 13);
        check(MarshintineLightColours.colourOf(pk) == 13 && Math.abs(MarshintineLightColours.levelOf(pk) - 0.75f) < 1e-5, "slots up to 15 pack and unpack");
        float lerp = (MarshintineLightColours.pack(0.2f, 13) + MarshintineLightColours.pack(1f, 13)) / 2f;
        check(MarshintineLightColours.colourOf(lerp) == 13 && Math.abs(MarshintineLightColours.levelOf(lerp) - 0.6f) < 1e-5, "levels blend between corners without changing colour");
        MarshintineLightColours.clearGiven();
        check(MarshintineLightColours.of(245) == MarshintineLightColours.CORUNDUM && MarshintineLightColours.given(7) == -1, "clearing gives back the built-in colours");
        String glsl = MarshintineLightColours.glsl();
        check(glsl.contains("uniform vec3 uLightPal[16]") && !glsl.contains("packed"), "the shader reads a 16-colour palette uniform");

        // --- texture colour
        int[] tile = new int[256];
        for (int i = 0; i < 256; i++) tile[i] = i < 64 ? 0xFFFF6020 : (i < 128 ? 0xFF302010 : 0x00FFFFFF);
        float[] c = MarshintineBetterLight.colourOf(tile);
        check(Math.abs(c[0] - 1f) < 1e-4 && c[1] < 0.4f && c[2] < 0.15f, "the glow colour comes from the brightest pixels, saturated: " + Arrays.toString(c));
        check(Arrays.equals(MarshintineBetterLight.colourOf(new int[16]), new float[]{1f, 1f, 1f}), "a see-through tile glows white");
        MarshintineBetterLight.terrainPixels = null;
        check(MarshintineBetterLight.textureColour(7) == null, "no texture loaded, no texture colour");
        int[] sheet = new int[256 * 256]; Arrays.fill(sheet, 0xFF20A040);
        MarshintineBetterLight.terrainPixels = sheet; MarshintineBetterLight.terrainW = 256;
        float[] tc = MarshintineBetterLight.textureColour(7);
        check(tc != null && tc[1] == 1f && tc[0] < tc[1], "a texture colour is read from the loaded sheet");
        MarshintineBetterLight.terrainPixels = null;

        // --- the corner tables touch their vertex (cell centres half a block from it in the face plane)
        float[][][] verts = {   // emitQuad's vertex order with w = h = 1, relative to the block's min corner
                {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}}, {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
                {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}}, {{1, 0, 0}, {0, 0, 0}, {0, 1, 0}, {1, 1, 0}},
                {{1, 0, 1}, {1, 0, 0}, {1, 1, 0}, {1, 1, 1}}, {{0, 0, 0}, {0, 0, 1}, {0, 1, 1}, {0, 1, 0}}};
        boolean touch = true;
        for (int d = 0; d < 6; d++) for (int v = 0; v < 4; v++) for (int k = 0; k < 3; k++) {
            int[] o = MarshintineBetterLight.CORNERS[d][v][k], f = MarshintineBetterLight.FRONT[d];
            for (int ax = 0; ax < 3; ax++) {
                float centre = o[ax] + 0.5f, vert = verts[d][v][ax];
                if (f[ax] != 0) { if (o[ax] != f[ax]) touch = false; }
                else if (Math.abs(centre - vert) != 0.5f) touch = false;
            }
        }
        check(touch, "every corner cell touches its corner and lies in front of the face");

        // --- the corner sum and the corner rule
        Map<String, Float> lit = new HashMap<>(); Set<String> solid = new HashSet<>();
        MarshintineBetterLight.Cells cells = new MarshintineBetterLight.Cells() {
            public boolean solid(int x, int y, int z) { return solid.contains(x + "," + y + "," + z); }
            public float light(int x, int y, int z) { return lit.getOrDefault(x + "," + y + "," + z, 0f); }
        };
        lit.put("0,1,0", 1f);   // the cell above a top face is lit, nothing else
        check(Math.abs(MarshintineBetterLight.corner(0, 0, cells) - 0.25f) < 1e-6, "an open corner averages four cells");
        solid.add("-1,1,0"); solid.add("0,1,-1"); lit.put("-1,1,-1", 1f);
        check(Math.abs(MarshintineBetterLight.corner(0, 0, cells) - 1f) < 1e-6, "with both sides solid the diagonal is left out (no light round a solid edge)");
        solid.remove("0,1,-1");
        check(Math.abs(MarshintineBetterLight.corner(0, 0, cells) - (1f + 0f + 1f) / 3f) < 1e-6, "with one side open the diagonal counts again");

        // --- the mesher: a torch beside a wall gives a smooth face; with Better Light off it is flat
        check(MarshintineBetterLight.enabled, "Better Light is on by default");
        String mesh = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java"));
        check(mesh.contains("smoothCorners(lx, y, lz, dir, out);") && mesh.contains("maskSmooth[j * na + i]") && mesh.contains("out.smooth = false;   /* v0.1.148"), "the mesher works light out corner by corner and resets the flag per face");
        check(mesh.contains("if (perVertex) target.light(vSky[k], vBlk[k], vR[k], vG[k], vB[k]);") && mesh.split("qv\\(").length - 1 >= 24, "every quad corner can carry its own light");
        String opts = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/GameOptions.java"));
        check(opts.contains("video.betterLight") && opts.contains("MarshintineBetterLight.enabled = betterLight"), "the option is saved and applied");
        String set = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineSettingsScreen.java"));
        check(set.contains("BETTER LIGHT: ") && set.contains("GameOptions.betterLight = !GameOptions.betterLight"), "the option has a button");

        // --- a real mesh: a torch on a floor; the floor's top faces near it change light from corner to corner
        OptifineVisualEngine.smoothLighting = true;
        int[][] scene = {{8, 8, 13, 0, -4}};
        float[] smoothOn = cornerSpread(V0113Mesh.build(scene));
        MarshintineBetterLight.enabled = false;
        float[] smoothOff = cornerSpread(V0113Mesh.build(scene));
        MarshintineBetterLight.enabled = true;
        check(smoothOn[0] > 4 && smoothOn[1] > 0.05f, "with Better Light, faces near a torch shade from corner to corner: " + Arrays.toString(smoothOn));
        check(smoothOff[0] == 0, "with it off every face keeps one light value: " + Arrays.toString(smoothOff));
        check(smoothOn[2] <= smoothOff[2] * 1.6f + 64, "smooth light costs few extra quads (" + (int) smoothOff[2] + " -> " + (int) smoothOn[2] + ")");

        // --- blended colour: a rose torch (warm) and a marsh lamp (blue) side by side mix on the floor between them
        check(MarshintineMeshBuilder.FLOATS_PER_VERTEX == 15, "each vertex carries its block light as a colour too (15 floats)");
        MarshintineMeshBuilder.MeshData mix = V0113Mesh.build(new int[][]{{4, 8, 13, 0, -4}, {10, 8, 238, 0, -4}});
        float[] warmSide = floorLight(mix, 4, 9), blueSide = floorLight(mix, 10, 9), middle = floorLight(mix, 7, 9);
        check(warmSide[0] > warmSide[2] && blueSide[2] > blueSide[0], "near each light the floor takes its colour: warm " + Arrays.toString(warmSide) + ", blue " + Arrays.toString(blueSide));
        float hueMid = middle[2] / Math.max(1e-4f, middle[0]), hueWarm = warmSide[2] / Math.max(1e-4f, warmSide[0]), hueBlue = blueSide[2] / Math.max(1e-4f, blueSide[0]);
        check(middle[0] > 0.05f && middle[2] > 0.05f && hueMid > hueWarm && hueMid < hueBlue, "between them the two colours blend: " + Arrays.toString(middle));
        float[] rgbSpread = colourSpread(mix);
        check(rgbSpread[0] > 4, "light colour changes from corner to corner across a face (" + (int) rgbSpread[0] + " faces)");
        for (float v : new float[]{warmSide[0], warmSide[1], warmSide[2], middle[0], middle[2]}) if (v > 1.0001f) { check(false, "blended light never goes past full: " + v); break; }
        BratRBI.resetForTests(); MarshintineBratGlue.registerBuiltins(); BratRBI.start();
        BratEvents.LIGHT_SOURCES.register(l -> l.colour("rose_torch", 0x30FF60));
        MarshintineBetterLight.refresh();
        float[] green = floorLight(V0113Mesh.build(new int[][]{{8, 8, 13, 0, -4}}), 8, 9);
        check(green[1] > green[0] * 2.5f && green[1] > green[2] * 1.5f, "a light given an exact colour shines in it, not the nearest palette slot: " + Arrays.toString(green));
        MarshintineLightColours.clearGiven(); java.util.Arrays.fill(MarshintineBetterLight.TRUE_RGB, null);
        String rend = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineTerrainRenderer.java"));
        check(rend.contains("attribute vec3 aBlkRgb;") && rend.contains("GL20.glVertexAttribPointer(5, 3, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 48L)") && rend.contains("\"aLight\", \"aBlkRgb\"") && rend.contains("i < 6; i++) GL20.glEnableVertexAttribArray"), "the shader, the water program and the vertex layout read the colour");
        check(rend.contains("uniform float uBlendLight;") && rend.contains("glUniform1f(uBlendLight"), "the shader switches to blended colour with Better Light");

        // --- dynamic coloured light: moving lights carry their colours to the shader
        List<MarshintineDynamicLights.Light> moving = List.of(
                new MarshintineDynamicLights.Light(1, 70, 0, 9, 0.8f),
                new MarshintineDynamicLights.Light(3, 70, 0, 6, 0.6f, MarshintineDynamicLights.RIFT),
                new MarshintineDynamicLights.Light(500, 70, 0, 6, 0.6f, MarshintineDynamicLights.WISP));
        float[] pos = new float[32], rgb = new float[24];
        int chosen = MarshintineDynamicLights.pick(moving, 0, 70, 0, pos, rgb);
        check(chosen == 2 && Math.abs(rgb[0] - 1f) < 1e-6 && Math.abs(rgb[2] - 0.58f) < 1e-6 && Math.abs(rgb[3] - 0.78f) < 1e-6 && Math.abs(rgb[5] - 1f) < 1e-6, "moving lights hand their colours on, nearest first (a fire warm, a rift violet)");
        check(rgb[6] == 1f && pos[11] == 0f, "unused slots stay empty and white");
        float[] dropped = MarshintineBetterLight.emitterRgb(238);
        check(dropped[2] > dropped[0], "a dropped marshdust torch lights the ground blue");
        check(rend.contains("uniform vec3 uFireRgb[8];") && rend.contains("glUniform3fv(uFireRgb, FIRE_RGB)") && rend.contains("dynMix += uFireRgb[i]") && rend.contains("dynMix += uHeldColor"), "the shader mixes moving lights' colours with block light");
        String appSrc = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(appSrc.contains("MarshintineTerrainRenderer.FIRES, MarshintineTerrainRenderer.FIRE_RGB") && appSrc.contains("MarshintineBetterLight.emitterRgb(d.blockId & 0xFF)") && appSrc.contains("MarshintineDynamicLights.RIFT") && appSrc.contains("float[] hc = MarshintineBetterLight.emitterRgb("), "fires, dropped lights, rifts, wisps and the light in hand each have their colour");
        // an emitting block glows evenly in its own colour, not in the light round about it
        MarshintineMeshBuilder.MeshData lamp = V0113Mesh.build(new int[][]{{8, 8, 49, 0, -4}, {4, 8, 13, 0, -4}});
        boolean own = true; int F15 = MarshintineMeshBuilder.FLOATS_PER_VERTEX, lampQuads = 0; float[] rose = MarshintineBetterLight.emitterRgb(49);
        for (int q = 0; q + 4 * F15 <= lamp.opaque.length; q += 4 * F15) {
            boolean inside = true, top = false;
            for (int k = 0; k < 4; k++) {
                int i = q + k * F15; float x = lamp.opaque[i] - V0113Mesh.BX, y = lamp.opaque[i + 1], z = lamp.opaque[i + 2] - V0113Mesh.BZ;
                if (x < 7.99f || x > 9.01f || z < 7.99f || z > 9.01f || y < 100.99f || y > 102.01f) inside = false;
                if (y > 101.99f) top = true;
            }
            if (!inside || !top) continue;   // a face of the lamp itself
            lampQuads++;
            for (int k = 0; k < 4; k++) { int i = q + k * F15; if (Math.abs(lamp.opaque[i + 12] - rose[0]) > 1e-4 || Math.abs(lamp.opaque[i + 14] - rose[2]) > 1e-4) own = false; }
        }
        own &= lampQuads == 5;
        check(own, "a crystal lamp's own faces glow in its own rose colour");

        // --- wiring
        String host = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineRbisHost.java"));
        check(host.contains("\"light_source\""), "scripts can give light colours (game.light_source)");
        check(Files.readString(Paths.get("data/marshintine_lights.rbis")).contains("game.light_source"), "the data file documents light sources");
        String app = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineBratGlue.start();") && app.contains("MarshintineBratGlue.texturesReady();") && app.contains("MarshintineBetterLight.terrainPixels = pixels"), "start-up runs iAPI and reads texture colours once the sheet loads");
        String scr = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineScripting.java"));
        check(scr.contains("MarshintineBratGlue.reloaded();"), "/reload refreshes light colours");
        String wl = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineWorldLifecycle.java"));
        check(wl.contains("MarshintineBratGlue.worldLoaded(") && wl.split("MarshintineBratGlue.worldUnloading\\(").length - 1 == 2, "world load and unload events fire");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineSocialGlue.java")).contains("\"/iapi\""), "/iapi lists the mods");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineTerrainRenderer.java")).contains("glUniform3fv(uLightPal"), "the renderer uploads the palette");

        // --- the built-in mod through the glue: scripts' entries reach the palette
        BratRBI.resetForTests();
        MarshintineBratGlue.registerBuiltins();
        check(BratRBI.mod("betterlight") != null && BratRBI.mod("betterlight").name().equals("Better Light"), "Better Light is a built-in iAPI mod");
        BratRBI.start();
        BratEvents.LIGHT_SOURCES.register(l -> l.colour("monster_cage", 0x00FF80));
        BratLightSources used = MarshintineBetterLight.refresh();
        int slot = MarshintineLightColours.of(245);
        check(used.colours().get(245) == 0x00FF80 && slot >= 8 && Math.abs(MarshintineLightColours.PALETTE[slot * 3 + 1] - 1f) < 1e-6, "a Java mod's colour lands in the palette");
        check(MarshintineGlue.report().get(0).startsWith("BratRBI-iAPI 1.0.0"), "the report names the API");
        MarshintineLightColours.clearGiven();

        System.out.println(fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed");
        if (fail > 0) System.exit(1);
    }
    /** {quads whose four corners differ in block light, the largest difference, quads in all} for the opaque mesh. */
    static float[] cornerSpread(MarshintineMeshBuilder.MeshData m) {
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX; float[] v = m.opaque; int varied = 0, quads = 0; float most = 0;
        for (int q = 0; q + 4 * F <= v.length; q += 4 * F) {
            quads++;
            float lo = 9, hi = -9;
            for (int k = 0; k < 4; k++) { float l = MarshintineLightColours.levelOf(v[q + k * F + 11]); lo = Math.min(lo, l); hi = Math.max(hi, l); }
            if (hi - lo > 1e-4f) { varied++; most = Math.max(most, hi - lo); }
        }
        return new float[]{varied, most, quads};
    }
    /** The block light colour at the top face of the floor (y 100) at cell (x, z), averaged over its corners. */
    static float[] floorLight(MarshintineMeshBuilder.MeshData m, int x, int z) {
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX; float[] v = m.opaque; float[] sum = new float[3]; int n = 0;
        for (int i = 0; i + F <= v.length; i += F) {
            float vx = v[i] - V0113Mesh.BX, vy = v[i + 1], vz = v[i + 2] - V0113Mesh.BZ;
            if (Math.abs(vy - 101f) < 0.01f && vx >= x - 0.01f && vx <= x + 1.01f && vz >= z - 0.01f && vz <= z + 1.01f) { sum[0] += v[i + 12]; sum[1] += v[i + 13]; sum[2] += v[i + 14]; n++; }
        }
        if (n > 0) for (int k = 0; k < 3; k++) sum[k] /= n;
        return sum;
    }
    /** {faces whose corners differ in light colour, the largest difference}. */
    static float[] colourSpread(MarshintineMeshBuilder.MeshData m) {
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX; float[] v = m.opaque; int varied = 0; float most = 0;
        for (int q = 0; q + 4 * F <= v.length; q += 4 * F) {
            float d = 0;
            for (int k = 1; k < 4; k++) for (int ch = 12; ch < 15; ch++) d = Math.max(d, Math.abs(v[q + k * F + ch] - v[q + ch]));
            if (d > 1e-4f) { varied++; most = Math.max(most, d); }
        }
        return new float[]{varied, most};
    }
    static final class MarshintineGlue { static List<String> report() { return MarshintineBratGlue.report(); } }
}
