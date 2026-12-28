package xyz.etworks.marshintine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * v0.1.137 "The Nexus III: The City Wakes". An Undercity Station can be woken.
 *
 * <ul>
 *   <li><b>The security hall</b>: a line of glass across the platform hall with twelve ticket gates. A gate opens for anyone
 *       holding a Nexus Portal Key (the key is the ticket; it is not used up).</li>
 *   <li><b>The breakers</b>: three brass cabinets due east of the false sun, on levels 3, 8 and 12. They must be thrown in
 *       the order the morning trains ran: market, hotel, offices. Throw one out of turn and it sparks and trips, and every
 *       breaker in the station falls open again.</li>
 *   <li><b>The Starcradle</b>: with all three breakers closed, a Void Star set in the cradle at the heart of the gardens
 *       wakes the city. The cradle blazes violet, the twelve portal arches on the platforms hum into light, and the
 *       billboards round the vault flicker back to life, red and violet, broken and stuttering as old signs do.</li>
 * </ul>
 * Each station's state is kept in the realm's folder ({@code undercity.txt}: one line per station, "x z breakers powered").
 * Blocks follow the state: whenever the player is in a station, the breakers, the cradle, the portals and the billboards
 * there are brought into line with it, so chunks that were not loaded when the city woke catch up when they are.
 * Realms made before v0.1.137 have no breakers; there the Starcradle takes the star at once. Written from scratch.
 */
public final class MarshintineUndercityPower {
    private MarshintineUndercityPower() {}

    static final int HOST = MarshintineUndercity.HOST, AIR = 0;
    static final int RED = MarshintineHollowCathedral.S_RED, VIOLET = MarshintineHollowCathedral.S_VIOLET;

    /** Per station: {breakers closed in order (0..3), powered (0/1)}. */
    static final Map<Long, int[]> STATE = new HashMap<>();
    static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xFFFFFFFFL); }
    static int[] state(MarshintineUndercity.Station st) { return STATE.computeIfAbsent(key(st.x(), st.z()), k -> new int[2]); }
    public static int breakers(MarshintineUndercity.Station st) { return st == null ? 0 : state(st)[0]; }
    public static boolean powered(MarshintineUndercity.Station st) { return st != null && state(st)[1] != 0; }

    // ---- saving ----
    public static Path file(Path realmFolder) { return MarshintineRealmLayout.dataDir(realmFolder).resolve("undercity.txt"); }   /* v0.1.174 data/ */
    public static void load(Path f) {
        STATE.clear(); FLICKER.clear();
        if (f == null || !Files.isRegularFile(f)) return;
        try {
            for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = line.trim().split("\\s+");
                if (p.length < 4 || p[0].startsWith("#")) continue;
                try {
                    int x = Integer.parseInt(p[0]), z = Integer.parseInt(p[1]);
                    int b = Math.max(0, Math.min(3, Integer.parseInt(p[2]))), pw = Integer.parseInt(p[3]) != 0 ? 1 : 0;
                    STATE.put(key(x, z), new int[]{b, pw});
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException e) { System.out.println("[UNDERCITY] load failed: " + e); }
    }
    public static void save(Path f) throws IOException {
        List<String> lines = new ArrayList<>(); lines.add("# Undercity Stations: x z breakers powered (v0.1.137)");
        for (Map.Entry<Long, int[]> e : STATE.entrySet()) {
            int[] v = e.getValue();
            if (v[0] == 0 && v[1] == 0) continue;
            int x = (int) (e.getKey() >> 32), z = e.getKey().intValue();
            lines.add(x + " " + z + " " + v[0] + " " + v[1]);
        }
        MarshintineRegionStorage.writeAtomic(f, lines);   /* maintenance 2026-12-26: atomic: a crash mid-save no longer empties every woken station */
    }

    // ---- the rules, apart from the world (tested on their own) ----
    public enum Throw { CLOSED, ALL_CLOSED, TRIPPED, ALREADY, POWERED }
    /** Throws breaker i (0 market, 1 hotel, 2 offices) of a station. */
    public static Throw throwBreaker(MarshintineUndercity.Station st, int i) {
        int[] s = state(st);
        if (s[1] != 0) return Throw.POWERED;
        if (i < s[0]) return Throw.ALREADY;
        if (i == s[0]) { s[0]++; return s[0] == 3 ? Throw.ALL_CLOSED : Throw.CLOSED; }
        s[0] = 0;
        return Throw.TRIPPED;
    }
    public enum Star { WOKE, COLD, ALREADY }
    /** Sets a Void Star in the station's cradle: it wakes the city only with all three breakers closed (or in realms without breakers). */
    public static Star setStar(MarshintineUndercity.Station st, boolean hasBreakers) {
        int[] s = state(st);
        if (s[1] != 0) return Star.ALREADY;
        if (hasBreakers && s[0] < 3) return Star.COLD;
        s[1] = 1; s[0] = 3;
        return Star.WOKE;
    }
    static boolean hasBreakers() { MarshintineWorldgenSettings s = MarshintineTerrainGen.active; return s != null && s.genVersion >= MarshintineUndercity.WAKE_VERSION; }

    // ---- right-click ----
    /** Breakers, the Starcradle and the ticket gates. Returns true when the click was used. */
    public static boolean rightClick(MarshintineGameApp app) {
        if (app.targetBlock == null || app.veil == null) return false;
        int bx = app.targetBlock[0], by = app.targetBlock[1], bz = app.targetBlock[2];
        int meta = app.chunkWorld.getMeta(bx, by, bz);
        if (meta == MarshintineUndercity.S_LIVE_PORTAL || meta == MarshintineUndercity.S_DEAD_PORTAL) {   /* v0.1.138 the crossing */
            if ((app.chunkWorld.getBlock(bx, by, bz) & 0xFF) != HOST) return false;
            return portal(app, meta == MarshintineUndercity.S_LIVE_PORTAL, bx, bz);
        }
        if (app.veil.dimension != MarshintineMistyVeil.OVERWORLD) return false;
        if (meta < MarshintineUndercity.S_CRADLE || meta > MarshintineUndercity.S_GATE || meta == MarshintineUndercity.S_DEAD_PORTAL || meta == MarshintineUndercity.S_DEAD_SIGN || meta == MarshintineUndercity.S_LIVE_PORTAL) return false;
        if ((app.chunkWorld.getBlock(bx, by, bz) & 0xFF) != HOST) return false;
        MarshintineUndercity.Station st = MarshintineUndercity.at(app.activeRealmSeed, bx, bz);
        if (st == null || !MarshintineUndercity.on(MarshintineTerrainGen.active)) return false;
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        switch (meta) {
            case MarshintineUndercity.S_BREAKER_OFF, MarshintineUndercity.S_BREAKER_ON -> {
                int i = MarshintineUndercity.breakerIndex(Math.floorDiv(by - MarshintineUndercity.Y0, MarshintineUndercity.LH));
                if (i < 0) return false;
                Throw t = throwBreaker(st, i);
                String name = MarshintineUndercity.BREAKER_NAMES[i];
                switch (t) {
                    case CLOSED -> { SoundEngine.playBreaker(true); app.chat.addMessage("The " + name + " breaker closes with a heavy clunk. Somewhere in the walls a relay ticks."); }
                    case ALL_CLOSED -> { SoundEngine.playBreaker(true); app.chat.addMessage("The offices breaker closes. Three green lamps: the station's circuits are live, and the Starcradle waits for a star."); MarshintineScripting.fire("undercity_breakers", new java.util.LinkedHashMap<>()); }
                    case TRIPPED -> { SoundEngine.playBreaker(false); app.chat.addMessage("The " + name + " breaker sparks and trips. Every breaker in the station falls open again. (The morning trains ran market, hotel, offices.)"); }
                    case ALREADY -> app.chat.addMessage("The " + name + " breaker is already closed.");
                    case POWERED -> app.chat.addMessage("The city has its power. The breaker hums under your hand.");
                }
                sync(app, st, true);
                return true;
            }
            case MarshintineUndercity.S_CRADLE, MarshintineUndercity.S_CRADLE_LIT -> {
                if (held != MarshintineUndercity.VOID_STAR) {
                    app.chat.addMessage(powered(st) ? "The Void Star burns in its cradle, and the city lives on its light." : "An empty Starcradle: a star-shaped hollow in brass. A Void Star belongs here.");
                    return true;
                }
                Star r = setStar(st, hasBreakers());
                if (r == Star.COLD) { SoundEngine.playMachine("click_fail", 0); app.chat.addMessage("The star sits in the cradle, dark. There is no current: the breakers are open (" + breakers(st) + " of 3 closed)."); return true; }
                if (r == Star.ALREADY) { app.chat.addMessage("A star already burns here."); return true; }
                if (app.gameMode() != MarshintineSpectator.CREATIVE) { app.menu.invCounts[app.selectedSlot]--; if (app.menu.invCounts[app.selectedSlot] <= 0) { app.menu.invCounts[app.selectedSlot] = 0; app.menu.invIds[app.selectedSlot] = 0; } }
                SoundEngine.playCityWakes();
                app.chat.addMessage("The Void Star drops into the cradle and blazes. Light runs out along the floor, up the walls, into the false sky.");
                app.chat.addMessage("Far below, twelve portal arches hum awake. THE CITY WAKES.");
                MarshintineSubtitles.add("The city wakes", 0);
                MarshintineScripting.fire("city_wakes", new java.util.LinkedHashMap<>());
                sync(app, st, true);
                return true;
            }
            case MarshintineUndercity.S_GATE -> {
                if (held != MarshintineNexus.KEY) {
                    SoundEngine.playMachine("click_fail", 0);
                    app.chat.addMessage("The scanner's lamp blinks red. A worn brass voice: \"Tickets, please.\" (A Nexus Portal Key is your ticket.)");
                    return true;
                }
                int ly = Math.floorMod(by - MarshintineUndercity.Y0, MarshintineUndercity.LH);
                int base = by - ly;
                for (int y = base + 1; y <= base + 2; y++)
                    if (app.chunkWorld.getMeta(bx, y, bz) == MarshintineUndercity.S_GATE) { app.chunkWorld.setBlock(bx, y, bz, (byte) AIR); app.net.sendBlock(bx, y, bz, AIR); }
                SoundEngine.playGate();
                app.chat.addMessage("The scanner reads your key with a soft chime, and the gate folds back. \"Have a pleasant crossing.\"");
                MarshintineScripting.fire("undercity_gate", new java.util.LinkedHashMap<>());
                return true;
            }
            default -> { return false; }
        }
    }

    /** Maintenance 2026-12-26: hosting or joined to a co-op game (co-op runs only in the Highlands). */
    static boolean inCoop(MarshintineGameApp app) {
        return app.social != null && app.social.coop != null && (app.social.coop.hosting() || app.social.coop.connected());
    }

    /** v0.1.138: a portal arch. Live, with the key, it crosses to the Nexus (or, on the Nexus, back down the line). */
    static boolean portal(MarshintineGameApp app, boolean live, int bx, int bz) {
        if (app.veil.travelCooldown > 0f) return true;
        int held = app.menu.invIds[app.selectedSlot] & 0xFFFF;
        if (app.veil.dimension == MarshintineNexusHub.NEXUS) {
            if (!live) { app.chat.addMessage(MarshintineNexusHub.gateMessage(bx, bz)); return true; }   /* v0.1.140 */
            MarshintineNexusHub.goHome(app, false);
            return true;
        }
        if (app.veil.dimension != MarshintineMistyVeil.OVERWORLD || MarshintineUndercity.at(app.activeRealmSeed, bx, bz) == null) return false;
        if (!live) { app.chat.addMessage("The arch is dead glass. The station has no power to open it."); return true; }
        if (inCoop(app)) { app.chat.addMessage("THE NEXUS WON'T TAKE YOU WHILE YOU ARE IN CO-OP (LEAVE OR STOP HOSTING FIRST)"); app.veil.travelCooldown = 4f; return true; }   /* maintenance 2026-12-26: like every other gate; co-op runs only in the Highlands */
        if (held != MarshintineNexus.KEY) { SoundEngine.playMachine("click_fail", 0); app.chat.addMessage("The portal hums but will not open. It wants a Nexus Portal Key: hold one up to it."); return true; }
        MarshintineNexusHub.cross(app);
        return true;
    }

    // ---- keeping the blocks in line with the state ----
    static float syncTimer = 0f, slowTimer = 0f, humTimer = 3f, flickTimer = 0f;
    static final Random RNG = new Random();
    /** Billboard panes blinked dark for a moment: {x, y, z, lit meta}, with the time each comes back. */
    static final List<int[]> FLICKER = new ArrayList<>();
    static final List<Float> FLICKER_T = new ArrayList<>();
    static MarshintineUndercity.Station last = null;

    public static void tick(MarshintineGameApp app, float dt) {
        MarshintineUndercity.Station st = app.veil != null && app.veil.dimension == MarshintineMistyVeil.OVERWORLD && app.chunkWorld != null
                ? MarshintineUndercity.inside(app.activeRealmSeed, app.px, app.py, app.pz) : null;
        if (st != last) { restoreFlicker(app); last = st; syncTimer = 0f; slowTimer = 0f; }
        if (st == null) return;
        if (MarshintineShowcase.UC_POWER) { state(st)[0] = 3; state(st)[1] = 1; }
        syncTimer -= dt; slowTimer -= dt;
        if (syncTimer <= 0f) { syncTimer = 1f; boolean slow = slowTimer <= 0f; if (slow) slowTimer = 5f; sync(app, st, slow); }
        if (!powered(st)) return;
        tickFlicker(app, st, dt);
        humTimer -= dt;
        int dz = (int) Math.floor(app.pz) - st.z();
        if (humTimer <= 0f) {
            humTimer = 7f + RNG.nextFloat() * 5f;
            if (app.py < MarshintineUndercity.Y0 + MarshintineUndercity.LH && dz < MarshintineUndercity.SECURITY_Z + 8) SoundEngine.playPortalHum();
        }
    }

    /** Brings the station's machinery into line with its state (all: the arches and the billboards too). */
    static void sync(MarshintineGameApp app, MarshintineUndercity.Station st, boolean all) {
        InfiniteChunkWorld w = app.chunkWorld;
        int[] s = state(st);
        boolean pw = s[1] != 0;
        for (int i = 0; i < 3; i++) {
            int[] p = MarshintineUndercity.breakerPos(st, i);
            int m = w.getMeta(p[0], p[1], p[2]);
            if (m != MarshintineUndercity.S_BREAKER_OFF && m != MarshintineUndercity.S_BREAKER_ON) continue;
            int want = pw || i < s[0] ? MarshintineUndercity.S_BREAKER_ON : MarshintineUndercity.S_BREAKER_OFF;
            if (m != want) w.setMeta(p[0], p[1], p[2], want);
        }
        int cy = MarshintineUndercity.Y0 + 3, cm = w.getMeta(st.x(), cy, st.z());
        if (cm == MarshintineUndercity.S_CRADLE || cm == MarshintineUndercity.S_CRADLE_LIT) {
            int want = pw ? MarshintineUndercity.S_CRADLE_LIT : MarshintineUndercity.S_CRADLE;
            if (cm != want) w.setMeta(st.x(), cy, st.z(), want);
        }
        if (!pw || !all) return;
        int az = st.z() + MarshintineUndercity.ARCH_Z;
        for (int dx = -MarshintineUndercity.F + 1; dx < MarshintineUndercity.F; dx++)
            for (int y = MarshintineUndercity.Y0 + 1; y <= MarshintineUndercity.Y0 + 6; y++)
                if (w.getMeta(st.x() + dx, y, az) == MarshintineUndercity.S_DEAD_PORTAL) w.setMeta(st.x() + dx, y, az, MarshintineUndercity.S_LIVE_PORTAL);
        long seed = app.activeRealmSeed;
        int r0 = MarshintineUndercity.RA + 4, r1 = MarshintineUndercity.RA + 5;
        for (int dx = -r1; dx <= r1; dx++) for (int dz = -r1; dz <= r1; dz++) {
            double r = Math.hypot(dx + 0.5, dz + 0.5);
            if (r < r0 || r >= r1) continue;
            for (int k = 0; k <= 9; k++) for (int ly = 3; ly <= 6; ly++) {
                int x = st.x() + dx, y = MarshintineUndercity.Y0 + k * MarshintineUndercity.LH + ly, z = st.z() + dz;
                if (w.getMeta(x, y, z) != MarshintineUndercity.S_DEAD_SIGN || isFlickering(x, y, z)) continue;
                int[] lit = MarshintineUndercity.block(seed, st, x, y, z, false);
                if (lit != null && lit[0] == HOST && (lit[1] == RED || lit[1] == VIOLET)) w.setMeta(x, y, z, lit[1]);
            }
        }
    }

    // ---- the billboards flicker, as old signs do ----
    static boolean isFlickering(int x, int y, int z) { for (int[] f : FLICKER) if (f[0] == x && f[1] == y && f[2] == z) return true; return false; }
    static void tickFlicker(MarshintineGameApp app, MarshintineUndercity.Station st, float dt) {
        InfiniteChunkWorld w = app.chunkWorld;
        for (int i = FLICKER.size() - 1; i >= 0; i--) {
            float t = FLICKER_T.get(i) - dt;
            if (t > 0f) { FLICKER_T.set(i, t); continue; }
            int[] f = FLICKER.remove(i); FLICKER_T.remove(i);
            if (w.getMeta(f[0], f[1], f[2]) == MarshintineUndercity.S_DEAD_SIGN) w.setMeta(f[0], f[1], f[2], f[3]);
        }
        flickTimer -= dt;
        if (flickTimer > 0f || FLICKER.size() >= 6) return;
        flickTimer = 0.06f + RNG.nextFloat() * 0.35f;
        // a pane on a billboard near the player's level, somewhere round the vault
        int k = Math.max(0, Math.min(9, (int) Math.floor((app.py - MarshintineUndercity.Y0) / MarshintineUndercity.LH) + RNG.nextInt(5) - 2));
        double a = RNG.nextDouble() * Math.PI * 2, r = MarshintineUndercity.RA + 4.5;
        int x = st.x() + (int) Math.floor(Math.cos(a) * r), z = st.z() + (int) Math.floor(Math.sin(a) * r);
        for (int tries = 0; tries < 4; tries++) {
            int y = MarshintineUndercity.Y0 + k * MarshintineUndercity.LH + 4 + RNG.nextInt(2);
            int m = w.getMeta(x, y, z);
            if (m != RED && m != VIOLET) continue;
            // a whole sign stutters together: this pane and the one above or below it
            for (int yy = y - 1; yy <= y + 1; yy++) {
                int mm = w.getMeta(x, yy, z);
                if (mm != RED && mm != VIOLET) continue;
                w.setMeta(x, yy, z, MarshintineUndercity.S_DEAD_SIGN);
                FLICKER.add(new int[]{x, yy, z, mm}); FLICKER_T.add(0.05f + RNG.nextFloat() * (RNG.nextInt(6) == 0 ? 1.2f : 0.25f));
            }
            break;
        }
    }
    /** Lights every blinked pane again (when the player leaves a station, or the realm closes). */
    public static void restoreFlicker(MarshintineGameApp app) {
        if (app != null && app.chunkWorld != null)
            for (int[] f : FLICKER) if (app.chunkWorld.getMeta(f[0], f[1], f[2]) == MarshintineUndercity.S_DEAD_SIGN) app.chunkWorld.setMeta(f[0], f[1], f[2], f[3]);
        FLICKER.clear(); FLICKER_T.clear();
    }
}
