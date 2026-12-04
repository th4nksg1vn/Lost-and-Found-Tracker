package lostfound.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.ItemNotFoundException;
import lostfound.exceptions.TrackerException;
import lostfound.model.Claim;
import lostfound.model.FoundItem;
import lostfound.model.LostReport;

/** Worker: run the matching, look at each pair side by side, and file a claim for a pair. */
public class MatchesController implements ScreenController {
    @FXML private Label resultLabel;
    @FXML private TableView<LostReport> pairTable;
    @FXML private TableColumn<LostReport, String> reportIdColumn;
    @FXML private TableColumn<LostReport, String> studentColumn;
    @FXML private TableColumn<LostReport, String> reportColumn;
    @FXML private TableColumn<LostReport, String> foundIdColumn;
    @FXML private TableColumn<LostReport, String> foundColumn;
    @FXML private TextArea reportDetailArea;
    @FXML private TextArea foundDetailArea;
    @FXML private Button fileClaimButton;

    private Session session;

    @FXML
    private void initialize() {
        reportIdColumn.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getItemId()));
        studentColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudent().getName()));
        reportColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.describe(c.getValue())));
        foundIdColumn.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getMatchedFoundId()));
        foundColumn.setCellValueFactory(c -> {
            FoundItem found = foundFor(c.getValue());
            return new SimpleStringProperty(found == null ? "" : Formats.describe(found));
        });
        pairTable.getColumns().forEach(column -> column.setSortable(false));
        pairTable.setPlaceholder(new Label("No matched pairs. Press \"Run matching\" to look for them."));
        pairTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> showPair(newValue));
        showPair(null);
    }

    @Override
    public void setSession(Session session) {
        this.session = session;
    }

    @Override
    public void onShow() {
        resultLabel.setText("");
        refresh();
    }

    @FXML
    private void onRunMatching() {
        try {
            int pairs = session.getTracker().runMatching();
            session.save();
            resultLabel.setText(pairs == 0 ? "No new pairs found."
                    : pairs + (pairs == 1 ? " new pair found." : " new pairs found."));
            refresh();
        } catch (TrackerException e) {
            Dialogs.error(e);
        }
    }

    @FXML
    private void onFileClaim() {
        LostReport report = pairTable.getSelectionModel().getSelectedItem();
        if (report == null) {
            return;
        }
        if (!Dialogs.confirm("File a claim?", "File a claim for " + Formats.person(report.getStudent())
                + " on found item #" + report.getMatchedFoundId()
                + ".\n\nYou will still need to verify it on the Claims screen.")) 
        {
            return;
        }
        try {
            Claim claim = session.getTracker().fileClaim(report.getItemId(), report.getMatchedFoundId());
            session.save();
            resultLabel.setText("Claim " + claim.getClaimId() + " filed. Verify it on the Claims screen.");
            refresh();
        } catch (TrackerException e) {
            Dialogs.error(e);
        }
    }

    private void refresh() {
        if (session == null) {
            return;
        }
        java.util.List<LostReport> pairs = new java.util.ArrayList<>();
        for (LostReport report : session.getTracker().getLostReports()) {
            if (report.getStatus() == ItemStatus.MATCHED) {
                pairs.add(report);
            }
        }
        pairTable.setItems(FXCollections.observableArrayList(pairs));
        showPair(pairTable.getSelectionModel().getSelectedItem());
    }

    private FoundItem foundFor(LostReport report) {
        try {
            return session.getTracker().findFoundItem(report.getMatchedFoundId());
        } catch (ItemNotFoundException e) {
            return null;
        }
    }

    private void showPair(LostReport report) {
        FoundItem found = report == null ? null : foundFor(report);
        reportDetailArea.setText(report == null ? "Select a pair to compare it." : Formats.details(report));
        foundDetailArea.setText(found == null ? "" : Formats.details(found));
        fileClaimButton.setDisable(report == null);
    }
}
