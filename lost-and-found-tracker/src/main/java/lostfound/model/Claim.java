package lostfound.model;

import java.time.LocalDateTime;

import lostfound.enums.ClaimStatus;
import lostfound.exceptions.InvalidStatusChangeException;

/**
 * This class contains a student's request to collect one found item, for one of their own lost reports.
 *
 * The report, item and claim time are fixed for the life of the claim.
 * Only the status (and the verifying worker that goes with it) changes, and only through verify(),reject() and release().
 * Only Tracker should call these, so the claim status and the item statuses always move together.
 *
 *   PENDING -> VERIFIED -> RELEASED
 *   or
 *   PENDING -> REJECTED
 *
 * verifyingWorker is null while PENDING and is set by verify() or reject().
 */
public class Claim {
    private final int claimId;
    private final LostReport lostReport;
    private final FoundItem foundItem;
    private final LocalDateTime claimAt;
    private ClaimStatus claimStatus;
    private Worker verifyingWorker; // null until a worker verifies or rejects

    // A new claim: always PENDING, no worker yet.
    public Claim(int claimId, LostReport lostReport, FoundItem foundItem, LocalDateTime claimAt) {
        this(claimId, lostReport, foundItem, null, claimAt, ClaimStatus.PENDING);
    }

    // Restores a claim in any state (used when loading from storage).
    public Claim(int claimId, LostReport lostReport, FoundItem foundItem, Worker verifyingWorker,
                 LocalDateTime claimAt, ClaimStatus claimStatus) {
        if (lostReport == null) {
            throw new IllegalArgumentException("A claim needs a lost report");
        }
        if (foundItem == null) {
            throw new IllegalArgumentException("A claim needs a found item");
        }
        if (claimAt == null) {
            throw new IllegalArgumentException("A claim needs a claim time");
        }
        if (claimStatus == null) {
            throw new IllegalArgumentException("A claim needs a status");
        }
        if (claimStatus == ClaimStatus.PENDING && verifyingWorker != null) {
            throw new IllegalArgumentException("A PENDING claim cannot have a verifying worker");
        }
        if (claimStatus != ClaimStatus.PENDING && verifyingWorker == null) {
            throw new IllegalArgumentException("A " + claimStatus + " claim needs the worker who handled it");
        }
        this.claimId = claimId;
        this.lostReport = lostReport;
        this.foundItem = foundItem;
        this.verifyingWorker = verifyingWorker;
        this.claimAt = claimAt;
        this.claimStatus = claimStatus;
    }

    public int getClaimId() { return claimId; }
    public LostReport getLostReport() { return lostReport; }
    public FoundItem getFoundItem() { return foundItem; }
    public Worker getVerifyingWorker() { return verifyingWorker; }
    public LocalDateTime getClaimAt() { return claimAt; }
    public ClaimStatus getClaimStatus() { return claimStatus; }

    // Derived, never stored: the claimant is always the student who filed the report.
    public Student getClaimMaker() { return lostReport.getStudent(); }

    public void verify(Worker worker) throws InvalidStatusChangeException {
        requireWorker(worker);
        if (claimStatus != ClaimStatus.PENDING) {
            throw new InvalidStatusChangeException("A claim can only be verified while PENDING, but it is " + claimStatus);
        }
        this.claimStatus = ClaimStatus.VERIFIED;
        this.verifyingWorker = worker;
    }

    public void reject(Worker worker) throws InvalidStatusChangeException {
        requireWorker(worker);
        if (claimStatus != ClaimStatus.PENDING) {
            throw new InvalidStatusChangeException("A claim can only be rejected while PENDING, but it is " + claimStatus);
        }
        this.claimStatus = ClaimStatus.REJECTED;
        this.verifyingWorker = worker;
    }

    // Hands the item over. Keeps the worker who verified the claim.
    public void release() throws InvalidStatusChangeException {
        if (claimStatus != ClaimStatus.VERIFIED) {
            throw new InvalidStatusChangeException("A claim can only be released once a worker has verified it, but it is " + claimStatus);
        }
        this.claimStatus = ClaimStatus.RELEASED;
    }

    // Ensures that a worker is provided for verify() and reject().
    private static void requireWorker(Worker worker) {
        if (worker == null) {
            throw new IllegalArgumentException("A worker is required");
        }
    }
}
