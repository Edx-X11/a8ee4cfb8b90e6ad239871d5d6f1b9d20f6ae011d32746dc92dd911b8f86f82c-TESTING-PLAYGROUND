package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineBeeMutationEngine {

    public static class MutationRule {
        public final String parentA;
        public final String parentB;
        public final String resultSpecies;
        public final float baseChance;      // 0.0 .. 1.0
        public final byte requiredBlockBelow; // 0 if none

        public MutationRule(String parentA, String parentB, String resultSpecies, float baseChance, byte requiredBlockBelow) {
            this.parentA = parentA;
            this.parentB = parentB;
            this.resultSpecies = resultSpecies;
            this.baseChance = baseChance;
            this.requiredBlockBelow = requiredBlockBelow;
        }
    }

    public static final List<MutationRule> RULES = new ArrayList<>();

    static {
        // Core progression tree (inspired by Forestry & Complicated Bees)
        add("MEADOWS",     "FOREST",      "COMMON",      0.45f, (byte) 0);
        add("COMMON",      "MEADOWS",     "CULTIVATED",  0.38f, (byte) 0);
        add("COMMON",      "FOREST",      "CULTIVATED",  0.38f, (byte) 0);
        add("CULTIVATED",  "COMMON",      "NOBLE",       0.30f, (byte) 0);
        add("NOBLE",       "CULTIVATED",  "MAJESTIC",    0.26f, (byte) 0);
        add("MAJESTIC",    "NOBLE",       "IMPERIAL",    0.22f, (byte) 7);  // Requires Rose Crystal below

        add("CULTIVATED",  "ROCKY",       "DILIGENT",    0.32f, (byte) 0);
        add("DILIGENT",    "CULTIVATED",  "UNWEARY",     0.28f, (byte) 0);
        add("UNWEARY",     "DILIGENT",    "INDUSTRIOUS", 0.24f, (byte) 66); // Requires Slate Wall below

        add("ROCKY",       "MEADOWS",     "RESILIENT",   0.30f, (byte) 3);
        add("RESILIENT",   "DILIGENT",    "CUPROUS",     0.28f, (byte) 0);
        add("RESILIENT",   "UNWEARY",     "FERROUS",     0.28f, (byte) 83); // Requires Deep Cobalt Ore below
        add("RESILIENT",   "IMPERIAL",    "AMETHYST",    0.24f, (byte) 84); // Requires Deep Amethyst Ore below

        add("MEADOWS",     "ROCKY",       "GLACIAL",     0.35f, (byte) 45); // Requires Ice below
        add("GLACIAL",     "FOREST",      "BOREAL",      0.30f, (byte) 0);
        add("FOREST",      "MEADOWS",     "PEAT_BOG",    0.35f, (byte) 94); // Requires Lush Moss below
        add("FOREST",      "CULTIVATED",  "SYLVAN",      0.30f, (byte) 97); // Requires Cherry Leaves below

        add("ROCKY",       "CULTIVATED",  "INFERNAL",    0.26f, (byte) 96); // Requires Sulfur Stone below
        add("INFERNAL",    "NOBLE",       "SPECTRAL",    0.24f, (byte) 95); // Requires Glowing Lichen below
        add("IMPERIAL",    "AMETHYST",    "ROYAL_ROSE",  0.22f, (byte) 7);  // Requires Rose Crystal below
        add("ROYAL_ROSE",  "INDUSTRIOUS", "EDX_PRIME",   0.18f, (byte) 49); // Requires Crystal Lamp below
    }

    private static void add(String a, String b, String res, float chance, byte reqBlock) {
        RULES.add(new MutationRule(a, b, res, chance, reqBlock));
    }

    // Performs Mendelian allele crossover between Queen & Drone genomes + mutation roll
    public static MarshintineBeeSpeciesRegistry.BeeGenome breedOffspring(
            MarshintineBeeSpeciesRegistry.BeeGenome queen,
            MarshintineBeeSpeciesRegistry.BeeGenome drone,
            byte blockBelow,
            float mutationMultiplier) {

        String qAllele = Math.random() < 0.5 ? queen.activeSpecies : queen.inactiveSpecies;
        String dAllele = Math.random() < 0.5 ? drone.activeSpecies : drone.inactiveSpecies;

        for (MutationRule r : RULES) {
            boolean pairMatch = (r.parentA.equals(qAllele) && r.parentB.equals(dAllele))
                             || (r.parentB.equals(qAllele) && r.parentA.equals(dAllele));
            if (!pairMatch) continue;
            if (r.requiredBlockBelow != 0 && r.requiredBlockBelow != blockBelow) continue;

            if (Math.random() < r.baseChance * mutationMultiplier) {
                MarshintineBeeSpeciesRegistry.BeeSpecies mut = MarshintineBeeSpeciesRegistry.get(r.resultSpecies);
                return new MarshintineBeeSpeciesRegistry.BeeGenome(
                    mut.id, qAllele,
                    Math.max(queen.speedGene, mut.baseSpeed),
                    Math.max(queen.fertilityGene, mut.fertility),
                    queen.nocturnalGene || mut.nocturnal
                );
            }
        }

        // Standard Mendelian inheritance without mutation
        String active = Math.random() < 0.5 ? qAllele : dAllele;
        String inactive = active.equals(qAllele) ? dAllele : qAllele;
        float spd = (queen.speedGene + drone.speedGene) * 0.5f;
        int fert = Math.random() < 0.5 ? queen.fertilityGene : drone.fertilityGene;
        boolean noct = queen.nocturnalGene && drone.nocturnalGene;
        return new MarshintineBeeSpeciesRegistry.BeeGenome(active, inactive, spd, fert, noct);
    }
}