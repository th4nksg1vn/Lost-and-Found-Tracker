package lostfound.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import lostfound.TestData;
import lostfound.enums.ClaimStatus;
import lostfound.enums.ItemCategory;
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
import lostfound.storage.CsvStorage;

public class TrackerTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private Path dir;
    private Tracker tracker;

    private static final LocalDateTime T0 = TestData.T0;

    @Before
    public void setUp() throws Exception {
        dir = tmp.newFolder("data").toPath();
        tracker = new Tracker(new CsvStorage(dir));
    }

    //  helpers

    // Adds a wallet report and a matching wallet found item. Returns {reportId, foundId}.
    private int[] addMatchingWallets() throws Exception {
        LostReport r = TestData.lostWallet(tracker.generateItemId(), T0);
        tracker.addLostReport(r);
        FoundItem f = TestData.foundWallet(tracker.generateItemId(), T0.plusHours(1));
        tracker.addFoundItem(f);
        return new int[] {r.getItemId(), f.getItemId()};
    }

    private Claim claimedPair() throws Exception {
        int[] ids = addMatchingWallets();
        tracker.runMatching();
        return tracker.fileClaim(ids[0], ids[1]);
    }

    private Tracker trackerFromSample(String folder) throws Exception {
        Path target = tmp.newFolder().toPath();
        TestData.copySample(folder, target);
        Tracker t = new Tracker(new CsvStorage(target));
        t.load();
        return t;
    }

    //  ids and adding

    @Test
    public void itemIdsStartAtOneAndCountUp() {
        assertEquals(1, tracker.generateItemId());
        assertEquals(2, tracker.generateItemId());
        assertEquals(3, tracker.generateItemId());
    }

    @Test
    public void addedReportsAndFoundItemsCanBeFoundAgain() throws Exception {
        int[] ids = addMatchingWallets();
        assertEquals(1, tracker.getLostReports().size());
        assertEquals(1, tracker.getFoundItems().size());
        assertEquals(2, tracker.getAllItems().size());
        assertSame(tracker.findLostReport(ids[0]), tracker.findItem(ids[0]));
        assertSame(tracker.findFoundItem(ids[1]), tracker.findItem(ids[1]));
    }

    @Test
    public void idsNeverClashAcrossReportsAndFoundItems() throws Exception {
        tracker.addLostReport(TestData.lostWallet(10, T0));
        assertEquals(11, tracker.generateItemId());               // counter moved past the explicit id
        assertThrows(InvalidItemDataException.class, () -> tracker.addFoundItem(TestData.foundWallet(10, T0)));
    }

    @Test
    public void duplicateIdIsRejectedAndNothingIsAdded() throws Exception {
        tracker.addLostReport(TestData.lostWallet(1, T0));
        assertThrows(InvalidItemDataException.class, () -> tracker.addLostReport(TestData.lostWallet(1, T0)));
        assertEquals(1, tracker.getLostReports().size());
    }

    @Test
    public void onlyOpenUnlinkedItemsCanBeAdded() throws Exception {
        LostReport matched = TestData.lostWallet(1, T0);
        matched.updateStatus(ItemStatus.MATCHED);
        assertThrows(InvalidItemDataException.class, () -> tracker.addLostReport(matched));

        LostReport linked = TestData.lostWallet(2, T0);
        linked.linkTo(5);
        assertThrows(InvalidItemDataException.class, () -> tracker.addLostReport(linked));

        FoundItem foundLinked = TestData.foundWallet(3, T0);
        foundLinked.linkTo(5);
        assertThrows(InvalidItemDataException.class, () -> tracker.addFoundItem(foundLinked));
        assertTrue(tracker.getAllItems().isEmpty());
    }

    //  lookups

    @Test
    public void lookupsOfMissingIdsThrowItemNotFound() throws Exception {
        assertThrows(ItemNotFoundException.class, () -> tracker.findItem(99));
        assertThrows(ItemNotFoundException.class, () -> tracker.findLostReport(99));
        assertThrows(ItemNotFoundException.class, () -> tracker.findFoundItem(99));
        assertThrows(ItemNotFoundException.class, () -> tracker.findClaim(99));
    }

    @Test
    public void findLostReportRejectsAFoundItemId() throws Exception {
        int[] ids = addMatchingWallets();
        assertThrows(ItemNotFoundException.class, () -> tracker.findLostReport(ids[1]));
        assertThrows(ItemNotFoundException.class, () -> tracker.findFoundItem(ids[0]));
    }

    //  search and sort

    private void addMixedItems() throws Exception {
        tracker.addLostReport(TestData.lost(1, ItemCategory.WALLET, "Black", "leather wallet", "Library", T0.plusDays(2), TestData.AMA));
        tracker.addLostReport(TestData.lost(2, ItemCategory.KEYS, "red", "car keys", "Gym", T0, TestData.KOFI));
        tracker.addFoundItem(TestData.found(3, ItemCategory.BAG, "blue", "backpack", "cafeteria", T0.plusDays(1), TestData.YAW));
    }

    @Test
    public void searchFindsMatchesInAnyTextFieldIgnoringCase() throws Exception {
        addMixedItems();
        assertEquals(List.of(1), ids(tracker.search("BLACK")));
        assertEquals(List.of(2), ids(tracker.search("keys")));
        assertEquals(List.of(3), ids(tracker.search("Cafeteria")));
        assertEquals(List.of(1), ids(tracker.search("wallet")));
        assertTrue(tracker.search("unicorn").isEmpty());
        assertTrue(tracker.search("  ").isEmpty());
        assertTrue(tracker.search(null).isEmpty());
    }

    @Test
    public void sortByEveryField() throws Exception {
        addMixedItems();
        assertEquals(List.of(1, 2, 3), ids(tracker.sortBy(SortField.ITEM_ID)));
        assertEquals(List.of(3, 2, 1), ids(tracker.sortBy(SortField.CATEGORY)));   // BAG, KEYS, WALLET
        assertEquals(List.of(2, 3, 1), ids(tracker.sortBy(SortField.DATE)));
        assertEquals(List.of(3, 2, 1), ids(tracker.sortBy(SortField.LOCATION)));   // cafeteria, Gym, Library
        assertEquals(List.of(1, 3, 2), ids(tracker.sortBy(SortField.COLOR)));      // Black, blue, red
    }

    @Test
    public void sortingNeverChangesWhatTheTrackerHolds() throws Exception {
        addMixedItems();
        tracker.sortBy(SortField.DATE).clear();
        assertEquals(3, tracker.getAllItems().size());
    }

    private static List<Integer> ids(List<Item> items) {
        List<Integer> r = new ArrayList<>();
        for (Item i : items) r.add(i.getItemId());
        return r;
    }

    //  matching

    @Test
    public void runMatchingPairsAMatchingReportAndFoundItem() throws Exception {
        int[] ids = addMatchingWallets();
        assertEquals(1, tracker.runMatching());
        LostReport r = tracker.findLostReport(ids[0]);
        FoundItem f = tracker.findFoundItem(ids[1]);
        assertEquals(ItemStatus.MATCHED, r.getStatus());
        assertEquals(ItemStatus.MATCHED, f.getStatus());
        assertEquals(ids[1], r.getMatchedFoundId());
        assertEquals(ids[0], f.getMatchedReportId());
    }

    @Test
    public void runningMatchingAgainFindsNothingNew() throws Exception {
        addMatchingWallets();
        assertEquals(1, tracker.runMatching());
        assertEquals(0, tracker.runMatching());
    }

    @Test
    public void itemFoundBeforeItWasLostIsNotAMatch() throws Exception {
        tracker.addLostReport(TestData.lostWallet(1, T0));
        tracker.addFoundItem(TestData.foundWallet(2, T0.minusHours(1)));
        assertEquals(0, tracker.runMatching());
    }

    @Test
    public void differentCategoriesDoNotMatchButOtherMatchesAnything() throws Exception {
        tracker.addLostReport(TestData.lost(1, ItemCategory.WALLET, "black", "black leather wallet", "Library", T0, TestData.AMA));
        tracker.addFoundItem(TestData.found(2, ItemCategory.KEYS, "black", "black leather wallet", "Library", T0.plusHours(1), TestData.YAW));
        assertEquals(0, tracker.runMatching());

        tracker.addFoundItem(TestData.found(3, ItemCategory.OTHER, "black", "black leather wallet", "Library", T0.plusHours(1), TestData.YAW));
        assertEquals(1, tracker.runMatching());
        assertEquals(3, tracker.findLostReport(1).getMatchedFoundId());
    }

    @Test
    public void idCardsMatchByIdNumberAndMobileDevicesByModel() throws Exception {
        tracker.addLostReport(new LostReport(1, ItemCategory.ID_CARD, "", "card", "Gym", T0, ItemStatus.REPORTED, null, "A1", null, TestData.AMA));
        tracker.addFoundItem(new FoundItem(2, ItemCategory.ID_CARD, "", "something else", "Hall", T0.plusHours(1), ItemStatus.FOUND, null, "A2", null, TestData.YAW));
        tracker.addFoundItem(new FoundItem(3, ItemCategory.ID_CARD, "", "found card", "Hall", T0.plusHours(2), ItemStatus.FOUND, null, "a1", null, TestData.YAW));
        tracker.addLostReport(new LostReport(4, ItemCategory.MOBILE_DEVICE, "", "", "Gym", T0, ItemStatus.REPORTED, null, null, "Pixel 9", TestData.KOFI));
        tracker.addFoundItem(new FoundItem(5, ItemCategory.MOBILE_DEVICE, "", "", "Hall", T0.plusHours(1), ItemStatus.FOUND, null, null, "Galaxy S24", TestData.YAW));

        assertEquals(1, tracker.runMatching());
        assertEquals(3, tracker.findLostReport(1).getMatchedFoundId());     // number compared ignoring case
        assertEquals(ItemStatus.REPORTED, tracker.findLostReport(4).getStatus());   // wrong model
    }

    @Test
    public void oneFoundItemIsNeverMatchedToTwoReports() throws Exception {
        tracker.addLostReport(TestData.lostWallet(1, T0));
        tracker.addLostReport(TestData.lostWallet(2, T0.plusMinutes(5)));
        tracker.addFoundItem(TestData.foundWallet(3, T0.plusHours(1)));
        assertEquals(1, tracker.runMatching());
        assertEquals(3, tracker.findLostReport(1).getMatchedFoundId());     // oldest report is served first
        assertEquals(ItemStatus.REPORTED, tracker.findLostReport(2).getStatus());
    }

    @Test
    public void findMatchesForListsOpenMatchesOldestFirst() throws Exception {
        tracker.addLostReport(TestData.lostWallet(1, T0));
        tracker.addFoundItem(TestData.foundWallet(2, T0.plusHours(5)));
        tracker.addFoundItem(TestData.foundWallet(3, T0.plusHours(1)));
        List<FoundItem> matches = tracker.findMatchesFor(1);
        assertEquals(2, matches.size());
        assertEquals(3, matches.get(0).getItemId());
        assertEquals(2, matches.get(1).getItemId());
        assertThrows(ItemNotFoundException.class, () -> tracker.findMatchesFor(99));
    }

    //  claims

    @Test
    public void fileClaimOnAMatchedPairClaimsBothItems() throws Exception {
        int[] ids = addMatchingWallets();
        tracker.runMatching();
        Claim c = tracker.fileClaim(ids[0], ids[1]);
        assertEquals(1, c.getClaimId());
        assertEquals(ClaimStatus.PENDING, c.getClaimStatus());
        assertSame(TestData.AMA, c.getClaimMaker());
        assertEquals(ItemStatus.CLAIMED, tracker.findLostReport(ids[0]).getStatus());
        assertEquals(ItemStatus.CLAIMED, tracker.findFoundItem(ids[1]).getStatus());
        assertSame(c, tracker.findClaim(1));
        assertEquals(1, tracker.getClaims().size());
    }

    @Test
    public void fileClaimPairsAMatchingPairThatWasNotMatchedYet() throws Exception {
        int[] ids = addMatchingWallets();
        Claim c = tracker.fileClaim(ids[0], ids[1]);
        assertEquals(ClaimStatus.PENDING, c.getClaimStatus());
        assertEquals(ids[1], tracker.findLostReport(ids[0]).getMatchedFoundId());
    }

    @Test
    public void claimIdsCountUp() throws Exception {
        tracker.addLostReport(TestData.lostWallet(1, T0));
        tracker.addFoundItem(TestData.foundWallet(2, T0.plusHours(1)));
        tracker.addLostReport(TestData.lost(3, ItemCategory.KEYS, "", "car keys", "Gym", T0, TestData.KOFI));
        tracker.addFoundItem(TestData.found(4, ItemCategory.KEYS, "", "keys", "Gym", T0.plusHours(1), TestData.YAW));
        assertEquals(1, tracker.fileClaim(1, 2).getClaimId());
        assertEquals(2, tracker.fileClaim(3, 4).getClaimId());
    }

    @Test
    public void fileClaimForPairThatDoesNotMatchIsRefusedAndChangesNothing() throws Exception {
        tracker.addLostReport(TestData.lostWallet(1, T0));
        tracker.addFoundItem(TestData.found(2, ItemCategory.KEYS, "", "keys", "Gym", T0.plusHours(1), TestData.YAW));
        assertThrows(ClaimMismatchException.class, () -> tracker.fileClaim(1, 2));
        assertEquals(ItemStatus.REPORTED, tracker.findLostReport(1).getStatus());
        assertEquals(ItemStatus.FOUND, tracker.findFoundItem(2).getStatus());
        assertTrue(tracker.getClaims().isEmpty());
    }

    @Test
    public void fileClaimWithUnknownIdsThrowsItemNotFound() throws Exception {
        int[] ids = addMatchingWallets();
        assertThrows(ItemNotFoundException.class, () -> tracker.fileClaim(99, ids[1]));
        assertThrows(ItemNotFoundException.class, () -> tracker.fileClaim(ids[0], 99));
        assertThrows(ItemNotFoundException.class, () -> tracker.fileClaim(ids[1], ids[0]));   // ids swapped
    }

    @Test
    public void anItemCannotBeClaimedTwice() throws Exception {
        Claim first = claimedPair();
        assertThrows(AlreadyClaimedOrReleasedException.class,
                () -> tracker.fileClaim(first.getLostReport().getItemId(), first.getFoundItem().getItemId()));
        assertEquals(1, tracker.getClaims().size());
    }

    @Test
    public void aReportPairedWithAnotherItemCannotBeClaimedAgainstAThirdOne() throws Exception {
        int[] ids = addMatchingWallets();
        tracker.runMatching();                                              // report <-> found 2
        FoundItem other = TestData.foundWallet(tracker.generateItemId(), T0.plusHours(2));
        tracker.addFoundItem(other);
        assertThrows(ClaimMismatchException.class, () -> tracker.fileClaim(ids[0], other.getItemId()));
        assertEquals(ItemStatus.MATCHED, tracker.findLostReport(ids[0]).getStatus());
        assertEquals(ItemStatus.FOUND, other.getStatus());
    }

    @Test
    public void verifyThenReleaseHandsTheItemOver() throws Exception {
        Claim c = claimedPair();
        tracker.verifyClaim(c.getClaimId(), TestData.YAW);
        assertEquals(ClaimStatus.VERIFIED, c.getClaimStatus());
        assertSame(TestData.YAW, c.getVerifyingWorker());
        assertEquals(ItemStatus.CLAIMED, c.getLostReport().getStatus());    // verify does not release

        tracker.releaseClaim(c.getClaimId());
        assertEquals(ClaimStatus.RELEASED, c.getClaimStatus());
        assertEquals(ItemStatus.RELEASED, c.getLostReport().getStatus());
        assertEquals(ItemStatus.RELEASED, c.getFoundItem().getStatus());
    }

    @Test
    public void releasingBeforeVerifyingIsRefusedAndChangesNothing() throws Exception {
        Claim c = claimedPair();
        assertThrows(InvalidStatusChangeException.class, () -> tracker.releaseClaim(c.getClaimId()));
        assertEquals(ClaimStatus.PENDING, c.getClaimStatus());
        assertEquals(ItemStatus.CLAIMED, c.getLostReport().getStatus());
        assertEquals(ItemStatus.CLAIMED, c.getFoundItem().getStatus());
    }

    @Test
    public void releasingTwiceIsRefused() throws Exception {
        Claim c = claimedPair();
        tracker.verifyClaim(c.getClaimId(), TestData.YAW);
        tracker.releaseClaim(c.getClaimId());
        assertThrows(AlreadyClaimedOrReleasedException.class, () -> tracker.releaseClaim(c.getClaimId()));
    }

    @Test
    public void claimOperationsOnUnknownClaimThrowItemNotFound() {
        assertThrows(ItemNotFoundException.class, () -> tracker.verifyClaim(5, TestData.YAW));
        assertThrows(ItemNotFoundException.class, () -> tracker.rejectClaim(5, TestData.YAW));
        assertThrows(ItemNotFoundException.class, () -> tracker.releaseClaim(5));
    }

    @Test
    public void verifyWithoutAWorkerIsRefused() throws Exception {
        Claim c = claimedPair();
        assertThrows(IllegalArgumentException.class, () -> tracker.verifyClaim(c.getClaimId(), null));
        assertEquals(ClaimStatus.PENDING, c.getClaimStatus());
    }

    @Test
    public void rejectingReopensAndUnlinksBothItems() throws Exception {
        Claim c = claimedPair();
        tracker.rejectClaim(c.getClaimId(), TestData.ABENA);
        assertEquals(ClaimStatus.REJECTED, c.getClaimStatus());
        LostReport r = c.getLostReport();
        FoundItem f = c.getFoundItem();
        assertEquals(ItemStatus.REPORTED, r.getStatus());
        assertEquals(ItemStatus.FOUND, f.getStatus());
        assertFalse(r.isLinked());
        assertFalse(f.isLinked());
    }

    @Test
    public void aRejectedPairIsNeverSuggestedOrClaimedAgain() throws Exception {
        Claim c = claimedPair();
        int reportId = c.getLostReport().getItemId();
        int foundId = c.getFoundItem().getItemId();
        tracker.rejectClaim(c.getClaimId(), TestData.ABENA);

        assertEquals(0, tracker.runMatching());
        assertTrue(tracker.findMatchesFor(reportId).isEmpty());
        assertThrows(ClaimMismatchException.class, () -> tracker.fileClaim(reportId, foundId));
        assertEquals(1, tracker.getClaims().size());
    }

    @Test
    public void aRejectedItemCanStillBeMatchedWithADifferentItem() throws Exception {
        Claim c = claimedPair();
        int reportId = c.getLostReport().getItemId();
        tracker.rejectClaim(c.getClaimId(), TestData.ABENA);
        FoundItem another = TestData.foundWallet(tracker.generateItemId(), T0.plusHours(3));
        tracker.addFoundItem(another);
        assertEquals(1, tracker.runMatching());
        assertEquals(another.getItemId(), tracker.findLostReport(reportId).getMatchedFoundId());
    }

    @Test
    public void rejectingTwiceIsRefused() throws Exception {
        Claim c = claimedPair();
        tracker.rejectClaim(c.getClaimId(), TestData.ABENA);
        assertThrows(InvalidStatusChangeException.class, () -> tracker.rejectClaim(c.getClaimId(), TestData.ABENA));
    }

    //  removing

    @Test
    public void anOpenItemCanBeRemoved() throws Exception {
        int[] ids = addMatchingWallets();
        Item removed = tracker.removeItem(ids[0]);
        assertEquals(ids[0], removed.getItemId());
        assertThrows(ItemNotFoundException.class, () -> tracker.findItem(ids[0]));
        assertEquals(1, tracker.getAllItems().size());
    }

    @Test
    public void removingAMatchedItemReopensItsPartner() throws Exception {
        int[] ids = addMatchingWallets();
        tracker.runMatching();
        tracker.removeItem(ids[0]);
        FoundItem partner = tracker.findFoundItem(ids[1]);
        assertEquals(ItemStatus.FOUND, partner.getStatus());
        assertFalse(partner.isLinked());

        // and the same from the other side
        LostReport r2 = TestData.lostWallet(tracker.generateItemId(), T0);
        tracker.addLostReport(r2);
        tracker.runMatching();
        tracker.removeItem(partner.getItemId());
        assertEquals(ItemStatus.REPORTED, r2.getStatus());
        assertFalse(r2.isLinked());
    }

    @Test
    public void claimedAndReleasedItemsCannotBeRemoved() throws Exception {
        Claim c = claimedPair();
        int reportId = c.getLostReport().getItemId();
        int foundId = c.getFoundItem().getItemId();
        assertThrows(AlreadyClaimedOrReleasedException.class, () -> tracker.removeItem(reportId));
        assertThrows(AlreadyClaimedOrReleasedException.class, () -> tracker.removeItem(foundId));

        tracker.verifyClaim(c.getClaimId(), TestData.YAW);
        tracker.releaseClaim(c.getClaimId());
        assertThrows(AlreadyClaimedOrReleasedException.class, () -> tracker.removeItem(reportId));
        assertEquals(2, tracker.getAllItems().size());                       // nothing was removed
    }

    @Test
    public void removingAnUnknownIdThrowsItemNotFound() {
        assertThrows(ItemNotFoundException.class, () -> tracker.removeItem(42));
    }

    @Test
    public void removingAnItemDeletesItsRejectedClaims() throws Exception {
        Claim c = claimedPair();
        tracker.rejectClaim(c.getClaimId(), TestData.ABENA);
        tracker.removeItem(c.getLostReport().getItemId());
        assertTrue(tracker.getClaims().isEmpty());
    }

    //  save and load

    @Test
    public void loadingFromAnEmptyFolderGivesAnEmptyTracker() throws Exception {
        tracker.load();
        assertTrue(tracker.getAllItems().isEmpty());
        assertTrue(tracker.getClaims().isEmpty());
        assertEquals(1, tracker.generateItemId());
    }

    @Test
    public void saveThenLoadRestoresEverythingIncludingClaimStates() throws Exception {
        Claim c = claimedPair();
        tracker.verifyClaim(c.getClaimId(), TestData.YAW);
        tracker.addLostReport(TestData.lost(tracker.generateItemId(), ItemCategory.KEYS, "", "keys", "Gym", T0, TestData.KOFI));
        tracker.save();

        Tracker again = new Tracker(new CsvStorage(dir));
        again.load();
        assertEquals(2, again.getLostReports().size());
        assertEquals(1, again.getFoundItems().size());
        assertEquals(1, again.getClaims().size());
        Claim c2 = again.findClaim(c.getClaimId());
        assertEquals(ClaimStatus.VERIFIED, c2.getClaimStatus());
        assertEquals("Yaw Darko", c2.getVerifyingWorker().getName());
        assertEquals(ItemStatus.CLAIMED, c2.getLostReport().getStatus());
        assertEquals(c2.getFoundItem().getItemId(), c2.getLostReport().getMatchedFoundId());
    }

    @Test
    public void countersContinueAfterALoad() throws Exception {
        Claim c = claimedPair();
        tracker.save();
        Tracker again = new Tracker(new CsvStorage(dir));
        again.load();
        assertEquals(3, again.generateItemId());                             // items 1 and 2 exist
        again.addLostReport(TestData.lostWallet(3, T0));
        again.addFoundItem(TestData.foundWallet(4, T0.plusHours(1)));
        Claim next = again.fileClaim(3, 4);
        assertEquals(c.getClaimId() + 1, next.getClaimId());
    }

    @Test
    public void loadReplacesWhatWasInTheTracker() throws Exception {
        addMatchingWallets();
        tracker.save();
        tracker.addLostReport(TestData.lost(tracker.generateItemId(), ItemCategory.KEYS, "", "keys", "Gym", T0, TestData.KOFI));
        assertEquals(3, tracker.getAllItems().size());
        tracker.load();
        assertEquals(2, tracker.getAllItems().size());
    }

    //  the sample data

    @Test
    public void sampleDataLoads() throws Exception {
        Tracker t = trackerFromSample("valid");
        assertEquals(5, t.getLostReports().size());
        assertEquals(5, t.getFoundItems().size());
        assertEquals(3, t.getClaims().size());
        assertEquals(ItemStatus.MATCHED, t.findLostReport(3).getStatus());
        assertEquals(ItemStatus.CLAIMED, t.findFoundItem(7).getStatus());
        assertEquals(ItemStatus.RELEASED, t.findLostReport(5).getStatus());
        assertEquals(11, t.generateItemId());
        assertNotNull(t.findClaim(3));
    }

    @Test
    public void sampleDataMatchingSkipsTheRejectedPair() throws Exception {
        Tracker t = trackerFromSample("valid");
        // report 2 and found item 10 are the same ID card; report 1 and found item 9 look alike but were rejected
        assertEquals(1, t.runMatching());
        assertEquals(10, t.findLostReport(2).getMatchedFoundId());
        assertEquals(ItemStatus.REPORTED, t.findLostReport(1).getStatus());
        assertEquals(ItemStatus.FOUND, t.findFoundItem(9).getStatus());
    }

    @Test
    public void sampleDataWorkflowCanContinue() throws Exception {
        Tracker t = trackerFromSample("valid");
        t.verifyClaim(1, TestData.ABENA);
        t.releaseClaim(1);
        assertEquals(ItemStatus.RELEASED, t.findLostReport(4).getStatus());
        assertThrows(AlreadyClaimedOrReleasedException.class, () -> t.removeItem(5));
        assertThrows(ClaimMismatchException.class, () -> t.fileClaim(1, 9));    // rejected earlier
        Claim next = t.fileClaim(2, 10);
        assertEquals(4, next.getClaimId());
    }

    @Test
    public void emptySampleLoadsAsEmpty() throws Exception {
        Tracker t = trackerFromSample("empty");
        assertTrue(t.getAllItems().isEmpty());
    }

    @Test
    public void everyCorruptSampleIsRejectedAndLeavesTheTrackerUnchanged() throws Exception {
        String[] corrupt = {"corrupt-column-count", "corrupt-bad-category", "corrupt-bad-date", "corrupt-bad-status",
                "corrupt-dangling-claim", "corrupt-inconsistent-link", "corrupt-duplicate-id", "corrupt-claim-status-mismatch"};
        for (String folder : corrupt) {
            Path target = tmp.newFolder().toPath();
            TestData.copySample(folder, target);
            Tracker t = new Tracker(new CsvStorage(target));
            LostReport mine = TestData.lostWallet(t.generateItemId(), T0);
            t.addLostReport(mine);

            assertThrows(folder, StorageException.class, t::load);
            assertEquals(folder, 1, t.getAllItems().size());                // still just the item we added
            assertSame(folder, mine, t.findLostReport(mine.getItemId()));
            assertTrue(folder, t.getClaims().isEmpty());
        }
    }
}
