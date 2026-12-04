package lostfound.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import lostfound.enums.ItemStatus;
import lostfound.exceptions.TrackerException;
import lostfound.model.FoundItem;
import lostfound.service.Tracker;

/** Worker: record an item that has been handed in. */
public class LogFoundController implements ScreenController {
    @FXML private Label loggingAsLabel;
    @FXML private ItemFormController itemFormController; // from <fx:include fx:id="itemForm"> in the FXML

    private Session session;

    @Override
    public void setSession(Session session) {
        this.session = session;
        loggingAsLabel.setText("Logging as " + Formats.person(session.getWorker()));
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
            FoundItem item = new FoundItem(
                id,
                form.getCategory(),
                form.getColor(),
                form.getDescription(),
                form.getLocation(),
                form.getOccurredAt(),
                ItemStatus.FOUND,
                form.getHolderName(),
                form.getIdNumber(),
                form.getModel(),
                session.getWorker()
            );
            tracker.addFoundItem(item);
            session.save();
            form.clear();
            Dialogs.info("Found item saved", "The item has ID " + id + ".");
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
