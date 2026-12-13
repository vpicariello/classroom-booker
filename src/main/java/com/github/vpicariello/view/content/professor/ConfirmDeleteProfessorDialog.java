package com.github.vpicariello.view.content.professor;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.Optional;

/**
 * Confirmation modal dialog shown before deleting a professor.
 */

public class ConfirmDeleteProfessorDialog extends Dialog<ButtonType> {
    private final ButtonType confirmType;

    public ConfirmDeleteProfessorDialog(String fullName, String email, int futureBookingsCount) {
        URL cssUrl = getClass().getResource("/styles/settings.css");
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        setTitle("Rimuovi docente");

        this.confirmType = new ButtonType("Conferma", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(cancelType, confirmType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        buttonBar.setButtonOrder("+CO");

        Button confirmButton = (Button) getDialogPane().lookupButton(confirmType);
        confirmButton.setStyle(
                "-fx-background-color: #bf1c1c; -fx-text-fill: white; " +
                        "-fx-font-weight: bold; -fx-padding: 10 26; -fx-background-radius: 8px;"
        );

        Button cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");

        Label titleLabel = new Label("Confermare la rimozione di " + fullName + " (" + email + ")?");
        titleLabel.getStyleClass().add("option");
        titleLabel.setWrapText(true);

        Label subtitleLabel = new Label("Questa operazione non può essere annullata.");
        subtitleLabel.getStyleClass().add("description");

        String warningText;
        if (futureBookingsCount == 1) {
            warningText = "ATTENZIONE: è presente 1 prenotazione futura per questo docente.\n" +
                    "La prenotazione futura sarà eliminata; eventuali prenotazioni passate resteranno conservate nello storico.";
        } else if (futureBookingsCount > 1) {
            warningText = "ATTENZIONE: sono presenti " + futureBookingsCount + " prenotazioni future per questo docente.\n" +
                    "Le prenotazioni future saranno eliminate; eventuali prenotazioni passate resteranno conservate nello storico.";
        } else {
            warningText = "Non sono presenti prenotazioni future per questo docente.\n" +
                    "Eventuali prenotazioni passate resteranno conservate nello storico.";
        }

        Label warningLabel = new Label(warningText);
        warningLabel.setWrapText(true);
        warningLabel.setStyle(
                "-fx-background-color: #fef2f2; -fx-border-color: #fecaca; " +
                        "-fx-border-radius: 8px; -fx-background-radius: 8px; " +
                        "-fx-text-fill: #991b1b; -fx-padding: 12px; -fx-font-size: 13px;"
        );

        VBox content = new VBox(10, titleLabel, subtitleLabel, warningLabel);
        content.setPadding(new Insets(8, 12, 8, 12));
        content.setPrefWidth(460);
        content.setMinHeight(Region.USE_PREF_SIZE);

        getDialogPane().setContent(content);
    }

    /** Shows the dialog and returns {@code true} only if the operator clicked "Conferma". */
    public boolean showAndConfirm() {
        Optional<ButtonType> result = showAndWait();
        return result.isPresent() && result.get() == confirmType;
    }
}
