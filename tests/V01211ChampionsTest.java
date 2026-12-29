package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.211 Champions remade: their own bodies and sizes, fights, rewards. */
public class V01211ChampionsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int ARMORED = 3, REGEN = 0, ONEUP = 1, ROSE = 2;

    public static void main(String[] args) throws Exception {
        InfernalChampionSystem.Champion coo = InfernalChampionSystem.make(InfernalChampionSystem.COO, ARMORED, 0, 64, 0);
        InfernalChampionSystem.Champion ram = InfernalChampionSystem.make(InfernalChampionSystem.RAM, REGEN, 0, 64, 0);
        InfernalChampionSystem.Champion st = InfernalChampionSystem.make(InfernalChampionSystem.STALKER, ONEUP, 0, 64, 0);
        check("each title is its own creature", coo.kind == InfernalChampionSystem.COO && ram.kind == InfernalChampionSystem.RAM && st.kind == InfernalChampionSystem.STALKER
                && coo.title.equals("ULTRA ELDER COO") && coo.modifier.equals("ULTRA ARMORED"));
        check("the Ultra Elder Coo is far bigger than a coo, bigger still in armour", coo.scale > 2.8f && InfernalChampionSystem.make(1, REGEN, 0, 0, 0).scale >= 2.6f && coo.height() > 3.5);
        check("an armoured coo is the toughest", coo.maxHp == 120 + 45 + 40 && coo.maxHp > ram.maxHp && coo.maxHp > st.maxHp);
        int before = coo.hp; InfernalChampionSystem.wound(coo, 10f);
        check("Ultra Armored takes half", before - coo.hp == 5 && coo.hurtT > 0);
        before = ram.hp; InfernalChampionSystem.wound(ram, 10f);
        check("others take it all", before - ram.hp == 10);
        boolean fell = InfernalChampionSystem.wound(st, 1000f);
        check("Sprint 1Up rises once at half health", !fell && st.usedOneUp && st.hp == st.maxHp / 2);
        check("and falls the second time", InfernalChampionSystem.wound(st, 1000f));
        /* blows */
        MarshintinePassiveMobs.pendingPlayerDamage = 0; MarshintineGoats.pushX = 0; MarshintineGoats.pushZ = 0;
        InfernalChampionSystem.Champion r2 = InfernalChampionSystem.make(InfernalChampionSystem.RAM, REGEN, 0, 64, 0);
        r2.attackCd = 0; r2.specialCd = 99;
        InfernalChampionSystem.strike(r2, 1.0, 64, 0, 0.05f);
        check("a champion in reach strikes, and throws you back", MarshintinePassiveMobs.pendingPlayerDamage == 5 && MarshintineGoats.pushX > 0 && r2.attackCd > 1f);
        check("its blow names it", "GORED BY THE INFERNAL HIGHLAND RAM".equals(InfernalChampionSystem.takeCause()) && InfernalChampionSystem.takeCause() == null);
        /* the ram's charge */
        MarshintinePassiveMobs.pendingPlayerDamage = 0; MarshintineGoats.pushX = 0;
        InfernalChampionSystem.Champion r3 = InfernalChampionSystem.make(InfernalChampionSystem.RAM, REGEN, 0, 64, 0);
        r3.specialCd = 0; r3.attackCd = 0;
        InfernalChampionSystem.strike(r3, 9, 64, 0, 0.05f);
        check("the ram charges from 4 to 14 blocks off", r3.chargeT > 1f && r3.cdx > 0.99 && MarshintinePassiveMobs.pendingPlayerDamage == 0);
        r3.x = 8.0; InfernalChampionSystem.strike(r3, 9, 64, 0, 0.05f);
        check("and its charge hits hard", MarshintinePassiveMobs.pendingPlayerDamage == 7 && r3.chargeT == 0f && MarshintineGoats.pushX > 10);
        /* the coo's stamp */
        MarshintinePassiveMobs.pendingPlayerDamage = 0; MarshintineGoats.pushX = 0;
        InfernalChampionSystem.Champion c2 = InfernalChampionSystem.make(InfernalChampionSystem.COO, REGEN, 0, 64, 0);
        c2.specialCd = 0; c2.attackCd = 99;
        InfernalChampionSystem.strike(c2, 4, 64, 0, 0.05f);
        check("the coo rears when you are near", c2.rear > 0.5f && c2.specialCd > 6f && MarshintinePassiveMobs.pendingPlayerDamage == 0);
        for (int i = 0; i < 20; i++) InfernalChampionSystem.strike(c2, 4, 64, 0, 0.05f);
        check("and stamps: hurt and thrown, less further off", MarshintinePassiveMobs.pendingPlayerDamage >= 2 && MarshintinePassiveMobs.pendingPlayerDamage <= 4 && MarshintineGoats.pushX > 5);
        MarshintinePassiveMobs.pendingPlayerDamage = 0; MarshintineGoats.pushX = 0;
        InfernalChampionSystem.stamp(c2, 6.5, 64, 0);
        check("out of the stamp's ring, nothing", MarshintinePassiveMobs.pendingPlayerDamage == 0);
        /* Rose-Touched heals by what it deals */
        InfernalChampionSystem.Champion rose = InfernalChampionSystem.make(InfernalChampionSystem.STALKER, ROSE, 0, 64, 0);
        rose.hp = 10; rose.attackCd = 0; rose.specialCd = 99;
        InfernalChampionSystem.strike(rose, 0.8, 64, 0, 0.05f);
        check("Rose-Touched heals by what it deals", rose.hp == 14);
        MarshintinePassiveMobs.pendingPlayerDamage = 0; MarshintineGoats.pushX = 0; MarshintineGoats.pushZ = 0; InfernalChampionSystem.takeCause();
        /* being aimed at */
        InfernalChampionSystem.CHAMPIONS.clear();
        InfernalChampionSystem.Champion big = InfernalChampionSystem.make(InfernalChampionSystem.COO, ARMORED, 0, 64, -3);
        InfernalChampionSystem.CHAMPIONS.add(big);
        check("you can aim at a champion's body", InfernalChampionSystem.aimed(0, 65.6, 0, 0, 0, -1, 3.5) == big);
        check("but not past it or behind you", InfernalChampionSystem.aimed(0, 65.6, 0, 0, 0, 1, 3.5) == null && InfernalChampionSystem.aimed(0, 65.6, 0, 1, 0, 0, 3.5) == null);
        check("a big champion is in reach further off", InfernalChampionSystem.aimed(0, 65.6, 1.5, 0, 0, -1, 3.5) == big);
        InfernalChampionSystem.CHAMPIONS.clear();
        /* rewards */
        int[][] rc = InfernalChampionSystem.reward(coo), rr = InfernalChampionSystem.reward(ram);
        boolean beef = false, horn = false, shards = false;
        for (int[] e : rc) { beef |= e[0] == 183 && e[1] >= 4; horn |= e[0] == MarshintineGoats.GOAT_HORN; shards |= e[0] == 186 && e[1] == 6; }
        check("the Elder Coo leaves beef, hide, horn and shards (more when armoured)", beef && horn && shards);
        boolean rh = false; for (int[] e : rr) rh |= e[0] == MarshintineGoats.GOAT_HORN && e[1] == 3;
        check("the ram leaves its great horns", rh);
        /* art */
        Set<String> tex = new HashSet<>(); for (int t = 218; t <= 221; t++) { StringBuilder sb = new StringBuilder(); for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) sb.append(MarshintineChampionArt.texel(t, x, y, 0.4)).append(','); tex.add(sb.toString()); }
        check("four new creature tiles", tex.size() == 4 && MarshintineChampionArt.M_FIRST == 218 && MarshintineChampionArt.M_LAST == 221);
        int ember = 0; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int c = MarshintineChampionArt.texel(MarshintineChampionArt.T_EMBER_FLEECE, x, y, 0.6); if (((c >> 16) & 255) > 200) ember++; }
        check("the infernal fleece glows in its cracks, not all over", ember > 8 && ember < 120);
        /* wiring */
        String in = src("MarshintineInputHandler.java"), app = src("MarshintineGameApp.java"), pm = src("MarshintinePassiveMobs.java");
        check("left click fights champions", in.contains("InfernalChampionSystem.playerHit(app, heldHit, 3.5)"));
        check("champions are drawn with the daylight and name their kills", app.contains("InfernalChampionSystem.render3D(terrainTexId, time, day)") && app.contains("String champCause = InfernalChampionSystem.takeCause();"));
        check("the creature sheet paints the champion tiles", pm.contains("MarshintineChampionArt.texel(t, x, y"));
        check("still none on Peaceful", src("InfernalChampionSystem.java").contains("if (GameOptions.effectiveDifficulty() == 0) { CHAMPIONS.clear(); return; }"));
        check("two new feats", src("MarshintineCompendium.java").contains("event:champion_felled") && src("MarshintineCompendium.java").contains("event:elder_felled"));
        System.out.println("V01211ChampionsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01211 CHAMPIONS CHECKS PASSED");
    }
}
