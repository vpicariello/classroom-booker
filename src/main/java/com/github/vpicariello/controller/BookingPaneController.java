package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.model.alternative.Alternative;
import com.github.vpicariello.model.booking.ActivityType;
import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingGroup;
import com.github.vpicariello.model.booking.BookingGroupBuilder;
import com.github.vpicariello.model.booking.BookingRequest;
import com.github.vpicariello.model.booking.Collision;
import com.github.vpicariello.model.booking.GroupBookingRequest;
import com.github.vpicariello.model.booking.GroupedBooking;
import com.github.vpicariello.model.booking.SingleBooking;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.filter.Filter;
import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import com.github.vpicariello.view.booking.BookingsTable;
import com.github.vpicariello.view.booking.ConflictsDialog;
import com.github.vpicariello.view.booking.NewBookingDialog;
import com.github.vpicariello.view.calendar.CalendarCell;
import com.github.vpicariello.view.content.BookingsPane;
import java.io.IOException;
import java.net.URL;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import javafx.util.StringConverter;

/**
 * @brief Controller for the Bookings section (UC11-UC18, FI3.3-FI3.20,
 * FI4.1-FI4.13).
 *
 * Mediates between `Archive` and `BookingsPane`, handling chronological booking
 * display (Calendar and List views), combinable filters, booking creation and
 * conflict dialogs, confirmed cancellations, and cross-section navigation
 * hooks.
 *
 * @author Flavia
 */
public class BookingPaneController {

    //Italian date formats required by NF3 (gg/mm/aaaa and short gg/mm for series ranges).
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter SHORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM");

    //Model facade and Passive View pane managed by this controller.
    private final Archive archive;
    private final BookingsPane bookingsPane;

    //Lookup maps converting formatted dropdown labels back to classroom codes and professor emails.
    private final Map<String, String> labelToClassroomId = new HashMap<>();
    private final Map<String, String> labelToProfessorEmail = new HashMap<>();

    //Bookings currently displayed after applying active filters, in chronological order (FI4.1).
    private final List<Booking> displayedBookings = new ArrayList<>();
    //Currently selected booking in either Calendar or List view (null if none).
    private Booking selectedBooking = null;
    //Bookings currently selected (single selection in Calendar/List, or multi-selection in List view for FI4.7).
    private final List<Booking> selectedBookings = new ArrayList<>();

    //Guard flags avoiding recursive listener triggers while updating controls programmatically.
    private boolean updatingFilters = false;
    private boolean updatingSelection = false;
    //Optional callback invoked when the operator clicks "Cerca aule libere" (UC11).
    private Runnable onOpenAvailableSearch;

    /**
     * @brief Creates and wires the controller for the Bookings section.
     * @param archive Model facade managing classrooms, professors, and
     * bookings.
     * @param bookingsPane Passive View pane displaying calendar, list table,
     * filters, and footer.
     * @pre `archive != null` and `bookingsPane != null`.
     * @throws IllegalArgumentException If `archive` or `bookingsPane` is
     * `null`.
     */
    public BookingPaneController(Archive archive, BookingsPane bookingsPane) {
        if (archive == null) {
            throw new IllegalArgumentException("archive must not be null.");
        }
        if (bookingsPane == null) {
            throw new IllegalArgumentException("bookingsPane must not be null.");
        }

        this.archive = archive;
        this.bookingsPane = bookingsPane;

        //Share Archive's clock with the calendar so today's cell highlight matches system/test time.
        bookingsPane.getCalendar().setClockSupplier(new Supplier<Clock>() {
            @Override
            public Clock get() {
                return archive.getClock();
            }
        });

        bindCalendarCallbacks();
        bindTableSelection();
        bindFilterControls();
        bindActionButtons();

        refresh();
    }

    /**
     * @brief Reloads filter dropdowns (including soft-deleted entities with
     * historical bookings, FI4.11) and refreshes both Calendar and List views
     * (UC16).
     */
    public void refresh() {
        refreshFilterDropdowns();
        applyFiltersAndRefreshViews();
    }

    /**
     * @brief Returns the `BookingsPane` managed by this controller.
     * @return Managed `BookingsPane` instance.
     */
    public BookingsPane getBookingsPane() {
        return bookingsPane;
    }

    //Connects the monthly calendar cell provider and chip selection handler (Passive View: uses index instead of model objects).
    private void bindCalendarCallbacks() {
        bookingsPane.setCalendarBookingProvider(
                //Callback 1: called for each visible date to populate the day cell with clickable booking chips.
                new Callback<LocalDate, List<CalendarCell.BookingItem>>() {
            @Override
            public List<CalendarCell.BookingItem> call(LocalDate date) {
                return buildCalendarItemsForDate(date);
            }
        },
                //Callback 2: called when the user clicks a chip; resolves the real Booking via its index in displayedBookings.
                new Callback<CalendarCell.BookingItem, Void>() {
            @Override
            public Void call(CalendarCell.BookingItem item) {
                if (item != null && item.getIndex() >= 0 && item.getIndex() < displayedBookings.size()) {
                    selectBooking(displayedBookings.get(item.getIndex()));
                }
                return null;
            }
        }
        );
    }

    //Listens to single or multi-row selection changes in BookingsTable (List view) and keeps footer summary, delete buttons (visible/enabled state), and calendar chip selection in sync (FI4.7).
    private void bindTableSelection() {
        bookingsPane.getBookingsTable().getSelectionModel().getSelectedItems().addListener(
                new ListChangeListener<BookingsTable.BookingRow>() {
            @Override
            public void onChanged(ListChangeListener.Change<? extends BookingsTable.BookingRow> change) {
                //Skip events caused by code updates (e.g., refresh or click on a calendar chip) so selectBookingsFromTable() is not called twice.
                if (updatingSelection) {
                    return;
                }
                //Map every selected table row's index back to the real Booking in displayedBookings (Passive View).
                List<Booking> newlySelected = new ArrayList<>();
                for (BookingsTable.BookingRow row : bookingsPane.getBookingsTable().getSelectedBookings()) {
                    if (row != null && row.getIndex() >= 0 && row.getIndex() < displayedBookings.size()) {
                        newlySelected.add(displayedBookings.get(row.getIndex()));
                    }
                }
                //Update footer summary, delete buttons (disabled/hidden if empty, batch delete if > 1), and calendar chip highlight.
                selectBookingsFromTable(newlySelected);
            }
        }
        );
    }

    //Attaches live filter listeners to Aula, Docente, Tipo, Dal, Al, and the "Pulisci filtri" reset button (UC16, FI4.2-FI4.5).
    private void bindFilterControls() {
        //Shared listener for the 3 dropdown filters (Aula, Docente, Tipo): re-filters immediately on any selection change.
        ChangeListener<String> dropdownListener = new ChangeListener<String>() {
            @Override
            public void changed(ObservableValue<? extends String> obs, String oldVal, String newVal) {
                //Skip events fired while the controller is repopulating dropdowns or resetting filters.
                if (!updatingFilters) {
                    applyFiltersAndRefreshViews();
                }
            }
        };

        bookingsPane.getClassroomDropdown().valueProperty().addListener(dropdownListener);
        bookingsPane.getProfessorDropdown().valueProperty().addListener(dropdownListener);
        bookingsPane.getActivityTypeDropdown().valueProperty().addListener(dropdownListener);

        //Shared listener for the 2 date pickers ("Dal" and "Al"): re-filters immediately when a start or end date is chosen or cleared.
        ChangeListener<LocalDate> dateListener = new ChangeListener<LocalDate>() {
            @Override
            public void changed(ObservableValue<? extends LocalDate> obs, LocalDate oldVal, LocalDate newVal) {
                //Skip events fired while the controller is resetting all filter controls at once.
                if (!updatingFilters) {
                    applyFiltersAndRefreshViews();
                }
            }
        };

        bookingsPane.getFromDatePicker().valueProperty().addListener(dateListener);
        bookingsPane.getToDatePicker().valueProperty().addListener(dateListener);

        //Reset button ("Pulisci filtri"): restores all 5 filter controls to their defaults, then refreshes Calendar and List once.
        bookingsPane.getClearFiltersButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                //Pause filter listeners during reset so applyFiltersAndRefreshViews() runs only once at the end instead of 5 times.
                updatingFilters = true;
                bookingsPane.resetFilterControls();
                updatingFilters = false;
                applyFiltersAndRefreshViews();
            }
        });
    }

    //Rebuilds the Aula and Docente filter dropdowns from Archive, including soft-deleted entities that still have past bookings (FI4.2, FI4.3, FI4.11, FI4.12).
    private void refreshFilterDropdowns() {
        //TreeSet avoids duplicates and keeps classrooms sorted by code (FI1.10) and professors by surname/name (FI2.9).
        Set<Classroom> classrooms = new TreeSet<>();
        Iterator<Classroom> activeClassrooms = archive.findClassroom("", null);
        while (activeClassrooms.hasNext()) {
            classrooms.add(activeClassrooms.next());
        }

        Set<Professor> professors = new TreeSet<>();
        Iterator<Professor> activeProfessors = archive.findProfessor("");
        while (activeProfessors.hasNext()) {
            professors.add(activeProfessors.next());
        }

        //Also include logically deleted classrooms and professors that appear in historical bookings (FI4.11).
        Iterator<Booking> allBookings = archive.findBookings(null);
        while (allBookings.hasNext()) {
            Booking booking = allBookings.next();
            Classroom c = archive.getClassroom(booking.getClassroomId(), true);
            if (c != null) {
                classrooms.add(c);
            }
            Professor p = archive.getProfessor(booking.getProfessorEmail(), true);
            if (p != null) {
                professors.add(p);
            }
        }

        //Convert classrooms into display strings (adding "[eliminata]" if deleted) and map each label back to its classroom code.
        labelToClassroomId.clear();
        List<String> classroomLabels = new ArrayList<>();
        for (Classroom c : classrooms) {
            String label = formatClassroomLabel(c);
            labelToClassroomId.put(label, c.getId());
            classroomLabels.add(label);
        }

        //Convert professors into display strings (adding "[eliminato]" if deleted) and map each label back to its email.
        labelToProfessorEmail.clear();
        List<String> professorLabels = new ArrayList<>();
        for (Professor p : professors) {
            String label = formatProfessorLabel(p);
            labelToProfessorEmail.put(label, p.getEmail());
            professorLabels.add(label);
        }

        //Pause filter listeners while updating the dropdown items so applyFiltersAndRefreshViews() is not triggered mid-update.
        updatingFilters = true;
        bookingsPane.setClassroomsFilter(classroomLabels);
        bookingsPane.setProfessorsFilter(professorLabels);
        updatingFilters = false;
    }

    //Reads all 5 filter controls, validates the date range (FI4.13), queries Archive, and refreshes Calendar, Table, and Footer (UC16).
    private void applyFiltersAndRefreshViews() {
        final LocalDate fromDate = bookingsPane.getFromDate();
        final LocalDate toDate = bookingsPane.getToDate();

        //Reject invalid date ranges where "Al" comes before "Dal" (FI4.13, IU3).
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            showErrorAlert(
                    "Intervallo di date non valido",
                    "La data di fine ('Al') non può precedere la data di inizio ('Dal').",
                    "Correggi l'intervallo di date per visualizzare le prenotazioni."
            );
            return;
        }

        //Translate the selected classroom dropdown text into its real classroom code (or null if "Tutte le aule").
        final String selectedClassroomLabel = bookingsPane.getClassroomDropdown().getValue();
        final String classroomIdFilter = (selectedClassroomLabel == null
                || BookingsPane.ALL_CLASSROOMS.equals(selectedClassroomLabel))
                ? null
                : labelToClassroomId.get(selectedClassroomLabel);

        //Translate the selected professor dropdown text into their real email (or null if "Tutti i docenti").
        final String selectedProfessorLabel = bookingsPane.getProfessorDropdown().getValue();
        final String professorEmailFilter = (selectedProfessorLabel == null
                || BookingsPane.ALL_PROFESSORS.equals(selectedProfessorLabel))
                ? null
                : labelToProfessorEmail.get(selectedProfessorLabel);

        //Translate the selected Italian activity label into the ActivityType enum (or null if "Tutte").
        final String selectedActivityLabel = bookingsPane.getActivityTypeDropdown().getValue();
        final ActivityType activityFilter = parseActivityType(selectedActivityLabel);

        //Build a single combined Filter<Booking> predicate checking all active criteria (FI4.2-FI4.5).
        Filter<Booking> combinedFilter = new Filter<Booking>() {
            @Override
            public boolean matches(Booking booking) {
                if (classroomIdFilter != null && !booking.getClassroomId().equalsIgnoreCase(classroomIdFilter)) {
                    return false;
                }
                if (professorEmailFilter != null && !booking.getProfessorEmail().equalsIgnoreCase(professorEmailFilter)) {
                    return false;
                }
                if (fromDate != null && booking.getDate().isBefore(fromDate)) {
                    return false;
                }
                if (toDate != null && booking.getDate().isAfter(toDate)) {
                    return false;
                }
                if (activityFilter != null && booking.getActivityType() != activityFilter) {
                    return false;
                }
                return true;
            }
        };

        //Query Archive: results are already returned in chronological order (FI4.1).
        displayedBookings.clear();
        Iterator<Booking> iterator = archive.findBookings(combinedFilter);
        while (iterator.hasNext()) {
            displayedBookings.add(iterator.next());
        }

        //Remove from selectedBookings any booking hidden by the new filters (retainAll keeps only the intersection with displayedBookings).
        selectedBookings.retainAll(displayedBookings);
        //Keep single-selection reference in sync: point to the booking only when exactly one is selected, otherwise null.
        selectedBooking = (selectedBookings.size() == 1) ? selectedBookings.get(0) : null;

        //Update the empty-table placeholder so the user distinguishes an empty archive from a filter with 0 results (IU5).
        boolean hasActiveFilter = classroomIdFilter != null
                || professorEmailFilter != null
                || fromDate != null
                || toDate != null
                || activityFilter != null;

        bookingsPane.getBookingsTable().setEmptyMessage(hasActiveFilter
                ? "Nessuna prenotazione corrisponde ai filtri selezionati."
                : "Nessuna prenotazione presente.");

        populateBookingsTable();

        //If the user picked a "Dal" date in another month, slide the calendar to that month (which already rebuilds its cells); otherwise refresh the current month.
        boolean jumpedMonth = false;
        if (fromDate != null) {
            YearMonth targetMonth = YearMonth.from(fromDate);
            if (!targetMonth.equals(bookingsPane.getCalendar().currentMonthProperty().get())) {
                bookingsPane.getCalendar().currentMonthProperty().set(targetMonth);
                jumpedMonth = true;
            }
        }
        if (!jumpedMonth) {
            bookingsPane.getCalendar().refreshCells();
        }

        //Sync footer summary and delete buttons (disabled/hidden if selection was cleared).
        updateFooterSelection();
    }

    //Converts displayedBookings into formatted Italian table rows (Passive View) and restores any active single/multi row selection (FI4.7).
    private void populateBookingsTable() {
        List<BookingsTable.BookingRow> rows = new ArrayList<>(displayedBookings.size());
        List<Integer> selectedIndices = new ArrayList<>();

        for (int i = 0; i < displayedBookings.size(); i++) {
            Booking booking = displayedBookings.get(i);
            //Remember every selected row position so single or multi selection is restored after reloading the table.
            if (selectedBookings.contains(booking)) {
                selectedIndices.add(i);
            }
            //Build an immutable Passive View row with index i and Italian formatted fields (NF1, NF3, FI4.12).
            rows.add(new BookingsTable.BookingRow(
                    i,
                    DATE_FORMATTER.format(booking.getDate()),
                    formatTimeRange(booking),
                    formatClassroomForBooking(booking),
                    formatProfessorForBooking(booking),
                    formatActivityType(booking.getActivityType()),
                    booking.getDescription(),
                    formatSeriesLabel(booking)
            ));
        }

        //Pause the table selection listener while replacing rows and restoring highlighted rows.
        updatingSelection = true;
        bookingsPane.getBookingsTable().setBookings(rows);
        bookingsPane.getBookingsTable().clearSelection();
        for (int idx : selectedIndices) {
            bookingsPane.getBookingsTable().getSelectionModel().select(idx);
        }
        updatingSelection = false;
    }

    //Builds the clickable booking chips (CalendarCell.BookingItem) to display inside the calendar cell for a specific date.
    private List<CalendarCell.BookingItem> buildCalendarItemsForDate(LocalDate date) {
        List<CalendarCell.BookingItem> items = new ArrayList<>();
        for (int i = 0; i < displayedBookings.size(); i++) {
            Booking booking = displayedBookings.get(i);
            //Keep only bookings scheduled on this cell's date (already in chronological order, FI4.1).
            if (booking.getDate().equals(date)) {
                //Compact label shown directly on the chip (e.g., "09:00 F3 - Lezione").
                String label = formatHour(booking.getStart().getHour())
                        + " " + booking.getClassroomId()
                        + " - " + formatActivityType(booking.getActivityType());
                //Full multi-line Italian description shown when hovering the mouse over the chip.
                String tooltip = buildBookingTooltip(booking);
                //True if this booking is part of the active selection (single or multi-selection, FI4.7); CalendarCell will highlight it in dark blue.
                boolean selected = selectedBookings.contains(booking);
                //Pass index i so clicking this chip lets bindCalendarCallbacks() find the real Booking in displayedBookings.
                items.add(new CalendarCell.BookingItem(i, label, tooltip, selected));
            }
        }
        return items;
    }

    //Updates both selectedBooking and selectedBookings for a single selection (or clears both when booking is null).
    private void setSingleSelectedBooking(Booking booking) {
        selectedBookings.clear();
        if (booking != null) {
            selectedBookings.add(booking);
        }
        this.selectedBooking = booking;
    }

    //Sets a single active booking selection (e.g., from Calendar view) and synchronizes List table row, footer summary/delete buttons, and Calendar chip highlight.
    private void selectBooking(Booking booking) {
        setSingleSelectedBooking(booking);

        //Pause the table selection listener so updating the table selection from code does not re-trigger selection handlers.
        updatingSelection = true;
        //Clear any previous multi-row selection first because in MULTIPLE mode select(idx) adds to existing selected rows.
        bookingsPane.getBookingsTable().clearSelection();
        if (booking != null) {
            int idx = displayedBookings.indexOf(booking);
            if (idx >= 0) {
                bookingsPane.getBookingsTable().getSelectionModel().select(idx);
            }
        }
        updatingSelection = false;

        //Update footer summary text and enable/disable/show/hide the 3 delete buttons.
        updateFooterSelection();
        //Redraw calendar chips so the selected chip turns dark blue and the previous ones return to light blue.
        bookingsPane.getCalendar().refreshCells();
    }

    //Synchronizes controller state, footer summary/delete buttons, and Calendar chip highlight after a single or multi-row selection in List view (FI4.7).
    private void selectBookingsFromTable(List<Booking> bookings) {
        selectedBookings.clear();
        if (bookings != null) {
            for (Booking booking : bookings) {
                //Avoid duplicates while copying the currently selected rows from BookingsTable.
                if (booking != null && !selectedBookings.contains(booking)) {
                    selectedBookings.add(booking);
                }
            }
        }
        //Keep selectedBooking set only when exactly one booking is selected; otherwise set it to null (0 or multiple selections).
        this.selectedBooking = (selectedBookings.size() == 1) ? selectedBookings.get(0) : null;

        //Update footer summary text and enable/disable/show/hide the 3 delete buttons.
        updateFooterSelection();
        //Redraw calendar chips so all selected chips turn dark blue and unselected ones return to light blue.
        bookingsPane.getCalendar().refreshCells();
    }

    //Updates the bottom footer summary and enables/shows deletion buttons according to FI4.6, FI4.7, FI4.8, and FI4.10.
    private void updateFooterSelection() {
        //Case 1: nothing selected -> restore default button label, show default text, disable "Cancella singola", and hide "Cancella future" / "Cancella serie".
        if (selectedBookings.isEmpty()) {
            bookingsPane.getDeleteSingleButton().setText("Cancella singola");
            bookingsPane.clearSelectedSummary();
            bookingsPane.setDeleteButtonsState(false, false, false);
            return;
        }

        //Case 2: multiple bookings selected in List view -> show count, update button label for multi-delete, keep it enabled so UC17 2a can report past items, and hide series buttons (FI4.7).
        if (selectedBookings.size() > 1) {
            bookingsPane.setSelectedSummary(selectedBookings.size() + " prenotazioni selezionate");
            bookingsPane.getDeleteSingleButton().setText("Cancella selezionate (" + selectedBookings.size() + ")");
            bookingsPane.setDeleteButtonsState(true, false, false);
            return;
        }

        //Case 3: exactly one booking selected -> restore "Cancella singola" label and build the one-line Italian summary shown on the left side of the footer.
        bookingsPane.getDeleteSingleButton().setText("Cancella singola");
        String summary = DATE_FORMATTER.format(selectedBooking.getDate())
                + " " + formatTimeRange(selectedBooking)
                + " | " + formatClassroomForBooking(selectedBooking)
                + " | " + formatProfessorForBooking(selectedBooking)
                + " (" + formatActivityType(selectedBooking.getActivityType()) + ")";
        bookingsPane.setSelectedSummary(summary);

        //A single booking/occurrence can be deleted only if it has not started yet (FI4.6, FI4.10).
        boolean canDeleteSingle = isFuture(selectedBooking);
        //Series buttons ("Cancella future" / "Cancella serie") appear only for a recurring series that still has future occurrences (UC18, FI4.8).
        boolean canDeleteSeries = (selectedBooking instanceof GroupedBooking)
                && hasFutureOccurrences(((GroupedBooking) selectedBooking).getGroup());
        bookingsPane.setDeleteButtonsState(canDeleteSingle, canDeleteSeries, canDeleteSeries);
    }

    //Returns true only if the booking starts strictly after the current instant from Archive's clock (SRS Glossary, FI3.7, FI4.10).
    private boolean isFuture(Booking booking) {
        LocalDateTime now = LocalDateTime.now(archive.getClock());
        //Combine the booking's date and start hour/minute into a LocalDateTime to compare against 'now'.
        LocalDateTime bookingStart = LocalDateTime.of(
                booking.getDate(),
                LocalTime.of(booking.getStart().getHour().getHour(), booking.getStart().getHour().getMinute())
        );
        //Strictly after 'now': a booking that has already started (or starts at this exact instant) is not future.
        return bookingStart.isAfter(now);
    }

    //Returns true if the recurring series still contains at least one future occurrence (needed to enable series deletion, UC18, FI4.8).
    private boolean hasFutureOccurrences(BookingGroup group) {
        for (Booking occurrence : group.getBookings()) {
            if (isFuture(occurrence)) {
                return true;
            }
        }
        return false;
    }

    //Builds the multi-line Italian hover tooltip for a calendar booking chip.
    private String buildBookingTooltip(Booking booking) {
        StringBuilder sb = new StringBuilder();
        sb.append(DATE_FORMATTER.format(booking.getDate()))
                .append(" ")
                .append(formatTimeRange(booking))
                .append("\nAula: ").append(formatClassroomForBooking(booking))
                .append("\nDocente: ").append(formatProfessorForBooking(booking))
                .append("\n").append(formatActivityType(booking.getActivityType()))
                .append(": ").append(booking.getDescription());
        //Add series info on a final line only if this booking belongs to a recurring series.
        if (booking instanceof GroupedBooking) {
            sb.append("\n").append(formatSeriesLabel(booking));
        }
        return sb.toString();
    }

    //Formats a Classroom for dropdowns, table rows, and tooltips, appending "[eliminata]" if soft-deleted (FI4.12).
    private String formatClassroomLabel(Classroom classroom) {
        String base = classroom.getId() + " - " + classroom.getName() + " (Edificio " + classroom.getBuilding() + ")";
        return classroom.isDeleted() ? base + " [eliminata]" : base;
    }

    //Looks up a booking's classroom in Archive (including soft-deleted ones, FI4.11) and formats it; falls back to "[non trovata]" if missing.
    private String formatClassroomForBooking(Booking booking) {
        Classroom classroom = archive.getClassroom(booking.getClassroomId(), true);
        if (classroom == null) {
            return booking.getClassroomId() + " [non trovata]";
        }
        return formatClassroomLabel(classroom);
    }

    //Formats a Professor as "Cognome Nome (email)", appending "[eliminato]" if soft-deleted (FI4.12).
    private String formatProfessorLabel(Professor professor) {
        String base = professor.getSurname() + " " + professor.getName() + " (" + professor.getEmail() + ")";
        return professor.isDeleted() ? base + " [eliminato]" : base;
    }

    //Looks up a booking's professor in Archive (including soft-deleted ones, FI4.11) and formats them; falls back to "[non trovato]" if missing.
    private String formatProfessorForBooking(Booking booking) {
        Professor professor = archive.getProfessor(booking.getProfessorEmail(), true);
        if (professor == null) {
            return booking.getProfessorEmail() + " [non trovato]";
        }
        return formatProfessorLabel(professor);
    }

    //Formats a BookingHour as 2-digit HH:MM (e.g., "09:00" instead of BookingHour's "9:00") per NF3.
    private static String formatHour(BookingHour hour) {
        return String.format(Locale.ROOT, "%02d:%02d", hour.getHour(), hour.getMinute());
    }

    //Formats a booking's start and end hours as "HH:MM - HH:MM" per NF3.
    private static String formatTimeRange(Booking booking) {
        return formatHour(booking.getStart().getHour()) + " - " + formatHour(booking.getEnd().getHour());
    }

    //Returns "Singola" for isolated bookings or "Serie (gg/mm - gg/mm)" for recurring series occurrences.
    private static String formatSeriesLabel(Booking booking) {
        if (!(booking instanceof GroupedBooking)) {
            return "Singola";
        }
        BookingGroup group = ((GroupedBooking) booking).getGroup();
        if (group.getStartDate() != null && group.getEndDate() != null) {
            return "Serie (" + SHORT_DATE_FORMATTER.format(group.getStartDate())
                    + " - " + SHORT_DATE_FORMATTER.format(group.getEndDate()) + ")";
        }
        return "Serie (" + group.getBookings().size() + " occ.)";
    }

    //Translates an ActivityType enum value into its Italian UI label (ED1.5, NF1).
    private static String formatActivityType(ActivityType type) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case LESSON:
                return "Lezione";
            case EXAM:
                return "Esame";
            case SEMINAR:
                return "Seminario";
            case OTHER:
            default:
                return "Altro";
        }
    }

    //Translates an Italian activity filter label back to ActivityType (returns null for "Tutte" so no filter is applied).
    private static ActivityType parseActivityType(String label) {
        if (label == null || BookingsPane.ALL_ACTIVITIES.equals(label)) {
            return null;
        }
        switch (label) {
            case "Lezione":
                return ActivityType.LESSON;
            case "Esame":
                return ActivityType.EXAM;
            case "Seminario":
                return ActivityType.SEMINAR;
            case "Altro":
                return ActivityType.OTHER;
            default:
                return null;
        }
    }

    //Wires the top-bar "Cerca aule libere" and "+ Nuova prenotazione" buttons and the 3 footer deletion buttons (UC11-UC13, UC17, UC18).
    private void bindActionButtons() {
        bookingsPane.getFindAvailableButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                if (onOpenAvailableSearch != null) {
                    onOpenAvailableSearch.run();
                }
            }
        });
        bookingsPane.getCreateNewButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                openNewBookingDialog();
            }
        });

        bookingsPane.getDeleteSingleButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                handleDeleteSingleBooking();
            }
        });

        bookingsPane.getDeleteFutureButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                handleDeleteFutureOccurrencesFromDate();
            }
        });

        bookingsPane.getDeleteSeriesButton().setOnAction(new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                handleDeleteAllFutureSeriesOccurrences();
            }
        });
    }

    /**
     * @brief Registers a callback invoked when the operator clicks "Cerca aule
     * libere" (UC11).
     * @param callback Action opening the availability search dialog, or `null`
     * to clear.
     */
    public void setOnOpenAvailableSearch(Runnable callback) {
        this.onOpenAvailableSearch = callback;
    }

    /**
     * @brief Switches to Calendar view and filters bookings for the given
     * classroom (called by the "Mostra" action in the Classrooms section,
     * FI4.2).
     * @param classroom Classroom whose bookings should be displayed (ignored if
     * `null`).
     */
    public void filterByClassroom(Classroom classroom) {
        if (classroom == null) {
            return;
        }
        refreshFilterDropdowns();
        String targetLabel = findLabelByValueIgnoreCase(labelToClassroomId, classroom.getId());

        //Reset other filters and select only this classroom without triggering intermediate refreshes.
        updatingFilters = true;
        bookingsPane.resetFilterControls();
        if (targetLabel != null) {
            bookingsPane.getClassroomDropdown().setValue(targetLabel);
        }
        updatingFilters = false;

        bookingsPane.showCalendarView();
        applyFiltersAndRefreshViews();
    }

    /**
     * @brief Switches to Calendar view and filters bookings for the given
     * professor (called by the "Mostra" action in the Professors section,
     * FI4.3).
     * @param professor Professor whose bookings should be displayed (ignored if
     * `null`).
     */
    public void filterByProfessor(Professor professor) {
        if (professor == null) {
            return;
        }
        refreshFilterDropdowns();
        String targetLabel = findLabelByValueIgnoreCase(labelToProfessorEmail, professor.getEmail());

        //Reset other filters and select only this professor without triggering intermediate refreshes.
        updatingFilters = true;
        bookingsPane.resetFilterControls();
        if (targetLabel != null) {
            bookingsPane.getProfessorDropdown().setValue(targetLabel);
        }
        updatingFilters = false;

        bookingsPane.showCalendarView();
        applyFiltersAndRefreshViews();
    }

    /**
     * @brief Opens the modal dialog to create a new single booking or recurring
     * series (UC12, UC13).
     */
    public void openNewBookingDialog() {
        showNewBookingDialog(null, null, null, null);
    }

    /**
     * @brief Opens `NewBookingDialog` in single-booking mode prefilled with an
     * available classroom, date, and time slot (UC11 -> UC12).
     * @param classroom Classroom chosen from availability search (may be
     * `null`).
     * @param date Booking date to prefill (may be `null`).
     * @param startHour Start hour to prefill (may be `null`).
     * @param endHour End hour to prefill (may be `null`).
     */
    public void openNewBookingPrefilled(Classroom classroom, LocalDate date, BookingHour startHour, BookingHour endHour) {
        showNewBookingDialog(classroom, date, startHour, endHour);
    }

    //Opens NewBookingDialog populated with active classrooms/professors and optionally prefills single-booking fields.
    private void showNewBookingDialog(Classroom prefillClassroom, LocalDate prefillDate, BookingHour prefillStart, BookingHour prefillEnd) {
        //Collect only active classrooms and active professors (IU4, FI3.3, FI3.4).
        final Map<String, String> activeClassrooms = new HashMap<>();
        List<String> classroomLabels = collectActiveClassroomLabels(activeClassrooms);

        final Map<String, String> activeProfessors = new HashMap<>();
        List<String> professorLabels = collectActiveProfessorLabels(activeProfessors);

        //Enforce UC12/UC13 precondition: at least one active classroom and one active professor must exist.
        if (classroomLabels.isEmpty() || professorLabels.isEmpty()) {
            showErrorAlert(
                    "Impossibile creare una prenotazione",
                    "Dati mancanti in archivio.",
                    "Per inserire una prenotazione devono esistere almeno un'aula attiva e un docente attivo."
            );
            return;
        }

        final NewBookingDialog dialog = new NewBookingDialog();
        dialog.setClassrooms(classroomLabels);
        dialog.setProfessors(professorLabels);

        //Prefill single-booking fields when launched from UC11 ("Cerca aule libere" -> "Prenota").
        if (prefillClassroom != null || prefillDate != null || prefillStart != null || prefillEnd != null) {
            String prefillRoomLabel = (prefillClassroom == null)
                    ? null
                    : findLabelByValueIgnoreCase(activeClassrooms, prefillClassroom.getId());
            String prefillStartText = (prefillStart == null) ? null : formatHour(prefillStart);
            String prefillEndText = (prefillEnd == null) ? null : formatHour(prefillEnd);
            dialog.prefillSingleBooking(prefillRoomLabel, prefillDate, prefillStartText, prefillEndText);
        }

        //Intercept Save with an event filter so the dialog stays open if validation, conflicts, or I/O save fail (IU3).
        dialog.getSaveButton().addEventFilter(ActionEvent.ACTION, new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                event.consume();
                handleSaveBooking(dialog, activeClassrooms, activeProfessors);
            }
        });

        dialog.showAndWait();
    }

    //Finds the dropdown label whose mapped key (classroom code or professor email) matches targetValue case-insensitively.
    private static String findLabelByValueIgnoreCase(Map<String, String> labelToKey, String targetValue) {
        if (targetValue == null) {
            return null;
        }
        for (Map.Entry<String, String> entry : labelToKey.entrySet()) {
            if (targetValue.equalsIgnoreCase(entry.getValue())) {
                return entry.getKey();
            }
        }
        return null;
    }

    //Validates common fields from NewBookingDialog and dispatches to single-booking (UC12) or series (UC13) saving.
    private void handleSaveBooking(NewBookingDialog dialog, Map<String, String> activeClassrooms, Map<String, String> activeProfessors) {
        dialog.clearError();

        //Validate required common fields (ED1.3, ED1.5, IU3, IU4).
        String classroomLabel = dialog.getSelectedClassroom();
        String classroomId = (classroomLabel == null) ? null : activeClassrooms.get(classroomLabel);
        if (classroomId == null) {
            dialog.showError("Seleziona un'aula attiva.");
            return;
        }

        String professorLabel = dialog.getSelectedProfessor();
        String professorEmail = (professorLabel == null) ? null : activeProfessors.get(professorLabel);
        if (professorEmail == null) {
            dialog.showError("Seleziona un docente attivo.");
            return;
        }

        ActivityType activityType = parseActivityType(dialog.getSelectedActivityType());
        if (activityType == null) {
            dialog.showError("Seleziona un tipo di attività valido.");
            return;
        }

        String description = dialog.getDescription();
        if (description.isEmpty()) {
            dialog.showError("Inserisci la denominazione dell'attività.");
            return;
        }

        if (dialog.isRecurringMode()) {
            handleSaveSeriesBooking(dialog, classroomId, professorEmail, activityType, description);
        } else {
            handleSaveSingleBooking(dialog, classroomId, professorEmail, activityType, description);
        }
    }

    //Validates, checks conflicts, and saves a single booking (UC12, UC14, FI3.3, FI3.6-FI3.9, FI3.11-FI3.13, FI5.2, FI5.5).
    private void handleSaveSingleBooking(NewBookingDialog dialog, String classroomId, String professorEmail, ActivityType activityType, String description) {
        LocalDate date = dialog.getSingleDate();
        if (date == null) {
            dialog.showError(dialog.isSingleDateMalformed()
                    ? "Formato data non valido: usa gg/mm/aaaa."
                    : "Inserisci la data della prenotazione (gg/mm/aaaa).");
            return;
        }
        //Enforce weekday constraint Monday-Friday (FI3.9).
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            dialog.showError("Le prenotazioni sono consentite solo dal lunedì al venerdì.");
            return;
        }

        BookingHour startHour = parseBookingHour(dialog.getSingleStartHour());
        BookingHour endHour = parseBookingHour(dialog.getSingleEndHour());
        if (startHour == null || endHour == null) {
            dialog.showError("Seleziona orari validi tra le 08:00 e le 20:00 (multipli di 15 minuti).");
            return;
        }
        //End time must be strictly after start time (FI3.6).
        if (!startHour.isBefore(endHour)) {
            dialog.showError("L'ora di fine deve essere successiva all'ora di inizio.");
            return;
        }

        SingleBooking booking = new SingleBooking(classroomId, professorEmail, date, startHour, endHour, description, activityType);

        //Reject bookings starting at or before the current instant (FI3.7).
        if (!isFuture(booking)) {
            dialog.showError("Non è possibile inserire una prenotazione in una data o fascia oraria già iniziata o passata.");
            return;
        }

        //Check classroom and professor overlaps without modifying Archive yet (UC14).
        BookingRequest request = archive.requestBooking(booking);
        if (!request.success()) {
            showConflictsDialog(dialog, null, Collections.singletonList(request));
            return;
        }

        //Apply and persist automatically; Archive rolls back in memory on IOException (FI5.2, FI5.5).
        try {
            request.apply();
            dialog.closeDialog();
            setSingleSelectedBooking(booking);
            refresh();
            YearMonth targetMonth = YearMonth.from(date);
            if (!targetMonth.equals(bookingsPane.getCalendar().currentMonthProperty().get())) {
                bookingsPane.getCalendar().currentMonthProperty().set(targetMonth);
            }
        } catch (IOException ex) {
            dialog.showError("Errore di salvataggio su file: la prenotazione è stata annullata (" + safeErrorMessage(ex) + ").");
        }
    }

    //Validates, builds via BookingGroupBuilder, checks all occurrences for conflicts, and saves a recurring series (UC13, UC14, FI3.4-FI3.14, FI5.2, FI5.5).
    private void handleSaveSeriesBooking(NewBookingDialog dialog, String classroomId, String professorEmail, ActivityType activityType, String description) {
        LocalDate startDate = dialog.getSeriesStartDate();
        LocalDate endDate = dialog.getSeriesEndDate();
        if (startDate == null || endDate == null) {
            if (dialog.isSeriesStartDateMalformed() || dialog.isSeriesEndDateMalformed()) {
                dialog.showError("Formato data non valido: usa gg/mm/aaaa per data di inizio e fine serie.");
            } else {
                dialog.showError("Inserisci sia la data di inizio che la data di fine serie (gg/mm/aaaa).");
            }
            return;
        }
        if (endDate.isBefore(startDate)) {
            dialog.showError("La data di fine serie non può precedere la data di inizio.");
            return;
        }

        Set<DayOfWeek> weekdays = dialog.getSelectedWeekdays();
        if (weekdays.isEmpty()) {
            dialog.showError("Seleziona almeno un giorno della settimana (Lun-Ven).");
            return;
        }

        //BookingTimeInterval requires a weekday date, so we use a fixed placeholder week starting on Monday 2026-01-05 (Mon-Fri);
        //these placeholder dates are ignored by BookingGroupBuilder.build(), which only reads the start/end hours and uses [startDate, endDate] for real occurrences.
        Map<DayOfWeek, BookingTimeInterval> schedule = new EnumMap<>(DayOfWeek.class);
        LocalDate referenceMonday = LocalDate.of(2026, 1, 5);
        for (DayOfWeek day : weekdays) {
            BookingHour startHour = parseBookingHour(dialog.getStartHourFor(day));
            BookingHour endHour = parseBookingHour(dialog.getEndHourFor(day));
            if (startHour == null || endHour == null) {
                dialog.showError("Seleziona orari validi (08:00-20:00, passi di 15 min) per " + formatWeekdayItalian(day) + ".");
                return;
            }
            if (!startHour.isBefore(endHour)) {
                dialog.showError("Per " + formatWeekdayItalian(day) + " l'ora di fine deve essere successiva all'ora di inizio.");
                return;
            }
            LocalDate refDay = referenceMonday.with(day);
            schedule.put(day, new BookingTimeInterval(new BookingTime(refDay, startHour), new BookingTime(refDay, endHour)));
        }

        //Delegate occurrence generation and minimum-2-occurrences check (FI3.5, FI3.10) to BookingGroupBuilder.
        BookingGroup group;
        try {
            group = new BookingGroupBuilder().setClassroom(classroomId).setProfessor(professorEmail).setActivity(activityType, description).setPeriod(startDate, endDate).setRecurrence(schedule).build();
        } catch (IllegalArgumentException ex) {
            //Triggered mainly by FI3.10 when a selected weekday occurs fewer than twice in [startDate, endDate].
            dialog.showError("Ogni giorno selezionato deve ripetersi almeno due volte nel periodo indicato. Per una prenotazione isolata usa la modalità Singola.");
            return;
        }

        //Verify that every generated occurrence starts strictly after the current instant (FI3.7).
        Booking firstOccurrence = null;
        for (Booking occurrence : group.getBookings()) {
            if (firstOccurrence == null) {
                firstOccurrence = occurrence;
            }
            if (!isFuture(occurrence)) {
                dialog.showError("Almeno un'occorrenza della serie ("
                        + DATE_FORMATTER.format(occurrence.getDate()) + " " + formatHour(occurrence.getStart().getHour())
                        + ") inizia prima dell'istante corrente.");
                return;
            }
        }

        //Validate all occurrences atomically without mutating Archive (UC14, FI3.14).
        GroupBookingRequest groupRequest = archive.requestBooking(group);
        if (!groupRequest.success()) {
            showConflictsDialog(dialog, group, groupRequest.getFailedRequests());
            return;
        }

        //Apply and persist the entire series atomically; Archive rolls back on IOException (FI5.2, FI5.5).
        try {
            groupRequest.apply();
            dialog.closeDialog();
            setSingleSelectedBooking(firstOccurrence);
            refresh();
            if (firstOccurrence != null) {
                YearMonth targetMonth = YearMonth.from(firstOccurrence.getDate());
                if (!targetMonth.equals(bookingsPane.getCalendar().currentMonthProperty().get())) {
                    bookingsPane.getCalendar().currentMonthProperty().set(targetMonth);
                }
            }
        } catch (IOException ex) {
            dialog.showError("Errore di salvataggio su file: la serie è stata annullata (" + safeErrorMessage(ex) + ").");
        }
    }

    //Displays ConflictsDialog listing every conflicting occurrence, its overlap details (FI3.13), and proposed alternatives for series (UC15, FI3.18-FI3.20).
    private void showConflictsDialog(final NewBookingDialog parentDialog, final BookingGroup group, List<BookingRequest> failedRequests) {
        final ConflictsDialog conflictsDialog = new ConflictsDialog();
        boolean isSeries = (group != null);

        final List<Alternative> proposedAlternatives = new ArrayList<>();
        boolean allHaveAlternatives = isSeries && !failedRequests.isEmpty();

        List<ConflictsDialog.ConflictRow> rows = new ArrayList<>(failedRequests.size());
        for (BookingRequest failed : failedRequests) {
            Booking requested = failed.getAddedBooking();
            String occurrenceText = DATE_FORMATTER.format(requested.getDate())
                    + " " + formatTimeRange(requested)
                    + " - Aula " + requested.getClassroomId();
            String conflictText = formatConflictDetails(failed);
            String alternativeText;

            if (!isSeries) {
                alternativeText = "Non applicabile (prenotazione singola)";
            } else {
                List<Alternative> found = archive.findAlternatives(failed);
                if (!found.isEmpty()) {
                    Alternative alt = found.get(0);
                    proposedAlternatives.add(alt);
                    alternativeText = formatAlternativeLabel(alt);
                } else {
                    allHaveAlternatives = false;
                    alternativeText = "Nessuna alternativa disponibile";
                }
            }
            rows.add(new ConflictsDialog.ConflictRow(occurrenceText, conflictText, alternativeText));
        }

        if (!isSeries) {
            conflictsDialog.setSummary("Impossibile registrare la prenotazione: rilevato un conflitto con prenotazioni esistenti.");
        } else if (allHaveAlternatives) {
            String countText = (failedRequests.size() == 1)
                    ? "Rilevata 1 occorrenza in conflitto"
                    : "Rilevate " + failedRequests.size() + " occorrenze in conflitto";
            conflictsDialog.setSummary(countText + ": sono disponibili alternative valide per tutte le occorrenze.");
        } else {
            String countText = (failedRequests.size() == 1)
                    ? "rilevata 1 occorrenza in conflitto"
                    : "rilevate " + failedRequests.size() + " occorrenze in conflitto";
            conflictsDialog.setSummary("Impossibile registrare la serie: " + countText + " e non esistono alternative per tutte (nessuna occorrenza salvata).");
        }

        conflictsDialog.setConflicts(rows);
        //Enable "Accetta alternative" only when every conflicting series occurrence has a valid alternative (FI3.19, FI3.20).
        conflictsDialog.setAcceptEnabled(allHaveAlternatives);

        if (allHaveAlternatives) {
            //Intercept Accept with an event filter so ConflictsDialog stays open if re-validation or I/O save fails (FI5.5).
            conflictsDialog.getAcceptButton().addEventFilter(ActionEvent.ACTION, new EventHandler<ActionEvent>() {
                @Override
                public void handle(ActionEvent event) {
                    event.consume();
                    handleAcceptSeriesAlternatives(parentDialog, conflictsDialog, group, proposedAlternatives);
                }
            });
        }

        conflictsDialog.showAndWait();
    }

    //Replaces conflicting occurrences in the unsaved series with accepted alternatives and registers the series atomically (UC15, FI3.19, FI5.2, FI5.5).
    private void handleAcceptSeriesAlternatives(NewBookingDialog parentDialog, ConflictsDialog conflictsDialog, BookingGroup group, List<Alternative> alternatives) {
        conflictsDialog.clearError();

        List<GroupedBooking> removedOriginals = new ArrayList<>();
        List<GroupedBooking> addedReplacements = new ArrayList<>();

        try {
            //Apply each replacement in memory on the unsaved BookingGroup, tracking changes for rollback on failure.
            for (Alternative alt : alternatives) {
                GroupedBooking original = (GroupedBooking) alt.getOriginal();
                Booking proposed = alt.getProposal().getAddedBooking();

                if (group.removeOccurrence(original)) {
                    removedOriginals.add(original);
                }

                BookingRequest addReq = group.add(proposed.getClassroomId(), proposed.getDate(), proposed.getStart().getHour(), proposed.getEnd().getHour());
                if (!addReq.success()) {
                    rollbackGroupReplacements(group, addedReplacements, removedOriginals);
                    conflictsDialog.showError("Impossibile applicare una delle alternative proposte alla serie.");
                    return;
                }
                addReq.apply();
                addedReplacements.add((GroupedBooking) addReq.getAddedBooking());
            }

            //Re-verify that every occurrence still starts after the current instant (FI3.7) and collect the first one for selection.
            Booking firstOccurrence = null;
            for (Booking occurrence : group.getBookings()) {
                if (firstOccurrence == null) {
                    firstOccurrence = occurrence;
                }
                if (!isFuture(occurrence)) {
                    rollbackGroupReplacements(group, addedReplacements, removedOriginals);
                    conflictsDialog.showError("Almeno un'occorrenza della serie inizia prima dell'istante corrente.");
                    return;
                }
            }

            //Re-validate the whole modified series atomically before saving (FI3.14, FI3.19).
            GroupBookingRequest modifiedRequest = archive.requestBooking(group);
            if (!modifiedRequest.success()) {
                rollbackGroupReplacements(group, addedReplacements, removedOriginals);
                conflictsDialog.showError("Le alternative proposte non sono più disponibili. Chiudi la finestra e riprova.");
                return;
            }

            modifiedRequest.apply();
            conflictsDialog.closeDialog();
            parentDialog.closeDialog();
            setSingleSelectedBooking(firstOccurrence);
            refresh();
            if (firstOccurrence != null) {
                YearMonth targetMonth = YearMonth.from(firstOccurrence.getDate());
                if (!targetMonth.equals(bookingsPane.getCalendar().currentMonthProperty().get())) {
                    bookingsPane.getCalendar().currentMonthProperty().set(targetMonth);
                }
            }
        } catch (IOException ex) {
            rollbackGroupReplacements(group, addedReplacements, removedOriginals);
            conflictsDialog.showError("Errore di salvataggio su file: la serie è stata annullata (" + safeErrorMessage(ex) + ").");
        }
    }

    //Restores the original occurrences inside an unsaved BookingGroup if accepting or saving alternatives fails.
    private static void rollbackGroupReplacements(BookingGroup group, List<GroupedBooking> addedReplacements, List<GroupedBooking> removedOriginals) {
        for (GroupedBooking added : addedReplacements) {
            group.removeOccurrence(added);
        }
        for (GroupedBooking original : removedOriginals) {
            BookingRequest restoreReq = group.add(original.getClassroomId(), original.getDate(), original.getStart().getHour(), original.getEnd().getHour());
            if (restoreReq.success()) {
                try {
                    restoreReq.apply();
                } catch (IOException ignored) {
                    //BookingGroup.add().apply() only updates the in-memory BookingList.
                }
            }
        }
    }

    //Formats an Alternative proposal in Italian showing date, time range, and classroom details (FI3.18, NF1, NF3).
    private String formatAlternativeLabel(Alternative alternative) {
        Booking proposed = alternative.getProposal().getAddedBooking();
        return DATE_FORMATTER.format(proposed.getDate())
                + " " + formatTimeRange(proposed)
                + " - " + formatClassroomForBooking(proposed);
    }

    //Formats classroom and/or professor collision details for a failed BookingRequest (FI3.11-FI3.13).
    private String formatConflictDetails(BookingRequest failed) {
        Booking requested = failed.getAddedBooking();
        StringBuilder sb = new StringBuilder();

        Collision classroomCol = failed.getClassroomCollision();
        if (classroomCol != null) {
            sb.append("Conflitto aula: ").append(formatOverlappingBookings(requested, classroomCol));
        }

        Collision professorCol = failed.getProfessorCollision();
        if (professorCol != null) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("Conflitto docente: ").append(formatOverlappingBookings(requested, professorCol));
        }

        return sb.toString();
    }

    //Describes the existing booking(s) inside a Collision that strictly overlap with the requested booking (FI3.13).
    private String formatOverlappingBookings(Booking requested, Collision collision) {
        List<String> descriptions = new ArrayList<>();
        Booking before = collision.getBefore();
        Booking after = collision.getAfter();

        if (before != null && requested.overlaps(before)) {
            descriptions.add(describeExistingBooking(before));
        }
        if (after != null && requested.overlaps(after) && !after.equals(before)) {
            descriptions.add(describeExistingBooking(after));
        }
        //Fallback in case neither matched overlaps() check explicitly.
        if (descriptions.isEmpty()) {
            if (before != null) {
                descriptions.add(describeExistingBooking(before));
            }
            if (after != null && !after.equals(before)) {
                descriptions.add(describeExistingBooking(after));
            }
        }
        //Join all overlapping booking descriptions with "; " (returns the single entry unchanged if only one overlaps, or both separated by "; ").
        return String.join("; ", descriptions);
    }

    //Builds a compact Italian description of an existing conflicting booking (time, room, professor, activity).
    private String describeExistingBooking(Booking existing) {
        return formatTimeRange(existing)
                + " Aula " + existing.getClassroomId()
                + " (" + formatProfessorForBooking(existing)
                + " - " + formatActivityType(existing.getActivityType())
                + ": " + existing.getDescription() + ")";
    }

    //Collects only active classrooms sorted by code (FI1.10) into labels and populates label -> classroomId map (IU4).
    private List<String> collectActiveClassroomLabels(Map<String, String> targetMap) {
        Set<Classroom> active = new TreeSet<>();
        Iterator<Classroom> it = archive.findClassroom("", null);
        while (it.hasNext()) {
            active.add(it.next());
        }
        List<String> labels = new ArrayList<>(active.size());
        for (Classroom c : active) {
            String label = formatClassroomLabel(c);
            targetMap.put(label, c.getId());
            labels.add(label);
        }
        return labels;
    }

    //Collects only active professors sorted by surname/name (FI2.9) into labels and populates label -> email map (IU4).
    private List<String> collectActiveProfessorLabels(Map<String, String> targetMap) {
        Set<Professor> active = new TreeSet<>();
        Iterator<Professor> it = archive.findProfessor("");
        while (it.hasNext()) {
            active.add(it.next());
        }
        List<String> labels = new ArrayList<>(active.size());
        for (Professor p : active) {
            String label = formatProfessorLabel(p);
            targetMap.put(label, p.getEmail());
            labels.add(label);
        }
        return labels;
    }

    //Converts an "HH:MM" time string from NewBookingDialog (e.g., "09:00") into a BookingHour.
    //Uses BookingHour.fromTime(hour, minute) instead of BookingHour.fromString(), because fromString() rejects leading zeros ("08:00", "09:00").
    private static BookingHour parseBookingHour(String text) {
        if (text == null) {
            return null;
        }
        String[] parts = text.trim().split(":");
        if (parts.length != 2) {
            return null;
        }
        try {
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            return BookingHour.fromTime(hour, minute);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    //Translates a weekday enum to its Italian name for inline validation errors (NF1).
    private static String formatWeekdayItalian(DayOfWeek day) {
        switch (day) {
            case MONDAY:
                return "Lunedì";
            case TUESDAY:
                return "Martedì";
            case WEDNESDAY:
                return "Mercoledì";
            case THURSDAY:
                return "Giovedì";
            case FRIDAY:
                return "Venerdì";
            case SATURDAY:
                return "Sabato";
            case SUNDAY:
            default:
                return "Domenica";
        }
    }

    //Returns a non-empty error detail string from an exception for Italian alert/error messages.
    private static String safeErrorMessage(Exception ex) {
        String msg = (ex == null) ? null : ex.getMessage();
        return (msg == null || msg.trim().isEmpty()) ? "errore imprevisto" : msg;
    }

    //Deletes the selected single booking/occurrence, or delegates to multi-delete when multiple rows are selected in List view (UC17, FI4.6, FI4.7, FI4.10, IU2, FI5.2, FI5.5).
    private void handleDeleteSingleBooking() {
        //If multiple rows are selected in List view, run the multi-delete flow instead of single deletion (FI4.7).
        if (selectedBookings.size() > 1) {
            handleDeleteMultipleBookings();
            return;
        }
        if (selectedBooking == null) {
            return;
        }

        //Re-check against Archive's clock at click time so already-started bookings cannot be deleted (FI4.10).
        if (!isFuture(selectedBooking)) {
            showErrorAlert(
                    "Cancellazione non consentita",
                    "Prenotazione già iniziata o conclusa.",
                    "Non è possibile cancellare una prenotazione già iniziata o passata."
            );
            updateFooterSelection();
            return;
        }

        StringBuilder content = new StringBuilder();
        content.append("Data: ").append(DATE_FORMATTER.format(selectedBooking.getDate()))
                .append("\nOrario: ").append(formatTimeRange(selectedBooking))
                .append("\nAula: ").append(formatClassroomForBooking(selectedBooking))
                .append("\nDocente: ").append(formatProfessorForBooking(selectedBooking))
                .append("\nAttività: ").append(formatActivityType(selectedBooking.getActivityType()))
                .append(" - ").append(selectedBooking.getDescription());
        if (selectedBooking instanceof GroupedBooking) {
            content.append("\n\nVerrà rimossa solo questa occorrenza; le altre occorrenze della serie resteranno invariate.");
        }

        boolean confirmed = askConfirmation(
                "Conferma cancellazione",
                "Confermare la cancellazione della prenotazione selezionata?",
                content.toString()
        );
        if (!confirmed) {
            return;
        }

        try {
            archive.removeBooking(selectedBooking);
            setSingleSelectedBooking(null);
            refresh();
        } catch (IOException ex) {
            showErrorAlert(
                    "Errore di salvataggio",
                    "Impossibile salvare la cancellazione su file.",
                    "La modifica è stata annullata per mantenere coerente l'archivio (" + safeErrorMessage(ex) + ")."
            );
            refresh();
        }
    }

    //Deletes all currently selected bookings/occurrences in a single operation after checking that none has started yet (UC17, FI4.7, FI4.10, IU2, FI5.2, FI5.5).
    private void handleDeleteMultipleBookings() {
        //Copy the selection into a local list so iteration stays safe if the UI refreshes during or after deletion.
        List<Booking> targets = new ArrayList<>(selectedBookings);
        if (targets.isEmpty()) {
            return;
        }

        //Check all selected bookings against Archive's clock first; if any is already started or past, list them and delete nothing (UC17 2a, FI4.10).
        List<Booking> nonDeletable = new ArrayList<>();
        for (Booking booking : targets) {
            if (!isFuture(booking)) {
                nonDeletable.add(booking);
            }
        }
        if (!nonDeletable.isEmpty()) {
            StringBuilder details = new StringBuilder();
            details.append("Le seguenti prenotazioni sono già iniziate o concluse e non possono essere cancellate:\n\n");
            //Cap the displayed list at 10 items so the error dialog remains readable on screen.
            int shown = Math.min(nonDeletable.size(), 10);
            for (int i = 0; i < shown; i++) {
                details.append(formatBookingBullet(nonDeletable.get(i))).append("\n");
            }
            if (nonDeletable.size() > shown) {
                details.append("... e altre ").append(nonDeletable.size() - shown).append(" prenotazioni.\n");
            }
            details.append("\nNessuna prenotazione è stata cancellata.");
            showErrorAlert(
                    "Cancellazione non consentita",
                    "Almeno una prenotazione selezionata è già iniziata o conclusa.",
                    details.toString()
            );
            updateFooterSelection();
            return;
        }

        //Build the Italian confirmation message stating how many bookings will be deleted and listing them (UC17, IU2).
        StringBuilder content = new StringBuilder();
        content.append("Verranno cancellate ").append(targets.size()).append(" prenotazioni:\n\n");
        int shown = Math.min(targets.size(), 10);
        for (int i = 0; i < shown; i++) {
            content.append(formatBookingBullet(targets.get(i))).append("\n");
        }
        if (targets.size() > shown) {
            content.append("... e altre ").append(targets.size() - shown).append(" prenotazioni.\n");
        }

        //Check the full target list (not only the first 10 shown) to inform the operator when series occurrences are included (UC17).
        boolean includesSeriesOccurrence = false;
        for (Booking booking : targets) {
            if (booking instanceof GroupedBooking) {
                includesSeriesOccurrence = true;
                break;
            }
        }
        if (includesSeriesOccurrence) {
            content.append("\nPer le prenotazioni appartenenti a una serie verranno rimosse solo le occorrenze selezionate; le altre occorrenze resteranno invariate.");
        }

        boolean confirmed = askConfirmation(
                "Conferma cancellazione multipla",
                "Confermare la cancellazione di " + targets.size() + " prenotazioni selezionate?",
                content.toString()
        );
        if (!confirmed) {
            return;
        }

        //Remove each selected booking through Archive and persist changes; refresh even on IOException to stay in sync with disk (FI5.2, FI5.5).
        try {
            for (Booking booking : targets) {
                archive.removeBooking(booking);
            }
            setSingleSelectedBooking(null);
            refresh();
        } catch (IOException ex) {
            showErrorAlert(
                    "Errore di salvataggio",
                    "Impossibile salvare la cancellazione multipla su file.",
                    "La modifica non riuscita è stata annullata per mantenere coerente l'archivio (" + safeErrorMessage(ex) + ")."
            );
            refresh();
        }
    }

    //Formats a compact single-line Italian bullet describing a booking for multi-delete error and confirmation dialogs.
    private String formatBookingBullet(Booking booking) {
        return "• " + DATE_FORMATTER.format(booking.getDate())
                + " " + formatTimeRange(booking)
                + " | " + formatClassroomForBooking(booking)
                + " | " + formatProfessorForBooking(booking)
                + " (" + formatActivityType(booking.getActivityType()) + ")";
    }

    //Deletes future occurrences of the selected recurring series starting from a user-chosen date >= today (UC18 3a, FI4.9, FI4.10, IU2, FI5.2, FI5.5).
    private void handleDeleteFutureOccurrencesFromDate() {
        if (!(selectedBooking instanceof GroupedBooking)) {
            return;
        }

        BookingGroup group = ((GroupedBooking) selectedBooking).getGroup();
        LocalDate today = LocalDate.now(archive.getClock());

        //Default start date: the selected occurrence's date if not in the past, otherwise today.
        LocalDate defaultStart = selectedBooking.getDate().isBefore(today) ? today : selectedBooking.getDate();
        LocalDate chosenDate = askStartDateForSeriesDeletion(group, defaultStart);
        if (chosenDate == null) {
            return;
        }

        List<Booking> toRemove = new ArrayList<>();
        int totalFutureCount = 0;
        for (Booking occurrence : group.getBookings()) {
            if (isFuture(occurrence)) {
                totalFutureCount++;
                if (!occurrence.getDate().isBefore(chosenDate)) {
                    toRemove.add(occurrence);
                }
            }
        }

        //Defensive guard in case the clock passed the last matching occurrence's start time right after closing the date dialog (FI4.10).
        if (toRemove.isEmpty()) {
            showErrorAlert(
                    "Nessuna occorrenza cancellabile",
                    "Nessuna occorrenza futura trovata dalla data scelta.",
                    "Dal " + DATE_FORMATTER.format(chosenDate) + " in poi la serie non ha occorrenze non ancora iniziate."
            );
            return;
        }

        String countLabel = (toRemove.size() == 1)
                ? "1 occorrenza futura"
                : toRemove.size() + " occorrenze future";
        String content = "Verranno cancellate " + countLabel + " della serie a partire dal "
                + DATE_FORMATTER.format(chosenDate) + ".\n"
                + "Attività: " + formatActivityType(group.getActivityType()) + " - " + group.getDescription() + "\n"
                + "Le eventuali occorrenze precedenti o già iniziate resteranno conservate.";

        boolean confirmed = askConfirmation(
                "Conferma cancellazione occorrenze future",
                "Confermare la cancellazione delle occorrenze future dal " + DATE_FORMATTER.format(chosenDate) + "?",
                content
        );
        if (!confirmed) {
            return;
        }

        try {
            //If all future occurrences of the series are included, use Archive's atomic batch removal directly.
            if (toRemove.size() == totalFutureCount) {
                archive.removeFutureBookings(group);
            } else {
                for (Booking occurrence : toRemove) {
                    archive.removeBooking(occurrence);
                }
            }
            setSingleSelectedBooking(null);
            refresh();
        } catch (IOException ex) {
            showErrorAlert(
                    "Errore di salvataggio",
                    "Impossibile salvare la cancellazione delle occorrenze su file.",
                    "Si è verificato un errore durante il salvataggio (" + safeErrorMessage(ex) + ")."
            );
            refresh();
        }
    }

    //Deletes all future occurrences of the selected recurring series while preserving past ones (UC18, FI4.8, FI4.10, IU2, FI5.2, FI5.5).
    private void handleDeleteAllFutureSeriesOccurrences() {
        if (!(selectedBooking instanceof GroupedBooking)) {
            return;
        }

        BookingGroup group = ((GroupedBooking) selectedBooking).getGroup();
        int futureCount = 0;
        int pastCount = 0;
        for (Booking occurrence : group.getBookings()) {
            if (isFuture(occurrence)) {
                futureCount++;
            } else {
                pastCount++;
            }
        }

        //UC18 alternative flow 1a: series has no future occurrences left.
        if (futureCount == 0) {
            showErrorAlert(
                    "Nessuna occorrenza cancellabile",
                    "La serie non ha occorrenze future.",
                    "Tutte le occorrenze della serie sono già iniziate o concluse e non possono essere cancellate."
            );
            updateFooterSelection();
            return;
        }

        String countLabel = (futureCount == 1)
                ? "1 occorrenza futura"
                : futureCount + " occorrenze future";
        StringBuilder content = new StringBuilder();
        content.append("Verranno cancellate tutte le ").append(countLabel).append(" della serie.\n")
                .append("Attività: ").append(formatActivityType(group.getActivityType()))
                .append(" - ").append(group.getDescription());
        if (pastCount > 0) {
            content.append("\n\nLe ").append(pastCount)
                    .append(" occorrenze già iniziate o concluse resteranno conservate nello storico.");
        }

        boolean confirmed = askConfirmation(
                "Conferma cancellazione serie",
                "Confermare la cancellazione di tutte le occorrenze future della serie?",
                content.toString()
        );
        if (!confirmed) {
            return;
        }

        try {
            archive.removeFutureBookings(group);
            setSingleSelectedBooking(null);
            refresh();
        } catch (IOException ex) {
            showErrorAlert(
                    "Errore di salvataggio",
                    "Impossibile salvare la cancellazione della serie su file.",
                    "La modifica è stata annullata per mantenere coerente l'archivio (" + safeErrorMessage(ex) + ")."
            );
            refresh();
        }
    }

    //Shows a small Italian modal dialog asking for the cutoff date >= today (UC18 3a, FI4.9, NF1, NF3); returns null if cancelled.
    private LocalDate askStartDateForSeriesDeletion(final BookingGroup group, LocalDate defaultDate) {
        final LocalDate today = LocalDate.now(archive.getClock());
        final Dialog<LocalDate> dialog = new Dialog<>();
        dialog.setTitle("Cancella occorrenze future da data");
        dialog.setHeaderText("Scegli la data di partenza (gg/mm/aaaa)");

        URL cssUrl = getClass().getResource("/styles/booking-dialog.css");
        if (cssUrl != null) {
            dialog.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType continueType = new ButtonType("Continua", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(cancelType, continueType);

        ButtonBar buttonBar = (ButtonBar) dialog.getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CO");
        }
        Button cancelButton = (Button) dialog.getDialogPane().lookupButton(cancelType);
        if (cancelButton != null) {
            cancelButton.getStyleClass().add("cancel-button");
            ButtonBar.setButtonUniformSize(cancelButton, false);
            cancelButton.setMinWidth(Region.USE_PREF_SIZE);
        }

        final DatePicker datePicker = new DatePicker(defaultDate);
        datePicker.setPromptText("gg/mm/aaaa");
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setConverter(new StringConverter<LocalDate>() {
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

        final Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #bf1c1c; -fx-font-size: 12px;");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Label hint = new Label("Verranno rimosse le occorrenze non ancora iniziate a partire dalla data scelta (inclusa).");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);

        VBox box = new VBox(10, hint, datePicker, errorLabel);
        box.setPadding(new Insets(16, 20, 8, 20));
        box.setPrefWidth(380);
        box.setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().setContent(box);

        //Validate cutoff date inline before closing so invalid dates keep the dialog open (UC18 3a.1a, 3a.1b).
        final LocalDate[] acceptedDate = new LocalDate[1];
        Button continueButton = (Button) dialog.getDialogPane().lookupButton(continueType);
        continueButton.getStyleClass().add("save-button");
        ButtonBar.setButtonUniformSize(continueButton, false);
        continueButton.setMinWidth(Region.USE_PREF_SIZE);
        continueButton.addEventFilter(ActionEvent.ACTION, new EventHandler<ActionEvent>() {
            @Override
            public void handle(ActionEvent event) {
                String rawText = datePicker.getEditor().getText();
                LocalDate parsed = (rawText == null || rawText.trim().isEmpty())
                        ? null
                        : datePicker.getConverter().fromString(rawText);

                if (parsed == null) {
                    errorLabel.setText("Inserisci una data valida nel formato gg/mm/aaaa.");
                    errorLabel.setVisible(true);
                    errorLabel.setManaged(true);
                    dialog.getDialogPane().getScene().getWindow().sizeToScene();
                    event.consume();
                    return;
                }
                if (parsed.isBefore(today)) {
                    errorLabel.setText("La data scelta non può essere precedente a oggi (" + DATE_FORMATTER.format(today) + ").");
                    errorLabel.setVisible(true);
                    errorLabel.setManaged(true);
                    dialog.getDialogPane().getScene().getWindow().sizeToScene();
                    event.consume();
                    return;
                }
                boolean hasMatchingFuture = false;
                for (Booking occurrence : group.getBookings()) {
                    if (isFuture(occurrence) && !occurrence.getDate().isBefore(parsed)) {
                        hasMatchingFuture = true;
                        break;
                    }
                }
                if (!hasMatchingFuture) {
                    errorLabel.setText("Dal " + DATE_FORMATTER.format(parsed) + " in poi la serie non ha occorrenze future da cancellare.");
                    errorLabel.setVisible(true);
                    errorLabel.setManaged(true);
                    dialog.getDialogPane().getScene().getWindow().sizeToScene();
                    event.consume();
                    return;
                }
                acceptedDate[0] = parsed;
            }
        });

        dialog.setResultConverter(new Callback<ButtonType, LocalDate>() {
            @Override
            public LocalDate call(ButtonType buttonType) {
                return (buttonType == continueType) ? acceptedDate[0] : null;
            }
        });

        Optional<LocalDate> result = dialog.showAndWait();
        //Return the validated LocalDate if the user clicked "Continua", or null if cancelled or closed.
        return result.isPresent() ? result.get() : null;
    }

    //Displays a blocking Italian confirmation dialog with explicit "Annulla" and "Conferma" buttons (IU2, NF1).
    private boolean askConfirmation(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.getDialogPane().setPrefWidth(460);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        URL cssUrl = getClass().getResource("/styles/booking-dialog.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType confirmType = new ButtonType("Conferma", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(cancelType, confirmType);

        ButtonBar buttonBar = (ButtonBar) alert.getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CO");
        }
        Button cancelButton = (Button) alert.getDialogPane().lookupButton(cancelType);
        if (cancelButton != null) {
            cancelButton.getStyleClass().add("cancel-button");
            ButtonBar.setButtonUniformSize(cancelButton, false);
            cancelButton.setMinWidth(Region.USE_PREF_SIZE);
        }
        Button confirmButton = (Button) alert.getDialogPane().lookupButton(confirmType);
        if (confirmButton != null) {
            confirmButton.getStyleClass().add("danger-button");
            ButtonBar.setButtonUniformSize(confirmButton, false);
            confirmButton.setMinWidth(Region.USE_PREF_SIZE);
        }

        Optional<ButtonType> result = alert.showAndWait();
        //Return true only if the dialog produced a result (not closed externally/empty) and the user clicked "Conferma".
        return result.isPresent() && result.get() == confirmType;
    }

    //Displays a blocking Italian error dialog for invalid ranges or I/O failures (IU3, FI5.5, NF1).
    private void showErrorAlert(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.getDialogPane().setPrefWidth(460);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        URL cssUrl = getClass().getResource("/styles/booking-dialog.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }
        Button okButton = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.getStyleClass().add("save-button");
            ButtonBar.setButtonUniformSize(okButton, false);
            okButton.setMinWidth(Region.USE_PREF_SIZE);
        }

        alert.showAndWait();
    }
}
