package com.github.vpicariello.view;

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
import java.util.List;

/**
 * @brief Modal startup dialog shown when one or more archive or settings files fail to load (UC19, FI5.4, FI5.6, FI5.8, FI5.9, FI5.10).
 *
 * Informs the operator in Italian (NF1) about the unreadable or missing files and lets them choose
 * between starting with an empty archive, starting with the readable data only, or closing the
 * application without modifying existing files.
 */
public class ArchiveLoadErrorDialog extends Dialog<ArchiveLoadErrorDialog.RecoveryOption> {

    private static final String STYLE_SHEET_PATH = "/styles/archive-load-dialog.css";

    /**
     * @brief Operator choice for handling startup load failures (FI5.4, UC19).
     */
    public enum RecoveryOption {
        /** Start the application with an empty archive in memory. */
        START_EMPTY,
        /** Start the application keeping only readable data and discarding orphaned bookings (FI5.6). */
        START_READABLE,
        /** Close the application without modifying existing archive files on disk. */
        EXIT
    }

    /**
     * @brief Creates the startup load error dialog with the list of failed items and recovery choices.
     *
     * @param failedEntries    Non-empty list of Italian descriptions for files that failed to load.
     * @param hasArchiveError  {@code true} if at least one archive file (classrooms, professors, bookings) failed.
     * @param hasSettingsError {@code true} if the application settings file failed to load (FI5.9).
     * @pre {@code failedEntries != null && !failedEntries.isEmpty()}.
     * @throws IllegalArgumentException If {@code failedEntries} is null or empty.
     */
    public ArchiveLoadErrorDialog(
            @NotNull List<String> failedEntries,
            boolean hasArchiveError,
            boolean hasSettingsError
    ) {
        if (failedEntries == null || failedEntries.isEmpty()) {
            throw new IllegalArgumentException("failedEntries must not be null or empty.");
        }

        URL cssUrl = getClass().getResource(STYLE_SHEET_PATH);
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        setTitle("Errore di caricamento all'avvio");

        ButtonType exitType = new ButtonType("Chiudi applicazione", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType emptyType = new ButtonType("Parti con archivio vuoto", ButtonBar.ButtonData.OTHER);
        ButtonType readableType = new ButtonType("Parti con i soli dati leggibili", ButtonBar.ButtonData.APPLY);
        getDialogPane().getButtonTypes().addAll(exitType, emptyType, readableType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setButtonOrder("C+OA");
        }

        Button exitButton = (Button) getDialogPane().lookupButton(exitType);
        exitButton.getStyleClass().add("cancel-button");
        exitButton.setMinWidth(Region.USE_PREF_SIZE);
        ButtonBar.setButtonUniformSize(exitButton, false);

        Button emptyButton = (Button) getDialogPane().lookupButton(emptyType);
        emptyButton.getStyleClass().add("secondary-action-button");
        emptyButton.setMinWidth(Region.USE_PREF_SIZE);
        ButtonBar.setButtonUniformSize(emptyButton, false);

        Button readableButton = (Button) getDialogPane().lookupButton(readableType);
        readableButton.getStyleClass().add("save-button");
        readableButton.setMinWidth(Region.USE_PREF_SIZE);
        ButtonBar.setButtonUniformSize(readableButton, false);

        FontIcon warningIcon = new FontIcon(Feather.FTH_ALERT_TRIANGLE);
        warningIcon.getStyleClass().add("warning-icon");

        Label titleLabel = new Label("Impossibile caricare alcuni file all'avvio");
        titleLabel.setWrapText(true);
        titleLabel.setMinHeight(Region.USE_PREF_SIZE);
        titleLabel.getStyleClass().add("confirm-title");

        HBox header = new HBox(12, warningIcon, titleLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        Label subtitleLabel = new Label(
                "I seguenti dati salvati su file risultano parzialmente mancanti o non leggibili:"
        );
        subtitleLabel.setWrapText(true);
        subtitleLabel.setMinHeight(Region.USE_PREF_SIZE);
        subtitleLabel.getStyleClass().add("description");

        VBox failedListBox = new VBox(6);
        failedListBox.getStyleClass().add("failed-list-box");
        for (String entry : failedEntries) {
            Label itemLabel = new Label("• " + entry);
            itemLabel.setWrapText(true);
            itemLabel.setMinHeight(Region.USE_PREF_SIZE);
            itemLabel.getStyleClass().add("failed-item");
            failedListBox.getChildren().add(itemLabel);
        }

        VBox content = new VBox(12, header, subtitleLabel, failedListBox);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(640);
        content.setMinHeight(Region.USE_PREF_SIZE);

        if (hasSettingsError) {
            Label settingsLabel = new Label(
                    "Configurazione non leggibile o non valida: continuando verrà utilizzato il dominio email istituzionale predefinito (unisa.it)."
            );
            settingsLabel.setWrapText(true);
            settingsLabel.setMinHeight(Region.USE_PREF_SIZE);
            settingsLabel.getStyleClass().add("settings-banner");
            content.getChildren().add(settingsLabel);
        }

        String warningText = hasArchiveError
                ? "ATTENZIONE: scegliendo di partire con un archivio vuoto o con i soli dati leggibili, "
                        + "i dati salvati su file verranno sostituiti al primo salvataggio.\n"
                        + "Partendo con i soli dati leggibili, eventuali prenotazioni riferite ad aule o docenti assenti dai dati letti verranno scartate."
                : "ATTENZIONE: partendo con un archivio vuoto i dati attualmente in memoria verranno azzerati e "
                        + "sostituiranno i file esistenti al primo salvataggio.";
        Label warningLabel = new Label(warningText);
        warningLabel.setWrapText(true);
        warningLabel.setMinHeight(Region.USE_PREF_SIZE);
        warningLabel.getStyleClass().add("warning-banner");
        content.getChildren().add(warningLabel);

        Label choicePrompt = new Label("Scegli come procedere:");
        choicePrompt.setMinHeight(Region.USE_PREF_SIZE);
        choicePrompt.getStyleClass().add("field-label");
        content.getChildren().add(choicePrompt);

        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);

        setResultConverter(buttonType -> {
            if (buttonType == emptyType) {
                return RecoveryOption.START_EMPTY;
            }
            if (buttonType == readableType) {
                return RecoveryOption.START_READABLE;
            }
            return RecoveryOption.EXIT;
        });

        getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                setResult(RecoveryOption.EXIT);
                close();
            }
        });
    }
}
