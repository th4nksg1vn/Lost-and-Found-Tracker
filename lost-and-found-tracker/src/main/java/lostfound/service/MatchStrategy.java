package lostfound.service;

import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * MatchStrategy defines how to decide whether a lost report and a found item are a match.
 * Different item categories have different criteria, so each category gets its own strategy.
 *
 * ItemMatcher has already checked that the two categories are compatible and that the found 
 * date is not before the lost date, so a strategy only compares the category-specific data.
 * Strategies hold no state, so one shared instance can be reused.
 */
public interface MatchStrategy {
    boolean isMatch(LostReport lostReport, FoundItem foundItem);
}
