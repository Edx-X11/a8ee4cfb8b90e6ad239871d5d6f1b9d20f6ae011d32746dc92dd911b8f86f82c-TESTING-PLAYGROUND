package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.202 Garrons II: the finer model, eleven coats and markings, garron armour, and the skeleton and bog garrons that carry riders. */
public class V01202GarronsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        check("eleven coats, each with its own tile", MarshintineLeads.COATS == 11 && new HashSet<>(Arrays.stream(MarshintineLeads.COAT_TILE).boxed().toList()).size() == 11);
        check("five kinds of marking", MarshintineLeads.MARKINGS.length == 5);
        Random r = new Random(4); int[] seen = new int[MarshintineLeads.COATS]; int[] marks = new int[5];
        for (int i = 0; i < 4000; i++) { seen[MarshintineLeads.randomColour(r)]++; marks[MarshintineLeads.randomMarking(r)]++; }
        check("every coat turns up, dun the commonest", Arrays.stream(seen).allMatch(v -> v > 0) && seen[0] == Arrays.stream(seen).max().getAsInt());
        check("every marking turns up, plain faces the commonest", Arrays.stream(marks).allMatch(v -> v > 0) && marks[0] > marks[1]);
        boolean opaque = true;
        for (int t = MarshintineLeads.M_FIRST; t <= MarshintineLeads.M_LAST; t++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((MarshintineLeads.texel(t, x, y, 0.5) >>> 24) != 255) opaque = false;
        check("all garron tiles solid, within the sheet", opaque && MarshintineLeads.M_LAST < MarshintinePassiveMobs.ROWS * 8);
        check("piebald has white and black", MarshintineLeads.texel(MarshintineLeads.G_PIEBALD, 0, 0, 0.5) != MarshintineLeads.texel(MarshintineLeads.G_PIEBALD, 8, 12, 0.5));

        MarshintineGameApp.MobEntity g = new MarshintineGameApp.MobEntity(MarshintineLeads.GARRON, 1, 70, 1);
        g.coat = 3 | (2 << 4); g.armour = 2; g.bond = true;
        check("colour and marking read back", MarshintineLeads.colour(g) == 3 && MarshintineLeads.marking(g) == 2);
        MarshintineGameApp.MobEntity h = (MarshintineGameApp.MobEntity) MarshintineLeads.parse(MarshintineLeads.line(g, 0))[1];
        check("garrons.txt keeps the coat, marking and armour", h.coat == g.coat && h.armour == 2);
        Object[] old = MarshintineLeads.parse("M 41 0 1 70 1 0 10 0 0 0 0 1 0 0 2 0 3 -");
        check("a 0.1.201 line (no armour field) still loads", old != null && ((MarshintineGameApp.MobEntity) old[1]).armour == 0 && ((MarshintineGameApp.MobEntity) old[1]).coat == 2);
        check("a bad coat falls back to dun", ((MarshintineGameApp.MobEntity) MarshintineLeads.parse("M 41 0 1 70 1 0 10 0 0 0 0 1 0 0 15 0 3 - 0")[1]).coat == 0);

        int L = 184, I = 85, A = 539;
        for (int[] m : new int[][]{{L, MarshintineLeads.LEATHER_ARMOUR}, {I, MarshintineLeads.COBALT_ARMOUR}, {A, MarshintineLeads.ASTRAL_ARMOUR}}) {
            int[] o = MarshintineCozy.recipe(new int[]{m[0], 0, 0, m[0], m[0], m[0], m[0], 0, m[0]}, 3, 3);
            check("armour recipe " + m[1], o != null && o[0] == m[1]);
        }
        check("mixed metals make nothing", MarshintineLeads.recipe(new int[]{L, 0, 0, I, I, I, I, 0, I}, 3, 3) == null);
        check("armour items registered", MarshintineItemRegistry.get(1230).key.equals("leather_garron_armour") && MarshintineItemRegistry.get(1232).key.equals("astral_garron_armour") && MarshintineItemRegistry.LAST_EXTRA >= 1232);
        MarshintineGameApp.MobEntity a = new MarshintineGameApp.MobEntity(MarshintineLeads.GARRON, 0, 0, 0);
        float[] got = new float[4]; for (int t = 0; t < 4; t++) { a.armour = t; got[t] = MarshintineLeads.armourDamage(a, 10f); }
        check("each tier turns more of a blow", got[0] == 10f && got[1] < got[0] && got[2] < got[1] && got[3] < got[2] && got[3] > 0);
        check("armour does nothing for a coo", MarshintineLeads.armourDamage(new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.COO, 0, 0, 0), 10f) == 10f);
        for (int t = 1; t <= 3; t++) { int[] ic = MarshintineLeads.iconAt(MarshintineLeads.armourItem(t), 32); int n = 0; for (int v : ic) if ((v >>> 24) != 0) n++; check("armour icon " + t, n > 150); }

        check("undead steeds are kinds 42 and 43, appended", MarshintineMobTuning.name(42).equals("skeleton_garron") && MarshintineMobTuning.name(43).equals("bog_garron") && MarshintineMobTuning.DEF_HP.length == MarshintineMobTuning.NAMES.length);
        List<MarshintineGameApp.MobEntity> mobs = new ArrayList<>();
        MarshintineGameApp.MobEntity sk = new MarshintineGameApp.MobEntity(MarshintineLeads.SKELETON_GARRON, 10, 70, 10); mobs.add(sk);
        MarshintineGameApp.MobEntity rd = MarshintineLeads.mountRider(mobs, sk, new Random(1));
        check("a skeleton swordsman rides the skeleton garron", rd.kind == MarshintineHostiles.SKELETON && rd.steed == sk && sk.rider == rd && mobs.contains(rd));
        MarshintineGameApp.MobEntity bg = new MarshintineGameApp.MobEntity(MarshintineLeads.BOG_GARRON, 0, 70, 0);
        check("a drovi rides the bog garron", MarshintineLeads.mountRider(mobs, bg, new Random(1)).kind == MarshintineHostiles.DROVI);
        check("a ridden steed hunts you, and runs", MarshintineLeads.steer(sk, 20, 70, 10) > 2 && sk.driven && sk.state == MarshintinePassiveMobs.FOLLOW && sk.targetX == 20);
        check("it gives up past 36 blocks", MarshintineLeads.steer(sk, 80, 70, 10) == 1.0 && !sk.driven);
        sk.rider = null;
        check("riderless, it only wanders", MarshintineLeads.steer(sk, 20, 70, 10) == 1.0 && !sk.driven);
        check("a garron is not steered by the hunt", MarshintineLeads.steer(g, 1, 1, 1) < 0);
        check("an unclaimed undead steed is not kept", !MarshintineLeads.keeps(sk));
        sk.bond = true; check("once claimed it is kept", MarshintineLeads.keeps(sk));
        check("undead claimed steeds survive the file", ((MarshintineGameApp.MobEntity) MarshintineLeads.parse(MarshintineLeads.line(sk, 0))[1]).bond);

        String leads = src("MarshintineLeads.java"), app = src("MarshintineGameApp.java"), mobsSrc = src("MarshintinePassiveMobs.java");
        check("riders are seated every tick", leads.contains("seatRiders(app);"));
        check("rare spawns hooked before the herds", app.indexOf("MarshintineLeads.spawnSteeds(") > 0 && app.indexOf("MarshintineLeads.spawnSteeds(") < app.indexOf("MarshintineLeads.spawnHerd("));
        check("barding is applied to blows", app.contains("dmg = MarshintineLeads.armourDamage(m, dmg);"));
        check("the steeds are drawn and steered", mobsSrc.contains("MarshintineLeads.SKELETON_GARRON, MarshintineLeads.BOG_GARRON -> MarshintineLeads.drawGarron(m)") && mobsSrc.contains("MarshintineLeads.steer(m, px, py, pz)"));
        check("the finer model: jointed legs, ears, tail, markings, armour", leads.contains("the knee folds back") && leads.contains("the hock lifts the foot") && leads.contains("ears: they turn about") && leads.contains("a blaze down the face") && leads.contains("the chamfron") && leads.contains("drawSkeleton(m)"));
        String hm = src("MarshintineHostileModels.java"), ho = src("MarshintineHostiles.java");
        check("riders sit astride (hips on the saddle, thighs forward)", hm.contains("boolean seated = m.steed != null;") && hm.contains("glRotatef(side * 32f, 0, 0, 1); glRotatef(62f, 1, 0, 0)") && Math.abs(MarshintineLeads.SEAT_Y - 1.24) < 1e-9);
        check("reaching arms point ahead, hunches lean forward, knees bend back", hm.contains("float reach = b.reach() ? 78f") && hm.contains("glRotatef(-b.hunch() + flinch, 1, 0, 0)") && hm.contains("glRotatef(-knee, 1, 0, 0)") && ho.contains("glRotatef(-swing * side + (side == 1 ? armRaise : armRaise * 0.6f), 1, 0, 0)"));
        check("the garron's knee folds back and its hock swings forward", leads.contains("glRotatef(-bend, 1, 0, 0);                 /* the knee folds back") && leads.contains("glRotatef(16f + bend * 0.8f, 1, 0, 0)"));
        check("the skeleton garron in detail: teeth, jaw, embers, shoes", leads.contains("top teeth") && leads.contains("the jaw hangs") && leads.contains("G_EMBER") && leads.contains("the iron shoe"));
        check("two new feats", MarshintineCompendium.ALL.stream().filter(x -> x.trigger().equals("event:garron_armoured") || x.trigger().equals("event:undead_steed")).count() == 2);

        System.out.println("V01202GarronsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01202 GARRONS CHECKS PASSED");
        System.exit(0);
    }
}
