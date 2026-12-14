package com.github.vpicariello.view.content;

import com.github.vpicariello.view.booking.BookingsTable;
import com.github.vpicariello.view.calendar.BookingCalendarPane;
import com.github.vpicariello.view.calendar.CalendarCell;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.util.Callback;
import java.net.URL;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Toggle;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * @brief Main bookings content pane with filters, Calendar/List view switch,
 * and selection/deletion footer (UC11-UC18, FI4.1-FI4.8).
 *
 * Passive View component in Italian (`dd/MM/yyyy`, NF1, NF3): carries no
 * dependencies on the `model` package and exposes controls to
 * `BookingPaneController`.
 *
 * @author Flavia
 */
public class BookingsPane extends BorderPane {

    //Italian date format required by NF3 (gg/mm/aaaa).
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /**
     * @brief Default option clearing the classroom filter (FI4.2).
     */
    public static final String ALL_CLASSROOMS = "Tutte le aule";

    /**
     * @brief Default option clearing the professor filter (FI4.3).
     */
    public static final String ALL_PROFESSORS = "Tutti i docenti";

    /**
     * @brief Default option clearing the activity type filter (FI4.5).
     */
    public static final String ALL_ACTIVITIES = "Tutte";
    private static final String[] ACTIVITY_FILTER_OPTIONS = {ALL_ACTIVITIES, "Lezione", "Esame", "Seminario", "Altro"};

    //Filter controls: classroom, professor, date range (Da/A), activity type, and reset button (UC16, FI4.2-FI4.5).
    private final ComboBox<String> classroomDropdown = new ComboBox<>();
    private final ComboBox<String> professorDropdown = new ComboBox<>();
    private final DatePicker fromDatePicker = createItalianDatePicker("gg/mm/aaaa");
    private final DatePicker toDatePicker = createItalianDatePicker("gg/mm/aaaa");
    private final ComboBox<String> activityTypeDropdown = new ComboBox<>();
    private final Button clearFiltersButton = new Button("Pulisci filtri");

    //View mode toggle switching between monthly calendar and list table (FI4.1).
    private final ToggleGroup viewModeGroup = new ToggleGroup();
    private final ToggleButton calendarViewButton;
    private final ToggleButton listViewButton;

    //Action buttons opening the availability search dialog (UC11) and NewBookingDialog (UC12, UC13).
    private final Button findAvailableButton;
    private final Button createNewButton;

    //Center views: monthly calendar and list table (FI4.1).
    private final BookingCalendarPane calendar;
    private final BookingsTable bookingsTable = new BookingsTable();

    //Footer selection summary and deletion buttons (UC17, UC18, FI4.6-FI4.8).
    private final Label selectedLabel = new Label("Nessuna prenotazione selezionata");
    private final Button deleteSingleButton = new Button("Cancella singola");
    private final Button deleteFutureButton = new Button("Cancella future");
    private final Button deleteSeriesButton = new Button("Cancella serie");

    //Callbacks provided by BookingPaneController to populate calendar cells and handle chip clicks.
    private Callback<LocalDate, List<CalendarCell.BookingItem>> calendarItemsProvider;
    private Callback<CalendarCell.BookingItem, Void> calendarSelectionHandler;

    /**
     * @brief Creates the main bookings view with filter bars, monthly calendar,
     * list table, and selection/deletion footer.
     */
    public BookingsPane() {
        //Load dedicated stylesheet so BookingsPane does not conflict with app.css.
        URL cssUrl = getClass().getResource("/styles/bookings-view.css");
        if (cssUrl != null) {
            getStylesheets().add(cssUrl.toExternalForm());
        }

        //Configure secondary "Cerca aule libere" button opening the availability search dialog (UC11).
        this.findAvailableButton = new Button("Cerca aule libere", new FontIcon(Feather.FTH_SEARCH));
        this.findAvailableButton.getStyleClass().add("find-available-button");
        this.findAvailableButton.setMinWidth(Region.USE_PREF_SIZE);

        //Configure primary "Nuova prenotazione" button opening NewBookingDialog (UC12, UC13).
        this.createNewButton = new Button("Nuova prenotazione", new FontIcon(Feather.FTH_PLUS));
        this.createNewButton.getStyleClass().add("add-booking-button");
        this.createNewButton.setMinWidth(Region.USE_PREF_SIZE);

        //Initialize default filter options (UC16, FI4.2, FI4.3, FI4.5).
        classroomDropdown.getStyleClass().addAll("filter-combo-box", "primary-filter-combo");
        classroomDropdown.getItems().add(ALL_CLASSROOMS);
        classroomDropdown.getSelectionModel().selectFirst();

        professorDropdown.getStyleClass().addAll("filter-combo-box", "primary-filter-combo");
        professorDropdown.getItems().add(ALL_PROFESSORS);
        professorDropdown.getSelectionModel().selectFirst();

        activityTypeDropdown.getStyleClass().add("filter-combo-box");
        activityTypeDropdown.getItems().addAll(ACTIVITY_FILTER_OPTIONS);
        activityTypeDropdown.getSelectionModel().selectFirst();

        clearFiltersButton.getStyleClass().add("clear-filters-button");
        clearFiltersButton.setMinWidth(Region.USE_PREF_SIZE);

        //Build Calendario / Elenco mode buttons (default: Calendario, FI4.1).
        this.calendarViewButton = createModeButton("Calendario");
        this.listViewButton = createModeButton("Elenco");
        viewModeGroup.selectToggle(calendarViewButton);

        //Style deletion buttons and start with all disabled (nothing selected yet, FI4.6).
        deleteSingleButton.getStyleClass().add("delete-booking-button");
        deleteFutureButton.getStyleClass().add("delete-booking-button");
        deleteSeriesButton.getStyleClass().add("delete-booking-button");
        setDeleteButtonsState(false, false, false);

        //Create monthly calendar whose cells automatically request booking chips from the controller.
        this.calendar = new BookingCalendarPane(Locale.ITALIAN, YearMonth.now(), new Function<LocalDate, CalendarCell>() {
            @Override
            public CalendarCell apply(LocalDate date) {
                CalendarCell cell = new CalendarCell(date);
                if (calendarItemsProvider != null) {
                    cell.setBookings(calendarItemsProvider.call(date), calendarSelectionHandler);
                }
                return cell;
            }
        });

        VBox topBar = buildTopBar();
        HBox footer = buildFooter();

        BorderPane.setMargin(topBar, new Insets(0, 0, 12, 0));
        BorderPane.setMargin(calendar, Insets.EMPTY);
        BorderPane.setMargin(bookingsTable, Insets.EMPTY);
        BorderPane.setMargin(footer, new Insets(12, 0, 0, 0));

        setTop(topBar);
        setCenter(calendar);
        setBottom(footer);

        //Connect pure-UI toggle listener to swap Calendar and List views.
        wireViewToggle();

        getStyleClass().addAll("content-pane", "bookings-pane");
    }

    //Builds the two-row top toolbar: Row 1 (classroom, professor, availability search, new button) and Row 2 (date range, activity type, clear, view switch).
    private VBox buildTopBar() {
        classroomDropdown.setPrefWidth(200);
        classroomDropdown.setMaxWidth(Double.MAX_VALUE);
        professorDropdown.setPrefWidth(210);
        professorDropdown.setMaxWidth(Double.MAX_VALUE);

        HBox modeBar = new HBox(4, calendarViewButton, listViewButton);
        modeBar.getStyleClass().add("view-mode-bar");
        modeBar.setAlignment(Pos.CENTER);
        modeBar.setMinWidth(Region.USE_PREF_SIZE);

        Region primarySpacer = new Region();
        HBox.setHgrow(primarySpacer, Priority.ALWAYS);

        HBox primaryRow = new HBox(10, classroomDropdown, professorDropdown, primarySpacer, findAvailableButton, createNewButton);
        primaryRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(classroomDropdown, Priority.SOMETIMES);
        HBox.setHgrow(professorDropdown, Priority.SOMETIMES);

        fromDatePicker.setPrefWidth(138);
        toDatePicker.setPrefWidth(138);
        activityTypeDropdown.setPrefWidth(125);

        Region secondarySpacer = new Region();
        HBox.setHgrow(secondarySpacer, Priority.ALWAYS);

        Label fromLabel = new Label("Dal:");
        fromLabel.getStyleClass().add("filter-label");
        Label toLabel = new Label("Al:");
        toLabel.getStyleClass().add("filter-label");
        Label typeLabel = new Label("Tipo:");
        typeLabel.getStyleClass().add("filter-label");

        HBox secondaryRow = new HBox(10, fromLabel, fromDatePicker, toLabel, toDatePicker, typeLabel, activityTypeDropdown, clearFiltersButton, secondarySpacer, modeBar);
        secondaryRow.setAlignment(Pos.CENTER_LEFT);

        return new VBox(10, primaryRow, secondaryRow);
    }

    //Builds the bottom selection bar showing the selected booking summary and delete actions.
    private HBox buildFooter() {
        selectedLabel.setMinWidth(0);
        selectedLabel.setWrapText(true);
        selectedLabel.setMinHeight(Region.USE_PREF_SIZE);
        HBox.setHgrow(selectedLabel, Priority.SOMETIMES);

        deleteSingleButton.setMinWidth(Region.USE_PREF_SIZE);
        deleteFutureButton.setMinWidth(Region.USE_PREF_SIZE);
        deleteSeriesButton.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox footer = new HBox(10, selectedLabel, spacer, deleteSingleButton, deleteFutureButton, deleteSeriesButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("bookings-footer");
        return footer;
    }

    //Creates a styled ToggleButton belonging to viewModeGroup.
    private ToggleButton createModeButton(String text) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(viewModeGroup);
        button.getStyleClass().add("view-mode-button");
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }

    //Swaps the center pane between calendar and bookingsTable when the user clicks Calendario or Elenco.
    private void wireViewToggle() {
        viewModeGroup.selectedToggleProperty().addListener(new ChangeListener<Toggle>() {
            @Override
            public void changed(ObservableValue<? extends Toggle> obs, Toggle oldVal, Toggle newVal) {
                //Prevent deselecting both toggle buttons so one view is always active.
                if (newVal == null && oldVal != null) {
                    viewModeGroup.selectToggle(oldVal);
                    return;
                }
                setCenter(newVal == listViewButton ? bookingsTable : calendar);
            }
        });
    }

    //Creates a DatePicker formatted as dd/MM/yyyy (NF3) without blocking weekends so full date ranges can be filtered (FI4.4).
    private static DatePicker createItalianDatePicker(String prompt) {
        DatePicker picker = new DatePicker();
        picker.setPromptText(prompt);
        picker.getStyleClass().add("filter-date-picker");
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

    //Reads a DatePicker value safely even if the user typed a date manually without pressing Enter.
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

    //Sets both visible and managed so hidden buttons do not leave empty gaps in the footer.
    private static void setVisibleAndManaged(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /**
     * @brief Registers callbacks used by the monthly calendar to populate each
     * day cell and react to booking chip clicks, then refreshes the calendar.
     * @param itemsProvider Returns the booking chips for a given `LocalDate`.
     * @param selectionHandler Invoked when the user clicks a booking chip.
     */
    public void setCalendarBookingProvider(Callback<LocalDate, List<CalendarCell.BookingItem>> itemsProvider, Callback<CalendarCell.BookingItem, Void> selectionHandler) {
        this.calendarItemsProvider = itemsProvider;
        this.calendarSelectionHandler = selectionHandler;
        calendar.refreshCells();
    }

    /**
     * @brief Updates the classroom filter dropdown keeping "Tutte le aule" as
     * the first option (FI4.2).
     * @param classrooms Formatted classroom labels (may include soft-deleted
     * classrooms with past bookings, FI4.11).
     */
    public void setClassroomsFilter(List<String> classrooms) {
        updateFilterDropdown(classroomDropdown, ALL_CLASSROOMS, classrooms);
    }

    /**
     * @brief Updates the professor filter dropdown keeping "Tutti i docenti" as
     * the first option (FI4.3).
     * @param professors Formatted professor labels (may include soft-deleted
     * professors with past bookings, FI4.11).
     */
    public void setProfessorsFilter(List<String> professors) {
        updateFilterDropdown(professorDropdown, ALL_PROFESSORS, professors);
    }

    //Updates a filter dropdown keeping the default "All" entry first and preserving the active selection if still valid.
    private static void updateFilterDropdown(ComboBox<String> dropdown, String allOption, List<String> items) {
        String previous = dropdown.getValue();
        dropdown.getItems().clear();
        dropdown.getItems().add(allOption);
        if (items != null) {
            dropdown.getItems().addAll(items);
        }
        if (previous != null && dropdown.getItems().contains(previous)) {
            dropdown.setValue(previous);
        } else {
            dropdown.getSelectionModel().selectFirst();
        }
    }

    /**
     * @brief Sets the summary text shown in the bottom selection bar.
     * @param summary Italian summary of the selected booking.
     */
    public void setSelectedSummary(String summary) {
        if (summary == null || summary.trim().isEmpty()) {
            clearSelectedSummary();
        } else {
            selectedLabel.setText(summary);
            Tooltip tip = new Tooltip(summary);
            tip.setWrapText(true);
            tip.setMaxWidth(420);
            selectedLabel.setTooltip(tip);
        }
    }

    /**
     * @brief Resets the bottom selection bar to "Nessuna prenotazione
     * selezionata".
     */
    public void clearSelectedSummary() {
        selectedLabel.setText("Nessuna prenotazione selezionata");
        selectedLabel.setTooltip(null);
    }

    /**
     * @brief Enables or disables the footer deletion buttons according to the
     * selected booking (UC17, UC18, FI4.6, FI4.8-FI4.10).
     * @param canDeleteSingle `true` if the selected occurrence is in the future
     * and can be deleted individually (FI4.6, FI4.10).
     * @param canDeleteFuture `true` if future occurrences from a chosen date
     * can be deleted (FI4.9, FI4.10).
     * @param canDeleteSeries `true` if all future occurrences of the recurring
     * series can be deleted (FI4.8, FI4.10).
     */
    public void setDeleteButtonsState(boolean canDeleteSingle, boolean canDeleteFuture, boolean canDeleteSeries) {
        deleteSingleButton.setDisable(!canDeleteSingle);
        setVisibleAndManaged(deleteFutureButton, canDeleteFuture);
        deleteFutureButton.setDisable(!canDeleteFuture);
        setVisibleAndManaged(deleteSeriesButton, canDeleteSeries);
        deleteSeriesButton.setDisable(!canDeleteSeries);
    }

    /**
     * @brief Resets all filter controls to their default unfiltered values
     * (UC16).
     */
    public void resetFilterControls() {
        classroomDropdown.getSelectionModel().selectFirst();
        professorDropdown.getSelectionModel().selectFirst();
        activityTypeDropdown.getSelectionModel().selectFirst();
        fromDatePicker.setValue(null);
        fromDatePicker.getEditor().clear();
        toDatePicker.setValue(null);
        toDatePicker.getEditor().clear();
    }

    /**
     * @brief Switches the center area to the monthly calendar view (FI4.1).
     */
    public void showCalendarView() {
        viewModeGroup.selectToggle(calendarViewButton);
    }

    /**
     * @brief Switches the center area to the list table view (FI4.1).
     */
    public void showListView() {
        viewModeGroup.selectToggle(listViewButton);
    }

    /**
     * @brief Checks whether the list view (`BookingsTable`) is currently
     * active.
     * @return `true` if list view is selected, `false` if calendar view is
     * selected.
     */
    public boolean isListViewActive() {
        return viewModeGroup.getSelectedToggle() == listViewButton;
    }

    /**
     * @brief Returns the monthly calendar pane.
     * @return `BookingCalendarPane` instance.
     */
    public BookingCalendarPane getCalendar() {
        return calendar;
    }

    /**
     * @brief Returns the bookings list table.
     * @return `BookingsTable` instance.
     */
    public BookingsTable getBookingsTable() {
        return bookingsTable;
    }

    /**
     * @brief Returns the classroom filter dropdown.
     * @return Classroom `ComboBox`.
     */
    public ComboBox<String> getClassroomDropdown() {
        return classroomDropdown;
    }

    /**
     * @brief Returns the professor filter dropdown.
     * @return Professor `ComboBox`.
     */
    public ComboBox<String> getProfessorDropdown() {
        return professorDropdown;
    }

    /**
     * @brief Returns the activity type filter dropdown.
     * @return Activity type `ComboBox`.
     */
    public ComboBox<String> getActivityTypeDropdown() {
        return activityTypeDropdown;
    }

    /**
     * @brief Returns the start-date filter control ("Dal") so the controller
     * can attach change listeners.
     * @return Start-date `DatePicker` control.
     */
    public DatePicker getFromDatePicker() {
        return fromDatePicker;
    }

    /**
     * @brief Returns the end-date filter control ("Al") so the controller can
     * attach change listeners.
     * @return End-date `DatePicker` control.
     */
    public DatePicker getToDatePicker() {
        return toDatePicker;
    }

    /**
     * @brief Reads the selected start filter date ("Dal") for date-range
     * filtering (FI4.4), including manually typed input.
     * @return Start `LocalDate`, or `null` if empty or invalid.
     */
    public LocalDate getFromDate() {
        return readDate(fromDatePicker);
    }

    /**
     * @brief Reads the selected end filter date ("Al") for date-range filtering
     * (FI4.4), including manually typed input.
     * @return End `LocalDate`, or `null` if empty or invalid.
     */
    public LocalDate getToDate() {
        return readDate(toDatePicker);
    }

    /**
     * @brief Returns the "Pulisci filtri" button.
     * @return Clear filters `Button`.
     */
    public Button getClearFiltersButton() {
        return clearFiltersButton;
    }

    /**
     * @brief Returns the "Cerca aule libere" button (UC11).
     * @return Find available classrooms `Button`.
     */
    public Button getFindAvailableButton() {
        return findAvailableButton;
    }

    /**
     * @brief Returns the "Nuova prenotazione" button.
     * @return Create new booking `Button`.
     */
    public Button getCreateNewButton() {
        return createNewButton;
    }

    /**
     * @brief Returns the "Cancella singola" button.
     * @return Delete single occurrence `Button`.
     */
    public Button getDeleteSingleButton() {
        return deleteSingleButton;
    }

    /**
     * @brief Returns the "Cancella future" button.
     * @return Delete future occurrences `Button`.
     */
    public Button getDeleteFutureButton() {
        return deleteFutureButton;
    }

    /**
     * @brief Returns the "Cancella serie" button.
     * @return Delete entire series `Button`.
     */
    public Button getDeleteSeriesButton() {
        return deleteSeriesButton;
    }

    /**
     * @brief Returns the bottom selection summary label.
     * @return Selected booking `Label`.
     */
    public Label getSelectedLabel() {
        return selectedLabel;
    }
}
