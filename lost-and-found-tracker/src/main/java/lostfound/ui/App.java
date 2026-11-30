package lostfound.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import java.net.URL;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application{
    
    private static Scene scene; // The current Scene being shown

    @Override
    public void start(Stage primaryStage) throws IOException{
        /**
         * Read the fxml file for the home scene,
         * set the title
         * and set the stage to show that scene
         */
        scene = new Scene(loadFXML("home"), 1280, 720);
        primaryStage.setTitle("Lost and Found Tracker");
        primaryStage.setResizable(false); //Disallow resizing
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void setRoot(String fxmlFile) throws IOException{
        /**
         * Change the scene to another
        */
        scene.setRoot(loadFXML(fxmlFile));
    }

    private static Parent loadFXML(String fileName) throws IOException{
        /** Attempt to read the fxml file
        *   the parsed file should return a single FlowPane, HBox, etc. (They are children of Parent)
        */
        String rawFileName = fileName.endsWith(".fxml") ? fileName : (fileName + ".fxml");
        String rawResourcePath = "/lostfound/fxml/" + rawFileName;

        URL fxmlUrl = App.class.getResource(rawResourcePath);
        if (fxmlUrl == null) {
            throw new IOException("Could not find FXML resource: " + rawResourcePath);
        }

        FXMLLoader fxLoader = new FXMLLoader(fxmlUrl);
        return fxLoader.load();
    }
}
