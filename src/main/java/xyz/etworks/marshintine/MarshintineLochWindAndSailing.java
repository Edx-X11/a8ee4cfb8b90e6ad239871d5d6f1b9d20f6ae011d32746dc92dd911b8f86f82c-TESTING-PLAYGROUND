package xyz.etworks.marshintine;

public class MarshintineLochWindAndSailing {

    // Computes wind-sail thrust multiplier (0.6x into headwind, up to 1.65x with tailwind from HighlandWeatherEngine)
    public static float computeSailEfficiency(float boatYawDeg) {
        double rad = Math.toRadians(boatYawDeg);
        double dirX = -Math.sin(rad);
        double dirZ = Math.cos(rad);
        double wLen = Math.hypot(HighlandWeatherEngine.windX, HighlandWeatherEngine.windZ);
        if (wLen < 0.01) return 1.0f;

        double dot = (dirX * HighlandWeatherEngine.windX + dirZ * HighlandWeatherEngine.windZ) / wLen;
        return (float) (1.0 + dot * 0.55);
    }
}