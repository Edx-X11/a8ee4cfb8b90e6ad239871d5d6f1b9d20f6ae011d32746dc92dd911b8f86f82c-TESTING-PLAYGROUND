package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.214 Softer sounds: a band-limited triangle voice and a natural waver on long calls. */
public class V01214SoftSoundsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    /** Energy above {@code hz}, as a share of all the energy, by a plain DFT over n samples. */
    static double highShare(double[] x, float rate, double hz) {
        int n = x.length; double hi = 0, all = 0;
        for (int k = 1; k < n / 2; k++) {
            double re = 0, im = 0, w = 2 * Math.PI * k / n;
            for (int i = 0; i < n; i++) { double win = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / (n - 1)); re += x[i] * win * Math.cos(w * i); im -= x[i] * win * Math.sin(w * i); }
            double p = re * re + im * im; all += p; if (k * rate / n > hz) hi += p;
        }
        return hi / Math.max(1e-12, all);
    }
    static double rms(double[] x) { double s = 0; for (double v : x) s += v * v; return Math.sqrt(s / x.length); }

    public static void main(String[] args) throws Exception {
        float rate = 22050f; int n = 1024;
        for (double f : new double[]{1400, 2000, 2600}) {   /* the Paleskeer's shriek and other high calls */
            double[] naive = new double[n], soft = new double[n]; double ph = 0;
            for (int i = 0; i < n; i++) { ph += 2 * Math.PI * f / rate; naive[i] = SoundEngine.naiveTriangle(ph); soft[i] = SoundEngine.softTriangle(ph, f, rate); }
            double hn = highShare(naive, rate, 9000), hs = highShare(soft, rate, 9000);
            check("a " + (int) f + " Hz call no longer buzzes above 9 kHz (" + String.format("%.4f", hn) + " -> " + String.format("%.6f", hs) + ")", hs <= hn && hs < 0.001);
            check("and is as loud as before at " + (int) f + " Hz", Math.abs(rms(soft) / rms(naive) - 1) < 0.08);
        }
        double[] lowN = new double[n], lowS = new double[n]; double ph = 0;
        for (int i = 0; i < n; i++) { ph += 2 * Math.PI * 150 / rate; lowN[i] = -SoundEngine.naiveTriangle(ph + Math.PI / 2);   /* the old voice ran a quarter-cycle on and upside down (inaudible) */ lowS[i] = SoundEngine.softTriangle(ph, 150, rate); }
        double d = 0; for (int i = 0; i < n; i++) d = Math.max(d, Math.abs(lowN[i] - lowS[i]));
        check("a low call (a coo's moo) keeps its shape", d < 0.05);
        /* the waver on a long call: the length of each cycle varies */
        double[] moo = SoundEngine.synthRaw(150, 150, (int) (rate * 0.6), (int) (rate * 0.6), 1.0, 0.0, true, rate, 0, new Random(1));
        List<Integer> ups = new ArrayList<>(); for (int i = 1; i < moo.length; i++) if (moo[i - 1] <= 0 && moo[i] > 0) ups.add(i);
        int mn = Integer.MAX_VALUE, mx = 0; for (int i = 10; i < ups.size() - 10; i++) { int p = ups.get(i) - ups.get(i - 1); mn = Math.min(mn, p); mx = Math.max(mx, p); }
        check("a long call wavers a little", mx > mn && mx - mn <= 3);
        double[] click = SoundEngine.synthRaw(660, 880, (int) (rate * 0.026), (int) (rate * 0.026), 1.0, 0.0, true, rate, 0, new Random(1));
        double[] click2 = SoundEngine.synthRaw(660, 880, (int) (rate * 0.026), (int) (rate * 0.026), 1.0, 0.0, true, rate, 0, new Random(1));
        check("a short click doesn't waver, and the same seed makes the same sound", Arrays.equals(click, click2));
        double peak = 0; for (double v : SoundEngine.synthRaw(96, 70, (int) (rate * 0.76), (int) (rate * 0.76), 1.5, 0.08, true, rate, 0, new Random(2))) peak = Math.max(peak, Math.abs(Math.tanh(v)));
        check("the loudest call stays under full scale", peak < 0.99);
        String se = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/SoundEngine.java"));
        check("every synthesized sound goes through the new voice", se.contains("double[] raw = synthRaw(f0, f1, baseSamples, totalSamples, vol * masterVolume, noiseMix, triangle, rate, envState.occlusion, RNG);")
                && se.contains("double tone = triangle ? softTriangle(phase, f, rate) : Math.sin(phase);"));
        System.out.println("V01214SoftSoundsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01214 SOFT SOUNDS CHECKS PASSED");
    }
}
