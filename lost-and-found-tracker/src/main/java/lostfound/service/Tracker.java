package lostfound.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import lostfound.enums.ClaimStatus;
import lostfound.enums.ItemStatus;
import lostfound.enums.SortField;
import lostfound.exceptions.AlreadyClaimedOrReleasedException;
import lostfound.exceptions.ClaimMismatchException;
import lostfound.exceptions.InvalidItemDataException;
import lostfound.exceptions.InvalidStatusChangeException;
import lostfound.exceptions.ItemNotFoundException;
import lostfound.exceptions.StorageException;
import lostfound.model.Claim;
import lostfound.model.FoundItem;
import lostfound.model.Item;
import lostfound.model.LostReport;
import lostfound.model.Worker;
import lostfound.storage.Storage;
// Just import everything. Next time I'll just import java.util.*. It WILL slow down compilation, but I'm tired.

/**
 * The single place where the lost reports, found items and claims are stored and changed.
 * It has no user-interface code, so a console menu, a JavaFX GUI or a test can all drive it.
 *
 * Item and claim statuses are only ever changed here, always together:
 *
 *   addLostReport / addFoundItem  report REPORTED, item FOUND
 *   runMatching: a report and an item are paired: both MATCHED
 *   fileClaim: claim PENDING; report and item CLAIMED
 *   verifyClaim: claim VERIFIED; report and item stay CLAIMED
 *   rejectClaim: claim REJECTED; report back to REPORTED, item back to FOUND, links cleared
 *   releaseClaim: claim RELEASED; report and item RELEASED
 *   removeItem: only REPORTED / FOUND / MATCHED items; a MATCHED partner is reopened
 *
 * Every method validates first and only then changes anything, so a failed call leaves the
 * tracker exactly as it was.
 */
public class Tracker {
    private final Map<Integer, LostReport> lostReports = new HashMap<>();
    private final Map<Integer, FoundItem> foundItems = new HashMap<>();
    private final List<Claim> claims = new ArrayList<>(); // submission order
    private final ItemMatcher matcher;
    private final Storage storage;
    private int nextItemId = 1; // one counter: ids are unique across both maps
    private int nextClaimId = 1;

    public Tracker(Storage storage) {
        this(storage, new ItemMatcher());
    }

    public Tracker(Storage storage, ItemMatcher matcher) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.matcher = Objects.requireNonNull(matcher, "matcher");
    }

    // # IDs

    // Reserves the next item id. Use it to build a LostReport or FoundItem, then add it.
    public int generateItemId() {
        return nextItemId++;
    }

    private int generateClaimId() {
        return nextClaimId++;
    }

    // # Adding new items

    public void addLostReport(LostReport report) throws InvalidItemDataException {
        Objects.requireNonNull(report, "report");
        checkNew(report);
        lostReports.put(report.getItemId(), report);
        nextItemId = Math.max(nextItemId, report.getItemId() + 1);
    }

    public void addFoundItem(FoundItem item) throws InvalidItemDataException {
        Objects.requireNonNull(item, "item");
        checkNew(item);
        foundItems.put(item.getItemId(), item);
        nextItemId = Math.max(nextItemId, item.getItemId() + 1);
    }

    private void checkNew(Item item) throws InvalidItemDataException {
        if (!item.isOpen()) {
            throw new InvalidItemDataException("A new " + item.getClass().getSimpleName()
                + " must start as " + (item instanceof LostReport ? "REPORTED" : "FOUND")
                + " but is " + item.getStatus()
            );
        }
        if (item instanceof LostReport ? ((LostReport) item).isLinked() : ((FoundItem) item).isLinked()) {
            throw new InvalidItemDataException("A new item cannot already be matched");
        }
        if (lostReports.containsKey(item.getItemId()) || foundItems.containsKey(item.getItemId())) {
            throw new InvalidItemDataException("Item id " + item.getItemId() + " is already in use");
        }
    }

    // # Looking up items

    // Finds a lost report or a found item by id (the ids never overlap).
    public Item findItem(int itemId) throws ItemNotFoundException {
        LostReport report = lostReports.get(itemId);
        if (report != null) {
            return report;
        }
        FoundItem found = foundItems.get(itemId);
        if (found != null) {
            return found;
        }
        throw new ItemNotFoundException("No item with id " + itemId);
    }

    public LostReport findLostReport(int reportId) throws ItemNotFoundException {
        LostReport report = lostReports.get(reportId);
        if (report == null) {
            throw new ItemNotFoundException("No lost report with id " + reportId);
        }
        return report;
    }

    public FoundItem findFoundItem(int foundId) throws ItemNotFoundException {
        FoundItem found = foundItems.get(foundId);
        if (found == null) {
            throw new ItemNotFoundException("No found item with id " + foundId);
        }
        return found;
    }

    public Claim findClaim(int claimId) throws ItemNotFoundException {
        for (Claim claim : claims) {
            if (claim.getClaimId() == claimId) {
                return claim;
            }
        }
        throw new ItemNotFoundException("No claim with id " + claimId);
    }

    // # Views (returns copies, not the internal collections, so that the UI cannot change the tracker state directly)

    public List<LostReport> getLostReports() {
        List<LostReport> list = new ArrayList<>(lostReports.values());
        list.sort(Comparator.comparingInt(LostReport::getItemId));
        return list;
    }

    public List<FoundItem> getFoundItems() {
        List<FoundItem> list = new ArrayList<>(foundItems.values());
        list.sort(Comparator.comparingInt(FoundItem::getItemId));
        return list;
    }

    public List<Item> getAllItems() {
        List<Item> list = new ArrayList<>(lostReports.values());
        list.addAll(foundItems.values());
        list.sort(Comparator.comparingInt(Item::getItemId));
        return list;
    }

    // Claims in the order they were submitted.
    public List<Claim> getClaims() {
        return Collections.unmodifiableList(new ArrayList<>(claims));
    }

    // # Removing

    /**
     * Removes a REPORTED, FOUND or MATCHED item and returns it.
     * A MATCHED item's partner is reopened (REPORTED / FOUND) and unlinked, and any rejected claims about the removed item are deleted with it.
     * A CLAIMED or RELEASED item cannot be removed: reject the claim first, or keep it as the record.
     */
    public Item removeItem(int itemId) throws ItemNotFoundException, AlreadyClaimedOrReleasedException {
        Item item = findItem(itemId);
        if (isDone(item)) {
            throw new AlreadyClaimedOrReleasedException("Item " + itemId + " is " + item.getStatus() + " and cannot be removed");
        }

        if (item instanceof LostReport) {
            LostReport report = (LostReport) item;
            if (report.isLinked()) {
                FoundItem partner = foundItems.get(report.getMatchedFoundId());
                if (partner != null) {
                    reopen(partner);
                }
            }
            lostReports.remove(itemId);
        } 
        else {
            FoundItem found = (FoundItem) item;
            if (found.isLinked()) {
                LostReport partner = lostReports.get(found.getMatchedReportId());
                if (partner != null) {
                    reopen(partner);
                }
            }
            foundItems.remove(itemId);
        }

        claims.removeIf(c -> c.getLostReport() == item || c.getFoundItem() == item);   // only REJECTED ones can exist here
        return item;
    }

    // # Searching and Sorting...
    // items (reports and found items) whose category, colour, description, location, name, ID number or model contains the keyword.
    public List<Item> search(String keyword) {
        List<Item> result = new ArrayList<>();
        for (Item item : getAllItems()) {
            if (item.matchesKeyword(keyword)) {
                result.add(item);
            }
        }
        return result;
    }

    public List<Item> sortBy(SortField field) {
        Objects.requireNonNull(field, "field");
        Comparator<Item> primary;
        switch (field) {
            case CATEGORY:
                primary = Comparator.comparing(i -> i.getCategory().name());
                break;
            case DATE:
                primary = Comparator.comparing(Item::getOccurredAt);
                break;
            case LOCATION:
                primary = Comparator.comparing(Item::getLocation, String.CASE_INSENSITIVE_ORDER);
                break;
            case COLOR:
                primary = Comparator.comparing(Item::getColor, String.CASE_INSENSITIVE_ORDER);
                break;
            default:
                primary = Comparator.comparingInt(Item::getItemId);
        }
        List<Item> list = getAllItems();
        list.sort(primary.thenComparingInt(Item::getItemId));
        return list;
    }

    // # matching

    // Open found items that would match this report, oldest first (for a "suggested matches" list).
    public List<FoundItem> findMatchesFor(int reportId) throws ItemNotFoundException {
        return findMatchesFor(findLostReport(reportId));
    }

    /**
    * This one is important!
    * 
    * Pairs open reports with open found items. Reports are handled in the order they were filed.
    * Each takes the oldest matching found item that has not been matched yet, so one found item can never be matched to two reports. 
    * A pair that was rejected before is never suggested again.
    *
    * returns the number of new pairs
    */
    public int runMatching() {
        List<LostReport> open = new ArrayList<>();
        for (LostReport report : lostReports.values()) {
            if (report.isOpen()) {
                open.add(report);
            }
        }

        open.sort(Comparator.comparingInt(LostReport::getItemId));

        int pairs = 0; // count how many new pairs were made
        for (LostReport report : open) {
            List<FoundItem> candidates = findMatchesFor(report);
            if (!candidates.isEmpty()) {
                link(report, candidates.get(0));
                pairs++;
            }
        }

        return pairs;
    }

    // helper for runMatching and findMatchesFor(reportId): returns the open found items that match this report, oldest first, excluding any that were rejected before.
    private List<FoundItem> findMatchesFor(LostReport report) {
        List<FoundItem> result = new ArrayList<>();
        for (FoundItem candidate : matcher.findMatches(report, foundItems.values())) {
            if (!wasRejected(report, candidate)) {
                result.add(candidate);
            }
        }
        return result;
    }

    // # Claims

    /**
     * A student claims a found item for one of their lost reports. The claimant is always the
     * report's student. The pair must match; if it is not paired yet it is paired now.
     *
     * throws ItemNotFoundException if the report or the found item does not exist
     * throws AlreadyClaimedOrReleasedException if either side is already CLAIMED or RELEASED
     * throws ClaimMismatchException if the pair does not match, was rejected before, or either side is paired with something else
     */
    public Claim fileClaim(int reportId, int foundId) throws ItemNotFoundException, AlreadyClaimedOrReleasedException, ClaimMismatchException {
        LostReport report = findLostReport(reportId);
        FoundItem found = findFoundItem(foundId);

        if (isDone(report) || isDone(found)) {
            throw new AlreadyClaimedOrReleasedException("Report " + reportId + " is " + report.getStatus() + " and found item " + foundId + " is " + found.getStatus());
        }
        if (!matcher.isMatch(report, found)) {
            throw new ClaimMismatchException("Report " + reportId + " and found item " + foundId + " do not match");
        }
        if (wasRejected(report, found)) {
            throw new ClaimMismatchException("A claim for report " + reportId + " and found item " + foundId + " was rejected before");
        }

        boolean alreadyPaired = report.isLinked() && report.getMatchedFoundId() == foundId && found.isLinked() && found.getMatchedReportId() == reportId;

        if (!alreadyPaired) {
            if (report.isLinked() || found.isLinked() || !report.isOpen() || !found.isOpen()) {
                throw new ClaimMismatchException("Report " + reportId + " or found item " + foundId + " is already paired with something else");
            }
            link(report, found);
        }

        setStatus(report, ItemStatus.CLAIMED);
        setStatus(found, ItemStatus.CLAIMED);

        Claim claim = new Claim(generateClaimId(), report, found, LocalDateTime.now());
        claims.add(claim);
        return claim;
    }

    // A worker confirms the claim is genuine. The items stay CLAIMED until released.
    public void verifyClaim(int claimId, Worker worker) throws ItemNotFoundException, InvalidStatusChangeException {
        findClaim(claimId).verify(worker);
    }

    // A worker turns the claim down: both items reopen and are unlinked, the claim stays as history.
    public void rejectClaim(int claimId, Worker worker) throws ItemNotFoundException, InvalidStatusChangeException {
        Claim claim = findClaim(claimId);
        claim.reject(worker);

        reopen(claim.getLostReport());
        reopen(claim.getFoundItem());
    }

    // Hands the item over. Only a VERIFIED claim can be released.
    public void releaseClaim(int claimId) throws ItemNotFoundException, AlreadyClaimedOrReleasedException, InvalidStatusChangeException {
        Claim claim = findClaim(claimId);

        if (claim.getClaimStatus() == ClaimStatus.RELEASED) {
            throw new AlreadyClaimedOrReleasedException("Claim " + claimId + " has already been released");
        }

        claim.release();
        setStatus(claim.getLostReport(), ItemStatus.RELEASED);
        setStatus(claim.getFoundItem(), ItemStatus.RELEASED);
    }

    // # Storage

    public void save() throws StorageException {
        storage.saveAll(lostReports.values(), foundItems.values(), claims);
    }

    /**
     * Replaces the tracker's contents with what is on disk.
     * A missing file means an empty start.
     * The loaded data is checked for consistency first
     * If anything is wrong a StorageException is thrown and the tracker is left exactly as it was.
     */
    public void load() throws StorageException {
        Map<Integer, LostReport> reports = new HashMap<>();
        for (LostReport report : storage.loadReports()) {
            if (reports.put(report.getItemId(), report) != null) {
                throw corrupt("duplicate lost report id " + report.getItemId());
            }
        }

        Map<Integer, FoundItem> items = new HashMap<>();
        for (FoundItem item : storage.loadFoundItems()) {
            if (items.put(item.getItemId(), item) != null || reports.containsKey(item.getItemId())) {
                throw corrupt("item id " + item.getItemId() + " is used more than once");
            }
        }
        List<Claim> loadedClaims = storage.loadClaims(reports, items);
        validate(reports, items, loadedClaims);

        // Reset the various Collections with the loaded data
        lostReports.clear();
        lostReports.putAll(reports);
        foundItems.clear();
        foundItems.putAll(items);
        claims.clear();
        claims.addAll(loadedClaims);

        // Reset the next id counters to be one more than the highest id in use
        int maxItem = 0;
        for (int id : reports.keySet()) maxItem = Math.max(maxItem, id);
        for (int id : items.keySet()) maxItem = Math.max(maxItem, id);

        int maxClaim = 0;
        for (Claim claim : loadedClaims) maxClaim = Math.max(maxClaim, claim.getClaimId());
        nextItemId = maxItem + 1;
        nextClaimId = maxClaim + 1;
    }

    // Checks that statuses, links and claims agree with each other.
    private static void validate(Map<Integer, LostReport> reports, Map<Integer, FoundItem> items, List<Claim> loadedClaims) throws StorageException {
        for (LostReport report : reports.values()) {
            boolean shouldBeLinked = report.getStatus() != ItemStatus.REPORTED;

            if (report.isLinked() != shouldBeLinked) {
                throw corrupt("lost report " + report.getItemId() + " is " + report.getStatus() + (report.isLinked() ? " but is linked" : " but is not linked"));
            }
            if (report.isLinked()) {
                FoundItem partner = items.get(report.getMatchedFoundId());
                if (partner == null || !partner.isLinked() || partner.getMatchedReportId() != report.getItemId()) {
                    throw corrupt("lost report " + report.getItemId() + " and found item "  + report.getMatchedFoundId() + " do not point at each other");
                }
                if (partner.getStatus() != report.getStatus()) {
                    throw corrupt("lost report " + report.getItemId() + " is " + report.getStatus() + " but its found item is " + partner.getStatus());
                }
            }
        }

        for (FoundItem item : items.values()) {
            boolean shouldBeLinked = item.getStatus() != ItemStatus.FOUND;
            if (item.isLinked() != shouldBeLinked) {
                throw corrupt("found item " + item.getItemId() + " is " + item.getStatus() + (item.isLinked() ? " but is linked" : " but is not linked"));
            }
            if (item.isLinked()) {
                LostReport partner = reports.get(item.getMatchedReportId());
                if (partner == null || partner.getMatchedFoundId() != item.getItemId()) {
                    throw corrupt("found item " + item.getItemId() + " and lost report " + item.getMatchedReportId() + " do not point at each other");
                }
            }
        }

        Set<Integer> claimIds = new HashSet<>();
        Set<Integer> reportsWithLiveClaim = new HashSet<>();

        for (Claim claim : loadedClaims) {
            if (!claimIds.add(claim.getClaimId())) {
                throw corrupt("duplicate claim id " + claim.getClaimId());
            }
            ClaimStatus status = claim.getClaimStatus();
            if (status == ClaimStatus.REJECTED) {
                continue;
            }
            LostReport report = claim.getLostReport();
            FoundItem item = claim.getFoundItem();

            ItemStatus expected = status == ClaimStatus.RELEASED ? ItemStatus.RELEASED : ItemStatus.CLAIMED;

            // if the claim is VERIFIED or PENDING, the items must be CLAIMED; if the claim is RELEASED, the items must be RELEASED
            if (report.getStatus() != expected || item.getStatus() != expected || report.getMatchedFoundId() != item.getItemId()) {
                throw corrupt("claim " + claim.getClaimId() + " is " + status + " but its report is "
                        + report.getStatus() + " and its item is " + item.getStatus());
            }
            if (!reportsWithLiveClaim.add(report.getItemId())) {
                throw corrupt("lost report " + report.getItemId() + " has more than one active claim");
            }
        }

        for (LostReport report : reports.values()) {
            boolean claimedOrReleased = report.getStatus() == ItemStatus.CLAIMED || report.getStatus() == ItemStatus.RELEASED;

            if (claimedOrReleased && !reportsWithLiveClaim.contains(report.getItemId())) {
                throw corrupt("lost report " + report.getItemId() + " is " + report.getStatus() + " but has no claim");
            }
        }
    }

    private static StorageException corrupt(String detail) {
        return new StorageException("Inconsistent data: " + detail);
    }

    // # General internal helpers (Had to move them around several times, now their in their own section)

    // Returns if the item is CLAIMED or RELEASED, which means it cannot be removed or reopened. 
    private static boolean isDone(Item item) {
        return item.getStatus() == ItemStatus.CLAIMED || item.getStatus() == ItemStatus.RELEASED;
    }

    // Returns true if a claim for this report and found item was rejected before. A rejected claim is history, so the pair can never be matched again.
    private boolean wasRejected(LostReport report, FoundItem found) {
        for (Claim claim : claims) {
            if (claim.getClaimStatus() == ClaimStatus.REJECTED
                    && claim.getLostReport() == report && claim.getFoundItem() == found) {
                return true;
            }
        }
        return false;
    }

    // Links a report and a found item together, and sets both to MATCHED. This is only called when the pair is known to match and neither is linked yet.
    private void link(LostReport report, FoundItem found) {
        report.linkTo(found.getItemId());
        found.linkTo(report.getItemId());
        setStatus(report, ItemStatus.MATCHED);
        setStatus(found, ItemStatus.MATCHED);
    }

    // Reopens a report or found item, setting it back to REPORTED or FOUND and unlinking it from its partner. 
    // This is only called when the item is known to be MATCHED.
    private static void reopen(LostReport report) {
        setStatus(report, ItemStatus.REPORTED);
        report.unlink();
    }

    // Reopens a report or found item, setting it back to REPORTED or FOUND and unlinking it from its partner.
    // This is only called when the item is known to be MATCHED.
    private static void reopen(FoundItem found) {
        setStatus(found, ItemStatus.FOUND);
        found.unlink();
    }

    // Item.updateStatus only fails if Tracker itself has a bug, so that is reported as an internal error.
    private static void setStatus(Item item, ItemStatus status) {
        try {
            item.updateStatus(status);
        } catch (InvalidStatusChangeException e) {
            throw new IllegalStateException("Tracker state is inconsistent: " + e.getMessage(), e);
        }
    }
}
