package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintinePipeRenderer3D {

    public static void renderPipesAndPackets3D(double px, double pz) {
        if (MarshintineItemPipeNetwork.NODES.isEmpty() && MarshintineItemPacketEntity.PACKETS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);

        // 1. Render Pipe & Hopper Conduit Hubs
        for (MarshintineItemPipeNetwork.PipeNode n : MarshintineItemPipeNetwork.NODES.values()) {
            double dx = n.x - px, dz = n.z - pz;
            if (dx * dx + dz * dz > 64.0 * 64.0) continue;

            float r = 0.78f, g = 0.48f, b = 0.34f; // Copper-rose conduit
            if (n.kind == MarshintineItemPipeNetwork.NodeKind.HOPPER_INTAKE) { r = 0.38f; g = 0.40f; b = 0.46f; }
            else if (n.kind == MarshintineItemPipeNetwork.NodeKind.FILTER_SORTER) { r = 0.78f; g = 0.42f; b = 0.96f; }
            else if (n.kind == MarshintineItemPipeNetwork.NodeKind.SPEED_EXTRACTOR) { r = 0.96f; g = 0.45f; b = 0.71f; }

            drawBox(n.x + 0.32f, n.y + 0.32f, n.z + 0.32f, n.x + 0.68f, n.y + 0.68f, n.z + 0.68f, r, g, b);
        }

        // 2. Render In-Transit Item Packets gliding through the pipes
        glBegin(GL_QUADS);
        for (MarshintineItemPacketEntity.ItemPacket pkt : MarshintineItemPacketEntity.PACKETS) {
            float s = 0.11f;
            float x = (float) pkt.x, y = (float) pkt.y, z = (float) pkt.z;
            glColor3f(0.98f, 0.84f, 0.36f);
            glVertex3f(x - s, y + s, z - s); glVertex3f(x + s, y + s, z - s);
            glVertex3f(x + s, y + s, z + s); glVertex3f(x - s, y + s, z + s);
            glVertex3f(x - s, y - s, z + s); glVertex3f(x + s, y - s, z + s);
            glVertex3f(x + s, y - s, z - s); glVertex3f(x - s, y - s, z - s);
        }
        glEnd();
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