package lostfound.service;

import lostfound.enums.SortField;
import lostfound.exceptions.*;
import lostfound.model.Claim;
// import lostfound.model.Item;
import lostfound.model.LostReport;
import lostfound.model.FoundItem;
import lostfound.storage.Storage;

import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;

public class Tracker {
    private HashMap<Integer, LostReport> lostReports; // Key: ITEM_ID, Value: LostReport
    private HashMap<Integer, FoundItem> foundItems; // Key: ITEM_ID, Value: FoundItem
    private ArrayList<Claim> claims;
    private ItemMatcher matcher;
    private Storage storage;


    Tracker() {
        lostReports = new HashMap<>();
        foundItems = new HashMap<>();
        claims = new ArrayList<>();
        matcher = new ItemMatcher();

    }
}
