package com.github.vpicariello.view.content.professor;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.function.Consumer;

/**
 * Table component displaying active professors and per-row actions.
 */

public class ProfessorTable extends TableView<ProfessorTable.ProfessorRow> {

    public static class ProfessorRow {
        private final String surname;
        private final String name;
        private final String email;

        public ProfessorRow(String surname, String name, String email) {
            this.surname = surname;
            this.name = name;
            this.email = email;
        }

        public String getSurname() {
            return surname;
        }

        public String getEmail() {
            return email;
        }

        public String getName() {
            return name;
        }
    }

    private final ObservableList<ProfessorRow> rows;
    private final Label emptyLabel;

    private Consumer<ProfessorRow> onShowBookings;
    private Consumer<ProfessorRow> onEdit;
    private Consumer<ProfessorRow> onDelete;

    public ProfessorTable() {
        this.rows = FXCollections.observableArrayList();
        setItems(rows);
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        this.emptyLabel = new Label("Nessun docente registrato.");
        emptyLabel.getStyleClass().add("professor-empty-label");
        setPlaceholder(emptyLabel);

        TableColumn<ProfessorRow, String> surnameCol = new TableColumn<>("Cognome");
        surnameCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getSurname()));

        TableColumn<ProfessorRow, String> nameCol = new TableColumn<>("Nome");
        nameCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));

        TableColumn<ProfessorRow, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEmail()));

        TableColumn<ProfessorRow, Void> bookingsCol = createBookingsColumn();
        TableColumn<ProfessorRow, Void> actionsCol = createActionsColumn();

        getColumns().addAll(surnameCol, nameCol, emailCol, bookingsCol, actionsCol);
    }

    private TableColumn<ProfessorRow, Void> createBookingsColumn() {
        TableColumn<ProfessorRow, Void> col = new TableColumn<>("Prenotazioni");
        col.setSortable(false);
        col.setCellFactory(c -> new TableCell<ProfessorRow, Void>() {
            private final Button showBtn = new Button("Mostra");

            {
                showBtn.getStyleClass().add("professor-secondary-button");
                showBtn.setOnAction(e -> {
                    ProfessorRow row = getTableView().getItems().get(getIndex());
                    if (onShowBookings != null) {
                        onShowBookings.accept(row);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : showBtn);
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    private TableColumn<ProfessorRow, Void> createActionsColumn() {
        TableColumn<ProfessorRow, Void> col = new TableColumn<>("Azioni");
        col.setSortable(false);
        col.setCellFactory(c -> new TableCell<ProfessorRow, Void>() {
            private final Button editBtn = new Button("Modifica");
            private final Button deleteBtn = new Button("Rimuovi");
            private final HBox box = new HBox(8, editBtn, deleteBtn);

            {
                editBtn.getStyleClass().add("professor-secondary-button");
                deleteBtn.getStyleClass().add("professor-delete-button");
                box.setAlignment(Pos.CENTER);

                editBtn.setOnAction(e -> {
                    ProfessorRow row = getTableView().getItems().get(getIndex());
                    if (onEdit != null) {
                        onEdit.accept(row);
                    }
                });
                deleteBtn.setOnAction(e -> {
                    ProfessorRow row = getTableView().getItems().get(getIndex());
                    if (onDelete != null) {
                        onDelete.accept(row);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
        return col;
    }

    public void setRows(List<ProfessorRow> items) {
        rows.setAll(items);
    }

    public void setEmptyMessage(String message) {
        emptyLabel.setText(message);
    }

    public void setOnShowBookings(Consumer<ProfessorRow> callback) {
        this.onShowBookings = callback;
    }

    public void setOnEdit(Consumer<ProfessorRow> callback) {
        this.onEdit = callback;
    }

    public void setOnDelete(Consumer<ProfessorRow> callback) {
        this.onDelete = callback;
    }
}
