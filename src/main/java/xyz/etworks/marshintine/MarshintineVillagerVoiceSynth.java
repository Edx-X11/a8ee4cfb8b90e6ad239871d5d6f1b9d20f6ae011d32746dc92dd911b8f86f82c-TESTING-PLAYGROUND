package xyz.etworks.marshintine;

public class MarshintineVillagerVoiceSynth {

    public static void playGreetingChime(MarshintineVillagerProfessions.Profession prof) {
        double base = 220.0 + (prof.ordinal() * 18.0);
        MarshintineAcousticsEngine.playSynthesizedTone(base, 0.14, false);
        MarshintineAcousticsEngine.playSynthesizedTone(base * 1.25, 0.18, false);
    }

    public static void playTradeCompleteChime() {
        MarshintineAcousticsEngine.playSynthesizedTone(392.00, 0.14, false);
        MarshintineAcousticsEngine.playSynthesizedTone(523.25, 0.24, true);
    }
}