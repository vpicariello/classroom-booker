package com.github.vpicariello.controller;

import com.github.vpicariello.model.Archive;
import com.github.vpicariello.view.nav.SettingsDialog;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.DialogPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

public class SettingsController {

    private final Archive archive;
    private final SettingsDialog settingsDialog;
    private final BooleanProperty writeErrorProperty;

    public SettingsController(@NotNull Archive archive) {
        this.archive = archive;
        this.settingsDialog = new SettingsDialog();
        this.writeErrorProperty = new SimpleBooleanProperty(false);

        // Settings dialog callback
        settingsDialog.getSaveButton().setOnAction(event -> {
            saveSettings();
        });

        createValidEmailDomainBinding();
        addKeyboardShortcuts();
    }

    private void createValidEmailDomainBinding() {
        StringProperty errorMessage = settingsDialog.getErrorLabel().textProperty();
        StringProperty domain = settingsDialog.getEmailDomainField().textProperty();

        BooleanBinding isInvalid = Bindings.createBooleanBinding(
                () -> !archive.isValidEmailDomain(domain.getValue()),
                domain
        );

        // Binds the disabled state of the save button to whether the email domain input is valid
        BooleanProperty disabled = settingsDialog.getSaveButton().disableProperty();
        disabled.bind(isInvalid);

        // Binds the error message to whether the email domain input is valid
        errorMessage.bind(Bindings.when(writeErrorProperty)
                .then("Si è verificato un errore durante il salvataggio della modifica.\n" +
                        "Per favore riprova in un altro momento.")
                .otherwise(Bindings.when(isInvalid)
                        .then("Il dominio inserito non è valido.")
                        .otherwise("")
                ));
    }

    private void addKeyboardShortcuts() {
        DialogPane pane = settingsDialog.getDialogPane();
        pane.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            // ENTER to save settings
            if (event.getCode() == KeyCode.ENTER) {
                if (!settingsDialog.getSaveButton().isDisabled()) {
                    if (saveSettings()) {
                        settingsDialog.closeSettings();
                    }
                    event.consume();
                }
            }

            // ESC to close settings
            if (event.getCode() == KeyCode.ESCAPE) {
                settingsDialog.closeSettings();
            }
        });
    }

    /**
     * Opens the settings dialog
     */
    public void openSettings() {
        writeErrorProperty.setValue(false);
        // Set to current email domain
        settingsDialog.getEmailDomainField().setText(archive.getEmailDomain());
        settingsDialog.show();
    }

    private boolean saveSettings() {
        writeErrorProperty.setValue(false);

        try {
            archive.setEmailDomain(settingsDialog.getEmailDomainField().getText());
            return true;
        } catch (IOException e) {
            writeErrorProperty.setValue(true);
            settingsDialog.show();
            return false;
        }
    }
}
