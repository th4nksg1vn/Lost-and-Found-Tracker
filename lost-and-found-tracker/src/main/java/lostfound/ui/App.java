package lostfound.ui;

import java.nio.file.Path;

import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import lostfound.exceptions.StorageException;
import lostfound.storage.CsvStorage;
import lostfound.service.Tracker;
// ALOT of what I did in this folder was from youtube videos (thank you @thenewboston) and documentation.
// AI did assist with some minor errors like installing the dependency but was not used in actual development
// The fxml files were created using Scene Builder, using Seli's guide as a starting point

/**
 * Starts the app: applies the AtlantaFX theme, loads the CSV data, shows the sign-in screen.
 * Data is saved after every change (by the screens) and once more when the window closes.
 */
public class App extends Application {
    private static final Path DATA_DIR = Path.of("data");

    private Tracker tracker; // stays null if the user chose to quit because the data could not be loaded

    @Override
    public void start(Stage primaryStage) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet()); // Apply the AtlantaFX theme

        Tracker loaded = new Tracker(new CsvStorage(DATA_DIR));
        if (!loadData(loaded)) {
            Platform.exit();
            return;
        }
        this.tracker = loaded;

        Session session = new Session(loaded);
        Navigator navigator = new Navigator(primaryStage, session);
        session.setNavigator(navigator);

        primaryStage.setTitle("Lost & Found");
        primaryStage.setMinWidth(1280);
        primaryStage.setMinHeight(720);
        navigator.showLogin();
        primaryStage.show();
    }

    // save the files before closing
    @Override
    public void stop() {
        if (tracker == null) {
            return; // never overwrite files we could not read
        }
        try {
            tracker.save();
        } catch (StorageException e) {
            System.err.println("Could not save on exit: " + e.getMessage());
        }
    }

    // return false if the user chose to quit
    private boolean loadData(Tracker target) {
        try {
            target.load();
            return true;
        } catch (StorageException e) {  // missing files are fine: empty start
            ButtonType quit = new ButtonType("Quit", ButtonBar.ButtonData.CANCEL_CLOSE);
            ButtonType startEmpty = new ButtonType("Start empty", ButtonBar.ButtonData.OK_DONE);

            Alert alert = new Alert(Alert.AlertType.ERROR, Messages.text(e) + "\n\nIf you start empty, the unreadable files will be overwritten " + "the next time something is saved.", quit, startEmpty);
            alert.setHeaderText(Messages.title(e));
            return alert.showAndWait().filter(button -> button == startEmpty).isPresent();
        }
    }
}
