package com.github.vpicariello.view.nav;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;

public class SettingsDialog extends Dialog<Void> {

    private final TextField emailDomainField;
    private final Label errorLabel;
    private final Button saveButton;
    private final Button cancelButton;

    public SettingsDialog() {
        // import css
        URL cssUrl = getClass().getResource("/styles/settings.css");
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        // Buttons
        ButtonType saveType = new ButtonType("Salva", ButtonBar.ButtonData.APPLY);
        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(cancelType, saveType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        buttonBar.setButtonOrder("+CA"); // Places CANCEL_CLOSE (C) before APPLY (A)

        this.saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.getStyleClass().add("save-button");

        this.cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");

        // create content
        Label optionNameLabel = new Label("Dominio email istituzionale");
        optionNameLabel.getStyleClass().add("option");
        VBox.setMargin(optionNameLabel, new Insets(4, 8, 4, 8));

        this.emailDomainField = new TextField();
        VBox.setMargin(emailDomainField, new Insets(4, 32, 4, 8));

        Label infoLabel = new Label("La modifica ha effetto solo sui nuovi docenti inseriti successivamente.\n" +
                "I docenti già registrati rimarranno invariati.");
        infoLabel.getStyleClass().add("description");
        VBox.setMargin(infoLabel, new Insets(4, 96, 4, 8));

        this.errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        VBox.setMargin(errorLabel, new Insets(8, 96, 4, 8));

        // assemble
        VBox graphic = new VBox(optionNameLabel, emailDomainField, infoLabel, errorLabel);
        graphic.setFillWidth(true);
        graphic.setMinHeight(Region.USE_PREF_SIZE);

        setTitle("Impostazioni");
        getDialogPane().setContent(graphic);

    }

    public void closeSettings() {
        getDialogPane().getScene().getWindow().hide();
    }

    public TextField getEmailDomainField() {
        return emailDomainField;
    }

    public Label getErrorLabel() {
        return errorLabel;
    }

    public Button getSaveButton() {
        return saveButton;
    }

    public Button getCancelButton() {
        return cancelButton;
    }
}
