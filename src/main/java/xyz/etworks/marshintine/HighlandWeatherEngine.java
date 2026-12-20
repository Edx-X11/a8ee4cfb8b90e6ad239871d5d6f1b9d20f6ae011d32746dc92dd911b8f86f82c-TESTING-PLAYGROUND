package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class HighlandWeatherEngine {

    // 0 = Clear Highland Sky, 1 = Loch Mist & Drizzle, 2 = Highland Storm & Gusts, 3 = Cairngorm Snowfall
    public static int weatherState = 0;
    public static float weatherTimer = 180.0f;
    public static float windX = 0.35f;
    public static float windZ = 0.15f;
    public static float lightningFlash = 0.0f;

    public static String getWeatherName() {
        switch (weatherState) {
            case 1: return "LOCH MIST & DRIZZLE";
            case 2: return "HIGHLAND GALE STORM";
            case 3: return "CAIRNGORM SNOWFALL";
            default: return "CLEAR HIGHLAND SKY";
        }
    }

    public static void cycleWeather() {
        weatherState = (weatherState + 1) % 4;
        weatherTimer = 240.0f;
        if (weatherState == 2) lightningFlash = 0.85f;
    }

    public static void tick(float dt, double px, double py, double pz) {
        weatherTimer -= dt;
        if (weatherTimer <= 0f) {
            weatherState = (weatherState + 1) % 4;
            weatherTimer = 180.0f + (float) (Math.random() * 180.0);
        }

        // Smooth oscillating Highland wind gusts
        double t = System.currentTimeMillis() * 0.0004;
        float gustScale = (weatherState == 2) ? 2.4f : (weatherState == 1 ? 1.3f : 0.7f);
        windX = (float) Math.cos(t) * 0.45f * gustScale;
        windZ = (float) Math.sin(t * 0.73) * 0.35f * gustScale;

        if (lightningFlash > 0f) {
            lightningFlash = Math.max(0f, lightningFlash - dt * 2.4f);
        } else if (weatherState == 2 && Math.random() < 0.0035) {
            lightningFlash = 1.0f;
        }
    }

    public static void renderPrecipitation3D(double px, double py, double pz) {
        if (weatherState == 0) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        long now = System.currentTimeMillis();
        int count = (weatherState == 2) ? 180 : 110;
        boolean isSnow = (weatherState == 3);

        glLineWidth(isSnow ? 2.2f : 1.3f);
        glBegin(GL_LINES);
        for (int i = 0; i < count; i++) {
            long h = (i * 73856093L) ^ 0x57454154484552L;
            double ox = (((h >> 4) & 0xFF) / 255.0 - 0.5) * 26.0;
            double oz = (((h >> 12) & 0xFF) / 255.0 - 0.5) * 26.0;
            double fallSpeed = isSnow ? 0.0045 : 0.018;
            double cycle = ((now * fallSpeed) + (i * 0.37)) % 14.0;
            double wy = py + 10.0 - cycle;
            double wx = px + ox + windX * (cycle * 0.35);
            double wz = pz + oz + windZ * (cycle * 0.35);

            if (isSnow) {
                glColor4f(0.96f, 0.94f, 0.99f, 0.80f);
                glVertex3d(wx, wy, wz);
                glVertex3d(wx + windX * 0.12, wy - 0.16, wz + windZ * 0.12);
            } else {
                glColor4f(0.72f, 0.82f, 0.96f, (weatherState == 2) ? 0.58f : 0.38f);
                glVertex3d(wx, wy, wz);
                glVertex3d(wx + windX * 0.22, wy - 0.55, wz + windZ * 0.22);
            }
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }
}