package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineMinecartRenderer3D {

    public static void renderRailsAndCarts3D(double px, double py, double pz) {
        if (MarshintineRailNetwork.RAILS.isEmpty() && MarshintineMinecartEntity.CARTS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);

        // 1. Render Timber-Iron Rails & Rose-Cobalt Booster Ties
        for (MarshintineRailNetwork.RailNode r : MarshintineRailNetwork.RAILS.values()) {
            double dx = r.x - px, dz = r.z - pz;
            if (dx * dx + dz * dz > 72.0 * 72.0) continue;

            float y = r.y + 0.03f;
            // Wooden cross-ties
            drawBox(r.x + 0.12f, y, r.z + 0.15f, r.x + 0.88f, y + 0.03f, r.z + 0.85f, 0.48f, 0.32f, 0.20f);

            // Metallic / Rose-energized rails
            float rr = 0.68f, rg = 0.72f, rb = 0.78f;
            if (r.kind == MarshintineRailNetwork.RailKind.POWERED_BOOSTER) { rr = 0.96f; rg = 0.45f; rb = 0.71f; }
            else if (r.kind == MarshintineRailNetwork.RailKind.DETECTOR) { rr = 0.42f; rg = 0.88f; rb = 0.98f; }
            else if (r.kind == MarshintineRailNetwork.RailKind.STATION_STOP) { rr = 0.96f; rg = 0.78f; rb = 0.28f; }

            drawBox(r.x + 0.18f, y + 0.03f, r.z + 0.02f, r.x + 0.28f, y + 0.07f, r.z + 0.98f, rr, rg, rb);
            drawBox(r.x + 0.72f, y + 0.03f, r.z + 0.02f, r.x + 0.82f, y + 0.07f, r.z + 0.98f, rr, rg, rb);
        }

        // 2. Render 3D Minecarts (Passenger, Chest Cargo, Furnace Locomotive, Apiary Cart)
        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            glPushMatrix();
            glTranslated(c.x, c.y, c.z);
            glRotatef(c.yaw, 0f, 1f, 0f);

            // Cart chassis & iron wheels
            drawBox(-0.42f, 0.08f, -0.52f, 0.42f, 0.56f, 0.52f, 0.34f, 0.36f, 0.42f);
            drawBox(-0.34f, 0.14f, -0.44f, 0.34f, 0.58f, 0.44f, 0.16f, 0.15f, 0.20f);

            if (c.type == MarshintineMinecartEntity.CartType.CHEST_CARGO) {
                drawBox(-0.32f, 0.30f, -0.36f, 0.32f, 0.78f, 0.36f, 0.68f, 0.46f, 0.24f);
            } else if (c.type == MarshintineMinecartEntity.CartType.FURNACE_LOCOMOTIVE) {
                drawBox(-0.34f, 0.30f, -0.38f, 0.34f, 0.82f, 0.38f, 0.26f, 0.26f, 0.32f);
                if (c.fuelSeconds > 0f) {
                    drawBox(-0.18f, 0.40f, 0.36f, 0.18f, 0.64f, 0.42f, 0.96f, 0.45f, 0.71f);
                }
            } else if (c.type == MarshintineMinecartEntity.CartType.APIARY_CART) {
                drawBox(-0.32f, 0.30f, -0.36f, 0.32f, 0.78f, 0.36f, 0.92f, 0.72f, 0.26f);
            }
            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static void drawBox(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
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