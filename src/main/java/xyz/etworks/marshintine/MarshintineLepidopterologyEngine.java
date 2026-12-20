package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineLepidopterologyEngine {

    public static class ButterflySpec {
        public final String name;
        public final float r, g, b;
        public final float trimR, trimG, trimB;
        public final boolean nocturnalMoth;
        public final int cocoonRewardId;

        public ButterflySpec(String name, float r, float g, float b, float tr, float tg, float tb, boolean moth, int rewardId) {
            this.name = name;
            this.r = r; this.g = g; this.b = b;
            this.trimR = tr; this.trimG = tg; this.trimB = tb;
            this.nocturnalMoth = moth;
            this.cocoonRewardId = rewardId;
        }
    }

    public static class FlutterflyEntity {
        public final ButterflySpec spec;
        public float x, y, z;
        public float yaw, wingPhase;

        public FlutterflyEntity(ButterflySpec spec, float x, float y, float z) {
            this.spec = spec;
            this.x = x; this.y = y; this.z = z;
            this.yaw = (float) (Math.random() * 360.0);
        }
    }

    public static final List<ButterflySpec> CATALOG = Arrays.asList(
        new ButterflySpec("E_DX Rose Monarch",      0.96f, 0.45f, 0.71f, 0.22f, 0.16f, 0.28f, false, 102),
        new ButterflySpec("Loch Blue Morpho",       0.24f, 0.62f, 0.98f, 0.14f, 0.22f, 0.44f, false, 86),
        new ButterflySpec("Cairngorm Brimstone",    0.96f, 0.88f, 0.30f, 0.78f, 0.68f, 0.18f, false, 100),
        new ButterflySpec("Highland Emerald Peacock",0.26f, 0.82f, 0.54f, 0.18f, 0.34f, 0.42f, false, 97),
        new ButterflySpec("Heather Latticed Heath", 0.78f, 0.42f, 0.88f, 0.94f, 0.88f, 0.96f, false, 100),
        new ButterflySpec("Atlas Cairn Moth",       0.76f, 0.48f, 0.32f, 0.94f, 0.82f, 0.68f, true,  40),
        new ButterflySpec("Bombyx Silk Moth",       0.95f, 0.92f, 0.88f, 0.82f, 0.76f, 0.70f, true,  30),
        new ButterflySpec("Aurora Glasswing",       0.68f, 0.96f, 0.88f, 0.96f, 0.54f, 0.78f, true,  95)
    );

    public static final List<FlutterflyEntity> FLUTTERFLIES = new CopyOnWriteArrayList<>();

    public static void reset() {
        FLUTTERFLIES.clear();
    }

    // Catch a nearby butterfly/moth with Shears/Highland Shears (79) used as a scoop for Pollen Clusters, Silk Cocoons & Journal Discovery
    public static String tryScoopButterfly(double px, double py, double pz, int heldId) {
        if (heldId != 79) return null;
        for (FlutterflyEntity b : FLUTTERFLIES) {
            double dx = b.x - px, dy = b.y - (py + 1.2), dz = b.z - pz;
            if (dx * dx + dy * dy + dz * dz <= 4.0 * 4.0) {
                FLUTTERFLIES.remove(b);
                RecipeUnlockJournal.unlock(b.spec.name, "LEPIDOPTEROLOGY");
                return b.spec.name + "|" + b.spec.cocoonRewardId;
            }
        }
        return null;
    }

    public static void tick(float dt, double px, double py, double pz) {
        if (FLUTTERFLIES.size() < 20 && Math.random() < 0.05) {
            double ang = Math.random() * Math.PI * 2.0;
            double dist = 5.0 + Math.random() * 20.0;
            float bx = (float) (px + Math.cos(ang) * dist);
            float bz = (float) (pz + Math.sin(ang) * dist);
            float by = (float) Math.max(63.0, py + 1.0 + Math.random() * 2.8);
            ButterflySpec spec = CATALOG.get((int) (Math.random() * CATALOG.size()));
            FLUTTERFLIES.add(new FlutterflyEntity(spec, bx, by, bz));
        }

        for (FlutterflyEntity b : FLUTTERFLIES) {
            double dx = px - b.x, dz = pz - b.z;
            if (dx * dx + dz * dz > 52.0 * 52.0) {
                FLUTTERFLIES.remove(b);
                continue;
            }
            b.wingPhase += dt * 15.0f;
            if (Math.random() < 0.06) b.yaw += (float) ((Math.random() - 0.5) * 110.0);
            float rad = (float) Math.toRadians(b.yaw);
            b.x += (float) -Math.sin(rad) * 1.15f * dt;
            b.z += (float) Math.cos(rad) * 1.15f * dt;
            b.y += (float) Math.sin(b.wingPhase * 0.35f) * 0.50f * dt;
        }
    }

    public static void renderFlutterflies3D() {
        if (FLUTTERFLIES.isEmpty()) return;
        glDisable(GL_TEXTURE_2D);

        for (FlutterflyEntity b : FLUTTERFLIES) {
            glPushMatrix();
            glTranslatef(b.x, b.y, b.z);
            glRotatef(b.yaw, 0f, 1f, 0f);
            float flap = (float) Math.sin(b.wingPhase) * 52f;

            // Thorax
            drawQuadBox(-0.02f, -0.02f, -0.10f, 0.02f, 0.02f, 0.10f, 0.20f, 0.16f, 0.24f);

            // Left & Right patterned forewings + hindwings
            glPushMatrix();
            glRotatef(flap, 0f, 0f, 1f);
            drawQuadBox(-0.19f, 0f, -0.02f, -0.02f, 0.01f, 0.11f, b.spec.r, b.spec.g, b.spec.b);
            drawQuadBox(-0.15f, 0f, -0.11f, -0.02f, 0.01f, -0.02f, b.spec.trimR, b.spec.trimG, b.spec.trimB);
            glPopMatrix();

            glPushMatrix();
            glRotatef(-flap, 0f, 0f, 1f);
            drawQuadBox(0.02f, 0f, -0.02f, 0.19f, 0.01f, 0.11f, b.spec.r, b.spec.g, b.spec.b);
            drawQuadBox(0.02f, 0f, -0.11f, 0.15f, 0.01f, -0.02f, b.spec.trimR, b.spec.trimG, b.spec.trimB);
            glPopMatrix();

            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static void drawQuadBox(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
        glColor3f(r, g, b);
        glBegin(GL_QUADS);
        glVertex3f(x0, y1, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y1, z1); glVertex3f(x0, y1, z1);
        glVertex3f(x0, y0, z1); glVertex3f(x1, y0, z1); glVertex3f(x1, y0, z0); glVertex3f(x0, y0, z0);
        glVertex3f(x1, y1, z0); glVertex3f(x0, y1, z0); glVertex3f(x0, y0, z0); glVertex3f(x1, y0, z0);
        glVertex3f(x0, y1, z1); glVertex3f(x1, y1, z1); glVertex3f(x1, y0, z1); glVertex3f(x0, y0, z1);
        glVertex3f(x0, y1, z0); glVertex3f(x0, y1, z1); glVertex3f(x0, y0, z1); glVertex3f(x0, y0, z0);
        glVertex3f(x1, y1, z1); glVertex3f(x1, y1, z0); glVertex3f(x1, y0, z0); glVertex3f(x1, y0, z1);
        glEnd();
    }
}