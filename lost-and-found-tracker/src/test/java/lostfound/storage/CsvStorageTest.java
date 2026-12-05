package lostfound.storage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import lostfound.TestData;
import lostfound.enums.ClaimStatus;
import lostfound.enums.ItemCategory;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.StorageException;
import lostfound.model.Claim;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;

public class CsvStorageTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private Path dir;
    private CsvStorage storage;

    @Before
    public void setUp() throws Exception {
        dir = tmp.newFolder("data").toPath();
        storage = new CsvStorage(dir);
    }

    private CsvStorage sample(String folder) throws Exception {
        Path target = tmp.newFolder().toPath();
        TestData.copySample(folder, target);
        return new CsvStorage(target);
    }

    private Map<Integer, LostReport> byId(List<LostReport> list) {
        Map<Integer, LostReport> m = new HashMap<>();
        for (LostReport r : list) m.put(r.getItemId(), r);
        return m;
    }

    private Map<Integer, FoundItem> byIdF(List<FoundItem> list) {
        Map<Integer, FoundItem> m = new HashMap<>();
        for (FoundItem f : list) m.put(f.getItemId(), f);
        return m;
    }

    // missing / empty files

    @Test
    public void missingFilesMeanAnEmptyStart() throws Exception {
        assertTrue(storage.loadReports().isEmpty());
        assertTrue(storage.loadFoundItems().isEmpty());
        assertTrue(storage.loadClaims(new HashMap<>(), new HashMap<>()).isEmpty());
    }

    @Test
    public void filesWithOnlyAHeaderLoadAsEmpty() throws Exception {
        CsvStorage s = sample("empty");
        assertTrue(s.loadReports().isEmpty());
        assertTrue(s.loadFoundItems().isEmpty());
        assertTrue(s.loadClaims(new HashMap<>(), new HashMap<>()).isEmpty());
    }

    // loading the sample data

    @Test
    public void loadsEverySampleReport() throws Exception {
        List<LostReport> reports = sample("valid").loadReports();
        assertEquals(5, reports.size());
        LostReport r1 = byId(reports).get(1);
        assertEquals(ItemCategory.WALLET, r1.getCategory());
        assertEquals("black", r1.getColor());
        assertEquals("Black leather wallet with a red stripe", r1.getDescription());
        assertEquals("Library", r1.getLocation());
        assertEquals(LocalDateTime.of(2026, 11, 10, 9, 30), r1.getOccurredAt());
        assertEquals(ItemStatus.REPORTED, r1.getStatus());
        assertFalse(r1.isLinked());
        assertEquals("Ama Mensah", r1.getStudent().getName());
    }

    @Test
    public void loadsCategorySpecificDataAndLinks() throws Exception {
        Map<Integer, LostReport> reports = byId(sample("valid").loadReports());
        LostReport card = reports.get(2);
        assertEquals("Kofi Boateng", card.getHolderName());
        assertEquals("20260042", card.getIdNumber());
        assertNull(card.getModel());
        LostReport phone = reports.get(3);
        assertEquals("iPhone 14", phone.getModel());
        assertEquals(ItemStatus.MATCHED, phone.getStatus());
        assertEquals(6, phone.getMatchedFoundId());
        assertEquals("iPhone in a blue case, cracked corner", phone.getDescription());   // quoted comma survives
    }

    @Test
    public void sameStudentIdGivesTheSameStudentObject() throws Exception {
        Map<Integer, LostReport> reports = byId(sample("valid").loadReports());
        assertSame(reports.get(1).getStudent(), reports.get(4).getStudent());   // both filed by 1001
    }

    @Test
    public void loadsFoundItemsWithTheirWorkers() throws Exception {
        List<FoundItem> items = sample("valid").loadFoundItems();
        assertEquals(5, items.size());
        Map<Integer, FoundItem> m = byIdF(items);
        assertEquals("Yaw Darko", m.get(6).getWorker().getName());
        assertSame(m.get(6).getWorker(), m.get(8).getWorker());                 // both logged by W01
        assertEquals(3, m.get(6).getMatchedReportId());
        assertFalse(m.get(9).isLinked());
        assertEquals("20260042", m.get(10).getIdNumber());
    }

    @Test
    public void loadsClaimsAndResolvesTheirReportsAndItems() throws Exception {
        CsvStorage s = sample("valid");
        Map<Integer, LostReport> reports = byId(s.loadReports());
        Map<Integer, FoundItem> items = byIdF(s.loadFoundItems());
        List<Claim> claims = s.loadClaims(reports, items);
        assertEquals(3, claims.size());

        Claim pending = claims.get(0);
        assertEquals(ClaimStatus.PENDING, pending.getClaimStatus());
        assertNull(pending.getVerifyingWorker());
        assertSame(reports.get(4), pending.getLostReport());
        assertSame(items.get(7), pending.getFoundItem());

        Claim released = claims.get(1);
        assertEquals(ClaimStatus.RELEASED, released.getClaimStatus());
        assertEquals("Yaw Darko", released.getVerifyingWorker().getName());

        assertEquals(ClaimStatus.REJECTED, claims.get(2).getClaimStatus());
    }

    // corrupt files

    @Test
    public void wrongColumnCountIsReportedWithFileAndLine() throws Exception {
        StorageException e = assertThrows(StorageException.class, () -> sample("corrupt-column-count").loadReports());
        assertTrue(e.getMessage(), e.getMessage().contains("lost_reports.csv"));
        assertTrue(e.getMessage(), e.getMessage().contains("expected 13 columns"));
    }

    @Test
    public void unknownCategoryIsAStorageException() {
        assertThrows(StorageException.class, () -> sample("corrupt-bad-category").loadReports());
    }

    @Test
    public void badDateIsAStorageException() {
        assertThrows(StorageException.class, () -> sample("corrupt-bad-date").loadReports());
    }

    @Test
    public void unknownStatusIsAStorageException() {
        assertThrows(StorageException.class, () -> sample("corrupt-bad-status").loadReports());
    }

    @Test
    public void claimPointingAtAMissingItemIsAStorageException() throws Exception {
        CsvStorage s = sample("corrupt-dangling-claim");
        Map<Integer, LostReport> reports = byId(s.loadReports());
        Map<Integer, FoundItem> items = byIdF(s.loadFoundItems());
        StorageException e = assertThrows(StorageException.class, () -> s.loadClaims(reports, items));
        assertTrue(e.getMessage(), e.getMessage().contains("99"));
    }

    @Test
    public void badNumberIsAStorageException() throws Exception {
        write("lost_reports.csv", "itemId,category,color,description,location,occurredAt,status,holderName,idNumber,model,studentId,studentName,matchedFoundId",
                "abc,WALLET,,,Library,2026-11-10T09:30:00,REPORTED,,,,1001,Ama,");
        assertThrows(StorageException.class, () -> storage.loadReports());
    }

    @Test
    public void rowThatBreaksTheItemRulesIsAStorageException() throws Exception {
        // an ID card with neither an ID number nor a holder name
        write("lost_reports.csv", "itemId,category,color,description,location,occurredAt,status,holderName,idNumber,model,studentId,studentName,matchedFoundId",
                "1,ID_CARD,,,Gym,2026-11-10T09:30:00,REPORTED,,,,1001,Ama,");
        assertThrows(StorageException.class, () -> storage.loadReports());
    }

    @Test
    public void blankLinesAreSkipped() throws Exception {
        write("lost_reports.csv", "itemId,category,color,description,location,occurredAt,status,holderName,idNumber,model,studentId,studentName,matchedFoundId",
                "",
                "1,WALLET,black,wallet,Library,2026-11-10T09:30:00,REPORTED,,,,1001,Ama,",
                "   ");
        assertEquals(1, storage.loadReports().size());
    }

    @Test
    public void windowsLineEndingsAreFine() throws Exception {
        Files.write(dir.resolve("lost_reports.csv"), ("itemId,category,color,description,location,occurredAt,status,holderName,idNumber,model,studentId,studentName,matchedFoundId\r\n"
                + "1,WALLET,black,wallet,Library,2026-11-10T09:30:00,REPORTED,,,,1001,Ama,\r\n").getBytes(StandardCharsets.UTF_8));
        assertEquals(1, storage.loadReports().size());
    }

    private void write(String file, String... lines) throws Exception {
        Files.write(dir.resolve(file), List.of(lines), StandardCharsets.UTF_8);
    }

    // saving

    @Test
    public void saveAllCreatesTheFolderAndAllThreeFiles() throws Exception {
        Path fresh = dir.resolve("does").resolve("not").resolve("exist");
        new CsvStorage(fresh).saveAll(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        assertTrue(Files.exists(fresh.resolve("lost_reports.csv")));
        assertTrue(Files.exists(fresh.resolve("found_items.csv")));
        assertTrue(Files.exists(fresh.resolve("claims.csv")));
    }

    @Test
    public void saveAllLeavesNoTempFilesBehind() throws Exception {
        storage.saveAll(List.of(TestData.lostWallet(1, TestData.T0)), new ArrayList<>(), new ArrayList<>());
        try (var files = Files.list(dir)) {
            files.forEach(p -> assertFalse(p.toString(), p.getFileName().toString().endsWith(".tmp")));
        }
    }

    @Test
    public void savingTwiceOverwritesTheFirstSave() throws Exception {
        storage.saveAll(List.of(TestData.lostWallet(1, TestData.T0), TestData.lostWallet(2, TestData.T0)),
                new ArrayList<>(), new ArrayList<>());
        storage.saveAll(List.of(TestData.lostWallet(3, TestData.T0)), new ArrayList<>(), new ArrayList<>());
        List<LostReport> back = storage.loadReports();
        assertEquals(1, back.size());
        assertEquals(3, back.get(0).getItemId());
    }

    @Test
    public void everythingSurvivesASaveAndLoadRoundTrip() throws Exception {
        CsvStorage s = sample("valid");
        List<LostReport> reports = s.loadReports();
        List<FoundItem> items = s.loadFoundItems();
        List<Claim> claims = s.loadClaims(byId(reports), byIdF(items));

        storage.saveAll(reports, items, claims);

        List<LostReport> reports2 = storage.loadReports();
        List<FoundItem> items2 = storage.loadFoundItems();
        List<Claim> claims2 = storage.loadClaims(byId(reports2), byIdF(items2));

        assertEquals(reports.size(), reports2.size());
        assertEquals(items.size(), items2.size());
        assertEquals(claims.size(), claims2.size());
        for (LostReport r : reports) {
            LostReport r2 = byId(reports2).get(r.getItemId());
            assertEquals(r.getCategory(), r2.getCategory());
            assertEquals(r.getDescription(), r2.getDescription());
            assertEquals(r.getOccurredAt(), r2.getOccurredAt());
            assertEquals(r.getStatus(), r2.getStatus());
            assertEquals(r.getMatchedFoundId(), r2.getMatchedFoundId());
            assertEquals(r.getHolderName(), r2.getHolderName());
            assertEquals(r.getIdNumber(), r2.getIdNumber());
            assertEquals(r.getModel(), r2.getModel());
            assertEquals(r.getStudent(), r2.getStudent());
        }
        for (Claim c : claims) {
            Claim c2 = null;
            for (Claim x : claims2) if (x.getClaimId() == c.getClaimId()) c2 = x;
            assertEquals(c.getClaimStatus(), c2.getClaimStatus());
            assertEquals(c.getClaimAt(), c2.getClaimAt());
            assertEquals(c.getVerifyingWorker(), c2.getVerifyingWorker());
        }
    }

    @Test
    public void commasQuotesAndLineBreaksInTextSurviveARoundTrip() throws Exception {
        LostReport r = TestData.lost(1, ItemCategory.BAG, "navy, almost black",
                "bag with \"Ashesi\" sticker, and a note", "Hall 2, room 4", TestData.T0, TestData.AMA);
        storage.saveAll(List.of(r), new ArrayList<>(), new ArrayList<>());

        LostReport back = storage.loadReports().get(0);
        assertEquals("navy, almost black", back.getColor());
        assertEquals("bag with \"Ashesi\" sticker, and a note", back.getDescription());
        assertEquals("Hall 2, room 4", back.getLocation());
    }

    @Test
    public void lineBreaksInTextBecomeSpacesSoARecordStaysOnOneLine() throws Exception {
        LostReport r = TestData.lost(1, ItemCategory.BAG, "", "line one\nline two", "Gym", TestData.T0, TestData.AMA);
        storage.saveAll(List.of(r), new ArrayList<>(), new ArrayList<>());
        assertEquals("line one line two", storage.loadReports().get(0).getDescription());
        assertEquals(2, Files.readAllLines(dir.resolve("lost_reports.csv")).size());   // header + one record
    }

    @Test
    public void unicodeTextSurvives() throws Exception {
        LostReport r = TestData.lost(1, ItemCategory.BAG, "", "sac à dos, café ☕", "Gym", TestData.T0, TestData.AMA);
        storage.saveAll(List.of(r), new ArrayList<>(), new ArrayList<>());
        assertEquals("sac à dos, café ☕", storage.loadReports().get(0).getDescription());
    }

    @Test
    public void unlinkedItemsAndPendingClaimsRoundTripWithEmptyFields() throws Exception {
        LostReport r = TestData.lostWallet(1, TestData.T0);
        FoundItem f = TestData.foundWallet(2, TestData.T0.plusHours(1));
        Claim c = new Claim(1, r, f, TestData.T0.plusHours(2));
        storage.saveAll(List.of(r), List.of(f), List.of(c));

        LostReport r2 = storage.loadReports().get(0);
        FoundItem f2 = storage.loadFoundItems().get(0);
        assertFalse(r2.isLinked());
        assertFalse(f2.isLinked());
        Claim c2 = storage.loadClaims(byId(List.of(r2)), byIdF(List.of(f2))).get(0);
        assertNull(c2.getVerifyingWorker());
        assertEquals(ClaimStatus.PENDING, c2.getClaimStatus());
    }
}
