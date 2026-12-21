package xyz.etworks.marshintine;

import java.nio.file.*;

/** Alpha v0.1.38: the Vesper Wraith, guardian of the Hollow Cathedral's crypt. */
public class V0138VesperWraithTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final long SEED = 0x5E5E5L;
    static String src(String f) throws Exception { return Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/" + f))); }

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION;
        MarshintineTerrainGen.active = on;
        try { mob(); place(); wiring(); } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0138 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void mob() {
        int k = MarshintineHollowCathedral.WRAITH;
        check(MarshintineMobTuning.name(k).equals("vesper_wraith") && MarshintineMobTuning.kindOf("marshintine:vesper_wraith") == k, "kind 28 is the vesper_wraith");
        check(MarshintineMobTuning.maxHp(k) == 220 && MarshintineMobTuning.maxHp(MarshintineOldKeeps.WARDEN) < 220, "220 health: tougher than the Hollow Warden (160)");
        check(MarshintineMobTuning.DEF_HP.length == MarshintineMobTuning.NAMES.length && MarshintineMobTuning.DEF_SPEED.length == MarshintineMobTuning.NAMES.length, "the tuning tables line up");
        check(MarshintineHostiles.isHostile(k), "it is hostile");
        MarshintineGameApp.MobEntity m = MarshintineHostiles.create(k, 0, 0, 0, new java.util.Random(1));
        check(MarshintineHostiles.damage(m) == 7, "it hits for 7");
        check(MarshintineHostiles.deathCause(m.kind).contains("VESPER WRAITH"), "and has its own death message: " + MarshintineHostiles.deathCause(m.kind));
    }

    static void place() {
        MarshintineHollowCathedral.Site s = MarshintineHollowCathedral.site(SEED);
        double[] sp = MarshintineHollowCathedral.wraithSpawn(SEED);
        int u = MarshintineHollowCathedral.u(s, (int) Math.floor(sp[0]), (int) Math.floor(sp[2])), v = MarshintineHollowCathedral.v(s, (int) Math.floor(sp[0]), (int) Math.floor(sp[2]));
        int y = (int) Math.floor(sp[1]) - s.y();
        boolean room = true;
        for (int du = -1; du <= 1; du++) for (int dv = -1; dv <= 1; dv++) for (int dy = 0; dy <= 3; dy++) room &= MarshintineHollowCathedral.blockAt(SEED, u + du, v + dv, y + dy) == 0;
        check(room && MarshintineHollowCathedral.blockAt(SEED, u, v, y - 1) > 0, "it rises on the crypt floor with room to stand (" + u + ", " + v + ", " + y + ")");
        check(MarshintineHollowCathedral.inCrypt(SEED, sp[0], sp[1], sp[2]), "in the crypt");
        int tx = MarshintineHollowCathedral.wx(s, 46, 0), tz = MarshintineHollowCathedral.wz(s, 46, 0);
        check(MarshintineHollowCathedral.nearTreasury(SEED, tx + 0.5, s.y() - 10.9, tz + 0.5), "it wakes when you reach the treasury");
        int nx = MarshintineHollowCathedral.wx(s, 46, 0), nz = MarshintineHollowCathedral.wz(s, 46, 0);
        check(!MarshintineHollowCathedral.nearTreasury(SEED, nx + 0.5, s.y() + 1, nz + 0.5), "but not when you walk the choir above it");
        int fx = MarshintineHollowCathedral.wx(s, -20, 0), fz = MarshintineHollowCathedral.wz(s, -20, 0);
        check(!MarshintineHollowCathedral.nearTreasury(SEED, fx, s.y() - 10, fz) && !MarshintineHollowCathedral.inCrypt(SEED, fx, s.y() - 10, fz), "nor anywhere else");
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        MarshintineWorldgenSettings legacy = MarshintineWorldgenSettings.defaults(); legacy.genVersion = 121; MarshintineTerrainGen.active = legacy;
        check(!MarshintineHollowCathedral.nearTreasury(SEED, tx + 0.5, s.y() - 10.9, tz + 0.5), "in an older realm (no cathedral) it never wakes");
        MarshintineTerrainGen.active = old;
    }

    static void wiring() throws Exception {
        String glue = src("MarshintineVeilGlue.java"), app = src("MarshintineGameApp.java"), pd = src("MarshintinePlayerData.java"), host = src("MarshintineHostiles.java"), comp = src("MarshintineCompendium.java");
        check(glue.contains("THE VESPER WRAITH") && glue.contains("WRAITH_BIT") && glue.contains("MAX_RISEN"), "boss bar, a once-per-realm defeat, and a cap on the dead it calls");
        check(app.contains("veil.wraithDefeated()"), "its death is recorded");
        check(pd.contains("w.defeated = in.readInt() & 15;"), "and survives saving (the boss mask now keeps bit 8)");
        check(MarshintineHollowCathedral.WRAITH_BIT == 8 && (MarshintineHollowCathedral.WRAITH_BIT & 7) == 0, "bit 8 is its own, clear of the Colossus, Leviathan and Warden");
        check(host.contains("case MarshintineHollowCathedral.WRAITH -> {   // v0.1.38: a tall hooded figure"), "it has its own model: hood, coal eyes, robe and lantern");
        check(comp.contains("\"kill:vesper_wraith\""), "the Last Vespers advancement");
        String loot = Files.readString(Paths.get(TestPaths.p("/home/claude/work/proj/data/RBI_loot_tables/mobs.rbis")));
        check(loot.contains("marshintine:mobs/vesper_wraith"), "it drops voidsilver, void eyes, windows and sometimes a hollow blade");
    }
}
