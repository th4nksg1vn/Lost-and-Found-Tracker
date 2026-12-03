module lostfound {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires atlantafx.base;
    
    opens lostfound.ui to javafx.fxml;
    exports lostfound.ui;
}
