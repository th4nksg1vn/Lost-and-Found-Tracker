package lostfound.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import lostfound.TestData;
import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;

public class LostReportAndFoundItemTest {

    // LostReport

    @Test
    public void newReportIsReportedAndNotLinked() {
        LostReport r = TestData.lostWallet(1, TestData.T0);
        assertEquals(ItemStatus.REPORTED, r.getStatus());
        assertFalse(r.isLinked());
        assertEquals(LostReport.NO_MATCH, r.getMatchedFoundId());
        assertSame(TestData.AMA, r.getStudent());
    }

    @Test
    public void reportNeedsAStudent() {
        assertThrows(InvalidItemDataException.class, () -> new LostReport(1, ItemCategory.WALLET, "", "",
                "Library", TestData.T0, ItemStatus.REPORTED, null));
    }

    @Test
    public void reportCanBeBuiltWithExtraData() throws Exception {
        LostReport r = new LostReport(3, ItemCategory.ID_CARD, "", "card", "Gym", TestData.T0,
                ItemStatus.REPORTED, "Kofi Boateng", "20260042", null, TestData.KOFI);
        assertEquals("20260042", r.getIdNumber());
        assertEquals("Kofi Boateng", r.getHolderName());
    }

    @Test
    public void reportLinkAndUnlink() {
        LostReport r = TestData.lostWallet(1, TestData.T0);
        r.linkTo(7);
        assertTrue(r.isLinked());
        assertEquals(7, r.getMatchedFoundId());
        r.unlink();
        assertFalse(r.isLinked());
        assertEquals(LostReport.NO_MATCH, r.getMatchedFoundId());
    }

    @Test
    public void reportCannotLinkToANegativeId() {
        assertThrows(IllegalArgumentException.class, () -> TestData.lostWallet(1, TestData.T0).linkTo(-1));
    }

    @Test
    public void reportCanLinkToIdZero() {
        LostReport r = TestData.lostWallet(1, TestData.T0);
        r.linkTo(0);
        assertTrue(r.isLinked());
    }

    // FoundItem

    @Test
    public void newFoundItemIsFoundAndNotLinked() {
        FoundItem f = TestData.foundWallet(2, TestData.T0);
        assertEquals(ItemStatus.FOUND, f.getStatus());
        assertFalse(f.isLinked());
        assertEquals(FoundItem.NO_MATCH, f.getMatchedReportId());
        assertSame(TestData.YAW, f.getWorker());
    }

    @Test
    public void foundItemNeedsAWorker() {
        assertThrows(InvalidItemDataException.class, () -> new FoundItem(1, ItemCategory.WALLET, "", "",
                "Library", TestData.T0, ItemStatus.FOUND, null));
    }

    @Test
    public void foundItemCanBeBuiltWithExtraData() throws Exception {
        FoundItem f = new FoundItem(4, ItemCategory.MOBILE_DEVICE, "silver", "phone", "Desk", TestData.T0,
                ItemStatus.FOUND, null, null, "iPhone 14", TestData.YAW);
        assertEquals("iPhone 14", f.getModel());
    }

    @Test
    public void foundItemLinkAndUnlink() {
        FoundItem f = TestData.foundWallet(2, TestData.T0);
        f.linkTo(1);
        assertTrue(f.isLinked());
        assertEquals(1, f.getMatchedReportId());
        f.unlink();
        assertFalse(f.isLinked());
    }

    @Test
    public void foundItemCannotLinkToANegativeId() {
        assertThrows(IllegalArgumentException.class, () -> TestData.foundWallet(2, TestData.T0).linkTo(-5));
    }
}
