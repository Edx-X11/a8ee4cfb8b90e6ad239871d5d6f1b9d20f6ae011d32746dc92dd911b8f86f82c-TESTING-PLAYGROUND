package xyz.etworks.marshintine;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL14.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL30.*;

/**
 * Post-processing of the 3D view (Alpha v0.1.12; depth of field and the colour grade since v0.1.188, Golden Hour): <b>bloom</b> (bright sun glints on water, lava, glow dust and
 * fireworks bleed a soft halo) and the <b>colour-vision filter</b> (daltonisation for deuteranopia, protanopia and
 * tritanopia: colours a player can't tell apart are shifted into ones they can).
 * <p>
 * The world is drawn into an off-screen framebuffer; the bright parts are extracted at a quarter of the size and
 * blurred both ways twice; the composite pass adds the glow back and applies the filter while copying to the screen.
 * The hand and the HUD are drawn afterwards, untouched. If the graphics card lacks framebuffer objects or a shader
 * fails to build, post-processing switches itself off for the session and the game renders exactly as before.
 */
public final class MarshintinePostFx {
    private int fbo, colorTex, depthRb, depthTex, w, h;
    private final int[] smallFbo = new int[2], smallTex = new int[2], blurFbo = new int[2], blurTex = new int[2];
    private int sw, sh;
    private int brightProg, blurProg, compProg, copyProg;
    private boolean active, failed, built;

    public static boolean wanted() { return GameOptions.bloom || GameOptions.colorblind != 0 || GameOptions.depthOfField > 0 || GameOptions.colourGrade > 0; }
    /** The near and far planes of the world's projection this frame (for depth of field), set where the frustum is made. */
    public static float near = 0.08f, far = 1400f;
    public static final String[] DOF_NAMES = {"OFF", "SOFT", "STRONG"}, GRADE_NAMES = {"OFF", "WARM", "FILM"};

    static final String VS = """
            #version 120
            void main() { gl_TexCoord[0] = gl_MultiTexCoord0; gl_Position = gl_Vertex; }
            """;
    static final String BRIGHT_FS = """
            #version 120
            uniform sampler2D uScene;
            uniform float uLo;
            void main() {
                vec3 c = texture2D(uScene, gl_TexCoord[0].st).rgb;
                float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
                gl_FragColor = vec4(c * smoothstep(uLo, 0.98, l), 1.0);
            }
            """;
    static final String BLUR_FS = """
            #version 120
            uniform sampler2D uSrc;
            uniform vec2 uStep;
            void main() {
                vec2 t = gl_TexCoord[0].st;
                vec3 s = texture2D(uSrc, t).rgb * 0.2270;
                s += (texture2D(uSrc, t + uStep * 1.3846).rgb + texture2D(uSrc, t - uStep * 1.3846).rgb) * 0.3162;
                s += (texture2D(uSrc, t + uStep * 3.2308).rgb + texture2D(uSrc, t - uStep * 3.2308).rgb) * 0.0703;
                gl_FragColor = vec4(s, 1.0);
            }
            """;
    /** v0.1.188: copies the scene down to a quarter size, for the depth of field's blur. */
    static final String COPY_FS = """
            #version 120
            uniform sampler2D uSrc;
            void main() { gl_FragColor = vec4(texture2D(uSrc, gl_TexCoord[0].st).rgb, 1.0); }
            """;
    static final String COMPOSITE_FS = """
            #version 120
            uniform sampler2D uScene;
            uniform sampler2D uBloom;
            uniform sampler2D uBlur;
            uniform sampler2D uDepth;
            uniform float uBloomAmt;
            uniform float uCvd;
            uniform float uDof, uGrade, uNear, uFar;
            vec3 daltonize(vec3 c, float m) {
                float L = 17.8824 * c.r + 43.5161 * c.g + 4.11935 * c.b;
                float M = 3.45565 * c.r + 27.1554 * c.g + 3.86714 * c.b;
                float S = 0.0299566 * c.r + 0.184309 * c.g + 1.46709 * c.b;
                if (m < 1.5) M = 0.494207 * L + 1.24827 * S;          // deuteranopia
                else if (m < 2.5) L = 2.02344 * M - 2.52581 * S;      // protanopia
                else S = -0.395913 * L + 0.801109 * M;                // tritanopia
                vec3 sim = vec3(0.0809444479 * L - 0.130504409 * M + 0.116721066 * S,
                               -0.0102485335 * L + 0.0540193266 * M - 0.113614708 * S,
                               -0.000365296938 * L - 0.00412161469 * M + 0.693511405 * S);
                vec3 e = c - sim;
                return clamp(c + vec3(0.0, 0.7 * e.r + e.g, 0.7 * e.r + e.b), 0.0, 1.0);
            }
            float lin(float d) { float z = d * 2.0 - 1.0; return 2.0 * uNear * uFar / (uFar + uNear - z * (uFar - uNear)); }
            void main() {
                vec2 t = gl_TexCoord[0].st;
                vec3 c = texture2D(uScene, t).rgb;
                if (uDof > 0.0) {   // depth of field: what the crosshair rests on stays sharp, nearer and farther soften
                    float f = min(min(lin(texture2D(uDepth, vec2(0.5, 0.5)).r), lin(texture2D(uDepth, vec2(0.49, 0.5)).r)), lin(texture2D(uDepth, vec2(0.51, 0.5)).r));
                    float d = lin(texture2D(uDepth, t).r);
                    float coc = clamp((abs(d - f) - 0.6 - f * 0.18) / (f * 0.9 + 10.0), 0.0, 1.0);
                    c = mix(c, texture2D(uBlur, t).rgb, coc * uDof);
                }
                c += texture2D(uBloom, t).rgb * uBloomAmt;
                if (uGrade > 0.0) {   // the colour grade: warm light, soft-shouldered highlights, a little more colour, lifted shadows
                    c *= vec3(1.07, 1.0, 0.88);
                    c = c * 1.12 / (c * 0.28 + 1.0);
                    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
                    c = mix(vec3(l), c, 1.14);
                    c = c + vec3(0.018, 0.012, 0.0) * (1.0 - l);
                    if (uGrade > 1.5) { c = mix(c, c * c * (3.0 - 2.0 * c), 0.35); c *= 1.0 - 0.38 * smoothstep(0.42, 0.95, length((t - 0.5) * vec2(1.25, 1.0))); }   // film: a touch more contrast and a vignette
                }
                if (uCvd > 0.5) c = daltonize(clamp(c, 0.0, 1.0), uCvd);
                gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
            }
            """;

    /** The same daltonisation as the shader (pure, for tests): returns the corrected colour. */
    public static float[] daltonize(float r, float g, float b, int mode) {
        if (mode == 0) return new float[]{r, g, b};
        double L = 17.8824 * r + 43.5161 * g + 4.11935 * b, M = 3.45565 * r + 27.1554 * g + 3.86714 * b, S = 0.0299566 * r + 0.184309 * g + 1.46709 * b;
        if (mode == 1) M = 0.494207 * L + 1.24827 * S;
        else if (mode == 2) L = 2.02344 * M - 2.52581 * S;
        else S = -0.395913 * L + 0.801109 * M;
        double sr = 0.0809444479 * L - 0.130504409 * M + 0.116721066 * S, sg = -0.0102485335 * L + 0.0540193266 * M - 0.113614708 * S, sb = -0.000365296938 * L - 0.00412161469 * M + 0.693511405 * S;
        double er = r - sr, eg = g - sg, eb = b - sb;
        return new float[]{clamp(r), clamp((float) (g + 0.7 * er + eg)), clamp((float) (b + 0.7 * er + eb))};
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    /** The depth of field's blur amount (pure, the same as the shader): 0 sharp .. 1 fully soft, for a point d away when focused at f. */
    public static float circleOfConfusion(float d, float f) { return clamp((Math.abs(d - f) - 0.6f - f * 0.18f) / (f * 0.9f + 10f)); }
    /** The colour grade (pure, the same as the shader, without the vignette): grade 1 warm, 2 film. */
    public static float[] grade(float r, float g, float b, int grade) {
        if (grade == 0) return new float[]{r, g, b};
        r *= 1.07f; b *= 0.88f;
        r = r * 1.12f / (r * 0.28f + 1f); g = g * 1.12f / (g * 0.28f + 1f); b = b * 1.12f / (b * 0.28f + 1f);
        float l = 0.2126f * r + 0.7152f * g + 0.0722f * b;
        r = l + (r - l) * 1.14f; g = l + (g - l) * 1.14f; b = l + (b - l) * 1.14f;
        r += 0.018f * (1 - l); g += 0.012f * (1 - l);
        if (grade > 1) { r = r + (r * r * (3 - 2 * r) - r) * 0.35f; g = g + (g * g * (3 - 2 * g) - g) * 0.35f; b = b + (b * b * (3 - 2 * b) - b) * 0.35f; }
        return new float[]{clamp(r), clamp(g), clamp(b)};
    }

    private static int shader(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src); GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) { System.err.println("[POSTFX] shader: " + GL20.glGetShaderInfoLog(s)); GL20.glDeleteShader(s); return 0; }
        return s;
    }

    private static int program(String fs) {
        int v = shader(GL20.GL_VERTEX_SHADER, VS), f = shader(GL20.GL_FRAGMENT_SHADER, fs);
        if (v == 0 || f == 0) return 0;
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, v); GL20.glAttachShader(p, f); GL20.glLinkProgram(p);
        GL20.glDeleteShader(v); GL20.glDeleteShader(f);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) { System.err.println("[POSTFX] link: " + GL20.glGetProgramInfoLog(p)); GL20.glDeleteProgram(p); return 0; }
        return p;
    }

    private static int texture(int tw, int th) {
        int t = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, t);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, tw, th, 0, GL_RGBA, GL_UNSIGNED_BYTE, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        return t;
    }

    private boolean build(int fw, int fh) {
        if (!built) {
            built = true;
            if (!GL.getCapabilities().OpenGL30 && !GL.getCapabilities().GL_ARB_framebuffer_object) { System.err.println("[POSTFX] no framebuffer objects: bloom and the colour filter are off"); return false; }
            brightProg = program(BRIGHT_FS); blurProg = program(BLUR_FS); compProg = program(COMPOSITE_FS); copyProg = program(COPY_FS);
            if (brightProg == 0 || blurProg == 0 || compProg == 0 || copyProg == 0) return false;
        }
        if (fw == w && fh == h && fbo != 0) return true;
        release();
        w = fw; h = fh; sw = Math.max(1, fw / 4); sh = Math.max(1, fh / 4);
        fbo = glGenFramebuffers(); colorTex = texture(w, h);
        depthTex = glGenTextures();   // v0.1.188: depth as a texture, so the depth of field can read it
        glBindTexture(GL_TEXTURE_2D, depthTex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, w, h, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL_NONE);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colorTex, 0);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depthTex, 0);
        boolean ok = glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE;
        for (int i = 0; i < 2; i++) {
            smallFbo[i] = glGenFramebuffers(); smallTex[i] = texture(sw, sh);
            glBindFramebuffer(GL_FRAMEBUFFER, smallFbo[i]);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, smallTex[i], 0);
            ok &= glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE;
            blurFbo[i] = glGenFramebuffers(); blurTex[i] = texture(sw, sh);   // v0.1.188 the softened scene
            glBindFramebuffer(GL_FRAMEBUFFER, blurFbo[i]);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, blurTex[i], 0);
            ok &= glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE;
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glBindTexture(GL_TEXTURE_2D, 0);
        if (!ok) System.err.println("[POSTFX] framebuffer incomplete: bloom and the colour filter are off");
        return ok;
    }

    private void release() {
        if (fbo != 0) { glDeleteFramebuffers(fbo); fbo = 0; }
        if (colorTex != 0) { glDeleteTextures(colorTex); colorTex = 0; }
        if (depthRb != 0) { glDeleteRenderbuffers(depthRb); depthRb = 0; }
        if (depthTex != 0) { glDeleteTextures(depthTex); depthTex = 0; }
        for (int i = 0; i < 2; i++) {
            if (blurFbo[i] != 0) { glDeleteFramebuffers(blurFbo[i]); blurFbo[i] = 0; }
            if (blurTex[i] != 0) { glDeleteTextures(blurTex[i]); blurTex[i] = 0; }
            if (smallFbo[i] != 0) { glDeleteFramebuffers(smallFbo[i]); smallFbo[i] = 0; }
            if (smallTex[i] != 0) { glDeleteTextures(smallTex[i]); smallTex[i] = 0; }
        }
    }

    /** Before the world is drawn: renders into the off-screen buffer when an effect is on. */
    public void begin(int fbWidth, int fbHeight) {
        active = false;
        if (failed || !wanted()) return;
        try {
            if (!build(fbWidth, fbHeight)) { failed = true; release(); return; }
        } catch (RuntimeException e) { failed = true; System.err.println("[POSTFX] " + e); return; }
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glViewport(0, 0, w, h);
        active = true;
    }

    private static void quad() {
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(-1, -1); glTexCoord2f(1, 0); glVertex2f(1, -1);
        glTexCoord2f(1, 1); glVertex2f(1, 1); glTexCoord2f(0, 1); glVertex2f(-1, 1);
        glEnd();
    }

    private void pass(int prog, int target, int vw, int vh, int srcTex) {
        glBindFramebuffer(GL_FRAMEBUFFER, target); glViewport(0, 0, vw, vh);
        GL20.glUseProgram(prog);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, srcTex);
        quad();
    }

    /** After the world (before the hand and HUD): bloom and colour filter onto the screen. */
    public void end() {
        if (!active) return;
        active = false;
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT);
        glDisable(GL_DEPTH_TEST); glDisable(GL_BLEND); glDisable(GL_ALPHA_TEST); glDisable(GL_FOG); glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING);
        glEnable(GL_TEXTURE_2D); glDepthMask(false); glColor4f(1f, 1f, 1f, 1f);
        glMatrixMode(GL_PROJECTION); glPushMatrix(); glLoadIdentity();
        glMatrixMode(GL_MODELVIEW); glPushMatrix(); glLoadIdentity();
        boolean bloom = GameOptions.bloom, dof = GameOptions.depthOfField > 0;
        if (bloom) {
            GL20.glUseProgram(brightProg);
            GL20.glUniform1i(GL20.glGetUniformLocation(brightProg, "uScene"), 0);
            GL20.glUniform1f(GL20.glGetUniformLocation(brightProg, "uLo"), GameOptions.colourGrade > 0 ? 0.62f : 0.72f);   // with the grade on, lamps and fires bloom a little wider
            pass(brightProg, smallFbo[0], sw, sh, colorTex);
            int stepLoc = GL20.glGetUniformLocation(blurProg, "uStep");
            for (int it = 0; it < 2; it++) {
                GL20.glUseProgram(blurProg); GL20.glUniform2f(stepLoc, 1f / sw, 0f); GL20.glUniform1i(GL20.glGetUniformLocation(blurProg, "uSrc"), 0);
                pass(blurProg, smallFbo[1], sw, sh, smallTex[0]);
                GL20.glUniform2f(stepLoc, 0f, 1f / sh);
                pass(blurProg, smallFbo[0], sw, sh, smallTex[1]);
            }
        }
        if (dof) {   // v0.1.188 the scene at a quarter size, blurred, for the depth of field
            GL20.glUseProgram(copyProg); GL20.glUniform1i(GL20.glGetUniformLocation(copyProg, "uSrc"), 0);
            pass(copyProg, blurFbo[0], sw, sh, colorTex);
            int stepLoc = GL20.glGetUniformLocation(blurProg, "uStep");
            for (int it = 0; it < 2; it++) {
                GL20.glUseProgram(blurProg); GL20.glUniform2f(stepLoc, 1.5f / sw, 0f); GL20.glUniform1i(GL20.glGetUniformLocation(blurProg, "uSrc"), 0);
                pass(blurProg, blurFbo[1], sw, sh, blurTex[0]);
                GL20.glUniform2f(stepLoc, 0f, 1.5f / sh);
                pass(blurProg, blurFbo[0], sw, sh, blurTex[1]);
            }
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, w, h);
        GL20.glUseProgram(compProg);
        GL20.glUniform1i(GL20.glGetUniformLocation(compProg, "uBlur"), 2);
        GL20.glUniform1i(GL20.glGetUniformLocation(compProg, "uDepth"), 3);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uDof"), GameOptions.depthOfField == 0 ? 0f : GameOptions.depthOfField == 1 ? 0.7f : 1f);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uGrade"), GameOptions.colourGrade);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uNear"), near);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uFar"), far);
        glActiveTexture(GL_TEXTURE2); glBindTexture(GL_TEXTURE_2D, blurTex[0]);
        glActiveTexture(GL_TEXTURE3); glBindTexture(GL_TEXTURE_2D, depthTex);
        GL20.glUniform1i(GL20.glGetUniformLocation(compProg, "uScene"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(compProg, "uBloom"), 1);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uBloomAmt"), bloom ? 0.55f : 0f);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uCvd"), GameOptions.colorblind);
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, smallTex[0]);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, colorTex);
        quad();
        GL20.glUseProgram(0);
        glActiveTexture(GL_TEXTURE3); glBindTexture(GL_TEXTURE_2D, 0); glActiveTexture(GL_TEXTURE2); glBindTexture(GL_TEXTURE_2D, 0);
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, 0); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, 0);
        glMatrixMode(GL_PROJECTION); glPopMatrix(); glMatrixMode(GL_MODELVIEW); glPopMatrix();
        glDepthMask(true);
        glPopAttrib();
    }

    public void cleanup() {
        release();
        for (int p : new int[]{brightProg, blurProg, compProg, copyProg}) if (p != 0) GL20.glDeleteProgram(p);
        brightProg = blurProg = compProg = copyProg = 0;
    }
}
