package lostfound.ui;

import java.util.HashMap;
import java.util.Map;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

/** The window after sign-in: a sidebar that depends on the role, and the screen that is currently open. */
public class MainController implements ScreenController {
    @FXML private Label userLabel;
    @FXML private Label roleLabel;
    @FXML private ToggleButton reportButton;
    @FXML private ToggleButton logButton;
    @FXML private ToggleButton browseButton;
    @FXML private ToggleButton matchesButton;
    @FXML private ToggleButton claimsButton;
    @FXML private StackPane contentPane;

    private Session session;
    private final Map<String, Screens.Screen> screens = new HashMap<>();

    @FXML
    private void initialize() {
        ToggleGroup group = new ToggleGroup();
        for (ToggleButton button : new ToggleButton[] {reportButton, logButton, browseButton, matchesButton, claimsButton}) {
            button.setToggleGroup(group);
        }
        // clicking the selected button again must not leave the sidebar with nothing selected
        group.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null && oldToggle != null) {
                oldToggle.setSelected(true);
            }
        });
    }

    @Override
    public void setSession(Session session) {
        this.session = session;
        userLabel.setText(Formats.person(session.getUser()));
        roleLabel.setText(session.isStudent() ? "Student" : "Worker");
        show(reportButton, session.isStudent());
        show(logButton, session.isWorker());
        show(matchesButton, session.isWorker());
        show(claimsButton, session.isWorker());
    }

    @Override
    public void onShow() {
        if (session.isStudent()) {
            open("ReportLost", reportButton);
        } else {
            open("Browse", browseButton);
        }
    }

    @FXML private void onShowReport()  { open("ReportLost", reportButton); }
    @FXML private void onShowLog()     { open("LogFound", logButton); }
    @FXML private void onShowBrowse()  { open("Browse", browseButton); }
    @FXML private void onShowMatches() { open("Matches", matchesButton); }
    @FXML private void onShowClaims()  { open("Claims", claimsButton); }

    @FXML
    private void onSignOut() {
        session.signOut();
        session.getNavigator().showLogin();
    }

    private void open(String name, ToggleButton button) {
        button.setSelected(true);
        Screens.Screen screen = screens.computeIfAbsent(name, n -> Screens.load(n, session));
        contentPane.getChildren().setAll(screen.getRoot());
        screen.getController().onShow();
    }

    private static void show(ToggleButton button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
    }
}
