package lostfound.service;

/**
 * MatchStrategy defines how how to determine if a lost report and a found item are considered a match.
 * Different item categories may have different matching criteria, so this interface allows for flexibility in defining those criteria.
 */

import lostfound.model.LostReport;
import lostfound.model.FoundItem;

public interface MatchStrategy {
    public boolean isMatch(LostReport lostReport, FoundItem foundItem);
}
