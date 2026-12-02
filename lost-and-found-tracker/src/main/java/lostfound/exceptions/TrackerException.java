package lostfound.exceptions;

/** Base type of every rule failure in the tracker. Checked, so callers must handle it. */
public class TrackerException extends Exception {
    public TrackerException(String message) { super(message); }
    public TrackerException(String message, Throwable cause) { super(message, cause); }
}
