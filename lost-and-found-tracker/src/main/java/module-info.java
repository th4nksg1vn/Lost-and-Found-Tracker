module lostfound {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens lostfound.ui to javafx.fxml;
    exports lostfound.ui;
}
