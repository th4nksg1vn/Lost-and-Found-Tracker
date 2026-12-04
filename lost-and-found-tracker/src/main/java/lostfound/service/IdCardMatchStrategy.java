package lostfound.service;

import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * For two ID cards:
 *  - if both have an ID number, the numbers decide (equal = match, different = NOT a match,
 *    even if the holder names are the same)
 *  - otherwise, if both have a holder name, the names decide (ignoring case)
 *  - otherwise there is nothing to compare, so no match
 *
 * The description and colour are ignored: an ID card is identified by who it belongs to.
 */
public class IdCardMatchStrategy implements MatchStrategy {
    @Override
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        String lostNumber = lostReport.getIdNumber();
        String foundNumber = foundItem.getIdNumber();

        if (lostNumber != null && foundNumber != null) {
            return lostNumber.equalsIgnoreCase(foundNumber);
        }

        String lostName = lostReport.getHolderName();
        String foundName = foundItem.getHolderName();
        
        if (lostName != null && foundName != null) {
            return lostName.equalsIgnoreCase(foundName);
        }

        return false;
    }
}
