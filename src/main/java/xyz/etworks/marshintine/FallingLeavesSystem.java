package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class FallingLeavesSystem {
    private static final class LeafParticle {
        float x, y, z, vx, vy, vz, rot, r, g, b;
    }
    private static final List<LeafParticle> LEAVES = new ArrayList<>();
    private static final Random RNG = new Random();
    private static float spawnTimer = 0f;

    public static void tickAndRender(InfiniteChunkWorld world, double px, double py, double pz, BiomeProvider.Biome biome, float dt, float time) {
        if (world == null || !MarshintineRenderTuning.weatherParticles) return;
        spawnTimer += dt;
        if (spawnTimer >= 0.14f && LEAVES.size() < 95) {
            spawnTimer = 0f;
            int sx = (int) Math.floor(px) + RNG.nextInt(25) - 12;
            int sz = (int) Math.floor(pz) + RNG.nextInt(25) - 12;
            int sy = (int) Math.floor(py) + 2 + RNG.nextInt(14);
            if (sy > 52 && sy < 126 && world.getBlock(sx, sy, sz) == 5 && world.getBlock(sx, sy - 1, sz) == 0) {
                LeafParticle p = new LeafParticle();
                p.x = sx + RNG.nextFloat(); p.y = sy - 0.05f; p.z = sz + RNG.nextFloat();
                p.vx = 0.35f + RNG.nextFloat() * 0.35f; p.vy = -(0.65f + RNG.nextFloat() * 0.45f); p.vz = (RNG.nextFloat() - 0.5f) * 0.3f;
                p.rot = RNG.nextFloat() * 360f;
                if (biome == BiomeProvider.Biome.ROSEWOOD_FOREST) { p.r = 0.88f; p.g = 0.42f; p.b = 0.24f; }
                else { p.r = 0.38f; p.g = 0.74f; p.b = 0.32f; }
                LEAVES.add(p);
            }
        }

        glDisable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        Iterator<LeafParticle> it = LEAVES.iterator();
        while (it.hasNext()) {
            LeafParticle p = it.next();
            p.x += (p.vx + (float) Math.sin(time * 2.5 + p.rot) * 0.25f) * dt;
            p.y += p.vy * dt;
            p.z += (p.vz + (float) Math.cos(time * 2.1 + p.rot) * 0.25f) * dt;
            byte below = world.getBlock((int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z));
            if (below != 0 || p.y < 48f) { it.remove(); continue; }
            glColor3f(p.r, p.g, p.b);
            float s = 0.08f;
            glVertex3f(p.x - s, p.y, p.z - s); glVertex3f(p.x + s, p.y, p.z - s);
            glVertex3f(p.x + s, p.y, p.z + s); glVertex3f(p.x - s, p.y, p.z + s);
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }
}