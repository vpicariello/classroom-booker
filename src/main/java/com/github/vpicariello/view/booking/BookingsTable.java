package com.github.vpicariello.view.booking;

import java.net.URL;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.text.Text;
import java.util.ArrayList;
import javafx.util.Callback;
import java.util.Collections;
import javafx.scene.control.SelectionMode;

/**
 * @brief Table view displaying bookings in list mode (FI4.1).
 *
 * Passive View component in Italian (`dd/MM/yyyy`, `HH:MM`, NF1, NF3): displays
 * formatted booking rows without depending on the `model` package.
 *
 * @author Flavia
 */
public class BookingsTable extends TableView<BookingsTable.BookingRow> {

    /**
     * @brief Immutable view row representing a single booking occurrence in the
     * list table.
     */
    public static final class BookingRow {

        //0-based index linking this row back to the controller's displayed booking list (Passive View).
        private final int index;
        //Formatted booking date (dd/MM/yyyy, NF3).
        private final String date;
        //Formatted start-end time range (HH:MM - HH:MM, NF3).
        private final String timeRange;
        //Formatted classroom label (including "[eliminata]" if soft-deleted, FI4.11).
        private final String classroom;
        //Formatted professor label (including "[eliminato]" if soft-deleted, FI4.11).
        private final String professor;
        //Italian activity type label (Lezione, Esame, Seminario, Altro).
        private final String activityType;
        //Booking description text.
        private final String description;
        //Indicates whether the booking is single or part of a recurring series.
        private final String series;

        /**
         * @brief Creates an immutable booking row with Italian display strings.
         * @param index Position in the controller's displayed booking list.
         * @param date Formatted date (`dd/MM/yyyy`).
         * @param timeRange Formatted time range (`HH:MM - HH:MM`).
         * @param classroom Formatted classroom label.
         * @param professor Formatted professor label.
         * @param activityType Italian activity type label.
         * @param description Booking description.
         * @param series Series label (e.g. "Singola" or "Serie (gg/mm -
         * gg/mm)").
         */
        public BookingRow(int index, String date, String timeRange, String classroom, String professor, String activityType, String description, String series) {
            this.index = index;
            this.date = safe(date);
            this.timeRange = safe(timeRange);
            this.classroom = safe(classroom);
            this.professor = safe(professor);
            this.activityType = safe(activityType);
            this.description = safe(description);
            this.series = safe(series);
        }

        //Converts null strings to empty strings so table cells never display null.
        private static String safe(String value) {
            return (value == null) ? "" : value;
        }

        /**
         * @brief Returns the row index in the controller's displayed list.
         * @return 0-based index.
         */
        public int getIndex() {
            return index;
        }

        /**
         * @brief Returns the formatted booking date (`dd/MM/yyyy`).
         * @return Date text.
         */
        public String getDate() {
            return date;
        }

        /**
         * @brief Returns the formatted time range (`HH:MM - HH:MM`).
         * @return Time range text.
         */
        public String getTimeRange() {
            return timeRange;
        }

        /**
         * @brief Returns the formatted classroom label.
         * @return Classroom text.
         */
        public String getClassroom() {
            return classroom;
        }

        /**
         * @brief Returns the formatted professor label.
         * @return Professor text.
         */
        public String getProfessor() {
            return professor;
        }

        /**
         * @brief Returns the Italian activity type label.
         * @return Activity type text.
         */
        public String getActivityType() {
            return activityType;
        }

        /**
         * @brief Returns the booking description.
         * @return Description text.
         */
        public String getDescription() {
            return description;
        }

        /**
         * @brief Returns the series indicator text.
         * @return Series text.
         */
        public String getSeries() {
            return series;
        }
    }

    //Default text shown by JavaFX only when the table has 0 rows; updated by setEmptyMessage(...) when filters are active (NF1).
    private final Label placeholderLabel = new Label("Nessuna prenotazione presente.");

    /**
     * @brief Creates the bookings list table with the 7 Italian columns
     * required by FI4.1.
     */
    public BookingsTable() {
        //Load dedicated stylesheet so BookingsTable does not conflict with app.css.
        URL cssUrl = getClass().getResource("/styles/bookings-view.css");
        if (cssUrl != null) {
            getStylesheets().add(cssUrl.toExternalForm());
        }

        getStyleClass().add("bookings-table");
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        setPlaceholder(placeholderLabel);
        //Enable multi-row selection (Ctrl/Shift + click) for multi-delete (FI4.7, UC17).
        getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        //Add the 7 non-sortable columns preserving the chronological order provided by the controller (FI4.1).
        getColumns().add(createColumn("Data", 95, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getDate();
            }
        }));
        getColumns().add(createColumn("Orario", 105, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getTimeRange();
            }
        }));
        getColumns().add(createColumn("Aula", 110, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getClassroom();
            }
        }));
        getColumns().add(createColumn("Docente", 130, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getProfessor();
            }
        }));
        getColumns().add(createColumn("Tipo", 90, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getActivityType();
            }
        }));
        getColumns().add(createColumn("Descrizione", 160, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getDescription();
            }
        }));
        getColumns().add(createColumn("Serie", 115, new Callback<BookingRow, String>() {
            @Override
            public String call(BookingRow row) {
                return row.getSeries();
            }
        }));
    }

    //Creates a non-sortable column with minimum width and wrapped text cells.
    private static TableColumn<BookingRow, String> createColumn(String title, double minWidth, final Callback<BookingRow, String> valueExtractor) {
        final TableColumn<BookingRow, String> col = new TableColumn<>(title);
        col.setSortable(false);
        col.setMinWidth(minWidth);
        col.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<BookingRow, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<BookingRow, String> data) {
                return new ReadOnlyStringWrapper(valueExtractor.call(data.getValue()));
            }
        });
        col.setCellFactory(new Callback<TableColumn<BookingRow, String>, TableCell<BookingRow, String>>() {
            @Override
            public TableCell<BookingRow, String> call(TableColumn<BookingRow, String> param) {
                return new TableCell<BookingRow, String>() {
                    private final Text cellText = new Text();

                    {
                        cellText.getStyleClass().add("wrapping-cell-text");
                        cellText.wrappingWidthProperty().bind(col.widthProperty().subtract(18));
                        setPrefHeight(Control.USE_COMPUTED_SIZE);
                        setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    }

                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            cellText.setText(null);
                            setGraphic(null);
                        } else {
                            cellText.setText(item);
                            setGraphic(cellText);
                        }
                    }
                };
            }
        });
        return col;
    }

    /**
     * @brief Replaces the displayed rows in the table.
     * @param rows List of formatted booking rows (clears the table if `null`).
     */
    public void setBookings(List<BookingRow> rows) {
        if (rows == null) {
            getItems().clear();
        } else {
            getItems().setAll(rows);
        }
    }

    /**
     * @brief Returns the currently selected booking row.
     * @return Selected `BookingRow`, or `null` if no row is selected.
     */
    public BookingRow getSelectedBooking() {
        return getSelectionModel().getSelectedItem();
    }
    
    /**
     * @brief Returns all currently selected booking rows (FI4.7, UC17).
     * @return Unmodifiable list of selected `BookingRow` items (empty if none).
     */
    public List<BookingRow> getSelectedBookings() {
        return Collections.unmodifiableList(new ArrayList<>(getSelectionModel().getSelectedItems()));
    }

    /**
     * @brief Clears any active row selection.
     */
    public void clearSelection() {
        getSelectionModel().clearSelection();
    }

    /**
     * @brief Replaces the default empty-table message with `message` (ignoring
     * `null` or blank values), allowing the controller to distinguish an empty
     * archive from a filter with no matching bookings (NF1).
     * @param message Italian text shown when the table has 0 rows.
     */
    public void setEmptyMessage(String message) {
        if (message != null && !message.trim().isEmpty()) {
            placeholderLabel.setText(message);
        }
    }
}
