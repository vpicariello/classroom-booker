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
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CA"); // Places CANCEL_CLOSE (C) before APPLY (A)
        }

        this.saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.getStyleClass().add("save-button");
        ButtonBar.setButtonUniformSize(saveButton, false);
        saveButton.setMinWidth(Region.USE_PREF_SIZE);

        this.cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(cancelButton, false);
        cancelButton.setMinWidth(Region.USE_PREF_SIZE);

        // create content
        Label optionNameLabel = new Label("Dominio email istituzionale");
        optionNameLabel.getStyleClass().add("field-label");

        this.emailDomainField = new TextField();

        Label infoLabel = new Label("La modifica ha effetto solo sui nuovi docenti inseriti successivamente.\n" +
                "I docenti già registrati rimarranno invariati.");
        infoLabel.getStyleClass().add("description");
        infoLabel.setWrapText(true);
        infoLabel.setMinHeight(Region.USE_PREF_SIZE);

        this.errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);

        // assemble
        VBox graphic = new VBox(8, new VBox(4, optionNameLabel, emailDomainField), infoLabel, errorLabel);
        graphic.setFillWidth(true);
        graphic.setPadding(new Insets(16, 20, 8, 20));
        graphic.setPrefWidth(460);
        graphic.setMinHeight(Region.USE_PREF_SIZE);

        setTitle("Impostazioni");
        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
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
