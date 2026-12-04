package lostfound.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Step 1: "I'm a student" / "I'm a worker". 
 * Step 2: enter an ID and a name.
*/
public class LoginController implements ScreenController {
    @FXML private VBox roleChoiceBox;
    @FXML private VBox identityBox;
    @FXML private Label identityTitle;
    @FXML private TextField idField;
    @FXML private TextField nameField;
    @FXML private Label errorLabel;

    private Session session;
    private Session.Role chosen;

    @Override
    public void setSession(Session session) {
        this.session = session;
    }

    @Override
    public void onShow() {
        idField.clear();
        nameField.clear();
        errorLabel.setText("");
        showStep(false);
    }

    @FXML
    private void onStudent() {
        choose(Session.Role.STUDENT, "Welcome, student");
    }

    @FXML
    private void onWorker() {
        choose(Session.Role.WORKER, "Welcome, worker");
    }

    @FXML
    private void onBack() {
        errorLabel.setText("");
        showStep(false);
    }

    @FXML
    private void onContinue() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        if (id.isEmpty() || name.isEmpty()) {
            errorLabel.setText("Please enter both your ID and your name.");
            return;
        }
        try {
            session.signIn(chosen, id, name);
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
            return;
        }
        session.getNavigator().showMain();
    }

    private void choose(Session.Role role, String title) {
        chosen = role;
        identityTitle.setText(title);
        errorLabel.setText("");
        showStep(true);
        idField.requestFocus();
    }

    private void showStep(boolean identityStep) {
        identityBox.setVisible(identityStep);
        identityBox.setManaged(identityStep);
        roleChoiceBox.setVisible(!identityStep);
        roleChoiceBox.setManaged(!identityStep);
    }
}
