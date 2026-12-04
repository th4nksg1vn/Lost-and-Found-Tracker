package lostfound.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lostfound.enums.ClaimStatus;
import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;
import lostfound.exceptions.StorageException;
import lostfound.model.Claim;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;
import lostfound.model.Student;
import lostfound.model.Worker;

/**
 * Implements Storage using CSV files.
 * The three files are always saved together, so that the claims and items are always in sync.
 */

public class CsvStorage implements Storage {

    private static final String LOST_FILE  = "lost_reports.csv";
    private static final String FOUND_FILE = "found_items.csv";
    private static final String CLAIM_FILE = "claims.csv";

    private static final String[] LOST_HEADER = {
        "itemId", "category", "color", "description", "location", "occurredAt", "status",
        "holderName", "idNumber", "model", "studentId", "studentName", "matchedFoundId"};

    private static final String[] FOUND_HEADER = {
        "itemId", "category", "color", "description", "location", "occurredAt", "status",
        "holderName", "idNumber", "model", "workerId", "workerName", "matchedReportId"};

    private static final String[] CLAIM_HEADER = {
        "claimId", "lostReportId", "foundItemId", "verifyingWorkerId", "verifyingWorkerName",
        "claimDate", "status"};

    private final Path dataDir; // The folder where the three CSV files are stored.

    public CsvStorage(Path dataDir) {
        this.dataDir = dataDir;
    }

    @Override
    public List<LostReport> loadReports() throws StorageException {
        List<String[]> rows = readRows(dataDir.resolve(LOST_FILE), LOST_HEADER.length);
        List<LostReport> loaded = new ArrayList<>();
        Map<String, Student> students = new HashMap<>(); // one Student object per id

        for (int i = 0; i < rows.size(); i++) {
            String[] f = rows.get(i);
            try {
                /** 
                * computeIfAbsent is a Java Map method that computes and stores a value only when the specified key is absent or currently mapped to null.
                * Otherwise, it returns the existing value without calling the function.
                */
                Student student = students.computeIfAbsent(f[10], id -> new Student(id, f[11]));
                LostReport report = new LostReport(
                    Integer.parseInt(f[0]),
                    ItemCategory.valueOf(f[1]),
                    f[2],
                    f[3],
                    f[4],
                    LocalDateTime.parse(f[5]),
                    ItemStatus.valueOf(f[6]),
                    emptyToNull(f[7]),
                    emptyToNull(f[8]),
                    emptyToNull(f[9]), 
                    student
                );

                if (!f[12].isEmpty()) { // empty = no link (NO_MATCH)
                    report.linkTo(Integer.parseInt(f[12]));
                }

                loaded.add(report);
            }
            catch (RuntimeException | InvalidItemDataException e) {
                throw corrupt(LOST_FILE, i, e);
            }
        }
        return loaded;
    }

    @Override
    public List<FoundItem> loadFoundItems() throws StorageException {
        List<String[]> rows = readRows(dataDir.resolve(FOUND_FILE), FOUND_HEADER.length);
        List<FoundItem> loaded = new ArrayList<>();
        Map<String, Worker> workers = new HashMap<>(); // one Worker object per id

        for (int i = 0; i < rows.size(); i++) {
            String[] f = rows.get(i);
            try {
                Worker worker = workers.computeIfAbsent(f[10], id -> new Worker(id, f[11]));
                FoundItem item = new FoundItem(
                    Integer.parseInt(f[0]),
                    ItemCategory.valueOf(f[1]),
                    f[2],
                    f[3],
                    f[4],
                    LocalDateTime.parse(f[5]),
                    ItemStatus.valueOf(f[6]),
                    emptyToNull(f[7]),
                    emptyToNull(f[8]),
                    emptyToNull(f[9]), 
                    worker
                );

                if (!f[12].isEmpty()) {
                    item.linkTo(Integer.parseInt(f[12]));
                }

                loaded.add(item);
            }
            catch (RuntimeException | InvalidItemDataException e) {
                throw corrupt(FOUND_FILE, i, e);
            }
        }
        return loaded;
    }

    @Override
    public List<Claim> loadClaims(Map<Integer, LostReport> reports, Map<Integer, FoundItem> items) throws StorageException {
        List<String[]> rows = readRows(dataDir.resolve(CLAIM_FILE), CLAIM_HEADER.length);
        List<Claim> loaded = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            String[] f = rows.get(i);
            try {
                int reportId = Integer.parseInt(f[1]);
                int foundId = Integer.parseInt(f[2]);

                LostReport report = reports.get(reportId);
                FoundItem item = items.get(foundId);
                if (report == null) {
                    throw new StorageException("claim refers to lost report " + reportId + " which does not exist");
                }
                if (item == null) {
                    throw new StorageException("claim refers to found item " + foundId + " which does not exist");
                }

                Worker verifier = f[3].isEmpty() ? null : new Worker(f[3], f[4]); // null until verified/rejected

                loaded.add(new Claim(
                    Integer.parseInt(f[0]),
                    report, 
                    item, 
                    verifier,
                    LocalDateTime.parse(f[5]),
                    ClaimStatus.valueOf(f[6])
                ));

            }
            catch (StorageException e) {
                // rethrow StorageException with a message that includes the file name and row number of the corrupted data.
                throw new StorageException(CLAIM_FILE + ", row " + (i + 1) + ": " + e.getMessage(), e);
            } 
            catch (RuntimeException e) {
                throw corrupt(CLAIM_FILE, i, e);
            }
        }
        return loaded;
    }

    @Override
    public void saveAll(Collection<LostReport> reports, Collection<FoundItem> items, List<Claim> claims) throws StorageException {
        // Build every row first, so a problem building one file cannot leave the others half written.
        List<String[]> lostRows = new ArrayList<>();
        for (LostReport r : reports) {
            lostRows.add(new String[] {
                String.valueOf(r.getItemId()),
                r.getCategory().name(),
                r.getColor(),
                r.getDescription(),
                r.getLocation(),
                r.getOccurredAt().toString(),
                r.getStatus().name(),
                r.getHolderName(),
                r.getIdNumber(),
                r.getModel(),
                r.getStudent().getId(),
                r.getStudent().getName(),
                r.isLinked() ? String.valueOf(r.getMatchedFoundId()) : ""
            });
        }

        List<String[]> foundRows = new ArrayList<>();
        for (FoundItem f : items) {
            foundRows.add(new String[] {
                String.valueOf(f.getItemId()),
                f.getCategory().name(),
                f.getColor(),
                f.getDescription(),
                f.getLocation(),
                f.getOccurredAt().toString(),
                f.getStatus().name(),
                f.getHolderName(),
                f.getIdNumber(),
                f.getModel(),
                f.getWorker().getId(),
                f.getWorker().getName(),
                f.isLinked() ? String.valueOf(f.getMatchedReportId()) : ""
            });
        }

        List<String[]> claimRows = new ArrayList<>();
        for (Claim c : claims) {
            Worker v = c.getVerifyingWorker();
            claimRows.add(new String[] {
                String.valueOf(c.getClaimId()),
                String.valueOf(c.getLostReport().getItemId()),
                String.valueOf(c.getFoundItem().getItemId()),
                v == null ? "" : v.getId(),
                v == null ? "" : v.getName(),
                c.getClaimAt().toString(), c.getClaimStatus().name()
            });
        }

        try {
            Files.createDirectories(dataDir); 
        } 
        catch (IOException e) { // throws if first save: folder may not exist yet
            throw new StorageException("Cannot create data folder " + dataDir, e);
        }

        writeRows(dataDir.resolve(LOST_FILE), LOST_HEADER, lostRows);
        writeRows(dataDir.resolve(FOUND_FILE), FOUND_HEADER, foundRows);
        writeRows(dataDir.resolve(CLAIM_FILE), CLAIM_HEADER, claimRows);
    }


     // Helper that Reads a CSV file and returns its data rows (header skipped, blank lines skipped).
     // A missing file is not an error: it returns an empty list.
     // Every row must have exactly 'column' fields.
    private List<String[]> readRows(Path path, int columns) throws StorageException {
        List<String[]> rows = new ArrayList<>();
        if (!Files.exists(path)) {
            return rows;
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("Cannot read " + path, e);
        }

        for (int i = 1; i < lines.size(); i++) { // index 0 is the header
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = parseLine(lines.get(i));
            if (fields.length != columns) {
                throw new StorageException(path.getFileName() + ", line " + (i + 1) + ": expected " + columns + " columns but found " + fields.length);
            }
            rows.add(fields);
        }
        return rows;
    }

    // Writes header, then rows to a temp file, then moves it over the real file.
    private void writeRows(Path path, String[] header, List<String[]> rows) throws StorageException {
        List<String> lines = new ArrayList<>();
        lines.add(joinLine(header));
        for (String[] row : rows) {
            lines.add(joinLine(row));
        }

        Path temp = path.resolveSibling(path.getFileName() + ".tmp");

        try {
            Files.write(temp, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } 
            catch (AtomicMoveNotSupportedException e) { // fallback for file systems that don't support atomic moves (moves that are guaranteed to be all-or-nothing)
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Cannot write " + path, e);
        }
    }

    
    // helper to join fields into a CSV line, escaping commas and quotes as needed.
    private static String joinLine(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    //  null becomes empty; a field containing a comma or quote is wrapped in quotes, with " doubled.
    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        s = s.replace("\r", " ").replace("\n", " "); // a record must stay on one line

        // If the field contains a comma or a quote, wrap it in quotes and double any quotes inside.
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    // helper to parse a CSV line into fields, handling quoted fields with commas and double quotes.
    private static String[] parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } 
                    else {
                        inQuotes = false;
                    }
                } 
                else {
                    current.append(c);
                }
            } 
            else {
                if (c == '"') {
                    inQuotes = true;
                } 
                else if (c == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } 
                else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    // helper to convert empty string to null, for optional fields
    private static String emptyToNull(String s) {
        return s.isEmpty() ? null : s;
    }

    // helper to throw a StorageException with a message that includes the file name and row number of the corrupted data.
    private static StorageException corrupt(String file, int rowIndex, Exception e) {
        return new StorageException(file + ", data row " + (rowIndex + 1) + " is corrupted: " + e.getMessage(), e);
    }
}
