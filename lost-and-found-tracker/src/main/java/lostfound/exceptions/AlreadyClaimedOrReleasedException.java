package lostfound.exceptions;

/** Someone tried to claim, release or remove an item that is already claimed or released. */
public class AlreadyClaimedOrReleasedException extends TrackerException {
    public AlreadyClaimedOrReleasedException(String message) { super(message); }
    public AlreadyClaimedOrReleasedException(String message, Throwable cause) { super(message, cause); }
}
