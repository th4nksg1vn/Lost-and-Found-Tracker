package lostfound.service;

import lostfound.model.LostReport;
import lostfound.model.FoundItem;

public class GeneralMatchStrategy implements MatchStrategy{
    @Override 
    public boolean isMatch(LostReport lostReport, FoundItem foundItem) {
        boolean itemIdMatches = lostReport.getITEM_ID() == foundItem.getITEM_ID();
        boolean categoryMatches = lostReport.getCategory() == foundItem.getCategory();
        boolean colorMatches = lostReport.getColor().equals(foundItem.getColor());
        boolean statusMatches = lostReport.getStatus() == foundItem.getStatus(); 
         // Some part of the found description is in the lost description
        boolean descriptionMatches = lostReport.getDescription().contains(foundItem.getDescription());

        int totalMatches = 0;
        if(itemIdMatches) totalMatches++;
        if(categoryMatches) totalMatches++;
        if(colorMatches) totalMatches++;
        if(statusMatches) totalMatches++;
        if(descriptionMatches) totalMatches++;

        // The number of matches must be 2 or more for it to count
        return (totalMatches >= 2);
    }
}
