package xyz.etworks.marshintine;

import java.util.Random;
import static org.lwjgl.opengl.GL11.*;

public final class HorizonSkyRenderer {
    /** Aurora visibility for the player's biome (set by the game twice a second), 0..1.6. */
    public static volatile float auroraStrength = 0.6f;

    private static final float[] STAR_X = new float[140], STAR_Y = new float[140], STAR_Z = new float[140], STAR_PHASE = new float[140];
    static {
        Random r = new Random(4201337L);
        for (int i = 0; i != 140; i++) {
            double theta = r.nextDouble() * Math.PI * 2.0;
            double phi = Math.acos(r.nextDouble() * 0.88 + 0.10);
            STAR_X[i] = (float) (Math.sin(phi) * Math.cos(theta) * 64.0);
            STAR_Y[i] = (float) (Math.cos(phi) * 64.0);
            STAR_Z[i] = (float) (Math.sin(phi) * Math.sin(theta) * 64.0);
            STAR_PHASE[i] = r.nextFloat() * 6.28f;
        }
    }

    public static void renderUnderwaterCaustics(double px, double py, double pz, float day, float time) {
        if (day < 0.25f) return;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        glBegin(GL_QUADS);
        for (int i = 0; i < 6; i++) {
            float ox = (float) Math.sin(i * 1.1 + time * 0.6) * 5.5f;
            float oz = (float) Math.cos(i * 1.4 + time * 0.5) * 5.5f;
            float x0 = (float) px + ox, z0 = (float) pz + oz;
            glColor4f(0.45f, 0.88f, 0.98f, 0.14f * day);
            glVertex3f(x0 - 0.35f, (float) py + 5.5f, z0 - 0.35f);
            glVertex3f(x0 + 0.35f, (float) py + 5.5f, z0 + 0.35f);
            glColor4f(0.28f, 0.72f, 0.90f, 0.0f);
            glVertex3f(x0 + 1.1f, (float) py - 1.5f, z0 + 1.1f);
            glVertex3f(x0 - 1.1f, (float) py - 1.5f, z0 - 1.1f);
        }
        glEnd();
        glDepthMask(true);
    }
    public static void renderCelestials(double px, double py, double pz, float worldTime, float day, float time) {
        glDisable(GL_TEXTURE_2D);
        glDisable(GL_FOG);
        glDepthMask(false);
        glPushMatrix();
        glTranslated(px, py + 1.5, pz);

        // Twinkling Nighttime Starfield Dome when day brightness drops below 0.55
        float nightAlpha = Math.max(0f, Math.min(1f, (0.58f - day) * 2.4f));
        if (nightAlpha > 0.02f) {
            glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glPointSize(2.2f);
            glBegin(GL_POINTS);
            for (int i = 0; i != 140; i++) {
                float twinkle = 0.65f + (float) Math.sin(time * 3.2 + STAR_PHASE[i]) * 0.35f;
                glColor4f(0.98f, 0.90f, 0.96f, nightAlpha * twinkle);
                glVertex3f(STAR_X[i], STAR_Y[i], STAR_Z[i]);
            }
            glEnd();
        }

        // RBIFlickers CustomSky: Shimmering Highland Aurora Borealis ribbons on clear nights
        // (v0.1.4: strength follows the biome: faint in warm lands, strongest over the Snowy Tundra)
        if (nightAlpha > 0.15f && auroraStrength > 0.05f) {
            glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glBegin(GL_QUAD_STRIP);
            for (int seg = 0; seg <= 16; seg++) {
                float ax = -48f + seg * 6.0f;
                float az = -42f + (float) Math.sin(seg * 0.45 + time * 0.7) * 14f;
                float wave = 0.55f + 0.45f * (float) Math.sin(seg * 0.6 + time * 1.9);
                glColor4f(0.96f, 0.42f, 0.72f, Math.min(0.6f, 0.24f * nightAlpha * wave * auroraStrength));
                glVertex3f(ax, 36f, az);
                glColor4f(0.32f, 0.92f, 0.68f, 0.02f);
                glVertex3f(ax, 54f, az + 4f);
            }
            glEnd();
        }
        MarshintineNexus.renderSky(day, time);   /* v0.1.135 the Nexus: a wheel of lights high in the north-east */
        glRotatef(worldTime * 360.0f, 0f, 0f, 1f);

        // Orbiting Golden Highland Sun (+Y at worldTime = 0.0)
        glColor3f(1.0f, 0.92f, 0.58f);
        glBegin(GL_QUADS);
        glVertex3f(-4.5f, 58f, -4.5f); glVertex3f(4.5f, 58f, -4.5f);
        glVertex3f(4.5f, 58f, 4.5f); glVertex3f(-4.5f, 58f, 4.5f);
        glEnd();

        // Orbiting E_DX Silver-Rose Moon (-Y opposite the Sun)
        glColor3f(0.95f, 0.84f, 0.92f);
        glBegin(GL_QUADS);
        glVertex3f(-3.6f, -58f, -3.6f); glVertex3f(3.6f, -58f, -3.6f);
        glVertex3f(3.6f, -58f, 3.6f); glVertex3f(-3.6f, -58f, 3.6f);
        glEnd();
        glPopMatrix();

        // (clouds are drawn by MarshintineCloudRenderer as a 3D layer)

        glDepthMask(true);
        if (MarshintineRenderTuning.fogEnabled) glEnable(GL_FOG);
    }
}