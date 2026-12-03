package lostfound.ui;

import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.util.StringConverter;
import lostfound.enums.ItemStatus;
import lostfound.enums.SortField;
import lostfound.exceptions.TrackerException;
import lostfound.model.Item;
import lostfound.model.Student;

/** Both roles: list, search, sort and filter every lost report and found item. Workers can also remove items. */
public class BrowseController implements ScreenController {
    private static final String ALL_STATUSES = "All statuses";

    @FXML private TextField searchField;
    @FXML private ComboBox<ItemFilter.TypeFilter> typeBox;
    @FXML private ComboBox<String> statusBox;
    @FXML private ComboBox<SortField> sortBox;
    @FXML private CheckBox mineOnlyCheck;
    @FXML private TableView<Item> itemTable;
    @FXML private TableColumn<Item, String> idColumn;
    @FXML private TableColumn<Item, String> kindColumn;
    @FXML private TableColumn<Item, String> categoryColumn;
    @FXML private TableColumn<Item, String> colorColumn;
    @FXML private TableColumn<Item, String> locationColumn;
    @FXML private TableColumn<Item, String> dateColumn;
    @FXML private TableColumn<Item, String> statusColumn;
    @FXML private TextArea detailArea;
    @FXML private Button removeButton;
    @FXML private Label countLabel;

    private Session session;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getItemId())));
        kindColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.kind(c.getValue())));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.category(c.getValue().getCategory())));
        colorColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getColor()));
        locationColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLocation()));
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.dateTime(c.getValue().getOccurredAt())));
        statusColumn.setCellValueFactory(c -> new SimpleStringProperty(Formats.status(c.getValue().getStatus())));
        itemTable.getColumns().forEach(column -> column.setSortable(false));     // sorting is done by the "Sort by" box
        itemTable.setPlaceholder(new Label("No items to show."));

        typeBox.getItems().setAll(ItemFilter.TypeFilter.values());
        typeBox.setValue(ItemFilter.TypeFilter.ALL);

        statusBox.getItems().add(ALL_STATUSES);
        for (ItemStatus status : ItemStatus.values()) {
            statusBox.getItems().add(Formats.status(status));
        }
        statusBox.getSelectionModel().selectFirst();

        sortBox.getItems().setAll(SortField.values());
        sortBox.setConverter(new StringConverter<SortField>() {
            @Override
            public String toString(SortField field) {
                return field == null ? "" : Formats.sortField(field);
            }

            @Override
            public SortField fromString(String text) {
                return null;
            }
        });
        sortBox.setValue(SortField.ITEM_ID);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> refresh());
        typeBox.valueProperty().addListener((obs, oldValue, newValue) -> refresh());
        statusBox.valueProperty().addListener((obs, oldValue, newValue) -> refresh());
        sortBox.valueProperty().addListener((obs, oldValue, newValue) -> refresh());
        mineOnlyCheck.selectedProperty().addListener((obs, oldValue, newValue) -> refresh());
        itemTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> showDetails(newValue));
        showDetails(null);
    }

    @Override
    public void setSession(Session session) {
        this.session = session;
        mineOnlyCheck.setVisible(session.isStudent());
        mineOnlyCheck.setManaged(session.isStudent());
        removeButton.setVisible(session.isWorker());
        removeButton.setManaged(session.isWorker());
    }

    @Override
    public void onShow() {
        refresh();
    }

    @FXML
    private void onRemove() {
        Item item = itemTable.getSelectionModel().getSelectedItem();
        if (item == null) {
            return;
        }
        if (!Dialogs.confirm("Remove this item?", Formats.describe(item)
                + "\n\nIf it is paired with another item, that one goes back to waiting for a match.")) {
            return;
        }
        try {
            session.getTracker().removeItem(item.getItemId());
            session.save();
            refresh();
        } catch (TrackerException e) {
            Dialogs.error(e);
        }
    }

    private void refresh() {
        if (session == null) {
            return;                                  // listeners fire while the FXML is loading
        }
        Item selected = itemTable.getSelectionModel().getSelectedItem();
        int selectedId = selected == null ? -1 : selected.getItemId();

        Student onlyStudent = session.isStudent() && mineOnlyCheck.isSelected() ? session.getStudent() : null;
        List<Item> items = ItemFilter.apply(session.getTracker(), searchField.getText(), sortBox.getValue(),
                typeBox.getValue(), selectedStatus(), onlyStudent);

        itemTable.setItems(FXCollections.observableArrayList(items));
        for (Item item : items) {
            if (item.getItemId() == selectedId) {
                itemTable.getSelectionModel().select(item);
                break;
            }
        }
        countLabel.setText(items.size() == 1 ? "1 item" : items.size() + " items");
        showDetails(itemTable.getSelectionModel().getSelectedItem());
    }

    private ItemStatus selectedStatus() {
        int index = statusBox.getSelectionModel().getSelectedIndex();
        return index <= 0 ? null : ItemStatus.values()[index - 1];
    }

    private void showDetails(Item item) {
        detailArea.setText(item == null ? "Select an item to see its details." : Formats.details(item));
        boolean removable = item != null
                && item.getStatus() != ItemStatus.CLAIMED && item.getStatus() != ItemStatus.RELEASED;
        removeButton.setDisable(!removable);
    }
}
