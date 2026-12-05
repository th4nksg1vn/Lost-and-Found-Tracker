package lostfound.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.time.LocalDateTime;

import org.junit.Before;
import org.junit.Test;

import lostfound.TestData;
import lostfound.enums.ClaimStatus;
import lostfound.exceptions.InvalidStatusChangeException;

public class ClaimTest {
    private static final LocalDateTime WHEN = TestData.T0.plusHours(3);
    private LostReport report;
    private FoundItem found;
    private Claim claim;

    @Before
    public void setUp() {
        report = TestData.lostWallet(1, TestData.T0);
        found = TestData.foundWallet(2, TestData.T0.plusHours(1));
        claim = new Claim(1, report, found, WHEN);
    }

    // construction

    @Test
    public void newClaimIsPendingWithNoWorker() {
        assertEquals(1, claim.getClaimId());
        assertSame(report, claim.getLostReport());
        assertSame(found, claim.getFoundItem());
        assertEquals(WHEN, claim.getClaimAt());
        assertEquals(ClaimStatus.PENDING, claim.getClaimStatus());
        assertNull(claim.getVerifyingWorker());
    }

    @Test
    public void claimMakerIsTheStudentWhoFiledTheReport() {
        assertSame(TestData.AMA, claim.getClaimMaker());
    }

    @Test
    public void fullConstructorRestoresASavedClaim() {
        Claim saved = new Claim(5, report, found, TestData.ABENA, WHEN, ClaimStatus.VERIFIED);
        assertEquals(ClaimStatus.VERIFIED, saved.getClaimStatus());
        assertSame(TestData.ABENA, saved.getVerifyingWorker());
    }

    @Test
    public void constructorRejectsMissingParts() {
        assertThrows(IllegalArgumentException.class, () -> new Claim(1, null, found, WHEN));
        assertThrows(IllegalArgumentException.class, () -> new Claim(1, report, null, WHEN));
        assertThrows(IllegalArgumentException.class, () -> new Claim(1, report, found, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Claim(1, report, found, null, WHEN, null));
    }

    @Test
    public void pendingClaimCannotHaveAWorker() {
        assertThrows(IllegalArgumentException.class,
                () -> new Claim(1, report, found, TestData.YAW, WHEN, ClaimStatus.PENDING));
    }

    @Test
    public void nonPendingClaimNeedsAWorker() {
        for (ClaimStatus s : new ClaimStatus[] {ClaimStatus.VERIFIED, ClaimStatus.REJECTED, ClaimStatus.RELEASED}) {
            assertThrows(IllegalArgumentException.class, () -> new Claim(1, report, found, null, WHEN, s));
        }
    }

    // life cycle

    @Test
    public void pendingToVerifiedToReleased() throws Exception {
        claim.verify(TestData.YAW);
        assertEquals(ClaimStatus.VERIFIED, claim.getClaimStatus());
        assertSame(TestData.YAW, claim.getVerifyingWorker());
        claim.release();
        assertEquals(ClaimStatus.RELEASED, claim.getClaimStatus());
        assertSame(TestData.YAW, claim.getVerifyingWorker());     // keeps the worker who verified
    }

    @Test
    public void pendingToRejectedRecordsTheWorker() throws Exception {
        claim.reject(TestData.ABENA);
        assertEquals(ClaimStatus.REJECTED, claim.getClaimStatus());
        assertSame(TestData.ABENA, claim.getVerifyingWorker());
    }

    @Test
    public void cannotReleaseUnlessVerified() throws Exception {
        assertThrows(InvalidStatusChangeException.class, () -> claim.release());
        assertEquals(ClaimStatus.PENDING, claim.getClaimStatus());

        Claim rejected = new Claim(2, report, found, TestData.YAW, WHEN, ClaimStatus.REJECTED);
        assertThrows(InvalidStatusChangeException.class, rejected::release);
    }

    @Test
    public void cannotVerifyOrRejectTwice() throws Exception {
        claim.verify(TestData.YAW);
        assertThrows(InvalidStatusChangeException.class, () -> claim.verify(TestData.ABENA));
        assertThrows(InvalidStatusChangeException.class, () -> claim.reject(TestData.ABENA));
        assertSame(TestData.YAW, claim.getVerifyingWorker());     // the failed calls changed nothing
        assertEquals(ClaimStatus.VERIFIED, claim.getClaimStatus());
    }

    @Test
    public void rejectedClaimIsFinal() throws Exception {
        claim.reject(TestData.YAW);
        assertThrows(InvalidStatusChangeException.class, () -> claim.verify(TestData.YAW));
        assertThrows(InvalidStatusChangeException.class, () -> claim.reject(TestData.YAW));
        assertThrows(InvalidStatusChangeException.class, () -> claim.release());
    }

    @Test
    public void releasedClaimIsFinal() throws Exception {
        claim.verify(TestData.YAW);
        claim.release();
        assertThrows(InvalidStatusChangeException.class, () -> claim.release());
        assertThrows(InvalidStatusChangeException.class, () -> claim.verify(TestData.YAW));
    }

    @Test
    public void verifyAndRejectNeedAWorker() {
        assertThrows(IllegalArgumentException.class, () -> claim.verify(null));
        assertThrows(IllegalArgumentException.class, () -> claim.reject(null));
        assertEquals(ClaimStatus.PENDING, claim.getClaimStatus());
    }
}
