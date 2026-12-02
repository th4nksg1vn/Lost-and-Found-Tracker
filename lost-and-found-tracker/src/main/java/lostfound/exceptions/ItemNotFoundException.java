package lostfound.exceptions;

/** Lookup by an ID that does not exist. */
public class ItemNotFoundException extends TrackerException {
    public ItemNotFoundException(String message) { super(message); }
    public ItemNotFoundException(String message, Throwable cause) { super(message, cause); }
}
