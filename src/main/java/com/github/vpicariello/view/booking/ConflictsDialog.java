package com.github.vpicariello.view.booking;

import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import java.net.URL;
import java.util.List;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Control;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.Callback;

/**
 * @brief Modal dialog displaying booking conflicts and proposed alternatives
 * (UC12, UC13, UC15, FI3.11-FI3.20).
 *
 * Passive View component in Italian (NF1): shows conflicting occurrences in a
 * three-column table and exposes action buttons to `BookingPaneController`.
 *
 * @author Flavia
 */
public class ConflictsDialog extends Dialog<Void> {

    /**
     * @brief Immutable view row describing a single conflicting occurrence.
     */
    public static final class ConflictRow {

        //Formatted requested occurrence (e.g. "14/12/2026 09:00-11:00 - Aula F3").
        private final String occurrence;
        //Italian description of the classroom and/or professor conflict (FI3.11).
        private final String conflict;
        //Formatted proposed alternative, or "Nessuna alternativa disponibile".
        private final String alternative;

        /**
         * @brief Creates a conflict table row with Italian display strings.
         * @param occurrence Requested occurrence description.
         * @param conflict Detected conflict reason.
         * @param alternative Proposed alternative description.
         */
        public ConflictRow(String occurrence, String conflict, String alternative) {
            this.occurrence = (occurrence == null) ? "" : occurrence;
            this.conflict = (conflict == null) ? "" : conflict;
            this.alternative = (alternative == null) ? "" : alternative;
        }

        /**
         * @brief Returns the requested occurrence label.
         * @return Requested occurrence text.
         */
        public String getOccurrence() {
            return occurrence;
        }

        /**
         * @brief Returns the detected conflict description.
         * @return Conflict text.
         */
        public String getConflict() {
            return conflict;
        }

        /**
         * @brief Returns the proposed alternative description.
         * @return Alternative text.
         */
        public String getAlternative() {
            return alternative;
        }
    }

    //Header summary above the conflicts table.
    private final Label summaryLabel = new Label("Impossibile salvare la prenotazione: sono stati rilevati conflitti.");
    //Three-column table showing requested occurrence, conflict reason, and proposed alternative.
    private final TableView<ConflictRow> table = new TableView<>();
    //Informative hint below the table (explaining whether alternatives can be accepted).
    private final Label noteLabel = new Label();
    //Hidden by default; displays inline Italian errors if saving accepted alternatives fails (e.g., I/O error, FI5.5).
    private final Label errorLabel = new Label();
    //Dialog footer buttons exposed to BookingPaneController.
    private final Button acceptButton;
    private final Button closeButton;

    /**
     * @brief Creates a new modal dialog showing detected booking conflicts and
     * proposed alternatives.
     */
    public ConflictsDialog() {
        //Load shared stylesheet matching NewBookingDialog and SettingsDialog.
        URL cssUrl = getClass().getResource("/styles/booking-dialog.css");
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        //Configure Chiudi (C) and Accetta alternative (A) buttons aligned on the right.
        ButtonType closeType = new ButtonType("Chiudi", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType acceptType = new ButtonType("Accetta alternative", ButtonBar.ButtonData.APPLY);
        getDialogPane().getButtonTypes().addAll(closeType, acceptType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CA");
        }

        this.closeButton = (Button) getDialogPane().lookupButton(closeType);
        closeButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(closeButton, false);
        closeButton.setMinWidth(Region.USE_PREF_SIZE);
        this.acceptButton = (Button) getDialogPane().lookupButton(acceptType);
        acceptButton.getStyleClass().add("save-button");
        ButtonBar.setButtonUniformSize(acceptButton, false);
        acceptButton.setMinWidth(Region.USE_PREF_SIZE);
        //Disabled by default; enabled by controller only when all occurrences have a valid alternative (FI3.18-FI3.20).
        acceptButton.setDisable(true);

        //Style the header summary label above the table.
        summaryLabel.getStyleClass().add("summary-label");
        summaryLabel.setWrapText(true);
        summaryLabel.setMinHeight(Region.USE_PREF_SIZE);

        //Configure the 3-column conflicts table with automatic column sizing and wrapped text.
        table.getStyleClass().add("conflicts-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Nessun conflitto rilevato."));
        table.setPrefHeight(280);

        table.getColumns().add(createColumn("Occorrenza richiesta", 180, 220, new Callback<ConflictRow, String>() {
            @Override
            public String call(ConflictRow row) {
                return row.getOccurrence();
            }
        }));
        table.getColumns().add(createColumn("Conflitto rilevato", 280, 400, new Callback<ConflictRow, String>() {
            @Override
            public String call(ConflictRow row) {
                return row.getConflict();
            }
        }));
        table.getColumns().add(createColumn("Alternativa proposta", 200, 240, new Callback<ConflictRow, String>() {
            @Override
            public String call(ConflictRow row) {
                return row.getAlternative();
            }
        }));

        //Configure informative note and inline error label (hidden by default).
        noteLabel.getStyleClass().add("hint-label");
        noteLabel.setWrapText(true);
        noteLabel.setMinHeight(Region.USE_PREF_SIZE);
        noteLabel.setText("Non sono disponibili alternative per tutte le occorrenze: chiudi la finestra e modifica i parametri della prenotazione.");

        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);
        setVisibleAndManaged(errorLabel, false);

        //Assemble dialog content vertically inside the DialogPane.
        VBox content = new VBox(12, summaryLabel, table, noteLabel, errorLabel);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(880);
        content.setMinHeight(Region.USE_PREF_SIZE);
        VBox.setVgrow(table, Priority.ALWAYS);

        setTitle("Conflitti rilevati");
        setResizable(true);
        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);
    }

    //Creates a non-sortable table column whose cells wrap long Italian descriptions onto multiple lines.
    private static TableColumn<ConflictRow, String> createColumn(String title, double minWidth, double prefWidth, final Callback<ConflictRow, String> valueExtractor) {
        final TableColumn<ConflictRow, String> col = new TableColumn<>(title);
        col.setSortable(false);
        col.setMinWidth(minWidth);
        col.setPrefWidth(prefWidth);
        col.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<ConflictRow, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<ConflictRow, String> data) {
                return new ReadOnlyStringWrapper(valueExtractor.call(data.getValue()));
            }
        });
        col.setCellFactory(new Callback<TableColumn<ConflictRow, String>, TableCell<ConflictRow, String>>() {
            @Override
            public TableCell<ConflictRow, String> call(TableColumn<ConflictRow, String> param) {
                return new TableCell<ConflictRow, String>() {
                    private final Text cellText = new Text();

                    {
                        cellText.getStyleClass().add("wrapping-cell-text");
                        cellText.wrappingWidthProperty().bind(col.widthProperty().subtract(20));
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

    //Sets both visible and managed so hidden nodes do not leave empty layout gaps in VBox.
    private static void setVisibleAndManaged(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    //Resizes the dialog window height after showing or hiding dynamic elements.
    private void resizeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().applyCss();
            getDialogPane().layout();
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    /**
     * @brief Sets the summary header shown above the conflicts table.
     * @param summary Italian summary message describing the conflict outcome.
     */
    public void setSummary(String summary) {
        if (summary != null && !summary.trim().isEmpty()) {
            summaryLabel.setText(summary);
        }
    }

    /**
     * @brief Populates the table with the detected conflict rows.
     * @param rows List of conflict rows to display (clears the table if
     * `null`).
     */
    public void setConflicts(List<ConflictRow> rows) {
        if (rows == null) {
            table.getItems().clear();
        } else {
            table.getItems().setAll(rows);
        }
    }

    /**
     * @brief Enables or disables the "Accetta alternative" button and updates
     * the hint message below the table (FI3.18-FI3.20).
     * @param enabled `true` if every conflicting occurrence has a valid
     * alternative.
     */
    public void setAcceptEnabled(boolean enabled) {
        acceptButton.setDisable(!enabled);
        if (enabled) {
            noteLabel.setText("Tutte le occorrenze in conflitto hanno un'alternativa disponibile: clicca \"Accetta alternative\" per confermarle oppure chiudi e modifica i dati.");
        } else {
            noteLabel.setText("Non sono disponibili alternative per tutte le occorrenze: chiudi la finestra e modifica i parametri della prenotazione.");
        }
    }

    /**
     * @brief Displays an inline Italian error message inside the dialog
     * (FI5.5).
     * @param message Error text to show.
     */
    public void showError(String message) {
        errorLabel.setText(message != null ? message : "");
        setVisibleAndManaged(errorLabel, true);
        resizeDialog();
    }

    /**
     * @brief Hides the inline error label.
     */
    public void clearError() {
        errorLabel.setText("");
        setVisibleAndManaged(errorLabel, false);
        resizeDialog();
    }

    /**
     * @brief Closes the conflicts dialog window.
     */
    public void closeDialog() {
        //Check that the dialog is currently shown to avoid NullPointerException before hiding it.
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().hide();
        }
    }

    /**
     * @brief Returns the "Accetta alternative" button for
     * `BookingPaneController`.
     * @return Accept alternatives `Button`.
     */
    public Button getAcceptButton() {
        return acceptButton;
    }

    /**
     * @brief Returns the "Chiudi" button.
     * @return Close `Button`.
     */
    public Button getCloseButton() {
        return closeButton;
    }
}
