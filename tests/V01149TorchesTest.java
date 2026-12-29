package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.149: rose torches in the round, standing and on walls. */
public class V01149TorchesTest {
    static int pass, fail;
    static void check(boolean ok, String what) { if (ok) pass++; else { fail++; System.out.println("FAIL: " + what); } }

    public static void main(String[] a) throws Exception {
        // placement rules
        check(MarshintineTorches.mountFor(0, -1, 0) == 0, "clicking a floor stands the torch up");
        check(MarshintineTorches.mountFor(0, 0, -1) == 1 && MarshintineTorches.mountFor(0, 0, 1) == 2 && MarshintineTorches.mountFor(-1, 0, 0) == 3 && MarshintineTorches.mountFor(1, 0, 0) == 4, "clicking a wall hangs it on that wall");
        check(MarshintineTorches.mountFor(0, 1, 0) == -1, "no torches on ceilings");
        for (int mt = 0; mt <= 4; mt++) {
            int[] h = MarshintineTorches.holder(mt);
            check(MarshintineTorches.heldBy(mt, -h[0], -h[1], -h[2]), "a torch knows the block holding it (mount " + mt + ")");
        }
        check(!MarshintineTorches.heldBy(1, 1, 0, 0) && !MarshintineTorches.heldBy(0, -1, 0, 0), "and is not held by any other block");

        // the model
        List<MarshintineTorches.Quad> st = MarshintineTorches.quads(0);
        check(st.size() == 9, "a stick of five faces and a crossed head shown both ways (" + st.size() + " quads)");
        double minY = 9, maxY = -9, minX = 9, maxX = -9;
        for (MarshintineTorches.Quad q : st) for (double[] p : q.p()) { minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]); minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]); }
        check(Math.abs(minY) < 1e-9 && Math.abs(maxY - 15 / 16.0) < 1e-9 && minX > 0.3 && maxX < 0.7, "a standing torch rises from the floor of its block, in the middle");
        boolean uvOk = true;
        for (MarshintineTorches.Quad q : st) for (double[] p : q.p()) if (p[3] < 0 || p[3] > 16 || p[4] < 0 || p[4] > 16) uvOk = false;
        check(uvOk, "texture coordinates stay inside the torch's tile");
        for (int mt = 1; mt <= 4; mt++) {
            int[] h = MarshintineTorches.holder(mt);
            double[] foot = MarshintineTorches.place(mt, 8, 0, 8), tip = MarshintineTorches.tip(mt);
            double footToWall = h[0] != 0 ? (h[0] > 0 ? 1 - foot[0] : foot[0]) : (h[2] > 0 ? 1 - foot[2] : foot[2]);
            double tipToWall = h[0] != 0 ? (h[0] > 0 ? 1 - tip[0] : tip[0]) : (h[2] > 0 ? 1 - tip[2] : tip[2]);
            check(footToWall < 0.07 && Math.abs(foot[1] - 2.0 / 16) < 1e-9, "a wall torch's foot sits on the wall 2 pixels up (mount " + mt + ")");
            check(tipToWall > footToWall + 0.15 && tip[1] > 0.7, "and it leans out into the room (mount " + mt + ")");
            boolean inside = true, touches = false;
            for (MarshintineTorches.Quad q : MarshintineTorches.quads(mt)) for (double[] p : q.p()) {
                for (int k = 0; k < 3; k++) if (p[k] < -0.02 || p[k] > (k == 1 ? 1.07 : 1.02)) inside = false;   // only the head pane's empty top corners reach a hair over
                double w = h[0] != 0 ? (h[0] > 0 ? 1 - p[0] : p[0]) : (h[2] > 0 ? 1 - p[2] : p[2]);
                if (w < 0.01) touches = true;
            }
            check(inside && touches && tip[1] < 0.97, "it stays in its block (bar the head pane's empty corners), the flame below the top, and the stick touches the wall (mount " + mt + ")");
            double side = h[0] != 0 ? tip[2] : tip[0];
            check(Math.abs(side - 0.5) < 1e-9, "a wall torch stays centred along the wall (mount " + mt + ")");
        }
        // the lean is a rotation: the stick keeps its 2-pixel width
        double[] p0 = MarshintineTorches.place(2, 7, 0, 7), p1 = MarshintineTorches.place(2, 9, 0, 7), p2 = MarshintineTorches.place(2, 7, 6, 7), p3 = MarshintineTorches.place(2, 7, 0, 9);
        check(Math.abs(dist(p0, p1) - 2 / 16.0) < 1e-9 && Math.abs(dist(p0, p2) - 6 / 16.0) < 1e-9 && Math.abs(dist(p0, p3) - 2 / 16.0) < 1e-9, "leaning keeps the stick's shape");

        // the mesher draws it, and the wall torch's vertices sit against the wall
        /* v0.1.211: 28, not 36: since v0.1.208 the mesher keeps one of each head pane's two copies (they lay on each other and flickered) */
        MarshintineMeshBuilder.MeshData std = V0113Mesh.build(new int[][]{{8, 8, 13, 0, -4}});
        float[] b0 = cellBounds(std, 8, 8);
        check(b0[6] >= 28 && b0[0] > 0.3f && b0[3] < 0.7f, "a standing torch is drawn in the middle of its block (" + (int) b0[6] + " vertices)");
        MarshintineMeshBuilder.MeshData wall = V0113Mesh.build(new int[][]{{8, 7, 3, 0, -4}, {8, 7, 3, 0, -3}, {8, 8, 13, 1, -4}});
        float[] b1 = cellBounds(wall, 8, 8);
        check(b1[6] >= 28 && b1[2] < 0.02f && b1[5] > 0.35f, "a torch on a north wall is drawn against it (z " + b1[2] + ".." + b1[5] + ")");

        // wiring
        String app = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("case MarshintineTorches.TORCH -> {") && app.contains("int mt = MarshintineTorches.mountFor(dx, dy, dz);"), "placing a torch picks its mount from the face clicked");
        check(app.contains("needs something solid to stand on") && app.contains("and a solid wall to hang on"), "a torch needs something solid to stand or hang on");
        check(app.contains("P.torchAt(s[1] + tp[0], s[2] + tp[1], s[3] + tp[2], dt)"), "the flame and smoke rise from the tip");
        check(Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineMachinesGlue.java")).contains("MarshintineTorches.popAround(app, x, y, z);"), "breaking the holding block drops the torch (mining and blasts)");
        MarshintineParticles P = new MarshintineParticles(512);
        double[] tip = MarshintineTorches.tip(3);
        for (int i = 0; i < 200; i++) P.torchAt(10 + tip[0], 70 + tip[1], 10 + tip[2], 0.05f);
        check(P.live() > 0, "torch flames spawn at the tip");

        // the falloff curve: full beside a light, falling away faster further off
        check(Math.abs(MarshintineBetterLight.curve(1f) - 1f) < 1e-6 && MarshintineBetterLight.curve(0f) == 0f, "the curve keeps full light full and darkness dark");
        check(MarshintineBetterLight.curve(0.88f) > 0.78f && MarshintineBetterLight.curve(0.53f) < 0.36f && MarshintineBetterLight.curve(0.29f) < 0.13f, "beside a torch stays bright; four blocks off it has faded to a third");
        check(MarshintineBetterLight.lightCurve == 1f, "the curve is on with Better Light");
        String rend = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineTerrainRenderer.java"));
        check(rend.contains("float curved = pow(bl, 1.7);") && rend.contains("uniform float uLightCurve;") && rend.contains("glUniform1f(uLightCurve, MarshintineBetterLight.lightCurve)"), "the shader applies it");

        System.out.println(fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed");
        if (fail > 0) System.exit(1);
    }

    static double dist(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    /** {minX, minY, minZ, maxX, maxY, maxZ, vertices} of the vertices inside cell (x, z) at the torch's height, relative to the cell. */
    static float[] cellBounds(MarshintineMeshBuilder.MeshData m, int x, int z) {
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX; float[] v = m.opaque; float[] r = {9, 9, 9, -9, -9, -9, 0};
        for (int i = 0; i + F <= v.length; i += F) {
            float vx = v[i] - V0113Mesh.BX - x, vy = v[i + 1] - 101, vz = v[i + 2] - V0113Mesh.BZ - z;
            if (vx > 0.001f && vx < 0.999f && vz >= -0.001f && vz < 0.999f && vy >= -0.001f && vy <= 1.1f && !(vz < 0.001f && vx < 0.001f)) {
                // torch vertices (cube faces lie on whole numbers, the torch's do not all)
                r[6]++; r[0] = Math.min(r[0], vx); r[1] = Math.min(r[1], vy); r[2] = Math.min(r[2], vz); r[3] = Math.max(r[3], vx); r[4] = Math.max(r[4], vy); r[5] = Math.max(r[5], vz);
            }
        }
        return r;
    }
}
