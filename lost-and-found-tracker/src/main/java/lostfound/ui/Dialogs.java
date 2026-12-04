package lostfound.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;

/** Every message the user sees goes through here, so no exception ever reaches the user as a crash. */
public final class Dialogs {
    private Dialogs() {
        // No implementation. This class should NOT be instantiated
        // Other classes will have something similar so I won't comment on those
    }

    // Shows the right title and explanation for any exception (see Messages)
    public static void error(Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lost & Found");
        alert.setHeaderText(Messages.title(e));
        alert.setContentText(Messages.text(e));
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    // A confirmation after something worked, e.g. "Report saved, ID 12".
    public static void info(String header, String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Lost & Found");
        alert.setHeaderText(header);
        alert.setContentText(text);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    // returns if the user pressed OK or not
    public static boolean confirm(String header, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Lost & Found");
        alert.setHeaderText(header);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }
}
