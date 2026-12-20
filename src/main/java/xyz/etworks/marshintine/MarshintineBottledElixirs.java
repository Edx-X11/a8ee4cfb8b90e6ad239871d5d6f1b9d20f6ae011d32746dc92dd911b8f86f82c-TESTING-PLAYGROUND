package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineBottledElixirs {

    public static class BottledBrew {
        public final String potionId;
        public final String form; // "POTION", "SPLASH", "LINGERING"
        public final int amplifier;
        public final float durationSec;
        public final float r, g, b;

        public BottledBrew(String potionId, String form, int amplifier, float durationSec, float r, float g, float b) {
            this.potionId = potionId;
            this.form = form;
            this.amplifier = amplifier;
            this.durationSec = durationSec;
            this.r = r; this.g = g; this.b = b;
        }
    }

    public static class LingeringCloud {
        public final double x, y, z;
        public final BottledBrew brew;
        public float lifeSec = 14.0f;

        public LingeringCloud(double x, double y, double z, BottledBrew brew) {
            this.x = x; this.y = y; this.z = z;
            this.brew = brew;
        }
    }

    public static final Deque<BottledBrew> FLASK_BELT = new ArrayDeque<>();
    public static final List<LingeringCloud> CLOUDS = new CopyOnWriteArrayList<>();

    public static void reset() {
        FLASK_BELT.clear();
        CLOUDS.clear();
    }

    public static void storeBottledBrew(MarshintineCauldronBrewingEngine.CauldronState c) {
        if (FLASK_BELT.size() >= 16) FLASK_BELT.removeFirst();
        FLASK_BELT.addLast(new BottledBrew(c.potionId, c.form, c.amplifier, c.durationSec, c.r, c.g, c.b));
    }

    // Use next flask on belt (Shift+Right-Click with Paper 40 or /drink)
    public static String useNextFlask(double px, double py, double pz, float yawDeg) {
        BottledBrew b = FLASK_BELT.pollFirst();
        if (b == null) return null;

        if ("POTION".equals(b.form)) {
            MarshintineAlchemyAndEffects.apply(b.potionId, b.potionId.replace('_', ' '), b.amplifier, b.durationSec);
            return "[ELIXIR BELT] DRANK BOTTLED " + b.potionId + (b.amplifier > 1 ? " II" : " I") + "!";
        }

        double rad = Math.toRadians(yawDeg);
        double tx = px - Math.sin(rad) * 3.0;
        double tz = pz + Math.cos(rad) * 3.0;
        MarshintineAlchemyAndEffects.apply(b.potionId, b.potionId.replace('_', ' '), b.amplifier, b.durationSec);

        if ("LINGERING".equals(b.form)) {
            CLOUDS.add(new LingeringCloud(tx, py + 0.2, tz, b));
            return "[LINGERING FLASK] DEPLOYED ROSE MIST CLOUD OF " + b.potionId + "!";
        }
        return "[SPLASH FLASK] SHATTERED SPLASH OF " + b.potionId + "!";
    }

    public static void tick(float dt, double px, double py, double pz) {
        for (LingeringCloud cl : CLOUDS) {
            cl.lifeSec -= dt;
            if (cl.lifeSec <= 0f) { CLOUDS.remove(cl); continue; }
            double dx = px - cl.x, dz = pz - cl.z;
            if (dx * dx + dz * dz <= 3.5 * 3.5 && Math.abs(py - cl.y) <= 2.5) {
                MarshintineAlchemyAndEffects.apply(cl.brew.potionId, cl.brew.potionId.replace('_', ' '), cl.brew.amplifier, 15.0f);
            }
        }
    }

    public static void renderLingeringClouds3D() {
        if (CLOUDS.isEmpty()) return;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        long now = System.currentTimeMillis();
        for (LingeringCloud cl : CLOUDS) {
            glColor4f(cl.brew.r, cl.brew.g, cl.brew.b, 0.45f);
            glBegin(GL_QUADS);
            for (int i = 0; i < 14; i++) {
                double a = (i * 0.9) + now * 0.002;
                double r = 0.6 + (i % 4) * 0.55;
                float x = (float) (cl.x + Math.cos(a) * r);
                float y = (float) (cl.y + 0.15 + Math.sin(now * 0.004 + i) * 0.25);
                float z = (float) (cl.z + Math.sin(a) * r);
                float s = 0.12f;
                glVertex3f(x - s, y + s, z); glVertex3f(x + s, y + s, z);
                glVertex3f(x + s, y - s, z); glVertex3f(x - s, y - s, z);
            }
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }
}