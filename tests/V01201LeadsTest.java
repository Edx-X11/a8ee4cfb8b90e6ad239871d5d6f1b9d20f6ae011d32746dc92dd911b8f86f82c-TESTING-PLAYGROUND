package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.201 Leads and Garrons: the lead and saddle, knots, the garron, riding, saddlebags and garrons.txt. */
public class V01201LeadsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        check("lead and saddle are registered", MarshintineItemRegistry.get(MarshintineLeads.LEAD) != null && MarshintineItemRegistry.get(MarshintineLeads.LEAD).key.equals("lead")
                && MarshintineItemRegistry.get(MarshintineLeads.SADDLE) != null && MarshintineItemRegistry.get(MarshintineLeads.SADDLE).key.equals("saddle"));
        check("the registry ends at the saddle", MarshintineItemRegistry.LAST_EXTRA >= MarshintineLeads.LAST);
        check("ids stay below the built-in ceiling", MarshintineLeads.LAST < 16384);
        int R = 371, I = 85, L = 184;
        int[] lead = MarshintineCozy.recipe(new int[]{R, R, 0, R, I, 0, 0, 0, R}, 3, 3);
        check("rope coils and a cobalt ingot make two leads", lead != null && lead[0] == MarshintineLeads.LEAD && lead[1] == 2);
        int[] saddle = MarshintineCozy.recipe(new int[]{L, L, L, L, I, L}, 2, 3);
        check("leather round a cobalt ingot makes a saddle", saddle != null && saddle[0] == MarshintineLeads.SADDLE && saddle[1] == 1);
        check("a near miss makes nothing", MarshintineLeads.recipe(new int[]{R, R, 0, R, I, 0, 0, R, R}, 3, 3) == null);

        check("the garron is mob kind 41, appended", MarshintineLeads.GARRON == 41 && MarshintineMobTuning.name(41).equals("garron") && MarshintineMobTuning.kindOf("garron") == 41);
        check("tuning tables stay the same length", MarshintineMobTuning.DEF_HP.length == MarshintineMobTuning.NAMES.length && MarshintineMobTuning.DEF_SPEED.length == MarshintineMobTuning.NAMES.length);
        check("a sturdy garron", MarshintineMobTuning.maxHp(41) >= 20);
        check("garron tiles follow the bee's", MarshintineLeads.M_FIRST == MarshintineBees.M_LAST + 1 && MarshintineLeads.M_LAST < MarshintinePassiveMobs.ROWS * 8);
        boolean opaque = true;
        for (int t = MarshintineLeads.M_FIRST; t <= MarshintineLeads.M_LAST; t++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((MarshintineLeads.texel(t, x, y, 0.5) >>> 24) != 255) opaque = false;
        check("the garron's tiles are solid", opaque);
        check("three coats differ", MarshintineLeads.texel(MarshintineLeads.G_DUN, 5, 5, 0.3) != MarshintineLeads.texel(MarshintineLeads.G_BAY, 5, 5, 0.3) && MarshintineLeads.texel(MarshintineLeads.G_BAY, 5, 5, 0.3) != MarshintineLeads.texel(MarshintineLeads.G_GREY, 5, 5, 0.3));
        for (int id : new int[]{MarshintineLeads.LEAD, MarshintineLeads.SADDLE}) {
            int[] ic = MarshintineLeads.iconAt(id, 32); int solid = 0; for (int v : ic) if ((v >>> 24) != 0) solid++;
            check("icon " + id + " is drawn", solid > 120 && solid < 32 * 32);
        }

        check("fences, walls and posts take a knot", MarshintineLeads.hitchable(67) && MarshintineLeads.hitchable(66) && MarshintineLeads.hitchable(45) && !MarshintineLeads.hitchable(1));
        MarshintineGameApp.MobEntity coo = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.COO, 1, 70, 2);
        check("a creature off the lead is not kept", !MarshintineLeads.keeps(coo));
        coo.leash = 1; check("a led creature is kept", MarshintineLeads.keeps(coo));
        MarshintineGameApp.MobEntity g = new MarshintineGameApp.MobEntity(MarshintineLeads.GARRON, 10.5, 72, -4.25);
        check("a wild garron is not kept", !MarshintineLeads.keeps(g));
        g.bond = true; g.saddled = true; g.pack = MarshintineLeads.PACK_BARREL; g.coat = 2; g.gid = 7; g.name = "Morag Bàn"; g.leash = 2; g.kx = 3; g.ky = 71; g.kz = -9; g.hp = 18f; g.bodyYaw = 90f;
        check("a won-over garron is kept", MarshintineLeads.keeps(g));
        check("anything but a boss can be led", MarshintineLeads.leadable(coo) && MarshintineLeads.leadable(g) && !MarshintineLeads.leadable(new MarshintineGameApp.MobEntity(MarshintineBosses.COLOSSUS, 0, 0, 0)));
        Object[] back = MarshintineLeads.parse(MarshintineLeads.line(g, 3));
        MarshintineGameApp.MobEntity h = back == null ? null : (MarshintineGameApp.MobEntity) back[1];
        check("garrons.txt keeps everything", h != null && (Integer) back[0] == 3 && h.kind == 41 && h.bond && h.saddled && h.pack == 2 && h.coat == 2 && h.gid == 7 && "Morag Bàn".equals(h.name)
                && h.leash == 2 && h.kx == 3 && h.ky == 71 && h.kz == -9 && Math.abs(h.x - 10.5) < 1e-3 && Math.abs(h.z + 4.25) < 1e-3 && Math.abs(h.hp - 18f) < 0.1);
        check("a damaged line is skipped", MarshintineLeads.parse("M 41 0 x") == null && MarshintineLeads.parse("Q hello") == null);
        check("a boss is never restored from the file", MarshintineLeads.parse("M " + MarshintineBosses.COLOSSUS + " 0 1 2 3 0 10 1 0 0 0 0 0 0 0 0 0 -") == null);
        Object[] cl = MarshintineLeads.parse(MarshintineLeads.line(coo, 0));
        check("a led coo can't wear a saddle from the file", cl != null && !((MarshintineGameApp.MobEntity) cl[1]).saddled && ((MarshintineGameApp.MobEntity) cl[1]).leash == 1);
        check("saddlebags have their own key", MarshintineLeads.packKey(g).equals("garron:7"));
        check("only the kept are written", MarshintineLeads.lines(List.of(coo, g, new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.BAA, 0, 0, 0)), 0).size() == 2);
        check("galloping is faster than walking, which beats a man", MarshintineLeads.rideSpeed(true) > MarshintineLeads.rideSpeed(false) && MarshintineLeads.rideSpeed(false) > 4.317);
        check("garrons graze the meadows, moors and lowlands", MarshintineLeads.grazes(BiomeProvider.Biome.HIGHLAND_MEADOWS) && MarshintineLeads.grazes(BiomeProvider.Biome.HEATHER_MOORLAND) && MarshintineLeads.grazes(BiomeProvider.Biome.LOWLANDS) && !MarshintineLeads.grazes(BiomeProvider.Biome.ROSEWOOD_FOREST));
        check("apples, oats and wheat win them over", MarshintineLeads.food(24) && MarshintineLeads.food(155) && MarshintineLeads.food(MarshintineLarder.OATS) && !MarshintineLeads.food(1));

        long feats = MarshintineCompendium.ALL.stream().filter(a -> a.trigger().equals("event:lead_tied") || a.trigger().equals("event:hitched") || a.trigger().equals("event:garron_bonded") || a.trigger().equals("event:garron_ridden") || a.trigger().equals("event:garron_packed")).count();
        check("five new feats", feats == 5);

        String app = src("MarshintineGameApp.java"), in = src("MarshintineInputHandler.java"), life = src("MarshintineWorldLifecycle.java"), veil = src("MarshintineVeilGlue.java"), mobs = src("MarshintinePassiveMobs.java");
        check("kept creatures never despawn", app.contains("!m.tamed && !MarshintineLeads.keeps(m)") && app.contains("m.name == null && !MarshintineLeads.keeps(m)"));
        check("the rider moves the garron, not its own legs", app.contains("if (m == mount) continue;") && app.contains("MarshintineLeads.carry(this, dt)"));
        check("riding: speed, jump, height, sneak to get down", app.contains("MarshintineLeads.rideSpeed(spr)") && app.contains("MarshintineLeads.JUMP_SCALE") && app.contains("MarshintineLeads.SADDLE_LIFT") && app.contains("MarshintineLeads.dismount(this)"));
        check("leads pull every tick", app.contains("MarshintineLeads.tick(this, dt)"));
        check("ropes are drawn", app.contains("MarshintineLeads.render(this)"));
        check("a death drops lead, saddle and saddlebags", app.contains("MarshintineLeads.died(this, m)"));
        check("herds spawn", app.contains("MarshintineLeads.spawnHerd(this, sx, sz, surf)"));
        check("leads are tried before wolves", in.indexOf("MarshintineLeads.rightClick(") >= 0 && in.indexOf("MarshintineLeads.rightClick(") < in.indexOf("app.wolfRightClick()"));
        check("garrons.txt opens, restores, saves and closes", life.contains("MarshintineLeads.open(dir)") && life.contains("MarshintineLeads.restore(app") && life.contains("MarshintineLeads.save(app)") && life.contains("MarshintineLeads.open(null)"));
        check("garrons.txt is written atomically", src("MarshintineLeads.java").contains("MarshintineRegionStorage.writeAtomic(file"));
        check("led creatures cross between worlds", veil.contains("MarshintineLeads.leaving(app, from, to)"));
        check("the garron is drawn and painted", mobs.contains("MarshintineLeads.drawGarron(m)") && mobs.contains("MarshintineLeads.texel("));
        check("maintenance: the airship glue still clears logic", veil.contains("app.chunkWorld.logic = null;"));

        System.out.println("V01201LeadsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01201 LEADS CHECKS PASSED");
        System.exit(0);
    }
}
