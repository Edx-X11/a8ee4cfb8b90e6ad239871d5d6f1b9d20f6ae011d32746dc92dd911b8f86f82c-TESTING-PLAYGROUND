package xyz.etworks.marshintine;

import java.util.List;

public class MarshintineVillagerInteractionRouter {

    private static int lastPreviewedVillagerId = -1;

    public static String tryInteractNearestVillager(double px, double py, double pz, BetaMenuSystem menu, int selectedSlot, boolean sneaking) {
        if (menu == null) return null;

        MarshintineVillagerEntity.Villager target = null;
        double bestSq = 4.4 * 4.4;
        for (MarshintineVillagerEntity.Villager v : MarshintineVillagerEntity.VILLAGERS) {
            double dx = v.x - px, dy = (v.y + 1.0) - (py + 1.5), dz = v.z - pz;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestSq) { bestSq = dSq; target = v; }
        }
        if (target == null) return null;

        // 1. Shift+Right-Click checks/completes active Highland Quest Contract
        if (sneaking) {
            MarshintineVillagerVoiceSynth.playGreetingChime(target.profession);
            String qMsg = MarshintineVillagerQuestBoard.tryTurnInOrInspect(menu);
            MarshintineVillagerPersistence.save();
            return qMsg;
        }

        // 2. Check if player is gifting a Cherry Blossom (97), Apple (24), or Golden Roast (47)
        String giftMsg = MarshintineVillagerGiftAndSocial.tryGiftItemToVillager(target, menu, selectedSlot);
        if (giftMsg != null) {
            MarshintineVillagerVoiceSynth.playTradeCompleteChime();
            MarshintineVillagerPersistence.save();
            return giftMsg;
        }

        // 3. Check Profession Trade Offers
        List<MarshintineVillagerTradeCatalog.TradeOffer> offers = MarshintineVillagerTradeCatalog.getOffersFor(target.profession);
        if (offers.isEmpty()) {
            MarshintineVillagerVoiceSynth.playGreetingChime(target.profession);
            return MarshintineVillagerDialogueBank.getGreeting(target.profession, target.name);
        }

        MarshintineVillagerTradeCatalog.TradeOffer offer = offers.get(target.tradeOfferCycle % offers.size());
        int reqCount = MarshintineVillagerReputation.getAdjustedBuyCount(offer.buyCount);

        // See if player has the required buy items in inventory
        int buySlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            if ((menu.invIds[i] & 0xFFFF) == offer.buyItemId && menu.invCounts[i] >= reqCount) {
                buySlot = i;
                break;
            }
        }

        if (buySlot != -1 && lastPreviewedVillagerId == target.id) {
            // Execute trade!
            menu.invCounts[buySlot] -= reqCount;
            if (menu.invCounts[buySlot] <= 0) { menu.invIds[buySlot] = 0; menu.invCounts[buySlot] = 0; }
            menu.addItem((byte) offer.sellItemId, offer.sellCount);

            MarshintineVillagerReputation.tradesCompleted++;
            MarshintineVillagerReputation.addRenown(4);
            target.tradeOfferCycle++;
            lastPreviewedVillagerId = -1;
            MarshintineVillagerVoiceSynth.playTradeCompleteChime();
            MarshintineVillagerPersistence.save();
            return "[TRADE COMPLETE] " + target.name.toUpperCase() + ": " + offer.label + " (+4 RENOWN)!";
        } else {
            lastPreviewedVillagerId = target.id;
            MarshintineVillagerVoiceSynth.playGreetingChime(target.profession);
            return MarshintineVillagerDialogueBank.getGreeting(target.profession, target.name)
                 + " | OFFER (COST " + reqCount + "): " + offer.label + " [RIGHT-CLICK AGAIN TO TRADE]";
        }
    }
}