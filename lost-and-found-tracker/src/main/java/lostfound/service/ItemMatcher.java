package lostfound.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import lostfound.enums.ItemCategory;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * Decides which found items could belong to a lost report. It never changes any status.
 *
 * Rules, in order:
 *  1. The categories must be equal, unless either side is OTHER (then GeneralMatchStrategy is used).
 *     So an ID_CARD report never matches a WALLET, but an OTHER report can match an ID_CARD.
 *  2. The found date/time must not be before the lost date/time.
 *  3. The category's strategy must accept the pair.
 *
 * findMatches() additionally only considers a report and items that are still open
 * (REPORTED / FOUND), and returns the oldest found item first.
 */
public class ItemMatcher {
    private final Map<ItemCategory, MatchStrategy> strategies = new EnumMap<>(ItemCategory.class);
    private final MatchStrategy general = new GeneralMatchStrategy();

    public ItemMatcher() {
        for (ItemCategory category : ItemCategory.values()) {
            strategies.put(category, general);
        }
        strategies.put(ItemCategory.ID_CARD, new IdCardMatchStrategy());
        strategies.put(ItemCategory.MOBILE_DEVICE, new MobileDeviceMatchStrategy());
    }

    // Open found items that match the report, oldest first (ties broken by item id).
    public List<FoundItem> findMatches(LostReport lostReport, Collection<FoundItem> foundItems) {

        // requireNonNull() is used to avoid NullPointerException later, and to provide a more informative message.
        Objects.requireNonNull(lostReport, "lostReport");
        Objects.requireNonNull(foundItems, "foundItems");

        List<FoundItem> matches = new ArrayList<>();
        if (!lostReport.isOpen()) {
            return matches;
        }
        for (FoundItem foundItem : foundItems) {
            if (foundItem.isOpen() && isMatch(lostReport, foundItem)) {
                matches.add(foundItem);
            }
        }
        matches.sort(Comparator.comparing(FoundItem::getOccurredAt).thenComparingInt(FoundItem::getItemId));
        return matches;
    }

    // Compares the data of a pair, ignoring their statuses (so it can also validate a pair that is already MATCHED, as Tracker.fileClaim does). 
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        Objects.requireNonNull(lostReport, "lostReport");
        Objects.requireNonNull(foundItem, "foundItem");

        if (!categoriesCompatible(lostReport, foundItem)) {
            return false;
        }
        if (foundItem.getOccurredAt().isBefore(lostReport.getOccurredAt())) {
            return false; // it cannot be found before it was lost
        }
        return strategyFor(lostReport, foundItem).isMatch(lostReport, foundItem);
    }

    // Equal categories, or either side OTHER.
    public boolean categoriesCompatible(LostReport lostReport, FoundItem foundItem) {
        ItemCategory lost = lostReport.getCategory();
        ItemCategory found = foundItem.getCategory();
        
        return lost == found || lost == ItemCategory.OTHER || found == ItemCategory.OTHER;
    }

    // The strategy for a compatible pair: the shared category's strategy, or the general one if either is OTHER.
    public MatchStrategy strategyFor(LostReport lostReport, FoundItem foundItem) {
        if (!categoriesCompatible(lostReport, foundItem)) {
            throw new IllegalArgumentException("Incompatible categories: " + lostReport.getCategory() + " and " + foundItem.getCategory());
        }
        if (lostReport.getCategory() != foundItem.getCategory()) {
            return general; // one side is OTHER
        }
        return strategies.get(lostReport.getCategory());
    }
}
