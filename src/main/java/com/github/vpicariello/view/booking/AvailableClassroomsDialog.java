package com.github.vpicariello.view.booking;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import java.time.format.ResolverStyle;

import java.net.URL;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal dialog for searching available classrooms in a date and time interval.
 */
public class AvailableClassroomsDialog extends Dialog<Void>  {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final DatePicker datePicker;
    private final ComboBox<String> startHourBox;
    private final ComboBox<String> endHourBox;
    private final TextField minCapacityField;
    private final Button searchButton;
    private final Label errorLabel;
    private final Label statusLabel;
    private final AvailableClassroomsTable table;
    private final Button closeButton;

    public AvailableClassroomsDialog() {
        setTitle("Cerca aule libere");
        setResizable(true);

        loadStylesheet("/styles/booking-dialog.css");
        loadStylesheet("/styles/available-classrooms.css");

        ButtonType closeType = new ButtonType("Chiudi", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().add(closeType);
        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+C");
        }
        this.closeButton = (Button) getDialogPane().lookupButton(closeType);
        closeButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(closeButton, false);
        closeButton.setMinWidth(Region.USE_PREF_SIZE);

        List<String> timeSlots = buildTimeSlots();

        this.datePicker = createWeekdayDatePicker();
        this.startHourBox = createTimeBox(timeSlots, "09:00");
        this.endHourBox = createTimeBox(timeSlots, "11:00");

        this.minCapacityField = new TextField();
        minCapacityField.setPromptText("Opzionale");
        minCapacityField.setPrefWidth(110);
        minCapacityField.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,5}") ? change : null
        ));

        this.searchButton = new Button("Cerca", new FontIcon(Feather.FTH_SEARCH));
        searchButton.getStyleClass().add("available-search-button");
        searchButton.setMinWidth(Region.USE_PREF_SIZE);

        HBox filterBox = new HBox(12,
                createFieldColumn("Data", datePicker),
                createFieldColumn("Ora inizio", startHourBox),
                createFieldColumn("Ora fine", endHourBox),
                createFieldColumn("Capienza min.", minCapacityField),
                createSearchButtonBox(searchButton)
        );
        filterBox.setAlignment(Pos.BOTTOM_LEFT);
        filterBox.getStyleClass().add("available-filter-box");

        this.errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        this.statusLabel = new Label();
        statusLabel.getStyleClass().add("available-status-label");
        statusLabel.setWrapText(true);
        statusLabel.setMinHeight(Region.USE_PREF_SIZE);
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        this.table = new AvailableClassroomsTable();
        table.setPrefHeight(300);
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox content = new VBox(12, filterBox, errorLabel, statusLabel, table);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(780);
        content.setMinHeight(460);

        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);

        datePicker.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (errorLabel.isVisible()) {
                setErrorMessage("");
            }
        });
        startHourBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (errorLabel.isVisible()) {
                setErrorMessage("");
            }
        });
        endHourBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (errorLabel.isVisible()) {
                setErrorMessage("");
            }
        });
        minCapacityField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (errorLabel.isVisible()) {
                setErrorMessage("");
            }
        });
    }

    private void loadStylesheet(String path) {
        URL url = getClass().getResource(path);
        if (url != null) {
            getDialogPane().getStylesheets().add(url.toExternalForm());
        }
    }

    private VBox createFieldColumn(String labelText, Region control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(4, label, control);
        box.setAlignment(Pos.BOTTOM_LEFT);
        return box;
    }

    private VBox createSearchButtonBox(Button button) {
        VBox box = new VBox(button);
        box.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private DatePicker createWeekdayDatePicker() {
        DatePicker picker = new DatePicker();
        picker.setPrefWidth(155);
        picker.setPromptText("gg/mm/aaaa");

        picker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FORMATTER.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FORMATTER);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });

        // Disable weekends in the calendar popup
        picker.setDayCellFactory(dp -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(false);
                getStyleClass().remove("weekend-day-cell");
                if (empty || item == null) {
                    return;
                }
                DayOfWeek day = item.getDayOfWeek();
                if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
                    setDisable(true);
                    getStyleClass().add("weekend-day-cell");
                }
            }
        });

        return picker;
    }

    private ComboBox<String> createTimeBox(List<String> slots, String defaultValue) {
        ComboBox<String> box = new ComboBox<>();
        box.getItems().addAll(slots);
        box.setValue(defaultValue);
        box.setPrefWidth(115);
        return box;
    }

    private List<String> buildTimeSlots() {
        List<String> slots = new ArrayList<>();
        for (int hour = 8; hour <= 20; hour++) {
            for (int min = 0; min < 60; min += 15) {
                if (hour == 20 && min > 0) {
                    break;
                }
                slots.add(String.format("%02d:%02d", hour, min));
            }
        }
        return slots;
    }

    public void reset(LocalDate defaultDate) {
        reset(defaultDate, "09:00", "11:00");
    }

    public void reset(LocalDate defaultDate, String defaultStartHour, String defaultEndHour) {
        datePicker.setValue(defaultDate);
        datePicker.getEditor().setText(defaultDate == null ? "" : DATE_FORMATTER.format(defaultDate));
        startHourBox.setValue(startHourBox.getItems().contains(defaultStartHour) ? defaultStartHour : "09:00");
        endHourBox.setValue(endHourBox.getItems().contains(defaultEndHour) ? defaultEndHour : "11:00");
        minCapacityField.setText("");
        setErrorMessage("");
        setStatusMessage("");
        table.clearRows();
        table.setEmptyMessage("Seleziona data e fascia oraria per cercare le aule disponibili.");
    }

    public void setErrorMessage(String message) {
        String text = message == null ? "" : message;
        errorLabel.setText(text);
        boolean hasText = !text.isEmpty();
        errorLabel.setVisible(hasText);
        errorLabel.setManaged(hasText);
    }

    public void setStatusMessage(String message) {
        String text = message == null ? "" : message;
        statusLabel.setText(text);
        boolean hasText = !text.isEmpty();
        statusLabel.setVisible(hasText);
        statusLabel.setManaged(hasText);
    }

    public void closeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().hide();
        }
    }

    public DatePicker getDatePicker() {
        return datePicker;
    }

    public ComboBox<String> getStartHourBox() {
        return startHourBox;
    }

    public ComboBox<String> getEndHourBox() {
        return endHourBox;
    }

    public TextField getMinCapacityField() {
        return minCapacityField;
    }

    public Button getSearchButton() {
        return searchButton;
    }

    public Button getCloseButton() {
        return closeButton;
    }

    public AvailableClassroomsTable getTable() {
        return table;
    }
}
