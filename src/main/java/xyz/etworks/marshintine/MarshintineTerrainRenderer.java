package xyz.etworks.marshintine;

import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

/**
 * GPU terrain renderer: owns the atlas-tiling GLSL shader, per-chunk VBOs and the chunk draw loop.
 *
 * Mesh snapshots are captured on the render thread with loaded-chunk reads only and packed off-thread
 * by {@link MarshintineAsyncMesher}; this class drains completed meshes, uploads them with glBufferData
 * and renders opaque chunks followed by a blended water pass.
 */
public final class MarshintineTerrainRenderer {

    private static final int VERTEX_STRIDE_BYTES = MarshintineMeshBuilder.FLOATS_PER_VERTEX * 4;

    private int terrainProgram = 0, terrainTexUniform = -1, terrainColorUniform = -1,
            terrainFogColorUniform = -1, terrainFogRangeUniform = -1, terrainFogEnabledUniform = -1,
            uDaylight = -1, uMinAmbient = -1, uBrightness = -1, uPlayerPos = -1, uHeld = -1, uHeldRadius = -1, uFires = -1, uFireRgb = -1,
            uRgbLight = -1, uLightPal = -1, uBlendLight = -1, uLightCurve = -1, uHeldColor = -1, uSunShade = -1, uSunDir = -1, uTimeMain = -1, uFlicker = -1;
    /** v0.1.5 campfire lights: up to 8 x {x, y, z, flicker strength} (strength 0 = unused). Set by the game each frame. */
    public static final float[] FIRES = new float[32];
    /** v0.1.148: each moving light's colour (8 x r, g, b), so a dropped marshdust torch glows blue and a rift violet. */
    public static final float[] FIRE_RGB = new float[24];
    static { java.util.Arrays.fill(FIRE_RGB, 1f); }

    /**
     * Per-frame lighting, set by the game before {@link #renderTerrain}. Meshes carry time-independent sky
     * light and block light per vertex; the shader multiplies sky light by {@link #daylight}, keeps the
     * brighter of sky, block and the held light, and never goes darker than {@link #minAmbient}.
     */
    public static float daylight = 1f, minAmbient = 0.05f, brightness = 0.5f;
    /** Held light (torch etc.): strength 0..1 (0 = none) and radius in blocks, centred on the player's eyes. */
    public static float heldStrength = 0f, heldRadius = 14f, heldX, heldY, heldZ;
    /** v0.1.18: colour of the held light, RGB block light on/off (Lighting Quality) and sun-side shading strength. */
    public static float heldR = 1f, heldG = 0.82f, heldB = 0.58f, rgbLight = 1f, sunShade = 1f, sunX = 0.3f, sunY = 0.9f, sunZ = 0.2f;
    /** Fog colour (already blended towards cave darkness underground). */
    public static float fogR = 0.68f, fogG = 0.78f, fogB = 0.92f;
    /** Fog distance multiplier (the Misty Veil and the sea haar pull the fog in; v0.1.12). */
    public static float fogScale = 1f;
    /** Sun phase (MarshintineGameApp.worldTime: 0 noon, 0.5 midnight) for the fancy water's glint (v0.1.12). */
    public static float sunPhase = 0f;
    /** Fancy water (v0.1.12): its own program, 0 when it failed to compile (then water is drawn the fast way). */
    private int waterProgram;
    private int wTex, wColor, wFogColor, wFogRange, wFogEnabled, wDaylight, wMinAmbient, wBrightness, wPlayer, wHeld, wHeldRadius, wTime, wSun, wSky;
    public boolean hasFancyWater() { return waterProgram != 0; }

    /** GLSL 1.20 fragment shader for Fancy water: flowing texture, wave normals, Fresnel sky reflection and sun glint. */
    static final String WATER_FS = """
            #version 120
            uniform sampler2D uTex;
            uniform vec4 uColor;
            uniform vec3 uFogColor;
            uniform vec2 uFogRange;
            uniform float uFogEnabled;
            uniform float uDaylight;
            uniform float uMinAmbient;
            uniform float uBrightness;
            uniform vec3 uPlayerPos;
            uniform float uHeld;
            uniform float uHeldRadius;
            uniform float uTime;
            uniform vec3 uSun;
            uniform vec3 uSky;
            varying vec2 vLocal;
            varying vec2 vTile;
            varying vec3 vColor;
            varying vec2 vLight;
            varying vec3 vWorld;
            varying float vFogZ;
            float wave(vec2 p) {
                return sin(p.x * 0.83 + uTime * 1.4) * 0.5 + sin(p.y * 1.21 - uTime * 1.1) * 0.35
                     + sin((p.x - p.y) * 2.3 + uTime * 2.6) * 0.15 + sin(p.x * 3.7 + p.y * 2.9 + uTime * 3.4) * 0.08;
            }
            void main() {
                vec2 uv = (vTile + fract(vLocal + vec2(uTime * 0.020, uTime * 0.013))) / vec2(16.0, ATLAS_ROWS);   // v0.1.13: 16 x 32 tile sheet
                vec4 tex = texture2D(uTex, uv);
                float sky = vLight.x * uDaylight;
                float held = 0.0;
                if (uHeld > 0.0) {
                    float f = clamp(1.0 - distance(vWorld, uPlayerPos) / uHeldRadius, 0.0, 1.0);
                    held = f * f * (3.0 - 2.0 * f) * uHeld;
                }
                float light = max(max(max(sky, vLight.y - floor(vLight.y * 0.5) * 2.0), held), uMinAmbient);   // v0.1.18: level of the packed RGB light
                light = mix(light, sqrt(light), uBrightness * 0.55);
                vec2 p = vWorld.xz;
                float e = 0.15, h0 = wave(p);
                vec3 n = normalize(vec3(-(wave(p + vec2(e, 0.0)) - h0) / e * 0.12, 1.0, -(wave(p + vec2(0.0, e)) - h0) / e * 0.12));
                vec3 V = normalize(uPlayerPos - vWorld);
                float fres = 0.06 + 0.94 * pow(1.0 - max(dot(n, V), 0.0), 4.0);
                vec3 base = tex.rgb * vColor * uColor.rgb;
                vec3 col = mix(base, base * vec3(0.55, 0.75, 0.95), 0.35 + 0.25 * sin(h0)) * light;
                col = mix(col, uSky * max(uDaylight, 0.12), fres * 0.65);
                vec3 H = normalize(normalize(uSun) + V);
                float spec = pow(max(dot(n, H), 0.0), 90.0) * smoothstep(0.0, 0.25, uSun.y) * vLight.x;
                col += vec3(1.0, 0.96, 0.86) * spec * 1.6;
                float a = clamp(mix(uColor.a * 0.9, 0.95, fres) + spec * 0.3, 0.0, 1.0);
                float fogF = 1.0;
                if (uFogEnabled > 0.5) fogF = clamp((uFogRange.y - vFogZ) / max(1.0, uFogRange.y - uFogRange.x), 0.0, 1.0);
                gl_FragColor = vec4(mix(uFogColor, col, fogF), a);
            }
            """;

    public boolean hasShader() { return terrainProgram != 0; }

    /** The shaders name the tile sheet's height as ATLAS_ROWS; this puts in {@link MarshintineAtlasMap#ROWS} (48 since v0.1.112). */
    static String withRows(String src) { return src.replace("ATLAS_ROWS", MarshintineAtlasMap.ROWS + ".0"); }

    private static int compileTerrainShader(int type, String src) {
        int sh = GL20.glCreateShader(type);
        GL20.glShaderSource(sh, withRows(src));   /* v0.1.113: the sheet's row count comes from MarshintineAtlasMap.ROWS */
        GL20.glCompileShader(sh);
        if (GL20.glGetShaderi(sh, GL20.GL_COMPILE_STATUS) == 0) {
            System.err.println("[SHADER] terrain compile failed: " + GL20.glGetShaderInfoLog(sh));
            GL20.glDeleteShader(sh);
            return 0;
        }
        return sh;
    }

    /** Must be called on the GL thread after the GL context is current. */
    public void init() {
        String vs = """
                #version 120
                attribute vec3 aPos;
                attribute vec2 aLocal;
                attribute vec3 aColor;
                attribute vec2 aTile;
                attribute vec2 aLight;
                attribute vec3 aBlkRgb;
                varying vec3 vBlkRgb;
                varying vec2 vLocal;
                varying vec2 vTile;
                varying vec3 vColor;
                varying vec2 vLight;
                varying vec3 vWorld;
                varying float vFogZ;
                void main() {
                    vec4 eye = gl_ModelViewMatrix * vec4(aPos, 1.0);
                    vFogZ = abs(eye.z);
                    gl_Position = gl_ModelViewProjectionMatrix * vec4(aPos, 1.0);
                    vLocal = aLocal;
                    vTile = aTile;
                    vColor = aColor;
                    vLight = aLight;
                    vBlkRgb = aBlkRgb;
                    vWorld = aPos;
                }
                """;
        String fs = """
                #version 120
                uniform sampler2D uTex;
                uniform vec4 uColor;
                uniform vec3 uFogColor;
                uniform vec2 uFogRange;
                uniform float uFogEnabled;
                uniform float uDaylight;
                uniform float uMinAmbient;
                uniform float uBrightness;
                uniform vec3 uPlayerPos;
                uniform float uHeld;
                uniform float uHeldRadius;
                uniform vec4 uFires[8];
                uniform vec3 uFireRgb[8];
                varying vec2 vLocal;
                varying vec2 vTile;
                varying vec3 vColor;
                varying vec2 vLight;
                varying vec3 vWorld;
                varying float vFogZ;
                """ + MarshintineLightColours.glsl() + """
                uniform vec3 uHeldColor;
                uniform float uBlendLight;
                uniform float uLightCurve;
                varying vec3 vBlkRgb;
                uniform float uSunShade;
                uniform vec3 uSunDir;
                uniform float uTime;
                uniform float uFlicker;
                void main() {
                    vec2 uv = (vTile + fract(vLocal)) / vec2(16.0, ATLAS_ROWS);   // v0.1.13: 16 x 32 tile sheet (rows 16..31 are the in-memory extension)
                    vec4 tex = texture2D(uTex, uv);
                    if (tex.a < 0.1) discard;
                    float sky = vLight.x * uDaylight;
                    vec3 blkRgb = blockRgb(vLight.y);   // v0.1.18 RGB block light
                    if (uBlendLight > 0.5) {   // v0.1.148 Better Light: the colour blended from every light, per vertex
                        float bl = max(vBlkRgb.r, max(vBlkRgb.g, vBlkRgb.b));
                        blkRgb = mix(vec3(bl), vBlkRgb, uRgbLight);
                        // v0.1.149: a falloff curve (level to the power 1.7): full beside a light and falling away faster
                        // with distance, so each torch throws its own pool of light instead of a flat wash
                        float curved = pow(bl, 1.7);
                        blkRgb *= mix(1.0, curved / max(bl, 0.0001), uLightCurve);
                    }
                    float blk = max(blkRgb.r, max(blkRgb.g, blkRgb.b));
                    float held = 0.0;
                    // v0.1.148 Better Light: moving lights mix their colours with the block light, each weighted by
                    // its strength to the fourth power, as in the mesher (the nearest light leads); brightness stays that of the strongest
                    vec3 dynMix = blkRgb * (blk * blk * blk);
                    float dynTop = blk;
                    if (uHeld > 0.0) {
                        float d = distance(vWorld, uPlayerPos);
                        float f = clamp(1.0 - d / uHeldRadius, 0.0, 1.0);
                        held = f * f * (3.0 - 2.0 * f) * uHeld;
                        float h2 = held * held; dynMix += uHeldColor * h2 * h2; dynTop = max(dynTop, held);
                    }
                    for (int i = 0; i < 8; i++) {   // moving lights: campfires, dropped torches, wisps (v0.1.5, v0.1.21)
                        if (uFires[i].w > 0.0) {
                            float fr = max(1.0, floor(uFires[i].w)), fs = fract(uFires[i].w);
                            float fd = distance(vWorld, uFires[i].xyz);
                            float ff = clamp(1.0 - fd / fr, 0.0, 1.0);
                            float fl = ff * ff * (3.0 - 2.0 * ff) * fs;
                            held = max(held, fl);
                            float f2 = fl * fl; dynMix += uFireRgb[i] * f2 * f2; dynTop = max(dynTop, fl);
                        }
                    }
                    if (uFlicker > 0.0 && blk > sky) {   // v0.1.21: torch and lamp light breathes a little
                        float fl = 1.0 + uFlicker * (0.035 * sin(uTime * 7.3 + dot(floor(vWorld), vec3(1.7, 2.3, 1.1))) + 0.02 * sin(uTime * 17.0 + vWorld.x));
                        blkRgb *= fl; blk *= fl;
                    }
                    float light = max(max(sky, blk), held);
                    light = max(light, uMinAmbient);
                    light = mix(light, sqrt(light), uBrightness * 0.55);
                    // v0.1.18: where block or held light beats the sky, take on its colour (torches warm, magma red,
                    // marshdust blue...); uRgbLight 0 gives the old single warm tint
                    vec3 src = held > blk ? uHeldColor * held : blkRgb;
                    if (uBlendLight > 0.5 && dynTop > 0.001) src = dynMix / max(0.0001, max(dynMix.r, max(dynMix.g, dynMix.b))) * dynTop;   // v0.1.148
                    vec3 hue = src / max(0.001, max(src.r, max(src.g, src.b)));
                    float warm = clamp(max(blk, held) - sky, 0.0, 1.0);
                    vec3 tint = mix(vec3(1.0), mix(vec3(1.12, 1.0, 0.84), hue * 1.08, uRgbLight), warm);
                    // v0.1.18 Lighting Quality High: faces turned from the sun fall into soft shade by day
                    vec3 nrm = normalize(cross(dFdx(vWorld), dFdy(vWorld)));
                    float facing = dot(nrm, normalize(uSunDir));
                    tint *= 1.0 - uSunShade * clamp(-facing, 0.0, 1.0) * 0.28 * uDaylight * vLight.x;
                    vec3 rgb = tex.rgb * vColor * uColor.rgb * light * tint;
                    float fogF = 1.0;
                    if (uFogEnabled > 0.5) {
                        fogF = clamp((uFogRange.y - vFogZ) / max(1.0, uFogRange.y - uFogRange.x), 0.0, 1.0);
                    }
                    gl_FragColor = vec4(mix(uFogColor, rgb, fogF), tex.a * uColor.a);
                }
                """;
        int v = compileTerrainShader(GL20.GL_VERTEX_SHADER, vs);
        int f = compileTerrainShader(GL20.GL_FRAGMENT_SHADER, fs);
        if (v == 0 || f == 0) { terrainProgram = 0; return; }
        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, v); GL20.glAttachShader(prog, f);
        GL20.glBindAttribLocation(prog, 0, "aPos");
        GL20.glBindAttribLocation(prog, 1, "aLocal");
        GL20.glBindAttribLocation(prog, 2, "aColor");
        GL20.glBindAttribLocation(prog, 3, "aTile");
        GL20.glBindAttribLocation(prog, 4, "aLight");
        GL20.glBindAttribLocation(prog, 5, "aBlkRgb");   // v0.1.148
        GL20.glLinkProgram(prog);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == 0) {
            System.err.println("[SHADER] terrain link failed: " + GL20.glGetProgramInfoLog(prog));
            GL20.glDeleteProgram(prog);
            GL20.glDeleteShader(v); GL20.glDeleteShader(f);
            terrainProgram = 0;
            return;
        }
        GL20.glDeleteShader(v); GL20.glDeleteShader(f);
        terrainProgram = prog;
        terrainTexUniform = GL20.glGetUniformLocation(prog, "uTex");
        terrainColorUniform = GL20.glGetUniformLocation(prog, "uColor");
        terrainFogColorUniform = GL20.glGetUniformLocation(prog, "uFogColor");
        terrainFogRangeUniform = GL20.glGetUniformLocation(prog, "uFogRange");
        terrainFogEnabledUniform = GL20.glGetUniformLocation(prog, "uFogEnabled");
        uDaylight = GL20.glGetUniformLocation(prog, "uDaylight");
        uMinAmbient = GL20.glGetUniformLocation(prog, "uMinAmbient");
        uBrightness = GL20.glGetUniformLocation(prog, "uBrightness");
        uPlayerPos = GL20.glGetUniformLocation(prog, "uPlayerPos");
        uHeld = GL20.glGetUniformLocation(prog, "uHeld");
        uHeldRadius = GL20.glGetUniformLocation(prog, "uHeldRadius");
        uFires = GL20.glGetUniformLocation(prog, "uFires"); uFireRgb = GL20.glGetUniformLocation(prog, "uFireRgb");
        uRgbLight = GL20.glGetUniformLocation(prog, "uRgbLight"); uLightPal = GL20.glGetUniformLocation(prog, "uLightPal"); uBlendLight = GL20.glGetUniformLocation(prog, "uBlendLight"); uLightCurve = GL20.glGetUniformLocation(prog, "uLightCurve");   /* v0.1.148 */ uHeldColor = GL20.glGetUniformLocation(prog, "uHeldColor");
        uSunShade = GL20.glGetUniformLocation(prog, "uSunShade"); uSunDir = GL20.glGetUniformLocation(prog, "uSunDir");
        uTimeMain = GL20.glGetUniformLocation(prog, "uTime"); uFlicker = GL20.glGetUniformLocation(prog, "uFlicker");   // v0.1.21
        System.out.println("[RENDER] Terrain VBO shader initialized (id=" + terrainProgram + ")");
        initWater(vs);
    }

    /** Builds the Fancy water program from the terrain vertex shader; on any failure water stays on the fast path. */
    private void initWater(String vs) {
        int v = compileTerrainShader(GL20.GL_VERTEX_SHADER, vs), f = compileTerrainShader(GL20.GL_FRAGMENT_SHADER, WATER_FS);
        if (v == 0 || f == 0) { if (v != 0) GL20.glDeleteShader(v); if (f != 0) GL20.glDeleteShader(f); System.err.println("[RENDER] fancy water unavailable, using fast water"); return; }
        int prog = GL20.glCreateProgram();
        GL20.glAttachShader(prog, v); GL20.glAttachShader(prog, f);
        String[] attrs = {"aPos", "aLocal", "aColor", "aTile", "aLight", "aBlkRgb"};
        for (int i = 0; i < attrs.length; i++) GL20.glBindAttribLocation(prog, i, attrs[i]);
        GL20.glLinkProgram(prog);
        GL20.glDeleteShader(v); GL20.glDeleteShader(f);
        if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == 0) { System.err.println("[SHADER] water link failed: " + GL20.glGetProgramInfoLog(prog)); GL20.glDeleteProgram(prog); return; }
        waterProgram = prog;
        wTex = GL20.glGetUniformLocation(prog, "uTex"); wColor = GL20.glGetUniformLocation(prog, "uColor");
        wFogColor = GL20.glGetUniformLocation(prog, "uFogColor"); wFogRange = GL20.glGetUniformLocation(prog, "uFogRange"); wFogEnabled = GL20.glGetUniformLocation(prog, "uFogEnabled");
        wDaylight = GL20.glGetUniformLocation(prog, "uDaylight"); wMinAmbient = GL20.glGetUniformLocation(prog, "uMinAmbient"); wBrightness = GL20.glGetUniformLocation(prog, "uBrightness");
        wPlayer = GL20.glGetUniformLocation(prog, "uPlayerPos"); wHeld = GL20.glGetUniformLocation(prog, "uHeld"); wHeldRadius = GL20.glGetUniformLocation(prog, "uHeldRadius");
        wTime = GL20.glGetUniformLocation(prog, "uTime"); wSun = GL20.glGetUniformLocation(prog, "uSun"); wSky = GL20.glGetUniformLocation(prog, "uSky");
        System.out.println("[RENDER] Fancy water shader initialized (id=" + waterProgram + ")");
    }

    /** The sun's direction for a sun phase (0 noon, 0.25 sunset, 0.5 midnight); pure, for tests. */
    public static float[] sunDirection(float phase) {
        double a = phase * Math.PI * 2.0;
        float x = (float) Math.sin(a), y = (float) Math.cos(a), z = 0.28f, l = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[]{x / l, y / l, z / l};
    }

    /** Switches to the Fancy water program with the same lighting and fog as the terrain pass. */
    private void beginFancyWater(float time, float r, float g, float b, float a) {
        GL20.glUseProgram(waterProgram);
        GL20.glUniform1i(wTex, 0);
        GL20.glUniform4f(wColor, r, g, b, a);
        GL20.glUniform3f(wFogColor, fogR, fogG, fogB);
        GL20.glUniform1f(wDaylight, daylight); GL20.glUniform1f(wMinAmbient, minAmbient); GL20.glUniform1f(wBrightness, brightness);
        GL20.glUniform3f(wPlayer, heldX, heldY, heldZ); GL20.glUniform1f(wHeld, heldStrength); GL20.glUniform1f(wHeldRadius, Math.max(1f, heldRadius));
        GL20.glUniform1f(wTime, time % 3600f);
        float[] s = sunDirection(sunPhase);
        GL20.glUniform3f(wSun, s[0], s[1], s[2]);
        GL20.glUniform3f(wSky, fogR * 0.5f + 0.21f * daylight, fogG * 0.5f + 0.32f * daylight, fogB * 0.5f + 0.48f * daylight);
        if (MarshintineRenderTuning.fogEnabled) {
            float fogEnd = (MarshintineFarTerrain.fogBlocks > 0f ? MarshintineFarTerrain.fogBlocks : MarshintineRenderTuning.renderDistance * 15.5f) * fogScale;   /* v0.1.157 the far land's haze when it is drawn */
            GL20.glUniform2f(wFogRange, fogEnd * MarshintineFarTerrain.fogStart(), fogEnd); GL20.glUniform1f(wFogEnabled, 1f);
        } else GL20.glUniform1f(wFogEnabled, 0f);
    }

    /** Deletes the shader and every chunk VBO (call on the GL thread before destroying the context). */
    public void cleanup(InfiniteChunkWorld world) {
        if (terrainProgram != 0) {
            GL20.glDeleteProgram(terrainProgram);
            terrainProgram = 0;
        }
        if (waterProgram != 0) { GL20.glDeleteProgram(waterProgram); waterProgram = 0; }
        if (world == null) return;
        for (InfiniteChunkWorld.Chunk c : world.chunks.values()) {
            if (c.displayList != 0) { glDeleteLists(c.displayList, 1); c.displayList = 0; }
            if (c.vboOpaque != 0) { glDeleteBuffers(c.vboOpaque); c.vboOpaque = 0; }
            if (c.vboWater != 0) { glDeleteBuffers(c.vboWater); c.vboWater = 0; }
            if (c.vboDeep != 0) { glDeleteBuffers(c.vboDeep); c.vboDeep = 0; }
            if (c.vboTranslucent != 0) { glDeleteBuffers(c.vboTranslucent); c.vboTranslucent = 0; }
        }
    }

    private void beginTerrainPass(float day, float gR, float gB) {
        glColor4f(1f, 1f, 1f, 1f);
        if (terrainProgram == 0) {
            glEnableClientState(GL_VERTEX_ARRAY);
            glEnableClientState(GL_TEXTURE_COORD_ARRAY);
            glEnableClientState(GL_COLOR_ARRAY);
            return;
        }
        GL20.glUseProgram(terrainProgram);
        GL20.glUniform1i(terrainTexUniform, 0);
        GL20.glUniform4f(terrainColorUniform, 1f, 1f, 1f, 1f);
        GL20.glUniform3f(terrainFogColorUniform, fogR, fogG, fogB);
        GL20.glUniform1f(uDaylight, daylight);
        GL20.glUniform1f(uMinAmbient, minAmbient);
        GL20.glUniform1f(uBrightness, brightness);
        GL20.glUniform3f(uPlayerPos, heldX, heldY, heldZ);
        GL20.glUniform1f(uHeld, heldStrength);
        GL20.glUniform1f(uHeldRadius, Math.max(1f, heldRadius));
        if (uFires >= 0) GL20.glUniform4fv(uFires, FIRES);
        if (uFireRgb >= 0) GL20.glUniform3fv(uFireRgb, FIRE_RGB);   // v0.1.148
        if (uRgbLight >= 0) GL20.glUniform1f(uRgbLight, rgbLight);
        if (uLightPal >= 0) GL20.glUniform3fv(uLightPal, MarshintineLightColours.PALETTE);
        if (uBlendLight >= 0) GL20.glUniform1f(uBlendLight, MarshintineMeshBuilder.blendLight() ? 1f : 0f);
        if (uLightCurve >= 0) GL20.glUniform1f(uLightCurve, MarshintineBetterLight.lightCurve);   // v0.1.149   /* v0.1.148: 16 colours, 8 of them given by BratRBI-iAPI */
        if (uHeldColor >= 0) GL20.glUniform3f(uHeldColor, heldR, heldG, heldB);
        if (uSunShade >= 0) GL20.glUniform1f(uSunShade, sunShade);
        if (uSunDir >= 0) GL20.glUniform3f(uSunDir, sunX, sunY, sunZ);
        if (uTimeMain >= 0) GL20.glUniform1f(uTimeMain, (float) (System.nanoTime() % 3_600_000_000_000L / 1e9));
        if (uFlicker >= 0) GL20.glUniform1f(uFlicker, GameOptions.lightFlicker ? 1f : 0f);
        if (MarshintineRenderTuning.fogEnabled) {
            float fogEnd = (MarshintineFarTerrain.fogBlocks > 0f ? MarshintineFarTerrain.fogBlocks : MarshintineRenderTuning.renderDistance * 15.5f) * fogScale;   /* v0.1.157 the far land's haze when it is drawn */
            GL20.glUniform2f(terrainFogRangeUniform, fogEnd * MarshintineFarTerrain.fogStart(), fogEnd);
            GL20.glUniform1f(terrainFogEnabledUniform, 1f);
        } else {
            GL20.glUniform1f(terrainFogEnabledUniform, 0f);
        }
        for (int i = 0; i < 6; i++) GL20.glEnableVertexAttribArray(i);
    }

    /** The terrain program's uniforms survive a program switch, so only the colour needs resetting. */
    private void beginTerrainUniformsAgain() { GL20.glUniform4f(terrainColorUniform, 1f, 1f, 1f, 1f); }

    private void endTerrainPass() {
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        if (terrainProgram == 0) {
            glDisableClientState(GL_VERTEX_ARRAY);
            glDisableClientState(GL_TEXTURE_COORD_ARRAY);
            glDisableClientState(GL_COLOR_ARRAY);
            return;
        }
        for (int i = 0; i < 6; i++) GL20.glDisableVertexAttribArray(i);
        GL20.glUseProgram(0);
    }

    private void setTerrainColor(float r, float g, float b, float a) {
        glColor4f(r, g, b, a);
        if (terrainProgram != 0) GL20.glUniform4f(terrainColorUniform, r, g, b, a);
    }

    private void drawChunkOpaque(InfiniteChunkWorld.Chunk c) { drawVbo(c.vboOpaque, c.opaqueVertices); }

    private void drawChunkWater(InfiniteChunkWorld.Chunk c) { drawVbo(c.vboWater, c.waterVertices); }

    private void drawChunkDeep(InfiniteChunkWorld.Chunk c) { drawVbo(c.vboDeep, c.deepVertices); }

    private void drawChunkTranslucent(InfiniteChunkWorld.Chunk c) { drawVbo(c.vboTranslucent, c.translucentVertices); }

    private void drawVbo(int vbo, int verts) {
        if (vbo == 0 || verts <= 0) return;
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        if (terrainProgram != 0) {
            GL20.glVertexAttribPointer(0, 3, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 0L);
            GL20.glVertexAttribPointer(1, 2, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 12L);
            GL20.glVertexAttribPointer(2, 3, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 20L);
            GL20.glVertexAttribPointer(3, 2, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 32L);
            GL20.glVertexAttribPointer(4, 2, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 40L);
            GL20.glVertexAttribPointer(5, 3, GL_FLOAT, false, VERTEX_STRIDE_BYTES, 48L);   // v0.1.148 blended light colour
        } else {
            glVertexPointer(3, GL_FLOAT, VERTEX_STRIDE_BYTES, 0L);
            glTexCoordPointer(2, GL_FLOAT, VERTEX_STRIDE_BYTES, 12L);
            glColorPointer(3, GL_FLOAT, VERTEX_STRIDE_BYTES, 20L);
        }
        glDrawArrays(GL_QUADS, 0, verts);
    }

    private int uploadVertexBuffer(int vbo, float[] data, int vertexCount) {
        int floats = vertexCount * MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        if (floats <= 0) {
            if (vbo != 0) glDeleteBuffers(vbo);
            return 0;
        }
        if (vbo == 0) vbo = glGenBuffers();
        FloatBuffer buf = MemoryUtil.memAllocFloat(floats);
        buf.put(data, 0, floats).flip();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, buf, GL_STATIC_DRAW);
        MemoryUtil.memFree(buf);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        return vbo;
    }

    /** Render thread: uploads a finished MeshData into the chunk's VBOs. */
    public void uploadChunkMesh(InfiniteChunkWorld.Chunk c) {
        MarshintineMeshBuilder.MeshData d = c.pendingMesh;
        if (d == null) return;
        c.pendingMesh = null;
        if (d.revision != c.meshRevision) return;
        boolean wasNew = !c.hasMesh;
        c.vboOpaque = uploadVertexBuffer(c.vboOpaque, d.opaque, d.opaqueVertices);
        c.opaqueVertices = d.opaqueVertices;
        c.vboWater = uploadVertexBuffer(c.vboWater, d.water, d.waterVertices);
        c.waterVertices = d.waterVertices;
        c.vboDeep = uploadVertexBuffer(c.vboDeep, d.deep, d.deepVertices);
        c.vboTranslucent = uploadVertexBuffer(c.vboTranslucent, d.translucent, d.translucentVertices);
        c.translucentVertices = d.translucentVertices;
        c.deepVertices = d.deepVertices;
        c.hasDeep = d.hasDeep;
        c.deepCutY = d.deepCutY;
        c.hasMesh = true;
        // dirty is cleared when a rebuild is scheduled; clearing it again here would swallow a block edit
        // made while this mesh was still being built.
        if (!wasNew) c.fadeIn = 1.0f;
    }

    /** Synchronous capture + pack + upload. Used by the loading screen to pre-mesh the spawn 5x5 on the GL thread. */
    public void rebuildChunkSync(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                 double px, double py, double pz, int heldItem, float lightTime) {
        if (c == null) return;
        c.dirty = false;
        c.requestedDeep = true;
        c.meshComplete = neighboursLoaded(world, c.cx, c.cz);
        int revision = ++c.meshRevision;
        MarshintineMeshBuilder.Snapshot snap;
        try {
            snap = MarshintineMeshBuilder.captureSnapshot(world, c, seed, px, py, pz, heldItem, lightTime, true);
        } catch (Throwable t) {
            return;
        }
        c.pendingMesh = MarshintineMeshBuilder.build(snap, revision);
        uploadChunkMesh(c);
    }

    /**
     * Snapshot (loaded chunks only) + queue off-thread packing for one chunk.
     * Never calls InfiniteChunkWorld.getBlock(); worldgen is not triggered on the render thread.
     */
    public void scheduleChunkRebuild(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                     double px, double py, double pz, int heldItem, float lightTime) {
        scheduleChunkRebuild(world, c, seed, px, py, pz, heldItem, lightTime, true);
    }

    public void scheduleChunkRebuild(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                     double px, double py, double pz, int heldItem, float lightTime,
                                     boolean includeDeep) {
        c.dirty = false;
        c.requestedDeep = includeDeep;
        c.meshComplete = neighboursLoaded(world, c.cx, c.cz);
        MarshintineAsyncMesher.submitChunkMesh(world, c, seed, px, py, pz, heldItem, lightTime, includeDeep);
    }

    /** True when an opaque block (not leaves or logs) lies above the eye in the player's column: cave, tunnel or overhang. */
    static boolean hasRoofAbove(InfiniteChunkWorld world, double x, double eyeY, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        InfiniteChunkWorld.Chunk c = world.chunks.get(InfiniteChunkWorld.key(Math.floorDiv(bx, 16), Math.floorDiv(bz, 16)));
        if (c == null) return false;
        int top = c.columnTop(Math.floorMod(bx, 16), Math.floorMod(bz, 16));
        for (int y = (int) Math.floor(eyeY) + 1; y <= top; y++) {
            byte b = world.getBlockIfLoaded(bx, y, bz);
            if (b != 0 && b != 4 && b != 5 && b != 6 && b != 97 && MarshintineMeshBuilder.isCutOccluder(b)) return true;
        }
        return false;
    }

    /** True when all 8 surrounding chunks exist, so border faces and the deep-cut height are final. */
    private static boolean neighboursLoaded(InfiniteChunkWorld world, int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && !world.chunks.containsKey(InfiniteChunkWorld.key(cx + dx, cz + dz))) return false;
            }
        }
        return true;
    }

    /** Chunk radius actually streamed, meshed and drawn (follows the render-distance setting). */
    public static int activeRadius() {
        return Math.max(2, Math.min(12, MarshintineRenderTuning.renderDistance));
    }

    /** Cave geometry is always built AND drawn for every chunk within this Chebyshev radius of the player. */
    public static final int DEEP_RADIUS = 2;
    /** ...and one chunk further while the player is under a roof (in a cave or tunnel). */
    public static final int DEEP_RADIUS_UNDERGROUND = 3;
    private static final int DEEP_EVICT_RADIUS = DEEP_RADIUS_UNDERGROUND + 1; // VBO freed beyond this
    private static final int MAX_FAR_REBUILDS_PER_FRAME = 4;

    /**
     * Draws the visible chunk ring (opaque pass + optional batched transparent water pass).
     * The terrain atlas texture must already be bound to unit 0 with GL_TEXTURE_2D enabled.
     */
    public void renderTerrain(InfiniteChunkWorld world, double px, double py, double pz, float yaw,
                              float frameDt, float time, long seed, int heldItem, boolean renderWater,
                              float day, float gR, float gB) {
        int pcx = Math.floorDiv((int) Math.floor(px), 16), pcz = Math.floorDiv((int) Math.floor(pz), 16);
        int r = activeRadius(), built = 0;
        // Stream one ring further than we draw so every drawn chunk can be meshed against real neighbours.
        MarshintineAsyncChunkWorker.queueSpiralAround(world, pcx, pcz, r + 1);
        MarshintineRenderTuning.culledChunksThisFrame = 0;
        MarshintineAsyncMesher.drainCompleted(world);
        // Cave walls are built and drawn for every chunk within DEEP_RADIUS, so any opening the player makes
        // (mining into a hillside, digging a shaft, a natural cave mouth) never shows missing faces nearby.
        // Under a roof the player can see further along passages, so the radius grows by one chunk.
        int deepRadius = hasRoofAbove(world, px, py + 1.62, pz) ? DEEP_RADIUS_UNDERGROUND : DEEP_RADIUS;
        beginTerrainPass(day, gR, gB);
        for (int[] off : MarshintineChunkOptimizer.getSpiralOffsets(r)) {
            int dx = off[0], dz = off[1];
            int cheb = Math.max(Math.abs(dx), Math.abs(dz));
            boolean visible = MarshintineRenderTuning.isChunkVisible(pcx + dx, pcz + dz, px, pz, yaw);
            if (!visible) MarshintineRenderTuning.culledChunksThisFrame++;
            if (!visible && cheb > deepRadius) continue; // far chunks behind the camera wait until looked at
            InfiniteChunkWorld.Chunk c = world.chunks.get(InfiniteChunkWorld.key(pcx + dx, pcz + dz));
            if (c == null) continue;
            if (c.pendingMesh != null) uploadChunkMesh(c);

            boolean wantDeep = cheb <= deepRadius;
            if (cheb > DEEP_EVICT_RADIUS && c.vboDeep != 0) {
                glDeleteBuffers(c.vboDeep);
                c.vboDeep = 0; c.deepVertices = 0; c.hasDeep = false; c.requestedDeep = false;
            }
            boolean near = cheb <= 1;
            boolean nb = neighboursLoaded(world, c.cx, c.cz);
            if (!c.dirty && c.meshRevision > 0) {
                // Re-mesh once when the cave section becomes needed, or once the neighbours have arrived.
                if ((wantDeep && !c.requestedDeep) || (!c.meshComplete && nb)) c.dirty = true;
            }
            if (c.dirty && (nb || near) && (near || built < MAX_FAR_REBUILDS_PER_FRAME)) {
                scheduleChunkRebuild(world, c, seed, px, py, pz, heldItem, time, wantDeep);
                if (!near) built++;
            }
            if (visible && c.hasMesh) {
                boolean drawDeep = cheb <= deepRadius && c.vboDeep != 0 && c.deepVertices > 0;
                boolean drawTop = c.vboOpaque != 0 && c.opaqueVertices > 0;
                if (!drawTop && !drawDeep) continue;
                if (c.fadeIn < 1.0f) {
                    c.fadeIn = Math.min(1.0f, c.fadeIn + frameDt * 2.8f);
                    float yOff = -(1.0f - c.fadeIn) * (1.0f - c.fadeIn) * 1.4f;
                    glPushMatrix(); glTranslatef(0f, yOff, 0f);
                    if (drawTop) drawChunkOpaque(c);
                    if (drawDeep) drawChunkDeep(c);
                    glPopMatrix();
                } else {
                    if (drawTop) drawChunkOpaque(c);
                    if (drawDeep) drawChunkDeep(c);
                }
            }
        }
        if (renderWater) {
            glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
            float waterAlpha = 0.74f + (float) Math.sin(time * 2f) * 0.05f;
            boolean fancy = GameOptions.fancyWater && waterProgram != 0 && terrainProgram != 0;   // v0.1.12
            if (fancy) beginFancyWater(time, 0.30f, 0.56f, 0.96f, 0.70f);
            else setTerrainColor(0.24f, 0.50f, 0.94f, waterAlpha);
            for (int[] off : MarshintineChunkOptimizer.getSpiralOffsets(r)) {
                InfiniteChunkWorld.Chunk c = world.chunks.get(InfiniteChunkWorld.key(pcx + off[0], pcz + off[1]));
                if (c == null || c.vboWater == 0 || c.waterVertices <= 0) continue;
                if (c.fadeIn < 1.0f) {
                    float yOff = -(1.0f - c.fadeIn) * (1.0f - c.fadeIn) * 1.4f;
                    glPushMatrix(); glTranslatef(0f, yOff, 0f); drawChunkWater(c); glPopMatrix();
                } else drawChunkWater(c);
            }
            if (fancy) { GL20.glUseProgram(terrainProgram); beginTerrainUniformsAgain(); }
            setTerrainColor(1f, 1f, 1f, 1f);
            glDepthMask(true);
        }
        // Translucent pass (sea ice): after all opaque terrain and water, depth-tested but not depth-writing,
        // so ice never hides the blocks behind it and solid faces next to ice are always drawn.
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthFunc(GL_LEQUAL); glDepthMask(false);
        setTerrainColor(0.92f, 0.97f, 1.0f, 0.62f);
        for (int[] off : MarshintineChunkOptimizer.getSpiralOffsets(r)) {
            InfiniteChunkWorld.Chunk c = world.chunks.get(InfiniteChunkWorld.key(pcx + off[0], pcz + off[1]));
            if (c == null || c.vboTranslucent == 0 || c.translucentVertices <= 0) continue;
            drawChunkTranslucent(c);
        }
        setTerrainColor(1f, 1f, 1f, 1f);
        glDepthMask(true);
        endTerrainPass();
    }
}
