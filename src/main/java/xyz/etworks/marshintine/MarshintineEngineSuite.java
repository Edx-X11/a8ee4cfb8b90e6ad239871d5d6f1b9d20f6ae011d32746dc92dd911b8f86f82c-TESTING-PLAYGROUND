package xyz.etworks.marshintine;

import org.lwjgl.glfw.GLFW;

public class MarshintineEngineSuite {

    public static boolean vsyncEnabled = true;
    public static String activePreset = "BALANCED";
    private static boolean prevFKey = false;

    // ClassiCube-style F-key view distance cycler + VSync control
    public static String tickQuickKeys(long window, boolean inGame) {
        if (window == 0L || !inGame) return null;

        boolean fDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_F) == GLFW.GLFW_PRESS
                     && GLFW.glfwGetKey(window, GLFW.GLFW_KEY_F3) != GLFW.GLFW_PRESS;
        if (fDown && !prevFKey) {
            int next = MarshintineRenderTuning.renderDistance + 2;
            if (next > 10) next = 4;
            MarshintineRenderTuning.renderDistance = next;
            MarshintineLuantiPolishEngine.saveConfig();
            prevFKey = true;
            return "[VIEW DISTANCE] CYCLED RENDER RADIUS -> " + next + " CHUNKS (LOD " + MarshintineDistantHorizonLod.lodChunkRadius + ")";
        }
        prevFKey = fDown;
        return null;
    }

    public static String toggleVsync(long window) {
        vsyncEnabled = !vsyncEnabled;
        if (window != 0L) {
            GLFW.glfwSwapInterval(vsyncEnabled ? 1 : 0);
        }
        return "[ENGINE] VSYNC " + (vsyncEnabled ? "ON (60 FPS LOCKED)" : "OFF (MAX CHUNK STREAM SPEED)");
    }

    // Horizon-inspired graphics presets (LOW, BALANCED, HIGH, ULTRA)
    public static String applyGraphicsPreset(String presetName) {
        String p = presetName.trim().toUpperCase();
        switch (p) {
            case "LOW":
                activePreset = "LOW";
                MarshintineRenderTuning.renderDistance = 4;
                MarshintineDistantHorizonLod.setLodChunks(256);
                MarshintineHdrToneMapping.hdrPreset = 0;
                break;
            case "HIGH":
                activePreset = "HIGH";
                MarshintineRenderTuning.renderDistance = 8;
                MarshintineDistantHorizonLod.setLodChunks(1024);
                MarshintineHdrToneMapping.hdrPreset = 1;
                break;
            case "ULTRA":
                activePreset = "ULTRA";
                MarshintineRenderTuning.renderDistance = 10;
                MarshintineDistantHorizonLod.setLodChunks(1536);
                MarshintineHdrToneMapping.hdrPreset = 2;
                break;
            default:
                activePreset = "BALANCED";
                MarshintineRenderTuning.renderDistance = 6;
                MarshintineDistantHorizonLod.setLodChunks(1024);
                MarshintineHdrToneMapping.hdrPreset = 0;
                break;
        }
        MarshintineLuantiPolishEngine.saveConfig();
        return "[PRESET] APPLIED " + activePreset + " (CHUNKS=" + MarshintineRenderTuning.renderDistance
             + ", LOD=" + MarshintineDistantHorizonLod.lodChunkRadius
             + ", HDR=" + MarshintineHdrToneMapping.getPresetName() + ")";
    }

    // Horizon-inspired Realm Invite Code generator & decoder
    public static String createInviteCode(long seed, double px, double py, double pz) {
        String seedHex = Long.toHexString(seed).toUpperCase();
        int ix = (int) Math.round(px);
        int iy = (int) Math.round(py);
        int iz = (int) Math.round(pz);
        return "MARSH-" + seedHex + "@" + ix + "," + iy + "," + iz;
    }

    public static String getClientDiagnostics() {
        return "[CLIENT] Preset=" + activePreset
             + " | Chunks=" + MarshintineRenderTuning.renderDistance
             + " | LOD=" + MarshintineDistantHorizonLod.lodChunkRadius
             + " | VSync=" + (vsyncEnabled ? "ON" : "OFF")
             + " | Villagers=" + MarshintineVillagerEntity.VILLAGERS.size()
             + " | Boats=" + MarshintineBoatEntity.BOATS.size()
             + " | Pipes=" + MarshintineItemPipeNetwork.NODES.size();
    }
}