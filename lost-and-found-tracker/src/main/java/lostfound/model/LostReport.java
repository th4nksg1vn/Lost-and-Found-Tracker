package lostfound.model;

import java.time.LocalDateTime;

import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;

/**
 * A student files a LostReport when they lose an item. It contains:
 *  - the Student who filed it (the only person who can claim it)
 *  - the id of the FoundItem it is currently paired with, or NO_MATCH (-1)
 */
public class LostReport extends Item {
    public static final int NO_MATCH = -1;

    private final Student student;
    private int matchedFoundId = NO_MATCH;

    /** For categories without extra data (WALLET, KEYS, BAG, CLOTHING, OTHER). */
    public LostReport(int itemId, ItemCategory category, String color, String description,
                      String location, LocalDateTime occurredAt, ItemStatus status,
                      Student student) throws InvalidItemDataException {
        this(itemId, category, color, description, location, occurredAt, status,
                null, null, null, student);
    }

    /** holderName / idNumber for ID_CARD, model for MOBILE_DEVICE; null otherwise. */
    public LostReport(int itemId, ItemCategory category, String color, String description,
                      String location, LocalDateTime occurredAt, ItemStatus status,
                      String holderName, String idNumber, String model,
                      Student student) throws InvalidItemDataException {
        super(itemId, category, color, description, location, occurredAt, status,
                holderName, idNumber, model);
        if (student == null) {
            throw new InvalidItemDataException("A lost report needs a student");
        }
        this.student = student;
    }

    @Override
    protected ItemStatus openStatus() { return ItemStatus.REPORTED; }

    public Student getStudent() { return student; }
    public int getMatchedFoundId() { return matchedFoundId; }
    public boolean isLinked() { return matchedFoundId != NO_MATCH; }

    /** Pairs this report with a found item. Only Tracker should call this. */
    public void linkTo(int foundItemId) {
        if (foundItemId < 0) {
            throw new IllegalArgumentException("Found item id cannot be negative");
        }
        this.matchedFoundId = foundItemId;
    }

    /** Clears the pairing. Only Tracker should call this. */
    public void unlink() { this.matchedFoundId = NO_MATCH; }
}
