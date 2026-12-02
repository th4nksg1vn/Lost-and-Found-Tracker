package lostfound.exceptions;

/** The data file is unreadable or corrupted. A missing file is NOT an error. */
public class StorageException extends TrackerException {
    public StorageException(String message) { super(message); }
    public StorageException(String message, Throwable cause) { super(message, cause); }
}
