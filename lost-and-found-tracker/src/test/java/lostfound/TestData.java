package lostfound;

import org.jUnit.Assume;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;

import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.InvalidItemDataException;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;
import lostfound.model.Student;
import lostfound.model.Worker;

/** Small helpers shared by the tests. All dates are in the past so Item validation accepts them. */
public final class TestData {
    public static final LocalDateTime T0 = LocalDateTime.of(2026, 11, 10, 9, 0);

    public static final Student AMA = new Student("1001", "Ama Mensah");
    public static final Student KOFI = new Student("1002", "Kofi Boateng");
    public static final Worker YAW = new Worker("W01", "Yaw Darko");
    public static final Worker ABENA = new Worker("W02", "Abena Asare");

    private static final String[] CSV_FILES = {"lost_reports.csv", "found_items.csv", "claims.csv"};

    private TestData() { }

    public static LostReport lost(int id, ItemCategory category, String color, String description,
                                  String location, LocalDateTime when, Student student) {
        try {
            return new LostReport(id, category, color, description, location, when, ItemStatus.REPORTED, student);
        } catch (InvalidItemDataException e) {
            throw new IllegalStateException(e);
        }
    }

    public static FoundItem found(int id, ItemCategory category, String color, String description,
                                  String location, LocalDateTime when, Worker worker) {
        try {
            return new FoundItem(id, category, color, description, location, when, ItemStatus.FOUND, worker);
        } catch (InvalidItemDataException e) {
            throw new IllegalStateException(e);
        }
    }

    // A wallet report found item that match each other under GeneralMatchStrategy. */
    public static LostReport lostWallet(int id, LocalDateTime when) {
        return lost(id, ItemCategory.WALLET, "black", "black leather wallet", "Library", when, AMA);
    }

    public static FoundItem foundWallet(int id, LocalDateTime when) {
        return found(id, ItemCategory.WALLET, "black", "leather wallet found", "Library", when, YAW);
    }

    // True if this sample folder exists in src/test/resources/sample-data/.
    public static boolean hasSample(String folder) {
        return TestData.class.getResource("/sample-data/" + folder + "/lost_reports.csv") != null;
    }
    
    //Copies a folder of sample CSV files from src/test/resources/sample-data/ into
    //(a temp folder), so tests can load and even overwrite them without touching the originals.
    public static void copySample(String folder, Path target) throws IOException {
    Assume.assumeTrue("sample folder not present: " + folder, hasSample(folder));
    Files.createDirectories(target);
    for (String name : CSV_FILES) {
            try (InputStream in = TestData.class.getResourceAsStream("/sample-data/" + folder + "/" + name)) {
                if (in != null) {
                    Files.copy(in, target.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
