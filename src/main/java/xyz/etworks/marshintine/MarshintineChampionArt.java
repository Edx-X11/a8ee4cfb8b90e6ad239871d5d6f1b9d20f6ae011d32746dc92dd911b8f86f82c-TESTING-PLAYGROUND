package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.211 How the champions look. The Ultra Elder Coo is the coo's own model, 2.6 times the size, in barding of cairn
 * slate (more of it when Ultra Armored). The Infernal Highland Ram is a big ram of its own: a charred fleece with
 * embers glowing in its cracks, great curled horns and burning eyes. Both use the creature sheet (tiles 218..221).
 */
public final class MarshintineChampionArt {
    private MarshintineChampionArt() { }

    public static final int T_PLATE = 218, T_EMBER_FLEECE = 219, T_EMBER_HORN = 220, T_ROSE_PLATE = 221, M_FIRST = 218, M_LAST = 221;

    static final MarshintineGameApp.MobEntity COO_BODY = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.COO, 0, 0, 0);

    public static void draw(InfernalChampionSystem.Champion c, float day, float hurt) {
        int tex = MarshintinePassiveMobs.ensureTexture();
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_COLOR_BUFFER_BIT | GL_TEXTURE_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, tex);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        float dayLight = Math.max(0.25f, Math.min(1f, day));
        MarshintinePassiveMobs.light = dayLight; MarshintinePassiveMobs.hurt = hurt;
        glPushMatrix();
        glTranslated(c.x, c.y, c.z);
        glRotatef(-c.yaw, 0, 1, 0);
        glScalef(c.scale, c.scale, c.scale);
        float rear = c.rear > 0 ? (float) Math.sin(Math.min(1f, (0.7f - c.rear) / 0.7f) * Math.PI) : 0f;
        if (c.kind == InfernalChampionSystem.COO) {
            if (rear > 0) { glTranslatef(0f, 0f, 0.4f); glRotatef(-rear * 22f, 1, 0, 0); glTranslatef(0f, 0f, -0.4f); }   /* rears on its back legs */
            MarshintineGameApp.MobEntity m = COO_BODY;
            m.walkPhase = c.phase; m.walkAmount = c.moving; m.headYaw = 0; m.graze = 0;
            MarshintinePassiveMobs.drawCoo(m);
            barding(c.armored(), c.modifier.contains("ROSE") ? T_ROSE_PLATE : T_PLATE);
        } else drawRam(c, dayLight);
        glPopMatrix();
        glPopAttrib();
    }

    static void box(float x0, float y0, float z0, float x1, float y1, float z1, int tile) { MarshintinePassiveMobs.box(x0, y0, z0, x1, y1, z1, tile); }

    /** Slate plates over the coo's back, shoulders and face; Ultra Armored adds flank plates and a horn-capped crest. */
    static void barding(boolean heavy, int plate) {
        for (int k = 0; k < 3; k++) {   /* three overlapping back plates */
            float z0 = -0.52f + k * 0.36f;
            box(-0.32f, 1.21f, z0, 0.32f, 1.29f + (k == 1 ? 0.02f : 0f), z0 + 0.4f, plate);
        }
        for (int sd = -1; sd <= 1; sd += 2) {   /* shoulder plates */
            box(sd < 0 ? -0.41f : 0.35f, 0.82f, -0.56f, sd < 0 ? -0.35f : 0.41f, 1.2f, -0.12f, plate);
            if (heavy) box(sd < 0 ? -0.41f : 0.35f, 0.74f, 0.0f, sd < 0 ? -0.35f : 0.41f, 1.16f, 0.5f, plate);
        }
        glPushMatrix(); glTranslatef(0f, 1.06f, -0.56f);   /* the head plate, where drawCoo puts the head */
        box(-0.17f, -0.1f, -0.45f, 0.17f, 0.17f, -0.41f, plate);
        if (heavy) box(-0.05f, 0.16f, -0.44f, 0.05f, 0.34f, -0.3f, plate);   /* a crest */
        glPopMatrix();
        if (heavy) box(-0.3f, 0.62f, -0.62f, 0.3f, 1.0f, -0.58f, plate);   /* a breastplate */
    }

    /** The Infernal Highland Ram. */
    static void drawRam(InfernalChampionSystem.Champion c, float dayLight) {
        float swing = (float) Math.sin(c.phase) * 32f * c.moving;
        float[][] legs = {{-0.17f, -0.30f, 1}, {0.17f, -0.30f, -1}, {-0.17f, 0.30f, -1}, {0.17f, 0.30f, 1}};
        for (float[] l : legs) {
            glPushMatrix(); glTranslatef(l[0], 0.5f, l[1]); glRotatef(swing * l[2], 1, 0, 0);
            box(-0.08f, -0.5f, -0.08f, 0.08f, 0f, 0.08f, MarshintinePassiveMobs.T_DARK);
            box(-0.085f, -0.5f, -0.085f, 0.085f, -0.42f, 0.085f, MarshintinePassiveMobs.T_HOOF);
            box(-0.11f, -0.22f, -0.11f, 0.11f, 0.02f, 0.11f, T_EMBER_FLEECE);
            glPopMatrix();
        }
        box(-0.34f, 0.44f, -0.5f, 0.34f, 1.04f, 0.5f, T_EMBER_FLEECE);             /* the charred fleece */
        box(-0.24f, 1.02f, -0.36f, 0.24f, 1.1f, 0.3f, T_EMBER_FLEECE);              /* a hump of it over the shoulders */
        glPushMatrix();
        glTranslatef(0f, 0.92f, -0.46f);
        glRotatef(c.chargeT > 0 ? 28f : 8f, 1, 0, 0);                               /* head down to charge */
        box(-0.16f, -0.18f, -0.34f, 0.16f, 0.16f, 0f, MarshintinePassiveMobs.T_DARK);
        box(-0.19f, 0.04f, -0.24f, 0.19f, 0.22f, 0.04f, T_EMBER_FLEECE);
        box(-0.07f, -0.14f, -0.35f, 0.07f, -0.06f, -0.33f, MarshintinePassiveMobs.T_HOOF);
        float keep = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = Math.max(keep, 0.95f);                      /* the burning eyes and ember horns light themselves */
        box(-0.165f, 0.0f, -0.31f, -0.12f, 0.05f, -0.25f, T_EMBER_HORN);
        box(0.12f, 0.0f, -0.31f, 0.165f, 0.05f, -0.25f, T_EMBER_HORN);
        MarshintinePassiveMobs.light = keep;
        for (int sd = -1; sd <= 1; sd += 2) {   /* the great curled horns: back, down, round and forward */
            glPushMatrix(); glTranslatef(sd * 0.17f, 0.13f, -0.1f);
            float w = 0.07f;
            for (int k = 0; k < 8; k++) {   /* up and back from the crown, down behind the ear, round and forward by the cheek */
                box(-w, -w, -w, w, w, w, k % 3 == 2 ? T_EMBER_HORN : MarshintinePassiveMobs.T_HORN);
                glTranslatef(sd * 0.012f, 0.06f, 0.06f);
                glRotatef(-44f, 1, 0, 0);
                w *= 0.9f;
            }
            glPopMatrix();
        }
        glPopMatrix();
        box(-0.05f, 0.8f, 0.5f, 0.05f, 1.0f, 0.58f, T_EMBER_FLEECE);   /* the tail */
    }

    /** Creature sheet tiles 218..221 (16 x 16). */
    public static int texel(int t, int x, int y, double nn) {
        int n = (int) (nn * 16);
        return switch (t) {
            case T_PLATE, T_ROSE_PLATE -> {   /* cairn slate: cool grey with grey-green lichen, a lit top edge and rivets */
                boolean edge = y == 0 || x == 0, under = y == 15 || x == 15;
                boolean rivet = (x == 3 || x == 12) && (y == 3 || y == 12);
                boolean lichen = Math.sin(x * 1.3 + y * 0.7) * Math.cos(y * 1.1 - x * 0.4) > 0.72;
                boolean vein = t == T_ROSE_PLATE && Math.abs(Math.sin(x * 0.55 + y * 0.9) * 6 - (y - 8)) < 0.8;
                int v = 112 + n;
                yield rivet ? MarshintineFauna.rgb(70, 68, 66) : vein ? MarshintineFauna.rgb(232, 128, 176)
                        : lichen ? MarshintineFauna.rgb(v - 12, v + 4, v - 22) : edge ? MarshintineFauna.rgb(v + 26, v + 28, v + 32)
                        : under ? MarshintineFauna.rgb(v - 34, v - 32, v - 28) : MarshintineFauna.rgb(v, v + 2, v + 8);
            }
            case T_EMBER_FLEECE -> {   /* charcoal curls with ember glowing in the cracks between them */
                double curl = Math.sin((x + (y % 4) * 2) * 1.6) * Math.cos(y * 1.7);
                boolean crack = curl < -0.78 && nn > 0.25;
                int v = (int) (46 + curl * 10) + n / 2;
                yield crack ? MarshintineFauna.rgb(232, (int) (98 + nn * 60), 34) : MarshintineFauna.rgb(v + 4, v, v - 2);
            }
            default -> {   /* ember horn: dark horn ringed with glowing heat */
                boolean ring = y % 4 == 1;
                yield ring ? MarshintineFauna.rgb(250, (int) (150 + nn * 50), 60) : MarshintineFauna.rgb(70 + n, 52 + n, 40 + n / 2);
            }
        };
    }
}
