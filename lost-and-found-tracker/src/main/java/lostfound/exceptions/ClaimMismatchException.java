package lostfound.exceptions;

/** A claim was attempted on a report and found item that do not match. */
public class ClaimMismatchException extends TrackerException {
    public ClaimMismatchException(String message) { super(message); }
    public ClaimMismatchException(String message, Throwable cause) { super(message, cause); }
}
