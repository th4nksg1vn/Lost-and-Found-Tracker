package lostfound.service;

import lostfound.enums.ItemCategory;
import lostfound.model.LostReport;
import lostfound.model.FoundItem;

import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;

public class ItemMatcher {
    private final Map<ItemCategory, MatchStrategy> strategies = new HashMap<>();

    public ItemMatcher() {
        strategies.put(ItemCategory.ID_CARD, new IdCardMatchStrategy());
        strategies.put(ItemCategory.MOBILE_DEVICE, new MobileDeviceMatchStrategy());
        strategies.put(ItemCategory.WALLET, new GeneralMatchStrategy());
        strategies.put(ItemCategory.KEYS, new GeneralMatchStrategy());
        strategies.put(ItemCategory.BAG, new GeneralMatchStrategy());
        strategies.put(ItemCategory.CLOTHING, new GeneralMatchStrategy());
        strategies.put(ItemCategory.OTHER, new GeneralMatchStrategy());
    }

    public List<FoundItem> findMatches(LostReport lostReport, List<FoundItem> foundItems) {
        List<FoundItem> matches = new ArrayList<>();
        for (FoundItem FI : foundItems){
            if (isMatch(lostReport, FI)){
                matches.add(FI);
            }
        }
        return matches;
    }

    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        ItemCategory category = lostReport.getCategory();
        MatchStrategy strategy = strategies.get(category);
        if (strategy == null) {
            throw new IllegalArgumentException("No matching strategy defined for category: " + category);
        }
        return strategy.isMatch(lostReport, foundItem);
    }

    public MatchStrategy strategyFor(LostReport lostReport, FoundItem foundItem){
        ItemCategory category = lostReport.getCategory();
        MatchStrategy strategy = strategies.get(category);
        if (strategy == null) {
            throw new IllegalArgumentException("No matching strategy defined for category: " + category);
        }
        return strategy;
    }
}
