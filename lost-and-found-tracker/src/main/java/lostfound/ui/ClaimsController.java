package lostfound.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import lostfound.enums.ClaimStatus;
import lostfound.exceptions.TrackerException;
import lostfound.model.Claim;

/** Worker: review claims, compare the report with the found item, then verify, reject or release. */
public class ClaimsController implements ScreenController {
    private static final String ALL_STATUSES = "All statuses";

    /** Something that changes the tracker and may fail with a rule exception. */
    private interface Action {
        void run() throws TrackerException;
    }

    @FXML private ComboBox<String> statusBox;
    @FXML private TableView<Claim> claimTable;
    @FXML private TableColumn<Claim, String> idColumn;
    @FXML private TableColumn<Claim, String> dateColumn;
    @FXML private TableColumn<Claim, String> statusColumn;
    @FXML private TableColumn<Claim, String> studentColumn;
    @FXML private TableColumn<Claim, String> reportColumn;
    @FXML private TableColumn<Claim, String> foundColumn;
    @FXML private TableColumn<Claim, String> verifiedByColumn;
    @FXML private Label claimantLabel;
    @FXML private TextArea reportDetailArea;
    @FXML private TextArea foundDetailArea;
    @FXML private Button verifyButton;
    @FXML private Button rejectButton;
    @FXML private Button releaseButton;
    @FXML private Label countLabel;

    private Session session;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getClaimId()));
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.dateTime(c.getValue().getClaimAt())));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.claimStatus(c.getValue().getClaimStatus())));
        studentColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getClaimMaker().getName()));
        reportColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.describe(c.getValue().getLostReport())));
        foundColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.describe(c.getValue().getFoundItem())));
        verifiedByColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getVerifyingWorker() == null ? "-" : c.getValue().getVerifyingWorker().getName()));
        claimTable.getColumns().forEach(column -> column.setSortable(false));
        claimTable.setPlaceholder(new Label("No claims to show."));

        statusBox.getItems().add(ALL_STATUSES);
        for (ClaimStatus status : ClaimStatus.values()) {
            statusBox.getItems().add(Formats.claimStatus(status));
        }
        statusBox.getSelectionModel().selectFirst();

        statusBox.valueProperty().addListener((obs, oldValue, newValue) -> refresh());
        claimTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> showClaim(newValue));
        showClaim(null);
    }

    @Override
    public void setSession(Session session) {
        this.session = session;
    }

    @Override
    public void onShow() {
        refresh();
    }

    @FXML
    private void onVerify() {
        Claim claim = claimTable.getSelectionModel().getSelectedItem();
        if (claim != null) {
            act(() -> session.getTracker().verifyClaim(claim.getClaimId(), session.getWorker()));
        }
    }

    @FXML
    private void onReject() {
        Claim claim = claimTable.getSelectionModel().getSelectedItem();
        if (claim != null && Dialogs.confirm("Reject this claim?",
                "Both the report and the found item go back to waiting for a match. The claim stays in the list as a record.")) {
            act(() -> session.getTracker().rejectClaim(claim.getClaimId(), session.getWorker()));
        }
    }

    @FXML
    private void onRelease() {
        Claim claim = claimTable.getSelectionModel().getSelectedItem();
        if (claim != null && Dialogs.confirm("Hand the item over?",
                "Release found item #" + claim.getFoundItem().getItemId() + " to "
                        + Formats.person(claim.getClaimMaker()) + ". This cannot be undone.")) {
            act(() -> session.getTracker().releaseClaim(claim.getClaimId()));
        }
    }

    /** Runs the change, saves, and refreshes; any rule failure becomes a dialog. */
    private void act(Action action) {
        try {
            action.run();
            session.save();
            refresh();
        } catch (TrackerException e) {
            Dialogs.error(e);
        }
    }

    private void refresh() {
        if (session == null) {
            return;
        }
        Claim selected = claimTable.getSelectionModel().getSelectedItem();
        int selectedId = selected == null ? -1 : selected.getClaimId();

        List<Claim> shown = new ArrayList<>();
        ClaimStatus filter = selectedStatus();
        for (Claim claim : session.getTracker().getClaims()) {
            if (filter == null || claim.getClaimStatus() == filter) {
                shown.add(claim);
            }
        }
        Collections.reverse(shown);                  // newest first
        claimTable.setItems(FXCollections.observableArrayList(shown));
        for (Claim claim : shown) {
            if (claim.getClaimId() == selectedId) {
                claimTable.getSelectionModel().select(claim);
                break;
            }
        }
        countLabel.setText(shown.size() == 1 ? "1 claim" : shown.size() + " claims");
        showClaim(claimTable.getSelectionModel().getSelectedItem());
    }

    private ClaimStatus selectedStatus() {
        int index = statusBox.getSelectionModel().getSelectedIndex();
        return index <= 0 ? null : ClaimStatus.values()[index - 1];
    }

    private void showClaim(Claim claim) {
        claimantLabel.setText(claim == null ? "Select a claim to review it." : "Claimed by " + Formats.person(claim.getClaimMaker()));
        reportDetailArea.setText(claim == null ? "" : Formats.details(claim.getLostReport()));
        foundDetailArea.setText(claim == null ? "" : Formats.details(claim.getFoundItem()));
        boolean pending = claim != null && claim.getClaimStatus() == ClaimStatus.PENDING;
        verifyButton.setDisable(!pending);
        rejectButton.setDisable(!pending);
        releaseButton.setDisable(claim == null || claim.getClaimStatus() != ClaimStatus.VERIFIED);
    }
}
