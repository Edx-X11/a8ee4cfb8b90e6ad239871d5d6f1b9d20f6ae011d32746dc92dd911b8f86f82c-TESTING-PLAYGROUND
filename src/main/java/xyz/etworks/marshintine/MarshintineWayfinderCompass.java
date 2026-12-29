package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.205 the Wayfinder Compass, made to work. Held, it shows a brass dial at the top of the screen whose card turns
 * as you turn and whose needle points to where it is set, with how far that is. Use it to turn the needle to the next
 * place it knows: home (your bed or where you first woke), your own mark, and where you last fell. Sneak and use it to
 * set your mark where you stand. The mark and the last fall are kept with the world, in data/compass.txt.
 */
public final class MarshintineWayfinderCompass {
    private MarshintineWayfinderCompass() {}

    public static final int ITEM = 78;
    public static final int HOME = 0, MARK = 1, FALL = 2;
    public static final String[] NAMES = {"HOME", "YOUR MARK", "WHERE YOU FELL"};

    public static int target = HOME;
    public static boolean marked, fell;
    public static int markDim, fallDim;
    public static double markX, markZ, fallX, fallZ;
    static float needle = 0f, card = 0f;
    static Path file;

    public static boolean held(MarshintineGameApp app) { return (app.menu.invIds[app.selectedSlot] & 0xFFFF) == ITEM; }

    /** Whether a place is known for this target in the dimension the player is in. */
    public static boolean known(int t, int dim) {
        return t == HOME ? dim == 0 : t == MARK ? marked && markDim == dim : fell && fallDim == dim;
    }

    /** Use with the compass: sneak sets the mark here; otherwise the needle turns to the next place it knows. */
    public static boolean rightClick(MarshintineGameApp app, boolean sneak) {
        if (!held(app)) return false;
        int dim = MarshintineStorage.dimension;
        if (sneak) {
            marked = true; markDim = dim; markX = app.px; markZ = app.pz; target = MARK;
            app.chat.addMessage("THE NEEDLE WILL POINT HERE: " + (int) Math.floor(markX) + " " + (int) Math.floor(markZ));
            SoundEngine.playChime(1.2, 0.5f); save();
        } else {
            int t = target;
            for (int i = 0; i < 3; i++) { t = (t + 1) % 3; if (known(t, dim)) break; }
            target = t;
            app.chat.addMessage(known(t, dim) ? "THE NEEDLE TURNS TO " + NAMES[t] : "THE NEEDLE SPINS: NOTHING TO FIND IN THIS WORLD");
            SoundEngine.playPop();
        }
        app.swingTimer = 1f;
        return true;
    }

    /** Told where the player died, so the needle can lead back. */
    public static void died(double x, double z) { fell = true; fallDim = MarshintineStorage.dimension; fallX = x; fallZ = z; save(); }

    /** The point the needle seeks, or null when it knows none here. */
    public static double[] seek(MarshintineGameApp app) {
        int dim = MarshintineStorage.dimension;
        if (!known(target, dim)) return null;
        return target == HOME ? new double[]{app.spawnX, app.spawnZ} : target == MARK ? new double[]{markX, markZ} : new double[]{fallX, fallZ};
    }

    /** The needle's angle in degrees, clockwise from straight ahead, toward (tx, tz) for a player at (px, pz) facing yaw. */
    public static float bearing(double px, double pz, float yaw, double tx, double tz) {
        double b = Math.toDegrees(Math.atan2(tx - px, -(tz - pz)));   /* yaw 0 looks along -Z, yaw 90 along +X */
        return (float) Math.IEEEremainder(b - yaw, 360.0);
    }

    // ---- the dial ---------------------------------------------------------------------------------------------------------
    public static void render(MarshintineGameApp app, BetaMenuSystem ui, int w, int h, float dt) {
        if (!held(app)) return;
        double[] t = seek(app);
        float want = t == null ? needle + 540f * dt : bearing(app.px, app.pz, app.yaw, t[0], t[1]);
        needle += (float) Math.IEEEremainder(want - needle, 360.0) * Math.min(1f, dt * 7f);   /* the needle settles, a little lively */
        card += (float) Math.IEEEremainder(-app.yaw - card, 360.0) * Math.min(1f, dt * 10f);
        float cx = w / 2f, cy = 62f, r = 40f;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        disc(cx, cy + 2, r + 5, 0f, 0f, 0f, 0.35f);              /* shadow */
        disc(cx, cy, r + 5, 0.55f, 0.40f, 0.18f, 1f);            /* brass rim */
        disc(cx, cy, r + 3, 0.78f, 0.62f, 0.30f, 1f);
        disc(cx, cy, r, 0.93f, 0.88f, 0.76f, 1f);                /* the card */
        disc(cx, cy, r - 6, 0.89f, 0.83f, 0.70f, 1f);
        for (int i = 0; i < 16; i++) {                           /* ticks, turning with the card */
            double a = Math.toRadians(card + i * 22.5);
            float l = i % 4 == 0 ? 7f : i % 2 == 0 ? 4.5f : 2.5f;
            float s = (float) Math.sin(a), c = (float) -Math.cos(a);
            glColor4f(0.30f, 0.22f, 0.14f, 1f); glLineWidth(i % 4 == 0 ? 2f : 1f);
            glBegin(GL_LINES); glVertex2f(cx + s * (r - 1), cy + c * (r - 1)); glVertex2f(cx + s * (r - 1 - l), cy + c * (r - 1 - l)); glEnd();
        }
        glLineWidth(1f);
        glPushMatrix(); glTranslatef(cx, cy, 0); glRotatef(needle, 0, 0, 1);
        glBegin(GL_TRIANGLES);
        glColor4f(0.86f, 0.30f, 0.46f, 1f); glVertex2f(0, -(r - 9)); glVertex2f(-4.5f, 0); glVertex2f(4.5f, 0);   /* rose tip: the way */
        glColor4f(0.62f, 0.18f, 0.32f, 1f); glVertex2f(0, -(r - 9)); glVertex2f(0, 0); glVertex2f(4.5f, 0);
        glColor4f(0.36f, 0.38f, 0.44f, 1f); glVertex2f(0, r - 13); glVertex2f(-4.5f, 0); glVertex2f(4.5f, 0);   /* steel tail */
        glEnd();
        glPopMatrix();
        disc(cx, cy, 3.2f, 0.55f, 0.40f, 0.18f, 1f);
        glEnable(GL_TEXTURE_2D);
        for (int i = 0; i < 4; i++) {                            /* N E S W on the card */
            double a = Math.toRadians(card + i * 90);
            float s = (float) Math.sin(a), c = (float) -Math.cos(a);
            String k = "NESW".substring(i, i + 1);
            ui.drawText(Math.round(cx + s * (r - 15) - 4), Math.round(cy + c * (r - 15) - 6), k, 1.1f, i == 0 ? 0.70f : 0.32f, i == 0 ? 0.16f : 0.24f, i == 0 ? 0.28f : 0.16f);
        }
        String line = t == null ? "THE NEEDLE SPINS" : NAMES[target] + "  " + (int) Math.round(Math.hypot(t[0] - app.px, t[1] - app.pz)) + " BLOCKS";
        ui.drawText(Math.round(cx - line.length() * 4.4f), Math.round(cy + r + 10), line, 1.1f, 0.98f, 0.95f, 0.88f);
    }

    static void disc(float cx, float cy, float r, float red, float g, float b, float a) {
        glColor4f(red, g, b, a);
        glBegin(GL_TRIANGLE_FAN); glVertex2f(cx, cy);
        for (int i = 0; i <= 40; i++) { double q = i * Math.PI * 2 / 40; glVertex2f(cx + (float) Math.cos(q) * r, cy + (float) Math.sin(q) * r); }
        glEnd();
    }

    // ---- saving -----------------------------------------------------------------------------------------------------------
    public static void open(Path realmFolder) {
        target = HOME; marked = false; fell = false;
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("compass.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] p = l.trim().split(" ");
                if (p.length < 4) continue;
                if (p[0].equals("M")) { markDim = Integer.parseInt(p[1]); markX = Double.parseDouble(p[2]); markZ = Double.parseDouble(p[3]); marked = true; }
                else if (p[0].equals("F")) { fallDim = Integer.parseInt(p[1]); fallX = Double.parseDouble(p[2]); fallZ = Double.parseDouble(p[3]); fell = true; }
                else if (p[0].equals("T")) target = Math.floorMod(Integer.parseInt(p[1]), 3);
            }
        } catch (Exception e) { System.err.println("[COMPASS] " + e); }
    }
    public static void save() {
        if (file == null) return;
        List<String> out = new ArrayList<>();
        if (marked) out.add("M " + markDim + " " + markX + " " + markZ);
        if (fell) out.add("F " + fallDim + " " + fallX + " " + fallZ);
        out.add("T " + target + " 0 0");
        try { MarshintineRegionStorage.writeAtomic(file, out); } catch (Exception ex) { System.err.println("[COMPASS] " + ex); }
    }
}
