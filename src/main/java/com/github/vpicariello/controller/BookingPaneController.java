package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.model.booking.ActivityType;
import com.github.vpicariello.model.booking.Booking;
import com.github.vpicariello.model.booking.BookingGroup;
import com.github.vpicariello.model.booking.GroupedBooking;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.filter.Filter;
import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.view.booking.BookingsTable;
import com.github.vpicariello.view.calendar.CalendarCell;
import com.github.vpicariello.view.content.BookingsPane;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Alert;
import javafx.util.Callback;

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

    //Guard flags avoiding recursive listener triggers while updating controls programmatically.
    private boolean updatingFilters = false;
    private boolean updatingSelection = false;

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

    //Listens to row clicks in BookingsTable (List view) and keeps footer summary, delete buttons (visible/enabled state), and calendar chip selection in sync.
    private void bindTableSelection() {
        bookingsPane.getBookingsTable().getSelectionModel().selectedItemProperty().addListener(
                new ChangeListener<BookingsTable.BookingRow>() {
            @Override
            public void changed(ObservableValue<? extends BookingsTable.BookingRow> obs,
                    BookingsTable.BookingRow oldRow, BookingsTable.BookingRow newRow) {
                //Skip events caused by code updates (e.g., refresh or click on a calendar chip) so selectBooking() is not called twice.
                if (updatingSelection) {
                    return;
                }
                if (newRow != null && newRow.getIndex() >= 0 && newRow.getIndex() < displayedBookings.size()) {
                    //Row selected: map its index back to the real Booking and update footer, delete buttons, and calendar highlight.
                    selectBooking(displayedBookings.get(newRow.getIndex()));
                } else {
                    //No row selected: reset footer summary, disable "Cancella singola", and hide "Cancella future" / "Cancella serie".
                    selectBooking(null);
                }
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

        //Drop the old selection if that booking was hidden by the new filters.
        if (selectedBooking != null && !displayedBookings.contains(selectedBooking)) {
            selectedBooking = null;
        }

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

    //Converts displayedBookings into formatted Italian table rows (Passive View) and restores any active row selection.
    private void populateBookingsTable() {
        List<BookingsTable.BookingRow> rows = new ArrayList<>(displayedBookings.size());
        int selectedIndex = -1;

        for (int i = 0; i < displayedBookings.size(); i++) {
            Booking booking = displayedBookings.get(i);
            //Remember the row position of the currently selected booking so we can highlight it again after reloading the table.
            if (booking.equals(selectedBooking)) {
                selectedIndex = i;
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

        //Pause the table selection listener while replacing rows and restoring the highlighted row (avoids calling selectBooking() again).
        updatingSelection = true;
        bookingsPane.getBookingsTable().setBookings(rows);
        if (selectedIndex >= 0) {
            bookingsPane.getBookingsTable().getSelectionModel().select(selectedIndex);
        } else {
            bookingsPane.getBookingsTable().clearSelection();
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
                //True if this booking is currently selected (CalendarCell will highlight it in dark blue).
                boolean selected = booking.equals(selectedBooking);
                //Pass index i so clicking this chip lets bindCalendarCallbacks() find the real Booking in displayedBookings.
                items.add(new CalendarCell.BookingItem(i, label, tooltip, selected));
            }
        }
        return items;
    }

    //Sets the active booking selection and synchronizes List table row, footer summary/delete buttons, and Calendar chip highlight.
    private void selectBooking(Booking booking) {
        this.selectedBooking = booking;

        //Pause the table selection listener so updating the table selection from code does not re-invoke selectBooking().
        updatingSelection = true;
        if (booking == null) {
            bookingsPane.getBookingsTable().clearSelection();
        } else {
            int idx = displayedBookings.indexOf(booking);
            if (idx >= 0) {
                bookingsPane.getBookingsTable().getSelectionModel().select(idx);
            }
        }
        updatingSelection = false;

        //Update footer summary text and enable/disable/show/hide the 3 delete buttons.
        updateFooterSelection();
        //Redraw calendar chips so the selected chip turns dark blue and the previous one returns to light blue.
        bookingsPane.getCalendar().refreshCells();
    }

    //Updates the bottom footer summary and enables/shows deletion buttons according to FI4.6, FI4.8, and FI4.10.
    private void updateFooterSelection() {
        //Case 1: nothing selected -> show default text, disable "Cancella singola", and hide "Cancella future" / "Cancella serie".
        if (selectedBooking == null) {
            bookingsPane.clearSelectedSummary();
            bookingsPane.setDeleteButtonsState(false, false);
            return;
        }

        //Build the one-line Italian summary shown on the left side of the footer.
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
        bookingsPane.setDeleteButtonsState(canDeleteSingle, canDeleteSeries);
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

    //Displays a blocking Italian error dialog for invalid ranges or I/O failures (IU3, FI5.5, NF1).
    private void showErrorAlert(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
