package lostfound.ui;

/** Implemented by every screen's controller so the app can hand it the session and tell it when it is shown. */
public interface ScreenController {
    /** Called once, straight after the FXML file is loaded. */
    void setSession(Session session);

    /** Called every time the screen becomes visible: refresh whatever it shows. */
    default void onShow() { }
}
