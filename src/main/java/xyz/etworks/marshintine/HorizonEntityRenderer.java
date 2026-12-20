package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class HorizonEntityRenderer {

    // Horizon-style goal-based lookahead steering: avoids cliffs, water hazards & corners smoothly
    public static float steerGoalYaw(InfiniteChunkWorld world, double x, double y, double z, float currentYaw, double goalX, double goalZ, boolean hasGoal, boolean isAquatic) {
        if (world == null) return currentYaw;
        if (hasGoal) {
            currentYaw = (float) Math.toDegrees(Math.atan2(goalX - x, -(goalZ - z)));
        }
        double rad = Math.toRadians(currentYaw);
        double probeX = x + Math.sin(rad) * 1.15, probeZ = z - Math.cos(rad) * 1.15;
        int bx = (int) Math.floor(probeX), by = (int) Math.floor(y + 0.1), bz = (int) Math.floor(probeZ);
        if (isAquatic) {
            return world.getBlock(bx, by, bz) == 6 ? currentYaw : (currentYaw + 115f);
        }
        byte front = world.getBlock(bx, by, bz);
        byte above = world.getBlock(bx, by + 1, bz);
        byte below = world.getBlock(bx, by - 1, bz);
        byte deepBelow = world.getBlock(bx, by - 2, bz);
        boolean cliffDrop = (below == 0 && deepBelow == 0) || below == 6 || below == 42;
        boolean blockedWall = (front != 0 && front != 9 && front != 23 && above != 0);
        if (cliffDrop || blockedWall) {
            double lRad = Math.toRadians(currentYaw - 55f);
            byte lBlk = world.getBlock((int) Math.floor(x + Math.sin(lRad) * 1.15), by, (int) Math.floor(z - Math.cos(lRad) * 1.15));
            return (lBlk == 0) ? (currentYaw - 55f) : (currentYaw + 55f);
        }
        return currentYaw;
    }

    public static void drawTexturedBox(float x0, float y0, float z0, float x1, float y1, float z1, int tileX, int tileY, float r, float g, float b) {
        float u0 = tileX / 16f, v0 = MarshintineAtlasMap.tv(tileY), u1 = u0 + 1f / 16f, v1 = v0 + MarshintineAtlasMap.ROW_V;   // v0.1.13: 16 x 32 sheet
        glBegin(GL_QUADS);
        glColor3f(r, g, b);
        glTexCoord2f(u0, v0); glVertex3f(x0, y1, z0); glTexCoord2f(u0, v1); glVertex3f(x0, y1, z1); glTexCoord2f(u1, v1); glVertex3f(x1, y1, z1); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z0);
        glColor3f(r * 0.62f, g * 0.62f, b * 0.62f);
        glTexCoord2f(u0, v0); glVertex3f(x0, y0, z1); glTexCoord2f(u0, v1); glVertex3f(x0, y0, z0); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z0); glTexCoord2f(u1, v0); glVertex3f(x1, y0, z1);
        glColor3f(r * 0.86f, g * 0.86f, b * 0.86f);
        glTexCoord2f(u0, v1); glVertex3f(x0, y0, z1); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z1); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z1); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z1);
        glTexCoord2f(u0, v1); glVertex3f(x1, y0, z0); glTexCoord2f(u1, v1); glVertex3f(x0, y0, z0); glTexCoord2f(u1, v0); glVertex3f(x0, y1, z0); glTexCoord2f(u0, v0); glVertex3f(x1, y1, z0);
        glColor3f(r * 0.74f, g * 0.74f, b * 0.74f);
        glTexCoord2f(u0, v1); glVertex3f(x1, y0, z1); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z0); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z0); glTexCoord2f(u0, v0); glVertex3f(x1, y1, z1);
        glTexCoord2f(u0, v1); glVertex3f(x0, y0, z0); glTexCoord2f(u1, v1); glVertex3f(x0, y0, z1); glTexCoord2f(u1, v0); glVertex3f(x0, y1, z1); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z0);
        glEnd();
    }

    public static void renderSheep(int terrainTexId, float walkPhase, boolean sheared, float[] coatTint) {
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        float legAng = (float) Math.sin(walkPhase) * 26f;
        drawTexturedBox(-0.26f, 0.42f, -0.46f, 0.26f, 0.88f, 0.46f, 2, 1, 0.96f, 0.84f, 0.80f);
        if (!sheared) {
            drawTexturedBox(-0.34f, 0.38f, -0.50f, 0.34f, 0.94f, 0.50f, 0, 4, 0.98f * coatTint[0], 0.95f * coatTint[1], 0.97f * coatTint[2]);
        }
        drawTexturedBox(-0.19f, 0.66f, -0.76f, 0.19f, 1.00f, -0.42f, 2, 1, 0.92f, 0.80f, 0.76f);
        drawTexturedBox(-0.14f, 0.67f, -0.82f, 0.14f, 0.82f, -0.74f, 2, 1, 1.0f, 0.88f, 0.86f);
        drawTexturedBox(-0.20f, 0.84f, -0.72f, -0.15f, 0.90f, -0.66f, 1, 0, 0.15f, 0.12f, 0.16f);
        drawTexturedBox(0.15f, 0.84f, -0.72f, 0.20f, 0.90f, -0.66f, 1, 0, 0.15f, 0.12f, 0.16f);
        float[][] legs = {{-0.18f, -0.34f, 1f}, {0.18f, -0.34f, -1f}, {-0.18f, 0.34f, -1f}, {0.18f, 0.34f, 1f}};
        for (float[] lg : legs) {
            glPushMatrix(); glTranslatef(lg[0], 0.42f, lg[1]); glRotatef(legAng * lg[2], 1, 0, 0);
            drawTexturedBox(-0.08f, -0.42f, -0.08f, 0.08f, 0f, 0.08f, 2, 1, 0.88f, 0.76f, 0.72f);
            drawTexturedBox(-0.085f, -0.42f, -0.085f, 0.085f, -0.34f, 0.085f, 1, 0, 0.24f, 0.20f, 0.22f);
            glPopMatrix();
        }
    }
    public static void renderHighlandCoo(int terrainTexId, float phase, float[] ct) {
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        float leg = (float) Math.sin(phase) * 22f;
        drawTexturedBox(-0.34f, 0.44f, -0.52f, 0.34f, 1.04f, 0.52f, 4, 1, 0.96f * ct[0], 0.54f * ct[1], 0.32f * ct[2]);
        drawTexturedBox(-0.36f, 0.38f, -0.48f, 0.36f, 0.50f, 0.48f, 4, 1, 0.78f * ct[0], 0.42f * ct[1], 0.24f * ct[2]);
        drawTexturedBox(-0.20f, 0.68f, -0.82f, 0.20f, 1.06f, -0.48f, 4, 1, 0.92f * ct[0], 0.52f * ct[1], 0.30f * ct[2]);
        drawTexturedBox(-0.21f, 0.96f, -0.84f, 0.21f, 1.08f, -0.54f, 4, 1, 0.72f * ct[0], 0.38f * ct[1], 0.20f * ct[2]);
        drawTexturedBox(-0.14f, 0.69f, -0.88f, 0.14f, 0.84f, -0.80f, 2, 1, 0.98f, 0.82f, 0.76f);
        drawTexturedBox(-0.09f, 0.75f, -0.89f, -0.04f, 0.79f, -0.87f, 1, 0, 0.22f, 0.16f, 0.16f);
        drawTexturedBox(0.04f, 0.75f, -0.89f, 0.09f, 0.79f, -0.87f, 1, 0, 0.22f, 0.16f, 0.16f);
        drawTexturedBox(-0.21f, 0.86f, -0.76f, -0.17f, 0.92f, -0.70f, 1, 0, 0.12f, 0.10f, 0.12f);
        drawTexturedBox(0.17f, 0.86f, -0.76f, 0.21f, 0.92f, -0.70f, 1, 0, 0.12f, 0.10f, 0.12f);
        drawTexturedBox(-0.34f, 0.96f, -0.72f, -0.20f, 1.02f, -0.66f, 0, 4, 0.95f, 0.92f, 0.84f);
        drawTexturedBox(-0.38f, 1.00f, -0.78f, -0.32f, 1.12f, -0.72f, 0, 4, 0.95f, 0.92f, 0.84f);
        drawTexturedBox(0.20f, 0.96f, -0.72f, 0.34f, 1.02f, -0.66f, 0, 4, 0.95f, 0.92f, 0.84f);
        drawTexturedBox(0.32f, 1.00f, -0.78f, 0.38f, 1.12f, -0.72f, 0, 4, 0.95f, 0.92f, 0.84f);
        float[][] legs = {{-0.20f, -0.36f, 1f}, {0.20f, -0.36f, -1f}, {-0.20f, 0.36f, -1f}, {0.20f, 0.36f, 1f}};
        for (float[] lg : legs) {
            glPushMatrix(); glTranslatef(lg[0], 0.44f, lg[1]); glRotatef(leg * lg[2], 1, 0, 0);
            drawTexturedBox(-0.085f, -0.44f, -0.085f, 0.085f, 0f, 0.085f, 4, 1, 0.82f * ct[0], 0.44f * ct[1], 0.24f * ct[2]);
            drawTexturedBox(-0.09f, -0.44f, -0.09f, 0.09f, -0.36f, 0.09f, 1, 0, 0.20f, 0.17f, 0.18f);
            glPopMatrix();
        }
    }

    public static void renderLochTrout(int terrainTexId, float phase) {
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        float tail = (float) Math.sin(phase) * 20f;
        drawTexturedBox(-0.06f, 0.00f, -0.22f, 0.06f, 0.08f, 0.14f, 14, 12, 0.48f, 0.72f, 0.82f);
        drawTexturedBox(-0.055f, -0.05f, -0.20f, 0.055f, 0.00f, 0.12f, 0, 4, 0.84f, 0.90f, 0.94f);
        drawTexturedBox(-0.065f, -0.01f, -0.16f, 0.065f, 0.02f, 0.10f, 3, 3, 0.95f, 0.56f, 0.68f);
        drawTexturedBox(-0.01f, 0.08f, -0.08f, 0.01f, 0.13f, 0.04f, 14, 12, 0.42f, 0.64f, 0.74f);
        drawTexturedBox(-0.065f, 0.03f, -0.19f, -0.05f, 0.055f, -0.16f, 1, 0, 0.12f, 0.14f, 0.18f);
        drawTexturedBox(0.05f, 0.03f, -0.19f, 0.065f, 0.055f, -0.16f, 1, 0, 0.12f, 0.14f, 0.18f);
        glPushMatrix(); glTranslatef(0f, 0.01f, 0.14f); glRotatef(tail, 0, 1, 0);
        drawTexturedBox(-0.015f, -0.06f, 0f, 0.015f, 0.07f, 0.14f, 14, 12, 0.45f, 0.68f, 0.78f);
        glPopMatrix();
    }

    public static void renderCairnWraith(int terrainTexId, float phase, float time) {
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, terrainTexId);
        float swing = (float) Math.sin(phase) * 28f;
        drawTexturedBox(-0.26f, 0.72f, -0.14f, 0.26f, 1.48f, 0.14f, 1, 0, 0.34f, 0.30f, 0.42f);
        drawTexturedBox(-0.08f, 1.05f, -0.15f, 0.08f, 1.25f, -0.13f, 3, 3, 1.0f, 0.55f, 0.80f);
        drawTexturedBox(-0.22f, 1.48f, -0.22f, 0.22f, 1.92f, 0.22f, 1, 0, 0.40f, 0.36f, 0.48f);
        drawTexturedBox(-0.15f, 1.66f, -0.23f, -0.04f, 1.72f, -0.21f, 3, 3, 1.0f, 0.48f, 0.76f);
        drawTexturedBox(0.04f, 1.66f, -0.23f, 0.15f, 1.72f, -0.21f, 3, 3, 1.0f, 0.48f, 0.76f);
        glPushMatrix(); glTranslatef(-0.34f, 1.42f, 0f); glRotatef(swing, 1, 0, 0);
        drawTexturedBox(-0.11f, -0.12f, -0.13f, 0.11f, 0.10f, 0.13f, 6, 0, 0.48f, 0.42f, 0.56f);
        drawTexturedBox(-0.09f, -0.68f, -0.09f, 0.09f, 0f, 0.09f, 1, 0, 0.30f, 0.26f, 0.36f);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0.34f, 1.42f, 0f); glRotatef(-swing, 1, 0, 0);
        drawTexturedBox(-0.11f, -0.12f, -0.13f, 0.11f, 0.10f, 0.13f, 6, 0, 0.48f, 0.42f, 0.56f);
        drawTexturedBox(-0.09f, -0.68f, -0.09f, 0.09f, 0f, 0.09f, 1, 0, 0.30f, 0.26f, 0.36f);
        glPopMatrix();
        glPushMatrix(); glTranslatef(-0.13f, 0.72f, 0f); glRotatef(-swing, 1, 0, 0);
        drawTexturedBox(-0.10f, -0.72f, -0.10f, 0.10f, 0f, 0.10f, 1, 0, 0.28f, 0.24f, 0.34f);
        glPopMatrix();
        glPushMatrix(); glTranslatef(0.13f, 0.72f, 0f); glRotatef(swing, 1, 0, 0);
        drawTexturedBox(-0.10f, -0.72f, -0.10f, 0.10f, 0f, 0.10f, 1, 0, 0.28f, 0.24f, 0.34f);
        glPopMatrix();
        glRotatef((time * 110f) % 360f, 0, 1, 0);
        drawTexturedBox(-0.24f, 2.06f, -0.24f, 0.24f, 2.09f, -0.21f, 3, 3, 1.0f, 0.52f, 0.78f);
        drawTexturedBox(-0.24f, 2.06f, 0.21f, 0.24f, 2.09f, 0.24f, 3, 3, 1.0f, 0.52f, 0.78f);
        drawTexturedBox(-0.24f, 2.06f, -0.24f, -0.21f, 2.09f, 0.24f, 3, 3, 1.0f, 0.52f, 0.78f);
        drawTexturedBox(0.21f, 2.06f, -0.24f, 0.24f, 2.09f, 0.24f, 3, 3, 1.0f, 0.52f, 0.78f);
    }

    public static void renderExtendedFauna3D() {
        if (HorizonWildlifeSystem.EXTENDED_FAUNA.isEmpty()) return;
        glDisable(GL_TEXTURE_2D);

        for (HorizonWildlifeSystem.ExtendedFauna f : HorizonWildlifeSystem.EXTENDED_FAUNA) {
            glPushMatrix();
            glTranslatef(f.x, f.y, f.z);
            glRotatef(f.yaw, 0f, 1f, 0f);
            if (MarshintineHusbandryEngine.isBaby(f)) { glScalef(0.55f, 0.55f, 0.55f); }
            if (f.hurtTimer > 0f) { f.hurtTimer = Math.max(0f, f.hurtTimer - 0.016f); glScalef(1.12f, 0.90f, 1.12f); }

            switch (f.kind) {
                case "CHICKEN": {
                    float flap = (float) Math.sin(f.animPhase * 2.2f) * 28f;
                    // Body & head
                    drawColorBox(-0.18f, 0.18f, -0.22f, 0.18f, 0.48f, 0.22f, 0.96f, 0.93f, 0.88f);
                    drawColorBox(-0.12f, 0.45f, 0.14f, 0.12f, 0.68f, 0.30f, 0.98f, 0.95f, 0.90f);
                    // Beak & E_DX Rose comb/wattle
                    drawColorBox(-0.06f, 0.52f, 0.30f, 0.06f, 0.58f, 0.40f, 0.95f, 0.74f, 0.28f);
                    drawColorBox(-0.04f, 0.68f, 0.18f, 0.04f, 0.75f, 0.28f, 0.96f, 0.45f, 0.71f);
                    // Flapping wings
                    glPushMatrix();
                    glTranslatef(-0.19f, 0.44f, 0f);
                    glRotatef(flap, 0f, 0f, 1f);
                    drawColorBox(-0.05f, -0.20f, -0.16f, 0f, 0f, 0.16f, 0.88f, 0.84f, 0.78f);
                    glPopMatrix();

                    glPushMatrix();
                    glTranslatef(0.19f, 0.44f, 0f);
                    glRotatef(-flap, 0f, 0f, 1f);
                    drawColorBox(0f, -0.20f, -0.16f, 0.05f, 0f, 0.16f, 0.88f, 0.84f, 0.78f);
                    glPopMatrix();
                    break;
                }
                case "SLIME": {
                    float s = 0.28f * f.slimeSize;
                    float sy = s * (f.squash > 0.1f ? f.squash : 1.0f);
                    float sxz = s / (float) Math.sqrt(Math.max(0.5f, sy / s));
                    // Translucent moss-heather outer gel + inner core
                    glEnable(GL_BLEND);
                    glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                    glColor4f(0.42f, 0.78f, 0.48f, 0.72f);
                    drawColorBox(-sxz, 0f, -sxz, sxz, sy * 2f, sxz, 0.42f, 0.78f, 0.48f);
                    drawColorBox(-sxz * 0.55f, sy * 0.45f, -sxz * 0.55f, sxz * 0.55f, sy * 1.45f, sxz * 0.55f, 0.28f, 0.56f, 0.34f);
                    break;
                }
                case "SQUID": {
                    float tentacleSway = (float) Math.sin(f.animPhase) * 22f;
                    // Mantle dome
                    drawColorBox(-0.22f, 0.10f, -0.22f, 0.22f, 0.68f, 0.22f, 0.24f, 0.28f, 0.46f);
                    // 4 articulated outer tentacles
                    for (int t = 0; t < 4; t++) {
                        glPushMatrix();
                        glRotatef(t * 90f, 0f, 1f, 0f);
                        glTranslatef(0.14f, 0.10f, 0f);
                        glRotatef(tentacleSway, 0f, 0f, 1f);
                        drawColorBox(-0.04f, -0.45f, -0.04f, 0.04f, 0f, 0.04f, 0.34f, 0.38f, 0.58f);
                        glPopMatrix();
                    }
                    break;
                }
                case "FISH": {
                    float tailWag = (float) Math.sin(f.animPhase * 1.8f) * 24f;
                    // Silver-blue Loch Trout body
                    drawColorBox(-0.08f, -0.09f, -0.22f, 0.08f, 0.09f, 0.22f, 0.45f, 0.68f, 0.84f);
                    // Articulated tail fin
                    glPushMatrix();
                    glTranslatef(0f, 0f, -0.22f);
                    glRotatef(tailWag, 0f, 1f, 0f);
                    drawColorBox(-0.02f, -0.08f, -0.16f, 0.02f, 0.08f, 0f, 0.92f, 0.54f, 0.72f);
                    glPopMatrix();
                    break;
                }
            }
            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static void drawColorBox(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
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