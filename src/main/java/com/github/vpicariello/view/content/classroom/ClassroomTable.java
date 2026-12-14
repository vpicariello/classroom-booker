package com.github.vpicariello.view.content.classroom;

import com.github.vpicariello.model.classroom.Building;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import org.jetbrains.annotations.NotNull;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Table component displaying active classrooms and per-row actions (UC2, UC3, UC4, UC5, FI1.10).
 *
 * Displays each classroom's code, name, building, floor, and seat capacity,
 * together with action buttons to view classroom bookings, edit details, or
 * remove the classroom.
 *
 * @author Francesco
 */
public class ClassroomTable extends TableView<ClassroomTable.ClassroomRow> {

    /**
     * Immutable view model representing a single row in {@code ClassroomTable}.
     */
    public static class ClassroomRow {

        private final String id;
        private final String name;
        private final Building building;
        private final int floor;
        private final int capacity;

        /**
         * Creates a table row for a classroom.
         *
         * @param id       Unique classroom code.
         * @param name     Display name of the classroom.
         * @param building Campus building hosting the classroom.
         * @param floor    Floor number inside the building.
         * @param capacity Maximum seat capacity.
         */
        public ClassroomRow(
                @NotNull String id,
                @NotNull String name,
                @NotNull Building building,
                int floor,
                int capacity
        ) {
            if (id == null) {
                throw new IllegalArgumentException("id must not be null.");
            }
            if (name == null) {
                throw new IllegalArgumentException("name must not be null.");
            }
            if (building == null) {
                throw new IllegalArgumentException("building must not be null.");
            }

            this.id = id;
            this.name = name;
            this.building = building;
            this.floor = floor;
            this.capacity = capacity;
        }

        /**
         * Returns the unique classroom code.
         *
         * @return Non-null classroom code.
         */
        public @NotNull String getId() {
            return id;
        }

        /**
         * Returns the classroom display name.
         *
         * @return Non-null classroom name.
         */
        public @NotNull String getName() {
            return name;
        }

        /**
         * Returns the campus building of the classroom.
         *
         * @return Non-null {@code Building}.
         */
        public @NotNull Building getBuilding() {
            return building;
        }

        /**
         * Returns the floor number of the classroom.
         *
         * @return Floor number.
         */
        public int getFloor() {
            return floor;
        }

        /**
         * Returns the seat capacity of the classroom.
         *
         * @return Seat capacity.
         */
        public int getCapacity() {
            return capacity;
        }
    }

    private final ObservableList<ClassroomRow> rows;
    private final Label emptyLabel;

    private Consumer<ClassroomRow> onShowBookings;
    private Consumer<ClassroomRow> onEdit;
    private Consumer<ClassroomRow> onDelete;

    /**
     * Creates an empty classrooms table configured with columns and row actions.
     */
    public ClassroomTable() {
        this.rows = FXCollections.observableArrayList();
        setItems(rows);
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        getStyleClass().add("classroom-table");

        this.emptyLabel = new Label("Nessuna aula registrata.");
        emptyLabel.getStyleClass().add("classroom-empty-label");
        setPlaceholder(emptyLabel);

        TableColumn<ClassroomRow, String> idCol = createTextColumn("Codice", ClassroomRow::getId, 90, 120);
        TableColumn<ClassroomRow, String> nameCol = createTextColumn("Nome", ClassroomRow::getName, 160, 240);
        TableColumn<ClassroomRow, String> buildingCol = createCenteredTextColumn(
                "Edificio",
                row -> "Edificio " + row.getBuilding().name(),
                95,
                115
        );
        TableColumn<ClassroomRow, String> floorCol = createCenteredTextColumn(
                "Piano",
                row -> String.valueOf(row.getFloor()),
                70,
                85
        );
        TableColumn<ClassroomRow, String> capacityCol = createCenteredTextColumn(
                "Capienza",
                row -> row.getCapacity() + " posti",
                95,
                115
        );
        TableColumn<ClassroomRow, Void> bookingsCol = createBookingsColumn();
        TableColumn<ClassroomRow, Void> actionsCol = createActionsColumn();

        getColumns().addAll(Arrays.asList(idCol, nameCol, buildingCol, floorCol, capacityCol, bookingsCol, actionsCol));
    }

    private TableColumn<ClassroomRow, String> createTextColumn(
            String title,
            Function<ClassroomRow, String> extractor,
            double minWidth,
            double prefWidth
    ) {
        TableColumn<ClassroomRow, String> col = new TableColumn<>(title);
        col.setMinWidth(minWidth);
        col.setPrefWidth(prefWidth);
        col.setCellValueFactory(cell -> new SimpleStringProperty(extractor.apply(cell.getValue())));
        col.setCellFactory(c -> new TableCell<ClassroomRow, String>() {
            private final Tooltip tooltip = new Tooltip();

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setText(null);
                    setTooltip(null);
                } else {
                    setText(item);
                    tooltip.setText(item);
                    setTooltip(tooltip);
                }
            }
        });
        return col;
    }

    private TableColumn<ClassroomRow, String> createCenteredTextColumn(
            String title,
            Function<ClassroomRow, String> extractor,
            double minWidth,
            double prefWidth
    ) {
        TableColumn<ClassroomRow, String> col = createTextColumn(title, extractor, minWidth, prefWidth);
        col.setCellFactory(c -> new TableCell<ClassroomRow, String>() {
            {
                getStyleClass().add("classroom-cell-center");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    private TableColumn<ClassroomRow, Void> createBookingsColumn() {
        TableColumn<ClassroomRow, Void> col = new TableColumn<>("Prenotazioni");
        col.setSortable(false);
        col.setMinWidth(115);
        col.setPrefWidth(125);
        col.setCellFactory(c -> new TableCell<ClassroomRow, Void>() {
            private final Button showButton = new Button("Mostra", new FontIcon(Feather.FTH_EXTERNAL_LINK));

            {
                getStyleClass().add("classroom-cell-center");
                showButton.getStyleClass().add("classroom-row-button");
                showButton.setMinWidth(Region.USE_PREF_SIZE);
                showButton.setOnAction(event -> {
                    ClassroomRow row = getTableView().getItems().get(getIndex());
                    if (onShowBookings != null) {
                        onShowBookings.accept(row);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : showButton);
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    private TableColumn<ClassroomRow, Void> createActionsColumn() {
        TableColumn<ClassroomRow, Void> col = new TableColumn<>("Azioni");
        col.setSortable(false);
        col.setMinWidth(225);
        col.setPrefWidth(235);
        col.setCellFactory(c -> new TableCell<ClassroomRow, Void>() {
            private final Button editButton = new Button("Modifica", new FontIcon(Feather.FTH_EDIT));
            private final Button deleteButton = new Button("Rimuovi", new FontIcon(Feather.FTH_TRASH_2));
            private final HBox box = new HBox(8, editButton, deleteButton);

            {
                getStyleClass().add("classroom-cell-center");
                editButton.getStyleClass().add("classroom-row-button");
                editButton.setMinWidth(Region.USE_PREF_SIZE);
                deleteButton.getStyleClass().add("classroom-delete-button");
                deleteButton.setMinWidth(Region.USE_PREF_SIZE);
                box.setAlignment(Pos.CENTER);

                editButton.setOnAction(event -> {
                    ClassroomRow row = getTableView().getItems().get(getIndex());
                    if (onEdit != null) {
                        onEdit.accept(row);
                    }
                });

                deleteButton.setOnAction(event -> {
                    ClassroomRow row = getTableView().getItems().get(getIndex());
                    if (onDelete != null) {
                        onDelete.accept(row);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    /**
     * Replaces all displayed rows with {@code items}.
     *
     * @param items Ordered list of classroom rows to display.
     * @pre {@code items != null}.
     */
    public void setRows(@NotNull List<ClassroomRow> items) {
        if (items == null) {
            throw new IllegalArgumentException("items must not be null.");
        }

        rows.setAll(items);
    }

    /**
     * Updates the placeholder message shown when the table contains no rows.
     *
     * @param message Placeholder message text.
     * @pre {@code message != null}.
     */
    public void setEmptyMessage(@NotNull String message) {
        if (message == null) {
            throw new IllegalArgumentException("message must not be null.");
        }

        emptyLabel.setText(message);
    }

    /**
     * Sets the handler invoked when the user clicks "Mostra" on a classroom row (UC5).
     *
     * @param callback Callback receiving the selected row, or {@code null} to clear.
     */
    public void setOnShowBookings(Consumer<ClassroomRow> callback) {
        this.onShowBookings = callback;
    }

    /**
     * Sets the handler invoked when the user clicks "Modifica" on a classroom row (UC2).
     *
     * @param callback Callback receiving the selected row, or {@code null} to clear.
     */
    public void setOnEdit(Consumer<ClassroomRow> callback) {
        this.onEdit = callback;
    }

    /**
     * Sets the handler invoked when the user clicks "Rimuovi" on a classroom row (UC3).
     *
     * @param callback Callback receiving the selected row, or {@code null} to clear.
     */
    public void setOnDelete(Consumer<ClassroomRow> callback) {
        this.onDelete = callback;
    }
}
