package lostfound.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import lostfound.enums.ItemCategory;

/**
 * The item fields shared by "Report lost item" and "Log found item" (ItemForm.fxml is included in both).
 * It checks the input and shows a message under the form; Tracker checks everything again.
 */
public class ItemFormController {
    @FXML private ComboBox<ItemCategory> categoryBox;
    @FXML private TextField colorField;
    @FXML private TextArea descriptionArea;
    @FXML private TextField locationField;
    @FXML private DatePicker datePicker;
    @FXML private Spinner<Integer> hourSpinner;
    @FXML private Spinner<Integer> minuteSpinner;
    @FXML private VBox idCardBox;
    @FXML private TextField holderNameField;
    @FXML private TextField idNumberField;
    @FXML private VBox mobileBox;
    @FXML private TextField modelField;
    @FXML private Label errorLabel;

    @FXML
    private void initialize() {
        categoryBox.getItems().setAll(ItemCategory.values());
        categoryBox.setConverter(new StringConverter<ItemCategory>() {
            @Override
            public String toString(ItemCategory category) {
                return category == null ? "" : Formats.category(category);
            }

            @Override
            public ItemCategory fromString(String text) {
                return null;
            }
        });
        categoryBox.valueProperty().addListener((obs, oldValue, newValue) -> updateExtraFields());

        // nothing in the future can be picked
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isAfter(LocalDate.now()));
            }
        });

        hourSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 23, 12));
        minuteSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0));
        commitWhenFocusLost(hourSpinner);
        commitWhenFocusLost(minuteSpinner);

        clear();
    }

    /** Empties the form, ready for the next item. */
    public void clear() {
        categoryBox.setValue(null);
        colorField.clear();
        descriptionArea.clear();
        locationField.clear();
        holderNameField.clear();
        idNumberField.clear();
        modelField.clear();
        LocalDateTime now = LocalDateTime.now();
        datePicker.setValue(now.toLocalDate());
        hourSpinner.getValueFactory().setValue(now.getHour());
        minuteSpinner.getValueFactory().setValue(now.getMinute());
        errorLabel.setText("");
        updateExtraFields();
    }

    /** Checks the input. Shows the first problem under the form and returns false, or returns true if all is well. */
    public boolean validate() {
        String problem = findProblem();
        errorLabel.setText(problem == null ? "" : problem);
        return problem == null;
    }

    public ItemCategory getCategory() { return categoryBox.getValue(); }
    public String getColor() { return colorField.getText(); }
    public String getDescription() { return descriptionArea.getText(); }
    public String getLocation() { return locationField.getText(); }

    public LocalDateTime getOccurredAt() {
        return LocalDateTime.of(datePicker.getValue(),
                LocalTime.of(hourSpinner.getValue(), minuteSpinner.getValue()));
    }

    /** Only returned for ID cards, otherwise null (hidden fields may still hold old text). */
    public String getHolderName() { return getCategory() == ItemCategory.ID_CARD ? holderNameField.getText() : null; }
    public String getIdNumber() { return getCategory() == ItemCategory.ID_CARD ? idNumberField.getText() : null; }

    /** Only returned for mobile devices, otherwise null. */
    public String getModel() { return getCategory() == ItemCategory.MOBILE_DEVICE ? modelField.getText() : null; }

    private String findProblem() {
        ItemCategory category = getCategory();
        if (category == null) return "Please choose a category.";
        if (locationField.getText().isBlank()) return "Please enter a location.";
        if (datePicker.getValue() == null) return "Please choose a date.";
        if (getOccurredAt().isAfter(LocalDateTime.now())) return "The date and time cannot be in the future.";
        if (category == ItemCategory.ID_CARD
                && holderNameField.getText().isBlank() && idNumberField.getText().isBlank()) {
            return "For an ID card, enter the ID number or the holder's name.";
        }
        if (category == ItemCategory.MOBILE_DEVICE && modelField.getText().isBlank()) {
            return "For a mobile device, enter the model.";
        }
        return null;
    }

    private void updateExtraFields() {
        boolean idCard = getCategory() == ItemCategory.ID_CARD;
        boolean mobile = getCategory() == ItemCategory.MOBILE_DEVICE;
        idCardBox.setVisible(idCard);
        idCardBox.setManaged(idCard);
        mobileBox.setVisible(mobile);
        mobileBox.setManaged(mobile);
    }

    /** A typed number in a spinner is only applied on Enter, so apply it when the user clicks away. */
    private static void commitWhenFocusLost(Spinner<Integer> spinner) {
        spinner.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                spinner.increment(0);
            }
        });
    }
}
