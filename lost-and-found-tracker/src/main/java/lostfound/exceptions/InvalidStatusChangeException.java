package lostfound.exceptions;

/** A status change that the rules do not allow, e.g. releasing a claim no worker has verified. */
public class InvalidStatusChangeException extends TrackerException {
    public InvalidStatusChangeException(String message) { super(message); }
    public InvalidStatusChangeException(String message, Throwable cause) { super(message, cause); }
}
