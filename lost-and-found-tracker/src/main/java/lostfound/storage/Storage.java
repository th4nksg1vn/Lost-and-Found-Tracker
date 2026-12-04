package lostfound.storage;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import lostfound.exceptions.StorageException;
import lostfound.model.Claim;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * The boundary between Tracker and the file system.
 * A missing file is not an error (the loaders return an empty list).
 * An unreadable or corrupted file throws StorageException.
 */
public interface Storage {
    // Loaders and savers for the three main data types.
    List<LostReport> loadReports() throws StorageException;
    List<FoundItem> loadFoundItems() throws StorageException;
    List<Claim> loadClaims(Map<Integer, LostReport> reports, Map<Integer, FoundItem> items) throws StorageException;

    // Save all three data types at once, so that the claims and items are always in sync.
    void saveAll(Collection<LostReport> reports, Collection<FoundItem> items, List<Claim> claims) throws StorageException;
}
