package com.github.vpicariello.view.content.professor;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;

/**
 * Modal dialog for creating or editing a professor.
 * Reuses the application's dialog stylesheet for visual consistency.
 */

public class ProfessorDialog extends Dialog<Void> {
    private final Label emailLabel;
    private final TextField emailField;
    private final TextField nameField;
    private final TextField surnameField;
    private final Label errorLabel;
    private final Button saveButton;
    private final Button cancelButton;

    public ProfessorDialog() {

        URL cssUrl = getClass().getResource("/styles/settings.css");
        if (cssUrl != null) {
            getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }

        // Cancel/Save buttons in the same order as in SettingsDialog
        ButtonType saveType = new ButtonType("Salva", ButtonBar.ButtonData.APPLY);
        ButtonType cancelType = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().addAll(cancelType, saveType);

        ButtonBar buttonBar = (ButtonBar) getDialogPane().lookup(".button-bar");
        buttonBar.setButtonOrder("+CA");

        this.saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.getStyleClass().add("save-button");

        this.cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");

        this.emailLabel = new Label("Email istituzionale");
        emailLabel.getStyleClass().add("option");
        VBox.setMargin(emailLabel, new Insets(4, 8, 2, 8));

        this.emailField = new TextField();
        emailField.setPromptText("es. m.rossi@unisa.it");
        VBox.setMargin(emailField, new Insets(2, 16, 8, 8));

        Label nameLabel = new Label("Nome");
        nameLabel.getStyleClass().add("option");
        VBox.setMargin(nameLabel, new Insets(4, 8, 2, 8));

        this.nameField = new TextField();
        nameField.setPromptText("Nome");
        VBox.setMargin(nameField, new Insets(2, 16, 8, 8));

        Label surnameLabel = new Label("Cognome");
        surnameLabel.getStyleClass().add("option");
        VBox.setMargin(surnameLabel, new Insets(4, 8, 2, 8));

        this.surnameField = new TextField();
        surnameField.setPromptText("Cognome");
        VBox.setMargin(surnameField, new Insets(2, 16, 8, 8));

        this.errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        VBox.setMargin(errorLabel, new Insets(6, 16, 4, 8));

        VBox content = new VBox(
                emailLabel, emailField,
                nameLabel, nameField,
                surnameLabel, surnameField,
                errorLabel
        );
        content.setFillWidth(true);
        content.setPrefWidth(420);
        content.setMinHeight(Region.USE_PREF_SIZE);

        getDialogPane().setContent(content);
    }

    /** Configures the dialog for adding a new professor (UC6). */
    public void prepareForCreate() {
        setTitle("Nuovo docente");
        emailLabel.setText("Email istituzionale");
        emailField.setText("");
        emailField.setEditable(true);
        emailField.setDisable(false);
        nameField.setText("");
        surnameField.setText("");
        errorLabel.setText("");
    }

    /** Configures the dialog for editing an existing professor (UC7, FI2.6). */
    public void prepareForEdit(String email, String name, String surname) {
        setTitle("Modifica docente");
        emailLabel.setText("Email istituzionale (non modificabile)");
        emailField.setText(email);
        emailField.setEditable(false);
        emailField.setDisable(true);
        nameField.setText(name);
        surnameField.setText(surname);
        errorLabel.setText("");
    }

    public void setErrorMessage(String message) {
        errorLabel.setText(message == null ? "" : message);
    }

    public void closeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().hide();
        }    }

    public TextField getEmailField() { return emailField; }
    public TextField getNameField() { return nameField; }
    public TextField getSurnameField() { return surnameField; }
    public Label getErrorLabel() { return errorLabel; }
    public Button getSaveButton() { return saveButton; }
    public Button getCancelButton() { return cancelButton; }
}
