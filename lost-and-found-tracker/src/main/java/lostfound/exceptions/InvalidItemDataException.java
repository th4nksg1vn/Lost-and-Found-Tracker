package lostfound.exceptions;

/** Blank category or location, a date in the future, or missing category-specific data. */
public class InvalidItemDataException extends TrackerException {
    public InvalidItemDataException(String message) { super(message); }
    public InvalidItemDataException(String message, Throwable cause) { super(message, cause); }
}
