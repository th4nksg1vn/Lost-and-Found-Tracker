package lostfound.service;

import lostfound.model.LostReport;
import lostfound.model.FoundItem;

public class MobileDeviceMatchStrategy implements MatchStrategy {
    @Override
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        boolean modelNotNull = lostReport.getModel() != null && foundItem.getModel() != null;
        
        if(!(new GeneralMatchStrategy()).isMatch(lostReport, foundItem)) {
            // If it does not match in general, it cannot match in mobile device specific criteria
            return false;
        }

        if(modelNotNull) {
            if(lostReport.getModel().equalsIgnoreCase(foundItem.getModel())) { // If models match, we can consider it a match
                return true;
            }
        }
        return false; //If the models don't match, it's not a match

    }
}
