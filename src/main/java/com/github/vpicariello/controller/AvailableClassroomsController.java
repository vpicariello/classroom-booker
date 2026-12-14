package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.model.classroom.Classroom;
import com.github.vpicariello.model.time.BookingHour;
import com.github.vpicariello.model.time.BookingTime;
import com.github.vpicariello.model.time.BookingTimeInterval;
import com.github.vpicariello.view.booking.AvailableClassroomsDialog;
import com.github.vpicariello.view.booking.AvailableClassroomsTable.AvailableClassroomRow;
import javafx.scene.control.DialogPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.control.Button;
import java.time.format.ResolverStyle;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the available classrooms search dialog.
 */
public class AvailableClassroomsController {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    @FunctionalInterface
    public interface BookCallback {
        void onBook(Classroom classroom, LocalDate date, BookingHour startHour, BookingHour endHour);
    }

    private final Archive archive;
    private final AvailableClassroomsDialog dialog;

    private BookCallback onBookClassroom;
    private LocalDate lastDate;
    private BookingHour lastStartHour;
    private BookingHour lastEndHour;
    private Classroom pendingClassroom;

    public AvailableClassroomsController(Archive archive) {
        if (archive == null) {
            throw new IllegalArgumentException("archive cannot be null");
        }
        this.archive = archive;
        this.dialog = new AvailableClassroomsDialog();

        bindActions();
        addKeyboardShortcuts();
    }

    private void bindActions() {
        dialog.getSearchButton().setOnAction(event -> handleSearch());
        dialog.getTable().setOnBook(this::handleBookRow);
    }

    private void addKeyboardShortcuts() {
        DialogPane pane = dialog.getDialogPane();
        pane.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && !(event.getTarget() instanceof Button)) {
                event.consume();
                handleSearch();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                event.consume();
                dialog.closeDialog();
            }
        });
    }

    public void setOnBookClassroom(BookCallback callback) {
        this.onBookClassroom = callback;
    }

    /**
     * Opens the dialog prefilled with the next available future weekday slot and runs an initial search.
     */
    public void openDialog() {
        DefaultSlot slot = computeDefaultSlot();
        dialog.reset(slot.date, slot.startHour, slot.endHour);
        handleSearch();
        pendingClassroom = null;
        dialog.showAndWait();
        if (pendingClassroom != null && onBookClassroom != null) {
            onBookClassroom.onBook(pendingClassroom, lastDate, lastStartHour, lastEndHour);
        }
    }

    private DefaultSlot computeDefaultSlot() {
        LocalDateTime now = LocalDateTime.now(archive.getClock());
        LocalDate today = now.toLocalDate();
        DayOfWeek dow = today.getDayOfWeek();

        if (dow == DayOfWeek.SATURDAY) {
            return new DefaultSlot(today.plusDays(2), "09:00", "11:00");
        }
        if (dow == DayOfWeek.SUNDAY) {
            return new DefaultSlot(today.plusDays(1), "09:00", "11:00");
        }
        if (now.toLocalTime().isBefore(LocalTime.of(9, 0))) {
            return new DefaultSlot(today, "09:00", "11:00");
        }

        int nextQuarterMinutes = ((now.getHour() * 60 + now.getMinute()) / 15 + 1) * 15;
        if (nextQuarterMinutes >= 20 * 60) {
            LocalDate nextWeekday = (dow == DayOfWeek.FRIDAY) ? today.plusDays(3) : today.plusDays(1);
            return new DefaultSlot(nextWeekday, "09:00", "11:00");
        }

        int endMinutes = Math.min(nextQuarterMinutes + 120, 20 * 60);
        return new DefaultSlot(today, formatMinutes(nextQuarterMinutes), formatMinutes(endMinutes));
    }

    private static String formatMinutes(int totalMinutes) {
        return String.format("%02d:%02d", totalMinutes / 60, totalMinutes % 60);
    }

    private static final class DefaultSlot {
        private final LocalDate date;
        private final String startHour;
        private final String endHour;

        private DefaultSlot(LocalDate date, String startHour, String endHour) {
            this.date = date;
            this.startHour = startHour;
            this.endHour = endHour;
        }
    }

    private void handleSearch() {
        dialog.setErrorMessage("");
        dialog.setStatusMessage("");

        LocalDate date = parseSelectedDate();
        if (date == null) {
            return;
        }

        DayOfWeek day = date.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            dialog.setErrorMessage("Le prenotazioni sono consentite solo dal lunedì al venerdì.");
            dialog.getTable().clearRows();
            return;
        }

        BookingHour startHour = parseHour(dialog.getStartHourBox().getValue());
        BookingHour endHour = parseHour(dialog.getEndHourBox().getValue());
        if (startHour == null || endHour == null) {
            dialog.setErrorMessage("Seleziona sia l'ora di inizio che l'ora di fine.");
            dialog.getTable().clearRows();
            return;
        }

        if (!startHour.isBefore(endHour)) {
            dialog.setErrorMessage("L'ora di fine deve essere successiva all'ora di inizio.");
            dialog.getTable().clearRows();
            return;
        }

        Integer minCapacity;
        try {
            minCapacity = parseMinCapacity(dialog.getMinCapacityField().getText());
        } catch (IllegalArgumentException e) {
            dialog.setErrorMessage(e.getMessage());
            dialog.getTable().clearRows();
            return;
        }

        BookingTimeInterval interval = new BookingTimeInterval(
                new BookingTime(date, startHour),
                new BookingTime(date, endHour)
        );

        List<Classroom> available = archive.findAvailableClassrooms(interval, minCapacity);
        this.lastDate = date;
        this.lastStartHour = startHour;
        this.lastEndHour = endHour;

        List<AvailableClassroomRow> rows = new ArrayList<>();
        for (Classroom c : available) {
            rows.add(new AvailableClassroomRow(
                    c.getId(),
                    c.getName(),
                    "Edificio " + c.getBuilding().name(),
                    c.getFloor(),
                    c.getCapacity()
            ));
        }

        dialog.getTable().setRows(rows);
        String slotSummary = DATE_FORMATTER.format(date) + ", "
                + dialog.getStartHourBox().getValue() + "-" + dialog.getEndHourBox().getValue();
        if (rows.isEmpty()) {
            dialog.getTable().setEmptyMessage("Nessuna aula disponibile per la fascia oraria indicata.");
            dialog.setStatusMessage("");
        } else if (rows.size() == 1) {
            dialog.setStatusMessage("1 aula disponibile (" + slotSummary + ")");
        } else {
            dialog.setStatusMessage(rows.size() + " aule disponibili (" + slotSummary + ")");
        }
    }

    private void handleBookRow(AvailableClassroomRow row) {
        if (row == null || onBookClassroom == null) {
            return;
        }
        Classroom classroom = archive.getClassroom(row.getId());
        if (classroom == null) {
            return;
        }
        pendingClassroom = classroom;
        dialog.closeDialog();
    }

    private LocalDate parseSelectedDate() {
        String raw = dialog.getDatePicker().getEditor().getText();
        if (raw == null || raw.trim().isEmpty()) {
            dialog.setErrorMessage("Seleziona una data.");
            dialog.getTable().clearRows();
            return null;
        }
        try {
            LocalDate parsed = LocalDate.parse(raw.trim(), DATE_FORMATTER);
            dialog.getDatePicker().setValue(parsed);
            return parsed;
        } catch (DateTimeParseException e) {
            dialog.setErrorMessage("Inserisci una data valida nel formato gg/mm/aaaa.");
            dialog.getTable().clearRows();
            return null;
        }
    }

    private BookingHour parseHour(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String[] parts = value.trim().split(":");
        if (parts.length != 2) {
            return null;
        }
        try {
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            return BookingHour.fromTime(hour, minute);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Integer parseMinCapacity(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            int value = Integer.parseInt(text.trim());
            if (value <= 0) {
                throw new IllegalArgumentException("La capienza minima deve essere un numero intero positivo.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("La capienza minima deve essere un numero intero positivo.");
        }
    }
}
