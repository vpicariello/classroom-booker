package com.github.vpicariello.view.calendar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

/**
 * @brief Single day cell inside `BookingCalendarPane` displaying the day number
 * and clickable booking chips (FI4.1).
 *
 * Passive View component: carries no dependency on the `model` package and
 * represents each booking through an immutable `BookingItem`.
 *
 * @author Flavia
 */
public class CalendarCell extends BorderPane {

    /**
     * @brief Immutable view item representing one clickable booking inside a
     * calendar day cell.
     */
    public static final class BookingItem {

        //0-based index linking this chip back to the controller's displayed booking list (Passive View).
        private final int index;
        //Compact Italian label shown on the chip (e.g. "09:00 F3 - Lezione").
        private final String label;
        //Full Italian details shown as a tooltip on hover.
        private final String tooltip;
        //True if this booking is currently selected by the user.
        private final boolean selected;
        //Optional CSS style class distinguishing activity type (e.g. "calendar-booking-chip-exam").
        private final String styleClass;

        /**
         * @brief Creates an immutable calendar booking item.
         * @param index Position in the controller's displayed booking list.
         * @param label Compact label displayed inside the day cell.
         * @param tooltip Full Italian description displayed on mouse hover.
         * @param selected `true` if the booking is currently selected.
         */
        public BookingItem(int index, String label, String tooltip, boolean selected) {
            this(index, label, tooltip, selected, null);
        }

        /**
         * @brief Creates an immutable calendar booking item with an explicit
         * CSS style class.
         * @param index Position in the controller's displayed booking list.
         * @param label Compact label displayed inside the day cell.
         * @param tooltip Full Italian description displayed on mouse hover.
         * @param selected `true` if the booking is currently selected.
         * @param styleClass Optional CSS style class for the chip (if `null` or
         * blank, inferred from `label`).
         */
        public BookingItem(int index, String label, String tooltip, boolean selected, String styleClass) {
            this.index = index;
            this.label = (label == null) ? "" : label;
            this.tooltip = (tooltip == null) ? "" : tooltip;
            this.selected = selected;
            this.styleClass = (styleClass == null || styleClass.trim().isEmpty())
                    ? inferActivityStyleClass(this.label)
                    : styleClass.trim();
        }

        private static String inferActivityStyleClass(String label) {
            String normalized = label.trim().toLowerCase(Locale.ROOT);
            if (normalized.endsWith(" - lezione")) {
                return "calendar-booking-chip-lesson";
            }
            if (normalized.endsWith(" - esame")) {
                return "calendar-booking-chip-exam";
            }
            if (normalized.endsWith(" - seminario")) {
                return "calendar-booking-chip-seminar";
            }
            if (normalized.endsWith(" - altro")) {
                return "calendar-booking-chip-other";
            }
            return "";
        }

        /**
         * @brief Returns the booking index in the controller's displayed list.
         * @return 0-based index.
         */
        public int getIndex() {
            return index;
        }

        /**
         * @brief Returns the compact chip label.
         * @return Chip label text.
         */
        public String getLabel() {
            return label;
        }

        /**
         * @brief Returns the full hover tooltip text.
         * @return Tooltip text (empty if none).
         */
        public String getTooltip() {
            return tooltip;
        }

        /**
         * @brief Returns whether this booking chip is currently selected.
         * @return `true` if selected, `false` otherwise.
         */
        public boolean isSelected() {
            return selected;
        }

        /**
         * @brief Returns the optional CSS style class applied to this chip.
         * @return CSS style class name, or empty string if none.
         */
        public String getStyleClass() {
            return styleClass;
        }
    }

    //Date represented by this calendar cell.
    private final LocalDate date;
    //Vertical list holding clickable booking chips for this day.
    private final VBox bookingsBox = new VBox(3);

    /**
     * @brief Creates a calendar cell for the given date.
     * @param date Date represented by this cell (must not be `null`).
     */
    public CalendarCell(LocalDate date) {
        this.date = Objects.requireNonNull(date, "date must not be null");

        DayOfWeek day = date.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            getStyleClass().add("calendar-cell-weekend");
        }

        //Day number aligned at the top-right corner of the cell.
        Label dayLabel = new Label(String.valueOf(date.getDayOfMonth()));
        dayLabel.getStyleClass().add("calendar-day-label");
        BorderPane.setAlignment(dayLabel, Pos.TOP_RIGHT);
        BorderPane.setMargin(dayLabel, new Insets(4, 8, 2, 0));

        //Borderless vertical scroll area so many bookings in one day do not stretch the 6x7 grid.
        bookingsBox.setPadding(new Insets(0, 4, 4, 4));
        ScrollPane scroll = new ScrollPane(bookingsBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("calendar-cell-scroll");

        setTop(dayLabel);
        setCenter(scroll);
        getStyleClass().add("calendar-cell");
    }

    /**
     * @brief Returns the date represented by this cell.
     * @return Cell `LocalDate`.
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * @brief Populates the cell with clickable booking chips for this day.
     * @param items Booking items to display (clears the cell if `null` or
     * empty).
     * @param onSelect Callback invoked when the user clicks a booking chip (may
     * be `null`).
     */
    public void setBookings(List<BookingItem> items, final Callback<BookingItem, Void> onSelect) {
        bookingsBox.getChildren().clear();
        if (items == null || items.isEmpty()) {
            return;
        }
        for (final BookingItem item : items) {
            Button chip = new Button(item.getLabel());
            chip.setMaxWidth(Double.MAX_VALUE);
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.getStyleClass().add("calendar-booking-chip");
            if (!item.getStyleClass().isEmpty()) {
                chip.getStyleClass().add(item.getStyleClass());
            }
            if (item.isSelected()) {
                chip.getStyleClass().add("calendar-booking-chip-selected");
            }
            if (!item.getTooltip().isEmpty()) {
                Tooltip tip = new Tooltip(item.getTooltip());
                tip.getStyleClass().add("calendar-booking-tooltip");
                tip.setWrapText(true);
                tip.setMaxWidth(380);
                chip.setTooltip(tip);
            }
            if (onSelect != null) {
                chip.setOnAction(new EventHandler<ActionEvent>() {
                    @Override
                    public void handle(ActionEvent event) {
                        onSelect.call(item);
                    }
                });
            }
            bookingsBox.getChildren().add(chip);
        }
    }
}
