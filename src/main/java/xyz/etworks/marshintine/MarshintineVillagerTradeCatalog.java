package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineVillagerTradeCatalog {

    public static class TradeOffer {
        public final MarshintineVillagerProfessions.Profession profession;
        public final int buyItemId;
        public final int buyCount;
        public final int sellItemId;
        public final int sellCount;
        public final String label;

        public TradeOffer(MarshintineVillagerProfessions.Profession prof, int buyId, int buyCnt, int sellId, int sellCnt, String label) {
            this.profession = prof;
            this.buyItemId = buyId;
            this.buyCount = buyCnt;
            this.sellItemId = sellId;
            this.sellCount = sellCnt;
            this.label = label;
        }
    }

    public static final List<TradeOffer> OFFERS = new ArrayList<>();

    static {
        reg(MarshintineVillagerProfessions.Profession.CROFTER,       100, 6, 87, 1, "6x Heather Barley -> 1x Rose Gold Ingot");
        reg(MarshintineVillagerProfessions.Profession.CROFTER,       87,  1, 24, 4, "1x Rose Gold -> 4x Highland Apples");
        reg(MarshintineVillagerProfessions.Profession.APIARIST,      102, 6, 86, 1, "6x Sweet Roseberries -> 1x Highland Amethyst");
        reg(MarshintineVillagerProfessions.Profession.APIARIST,      87,  1, 79, 1, "1x Rose Gold -> 1x Apiary Scoop/Shears");
        reg(MarshintineVillagerProfessions.Profession.FISHMONGER,    46,  3, 85, 1, "3x Fresh Loch Trout -> 1x Cobalt Ingot");
        reg(MarshintineVillagerProfessions.Profession.FISHMONGER,    85,  1, 77, 1, "1x Cobalt Ingot -> 1x Loch Water Bucket");
        reg(MarshintineVillagerProfessions.Profession.BLACKSMITH,    85,  2, 89, 1, "2x Cobalt Ingots -> 1x Vein Hammer Pick");
        reg(MarshintineVillagerProfessions.Profession.BLACKSMITH,    87,  2, 91, 1, "2x Rose Gold -> 1x Rose-Gold Cleaver");
        reg(MarshintineVillagerProfessions.Profession.HERBALIST,     94,  4, 40, 4, "4x Lush Cave Moss -> 4x Tea Paper");
        reg(MarshintineVillagerProfessions.Profession.HERBALIST,     86,  1, 95, 4, "1x Amethyst -> 4x Glowing Cave Lichen");
        reg(MarshintineVillagerProfessions.Profession.TAVERN_KEEPER, 47,  2, 87, 1, "2x Golden Highland Roasts -> 1x Rose Gold");
        reg(MarshintineVillagerProfessions.Profession.TAVERN_KEEPER, 87,  1, 82, 2, "1x Rose Gold -> 2x Highland Lanterns");
        reg(MarshintineVillagerProfessions.Profession.SCHOLAR,       86,  3, 7,  1, "3x Highland Amethyst -> 1x Rose Crystal");
        reg(MarshintineVillagerProfessions.Profession.SCHOLAR,       87,  2, 78, 1, "2x Rose Gold -> 1x Explorer Compass");
        reg(MarshintineVillagerProfessions.Profession.MERCHANT,      87,  3, 93, 1, "3x Rose Gold -> 1x Vitality Amulet");
        reg(MarshintineVillagerProfessions.Profession.MERCHANT,      86,  4, 92, 1, "4x Highland Amethyst -> 1x Infernal Loot Bag");
    }

    private static void reg(MarshintineVillagerProfessions.Profession p, int bId, int bCnt, int sId, int sCnt, String lbl) {
        OFFERS.add(new TradeOffer(p, bId, bCnt, sId, sCnt, lbl));
    }

    public static List<TradeOffer> getOffersFor(MarshintineVillagerProfessions.Profession prof) {
        List<TradeOffer> res = new ArrayList<>();
        for (TradeOffer o : OFFERS) {
            if (o.profession == prof) res.add(o);
        }
        return res;
    }
}