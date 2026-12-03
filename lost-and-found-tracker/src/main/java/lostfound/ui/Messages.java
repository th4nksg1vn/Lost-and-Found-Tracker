package lostfound.ui;

import lostfound.exceptions.AlreadyClaimedOrReleasedException;
import lostfound.exceptions.ClaimMismatchException;
import lostfound.exceptions.InvalidItemDataException;
import lostfound.exceptions.InvalidStatusChangeException;
import lostfound.exceptions.ItemNotFoundException;
import lostfound.exceptions.StorageException;
import lostfound.exceptions.TrackerException;

/**
 * Turns every exception into a title and a plain-English explanation for a dialog.
 * One message per exception type, followed by the specific detail from the exception itself.
 * No JavaFX in here, so it can be tested on its own.
 */
public final class Messages {
    private Messages() { }

    public static String title(Exception e) {
        if (e instanceof ItemNotFoundException) return "Item not found";
        if (e instanceof InvalidItemDataException) return "Please check the details";
        if (e instanceof ClaimMismatchException) return "These do not match";
        if (e instanceof AlreadyClaimedOrReleasedException) return "Already claimed or released";
        if (e instanceof InvalidStatusChangeException) return "That step is not allowed yet";
        if (e instanceof StorageException) return "Problem with the data files";
        if (e instanceof TrackerException) return "Something went wrong";
        return "Unexpected error";
    }

    public static String text(Exception e) {
        String detail = e.getMessage() == null ? "" : "\n\n" + e.getMessage();
        if (e instanceof ItemNotFoundException) {
            return "There is no item, report or claim with that ID. It may have been removed." + detail;
        }
        if (e instanceof InvalidItemDataException) {
            return "Some of the details are missing or not allowed." + detail;
        }
        if (e instanceof ClaimMismatchException) {
            return "The lost report and the found item do not match, were rejected before, "
                    + "or one of them is already paired with something else." + detail;
        }
        if (e instanceof AlreadyClaimedOrReleasedException) {
            return "That item or claim has already been claimed or handed over, so it cannot be changed this way." + detail;
        }
        if (e instanceof InvalidStatusChangeException) {
            return "That action is not allowed at this stage. For example, a claim must be verified "
                    + "before the item can be released." + detail;
        }
        if (e instanceof StorageException) {
            return "The data could not be read or saved. Check that the data folder exists and that "
                    + "its CSV files have not been edited by hand." + detail;
        }
        return "Something unexpected happened." + detail;
    }
}
