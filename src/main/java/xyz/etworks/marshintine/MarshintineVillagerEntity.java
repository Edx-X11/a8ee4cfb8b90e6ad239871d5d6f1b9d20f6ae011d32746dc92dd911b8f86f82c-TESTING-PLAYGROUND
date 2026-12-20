package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MarshintineVillagerEntity {

    public static class Villager {
        public final int id;
        public final String name;
        public final MarshintineVillagerProfessions.Profession profession;
        public double x, y, z;
        public final double homeX, homeZ;
        public float yaw;
        public float walkPhase;
        public int tradeOfferCycle = 0;
        public boolean isWanderingMerchant = false;

        public Villager(int id, String name, MarshintineVillagerProfessions.Profession prof, double x, double y, double z) {
            this.id = id;
            this.name = name;
            this.profession = prof;
            this.x = x; this.y = y; this.z = z;
            this.homeX = x; this.homeZ = z;
            this.yaw = (float) (Math.random() * 360.0);
        }
    }

    public static final String[] SCOTTISH_NAMES = {
        "Hamish", "Fiona", "Callum", "Isla", "Duncan", "Morag", "Alistair", "Eilidh", "Rory", "Kirsty"
    };

    public static final List<Villager> VILLAGERS = new CopyOnWriteArrayList<>();
    private static int nextId = 1;

    public static void reset() {
        VILLAGERS.clear();
        nextId = 1;
    }

    /**
     * Villagers are not part of the game yet (v0.1.15: the villages are abandoned). Their AI, trades and saves are kept
     * here for later, but nothing spawns while this is false; it is not read from any options or save.
     */
    public static final boolean SPAWNING_ENABLED = false;

    /** A new villager, or null while {@link #SPAWNING_ENABLED} is false. */
    public static Villager spawnVillager(MarshintineVillagerProfessions.Profession prof, double x, double y, double z) {
        if (!SPAWNING_ENABLED) return null;
        String name = SCOTTISH_NAMES[(nextId - 1) % SCOTTISH_NAMES.length];
        Villager v = new Villager(nextId++, name, prof, x, y, z);
        VILLAGERS.add(v);
        return v;
    }
}