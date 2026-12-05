package lostfound.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;

import org.junit.Test;

import lostfound.TestData;
import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;
import lostfound.exceptions.InvalidStatusChangeException;

/** Item is abstract, so these tests build it through LostReport and FoundItem. */
public class ItemTest {
    private static final LocalDateTime T = TestData.T0;

    private static LostReport report(ItemCategory c, String color, String desc, String loc, LocalDateTime when,
                                     ItemStatus status, String holder, String idNo, String model) throws InvalidItemDataException {
        return new LostReport(1, c, color, desc, loc, when, status, holder, idNo, model, TestData.AMA);
    }

    private static LostReport wallet() {
        return TestData.lostWallet(1, T);
    }

    // construction

    @Test
    public void validItemKeepsItsFields() {
        LostReport r = wallet();
        assertEquals(1, r.getItemId());
        assertEquals(ItemCategory.WALLET, r.getCategory());
        assertEquals("black", r.getColor());
        assertEquals("black leather wallet", r.getDescription());
        assertEquals("Library", r.getLocation());
        assertEquals(T, r.getOccurredAt());
        assertEquals(ItemStatus.REPORTED, r.getStatus());
        assertNull(r.getHolderName());
        assertNull(r.getIdNumber());
        assertNull(r.getModel());
    }

    @Test
    public void nullCategoryIsRejected() {
        assertThrows(InvalidItemDataException.class,
                () -> report(null, "", "", "Library", T, ItemStatus.REPORTED, null, null, null));
    }

    @Test
    public void blankOrNullLocationIsRejected() {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", "  ", T, ItemStatus.REPORTED, null, null, null));
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", null, T, ItemStatus.REPORTED, null, null, null));
    }

    @Test
    public void nullDateIsRejected() {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", "Library", null, ItemStatus.REPORTED, null, null, null));
    }

    @Test
    public void dateInTheFutureIsRejected() {
        LocalDateTime future = LocalDateTime.now().plusDays(1);
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", "Library", future, ItemStatus.REPORTED, null, null, null));
    }

    @Test
    public void nullStatusIsRejected() {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", "Library", T, null, null, null, null));
    }

    @Test
    public void aReportCannotBeFoundAndAFoundItemCannotBeReported() {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", "Library", T, ItemStatus.FOUND, null, null, null));
        assertThrows(InvalidItemDataException.class,
                () -> new FoundItem(2, ItemCategory.WALLET, "", "", "Library", T, ItemStatus.REPORTED, TestData.YAW));
    }

    @Test
    public void textFieldsAreTrimmedAndNullColourAndDescriptionBecomeEmpty() throws Exception {
        LostReport r = report(ItemCategory.WALLET, null, null, "  Library  ", T, ItemStatus.REPORTED, null, null, null);
        assertEquals("", r.getColor());
        assertEquals("", r.getDescription());
        assertEquals("Library", r.getLocation());
        LostReport r2 = report(ItemCategory.WALLET, "  red ", " a wallet ", "Gym", T, ItemStatus.REPORTED, null, null, null);
        assertEquals("red", r2.getColor());
        assertEquals("a wallet", r2.getDescription());
    }

    // category-specific data

    @Test
    public void idCardNeedsAnIdNumberOrAHolderName() throws Exception {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.ID_CARD, "", "", "Gym", T, ItemStatus.REPORTED, null, null, null));
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.ID_CARD, "", "", "Gym", T, ItemStatus.REPORTED, "  ", "  ", null));
        assertEquals("A1", report(ItemCategory.ID_CARD, "", "", "Gym", T, ItemStatus.REPORTED, null, "A1", null).getIdNumber());
        assertEquals("Sam", report(ItemCategory.ID_CARD, "", "", "Gym", T, ItemStatus.REPORTED, "Sam", null, null).getHolderName());
    }

    @Test
    public void idCardCannotHaveAModel() {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.ID_CARD, "", "", "Gym", T, ItemStatus.REPORTED, "Sam", "A1", "Pixel"));
    }

    @Test
    public void mobileDeviceNeedsAModelAndNoIdCardData() throws Exception {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.MOBILE_DEVICE, "", "", "Gym", T, ItemStatus.REPORTED, null, null, null));
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.MOBILE_DEVICE, "", "", "Gym", T, ItemStatus.REPORTED, "Sam", null, "Pixel"));
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.MOBILE_DEVICE, "", "", "Gym", T, ItemStatus.REPORTED, null, "A1", "Pixel"));
        assertEquals("Pixel 9", report(ItemCategory.MOBILE_DEVICE, "", "", "Gym", T, ItemStatus.REPORTED, null, null, "Pixel 9").getModel());
    }

    @Test
    public void otherCategoriesCannotCarryExtraData() {
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.WALLET, "", "", "Gym", T, ItemStatus.REPORTED, "Sam", null, null));
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.KEYS, "", "", "Gym", T, ItemStatus.REPORTED, null, "A1", null));
        assertThrows(InvalidItemDataException.class,
                () -> report(ItemCategory.BAG, "", "", "Gym", T, ItemStatus.REPORTED, null, null, "Pixel"));
    }

    @Test
    public void blankExtraDataCountsAsNull() throws Exception {
        LostReport r = report(ItemCategory.WALLET, "", "", "Gym", T, ItemStatus.REPORTED, "  ", " ", "");
        assertNull(r.getHolderName());
        assertNull(r.getIdNumber());
        assertNull(r.getModel());
    }

    // isOpen and updateStatus

    @Test
    public void isOpenIsTrueOnlyInTheStartingStatus() throws Exception {
        LostReport r = wallet();
        assertTrue(r.isOpen());
        r.updateStatus(ItemStatus.MATCHED);
        assertFalse(r.isOpen());
        FoundItem f = TestData.foundWallet(2, T);
        assertTrue(f.isOpen());
    }

    @Test
    public void walksThroughTheWholeLifeCycle() throws Exception {
        LostReport r = wallet();
        r.updateStatus(ItemStatus.MATCHED);
        r.updateStatus(ItemStatus.CLAIMED);
        r.updateStatus(ItemStatus.RELEASED);
        assertEquals(ItemStatus.RELEASED, r.getStatus());
    }

    @Test
    public void canReopenFromMatchedAndFromClaimed() throws Exception {
        LostReport r = wallet();
        r.updateStatus(ItemStatus.MATCHED);
        r.updateStatus(ItemStatus.REPORTED);
        assertEquals(ItemStatus.REPORTED, r.getStatus());
        r.updateStatus(ItemStatus.MATCHED);
        r.updateStatus(ItemStatus.CLAIMED);
        r.updateStatus(ItemStatus.REPORTED);
        assertEquals(ItemStatus.REPORTED, r.getStatus());

        FoundItem f = TestData.foundWallet(2, T);
        f.updateStatus(ItemStatus.MATCHED);
        f.updateStatus(ItemStatus.FOUND);                    // a found item reopens to FOUND, not REPORTED
        assertEquals(ItemStatus.FOUND, f.getStatus());
    }

    @Test
    public void forbiddenMovesThrowAndLeaveTheStatusAlone() throws Exception {
        LostReport r = wallet();
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.CLAIMED));
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.RELEASED));
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.REPORTED));
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.FOUND));
        assertEquals(ItemStatus.REPORTED, r.getStatus());

        r.updateStatus(ItemStatus.MATCHED);
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.RELEASED));
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.MATCHED));
        assertEquals(ItemStatus.MATCHED, r.getStatus());
    }

    @Test
    public void aReportCannotMoveToFoundAndAFoundItemCannotMoveToReported() throws Exception {
        LostReport r = wallet();
        r.updateStatus(ItemStatus.MATCHED);
        assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(ItemStatus.FOUND));
        FoundItem f = TestData.foundWallet(2, T);
        f.updateStatus(ItemStatus.MATCHED);
        assertThrows(InvalidStatusChangeException.class, () -> f.updateStatus(ItemStatus.REPORTED));
    }

    @Test
    public void releasedIsFinal() throws Exception {
        LostReport r = wallet();
        r.updateStatus(ItemStatus.MATCHED);
        r.updateStatus(ItemStatus.CLAIMED);
        r.updateStatus(ItemStatus.RELEASED);
        for (ItemStatus s : ItemStatus.values()) {
            assertThrows(InvalidStatusChangeException.class, () -> r.updateStatus(s));
        }
        assertEquals(ItemStatus.RELEASED, r.getStatus());
    }

    @Test
    public void nullStatusUpdateIsRejected() {
        assertThrows(NullPointerException.class, () -> wallet().updateStatus(null));
    }

    // matchesKeyword

    @Test
    public void keywordSearchIsCaseInsensitiveAndChecksEveryTextField() throws Exception {
        LostReport card = report(ItemCategory.ID_CARD, "Blue", "Student card", "Gym", T, ItemStatus.REPORTED, "Sam Lee", "A123", null);
        assertTrue(card.matchesKeyword("blue"));
        assertTrue(card.matchesKeyword("STUDENT"));
        assertTrue(card.matchesKeyword("gym"));
        assertTrue(card.matchesKeyword("id_card"));
        assertTrue(card.matchesKeyword("sam lee"));
        assertTrue(card.matchesKeyword("a123"));
        assertTrue(card.matchesKeyword("  gym  "));
        assertFalse(card.matchesKeyword("pixel"));

        LostReport phone = report(ItemCategory.MOBILE_DEVICE, "", "", "Gym", T, ItemStatus.REPORTED, null, null, "Pixel 9");
        assertTrue(phone.matchesKeyword("pixel"));
    }

    @Test
    public void blankOrNullKeywordMatchesNothing() {
        LostReport r = wallet();
        assertFalse(r.matchesKeyword(null));
        assertFalse(r.matchesKeyword(""));
        assertFalse(r.matchesKeyword("   "));
    }
}
