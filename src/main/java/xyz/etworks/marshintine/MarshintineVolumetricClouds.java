package xyz.etworks.marshintine;

import org.lwjgl.opengl.GL20;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.155 Highland Skies: <b>volumetric clouds</b>.
 *
 * <p>The old clouds were flat 12-block tiles. These are a layer of real cloud between Y {@link #BASE} and Y {@link #TOP}
 * that the sky is marched through, pixel by pixel, in a shader:
 * <ul>
 *   <li><b>Shape.</b> A tiling noise sheet (made here, in memory, once) holds a coverage map, puffy cell noise and fine
 *       detail. Where the coverage is strong the cloud rises higher, so each cloud is a rounded heap on a flat base, the
 *       way Highland cumulus sit over the glens, and the fine noise frays its edges.</li>
 *   <li><b>Light.</b> Each step looks a little way towards the sun to see how much cloud is in the way (Beer's law),
 *       with the bright rim you see round a cloud near the sun and the darker, denser underside. By day the sun is white
 *       gold, at dawn and dusk the clouds take its orange and rose, and at night they are lit faintly by the moon.</li>
 *   <li><b>Weather.</b> Fair days have scattered heaps (how many changes from day to day); rain closes the sky in; a
 *       thunderstorm piles the cloud up thick and dark. The change is gradual.</li>
 *   <li><b>Drift.</b> The whole layer drifts east with the wind, and its edges slowly change shape as it goes.</li>
 * </ul>
 * The clouds are drawn on two flat sheets (the layer's floor and roof, whichever the camera sees through), depth-tested
 * against the world, so mountains and buildings in front hide them. CLOUDS in Video Settings switches between
 * VOLUMETRIC, the old CLASSIC tiles and OFF; if the graphics card cannot build the shader, the classic clouds are used.
 */
public final class MarshintineVolumetricClouds {
    private MarshintineVolumetricClouds() {}

    public static final int BASE = InfiniteChunkWorld.CLOUD_HEIGHT - 34, TOP = InfiniteChunkWorld.CLOUD_HEIGHT + 38;   /* v0.1.159 a deeper layer, for full heaped clouds */
    public static final int NOISE_SIZE = 256;
    /** Blocks a second the layer drifts east (and a little south). */
    public static final float WIND_X = 2.2f, WIND_Z = 0.45f;
    /** Coverage of the sky: fair (before the day's own change), rain, thunderstorm. */
    public static final float FAIR = 0.46f, RAIN = 0.74f, STORM = 0.93f;
    /** The far edge of the sheets (blocks from the camera), and the far plane they need. */
    public static final double RADIUS = 1000.0, FAR_PLANE = 1150.0;

    /** The showcase can force a storm. */
    public static volatile boolean forceStorm = false;

    private static int prog, tex, heightTex;
    private static boolean built, failed;
    private static float cover = -1f, storm = 0f;
    private static float lastTime = Float.NaN;

    /** True when the volumetric clouds can be drawn (the option is on and the shader built, or has not been tried). */
    public static boolean active() { return GameOptions.volumetricClouds && !failed; }

    // ---- shaders -------------------------------------------------------------------------------------------------
    static final String VS = """
            #version 120
            varying vec3 vPos;
            void main() { vPos = gl_Vertex.xyz; gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }
            """;

    static final String FS = """
            #version 120
            uniform sampler2D uNoise, uHeight;
            uniform vec3 uCam, uSun, uSunCol, uAmb, uGround, uFog;
            uniform vec2 uWind;
            uniform float uCover, uStorm, uY0, uY1, uR, uTime;
            varying vec3 vPos;

            float hfrac(float y) { return clamp((y - uY0) / (uY1 - uY0), 0.0, 1.0); }

            float density(vec3 p, bool fine) {
                vec2 q = p.xz + uWind;
                vec4 w = texture2D(uNoise, q / 5200.0);
                vec4 m = texture2D(uNoise, q / 1700.0 + vec2(0.37, 0.11));
                float cov = clamp(uCover + (w.r - 0.5) * 0.5, 0.0, 1.0);
                float shape = m.g * 0.74 + m.r * 0.26;
                float base = smoothstep(1.0 - cov - 0.10, 1.0 - cov + 0.28, shape);
                float tall = texture2D(uHeight, q / 1700.0 + vec2(0.37, 0.11)).r;   /* v0.1.159 the height map: full, domed heaps */
                float h = hfrac(p.y);
                float sheet = cov * cov * cov * cov * 0.6 * (1.0 - smoothstep(0.0, 0.5, h));
                if (base <= 0.0 && sheet <= 0.01) return 0.0;
                float reach = mix(0.22 + 0.80 * tall * tall * (3.0 - 2.0 * tall), 1.0, uStorm * 0.6) * (0.4 + 0.6 * base);
                float d = base * 1.35 + sheet - pow(h / max(reach, 0.08), 2.2) * 1.1 - (1.0 - smoothstep(0.0, 0.06, h)) * 0.8;
                if (d <= 0.0) return 0.0;
                if (fine) {
                    vec2 e = q + uWind * 0.5;
                    vec4 a = texture2D(uNoise, e / 260.0 + vec2(p.y * 0.0047, -p.y * 0.0033));
                    vec4 b = texture2D(uNoise, e / 90.0 + vec2(0.5 - p.y * 0.009, 0.5 + p.y * 0.008));
                    float det = a.b * 0.55 + b.a * 0.45;
                    float er = 0.42 + 0.28 * h;
                    d = (d - det * er) / (1.0 - det * er);
                }
                return clamp(d, 0.0, 1.0);
            }

            float hg(float c, float g) { float g2 = g * g; return (1.0 - g2) / pow(1.0 + g2 - 2.0 * g * c, 1.5) * 0.0795775; }

            void main() {
                vec3 rd = normalize(vPos - uCam);
                if (abs(rd.y) < 0.0008) discard;
                float ta = (uY0 - uCam.y) / rd.y, tb = (uY1 - uCam.y) / rd.y;
                float t0 = max(min(ta, tb), 0.0), t1 = max(ta, tb);
                t1 = min(t1, t0 + 720.0);
                if (t1 <= t0) discard;
                vec3 entry = uCam + rd * t0;
                float r = length(entry.xz - uCam.xz);
                float edge = 1.0 - smoothstep(uR * 0.55, uR * 0.97, r);
                if (edge <= 0.0) discard;

                const int N = 44;
                float dt = (t1 - t0) / float(N);
                float jit = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
                vec3 p = uCam + rd * (t0 + dt * jit);
                float cosT = dot(rd, uSun);
                float phase = mix(hg(cosT, 0.62), hg(cosT, -0.18), 0.32) * 12.566;
                float kE = 0.16 + 0.10 * uStorm;
                float T = 1.0;
                vec3 col = vec3(0.0);
                for (int i = 0; i < N; i++) {
                    float d = density(p, true);
                    if (d > 0.004) {
                        float od = 0.0, ls = 4.0;
                        vec3 lp = p;
                        for (int j = 0; j < 5; j++) { lp += uSun * ls; od += density(lp, false) * ls; ls *= 1.45; }
                        od *= kE;
                        float beer = exp(-od), powder = 1.0 - exp(-od * 2.2 - d * 1.5);
                        float h = hfrac(p.y);
                        vec3 L = uSunCol * beer * mix(0.55, 1.0, powder) * phase
                               + uAmb * (0.55 + 0.45 * h) + uGround * (1.0 - h) * 0.35;
                        float s = exp(-d * kE * dt);
                        col += T * L * (1.0 - s);
                        T *= s;
                        if (T < 0.015) break;
                    }
                    p += rd * dt;
                }
                float a = 1.0 - T;
                if (a <= 0.002) discard;
                float haze = smoothstep(0.0, uR, r) * 0.62;
                col = mix(col, uFog * a, haze);
                gl_FragColor = vec4(col * edge, a * edge);
            }
            """;

    // ---- the noise sheet -----------------------------------------------------------------------------------------
    /** The tiling noise sheet, ARGB: R coverage (smooth), G puffy cells, B fine smooth noise, A fine cells. */
    public static int[] noiseTexels(int n, long seed) {
        float[] r = equalize(perlin(n, seed ^ 0x434F56L, 3, 6, 0.55f)), g = equalize(perlin(n, seed ^ 0x43454CL, 6, 6, 0.58f)), b = perlin(n, seed ^ 0x444554L, 16, 4, 0.55f), a = perlin(n, seed ^ 0x464E43L, 32, 3, 0.5f);
        int[] out = new int[n * n];
        for (int i = 0; i < n * n; i++) out[i] = (byte8(a[i]) << 24) | (byte8(r[i]) << 16) | (byte8(g[i]) << 8) | byte8(b[i]);
        return out;
    }

    /**
     * v0.1.157 tiling Perlin (gradient) noise in fractal layers: soft, billowing and frayed, like a cloud map painted in
     * an art program. The first layer has `cells` lattice cells across the sheet; each further layer doubles them.
     */
    static float[] perlin(int n, long seed, int cells, int octaves, float gain) {
        float[] out = new float[n * n];
        float amp = 1f;
        for (int o = 0; o < octaves; o++) {
            int c = cells << o;
            long s = seed + o * 0x632BE5ABL;
            float[] gx = new float[c * c], gy = new float[c * c];
            for (int j = 0; j < c; j++) for (int i = 0; i < c; i++) { double ang = hash01(s, i, j) * Math.PI * 2; gx[j * c + i] = (float) Math.cos(ang); gy[j * c + i] = (float) Math.sin(ang); }
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                float fx = x * c / (float) n, fy = y * c / (float) n;
                int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
                float tx = fx - x0, ty = fy - y0;
                float v00 = dot(gx, gy, c, x0, y0, tx, ty), v10 = dot(gx, gy, c, x0 + 1, y0, tx - 1, ty), v01 = dot(gx, gy, c, x0, y0 + 1, tx, ty - 1), v11 = dot(gx, gy, c, x0 + 1, y0 + 1, tx - 1, ty - 1);
                float ux = tx * tx * tx * (tx * (tx * 6 - 15) + 10), uy = ty * ty * ty * (ty * (ty * 6 - 15) + 10);
                float top = v00 + (v10 - v00) * ux, bot = v01 + (v11 - v01) * ux;
                out[y * n + x] += amp * (top + (bot - top) * uy);
            }
            amp *= gain;
        }
        stretch(out);
        return out;
    }
    /** Spreads values evenly over 0..1 by rank (keeps every shape; a coverage of 40% then really covers 40%). */
    static float[] equalize(float[] v) {
        Integer[] idx = new Integer[v.length];
        for (int i = 0; i < v.length; i++) idx[i] = i;
        java.util.Arrays.sort(idx, (p, q) -> Float.compare(v[p], v[q]));
        float[] out = new float[v.length];
        for (int k = 0; k < idx.length; k++) out[idx[k]] = k / (float) (idx.length - 1);
        return out;
    }
    private static float dot(float[] gx, float[] gy, int c, int ix, int iy, float dx, float dy) {
        int k = Math.floorMod(iy, c) * c + Math.floorMod(ix, c);
        return gx[k] * dx + gy[k] * dy;
    }

    private static int byte8(float v) { return Math.max(0, Math.min(255, Math.round(v * 255f))); }

    private static float hash01(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    /** Tiling value-noise fbm: the first octave has `cells` lattice cells across the sheet. */
    static float[] fbm(int n, long seed, int cells, int octaves) {
        float[] out = new float[n * n];
        float amp = 1f, total = 0f;
        for (int o = 0; o < octaves; o++) {
            int c = cells << o;
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                float fx = x * c / (float) n, fy = y * c / (float) n;
                int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
                float tx = fx - x0, ty = fy - y0;
                tx = tx * tx * (3 - 2 * tx); ty = ty * ty * (3 - 2 * ty);
                long s = seed + o * 0x632BE5ABL;
                float v00 = hash01(s, Math.floorMod(x0, c), Math.floorMod(y0, c)), v10 = hash01(s, Math.floorMod(x0 + 1, c), Math.floorMod(y0, c));
                float v01 = hash01(s, Math.floorMod(x0, c), Math.floorMod(y0 + 1, c)), v11 = hash01(s, Math.floorMod(x0 + 1, c), Math.floorMod(y0 + 1, c));
                out[y * n + x] += amp * (v00 + (v10 - v00) * tx + (v01 - v00 + (v11 - v10 - v01 + v00) * tx) * ty);
            }
            total += amp; amp *= 0.5f;
        }
        for (int i = 0; i < out.length; i++) out[i] /= total;
        stretch(out);
        return out;
    }

    /** Tiling cell (Worley) noise, inverted: 1 at each cell's heart, falling to 0 between them (round, puffy lumps). */
    static float[] cells(int n, long seed, int cells) {
        float[] px = new float[cells * cells], py = new float[cells * cells];
        for (int j = 0; j < cells; j++) for (int i = 0; i < cells; i++) { px[j * cells + i] = hash01(seed, i, j); py[j * cells + i] = hash01(seed ^ 0x59L, i, j); }
        float[] out = new float[n * n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            float fx = x * cells / (float) n, fy = y * cells / (float) n;
            int cx = (int) Math.floor(fx), cy = (int) Math.floor(fy);
            float best = 9f;
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                int ix = cx + dx, iy = cy + dy, k = Math.floorMod(iy, cells) * cells + Math.floorMod(ix, cells);
                float ddx = ix + px[k] - fx, ddy = iy + py[k] - fy, d = ddx * ddx + ddy * ddy;
                if (d < best) best = d;
            }
            out[y * n + x] = 1f - Math.min(1f, (float) Math.sqrt(best) * 1.15f);
        }
        stretch(out);
        return out;
    }

    /** Spreads values to fill 0..1. */
    private static void stretch(float[] v) {
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (float f : v) { lo = Math.min(lo, f); hi = Math.max(hi, f); }
        float k = hi > lo ? 1f / (hi - lo) : 1f;
        for (int i = 0; i < v.length; i++) v[i] = (v[i] - lo) * k;
    }

    // ---- a painted cloud map (v0.1.158) --------------------------------------------------------------------------
    /** A cloud map file to shape the clouds by (the showcase sets it); else textures/environment/cloud_map.png in a resource pack or the game. */
    public static volatile String cloudMapPath = null;

    /** The game folder (set at start-up), for its textures and resource packs. */
    public static volatile java.nio.file.Path gameRoot = null;
    /** v0.1.159 a height map file to shape the clouds' tops by (the showcase sets it); else textures/environment/cloud_height.png. */
    public static volatile String cloudHeightPath = null;

    static java.awt.image.BufferedImage cloudMap() { return environment(cloudMapPath, "cloud_map.png"); }
    static java.awt.image.BufferedImage cloudHeight() { return environment(cloudHeightPath, "cloud_height.png"); }

    /**
     * An environment picture: a file given directly, else the first resource pack folder or zip that has
     * textures/environment/&lt;name&gt;, else the game's own textures/environment/&lt;name&gt;, else the classpath.
     */
    static java.awt.image.BufferedImage environment(String direct, String name) {
        try {
            if (direct != null) { java.io.File f = new java.io.File(direct); if (f.isFile()) return javax.imageio.ImageIO.read(f); }
            java.nio.file.Path root = gameRoot;
            if (root != null) {
                java.nio.file.Path packs = root.resolve("resourcepacks");
                if (java.nio.file.Files.isDirectory(packs)) {
                    java.util.List<java.nio.file.Path> list;
                    try (var st = java.nio.file.Files.list(packs)) { list = st.sorted().toList(); }
                    for (java.nio.file.Path p : list) {
                        if (java.nio.file.Files.isDirectory(p)) {
                            java.nio.file.Path f = p.resolve("textures/environment/" + name);
                            if (java.nio.file.Files.isRegularFile(f)) return javax.imageio.ImageIO.read(f.toFile());
                        } else if (p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
                            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) {
                                java.util.zip.ZipEntry e = z.getEntry("textures/environment/" + name);
                                if (e != null) try (java.io.InputStream in = z.getInputStream(e)) { return javax.imageio.ImageIO.read(in); }
                            } catch (Exception ignored) { }
                        }
                    }
                }
                java.nio.file.Path own = root.resolve("textures/environment/" + name);
                if (java.nio.file.Files.isRegularFile(own)) return javax.imageio.ImageIO.read(own.toFile());
            }
            try (java.io.InputStream in = MarshintineVolumetricClouds.class.getResourceAsStream("/textures/environment/" + name)) { if (in != null) return javax.imageio.ImageIO.read(in); }
        } catch (Exception e) { System.err.println("[CLOUDS] " + name + ": " + e); }
        return null;
    }

    /** Area-averaged brightness of a picture at n x n (0..1). */
    static float[] luminance(java.awt.image.BufferedImage map, int n) {
        float[] lum = new float[n * n];
        int w = map.getWidth(), h = map.getHeight();
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int x0 = x * w / n, x1 = Math.max(x0 + 1, (x + 1) * w / n), y0 = y * h / n, y1 = Math.max(y0 + 1, (y + 1) * h / n);
            double sum = 0; int c = 0;
            for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) { int p = map.getRGB(xx, yy); sum += 0.299 * (p >> 16 & 255) + 0.587 * (p >> 8 & 255) + 0.114 * (p & 255); c++; }
            lum[y * n + x] = (float) (sum / c / 255.0);
        }
        return lum;
    }
    /** Three box-blur passes of radius r on a tiling n x n sheet. */
    static float[] blur(float[] src, int n, int r) {
        float[] b = src.clone();
        if (r <= 0) return b;
        for (int pass = 0; pass < 3; pass++) {
            float[] t = new float[n * n];
            for (int y = 0; y < n; y++) { float acc = 0; for (int k = -r; k <= r; k++) acc += b[y * n + Math.floorMod(k, n)]; for (int x = 0; x < n; x++) { t[y * n + x] = acc / (2 * r + 1); acc += b[y * n + Math.floorMod(x + r + 1, n)] - b[y * n + Math.floorMod(x - r, n)]; } }
            for (int x = 0; x < n; x++) { float acc = 0; for (int k = -r; k <= r; k++) acc += t[Math.floorMod(k, n) * n + x]; for (int y = 0; y < n; y++) { b[y * n + x] = acc / (2 * r + 1); acc += t[Math.floorMod(y + r + 1, n) * n + x] - t[Math.floorMod(y - r, n) * n + x]; } }
        }
        return b;
    }

    /**
     * v0.1.159 the clouds' height map: how tall the cloud stands at each place (0 = a low flat wisp, 1 = a towering
     * heap), so clouds are fuller in the middle and domed on top instead of slabs of one thickness. It comes from a
     * painted cloud_height.png if there is one; otherwise from the shape itself, blurred a little (the middle of a big
     * cloud is tallest, its edges low), with lumpy billows on top so the crowns look like cauliflower.
     */
    public static float[] heightSheet(float[] shape, java.awt.image.BufferedImage painted, int n, long seed) {
        float[] base = painted != null ? luminance(painted, n) : blur(shape, n, Math.max(1, n / 96));
        stretch(base);   /* spread to 0..1 keeping flat ground flat (ranking would scatter ties) */
        float[] lumps = perlin(n, seed ^ 0x4C554D50L, 12, 4, 0.55f);
        float[] out = new float[n * n];
        for (int i = 0; i < n * n; i++) out[i] = Math.max(0f, Math.min(1f, base[i] * 0.78f + lumps[i] * 0.22f));
        return out;
    }

    /**
     * Puts a painted cloud map (any size; light = cloud) into the sheet: its brightness becomes the clouds' shape and,
     * blurred, their broad coverage, both evened out by rank like the generated noise. The fine detail stays generated.
     */
    static int[] withMap(int[] gen, java.awt.image.BufferedImage map, int n) {
        float[] lum = luminance(map, n);
        float[] shape = equalize(lum), cover = equalize(blur(lum, n, n / 32));
        int[] out = new int[n * n];
        for (int i = 0; i < n * n; i++) out[i] = (gen[i] & 0xFF0000FF) | (byte8(cover[i]) << 16) | (byte8(shape[i]) << 8);
        return out;
    }

    // ---- light and weather (pure, so they can be tested) ---------------------------------------------------------
    /** The sun's direction for a sun phase (0 = noon overhead), as the sky draws it. */
    public static float[] sunDir(float worldTime) {
        double a = worldTime * Math.PI * 2.0;
        return new float[]{(float) -Math.sin(a), (float) Math.cos(a), 0f};
    }

    static float smooth(float e0, float e1, float x) { float t = Math.max(0f, Math.min(1f, (x - e0) / (e1 - e0))); return t * t * (3 - 2 * t); }

    /** The light that falls on the clouds: {dirX, dirY, dirZ, r, g, b} (the moon's at night). */
    public static float[] light(float worldTime, float storm) {
        float[] s = sunDir(worldTime);
        float len = (float) Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]);
        s[0] /= len; s[1] /= len; s[2] /= len;
        float elev = s[1];
        float dim = 1f - 0.82f * storm;
        if (elev > -0.06f) {
            float day = smooth(-0.06f, 0.10f, elev), noon = smooth(0.03f, 0.42f, elev);
            float r = 1.0f, g = 0.40f + (0.95f - 0.40f) * noon, b = 0.16f + (0.88f - 0.16f) * noon;
            float k = day * dim * 1.25f, ly = Math.max(elev, 0.03f), n = (float) Math.sqrt(s[0] * s[0] + ly * ly + s[2] * s[2]);
            return new float[]{s[0] / n, ly / n, s[2] / n, r * k, g * k, b * k};
        }
        float night = smooth(-0.06f, -0.25f, elev) * dim;
        return new float[]{-s[0], -elev, -s[2], 0.16f * night, 0.19f * night, 0.30f * night};
    }

    /** Ambient light from the sky round the clouds: {r, g, b}, warming at dawn and dusk. */
    public static float[] ambient(float worldTime, float storm) {
        float elev = sunDir(worldTime)[1];
        float day = smooth(-0.18f, 0.25f, elev), low = 1f - smooth(0.0f, 0.38f, Math.abs(elev));
        float r = 0.03f + day * (0.44f + 0.20f * low), g = 0.04f + day * (0.56f - 0.10f * low), b = 0.08f + day * (0.74f - 0.22f * low);
        float grey = (r + g + b) / 3f * 0.62f;
        return new float[]{r + (grey - r) * storm, g + (grey - g) * storm, b + (grey - b) * storm};
    }

    /**
     * The glow low in the sky on the sun's side at dawn and dusk: {r, g, b, strength 0..1, side (+1 east of the sky's
     * x axis, -1 west)}. Strength is 0 by day, by night and under rain.
     */
    public static float[] duskGlow(float worldTime, boolean overcast) {
        float[] s = sunDir(worldTime);
        float k = (1f - smooth(0.04f, 0.34f, Math.abs(s[1] + 0.03f))) * (overcast ? 0.25f : 1f);
        return new float[]{0.98f, 0.52f, 0.30f, 0.85f * k, s[0] >= 0 ? 1f : -1f};
    }

    /** How much of the sky the clouds aim to cover today in this weather (fair days vary by the day). */
    public static float coverTarget(long seed, double worldTicks, boolean raining, boolean storming) {
        if (storming) return STORM;
        if (raining) return RAIN;
        long dayIndex = (long) Math.floor(worldTicks / 24000.0);
        return FAIR + (hash01(seed ^ 0x46414952L, (int) dayIndex, 7) - 0.5f) * 0.16f;   /* v0.1.159 fuller fair days, still between a quarter and a half covered */
    }

    /** Which sheets the camera looks through: 1 the floor, 2 the roof, 3 both (inside the layer). */
    public static int sheets(double eyeY) { return eyeY < BASE ? 1 : eyeY > TOP ? 2 : 3; }

    /** Horizontal reach of the sheets for a far plane (they must stay inside it). */
    public static double reach(double farPlane, double eyeY) {
        double dy = Math.max(Math.abs(BASE - eyeY), Math.abs(TOP - eyeY));
        double far = farPlane * 0.97;
        return Math.max(64.0, Math.min(RADIUS, Math.sqrt(Math.max(0.0, far * far - dy * dy))));
    }

    // ---- drawing -------------------------------------------------------------------------------------------------
    private static int shader(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src); GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) { System.err.println("[CLOUDS] shader: " + GL20.glGetShaderInfoLog(s)); GL20.glDeleteShader(s); return 0; }
        return s;
    }

    private static void build(long seed) {
        built = true;
        try {
            int v = shader(GL20.GL_VERTEX_SHADER, VS), f = shader(GL20.GL_FRAGMENT_SHADER, FS);
            if (v == 0 || f == 0) { failed = true; return; }
            prog = GL20.glCreateProgram();
            GL20.glAttachShader(prog, v); GL20.glAttachShader(prog, f); GL20.glLinkProgram(prog);
            GL20.glDeleteShader(v); GL20.glDeleteShader(f);
            if (GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS) == 0) { System.err.println("[CLOUDS] link: " + GL20.glGetProgramInfoLog(prog)); failed = true; return; }
            int size = NOISE_SIZE;
            int[] px = null;
            java.awt.image.BufferedImage map = cloudMap();
            if (map != null) { size = 512; px = withMap(noiseTexels(size, 0x4D415253484C4EL), map, size); System.out.println("[CLOUDS] shaped by the cloud map " + map.getWidth() + "x" + map.getHeight()); }
            if (px == null) px = noiseTexels(size, 0x4D415253484C4EL);
            {   /* v0.1.159 the height map, from a painted cloud_height.png or from the shape */
                float[] shape = new float[size * size];
                for (int i = 0; i < shape.length; i++) shape[i] = (px[i] >> 8 & 255) / 255f;
                java.awt.image.BufferedImage hp = cloudHeight();
                float[] hs = heightSheet(shape, hp, size, 0x4D415253484C4EL);
                if (hp != null) System.out.println("[CLOUDS] heights from the cloud height map");
                ByteBuffer hb = org.lwjgl.system.MemoryUtil.memAlloc(hs.length * 4);
                for (float hv : hs) { byte b = (byte) byte8(hv); hb.put(b).put(b).put(b).put((byte) 255); }
                hb.flip();
                heightTex = glGenTextures();
                glBindTexture(GL_TEXTURE_2D, heightTex);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size, size, 0, GL_RGBA, GL_UNSIGNED_BYTE, hb);
                org.lwjgl.system.MemoryUtil.memFree(hb);
            }
            ByteBuffer buf = org.lwjgl.system.MemoryUtil.memAlloc(px.length * 4);
            for (int c : px) buf.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24));
            buf.flip();
            tex = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, tex);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, size, size, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            org.lwjgl.system.MemoryUtil.memFree(buf);
            System.out.println("[CLOUDS] volumetric clouds ready");
        } catch (Throwable t) { System.err.println("[CLOUDS] " + t); failed = true; }
    }

    /**
     * Draws the clouds (after the world and water, with the world modelview current). Returns false when it could not
     * (the caller then draws the classic clouds).
     */
    public static boolean render(double px, double eyeY, double pz, float time, float worldTime, double worldTicks, long seed,
                                 boolean raining, boolean storming, float fogR, float fogG, float fogB, double farPlane, float lightScale) {
        if (!built) build(seed);
        if (failed) return false;
        float dt = Float.isNaN(lastTime) ? 1f : Math.max(0f, Math.min(1f, time - lastTime));
        lastTime = time;
        boolean st = storming || forceStorm;
        float target = coverTarget(seed, worldTicks, raining || st, st);
        if (cover < 0f) cover = target; else cover += (target - cover) * Math.min(1f, dt * 0.05f);
        storm += ((st ? 1f : 0f) - storm) * Math.min(1f, dt * 0.05f);
        if (forceStorm) { cover = target; storm = 1f; }
        float[] li = light(worldTime, storm), am = ambient(worldTime, storm);
        double reach = reach(farPlane, eyeY);

        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_TEXTURE_BIT | GL_CURRENT_BIT);
        glDisable(GL_FOG); glDisable(GL_ALPHA_TEST); glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING);
        glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(false);
        glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE1);
        glBindTexture(GL_TEXTURE_2D, heightTex);
        org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, tex);
        GL20.glUseProgram(prog);
        GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uNoise"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uHeight"), 1);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uCam"), (float) px, (float) eyeY, (float) pz);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uSun"), li[0], li[1], li[2]);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uSunCol"), li[3] * lightScale, li[4] * lightScale, li[5] * lightScale);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uAmb"), am[0] * lightScale, am[1] * lightScale, am[2] * lightScale);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uGround"), am[0] * 0.55f * lightScale, am[1] * 0.50f * lightScale, am[2] * 0.42f * lightScale);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uFog"), fogR, fogG, fogB);
        GL20.glUniform2f(GL20.glGetUniformLocation(prog, "uWind"), (float) ((time * WIND_X) % 1000000.0), (float) ((time * WIND_Z) % 1000000.0));
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uCover"), cover);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uStorm"), storm);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uY0"), BASE);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uY1"), TOP);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uR"), (float) reach);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uTime"), time);
        int which = sheets(eyeY);
        float x0 = (float) (px - reach), x1 = (float) (px + reach), z0 = (float) (pz - reach), z1 = (float) (pz + reach);
        glBegin(GL_QUADS);
        if ((which & 1) != 0) { glVertex3f(x0, BASE, z0); glVertex3f(x1, BASE, z0); glVertex3f(x1, BASE, z1); glVertex3f(x0, BASE, z1); }
        if ((which & 2) != 0) { glVertex3f(x0, TOP, z0); glVertex3f(x0, TOP, z1); glVertex3f(x1, TOP, z1); glVertex3f(x1, TOP, z0); }
        glEnd();
        GL20.glUseProgram(0);
        org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, 0); org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);   /* v0.1.159 leave unit 1 as found */
        glPopAttrib();
        glDepthMask(true);
        return true;
    }
}
