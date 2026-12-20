package xyz.etworks.marshintine;

import java.util.Random;
import static org.lwjgl.opengl.GL11.*;

public final class HorizonParticleSystem {
    private static final int COUNT = 90;
    private static final float[] PX = new float[COUNT], PY = new float[COUNT], PZ = new float[COUNT], PHASE = new float[COUNT];
    private static boolean init = false;

    public static float getVoidFogFactor(double py) {
        if (py >= 16.0) return 0f;
        return (float) Math.max(0.0, Math.min(1.0, (16.0 - py) / 14.0));
    }

    public static void render(double px, double py, double pz, float day, float time, BiomeProvider.Biome bio) {
        if (!init) {
            Random r = new Random(991122L);
            for (int i = 0; i < COUNT; i++) {
                PX[i] = (r.nextFloat() - 0.5f) * 26f;
                PY[i] = (r.nextFloat() - 0.3f) * 12f;
                PZ[i] = (r.nextFloat() - 0.5f) * 26f;
                PHASE[i] = r.nextFloat() * 6.28f;
            }
            init = true;
        }
        float voidF = getVoidFogFactor(py);
        boolean night = day < 0.55f;
        boolean cherry = (bio == BiomeProvider.Biome.ROSEWOOD_FOREST);
        boolean cave = (py < 44.0);
        boolean steam = bio == BiomeProvider.Biome.SULFUR_SPRINGS && !cave;   // v0.1.14: vapour drifting up off the springs
        boolean glade = bio == BiomeProvider.Biome.SILVER_BIRCH_GLADE && !cave && !night;   // v0.1.14: golden birch leaves on the air
        if (voidF <= 0.05f && !night && !cherry && !cave && !steam && !glade) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glPointSize(voidF > 0.2f ? 3.2f : 2.6f);
        glBegin(GL_POINTS);
        for (int i = 0; i < COUNT; i++) {
            float wx = (float) px + ((PX[i] + (float) Math.sin(time * 0.4 + PHASE[i]) * 1.8f + 13f) % 26f) - 13f;
            float rise = voidF > 0.2f ? time * 0.6f : steam ? time * 1.1f : glade ? -time * 0.5f : (float) Math.cos(time * 0.7 + PHASE[i]) * 0.9f;
            float wy = (float) py + (((PY[i] + rise + 6f) % 12f + 12f) % 12f) - 6f;
            float wz = (float) pz + ((PZ[i] + (float) Math.cos(time * 0.35 + PHASE[i]) * 1.8f + 13f) % 26f) - 13f;
            float pulse = 0.55f + 0.45f * (float) Math.sin(time * 3.0 + PHASE[i]);
            if (voidF > 0.2f) glColor4f(0.16f, 0.14f, 0.22f, 0.75f * voidF);           // Classic Void Fog Ash
            else if (cave) glColor4f(0.35f, 0.96f, 0.68f, 0.65f * pulse);              // Lush Cavern Spores
            else if (steam) glColor4f(0.92f, 0.94f, 0.88f, 0.30f + 0.25f * pulse);    // Sulfur spring vapour
            else if (glade) glColor4f(0.96f, 0.76f, 0.26f, 0.80f * pulse);            // Golden birch leaves
            else if (cherry) glColor4f(0.98f, 0.64f, 0.82f, 0.72f * pulse);            // Cherry Blossom Petals
            else glColor4f(0.98f, 0.88f, 0.42f, (1.0f - day) * 0.85f * pulse);         // Twilight Fireflies
            glVertex3f(wx, wy, wz);
        }
        glEnd();
    }
}