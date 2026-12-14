package com.github.vpicariello.view.content.professor;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Table component displaying active professors and per-row actions.
 */

public class ProfessorTable extends TableView<ProfessorTable.ProfessorRow> {

    public static class ProfessorRow {
        private final String surname;
        private final String name;
        private final String email;

        public ProfessorRow(String surname, String name, String email) {
            if (surname == null || name == null || email == null) {
                throw new IllegalArgumentException("ProfessorRow fields cannot be null");
            }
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
        getStyleClass().add("professor-table");

        this.emptyLabel = new Label("Nessun docente registrato.");
        emptyLabel.getStyleClass().add("professor-empty-label");
        setPlaceholder(emptyLabel);

        TableColumn<ProfessorRow, String> surnameCol = createTextColumn("Cognome", 120, 150, ProfessorRow::getSurname);
        TableColumn<ProfessorRow, String> nameCol = createTextColumn("Nome", 120, 150, ProfessorRow::getName);
        TableColumn<ProfessorRow, String> emailCol = createTextColumn("Email", 180, 240, ProfessorRow::getEmail);

        TableColumn<ProfessorRow, Void> bookingsCol = createBookingsColumn();
        TableColumn<ProfessorRow, Void> actionsCol = createActionsColumn();

        getColumns().addAll(Arrays.asList(surnameCol, nameCol, emailCol, bookingsCol, actionsCol));
    }

    private TableColumn<ProfessorRow, String> createTextColumn(
            String title,
            double minWidth,
            double prefWidth,
            Function<ProfessorRow, String> extractor
    ) {
        TableColumn<ProfessorRow, String> col = new TableColumn<>(title);
        col.setMinWidth(minWidth);
        col.setPrefWidth(prefWidth);
        col.setCellValueFactory(cell -> new SimpleStringProperty(extractor.apply(cell.getValue())));
        col.setCellFactory(c -> new TableCell<ProfessorRow, String>() {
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

    private TableColumn<ProfessorRow, Void> createBookingsColumn() {
        TableColumn<ProfessorRow, Void> col = new TableColumn<>("Prenotazioni");
        col.setSortable(false);
        col.setMinWidth(115);
        col.setPrefWidth(125);
        col.setCellFactory(c -> new TableCell<ProfessorRow, Void>() {
            private final Button showBtn = new Button("Mostra", new FontIcon(Feather.FTH_EXTERNAL_LINK));

            {
                getStyleClass().add("professor-cell-center");
                showBtn.getStyleClass().add("professor-secondary-button");
                showBtn.setMinWidth(Region.USE_PREF_SIZE);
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
        col.setMinWidth(225);
        col.setPrefWidth(235);
        col.setCellFactory(c -> new TableCell<ProfessorRow, Void>() {
            private final Button editBtn = new Button("Modifica", new FontIcon(Feather.FTH_EDIT));
            private final Button deleteBtn = new Button("Rimuovi", new FontIcon(Feather.FTH_TRASH_2));
            private final HBox box = new HBox(8, editBtn, deleteBtn);

            {
                getStyleClass().add("professor-cell-center");
                editBtn.getStyleClass().add("professor-secondary-button");
                editBtn.setMinWidth(Region.USE_PREF_SIZE);
                deleteBtn.getStyleClass().add("professor-delete-button");
                deleteBtn.setMinWidth(Region.USE_PREF_SIZE);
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
                setAlignment(Pos.CENTER);
            }
        });
        return col;
    }

    public void setRows(List<ProfessorRow> items) {
        if (items == null) {
            throw new IllegalArgumentException("items cannot be null");
        }
        rows.setAll(items);
    }

    public void setEmptyMessage(String message) {
        if (message == null) {
            throw new IllegalArgumentException("message cannot be null");
        }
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
