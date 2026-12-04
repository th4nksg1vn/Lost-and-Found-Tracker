package lostfound.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.TrackerException;
import lostfound.model.LostReport;
import lostfound.service.Tracker;

/** Student: create a lost report. */
public class ReportLostController implements ScreenController {
    @FXML private Label reportingAsLabel;
    @FXML private ItemFormController itemFormController; // from <fx:include fx:id="itemForm"> in the FXML

    private Session session;

    @Override
    public void setSession(Session session) {
        this.session = session;
        reportingAsLabel.setText("Reporting as " + Formats.person(session.getStudent()));
    }

    @FXML
    private void onSubmit() {
        if (!itemFormController.validate()) {
            return;
        }
        ItemFormController form = itemFormController;
        try {
            Tracker tracker = session.getTracker();
            int id = tracker.generateItemId();
            LostReport report = new LostReport(
                id,
                form.getCategory(),
                form.getColor(),
                form.getDescription(),
                form.getLocation(),
                form.getOccurredAt(),
                ItemStatus.REPORTED,
                form.getHolderName(),
                form.getIdNumber(),
                form.getModel(),
                session.getStudent()
            );
            tracker.addLostReport(report);
            session.save();
            form.clear();
            Dialogs.info("Report saved", "Your lost report has ID " + id + ". A worker will look for a match.");
        }
        catch (TrackerException e) {
            Dialogs.error(e);
        }
    }

    @FXML
    private void onClear() {
        itemFormController.clear();
    }
}
