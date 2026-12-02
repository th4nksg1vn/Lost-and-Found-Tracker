package lostfound.service;

import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * For two mobile devices: the models must be equal (ignoring case), and the colours must be
 * compatible (equal, or at least one side left blank). The description is ignored.
 */
public class MobileDeviceMatchStrategy implements MatchStrategy {
    @Override
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        String lostModel = lostReport.getModel();
        String foundModel = foundItem.getModel();
        if (lostModel == null || foundModel == null) {
            return false;
        }
        return lostModel.equalsIgnoreCase(foundModel)
                && GeneralMatchStrategy.colourCompatible(lostReport.getColor(), foundItem.getColor());
    }
}
