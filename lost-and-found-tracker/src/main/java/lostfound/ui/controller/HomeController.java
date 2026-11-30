package lostfound.ui.controller;

import lostfound.ui.App;

import java.io.IOException;
import javafx.fxml.FXML;

public class HomeController {

    @FXML
    private void switchToOther() throws IOException {
        App.setRoot("home");
    }
}
