package xyz.etworks.marshintine;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL20;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL14.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL30.*;

/**
 * Post-processing of the 3D view (Alpha v0.1.12): <b>bloom</b> (bright sun glints on water, lava, glow dust and
 * fireworks bleed a soft halo) and the <b>colour-vision filter</b> (daltonisation for deuteranopia, protanopia and
 * tritanopia: colours a player can't tell apart are shifted into ones they can).
 * <p>
 * The world is drawn into an off-screen framebuffer; the bright parts are extracted at a quarter of the size and
 * blurred both ways twice; the composite pass adds the glow back and applies the filter while copying to the screen.
 * The hand and the HUD are drawn afterwards, untouched. If the graphics card lacks framebuffer objects or a shader
 * fails to build, post-processing switches itself off for the session and the game renders exactly as before.
 */
public final class MarshintinePostFx {
    private int fbo, colorTex, depthRb, w, h;
    private final int[] smallFbo = new int[2], smallTex = new int[2];
    private int sw, sh;
    private int brightProg, blurProg, compProg;
    private boolean active, failed, built;

    public static boolean wanted() { return GameOptions.bloom || GameOptions.colorblind != 0; }

    static final String VS = """
            #version 120
            void main() { gl_TexCoord[0] = gl_MultiTexCoord0; gl_Position = gl_Vertex; }
            """;
    static final String BRIGHT_FS = """
            #version 120
            uniform sampler2D uScene;
            void main() {
                vec3 c = texture2D(uScene, gl_TexCoord[0].st).rgb;
                float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
                gl_FragColor = vec4(c * smoothstep(0.72, 0.98, l), 1.0);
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
    static final String COMPOSITE_FS = """
            #version 120
            uniform sampler2D uScene;
            uniform sampler2D uBloom;
            uniform float uBloomAmt;
            uniform float uCvd;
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
            void main() {
                vec3 c = texture2D(uScene, gl_TexCoord[0].st).rgb + texture2D(uBloom, gl_TexCoord[0].st).rgb * uBloomAmt;
                if (uCvd > 0.5) c = daltonize(clamp(c, 0.0, 1.0), uCvd);
                gl_FragColor = vec4(c, 1.0);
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
            brightProg = program(BRIGHT_FS); blurProg = program(BLUR_FS); compProg = program(COMPOSITE_FS);
            if (brightProg == 0 || blurProg == 0 || compProg == 0) return false;
        }
        if (fw == w && fh == h && fbo != 0) return true;
        release();
        w = fw; h = fh; sw = Math.max(1, fw / 4); sh = Math.max(1, fh / 4);
        fbo = glGenFramebuffers(); colorTex = texture(w, h); depthRb = glGenRenderbuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, depthRb); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h);
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colorTex, 0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, depthRb);
        boolean ok = glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE;
        for (int i = 0; i < 2; i++) {
            smallFbo[i] = glGenFramebuffers(); smallTex[i] = texture(sw, sh);
            glBindFramebuffer(GL_FRAMEBUFFER, smallFbo[i]);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, smallTex[i], 0);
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
        for (int i = 0; i < 2; i++) {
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
        boolean bloom = GameOptions.bloom;
        if (bloom) {
            pass(brightProg, smallFbo[0], sw, sh, colorTex);
            GL20.glUniform1i(GL20.glGetUniformLocation(brightProg, "uScene"), 0);
            int stepLoc = GL20.glGetUniformLocation(blurProg, "uStep");
            for (int it = 0; it < 2; it++) {
                GL20.glUseProgram(blurProg); GL20.glUniform2f(stepLoc, 1f / sw, 0f); GL20.glUniform1i(GL20.glGetUniformLocation(blurProg, "uSrc"), 0);
                pass(blurProg, smallFbo[1], sw, sh, smallTex[0]);
                GL20.glUniform2f(stepLoc, 0f, 1f / sh);
                pass(blurProg, smallFbo[0], sw, sh, smallTex[1]);
            }
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0); glViewport(0, 0, w, h);
        GL20.glUseProgram(compProg);
        GL20.glUniform1i(GL20.glGetUniformLocation(compProg, "uScene"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(compProg, "uBloom"), 1);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uBloomAmt"), bloom ? 0.55f : 0f);
        GL20.glUniform1f(GL20.glGetUniformLocation(compProg, "uCvd"), GameOptions.colorblind);
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, smallTex[0]);
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, colorTex);
        quad();
        GL20.glUseProgram(0);
        glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, 0); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, 0);
        glMatrixMode(GL_PROJECTION); glPopMatrix(); glMatrixMode(GL_MODELVIEW); glPopMatrix();
        glDepthMask(true);
        glPopAttrib();
    }

    public void cleanup() {
        release();
        for (int p : new int[]{brightProg, blurProg, compProg}) if (p != 0) GL20.glDeleteProgram(p);
        brightProg = blurProg = compProg = 0;
    }
}
