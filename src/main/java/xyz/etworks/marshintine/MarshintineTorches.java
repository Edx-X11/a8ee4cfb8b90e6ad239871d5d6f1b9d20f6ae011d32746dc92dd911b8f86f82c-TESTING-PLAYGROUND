package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * Alpha v0.1.149: rose torches in the round, standing or hung on a wall as in Minecraft.
 *
 * <p>A torch is a 2-pixel stick with its glowing head on top. The stick is a real box showing the stem of the torch
 * texture; the head is two crossed panes showing the flame and crystal. Placed against the side of a block, the torch
 * hangs on that wall: its foot touches the wall 2 pixels up and it leans 22.5 degrees out into the room, as Minecraft's
 * wall torches do (our torch is taller than Minecraft's, so its foot sits lower and the flame stays inside its block). A torch can't hang from a ceiling. It breaks and drops when the block holding it goes, and its flame
 * and smoke rise from the tip wherever the tip is.
 *
 * <p>The state is the same mount number Marshdust torches use (0 floor, 1 north, 2 south, 3 west, 4 east; the number
 * says which side the holding block is on), so torches placed before this version stand on the floor as before.
 */
public final class MarshintineTorches {
    private MarshintineTorches() {}

    public static final int TORCH = 13;
    /** The lean of a wall torch, and how high its foot sits on the wall (in blocks). */
    public static final double LEAN = Math.toRadians(22.5), FOOT_Y = 2.0 / 16.0, FOOT_OUT = 7.0 / 16.0;

    /** Mount for a torch placed from the clicked face (dx, dy, dz = holding block minus the torch's cell), or -1 if it can't go there. */
    public static int mountFor(int dx, int dy, int dz) {
        if (dy > 0) return -1;   // no ceiling torches
        return MarshintineBlockStates.mountFor(dx, dy, dz);
    }

    /** The cell holding a torch with this state, as an offset {dx, dy, dz}. */
    public static int[] holder(int meta) {
        int mt = MarshintineBlockStates.mount(meta);
        return new int[]{MarshintineBlockStates.MX[mt], MarshintineBlockStates.MY[mt], MarshintineBlockStates.MZ[mt]};
    }

    /** True when the torch at a cell offset (from the broken block) of {ox, oy, oz} was held by the broken block. */
    public static boolean heldBy(int meta, int ox, int oy, int oz) {
        int[] h = holder(meta);
        return h[0] == -ox && h[1] == -oy && h[2] == -oz;
    }

    /** A point of the torch model, from model space (sixteenths, standing, centred on 8, 8) to the block (0..1). */
    public static double[] place(int meta, double mx, double my, double mz) {
        int mt = MarshintineBlockStates.mount(meta);
        double px = (mx - 8) / 16.0, py = my / 16.0, pz = (mz - 8) / 16.0;
        if (mt == 0) return new double[]{0.5 + px, py, 0.5 + pz};
        double sx = MarshintineBlockStates.MX[mt], sz = MarshintineBlockStates.MZ[mt];   // towards the wall
        double ax = -sx, az = -sz;                                                        // out into the room
        double h = px * ax + pz * az, side = px * az - pz * ax;                           // along "out", and across
        double c = Math.cos(LEAN), s = Math.sin(LEAN);
        double h2 = h * c + py * s, y2 = py * c - h * s;                                  // lean the top out
        double bx = 0.5 + sx * FOOT_OUT, bz = 0.5 + sz * FOOT_OUT;                        // the foot, against the wall
        return new double[]{bx + h2 * ax + side * az, FOOT_Y + y2, bz + h2 * az - side * ax};
    }

    /** Where the flame burns (block coordinates 0..1), for particles. */
    public static double[] tip(int meta) { return place(meta, 8, 12.5, 8); }

    /** One quad of the model: four points {x, y, z, u, v} (u, v in sixteenths of the tile) and a shade. */
    public record Quad(double[][] p, float shade) {}

    /**
     * The model's quads for a state. The stick shows texture columns 7..9 and rows 10..16 (the stem); the head panes
     * show columns 5..11 and rows 1..10. Panes are given both ways round, so they show from either side.
     */
    public static List<Quad> quads(int meta) {
        List<Quad> out = new ArrayList<>();
        double x0 = 7, x1 = 9, z0 = 7, z1 = 9, y0 = 0, y1 = 6;
        // the stick: four sides and a foot (texture rows 10..16, columns 7..9)
        box(out, meta, new double[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}}, 7, 16, 9, 10, 0.80f);   // +z
        box(out, meta, new double[][]{{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}}, 7, 16, 9, 10, 0.80f);   // -z
        box(out, meta, new double[][]{{x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}}, 7, 16, 9, 10, 0.62f);   // +x
        box(out, meta, new double[][]{{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}}, 7, 16, 9, 10, 0.62f);   // -x
        box(out, meta, new double[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}}, 7, 16, 9, 14, 0.50f);   // foot
        // the head: two crossed panes through the middle, each both ways round
        double hy0 = 6, hy1 = 15, a = 5, b = 11;   // the tile's top pixel row is empty, so the head stops a pixel short
        pane(out, meta, new double[][]{{a, hy0, 8}, {b, hy0, 8}, {b, hy1, 8}, {a, hy1, 8}});
        pane(out, meta, new double[][]{{8, hy0, a}, {8, hy0, b}, {8, hy1, b}, {8, hy1, a}});
        return out;
    }

    private static void box(List<Quad> out, int meta, double[][] m, double u0, double vBottom, double u1, double vTop, float shade) {
        double[][] uv = {{u0, vBottom}, {u1, vBottom}, {u1, vTop}, {u0, vTop}};
        double[][] p = new double[4][];
        for (int i = 0; i < 4; i++) { double[] w = place(meta, m[i][0], m[i][1], m[i][2]); p[i] = new double[]{w[0], w[1], w[2], uv[i][0], uv[i][1]}; }
        out.add(new Quad(p, shade));
    }

    private static void pane(List<Quad> out, int meta, double[][] m) {
        double u0 = 5, u1 = 11, vB = 10, vT = 1;
        double[][] uv = {{u0, vB}, {u1, vB}, {u1, vT}, {u0, vT}};
        double[][] f = new double[4][], r = new double[4][];
        for (int i = 0; i < 4; i++) { double[] w = place(meta, m[i][0], m[i][1], m[i][2]); f[i] = new double[]{w[0], w[1], w[2], uv[i][0], uv[i][1]}; }
        for (int i = 0; i < 4; i++) r[i] = f[(i == 0) ? 1 : (i == 1) ? 0 : (i == 2) ? 3 : 2];
        out.add(new Quad(f, 1f));
        out.add(new Quad(r, 1f));
    }

    /** After a block was broken: torches it held come off and drop (unless creative). Returns how many came off. */
    public static int popAround(MarshintineGameApp app, int x, int y, int z) {
        int n = 0;
        int[][] around = {{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int[] o : around) {
            int tx = x + o[0], ty = y + o[1], tz = z + o[2];
            if ((app.chunkWorld.getBlockIfLoaded(tx, ty, tz) & 0xFF) != TORCH) continue;
            int tm = app.chunkWorld.getMeta(tx, ty, tz);
            if (!heldBy(tm, o[0], o[1], o[2])) continue;
            app.chunkWorld.setBlock(tx, ty, tz, (byte) 0);
            if (!app.creative) app.drops.add(new MarshintineGameApp.ItemDrop((tm & MarshintineLamps.BURNT) != 0 ? MarshintineLamps.STICK : MarshintineInk.torchItem(MarshintineInk.torchColour(tm)), tx + 0.5, ty + 0.3, tz + 0.5));   /* v0.1.151 a burnt-out torch is only a stick */
            n++;
        }
        return n;
    }
}
