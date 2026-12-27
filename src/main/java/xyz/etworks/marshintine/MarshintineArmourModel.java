package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.153 worn armour in Minecraft's shapes. Sizes are in Minecraft model pixels (1/16 of a block) on the humanoid
 * model: head 8x8x8, body 8x12x4, arms 4x12x4 (3 wide when slim), legs 4x12x4. The helmet, chestplate, sleeves and
 * boots sit one pixel out from the body and the leggings half a pixel, so a full set nests the way it does in Minecraft.
 * Each call draws in the local space of one body part (the caller has already moved and turned it), so armour follows
 * the arms and legs as they swing. Front is +z, the figure's right is -x, as the skin model draws it.
 * Leather is drawn textured (its dye on the leather, the steel and straps over it); other materials as solid shells.
 */
public final class MarshintineArmourModel {
    private MarshintineArmourModel() {}
    static final float U = 1f / 16f, OUT = U * 0.5f, HALF = U * 0.25f;   /* v0.1.153 a close fit (Elegant Armour's idea): half a pixel out, the leggings a quarter */

    static boolean leather(int id) { return MarshintineCurses.isLeather(id); }
    /** Any other material: its painted texture when it has one, else a plain shell in its colour. slot as in MarshintineArmourArt.part. */
    static void shell(int id, int tag, float light, float shade, float x0, float y0, float z0, float x1, float y1, float z1) { shell(id, tag, light, shade, -1, x0, y0, z0, x1, y1, z1); }
    static void shell(int id, int tag, float light, float shade, int slot, float x0, float y0, float z0, float x1, float y1, float z1) {
        if (id == MarshintineEloyion.WINGS) return;   // the wings are drawn as wings
        MarshintineArmourArt.Mat m = slot < 0 ? null : MarshintineArmourArt.of(id);
        if (m != null) { MarshintineArmourArt.part(m, slot, light, x0, y0, z0, x1, y1, z1); return; }
        float[] c = MarshintineDisplay.armourColour(id, tag); float k = light * shade;
        glDisable(GL_TEXTURE_2D); glColor3f(c[0] * k, c[1] * k, c[2] * k); MarshintineAltarBooks.box(x0, y0, z0, x1, y1, z1);
    }

    /** Helmet, in head space: the head runs y 0..8 px from the neck. */
    public static void head(int[] ids, int[] tags, float light) {
        int id = ids[0]; if (id == 0) return;
        float a = 4 * U + OUT;
        MarshintineTrims.drawWorn(tags[0], 0, light, -a, -OUT, -a, a, 8 * U + OUT, a);   /* v0.1.154 its trim (drawn first; the piece covers what lies under it) */
        if (leather(id)) MarshintineLeatherArt.helmet(tags[0], light, -a, -OUT, -a, a, 8 * U + OUT, a);
        else shell(id, tags[0], light, 1f, 0, -a, -OUT, -a, a, 8 * U + OUT, a);
        if (id == 281) { glDisable(GL_TEXTURE_2D); glColor3f(0.42f * light, 0.30f * light, 0.14f * light); MarshintineAltarBooks.box(-1.5f * U, 4.5f * U, a, 1.5f * U, 7.5f * U, a + 1.5f * U);   /* the miner's lantern on the brow, lit */
            glColor3f(1f, 0.84f, 0.48f); MarshintineAltarBooks.box(-1f * U, 5f * U, a + 1.4f * U, 1f * U, 7f * U, a + 1.6f * U); }
    }

    /** Chestplate and the leggings' waist, in figure space: the body runs y 12..24 px above the feet. */
    public static void body(int[] ids, int[] tags, float light) {
        if (ids[2] != 0) {
            float x = 4 * U + HALF, z = 2 * U + HALF;
            MarshintineTrims.drawWorn(tags[2], 5, light, -x, 12 * U - HALF, -z, x, 24 * U + HALF, z);
            if (leather(ids[2])) MarshintineLeatherArt.waist(tags[2], light, -x, 12 * U - HALF, -z, x, 24 * U + HALF, z);
            else shell(ids[2], tags[2], light, 0.92f, 5, -x, 12 * U - HALF, -z, x, 24 * U + HALF, z);
        }
        if (ids[1] != 0) {
            float x = 4 * U + OUT, z = 2 * U + OUT;
            MarshintineTrims.drawWorn(tags[1], 1, light, -x, 12 * U - OUT, -z, x, 24 * U + OUT, z);
            if (leather(ids[1])) MarshintineLeatherArt.chest(tags[1], light, -x, 12 * U - OUT, -z, x, 24 * U + OUT, z);
            else shell(ids[1], tags[1], light, 1f, 1, -x, 12 * U - OUT, -z, x, 24 * U + OUT, z);
        }
    }

    /** A sleeve, in arm space: the arm hangs from its shoulder pivot, y -0.70..+0.05, width aw (0.25, or 0.1875 slim). */
    public static void arm(int[] ids, int[] tags, float light, float aw) {
        int id = ids[1]; if (id == 0) return;
        float x = aw / 2 + OUT, z = 2 * U + OUT;
        MarshintineTrims.drawWorn(tags[1], 2, light, -x, -0.70f - OUT, -z, x, 0.05f + OUT, z);
        if (leather(id)) MarshintineLeatherArt.sleeve(tags[1], light, -x, -0.70f - OUT, -z, x, 0.05f + OUT, z);
        else shell(id, tags[1], light, 0.9f, 2, -x, -0.70f - OUT, -z, x, 0.05f + OUT, z);
    }

    /** Leggings and a boot, in leg space: the leg hangs from the hip, y -12..0 px. */
    public static void leg(int[] ids, int[] tags, float light) {
        if (ids[2] != 0) {
            float x = 2 * U + HALF;
            MarshintineTrims.drawWorn(tags[2], 4, light, -x, -12 * U - HALF, -x, x, HALF, x);
            if (leather(ids[2])) MarshintineLeatherArt.leg(tags[2], light, -x, -12 * U - HALF, -x, x, HALF, x);
            else shell(ids[2], tags[2], light, 0.92f, 4, -x, -12 * U - HALF, -x, x, HALF, x);
        }
        if (ids[3] != 0) {
            float x = 2 * U + OUT;
            MarshintineTrims.drawWorn(tags[3], 3, light, -x, -12 * U - OUT, -x, x, OUT, x);
            if (leather(ids[3])) MarshintineLeatherArt.boot(tags[3], light, -x, -12 * U - OUT, -x, x, OUT, x);
            else shell(ids[3], tags[3], light, 0.85f, 3, -x, -12 * U - OUT, -x, x, OUT, x);
        }
    }
}
