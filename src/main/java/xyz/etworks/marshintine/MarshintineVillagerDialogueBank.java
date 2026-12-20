package xyz.etworks.marshintine;

public class MarshintineVillagerDialogueBank {

    public static String getGreeting(MarshintineVillagerProfessions.Profession prof, String npcName) {
        int w = HighlandWeatherEngine.weatherState;
        if (w == 2) {
            return npcName + " (" + prof.title + "): \"Aye, fierce gale sweeping off Ben Lomond! Step inside by the hearth.\"";
        }
        if (w == 1) {
            return npcName + " (" + prof.title + "): \"Soft Loch drizzle today—grand weather for the heather and barley!\"";
        }
        switch (prof) {
            case APIARIST:
                return npcName + ": \"The E_DX Rose bees are humming strong! Bring sweet roseberries if ye want amethyst.\"";
            case FISHMONGER:
                return npcName + ": \"Fresh Loch trout straight from the deep pier! Trade three for a fine Cobalt ingot.\"";
            case BLACKSMITH:
                return npcName + ": \"My forge burns hot with bog peat. Bring Cobalt or Rose Gold for tempered steel!\"";
            case SCHOLAR:
                return npcName + ": \"The ancient cairn runestones resonate with Rose Crystals. Have ye attuned a Waystone yet?\"";
            case TAVERN_KEEPER:
                return npcName + ": \"Pull up a stool! A warm Highland roast and rosehip tea will keep the chill away.\"";
            case MERCHANT:
                return npcName + ": \"I've travelled from Inverness to Balloch with rare Vitality Amulets and Infernal relics!\"";
            default:
                return npcName + " (" + prof.title + "): \"Slainte mhath, traveller! Right-click again to trade or check our quest board.\"";
        }
    }
}