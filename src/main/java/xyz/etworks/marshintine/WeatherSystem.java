package xyz.etworks.marshintine;

import java.util.Random;
import static org.lwjgl.opengl.GL11.*;

public final class WeatherSystem {
    public enum Weather { CLEAR, RAIN, SNOW }
    public Weather current = Weather.CLEAR;
    private float timer = 95f;
    private static final int DROPS = 260;
    private final float[] rx = new float[DROPS], ry = new float[DROPS], rz = new float[DROPS];
    private final Random rng = new Random();
    private float rainSoundTimer = 0f;

    // Cache of the highest rain-stopping block per column around the player (rebuilt a few times a second)
    private static final int CACHE_R = 18, CACHE_W = CACHE_R * 2 + 1;
    private final int[] topCache = new int[CACHE_W * CACHE_W];
    private int cacheCx = Integer.MIN_VALUE, cacheCz = Integer.MIN_VALUE;
    private float cacheAge = 1f;

    public WeatherSystem() {
        for (int i = 0; i != DROPS; i++) {
            rx[i] = (rng.nextFloat() - 0.5f) * 34f;
            ry[i] = rng.nextFloat() * 24f;
            rz[i] = (rng.nextFloat() - 0.5f) * 34f;
        }
    }

    public void cycleWeather() {
        current = switch (current) { case CLEAR -> Weather.RAIN; case RAIN -> Weather.SNOW; case SNOW -> Weather.CLEAR; };
        timer = 140f;
    }

    /**
     * Where precipitation falls as snow (visual polish): the cold biomes (Snowy Tundra, Snowy Woodland, Snowy Shore,
     * Glacial Peaks, Frozen River, Frozen Sea and its deep form) and anywhere from Y 140 up. Everywhere else it rains.
     */
    public static boolean snowsAt(BiomeProvider.Biome b, double y) {
        if (y >= 140) return true;
        if (b == null) return false;
        return switch (b) {
            case SNOWY_TUNDRA, SNOWY_WOODLAND, SNOWY_SHORE, GLACIAL_PEAKS, FROZEN_RIVER, FROZEN_SEA, DEEP_FROZEN_SEA -> true;
            default -> false;
        };
    }

    public void tick(float dt, BiomeProvider.Biome biome) { tick(dt, biome, 64); }

    public void tick(float dt, BiomeProvider.Biome biome, double y) {
        timer -= dt;
        if (timer <= 0f) {
            timer = 90f + rng.nextFloat() * 120f;
            if (rng.nextInt(3) == 0) current = snowsAt(biome, y) ? Weather.SNOW : Weather.RAIN;
            else current = Weather.CLEAR;
        }
        // The same weather front falls as snow in the cold and as rain in the warm, so walking (or /weather snow)
        // never brings snow into a temperate biome, and rain turns to snow as you climb into the snow line.
        if (current != Weather.CLEAR) current = snowsAt(biome, y) ? Weather.SNOW : Weather.RAIN;
        float fallSpeed = (current == Weather.SNOW) ? 4.5f : 22.0f;
        cacheAge += dt;
        if (current != Weather.CLEAR) {
            for (int i = 0; i != DROPS; i++) {
                ry[i] -= fallSpeed * dt;
                if (current == Weather.SNOW) rx[i] += (float) Math.sin(ry[i] * 0.6f + i) * 0.8f * dt;
                if (ry[i] < -4f) { ry[i] = 20f; rx[i] = (rng.nextFloat() - 0.5f) * 34f; rz[i] = (rng.nextFloat() - 0.5f) * 34f; }
            }
        }
    }

    /**
     * Rain ambience: a burst of hiss every second or so while it rains. Muffled (quieter, low-passed) when the
     * player has no open sky overhead, i.e. in caves or under a roof.
     */
    /** Rain ambience: a seamless 5 s pink/brown-noise loop that fades in and out and muffles under cover (v0.1.4). */
    public void tickAudio(float dt, boolean muffled) {
        MarshintineRainAudio.update(current == Weather.RAIN, muffled);
    }

    /** Highest solid or liquid block below which no rain falls, for a column near the player. */
    private int columnTop(InfiniteChunkWorld world, int wx, int wz) {
        int dx = wx - cacheCx, dz = wz - cacheCz;
        if (dx < -CACHE_R || dx > CACHE_R || dz < -CACHE_R || dz > CACHE_R) {
            int t = world.highestBlockIfLoaded(wx, wz);
            return t == Integer.MIN_VALUE ? InfiniteChunkWorld.MAX_Y : t; // unloaded: draw nothing
        }
        return topCache[(dx + CACHE_R) * CACHE_W + (dz + CACHE_R)];
    }

    private void refreshCache(InfiniteChunkWorld world, int cx, int cz) {
        if (cx == cacheCx && cz == cacheCz && cacheAge < 0.25f) return;
        cacheCx = cx; cacheCz = cz; cacheAge = 0f;
        for (int dx = -CACHE_R; dx <= CACHE_R; dx++) for (int dz = -CACHE_R; dz <= CACHE_R; dz++) {
            int t = world.highestBlockIfLoaded(cx + dx, cz + dz);
            topCache[(dx + CACHE_R) * CACHE_W + (dz + CACHE_R)] = t == Integer.MIN_VALUE ? InfiniteChunkWorld.MAX_Y : t;
        }
    }

    /**
     * Draws rain streaks or snowflakes, only in the open air: a drop is drawn when it is above the highest
     * solid or liquid block of its column, so nothing falls inside caves, under roofs or under water.
     * {@code drops} is the particle setting's budget (all, decreased, minimal).
     */
    public void render(double px, double py, double pz, InfiniteChunkWorld world, int drops) {
        if (current == Weather.CLEAR || world == null) return;
        int n = Math.max(0, Math.min(DROPS, drops));
        refreshCache(world, (int) Math.floor(px), (int) Math.floor(pz));
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        if (current == Weather.RAIN) {
            glLineWidth(1.4f); glColor4f(0.62f, 0.78f, 0.98f, 0.55f);
            glBegin(GL_LINES);
            for (int i = 0; i != n; i++) {
                float x = (float) px + rx[i], y = (float) py + ry[i], z = (float) pz + rz[i];
                float floor = columnTop(world, (int) Math.floor(x), (int) Math.floor(z)) + 1f;
                if (y - 0.75f < floor) continue; // the streak would reach the ground or a roof: skip it
                glVertex3f(x, y, z); glVertex3f(x - 0.08f, y - 0.75f, z);
            }
            glEnd();
        } else {
            glColor4f(0.98f, 0.99f, 1.0f, 0.85f);
            glBegin(GL_QUADS);
            for (int i = 0; i != n; i++) {
                float x = (float) px + rx[i], y = (float) py + ry[i], z = (float) pz + rz[i], s = 0.07f;
                float floor = columnTop(world, (int) Math.floor(x), (int) Math.floor(z)) + 1f;
                if (y - s < floor) continue;
                glVertex3f(x - s, y - s, z); glVertex3f(x + s, y - s, z); glVertex3f(x + s, y + s, z); glVertex3f(x - s, y + s, z);
            }
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }

    /** Old entry point (no world available): draws nothing rather than raining indoors. */
    public void render(double px, double py, double pz) { }
}
