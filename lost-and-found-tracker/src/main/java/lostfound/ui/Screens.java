package lostfound.ui;

import java.io.IOException;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

/** Loads a screen's FXML file (from the fxml folder next to this class) and hands its controller the session. */
public final class Screens {

    /** A loaded screen: its visual root and its controller. */
    public static final class Screen {
        private final Parent root;
        private final ScreenController controller;

        Screen(Parent root, ScreenController controller) {
            this.root = root;
            this.controller = controller;
        }

        public Parent getRoot() { return root; }
        public ScreenController getController() { return controller; }
    }

    private Screens() { }

    /** @param name the FXML file name without the extension, e.g. "Login" loads fxml/Login.fxml */
    public static Screen load(String name, Session session) {
        URL url = Screens.class.getResource("fxml/" + name + ".fxml");
        if (url == null) {
            throw new IllegalStateException("Missing screen file: fxml/" + name + ".fxml "
                    + "(is the build copying .fxml files next to the classes?)");
        }
        FXMLLoader loader = new FXMLLoader(url);
        try {
            Parent root = loader.load();
            ScreenController controller = loader.getController();
            controller.setSession(session);
            return new Screen(root, controller);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load screen " + name + ": " + e.getMessage(), e);
        }
    }
}
