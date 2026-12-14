package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.model.professor.InvalidEmailFormatException;
import com.github.vpicariello.model.professor.Professor;
import com.github.vpicariello.view.content.ProfessorPane;
import com.github.vpicariello.view.content.professor.ConfirmDeleteProfessorDialog;
import com.github.vpicariello.view.content.professor.ProfessorDialog;
import com.github.vpicariello.view.content.professor.ProfessorTable;
import com.github.vpicariello.view.content.professor.ProfessorToolbar;
import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Controller for the Professors section.
 * Mediates between {@link Archive} and {@link ProfessorPane}.
 */
public class ProfessorController {
    private final Archive archive;
    private final ProfessorPane professorPane;
    private final ProfessorToolbar toolbar;
    private final ProfessorTable table;
    private final ProfessorDialog professorDialog;

    private boolean editMode;
    private Consumer<Professor> onShowBookings;

    public ProfessorController(@NotNull Archive archive, @NotNull ProfessorPane professorPane) {
        if (archive == null) {
            throw new IllegalArgumentException("archive cannot be null");
        }
        if (professorPane == null) {
            throw new IllegalArgumentException("professorPane cannot be null");
        }

        this.archive = archive;
        this.professorPane = professorPane;
        this.toolbar = professorPane.getToolbar();
        this.table = professorPane.getTable();
        this.professorDialog = new ProfessorDialog();
        this.editMode = false;

        bindToolbarActions();
        bindTableActions();
        configureDialogActions();

        refresh();
    }

    public void setOnShowBookings(@Nullable Consumer<Professor> onShowBookings) {
        this.onShowBookings = onShowBookings;
    }

    /** Reloads the table according to the current search query (UC9, UC10, IU5). */
    public void refresh() {
        String rawQuery = toolbar.getSearchField().getText();
        String query = (rawQuery == null) ? "" : rawQuery.trim();

        Iterator<Professor> matches = archive.findProfessor(query);
        List<ProfessorTable.ProfessorRow> rows = new ArrayList<>();
        while (matches.hasNext()) {
            Professor p = matches.next();
            rows.add(new ProfessorTable.ProfessorRow(p.getSurname(), p.getName(), p.getEmail()));
        }

        if (query.isEmpty()) {
            table.setEmptyMessage("Nessun docente registrato.");
        } else {
            table.setEmptyMessage("Nessun docente corrisponde ai criteri di ricerca.");
        }
        table.setRows(rows);
    }

    private void bindToolbarActions() {
        toolbar.getSearchField().textProperty().addListener((obs, oldVal, newVal) -> refresh());
        toolbar.getClearSearchButton().setOnAction(e -> toolbar.getSearchField().clear());
        toolbar.getAddButton().setOnAction(e -> openCreateDialog());
    }

    private void bindTableActions() {
        table.setOnShowBookings(row -> {
            if (onShowBookings != null) {
                Professor professor = archive.getProfessor(row.getEmail());
                if (professor != null) {
                    onShowBookings.accept(professor);
                }
            }
        });

        table.setOnEdit(this::openEditDialog);
        table.setOnDelete(this::handleDelete);
    }

    private void configureDialogActions() {
        // Prevent automatic dialog close on validation/save error
        professorDialog.getSaveButton().addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            handleSave();
        });

        professorDialog.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                event.consume();
                handleSave();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                professorDialog.closeDialog();
            }
        });
    }

    private void openCreateDialog() {
        editMode = false;
        professorDialog.prepareForCreate();
        professorDialog.showAndWait();
    }

    private void openEditDialog(ProfessorTable.ProfessorRow row) {
        editMode = true;
        professorDialog.prepareForEdit(row.getEmail(), row.getName(), row.getSurname());
        professorDialog.showAndWait();
    }

    private void handleSave() {
        String email = professorDialog.getEmailField().getText().trim();
        String name = professorDialog.getNameField().getText().trim();
        String surname = professorDialog.getSurnameField().getText().trim();

        if (!editMode && email.isEmpty()) {
            professorDialog.setErrorMessage("Inserisci l'email istituzionale del docente.");
            return;
        }
        if (name.isEmpty() || surname.isEmpty()) {
            professorDialog.setErrorMessage("Inserisci sia il nome sia il cognome del docente.");
            return;
        }

        try {
            Professor professor = new Professor(email, name, surname);
            if (editMode) {
                archive.updateProfessor(professor);
            } else {
                archive.addProfessor(professor);
            }
            professorDialog.closeDialog();
            refresh();
        } catch (InvalidEmailFormatException e) {
            if (e.getReason() == InvalidEmailFormatException.Reason.INVALID_SYNTAX) {
                professorDialog.setErrorMessage("Formato email non valido (usa la forma utente@dominio senza spazi).");
            } else {
                professorDialog.setErrorMessage(
                        "L'email deve appartenere al dominio istituzionale @" + archive.getEmailDomain() + "."
                );
            }
        } catch (IllegalStateException e) {
            professorDialog.setErrorMessage("Esiste già un docente registrato con questa email (anche nello storico).");
        } catch (IllegalArgumentException e) {
            professorDialog.setErrorMessage("I dati inseriti non sono validi.");
        } catch (IOException e) {
            professorDialog.setErrorMessage("Errore durante il salvataggio su file: la modifica è stata annullata.");
        }
    }

    private void handleDelete(ProfessorTable.ProfessorRow row) {
        int futureBookings = archive.countFutureBookingsForProfessor(row.getEmail());
        String fullName = row.getName() + " " + row.getSurname();

        ConfirmDeleteProfessorDialog confirmDialog =
                new ConfirmDeleteProfessorDialog(fullName, row.getEmail(), futureBookings);

        if (!confirmDialog.showAndConfirm()) {
            return;
        }

        try {
            archive.deleteProfessor(row.getEmail());
            refresh();
        } catch (IOException e) {
            showSaveErrorAlert();
        }
    }

    private void showSaveErrorAlert() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Errore di salvataggio");
        alert.setHeaderText("Impossibile completare la rimozione");
        alert.setContentText("Si è verificato un errore durante il salvataggio su file. La modifica è stata annullata.");
        alert.getDialogPane().setPrefWidth(460);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        URL cssUrl = getClass().getResource("/styles/settings.css");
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
