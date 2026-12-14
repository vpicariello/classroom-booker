package com.github.vpicariello.view.content.professor;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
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
        if (buttonBar != null) {
            buttonBar.setButtonOrder("+CA");
        }

        this.saveButton = (Button) getDialogPane().lookupButton(saveType);
        saveButton.getStyleClass().add("save-button");
        ButtonBar.setButtonUniformSize(saveButton, false);
        saveButton.setMinWidth(Region.USE_PREF_SIZE);

        this.cancelButton = (Button) getDialogPane().lookupButton(cancelType);
        cancelButton.getStyleClass().add("cancel-button");
        ButtonBar.setButtonUniformSize(cancelButton, false);
        cancelButton.setMinWidth(Region.USE_PREF_SIZE);

        this.emailLabel = new Label("Email istituzionale");
        emailLabel.getStyleClass().add("field-label");

        this.emailField = new TextField();
        emailField.setPromptText("es. m.rossi@unisa.it");

        Label nameLabel = new Label("Nome");
        nameLabel.getStyleClass().add("field-label");

        this.nameField = new TextField();
        nameField.setPromptText("Nome");

        Label surnameLabel = new Label("Cognome");
        surnameLabel.getStyleClass().add("field-label");

        this.surnameField = new TextField();
        surnameField.setPromptText("Cognome");

        this.errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(Region.USE_PREF_SIZE);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        VBox content = new VBox(
                12,
                new VBox(4, emailLabel, emailField),
                new VBox(4, nameLabel, nameField),
                new VBox(4, surnameLabel, surnameField),
                errorLabel
        );
        content.setFillWidth(true);
        content.setPadding(new Insets(16, 20, 8, 20));
        content.setPrefWidth(440);
        content.setMinHeight(Region.USE_PREF_SIZE);

        getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        getDialogPane().setContent(content);

        ChangeListener<String> clearErrorOnEdit = (obs, oldVal, newVal) -> {
            if (errorLabel.isVisible()) {
                setErrorMessage("");
            }
        };
        emailField.textProperty().addListener(clearErrorOnEdit);
        nameField.textProperty().addListener(clearErrorOnEdit);
        surnameField.textProperty().addListener(clearErrorOnEdit);

        setOnShown(event -> Platform.runLater(() -> {
            if (emailField.isEditable() && !emailField.isDisabled()) {
                emailField.requestFocus();
            } else {
                nameField.requestFocus();
                nameField.positionCaret(nameField.getText() == null ? 0 : nameField.getText().length());
            }
        }));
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
        setErrorMessage("");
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
        setErrorMessage("");
    }

    public void setErrorMessage(String message) {
        String text = (message == null) ? "" : message;
        errorLabel.setText(text);
        boolean hasText = !text.isEmpty();
        errorLabel.setVisible(hasText);
        errorLabel.setManaged(hasText);
        resizeDialog();
    }

    private void resizeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().applyCss();
            getDialogPane().layout();
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    public void closeDialog() {
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().hide();
        }
    }

    public TextField getEmailField() { return emailField; }
    public TextField getNameField() { return nameField; }
    public TextField getSurnameField() { return surnameField; }
    public Label getErrorLabel() { return errorLabel; }
    public Button getSaveButton() { return saveButton; }
    public Button getCancelButton() { return cancelButton; }
}
