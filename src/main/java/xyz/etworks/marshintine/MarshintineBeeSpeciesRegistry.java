package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineBeeSpeciesRegistry {

    public static class BeeSpecies {
        public final String id;
        public final String name;
        public final String branch;
        public final float r, g, b;
        public final int primaryCombItemId;
        public final int specialtyItemId;
        public final float baseSpeed;
        public final int fertility; // Drones produced per queen cycle (1..4)
        public final boolean nocturnal;

        public BeeSpecies(String id, String name, String branch, float r, float g, float b,
                          int primaryCombItemId, int specialtyItemId, float baseSpeed, int fertility, boolean nocturnal) {
            this.id = id;
            this.name = name;
            this.branch = branch;
            this.r = r; this.g = g; this.b = b;
            this.primaryCombItemId = primaryCombItemId;
            this.specialtyItemId = specialtyItemId;
            this.baseSpeed = baseSpeed;
            this.fertility = fertility;
            this.nocturnal = nocturnal;
        }
    }

    public static class BeeGenome {
        public String activeSpecies;
        public String inactiveSpecies;
        public float speedGene;
        public int fertilityGene;
        public boolean nocturnalGene;

        public BeeGenome(String active, String inactive, float speed, int fertility, boolean nocturnal) {
            this.activeSpecies = active;
            this.inactiveSpecies = inactive;
            this.speedGene = speed;
            this.fertilityGene = fertility;
            this.nocturnalGene = nocturnal;
        }

        public static BeeGenome pure(String speciesId) {
            BeeSpecies sp = get(speciesId);
            return new BeeGenome(sp.id, sp.id, sp.baseSpeed, sp.fertility, sp.nocturnal);
        }
    }

    public static final Map<String, BeeSpecies> SPECIES = new LinkedHashMap<>();

    static {
        // Mundane & Highland Wild Branches
        reg("MEADOWS",     "Highland Meadows",    "APIS",       0.98f, 0.82f, 0.24f, 102, 100, 1.0f, 2, false);
        reg("FOREST",      "Heather Forest",      "APIS",       0.38f, 0.78f, 0.40f, 100, 102, 1.0f, 2, false);
        reg("COMMON",      "Loch Common",         "APIS",       0.84f, 0.76f, 0.56f, 47,  102, 1.15f,2, false);
        reg("CULTIVATED",  "Cultivated Glen",     "APIS",       0.36f, 0.64f, 0.94f, 40,  47,  1.3f, 3, false);

        // Noble & Royal Line
        reg("NOBLE",       "Noble Cairn",         "NOBLE",      0.96f, 0.72f, 0.28f, 87,  102, 1.35f,2, false);
        reg("MAJESTIC",    "Majestic Highland",   "NOBLE",      0.98f, 0.56f, 0.36f, 87,  82,  1.5f, 3, false);
        reg("IMPERIAL",    "Imperial Crown",      "NOBLE",      0.96f, 0.45f, 0.71f, 93,  87,  1.65f,3, false);

        // Industrious & Masonry Line
        reg("DILIGENT",    "Diligent Crofter",    "INDUSTRIOUS",0.76f, 0.62f, 0.44f, 10,  12,  1.3f, 2, false);
        reg("UNWEARY",     "Unweary Mason",       "INDUSTRIOUS",0.68f, 0.72f, 0.78f, 66,  98,  1.45f,2, false);
        reg("INDUSTRIOUS", "Industrious Slate",   "INDUSTRIOUS",0.58f, 0.78f, 0.92f, 85,  66,  1.6f, 3, false);

        // Rocky, Metallic & Geode Line
        reg("ROCKY",       "Cairngorm Rocky",     "MINERAL",    0.55f, 0.56f, 0.62f, 3,   98,  1.0f, 2, true);
        reg("RESILIENT",   "Resilient Granite",   "MINERAL",    0.46f, 0.50f, 0.58f, 66,  85,  1.2f, 2, true);
        reg("CUPROUS",     "Cuprous Glen",        "METALLIC",   0.86f, 0.52f, 0.32f, 85,  87,  1.3f, 2, false);
        reg("FERROUS",     "Ferrous Loch",        "METALLIC",   0.74f, 0.74f, 0.78f, 85,  49,  1.35f,2, false);
        reg("AMETHYST",    "Geode Amethyst",      "MINERAL",    0.78f, 0.44f, 0.96f, 86,  7,   1.5f, 3, true);

        // Climate & Terraforming Line
        reg("GLACIAL",     "Cairngorm Glacial",   "FROST",      0.66f, 0.88f, 0.98f, 45,  32,  1.2f, 2, false);
        reg("BOREAL",      "Boreal Pine",         "FROST",      0.44f, 0.74f, 0.84f, 4,   45,  1.35f,2, false);
        reg("PEAT_BOG",    "Peat Moss Bog",       "PALUDAL",    0.42f, 0.62f, 0.36f, 94,  99,  1.25f,3, false);
        reg("SYLVAN",      "Emerald Sylvan",      "SYLVAN",     0.32f, 0.84f, 0.48f, 97,  24,  1.4f, 3, false);
        reg("TROPICAL",    "Aetheric Tropical",   "TROPIC",     0.94f, 0.78f, 0.28f, 24,  102, 1.35f,3, false);

        // Nocturnal, Spectral & E_DX Prime Line
        reg("INFERNAL",    "Sulfur Infernal",     "INFERNAL",   0.92f, 0.36f, 0.24f, 96,  42,  1.45f,2, true);
        reg("SPECTRAL",    "Cairn Wraith Spectral","SPECTRAL",  0.64f, 0.92f, 0.88f, 95,  92,  1.55f,2, true);
        reg("ROYAL_ROSE",  "E_DX Royal Rose",     "PRIME",      0.96f, 0.45f, 0.71f, 7,   93,  1.85f,4, true);
        reg("EDX_PRIME",   "E_DX Sovereign Prime","PRIME",      1.00f, 0.64f, 0.86f, 93,  92,  2.10f,4, true);
    }

    private static void reg(String id, String name, String branch, float r, float g, float b,
                            int combId, int specId, float speed, int fert, boolean noct) {
        SPECIES.put(id, new BeeSpecies(id, name, branch, r, g, b, combId, specId, speed, fert, noct));
    }

    public static BeeSpecies get(String id) {
        return SPECIES.getOrDefault(id, SPECIES.get("MEADOWS"));
    }
}