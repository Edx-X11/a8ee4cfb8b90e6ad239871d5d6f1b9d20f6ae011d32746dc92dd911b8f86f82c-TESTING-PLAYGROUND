package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import static org.lwjgl.opengl.GL11.*;

public final class ScreenshotCapture {
    public static String saveFramebuffer(int w, int h) {
        try {
            Path dir = MarshintinePlatformPaths.screenshots(MarshintinePlatformPaths.dataFor(Paths.get("")));
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            Path out = dir.resolve("marshintine_" + stamp + ".png");
            ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
            glReadBuffer(GL_FRONT);
            glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int idx = ((h - 1 - y) * w + x) * 4;
                    int r = buf.get(idx) & 0xFF, g = buf.get(idx + 1) & 0xFF, b = buf.get(idx + 2) & 0xFF;
                    img.setRGB(x, y, (0xFF << 24) | (r << 16) | (g << 8) | b);
                }
            }
            ImageIO.write(img, "PNG", out.toFile());
            return out.getFileName().toString();
        } catch (Exception e) {
            return null;
        }
    }
}