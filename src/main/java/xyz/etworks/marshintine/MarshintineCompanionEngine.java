package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tamed companions: a Highland Wolfhound (tamed with Golden Highland Roast, id 47) and a Cairngorm
 * Golden Eagle (tamed with Loch Trout, id 46). Sneak + right-click tames or cycles FOLLOW / STAY / FETCH.
 */
public class MarshintineCompanionEngine {

    public enum CompanionKind {
        HIGHLAND_WOLFHOUND("Highland Wolfhound", false),
        GOLDEN_EAGLE("Cairngorm Golden Eagle", true);

        public final String title;
        public final boolean airborne;

        CompanionKind(String title, boolean airborne) {
            this.title = title;
            this.airborne = airborne;
        }
    }

    public enum Mode {
        FOLLOW,
        STAY,
        FETCH
    }

    public static class Companion {
        public final int id;
        public final String name;
        public final CompanionKind kind;
        public double x, y, z;
        public float yaw;
        public float animPhase;
        public Mode mode = Mode.FOLLOW;
        public int bondLevel = 1;
        public float actionCooldown = 4.0f;

        public Companion(int id, String name, CompanionKind kind, double x, double y, double z) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.x = x; this.y = y; this.z = z;
        }
    }

    public static final List<Companion> COMPANIONS = new CopyOnWriteArrayList<>();
    private static int nextId = 1;
    private static final String[] PET_NAMES = {"Bran", "Skye", "Tor", "Bramble", "Ailsa", "Rowan"};

    public static void reset() {
        COMPANIONS.clear();
        nextId = 1;
    }

    /** Sneak + right-click: cycle the mode of a companion within reach, or tame a new one with the held food. */
    public static String tryTameOrCommandCompanion(double px, double py, double pz, BetaMenuSystem menu, int selectedSlot) {
        if (menu == null) return null;

        // 1. Interacting with an existing tamed companion within 3.8 blocks cycles its mode
        for (Companion c : COMPANIONS) {
            double dx = c.x - px, dy = c.y - (py + 1.0), dz = c.z - pz;
            if (dx * dx + dy * dy + dz * dz <= 3.8 * 3.8) {
                Mode[] modes = Mode.values();
                c.mode = modes[(c.mode.ordinal() + 1) % modes.length];
                return "[COMPANION] " + c.name.toUpperCase() + " (" + c.kind.title.toUpperCase() + ") -> MODE: " + c.mode.name();
            }
        }

        // 2. Tame a new companion with Golden Highland Roast (47) or Loch Trout (46); one of each species
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if ((heldId == 47 || heldId == 46) && menu.invCounts[selectedSlot] > 0 && COMPANIONS.size() < 4) {
            CompanionKind kind = (heldId == 47) ? CompanionKind.HIGHLAND_WOLFHOUND : CompanionKind.GOLDEN_EAGLE;
            for (Companion existing : COMPANIONS) {
                if (existing.kind == kind) return null; // already bonded with this species
            }
            menu.invCounts[selectedSlot]--;
            if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }

            String petName = PET_NAMES[(nextId - 1) % PET_NAMES.length];
            Companion pet = new Companion(nextId++, petName, kind, px + 1.2, kind.airborne ? py + 2.5 : py, pz + 1.2);
            COMPANIONS.add(pet);
            RecipeUnlockJournal.unlock("Bonded: " + kind.title, "COMPANIONS");
            return "[COMPANION] TAMED " + petName.toUpperCase() + " THE " + kind.title.toUpperCase() + "!";
        }
        return null;
    }

    public static void tick(float dt, InfiniteChunkWorld world, double px, double py, double pz, BetaMenuSystem menu) {
        if (COMPANIONS.isEmpty()) return;

        for (Companion c : COMPANIONS) {
            c.animPhase += dt * (c.kind.airborne ? 14.0f : 8.5f);
            if (c.actionCooldown > 0f) c.actionCooldown = Math.max(0f, c.actionCooldown - dt);

            if (c.mode == Mode.STAY) {
                if (!c.kind.airborne) c.y += (groundY(world, c.x, c.y, c.z, c.y) - c.y) * Math.min(1.0, dt * 10.0);
                continue;
            }

            double targetX = px - 1.4;
            double targetZ = pz - 1.4;
            double targetY = c.kind.airborne ? (py + 2.8 + Math.sin(c.animPhase * 0.25) * 0.45) : groundY(world, c.x, py, c.z, py);

            if (c.kind.airborne) {
                double orbit = c.animPhase * 0.12;
                targetX = px + Math.cos(orbit) * 3.2;
                targetZ = pz + Math.sin(orbit) * 3.2;
            }

            double dx = targetX - c.x;
            double dz = targetZ - c.z;
            double dist = Math.hypot(dx, dz);

            if (dist > 28.0) {
                // Warp the companion back to the player if separated across cliffs
                c.x = targetX; c.y = targetY; c.z = targetZ;
            } else if (dist > 0.6) {
                c.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                double spd = c.kind.airborne ? 5.2 : 4.4;
                double step = Math.min(dist, spd * dt);
                c.x += (dx / dist) * step;
                c.z += (dz / dist) * step;
                c.y += (targetY - c.y) * Math.min(1.0, dt * 6.0);
            } else if (!c.kind.airborne) {
                c.y += (targetY - c.y) * Math.min(1.0, dt * 6.0);
            }

            // FETCH: the Wolfhound sniffs out roseberries (102), the Eagle spots Loch Trout (46)
            if (c.mode == Mode.FETCH && c.actionCooldown <= 0f && menu != null) {
                c.actionCooldown = 25.0f;
                c.bondLevel = Math.min(10, c.bondLevel + 1);
                byte gift = c.kind.airborne ? (byte) 46 : (byte) 102;
                menu.giveOrDrop(gift, 1);
            }
        }
    }

    /** Standing height at (x, z): top of the highest solid block within a few blocks of {@code nearY} (loaded chunks only). */
    private static double groundY(InfiniteChunkWorld world, double x, double nearY, double z, double fallback) {
        if (world == null) return fallback;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        for (int y = Math.min(InfiniteChunkWorld.MAX_Y - 2, (int) Math.floor(nearY) + 3); y >= Math.max(InfiniteChunkWorld.MIN_Y + 1, (int) Math.floor(nearY) - 8); y--) {
            byte b = world.getBlockIfLoaded(bx, y, bz);
            if (b == 6) return y + 0.55; // paddles at the loch surface
            if (b != 0 && b != 9 && b != 13 && b != 100 && b != 101 && b != 99 && b != 95) return y + 1.0;
        }
        return fallback;
    }
}
