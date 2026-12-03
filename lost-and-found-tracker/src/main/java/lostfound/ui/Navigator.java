package lostfound.ui;

import javafx.scene.Scene;
import javafx.stage.Stage;

/** Switches the whole window between the sign-in screen and the main window. */
public class Navigator {
    private final Stage stage;
    private final Session session;

    public Navigator(Stage stage, Session session) {
        this.stage = stage;
        this.session = session;
    }

    public void showLogin() {
        show(Screens.load("Login", session));
    }

    /** Call after session.signIn(...). */
    public void showMain() {
        show(Screens.load("Main", session));
    }

    private void show(Screens.Screen screen) {
        if (stage.getScene() == null) {
            stage.setScene(new Scene(screen.getRoot(), 1100, 700));
        } else {
            stage.getScene().setRoot(screen.getRoot());
        }
        screen.getController().onShow();
    }
}
