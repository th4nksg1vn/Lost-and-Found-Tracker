package lostfound.model;

import java.time.LocalDateTime;

import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;

/**
 * A student may find an item, but a worker logs it into the lost and found.
 * A FoundItem contains:
 *  - the Worker who logged it
 *  - the id of the LostReport it is currently paired with, or NO_MATCH (-1)
 */
public class FoundItem extends Item {
    public static final int NO_MATCH = -1;

    private final Worker worker;
    private int matchedReportId = NO_MATCH;

    /** For categories without extra data (WALLET, KEYS, BAG, CLOTHING, OTHER). */
    public FoundItem(int itemId, ItemCategory category, String color, String description,
                     String location, LocalDateTime occurredAt, ItemStatus status,
                     Worker worker) throws InvalidItemDataException {
        this(itemId, category, color, description, location, occurredAt, status,
                null, null, null, worker);
    }

    /** holderName / idNumber for ID_CARD, model for MOBILE_DEVICE; null otherwise. */
    public FoundItem(int itemId, ItemCategory category, String color, String description,
                     String location, LocalDateTime occurredAt, ItemStatus status,
                     String holderName, String idNumber, String model,
                     Worker worker) throws InvalidItemDataException {
        super(itemId, category, color, description, location, occurredAt, status,
                holderName, idNumber, model);
        if (worker == null) {
            throw new InvalidItemDataException("A found item needs the worker who logged it");
        }
        this.worker = worker;
    }

    @Override
    protected ItemStatus openStatus() { return ItemStatus.FOUND; }

    public Worker getWorker() { return worker; }
    public int getMatchedReportId() { return matchedReportId; }
    public boolean isLinked() { return matchedReportId != NO_MATCH; }

    /** Pairs this item with a lost report. Only Tracker should call this. */
    public void linkTo(int reportId) {
        if (reportId < 0) {
            throw new IllegalArgumentException("Report id cannot be negative");
        }
        this.matchedReportId = reportId;
    }

    /** Clears the pairing. Only Tracker should call this. */
    public void unlink() { this.matchedReportId = NO_MATCH; }
}
