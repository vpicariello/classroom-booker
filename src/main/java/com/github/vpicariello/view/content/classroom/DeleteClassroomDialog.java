package com.github.vpicariello.view.content.classroom;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.jetbrains.annotations.NotNull;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;

/**
 * Confirmation dialog for removing a classroom (UC3, FI1.9, FI4.11).
 *
 * Warns the operator when the classroom has future bookings that will be
 * cancelled, and notes that past bookings are preserved in history.
 *
 * @author Francesco
 */
public class DeleteClassroomDialog extends Dialog<Boolean> {

    private static final String STYLE_SHEET_PATH = "/styles/classroom-dialog.css";

    /**
     * Creates a confirmation dialog for removing {@code classroom}.
     *
     * @param classroom           Classroom row selected for removal.
     * @param futureBookingsCount Number of future bookings that will be cancelled (FI1.9).
     * @pre {@code classroom != null} and {@code futureBookingsCount >= 0}.
     */
    public DeleteClassroomDialog(@NotNull ClassroomTable.ClassroomRow classroom, int futureBookingsCount) {
        if (classroom == null) {
            throw new IllegalArgumentException("classroom must not be null.");
        }
        if (futureBookingsCount < 0) {
            throw new IllegalArgumentException("futureBookingsCount must not be negative.");
        }

        URL cssUrl = getClass().getResource(STYLE_SHEET_PATH);
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        setTitle("Rimuovi aula");

        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType confirmType = new ButtonType("Rimuovi", ButtonBar.ButtonData.APPLY);
        getDialogPane().getButtonTypes().addAll(cancelType, confirmType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CA");
        }

        Button cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(cancelButton, false);
        cancelButton.setMinWidth(Region.USE_PREF_SIZE);

        Button confirmButton = (Button) getDialogPane().lookupButton(confirmType);
        confirmButton.getStyleClass().add("danger-button");
        ButtonBar.setButtonUniformSize(confirmButton, false);
        confirmButton.setMinWidth(Region.USE_PREF_SIZE);

        FontIcon warningIcon = new FontIcon(Feather.FTH_ALERT_TRIANGLE);
        warningIcon.getStyleClass().add("warning-icon");

        Label titleLabel = new Label(
                "Sei sicuro di voler rimuovere l'aula " + classroom.getId()
                        + " (" + classroom.getName() + ")?"
        );
        titleLabel.setWrapText(true);
        titleLabel.setMinHeight(Region.USE_PREF_SIZE);
        titleLabel.getStyleClass().add("confirm-title");

        HBox header = new HBox(12, warningIcon, titleLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        Label subtitleLabel = new Label(
                "Questa operazione non può essere annullata. Eventuali prenotazioni passate resteranno nello storico."
        );
        subtitleLabel.setWrapText(true);
        subtitleLabel.setMinHeight(Region.USE_PREF_SIZE);
        subtitleLabel.getStyleClass().add("description");

        VBox content = new VBox(10, header, subtitleLabel);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(460);
        content.setMinHeight(Region.USE_PREF_SIZE);

        if (futureBookingsCount > 0) {
            String bookingWord = (futureBookingsCount == 1) ? "prenotazione futura" : "prenotazioni future";
            Label warningLabel = new Label(
                    "ATTENZIONE: questa aula ha " + futureBookingsCount + " " + bookingWord
                            + ". Rimuovere l'aula cancellerà tutte le sue prenotazioni future."
            );
            warningLabel.setWrapText(true);
            warningLabel.setMinHeight(Region.USE_PREF_SIZE);
            warningLabel.getStyleClass().add("warning-label");
            content.getChildren().add(warningLabel);
        }

        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);
        setResultConverter(buttonType -> buttonType == confirmType);

        // ESC closes without confirming
        getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                setResult(false);
                close();
            }
        });
    }
}
