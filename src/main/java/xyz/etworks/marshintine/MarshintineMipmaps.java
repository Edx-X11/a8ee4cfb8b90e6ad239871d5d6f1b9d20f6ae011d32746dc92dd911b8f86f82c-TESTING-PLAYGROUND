package xyz.etworks.marshintine;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_TEXTURE_MAX_LEVEL;

/**
 * Alpha v0.1.204: mipmaps for the terrain atlas, so leaves and fine textures stop shimmering and flickering in the
 * distance. Each level halves the sheet; the atlas tiles are 64 px and every level keeps to whole tiles (64 -> 4 px),
 * so no tile bleeds into its neighbour. Colour is averaged by coverage, and cut-out alpha (leaves, grass, flowers) is
 * kept a little fuller than a plain average so trees don't thin out far away. Options: Mipmaps on or off.
 */
public final class MarshintineMipmaps {
    private MarshintineMipmaps() {}

    public static final int LEVELS = 4;

    /** Halves an ARGB sheet: alpha-weighted colour, coverage-kept alpha. */
    public static int[] half(int[] src, int w, int h) {
        int hw = w / 2, hh = h / 2;
        int[] out = new int[hw * hh];
        for (int y = 0; y < hh; y++) for (int x = 0; x < hw; x++) {
            int a = 0, r = 0, g = 0, b = 0, n = 0, opaqueish = 0;
            for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) {
                int c = src[(y * 2 + dy) * w + x * 2 + dx], ca = c >>> 24;
                a += ca;
                if (ca > 0) { r += ((c >> 16) & 255) * ca; g += ((c >> 8) & 255) * ca; b += (c & 255) * ca; n += ca; }
                if (ca >= 128) opaqueish++;
            }
            int oa = opaqueish >= 2 ? 255 : opaqueish == 1 ? 170 : a / 4;   /* keep cut-outs solid where half the texels are */
            if (n == 0) { out[y * hw + x] = 0; continue; }
            out[y * hw + x] = (oa << 24) | ((r / n) << 16) | ((g / n) << 8) | (b / n);
        }
        return out;
    }

    /** After level 0 of the terrain atlas is uploaded (texture bound): the smaller levels, and a mipmapped filter. */
    public static void upload(int[] pixels, int w, int h) {
        if (!GameOptions.mipmaps || w % 64 != 0 || h % 64 != 0) return;
        int[] cur = pixels; int cw = w, ch = h, level = 0;
        while (level < LEVELS && cw >= 2 && ch >= 2) {
            cur = half(cur, cw, ch); cw /= 2; ch /= 2; level++;
            ByteBuffer buf = MemoryUtil.memAlloc(cw * ch * 4);
            for (int argb : cur) buf.put((byte) ((argb >>> 16) & 0xFF)).put((byte) ((argb >>> 8) & 0xFF)).put((byte) (argb & 0xFF)).put((byte) ((argb >>> 24) & 0xFF));
            buf.flip();
            glTexImage2D(GL_TEXTURE_2D, level, GL_RGBA8, cw, ch, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            MemoryUtil.memFree(buf);
        }
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, level);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST_MIPMAP_LINEAR);
    }
}
