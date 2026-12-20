package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineVillagerProfessions {

    public enum Profession {
        CROFTER("Highland Crofter",     0.38f, 0.68f, 0.36f, 1),
        APIARIST("Heather Apiarist",    0.96f, 0.78f, 0.24f, 102),
        FISHMONGER("Loch Fishmonger",   0.28f, 0.62f, 0.88f, 46),
        BLACKSMITH("Cairn Blacksmith",  0.34f, 0.36f, 0.42f, 85),
        HERBALIST("Glen Herbalist",     0.58f, 0.82f, 0.48f, 100),
        TAVERN_KEEPER("Tavern Keeper",  0.76f, 0.44f, 0.28f, 47),
        SCHOLAR("Runestone Scholar",    0.72f, 0.42f, 0.94f, 86),
        MERCHANT("Wandering Merchant",  0.96f, 0.45f, 0.71f, 87);

        public final String title;
        public final float r, g, b;
        public final int workstationBlockId;

        Profession(String title, float r, float g, float b, int workstationBlockId) {
            this.title = title;
            this.r = r; this.g = g; this.b = b;
            this.workstationBlockId = workstationBlockId;
        }
    }

    public static Profession byIndex(int idx) {
        Profession[] vals = Profession.values();
        return vals[Math.floorMod(idx, vals.length)];
    }
}