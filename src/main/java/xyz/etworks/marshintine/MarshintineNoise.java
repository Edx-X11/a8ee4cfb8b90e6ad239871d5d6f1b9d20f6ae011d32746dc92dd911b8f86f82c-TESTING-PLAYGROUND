package xyz.etworks.marshintine;

/** Seeded, allocation-free gradient noise used by world generation (2D and 3D, plus fractal sums). */
public final class MarshintineNoise {
    private MarshintineNoise() {}

    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static long hash(long seed, int x, int z) {
        return mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL));
    }

    public static long hash(long seed, int x, int y, int z) {
        return mix(seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xD6E8FEB86659FD93L) ^ (z * 0xC2B2AE3D27D4EB4FL));
    }

    /** Uniform [0, 1) from a hash. */
    public static double unit(long h) { return (h >>> 11) * 0x1.0p-53; }

    private static double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }

    private static double grad2(long seed, int x, int z, double dx, double dz) {
        int h = (int) (hash(seed, x, z) >>> 58) & 7;
        switch (h) {
            case 0: return dx + dz;      case 1: return dx - dz;
            case 2: return -dx + dz;     case 3: return -dx - dz;
            case 4: return dx * 1.41421; case 5: return -dx * 1.41421;
            case 6: return dz * 1.41421; default: return -dz * 1.41421;
        }
    }

    /** 2D gradient noise, roughly in [-1, 1]. */
    public static double noise2(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        double u = fade(fx), v = fade(fz);
        double a = grad2(seed, x0, z0, fx, fz), b = grad2(seed, x0 + 1, z0, fx - 1, fz);
        double c = grad2(seed, x0, z0 + 1, fx, fz - 1), d = grad2(seed, x0 + 1, z0 + 1, fx - 1, fz - 1);
        double ab = a + u * (b - a), cd = c + u * (d - c);
        return (ab + v * (cd - ab)) * 0.92;
    }

    private static double grad3(long seed, int x, int y, int z, double dx, double dy, double dz) {
        int h = (int) (hash(seed, x, y, z) >>> 60) & 15;
        switch (h) {
            case 0: return dx + dy;   case 1: return -dx + dy;  case 2: return dx - dy;   case 3: return -dx - dy;
            case 4: return dx + dz;   case 5: return -dx + dz;  case 6: return dx - dz;   case 7: return -dx - dz;
            case 8: return dy + dz;   case 9: return -dy + dz;  case 10: return dy - dz;  case 11: return -dy - dz;
            case 12: return dx + dy;  case 13: return -dy + dz; case 14: return -dx + dy; default: return -dy - dz;
        }
    }

    /** 3D gradient noise, roughly in [-1, 1]. */
    public static double noise3(long seed, double x, double y, double z) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double fx = x - x0, fy = y - y0, fz = z - z0;
        double u = fade(fx), v = fade(fy), w = fade(fz);
        double n000 = grad3(seed, x0, y0, z0, fx, fy, fz), n100 = grad3(seed, x0 + 1, y0, z0, fx - 1, fy, fz);
        double n010 = grad3(seed, x0, y0 + 1, z0, fx, fy - 1, fz), n110 = grad3(seed, x0 + 1, y0 + 1, z0, fx - 1, fy - 1, fz);
        double n001 = grad3(seed, x0, y0, z0 + 1, fx, fy, fz - 1), n101 = grad3(seed, x0 + 1, y0, z0 + 1, fx - 1, fy, fz - 1);
        double n011 = grad3(seed, x0, y0 + 1, z0 + 1, fx, fy - 1, fz - 1), n111 = grad3(seed, x0 + 1, y0 + 1, z0 + 1, fx - 1, fy - 1, fz - 1);
        double x00 = n000 + u * (n100 - n000), x10 = n010 + u * (n110 - n010);
        double x01 = n001 + u * (n101 - n001), x11 = n011 + u * (n111 - n011);
        double y0v = x00 + v * (x10 - x00), y1v = x01 + v * (x11 - x01);
        return (y0v + w * (y1v - y0v)) * 0.75;
    }

    /** Fractal sum of 2D noise, normalised to roughly [-1, 1]. Coordinates are divided by {@code scale}. */
    public static double fbm2(long seed, double x, double z, double scale, int octaves) {
        double sum = 0, amp = 1, norm = 0, f = 1.0 / scale;
        for (int o = 0; o < octaves; o++) {
            sum += noise2(seed + o * 1013L, x * f, z * f) * amp;
            norm += amp; amp *= 0.5; f *= 2.0;
        }
        return sum / norm;
    }

    public static double fbm3(long seed, double x, double y, double z, double scale, double yScale, int octaves) {
        double sum = 0, amp = 1, norm = 0, f = 1.0 / scale, fy = 1.0 / yScale;
        for (int o = 0; o < octaves; o++) {
            sum += noise3(seed + o * 7919L, x * f, y * fy, z * f) * amp;
            norm += amp; amp *= 0.5; f *= 2.0; fy *= 2.0;
        }
        return sum / norm;
    }

    /** Ridged fractal noise in [0, 1]: 1 along sharp ridge lines, used for mountain chains. */
    public static double ridged2(long seed, double x, double z, double scale, int octaves) {
        double sum = 0, amp = 1, norm = 0, f = 1.0 / scale, weight = 1;
        for (int o = 0; o < octaves; o++) {
            double n = 1.0 - Math.abs(noise2(seed + o * 3571L, x * f, z * f));
            n *= n;
            n *= weight;
            weight = Math.max(0, Math.min(1, n * 1.6));
            sum += n * amp; norm += amp; amp *= 0.5; f *= 2.0;
        }
        return sum / norm;
    }

    public static double smoothstep(double e0, double e1, double x) {
        double t = (x - e0) / (e1 - e0);
        t = t < 0 ? 0 : (t > 1 ? 1 : t);
        return t * t * (3 - 2 * t);
    }

    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
