package lostfound.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import lostfound.exceptions.StorageException;
import lostfound.model.Claim;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/**
 * The boundary between Tracker and the file system.
 * A missing file is not an error (the loaders return an empty list);
 * an unreadable or corrupted file throws StorageException.
 */
public interface Storage {
    List<LostReport> loadReports() throws StorageException;
    List<FoundItem> loadFoundItems() throws StorageException;
    List<Claim> loadClaims(Map<Integer, LostReport> reports,
                           Map<Integer, FoundItem> items) throws StorageException;
    void saveAll(Collection<LostReport> reports, Collection<FoundItem> items,
                 List<Claim> claims) throws StorageException;
}
