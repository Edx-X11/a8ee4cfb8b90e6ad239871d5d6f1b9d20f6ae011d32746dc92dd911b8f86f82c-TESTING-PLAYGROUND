package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.*;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineAcousticsEngine {

    public static class NoteParticle {
        public float x, y, z, life;
        public final float r, g, b;

        public NoteParticle(float x, float y, float z, float r, float g, float b) {
            this.x = x; this.y = y; this.z = z;
            this.life = 1.4f;
            this.r = r; this.g = g; this.b = b;
        }
    }

    // Scottish Highlands Major & Minor Pentatonic frequencies (Hz)
    private static final double[] CELTIC_NOTES = {
        261.63, 293.66, 329.63, 392.00, 440.00,
        523.25, 587.33, 659.25, 783.99, 880.00, 1046.50
    };
    private static final String[] NOTE_NAMES = {
        "C4", "D4", "E4", "G4", "A4", "C5", "D5", "E5", "G5", "A5", "C6"
    };

    public static final Map<String, Integer> TUNED_BLOCKS = new ConcurrentHashMap<>();
    public static final List<NoteParticle> NOTE_PARTICLES = new CopyOnWriteArrayList<>();
    private static float ambientCooldown = 4.0f;

    public static void reset() {
        TUNED_BLOCKS.clear();
        NOTE_PARTICLES.clear();
        ambientCooldown = 4.0f;
    }

    // Right-clicking Crystal Lamp (49) or Heather Wool (30) while holding Sticks (12) tunes & plucks a Celtic Harp note!
    public static String tryTuneAndStrumBlock(InfiniteChunkWorld world, int bx, int by, int bz, int heldId, double py) {
        if (world == null || heldId != 12) return null;
        byte b = world.getBlock(bx, by, bz);
        if (b != 49 && b != 30) return null;

        String k = bx + "," + by + "," + bz;
        int idx = (TUNED_BLOCKS.getOrDefault(k, -1) + 1) % CELTIC_NOTES.length;
        TUNED_BLOCKS.put(k, idx);

        boolean caveEcho = (py < 48.0);
        playSynthesizedTone(CELTIC_NOTES[idx], b == 49 ? 0.42 : 0.28, caveEcho);

        NOTE_PARTICLES.add(new NoteParticle(bx + 0.5f, by + 1.15f, bz + 0.5f,
            b == 49 ? 0.96f : 0.52f, b == 49 ? 0.45f : 0.84f, b == 49 ? 0.71f : 0.98f));

        return "[ACOUSTICS] CELTIC HARP NOTE: " + NOTE_NAMES[idx] + (caveEcho ? " (CAVERN ECHO)" : "");
    }

    public static void tick(float dt, double px, double py, double pz) {
        for (NoteParticle p : NOTE_PARTICLES) {
            p.life -= dt;
            p.y += dt * 0.85f;
            if (p.life <= 0f) NOTE_PARTICLES.remove(p);
        }

        ambientCooldown -= dt;
        if (ambientCooldown <= 0f) {
            ambientCooldown = 8.0f + (float) (Math.random() * 10.0);
            if (py < 46.0) {
                // Subterranean crystal cavern water-drip chime
                playSynthesizedTone(880.0 + Math.random() * 260.0, 0.14, true);
            } else if (py > 84.0) {
                // High Cairngorm ridge pentatonic wind harmonic
                double freq = CELTIC_NOTES[(int) (Math.random() * 5)];
                playSynthesizedTone(freq, 0.35, false);
            }
        }
    }

    public static void playSynthesizedTone(double freqHz, double durationSec, boolean withEcho) {
        Thread t = new Thread(() -> {
            try {
                float sampleRate = 22050f;
                int totalSamples = (int) (sampleRate * (withEcho ? durationSec + 0.28 : durationSec));
                byte[] pcm = new byte[totalSamples];
                int echoDelaySamples = (int) (sampleRate * 0.16);

                for (int i = 0; i < totalSamples; i++) {
                    double time = i / sampleRate;
                    double env = Math.exp(-time * 6.5) * Math.min(1.0, time * 80.0);
                    double wave = Math.sin(2.0 * Math.PI * freqHz * time) * 0.65
                                + Math.sin(2.0 * Math.PI * (freqHz * 2.0) * time) * 0.25;
                    double sample = wave * env;

                    if (withEcho && i >= echoDelaySamples) {
                        double eTime = (i - echoDelaySamples) / sampleRate;
                        double eEnv = Math.exp(-eTime * 6.5) * 0.38;
                        sample += Math.sin(2.0 * Math.PI * freqHz * eTime) * eEnv;
                    }
                    int val = (int) Math.max(-127, Math.min(127, sample * 42.0 * SoundEngine.masterVolume * GameOptions.blockVolume));
                    pcm[i] = (byte) val;
                }

                AudioFormat fmt = new AudioFormat(sampleRate, 8, 1, true, false);
                try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
                    line.open(fmt);
                    line.start();
                    line.write(pcm, 0, pcm.length);
                    line.drain();
                }
            } catch (Exception ignored) {}
        }, "Marshintine-Synth");
        t.setDaemon(true);
        t.start();
    }

    public static void renderNoteParticles3D() {
        if (NOTE_PARTICLES.isEmpty()) return;
        glDisable(GL_TEXTURE_2D);
        for (NoteParticle p : NOTE_PARTICLES) {
            float s = 0.08f * Math.min(1.0f, p.life);
            glColor3f(p.r, p.g, p.b);
            glBegin(GL_QUADS);
            glVertex3f(p.x - s, p.y + s, p.z); glVertex3f(p.x + s, p.y + s, p.z);
            glVertex3f(p.x + s, p.y - s, p.z); glVertex3f(p.x - s, p.y - s, p.z);
            glVertex3f(p.x, p.y + s, p.z - s); glVertex3f(p.x, p.y + s, p.z + s);
            glVertex3f(p.x, p.y - s, p.z + s); glVertex3f(p.x, p.y - s, p.z - s);
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }
}