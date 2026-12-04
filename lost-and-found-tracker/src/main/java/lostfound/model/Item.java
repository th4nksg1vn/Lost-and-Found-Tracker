package lostfound.model;

import java.time.LocalDateTime;
import java.util.Objects;

import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;
import lostfound.exceptions.InvalidStatusChangeException;

/**
 * Common data for LostReport and FoundItem.
 * No just item exists, the item can be lost or found.
 * 
 * Everything except the status is fixed when the item is created, so an item that
 * passed validation can never become invalid, and a match cannot be silently
 * invalidated by editing a colour or a model afterwards.
 *
 * Category-specific data (null when it does not apply):
 *  - ID_CARD:       idNumber and/or holderName (at least one is required)
 *  - MOBILE_DEVICE: model (required)
 *
 * The status changes only through updateStatus(). Only Tracker should call it, so
 * the item status and the claim status always move together.
 */
public abstract class Item {
    private final int itemId;
    private final ItemCategory category;
    private final String color;
    private final String description;
    private final String location;
    private final LocalDateTime occurredAt;   // when it was lost / when it was found
    private ItemStatus status;
    private final String holderName;          // ID_CARD only
    private final String idNumber;            // ID_CARD only
    private final String model;               // MOBILE_DEVICE only

    protected Item(int itemId, ItemCategory category, String color, String description, String location, LocalDateTime occurredAt, ItemStatus status, String holderName, String idNumber, String model)
        throws InvalidItemDataException {

        if (category == null) {
            throw new InvalidItemDataException("Category cannot be null");
        }
        if (location == null || location.isBlank()) {
            throw new InvalidItemDataException("Location cannot be blank");
        }
        if (occurredAt == null) {
            throw new InvalidItemDataException("Date and time cannot be null");
        }
        if (occurredAt.isAfter(LocalDateTime.now())) {
            throw new InvalidItemDataException("Date and time cannot be in the future: " + occurredAt);
        }
        if (status == null) {
            throw new InvalidItemDataException("Status cannot be null");
        }
        // A report is never FOUND and a found item is never REPORTED.
        if ((status == ItemStatus.REPORTED || status == ItemStatus.FOUND) && status != openStatus()) {
            throw new InvalidItemDataException("Status " + status + " is not valid for a " + getClass().getSimpleName());
        }

        String holder = blankToNull(holderName);
        String idNum  = blankToNull(idNumber);
        String mod    = blankToNull(model);

        if (category == ItemCategory.ID_CARD) {
            if (idNum == null && holder == null) {
                throw new InvalidItemDataException("An ID card needs an ID number or a holder name");
            }
            if (mod != null) {
                throw new InvalidItemDataException("Model is only applicable for mobile devices");
            }
        } else if (category == ItemCategory.MOBILE_DEVICE) {
            if (mod == null) {
                throw new InvalidItemDataException("A mobile device needs a model");
            }
            if (holder != null || idNum != null) {
                throw new InvalidItemDataException("Holder name and ID number are only applicable for ID cards");
            }
        } else if (holder != null || idNum != null || mod != null) {
            throw new InvalidItemDataException("Holder name, ID number and model do not apply to category " + category);
        }

        this.itemId = itemId;
        this.category = category;
        this.color = color == null ? "" : color.trim();
        this.description = description == null ? "" : description.trim();
        this.location = location.trim();
        this.occurredAt = occurredAt;
        this.status = status;
        this.holderName = holder;
        this.idNumber = idNum;
        this.model = mod;
    }

    // The status of an item that has not been matched yet: REPORTED for a report, FOUND for a found item.
    protected abstract ItemStatus openStatus();

    public int getItemId() { return itemId; }
    public ItemCategory getCategory() { return category; }
    public String getColor() { return color; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public ItemStatus getStatus() { return status; }

    // Null unless the category is ID_CARD.
    public String getHolderName() { return holderName; }
    // Null unless the category is ID_CARD.
    public String getIdNumber() { return idNumber; }
    // Null unless the category is MOBILE_DEVICE.
    public String getModel() { return model; }

    // True while the item has not been matched, i.e. REPORTED (report) or FOUND (found item).
    public boolean isOpen() { return status == openStatus(); }

    public boolean matchesKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return false;
        }
        String k = keyword.trim().toLowerCase();
        return contains(category.name(), k) || contains(color, k) || contains(description, k)
                || contains(location, k) || contains(holderName, k) || contains(idNumber, k)
                || contains(model, k);
    }

    /**
     * The only way to change the status. Allowed moves:
     *   open (REPORTED / FOUND) -> MATCHED
     *   MATCHED                 -> CLAIMED, or back to open (partner removed)
     *   CLAIMED                 -> RELEASED, or back to open (claim rejected)
     *   RELEASED                -> nothing
     */
    public void updateStatus(ItemStatus newStatus) throws InvalidStatusChangeException {
        Objects.requireNonNull(newStatus, "newStatus");
        ItemStatus open = openStatus();

        boolean allowed;
        if (status == open) {
            allowed = newStatus == ItemStatus.MATCHED;
        } else if (status == ItemStatus.MATCHED) {
            allowed = newStatus == ItemStatus.CLAIMED || newStatus == open;
        } else if (status == ItemStatus.CLAIMED) {
            allowed = newStatus == ItemStatus.RELEASED || newStatus == open;
        } else {
            allowed = false;                       // RELEASED is final
        }

        if (!allowed) {
            throw new InvalidStatusChangeException("Cannot change status from " + status + " to " + newStatus);
        }
        this.status = newStatus;
    }

    // helper to check if a field contains the keyword, ignoring case and treating null as not containing anything
    private static boolean contains(String field, String lowerKeyword) {
        return field != null && field.toLowerCase().contains(lowerKeyword);
    }

    // helper to treat blank strings as null, and trim non-blank strings
    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
