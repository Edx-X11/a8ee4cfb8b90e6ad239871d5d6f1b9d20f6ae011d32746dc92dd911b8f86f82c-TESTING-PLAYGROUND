package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineWaystoneEngine {

    public static class Waystone {
        public final String name;
        public final double x, y, z;

        public Waystone(String name, double x, double y, double z) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final String[] HIGHLAND_NAMES = {
        "Loch Lomond Pier", "Ben Lomond Ridge", "Cairngorm Cairn",
        "Heather Glen Crossing", "Balloch Shore", "Glen Coe Watch",
        "Trossachs Stone Circle", "Inverness Beacon"
    };

    public static final List<Waystone> WAYSTONES = new ArrayList<>();
    public static int activeCycleIndex = 0;

    public static void reset() {
        WAYSTONES.clear();
        activeCycleIndex = 0;
    }

    public static Waystone findNearby(double x, double y, double z, double radius) {
        double rSq = radius * radius;
        for (Waystone w : WAYSTONES) {
            double dx = w.x - x, dy = w.y - y, dz = w.z - z;
            if (dx * dx + dy * dy + dz * dz <= rSq) return w;
        }
        return null;
    }

    // Returns status message when player right-clicks a Rose Crystal (7) or Crystal Lamp (49)
    public static String interactWaystone(int bx, int by, int bz) {
        double wx = bx + 0.5, wy = by + 1.1, wz = bz + 0.5;
        Waystone existing = findNearby(wx, wy, wz, 3.0);
        if (existing == null) {
            String title = HIGHLAND_NAMES[WAYSTONES.size() % HIGHLAND_NAMES.length] + " #" + (WAYSTONES.size() + 1);
            Waystone created = new Waystone(title, wx, wy, wz);
            WAYSTONES.add(created);
            activeCycleIndex = WAYSTONES.size() - 1;
            return "ATTUNED HIGHLAND WAYSTONE: " + title;
        }
        if (WAYSTONES.size() <= 1) {
            return "WAYSTONE [" + existing.name + "] ATTUNED - DISCOVER MORE CAIRNS TO WARP!";
        }
        activeCycleIndex = (activeCycleIndex + 1) % WAYSTONES.size();
        Waystone dest = WAYSTONES.get(activeCycleIndex);
        if (dest == existing) {
            activeCycleIndex = (activeCycleIndex + 1) % WAYSTONES.size();
            dest = WAYSTONES.get(activeCycleIndex);
        }
        return "WARP:" + dest.name;
    }

    public static Waystone getSelectedDestination() {
        if (WAYSTONES.isEmpty()) return null;
        return WAYSTONES.get(Math.floorMod(activeCycleIndex, WAYSTONES.size()));
    }

    public static void renderWaystoneBeacons3D(double px, double py, double pz) {
        if (WAYSTONES.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        double pulse = 0.08 + Math.sin(System.currentTimeMillis() * 0.004) * 0.025;
        float s = (float) pulse;

        for (Waystone w : WAYSTONES) {
            double dx = w.x - px, dz = w.z - pz;
            if (dx * dx + dz * dz > 96.0 * 96.0) continue;

            glPushMatrix();
            glTranslated(w.x, w.y, w.z);
            glColor4f(0.96f, 0.45f, 0.71f, 0.28f);
            glBegin(GL_QUADS);
            glVertex3f(-s, 0f, -s); glVertex3f(s, 0f, -s); glVertex3f(s, 28f, -s); glVertex3f(-s, 28f, -s);
            glVertex3f(s, 0f, s); glVertex3f(-s, 0f, s); glVertex3f(-s, 28f, s); glVertex3f(s, 28f, s);
            glVertex3f(-s, 0f, s); glVertex3f(-s, 0f, -s); glVertex3f(-s, 28f, -s); glVertex3f(-s, 28f, s);
            glVertex3f(s, 0f, -s); glVertex3f(s, 0f, s); glVertex3f(s, 28f, s); glVertex3f(s, 28f, -s);
            glEnd();
            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }
}