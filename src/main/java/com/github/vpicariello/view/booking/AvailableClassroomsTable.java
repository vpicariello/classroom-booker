package com.github.vpicariello.view.booking;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import javafx.beans.property.SimpleObjectProperty;

import java.util.List;
import java.util.function.Consumer;

/**
 * Table displaying available classrooms and a booking action for each row.
 */
public class AvailableClassroomsTable extends TableView<AvailableClassroomsTable.AvailableClassroomRow> {
    public static class AvailableClassroomRow {
        private final String id;
        private final String name;
        private final String building;
        private final int floor;
        private final int capacity;

        public AvailableClassroomRow(String id, String name, String building, int floor, int capacity) {
            if (id == null || name == null || building == null) {
                throw new IllegalArgumentException("Row fields cannot be null");
            }
            this.id = id;
            this.name = name;
            this.building = building;
            this.floor = floor;
            this.capacity = capacity;
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getBuilding() {
            return building;
        }

        public int getFloor() {
            return floor;
        }

        public int getCapacity() {
            return capacity;
        }
    }

    private final ObservableList<AvailableClassroomRow> rows;
    private final Label emptyLabel;
    private Consumer<AvailableClassroomRow> onBook;

    public AvailableClassroomsTable() {
        this.rows = FXCollections.observableArrayList();
        setItems(rows);
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        getStyleClass().add("available-table");

        this.emptyLabel = new Label("Seleziona data e fascia oraria per cercare le aule disponibili.");
        emptyLabel.getStyleClass().add("available-empty-label");
        setPlaceholder(emptyLabel);

        TableColumn<AvailableClassroomRow, String> idCol = new TableColumn<>("Codice");
        idCol.setMinWidth(85);
        idCol.setPrefWidth(100);
        idCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getId()));

        TableColumn<AvailableClassroomRow, String> nameCol = new TableColumn<>("Nome");
        nameCol.setMinWidth(140);
        nameCol.setPrefWidth(180);
        nameCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));

        TableColumn<AvailableClassroomRow, String> buildingCol = new TableColumn<>("Edificio");
        buildingCol.setMinWidth(85);
        buildingCol.setPrefWidth(95);
        buildingCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getBuilding()));

        TableColumn<AvailableClassroomRow, Integer> floorCol = new TableColumn<>("Piano");
        floorCol.setMinWidth(65);
        floorCol.setPrefWidth(70);
        floorCol.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getFloor()));

        TableColumn<AvailableClassroomRow, Integer> capacityCol = new TableColumn<>("Capienza");
        capacityCol.setMinWidth(85);
        capacityCol.setPrefWidth(95);
        capacityCol.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getCapacity()));
        capacityCol.setCellFactory(c -> new TableCell<AvailableClassroomRow, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item + " posti");
            }
        });

        TableColumn<AvailableClassroomRow, Void> actionCol = createActionColumn();

        getColumns().addAll(idCol, nameCol, buildingCol, floorCol, capacityCol, actionCol);
    }

    private TableColumn<AvailableClassroomRow, Void> createActionColumn() {
        TableColumn<AvailableClassroomRow, Void> col = new TableColumn<>("Azioni");
        col.setSortable(false);
        col.setMinWidth(115);
        col.setPrefWidth(120);
        col.setCellFactory(c -> new TableCell<AvailableClassroomRow, Void>() {
            private final Button bookBtn = new Button("Prenota", new FontIcon(Feather.FTH_CALENDAR));

            {
                bookBtn.getStyleClass().add("available-book-button");
                bookBtn.setOnAction(e -> {
                    AvailableClassroomRow row = getTableView().getItems().get(getIndex());
                    if (onBook != null) {
                        onBook.accept(row);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : bookBtn);
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    public void setRows(List<AvailableClassroomRow> items) {
        if (items == null) {
            throw new IllegalArgumentException("items cannot be null");
        }
        rows.setAll(items);
    }

    public void clearRows() {
        rows.clear();
    }

    public void setEmptyMessage(String message) {
        if (message == null) {
            throw new IllegalArgumentException("message cannot be null");
        }
        emptyLabel.setText(message);
    }

    public void setOnBook(Consumer<AvailableClassroomRow> callback) {
        this.onBook = callback;
    }
}
