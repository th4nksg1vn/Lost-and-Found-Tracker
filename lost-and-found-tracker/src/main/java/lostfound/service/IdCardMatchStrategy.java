package lostfound.service;

import lostfound.model.LostReport;
import lostfound.model.FoundItem;

public class IdCardMatchStrategy implements MatchStrategy {
    @Override
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        boolean idCardNumberNotNull = lostReport.getIdCardNumber() != null && foundItem.getIdCardNumber() != null;
        boolean holderNameNotNull = lostReport.getHolderName() != null && foundItem.getHolderName() != null;

        if(!(new GeneralMatchStrategy()).isMatch(lostReport, foundItem)) {
            // If it does not match in general, it cannot match in ID card specific criteria
            return false;
        }

        if (idCardNumberNotNull) {
            if(lostReport.getIdCardNumber().equals(foundItem.getIdCardNumber())){ // If ID card numbers match, we can consider it a match
                return true;
            }
            else if(holderNameNotNull) {
                if(lostReport.getHolderName().equalsIgnoreCase(foundItem.getHolderName())){ // If holder names match, we can consider it a match
                    return true;
                }
            }
        }
        return false; // If neither ID card numbers nor holder names match, it's not a match
    }
}
