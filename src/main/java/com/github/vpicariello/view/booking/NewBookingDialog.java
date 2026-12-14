package com.github.vpicariello.view.booking;

import java.net.URL;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import javafx.util.StringConverter;

/**
 * @brief Modal dialog for creating a single or recurring booking (UC12, UC13).
 *
 * Passive View component in Italian (`dd/MM/yyyy`, `HH:MM`, NF1, NF3) with
 * weekends disabled (FI3.9) and accessors for `BookingPaneController`.
 *
 * @author Flavia
 */
public class NewBookingDialog extends Dialog<Void> {
    //Extends Dialog<Void> (Passive View): returns no model object; the controller reads fields using getters before closing.

    //Italian date format required by NF3 (gg/mm/aaaa).
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    //Admitted booking weekdays (Monday to Friday, FI3.9).
    private static final DayOfWeek[] WEEKDAYS = {DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY};
    //Short Italian weekday labels shown on the Mon-Fri checkboxes (e.g., "Lun").
    private static final String[] WEEKDAY_SHORT = {"Lun", "Mar", "Mer", "Gio", "Ven"};
    //Full Italian weekday labels shown in the per-day custom time rows.
    private static final String[] WEEKDAY_FULL = {"Lunedì", "Martedì", "Mercoledì", "Giovedì", "Venerdì"};
    //Closed set of Italian activity types required by ED1.5 and IU4.
    private static final String[] ACTIVITY_TYPES = {"Lezione", "Esame", "Seminario", "Altro"};

    //Precomputed 15-minute time slots from 08:00 to 20:00 (FI3.8, NF3).
    private final List<String> timeSlots = buildTimeSlots();

    //Groups Singola and Serie ricorrente toggle buttons (two-state buttons) so only one mode is active at a time.
    private final ToggleGroup modeGroup = new ToggleGroup();
    private final ToggleButton singleButton;
    private final ToggleButton seriesButton;

    //Common booking fields shared by both modes: dropdown selectors (ComboBox) and description input (ED1.3, ED1.5).
    private final ComboBox<String> classroomBox = createComboBox("Seleziona un'aula...");
    private final ComboBox<String> professorBox = createComboBox("Seleziona un docente...");
    private final ComboBox<String> activityTypeBox = createComboBox(null);
    private final TextField descriptionField = new TextField();

    //Single booking controls (UC12): date picker, start/end time dropdowns, and their vertical container (hidden in series mode).
    private final DatePicker singleDatePicker = createWeekdayDatePicker();
    private final ComboBox<String> singleStartBox = createTimeComboBox("09:00");
    private final ComboBox<String> singleEndBox = createTimeComboBox("11:00");
    private final VBox singleSection;

    //Recurring series controls (UC13, FI3.4, FI3.9): date range (weekends allowed as interval bounds), Mon-Fri checkboxes, shared or per-day time dropdowns, and their container.
    private final DatePicker seriesStartDatePicker = createItalianDatePicker();
    private final DatePicker seriesEndDatePicker = createItalianDatePicker();
    //EnumMap keeps Mon-Fri entries in natural weekday order with low memory overhead.
    private final Map<DayOfWeek, CheckBox> weekdayChecks = new EnumMap<>(DayOfWeek.class);
    private final ComboBox<String> seriesStartBox = createTimeComboBox("09:00");
    private final ComboBox<String> seriesEndBox = createTimeComboBox("11:00");
    //Two-column grid holding the single start/end time pair shared by all selected days (default).
    private final GridPane sharedHoursGrid;
    //Toggle checkbox switching from shared hours to per-day custom time slots (FI3.4).
    private final CheckBox customPerDayCheck = new CheckBox("Orari diversi per ciascun giorno");
    //Per-day horizontal rows ("Lunedì [start] – [end]"), shown only for selected weekdays.
    private final Map<DayOfWeek, HBox> perDayRows = new EnumMap<>(DayOfWeek.class);
    //Per-day start and end time dropdowns read when custom per-day hours are enabled (FI3.4).
    private final Map<DayOfWeek, ComboBox<String>> dayStartBoxes = new EnumMap<>(DayOfWeek.class);
    private final Map<DayOfWeek, ComboBox<String>> dayEndBoxes = new EnumMap<>(DayOfWeek.class);
    //Vertical box grouping all per-day rows (visible only when customPerDayCheck is selected).
    private final VBox perDayBox;
    //Outer vertical container for the entire recurring-series section (visible only in series mode).
    private final VBox seriesSection;

    //Hidden by default; displays inline Italian validation errors inside the dialog (IU3, NF1).
    private final Label errorLabel = new Label();
    //Dialog footer buttons exposed to BookingPaneController for saving or cancelling.
    private final Button saveButton;
    private final Button cancelButton;

    /**
     * @brief Creates a new modal dialog for inserting a single or recurring
     * booking.
     */
    public NewBookingDialog() {
        //Load shared stylesheet matching SettingsDialog visual style.
        URL cssUrl = getClass().getResource("/styles/booking-dialog.css");
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        //Configure Annulla (C) and Salva (A) buttons; "+CA" right-aligns them with Annulla before Salva
        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType saveType = new ButtonType("Salva", ButtonBar.ButtonData.APPLY);
        getDialogPane().getButtonTypes().addAll(cancelType, saveType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CA");
        }

        this.saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.getStyleClass().add("save-button");
        ButtonBar.setButtonUniformSize(saveButton, false);
        saveButton.setMinWidth(Region.USE_PREF_SIZE);
        this.cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(cancelButton, false);
        cancelButton.setMinWidth(Region.USE_PREF_SIZE);

        //Build the top mode switcher bar (default: Singola).
        this.singleButton = createModeButton("Singola");
        this.seriesButton = createModeButton("Serie ricorrente");
        modeGroup.selectToggle(singleButton);

        HBox modeBar = new HBox(6, singleButton, seriesButton);
        modeBar.getStyleClass().add("mode-toggle-bar");
        modeBar.setAlignment(Pos.CENTER);

        //Populate the activity type dropdown with the 4 admitted Italian types and preselect "Lezione".
        activityTypeBox.getItems().addAll(ACTIVITY_TYPES);
        activityTypeBox.getSelectionModel().selectFirst();
        //Placeholder hint shown inside the description field until the user types.
        descriptionField.setPromptText("Es. Ingegneria del Software - Lezione");

        GridPane commonGrid = createTwoColumnGrid();
        commonGrid.add(createFieldBox("Aula", classroomBox), 0, 0);
        commonGrid.add(createFieldBox("Docente", professorBox), 1, 0);
        commonGrid.add(createFieldBox("Tipo attività", activityTypeBox), 0, 1);
        commonGrid.add(createFieldBox("Descrizione", descriptionField), 1, 1);

        //Build single-booking and recurring-series sections.
        this.singleSection = buildSingleSection();
        this.sharedHoursGrid = buildHoursRow(seriesStartBox, seriesEndBox);
        this.perDayBox = buildPerDayBox();
        this.seriesSection = buildSeriesSection();

        //Apply red error CSS style and wrap long Italian error messages onto multiple lines (IU3, NF1).
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);
        //Hide without reserving empty layout space until showError(...) is called.
        setVisibleAndManaged(errorLabel, false);

        //Wire pure-UI visibility listeners and set initial visibility (Single mode active).
        wireUiListeners();
        updateModeVisibility(false);
        updatePerDayVisibility();

        //Assemble dialog content vertically inside the DialogPane.
        VBox content = new VBox(14, modeBar, commonGrid, singleSection, seriesSection, errorLabel);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(600);
        content.setMinHeight(Region.USE_PREF_SIZE);

        setTitle("Nuova prenotazione");
        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);
    }

    //Creates a styled ToggleButton belonging to modeGroup that expands to fill half of the mode bar.
    private ToggleButton createModeButton(String text) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(modeGroup);
        button.getStyleClass().add("mode-toggle-button");
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        return button;
    }

    //Builds the single-booking section (UC12): date picker + start/end time row.
    private VBox buildSingleSection() {
        Label title = new Label("Data e fascia oraria");
        title.getStyleClass().add("dialog-section-title");
        return new VBox(10, title, createFieldBox("Data (lun-ven)", singleDatePicker), buildHoursRow(singleStartBox, singleEndBox));
    }

    //Builds the recurring-series section (UC13, FI3.4): date range, Mon-Fri checkboxes, shared or per-day hours.
    private VBox buildSeriesSection() {
        Label title = new Label("Periodo e ricorrenza settimanale");
        title.getStyleClass().add("dialog-section-title");

        GridPane datesGrid = createTwoColumnGrid();
        datesGrid.add(createFieldBox("Data inizio", seriesStartDatePicker), 0, 0);
        datesGrid.add(createFieldBox("Data fine", seriesEndDatePicker), 1, 0);

        //Horizontal row of Mon-Fri checkboxes mapped in weekdayChecks.
        HBox daysRow = new HBox(14);
        daysRow.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < WEEKDAYS.length; i++) {
            CheckBox cb = new CheckBox(WEEKDAY_SHORT[i]);
            weekdayChecks.put(WEEKDAYS[i], cb);
            daysRow.getChildren().add(cb);
        }

        return new VBox(10, title, datesGrid, createFieldBox("Giorni della settimana (lun-ven)", daysRow), sharedHoursGrid, customPerDayCheck, perDayBox);
    }

    //Builds the white box containing one custom start/end time row per weekday (FI3.4).
    private VBox buildPerDayBox() {
        VBox box = new VBox(8);
        box.getStyleClass().add("per-day-box");

        Label hint = new Label("Imposta la fascia oraria per ciascun giorno selezionato (08:00 - 20:00):");
        hint.getStyleClass().add("hint-label");
        box.getChildren().add(hint);

        for (int i = 0; i < WEEKDAYS.length; i++) {
            DayOfWeek day = WEEKDAYS[i];
            Label dayLabel = new Label(WEEKDAY_FULL[i]);
            dayLabel.getStyleClass().add("field-label");
            dayLabel.setMinWidth(85);

            ComboBox<String> start = createTimeComboBox("09:00");
            ComboBox<String> end = createTimeComboBox("11:00");
            dayStartBoxes.put(day, start);
            dayEndBoxes.put(day, end);

            HBox row = new HBox(10, dayLabel, start, new Label("–"), end);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(start, Priority.ALWAYS);
            HBox.setHgrow(end, Priority.ALWAYS);

            perDayRows.put(day, row);
            box.getChildren().add(row);
        }
        return box;
    }

    //Builds a 2-column row pairing a start hour dropdown and an end hour dropdown.
    private static GridPane buildHoursRow(ComboBox<String> startBox, ComboBox<String> endBox) {
        GridPane grid = createTwoColumnGrid();
        grid.add(createFieldBox("Ora inizio", startBox), 0, 0);
        grid.add(createFieldBox("Ora fine", endBox), 1, 0);
        return grid;
    }

    //Creates a responsive two-column GridPane (50% / 50%).
    private static GridPane createTwoColumnGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(50);
            col.setHgrow(Priority.ALWAYS);
            col.setFillWidth(true);
            grid.getColumnConstraints().add(col);
        }
        return grid;
    }

    //Wraps a control with its field label above it inside a VBox.
    private static VBox createFieldBox(String labelText, Region control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        return new VBox(4, label, control);
    }

    //Creates a full-width ComboBox with an optional prompt text.
    private static ComboBox<String> createComboBox(String prompt) {
        ComboBox<String> combo = new ComboBox<>();
        if (prompt != null) {
            combo.setPromptText(prompt);
        }
        combo.setMaxWidth(Double.MAX_VALUE);
        return combo;
    }

    //Creates a time dropdown pre-populated with all 49 slots (08:00-20:00) and a default value.
    private ComboBox<String> createTimeComboBox(String defaultValue) {
        ComboBox<String> combo = createComboBox(null);
        combo.getItems().addAll(timeSlots);
        combo.setValue(defaultValue);
        return combo;
    }

    //Generates valid 15-minute slots from 08:00 to 20:00 in HH:MM format (FI3.8, NF3).
    private static List<String> buildTimeSlots() {
        List<String> slots = new ArrayList<>();
        for (int h = 8; h < 20; h++) {
            for (int m = 0; m < 60; m += 15) {
                slots.add(String.format("%02d:%02d", h, m));
            }
        }
        slots.add("20:00");
        return Collections.unmodifiableList(slots);
    }

        //Creates an Italian DatePicker (gg/mm/aaaa, NF3) allowing any day (used for series period bounds, FI3.9).
    private static DatePicker createItalianDatePicker() {
        DatePicker picker = new DatePicker();
        picker.setPromptText("gg/mm/aaaa");
        picker.setMaxWidth(Double.MAX_VALUE);

        //Custom converter displays LocalDate as gg/mm/aaaa and returns null safely on malformed typed text.
        picker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return (date == null) ? "" : DATE_FORMATTER.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FORMATTER);
                } catch (DateTimeParseException ex) {
                    return null;
                }
            }
        });
        return picker;
    }

    //Creates an Italian DatePicker that disables Saturday and Sunday in the popup calendar (single booking, FI3.9).
    private static DatePicker createWeekdayDatePicker() {
        DatePicker picker = createItalianDatePicker();

        //Disables and grays out Saturday and Sunday in the popup calendar (FI3.9).
        picker.setDayCellFactory(new Callback<DatePicker, DateCell>() {
            @Override
            public DateCell call(DatePicker param) {
                return new DateCell() {
                    @Override
                    public void updateItem(LocalDate item, boolean empty) {
                        super.updateItem(item, empty);
                        //Reset disabled state and style class before checking because JavaFX recycles cells across months.
                        setDisable(false);
                        getStyleClass().remove("weekend-day-cell");
                        if (!empty && item != null) {
                            DayOfWeek dow = item.getDayOfWeek();
                            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                                setDisable(true);
                                getStyleClass().add("weekend-day-cell");
                            }
                        }
                    }
                };
            }
        });
        return picker;
    }

    //Connects pure-UI listeners for mode switching and per-day custom time rows (Passive View: no domain logic).
    private void wireUiListeners() {
        modeGroup.selectedToggleProperty().addListener(new ChangeListener<Toggle>() {
            @Override
            public void changed(ObservableValue<? extends Toggle> obs, Toggle oldVal, Toggle newVal) {
                //Prevent deselecting both toggle buttons so one mode is always active.
                if (newVal == null && oldVal != null) {
                    modeGroup.selectToggle(oldVal);
                    return;
                }
                updateModeVisibility(newVal == seriesButton);
                clearError();
                resizeDialog();
            }
        });

        customPerDayCheck.selectedProperty().addListener(new ChangeListener<Boolean>() {
            @Override
            public void changed(ObservableValue<? extends Boolean> obs, Boolean oldVal, Boolean isCustom) {
                if (Boolean.TRUE.equals(isCustom)) {
                    //Initialize per-day dropdowns with the currently chosen shared start/end hours.
                    for (DayOfWeek day : WEEKDAYS) {
                        dayStartBoxes.get(day).setValue(seriesStartBox.getValue());
                        dayEndBoxes.get(day).setValue(seriesEndBox.getValue());
                    }
                }
                updatePerDayVisibility();
                resizeDialog();
            }
        });

        //Reused listener: when custom per-day hours are enabled, show/hide each day row as its checkbox changes.
        ChangeListener<Boolean> dayToggleListener = new ChangeListener<Boolean>() {
            @Override
            public void changed(ObservableValue<? extends Boolean> obs, Boolean oldVal, Boolean newVal) {
                if (customPerDayCheck.isSelected()) {
                    updatePerDayVisibility();
                    resizeDialog();
                }
            }
        };
        for (DayOfWeek day : WEEKDAYS) {
            weekdayChecks.get(day).selectedProperty().addListener(dayToggleListener);
        }
    }

    //Shows either singleSection or seriesSection depending on the selected mode.
    private void updateModeVisibility(boolean recurring) {
        setVisibleAndManaged(singleSection, !recurring);
        setVisibleAndManaged(seriesSection, recurring);
    }

    //Shows either the shared hours row or only the per-day rows whose weekday checkbox is checked (FI3.4).
    private void updatePerDayVisibility() {
        boolean custom = customPerDayCheck.isSelected();
        setVisibleAndManaged(sharedHoursGrid, !custom);
        setVisibleAndManaged(perDayBox, custom);
        for (DayOfWeek day : WEEKDAYS) {
            setVisibleAndManaged(perDayRows.get(day), custom && weekdayChecks.get(day).isSelected());
        }
    }

    //Sets both visible and managed so hidden nodes do not leave empty layout gaps in VBox.
    private static void setVisibleAndManaged(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    //Resizes the dialog window height after showing or hiding dynamic sections.
    private void resizeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().applyCss();
            getDialogPane().layout();
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    /**
     * @brief Populates the classroom dropdown with formatted classroom labels.
     * @param classrooms List of classroom labels to show.
     */
    public void setClassrooms(List<String> classrooms) {
        if (classrooms == null) {
            classroomBox.getItems().clear();
        } else {
            classroomBox.getItems().setAll(classrooms);
        }
    }

    /**
     * @brief Populates the professor dropdown with formatted professor labels.
     * @param professors List of professor labels to show.
     */
    public void setProfessors(List<String> professors) {
        if (professors == null) {
            professorBox.getItems().clear();
        } else {
            professorBox.getItems().setAll(professors);
        }
    }

    /**
     * @brief Switches to single-booking mode and prefills fields (used by
     * UC11).
     * @param classroom Classroom label to preselect (may be `null`).
     * @param date Booking date to prefill (may be `null`).
     * @param startHour Start hour in `HH:MM` format (may be `null`).
     * @param endHour End hour in `HH:MM` format (may be `null`).
     */
    public void prefillSingleBooking(String classroom, LocalDate date, String startHour, String endHour) {
        modeGroup.selectToggle(singleButton);
        updateModeVisibility(false);
        if (classroom != null && classroomBox.getItems().contains(classroom)) {
            classroomBox.setValue(classroom);
        }
        if (date != null) {
            singleDatePicker.setValue(date);
        }
        if (startHour != null && timeSlots.contains(startHour)) {
            singleStartBox.setValue(startHour);
        }
        if (endHour != null && timeSlots.contains(endHour)) {
            singleEndBox.setValue(endHour);
        }
        clearError();
        resizeDialog();
    }

    /**
     * @brief Displays an inline Italian validation error inside the dialog
     * (IU3, NF1).
     * @param message Error text to show.
     */
    public void showError(String message) {
        errorLabel.setText(message != null ? message : "");
        setVisibleAndManaged(errorLabel, true);
        resizeDialog();
    }

    /**
     * @brief Hides the inline validation error label.
     */
    public void clearError() {
        errorLabel.setText("");
        setVisibleAndManaged(errorLabel, false);
        resizeDialog();
    }

    /**
     * @brief Closes the dialog window (called by the controller after a
     * successful save).
     */
    public void closeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().hide();
        }
    }

    /**
     * @brief Returns `true` if recurring-series mode is selected, `false` for
     * single mode.
     */
    public boolean isRecurringMode() {
        return modeGroup.getSelectedToggle() == seriesButton;
    }

    /**
     * @brief Returns the selected classroom label, or `null`.
     */
    public String getSelectedClassroom() {
        return classroomBox.getValue();
    }

    /**
     * @brief Returns the selected professor label, or `null`.
     */
    public String getSelectedProfessor() {
        return professorBox.getValue();
    }

    /**
     * @brief Returns the selected Italian activity type label.
     */
    public String getSelectedActivityType() {
        return activityTypeBox.getValue();
    }

    /**
     * @brief Returns the trimmed booking description (empty string if blank).
     */
    public String getDescription() {
        String text = descriptionField.getText();
        return (text == null) ? "" : text.trim();
    }

    /**
     * @brief Returns the selected date for a single booking, or `null`.
     */
    public LocalDate getSingleDate() {
        return readDate(singleDatePicker);
    }

    /**
     * @brief Returns the start hour (`HH:MM`) for a single booking.
     */
    public String getSingleStartHour() {
        return singleStartBox.getValue();
    }

    /**
     * @brief Returns the end hour (`HH:MM`) for a single booking.
     */
    public String getSingleEndHour() {
        return singleEndBox.getValue();
    }

    /**
     * @brief Returns the start date for a recurring series, or `null`.
     */
    public LocalDate getSeriesStartDate() {
        return readDate(seriesStartDatePicker);
    }

    /**
     * @brief Returns the end date for a recurring series, or `null`.
     */
    public LocalDate getSeriesEndDate() {
        return readDate(seriesEndDatePicker);
    }

    /**
     * @brief Returns the set of checked weekdays (Monday-Friday) for a
     * recurring series.
     */
    public Set<DayOfWeek> getSelectedWeekdays() {
        Set<DayOfWeek> selected = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : WEEKDAYS) {
            if (weekdayChecks.get(day).isSelected()) {
                selected.add(day);
            }
        }
        return selected;
    }

    /**
     * @brief Returns the effective start hour (`HH:MM`) for `day` (per-day or
     * shared, FI3.4).
     * @param day Weekday (Monday-Friday).
     * @return Start hour string in `HH:MM` format, or `null`.
     */
    public String getStartHourFor(DayOfWeek day) {
        if (!customPerDayCheck.isSelected()) {
            return seriesStartBox.getValue();
        }
        ComboBox<String> box = dayStartBoxes.get(day);
        return (box != null) ? box.getValue() : null;
    }

    /**
     * @brief Returns the effective end hour (`HH:MM`) for `day` (per-day or
     * shared, FI3.4).
     * @param day Weekday (Monday-Friday).
     * @return End hour string in `HH:MM` format, or `null`.
     */
    public String getEndHourFor(DayOfWeek day) {
        if (!customPerDayCheck.isSelected()) {
            return seriesEndBox.getValue();
        }
        ComboBox<String> box = dayEndBoxes.get(day);
        return (box != null) ? box.getValue() : null;
    }

    /**
     * @brief Returns the Save button so `BookingPaneController` can attach save
     * logic.
     */
    public Button getSaveButton() {
        return saveButton;
    }

    /**
     * @brief Returns the Cancel button.
     */
    public Button getCancelButton() {
        return cancelButton;
    }

        /**
     * @brief Returns `true` if the single-booking date field contains non-empty
     * text that does not match `dd/MM/yyyy` (NF3).
     * @return `true` if malformed manual input was typed, `false` if empty or
     * valid.
     */
    public boolean isSingleDateMalformed() {
        return isDateMalformed(singleDatePicker);
    }

    /**
     * @brief Returns `true` if the series start-date field contains non-empty
     * text that does not match `dd/MM/yyyy` (NF3).
     * @return `true` if malformed manual input was typed, `false` if empty or
     * valid.
     */
    public boolean isSeriesStartDateMalformed() {
        return isDateMalformed(seriesStartDatePicker);
    }

    /**
     * @brief Returns `true` if the series end-date field contains non-empty
     * text that does not match `dd/MM/yyyy` (NF3).
     * @return `true` if malformed manual input was typed, `false` if empty or
     * valid.
     */
    public boolean isSeriesEndDateMalformed() {
        return isDateMalformed(seriesEndDatePicker);
    }

    //Returns true when the editor contains non-blank text that cannot be parsed with DATE_FORMATTER (NF3).
    private static boolean isDateMalformed(DatePicker picker) {
        if (picker.getScene() == null) {
            return false;
        }
        String text = picker.getEditor().getText();
        return text != null && !text.trim().isEmpty() && picker.getConverter().fromString(text) == null;
    }
    
    //Reads the DatePicker value safely even if the user typed a date manually without pressing Enter.
    private static LocalDate readDate(DatePicker picker) {
        if (picker.getScene() == null) {
            return picker.getValue();
        }
        String text = picker.getEditor().getText();
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return picker.getConverter().fromString(text);
    }
}
