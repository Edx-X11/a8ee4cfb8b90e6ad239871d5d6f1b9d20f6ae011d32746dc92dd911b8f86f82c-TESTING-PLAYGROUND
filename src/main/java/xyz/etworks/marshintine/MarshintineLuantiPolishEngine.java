package xyz.etworks.marshintine;

import org.lwjgl.glfw.GLFW;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class MarshintineLuantiPolishEngine {

    public static float baseFov = 70.0f;
    public static float zoomFov = 22.0f;
    public static float currentFov = 70.0f;
    public static boolean fogEnabled = true;

    private static boolean prevPlus = false;
    private static boolean prevMinus = false;

    public static void loadConfig() {
        try {
            Path cfg = Paths.get("marshintine.conf");
            if (!Files.exists(cfg)) {
                saveConfig();
                return;
            }
            for (String raw : Files.readAllLines(cfg, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                String[] kv = line.split("=", 2);
                String k = kv[0].trim();
                String v = kv[1].trim();
                switch (k) {
                    case "viewing_range":
                        MarshintineRenderTuning.renderDistance = Math.max(3, Math.min(10, Integer.parseInt(v)));
                        break;
                    case "lod_chunks":
                        MarshintineDistantHorizonLod.setLodChunks(Integer.parseInt(v));
                        break;
                    case "fov":
                        baseFov = Math.max(50f, Math.min(105f, Float.parseFloat(v)));
                        currentFov = baseFov;
                        break;
                    case "enable_fog":
                        fogEnabled = Boolean.parseBoolean(v);
                        break;
                    case "hdr_preset":
                        MarshintineHdrToneMapping.hdrPreset = Math.max(0, Math.min(3, Integer.parseInt(v)));
                        break;
                }
            }
        } catch (Exception ignored) {}
    }

    public static void saveConfig() {
        try {
            String content =
                "# Marshintine Engine Configuration (Luanti-style .conf)\n" +
                "viewing_range = " + MarshintineRenderTuning.renderDistance + "\n" +
                "lod_chunks = " + MarshintineDistantHorizonLod.lodChunkRadius + "\n" +
                "fov = " + baseFov + "\n" +
                "enable_fog = " + fogEnabled + "\n" +
                "hdr_preset = " + MarshintineHdrToneMapping.hdrPreset + "\n";
            Files.writeString(Paths.get("marshintine.conf"), content, StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    public static void tickControls(long window, float dt, Object chatIgnored, boolean inGame) { tickControls(window, dt, inGame); }

    public static String tickControls(long window, float dt, boolean inGame) {
        if (window == 0L || !inGame) return null;

        boolean zHeld = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_Z) == GLFW.GLFW_PRESS;
        float targetFov = zHeld ? zoomFov : baseFov;
        currentFov += (targetFov - currentFov) * Math.min(1.0f, dt * 14.0f);

        boolean plusDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_EQUAL) == GLFW.GLFW_PRESS
                        || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_KP_ADD) == GLFW.GLFW_PRESS;
        boolean minusDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_MINUS) == GLFW.GLFW_PRESS
                         || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_KP_SUBTRACT) == GLFW.GLFW_PRESS;

        if (plusDown && !prevPlus) {
            MarshintineRenderTuning.renderDistance = Math.min(10, MarshintineRenderTuning.renderDistance + 1);
            saveConfig();
            return "[VIEW RANGE] CHUNK RADIUS -> " + MarshintineRenderTuning.renderDistance;
        }
        if (minusDown && !prevMinus) {
            MarshintineRenderTuning.renderDistance = Math.max(3, MarshintineRenderTuning.renderDistance - 1);
            saveConfig();
            return "[VIEW RANGE] CHUNK RADIUS -> " + MarshintineRenderTuning.renderDistance;
        }
        prevPlus = plusDown;
        prevMinus = minusDown;
        return null;
    }
}