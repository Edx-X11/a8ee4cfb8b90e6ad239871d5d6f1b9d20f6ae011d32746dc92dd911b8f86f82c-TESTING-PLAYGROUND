package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.Map;

/**
 * Original 16x16 pixel icons for items whose cell in {@code items_atlas.png} only holds the dark purple filler
 * (v0.1.4 items 182..186, and since v0.1.5 the tools, armour, food and materials that never got art).
 *
 * <p>Icons are drawn in memory by {@link MarshintineTextureFixups#fixItems} over filler cells only, so any icon
 * later painted into the PNG wins. Tools and armour are built from shape templates coloured with a material ramp
 * (dark / mid / light); everything else is a hand-placed character map. One character is one pixel, {@code '.'} is
 * transparent.</p>
 */
public final class MarshintineItemIcons {
    private MarshintineItemIcons() {}

    /** Material ramps: {outline/dark, mid, light}. */
    static final int[] WOOD = {0xFF5A3A1E, 0xFF8E5F35, 0xFFC08A55};
    static final int[] STONE = {0xFF45454E, 0xFF7D7D88, 0xFFB0B0BA};
    static final int[] IRON = {0xFF5E636B, 0xFFB9BEC6, 0xFFF1F3F6};
    static final int[] GOLD = {0xFF9A6A08, 0xFFE8B52A, 0xFFFFEE8A};
    static final int[] ROSE = {0xFF9C335E, 0xFFE874A9, 0xFFFFD2E6};
    static final int[] WOOL = {0xFF5B3F73, 0xFF9C77B8, 0xFFD8C2E8};
    // v0.1.6 materials
    static final int[] LEATHER = {0xFF5C3418, 0xFF9A5C30, 0xFFCC8A55};
    static final int[] CORUNDUM = {0xFF2C5C8C, 0xFF5AA8E0, 0xFFC8ECFF};
    static final int[] SLATE = {0xFF33363E, 0xFF5D626E, 0xFF9AA0AC};
    /** A wide blade with a heavy crossguard (v0.1.6 broadswords). */
    static final String[] BROADSWORD = {
            "...........DDDD.",
            "..........DLLLD.",
            ".........DLLMMD.",
            "........DLLMMD..",
            ".......DLLMMD...",
            "......DLLMMD....",
            ".....DLLMMD.....",
            "..D.DLLMMD......",
            "..DDDLMMD.......",
            "...DDMMD........",
            "...hDDDDD.......",
            "..hHh.DDD.......",
            ".hHh....D.......",
            "DDh.............",
            "DD..............",
            "................"};
    /** Barbed harpoon on a long shaft (v0.1.6). */
    static final String[] HARPOON = {
            "............DD..",
            "...........DLLD.",
            "..........DLMMD.",
            "...........DMD.D",
            "..........hDD.DD",
            ".........hHh....",
            "........hHh.....",
            ".......hHh......",
            "......hHh.......",
            ".....hHh........",
            "....hHh.........",
            "...hHh..........",
            "..hHh...........",
            ".hHh............",
            ".hh.............",
            "................"};
    /** Round-topped shield with a boss (v0.1.6); M body, L rim highlights, D rim, H planks. */
    static final String[] SHIELD = {
            "................",
            "...DDDDDDDDDD...",
            "..DLLLLLLLLLLD..",
            "..DLMMMMMMMMLD..",
            "..DLMMMMMMMMLD..",
            "..DLMMMDDMMMLD..",
            "..DLMMDLLDMMLD..",
            "..DLMMDLLDMMLD..",
            "..DLMMMDDMMMLD..",
            "..DLMMMMMMMMLD..",
            "...DLMMMMMMLD...",
            "...DLMMMMMMLD...",
            "....DLMMMMLD....",
            ".....DLMMLD.....",
            "......DDDD......",
            "................"};

    // ---- shape templates: D = dark, M = mid, L = light, H = handle (stick), h = handle shade ----
    static final String[] PICKAXE = {
            "................",
            "...DDDDDDDDD....",
            "..DLLLMMMMMMD...",
            ".DLMDDDDDDMMMD..",
            ".DMD.....hHDMD..",
            "..D.....hHh.DD..",
            "........Hh......",
            ".......Hh.......",
            "......Hh........",
            ".....Hh.........",
            "....Hh..........",
            "...Hh...........",
            "..Hh............",
            ".Hh.............",
            "................",
            "................"};
    static final String[] AXE = {
            "................",
            "......DDD.......",
            ".....DLLMD......",
            "....DLLMMMD.....",
            "....DLMMMhHD....",
            ".....DMMhHMD....",
            "......DhHDD.....",
            ".......Hh.......",
            "......Hh........",
            ".....Hh.........",
            "....Hh..........",
            "...Hh...........",
            "..Hh............",
            ".Hh.............",
            "................",
            "................"};
    static final String[] SHOVEL = {
            "................",
            "...........DDD..",
            "..........DLLMD.",
            ".........DLLMMD.",
            "........DLMMMD..",
            "........DMMMD...",
            ".......hHDDD....",
            "......hHh.......",
            ".....hHh........",
            "....hHh.........",
            "...hHh..........",
            "..hHh...........",
            ".hHh............",
            ".Hh.............",
            "................",
            "................"};
    static final String[] SWORD = {
            "................",
            "............DDD.",
            "...........DLLD.",
            "..........DLMD..",
            ".........DLMD...",
            "........DLMD....",
            ".......DLMD.....",
            "..DD..DLMD......",
            "...DDDLMD.......",
            "....DMMD........",
            "....hDDD........",
            "...hHh.DD.......",
            "..hHh...........",
            ".DDh............",
            ".DD.............",
            "................"};
    static final String[] HOE = {
            "................",
            "......DDDDDD....",
            ".....DLLLMMMD...",
            "......DDDDhHD...",
            "..........HhD...",
            ".........Hh.....",
            "........Hh......",
            ".......Hh.......",
            "......Hh........",
            ".....Hh.........",
            "....Hh..........",
            "...Hh...........",
            "..Hh............",
            ".Hh.............",
            "................",
            "................"};
    static final String[] HELMET = {
            "................",
            "................",
            "................",
            "....DDDDDDDD....",
            "...DLLLLMMMMD...",
            "..DLLMMMMMMMMD..",
            "..DLMMMMMMMMMD..",
            "..DMMDDDDDDMMD..",
            "..DMD......DMD..",
            "..DMD......DMD..",
            "..DDD......DDD..",
            "................",
            "................",
            "................",
            "................",
            "................"};
    static final String[] CHESTPLATE = {
            "................",
            "..DDDD....DDDD..",
            ".DLLMDD..DDMMMD.",
            ".DLMMMDDDDMMMMD.",
            ".DLMMMMMMMMMMMD.",
            ".DDDMMMMMMMMDDD.",
            "...DLMMMMMMMD...",
            "...DLMMMMMMMD...",
            "...DLMMMMMMMD...",
            "...DLMMMMMMMD...",
            "...DMMMMMMMMD...",
            "...DMMMMMMMMD...",
            "...DDDDDDDDDD...",
            "................",
            "................",
            "................"};
    static final String[] LEGGINGS = {
            "................",
            "...DDDDDDDDDD...",
            "...DLLMMMMMMD...",
            "...DLMMMMMMMD...",
            "...DLMMDDMMMD...",
            "...DLMMDDMMMD...",
            "...DLMD..DMMD...",
            "...DLMD..DMMD...",
            "...DLMD..DMMD...",
            "...DLMD..DMMD...",
            "...DMMD..DMMD...",
            "...DMMD..DMMD...",
            "...DDDD..DDDD...",
            "................",
            "................",
            "................"};
    static final String[] BOOTS = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "..DDDD....DDDD..",
            "..DLMD....DLMD..",
            "..DLMD....DLMD..",
            "..DLMD....DLMD..",
            "..DLMDD..DDLMD..",
            ".DLMMMD..DLMMMD.",
            ".DMMMMD..DMMMMD.",
            ".DDDDDD..DDDDDD.",
            "................",
            "................",
            "................"};

    // ---- hand-drawn items ----
    static final Map<Integer, String[]> ART = new HashMap<>();
    static final Map<Character, Integer> PAL = new HashMap<>();

    static void pal(char c, int argb) { PAL.put(c, argb); }

    static {
        // shared palette for hand-drawn icons
        pal('k', 0xFF2A2230); pal('w', 0xFFF6F1E6); pal('W', 0xFFFFFFFF); pal('g', 0xFF9A9AA4); pal('G', 0xFF6A6A74);
        pal('y', 0xFFF2D27A); pal('Y', 0xFFD9A53B); pal('o', 0xFFB8772E); pal('O', 0xFF8A5520); pal('b', 0xFF6B4226);
        pal('r', 0xFFC2364A); pal('R', 0xFF8C1E30); pal('p', 0xFFE07A9A); pal('P', 0xFFB24A6E); pal('s', 0xFFEAD7B5);
        pal('S', 0xFFC9B08A); pal('c', 0xFF7FD0E8); pal('C', 0xFF3E8FB0); pal('n', 0xFFF0E6C8); pal('N', 0xFFCDBE96);
        pal('e', 0xFF4C9A4A); pal('E', 0xFF2E6A30); pal('v', 0xFF8E6BC0); pal('V', 0xFF5B3F86); pal('x', 0xFFB4505A);
        pal('X', 0xFFE07A86); pal('f', 0xFFF6D8DC); pal('i', 0xFFD8CDB8); pal('d', 0xFFA8283A); pal('D', 0xFF7C1A2A);
        pal('L', 0xFF6B4226); pal('l', 0xFFA9703F); pal('m', 0xFF8A5A32); pal('h', 0xFF2B8C9C); pal('H', 0xFF46C8D6);
        pal('q', 0xFF8CF2F6); pal('Q', 0xFFCCFCFF); pal('z', 0xFFB8FAFF); pal('t', 0xFFB2406E); pal('T', 0xFFEE7EB0);
        pal('u', 0xFFFFD2E6); pal('a', 0xFFE89A3C); pal('A', 0xFFFFC46A); pal('j', 0xFFFFE9A8);

        art(138, // flint and steel
                "................", "................", "....GGG.........", "...GggggG.......", "...Gg..gG.......", "...Gg...G.......",
                "...GgG..........", "....GG...kkk....", "........kGGGk...", ".......kGgGGk...", "......kGgGGGk...", "......kGGGGk....",
                ".......kkkk.....", "................", "................", "................");
        art(139, // fishing rod
                "................", "..............b.", ".............bk.", "............b.k.", "...........b..k.", "..........b...k.",
                ".........b....k.", "........b.....k.", ".......b......k.", "......b.......k.", ".....b........g.", "....b.........G.",
                "...b............", "..O.............", ".O..............", "................");
        art(140, // string
                "................", "................", "..........ww....", ".........w..w...", "........w...w...", ".......w...w....",
                "......w...w.....", ".....w...w......", "....w...w.......", "...w...w........", "...w..w.........", "....ww..........",
                "................", "................", "................", "................");
        art(141, // flint
                "................", "................", "......kkk.......", ".....kGGgk......", "....kGGgggk.....", "....kGGGggk.....",
                "...kGGGGGgk.....", "...kGGGGGGGk....", "...kGGGGGGGk....", "....kGGGGGGk....", ".....kGGGGk.....", "......kkkk......",
                "................", "................", "................", "................");
        art(142, // feather
                "................", "............ww..", "...........wWw..", "..........wWWw..", ".........wWWwg..", "........wWWwg...",
                ".......wWWwg....", "......wWWwg.....", ".....wWWwg......", "....wWwgg.......", "....wwg.........", "...g............",
                "..g.............", ".g..............", "................", "................");
        art(143, // paper
                "................", "...nnnnnnnnn....", "...nwwwwwwwnN...", "...nwNNNNNwwnN..", "...nwwwwwwwwwn..", "...nwNNNNNNNwn..",
                "...nwwwwwwwwwn..", "...nwNNNNNNNwn..", "...nwwwwwwwwwn..", "...nwNNNNNwwwn..", "...nwwwwwwwwwn..", "...nwwwwwwwwwn..",
                "...nnnnnnnnnnn..", "................", "................", "................");
        art(144, // book
                "................", "................", "...RRRRRRRRRR...", "..RrrrrrrrrrRw..", "..RrrYYYYrrrRw..", "..RrrrrrrrrrRw..",
                "..RrrrrrrrrrRw..", "..RrrrrrrrrrRw..", "..RrrrrrrrrrRw..", "..RrrrrrrrrrRw..", "..RrrrrrrrrrRw..", "..RRRRRRRRRRRw..",
                "...wwwwwwwwwww..", "................", "................", "................");
        art(145, // sugar
                "................", "................", "................", "................", "................", "........w.......",
                ".......wWw......", "......wWWWw.....", ".....wWWwWWw....", "....wWWWWWWWw...", "...wWwWWWWwWWw..", "...wwwwwwwwwww..",
                "................", "................", "................", "................");
        art(146, // cake (item)
                "................", "................", "................", "....r....r......", "...wwwwwwwwww...", "..wWWrWWWWrWWw..",
                "..wWWWWWWWWWWw..", "..sSSSSSSSSSSs..", "..syyyyyyyyyys..", "..sSSSSSSSSSSs..", "..syyyyyyyyyys..", "..SSSSSSSSSSSS..",
                "................", "................", "................", "................");
        art(147, // barley bread
                "................", "................", "................", "....OOOOOO......", "...OoyyyyoOO....", "..OoyYoyYoyoO...",
                ".OoyYoyYoyYoO...", ".OyyoyyoyyoyO...", ".OoyyyyyyyyyO...", "..OooooooooO....", "...OOOOOOOO.....", "................",
                "................", "................", "................", "................");
        art(148, // berry pie
                "................", "................", "................", "....OOOOOOOO....", "...OyyyyyyyyO...", "..OyPyyPyyPyyO..",
                "..OyyPyyPyyPyO..", "..OyPyyPyyPyyO..", "..OyyyyyyyyyyO..", "..OOOOOOOOOOOO..", "...OoooooooooO..", "....OOOOOOOOO...",
                "................", "................", "................", "................");
        art(149, // roseberry stew (bowl)
                "................", "................", "................", "................", "................", "..ObbbbbbbbbbO..",
                ".ObPpPpPPpPpPbO.", ".ObpPPpPpPPpPbO.", "..ObbbbbbbbbbO..", "..OobbbbbbbboO..", "...OoooooooooO..", "....OOOOOOOO....",
                "................", "................", "................", "................");
        art(150, // bowl
                "................", "................", "................", "................", "................", "..OOOOOOOOOOOO..",
                ".ObbbbbbbbbbbbO.", ".ObooooooooooobO", "..ObooooooooobO.", "..OoooooooooooO.", "...OoooooooooO..", "....OOOOOOOO....",
                "................", "................", "................", "................");
        art(151, // trapdoor
                "................", "................", "..OOOOOOOOOOOO..", "..OoboboboboO...", "..ObbbbbbbbbbO..", "..OoboboboboO...",
                "..OkkkkkkkkkkO..", "..OoboboboboO...", "..ObbbbbbbbbbO..", "..OoboboboboO...", "..OOOOOOOOOOOO..", "................",
                "................", "................", "................", "................");
        art(152, // painting
                "................", "..OOOOOOOOOOOO..", "..OccccccccccO..", "..OccccccwwccO..", "..OccccccccccO..", "..OccvvcccccccO.",
                "..OcvVVvcceeccO.", "..OvVVVVveEEecO.", "..OeeeeeeeeeeeO.", "..OEeEeEeEeEeO..", "..OOOOOOOOOOOO..", "................",
                "................", "................", "................", "................");
        art(153, // milk bucket
                "................", "................", "................", "...GGGGGGGGGG...", "..GwwwwwwwwwwG..", "..GgwwwwwwwwgG..",
                "..GgggggggggggG.", "...GggggggggG...", "...GgggggggggG..", "....GgggggggG...", "....GGGGGGGGG...", "................",
                "................", "................", "................", "................");
        art(154, // egg
                "................", "................", "................", ".......nn.......", "......nwwn......", ".....nwwwwn.....",
                ".....nwWwwn.....", "....nwWwwwwn....", "....nwwwwwwn....", "....nwwwwwNn....", ".....nwwwNn.....", "......nNNn......",
                "................", "................", "................", "................");
        art(155, // highland wheat bundle
                "................", "....y..y..y.....", "...yYy.yYyyYy...", "...yYy.yYy.Yy...", "....Yy.yYy.Y....", ".....Y..Y..Y....",
                ".....Y..Y.Y.....", "......Y.YY......", "......YYYY......", ".....OOOOOO.....", "......YYYY......", ".....Y.YY.Y.....",
                "....Y..YY..Y....", "...Y...YY...Y...", "................", "................");
        // v0.1.4 mob loot
        art(182, "................", "................", "......xxxx......", "....xxXXXXxx....", "...xXXffXXXXx...", "..xXXXfXXffXXx..",
                "..xXffXXXXXfXx..", "..xXXXXffXXXXx..", "...xXXXXXXfXx...", "....xxXXXXxxiW..", "......xxxx.iWW..", "...........WW...",
                "................", "................", "................", "................");
        art(183, "................", "................", "....ffffff......", "..ffddddddff....", ".fddddDddddddf...", ".fddDddddDddddf..",
                ".fddddddDddddf..", ".fddDddddddDddf..", "..fddddddDdddf...", "...ffddddddff....", ".....ffffff.....", "................",
                "................", "................", "................", "................");
        art(184, "................", "................", "...LL......LL...", "..LllLLLLLLllL..", "...LlllllllllL..", "...LllmllllllL..",
                "..LllllllmlllL..", "..LlllmlllllllL.", "..LllllllllmlL..", "...LlllmllllL...", "...LllllllllL...", "..LllLLLLLLllL..",
                "...LL......LL...", "................", "................", "................");
        art(185, "................", "................", "................", "........z.......", "...z............", "..........z.....",
                "......h.........", ".....hHh....z...", "....hHqHh.......", "...hHqQqHh......", "..hHqQWQqHh.....", "..hhHHqHHhh.....",
                "................", "................", "................", "................");
        art(186, "................", "..........t.....", ".........tTt....", "........tTuTt...", ".......tTuTTt...", "......tTuTTt....",
                ".....tTuTTt.....", "....tTuTTt......", "...tTTTTt.......", "..tTTTt.........", "..tTTt..........", "...tt...........",
                "................", "................", "................", "................");
        // v0.1.5 foods
        art(187, // highland porridge
                "................", "................", "................", "................", "....nnnnnnnn....", "..ObnwwnwwnwbO..",
                ".ObwnwwnwwnwwbO.", ".ObnwwPnwwnwnbO.", "..ObbbbbbbbbbO..", "..OobbbbbbbboO..", "...OoooooooooO..", "....OOOOOOOO....",
                "................", "................", "................", "................");
        art(188, // roast mutton
                "................", "................", "......OOOO......", "....OOoaaoOO....", "...OoaAAaaaoO...", "..OoaaAoaaAaoO..",
                "..OaAAoaaaaAaO..", "..OoaaaAAoaaaO..", "...OoaaaaaAoO...", "....OOoaaoOOiW..", "......OOOO.iWW..", "...........WW...",
                "................", "................", "................", "................");
        art(189, // roast beef
                "................", "................", "....AAAAAA......", "..AAOOOOOOAA....", ".AOOOoOOOOOOA...", ".AOOoOOOOoOOOA..",
                ".AOOOOOOoOOOOA..", ".AOOoOOOOOOoOOA.", "..AOOOOOOoOOOA..", "...AAOOOOOOAA...", ".....AAAAAA.....", "................",
                "................", "................", "................", "................");
        art(190, // raw poultry
                "................", "................", ".......ff.......", ".....ffpfff.....", "....fpfffpff....", "....ffffpfff....",
                "...fpffffffpf...", "...ffffpfffff...", "....fffffpff....", ".....ffffff.iW...", "......fff..iWW..", "...........WW...",
                "................", "................", "................", "................");
        art(191, // roast poultry
                "................", "................", ".......OO.......", ".....OOaaOO.....", "....OaAaaaAO....", "....OaaaAaaO....",
                "...OaAaaaaaAO...", "...OaaaAaaaaO...", "....OaaaaAaO....", ".....OaaaaO.iW...", "......OOO..iWW..", "...........WW...",
                "................", "................", "................", "................");
        art(192, // cooked trout
                "................", "................", "................", "................", "...........OO...", "..OOOOOOOOOaO...",
                ".OaAAaAaAAaOaO..", "OaAkaAaaAaAaOO..", ".OaaaaaaaaaaO.O.", "..OOOOOOOOOO..O.", "................", "................",
                "................", "................", "................", "................");
        art(193, // fried egg
                "................", "................", "................", "....wwwwww......", "..wwWWWWWWww....", ".wWWWWWWWWWWw...",
                ".wWWWWAAWWWWw...", "wWWWWAjjAWWWWw..", "wWWWWAjAAWWWWw..", ".wWWWWAAWWWWWw..", ".wWWWWWWWWWWw...", "..wwWWWWWWww....",
                "....wwwwww......", "................", "................", "................");
        // v0.1.5 Phase B
        art(196, // sulfur crystal
                "................", "................", "........j.......", ".......jAj......", "......jAAYj.....", ".....jAAAYYj....",
                "....jAAjAAYYj...", "....jAAAAAYYj...", ".....jAAAAYj....", "......jAAYj.....", ".......jYj......", "........j.......",
                "................", "................", "................", "................");
        art(197, // blank runestone
                "................", "................", ".....GGGGGG.....", "....GggggggG....", "...GggwgggggG...", "...GggggggggG...",
                "...GgggggggwG...", "...GgggggggggG..", "...GgwgggggggG..", "...GgggggggggG..", "....GggggggggG..", ".....GGGGGGGG...",
                "................", "................", "................", "................");
        art(198, // loch lung: wave rune
                "................", "................", ".....VVVVVV.....", "....VvvvvvvV....", "...VvvHvvHvvV...", "...VvHvHHvHvV...",
                "...VHvvHvvvHV...", "...VvvvvvvvvVV..", "...VvvHvvHvvvV..", "...VvHvHHvHvvV..", "....VHvvHvvvHV..", ".....VVVVVVVV...",
                "................", "................", "................", "................");
        art(199, // crag climber: peak rune
                "................", "................", ".....VVVVVV.....", "....VvvvvvvV....", "...VvvvTvvvvV...", "...VvvvTTvvvV...",
                "...VvvTvvTvvV...", "...VvTvvvvTvVV..", "...VvTvvvvvTvV..", "...VTvvvvvvvTV..", "....VvvvvvvvvV..", ".....VVVVVVVV...",
                "................", "................", "................", "................");
        art(200, // shepherd's charm: crook rune
                "................", "................", ".....VVVVVV.....", "....VvvvvvvV....", "...VvvvTTTvvV...", "...VvvTvvvTvV...",
                "...VvvvvvvTvV...", "...VvvvvvvTvVV..", "...VvvvvvvTvvV..", "...VvvvvvvTvvV..", "....VvvvvvTvvV..", ".....VVVVVVVV...",
                "................", "................", "................", "................");
        art(201, // feather fall: feather rune
                "................", "................", ".....VVVVVV.....", "....VvvvvvvV....", "...VvvvvvWWvV...", "...VvvvvWWWvV...",
                "...VvvvWWWvvV...", "...VvvWWWvvvVV..", "...VvvWWvvvvvV..", "...VvWvvvvvvvV..", "....VWvvvvvvvV..", ".....VVVVVVVV...",
                "................", "................", "................", "................");
        art(202, // wooden currach
                "................", "................", "................", "................", "................", ".O............O.",
                ".OO..........OO.", ".OoOOOOOOOOOOoO.", ".ObbbbbbbbbbbbO.", "..ObllllllllbO..", "..ObbbbbbbbbbO..", "...OOOOOOOOOO...",
                "................", "................", "................", "................");
        art(203, // reed snorkel
                "................", "...........ee...", "...........eE...", "...........eE...", "...........eE...", "...........eE...",
                "...........eE...", "...........eE...", "...........eE...", "..........eeE...", "...EEEEEEeeE....", "..eeeeeeeeE.....",
                "..EEEEEEEE......", "................", "................", "................");
        art(204, // rose-glass diving helm
                "................", "................", ".....OOOOOO.....", "....OoooooooO...", "...OooTTTTooO....", "..OoTuuuuuToO...",
                "..OoTuQuuuToO...", "..OoTuuuuuToO...", "..OoTuuuuuToO...", "..OooTTTTTooO...", "..OOoooooooOO...", "...OOOOOOOOO....",
                "................", "................", "................", "................");
        // v0.1.5 Phase C
        art(205, // parchment map
                "................", "................", "..nnnnnnnnnnnn..", "..nNccNnnneeNn..", "..nccccNneeeen..", "..ncCccNneEeen..",
                "..nccNnnneeNnn..", "..nNnnnRRnnnnn..", "..nneeenRnnccn..", "..neEeennnnccn..", "..neeeNnnncCcn..", "..nNnnnnnnnnnn..",
                "..nnnnnnnnnnnn..", "................", "................", "................");
        art(206, // book & quill
                "................", "............w...", "...........wW...", "..........wWg...", "...RRRRRRRwWgR..", "..RrrrrrrwWgrR..",
                "..RrrYYYwWgrrR..", "..RrrrrrWgrrrR..", "..RrrrrkgrrrrR..", "..RrrrrkrrrrrR..", "..RrrrrrrrrrrR..", "..RRRRRRRRRRRR..",
                "...wwwwwwwwwww..", "................", "................", "................");
        art(207, // signed journal: dark green leather, gold clasp
                "................", "................", "...EEEEEEEEEE...", "..EeeeeeeeeeEw..", "..EeeYYYYYeeEw..", "..EeeeeeeeeeEw..",
                "..EeeeeeeeeeEw..", "..EeeeeeeeeYYw..", "..EeeeeeeeeeEw..", "..EeeeeeeeeeEw..", "..EeeeeeeeeeEw..", "..EEEEEEEEEEEw..",
                "...wwwwwwwwwww..", "................", "................", "................");
        art(215, // bone
                "................", "............ww..", "...........wWWw.", "..........wWiiw.", "..........wWiw..", ".........wWiw...",
                "........wWiw....", ".......wWiw.....", "......wWiw......", ".....wWiw.......", "..wwwWiw........", ".wWWWiw.........",
                ".wWiiw..........", "..wiw...........", "...w............", "................");
        art(216, // heather dye
                "................", "......kkkk......", "......kNNk......", ".......kk.......", "......k..k......", ".....k....k.....",
                "....kvvvvvvk....", "...kvvVVVVvvk...", "...kvVVVVVVvk...", "...kVVVVVVVVk...", "...kVVVVVVVVk...", "...kVVVVVVVVk...",
                "....kVVVVVVk....", ".....kkkkkk.....", "................", "................");
        art(217, // berry dye
                "................", "......kkkk......", "......kNNk......", ".......kk.......", "......k..k......", ".....k....k.....",
                "....krrrrrrk....", "...krrRRRRrrk...", "...krRRRRRRrk...", "...kRRRRRRRRk...", "...kRRRRRRRRk...", "...kRRRRRRRRk...",
                "....kRRRRRRk....", ".....kkkkkk.....", "................", "................");
        art(218, // sulfur dye
                "................", "......kkkk......", "......kNNk......", ".......kk.......", "......k..k......", ".....k....k.....",
                "....kyyyyyyk....", "...kyyYYYYyyk...", "...kyYYYYYYyk...", "...kYYYYYYYYk...", "...kYYYYYYYYk...", "...kYYYYYYYYk...",
                "....kYYYYYYk....", ".....kkkkkk.....", "................", "................");
        art(219, // raw venison
                "................", "................", "......kkkk......", "....kkxxxXkk....", "...kxxXXxxxxk...", "..kxXXxxxxxRxk..",
                "..kxxxxxxxRxxk..", ".kxxxxRxxxxxxxk.", ".kxxxRRxxXXxxxk.", ".kxxxxxxxXxxxwk.", "..kxxxxxxxxxwWk.", "..kkxxxxxxxwWk..",
                "....kkkxxxwWk...", ".......kkkkk....", "................", "................");
        art(220, // roast venison
                "................", "................", "......kkkk......", "....kkooOOkk....", "...koOOoooook...", "..koOooooobOok..",
                "..koooooobOook..", ".kooooOooooooOk.", ".kooOOooooAooOk.", ".koooooooAAoowk.", "..kooooooooowWk.", "..kkoooooOowWk..",
                "....kkkoooowWk..", ".......kkkkk....", "................", "................");
        art(273, // skeer shard
                "................", "........V.......", ".......VvV......", "......VvQvV.....", "......VvQvV.....", ".....VvvQvvV....",
                ".....VvQQvvV....", "....VvvQvvvvV...", "....VvQvvvvvV...", "....VvvvvvvV....", ".....VvvvvV.....", "......VvvV......",
                ".......VV.......", "................", "................", "................");
        art(274, // cured flesh
                "................", "................", "......kkkkk.....", "....kkDdddDkk...", "...kDddxddddDk..", "..kDdxxdddxddk..",
                "..kddddddxdddk..", ".kDddxdddddddDk.", ".kdddddxddddddk.", ".kDdddddddxddDk.", "..kddxdddddddk..", "..kkDddddddDkk..",
                "....kkkkkkkk....", "................", "................", "................");
        art(275, // sea shard
                "................", "................", ".........hh.....", "........hHHh....", ".......hHqHh....", "......hHqqHh....",
                ".....hHqzqHh....", "....hHqzzqHh....", "....hHqqzqHh....", ".....hHqqHh.....", "......hHHh......", ".......hh.......",
                "................", "................", "................", "................");
        art(276, // iron scraps
                "................", "................", "....g...........", "...gGg.....g....", "....gG....gGg...", "...........g....",
                ".......g........", "......gGg.......", "...g...g...gg...", "..gGg.....gGGg..", "...g.......g....", "........gg......",
                ".......gGGg.....", "........g.......", "................", "................");
        art(277, // slime globule
                "................", "................", "................", ".....eeeee......", "....eEEEEEe.....", "...eEyYYYEEe....",
                "...eEYyyYEEe....", "...eEYYYyEEe....", "...eEEYYEEEe....", "....eEEEEEe.....", ".....eeeee......", "................",
                "................", "................", "................", "................");
        art(278, // spider silk
                "................", "..w.............", "...w......w.....", "....w....w......", "....ww..ww......", ".....wwww.......",
                "....wWWWWw......", "...wWWwwWWw.....", "...wWwwwwWw.....", "...wWWwwWWw.....", "....wWWWWw......", ".....wwww.......",
                "....w....w......", "...w......w.....", "..w.........w...", "................");
        art(279, // moss clump
                "................", "................", "................", "......eE.e......", "....eEeEEeEe....", "...eEEeEEEeEe...",
                "..eEeEEEeEEEe...", "..EeEEeEEEeEEe..", "..eEEEEeEEEEEe..", "...EeEEEEeEEe...", "....eEeEEeEe....", ".....eeEee......",
                "................", "................", "................", "................");
        art(280, // venom arrow
                "................", "............eE..", "...........eEe..", "..........kEe...", ".........kk.....", "........kk......",
                ".......kk.......", "......kk........", ".....kk.........", "....kk..........", "...kk...........", "..wkk...........",
                ".wWw............", ".ww.............", "................", "................");
        art(237, // marshdust
                "................", "................", "................", "................", "........a.......", "......v.vA......",
                "....vAvvaVv.....", "...vVaVvvAvv....", "..vVvAVaVvVav...", ".vVaVvvVAvvVvv..", ".kVvVaVvvaVvVk..", "..kkkkkkkkkkk...",
                "................", "................", "................", "................");
        art(239, // marshdust repeater
                "................", "................", "................", "................", "...r........r...", "...R........R...",
                "...l........l...", ".kgggggggggggggk", ".kgGGaaaaaaaGGgk", ".kgggggggggggggk", ".kGGGGGGGGGGGGGk", "..kkkkkkkkkkkkk.",
                "................", "................", "................", "................");
        art(240, // slate button
                "................", "................", "................", "................", "................", "................",
                ".....kkkkkk.....", "....kggggggk....", "....kgGGGGgk....", "....kgGGGGgk....", "....kGGGGGGk....", ".....kkkkkk.....",
                "................", "................", "................", "................");
        art(256, // wooden button
                "................", "................", "................", "................", "................", "................",
                ".....kkkkkk.....", "....kllllllk....", "....klLLLLlk....", "....klLLLLlk....", "....kLLLLLLk....", ".....kkkkkk.....",
                "................", "................", "................", "................");
        art(241, // slate pressure plate
                "................", "................", "................", "................", "................", "................",
                "................", "................", "................", "..kkkkkkkkkkkk..", ".kggggggggggggk.", ".kgGGGGGGGGGGgk.",
                ".kGGGGGGGGGGGGk.", "..kkkkkkkkkkkk..", "................", "................");
        art(257, // wooden pressure plate
                "................", "................", "................", "................", "................", "................",
                "................", "................", "................", "..kkkkkkkkkkkk..", ".kllllllllllllk.", ".klLLLLLLLLLLlk.",
                ".kLLLLLLLLLLLLk.", "..kkkkkkkkkkkk..", "................", "................");
        art(242, // heavy slate door
                "....kkkkkkkk....", "....kggggggk....", "....kgGGGGgk....", "....kgGkkGgk....", "....kgGkkGgk....", "....kgGGGGgk....",
                "....kggggggk....", "....kgGGGGgk....", "....kgGGGaak....", "....kgGGGGgk....", "....kgGkkGgk....", "....kgGkkGgk....",
                "....kgGGGGgk....", "....kggggggk....", "....kkkkkkkk....", "................");
    }

    static void art(int id, String... rows) { ART.put(id, rows); }

    /** Tool / armour template and material for an id, or null. */
    static Object[] templateFor(int id) {
        int[][] mats = {WOOD, STONE, IRON, GOLD, ROSE};
        switch (id) {
            case 103: return new Object[]{AXE, WOOD};
            case 104: return new Object[]{SHOVEL, WOOD};
            case 105: return new Object[]{SWORD, WOOD};
            case 106: return new Object[]{HOE, WOOD};
            case 107: return new Object[]{HOE, STONE};
            default: break;
        }
        if (id >= 108 && id <= 117) { String[][] t = {PICKAXE, AXE, SHOVEL, SWORD, HOE}; return new Object[]{t[(id - 108) % 5], id < 113 ? IRON : GOLD}; }
        if (id >= 118 && id <= 121) { String[][] t = {AXE, SHOVEL, SWORD, HOE}; return new Object[]{t[id - 118], ROSE}; }
        if (id >= 258 && id <= 265) { String[][] t = {HELMET, CHESTPLATE, LEGGINGS, BOOTS}; return new Object[]{t[(id - 258) % 4], id < 262 ? LEATHER : CORUNDUM}; }
        if (id >= 266 && id <= 269) { int[][] m = {WOOD, SLATE, IRON, CORUNDUM}; return new Object[]{BROADSWORD, m[id - 266]}; }
        if (id == 270) return new Object[]{HARPOON, IRON};
        if (id == 281) return new Object[]{HELMET, GOLD};   // miner's lantern helm (brass)
        if (id == 271) return new Object[]{SHIELD, WOOD};
        if (id == 272) return new Object[]{SHIELD, IRON};
        if (id >= 122 && id <= 137) {
            String[][] t = {HELMET, CHESTPLATE, LEGGINGS, BOOTS};
            int[][] m = {IRON, GOLD, ROSE, WOOL};
            return new Object[]{t[(id - 122) % 4], m[(id - 122) / 4]};
        }
        return null;
    }

    /** True when this library draws an icon for the id. */
    public static boolean has(int id) { return ART.containsKey(id) || templateFor(id) != null || MarshintineAtlasExt.icon16(id) != null; }

    /** The icon as 16x16 ARGB (row-major), or null. */
    static {   // v0.1.7 icons
        art(282, // rose pink dye
                "................", "......kkkk......", "......kNNk......", ".......kk.......", "......k..k......", ".....k....k.....", "....kppppppk....", "...kppPPPPppk...", "...kpPPPPPPpk...", "...kPPPPPPPPk...", "...kPPPPPPPPk...", "...kPPPPPPPPk...", "....kPPPPPPk....", ".....kkkkkk.....", "................", "................");
        art(283, // sea cyan dye
                "................", "......kkkk......", "......kNNk......", ".......kk.......", "......k..k......", ".....k....k.....", "....kcccccck....", "...kccCCCCcck...", "...kcCCCCCCck...", "...kCCCCCCCCk...", "...kCCCCCCCCk...", "...kCCCCCCCCk...", "....kCCCCCCk....", ".....kkkkkk.....", "................", "................");
        art(284, // firework star
                "................", "................", ".....kkkkk......", "....kGGGGGk.....", "...kGgGrGGGk....", "...kGGGGGyGk....", "...kGcGGGGGk....", "...kGGGGpGGk....", "...kGgGGGGGk....", "....kGGGvGk.....", ".....kkkkk......", "................", "................", "................", "................", "................");
        art(285, // firework rocket
                "................", "........w.......", ".......wnw......", "......krrrk.....", "......krRrk.....", "......krrrk.....", "......kwwwk.....", "......krrrk.....", "......krRrk.....", "......krrrk.....", "......kkkkk.....", ".......l........", ".......l........", ".......l........", ".......l........", "................");
        art(286, // minecart
                "................", "................", "................", "................", "................", "..gggggggggggg..", "..gGGGGGGGGGGg..", "..gG........Gg..", "..gG........Gg..", "..gGGGGGGGGGGg..", "..gggggggggggg..", "...kk......kk...", "..kGGk....kGGk..", "...kk......kk...", "................", "................");
        art(287, // chest minecart
                "................", "................", "....kkkkkkkk....", "....kllllllk....", "....kmmYYmmk....", "..ggkllllllkgg..", "..gGkkkkkkkkGg..", "..gG........Gg..", "..gG........Gg..", "..gGGGGGGGGGGg..", "..gggggggggggg..", "...kk......kk...", "..kGGk....kGGk..", "...kk......kk...", "................", "................");
        art(288, // powered rail
                "...Y........Y...", "...YllllllllY...", "...Y........Y...", "...Y...r....Y...", "...YllllllllY...", "...Y...R....Y...", "...Y........Y...", "...YllllllllY...", "...Y...r....Y...", "...Y...R....Y...", "...YllllllllY...", "...Y........Y...", "...Y...r....Y...", "...YllllllllY...", "...Y........Y...", "...Y........Y...");
        art(289, // detector rail
                "...g........g...", "...gllllllllg...", "...g........g...", "...g..GGGG..g...", "...gllGrrGllg...", "...g..GrrG..g...", "...g..GGGG..g...", "...gllllllllg...", "...g........g...", "...g........g...", "...gllllllllg...", "...g........g...", "...g........g...", "...gllllllllg...", "...g........g...", "...g........g...");
        art(290, // sticky piston
                "................", "..eeeeeeeeeeee..", "..eEEEyEEEEEEe..", "..eEEEEEEyEEEe..", "..llllllllllll..", "..gGGGGGGGGGGg..", "..gGgGGGGGGgGg..", "..gGGGGkkGGGGg..", "..gGGGGkkGGGGg..", "..gGgGGGGGGgGg..", "..gGGGGGGGGGGg..", "..gggggggggggg..", "................", "................", "................", "................");
        art(291, // dropper
                "................", "..gggggggggggg..", "..gGGGGGGGGGGg..", "..gGgGGGGGGgGg..", "..gGGGkkkkGGGg..", "..gGGkGGGGkGGg..", "..gGGkGGGGkGGg..", "..gGGkGGGGkGGg..", "..gGGGkkkkGGGg..", "..gGgGGGGGGgGg..", "..gGGGGGGGGGGg..", "..gggggggggggg..", "................", "................", "................", "................");
        art(292, // player sensor
                "................", "................", "................", "................", "................", "................", "................", "....vvvvvvvv....", "..vvVVVqqVVVvv..", "..vVVVqzzqVVVv..", "..vVVVVqqVVVVv..", "..gggggggggggg..", "..gGGGGGGGGGGg..", "..gggggggggggg..", "................", "................");
        art(293, // name tag
                "................", "..........ww....", ".........w..w...", "........w...w...", ".......nnnnnw...", "......nwwwwnn...", ".....nwwwwwwn...", "....nwwNNNwwn...", "...nwwwwwwwn....", "..nwNNNwwwn.....", "..nwwwwwwn......", "...nwwwwn.......", "....nnnn........", "................", "................", "................");
    }

    static {   // v0.1.9 icons: potions (1-6 are the brew colours), splash vials, vial, runestones, cauldron
        pal('0', 0xFFE6F0F6); pal('1', 0xFF3C59F0); pal('2', 0xFF40C0D8); pal('3', 0xFFC0D8F0); pal('4', 0xFFF0405A); pal('5', 0xFF74C04C); pal('6', 0xFFB4E6FF);
        art(294, // runestone block
                "................", "..GGGGGGGGGGGG..", "..GggggggggggG..", "..Ggg.qqqq.ggG..", "..Gg.q.qq.q.gG..", "..Gg.qq..qq.gG..", "..Gg.q.qq.q.gG..", "..Gg..q..q..gG..", "..Gg.q.qq.q.gG..", "..Gg.qq..qq.gG..", "..Gg.q.qq.q.gG..", "..Ggg.qqqq.ggG..", "..GggggggggggG..", "..GGGGGGGGGGGG..", "................", "................");
        art(295, // alchemy cauldron
                "................", "................", "..GGGGGGGGGGGG..", "..Gk22222222kG..", "..Gk22222222kG..", "..GkkkkkkkkkkG..", "..GggggggggggG..", "..GggggggggggG..", "..GggggggggggG..", "..GggggggggggG..", "...GggggggggG...", "....GGGGGGGG....", "....G......G....", "...GG......GG...", "................", "................");
        art(296, // master runestone cairn
                "................", ".....GGGGGG.....", "....GggggggG....", "...Ggg.qq.ggG...", "...Gg.q..q.gG...", "..Ggg.qqqq.ggG..", "..Ggg..qq..ggG..", "..Ggg.q..q.ggG..", "..Gggg.qq.gggG..", "..GgggggggeegG..", "...GgggggeeeG...", "...GGgggeeeGG...", "....GGGGGGGG....", "................", "................", "................");
        art(297, // master runestone loch
                "................", ".....hhhhhh.....", "....hHHHHHHh....", "...hHH.qq.HHh...", "...hH.q..q.Hh...", "..hHH.qqqq.HHh..", "..hHH..qq..HHh..", "..hHH.q..q.HHh..", "..hHHH.qq.HHHh..", "..hHHHHHHHHHHh..", "...hHHHHHHHHh...", "...hhHHHHHHhh...", "....hhhhhhhh....", "................", "................", "................");
        art(298, // jellyfish biolume
                "................", "................", ".......qq.......", "......qzzq......", ".....qzQQzq.....", "....qzQQQQzq....", "....qzQQQQzq....", "....qzzQQzzq....", ".....qzzzzq.....", "......qqqq......", "................", "................", "................", "................", "................", "................");
        art(299, // venom gland
                "................", "................", "......EEEE......", ".....EeeeeE.....", "....EeyyeeeE....", "....EeeyyeeE....", "....EeeeeeeE....", "....EeeeeyeE....", ".....EeeeeE.....", "......EeeE......", ".......EE.......", "................", "................", "................", "................", "................");
        art(300, // glass vial
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k0....0k....", "...k0......0k...", "...k0......0k...", "...k0......Wk...", "...k0......0k...", "....k0....0k....", ".....kkkkkk.....", "................", "................", "................");
        art(301, // potion
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k011110k....", "...k01111110k...", "...k01111110k...", "...k0111111Wk...", "...k01111110k...", "....k011110k....", ".....kkkkkk.....", "................", "................", "................");
        art(302, // potion
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k022220k....", "...k02222220k...", "...k02222220k...", "...k0222222Wk...", "...k02222220k...", "....k022220k....", ".....kkkkkk.....", "................", "................", "................");
        art(303, // potion
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k033330k....", "...k03333330k...", "...k03333330k...", "...k0333333Wk...", "...k03333330k...", "....k033330k....", ".....kkkkkk.....", "................", "................", "................");
        art(304, // potion
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k044440k....", "...k04444440k...", "...k04444440k...", "...k0444444Wk...", "...k04444440k...", "....k044440k....", ".....kkkkkk.....", "................", "................", "................");
        art(305, // potion
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k055550k....", "...k05555550k...", "...k05555550k...", "...k0555555Wk...", "...k05555550k...", "....k055550k....", ".....kkkkkk.....", "................", "................", "................");
        art(306, // potion
                "................", "......kkkk......", "......kssk......", ".......kk.......", "......k00k......", ".....k0000k.....", "....k066660k....", "...k06666660k...", "...k06666660k...", "...k0666666Wk...", "...k06666660k...", "....k066660k....", ".....kkkkkk.....", "................", "................", "................");
        art(307, // splash
                "................", "......kkkk......", "......kGGk......", ".......kk.......", "....W.k00k.W....", ".....k0000k.....", "....k011110k....", "..W.k011110k.W..", "...k01111110k...", "...k0111111Wk...", "...k01111110k...", "....k011110k....", ".....kkkkkk.....", "..W..........W..", "................", "................");
        art(308, // splash
                "................", "......kkkk......", "......kGGk......", ".......kk.......", "....W.k00k.W....", ".....k0000k.....", "....k022220k....", "..W.k022220k.W..", "...k02222220k...", "...k0222222Wk...", "...k02222220k...", "....k022220k....", ".....kkkkkk.....", "..W..........W..", "................", "................");
        art(309, // splash
                "................", "......kkkk......", "......kGGk......", ".......kk.......", "....W.k00k.W....", ".....k0000k.....", "....k033330k....", "..W.k033330k.W..", "...k03333330k...", "...k0333333Wk...", "...k03333330k...", "....k033330k....", ".....kkkkkk.....", "..W..........W..", "................", "................");
        art(310, // splash
                "................", "......kkkk......", "......kGGk......", ".......kk.......", "....W.k00k.W....", ".....k0000k.....", "....k044440k....", "..W.k044440k.W..", "...k04444440k...", "...k0444444Wk...", "...k04444440k...", "....k044440k....", ".....kkkkkk.....", "..W..........W..", "................", "................");
        art(311, // splash
                "................", "......kkkk......", "......kGGk......", ".......kk.......", "....W.k00k.W....", ".....k0000k.....", "....k055550k....", "..W.k055550k.W..", "...k05555550k...", "...k0555555Wk...", "...k05555550k...", "....k055550k....", ".....kkkkkk.....", "..W..........W..", "................", "................");
        art(312, // splash
                "................", "......kkkk......", "......kGGk......", ".......kk.......", "....W.k00k.W....", ".....k0000k.....", "....k066660k....", "..W.k066660k.W..", "...k06666660k...", "...k0666666Wk...", "...k06666660k...", "....k066660k....", ".....kkkkkk.....", "..W..........W..", "................", "................");
    }

    static {   // v0.1.12 music discs: vinyl rings with a coloured centre label
        pal('7', 0xFF1E1A24); pal('8', 0xFF3A3444);
        art(313, "................", ".....778877.....", "...7878888787...", "..78g787787887..", "..8g8787787888..", ".777778Vv877777.", ".78888vvvv88887.", ".8877Vvkkvv7788.", ".8877vvkkvV7788.", ".78888vvvv88887.", ".777778vV877777.", "..888787787888..", "..788787787887..", "...7878888787...", ".....778877.....", "................");
        art(314, "................", ".....778877.....", "...7878888787...", "..78g787787887..", "..8g8787787888..", ".777778Hh877777.", ".78888hhhh88887.", ".8877Hhkkhh7788.", ".8877hhkkhH7788.", ".78888hhhh88887.", ".777778hH877777.", "..888787787888..", "..788787787887..", "...7878888787...", ".....778877.....", "................");
        art(315, "................", ".....778877.....", "...7878888787...", "..78g787787887..", "..8g8787787888..", ".777778Aa877777.", ".78888aaaa88887.", ".8877Aakkaa7788.", ".8877aakkaA7788.", ".78888aaaa88887.", ".777778aA877777.", "..888787787888..", "..788787787887..", "...7878888787...", ".....778877.....", "................");
        art(316, "................", ".....778877.....", "...7878888787...", "..78g787787887..", "..8g8787787888..", ".777778Gq877777.", ".78888qqqq88887.", ".8877Gqkkqq7788.", ".8877qqkkqG7788.", ".78888qqqq88887.", ".777778qG877777.", "..888787787888..", "..788787787887..", "...7878888787...", ".....778877.....", "................");
    }

    static {   // [[Baa Added Ideas]] icons (v0.1.12)
        art(317, "................", "..GGGGGGGGGGGG..", "..GggggggggggG..", "..Ggg..qq..ggG..", "..Gg..qzzq..gG..", "..Gg.qz..zq.gG..", "..Gg........gG..", "..Gg..qzzq..gG..", "..Gg.qz..zq.gG..", "..Gg........gG..", "..Ggg......ggG..", "..GggggggggggG..", "..GGGGGGGGGGGG..", "................", "................", "................");
        art(318, "................", "................", "................", "...GG......GG...", "..GkGGGGGGGGkG..", "..Gk2222222kG...", "..GGkkkkkkkkGG..", "..GggggggggggG..", "..GggggggggggG..", "..GggggggggggG..", "...GggggggggG...", "....GGGGGGGG....", "....G......G....", "................", "................", "................");
        art(319, "................", "................", "................", "................", "..k..........k..", "..kssssssssssk..", "..ksSyyssSyssk..", "..kssssSsssssk..", "...ksSssssSsk...", "....kssssssk....", ".....kkkkkk.....", "................", "................", "................", "................", "................");
        art(320, "................", "................", "................", "................", "..k..........k..", "..knnyyNnnnyyk..", "..kNnnnbbnnNnk..", "..knnbbnnnnnnk..", "...knnnNnnbbk...", "....knnnnnNk....", ".....kkkkkk.....", "................", "................", "................", "................", "................");
        art(321, "................", "................", "................", "................", "..k..........k..", "..kSSeSSSSeSSk..", "..kSSSSySSSSSk..", "..kSeSSSSSeSSk..", "...kSSSySSSSk...", "....kSSSSSSk....", ".....kkkkkk.....", "................", "................", "................", "................", "................");
        art(322, "................", "........x.......", ".......xXx......", "......kkkkk.....", ".....kwwwwwk....", "....kwwXxwwwk...", "....kwwwwwXwk...", "....knnnnnnnk...", "....kwwxwwwwk...", "....knnnnnnnk...", ".....kwwwwwk....", "......kkkkk.....", "........k.......", ".......kkk......", "................", "................");
        art(323, "................", "..........k.....", "...lllllllkk....", "...lllll..kOk...", "..........k.....", "..........k.....", "..........k.....", "..........k.....", "..........k.....", "..........k.....", "..........k.....", "..vvvvvvvvvvvv..", "..vVVVVrVVVVVv..", "..gggggggggggg..", "................", "................");
    }

    public static int[] icon16(int id) {
        int[] decor = MarshintineAtlasExt.icon16(id);   // v0.1.13 and later items
        if (decor != null) return decor;
        String[] rows = ART.get(id);
        int[] out = new int[256];
        if (rows != null) {
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                char ch = x < rows[y].length() ? rows[y].charAt(x) : '.';
                Integer c = PAL.get(ch);
                out[y * 16 + x] = c == null ? 0 : c;
            }
            return out;
        }
        Object[] t = templateFor(id);
        if (t == null) return null;
        String[] tm = (String[]) t[0];
        int[] ramp = (int[]) t[1];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            char ch = x < tm[y].length() ? tm[y].charAt(x) : '.';
            out[y * 16 + x] = switch (ch) {
                case 'D' -> ramp[0];
                case 'M' -> ramp[1];
                case 'L' -> ramp[2];
                case 'H' -> WOOD[1];
                case 'h' -> WOOD[0];
                default -> 0;
            };
        }
        return out;
    }
}
