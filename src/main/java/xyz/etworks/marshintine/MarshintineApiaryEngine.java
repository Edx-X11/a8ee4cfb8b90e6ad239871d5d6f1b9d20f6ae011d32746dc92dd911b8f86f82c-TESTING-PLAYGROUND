package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineApiaryEngine {

    public static class ApiaryHive {
        public final int x, y, z;
        public MarshintineBeeSpeciesRegistry.BeeGenome queenGenome;
        public MarshintineBeeSpeciesRegistry.BeeGenome mateGenome;
        public int frameIndex = 0;
        public float cycleProgress = 0f;
        public int storedHoneyDrops = 0;
        public int storedSpecialty = 0;
        public int storedDrones = 0;

        public ApiaryHive(int x, int y, int z, String speciesId) {
            this.x = x; this.y = y; this.z = z;
            this.queenGenome = MarshintineBeeSpeciesRegistry.BeeGenome.pure(speciesId);
            this.mateGenome = MarshintineBeeSpeciesRegistry.BeeGenome.pure(speciesId);
        }
    }

    public static class WorkerBee {
        public float x, y, z;
        public float yaw, phase;
        public final float r, g, b;

        public WorkerBee(float x, float y, float z, float r, float g, float b) {
            this.x = x; this.y = y; this.z = z;
            this.r = r; this.g = g; this.b = b;
            this.yaw = (float) (Math.random() * 360.0);
        }
    }

    public static final Map<String, ApiaryHive> APIARIES = new ConcurrentHashMap<>();
    public static final List<WorkerBee> BEES = new CopyOnWriteArrayList<>();

    public static void reset() {
        APIARIES.clear();
        BEES.clear();
        MarshintineLepidopterologyEngine.reset();
    }

    public static boolean isNearPollinatingApiary(int x, int y, int z) {
        for (ApiaryHive h : APIARIES.values()) {
            float terr = MarshintineBeeFramesAndAlveary.getFrame(h.frameIndex).territoryMult;
            int rad = Math.round(6 * terr);
            if (Math.abs(h.x - x) <= rad && Math.abs(h.z - z) <= rad && Math.abs(h.y - y) <= 3) return true;
        }
        return false;
    }
    public static String tryInteractApiary(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        String key = bx + "," + by + "," + bz;
        ApiaryHive existing = APIARIES.get(key);
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;

        if (existing != null) {
            if (heldId == 12 || heldId == 40 || heldId == 87 || heldId == 86) {
                consumeOne(menu, selectedSlot);
                existing.frameIndex = (heldId == 86) ? 5 : (heldId == 87 ? 3 : (heldId == 40 ? 2 : 1));
                MarshintineBeeFramesAndAlveary.FrameSpec fs = MarshintineBeeFramesAndAlveary.getFrame(existing.frameIndex);
                return "[APIARY] INSTALLED " + fs.name.toUpperCase() + " (" + fs.productionMult + "x PROD, " + fs.mutationMult + "x MUT)!";
            }

            if (heldId == 7 || heldId == 100) {
                consumeOne(menu, selectedSlot);
                String wildPartner = (heldId == 7) ? "ROCKY" : "FOREST";
                existing.mateGenome = MarshintineBeeSpeciesRegistry.BeeGenome.pure(wildPartner);
                byte blockBelow = world.getBlock(bx, by - 1, bz);
                float mutMult = MarshintineBeeFramesAndAlveary.getFrame(existing.frameIndex).mutationMult;
                existing.queenGenome = MarshintineBeeMutationEngine.breedOffspring(existing.queenGenome, existing.mateGenome, blockBelow, mutMult);
                MarshintineBeeSpeciesRegistry.BeeSpecies sp = MarshintineBeeSpeciesRegistry.get(existing.queenGenome.activeSpecies);
                RecipeUnlockJournal.unlock(sp.name + " Queen", "APICULTURE");
                return "[GENETICS] NEW QUEEN BRED: " + sp.name.toUpperCase() + " (DRONE ALLELE: " + existing.queenGenome.inactiveSpecies + ")!";
            }

            if (existing.storedHoneyDrops > 0 || existing.storedSpecialty > 0) {
                MarshintineBeeSpeciesRegistry.BeeSpecies sp = MarshintineBeeSpeciesRegistry.get(existing.queenGenome.activeSpecies);
                int honey = existing.storedHoneyDrops;
                int spec = existing.storedSpecialty;
                existing.storedHoneyDrops = 0;
                existing.storedSpecialty = 0;
                existing.storedDrones = 0;
                if (honey > 0) menu.addItem((byte) 102, honey);
                if (spec > 0) menu.addItem((byte) sp.specialtyItemId, spec);
                return "[APIARY] HARVESTED " + sp.name.toUpperCase() + " (HONEY x" + honey + ", SPECIALTY x" + spec + ")!";
            }

            MarshintineBeeSpeciesRegistry.BeeSpecies sp = MarshintineBeeSpeciesRegistry.get(existing.queenGenome.activeSpecies);
            float alv = MarshintineBeeFramesAndAlveary.computeAlvearyBonus(world, bx, by, bz);
            int pct = Math.min(99, (int) (existing.cycleProgress * 100f));
            return "[APIARY] " + sp.name.toUpperCase() + " (" + pct + "% | ALVEARY BONUS " + String.format("%.2fx", alv) + ")";
        }

        byte targetBlock = world.getBlock(bx, by, bz);
        if (heldId == 79 && (targetBlock == 97 || targetBlock == 100 || targetBlock == 101 || targetBlock == 3)) {
            String speciesId = (targetBlock == 97) ? "FOREST" : (targetBlock == 3 ? "ROCKY" : "MEADOWS");
            APIARIES.put(key, new ApiaryHive(bx, by, bz, speciesId));
            MarshintineBeeSpeciesRegistry.BeeSpecies sp = MarshintineBeeSpeciesRegistry.get(speciesId);
            for (int i = 0; i < 3; i++) {
                if (BEES.size() < 36) BEES.add(new WorkerBee(bx + 0.5f, by + 1.2f, bz + 0.5f, sp.r, sp.g, sp.b));
            }
            return "[SCOOP] CAPTURED WILD " + sp.name.toUpperCase() + " COLONY!";
        }
        return null;
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        if (menu.invCounts[slot] > 0) {
            menu.invCounts[slot]--;
            if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
        }
    }
    public static void tick(float dt, InfiniteChunkWorld world, double px, double py, double pz) {
        MarshintineLepidopterologyEngine.tick(dt, px, py, pz);

        for (ApiaryHive h : APIARIES.values()) {
            MarshintineBeeFramesAndAlveary.FrameSpec fs = MarshintineBeeFramesAndAlveary.getFrame(h.frameIndex);
            float alvearyMult = MarshintineBeeFramesAndAlveary.computeAlvearyBonus(world, h.x, h.y, h.z);

            h.cycleProgress += dt * 0.045f * h.queenGenome.speedGene * fs.productionMult * alvearyMult;
            if (h.cycleProgress >= 1.0f) {
                h.cycleProgress = 0f;
                h.storedHoneyDrops = Math.min(24, h.storedHoneyDrops + 2);
                h.storedSpecialty = Math.min(24, h.storedSpecialty + 1);
                h.storedDrones = Math.min(16, h.storedDrones + h.queenGenome.fertilityGene);
            }
        }

        for (WorkerBee b : BEES) {
            double dx = px - b.x, dz = pz - b.z;
            if (dx * dx + dz * dz > 48.0 * 48.0) { BEES.remove(b); continue; }
            b.phase += dt * 32.0f;
            if (Math.random() < 0.05) b.yaw += (float) ((Math.random() - 0.5) * 90.0);
            float rad = (float) Math.toRadians(b.yaw);
            b.x += (float) -Math.sin(rad) * 1.65f * dt;
            b.z += (float) Math.cos(rad) * 1.65f * dt;
            b.y += (float) Math.sin(b.phase * 0.35f) * 0.45f * dt;
        }
    }

    public static void renderBeesAndButterflies3D() {
        MarshintineLepidopterologyEngine.renderFlutterflies3D();
        if (BEES.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        for (WorkerBee b : BEES) {
            glPushMatrix();
            glTranslatef(b.x, b.y, b.z);
            glRotatef(b.yaw, 0f, 1f, 0f);
            float wingAngle = (float) Math.sin(b.phase) * 35f;

            drawBox(-0.05f, -0.05f, -0.08f, 0.05f, 0.05f, 0.08f, b.r, b.g, b.b);
            drawBox(-0.052f, -0.052f, -0.02f, 0.052f, 0.052f, 0.02f, 0.18f, 0.15f, 0.22f);
            glPushMatrix();
            glTranslatef(0f, 0.055f, 0f);
            glRotatef(wingAngle, 0f, 0f, 1f);
            drawBox(-0.11f, 0f, -0.04f, 0.11f, 0.01f, 0.04f, 0.94f, 0.96f, 1.0f);
            glPopMatrix();
            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static void drawBox(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
        glColor3f(r, g, b);
        glBegin(GL_QUADS);
        glVertex3f(x0, y1, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y1, z1); glVertex3f(x0, y1, z1);
        glVertex3f(x0, y0, z1); glVertex3f(x1, y0, z1); glVertex3f(x1, y0, z0); glVertex3f(x0, y0, z0);
        glVertex3f(x1, y1, z0); glVertex3f(x0, y1, z0); glVertex3f(x0, y0, z0); glVertex3f(x1, y0, z0);
        glVertex3f(x0, y1, z1); glVertex3f(x1, y1, z1); glVertex3f(x1, y0, z1); glVertex3f(x0, y0, z1);
        glVertex3f(x0, y1, z0); glVertex3f(x0, y1, z1); glVertex3f(x0, y0, z1); glVertex3f(x0, y0, z0);
        glVertex3f(x1, y1, z1); glVertex3f(x1, y1, z0); glVertex3f(x1, y0, z0); glVertex3f(x1, y0, z1);
        glEnd();
    }
}